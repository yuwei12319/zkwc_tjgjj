package com.zhhr.dao;

import java.util.List;
import java.util.Map;

import com.zhhr.entity.ScanTaskBranch;
import org.apache.ibatis.annotations.Param;

import com.zhhr.entity.ScanTask;
import com.zhhr.vo.ScanTaskBean;
import com.zhhr.vo.ScanTimedVo;

public interface ScanTaskMapper {
	int deleteByPrimaryKey(String scanTaskId);

	int insert(ScanTask record);

	int insertSelective(ScanTask record);

	ScanTask selectByPrimaryKey(String scanTaskId);
	
	ScanTask selectByScanTaskName(String scanTaskName);

	int updateByPrimaryKeySelective(ScanTask record);

	int updateByPrimaryKey(ScanTask record);

	List<Map> selectMapByPrimaryKey(String id);

	// 加载表单数据
	List<ScanTaskBean> getScanConfList(@Param("userId") String userId,
			@Param("scanTaskBean") ScanTaskBean scanTaskBean);
	//扫描后台排序
	List<ScanTaskBean> getScanConfListSort(@Param("userId") String userId,
			@Param("scanTaskBean") ScanTaskBean scanTaskBean,@Param("onSortColumn") String onSortColumn,@Param("onOrderColumn") String onOrderColumn);

	List<ScanTask> getScann(@Param("sourceTargetId") String sourceTargetId);
	
	List<ScanTask> getScannListByName(@Param("scanTaskName") String scanTaskName);

	// 查看名称是否存在
	int getScanConfigByName(String scanTaskName);

	// zxs add
	/**
	 * 查询所有任务的关联信息
	 */
	List<ScanTaskBean> queryAllTaskInfo(String userId);

	/**
	 * 查询出登陆用户下的源库的名称和id
	 * 
	 * @param userId
	 * @return
	 */
	List<Map<String, String>> querySourceNameAndIdByUserId(String userId);

	/**
	 * 查询 hd_scan_task 表中的所有任务名称
	 * 
	 * @return
	 */
	List<Map<String,String>> queryTaskName();

	/**
	 * 查询实体
	 * 
	 * @param scanTaskId
	 * @return
	 */
	ScanTaskBean queryTaskInfoByScanTaskId(String scanTaskId);

	int batchDeleteByScanTaskId(String[] scanTaskIdArray);
	List<ScanTaskBean> indistinctQuery(@Param("userId")String userId,@Param("queryKey")String queryKey);
	// zxs add end
	// 查看扫描用户
	String getScanUsersByscanTaskId(String scanTaskId);

	/**
	 * 根据模板ID查询ScanTask
	 * @param templateId
	 * @return
	 * @ScanTask
	 */
	List<ScanTask> selectByTemplate(String templateId);
	
	List<ScanTask> getScanTaskBySourceTargetId(String sourceTargetId);

	/**
	 * 根据任务编号查询ScanTaskId
	 * @param scanNo
	 * @return
	 * @String
	 */
	ScanTask getScanTaskIdByScanNo(String scanNo);

	/**
	 * 根据ScanTaskId查询模板ID
	 * @param scanTaskId
	 * @return
	 * @String
	 */
	String getTemplateIdByTaskId(String scanTaskId);
	
	/**
	 * zxs 2017-01-12 add
	 * 查询手工配置任务 用于初始化手工配置页面的datagrid 
	 * @param userId
	 * @param scanTaskBean
	 * @return
	 */
	List<ScanTaskBean>  queryManualScanConfigInfo(@Param("userId") String userId,
			@Param("scanTaskBean") ScanTaskBean scanTaskBean);
	/**
	 * zxs 2017-01-12 add
	 * 根据任务id查看任务状态和异常信息
	 * @param String
	 * @return Map
	 */
	Map<String, String> lookStatus(String scanTaskId);
	
	
	int updateNullScanTaskEndDate(@Param("scanTaskId") String scanTaskId);
	
	//根据扫描任务id查询执行中的任务数量
	int getTaskByscanTaskIdAndStatus(String scanTaskId);
    //修改扫描状态
	int updateScanStatusByScanTaskId(@Param("scanTaskId")String scanTaskId, @Param("status")String status);

	/**
	 * 定时任务插入
	 * @param scanTimedVo
	 */
	int addTimedTask(ScanTimedVo scanTimedVo);

	/**
	 * 定时任务修改
	 * @param scanTimedVo
	 * @return
	 */
	int updateTimedTask(ScanTimedVo scanTimedVo);

	/**
	 * 查询定时任务
	 * @param scanTaskId
	 * @return
	 */
	ScanTimedVo getScanTimedVoByScanTaskId(String scanTaskId);
    //扫描合并
	List<ScanTaskBean> scanCombin( @Param("scanTaskIds")List<String> scanTaskIds, @Param("userId")String userId);
	int insertCombin(@Param("scanTaskBean")ScanTask scanTaskBean,  @Param("uuid")String uuid);
	List<ScanTaskBean> getAllScanTaskName();
	
	//根据用户获取所有扫描任务id和名称
	List<Map<String, String>> getScanTask(@Param("ids")String[] ids, @Param("userId")String userId);

	/**
	 * 根据任务id获取扫描任务
	 * @param taskIds
	 * @return
	 */
	List<ScanTask> getTaskByScanIds(@Param("taskIds")String[] taskIds);

	
	int updateCompleteCount(@Param("scanTaskId") String scanTaskId);
	
	List<ScanTaskBean> getScanTaskListSort(@Param("userId") String userId,
			@Param("scanTaskBean") ScanTaskBean scanTaskBean,@Param("onSortColumn") String onSortColumn,@Param("onOrderColumn") String onOrderColumn);


	//根据扫描任务id查询对比执行中的任务数量
	int getCompareTaskByscanTaskIdAndStatus(String scanTaskId);

	int updateNullScanTaskCompareEndDate(@Param("scanTaskId") String scanTaskId);

	/**
	 * 查看对比状态
	 * @param scanTaskId
	 * @return
	 */
	Map<String, String> lookCompareStatus(String scanTaskId);

	//修改对比扫描状态
	int updateCompareScanStatusByScanTaskId(@Param("scanTaskId")String scanTaskId, @Param("status")String status);

	/**
	 * 查询手工配置的扫描任务的相关数据 用于返回给总行
	 */
	List<ScanTaskBranch> queryBranchManualScanConfigInfo();

	/**
	 * 总行批量保存分行的手工配置的扫描任务的相关数据
	 */
	int branchInsertBatch(List<ScanTaskBranch> list);

	/**
	 * 总行批量更新分行的手工配置的扫描任务的相关数据
	 */
	int branchUpdateBatch(List<ScanTaskBranch> list);

	/**
	 * 查询分行手工配置信息
	 * @return
	 */
	List<ScanTaskBranch> queryScanTaskBranchAll();

	/**
	 * 总行查询分行的配置任务信息返回到页面
	 * @param scanTaskBranch
	 * @return
	 */

	List<ScanTaskBean> queryBranchManualScanConfig(@Param("scanTaskBranch") ScanTaskBranch scanTaskBranch);
	/**
	 * 查询手工配置任务不区分用户 用于初始化配置汇总页面的datagrid
	 * @param scanTaskBean
	 * @return
	 */
	List<ScanTaskBean> selectManualScanConfig(@Param("scanTaskBean") ScanTaskBean scanTaskBean);



}