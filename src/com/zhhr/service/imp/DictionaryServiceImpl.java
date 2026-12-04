package com.zhhr.service.imp;

import java.util.List;

import javax.annotation.Resource;

import org.springframework.stereotype.Service;

import com.zhhr.dao.DictionaryMapper;
import com.zhhr.entity.Dictionary;
import com.zhhr.service.DictionaryService;
@Service("dictionaryService")
public class DictionaryServiceImpl implements DictionaryService {
	@Resource
	private DictionaryMapper dictionaryMapper;
	
	public List<Dictionary> getParentPage(String search) {
		search = search.toUpperCase();
		return dictionaryMapper.getParentPage(search);
	}

	public int saveDictionary(Dictionary dict) {
		int flag=dictionaryMapper.insert(dict);
		return flag;
	}
	//查看父节点name的数量
	public int getParentValueNum(String name) {
		return dictionaryMapper.getParentValueNum(name);
	}
	//查看父节点code的数量
	public int getParentCodeNum(String code) {
		return dictionaryMapper.getParentCodeNum(code);
	}

	public Dictionary selectByPrimaryKey(String id) {
		 return dictionaryMapper.selectByPrimaryKey(id);
	}

	public int updateByPrimaryKey(Dictionary record) {
		return dictionaryMapper.updateByPrimaryKey(record);
	}

	public int updateByPrimaryKeySelective(Dictionary record) {
		return dictionaryMapper.updateByPrimaryKeySelective(record);
	}
	//删除父节点数据(级联删除子节点数据)
	public int deleteByPrimaryKey(String id) {
		return dictionaryMapper.deleteByPrimaryKey(id);
	}
	
	//查询子节点系统参数
	@Override
	public List<Dictionary> getPageByParentId(String parentId) {
		return dictionaryMapper.getPageByParentId(parentId);
	}
	//根据parentId和关键字查询
	@Override
	public List<Dictionary> getByParentIdSearch(String parentId, String search) {
		return dictionaryMapper.getByParentIdSearch(parentId, search);
	}
	//查询子节点有该代码的数目
	@Override
	public int getCodeNum(String parentId, String code) {
		return dictionaryMapper.getCodeNum(parentId,code);
	}
	//查询子节点有该含义的数目
	@Override
	public int getValueNum(String parentId, String value) {
		return dictionaryMapper.getValueNum(parentId,value);
	}
	//删除子节点字典参数
	@Override
	public int deleteDictByPrimaryKey(String ids) {
		String[] id = ids.split(",");
		return dictionaryMapper.deleteDictByPrimaryKey(id);
	}
	
	//根据父id删除子节点数据
	@Override
	public int deleteByParentId(String parentId) {
		return dictionaryMapper.deleteByParentId(parentId);
	}
	
	//查询子节点有该名称的数量
	@Override
	public int getNameNum(String parentId, String name) {
		return dictionaryMapper.getNameNum(parentId,name);
	}

	/**
	 * 根据CODE查询
	 */
	@Override
	public Dictionary getDictByCode(String code) {
		return dictionaryMapper.getDictByCode(code);
	}
}
