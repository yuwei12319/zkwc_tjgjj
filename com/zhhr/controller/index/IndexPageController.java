package com.zhhr.controller.index;

import com.zhhr.controller.BaseController;
import com.zhhr.service.IndexPageService;
import com.zhhr.util.ParamUtil;
import org.apache.commons.io.FileUtils;
import org.apache.commons.lang3.StringUtils;
import org.apache.log4j.Logger;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;

import javax.annotation.Resource;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.*;

/**
 * 首页统计图
 * 2024/05/30
 */
@Controller
@RequestMapping("/index/index-page")
public class IndexPageController extends BaseController {

    private static final Logger log = Logger.getLogger(IndexPageController.class);

    //缺省时间从19年开始
    private static final String DEFAULT_START_DATE = "2019-01-01 00:00:00";

    @Resource
    private IndexPageService indexPageService;


    /**
     * 任务调度入统计表数据
     */
    @RequestMapping(value = "/top-data-schedule", method = RequestMethod.GET)
    public void schedule() {
        String endDate = endDate("");
        log.info("Data schedule start,  date end to " + endDate);
        indexPageService.dataSchedule(DEFAULT_START_DATE, endDate);
    }

    /**
     * 涉敏类型情况统计Top10
     * @param startDate 开始日期
     * @param endDate 结束日期
     */
    @RequestMapping("/desens-type-top")
    public void desensTypeTop(@RequestParam(required = true, defaultValue = "") String startDate,
                              @RequestParam(required = true, defaultValue = "") String endDate) {
        List<Map<String, Object>> list = null;
        if (StringUtils.isBlank(startDate) && StringUtils.isBlank(endDate)) {
            list = indexPageService.selectDataByType(IndexPageService.DESENS_TYPE_TOP);
        } else if (startDate.equals("1") && endDate.equals("1")) {
            schedule();
            return;
        } else {
            startDate = startDate(startDate);
            endDate = endDate(endDate);
            list = indexPageService.desensType(startDate, endDate);
        }
        Map<String,Object> returnVal = legendMap(list);
        //log.info("Get desens type top10 data map " + returnVal);
        this.outJson(returnVal);
    }

    /**
     * 系统导数次数TOP10
     * @param startDate 开始日期
     * @param endDate 结束日期
     */
    @RequestMapping("/sys-export-top")
    public void systemExportTop(@RequestParam(required = true, defaultValue = "") String startDate,
                                @RequestParam(required = true, defaultValue = "") String endDate) {
        List<Map<String,Object>> list = null;
        if(StringUtils.isBlank(startDate) && StringUtils.isBlank(endDate)) {
            list = indexPageService.selectDataByType(IndexPageService.SYSTEM_EXPORT_TOP);
        } else {
            startDate = startDate(startDate);
            endDate = endDate(endDate);
            list = indexPageService.systemExport(startDate, endDate);
        }
        Map<String, Object> returnVal = legendMap(list);
        //log.info("Get system export top10 data map " + returnVal);
        this.outJson(returnVal);
    }

    /**
     * 表级导数次数TOP10
     * @param startDate 开始日期
     * @param endDate 结束日期
     */
    @RequestMapping("/table-export-top")
    public void tableExportTop(@RequestParam(required = true, defaultValue = "") String startDate,
                               @RequestParam(required = true, defaultValue = "") String endDate) {
        List<Map<String,Object>> list = null;
        if(StringUtils.isBlank(startDate) && StringUtils.isBlank(endDate)) {
            list = indexPageService.selectDataByType(IndexPageService.TABLE_EXPORT_TOP);
        } else {
            startDate = startDate(startDate);
            endDate = endDate(endDate);
            list = indexPageService.tableExport(startDate, endDate);
        }
        Map<String,Object> returnVal = legendMap(list);
        //log.info("Get table export top10 data map " + returnVal);
        this.outJson(returnVal);
    }

    /**
     * pdf文档下载
     * @param pdf
     * @param path
     * @throws IOException
     */
    @RequestMapping(value = "pdf-download", method = RequestMethod.GET)
    public void pdfDownload(@RequestParam(required = true, defaultValue = "") String pdf,
                            @RequestParam(required = true, defaultValue = "") String path) throws IOException {
        String name =  path + "docs/" + getDocName(pdf);
        log.info("Pdf file: " +  name);
        Map<String, Object> map = new HashMap<>();
        map.put("data", name);
        this.outJson(map);
    }

    /**
     * 文档下载
     * @param doc
     * @return
     * @throws IOException
     */
    @RequestMapping("doc-download")
    public ResponseEntity<byte[]> docDownload(@RequestParam(required = true, defaultValue = "") String doc) throws IOException {
        String string = IndexPageController.class.getResource("").getFile().toString().replace("file:/", "").replace("%20", " ");
        int i = string.indexOf("WEB-INF");
        string = string.substring(0, i);
        String docName = getDocName(doc);
        if(docName.equals("") || docName.equals("null")) {
            log.warn("File not exist: " + doc + ", name:" + docName);
            return new ResponseEntity<byte[]>(null, new HttpHeaders(), HttpStatus.CONTINUE);
        }
        File file = new File(string + "//docs//" + docName);
        if(file.exists()) {
            log.info("Download " + file);
            HttpHeaders headers = new HttpHeaders();
            String fileName = new String(docName.getBytes(StandardCharsets.UTF_8), StandardCharsets.ISO_8859_1);//解决中文名称乱码问题
            headers.setContentDispositionFormData("attachment", fileName);
            headers.setContentType(MediaType.APPLICATION_OCTET_STREAM);
            return new ResponseEntity<byte[]>(FileUtils.readFileToByteArray(file), headers, HttpStatus.CREATED);
        } else {
            log.warn("File not exist, file: " + file);
            return new ResponseEntity<byte[]>(null, new HttpHeaders(), HttpStatus.CONTINUE);
        }
    }

    private String getDocName(String doc) {
        String name = "";
        switch (doc) {
            case "desensMethodExplain" : name = ParamUtil.getParamValue("IndexDocsDesensMethodExplain") + "";
                break;
            case "operationDevelop" : name = ParamUtil.getParamValue("IndexDocsOperationDevelop") + "";
                break;
            case "operationManual" : name = ParamUtil.getParamValue("IndexDocsOperationManual") + "";
                break;
            case "questionAndAnswer" : name = ParamUtil.getParamValue("IndexDocsQuestionAndAnswer") + "";
                break;
            case "desensPublish" : name = ParamUtil.getParamValue("IndexDocsDesensPublish") + "";
                break;
            default:
                name = "";
        }
        return name;
    }

    /**
     * 开始时间
     */
    private String startDate(String startDate) {
        if(StringUtils.isBlank(startDate)) {
            startDate = DEFAULT_START_DATE;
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


    private Map<String, Object> legendMap(List<Map<String,Object>> list) {
        Map<String,Object> returnVal = new HashMap<>();
        if(list != null && list.size() > 0){
            List<String> legend = new ArrayList<String>();
            List<String> count = new ArrayList<String>();
            returnVal.put("status", true);
            for (Map<String, Object> map : list) {
                legend.add(map.get("name") + "");
                count.add(map.get("count") + "");
            }
            returnVal.put("legend", legend);
            returnVal.put("count", count);
        } else {
            returnVal.put("status", false);
        }
        return returnVal;
    }

}