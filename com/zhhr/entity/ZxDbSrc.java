package com.zhhr.entity;

public class ZxDbSrc {
    private String taskName;

    private String srcId;

    private String taskId;

    private String ip;

    private String port;

    private String username;

    private String passwd;

    private String sourceId;

    private String dbsid;

    private String targetId;
    
    private String schms;

    private String resourceIndex;
    
    public String getResourceIndex() {
		return resourceIndex;
	}

	public void setResourceIndex(String resourceIndex) {
		this.resourceIndex = resourceIndex;
	}

	public String getSchms() {
		return schms;
	}

	public void setSchms(String schms) {
		this.schms = schms;
	}

	public String getTaskName() {
        return taskName;
    }

    public void setTaskName(String taskName) {
        this.taskName = taskName == null ? null : taskName.trim();
    }

    public String getSrcId() {
        return srcId;
    }

    public void setSrcId(String srcId) {
        this.srcId = srcId == null ? null : srcId.trim();
    }

    public String getTaskId() {
        return taskId;
    }

    public void setTaskId(String taskId) {
        this.taskId = taskId == null ? null : taskId.trim();
    }

    public String getIp() {
        return ip;
    }

    public void setIp(String ip) {
        this.ip = ip == null ? null : ip.trim();
    }

    public String getPort() {
        return port;
    }

    public void setPort(String port) {
        this.port = port == null ? null : port.trim();
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username == null ? null : username.trim();
    }

    public String getPasswd() {
        return passwd;
    }

    public void setPasswd(String passwd) {
        this.passwd = passwd == null ? null : passwd.trim();
    }

    public String getSourceId() {
        return sourceId;
    }

    public void setSourceId(String sourceId) {
        this.sourceId = sourceId == null ? null : sourceId.trim();
    }

    public String getDbsid() {
        return dbsid;
    }

    public void setDbsid(String dbsid) {
        this.dbsid = dbsid == null ? null : dbsid.trim();
    }

    public String getTargetId() {
        return targetId;
    }

    public void setTargetId(String targetId) {
        this.targetId = targetId == null ? null : targetId.trim();
    }
}