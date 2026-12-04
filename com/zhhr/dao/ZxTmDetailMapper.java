package com.zhhr.dao;

import java.util.List;
import java.util.Map;

import org.apache.ibatis.annotations.Param;

import com.zhhr.entity.ZxTmDetail;
import com.zhhr.entity.ZxTmDetailKey;

public interface ZxTmDetailMapper {
    int deleteByPrimaryKey(ZxTmDetailKey key);

    int insert(ZxTmDetail record);

    int insertSelective(ZxTmDetail record);

    ZxTmDetail selectByPrimaryKey(ZxTmDetailKey key);

    int updateByPrimaryKeySelective(ZxTmDetail record);

    int updateByPrimaryKey(ZxTmDetail record);
    //测试整批换数脱敏
    List<ZxTmDetail> selectDbG();
    //ODS季度脱敏
    List<ZxTmDetail> selectFileG(); 
    //日常申请
    List<ZxTmDetail> selectD();  
    //汇总报表展现
    List<ZxTmDetail> dgCollectDetail(@Param("SQL")String SQL);
}