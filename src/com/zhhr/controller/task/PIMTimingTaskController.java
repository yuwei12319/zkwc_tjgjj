package com.zhhr.controller.task;

import com.core.mask.TableTaskManager;
import com.core.mask.TaskManager;
import com.core.pool.ThreadPool;
import com.core.utils.*;
import com.file.mask.TableTimingFileToFileJob;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.zhhr.controller.BaseController;
import com.zhhr.controller_http.APIHttpClient;
import com.zhhr.dao.*;
import com.zhhr.entity.*;
import com.zhhr.service.*;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.SpringUtil;
import com.zhhr.util.TaskStatusContants;
import com.zhhr.util.UUIDUtil;
import groovy.json.StringEscapeUtils;
import org.apache.log4j.Logger;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import javax.annotation.Resource;
import javax.servlet.ServletContext;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.UnsupportedEncodingException;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.SQLException;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/**
 * @author Administrator
 */
@Controller
// http://ip:8080/hdm/maskingTask/search?
// username=11111& masking_key=47C9E595-15B9-BE72-BE7D-8D77E522A754&
// timestamp=132099090989&format=json&sign=423010771B2D6ABFB05478B6FB2952EC
// &data= {}
@RequestMapping("/PIMtimingTask")
public class PIMTimingTaskController extends BaseController {
	private static Logger logger = Logger.getLogger(PIMTimingTaskController.class);
	private static final long serialVersionUID = -1865136073382067029L;
	private static final String SESSIONKEY="HFZHHR9NFd2H8i9C";
	@SuppressWarnings("unused")
	private ServletContext context;
	@Resource
	private TaskService taskService;
	@Resource
	private SourceTargetDefService sourceTargetDefService;
	@Resource
	private TableTaskService tableTaskService;
	@Resource
	private UsersService userskService;
	@Resource
	private TableTaskMapper tableTaskMapper;
	@Resource
	private TableColumnsTaskMapper tableColumnsTaskMapper;
	@Resource
	private AutoMaskingTaskService autoMaskingTaskService;
	@Resource
	private   SourceTargetDefMapper sourceTargetDefMapper;
	@Resource
	private SourceUserMapper sourceUserMapper;
	@Resource
	private   AutoSubTaskDsdMapper autoSubTaskDsdMapper;
	@Resource
	private ParametersMapper   parametersMapper;
	@Resource
	private ElementSearchDetailsService elementSearchDetailsService;

	@Resource
	private ScanResultsService scanResultsService;

	@RequestMapping("/timingDayTask")
	public void timingDayTask(HttpServletResponse response, @RequestBody String entity,
							  @RequestParam(required = true, defaultValue = "") String taskName,//1.任务名
							  @RequestParam(required = true, defaultValue = "") String tableName,//2.文件名
							  @RequestParam(required = true, defaultValue = "") String runTime,//3.文件轮询时间（分钟）
							  @RequestParam(required = true, defaultValue = "") Integer outTime,//4.文件超时时间(天)
							  @RequestParam(required = true, defaultValue = "") String dateType,//5.文件类型【日频，月频】
							  @RequestParam(required = true, defaultValue = "") String retmessage,//6.返回信息
							  @RequestParam(required = true, defaultValue = "") String sysCode,//7.系统code
							  @RequestParam(required = true, defaultValue = "") String executeDate//8.执行日期
	) {

		logger.info("executeDate==:"+tableName+executeDate+"开始！");

		String execute_date = null,outDate = null,nowDate = null;
		execute_date = executeDate;
		outTime = outTime+1;
		try {
			//SimpleDateFormat sdf1 = new SimpleDateFormat("yyyyMMdd");
			//execute_date = sdf1.format(new Date());
			logger.info("execute_date==:"+execute_date);
			//-----------------------------------------------------------------------------------------start---
			executeTask(response,outTime, taskName, runTime, tableName, sysCode, execute_date, retmessage,"日频");
			//------------------------------------------------------------------------------------------end----
		}catch(Exception e){
			e.printStackTrace();
			logger.error("日频date==:" + execute_date + "文件自动脱敏！taskName=:" + taskName + "|runTime=:" + runTime  + "|tableName=:" + tableName+"|retmessage=:" + e.getMessage());
			response.setContentType("text/html;charset=UTF-8");
			//outControlMString("var="+retmessage);
			outControlMString(response,"ret=-1error！retmessage=:" + e.getMessage()+"_timingDay");
		}
	}

	@RequestMapping("/timingMonthTask")
	public void timingMonthTask(HttpServletResponse response,@RequestBody String entity,
									   @RequestParam(required = true, defaultValue = "") String taskName,//1.任务名
									   @RequestParam(required = true, defaultValue = "") String tableName,//2.文件名
									   @RequestParam(required = true, defaultValue = "") String runTime,//3.文件轮询时间（分钟）
									   @RequestParam(required = true, defaultValue = "") int outTime,//4.文件超时时间(天)
									   @RequestParam(required = true, defaultValue = "") String dateType,//5.文件类型【日频，月频】
									   @RequestParam(required = true, defaultValue = "") String retmessage,//6.返回信息
								  	  @RequestParam(required = true, defaultValue = "") String sysCode//7.系统code
	) {
		String execute_date = null,date = null,outDate = null,nowDate = null, month = null;
		outTime = outTime+1;
		try {
			execute_date =getLastMaxMonthDate();
			//-----------------------------------------------------------------------------------------start---
			executeTask(response,outTime, taskName, runTime, tableName, sysCode, execute_date, retmessage,"月频");
			//------------------------------------------------------------------------------------------end----
		}catch(Exception e){
			e.printStackTrace();
			logger.error("月频date==:" + date + "月频文件自动脱敏！taskName=:" + taskName + "|runTime=:" + runTime  + "|tableName=:" + tableName+"|retmessage=:" + e.getMessage());
			response.setContentType("text/html;charset=UTF-8");
			//outControlMString("var="+retmessage);
			outControlMString(response,"ret=-1error！月频retmessage=:" + e.getMessage()+"_timingMonth");
		}
	}

