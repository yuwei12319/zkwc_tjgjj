package com.zhhr.controller.sys;

import java.io.*;
import java.lang.ProcessBuilder.Redirect;
import java.net.URLEncoder;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.*;
import java.util.stream.Collectors;

import javax.annotation.Resource;
import javax.servlet.ServletOutputStream;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import com.core.utils.*;
import org.apache.log4j.Logger;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.xssf.usermodel.*;
import org.springframework.stereotype.Controller;
import org.springframework.util.FileCopyUtils;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;

import ch.qos.logback.core.db.dialect.DBUtil;

import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.zhhr.controller.BaseController;
import com.zhhr.entity.ElementSearchDetails;
import com.zhhr.entity.Parameters;
import com.zhhr.entity.Users;
import com.zhhr.service.ElementSearchDetailsService;
import com.zhhr.service.ParametersService;
import com.zhhr.util.ExcelUtil;
import com.zhhr.util.LoginSecurityValiUtil;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.UUIDUtil;
import com.zhhr.vo.ElementRulesRelationBean;
import com.zhhr.vo.ElementSearchDetailsBean;
import com.zhhr.vo.SecurityRegexRelationBean;

@Controller 
@RequestMapping("/sys/parameters")
public class ParametersController  extends BaseController{

	private static Logger logger=Logger.getLogger(ParametersController.class);
	private static final long serialVersionUID = -7511242142761719570L;
	@Resource
	private  ParametersService parametersService;
	@Resource
	private  ElementSearchDetailsService elementSearchDetailsService;
	
	//分页查询系统参数
	@RequestMapping("/getParameterstPage")
	public void getParameterstPage(
			@RequestParam(required=true,defaultValue="1") Integer page,
			@RequestParam(required=true,defaultValue="10") Integer rows,
			@RequestParam(required=false,defaultValue="") String type,
			@RequestParam(required=false,defaultValue="") String search
	){	
		//分页回显
		PageHelper.startPage(page, rows);
		search = search==null?search:search.replace("_","\\_");
		List<Parameters> list = parametersService.getParameterstPage(type,search.trim());
		PageInfo<Parameters> pi = new PageInfo<Parameters>(list);
		
		this.easyui_outPageJsonByMsg(pi.getList(), pi.getTotal(), "", "yyyy-MM-dd HH:mm:ss");
	}
	
	
	//添加系统参数
	@RequestMapping("/addParameter")
	public void addParameter(Parameters parameters){
		//根据参数名查询是否有重复
		int count=parametersService.selectCountByName(parameters.getName());
		if(count>0){
			this.easyui_outJsonByErrorMsg("参数名已存在,请重新输入");
			return;
		}
		//从session获取用户
		Users user = (Users) this.session.getAttribute("user");
		parameters.setParameterId(UUIDUtil.getUUID());
		//根据参数标识查询是否有重复
		int count2=parametersService.selectCountByCode(parameters.getParameterId(),parameters.getCode());
		if(count2>0){
			this.easyui_outJsonByErrorMsg("参数标识已存在,请重新输入");
			return;
		}		
		parameters.setCreatedBy(user.getUserId());//当前用户
		parameters.setCreationDate(new Date());
		parameters.setLastUpdateDate(new Date());
		//插入新系统参数
		int num=parametersService.saveParameter(parameters);
		
		if(num==1){
			ParamUtil.setParam();
			this.easyui_outJsonByMsg("添加成功");
		}else{
			this.easyui_outJsonByErrorMsg("添加失败");
		}
	}
	
	//根据主键回显系统参数
	@RequestMapping("/getParameterByPrimaryKey")
	public void getParameterByPrimaryKey(@RequestParam(required=true,defaultValue="")String parameterId){
		Parameters parameter=parametersService.getParameterByPrimaryKey(parameterId);
		if(parameter!=null){
			this.easyui_outJson(parameter);
		}else{
			this.easyui_outJsonByErrorMsg("没有该记录");
		}
	}
	
	//更新系统参数
	@RequestMapping("/updateByPrimaryKeySelective")
	public void updateByPrimaryKeySelective(Parameters parameter){
		//从session获取用户
		Users user = (Users) this.session.getAttribute("user");
		parameter.setLastUpdatedBy(user.getUserId());
		parameter.setLastUpdateDate(new Date());
		//根据参数标识查询是否有重复
		int count2=parametersService.selectCountByCode(parameter.getParameterId(),parameter.getCode());
		if(count2>0){
			this.easyui_outJsonByErrorMsg("参数标识已存在,请重新输入");
			return;
		}		
		int num=parametersService.updateByPrimaryKeySelective(parameter);
		if(num==1){
			ParamUtil.setParam();
			this.easyui_outJsonByMsg("更新成功");
		}else{
			this.easyui_outJsonByErrorMsg("更新失败");
		}
	}
	
	//删除系统参数
	@RequestMapping("/deleteParameter")
	public void deleteParameter(String ids){
		int num=parametersService.delParameters(ids);
		if(num>0){
			ParamUtil.setParam();
			this.easyui_outJsonByMsg("删除成功");
		}else{
			this.easyui_outJsonByErrorMsg("删除失败");
		}
	}
	
