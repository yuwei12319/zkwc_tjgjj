package com.zhhr.dao;

import java.util.List;

import org.apache.ibatis.annotations.Param;

import com.zhhr.entity.ScanResultsDetail;

public interface ScanResultsDetailMapper {
    int insert(ScanResultsDetail record);

    int insertSelective(ScanResultsDetail record);
    
    int selectByScanResults(ScanResultsDetail record);
    
    List<ScanResultsDetail> getScanResultsDetailList(@Param("scanTaskId")String scanTaskId,@Param("tableOwner")String tableOwner,
			@Param("tableName")String tableName,@Param("columnName")String columnName);
    
  //删除扫描结果及批量删除
	int delScanResults(@Param("scanTaskId")String scanTaskId, @Param("tableOwner")String tableOwner,
			@Param("tableName")String tableName,@Param("elementId")String elementId );
}