	@RequestMapping("/dayTask")
	public void dayTask(HttpServletResponse response,@RequestBody String entity,
							  @RequestParam(required = true, defaultValue = "") String taskName,//1.任务名
							  @RequestParam(required = true, defaultValue = "") String tableName,//2.文件名
							  @RequestParam(required = true, defaultValue = "") String runTime,//3.文件轮询时间（分钟）
							  @RequestParam(required = true, defaultValue = "") Integer outTime,//4.文件超时时间(天)
							  @RequestParam(required = true, defaultValue = "") String dateType,//5.文件类型【日频，月频】
							  @RequestParam(required = true, defaultValue = "") String retmessage,//6.返回信息
							  @RequestParam(required = true, defaultValue = "") String sysCode,//7.系统code
						@RequestParam(required = true, defaultValue = "") String execute_date//8.执行时间
	) {
		String outDate = null,nowDate = null;
		outTime = outTime+1;
		try {
			//-----------------------------------------------------------------------------------------start---
			executeTask(response,outTime, taskName, runTime, tableName, sysCode, execute_date, retmessage,"按日期");
			//------------------------------------------------------------------------------------------end----
		}catch(Exception e){
			e.printStackTrace();
			logger.error("按日期date==:" + execute_date + "文件自动脱敏！taskName=:" + taskName + "|runTime=:" + runTime  + "|tableName=:" + tableName+"|retmessage=:" + e.getMessage());
			response.setContentType("text/html;charset=UTF-8");
			//outControlMString("var="+retmessage);
			outControlMString(response,"ret=-1error！retmessage=:" + e.getMessage()+"_exeDay");
		}
	}

