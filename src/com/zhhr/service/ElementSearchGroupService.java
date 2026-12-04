package com.zhhr.service;

import java.util.List;
import java.util.Map;

import net.sf.json.JSONObject;

import org.springframework.stereotype.Service;

import com.zhhr.entity.ElementSearchGroup;
import com.zhhr.entity.TemplateElementGroupRelation;

@Service("elementSearchGroupService")
public interface ElementSearchGroupService {
	
	public List<ElementSearchGroup> getElementSearchGroupPage(String sort,String order,String search);
	
	public int selectCountByElementName(String elementName);
	public int saveElementSearchGroup(ElementSearchGroup ElementSearchGroup);
	public int delElementSearchGroups(String ids);
	public int updateByElementId(ElementSearchGroup ElementSearchGroup);
	public ElementSearchGroup getElementByPrimaryKey(String elementId);
//	public List<ElementSearchDetailsBean> getRegexSecurityRelationPage(String sort,String order,String name);
	public List<ElementSearchGroup> getRegexSecurityRelationPage(String sort,String order,String name);
     //qsf 170621
	public ElementSearchGroup getElementSearchGroupByPrimaryKey(
			String id);
//查询是否存在
	public ElementSearchGroup selectCountByElementidAndSecurityruleid(
			String elementIds,
				String securityRuleIds);

	
	public JSONObject getElementNameByGroupId(String elementGroupId);
	
	
	public List<Map<String, String>> unConfigGroupList(String elementGroupId);

	public List<Map<String,String>> configGroupList(String elementGroupId);
	
	public int batchInsertSelective(String[] elementds,String elementGroupId,String message);
	
	
	public JSONObject getElementGroupNameByTemplateId(String templateId);
	
	
	public List<Map<String, String>> unConfigTemplateGroupList(String templateId);

	public List<Map<String,String>> configTemplateGroupList(String templateId);
	
	
	public List<TemplateElementGroupRelation> selectByelementGroupId(String elementGroupId);
	

}
