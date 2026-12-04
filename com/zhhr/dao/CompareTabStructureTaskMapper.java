package com.zhhr.dao;

import com.zhhr.entity.ComparTableInfo;
import com.zhhr.entity.CompareTabStructureTask;

public interface CompareTabStructureTaskMapper {
    int deleteByPrimaryKey(String id);

    int insert(CompareTabStructureTask record);

    int insertSelective(CompareTabStructureTask record);

    CompareTabStructureTask selectByPrimaryKey(String id);

    int updateByPrimaryKeySelective(CompareTabStructureTask record);

    int updateByPrimaryKey(CompareTabStructureTask record);
    
    int deleteByTaskId(String task_id);
    
    int updateByTaskId(CompareTabStructureTask record);
    
    CompareTabStructureTask selectByTaskId(String TaskId);
    
}