	//重读配置
	@RequestMapping("/reloadParam")
	public void reloadParam(){
		try {
			ParamUtil.setParam();
			this.easyui_outJsonByMsg("重读配置成功");
		} catch (Exception e) {	
			this.easyui_outJsonByErrorMsg("重读配置失败");
			e.printStackTrace();
		}
	}
	//read  qsf 170609  check name
	@RequestMapping("/getRegexparaPage")
	public void getRegexparaPage(
			@RequestParam(required=true,defaultValue="1") Integer page,
			@RequestParam(required=true,defaultValue="10") Integer rows,
			@RequestParam(required=true,defaultValue="") String search
			
	){	
		PageHelper.startPage(page, rows);
		String sort=(request.getParameter("sort")==null)?"LAST_UPDATE_DATE":request.getParameter("sort");
		sort=LoginSecurityValiUtil.getElementSearchDetailsMapperXml(sort);
		 String order=(request.getParameter("order")==null)?"DESC":request.getParameter("order");
		List<ElementSearchDetailsBean> list = parametersService.getRegexparaPage(sort,order,search.trim());
		PageInfo<ElementSearchDetailsBean> pi = new PageInfo<ElementSearchDetailsBean>(list);		
		this.easyui_outPageJsonByMsg(pi.getList(), pi.getTotal(), "", "yyyy-MM-dd HH:mm:ss");
	}
	//create  qsf 170609
	@RequestMapping("/addRegexParameter")
	public void addRegexParameter(ElementSearchDetails elementSearchDetailsbean,@RequestParam("uploadFile")MultipartFile uploadFile){
		int count=parametersService.selectCountByElementName(elementSearchDetailsbean.getElementName());
		if(count>0){
			this.easyui_outJsonByErrorMsg("参数名已存在,请重新输入");
			return;
		}
		Users user = (Users) this.session.getAttribute("user");
		elementSearchDetailsbean.setElementId(UUIDUtil.getUUID());
		elementSearchDetailsbean.setCreatedBy(user.getUserId());
		elementSearchDetailsbean.setCreationDate(new Date());
		elementSearchDetailsbean.setLastUpdateDate(new Date());
		if(!uploadFile.isEmpty()){
			InputStream  in =null;
			try {
			 in = uploadFile.getInputStream();
            String oldName = uploadFile.getOriginalFilename();
            String[] split = oldName.split("\\.");
            //判断是否为.class文件
            String extName = split[1]; 
            if(!(extName.equalsIgnoreCase("class"))){
            	this.easyui_outJsonByErrorMsg("修改失败,上传文件扩展名不支持"+extName+"格式!");
            	return;
             }
            elementSearchDetailsbean.setSearchRuleClassName("com.huarui.scanrule."+split[0]);
            byte[] bytes = FileCopyUtils.copyToByteArray(in);
            elementSearchDetailsbean.setSearchJavaClass(bytes);
			} catch (IOException e) {
			e.printStackTrace();
		}finally {
				if(in!=null)
					try {
						in.close();
					} catch (IOException e) {
						e.printStackTrace();
					}
			}
        }
		int num=parametersService.saveRegexParameter(elementSearchDetailsbean);
		if(num==1){
			this.easyui_outJsonByMsg("添加成功");
		}else{
			this.easyui_outJsonByErrorMsg("添加失败");
		}
	}
	//delete qsf 170609 
	@RequestMapping("/deleteRegexParameter")
	public void deleteRegexParameter(String ids){
		
		if(null!=ids){
			
			String[] split = ids.split(",");
			
			for(String id:split){
				List<Map<String, String>> relationMapList =	elementSearchDetailsService.getRelationByElementId(id);
				
				if(null!=relationMapList && relationMapList.size()>=1){
					this.easyui_outJsonByErrorMsg("删除失败！该敏感信息已被模板引用！");
					return;
				}
			}
		}
		
		int num=parametersService.delRegexParameters(ids);
		if(num>0){
			this.easyui_outJsonByMsg("删除成功");
		}else{
			this.easyui_outJsonByErrorMsg("删除失败");
		}
	}
	//update qsf 170609
	//更新系统参数
	@RequestMapping("/updateByElementId")
	public void updateByElementId(ElementSearchDetails elementSearchDetails,
			@RequestParam("uploadFile")MultipartFile uploadFile
			){
		Users user = (Users) this.session.getAttribute("user");
		elementSearchDetails.setLastUpdatedBy(user.getUserId());
		elementSearchDetails.setLastUpdateDate(new Date());	
		 String extName ="";
		 String oldName = "";
		if(!uploadFile.isEmpty()){
			InputStream  in =null;
			try {
			 in = uploadFile.getInputStream();
			 oldName = uploadFile.getOriginalFilename();
            String[] split = oldName.split("\\.");
            //判断是否为.class文件
             extName = split[1]; 
            if(!(extName.equalsIgnoreCase("class"))){
            	this.easyui_outJsonByErrorMsg("修改失败,上传文件扩展名不支持"+extName+"格式!");
            	return;
             }
            elementSearchDetails.setSearchRuleClassName("com.huarui.scanrule."+split[0]);
            byte[] bytes = FileCopyUtils.copyToByteArray(in);
            elementSearchDetails.setSearchJavaClass(bytes);
			} catch (IOException e) {
			e.printStackTrace();
		}finally {
				if(in!=null)
					try {
						in.close();
					} catch (IOException e) {
						e.printStackTrace();
					}
			}
        }
		int num=parametersService.updateByElementId(elementSearchDetails);
		if(num==1){
			
			String realPath = request.getSession().getServletContext().getRealPath(
			"");
			String interfaceUrl = realPath+"/WEB-INF/classes/com/huarui/scanrule/";//算法接口路径
			
			String retMessage ="更新成功";
			try {
				logger.info("源逻辑扫描算法路径："+interfaceUrl+oldName);
				FileUtils.deleteFile(interfaceUrl+oldName);
			} catch (Exception e) {
				logger.error("删除源"+oldName+"异常！",e);
				retMessage= "删除源"+oldName+"异常！";
				e.printStackTrace();
			}
			
			this.easyui_outJsonByMsg(retMessage);
		}else{
			this.easyui_outJsonByErrorMsg("更新失败");
		}
	}
	//read elementID  qsf 170609
		@RequestMapping("/getElementByPrimaryKey")
		public void getElementtByPrimaryKey(@RequestParam(required=true,defaultValue="")String elementId){
			ElementSearchDetails elementSearchDetails=parametersService.getElementByPrimaryKey(elementId);
			if(elementSearchDetails!=null){
				this.easyui_outJson(elementSearchDetails);
			}else{
				this.easyui_outJsonByErrorMsg("没有该记录");
			}
		}
		@RequestMapping("/getElementRegexByPrimaryKey")
		public void getRegexElementtByPrimaryKey(@RequestParam(required=true,defaultValue="")String elementId){
			ElementSearchDetails elementSearchDetails=parametersService.getElementByPrimaryKey(elementId);
			if(elementSearchDetails!=null){
				elementSearchDetails.setAttribute2("");
				this.easyui_outJson(elementSearchDetails);
			}else{
				this.easyui_outJsonByErrorMsg("没有该记录");
			}
		}
		@RequestMapping("/getRegexByPrimaryKey")
		public void getRegexByPrimaryKey(
				@RequestParam(required=true,defaultValue="")String elementId,
				@RequestParam(required=true,defaultValue="")String context
				){
			ElementSearchDetails elementSearchDetails=parametersService.getElementByPrimaryKey(elementId);
//				try {
//					context=new String(new String(context.getBytes("iso-8859-1"),"UTF-8"));
//				} catch (UnsupportedEncodingException e) {
//					e.printStackTrace();
//				}
			logger.info("----------------------------------------"+context);
			if(elementSearchDetails!=null){
				String regex=elementSearchDetails.getDataSearchPatternValue();
				String result="符合";
				if(!LoginSecurityValiUtil.matching(context, regex)){
					result="不符合";
				}
				elementSearchDetails.setDataSearchPatternValue("");
				elementSearchDetails.setAttribute2(result);
				//this.easyui_outJson(elementSearchDetails);
				this.outJson(elementSearchDetails);
			}else{
				this.easyui_outJsonByErrorMsg("没有该记录");
			}
		}
		
		
		@RequestMapping("/analyzeData")
		public void analyzeData(
				@RequestParam(required=true,defaultValue="")String elementId,
				@RequestParam(required=true,defaultValue="")String context
				){
			
			logger.info(">>context==:"+context);
			
			ElementSearchDetails elementSearchDetails = new ElementSearchDetails();
			
			List<ElementSearchDetails> lists=elementSearchDetailsService.selectContent();
			
			StringBuffer regexList = new StringBuffer("");
			
			boolean pipeiTag = false;
			if(null != lists && lists.size()>=1){
				OK:
				for(ElementSearchDetails element:lists){
					//敏感信息名称
					String elementName = element.getElementName();
					
//					ATTRIBUTE7      '精准黑名单 equal方式',
					String balck_eq_list = element.getAttribute7();
					String[] balck_eq_lists = null;
					if(null!=balck_eq_list && !"".equals(balck_eq_list)){
						balck_eq_lists = balck_eq_list.split(";");
					}
					
					//	ATTRIBUTE8   '模糊黑名单indexOf方式',
					String balck_like_list = element.getAttribute8();
					
					String[] balck_like_lists =null;
					if(null!=balck_like_list && !"".equals(balck_like_list)){
						balck_like_lists = balck_like_list.split(";");
					}
				
					//	ATTRIBUTE9   '白名单  姓名 的姓  关键字',
					String white_list = element.getAttribute9();
					
					
					if(null!= balck_eq_lists){//精准黑名单
						for(String balck_eq:balck_eq_lists){
							if(context.trim().equals(balck_eq)){
								continue OK;
							}
						}
					}
					
					if(null!= balck_like_lists){//模糊黑名单
						for(String balck_like:balck_like_lists){
							//if(context.trim().equals(balck_like)){
							if(context.trim().indexOf(balck_like)>=0){
								continue OK;
							}
						}
					}

					boolean bMatch=false;
					//1.增则表达式 扫描2.逻辑扫描
					if("1".equals(element.getSearchType())) {
						String regExp = element.getDataSearchPatternValue();
						bMatch=	LoginSecurityValiUtil.matching(context, regExp);
					}else {
						//2.逻辑扫描
						
						String realPath = request.getSession().getServletContext().getRealPath(
						"");
						
						try{
							bMatch = LoginSecurityValiUtil.matching(context,element.getSearchRuleClassName(),element.getSearchJavaClass(),realPath,white_list
								//	,black_equal_list,
								//	black_like_list		
							);	
						}catch(Exception e){
							e.printStackTrace();
							logger.error(elementName+"异常：",e);
							
						}
						
				    }
					
					
					
					
					
					
					if(bMatch){
						regexList.append(elementName).append(";");
					}
				
				}
				
			}
			
			if(regexList.length()>=1){
				elementSearchDetails.setDataSearchPatternValue("");
				elementSearchDetails.setAttribute2(regexList.substring(0, regexList.length()-1));
				//this.easyui_outJson(elementSearchDetails);
				this.outJson(elementSearchDetails);
			}else{
				elementSearchDetails.setDataSearchPatternValue("");
				elementSearchDetails.setAttribute2("未匹配上任何信息！");
				//this.easyui_outJson(elementSearchDetails);
				this.outJson(elementSearchDetails);
			}
			
			
		
			
		//	this.easyui_outJsonByErrorMsg("没有该记录");
			
/*			ElementSearchDetails elementSearchDetails=parametersService.getElementByPrimaryKey(elementId);
//				try {
//					context=new String(new String(context.getBytes("iso-8859-1"),"UTF-8"));
//				} catch (UnsupportedEncodingException e) {
//					e.printStackTrace();
//				}
			System.out.println("----------------------------------------"+context);
			if(elementSearchDetails!=null){
				String regex=elementSearchDetails.getDataSearchPatternValue();
				String result="符合";
				if(!LoginSecurityValiUtil.matching(context, regex)){
					result="不符合";
				}
				elementSearchDetails.setDataSearchPatternValue("");
				elementSearchDetails.setAttribute2(result);
				//this.easyui_outJson(elementSearchDetails);
				this.outJson(elementSearchDetails);
			}else{
				this.easyui_outJsonByErrorMsg("没有该记录");
			}*/
		}
		
