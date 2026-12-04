package com.zhhr.dao;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.apache.ibatis.annotations.Param;
import org.springframework.stereotype.Service;

import com.zhhr.entity.ScanTemplate;
import com.zhhr.entity.TemplateRelation;
import com.zhhr.vo.RuleMatchInf;
import com.zhhr.vo.SecurityRulesInf;

public interface ScanTemplateMapper {
    int deleteByPrimaryKey(String[] templateId);

    int insert(ScanTemplate record);

    int insertSelective(ScanTemplate record);

    ScanTemplate selectByPrimaryKey(String templateId);

    int updateByPrimaryKeySelective(ScanTemplate record);

    int updateByPrimaryKey(ScanTemplate record);

	/**
	 * @return
	 * @List<ScanTemplate>
	 */
	List<ScanTemplate> getTemplatePage(@Param("templateName")String templateName);
	List<ScanTemplate> getAllTemplate();
	//加载模板(扫描任务)
	List<Map<String, String>> getTemplate();
	//当前用户创建扫描模板
	List<ScanTemplate> getCurrentTemplate(@Param("scanTaskId")String scanTaskId);

	/**
	 * 根据模板名称查询模板
	 * @param templateName
	 * @return
	 * @List<ScanTemplate>
	 */
	List<ScanTemplate> queryByTemplateName(@Param("templateName")String templateName);
	/**
	 * 通过模版id获取算法及扫描正则
	 * @param template_id
	 * @return
	 */
	List<LinkedHashMap> getRuleMatchInfByTemplateId1(@Param("template_id")String template_id);
	
	/**
	 * 通过模版id获取算法及扫描正则
	 * @param template_id
	 * @return
	 */
	List<RuleMatchInf> getRuleMatchInfByTemplateId(@Param("template_id")String template_id);
	
	
	/**
	 * 通过模版id,敏感信息ids获取算法信息
	 * @param template_id
	 * @return
	 */
	List<SecurityRulesInf> getSecurityRulesInfsByTemplateId(@Param("template_id")String template_id,@Param("element_ids")String[] element_ids);

	List<SecurityRulesInf> getSecurityRulesInfsByCondition(@Param("inval")String[] inval);

	List<ScanTemplate> getScanTaskHd_db_scan_template();
	
	
}