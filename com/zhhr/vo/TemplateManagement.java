/**
 * 
 */
package com.zhhr.vo;

import java.util.ArrayList;
import java.util.List;

import com.zhhr.entity.ElementSearchDetails;
import com.zhhr.entity.ScanTemplate;
import com.zhhr.entity.SecurityRules;

/**
 * @author lgw
 * @date 2016-12-26 下午03:05:03
 */
public class TemplateManagement {

	private String templateId;
    private String templateName;
    private String description;
	private List<SecurityRules> ruleList = new ArrayList<SecurityRules>();
    private List<ElementSearchDetails> elementList = new ArrayList<ElementSearchDetails>();
	
	public String getTemplateId() {
		return templateId;
	}
	public void setTemplateId(String templateId) {
		this.templateId = templateId;
	}
	public String getTemplateName() {
		return templateName;
	}
	public void setTemplateName(String templateName) {
		this.templateName = templateName;
	}
	public String getDescription() {
		return description;
	}
	public void setDescription(String description) {
		this.description = description;
	}
	public List<SecurityRules> getRuleList() {
		return ruleList;
	}
	public void setRuleList(List<SecurityRules> ruleList) {
		ruleList = ruleList;
	}
	public List<ElementSearchDetails> getElementList() {
		return elementList;
	}
	public void setElementList(List<ElementSearchDetails> elementList) {
		this.elementList = elementList;
	}
}
