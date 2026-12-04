package com.zhhr.service.imp;

import java.util.List;
import java.util.Map;

import javax.annotation.Resource;

import org.springframework.stereotype.Service;

import com.zhhr.dao.TaskReportsMapper;
import com.zhhr.service.TaskReportsService;

@Service("taskReportsService")
public class TaskReportsServiceImpl implements TaskReportsService {
	
	@Resource
	private TaskReportsMapper taskReportsMapper;

	@Override
	public List<Map<String,Object>> getTaskExecProportion(Map<String,Object> params) {
		return taskReportsMapper.getTaskExecProportion(params);
	}

	@Override
	public List<Map<String,Object>> getMonthlyTasks(Map<String,Object> params) {
		return taskReportsMapper.getMonthlyTasks(params);
	}

	@Override
	public List<Map<String,Object>> getTaskExecDetail(Map<String,Object> params) {
		return taskReportsMapper.getTaskExecDetail(params);
	}
	
	@Override
	public List<Map<String,Object>> getDesensQuantityDetail(Map<String,Object> params) {
		return taskReportsMapper.getDesensQuantityDetail(params);
	}
	
	@Override
	public List<Map<String,Object>> getSuccessAndFailure(Map<String,Object> params) {
		return taskReportsMapper.getSuccessAndFailure(params);
	}
	/*
	@Override
	public PageInfo<HashMap<String,Object>> getTaskDetailByUserId(
			Map<String, Object> params) {
		List<HashMap<String,Object>> list = loginReportsMapper.getTaskDetailByUserId(params);
		PageInfo<HashMap<String,Object>> pageinfo = new PageInfo<HashMap<String,Object>>(list);
		//pageinfo.setTotal(loginReportsMapper.getTaskDetailTotal(params));
		return pageinfo;
	}
	*/
}
