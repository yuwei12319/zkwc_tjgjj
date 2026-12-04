package com.zhhr.service.imp;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Resource;

import org.springframework.stereotype.Service;

import com.zhhr.dao.TablePartitionTaskMapper;
import com.zhhr.dao.TableTaskMapper;
import com.zhhr.entity.TablePartitionTask;
import com.zhhr.service.TablePartitionTaskService;


@Service("tablePartitionTaskService")
public class TablePartitionsTaskServiceImpl implements TablePartitionTaskService {
	
	@Resource
	private TablePartitionTaskMapper tablePartitionsTaskMapper;
	@Resource
	private TableTaskMapper tableTaskMapper;
	
	@Override
	public List<TablePartitionTask> getTablePartitionTaskList(String taskId, String tableOwner, String tableName) {
		return tablePartitionsTaskMapper.getTablePartitionTaskList(taskId, tableOwner, tableName);
	}
	@Override
	public List<TablePartitionTask> getTablePartitionTaskListByTableId(
			String tableId) {
		return tablePartitionsTaskMapper.getTablePartitionTaskListByTableId(tableId);
	}
	/**
	 * 	从二元库表 tablePartitionTask 中获取分区信息
	 * map:  key:分区名称，value：""
	 * 
	 */
	@Override
	public Map<String, String> getTablePartitionNameMap(String taskId,String tableOwner,String tableName) {
		Map<String, String> map = new HashMap<String, String>();
		List<String> list = tablePartitionsTaskMapper.getTablePartitionNameList(taskId, tableOwner, tableName);
		if(list.size()>0) {
			for(int i=0;i<list.size();i++) {
				map.put(list.get(i),"");
			}
		}
		return map;
	}

	@Override
	public int insertTablePartitionTaskByList(List<TablePartitionTask> list) {
		// TODO Auto-generated method stub
		return tablePartitionsTaskMapper.insertTablePartitionTaskByList(list);
	}
	
	//删除TablePartitionTask表下的指定task，用户，表的分区数据
	@Override
	public int deleteTablePartitionTaskByTableName(String taskId,String tableOwner, String tableName) {
		return tablePartitionsTaskMapper.deleteTablePartitionTaskByTableName(taskId, tableOwner, tableName);
	}
	
	//更新hd_table_task标  attribute5字段，存储用户是否自定义了分区。Y：是
	@Override
	public int updateTableTaskPartitionInfo(String taskId, String tableName,String attribute5) {
		return tableTaskMapper.updateTableTaskPartitionInfo(taskId, tableName, attribute5);
	}
	//删除TablePartitionTask表下的指定task下，指定表的分区数据
	@Override
	public int deleteTablePartitionTaskByTaskId(String taskId) {
		return tablePartitionsTaskMapper.deleteTablePartitionTaskByTaskId(taskId);
	}

	@Override
	public void updateTablePartitionTaskByList(List<TablePartitionTask> list) {
		// TODO Auto-generated method stub
		for(int i=0;i<list.size();i++) {
			TablePartitionTask tpt = list.get(i);
			tablePartitionsTaskMapper.updateByPrimaryKeySelective(tpt);
		}
	}

	@Override
	public int updateTablePartitionTask(TablePartitionTask tablePartitionTask) {
		return tablePartitionsTaskMapper.updateByPrimaryKeySelective(tablePartitionTask);
	}

	@Override
	public int getTablePartitionTaskCustomCount(String taskId,
			String tableOwner, String tableName, String status) {
		// TODO Auto-generated method stub
		return tablePartitionsTaskMapper.getTablePartitionTaskCustomCount(taskId, tableOwner, tableName, status);
	}



}
