package com.zhhr.entity_http;

/**
 * 自动脱敏
 * @author Administrator
 *
 */
public class AutoDsdSourceTask {
	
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
	//任务ID
	private String taskId;
	//目标ID
	private String targetId;
	//源ID
	private String sourceId;
	//扫描任务ID
	private String scanTaskId;



	private String ifDesensByDsd;//是否按导数单字段脱敏：	 y是 n否

	public String getIfDesensByDsd() {
		return ifDesensByDsd;
	}

	public void setIfDesensByDsd(String ifDesensByDsd) {
		this.ifDesensByDsd = ifDesensByDsd;
	}

	public String getTaskId() {
		return taskId;
	}

	public void setTaskId(String taskId) {
		this.taskId = taskId;
	}

	public String getTargetId() {
		return targetId;
	}

	public void setTargetId(String targetId) {
		this.targetId = targetId;
	}

	public String getSourceId() {
		return sourceId;
	}

	public void setSourceId(String sourceId) {
		this.sourceId = sourceId;
	}

	public String getScanTaskId() {
		return scanTaskId;
	}

	public void setScanTaskId(String scanTaskId) {
		this.scanTaskId = scanTaskId;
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
