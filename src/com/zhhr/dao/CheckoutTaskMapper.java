package com.zhhr.dao;

import java.util.List;
import java.util.Map;

import org.apache.ibatis.annotations.Param;

import com.zhhr.entity.CheckoutTask;

public interface CheckoutTaskMapper {
    int deleteByPrimaryKey(String checkoutTaskId);

    int insert(CheckoutTask record);

    int insertSelective(CheckoutTask record);

    CheckoutTask selectByPrimaryKey(String checkoutTaskId);

    int updateByPrimaryKeySelective(CheckoutTask record);

    int updateByPrimaryKey(CheckoutTask record);
    List<CheckoutTask> selectAllTask(String userId);

	List<Map<String, Object>> getDownLoadTmp(String taskID);

	/**
	 * 开始时间结束时间置空
	 * @param checkoutTaskId
	 */
	int updateNullEndDate(@Param("checkoutTaskId")String checkoutTaskId);
}