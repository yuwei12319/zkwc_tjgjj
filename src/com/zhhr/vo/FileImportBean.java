package com.zhhr.vo;

public class FileImportBean {
	private String fileSourceId;//文件源
	private String dataBaseUser;//数据库用户
	private String dataBaseTarget;//目标数据库
	private String decrypt;//是否解密
	private String truncatetgtdata;//是否清除目标表数据
	private Integer threadCount;//线程数量
	private String fileImpMethod;//文件导入方式
	public String getFileSourceId() {
		return fileSourceId;
	}
	public void setFileSourceId(String fileSourceId) {
		this.fileSourceId = fileSourceId;
	}
	public String getDataBaseUser() {
		return dataBaseUser;
	}
	public void setDataBaseUser(String dataBaseUser) {
		this.dataBaseUser = dataBaseUser;
	}
	public String getDataBaseTarget() {
		return dataBaseTarget.trim();
	}
	public void setDataBaseTarget(String dataBaseTarget) {
		this.dataBaseTarget = dataBaseTarget;
	}
	public String getDecrypt() {
		return decrypt;
	}
	public void setDecrypt(String decrypt) {
		this.decrypt = decrypt;
	}
	public String getTruncatetgtdata() {
		return truncatetgtdata;
	}
	public void setTruncatetgtdata(String truncatetgtdata) {
		this.truncatetgtdata = truncatetgtdata;
	}
	public Integer getThreadCount() {
		return threadCount;
	}
	public void setThreadCount(Integer threadCount) {
		this.threadCount = threadCount;
	}
	public String getFileImpMethod() {
		return fileImpMethod;
	}
	public void setFileImpMethod(String fileImpMethod) {
		this.fileImpMethod = fileImpMethod;
	}
}
