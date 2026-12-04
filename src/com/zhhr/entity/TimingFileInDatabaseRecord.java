package com.zhhr.entity;

import java.util.Date;

public class TimingFileInDatabaseRecord {
    private String id;

    private String executeDate;

    private String fileDownloadTaskId;

    private String fileDownloadStartTime;

    private String fileDownloadEndTime;

    private String fileDownloadStatus;

    private String fileDownloadInfo;


    private String desensitizationPreTaskId;

    private String desensitizationPreStartTime;

    private String desensitizationPreEndTime;

    private String desensitizationPreStatus;

    private String desensitizationPreInfo;
    private String desensitizationTaskId;

    private String desensitizationStartTime;

    private String desensitizationEndTime;

    private String desensitizationStatus;

    private String desensitizationInfo;

    private String inDatabaseTaskId;

    private String inDatabaseStartTime;
    private String inDatabasePreTaskId;

    private String inDatabasePreStartTime;

    private String inDatabasePreEndTime;

    private String inDatabasePreStatus;

    private String inDatabasePreInfo;
    private String inDatabaseEndTime;

    private String inDatabaseStatus;

    private String inDatabaseInfo;



    private Date modifyDate;

    private String modifyBy;

    private Date createDate;

    private String createdBy;
    //步骤数0、初始化记录数据，1、文件下载完成，2、数据脱敏预处理完成，3、数据脱敏完成，4、数据入库完成，5、特殊处理完毕
    private Integer step;
    //步骤执行次数
    private Integer number;
    //执行状态0、空闲中，1、执行中
    private String executeStatus;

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

    public String getInDatabasePreTaskId() {
        return inDatabasePreTaskId;
    }

    public void setInDatabasePreTaskId(String inDatabasePreTaskId) {
        this.inDatabasePreTaskId = inDatabasePreTaskId;
    }

    public String getInDatabasePreStartTime() {
        return inDatabasePreStartTime;
    }

    public void setInDatabasePreStartTime(String inDatabasePreStartTime) {
        this.inDatabasePreStartTime = inDatabasePreStartTime;
    }

    public String getInDatabasePreEndTime() {
        return inDatabasePreEndTime;
    }

    public void setInDatabasePreEndTime(String inDatabasePreEndTime) {
        this.inDatabasePreEndTime = inDatabasePreEndTime;
    }

    public String getInDatabasePreStatus() {
        return inDatabasePreStatus;
    }

    public void setInDatabasePreStatus(String inDatabasePreStatus) {
        this.inDatabasePreStatus = inDatabasePreStatus;
    }

    public String getInDatabasePreInfo() {
        return inDatabasePreInfo;
    }

    public void setInDatabasePreInfo(String inDatabasePreInfo) {
        this.inDatabasePreInfo = inDatabasePreInfo;
    }

