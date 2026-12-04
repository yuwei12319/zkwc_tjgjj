package com.zhhr.dao;

import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;

/**
 *  综合报告-报表汇总
 *  2024/04/15
 */
public interface ReportsSummaryMapper {

    @Select("${sql}")
    List<HashMap<String, BigDecimal>> execSqlList(@Param(value="sql") String sql, @Param("startDate")String startDate, @Param("endDate")String endDate);

    @Select("${sql}")
    HashMap<String, BigDecimal> execSqlMap(@Param(value="sql") String sql, @Param("startDate")String startDate, @Param("endDate")String endDate);

    @Select("${sql}")
    HashMap<String, BigDecimal> execSqlMapOrgTag(@Param(value="sql") String sql, @Param("startDate")String startDate, @Param("endDate")String endDate,
                                                 @Param("orgTag")String orgTag);
    @Select("${sql}")
    List<HashMap<String, BigDecimal>> execSqlMapBysql(@Param(value="sql") String sql);
}
