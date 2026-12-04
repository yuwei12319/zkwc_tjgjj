package com.zhhr.dao;

import java.util.List;
import java.util.Map;

import org.apache.ibatis.annotations.Param;

import com.zhhr.entity.ZxBaseInfo;

public interface ZxBaseInfoMapper {
    int insert(ZxBaseInfo record);

    int insertSelective(ZxBaseInfo record);
    
    List<Map<String,String>> selectBySql(@Param("sqlQuery")String sqlQuery);
    int deleteBySql(@Param("sqlQuery")String deleteSql);
    int updateBySql(@Param("sqlQuery")String updateSql);
    
    int deleteByTaskId(@Param("taskId")String taskId);

	/**
	 * @author lgw
	 * @date 2017-4-10 下午05:25:50
	 * @param taskId
	 * @return
	 * @ZxBaseInfo
	 */
	ZxBaseInfo selectByPrimaryKey(String taskId);
}