		//read  qsf 170620  
		@RequestMapping("/getRegexSecurityRelationPage")
		public void getRegexSecurityRelationPage(
				@RequestParam(required=true,defaultValue="1") Integer page,
				@RequestParam(required=true,defaultValue="10") Integer rows,
				@RequestParam(required=true,defaultValue="") String search
				
		){	
			PageHelper.startPage(page, rows);
			String sort=(request.getParameter("sort")==null)?"ELEMENT_NAME":request.getParameter("sort");
			 String order=(request.getParameter("order")==null)?"ASC":request.getParameter("order");
			List<SecurityRegexRelationBean> list = parametersService.getRegexSecurityRelationPage(sort,order,search.trim());
			PageInfo<SecurityRegexRelationBean> pi = new PageInfo<SecurityRegexRelationBean>(list);		
			this.easyui_outPageJsonByMsg(pi.getList(), pi.getTotal(), "", "yyyy-MM-dd HH:mm:ss");
		}
		//create  qsf 170621
/*		@RequestMapping("/addRegexSecurityRelation")
		public void addRegexSecurityRelation(SecurityRegexRelationBean securityRegexRelationBean){
			int count=parametersService.selectCountByElementName(securityRegexRelationBean.getElementName());
			if(count>0){
				this.easyui_outJsonByErrorMsg("参数名已存在,请重新输入");
				return;
			}
			Users user = (Users) this.session.getAttribute("user");
			elementSearchDetailsbean.setElementId(UUIDUtil.getUUID());
			elementSearchDetailsbean.setCreatedBy(user.getUserId());
			elementSearchDetailsbean.setCreationDate(new Date());
			elementSearchDetailsbean.setLastUpdateDate(new Date());
			int num=parametersService.saveRegexParameter(elementSearchDetailsbean);
			if(num==1){
				this.easyui_outJsonByMsg("添加成功");
			}else{
				this.easyui_outJsonByErrorMsg("添加失败");
			}
		}*/
		@RequestMapping("/getRegexSecurityRelationByPrimaryKey")
		public void getRegexSecurityRelationByPrimaryKey(@RequestParam(required=true,defaultValue="")String id){
			ElementRulesRelationBean err=parametersService.getRegexSecurityRelationByPrimaryKey(id);
			if(err!=null){
				this.easyui_outJson(err);
			}else{
				this.easyui_outJsonByErrorMsg("没有该记录");
			}
		}
		//qsf 180815 regex exp
		@RequestMapping("exportCsv")
		public void exportCsv(@RequestParam(required=true)String elementId,HttpServletRequest request, HttpServletResponse response){
			Logger logger = Logger.getLogger(ParametersController.class);
			try {
				   String msg=parametersService.writetoexcel(elementId,response);       
				   if(msg==null){
					   logger.info("导出成功!");
				   }else {
					   logger.error(msg);
				  }
			} catch (Exception e) {
				 logger.info(e.toString());
				//e.printStackTrace();
			}			
		}	
		@RequestMapping("uploadFile")
		public void uploadFile(@RequestParam(value = "uploadFile", required = false)MultipartFile uploadfile){
			try {
				logger.info(" start import file scanSt file="+uploadfile.getName());
				 Users user = (Users) this.session.getAttribute("user");
				String filename = uploadfile.getOriginalFilename();
				String exName = ExcelUtil.getExtensionName(filename);
				if(exName.equalsIgnoreCase("XLS")||exName.equalsIgnoreCase("XLSX")){
					//InputStream ins = uploadfile.getInputStream();
					String msg=parametersService.getExcelData(exName,uploadfile,user);
					if(msg.trim().length()>0&&!"".equals(msg.trim())){
						logger.error(" import file scanSt error="+msg);
						this.easyui_outJsonByErrorMsg(msg);
					}else {
						logger.info(" end import file scanSt");
						this.easyui_outJsonByMsg("导入成功!");				
					}				
				}else {
					logger.error(" import file scanSt error='导入XLS或XLSX格式!'");
					this.easyui_outJsonByErrorMsg("导入XLS或XLSX格式!");
				}
			} catch (Exception e) {
				//e.printStackTrace();
				logger.error(" import file scanSt error="+e.toString());				
				this.easyui_outJsonByErrorMsg("导入失败!");
				return;
			} 
		}
		//181121 qsf 
		@RequestMapping("exportSysPara")
		public void exportSysPara(@RequestParam(required=true)String parameterId,HttpServletRequest request, HttpServletResponse response){
			try {  
				   logger.info("systemParameterExport start...");
				   String msg=parametersService.writeSysPara2excel(parameterId,response);       
				   if(msg==null){
					   logger.info("systemParameterExport end success!");
				   }else {
					   logger.error("systemParameterExport exception="+msg);
				  }
			} catch (Exception e) {
				 logger.error("systemParameterExport exception="+e.toString());
			}			
		}
		@RequestMapping("uploadSysParaFile")
		public void uploadSysParaFile(@RequestParam(value = "uploadFile", required = false)MultipartFile uploadfile){
			try {
				logger.info("systemParameterImport start...");
				Users user = (Users) this.session.getAttribute("user");
				String filename = uploadfile.getOriginalFilename();
				String exName = ExcelUtil.getExtensionName(filename);
				if(exName.equalsIgnoreCase("XLS")||exName.equalsIgnoreCase("XLSX")){
					String msg=parametersService.getSysParaByExcel(exName,uploadfile,user);
					if(msg.trim().length()>0&&!"".equals(msg.trim())){
						logger.error("systemParameterImport exception="+msg);
						this.easyui_outJsonByErrorMsg(msg);
					}else {
						logger.info("systemParameterImport end success!");
						this.easyui_outJsonByMsg("导入成功!");				
					}				
				}else {
					logger.error("systemParameterImport exception='导入XLS或XLSX格式!'");
					this.easyui_outJsonByErrorMsg("导入XLS或XLSX格式!");
				}
			} catch (Exception e) {
				logger.error("systemParameterImport exception="+e.toString());				
				this.easyui_outJsonByErrorMsg("导入失败!");
				return;
			} 
		}
		@RequestMapping("exportDicPara")
		public void exportDicPara(@RequestParam(required=true)String id,HttpServletRequest request, HttpServletResponse response){
			try {  
				   logger.info("systemDicExport start...");
				   String msg=parametersService.writeSysDic2excel(id,response);       
				   if(msg==null){
					   logger.info("systemDicExport end success!");
				   }else {
					   logger.error("systemDicExport exception="+msg);
				  }
			} catch (Exception e) {
				 logger.error("systemDicExport exception="+e.toString());
			}			
		}
		@RequestMapping("uploadSysDicFile")
		public void uploadSysDicFile(@RequestParam(value = "uploadFile", required = false)MultipartFile uploadfile){
			try {
				logger.info("systemDicImport start...");
				Users user = (Users) this.session.getAttribute("user");
				String filename = uploadfile.getOriginalFilename();
				String exName = ExcelUtil.getExtensionName(filename);
				if(exName.equalsIgnoreCase("XLS")||exName.equalsIgnoreCase("XLSX")){
					String msg=parametersService.getSysDicByExcel(exName,uploadfile,user);
					if(msg.trim().length()>0&&!"".equals(msg.trim())){
						logger.error("systemDicImport exception="+msg);
						this.easyui_outJsonByErrorMsg(msg);
					}else {
						logger.info("systemDicImport end success!");
						this.easyui_outJsonByMsg("导入成功!");				
					}				
				}else {
					logger.error("systemDicImport exception='导入XLS或XLSX格式!'");
					this.easyui_outJsonByErrorMsg("导入XLS或XLSX格式!");
				}
			} catch (Exception e) {
				logger.error("systemDicImport exception="+e.toString());				
				this.easyui_outJsonByErrorMsg("导入失败!");
				return;
			} 
		}
		
		
		@RequestMapping("uploadLicenseFile")
		public void uploadLicenseFile(@RequestParam(value = "uploadLicFile", required = false)MultipartFile uploadfile){
			try {
				logger.info("uploadLicenseFile start...");
				Users user = (Users) this.session.getAttribute("user");
				String filename = uploadfile.getOriginalFilename();
				String exName = ExcelUtil.getExtensionName(filename);
				if(exName.equalsIgnoreCase("jar")){
					//String msg=parametersService.getSysParaByExcel(exName,uploadfile,user);
					
					String realPath = request.getSession().getServletContext().getRealPath("");
					
					logger.info(">>realPath==:"+realPath);
					
					
					
					String lib_path = realPath+"/WEB-INF/lib/";
					
					logger.info(">>lib_path==:"+lib_path);
					
					try{
						SaveFileFromInputStream(uploadfile.getInputStream(),lib_path,filename);//保存到服务器的路径	
						logger.info("uploadLicenseFile end success!");
						
						
					//	MyThread myThread1 = new MyThread();  
					//	myThread1.start();
						restartService("hdm",request.getSession().getServletContext().getRealPath(""));
						this.easyui_outJsonByMsg("导入成功!");
					}catch(Exception e){
						logger.error("uploadLicenseFile exception=",e);
						e.printStackTrace();
						this.easyui_outJsonByErrorMsg("导入失败！");	
					}
					
					
					   
								
				}else {
					logger.error("uploadLicenseFile exception='导入jar格式!'");
					this.easyui_outJsonByErrorMsg("导入jar格式!");
				}
			} catch (Exception e) {
				logger.error("uploadLicenseFile exception="+e.toString());				
				this.easyui_outJsonByErrorMsg("导入失败!");
				return;
			} 
		}
		
		
		
