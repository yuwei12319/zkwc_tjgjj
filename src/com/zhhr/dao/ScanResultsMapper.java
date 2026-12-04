package com.zhhr.dao;

import java.util.List;
import java.util.Map;
import java.util.Set;

import org.apache.ibatis.annotations.Param;
import org.springframework.dao.DataAccessException;

import com.zhhr.entity.ScanResults;
import com.zhhr.vo.ScanResultCountVo;
import com.zhhr.vo.ScanResultsBean;
import com.zhhr.vo.ScanResultsVo;

/**
 * @author Administrator
 *
 */
public interface ScanResultsMapper {
    int deleteByPrimaryKey(String scanResultsId);

	int deleteByScanResult(ScanResults record);

    int insert(ScanResults record) throws DataAccessException;

    int insertSelective(ScanResults record);

    ScanResults selectByPrimaryKey(String scanResultsId);

    int updateByPrimaryKeySelective(ScanResults record);

    int updateByPrimaryKey(ScanResults record);
    
    
    int selectByScanResults(ScanResults record);

	ScanResults selectScanResultByScanResult(ScanResults ScanResult);

    int deleteByTaskId(String taskId) throws DataAccessException;
    List<ScanResults> queryTaskDetails(String scanTaskId);
    //扫描结果回显
	List<ScanResultsBean> getScanConfResult(@Param("scanTaskId")String scanTaskId, @Param("scanResultsBean")ScanResultsBean scanResultsBean
			);
	//后台排序
	List<ScanResultsBean> getScanConfResultSort(@Param("scanTaskId")String scanTaskId, @Param("scanResultsBean")ScanResultsBean scanResultsBean
			,@Param("onSortColumn")String onSortColumn,@Param("onOrderColumn")String onOrderColumn);

	//后台排序
	List<ScanResultsBean> getScanConfResultSortByAll(@Param("scanTaskId")String scanTaskId, @Param("scanResultsBean")ScanResultsBean scanResultsBean
			,@Param("onSortColumn")String onSortColumn,@Param("onOrderColumn")String onOrderColumn);
	
	
	//删除扫描结果及批量删除
	int delScanResults(String[] scanResultsIds);
	//zxs add
	//批量插入手工配置的扫描结果
	int batchAddScanResults(List<ScanResults> scanResultsList);
	List<ScanResults> queryScanResultsInfo(@Param("scanTaskId")String scanTaskId);
	int batchDeleteByScanTaskIds(String[] ids);
	//zxs add end
	
	//表级样本获取列名
	List<String> tableSampleView(@Param("scanTaskId")String scanTaskId,@Param("owner")String owner,
			@Param("tableName")String tableName);
	
	//获取扫描结果(不分页)查询去重的表名,表拥有者
	List<ScanResults> getScanResults(String scanTaskId);
	List<ScanResults>  getScanResultsByScanId(String scanTaskId);

	//通过taskId查询所有的扫描结果
	List<ScanResultsBean> getScanConfResultAll(String scanTaskId);
	
	//通过taskId查询所有的扫描结果
	List<ScanResultsBean> getScanConfResultSensitive(String scanTaskId);
	
	//查询扫描结果(不分页)根据表拥有者,表名查询
	List<ScanResultsBean> getScanConfResultNoPage(@Param("scanTaskId")String scanTaskId,
			@Param("scanResultsBean")ScanResultsBean scanResultsBean);
	
	//更新扫描结果
	int saveTableSampleEdit(List<ScanResults> scanResults);

	/**
	 * 批量查询数据
	 * @param list
	 * @void
	 */
	void insertAllData(List<ScanResults> list);
	
	/**
	 * 得到具体表名扫描结果
	 * @param scanTaskId
	 * @param tableOwner
	 * @param tableName
	 * @return
	 */
	List<ScanResults> getScanResultsByTableName(@Param("scanTaskId")String scanTaskId,@Param("tableOwner")String tableOwner,@Param("tableName")String tableName);
	
