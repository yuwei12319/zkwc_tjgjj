package com.zhhr.service;
import java.util.List;
import java.util.Map;

import org.springframework.web.multipart.MultipartFile;

import com.github.pagehelper.PageInfo;
import com.zhhr.entity.ApplyTable;
import com.zhhr.entity.Users;
import com.zhhr.vo.ApplyColBean;
import com.zhhr.vo.ApplyTableBean;
import com.zhhr.vo.BaseInfoBean;
import com.zhhr.vo.MsTableColumnTaskBean;
import com.zhhr.vo.MsTableTaskBean;

public interface BaseInfoService {
	/**
	 * 分页查询
	 * @param taskName
	 * @param sourceOrTargetName
	 * @param status
	 * @param enforceStartDate
	 * @param enforceEndDate
	 * @param sOrt
	 * @return
	 */
//	public PageInfo<TaskBean> getTaskPage(String taskName,String sourceOrTargetName,
//			String status,String enforceStartDate,String enforceEndDate,String sOrt,String taskType,String userId) ;
//	public PageInfo<TaskBean> getTaskPage(String taskName,String sourceOrTargetName,
//			String status,String enforceStartDate,String enforceEndDate,String sOrt,String taskType,String userId,String onSortColumn,String onOrderColumn) ;

	
	
	public PageInfo<BaseInfoBean> getImportBaseInfoPage(String condition2,String sort,String order) ;
	
	public PageInfo<MsTableTaskBean> getImportMsTableTaskInfoPage(String sourceName,String tableOwner,String tableName) ;
	
	public PageInfo<BaseInfoBean> getImportBaseInfo(String applyNo) ;
	
	public PageInfo<MsTableTaskBean> getImportMsTableTask(String tableId) ;
	
	public PageInfo<MsTableColumnTaskBean> getImportMsTableColumnsTask(String tableId) ;
	
	public PageInfo<ApplyTableBean> getImportApplyTablePage(String applyNo) ;
	
	public PageInfo<ApplyTableBean> getImportApplyTable(String applyNo,String applyTableId) ;
	
	public List<ApplyTable> getImportApplyTableByNo(String applyNo);
	
	public PageInfo<ApplyColBean> getImportApplyColAll(String applyNo,String applyTableId) ;
	
	public String[] checkAndImpExcel(MultipartFile uploadfile,Users user);
	
	public String[] checkAndImpMsTableTaskExcel(MultipartFile uploadfile,Users user);
	
