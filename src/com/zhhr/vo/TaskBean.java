package com.zhhr.vo;

import java.util.Date;

public class TaskBean {

    private String id;

    private String taskNo;

    private String taskName;

    private String taskType;

    private String sourceId;

    private String targetId;

    private String scanTaskId;

    private String templateId;

    private String threadCount;

    private String truncatetgtdata;

    private String executeType;

	private String executeWay;

    private Date startDate;

    private Date endDate;

    private Date nextTimeExecuteDate;
    
    private Integer status;

    private Integer sumTotal;

    private Integer completeTotal;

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

    private String dropTmp;
    
    private String sourceName;
    
    private String targetName;
    
    private String timeDiffent;
    
    private String pretreatmentLock;
    
    private String rebuildTarget;
    
    private String dataBase;
    
    private String isSysCount;
    
    private String skipDirtyData;
    
    private String skipTmptab;
    
    private String tgtTmpTableSpace;
    //审核状态
    private String shenheStatus;
    
    //源类型
    private String sourceType;

    public String getScanTaskName() {
        return scanTaskName;
    }

    public void setScanTaskName(String scanTaskName) {
        this.scanTaskName = scanTaskName;
    }

    //目标类型
    private String targetType;
    //IP
    private String executeCondition;

    private String scanTaskName;

    private String statusBranch;

    private String taskTypeBranch;
    
    
    public String getExecuteCondition() {
		return executeCondition;
	}

	public void setExecuteCondition(String executeCondition) {
		this.executeCondition = executeCondition;
	}

	public String getSourceType() {
		return sourceType;
	}

	public void setSourceType(String sourceType) {
		this.sourceType = sourceType;
	}

	public String getTargetType() {
		return targetType;
	}

	public void setTargetType(String targetType) {
		this.targetType = targetType;
	}

	public String getShenheStatus() {
		return shenheStatus;
	}

	public void setShenheStatus(String shenheStatus) {
		this.shenheStatus = shenheStatus;
	}

	public String getTgtTmpTableSpace() {
		return tgtTmpTableSpace;
	}

	public void setTgtTmpTableSpace(String tgtTmpTableSpace) {
		this.tgtTmpTableSpace = tgtTmpTableSpace;
	}

	public String getIsSysCount() {
		return isSysCount;
	}

	public void setIsSysCount(String isSysCount) {
		this.isSysCount = isSysCount;
	}

	public String getSkipDirtyData() {
		return skipDirtyData;
	}

	public void setSkipDirtyData(String skipDirtyData) {
		this.skipDirtyData = skipDirtyData;
	}

	public String getSkipTmptab() {
		return skipTmptab;
	}

	public void setSkipTmptab(String skipTmptab) {
		this.skipTmptab = skipTmptab;
	}


    public String getDataBase() {
		return dataBase;
	}

	public void setDataBase(String dataBase) {
		this.dataBase = dataBase;
	}

	public String getRebuildTarget() {
		return rebuildTarget;
	}

	public void setRebuildTarget(String rebuildTarget) {
		this.rebuildTarget = rebuildTarget;
	}

	public String getThreadCount() {
		return threadCount;
	}

	public void setThreadCount(String threadCount) {
		this.threadCount = threadCount;
	}

	public String getTruncatetgtdata() {
		return truncatetgtdata;
	}

	public void setTruncatetgtdata(String truncatetgtdata) {
		this.truncatetgtdata = truncatetgtdata;
	}

	public String getExecuteType() {
		return executeType;
	}

	public void setExecuteType(String executeType) {
		this.executeType = executeType;
	}

	public String getExecuteWay() {
		return executeWay;
	}

	public void setExecuteWay(String executeWay) {
		this.executeWay = executeWay;
	}    
    public String getTimeDiffent() {
		return timeDiffent;
	}

	public void setTimeDiffent(String timeDiffent) {
		this.timeDiffent = timeDiffent;
	}

	public String getSourceName() {
		return sourceName;
	}

	public void setSourceName(String sourceName) {
		this.sourceName = sourceName;
	}

	public String getTargetName() {
		return targetName;
	}

	public void setTargetName(String targetName) {
		this.targetName = targetName;
	}

	public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id == null ? null : id.trim();
    }

    public String getTaskNo() {
        return taskNo;
    }

    public void setTaskNo(String taskNo) {
        this.taskNo = taskNo == null ? null : taskNo.trim();
    }

    public String getTaskName() {
        return taskName;
    }

    public void setTaskName(String taskName) {
        this.taskName = taskName == null ? null : taskName.trim();
    }

    public String getTaskType() {
        return taskType;
    }

    public void setTaskType(String taskType) {
        this.taskType = taskType == null ? null : taskType.trim();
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

    public String getScanTaskId() {
        return scanTaskId;
    }

    public void setScanTaskId(String scanTaskId) {
        this.scanTaskId = scanTaskId == null ? null : scanTaskId.trim();
    }

    public String getTemplateId() {
        return templateId;
    }

    public void setTemplateId(String templateId) {
        this.templateId = templateId == null ? null : templateId.trim();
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

    public Date getNextTimeExecuteDate() {
        return nextTimeExecuteDate;
    }

    public void setNextTimeExecuteDate(Date nextTimeExecuteDate) {
        this.nextTimeExecuteDate = nextTimeExecuteDate;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public Integer getSumTotal() {
        return sumTotal;
    }

    public void setSumTotal(Integer sumTotal) {
        this.sumTotal = sumTotal;
    }

    public Integer getCompleteTotal() {
        return completeTotal;
    }

    public void setCompleteTotal(Integer completeTotal) {
        this.completeTotal = completeTotal;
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

    public String getDropTmp() {
        return dropTmp;
    }

    public void setDropTmp(String dropTmp) {
        this.dropTmp = dropTmp == null ? null : dropTmp.trim();
    }

	public String getPretreatmentLock() {
		return pretreatmentLock;
	}

	public void setPretreatmentLock(String pretreatmentLock) {
		this.pretreatmentLock = pretreatmentLock;
	}

    public String getStatusBranch() {
        return statusBranch;
    }

    public void setStatusBranch(String statusBranch) {
        this.statusBranch = statusBranch;
    }

    public String getTaskTypeBranch() {
        return taskTypeBranch;
    }

    public void setTaskTypeBranch(String taskTypeBranch) {
        this.taskTypeBranch = taskTypeBranch;
    }
}
