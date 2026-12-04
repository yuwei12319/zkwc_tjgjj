package com.zhhr.controller_cli;

import java.io.BufferedInputStream;
import java.io.BufferedReader;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.InvocationTargetException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.apache.commons.beanutils.BeanUtils;
import org.apache.commons.lang3.StringUtils;
import org.apache.log4j.Logger;
import org.springframework.context.ApplicationContext;
import org.springframework.context.support.ClassPathXmlApplicationContext;

import com.core.pretreatment.PreTaskManager;
import com.core.pretreatment.bean.PreMsg;
import com.core.utils.ConnectionBroker;
import com.zhhr.dao.ScanTaskMapper;
import com.zhhr.dao.ScanTemplateMapper;
import com.zhhr.dao.SourceTargetDefMapper;
import com.zhhr.entity.ScanTask;
import com.zhhr.entity.ScanTemplate;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.Task;
import com.zhhr.entity.Users;
import com.zhhr.service.TaskService;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.SpringUtil;
import com.zhhr.util.UUIDUtil;
import com.zhhr.vo.TimedTaskBean;

/**
 * 使用Shell方式创建任务并预处理预处理
 * 
 * @author wm 2017-12-15
 */
public class ShellCreateAndPreTaskController{

	private static Logger logger = Logger.getLogger(ShellCreateAndPreTaskController.class);
	
	private TaskService taskService;
	
	/**
	 * map 转换为bean
	 * 
	 * @param map
	 * @param beanClass
	 * @return
	 * @throws InstantiationException
	 * @throws IllegalAccessException
	 * @throws InvocationTargetException
	 */
	private  Object mapToObject(Map<String, String> map, Class<?> beanClass)
			throws InstantiationException, IllegalAccessException,InvocationTargetException {
		if (map == null){
			return null;
		}else{
			Object obj = beanClass.newInstance();
			BeanUtils.populate(obj, map);
			return obj;
		}
	}
	
    /**
     * 下划线格式字符串转换为驼峰格式字符串
     * 
     * @param param
     * @return
     */
    private String underlineToCamel(String param) {
		if (param == null || "".equals(param.trim())) {
			return "";
		}
		param = param.toLowerCase();
		StringBuilder sb = new StringBuilder(param);
		Matcher mc = Pattern.compile("_").matcher(param);
		int i = 0;
		while (mc.find()) {
			int position = mc.end() - (i++);
			sb.replace(position - 1, position + 1, sb.substring(position,position + 1).toUpperCase());
		}
		return sb.toString();
	}
    
