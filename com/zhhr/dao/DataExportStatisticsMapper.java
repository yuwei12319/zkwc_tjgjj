package com.zhhr.dao;

import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;


/**
 * 综合报告-结项未删除导数单统计
 * com/zhhr/mapping/DataExportStatisticsMapper.xml
 */
public interface DataExportStatisticsMapper {


    List<Map<String, Object>> dataExportStatistics(@Param("startDate") String startDate, @Param("endDate") String endDate,
                                                   @Param("dsdCode") String dsdCode, @Param("deptTeam") String deptTeam,
                                                   @Param("statusName") String statusName, @Param("orgTag") String orgTag);

}


