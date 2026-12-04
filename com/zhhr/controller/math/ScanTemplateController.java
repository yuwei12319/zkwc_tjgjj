/**
 * 
 */
package com.zhhr.controller.math;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import com.zhhr.util.HttpUtils;
import org.apache.log4j.Logger;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;

import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.zhhr.controller.BaseController;
import com.zhhr.entity.ScanTemplate;
import com.zhhr.entity.TemplateRelation;
import com.zhhr.entity.Users;
import com.zhhr.service.ParametersService;
import com.zhhr.service.ScanTemplateService;
import com.zhhr.service.TemplateRelationService;
import com.zhhr.util.ExcelUtil;
import com.zhhr.util.UUIDUtil;
import com.zhhr.vo.ElementRulesRelationBean;
import com.zhhr.vo.ElementRulesRelationVo;
import com.zhhr.vo.TemplateManagement;

/**
 * @author lgw
 * @date 2016-12-23 上午11:50:50
 */
@Controller
@RequestMapping("/math/template")
public class ScanTemplateController extends BaseController{
	
	private static Logger logger=Logger.getLogger(ScanTemplateController.class);
	/**
	 * 
	 */
	private static final long serialVersionUID = -7899905007333574916L;
	@Resource
	private ScanTemplateService scanTemplateService;
	@Resource
	private  ParametersService parametersService;
	@Resource
	private  TemplateRelationService templateRelationService;
	/**
	 * 分页显示
	 */
	@RequestMapping("/getTemplatePage")
	public void getTemplatePage(
			@RequestParam(required=true,defaultValue="1") int page,
			@RequestParam(required=true,defaultValue="10") int rows,
			@RequestParam(required=true,defaultValue="")String templateName){
		//分页回显
		PageHelper.startPage(page, rows);
		templateName = templateName == null ? templateName :templateName.replace("_", "\\_");
		List<ScanTemplate> list = scanTemplateService.getTemplatePage(templateName.trim());
		PageInfo<ScanTemplate> pi = new PageInfo<ScanTemplate>(list);
		this.easyui_outPageJsonByMsg(pi.getList(), pi.getTotal(), "", "yyyy-MM-dd HH:mm:ss");
	}
	/**
	 * 保存模板
	 */
	@RequestMapping("/addTemplate")
	public void addTemplate(@ModelAttribute("scanTemplate") ScanTemplate scanTemplate,
			@RequestParam(required=true,defaultValue="")String elementIds,
			@RequestParam(required=true,defaultValue="")String securityRuleIds,@RequestParam(required=true,defaultValue="")String configGroupIds){
		
		logger.info("configGroupIds==:"+configGroupIds);
		
		//通过模板名称查询,防止重名
		List<ScanTemplate> list = scanTemplateService.queryByTemplateName(scanTemplate.getTemplateName());
		if(list != null && list.size()>0){
			this.easyui_outJsonByErrorMsg("模板名已经存在,请重新输入");
			return;
		}else{
			try {
				Users user = (Users) this.session.getAttribute("user");
				scanTemplate.setTemplateId(UUIDUtil.getUUID());
				scanTemplate.setCreationDate(new Date());
				scanTemplate.setLastUpdatedDate(new Date());
				scanTemplate.setCreatedBy(user.getUserId());
				scanTemplate.setProperty(1);
				int num = scanTemplateService.saveTemplate(scanTemplate,elementIds,securityRuleIds,configGroupIds);
				if(num==1){
					this.easyui_outJsonByMsg("添加成功");
				}else if(num==-2){
					this.easyui_outJsonByErrorMsg("添加的组合策略中必须包含敏感组合中的敏感信息!");
				}else{
					this.easyui_outJsonByErrorMsg("添加失败");
				}
			} catch (Exception e) {
				e.printStackTrace();
				this.easyui_outJsonByErrorMsg("添加失败");
			}
		}
		
	}
	/**
	 * 根据主键ID删除
	 */
	@RequestMapping("/deleteByPrimaryKey")
	public void deleteByPrimaryKey(@RequestParam(required=true,defaultValue="") String ids){
		
		int num =scanTemplateService.deleteByPrimaryKey(ids);
		if(num>0){
			this.easyui_outJsonByMsg("删除成功");
		}else if(num==-1){
			this.easyui_outJsonByErrorMsg("扫描任务和任务已绑定要删除的模板,禁止删除!");
		}else{
			this.easyui_outJsonByErrorMsg("删除失败");
		}
			
	}
	
