package com.zhhr.vo;

public class DataBaseExportResultsBean {
    private String systemCode; //系统英文名

    private String databaseCode; //库名

    private String tableviewCode;//表名

    private String columnCode;//列名

    private String desenType;//涉敏类型

    public String getSystemCode() {
        return systemCode;
    }

    public void setSystemCode(String systemCode) {
        this.systemCode = systemCode;
    }

    public String getDatabaseCode() {
        return databaseCode;
    }

    public void setDatabaseCode(String databaseCode) {
        this.databaseCode = databaseCode;
    }

    public String getTableviewCode() { return tableviewCode; }

    public void setTableviewCode(String tableviewCode) { this.tableviewCode = tableviewCode; }

    public String getColumnCode() {
        return columnCode;
    }

    public void setColumnCode(String columnCode) {
        this.columnCode = columnCode;
    }

    public String getDesenType() {
        return desenType;
    }

    public void setDesenType(String desenType) {
        this.desenType = desenType;
    }
}
