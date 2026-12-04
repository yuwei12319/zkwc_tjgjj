package com.zhhr.service;

import com.github.pagehelper.PageInfo;

import java.util.List;
import java.util.Map;
/**
 * 综合报告-脱敏流程记录
 */
public interface DesensFlowService {

    /**
     * 查询统计
     * @param startDate
     * @param endDate
     */
    PageInfo<Map<String, Object>> query(String uri, Integer page, Integer rows, String startDate, String endDate,
                                        String dsdCode, String deptTeam, String statusName, String orgCode);

    /**
     * 查询统计
     * @param startDate
     * @param endDate
     */
    List<Map<String,Object>> query(String uri, String startDate, String endDate,
                                   String dsdCode, String deptTeam, String statusName, String orgCode);

    /**
     * 是在分组织机构/分行
     */
    boolean isInBranchOrg();

}
