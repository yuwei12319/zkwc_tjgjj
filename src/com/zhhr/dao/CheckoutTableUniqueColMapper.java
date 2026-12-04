package com.zhhr.dao;

import java.util.List;
import java.util.Set;

import org.apache.ibatis.annotations.Param;

import com.zhhr.entity.CheckoutTableUniqueCol;

public interface CheckoutTableUniqueColMapper {
    int deleteByPrimaryKey(String uniqueColId);
    int deleteByTaskId(String deleteByTaskId);

    int insert(CheckoutTableUniqueCol record);

    int insertSelective(CheckoutTableUniqueCol record);

    CheckoutTableUniqueCol selectByPrimaryKey(String uniqueColId);

    int updateByPrimaryKeySelective(CheckoutTableUniqueCol record);

    int updateByPrimaryKey(CheckoutTableUniqueCol record);
    List<String> selectByCheckoutTableId(String checkoutTableId);

	/**
	 * 插入唯一约束字段
	 * @param uniqueCols
	 */
	int insertUniqueCols(@Param("uniqueCols")Set<CheckoutTableUniqueCol> uniqueCols);

	/**
	 * 根据校验表Id查询索引列的信息
	 * @param checkoutTableId
	 * @return
	 */
	List<CheckoutTableUniqueCol> getUniqueColsByTableId(String checkoutTableId);
}