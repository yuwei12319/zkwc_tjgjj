package com.zhhr.service;

import com.zhhr.entity.DatabaseActivities;
import com.zhhr.entity.DatabaseActivitiesKey;

import java.util.List;
import java.util.Map;


/**
 * 数据库配置
 * 2024-04-19
 */
public interface DatabaseConfigService {

    List<DatabaseActivities> getActivitiesByDatabase(String database);

    int addActivity(DatabaseActivities activity);

    int updateByPrimaryKeySelective(DatabaseActivities activity);

    DatabaseActivities selectByPrimaryKey(DatabaseActivitiesKey activity);

    int deleteActivity(DatabaseActivitiesKey activity);

    /**
     * 更新沙箱表中的配置任务中的涉敏类型
     * @param tableName
     * @param map
     * @return
     */
    int updateSandBoxTabCols(String tableName,List<Map> map);

}
