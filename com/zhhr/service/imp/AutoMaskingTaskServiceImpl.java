package com.zhhr.service.imp;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Resource;

import com.core.utils.ShellUtils;
import com.zhhr.dao.*;
import org.apache.log4j.Logger;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.core.mask.TaskManager;
import com.core.mask.bean.TaskMsg;
import com.core.pretreatment.PreTaskManager;
import com.core.pretreatment.bean.PreMsg;
import com.core.utils.FileUtils;
import com.zhhr.entity.AutoSubTaskDsd;
import com.zhhr.entity.AutoTaskDsd;
import com.zhhr.entity.ScanTask;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.entity.Users;
import com.zhhr.entity_http.AutoDsdSourceTask;
import com.zhhr.entity_http.AutoDsdTask;
import com.zhhr.service.AutoMaskingTaskService;
import com.zhhr.service.ScanService;
import com.zhhr.service.SourceTargetDefService;
import com.zhhr.service.TableTaskService;
import com.zhhr.service.TaskService;
import com.zhhr.util.HttpUtils;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.TaskStatusContants;
import com.zhhr.util.UUIDUtil;
import com.zhhr.vo.TaskStatusPro;
@Service("autoMaskingTaskService")
public class AutoMaskingTaskServiceImpl implements AutoMaskingTaskService {

	Logger logger = Logger.getLogger(AutoMaskingTaskServiceImpl.class);
	
	@Resource
	private ScanService scanService;
	@Resource
	private SourceTargetDefService sourceTargetDefService;
	@Resource
	private TaskService taskService;
	
	@Resource
	private TableTaskService tableTaskService;
	
	@Resource
	private SourceTargetDefMapper sourceTargetDefMapper;
	
	@Resource
	private AutoSubTaskDsdMapper autoSubTaskDsdMapper;

	@Resource
	private AutoTaskDsdMapper autoTaskDsdMapper;
	
	@Resource
	private AutoMaskingTaskService autoMaskingTaskService;
	
	@Resource
	private TaskMapper taskMapper;
	
	@Resource
	private TableTaskMapper tableTaskMapper;

	@Resource
	private ParametersMapper parametersMapper;

