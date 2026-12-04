package com.zhhr.service.imp;

import com.github.pagehelper.PageInfo;
import com.zhhr.dao.ReportsSummaryMapper;
import com.zhhr.entity.DatabaseActivities;
import com.zhhr.entity.DatabaseActivitiesKey;
import com.zhhr.service.DatabaseConfigService;
import com.zhhr.service.ReportsSummaryService;
import com.zhhr.util.HttpUtils;
import com.zhhr.util.OrgService;
import net.sf.json.JSONArray;
import net.sf.json.JSONObject;
import org.apache.log4j.Logger;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.xssf.usermodel.*;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.io.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;
import java.util.concurrent.CountDownLatch;

/**
 * 综合报告-报表汇总
 * 2024/04/15
 */
@Service("ReportsSummary")
public class ReportsSummaryImpl extends OrgService implements ReportsSummaryService {
    private static final Logger log = Logger.getLogger(ReportsSummaryImpl.class);

    @Resource
    private ReportsSummaryMapper reportsSummaryMapper;

    @Resource
    private DatabaseConfigService databaseConfigService;

    private static final String DB_MYSQL = "MYSQL";

    /**
     * 汇总统计
     * @param startDate
     * @param endDate
     */
    public PageInfo<HashMap<String, String>> query(String uri, String startDate, String endDate) {
        List<HashMap<String, String>> list = new ArrayList<>();
        int count = 8;
        if(!isHeadOrg) {
            count = 6; //分行服务查 2.项目数量、4.导数单申请数 时通过接口到总行的服务查
        }
        CountDownLatch latch = new CountDownLatch(count);

        HashMap<String, String> map = new HashMap<>();

        long t1 = System.currentTimeMillis();
        new Thread(() -> {
            map.putAll(appSystem(startDate, endDate)); //1.应用系统
            latch.countDown();
        }).start();

        long t2 = System.currentTimeMillis();
        if(isHeadOrg) {
            new Thread(() -> {
                map.putAll(project(uri, startDate, endDate)); //2.项目数量
                latch.countDown();
            }).start();
        } else {
            map.putAll(project(uri, startDate, endDate)); //2.项目数量
        }

        long t3 = System.currentTimeMillis();
        new Thread(() -> {
            map.putAll(dataSource(startDate, endDate)); //3.数据源
            latch.countDown();
        }).start();

        long t4 = System.currentTimeMillis();
        if(isHeadOrg) {
            new Thread(() -> {
                map.putAll(dataExport(uri, startDate, endDate)); //4.导数单申请数
                latch.countDown();
            }).start();
        } else {
            map.putAll(dataExport(uri, startDate, endDate)); //4.导数单申请数
        }

        long t5 = System.currentTimeMillis();
        new Thread(() -> {
            map.putAll(task(startDate, endDate)); //5.脱敏任务
            latch.countDown();
        }).start();

        long t6 = System.currentTimeMillis();
        new Thread(() -> {
            map.putAll(fileExport(startDate, endDate)); //6.导出文件总数
            latch.countDown();
        }).start();

        long t7 = System.currentTimeMillis();
        new Thread(() -> {
            map.putAll(dataFileExport(startDate, endDate)); //7.导出数据文件大小总和
            latch.countDown();
        }).start();

        long t8 = System.currentTimeMillis();
        new Thread(() -> {
            map.putAll(dbEfficient(startDate, endDate));  //8.数据库脱敏效率(Oracle,TiDB,行云)
            latch.countDown();
        }).start();
        long t9 = System.currentTimeMillis();

        log.info("Time duration, appSystem: " + (t2 - t1) + "ms, project:" + (t3 - t2) + "ms, dataSource:" + (t4 - t3) +
                "ms, dataExport:" + (t5 - t4) + "ms, task:" + (t6 - t5) + "ms, fileExport:" + (t7 - t6) +
                "ms, dataFileExport:" + (t8 - t7) + "ms, dbEfficient:" + (t9 - t8) + "ms");
        try {
            latch.await();
        } catch (InterruptedException e){
            log.error("Latch down count error", e);
        }

        list.add(map);
        PageInfo<HashMap<String, String>> data = new PageInfo<>(list);
        data.setTotal(count);
        return data;
    }

