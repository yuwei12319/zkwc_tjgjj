package com.zhhr.dao;

import com.zhhr.entity.TPushDatabaselistTmp;
import com.zhhr.entity.TPushTableviewlistTmp;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface TPushDatabaselistTmpMapper {
    int insert(TPushDatabaselistTmp record);

    int insertSelective(TPushDatabaselistTmp record);

    int batchInsert(@Param("list") List<TPushDatabaselistTmp> recordList);

    int deleteByVersionId(@Param("versionId") String versionId);

    List<TPushDatabaselistTmp> selectByDatabaseId(@Param("databaseId") String databaseId);

    List<TPushDatabaselistTmp> selectBySystemId(@Param("systemId") String systemId);
}