	/**
	 * @param args
	 */
	public static void main(String[] args) {
		// TODO Auto-generated method stub

	}
	@Transactional
	public Map<String,Object> AutoAddMaskingTask(List<AutoDsdSourceTask> tasks,String dsdCode,
			Users user,AutoDsdTask autoTasks,String realPath){
		Map retMap = new HashMap<String,Object>();
		List<Task> taskLists = new ArrayList<Task>();
		String task_type = autoTasks.getTasktype();

		if(null == tasks || tasks.size()<=0){
			retMap.put("retCode", "0005");
			retMap.put("retMessage", "任务为空！");
			logger.error(dsdCode+"任务为空！");
			return retMap;
		}
		String BJ_BANK_CHOWN = ParamUtil.getParamValue("BJ_BANK_CHOWNFILE");
		for(AutoDsdSourceTask task:tasks){
			String sys_code = task.getSysCode();//9系统简称 tab页名     不能为空
			task.getExcelPath();//excel文件路径    不能为空UsersServiceImpl
			task.getFileCharset();//12文件字符集           不能为空
			String filePaht = task.getFilePath();//11源文件夹路径     不能为空
			String sourceName = task.getSourceName();//10源名称     不能为空
			task.getFileSuffix();//13文件名后缀         不能为空  默认.txt
			task.getFileSeparator();//14分隔符              不能为空      默认0x01
			task.setIfDesensByDsd(autoTasks.getIfDesensByDsd());
			String scan_name = sys_code+"_"+dsdCode;
			//===2.1后台自动创建文件目标，自动新建目标路径===========创建目录并授权==start====================
			logger.info("后台自动创建文件目标目录："+dsdCode+"|系统简称=:"+sys_code+"|filePaht=:"+filePaht);
			FileUtils.mkDir(filePaht);


			String chown = BJ_BANK_CHOWN+" "+FileUtils.getLast2DirectoryByFilePath(filePaht,"");
			logger.info(dsdCode+"|系统简称=:"+sys_code+"授权命令=："+chown);
			ShellUtils.callShellStr(chown);
			 chown = BJ_BANK_CHOWN+" "+filePaht;
			logger.info(dsdCode+"|系统简称=:"+sys_code+"授权命令=："+chown);
			ShellUtils.callShellStr(chown);
			//=================================================创建目录并授权==end=================

			String sourceTargetId = task.getTargetId();
			SourceTargetDef sourceTargetDef = 	sourceTargetDefService.selectByPrimaryKey(sourceTargetId);
			if(null !=sourceTargetDef){
				//retMap.put("retCode", "0002"); retMap.put("retMessage", "添加文件失败！"); return retMap;
				logger.info("目标文件"+sourceTargetDef.getName()+"已经存在！");
			}else{
				logger.info("后台自动创建文件目标导数单："+dsdCode+"|系统简称=:"+sys_code+"|sourceTargetId=:"+sourceTargetId);
				String autoAddFileTargetMessage  = sourceTargetDefService.autoAddFileTarget(task,autoTasks,user,scan_name,sourceTargetId);
				logger.info("后台自动创建文件目标，自动新建目标路径=:"+autoAddFileTargetMessage);
				if("增加成功"!=autoAddFileTargetMessage  && "名称已经存在！"!=autoAddFileTargetMessage){
					retMap.put("targetId", task.getTargetId());
					retMap.put("retCode", "0002");
					retMap.put("retMessage", "添加文件失败！"+autoAddFileTargetMessage);
					return retMap;
				}else{
					logger.info("目标文件"+scan_name+"|"+filePaht+"==:"+autoAddFileTargetMessage);
				}
			}

			//开始导入excel到手工配置！
			String scanTaskId = task.getScanTaskId();
			String autoImportExcelMessage ="";
			 autoImportExcelMessage  = scanService.autoImportExceldsd(autoTasks, task, user, null,scan_name,scanTaskId);
			logger.info("导入excel到手工配置=:"+autoImportExcelMessage);
			if(autoImportExcelMessage.indexOf("已存在如需添加")>=0){
				logger.info("敏感配置"+scan_name+"已存在");
			}else{
				String retImportExcelDsd = importExceldsd(autoImportExcelMessage);
				logger.info("敏感配置"+scan_name+"导入结果："+retImportExcelDsd);
				if(!"导入成功!".equals(retImportExcelDsd)){
					retMap.put("targetId", task.getTargetId());
					retMap.put("retCode", "0003");
					retMap.put("retMessage","导入导数单异常："+ retImportExcelDsd);
					return retMap;
				}
			}
			logger.info("开始创建脱敏任务！dsdCode=:"+dsdCode);
			String taskId = task.getTaskId();
			Task maskTask = new Task();

		//	String task_type = autoDsdTask.getTasktype();//FILE_TO_FILE  DB_TO_FILE
			if("FILE_TO_FILE".equals(task_type)){
				maskTask= getAutoFileTask(maskTask,task,user,scanTaskId,sourceTargetId,scan_name);
			}else{
				maskTask= getAutoTask(maskTask,task,user,scanTaskId,sourceTargetId,scan_name);
			}

			Task retMaskTask = null;
			retMaskTask = taskService.selectByTaskName(maskTask.getTaskName());
			if(null==retMaskTask){
				logger.info("scanTaskId=:"+scanTaskId);
				ScanTask scanTask = scanService.selectByPrimaryKey(scanTaskId);
				String sourceTableOwner = scanTask.getTabowners();
				retMaskTask = taskService.autoAddTask(taskId, sourceTableOwner,filePaht , maskTask, user.getUserId());
			}else{
				logger.info("脱敏任务["+maskTask.getTaskName()+"]已经存在！");
			}
			boolean executeTag = false;
			if(null !=retMaskTask){ taskLists.add(retMaskTask);
			}else{
				retMap.put("targetId", task.getTargetId());
				retMap.put("retCode", "0004");
				retMap.put("retMessage", "脱敏任务添加失败！");
				logger.error("任务["+scan_name+"]创建失败！");
				return retMap;
			}
		}
		retMap.put("taskLists", taskLists);
		retMap.put("retCode", "0000");
		retMap.put("retMessage", "添加成功！");
		return retMap;
	}
	
	
	public String importExceldsd(String num){
		logger.info("导入导数单返回信息="+num);
		//获取当前登陆用户
		String[] split = num.split("&");
		if(split[0].trim().equals("1")){
			logger.info(" end import permission file");
		}else {
			logger.error(" import permission file error="+split[0]);
		}
		if(split[0].trim().equals("0")){
			return "导入失败";
		}else if(split[0].trim().equals("1")){
			return "导入成功!";
		}else if(split[0].trim().equals("-1")){
			return split[1]+": 模板不存在!";
		}else if(split[0].trim().equals("-2")){
			return split[1]+": 数据库连接异常!";
		}else if(split[0].trim().equals("-3")){
			return split[1]+": 文件路径异常!";
		}else if(split[0].trim().equals("-4")){
			return split[1]+": 文件源下无数据!";
		}else if(split[0].trim().equals("-5")){
			return split[1]+",源有不同项!";
		}else if(split[0].trim().equals("-6")){
			return split[1]+": 源不存在!";
		}else if(split[0].trim().equals("-7")){
			return split[1]+": 列不存在!";
		}else if(split[0].trim().equals("-8")){
			return "源下库名: "+split[1]+"不存在!";
		}else if(split[0].trim().equals("-9")){
			return split[1]+": 敏感信息"+split[2]+"不存在!";
		}else if(split[0].trim().equals("-10")){
			return split[1]+": 表不存在!";
		}else if(split[0].trim().equals("-11")){
			return split[1]+": Excel文件中有未填写的单元格!";
		}else if(split[0].trim().equals("-12")){
			return split[1]+": 未找到敏感信息和模板关联的算法!";
		}else if(split[0].trim().equals("-13")){
			return " 文件格式不正确!";
		}else if(split[0].trim().equals("-14")){
			return split[1]+",模板有不同项!";
		}else if(split[0].trim().equals("-15")){
			return split[1]+"";
		}else{
			
			//校验信息
			//String[] errorMessafe = num.split(";");
			//this.easyui_outJsonList(errorMessafe);
			return num;
		}
	}
	
	
	public void preExcuteTask(List<Task> tasks,Users user,String realPath){
		
		for(Task maskTask:tasks){
			boolean executeTag = false;
			
			logger.info("任务["+maskTask.getTaskName()+"]创建成功！开始预处理！");
			
			PreMsg ps = PreTaskManager.startPretreatment(maskTask,user);
			Task statusTask = null;
			while(true){
				try {
					Thread.sleep(5*1000);
				} catch (InterruptedException e) {
					e.printStackTrace();
				}
				statusTask = taskService.selectByPrimaryKey(maskTask.getId());
				if(statusTask.getStatus() == TaskStatusContants.TASK_STATUS_PRE_COMPLETE){
					
					List<TableTask>  tables =	tableTaskService.getTableTaskByTaskId(maskTask.getId());
					
					if(null !=tables && tables.size()>=1){
						executeTag = true;
						break;	
					}else{
						executeTag = false;
						break;	
					}
				}
			}
			
			if(executeTag){
				logger.info("任务["+maskTask.getTaskName()+"]预处理完成！开始执行！");
				TaskManager taskManager = new TaskManager();
				taskManager.is_commandline_masking=true;
				SourceTargetDef sourceDef = sourceTargetDefMapper.selectByPrimaryKey(maskTask.getSourceId());
				SourceTargetDef targetDef = sourceTargetDefMapper.selectByPrimaryKey(maskTask.getTargetId());
				//TaskMsg msg = taskManager.startTask(statusTask, user, sourceDef,targetDef, realPath, false);
				
				TaskMsg msg = startAutoTask(statusTask, user, sourceDef,targetDef, realPath, false);
				
				if (msg.isSuccess()) {
					logger.info("====返回结果："+msg.getMsg());
				} else {
					logger.info("====返回结果："+msg.getMsg());
				}
			}else{
				logger.error(maskTask.getTaskName()+"预处理失败！");
			}
		}
	}
	
