package com.zhhr.service.imp;

import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import com.zhhr.dao.DataExportMetaCheckMapper;
import com.zhhr.service.DataExportMetaCheckService;
import com.zhhr.service.ParametersService;
import com.zhhr.util.DictUtil;
import com.zhhr.util.HttpUtils;
import com.zhhr.util.OrgService;
import com.zhhr.vo.PageingList;
import com.zhhr.vo.SecurityRegexRelationBean;
import net.sf.json.JSONArray;
import net.sf.json.JSONObject;
import org.apache.commons.lang3.math.NumberUtils;
import org.apache.log4j.Logger;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import javax.annotation.Resource;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * 综合报告-导数单与元数据对比结果
 */
@Service("DataExportMetaCheckService")
public class DataExportMetaCheckServiceImpl extends OrgService implements DataExportMetaCheckService {

    private static final Logger log = Logger.getLogger(DataExportMetaCheckServiceImpl.class);

    @Resource
    private DataExportMetaCheckMapper mapper;

    @Resource
    private ParametersService parametersService;

    private static Cache<String, List<Map<String, String>>> cache = null;


    /**
     * 导数单与元数据对比
     * @param startDate
     * @param endDate
     */
    @Override
    public PageInfo<Map<String, Object>> check(String uri, Integer page, Integer rows, String startDate, String endDate,
                                               String dsdCode, String checkResult, String deptTeam, String dsdType,
                                               String metaType, String orgCode) {
        dsdCode = StringUtils.trimAllWhitespace(dsdCode);
        PageInfo<Map<String, Object>> pageInfo;
        if(isHeadOrg) {
            if (org.apache.commons.lang3.StringUtils.isBlank(orgCode)) {
                orgCode = headOrgCode;
            }
            PageHelper.startPage(page, rows);
            List<Map<String, Object>> list = mapper.dsdAndMetaCheck(startDate, endDate, dsdCode, checkResult, deptTeam, dsdType, metaType, orgCode);
            checkResult(list);
            pageInfo = new PageInfo<>(list);
            pageInfo.setTotal(pageInfo.getTotal());
            log.info("Get DSD and meta check data size " + list.size());
        } else {
            PageingList pageList = queryByHttpPost(uri, page, rows, startDate, endDate, dsdCode, checkResult, deptTeam, dsdType, metaType, branchOrgCode);
            List<Map<String, Object>> list = pageList.getRows();
            checkResult(list);
            pageInfo = new PageInfo<>(list);
            pageInfo.setTotal(NumberUtils.toLong(pageList.getTotal(), 0));
            log.info("Get DSD and meta check from head Org, data size " + pageInfo.getTotal());
        }
        return pageInfo;
    }

    /**
     * 比对结果字段
     * @param list
     */
    private void checkResult(List<Map<String, Object>> list) {
        if(!CollectionUtils.isEmpty(list)) {
            list.forEach(each -> {
                String checkResult = each.getOrDefault("result", "") + "";
                Check check = checkInfo(checkResult);
                each.put("system", check.getSystem());
                each.put("dbName", check.getDb());
                each.put("tableName", check.getTable());
                each.put("dsdField", check.getDsdField());
                each.put("metaField", check.getMetaField());
                each.put("dsdDesensType", check.getDsdDesensType());
                each.put("metaDesensType", check.getMetaDesensType());
                each.remove("result");
            });
        }
    }

    /**
     * 导数单与元数据对比
     */
    @Override
    public List<Map<String, Object>> check(String uri, String startDate, String endDate, String dsdCode,String checkResult,
                                           String deptTeam, String dsdType, String metaType, String orgCode) {
        dsdCode = StringUtils.trimAllWhitespace(dsdCode);
        List<Map<String, Object>> list;
        if(isHeadOrg) {
            if(org.apache.commons.lang3.StringUtils.isBlank(orgCode)) {
                orgCode = headOrgCode;
            }
            list = mapper.dsdAndMetaCheck(startDate, endDate, dsdCode, checkResult, deptTeam, dsdType, metaType, orgCode);
        } else {
            PageingList pageList = queryByHttpPost(uri,0,0, startDate, endDate, dsdCode, checkResult, deptTeam, dsdType, metaType, branchOrgCode);
            list = pageList.getRows();
        }
        log.info("Export DSD and meta check data size " + list.size());
        checkResult(list);
        return list;
    }

