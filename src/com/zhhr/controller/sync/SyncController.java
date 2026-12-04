package com.zhhr.controller.sync;

import com.core.mask.bean.TaskMsg;
import com.core.scan.ScanTaskManager;
import com.core.utils.Helper;
import com.core.utils.UbLogUtils;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.preview.MaskPreviewThread;
import com.zhhr.controller.BaseController;
import com.zhhr.dao.SourceTargetDefMapper;
import com.zhhr.entity.*;
import com.zhhr.quartz.ScanQuartzManager;
import com.zhhr.quartz.ScanQuartzTask;
import com.zhhr.service.*;
import com.zhhr.service.imp.ScanServiceImpl;
import com.zhhr.service.imp.SyncScanServiceImpl;
import com.zhhr.util.LoginSecurityValiUtil;
import com.zhhr.util.UUIDUtil;
import com.zhhr.vo.*;
import net.sf.json.JSONArray;
import net.sf.json.JSONObject;
import org.apache.log4j.Logger;
import org.quartz.SchedulerException;
import org.springframework.stereotype.Controller;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.PrintWriter;
import java.io.UnsupportedEncodingException;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.*;

//import com.core.scan.DBScan;
//import com.core.scan.DBScanImp;
@Controller 
@RequestMapping("/task/sync")
public class SyncController extends BaseController{
	
	private static Logger logger = Logger.getLogger(SyncController.class);

	/**
	 * 
	 */
	private static final long serialVersionUID = 1L;
	@Resource
	private SyncScanService syncScanService;
	@Resource
	private Temple temple;
	@Resource
	private SourceTargetDefService sourceTargetDefService;
	@Resource
	private TemplateRelationService templateRelationService;
	
	@Resource
	private SyncScanResultsService syncScanResultsService;
	
	//@Resource
	//private DBScan dbScan;
	
	 //加载表单数据
	  @RequestMapping("/getScanConfList")
	  public void getScanConfList(
			  @RequestParam(required=true,defaultValue="1") Integer page,
			  @RequestParam(required=true,defaultValue="10") Integer rows,
			  @ModelAttribute("scanTaskBean")ScanTaskBean scanTaskBean)  {
		  //17-05-25 qsf  后台扫描排序
		  ////////////////////////////////////////////////////
		  String sort=(request.getParameter("sort")==null)?"a.CREATION_DATE":request.getParameter("sort");
          sort=LoginSecurityValiUtil.getXmlScanName(sort);
		  String order=(request.getParameter("order")==null)?"DESC":request.getParameter("order");
		  ///////////////////////////////////////////////////		  
		  //获取当前登录用户
		  Users user = (Users) this.session.getAttribute("user");
		  PageHelper.startPage(page, rows);
		  
		  scanTaskBean.setScanTaskName(scanTaskBean.getScanTaskName()==null?null:scanTaskBean.getScanTaskName().replace("_","\\_")); 
		  
		  List<ScanTaskBean> list=syncScanService.getScanConfList(user.getUserId(),scanTaskBean,sort,order);
		  PageInfo<ScanTaskBean> pi = new PageInfo<ScanTaskBean>(list);
		  this.easyui_outPageJsonByMsg(pi.getList(), pi.getTotal(),"","yyyy-MM-dd HH:mm:ss");
		  
	  }
	  
	  //加载数据源
	  @RequestMapping("/getSourceList")
	  public void getSourceList(HttpServletResponse resp){
		  //获取当前登录用户
		  Users user = (Users) this.session.getAttribute("user");
		  List<Map<String,String>> lists=syncScanService.getSourceList(user.getUserId());
		  this.easyui_outJsonList(lists);
	  }
	  
	  //加载数据源(下拉菜单,添加扫描任务)
	  @RequestMapping("getAddScanSourceList")
	  public void getAddScanSourceList(HttpServletResponse resp){
		  //获取当前登录用户
		  Users user = (Users) this.session.getAttribute("user");
		  List<Map<String,String>> lists=syncScanService.getAddScanSourceList(user.getUserId());
		  this.easyui_outJsonList(lists);
	  }
	  
	  //加载模板(下拉菜单,添加扫描任务)
	  @RequestMapping("getTemplate")
	  public void getTemplate(){
		  List<Map<String,String>> lists=syncScanService.getTemplate();
		  this.easyui_outJsonList(lists);
	  }
	  
	  //加载源下的用户
	  @RequestMapping("getScanedUsers")
	  public void getScanedUsers(String sourceId){
		  try {
			Helper helper=new Helper();
			List<String> owners = helper.getOwners(sourceId);
			this.easyui_outJsonList(owners);
		} catch (Exception e) {
			this.easyui_outJsonByErrorMsg("链接源库失败!"+e.getMessage());
			//e.printStackTrace();
		}
	  }
	  
	  //创建扫描配置
	  @RequestMapping("/addScanConfig")
	  public void addScanConfig(ScanTimedVo scanTimedVo,String columnNameAndElementIdStr,
			  String scanResultsdata,@RequestParam(value = "uploadFile", required = false) MultipartFile file){
		 
		  Users user = (Users) this.session.getAttribute("user");
		  //查看名称和源是否同时存在
		  boolean check = syncScanService.check(scanTimedVo.getScanTaskName(), scanTimedVo.getSourceTargetId());
		  if(check){
			  this.easyui_outJsonByErrorMsg("已存在同名同源的任务,请修改!");
			  return;
		  }
		  ScanSyncTask scanTask = this.vo2object(scanTimedVo);
		  String id=UUIDUtil.getUUID();
		  scanTask.setScanTaskId(id);
		  if("2".equalsIgnoreCase(scanTask.getAttribute1())){//按表扫描
			  scanTask = syncScanService.addScanTables(scanTask,scanResultsdata);
		  }
		  if("3".equalsIgnoreCase(scanTask.getAttribute1())){//文件导入扫描
			  logger.info(" start file import scan");
			  String msg = syncScanService.addScanTablesByFile(scanTask,file);
			  if(null != msg){
				  logger.error(" file import scan file="+file+"  error="+msg);
				  this.easyui_outJsonByErrorMsg(msg);
				  return;
			  }
			  logger.info(" end file import scan");
		  }
		  //校验脱敏用户是否为空
		  boolean tableOwnerCheck=syncScanService.checkTableOwner(scanTask);
		  if(tableOwnerCheck){
			  this.easyui_outJsonByErrorMsg("请选择脱敏对象");
			  return;
		  }
		  /*int _num=syncScanService.getScanConfigByName(scanTask.getScanTaskName());
		  if(_num!=0){
			  this.easyui_outJsonByErrorMsg("");
			  return;
		  }*/
		  
		  int num=syncScanService.addScanConfig(scanTask,user,columnNameAndElementIdStr);

		  if(num==1){//创建成功

			  this.easyui_outJsonByMsg("创建同步任务成功");
		  }else{//创建失败
			  this.easyui_outJsonByErrorMsg("创建同步任务失败");
		  }
	  }
	  
