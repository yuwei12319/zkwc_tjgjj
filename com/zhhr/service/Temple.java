package com.zhhr.service;

import javax.servlet.http.HttpServletRequest;

public interface Temple {
	public String  creatTemplate(String userId);
	public int moveSecurityRules(HttpServletRequest request);
	public int moveElementSearchDetails(HttpServletRequest request);
}