	public int getLogList(String applyNo);
//	/**
//	 * 通过ID查询
//	 * @param id
//	 * @return
//	 */
//	public Task selectByPrimaryKey(String id);
//	/**
//	 * 修改
//	 * @param record
//	 * @return
//	 */
//    public int updateByPrimaryKeySelective(Task record,String releation,String userId);
//	
//	/**
//	 * 删除
//	 */
//	public int delTask(String id);
//	
//	/**
//	 * 获取源
//	 * @return
//	 */
//	public List<Map<String,String>> getSource(String mediaType,String userId);
//	
//	/**
//	 * 获取目标
//	 */
//	public List<Map<String,String>> getTarget(String mediaType,String userId,String sourceId);
//	/**
//	 * 获取扫描
//	 * @param userId
//	 * @return
//	 */
//	public List<Map<String,String>> getScann(String sourceTargetId);
//	/**
//	 * 获取算法模板
//	 * @return
//	 */
//	public List<ScanTemplate> getDbScanTemplate();
//	/**
//	 * 获取DB用户
//	 * @param sourceId
//	 */
//	public EasyTreeData getDbUser(String sourceTargetId,String type);
//	/**
//	 * 获取DB用户
//	 * @param sourceId
//	 */
//	public List<Map<String,String>> getDbUserList(String sourceTargetId,String type);
//	/**
//	 * 获取任务源
//	 * @param sourceId
//	 */
//	public EasyTreeData getSourceUser(String taskId,String type);	
//	/**
//	 * 添加任务
//	 * @param dbUser
//	 * @param taskBean
//	 */
//	public int addTask(String id,String sourceTableOwner,String targetTableOwner,Task taskBean,String userId);
//	/**
//	 * 校验任务名
//	 * @param taskId
//	 * @param taskName
//	 * @return
//	 */
//	public Task checkTaskName(String taskId,String taskName,String userId);
//	/**
//	 * 判断是否授权
//	 * @param sourceId
//	 * @param userId
//	 * @return
//	 */
//	public int IsAuthorized(String sourceId,String userId);
//	/**
//	 * 获取当前模板
//	 * @param scanTaskId
//	 * @return
//	 */
//	public List<ScanTemplate> getCurrentTemplate(String scanTaskId);
//	/**
//	 * 获取列任务
//	 */
//	public List<TableColumnsTask> getColumnTask(String tableId);
//	/**
//	 * 获取算法模板
//	 * @param user
//	 * @param scanTaskId
//	 * @param sourceId
//	 * @return
//	 */
//	public List<ScanTemplate> getAlgorithmTemplate(Users user,String scanTaskId,String sourceId);
//	
//	/**
//	 * 获取文件URL
//	 * @param sourceId
//	 */
//	public EasyTreeData getFileUrl(String sourceTargetId,String type,String taskType);	
//	/**
//	 * 脱敏扫描
//	 * @return
//	 */
//	public List<Map> getScanTask(String scanTaskId);
//	/**
//	 * 算法模板
//	 */
//	public List<Map> getTemplate(String templateId);
//	/**
//	 * 通过任务ID获取关系
//	 */
//	public  List<TaskTabownerRelation> getTaskTabOwnerReltion(String taskId);
//	/**
//	 * 任务状态详细
//	 * @return
//	 */
//	public TaskStatusPro lookTaskStatus(String taskId);
//	/**
//	 * 修改状态
//	 * @return
//	 */
//	public int modStatus(String taskId,String status);
//	/**
//	 * 获取源目标
//	 */
//	public List<Map> getSourceTargetById(String Id,String mediaType,String userId);
//	
//	/**校验是否可以执行
//	 * @param targetDef 
//	 * @param sourceDef 
//	 * @return
//	 */
//	public TaskMsg checkExecuted(Task task, SourceTargetDef sourceDef, SourceTargetDef targetDef);
//	
//	/**
//	 * 查询预处理关系
//	 */
//	public int getPrepareRel(String taskId,String releation);
//	/**
//	 * 更新表任务
//	 */
//	int updateTableTask(Task task);
//	
//	public int addTimedTask(TimedTaskBean vo);
//	public List<Map> getTimedTasks(String date);
//	public int delTimedTask(String id);
//	public TimedTaskBean getTimedTaskByTaskId(String id);
//	public int updateTimedTask(TimedTaskBean taskvo); 
//	//获取表空间
//	public EasyTreeData getTablespaceByTaskId(String taskId,String type);
//	//添加库结构迁移
//	public int addDbStructureTask(String sourceTableOwner,String targetTableOwner,DbStructure dbStructure,Users user);
//	//获取版本
//	public List<Map<String,String>>getVer(String taskId,String type, String database);
//	//获取类型
//	public List<Map<String,String>> getOptType(String taskId);
//	//查询DbStructure
//	public DbStructure getFileMes(String taskId);
//	//库结构迁移表空间关系
//	public List<TaskTableSpaceReleation> getSourceTableSpaceRel(String taskId);
//	//编辑
//	public int modDbStructureTask(String sourceTableOwner,String targetTableOwner,DbStructure dbStructure,Users user);
//	//获取scanResult attribute1
//	public List<Map<String,String>> getScanResAttrByTaskId(String taskId);
//	/**
//	 * @author lgw
//	 * @date 2017-4-24 下午02:38:11
//	 * @return
//	 * @List<Map<String,String>>
//	 */
//	public List<Map<String, String>> getTaskName();
//	
//	//Hive 用于查询文件是否上传成功
//	public int getUploadState(String taskId, String tableId);
//	
//	//Hive 用于上传文件成功后更新状态，成功Y 不成功为N,默认为空
//	public int updateUploadStatebyId(String uploadState,String id);
//	
//	//修改任务下的所有表任务
//	public void updateTableTasks(Task task, Task task1);
//	
//	//更新表任务是否跳过脏数据,是否取自系统表
//	public void updateSkipDirtyDataOrIsSysCount(Task task, Task task1);
//	/**
//	 * 任务状态详细--完成条数
//	 * @return
//	 */
//	public TaskStatusPro lookTaskStatus1(String taskId);
//
//	/**
//	 * 文件导入脱敏信息
//	 * @param uploadfile
//	 * @param scanTaskId
//	 * @return
//	 */
//	public String uploadFile(MultipartFile uploadfile, String taskId);
//	public void deleteTimedTask(String id);
//	
//	/**
//	 * 添加抽取数据
//	 * @param countData
//	 * @param countData 
//	 * @return
//	 */
//	public String addCountData(String taskId, String countData);
//	public EasyTreeData getDB2TablespaceByTaskId(String taskId, String type);
}