	/**
	 *
	 * @param statusTask
	 * @param user
	 * @param sourceDef
	 * @param targetDef
	 * @param realPath
	 * @param tag
	 */
	public TaskMsg  startAutoTask(Task statusTask,Users user,SourceTargetDef sourceDef,SourceTargetDef targetDef,String realPath,boolean tag){
		TaskManager taskManager = new TaskManager();
		taskManager.is_commandline_masking=true;
		TaskMsg msg = taskManager.startTask(statusTask, user, sourceDef,targetDef, realPath, false);
		return msg;
		/*if (msg.isSuccess()) {
			logger.info("====返回结果："+msg.getMsg());
			return msg.getMsg();
		} else {
			logger.info("====返回结果："+msg.getMsg());
			return msg.getMsg();
		}*/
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
		String localIP = HttpUtils.getLocalIP();
		String ip = localIP;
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
		task.setAttribute7("N");
		task.setAttribute8(autoDsdSourceTask.getIfDesensByDsd().toUpperCase()); //是否按导数单字段脱敏：	 y是 n否
		task.setAttribute9("");//task.setBusinessChannel(businessChannel);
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
	private  Task getAutoFileTask(Task task,AutoDsdSourceTask autoDsdSourceTask,Users user,String scanTaskId,String sourceTargetId,String scan_name){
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
		String localIP = HttpUtils.getLocalIP();
		String ip = localIP;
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
		task.setTaskType("FILE_TO_FILE");task.setSynTag("N");
		return task;
	}

	@Transactional
	public void createAutoDsdTask(AutoDsdTask autoDsdTask,Users user) throws Exception  {
			 List<AutoDsdSourceTask> autoTasks = autoDsdTask.getAutoTasks();
AutoTaskDsd autoTaskDsd = new AutoTaskDsd();
String hdAutoTaskDsdId = UUIDUtil.getUUID();
autoTaskDsd.setXmsss(autoDsdTask.getXmSSS());autoTaskDsd.setXmcode(autoDsdTask.getXmCode());
autoTaskDsd.setDsdCode(autoDsdTask.getDsdCode());autoTaskDsd.setXmcode(autoDsdTask.getXmCode());
autoTaskDsd.setExecuteuserid(autoDsdTask.getExecuteUserId());autoTaskDsd.setId(hdAutoTaskDsdId);
autoTaskDsd.setSjjsr(autoDsdTask.getSJJSR());autoTaskDsd.setWyry(autoDsdTask.getWYRY());
autoTaskDsd.setCreatedBy(user.getUserId());autoTaskDsd.setCreationDate(new Date());
autoTaskDsd.setStatus(0);autoTaskDsd.setIfDesensByDsd(autoDsdTask.getIfDesensByDsd());
				autoTaskDsdMapper.insertSelective(autoTaskDsd);//插入主任务
				if(null != autoTasks && autoTasks.size()>=1){
				}else{ return; }
				int i=0;
				for(AutoDsdSourceTask autoDsdSourceTask:autoTasks){
					i++;
AutoSubTaskDsd autoSubTaskDsd = new AutoSubTaskDsd();
						autoSubTaskDsd.setId(UUIDUtil.getUUID());
autoSubTaskDsd.setTaskId(autoDsdSourceTask.getTaskId());autoSubTaskDsd.setScanTaskId(autoDsdSourceTask.getScanTaskId());
autoSubTaskDsd.setSourceId(autoDsdSourceTask.getSourceId());autoSubTaskDsd.setTargetId(autoDsdSourceTask.getTargetId());
					logger.info("autoDsdSourceTask.getTargetId()=:"+autoDsdSourceTask.getTargetId());
autoSubTaskDsd.setHdAutoTaskDsdId(hdAutoTaskDsdId);autoSubTaskDsd.setExcelPath(autoDsdSourceTask.getExcelPath());
autoSubTaskDsd.setThreadcount(autoDsdSourceTask.getThreadCount());autoSubTaskDsd.setFilecharset(autoDsdSourceTask.getFileCharset());
autoSubTaskDsd.setFilepath(autoDsdSourceTask.getFilePath());autoSubTaskDsd.setFileseparator(autoDsdSourceTask.getFileSeparator());
autoSubTaskDsd.setFilesuffix(autoDsdSourceTask.getFileSuffix());autoSubTaskDsd.setSyscode(autoDsdSourceTask.getSysCode());
autoSubTaskDsd.setSourcename(autoDsdSourceTask.getSourceName());autoSubTaskDsd.setAttribute1(autoDsdSourceTask.getAttribute1());
autoSubTaskDsd.setAttribute2(autoDsdSourceTask.getAttribute2());autoSubTaskDsd.setAttribute3(autoDsdSourceTask.getAttribute3());
autoSubTaskDsd.setCreatedBy(user.getUserId());autoSubTaskDsd.setCreationDate(new Date());
					autoSubTaskDsdMapper.insertSelective(autoSubTaskDsd);//插入子任务
				}
				/*** 导入导数单+创建目标和脱敏任务*/
		Map retMap = autoMaskingTaskService.AutoAddMaskingTask(autoTasks, autoDsdTask.getDsdCode(), user, autoDsdTask,"");
		//retMap.put("retCode", "0000");retMap.put("retMessage", "添加成功！");
		if(null!=retMap&&retMap.get("retCode").equals("0000")){
			logger.info("DsdCode=:"+autoDsdTask.getDsdCode()+"|ExecuteUserId=:"+autoDsdTask.getExecuteUserId()+"任务保存成功！");
		}else{
			String retMessage = (null==retMap?"返回信息为null，请联系系统管理员！":retMap.get("retMessage")+"");
			logger.info("DsdCode=:"+autoDsdTask.getDsdCode()+"|ExecuteUserId=:"+autoDsdTask.getExecuteUserId()+"任务保存异常！"+retMessage);
		}
	}
	
	public AutoTaskDsd getAutoDsdTaskByDsdCodeAndExecuteUserId(AutoDsdTask autoDsdTask){
		String dsdCode = autoDsdTask.getDsdCode();
		String executeUserId = autoDsdTask.getExecuteUserId();
		return autoTaskDsdMapper.getAutoDsdTaskByDsdCodeAndExecuteUserId(dsdCode, executeUserId);
	}
	
	public List<Task> getTasksByDsdCodeAndExecuteUserId(AutoDsdTask autoDsdTask){
		String dsdCode = autoDsdTask.getDsdCode();
		String executeUserId = autoDsdTask.getExecuteUserId();
		List<Task> tasks = taskMapper.getTasksByDsdCodeAndExeUserid(dsdCode, executeUserId);
		if(null ==tasks || tasks.size()==0){
			logger.error("dsdCode==:"+dsdCode+"|executeUserId=:"+executeUserId+"tasks_is_null");
		}else{ logger.info("tasks.size()==:"+tasks.size()); }
		List<Task> newTasks = new ArrayList<Task>();
		if(null!= tasks && tasks.size()>=1){
			for(Task task:tasks){
				String task_id = task.getId();
				TaskStatusPro taskStatusPro = taskService.lookTaskStatus1(task_id);
				if(null!=taskStatusPro){
					logger.info("dsdCode=:"+dsdCode+"|executeUserId==:"+executeUserId+">>TaskProing()==:"+taskStatusPro.getTaskProing());	
					//备用字段1临时存进度。
					task.setAttribute1(taskStatusPro.getTaskProing());
				}
				newTasks.add(task);
			}
		}
		return newTasks;
	}


	public List<Map> getErrorTaskMailMaps(){
		/**-- 状态：0初始化；3执行中；4成功；5失败；9完成有失败;',
		 * -- TYPE T流转，F办结，W会签提交
		 * -- STATE   U未发送，F已发送
		 * -- NOTIFYMODE  M消息，S短信
		 * select atd.dsd_code,atd.status,atd.retmessage,atd.* from hd_auto_task_dsd atd where status in  (4,5)  and  attribute1='S'                                                                        0
		 * -- 状态：0初始化；1执行中；2失败；3成功；4暂停；5停止；6禁用
		 * select st.status,st.* from hd_scan_task st where st.scan_task_id in (
		 * select scan_task_id from hd_auto_sub_task_dsd where hd_auto_task_dsd_id = (
		 * select id from hd_auto_task_dsd atd where dsd_code=24))
		 * -- 状态：0初始化；1.预处理中;2预处理完成;3执行中；4成功；5失败；6暂停；7停止；9完成有失败;10预处理失败.
		 * select t.status,t.* from hd_task t where t.id in (
		 * select task_id from hd_auto_sub_task_dsd where hd_auto_task_dsd_id = (
		 * select id from hd_auto_task_dsd atd where dsd_code=24))*/
		String errorAutoTaskSQL = "select atd.dsd_code,atd.status,atd.retmessage,atd.executeUserId from hd_auto_task_dsd atd where status in  (5) " +
				" and atd.attribute1 is null";
		List<Map > errorAutoTaskMaps = parametersMapper.querySQL(errorAutoTaskSQL);
		List<Map > reultMaps = new ArrayList<>();
		reultMaps.addAll(errorAutoTaskMaps);

		errorAutoTaskSQL = "select ftp.created_by executeUserId,ftp.id dsd_code,CONCAT('下载tar包异常:',ftp.ATTRIBUTE1) retmessage,ftp.status from hd_auto_task_dsd dsd,hd_ftp_task ftp where dsd.dsd_code = ftp.id and ftp.ATTRIBUTE4 is null and ftp.status=3";
		errorAutoTaskMaps = parametersMapper.querySQL(errorAutoTaskSQL);
		reultMaps.addAll(errorAutoTaskMaps);

		errorAutoTaskSQL = "select atd.dsd_code,atd.executeUserId from hd_auto_task_dsd atd where status in  (4) and atd.attribute1 is null";
		errorAutoTaskMaps = parametersMapper.querySQL(errorAutoTaskSQL);
		StringBuffer querySQL = new StringBuffer();
		if(null != errorAutoTaskMaps){
			for(Map map:errorAutoTaskMaps){
			String dsdCode = (String)map.get("dsd_code");
			String executeUserId = (String)map.get("executeUserId");
				querySQL.setLength(0);
				querySQL.append("select task_id,scan_task_id from hd_auto_sub_task_dsd where hd_auto_task_dsd_id in (")
						.append("select id from hd_auto_task_dsd atd where dsd_code="+dsdCode+" and executeUserId='"+executeUserId+"')");
				List<Map> autoTaskMaps = parametersMapper.querySQL(querySQL.toString());
				querySQL.setLength(0);
				querySQL.append("select st.status from hd_scan_task st where st.scan_task_id in (")
				.append("select scan_task_id from hd_auto_sub_task_dsd where hd_auto_task_dsd_id in (")
				.append("select id from hd_auto_task_dsd atd where dsd_code="+dsdCode+" and executeUserId='"+executeUserId+"')")
				.append(" and created_by='"+executeUserId+"')");
				//status=3
				List<Map> scanTaskMaps = parametersMapper.querySQL(querySQL.toString());
				querySQL.setLength(0);
				if(null!=autoTaskMaps && null!=scanTaskMaps && scanTaskMaps.size()==autoTaskMaps.size()){
					//logger.info();
					for(Map map1 :scanTaskMaps){
						int status = (int)map1.get("status");
						//状态：0初始化；1执行中；2失败；3成功；4暂停；5停止；6禁用
						if(2==status){
							map1.put("dsd_code",dsdCode);map1.put("executeUserId",executeUserId);map1.put("retmessage","扫描任务异常！");
							reultMaps.add(map1);
							break;
						}
					}
				}else{
					//logger.info();
				}
				querySQL.append("select t.status,t.task_name,t.retmessage from hd_task t where t.id in (")
						.append(" select task_id from hd_auto_sub_task_dsd where hd_auto_task_dsd_id in (")
						.append(" select id from hd_auto_task_dsd atd where dsd_code="+dsdCode+" and executeUserId='"+executeUserId+"')")
						.append(" and created_by='"+executeUserId+"')");
				List<Map> maskingTaskMaps = parametersMapper.querySQL(querySQL.toString());
				//状态：0初始化；1.预处理中;2预处理完成;3执行中；4成功；5失败；6暂停；7停止；9完成有失败;10预处理失败.
				if(null!=autoTaskMaps && null!=maskingTaskMaps && maskingTaskMaps.size()==autoTaskMaps.size()){
					//logger.info();
					for(Map map1 :maskingTaskMaps){
						int status = (int)map1.get("status");
						//状态：0初始化；1.预处理中;2预处理完成;3执行中；4成功；5失败；6暂停；7停止；9完成有失败;10预处理失败.
						if(5==status||9==status||10==status){
							map1.put("dsd_code",dsdCode);map1.put("executeUserId",executeUserId);
							reultMaps.add(map1);
							break;
						}
					}
				}else{
					//logger.info();
				}
			}
		}
		logger.info(">reultMaps=:"+reultMaps.toString());
		return reultMaps;
	}


	//返回脱敏完成的任务
	public List<Map> getTaskMaps(){
		/**-- 状态：0初始化；3执行中；4成功；5失败；9完成有失败;',
		 * -- TYPE T流转，F办结，W会签提交
		 * -- STATE   U未发送，F已发送
		 * -- NOTIFYMODE  M消息，S短信
		 * select atd.dsd_code,atd.status,atd.retmessage,atd.* from hd_auto_task_dsd atd where status in  (4,5)  and  attribute1='S'                                                                        0
		 * -- 状态：0初始化；1执行中；2失败；3成功；4暂停；5停止；6禁用
		 * select st.status,st.* from hd_scan_task st where st.scan_task_id in (
		 * select scan_task_id from hd_auto_sub_task_dsd where hd_auto_task_dsd_id = (
		 * select id from hd_auto_task_dsd atd where dsd_code=24))
		 * -- 状态：0初始化；1.预处理中;2预处理完成;3执行中；4成功；5失败；6暂停；7停止；9完成有失败;10预处理失败.
		 * select t.status,t.* from hd_task t where t.id in (
		 * select task_id from hd_auto_sub_task_dsd where hd_auto_task_dsd_id = (
		 * select id from hd_auto_task_dsd atd where dsd_code=24))*/
		String successAutoTaskSQL = "";
		List<Map > successAutoTaskMaps = null;
		List<Map > reultMaps = new ArrayList<>();
		successAutoTaskSQL = "select atd.dsd_code,atd.executeUserId,atd.attribute2,status from hd_auto_task_dsd atd," +
				"(select a.DSDCODE,b.NODENAME from a_daoshudan a,wf_instance b where a.instanceid=b.instanceid  and nodename='执行脱敏程序') dsd " +
				"where atd.dsd_code = dsd.dsdcode and status in  (4) and atd.attribute2 is null";
		logger.info("成功导数单的=SQL=："+successAutoTaskSQL);
		successAutoTaskMaps = parametersMapper.querySQL(successAutoTaskSQL);
		StringBuffer querySQL = new StringBuffer();
		if(null != successAutoTaskMaps){  //待提交脱敏复核的导数单
			for(Map map:successAutoTaskMaps){
				String dsdCode = (String)map.get("dsd_code");
				String executeUserId = (String)map.get("executeUserId");
				querySQL.setLength(0);//通过导数单编号跟执行人查出所有的扫描任务ID跟脱敏任务ID
				querySQL.append("select task_id,scan_task_id from hd_auto_sub_task_dsd where hd_auto_task_dsd_id in (")
						.append("select id from hd_auto_task_dsd atd where dsd_code="+dsdCode+" and executeUserId='"+executeUserId+"')");
				String autoSql = querySQL.toString();
				List<Map> autoTaskMaps = parametersMapper.querySQL(querySQL.toString());
				querySQL.setLength(0);//通过导数单编号跟执行人查出所有的扫描任务的状态
				querySQL.append("select st.status from hd_scan_task st where st.scan_task_id in (")
						.append("select scan_task_id from hd_auto_sub_task_dsd where hd_auto_task_dsd_id in (")
						.append("select id from hd_auto_task_dsd atd where dsd_code="+dsdCode+" and executeUserId='"+executeUserId+"'))");
						//.append(" and created_by='"+executeUserId+"')");
				String scanSql = querySQL.toString();
				//status=3
				List<Map> scanTaskMaps = parametersMapper.querySQL(querySQL.toString());
				querySQL.setLength(0);//扫描任务的数量与自动脱敏子任务的数量一致
				if(null!=autoTaskMaps && null!=scanTaskMaps && scanTaskMaps.size()==autoTaskMaps.size()){
					//logger.info();
					for(Map map1 :scanTaskMaps){
						int status = (int)map1.get("status");
						//状态：0初始化；1执行中；2失败；3成功；4暂停；5停止；6禁用
						if(2==status){
							map1.put("dsd_code",dsdCode);map1.put("executeUserId",executeUserId);map1.put("retmessage","扫描任务异常！");
						//	reultMaps.add(map1);
							break;
						}else{

						}
					}
				}else{
					logger.error("扫描任务的数量与自动脱敏子任务的数量不一致!dsdCode=:"+dsdCode+"|executeUserId=:"+executeUserId);
					logger.error("扫描任务不一致!autoSql=:"+autoSql);
					logger.error("扫描任务不一致!scanSql=:"+scanSql);
					 continue; //继续下一个
				}
				querySQL.setLength(0);//通过导数单编号跟执行人查出所有的脱敏任务及返回信息
				querySQL.append("select t.status,t.task_name,t.retmessage from hd_task t where t.id in (")
						.append(" select task_id from hd_auto_sub_task_dsd where hd_auto_task_dsd_id in (")
						.append(" select id from hd_auto_task_dsd atd where dsd_code="+dsdCode+" and executeUserId='"+executeUserId+"'))");
					//	.append(" and created_by='"+executeUserId+"')");
				String taskSql = querySQL.toString();
				logger.info("成功的任务=SQL=："+querySQL);
				List<Map> maskingTaskMaps = parametersMapper.querySQL(querySQL.toString());
				//状态：0初始化；1.预处理中;2预处理完成;3执行中；4成功；5失败；6暂停；7停止；9完成有失败;10预处理失败.
				//脱敏任务的数量与自动脱敏子任务的数量一致
				if(null!=autoTaskMaps && null!=maskingTaskMaps && maskingTaskMaps.size()==autoTaskMaps.size()){
					boolean tag = true;
					//logger.info();
					for(Map map1 :maskingTaskMaps){
						int status = (int)map1.get("status");
						//状态：0初始化；1.预处理中;2预处理完成;3执行中；4成功；5失败；6暂停；7停止；9完成有失败;10预处理失败.
						if(5==status||7==status||9==status||10==status){
							map1.put("dsd_code",dsdCode);map1.put("executeUserId",executeUserId);
						//	reultMaps.add(map1);
							tag = false;
							continue;
						}else if (4==status){
							//成功的任务！
						/*	Map successTaskMap = new HashMap();
							successTaskMap.put("dsdCode",dsdCode);
							successTaskMap.put("executeUserId",executeUserId);
							reultMaps.add(successTaskMap);*/
						}else{
							tag = false;
							continue;
						}
					}
					if(tag){//都成功，没有执行中获取其他状态的认为导数单可以提交复核
						Map successTaskMap = new HashMap();
						successTaskMap.put("dsdCode",dsdCode);
						successTaskMap.put("executeUserId",executeUserId);
						reultMaps.add(successTaskMap);
					}
				}else{
					logger.error("脱敏任务的数量与自动脱敏子任务的数量不一致!dsdCode=:"+dsdCode+"|executeUserId=:"+executeUserId);
					logger.error("脱敏任务不一致!autoSql=:"+autoSql);
					logger.error("脱敏任务不一致!taskSql=:"+taskSql);
					//logger.info();
				}
			}
		}
		logger.info(">成功的reultMaps=:"+reultMaps.toString());
		return reultMaps;
	}


	//返回脱敏完成的任务
	 public List<Map> getTaskMapsByDsdCodes(String dsdCodes){
		/**-- 状态：0初始化；3执行中；4成功；5失败；9完成有失败;',
		 * -- TYPE T流转，F办结，W会签提交
		 * -- STATE   U未发送，F已发送
		 * -- NOTIFYMODE  M消息，S短信
		 * select atd.dsd_code,atd.status,atd.retmessage,atd.* from hd_auto_task_dsd atd where status in  (4,5)  and  attribute1='S'                                                                        0
		 * -- 状态：0初始化；1执行中；2失败；3成功；4暂停；5停止；6禁用
		 * select st.status,st.* from hd_scan_task st where st.scan_task_id in (
		 * select scan_task_id from hd_auto_sub_task_dsd where hd_auto_task_dsd_id = (
		 * select id from hd_auto_task_dsd atd where dsd_code=24))
		 * -- 状态：0初始化；1.预处理中;2预处理完成;3执行中；4成功；5失败；6暂停；7停止；9完成有失败;10预处理失败.
		 * select t.status,t.* from hd_task t where t.id in (
		 * select task_id from hd_auto_sub_task_dsd where hd_auto_task_dsd_id = (
		 * select id from hd_auto_task_dsd atd where dsd_code=24))*/
		String successAutoTaskSQL = "";
		List<Map > successAutoTaskMaps = null;
		List<Map > reultMaps = new ArrayList<>();
		successAutoTaskSQL = "select atd.dsd_code,atd.executeUserId,atd.attribute2,status from hd_auto_task_dsd atd" +
				" where status in  (4) and atd.attribute2 is null";
		 //select atd.dsd_code,atd.executeUserId,atd.attribute2,status from hd_auto_task_dsd atd,(select a.DSDCODE,b.NODENAME
		 //from a_daoshudan a,wf_instance b where a.instanceid=b.instanceid  and nodename='执行脱敏程序') dsd
		// where atd.dsd_code = dsd.dsdcode and status in  (4) and atd.attribute2 is null
		logger.info("成功导数单的=SQL=："+successAutoTaskSQL);
		successAutoTaskMaps = parametersMapper.querySQL(successAutoTaskSQL);
		StringBuffer querySQL = new StringBuffer();
		if(null != successAutoTaskMaps){  //待提交脱敏复核的导数单
			logger.info("successAutoTaskMaps=:"+successAutoTaskMaps.toString());
			for(Map map:successAutoTaskMaps){
				String dsdCode = (String)map.get("dsd_code");
				if(dsdCodes.indexOf(dsdCode)<0){
					logger.info("dsdCodes=:"+dsdCodes+"中不包含"+dsdCode+"跳过！");
					continue;
				}else{

				}

				String executeUserId = (String)map.get("executeUserId");
				querySQL.setLength(0);//通过导数单编号跟执行人查出所有的扫描任务ID跟脱敏任务ID
				querySQL.append("select task_id,scan_task_id from hd_auto_sub_task_dsd where hd_auto_task_dsd_id in (")
						.append("select id from hd_auto_task_dsd atd where dsd_code="+dsdCode+" and executeUserId='"+executeUserId+"')");
				String autoSql = querySQL.toString();
				logger.info("通过导数单编号跟执行人查出所有的扫描任务ID跟脱敏任务ID=SQL=："+autoSql);
				List<Map> autoTaskMaps = parametersMapper.querySQL(querySQL.toString());
				querySQL.setLength(0);//通过导数单编号跟执行人查出所有的扫描任务的状态
				querySQL.append("select st.status from hd_scan_task st where st.scan_task_id in (")
						.append("select scan_task_id from hd_auto_sub_task_dsd where hd_auto_task_dsd_id in (")
						.append("select id from hd_auto_task_dsd atd where dsd_code="+dsdCode+" and executeUserId='"+executeUserId+"'))");
				//.append(" and created_by='"+executeUserId+"')");
				String scanSql = querySQL.toString();
				logger.info("通过导数单编号跟执行人查出所有的扫描任务的状态=SQL=："+scanSql);
				//status=3
				List<Map> scanTaskMaps = parametersMapper.querySQL(querySQL.toString());
				querySQL.setLength(0);//扫描任务的数量与自动脱敏子任务的数量一致
				if(null!=autoTaskMaps && null!=scanTaskMaps && scanTaskMaps.size()==autoTaskMaps.size()){
					//logger.info();
					for(Map map1 :scanTaskMaps){
						int status = (int)map1.get("status");
						//状态：0初始化；1执行中；2失败；3成功；4暂停；5停止；6禁用
						if(2==status){
							map1.put("dsd_code",dsdCode);map1.put("executeUserId",executeUserId);map1.put("retmessage","扫描任务异常！");
							//	reultMaps.add(map1);
							break;
						}else{

						}
					}
				}else{
					logger.error("扫描任务的数量与自动脱敏子任务的数量不一致!dsdCode=:"+dsdCode+"|executeUserId=:"+executeUserId);
					logger.error("扫描任务不一致!autoSql=:"+autoSql);
					logger.error("扫描任务不一致!scanSql=:"+scanSql);
					continue; //继续下一个
				}
				querySQL.setLength(0);//通过导数单编号跟执行人查出所有的脱敏任务及返回信息
				querySQL.append("select t.status,t.task_name,t.retmessage from hd_task t where t.id in (")
						.append(" select task_id from hd_auto_sub_task_dsd where hd_auto_task_dsd_id in (")
						.append(" select id from hd_auto_task_dsd atd where dsd_code="+dsdCode+" and executeUserId='"+executeUserId+"'))");
				//	.append(" and created_by='"+executeUserId+"')");
				String taskSql = querySQL.toString();
				logger.info("成功的任务=SQL=："+querySQL);
				List<Map> maskingTaskMaps = parametersMapper.querySQL(querySQL.toString());
				//状态：0初始化；1.预处理中;2预处理完成;3执行中；4成功；5失败；6暂停；7停止；9完成有失败;10预处理失败.
				//脱敏任务的数量与自动脱敏子任务的数量一致
				if(null!=autoTaskMaps && null!=maskingTaskMaps && maskingTaskMaps.size()==autoTaskMaps.size()){
					boolean tag = true;
					//logger.info();
					for(Map map1 :maskingTaskMaps){
						int status = (int)map1.get("status");
						//状态：0初始化；1.预处理中;2预处理完成;3执行中；4成功；5失败；6暂停；7停止；9完成有失败;10预处理失败.
						if(5==status||7==status||9==status||10==status){
							map1.put("dsd_code",dsdCode);map1.put("executeUserId",executeUserId);
							//	reultMaps.add(map1);
							tag = false;
							continue;
						}else if (4==status){
							//成功的任务！
							Map successTaskMap = new HashMap();
							successTaskMap.put("dsdCode",dsdCode);
							successTaskMap.put("executeUserId",executeUserId);
							reultMaps.add(successTaskMap);
						}else{
							tag = false;
							continue;
						}
					}
					if(tag){//都成功，没有执行中获取其他状态的认为导数单可以提交复核
						Map successTaskMap = new HashMap();
						successTaskMap.put("dsdCode",dsdCode);
						successTaskMap.put("executeUserId",executeUserId);
						reultMaps.add(successTaskMap);
					}
				}else{
					logger.error("脱敏任务的数量与自动脱敏子任务的数量不一致!dsdCode=:"+dsdCode+"|executeUserId=:"+executeUserId);
					logger.error("脱敏任务不一致!autoSql=:"+autoSql);
					logger.error("脱敏任务不一致!taskSql=:"+taskSql);
					//logger.info();
				}
			}
		}
		logger.info(">成功的reultMaps=:"+reultMaps.toString());
		return reultMaps;
	}

	/**
	 * 更新分行任务状态
	 * @param dsdcode
	 * @param executeUserId
	 * @return
	 */
	public int updateAutoTaskState(String dsdcode,String executeUserId){
		String updateSQL = "update hd_auto_task_dsd set attribute2='U' where dsd_code='"+dsdcode+"' and executeUserId='"+executeUserId+"'";
		return  parametersMapper.executeSQL(updateSQL);
	}
}