	  //编辑页面回显
	  @RequestMapping("/getScanTaskByScanId")
	  public void getScanTaskByScanId(@RequestParam(required=true)String scanTaskId){
		  ScanSyncTask scanTask=syncScanService.getScanTaskByScanId(scanTaskId);
		  logger.info(scanTaskId+"页面回显!"+scanTask.getScanTaskName());
		  this.easyui_outJson(scanTask);
	  }
	  
	  //修改扫描配置
	  @RequestMapping("/editScanConfig")
	  public void editScanConfig(ScanTimedVo scanTimedVo,String columnNameAndElementIdStr,String scanResultsdata,@RequestParam(value = "uploadFile", required = false) MultipartFile file){
		
		  Users user = (Users) this.session.getAttribute("user");
		  ScanSyncTask scanTask = this.vo2object(scanTimedVo);
		  boolean check = syncScanService.checkSourceAndTarget(scanTask);
		  if(check){
			  this.easyui_outJsonByErrorMsg("已存在同名同源的任务,请修改!");
			  return;
		  }
		  if("2".equalsIgnoreCase(scanTask.getAttribute1())){//按表扫描
			  scanTask = syncScanService.editScanTables(scanTask,scanResultsdata);
		  }
		  if("3".equalsIgnoreCase(scanTask.getAttribute1())){//文件导入扫描
			  logger.info("start file import scan ");
			  String msg = syncScanService.editScanTablesByFile(scanTask,file);
			  if(null != msg){
				  logger.error(" file import scan file="+file+"  error="+msg);
				  this.easyui_outJsonByErrorMsg(msg);
				  return;
			  }
			  logger.info("end file import scan ");
		  }
		  //校验脱敏用户是否为空
		  boolean tableOwnerCheck=syncScanService.checkTableOwner(scanTask);
		  
		  String tableOwners = "";
		  if(tableOwnerCheck && !"3".equalsIgnoreCase(scanTask.getAttribute1())){
			  
			  
			  ScanSyncTask scanTasknew = syncScanService.selectByPrimaryKey(scanTask.getScanTaskId());
			  
			  tableOwners = scanTasknew.getTabowners();
			  
			  if(null != tableOwners && !tableOwners.trim().equals("")){
				  if(scanTask.getTabowners()==null){//未选择脱敏对象,设置为""
					  scanTask.setTabowners(tableOwners);
				  }
			  }else{
				  this.easyui_outJsonByErrorMsg("请选择脱敏对象");  
				  return;
			  }
			  
			  
			  
		  }
		  
		
		  scanTask.setLastUpdateDate(new Date());
		  scanTask.setLastUpdatedBy(user.getUserId());
		  if(scanTask.getTabowners()==null){//未选择脱敏对象,设置为""
			  scanTask.setTabowners("");
		  }
		  //更新
		  int num=syncScanService.editScanConfig(scanTask,columnNameAndElementIdStr);

		  if(num!=1){
			  this.easyui_outJsonByErrorMsg(scanTask.getScanTaskName()+"修改失败");
		  }else{
			  this.easyui_outJsonByMsg(scanTask.getScanTaskName()+"修改成功");
		  }
	  }
	  
	  //删除扫描配置
	  @RequestMapping("/delScanConfig")
	  public void delScanConfig(@RequestParam(required=true)String scanTaskId){
		  ScanSyncTask scanTask = syncScanService.selectByPrimaryKey(scanTaskId);
		  int num=syncScanService.delScanConfig(scanTaskId);
		  syncScanService.deleteTimedTask(scanTaskId);
		  try {
			ScanQuartzManager.removeJob(scanTask.getScanTaskId()+"&"+scanTask.getScanTaskName());
		  } catch (SchedulerException e) {
		  	e.printStackTrace();
		  }
		  if(num!=1){
			  this.easyui_outJsonByErrorMsg(scanTask.getScanTaskName()+" 删除失败");
		  }else{
			  this.easyui_outJsonByMsg(scanTask.getScanTaskName()+" 删除成功");
		  }
	  }
	  
	  //查看扫描用户
	  @RequestMapping("/getScanUsersByscanTaskId")
	  public void getScanUsersByscanTaskId(@RequestParam(required=true)String scanTaskId){
		  List<Map<String, String>> lists=syncScanService.getScanUsersByscanTaskId(scanTaskId);
		  if(lists==null){
			  this.easyui_outJsonByErrorMsg("该任务无用户");
			  return;
		  }
		  this.easyui_outJsonList(lists);
	  }
	  
	  //查询扫描结果(分页)
	  @SuppressWarnings("rawtypes")
	@RequestMapping("/getScanConfResult")
	  public void getScanConfResult(
			  @RequestParam(required=true,defaultValue="1") Integer page,
			  @RequestParam(required=true,defaultValue="10") Integer rows,
			  @RequestParam(required=true)String scanTaskId,
			  @ModelAttribute("scanResultsBean")ScanResultsBean scanResultsBean,
			  @RequestParam(required=true)String tableOwner,
			  @RequestParam(required=true)String tableName){
		  //17-05-25 qsf  后台扫描排序
		  ////////////////////////////////////////////////////default SCAN_DATE desc
		  String sort=(request.getParameter("sort")==null)?"SCAN_DATE":request.getParameter("sort");
          sort=LoginSecurityValiUtil.getXmlScanResultName(sort);
		  String order=(request.getParameter("order")==null)?"DESC":request.getParameter("order");

		  logger.info("scanTaskId=:"+scanTaskId+"|sort=:"+sort+"|order=:"+order+"|TableName()=:"+tableName+"|TableOwner()=:"+tableOwner);

		  PageHelper.startPage(page, rows);
		  scanResultsBean.setTableName(tableName==null&&"".equals(tableName)?null:tableName.replace("_","\\_"));
		  scanResultsBean.setTableOwner(tableOwner==null&&"".equals(tableOwner)?null:tableOwner.replace("_","\\_"));

		  List<SyncScanResultsBean> lists=syncScanService.getScanConfResult(scanTaskId,scanResultsBean,sort,order);
		  if(null!=lists && lists.size()>=1){
			  for (Iterator iterator = lists.iterator(); iterator.hasNext();) {
			  	SyncScanResultsBean scanResultsBean1 = (SyncScanResultsBean) iterator.next();
				scanResultsBean1.setColumnName(scanResultsBean1.getColumnName().replace("<","&lt;").replace(">","&gt;"));
			}
		  }
		  PageInfo<SyncScanResultsBean> pi=new PageInfo<SyncScanResultsBean>(lists);
		  this.easyui_outPageJsonByMsg(pi.getList(), pi.getTotal(), "", "yyyy-MM-dd HH:mm:ss");
	  }
	  
