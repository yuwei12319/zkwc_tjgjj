package com.zhhr.vo;

import org.springframework.format.annotation.DateTimeFormat;

public class TableTaskErrorinfoBean {

	private String tableId;//表id
	private String tableowner;//所有者
	private String tablename;//
	private String tmptablename;
	private String insertsql;
	private String querysql;
	private String threadcount;
	private String submitcount;
	private String submitbatch;
	private String exceptioninf;
	private String businessType;
	 @DateTimeFormat(pattern="yyyy-MM-dd")
	private String creationDate;
	public String getTableId() {
		return tableId;
	}
	public void setTableId(String tableId) {
		this.tableId = tableId;
	}
	public String getTableowner() {
		return tableowner;
	}
	public void setTableowner(String tableowner) {
		this.tableowner = tableowner;
	}
	public String getTablename() {
		return tablename;
	}
	public void setTablename(String tablename) {
		this.tablename = tablename;
	}
	public String getTmptablename() {
		return tmptablename;
	}
	public void setTmptablename(String tmptablename) {
		this.tmptablename = tmptablename;
	}
	public String getInsertsql() {
		return insertsql;
	}
	public void setInsertsql(String insertsql) {
		this.insertsql = insertsql;
	}
	public String getQuerysql() {
		return querysql;
	}
	public void setQuerysql(String querysql) {
		this.querysql = querysql;
	}
	public String getThreadcount() {
		return threadcount;
	}
	public void setThreadcount(String threadcount) {
		this.threadcount = threadcount;
	}
	public String getSubmitcount() {
		return submitcount;
	}
	public void setSubmitcount(String submitcount) {
		this.submitcount = submitcount;
	}
	public String getSubmitbatch() {
		return submitbatch;
	}
	public void setSubmitbatch(String submitbatch) {
		this.submitbatch = submitbatch;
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
	public String getCreationDate() {
		return creationDate;
	}
	public void setCreationDate(String creationDate) {
		this.creationDate = creationDate;
	}
	
}
