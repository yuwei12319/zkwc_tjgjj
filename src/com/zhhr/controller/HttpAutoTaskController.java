package com.zhhr.controller;
import java.io.FileInputStream;
import java.io.UnsupportedEncodingException;
import java.net.URLDecoder;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import javax.annotation.Resource;
import javax.servlet.ServletContext;
import javax.servlet.http.HttpServletResponse;

import com.core.pool.ThreadPool;
import com.core.utils.FileUtils;
import com.core.utils.StringUtils;
import com.file.mask.TableTimingFileToFileJob;
import com.zhhr.dao.*;
import com.zhhr.entity.*;
import com.zhhr.service.*;
import com.zhhr.util.ParamUtil;
import org.apache.avro.generic.GenericData;
import org.apache.log4j.Logger;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import com.core.mask.TaskManager;
import com.core.mask.bean.TaskMsg;
import com.core.pretreatment.PreTaskManager;
import com.core.pretreatment.bean.PreMsg;
import javax.servlet.http.HttpServletRequest;
import com.zhhr.entity_http.AutoDsdSourceTask;
import com.zhhr.entity_http.AutoDsdTask;
import com.zhhr.entity_http.DatasourceTarget;
import com.zhhr.entity_http.JsonBean;
import com.zhhr.entity_http.OutputAutoTask;
import com.zhhr.entity_http.OutputTask;
import com.zhhr.entity_http.ResultData;
import com.zhhr.entity_http.Resultmsg;
import com.zhhr.util.DictUtil;
import com.zhhr.util.TypeChange;
import com.zhhr.util.UUIDUtil;
import com.zhhr.util.json.JSONSerializer;
import org.springframework.web.multipart.MultipartFile;

/**
 * @author Administrator
 * 
 */
@Controller
// http://ip:8080/hdm/maskingTask/search?
// username=11111& masking_key=47C9E595-15B9-BE72-BE7D-8D77E522A754&
// timestamp=132099090989&format=json&sign=423010771B2D6ABFB05478B6FB2952EC
// &data= {}
@RequestMapping("/autoTask")
public class HttpAutoTaskController extends BaseController {
	private static Logger logger = Logger.getLogger(HttpAutoTaskController.class);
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
	private ScanService scanService;