	  //查询扫描结果(不分页)根据表拥有者,表名查询
	  @RequestMapping("/getScanConfResultNoPage")
	  public void getScanConfResultNoPage(@RequestParam(required=true)String scanTaskId,
			  			@ModelAttribute("scanResultsBean")ScanResultsBean scanResultsBean){
		  List<ScanResultsBean> lists=syncScanService.getScanConfResultNoPage(scanTaskId,scanResultsBean);
		  this.easyui_outJsonList(lists);
	  }
	  
	  //查询扫描结果(不分页查询去重的表名,表拥有者)
	  @RequestMapping("/getScanConfResultByTaskId")
	  public void getScanConfResultByTaskId(@RequestParam(required=true)String scanTaskId){
		  List<ScanSyncResults> list = syncScanService.getScanResults(scanTaskId);
		  this.easyui_outJsonList(list);
	  }
	  
	  //删除及批量删除扫描结果
	  @RequestMapping("/delScanResults")
	  public void delScanResults(@RequestParam(required=true)String ids){
		  int num=syncScanService.delScanResults(ids);
		  if(num>0){
			  this.easyui_outJsonByMsg("删除成功");
		  }else{
			  this.easyui_outJsonByErrorMsg("删除失败");
		  }
	  }
	  
	  
	  //样本查看(列级)
	  @RequestMapping("/sampleView")
	  public void sampleView(@RequestParam(required=true)String sourceTargetId,
			  				@RequestParam(required=true)String owner,
			  				@RequestParam(required=true)String tableName,
			  				@RequestParam(required=true)String colName,
			  				@RequestParam(required=true)String scanTaskId){
		  
	//	  logger.info("colName=:"+colName);
		  
		//  ScanResults scanResults =  syncScanService.queryScanResultsById(colName);
		  
		   try {
			colName = java.net.URLDecoder.decode(colName,"UTF-8");
			tableName = java.net.URLDecoder.decode(tableName,"UTF-8");
		//	logger.info(">.colName=:"+colName);
		} catch (UnsupportedEncodingException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
			 this.easyui_outJsonByErrorMsg("样本查询异常！");
			  return;
		}
		  
		  DbLink dl = syncScanService.getColumnSample(scanTaskId,sourceTargetId, owner, tableName, colName);
		  if("01".equalsIgnoreCase(dl.getCode())){
			  this.easyui_outJsonByErrorMsg(dl.getMessage());
			  return;
		  }else{
			  this.easyui_outPageJsonByMsg(dl.getList(), dl.getList().size(), "", "");
			  return;
		  }
	  }
	  
	  //样本查看(表级)
	  @RequestMapping("/tableSampleView")
	  public void tableSampleView(@RequestParam(required=true)String sourceTargetId,
								@RequestParam(required=true)String owner,
				  				@RequestParam(required=true)String tableName,
				  				@RequestParam(required=true)String scanTaskId){
		  
	//	  logger.info(">>tableName==:"+tableName);
		  
		  try {
			
			
			String newTableName = java.net.URLDecoder.decode(tableName,"UTF-8");
			
		//	logger.info(">>newTableName==:"+newTableName);
			
			tableName = newTableName;
		} catch (UnsupportedEncodingException e) {
			// TODO Auto-generated catch block
			 this.easyui_outJsonByErrorMsg("查询失败"+e.getMessage());
			 e.printStackTrace();
			  return;
		}
		  
		  
		  
		  DbLink dl = syncScanService.getTableSample(sourceTargetId,owner,tableName,scanTaskId);
		  if("01".equalsIgnoreCase(dl.getCode())){
			  this.easyui_outJsonByErrorMsg(dl.getMessage());
			  return;
		  }else{
			  this.easyui_outPageJsonByMsg(dl.getList(), dl.getList().size(), "", "");
			  return;
		  }
	  }
	  //执行管理中查看样本查看(表级)
	  @RequestMapping("/tableContrastSample")
	  public void tableContrastSample(@RequestParam(required=true)String taskId,@RequestParam(required=true)String tableId){
		  JSONObject json = syncScanService.getTableContrastSample(taskId,tableId);
		  if("01".equalsIgnoreCase(json.optString("code"))){
			  this.easyui_outJsonByErrorMsg(json.optString("message"));
			  return;
		  }else{
			  this.easyui_outJson(json);
			  return;
		  }
	  }
	  //根据模板id查询敏感信息id和敏感信息名称
	  @RequestMapping("/getElementsByTemplateId")
	  public void getElementsByTemplateId(@RequestParam(required=true)String templateId){
		  List<Map<String, String>> lists=syncScanService.getElementsByTemplateId(templateId);
		  
		/*  Map map = new HashMap<String,String>();
		  //elementId=1, elementName=中文姓名
		  map.put("elementId","-1");
		  map.put("elementName","非敏感信息");
		  
		  lists.add(map);*/
		  
		  this.easyui_outJsonList(lists);
	  }
	  
	  //根据模板id,敏感信息id查询脱敏算法
	  @RequestMapping("getSecurityRuleIdByElementId")
	  public void getSecurityRuleIdByElementId(@RequestParam(required=true)String templateId,
			  								   @RequestParam(required=true)String elementId){
		  Map<String,String> map=syncScanService.getSecurityRuleIdByElementId(templateId,elementId);
		  this.easyui_outJson(map);
	  }
	  
	  //保存编辑的扫描结果
	  @RequestMapping("updateScanResult")
	  public void updateScanResult(@ModelAttribute("scanResults")ScanResults scanResults){
		  Users user=(Users) this.session.getAttribute("user");
		  scanResults.setLastUpdateDate(new Date());
		  scanResults.setLastUpdatedBy(user.getUserId());
		  if(!StringUtils.isEmpty(scanResults.getAttribute1())){
			  scanResults.setAttribute1(scanResults.getAttribute1()+"%");
		  }
		  int num=syncScanService.updateScanResult(scanResults);
		  if(num==1){
			  this.easyui_outJsonByMsg("修改成功");
		  }else{
			  this.easyui_outJsonByErrorMsg("修改失败");
		  }
	  }
	  
	  //保存样本编辑的结果
	  @RequestMapping("/updateScanResultBySample")
	  public void updateScanResultBySample(@ModelAttribute("scanResults")ScanResults scanResults,String templateId){
		  Users user=(Users) this.session.getAttribute("user");
		  scanResults.setLastUpdateDate(new Date());
		  scanResults.setLastUpdatedBy(user.getUserId());
		  int num=syncScanService.updateScanResultBySample(scanResults,templateId);
		  if(num==1){
			  this.easyui_outJsonByMsg("修改成功");
		  }else{
			  this.easyui_outJsonByErrorMsg("修改失败");
		  }
	  }
	  
	  @RequestMapping("/saveTableSampleEdit")
	  public void saveTableSampleEdit(ScanResultsList scanResultsList,String templateId){
		  //更新扫描结果状态
		  int num=syncScanService.saveTableSampleEdit(scanResultsList,templateId);
		  if(num>-1){
			  this.easyui_outJsonByMsg("更新成功");
		  }else{
			  this.easyui_outJsonByErrorMsg("更新失败");
		  }
	  }
	  
