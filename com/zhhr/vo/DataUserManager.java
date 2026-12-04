package com.zhhr.vo;

public class DataUserManager {
	private String sourceTargetId;//ID
	private String dataUserName;//用户名	
	private String dataUserState;//用户状态
	private String userTableSpace;//用户默认表空间
	private String userTempTableSpace;//用户临时表空间
	private String tableSpaceSize;//表空间大小
	public String getDataUserName() {
		return dataUserName;
	}
	public void setDataUserName(String dataUserName) {
		this.dataUserName = dataUserName;
	}
	public String getDataUserState() {
		return dataUserState;
	}
	public void setDataUserState(String dataUserState) {
		this.dataUserState = dataUserState;
	}
	public String getUserTableSpace() {
		return userTableSpace;
	}
	public void setUserTableSpace(String userTableSpace) {
		this.userTableSpace = userTableSpace;
	}
	public String getUserTempTableSpace() {
		return userTempTableSpace;
	}
	public void setUserTempTableSpace(String userTempTableSpace) {
		this.userTempTableSpace = userTempTableSpace;
	}
	public String getTableSpaceSize() {
		return tableSpaceSize;
	}
	public void setTableSpaceSize(String tableSpaceSize) {
		this.tableSpaceSize = tableSpaceSize;
	}
	public String getSourceTargetId() {
		return sourceTargetId;
	}
	public void setSourceTargetId(String sourceTargetId) {
		this.sourceTargetId = sourceTargetId;
	}	
}
