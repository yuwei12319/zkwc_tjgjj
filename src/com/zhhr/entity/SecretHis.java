package com.zhhr.entity;

import java.util.Date;

public class SecretHis {
    private String secretHisId;

    private String secretKey;

    private Date createDate;

    private Date lastUpdateDate;

    private String createdBy;

    private String lastUpdatedBy;

    private String arithmeticKey;

    public String getSecretHisId() {
        return secretHisId;
    }

    public void setSecretHisId(String secretHisId) {
        this.secretHisId = secretHisId == null ? null : secretHisId.trim();
    }

    public String getSecretKey() {
        return secretKey;
    }

    public void setSecretKey(String secretKey) {
        this.secretKey = secretKey == null ? null : secretKey.trim();
    }

    public Date getCreateDate() {
        return createDate;
    }

    public void setCreateDate(Date createDate) {
        this.createDate = createDate;
    }

    public Date getLastUpdateDate() {
        return lastUpdateDate;
    }

    public void setLastUpdateDate(Date lastUpdateDate) {
        this.lastUpdateDate = lastUpdateDate;
    }

    public String getCreatedBy() {
        return createdBy;
    }

    public void setCreatedBy(String createdBy) {
        this.createdBy = createdBy == null ? null : createdBy.trim();
    }

    public String getLastUpdatedBy() {
        return lastUpdatedBy;
    }

    public void setLastUpdatedBy(String lastUpdatedBy) {
        this.lastUpdatedBy = lastUpdatedBy == null ? null : lastUpdatedBy.trim();
    }

    public String getArithmeticKey() {
        return arithmeticKey;
    }

    public void setArithmeticKey(String arithmeticKey) {
        this.arithmeticKey = arithmeticKey == null ? null : arithmeticKey.trim();
    }
}