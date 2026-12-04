package com.zhhr.dao;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public interface MethodReportsMapper {

	List<Map<String,Object>> getTemplateProportion(Map<String,Object> params);

	List<Map<String, Object>> getMethodStatistics(Map<String, Object> params);

	List<Map<String, Object>> getMethodUsedStatistics(Map<String, Object> params);

	List<Map<String, Object>> getMinGanStatistics(Map<String, Object> params);
}
