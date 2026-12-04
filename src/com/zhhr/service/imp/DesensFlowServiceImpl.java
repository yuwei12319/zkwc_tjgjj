package com.zhhr.service.imp;

import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.zhhr.dao.DesensFlowMapper;
import com.zhhr.service.DesensFlowService;
import com.zhhr.util.HttpUtils;
import com.zhhr.util.OrgService;
import com.zhhr.vo.PageingList;
import net.sf.json.JSONArray;
import net.sf.json.JSONObject;
import org.apache.commons.lang3.math.NumberUtils;
import org.apache.log4j.Logger;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import javax.annotation.Resource;
import java.util.*;

/**
 * 综合报告-脱敏流程记录
 */
@Service("DesensFlowService")
public class DesensFlowServiceImpl extends OrgService implements DesensFlowService {

    private static final Logger log = Logger.getLogger(DesensFlowServiceImpl.class);

    @Resource
    private DesensFlowMapper desensFlowMapper;


    /**
     * 查询统计
     * @param startDate
     * @param endDate
     */
    @Override
    public PageInfo<Map<String, Object>> query(String uri, Integer page, Integer rows, String startDate, String endDate,
                                               String dsdCode, String deptTeam, String statusName, String orgCode) {
        dsdCode = StringUtils.trimAllWhitespace(dsdCode);
        PageInfo<Map<String, Object>> pageInfo;
        if(isHeadOrg) { //总组织机构/总行
            if (org.apache.commons.lang3.StringUtils.isBlank(orgCode)) {
                orgCode = headOrgCode;
            }
            PageHelper.startPage(page, rows);
            List<Map<String, Object>> list = desensFlowMapper.desensFlowQuery(startDate, endDate, dsdCode, deptTeam, statusName, orgCode);
            pageInfo = new PageInfo<>(list);
            pageInfo.setTotal(pageInfo.getTotal());
            log.info("Get desensitize flow record data size " + list.size());
        } else {
            PageingList pageList = queryByHttpPost(uri, page, rows, startDate, endDate, dsdCode, deptTeam, statusName, branchOrgCode);
            pageInfo = new PageInfo<>(pageList.getRows());
            pageInfo.setTotal(NumberUtils.toLong(pageList.getTotal(), 0));
            log.info("Get desensitize flow record from head Org, data size " + pageInfo.getTotal());
        }
        return pageInfo;
    }


    /**
     * 请求 URL
     * @param orgCode 分组织机构代码或分行代码
     */
    private String url(String uri, int page, int rows, String startDate, String endDate, String dsdCode, String deptTeam, String statusName, String orgCode) {
        startDate = dateOfDay(startDate);
        endDate = dateOfDay(endDate);
        return headOrgAddr + uri + "?page=" + page + "&rows=" + rows + "&startDate=" + startDate + "&endDate=" + endDate + "&dsdCode=" + dsdCode
                + "&deptTeam=" + deptTeam+ "&statusName=" + statusName+ "&orgCode=" + orgCode + "&branch=true";
    }

    /**
     * 以HTTP查总组织机构/总行服务数据
     */
    private PageingList queryByHttpPost(String uri, Integer page, Integer row, String startDate, String endDate, String dsdCode,
                                                      String deptTeam, String statusName, String orgCode) {
        PageingList pageingList = new PageingList();
        List<Map<String, Object>> list = new ArrayList<>();
        String url = url(uri, page, row, startDate, endDate, dsdCode, deptTeam, statusName, orgCode);
        log.info("Query url: " + url);
        JSONObject jsonData = HttpUtils.sendPost(url);
        if(jsonData != null) {
            HashMap<String, Object> map = null;
            JSONArray rows = jsonData.getJSONArray("rows");
            for(Object obj : rows) {
                map = new HashMap<>();
                JSONObject kv = (JSONObject) obj;
                Set<String> keySet = kv.keySet();
                for (String key : keySet) {
                    map.put(key, kv.getString(key));
                }
                list.add(map);
            }
            String total = jsonData.getString("total");
            pageingList.setRows(list);
            pageingList.setTotal(NumberUtils.toLong(total, 0) + "");
        }
        return pageingList;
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
     * 查询统计
     */
    @Override
    public List<Map<String, Object>> query(String uri, String startDate, String endDate, String dsdCode, String deptTeam, String statusName, String orgCode) {
        dsdCode = StringUtils.trimAllWhitespace(dsdCode);
        List<Map<String, Object>> list;
        if(isHeadOrg) {  //总组织机构/总行
            if (org.apache.commons.lang3.StringUtils.isBlank(orgCode)) {
                orgCode = headOrgCode;
            }
            list = desensFlowMapper.desensFlowQuery(startDate, endDate, dsdCode, deptTeam, statusName, orgCode);
        } else {
            PageingList pageList = queryByHttpPost(uri, 0, 0, startDate, endDate, dsdCode, deptTeam, statusName, branchOrgCode);
            list = pageList.getRows();
        }
        return list;
    }

    /**
     * 是在分组织机构/分行
     */
    @Override
    public boolean isInBranchOrg() {
        return !isHeadOrg;
    }


}
