/**
 * 
 */
package com.zhhr.service.imp;

import java.util.List;
import java.util.Map;

import javax.annotation.Resource;

import org.springframework.stereotype.Service;

import com.zhhr.dao.TemplateRelationMapper;
import com.zhhr.entity.TemplateRelation;
import com.zhhr.service.TemplateRelationService;

/**
 * 模板关系表
 */
@Service("templateRelationService")
public class TemplateRelationServiceImpl implements TemplateRelationService {

	@Resource
	private TemplateRelationMapper templateRelationMapper;
	
	// 根据敏感信息ID和模板ID查询算法ID
	@Override
	public Map<String, String> getSecurityRuleId(String elementId, String templateId) {

		return templateRelationMapper.getSecurityRuleIdByElementId(templateId, elementId);
	}

	@Override
	public List<TemplateRelation> getElementAndRuleById(String templateId) {
		return templateRelationMapper.getElementAndRuleById(templateId);
	}
	@Override
	public List<String> getElementIdByTemplateId(String templateId) {
		return templateRelationMapper.getElementIdByTemplateId(templateId);
	}
	@Override
	public TemplateRelation selectByScanTaskIdAndElementId(String scan_task_id,String element_id){
		return templateRelationMapper.selectByScanTaskIdAndElementId(scan_task_id, element_id);
	}
}
