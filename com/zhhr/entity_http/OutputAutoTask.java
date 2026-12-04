package com.zhhr.entity_http;

/**
 * 传出参数
 * @author Administrator
 *
 */
public class OutputAutoTask {
	
	//任务开始时间
	private String startTime;
	//任务结束时间
	private String endTime;
	//进度
	private String taskProing;
	//任务状态	0：初始化，1：预处理中，2：预处理完成，3：执行中，4：成功，5：失败，6：暂停，7：停止，9：完成有失败，10：预处理失败
	private String taskstatus;
	//执行人
	private String executeUserId;

	public String getDescription() {
		return description;
	}

	//导数单编号
	private String dsdcode;
	//系统简称
	private String sysCode;
	//excel路径
	private String excelPath;

	public void setDescription(String description) {
		this.description = description;
	}

	public void setAttribute1(String attribute1) {
		this.attribute1 = attribute1;
	}

	public String getAttribute1() {
		return attribute1;
	}

	//返回信息
	private String description;
	//返回信息
	private String attribute1;

	//返回tab页主键
	private String attribute2;

	public void setAttribute2(String attribute2) {
		this.attribute2 = attribute2;
	}

	public String getAttribute2() {
		return attribute2;
	}

	public String getExecuteUserId() {
		return executeUserId;
	}
	public void setExecuteUserId(String executeUserId) {
		this.executeUserId = executeUserId;
	}
	public String getDsdcode() {
		return dsdcode;
	}
	public void setDsdcode(String dsdcode) {
		this.dsdcode = dsdcode;
	}
	public String getSysCode() {
		return sysCode;
	}
	public void setSysCode(String sysCode) {
		this.sysCode = sysCode;
	}
	public String getExcelPath() {
		return excelPath;
	}
	public void setExcelPath(String excelPath) {
		this.excelPath = excelPath;
	}
	public String getStartTime() {
		return startTime;
	}
	public void setStartTime(String startTime) {
		this.startTime = startTime;
	}
	public String getEndTime() {
		return endTime;
	}
	public void setEndTime(String endTime) {
		this.endTime = endTime;
	}
	public String getTaskProing() {
		return taskProing;
	}
	public void setTaskProing(String taskProing) {
		this.taskProing = taskProing;
	}
	public String getTaskstatus() {
		return taskstatus;
	}
	public void setTaskstatus(String taskstatus) {
		this.taskstatus = taskstatus;
	}


}
