package com.zhhr.entity;

/**
 * 文件识别实体
 * @author Administrator
 *
 */
public class FileDiscernEntity {
	private String id;
	private String batchId;//批次ID
	private String batchName;//批次名
	private String inputPath;//原路径
	private String fullPath;//全路径
	private String discernResult;//0可直接读取，1解压成功，2解压失败，3不支持
	private String memo;//备忘说明，用来记录解压失败、不支持等的原因
	private String attribute1;//保留字段1
	private String attribute2;//保留字段2
	private String attribute3;//保留字段3
	private String attribute4;//保留字段4
	private String attribute5;//保留字段5

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id == null ? null : id.trim();
    }

    public String getBatchId() {
        return batchId;
    }

    public void setBatchId(String batchId) {
        this.batchId = batchId == null ? null : batchId.trim();
    }

    public String getBatchName() {
        return batchName;
    }

    public void setBatchName(String batchName) {
        this.batchName = batchName == null ? null : batchName.trim();
    }

    public String getInputPath() {
        return inputPath;
    }

    public void setInputPath(String inputPath) {
        this.inputPath = inputPath == null ? null : inputPath.trim();
    }

    public String getFullPath() {
        return fullPath;
    }

    public void setFullPath(String fullPath) {
        this.fullPath = fullPath == null ? null : fullPath.trim();
    }

    public String getDiscernResult() {
        return discernResult;
    }

    public void setDiscernResult(String discernResult) {
        this.discernResult = discernResult == null ? null : discernResult.trim();
    }

    public String getMemo() {
        return memo;
    }

    public void setMemo(String memo) {
        this.memo = memo == null ? null : memo.trim();
    }

    public String getAttribute1() {
        return attribute1;
    }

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
}