	/**
	 * 根据主键ID查询
	 */
	@RequestMapping("/getTemplateByPrimaryKey")
	public void getTemplateByPrimaryKey(String templateId){
		TemplateManagement templateManagement = scanTemplateService.getElementAndRuleById(templateId);
		if(templateManagement!=null){
			this.easyui_outJson(templateManagement);
		}else{
			this.easyui_outJsonByErrorMsg("没有该记录");
		}
	}
	
	
	/**
	 * 更新模板
	 */
	@RequestMapping("/updateTemplate")
	public void updateTemplate(@ModelAttribute("scanTemplate") ScanTemplate scanTemplate,
			@RequestParam(required=true,defaultValue="")String elementIds,
			@RequestParam(required=true,defaultValue="")String securityRuleIds,@RequestParam(required=true,defaultValue="")String configGroupIds){
		
		logger.info("configGroupIds==:"+configGroupIds);
		
		ScanTemplate template = scanTemplateService.getScanTemplateByPrimaryKey(scanTemplate.getTemplateId());
		if(template != null){
			Users user = (Users) this.session.getAttribute("user");
			scanTemplate.setLastUpdatedDate(new Date());
			scanTemplate.setLastUpdatedBy(user.getUserId());
			int num = scanTemplateService.updateByPrimaryKeySelective(scanTemplate,elementIds,securityRuleIds,configGroupIds);
			if(num==1){
				this.easyui_outJsonByMsg("修改成功");
			}else if(num==-1){
				this.easyui_outJsonByErrorMsg("禁止删除已存在的敏感信息!请检查模板是否被任务占用!");
			}else if(num==-2){
				this.easyui_outJsonByErrorMsg("添加的组合策略中必须包含敏感组合中的敏感信息!");
			}else{
				this.easyui_outJsonByErrorMsg("修改失败");
			}
		}else{
			this.easyui_outJsonByErrorMsg("修改的数据不存在");
		}
	}
	
	/**
	 *  显示所有的算法名称
	 */
	@RequestMapping("/getSecurityNameAll")
	public void getSecurityNameAll(){
		
		List<Map<String,String>> list = scanTemplateService.getSecurityNameAll();
		this.easyui_outJsonList(list);
	}
	//170621 qsf
	@RequestMapping("/addRecurityRegex")
	public void addRecurityRegex(
			@RequestParam(required=true,defaultValue="")String elementIds,
			@RequestParam(required=true,defaultValue="")String securityRuleIds,
			@RequestParam(required=true,defaultValue="")String desc
			){
		desc = HttpUtils.filterJSKeyword(desc);
		//若存在则删除
		if(securityRuleIds!=null){
			String[] split = securityRuleIds.split(",");
			String[] elementsplit=elementIds.split(",");
			
			int sum=0;
			for (int i = 0; i < split.length; i++) {
					ElementRulesRelationBean elementRulesRelation=parametersService.selectCountByElementidAndSecurityruleid(elementsplit[i], split[i]);
					if(elementRulesRelation!=null){
						parametersService.delRelationParameters(elementRulesRelation.getID());		
					}
					//更新或添加配置
					ElementRulesRelationBean elementRulesRelationBean=new ElementRulesRelationBean();
					Users user = (Users) this.session.getAttribute("user");
					elementRulesRelationBean.setID(UUIDUtil.getUUID());//
					elementRulesRelationBean.setELEMENTID(elementsplit[i]);//
					elementRulesRelationBean.setSECURITYRULEID(split[i]);//
					elementRulesRelationBean.setCREATED_BY(user.getUserId());//
					elementRulesRelationBean.setCREATION_DATE(new Date());//
					elementRulesRelationBean.setDESCRIPTION(desc);//
					elementRulesRelationBean.setSTATUS(null);
					elementRulesRelationBean.setLAST_UPDATED_BY("");
					elementRulesRelationBean.setLAST_UPDATE_DATE(new Date());//
					elementRulesRelationBean.setATTRIBUTE1("");
					elementRulesRelationBean.setATTRIBUTE2("");
					elementRulesRelationBean.setATTRIBUTE3("");
					elementRulesRelationBean.setATTRIBUTE4("");
					elementRulesRelationBean.setATTRIBUTE5("");
					elementRulesRelationBean.setATTRIBUTE6("");
					elementRulesRelationBean.setATTRIBUTE7("");
					elementRulesRelationBean.setATTRIBUTE8("");
					elementRulesRelationBean.setATTRIBUTE9("");
					elementRulesRelationBean.setATTRIBUTE10("");
					int num = parametersService.insertERR(elementRulesRelationBean);
					if(num==1){
						sum++;
					}		
				
			}

			if(sum==split.length){
				this.easyui_outJsonByMsg("修改成功");
			}else {
				this.easyui_outJsonByErrorMsg("添加失败");
				
			}
		}else {
			this.easyui_outJsonByErrorMsg("添加失败");
			
		}
		
	}
	
