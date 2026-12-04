package com.zhhr.entity;

import java.util.Date;

public class ZxTmDetailKey {
    private Integer sensitiveField;

    private Integer tmTable;

    private Date tmStartdate;

    private Date tmEnddate;

    private String appno;

    public Integer getSensitiveField() {
        return sensitiveField;
    }

    public void setSensitiveField(Integer sensitiveField) {
        this.sensitiveField = sensitiveField;
    }

    public Integer getTmTable() {
        return tmTable;
    }

    public void setTmTable(Integer tmTable) {
        this.tmTable = tmTable;
    }

    public Date getTmStartdate() {
        return tmStartdate;
    }

    public void setTmStartdate(Date tmStartdate) {
        this.tmStartdate = tmStartdate;
    }

    public Date getTmEnddate() {
        return tmEnddate;
    }

    public void setTmEnddate(Date tmEnddate) {
        this.tmEnddate = tmEnddate;
    }

    public String getAppno() {
        return appno;
    }

    public void setAppno(String appno) {
        this.appno = appno == null ? null : appno.trim();
    }
}