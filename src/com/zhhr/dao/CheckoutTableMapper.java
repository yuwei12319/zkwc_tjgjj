package com.zhhr.dao;

import java.util.List;
import java.util.Set;

import org.apache.ibatis.annotations.Param;

import com.zhhr.entity.CheckoutTable;

public interface CheckoutTableMapper {
    int deleteByPrimaryKey(String checkoutTableId);

    int insert(CheckoutTable record);

    int insertSelective(CheckoutTable record);

    CheckoutTable selectByPrimaryKey(String checkoutTableId);

    int updateByPrimaryKeySelective(CheckoutTable record);

    int updateByPrimaryKey(CheckoutTable record);
    
    List<CheckoutTable> selectAllTableTask(String checkoutTaskId);

    List<CheckoutTable> selectCheckoutTableListByTaskId(@Param("taskId")String taskId);

	int insertTables(@Param("tables")Set<CheckoutTable> tables);
	List<Integer> selectTableStatusByTaskId(String checkoutTaskId);
	List<String> selectTableIdByTaskId(String checkoutTaskId);
	int deleteByTaskId(String checkoutTaskId);
	

	/**
	 * 清空开始和结束时间
	 * @param checkoutTaskId
	 */
	int updateTableNullDate(@Param("checkoutTaskId")String checkoutTaskId);
}