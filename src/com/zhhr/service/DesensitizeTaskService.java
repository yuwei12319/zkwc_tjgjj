package com.zhhr.service;

import java.util.List;
import java.util.Map;

import com.zhhr.entity.DesensitizeTask;
import com.zhhr.entity.Users;

public interface DesensitizeTaskService {
	
	/**
	 * 新增脱敏任务
	 * @param task
	 * @param user
	 * @return
	 */
	public int addTask(DesensitizeTask task);
	
	/**
	 * 修改任务
	 * @param paramMap
	 */
	public int editTask(DesensitizeTask task);
	
	/**
	 * 获取任务列表
	 * @return
	 */
	public List<DesensitizeTask> getTaskList(Map<String, Object> param);
	
	/**
	 * 依据ID获取任务
	 * @param id
	 * @return
	 */
	public DesensitizeTask getTaskById(String id);
	
	/**
	 * 批量删除
	 * @param taskIds
	 */
	public void batchDeleteByTaskId(String taskIds);
	
	/**
	 * 通过Map获取审批任务List
	 * @param param
	 * @return
	 */
	public List<DesensitizeTask> getTaskListByMap(DesensitizeTask desensitizeTask);
	
	
	/**
	 * 通过DesensitizeTask获取审批任务List
	 * @param param
	 * @return
	 */
	public List<DesensitizeTask> getTaskListByTask(DesensitizeTask desensitizeTask);
	

}
