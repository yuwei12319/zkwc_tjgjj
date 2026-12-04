package com.zhhr.dao;

import java.util.List;

import org.apache.ibatis.annotations.Param;

import com.zhhr.entity.CheckDiffTable;
import com.zhhr.entity.TaskHis;

public interface TaskHisMapper {
    int deleteByPrimaryKey(String id);

    int insert(TaskHis record);

    int insertSelective(TaskHis record);

    TaskHis selectByPrimaryKey(String id);

    int updateByPrimaryKeySelective(TaskHis record);

    int updateByPrimaryKey(TaskHis record);
    //通过条件查询
    List<TaskHis> getTaskHisByContition(@Param("taskHis")TaskHis taskHis);
    //通过任务ID删除
    int deleteByTaskId(@Param("taskId")String taskId);
    //查询差异表
	List<CheckDiffTable> getTaskDiffTable(String taskId);
}