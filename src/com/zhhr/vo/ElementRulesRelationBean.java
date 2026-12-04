package com.zhhr.vo;

import java.util.Date;

import org.springframework.format.annotation.DateTimeFormat;

public class ElementRulesRelationBean {

	private String ID;//主键
	private String SECURITYRULEID;//外键
	private String ELEMENTID;//外键
	private Integer STATUS;
	public String getID() {
		return ID;
	}
	public void setID(String iD) {
		ID = iD;
	}

	
	public Integer getSTATUS() {
		return STATUS;
	}
	public void setSTATUS(Integer sTATUS) {
		STATUS = sTATUS;
	}
	public String getCREATED_BY() {
		return CREATED_BY;
	}
	public void setCREATED_BY(String cREATED_BY) {
		CREATED_BY = cREATED_BY;
	}

	public String getLAST_UPDATED_BY() {
		return LAST_UPDATED_BY;
	}
	public void setLAST_UPDATED_BY(String lAST_UPDATED_BY) {
		LAST_UPDATED_BY = lAST_UPDATED_BY;
	}

	public String getDESCRIPTION() {
		return DESCRIPTION;
	}
	public Date getCREATION_DATE() {
		return CREATION_DATE;
	}
	public void setCREATION_DATE(Date cREATION_DATE) {
		CREATION_DATE = cREATION_DATE;
	}
	public Date getLAST_UPDATE_DATE() {
		return LAST_UPDATE_DATE;
	}
	public void setLAST_UPDATE_DATE(Date lAST_UPDATE_DATE) {
		LAST_UPDATE_DATE = lAST_UPDATE_DATE;
	}
	public void setDESCRIPTION(String dESCRIPTION) {
		DESCRIPTION = dESCRIPTION;
	}
	public String getATTRIBUTE1() {
		return ATTRIBUTE1;
	}
	public void setATTRIBUTE1(String aTTRIBUTE1) {
		ATTRIBUTE1 = aTTRIBUTE1;
	}
	public String getATTRIBUTE2() {
		return ATTRIBUTE2;
	}
	public void setATTRIBUTE2(String aTTRIBUTE2) {
		ATTRIBUTE2 = aTTRIBUTE2;
	}
	public String getATTRIBUTE3() {
		return ATTRIBUTE3;
	}
	public void setATTRIBUTE3(String aTTRIBUTE3) {
		ATTRIBUTE3 = aTTRIBUTE3;
	}
	public String getATTRIBUTE4() {
		return ATTRIBUTE4;
	}
	public void setATTRIBUTE4(String aTTRIBUTE4) {
		ATTRIBUTE4 = aTTRIBUTE4;
	}
	public String getATTRIBUTE5() {
		return ATTRIBUTE5;
	}
	public void setATTRIBUTE5(String aTTRIBUTE5) {
		ATTRIBUTE5 = aTTRIBUTE5;
	}
	public String getATTRIBUTE6() {
		return ATTRIBUTE6;
	}
	public void setATTRIBUTE6(String aTTRIBUTE6) {
		ATTRIBUTE6 = aTTRIBUTE6;
	}
	public String getATTRIBUTE7() {
		return ATTRIBUTE7;
	}
	public void setATTRIBUTE7(String aTTRIBUTE7) {
		ATTRIBUTE7 = aTTRIBUTE7;
	}
	public String getATTRIBUTE8() {
		return ATTRIBUTE8;
	}
	public void setATTRIBUTE8(String aTTRIBUTE8) {
		ATTRIBUTE8 = aTTRIBUTE8;
	}
	public String getATTRIBUTE9() {
		return ATTRIBUTE9;
	}
	public void setATTRIBUTE9(String aTTRIBUTE9) {
		ATTRIBUTE9 = aTTRIBUTE9;
	}
	public String getSECURITYRULEID() {
		return SECURITYRULEID;
	}
	public void setSECURITYRULEID(String sECURITYRULEID) {
		SECURITYRULEID = sECURITYRULEID;
	}
	public String getELEMENTID() {
		return ELEMENTID;
	}
	public void setELEMENTID(String eLEMENTID) {
		ELEMENTID = eLEMENTID;
	}
	public String getATTRIBUTE10() {
		return ATTRIBUTE10;
	}
	public void setATTRIBUTE10(String aTTRIBUTE10) {
		ATTRIBUTE10 = aTTRIBUTE10;
	}
	private String CREATED_BY;
	// @DateTimeFormat(pattern="yyyy-MM-dd")
	private Date CREATION_DATE;//
	private String LAST_UPDATED_BY;
	// @DateTimeFormat(pattern="yyyy-MM-dd")
	private Date LAST_UPDATE_DATE;//
	private String DESCRIPTION;
	private String ATTRIBUTE1;
	private String ATTRIBUTE2;
	private String ATTRIBUTE3;
	private String ATTRIBUTE4;
	private String ATTRIBUTE5;
	private String ATTRIBUTE6;
	private String ATTRIBUTE7;
	private String ATTRIBUTE8;
	private String ATTRIBUTE9;
	private String ATTRIBUTE10;
}
