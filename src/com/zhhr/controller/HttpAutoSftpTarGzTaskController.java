package com.zhhr.controller;

import java.io.IOException;
import java.io.OutputStream;
import java.io.PrintWriter;
import java.io.UnsupportedEncodingException;
import java.net.URLDecoder;
import java.security.MessageDigest;
import java.sql.Connection;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.annotation.Resource;
import javax.servlet.ServletContext;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import com.zhhr.dao.ParametersMapper;
import com.zhhr.util.*;
import net.sf.json.JSONArray;
import org.apache.log4j.Logger;
import org.quartz.SchedulerException;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import plugin.util.JsonUtil;
import plugin.util.Messages;
import plugin.util.SocketUtil;
import com.core.mask.TaskManager;
import com.core.mask.bean.TaskMsg;
import com.core.pretreatment.PreTaskManager;
import com.core.pretreatment.bean.PreMsg;
import com.core.utils.ConnectionBroker;
import com.core.utils.DBUtils;
import com.core.utils.StringUtils;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.zhhr.controller.BaseController;
import com.zhhr.dao.ZxBaseInfoMapper;
import com.zhhr.entity.DbStructure;
import com.zhhr.entity.FtpTask;
import com.zhhr.entity.ScanTemplate;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.TableColumnsTask;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.entity.TaskTableSpaceReleation;
import com.zhhr.entity.TaskTabownerRelation;
import com.zhhr.entity.Users;
import com.zhhr.entity.ZxBaseInfo;
import com.zhhr.entity_http.AutoDsdDownLoadTask;
import com.zhhr.entity_http.AutoDsdSourceTask;
import com.zhhr.entity_http.AutoDsdTask;
import com.zhhr.entity_http.DatasourceTarget;
import com.zhhr.entity_http.InputTask;
import com.zhhr.entity_http.JsonBean;
import com.zhhr.entity_http.OutputTableTask;
import com.zhhr.entity_http.OutputTask;
import com.zhhr.entity_http.ResultData;
import com.zhhr.entity_http.Resultmsg;
import com.zhhr.quartz.QuartzManager;
import com.zhhr.quartz.QuartzTask;
import com.zhhr.service.FtpTaskService;
import com.zhhr.service.SourceTargetDefService;
import com.zhhr.service.TableTaskService;
import com.zhhr.service.TaskService;
import com.zhhr.service.UsersService;
import com.zhhr.util.json.JSONSerializer;
import com.zhhr.vo.EasyTreeData;
import com.zhhr.vo.TableTaskErrorinfoBean;
import com.zhhr.vo.TaskBean;
import com.zhhr.vo.TaskStatusPro;
import com.zhhr.vo.TimedTaskBean;

/**
 * @author Administrator
 * 
 */
@Controller
// http://ip:8080/hdm/maskingTask/search?
// username=11111& masking_key=47C9E595-15B9-BE72-BE7D-8D77E522A754&
// timestamp=132099090989&format=json&sign=423010771B2D6ABFB05478B6FB2952EC
// &data= {}
@RequestMapping("/autoSftpTarGzTask")
public class HttpAutoSftpTarGzTaskController extends BaseController {
	private static Logger logger = Logger.getLogger(HttpAutoSftpTarGzTaskController.class);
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
	private FtpTaskService  ftpTaskService;

	@Resource
	private ParametersMapper parametersMapper;
	/**
	 * http://ip:8080/hdm/maskingTask/search.do?username=11111&
	 * masking_key=47C9E595-15B9-BE72-BE7D-8D77E522A754&
	 * timestamp=132099090989&format=json&
	 * sign=423010771B2D6ABFB05478B6FB2952EC&data= {}
	 */
	@SuppressWarnings("unused")
	@RequestMapping("/autoSftpTarGzTask")
	public void autoSftpTarGzTask(@RequestBody String entity,
			@RequestParam(required = true, defaultValue = "") String dsdcode,//1导数单号   不能为空
			@RequestParam(required = true, defaultValue = "") String xmCode,//2项目code
			@RequestParam(required = true, defaultValue = "") String xmSSS,//4.所属室    不能为空
			@RequestParam(required = true, defaultValue = "") String SJJSR,//5.技术经理    不能为空
			@RequestParam(required = true, defaultValue = "") String WYRY,//6.业务人员
			@RequestParam(required = true, defaultValue = "") String createName,//7.创建人      不能为空
			@RequestParam(required = true, defaultValue = "") String executeUserId,//8.执行人（提交人）   不能为空
			@RequestParam(required = true, defaultValue = "") String attribute1,//16备用字段1
			@RequestParam(required = true, defaultValue = "") String attribute2,//16备用字段2
			@RequestParam(required = true, defaultValue = "") String attribute3,//16备用字段3
			@RequestParam(required = true, defaultValue = "") String attribute4,//16备用字段4
			@RequestParam(required = true, defaultValue = "") String downloadPath//数据下发路径
				) {
		logger.info("自动文件下发！dsdcode=:"+dsdcode+"|executeUserId=:"+executeUserId+"|downloadPath=:"+downloadPath+"|xmSSS=:"+xmSSS);
		ResultData resultData = new ResultData();
		//AUTO_SFTP_TAG OPEN 开，OFF关
		String AUTO_SFTP_TAG = ParamUtil.getParamValue("AUTO_SFTP_TAG");
		String AUTO_SFTP_RETMESSAGE = ParamUtil.getParamValue("AUTO_SFTP_RETMESSAGE");
		logger.info("自动文件下发！dsdcode=:"+dsdcode+"|executeUserId=:"+executeUserId+"|AUTO_SFTP_TAG=:"+AUTO_SFTP_TAG+"|AUTO_SFTP_RETMESSAGE=:"+AUTO_SFTP_RETMESSAGE);
		if(null==AUTO_SFTP_TAG || !AUTO_SFTP_TAG.equals("OPEN")){
			resultData.setMsg(AUTO_SFTP_RETMESSAGE);
			resultData.setStat("9999");
			getResponse().setContentType("text/html;charset=UTF-8");
			outString(JSONSerializer.serialize(resultData));
			return;
		}

		//parametersMapper.querySQL();

		/**
		 * 1.excel路径  2.源名称   3.字符集   4.分隔符   5.文件路径   6.后缀   7.线程数 
		 */
		String deEntity="";
		try {
			deEntity = URLDecoder.decode(entity,"UTF-8");
		} catch (UnsupportedEncodingException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}

		Users user = userskService.selectByUserLogin(executeUserId);
		if(null != user){
			executeUserId = user.getUserId();
		}
		//deEntity = deEntity.replace("=","").replace("[", "").replace("]","");
		logger.info("deEntity=:"+deEntity);
		AutoDsdDownLoadTask autoTaskss = new AutoDsdDownLoadTask();
		autoTaskss.setDsdCode(dsdcode);
		autoTaskss.setSJJSR(SJJSR);
		autoTaskss.setXmCode(xmCode);
		autoTaskss.setXmSSS(xmSSS);
		autoTaskss.setCreateName(createName);
		autoTaskss.setAttribute1(attribute1);
		autoTaskss.setAttribute2(attribute2);
		autoTaskss.setAttribute3(attribute3);
		autoTaskss.setAttribute4(attribute4);
		autoTaskss.setExecuteUserId(executeUserId);
		String auto_root_path = ParamUtil.getParamValue("AUTO_ROOT_PATH");
		downloadPath = auto_root_path+"/"+dsdcode+"/";
		autoTaskss.setDownloadPath(downloadPath);
		String msg = startDownSftpTarGzAutoTask(null,null, false,autoTaskss);
		Resultmsg resultmsg = new Resultmsg();

		if(null != msg && "0000".equals(msg)){
			resultData.setMsg("启动下载成功！");
			resultData.setStat(msg);

		}else{
			resultData.setMsg("启动下载失败！");
			resultData.setStat(msg);

		}
		getResponse().setContentType("text/html;charset=UTF-8");
		outString(JSONSerializer.serialize(resultData));
		
	}

	public static void main(String[] arg){
		String AUTO_SFTP_TAG = "OFF";
		if(null==AUTO_SFTP_TAG || !AUTO_SFTP_TAG.equals("OPEN")){
			System.out.println("--关闭自动下载---");
		}else{
			System.out.println("--开启自动下载---");
		}
	}