	  //根据扫描任务id查询是否存在脱敏任务
	  @RequestMapping("/getTaskByscanTaskId")
	  public void getTaskByscanTaskId(@RequestParam(required=true)String scanTaskId){
		  Map<String,Integer> map=syncScanService.getTaskByscanTaskId(scanTaskId);
		  this.easyui_outJson(map);
	  }


	@RequestMapping("/autoScanSync" )
	public void autoScanSync( @RequestParam(required=true,defaultValue="") String id) {
		logger.info("定时自动扫描同步！！");
		syncScanService.autoScanAndSync(true);
	}

	  
	  @SuppressWarnings("rawtypes")
	@RequestMapping("/scan")
	  public void startScan( @RequestParam(required=true,defaultValue="") String id,
							 @RequestParam(required=true,defaultValue="") String  tag,
			  				 @RequestParam(required=true,defaultValue="") String scanTaskId,
			  				 @RequestParam(required=true,defaultValue="") String operate){
		  logger.info("同步扫描开始！！");
		  Users user = (Users)session.getAttribute("user");
		  if(null == user){
			  logger.info("session失效，请去登录！！！");
			  return;
		  }
		//用户行为日志记录
		 UbLogUtils.setUBlogToUser(user.getMap(),request);
		  String realPath = request.getSession().getServletContext().getRealPath(
			"");
		  Map  retMap = syncScanService.goScan(operate, user, scanTaskId,tag);
		  
		  String retCode = (String)retMap.get("retCode");
		  String retMessage = (String)retMap.get("retMessage");
		  
		  if(retCode.equals("0000")){
			  logger.info("同步任务启动成功！！！"+("retCode="+retCode+"retMessage="+retMessage));
		  }else{
			  logger.info("同步任务启动失败！！！"+("retCode="+retCode+"retMessage="+retMessage));
			  this.easyui_outJsonByMsg(retMessage);
			  return;
		  }
		  
//---------------------------------------------------------------------------		
		  /*DB2ScanImpl DBScanImp = new DB2ScanImpl();
		  OracleScanImpl OracleScanImp = new OracleScanImpl();
		ScanThreadPool ScanThreadPool =  new ScanThreadPool();
		ScanThreadPool.go(DBScanImp);
		ScanThreadPool.go(OracleScanImp);*/
		  
		 this.easyui_outJsonByMsg("任务已启动");
		
	  }
	  
	  /**
	   * 停止任务
	 * @param id
	 */
	@RequestMapping("/stopTask")
	  public void stopTask( @RequestParam(required=true,defaultValue="") String id,
			  				@RequestParam(required=true,defaultValue="") String scanTaskId) {
  
		ScanSyncTask task=syncScanService.selectByPrimaryKey(scanTaskId);
			 if(null!=task){
				 TaskMsg msg = ScanTaskManager.stopTask(null);
				 if(msg.isSuccess()){
					 this.easyui_outJsonByMsg(msg.getMsg());
				 }
				 else{
					 this.easyui_outJsonByErrorMsg(msg.getMsg());
				 }

			 }

	  }
	  /**
	   * 暂停任务
	 * @param id
	 */
	@RequestMapping("/pauseTask")
	  public void pauseTask( @RequestParam(required=true,defaultValue="") String id,
			  				 @RequestParam(required=true,defaultValue="") String scanTaskId) {

		ScanSyncTask task=syncScanService.selectByPrimaryKey(scanTaskId);
			 if(null!=task){
				 TaskMsg msg = ScanTaskManager.pauseTask(null);
				 if(msg.isSuccess()){
					 this.easyui_outJsonByMsg(msg.getMsg());
				 }
				 else{
					 this.easyui_outJsonByErrorMsg(msg.getMsg());
				 }

			 }

	  }
	  /**
	   * 重新执行
	 * @param id
	 */
	@SuppressWarnings("rawtypes")
	@RequestMapping("/restartTask")
	  public void restartTask( @RequestParam(required=true,defaultValue="") String id,
			  				   @RequestParam(required=true,defaultValue="") String scanTaskId) {
		Users user = (Users)session.getAttribute("user");
		
		if(null == user){
			logger.info("session失效，请去登录！！！");
			return;
		}
		//用户行为日志记录
		UbLogUtils.setUBlogToUser(user.getMap(),request);
		
		String realPath = request.getSession().getServletContext().getRealPath(
		"");
		
		Map retMap = syncScanService.restartTask(user,scanTaskId,realPath);
		String retCode = (String)retMap.get("retCode");
		String retMessage = (String)retMap.get("retMessage");
		if(retCode.equals("0000")){
			this.easyui_outJsonByMsg("重新启动成功!");
		}else{
			this.easyui_outJsonByErrorMsg("重新启动失败!"+retMessage);
	    }
	  }
	/**
	 * 查看任务状态
	 * @param scanTaskId
	 */
	 @RequestMapping("lookStatus")
	 public void lookStatus(String scanTaskId){
		 JSONObject json = syncScanService.lookStatus(scanTaskId);
		 this.easyui_outJson(json);
	 }
	 /**
	  * 拼装数据用于扫描配置的字段匹配的回显
	  * @param scanTaskId
	  */
	 @RequestMapping("getScanedColumnAndTemplate")
	 public void getScanedColumnAndTemplate(String scanTaskId,String templateId){
		 JSONObject json = syncScanService.getScanedColumnAndTemplate(scanTaskId,templateId);
		 this.easyui_outJson(json);
	 }
	 /**
	  * 获取源
	  */
	 @RequestMapping("getOldSourceList")
	 public void getOldSourceList(HttpServletResponse resp){
		  //获取当前登录用户
		  Users user = (Users) this.session.getAttribute("user");
		  List<Map<String,String>> lists=syncScanService.getOldSourceList(user.getUserId());
		  this.easyui_outJsonList(lists);
	 }	 
	 /**
	  * 获取KB
	  */
	 @RequestMapping("getKB")
	 public void getKB(HttpServletResponse resp){
		  List<Map<String,String>> lists=syncScanService.getKB();
		  this.easyui_outJsonList(lists);
	 }	
	 
	  /**
	   * 添加系统配置
	   * @param sourceId
	   * @param kbId
	   */
	  @RequestMapping("/addSysConfig")
	  public void addSysConfig(@RequestParam(required=true)String sourceId,
			  @RequestParam(required=true)String kbId,
			  HttpServletRequest req){
		  try {
			  logger.info(" start oldConfig ");
			  boolean flag = false;
			  Users user = super.getLoginUser();
			  
			  temple.moveElementSearchDetails(req);//从老系统迁移脱敏算法

			  temple.moveSecurityRules(req);//迁移老系统敏感信息(正则表达式)

			  String templateId = temple.creatTemplate(user.getUserId());

			//  boolean flag1 = syncScanServiceImpl.oldToNew(sourceId, templateId, kbId, user.getUserId());
			  boolean flag1 = false;
			    flag = true;

			  if(!flag1){
				  logger.error(" config error="+"插入扫描配置和扫描结果出错");
				  this.easyui_outJsonByErrorMsg("插入扫描配置和扫描结果出错");
				  return;
			  }
			  if(flag && flag1){
				  logger.info(" end oldConfig ");
				  this.easyui_outJsonByMsg("添加系统配置成功");
			  }else{
				  logger.error(" config error="+"添加系统配置失败");
				  this.easyui_outJsonByErrorMsg("添加系统配置失败");
			  }
		} catch (Exception e) {
			logger.error(" config error="+e.toString());
			this.easyui_outJsonByErrorMsg("添加系统配置失败");
			//e.printStackTrace();
		}
		  
	  }	 
	  
