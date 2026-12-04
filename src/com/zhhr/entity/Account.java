package com.zhhr.entity;

import java.io.Serializable;

public class Account  implements Serializable {
	
	
	/*{"ATTRIBUTE2":"",
		"USER_PHONE":"15311779699",
		"bimRequestId":"23b9d276216f42b8b847debbe9afed56",
		"USER_EMAIL":"liujia4@bankofbeijing.com.cn",
		"loginName":"021230",
		"fullName":"刘剑1",
		"bimRemotePwd":"password",
		"orgId":"26b4b050b28249438df6637020ecb5f8",
		"bimRemoteUser":"MDSadmin",
		"_uid_":"3ebcf67b20f640e887c61d246d23fa8a",
		"bimUid":"3ebcf67b20f640e887c61d246d23fa8a"}*/
	
	
	private String orgId;
	private String loginName;
	private String fullName;
	private String uid;
	
	private String DESCRIPTION="DESCRIPTION";
	private String ATTRIBUTE1="ATTRIBUTE1";
	private String ATTRIBUTE2="ATTRIBUTE2";
	
	
	private String USER_PHONE;
	
	private String USER_EMAIL;
	
	
	
	public String getUSER_PHONE() {
		return USER_PHONE;
	}
	public void setUSER_PHONE(String uSERPHONE) {
		USER_PHONE = uSERPHONE;
	}
	public String getUSER_EMAIL() {
		return USER_EMAIL;
	}
	public void setUSER_EMAIL(String uSEREMAIL) {
		USER_EMAIL = uSEREMAIL;
	}
	public String getDESCRIPTION() {
		return DESCRIPTION;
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
	public String getOrgId() {
		return orgId;
	}
	public void setOrgId(String orgId) {
		this.orgId = orgId;
	}
	public String getLoginName() {
		return loginName;
	}
	public void setLoginName(String loginName) {
		this.loginName = loginName;
	}
	public String getFullName() {
		return fullName;
	}
	public void setFullName(String fullName) {
		this.fullName = fullName;
	}
	public String getUid() {
		return uid;
	}
	public void setUid(String uid) {
		this.uid = uid;
	}
	

}
