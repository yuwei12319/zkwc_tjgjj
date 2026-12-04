package com.zhhr.controller_cli;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import net.sf.json.JSONObject;

import org.apache.commons.io.IOUtils;
import org.apache.log4j.Logger;
import org.springframework.context.ApplicationContext;
import org.springframework.context.support.ClassPathXmlApplicationContext;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.stereotype.Controller;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;

import com.core.mask.bean.TaskMsg;
import com.core.scan.ScanTaskManager;
import com.core.utils.Helper;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.zhhr.controller.BaseController;
import com.zhhr.dao.ScanTaskMapper;
import com.zhhr.dao.ScanTemplateMapper;
import com.zhhr.dao.SourceTargetDefMapper;
import com.zhhr.entity.ScanResults;
import com.zhhr.entity.ScanResultsDetail;
import com.zhhr.entity.ScanTask;
import com.zhhr.entity.ScanTemplate;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.Users;
import com.zhhr.service.Temple;
import com.zhhr.service_cli.ShellScanService;
import com.zhhr.service_cli.imp.ShellScanServiceImpl;
import com.zhhr.util.LoginSecurityValiUtil;
import com.zhhr.util.PropertyUtils;
import com.zhhr.util.SpringUtil;
import com.zhhr.util.UUIDUtil;
import com.zhhr.vo.DbLink;
import com.zhhr.vo.ScanResultConfErrorInfBean;
import com.zhhr.vo.ScanResultsBean;
import com.zhhr.vo.ScanResultsList;
import com.zhhr.vo.ScanTaskBean;
//import com.core.scan.DBScan;
//import com.core.scan.DBScanImp;
@Controller 
@RequestMapping("/task/shellScan")
public class ShellScanController extends BaseController{
	
	private static Logger logger = Logger.getLogger(ShellScanController.class);  

