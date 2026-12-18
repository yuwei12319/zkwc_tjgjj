package com.zhhr.entity;

import java.io.Serializable;
import java.util.Date;
import java.util.List;
import java.util.Map;

public class TableTask implements Serializable {
    /**
	 * 
	 */
	private static final long serialVersionUID = 1L;

	private String tableId;

    private String tableNo;

    private String taskId;

    private String sourceId;
    
    //分区信息
    private Map<String,List<String>> partition;
    
    public Map<String, List<String>> getPartition() {
		return partition;
	}

	public void setPartition(Map<String, List<String>> partition) {
		this.partition = partition;
	}

	public String getExceptioninf() {
		return exceptioninf;
	}

	public void setExceptioninf(String exceptioninf) {
		this.exceptioninf = exceptioninf;
	}

	public String getTimeDiffent() {
		return timeDiffent;
	}

	public void setTimeDiffent(String timeDiffent) {
		this.timeDiffent = timeDiffent;
	}

	private String targetId;

    private String tableName;

    private String tableOwner;

    private String category;

    private String subcategory;

    private String targetTableOwner;

    private String targetTableName;

    private String createTargetTab;

    private String uniqueKey;

    private Long sourceCount;

    private Long targetCount;

    private Long storeSize;

    private Integer seqLevel;

    private Date startDate;

    private Date endDate;

    private Integer status;

    private Integer disableStatus;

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

    private String maskWay;

    private String synTag;

    private Integer executeCount;

    private String executeCondition;

    private Long splitNumber;

    private Long submitNumber;

    private Date lastAnalyzed;

    private String rebuildTarget;

    private Integer chunkCount;

    private String bussineType;

    private Integer threadCount;

    private String isResume;

    private String skipDirtyData;

    private String skipTmptab;

    private String isSysCount;

    private String tgtTmpTableSpace;

    private String dropTmp;

    private String tableHisId;

    private String createTableSql;
    private String exceptioninf;//错误信息
    private String timeDiffent;//执行时长	
    private Integer taskStatus;//主任务状态

    /** 应脱行数：取自源表数据量 SOURCE_COUNT，不映射数据库列 */
    private Long shouldCount;
    /** 已脱行数：取自目标表数据量 TARGET_COUNT，不映射数据库列 */
    private Long maskedCount;
    /** 失败行数：表任务状态为失败时按应脱减已脱推导，不映射数据库列 */
    private Long failedCount;

    public Long getShouldCount() {
        return shouldCount;
    }

    public void setShouldCount(Long shouldCount) {
        this.shouldCount = shouldCount;
    }

    public Long getMaskedCount() {
        return maskedCount;
    }

    public void setMaskedCount(Long maskedCount) {
        this.maskedCount = maskedCount;
    }

    public Long getFailedCount() {
        return failedCount;
    }

    public void setFailedCount(Long failedCount) {
        this.failedCount = failedCount;
    }

    public Integer getTaskStatus() {
		return taskStatus;
	}

	public void setTaskStatus(Integer taskStatus) {
		this.taskStatus = taskStatus;
	}

	public String getTableId() {
        return tableId;
    }

    public void setTableId(String tableId) {
        this.tableId = tableId == null ? null : tableId.trim();
    }

    public String getTableNo() {
        return tableNo;
    }

    public void setTableNo(String tableNo) {
        this.tableNo = tableNo == null ? null : tableNo.trim();
    }

    public String getTaskId() {
        return taskId;
    }

    public void setTaskId(String taskId) {
        this.taskId = taskId == null ? null : taskId.trim();
    }

    public String getSourceId() {
        return sourceId;
    }

    public void setSourceId(String sourceId) {
        this.sourceId = sourceId == null ? null : sourceId.trim();
    }

    public String getTargetId() {
        return targetId;
    }

    public void setTargetId(String targetId) {
        this.targetId = targetId == null ? null : targetId.trim();
    }

    public String getTableName() {
        return tableName;
    }

    public void setTableName(String tableName) {
        this.tableName = tableName == null ? null : tableName;
    }

    public String getTableOwner() {
        return tableOwner;
    }

    public void setTableOwner(String tableOwner) {
        this.tableOwner = tableOwner == null ? null : tableOwner;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category == null ? null : category.trim();
    }

