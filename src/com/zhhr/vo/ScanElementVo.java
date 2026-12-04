package com.zhhr.vo;
/**
 * 导数单导入敏感信息
 * @author Administrator
 *
 */
public class ScanElementVo {
	
	
	private String eleName;// 敏感信息名称
	private String ruleName;// 算法名称
	private String ruleId;// 算法id
	private String elementId;// 敏感信息id(正则表达式id)
	private String templateName;//模板名称


	public String getTemplateName() {
		return templateName;
	}

	public void setTemplateName(String templateName) {
		this.templateName = templateName;
	}

	public String getEleName() {
		return eleName;
	}

	public void setEleName(String eleName) {
		this.eleName = eleName;
	}

	public String getRuleName() {
		return ruleName;
	}

	public void setRuleName(String ruleName) {
		this.ruleName = ruleName;
	}

	public String getRuleId() {
		return ruleId;
	}

	public void setRuleId(String ruleId) {
		this.ruleId = ruleId;
	}

	public String getElementId() {
		return elementId;
	}

	public void setElementId(String elementId) {
		this.elementId = elementId;
	}


	/**
	 * @param args
	 */
	public static void main(String[] args) {
		// TODO Auto-generated method stub

	}

}
