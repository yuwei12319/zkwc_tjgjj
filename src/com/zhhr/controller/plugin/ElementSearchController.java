package com.zhhr.controller.plugin;

import java.util.Date;
import java.util.List;
import java.util.Map;

import javax.annotation.Resource;

import net.sf.json.JSONObject;

import org.apache.log4j.Logger;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.zhhr.controller.BaseController;
import com.zhhr.entity.ElementSearchGroup;
import com.zhhr.entity.TemplateElementGroupRelation;
import com.zhhr.entity.Users;
import com.zhhr.service.ElementSearchGroupService;
import com.zhhr.util.LoginSecurityValiUtil;
import com.zhhr.util.UUIDUtil;
@Controller
@RequestMapping("/plugin/ElementSearch")
public class ElementSearchController  extends BaseController {
	
	
	private static Logger logger=Logger.getLogger(ElementSearchController.class);
	private static final long serialVersionUID = -7511242142761719570L;
	@Resource
	private  ElementSearchGroupService elementSearchGroupService;
	
	
	@RequestMapping("/getGroupPage")
	public void getRegexparaPage(
			@RequestParam(required=true,defaultValue="1") Integer page,
			@RequestParam(required=true,defaultValue="10") Integer rows,
			@RequestParam(required=true,defaultValue="") String search
			
	){	
		PageHelper.startPage(page, rows);
		String sort=(request.getParameter("sort")==null)?"LAST_UPDATE_DATE":request.getParameter("sort");
		sort=LoginSecurityValiUtil.getElementSearchDetailsMapperXml(sort);
		 String order=(request.getParameter("order")==null)?"DESC":request.getParameter("order");
		List<ElementSearchGroup> list = elementSearchGroupService.getElementSearchGroupPage(sort,order,search.trim());
		PageInfo<ElementSearchGroup> pi = new PageInfo<ElementSearchGroup>(list);		
		this.easyui_outPageJsonByMsg(pi.getList(), pi.getTotal(), "", "yyyy-MM-dd HH:mm:ss");
	}
	
	
	@RequestMapping("/getElementNameByGroupId")
	public void getElementNameByGroupId(String elementGroupId){
		JSONObject json = elementSearchGroupService.getElementNameByGroupId(elementGroupId);
		this.outJson(json);
	}
	
	
	
	
	/**
	 * 用户源和目标授权，修改和新增用同一个insertSelective方法
	 * 插入数据到hd_element_group_relation
	 */
	@RequestMapping("insertSelective")
	public void insertSelective(String list2,String elementGroupId,String message){
		//System.out.println(message);
		String idsStr =  list2;
		String []  idsArry= null;
		if("".equals(idsStr)||null==idsStr){
			idsArry= null;
		}else{
			idsArry = idsStr.substring(0, idsStr.lastIndexOf(",")).split(",");
		}
		try{
			elementSearchGroupService.batchInsertSelective(idsArry, elementGroupId,message);
			 this.easyui_outJsonByMsg("配置成功");
		}catch(Exception e){
			e.printStackTrace();
			
		}
		
	}
	
	
	
	
	
	@RequestMapping("/addElementGroup")
	public void addElementGroup(ElementSearchGroup elementSearchGroup){
		int count=elementSearchGroupService.selectCountByElementName(elementSearchGroup.getElementGroupName());
		if(count>0){
			this.easyui_outJsonByErrorMsg("敏感信息组合名称已存在,请重新输入");
			return;
		}
		Users user = (Users) this.session.getAttribute("user");
		elementSearchGroup.setElementGroupId(UUIDUtil.getUUID());
		elementSearchGroup.setCreatedBy(user.getUserId());
		elementSearchGroup.setCreationDate(new Date());
		elementSearchGroup.setLastUpdateDate(new Date());

		int num=elementSearchGroupService.saveElementSearchGroup(elementSearchGroup);
		if(num==1){
			this.easyui_outJsonByMsg("添加成功");
		}else{
			this.easyui_outJsonByErrorMsg("添加失败");
		}
	}

	@RequestMapping("/updateByElementGroupId")
	public void updateByElementGroupId(ElementSearchGroup elementSearchGroup
			){
		Users user = (Users) this.session.getAttribute("user");
		
		elementSearchGroup.setLastUpdatedBy(user.getUserId());
		elementSearchGroup.setLastUpdateDate(new Date());	
		int num=elementSearchGroupService.updateByElementId(elementSearchGroup);
		if(num==1){
			
			String retMessage ="更新成功";
			
			this.easyui_outJsonByMsg(retMessage);
		}else{
			this.easyui_outJsonByErrorMsg("更新失败");
		}
	}



	@RequestMapping("/deleteElementGroup")
	public void deleteElementGroup(String ids){
		
		if(null!=ids){
			
			String[] split = ids.split(",");
			
			for(String id:split){
				
				List<TemplateElementGroupRelation> relationMapList = elementSearchGroupService.selectByelementGroupId(id);
				
				if(null!=relationMapList && relationMapList.size()>=1){
					this.easyui_outJsonByErrorMsg("删除失败！该组合已被模板引用！");
					return;
				}
			}
		}
		
		int num=elementSearchGroupService.delElementSearchGroups(ids);
		if(num>0){
			this.easyui_outJsonByMsg("删除成功");
		}else{
			this.easyui_outJsonByErrorMsg("删除失败");
		}
	}

	@RequestMapping("/getElementGroupByPrimaryKey")
	public void getElementtByPrimaryKey(@RequestParam(required=true,defaultValue="")String elementGroupId){
		ElementSearchGroup elementSearchGroup=elementSearchGroupService.getElementSearchGroupByPrimaryKey(elementGroupId);
		if(elementSearchGroup!=null){
			this.easyui_outJson(elementSearchGroup);
		}else{
			this.easyui_outJsonByErrorMsg("没有该记录");
		}
	}

	
	
	@RequestMapping("/getElementGroupNameByTemplateId")
	public void getElementGroupNameByTemplateId(String templateId){
		JSONObject json = elementSearchGroupService.getElementGroupNameByTemplateId(templateId);
		this.outJson(json);
	}
	/**
	 * @param args
	 */
	public static void main(String[] args) {
		// TODO Auto-generated method stub

	}

}
