package com.zhhr.entity;

import java.io.Serializable;

public class MetaColumnInfo implements Serializable {
    private String systemId;//“系统ID”,
    private String systemCode;//系统英文名
    private String schemaId;//库ID”
    private String schemaCode;//库名
    private String tableId;//表ID
    private String tableCode;//表英文名
    private String columnId;//字段ID
    private String columnCode;//字段英文名
    private String columnName;//字段中文名
    private String desenType;//涉敏类型

    public String getSystemId() {
        return systemId;
    }

    public void setSystemId(String systemId) {
        this.systemId = systemId;
    }

    public String getSystemCode() {
        return systemCode;
    }

    public void setSystemCode(String systemCode) {
        this.systemCode = systemCode;
    }

    public String getSchemaId() {
        return schemaId;
    }

    public void setSchemaId(String schemaId) {
        this.schemaId = schemaId;
    }

    public String getSchemaCode() {
        return schemaCode;
    }

    public void setSchemaCode(String schemaCode) {
        this.schemaCode = schemaCode;
    }

    public String getTableId() {
        return tableId;
    }

    public void setTableId(String tableId) {
        this.tableId = tableId;
    }

    public String getTableCode() {
        return tableCode;
    }

    public void setTableCode(String tableCode) {
        this.tableCode = tableCode;
    }

    public String getColumnId() {
        return columnId;
    }

    public void setColumnId(String columnId) {
        this.columnId = columnId;
    }

    public String getColumnCode() {
        return columnCode;
    }

    public void setColumnCode(String columnCode) {
        this.columnCode = columnCode;
    }

    public String getColumnName() {
        return columnName;
    }

    public void setColumnName(String columnName) {
        this.columnName = columnName;
    }

    public String getDesenType() {
        return desenType;
    }

    public void setDesenType(String desenType) {
        this.desenType = desenType;
    }
}
