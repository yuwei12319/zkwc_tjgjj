package com.zhhr.dao;

import java.util.List;

import org.apache.ibatis.annotations.Param;

import com.zhhr.entity.AutoSubTaskDsd;

public interface AutoSubTaskDsdMapper {
    int deleteByPrimaryKey(String id);

    int insert(AutoSubTaskDsd record);

    int insertSelective(AutoSubTaskDsd record);

    AutoSubTaskDsd selectByPrimaryKey(String id);
    
    List<AutoSubTaskDsd> selectListByTaskDsdId(@Param("auto_task_dsd_id") String auto_task_dsd_id);
    
    AutoSubTaskDsd selectListByTaskDsdIdExeidTaskId(@Param("dsd_code") String dsd_code,@Param("executeUserId") String executeUserId,@Param("task_id") String task_id);

    List<AutoSubTaskDsd> selectErrorListByTaskDsdIdExeidTaskId(@Param("dsd_code") String dsd_code,@Param("executeUserId") String executeUserId);

    int updateByPrimaryKeySelective(AutoSubTaskDsd record);

    int updateByPrimaryKey(AutoSubTaskDsd record);

    int updateByAutoTaskIdAndTargetId(AutoSubTaskDsd record);

}