	private void executeTask(HttpServletResponse response,int outTime,String taskName,String runTime,String tableName,String sysCode,String execute_date,
							 String retmessage,String timeType) throws Exception{
		{//DLA_DDP_O_CRE_BUSINESS_APPROVE_20220809.datcreateHeaderAndFile
			String file_u = ParamUtil.getParamValue("SJH_file_u");//文件名后面会不会加后缀。
			file_u = (null==file_u || file_u.trim().equals("")?"":file_u);
			String date = null;
			String outDate = null;
			String nowDate = null;
			outTime = outTime+1;
				SimpleDateFormat sdf1 = new SimpleDateFormat("yyyyMMdd");
				date = execute_date;
				outDate = addDate(date,outTime);
				logger.info(timeType+"date==:" + date +"|超时时间=："+outDate+ "|文件自动脱敏！taskName=:" + taskName + "|runTime=:" + runTime + "分钟|retmessage=:" + retmessage + "|tableName=:" + tableName);
				int sleepTime = Integer.valueOf(runTime);sleepTime=sleepTime*60*1000;
				//-----------------------------------------------------------------------------------------start---
				Task task = taskService.selectByTaskName(taskName);
				if(null == task){
					logger.error("任务名【"+taskName+"]为空！");
					//throw new Exception("任务名【"+taskName+"]为空！");
					outControlMString(response,"ret=-1error任务名【"+taskName+"]为空！"+timeType);
					return;
				}
				//通过任务id跟表名获取主表任务的id。
				String oldTable_id = tableTaskService.getTableIdByTaskIdAndTableName(task.getId(), tableName);
				String original_table_id = oldTable_id;
				TableTask tableTask = tableTaskService.selectByPrimaryKey(oldTable_id);
				SourceTargetDef sourceDef = sourceTargetDefService.selectByPrimaryKey(task.getSourceId());
				SourceTargetDef targetDef = sourceTargetDefService.selectByPrimaryKey(task.getTargetId());
			//同步敏感信息-------------------------------------------------------------------------------
			String  syncTag = ParamUtil.getParamValue("syncElementTag");//向元数据同步敏感信息表示true同步，其他不同步。
			String retMessage ="";
			Map syncColMap = null;
			if(null != syncTag && syncTag.equals("Y")){
				logger.info(tableName+"同步敏感信息开始！");
				Map retMap = syncElement(task,tableName,tableTask.getTableOwner(),sysCode);//同步更新扫描结果
				 retMessage = (String)retMap.get("retMessage");
				 syncColMap = (Map)retMap.get("syncCol");
				if("0000"!=retMessage){
					throw new Exception(retMessage);
				}
			}else{
				logger.info(tableName+"不同步敏感信息！");
			}

				//生成文件，头文件和内容文件  主文件头
				Map fileRetMap = createHeaderAndFile(tableName,sourceDef.getFileSuffix() );
			retMessage = (String)fileRetMap.get("retMessage");
			if("0000"!=retMessage){
				throw new Exception(retMessage);
			}
			if(null != syncTag && syncTag.equals("Y")) {//向元数据同步敏感信息表示true同步，才校验
				logger.info(tableName+"同步敏感信息！开始校验字段");
				Map dataColMap = (Map) fileRetMap.get("colMap");
				retMessage = checkSyncDataCol(tableName, syncColMap, dataColMap);//校验元数据中的列信息与数据湖中列信息
				if ("0000" != retMessage) {
					throw new Exception(retMessage);
				}
			}else{
				logger.info(tableName+"不同步敏感信息！不校验字段");
			}

				//表任务预处理
			tablePreRun( task, tableTask, sourceDef, targetDef);
				//同步敏感信息
		//	syncElement(task,tableName,tableTask.getTableOwner(),sysCode);

			String fileSuffix = sourceDef.getFileSuffix();
				String filePath1 = sourceDef.getFilePath();
				//每天复制一个表任务
				String newTableId = UUIDUtil.getUUID();
				String newTableName = "";
				if (null != fileSuffix && !fileSuffix.trim().equals("")) {
					newTableName = tableName.replace(filePath1,filePath1+sysCode+"_");
					newTableName =newTableName.replace(sourceDef.getFileSuffix(), file_u+"_"+date + fileSuffix);
				} else {
					newTableName = tableName.replace(filePath1,filePath1+sysCode+"_");
					newTableName = newTableName + file_u+"_"+date;
				}
				logger.info(timeType+"date==:" + date +"|超时时间=："+outDate+ "|文件自动脱敏！taskName=:" + taskName + "|runTime=:" + runTime + "分钟|retmessage=:" + retmessage + "|tableName=:" + tableName+"|newTableName=:"+newTableName);
				oldTable_id = tableTaskService.getTableIdByTaskIdAndTableName(task.getId(), newTableName);
				if(null!=oldTable_id && !oldTable_id.trim().equals("")){

					TableTask tableTask1 = tableTaskService.selectByPrimaryKey(oldTable_id);
					if(null!=tableTask1 && tableTask1.getStatus()!=4){
						logger.error(timeType+"date==:" + date + "文件自动脱敏！taskName=:" + taskName + "|tableName=:" + tableName+"|newTableName="+newTableName+"任务已存在,状态为非成功！");
						runTask(response,tableTask1.getTableId(),task,sourceDef,fileSuffix,timeType,original_table_id
								,tableTask1,newTableName,date,outDate,taskName,runTime,null,retmessage,tableName);
						return;
					}else{
						response.setContentType("text/html;charset=UTF-8");
						logger.error(timeType+"date==:" + date + "文件自动脱敏！taskName=:" + taskName + "|tableName=:" + tableName+"|newTableName="+newTableName+"任务已存在或任务已经成功！");
						//outControlMString("var="+retmessage);
						outControlMString(response,"ret=-1error"+newTableName+"_task_is_exist_or_success！"+timeType);
						return ;
					}


				}

			//生成文件，头文件和内容文件  子文件头
		//	 createHeaderAndFile(newTableName,sourceDef.getFileSuffix() );//


				FileUtils FileUtils = new FileUtils();
				while (!FileUtils.isFile(newTableName)) {//文件不存在
					logger.error(timeType+newTableName + "不存在！");
					try {
						Thread.sleep(sleepTime);
					} catch (InterruptedException e) {
						e.printStackTrace();
					}
					nowDate = sdf1.format(new Date());
					if(Integer.parseInt(nowDate) >= Integer.parseInt(outDate)){
						logger.error("ret=-1error"+newTableName+"文件未取到，任务已经超时！"+timeType);
						response.setContentType("text/html;charset=UTF-8");
						outControlMString(response,"ret=-1error"+newTableName+"_file_is_not_exsit,timeout！"+timeType);
						return;
					}

				}
				tableTask.setTableId(newTableId);
				tableTask.setTableName(newTableName);
				tableTask.setStatus(2);
				tableTaskMapper.insert(tableTask);
				List<TableColumnsTask> cols1 = tableColumnsTaskMapper.getTableColumnsTaskListByTableId(original_table_id);
				if(null !=cols1 && cols1.size()>=1){
					String separator = sourceDef.getFileSeparator();
					separator = FileUtils.getFileSeparator(separator);
					if(cols1.size()==1){
						TableColumnsTask tableColumnsTask = cols1.get(0);
						if(tableTask.getBussineType().trim().equals("MOVE")){//迁移的表任务

							cols1 = new ArrayList<TableColumnsTask>();
							try {
								Map<String,String> colMap = FileUtils.getFristMapByFile(newTableName,sourceDef.getFileCharset(),separator);
								tableColumnsTaskMapper.deleteByTableId(original_table_id);
								int i=1;
								for (Map.Entry<String,String> entry : colMap.entrySet()) {
									String colName = entry.getKey();
									String columnid = UUIDUtil.getUUID();
									logger.info(timeType+"newTableId==:"+newTableId+"|columnid=:"+columnid+"|colName=:"+colName);
									tableColumnsTask.setColumnId(columnid);
									tableColumnsTask.setColumnName(colName);
									tableColumnsTask.setSeq(i++);
									cols1.add(tableColumnsTask);
									tableColumnsTaskMapper.insert(tableColumnsTask);

								}

							} catch (Exception e) {
								e.printStackTrace();
								response.setContentType("text/html;charset=UTF-8");
								logger.error(newTableName+e.getMessage());
								//outControlMString("var="+retmessage);
								outControlMString(response,"ret=-1error"+e.getMessage());
								return;
							}
						}
					}else{

						//------------------复制主任务预处理的列信息--start-----------------------------------------------------------------------------
						int i=1;
						int j=0;
						for(TableColumnsTask tableColumnsTask :cols1){
							j=i++;
							String columnid = UUIDUtil.getUUID();
//							logger.info(timeType+"newTableId==:"+newTableId+"|columnid=:"+columnid+"|ColumnName=:"+tableColumnsTask.getColumnName());
							tableColumnsTask.setColumnId(columnid);
							tableColumnsTask.setTableId(newTableId);
							//tableColumnsTask.setColumnName("NAME"+j);
							tableColumnsTask.setSeq(j);
							tableColumnsTaskMapper.insert(tableColumnsTask);
						}
						//----------------复制主任务预处理的列信息--end----------------------------------------------------------------------------------

						try {
							Map<String,String> colMap = FileUtils.getFristMapByFile(newTableName,sourceDef.getFileCharset(),separator);
							logger.info(timeType+"date==:" + date +"|超时时间=："+outDate+ "|文件自动脱敏！taskName=:" + taskName + "|runTime=:" + runTime + "分钟|retmessage=:" + retmessage + "|tableName=:" + tableName+"|newTableName=:"+newTableName
							+"colMap.size()==:"+colMap.size()+"|cols1.size()=:"+cols1.size()
							);
							if(colMap.size()!=cols1.size() && colMap.size()!=0){//colMap.size()==0时是空文件。
								response.setContentType("text/html;charset=UTF-8");
								tableTask.setStatus(TaskStatusContants.TABLE_TASK_STATUS_FAILURE);
								tableTask.setRetmessage(newTableName+"文件列数与实际不一致！文件列数＝："+colMap.size()+"|任务[库中]列数＝："+cols1.size());
								tableTaskMapper.updateByPrimaryKey(tableTask);
								logger.error(newTableName+"文件列数与实际不一致！文件列数＝："+colMap.size()+"|任务[库中]列数＝："+cols1.size());
								//outControlMString("var="+retmessage);
								outControlMString(response,"ret=-1error__colSizeError_fileColSize=："+colMap.size()+"|taskColSize=："+cols1.size());
								return;
							}
						} catch (Exception e) {
							e.printStackTrace();
							response.setContentType("text/html;charset=UTF-8");
							logger.error(newTableName+e.getMessage());
							//outControlMString("var="+retmessage);
							outControlMString(response,"ret=-1error"+e.getMessage());
							return;
						}
					}

				}else{
					logger.error(timeType+"oldTable_id=："+oldTable_id+"获取列信息为空！");
				}

			runTask(response,newTableId,task,sourceDef,fileSuffix,timeType,original_table_id
					,tableTask,newTableName,date,outDate,taskName,runTime,null,retmessage,tableName);

		}
	}

