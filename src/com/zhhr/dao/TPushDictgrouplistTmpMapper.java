package com.zhhr.dao;

import com.zhhr.entity.TPushDictgrouplistTmp;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface TPushDictgrouplistTmpMapper {
    int insert(TPushDictgrouplistTmp record);

    int insertSelective(TPushDictgrouplistTmp record);

    int batchInsert(@Param("list") List<TPushDictgrouplistTmp> recordList);

    int deleteByVersionId(@Param("versionId") String versionId);
}