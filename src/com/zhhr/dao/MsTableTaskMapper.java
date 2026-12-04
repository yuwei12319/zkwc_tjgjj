package com.zhhr.dao;

import java.util.Date;
import java.util.List;
import java.util.Map;

import org.apache.ibatis.annotations.Param;

import com.zhhr.entity.BaseInfo;
import com.zhhr.entity.MsTableTask;
import com.zhhr.vo.TableTaskBean;

public interface MsTableTaskMapper {
	
    int deleteByPrimaryKey(String tableId);
    
    int insert(MsTableTask record);

    int insertSelective(MsTableTask record);

    MsTableTask selectByPrimaryKey(String tableId);

    int updateByPrimaryKeySelective(MsTableTask record);

    int updateByPrimaryKeyWithBLOBs(MsTableTask record);

    int updateByPrimaryKey(MsTableTask record);
    
    //通过taskid得到任务表list
    List<MsTableTask> getMsTableTaskByTaskId(@Param("taskId")String taskId);
    /**
     * 通过taskid得到没有禁用任务表list
     * @param taskId
     * @return
     */
    List<MsTableTask> getDisableMsTableTaskByTaskId(@Param("taskId")String taskId);
    List<MsTableTask> getMsTableTaskByTaskName(@Param("sourceId")String sourceId);
    //通过对象查询
    List<MsTableTask> getTabTaskPageByContition(@Param("tableTask")TableTaskBean tableTask);
    //排序
    List<MsTableTask> getTabTaskPageByContitionSort(@Param("tableTask")TableTaskBean tableTask,@Param("onSortColumn")String onSortColumn,@Param("onOrderColumn")String onOrderColumn);
  
    List<MsTableTask> getTaskByTaskIdAndTabOwner(@Param("taskId")String taskId,@Param("tabowner")String tabowner);
    //通过taskid获取任务表list(本地脱敏的,只包含脱敏任务)
	List<MsTableTask> getLocalTaskByTaskId(@Param("taskId")String taskId); 
    //修改
	int modTableTask(@Param("tableId")String tableId,@Param("seqLevel")String seqLevel,@Param("maskWay")String maskWay,
			@Param("splitNumber")String splitNumber,@Param("submitNumber")String submitNumber,@Param("rebuildTarget") String rebuildTarget,
				@Param("disableStatus")String disableStatus,@Param("threadCount")Integer threadCount,@Param("tableTaskStatus")Integer tableTaskStatus, @Param("delTable")String delTable);  
	//获得list
	List<MsTableTask> getImportMsTableTaskInfoPageSort(@Param("sourceName")String sourceName,
			@Param("tableOwner")String tableOwner,
			@Param("tableName")String tableName);
	/**根据taskId和状态数组查询数量
	 * @param taskId
	 * @param status
	 * @return
	 */
	int getStatusCount(@Param("taskId")String taskId,@Param("status")Integer[] status);
	
	//获取任务总数，完成数，失败数
	List<Map<String,Long>> getTaskCount(@Param("taskId")String taskId);
	
	
	 //通过tableid得到任务表list
    List<MsTableTask> getTableTaskByTableId(@Param("tableId")String tableId);
    
    
    /**
	 * 更新表任务任务结束时间为空
	 * @param taskId,status
	 * @return boolean
	 */
	int updateNullTableTaskEndDate(String tableId);
	
	 /**
	 * 更新表任务任务开始时间为空
	 * @param taskId,status
	 * @return boolean
	 */
	int updateNullTableTaskStartDate(String tableId);
	
