package com.zhhr.dao;

import java.util.List;

import org.apache.ibatis.annotations.Param;

import com.zhhr.entity.ScanTaskErrorInf;
import com.zhhr.vo.ScanResultConfErrorInfBean;

public interface ScanTaskErrorInfMapper {
    int deleteByPrimaryKey(String id);

    int insert(ScanTaskErrorInf record);

    int insertSelective(ScanTaskErrorInf record);

    ScanTaskErrorInf selectByPrimaryKey(String id);

    int updateByPrimaryKeySelective(ScanTaskErrorInf record);

    int updateByPrimaryKey(ScanTaskErrorInf record);
    
    List<ScanTaskErrorInf> getScanErrorInfByScanTaskId(String scanTaskId);
    
    //170602 回显扫描任务错误信息结果
    List<ScanResultConfErrorInfBean>  getScanConfErrorInfResultSort(@Param("scanTaskId")String scanTaskId, @Param("scanResultConfErrorInfBean")ScanResultConfErrorInfBean scanResultConfErrorInfBean,
    		@Param("onSortColumn")String onSortColumn,@Param("onOrderColumn")String onOrderColumn);

    
    int deleteByScanTaskId(@Param("scanTaskId")String scanTaskId);


}