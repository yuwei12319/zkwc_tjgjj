package com.zhhr.dao;

import com.zhhr.entity.ScanTaskExceptionInf;

public interface ScanTaskExceptionInfMapper {
    int deleteByPrimaryKey(String id);

    int insert(ScanTaskExceptionInf record);

    int insertSelective(ScanTaskExceptionInf record);

    ScanTaskExceptionInf selectByPrimaryKey(String id);

    int updateByPrimaryKeySelective(ScanTaskExceptionInf record);

    int updateByPrimaryKeyWithBLOBs(ScanTaskExceptionInf record);

    int updateByPrimaryKey(ScanTaskExceptionInf record);
}