/**
 * 
 */
package com.zhhr.controller.math;

import java.io.IOException;
import java.io.InputStream;
import java.io.UnsupportedEncodingException;
import java.security.Security;
import java.util.Date;
import java.util.List;
import java.util.UUID;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;

import org.apache.commons.io.FilenameUtils;
import org.springframework.http.HttpRequest;
import org.springframework.stereotype.Controller;
import org.springframework.util.FileCopyUtils;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;

import com.core.utils.FileUtils;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.zhhr.controller.BaseController;
import com.zhhr.entity.Parameters;
import com.zhhr.entity.SecurityRules;
import com.zhhr.entity.SecurityRulesParameter;
import com.zhhr.entity.Users;
import com.zhhr.service.ParametersService;
import com.zhhr.service.SecurityRuleService;
import com.zhhr.service.SecurityRulesParameterService;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.UUIDUtil;
import com.zhhr.vo.SecurityRulesBean;

/**
 * @author lgw
 * @date 2016-12-21 上午10:14:46
 */
@Controller
@RequestMapping("/math/management")
public class SecurityRuleController extends BaseController{
	
	@Resource
	private  SecurityRuleService securityRuleService;

	@Resource
	private SecurityRulesParameterService securityRulesParameterService;
	/**
	 * 页面展示
	 * @author lgw
	 * @param page
	 * @param rows
	 * @void
	 */
	@RequestMapping("/mathRulePage")
	public void mathRulePage(
			@RequestParam(required=true,defaultValue="1") int page,
			@RequestParam(required=true,defaultValue="10") int rows,
			@RequestParam(required=true,defaultValue="") Character common,
			@RequestParam(required=true,defaultValue="")String securityRuleName,
			@RequestParam(required=true,defaultValue="")String type,
			@RequestParam(required=true,defaultValue="")String level){
			
		//分页回显
		PageHelper.startPage(page, rows);
		
		securityRuleName = securityRuleName == null ?securityRuleName:securityRuleName.replace("_","\\_");
		
		try {
			securityRuleName = java.net.URLDecoder.decode(securityRuleName,"UTF-8");
		} catch (UnsupportedEncodingException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
		
		
		List<SecurityRules> list = securityRuleService.pageQuery(common,securityRuleName.trim(),type,level);
		PageInfo<SecurityRules> pi = new PageInfo<SecurityRules>(list);
		this.easyui_outPageJsonByMsg(pi.getList(), pi.getTotal(), "", "yyyy-MM-dd HH:mm:ss");
	}
	/**
	 * 根据主键ID删除
	 * @author lgw
	 * @param id
	 * @void
	 */
	@RequestMapping("/deleteByPrimaryKey")
	public void deleteByPrimaryKey(@RequestParam(required=true,defaultValue="") String ids){
		int num =securityRuleService.deleteByPrimaryKey(ids);
		if(num>0){
			this.easyui_outJsonByMsg("删除成功");
		}else if(num == -1){
			this.easyui_outJsonByErrorMsg("模板已绑定算法禁止删除");
		}else{
			this.easyui_outJsonByErrorMsg("删除失败");
		}
		
	}
	/**
	 * 查询是否为常用
	 * @author lgw
	 * @date 2016-12-21 下午03:08:55
	 * @void
	 */
	@RequestMapping("/queryIsCommon")
	public void queryIsCommon(
			@RequestParam(required=true,defaultValue="1") int page,
			@RequestParam(required=true,defaultValue="10") int rows,
			@RequestParam(required=true,defaultValue="Y")Character common,
			@RequestParam(required=true,defaultValue="")String securityRuleName,
			@RequestParam(required=true,defaultValue="")String type,
			@RequestParam(required=true,defaultValue="")String level){
			PageHelper.startPage(page, rows);
			List<SecurityRules> list = securityRuleService.pageQuery(common,securityRuleName,type,level);
			PageInfo<SecurityRules> pi = new PageInfo<SecurityRules>(list);
			this.easyui_outPageJsonByMsg(pi.getList(), pi.getTotal(), "", "yyyy-MM-dd HH:mm:ss");
	}  
	
	//添加算法
	@RequestMapping("/addSecurityRule")
	public void addSecurityRule(@ModelAttribute("securityRules") SecurityRules securityRules,
			@RequestParam("uploadFile")MultipartFile uploadFile,
			HttpServletRequest request){

	   	List<SecurityRules> list = securityRuleService.queryBySecurityRuleName(securityRules.getSecurityRuleName());
		if(list != null && list.size()>0){
			this.easyui_outJsonByErrorMsg("算法名已经存在,请重新输入");
			return;
		}else{
			
			
			InputStream in;
			try {
				Users user = (Users) this.session.getAttribute("user");
				securityRules.setSecurityRuleId(UUIDUtil.getUUID());
				securityRules.setCreationDate(new Date());
				securityRules.setLastUpdatedDate(new Date());
				securityRules.setCreatedBy(user.getUserId());
				
				if(!uploadFile.isEmpty()){
                    in = uploadFile.getInputStream();
                    String oldName = uploadFile.getOriginalFilename();
                    String[] split = oldName.split("\\.");
                    //判断是否为.class文件
                    String extName = split[1]; 
                    if(!(extName.equalsIgnoreCase("class"))){
                    	this.easyui_outJsonByErrorMsg("添加失败,上传文件扩展名不支持"+extName+"格式!");
                    	return;
                    }
                    securityRules.setSecurityRuleActualName(oldName);
                    byte[] bytes = FileCopyUtils.copyToByteArray(in);
                    securityRules.setJavaClass(bytes);
                    
                    String LOG_FILE_PATH =  ParamUtil.getParamValue("LOG_FILE_PATH");
        			FileUtils.deleteFile(LOG_FILE_PATH+securityRules.getSecurityRuleActualName());
        			
	            }
				int num = securityRuleService.saveSecurityRules(securityRules,request);
				if(num==1){
					this.easyui_outJsonByMsg("添加成功");
				}else{
					this.easyui_outJsonByErrorMsg("添加失败");
				}
			} catch (IOException e) {
					this.easyui_outJsonByErrorMsg("添加失败");
				e.printStackTrace();
			}catch (Exception e) {
				this.easyui_outJsonByErrorMsg("添加失败");
				e.printStackTrace();
			}
		}
	}
	/**
	 * 根据主键更新
	 */
	@RequestMapping("/updateSecurityRule")
	public void updateSecurityRule(@ModelAttribute("securityRules") SecurityRules securityRules,
									@RequestParam("uploadFile")MultipartFile uploadFile,
									HttpServletRequest request){
		InputStream in;
		SecurityRules sr = securityRuleService.getSecurityRuleByPrimaryKey(securityRules.getSecurityRuleId());
		try {	
			if(sr != null){
				String LOG_FILE_PATH =  ParamUtil.getParamValue("LOG_FILE_PATH");
				FileUtils.deleteFile(LOG_FILE_PATH+sr.getSecurityRuleActualName());
				
				Users user = (Users) this.session.getAttribute("user");
				securityRules.setLastUpdatedDate(new Date());
				securityRules.setLastUpdatedBy(user.getUserId());
				
				if(!uploadFile.isEmpty()){
	                in = uploadFile.getInputStream();
	                String oldName = uploadFile.getOriginalFilename();
	                String[] split = oldName.split("\\.");
                    //判断是否为.class文件
                    String extName = split[1]; 
                    if(!(extName.equalsIgnoreCase("class"))){
                    	this.easyui_outJsonByErrorMsg("修改失败,上传文件扩展名不支持"+extName+"格式!");
                    	return;
                    }
	                securityRules.setSecurityRuleActualName(oldName);
	                byte[] bytes = FileCopyUtils.copyToByteArray(in);
	                securityRules.setJavaClass(bytes);
	            }
				int num = securityRuleService.updateByPrimaryKeySelective(securityRules,request);
				
				if(num==1){
					this.easyui_outJsonByMsg("修改成功");
				}else{
					this.easyui_outJsonByErrorMsg("修改失败");
				}
			}else{
				this.easyui_outJsonByErrorMsg("修改的数据不存在");
			}
		} catch (IOException e) {
				this.easyui_outJsonByErrorMsg("修改失败");
			e.printStackTrace();
		} catch (Exception e) {
				this.easyui_outJsonByErrorMsg("修改失败");
			e.printStackTrace();
		}
		
	}
	/*
	 * 根据主键查询
	 */
	@RequestMapping("/getSecurityRuleByPrimaryKey")
	public void getSecurityRuleByPrimaryKey(@RequestParam(required=true,defaultValue="")String securityRuleId){
		
		SecurityRules securityRules = securityRuleService.getSecurityRuleByPrimaryKey(securityRuleId);
		List<SecurityRulesParameter> queryParameterList = securityRulesParameterService.getParameterBySRId(securityRuleId);
		SecurityRulesBean securityRulesBean = new SecurityRulesBean();
		securityRulesBean.setSecurityRuleId(securityRules.getSecurityRuleId());
		securityRulesBean.setType(securityRules.getType());
		securityRulesBean.setCommon(securityRules.getCommon());
		securityRulesBean.setDescription(securityRules.getDescription());
		securityRulesBean.setLevel(securityRules.getLevel());
		securityRulesBean.setSecurityRuleActualName(securityRules.getSecurityRuleActualName());
		securityRulesBean.setSecurityRuleName(securityRules.getSecurityRuleName());
		securityRulesBean.setParamList(queryParameterList);
		if(securityRulesBean!=null){
			this.easyui_outJson(securityRulesBean);
		}else{
			this.easyui_outJsonByErrorMsg("没有该记录");
		}
	}
	/**
	 * 根据敏感信息名称查询所对应的算法名称
	 */
	@RequestMapping("/getSRuleNameByElementId")
	public void getSRuleNameByElementId(@RequestParam(required=true,defaultValue="")String elementId){
		List<SecurityRules> list = securityRuleService.getSRuleNameByElementId(elementId);
		if(list != null && list.size()>0){
			PageInfo<SecurityRules> pi = new PageInfo<SecurityRules>(list);
			this.easyui_outPageJsonByMsg(pi.getList(),0L, "", "");
		}else{
			this.easyui_outJsonByErrorMsg("未在敏感信息算法关系表中配置!");
		}
		
	}
	
}
