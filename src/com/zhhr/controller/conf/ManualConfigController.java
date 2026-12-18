package com.zhhr.controller.conf;


import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;


import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Resource;


import com.alibaba.fastjson.JSON;
import com.zhhr.entity.*;
import com.zhhr.util.DictUtil;
import com.zhhr.util.HttpUtils;
import net.sf.json.JSONObject;

import org.apache.commons.io.FileUtils;
import org.apache.log4j.Logger;
import org.json.JSONException;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.ModelAndView;

import com.core.utils.ConnectionBroker;
import com.core.utils.Helper;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.zhhr.controller.BaseController;

import com.zhhr.service.ScanService;
import com.zhhr.service.TaskService;

import com.zhhr.vo.ScanTaskBean;
/**
 * 手工配置的增删改查controller
 * @author zhangxiaoshan
 *
 */

@Controller
@RequestMapping("/cong/manual")
public class ManualConfigController extends BaseController {

	private static Logger logger=Logger.getLogger(ManualConfigController.class);
	private static final long serialVersionUID = -5238230517568612572L;
	
	@Resource
	private ScanService scanService;
	
	@Resource
	private TaskService taskService;

	@Resource
	private com.zhhr.service.ApplySourceUserService applySourceUserService;


	/**
	 * 查询所有的任务信息
	 * @param page
	 * @param rows
	 */
	@RequestMapping("taskList")
	public void taskList(
			  @RequestParam(required=true,defaultValue="1") Integer page,
			  @RequestParam(required=true,defaultValue="10") Integer rows
	){
		 PageHelper.startPage(page, rows);
		 String userId = ((Users)(session.getAttribute("user"))).getUserId();
		  List<ScanTaskBean> list=scanService.queryAllTaskInfo(userId);
		  PageInfo<ScanTaskBean> pi = new PageInfo<ScanTaskBean>(list);
		  this.easyui_outPageJsonByMsg(pi.getList(), pi.getTotal(),"","yyyy-MM-dd HH:mm:ss");
	}
	/**
	 * 根据任务id删除一条任务，同时删除任务结果表的任务详情
	 * @param scanTaskId
	 */
	@RequestMapping("deleteByPrimaryKey")
	public void deleteByPrimaryKey(String scanTaskId){
		try{
			scanService.deleteByPrimaryKey(scanTaskId);
			this.easyui_outJsonByMsg("success");
			//taskList(1,10);
		}catch(Exception e){
			e.printStackTrace();
		}
	}
	/**
	 * 返回页面
	 * @return
	 */
	@RequestMapping("goToAddManual")
	public ModelAndView goToAddManual(){
		String userId = ((Users)(session.getAttribute("user"))).getUserId();
		List<Map<String, String>> modellist = scanService.getTemplate();
		ModelAndView model = new ModelAndView();
		model.addObject("modellist", modellist);
		model.setViewName("/jsp/conf/add_manual_scan");
		  
		return model;
		
	}
	
	
	/**
	 * 获得登陆用户下的源
	 * 
	 * 
	 * @param databaseSourceId
	 * @return
	 */
	@RequestMapping("querydataBaseUserName")
	public void querydataBaseUserName(String databaseSourceId){
		
		String userId = ((Users)(session.getAttribute("user"))).getUserId();
		List<Map<String, String>> modellist = scanService.getModel(userId);
		this.easyui_outJsonList(modellist);
		
		
	}
	@RequestMapping("getScanedUsers")
	public void getScanedUsers(String dataSourceId,String dataSourcetype ){
		Helper helper=new Helper();
		List<String> owners = new ArrayList<String>();
		try {
			
			owners = helper.getOwners(dataSourceId);
		
		
	} catch (Exception e) {
		e.printStackTrace();
	}
	this.easyui_outJsonList(owners);
	}
	@RequestMapping("getTemplateNameAndId")
	public void getTemplateNameAndId(){
		List<Map<String, String>> list = scanService.getTemplate();
		
		this.easyui_outJsonList(list);
	}
	
	/**
	 * 跳转页面 传递请求参数
	 * @param scanTaskId
	 * @return
	 */
	@RequestMapping("goToqueryTaskDetails")
	public ModelAndView goToqueryTaskDetails(String scanTaskId){
		ModelAndView modelAndView = new ModelAndView();
		modelAndView.addObject("scanTaskId", scanTaskId);
		modelAndView.setViewName("/jsp/conf/manual_configuration_view");
		return modelAndView;
		
	}
	
