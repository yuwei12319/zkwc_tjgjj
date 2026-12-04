package com.zhhr.dao;

import java.util.List;

import org.apache.ibatis.annotations.Param;

import com.zhhr.entity.ElementSearchDetails;
import com.zhhr.vo.ElementRulesRelationBean;
import com.zhhr.vo.ElementRulesRelationVo;
import com.zhhr.vo.ElementSearchDetailsBean;
import com.zhhr.vo.ScanElementVo;
import com.zhhr.vo.SecurityRegexRelationBean;

public interface ElementSearchDetailsMapper {
    int deleteByPrimaryKey(String elementId);

    int insert(ElementSearchDetails record);

    int insertSelective(ElementSearchDetails record);

    ElementSearchDetails selectByPrimaryKey(String elementId);

    int updateByPrimaryKeySelective(ElementSearchDetails record);

    int updateByPrimaryKey(ElementSearchDetails record);

	/**
	 * @author lgw
	 * @return
	 * @List<ElementSearchDetails>
	 */
	List<ElementSearchDetails> selectAll();
	/**
	 * 
	 */
	List<ElementSearchDetails> queryElementIdAndName(@Param("templateId")String templateId);


	/**
	 * @author lgw
	 * @param elementName
	 * @return
	 * @String
	 */
	String getElementIdByName(String elementName);

	/**
	 * 删除上次迁入的老系统数据
	 * @date 2017-2-15 上午11:42:31
	 * @void
	 */
	void deleteByDescription();
	
	//elementSearchDetails  CRUD   QSF 170609
	List<ElementSearchDetails> getRegexparaPage();
	List<ElementSearchDetailsBean> getRegexparaPage(@Param("sort")String sort,@Param("order")String order,@Param("search")String search);
	int selectCountByElementName(String elementName);
	int saveRegexParameter(ElementSearchDetails elementSearchDetailsBean);
	int delRegexParameters(String[] split);
	int updateByElementId(ElementSearchDetails elementSearchDetailsBean);

	List<SecurityRegexRelationBean> getRegexSecurityRelationPage(@Param("sort")String sort,
				@Param("order")String order,@Param("search")String search);

	ElementRulesRelationBean getRegexSecurityRelationByPrimaryKey(@Param("id")String id);

	ElementRulesRelationBean selectCountByElementidAndSecurityruleid(
			@Param("elementId")String elementId,
				@Param("securityRuleId")String securityRuleId);

	int delRelationParameters(@Param("id")String id);

	int insertERR(ElementRulesRelationBean elementRulesRelationBean);

	ElementRulesRelationBean getERRByElementidAndSecurityruleid(
			@Param("elementId")String elementId,
				@Param("securityRuleId")String securityRuleId);

	int updateERRById(String id);

	int deleteRelationByPrimaryKey(List<String> ids);

	List<ElementRulesRelationVo> getRelationByPrimaryKey(@Param("id")String id);

	ElementRulesRelationBean getElementidByElementname(@Param("elementname")String elementname);

	ElementRulesRelationBean getSecurityidBySecurity(@Param("securityrulename")String securityrulename);

	int updateElementRuleRelationById(
			ElementRulesRelationBean elementRulesRelationBean);
   //查询未配置敏感信息
	List<ElementSearchDetails> unConfigList();

	List<ElementSearchDetails> getSelectById(@Param("id")String id);

	List<ElementRulesRelationBean> getERRByElementid(@Param("id")String id);

	/**
	 * 根据模板id获取敏感名称
	 * @param templateId
	 * @return
	 */
	List<String> selectElementNameByTemplateId(String templateId);

	List<ElementSearchDetails> selectContent();
	
	List<ElementSearchDetails> queryElementNameByScanTaskId(@Param("scanTaskId")String scanTaskId);
	
	
	/**
	 * 敏感组 -已经配置的
	 * @return
	 */
	List<ElementSearchDetails> configGroupList(@Param("elementGroupId")String elementGroupId);
	
	/**
	 * 敏感组 - -未配置的
	 * @return
	 */
	List<ElementSearchDetails> unConfigGroupList(@Param("elementGroupId")String elementGroupId);
	
	/**
	 * 根据敏感信息组合id获取敏感信息
	 * @param elementGroupId
	 * @return
	 */
	List<String> getElementIds(String[] elementGroupId);
	
	/**
	 * 通过模板名称获取敏感信息
	 * @param TEMPLATE_NAME
	 * @return
	 */
	List<ScanElementVo> getScanElementVoList(@Param("TEMPLATE_NAME")String TEMPLATE_NAME);
	
	
}