	/**
	 * 得到具体列名扫描结果
	 * @param scanTaskId
	 * @param tableOwner
	 * @param tableName
	 * @param columnName
	 * @return
	 */
	List<ScanResults> getScanResultsByColumnName(@Param("scanTaskId")String scanTaskId,@Param("tableOwner")String tableOwner,@Param("tableName")String tableName,@Param("columnName")String columnName);
	
	
	/**
	 * 得到具体列名扫描结果
	 * @param scanTaskId
	 * @param tableOwner
	 * @param tableName
	 * @param columnName
	 * @return
	 */
	List<ScanResults> getLikeScanResultsByXmlColumnName(@Param("scanTaskId")String scanTaskId,@Param("tableOwner")String tableOwner,@Param("tableName")String tableName,@Param("columnName")String columnName);
	
	
	
	
	/**
	 * 获取文件扫描结果通过扫描任务id
	 * @param scanTaskId
	 * @return
	 */
	List<ScanResultsVo> getFileScanResultsByScanTaskId(@Param("scanTaskId")String scanTaskId);
	/**
	 * 获取数据库扫描结果通过扫描任务id
	 * @param scanTaskId
	 * @return
	 */
	List<ScanResultsVo> getDBScanResultsByScanTaskId(@Param("scanTaskId")String scanTaskId);
	/**
	 * 获取数据库扫描结果通过扫描任务id
	 * @param scanTaskId
	 * @return
	 */
	List<ScanResultsVo> getTableScanResultsByScanTaskId(@Param("scanTaskId")String scanTaskId);
	
	
	/**
	 * 获取扫描出来的表名s
	 * @param scanTaskId 扫描任务id
	 * @param tableOwner 表用户
	 * @return
	 */
	List<ScanResults> getScanTableByTableOwner(@Param("scanTaskId")String scanTaskId,@Param("tableOwner")String tableOwner);
	/**
	 * 扫描任务id  还有表用户， 查询扫描结果里的所有表名（去重）
	 * @param scanTaskId
	 * @param tableOwner
	 * @return
	 */
	
	List<String> getTableNamesByScanTaskIdAndTableOwner(@Param("scanTaskId")String scanTaskId,@Param("tableOwner")String tableOwner,@Param("status")Integer status);
	
	/**
	 * 扫描任务id  还有表用户， 查询扫描结果里的所有表名（去重）
	 * @param scanTaskId
	 * @param tableOwner
	 * @return
	 */
	
	List<String> getAllTableNamesByScanTaskIdAndTableOwner(@Param("scanTaskId")String scanTaskId,@Param("tableOwner")String tableOwner);
	
	
	
	/**
	 * 获取已配置的脱敏表
	 * @author lgw
	 * @date 2017-3-2 下午05:27:44
	 * @param sourceTargetId

	 * @return
	 * @List<Map<String,String>>
	 */
	List<Map<String, String>> selectScanedTable(@Param("sourceTargetId")String sourceTargetId);
	
	//查询插入AS400临时表(TMFLDCA表)的数据(只查询敏感的)
	List<ScanResultsBean> getAS400_TMFLDCA_ScanConfResult(@Param("scanTaskId")String scanTaskId, @Param("tableOwner")String strTableOwner, @Param("tableName")String strTableName);
	
	//获取扫描结果(不分页)查询去重的表名,表拥有者 (只查询敏感的)
	List<ScanResults> getScanResultOwnerAndNameByScanTaskId(String scanTaskId);
	
	
	/**
	 * @author lgw
	 * @date 2017-4-17 下午04:28:04
	 * @param tableOwner
	 * @param scanTaskId
	 * @return
	 * @Map<String,String>
	 */
	List<Map<String,String>>  selectMaskTable(@Param("tableOwner")String tableOwner,@Param("scanTaskId")String scanTaskId);
	
