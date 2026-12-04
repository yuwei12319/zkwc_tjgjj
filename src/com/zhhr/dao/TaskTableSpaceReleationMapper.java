package com.zhhr.dao;

import java.util.List;

import com.zhhr.entity.TaskTableSpaceReleation;

public interface TaskTableSpaceReleationMapper {
    int deleteByPrimaryKey(String id);

    int insert(TaskTableSpaceReleation record);

    int insertSelective(TaskTableSpaceReleation record);

    TaskTableSpaceReleation selectByPrimaryKey(String id);

    int updateByPrimaryKeySelective(TaskTableSpaceReleation record);

    int updateByPrimaryKey(TaskTableSpaceReleation record);
    
    List<TaskTableSpaceReleation> getTableSpaceByTaskId(String taskId);
    
    int deleteByTaskId(String taskId);
}