    /**
	 * 读取taskInfo.properties 文件
	 * 
	 * @param arg
	 * @return
     * @throws IOException 
	 */
	private Map<String, String> readResults(String[] arg) throws IOException  {
		Map<String, String> retMap = new HashMap<String, String>();
		if (arg != null && arg.length >= 1) {
			Properties localProperties = null;
			int j = 0;
			localProperties = new Properties();
			InputStream is = null;
			BufferedReader bf = null;
			for (String fileUrl : arg) {
				++j;
				try {
					if (j == 1) {
						is = new BufferedInputStream(new FileInputStream(fileUrl));
						// 解决读取properties文件中产生中文乱码的问题
						bf = new BufferedReader(new InputStreamReader(is,"UTF-8"));
						localProperties.load(bf);
					} else {
						retMap.put(underlineToCamel(fileUrl), localProperties.getProperty(fileUrl)==null?null:localProperties.getProperty(fileUrl).trim());
					}
				} catch (IOException e) {
					throw new IOException("读取配置文件异常:" + e.getMessage());
				} finally {
					is.close();
					bf.close();
				}
			}

		}
		return retMap;
	}
	/***
	 *  判断传送参数是或否
	 *  
	 * @param param
	 * @return
	 */
	private boolean isNotYesOrNo(String param){
		
		return "是".equals(param)||"否".equals(param)?false:true;
	}
	/***
	 * 检查任务模板是否合法
	 * 
	 * @param resultMap
	 * @param user
	 * @return
	 */
	private boolean checkModule(Map<String, String> resultMap, Users user) {
		//TASK_TYPE 任务类型：DB_TO_DB；DB_TO_FILE；FILE_TO_DB；FILE_TO_FILE；LOCALDB；
		String taskType = resultMap.get("taskType");
		if (StringUtils.isBlank(taskType)) {
			logger.error(String.format("任务类型值[%s]错误,值必须为DB_TO_DB；DB_TO_FILE；FILE_TO_DB；FILE_TO_FILE；LOCALDB；。 taskInfo.properties TASK_TYPE的值错误!",taskType));
			return false;
		}else{
			resultMap.put("taskType", taskType);	
		}
		// 模板判断
		SourceTargetDefMapper sourceTargetDefMapper = (SourceTargetDefMapper) SpringUtil.getBean("sourceTargetDefMapper");
		SourceTargetDef sourceDef = sourceTargetDefMapper.selectSourceTargetByName(user.getUserId(), "SOURCE", resultMap.get("sourceName"), null);
		if (sourceDef==null) {
			logger.error(String.format("数据源名称[%s]不存在! taskInfo.properties SOURCE_NAME 不存在!",resultMap.get("sourceName")));
			return false;
		} else {
			resultMap.put("sourceId", sourceDef.getSourceTargetId());
		}
		
		SourceTargetDef	targetDef = null;
		
		if(!"LOCALDB".equals(taskType)){
			targetDef = sourceTargetDefMapper.selectSourceTargetByName(user.getUserId(), "TARGET", resultMap.get("targetName"), null);
			if (targetDef==null ) {
				logger.error(String.format("目标数据源名称[%s]不存在! taskInfo.properties TARGET_NAME 不存在!",resultMap.get("targetName")));
				return false;
			} else {
				resultMap.put("targetId",  targetDef.getSourceTargetId());
			}	
		}
		
		
		ScanTaskMapper scanTaskMapper = (ScanTaskMapper) SpringUtil.getBean("scanTaskMapper");
		String  scanTaskName = resultMap.get("scanTaskName");
		ScanTask scanTask =scanTaskMapper.selectByScanTaskName(scanTaskName);
		if (scanTask==null) {
			logger.error(String.format("脱敏配置名称[%s]不存在! taskInfo.properties SCAN_TASK_NAME不存在!",scanTaskName));
			return false;
		}else{
			resultMap.put("scanTaskId", scanTask.getScanTaskId());
		}

		ScanTemplateMapper scanTemplateMapper = (ScanTemplateMapper) SpringUtil.getBean("scanTemplateMapper");
		String templateName = resultMap.get("templateName");
		List<ScanTemplate> scanTemplateList = scanTemplateMapper.queryByTemplateName(templateName);
		
		if (scanTemplateList==null||scanTemplateList.size() == 0) {
			logger.error(String.format("算法模板名称[%s]不存在! taskInfo.properties TEMPLATE_NAME 不存在!",templateName));
			return false;
		} else {
			resultMap.put("templateId", scanTemplateList.get(0).getTemplateId());
		}
		//源与目标的关系，格式、源与目标scame未做验证
		String sourceTargetRelation = resultMap.get("sourceTargetRelation");
		if (StringUtils.isBlank(sourceTargetRelation) && !"LOCALDB".equals(taskType)) {
			logger.error(String.format("源与目标关系值[%s]错误! taskInfo.properties SOURCE_TARGET_RELATION的值错误!",sourceTargetRelation));
			return false;
		}
		if("DB_TO_DB".equals(taskType)||"FILE_TO_DB".equals(taskType)){
			// 是否重建目标表 重建目标表:N不重建;Y重建
			String rebuildTarget = resultMap.get("rebuildTarget");
			if (StringUtils.isBlank(rebuildTarget)||isNotYesOrNo(rebuildTarget)) {
				logger.error(String.format("是否重建目标表值[%s]错误,值必须为是或者否。 taskInfo.properties REBUILD_TARGET的值错误!",rebuildTarget));
				return false;
			}else{
				resultMap.put("rebuildTarget", "是".equals(rebuildTarget)?"Y":"N");	
			}	
			
			// 表数据量是否取自系统表 Y是通过系统表;N通过count(1)取
			String isSysCount = resultMap.get("isSysCount");
			if (StringUtils.isBlank(isSysCount)||isNotYesOrNo(isSysCount)) {
				logger.error(String.format("表数据量是否取自系统表[%s]错误,值必须为是或者否。 taskInfo.properties IS_SYS_COUNT的值错误!",isSysCount));
				return false;
			}else{
				resultMap.put("isSysCount", "是".equals(isSysCount)?"Y":"N");	
			}
			// 是否抓全部表 Y是 N否
			String allTab = resultMap.get("allTab");
			if (StringUtils.isBlank(allTab)||isNotYesOrNo(allTab)) {
				logger.error(String.format("是否清除目标表数据值[%s]错误,值必须为是或者否。 taskInfo.properties ALL_TAB的值错误!",allTab));
				return false;
			}else{
				resultMap.put("allTab", "是".equals(allTab)?"Y":"N");	
			}
			
			// 只执行脱敏 1只执行脱敏；2脱敏加迁移
			String executeType = resultMap.get("executeType");
			if (StringUtils.isBlank(executeType)||isNotYesOrNo(executeType)) {
				logger.error(String.format("只执行脱敏[%s]错误,值必须为是或者否。 taskInfo.properties EXECUTE_TYPE的值错误",executeType));
				return false;
			}else{
				resultMap.put("executeType", "是".equals(executeType)?"1":"2");	
			}
				}
	
		// 是否跳过脏数据 Y N
		String skipDirtyData = resultMap.get("skipDirtyData");
		if (StringUtils.isBlank(skipDirtyData)||isNotYesOrNo(skipDirtyData)) {
			logger.error(String.format("是否清除目标表数据值[%s]错误,值必须为是或者否。 taskInfo.properties SKIP_DIRTY_DATA的值错误!",skipDirtyData));
			return false;
		}else{
			resultMap.put("skipDirtyData", "是".equals(skipDirtyData)?"Y":"N");	
		}
	
		
	/*	// 是否清除目标表数据 清除目标表数据：1清除；2不清除
		truncatetgtdata = resultMap.get("truncatetgtdata");
		if (StringUtils.isBlank(truncatetgtdata)) {
			logger.error(String.format("是否清除目标表数据值[%s]错误,值必须为是或者否。 taskInfo.properties TRUNCATETGTDATA的值错误!",truncatetgtdata));
			return false;
		}else{
			resultMap.put("rebuildTarget", "是".equals(rebuildTarget)?"1":"2");	
		}*/
		
		// 线程数量
		String threadCount = resultMap.get("threadCount");
		if (!StringUtils.isNumeric(threadCount)) {
			logger.error(String.format("线程数量[%s]必须为整数! taskInfo.properties THREAD_COUNT的值错误!",threadCount));
			return false;
		}
		return true;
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
		if (taskvo.getTgtTmpTableSpace() != null&& !",".equals(taskvo.getTgtTmpTableSpace())) {
			task.setTgtTmpTableSpace(taskvo.getTgtTmpTableSpace());
		}
		task.setRulesPath(taskvo.getRulesPath());
		task.setInterfaceUrl(taskvo.getInterfaceUrl());
		task.setTimeDiffent(taskvo.getTimeDiffent());
		task.setDataBase(taskvo.getDataBase());
		task.setAllTab(taskvo.getAllTab());
		return task;
	}
	
