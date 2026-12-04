package com.zhhr.vo;

import java.util.List;
import java.util.Map;

public class DbLink {
	/**
	 * 00 成功 01 失败
	 */
	private String code;
	private String message;
	private List<Map> list;
	public String getCode() {
		return code;
	}
	public void setCode(String code) {
		this.code = code;
	}
	public String getMessage() {
		return message;
	}
	public void setMessage(String message) {
		this.message = message;
	}
	public List<Map> getList() {
		return list;
	}
	public void setList(List<Map> list) {
		this.list = list;
	}
	
}
