package com.zhhr.service;

import com.github.pagehelper.PageInfo;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;

/**
 * 综合报告-导数单与元数据对比结果
 */
public interface DataExportMetaCheckService {

    /**
     * 导数单与元数据对比
     * @param startDate
     * @param endDate
     */
    PageInfo<Map<String, Object>> check(String uri, Integer page, Integer rows, String startDate, String endDate,
                                        String dsdCode, String checkResult, String deptTeam, String dsdType, String metaType,
                                         String orgCode);

    /**
     * 导数单与元数据对比
     * @param startDate
     * @param endDate
     */
    List<Map<String, Object>> check(String uri, String startDate, String endDate, String dsdCode, String checkResult, String deptTeam,
                                    String dsdType, String metaType, String orgCode);


    List<Map<String, String>> desensType();

    void initDesensType();
    /**
     * 是在分组织机构/分行
     */
    boolean isInBranchOrg();
}