	/**
	 * 执行任务
	 * @param newTableId  新的文件任务ID
	 * @param task
	 * @param sourceDef
	 * @param fileSuffix
	 * @param timeType
	 * @param original_table_id   久的主文件任务ID
	 * @param tableTask_old
	 * @param newTableName
	 * @param date
	 * @param outDate
	 * @param taskName
	 * @param runTime
	 * @param separator
	 * @param retmessage
	 * @param tableName
	 */
	private  void runTask(HttpServletResponse response,String newTableId, Task task, SourceTargetDef sourceDef,String fileSuffix,
						  String timeType,String original_table_id
	,TableTask tableTask_old,String newTableName,String date,String outDate,
						  String taskName,String runTime,String separator,
						  String retmessage,String tableName){
		separator = sourceDef.getFileSeparator();
		separator = FileUtils.getFileSeparator(separator);
		List<TableColumnsTask> cols1 = tableColumnsTaskMapper.getTableColumnsTaskListByTableId(original_table_id);
		/*if(null !=cols1 && cols1.size()>=1) {
			logger.info(timeType+"date==:" + date +"|超时时间=："+outDate+ "|文件自动脱敏！taskName=:"
					+ taskName + "|runTime=:" + runTime + "分钟|retmessage=:" + retmessage +
					"|tableName=:" + tableName+"|newTableName=:"+newTableName
			+"null!="+(null !=cols1 && cols1.size()>=1)
			);
			separator = FileUtils.getFileSeparator(separator);
			if (cols1.size() == 1) {
				TableColumnsTask tableColumnsTask = cols1.get(0);
				if (tableTask_old.getBussineType().trim().equals("MOVE")) {//迁移的表任务
				}
			}
		}else{
			try {
				Map<String,String> colMap = FileUtils.getFristMapByFile(newTableName,sourceDef.getFileCharset(),separator);
				logger.info(timeType+"date==:" + date +"|超时时间=："+outDate+ "|文件自动脱敏！taskName=:" + taskName + "|runTime=:" + runTime + "分钟|retmessage=:" + retmessage + "|tableName=:" + tableName+"|newTableName=:"+newTableName
						+"colMap.size()==:"+colMap.size()+"|cols1.size()=:"+cols1.size()
				);
				if(colMap.size()!=cols1.size() && colMap.size()!=0){//colMap.size()==0时是空文件。
					response.setContentType("text/html;charset=UTF-8");
					logger.error(newTableName+"文件列数与实际不一致！文件列数＝："+colMap.size()+"|任务列数＝："+cols1.size());
					//outControlMString("var="+retmessage);
					outControlMString("ret=-1error__colSizeError_fileColSize=："+colMap.size()+"|taskColSize=："+cols1.size());
					return;
				}
			} catch (Exception e) {
				e.printStackTrace();
				response.setContentType("text/html;charset=UTF-8");
				logger.error(newTableName+e.getMessage());
				//outControlMString("var="+retmessage);
				outControlMString("ret=-1error"+e.getMessage());
				return;
			}
		}*/

		try {
			Map<String,String> colMap = FileUtils.getFristMapByFile(newTableName,sourceDef.getFileCharset(),separator);
			logger.info(timeType+"date==:" + date +"|超时时间=："+outDate+ "|文件自动脱敏！taskName=:" + taskName + "|runTime=:" + runTime + "分钟|retmessage=:" + retmessage + "|tableName=:" + tableName+"|newTableName=:"+newTableName
					+"colMap.size()==:"+colMap.size()+"|cols1.size()=:"+cols1.size()
			);
			if(colMap.size()!=cols1.size() && colMap.size()!=0){//colMap.size()==0时是空文件。
				response.setContentType("text/html;charset=UTF-8");
				logger.error(newTableName+"文件列数与实际不一致！文件列数＝："+colMap.size()+"|任务【库里】列数＝："+cols1.size());
				//outControlMString("var="+retmessage);
				outControlMString(response,"ret=-1error__colSizeError_fileColSize=："+colMap.size()+"|taskColSize=："+cols1.size());
				return;
			}
		} catch (Exception e) {
			e.printStackTrace();
			response.setContentType("text/html;charset=UTF-8");
			logger.error(newTableName+e.getMessage());
			//outControlMString("var="+retmessage);
			outControlMString(response,"ret=-1error"+e.getMessage());
			return;
		}
		TableTask tableTask_new = tableTaskService.selectByPrimaryKey(newTableId);
		tableTask_old = tableTaskService.selectByPrimaryKey(original_table_id);
		try {
			//复制源头文件到子头文件
			logger.info("复制源头文件到子头文件"+tableTask_old.getTableName()+".header到"+tableTask_new.getTableName()+".header");
			FileUtils.copyFile(tableTask_old.getTableName()+".header",tableTask_new.getTableName()+".header");
		} catch (IOException e) {
			e.printStackTrace();
		}

		TableTask tableTask = null;
		if(null ==tableTask_new){
			tableTask = tableTask_old;
		}else{
			tableTask = tableTask_new;
		}
		newTableId = tableTask.getTableId();

		SourceTargetDef targetDef = sourceTargetDefService.selectByPrimaryKey(task.getTargetId());
		String filePath = tableTask.getTableName();
		String filesPath = sourceDef.getFilePath();//文件目录
		filesPath = StringUtils.getNewFilePath(filesPath);
		filePath = tableTask.getTableName();//文件全路径
		String fileName = FileUtils.getFileName(filesPath, filePath, fileSuffix);//文件名去掉后缀
		String cols = "";
		String USER_LOGIN =ParamUtil.getParamValue("TIMING_USER_LOGIN");
		Users users = userskService.selectByUserLogin(USER_LOGIN);
		//String realPath = request.getSession().getServletContext().getRealPath("");
		String realPath = ParamUtil.getParamValue("realPath");
		// /home/tuomin/hdmsweb/webapps/hdm
		String rulesPath = ParamUtil.getParamValue("LOG_FILE_PATH");
		;// 算法目录
		String interfaceUrl = realPath + "/WEB-INF/classes/beans/";//算法接口路径
		//String interfaceUrl=null;
		ThreadPool pool = null;

		TableTimingFileToFileJob TableTimingFileToFileJob = new TableTimingFileToFileJob(1,
				filePath, fileName, cols, sourceDef, targetDef, users, task,
				rulesPath, interfaceUrl, newTableId, pool, tableTask);
		ExecutorService service = Executors.newFixedThreadPool(1);
		service.execute(TableTimingFileToFileJob);
		service.shutdown();
		// 等待子线程结束，再继续执行下面的代码
		try {
			service.awaitTermination(Long.MAX_VALUE, TimeUnit.DAYS);
		} catch (InterruptedException e) {
			e.printStackTrace();
		}
		//------------------------------------------------------------------------------------------end----
		tableTask = tableTaskService.selectByPrimaryKey(newTableId);

		//if(null!=retmessage && "OK".equals(retmessage)){
		if (tableTask.getStatus() == 4) {//4是成功
			response.setContentType("text/html;charset=UTF-8");
			logger.info("retmessage=:ret=0success成功！"+timeType+tableTask.getTableName());
			//outControlMString("var="+retmessage);
			outControlMString(response,"ret=0success成功！"+timeType+tableTask.getTableName());
		} else {
			response.setContentType("text/html;charset=UTF-8");
			logger.error(timeType+"retmessage=:" + tableTask.getRetmessage()+"|TableStatus=:"+tableTask.getStatus());
			//outControlMString("var="+retmessage);
			outControlMString(response,"ret=-1error"+tableTask.getRetmessage()+"|TableStatus=:"+tableTask.getStatus()+timeType);
		}
	}

