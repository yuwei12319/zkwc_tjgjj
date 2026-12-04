package com.zhhr.dao;

import java.util.List;

import org.apache.ibatis.annotations.Param;
import com.zhhr.entity.ElementSearchGroup;

public interface ElementSearchGroupMapper {
    int deleteByPrimaryKey(String elementGroupId);

    int insert(ElementSearchGroup record);

    int insertSelective(ElementSearchGroup record);

    ElementSearchGroup selectByPrimaryKey(String elementGroupId);

    int updateByPrimaryKeySelective(ElementSearchGroup record);

    int updateByPrimaryKey(ElementSearchGroup record);
    
    List<ElementSearchGroup> getElementSearchGroupPage(@Param("sort")String sort,@Param("order")String order,@Param("search")String search);
    
    
	/**
	 * 敏感组 -已经配置模板的
	 * @return
	 */
	List<ElementSearchGroup> configTemplateGroupList(@Param("templateId")String templateId);
	
	/**
	 * 敏感组 - -未配置模板的
	 * @return
	 */
	List<ElementSearchGroup> unConfigTemplateGroupList(@Param("templateId")String templateId);
	
	
}