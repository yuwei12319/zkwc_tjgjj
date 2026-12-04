package com.zhhr.dao;

import com.zhhr.entity.CompareDsdMetaResult;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface CompareDsdMetaResultMapper {
    int deleteByPrimaryKey(String id);

    int insert(CompareDsdMetaResult record);

    int insertSelective(CompareDsdMetaResult record);

    CompareDsdMetaResult selectByPrimaryKey(String id);

    int updateByPrimaryKeySelective(CompareDsdMetaResult record);

    int updateByPrimaryKey(CompareDsdMetaResult record);

    int batchInsert(@Param("list") List<CompareDsdMetaResult> recordList);
}