	/**
	 *
	 * @param date
	 * @param dayl
	 * @return
	 * @throws ParseException
	 */
	private static String addDate(String date,int dayl)  {
		long day = (int)dayl;
		SimpleDateFormat format = new SimpleDateFormat("yyyyMMdd");
		Date currdate = null;
		try {
			currdate = format.parse(date);
		} catch (ParseException e) {
			e.printStackTrace();
		}
		long time = currdate.getTime();//得到指定日期的毫秒数
		day = day*23*60*60*1000;//要加上的天数转换成毫秒数
		time+= day;
		Date date1 = new Date(time);//将毫秒数转换成日期
		String format1 = format.format(date1);
		return format1;
	}

	/**
	 *
	 * @return 当前日期的上个月的最后一天
	 */
	private static String getLastMaxMonthDate(){
		SimpleDateFormat dft = new SimpleDateFormat("yyyyMMdd");
		Calendar calendar = Calendar.getInstance();
		calendar.setTime(new Date());
		calendar.add(Calendar.MONTH,-1);
		calendar.set(Calendar.DAY_OF_MONTH,calendar.getActualMaximum(Calendar.DAY_OF_MONTH));
		return dft.format(calendar.getTime());
	}

	public static void main(String[] arg){
String fileName1 = "/data/shujuhu/O_TIS_IMAB_MASTER.dat";

		SimpleDateFormat sdf1 = new SimpleDateFormat("yyyyMMdd");
		Calendar c = Calendar.getInstance();
		c.setTime(new Date());
		c.add(c.DATE,-1);
		Date date = c.getTime();
		String execute_date = sdf1.format(date);

		System.out.println(">>execute_date==:"+execute_date);



		System.out.println(FileUtils.getFileName("",fileName1,".dat"));
		System.out.println(FileUtils.getEndFileName("",fileName1,".dat"));
		/*System.out.println("getLastMaxMonthDate()=:"+getLastMaxMonthDate());
		System.out.println(addDate("20220101",2));
		while(true){
			try{
				Thread.sleep(10*1000);
			}catch(Exception e){
				e.printStackTrace();
			}
			if(true){
				System.out.println("跳出来1111");
				return;
			}
			System.out.println("跳出来22222");
			break;
		}
		System.out.println("跳出来33333");*/
		/*String end = ".txt";
		String aa = "E://aa//test1"+end;
		String bb = aa.replace(end,"20221101"+end);
		System.out.println(bb);
		FileUtils FileUtis = new FileUtils();
		while(!FileUtis.isFile("E:/1234.txt")){
			try {
				Thread.sleep(5*1000);
			} catch (InterruptedException e) {
				e.printStackTrace();
			}
		}
		System.out.println("跳出循环！");*/
	}


