package com.zhhr.dao;

import java.util.HashMap;
import java.util.List;

import com.zhhr.entity.CheckoutNotMaskingContent;

public interface CheckoutNotMaskingContentMapper {
    int deleteByPrimaryKey(String maskingColContentId);

    int insert(CheckoutNotMaskingContent record);

    int insertSelective(CheckoutNotMaskingContent record);

    CheckoutNotMaskingContent selectByPrimaryKey(String maskingColContentId);

    int updateByPrimaryKeySelective(CheckoutNotMaskingContent record);

    int updateByPrimaryKeyWithBLOBs(CheckoutNotMaskingContent record);

    int updateByPrimaryKey(CheckoutNotMaskingContent record);
    List<HashMap> selectValueByMaskingColId(String  maskingColId);

	/**
	 * 根据表Id清除上次执行的信息
	 * @param checkoutTableId
	 * @return
	 */
	int deleteByTableId(String checkoutTableId);
}