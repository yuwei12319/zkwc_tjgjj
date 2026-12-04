package com.zhhr.dao;


import com.zhhr.entity.ScanSyncTask;
import com.zhhr.vo.ScanTaskBean;
import com.zhhr.vo.ScanTimedVo;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

public interface ScanSyncTaskMapper {
    int deleteByPrimaryKey(String scanTaskId);

    int insert(ScanSyncTask record);

    int insertSelective(ScanSyncTask record);

    ScanSyncTask selectByPrimaryKey(String scanTaskId);

    ScanSyncTask selectByScanTaskName(String scanTaskName);

    int updateByPrimaryKeySelective(ScanSyncTask record);

    int updateByPrimaryKey(ScanSyncTask record);

    List<Map> selectMapByPrimaryKey(String id);

    // 加载表单数据
    List<ScanTaskBean> getScanConfList(@Param("userId") String userId,
                                       @Param("scanTaskBean") ScanTaskBean scanTaskBean);
    //扫描后台排序
    List<ScanTaskBean> getScanConfListSort(@Param("userId") String userId,
                                           @Param("scanTaskBean") ScanTaskBean scanTaskBean,@Param("onSortColumn") String onSortColumn,@Param("onOrderColumn") String onOrderColumn);

    List<ScanSyncTask> getScann(@Param("sourceTargetId") String sourceTargetId);

    List<ScanSyncTask> getScannListByName(@Param("scanTaskName") String scanTaskName);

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
    List<ScanSyncTask> selectByTemplate(String templateId);

    List<ScanSyncTask> getScanTaskBySourceTargetId(String sourceTargetId);

    /**
     * 根据任务编号查询ScanTaskId
     * @param scanNo
     * @return
     * @String
     */
    ScanSyncTask getScanTaskIdByScanNo(String scanNo);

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
    int insertCombin(@Param("scanTaskBean")ScanSyncTask scanTaskBean,  @Param("uuid")String uuid);
    List<ScanTaskBean> getAllScanTaskName();

    //根据用户获取所有扫描任务id和名称
    List<Map<String, String>> getScanTask(@Param("ids")String[] ids, @Param("userId")String userId);

    /**
     * 根据任务id获取扫描任务
     * @param taskIds
     * @return
     */
    List<ScanSyncTask> getTaskByScanIds(@Param("taskIds")String[] taskIds);


    int updateCompleteCount(@Param("scanTaskId") String scanTaskId);

    List<ScanTaskBean> getScanTaskListSort(@Param("userId") String userId,
                                           @Param("scanTaskBean") ScanTaskBean scanTaskBean,@Param("onSortColumn") String onSortColumn,@Param("onOrderColumn") String onOrderColumn);

}