package com.zhhr.dao;

import com.zhhr.entity.FileDiscernEntity;

public interface FileDiscernEntityMapper {
    int deleteByPrimaryKey(String id);

    int insert(FileDiscernEntity record);

    int insertSelective(FileDiscernEntity record);

    FileDiscernEntity selectByPrimaryKey(String id);

    int updateByPrimaryKeySelective(FileDiscernEntity record);

    int updateByPrimaryKey(FileDiscernEntity record);
}