	/*
	 * 通过任务ID修改表任务
	 */
	int updateTableTaskByTaskId(MsTableTask msTableTask);
	/**
	 * 更新任务状态
	 * @param tableId
	 * @param startDate
	 * @param newStatus
	 * @param oldStatus
	 * @return
	 */
	int updateStatusByTaskIdAndStatus(@Param("tableId")String tableId,@Param("startDate")Date startDate,@Param("newStatus")int newStatus,@Param("oldStatus")int oldStatus);
	int updateStatusByTaskIdAndStatusAndStatus(@Param("taskId")String taskId,@Param("newStatus")int newStatus,@Param("oldStatus")int oldStatus,@Param("retMessage")String retMessage);
	/*int count = ttm.updateStatusByTaskIdAndStatusAndStatus(taskId,5, 3,"请查看错误日志");
	  update hd_table_task set STATUS=#{newStatus,jdbcType=INTEGER}
	    and retmessage=#{retMessage,jdbcType=VARCHAR}
	     where STATUS = #{oldStatus,jdbcType=INTEGER} and TASK_ID =#{taskId,jdbcType=VARCHAR}*/
	
	
	int updateStatusByTableTaskIdAndStatusAndStatus(@Param("tableId")String taskId,@Param("newStatus")int newStatus,@Param("oldStatus")int oldStatus,@Param("retMessage")String retMessage);
	
	
	/**
	 * 状态置返
	 * @return
	 */
	int statusReset(@Param("taskId")String taskId);
	/**
	 * 设置状态
	 * @param taskId
	 * @param disableStatus
	 * @return
	 */
	int setStatus(@Param("taskId")String taskId,@Param("disableStatus")String disableStatus);
	
	/**
	 * 通过taskid得到没有禁用且不是成功状态的任务表list
	 * @param taskId
	 * @return
	 */
	List<MsTableTask> getDisableAndFailMsTableTaskByTaskId(@Param("taskId")String taskId);
	
	List<MsTableTask> getMsTableTaskByTaskAndTable(@Param("taskId")String taskId,@Param("sourceId")String sourceId,
			@Param("targetTableOwner")String targetTableOwner,@Param("tableOwner")String tableOwner
			,@Param("tableName")String tableName);
	
	List<MsTableTask> getMsTableTaskByTable(@Param("sourceId")String sourceId,
			@Param("tableOwner")String tableOwner,@Param("tableName")String tableName);
	
	int updateSourceCount(@Param("tableId")String tableId,@Param("targetCount")long count);
	  
	int getTableTaskCount(String taskId);
	
	//脱敏任务最多的前5个表
	List<MsTableTask> fileNameMax5(@Param("taskId")String taskId);	
	/**
	 * 根据任务id 修改表的脱敏方式
	 * @author qsf 0517
	 * @param taskId
	 * @return
	 */
	public int updateMaskWayByTaskId(@Param("beforemaskWay")String  beforemaskWay,@Param("taskId")String taskId,@Param("aftermaskWay")String  aftermaskWay);

	/**
	 * 修改迁移的表任务状态
	 * @param i
	 * @param id
	 */
	int updateDisableStatus(@Param("disableStatus")int disableStatus,@Param("taskId")String id);

	/**
	 * 根据主任务删除所有迁移的表任务
	 * @param id
	 * @return
	 */
	int deleteMoveTableTask(@Param("taskId")String id);

	/**更新表任务是否跳过脏数据
	 * @param skipDirtyData
	 * @param id
	 */
	int updateSkipDirtyData(@Param("skipDirtyData")String skipDirtyData, @Param("taskId")String id);

	/**更新表任务是否取自系统表
	 * @param isSysCount
	 * @param id
	 */
	void updateIsSysCount(@Param("isSysCount")String isSysCount, @Param("taskId")String id);
	
	List<MsTableTask> getDisableAndFailTableTaskByTaskId2(String taskId);

	//查询 5,13,15,17,18 失败状态的表
	int selectFaileTable(String taskId);
	
	/**
	 * 更新表任务线程数量
	 * @param threadCount
	 * @param id
	 */
	void updateThreadCount(@Param("threadCount")Integer threadCount, @Param("taskId")String id);
	
	
	
	/**
	 * 更新表任务是否清除目标表数据   SUBCATEGORY是否清除目标表数据:Y清除;N不清除
	 * @param threadCount
	 * @param id
	 */
	void updateTruncateTgtData(@Param("subcategory")String subcategory, @Param("taskId")String id);
	

