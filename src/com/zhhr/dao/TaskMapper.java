package com.zhhr.dao;

import java.util.List;
import java.util.Map;

import com.zhhr.entity.TaskBranch;
import com.zhhr.vo.TaskBean;
import org.apache.ibatis.annotations.Param;

import com.zhhr.entity.ScanTemplate;
import com.zhhr.entity.Task;
import com.zhhr.vo.TimedTaskBean;

public interface TaskMapper {
    int deleteByPrimaryKey(String id);

    int insert(Task record);

    int insertSelective(Task record);

    Task selectByPrimaryKey(String id);
    
    Task selectByIDAndCreatedBy(@Param("id")String id,@Param("created_by")String created_by);
    
    Task selectByTaskName(String taskName);

    int updateByPrimaryKeySelective(Task record);

	int updateByNoError(Task record);


    int updateByPrimaryKey(Task record);
    
   // return taskMapper.selectByConditions(created_by,maskingTaskId,databasetype,tasktype,taskstatus,startTime,endTime);
    List<Task> selectByConditions(@Param("userId")String created_by,@Param("maskingTaskId")String maskingTaskId,
    	@Param("database")String databasetype,@Param("taskType")String tasktype,@Param("status")String taskstatus,
    		@Param("enforceStartDate")String startTime,@Param("enforceEndDate")String endTime,@Param("taskName")String taskName);
    
    List<Task> getTaskPage(@Param("taskName")String taskName,@Param("sourceOrTargetName")String sourceOrTargetName,
        	@Param("status")String status,@Param("enforceStartDate")String enforceStartDate,@Param("enforceEndDate")String enforceEndDate,
        		@Param("sOrt")String sOrt,@Param("taskType")String taskType,@Param("userId")String userId
        		);
    
    
    List<Task> getTaskPageSort(@Param("taskName")String taskName,@Param("sourceOrTargetName")String sourceOrTargetName,
    		@Param("status")String status,@Param("enforceStartDate")String enforceStartDate,@Param("enforceEndDate")String enforceEndDate,
    		@Param("sOrt")String sOrt,@Param("taskType")String taskType,@Param("userId")String userId
    		,@Param("onSortColumn")String onSortColumn,@Param("onOrderColumn")String onOrderColumn);
    

    List<Task> getShenheTaskPageSort(@Param("taskName")String taskName,@Param("sourceOrTargetName")String sourceOrTargetName,
    		@Param("status")String status,@Param("enforceStartDate")String enforceStartDate,@Param("enforceEndDate")String enforceEndDate,
    		@Param("sOrt")String sOrt,@Param("taskType")String taskType,@Param("userId")String userId
    		,@Param("onSortColumn")String onSortColumn,@Param("onOrderColumn")String onOrderColumn);
    
    
    
    
    List<Task> getImportTaskPageSort(@Param("taskName")String taskName,@Param("sourceOrTargetName")String sourceOrTargetName,
    		@Param("status")String status,@Param("enforceStartDate")String enforceStartDate,@Param("enforceEndDate")String enforceEndDate,
    		@Param("sOrt")String sOrt,@Param("taskType")String taskType,@Param("userId")String userId
    		,@Param("onSortColumn")String onSortColumn,@Param("onOrderColumn")String onOrderColumn);
    

    
    int delTableColumn(String [] idArr);
    
    int delTable(String [] idArr);
    
    int delTask(String [] idArr);
    
    int IsAuthorized(@Param("sourceId")String sourceId,@Param("userId")String userId);
    
    List<ScanTemplate>getDbCurrentTemplate(@Param("scanTaskId")String scanTaskId);
    
	
	Task checkTaskName(@Param("taskId")String taskId,@Param("taskName")String taskName,@Param("userId")String userId);
	
	
	int checkAlgTemplate(String templateId);

	/**
	 * 根据模板ID查询Task
	 * @param id
	 * @return
	 * @Task
	 */
	List<Task> selectByTemplateId(@Param("templateId")String templateId);
	/**
	 * 修改状态
	 * @return
	 */
	public int modStatus(@Param("taskId")String taskId,@Param("status")String status);
	
	//根据扫描任务id查询是否存在脱敏任务
	int getTaskByscanTaskId(String scanTaskId);
	
	//查询任务通过源目标ID
	List<Task> selectTaskBySourceTargetId(@Param("sourceTargetId")String sourceTargetId,@Param("type")String type);
	//通过source_id,target_id,scan_task_id,template_id查询TASK
	List<Task> getTaskList(@Param("sourceId")String sourceId,@Param("targetId")String targetId,
        	@Param("scanTaskId")String scanTaskId,@Param("templateId")String templateId);
	//通过source_id,target_id,scan_task_id,template_id查询TASK
	List<Task> getTaskListByName(@Param("taskName")String taskName);
	/**
	 * 更新任务任务结束时间为空
	 * @param taskId,status
	 * @return boolean
	 */
	int updateNullTaskEndDate(String taskId);

	/**更新任务开始时间为空
	 * @param taskId
	 */
	void updateNullTaskStartDate(String taskId);

