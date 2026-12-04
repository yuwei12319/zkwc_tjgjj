package com.zhhr.controller.task;

import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.Map;

import javax.annotation.Resource;
import org.apache.commons.io.FileUtils;
import org.apache.log4j.Logger;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.zhhr.controller.BaseController;
import com.zhhr.entity.PortWoInfo;
import com.zhhr.entity.Users;
import com.zhhr.service.PortInfoService;
import com.zhhr.util.DictUtil;
import com.zhhr.util.LoginSecurityValiUtil;
//import com.zhhr.util.MsQueryUtil;
import com.zhhr.util.ParamUtil;
import com.zhhr.vo.PortWoTaskBean;
import com.zhhr.vo.PortWoInfoBean;

/**
 * @author Administrator
 *
 */
@Controller 
@RequestMapping("/portinfo/portinfo")
public class PortInfoController extends BaseController{

	private static Logger logger = Logger.getLogger(PortInfoController.class);  
	
	private static final long serialVersionUID = -1865136073382067029L;
	
	@Resource
	private PortInfoService protInfoService;
	
	/**
	 * 民生--工单信息录入
	 * @param page--页数
	 * @param rows--行数
	 * @param applyName--配置名称
	 * @param sOrtName
	 * @param status--状态
	 * @param enforceStartDate--开始日期
	 * @param enforceEndDate--结束日期
	 * @param taskType
	 */
	@RequestMapping("/getBaseInfoPage")
	public void getBaseInfoPage(
			@RequestParam(required = true, defaultValue = "1") Integer page,
			@RequestParam(required = true, defaultValue = "10") Integer rows,
			@RequestParam(required = true, defaultValue = "") String woNo,
			@RequestParam(required = true, defaultValue = "") String woStatus,
			@RequestParam(required = true, defaultValue = "") String applyPerson,
			@RequestParam(required = true, defaultValue = "") String dataExpPerson,
			@RequestParam(required = true, defaultValue = "") String dealPerson,
			@RequestParam(required = true, defaultValue = "") String saveDate,
			@RequestParam(required = true, defaultValue = "") String sendDate) {
		
		String sort = (request.getParameter("sort") == null) ? "UPDATE_TIME"
				: request.getParameter("sort");
		sort = LoginSecurityValiUtil.getXmlNameMs(sort);
		String order = (request.getParameter("order") == null) ? "DESC"
				: request.getParameter("order");
		// /////////////////////////////////////////////////
		PageHelper.startPage(page, rows);
		Users user = super.getLoginUser();
		PageInfo<PortWoInfoBean> pi = protInfoService.getImportBaseInfoPage(woNo,woStatus,applyPerson,dataExpPerson,
				dealPerson,saveDate,sendDate,sort,order,user);
		this.easyui_outPageJsonByMsg(pi.getList(), pi.getTotal(), "",
				"yyyy-MM-dd HH:mm:ss");
	}
	/**
	 * 中体彩--同步工单信息
	 * @param page---页数
	 * @param rows---行数
	 * @param condition2---条件
	 */
	@RequestMapping("/copyWoMessage")
	public void copyWoMessage(@RequestParam(required = true, defaultValue = "1") Integer page,
			@RequestParam(required = true, defaultValue = "10") Integer rows,
			@RequestParam(required = true, defaultValue = "") String condition2) {
		Users user = super.getLoginUser();
		String messages = "";
		if("ADMIN".equals(user.getUserLogin())||condition2.equals(user.getUserLogin())){
			String message = protInfoService.copyWoMessage(user,condition2); 
			
			if("0".equals(message)){
				messages = "同步工单信息成功！";
			}else{
				messages = message;
			}
		}else{
			messages = "非ADMIN用户无权限同步其他账户工单！";
		}
		
		// /////////////////////////////////////////////////
        String sort = (request.getParameter("sort") == null) ? "UPDATE_TIME"
				: request.getParameter("sort");
		sort = LoginSecurityValiUtil.getXmlNameMs(sort);
		String order = (request.getParameter("order") == null) ? "DESC"
				: request.getParameter("order");
		////////////////////////////////////////////////////////
		PageHelper.startPage(page, rows);
		
		PageInfo<PortWoInfoBean> pi = protInfoService.getImportBaseInfoPage(condition2,sort,order,user);
		this.easyui_outPageJsonByMsg(pi.getList(), pi.getTotal(), messages,
				"yyyy-MM-dd HH:mm:ss");
	}
	
	
	/**
	 * 
	 * @param page
	 * @param rows
	 * @param condition2
	 * @param woId
	 */
	@RequestMapping("/makeSureWoMessage")
	public void makeSureWoMessage(@RequestParam(required = true, defaultValue = "1") Integer page,
			@RequestParam(required = true, defaultValue = "10") Integer rows,
			@RequestParam(required = true, defaultValue = "") String condition2,
			@RequestParam(required = true, defaultValue = "") String woId) {
		
		Users user = super.getLoginUser();
		
		List<PortWoInfo> plist = protInfoService.getImportWoInfoById(woId); 
		PortWoInfo pw = null;
		if(plist.size()>0){
			pw = plist.get(0);
		}
		String message = protInfoService.makeSFWoMessage(pw,"0");
		
		String messages = "";
		if("0".equals(message)){
			messages = "用户:"+user.getUserName()+"工单任务:"+pw.getWoNo()+"确认信息结果：成功";
		}else{
			messages = message;
		}
		// /////////////////////////////////////////////////
        String sort = (request.getParameter("sort") == null) ? "UPDATE_TIME"
				: request.getParameter("sort");
		sort = LoginSecurityValiUtil.getXmlNameMs(sort);
		String order = (request.getParameter("order") == null) ? "DESC"
				: request.getParameter("order");
		////////////////////////////////////////////////////////
		PageHelper.startPage(page, rows);
		
		PageInfo<PortWoInfoBean> pi = protInfoService.getImportBaseInfoPage(condition2,sort,order,user);
		this.easyui_outPageJsonByMsg(pi.getList(), pi.getTotal(), messages,
				"yyyy-MM-dd HH:mm:ss");
	}
	/**
	 * 
	 * @param page
	 * @param rows
	 * @param condition2
	 */
	@RequestMapping("/makeFalseWoMessage")
	public void makeFalseWoMessage(@RequestParam(required = true, defaultValue = "1") Integer page,
			@RequestParam(required = true, defaultValue = "10") Integer rows,
			@RequestParam(required = true, defaultValue = "") String condition2,
			@RequestParam(required = true, defaultValue = "") String woId) {
		Users user = super.getLoginUser();
		
		List<PortWoInfo> plist = protInfoService.getImportWoInfoById(woId); 
		PortWoInfo pw = null;
		if(plist.size()>0){
			pw = plist.get(0);
		}
		String message = protInfoService.makeSFWoMessage(pw,"1");
		
		String messages = "";
		if("0".equals(message)){
			messages = "同步工单信息成功！";
		}else{
			messages = message;
		}
		// /////////////////////////////////////////////////
        String sort = (request.getParameter("sort") == null) ? "UPDATE_TIME"
				: request.getParameter("sort");
		sort = LoginSecurityValiUtil.getXmlNameMs(sort);
		String order = (request.getParameter("order") == null) ? "DESC"
				: request.getParameter("order");
		////////////////////////////////////////////////////////
		PageHelper.startPage(page, rows);
		
		PageInfo<PortWoInfoBean> pi = protInfoService.getImportBaseInfoPage(condition2,sort,order,user);
		this.easyui_outPageJsonByMsg(pi.getList(), pi.getTotal(), messages,
				"yyyy-MM-dd HH:mm:ss");
	}
	/**
	 * 民生--发送工单信息
	 * @param woId---工单号
	 */
	@RequestMapping("/sendWoMessage")
	public void sendWoMessage(
			@RequestParam(required = true, defaultValue = "") String woId) {
		String messages = "";
		try{
			Users user = super.getLoginUser();
			if(woId!=null&&!"".equals(woId.trim())){
				woId = woId.trim();
				String message = protInfoService.sendWoMessage(user,woId);
				if("0".equals(message)){
					messages = "工单信息已成功发送！";
				}else{
					messages = message;
				}
			}else{
				logger.error("发送工单号为空！");
				messages = "发送工单号为空！";
			}
		}catch(Exception e){
			logger.error(e);
			messages = "工单信息发送异常！";
		} 
		// /////////////////////////////////////////////////
		this.easyui_outPageJsonByMsg(null, 0, messages,
				"yyyy-MM-dd HH:mm:ss");
	}
	/**
	 * 
	 * @param page
	 * @param rows
	 */
	@RequestMapping("/getSearchBaseInfoPage")
	public void getSearchBaseInfoPage(@RequestParam(required = true, defaultValue = "1") Integer page,
			@RequestParam(required = true, defaultValue = "10") Integer rows,
			@RequestParam(required = true, defaultValue = "") String condition2) {
		
		Users user = super.getLoginUser();
		String sort = (request.getParameter("sort") == null) ? "UPDATE_TIME"
				: request.getParameter("sort");
		sort = LoginSecurityValiUtil.getXmlNameMs(sort);
		String order = (request.getParameter("order") == null) ? "DESC"
				: request.getParameter("order");
//		Users user = super.getLoginUser();
		// /////////////////////////////////////////////////

		PageHelper.startPage(page, rows);
		
		PageInfo<PortWoInfoBean> pi = protInfoService.getImportBaseInfoPage(condition2,sort,order,user);
		this.easyui_outPageJsonByMsg(pi.getList(), pi.getTotal(), "",
				"yyyy-MM-dd HH:mm:ss");
	}
	/**
	 * 民生--工单详细信息显示
	 * @param taskName
	 * @param sOrtName
	 * @param status
	 * @param enforceStartDate
	 * @param enforceEndDate
	 * @param taskType
	 * @param sOrt
	 */
	@RequestMapping("/getBaseInfo")
	public void getBaseInfo(@RequestParam(required = true, defaultValue = "") String woNo,
			@RequestParam(required = true, defaultValue = "") String woTaskId) {
//		PageHelper.startPage(page, rows);
		
		if(woNo!=null&&!"".equals(woNo.trim())){
			woNo = woNo.trim();
		}
		PageInfo<PortWoInfoBean> pi = protInfoService.getImportBaseInfo(woNo);
		this.easyui_outPageJsonByMsg(pi.getList(), pi.getTotal(), "",
				"yyyy-MM-dd HH:mm:ss");
	}
	/**
	 * 展示工单关联任务信息
	 * @param page
	 * @param rows
	 * @param woNo
	 */
	@RequestMapping("/getWoTaskPage")
	public void getWoTaskPage(@RequestParam(required = true, defaultValue = "1") Integer page,
			@RequestParam(required = true, defaultValue = "10") Integer rows,
			@RequestParam(required = true, defaultValue = "") String woNo) {
		
//		String sort = (request.getParameter("sort") == null) ? "LAST_UPDATE_DATE"
//				: request.getParameter("sort");
//		sort = LoginSecurityValiUtil.getXmlName(sort);
//		String order = (request.getParameter("order") == null) ? "DESC"
//				: request.getParameter("order");
		// /////////////////////////////////////////////////

		PageHelper.startPage(page, rows);
//		String applyName = request.getParameter("applyName");

		if(woNo!=null&&!"".equals(woNo.trim())){
			woNo = woNo.trim();
		}
		PageInfo<PortWoTaskBean> pi = protInfoService.getImportWoTaskPage(woNo);
		this.easyui_outPageJsonByMsg(pi.getList(), pi.getTotal(), "",
				"yyyy-MM-dd HH:mm:s s");
	}
	