	/**
	 *生成文件，头文件和内容文件
	 * @param fileName
	 */
	private Map createHeaderAndFile(String fileName,String suffix ){
		logger.info(fileName+"生成文件，头文件和内容文件开始！");
	//	select SCHEMA_name,table_name,COLUMN_NAME from V$USER_TAB_COLUMNS where SCHEMA_name='ODS' and
	//			table_name= 'O_TIS_IMAB_MASTER'
	//	sh curl220720.sh day SJH_O_TIS_IMAB_MASTER /data/shujuhu/O_TIS_IMAB_MASTER.dat 30 10 10.51.237.134 DLA_DDP
		String tableName = "";//表名
		String retMessage = "0000";

		Map<String,Object> retMap = new HashMap<>();//返回信息
		Map<String,String> colMap = null;//库中获取到的列map
		String sql = "";
		String tableOwner = ParamUtil.getParamValue("SJH_PIM_OWNER");//数据湖库名
		String sourceName = ParamUtil.getParamValue("SJH_PIM_SOURCE_NAME");//数据湖数据库
		//data/shujuhu/M_PIM_A_CIF_BASIC_DATA.dat
		tableName =	FileUtils.getEndFileName("",fileName,suffix);

		logger.info("tableName=:"+tableName);
		/*MML: F_、M_PIM_S
		MCL: G_
		BUM: A_、M_PIM_A
		MML共享层、MCL汇总层、BUM应用层
		F_、G_、A_ 是零售集市刚开始的命名规范
		M_PIM_S、M_PIM_A 是零售集市接入数据湖的命名规范
		*/
		if(tableName.indexOf("F_")==0 || tableName.indexOf("M_PIM_S")==0 ){
			logger.info("tableName=:"+tableName+"|tableOwner=mml");
			tableOwner="mml";
		}else if(tableName.indexOf("G_")==0){
			logger.info("tableName=:"+tableName+"|tableOwner=mcl");
			tableOwner="mcl";
		}else if(tableName.indexOf("A_")==0 || tableName.indexOf("M_PIM_A")==0){
			logger.info("tableName=:"+tableName+"|tableOwner=bum");
			tableOwner="bum";
		}

//		if(tableName.indexOf("F")==0){
//			tableOwner="FDM";
//		}else if(tableName.indexOf("G")==0){
//			tableOwner="GDM";
//		}else if(tableName.indexOf("R")==0){
//			tableOwner="RPT";
//		}

		ConnectionBroker conBro = new ConnectionBroker();
		SourceTargetDef sourceDef = sourceTargetDefService.selectByName(sourceName,"SOURCE","","");
		String sourceId = "";
		Connection con = null;
		try {
			//sql = "select COLUMN_NAME from V$USER_TAB_COLUMNS where " +
	//	"SCHEMA_name='"+tableOwner+"' and table_name= '"+tableName+"'";
			 sql = "select COLUMN_LIST from pub.DATA_DISPATCH_CONFIG WHERE DISP_SYSNAME='ddp' AND TABLE_NAME = '"+tableName+"' AND SCHEMA_NAME = '"+tableOwner+"' limit 1";
			//
			con = conBro.makeCirroDataConnection(sourceDef.getSourceTargetId());
			//colMap = DBUtils.queryColMap3(sql,con);
			String str = DBUtils.getColStr(sql,con);
			//retMap.put("colMap",colMap);
/*			StringBuffer cols = new StringBuffer("");
			for(Map.Entry<String,String> entry:colMap.entrySet()){
//				logger.info(entry.getKey() +"----" +entry.getValue());
				cols.append(entry.getValue()).append(StringEscapeUtils.unescapeJava("\001"));
			}
			String cols1 = cols.substring(0,cols.length()-1);*/
			logger.info("sql="+sql+"|str = :"+str);
//			String[] aa1 = str.split(" ");
//			String strNew = "";
//			for(int i=0;i<aa1.length;i++){
//				String bb =  aa1[i];
//				System.out.println("str["+i+"]=:"+bb);
//				if(bb.indexOf(",")>=0){
//					strNew = bb;
//				}
//			}

			String cols1 = str.replace(",",StringEscapeUtils.unescapeJava("\001"));
			logger.info(fileName+"|cols1----" +cols1);
			FileUtils.deleteFile(fileName);
			FileUtils.createNewFile(fileName);
			FileUtils.writeFileContent(fileName,cols1);//生成新的主文件
			FileUtils.deleteFile(fileName+".header");
			FileUtils.createNewFile(fileName+".header");
			FileUtils.writeFileContent(fileName+".header",cols1);//生成新的主文件的头文件
		} catch (Exception e) {
			e.printStackTrace();
			retMessage= fileName+"生成文件，头文件和内容文件异常！"+e.getMessage();
			logger.error(fileName+"生成文件，头文件和内容文件异常！"+e.getMessage());

		}finally{
			try {
				con.close();
			} catch (SQLException throwables) {
				throwables.printStackTrace();
			}
		}
		retMap.put("retMessage",retMessage);
		return retMap;
	}

