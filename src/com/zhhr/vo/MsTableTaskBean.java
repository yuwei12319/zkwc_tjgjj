package com.zhhr.vo;

import java.util.Date;

import org.springframework.format.annotation.DateTimeFormat;

public class MsTableTaskBean {

    private String tableId;

    private String tableNo;

    private String taskId;

    private String sourceId;

    private String targetId;

    private String tableName;

    private String tableOwner;

    private String category;

    private String subcategory;

    private String targetTableOwner;

    private String targetTableName;

    private String partitioned;

    private String uniqueKey;

    private Long sourceCount;

    private Long targetCount;

    private Long storeSize;

    private String seqLevel;

	@DateTimeFormat(pattern ="yyyy-MM-dd")
	
	private Date startDate;
	
	@DateTimeFormat(pattern ="yyyy-MM-dd")
	
	private Date endDate;

    private String status;

    private String mainSubKey;

    private String identityInsertKey;

    private String partitionTable;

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

    private String tablespace;

    private String synTag;

    private Integer executeCount;

    private String executeCondition;

    private Long splitNumber;

    private Long submitNumber;

    private String createTableSql;
    
    private String disableStatus;
    
    private String bussineType;
    
    private String maskWay;

    
	public String getBussineType() {
		return bussineType;
	}

	public void setBussineType(String bussineType) {
		this.bussineType = bussineType;
	}

	public String getMaskWay() {
		return maskWay;
	}

	public void setMaskWay(String maskWay) {
		this.maskWay = maskWay;
	}

	public String getDisableStatus() {
		return disableStatus;
	}

	public void setDisableStatus(String disableStatus) {
		this.disableStatus = disableStatus;
	}

	public String getTableId() {
		return tableId;
	}

	public void setTableId(String tableId) {
		this.tableId = tableId;
	}

	public String getTableNo() {
		return tableNo;
	}

	public void setTableNo(String tableNo) {
		this.tableNo = tableNo;
	}

	public String getTaskId() {
		return taskId;
	}

	public void setTaskId(String taskId) {
		this.taskId = taskId;
	}

	public String getSourceId() {
		return sourceId;
	}

	public void setSourceId(String sourceId) {
		this.sourceId = sourceId;
	}

	public String getTargetId() {
		return targetId;
	}

	public void setTargetId(String targetId) {
		this.targetId = targetId;
	}

	public String getTableName() {
		return tableName;
	}

	public void setTableName(String tableName) {
		this.tableName = tableName;
	}

	public String getTableOwner() {
		return tableOwner;
	}

	public void setTableOwner(String tableOwner) {
		this.tableOwner = tableOwner;
	}

	public String getCategory() {
		return category;
	}

	public void setCategory(String category) {
		this.category = category;
	}

	public String getSubcategory() {
		return subcategory;
	}

	public void setSubcategory(String subcategory) {
		this.subcategory = subcategory;
	}

	public String getTargetTableOwner() {
		return targetTableOwner;
	}

	public void setTargetTableOwner(String targetTableOwner) {
		this.targetTableOwner = targetTableOwner;
	}

	public String getTargetTableName() {
		return targetTableName;
	}

	public void setTargetTableName(String targetTableName) {
		this.targetTableName = targetTableName;
	}

	public String getPartitioned() {
		return partitioned;
	}

	public void setPartitioned(String partitioned) {
		this.partitioned = partitioned;
	}

	public String getUniqueKey() {
		return uniqueKey;
	}

	public void setUniqueKey(String uniqueKey) {
		this.uniqueKey = uniqueKey;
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

	public Long getStoreSize() {
		return storeSize;
	}

	public void setStoreSize(Long storeSize) {
		this.storeSize = storeSize;
	}

	public String getSeqLevel() {
		return seqLevel;
	}

	public void setSeqLevel(String seqLevel) {
		this.seqLevel = seqLevel;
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

	public String getStatus() {
		return status;
	}

	public void setStatus(String status) {
		this.status = status;
	}

	public String getMainSubKey() {
		return mainSubKey;
	}

	public void setMainSubKey(String mainSubKey) {
		this.mainSubKey = mainSubKey;
	}

	public String getIdentityInsertKey() {
		return identityInsertKey;
	}

	public void setIdentityInsertKey(String identityInsertKey) {
		this.identityInsertKey = identityInsertKey;
	}

	public String getPartitionTable() {
		return partitionTable;
	}

	public void setPartitionTable(String partitionTable) {
		this.partitionTable = partitionTable;
	}

	public String getRetmessage() {
		return retmessage;
	}

	public void setRetmessage(String retmessage) {
		this.retmessage = retmessage;
	}

	public String getDescription() {
		return description;
	}

	public void setDescription(String description) {
		this.description = description;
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
		this.lastUpdatedBy = lastUpdatedBy;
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
		this.createdBy = createdBy;
	}

	public String getAttribute8() {
		return attribute8;
	}

	public void setAttribute8(String attribute8) {
		this.attribute8 = attribute8;
	}

	public String getAttribute7() {
		return attribute7;
	}

	public void setAttribute7(String attribute7) {
		this.attribute7 = attribute7;
	}

	public String getAttribute6() {
		return attribute6;
	}

	public void setAttribute6(String attribute6) {
		this.attribute6 = attribute6;
	}

	public String getAttribute5() {
		return attribute5;
	}

	public void setAttribute5(String attribute5) {
		this.attribute5 = attribute5;
	}

	public String getAttribute4() {
		return attribute4;
	}

	public void setAttribute4(String attribute4) {
		this.attribute4 = attribute4;
	}

	public String getAttribute3() {
		return attribute3;
	}

	public void setAttribute3(String attribute3) {
		this.attribute3 = attribute3;
	}

	public String getAttribute2() {
		return attribute2;
	}

	public void setAttribute2(String attribute2) {
		this.attribute2 = attribute2;
	}

	public String getAttribute1() {
		return attribute1;
	}

	public void setAttribute1(String attribute1) {
		this.attribute1 = attribute1;
	}

	public String getAttribute9() {
		return attribute9;
	}

	public void setAttribute9(String attribute9) {
		this.attribute9 = attribute9;
	}

	public String getAttribute10() {
		return attribute10;
	}

	public void setAttribute10(String attribute10) {
		this.attribute10 = attribute10;
	}

	public String getTablespace() {
		return tablespace;
	}

	public void setTablespace(String tablespace) {
		this.tablespace = tablespace;
	}

	public String getSynTag() {
		return synTag;
	}

	public void setSynTag(String synTag) {
		this.synTag = synTag;
	}

	public Integer getExecuteCount() {
		return executeCount;
	}

	public void setExecuteCount(Integer executeCount) {
		this.executeCount = executeCount;
	}

	public String getExecuteCondition() {
		return executeCondition;
	}

	public void setExecuteCondition(String executeCondition) {
		this.executeCondition = executeCondition;
	}

	public Long getSplitNumber() {
		return splitNumber;
	}

	public void setSplitNumber(Long splitNumber) {
		this.splitNumber = splitNumber;
	}

	public Long getSubmitNumber() {
		return submitNumber;
	}

	public void setSubmitNumber(Long submitNumber) {
		this.submitNumber = submitNumber;
	}

	public String getCreateTableSql() {
		return createTableSql;
	}

	public void setCreateTableSql(String createTableSql) {
		this.createTableSql = createTableSql;
	}

}