	//查看文件是否存在
	  @RequestMapping("isFileExist")
	  public void isFileExist(String sourceId){
			boolean flag=syncScanService.isFileExist(sourceId);
			if(!flag){
				this.easyui_outJsonByErrorMsg("路径下无文件!");
			}else{
				this.easyui_outJsonByMsg("成功!");
			}
	  }
	  //临时
	  @Resource
	  SourceTargetDefMapper sourceTargetDefMapper;
	
	  @RequestMapping("dataBaseType")
	  public void dataBaseType(String sourceId){
		  String dataBase = sourceTargetDefMapper.getSource1(sourceId);
		  JSONObject json =  new JSONObject();
		  json.put("dataBase", dataBase);
		  this.easyui_outJson(json);
	  }
	  //查询要扫描的表(用于回显)
	  @RequestMapping("queryScanTables")
	  public void queryScanTables(String scanTaskId){
		  List<String> scanTables= syncScanService.queryScanTables(scanTaskId);
		  this.easyui_outJsonList(scanTables);
	  }
	  //查询扫描任务的错误信息
	  @RequestMapping("/getScanConfErroInfoList")
	  public void getScanConfErroInfoList(
			  @RequestParam(required=true,defaultValue="1") Integer page,
			  @RequestParam(required=true,defaultValue="10") Integer rows,
			  @RequestParam(required=true)String scanTaskId,
			  @ModelAttribute("scanResultConfErrorInfBean")ScanResultConfErrorInfBean scanResultConfErrorInfBean){
		  //17-05-25 qsf  后台扫描排序
		  ////////////////////////////////////////////////////default SCAN_DATE desc
		  String sort=(request.getParameter("sort")==null)?"CREATION_DATE":request.getParameter("sort");
          sort=LoginSecurityValiUtil.getXmlScanResultName(sort);
		  String order=(request.getParameter("order")==null)?"DESC":request.getParameter("order");
		  ///////////////////////////////////////////////////
		  
		  PageHelper.startPage(page, rows);
		  List<ScanResultConfErrorInfBean> lists=syncScanService.getScanConfErrorInfoResult(scanTaskId,scanResultConfErrorInfBean,sort,order);
		  PageInfo<ScanResultConfErrorInfBean> pi=new PageInfo<ScanResultConfErrorInfBean>(lists);
		  this.easyui_outPageJsonByMsg(pi.getList(), pi.getTotal(), "", "yyyy-MM-dd HH:mm:ss");
	  }
	  
	  //根据扫描结果id得到敏感信息百分比
	  @RequestMapping("/getPercentByScanResultsId")
	  public void getPercentByScanResultsId(@RequestParam(required=true)String scanResultsId){
		  List<ScanResultsDetail> lists=syncScanService.getPercentByScanResultsId(scanResultsId);
		  
		  if(null != lists && lists.size()>=0){
			  List newList = new ArrayList<ScanResultsDetail>();
			  for(ScanResultsDetail scanResultsDetail:lists){
				  
				  String netAttribute1 = scanResultsDetail.getAttribute1().replace("ǎ", "");
				  
				  scanResultsDetail.setAttribute1(netAttribute1);
				  newList.add(scanResultsDetail);
			  }
			  this.easyui_outJsonList(newList);
		  }else{
			  this.easyui_outJsonList(lists);
		  }
		  
		 
	  }
	  //171030 qsf 修改扫描配置状态
	  @RequestMapping("modStatus")
	  public void updateScanStatusByScanTaskId(@RequestParam(required=true,defaultValue="")String scanTaskId,@RequestParam(required=true,defaultValue="")String status){
		 int flag= syncScanService.updateScanStatusByScanTaskId(scanTaskId,status);
		  if(flag>0){
			   this.easyui_outJsonByMsg("状态修改成功!");
			}else{
				this.easyui_outJsonByErrorMsg("状态修改失败!");
			}
	  }
	  
		private ScanSyncTask vo2object(ScanTimedVo scanTimedVo){
			if(scanTimedVo == null){
				return null;
			}
			ScanSyncTask scanTask = new ScanSyncTask();
			scanTask.setAttribute1(scanTimedVo.getAttribute1());
			scanTask.setAttribute10(scanTimedVo.getAttribute10());
			scanTask.setAttribute2(scanTimedVo.getAttribute2());
			scanTask.setAttribute3(scanTimedVo.getAttribute3());
			scanTask.setAttribute4(scanTimedVo.getAttribute4());
			scanTask.setAttribute5(scanTimedVo.getAttribute5());
			scanTask.setAttribute6(scanTimedVo.getAttribute6());
			scanTask.setAttribute7(scanTimedVo.getAttribute7());
			scanTask.setAttribute8(scanTimedVo.getAttribute8());
			scanTask.setAttribute9(scanTimedVo.getAttribute9());
			scanTask.setBusinessType(scanTimedVo.getBusinessType());
			scanTask.setCompleteTotal(scanTimedVo.getCompleteTotal());
			scanTask.setConfigWay(scanTimedVo.getConfigWay());
			scanTask.setCreatedBy(scanTimedVo.getCreatedBy());
			scanTask.setCreationDate(scanTimedVo.getCreationDate());
			scanTask.setDescription(scanTimedVo.getDescription());
			scanTask.setEndDate(scanTimedVo.getEndDate());
			scanTask.setExecuteCondition(scanTimedVo.getExecuteCondition());
			scanTask.setExecuteCount(scanTimedVo.getExecuteCount());
			scanTask.setLastUpdateDate(scanTimedVo.getLastUpdateDate());
			scanTask.setLastUpdatedBy(scanTimedVo.getLastUpdatedBy());
			scanTask.setMatchingColnames(scanTimedVo.getMatchingColnames());
		//	scanTask.setMateNameWf(scanTimedVo.getMateNameWf());
			scanTask.setRetmessage(scanTimedVo.getRetmessage());
			scanTask.setScanCount(scanTimedVo.getScanCount());
			//scanTask.setScanNameWf(scanTimedVo.getScanNameWf());
			scanTask.setScanNo(scanTimedVo.getScanNo());
			scanTask.setScanNumber(scanTimedVo.getScanNumber());
			scanTask.setScanRate(scanTimedVo.getScanRate());
			scanTask.setScanTaskHisId(scanTimedVo.getScanTaskHisId());
			scanTask.setScanTaskId(scanTimedVo.getScanTaskId());
			scanTask.setScanTaskName(scanTimedVo.getScanTaskName());
			scanTask.setScanType(scanTimedVo.getScanType());
			scanTask.setScanWay(scanTimedVo.getScanWay());
			scanTask.setSourceTargetId(scanTimedVo.getSourceTargetId());
			scanTask.setStartDate(scanTimedVo.getStartDate());
			scanTask.setStatus(scanTimedVo.getStatus());
			scanTask.setSumTotal(scanTimedVo.getSumTotal());
			scanTask.setTabowners(scanTimedVo.getTabowners());
			scanTask.setTemplateId(scanTimedVo.getTemplateId());
			scanTask.setThreadCount(scanTimedVo.getThreadCount());
			return scanTask;
		}
		
