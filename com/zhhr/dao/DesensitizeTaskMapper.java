package com.zhhr.dao;

import java.util.List;
import java.util.Map;

import com.zhhr.entity.DesensitizeTask;

public interface DesensitizeTaskMapper {
	
	public int insertDesensitizeTask(DesensitizeTask task);
	
	public int updateTask(DesensitizeTask task);
	
	public List<DesensitizeTask> queryTaskList(Map<String, Object> paramMap);
	
	public DesensitizeTask queryTaskById(String id);
	
	public void batchDeleteByTaskId(String[] taskIds);
	
	
	public List<DesensitizeTask> queryTaskListByMap(DesensitizeTask desensitizeTask);
	
	public List<DesensitizeTask> queryTaskListByTask(DesensitizeTask desensitizeTask);
	

}
