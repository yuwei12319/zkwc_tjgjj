package com.zhhr.dao;

import java.util.List;

import com.zhhr.entity.SecretHis;

public interface SecretHisMapper {
    int insert(SecretHis record);

    int insertSelective(SecretHis record);
    
    List<SecretHis> selectSecretHis();
}