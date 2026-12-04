package com.zhhr.dao;

import com.zhhr.entity.FirstDatabaseShow;
import com.zhhr.entity.SecondDatabaseShow;
import com.zhhr.entity.ThirdDatabaseShow;
import com.zhhr.vo.FirstDatabaseShowBean;
import com.zhhr.vo.SecondDatabaseShowBean;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface DatabaseShowMapper {
    List<FirstDatabaseShowBean> getFirstDatabasePage(@Param("versionNum")String versionNum,
                                                 @Param("versionDesc")String versionDesc,
                                                 @Param("versionTime")String versionTime,
                                                 @Param("createTime")String createTime,
                                                 @Param("systemName")String systemName,
                                                 @Param("systemCode")String systemCode,
                                                 @Param("systemParentName")String systemParentName,
                                                 @Param("systemParentCode")String systemParentCode,
                                                 @Param("department")String department,
                                                 @Param("systemGroupName")String systemGroupName,
                                                 @Param("systemOfficeName")String systemOfficeName,
                                                 @Param("onSortColumn")String onSortColumn,
                                                 @Param("onOrderColumn")String onOrderColumn);

    List<SecondDatabaseShowBean> getSecondDatabasePage(@Param("databaseCode")String databaseCode,
                                                       @Param("databaseName")String databaseName,
                                                       @Param("systemCode")String systemCode,
                                                       @Param("tableviewName")String tableviewName,
                                                       @Param("tableviewCode")String tableviewCode,
                                                       @Param("tableviewdataMean")String tableviewdataMean,
                                                       @Param("tableviewAnnotation")String tableviewAnnotation,
                                                       @Param("tableDesc")String tableDesc,
                                                       @Param("systemId")String systemId,
                                                       @Param("onSortColumn")String onSortColumn,
                                                       @Param("onOrderColumn")String onOrderColumn);

    List<ThirdDatabaseShow> getThirdDatabasePage(@Param("columnName")String columnName,
                                                 @Param("columnCode")String columnCode,
                                                 @Param("datamean")String datamean,
                                                 @Param("dataType")String dataType,
                                                 @Param("tableViewCode")String tableViewCode,
                                                 @Param("desenType")String desenType,
                                                 @Param("tableviewId")String tableviewId,
                                                 @Param("versionId")String versionId,
                                                 @Param("onSortColumn")String onSortColumn,
                                                 @Param("onOrderColumn")String onOrderColumn,
                                                 @Param("createTime")String createTime);
}
