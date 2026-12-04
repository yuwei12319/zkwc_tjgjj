package com.zhhr.entity;

import java.io.Serializable;
import java.util.Date;
import java.util.List;
import java.util.Map;

public class BjSchemaServiceVo implements Serializable {

	//请求ID
	private String bimRequestId;
	//密码
	private String bimRemotePwd;
	//用户名
	private String bimRemoteUser;
	public String getBimRequestId() {
		return bimRequestId;
	}
	public void setBimRequestId(String bimRequestId) {
		this.bimRequestId = bimRequestId;
	}
	public String getBimRemotePwd() {
		return bimRemotePwd;
	}
	public void setBimRemotePwd(String bimRemotePwd) {
		this.bimRemotePwd = bimRemotePwd;
	}
	public String getBimRemoteUser() {
		return bimRemoteUser;
	}
	public void setBimRemoteUser(String bimRemoteUser) {
		this.bimRemoteUser = bimRemoteUser;
	}
	
	

}