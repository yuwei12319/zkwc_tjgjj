package com.zhhr.dao;

import com.zhhr.entity.TPushSystemlistTmp;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface TPushSystemlistTmpMapper {
    int insert(TPushSystemlistTmp record);

    int insertSelective(TPushSystemlistTmp record);

    int batchInsert(@Param("list") List<TPushSystemlistTmp> list);

    int deleteByVersionId(@Param("versionId") String versionId);

    List<TPushSystemlistTmp> selectListBySystemCode(@Param("systemCode") String systemCode);

    List<TPushSystemlistTmp> selectBySystemId(@Param("systemId") String systemId);

    List<TPushSystemlistTmp> selectSystemAll();
}