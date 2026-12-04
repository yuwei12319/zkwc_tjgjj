package com.zhhr.dao;

import java.util.List;

import org.apache.ibatis.annotations.Param;

import com.zhhr.entity.ElementSearchGroupRelation;

public interface ElementSearchGroupRelationMapper {
    int deleteByPrimaryKey(String id);

    int insert(ElementSearchGroupRelation record);

    int insertSelective(ElementSearchGroupRelation record);

    ElementSearchGroupRelation selectByPrimaryKey(String id);

    int updateByPrimaryKeySelective(ElementSearchGroupRelation record);

    int updateByPrimaryKey(ElementSearchGroupRelation record);
    
    int batchInsertSelective(List<ElementSearchGroupRelation> elementSearchGroupRelationList);
    
    int deleteByGroupId(@Param("elementGroupId")String elementGroupId);
}