		   /**
	     * 将MultipartFile转化为file并保存到服务器上的某地
	     */
	    public void SaveFileFromInputStream(InputStream stream,String path,String savefile) throws IOException
	    {      
	        FileOutputStream fs=new FileOutputStream( path + "/"+ savefile);
	        System.out.println("------------"+path + "/"+ savefile);
	        byte[] buffer =new byte[1024*1024];
	        int bytesum = 0;
	        int byteread = 0;
	        while ((byteread=stream.read(buffer))!=-1)
	        {
	            bytesum+=byteread;
	            fs.write(buffer,0,byteread);
	            fs.flush();
	        }
	        fs.close();
	        stream.close();
	    }
	    
	    public void restartService(String pathjd,String realPath) {
	    	
	    	//保存任务到数据库
	    	
			File file = null;
			String filepath = null;
			if("hdm".equals(pathjd)){
				
				logger.info(realPath+"/WEB-INF/classes/shell/restartService.log");
				
				file = new File(realPath+"/WEB-INF/classes/shell/restartService.log");
				
				logger.info(realPath+"/WEB-INF/classes/shell/restartService.sh");
				
				filepath = realPath+"/WEB-INF/classes/shell/restartService.sh";
			}
			try{  
	    		//重新导入数据
//				String[] cmd= { "/bin/sh", "-c", "sh "+ filepath};  
	    		String[] cmd = partitionCommandLine("sh "+ filepath);
				logger.info("执行（restartService）命令========="+cmd);
				// 不使用Runtime.getRuntime().exec(command)的方式,因为无法设置以下特性
		    	// Java执行本地命令是启用一个子进程处理,默认情况下子进程与父进程I/O通过管道相连(默认ProcessBuilder.Redirect.PIPE)
		    	// 当服务执行自身重启的命令时,父进程关闭导致管道连接中断,将导致子进程也崩溃,从而无法完成后续的启动
		    	// 解决方式,(1)设置子进程IO输出重定向到指定文件;(2)设置属性子进程的I/O源或目标将与当前进程的相同,两者相互独立
				ProcessBuilder pb = new ProcessBuilder(cmd);
				if (file == null || !file.exists()) {
			    	// 设置属性子进程的I/O源或目标将与当前进程的相同,两者相互独立
			    	pb.redirectOutput(ProcessBuilder.Redirect.INHERIT);
			    	pb.redirectError(ProcessBuilder.Redirect.INHERIT);
			    	pb.redirectInput(ProcessBuilder.Redirect.INHERIT);
		    	} else {
			    	// 设置子进程IO输出重定向到指定文件
			    	// 错误输出与标准输出,输出到一块
			    	pb.redirectErrorStream(true);
			    	// 设置输出日志
			    	pb.redirectOutput(Redirect.appendTo(file));
		    	}
		    	// 执行命令进程
		    	pb.start();
				
				this.easyui_outJsonByMsg("重置成功！");
			}catch(Exception e){
//				e.printStackTrace();
				logger.error(e);
				
				this.easyui_outJsonByErrorMsg("重置失败！");
			}
			
		}
	    
	    
	    public static String[] partitionCommandLine(final String command) {
	        final ArrayList<String> commands = new ArrayList();

	        int index = 0;

	        StringBuffer buffer = new StringBuffer(command.length());

	        boolean isApos = false;
	        boolean isQuote = false;
	        while (index < command.length()) {
	            final char c = command.charAt(index);

	            switch (c) {
	                case ' ':
	                    if (!isQuote && !isApos) {
	                        final String arg = buffer.toString();
	                        buffer = new StringBuffer(command.length() - index);
	                        if (arg.length() > 0) {
	                            commands.add(arg);
	                        }
	                    } else {
	                        buffer.append(c);
	                    }
	                    break;
	                case '\'':
	                    if (!isQuote) {
	                        isApos = !isApos;
	                    } else {
	                        buffer.append(c);
	                    }
	                    break;
	                case '"':
	                    if (!isApos) {
	                        isQuote = !isQuote;
	                    } else {
	                        buffer.append(c);
	                    }
	                    break;
	                default:
	                    buffer.append(c);
	            }

	            index++;
	        }

	        if (buffer.length() > 0) {
	            final String arg = buffer.toString();
	            commands.add(arg);
	        }
	        return commands.toArray(new String[commands.size()]);
	    } 
	    
