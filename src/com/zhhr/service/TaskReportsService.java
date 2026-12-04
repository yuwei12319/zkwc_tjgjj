package com.zhhr.service;

import java.util.List;
import java.util.Map;

public interface TaskReportsService {
	public List<Map<String,Object>> getTaskExecProportion(Map<String,Object> params);

	public List<Map<String, Object>> getMonthlyTasks(Map<String, Object> params);
	
	public List<Map<String,Object>> getTaskExecDetail(Map<String, Object> params);
	
	public List<Map<String,Object>> getDesensQuantityDetail(Map<String, Object> params);

	public List<Map<String,Object>> getSuccessAndFailure(Map<String, Object> params);
}