	/**
	 * 主表任务预处理
	 */
	private void tablePreRun(Task task,TableTask tableTask,SourceTargetDef sourceDef,SourceTargetDef targetDef) {
		Long startTime = System.currentTimeMillis();
		logger.info(task.getTaskName() +"|"+ tableTask.getTableName()+"预处理开始!");
		TableTaskMapper ttm = (TableTaskMapper) SpringUtil.getBean("tableTaskMapper");
		TaskMapper tm = (TaskMapper) SpringUtil.getBean("taskMapper");
		TableColumnsTaskMapper tctm = (TableColumnsTaskMapper) SpringUtil.getBean("tableColumnsTaskMapper");
		String file_default_submit_num = ParamUtil.getParamValue("file_default_submit_num");
		//1.删除该表任务的历史预处理
		boolean historyPre = this.delHistoryTablePre(tableTask.getTableId());
	//	logger.debug(historyPre);
		//2.设置预处理状态为“预处理中”
		TableTaskManager.updateNullTableTaskStartDate(tableTask.getTableId());
		TableTaskManager.updateNullTableTaskEndDate(tableTask.getTableId());
		TableTaskManager.updateTableTaskStartDate(tableTask.getTableId(), new Date());
		TableTaskManager.updateTableTaskStatus(tableTask.getTableId(), 1); // 1=预处理中
		String source_fileCharset = sourceDef.getFileCharset();// 字符集
		String source_fileHeader = sourceDef.getFileHeader();// 文件头
		String source_filesPath = StringUtils.getNewFilePath(sourceDef.getFilePath());// 文件路径
		String source_fileSeparator = sourceDef.getFileSeparator();// 文件分割符
		String source_fileSuffix = sourceDef.getFileSuffix();// 文件后缀
		source_fileSeparator = FileUtils.getFileSeparator(source_fileSeparator);
		String target_filesPath = targetDef.getFilePath();// 文件路径
		String filePath = "";// 文件全路径
		String fileName = "";// 文件名
		long fileSize = 0L;
		String cols = "";// 列信息
		String[] colss = null;// 列信息
		String table_id = null;
		Helper helper = new Helper();
		Map scanResultsColsMap = null;// 扫描结果Map
		Map getTableScanResultsMap = null;// 扫描表用户结果
		try {
			scanResultsColsMap = helper.getScanResults(task.getScanTaskId(), "FILE");

			getTableScanResultsMap = helper.getTableScanResults(task.getScanTaskId(), "FILE");
		} catch (SQLException e1) {
			logger.error(task.getTaskName() +"|"+ tableTask.getTableName() + "预处理异常!"+e1.getMessage());
			task.setRetmessage("获取到的文件空!");
			return;
		}

		logger.info(">>扫描结果>scanResultsColsMap==:" + scanResultsColsMap);
		String scanRus = "";
		String elementId = "";
		filePath = tableTask.getTableName();
		fileName = FileUtils.getFileName(source_filesPath, filePath,source_fileSuffix);// 文件名去掉后缀
		fileSize = FileUtils.getFileSize(filePath);
		Date date = new Date();

		scanRus = source_filesPath + "^" + filePath;
		logger.info("getTableScanResultsMap=:"+getTableScanResultsMap+"|>>scanRus==:" + scanRus);

		elementId = (String) getTableScanResultsMap.get(scanRus);
		TableTask table = new TableTask();
		table.setTableId(tableTask.getTableId());
		table.setTableNo(tableTask.getTableNo());
		table.setTaskId(task.getId());
		table.setSourceId(sourceDef.getSourceTargetId());
		table.setTableName(filePath);
		table.setTableOwner(source_filesPath);
		table.setTargetTableOwner(target_filesPath);
		table.setTargetTableName(fileName);// 目标表和源表名称一样
		table.setSourceId(task.getSourceId());
		table.setTargetId(task.getTargetId());
		table.setSubmitNumber(Long.parseLong(file_default_submit_num));
		table.setSkipDirtyData(task.getSkipDirtyData());
		table.setMaskWay("7");// 文件脱敏
		table.setBussineType(elementId == null ? "MOVE" : "MASKING");
		table.setDisableStatus(0);
		table.setSeqLevel(5);
		table.setStatus(2);// 0初始化
		//table.setCreatedBy(users.getUserId());
		table.setCreatedBy("123");
		table.setCreationDate(date);
		table.setThreadCount(task.getThreadCount());
		table.setStoreSize(fileSize);
		table.setRetmessage("");
		table.setTargetCount(0l);
		ttm.updateByPrimaryKeySelective(table);
		// 有列名 按文件中的列信息获取
		try {
				cols = FileUtils.getfileColsByPath(filePath,source_fileHeader, source_fileSuffix, source_fileCharset, source_fileSeparator);
			if (null == cols || cols.trim().equals("")) {
				logger.error(task.getTaskName() +"|"+ tableTask.getTableName()+"预处理异常!列信息为空!!");
				return;
			}
			colss = cols.split(source_fileSeparator, -1);

			boolean maskTag = false;
			for (int j = 0; j < colss.length; j++) {
				scanRus = table.getTableName() + "^" + colss[j];
				//logger.info(">>scanRus==:" + scanRus);
				elementId = (String) scanResultsColsMap.get(scanRus);
				TableColumnsTask column = new TableColumnsTask();
column.setColumnId(UUIDUtil.getUUID());column.setSeq(j);column.setTableId(table.getTableId());column.setColumnName(colss[j]);column.setDataType("");column.setPkFlag("");// 是否为主键
column.setDataLength(0);column.setNullable("");column.setElementId(elementId);column.setCreatedBy("123");column.setCreationDate(date);column.setSynTag("N");
				//column.setCreatedBy(users.getUserId());
column.setDisableStatus(0);column.setBussineType(elementId == null ? "MOVE" : "MASKING");
				if (null != elementId) {
					maskTag= true;
					TemplateRelationMapper trm = (TemplateRelationMapper) SpringUtil.getBean("templateRelationMapper");
					ScanResultsMapper srm = (ScanResultsMapper) SpringUtil.getBean("scanResultsMapper");
					Map<String, String> map = trm.getSecurityRuleIdByElementId(task.getTemplateId(), elementId);
					column.setSecurityRuleId(map.get("securityRuleId"));// 算法id
					String elementName =	getElementNameBussineTypeColumn(srm, task.getScanTaskId(), source_filesPath, filePath, colss[j]);
					logger.info("ScanTaskId=:"+task.getScanTaskId()+"|source_filesPath=:"+source_filesPath+"|fileName=:"+filePath+"|colss[j]=:"+colss[j]+"|elementName=:"+elementName);
					column.setDescription(elementName);
				}
				try{
					tctm.insertSelective(column);
				}catch(Exception e){
					logger.error(table.getTableName()+"|"+table.getTableId()+"|"+colss[j]+"插入异常:"+e.getMessage());
				}

			}
			//没有涉敏字段改成迁移
			table.setBussineType(maskTag ? "MASKING":"MOVE");
			ttm.updateByPrimaryKeySelective(table);
			logger.info(task.getTaskName() +"|"+ tableTask.getTableName()+filePath + ">>cols>>::" + cols + "预处理完成!");
		} catch (Exception e) {
			logger.error(task.getTaskName() +"|"+ tableTask.getTableName()+filePath + ";retCode=9982;retMessage=获取列信息异常:" + e.getMessage());
			return;
		}
		TableTaskManager.updateTableTaskStatus(tableTask.getTableId(), 2); // 2=预处理完成
		Long endTime = System.currentTimeMillis();
		// 预处理结束时间
		TaskManager.updateTaskEndDate(task.getId(), new Date());
		TableTaskManager.updateTableTaskEndDate(tableTask.getTableId(), new Date());
		logger.info(task.getTaskName() +"|"+ tableTask.getTableName()+ "主任务预处理完成!用时:" + (endTime - startTime) / 1000 + "秒!");
	}
	/**
	 * 删除表任务历史预处理（按taskId删除历史预处理表和列）
	 * @param tableId
	 * @return
	 */
	public static boolean delHistoryTablePre(String tableId){
		//TableTaskMapper ttm = (TableTaskMapper)SpringUtil.getBean("tableTaskMapper");
		TableColumnsTaskMapper tctm = (TableColumnsTaskMapper)SpringUtil.getBean("tableColumnsTaskMapper");
		TablePartitionTaskMapper tptm =  (TablePartitionTaskMapper)SpringUtil.getBean("tablePartitionTaskMapper");
		tptm.deleteTablePartitionTaskByTableId(tableId);
		tctm.deleteByTableId(tableId);
		//ttm.deleteByPrimaryKey(tableId);
		return true;
	}

	/**
	 * 从扫描结果得到列业务（得到扫描elementid）
	 * @param srm
	 * @param scanTaskId
	 * @param tableOwner
	 * @param tableName
	 * @param columnName
	 * @return
	 */
	public String getElementNameBussineTypeColumn(ScanResultsMapper srm,
												  String scanTaskId, String tableOwner, String tableName,
												  String columnName) {
		String elementName = null;
		List<ScanResults> list = srm.getScanResultsByColumnName(scanTaskId, tableOwner, tableName, columnName);
		if (list.size() > 0) {
			ScanResults sr = list.get(0);elementName = sr.getElementName();
		}
		return elementName;
	}

	/**
	 * 从元数据系统同步表敏感信息,且将同步数据更新到扫描任务的扫描结果中
	 * @param tableName
	 * @param tableOwner
	 * @param sysCode
	 */
	private Map<String,Object> syncElement(Task task,String tableName,String tableOwner,String sysCode){
		String syncMessage = "";
		Map<String,Object> retMap = new HashMap<String,Object>();
		List<Map> syncMes = syncElementRun(tableName,tableOwner,sysCode);
		Map<String,String> colMap = new HashMap<String,String>();
		for(Map map:syncMes){
		logger.info("colname=:"+map.get("colname")+"|securitytype=:"+map.get("securitytype"));
			colMap.put((String)map.get("colname"),(String)map.get("colname"));
		}
		logger.info("syncMessage=="+syncMes);
		retMap.put("syncCol",colMap);
		String retMessage =	impElement(syncMes,task.getScanTaskId(),tableOwner,tableName);
		retMap.put("retMessage",retMessage);
		return retMap;
		//syncMessage = (null!= syncMes)?(String)syncMes.get("result"):"otherError";

	}