	@RequestMapping("/addPlusTask")
	public void addPlusTask(
			@RequestParam(required = true, defaultValue = "") String[] ids,
			@RequestParam(required = true, defaultValue = "") String woNo){
		String message = "";
		if(woNo!=null&&!"".equals(woNo.trim())){
			woNo = woNo.trim();
		}
		String flag = protInfoService.inputWoTask(ids,woNo);
		//0：成功脱敏+成功导入；1：失败脱敏+失败导入；2：失败脱敏+成功导入；3：成功脱敏+失败导入；4：无此任务
		if("0".equals(flag)){
			message = "所有任务脱敏成功，关联任务成功！";
		}else if("1".equals(flag)){
			message = "有未成功脱敏任务，关联任务失败！";
		}else if("2".equals(flag)){
			message = "有未成功脱敏任务，关联任务成功！";
		}else if("3".equals(flag)){
			message = "所有任务脱敏成功，关联任务成功！";
		}else if("4".equals(flag)){
			message = "关联任务未找到！";
		}else{
			message = "未知错误！";
		}
		this.easyui_outPageJsonByMsg(null, 0, message,
				"yyyy-MM-dd HH:mm:s s");
	}
	/**
	 * 
	 * @param applyNo
	 * @param applyTableId
	 */
	@RequestMapping("/getApplyTable")
	public void getApplyTable(@RequestParam(required = true, defaultValue = "") String applyNo,
			@RequestParam(required = true, defaultValue = "") String applyTableId) {
//		PageHelper.startPage(page, rows);

		if(applyNo!=null&&!"".equals(applyNo.trim())){
			applyNo = applyNo.trim();
		}
		if(applyTableId!=null&&!"".equals(applyTableId.trim())){
			applyTableId = applyTableId.trim();
		}
		PageInfo<PortWoTaskBean> pi = protInfoService.getImportApplyTable(applyNo,applyTableId);
		this.easyui_outPageJsonByMsg(pi.getList(), pi.getTotal(), "",
				"yyyy-MM-dd HH:mm:ss");
	}
	
	
	/**
	 * 
	 * @return
	 * @throws IOException
	 */
	@RequestMapping("downloadonpath")  
    public ResponseEntity<byte[]> downLoadOnPath(@RequestParam(required = true, defaultValue = "") String path) throws IOException {  
    	// 文件模板路径
        File file=new File(path);
        if(file.exists()){
        	logger.info("有");
        }else{
        	logger.info("没有");
        }
        String namestr = file.getName();
        HttpHeaders headers = new HttpHeaders();  
        String fileName=new String(namestr.getBytes("UTF-8"),"iso-8859-1");//为了解决中文名称乱码问题
        headers.setContentDispositionFormData("attachment", fileName); 
        headers.setContentType(MediaType.APPLICATION_OCTET_STREAM); 
        return new ResponseEntity<byte[]>(FileUtils.readFileToByteArray(file),  
                                          headers, HttpStatus.CREATED);  
    }  
  	/**
  	 * 读取脱敏模式
  	 */
  	@RequestMapping("/readDealModel")
  	public void readDealModel(){
  		try {
  			String dealModel = ParamUtil.paramMap.get("SYSTEM_DEAL_MODEL");//脱敏模式
  			this.easyui_outJsonByMsg(dealModel);
  		} catch (Exception e) {	
  			//this.easyui_outJsonByErrorMsg("重读配置失败");
  			e.printStackTrace();
  		}
  	}
  	/**
  	 * 
  	 */
  	@RequestMapping("/getUserMap")
	public void getUserMap(){
		//获取所有用户信息
		Map<String, String> map = protInfoService.getUserMap();
		List<Map<String, String>> list = DictUtil.mapToList(map);
		this.easyui_outJsonList(list);
	}
  	@RequestMapping("/getWoStatusMap")
	public void getWoStatusMap(){
		//获取所有用户信息
		Map<String, String> map = protInfoService.getWoStatusMap();
		List<Map<String, String>> list = DictUtil.mapToList(map);
		this.easyui_outJsonList(list);
	}
  	@RequestMapping("/getApplyPersonMap")
	public void getApplyPersonMap(){
		//获取所有用户信息
		Map<String, String> map = protInfoService.getApplyPersonMap();
		List<Map<String, String>> list = DictUtil.mapToList(map);
		this.easyui_outJsonList(list);
	}
  	@RequestMapping("/getDataExpPersonMap")
	public void getDataExpPersonMap(){
		//获取所有用户信息
		Map<String, String> map = protInfoService.getDataExpPersonMap();
		List<Map<String, String>> list = DictUtil.mapToList(map);
		this.easyui_outJsonList(list);
	}
  	@RequestMapping("/getDealPersonMap")
	public void getDealPersonMap(){
		//获取所有用户信息
		Map<String, String> map = protInfoService.getDealPersonMap();
		List<Map<String, String>> list = DictUtil.mapToList(map);
		this.easyui_outJsonList(list);
	}
  	/**
  	 * 删除工单原关联信息
  	 * @param woNo
  	 */
  	@RequestMapping("/delWoTask")
  	public void delWoTask(@RequestParam(required = true, defaultValue = "") String woNo){
  		String messages = "";
		try{
			if(woNo!=null&&!"".equals(woNo.trim())){
				woNo = woNo.trim();
				String message = protInfoService.delWoTask(woNo);
				if("0".equals(message)){
					messages = "工单关联任务信息已成功删除！";
				}else{
					messages = message;
				}
			}else{
				logger.error("发送工单号为空！");
				messages = "发送工单号为空！";
			}
		}catch(Exception e){
			logger.error(e);
			messages = "工单信息删除异常！";
		} 
		// /////////////////////////////////////////////////
		this.easyui_outPageJsonByMsg(null, 0, messages,
				"yyyy-MM-dd HH:mm:ss");
  	}
}
