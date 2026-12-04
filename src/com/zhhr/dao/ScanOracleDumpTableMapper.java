package com.zhhr.dao;

import java.util.List;

import org.apache.ibatis.annotations.Param;

import com.zhhr.entity.ScanOracleDumpTable;

public interface ScanOracleDumpTableMapper {
    int deleteByPrimaryKey(String id);

    int deleteByScanTaskId(String scanTaskId);
    
    int insertSelective(ScanOracleDumpTable record);

    ScanOracleDumpTable selectByPrimaryKey(String id);
    ScanOracleDumpTable  getDumpTableByScanIdAndTableName( @Param("scanTaskId") String scanTaskId,@Param("tableName") String tableName);
	//查询要扫描的表
	List<ScanOracleDumpTable> selectByScanTaskId(String scanTaskId);
	

}