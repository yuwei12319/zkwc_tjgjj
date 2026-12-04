package com.zhhr.service;

import java.util.List;
import java.util.Map;


/**
 * 首页统计图
 * 2024/05/30
 */
public interface IndexPageService {


    String SYSTEM_EXPORT_TOP = "INDEX_PAGE_SYSTEM_EXPORT_TOP";

    String TABLE_EXPORT_TOP = "INDEX_PAGE_TABLE_EXPORT_TOP";

    String DESENS_TYPE_TOP = "INDEX_PAGE_DESENS_TYPE_TOP";


    List<Map<String,Object>> systemExport(String startDate, String endDate);

    List<Map<String,Object>> tableExport(String startDate, String endDate);

    List<Map<String,Object>> desensType(String startDate, String endDate);

    void dataSchedule(String startDate, String endDate);

    List<Map<String, Object>> selectDataByType(String type);
}