		/**
		 * 获取定时任务
		 */
		@RequestMapping("getScanTimedVoByTaskId")
		public void getScanTimedVoByTaskId(@RequestParam(required=true,defaultValue="") String Id,
				HttpServletResponse resp){
			try{
				resp.setContentType("textml;charset=UTF-8");
				resp.setHeader("Cache-Control", "no-cache");
				resp.setHeader("Cache-Control", "no-store");
				resp.setDateHeader("Expires", 0L);
				resp.setHeader("Pragma", "no-cache");			
				ScanTimedVo scanTimedVo = syncScanService.getScanTimedVoByScanTaskId(Id);
				String str=JSONArray.fromObject(scanTimedVo).toString();
				PrintWriter out = resp.getWriter();
				out.write(str);
				resp.flushBuffer();		
				//this.easyui_outJsonList(dbSourceUserEasyUiData);
			}catch(Exception e){
				e.printStackTrace();
			}
		}
		  //180117 qsf 扫描名称合并
		@RequestMapping("scanCombin")
		  public void scanCombin(@RequestParam(required=true,defaultValue="")String scanTaskId,
				  @RequestParam(required=true,defaultValue="")String combinName,
				  @RequestParam(required=true)String templateId){
			 try {				 
				 Users user = (Users) this.session.getAttribute("user");
				 combinName=java.net.URLDecoder.decode(combinName,"utf-8");
				 String flag=syncScanService.scanCombin(scanTaskId,combinName,user.getUserId(),templateId);
				 if(flag.startsWith("11")){
					 this.easyui_outJsonByErrorMsg(flag.substring(2));
				 }else if(flag.startsWith("22")){
					 this.easyui_outJsonByErrorMsg(flag.substring(2)+" 已存在");
				 }else if(flag.startsWith("suc")){
					 this.easyui_outJsonByMsg("  成功  !  ");
				 }else {
					 this.easyui_outJsonByErrorMsg("  异常  !  ");
				}				
			} catch (Exception e) {
				e.printStackTrace();
			}
		  }
		//isCombin是否合并扫描配置
		@RequestMapping("/checkCombin")
		public void checkCombin(@RequestParam(required=true,defaultValue="")String scanTaskId){
			try {		
				Users user = (Users) this.session.getAttribute("user");
				Boolean flag=syncScanService.checkCombin(scanTaskId,user.getUserId());
				if(flag){
					this.easyui_outJsonByMsg("  合并的扫描配置  !  ");
				}else {
					this.easyui_outJsonByErrorMsg("  未合并  !  ");
				}		
			} catch (Exception e) {
				e.printStackTrace();
			}
		}
		
		//查询所有扫描任务
		@RequestMapping("getScanList")
		public void getScanList(@RequestParam(required=true)String[] ids){
			Users user = (Users) this.session.getAttribute("user");
			List<Map<String,String>> tasks = syncScanService.getScanTask(ids,user.getUserId());
			if(null!=tasks){
				this.easyui_outJsonList(tasks);
			}else{
				this.easyui_outJsonByErrorMsg("获取任务列表失败");
			}
		}
		