    public String getDesensitizationPreInfo() {
        return desensitizationPreInfo;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getExecuteDate() {
        return executeDate;
    }

    public void setExecuteDate(String executeDate) {
        this.executeDate = executeDate;
    }

    public String getFileDownloadTaskId() {
        return fileDownloadTaskId;
    }

    public void setFileDownloadTaskId(String fileDownloadTaskId) {
        this.fileDownloadTaskId = fileDownloadTaskId;
    }

    public String getFileDownloadStartTime() {
        return fileDownloadStartTime;
    }

    public void setFileDownloadStartTime(String fileDownloadStartTime) {
        this.fileDownloadStartTime = fileDownloadStartTime;
    }

    public String getFileDownloadEndTime() {
        return fileDownloadEndTime;
    }

    public void setFileDownloadEndTime(String fileDownloadEndTime) {
        this.fileDownloadEndTime = fileDownloadEndTime;
    }

    public String getFileDownloadStatus() {
        return fileDownloadStatus;
    }

    public void setFileDownloadStatus(String fileDownloadStatus) {
        this.fileDownloadStatus = fileDownloadStatus;
    }

    public String getFileDownloadInfo() {
        return fileDownloadInfo;
    }

    public void setFileDownloadInfo(String fileDownloadInfo) {
        this.fileDownloadInfo = fileDownloadInfo;
    }

    public String getDesensitizationPreTaskId() {
        return desensitizationPreTaskId;
    }

    public void setDesensitizationPreTaskId(String desensitizationPreTaskId) {
        this.desensitizationPreTaskId = desensitizationPreTaskId;
    }

    public String getDesensitizationPreStartTime() {
        return desensitizationPreStartTime;
    }

    public void setDesensitizationPreStartTime(String desensitizationPreStartTime) {
        this.desensitizationPreStartTime = desensitizationPreStartTime;
    }

    public String getDesensitizationPreEndTime() {
        return desensitizationPreEndTime;
    }

    public void setDesensitizationPreEndTime(String desensitizationPreEndTime) {
        this.desensitizationPreEndTime = desensitizationPreEndTime;
    }

    public String getDesensitizationPreStatus() {
        return desensitizationPreStatus;
    }

    public void setDesensitizationPreStatus(String desensitizationPreStatus) {
        this.desensitizationPreStatus = desensitizationPreStatus;
    }

    public Integer getStep() {
        return step;
    }

    public void setStep(Integer step) {
        this.step = step;
    }

    public Integer getNumber() {
        return number;
    }

    public void setNumber(Integer number) {
        this.number = number;
    }

    public String getExecuteStatus() {
        return executeStatus;
    }

    public void setExecuteStatus(String executeStatus) {
        this.executeStatus = executeStatus;
    }

    public void setDesensitizationPreInfo(String desensitizationPreInfo) {
        this.desensitizationPreInfo = desensitizationPreInfo;
    }

    public String getDesensitizationTaskId() {
        return desensitizationTaskId;
    }

    public void setDesensitizationTaskId(String desensitizationTaskId) {
        this.desensitizationTaskId = desensitizationTaskId;
    }

    public String getDesensitizationStartTime() {
        return desensitizationStartTime;
    }

    public void setDesensitizationStartTime(String desensitizationStartTime) {
        this.desensitizationStartTime = desensitizationStartTime;
    }

    public String getDesensitizationEndTime() {
        return desensitizationEndTime;
    }

    public void setDesensitizationEndTime(String desensitizationEndTime) {
        this.desensitizationEndTime = desensitizationEndTime;
    }

    public String getDesensitizationStatus() {
        return desensitizationStatus;
    }

    public void setDesensitizationStatus(String desensitizationStatus) {
        this.desensitizationStatus = desensitizationStatus;
    }

    public String getDesensitizationInfo() {
        return desensitizationInfo;
    }

    public void setDesensitizationInfo(String desensitizationInfo) {
        this.desensitizationInfo = desensitizationInfo;
    }

    public String getInDatabaseTaskId() {
        return inDatabaseTaskId;
    }

    public void setInDatabaseTaskId(String inDatabaseTaskId) {
        this.inDatabaseTaskId = inDatabaseTaskId;
    }

    public String getInDatabaseStartTime() {
        return inDatabaseStartTime;
    }

    public void setInDatabaseStartTime(String inDatabaseStartTime) {
        this.inDatabaseStartTime = inDatabaseStartTime;
    }

    public String getInDatabaseEndTime() {
        return inDatabaseEndTime;
    }

    public void setInDatabaseEndTime(String inDatabaseEndTime) {
        this.inDatabaseEndTime = inDatabaseEndTime;
    }

    public String getInDatabaseStatus() {
        return inDatabaseStatus;
    }

    public void setInDatabaseStatus(String inDatabaseStatus) {
        this.inDatabaseStatus = inDatabaseStatus;
    }

    public String getInDatabaseInfo() {
        return inDatabaseInfo;
    }

    public void setInDatabaseInfo(String inDatabaseInfo) {
        this.inDatabaseInfo = inDatabaseInfo;
    }

    public Date getModifyDate() {
        return modifyDate;
    }

    public void setModifyDate(Date modifyDate) {
        this.modifyDate = modifyDate;
    }

    public String getModifyBy() {
        return modifyBy;
    }

    public void setModifyBy(String modifyBy) {
        this.modifyBy = modifyBy;
    }

    public Date getCreateDate() {
        return createDate;
    }

    public void setCreateDate(Date createDate) {
        this.createDate = createDate;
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
}