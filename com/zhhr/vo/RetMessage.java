package com.zhhr.vo;

import java.util.List;

import com.zhhr.entity.Users;

public class RetMessage {
	
	//返回码
	private String retCode;
	//返回信息
	private String retMessage;
	//用户信息
	private Users users;
	
	private List<String> retMsgList;

	public List<String> getRetMsgList() {
		return retMsgList;
	}

	public void setRetMsgList(List<String> retMsgList) {
		this.retMsgList = retMsgList;
	}

	public Users getUsers() {
		return users;
	}

	public void setUsers(Users users) {
		this.users = users;
	}

	public String getRetCode() {
		return retCode;
	}

	public void setRetCode(String retCode) {
		this.retCode = retCode;
	}

	public String getRetMessage() {
		return retMessage;
	}

	public void setRetMessage(String retMessage) {
		this.retMessage = retMessage;
	}

	/**
	 * @param args
	 */
	public static void main(String[] args) {
		// TODO Auto-generated method stub

	}

}
