package com.zhhr.dao;

import java.util.List;
import java.util.Map;

import org.apache.ibatis.annotations.Param;

import com.zhhr.entity.PortWoTask;
import com.zhhr.entity.MsLog;
import com.zhhr.entity.ScanTemplate;
import com.zhhr.entity.Task;
import com.zhhr.entity.PortWoInfo;
import com.zhhr.vo.TimedTaskBean;

public interface PortInfoMapper {
    int deleteByPrimaryKey(String id);

//    int insert(PortWoInfo record);
    
    int insertSelectiveTable(PortWoTask record);
    
    int insertSelective(PortWoInfo record);
    
    int insertMsLog(MsLog record);

    Task selectByPrimaryKey(String id);

    int updateByPrimaryKeySelective(Task record);
    
    int updateSelective(PortWoInfo record);

    List<PortWoInfo> getImportBaseInfoPageSort(@Param("condition2")String condition2,@Param("sort")String sort,@Param("order")String order);
    
    List<PortWoInfo> getImportBaseInfoPageSort3(@Param("condition2")String condition2,@Param("sort")String sort,
    		@Param("order")String order,@Param("userLogin")String userLogin);
    
    List<PortWoInfo> getImportBaseInfoPageSort1(@Param("woNo")String woNo,@Param("woStatus")String woStatus,@Param("applyPerson")String applyPerson,
    		@Param("dataExpPerson")String dataExpPerson,@Param("dealPerson")String dealPerson,
    		@Param("saveDate")String saveDate,@Param("sendDate")String sendDate,@Param("sort")String sort,@Param("order")String order);
    
    List<PortWoInfo> getImportBaseInfoPageSort2(@Param("woNo")String woNo,@Param("woStatus")String woStatus,@Param("applyPerson")String applyPerson,
    		@Param("dataExpPerson")String dataExpPerson,@Param("dealPerson")String dealPerson,
    		@Param("saveDate")String saveDate,@Param("sendDate")String sendDate,@Param("sort")String sort,
    		@Param("order")String order,@Param("userLogin")String userLogin);
    
    List<PortWoInfo> getImportBaseInfoSort(@Param("woNo")String woNo);
    
    List<PortWoInfo> getImportBaseInfoSortById(@Param("woId")String woId);
    
    List<PortWoTask> getImportWoTaskPageSort(@Param("woNo")String woNo);
    
 //   List<PortWoTask> getApplyTableByNo(@Param("applyNo")String applyNo);
    
 //   List<String> getApplyTableNameByNoAndSource0(@Param("applyNo")String applyNo,@Param("tableOwner")String tableOwner);
    
 //   List<PortWoTask> getApplyTableByNoAndSource(@Param("applyNo")String applyNo,@Param("tableOwner")String tableOwner);
    
    List<String> getApplyTableNameByNoAndSource(@Param("applyNo")String applyNo,@Param("tableOwner")String tableOwner);
    
    List<String> getApplyTableOwnerByNo(@Param("applyNo")String applyNo);
    
    List<PortWoTask> getImportWoTaskSort(@Param("woNo")String woNo,
    		@Param("taskId")String taskId);
    
    int delTableColumn(@Param("applyId")String applyId);
    
    int delTable(@Param("applyId")String applyId);
    
    int delTask(@Param("applyId")String applyId);
    
    int delWoTask(@Param("woNo")String woNo);
    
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
	
	List<Map<String,String>> getElementNameFromTemplateRelation(@Param("templateId") String templateId);

	List<Task> fileTask();	
	/**
	 * @author lgw
	 * @date 2017-4-24 下午02:40:13
	 * @return
	 * @List<Map<String,String>>
	 */
	List<Map<String, String>> getApplyColTable(@Param("applyId") String applyId, @Param("tableId") String tableId);
	/**
	 * 
	 * @param applyId
	 * @return
	 */
	List<Map<String, String>> getApplyTable(@Param("applyId") String applyId);
	/**
	 * 只获取不重复的表
	 * @param applyId
	 * @return
	 */
	List<Map<String, String>> getApplyTable1(@Param("applyId") String applyId);
	/**
	 * 
	 * @param applyId
	 * @return
	 */
	List<Map<String, String>> getApplyTableOwner(@Param("applyId") String applyId);
	/**
	 * 获取父节点所有code
	 * @return
	 */
	List<String> getParentCodes();
	
	List<String> getWoStatusMap();
	
	List<String> getApplyPersonMap();
	
	List<String> getDataExpPersonMap();
	
	List<String> getDealPersonMap();
	
	int getMsLog(@Param("applyNo") String applyNo);
	/**
	 * 将过期记录更新为失效
	 * @param taskId
	 */
	int updateAtMsLogDate(@Param("date")java.sql.Date date);
    
}