package com.zhhr.dao;

import java.util.List;
import java.util.Map;

public interface TaskReportsMapper {

	List<Map<String,Object>> getTaskExecProportion(Map<String,Object> params);

	List<Map<String,Object>> getMonthlyTasks(Map<String,Object> params);
	
	List<Map<String,Object>> getTaskExecDetail(Map<String,Object> params);
	
	List<Map<String,Object>> getDesensQuantityDetail(Map<String,Object> params);
	
	List<Map<String,Object>> getSuccessAndFailure(Map<String,Object> params);
}
