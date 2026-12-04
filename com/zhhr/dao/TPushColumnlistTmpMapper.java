package com.zhhr.dao;

import com.zhhr.entity.TPushColumnlistTmp;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface TPushColumnlistTmpMapper {
    int insert(TPushColumnlistTmp record);

    int insertSelective(TPushColumnlistTmp record);

    int batchInsert(@Param("list") List<TPushColumnlistTmp> recordList);

    int deleteByVersionId(@Param("versionId") String versionId);

    int deleteByTableViewId(@Param("TableViewId") String TableViewId);
    List<TPushColumnlistTmp> selectByTableViewId(@Param("tableViewId") String tableViewId);
}