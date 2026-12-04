package com.zhhr.dao;

import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * 综合报告-导数单与元数据对比结果
 * com/zhhr/mapping/DataExportMetaCheckMapper.xml
 */
public interface DataExportMetaCheckMapper {

    /**
     * 导数单与元数据对比结果
     */
    List<Map<String, Object>> dsdAndMetaCheck(@Param("startDate") String startDate, @Param("endDate") String endDate,
                                              @Param("dsdCode") String dsdCode, @Param("checkResult") String checkResult,
                                              @Param("deptTeam") String deptTeam, @Param("dsdType") String dsdType,
                                              @Param("metaType") String metaType, @Param("orgTag") String orgTag);


}
