package com.zhhr.service;

import com.zhhr.entity.*;
import com.zhhr.entity_http.AutoDsdSourceTask;
import com.zhhr.entity_http.AutoDsdTask;
import com.zhhr.vo.*;
import net.sf.json.JSONObject;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

public interface SyncScanService {

    /**
     * 获取任务信息
     * @param id
     * @return
     */
    public ScanSyncTask getScanTaskById(String id);

    /**
     * 获取任务信息(按scanTaskName)
     * @param id
     * @return
     */
    public ScanSyncTask getScanTaskByScanTaskName(String scanTaskName);

    /**
     * 获取源数据信息
     * @param id
     * @return
     */
    public SourceTargetDef getSourceTargetDefById(String id);

    /**
     * 去执行扫描
     * @param operate  操作
     * @param user     用户信息
     * @param scanTaskId 扫描任务id
     * @return
     */
    public Map<String,Object> goScan(String operate, Users user, String scanTaskId, String realPath);

    /**加载表单数据
     * @param scanTaskBean
     * @param user
     * @return
     */
    public List<ScanTaskBean> getScanConfList(String userId, ScanTaskBean scanTaskBean, String onSortColumn, String onOrderColumn);

    /**加载数据源
     * @param string
     * @return
     */
    public List<Map<String, String>> getSourceList(String string);

    //加载数据源(下拉菜单,添加扫描任务)
    public List<Map<String, String>> getAddScanSourceList(String userId);
    //加载模板
    public List<Map<String, String>> getTemplate();
    //创建扫描任务
    public int addScanConfig(ScanSyncTask scanTask, Users user, String columnNameAndElementIdStr);

    //编辑页面回显
    public ScanSyncTask getScanTaskByScanId(String scanTaskId);

    //查看名称是否存在
    public int getScanConfigByName(String scanTaskName);
    //修改扫描配置
    public int editScanConfig(ScanSyncTask scanTask,String columnNameAndElementIdStr);
    public List<ScanTaskBean> indistinctQuery(String userId,String queryKey);

    //zxs add
    /**
     * zxs
     * 查询出任务的所有相关信息
     * @return
     */
    public List<ScanTaskBean> queryAllTaskInfo(String userId);
    /**
     * 根据任务id删除
     * @return
     */
    public int deleteByPrimaryKey(String scanTaskId);
    /**
     * 根据当前登陆的用户Id 获得源库的id 和 源库的name
     * @param userId
     * @return
     */
    public List<Map<String, String>> getModel(String userId);
    /**
     * 根据任务ID查出任务详情
     * @param scanTaskId
     * @return
     */
    public List<ScanSyncResults> queryTaskDetails(String scanTaskId);
    /**
     * 保存手工配置的新增任务
     * @return
     */
    public int checkAndSaveTask(ScanTask scanTask,String scanResultsdata,String userId);
    public int save(List<ScanResults> s );
    /**
     * 核对任务名称是否存在
     * @param scanTaskName
     * @return
     */
    public boolean check(String scanTaskName,String sourceAndTargetId);
    /**
     * 查询实体用于回显
     * @param scanTaskId
     * @return
     */
    public JSONObject queryScanTaskAllInfo(String scanTaskId);
    public ScanTaskAllInfo queryTaskInfoByScanTaskId(String scanTaskId);
    public int updateByPrimaryKeySelective(ScanSyncTask record);

    //zxs add end

    //删除扫描配置
    public int delScanConfig(String scanTaskId);

    //扫描结果回显
    public List<SyncScanResultsBean> getScanConfResult(String scanTaskId, ScanResultsBean scanResultsBean, String onSortColumn, String onOrderColumn);
    //查看扫描用户
    public List<Map<String, String>> getScanUsersByscanTaskId(String scanTaskId);

    /**
     * 根据模板id查询出模板下的算法名称和算法的id
     * @author zhangxiaoshan
     * @param emplateId
     * @return
     */
    public List<Map<String,String>> querySecurityIdAndNameByTemplateId(String emplateId);
    /**
     * 根据模板id查询出模板下的敏感匹配项名称和敏感匹配项的id
     * @param templateId
     * @return
     */
    public List<Map<String,String>> queryElementIdAndName(String templateId);

    //删除及批量删除扫描结果
    public int delScanResults(String ids);
    //根据模板id查询敏感信息id和敏感信息名称
    public List<Map<String, String>> getElementsByTemplateId(String templateId);
    //根据模板id,敏感信息id查询脱敏算法
    public Map<String, String> getSecurityRuleIdByElementId(String templateId,
                                                            String elementId);

