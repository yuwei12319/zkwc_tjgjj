package com.zhhr.dao;

import java.util.List;
import java.util.Map;

import org.apache.ibatis.annotations.Param;

import com.zhhr.entity.SecurityRulesParameter;

public interface SecurityRulesParameterMapper {
    int deleteByPrimaryKey(String[] arrIds);

    int insert(SecurityRulesParameter record);

    int insertSelective(SecurityRulesParameter record);

    SecurityRulesParameter selectByPrimaryKey(String id);

    int updateByPrimaryKeySelective(SecurityRulesParameter record);

    int updateByPrimaryKey(SecurityRulesParameter record);

	/**
	 * @return
	 * @List<SecurityRulesParameter>
	 */
	List<SecurityRulesParameter> getParameterBySRId(@Param("securityRuleId")String securityRuleId);

	/**
	 * @param arrIds
	 * @return
	 * @int
	 */
	int deleteBySecurityRuleId(String[] arrIds);

	/**
	 * @param parameterName
	 * @return
	 * @int
	 */
	int UpdateParameterValueByName(SecurityRulesParameter securityRulesParameter);

	int deleteBySecurityRuleIds(String securityRuleId);

	SecurityRulesParameter selectBySridAndName(@Param("securityRuleId")String securityRuleId, @Param("name")String name);

	List<Map<String, String>> getPrameterValue(@Param("securityRuleId")String securityRuleId, @Param("type")String type, @Param("securityRuleName")String securityRuleName);

	List<Map<String, String>> getPrameterMap(@Param("securityRuleId")String securityRuleId, @Param("type")String type, @Param("securityRuleName")String securityRuleName);

	
}