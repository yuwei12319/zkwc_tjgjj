package com.zhhr.service;

import java.util.List;

import com.zhhr.entity.ScanSuccessRateSummary;
import com.zhhr.entity.ScanTaskItemTotalSummary;
import com.zhhr.entity.ScanTaskRuntimeSummary;
import com.zhhr.entity.SensitiveColRateSummary;
import com.zhhr.entity.SensitiveItemRateSummary;
import com.zhhr.entity.SensitiveItemTotalRateSummary;
import com.zhhr.entity.SensitiveTypeRateSummary;
import com.zhhr.entity.SensitiveTypeTotalRateSummary;
/**
 * @author yuwei
 *
 *2016-12-15 上午10:19:37
 */
public interface ScanSummaryService {
	
	/**1.1       敏感字段占比统计
	 * @param scanTaskBean 
	 * @param user 
	 * @return
	 */
	public List<SensitiveColRateSummary> getSensitiveColRateSummaryList(String userId);
	
	/**
	 * 1.2       敏感类型占比统计
	 * @param userId
	 * @return
	 */
	public List<SensitiveTypeRateSummary> getSensitiveTypeRateSummary(String userId);
	
	/**
	 * 1.3      敏感类型总体占比统计
	 * @param userId
	 * @return
	 */
	public List<SensitiveTypeTotalRateSummary> getSensitiveTypeTotalRateSummary(String userId);
	/**
	 * 1.4敏感项比配率统计表
	 * @param userId
	 * @return
	 */
	public List<SensitiveItemRateSummary> getSensitiveItemRateSummary(String userId);
	/**
	 * 1.5敏感项总体匹配率统计表
	 * @param userId
	 * @return
	 */
	public List<SensitiveItemTotalRateSummary> getSensitiveItemTotalRateSummary(
			String userId);
	/**
	 * 1.6扫描成功率统计表 
	 * @param userId
	 * @return
	 */
	public List<ScanSuccessRateSummary> getScanSuccessRateSummary(String userId);
	/**
	 * 1.7扫描任务执行时间统计
	 * @param userId
	 * @return
	 */
	public List<ScanTaskRuntimeSummary> getScanTaskRuntimeSummary(String userId);
	/**
	 * 1.8扫描任务分类型总体统计表
	 * @param userId
	 * @return
	 */
	public List<ScanTaskItemTotalSummary> getScanTaskItemTotalSummary(String userId);

}