	private String impElement(List<Map> maps,String scanTaskId,String tableOwner,String tableName){
		//String securityRuleId = map.get("securityRuleId");
		String retMessage = "0000";
		List<ScanResults> list = new ArrayList<ScanResults>();
		List<ElementSearchDetails> elementList = elementSearchDetailsService.ajaxList();
		Map<String,String> eleMaps = new HashMap<String,String>();//敏感信息Map
		for(ElementSearchDetails elementList1 :elementList){
			eleMaps.put(elementList1.getElementName(),elementList1.getElementId());
		}
		eleMaps.put("null","");
		eleMaps.put("NULL","");

		for(Map map :maps){
			String id = UUIDUtil.getUUID();
			String colname = (String)map.get("colname");
			String securitytype = (String)map.get("securitytype");
			//logger.info("colname=:"+map.get("colname")+"|securitytype=:"+map.get("securitytype"));
			ScanResults scanResults = new ScanResults();
			scanResults.setScanResultsId(id); //扫描结果ID
			scanResults.setScanTaskId(scanTaskId); //扫描任务ID
			scanResults.setTableOwner(tableOwner); //用户
			scanResults.setTableName(tableName); //表名
			scanResults.setColumnName(colname);//列名
			scanResults.setElementName(securitytype);//敏感信息
			if(eleMaps.get(securitytype)==null){retMessage="敏感信息【"+securitytype+"]脱敏平台不存在！";
			return retMessage;}
			scanResults.setElementId((String)eleMaps.get(securitytype)); //敏感信息ID
	//		scanResults.setSelectedAlgorithm(securityRuleId); //脱敏算法ID
			scanResults.setScanDate(new Date()); //扫描日期
			scanResults.setStatus(3); // 状态  securitytype!=null 3  securitytype==null 5
			scanResults.setScanWay("1"); //扫描方式
			scanResults.setCreatedBy("123"); //创建的用户
			scanResults.setCreationDate(new Date()); //创建时间
			scanResults.setMatchingType(1);
			list.add(scanResults);
		}
		/*scanResults.setAttribute3(eleLevel);//敏感级别
		scanResults.setAttribute4(category);//敏感类别
		scanResults.setAttribute1(ss9);
		scanResults.setAttribute5(auditStates);//审核状态
		list.add(scanResults);*/

		try {
		scanResultsService.clearScanResults(scanTaskId);

			scanResultsService.insertAllData(list);
		} catch (Exception e) {
			logger.error("敏感信息入扫描结果=："+tableOwner+""+tableName+"异常信息："+e.getMessage());
			return "敏感信息入扫描结果"+e.getMessage();
		}
		return retMessage;
	}

	//private static Map  syncRun(ScanSyncTask scanTask,List<Map> maps,int i,String SYSCODE){
	private static List<Map>  syncElementRun(String tableName,String tableOwner,String SYSCODE){
		//	String apiURL = "http://10.51.237.134:8080/hdm/autoTask/autoTaskRetMessageTest2.do?taskName=程推";
		//String apiURL = "http://localhost:8080/hdm/autoTask/autoTaskRetMessageTest1.do?taskName=程推";
		//?SYSCODE=COR&versionId=abc01&sendCount=10
		String apiURL = ParamUtil.getParamValue("sync_element_run_url")+"?SYSCODE="+SYSCODE;

		logger.info("apiURL=:"+apiURL);
		APIHttpClient ac = new APIHttpClient(apiURL);
		JsonArray arry = new JsonArray();
			JsonObject j = new JsonObject();
			j.addProperty("schema","1");
			arry.add(j);
		String retMessage  = ac.post(arry.toString());
		try {
			retMessage = new String(retMessage.getBytes("ISO-8859-1"), StandardCharsets.UTF_8);
			logger.info(tableName+"返回敏感信息："+retMessage);
		} catch (UnsupportedEncodingException e) {
			e.printStackTrace();
			return null;
		}
		//{  “result”: “Success”,  "message": "连接成功",“data”:{  "versionId": "版本号",  "savedCount ": 10 } }
		//{  “result”: “Error”, “message”: “概略错误原因”,“data”:{  "versionId": "版本号" } }
		try{
			com.alibaba.fastjson.JSONObject json =  new com.alibaba.fastjson.JSONObject();

			List<Map> list = json.parseArray(retMessage, Map.class);
			//logger.info(scanTask.getScanTaskName()+"返回信息："+retMessage);
			return list;
		}catch(Exception e){
			e.printStackTrace();
			return null;
		}

	}

	/**
	 *
	 * @param syncColMap  元数据列信息  map.get("colname")
	 * @param dataColMap  数据湖列信息  COLUMN_NAME
	 * @return
	 */
	private String  checkSyncDataCol(String tableName ,Map<String,String> syncColMap,Map<String,String> dataColMap){

		String checkYSJSJHCol = ParamUtil.getParamValue("checkYSJSJHCol");
		if("N".equals(checkYSJSJHCol)){return "0000";}
		logger.info("开始校验"+tableName+"在元数据中与数据湖中的字段，元数据=："+syncColMap+"|数据湖=："+dataColMap);
		StringBuffer retStr = new StringBuffer("");
		for(Map.Entry<String,String> entry:  dataColMap.entrySet()){
			String dataColName = entry.getKey();
			logger.info( dataColName +"----" +entry.getValue());
			String colName = syncColMap.get(entry.getKey());
			if(null == colName){
				retStr.append("【"+dataColName+"】；");
			}
		//	cols.append(entry.getValue()).append(StringEscapeUtils.unescapeJava("\001"));
		}
		if(null != retStr && retStr.length()>=1){
			logger.error("校验"+tableName+"在元数据中与数据湖中的字段结束,数据湖中字段"+retStr+"在元数据中不存在！");
			return "数据湖中字段"+retStr+"在元数据中不存在！";
		}else{
			logger.error("校验"+tableName+"在元数据中与数据湖中的字段结束，成功！");
			return "0000";
		}
	}


	/*private static boolean checkFile(String filePath){
		return false;
	}*/

}
