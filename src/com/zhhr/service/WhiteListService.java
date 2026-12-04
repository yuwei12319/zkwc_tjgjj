package com.zhhr.service;

import java.util.List;

import com.zhhr.entity.ScanResults;
import com.zhhr.entity.WhiteList;
import com.zhhr.vo.ScanResultsBean;

/**
 * 
 */
public interface WhiteListService {
	

	//扫描结果回显
	public List<ScanResultsBean> getScanConfResult(ScanResultsBean scanResultsBean);
	
	//删除及批量删除扫描结果
	public int delScanResults(String ids);
	
	//更新扫描结果
	public int updateScanResult(WhiteList whiteList);
	
	//同步到白名单
	public int synchronization(String scanTaskId);
	
	//从白名单取数
	public int getDataFromWhiteList(String scanTaskId);
	
	StringBuffer insertAllData(List<ScanResults> list);

}
