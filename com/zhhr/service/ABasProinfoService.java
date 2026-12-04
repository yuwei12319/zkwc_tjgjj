package com.zhhr.service;


import com.zhhr.entity.ABasProinfo;
import com.zhhr.entity.ApplySourceUser;
import com.zhhr.vo.VProjectInfo;

import java.util.List;

public interface ABasProinfoService {

	/**
	 * 批量操作vr项目接口
	 */
	void batchUpdateABasProinfo();

	/**
	 * 批量添加
	 */
	public int batchInsertSelective(List<VProjectInfo> list);

	/**
	 * 批量添加
	 */
	public int batchUpdateSelective(List<VProjectInfo> list);

	/**
	 * 查询
	 * @return
	 */
	public List<ABasProinfo> findABasProinfoAll();



}
