package com.sinohuarui.model;

/**
 * log文件处理任务
 * @author miaofei
 *
 */
public class LogTask implements java.io.Serializable {
	/**
	 * 
	 */
	private static final long serialVersionUID = 3225192414867212332L;
	private Long id;
	private String taskId;//LOG文件处理任务编号
	private String taskName;//LOG文件处理任务名称
	private String userName;//操作用户
	private int state;//状态，0:失败,1:执行完成,2:执行中,3:等待执行
	private String keyValues;//键值对
	private String path;//目录
	
	private String startTime;//开始时间
	private String endTime;//结束时间
	private String createTime;//创建时间
	private String filesName;//处理文件名
	public Long getId() {
		return id;
	}
	public void setId(Long id) {
		this.id = id;
	}
	public String getTaskId() {
		return taskId;
	}
	public void setTaskId(String taskId) {
		this.taskId = taskId;
	}
	public String getTaskName() {
		return taskName;
	}
	public void setTaskName(String taskName) {
		this.taskName = taskName;
	}
	public String getUserName() {
		return userName;
	}
	public void setUserName(String userName) {
		this.userName = userName;
	}
	public int getState() {
		return state;
	}
	public void setState(int state) {
		this.state = state;
	}
	public String getKeyValues() {
		return keyValues;
	}
	public void setKeyValues(String keyValues) {
		this.keyValues = keyValues;
	}
	public String getFilesName() {
		return filesName;
	}
	public void setFilesName(String filesName) {
		this.filesName = filesName;
	}
	public String getPath() {
		return path;
	}
	public void setPath(String path) {
		this.path = path;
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
	public String getCreateTime() {
		return createTime;
	}
	public void setCreateTime(String createTime) {
		this.createTime = createTime;
	}
	
}
