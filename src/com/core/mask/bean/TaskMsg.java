package com.core.mask.bean;

import java.io.Serializable;

public class TaskMsg  implements  Serializable {
	
	
	/**
	 * 
	 */
	private static final long serialVersionUID = 1L;

	public boolean success;
	
	public String  msg;
	
	private String retCode;//返回码0000-9999[0000,0001为成功;其他为失败]
	
	private String retMessage;//返回信息
	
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

	public boolean isSuccess() {
		return success;
	}

	public void setSuccess(boolean success) {
		this.success = success;
	}

	public String getMsg() {
		return msg;
	}

	public void setMsg(String msg) {
		this.msg = msg;
	}
	

}
