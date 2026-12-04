package com.zhhr.vo;

public class TableUserManager {
	private String sourceTargetId;//ID
	private String tableUser;//表所属用户
	private String tableName;//表名称
	public String getSourceTargetId() {
		return sourceTargetId;
	}
	public void setSourceTargetId(String sourceTargetId) {
		this.sourceTargetId = sourceTargetId;
	}	
	public String getTableUser() {
		return tableUser;
	}
	public void setTableUser(String tableUser) {
		this.tableUser = tableUser;
	}
	public String getTableName() {
		return tableName;
	}
	public void setTableName(String tableName) {
		this.tableName = tableName;
	}
}
