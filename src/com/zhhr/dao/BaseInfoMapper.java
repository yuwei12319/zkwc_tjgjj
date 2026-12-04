package com.zhhr.dao;

import java.util.List;
import java.util.Map;

import org.apache.ibatis.annotations.Param;

import com.zhhr.entity.ApplyCol;
import com.zhhr.entity.ApplyTable;
import com.zhhr.entity.MsQuery;
import com.zhhr.entity.MsLog;
import com.zhhr.entity.MsTableColumnsTask;
import com.zhhr.entity.MsTableTask;
import com.zhhr.entity.ScanTemplate;
import com.zhhr.entity.Task;
import com.zhhr.entity.BaseInfo;
import com.zhhr.vo.MaskCol;
import com.zhhr.vo.TimedTaskBean;

public interface BaseInfoMapper {
    int deleteByPrimaryKey(String id);

    int insert(BaseInfo record);

    int insertSelectiveCol(ApplyCol record);
    
    int insertSelectiveTable(ApplyTable record);
    
    int insertSelective(BaseInfo record);
    
    int insertMsLog(MsLog record);

    Task selectByPrimaryKey(String id);

    int updateByPrimaryKeySelective(Task record);

    int updateByPrimaryKey(Task record);

    List<BaseInfo> getImportBaseInfoPageSort(@Param("condition2")String condition2,@Param("sort")String sort,@Param("order")String order);
    
    List<BaseInfo> getImportBaseInfoSort(@Param("applyNo")String applyNo);
    
    List<ApplyTable> getImportApplyTablePageSort(@Param("applyNo")String applyNo);
    
    List<ApplyTable> getApplyTableByNo(@Param("applyNo")String applyNo);
    
    List<String> getApplyTableNameByNoAndSource0(@Param("applyNo")String applyNo,@Param("tableOwner")String tableOwner);
    
    List<ApplyTable> getApplyTableByNoAndSource(@Param("applyNo")String applyNo,@Param("tableOwner")String tableOwner);
    
    List<String> getApplyTableNameByNoAndSource(@Param("applyNo")String applyNo,@Param("tableOwner")String tableOwner);
    
    List<String> getApplyTableOwnerByNo(@Param("applyNo")String applyNo);
    
    List<ApplyTable> getImportApplyTableSort(@Param("applyNo")String applyNo,
    		@Param("applyTableId")String applyTableId);
    
    List<ApplyCol> getImportApplyColAllSort(@Param("applyNo")String applyNo,
    		@Param("applyTableId")String applyTableId);
    
    List<ApplyCol> getApplyColByTable(@Param("applyNo")String applyNo,
    		@Param("applyTableName")String applyTableName,
    		@Param("applyTableOwner")String applyTableOwner);
    
    int delTableColumn(@Param("applyId")String applyId);
    
    int delTable(@Param("applyId")String applyId);
    
    int delTask(@Param("applyId")String applyId);
    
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
	/**
	 * 所有父节点信息
	 * @return
	 */
	List<MsQuery> getParentQuerys();
	/**
	 * 所有节点信息
	 * @return
	 */
	List<MsQuery> getAllQuerys();
	/**
	 * 根据父节点code查询子节点数据
	 * @param code
	 * @return
	 */
	List<MsQuery> getQueryByParentValue(String code);
	int getMsLog(@Param("applyNo") String applyNo);
	/**
	 * 将过期记录更新为失效
	 * @param taskId
	 */
	int updateAtMsLogDate(@Param("date")java.sql.Date date);
	//通过表任务id获取脱敏列--MS脱敏方式使用
    List<MaskCol> getMaskColsMs(@Param("table_id")String tableId,@Param("config_id")String configId);
    
}