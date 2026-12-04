package com.zhhr.vo;

public class DataManager {
	private String name;//名称
	private String sourceTargetId;//源目标ID
	private String dataSourceIp;//数据源
	private String dataType;//数据库类型
	private String userCount;//用户数	
	private String charSet;//字符集	
	private String connStatus;//连接状态
	public String getConnStatus() {
		return connStatus;
	}
	public void setConnStatus(String connStatus) {
		this.connStatus = connStatus;
	}
	public String getSourceTargetId() {
		return sourceTargetId;
	}
	public void setSourceTargetId(String sourceTargetId) {
		this.sourceTargetId = sourceTargetId;
	}
	public String getDataSourceIp() {
		return dataSourceIp;
	}
	public void setDataSourceIp(String dataSourceIp) {
		this.dataSourceIp = dataSourceIp;
	}
	public String getName() {
		return name;
	}
	public void setName(String name) {
		this.name = name;
	}
	public String getDataType() {
		return dataType;
	}
	public void setDataType(String dataType) {
		this.dataType = dataType;
	}
	public String getCharSet() {
		return charSet;
	}
	public void setCharSet(String charSet) {
		this.charSet = charSet;
	}
	public String getUserCount() {
		return userCount;
	}
	public void setUserCount(String userCount) {
		this.userCount = userCount;
	}	
}