	/**
	 * http://ip:8080/hdm/autoTask/autoTask?username=11111&
	 * masking_key=47C9E595-15B9-BE72-BE7D-8D77E522A754&
	 * timestamp=132099090989&format=json&
	 * sign=423010771B2D6ABFB05478B6FB2952EC&data= {}
	 * dsdcode   订单号
	 * 自动脱敏任务执行
	 */
	@RequestMapping("/autoTask")
	public void taskExecute(@RequestBody String entity,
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
			@RequestParam(required = true, defaultValue = "") String IF_DESENS_BY_DSD//是否按导数单字段脱敏：	 y是 n否
				) {
		logger.info("自动脱敏！dsdcode=:"+dsdcode);
		logger.info("自动脱敏！executeUserId=:"+executeUserId+"|是否按导数单字段脱敏IF_DESENS_BY_DSD=:"+IF_DESENS_BY_DSD);


		if(null==executeUserId || "".equals(executeUserId.trim())){
			//执行自动脱敏任务信息
			logger.error("导数单编号==："+dsdcode+"异常任务["+executeUserId+"]用户id为空！请重新登录再执行！");
			ResultData resultData = new ResultData();
			resultData.setMsg("用户id为空！请重新登录再执行");
			resultData.setStat("9999");
			getResponse().setContentType("text/html;charset=UTF-8");
			outString(JSONSerializer.serialize(resultData));
			return;
		}


		AutoDsdTask autoDsdTask = new AutoDsdTask();
		autoDsdTask.setDsdCode(dsdcode); autoDsdTask.setExecuteUserId(executeUserId);autoDsdTask.setIfDesensByDsd(IF_DESENS_BY_DSD);
		AutoTaskDsd autoTaskDsd1 = autoMaskingTaskService.getAutoDsdTaskByDsdCodeAndExecuteUserId(autoDsdTask);
		if(null !=autoTaskDsd1) {
			logger.info("null !=autoTaskDsd1导数单编号==：" + dsdcode + "|executeUserId=:" + executeUserId + "|autoTaskDsd1.getStatus()=:" + autoTaskDsd1.getStatus());
			//状态：0初始化；3执行中；4成功；5失败；9完成有失败;'
			if (autoTaskDsd1.getStatus() == 5) {

			} else {
				ResultData resultData = new ResultData();
				resultData.setMsg("导数单编号==：" + dsdcode + "任务正在执行中！");
				resultData.setStat("9997");
				getResponse().setContentType("text/html;charset=UTF-8");
				outString(JSONSerializer.serialize(resultData));
				return;
			}
		}

		new Thread(new Runnable() {
			@Override
			public void run() {
				//----------------------------start-----------
				String realPath = ParamUtil.getParamValue("realPath");
				try{
					if(null!=request && null != request.getSession()
							&& null!=request.getSession().getServletContext()
							&& null!=request.getSession().getServletContext().getRealPath("")
					){
						try{
							realPath = request.getSession().getServletContext().getRealPath("");
						}catch(Exception e){
							logger.info("null != request.getSession()");
							realPath = ParamUtil.getParamValue("realPath");
						}

						logger.info("null != request.getSession()");
					}
				}catch(Exception e){
					logger.error(e.getMessage());
					realPath = ParamUtil.getParamValue("realPath");
				}


				logger.info("realPath=:"+realPath);
				/** * 1.excel路径  2.源名称   3.字符集   4.分隔符   5.文件路径   6.后缀   7.线程数  */
				Users user = null;
				try{
					user = (Users) session.getAttribute("user");
				}catch(Exception e){
					logger.error("Session中user异常"+e.getMessage());
				}

				String userId = executeUserId;
				logger.info("user===:"+user);logger.info("userId===:"+userId);
				if(null ==user){
					user = userskService.selectByUserLogin(userId);
					//	user = userskService.selectByPrimaryKey(userId);
				}
				String deEntity="";
				try {
					deEntity = URLDecoder.decode(entity,"UTF-8");
				} catch (UnsupportedEncodingException e) {
					// TODO Auto-generated catch block
					e.printStackTrace();
				}
				logger.info("deEntity=:"+deEntity);
				//对应每个tab页的信息：
				List<AutoDsdSourceTask> autoTasks = JSONSerializer.JSON2AutoTask(deEntity);// 转换bean
				List<AutoDsdSourceTask> autoTasks2 = new ArrayList<AutoDsdSourceTask>();

				String task_type = "";//   文件到文件FILE_TO_FILE   库到文件DB_TO_FILE


				for(AutoDsdSourceTask autoDsdSourceTask:autoTasks){
					SourceTargetDef sourceTargetDef = sourceTargetDefMapper.selectSourceByName(autoDsdSourceTask.getSourceName());
					if(null == sourceTargetDef){
						logger.error(autoDsdSourceTask.getSourceName()+"不存在！");
						ResultData resultData = new ResultData();
						resultData.setMsg(autoDsdSourceTask.getSourceName()+"不存在！");
						resultData.setStat("9998");
						getResponse().setContentType("text/html;charset=UTF-8");
						outString(JSONSerializer.serialize(resultData));
						return;
					}
					if("FILE".equals(sourceTargetDef.getMediaType())) {//FILE DB
						task_type="FILE_TO_FILE";
					}else{
						task_type="DB_TO_FILE";
					}


					List<SourceUser>  lists = sourceUserMapper.querySourceUserBySourceTargetIdAndUserId(sourceTargetDef.getSourceTargetId(), user.getUserId());
					if(null== lists || lists.size()<=0){
						//return "{"+key+"}导入失败！您无源["+key+"]访问权限 ，请联系脱敏平台管理员授权！";
						String retmessage = "{"+autoDsdSourceTask.getSourceName()+"}导入失败！您无源["+autoDsdSourceTask.getSourceName()+"]访问权限 ，请联系脱敏平台管理员授权！";
						logger.error(retmessage);
						ResultData resultData = new ResultData();
						resultData.setMsg(retmessage);
						resultData.setStat("9998");
						getResponse().setContentType("text/html;charset=UTF-8");
						outString(JSONSerializer.serialize(resultData));
						return;
					}

					String UUID = UUIDUtil.getUUID();
					autoDsdSourceTask.setTargetId(UUID); autoDsdSourceTask.setTaskId(UUID); autoDsdSourceTask.setScanTaskId(UUID);
					autoDsdSourceTask.setSourceId(sourceTargetDef.getSourceTargetId());
					autoTasks2.add(autoDsdSourceTask);
				}
				AutoDsdTask autoTaskss = new AutoDsdTask();
				autoTaskss.setIfDesensByDsd(IF_DESENS_BY_DSD);
				autoTaskss.setDsdCode(dsdcode); autoTaskss.setSJJSR(SJJSR); autoTaskss.setXmCode(xmCode); autoTaskss.setXmSSS(xmSSS);
				autoTaskss.setWYRY(WYRY); autoTaskss.setCreateName(createName); autoTaskss.setAttribute1(attribute1);
				autoTaskss.setAttribute2(attribute2); autoTaskss.setAttribute3(attribute3); autoTaskss.setAttribute4(attribute4);
				autoTaskss.setExecuteUserId(executeUserId); autoTaskss.setAutoTasks(autoTasks2);autoTaskss.setTasktype(task_type);
				//创建自动脱敏任务信息
				try{

					OK:
					if(null !=autoTaskDsd1){
						logger.info("null !=autoTaskDsd1导数单编号==："+dsdcode+"|executeUserId=:"+executeUserId+"|autoTaskDsd1.getStatus()=:"+autoTaskDsd1.getStatus());
						//状态：0初始化；3执行中；4成功；5失败；9完成有失败;'
						if(autoTaskDsd1.getStatus()==5) {
							delAutoDsd( dsdcode , executeUserId);
							autoMaskingTaskService.createAutoDsdTask(autoTaskss, user);
							//ResultData resultData = new ResultData();
							//resultData.setMsg("导数单编号==："+dsdcode+"异常任务["+executeUserId+"]重新执行中！");
							logger.info("导数单编号==："+dsdcode+"异常任务["+executeUserId+"]重新执行中！跳出！");
							//resultData.setStat("9984");
							//getResponse().setContentType("text/html;charset=UTF-8");
							//outString(JSONSerializer.serialize(resultData));
							//return;
							break OK;
						}

						logger.error("导数单编号==："+dsdcode+"任务正在执行中！");
						/*** 重新执行的逻辑*/
						//String msg = startAutoTask(null,null, false,autoTaskss);
						List<AutoSubTaskDsd> autoSubTasks = autoSubTaskDsdMapper.selectListByTaskDsdId(autoTaskDsd1.getId());
						if(null != autoSubTasks && autoSubTasks.size()>=1){
							for(AutoSubTaskDsd autoSubTaskDsd:autoSubTasks){
								Task task = taskService.selectByPrimaryKey(autoSubTaskDsd.getTaskId());
								if(task!=null){
									//执行中3    初始化0    预处理中1
									if(null!=task.getStatus() && (task.getStatus()!=3 && task.getStatus()!=0 && task.getStatus()!=1)){
										logger.info("导数单编号==："+dsdcode+"任务启动"+task.getTaskName());
										startAutoSubTask(task.getId(),false,user);
									}else{
										logger.info("导数单编号==："+dsdcode+"|任务名=："+task.getTaskName()+"|状态=："+task.getStatus());
									}
								}else{
									logger.error("导数单编号==："+dsdcode+"任务正在执行中！"+autoSubTaskDsd.getSyscode()+"任务为空！");
								}
							}
						}
						// this.easyui_outJsonByErrorMsg("导数单编号==："+dsdcode+"任务正在执行中！");
						ResultData resultData = new ResultData();
						resultData.setMsg("导数单编号==："+dsdcode+"任务正在执行中！");
						resultData.setStat("9997");
						getResponse().setContentType("text/html;charset=UTF-8");
						outString(JSONSerializer.serialize(resultData));
						return;
					}else{
						logger.info("null==autoTaskDsd1导数单编号==："+dsdcode+"|executeUserId=:"+executeUserId+"任务创建！");
						autoMaskingTaskService.createAutoDsdTask(autoTaskss, user);
					}
				}catch(Exception e){
					// 异常删除所有信息。
					delAutoDsd(dsdcode,executeUserId);
					e.printStackTrace();
					logger.error("导数单编号==："+dsdcode+"异常信息："+e.getMessage());
					// this.easyui_outJsonByErrorMsg("导数单编号==："+dsdcode+"异常信息："+e.getMessage());
					ResultData resultData = new ResultData();
					resultData.setMsg("导数单编号==："+dsdcode+"异常信息："+e.getMessage());
					resultData.setStat("9996");
					getResponse().setContentType("text/html;charset=UTF-8");
					outString(JSONSerializer.serialize(resultData));
					return;
				}
				//执行自动脱敏任务信息
				logger.info("导数单编号==："+dsdcode+"异常任务["+executeUserId+"]创建任务完成开始执行任务！");
				String msg = startAutoTask(null,null, false,autoTaskss,realPath);
				Resultmsg resultmsg = new Resultmsg();
				ResultData resultData = new ResultData();
				resultData.setMsg("执行成功！");
				resultData.setStat("0000");
				getResponse().setContentType("text/html;charset=UTF-8");
				outString(JSONSerializer.serialize(resultData));
				//----------------------------end------------
			}
		}).start();

		ResultData resultData = new ResultData();
		resultData.setMsg("启动成功！");
		resultData.setStat("0000");
		getResponse().setContentType("text/html;charset=UTF-8");
		outString(JSONSerializer.serialize(resultData));

	}