	/**
	 * 
	 */
	private static final long serialVersionUID = 1L;
	@Resource
	private ShellScanService shellScanService;
	@Resource
	private Temple temple;
	@Resource
	private ShellScanServiceImpl scanServiceImpl;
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
		  List<ScanTaskBean> list=shellScanService.getScanConfList(user.getUserId(),scanTaskBean,sort,order);
		  PageInfo<ScanTaskBean> pi = new PageInfo<ScanTaskBean>(list);
		  this.easyui_outPageJsonByMsg(pi.getList(), pi.getTotal(),"","yyyy-MM-dd HH:mm:ss");
		  
	  }
	  
	  //加载数据源
	  @RequestMapping("/getSourceList")
	  public void getSourceList(HttpServletResponse resp){
		  //获取当前登录用户
		  Users user = (Users) this.session.getAttribute("user");
		  List<Map<String,String>> lists=shellScanService.getSourceList(user.getUserId());
		  this.easyui_outJsonList(lists);
	  }
	  
	  //加载数据源(下拉菜单,添加扫描任务)
	  @RequestMapping("getAddScanSourceList")
	  public void getAddScanSourceList(HttpServletResponse resp){
		  //获取当前登录用户
		  Users user = (Users) this.session.getAttribute("user");
		  List<Map<String,String>> lists=shellScanService.getAddScanSourceList(user.getUserId());
		  this.easyui_outJsonList(lists);
	  }
	  
	  //加载模板(下拉菜单,添加扫描任务)
	  @RequestMapping("getTemplate")
	  public void getTemplate(){
		  List<Map<String,String>> lists=shellScanService.getTemplate();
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
	  public void addScanConfig(ScanTask scanTask,String columnNameAndElementIdStr,String scanResultsdata,@RequestParam(value = "uploadFile", required = false) MultipartFile file){
		  //查看名称和源是否同时存在
		  
		  
		  shellScanService = new ShellScanServiceImpl();
		  boolean check = shellScanService.check(scanTask.getScanTaskName(), scanTask.getSourceTargetId());
		  if(check){
			 logger.info("已存在同名同源的任务,请修改!");
			//  this.easyui_outJsonByErrorMsg("已存在同名同源的任务,请修改!");
			  return;
		  }
		  scanTask.setScanTaskId(UUIDUtil.getUUID());
		  if("2".equalsIgnoreCase(scanTask.getAttribute1())){//按表扫描
			  scanTask = shellScanService.addScanTables(scanTask,scanResultsdata);
		  }
		  if("3".equalsIgnoreCase(scanTask.getAttribute1())){//文件导入扫描
			  String msg = shellScanService.addScanTablesByFile(scanTask,file);
			  if(null != msg){
				  logger.info("文件导入扫描:"+msg);
				  return;
			  }
		  }
		  //校验脱敏用户是否为空
		  boolean tableOwnerCheck=shellScanService.checkTableOwner(scanTask);
		  if(tableOwnerCheck){
			  logger.info("请选择脱敏对象");
			//  this.easyui_outJsonByErrorMsg("请选择脱敏对象");
			  return;
		  }
		  /*int _num=scanService.getScanConfigByName(scanTask.getScanTaskName());
		  if(_num!=0){
			  this.easyui_outJsonByErrorMsg("");
			  return;
		  }*/
		  Users user = new Users();
		  
		  
		  user.setCreatedBy(scanTask.getCreatedBy());
		  user.setUserId(scanTask.getCreatedBy());
		  
		  //CREATED_BY
		  
		  //user.
		  
		  
		  int num=shellScanService.addScanConfig(scanTask,user,columnNameAndElementIdStr);
		  if(num==1){//创建成功
			  logger.info("创建扫描配置成功");
			//  this.easyui_outJsonByMsg("创建扫描配置成功");
		  }else{//创建失败
			  
			  logger.info("创建扫描配置失败");
			//  this.easyui_outJsonByErrorMsg("创建扫描配置失败");
		  }
	  }
	  
	  //编辑页面回显
	  @RequestMapping("/getScanTaskByScanId")
	  public void getScanTaskByScanId(@RequestParam(required=true)String scanTaskId){
		  ScanTask scanTask=shellScanService.getScanTaskByScanId(scanTaskId);
		  this.easyui_outJson(scanTask);
	  }
	  
	  //修改扫描配置
	  @RequestMapping("/editScanConfig")
	  public void editScanConfig(ScanTask scanTask,String columnNameAndElementIdStr,String scanResultsdata,@RequestParam(value = "uploadFile", required = false) MultipartFile file){
		  boolean check = shellScanService.checkSourceAndTarget(scanTask);
		  if(check){
			  this.easyui_outJsonByErrorMsg("已存在同名同源的任务,请修改!");
			  return;
		  }
		  if("2".equalsIgnoreCase(scanTask.getAttribute1())){//按表扫描
			  scanTask = shellScanService.editScanTables(scanTask,scanResultsdata);
		  }
		  if("3".equalsIgnoreCase(scanTask.getAttribute1())){//文件导入扫描
			  String msg = shellScanService.editScanTablesByFile(scanTask,file);
			  if(null != msg){
				  this.easyui_outJsonByErrorMsg(msg);
				  return;
			  }
		  }
		  //校验脱敏用户是否为空
		  boolean tableOwnerCheck=shellScanService.checkTableOwner(scanTask);
		  if(tableOwnerCheck){
			  this.easyui_outJsonByErrorMsg("请选择脱敏对象");
			  return;
		  }
		  
		  Users user = (Users) this.session.getAttribute("user");
		  scanTask.setLastUpdateDate(new Date());
		  scanTask.setLastUpdatedBy(user.getUserId());
		  if(scanTask.getTabowners()==null){//未选择脱敏对象,设置为""
			  scanTask.setTabowners("");
		  }
		  //更新
		  int num=shellScanService.editScanConfig(scanTask,columnNameAndElementIdStr);
		  if(num!=1){
			  this.easyui_outJsonByErrorMsg("修改失败");
		  }else{
			  this.easyui_outJsonByMsg("修改成功");
		  }
	  }
	  
	  //删除扫描配置
	  @RequestMapping("/delScanConfig")
	  public void delScanConfig(@RequestParam(required=true)String scanTaskId){
		  int num=shellScanService.delScanConfig(scanTaskId);
		  if(num!=1){
			  this.easyui_outJsonByErrorMsg("删除失败");
		  }else{
			  this.easyui_outJsonByMsg("删除成功");
		  }
	  }
	  
	  //查看扫描用户
	  @RequestMapping("/getScanUsersByscanTaskId")
	  public void getScanUsersByscanTaskId(@RequestParam(required=true)String scanTaskId){
		  List<Map<String, String>> lists=shellScanService.getScanUsersByscanTaskId(scanTaskId);
		  if(lists==null){
			  this.easyui_outJsonByErrorMsg("该任务无用户");
			  return;
		  }
		  this.easyui_outJsonList(lists);
	  }
	  
	  //查询扫描结果(分页)
	  @RequestMapping("/getScanConfResult")
	  public void getScanConfResult(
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
		  List<ScanResultsBean> lists=shellScanService.getScanConfResult(scanTaskId,scanResultsBean,sort,order);
		  PageInfo<ScanResultsBean> pi=new PageInfo<ScanResultsBean>(lists);
		  this.easyui_outPageJsonByMsg(pi.getList(), pi.getTotal(), "", "yyyy-MM-dd HH:mm:ss");
	  }
	  
	  //查询扫描结果(不分页)根据表拥有者,表名查询
	  @RequestMapping("/getScanConfResultNoPage")
	  public void getScanConfResultNoPage(@RequestParam(required=true)String scanTaskId,
			  			@ModelAttribute("scanResultsBean")ScanResultsBean scanResultsBean){
		  List<ScanResultsBean> lists=shellScanService.getScanConfResultNoPage(scanTaskId,scanResultsBean);
		  this.easyui_outJsonList(lists);
	  }
	  
	  //查询扫描结果(不分页查询去重的表名,表拥有者)
	  @RequestMapping("/getScanConfResultByTaskId")
	  public void getScanConfResultByTaskId(@RequestParam(required=true)String scanTaskId){
		  List<ScanResults> list = shellScanService.getScanResults(scanTaskId);
		  this.easyui_outJsonList(list);
	  }
	  
	  //删除及批量删除扫描结果
	  @RequestMapping("/delScanResults")
	  public void delScanResults(@RequestParam(required=true)String ids){
		  int num=shellScanService.delScanResults(ids);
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
			  				@RequestParam(required=true)String colName){
		  DbLink dl = shellScanService.getColumnSample(sourceTargetId, owner, tableName, colName);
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
		  DbLink dl = shellScanService.getTableSample(sourceTargetId,owner,tableName,scanTaskId);
		  if("01".equalsIgnoreCase(dl.getCode())){
			  this.easyui_outJsonByErrorMsg(dl.getMessage());
			  return;
		  }else{
			  this.easyui_outPageJsonByMsg(dl.getList(), dl.getList().size(), "", "");
			  return;
		  }
	  }
	  
	  //根据模板id查询敏感信息id和敏感信息名称
	  @RequestMapping("/getElementsByTemplateId")
	  public void getElementsByTemplateId(@RequestParam(required=true)String templateId){
		  List<Map<String, String>> lists=shellScanService.getElementsByTemplateId(templateId);
		  this.easyui_outJsonList(lists);
	  }
	  
	  //根据模板id,敏感信息id查询脱敏算法
	  @RequestMapping("getSecurityRuleIdByElementId")
	  public void getSecurityRuleIdByElementId(@RequestParam(required=true)String templateId,
			  								   @RequestParam(required=true)String elementId){
		  Map<String,String> map=shellScanService.getSecurityRuleIdByElementId(templateId,elementId);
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
		  int num=shellScanService.updateScanResult(scanResults);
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
		  int num=shellScanService.updateScanResultBySample(scanResults,templateId);
		  if(num==1){
			  this.easyui_outJsonByMsg("修改成功");
		  }else{
			  this.easyui_outJsonByErrorMsg("修改失败");
		  }
	  }
	  
	  @RequestMapping("/saveTableSampleEdit")
	  public void saveTableSampleEdit(ScanResultsList scanResultsList,String templateId){
		  //更新扫描结果状态
		  int num=shellScanService.saveTableSampleEdit(scanResultsList,templateId);
		  if(num>0){
			  this.easyui_outJsonByMsg("更新成功");
		  }else if(num==0){}else{
			  this.easyui_outJsonByErrorMsg("更新失败");
		  }
	  }
	  
	  //根据扫描任务id查询是否存在脱敏任务
	  @RequestMapping("/getTaskByscanTaskId")
	  public void getTaskByscanTaskId(@RequestParam(required=true)String scanTaskId){
		  Map<String,Integer> map=shellScanService.getTaskByscanTaskId(scanTaskId);
		  this.easyui_outJson(map);
	  }
	  
	  @RequestMapping("/scan")
	  public void startScan( @RequestParam(required=true,defaultValue="") String id,
			  				 @RequestParam(required=true,defaultValue="") String scanTaskId,
			  				 @RequestParam(required=true,defaultValue="") String operate){
		  logger.info("扫描开始！！");
		  /*
		   * 任务：：：
		   * SOURCE_TARGET_ID     varchar(64) not null comment '数据源ID',
		   TEMPLATE_ID          varchar(64) not null comment '模版ID',
		   CONFIG_WAY           int not null comment '配置方式：1自动扫描；2手动配置',
		   SCAN_WAY             int not null default 1 comment '扫描方式1:全量；2:增量。',
		   SCAN_TYPE            int not null comment '扫描类型：1:数据库；2:文件',
		    START_DATE           datetime comment '开始时间',
   			END_DATE             datetime comment '结束时间',
   		SUM_TOTAL            int comment '总的数量【表数量或文件数量】',
   		COMPLETE_TOTAL       int comment '完成的数量【表数量或文件数量】',
   		TABOWNERS            varchar(1024) comment '通过，分割',
   		SCAN_COUNT           int comment '扫描数',
   		SCAN_NUMBER          int comment '扫描匹配数--数据库数量大于扫描数的情况下使用。',
   		SCAN_NO              varchar(64) comment '扫描编号',
   		SCAN_RATE            int comment '扫描匹配率--只有在数据库数量小于扫描数的情况下使用。',
		   */
		ShellUsersController usersController = new ShellUsersController();		
		Users user = usersController.login();
		  
		String realPath = request.getSession().getServletContext().getRealPath(
		"");
		
		  Map<String,Object>  retMap = shellScanService.goScan(operate, user, scanTaskId, realPath);
		  
		  String retCode = (String)retMap.get("retCode");
		  String retMessage = (String)retMap.get("retMessage");
		  
		  if(retCode.equals("0000")){
			  logger.info("扫描任务启动成功！！！"+("retCode="+retCode+"retMessage="+retMessage));
		  }else{
			  logger.info("扫描任务启动失败！！！"+("retCode="+retCode+"retMessage="+retMessage));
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
  
		ScanTask task=shellScanService.selectByPrimaryKey(scanTaskId);
			 if(null!=task){
				 TaskMsg msg = ScanTaskManager.stopTask(task);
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

		ScanTask task=shellScanService.selectByPrimaryKey(scanTaskId);
			 if(null!=task){
				 TaskMsg msg = ScanTaskManager.pauseTask(task);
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
	@RequestMapping("/restartTask")
	  public void restartTask( @RequestParam(required=true,defaultValue="") String id,
			  				   @RequestParam(required=true,defaultValue="") String scanTaskId) {
		Users user = (Users)session.getAttribute("user");
		  
		if(null == user){
			logger.info("session失效，请去登录！！！");
			return;
		}
		
		String realPath = request.getSession().getServletContext().getRealPath(
		"");
		
		Map retMap = shellScanService.restartTask(user,scanTaskId,realPath);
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
		 JSONObject json = shellScanService.lookStatus(scanTaskId);
		 this.easyui_outJson(json);
	 }
	 /**
	  * 拼装数据用于扫描配置的字段匹配的回显
	  * @param scanTaskId
	  */
	 @RequestMapping("getScanedColumnAndTemplate")
	 public void getScanedColumnAndTemplate(String scanTaskId,String templateId){
		 JSONObject json = shellScanService.getScanedColumnAndTemplate(scanTaskId,templateId);
		 this.easyui_outJson(json);
	 }
	 /**
	  * 获取源
	  */
	 @RequestMapping("getOldSourceList")
	 public void getOldSourceList(HttpServletResponse resp){
		  //获取当前登录用户
		  Users user = (Users) this.session.getAttribute("user");
		  List<Map<String,String>> lists=shellScanService.getOldSourceList(user.getUserId());
		  this.easyui_outJsonList(lists);
	 }	 
	 /**
	  * 获取KB
	  */
	 @RequestMapping("getKB")
	 public void getKB(HttpServletResponse resp){
		  List<Map<String,String>> lists=shellScanService.getKB();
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
			  boolean flag = false;
			  Users user = super.getLoginUser();
			  

			  temple.moveElementSearchDetails(req);//从老系统迁移脱敏算法

			  

			  temple.moveSecurityRules(req);//迁移老系统敏感信息(正则表达式)

			  

			  String templateId = temple.creatTemplate(user.getUserId());

			  boolean flag1 = scanServiceImpl.oldToNew(sourceId, templateId, kbId, user.getUserId());
			  flag = true;

			  if(!flag1){
				  this.easyui_outJsonByErrorMsg("插入扫描配置和扫描结果出错");
				  return;
			  }
			  if(flag && flag1){
				  this.easyui_outJsonByMsg("添加系统配置成功");
			  }else{
				  this.easyui_outJsonByErrorMsg("添加系统配置失败");
			  }
		} catch (Exception e) {
			this.easyui_outJsonByErrorMsg("添加系统配置失败");
			e.printStackTrace();
		}
		  
	  }	 
	  
	//查看文件是否存在
	  @RequestMapping("isFileExist")
	  public void isFileExist(String sourceId){
			boolean flag=shellScanService.isFileExist(sourceId);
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
		  List<String> scanTables= shellScanService.queryScanTables(scanTaskId);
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
		  List<ScanResultConfErrorInfBean> lists=shellScanService.getScanConfErrorInfoResult(scanTaskId,scanResultConfErrorInfBean,sort,order);
		  PageInfo<ScanResultConfErrorInfBean> pi=new PageInfo<ScanResultConfErrorInfBean>(lists);
		  this.easyui_outPageJsonByMsg(pi.getList(), pi.getTotal(), "", "yyyy-MM-dd HH:mm:ss");
	  }
	  
	  //根据扫描结果id得到敏感信息百分比
	  @RequestMapping("/getPercentByScanResultsId")
	  public void getPercentByScanResultsId(@RequestParam(required=true)String scanResultsId){
		  List<ScanResultsDetail> lists=shellScanService.getPercentByScanResultsId(scanResultsId);
		  this.easyui_outJsonList(lists);
	  }
	  //171030 qsf 修改扫描配置状态
	  @RequestMapping("modStatus")
	  public void updateScanStatusByScanTaskId(@RequestParam(required=true,defaultValue="")String scanTaskId,@RequestParam(required=true,defaultValue="")String status){
		 int flag= shellScanService.updateScanStatusByScanTaskId(scanTaskId,status);
		  if(flag>0){
			   this.easyui_outJsonByMsg("状态修改成功!");
			}else{
				this.easyui_outJsonByErrorMsg("状态修改失败!");
			}
	  }
	  
	  public static void addScanTask(String scanTaskName,Map<String,String> resultMap,Users user){
		  
		  String scan_name =scanTaskName;
		  //System.out.println("创建扫描任务["+scan_name+"]开始!");
		  logger.info("创建扫描任务["+scan_name+"]开始!");
		  String SOURCE_NAME = null;//数据源名称
		  String TEMPLATE_NAME = null;//模板名称
		  String SCAN_WAY = null;//扫描类型  1:全量；2:增量
		  String SCAN_COUNT_RATE_DATA = null;//匹配方式数据   SCAN_NUMBER 扫描匹配数 SCAN_RATE扫描匹配率
		  String THREAD_COUNT = null;//并行线程数
		  String FILE_URL = null;//扫描的文件路径
		  String SCAN_MODE = null;//扫描方式 :ATTRIBUTE1扫描方式:按用户扫描 1 ;按表扫描 2 ;按导入信息扫描 3;
		  String TABOWNERS = null;//表用户信息通过，分割
		  String SCANNAMEWF = null;//##匹配类型0全表  1数据量
		  String MATENAMEWF = null ;//##匹配方式:0匹配数  1匹配率
		  String SCAN_COUNT= null ;//##扫描数据量
		  ScanTask scanTask = new ScanTask();
		  String columnNameAndElementIdStr = "";//
		  
		  String scanResultsdata = "";//按 表扫描数据
		  MultipartFile file = null;//按导入扫描的文件
		  
		  ShellScanController ScanController = new ShellScanController();
		  
		  //scanTask.getScanTaskName(), scanTask.getSourceTargetId()
		  
		   SOURCE_NAME = resultMap.get("SOURCE_NAME");//数据源名称
		   if(null == SOURCE_NAME || "".equals(SOURCE_NAME.trim())){
			   logger.error("数据源名称为空! scanInfo.properties SOURCE_NAME为空!");
				  return ;
		   }
		   SourceTargetDefMapper sourceTargetDefMapper = (SourceTargetDefMapper) SpringUtil.getBean("sourceTargetDefMapper");
		   SourceTargetDef sourceTargetDef =  sourceTargetDefMapper.selectSourceTargetByName(user.getUserId(), "SOURCE", SOURCE_NAME, null); 
			  if(null == sourceTargetDef){
				  logger.error("获取源信息为空!!:"+SOURCE_NAME);
				  return;
			  }
		   
		   
		   TEMPLATE_NAME = resultMap.get("TEMPLATE_NAME");//模板名称
		   if(null == TEMPLATE_NAME || "".equals(TEMPLATE_NAME.trim())){
			   logger.error("模板名称为空! scanInfo.properties TEMPLATE_NAME为空!");
				  return ;
		   }
		   SCAN_WAY = resultMap.get("SCAN_WAY");//扫描类型  1:全量；2:增量
		   
		   if(null == SCAN_WAY || "".equals(SCAN_WAY.trim())){
			   logger.error("扫描类型为空! scanInfo.properties SCAN_WAY为空!");
				  return ;
		   }
		   
		 //  BUSINESS_TYPE = (String)resultMap.get("BUSINESS_TYPE");//匹配方式1部分数据匹配数;2通过列名全匹配扫描;3通过列名模糊匹配扫描;4,全表匹配数;5全表匹配率;6部分数据匹配率;7按字段注释信息匹配
		  
			 
		 SCANNAMEWF = resultMap.get("SCANNAMEWF");;//##匹配类型0全表  1数据量
		 if(null == SCANNAMEWF || "".equals(SCANNAMEWF.trim())){
			  // System.out.println("匹配类型为空! scanInfo.properties SCANNAMEWF为空!");
			   logger.error("匹配类型为空! scanInfo.properties SCANNAMEWF为空!");
				  return ;
		   }
			  
		 MATENAMEWF = resultMap.get("MATENAMEWF"); ;//##匹配方式:0匹配数  1匹配率
		 
		 if(null == MATENAMEWF || "".equals(MATENAMEWF.trim())){
			 //  System.out.println("匹配方式为空! scanInfo.properties MATENAMEWF为空!");  
			   logger.error("匹配方式为空! scanInfo.properties MATENAMEWF为空!");
				  return ;
		   }
			 
		   SCAN_COUNT_RATE_DATA = resultMap.get("SCAN_COUNT_RATE_DATA");//匹配方式数据   SCAN_NUMBER 扫描匹配数 SCAN_RATE扫描匹配率
		   if(null == SCAN_COUNT_RATE_DATA || "".equals(SCAN_COUNT_RATE_DATA.trim())){
			  // System.out.println("匹配方式数据为空! scanInfo.properties SCAN_COUNT_RATE_DATA为空!"); 
			   logger.error("匹配方式数据为空! scanInfo.properties SCAN_COUNT_RATE_DATA为空!");
				  return ;
		   }
		   
		   THREAD_COUNT = resultMap.get("THREAD_COUNT");//并行线程数
		   
		   if(null == THREAD_COUNT || "".equals(THREAD_COUNT.trim())){
			   logger.error("并行线程数为空! scanInfo.properties THREAD_COUNT为空!");
				  return ;
		   }
		   
		   SCAN_MODE = resultMap.get("SCAN_MODE");//扫描方式:按用户扫描 1 ;按表扫描 2 ;按导入信息扫描 3;
		   
		   if(null == SCAN_MODE || "".equals(SCAN_MODE.trim())){
			   logger.error("扫描方式为空! scanInfo.properties SCAN_MODE为空!");
				  return ;
		   }
		   
		   FILE_URL = resultMap.get("FILE_URL");//扫描的文件路径
		   
		   if( "3".equals(SCAN_MODE) && (null == FILE_URL || "".equals(FILE_URL.trim()))  ){
			   logger.error("扫描的文件路径为空! scanInfo.properties FILE_URL为空!");
				  return ;
		   }
		   TABOWNERS = resultMap.get("TABOWNERS");//表用户信息通过，分割
		   if("DB".equals(sourceTargetDef.getMediaType())){
			   if( "1".equals(SCAN_MODE) && (null == TABOWNERS || "".equals(TABOWNERS.trim()))  ){
					   logger.error("表用户为空! scanInfo.properties TABOWNERS为空!");
						  return ;
				   }
		   }
		  
		   SCANNAMEWF = resultMap.get("SCANNAMEWF");//##匹配类型0全表  1数据量
		   
		   if(null == SCANNAMEWF || "".equals(SCANNAMEWF.trim())){
			   logger.error("匹配类型为空! scanInfo.properties SCANNAMEWF为空!");
				  return ;
		   }
		   
			  
		   MATENAMEWF = resultMap.get("MATENAMEWF"); ;//##匹配方式:0匹配数  1匹配率
			 
		   if(null == MATENAMEWF || "".equals(MATENAMEWF.trim())){
			   logger.error("匹配方式为空! scanInfo.properties MATENAMEWF为空!");
				  return ;
		   }

		   MultipartFile multipartFile = null;
		   
		   if(null!= SCAN_MODE && "3".equals(SCAN_MODE)){
				   File file1 = new File(FILE_URL);
				   FileInputStream input = null;
				  
				try {
					input = new FileInputStream(file1);
				} catch (FileNotFoundException e1) {
					// TODO Auto-generated catch block
					 logger.error("读取文件异常: "+e1.getMessage());
					e1.printStackTrace();
				}
				 try {
					 multipartFile = new MockMultipartFile("file",file1.getName(), "text/plain", IOUtils.toByteArray(input));
				} catch (IOException e1) {
					// TODO Auto-generated catch block
					logger.error("读取文件异常: "+e1.getMessage());
					e1.printStackTrace();
				}
		   }
		   
		 /*  try {
			   TEMPLATE_NAME = new String(TEMPLATE_NAME.getBytes("iso8859-1"),"GBK");
			//System.out.println("TEMPLATE_NAME=:"+(new String(TEMPLATE_NAME.getBytes("iso8859-1"),"GBK")));
		} catch (UnsupportedEncodingException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}*/
		  
		   logger.info("SOURCE_NAME=:"+SOURCE_NAME+"|TEMPLATE_NAME=:"+TEMPLATE_NAME+"|SCAN_WAYE=:"+SCAN_WAY);
		
		  ScanTemplateMapper scanTemplateMapper = (ScanTemplateMapper) SpringUtil.getBean("scanTemplateMapper");
		  
		  List<ScanTemplate> scanTemplateList = scanTemplateMapper.queryByTemplateName(TEMPLATE_NAME);
		  
		  if(null == scanTemplateList || scanTemplateList.size()<=0){
			  logger.error("获取模板为空!!:"+TEMPLATE_NAME);
			  return;
		  }
		
		  
		  scanTask.setScanTaskName(scan_name);
		  scanTask.setSourceTargetId(sourceTargetDef.getSourceTargetId());
		  scanTask.setTabowners(TABOWNERS);
		//匹配方式1部分数据匹配数;2通过列名全匹配扫描;3通过列名模糊匹配扫描;4,全表匹配数;5全表匹配率;6部分数据匹配率;7按字段注释信息匹配
		  scanTask.setBusinessType(1);
		  
		 scanTask.setScanNameWf(Integer.parseInt(SCANNAMEWF));
		 scanTask.setMateNameWf(Integer.parseInt(MATENAMEWF));
		  scanTask.setScanWay(Integer.parseInt(SCANNAMEWF));//getScanNameWf  //0全表  1数据量
		//  scanTask.setScanNameWf(1);
		 // scanTask.setMateNameWf(0);
		  scanTask.setTemplateId(scanTemplateList.get(0).getTemplateId());
		  scanTask.setCreatedBy(user.getUserId());
		  scanTask.setConfigWay(1);
		  scanTask.setThreadCount(Integer.parseInt(THREAD_COUNT));
		  
		  if("0".equals(MATENAMEWF)){//匹配方式1部分数据匹配数
			  scanTask.setScanNumber(Integer.parseInt(SCAN_COUNT_RATE_DATA));
		  }else if("1".equals(MATENAMEWF)){//匹配方式6部分数据匹配率
			  scanTask.setScanRate(Integer.parseInt(SCAN_COUNT_RATE_DATA));//'扫描匹配率
		  }
		 
		  SCAN_COUNT = resultMap.get("SCAN_COUNT");//##扫描数据量
		  
		  if(null == SCAN_COUNT || "".equals(SCAN_COUNT.trim())){
			   logger.error("扫描数据量为空! scanInfo.properties SCAN_COUNT为空!");
				  return ;
		   }
		  
		  
		  scanTask.setScanCount(Integer.parseInt(SCAN_COUNT));
		  
		  scanTask.setAttribute1(SCAN_MODE);
		 
		//  scanTask.getScanNameWf();//0全表  1数据量
		//  int mateNameWf = scanTask.getMateNameWf();//0匹配数  1匹配率
		  //scanTask.getBusinessType();
		  //getTabowners
		//  ScanTaskMapper  scanTaskMapper = (ScanTaskMapper) SpringUtil.getBean("scanTaskMapper");
			
		//	List<ScanTaskBean> list = scanTaskMapper.queryAllTaskInfo("f986124a09284393a5fdbeb06b5d121d");
			
		//	List<Map<String,String>>  map_list = scanTaskMapper.queryTaskName();
			
		//	for(Map map :map_list){ 
		//		System.out.println(">>>scanTaskName()==:"+map.get("scanTaskName"));
		//		System.out.println(">>>SCANTASKNAME()==:"+map.get("SCANTASKNAME"));
		//	}
		  ScanController.addScanConfig( scanTask, columnNameAndElementIdStr, scanResultsdata, multipartFile);
		  /*//  ApplicationContext factory=new ClassPathXmlApplicationContext("appcontext.xml");
		 // addScanConfig(ScanTask scanTask,String columnNameAndElementIdStr,String scanResultsdata,@RequestParam(value = "uploadFile", required = false) MultipartFile file)
		*/
	  
	  }
	  
	  public static void main(String[] arg){
		  
		//  arg = new String[1];
		//  arg[0]="aa";
		  
		  logger.info("添加扫描配置");
			  if(null == arg || arg.length<=0){
				 // System.out.println("添加扫描配置参数异常!!");
				  logger.error("添加扫描配置参数异常!!");
				  return;
			  }
		  
		ApplicationContext factory=new ClassPathXmlApplicationContext(new String[]{"spring-mybatis.xml"}); //,"mybatis-config.xml","mybatis-config_test.xml"
			  
		  ShellUsersController usersController = new ShellUsersController();
		  
		  Users user = usersController.login();

		  if(null == user){
			  System.out.println("登陆失败请重新登陆!");
			  return;
		  }
			  
		  String scanTaskName = arg[0];
		  Map resultMap = new HashMap();
		  
		  
		  
		 // String[] properyies = {"D:/yuw_work/Workspaces3/hdm_20170321/WebRoot/WEB-INF/classes/properties/scanInfo.properties",
		  String[] properyies = {"./properties/scanInfo.properties",
				  "SOURCE_NAME","TEMPLATE_NAME","SCAN_WAY","SCANNAMEWF",
				  "MATENAMEWF","SCAN_COUNT_RATE_DATA",
				  "THREAD_COUNT","SCAN_MODE","TABOWNERS","FILE_URL","SCAN_COUNT"};
		  
		  try {
			  PropertyUtils propertyUtils = new PropertyUtils();
			  
			  resultMap =	propertyUtils.readResults(properyies);
		} catch (Exception e) {
			// TODO Auto-generated catch block
			 logger.error("读取配置文件异常!!"+e.getMessage());
			e.printStackTrace();
			return;
		}
		  
		  addScanTask(scanTaskName,resultMap,user);
	  }
	  
/*	  private Map queryUser(String userInfoPro){
		  Properties localProperties = null;
		  String username = null;
		  String password = null;
		  Map map = null;
		  try{
			 
			  
			  localProperties = new Properties();
			  
					localProperties.load(new FileInputStream(userInfoPro));
					
					username = localProperties.getProperty("username");
					password = localProperties.getProperty("password");
		  }catch(Exception e){
			  
		  }
		  
		  return map;
		  
	  }
	  */
	  
}
