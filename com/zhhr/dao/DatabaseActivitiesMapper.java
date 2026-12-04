package com.zhhr.dao;

import com.zhhr.entity.DatabaseActivities;
import com.zhhr.entity.DatabaseActivitiesKey;

import java.util.List;

public interface DatabaseActivitiesMapper {
    int deleteByPrimaryKey(DatabaseActivitiesKey key);

    int insert(DatabaseActivities record);

    int insertSelective(DatabaseActivities record);

    DatabaseActivities selectByPrimaryKey(DatabaseActivitiesKey key);
    
    DatabaseActivities selectByActivitie(DatabaseActivities databaseActivitie);
    
    int updateByPrimaryKeySelective(DatabaseActivities record);

    int updateByPrimaryKey(DatabaseActivities record);

    List<DatabaseActivities> getActivitiesByDatabase(String dataBase);
}