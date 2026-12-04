package com.zhhr.dao;

import java.util.List;
import java.util.Map;

public interface LoginReportsMapper {

	List<Map<String,Object>> getUserOperation(Map<String,Object> params);

	List<Map<String, Object>> getloginProportion(Map<String, Object> params);

	List<Map<String, Object>> getTaskDetailByUserId(Map<String, Object> params);
	
}
