package com.zhhr.dao;

import java.util.List;

import org.apache.ibatis.annotations.Param;

import com.zhhr.entity.ImpTaskTables;

public interface ImpTaskTablesMapper {
    int deleteByPrimaryKey(String id);

    int insert(ImpTaskTables record);

    int insertSelective(ImpTaskTables record);

    ImpTaskTables selectByPrimaryKey(String id);

    int updateByPrimaryKeySelective(ImpTaskTables record);

    int updateByPrimaryKey(ImpTaskTables record);

	/**
	 * 批量插入
	 * @param impTaskTables
	 */
	void insertImpTaskTables(List<ImpTaskTables> impTaskTables);

	/**
	 * 根据任务id删除
	 * @param id
	 */
	void deleteByTaskId(String taskId);
	
	/**
	 * 根据任务id和用户名查询表名
	 * @param taskId
	 * @return
	 */
	List<String> selectByTaskIdAndOwner(@Param("taskId")String taskId,@Param("tabowner")String tabowner);
	
	/**
	 * 根据任务id 查询表名
	 * @param taskId
	 * @return
	 */
	List<String> selectByTaskId(@Param("taskId")String taskId);
	
	/**
	 * 根据任务id 查询用户
	 * @return
	 */
	List<String> selectOwnerByTaskId(@Param("taskId")String taskId);
	
	/**
	 * 根据任务id和用户名查询表名
	 * @param taskId
	 * @return
	 */
	List<String> selectByTaskIdAndUpperOwner(@Param("taskId")String taskId,@Param("tabowner")String tabowner);
}