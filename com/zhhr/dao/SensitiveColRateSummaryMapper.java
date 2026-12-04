package com.zhhr.dao;

import java.util.List;

import org.apache.ibatis.annotations.Param;

import com.zhhr.entity.ScanSuccessRateSummary;
import com.zhhr.entity.ScanTaskItemTotalSummary;
import com.zhhr.entity.ScanTaskRuntimeSummary;
import com.zhhr.entity.SensitiveColRateSummary;
import com.zhhr.entity.SensitiveItemRateSummary;
import com.zhhr.entity.SensitiveItemTotalRateSummary;
import com.zhhr.entity.SensitiveTypeRateSummary;
import com.zhhr.entity.SensitiveTypeTotalRateSummary;

public interface SensitiveColRateSummaryMapper {
	/**
	 * 1.1 敏感字段占比统计
	 * @param SQL
	 * @return
	 */
	List<SensitiveColRateSummary> getSensitiveColRateSummaryDetail(
			@Param("SQL") String SQL);

	int excuteQueryViewInsert(@Param("SQL") String SQL);

	int excuteSQL(@Param("excuteSQL") String excuteSQL);

	/**
	 * 1.2敏感类型占比统计表
	 * @param SQL
	 * @return
	 */
	List<SensitiveTypeRateSummary> getSensitiveTypeRateSummary(
			@Param("SQL") String SQL);

	/**
	 * 1.3敏感类型总体占比统计表
	 * @param SQL
	 * @return
	 */
	List<SensitiveTypeTotalRateSummary> getSensitiveTypeTotalRateSummary(
			@Param("SQL") String SQL);

	/**
	 * 1.4敏感项比配率统计表
	 * @param SQL
	 * @return
	 */
	List<SensitiveItemRateSummary> getSensitiveItemRateSummary(
			@Param("SQL") String SQL);

	/**
	 * 1.5敏感项总体匹配率统计表
	 * @param SQL
	 * @return
	 */
	List<SensitiveItemTotalRateSummary> getSensitiveItemTotalRateSummary(
			@Param("SQL") String SQL);

	/**
	 * 1.6扫描成功率统计表
	 * @param SQL
	 * @return
	 */
	List<ScanSuccessRateSummary> getScanSuccessRateSummary(
			@Param("SQL") String SQL);

	/**
	 *1.7扫描任务执行时间统计
	 * @param SQL
	 * @return
	 */
	List<ScanTaskRuntimeSummary> getScanTaskRuntimeSummary(
			@Param("SQL") String SQL);

	/**
	 * 1.8扫描任务分类型总体统计表
	 * @param SQL
	 * @return
	 */
	List<ScanTaskItemTotalSummary> getScanTaskItemTotalSummary(
			@Param("SQL") String SQL);

}