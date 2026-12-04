package com.zhhr.service;

import com.github.pagehelper.PageInfo;

import java.util.List;
import java.util.Map;

/**
 * 综合报告-结项未删除导数单统计
 */
public interface DataExportStatisticsService {

    /**
     /**
     * 统计
     * @param startDate
     * @param endDate
     * @return
     */
    PageInfo<Map<String, Object>> query(String uri, Integer page, Integer rows, String startDate, String endDate,
                                        String dsdCode, String deptTeam, String statusName, String orgCode);

    List<Map<String, Object>> query(String uri, String startDate, String endDate,
                                    String dsdCode, String deptTeam, String statusName, String orgCode);
    /**
     * 是在分组织机构/分行
     */
    boolean isInBranchOrg();
}
