package com.zhhr.service;

import java.util.List;
import java.util.Map;

import com.zhhr.entity.AutoTaskDsd;
import com.zhhr.entity.Task;
import com.zhhr.entity.Users;
import com.zhhr.entity_http.AutoDsdSourceTask;
import com.zhhr.entity_http.AutoDsdTask;

public interface AutoMaskingTaskService {
	public Map<String,Object> AutoAddMaskingTask(List<AutoDsdSourceTask> tasks,String dsdCode,
			Users user,AutoDsdTask autoTasks,String realPath);
	
	public void preExcuteTask(List<Task> tasks,Users user,String realPath);
	
	//创建自动脱敏任务
	public void createAutoDsdTask(AutoDsdTask AutoDsdTask,Users user) throws Exception ;
	
	//通过导数单编号和执行人查询自动脱敏任务
	public AutoTaskDsd getAutoDsdTaskByDsdCodeAndExecuteUserId(AutoDsdTask AutoDsdTask) ;
	
	
	public List<Task> getTasksByDsdCodeAndExecuteUserId(AutoDsdTask AutoDsdTask) ;

	public List<Map> getErrorTaskMailMaps();

	public List<Map> getTaskMaps();

	public List<Map> getTaskMapsByDsdCodes(String dsdCodes);

	public int updateAutoTaskState(String dsdcode,String executeUserId);
}
