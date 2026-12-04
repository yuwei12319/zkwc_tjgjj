package com.zhhr.dao;

import com.zhhr.entity.TPushTableviewlistTmp;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface TPushTableviewlistTmpMapper {
    int insert(TPushTableviewlistTmp record);

    int insertSelective(TPushTableviewlistTmp record);

    int batchInsert(@Param("list") List<TPushTableviewlistTmp> recordList);

    int deleteByVersionId(@Param("versionId") String versionId);

    List<TPushTableviewlistTmp> selectByTableViewId(@Param("tableViewId") String tableViewId);
    List<TPushTableviewlistTmp> selectByDataBaseId(@Param("dataBaseId") String dataBaseId);
}