package com.zhhr.service;

import java.util.List;
import java.util.Map;

import com.zhhr.entity.TablePartitionTask;


public interface TablePartitionTaskService {
	
	public List<TablePartitionTask> getTablePartitionTaskList(String taskId,String tableOwner,String tableName);
	
	public List<TablePartitionTask> getTablePartitionTaskListByTableId(String tableId);
	
	public Map<String,String> getTablePartitionNameMap(String taskId,String tableOwner,String tableName);

	
	public int insertTablePartitionTaskByList(List<TablePartitionTask> list);
	
	public int updateTablePartitionTask(TablePartitionTask tablePartitionTask);
	
	public void updateTablePartitionTaskByList(List<TablePartitionTask> list);
	
	//public int insertSampleTablePartitionTaskByList(List<TablePartitionTask> list);
	
	//删除TablePartitionTask表下的指定task，用户，表的分区数据
	public int deleteTablePartitionTaskByTableName(String taskId,String tableOwner,String tableName);
	
	//更新hd_table_task标  attribute5字段，存储用户是否自定义了分区。Y：是
	public int updateTableTaskPartitionInfo(String taskId, String tableName,String attribute5);

	//删除TablePartitionTask表下的指定task下，指定表的分区数据
	public int deleteTablePartitionTaskByTaskId(String taskId);
	
	//获取TablePartitionTask表下的指定task下，指定表的 用户自定义的分区数据
	public int getTablePartitionTaskCustomCount(String taskId,String tableOwner,String tableName,String status);
}
