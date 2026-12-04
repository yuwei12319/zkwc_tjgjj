package com.zhhr.service;

import java.util.List;

import com.zhhr.entity.CheckDiffTable;
import com.zhhr.entity.TaskHis;

public interface OperationHistoryService {
	/**
	 * 通过条件查询
	 */
	public List<TaskHis> getTaskHisByContition(TaskHis taskHis);
    //查询差异表
	public List<CheckDiffTable> getTaskDiffTable(String taskId);
}
