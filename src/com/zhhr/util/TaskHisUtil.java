package com.zhhr.util;

import java.util.Date;
import java.util.UUID;

import com.zhhr.dao.TaskHisMapper;
import com.zhhr.entity.MsTableTask;
import com.zhhr.entity.ScanTask;
import com.zhhr.entity.TableColumnsTask;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.entity.TaskHis;


public class TaskHisUtil {
	private TaskHisMapper taskHisMapper=(TaskHisMapper) SpringUtil.getBean("taskHisMapper");
	
	//添加
	public static void insert(TaskHis taskHis){
		TaskHisUtil thu = new TaskHisUtil();
		thu.insertTaskHis(taskHis);
	}	
	/**
	 * 添加操作历史记录
	 * @param taskHis
	 * @param ptaskHis
	 */
	public void insertTaskHis(TaskHis taskHis){
	
		taskHisMapper.insertSelective(taskHis);
	}
	
	//Task转TaskHis
	public static TaskHis taskTotaskHis(Task task){
		TaskHis taskHis = new TaskHis();
		taskHis.setId(UUIDUtil.getUUID());
		taskHis.setPid("-1");
		taskHis.setTaskId(task.getId());
		taskHis.setTaskNo(task.getTaskNo());
		taskHis.setTaskName(task.getTaskName());
		taskHis.setTaskMode("1");
		taskHis.setTaskType(task.getTaskType());
		taskHis.setStartDate(task.getStartDate());
		taskHis.setEndDate(task.getEndDate());
		taskHis.setStatus(task.getStatus());
		taskHis.setSumTotal(task.getSumTotal());
		taskHis.setCompleteTotal(task.getCompleteTotal());
		taskHis.setDescription(task.getDescription());
		taskHis.setLastUpdateDate(new Date());
		taskHis.setLastUpdatedBy(task.getLastUpdatedBy());
		taskHis.setCreationDate(new Date());
		taskHis.setCreatedBy(task.getCreatedBy());
		return taskHis;
	}
	//tableTask转TaskHis
	public static TaskHis tableTaskTotaskHis(TableTask tableTask,TaskHis ptaskHis){
		TaskHis taskHis = new TaskHis();
		taskHis.setId(UUIDUtil.getUUID());
		if(ptaskHis!=null){taskHis.setPid(ptaskHis.getId());}else{taskHis.setPid("-1");}
		taskHis.setTaskId(tableTask.getTaskId());
		taskHis.setTaskNo(tableTask.getTableNo());
		taskHis.setTaskName(tableTask.getTableName());
		taskHis.setTaskMode("1");
		taskHis.setStartDate(tableTask.getStartDate());
		taskHis.setEndDate(tableTask.getEndDate());
		taskHis.setStatus(tableTask.getStatus());
		if(tableTask.getSourceCount()!=null){
			taskHis.setSumTotal(tableTask.getSourceCount().intValue());
		}
		if(tableTask.getTargetCount()!=null){
			taskHis.setCompleteTotal(tableTask.getTargetCount().intValue());
		}
		taskHis.setDescription(tableTask.getDescription());
		taskHis.setLastUpdateDate(tableTask.getLastUpdateDate());
		taskHis.setLastUpdatedBy(tableTask.getLastUpdatedBy());
		taskHis.setCreationDate(tableTask.getCreationDate());
		taskHis.setCreatedBy(tableTask.getCreatedBy());
		return taskHis;
	}	
	//msTableTask转TaskHis
	public static TaskHis msTableTaskTotaskHis(MsTableTask msTableTask,TaskHis ptaskHis){
		TaskHis taskHis = new TaskHis();
		taskHis.setId(UUIDUtil.getUUID());
		if(ptaskHis!=null){taskHis.setPid(ptaskHis.getId());}else{taskHis.setPid("-1");}
		taskHis.setTaskId(msTableTask.getTaskId());
		taskHis.setTaskNo(msTableTask.getTableNo());
		taskHis.setTaskName(msTableTask.getTableName());
		taskHis.setTaskMode("1");
		taskHis.setStartDate(msTableTask.getStartDate());
		taskHis.setEndDate(msTableTask.getEndDate());
		taskHis.setStatus(msTableTask.getStatus());
		if(msTableTask.getSourceCount()!=null){
			taskHis.setSumTotal(msTableTask.getSourceCount().intValue());
		}
		if(msTableTask.getTargetCount()!=null){
			taskHis.setCompleteTotal(msTableTask.getTargetCount().intValue());
		}
		taskHis.setDescription(msTableTask.getDescription());
		taskHis.setLastUpdateDate(msTableTask.getLastUpdateDate());
		taskHis.setLastUpdatedBy(msTableTask.getLastUpdatedBy());
		taskHis.setCreationDate(msTableTask.getCreationDate());
		taskHis.setCreatedBy(msTableTask.getCreatedBy());
		return taskHis;
	}
	//columnTask转TaskHis
	public static TaskHis tableTaskTotaskHis(TableColumnsTask columnTask,TaskHis ptaskHis){
		TaskHis taskHis = new TaskHis();
		taskHis.setId(UUIDUtil.getUUID());
		taskHis.setPid(ptaskHis.getId());
		taskHis.setTaskId(columnTask.getColumnId());
		taskHis.setTaskName(columnTask.getColumnName());
		taskHis.setTaskMode("1");
		taskHis.setStatus(columnTask.getStatus());
		taskHis.setDescription(columnTask.getDescription());
		taskHis.setLastUpdateDate(columnTask.getLastUpdateDate());
		taskHis.setLastUpdatedBy(columnTask.getLastUpdatedBy());
		taskHis.setCreationDate(columnTask.getCreationDate());
		taskHis.setCreatedBy(columnTask.getCreatedBy());
		return taskHis;
	}	
	
	//scanTask转TaskHis
	public static TaskHis scanTaskTotaskHis(ScanTask scanTask){
		TaskHis taskHis = new TaskHis();
		taskHis.setId(UUIDUtil.getUUID());
		taskHis.setPid("-1");
		taskHis.setTaskId(scanTask.getScanTaskId());
		taskHis.setTaskNo(scanTask.getScanNo());
		taskHis.setTaskName(scanTask.getScanTaskName());
		taskHis.setTaskMode("2");
		taskHis.setTaskType(scanTask.getScanType().toString());
		taskHis.setStartDate(scanTask.getStartDate());
		taskHis.setEndDate(scanTask.getEndDate());
		taskHis.setStatus(scanTask.getStatus());
		taskHis.setDescription(scanTask.getDescription());
		taskHis.setLastUpdateDate(scanTask.getLastUpdateDate());
		taskHis.setLastUpdatedBy(scanTask.getLastUpdatedBy());
		taskHis.setCreationDate(scanTask.getCreationDate());
		taskHis.setCreatedBy(scanTask.getCreatedBy());
		return taskHis;
	}	
	//编辑
	public static void update(TaskHis taskHis){
		TaskHisUtil thu = new TaskHisUtil();
		thu.updateTaskHis(taskHis);
	}	
	/**
	 *编辑操作历史记录
	 * @param taskHis
	 * @param ptaskHis
	 */
	public void updateTaskHis(TaskHis taskHis){
		taskHisMapper.updateByPrimaryKeySelective(taskHis);
	}	
	
}