    public String getSubcategory() {
        return subcategory;
    }

    public void setSubcategory(String subcategory) {
        this.subcategory = subcategory == null ? null : subcategory.trim();
    }

    public String getTargetTableOwner() {
        return targetTableOwner;
    }

    public void setTargetTableOwner(String targetTableOwner) {
        this.targetTableOwner = targetTableOwner == null ? null : targetTableOwner;
    }

    public String getTargetTableName() {
        return targetTableName;
    }

    public void setTargetTableName(String targetTableName) {
        this.targetTableName = targetTableName == null ? null : targetTableName;
    }

    public String getCreateTargetTab() {
        return createTargetTab;
    }

    public void setCreateTargetTab(String createTargetTab) {
        this.createTargetTab = createTargetTab == null ? null : createTargetTab.trim();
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

    public Integer getSeqLevel() {
        return seqLevel;
    }

    public void setSeqLevel(Integer seqLevel) {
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

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public Integer getDisableStatus() {
        return disableStatus;
    }

    public void setDisableStatus(Integer disableStatus) {
        this.disableStatus = disableStatus;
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

    public String getTablespace() {
        return tablespace;
    }

    public void setTablespace(String tablespace) {
        this.tablespace = tablespace == null ? null : tablespace.trim();
    }

    public String getMaskWay() {
        return maskWay;
    }

    public void setMaskWay(String maskWay) {
        this.maskWay = maskWay == null ? null : maskWay.trim();
    }

    public String getSynTag() {
        return synTag;
    }

    public void setSynTag(String synTag) {
        this.synTag = synTag == null ? null : synTag.trim();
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
        this.executeCondition = executeCondition == null ? null : executeCondition.trim();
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

    public Date getLastAnalyzed() {
        return lastAnalyzed;
    }

    public void setLastAnalyzed(Date lastAnalyzed) {
        this.lastAnalyzed = lastAnalyzed;
    }

    public String getRebuildTarget() {
        return rebuildTarget;
    }

    public void setRebuildTarget(String rebuildTarget) {
        this.rebuildTarget = rebuildTarget == null ? null : rebuildTarget.trim();
    }

    public Integer getChunkCount() {
        return chunkCount;
    }

    public void setChunkCount(Integer chunkCount) {
        this.chunkCount = chunkCount;
    }

    public String getBussineType() {
        return bussineType;
    }

    public void setBussineType(String bussineType) {
        this.bussineType = bussineType == null ? null : bussineType.trim();
    }

    public Integer getThreadCount() {
        return threadCount;
    }

    public void setThreadCount(Integer threadCount) {
        this.threadCount = threadCount;
    }

    public String getIsResume() {
        return isResume;
    }

    public void setIsResume(String isResume) {
        this.isResume = isResume == null ? null : isResume.trim();
    }

    public String getSkipDirtyData() {
        return skipDirtyData;
    }

    public void setSkipDirtyData(String skipDirtyData) {
        this.skipDirtyData = skipDirtyData == null ? null : skipDirtyData.trim();
    }

    public String getSkipTmptab() {
        return skipTmptab;
    }

    public void setSkipTmptab(String skipTmptab) {
        this.skipTmptab = skipTmptab == null ? null : skipTmptab.trim();
    }

    public String getIsSysCount() {
        return isSysCount;
    }

    public void setIsSysCount(String isSysCount) {
        this.isSysCount = isSysCount == null ? null : isSysCount.trim();
    }

    public String getTgtTmpTableSpace() {
        return tgtTmpTableSpace;
    }

    public void setTgtTmpTableSpace(String tgtTmpTableSpace) {
        this.tgtTmpTableSpace = tgtTmpTableSpace == null ? null : tgtTmpTableSpace.trim();
    }

    public String getDropTmp() {
        return dropTmp;
    }

    public void setDropTmp(String dropTmp) {
        this.dropTmp = dropTmp == null ? null : dropTmp.trim();
    }

    public String getTableHisId() {
        return tableHisId;
    }

    public void setTableHisId(String tableHisId) {
        this.tableHisId = tableHisId == null ? null : tableHisId.trim();
    }

    public String getCreateTableSql() {
        return createTableSql;
    }

    public void setCreateTableSql(String createTableSql) {
        this.createTableSql = createTableSql == null ? null : createTableSql.trim();
    }
}