package com.zhhr.dao;

import java.util.List;

import org.apache.ibatis.annotations.Param;

import com.zhhr.entity.ScanTaskTables;

public interface ScanTaskTablesMapper {
    int deleteByPrimaryKey(String id);

    int insert(ScanTaskTables record);

    int insertSelective(ScanTaskTables record);

    ScanTaskTables selectByPrimaryKey(String id);

    int updateByPrimaryKeySelective(ScanTaskTables record);

    int updateByPrimaryKey(ScanTaskTables record);
    //批量插入
    int insertTableOwners(List<ScanTaskTables> scanTaskTables);
    
    //根据scanTaskId和owner查询要扫描的表
	List<ScanTaskTables> getTabsByOwnersAndScanTaskId(@Param("scanTaskId")String scanTaskId,
			@Param("owner")String owner);
	
	//查询要扫描的表
	List<ScanTaskTables> queryScanTables(String scanTaskId);
	
	//根据scanTaskId删除
	int deleteByScanTaskId(String scanTaskId);
	
	 //根据scanTaskId和owner查询要扫描的表
	List<String> queryTables(@Param("scanTaskId")String scanTaskId,
			@Param("owner")String owner);
	
	//根据scanTaskId和owner查询要扫描的表(去重)
	List<String> getDistinctTabsByOwnersAndScanTaskId(@Param("scanTaskId")String scanTaskId,
			@Param("owner")String owner);

	//导入excel里面的数据
	int insertExcelDatas(List<ScanTaskTables> scanTaskTables);
	
	//批量插入导数单
    int insertTableOwnersdsd(List<ScanTaskTables> scanTaskTables);
    
    //根据scanTaskId和owner查询要扫描的表
	List<String> queryUpperTables(@Param("scanTaskId")String scanTaskId,
			@Param("owner")String owner);
	
}