    /**
     * 导出汇总统计
     */
    @Override
    public byte[] exportExcel(String[] headers, String[] fields) {
        String[] sFields = Arrays.stream(fields).map(x -> x.equals("undefined") ? "0" : x).toArray(String[]::new);
        return exportToExcel(headers, sFields);
    }

    /**
     * 查hd_database_activities的活动名称对应的执行SQL
     * @param activity 活动名称
     * @return
     */
    private String getSql(String activity) {
        DatabaseActivitiesKey dak = new DatabaseActivitiesKey();
        dak.setActivity(activity + "");
        dak.setDataBase(DB_MYSQL);
        DatabaseActivities da = databaseConfigService.selectByPrimaryKey(dak);
        if(da != null) {
            return da.getSqlStatement();
        } else {
            log.warn("Get sql empty by activity " + activity + ", DB: " + DB_MYSQL);
        }
        return "";
    }

    /**
     * 应用系统
     * @param startDate
     * @param endDate
     * @return
     */
    private HashMap<String, String> appSystem( String startDate, String endDate) {
        HashMap<String, String> map = new HashMap<>();
        String sql = getSql("SUMMARY_APP_SYSTEM_COUNT");
        HashMap<String, BigDecimal> total = reportsSummaryMapper.execSqlMap(sql, startDate, endDate);
        if (total != null) {
            log.info("appSystem total " + total);
            map.put(QUERY_APP_SYSTEM, total.getOrDefault("total", new BigDecimal(0)) + "");
        } else {
            map.put(QUERY_APP_SYSTEM, "");
        }
        return map;
    }


    /**
     * 项目数量
     * @param startDate
     * @param endDate
     * @return
     */
    @Override
    public HashMap<String, String> project(String uri, String startDate, String endDate) {
        HashMap<String, String> map = new HashMap<>();
        if(isHeadOrg) {
            String sql = getSql("SUMMARY_PROJECT_COUNT");
            HashMap<String, BigDecimal> total = reportsSummaryMapper.execSqlMapOrgTag(sql, startDate, endDate, headOrgCode);
            if(total != null) {
                log.info("Project total: " + total + ", Org code: " + headOrgCode);
                map.put(QUERY_PROJECT, total.getOrDefault("total", new BigDecimal(0)) + "");
            } else {
                map.put(QUERY_PROJECT, "");
            }
        } else {
            map = queryByHttpPost(uri, startDate, endDate, QUERY_PROJECT, branchOrgCode);
        }
        return map;
    }

    /**
     * 分行查项目数量，通过接口到总行的服务查
     * @param orgCode 分组织机构代码或分行代码
     */
    @Override
    public HashMap<String, String> project(String uri, String startDate, String endDate, String orgCode) {
        HashMap<String, String> map = new HashMap<>();
        String sql = getSql("SUMMARY_PROJECT_COUNT");
        HashMap<String, BigDecimal> total = reportsSummaryMapper.execSqlMapOrgTag(sql, startDate, endDate, orgCode);
        if(total != null) {
            log.info("Project total: " + total + ", Org code: " + orgCode);
            map.put(QUERY_PROJECT, total.getOrDefault("total", new BigDecimal(0)) + "");
        } else {
            map.put(QUERY_PROJECT, "");
        }
        return map;
    }

    /**
     * 数据源
     * @param startDate
     * @param endDate
     * @return
     */
    private HashMap<String, String> dataSource(String startDate, String endDate) {
        String sql = getSql("SUMMARY_DATA_SOURCE_COUNT");
        HashMap<String, String> map = new HashMap<>();
        HashMap<String, BigDecimal> total = reportsSummaryMapper.execSqlMap(sql, startDate, endDate);
        if(total != null) {
            map.put(QUERY_DATA_SOURCE, total.getOrDefault("total", new BigDecimal(0)) + "");
        } else {
            map.put(QUERY_DATA_SOURCE, "");
        }
        return map;
    }

    /**
     * 导数单申请数
     * @param startDate
     * @param endDate
     * @return
     */
    @Override
    public HashMap<String, String> dataExport(String uri, String startDate, String endDate) {
        HashMap<String, String> map = new HashMap<>();
        String sql = getSql("SUMMARY_DATA_EXPORT_COUNT");
        if(isHeadOrg) {
            HashMap<String, BigDecimal> total = reportsSummaryMapper.execSqlMapOrgTag(sql, startDate, endDate, headOrgCode);
            if (total != null) {
                log.info("Data export total: " + total + ", Org code: " + headOrgCode);
                map.put(QUERY_DATA_EXPORT, total.getOrDefault("total", new BigDecimal(0)) + "");
            } else {
                map.put(QUERY_DATA_EXPORT, "");
            }
        } else {
            map = queryByHttpPost(uri, startDate, endDate, QUERY_DATA_EXPORT, branchOrgCode);
        }
        return map;
    }