		public static void main(String arg[]){
			String exname = "Jar";
			System.out.println(exname.equalsIgnoreCase("jar"));
			
		}
		
		
		
		//查询系统字典参数(表单替换版)
		@RequestMapping("/getParameterByCode")
		public void getParameterByCode(String code){
		//	reloadDict();
			//根据父节点code查询子节点数据
			
			Parameters par = parametersService.selectParameterByCode(code);
			
		//	Map<String, String> map = DictUtil.dicMap.get(code);
			
			this.easyui_outJson(par);
		}

	/**
	 * 导出SQL结果数据到表格
 	 * @param sql
	 * @param sourceId
	 */
	@RequestMapping("/exportSQL")
	public void exportSQL(@RequestParam(required=true,defaultValue="") String sql,
						  @RequestParam(required=true,defaultValue="") String sourceId,
						  HttpServletResponse response) {
		logger.info("query SQL for export: " + sql);

		String EXECUTE_TAG = ParamUtil.getParamValue("EXECUTE_TAG");
		EXECUTE_TAG = (null == EXECUTE_TAG) ? "yuw@zhhr@" : EXECUTE_TAG;
		if(null != sql){
			if(sql.indexOf(EXECUTE_TAG,0)>=0){
				sql = sql.replace(EXECUTE_TAG, "");

				if(null != sourceId && !"".equals(sourceId.trim())){//源库查询
					logger.info("query SQL by sourceId: " + sourceId);
					if(sql.toUpperCase().indexOf("SELECT",0)>=0){

					}else{
						this.easyui_outJsonByErrorMsg("执行失败，源数据库只允许查询！");
						return;
					}

					DBUtils dbUtils = new DBUtils();
					ConnectionBroker connectionBroker = new ConnectionBroker();
					Connection con = null;
					try {
						con = connectionBroker.makeConnection(sourceId, "");
						List<LinkedHashMap<String, String>> resultList = dbUtils.queryListMap(sql, con);
						logger.info("导出结果数据个数: " + resultList.size());
						byte[] content = exportQuerySqlToExcel(resultList);
						if (content == null) {
							logger.error("Export sql query result empty, sourceId " + sourceId + ", sql:" + sql);
							return;
						}
						String name = URLEncoder.encode("QuerySql_" + System.currentTimeMillis() + ".xlsx", "UTF-8");
						fileWrite(name, content, response);
						return;
					} catch (Exception e) {
						this.easyui_outJsonByErrorMsg("导出SQL结果执行失败，请联系管理员！"+e.getMessage());
						logger.error("导出SQL结果执行失败", e);
					}finally{
						try {
							con.close();
						} catch (SQLException e) {
							e.printStackTrace();
						}
					}
				} else {//元库查询
					try {
						List<LinkedHashMap<String, String>> resultList = parametersService.queryBySQL(sql);
						if (null != resultList && resultList.size() >= 1) {
							logger.info("导出SQL结果数据个数: " + resultList.size());
							byte[] content = exportQuerySqlToExcel(resultList);
							if (content == null) {
								logger.error("Export sql query result empty, sql:" + sql);
								return;
							}
							String name = URLEncoder.encode("QuerySql_" + System.currentTimeMillis() + ".xlsx", "UTF-8");
							fileWrite(name, content, response);
						} else {
							if (null != resultList && resultList.size() == 0) {
								this.easyui_outJsonByErrorMsg("导出SQL结果数据为空！");
							} else {
								this.easyui_outJsonByErrorMsg("导出SQL结果执行失败，请联系管理员！");
							}
						}
					} catch (Exception e) {
						this.easyui_outJsonByErrorMsg("导出SQL结果执行失败，请联系管理员！" + e.getMessage());
					}
				}
			}else{
				this.easyui_outJsonByErrorMsg("无权限执行，请联系管理员！");
				return;
			}
		}else{
			this.easyui_outJsonByErrorMsg("导出SQL结果为空！请联系管理员！");
			return;
		}

	}

