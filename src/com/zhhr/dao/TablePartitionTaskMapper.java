package com.zhhr.dao;

import java.util.List;

import org.apache.ibatis.annotations.Param;

import com.zhhr.entity.TablePartitionTask;

public interface TablePartitionTaskMapper {
    int deleteByPrimaryKey(String partitionId);

    int insert(TablePartitionTask record);

    int insertSelective(TablePartitionTask record);

    TablePartitionTask selectByPrimaryKey(String partitionId);

    int updateByPrimaryKeySelective(TablePartitionTask record);

    int updateByPrimaryKey(TablePartitionTask record);
	
	//获取分区表的分区信息	    
    List<TablePartitionTask> getTablePartitionTaskList(@Param("taskId")String taskId,@Param("tableOwner")String tableOwner,@Param("tableName")String tableName);
    
     //获取分区表的分区信息(通过tableId)	    
    List<TablePartitionTask> getTablePartitionTaskListByTableId(@Param("tableId")String tableId);
	//获取选中的分区表的分区信息(通过tableId)	    
    List<TablePartitionTask> getCheckedTablePartitionTaskListByTableId(@Param("tableId")String tableId);
	
    //获取分区表下的分区name
	List<String> getTablePartitionNameList(@Param("taskId")String taskId,@Param("tableOwner")String tableOwner,@Param("tableName")String tableName);
	
	int insertTablePartitionTaskByList(List<TablePartitionTask> list);
	//删除TablePartitionTask表下的指定task下，指定表的分区数据
	int deleteTablePartitionTaskByTableName(@Param("taskId")String taskId,@Param("tableOwner")String tableOwner,@Param("tableName")String tableName);
	
	//删除TablePartitionTask表下的指定task下，指定表的分区数据
	int deleteTablePartitionTaskByTaskId(@Param("taskId")String taskId);
	
	int getTablePartitionTaskCustomCount(@Param("taskId")String taskId,@Param("tableOwner")String tableOwner,@Param("tableName")String tableName,@Param("status")String status);
	
	//根据任务id和用户获取所有表名
	TablePartitionTask getPartitionByTaskIdAndOwner(@Param("taskId")String taskId,
			@Param("owner")String owner, @Param("table")String table);
	
	//将taskId对应的分区任务全部取消勾选
	void updateStatusByTaskId(@Param("taskId")String taskId);

	List<TablePartitionTask> getPartInfoByTaskId(@Param("taskId")String taskId);
	
	//根据表任务删除表分区
	int deleteTablePartitionTaskByTableId(@Param("tableId")String tableId);
}