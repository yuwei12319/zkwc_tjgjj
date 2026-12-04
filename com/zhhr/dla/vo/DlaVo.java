package com.zhhr.dla.vo;

import java.util.List;

public class DlaVo {
    //数据库名
    private String dataBase;
    //表名
    private String tableName;
    //表备注
    private String tabelRemark;
    //字段集合
    List<FieldVo> fieldVoList;

    public String getDataBase() {
        return dataBase;
    }

    public void setDataBase(String dataBase) {
        this.dataBase = dataBase;
    }

    public String getTableName() {
        return tableName;
    }

    public void setTableName(String tableName) {
        this.tableName = tableName;
    }

    public String getTabelRemark() {
        return tabelRemark;
    }

    public void setTabelRemark(String tabelRemark) {
        this.tabelRemark = tabelRemark;
    }

    public List<FieldVo> getFieldVoList() {
        return fieldVoList;
    }

    public void setFieldVoList(List<FieldVo> fieldVoList) {
        this.fieldVoList = fieldVoList;
    }
}






























































