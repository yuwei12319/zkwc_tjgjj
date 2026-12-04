package com.zhhr.dao;

import org.apache.ibatis.annotations.Param;

import java.util.Map;
import java.util.List;

/**
 * 综合报告-脱敏流程记录
 * com/zhhr/mapping/DesensFlowMapper.xml
 */
public interface DesensFlowMapper {

    /**
     * 查询统计
     * @param startDate
     * @param endDate
     */
    List<Map<String, Object>> desensFlowQuery(@Param("startDate") String startDate, @Param("endDate") String endDate,
                                              @Param("dsdCode") String dsdCode, @Param("deptTeam") String deptTeam,
                                              @Param("statusName") String statusName, @Param("orgTag") String orgTag);



}
