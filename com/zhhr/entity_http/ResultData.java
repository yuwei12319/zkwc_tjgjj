package com.zhhr.entity_http;

import java.util.List;
import java.util.Map;

import com.core.utils.StringUtils;
import com.zhhr.entity.TableTask;
import com.zhhr.util.TypeChange;

public class ResultData {
	private String stat;
	private String msg;

	public void setDownloadPath(String downloadPath) {
		this.downloadPath = downloadPath;
	}

	public String getDownloadPath() {
		return downloadPath;
	}

	private String downloadPath;

	private List<Map> mapList;
	private List<OutputTask> taskList;
	
	private List<OutputAutoTask> taskLists;

	public List<OutputAutoTask> getTaskLists() {
		return taskLists;
	}
	public void setTaskLists(List<OutputAutoTask> taskLists) {
		this.taskLists = taskLists;
	}
	private OutputTask outputTask;
	
	//数据源
	private DatasourceTarget datasource;
	//数据目标
	private DatasourceTarget datatarget;
	
	//进度
	private String taskProing;
	
	
	public String getTaskProing() {
		return taskProing;
	}
	public void setTaskProing(String taskProing) {
		this.taskProing = taskProing;
	}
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
	public OutputTask getOutputTask() {
		return outputTask;
	}
	public void setOutputTask(OutputTask outputTask) {
		this.outputTask = outputTask;
	}
	public List<OutputTask> getTaskList() {
		return taskList;
	}
	public void setTaskList(List<OutputTask> taskList) {
		this.taskList = taskList;
	}
	public String getStat() {
		return stat;
	}
	public void setStat(String stat) {
		this.stat = stat;
	}
	public String getMsg() {
		return msg;
	}
	public void setMsg(String msg) {
		this.msg = msg;
	}
	//////////////////////////
	private String maskingTaskId;
	private String taskName;
	private String database;
	private String startTime;
	private String endTime;
	private String excuteTime;
	private String taskstatus;
	private String tasktype;
	private String mask_source;
	private String mask_target;
	private List<OutputTableTask> tableList;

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
	public List<OutputTableTask> getTableList() {
		return tableList;
	}
	public void setTableList(List<OutputTableTask> tableList) {
		this.tableList = tableList;
	}


	public List<Map> getMapList() {
		return mapList;
	}

	public void setMapList(List<Map> mapList) {
		this.mapList = mapList;
	}
}
