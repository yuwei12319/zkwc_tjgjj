package com.zhhr.dao;

import org.apache.ibatis.annotations.Param;

import java.util.List;

import com.zhhr.entity.ZxDbSrc;

public interface ZxDbSrcMapper {
    int insert(ZxDbSrc record);

    int insertSelective(ZxDbSrc record);
    
    int deleteByTaskId(@Param("taskId")String taskId);

	/**
	 * 根据taskId查询数据库源信息
	 * @author lgw
	 * @date 2017-4-11 上午09:32:57
	 * @param taskId
	 * @return
	 * @List<ZxDbSrc>
	 */
	List<ZxDbSrc> selectByTaskId(String taskId);
}