	// 更新 attribute5 字段  存储的是用户是否选择了分区表下的某些分区，Y:选择, N或者空:未选择
	int updateTableTaskPartitionInfo(@Param("taskId")String taskId, @Param("tableName")String tableName,@Param("attribute5")String attribute5);
//查看完成条数
	List<Map<String, Long>> getTaskCount1(@Param("taskId")String taskId);

	/**
	 * 获取任务下的所有用户
	 * @param taskId
	 * @return
	 */
	List<String> getOwners(String taskId);

	/**
	 * 获取当前任务用户下所有的表
	 * @param taskId
	 * @param owner
	 * @return
	 */
	List<String> getTablesByTaskIdAndOwner(@Param("taskId")String taskId, @Param("owner")String owner);

	/**
	 * 更新表任务(文件导入方式更新带条件)
	 * @param taskId
	 * @param owner
	 * @param table
	 * @param type
	 * @param exeCondition
	 */
	int updateTableTaskMessage(@Param("taskId")String taskId, @Param("owner")String owner, @Param("table")String table,
			@Param("type")String type, @Param("exeCondition")String exeCondition);

	int modTableTaskBack(@Param("tableId")String tableId,@Param("seqLevel")String seqLevel,@Param("maskWay")String maskWay,
					@Param("splitNumber")String splitNumber,@Param("submitNumber")String submitNumber,@Param("rebuildTarget") String rebuildTarget,
						@Param("disableStatus")String disableStatus,@Param("threadCount")Integer threadCount,@Param("tableTaskStatus")Integer tableTaskStatus,
						@Param("dropTmp")String dropTmp, @Param("isSysCount")String isSysCount, @Param("skipDirtyData")String skipDirtyData, @Param("subcategory")String subcategory);
	
	/**
	 * 校验用户是否存在
	 * @param taskId
	 * @param owner
	 * @return
	 */
	int checkOwner(@Param("taskId")String taskId, @Param("owner")String owner);

	/**
	 * 根据taskId,用户名,表名获取table
	 * @param taskId
	 * @param owner
	 * @param table
	 * @return
	 */
	MsTableTask getTableByTaskIdAndOwner(@Param("taskId")String taskId, @Param("owner")String owner, @Param("table")String table);

	void updateTableTargetCount(@Param("tableId")String tableId,@Param("targetCount") long targetCount);

	/**
	 * 修改表任务为启用,且修改为分区表被选中
	 * @param taskId
	 * @param tableName
	 * @param attribute5
	 * @return
	 */
	int updateTableTaskPartInfoAndDisableStatus(@Param("taskId")String taskId, @Param("tableName")String tableName,@Param("attribute5")String attribute5);

	/**
	 *修改表任务状态和分区表被选中的字段(attribute5)
	 * @param taskId
	 * @param string
	 */
	void setStatusAndAttribute5(@Param("taskId")String taskId,@Param("disableStatus")String disableStatus);  
	
	
	/**
	 * 根据主任务id修改表任务为主任务执行状态 
	 * @param taskId
	 */
	void setMainTaskStatusByTaskId(@Param("taskId")String taskId);  
	
	/**
	 * 根据表任务id修改表任务为表任务执行状态
	 * @param tableId
	 */
	void setSubTaskStatusByTableId(@Param("tableId")String tableId);

	/**
	 * 根据taskId更新表任务的执行条件
	 * @param condition
	 * @param taskId
	 */
	int updateExeConditionByTaskId(@Param("condition")String condition, @Param("taskId")String taskId);

	List<Map<String, Object>> exportTaskTmp(String taskID);

	List<Map<String, Object>> exportTableTmp(String tableID);  
	
	
	 /**
	 * 更新表任务任务返回信息为空
	 * @param taskId,RetMessage
	 * @return boolean
	 */
	int updateNullTableTaskRetMessage(String tableId);
	
	
}