package com.zhhr.dao;

import java.util.List;

import org.apache.ibatis.annotations.Param;

import com.zhhr.entity.TaskTabownerRelation;

public interface TaskTabownerRelationMapper {
    int deleteByPrimaryKey(String id);

    int insert(TaskTabownerRelation record);

    int insertSelective(TaskTabownerRelation record);

    TaskTabownerRelation selectByPrimaryKey(String id);

    int updateByPrimaryKeySelective(TaskTabownerRelation record);

    int updateByPrimaryKey(TaskTabownerRelation record);
    
    //通过taskId 查找用户关系
    List<TaskTabownerRelation> getTaskTabownerRelationByTaskId(@Param("taskId")String taskId);
    //删除关系通过任务Id
    int deleteByTaskId(String idArr[]);

	int deletetasktabownerrealation(String id);
    //查关系组
	List<TaskTabownerRelation> getTaskTabownerRelationByTaskIds(@Param("taskId")String taskId);

}