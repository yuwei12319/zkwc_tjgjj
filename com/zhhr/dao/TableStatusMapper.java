package com.zhhr.dao;

import java.util.List;

import org.apache.ibatis.annotations.Param;

import com.zhhr.entity.TableStatus;

public interface TableStatusMapper {
    int deleteByPrimaryKey(String id);

    int insert(TableStatus record);

    int insertSelective(TableStatus record);

    TableStatus selectByPrimaryKey(String id);

    int updateByPrimaryKeySelective(TableStatus record);

    int updateByPrimaryKey(TableStatus record);

	/**
	 * 批量插入数据
	 * @author lgw
	 * @date 2017-3-17 上午11:44:41
	 * @param list2
	 * @void
	 */
	void insertAll(List<TableStatus> list2);

	/**
	 * 根据taskId查询表外键信息
	 * @author lgw
	 * @date 2017-3-17 下午01:48:29
	 * @param taskId
	 * @return
	 * @List<TableStatus>
	 */
	List<TableStatus> selectByTaskId(@Param("taskId")String taskId);

	/**
	 * 根据taskId删除表外键信息
	 * @author lgw
	 * @date 2017-3-17 下午01:53:56
	 * @param taskId
	 * @void
	 */
	void deleteByTaskId(String taskId);
}