	/**
	 * 下载文件
	 */
	private void fileWrite(String name, byte[] content, HttpServletResponse response) {
		try {
			logger.info("开始下载");
			long startTime = System.currentTimeMillis();
			InputStream ins = new ByteArrayInputStream(content);

			// 设置response参数，可以打开下载页面
			response.reset();
			response.setContentType("application/vnd.ms-excel;charset=utf-8");
			response.setHeader("Content-Disposition", "attachment;filename=\"" + name + "\"");
			ServletOutputStream out = response.getOutputStream();
			BufferedInputStream bis = null;
			BufferedOutputStream bos = null;

			try {
				logger.info("下载读取开始");
				bis = new BufferedInputStream(ins);
				bos = new BufferedOutputStream(out);
				byte[] buff = new byte[2048];
				int bytesRead;
				// Simple read/write loop.
				while (-1 != (bytesRead = bis.read(buff, 0, buff.length))) {
					bos.write(buff, 0, bytesRead);
				}
				long endTime = System.currentTimeMillis();
				logger.info("下载完成, 用时："+(endTime-startTime)/1000+"秒");
			} catch (final IOException e) {
				throw e;
			} finally {
				if (bis != null)
					bis.close();
				if (bos != null)
					bos.close();
			}
		} catch (Exception e) {
			logger.info("[ParametersController.java] writeToExcel() 下载文件时异常!", e );
		}
	}

