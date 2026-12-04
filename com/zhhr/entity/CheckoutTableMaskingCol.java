package com.zhhr.entity;

import java.util.Date;

public class CheckoutTableMaskingCol {
    private String maskingColId;

    private String checkoutTableId;

    private String maskingColName;

    private Long checkoutCount;

    private Integer threadCount;

    private String dataCountCheckout;

    private String dataDistinctCheckout;

    private String dataContent;

    private Long sourceCount;

    private Long targetCount;

    private Long maskingColSourceCount;

    private Long maskingColTargetCount;

    private Long distinctColSourceCount;

    private Long distinctColTargetCount;

    private String retmessage;

    private String description;

    private Date lastUpdateDate;

    private String lastUpdatedBy;

    private Date creationDate;

    private String createdBy;

    private String attribute8;

    private String attribute7;

    private String attribute6;

    private String attribute5;

    private String attribute4;

    private String attribute3;

    private String attribute2;

    private String attribute1;

    private String attribute9;

    private String attribute10;
    private Long notMask;

    public String getMaskingColId() {
        return maskingColId;
    }

    public void setMaskingColId(String maskingColId) {
        this.maskingColId = maskingColId == null ? null : maskingColId.trim();
    }

    public String getCheckoutTableId() {
        return checkoutTableId;
    }

    public void setCheckoutTableId(String checkoutTableId) {
        this.checkoutTableId = checkoutTableId == null ? null : checkoutTableId.trim();
    }

    public String getMaskingColName() {
        return maskingColName;
    }

    public void setMaskingColName(String maskingColName) {
        this.maskingColName = maskingColName == null ? null : maskingColName.trim();
    }

    public Long getCheckoutCount() {
        return checkoutCount;
    }

    public void setCheckoutCount(Long checkoutCount) {
        this.checkoutCount = checkoutCount;
    }

    public Integer getThreadCount() {
        return threadCount;
    }

    public void setThreadCount(Integer threadCount) {
        this.threadCount = threadCount;
    }

    public String getDataCountCheckout() {
        return dataCountCheckout;
    }

    public void setDataCountCheckout(String dataCountCheckout) {
        this.dataCountCheckout = dataCountCheckout == null ? null : dataCountCheckout.trim();
    }

    public String getDataDistinctCheckout() {
        return dataDistinctCheckout;
    }

    public void setDataDistinctCheckout(String dataDistinctCheckout) {
        this.dataDistinctCheckout = dataDistinctCheckout == null ? null : dataDistinctCheckout.trim();
    }

    public String getDataContent() {
        return dataContent;
    }

    public void setDataContent(String dataContent) {
        this.dataContent = dataContent == null ? null : dataContent.trim();
    }

    public Long getSourceCount() {
        return sourceCount;
    }

    public void setSourceCount(Long sourceCount) {
        this.sourceCount = sourceCount;
    }

    public Long getTargetCount() {
        return targetCount;
    }

    public void setTargetCount(Long targetCount) {
        this.targetCount = targetCount;
    }

    public Long getMaskingColSourceCount() {
        return maskingColSourceCount;
    }

    public void setMaskingColSourceCount(Long maskingColSourceCount) {
        this.maskingColSourceCount = maskingColSourceCount;
    }

    public Long getMaskingColTargetCount() {
        return maskingColTargetCount;
    }

    public void setMaskingColTargetCount(Long maskingColTargetCount) {
        this.maskingColTargetCount = maskingColTargetCount;
    }

    public Long getDistinctColSourceCount() {
        return distinctColSourceCount;
    }

    public void setDistinctColSourceCount(Long distinctColSourceCount) {
        this.distinctColSourceCount = distinctColSourceCount;
    }

    public Long getDistinctColTargetCount() {
        return distinctColTargetCount;
    }

    public void setDistinctColTargetCount(Long distinctColTargetCount) {
        this.distinctColTargetCount = distinctColTargetCount;
    }

    public String getRetmessage() {
        return retmessage;
    }

    public void setRetmessage(String retmessage) {
        this.retmessage = retmessage == null ? null : retmessage.trim();
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description == null ? null : description.trim();
    }

    public Date getLastUpdateDate() {
        return lastUpdateDate;
    }

    public void setLastUpdateDate(Date lastUpdateDate) {
        this.lastUpdateDate = lastUpdateDate;
    }

    public String getLastUpdatedBy() {
        return lastUpdatedBy;
    }

    public void setLastUpdatedBy(String lastUpdatedBy) {
        this.lastUpdatedBy = lastUpdatedBy == null ? null : lastUpdatedBy.trim();
    }

    public Date getCreationDate() {
        return creationDate;
    }

    public void setCreationDate(Date creationDate) {
        this.creationDate = creationDate;
    }

    public String getCreatedBy() {
        return createdBy;
    }

    public void setCreatedBy(String createdBy) {
        this.createdBy = createdBy == null ? null : createdBy.trim();
    }

    public String getAttribute8() {
        return attribute8;
    }

    public void setAttribute8(String attribute8) {
        this.attribute8 = attribute8 == null ? null : attribute8.trim();
    }

    public String getAttribute7() {
        return attribute7;
    }

    public void setAttribute7(String attribute7) {
        this.attribute7 = attribute7 == null ? null : attribute7.trim();
    }

    public String getAttribute6() {
        return attribute6;
    }

    public void setAttribute6(String attribute6) {
        this.attribute6 = attribute6 == null ? null : attribute6.trim();
    }

    public String getAttribute5() {
        return attribute5;
    }

    public void setAttribute5(String attribute5) {
        this.attribute5 = attribute5 == null ? null : attribute5.trim();
    }

    public String getAttribute4() {
        return attribute4;
    }

    public void setAttribute4(String attribute4) {
        this.attribute4 = attribute4 == null ? null : attribute4.trim();
    }

    public String getAttribute3() {
        return attribute3;
    }

    public void setAttribute3(String attribute3) {
        this.attribute3 = attribute3 == null ? null : attribute3.trim();
    }

    public String getAttribute2() {
        return attribute2;
    }

    public void setAttribute2(String attribute2) {
        this.attribute2 = attribute2 == null ? null : attribute2.trim();
    }

    public String getAttribute1() {
        return attribute1;
    }

    public void setAttribute1(String attribute1) {
        this.attribute1 = attribute1 == null ? null : attribute1.trim();
    }

    public String getAttribute9() {
        return attribute9;
    }

    public void setAttribute9(String attribute9) {
        this.attribute9 = attribute9 == null ? null : attribute9.trim();
    }

    public String getAttribute10() {
        return attribute10;
    }

    public void setAttribute10(String attribute10) {
        this.attribute10 = attribute10 == null ? null : attribute10.trim();
    }

	public void setNotMask(Long notMask) {
		this.notMask = notMask;
	}

	public Long getNotMask() {
		return notMask;
	}
	
}