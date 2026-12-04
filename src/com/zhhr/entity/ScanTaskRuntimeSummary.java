package com.zhhr.entity;

import java.util.Date;

public class ScanTaskRuntimeSummary {
    private String mediaType;

    private String dataBase;

    private String sourceName;

    private Integer countTable;

    private Integer countElement;

    private Integer sumCol;

    private Integer countMore15minute;

    private Integer countScanTask;

    private Double more15Rate;

    private Date lastUpdateDate;

    private String description;

    private String status;

    private String attribute1;

    private String attribute2;

    private String attribute3;

    private String attribute4;

    private Integer attribute5;

    private Integer attribute6;

    private Integer attribute7;

    private Integer attribute8;

    private Integer attribute9;

    private Integer attribute10;

    public String getMediaType() {
        return mediaType;
    }

    public void setMediaType(String mediaType) {
        this.mediaType = mediaType == null ? null : mediaType.trim();
    }

    public String getDataBase() {
        return dataBase;
    }

    public void setDataBase(String dataBase) {
        this.dataBase = dataBase == null ? null : dataBase.trim();
    }

    public String getSourceName() {
        return sourceName;
    }

    public void setSourceName(String sourceName) {
        this.sourceName = sourceName == null ? null : sourceName.trim();
    }

    public Integer getCountTable() {
        return countTable;
    }

    public void setCountTable(Integer countTable) {
        this.countTable = countTable;
    }

    public Integer getCountElement() {
        return countElement;
    }

    public void setCountElement(Integer countElement) {
        this.countElement = countElement;
    }

    public Integer getSumCol() {
        return sumCol;
    }

    public void setSumCol(Integer sumCol) {
        this.sumCol = sumCol;
    }

    public Integer getCountMore15minute() {
        return countMore15minute;
    }

    public void setCountMore15minute(Integer countMore15minute) {
        this.countMore15minute = countMore15minute;
    }

    public Integer getCountScanTask() {
        return countScanTask;
    }

    public void setCountScanTask(Integer countScanTask) {
        this.countScanTask = countScanTask;
    }

    public Double getMore15Rate() {
        return more15Rate;
    }

    public void setMore15Rate(Double more15Rate) {
        this.more15Rate = more15Rate;
    }

    public Date getLastUpdateDate() {
        return lastUpdateDate;
    }

    public void setLastUpdateDate(Date lastUpdateDate) {
        this.lastUpdateDate = lastUpdateDate;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description == null ? null : description.trim();
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status == null ? null : status.trim();
    }

    public String getAttribute1() {
        return attribute1;
    }

    public void setAttribute1(String attribute1) {
        this.attribute1 = attribute1 == null ? null : attribute1.trim();
    }

    public String getAttribute2() {
        return attribute2;
    }

    public void setAttribute2(String attribute2) {
        this.attribute2 = attribute2 == null ? null : attribute2.trim();
    }

    public String getAttribute3() {
        return attribute3;
    }

    public void setAttribute3(String attribute3) {
        this.attribute3 = attribute3 == null ? null : attribute3.trim();
    }

    public String getAttribute4() {
        return attribute4;
    }

    public void setAttribute4(String attribute4) {
        this.attribute4 = attribute4 == null ? null : attribute4.trim();
    }

    public Integer getAttribute5() {
        return attribute5;
    }

    public void setAttribute5(Integer attribute5) {
        this.attribute5 = attribute5;
    }

    public Integer getAttribute6() {
        return attribute6;
    }

    public void setAttribute6(Integer attribute6) {
        this.attribute6 = attribute6;
    }

    public Integer getAttribute7() {
        return attribute7;
    }

    public void setAttribute7(Integer attribute7) {
        this.attribute7 = attribute7;
    }

    public Integer getAttribute8() {
        return attribute8;
    }

    public void setAttribute8(Integer attribute8) {
        this.attribute8 = attribute8;
    }

    public Integer getAttribute9() {
        return attribute9;
    }

    public void setAttribute9(Integer attribute9) {
        this.attribute9 = attribute9;
    }

    public Integer getAttribute10() {
        return attribute10;
    }

    public void setAttribute10(Integer attribute10) {
        this.attribute10 = attribute10;
    }
}