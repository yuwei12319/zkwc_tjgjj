package com.zhhr.dao;

import com.zhhr.entity.DsdMetaCheckResult;

public interface DsdMetaCheckResultMapper {
    int deleteByPrimaryKey(String id);

    int insert(DsdMetaCheckResult record);

    int insertSelective(DsdMetaCheckResult record);

    DsdMetaCheckResult selectByPrimaryKey(String id);

    int updateByPrimaryKeySelective(DsdMetaCheckResult record);

    int updateByPrimaryKey(DsdMetaCheckResult record);
}