    /**
     * 以HTTP查总组织机构/总行服务数据
     */
    private PageingList queryByHttpPost(String uri, Integer page, Integer row, String startDate, String endDate, String dsdCode, String checkResult,
                                                      String deptTeam, String dsdType, String metaType, String orgCode) {
        PageingList pageingList = new PageingList();
        List<Map<String, Object>> list = new ArrayList<>();
        String url = url(uri, page, row, startDate, endDate, dsdCode, checkResult, deptTeam, dsdType, metaType, orgCode);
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
     * 请求 URL
     * @param orgCode 分组织机构代码或分行代码
     */
    private String url(String uri, int page, int rows, String startDate, String endDate, String dsdCode, String checkResult, String deptTeam,
                       String dsdType, String metaType, String orgCode) {
        startDate = dateOfDay(startDate);
        endDate = dateOfDay(endDate);
        return headOrgAddr + uri + "?page=" + page + "&rows=" + rows + "&startDate=" + startDate + "&endDate=" + endDate + "&dsdCode=" + dsdCode + "&checkResult" + checkResult
                + "&deptTeam=" + deptTeam+ "&dsdType=" + dsdType + "&metaType=" + metaType + "&orgCode=" + orgCode + "&branch=true";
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
     * 导数单/元数据涉敏类型
     */
    @Override
    public List<Map<String, String>> desensType() {
        List<Map<String, String>> list = cache.getIfPresent("desensType");
        if(CollectionUtils.isEmpty(list)) {
            initDesensType();
            return cache.getIfPresent("desensType");
        }
        return list;
    }

    /**
     * 导数单/元数据涉敏类型
     */
    @Override
    public void initDesensType() {
      /*  try {
            cache = CacheBuilder.newBuilder().maximumSize(1000).expireAfterWrite(1, TimeUnit.HOURS).build();
            List<SecurityRegexRelationBean> relations = parametersService.getRegexSecurityRelationPage("ELEMENT_NAME", "DESC", "");
            if(!CollectionUtils.isEmpty(relations)) {
                List<String> elements = relations.stream().map(SecurityRegexRelationBean::getElement_name).distinct().collect(Collectors.toList());
                Map<String, String> map = new HashMap<>();
                elements.forEach(x -> {
                    map.put(x, x);
                });
 //               log.info("Get desens type size " + map.size());
                cache.put("desensType", DictUtil.mapToList(map));
            }
        } catch (Exception e) {
            log.error("Put desens type to cache error", e);
        }*/
    }

    /**
     * 是在分组织机构/分行
     */
    @Override
    public boolean isInBranchOrg() {
        return !isHeadOrg;
    }

    /**
     * 错误信息分为：
     * 1.元数据[PDM]表名[PDB.KZ_O_FBS_GLA_REPAY_PLAN]字段[SHLD_PAY_NOR_INT]敏感类型不一致！导数单中:个人主账号或对公主账号；元数据中:null；
     * 2.元数据[PDM]表名[PDB.KZ_O_PLO_LOANCHANGE_BALANCEBAK]字段[LOANACCNO]涉敏[个人主账号或对公主账号]导数单中未维护!如按导数单列导出请忽略此条异常;
     * 3.元数据[NCM]库名[PDG]不存在！；
     * 4.元数据[NPL]表名[NL_UL.UL_NET_ACCT]不存在！；
     * 5.元数据[PDM]表名[PDB.KZ_O_PLO_LOANCHANGE_BALANCEBAK]字段[LOANTERM1]不存在！；
     * 6.元数据[PDM]表名[PDB.KZ_O_PLO_LOANCHANGE_BALANCEBAK]字段[LOANACCNO]涉敏[个人主账号]并非“非涉敏表”！；;
     */
    private Check checkInfo(String string) {
        Check check = new Check();
        try {
            String[] arrays = string.split("]");
            String other = "";
            if (arrays.length > 0) {
                for (int i = 0; i < arrays.length; i++) {
                    String each = arrays[i];
                    if (each.contains("元数据[")) {
                        check.setSystem(each.substring(each.indexOf("[") + 1));
                    } else if (each.contains("库名[")) {
                        check.setDb(each.substring(each.indexOf("[") + 1));
                    } else if (each.contains("表名[")) {
                        check.setTable(each.substring(each.indexOf("[") + 1));
                    } else if (each.contains("字段[")) {
                        String field = each.substring(each.indexOf("[") + 1);
                        check.setDsdField(field);
                        check.setMetaField(field);
                    } else if (each.contains("涉敏[")) {
                        check.setDsdField(each.substring(each.indexOf("[") + 1));
                    } else {
                        other = each;
                    }
                    if(check.getDb().equals("")) {
                        String table = check.getTable();
                        if(table.contains(".")) {
                            check.setDb(table.substring(0, table.indexOf(".")));
                            check.setTable(table.substring(table.indexOf(".") + 1));
                        }
                    }
                }
            }
            if (other.contains("导数单中") && other.contains("元数据中")) {
                other = other.replace("！", "");
                check.setDsdDesensType(other.substring(other.indexOf("导数单中") + 5, other.indexOf("；")).replace("null", ""));
                check.setMetaDesensType(other.substring(other.indexOf("元数据中") + 5).replace(";", "").replace("；", "").replace("null", ""));
            }  else if (other.contains("导数单中未维护") || other.contains("非涉敏表")) {
                check.setMetaDesensType(check.getDsdField());
                check.setDsdDesensType("");
                check.setDsdField("");
            } else if(other.contains("不存在") ) {
                if(string.contains("元数据") && string.contains("表名") && string.contains("字段")) {
                    check.setMetaField("");
                }
            }
        } catch (Exception e) {
            log.error("Result check error, result: " + string, e);
        }
        return check;
    }


    private static class Check {
        //系统
        private String system = "";
        //库名
        private String db = "";
        //表名
        private String table = "";
        //导数单字段名
        private String dsdField = "";
        //元数据字段名
        private String metaField = "";
        //导数单涉敏类型
        private String dsdDesensType = "";
        //元数据涉敏类型
        private String metaDesensType = "";

        public Check() {
        }

        public String getDb() {
            return db;
        }

        public void setDb(String db) {
            this.db = db;
        }

        public String getTable() {
            return table;
        }

        public void setTable(String table) {
            this.table = table;
        }

        public String getSystem() {
            return system;
        }

        public void setSystem(String system) {
            this.system = system;
        }

        public String getDsdField() {
            return dsdField;
        }

        public void setDsdField(String dsdField) {
            this.dsdField = dsdField;
        }

        public String getMetaField() {
            return metaField;
        }

        public void setMetaField(String metaField) {
            this.metaField = metaField;
        }

        public String getDsdDesensType() {
            return dsdDesensType;
        }

        public void setDsdDesensType(String dsdDesensType) {
            this.dsdDesensType = dsdDesensType;
        }

        public String getMetaDesensType() {
            return metaDesensType;
        }

        public void setMetaDesensType(String metaDesensType) {
            this.metaDesensType = metaDesensType;
        }

        @Override
        public String toString() {
            return "元数据=" + system + ", 库名=" + db + ", 表名=" + table +
                   ", 导数单字段名=" + dsdField + ", 元数据字段名=" + metaField + ", 导数单涉敏类型=" + dsdDesensType + ", 元数据涉敏类型=" + metaDesensType ;
        }
    }
}
