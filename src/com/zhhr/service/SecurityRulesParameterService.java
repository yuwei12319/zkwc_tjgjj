/**
 * 
 */
package com.zhhr.service;

import java.util.List;
import java.util.Map;

import com.zhhr.entity.SecurityRulesParameter;

/**
 * @author ibelieve
 * @date 2016-12-28 上午10:05:04
 */
public interface SecurityRulesParameterService {

	int insert(SecurityRulesParameter record);

	/**
	 * @return
	 * @List<SecurityRulesParameter>
	 */
	List<SecurityRulesParameter> getParameterBySRId(String securityRuleId);

	/**
	 * @param ids
	 * @return
	 * @int
	 */
	int deleteByPrimaryKey(String ids);

	/**
	 * @param string
	 * @void
	 */
	int UpdateParameterValueByName(SecurityRulesParameter securityRulesParameter);

	int deleteBySecurityRuleId(String securityRuleId);
    //获取设置参数
	String getPrameterValue(String securityRuleId, String type, String securityRuleName);

	int updateGDTHPrameterValue(String securityRuleId, String type, String securityRuleName, String param, String str);

	public Map<String,String> getPrameterMap(String securityRuleId, String type, String securityRuleName);
}