	/***
	 *  添加任务
	 *  
	 * @param sourceTableOwner
	 * @param targetTableOwner
	 * @param context
	 * @param taskvo
	 * @param user
	 * @throws Exception
	 */
	public void addTask(String sourceTableOwner, String targetTableOwner,
			ApplicationContext context, TimedTaskBean taskvo, Users user){

		String id = UUIDUtil.getUUID();
		taskvo.setId(id);
		taskvo.setTimed_id(UUIDUtil.getUUID());
		ConnectionBroker cbt = new ConnectionBroker();
		taskvo.setTaskNo(Long.toString(cbt.getSequence("HD_TASK", 1L)));
	//	taskvo.setTaskType("DB_TO_DB");
		//清除目标表数据：1清除；2不清除
		taskvo.setTruncatetgtdata(2);
		//taskvo.setIsSysCount("N");
		//是否跳过脏数据
		//taskvo.setSkipDirtyData("Y");
		// 1手工执行；2自动执行
		taskvo.setExecuteWay(2);
		// 1只执行脱敏；2脱敏加迁移
		//taskvo.setExecuteType(2);
		//taskvo.setAllTab("Y");
		taskvo.setCreationDate(new Date());
		taskvo.setCreatedBy(user.getUserId());
		SimpleDateFormat df = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
		String time = df.format(new Date());
		taskvo.setStart_time(time);
		taskvo.setEnd_time(time);
		taskvo.setAttribute2("N");
		taskvo.setAttribute6("N");
		taskvo.setAttribute7("N");
		taskService = (TaskService) context.getBean("taskService");
		Task task1 = taskService.checkTaskName(id, taskvo.getTaskName(), user.getUserId());
		if (task1 != null) {
			logger.error(String.format("任务名称[%s]重复!",taskvo.getTaskName()));
			return;
		}

		Task task = vo2object(taskvo);

		int flag = taskService.addTask(id, sourceTableOwner, targetTableOwner,task, user.getUserId());
		if (1 == flag) {
			logger.info(String.format("任务[%s]增加成功!",taskvo.getTaskName()));
			//预处理
			PreMsg ps = PreTaskManager.startPretreatment(task, user);
			logger.info(ps.getMsg());
		}
	}
	
