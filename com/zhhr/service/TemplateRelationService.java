/**
 * 
 */
package com.zhhr.service;

import java.util.List;
import java.util.Map;
import com.zhhr.entity.TemplateRelation;

/**
 *  模板关系表
 */
public interface TemplateRelationService {

	/**
	 * 根据敏感信息ID和模板ID查询算法ID
	 * @param elementId
	 * @param templateId
	 * @return
	 * @String
	 */
	Map<String, String> getSecurityRuleId(String elementId, String templateId);
    //通过template获得eleidandruleid
	List<TemplateRelation> getElementAndRuleById(String templateId);
	List<String> getElementIdByTemplateId(String templateId);
	//通过扫描任务id和敏感信息id获取算法信息
	TemplateRelation selectByScanTaskIdAndElementId(String scan_task_id,String element_id);


}