		/**
		 * @param scanTaskId
		 * @param taskIds
		 * @param combinType 1追加;2覆盖
		 */
		@RequestMapping("combinToSave")
		public void combinToSave(@RequestParam(required=true)String scanTaskId,
				@RequestParam(required=true)String[] taskIds,
				@RequestParam(required=true)String combinType){
			 //Users user = (Users) this.session.getAttribute("user");
			 String msg = syncScanService.combinToSave(scanTaskId,taskIds,combinType);
			 if(null==msg){
				 this.easyui_outJsonByMsg("合并成功!");
			 }else {
				 this.easyui_outJsonByErrorMsg("合并失败: "+msg);
			}				
		}
		//180606 qsf 样本查看排序
		  @RequestMapping("/tableContrastSampleSort")
		  public void tableContrastSampleSort(@RequestParam(required=true)String taskId,@RequestParam(required=true)String tableId,@RequestParam(required=true)String sort,@RequestParam(required=true)String order){
			  JSONObject json = syncScanService.getTableContrastSample(taskId,tableId,sort,order);
	          this.easyui_outJson(json);
		  }
		  @RequestMapping("/tableSampleSort")
		  public void tableSampleSort(@RequestParam(required=true)String taskId,@RequestParam(required=true)String tableId){
			   JSONObject json = syncScanService.getTableContrastSample(taskId,tableId,"pk","pk");
			  if("01".equalsIgnoreCase(json.optString("code"))){
				  this.easyui_outJsonByErrorMsg(json.optString("message"));
				 }else {
				   this.easyui_outJsonByMsg("成功!");
				}
		  }
		  @RequestMapping("/checkAfterConfig")
		  public void checkAfterConfig(@RequestParam(required=true)String sourceId){
			  try {
				  SourceTargetDef sourceTargetDef = sourceTargetDefMapper.selectByPrimaryKey(sourceId);
				  String media_type = sourceTargetDef.getMediaType();//DB数据库；FILE文件
				  String data_base = sourceTargetDef.getDataBase();//数据库类型
				  if(media_type.equals("DB")&&
						  //ORACLE (11g、12c) 、sybase(ASE) 、Gbase 、Mysql
						  //SYBASE,GBASE,MYSQL,
						  (data_base.equalsIgnoreCase("ORACLE")||data_base.equals("DB2")
								  || data_base.equalsIgnoreCase("SYBASE")||data_base.equals("GBASE")  
								  ||data_base.equals("MYSQL") 
						  )
						  ){
					  this.easyui_outJsonByMsg("ok");
				  }else if(media_type.equals("FILE")){
					  this.easyui_outJsonByErrorMsg(media_type);									  
				  }else {
					  this.easyui_outJsonByErrorMsg(data_base);									  					
				}				
			} catch (Exception e) {
			     logger.error("错误"+e.toString());	
			}
		  }
		  
		  
		  @RequestMapping("/getDatabaseBysourceId")
		  public void getDatabaseBysourceId(@RequestParam(required=true)String sourceId){
			  try {
				//  SourceTargetDef sourceTargetDef = sourceTargetDefMapper.selectByPrimaryKey(sourceId);
				  
				  SourceTargetDef sourceTargetDef = sourceTargetDefMapper.selectSourceByName(sourceId);
				  String media_type = sourceTargetDef.getMediaType();//DB数据库；FILE文件
				  String data_base = sourceTargetDef.getDataBase();//数据库类型
				  if(media_type.equals("DB")
						  ){
					  this.easyui_outJsonByMsg(data_base);
				  }else if(media_type.equals("FILE")){
					  this.easyui_outJsonByErrorMsg(media_type);									  
				  }else {
					  this.easyui_outJsonByErrorMsg("OTHRE");									  					
				}				
			} catch (Exception e) {
			     logger.error("错误"+e.toString());	
			}
		  }
		  
		  
		  //查询扫描结果(分页)
		  @SuppressWarnings("rawtypes")
		@RequestMapping("/getScanImpTabs")
		  public void getScanImpTabs(
				  @RequestParam(required=true,defaultValue="1") Integer page,
				  @RequestParam(required=true,defaultValue="10") Integer rows,
				  @RequestParam(required=true)String scanTaskId,
				  @ModelAttribute("scanResultsBean")ScanResultsBean scanResultsBean){
			  //17-05-25 qsf  后台扫描排序
			  ////////////////////////////////////////////////////default SCAN_DATE desc
			  String sort=(request.getParameter("sort")==null)?"SCAN_DATE":request.getParameter("sort");
	          sort=LoginSecurityValiUtil.getXmlScanResultName(sort);
			  String order=(request.getParameter("order")==null)?"DESC":request.getParameter("order");
			  ///////////////////////////////////////////////////
			  PageHelper.startPage(page, rows);
			  
			  List<ScanTaskTables> lists=syncScanService.getScanImpTabs(scanTaskId,scanResultsBean,sort,order);
			
			  
			  
			  PageInfo<ScanTaskTables> pi=new PageInfo<ScanTaskTables>(lists);
			  this.easyui_outPageJsonByMsg(pi.getList(), pi.getTotal(), "", "yyyy-MM-dd HH:mm:ss");
		  }
		  
		  
		  //样本查看(列级)
		  @RequestMapping("/samplePreView")
		  public void samplePreView(@RequestParam(required=true)String sourceTargetId,
				  				@RequestParam(required=true)String owner,
				  				@RequestParam(required=true)String tableName,
				  				@RequestParam(required=true)String colName,
				  				@RequestParam(required=true)String scanTaskId,
				  				@RequestParam(required=true)String elementId){
			  try {
					colName = java.net.URLDecoder.decode(colName,"UTF-8");
					tableName = java.net.URLDecoder.decode(tableName,"UTF-8");
				//	logger.info(">.colName=:"+colName);
				} catch (UnsupportedEncodingException e) {
					// TODO Auto-generated catch block
					e.printStackTrace();
					 this.easyui_outJsonByErrorMsg("样本脱敏预览异常！");
					  return;
				}
			  //----------------------------样本脱敏预览---start-----------------------------------------------
			//  name<>728ad8ef949c4f27abdd572ccdca7a03^;^
				
				TemplateRelation templateRelation = templateRelationService.selectByScanTaskIdAndElementId(scanTaskId, elementId);
				
				String ruleId = templateRelation.getSecurityRuleId();
				
				String columnNameAndAlgorithmId = colName+ "<>"+ruleId+"^;^";
				
				MaskPreviewThread maskPreviewThread = new MaskPreviewThread(columnNameAndAlgorithmId,sourceTargetId,owner,tableName,"0");
				maskPreviewThread.mask();
				int flag = maskPreviewThread.getFlag();
				//if(1==flag){
					 this.easyui_outPageJsonByMsg(maskPreviewThread.getList(), maskPreviewThread.getList().size(), "", "");
				//	this.easyui_outJsonList(maskPreviewThread.getList());
				//}else{
				//	JSONObject json = maskPreviewThread.getJson();
				//	this.easyui_outJson(json);
			//	}
			  //----------------------------样本脱敏预览---end--------------------------------------------------

			/* DbLink dl = syncScanService.getColumnSample(scanTaskId,sourceTargetId, owner, tableName, colName);
			  if("01".equalsIgnoreCase(dl.getCode())){
				  this.easyui_outJsonByErrorMsg(dl.getMessage());
				  return;
			  }else{
				  this.easyui_outPageJsonByMsg(dl.getList(), dl.getList().size(), "", "");
				  return;
			  }*/
		  }
		  
		  /**
			 * 查看敏感数据量
			 */
			@RequestMapping("getScanResultCountVoDetail")
			public void getScanResultCountVoDetail(@RequestParam(required=true,defaultValue="") String taskId){
				
				long startDate = System.currentTimeMillis();
				
				ScanResultCountVo scanResultCountVo1 = new ScanResultCountVo();
				
				String todaySQL="select count(1) todaySum from hd_scan_results hsr where hsr.STATUS=3 and date_format(hsr.scan_date, '%Y-%m-%d') = CURDATE()";
				
				ScanResultCountVo scanResultCountVo = syncScanResultsService.getScanResultCountVoDetail(todaySQL);
				scanResultCountVo1.setTodaySum((null!=scanResultCountVo?scanResultCountVo.getTodaySum():0));
				//------------------------------------------------------------------------------------------------------------ 
				String yesterdaySQL="select count(1) yesterdaySum from hd_scan_results hsr where hsr.STATUS=3 and date_format(hsr.scan_date, '%Y-%m-%d') = date_add(curdate(), interval -1 day)";
				 
				 scanResultCountVo = syncScanResultsService.getScanResultCountVoDetail(yesterdaySQL);
				
				 scanResultCountVo1.setYesterdaySum((null!=scanResultCountVo?scanResultCountVo.getYesterdaySum():0));
				//-----------------------------------------------------------------------------------------------------------------
				 
				 String weekSQL= "select count(1) weekSum from hd_scan_results hsr where hsr.STATUS=3 and YEARWEEK(DATE_FORMAT(hsr.scan_date,'%Y-%m-%d'))=YEARWEEK(NOW())";
				 scanResultCountVo = syncScanResultsService.getScanResultCountVoDetail(weekSQL);
					
				 scanResultCountVo1.setWeekSum((null!=scanResultCountVo?scanResultCountVo.getWeekSum():0));
				 //---------------------------------------------------------------------------------------------------------------------------------
				 
				 String monthSQL= "select count(1) monthSum from hd_scan_results hsr where hsr.STATUS=3 and DATE_FORMAT(hsr.scan_date,'%Y%m')=DATE_FORMAT(CURDATE(),'%Y%m')";
				 scanResultCountVo = syncScanResultsService.getScanResultCountVoDetail(monthSQL);
					
				 scanResultCountVo1.setMonthSum((null!=scanResultCountVo?scanResultCountVo.getMonthSum():0));
				 
				//---------------------------------------------------------------------------------------------------------------------------------
				//总脱敏数量
				 String count1SQL="select count(1) count1  from hd_scan_results hsr where hsr.STATUS=3 ";
					
				 scanResultCountVo = syncScanResultsService.getScanResultCountVoDetail(count1SQL);
				 scanResultCountVo1.setCount1((null!=scanResultCountVo?scanResultCountVo.getCount1():0));
				 
				//------------------------------------------------------------------------------------------------- 
				 //敏感信息种类占比
				 
				 StringBuffer sumSql = new StringBuffer();
				 sumSql.append("select hesd.element_name count5,count(1) count1 from hd_scan_results hsr,hd_element_search_details hesd where ");
				 sumSql.append(" hesd.element_id = hsr.element_id and hsr.STATUS=3");
				 sumSql.append(" group by hsr.element_id");
				  
				 List<ScanResultCountVo> sumList = syncScanResultsService.getScanResultCountVoDetails(sumSql.toString());
				 
				 long sumCount = null!=scanResultCountVo?scanResultCountVo.getCount1():0;//总数
				 
				 List<ScanResultCountVo> elementRateList = new ArrayList<ScanResultCountVo>();
				 if(null!=sumList){
					 for(ScanResultCountVo vo:sumList){
						 String element_name = vo.getCount5();//敏感信息名称
						 long element_count = vo.getCount1();//敏感数据量
						 
						 ScanResultCountVo newVo = new ScanResultCountVo();
						
						String aa = String.format("%.2f",( element_count/(double)sumCount)*100);
						
//						 logger.info("element_count=:"+element_count+"|sumCount=:"+sumCount+"|elementRate=:"+aa);
							
						 newVo.setCount5(element_name);
						 newVo.setCount6(aa+"%");//占比 %
						 elementRateList.add(newVo);
						 
					 }
				 }
				 
				 scanResultCountVo1.setScanResultCountVos(elementRateList);
				//-------------------------------------------------------------------------------------------------- 
				 
				 long endDate = System.currentTimeMillis();
				 
				 logger.info("查看敏感数据量："+(endDate-startDate)/1000+"秒！");
				 
				this.easyui_outJson(scanResultCountVo1);	
			}
			
