package com.zhhr.dao;

import java.util.List;

import org.apache.ibatis.annotations.Param;

import com.zhhr.entity.TablePaging;

public interface TablePagingMapper {
    int deleteByPrimaryKey(String id);

    int insert(TablePaging record);

    int insertSelective(TablePaging record);

    TablePaging selectByPrimaryKey(String id);

    int updateByPrimaryKeySelective(TablePaging record);

    int updateByPrimaryKey(TablePaging record);
    //根据表id查询状态为执行中或失败的数量
    int getCountByTableIdAndStatus(@Param("tableId")String tableId);

    //根据表id查询是否有包含本利脱敏分页表的数据
    int getCountByTableId(@Param("tableId")String tableId);

    //根据表id查询是否有包含本利脱敏分页表的数据
    int getRuningCountByTableId(@Param("tableId")String tableId);
    
    //按tableId删除分页记录
    int deleteByTableId(@Param("tableId")String tableId);
    
    //按tableId删除分页记录
    int deleteByTaskId(@Param("taskId")String taskId);
    
    //按tableId得到执行完的表分页线程数
    int getExecutedCountByTableId(@Param("tableId")String tableId);
    
    //按tableId得到执行完的表分页线程数
    int getExecutedCountByTaskId(@Param("taskId")String taskId);
    
    //按tableId,status,得到具体状态的表分页线程数
    int getCountByStatus(@Param("tableId")String tableId,@Param("status")int status);
    
    //得到表分页线程数总数
    int getAllByTableId(@Param("tableId")String tableId);
    
     //得到表分页线程数总数
    int getAllByTaskId(@Param("taskId")String taskId);
    
    //更新表分页执行状态(本地脱敏)
    int updateByTableIdAndTaskId(@Param("taskId")String taskId,@Param("tableId")String tableId,@Param("status")Integer status, @Param("seq")Integer seq);
    
    //判断脱敏任务是否全部成功(本地脱敏)
	int getMaskStatus(@Param("taskId")String taskId, @Param("tableId")String tableId);
	
	//根据表id，分页类型查询表分页数据
	List<TablePaging> getTablePagingListByTableIdAndPagingType(@Param("tableId")String tableId,@Param("pagingType")Integer pagingType);
	
	//更新脱敏状态(本地脱敏)
	int updateStatusbyTableId(@Param("tableId")String tableId, @Param("status")int status);
	
	//根据表id，分页类型查询表分页数据
	List<TablePaging> getTablePagingListByTableIdAndPagingTypes(@Param("tableId")String tableId,@Param("pagingType")Integer[] pagingTypes);
	
	
	//Hive GP 用于查询文件是否上传成功
	int getUploadState(@Param("taskId")String taskId, @Param("tableId")String tableId);
	//Hive GP 用于查询文件是否上传成功
	int getPartitionUploadState(@Param("taskId")String taskId, @Param("tableId")String tableId,@Param("path")String path);
	//Hive GP 用于上传文件成功后更新状态，成功Y 不成功为N,默认为空
	int updateUploadStatebyId(@Param("uploadState") String uploadState,@Param("id")String id);
	
	//根据任务id，表id，表名(分区表名)，分页类型查询表分页数据
	List<TablePaging> getTablePagingListById(@Param("taskId")String taskId,@Param("tableId")String tableId,@Param("attribute1")String attribute1,@Param("pagingType")Integer pagingType);
	
	//Hive GP 用于查询文件上传状态
	int getUploadStateByuploadSate(@Param("taskId")String taskId, @Param("tableId")String tableId,@Param("uploadState")String uploadState);
	//GP 获取文件上传的状态
	int getUploadStateByTableId(@Param("taskId")String taskId, @Param("tableId")String tableId);
	//GP 获取文件脱敏剩余数量
	int getRemainingMaskFilesNum(@Param("taskId")String taskId, @Param("tableId")String tableId,@Param("childTableName")String childTableName);
	// GP 用于上传文件成功后更新状态，成功Y 不成功为N,默认为空
	int updateUploadStatebyTableId(@Param("uploadState") String uploadState,@Param("taskId")String taskId,@Param("tableId")String tableId,@Param("childTableName")String childTableName);
}