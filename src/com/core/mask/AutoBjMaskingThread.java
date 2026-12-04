package com.core.mask;

import java.io.File;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;

import com.core.utils.StringUtils;
import com.zhhr.dao.*;
import com.zhhr.entity.*;
import org.apache.log4j.Logger;
import com.core.mask.DbtoFileThread;
import com.core.pool.ThreadPool;
import com.zhhr.entity_http.AutoDsdSourceTask;
import com.zhhr.entity_http.AutoDsdTask;
import com.zhhr.service.AutoMaskingTaskService;
import com.zhhr.service.ScanService;
import com.zhhr.service.SourceTargetDefService;
import com.zhhr.service.TaskService;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.SpringUtil;
/**
 * oracle to file execute thread
 * @author zhangxiaoshan
 *
 */
public class AutoBjMaskingThread extends DbtoFileThread implements Runnable{

	Logger logger = Logger.getLogger(AutoBjMaskingThread.class);
	ThreadPool pool=null;
	String sourceId;
	String sourceOwner;
	String sourceTable;
	String targetId;
	String targetOwner;
	String targetTable;
	String thread_sql;
	Task task;
	TableTask tableTask;
	String tablePaging_id = null;
	boolean isTaskRun = false; //任务线程池
	String realPath = null;
	String databasecharacter=null;
	
	int pagingNumber=0;
	int logFlag=0;
	File file;
	String delimiter = null;//分隔字符
	List<String> writeToDeskList = new ArrayList<String>();
	
	boolean whetherCreateColumnName = false;
	//获取MS脱敏方式参数
	String dealModel = null;//脱敏模式--脱敏
	BaseInfoMapper baseInfoMapper = (BaseInfoMapper) SpringUtil.getBean("baseInfoMapper");
	
	String DBCharset;
	
	
	//同表多次脱敏区别标识
	String configIdMs = null;
	
	AutoDsdTask autoTasks =null;
	Users user = null;
	
	ScanService scanService = (ScanService) SpringUtil.getBean("scanService");
	
	AutoMaskingTaskService autoMaskingTaskService = (AutoMaskingTaskService) SpringUtil.getBean("autoMaskingTaskService");

	AutoSubTaskDsdMapper autoSubTaskDsdMapper = (AutoSubTaskDsdMapper) SpringUtil.getBean("autoSubTaskDsdMapper");

	ParametersMapper parametersMapper = (ParametersMapper) SpringUtil.getBean("parametersMapper");

	AutoTaskDsdMapper autoTaskDsdMapper = (AutoTaskDsdMapper) SpringUtil.getBean("autoTaskDsdMapper");

	SourceTargetDefService sourceTargetDefService = (SourceTargetDefService) SpringUtil.getBean("hdSourceTargetDefService");
	
	
	TaskService taskService = (TaskService) SpringUtil.getBean("taskService");
	
	TaskMapper taskMapper = (TaskMapper) SpringUtil.getBean("taskMapper");
	
	
	SourceTargetDefMapper sourceTargetDefMapper = (SourceTargetDefMapper)SpringUtil.getBean("sourceTargetDefMapper");
	
