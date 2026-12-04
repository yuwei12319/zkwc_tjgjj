package com.zhhr.dao;

import java.util.List;
import java.util.Map;

import org.apache.ibatis.annotations.Param;


public interface TaskDetailReportsMapper {

	/**
	 * 获取所有任务
	 * @param enforceStartDate
	 * @param enforceEndDate
	 * @return
	 */
	List<Map<String,Object>> getTaskDetailPage(@Param("startDate")String startDate, @Param("endDate")String endDate);

	/**
	 * 根据任务id获取所有任务
	 * @param ids
	 * @return
	 */
	List<Map<String, String>> getTaskDetailByIds(String[] ids);

	/**
	 * 根据任务id查询所有的表
	 * @param string
	 * @return
	 */
	List<Map<String, String>> getTablesBytaskId(@Param("id")String id);

	/**
	 * 根据表任务id查询所有列
	 * @param string
	 * @return
	 */
	List<Map<String, String>> getColumnsByTableId(@Param("tableid")String tableid);
	
}
