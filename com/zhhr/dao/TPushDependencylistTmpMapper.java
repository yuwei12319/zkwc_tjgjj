package com.zhhr.dao;

import com.zhhr.entity.TPushDependencylistTmp;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface TPushDependencylistTmpMapper {
    int insert(TPushDependencylistTmp record);

    int insertSelective(TPushDependencylistTmp record);

    int batchInsert(@Param("list") List<TPushDependencylistTmp> recordList);

    int deleteByVersionId(@Param("versionId") String versionId);
}