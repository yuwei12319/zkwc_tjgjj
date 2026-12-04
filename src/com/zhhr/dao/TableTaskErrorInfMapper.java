package com.zhhr.dao;

import com.zhhr.entity.TableTaskErrorInf;

public interface TableTaskErrorInfMapper {
    int deleteByPrimaryKey(String id);

    int insert(TableTaskErrorInf record);

    int insertSelective(TableTaskErrorInf record);

    TableTaskErrorInf selectByPrimaryKey(String id);

    int updateByPrimaryKeySelective(TableTaskErrorInf record);

    int updateByPrimaryKey(TableTaskErrorInf record);
}