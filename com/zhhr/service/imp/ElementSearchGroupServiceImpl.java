package com.zhhr.service.imp;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Resource;

import net.sf.json.JSONObject;

import org.springframework.stereotype.Service;

import com.zhhr.dao.ElementSearchDetailsMapper;
import com.zhhr.dao.ElementSearchGroupMapper;
import com.zhhr.dao.ElementSearchGroupRelationMapper;
import com.zhhr.dao.TemplateElementGroupRelationMapper;
import com.zhhr.entity.ElementSearchDetails;
import com.zhhr.entity.ElementSearchGroup;
import com.zhhr.entity.ElementSearchGroupRelation;
import com.zhhr.entity.TemplateElementGroupRelation;
import com.zhhr.service.ElementSearchGroupService;
import com.zhhr.util.DictUtil;
import com.zhhr.util.UUIDUtil;

@Service("elementSearchGroupService")
public class ElementSearchGroupServiceImpl implements ElementSearchGroupService {
	
	@Resource
	public ElementSearchGroupMapper elementSearchGroupMapper;
	
	@Resource
	public TemplateElementGroupRelationMapper templateElementGroupRelationMapper;
	
	@Resource
	public ElementSearchDetailsMapper elementSearchDetailsMapper;
	
	@Resource
	public ElementSearchGroupRelationMapper elementSearchGroupRelationMapper;

	@Override
	public int delElementSearchGroups(String ids) {
		// TODO Auto-generated method stub
		return elementSearchGroupMapper.deleteByPrimaryKey(ids);
	}

	@Override
	public ElementSearchGroup getElementByPrimaryKey(String elementId) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public List<ElementSearchGroup> getElementSearchGroupPage(String sort,
			String order, String search) {
		// TODO Auto-generated method stub
		
		return elementSearchGroupMapper.getElementSearchGroupPage(sort,order,search);
	}

	@Override
	public ElementSearchGroup getElementSearchGroupByPrimaryKey(String id) {
		// TODO Auto-generated method stub
		return elementSearchGroupMapper.selectByPrimaryKey(id);
	}

	@Override
	public List<ElementSearchGroup> getRegexSecurityRelationPage(String sort,
			String order, String name) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public int saveElementSearchGroup(ElementSearchGroup ElementSearchGroup) {
		// TODO Auto-generated method stub
		return elementSearchGroupMapper.insertSelective(ElementSearchGroup);
	}

	@Override
	public int selectCountByElementName(String elementName) {
		// TODO Auto-generated method stub
		return 0;
	}

	@Override
	public ElementSearchGroup selectCountByElementidAndSecurityruleid(
			String elementIds, String securityRuleIds) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public int updateByElementId(ElementSearchGroup ElementSearchGroup) {
		// TODO Auto-generated method stub
		try{
			return elementSearchGroupMapper.updateByPrimaryKeySelective(ElementSearchGroup);	
		}catch(Exception e){
			return -1;
		}
		
	}

	@Override
	public JSONObject getElementNameByGroupId(String elementGroupId) {
		JSONObject json= new JSONObject();
		json.put("configGroupList", configGroupList(elementGroupId));
		json.put("unConfigGroupList", unConfigGroupList(elementGroupId));
		//json.put("getDescrption",getDescrption(userId,""));
		return json;
	}
	
	
	@Override
	public List<Map<String,String>> configGroupList(String elementGroupId) {
		List<Map<String,String>> idAndNameList  = new ArrayList<Map<String,String>>();
		List<ElementSearchDetails> sourceIdAndNameList = elementSearchDetailsMapper.configGroupList(elementGroupId);
		if(sourceIdAndNameList.size()>0){
			
			Map<String,String> map = new HashMap<String,String>();
			for(ElementSearchDetails u :sourceIdAndNameList){
				map.put(u.getElementId(), u.getElementName());
			}
		    idAndNameList = DictUtil.mapToList(map);
		}
		
		return  idAndNameList  ;
	}
	
