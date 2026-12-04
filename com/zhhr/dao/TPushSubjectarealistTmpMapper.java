package com.zhhr.dao;

import com.zhhr.entity.TPushSubjectarealistTmp;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface TPushSubjectarealistTmpMapper {
    int insert(TPushSubjectarealistTmp record);

    int insertSelective(TPushSubjectarealistTmp record);

    int batchInsert(@Param("list") List<TPushSubjectarealistTmp> recordList);

    int deleteByVersionId(@Param("versionId") String versionId);
}