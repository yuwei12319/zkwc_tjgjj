package com.zhhr.entity;

import java.io.Serializable;
import java.util.Date;
import java.util.List;

public class TaskBranch  implements Serializable {
    private static final long serialVersionUID = 1L;

    private String id;

    private String taskNo;

    private String taskName;

    private String taskType;

    private String sourceId;

    private String sourceName;

    private String sourceType;

    private String targetId;

    private String targetName;

    private String targetType;

    private String scanTaskId;

    private String scanTaskName;

    private String templateId;

    private Integer threadCount;

    private Integer truncatetgtdata;

    private Integer executeType;

    private Integer executeWay;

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

    private Integer executeCount;

    private String rebuildTarget;

    private String synTag;

    private Long splitNumber;

    private Long submitNumber;

    private String executeCondition;

    private String skipSucceed;

    private Integer pretreatmentCount;

    private String retmessage;

    private String pretreatmentLock;

    private String isResume;

    private String skipDirtyData;

    private String skipTmptab;

    private String isSysCount;

    private String tgtTmpTableSpace;

    private String runMode;

    private String allTab;

    private String taskHisId;
    private String rulesPath;//算法路径
    private String interfaceUrl;//算法接口路径
    private String timeDiffent;//执行时长

    private List<TableTask> tableTasks;//表任务列表

    private String businessChannel;//业务渠道 hf

    //审核状态
    private String shenheStatus;

    private String timingId;

    // 分行名称
    private String orgName;

    public String getTimingId() {
        return timingId;
    }

    public void setTimingId(String timingId) {
        this.timingId = timingId;
    }

    public String getShenheStatus() {
        return shenheStatus;
    }

    public void setShenheStatus(String shenheStatus) {
        this.shenheStatus = shenheStatus;
    }

    public List<TableTask> getTableTasks() {
        return tableTasks;
    }

    public void setTableTasks(List<TableTask> tableTasks) {
        this.tableTasks = tableTasks;
    }

    public String getBusinessChannel() {
        return businessChannel;
    }

    public void setBusinessChannel(String businessChannel) {
        this.businessChannel = businessChannel;
    }

    public String getRulesPath() {
        return rulesPath;
    }

    public void setRulesPath(String rulesPath) {
        this.rulesPath = rulesPath;
    }

    public String getInterfaceUrl() {
        return interfaceUrl;
    }

    public void setInterfaceUrl(String interfaceUrl) {
        this.interfaceUrl = interfaceUrl;
    }

    public String getTimeDiffent() {
        return timeDiffent;
    }

    public void setTimeDiffent(String timeDiffent) {
        this.timeDiffent = timeDiffent;
    }

    public String getDataBase() {
        return dataBase;
    }

    public void setDataBase(String dataBase) {
        this.dataBase = dataBase;
    }

    private String dataBase;//数据库类型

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

    public Integer getThreadCount() {
        return threadCount;
    }

    public void setThreadCount(Integer threadCount) {
        this.threadCount = threadCount;
    }

    public Integer getTruncatetgtdata() {
        return truncatetgtdata;
    }

    public void setTruncatetgtdata(Integer truncatetgtdata) {
        this.truncatetgtdata = truncatetgtdata;
    }

    public Integer getExecuteType() {
        return executeType;
    }

    public void setExecuteType(Integer executeType) {
        this.executeType = executeType;
    }

    public Integer getExecuteWay() {
        return executeWay;
    }

    public void setExecuteWay(Integer executeWay) {
        this.executeWay = executeWay;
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

    public Integer getExecuteCount() {
        return executeCount;
    }

    public void setExecuteCount(Integer executeCount) {
        this.executeCount = executeCount;
    }

    public String getRebuildTarget() {
        return rebuildTarget;
    }

    public void setRebuildTarget(String rebuildTarget) {
        this.rebuildTarget = rebuildTarget == null ? null : rebuildTarget.trim();
    }

    public String getSynTag() {
        return synTag;
    }

    public void setSynTag(String synTag) {
        this.synTag = synTag == null ? null : synTag.trim();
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

    public String getExecuteCondition() {
        return executeCondition;
    }

    public void setExecuteCondition(String executeCondition) {
        this.executeCondition = executeCondition == null ? null : executeCondition.trim();
    }

    public String getSkipSucceed() {
        return skipSucceed;
    }

    public void setSkipSucceed(String skipSucceed) {
        this.skipSucceed = skipSucceed == null ? null : skipSucceed.trim();
    }

    public Integer getPretreatmentCount() {
        return pretreatmentCount;
    }

    public void setPretreatmentCount(Integer pretreatmentCount) {
        this.pretreatmentCount = pretreatmentCount;
    }

    public String getRetmessage() {
        return retmessage;
    }

    public void setRetmessage(String retmessage) {
        this.retmessage = retmessage == null ? null : retmessage.trim();
    }

    public String getPretreatmentLock() {
        return pretreatmentLock;
    }

    public void setPretreatmentLock(String pretreatmentLock) {
        this.pretreatmentLock = pretreatmentLock == null ? null : pretreatmentLock.trim();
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

    public String getRunMode() {
        return runMode;
    }

    public void setRunMode(String runMode) {
        this.runMode = runMode == null ? null : runMode.trim();
    }

    public String getAllTab() {
        return allTab;
    }

    public void setAllTab(String allTab) {
        this.allTab = allTab == null ? null : allTab.trim();
    }

    public String getTaskHisId() {
        return taskHisId;
    }

    public void setTaskHisId(String taskHisId) {
        this.taskHisId = taskHisId == null ? null : taskHisId.trim();
    }

    public String getOrgName() {
        return orgName;
    }

    public void setOrgName(String orgName) {
        this.orgName = orgName;
    }

    public String getSourceName() {
        return sourceName;
    }

    public void setSourceName(String sourceName) {
        this.sourceName = sourceName;
    }

    public String getSourceType() {
        return sourceType;
    }

    public void setSourceType(String sourceType) {
        this.sourceType = sourceType;
    }

    public String getTargetName() {
        return targetName;
    }

    public void setTargetName(String targetName) {
        this.targetName = targetName;
    }

    public String getTargetType() {
        return targetType;
    }

    public void setTargetType(String targetType) {
        this.targetType = targetType;
    }

    public String getScanTaskName() {
        return scanTaskName;
    }

    public void setScanTaskName(String scanTaskName) {
        this.scanTaskName = scanTaskName;
    }
}