	/**
	 *
	 * @param dsdcode 导数单ｃｏｄｅ
	 * @param executeUserId　　执行人ｉｄ
	 */
	private void delAutoDsd(String dsdcode ,String executeUserId){
		String de_task ="delete from hd_task where id in (select a.task_id from hd_auto_sub_task_dsd a where hd_auto_task_dsd_id =(select id from hd_auto_task_dsd where dsd_code='"+dsdcode+"' and executeUserId='"+executeUserId+"'))";
		parametersMapper.executeSQL(de_task);
		String de_scan = "delete from hd_scan_task where scan_task_id in (select a.scan_task_id from hd_auto_sub_task_dsd a where hd_auto_task_dsd_id =(select id from hd_auto_task_dsd where dsd_code='"+dsdcode+"' and executeUserId='"+executeUserId+"'))";
		parametersMapper.executeSQL(de_scan);
		String de_st = "delete from hd_source_target_def where source_target_id in (select target_id from hd_auto_sub_task_dsd a where hd_auto_task_dsd_id =(select id from hd_auto_task_dsd where dsd_code='"+dsdcode+"' and executeUserId='"+executeUserId+"'))";
		parametersMapper.executeSQL(de_st);
		String de_AST = "delete from hd_auto_sub_task_dsd  where hd_auto_task_dsd_id =(select id from hd_auto_task_dsd where dsd_code='"+dsdcode+"' and executeUserId='"+executeUserId+"')";
		parametersMapper.executeSQL(de_AST);
		String de_AT = "delete from hd_auto_task_dsd where dsd_code='"+dsdcode+"' and executeUserId='"+executeUserId+"'";
		parametersMapper.executeSQL(de_AT);
		String up_dsd = "update a_daoshudan_zx set status=0 where dscode='"+dsdcode+"'";
		parametersMapper.executeSQL(up_dsd);
	}
	//返回自动任务进程信息
	@RequestMapping("/autoTaskRateOfProgress")
	public void autoTaskRateOfProgress(@RequestBody String entity,
			@RequestParam(required = true, defaultValue = "") String dsdcode,//1导数单号   不能为空
			@RequestParam(required = true, defaultValue = "") String executeUserId,//8.执行人（提交人）   不能为空
			@RequestParam(required = true, defaultValue = "") String sysCode//系统简称 tab页名
				) {
		//http://10.51.237.134:8080/hdm/autoTask/autoTaskRateOfProgress.do?dsdcode=005&xmCode=123&xmSSS=123&SJJSR=123
		logger.info("返回自动任务进程信息！http://10.51.237.134:8080/hdm/autoTask/autoTaskRateOfProgress.do?dsdcode="+dsdcode+"&executeUserId="+executeUserId);
		logger.info("返回自动任务进程信息！sysCode=:"+sysCode);
		/** 1.excel路径  2.源名称   3.字符集   4.分隔符   5.文件路径   6.后缀   7.线程数
		 *  返回：状态，返回信息，开始时间，结束时间，进度  百分比。
		 *  */
		AutoDsdTask autoDsdTask = new AutoDsdTask();
		autoDsdTask.setDsdCode(dsdcode);autoDsdTask.setExecuteUserId(executeUserId);
		 List<Task> tasks = autoMaskingTaskService.getTasksByDsdCodeAndExecuteUserId(autoDsdTask);
		if(null == tasks || tasks.size()==0){
			ResultData resultData = new ResultData();
			//resultData.setMsg(msg);
//--------错误信息返回--------------------------------------start---------------
/**AutoTaskDsd autoTaskDsd1 = autoMaskingTaskService.getAutoDsdTaskByDsdCodeAndExecuteUserId(autoDsdTask);
 * 			if(null !=autoTaskDsd1){
 * 				//状态：0初始化；3执行中；4成功；5失败；9完成有失败;'
 * 				if(autoTaskDsd1.getStatus()==5) {*/
			AutoTaskDsd autoTaskDsd1 = autoMaskingTaskService.getAutoDsdTaskByDsdCodeAndExecuteUserId(autoDsdTask);
//--------错误信息返回--------------------------------------end---------------


			if(null!=autoTaskDsd1.getRetmessage()){
				resultData.setMsg(autoTaskDsd1.getRetmessage().replace("'",""));
			}else{
				resultData.setMsg(autoTaskDsd1.getRetmessage());
			}

			resultData.setStat("9995");
		//	resultData.setMsg("执行成功！");
		//	resultData.setStat("0000");
		//	resultData.setTaskLists(null);
			resultData.setTaskLists(getErrorOutputAutoTasksByTasks(tasks,dsdcode,executeUserId));
			getResponse().setContentType("text/html;charset=UTF-8");
			outString(JSONSerializer.serialize(resultData));
			return;
		}else{
			ResultData resultData = new ResultData();
			//resultData.setMsg(msg);
			resultData.setMsg("执行成功！");
			resultData.setStat("0000");
			resultData.setTaskLists(getOutputAutoTasksByTasks(tasks,dsdcode,executeUserId));
			getResponse().setContentType("text/html;charset=UTF-8");
			outString(JSONSerializer.serialize(resultData));
			return;
		}

	}
	//自动脱敏结果返回信息   脱敏平台去请求审批平台
	@RequestMapping("/autoTaskRetMessage")
	public void autoTaskRetMessage(@RequestBody String entity,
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
		logger.info("自动脱敏！dsdcode=:"+dsdcode);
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
		autoTaskss.setDsdCode(dsdcode);
		autoTaskss.setSJJSR(SJJSR);
		autoTaskss.setXmCode(xmCode);
		autoTaskss.setXmSSS(xmSSS);
		autoTaskss.setCreateName(createName);
		autoTaskss.setAttribute1(attribute1);
		autoTaskss.setAttribute2(attribute2);
		autoTaskss.setAttribute3(attribute3);
		autoTaskss.setAttribute4(attribute4);
		autoTaskss.setAutoTasks(autoTasks);
		autoTaskss.setExecuteUserId(executeUserId);
		System.out.println("inputTask.getMaskingTaskIds==:" + autoTasks.get(0).getAttribute1());
		System.out.println("inputTask.getMaskingTaskIds==:" + autoTasks.get(1).getAttribute1());
		//String msg = startAutoTask(null,null, false);
		Resultmsg resultmsg = new Resultmsg();
		ResultData resultData = new ResultData();
		resultData.setMsg("返回信息");
		//resultmsg.setCode(code);
		//resultmsg.setMsg(resultMsg);
		JsonBean JsonBean = new JsonBean();
		JsonBean.setResultData(resultData);
		JsonBean.setResultmsg(resultmsg);
		getResponse().setContentType("text/html;charset=UTF-8");
		outString(JSONSerializer.serialize(JsonBean));
	}
	
