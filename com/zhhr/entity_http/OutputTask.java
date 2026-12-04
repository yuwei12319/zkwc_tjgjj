package com.zhhr.entity_http;

import com.zhhr.entity_http.DatasourceTarget;

/**
 * 传出参数
 * @author Administrator
 *
 */
public class OutputTask {
	//任务id
	private String maskingTaskId;
	//任务名称
	private String taskName;
	//数据库类型
	private String database;
	//任务开始时间
	private String startTime;
	//任务结束时间
	private String endTime;
	//任务执行时长
	private String excuteTime;
	//任务状态	0：初始化，1：预处理中，2：预处理完成，3：执行中，4：成功，5：失败，6：暂停，7：停止，9：完成有失败，10：预处理失败
	private String taskstatus;
	//任务类型:DB_TO_DB：库到库脱敏DB_TO_FILE：库到文件FILE_TO_FILE：文件到文件脱敏LOCALDB：本地脱敏
	private String tasktype;
	//任务源名称
	private String mask_source;
	//任务目标名称
	private String mask_target;
	//数据源
	private DatasourceTarget datasource;
	//数据目标
	private DatasourceTarget datatarget;
	
	public DatasourceTarget getDatasource() {
		return datasource;
	}

	public void setDatasource(DatasourceTarget datasource) {
		this.datasource = datasource;
	}

	public DatasourceTarget getDatatarget() {
		return datatarget;
	}

	public void setDatatarget(DatasourceTarget datatarget) {
		this.datatarget = datatarget;
	}

	public String getMaskingTaskId() {
		return maskingTaskId;
	}

	public void setMaskingTaskId(String maskingTaskId) {
		this.maskingTaskId = maskingTaskId;
	}

	public String getTaskName() {
		return taskName;
	}

	public void setTaskName(String taskName) {
		this.taskName = taskName;
	}

	public String getDatabase() {
		return database;
	}

	public void setDatabase(String database) {
		this.database = database;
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

	public String getExcuteTime() {
		return excuteTime;
	}

	public void setExcuteTime(String excuteTime) {
		this.excuteTime = excuteTime;
	}

	public String getTaskstatus() {
		return taskstatus;
	}

	public void setTaskstatus(String taskstatus) {
		this.taskstatus = taskstatus;
	}

	public String getTasktype() {
		return tasktype;
	}

	public void setTasktype(String tasktype) {
		this.tasktype = tasktype;
	}

	public String getMask_source() {
		return mask_source;
	}

	public void setMask_source(String mask_source) {
		this.mask_source = mask_source;
	}

	public String getMask_target() {
		return mask_target;
	}

	public void setMask_target(String mask_target) {
		this.mask_target = mask_target;
	}

}
