package com.zhhr.dao;

import com.zhhr.entity.ExternalUsersRelation;

public interface ExternalUsersRelationMapper {
    int deleteByPrimaryKey(String userRelationId);

    int insert(ExternalUsersRelation record);

    int insertSelective(ExternalUsersRelation record);

    ExternalUsersRelation selectByPrimaryKey(String userRelationId);

    int updateByPrimaryKeySelective(ExternalUsersRelation record);

    int updateByPrimaryKey(ExternalUsersRelation record);
}