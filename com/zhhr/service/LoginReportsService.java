package com.zhhr.service;

import java.util.List;
import java.util.Map;

import com.github.pagehelper.PageInfo;

public interface LoginReportsService {
	public List<Map<String,Object>> getUserOperation(Map<String,Object> params);

	public List<Map<String, Object>> getloginProportion(Map<String, Object> params);

	public PageInfo<Map<String,Object>> getTaskDetailByUserId(Map<String, Object> params);
}
