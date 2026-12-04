package com.zhhr.service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.core.mask.bean.TableTaskMsg;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.vo.TableTaskBean;
import com.zhhr.vo.TableTaskErrorinfoBean;

public interface TableTaskService {
	/**
	 * ID查询
	 * @param taskId
	 * @return
	 */
	List<TableTask> getTableTaskByTaskId(String taskId);
	
	/**
	 * 通过条件查询
	 * @param tableTask
	 * @return
	 */
	List<TableTask> getTabTaskPageByContition(TableTaskBean tableTask);
	//排序
	List<TableTask> getTabTaskPageByContition(TableTaskBean tableTask,String onSortColumn,String onOrderColumn);
	//排序
	List<TableTask> getTabTaskPageByContitionMs(TableTaskBean tableTask,String onSortColumn,String onOrderColumn);
	/**
	 * @param tableId
	 * @return
	 */
	TableTask selectByPrimaryKey(String tableId);
	
	TableTask selectMsByPrimaryKey(String tableId);
	
	/**
	 * 修改表任务
	 * @param tableId
	 * @param delTable 
	 * @return
	 */
	public int modTableTask(String tableId,String seqLevel,String maskWay,String splitNumber,
			String submitNumber,String rebuildTarget,String disableStatus,int threadCount,int tableTaskStatus, String delTable);	
	/**
	 * 修改执行条件
	 * @param tableId
	 * @return
	 */
	
	 int updateByTableid(String tableid);
	/**
	 * 状态置返
	 * @param taskId
	 * @return
	 */
	public int statusReset(String taskId);
	/**
	 * 设置状态
	 * @param taskId
	 * @param disableStatus
	 * @return
	 */
	public int setStatus(String taskId,String disableStatus);

	/**
	 * 启用禁用外键
	 * @author lgw
	 * @date 2017-3-15 上午11:56:37
	 * @param taskId
	 * @param taskType
	 * @param dataBase
	 * @param status
	 * @return
	 * @boolean
	 */
	boolean setForeignkey(String taskId, String taskType, String dataBase,
			String status,String userId,String rebuildTarget,Map<String,String> msgMap);
	
	/**
	 * @author lgw
	 * @date 2017-4-24 下午05:44:28
	 * @param tableOwner
	 * @param taskId
	 * @return
	 * @List<String>
	 */
	List<Map<String,String>> getTables(String tableOwner, String scanTaskId,String sourceId,String dataBase);
	/**
	 * @author lgw
	 * @date 2017-4-25 上午10:44:13
	 * @param tableOwner
	 * @param tableName
	 * @param sourceId
	 * @return
	 * @List<Map<String,List<Map<String,String>>>>
	 */
	List<Map<String, List<LinkedHashMap<String, String>>>> getCompareData(String taskId,
			String tableOwner, String tableName, String sourceId);
	/**
	 * 修改执行条件 
	 * @param tableTask
	 * @return
	 */
	int updateByPrimaryKeySelective(TableTask record);
	/**
	 * 根据任务id 修改表的脱敏方式
	 *  @author qsf 0517
	 * @param taskId
	 * @return
	 */
	public int updateMaskWayByTaskId(String beforemaskWay,String taskId,String aftermaskWay);

	/**
	 * 根据任务id 修改表的状态
	 * @param beforeStatus
	 * @param taskId
	 * @param afterStatus
	 * @return
	 */
	public int updateStatusTaskId(String beforeStatus,String taskId,String afterStatus);
	/**
	 * 根据tableid查询此表错误信息  qsf 170605
	 * <p>Title: getTabTaskErrorInfByTableId</p>
	 * <p>Description: </p>
	 * @param tableId
	 * @param sort
	 * @param order
	 * @return
	 */
	List<TableTaskErrorinfoBean> getTabTaskErrorInfByTableId(
			String tableId,
				String sort,
				String order);

	List<TableTaskErrorinfoBean> getTabTaskErrorInfByTaskId(
		String taskId,
			String sort,
			String order);

	int modTableTaskBack(
		String tableId,
			String seqLevel,
			String maskWay,
			String splitNumber,
			String submitNumber,
			String rebuildTarget,
			String disableStatus,
			int threadCount,
			int tableTaskStatus,
			String dropTmp, String isSysCount, String skipDirtyData, String subcategory);

	/**
	 * 导出任务所有表的敏感项的校验信息
	 * @param taskID
	 * @return
	 */
	List<Map<String, Object>> exportTaskTmp(String taskID);
	
	/**
	 * 导出任务所有表的敏感项的校验信息
	 * @param taskID
	 * @return
	 */
	List<Map<String, Object>> exportTableTmp(String tableID);
      //获取tableID
	String getTableIdByTaskIdAndTableName(String taskId,String tableName);
	
	  //获取tableID们
	List<String> getTableIdsByTaskIdAndTableName(String taskId,String tableName);
	
     //按条件执行启用禁用 
	int setStatusByCondition(String taskIddisableStatus, TableTaskBean tableTask);
	
	/**
	 * 通过
	 * @param taskId  任务id
	 * @param tableOwner  表用户
	 * @param tableName   表名
	 * @return
	 */
	String getTableIdByTaskIdAndTableOwnerAndTableName(String taskId,String tableOwner,String tableName,String disableStatus,String runType);
	
	public List<TableTask> getTableTaskByTaskIdAndTableOwner(String taskId,String tableOwner,String disableStatus,String runType);
	
	
	/**
	 * 重新执行tableTask
	 * @param taskId
	 * @return
	 */
	public List<TableTask> getDisableTableTaskByTaskId(String taskId);
	
	//执行(只执行失败的,但是第一次执行执行所有)
	public List<TableTask> getDisableAndFailTableTaskByTaskId(String taskId);

	int setStatusBySelect(String tableId, String disableStatus);

	/**
	 * 表任务校验表空间
	 * @param tableTask
	 * @return
	 */
	TableTaskMsg checkTableSpace(TableTask tableTask);
	
	
	List<Map<String,Object>> getTableExamine(Integer page,Integer rows, String dataBase,String taskType,TableTask tableTask);
	
	Map<String,String>  getTableExamineTitle(String dataBase,String taskType,TableTask tableTask);
	//String getTableExamineTitle(String dataBase,String taskType,TableTask tableTask);
	int deleteByTableid(String tableid);
} 
