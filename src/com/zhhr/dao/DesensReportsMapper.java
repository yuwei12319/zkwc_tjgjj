package com.zhhr.dao;

import java.util.List;
import java.util.Map;

public interface DesensReportsMapper {

	List<Map<String,Object>> getDesensTableProp(Map<String,Object> params);
	
	List<Map<String,Object>> getSuccessAndFailureDesensTable(Map<String,Object> params);
	
	List<Map<String,Object>> getTableTaskDetailByUserId(Map<String,Object> params);

}
