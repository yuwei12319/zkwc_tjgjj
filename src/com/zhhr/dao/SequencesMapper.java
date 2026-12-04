package com.zhhr.dao;

import org.apache.ibatis.annotations.Param;

import com.zhhr.entity.Sequences;

public interface SequencesMapper {
    int deleteByPrimaryKey(String tableName);

    int insert(Sequences record);

    int insertSelective(Sequences record);

    Sequences selectByPrimaryKey(String tableName);

    int updateByPrimaryKeySelective(Sequences record);

    int updateByPrimaryKey(Sequences record);
    //修改当前序列值
    int updateCurrvalByTable(@Param("tableName")String tableName,@Param("currVal")String currVal);
}