	/**
	 * 得到审核通过的具体列名扫描结果
	 * @param scanTaskId
	 * @param tableOwner
	 * @param tableName
	 * @param columnName
	 * @return
	 */
	List<ScanResults> getPassScanResultsByColumnName(@Param("scanTaskId")String scanTaskId,@Param("tableOwner")String tableOwner,@Param("tableName")String tableName,@Param("columnName")String columnName);
	
	/**
	 * 得到审核通过的具体表名扫描结果
	 * @param scanTaskId
	 * @param tableOwner
	 * @param tableName
	 * @return
	 */
	List<ScanResults> getPassScanResultsByTableName(@Param("scanTaskId")String scanTaskId,@Param("tableOwner")String tableOwner,@Param("tableName")String tableName);
    
	List<ScanResultsBean> scanCombinResult(@Param("scanTaskIds")List<String> scanTaskIds);
	int updateByscanTaskIds(@Param("scanTaskIds")List<String> scanTaskIds, @Param("uuid")String uuid);
	int saveOldScanTaskId(String scanTaskId);
	
	/**
	 * 得到具体列名扫描结果
	 * @param scanTaskId
	 * @param tableOwner
	 * @param tableName
	 * @param columnName
	 * @return
	 */
	List<ScanResults> getScanResultsByOwnerTableColumnName(@Param("scanTaskId")String scanTaskId,@Param("tableOwner")String tableOwner,@Param("tableName")String tableName,@Param("columnName")String columnName);
	
	/**
	 * 根据扫描任务id查询所有的扫描结果
	 * @return
	 */
	List<ScanResults> getScanResultsByScanTaskIds(@Param("ids")String[] ids);

	/**
	 * 插入所有扫描结果
	 * @param results
	 */
	void insertAllDatas(@Param("results")Set<ScanResults> results);
	
	int updateStatus(@Param("scanResultId")String scanResultId, @Param("status")String status);
	
	
	//表级样本获取列名只取敏感字段
	List<String> tableSampleSensitiveView(@Param("scanTaskId")String scanTaskId,@Param("owner")String owner,
			@Param("tableName")String tableName);
	
	
	int updateByScanResults(ScanResults record);
	
	 List<ScanResultCountVo> getScanResultCountVoDetail(@Param("SQL")String SQL);
	 
	 
	 /**
		 * 得到具体表名扫描结果(不区分大小写)
		 * @param scanTaskId
		 * @param tableOwner
		 * @param tableName
		 * @return
		 */
	 List<ScanResults> getScanResultsByUpperTableName(@Param("scanTaskId")String scanTaskId,@Param("tableOwner")String tableOwner,@Param("tableName")String tableName);
		/**
		 * 得到具体列名扫描结果(不区分大小写)
		 * @param scanTaskId
		 * @param tableOwner
		 * @param tableName
		 * @param columnName
		 * @return
		 */
		List<ScanResults> getScanResultsByUpperColumnName(@Param("scanTaskId")String scanTaskId,@Param("tableOwner")String tableOwner,@Param("tableName")String tableName,@Param("columnName")String columnName);
		
		/**
		 * 扫描任务id  还有表用户， 查询扫描结果里的所有表名（去重）
		 * @param scanTaskId
		 * @param tableOwner
		 * @return
		 */
		
		List<String> getAllTableNamesByScanTaskIdAndUpperTableOwner(@Param("scanTaskId")String scanTaskId,@Param("tableOwner")String tableOwner);


		/**
		 * 得到具体列名扫描结果(不区分大小写)
		 * @param scanTaskId
		 * @param tableOwner
		 * @param tableName
		 * @return
		 */
		List<ScanResults> getScanResultsByUpperOwnerAndTableName(@Param("scanTaskId")String scanTaskId,@Param("tableOwner")String tableOwner,@Param("tableName")String tableName);

	/**
	 * 获取对比使用的扫描数据
	 * @param scanTaskId
	 * @return
	 */
		List<ScanResults> getCompareScanResultsByScanTaskId(@Param("scanTaskId")String scanTaskId,@Param("tableOwner")String tableOwner);



}