	/**
	 * 根据任务id 查看任务详情
	 * @param scanTaskId
	 */
	@RequestMapping("queryTaskDetails")
	public void queryTaskDetails(
			@RequestParam(required=true,defaultValue="1") Integer page,
			@RequestParam(required=true,defaultValue="10") Integer rows
			,String scanTaskId){
		
		PageHelper.startPage(page, rows);
		List<ScanResults> list = scanService.queryTaskDetails(scanTaskId);
		PageInfo<ScanResults> pi = new PageInfo<ScanResults>(list);
		
		this.easyui_outPageJsonByMsg(pi.getList(), pi.getTotal(), "", "yyyy-MM-dd HH:mm:ss");
	}
	/**
	 * 接收前端传递过来的多个ScanResults对象
	 * 对应add_manual_scan 页面的保存按钮
	 * 
	 * 
	 * @param scanTask
	 * @return
	 */
	@RequestMapping("saveTaskAndGoToConfig")
	public void saveTaskAndGoToConfig(ScanTask scanTask	){
		String scanResultsdata =request.getParameter("scanResultsdata");
		String userId = ((Users)session.getAttribute("user")).getUserId().toString();
		//校验：所选数据源必须有审核通过的脱敏申请（ADMIN/超级用户组免校验）
		if (!isAdmin()) {
			boolean passed = applySourceUserService.hasPassedApply(userId, scanTask.getSourceTargetId());
			if (!passed) {
				this.easyui_outJsonByErrorMsg("该数据源尚无审核通过的脱敏申请，不能创建手工配置。");
				return;
			}
		}
		scanTask.setScanWay(0);
		scanTask.setScanType(0);
		scanTask.setConfigWay(2);
		int count = scanService.checkAndSaveTask(scanTask,scanResultsdata, userId);
		if(count==-2){
			this.easyui_outJsonByErrorMsg("模板不可用,敏感匹配项没有匹配算法");
		}else if(count==-3){
			this.easyui_outJsonByErrorMsg("任务创建失败，请检查是否重名！");
		}else{
			this.easyui_outJsonByMsg("添加成功");
		}
	}
	
	/**
	 * 核对任务名称  和源得id表中是否已经存在
	 * @param scanTaskName
	 */
	@RequestMapping("checkScanTaskName")
	public void checkScanTaskName(String scanTaskName,String sourceAndTargetId){
		boolean isExits = scanService.check(scanTaskName,sourceAndTargetId);
		if(isExits){
			
			this.easyui_outJsonByErrorMsg("1");
			//this.easyui_outJsonByMsg("任务名称已经存在");
		}else{
			//不存在
			this.easyui_outJsonByMsg("2");
		}
		
	}
	/**
	 * 修改按钮页面跳转
	 * @param scanTaskId
	 * @return
	 */
	@RequestMapping("goToUupdateTaskInfo")
	public ModelAndView goToUupdateTaskInfo(String scanTaskId){
		//ScanTaskAllInfo scanTaskAllInfo = scanService.queryTaskInfoByScanTaskId(scanTaskId);
		String userId = ((Users)(session.getAttribute("user"))).getUserId();
		List<Map<String, String>> modellist = scanService.getTemplate();
		
		
		ModelAndView modelAndView = new ModelAndView(); 
		modelAndView.addObject("modellist", modellist);
		modelAndView.addObject("scanTaskId",scanTaskId);
		modelAndView.setViewName("/jsp/conf/add_manual_scan");
		return modelAndView;
	}
	/**
	 * 详情按钮页面跳转
	 * @param scanTaskId
	 * @return
	 */
	@RequestMapping("goToDetailTaskInfo")
	public ModelAndView goToDetailTaskInfo(String scanTaskId){
		//ScanTaskAllInfo scanTaskAllInfo = scanService.queryTaskInfoByScanTaskId(scanTaskId);
		String userId = ((Users)(session.getAttribute("user"))).getUserId();
		List<Map<String, String>> modellist = scanService.getTemplate();


		ModelAndView modelAndView = new ModelAndView();
		modelAndView.addObject("modellist", modellist);
		modelAndView.addObject("scanTaskId",scanTaskId);
		modelAndView.setViewName("/jsp/confSum/edit_manual_scan");
		return modelAndView;
	}
	/**
	 *修改页面跳转加载页面完成发ajax请求
	 *接收请求，封装并返回数据
	 * @param scanTaskId
	 */
	@RequestMapping("queryScanTaskAllInfo")
	public void queryScanTaskAllInfo(String scanTaskId){
		JSONObject json = scanService.queryScanTaskAllInfo(scanTaskId);
		//json.toString();
		this.outJson(json);
	}
	
	
	
