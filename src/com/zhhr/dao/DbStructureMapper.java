package com.zhhr.dao;

import java.util.List;

import org.apache.ibatis.annotations.Param;


import com.zhhr.entity.DbStructure;

public interface DbStructureMapper {
    int deleteByPrimaryKey(String id);

    int insert(DbStructure record);

    int insertSelective(DbStructure record);

    DbStructure selectByPrimaryKey(String id);

    int updateByPrimaryKeySelective(DbStructure record);

    int updateByPrimaryKey(DbStructure record);
    //通过taskid得到任务表list
    List<DbStructure> getDbStructureById(@Param("id")String id);
    
}