	@RequestMapping("/updateRecurityRegexRelation")
	public void updateRecurityRegexRelation(
			@RequestParam(required=true,defaultValue="")String id,
			@RequestParam(required=true,defaultValue="")String elementIds,
			@RequestParam(required=true,defaultValue="")String securityRuleIds,
			@RequestParam(required=true,defaultValue="")String desc
			
			){
		desc = HttpUtils.filterJSKeyword(desc);
		//if id   -------现有 关系
		if(elementIds!=null&&securityRuleIds!=null&&elementIds.split(",").length==securityRuleIds.split(",").length){
			int sum=0;
			List<ElementRulesRelationBean> elementRulesRelationBeans = parametersService.getERRByElementid(id);
			String[] elementIdsSplit = elementIds.split(",");
			String[] securityRuleIdsSplit = securityRuleIds.split(",");
			///处理删除 原先配置   
		     List<String>erridList=new ArrayList<String>();
		     for (int i = 0; i < securityRuleIdsSplit.length; i++) {
		    	 ElementRulesRelationBean elementRulesRelationBeanmod = parametersService.selectCountByElementidAndSecurityruleid(elementIdsSplit[i], securityRuleIdsSplit[i]);
				 if(elementRulesRelationBeanmod!=null){
					 erridList.add(elementRulesRelationBeanmod.getID());
					 
				 }
			}
			for (int i = 0; i < elementRulesRelationBeans.size(); i++) {
				if(!erridList.contains(elementRulesRelationBeans.get(i).getID())){
					parametersService.delRelationParameters(elementRulesRelationBeans.get(i).getID());
				}
			}
			///
			for (int i = 0; i < securityRuleIdsSplit.length; i++) {
				ElementRulesRelationBean elementRulesRelationBeanmod = parametersService.selectCountByElementidAndSecurityruleid(elementIdsSplit[i], securityRuleIdsSplit[i]);
				//如果条件不存在 bean  eleid  secuid------------insert into 
				if(elementRulesRelationBeanmod==null){
					ElementRulesRelationBean elementRulesRelationBean=new ElementRulesRelationBean();
					Users user = (Users) this.session.getAttribute("user");
					elementRulesRelationBean.setID(UUIDUtil.getUUID());//
					elementRulesRelationBean.setELEMENTID(elementIdsSplit[i]);//
					elementRulesRelationBean.setSECURITYRULEID(securityRuleIdsSplit[i]);//
					elementRulesRelationBean.setCREATED_BY(user.getUserId());//
					elementRulesRelationBean.setCREATION_DATE(new Date());//
					elementRulesRelationBean.setDESCRIPTION(desc);//
					elementRulesRelationBean.setSTATUS(null);
					elementRulesRelationBean.setLAST_UPDATED_BY("");
					elementRulesRelationBean.setLAST_UPDATE_DATE(new Date());//
					elementRulesRelationBean.setATTRIBUTE1("");
					elementRulesRelationBean.setATTRIBUTE2("");
					elementRulesRelationBean.setATTRIBUTE3("");
					elementRulesRelationBean.setATTRIBUTE4("");
					elementRulesRelationBean.setATTRIBUTE5("");
					elementRulesRelationBean.setATTRIBUTE6("");
					elementRulesRelationBean.setATTRIBUTE7("");
					elementRulesRelationBean.setATTRIBUTE8("");
					elementRulesRelationBean.setATTRIBUTE9("");
					elementRulesRelationBean.setATTRIBUTE10("");
					int num = parametersService.insertERR(elementRulesRelationBean);
					if(num==1){
						sum++;
					}
				//如果条件存在bean   eleid   secuid-------------update
				}else {
					Users user = (Users) this.session.getAttribute("user");
					elementRulesRelationBeanmod.setLAST_UPDATE_DATE((new Date()));
					elementRulesRelationBeanmod.setLAST_UPDATED_BY(user.getUserId());
					elementRulesRelationBeanmod.setSECURITYRULEID(securityRuleIdsSplit[i]);
					elementRulesRelationBeanmod.setELEMENTID(elementIdsSplit[i]);
					elementRulesRelationBeanmod.setDESCRIPTION(desc);
					int num = parametersService.updateElementRuleRelationById(elementRulesRelationBeanmod);
					if(num==1){
						sum++;
					}
				}
			}
			if(sum==elementIds.split(",").length){
				this.easyui_outJsonByMsg("修改成功");
			}else {
				this.easyui_outJsonByErrorMsg("修改失败");
			}
		}else {
			this.easyui_outJsonByErrorMsg("修改失败");
		}
		
		//elementIds----------id
/*		if(elementIds.split(",").length>1||securityRuleIds.split(",").length>1){
			 this.easyui_outJsonByErrorMsg("修改只能选择一项");
		}else{
			ElementRulesRelationBean elementRulesRelationBean= parametersService.selectCountByElementidAndSecurityruleid(elementIds,securityRuleIds);	
			if(elementRulesRelationBean!=null){					
					parametersService.delRelationParameters(elementRulesRelationBean.getID());
				}
			}
		//securityRuleIds------id
		//id--------------------elementRulesRelationBean
		ElementRulesRelationBean elementRulesRelationBean = parametersService.getERRByPrimaryKey(id);
		if(elementRulesRelationBean != null){
			Users user = (Users) this.session.getAttribute("user");
			elementRulesRelationBean.setLAST_UPDATE_DATE((new Date()));
			elementRulesRelationBean.setLAST_UPDATED_BY(user.getUserId());
			elementRulesRelationBean.setSECURITYRULEID(securityRuleIds);
			elementRulesRelationBean.setELEMENTID(elementIds);
			elementRulesRelationBean.setDESCRIPTION(desc);
			int num = parametersService.updateElementRuleRelationById(elementRulesRelationBean);
			if(num==1){
				this.easyui_outJsonByMsg("修改成功");
			}else if(num==-1){
				this.easyui_outJsonByErrorMsg("扫描任务和任务已绑定要修改的配置,禁止修改!");
			}else{
				this.easyui_outJsonByErrorMsg("修改失败");
			}
		}else{
			this.easyui_outJsonByErrorMsg("修改的数据不存在");
		}*/
	}
	@RequestMapping("/deleteRelationByPrimaryKey")
	public void deleteRelationByPrimaryKey(@RequestParam(required=true,defaultValue="") String ids){
		//查询  element_id 删除集合
		String[] split = ids.split(",");
		List<String>idList=new ArrayList<String>();
		if(split!=null){
			for (int i = 0; i < split.length; i++) {
				List<ElementRulesRelationBean> errByElementid = parametersService.getERRByElementid(split[i]);
			    if(errByElementid!=null){
			    	for (int j = 0; j < errByElementid.size(); j++) {
						idList.add(errByElementid.get(j).getID());
					}
			    }
			}
		}
		if(idList!=null){
			int num =parametersService.deleteRelationByPrimaryKey(idList);
			if(num>0){
				this.easyui_outJsonByMsg("删除成功");
			}else if(num==-1){
				this.easyui_outJsonByErrorMsg("扫描任务和任务已绑定要删除的配置,禁止删除!");
			}else{
				this.easyui_outJsonByErrorMsg("删除失败");
			}		
		}
			
	}
	@RequestMapping("/getRelationByPrimaryKey")
	public void getRelationByPrimaryKey(String templateId){
		List<ElementRulesRelationVo> elementRulesRelationBean = parametersService.getRelationByPrimaryKey(templateId);
		if(elementRulesRelationBean!=null){
			this.easyui_outJsonList(elementRulesRelationBean);
			//this.easyui_outJson(elementRulesRelationBean);
		}else{
			this.easyui_outJsonByErrorMsg("没有该记录");
		}
	}
	@RequestMapping("/copyTemplate")
	  public void scanCombin(@RequestParam(required=true,defaultValue="")String templateId,@RequestParam(required=true,defaultValue="")String copyName){
		 try {				 
			 Users user = (Users) this.session.getAttribute("user");
			 copyName=java.net.URLDecoder.decode(copyName,"utf-8");
			    //1,是否重名
				List<ScanTemplate> list = scanTemplateService.queryByTemplateName(copyName);
				if(list != null && list.size()>0){
					this.easyui_outJsonByErrorMsg(" "+copyName+" 已经存在 !");
					return;
				}else{
					//2,hd_db_scan_template
					ScanTemplate scanTemplate = scanTemplateService.getScanTemplateByPrimaryKey(templateId);
					scanTemplate.setTemplateId(UUIDUtil.getUUID());
					scanTemplate.setTemplateName(copyName.trim());
					scanTemplate.setLastUpdatedDate(new Date());
					scanTemplate.setLastUpdatedBy(user.getUserId());
                    //3,获取hd_template_relation
					List<TemplateRelation>templateRelationsList=templateRelationService.getElementAndRuleById(templateId);
					String elementIds="",securityRuleIds="";
					for (TemplateRelation templateRelation : templateRelationsList) {
						if(templateRelation.getElementId()!=null){
							elementIds+=templateRelation.getElementId()+",";							
						}
						if(templateRelation.getSecurityRuleId()!=null){
							securityRuleIds+=templateRelation.getSecurityRuleId()+",";							
						}
					}
					//4，save  
                    int num = scanTemplateService.saveTemplate(scanTemplate, elementIds, securityRuleIds);
					if(num==1){
							this.easyui_outJsonByMsg("  复制成功 !");
					}else{
							this.easyui_outJsonByErrorMsg("  复制失败 !");
					}				
				}			
		} catch (Exception e) {
			e.printStackTrace();
			this.easyui_outJsonByErrorMsg("  复制失败  ! ");
		}
	  }
	