	/**
	 * 根据dataSourceId，dataSourceUserName,userName查询所有用户下的表名称
	 * @since1.0 2016/12/29
	 * @author zhangxiaoshan
	 * @param dataSourceId
	 * @param dataSourceName
	 * @param userName
	 */
	@RequestMapping("queryAllTablesNames")
	public  void queryAllTablesNames(String dataSourceId,String dataSourceName,String userName){
		Helper help = new Helper();
		
		List<String> list =null;
		try {
			list = help.getTabsByOwner(dataSourceId,userName);
		} catch (Exception e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		} 
		
		this.easyui_outJsonList(list);
	}
	/**
	 * 通过源Id,用户,表名获取列名
	 * @param sourceTargetId
	 * @param owner
	 * @param tableName
	 */
	@RequestMapping("queryAllColumns")
	public void queryAllColumns(String dataSourceId,String userName,String tablesNames,String dataSourcetype){
	
		Helper help = new Helper();
		
		List<String> list =null;
		try {
			if("DB".equals(dataSourcetype)){
				list = help.getColsByOwnerTabName(dataSourceId,userName,tablesNames);
			}else if("FILE".equals(dataSourcetype)){
				
				//String path= userName+tablesNames;
				String path= tablesNames;
				list = help.getColsByFile(path,scanService.getSourceTargetDefById(dataSourceId));
			}else if("SFTP".equals(dataSourcetype)){
				
				//String path= userName+tablesNames;
				String path= tablesNames;
				list = help.getSftpColsByFile(path,scanService.getSourceTargetDefById(dataSourceId));
			}
			
		} catch (Exception e) {
			e.printStackTrace();
		} 
		
		this.easyui_outJsonList(list);
		
	}
	
//	@RequestMapping("queryAllColumnsCheck")
//	public void queryAllColumnsCheck(String dataSourceId,String userName,String tableName,String dataSourcetype){
//	
//		Helper help = new Helper();
//		List<Map<String, String>> mapList = new ArrayList<Map<String,String>>();
//		List<String> list =null;
//		try {
//			if("DB".equals(dataSourcetype)){
//				list = help.getColsByOwnerTabName(dataSourceId,userName,tableName);
//			}else if("FILE".equals(dataSourcetype)){
//				
//				//String path= userName+tablesNames;
//				String path= tableName;
//				list = help.getColsByFile(path,scanService.getSourceTargetDefById(dataSourceId));
//			}
//			
//			for(int i = 0;i < list.size();i++){
//				Map<String, String> map = new HashMap<String,String>();
//				map.put("code", String.valueOf(i));
//				map.put("value", list.get(i));
//				mapList.add(map);
//			}
//		} catch (Exception e) {
//			e.printStackTrace();
//		} 
//		
//		this.easyui_outJsonList(mapList);
//		
//	}
	/**
	 * 根据模板id对应出算法名称和id 用于页面回显
	 * 根据模板id对应出敏感匹配项名称和id 用于页面回显
	 * 
	 * @param scanTaskTemplateId
	 */
	@RequestMapping("securityRulesNamesAndId")
	public void securityRulesNamesAndId(String scanTaskTemplateId){
		//List<Map<String,String>> list =scanService.querySecurityIdAndNameByTemplateId(scanTaskTemplateId);
		List<Map<String,String>> list2 =scanService.queryElementIdAndName(scanTaskTemplateId);
		
		this.easyui_outJsonList(list2);
	}
	
	
	@RequestMapping("updateTaskAndGoToConfig")
	public void updateTaskAndGoToConfig(ScanTask scanTask,String scanTaskId,String scanResultsdata){
		String userId = ((Users)session.getAttribute("user")).getUserId().toString();
		int isSuccess =  scanService.updateScanTaskAndResults(scanTask, scanTaskId, scanResultsdata,userId);
		if(isSuccess==0){
			this.easyui_outJsonByMsg("修改成功");
		}
		if(isSuccess==1){
			this.easyui_outJsonByErrorMsg("修改失败");
		}
		if(isSuccess==2){
			this.easyui_outJsonByErrorMsg("该配置被任务使用！");
		}		
	}
	/**
	 * 扫描任务批量删除
	 * @param scanTaskIds
	 */
	@RequestMapping("batchDeleteScanTask")
	public void batchDeleteScanTask (String scanTaskIds){
		String message = "";
		StringBuffer scanTasks = new StringBuffer();
		
		StringBuffer scanTaskIds2 = new StringBuffer();
		
		boolean flag2= false;
		boolean flag=false;
		if(null!=scanTaskIds && !scanTaskIds.trim().equals("")){
			
			String[] scanTaskIdss= scanTaskIds.split(",");
			for(String scanTaskIds1:scanTaskIdss){
				List<Task> tasks = taskService.getTaskByScanTaskId(scanTaskIds1);
				if(null!=tasks &&tasks.size()>=1){
					ScanTask scanTask = scanService.getScanTaskById(scanTaskIds1);
					String scanTaskName = scanTask.getScanTaskName();
					scanTasks.append(scanTaskName).append(",");
					flag2= true;
				}else{
					scanTaskIds2.append(scanTaskIds1).append(",");
				}
			}
		}
		if(null!=scanTaskIds2 && scanTaskIds2.length()>=1){
			flag = scanService.deleteScanTaskAndScanResults(scanTaskIds2.toString());	
		}
		 
		if(flag){
			
			if(flag2){
				message = scanTasks+"被脱敏任务引用无法删除！";
				this.easyui_outJsonByErrorMsg(message);
				return;
			}else{
				message ="success";	
				this.easyui_outJsonByMsg(message);
				return;
			}
			
			
			
		}else{
			if(flag2){
				message = scanTasks+"被脱敏任务引用无法删除！";
			}else{
				message="failed";	
			}
			this.easyui_outJsonByErrorMsg(message);
			return;
			
		}
		
	}
	@RequestMapping("getFileName")
	public void getFileName(String dataSourceId,String dataSourcetype){
		Helper help = new Helper();
		
		List<String> list =null;
		try {
			list = help.getFiles(scanService.getSourceTargetDefById(dataSourceId));
		} catch (Exception e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		} 
		
		this.easyui_outJsonList(list);
	}
	@RequestMapping("indistinctQuery")
	public void indistinctQuery( @RequestParam(required=true,defaultValue="1") Integer page,
			  @RequestParam(required=true,defaultValue="10") Integer rows,String queryKey){
	  PageHelper.startPage(page, rows);
	  String userId = ((Users)session.getAttribute("user")).getUserId().toString();
	  List<ScanTaskBean> list=scanService.indistinctQuery(userId, queryKey);
	  PageInfo<ScanTaskBean> pi = new PageInfo<ScanTaskBean>(list);
	  this.easyui_outPageJsonByMsg(pi.getList(), pi.getTotal(),"","yyyy-MM-dd HH:mm:ss");
	}
	//------------------------------------------------2017-01-12 重构--------------------------------------------
	/**
	 * zxs 2017-01-12
	 * 查询手工配置的扫描任务的相关数据 用于初始化 manual_scan_configuration.jsp 的datagrid
	 * @return json数组扁平数据结构
	 */
	@RequestMapping("queryManualScanConfigInfo")
	public void queryManualScanConfigInfo(@RequestParam(required=true,defaultValue="1") Integer page,
			  @RequestParam(required=true,defaultValue="10") Integer rows,ScanTaskBean scanTaskBean){
	  PageHelper.startPage(page, rows);
	  String userId = ((Users)session.getAttribute("user")).getUserId().toString();
	  
	  scanTaskBean.setScanTaskName(scanTaskBean.getScanTaskName()==null?null:scanTaskBean.getScanTaskName().replace("_","\\_"));
	  
	  List<ScanTaskBean> list=scanService.queryManualScanConfigInfo(userId,scanTaskBean);
	  PageInfo<ScanTaskBean> pi = new PageInfo<ScanTaskBean>(list);
	  this.easyui_outPageJsonByMsg(pi.getList(), pi.getTotal(),"","yyyy-MM-dd HH:mm:ss");
	
	}
	/**
	 * 查询该用户下的源，和所有的模板（敏感匹配<--> 算法）
	 * 初始化 manual_scan_configuration.jsp 的源和模板的下拉选
	 */
	@RequestMapping("loadDataBaseAndTemplate")
	public void loadDataBaseAndTemplate(){
		String userId = ((Users)session.getAttribute("user")).getUserId().toString();
		JSONObject json = scanService.loadDataBaseAndTemplate(userId);
		this.easyui_outJson(json);
	}
	/**
	 * 核对任务名称 和源id在一行记录中是否同时相同
	 * @param taskName
	 */
	@RequestMapping("checkTaskName")
	public void checkTaskName(String taskName,String sourceAndTargetId){
		boolean isExits = scanService.check(taskName,sourceAndTargetId);
		JSONObject json = new JSONObject();
		if(isExits){
			json.put("isExist", "YES");
		}else{
			json.put("isExist", "NO");
		}
		this.easyui_outJson(json);
	}
	//------------------------------------------------2017-01-12 重构结束----------------------------------------
	
