package com.zhhr.dao;
import com.zhhr.entity.StatisticsData;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

/**
 * 首页统计图
 * 2024/05/30
 */
public interface IndexPageMapper {

    @Select("${sql}")
    List<Map<String, Object>> execSql(@Param(value="sql") String sql, @Param("startDate")String startDate, @Param("endDate")String endDate);

    void insertDataList(@Param(value="dataList") List<StatisticsData> dataList);

    void deleteData(@Param("type") String type);

    List<StatisticsData> selectDataByType(@Param("type") String type);

    String getTableAlias(@Param("code") String code, @Param("table") String table);

    String getSystemAlias(@Param("name") String name);
}