	@RequestMapping("/exportExcel")
	public void exportExcel(@RequestParam(required = true, defaultValue = "1") String modeId, HttpServletRequest request, HttpServletResponse response) {
		try {
	           String[] ids = modeId.split(",");
	           Map<String, List<String>>map=new HashMap<String, List<String>>();
	           List<String>templateNameList=new ArrayList<String>();
	           for (int i = 0; i < ids.length; i++) {
	        	   String templateName=scanTemplateService.getTemplateName(ids[i]);			
	        	   List<String> write=scanTemplateService.getwritetoexcel(ids[i]);   
			       map.put(ids[i].trim()+"#,#"+templateName.trim(), write);	
			       templateNameList.add(templateName.trim());
			}
			    String msg=scanTemplateService.writetoexcel(map,request, response,templateNameList);       
			   if(msg==null){
				  // this.easyui_outJsonByMsg("导出成功!");
				   logger.info("导出成功!");
			   }else {
				  // this.easyui_outJsonByErrorMsg("导出失败!");
				   logger.info(msg);
			  }
		} catch (Exception e) {
			//this.easyui_outJsonByErrorMsg("导出失败!");
			 logger.info(e.toString());
			e.printStackTrace();
			//return;
		}	
	}
	@RequestMapping("uploadFile")
	public void uploadFile(@RequestParam(value = "uploadFile", required = false)MultipartFile uploadfile){
		try {
			logger.info("start import template info");
			 Users user = (Users) this.session.getAttribute("user");
			String filename = uploadfile.getOriginalFilename();
			String exName = ExcelUtil.getExtensionName(filename);
			logger.info("templateName="+exName);
			if(exName.equalsIgnoreCase("XLS")||exName.equalsIgnoreCase("XLSX")){
				//InputStream ins = uploadfile.getInputStream();
				String msg=scanTemplateService.getExcelData(exName,uploadfile,user);
				if(msg.trim().length()>0&&!"".equals(msg.trim())){
					logger.error(" import template info error="+msg);
					this.easyui_outJsonByErrorMsg(msg);
				}else {
					logger.info("end import template info");
					this.easyui_outJsonByMsg("导入成功!");				
				}				
			}else {
				logger.error(" import tmplate info error='导入XLS或XLSX格式!'");
				this.easyui_outJsonByErrorMsg("导入XLS或XLSX格式!");
			}
		} catch (Exception e) {
			//e.printStackTrace();
			logger.error(" import tmplate info error="+e.toString());
			this.easyui_outJsonByErrorMsg("导入失败!");
			return;
		} 
	}
}
