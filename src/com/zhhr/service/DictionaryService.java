package com.zhhr.service;

import java.util.List;

import com.zhhr.entity.Dictionary;

public interface DictionaryService {
	
	//分页查询
	public List<Dictionary> getParentPage(String search);
	//保存对象
	public int saveDictionary(Dictionary dict);
	//获取父节点type的数目
	public int getParentValueNum(String type);
	//获取父节点code的数目
	public int getParentCodeNum(String code);
	//通过id查询
	public Dictionary selectByPrimaryKey(String id);
	
	public int updateByPrimaryKey(Dictionary record);
	
	public int updateByPrimaryKeySelective(Dictionary record);
	
	public int deleteByPrimaryKey(String id);
	//查询子节点字典参数
	public List<Dictionary> getPageByParentId(String parentId);
	//获取子节点存在该代码的数目
	public int getCodeNum(String parentId, String code);
	//获取子节点存在含义的数目
	public int getValueNum(String parentId, String value);
	//删除子节点字典参数
	public int deleteDictByPrimaryKey(String ids);
	//根据父id删除子节点数据
	public int deleteByParentId(String parentId);
	//根据父id和子节点的字典值类型查询
	public int getNameNum(String parentId, String name);

	/** 根据CODE查询 */
	Dictionary getDictByCode(String code);

	//根据parentId和关键字查询
	List<Dictionary> getByParentIdSearch(String parentId, String search);
	
}
