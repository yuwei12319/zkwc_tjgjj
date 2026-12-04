package org.xli.mapper;

public class FstableInfo {
	
	private Integer id;
	private String taskId;
	private String ftable;
	private String stable;
	private String remark;
	private String user;
	public String getUser() {
		return user;
	}
	public void setUser(String user) {
		this.user = user;
	}
	public Integer getId() {
		return id;
	}
	public void setId(Integer id) {
		this.id = id;
	}
	public String getTaskId() {
		return taskId;
	}
	public void setTaskId(String taskId) {
		this.taskId = taskId;
	}
	public String getFtable() {
		return ftable;
	}
	public void setFtable(String ftable) {
		this.ftable = ftable;
	}
	public String getStable() {
		return stable;
	}
	public void setStable(String stable) {
		this.stable = stable;
	}
	public String getRemark() {
		return remark;
	}
	public void setRemark(String remark) {
		this.remark = remark;
	}

	@Override
	public String toString() {
		return "FstableInfo [id=" + id + ", taskId=" + taskId + ", ftable="
				+ ftable + ", stable=" + stable + ", remark=" + remark + ", user=" + user + "]";
	}
}
