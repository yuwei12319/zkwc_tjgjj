package com.zhhr.entity;

import java.util.Date;

public class CheckoutTable {
    private String checkoutTableId;

    private String checkoutTaskId;

    private String sourceOwner;

    private String targetOwner;

    private String tableName;

    private Integer status;

    private Integer threadCount;

    private String dataCountCheckout;

    private String dataDistinctCheckout;

    private String dataContent;

    private Long checkoutCount;

    private Long sourceCount;

    private Long targetCount;

    private Date startDate;

    private Date endDate;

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
    
    private String uniqueColName;

    public String getCheckoutTableId() {
        return checkoutTableId;
    }

    public void setCheckoutTableId(String checkoutTableId) {
        this.checkoutTableId = checkoutTableId == null ? null : checkoutTableId.trim();
    }

    public String getCheckoutTaskId() {
        return checkoutTaskId;
    }

    public void setCheckoutTaskId(String checkoutTaskId) {
        this.checkoutTaskId = checkoutTaskId == null ? null : checkoutTaskId.trim();
    }

    public String getSourceOwner() {
        return sourceOwner;
    }

    public void setSourceOwner(String sourceOwner) {
        this.sourceOwner = sourceOwner == null ? null : sourceOwner.trim();
    }

    public String getTargetOwner() {
        return targetOwner;
    }

    public void setTargetOwner(String targetOwner) {
        this.targetOwner = targetOwner == null ? null : targetOwner.trim();
    }

    public String getTableName() {
        return tableName;
    }

    public void setTableName(String tableName) {
        this.tableName = tableName == null ? null : tableName.trim();
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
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

    public Long getCheckoutCount() {
        return checkoutCount;
    }

    public void setCheckoutCount(Long checkoutCount) {
        this.checkoutCount = checkoutCount;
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

    public Date getStartDate() {
        return startDate;
    }

    public void setStartDate(Date startDate) {
        this.startDate = startDate;
    }

    public Date getEndDate() {
        return endDate;
    }

    public void setEndDate(Date endDate) {
        this.endDate = endDate;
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

	public void setUniqueColName(String uniqueColName) {
		this.uniqueColName = uniqueColName;
	}

	public String getUniqueColName() {
		return uniqueColName;
	}
	

	@Override
	public int hashCode() {
		final int prime = 31;
		int result = 1;
		result = prime * result
				+ ((checkoutTaskId == null) ? 0 : checkoutTaskId.hashCode());
		result = prime * result
				+ ((sourceOwner == null) ? 0 : sourceOwner.hashCode());
		result = prime * result
				+ ((tableName == null) ? 0 : tableName.hashCode());
		result = prime * result
				+ ((targetOwner == null) ? 0 : targetOwner.hashCode());
		return result;
	}

	@Override
	public boolean equals(Object obj) {
		if (this == obj)
			return true;
		if (obj == null)
			return false;
		if (getClass() != obj.getClass())
			return false;
		CheckoutTable other = (CheckoutTable) obj;
		if (checkoutTaskId == null) {
			if (other.checkoutTaskId != null)
				return false;
		} else if (!checkoutTaskId.equals(other.checkoutTaskId))
			return false;
		if (sourceOwner == null) {
			if (other.sourceOwner != null)
				return false;
		} else if (!sourceOwner.equals(other.sourceOwner))
			return false;
		if (tableName == null) {
			if (other.tableName != null)
				return false;
		} else if (!tableName.equals(other.tableName))
			return false;
		if (targetOwner == null) {
			if (other.targetOwner != null)
				return false;
		} else if (!targetOwner.equals(other.targetOwner))
			return false;
		return true;
	}
    
}