	/***************************************李果文添加方法********************************************/
	
	@RequestMapping("/importExcel")
	public void importExcel(@RequestParam(defaultValue = "") MultipartFile uploadfile){
		logger.info(" start import permission file="+uploadfile.getName());
		//获取当前登陆用户
		Users user = (Users) this.session.getAttribute("user");
		String num = scanService.importExcel(user,uploadfile);
		String[] split = num.split("&");
		if(split[0].trim().equals("1")){
			logger.info(" end import permission file");
		}else {
			logger.error(" import permission file error="+split[0]);
		}
		if(split[0].trim().equals("0")){
			this.easyui_outJsonByErrorMsg("导入失败");
		}else if(split[0].trim().equals("1")){
			this.easyui_outJsonByMsg("导入成功!");
		}else if(split[0].trim().equals("-1")){
			this.easyui_outJsonByErrorMsg(split[1]+": 模板不存在!");
		}else if(split[0].trim().equals("-2")){
			this.easyui_outJsonByErrorMsg(split[1]+": 数据库连接异常!");
		}else if(split[0].trim().equals("-3")){
			this.easyui_outJsonByErrorMsg(split[1]+": 文件路径异常!");
		}else if(split[0].trim().equals("-4")){
			this.easyui_outJsonByErrorMsg(split[1]+": 文件源下无数据!");
		}else if(split[0].trim().equals("-5")){
			this.easyui_outJsonByErrorMsg(split[1]+",源有不同项!");
		}else if(split[0].trim().equals("-6")){
			this.easyui_outJsonByErrorMsg(split[1]+": 源不存在!");
		}else if(split[0].trim().equals("-7")){
			this.easyui_outJsonByErrorMsg(split[1]+": 列不存在!");
		}else if(split[0].trim().equals("-8")){
			this.easyui_outJsonByErrorMsg("源下用户: "+split[1]+"不存在!");
		}else if(split[0].trim().equals("-9")){
			this.easyui_outJsonByErrorMsg(split[1]+": 敏感信息不存在!");
		}else if(split[0].trim().equals("-10")){
			this.easyui_outJsonByErrorMsg(split[1]+": 表不存在!");
		}else if(split[0].trim().equals("-11")){
			this.easyui_outJsonByErrorMsg(split[1]+": Excel文件中有未填写的单元格!");
		}else if(split[0].trim().equals("-12")){
			this.easyui_outJsonByErrorMsg(split[1]+": 未找到敏感信息和模板关联的算法!");
		}else if(split[0].trim().equals("-13")){
			this.easyui_outJsonByErrorMsg(" 文件格式不正确!");
		}else if(split[0].trim().equals("-14")){
			this.easyui_outJsonByErrorMsg(split[1]+",模板有不同项!");
		}else{
			
			//校验信息
			//String[] errorMessafe = num.split(";");
			//this.easyui_outJsonList(errorMessafe);
			this.easyui_outJsonByErrorMsg(num);
		}
	}
	/**
	 * 获取当前用户下的源
	 * @author lgw
	 * @date 2017-3-6 下午03:15:56
	 * @param dataSourceId
	 * @void
	 */
	@RequestMapping("getScanedUsers2")
	public void getScanedUsers2(String dataSourceId){
		Helper helper=new Helper();
		List<String> owners = new ArrayList<String>();
		Connection conn = null;
		try {
			ConnectionBroker connectionBroker = new ConnectionBroker();
			conn = connectionBroker.makeConnection(dataSourceId, "");
			owners = helper.getOwners(dataSourceId);
	} catch (Exception e) {
		System.out.println("getScanedUsers2(String dataSourceId)>>>>>连接数据库异常! ！！");
		e.printStackTrace();
	} finally{
		try {
			if(conn != null)
			   conn.close();
		} catch (SQLException e) {
			e.printStackTrace();
		}
	}
	this.easyui_outJsonList(owners);
	}
	