    public int updateScanTaskAndResults(ScanTask scanTask,String scanTaskId,String scanResultsdata,String userId);
    /**
     * 批量删除 扫描任务及扫描结果
     * @param scanTaskId
     * @return
     */
    public boolean deleteScanTaskAndScanResults(String scanTaskIds);

    //更新扫描结果
    public int updateScanResult(ScanResults scanResults);
    //通过样本更新扫描结果
    public int updateScanResultBySample(ScanResults scanResults, String templateId);

    //表级样本获取列名
    public String tableSampleView(String scanTaskId, String owner,
                                  String tableName);



    public ScanSyncTask selectByPrimaryKey(String scanTaskId);
    //查看扫描结果(不分页)
    public List<ScanSyncResults> getScanResults(String scanTaskId);


    //通过taskId查询所有的扫描结果
    public List<ScanResultsBean> getScanConfResultAll(String scanTaskId,String sensitive);

    //查询扫描结果(不分页)根据表拥有者,表名查询
    public List<ScanResultsBean> getScanConfResultNoPage(String scanTaskId,
                                                         ScanResultsBean scanResultsBean);
    //更新扫描结果状态
    public int saveTableSampleEdit(ScanResultsList scanResultsList, String templateId);

    //样本查看列级
    public DbLink getColumnSample(String scanTaskId, String sourceTargetId, String owner,
                                  String tableName, String colName);
    //样本查看表级
    public DbLink getTableSample(String sourceTargetId, String owner,
                                 String tableName, String scanTaskId);
    //对比样本查看表级
    public JSONObject getTableContrastSample(String taskId, String tableId);
    //根据扫描任务id查询是否存在脱敏任务
    public Map<String,Integer> getTaskByscanTaskId(String scanTaskId);

    //--------------------------------------------------2017-01-12  zxs add------------------------------------------------
    /**
     * zxs add 2017-01-12
     * @param userId
     * @param scanTaskBean
     * @return List<ScanTaskBean>
     * 查询手工配置的扫描任务的相关数据 用于初始化 manual_scan_configuration.jsp 的datagrid
     */
    public List<ScanTaskBean>  queryManualScanConfigInfo(String userId,ScanTaskBean scanTaskBean);
    public JSONObject loadDataBaseAndTemplate(String userId);
    /**
     * 预览任务状态
     *  zxs add 2017-01-12
     * @param scanTaskId
     * @return JSONObject
     */
    public JSONObject lookStatus(String scanTaskId);
    //-----------------------------------------------zxs add end------------------------------------------------
    /**
     * 根据任务编号查询ScanTask
     * @param scanNo
     * @return
     * @String
     */
    public ScanSyncTask getScanTaskIdByScanNo(String scanNo);

    /**
     * 根据ScanTaskId获取模板ID
     * @param scanTaskId
     * @return
     * @String
     */
    public String getTemplateIdByTaskId(String scanTaskId);

    public JSONObject getScanedColumnAndTemplate(String scanTaskId ,String templateId);

    /**校验名称和源是否存在
     * @param scanTask
     * @return
     */
    public boolean checkSourceAndTarget(ScanSyncTask scanTask);

    /**校验脱敏对象是否为空
     * @param scanTask
     * @return
     */
    public boolean checkTableOwner(ScanSyncTask scanTask);

    /**
     * 获取源描述OLD
     * @return
     */
    public List<Map<String,String>> getOldSourceList(String userId);

    /**
     * 获取KB
     * @return
     */
    public List<Map<String,String>> getKB();

    /**重新执行扫描任务
     * @param user
     * @param scanTaskId
     * @return
     */
    @SuppressWarnings("rawtypes")
    public Map restartTask(Users user, String scanTaskId,String realPath);

    /**校验文件是否存在
     * @param sourceId
     * @return
     */
    public boolean isFileExist(String sourceId);

    /**
     * 导入脱敏授权
     * @author liguowen
     * @date 2017-2-21 下午02:53:23
     * @param user
     * @param uploadfile
     * @return
     * @boolean
     */
    public String importExcel(Users user, MultipartFile uploadfile);

    /**
     * 更新任务状态
     * @author lgw
     * @date 2017-3-17 上午09:27:38
     * @param scanTask
     * @void
     */
    public void updateStatusByPrimaryKey(ScanSyncTask scanTask);

    /**
     * 查询所有的算法id和name
     * zxs add
     * @return
     */
    public List<Map<String,String>> getAllAlgorithmIdAndName();

    /**
     * 查询源的类型（文件或数据库）
     * @param dataSourceId
     * @return
     */
    public String isFileOrDataBase(String dataSourceId);


