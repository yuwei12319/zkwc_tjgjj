package com.zhhr.entity;

import java.util.List;

public class MetaBoby {
  //  "acceptId":"本次需求的唯一ID" ,//这个需要每次推送都携带
  //          "columnList": [{
private String acceptId;
private List<MetaColumnInfo> columnList;

    public String getAcceptId() {
        return acceptId;
    }

    public void setAcceptId(String acceptId) {
        this.acceptId = acceptId;
    }

    public List<MetaColumnInfo> getColumnList() {
        return columnList;
    }

    public void setColumnList(List<MetaColumnInfo> columnList) {
        this.columnList = columnList;
    }
}