	//-----------------------------------------以下方法为脱敏预览所用------------------------------------------
	/**
	 * 判断是数据库还是文件源(2)
	 */
	@RequestMapping("isFileOrDataBase")
	public void isFileOrDataBase(String dataSourceId){
		String isFileOrDatabas = scanService.isFileOrDataBase(dataSourceId);
		JSONObject json = new JSONObject();
		json.put("value", isFileOrDatabas);
		this.easyui_outJson(json);
	}
	
	@RequestMapping("getFileNamePreview")
	public void getFileNamePreview(String dataSourceId){
		Helper help = new Helper();
		List<Map<String,String>> listmap =new ArrayList<Map<String,String>>();
		List<String> list =null;
		try {
			list = help.getFiles(scanService.getSourceTargetDefById(dataSourceId));
			for(int i=0;i<list.size();i++){
				Map<String,String> map= new HashMap<String,String>();
				map.put("code",String.valueOf(i));
				map.put("value", list.get(i));
				listmap.add(map);
			}
		} catch (Exception e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		} 
		
		this.easyui_outJsonList(listmap);
	}
	
	/**
	 * 为脱敏预览获得code 和value 重写
	 * getScanedUsers 方法
	 * @param dataSourceId
	 * @param dataSourcetype
	 */
	@RequestMapping("getScanedUsersPreview")
	public void getScanedUsersPreview(String dataSourceId,String dataSourcetype ){
		Helper helper=new Helper();
		List<Map<String,String>> mapList = new ArrayList<Map<String,String>> ();
		
		try {
		List<String> owners = helper.getOwners(dataSourceId);
		for(int i=0;i<owners.size();i++){
			Map<String,String> map= new HashMap<String,String>();
			map.put("code",String.valueOf(i));
			map.put("value", owners.get(i));
			mapList.add(map);
		}
		} catch (Exception e) {
		e.printStackTrace();
		}
		this.easyui_outJsonList(mapList);
	}
	/**
	 * 根据dataSourceId，dataSourceUserName,userName查询所有用户下的表名称
	 * @since1.0 
	 * @author zhangxiaoshan
	 * @param dataSourceId
	 * @param dataSourceName
	 * @param userName
	 */
	@RequestMapping("queryAllTablesNamesPreview")
	public  void queryAllTablesNamesPreview(String dataSourceId,String userName){

		Helper helper=new Helper();
		List<Map<String,String>> mapList = new ArrayList<Map<String,String>> ();
		
		try {
		List<String> owners = helper.getTabsByOwner(dataSourceId,userName);
		for(int i=0;i<owners.size();i++){
			Map<String,String> map= new HashMap<String,String>();
			map.put("code",String.valueOf(i));
			map.put("value", owners.get(i));
			mapList.add(map);
		}
		} catch (Exception e) {
		e.printStackTrace();
		}
		this.easyui_outJsonList(mapList);
	
	}
	
	/**
	 * 通过源Id,用户,表名获取列名
	 * @param sourceTargetId
	 * @param owner
	 * @param tableName
	 */
	@RequestMapping("queryAllColumnsPreview")
	public void queryAllColumnsPreview(String dataSourceId,String userName,String tablesNames,String dataSourcetype){
	
		Helper help = new Helper();
		List<Map<String,String>> mapList = new ArrayList<Map<String,String>> ();
		List<String> list =null;
		try {
			if("DB".equals(dataSourcetype)){
				list = help.getColsByOwnerTabName(dataSourceId,userName,tablesNames);
			}else if("FILE".equals(dataSourcetype)){
				
				//String path= userName+tablesNames;
				String path= tablesNames;
				list = help.getColsByFile(path,scanService.getSourceTargetDefById(dataSourceId));
			}
			for(int i=0;i<list.size();i++){
				Map<String,String> map= new HashMap<String,String>();
				//map.put("code",String.valueOf(i));
				map.put("targetName", list.get(i));
				mapList.add(map);
			}
			
		} catch (Exception e) {
			e.printStackTrace();
		} 
		
		this.easyui_outJsonList(mapList);
		
	}
	
