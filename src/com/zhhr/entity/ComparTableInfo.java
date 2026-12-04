package com.zhhr.entity;

import java.util.Date;

public class ComparTableInfo {
    private String id;

    private String taskId;

    private String sourceTableOwner;

    private String targetTableOwner;

    private String tableName;

    private String targetTableName;

    private String columnName;

    private String dataType;

    private Integer dataLength;

    private String targetColumnName;

    private String targetDataType;

    private Integer targetDataLength;

    private String pkFlag;

    private String uniqueIndexFlag;

    private String nullable;

    private String uniqueKey;

    private Long sourceCount;

    private Long targetCount;

    private Long storeSize;

    private Date startDate;

    private Date endDate;

    private Integer status;

    private String mainSubKey;

    private String identityInsertKey;

    private String partitionTable;

    private String retmessage;

    private String tablespace;

    private Date lastAnalyzed;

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

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id == null ? null : id.trim();
    }

    public String getTaskId() {
        return taskId;
    }

    public void setTaskId(String taskId) {
        this.taskId = taskId == null ? null : taskId.trim();
    }

    public String getSourceTableOwner() {
        return sourceTableOwner;
    }

    public void setSourceTableOwner(String sourceTableOwner) {
        this.sourceTableOwner = sourceTableOwner == null ? null : sourceTableOwner.trim();
    }

    public String getTargetTableOwner() {
        return targetTableOwner;
    }

    public void setTargetTableOwner(String targetTableOwner) {
        this.targetTableOwner = targetTableOwner == null ? null : targetTableOwner.trim();
    }

    public String getTableName() {
        return tableName;
    }

    public void setTableName(String tableName) {
        this.tableName = tableName == null ? null : tableName.trim();
    }

    public String getTargetTableName() {
        return targetTableName;
    }

    public void setTargetTableName(String targetTableName) {
        this.targetTableName = targetTableName == null ? null : targetTableName.trim();
    }

    public String getColumnName() {
        return columnName;
    }

    public void setColumnName(String columnName) {
        this.columnName = columnName == null ? null : columnName.trim();
    }

    public String getDataType() {
        return dataType;
    }

    public void setDataType(String dataType) {
        this.dataType = dataType == null ? null : dataType.trim();
    }

    public Integer getDataLength() {
        return dataLength;
    }

    public void setDataLength(Integer dataLength) {
        this.dataLength = dataLength;
    }

    public String getTargetColumnName() {
        return targetColumnName;
    }

    public void setTargetColumnName(String targetColumnName) {
        this.targetColumnName = targetColumnName == null ? null : targetColumnName.trim();
    }

    public String getTargetDataType() {
        return targetDataType;
    }

    public void setTargetDataType(String targetDataType) {
        this.targetDataType = targetDataType == null ? null : targetDataType.trim();
    }

    public Integer getTargetDataLength() {
        return targetDataLength;
    }

    public void setTargetDataLength(Integer targetDataLength) {
        this.targetDataLength = targetDataLength;
    }

    public String getPkFlag() {
        return pkFlag;
    }

    public void setPkFlag(String pkFlag) {
        this.pkFlag = pkFlag == null ? null : pkFlag.trim();
    }

    public String getUniqueIndexFlag() {
        return uniqueIndexFlag;
    }

    public void setUniqueIndexFlag(String uniqueIndexFlag) {
        this.uniqueIndexFlag = uniqueIndexFlag == null ? null : uniqueIndexFlag.trim();
    }

    public String getNullable() {
        return nullable;
    }

    public void setNullable(String nullable) {
        this.nullable = nullable == null ? null : nullable.trim();
    }

    public String getUniqueKey() {
        return uniqueKey;
    }

    public void setUniqueKey(String uniqueKey) {
        this.uniqueKey = uniqueKey == null ? null : uniqueKey.trim();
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

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public String getMainSubKey() {
        return mainSubKey;
    }

    public void setMainSubKey(String mainSubKey) {
        this.mainSubKey = mainSubKey == null ? null : mainSubKey.trim();
    }

    public String getIdentityInsertKey() {
        return identityInsertKey;
    }

    public void setIdentityInsertKey(String identityInsertKey) {
        this.identityInsertKey = identityInsertKey == null ? null : identityInsertKey.trim();
    }

    public String getPartitionTable() {
        return partitionTable;
    }

    public void setPartitionTable(String partitionTable) {
        this.partitionTable = partitionTable == null ? null : partitionTable.trim();
    }

    public String getRetmessage() {
        return retmessage;
    }

    public void setRetmessage(String retmessage) {
        this.retmessage = retmessage == null ? null : retmessage.trim();
    }

    public String getTablespace() {
        return tablespace;
    }

    public void setTablespace(String tablespace) {
        this.tablespace = tablespace == null ? null : tablespace.trim();
    }

    public Date getLastAnalyzed() {
        return lastAnalyzed;
    }

    public void setLastAnalyzed(Date lastAnalyzed) {
        this.lastAnalyzed = lastAnalyzed;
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
}