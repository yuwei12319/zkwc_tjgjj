package com.zhhr.dao;

import java.util.List;

import com.zhhr.entity.TemplateElementGroupRelation;

public interface TemplateElementGroupRelationMapper {
    int deleteByPrimaryKey(String id);

    int insert(TemplateElementGroupRelation record);

    int insertSelective(TemplateElementGroupRelation record);

    TemplateElementGroupRelation selectByPrimaryKey(String id);

    int updateByPrimaryKeySelective(TemplateElementGroupRelation record);

    int updateByPrimaryKey(TemplateElementGroupRelation record);
    
    int deleteBytemplateId(String templateId);
    
    List<TemplateElementGroupRelation> selectByelementGroupId(String elementGroupId);
    
    int deleteBytemplateIds(String[] templateId);
}