	/**
	 * 唯约校验 
	 * 获取表下面的字段
	 * @param dataSourceId
	 * @param userName
	 * @param tablesNames
	 * @param dataSourcetype
	 */
	@RequestMapping("queryAllColumnsCheck")
	public void queryAllColumnsCheck(String dataSourceId,String userName,String tableName,String dataSourcetype){
		
		Helper help = new Helper();
		List<Map<String,String>> mapList = new ArrayList<Map<String,String>> ();
		List<String> list =null;
		try {
			if("DB".equals(dataSourcetype)){
				list = help.getColsByOwnerTabName(dataSourceId,userName,tableName);
			}else if("FILE".equals(dataSourcetype)){
				String path= tableName;
				list = help.getColsByFile(path,scanService.getSourceTargetDefById(dataSourceId));
			}
			for(int i=0;i<list.size();i++){
				Map<String,String> map= new HashMap<String,String>();
				map.put("code",String.valueOf(i));
				map.put("value", list.get(i));
				mapList.add(map);
			}
			
		} catch (Exception e) {
			e.printStackTrace();
		} 
		
		this.easyui_outJsonList(mapList);
		
	}
	/**
	 * 获得所有算法id和name
	 */
	@RequestMapping("getAllAlgorithmIdAndName")
	public void getAllAlgorithmIdAndName(){
		List<Map<String,String>> mapList = scanService.getAllAlgorithmIdAndName();
		this.easyui_outJsonList(mapList);
	}
	/**
	 * 下载脱敏授权模板
	 * @since1.0 
	 * @author liujj
	 * @date 2017-6-27
	 */
	 @RequestMapping("download")  
    public ResponseEntity<byte[]> download() throws IOException {  
    	// 文件模板路径
		String string = ManualConfigController.class.getResource("").getFile().toString().replace("file:/", "").replace("%20", " ");
		int i = string.indexOf("WEB-INF");
		string = string.substring(0, i);
        File file=new File(string + "//moban//template3.xlsx");
        HttpHeaders headers = new HttpHeaders();  
        String fileName=new String("脱敏授权模板.xlsx".getBytes("UTF-8"),"iso-8859-1");//为了解决中文名称乱码问题
        headers.setContentDispositionFormData("attachment", fileName); 
        headers.setContentType(MediaType.APPLICATION_OCTET_STREAM); 
        return new ResponseEntity<byte[]>(FileUtils.readFileToByteArray(file),  
                                          headers, HttpStatus.CREATED);  
    }  
    
