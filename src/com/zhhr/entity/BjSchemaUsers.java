package com.zhhr.entity;

import java.io.Serializable;
import java.util.Date;
import java.util.List;
import java.util.Map;

public class BjSchemaUsers implements Serializable {

	//请求ID
	private String bimRequestId;
	//返回码
	private String resultCode;
	//返信息
	private String message;
	
	//组织机构
	private List<BjOrgs> organization;
	
	//用户信息
	private List<BjUsers> account;

	public String getResultCode() {
		return resultCode;
	}

	public void setResultCode(String resultCode) {
		this.resultCode = resultCode;
	}

	public String getMessage() {
		return message;
	}

	public void setMessage(String message) {
		this.message = message;
	}

	public String getBimRequestId() {
		return bimRequestId;
	}

	public void setBimRequestId(String bimRequestId) {
		this.bimRequestId = bimRequestId;
	}

	public List<BjOrgs> getOrganization() {
		return organization;
	}

	public void setOrganization(List<BjOrgs> organization) {
		this.organization = organization;
	}

	public List<BjUsers> getAccount() {
		return account;
	}

	public void setAccount(List<BjUsers> account) {
		this.account = account;
	}
	
	
	
	


}