    /**
     * //17-6-2 扫描结果错误信息回显
     * <p>Title: getScanConfErrorInfoResult</p>
     * <p>Description: </p>
     * @param scanTaskId
     * @param scanResultsBean
     * @param onSortColumn
     * @param onOrderColumn
     * @return
     */
    public List<ScanResultConfErrorInfBean> getScanConfErrorInfoResult(String scanTaskId, ScanResultConfErrorInfBean scanResultConfErrorInfBean,String onSortColumn,String onOrderColumn);


    /**
     * 针对按表扫描,插入要扫描的表
     * @param scanTask
     * @param scanResultsdata
     * @return
     */
    public ScanSyncTask addScanTables(ScanSyncTask scanTask, String scanResultsdata);

    /**
     * 查询要扫描的表
     * @param scanTaskId
     * @return
     */
    public List<String> queryScanTables(String scanTaskId);

    /**
     * 针对按表扫描,修改要扫描的表
     * @param scanTask
     * @param scanResultsdata
     * @return
     */
    public ScanSyncTask editScanTables(ScanSyncTask scanTask, String scanResultsdata);

    /**
     * 根据上传文件导入要扫描的文件信息
     * @param scanTask
     * @param file
     * @return
     */
    public String addScanTablesByFile(ScanSyncTask scanTask,
                                      MultipartFile file);

    /**
     * 根据上传文件修改要扫描的文件信息
     * @param scanTask
     * @param file
     * @return
     */
    public String editScanTablesByFile(ScanSyncTask scanTask,
                                       MultipartFile file);

    //根据扫描结果id得到敏感信息百分比
    public List<ScanResultsDetail> getPercentByScanResultsId(String scanResultsId);
    //修改扫描状态
    public int updateScanStatusByScanTaskId(String scanTaskId, String status);

    /**
     * 扫描定时任务插入
     * @param scanTimedVo
     */
    public void addTimedTask(ScanTimedVo scanTimedVo);

    /**
     * 删除定时任务
     * @param scanTaskId
     */
    public void deleteTimedTask(String scanTaskId);

    /**
     * 修改定时任务
     * @param scanTimedVo
     * @return
     */
    public int updateTimedTask(ScanTimedVo scanTimedVo);

    /**
     * 查询定时任务
     * @param scanTaskId
     * @return
     */
    public ScanTimedVo getScanTimedVoByScanTaskId(String scanTaskId);
    //扫描合并
    public String scanCombin(String scanTaskId, String combinName,String userid,String templateId);
    //判断合并
    public Boolean checkCombin(String scanTaskId, String userId);

    /**
     * 获取不在ids中的所有扫描任务
     * @param ids
     * @param userId
     * @return
     */
    public List<Map<String, String>> getScanTask(String[] ids, String userId);

    /**
     * 合并到某任务
     * @param scanTaskId 目标任务id
     * @param taskIds 其他的任务id
     * @param combinType 1追加;2覆盖
     * @return
     */
    public String combinToSave(String scanTaskId, String[] taskIds,
                               String combinType);

    public JSONObject getTableContrastSample(String taskId, String tableId, String sort, String order);
    /**
     * 获取导入表信息
     * @param scanTaskId
     * @param scanResultsBean
     * @param onSortColumn
     * @param onOrderColumn
     * @return
     */
    public List<ScanTaskTables> getScanImpTabs(String scanTaskId, ScanResultsBean scanResultsBean,String onSortColumn,String onOrderColumn) ;


    public String tableSampleSensitiveView(String scanTaskId, String owner,
                                           String tableName) ;

    /**加载表单数据
     * @param scanTaskBean
     * @param user
     * @return
     */
    public List<ScanTaskBean> getScanTaskList(String userId, ScanTaskBean scanTaskBean,String onSortColumn,String onOrderColumn);


    /**
     * 导入导数单
     * @author liguowen
     * @date 2017-2-21 下午02:53:23
     * @param user
     * @param uploadfile
     * @return
     * @boolean
     */
    public String importExceldsd(Users user, MultipartFile uploadfile);
    /**
     * 导入导数单 校验
     * @param user
     * @param uploadfile
     * @return
     */
    public String importCheckExceldsd(Users user, MultipartFile uploadfile);

    /**
     * 自动化导入导数单
     * @author yuw
     * @date 2022-1-17 下午02:53:23
     * @param user
     * @param uploadfile
     * @return
     * @boolean
     */
    public String autoImportExceldsd(AutoDsdTask autoDsdTask, AutoDsdSourceTask autoDsdSourceTask, Users user, MultipartFile uploadfile, String scan_name, String scanTaskId);

    public void autoScanAndSync(boolean autoTag);
}
