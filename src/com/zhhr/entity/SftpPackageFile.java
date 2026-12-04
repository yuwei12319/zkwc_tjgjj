package com.zhhr.entity;

import java.util.Date;

public class SftpPackageFile {
    private String fileId;

    private String fileParentId;

    private String fileType;

    private String sourceId;

    private String targetId;

    private String scanTaskId;

    private String maskingTaskId;

    private String fileFullName;

    private String fileMark;

    private String fileSuffix;

    private String compressCommand;

    private String uncompressCommand;

    private String createdBy;

    private Date creationDate;

    private String lastUpdatedBy;

    private Date lastUpdateDate;

    private String description;

    private String attribute10;

    private String attribute1;

    private String attribute2;

    private String attribute3;

    private String attribute4;

    private String attribute5;

    private String attribute6;

    private String attribute7;

    private String attribute8;

    public String getFileId() {
        return fileId;
    }

    public void setFileId(String fileId) {
        this.fileId = fileId == null ? null : fileId.trim();
    }

    public String getFileParentId() {
        return fileParentId;
    }

    public void setFileParentId(String fileParentId) {
        this.fileParentId = fileParentId == null ? null : fileParentId.trim();
    }
    /**
     * DIR文件夹（directory）；FIL文件 （file） ；PAC包（package）
     * @return
     */
    public String getFileType() {
        return fileType;
    }
    /**
     * DIR文件夹（directory）；FIL文件 （file） ；PAC包（package）
     * @param fileType
     */
    public void setFileType(String fileType) {
        this.fileType = fileType == null ? null : fileType.trim();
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

    public String getMaskingTaskId() {
        return maskingTaskId;
    }

    public void setMaskingTaskId(String maskingTaskId) {
        this.maskingTaskId = maskingTaskId == null ? null : maskingTaskId.trim();
    }

    public String getFileFullName() {
        return fileFullName;
    }

    public void setFileFullName(String fileFullName) {
        this.fileFullName = fileFullName == null ? null : fileFullName.trim();
    }
    /**
     * NEW新建的；OLD旧的
     * @return
     */
    public String getFileMark() {
        return fileMark;
    }
    /**
     * NEW新建的；OLD旧的
     * @param fileMark
     */
    public void setFileMark(String fileMark) {
        this.fileMark = fileMark == null ? null : fileMark.trim();
    }

    public String getFileSuffix() {
        return fileSuffix;
    }

    public void setFileSuffix(String fileSuffix) {
        this.fileSuffix = fileSuffix == null ? null : fileSuffix.trim();
    }

    public String getCompressCommand() {
        return compressCommand;
    }

    public void setCompressCommand(String compressCommand) {
        this.compressCommand = compressCommand == null ? null : compressCommand.trim();
    }

    public String getUncompressCommand() {
        return uncompressCommand;
    }

    public void setUncompressCommand(String uncompressCommand) {
        this.uncompressCommand = uncompressCommand == null ? null : uncompressCommand.trim();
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

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description == null ? null : description.trim();
    }

    public String getAttribute10() {
        return attribute10;
    }

    public void setAttribute10(String attribute10) {
        this.attribute10 = attribute10 == null ? null : attribute10.trim();
    }
    /**
     * 文件夹标识为EMPTY时表示该文件夹下文件为空，需要脱敏时需要手工创建，以保持源跟目标一致
     * @return
     */
    public String getAttribute1() {
        return attribute1;
    }
    /**
     * 文件夹标识为EMPTY时表示该文件夹下文件为空，需要脱敏时需要手工创建，以保持源跟目标一致
     * @param attribute1
     */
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

    public String getAttribute6() {
        return attribute6;
    }

    public void setAttribute6(String attribute6) {
        this.attribute6 = attribute6 == null ? null : attribute6.trim();
    }

    public String getAttribute7() {
        return attribute7;
    }

    public void setAttribute7(String attribute7) {
        this.attribute7 = attribute7 == null ? null : attribute7.trim();
    }

    public String getAttribute8() {
        return attribute8;
    }

    public void setAttribute8(String attribute8) {
        this.attribute8 = attribute8 == null ? null : attribute8.trim();
    }
}