    /**
	 * 下载导数单模板
	 * @since1.0 
	 * @author liujj
	 * @date 2017-6-27
	 */
	 @RequestMapping("downloaddsd")  
    public ResponseEntity<byte[]> downloaddsd() throws IOException {  
    	// 文件模板路径
		String string = ManualConfigController.class.getResource("").getFile().toString().replace("file:/", "").replace("%20", " ");
		int i = string.indexOf("WEB-INF");
		string = string.substring(0, i);
        File file=new File(string + "//moban//template5.xlsx");
        HttpHeaders headers = new HttpHeaders();  
        String fileName=new String("导数单模板.xlsx".getBytes("UTF-8"),"iso-8859-1");//为了解决中文名称乱码问题
        headers.setContentDispositionFormData("attachment", fileName); 
        headers.setContentType(MediaType.APPLICATION_OCTET_STREAM); 
        return new ResponseEntity<byte[]>(FileUtils.readFileToByteArray(file),  
                                          headers, HttpStatus.CREATED);  
    }  
    
    
	@RequestMapping("/importExceldsd")
	public void importExceldsd(@RequestParam(defaultValue = "") MultipartFile uploadfile){
		logger.info(" start import permission file="+uploadfile.getName());
		//获取当前登陆用户
		Users user = (Users) this.session.getAttribute("user");
		//String num = scanService.importExcel(user,uploadfile);  -7&表名
		String num ="";
		try{
			 num = scanService.importExceldsd(user,uploadfile);	
		}catch(Exception e){
			this.easyui_outJsonByErrorMsg("导入失败，异常无法捕获请查看日志！");
		}
		
		
		String[] split = num.split("&");
		if(split[0].trim().equals("1")){
			logger.info(" end import permission file");
		}else {
			logger.error(" import permission file error="+split[0]);
		}
		if(split[0].trim().equals("0")){
			this.easyui_outJsonByErrorMsg("导入失败");
		}else if(split[0].trim().equals("1")){
			this.easyui_outJsonByMsg("导入成功!");
		}else if(split[0].trim().equals("-1")){
			this.easyui_outJsonByErrorMsg(split[1]+": 模板不存在!");
		}else if(split[0].trim().equals("-2")){
			this.easyui_outJsonByErrorMsg(split[1]+": 数据库连接异常!");
		}else if(split[0].trim().equals("-3")){
			this.easyui_outJsonByErrorMsg(split[1]+": 文件路径异常!");
		}else if(split[0].trim().equals("-4")){
			this.easyui_outJsonByErrorMsg(split[1]+": 文件源下无数据!");
		}else if(split[0].trim().equals("-5")){
			this.easyui_outJsonByErrorMsg(split[1]+",源有不同项!");
		}else if(split[0].trim().equals("-6")){
			this.easyui_outJsonByErrorMsg(split[1]+": 源不存在!");
		}else if(split[0].trim().equals("-7")){
			this.easyui_outJsonByErrorMsg(split[1]+": 列不存在!");
		}else if(split[0].trim().equals("-8")){
			this.easyui_outJsonByErrorMsg("源下库名: "+split[1]+"不存在!");
		}else if(split[0].trim().equals("-9")){
			this.easyui_outJsonByErrorMsg(split[1]+": 敏感信息"+split[2]+"不存在!");
		}else if(split[0].trim().equals("-10")){
			this.easyui_outJsonByErrorMsg(split[1]+": 表不存在!");
		}else if(split[0].trim().equals("-11")){
			this.easyui_outJsonByErrorMsg(split[1]+": Excel文件中有未填写的单元格!");
		}else if(split[0].trim().equals("-12")){
			this.easyui_outJsonByErrorMsg(split[1]+": 未找到敏感信息和模板关联的算法!");
		}else if(split[0].trim().equals("-13")){
			this.easyui_outJsonByErrorMsg(" 文件格式不正确!");
		}else if(split[0].trim().equals("-14")){
			this.easyui_outJsonByErrorMsg(split[1]+",模板有不同项!");
		}else if(split[0].trim().equals("-15")){
			this.easyui_outJsonByErrorMsg(split[1]+"");
		}else{
			
			//校验信息
			//String[] errorMessafe = num.split(";");
			//this.easyui_outJsonList(errorMessafe);
			this.easyui_outJsonByErrorMsg(num);
		}
	}
	
	
	@RequestMapping("/importCheckExceldsd")
	public void importCheckExceldsd(@RequestParam(defaultValue = "") MultipartFile uploadfile,@RequestParam(required = true, defaultValue = "") String isDSDColRadio){
		logger.info(" start import permission file="+uploadfile.getName()+"|isDSDColRadio=:"+isDSDColRadio);
		//获取当前登陆用户
		Users user = (Users) this.session.getAttribute("user");
		//String num = scanService.importExcel(user,uploadfile);  -7&表名
		String num ="";
		try{
			 num = scanService.importCheckExceldsd("","",user,uploadfile,isDSDColRadio);
			 
			 if(null == num || "".equals(num)){
				 this.easyui_outJsonByErrorMsg("导入失败，异常无法捕获请查看日志！");
			 }
		}catch(Exception e){
			this.easyui_outJsonByErrorMsg("导入失败，异常无法捕获请查看日志！");
		}
		
		String[] split = num.split("&");
		if(split[0].trim().equals("1")){
			logger.info(" end import permission file");
		}else {
			logger.error(" import permission file error="+split[0]);
			if(null == split[0] || "".equals(split[0].trim())){
				this.easyui_outJsonByErrorMsg("导入失败");	
				//this.easyui_outJsonByErrorMsg(0);
				return;
			}
			
		}
		if(split[0].trim().equals("0")){
			this.easyui_outJsonByErrorMsg("导入失败");
		}else if(split[0].trim().equals("1")){
			this.easyui_outJsonByMsg("导入成功!");
		}else if(split[0].trim().equals("-1")){
			this.easyui_outJsonByErrorMsg(split[1]+": 模板不存在!");
		}else if(split[0].trim().equals("-2")){
			this.easyui_outJsonByErrorMsg(split[1]+": 数据库连接异常!");
		}else if(split[0].trim().equals("-3")){
			this.easyui_outJsonByErrorMsg(split[1]+": 文件路径异常!");
		}else if(split[0].trim().equals("-4")){
			this.easyui_outJsonByErrorMsg(split[1]+": 文件源下无数据!");
		}else if(split[0].trim().equals("-5")){
			this.easyui_outJsonByErrorMsg(split[1]+",源有不同项!");
		}else if(split[0].trim().equals("-6")){
			this.easyui_outJsonByErrorMsg(split[1]+": 源不存在!");
		}else if(split[0].trim().equals("-7")){
			this.easyui_outJsonByErrorMsg(split[1]+": 列不存在!");
		}else if(split[0].trim().equals("-8")){
			this.easyui_outJsonByErrorMsg("源下库名: "+split[1]+"不存在!");
		}else if(split[0].trim().equals("-9")){
			this.easyui_outJsonByErrorMsg(split[1]+": 敏感信息"+split[2]+"不存在!");
		}else if(split[0].trim().equals("-10")){
			this.easyui_outJsonByErrorMsg(split[1]+": 表不存在!");
		}else if(split[0].trim().equals("-11")){
			this.easyui_outJsonByErrorMsg(split[1]+": Excel文件中有未填写的单元格!");
		}else if(split[0].trim().equals("-12")){
			this.easyui_outJsonByErrorMsg(split[1]+": 未找到敏感信息和模板关联的算法!");
		}else if(split[0].trim().equals("-13")){
			this.easyui_outJsonByErrorMsg(" 文件格式不正确!");
		}else if(split[0].trim().equals("-14")){
			this.easyui_outJsonByErrorMsg(split[1]+",模板有不同项!");
		}else if(split[0].trim().equals("-15")){
			this.easyui_outJsonByErrorMsg(split[1]+"");
		}else{
			
			//校验信息
			//String[] errorMessafe = num.split(";");
			//this.easyui_outJsonList(errorMessafe);
			this.easyui_outJsonByErrorMsg(num);
		}
	}