	/**
	 * http://ip:8080/hdm/autoTask/autoTask?username=11111&
	 * masking_key=47C9E595-15B9-BE72-BE7D-8D77E522A754&
	 * timestamp=132099090989&format=json&
	 * sign=423010771B2D6ABFB05478B6FB2952EC&data= {}
	 * dsdcode   订单号
	 * 自动文件下发
	 */
	@RequestMapping("/autoDownLoadTask")
	public void downLoadExecute(@RequestBody String entity,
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
		logger.info("自动文件下发！dsdcode=:"+dsdcode);
		logger.info("自动文件下发！executeUserId=:"+executeUserId);
		String realPath = request.getSession().getServletContext().getRealPath("");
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
		autoTaskss.setDsdCode(dsdcode);
		autoTaskss.setSJJSR(SJJSR);
		autoTaskss.setXmCode(xmCode);
		autoTaskss.setXmSSS(xmSSS);
		autoTaskss.setCreateName(createName);
		autoTaskss.setAttribute1(attribute1);
		autoTaskss.setAttribute2(attribute2);
		autoTaskss.setAttribute3(attribute3);
		autoTaskss.setAttribute4(attribute4);
		autoTaskss.setAutoTasks(autoTasks);
		autoTaskss.setExecuteUserId(executeUserId);
		System.out.println("inputTask.getMaskingTaskIds==:" + autoTasks.get(0).getAttribute1());
		//System.out.println("inputTask.getMaskingTaskIds==:" + autoTasks.get(1).getAttribute1());
		
		//String id,List<TableTask> tables, boolean flag,AutoDsdTask autoTasks
		String msg = startAutoTask(null,null, false,autoTaskss,realPath);
		Resultmsg resultmsg = new Resultmsg();
		ResultData resultData = new ResultData();
		resultData.setMsg(msg);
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



	@SuppressWarnings("unused")
	private String startAutoTask(String id,List<TableTask> tables, boolean flag,AutoDsdTask autoTasks,String realPath) {
		
	//	String jsonStr = JSONSerializer.getJsonByReq(request);// 解码
	//	InputTask inputTask = JSONSerializer.JSON2Object(jsonStr);// 转换bean
	//	System.out.println("inputTask.getMaskingTaskIds==:" + inputTask.getMaskingTaskId());
		TaskManager taskManager = new TaskManager();
		Users user = (Users) session.getAttribute("user");
		String userId = autoTasks.getExecuteUserId();
		logger.info("user===:"+user);
		logger.info("userId===:"+userId);
		if(null ==user){
			//user = userskService.selectByPrimaryKey(userId);
			user = userskService.selectByUserLogin(userId);
		}

		//startAutoTask
		//startAutoTask
		TaskMsg msg = taskManager.startAutoTask(null, user,null,null, realPath, flag,autoTasks);
		if (msg.isSuccess()) {
			// this.easyui_outJsonByMsg(msg.getMsg());
			return "";
		} else {
			// this.easyui_outJsonByErrorMsg(msg.getMsg());
			return msg.getMsg();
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
	
	
	// 重新执行和执行的公用方法
	private void startAutoSubTask(String id, boolean flag,Users user) {
		Task task = taskService.selectByPrimaryKey(id);
		String realPath = request.getSession().getServletContext().getRealPath("");
		SourceTargetDef sourceDef = null;// 源信息
		SourceTargetDef targetDef = null;// 目标信息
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
			
		}
	}
	
	/**
	 * 通过任务信息获取返回的任务进度信息
	 * @param tasks
	 * @return
	 */
	private List<OutputAutoTask> getOutputAutoTasksByTasks(List<Task> tasks,String dsdCode ,String executeUserId){
		List<OutputAutoTask> outputAutoTasks = new ArrayList<OutputAutoTask>();
		DictUtil.setList();
		Map statusMap = DictUtil.dicMap.get("taskStatus");
		//任务状态	0：初始化，1：预处理中，2：预处理完成，3：执行中，4：成功，5：失败，6：暂停，7：停止，9：完成有失败，10：预处理失败
		//private String taskstatus;
		if(null!=tasks && tasks.size()>=1){
			for(Task task:tasks){
				OutputAutoTask outputAutoTask = new OutputAutoTask();
				AutoSubTaskDsd autoSubTaskDsd = autoSubTaskDsdMapper.selectListByTaskDsdIdExeidTaskId(dsdCode,executeUserId,task.getId());
				outputAutoTask.setEndTime(TypeChange.dateToString2(task.getEndDate()));
				outputAutoTask.setStartTime(TypeChange.dateToString2(task.getStartDate()));
				outputAutoTask.setTaskProing(task.getAttribute1()+"%");
				//outputAutoTask.setTaskstatus(statusMap.get(task.getStatus()+"")+"");
				outputAutoTask.setTaskstatus(task.getStatus()+"");
				//outputAutoTask.setDsdcode(dsdCode);
				//outputAutoTask.setExecuteUserId(executeUserId);
				outputAutoTask.setSysCode(null!=autoSubTaskDsd?autoSubTaskDsd.getSyscode():null);
				outputAutoTask.setExcelPath(null!=autoSubTaskDsd?autoSubTaskDsd.getExcelPath():null);
				outputAutoTask.setDescription(null!=autoSubTaskDsd?autoSubTaskDsd.getDescription():null);
				outputAutoTask.setAttribute2(null!=autoSubTaskDsd?autoSubTaskDsd.getAttribute2():null);
				outputAutoTasks.add(outputAutoTask);
			}
			return outputAutoTasks;
		}else{
			logger.error("0001tasks_is_null");
		}
		return null;
	}



	@RequestMapping("/autoTaskErrorMailMesage")
	public void autoTaskErrorMailMesage(@RequestBody String entity){
		List<Map> retMaps = autoMaskingTaskService.getErrorTaskMailMaps();
		//getResponse().setContentType("text/html;charset=UTF-8");
		//outString(JSONSerializer.serialize(retMaps));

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

	@RequestMapping("/autoSuccessTaskMesage")
	public void autoSuccessTaskMesage(@RequestBody String entity){
		List<Map> retMaps = autoMaskingTaskService.getTaskMaps();
		//getResponse().setContentType("text/html;charset=UTF-8");
		//outString(JSONSerializer.serialize(retMaps));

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



	/**
	 * 通过任务信息获取返回的任务进度信息
	 * @param tasks
	 * @return
	 */
	private List<OutputAutoTask> getErrorOutputAutoTasksByTasks(List<Task> tasks,String dsdCode ,String executeUserId){
		List<OutputAutoTask> outputAutoTasks = new ArrayList<OutputAutoTask>();
		DictUtil.setList();
		Map statusMap = DictUtil.dicMap.get("taskStatus");
		//任务状态	0：初始化，1：预处理中，2：预处理完成，3：执行中，4：成功，5：失败，6：暂停，7：停止，9：完成有失败，10：预处理失败
		//private String taskstatus;

		List<AutoSubTaskDsd> autoSubTaskDsds = autoSubTaskDsdMapper.selectErrorListByTaskDsdIdExeidTaskId(dsdCode,executeUserId);

		if(null!=autoSubTaskDsds && autoSubTaskDsds.size()>=1){
			for(AutoSubTaskDsd autoSubTaskDsd:autoSubTaskDsds){
				OutputAutoTask outputAutoTask = new OutputAutoTask();

				outputAutoTask.setEndTime(" ");
				outputAutoTask.setStartTime(" ");
				outputAutoTask.setTaskProing("0%");
				outputAutoTask.setTaskstatus("5");
				outputAutoTask.setSysCode(null!=autoSubTaskDsd?autoSubTaskDsd.getSyscode():null);
				outputAutoTask.setExcelPath(null!=autoSubTaskDsd?autoSubTaskDsd.getExcelPath():null);
				outputAutoTask.setDescription(null!=autoSubTaskDsd?autoSubTaskDsd.getAttribute3():null);
				outputAutoTask.setAttribute2(null!=autoSubTaskDsd?autoSubTaskDsd.getAttribute2():null);
				outputAutoTasks.add(outputAutoTask);
			}
			return outputAutoTasks;

		}else{
			logger.error("0001tasks_is_null");
		}
		return null;
	}



	@RequestMapping("/autoTaskRetMessageTest")
	public void autoTaskRetMessageTest(@RequestBody String entity,
								   @RequestParam(required = true, defaultValue = "") String taskName,//1.任务名
									   @RequestParam(required = true, defaultValue = "") String tableName,//2.文件名
								   @RequestParam(required = true, defaultValue = "") String runTime,//3.文件轮询时间（分钟）
									   @RequestParam(required = true, defaultValue = "") String outTime,//4.文件超时时间(天)
									   @RequestParam(required = true, defaultValue = "") String retmessage//5.返回时间

	) {
		String date = null;
			try {
				SimpleDateFormat sdf1 = new SimpleDateFormat("yyyyMMdd");
				date = sdf1.format(new Date());
				logger.info("date==:" + date + "文件自动脱敏！taskName=:" + taskName + "|runTime=:" + runTime + "|retmessage=:" + retmessage + "|tableName=:" + tableName);
				int sleepTime = Integer.valueOf(runTime);sleepTime=sleepTime*60*1000;
				//-----------------------------------------------------------------------------------------start---
				Task task = taskService.selectByTaskName(taskName);
				String oldTable_id = tableTaskService.getTableIdByTaskIdAndTableName(task.getId(), tableName);
				TableTask tableTask = tableTaskService.selectByPrimaryKey(oldTable_id);
				SourceTargetDef sourceDef = sourceTargetDefService.selectByPrimaryKey(task.getSourceId());
				String fileSuffix = sourceDef.getFileSuffix();
				//每天复制一个表任务
				String newTableId = UUIDUtil.getUUID();
				String newTableName = "";
				if (null != fileSuffix && !fileSuffix.trim().equals("")) {
					newTableName = tableName.replace(sourceDef.getFileSuffix(), date + fileSuffix);
				} else {
					newTableName = tableName + date;
				}

				oldTable_id = tableTaskService.getTableIdByTaskIdAndTableName(task.getId(), newTableName);
				if(null!=oldTable_id && !oldTable_id.trim().equals("")){
					getResponse().setContentType("text/html;charset=UTF-8");
					logger.error("date==:" + date + "文件自动脱敏！taskName=:" + taskName + "|tableName=:" + tableName+"|newTableName="+newTableName+"任务已存在！");
					//outString("var="+retmessage);
					outString("ret=-1error"+newTableName+"任务已存在！");
					return ;
				}
				FileUtils FileUtils = new FileUtils();
				while (!FileUtils.isFile(newTableName)) {
					try {
						Thread.sleep(sleepTime);
					} catch (InterruptedException e) {
						e.printStackTrace();
					}
					logger.info(newTableName + "不存在！");
				}
				tableTask.setTableId(newTableId);
				tableTask.setTableName(newTableName);
				tableTask.setStatus(2);
				tableTaskMapper.insert(tableTask);
				tableTask = tableTaskService.selectByPrimaryKey(newTableId);
				SourceTargetDef targetDef = sourceTargetDefService.selectByPrimaryKey(task.getTargetId());
				String filePath = tableTask.getTableName();
				String filesPath = sourceDef.getFilePath();//文件目录
				filesPath = StringUtils.getNewFilePath(filesPath);
				filePath = tableTask.getTableName();//文件全路径
				String fileName = FileUtils.getFileName(filesPath, filePath, fileSuffix);//文件名去掉后缀

				String cols = "";
				Users users = userskService.selectByPrimaryKey("8c8beccda9f643788ec7242a72f82d50");

				//String realPath = request.getSession().getServletContext().getRealPath("");
				String realPath = ParamUtil.getParamValue("realPath");
				// /home/tuomin/hdmsweb/webapps/hdm

				String rulesPath = ParamUtil.getParamValue("LOG_FILE_PATH");
				;// 算法目录
				String interfaceUrl = realPath + "/WEB-INF/classes/beans/";//算法接口路径
				//String interfaceUrl=null;
				ThreadPool pool = null;
				//TableTimingFileToFileJob TableTimingFileToFileJob = new TableTimingFileToFileJob(i,
				//		filePath,fileName,cols, this.sourceDef,this.targetDef,this.users,this.task,
				//		rulesPath,interfaceUrl,table_id,this.pool,tableTask );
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

				//TableTimingFileToFileJob.run();
				//------------------------------------------------------------------------------------------end----
				tableTask = tableTaskService.selectByPrimaryKey(newTableId);

				//if(null!=retmessage && "OK".equals(retmessage)){
				if (tableTask.getStatus() == 4) {//4是成功
					getResponse().setContentType("text/html;charset=UTF-8");
					logger.info("retmessage=:" + retmessage);
					//outString("var="+retmessage);
					outString("ret=0success成功！");
				} else {
					getResponse().setContentType("text/html;charset=UTF-8");
					logger.error("retmessage=:" + tableTask.getRetmessage()+"|TableStatus=:"+tableTask.getStatus());
					//outString("var="+retmessage);
					outString("ret=-1error"+tableTask.getRetmessage()+"|TableStatus=:"+tableTask.getStatus());
				}
			}catch(Exception e){
				e.printStackTrace();
				logger.error("date==:" + date + "文件自动脱敏！taskName=:" + taskName + "|runTime=:" + runTime  + "|tableName=:" + tableName+"|retmessage=:" + e.getMessage());
				getResponse().setContentType("text/html;charset=UTF-8");
				//outString("var="+retmessage);
				outString("ret=-1error！retmessage=:" + e.getMessage());
			}

	}


	public static void main(String[] arg){

		String retMsg="1.系统名称校验失败;导入失败;元数据";
		ResultData resultData = new ResultData();
		if(retMsg.indexOf("系统名称校验失败")>=0){
			resultData.setStat("9997");
		}else if(retMsg.indexOf("导入失败")>=0){
			resultData.setStat("9996");
		}else if(retMsg.indexOf("敏感信息")>=0){
			resultData.setStat("9995");
		}else if(retMsg.indexOf("重复")>=0){
			resultData.setStat("9994");
		}else if(retMsg.indexOf("Excel数据为空")>=0){
			resultData.setStat("9993");
		}else if(retMsg.indexOf("生产库")>=0){
			resultData.setStat("9992");
		}else if(retMsg.indexOf("请联系系统管理员添加")>=0){
			resultData.setStat("9991");
		}else if(retMsg.indexOf("元数据")>=0){
			resultData.setStat("9998");
		}else{
			resultData.setStat("9999");
		}


		System.out.println(resultData.getStat());
		String end = ".txt";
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
		System.out.println("跳出循环！");
	}



	@RequestMapping("/autoTaskRetMessageTest1")
	public void autoTaskRetMessageTest1(@RequestBody String entity,
									   @RequestParam(required = true, defaultValue = "") String SYSCODE,//1.系统英文名
									   @RequestParam(required = true, defaultValue = "") String versionId,//2.版本 ID
									   @RequestParam(required = true, defaultValue = "") int sendCount//3.本次发送行数


	) {
		String deEntity="";
		try {
			deEntity = URLDecoder.decode(entity,"UTF-8");
		} catch (UnsupportedEncodingException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}

	//	deEntity = deEntity.replace("=","").replace("[", "").replace("]","");
		logger.info("deEntity=:"+deEntity);
		try{
			com.alibaba.fastjson.JSONObject json =  new com.alibaba.fastjson.JSONObject();
			List<Map> list = json.parseArray(deEntity, Map.class);
			String tablename = (String) list.get(0).get("tablename");
			logger.info("--第一个--tablename="+tablename+"----->SYSCODE="+SYSCODE+"&versionId="+versionId+"&sendCount="+sendCount);
		}catch(Exception e){
			e.printStackTrace();
		}

		//同步
		String success = "{  \"result\": \"Success\",  \"message\": \"连接成功\",\"data\":{  \"versionId\": \" "+versionId+" \",  \"savedCount\": 46 } }";
		String error = "{  \"result\": \"Error\", \"message\": \"概略错误原因\",\"data\":{  \"versionId\": \"\"+versionId+\"\" } }";
//{  “result”: “Success”,  "message": "连接成功",“data”:{  "versionId": "版本号",  "savedCount ": 10 } }
		//{  “result”: “Error”, “message”: “概略错误原因”,“data”:{  "versionId": "版本号" } }

		outString(success);
		//outString(error);
	}

	@RequestMapping("/autoTaskRetMessageTest2")
	public void autoTaskRetMessageTest2(@RequestBody String entity,
										@RequestParam(required = true, defaultValue = "") String taskName,//1.任务名
										@RequestParam(required = true, defaultValue = "") String tableName,//2.文件名
										@RequestParam(required = true, defaultValue = "") String runTime,//3.文件轮询时间（分钟）
										@RequestParam(required = true, defaultValue = "") String outTime,//4.文件超时时间(天)
										@RequestParam(required = true, defaultValue = "") String retmessage//5.返回时间

	) {
		//握手
//String success = "{  \"result\": \"Success\",  \"message\": \"连接成功\",  \"timestamp\": \"1606066780\",\"data\":{  \"versionId\": \"版本号\",  \"total\": 100 } }";
//String error = "{\"result\": \"Error\", \"message\": \"概略错误原因\" ,\"timestamp\": \"1606066780\",\"data\":{  \"versionId\": \"版本号\",    \"total\": 100 } }";
/*		{  “result”: “Success”,  "message": "连接成功",  "timestamp": "1606066780",“data”:{  "versionId": "版本号",  "total": 100 } }
{  “result”: “Error”,   “message”: “概略错误原因” ,"timestamp": "1606066780",“data”:{  "versionId": "版本号",    "total": 100 } }
*/

		//System.out.println("success=:"+success);
	//	outString(success);
		//outString(error);

	}

	@RequestMapping("/autoTaskRetMessageTest3")
	public void autoTaskRetMessageTest3(@RequestBody String entity,
										@RequestParam(required = true, defaultValue = "") String taskName,//1.任务名
										@RequestParam(required = true, defaultValue = "") String tableName,//2.文件名
										@RequestParam(required = true, defaultValue = "") String runTime,//3.文件轮询时间（分钟）
										@RequestParam(required = true, defaultValue = "") String outTime,//4.文件超时时间(天)
										@RequestParam(required = true, defaultValue = "") String retmessage//5.返回时间

	) {
		//握手
	//	String success = "[{\"colname\":\"ACC7ABCO\",\"securitytype\":\"null\",\"colseq\":1}," +
	//			"{\"colname\":\"T_SVR_GMT\",\"securitytype\":\"组织机构名称\",\"colseq\":2}]";
	//	String error = "{\"result\": \"Error\", \"message\": \"概略错误原因\" ,\"timestamp\": \"1606066780\",\"data\":{  \"versionId\": \"版本号\",    \"total\": 100 } }";
/*		{  “result”: “Success”,  "message": "连接成功",  "timestamp": "1606066780",“data”:{  "versionId": "版本号",  "total": 100 } }
{  “result”: “Error”,   “message”: “概略错误原因” ,"timestamp": "1606066780",“data”:{  "versionId": "版本号",    "total": 100 } }

*/

		//System.out.println("success=:"+success);
	//	outString(success);
		//outString(error);

	}

	/**
	 * 分行校验元数据到总行校验
	 * @param dsdCode
	 * @param excelPath
	 */
	@RequestMapping("/dsdCheck/metaCheckInHeadOrg")
	public void metaCheckInHeadOrg(@RequestParam(required = true, defaultValue = "") String dsdCode,
								   @RequestParam(required = true, defaultValue = "") String excelPath,
								   @RequestParam(required = true, defaultValue = "") String metaDataCheck
	) {
		metaDataCheck="N";
		ResultData resultData = new ResultData();
		String fileName = FileUtils.getFileNameByPath(excelPath);
		try {
			MultipartFile uploadFile = new MockMultipartFile(fileName, fileName,"", new FileInputStream(excelPath));
			String msg = scanService.metaDataCheck(dsdCode, excelPath, uploadFile,metaDataCheck);
			resultData.setMsg(msg);
			if(org.apache.commons.lang3.StringUtils.isBlank(msg)) {
				resultData.setStat("0000");
			}
			response.setContentType("text/html;charset=UTF-8");
			outString(JSONSerializer.serialize(resultData));
		} catch(Exception e) {
			logger.error("Meta data check in head Org", e);
		}
	}

	/**
	 * 分行校验角色到总行校验
	 * @param dsdCode
	 * @param excelPath
	 * @param systemId
	 * @return
	 */
	@RequestMapping("/dsdCheck/checkRoleInHeadOrg")
	public void checkRoleInHeadOrg(@RequestParam(required = true, defaultValue = "") String dsdCode,
								   @RequestParam(required = true, defaultValue = "") String excelPath,
								   @RequestParam(required = true, defaultValue = "") String systemId) {
		ResultData resultData = new ResultData();
		String msg = scanService.checkRole(dsdCode, excelPath, systemId);
		resultData.setMsg(msg);
		response.setContentType("text/html;charset=UTF-8");
		outString(JSONSerializer.serialize(resultData));
	}

	/**
	 * 分行校验元数据系统名称到总行校验
	 */
	@RequestMapping("/dsdCheck/checkMetaSysNameInHeadOrg")
	public void checkMetaSysNameInHeadOrg(@RequestParam(required = true, defaultValue = "") String dsdCode,
										  @RequestParam(required = true, defaultValue = "") String name,
										  @RequestParam(required = true, defaultValue = "") String sysCode) {
		ResultData resultData = new ResultData();
		String msg = scanService.metaSysNameCheck(dsdCode, name, sysCode);
		resultData.setMsg(msg);
		response.setContentType("text/html;charset=UTF-8");
		outString(JSONSerializer.serialize(resultData));
	}

	@RequestMapping("/checkDsd")
	public void checkDsd(HttpServletResponse response, @RequestBody String entity,
						 @RequestParam(required = true, defaultValue = "") String dsdcode,//1导数单号   不能为空
						 @RequestParam(required = true, defaultValue = "") String xmCode,//2项目code
						 @RequestParam(required = true, defaultValue = "") String xmSSS,//4.所属室    不能为空
						 @RequestParam(required = true, defaultValue = "") String SJJSR,//5.技术经理    不能为空
						 @RequestParam(required = true, defaultValue = "") String WYRY,//6.业务人员
						 @RequestParam(required = true, defaultValue = "") String createName,//7.创建人      不能为空
						 @RequestParam(required = true, defaultValue = "") String executeUserId,//8.执行人（提交人）   不能为空
						 @RequestParam(required = true, defaultValue = "") String excelPath,//16备用字段1
						 @RequestParam(required = true, defaultValue = "") String attribute2,//16备用字段2
						 @RequestParam(required = true, defaultValue = "") String attribute3,//16备用字段3
						 @RequestParam(required = true, defaultValue = "") String attribute4,//16备用字段4
						 @RequestParam(required = true, defaultValue = "") String isDSDColRadio,//16备用字段4
						 HttpServletRequest request
	) {
		logger.info("附件校验！dsdcode=:"+dsdcode);
		logger.info("附件校验！executeUserId=:"+executeUserId);
		logger.info("附件校验！excelPath=:"+excelPath);
		ResultData resultData = new ResultData();
		String IMP_CHECKTAG = ParamUtil.getParamValue("IMP_CHECKTAG");
		if(null!=IMP_CHECKTAG && "CLOSE".equals(IMP_CHECKTAG)){
			resultData.setMsg("执行成功！");
			resultData.setStat("0000");
		response.setContentType("text/html;charset=UTF-8");
		outString(JSONSerializer.serialize(resultData));
		return;
		}


		String realPath = request.getSession().getServletContext().getRealPath("");
		/** * 1.excel路径  2.源名称   3.字符集   4.分隔符   5.文件路径   6.后缀   7.线程数  */
		Users user = (Users) session.getAttribute("user");
		/*String userId = executeUserId;
		logger.info("user===:"+user);logger.info("userId===:"+userId);
		if(null ==user){
			user = userskService.selectByUserLogin(userId);
			//	user = userskService.selectByPrimaryKey(userId);
		}*/
		String deEntity="";
		try {
			deEntity = URLDecoder.decode(entity,"UTF-8");
		} catch (UnsupportedEncodingException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
		//创建自动脱敏任务信息
		String retMsg ="";
		try{
			try {
				String waitTime = ParamUtil.getParamValue("WAITTIME");
				waitTime = (null!=waitTime)?waitTime:"1";
				Integer waitTimeL = Integer.valueOf(waitTime);
				Thread.sleep(waitTimeL*1000);
			} catch (InterruptedException e) {
				e.printStackTrace();
			}
			MultipartFile uploadfile = null;
			logger.info("execlPath=:"+excelPath);
			String execlFileName = FileUtils.getFileNameByPath(excelPath);
			uploadfile = new MockMultipartFile(execlFileName,execlFileName,"",new FileInputStream(excelPath));
			retMsg =	scanService.importCheckExceldsd( dsdcode,excelPath,user,uploadfile,isDSDColRadio);

		}catch(Exception e){
			// 异常删除所有信息。
			e.printStackTrace();
			// this.easyui_outJsonByErrorMsg("导数单编号==："+dsdcode+"异常信息："+e.getMessage());

			resultData.setMsg("导数单校验异常信息："+e.getMessage());
			resultData.setStat("9999");
			response.setContentType("text/html;charset=UTF-8");
			logger.error("校验导数单返回=："+JSONSerializer.serialize(resultData));
			outString(JSONSerializer.serialize(resultData));
			return;
		}
		//执行自动脱敏任务信息
		//Resultmsg resultmsg = new Resultmsg();
		//ResultData resultData = new ResultData();
		logger.info("retMsg=:"+retMsg);
		if(null!=retMsg && retMsg.length()>=1){
			String[] split = retMsg.split("&");
			if(split[0].trim().equals("1")){
				logger.info(" end import permission file");
			}else {
				logger.error(" import permission file error="+split[0]);
				if(null == split[0] || "".equals(split[0].trim())){
					resultData.setStat("9999");
					resultData.setMsg("校验失败!");
					response.setContentType("text/html;charset=UTF-8");
					outString(JSONSerializer.serialize(resultData));
					return;
				}

			}
			if(split[0].trim().equals("0")){
				resultData.setMsg("校验失败");
			}else if(split[0].trim().equals("1")){
				resultData.setStat("0000");
				resultData.setMsg("校验成功!");
				response.setContentType("text/html;charset=UTF-8");
				outString(JSONSerializer.serialize(resultData));
				return;
			}else if(split[0].trim().equals("-1")){
				resultData.setMsg(split[1]+": 模板不存在!");
			}else if(split[0].trim().equals("-2")){
				resultData.setMsg(split[1]+": 数据库连接异常!");
			}else if(split[0].trim().equals("-3")){
				resultData.setMsg(split[1]+": 文件路径异常!");
			}else if(split[0].trim().equals("-4")){
				resultData.setMsg(split[1]+": 文件源下无数据!");
			}else if(split[0].trim().equals("-5")){
				resultData.setMsg(split[1]+",源有不同项!");
			}else if(split[0].trim().equals("-6")){
				resultData.setMsg(split[1]+": 源不存在!");
			}else if(split[0].trim().equals("-7")){
				resultData.setMsg(split[1]+": 列不存在!");
			}else if(split[0].trim().equals("-8")){
				resultData.setMsg("源下库名: "+split[1]+"不存在!");
			}else if(split[0].trim().equals("-9")){
				resultData.setMsg(split[1]+": 敏感信息"+split[2]+"不存在!");
			}else if(split[0].trim().equals("-10")){
				resultData.setMsg(split[1]+": 表不存在!");
			}else if(split[0].trim().equals("-11")){
				resultData.setMsg(split[1]+": Excel文件中有未填写的单元格!");
			}else if(split[0].trim().equals("-12")){
				resultData.setMsg(split[1]+": 未找到敏感信息和模板关联的算法!");
			}else if(split[0].trim().equals("-13")){
				resultData.setMsg(" 文件格式不正确!");
			}else if(split[0].trim().equals("-14")){
				resultData.setMsg(split[1]+",模板有不同项!");
			}else if(split[0].trim().equals("-15")){
				resultData.setMsg(split[1]+"");
			}else{

				//校验信息
				//String[] errorMessafe = num.split(";");
				//this.easyui_outJsonList(errorMessafe);
				resultData.setMsg(retMsg);
			}

			/**
			 * 1.系统名称校验失败
			 * 2.导入失败
			 * 3.敏感信息
			 * 4.重复
			 * 5.Excel数据为空
			 * 6.生产库
			 * 7.元数据
			 */
			if(retMsg.indexOf("系统名称校验失败")>=0){
				resultData.setStat("9997");
			}else if(retMsg.indexOf("导入失败")>=0){
				resultData.setStat("9996");
			}else if(retMsg.indexOf("敏感信息")>=0){
				resultData.setStat("9995");
			}else if(retMsg.indexOf("重复")>=0){
				resultData.setStat("9994");
			}else if(retMsg.indexOf("Excel数据为空")>=0){
				resultData.setStat("9993");
			}else if(retMsg.indexOf("生产库")>=0){
				resultData.setStat("9992");
			}else if(retMsg.indexOf("请联系系统管理员添加")>=0){
				resultData.setStat("9991");
			}else if(retMsg.indexOf("元数据")>=0){
				resultData.setStat("9998");
			}else{
				resultData.setStat("9999");
			}



		}else{
			resultData.setMsg("执行成功！");
			resultData.setStat("0000");
		}
logger.info("校验结果resultData=:"+resultData.toString());
		response.setContentType("text/html;charset=UTF-8");
		outString(JSONSerializer.serialize(resultData));
	}


	@RequestMapping("/autoSuccessTaskMesageFH")
	public void autoSuccessTaskMesageFH(@RequestBody String entity){
		logger.info("entity=:"+entity);
		String deEntity="";
		try {
			deEntity = URLDecoder.decode(entity,"UTF-8");
		} catch (UnsupportedEncodingException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
		logger.info("deEntity=:"+deEntity);
		String dsdCodes = null;
		if(null!=deEntity && !"".equals(deEntity.trim())){
			dsdCodes = deEntity.replace("[","").replace("]","").replace("\"","");
		}

		logger.info("dsdCodes=:"+dsdCodes);
		List dsdCodeList = new ArrayList();



		List<Map> retMaps = null;
	    retMaps = autoMaskingTaskService.getTaskMapsByDsdCodes(dsdCodes);
		//getResponse().setContentType("text/html;charset=UTF-8");
		//outString(JSONSerializer.serialize(retMaps));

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


	//String updateSQL = "update hd_auto_task_dsd set attribute2='U' where dsd_code='"+dsd_code+"' and executeUserId='"+executeUserId+"'";


	@RequestMapping("/autoUpdateSuccessTaskState")
	public void autoUpdateSuccessTaskState( @RequestParam(required = true, defaultValue = "") String dsdcode,//1导数单号   不能为空
											@RequestParam(required = true, defaultValue = "") String executeUserId//2.执行人   不能为空
											 ){
		int count = autoMaskingTaskService.updateAutoTaskState(dsdcode,executeUserId);
		Resultmsg resultmsg = new Resultmsg();
		ResultData resultData = new ResultData();
		resultmsg.setCode("0000");
		resultmsg.setMsg("成功！");
		JsonBean JsonBean = new JsonBean();
		JsonBean.setResultData(resultData);
		JsonBean.setResultmsg(resultmsg);
		getResponse().setContentType("text/html;charset=UTF-8");
		outString(JSONSerializer.serialize(JsonBean));

	}



	@RequestMapping("/MemoryHog")
	public void MemoryHog( @RequestParam(required = true, defaultValue = "") String memoryCount){


		int j = Integer.parseInt(memoryCount);
		List<byte[]> list = new ArrayList<>();
		int i=0;
		while(true){
			i++;
			byte[] b = new byte[1048576*100];//每次分配100MB内存
			list.add(b);
			try {
				Thread.sleep(1*1000);
			} catch (InterruptedException e) {
				e.printStackTrace();
			}
			System.out.println("--------i------"+i);
			if(i==j){
				break;
			}
		}

		System.out.println("--------内存完成------");
		list = null;
		Resultmsg resultmsg = new Resultmsg();
		ResultData resultData = new ResultData();
		resultmsg.setCode("0000");
		resultmsg.setMsg("成功！");
		JsonBean JsonBean = new JsonBean();
		JsonBean.setResultData(resultData);
		JsonBean.setResultmsg(resultmsg);
		getResponse().setContentType("text/html;charset=UTF-8");
		outString(JSONSerializer.serialize(JsonBean));

	}


}