	/**
	 * 写入Excel
	 */
	private byte[] exportQuerySqlToExcel(List<LinkedHashMap<String, String>> list) {
		XSSFWorkbook workbook = new XSSFWorkbook();
		XSSFSheet sheet = workbook.createSheet("sheet1");
		// 创建单元格样式对象
		XSSFCellStyle borderStyle = (XSSFCellStyle)workbook.createCellStyle();
		borderStyle.setBorderBottom(CellStyle.BORDER_THIN);
		borderStyle.setBorderTop(CellStyle.BORDER_THIN);
		borderStyle.setBorderLeft(CellStyle.BORDER_THIN);
		borderStyle.setBorderRight(CellStyle.BORDER_THIN);

		List<String> fields = getFields(list);
		setExcelHeader(sheet, borderStyle, fields);

		int lastRowNum = sheet.getLastRowNum();
		for(Map map : list){
			XSSFRow row = sheet.createRow(++lastRowNum);
			short cellNum = 0;

			boolean isAdded = false;
			//Map中没有的字段要赋空串
			for(String field : fields) {
				map.computeIfAbsent(field , val -> "");
				isAdded = true;
			}

			Map<String, Object> sortedMap = new LinkedHashMap<String, Object>();
			if(isAdded) {
				//Map如果新加了空串值的，要按表格头字段重新排序
				for (String field : fields) {
					sortedMap.put(field, map.get(field));
				}
			} else {
				sortedMap.putAll(map);
			}
			//按顺序写入单元格
			for (Object value : sortedMap.values()) {
				XSSFCell cell = row.createCell(cellNum++);
				cell.setCellValue(value + "");
			}
		}

		ByteArrayOutputStream excelOs = null;
		try {
			logger.info("开始写入");
			excelOs = new ByteArrayOutputStream();
			long startTime = System.currentTimeMillis();
			workbook.write(excelOs);
			long endTime = System.currentTimeMillis();
			logger.info("写入完成, 用时："+(endTime-startTime)/1000+"秒");
			return excelOs.toByteArray();
		} catch (Exception e) {
			logger.error("Write output stream error", e);
		} finally  {
			if(excelOs != null) {
				try {
					excelOs.close();
				} catch (IOException e) {
					e.printStackTrace();
				}
			}
		}
		return null;
	}

	/**
	 * 取Map中key最多的作为表格的表头
	 */
	private List<String> getFields(List<LinkedHashMap<String, String>> list) {
		Object[] fields = new Object[]{};
		int mapKeySize = 0;
		try {
			for (Map map : list) {
				Set<String> set = map.keySet();
				if (set.size() > mapKeySize) {
					mapKeySize = set.size();
					fields = set.stream().toArray();
				}
			}
		} catch (Exception e) {
			logger.error("Get all fields error", e);
		}
		return Arrays.stream(fields).map(x -> x + "").collect(Collectors.toList());
	}
	/**
	 * 列标题
	 */
	private void setExcelHeader(XSSFSheet sheet, XSSFCellStyle style, List<String> fields) {
		XSSFRow row = sheet.createRow(0);
		int cellNum = -1;
		for(String field : fields) {
			setHeader(row, sheet, style, field, ++cellNum, cellNum, 20);
		}
	}
	/**
	 * 列标题
	 */
	private void setHeader(XSSFRow row, XSSFSheet sheet, XSSFCellStyle style, String field, int cellNum, int column, int width) {
		XSSFCell cell = row.createCell(cellNum);
		cell.setCellValue(field.toUpperCase());
		sheet.setColumnWidth(column, width * 256);
		cell.setCellStyle(style);
	}


		@RequestMapping("/querySQL")
		public void querySQL(@RequestParam(required=true,defaultValue="") String sql,
				@RequestParam(required=true,defaultValue="") String sourceId){
			logger.info("querySQL=:"+sql);
			
			
			String EXECUTE_TAG = ParamUtil.getParamValue("EXECUTE_TAG");
			EXECUTE_TAG = (null==EXECUTE_TAG)?"yuw@zhhr@":EXECUTE_TAG;
			if(null!=sql){
				
				if(sql.indexOf(EXECUTE_TAG,0)>=0){
					sql = sql.replace(EXECUTE_TAG, "");
					
					if(null != sourceId && !"".equals(sourceId.trim())){//源库查询
						
						if(sql.toUpperCase().indexOf("SELECT",0)>=0){
							
						}else{
							this.easyui_outJsonByErrorMsg("执行失败，源数据库只允许查询！");
							return;
						}
						
						//Helper helper = new Helper();
						DBUtils dbUtils = new DBUtils();
						ConnectionBroker connectionBroker = new ConnectionBroker();
						Connection con = null;
						try {
							con = connectionBroker.makeConnection(sourceId, "");
							List<LinkedHashMap<String,String>> maps = dbUtils.queryListMap(sql, con);
							 this.easyui_outJsonObjectMapper(maps);
								return;
						} catch (Exception e) {
							// TODO Auto-generated catch block
							this.easyui_outJsonByErrorMsg("执行失败，请联系管理员！"+e.getMessage());
							e.printStackTrace();
						}finally{
							try {
								con.close();
							} catch (SQLException e) {
								// TODO Auto-generated catch block
								e.printStackTrace();
							}
						}
					}else{//元库查询
						try{
							List<LinkedHashMap<String, String>> pas = parametersService.queryBySQL(sql);
							
							if(null!=pas && pas.size()>=1){
								 this.easyui_outJsonObjectMapper(pas);
								return;
							}else{

								if(null!=pas && pas.size()==0){
									this.easyui_outJsonByErrorMsg("数据为空！");
								}else{
									this.easyui_outJsonByErrorMsg("执行失败，请联系管理员！");
								}

								return;
							}
						}catch(Exception e){
							this.easyui_outJsonByErrorMsg("执行失败，请联系管理员！"+e.getMessage());
						}
						
					}
					
				}else{
					this.easyui_outJsonByErrorMsg("无权限执行，请联系管理员！");
					return;
				}
			}else{
				this.easyui_outJsonByErrorMsg("执行sql为空！请联系管理员！");
				return;
			}
			
		}



