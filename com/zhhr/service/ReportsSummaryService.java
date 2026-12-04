package com.zhhr.service;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;

import com.github.pagehelper.PageInfo;

/**
 *  综合报告-报表汇总
 *  2024/04/15
 */
public interface ReportsSummaryService {


    /** 应用系统 */
    String QUERY_APP_SYSTEM = "appSystem";

    /** 项目数量 */
    String QUERY_PROJECT = "project";

    /** 数据源 */
    String QUERY_DATA_SOURCE = "dataSource";

    /** 导数单申请数 */
    String QUERY_DATA_EXPORT = "dataExport";

    /** 脱敏任务 */
    String QUERY_MASKING_TASK = "maskingTask";

    /** 导出文件总数 */
    String QUERY_FILES_EXPORT = "filesExport";

    /** 导出数据文件大小总和 */
    String QUERY_DATA_FILES_EXPORT = "dataFilesExport";

    /** Oracle数据库脱敏效率 */
    String QUERY_DB_ORACLE = "ORACLE";

    /** TiDB数据库脱敏效率 */
    String QUERY_DB_TIDB = "TiDB";

    /** 行云数据库脱敏效率 */
    String QUERY_DB_CIRRODATA = "CIRRODATA";

    /**
     * 汇总统计
     * @param startDate
     * @param endDate
     * @return
     */
    PageInfo<HashMap<String, String>> query(String uri, String startDate, String endDate);

    /**
     * 导出汇总统计
     * @param ids
     * @return
     */
    byte[] exportExcel(String[] headers, String[] fields);


    /**
     * 项目数量
     */
    HashMap<String, String> project(String uri, String startDate, String endDate);

    /**
     * 项目数量，从组织机构服务查
     * @param orgCode 分组织机构代码或分行代码
     */
    HashMap<String, String> project(String uri, String startDate, String endDate, String orgCode);

    /**
     * 导数单申请数
     */
    HashMap<String, String> dataExport(String uri, String startDate, String endDate);

    /**
     * 导数单申请数，从组织机构服务查
     * @param orgCode 分组织机构代码或分行代码
     */
    HashMap<String, String> dataExport(String uri, String startDate, String endDate, String orgCode);

    /**
     * 通过传入code查询sql，执行sql，返回执行结果
     * @param code
     * @return
     */
    List<HashMap<String, BigDecimal>> execSqlMapByCode(String code);

}
