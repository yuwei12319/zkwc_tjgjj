package com.zhhr.dao;

import com.zhhr.entity.CompareScanMetaResult;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface CompareScanMetaResultMapper {
    int deleteByPrimaryKey(String id);

    int insert(CompareScanMetaResult record);

    int insertSelective(CompareScanMetaResult record);

    CompareScanMetaResult selectByPrimaryKey(String id);

    int updateByPrimaryKeySelective(CompareScanMetaResult record);

    int updateByPrimaryKey(CompareScanMetaResult record);
    
    int deleteByTaskId(String id);

    List<CompareScanMetaResult> selectByScanTaskId(@Param("scan_task_id")String scan_task_id);


}