package com.zhhr.entity_http;

/**
 * 自动脱敏返回信息
 * @author Administrator
 *
 */
public class AutoDsdSourceTaskRetMessage {
	
	//3excel文件路径    不能为空
	private String excelPath; 
	
	//9系统简称 tab页名     不能为空
	private String sysCode;
	//10源名称     不能为空
	private String sourceName; 
	//11源文件夹路径     不能为空
	private String filePath;
	//12文件字符集           不能为空
	private String fileCharset;
	//13文件名后缀         不能为空  默认.txt
	private String fileSuffix;
	//14分隔符              不能为空      默认0x01
	private String fileSeparator;
	//返回码
	private String retCode;
	//返回信息
	private String retMessage;
	//15线程数          不能为空     默认1
	private int threadCount;    
	//16备用字段1
	private String attribute1;
	//17备用字段2
	private String attribute2;
	//18备用字段3
	private String attribute3;
	//19备用字段4
	private String attribute4;
	
	public String getRetCode() {
		return retCode;
	}

	public void setRetCode(String retCode) {
		this.retCode = retCode;
	}

	public String getRetMessage() {
		return retMessage;
	}

	public void setRetMessage(String retMessage) {
		this.retMessage = retMessage;
	}

	public String getExcelPath() {
		return excelPath;
	}
	
	public void setExcelPath(String excelPath) {
		this.excelPath = excelPath;
	}
	public String getSysCode() {
		return sysCode;
	}
	public void setSysCode(String sysCode) {
		this.sysCode = sysCode;
	}
	public String getSourceName() {
		return sourceName;
	}
	public void setSourceName(String sourceName) {
		this.sourceName = sourceName;
	}
	public String getFilePath() {
		return filePath;
	}
	public void setFilePath(String filePath) {
		this.filePath = filePath;
	}
	public String getFileCharset() {
		return fileCharset;
	}
	public void setFileCharset(String fileCharset) {
		this.fileCharset = fileCharset;
	}
	public String getFileSuffix() {
		return fileSuffix;
	}
	public void setFileSuffix(String fileSuffix) {
		this.fileSuffix = fileSuffix;
	}
	public String getFileSeparator() {
		return fileSeparator;
	}
	public void setFileSeparator(String fileSeparator) {
		this.fileSeparator = fileSeparator;
	}
	public int getThreadCount() {
		return threadCount;
	}
	public void setThreadCount(int threadCount) {
		this.threadCount = threadCount;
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
	
}