	/**
	 * 根据用户id 查询不在当前用户下的数据源 ，type是SOURCE 则查询未分配到
	 * 当前用户的源的id和名字，type是TARGET亦然
	 */
	@Override
	public List<Map<String, String>> unConfigGroupList(String elementGroupId) {
		List<Map<String,String>> idAndNameList  = new ArrayList<Map<String,String>>();
		List<ElementSearchDetails> sourceIdAndNameList =elementSearchDetailsMapper.unConfigGroupList(elementGroupId);
		if(sourceIdAndNameList.size()>0){
			Map<String,String> map = new HashMap<String,String>();
			for(ElementSearchDetails u :sourceIdAndNameList){
				map.put(u.getElementId(), u.getElementName());
			}
		    idAndNameList = DictUtil.mapToList(map);
		}
		
		return  idAndNameList  ;
		
	}
	
	/**
	 * 批量插入
	 * 
	 */
	public int batchInsertSelective(String[] elementds,String elementGroupId,String message){
		int t= 0;
		elementSearchGroupRelationMapper.deleteByGroupId(elementGroupId);
		if(elementds==null){
			return t;
		}
		List<ElementSearchGroupRelation> elementSearchGroupRelationList = new ArrayList<ElementSearchGroupRelation>();
		
		for(int i=0;i<elementds.length;i++){
			
			ElementSearchGroupRelation su = new ElementSearchGroupRelation();
				su.setId(UUIDUtil.getUUID().toString());
				su.setElementGroupId(elementGroupId);
				su.setElementId(elementds[i]);
				su.setCreationDate(new Date());
				su.setCreatedBy("1");
				su.setDescription(message);
				elementSearchGroupRelationList.add(su);
				
				su =null;
			}
		
		if(elementSearchGroupRelationList.size()<1){
			return t;
		}else{
		    t = elementSearchGroupRelationMapper.batchInsertSelective(elementSearchGroupRelationList);
			
			return t;
		}
		
	}

	@Override
	public List<Map<String, String>> configTemplateGroupList(String templateId) {
		List<Map<String,String>> idAndNameList  = new ArrayList<Map<String,String>>();
		List<ElementSearchGroup> groupList = elementSearchGroupMapper.configTemplateGroupList(templateId);
		if(null !=groupList && groupList.size()>0){
			
			Map<String,String> map = new HashMap<String,String>();
			for(ElementSearchGroup u :groupList){
				map.put(u.getElementGroupId(), u.getElementGroupName());
			}
		    idAndNameList = DictUtil.mapToList(map);
		}
		
		return  idAndNameList  ;
	}

	@Override
	public JSONObject getElementGroupNameByTemplateId(String templateId) {

		JSONObject json= new JSONObject();
		json.put("configTemplateGroupList", configTemplateGroupList(templateId));
		json.put("unConfigTemplateGroupList", unConfigTemplateGroupList(templateId));
		//json.put("getDescrption",getDescrption(userId,""));
		return json;
	
	}

	@Override
	public List<Map<String, String>> unConfigTemplateGroupList(String templateId) {
		List<Map<String,String>> idAndNameList  = new ArrayList<Map<String,String>>();
		List<ElementSearchGroup> groupList =elementSearchGroupMapper.unConfigTemplateGroupList(templateId);
		if(null != groupList && groupList.size()>0){
			Map<String,String> map = new HashMap<String,String>();
			for(ElementSearchGroup u :groupList){
				map.put(u.getElementGroupId(), u.getElementGroupName());
			}
		    idAndNameList = DictUtil.mapToList(map);
		}
		
		return  idAndNameList  ;
		
	}

	@Override
	public List<TemplateElementGroupRelation> selectByelementGroupId(String elementGroupId) {
		return templateElementGroupRelationMapper.selectByelementGroupId(elementGroupId);
	}

}