    /**
     * 分行查导数单申请数，通过接口到总行的服务查
     * @param orgCode 分组织机构代码或分行代码
     */
    @Override
    public HashMap<String, String> dataExport(String uri, String startDate, String endDate, String orgCode) {
        HashMap<String, String> map = new HashMap<>();
        String sql = getSql("SUMMARY_DATA_EXPORT_COUNT");
        HashMap<String, BigDecimal> total = reportsSummaryMapper.execSqlMapOrgTag(sql, startDate, endDate, orgCode);
        if (total != null) {
            log.info("Data export total: " + total + ", Org code: " + orgCode);
            map.put(QUERY_DATA_EXPORT, total.getOrDefault("total", new BigDecimal(0)) + "");
        } else {
            map.put(QUERY_DATA_EXPORT, "");
        }
        return map;
    }
    /**
     * 脱敏任务
     */
    private HashMap<String, String> task(String startDate, String endDate) {
        String sql = getSql("SUMMARY_MASKING_TASK_COUNT");
        HashMap<String, String> map = new HashMap<>();
        HashMap<String, BigDecimal> total = reportsSummaryMapper.execSqlMap(sql, startDate, endDate);
        if(total != null) {
            log.info("Data masking task total " + total);
            map.put(QUERY_MASKING_TASK, total.getOrDefault("total", new BigDecimal(0)) + "");
        } else {
            map.put(QUERY_MASKING_TASK, "");
        }
        return map;
    }

    /**
     * 文件总数
     */
    private HashMap<String, String> fileExport(String startDate, String endDate) {
        String sql = getSql("SUMMARY_FILES_COUNT");
        HashMap<String, String> map = new HashMap<>();
        HashMap<String, BigDecimal> total = reportsSummaryMapper.execSqlMap(sql, startDate, endDate);
        if(total != null) {
            log.info("Files export total " + total);
            map.put(QUERY_FILES_EXPORT, total.getOrDefault("total", new BigDecimal(0)) + "");
        } else {
            map.put(QUERY_FILES_EXPORT, "");
        }
        return map;
    }

    /**
     * 导出数据文件大小总和
     */
    private HashMap<String, String> dataFileExport(String startDate, String endDate) {
        HashMap<String, String> map = new HashMap<>();
        String sql = getSql("SUMMARY_DATA_FILE_EXPORT_COUNT");
        HashMap<String, BigDecimal> dataFileMap = reportsSummaryMapper.execSqlMap(sql, startDate, endDate);
        if(dataFileMap != null) {
            BigDecimal total = dataFileMap.getOrDefault("total", new BigDecimal(0));
            if (total != null && total.doubleValue() != 0) {
                BigDecimal dValue = total.setScale(2, RoundingMode.HALF_DOWN);
                map.put(QUERY_DATA_FILES_EXPORT, dValue.doubleValue() + "");
            }
        } else {
            map.put(QUERY_DATA_FILES_EXPORT, "0");
        }
        return map;
    }

    /**
     * 数据库脱敏效率
     */
    private HashMap<String, String> dbEfficient(String startDate, String endDate) {
        String sql = getSql("SUMMARY_MASKING_EFFICIENT");
        try {
            HashMap<String, String> map = new HashMap<>();
            List<HashMap<String, BigDecimal>> list = reportsSummaryMapper.execSqlList(sql, startDate, endDate);
            if (!list.isEmpty()) {
                for (HashMap<String, BigDecimal> dbMap : list) {
                    log.info("DB efficient map: " + dbMap);
                    if (dbMap.containsKey("db")) {
                        BigDecimal bg = (BigDecimal) dbMap.get("avg");
                        BigDecimal dValue = bg.setScale(2, RoundingMode.HALF_DOWN);
                        map.put(dbMap.get("db") + "", dValue.doubleValue() + "");
                    }
                }
                return map;
            } else {
                log.warn("Get DB efficient statistics empty");
            }
        } catch (Exception e) {
            log.error("Get DB efficient statistics exception", e);
        }
        HashMap<String, String> empty = new HashMap<>();
        empty.put(QUERY_DB_ORACLE, "0");
        empty.put(QUERY_DB_TIDB, "0");
        empty.put(QUERY_DB_CIRRODATA, "0");
        return empty;
    }