	//返回自动下载进程信息
	@RequestMapping("/autoSftpTarGzTaskRateOfProgress")
	public void autoSftpTarGzTaskRateOfProgress(@RequestBody String entity,
			@RequestParam(required = true, defaultValue = "") String dsdcode,//1导数单号   不能为空
			@RequestParam(required = true, defaultValue = "") String executeUserId,//8.执行人（提交人）   不能为空
			@RequestParam(required = true, defaultValue = "") String sysCode//系统简称 tab页名
				) {
		logger.info("返回下发任务进程信息！dsdcode=:"+dsdcode);
		logger.info("返回下发任务进程信息！executeUserId=:"+executeUserId);
		logger.info("返回下发任务进程信息！sysCode=:"+sysCode);
		/** 1.excel路径  2.源名称   3.字符集   4.分隔符   5.文件路径   6.后缀   7.线程数
		 * 
		 *  返回：状态，返回信息，开始时间，结束时间，进度  百分比。
		 *  
		 *  */
		String deEntity="";
		
		String[] nids=null;
		
		try {
			deEntity = URLDecoder.decode(entity,"UTF-8");
		} catch (UnsupportedEncodingException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
		logger.info("deEntity=:"+deEntity);

		Users user = userskService.selectByUserLogin(executeUserId);
		if(null != user){
			executeUserId = user.getUserId();
		}

		AutoDsdTask autoDsdTask = new AutoDsdTask();
		autoDsdTask.setDsdCode(dsdcode);
		autoDsdTask.setExecuteUserId(executeUserId);
		
		
		FtpTask ftpTask = ftpTaskService.selectByName("sftp_"+dsdcode);
		Resultmsg resultmsg = new Resultmsg();
		ResultData resultData = new ResultData();
		if(null!=ftpTask){
			
			SimpleDateFormat sdf1 = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
			
			String startTime = sdf1.format(ftpTask.getStartDate());
			String endTime = sdf1.format(ftpTask.getEndDate());
			String status = DictUtil.getDictValueByCode("ftpTaskStatus", ftpTask.getStatus()+"").getValue();
		//	String status = ftpTask.getStatus()+"";
			String retMessage = ftpTask.getDescription();
			
			Long amount = ftpTask.getAmount();
			Long completedAmount = ftpTask.getCompletedAmount();
			
			double taskProing=((double) completedAmount/amount)*100;

			resultData.setStartTime(startTime);resultData.setEndTime(endTime);resultData.setTaskstatus(status);resultData.setMsg(retMessage);
			resultData.setTaskProing(String.valueOf(Math.round(taskProing))+"%");
			resultData.setDownloadPath(ftpTask.getServerPath());
			resultData.setMsg("执行成功！");
			resultData.setStat("0000");
		}else{
			resultData.setMsg("sftp_"+dsdcode+"不存在！");
			resultData.setStat("9995");
		}
		//String msg = startAutoTask(null,null, false);
		getResponse().setContentType("text/html;charset=UTF-8");
		outString(JSONSerializer.serialize(resultData));
	}
	
	@RequestMapping("/autoSftpTarGzTaskRetMessage")
	public void autoSftpTarGzRetMessageTask(@RequestBody String entity,
			@RequestParam(required = true, defaultValue = "") String dsdcode,//1导数单号   不能为空
			@RequestParam(required = true, defaultValue = "") String xmCode,//2项目code
			@RequestParam(required = true, defaultValue = "") String xmSSS,//4.所属室    不能为空
			@RequestParam(required = true, defaultValue = "") String SJJSR,//5.技术经理    不能为空
			@RequestParam(required = true, defaultValue = "") String WYRY,//6.业务人员
			@RequestParam(required = true, defaultValue = "") String createName,//7.创建人      不能为空
			@RequestParam(required = true, defaultValue = "") String executeUserId,//8.执行人（提交人）   不能为空
			@RequestParam(required = true, defaultValue = "") String attribute1,//16备用字段1
			@RequestParam(required = true, defaultValue = "") String attribute2,//16备用字段2
			@RequestParam(required = true, defaultValue = "") String attribute3,//16备用字段3
			@RequestParam(required = true, defaultValue = "") String attribute4//16备用字段4
				) {
		logger.info("自动文件下发返回信息！dsdcode=:"+dsdcode);
		/**
		 * 1.excel路径  2.源名称   3.字符集   4.分隔符   5.文件路径   6.后缀   7.线程数 
		 */
		String deEntity="";
		try {
			deEntity = URLDecoder.decode(entity,"UTF-8");
		} catch (UnsupportedEncodingException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
		//deEntity = deEntity.replace("=","").replace("[", "").replace("]","");
		logger.info("deEntity=:"+deEntity);
		// com.alibaba.fastjson.JSONObject json =  com.alibaba.fastjson.JSONObject.parseObject(deEntity);
	    //    String bimRequestId =  json.getString("bimRequestId");
	    //    System.out.println("bimRequestId==:" + bimRequestId);
		//String jsonStr = JSONSerializer.getJsonByReq(request);// 解码
		List<AutoDsdSourceTask> autoTasks = JSONSerializer.JSON2AutoTask(deEntity);// 转换bean
		AutoDsdTask autoTaskss = new AutoDsdTask();
		autoTaskss.setAutoTasks(autoTasks);
		System.out.println("inputTask.getMaskingTaskIds==:" + autoTasks.get(0).getAttribute1());
		System.out.println("inputTask.getMaskingTaskIds==:" + autoTasks.get(1).getAttribute1());
		//String msg = startAutoTask(null,null, false);
		Resultmsg resultmsg = new Resultmsg();
		ResultData resultData = new ResultData();
		resultData.setMsg("返回信息");
		JsonBean JsonBean = new JsonBean();
		JsonBean.setResultData(resultData);
		JsonBean.setResultmsg(resultmsg);
		getResponse().setContentType("text/html;charset=UTF-8");
		outString(JSONSerializer.serialize(JsonBean));
		
	}
	
	@SuppressWarnings("unused")
	private String startDownSftpTarGzAutoTask(String id,List<TableTask> tables, boolean flag,AutoDsdDownLoadTask autoDsdDownLoadTask) {
		String realPath = request.getSession().getServletContext().getRealPath("");
	//	String jsonStr = JSONSerializer.getJsonByReq(request);// 解码
	//	InputTask inputTask = JSONSerializer.JSON2Object(jsonStr);// 转换bean
	//	System.out.println("inputTask.getMaskingTaskIds==:" + inputTask.getMaskingTaskId());
		TaskManager taskManager = new TaskManager();
		AutoDsdTask autoTasks = new AutoDsdTask();
		TaskMsg msg = taskManager.startAutoDownLoadTask(null, null,null,null, realPath, flag,autoDsdDownLoadTask);
		if (msg.isSuccess()) {
			// this.easyui_outJsonByMsg(msg.getMsg());
			return "0000";
		} else {
			// this.easyui_outJsonByErrorMsg(msg.getMsg());
			return msg.getMsg();
		}
	}


	/**
	 * http://ip:8080/hdm/maskingTask/taskExecute?username=11111&
	 * masking_key=47C9E595-15B9-BE72-BE7D-8D77E522A754&
	 * timestamp=132099090989&format=json&
	 * sign=423010771B2D6ABFB05478B6FB2952EC&data= {}
	 */

	@SuppressWarnings("unused")
	@RequestMapping("/taskExecute")
	public void taskExecute(
			@RequestParam(required = true, defaultValue = "") String username,
				@RequestParam(required = true, defaultValue = "") String masking_key,
				@RequestParam(required = true, defaultValue = "") String timestamp,
				@RequestParam(required = true, defaultValue = "") String format,
				@RequestParam(required = true, defaultValue = "") String sign
	// ,@RequestParam(required = true, defaultValue = "") String
	// data
				) {
		System.out.println("输入:"+sign);
		// data={"maskingTaskId":"407473d433e871de861cf818aa1405a1","scameName":"user1,user2","tableName":"table1,table2","runType":"start",
		List<OutputTask> taskList = new ArrayList<OutputTask>();
		String resultMsg = "";
		String dataMsg = "";
		String stat = "0000";
		String code = "0";
		List<TableTask> new_tables = new ArrayList<TableTask>(); 
		Task task = null;
		try {
			Users user = userskService.getUserByExternalUserName(username);
			long now = System.currentTimeMillis();
			logger.info("时间间隔==:"+(now-Long.valueOf(timestamp))/1000+"秒");
			boolean timeFlag=(timestamp.matches("^[0-9]*$")&&(now-Long.valueOf(timestamp))<=60*1000)?true:false;
			if(!timeFlag){
				retErrorJsonObject( "时间校验不通过!", null,"-2", "-2", "时间校验不通过!");
					return ;
			}else{
				logger.info("时间校验通过!");
			}
			boolean signFlag=sign.trim().equals(Md5(username+masking_key+timestamp+format+SESSIONKEY))?true:false;
			if(!signFlag){
				retErrorJsonObject("签名验证不通过!", null,"", "-1", "签名验证不通过!");	
				return ;
			}else{
				logger.info("签名验证通过!");
			}
			if(null == user){
				retErrorJsonObject("用户["+username+"]信息不存在!", null,"", "-3", "用户["+username+"]信息不存在!");	
				return ;
			}else{
				logger.info("用户信息校验通过!");
				 session.setAttribute("user",user);
			}
			String jsonStr = JSONSerializer.getJsonByReq(request);
			InputTask inputTask = JSONSerializer.JSON2Object(jsonStr);
			System.out.println("inputTask.getMaskingTaskIds==:" + inputTask.getMaskingTaskId());
			String[] maskingTaskIds = inputTask.getMaskingTaskId().split(",");
			 task = taskService.selectByIDAndCreatedBy(maskingTaskIds[0], user.getUserId());
			if(null == task){
				retErrorJsonObject("任务不存在!", null,"", "-4", "任务不存在!");	
				return;
			}
			// start 执行任务 false或//restart 重新执行true
			String runType = inputTask.getRunType();
		//	System.out.println(">>maskingTaskId==:" + maskingTaskIds[0]);
			
			if(null != inputTask.getScameName() && !inputTask.getScameName().trim().equals("")){
				//表用户不为空!
				String[] scameNames = inputTask.getScameName().split(",");
				if(null != inputTask.getTableName() && !inputTask.getTableName().trim().equals("")){
					//表名不为空!
					String[] tableNames = inputTask.getTableName().split(",");
					for(String scameName :scameNames){
						for(String tableName: tableNames){
							String table_id = tableTaskService.getTableIdByTaskIdAndTableOwnerAndTableName( task.getId(), scameName,tableName,"0",runType.trim());
							
							if(null != table_id){
								TableTask tableTask = tableTaskService.selectByPrimaryKey(table_id);
								new_tables.add(tableTask);
							}
						}
					}
				}else{
					for(String scameName :scameNames){
						List<TableTask> tables = tableTaskService.getTableTaskByTaskIdAndTableOwner(task.getId(),scameName,"0",runType.trim());
						new_tables.addAll(tables);
					}
				}

				if (runType.trim().equalsIgnoreCase("start")) {
					// startTask(maskingTaskIds[0].trim());
					String msg = hfstartTablesTask(maskingTaskIds[0].trim(),new_tables, false);
					if (msg.trim().length() > 0) {
						if (msg.contains("&")) {
							resultMsg = msg.split("&")[0];
							code = msg.split("&")[1];
						} else {
							resultMsg = msg;
							code = "false";
						}
					}
				} else if (runType.trim().equalsIgnoreCase("Restart")) {
					// restartTask(maskingTaskIds[0].trim());
					if (null != task) {
						TaskManager.stopTask(task);
						String msg = hfstartTablesTask(maskingTaskIds[0].trim(),new_tables, true);
						if (msg.trim().length() > 0) {
							if (msg.contains("&")) {
								resultMsg = msg.split("&")[0];
								code = msg.split("&")[1];
							} else {
								resultMsg = msg;
								code = "false";
							}
						}
					}
				} else {
					// 执行方式错误 start or restart
					stat = "-4";
					code = stat;
					dataMsg = "runType error";
					resultMsg = dataMsg;
				}
			
			}else{
				//表用户为空!
				if (runType.trim().equalsIgnoreCase("start")) {
					// startTask(maskingTaskIds[0].trim());
					
					
					new_tables =  tableTaskService.getDisableAndFailTableTaskByTaskId(maskingTaskIds[0].trim());
						
					String msg = hfstartTask(maskingTaskIds[0].trim(), false);
					if (msg.trim().length() > 0) {
						if (msg.contains("&")) {
							resultMsg = msg.split("&")[0];
							code = msg.split("&")[1];
						} else {
							resultMsg = msg;
							code = "false";
						}
					}
				} else if (runType.trim().equalsIgnoreCase("Restart")) {
					// restartTask(maskingTaskIds[0].trim());
					
					new_tables = tableTaskService.getDisableTableTaskByTaskId(maskingTaskIds[0].trim());
					if (null != task) {
						TaskManager.stopTask(task);
						String msg = hfstartTask(maskingTaskIds[0].trim(), true);
						if (msg.trim().length() > 0) {
							if (msg.contains("&")) {
								resultMsg = msg.split("&")[0];
								code = msg.split("&")[1];
							} else {
								resultMsg = msg;
								code = "false";
							}
						}
					}
				} else {
					// 执行方式错误 start or restart
					stat = "-4";
					code = stat;
					dataMsg = "runType error";
					resultMsg = dataMsg;
				}
			}
			
	//		outputTask.setMask_target("");
		} catch (Exception e) {
			e.printStackTrace();
			stat = "-5";
			code = stat;
			dataMsg = e.toString();
			resultMsg = dataMsg;
		}
		ResultData resultData = new ResultData();
		resultData.setMsg(dataMsg);
		
		
		
		/*List<OutputTableTask> tableList = new ArrayList<OutputTableTask>();
		
		if(null!=new_tables && new_tables.size()>=1){
			for( TableTask tableTask :new_tables){
				OutputTableTask outputTableTask = new OutputTableTask();
				outputTableTask.setTableTaskId(tableTask.getTableId());
				outputTableTask.setTableName(tableTask.getTableName());
				outputTableTask.setScameName(tableTask.getTableOwner());
				outputTableTask.setTargetScameName(tableTask.getTargetTableOwner());
				outputTableTask.setSourceCount(tableTask.getSourceCount() + "");
				outputTableTask.setTargetCount(tableTask.getTargetCount() + " ");
				outputTableTask.setIfpart(tableTask.getPartitionTable().trim().equals("N") ? "2" : "1");
				outputTableTask.setStoreSize(tableTask.getStoreSize() + "");
				outputTableTask.setStartTime(TypeChange.dateToString2(tableTask.getStartDate()));
				outputTableTask.setEndTime(TypeChange.dateToString2(tableTask.getEndDate()));
				outputTableTask.setTableTaskState(tableTask.getStatus() + "");
				outputTableTask.setDescription(tableTask.getDescription() == null ? " " : tableTask.getDescription());
				tableList.add(outputTableTask);
			}
		}
		
		resultData.setTableList(tableList);*/
		OutputTask outputTask = new OutputTask();
		outputTask.setMaskingTaskId(task.getId());
		outputTask.setTaskName(task.getTaskName());
		outputTask.setDatabase(task.getDataBase());
		outputTask.setStartTime(TypeChange.dateToString2(task.getStartDate()));
		outputTask.setEndTime(TypeChange.dateToString2(task.getEndDate()));
		//outputTask.setExcuteTime(StringUtils.compareDate(task.getEndDate(), task.getStartDate()));
		outputTask.setTaskstatus(task.getStatus() + "");
		outputTask.setTasktype(task.getTaskType());
		DatasourceTarget datasource = null;
		DatasourceTarget datatarget = null;
		datasource = getDatasource(task, datasource);
		datatarget = getDatatarget(task, datatarget);
		if(null!=datasource){
			outputTask.setMask_source(datasource.getDataname());
		}
		
		if(null!=datatarget){
			outputTask.setMask_target(datatarget.getDataname());
		}
		taskList.add(outputTask);
		resultData.setTaskList(taskList);
		
		resultData.setStat(stat);
		Resultmsg resultmsg = new Resultmsg();
		resultmsg.setCode(code);
		resultmsg.setMsg(resultMsg);
		JsonBean JsonBean = new JsonBean();
		JsonBean.setResultData(resultData);
		JsonBean.setResultmsg(resultmsg);
		getResponse().setContentType("text/html;charset=UTF-8");
		outString(JSONSerializer.serialize(JsonBean));
	}

	private DatasourceTarget getDatatarget(Task task, DatasourceTarget datatarget) {
		if (task.getTargetId() != null) {
			SourceTargetDef targetDef = sourceTargetDefService.selectByPrimaryKey(task.getTargetId());
			if (targetDef != null) {
				datatarget = new DatasourceTarget();
				datatarget.setIp(targetDef.getIpAddress());
				datatarget.setDataname(targetDef.getName()+"");
				datatarget.setDatatype(targetDef.getDataBase());
				datatarget.setPort(String.valueOf(targetDef.getPortNumber()));
				datatarget.setRac(targetDef.getConnectway() == null ? "" : targetDef.getConnectway());
				datatarget.setUsername(targetDef.getDatabaseName());
			}
		}
		return datatarget;
	}

	private DatasourceTarget getDatasource(Task task, DatasourceTarget datasource) {
		if (task.getSourceId() != null) {
			SourceTargetDef sourceDef = sourceTargetDefService.selectByPrimaryKey(task.getSourceId());
			if (sourceDef != null) {
				datasource = new DatasourceTarget();
				datasource.setIp(sourceDef.getIpAddress());
				datasource.setDataname(sourceDef.getName());
				datasource.setDatatype(sourceDef.getDataBase());
				datasource.setPort(String.valueOf(sourceDef.getPortNumber()));
				datasource.setRac(sourceDef.getConnectway() == null ? "" : sourceDef.getConnectway());
				datasource.setUsername(sourceDef.getDatabaseName());
			}
		}
		return datasource;
	}

	/**
	 * http://ip:8080/hdm/maskingTask/taskStatus?username=11111&
	 * masking_key=47C9E595-15B9-BE72-BE7D-8D77E522A754&
	 * timestamp=132099090989&format=json&
	 * sign=423010771B2D6ABFB05478B6FB2952EC&data= {}
	 */
	@SuppressWarnings("unused")
	@RequestMapping("/taskStatus")
	public void taskStatus(
			@RequestParam(required = true, defaultValue = "") String username,
				@RequestParam(required = true, defaultValue = "") String masking_key,
				@RequestParam(required = true, defaultValue = "") String timestamp,
				@RequestParam(required = true, defaultValue = "") String format,
				@RequestParam(required = true, defaultValue = "") String sign
	// ,@RequestParam(required = true, defaultValue = "") String data
				) {
		System.out.println("输入:"+sign);
		Users user = userskService.getUserByExternalUserName(username);
		long now = System.currentTimeMillis();
		logger.info("时间间隔==:"+(now-Long.valueOf(timestamp))/1000+"秒");
		boolean timeFlag=(timestamp.matches("^[0-9]*$")&&(now-Long.valueOf(timestamp))<=60*1000)?true:false;
		if(!timeFlag){
			retErrorJsonObject( "时间校验不通过!", null,"-2", "-2", "时间校验不通过!");
				return ;
		}else{
			logger.info("时间校验通过!");
		}
		boolean signFlag=sign.trim().equals(Md5(username+masking_key+timestamp+format+SESSIONKEY))?true:false;
		if(!signFlag){
			retErrorJsonObject("签名验证不通过!", null,"", "-1", "签名验证不通过!");	
			return ;
		}else{
			logger.info("签名验证通过!");
		}
		if(null == user){
			retErrorJsonObject("用户["+username+"]信息不存在!", null,"", "-3", "用户["+username+"]信息不存在!");	
			return ;
		}else{
			logger.info("用户信息校验通过!");
		}
		// data={"maskingTaskId":"407473d433e871de861cf818aa1405a1","scameName":"user1,user2","tableName":"table1,table2"}
		ResultData resultData = new ResultData();
		// "resultmsg": { "code": "0","msg": "成功" },
		// "resultData": { "stat": "0000", "msg": "",
		String resultMsg = "";
		String dataMsg = "";
		String stat = "0000";
		String code = "0";
		try {
			String jsonStr = JSONSerializer.getJsonByReq(request);
			InputTask inputTask = JSONSerializer.JSON2Object(jsonStr);
			System.out.println("inputTask.getMaskingTaskIds==:" + inputTask.getMaskingTaskId());
			List<OutputTableTask> tableList = new ArrayList<OutputTableTask>();
			String[] maskingTaskIds = inputTask.getMaskingTaskId().split(",");
			String[] maskingTableNames = inputTask.getTableName().split(",");
			String[] scameNames = inputTask.getScameName().split(",");
		//	System.out.println(">>maskingTaskId==:" + maskingTaskIds[0]);
			Task task = taskService.selectByIDAndCreatedBy(maskingTaskIds[0], user.getUserId());
			if(null == task){
				retErrorJsonObject("任务不存在!", null,"", "-4", "任务不存在!");	
				return;
			}
			DatasourceTarget datasource = null;
			DatasourceTarget datatarget = null;
			datasource = getDatasource(task, datasource);
			datatarget = getDatatarget(task, datatarget);
			resultData.setMaskingTaskId(task.getId());// 任务id
			resultData.setTaskName(task.getTaskName());// 任务name
			resultData.setDatabase(task.getDataBase());// 数据库类型
			resultData.setStartTime(TypeChange.dateToString2(task.getStartDate()));// 开始time
			resultData.setEndTime(TypeChange.dateToString2(task.getEndDate()));// 结束time
			resultData.setExcuteTime(StringUtils.compareDate(task.getEndDate(), task.getStartDate()));// 执行time
			resultData.setTaskstatus(String.valueOf(task.getStatus()));// 任务status
			resultData.setTasktype(task.getTaskType());// 任务类型：DB_TO_DB库到库；DB_TO_FILE库到文件；FILE_TO_DB文件到库；FILE_TO_FILE文件到文件；LOCALDB本地库；FILE_IMPORT_DB文件入库
			if(null!=datasource){
				resultData.setMask_source(datasource.getDataname());
				resultData.setDatasource(datasource);
			}
			if(null!=datatarget){
				resultData.setMask_target(datatarget.getDataname());
				resultData.setDatatarget(datatarget);
			}
			List<TableTask> tasks = null;
			if(null == inputTask.getScameName() || inputTask.getScameName().trim().equals("")){
				logger.info("表用户["+inputTask.getScameName()+"]为空!ScameName is null!");
				 tasks = tableTaskService.getTableTaskByTaskId(maskingTaskIds[0]);
			}else{
				for (String scameName : scameNames) {
					if(null==inputTask.getTableName() || inputTask.getTableName().trim().equals("")){
						logger.info("表名["+inputTask.getTableName()+"]为空!tableName is null!");
						 tasks = tableTaskService.getTableTaskByTaskIdAndTableOwner(maskingTaskIds[0],scameName,null,null);
					}else{
						tasks = new ArrayList<TableTask>();
						for (String maskingTableName : maskingTableNames) {
							String tableId = tableTaskService.getTableIdByTaskIdAndTableOwnerAndTableName(maskingTaskIds[0],scameName, maskingTableName,"0",null);
							TableTask tableTask = tableTaskService.selectByPrimaryKey(tableId);
							if(null == tableTask){
								logger.info(scameName+"."+maskingTableName+"不存在!");
								continue;
							}else{
								tasks.add(tableTask);
							}
						}
					}
				}
			}
			
			
			if(null!=tasks && tasks.size()>=1){
				for( TableTask tableTask :tasks){
					OutputTableTask outputTableTask = new OutputTableTask();
					outputTableTask.setTableTaskId(tableTask.getTableId());
					outputTableTask.setTableName(tableTask.getTableName());
					outputTableTask.setScameName(tableTask.getTableOwner());
					outputTableTask.setTargetScameName(tableTask.getTargetTableOwner());
					outputTableTask.setSourceCount(tableTask.getSourceCount() + "");
					outputTableTask.setTargetCount(tableTask.getTargetCount() + " ");
					outputTableTask.setIfpart(tableTask.getPartitionTable().trim().equals("N") ? "2" : "1");
					outputTableTask.setStoreSize(tableTask.getStoreSize() + "");
					outputTableTask.setStartTime(TypeChange.dateToString2(tableTask.getStartDate()));
					outputTableTask.setEndTime(TypeChange.dateToString2(tableTask.getEndDate()));
					outputTableTask.setTableTaskState(tableTask.getStatus() + "");
					outputTableTask.setDescription(tableTask.getDescription() == null ? " " : tableTask.getDescription());
					tableList.add(outputTableTask);
				}
			}
			
			resultData.setTableList(tableList);
		} catch (Exception e) {
			e.printStackTrace();
			stat = "-3";
			code = stat;
			dataMsg = e.toString();
			resultMsg = dataMsg;
		}
		resultData.setMsg(dataMsg);
		resultData.setStat(stat);
		Resultmsg resultmsg = new Resultmsg();
		resultmsg.setCode(code);
		resultmsg.setMsg(resultMsg);
		JsonBean JsonBean = new JsonBean();
		JsonBean.setResultData(resultData);
		JsonBean.setResultmsg(resultmsg);
		getResponse().setContentType("text/html;charset=UTF-8");
		outString(JSONSerializer.serialize(JsonBean));
	}

	@RequestMapping("/getTaskPage")
	public void getTaskPage(
			@RequestParam(required = true, defaultValue = "1") Integer page,
				@RequestParam(required = true, defaultValue = "10") Integer rows,
				@RequestParam(required = true, defaultValue = "") String taskName,
				@RequestParam(required = true, defaultValue = "") String sOrtName,
				@RequestParam(required = true, defaultValue = "") String status,
				@RequestParam(required = true, defaultValue = "") String enforceStartDate,
				@RequestParam(required = true, defaultValue = "") String enforceEndDate,
				@RequestParam(required = true, defaultValue = "") String taskType,
				@RequestParam(required = true, defaultValue = "") String sOrt) {
		// 17-05-25 qsf 后台排序
		// //////////////////////////////////////////////////
		String sort = (request.getParameter("sort") == null) ? "LAST_UPDATE_DATE" : request.getParameter("sort");
		sort = LoginSecurityValiUtil.getXmlName(sort);
		String order = (request.getParameter("order") == null) ? "DESC" : request.getParameter("order");
		// /////////////////////////////////////////////////
		PageHelper.startPage(page, rows);
		Users user = super.getLoginUser();
		PageInfo<TaskBean> pi = taskService.getTaskPage(taskName, sOrtName, status, enforceStartDate, enforceEndDate, sOrt, taskType, user.getUserId(), sort,
				order);
		this.easyui_outPageJsonByMsg(pi.getList(), pi.getTotal(), "", "yyyy-MM-dd HH:mm:ss");

	}

	@RequestMapping("/getImportTaskPage")
	public void getImportTaskPage(
			@RequestParam(required = true, defaultValue = "1") Integer page,
				@RequestParam(required = true, defaultValue = "10") Integer rows,
				@RequestParam(required = true, defaultValue = "") String taskName,
				@RequestParam(required = true, defaultValue = "") String sOrtName,
				@RequestParam(required = true, defaultValue = "") String status,
				@RequestParam(required = true, defaultValue = "") String enforceStartDate,
				@RequestParam(required = true, defaultValue = "") String enforceEndDate,
				@RequestParam(required = true, defaultValue = "") String taskType,
				@RequestParam(required = true, defaultValue = "") String sOrt) {
		// 17-05-25 qsf 后台排序
		// //////////////////////////////////////////////////
		String sort = (request.getParameter("sort") == null) ? "LAST_UPDATE_DATE" : request.getParameter("sort");
		sort = LoginSecurityValiUtil.getXmlName(sort);
		String order = (request.getParameter("order") == null) ? "DESC" : request.getParameter("order");
		// /////////////////////////////////////////////////

		PageHelper.startPage(page, rows);
		Users user = super.getLoginUser();
		PageInfo<TaskBean> pi = taskService.getImportTaskPage(taskName, sOrtName, status, enforceStartDate, enforceEndDate, sOrt, taskType, user.getUserId(),
				sort, order);
		this.easyui_outPageJsonByMsg(pi.getList(), pi.getTotal(), "", "yyyy-MM-dd HH:mm:ss");

	}

	/**
	 * 启动任务
	 * 
	 * @param id
	 */
	@RequestMapping("/startTask")
	public void startTask(@RequestParam(required = true, defaultValue = "") String id) {
		this.startTask(id, false);
	}

	/**
	 * 删除TASK
	 * 
	 * @param id
	 */
	@RequestMapping("delTask")
	public void delTask(@RequestParam(required = true, defaultValue = "") String id) {
		Task task = taskService.selectByPrimaryKey(id);
		int flag = taskService.delTask(id);
		taskService.delTimedTask(id);
		try {
			QuartzManager.removeJob(task.getId() + "&" + task.getTaskName());
		} catch (SchedulerException e) {
			e.printStackTrace();
		}
		if (flag > 0) {
			this.easyui_outJsonByMsg("删除成功!");
		}
	}

	/**
	 * 停止任务
	 * 
	 * @param id
	 */
	@RequestMapping("/stopTask")
	public void stopTask(@RequestParam(required = true, defaultValue = "") String id) {

		Task task = taskService.selectByPrimaryKey(id);
		if (null != task) {
			TaskMsg msg = TaskManager.stopTask(task);
			if (msg.isSuccess()) {
				this.easyui_outJsonByMsg(msg.getMsg());
			} else {
				this.easyui_outJsonByErrorMsg(msg.getMsg());
			}

		}

	}

	/**
	 * 暂停任务
	 * 
	 * @param id
	 */
	@RequestMapping("/pauseTask")
	public void pauseTask(@RequestParam(required = true, defaultValue = "") String id) {

		Task task = taskService.selectByPrimaryKey(id);
		if (null != task) {
			TaskMsg msg = TaskManager.pauseTask(task);
			if (msg.isSuccess()) {
				this.easyui_outJsonByMsg(msg.getMsg());
			} else {
				this.easyui_outJsonByErrorMsg(msg.getMsg());
			}

		}

	}

	// 重新执行和执行的公用方法
	private void startTask(String id, boolean flag) {
		Task task = taskService.selectByPrimaryKey(id);
		String realPath = request.getSession().getServletContext().getRealPath("");
		SourceTargetDef sourceDef = null;// 源信息
		SourceTargetDef targetDef = null;// 目标信息
		Users user = (Users) session.getAttribute("user");
		sourceDef = sourceTargetDefService.selectByPrimaryKey(task.getSourceId());
		targetDef = sourceTargetDefService.selectByPrimaryKey(task.getTargetId());
		// TASK_TYPE
		// 任务类型：DB_TO_DB库到库；DB_TO_FILE库到文件；FILE_TO_DB文件到库；FILE_TO_FILE文件到文件；LOCALDB本地库；
		if (null != task) {
			TaskMsg taskMsg = taskService.checkExecuted(task, sourceDef, targetDef);
			if (!("0000".equals(taskMsg.getRetCode())) && !("0001".equalsIgnoreCase(taskMsg.getRetCode()))) {
				// 失败状态,返回错误码和错误信息
				this.easyui_outJsonByErrorMsg(taskMsg.getRetCode() + "--" + taskMsg.getRetMessage());
				return;
			}
			TaskManager taskManager = new TaskManager();
			TaskMsg msg = taskManager.startTask(task, user, sourceDef, targetDef, realPath, flag);
			if (msg.isSuccess()) {
				this.easyui_outJsonByMsg(msg.getMsg());
			} else {
				this.easyui_outJsonByErrorMsg(msg.getMsg());
			}
		}
	}


	@SuppressWarnings("unused")
	private String hfstartTask(String id, boolean flag) {
		Task task = taskService.selectByPrimaryKey(id);
		String realPath = request.getSession().getServletContext().getRealPath("");
		SourceTargetDef sourceDef = null;// 源信息
		SourceTargetDef targetDef = null;// 目标信息
		Users user = (Users) session.getAttribute("user");
		sourceDef = sourceTargetDefService.selectByPrimaryKey(task.getSourceId());
		targetDef = sourceTargetDefService.selectByPrimaryKey(task.getTargetId());
		// TASK_TYPE
		// 任务类型：DB_TO_DB库到库；DB_TO_FILE库到文件；FILE_TO_DB文件到库；FILE_TO_FILE文件到文件；LOCALDB本地库；
		if (null != task) {
			TaskMsg taskMsg = taskService.checkExecuted(task, sourceDef, targetDef);
			if (!("0000".equals(taskMsg.getRetCode())) && !("0001".equalsIgnoreCase(taskMsg.getRetCode()))) {
				// 失败状态,返回错误码和错误信息
				// this.easyui_outJsonByErrorMsg(taskMsg.getRetCode() + "--" +
				// taskMsg.getRetMessage());
				// return;
				return taskMsg.getRetMessage() + "&" + taskMsg.getRetCode();
			}
			TaskManager taskManager = new TaskManager();
			TaskMsg msg = taskManager.startTask(task, user, sourceDef, targetDef, realPath, flag);
			if (msg.isSuccess()) {
				// this.easyui_outJsonByMsg(msg.getMsg());
				return "";
			} else {
				// this.easyui_outJsonByErrorMsg(msg.getMsg());
				return msg.getMsg();
			}
		} else {
			return "";
		}
	}
	
	@SuppressWarnings("unused")
	private String hfstartTablesTask(String id,List<TableTask> tables, boolean flag) {
		Task task = taskService.selectByPrimaryKey(id);
		String realPath = request.getSession().getServletContext().getRealPath("");
		SourceTargetDef sourceDef = null;// 源信息
		SourceTargetDef targetDef = null;// 目标信息
		Users user = (Users) session.getAttribute("user");
		sourceDef = sourceTargetDefService.selectByPrimaryKey(task.getSourceId());
		targetDef = sourceTargetDefService.selectByPrimaryKey(task.getTargetId());
		// TASK_TYPE
		// 任务类型：DB_TO_DB库到库；DB_TO_FILE库到文件；FILE_TO_DB文件到库；FILE_TO_FILE文件到文件；LOCALDB本地库；
		if (null != task) {
			TaskMsg taskMsg = taskService.checkExecuted(task, sourceDef, targetDef);
			if (!("0000".equals(taskMsg.getRetCode())) && !("0001".equalsIgnoreCase(taskMsg.getRetCode()))) {
				// 失败状态,返回错误码和错误信息
				// this.easyui_outJsonByErrorMsg(taskMsg.getRetCode() + "--" +
				// taskMsg.getRetMessage());
				// return;
				return taskMsg.getRetMessage() + "&" + taskMsg.getRetCode();
			}
			TaskManager taskManager = new TaskManager();
			
			
			task.setTableTasks(tables);
			
			task.setBusinessChannel("HF");
			
			TaskMsg msg = taskManager.startTask(task, user, sourceDef, targetDef, realPath, flag);
			if (msg.isSuccess()) {
				// this.easyui_outJsonByMsg(msg.getMsg());
				return "";
			} else {
				// this.easyui_outJsonByErrorMsg(msg.getMsg());
				return msg.getMsg();
			}
		} else {
			return "";
		}
	}
	

	/**
	 * 重新执行
	 * 
	 * @param id
	 */
	@RequestMapping("/restartTask")
	public void restartTask(@RequestParam(required = true, defaultValue = "") String id) {

		Task task = taskService.selectByPrimaryKey(id);
		if (null != task) {
			TaskManager.stopTask(task);
			this.startTask(id, true);
		}

	}

	/**
	 * 预处理任务
	 * 
	 * @param id
	 */
	@RequestMapping("/preTask")
	public void preTask(@RequestParam(required = true, defaultValue = "") String id) {

		Task task = taskService.selectByPrimaryKey(id);
		if (null != task) {
			PreMsg ps = PreTaskManager.startPretreatment(task, super.getLoginUser());
			if (ps.isSuccess()) {
				this.easyui_outJsonByMsg(ps.getMsg());
			} else {
				this.easyui_outJsonByErrorMsg(ps.getMsg());
			}

		}

	}

	/**
	 * 获取源
	 */
	@RequestMapping("getSource")
	public void getSource(@RequestParam(required = true, defaultValue = "") String mediaType) {
		Users user = (Users) session.getAttribute("user");
		List<Map<String, String>> dbSourceMapp = taskService.getSource(mediaType, user.getUserId());
		this.outJsonArray(dbSourceMapp);
	}

	/**
	 * 获取目标
	 */
	@RequestMapping("getTarget")
	public
			void
				getTarget(@RequestParam(required = true, defaultValue = "") String mediaType, @RequestParam(required = true, defaultValue = "") String sourceId) {
		Users user = (Users) session.getAttribute("user");
		List<Map<String, String>> dbTargetMap = taskService.getTarget(mediaType, user.getUserId(), sourceId);
		this.outJsonArray(dbTargetMap);
	}

	/**
	 * 获取扫描
	 */
	@RequestMapping("getScann")
	public void getScann(HttpServletResponse resp, @RequestParam(required = true, defaultValue = "") String sourceTargetId) {
		List<Map<String, String>> scanning = null;
		try {
			scanning = taskService.getScann(sourceTargetId);
		} catch (Exception e) {
			e.printStackTrace();
		}
		this.easyui_outJsonList(scanning);
	}

	/**
	 * 获取用户
	 */
	@RequestMapping("getDbUser")
	public void getDbUser(
			@RequestParam(required = true, defaultValue = "") String sourceTargetId,
				@RequestParam(required = true, defaultValue = "") String type,
				HttpServletResponse resp) {
		try {
			resp.setContentType("textml;charset=UTF-8");
			resp.setHeader("Cache-Control", "no-cache");
			resp.setHeader("Cache-Control", "no-store");
			resp.setDateHeader("Expires", 0L);
			resp.setHeader("Pragma", "no-cache");
			EasyTreeData dbSourceUserEasyUiData = taskService.getDbUser(sourceTargetId, type);
			String str = JSONArray.fromObject(dbSourceUserEasyUiData).toString();
			PrintWriter out = resp.getWriter();
			out.write(str);
			resp.flushBuffer();
			// this.easyui_outJsonList(dbSourceUserEasyUiData);
		} catch (Exception e) {
			e.printStackTrace();
		}
	}

	/**
	 * 获取用户
	 */
	@RequestMapping("getDbUserList")
	public void getDbUserList(
			@RequestParam(required = true, defaultValue = "") String sourceTargetId,
				@RequestParam(required = true, defaultValue = "") String type,
				HttpServletResponse resp) {
		try {
			resp.setContentType("textml;charset=UTF-8");
			resp.setHeader("Cache-Control", "no-cache");
			resp.setHeader("Cache-Control", "no-store");
			resp.setDateHeader("Expires", 0L);
			resp.setHeader("Pragma", "no-cache");
			List<Map<String, String>> list = taskService.getDbUserList(sourceTargetId, type);
			String str = JSONArray.fromObject(list).toString();
			PrintWriter out = resp.getWriter();
			out.write(str);
			resp.flushBuffer();
		} catch (Exception e) {
			e.printStackTrace();
		}
	}

	/**
	 * 获取源用户
	 */
	@RequestMapping("getmodSourceUser")
	public void getmodSourceUser(
			@RequestParam(required = true, defaultValue = "") String taskId,
				@RequestParam(required = true, defaultValue = "") String type,
				HttpServletResponse resp) {
		try {
			resp.setContentType("textml;charset=UTF-8");
			resp.setHeader("Cache-Control", "no-cache");
			resp.setHeader("Cache-Control", "no-store");
			resp.setDateHeader("Expires", 0L);
			resp.setHeader("Pragma", "no-cache");
			EasyTreeData dbSourceUserEasyUiData = taskService.getSourceUser(taskId, type);
			String str = JSONArray.fromObject(dbSourceUserEasyUiData).toString();
			PrintWriter out = resp.getWriter();
			out.write(str);
			resp.flushBuffer();
			// this.easyui_outJsonList(dbSourceUserEasyUiData);
		} catch (Exception e) {
			e.printStackTrace();
		}
	}

	/**
	 * 获取URL
	 */
	@RequestMapping("getFileUrl")
	public void getFileUrl(
			@RequestParam(required = true, defaultValue = "") String sourceTargetId,
				@RequestParam(required = true, defaultValue = "") String type,
				@RequestParam(required = true, defaultValue = "") String taskType,
				HttpServletResponse resp) {
		try {
			resp.setContentType("textml;charset=UTF-8");
			resp.setHeader("Cache-Control", "no-cache");
			resp.setHeader("Cache-Control", "no-store");
			resp.setDateHeader("Expires", 0L);
			resp.setHeader("Pragma", "no-cache");
			EasyTreeData dbSourceUserEasyUiData = taskService.getFileUrl(sourceTargetId, type, taskType);
			String str = JSONArray.fromObject(dbSourceUserEasyUiData).toString();
			PrintWriter out = resp.getWriter();
			out.write(str);
			resp.flushBuffer();
			// this.easyui_outJsonList(dbSourceUserEasyUiData);
		} catch (Exception e) {
			e.printStackTrace();
		}
	}

	/**
	 * 添加任务
	 */
	@SuppressWarnings("unused")
	@RequestMapping("addTask")
	public void addTask(
			@RequestParam(required = true, defaultValue = "") String sourceTableOwner,
				@RequestParam(required = true, defaultValue = "") String targetTableOwner,
				TimedTaskBean taskvo) throws Exception {
		SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");
		Users user = (Users) this.session.getAttribute("user");

		String id = UUIDUtil.getUUID();
		taskvo.setId(id);
		taskvo.setTimed_id(UUIDUtil.getUUID());

		Task task1 = taskService.checkTaskName(id, taskvo.getTaskName(), user.getUserId());
		if (task1 != null) {
			this.easyui_outJsonByErrorMsg("任务名称重复!");
			return;
		}

		Task task = vo2object(taskvo);

		int flag = taskService.addTask(id, sourceTableOwner, targetTableOwner, task, user.getUserId());
		int rows = 0;
		if (taskvo.getExecuteWay() == 1) {
			Date startTime = sdf.parse(taskvo.getStart_time());
			Date endTime = sdf.parse(taskvo.getEnd_time());
			Calendar firstCal = Calendar.getInstance();
			firstCal.setTime(startTime);

			Calendar lastCal = Calendar.getInstance();
			lastCal.setTime(endTime);

			String years = String.valueOf(firstCal.get(Calendar.YEAR)) + "-" + String.valueOf(lastCal.get(Calendar.YEAR));
			String months = String.valueOf((firstCal.get(Calendar.MONTH) + 1)) + "-" + String.valueOf((lastCal.get(Calendar.MONTH) + 1));
			String time1 = taskvo.getExec_time1();
			String time2 = taskvo.getExec_time2();
			String arr[] = time2.split(":");

			String cron_ex = "";
			if (taskvo.getExec_type() == 1) {// 月日时
				// 0 30 1 10 * ? 2016-2017
				cron_ex = "0 " + Integer.parseInt(arr[1]) + " " + Integer.parseInt(arr[0]) + " " + time1 + " " + months + " ? " + years;
			} else if (taskvo.getExec_type() == 2) {// 月周时
				// 0 15 10 ? * MON-FRI 2017-2017
				cron_ex = "0 " + Integer.parseInt(arr[1]) + " " + Integer.parseInt(arr[0]) + " ? " + months + " " + time1 + " " + years;
			} else if (taskvo.getExec_type() == 3) {// 时间段
				// 0 30 1 * * ? *
				cron_ex = "0 " + Integer.parseInt(arr[1]) + " " + Integer.parseInt(arr[0]) + " * " + months + " ? " + years;
			}
			taskvo.setCron_expression(cron_ex);
			rows = taskService.addTimedTask(taskvo);
		}
		if (1 == flag) {
			if (taskvo.getExecuteWay() == 1) {
				try {
					String path = request.getSession().getServletContext().getRealPath("");
					QuartzTask job = new QuartzTask();
					QuartzManager.addJob(task.getId() + "&" + taskvo.getTaskName(), job, taskvo, taskService, sourceTargetDefService, user, path);
				} catch (SchedulerException e) {
					e.printStackTrace();
				} catch (ParseException e) {
					e.printStackTrace();
				}
			}
			this.easyui_outJsonByMsg("增加成功");
			PreMsg ps = PreTaskManager.startPretreatment(task, super.getLoginUser());
			return;
		}
	}

	/**
	 * 获取URL
	 */
	@RequestMapping("getTimedTaskByTaskId")
	public void getTimedTaskByTaskId(@RequestParam(required = true, defaultValue = "") String Id, HttpServletResponse resp) {
		try {
			resp.setContentType("textml;charset=UTF-8");
			resp.setHeader("Cache-Control", "no-cache");
			resp.setHeader("Cache-Control", "no-store");
			resp.setDateHeader("Expires", 0L);
			resp.setHeader("Pragma", "no-cache");
			TimedTaskBean taskvo = taskService.getTimedTaskByTaskId(Id);
			String str = JSONArray.fromObject(taskvo).toString();
			PrintWriter out = resp.getWriter();
			out.write(str);
			resp.flushBuffer();
			// this.easyui_outJsonList(dbSourceUserEasyUiData);
		} catch (Exception e) {
			e.printStackTrace();
		}
	}

	/**
	 * 根据开始时间和结束时间返回时间段内的时间集合
	 * 
	 * @param beginDate
	 * @param endDate
	 * @return List
	 */
	public static String getDatesBetweenTwoDate(Date beginDate, Date endDate) {
		StringBuffer sb = new StringBuffer();
		sb.append(beginDate);// 把开始时间加入集合
		Calendar cal = Calendar.getInstance();
		// 使用给定的 Date 设置此 Calendar 的时间
		cal.setTime(beginDate);
		boolean bContinue = true;
		while (bContinue) {
			// 根据日历的规则，为给定的日历字段添加或减去指定的时间量
			cal.add(Calendar.DAY_OF_MONTH, 1);
			// 测试此日期是否在指定日期之后
			if (endDate.after(cal.getTime())) {
				sb.append(cal.getTime());
			} else {
				break;
			}
		}
		return sb.toString();
	}

	private Task vo2object(TimedTaskBean taskvo) {
		if (taskvo == null) {
			return null;
		}
		Task task = new Task();
		task.setId(taskvo.getId());
		task.setTaskNo(taskvo.getTaskNo());
		task.setTaskName(taskvo.getTaskName());
		task.setTaskType(taskvo.getTaskType());
		task.setSourceId(taskvo.getSourceId());
		task.setTargetId(taskvo.getTargetId());
		task.setScanTaskId(taskvo.getScanTaskId());
		task.setTemplateId(taskvo.getTemplateId());
		task.setThreadCount(taskvo.getThreadCount());
		task.setTruncatetgtdata(taskvo.getTruncatetgtdata());
		task.setExecuteType(taskvo.getExecuteType());
		task.setExecuteWay(taskvo.getExecuteWay());
		task.setStartDate(taskvo.getStartDate());
		task.setEndDate(taskvo.getEndDate());
		task.setNextTimeExecuteDate(taskvo.getNextTimeExecuteDate());
		task.setStatus(taskvo.getStatus());
		task.setSumTotal(taskvo.getSumTotal());
		task.setCompleteTotal(taskvo.getCompleteTotal());
		task.setDescription(taskvo.getDescription());
		task.setLastUpdateDate(taskvo.getLastUpdateDate());
		task.setLastUpdatedBy(taskvo.getLastUpdatedBy());
		task.setCreationDate(taskvo.getCreationDate());
		task.setCreatedBy(taskvo.getCreatedBy());
		task.setAttribute1(taskvo.getAttribute1());
		task.setAttribute2(taskvo.getAttribute2());
		task.setAttribute3(taskvo.getAttribute3());
		task.setAttribute4(taskvo.getAttribute4());
		task.setAttribute5(taskvo.getAttribute5());
		task.setAttribute6(taskvo.getAttribute6());
		task.setAttribute7(taskvo.getAttribute7());
		task.setAttribute8(taskvo.getAttribute8());
		task.setAttribute9(taskvo.getAttribute9());
		task.setAttribute10(taskvo.getAttribute10());
		task.setDropTmp(taskvo.getDropTmp());
		task.setExecuteCount(taskvo.getExecuteCount());
		task.setRebuildTarget(taskvo.getRebuildTarget());
		task.setSynTag(taskvo.getSynTag());
		task.setSplitNumber(taskvo.getSplitNumber());
		task.setSubmitNumber(taskvo.getSubmitNumber());
		task.setExecuteCondition(taskvo.getExecuteCondition());
		task.setSkipSucceed(taskvo.getSkipSucceed());
		task.setPretreatmentCount(taskvo.getPretreatmentCount());
		task.setRetmessage(taskvo.getRetmessage());
		task.setPretreatmentLock(taskvo.getPretreatmentLock());
		task.setIsResume(taskvo.getIsResume());
		task.setSkipDirtyData(taskvo.getSkipDirtyData());
		task.setSkipTmptab(taskvo.getSkipTmptab());
		task.setIsSysCount(taskvo.getIsSysCount());
		if (taskvo.getTgtTmpTableSpace() != null && !",".equals(taskvo.getTgtTmpTableSpace())) {
			task.setTgtTmpTableSpace(taskvo.getTgtTmpTableSpace());
		}
		task.setRulesPath(taskvo.getRulesPath());
		task.setInterfaceUrl(taskvo.getInterfaceUrl());
		task.setTimeDiffent(taskvo.getTimeDiffent());
		task.setDataBase(taskvo.getDataBase());
		task.setAllTab(taskvo.getAllTab());
		return task;
	}

	/**
	 * 算法模板
	 */
	@RequestMapping("getAlgorithmTemplate")
	public void getAlgorithmTemplate(
			@RequestParam(required = true, defaultValue = "") String scanTaskId,
				@RequestParam(required = true, defaultValue = "") String sourceId) {

		Users users = (Users) session.getAttribute("user");

		List<ScanTemplate> scanCurrentTemplateList = taskService.getAlgorithmTemplate(users, scanTaskId, sourceId);
		this.easyui_outJsonList(scanCurrentTemplateList);
	}

	/**
	 * 获取列任务
	 */
	@RequestMapping("getColumnTask")
	public void getColumnTask(@RequestParam(required = true, defaultValue = "") String tableId) {
		List<TableColumnsTask> columnList = taskService.getColumnTask(tableId);
		PageInfo<TableColumnsTask> pi = new PageInfo<TableColumnsTask>(columnList);
		this.easyui_outPageJsonByMsg(pi.getList(), pi.getTotal(), "", "yyyy-MM-dd HH:mm:ss");
	}

	/**
	 * 获取任务
	 */
	@RequestMapping("getTaskByTaskId")
	public void getTaskByTaskId(@RequestParam(required = true, defaultValue = "") String taskId) {
		Task task = taskService.selectByPrimaryKey(taskId);
		this.easyui_outJson(task);
	}

	/**
	 * 修改任务
	 */
	@RequestMapping("updateByPrimaryKeySelective")
	public void updateByPrimaryKeySelective(TimedTaskBean taskvo, String releation) throws Exception {
		SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");
		Users user = (Users) session.getAttribute("user");
		Task task = vo2object(taskvo);
		int retNum = taskService.getPrepareRel(task.getId(), releation);
		Task task1 = taskService.selectByPrimaryKey(task.getId());
		int flag = taskService.updateByPrimaryKeySelective(task, releation, user.getUserId());
		if (taskvo.getExecuteWay() == 1) {
			Date startTime = sdf.parse(taskvo.getStart_time());
			Date endTime = sdf.parse(taskvo.getEnd_time());
			Calendar firstCal = Calendar.getInstance();
			firstCal.setTime(startTime);

			Calendar lastCal = Calendar.getInstance();
			lastCal.setTime(endTime);

			String years = String.valueOf(firstCal.get(Calendar.YEAR)) + "-" + String.valueOf(lastCal.get(Calendar.YEAR));
			String months = String.valueOf((firstCal.get(Calendar.MONTH) + 1)) + "-" + String.valueOf((lastCal.get(Calendar.MONTH) + 1));
			String time1 = taskvo.getExec_time1();
			String time2 = taskvo.getExec_time2();
			String arr[] = time2.split(":");

			String cron_ex = "";
			if (taskvo.getExec_type() == 1) {// 月日时
				// 0 30 1 10 * ? 2016-2017
				cron_ex = "0 " + Integer.parseInt(arr[1]) + " " + Integer.parseInt(arr[0]) + " " + time1 + " " + months + " ? " + years;
			} else if (taskvo.getExec_type() == 2) {// 月周时
				// 0 15 10 ? * MON-FRI 2017-2017
				cron_ex = "0 " + Integer.parseInt(arr[1]) + " " + Integer.parseInt(arr[0]) + " ? " + months + " " + time1 + " " + years;
			} else if (taskvo.getExec_type() == 3) {// 时间段
				// 0 30 1 * * ? *
				cron_ex = "0 " + Integer.parseInt(arr[1]) + " " + Integer.parseInt(arr[0]) + " * " + months + " ? " + years;
			}
			taskvo.setCron_expression(cron_ex);
			int rows = taskService.updateTimedTask(taskvo);
			if (rows > 0) {
				try {
					String path = request.getSession().getServletContext().getRealPath("");
					QuartzTask job = new QuartzTask();
					QuartzManager.modifyJobTime(task.getId() + "&" + taskvo.getTaskName(), job, taskvo, taskService, sourceTargetDefService, user, path);
				} catch (SchedulerException e) {
					e.printStackTrace();
				} catch (ParseException e) {
					e.printStackTrace();
				}
			}
		} else {
			taskService.deleteTimedTask(task.getId());
			QuartzManager.removeJob(task.getId() + "&" + taskvo.getTaskName());
		}
		if (flag > 0) {
			this.easyui_outJsonByMsg("保存成功");
			// 编辑只要执行脱敏,是否抓全部表
			if (!task.getExecuteType().equals(task1.getExecuteType()) || !task.getAllTab().equals(task1.getAllTab())) {
				// PreMsg ps =
				// PreTaskManager.startPretreatment(task,super.getLoginUser());
				taskService.updateTableTasks(task, task1);
			}
			// 编辑是否跳过脏数据,是否取自系统表直接更新表任务的数据
			if (!task.getSkipDirtyData().equals(task1.getSkipDirtyData()) || !task.getIsSysCount().equals(task1.getIsSysCount())
					|| (task.getThreadCount() != task1.getThreadCount()) || (task.getTruncatetgtdata() != task1.getTruncatetgtdata())) {
				taskService.updateSkipDirtyDataOrIsSysCount(task, task1);
			}
			// 修改用户关系重新预处理
			if (retNum == 0) {
				// PreMsg ps =
				// PreTaskManager.startPretreatment(task,super.getLoginUser());
			} else {// 更新表任务
				taskService.updateTableTask(task);
			}
		} else {
			this.easyui_outJsonByErrorMsg("保存失败");
		}
	}

	/**
	 * 获取任务源目标
	 */
	@SuppressWarnings("rawtypes")
	@RequestMapping("getSourceTargetById")
	public void getSourceTargetById(
			@RequestParam(required = true, defaultValue = "") String Id,
				@RequestParam(required = true, defaultValue = "") String mediaType) {

		String userId = ((Users) (session.getAttribute("user"))).getUserId();
		List<Map> list = taskService.getSourceTargetById(Id, mediaType, userId);
		this.easyui_outJsonList(list);
	}

	/**
	 * 脱敏配置扫描
	 */
	@SuppressWarnings("rawtypes")
	@RequestMapping("getScanTask")
	public void getScanTask(@RequestParam(required = true, defaultValue = "") String scanTaskId) {
		List<Map> list = taskService.getScanTask(scanTaskId);
		this.easyui_outJsonList(list);
	}

	/**
	 * 算法模板
	 * 
	 * @param templateId
	 */
	@SuppressWarnings("rawtypes")
	@RequestMapping("getTemplate")
	public void getTemplate(@RequestParam(required = true, defaultValue = "") String templateId) {
		List<Map> list = taskService.getTemplate(templateId);
		this.easyui_outJsonList(list);
	}
	/**
	 * 获取关系
	 * 
	 * @param
	 */
	@RequestMapping("getTaskTabOwnerReltion")
	public void getTaskTabOwnerReltion(@RequestParam(required = true, defaultValue = "") String taskId) {
		List<TaskTabownerRelation> list = taskService.getTaskTabOwnerReltion(taskId);
		this.easyui_outJsonList(list);
	}

	/**
	 * 查看状态
	 */
	@RequestMapping("lookTaskStatus")
	public void lookTaskStatus(@RequestParam(required = true, defaultValue = "") String taskId) {
		TaskStatusPro taskStatusPro = taskService.lookTaskStatus(taskId);
		this.easyui_outJson(taskStatusPro);
	}

	/**
	 * 修改状态
	 */
	@SuppressWarnings("unused")
	@RequestMapping("modStatus")
	public void modStatus(@RequestParam(required = true, defaultValue = "") String taskId, @RequestParam(required = true, defaultValue = "") String status) {
		int flag = taskService.modStatus(taskId, status);
	}

	/**
	 * 获取表空间
	 */
	@SuppressWarnings("unused")
	@RequestMapping("getTablespaceByTaskId")
	public void getTablespaceByTaskId(
			@RequestParam(required = true, defaultValue = "") String taskId,
				@RequestParam(required = true, defaultValue = "") String type,
				HttpServletResponse resp) {
		try {
			resp.setContentType("textml;charset=UTF-8");
			resp.setHeader("Cache-Control", "no-cache");
			resp.setHeader("Cache-Control", "no-store");
			resp.setDateHeader("Expires", 0L);
			resp.setHeader("Pragma", "no-cache");
			Users user = (Users) session.getAttribute("user");
			Task task = taskService.selectByPrimaryKey(taskId);
			String stid = "";
			if ("SOURCE".equals(type)) {
				stid = task.getSourceId();
			} else if ("TARGET".equals(type)) {
				stid = task.getTargetId();
			}
			SourceTargetDef sourceTargetDef = sourceTargetDefService.selectByPrimaryKey(stid);
			EasyTreeData dbSourceUserEasyUiData = null;
			if ("ORACLE".equals(sourceTargetDef.getDataBase())) {
				dbSourceUserEasyUiData = taskService.getTablespaceByTaskId(taskId, type);
			} else {
				dbSourceUserEasyUiData = taskService.getDB2TablespaceByTaskId(taskId, type);
			}
			String str = JSONArray.fromObject(dbSourceUserEasyUiData).toString();
			PrintWriter out = resp.getWriter();
			out.write(str);
			resp.flushBuffer();
		} catch (IOException e) {
			e.printStackTrace();
		}

	}

	/**
	 * 添加库结构迁移
	 */
	@RequestMapping("addDbStructureTask")
	public void addDbStructureTask(
			@RequestParam(required = true, defaultValue = "") String sourceTableOwner,
				@RequestParam(required = true, defaultValue = "") String targetTableOwner,
				DbStructure dbStructure) {
		Users user = super.getLoginUser();
		int flag = taskService.addDbStructureTask(sourceTableOwner, targetTableOwner, dbStructure, user);
		if (flag > 0) {
			this.easyui_outJsonByMsg("添加成功!");
		} else {
			this.easyui_outJsonByErrorMsg("添加失败!");
		}
	}

	/**
	 * 获取版本
	 */
	@RequestMapping("getVer")
	public void getVer(
			@RequestParam(required = true, defaultValue = "") String taskId,
				@RequestParam(required = true, defaultValue = "") String type,
				@RequestParam(required = true, defaultValue = "") String database) {
		List<Map<String, String>> list = taskService.getVer(taskId, type, database);
		this.easyui_outJsonList(list);
	}

	/**
	 * 获取类型
	 */
	@RequestMapping("getOptType")
	public void getOptType(@RequestParam(required = true, defaultValue = "") String taskId) {
		List<Map<String, String>> list = taskService.getOptType(taskId);
		this.easyui_outJsonList(list);
	}

	/**
	 * 查询DbStructure
	 * 
	 * @param taskId
	 */
	@RequestMapping("getFileMes")
	public void getFileMes(@RequestParam(required = true, defaultValue = "") String taskId) {
		DbStructure dbStructure = taskService.getFileMes(taskId);
		this.easyui_outJson(dbStructure);
	}

	/*
	 * 获取表空间关系
	 */
	@RequestMapping("getSourceTableSpaceRel")
	public void getSourceTableSpaceRel(@RequestParam(required = true, defaultValue = "") String taskId) {
		List<TaskTableSpaceReleation> list = taskService.getSourceTableSpaceRel(taskId);
		this.easyui_outJsonList(list);
	}

	/**
	 * 编辑
	 */
	@SuppressWarnings("unused")
	@RequestMapping("modDbStructureTask")
	public void modDbStructureTask(
			@RequestParam(required = true, defaultValue = "") String sourceTableOwner,
				@RequestParam(required = true, defaultValue = "") String targetTableOwner,
				DbStructure dbStructure) {
		Users user = super.getLoginUser();
		int flag = taskService.modDbStructureTask(sourceTableOwner, targetTableOwner, dbStructure, user);
		this.easyui_outJsonByMsg("成功");
	}

	/**
	 * 发送成功SOCKET
	 */
	@RequestMapping("callSockSucc")
	public void callSockSucc(@RequestParam(required = true, defaultValue = "") String taskId) {
		Task task = taskService.selectByPrimaryKey(taskId);
		List<Map<String, String>> scanResAttri1 = taskService.getScanResAttrByTaskId(taskId);

		ZxBaseInfoMapper zxBaseInfoMapper = (ZxBaseInfoMapper) SpringUtil.getBean("zxBaseInfoMapper");
		// 发送短信
		String smsContact = Messages.getString("sms.mobile");

		// 任务单号[taskNo]的脱敏任务结束，时间：endTime，耗时processTime。
		String messageString = Messages.getString("sms.ZxFileToFileEnd");

		String taskId1 = scanResAttri1.get(0).get("ATTRIBUTE1").split(",")[1];
		ZxBaseInfo zxbaseInfo = zxBaseInfoMapper.selectByPrimaryKey(taskId1);

		messageString = messageString.replace("taskNo", zxbaseInfo.getTaskNo());
		SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
		messageString = messageString.replace("endTime", sdf.format(task.getEndDate()));

		long startDate = task.getStartDate().getTime();
		long endDate = task.getEndDate().getTime();
		long time = endDate - startDate;

		String dateStr = formatTime(time);

		messageString = messageString.replaceAll("processTime", dateStr);

		try {
			if (smsContact.contains(",")) {
				String smsContactArr[] = smsContact.split(",");
				for (int i = 0; i < smsContactArr.length; i++) {
					System.out.println("手机号：" + smsContactArr[i]);
					SocketUtil.sendSms(smsContactArr[i], messageString);
				}
			} else {
				SocketUtil.sendSms(smsContact, messageString);
			}
		} catch (Exception e) {
			logger.error("发送短信失败!");
		}
		SocketUtil.callSocketServer(Messages.getString("sms.SocketServerIp"), Integer.parseInt(Messages.getString("sms.SocketServerPort")), "*#huarui#*|"
				+ zxbaseInfo.getTaskNo() + "|1");
	}

	public static String formatTime(Long ms) {
		Integer ss = 1000;
		Integer mi = ss * 60;
		Integer hh = mi * 60;
		Integer dd = hh * 24;

		Long day = ms / dd;
		Long hour = (ms - day * dd) / hh;
		Long minute = (ms - day * dd - hour * hh) / mi;
		Long second = (ms - day * dd - hour * hh - minute * mi) / ss;
		Long milliSecond = ms - day * dd - hour * hh - minute * mi - second * ss;

		StringBuffer sb = new StringBuffer();
		if (day > 0) {
			sb.append(day + "天");
		}
		if (hour > 0) {
			sb.append(hour + "小时");
		}
		if (minute > 0) {
			sb.append(minute + "分");
		}
		if (second > 0) {
			sb.append(second + "秒");
		}
		if (milliSecond > 0) {
			sb.append(milliSecond + "毫秒");
		}
		return sb.toString();
	}

	/**
	 * 编辑
	 * 
	 * @throws Exception
	 */
	@RequestMapping("getTemTableSpace")
	public void getTemTableSpace(@RequestParam(required = true, defaultValue = "") String targetId) throws Exception {
		SourceTargetDef sourceTargetDef = sourceTargetDefService.selectByPrimaryKey(targetId);
		List<Map<String, String>> list1 = new ArrayList<Map<String, String>>();
		if (sourceTargetDef.getDataBase().equals("ORACLE") || sourceTargetDef.getDataBase().equals("DB2")) {
			ConnectionBroker cb = new ConnectionBroker();
			Connection connection = cb.makeConnection(targetId, null);
			List<Map<String, Object>> list = DBUtils.getTargetTableSpaces(connection, sourceTargetDef.getDataBase());
			if (list.size() <= 0) {
				Map<String, String> map = new HashMap<String, String>();
				map.put("code", "");
				map.put("value", "--请选择--");
				list1.add(map);
				this.easyui_outJsonList(list1);
			} else {
				Map<String, String> select = new HashMap<String, String>();
				select.put("code", "");
				select.put("value", "--请选择--");
				list1.add(select);
				for (Map<String, Object> map : list) {
					String tbsName = (String) map.get("TBSNAME");
					String tbsSize = (String) map.get("TBSSIZE");
					Map<String, String> map1 = new HashMap<String, String>();
					map1.put("code", tbsName);
					map1.put("value", "表空间:" + tbsName + " 可用大小:" + tbsSize + "MB");
					list1.add(map1);
				}
				this.easyui_outJsonList(list1);
			}
		} else {
			this.easyui_outJsonByMsg("otherDataBase");
		}
	}

	/************************************* 李果文添加查询本地脱敏成功的任务 *************************************/
	@SuppressWarnings({ "rawtypes", "unchecked" })
	@RequestMapping("getTaskName")
	public void getTaskName() {

		List<Map<String, String>> list1 = new ArrayList<Map<String, String>>();

		List<Map<String, String>> list = taskService.getTaskName();

		for (Map<String, String> map : list) {
			String taskName = map.get("taskName");
			String id = map.get("id");
			Map map1 = new HashMap();
			map1.put("code", id);
			map1.put("value", taskName);
			list1.add(map1);
		}
		this.easyui_outJsonList(list1);
	}

	@SuppressWarnings({ "rawtypes", "unchecked" })
	@RequestMapping("getOwners")
	public void getOwners(String taskId) {

		List<Map<String, String>> list1 = new ArrayList<Map<String, String>>();
		if (!"".equals(taskId)) {
			List<TableTask> list = tableTaskService.getTableTaskByTaskId(taskId);
			String tableOwner = "";
			Map<String, String> map = new HashMap<String, String>();
			for (TableTask tableTask : list) {
				tableOwner = tableTask.getTableOwner();
				if (!map.containsKey(tableOwner)) {
					Map map1 = new HashMap();
					map1.put("code", tableOwner);
					map1.put("value", tableOwner);
					list1.add(map1);
					map.put(tableOwner, tableOwner);
				}
			}
		}
		this.easyui_outJsonList(list1);
	}

	@SuppressWarnings({ "rawtypes", "unchecked" })
	@RequestMapping("getTables")
	public void getTables(String tableOwner, String taskId) {

		List<Map<String, String>> list1 = new ArrayList<Map<String, String>>();
		if (!"".equals(taskId) && !"".equals(tableOwner)) {
			Task task = taskService.selectByPrimaryKey(taskId);
			String sourceId = task.getSourceId();
			SourceTargetDef sourceTargetDef = sourceTargetDefService.selectByPrimaryKey(sourceId);
			String dataBase = sourceTargetDef.getDataBase();
			String scanTaskId = task.getScanTaskId();
			List<Map<String, String>> list = tableTaskService.getTables(tableOwner, scanTaskId, sourceId, dataBase);
			for (Map<String, String> map : list) {
				Set<String> keySet = map.keySet();
				for (String key : keySet) {
					Map map1 = new HashMap();
					map1.put("code", key);
					map1.put("value", key);
					list1.add(map1);
				}
			}
		}
		this.easyui_outJsonList(list1);
	}

	@RequestMapping("getCompareData")
	public void getCompareData(String taskId, String tableOwner, String tableName, HttpServletResponse resp) throws IOException {

		List<Map<String, List<LinkedHashMap<String, String>>>> list = null;
		if (!"".equals(taskId) && !"".equals(tableOwner) && !"".equals(tableName)) {
			Task task = taskService.selectByPrimaryKey(taskId);
			String sourceId = task.getSourceId();
			list = tableTaskService.getCompareData(taskId, tableOwner, tableName, sourceId);
		}
		String str = JsonUtil.toJson(list);
		// this.easyui_outJsonList(list);
		resp.getWriter().write(str);
	}

	// task/task/getTaskErrorinfoByTaskId.do' 根据taskid获取此任务整体错误信息
	@RequestMapping("getTaskErrorinfoByTaskId")
	public void getTaskErrorinfoByTaskId(
			@RequestParam(required = true, defaultValue = "1") Integer page,
				@RequestParam(required = true, defaultValue = "10") Integer rows,
				String taskId) {
		String sort = (request.getParameter("sort") == null) ? "CREATION_DATE" : request.getParameter("sort");
		sort = LoginSecurityValiUtil.getTableTaskErrorInfoMapperXml(sort);
		String order = (request.getParameter("order") == null) ? "DESC" : request.getParameter("order");
		PageHelper.startPage(page, rows);
		List<TableTaskErrorinfoBean> tabTaskErrorInfByTaskId = tableTaskService.getTabTaskErrorInfByTaskId(taskId, sort, order);
		PageInfo<TableTaskErrorinfoBean> pi = new PageInfo<TableTaskErrorinfoBean>(tabTaskErrorInfByTaskId);
		this.easyui_outPageJsonByMsg(pi.getList(), pi.getTotal(), "", "yyyy-MM-dd HH:mm:ss");
	}

	@RequestMapping("uploadFile")
	public void uploadFile(
			@RequestParam(value = "uploadFile", required = false) MultipartFile uploadfile,
				@RequestParam(required = true) String taskId,
				@RequestParam(required = false) String countData) {
		String msg = "";
		if (!"".equalsIgnoreCase(countData.trim()) && null != countData) {// 抽取数据
			msg = taskService.addCountData(taskId, countData);
		} else {// 文件导入
			msg = taskService.uploadFile(uploadfile, taskId);
		}
		if ("解析文件成功!".equalsIgnoreCase(msg)) {
			this.easyui_outJsonByMsg("文件解析成功!");
		} else if ("导入脱敏信息成功!".equalsIgnoreCase(msg)) {
			this.easyui_outJsonByMsg(msg);
		} else {
			this.easyui_outJsonByErrorMsg(msg);
		}
	}

	/**
	 * 查看状态--完成条数
	 */
	@RequestMapping("lookTaskStatus1")
	public void lookTaskStatus1(@RequestParam(required = true, defaultValue = "") String taskId) {
		TaskStatusPro taskStatusPro = taskService.lookTaskStatus1(taskId);
		this.easyui_outJson(taskStatusPro);
	}

	@RequestMapping("exportCsv")
	public void exportCsv(@RequestParam(required = true) String taskId, HttpServletRequest request, HttpServletResponse response) {
		try {
			List<String> maskingInfo = taskService.getFileData(taskId);
			String excelName = "temp" + System.currentTimeMillis() + ".csv";
			response.setContentType("multipart/form-data");
			response.setHeader("Content-Disposition", "attachment;filename=" + new String(excelName.getBytes("UTF-8"), "ISO-8859-1"));
			OutputStream out = response.getOutputStream();
			for (String data : maskingInfo) {
				out.write(data.getBytes());
				out.write("\n".getBytes());
			}
			out.close();
		} catch (UnsupportedEncodingException e) {
			e.printStackTrace();
		} catch (IOException e) {
			e.printStackTrace();
		}
	}
	private String Md5(String str) {
		MessageDigest md5 = null;
		StringBuilder sb = new StringBuilder(40);
		try {
			str = java.net.URLEncoder.encode(str, "utf-8");
			md5 = MessageDigest.getInstance("MD5");
			byte[] bs = md5.digest(str.getBytes("UTF-8"));
			for (byte x : bs) {
				if ((x & 0xff) >> 4 == 0) {
					sb.append("0").append(Integer.toHexString(x & 0xff));
				} else {
					sb.append(Integer.toHexString(x & 0xff));
				}
			}
		} catch (Exception e) {
			e.printStackTrace();
		}
		
		System.out.println("输出=::"+sb.toString());
		
		return sb.toString();
		
	}
	
	
	private void retJsonObject(String dataMsg,List<OutputTask> taskList,String stat,String code,String resultMsg){
		ResultData resultData = new ResultData();
		resultData.setMsg(dataMsg);
		resultData.setTaskList(taskList);
		resultData.setStat(stat);
		Resultmsg resultmsg = new Resultmsg();
		resultmsg.setCode(code);
		resultmsg.setMsg(resultMsg);
		JsonBean JsonBean = new JsonBean();
		JsonBean.setResultData(resultData);
		JsonBean.setResultmsg(resultmsg);
		getResponse().setContentType("text/html;charset=UTF-8");
		outString(JSONSerializer.serialize(JsonBean));
	}
	
	private void retErrorJsonObject(String dataMsg,List<OutputTask> taskList,String stat,String code,String resultMsg){
		Resultmsg resultmsg = new Resultmsg();
		resultmsg.setCode(code);
		resultmsg.setMsg(resultMsg);
		JsonBean JsonBean = new JsonBean();
		JsonBean.setResultmsg(resultmsg);
		getResponse().setContentType("text/html;charset=UTF-8");
		outString(JSONSerializer.serialize(JsonBean));
	}



	@RequestMapping("/autoSuccessSftpTarGzTaskMesage")
	public void autoSuccessSftpTarGzTaskMesage(@RequestBody String entity){
		List<Map> retMaps =ftpTaskService.getTaskMaps();
		Resultmsg resultmsg = new Resultmsg();
		ResultData resultData = new ResultData();
		resultData.setMapList(retMaps);
		resultmsg.setCode("0000");
		resultmsg.setMsg("成功！");
		JsonBean JsonBean = new JsonBean();
		JsonBean.setResultData(resultData);
		JsonBean.setResultmsg(resultmsg);
		getResponse().setContentType("text/html;charset=UTF-8");
		outString(JSONSerializer.serialize(JsonBean));

	}

}
