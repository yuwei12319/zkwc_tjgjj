package com.zhhr.controller.reports;

import com.github.pagehelper.PageInfo;
import com.zhhr.controller.BaseController;
import com.zhhr.service.DataExportMetaCheckService;
import com.zhhr.util.ExcelUtil;
import org.apache.commons.lang3.StringUtils;
import org.apache.log4j.Logger;
import org.springframework.stereotype.Controller;
import org.springframework.util.CollectionUtils;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import javax.annotation.PostConstruct;
import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.concurrent.ExecutionException;

/**
 * 综合报告-导数单与元数据对比结果
 */
@Controller
@RequestMapping("/reports/dsd-meta-check")
public class DataExportMetaCheckController extends BaseController {

    private static final Logger log = Logger.getLogger(DataExportMetaCheckController.class);

    //缺省时间从19年开始
    private static final String DEFAULT_START_DATE = "2019-01-01";

    @Resource
    private DataExportMetaCheckService dataExportMetaCheckService;


    /**
     * 导数单与元数据对比
     * @param startDate 开始日期
     * @param endDate 结束日期
     */
    @RequestMapping("/check")
    public void check(@RequestParam(required = true, defaultValue = "1") Integer page,
                      @RequestParam(required = true, defaultValue = "10") Integer rows,
                      @RequestParam(required = true, defaultValue = "") String startDate,
                      @RequestParam(required = true, defaultValue = "") String endDate,
                      @RequestParam(required = false, defaultValue = "") String dsdCode,
                      @RequestParam(required = false, defaultValue = "") String checkResult,
                      @RequestParam(required = false, defaultValue = "") String deptTeam,
                      @RequestParam(required = false, defaultValue = "") String dsdType,
                      @RequestParam(required = false, defaultValue = "") String metaType,
                      @RequestParam(required = false, defaultValue = "") String orgCode,
                      HttpServletRequest request) {
        String uri = request.getServletPath();
        startDate = startDate(startDate);
        endDate = endDate(endDate);
        log.info("Get DSD and meta check from " + startDate + " to " + endDate + ", dsdCode: " + dsdCode + ", checkResult:" + checkResult +
                ", team: " + deptTeam + ", dsdType: " + dsdType + ", metaType: " + metaType + ", orgCode: " + orgCode);
        PageInfo<Map<String, Object>> map = dataExportMetaCheckService.check(uri, page, rows, startDate, endDate, dsdCode, checkResult, deptTeam, dsdType, metaType, orgCode);
        this.easyui_outPageJsonByMsg(map.getList(), map.getTotal(), "", "yyyy-MM-dd HH:mm:ss");
    }


    /**
     * 导出
     * @param ids
     */
    @RequestMapping("/export")
    public void export(@RequestParam(required = false) String startDate,
                       @RequestParam(required = false) String endDate,
                       @RequestParam(required = false) String[] headers,
                       @RequestParam(required = false, defaultValue = "") String dsdCode,
                       @RequestParam(required = false, defaultValue = "") String checkResult,
                       @RequestParam(required = false, defaultValue = "") String deptTeam,
                       @RequestParam(required = false, defaultValue = "") String dsdType,
                       @RequestParam(required = false, defaultValue = "") String metaType,
                       @RequestParam(required = false, defaultValue = "") String orgCode,
                       @RequestParam(required = false, defaultValue = "") String branch,
                       HttpServletRequest request) throws Exception {
        String uri = request.getServletPath();
        startDate = startDate(startDate);
        endDate = endDate(endDate);
        log.info("Export DSD and meta check from " + startDate + " to " + endDate + ", dsdCode: " + dsdCode + ", checkResult:" + checkResult +
                ", team: " + deptTeam + ", dsdType: " + dsdType + ", metaType: " + metaType + ", orgCode: " + orgCode);

        Map<Object, String> headersMap = new HashMap<>();
        if(headers != null && headers.length > 0) {
            Arrays.stream(headers).forEach(h -> {
                String field = h.substring(0, h.indexOf("="));
                String title = h.substring(h.indexOf("=") + 1);
                headersMap.put(field, title);
            });
        }

        List<Map<String, Object>> list = dataExportMetaCheckService.check(uri, startDate, endDate, dsdCode, checkResult, deptTeam, dsdType, metaType, orgCode);

        boolean bBranch = StringUtils.equals(branch, "true");
        //有分组织或分行代码orgCode时是从总行查, 此处是在总行服务中执行
        if(bBranch && StringUtils.isNotBlank(orgCode)) {
            log.info("Export branch code " + orgCode);
            PageInfo<Map<String, Object>> pageInfo = new PageInfo<>(list);
            pageInfo.setTotal(pageInfo.getTotal());
            this.easyui_outPageJsonByMsg(pageInfo.getList(), pageInfo.getTotal(), "", "yyyy-MM-dd HH:mm:ss");
            return;
        }

        //此处是在分行服务中执行
        if(dataExportMetaCheckService.isInBranchOrg()) {
            List<Map<String, Object>> bList = new ArrayList<>();
            list.forEach(each -> {
                LinkedHashMap<String, Object> tMap = new LinkedHashMap<>();
                assert headers != null;
                Arrays.stream(headers).forEach(h -> {
                    String field = h.substring(0, h.indexOf("="));
                    tMap.put(field, each.getOrDefault(field, ""));
                });
                bList.add(tMap);
            });
            if(!CollectionUtils.isEmpty(bList)) {
                list.clear();
                list.addAll(bList);
            }
        }

        if(!CollectionUtils.isEmpty(list)) {
            try {
                String fileName = "导数单与元数据对比结果" + org.joda.time.DateTime.now().toString("yyyy-MM-dd-HH-mm-ss") + ".xlsx";
                ExcelUtil.exportExcel("导数单与元数据对比结果", headersMap, list, fileName, response);
            } catch (Exception e) {
                log.error("Export to excel error", e);
            }
        }
    }

    /**
     * 导数单/元数据涉敏类型
     */
    @RequestMapping("/desens-type")
    public void desensType() throws ExecutionException {
        List<Map<String, String>> list = dataExportMetaCheckService.desensType();
        this.easyui_outJsonList(list);
    }

    /**
     * 导数单/元数据涉敏类型
     */
    @PostConstruct
    public void initDesensType() {
        dataExportMetaCheckService.initDesensType();
    }

    /**
     * 开始时间
     */
    private String startDate(String startDate) {
        if(StringUtils.isBlank(startDate)) {
            startDate = DEFAULT_START_DATE;;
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
