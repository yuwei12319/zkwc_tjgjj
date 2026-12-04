package com.zhhr.vo;

import java.util.Date;

import org.springframework.format.annotation.DateTimeFormat;

public class SecurityRegexRelationBean {

	    private String id;//主键
	    private String security_rule_name;//算法
	    private String element_name;//敏感信息
	 
	    private String description;//描述
	    public String getDescription() {
			return description;
		}
		public void setDescription(String description) {
			this.description = description;
		}
		@DateTimeFormat(pattern="yyyy-MM-dd")
	    private Date LAST_UPDATE_DATE;//修改
	

	    public String getId() {
			return id;
		}
		public void setId(String id) {
			this.id = id;
		}
		public String getSecurity_rule_name() {
			return security_rule_name;
		}
		public void setSecurity_rule_name(String security_rule_name) {
			this.security_rule_name = security_rule_name;
		}
		public String getElement_name() {
			return element_name;
		}
		public void setElement_name(String element_name) {
			this.element_name = element_name;
		}
		public Date getLAST_UPDATE_DATE() {
			return LAST_UPDATE_DATE;
		}
		public void setLAST_UPDATE_DATE(Date lAST_UPDATE_DATE) {
			LAST_UPDATE_DATE = lAST_UPDATE_DATE;
		}
		public String getAttribute8() {
			return attribute8;
		}
		public void setAttribute8(String attribute8) {
			this.attribute8 = attribute8;
		}
		public String getAttribute7() {
			return attribute7;
		}
		public void setAttribute7(String attribute7) {
			this.attribute7 = attribute7;
		}
		public String getAttribute6() {
			return attribute6;
		}
		public void setAttribute6(String attribute6) {
			this.attribute6 = attribute6;
		}
		public String getAttribute5() {
			return attribute5;
		}
		public void setAttribute5(String attribute5) {
			this.attribute5 = attribute5;
		}
		public String getAttribute4() {
			return attribute4;
		}
		public void setAttribute4(String attribute4) {
			this.attribute4 = attribute4;
		}
	
		public String getAttribute9() {
			return attribute9;
		}
		public String getAttribute1() {
			return attribute1;
		}
		public void setAttribute1(String attribute1) {
			this.attribute1 = attribute1;
		}
		public String getAttribute2() {
			return attribute2;
		}
		public void setAttribute2(String attribute2) {
			this.attribute2 = attribute2;
		}
		public String getAttribute3() {
			return attribute3;
		}
		public void setAttribute3(String attribute3) {
			this.attribute3 = attribute3;
		}
		public void setAttribute9(String attribute9) {
			this.attribute9 = attribute9;
		}
		public String getAttribute10() {
			return attribute10;
		}
		public void setAttribute10(String attribute10) {
			this.attribute10 = attribute10;
		}
		private String attribute8;
	    private String attribute7;
	    private String attribute6;
	    private String attribute5;
	    private String attribute4;
	    private String attribute1;
	    private String attribute2;
	    private String attribute3;
	    private String attribute9;
	    private String attribute10;
	   

}
