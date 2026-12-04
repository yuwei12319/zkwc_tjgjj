package com.zhhr.service.imp;

import com.zhhr.dao.IndexPageMapper;
import com.zhhr.entity.DatabaseActivities;
import com.zhhr.entity.DatabaseActivitiesKey;
import com.zhhr.entity.StatisticsData;
import com.zhhr.service.DatabaseConfigService;
import com.zhhr.service.IndexPageService;
import org.apache.commons.lang3.StringUtils;
import org.apache.log4j.Logger;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

import javax.annotation.Resource;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 首页统计图
 * 2024/05/30
 */
@Service("IndexPageService")
public class IndexPageServiceImpl implements IndexPageService {

    private static final Logger log = Logger.getLogger(IndexPageServiceImpl.class);

    @Resource
    private IndexPageMapper indexPageMapper;

    @Resource
    private DatabaseConfigService databaseConfigService;

    private static final String DB_MYSQL = "MYSQL";



    /**
     * 系统导数次数TOP10
     * @param startDate
     * @param endDate
     */
    @Override
    public List<Map<String, Object>> systemExport(String startDate, String endDate) {
        String sql = getSql(SYSTEM_EXPORT_TOP);
        List<Map<String, Object>> list = indexPageMapper.execSql(sql, startDate, endDate);
        return systemAlias(list);
    }

    /**
     * 表级导数次数TOP10
     * @param startDate
     * @param endDate
     */
    @Override
    public List<Map<String, Object>> tableExport(String startDate, String endDate) {
        String sql = getSql(TABLE_EXPORT_TOP);
        List<Map<String, Object>> list = indexPageMapper.execSql(sql, startDate, endDate);
        return tableAlias(list);
    }

    /**
     * 涉敏类型情况统计Top10
     * @param startDate
     * @param endDate
     */
    @Override
    public List<Map<String, Object>> desensType(String startDate, String endDate) {
        String sql = getSql(DESENS_TYPE_TOP);
        return indexPageMapper.execSql(sql, startDate, endDate);
    }

    /**
     * 任务调度入统计表数据
     * @param startDate
     * @param endData
     */
    @Override
    public void dataSchedule(String startDate, String endData) {
        log.info("Delete " + DESENS_TYPE_TOP + " data from HD_STATISTICS_DATA table");
        deleteData(DESENS_TYPE_TOP);
        log.info("Delete " + SYSTEM_EXPORT_TOP + " data from HD_STATISTICS_DATA table");
        deleteData(SYSTEM_EXPORT_TOP);
        log.info("Delete " + TABLE_EXPORT_TOP + " data from HD_STATISTICS_DATA table");
        deleteData(TABLE_EXPORT_TOP);

        log.info("Insert into HD_STATISTICS_DATA table " + DESENS_TYPE_TOP + " data");
        insertData(DESENS_TYPE_TOP, startDate, endData);
        log.info("Insert into HD_STATISTICS_DATA table " + SYSTEM_EXPORT_TOP + " data");
        insertData(SYSTEM_EXPORT_TOP, startDate, endData);
        log.info("Insert into HD_STATISTICS_DATA table " + TABLE_EXPORT_TOP + " data");
        insertData(TABLE_EXPORT_TOP, startDate, endData);
    }

    /**
     * 以类型标识清除数据
     * @param type
     */
    private void deleteData(String type) {
        indexPageMapper.deleteData(type);
    }

    /**
     * 查询统计数据 HD_STATISTICS_DATA
     * @param type
     * @param startDate
     * @param endDate
     * @return
     */
    private List<Map<String, Object>> queryData(String type, String startDate, String endDate) {
        String sql = getSql(type);
        List<Map<String, Object>> dataList = indexPageMapper.execSql(sql, startDate, endDate);
        if(type.equals(SYSTEM_EXPORT_TOP)) {
            dataList = systemAlias(dataList);
        } else if(type.equals(TABLE_EXPORT_TOP)) {
            dataList = tableAlias(dataList);
        }
        return dataList;
    }

    /**
     * 取表名别名
     * @param list
     * @return
     */
    private List<Map<String, Object>> tableAlias(List<Map<String, Object>> list) {
        List<Map<String, Object>> newList = new ArrayList<>();
        list.forEach( each -> {
            String name = each.get("name") + "";
            String[] array = name.split("\\.");
            if(array.length == 2 && array[0] != null && array[1] != null) {
                String newName = indexPageMapper.getTableAlias(array[0], array[1]);
                if (StringUtils.isNotBlank(newName)) {
                    each.put("name", newName);
                }
            }
            newList.add(each);
        });
        return newList;
    }

    /**
     * 取系统别名
     * @param list
     * @return
     */
    private List<Map<String, Object>> systemAlias(List<Map<String, Object>> list) {
        List<Map<String, Object>> newList = new ArrayList<>();
        list.forEach( each -> {
            String name = each.get("name") + "";
            String newName = indexPageMapper.getSystemAlias(name);
            if (StringUtils.isNotBlank(newName)) {
                each.put("name", newName);
            }
            newList.add(each);
        });
        return newList;
    }

    /**
     * 入统计表数据 HD_STATISTICS_DATA
     * @param type
     * @param startDate
     * @param endData
     */
    private void insertData(String type, String startDate, String endData) {
        List<Map<String, Object>> statisticsData = queryData(type, startDate, endData);
        if(!CollectionUtils.isEmpty(statisticsData)) {
            Date date = new Date();
            List<StatisticsData> dataList = new ArrayList<>();

            try {
                AtomicInteger order = new AtomicInteger(1);
                statisticsData.forEach(each -> {
                    StatisticsData data = new StatisticsData();
                    data.setField(each.get("name") + "");
                    data.setValue(each.get("count") + "");
                    data.setType(type);
                    data.setOrderNum(order.getAndIncrement());
                    data.setCreatTime(date);
                    dataList.add(data);
                });
                if(dataList.size() > 0) {
                    indexPageMapper.insertDataList(dataList);
                }
            } catch (Exception e) {
                log.error("Insert data to HD_STATISTICS_DATA error, type " + type, e);
            }
        }
    }

    /**
     * 按类型查预先入统计表的数据
     *  HD_STATISTICS_DATA
     */
    @Override
    public List<Map<String, Object>> selectDataByType(String type) {
        List<StatisticsData> dataList = indexPageMapper.selectDataByType(type);
        List<Map<String, Object>> mapList = new ArrayList<>();
        if(!CollectionUtils.isEmpty(dataList)) {
            //log.info("Get prepared statistics data by type " + type);
            dataList.forEach(each -> {
                Map<String, Object> map = new HashMap<>();
                map.put("name", each.getField());
                map.put("count", each.getValue());
                mapList.add(map);
            });
        }
        return mapList;
    }

    /**
     * 查hd_database_activities的活动名称对应的执行SQL
     * @param activity 活动名称
     * @return
     */
    private String getSql(String activity) {
        DatabaseActivitiesKey dak = new DatabaseActivitiesKey();
        dak.setActivity(activity);
        dak.setDataBase(DB_MYSQL);
        DatabaseActivities da = databaseConfigService.selectByPrimaryKey(dak);
        if(da != null) {
            return da.getSqlStatement();
        } else {
            log.warn("Get sql empty by activity " + activity + ", DB: " + DB_MYSQL);
        }
        return "";
    }


}
