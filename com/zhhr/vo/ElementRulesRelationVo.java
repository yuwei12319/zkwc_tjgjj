package com.zhhr.vo;


public class ElementRulesRelationVo {
	//select err.id,
	//sr.security_rule_name,
	//esd.element_name ,
	//err.LAST_UPDATE_DATE,
	//err.description 
	private String ID;//
	private String description;//
	private String securityrulename;//
	private String elementname;//
	private String elementid;
	private String securityruleid;
	public String getID() {
		return ID;
	}
	public String getElementid() {
		return elementid;
	}
	public void setElementid(String elementid) {
		this.elementid = elementid;
	}
	public String getSecurityruleid() {
		return securityruleid;
	}
	public void setSecurityruleid(String securityruleid) {
		this.securityruleid = securityruleid;
	}
	public void setID(String iD) {
		ID = iD;
	}

	public String getSecurityrulename() {
		return securityrulename;
	}
	public void setSecurityrulename(String securityrulename) {
		this.securityrulename = securityrulename;
	}
	public String getElementname() {
		return elementname;
	}
	public void setElementname(String elementname) {
		this.elementname = elementname;
	}
	public String getDescription() {
		return description;
	}
	public void setDescription(String description) {
		this.description = description;
	}
	
}