	@RequestMapping("/importSJHExceldsd")
	public void importSJHExceldsd(@RequestParam(defaultValue = "") MultipartFile uploadfile){
		logger.info(" start import permission file="+uploadfile.getName());
		//获取当前登陆用户
		Users user = (Users) this.session.getAttribute("user");
		//String num = scanService.importExcel(user,uploadfile);  -7&表名
		String num ="";
		try{
			num = scanService.importSJHExceldsd(user,uploadfile);
		}catch(Exception e){
			this.easyui_outJsonByErrorMsg("导入失败，异常无法捕获请查看日志！");
		}


		String[] split = num.split("&");
		if(split[0].trim().equals("1")){
			logger.info(" end import permission file");
		}else {
			logger.error(" import permission file error="+split[0]);
		}
		if(split[0].trim().equals("0")){
			this.easyui_outJsonByErrorMsg("导入失败");
		}else if(split[0].trim().equals("1")){
			this.easyui_outJsonByMsg("导入成功!");
		}else if(split[0].trim().equals("-1")){
			this.easyui_outJsonByErrorMsg(split[1]+": 模板不存在!");
		}else if(split[0].trim().equals("-2")){
			this.easyui_outJsonByErrorMsg(split[1]+": 数据库连接异常!");
		}else if(split[0].trim().equals("-3")){
			this.easyui_outJsonByErrorMsg(split[1]+": 文件路径异常!");
		}else if(split[0].trim().equals("-4")){
			this.easyui_outJsonByErrorMsg(split[1]+": 文件源下无数据!");
		}else if(split[0].trim().equals("-5")){
			this.easyui_outJsonByErrorMsg(split[1]+",源有不同项!");
		}else if(split[0].trim().equals("-6")){
			this.easyui_outJsonByErrorMsg(split[1]+": 源不存在!");
		}else if(split[0].trim().equals("-7")){
			this.easyui_outJsonByErrorMsg(split[1]+": 列不存在!");
		}else if(split[0].trim().equals("-8")){
			this.easyui_outJsonByErrorMsg("源下库名: "+split[1]+"不存在!");
		}else if(split[0].trim().equals("-9")){
			this.easyui_outJsonByErrorMsg(split[1]+": 敏感信息"+split[2]+"不存在!");
		}else if(split[0].trim().equals("-10")){
			this.easyui_outJsonByErrorMsg(split[1]+": 表不存在!");
		}else if(split[0].trim().equals("-11")){
			this.easyui_outJsonByErrorMsg(split[1]+": Excel文件中有未填写的单元格!");
		}else if(split[0].trim().equals("-12")){
			this.easyui_outJsonByErrorMsg(split[1]+": 未找到敏感信息和模板关联的算法!");
		}else if(split[0].trim().equals("-13")){
			this.easyui_outJsonByErrorMsg(" 文件格式不正确!");
		}else if(split[0].trim().equals("-14")){
			this.easyui_outJsonByErrorMsg(split[1]+",模板有不同项!");
		}else if(split[0].trim().equals("-15")){
			this.easyui_outJsonByErrorMsg(split[1]+"");
		}else{

			//校验信息
			//String[] errorMessafe = num.split(";");
			//this.easyui_outJsonList(errorMessafe);
			this.easyui_outJsonByErrorMsg(num);
		}
	}

	/**
	 * 总行接收分行的配置任务信息
	 */
	/*@RequestMapping("getBranchManualScanConfigInfo")
	public void getBranchManualScanConfigInfo(@RequestParam("url")String url, @RequestParam("name")String name) {
		String urlValue = "http://" + url + "/hdm/cong/manual/queryBranchManualScanConfigInfo.do";
		String message =  scanService.getBranchManualScanConfigInfo(urlValue, name);
		this.easyui_outJsonByMsg(message);
	}

	*//**
	 * 分行查询配置任务信息
	 *//*
	@RequestMapping("queryBranchManualScanConfigInfo")
	public void queryBranchManualScanConfigInfo() {
		try {
			List<ScanTaskBranch> scanTaskBeanList = scanService.queryBranchManualScanConfigInfo();
			logger.info("【响应】参数======>：" + JSON.toJSONString(scanTaskBeanList));
			this.outJsonByMsg(scanTaskBeanList,"","yyyy-MM-dd HH:mm:ss");
		} catch (Exception e) {
			e.printStackTrace();
			this.outJsonByErrorMsg(null,e,e.getMessage());
		}
	}

	*//**
	 * 总行查询分行的配置任务信息返回到页面
	 *//*

	@RequestMapping("queryBranchManualScanConfig")
	public void queryBranchManualScanConfig(@RequestParam(required=true,defaultValue="1") Integer page,
											@RequestParam(required=true,defaultValue="10") Integer rows,ScanTaskBranch scanTaskBranch) {
		PageHelper.startPage(page, rows);

		scanTaskBranch.setScanTaskName(scanTaskBranch.getScanTaskName()==null?null:scanTaskBranch.getScanTaskName().replace("_","\\_"));

		List<ScanTaskBean> list=scanService.queryBranchManualScanConfig(scanTaskBranch);
		PageInfo<ScanTaskBean> pi = new PageInfo<ScanTaskBean>(list);
		this.easyui_outPageJsonByMsg(pi.getList(), pi.getTotal(),"","yyyy-MM-dd HH:mm:ss");
	}
	*//**
	 * 查询手工配置的扫描任务的相关数据 用于初始化 manual_scan_configuration_branch.jsp 的datagrid
	 * @return json数组扁平数据结构
	 */
	@RequestMapping("selectManualScanConfig")
	public void selectManualScanConfig(@RequestParam(required=true,defaultValue="1") Integer page,
										  @RequestParam(required=true,defaultValue="10") Integer rows,ScanTaskBean scanTaskBean){
		PageHelper.startPage(page, rows);
		scanTaskBean.setScanTaskName(scanTaskBean.getScanTaskName()==null?null:scanTaskBean.getScanTaskName().replace("_","\\_"));

		List<ScanTaskBean> list=scanService.selectManualScanConfig(scanTaskBean);
		PageInfo<ScanTaskBean> pi = new PageInfo<ScanTaskBean>(list);
		this.easyui_outPageJsonByMsg(pi.getList(), pi.getTotal(),"","yyyy-MM-dd HH:mm:ss");

	}

	/**
	 * 根据传入的code查询sql，执行sql,返回查询结果
	 * @param code
	 */
	@RequestMapping("selectBjTemplate")
	public void selectBjTemplate(@RequestParam String code){
		List<HashMap<String, BigDecimal>> list = scanService.selectBjTemplate(code);
		this.easyui_outJsonList(list);
	}
}
