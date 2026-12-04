package com.zhhr.dao;

import com.zhhr.entity.OuRole;

public interface OuRoleMapper {
    int deleteByPrimaryKey(Integer id);

    int insert(OuRole record);

    int insertSelective(OuRole record);

    OuRole selectByPrimaryKey(Integer id);
    
    OuRole selectByRole(OuRole record);

    OuRole selectUserByRole(OuRole record);

    int updateByPrimaryKeySelective(OuRole record);

    int updateByPrimaryKey(OuRole record);
}