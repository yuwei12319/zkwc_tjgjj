/**
 * 
 */
package com.zhhr.service.imp;

import java.util.List;
import java.util.Map;

import javax.annotation.Resource;

import org.springframework.stereotype.Service;

import com.zhhr.dao.ElementSearchDetailsMapper;
import com.zhhr.dao.TemplateRelationMapper;
import com.zhhr.entity.ElementSearchDetails;
import com.zhhr.service.ElementSearchDetailsService;

/**
 * @author lgw
 * @date 2016-12-23 下午02:44:53
 */
@Service("elementSearchDetailsService")
public class ElementSearchDetailsServiceImpl implements
		ElementSearchDetailsService {
	@Resource
	private ElementSearchDetailsMapper elementSearchDetailsServiceMapper;
	
	@Resource
	private TemplateRelationMapper templateRelationMapper;
	
	/**
	 * 查询敏感信息配置
	 */
	@Override
	public List<ElementSearchDetails> ajaxList() {
		
		return elementSearchDetailsServiceMapper.selectAll();
	}
	
	/**
	 * 查询所有敏感信息
	 */
	@Override
	public List<ElementSearchDetails> selectContent() {
		
		return elementSearchDetailsServiceMapper.selectContent();
	}
	
	
	/**
	 * 查询敏感信息名称
	 */
	@Override
	public List<ElementSearchDetails> getElementName(String templateId) {
		
		return elementSearchDetailsServiceMapper.queryElementIdAndName(templateId);
	}

	/* 
	 * 根据敏感信息名称获取敏感信息ID
	 */
	@Override
	public String getElementIdByName(String elementName) {
		
		return elementSearchDetailsServiceMapper.getElementIdByName(elementName);
	}

	/**
	 * 迁移保存老系统中的敏感信息 
	 */
	@Override
	public int saveElementSearchDetails(ElementSearchDetails elementSearchDetails) {
		
		return elementSearchDetailsServiceMapper.insertSelective(elementSearchDetails);
	}

	/* 
	 * 删除上次迁入的老系统数据
	 */
	@Override
	public void deleteByDescription() {
		
		elementSearchDetailsServiceMapper.deleteByDescription();
	}
//查询未配置敏感信息
	@Override
	public List<ElementSearchDetails> unConfigList() {
		
		return elementSearchDetailsServiceMapper.unConfigList();
	}

	@Override
	public List<ElementSearchDetails> getSelectById(String id) {
		
		return elementSearchDetailsServiceMapper.getSelectById(id);
	}
	@Override
	public List<ElementSearchDetails> queryElementNameByScanTaskId(String scanTaskId){
		return elementSearchDetailsServiceMapper.queryElementNameByScanTaskId(scanTaskId);
	}
	
	@Override
	
	public List<Map<String, String>> getRelationByElementId(String elementId){
		return templateRelationMapper.getRelationByElementId(elementId);
	}

}
