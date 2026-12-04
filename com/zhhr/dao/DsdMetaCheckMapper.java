package com.zhhr.dao;

import com.zhhr.entity.DsdMetaCheck;

public interface DsdMetaCheckMapper {
    int deleteByPrimaryKey(String id);

    int insert(DsdMetaCheck record);

    int insertSelective(DsdMetaCheck record);

    DsdMetaCheck selectByPrimaryKey(String id);

    int updateByPrimaryKeySelective(DsdMetaCheck record);

    int updateByPrimaryKey(DsdMetaCheck record);
}