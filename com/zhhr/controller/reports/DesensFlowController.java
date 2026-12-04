package com.zhhr.controller.reports;

import com.github.pagehelper.PageInfo;
import com.zhhr.controller.BaseController;
import com.zhhr.service.DesensFlowService;
import com.zhhr.util.ExcelUtil;
import org.apache.commons.lang3.StringUtils;
import org.apache.log4j.Logger;
import org.springframework.stereotype.Controller;
import org.springframework.util.CollectionUtils;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;

import java.text.SimpleDateFormat;
import java.util.*;

/**
 * 综合报告-脱敏流程记录
 */
@Controller
@RequestMapping("/reports/desens-flow")
public class DesensFlowController extends BaseController {
    private static final Logger log = Logger.getLogger(DesensFlowController.class);

    //缺省时间从19年开始
    private static final String DEFAULT_START_DATE = "2019-01-01";

    @Resource
    private DesensFlowService desensFlowService;

    /**
     * 统计
     * @param startDate 开始日期
     * @param endDate 结束日期
     */
    @RequestMapping("/query")
    public void query(@RequestParam(required = true, defaultValue = "1") Integer page,
                           @RequestParam(required = true, defaultValue = "10") Integer rows,
                           @RequestParam(required = true, defaultValue = "") String startDate,
                           @RequestParam(required = true, defaultValue = "") String endDate,
                           @RequestParam(required = false, defaultValue = "") String dsdCode,
                           @RequestParam(required = false, defaultValue = "") String deptTeam,
                           @RequestParam(required = false, defaultValue = "") String statusName,
                           @RequestParam(required = false, defaultValue = "") String orgCode,
                           HttpServletRequest request) {
        String uri = request.getServletPath();
        startDate = startDate(startDate);
        endDate = endDate(endDate);
        log.info("Get desensitize flow record from " + startDate + " to " + endDate + ", page:" + page + ", rows: " + rows + ", dsdCode: " +
                dsdCode + ", team: " + deptTeam + ", status: " + statusName + ", orgCode: " + orgCode);
        PageInfo<Map<String, Object>> pageInfo = desensFlowService.query(uri, page, rows, startDate, endDate, dsdCode, deptTeam, statusName, orgCode);
        log.info("list size " +  pageInfo.getList().size() + ", total " + pageInfo.getTotal());
        this.easyui_outPageJsonByMsg(pageInfo.getList(), pageInfo.getTotal(), "", "yyyy-MM-dd HH:mm:ss");
    }

    /**
     * 导出
     */
    @RequestMapping("/export")
    public void export(@RequestParam(required = false) String startDate, @RequestParam(required = false) String endDate,
                       @RequestParam(required = false, defaultValue = "") String dsdCode,
                       @RequestParam(required = false, defaultValue = "") String deptTeam,
                       @RequestParam(required = false, defaultValue = "") String statusName,
                       @RequestParam(required = false) String[] headers,
                       @RequestParam(required = false, defaultValue = "") String orgCode,
                       @RequestParam(required = false, defaultValue = "") String branch,
                       HttpServletRequest request) throws Exception {
        String uri = request.getServletPath();
        startDate = startDate(startDate);
        endDate = endDate(endDate);
        log.info("Export desensitize flow record from " + startDate + " to " + endDate + ", dsdCode: " +
                 dsdCode + ", team: " + deptTeam + ", status: " + statusName + ", orgCode: " + orgCode);

        Map<Object, String> headersMap = new HashMap<>();
        if(headers != null && headers.length > 0) {
            Arrays.stream(headers).forEach(h -> {
                String field = h.substring(0, h.indexOf("="));
                String title = h.substring(h.indexOf("=") + 1);
                headersMap.put(field, title);
            });
        }

        List<Map<String, Object>> list = desensFlowService.query(uri, startDate, endDate, dsdCode, deptTeam, statusName, orgCode);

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
        if(desensFlowService.isInBranchOrg()) {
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
                String fileName = "脱敏流程记录" + org.joda.time.DateTime.now().toString("yyyy-MM-dd-HH-mm-ss") + ".xlsx";
                ExcelUtil.exportExcel("脱敏流程记录", headersMap, list, fileName, response);
            } catch (Exception e) {
                log.error("Export to excel error", e);
            }
        }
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
