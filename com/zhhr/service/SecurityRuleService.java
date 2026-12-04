/**
 * 
 */
package com.zhhr.service;

import java.util.List;

import javax.servlet.http.HttpServletRequest;

import org.springframework.http.HttpRequest;

import com.github.pagehelper.PageInfo;
import com.zhhr.entity.Parameters;
import com.zhhr.entity.SecurityRules;
import com.zhhr.vo.SecurityRulesBean;

/**
 * @author lgw
 */
public interface SecurityRuleService {

	/**
	 * @return
	 * @List<Parameters>
	 */
	List<SecurityRules> pageQuery(Character common,String securityRuleName,String type,String level);

	/**
	 * @param ids
	 * @return
	 * @int
	 */
	int deleteByPrimaryKey(String ids);

	/**
	 * @param securityRuleActualName
	 * @return
	 * @int
	 */
	List<SecurityRules> queryBySecurityRuleName(String securityRuleName);

	/**
	 * @param securityRules
	 * @return
	 * @int
	 */
	int saveSecurityRules(SecurityRules securityRules,HttpServletRequest request);

	/**
	 * @param securityRuleId
	 * @return
	 * @SecurityRules
	 */
	SecurityRules getSecurityRuleByPrimaryKey(String securityRuleId);


	/**
	 * @param elementId
	 * @return
	 * @List<SecurityRules>
	 */
	List<SecurityRules> getSRuleNameByElementId(String elementId);

	/**
	 * @param securityRules
	 * @param request
	 * @return
	 * @int
	 */
	int updateByPrimaryKeySelective(SecurityRules securityRules,
			HttpServletRequest request);

	/**
	 * 密钥管理页面展示
	 * @return
	 * @List<SecurityRulesBean>
	 */
	PageInfo<SecurityRulesBean> getSecretKeyPage(String securityRuleName);

	/**
	 * 通过老系统描述设定值"OLD"删除
	 * @void
	 */
	void deleteByDescription();


}