	private String getFilePath (String userId,String business_type,String NAME,String DATA_BASE){
		SourceTargetDefMapper sourceTargetDefMapper = (SourceTargetDefMapper) SpringUtil.getBean("sourceTargetDefMapper");
		SourceTargetDef stDef = sourceTargetDefMapper.selectSourceTargetByName(userId, business_type, NAME, null);
		
		return stDef==null?null:stDef.getFilePath();
	}
	/***
	 * Shell创建任务并预处理预处理入口方法
	 * 
	 * @param arg
	 * @throws InstantiationException
	 * @throws IllegalAccessException
	 * @throws InvocationTargetException
	 */
	public static void main(String[] arg) throws InstantiationException, IllegalAccessException, InvocationTargetException  {

		if (null == arg || arg.length <= 0) {
			logger.error("创建脱敏任务缺少任务名称!");
			return;
		}
		String path="./properties/maskingInfo.properties";
		   // path="D:/myeclipsWrok2015/hdm2017/src/properties/maskingInfo.properties";
		ShellCreateAndPreTaskController task = new ShellCreateAndPreTaskController();
		Map<String, String> resultMap = new HashMap<String, String>();
		String[] properyies = {
				// "D:/myeclipsWrok2015/hdm2017/src/properties/taskInfo.properties",
				path, 
				"TASK_TYPE",
				"TASK_NAME",
				"SOURCE_NAME",
				"TARGET_NAME",
				"SCAN_TASK_NAME",
				"TEMPLATE_NAME",
				"SOURCE_TARGET_RELATION",
				"REBUILD_TARGET",
				"TRUNCATETGTDATA",
				"SKIP_DIRTY_DATA",
				"IS_SYS_COUNT",
				"EXECUTE_TYPE",
				"ALL_TAB",
				"EXECUTE_WAY",
				"THREAD_COUNT",
				"DESCRIPTION" };
		try {
			resultMap =task.readResults(properyies);
		} catch (IOException e) {
			logger.error("读取配置文件异常!");
			e.printStackTrace();
			return;
		}

		
	
		
		ApplicationContext context = new ClassPathXmlApplicationContext(new String[] { "spring-mybatis.xml" });
		ShellUsersController usersController = new ShellUsersController();
		Users user = usersController.login();
		if (null == user) {
			System.out.println("登陆失败请重新登陆!");
			return;
		}

		for (Map.Entry<String, String> entry : resultMap.entrySet()) {
			logger.info( entry.getKey() + "="+ entry.getValue());
		}
		// 检查配置文件
		boolean isCheck = task.checkModule(resultMap,user);
		if (!isCheck) {
			return;
		}
		TimedTaskBean taskBean = (TimedTaskBean) task.mapToObject(resultMap,TimedTaskBean.class);
		//任务名设置到对象中
		taskBean.setTaskName(arg[0]);
		
		//解析源与目标 未校验源和目标schema的合法性
		String sourceTableOwner = null;
		String targetTableOwner = null;
		String souTarRelations = resultMap.get("sourceTargetRelation");
		StringBuilder sources = new StringBuilder();
		StringBuilder targets = new StringBuilder();
		String taskType=taskBean.getTaskType();
		if("DB_TO_FILE".equals(taskType)){
			String target=null;
			if(souTarRelations.contains("+")){
				String targetName=souTarRelations.split(",")[0].split("[+]")[1];
				target=task.getFilePath(user.getUserId(), "TARGET", targetName, null);
			}
			if(target==null){
				logger.error(String.format("源+目标 关系 [%s]配置有误!",souTarRelations));
				return ;
			}
			for (String souTarRelation : souTarRelations.split(",")) {
				String[] source_target = souTarRelation.split("[+]");
				sources.append(source_target[0].trim()).append(",");
				targets.append(target).append(",");
			}
		}else if("FILE_TO_FILE".equals(taskType)){
			String source=null;
			String target=null;
			if(souTarRelations.contains("+")){
				String sourceName=souTarRelations.split(",")[0].split("[+]")[0];
				String targetName=souTarRelations.split(",")[0].split("[+]")[1];
				source=task.getFilePath(user.getUserId(), "SOURCE", sourceName, null);
				target=task.getFilePath(user.getUserId(), "TARGET", targetName, null);
			}
			if(target==null){
				logger.error(String.format("源+目标 关系 [%s]配置有误!",souTarRelations));
				return ;
			}
			sources.append(source).append(",");
			targets.append(target).append(",");
		}else if("FILE_TO_DB".equals(taskType)){
			String source=null;
			if(souTarRelations.contains("+")){
				String sourceName=souTarRelations.split(",")[0].split("[+]")[0];
				source=task.getFilePath(user.getUserId(), "SOURCE", sourceName, null);
			}
			if(source==null){
				logger.error(String.format("源+目标 关系 [%s]配置有误!",souTarRelations));
				return ;
			}
			for (String souTarRelation : souTarRelations.split(",")) {
				String[] source_target = souTarRelation.split("[+]");
				sources.append(source).append(",");
				targets.append(source_target[1].trim()).append(",");
			}
		}else{
			
			
			if(!"LOCALDB".equals(taskType)){
				//库到库
				for (String souTarRelation : souTarRelations.split(",")) {
					String[] source_target = souTarRelation.split("[+]");
					sources.append(source_target[0].trim()).append(",");
					targets.append(source_target[1].trim()).append(",");
				}
				
			}else if("LOCALDB".equals(taskType)){

				
			}
			
		}
		
		if(!"LOCALDB".equals(taskType)){
			sourceTableOwner = sources.substring(0, sources.length() - 1);
			targetTableOwner = targets.substring(0, targets.length() - 1);
			task.addTask(sourceTableOwner, targetTableOwner, context, taskBean,user);
		}else if("LOCALDB".equals(taskType)){
			sourceTableOwner = souTarRelations;
			task.addTask(sourceTableOwner, targetTableOwner, context, taskBean,user);
		}
		

	}

}
