package com.zhhr.dao;

import com.zhhr.entity.AutoSubTaskDsd;
import org.apache.ibatis.annotations.Param;

import com.zhhr.entity.AutoTaskDsd;

public interface AutoTaskDsdMapper {
    int deleteByPrimaryKey(String id);

    int insert(AutoTaskDsd record);

    int insertSelective(AutoTaskDsd record);

    AutoTaskDsd selectByPrimaryKey(String id);

    int updateByPrimaryKeySelective(AutoTaskDsd record);

    int updateByPrimaryKey(AutoTaskDsd record);
    
    AutoTaskDsd getAutoDsdTaskByDsdCodeAndExecuteUserId(@Param("dsdCode") String dsdCode,@Param("executeUserId") String executeUserId);

    int updateByDSDCodeSelective(AutoTaskDsd record);
}