	int addTimedTask(TimedTaskBean vo);

	List<Map> getTimedTasks(String date);

	int delTimedTask(String id);

	TimedTaskBean getTimedTaskByTaskId(String id);

	int updateTimedTask(TimedTaskBean taskvo);
	
	List<Task> getTaskByScanTaskId(String scanTaskId);
	
	List<Map<String,String>> getScanResAttrByTaskId(@Param("taskId") String taskId);

	List<Task> fileTask();	
	/**
	 * @author lgw
	 * @date 2017-4-24 下午02:40:13
	 * @return
	 * @List<Map<String,String>>
	 */
	List<Map<String, String>> getTaskName();

	void deleteTimedTaskByTaskId(String id);

	/**
	 * 清空抽取数据量
	 * @param taskId
	 */
	int updateAttribute9ByTaskId(@Param("taskId")String taskId);
	@SuppressWarnings("rawtypes")
	List<Map> approvalUser();
	

    List<Task> getSuperTaskPageSort(@Param("taskName")String taskName,@Param("sourceOrTargetName")String sourceOrTargetName,
    		@Param("status")String status,@Param("enforceStartDate")String enforceStartDate,@Param("enforceEndDate")String enforceEndDate,
    		@Param("sOrt")String sOrt,@Param("taskType")String taskType,@Param("userId")String userId
    		,@Param("onSortColumn")String onSortColumn,@Param("onOrderColumn")String onOrderColumn);
    
    List<Task> getSuperImportTaskPageSort(@Param("taskName")String taskName,@Param("sourceOrTargetName")String sourceOrTargetName,
    		@Param("status")String status,@Param("enforceStartDate")String enforceStartDate,@Param("enforceEndDate")String enforceEndDate,
    		@Param("sOrt")String sOrt,@Param("taskType")String taskType,@Param("userId")String userId
    		,@Param("onSortColumn")String onSortColumn,@Param("onOrderColumn")String onOrderColumn);

    List<TimedTaskBean> getTimedTasksByTaskId(String id);
    
    List<TimedTaskBean> getTimedTaskss(String id);
    
    List<Task> getReviewTaskPageSort(@Param("taskName")String taskName,@Param("sourceOrTargetName")String sourceOrTargetName,
    		@Param("status")String status,@Param("enforceStartDate")String enforceStartDate,@Param("enforceEndDate")String enforceEndDate,
    		@Param("sOrt")String sOrt,@Param("taskType")String taskType,@Param("userId")String userId
    		,@Param("onSortColumn")String onSortColumn,@Param("onOrderColumn")String onOrderColumn);

    
    List<Task> getTasksByDsdCodeAndExeUserid(@Param("dsd_code")String dsd_code,@Param("exeId")String exeId);

	/**
	 * 分行查询当天任务数据
	 * @return
	 */
	List<TaskBranch> queryTask();

	/**
	 * 查询分行表全部任务数据
	 * @return
	 */
	List<TaskBranch> queryBranchTaskAll();

	/**
	 * 批量新增分行任务表
	 * @param list
	 * @return
	 */

	int insertBatchTaskBranch(List<TaskBranch> list);

	/**
	 * 批量更新分行任务表
	 * @return
	 */

	int updateBatchByTaskNameAndOrgName(List<TaskBranch> list);

	/**
	 * 总行查询分行的任务信息返回到页面
	 * @param taskName
	 * @param sourceOrTargetName
	 * @param status
	 * @param enforceStartDate
	 * @param enforceEndDate
	 * @param taskType
	 * @param onSortColumn
	 * @param onOrderColumn
	 * @return
	 */
	List<TaskBranch> getTaskBranchPageSort(
			@Param("taskName")String taskName,
			@Param("sourceOrTargetName")String sourceOrTargetName,
			@Param("status")String status,
			@Param("enforceStartDate")String enforceStartDate,
			@Param("enforceEndDate")String enforceEndDate,
			@Param("sOrt")String sOrt,
			@Param("taskType")String taskType,
			@Param("onSortColumn")String onSortColumn,
			@Param("onOrderColumn")String onOrderColumn,
			@Param("orgName")String orgName);

	/**
	 * 分页查询主节点数据,不区分用户,返回到脱敏任务汇总页面
	 * @param taskName
	 * @param sourceOrTargetName
	 * @param status
	 * @param enforceStartDate
	 * @param enforceEndDate
	 * @param sOrt
	 * @param taskType
	 * @param onSortColumn
	 * @param onOrderColumn
	 * @return
	 */
	List<Task> getTaskPageSortByBranch(@Param("taskName")String taskName,
									   @Param("sourceOrTargetName")String sourceOrTargetName,
									   @Param("status")String status,
									   @Param("enforceStartDate")String enforceStartDate,
									   @Param("enforceEndDate")String enforceEndDate,
									   @Param("sOrt")String sOrt,@Param("taskType")String taskType,
									   @Param("onSortColumn")String onSortColumn,
									   @Param("onOrderColumn")String onOrderColumn);
    	

    
}