			 //加载表单数据
			  @RequestMapping("/getScanTaskList")
			  public void getScanTaskList(
					  @RequestParam(required=true,defaultValue="1") Integer page,
					  @RequestParam(required=true,defaultValue="10") Integer rows,
					  @ModelAttribute("scanTaskBean")ScanTaskBean scanTaskBean)  {
				  
				  long startDate = System.currentTimeMillis();
				  //17-05-25 qsf  后台扫描排序
				  ////////////////////////////////////////////////////
				  String sort=(request.getParameter("sort")==null)?"a.CREATION_DATE":request.getParameter("sort");
		          sort=LoginSecurityValiUtil.getXmlScanName(sort);
				  String order=(request.getParameter("order")==null)?"DESC":request.getParameter("order");
				  ///////////////////////////////////////////////////		  
				  //获取当前登录用户
				  Users user = (Users) this.session.getAttribute("user");
				  
				//  System.out.println("page=:"+page+"|rows=:"+rows);
				//  PageHelper.startPage(page, rows);
				  
				  scanTaskBean.setScanTaskName(scanTaskBean.getScanTaskName()==null?null:scanTaskBean.getScanTaskName().replace("_","\\_")); 
				  
				  List<ScanTaskBean> list=syncScanService.getScanTaskList(user.getUserId(),scanTaskBean,sort,order);
				//	System.out.println("list.size()=:"+list.size());
				  PageInfo<ScanTaskBean> pi = new PageInfo<ScanTaskBean>(list);
				 // System.out.println("pi.getList().size()=:"+pi.getList().size()+"|pi.getTotal()=:"+pi.getTotal());
				
				  long endDate = System.currentTimeMillis();
				  
				  logger.info("扫描任务统计"+(endDate-startDate)/1000+"秒！");
				  this.easyui_outPageJsonByMsg(pi.getList(), pi.getTotal(),"","yyyy-MM-dd HH:mm:ss");
				  
			  }
			
				//加载表单数据  敏感数据种类分布
			  @RequestMapping("/elementRateList2")
			  public void elementRateList2(
					  @RequestParam(required=true,defaultValue="1") Integer page,
					  @RequestParam(required=true,defaultValue="10") Integer rows,
					  @ModelAttribute("scanTaskBean")ScanTaskBean scanTaskBean)  {
				  long startDate = System.currentTimeMillis();
				//总脱敏数量
					 String count1SQL="select count(1) count1  from hd_scan_results hsr where hsr.STATUS=3 ";
					 //近一个月：
					 count1SQL +=" and DATE_SUB(CURDATE(),INTERVAL 30 DAY) <= CREATION_DATE";
					 
					 ScanResultCountVo  scanResultCountVo = syncScanResultsService.getScanResultCountVoDetail(count1SQL);
					 long sumCount = null!=scanResultCountVo?scanResultCountVo.getCount1():0;//总数
				  //敏感信息种类占比
					 StringBuffer sumSql = new StringBuffer();
					 sumSql.append("select hesd.element_name count5,count(1) count1 from hd_scan_results hsr,hd_element_search_details hesd where ");
					 sumSql.append(" hesd.element_id = hsr.element_id and hsr.STATUS=3");
					 sumSql.append(" and DATE_SUB(CURDATE(),INTERVAL 30 DAY) <= hsr.CREATION_DATE");
					 sumSql.append(" group by hsr.element_id");
					 List<ScanResultCountVo> sumList = syncScanResultsService.getScanResultCountVoDetails(sumSql.toString());
					 List<ElementRateVo> elementRateList = new ArrayList<ElementRateVo>();
					 if(null!=sumList){
						 for(ScanResultCountVo vo:sumList){
							 String element_name = vo.getCount5();//敏感信息名称
							 long element_count = vo.getCount1();//敏感数据量
							 ElementRateVo newVo = new ElementRateVo();
							
//							 logger.info("element_count=:"+element_count+"|sumCount=:"+sumCount+"|elementRate=:"+aa);
							 newVo.setName(element_name);
							 newVo.setValue(element_count);
							 elementRateList.add(newVo);
						 }
					 }
					 long endDate = System.currentTimeMillis();
					 
					 logger.info("敏感数据种类分布用时："+(endDate - startDate)/1000+"秒！");
					 
					 this.easyui_outJsonList(elementRateList);
					 //this.easyui_outJson(elementRateList);	
				//	System.out.println("list.size()=:"+list.size());
				//  PageInfo<ScanResultCountVo> pi = new PageInfo<ScanResultCountVo>(elementRateList);
				 // System.out.println("pi.getList().size()=:"+pi.getList().size()+"|pi.getTotal()=:"+pi.getTotal());
				//  this.easyui_outPageJsonByMsg(pi.getList(), pi.getTotal(),"","yyyy-MM-dd HH:mm:ss");
				  
			  }
			  
		  
}
