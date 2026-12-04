package com.zhhr.dao;

import java.util.List;
import java.util.Set;

import org.apache.ibatis.annotations.Param;

import com.zhhr.entity.HdFstableInfo;

public interface HdFstableInfoMapper {
    int insert(HdFstableInfo record);

    int insertSelective(HdFstableInfo record);
    /**
     * 通过主表获取子表
     * @param taskId
     * @param stable
     * @param tableowner
     * @return
     */
    HdFstableInfo selectInfoByStableName(@Param("taskId")String taskId,@Param("ftable")String ftable,@Param("tableowner")String tableowner);
    
    
    int deleteHdFstableInfo(@Param("taskId")String taskId,@Param("tableowner")String tableowner);
    
    int deleteHdFstableByTaskId(@Param("taskId")String taskId);
    /**
	 * 根据任务id查询所有的父子表关系
	 * @param scanids
	 * @return
	 */
	List<HdFstableInfo> getFstableInfoByTaskIds(@Param("scanids")String[] scanids);

	/**
	 * 批量插入
	 * @param hdFstables
	 * @return
	 */
	int insertHdFstables(@Param("hdFstables")Set<HdFstableInfo> hdFstables);
}