package com.zhhr.dao;

import java.util.List;

import com.zhhr.entity.ABasProinfo;

public interface ABasProinfoMapper {
	int deleteByPrimaryKey(Integer id);

	int insert(ABasProinfo record);

	int insertSelective(ABasProinfo record);

	ABasProinfo selectByPrimaryKey(Integer id);

	int updateByPrimaryKeySelective(ABasProinfo record);

	int updateByPrimaryKey(ABasProinfo record);

	/**
	 * 批量新增项目管理
	 * 
	 * @param aBasProinfos
	 * @return
	 */
	int batchInsertABasProinfo(List<ABasProinfo> aBasProinfos);
	/**
	 * 批量新增项目管理
	 * 
	 * @param aBasProinfos
	 * @return
	 */
	int batchUpdateABasProinfo(List<ABasProinfo> aBasProinfos);
	
	/**
	 * 根据id数组查询对应的项目管理
	 * @param ids
	 * @return
	 */
	List<ABasProinfo> findABasProinfoByIds(Integer [] ids);


	/**
	 * 根据xmcodes项目编号数组查询对应的项目管理
	 * @param xmcodes
	 * @return
	 */
	List<ABasProinfo> findABasProinfoByXmCodes(String [] xmcodes);

	/**
	 * 批量新增项目管理
	 *
	 * @param aBasProinfos
	 * @return
	 */
	int jzcBatchInsertABasProinfo(List<ABasProinfo> aBasProinfos);
	/**
	 * 批量新增项目管理
	 *
	 * @param aBasProinfos
	 * @return
	 */
	int jzcBatchUpdateABasProinfo(List<ABasProinfo> aBasProinfos);

	List<ABasProinfo> findABasProinfoAll();




}