package com.zhhr.dao;

import java.util.List;

import com.zhhr.entity.CheckoutTableMaskingCol;

public interface CheckoutTableMaskingColMapper {
    int deleteByPrimaryKey(String maskingColId);
    int deleteByTaskId(String checkoutTableId);

    int insert(CheckoutTableMaskingCol record);

    int insertSelective(CheckoutTableMaskingCol record);

    CheckoutTableMaskingCol selectByPrimaryKey(String maskingColId);

    int updateByPrimaryKeySelective(CheckoutTableMaskingCol record);

    int updateByPrimaryKey(CheckoutTableMaskingCol record);
    
    List<CheckoutTableMaskingCol> selectTableAllColumnsTask(String  checkoutTableId);

	/**
	 * 插入数据校验脱敏字段
	 * @param maskingCols
	 */
	int insertMaskingCols(List<CheckoutTableMaskingCol> maskingCols);

	/**
	 * 根据校验表任务id查询列
	 * @param checkoutTableId
	 * @return
	 */
	List<CheckoutTableMaskingCol> getMaskingColsByTableId(String checkoutTableId);
	
	/**
	 * 根据tableId清空上次执行的状态等信息
	 * @param checkoutTableId
	 * @return
	 */
	int updateLastRecord(String checkoutTableId);
    
}