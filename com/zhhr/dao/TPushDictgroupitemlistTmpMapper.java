package com.zhhr.dao;

import com.zhhr.entity.TPushDictgroupitemlistTmp;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface TPushDictgroupitemlistTmpMapper {
    int insert(TPushDictgroupitemlistTmp record);

    int insertSelective(TPushDictgroupitemlistTmp record);

    int batchInsert(@Param("list") List<TPushDictgroupitemlistTmp> recordList);

    int deleteByVersionId(@Param("versionId") String versionId);
}