package com.zhhr.vo;

public class TaskStatusPro {
	private String totalCount;
	private String taskName;
	private String completeCount;
	private String filareCount;
	private String execeptionError;
	private String taskProing;
	private String countNum;
	private String runtime;
	private String tmptime;
	
	public String getTmptime() {
		return tmptime;
	}
	public void setTmptime(String tmptime) {
		this.tmptime = tmptime;
	}
	public String getRuntime() {
		return runtime;
	}
	public void setRuntime(String runtime) {
		this.runtime = runtime;
	}
	public String getCountNum() {
		return countNum;
	}
	public void setCountNum(String countNum) {
		this.countNum = countNum;
	}
	public String getTaskProing() {
		return taskProing;
	}
	public void setTaskProing(String taskProing) {
		this.taskProing = taskProing;
	}
	public String getExeceptionError() {
		return execeptionError;
	}
	public void setExeceptionError(String execeptionError) {
		this.execeptionError = execeptionError;
	}
	public String getFilareCount() {
		return filareCount;
	}
	public void setFilareCount(String filareCount) {
		this.filareCount = filareCount;
	}
	private String status;
	public String getTotalCount() {
		return totalCount;
	}
	public void setTotalCount(String totalCount) {
		this.totalCount = totalCount;
	}
	public String getTaskName() {
		return taskName;
	}
	public void setTaskName(String taskName) {
		this.taskName = taskName;
	}
	public String getCompleteCount() {
		return completeCount;
	}
	public void setCompleteCount(String completeCount) {
		this.completeCount = completeCount;
	}
	public String getStatus() {
		return status;
	}
	public void setStatus(String status) {
		this.status = status;
	}
}
