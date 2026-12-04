package com.zhhr.vo;

/**
 * 脱敏时获取算法信息
 * @author yuwei
 *
 *Jan 11, 2017 12:27:42 PM
 */
public class SecurityRulesInf {
	
	private String ruleId;//算法id
	
	private String templateId;//模版id
	
	private String securityRuleActualName;//class名称
	
	private String elementId;//敏感项id
	
	private String securityRuleName;//算法名称
	
	private byte[] javaClass;//算法二进制
	
	public String getDescription() {
		return description;
	}

	public void setDescription(String description) {
		this.description = description;
	}

	private String description;//描述
	

	/**
	 * @return the ruleId
	 */
	public String getRuleId() {
		return ruleId;
	}

	/**
	 * @param ruleId the ruleId to set
	 */
	public void setRuleId(String ruleId) {
		this.ruleId = ruleId;
	}

	/**
	 * @return the templateId
	 */
	public String getTemplateId() {
		return templateId;
	}

	/**
	 * @param templateId the templateId to set
	 */
	public void setTemplateId(String templateId) {
		this.templateId = templateId;
	}

	/**
	 * @return the securityRuleActualName
	 */
	public String getSecurityRuleActualName() {
		return securityRuleActualName;
	}

	/**
	 * @param securityRuleActualName the securityRuleActualName to set
	 */
	public void setSecurityRuleActualName(String securityRuleActualName) {
		this.securityRuleActualName = securityRuleActualName;
	}

	/**
	 * @return the elementId
	 */
	public String getElementId() {
		return elementId;
	}

	/**
	 * @param elementId the elementId to set
	 */
	public void setElementId(String elementId) {
		this.elementId = elementId;
	}

	/**
	 * @return the securityRuleName
	 */
	public String getSecurityRuleName() {
		return securityRuleName;
	}

	/**
	 * @param securityRuleName the securityRuleName to set
	 */
	public void setSecurityRuleName(String securityRuleName) {
		this.securityRuleName = securityRuleName;
	}

	/**
	 * @return the javaClass
	 */
	public byte[] getJavaClass() {
		return javaClass;
	}

	/**
	 * @param javaClass the javaClass to set
	 */
	public void setJavaClass(byte[] javaClass) {
		this.javaClass = javaClass;
	}
	
	
	

}
