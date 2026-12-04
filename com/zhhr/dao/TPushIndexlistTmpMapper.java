package com.zhhr.dao;

import com.zhhr.entity.TPushIndexlistTmp;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface TPushIndexlistTmpMapper {
    int insert(TPushIndexlistTmp record);

    int insertSelective(TPushIndexlistTmp record);

    int batchInsert(@Param("list") List<TPushIndexlistTmp> recordList);

    int deleteByVersionId(@Param("versionId") String versionId);
}