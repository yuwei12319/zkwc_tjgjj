package com.zhhr.controller.reports;

import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.zhhr.controller.BaseController;
import com.zhhr.service.ReportsSummaryService;
import org.apache.commons.lang3.StringUtils;
import org.apache.log4j.Logger;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import javax.annotation.Resource;
import javax.servlet.ServletOutputStream;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.*;
import java.net.URLEncoder;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;

import static com.zhhr.service.ReportsSummaryService.*;

/**
 * 综合报告-报表汇总
 * 2024/04/15
 */
@Controller
@RequestMapping("/reports/summary")
public class ReportsSummaryController extends BaseController {

    private static Logger log = Logger.getLogger(ReportsSummaryController.class);
    private static final long serialVersionUID = -1865136483382012329L;

    //缺省时间从19年开始
    private static final String DEFAULT_START_DATE = "2019-01-01";

    @Resource
    private ReportsSummaryService reportsSummaryService;

    /**
     * 汇总统计
     * @param startDate 开始日期
     * @param endDate 结束日期
     */
    @RequestMapping("/getSummary")
    public void getSummary(@RequestParam(required = true, defaultValue = "") String startDate,
                           @RequestParam(required = true, defaultValue = "") String endDate,
                           @RequestParam(required = false, defaultValue = "") String method,
                           @RequestParam(required = false, defaultValue = "") String orgCode,
                           HttpServletRequest request) {
        log.info("Request param startDate: " + startDate + ", endDate: " + endDate + ", method: " + method+ ", orgCode: " + orgCode);
        String uri = request.getServletPath();
        if(StringUtils.isNotBlank(method)) {
            methodQuery(uri, startDate, endDate, method, orgCode);
            return;
        }
        startDate = startDate(startDate);
        endDate = endDate(endDate);
        log.info("Get summary statistics from " + startDate + " to " + endDate);
        PageHelper.startPage(1, 10);
        PageInfo<HashMap<String, String>> map = reportsSummaryService.query(uri, startDate, endDate);
        this.easyui_outPageJsonByMsg(map.getList(), map.getTotal(), "", "yyyy-MM-dd HH:mm:ss");
    }


    /**
     * 分行查项目数量，导数单申请数时，通过接口到总行的服务查
     * @param 分组织机构代码或分行代码
     */
    private void methodQuery(String uri, String startDate, String endDate, String method, String orgCode) {
        List<HashMap<String, String>> list = new ArrayList<>();
        if(method.equals(QUERY_PROJECT)) {
            HashMap<String, String> statisticsMap = reportsSummaryService.project(uri, startDate, endDate, orgCode);
            log.info("Query project map " + statisticsMap + ", method " + method + ", orgCode " + orgCode);
            list.add(statisticsMap);
        } else if(method.equals(QUERY_DATA_EXPORT)) {
            HashMap<String, String> statisticsMap = reportsSummaryService.dataExport(uri, startDate, endDate, orgCode);
            list.add(statisticsMap);
            log.info("Query data export map " + statisticsMap + ", method " + method + ", orgCode " + orgCode);
        }
        PageInfo<HashMap<String, String>> data = new PageInfo<>(list);
        this.easyui_outPageJsonByMsg(data.getList(), data.getTotal(), "", "yyyy-MM-dd HH:mm:ss");
    }

    /**
     * 导出汇总统计
     * @param ids
     * @throws IOException
     */
    @RequestMapping("/export")
    public void exportSummary(@RequestParam(required = true)String[] headers,
                              @RequestParam(required = true)String[] fields,
                              HttpServletResponse response) throws IOException {
        byte[] content = reportsSummaryService.exportExcel(headers, fields);
        if (content == null) {
            this.easyui_outJsonByErrorMsg("导出汇总统计数据为空！");
            log.error("Export reports summary result empty");
            return;
        }
        String timer = org.joda.time.DateTime.now().toString("yyyy-MM-dd-HH-mm-ss");
        String name = URLEncoder.encode("报表汇总" + timer + ".xlsx", "UTF-8");
        fileWrite(name, content, response);
    }

    /**
     * 下载文件
     */
    private void fileWrite(String name, byte[] content, HttpServletResponse response) {
        try {
            log.info("开始下载");
            long startTime = System.currentTimeMillis();
            InputStream ins = new ByteArrayInputStream(content);

            // 设置response参数，可以打开下载页面
            response.reset();
            response.setContentType("application/vnd.ms-excel;charset=utf-8");
            response.setHeader("Content-Disposition", "attachment;filename=\"" + name + "\"");
            ServletOutputStream out = response.getOutputStream();
            BufferedInputStream bis = null;
            BufferedOutputStream bos = null;

            try {
                log.info("下载读取开始");
                bis = new BufferedInputStream(ins);
                bos = new BufferedOutputStream(out);
                byte[] buff = new byte[2048];
                int bytesRead;
                // Simple read/write loop.
                while (-1 != (bytesRead = bis.read(buff, 0, buff.length))) {
                    bos.write(buff, 0, bytesRead);
                }
                long endTime = System.currentTimeMillis();
                log.info("下载完成, 用时："+(endTime-startTime)/1000+"秒");
            } catch (final IOException e) {
                throw e;
            } finally {
                if (bis != null)
                    bis.close();
                if (bos != null)
                    bos.close();
            }
        } catch (Exception e) {
            log.info("下载文件时异常!", e );
        }
    }

    /**
     * 开始时间
     */
    private String startDate(String startDate) {
        if(StringUtils.isBlank(startDate)) {
            startDate = DEFAULT_START_DATE;
            log.info("Default start date " + startDate);
        }
        if(StringUtils.isNotBlank(startDate)) {
            startDate += " 00:00:00";
        }
        return startDate;
    }

    /**
     * 结束时间
     */
    private String endDate(String endDate) {
        if(StringUtils.isBlank(endDate)) {
            SimpleDateFormat df = new SimpleDateFormat("yyyy-MM-dd");
            Date today = new Date();
            endDate = df.format(today);
        }
        if(StringUtils.isNotBlank(endDate)) {
            endDate += " 23:59:59";
        }
        return endDate;
    }

}