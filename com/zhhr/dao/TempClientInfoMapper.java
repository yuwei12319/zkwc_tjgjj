package com.zhhr.dao;

import java.util.List;

import org.apache.ibatis.annotations.Param;

import com.zhhr.entity.TempClientInfo;

public interface TempClientInfoMapper {
    int insert(TempClientInfo record);

    int insertSelective(TempClientInfo record);
    
    //黑白名单
    List<TempClientInfo> queryTempClientInfoList(@Param("SQL")String SQL);
    
    List<String> queryStringListBySQL(@Param("SQL")String SQL);
}