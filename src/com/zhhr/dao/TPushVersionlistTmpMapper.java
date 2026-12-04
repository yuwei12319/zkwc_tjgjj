package com.zhhr.dao;

import com.zhhr.entity.TPushVersionlistTmp;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface TPushVersionlistTmpMapper {
    int insert(TPushVersionlistTmp record);

    int insertSelective(TPushVersionlistTmp record);

    int batchInsert(@Param("list") List<TPushVersionlistTmp> recordList);

    int deleteByVersionId(@Param("versionId") String versionId);

    List<TPushVersionlistTmp> selectByVersionId(@Param("versionId") String versionId);
}