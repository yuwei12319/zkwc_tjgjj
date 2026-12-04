package com.zhhr.entity;

import java.util.Date;

public class Sequences {
    private String tableName;

    private Long seqStartVal;

    private Integer seqIncrementVal;

    private Long seqCurrVal;

    private Long seqNextVal;

    private Long seqMaxVal;

    private Long seqCycle;

    private String createdBy;

    private Date creationDate;

    private String lastUpdatedBy;

    private Date lastUpdateDate;

    private String attribute1;

    private String attribute2;

    private String attribute3;

    private String attribute4;

    private String attribute5;

    public String getTableName() {
        return tableName;
    }

    public void setTableName(String tableName) {
        this.tableName = tableName == null ? null : tableName.trim();
    }

    public Long getSeqStartVal() {
        return seqStartVal;
    }

    public void setSeqStartVal(Long seqStartVal) {
        this.seqStartVal = seqStartVal;
    }

    public Integer getSeqIncrementVal() {
        return seqIncrementVal;
    }

    public void setSeqIncrementVal(Integer seqIncrementVal) {
        this.seqIncrementVal = seqIncrementVal;
    }

    public Long getSeqCurrVal() {
        return seqCurrVal;
    }

    public void setSeqCurrVal(Long seqCurrVal) {
        this.seqCurrVal = seqCurrVal;
    }

    public Long getSeqNextVal() {
        return seqNextVal;
    }

    public void setSeqNextVal(Long seqNextVal) {
        this.seqNextVal = seqNextVal;
    }

    public Long getSeqMaxVal() {
        return seqMaxVal;
    }

    public void setSeqMaxVal(Long seqMaxVal) {
        this.seqMaxVal = seqMaxVal;
    }

    public Long getSeqCycle() {
        return seqCycle;
    }

    public void setSeqCycle(Long seqCycle) {
        this.seqCycle = seqCycle;
    }

    public String getCreatedBy() {
        return createdBy;
    }

    public void setCreatedBy(String createdBy) {
        this.createdBy = createdBy == null ? null : createdBy.trim();
    }

    public Date getCreationDate() {
        return creationDate;
    }

    public void setCreationDate(Date creationDate) {
        this.creationDate = creationDate;
    }

    public String getLastUpdatedBy() {
        return lastUpdatedBy;
    }

    public void setLastUpdatedBy(String lastUpdatedBy) {
        this.lastUpdatedBy = lastUpdatedBy == null ? null : lastUpdatedBy.trim();
    }

    public Date getLastUpdateDate() {
        return lastUpdateDate;
    }

    public void setLastUpdateDate(Date lastUpdateDate) {
        this.lastUpdateDate = lastUpdateDate;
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

    public String getAttribute5() {
        return attribute5;
    }

    public void setAttribute5(String attribute5) {
        this.attribute5 = attribute5 == null ? null : attribute5.trim();
    }
}