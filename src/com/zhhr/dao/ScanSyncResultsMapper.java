package com.zhhr.dao;
import com.zhhr.entity.ScanSyncResults;
import com.zhhr.vo.ScanResultsBean;
import com.zhhr.vo.SyncScanResultsBean;
import org.apache.ibatis.annotations.Param;
import org.springframework.dao.DataAccessException;

import java.util.List;

public interface ScanSyncResultsMapper {
    int deleteByPrimaryKey(String scanResultsId);

    int insert(ScanSyncResults record);

    int insertSelective(ScanSyncResults record);

    ScanSyncResults selectByPrimaryKey(String scanResultsId);

    int updateByPrimaryKeySelective(ScanSyncResults record);

    int updateByPrimaryKey(ScanSyncResults record);

    int deleteByTaskId(String taskId) throws DataAccessException;

    List<ScanSyncResults> queryTaskDetails(String scanTaskId);

    //获取扫描结果(不分页)查询去重的表名,表拥有者
    List<ScanSyncResults> getScanResults(String scanTaskId);

    //删除扫描结果及批量删除
    int delScanResults(String[] scanResultsIds);

    int batchDeleteByScanTaskIds(String[] ids);

    List<ScanSyncResults> queryScanResultsInfo(@Param("scanTaskId")String scanTaskId);


    //后台排序
    List<SyncScanResultsBean> getScanConfResultSort(@Param("scanTaskId")String scanTaskId, @Param("scanResultsBean")ScanResultsBean scanResultsBean
            , @Param("onSortColumn")String onSortColumn, @Param("onOrderColumn")String onOrderColumn);

}