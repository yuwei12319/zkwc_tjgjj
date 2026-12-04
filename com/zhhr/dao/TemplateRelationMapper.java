package com.zhhr.dao;

import java.util.List;
import java.util.Map;

import org.apache.ibatis.annotations.Param;

import com.zhhr.entity.TemplateRelation;

public interface TemplateRelationMapper {
    int deleteByPrimaryKey(String id);

    int insert(TemplateRelation record);

    int insertSelective(TemplateRelation record);

    TemplateRelation selectByPrimaryKey(String id);

    int updateByPrimaryKeySelective(TemplateRelation record);

    int updateByPrimaryKey(TemplateRelation record);

	/**
	 * @param id
	 * @void
	 */
	int deleteByTemId(String[] arrIds);

	/**
	 * @param templateId
	 * @return
	 * @List<TemplateRelation>
	 */
	List<TemplateRelation> getElementAndRuleById(String templateId);
	//根据模板id查询敏感信息id和敏感信息名称
	List<Map<String, String>> getElementsByTemplateId(String templateId);
	//根据模板id查询敏感信息id和敏感信息名称
	List<Map<String, String>> getElementsByTemplateIdA(String templateId);
	//根据模板id,敏感信息id查询脱敏算法
	Map<String, String> getSecurityRuleIdByElementId(@Param("templateId")String templateId,
			@Param("elementId")String elementId);
	
	//根据模板id,算法id查询敏感信息
	Map<String,String> getElementinfoByElementIdAndSecurityId(@Param("templateId")String templateId,@Param("securityRuleId")String securityRuleId);

	/**
	 * 根据算法Id查询模板Id
	 * @date 2017-2-20 下午06:25:50
	 * @param string
	 * @return
	 * @List<String>
	 */
	List<String> getTemplateIdBySecurityId(@Param("securityRuleId")String securityRuleId);

	/**
	 * @param templateId
	 * @return
	 */
	List<String> getElementIdByTemplateId(@Param("templateId")String templateId);

	
	/**
	 * 根据模板id和敏感名称获取算法id和敏感id
	 * @param templateId
	 * @param s1
	 * @return
	 */
	List<Map<String, String>> getSecurityIdAndEleId(@Param("templateId")String templateId, @Param("elementName")String elementName);

	/**
	 * 根据模板id获取算法id和敏感id
	 * @param templateId
	 * @return
	 */
	List<String> getSecurityIdAndEleIdByTempId(String templateId);
	/**
	 * 通过正则id获取模板关系
	 * @param elementId
	 * @return
	 */
	List<Map<String, String>> getRelationByElementId(@Param("elementId")String elementId );
	/**
	 * 通过扫描任务ID 跟敏感信息ID获取算法
	 * @param scan_task_id
	 * @param element_id
	 * @return
	 */
	TemplateRelation selectByScanTaskIdAndElementId(@Param("scan_task_id")String scan_task_id,@Param("element_id")String element_id);

}