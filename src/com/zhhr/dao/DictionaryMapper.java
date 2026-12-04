package com.zhhr.dao;

import java.util.List;

import org.apache.ibatis.annotations.Param;

import com.zhhr.entity.Dictionary;

public interface DictionaryMapper {
	
    int deleteByPrimaryKey(String id);

    int insert(Dictionary record);

    int insertSelective(Dictionary record);

    Dictionary selectByPrimaryKey(String id);

    int updateByPrimaryKeySelective(Dictionary record);

    int updateByPrimaryKey(Dictionary record);
    //分页查询主节点数据
    List<Dictionary> getParentPage(@Param("search")String search);
    //父节点code的数目，判断是否唯一
    int getParentCodeNum(String code);
    //父节点type的数量,判断是否唯一
    int getParentValueNum(String name);
    //int deleteByIds(String[] ids);
    //查询子节点字典参数
	List<Dictionary> getPageByParentId(String parentId);

	//根据parentId和关键字查询
	List<Dictionary> getByParentIdSearch(@Param("parentId")String parentId, @Param("search")String search);
	
	//查询子节点有该代码的数目
	int getCodeNum(@Param("parentId")String parentId, @Param("code")String code);
	//查询子节点有该含义的数目
	int getValueNum(@Param("parentId")String parentId,@Param("value")String value);
	//删除子节点字典参数(删除及批量删除)
	int deleteDictByPrimaryKey(String[] id);
	//根据父id删除子节点数据
	int deleteByParentId(String parentId);
	//根据父节点code查询子节点数据
	List<Dictionary> getdictByParentValue(String code);
	//获取父节点所有code
	List<String> getParentCodes();
	//查询子节点有该名称的数目
	int getNameNum(@Param("parentId")String parentId, @Param("name")String name);

	Dictionary getDictByCode(String code);
	
	Dictionary getDictByCodeAndParentID(@Param("parentId")String parentId,@Param("code")String code);
//查询序列号
	int getSeqNum();
	
	List<Dictionary> getEnabledPageByParentId(String parentId);

	Dictionary getDictByName(String name);

	Dictionary getDictByNameAndParentID(@Param("parentId")String parentId,@Param("name")String name);
}