package com.zhhr.dao;

import com.zhhr.entity.TPushManagerlistTmp;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface TPushManagerlistTmpMapper {
    int insert(TPushManagerlistTmp record);

    int insertSelective(TPushManagerlistTmp record);

    int batchInsert(@Param("list") List<TPushManagerlistTmp> recordList);

    int deleteByVersionId(@Param("versionId") String versionId);
}