package com.zhhr.dao;

import java.util.List;

import org.apache.ibatis.annotations.Param;

import com.zhhr.entity.ScanResults;
import com.zhhr.entity.WhiteList;
import com.zhhr.vo.ScanResultsBean;

public interface WhiteListMapper {
//    long countByExample(WhiteListExample example);
//
//    int deleteByExample(WhiteListExample example);

    int deleteByPrimaryKey(String scanResultsId);

    int insert(WhiteList record);

    int insertSelective(WhiteList record);

//    List<WhiteList> selectByExample(WhiteListExample example);

    WhiteList selectByPrimaryKey(String scanResultsId);

//    int updateByExampleSelective(@Param("record") WhiteList record, @Param("example") WhiteListExample example);
//
//    int updateByExample(@Param("record") WhiteList record, @Param("example") WhiteListExample example);

    int updateByPrimaryKeySelective(WhiteList record);

    int updateByPrimaryKey(WhiteList record);
    
  //扫描结果回显
	List<ScanResultsBean> getScanConfResult(@Param("scanResultsBean")ScanResultsBean scanResultsBean);
	
	//删除扫描结果及批量删除
	int delScanResults(String[] scanResultsIds);
	
	List<ScanResultsBean>  queryScanConfResult(@Param("database")String database,@Param("schemas")String[] schemas);
	
	int batchAddWhiteList(List<ScanResults> scanResultsList);
	
	//从扫描结果同步数据到白名单
	int batchInsert(@Param("database")String database,@Param("scanTaskId")String scanTaskId);
	
	void insertAllData(List<ScanResults> list);
	
	//删除 attribute6=‘是’ 的记录
	int delWLByFlag();
	
	
    
	
}