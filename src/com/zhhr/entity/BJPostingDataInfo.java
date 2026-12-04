package com.zhhr.entity;

import java.io.Serializable;
import java.util.List;


public class BJPostingDataInfo implements Serializable {

    //    系统信息列表
    private List<TPushSystemlistTmp> systemList;
    //    数据库信息列表
    private List<TPushDatabaselistTmp> databaseList;
    //    表视图信息列表
    private List<TPushTableviewlistTmp> tableViewList;
    //    字段信息列表
    private List<TPushColumnlistTmp> columnList;
    //    系统开发负责人信息列表
    private List<TPushManagerlistTmp> ManagerList;
    //    索引信息列表
    private List<TPushIndexlistTmp> indexList;
    //    主题域信息列表
    private List<TPushSubjectarealistTmp> subjectAreaList;
    //    字典组信息列表
    private List<TPushDictgrouplistTmp> dictGroupList;
    //    字典组详情信息列表
    private List<TPushDictgroupitemlistTmp> dictGroupItemList;
    //    依赖关系信息列表
    private List<TPushDependencylistTmp> dependencyList;
    //    版本信息列表
    private List<TPushVersionlistTmp> versionList;;

    //    代表本次握手需要推送的数据推送完毕，内容为版本ID
    private String[] overFlag;

    public List<TPushSystemlistTmp> getSystemList() {
        return systemList;
    }

    public void setSystemList(List<TPushSystemlistTmp> systemList) {
        this.systemList = systemList;
    }

    public List<TPushDatabaselistTmp> getDatabaseList() {
        return databaseList;
    }

    public void setDatabaseList(List<TPushDatabaselistTmp> databaseList) {
        this.databaseList = databaseList;
    }

    public List<TPushManagerlistTmp> getManagerList() {
        return ManagerList;
    }

    public void setManagerList(List<TPushManagerlistTmp> managerList) {
        ManagerList = managerList;
    }

    public List<TPushIndexlistTmp> getIndexList() {
        return indexList;
    }

    public void setIndexList(List<TPushIndexlistTmp> indexList) {
        this.indexList = indexList;
    }

    public List<TPushSubjectarealistTmp> getSubjectAreaList() {
        return subjectAreaList;
    }

    public void setSubjectAreaList(List<TPushSubjectarealistTmp> subjectAreaList) {
        this.subjectAreaList = subjectAreaList;
    }

    public List<TPushDictgrouplistTmp> getDictGroupList() {
        return dictGroupList;
    }

    public void setDictGroupList(List<TPushDictgrouplistTmp> dictGroupList) {
        this.dictGroupList = dictGroupList;
    }

    public List<TPushDictgroupitemlistTmp> getDictGroupItemList() {
        return dictGroupItemList;
    }

    public void setDictGroupItemList(List<TPushDictgroupitemlistTmp> dictGroupItemList) {
        this.dictGroupItemList = dictGroupItemList;
    }

    public List<TPushDependencylistTmp> getDependencyList() {
        return dependencyList;
    }

    public void setDependencyList(List<TPushDependencylistTmp> dependencyList) {
        this.dependencyList = dependencyList;
    }

    public List<TPushVersionlistTmp> getVersionList() {
        return versionList;
    }

    public void setVersionList(List<TPushVersionlistTmp> versionList) {
        this.versionList = versionList;
    }

    public List<TPushColumnlistTmp> getColumnList() {
        return columnList;
    }

    public void setColumnList(List<TPushColumnlistTmp> columnList) {
        this.columnList = columnList;
    }

    public List<TPushTableviewlistTmp> getTableViewList() {
        return tableViewList;
    }

    public void setTableViewList(List<TPushTableviewlistTmp> tableViewList) {
        this.tableViewList = tableViewList;
    }

    public String[] getOverFlag() {
        return overFlag;
    }

    public void setOverFlag(String[] overFlag) {
        this.overFlag = overFlag;
    }
}
