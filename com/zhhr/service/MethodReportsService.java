package com.zhhr.service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.github.pagehelper.PageInfo;

public interface MethodReportsService {
	
	public List<Map<String,Object>> getTemplateProportion(Map<String,Object> params);
	
	public List<Map<String,Object>> getMethodStatistics(Map<String,Object> params);
	
	public PageInfo<Map<String, Object>> getMethodUsedStatistics(Map<String,Object> params);

	public List<Map<String,Object>> getMinGanStatistics(Map<String,Object> params);


}
