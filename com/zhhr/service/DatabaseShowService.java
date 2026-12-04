package com.zhhr.service;

import com.github.pagehelper.PageInfo;
import com.zhhr.entity.FirstDatabaseShow;
import com.zhhr.entity.SecondDatabaseShow;
import com.zhhr.entity.ThirdDatabaseShow;
import com.zhhr.vo.FirstDatabaseShowBean;
import com.zhhr.vo.SecondDatabaseShowBean;
import com.zhhr.vo.TaskBean;

public interface DatabaseShowService {

    public PageInfo<FirstDatabaseShowBean> getFirstDatabasePage(String versionNum,String versionDesc,String versionTime,String createTime, String systemName, String systemCode, String systemParentName, String systemParentCode, String department, String systemGroupName, String systemOfficeName,String onSortColumn,String onOrderColumn) ;

    public PageInfo<SecondDatabaseShowBean> getSecondDatabasePage(String databaseCode, String databaseName, String systemCode, String tableviewName, String tableviewCode, String tableviewdataMean, String tableviewAnnotation, String tableDesc ,String systemId, String onSortColumn, String onOrderColumn) ;

    public PageInfo<ThirdDatabaseShow> getThirdDatabasePage(String columnName,String columnCode,String datamean,String dataType,String tableViewCode,String desenType,String tableviewId,String versionId,String onSortColumn,String onOrderColumn,String createTime) ;

    public String getBySystemId(String systemId);
}