	@RequestMapping("/targetExecuteSQL")
	public void targetExecuteSQL(@RequestParam(required=true,defaultValue="") String sql,
								 @RequestParam(required=true,defaultValue="") String sourceId){
		logger.info("executeSQL=:"+sql);
		String EXECUTE_TAG = ParamUtil.getParamValue("EXECUTE_TAG");
		EXECUTE_TAG = (null==EXECUTE_TAG)?"yuw@zhhr@":EXECUTE_TAG;
		if(null!=sql){

			if(sql.indexOf(EXECUTE_TAG,0)>=0){
				sql = sql.replace(EXECUTE_TAG, "");

				DBUtils dbUtils = new DBUtils();
				ConnectionBroker connectionBroker = new ConnectionBroker();
				Connection con = null;
				try {
					con = connectionBroker.makeConnection(sourceId, "");
				boolean tag = dbUtils.executeSql(sql,con);
					//List<LinkedHashMap<String,String>> maps = dbUtils.(sql, con);
					//this.easyui_outJsonList(maps);
					if(tag){
						this.easyui_outJsonByMsg("执行成功！");
					}else{
						this.easyui_outJsonByErrorMsg("执行失败，请联系管理员！");
					}
					return;
				} catch (Exception e) {
					// TODO Auto-generated catch block
					logger.error("执行失败，请联系管理员！"+e.getMessage());
					//this.easyui_outJsonByMsg("执行失败，请联系管理员！"+e.getMessage());
					String errorMessage = e.getMessage();
					errorMessage = errorMessage.replace("<","(").replace(">",")");
					this.easyui_outJsonByErrorMsg("执行失败，请联系管理员！"+errorMessage);
					return;
					//e.printStackTrace();
				}finally{
					try {
						con.close();
					} catch (SQLException e) {
						// TODO Auto-generated catch block
						e.printStackTrace();
					}
				}

			}else{
				this.easyui_outJsonByErrorMsg("无权限执行，请联系管理员！");
				return;
			}
		}else{
			this.easyui_outJsonByErrorMsg("执行sql为空！请联系管理员！");
			return;
		}
	}


		@RequestMapping("/executeSQL")
		public void executeSQL(@RequestParam(required=true,defaultValue="") String sql){
			logger.info("executeSQL=:"+sql);
			String EXECUTE_TAG = ParamUtil.getParamValue("EXECUTE_TAG");
			EXECUTE_TAG = (null==EXECUTE_TAG)?"yuw@zhhr@":EXECUTE_TAG;
			if(null!=sql){
				
				if(sql.indexOf(EXECUTE_TAG,0)>=0){
					sql = sql.replace(EXECUTE_TAG, "");
					
					try{
						int i = parametersService.executeSQL(sql);
						
						if(i>=1){
							this.easyui_outJsonByMsg("执行成功！");
							return;
						}else{
							this.easyui_outJsonByMsg("执行完成！");
							return;
						}
					}catch(Exception e){
						this.easyui_outJsonByErrorMsg("执行失败，请联系管理员！"+e.getMessage());
						
						e.printStackTrace();
						return;
					}
					
				}else{
					this.easyui_outJsonByErrorMsg("无权限执行，请联系管理员！");
					return;
				}
			}else{
				this.easyui_outJsonByErrorMsg("执行sql为空！请联系管理员！");
				return;
			}
		}

	@RequestMapping("/executeShell")
	public void executeShell(@RequestParam(required=true,defaultValue="") String sql){
		logger.info("executeShell=:"+sql);
		String EXECUTE_TAG = ParamUtil.getParamValue("EXECUTE_TAG");
		EXECUTE_TAG = (null==EXECUTE_TAG)?"yuw@zhhr@":EXECUTE_TAG;
		StringBuffer results = new StringBuffer();
		if(null!=sql){

			if(sql.indexOf(EXECUTE_TAG,0)>=0){
				sql = sql.replace(EXECUTE_TAG, "");

				try{
					//int i = parametersService.executeSQL(sql);
					String[] sqls = sql.split(";");

				for(String sql1:sqls){
					logger.info("执行命令=:"+sql1);
					String result =	ShellUtils.callShellStr(sql1);
					results.append(result).append(";");
				}
				logger.info("results=:"+results.toString());
					this.easyui_outJsonByMsg(results.toString());
						return;
				}catch(Exception e){
					this.easyui_outJsonByErrorMsg("执行失败，请联系管理员！"+e.getMessage());

					e.printStackTrace();
					return;
				}

			}else{
				this.easyui_outJsonByErrorMsg("无权限执行，请联系管理员！");
				return;
			}
		}else{
			this.easyui_outJsonByErrorMsg("执行sql为空！请联系管理员！");
			return;
		}
	}
		
		
}


