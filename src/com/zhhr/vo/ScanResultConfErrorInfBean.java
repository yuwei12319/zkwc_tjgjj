package com.zhhr.vo;

import java.util.Date;

import org.springframework.format.annotation.DateTimeFormat;

public class ScanResultConfErrorInfBean {

	    private String scanTaskId;//扫描主键
	    private String tabowner;//表所有者
	    private String tablename;//表明
	    private String executeSql;//执行语句
	    private String exceptioninf;//原因
	    private String businessType;//类型
	    private String description;//描述
	    @DateTimeFormat(pattern="yyyy-MM-dd")
	    private Date lastUpdateDate;//修改
	    private String lastUpdatedBy;//依据
	    @DateTimeFormat(pattern="yyyy-MM-dd")
	    private Date creationDate;//创建
	    private String createdBy;//依据
	    private String attribute8;
	    private String attribute7;
	    private String attribute6;
	    private String attribute5;
	    private String attribute4;
	    private String attribute11;
	    private String attribute12;
	    private String attribute13;
	    private String attribute9;
	    private String attribute10;
	    private  String scanTaskName;
		public String getScanTaskId() {
			return scanTaskId;
		}
		public String getScanTaskName() {
			return scanTaskName;
		}
		public void setScanTaskName(String scanTaskName) {
			this.scanTaskName = scanTaskName;
		}
		public void setScanTaskId(String scanTaskId) {
			this.scanTaskId = scanTaskId;
		}
		public String getTabowner() {
			return tabowner;
		}
		public void setTabowner(String tabowner) {
			this.tabowner = tabowner;
		}
		public String getTablename() {
			return tablename;
		}
		public void setTablename(String tablename) {
			this.tablename = tablename;
		}
		public String getExecuteSql() {
			return executeSql;
		}
		public void setExecuteSql(String executeSql) {
			this.executeSql = executeSql;
		}
		public String getExceptioninf() {
			return exceptioninf;
		}
		public void setExceptioninf(String exceptioninf) {
			this.exceptioninf = exceptioninf;
		}
		public String getBusinessType() {
			return businessType;
		}
		public void setBusinessType(String businessType) {
			this.businessType = businessType;
		}
		public String getDescription() {
			return description;
		}
		public void setDescription(String description) {
			this.description = description;
		}
		public Date getLastUpdateDate() {
			return lastUpdateDate;
		}
		public void setLastUpdateDate(Date lastUpdateDate) {
			this.lastUpdateDate = lastUpdateDate;
		}
		public String getLastUpdatedBy() {
			return lastUpdatedBy;
		}
		public void setLastUpdatedBy(String lastUpdatedBy) {
			this.lastUpdatedBy = lastUpdatedBy;
		}
		public Date getCreationDate() {
			return creationDate;
		}
		public void setCreationDate(Date creationDate) {
			this.creationDate = creationDate;
		}
		public String getCreatedBy() {
			return createdBy;
		}
		public void setCreatedBy(String createdBy) {
			this.createdBy = createdBy;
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
		public String getAttribute11() {
			return attribute11;
		}
		public void setAttribute11(String attribute11) {
			this.attribute11 = attribute11;
		}
		public String getAttribute12() {
			return attribute12;
		}
		public void setAttribute12(String attribute12) {
			this.attribute12 = attribute12;
		}
		public String getAttribute13() {
			return attribute13;
		}
		public void setAttribute13(String attribute13) {
			this.attribute13 = attribute13;
		}
		public String getAttribute9() {
			return attribute9;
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



}
