package com.zhhr.entity_http;

import com.zhhr.entity_http.DatasourceTarget;

/**
 * 传入参数
 * @author Administrator
 *
 */
public class InputTask {
	//任务id，可查看一个或者多个任务，用逗号分隔
	private String maskingTaskId;
	//Oracle，db2，INFORMIX等数据库类型，可写多个，用逗号分隔
	private String databasetype;
	//任务类型DB_TO_DB：库到库脱敏DB_TO_FILE：库到文件FILE_TO_FILE：文件到文件脱敏LOCALDB：本地脱敏
	private String tasktype;
	//任务状态 0：初始化，1：预处理中，2：预处理完成，3：执行中，4：成功，5：失败，6：暂停，7：停止，9：完成有失败，10：预处理失败
	private String taskstatus;
	//开始时间
	private String startTime;
	//结束时间
	private String endTime;
	//执行的scame
	private String scameName;
	//执行的表名
	private String tableName;
	//执行方式：start：开始执行Restart：重新执行
	private String runType;
	
	private DatasourceTarget datatarget;

	public String getMaskingTaskId() {
		return maskingTaskId;
	}

	public void setMaskingTaskId(String maskingTaskId) {
		this.maskingTaskId = maskingTaskId;
	}

	public String getDatabasetype() {
		return databasetype;
	}

	public void setDatabasetype(String databasetype) {
		this.databasetype = databasetype;
	}

	public String getTasktype() {
		return tasktype;
	}

	public void setTasktype(String tasktype) {
		this.tasktype = tasktype;
	}

	public String getTaskstatus() {
		return taskstatus;
	}

	public void setTaskstatus(String taskstatus) {
		this.taskstatus = taskstatus;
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

	public String getScameName() {
		return scameName;
	}

	public void setScameName(String scameName) {
		this.scameName = scameName;
	}

	public String getTableName() {
		return tableName;
	}

	public void setTableName(String tableName) {
		this.tableName = tableName;
	}

	public String getRunType() {
		return runType;
	}

	public void setRunType(String runType) {
		this.runType = runType;
	}

	public DatasourceTarget getDatatarget() {
		return datatarget;
	}

	public void setDatatarget(DatasourceTarget datatarget) {
		this.datatarget = datatarget;
	}


}
