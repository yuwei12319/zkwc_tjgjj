package com.zhhr.dla.excel.checkDSD;

public class ColumeInfo {
    //导数单编号
    private String dsdCode;
    //系统三位简称
    private String sysName;
    //表所有者
    private String ownerName;
    //表名
    private String tableName;
    //字段名称
    private String colName;
    //脱敏类型
    private String tuominType;

    public String getDsdCode() {
        return dsdCode;
    }

    public void setDsdCode(String dsdCode) {
        this.dsdCode = dsdCode;
    }

    public String getSysName() {
        return sysName;
    }

    public void setSysName(String sysName) {
        this.sysName = sysName;
    }

    public String getOwnerName() {
        return ownerName;
    }

    public void setOwnerName(String ownerName) {
        this.ownerName = ownerName;
    }

    public String getTableName() {
        return tableName;
    }

    public void setTableName(String tableName) {
        this.tableName = tableName;
    }

    public String getColName() {
        return colName;
    }

    public void setColName(String colName) {
        this.colName = colName;
    }

    public String getTuominType() {
        return tuominType;
    }

    public void setTuominType(String tuominType) {
        this.tuominType = tuominType;
    }
}
