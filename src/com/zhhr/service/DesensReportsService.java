package com.zhhr.service;

import java.util.List;
import java.util.Map;

public interface DesensReportsService {
	public List<Map<String,Object>> getDesensTableProp(Map<String,Object> params);
	
	public List<Map<String,Object>> getSuccessAndFailureDesensTable(Map<String,Object> params);
	
	public List<Map<String,Object>> getTableTaskDetailByUserId(Map<String,Object> params);
}