	public AutoBjMaskingThread(AutoDsdTask autoTasks,Users user,String realPath) {
		this.pagingNumber = pagingNumber;
		this.pool= pool;
		this.task = task;
		this.tableTask = tableTask;
		this.sourceId = sourceId;
		this.sourceOwner = sourceOwner;
		this.sourceTable = sourceTable;
		this.targetId = targetId;
		this.targetOwner = targetOwner;
		this.targetTable = targetTable;
		this.thread_sql = thread_sql;
		this.tablePaging_id = tablePaging_id;
		this.isTaskRun = isTaskRun;
		this.realPath = realPath;
		this.databasecharacter=databasecharacter;
		this.file = file;
		this.delimiter = delimiter;
		this.whetherCreateColumnName = whetherCreateColumnName;
		this.dealModel = dealModel;
		this.configIdMs = configIdMs;
		this.autoTasks = autoTasks;
		this.user = user;
	}
	@SuppressWarnings("unused")
	public void run() {
		//1.导入excel导数单
	//	logger.info("开始导入导数单！");
		//1.1.创建手工配置(多个)
		logger.info("开始创建手工配置！");
		//1.2.导入excel到手工配置
		logger.info("开始导入excel到手工配置！");
		//2.脱敏任务执行
		List<AutoDsdSourceTask> tasks = this.autoTasks.getAutoTasks();
		String dsdCode = this.autoTasks.getDsdCode();//导数单号
		String exeUserId = this.autoTasks.getExecuteUserId();//执行人
		/*List<Task> maskTasks = taskMapper.getTasksByDsdCodeAndExeUserid(dsdCode, exeUserId);
		autoMaskingTaskService.preExcuteTask(maskTasks,user,realPath);*/
		/**
		 * 导入导数单+创建目标和脱敏任务
		 */
		Map<String,Object> maskTaskMaps = autoMaskingTaskService.AutoAddMaskingTask(tasks, dsdCode, user, autoTasks,this.realPath);
		AutoTaskDsd autoTaskDsd = new AutoTaskDsd();
		autoTaskDsd.setDsdCode(dsdCode);
		autoTaskDsd.setExecuteuserid(exeUserId);
		if(null !=maskTaskMaps){
			String retCode = (String)maskTaskMaps.get("retCode");
			if("0000".equals(retCode)){
				List<Task>	 maskTasks = (List<Task>)maskTaskMaps.get("taskLists");
				//创建完成开始执行：
				logger.info("任务创建完成开始执行！dsdCode="+dsdCode+"|exeUserId=:"+exeUserId);
				autoTaskDsd.setStatus(4);
				autoTaskDsd.setRetmessage("任务创建完成开始执行！");
				autoTaskDsdMapper.updateByDSDCodeSelective(autoTaskDsd);
				autoMaskingTaskService.preExcuteTask(maskTasks,user,realPath);
			}else{
				String tetMessage = (String)maskTaskMaps.get("retMessage");
				String targetId = (String)maskTaskMaps.get("targetId");
				logger.error("创建任务失败!"+tetMessage);
				tetMessage =(null!=tetMessage)?tetMessage.replace("'","‘"):tetMessage;
				//'状态：0初始化；3执行中；4成功；5失败；9完成有失败;',
				autoTaskDsd.setStatus(5);
				autoTaskDsd.setRetmessage(StringUtils.getRetMessage(tetMessage,300));
				autoTaskDsdMapper.updateByDSDCodeSelective(autoTaskDsd);
				AutoSubTaskDsd subTaskDsd = new AutoSubTaskDsd();
				AutoTaskDsd AutoTaskDsd = autoTaskDsdMapper.getAutoDsdTaskByDsdCodeAndExecuteUserId(dsdCode,exeUserId);
				subTaskDsd.setHdAutoTaskDsdId(AutoTaskDsd.getId());
				subTaskDsd.setTargetId(targetId);
				subTaskDsd.setAttribute3(StringUtils.getRetMessage(tetMessage,50));
				subTaskDsd.setDescription(StringUtils.getRetMessage(tetMessage,300));
				if(null != targetId){
					autoSubTaskDsdMapper.updateByAutoTaskIdAndTargetId(subTaskDsd);
				}
				if(null!=tasks && tasks.size()>=1){// 将tab页状态设置成0，可以重新发送报文，非0的话下次就不发送了
					for(AutoDsdSourceTask task:tasks){
						String atr2 = task.getAttribute2();//每个tab页的主键
						String updateDsD_zx_SQL ="update a_daoshudan_zx set status=0 where dscode='"+dsdCode+"' and id="+atr2;
						parametersMapper.executeSQL(updateDsD_zx_SQL);
					}
				}
				return;
			}
			
		}else{
			logger.error("创建任务失败，返回结果为空！");
			//'状态：0初始化；3执行中；4成功；5失败；9完成有失败;',
			autoTaskDsd.setStatus(5);
			autoTaskDsd.setRetmessage("创建任务失败，返回结果为空！");
			autoTaskDsdMapper.updateByDSDCodeSelective(autoTaskDsd);
			if(null!=tasks && tasks.size()>=1){// 将tab页状态设置成0，可以重新发送报文，非0的话下次就不发送了
				for(AutoDsdSourceTask task:tasks){
					String atr2 = task.getAttribute2();//每个tab页的主键
					String updateDsD_zx_SQL ="update a_daoshudan_zx set status=0 where dscode='"+dsdCode+"' and id="+atr2;
					parametersMapper.executeSQL(updateDsD_zx_SQL);
				}
			}
			return;
		}
		
		
		this.autoTasks.getDsdCode();//导数单编号
		
		//2.1后台自动创建文件目标，自动新建目标路径
	//	logger.info("开始自动创建文件目标，自动新建目标路径！");
		//2.2创建脱敏任务
//		logger.info("开始创建脱敏任务！");
		//2.3任务预处理
	//	logger.info("开始任务预处理！");
		//2.4执行任务
//		logger.info("开始执行任务！"); 
		//2.5实时响应脱敏进度。
//		logger.info("实时响应脱敏进度！");
		//2.6任务脱敏完成，自动跳转到复核节点
		logger.info("任务脱敏完成，自动跳转到复核节点！");
		
		/*for(AutoDsdSourceTask task:tasks){
		String sys_code = task.getSysCode();//9系统简称 tab页名     不能为空
		task.getExcelPath();//excel文件路径    不能为空
		task.getFileCharset();//12文件字符集           不能为空
		String filePaht = task.getFilePath();//11源文件夹路径     不能为空
		String sourceName = task.getSourceName();//10源名称     不能为空
		task.getFileSuffix();//13文件名后缀         不能为空  默认.txt
		task.getFileSeparator();//14分隔符              不能为空      默认0x01
		
		String scan_name = sys_code+"_"+dsdCode;
		//开始导入excel到手工配置！
		String scanTaskId = UUIDUtil.getUUID();
		String autoImportExcelMessage  = scanService.autoImportExceldsd(this.autoTasks, task, user, null,scan_name,scanTaskId);
		logger.info("导入excel到手工配置=:"+autoImportExcelMessage);
		//2.1后台自动创建文件目标，自动新建目标路径
		FileUtils.mkDir(filePaht);
		String sourceTargetId = UUIDUtil.getUUID();
		String autoAddFileTargetMessage  = sourceTargetDefService.autoAddFileTarget(task,this.autoTasks,user,scan_name,sourceTargetId);
		logger.info("后台自动创建文件目标，自动新建目标路径=:"+autoAddFileTargetMessage);
		
		logger.info("开始创建脱敏任务！");
		
		//taskService.autoAddTask(id, sourceTableOwner, targetTableOwner, task, userId);
		String taskId = UUIDUtil.getUUID();
		Task maskTask = new Task();
		
		maskTask= getAutoTask(maskTask,task,this.user,scanTaskId,sourceTargetId,scan_name);
		taskService.autoAddTask(taskId, "sourceTableOwner","targetTableOwner" , maskTask, user.getUserId());
		
	}*/
		
		try {
			Thread.sleep(1000);
		} catch (InterruptedException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
	
	}
	
	
	
	/**
	 * 自动创建脱敏任务bean
	 * @param task
	 * @param autoDsdSourceTask
	 * @param user
	 * @param scanTaskId
	 * @param sourceTargetId
	 * @param scan_name
	 * @return
	 */
	private  Task getAutoTask(Task task,AutoDsdSourceTask autoDsdSourceTask,Users user,String scanTaskId,String sourceTargetId,String scan_name){
		/*ID     TASK_NO    TASK_NAME   TASK_TYPE    DB_TO_FILE
		SOURCE_ID     TARGET_ID    SCAN_TASK_ID  TEMPLATE_ID    DDPTEMPLATEID
		THREAD_COUNT   TRUNCATETGTDATA    2IS_SYS_COUNT     N
		TGT_TMP_TABLE_SPACE    EXECUTE_TYPE       2  EXECUTE_WAY        2
		START_DATE    END_DATE    NEXT_TIME_EXECUTE_DATE     STATUS   SUM_TOTAL  COMPLETE_TOTAL
		DROP_TMP         Y    REBUILD_TARGET   N    SYN_TAG          N    SKIP_DIRTY_DATA  Y
		IS_RESUME        N      SKIP_TMPTAB      Y    EXECUTE_COUNT   0    SPLIT_NUMBER    SUBMIT_NUMBER
		EXECUTE_CONDITION    10.51.237.135    SKIP_SUCCEED       N   PRETREATMENT_COUNT     0   RETMESSAGE
		PRETREATMENT_LOCK   N    DESCRIPTION    LAST_UPDATE_DATE    LAST_UPDATED_BY    userid    CREATION_DATE    now()
		CREATED_BY     userid    ATTRIBUTE8     ATTRIBUTE7    N    ATTRIBUTE6    Y    ATTRIBUTE5    ATTRIBUTE4     ATTRIBUTE3
		ATTRIBUTE2    N    ATTRIBUTE1    ATTRIBUTE9    ATTRIBUTE10    ALL_TAB      Y    RUN_MODE     N   TASK_HIS_ID   8e4f*/
		String ip = "";
		String id = "";
		autoDsdSourceTask.getSourceName();
		int threadCount = autoDsdSourceTask.getThreadCount();
		//autoDsdSourceTask.getSourceName();
		//北京银行导数单模板名称
		String DSDTEMPLATENAME = ParamUtil.getParamValue("DSDTEMPLATENAME");
		//北京银行导数单模板ID
		String DSDTEMPLATEID = ParamUtil.getParamValue("DSDTEMPLATEID");
		
		logger.info("SourceName==:"+autoDsdSourceTask.getSourceName());
		
		SourceTargetDef sourceTargetDef = sourceTargetDefMapper.selectSourceByName(autoDsdSourceTask.getSourceName());
		
		task.setSourceId(sourceTargetDef.getSourceTargetId());
		//task.setTaskNo(taskNo);
		//task.setTaskHisId(taskHisId);
		task.setTemplateId(DSDTEMPLATEID);
		
		task.setScanTaskId(scanTaskId);
		task.setThreadCount(threadCount);
		task.setTaskName(scan_name);
		task.setTargetId(sourceTargetId);
		task.setAllTab("Y");task.setAttribute1("");task.setAttribute10("");task.setAttribute2("N");
		task.setAttribute3("");task.setAttribute4("");task.setAttribute5("");task.setAttribute6("Y");
		task.setAttribute7("N");task.setAttribute8("");task.setAttribute9("");//task.setBusinessChannel(businessChannel);
		task.setCompleteTotal(0);task.setCreatedBy(user.getUserId());task.setCreationDate(new Date());
		task.setDataBase("");task.setDescription("description");task.setDropTmp("Y");task.setExecuteCondition(ip);
		task.setExecuteCount(0);task.setExecuteType(2);task.setExecuteWay(2);
		task.setId(id);task.setIsResume("N");task.setIsSysCount("N");task.setLastUpdateDate(new Date());
		task.setLastUpdatedBy(user.getUserId());task.setNextTimeExecuteDate(null);
		task.setRebuildTarget("N");task.setRunMode("N");task.setSkipDirtyData("Y");
		task.setSkipSucceed("N");task.setSkipTmptab("Y");
		task.setTruncatetgtdata(2);
		task.setTaskType("DB_TO_FILE");task.setSynTag("N");
		return task; 
	}
	
}
