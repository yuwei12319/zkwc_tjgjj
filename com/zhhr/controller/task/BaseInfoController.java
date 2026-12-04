package com.zhhr.controller.task;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Resource;
import javax.servlet.ServletContext;
import javax.servlet.http.HttpServletRequest;

import net.sf.json.JSONArray;

import org.apache.commons.io.FileUtils;
import org.apache.log4j.Logger;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;

import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.zhhr.controller.BaseController;
import com.zhhr.controller.conf.ManualConfigController;
import com.zhhr.entity.MsQuery;
import com.zhhr.entity.Users;
import com.zhhr.service.BaseInfoService;
import com.zhhr.service.SourceTargetDefService;
import com.zhhr.service.TableTaskService;
import com.zhhr.service.TaskService;
import com.zhhr.util.LoginSecurityValiUtil;
import com.zhhr.util.MsQueryUtil;
import com.zhhr.util.ParamUtil;
import com.zhhr.vo.ApplyColBean;
import com.zhhr.vo.ApplyTableBean;
import com.zhhr.vo.BaseInfoBean;
import com.zhhr.vo.MsTableColumnTaskBean;
import com.zhhr.vo.MsTableTaskBean;

import plugin.util.*;
/**
 * @author Administrator
 *
 */
@Controller 
@RequestMapping("/baseinfo/baseinfo")
public class BaseInfoController extends BaseController{

	private static Logger logger = Logger.getLogger(BaseInfoController.class);  
	
	private static final long serialVersionUID = -1865136073382067029L;
	
	private ServletContext context;
	
	@Resource
	private TaskService taskService;
	@Resource
	private BaseInfoService baseInfoService;
	@Resource
	private SourceTargetDefService sourceTargetDefService;
	
