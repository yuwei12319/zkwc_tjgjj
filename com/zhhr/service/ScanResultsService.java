/**
 * 
 */
package com.zhhr.service;

import java.util.List;

import com.zhhr.entity.ScanResults;
import com.zhhr.vo.ScanResultCountVo;

/**
 * @author ibelieve
 * @date 2017-1-3 下午08:32:37
 */
public interface ScanResultsService {

	/**
	 * @param string
	 * @return
	 * @ScanResults
	 */
	ScanResults selectByPramary(String string);

	/**
	 * @param list
	 * @param string
	 * @void
	 */
	void insertAllData(List<ScanResults> list)throws Exception;

	/**
	 * @param scanTaskId
	 * @return
	 * @List<ScanResults>
	 */
	List<ScanResults> queryScanResult(String scanTaskId);

	/**
	 * 清除扫描结果
	 * @param scanTaskId
	 */
	void clearScanResults(String scanTaskId);

	int updateStatus(String string,int status);
	
	 ScanResultCountVo getScanResultCountVoDetail(String SQL);
	 
	 List<ScanResultCountVo> getScanResultCountVoDetails(String SQL);

}
