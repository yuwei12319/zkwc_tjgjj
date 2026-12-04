package com.zhhr.entity;

import java.util.Date;

/****
 * 打水印标记文件属性
 * 
 * @author wm
 * @since 2018/03/05
 * 
 */
public class WatermarkFileAttr {
	
	private String id;
	
	private String scanPath;
	
	private String fileDept;
	
	private String fileName;
	
	private String stubFileName;

	private String filePath;
	
	private String stubFilePath;

	private String fileCanread;

	private String fileCanwrite;

	private String fileIshidden;

	private Date fileCreationDate;
	
	private Date fileLastmodified;

	private Long fileLength;

	private Date lastUpdateDate;

	private String lastUpdatedBy;

	private String createdBy;

	private Date creationDate;

	private String attribute1;

	private String attribute2;

	private String attribute3;

	private String attribute4;

	private String attribute5;

	public String getId() {
		return id;
	}

	public void setId(String id) {
		this.id = id;
	}

	public String getScanPath() {
		return scanPath;
	}

	public void setScanPath(String scanPath) {
		this.scanPath = scanPath;
	}

	public String getFileName() {
		return fileName;
	}

	public void setFileName(String fileName) {
		this.fileName = fileName;
	}

	public String getStubFileName() {
		return stubFileName;
	}

	public void setStubFileName(String stubFileName) {
		this.stubFileName = stubFileName;
	}

	public String getStubFilePath() {
		return stubFilePath;
	}

	public void setStubFilePath(String stubFilePath) {
		this.stubFilePath = stubFilePath;
	}

	public String getFilePath() {
		return filePath;
	}

	public void setFilePath(String filePath) {
		this.filePath = filePath;
	}

	public String getFileCanread() {
		return fileCanread;
	}

	public void setFileCanread(String fileCanread) {
		this.fileCanread = fileCanread;
	}

	public String getFileCanwrite() {
		return fileCanwrite;
	}

	public void setFileCanwrite(String fileCanwrite) {
		this.fileCanwrite = fileCanwrite;
	}

	public String getFileIshidden() {
		return fileIshidden;
	}

	public void setFileIshidden(String fileIshidden) {
		this.fileIshidden = fileIshidden;
	}

	public Date getFileLastmodified() {
		return fileLastmodified;
	}


	public String getFileDept() {
		return fileDept;
	}

	public void setFileDept(String fileDept) {
		this.fileDept = fileDept;
	}

	public Date getFileCreationDate() {
		return fileCreationDate;
	}

	public void setFileCreationDate(Date fileCreationDate) {
		this.fileCreationDate = fileCreationDate;
	}

	public void setFileLastmodified(Date fileLastmodified) {
		this.fileLastmodified = fileLastmodified;
	}

	public Long getFileLength() {
		return fileLength;
	}

	public void setFileLength(Long fileLength) {
		this.fileLength = fileLength;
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
		this.createdBy = createdBy == null ? null : createdBy.trim();
	}

	public String getAttribute1() {
		return attribute1;
	}

	public void setAttribute1(String attribute1) {
		this.attribute1 = attribute1;
	}

	public String getAttribute2() {
		return attribute2;
	}

	public void setAttribute2(String attribute2) {
		this.attribute2 = attribute2;
	}

	public String getAttribute3() {
		return attribute3;
	}

	public void setAttribute3(String attribute3) {
		this.attribute3 = attribute3;
	}

	public String getAttribute4() {
		return attribute4;
	}

	public void setAttribute4(String attribute4) {
		this.attribute4 = attribute4;
	}

	public String getAttribute5() {
		return attribute5;
	}

	public void setAttribute5(String attribute5) {
		this.attribute5 = attribute5;
	}

}