	@Resource
	private TableTaskService tableTaskService;
	
	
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
			@RequestParam(required = true, defaultValue = "") String condition2) {
		
		String sort = (request.getParameter("sort") == null) ? "UPDATE_TIME"
				: request.getParameter("sort");
		sort = LoginSecurityValiUtil.getXmlNameMs(sort);
		String order = (request.getParameter("order") == null) ? "DESC"
				: request.getParameter("order");
		// /////////////////////////////////////////////////
		PageHelper.startPage(page, rows);
		Users user = super.getLoginUser();
		PageInfo<BaseInfoBean> pi = baseInfoService.getImportBaseInfoPage(condition2,sort,order);
		this.easyui_outPageJsonByMsg(pi.getList(), pi.getTotal(), "",
				"yyyy-MM-dd HH:mm:ss");
	}
	/**
	 * 复合脱敏表信息录入
	 * @param page--页数
	 * @param rows--行数
	 * @param applyName--配置名称
	 * @param sOrtName
	 * @param status--状态
	 * @param enforceStartDate--开始日期
	 * @param enforceEndDate--结束日期
	 * @param taskType
	 */
	@RequestMapping("/getMsTableTaskInfoPage")
	public void getMsTableTaskInfoPage(
			@RequestParam(required = true, defaultValue = "1") Integer page,
			@RequestParam(required = true, defaultValue = "10") Integer rows,
			@RequestParam(required = true, defaultValue = "") String sourceName,
			@RequestParam(required = true, defaultValue = "") String tableOwner,
			@RequestParam(required = true, defaultValue = "") String tableName) {
		
//		String sort = (request.getParameter("sort") == null) ? "UPDATE_TIME"
//				: request.getParameter("sort");
//		sort = LoginSecurityValiUtil.getXmlNameMs(sort);
//		String order = (request.getParameter("order") == null) ? "DESC"
//				: request.getParameter("order");
		// /////////////////////////////////////////////////
		PageHelper.startPage(page, rows);
		Users user = super.getLoginUser();
		PageInfo<MsTableTaskBean> pi = baseInfoService.getImportMsTableTaskInfoPage(sourceName,tableOwner,tableName);
		this.easyui_outPageJsonByMsg(pi.getList(), pi.getTotal(), "",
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
		
		String sort = (request.getParameter("sort") == null) ? "UPDATE_TIME"
				: request.getParameter("sort");
		sort = LoginSecurityValiUtil.getXmlNameMs(sort);
		String order = (request.getParameter("order") == null) ? "DESC"
				: request.getParameter("order");
//		Users user = super.getLoginUser();
		// /////////////////////////////////////////////////

		PageHelper.startPage(page, rows);
		
		PageInfo<BaseInfoBean> pi = baseInfoService.getImportBaseInfoPage(condition2,sort,order);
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
	public void getBaseInfo(@RequestParam(required = true, defaultValue = "") String applyNo,
			@RequestParam(required = true, defaultValue = "") String applyTableId) {
//		PageHelper.startPage(page, rows);
		
		if(applyNo!=null&&!"".equals(applyNo.trim())){
			applyNo = applyNo.trim();
		}
		PageInfo<BaseInfoBean> pi = baseInfoService.getImportBaseInfo(applyNo);
		this.easyui_outPageJsonByMsg(pi.getList(), pi.getTotal(), "",
				"yyyy-MM-dd HH:mm:ss");
	}
	@RequestMapping("/getMsTableTask")
	public void getMsTableTask(@RequestParam(required = true, defaultValue = "") String tableId) {
//		PageHelper.startPage(page, rows);
		
		if(tableId!=null&&!"".equals(tableId.trim())){
			tableId = tableId.trim();
		}
		PageInfo<MsTableTaskBean> pi = baseInfoService.getImportMsTableTask(tableId);
		this.easyui_outPageJsonByMsg(pi.getList(), pi.getTotal(), "",
				"yyyy-MM-dd HH:mm:ss");
	}
	@RequestMapping("/getMsTableColumnTask")
	public void getMsTableColumnTask(@RequestParam(required = true, defaultValue = "1") Integer page,
			@RequestParam(required = true, defaultValue = "10") Integer rows,
			@RequestParam(required = true, defaultValue = "") String tableId) {
		PageHelper.startPage(page, rows);
		
		if(tableId!=null&&!"".equals(tableId.trim())){
			tableId = tableId.trim();
		}
		PageInfo<MsTableColumnTaskBean> pi = baseInfoService.getImportMsTableColumnsTask(tableId);
		this.easyui_outPageJsonByMsg(pi.getList(), pi.getTotal(), "",
				"yyyy-MM-dd HH:mm:ss");
	}
	/**
	 * 
	 * @param page
	 * @param rows
	 * @param applyNo
	 */
	@RequestMapping("/getApplyTablePage")
	public void getApplyTablePage(@RequestParam(required = true, defaultValue = "1") Integer page,
			@RequestParam(required = true, defaultValue = "10") Integer rows,
			@RequestParam(required = true, defaultValue = "") String applyNo) {
		
//		String sort = (request.getParameter("sort") == null) ? "LAST_UPDATE_DATE"
//				: request.getParameter("sort");
//		sort = LoginSecurityValiUtil.getXmlName(sort);
//		String order = (request.getParameter("order") == null) ? "DESC"
//				: request.getParameter("order");
		// /////////////////////////////////////////////////

		PageHelper.startPage(page, rows);
//		String applyName = request.getParameter("applyName");

		if(applyNo!=null&&!"".equals(applyNo.trim())){
			applyNo = applyNo.trim();
		}
		PageInfo<ApplyTableBean> pi = baseInfoService.getImportApplyTablePage(applyNo);
		this.easyui_outPageJsonByMsg(pi.getList(), pi.getTotal(), "",
				"yyyy-MM-dd HH:mm:ss");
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
		PageInfo<ApplyTableBean> pi = baseInfoService.getImportApplyTable(applyNo,applyTableId);
		this.easyui_outPageJsonByMsg(pi.getList(), pi.getTotal(), "",
				"yyyy-MM-dd HH:mm:ss");
	}
	/**
	 * 
	 * @param applyNo
	 * @param applyTableId
	 */
	@RequestMapping("/getApplyColAll")
	public void getApplyColAll(@RequestParam(required = true, defaultValue = "") String applyNo,
			@RequestParam(required = true, defaultValue = "") String applyTableId) {
//		PageHelper.startPage(page, rows);

		if(applyNo!=null&&!"".equals(applyNo.trim())){
			applyNo = applyNo.trim();
		}
		if(applyTableId!=null&&!"".equals(applyTableId.trim())){
			applyTableId = applyTableId.trim();
		}
		PageInfo<ApplyColBean> pi = baseInfoService.getImportApplyColAll(applyNo,applyTableId);
		this.easyui_outPageJsonByMsg(pi.getList(), pi.getTotal(), "",
				"yyyy-MM-dd HH:mm:ss");
	}
	/**
	 * 导入工单脱敏信息Excel表
	 * @param page
	 * @param rows
	 */
	@RequestMapping("/checkandimp")
	public void checkAndImp(@RequestParam(value = "checkandimpFile", required = false)MultipartFile uploadfile){
		
		String separator = "~%huarui%~";
		String msg = "成功";
		Users user = (Users) session.getAttribute("user");
		String[] msgs = new String[]{};
//		if(!"".equalsIgnoreCase(countData.trim()) && null !=countData){//抽取数据
//		msg = taskService.addCountData(taskId,countData);
//		}else{//文件导入
//		msg = taskService.uploadFile(uploadfile,taskId);
//		}
		if(uploadfile==null){
			msg = "请选择文件！！";
		}else{//
			msgs = baseInfoService.checkAndImpExcel(uploadfile,user); 
			msg = msgs[4]+separator+msgs[3];
		}
		if("解析文件成功!".equalsIgnoreCase(msg)){
			this.easyui_outJsonByMsg("文件解析成功!"+separator);
		}else if("导入脱敏信息成功!".equalsIgnoreCase(msg)){
			this.easyui_outJsonByMsg(msg+separator);
		}else{
			this.easyui_outJsonByErrorMsg(msg+separator);
		}
	}
	/**
	 * 导入符合脱敏表Excel表
	 * @param page
	 * @param rows
	 */
	@RequestMapping("/checkandimpmstabletask")
	public void checkAndImpMsTableTask(@RequestParam(value = "checkandimpFile", required = false)MultipartFile uploadfile){
		
		String separator = "~%huarui%~";
		String msg = "成功";
		Users user = (Users) session.getAttribute("user");
		String[] msgs = new String[]{};
//		if(!"".equalsIgnoreCase(countData.trim()) && null !=countData){//抽取数据
//		msg = taskService.addCountData(taskId,countData);
//		}else{//文件导入
//		msg = taskService.uploadFile(uploadfile,taskId);
//		}
		if(uploadfile==null){
			msg = "请选择文件！！";
		}else{//
			msgs = baseInfoService.checkAndImpMsTableTaskExcel(uploadfile,user); 
			msg = msgs[4]+separator+msgs[3];
		}
		if("解析文件成功!".equalsIgnoreCase(msg)){
			this.easyui_outJsonByMsg("文件解析成功!"+separator);
		}else if("导入脱敏信息成功!".equalsIgnoreCase(msg)){
			this.easyui_outJsonByMsg(msg+separator);
		}else{
			this.easyui_outJsonByErrorMsg(msg+separator);
		}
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
    
    
  	@RequestMapping("getcolNameId")
  	public void getcolNameId(){
  		reloadDict();
  		MsQueryUtil mqu = new MsQueryUtil();
  		List<Map<String, String>> list = null;
  		List<Map<String, String>> list1 = new ArrayList<Map<String, String>>();
  		String code = null;
  		//根据父节点code查询子节点数据
  		List<String> maplist = mqu.getParentCodes();
  		for(int i=0;i<maplist.size();i++){
  			code = maplist.get(i);
  			Map<String, String> map = MsQueryUtil.dicParentMap.get(code);
  			list = MsQueryUtil.mapToList(map);
  			for(int j=0;j<list.size();j++){
  				list1.add(list.get(j));
  			}
  		}
  		//响应到客户端
  		this.easyui_outJsonList(list1);
  	}
  	/**
  	 * 
  	 */
  	@RequestMapping("getallQuery")
  	public void getallQuery(){
//  		reloadDict();
  		MsQueryUtil mqu = new MsQueryUtil();
  		Map<String, Map<String, Object>> mapf = new HashMap<String, Map<String, Object>>();
  		MsQuery code = null;
  		//根据父节点code查询子节点数据
  		List<MsQuery> maplist = mqu.getMsQuery();
  		for(int i=0;i<maplist.size();i++){
  			code = maplist.get(i);
  			Map<String, Object> mapz = new HashMap<String, Object>();
  			
  			mapz.put("ID", code.getId());
  			mapz.put("CODE",code.getCode());
  			mapz.put("NAME",code.getName());
  			mapz.put("PARENT_CODE",code.getParentCode());
  			mapz.put("DISP_NAME",code.getDispName());
  			mapz.put("EXPRESSION",code.getExpression());
  			mapz.put("DESCPT",code.getDescpt());
  			mapz.put("ORDERBY",code.getOrderby());
  			mapf.put(code.getCode(), mapz);
  		}
  		//响应到客户端
  		this.easyui_Json(JsonUtil.toJson(mapf));
  	}
  	
  	/**
  	 * 
  	 * @param code
  	 */
  	@RequestMapping("getsignNameId")
  	public void getsignNameId(@RequestParam(required = true, defaultValue = "")String code){
  		reloadDict();
  		//根据父节点code查询子节点数据
  		Map<String, String> map = MsQueryUtil.dicMap.get(code);
  		List<Map<String, String>> list = MsQueryUtil.mapToList(map);
  		
  		this.easyui_outJsonList(list);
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
  	//重读配置
  	@RequestMapping("/reloadDict")
  	public void reloadDict(){
  		try {
  			MsQueryUtil.setList();
  			//this.easyui_outJsonByMsg("重读配置成功");
  		} catch (Exception e) {	
  			//this.easyui_outJsonByErrorMsg("重读配置失败");
  			e.printStackTrace();
  		}
  	}
////		baseInfoService.checkandimp(checkandimpPath);
//		//获取当前登陆用户
//		Users user = (Users) this.session.getAttribute("user");
//		String num = baseInfoService.importExcel(user,uploadfile);
//		String[] split = num.split("&");
//				if(split[0].trim().equals("0")){
//					this.easyui_outJsonByErrorMsg("导入失败");
//				}else if(split[0].trim().equals("1")){
//					this.easyui_outJsonByMsg("导入成功!");
//				}else if(split[0].trim().equals("-1")){
//					this.easyui_outJsonByErrorMsg(split[1]+": 模板不存在!");
//				}else if(split[0].trim().equals("-2")){
//					this.easyui_outJsonByErrorMsg(split[1]+": 数据库连接异常!");
//				}else if(split[0].trim().equals("-3")){
//					this.easyui_outJsonByErrorMsg(split[1]+": 文件路径异常!");
//				}else if(split[0].trim().equals("-4")){
//					this.easyui_outJsonByErrorMsg(split[1]+": 文件源下无数据!");
//				}else if(split[0].trim().equals("-5")){
//					this.easyui_outJsonByErrorMsg(split[1]+",源有不同项!");
//				}else if(split[0].trim().equals("-6")){
//					this.easyui_outJsonByErrorMsg(split[1]+": 源不存在!");
//				}else if(split[0].trim().equals("-7")){
//					this.easyui_outJsonByErrorMsg(split[1]+": 列不存在!");
//				}else if(split[0].trim().equals("-8")){
//					this.easyui_outJsonByErrorMsg("源下用户: "+split[1]+"不存在!");
//				}else if(split[0].trim().equals("-9")){
//					this.easyui_outJsonByErrorMsg(split[1]+": 敏感信息不存在!");
//				}else if(split[0].trim().equals("-10")){
//					this.easyui_outJsonByErrorMsg(split[1]+": 表不存在!");
//				}else if(split[0].trim().equals("-11")){
//					this.easyui_outJsonByErrorMsg(split[1]+": Excel文件中有未填写的单元格!");
//				}else if(split[0].trim().equals("-12")){
//					this.easyui_outJsonByErrorMsg(split[1]+": 未找到敏感信息和模板关联的算法!");
//				}else if(split[0].trim().equals("-13")){
//					this.easyui_outJsonByErrorMsg(" 文件格式不正确!");
//				}else if(split[0].trim().equals("-14")){
//					this.easyui_outJsonByErrorMsg(split[1]+",模板有不同项!");
//				}else{
//					
//					//校验信息
//					//String[] errorMessafe = num.split(";");
//					//this.easyui_outJsonList(errorMessafe);
//					this.easyui_outJsonByErrorMsg(num);
//				}		
//	}
}