    /**
     * 请求 URL
     * @param orgCode 分组织机构代码或分行代码
     */
    private String url(String uri, String startDate, String endDate, String method, String orgCode) {
        startDate = dateOfDay(startDate);
        endDate = dateOfDay(endDate);
        return headOrgAddr + uri + "?method=" + method + "&startDate=" + startDate + "&endDate=" + endDate + "&orgCode=" + orgCode;
    }

    /**
     * 取年月日
     * @param date
     * @return
     */
    private String dateOfDay(String date) {
        if(date.length() >= 10){
            return date.substring(0, 10);
        } else {
            return date;
        }
    }

    /**
     * 以HTTP查总组织机构/总行服务数据
     */
    private HashMap<String, String> queryByHttpPost(String uri, String startDate, String endDate, String method, String orgCode) {
        HashMap<String, String> map = new HashMap<>();
        String url = url(uri, startDate, endDate, method, orgCode);
        log.info("Query url: " + url);
        JSONObject jsonData = HttpUtils.sendPost(url);
        if(jsonData != null) {
            JSONArray rows = jsonData.getJSONArray("rows");
            for(Object obj : rows) {
                JSONObject kv = (JSONObject) obj;
                Set<String> keySet = kv.keySet();
                for (String key : keySet) {
                    map.put(key, kv.getString(key));
                }
            }
        }
        return map;
    }


    /**
     * 写入Excel
     */
    private byte[] exportToExcel(String[] headers, String[] fields) {
        XSSFWorkbook workbook = new XSSFWorkbook();
        XSSFSheet sheet = workbook.createSheet("报表汇总");
        // 创建单元格样式对象
        XSSFCellStyle borderStyle = (XSSFCellStyle)workbook.createCellStyle();
        borderStyle.setBorderBottom(CellStyle.BORDER_THIN);
        borderStyle.setBorderTop(CellStyle.BORDER_THIN);
        borderStyle.setBorderLeft(CellStyle.BORDER_THIN);
        borderStyle.setBorderRight(CellStyle.BORDER_THIN);

        setExcelHeader(sheet, borderStyle, headers);
        int lastRowNum = sheet.getLastRowNum();
        XSSFRow row = sheet.createRow(++lastRowNum);
        short cellNum = 0;
        for(String field : fields){
            //按顺序写入单元格
            XSSFCell cell = row.createCell(cellNum++);
            cell.setCellValue(field + "");
        }

        ByteArrayOutputStream excelOs = null;
        try {
            log.info("开始写入");
            excelOs = new ByteArrayOutputStream();
            long startTime = System.currentTimeMillis();
            workbook.write(excelOs);
            long endTime = System.currentTimeMillis();
            log.info("写入完成, 用时："+(endTime-startTime)/1000+"秒");
            return excelOs.toByteArray();
        } catch (Exception e) {
            log.error("Write output stream error", e);
        } finally  {
            if(excelOs != null) {
                try {
                    excelOs.close();
                } catch (IOException e) {
                    e.printStackTrace();
                }
            }
        }
        return null;
    }

    /**
     * 列标题
     */
    private void setExcelHeader(XSSFSheet sheet, XSSFCellStyle style, String[] headers) {
        XSSFRow row = sheet.createRow(0);
        int cellNum = -1;
        for(String header : headers) {
            setHeader(row, sheet, style, header, ++cellNum, cellNum, 20);
        }
    }
    /**
     * 列标题
     */
    private void setHeader(XSSFRow row, XSSFSheet sheet, XSSFCellStyle style, String field, int cellNum, int column, int width) {
        XSSFCell cell = row.createCell(cellNum);
        cell.setCellValue(field.toUpperCase());
        sheet.setColumnWidth(column, width * 256);
        cell.setCellStyle(style);
    }

    /**
     * 通过传入code查询
     * @param code
     * @return
     */
    public List<HashMap<String, BigDecimal>> execSqlMapByCode(String code) {
        String sql = getSql(code);
        List<HashMap<String, BigDecimal>> total = reportsSummaryMapper.execSqlMapBysql(sql);
        return total;
    }
}
