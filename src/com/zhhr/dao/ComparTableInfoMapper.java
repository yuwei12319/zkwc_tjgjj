package com.zhhr.dao;

import java.util.List;

import com.zhhr.entity.ComparTableInfo;

public interface ComparTableInfoMapper {
    int deleteByPrimaryKey(String id);

    int insert(ComparTableInfo record);

    int insertSelective(ComparTableInfo record);

    ComparTableInfo selectByPrimaryKey(String id);

    int updateByPrimaryKeySelective(ComparTableInfo record);

    int updateByPrimaryKey(ComparTableInfo record);
    
    int deleteByTaskId(String id);
      
    List<ComparTableInfo> getDifferenceTabStructure(ComparTableInfo record);
}