package com.zhhr.service;

import java.util.List;

import com.github.pagehelper.PageInfo;
import com.zhhr.entity.Task;
import com.zhhr.entity.TaskTabownerRelation;
import com.zhhr.vo.TaskBean;

public interface ParameterPluginService {
	// 获取任务准备分组
	public PageInfo<TaskBean> getSubTaskPage(
			String taskName,
				String sOrtName,
				String status,
				String enforceStartDate,
				String enforceEndDate,
				String sOrt,
				String taskType,
				String userId,
				String sort2,
				String order);

	// 任务分组
	public int addOrUpdate(
			String taskName,
				String sOrtName,
				String status,
				String enforceStartDate,
				String enforceEndDate,
				String sOrt,
				String taskType,
				String userId,
				String sort2,
				String order,
				String para,
				String taskId);

	// 获取table
	public int getTabledataByid(String id);

	// 是否是父id
	public boolean isParentTaskid(String taskId);

	// 是否是子id
	public boolean isSubsetTaskid(String taskId);

	// 获取父id
	public String getParentId(String taskId);

	// 是否执行中
	public int isRunningBytaskid(String taskId);

	// 获取所有子id
	public List<String> getSubsetTaskid(String taskId);

	// 获取所有table-taskid
	public List<String> getTableTaskid(String taskId);

	public Task selectByPrimaryKey(String taskId);

	public int insertTask(Task task);

	public int deleteTaskById(String string);

	public int updateTabletaskidByTaskid(String parentid, List<String> tableTaskid, String string);

	// public int updateTabletaskidByTaskid(List<String> tableTaskid, String
	// string);
	// 关系 源目标
	public List<TaskTabownerRelation> getTaskTabownerRelationByTaskId(String taskId);

	public int insert(TaskTabownerRelation taskTabownerRelation);

	public int deletetasktabownerrealation(String id);

	// 判断状态
	public List<Integer> checkBytaskid(String parentid);

	public List<TaskTabownerRelation> getTaskTabownerRelationByTaskIds(String taskId);
    //170915  按大小排序分组
	public int _addOrUpdate(
			String taskName,
				String sOrtName,
				String status,
				String enforceStartDate,
				String enforceEndDate,
				String sOrt,
				String taskType,
				String userId,
				String sort2,
				String order,
				String para,
				String taskId);

}
