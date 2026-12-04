package com.zhhr.entity;

public class ZxTmDetail extends ZxTmDetailKey {
    private String database;

    private Integer sensitiveType;

    private String tmType;

    private String tmResourceIndex;
    
	private String tmeme;
	private String dbcount;
	public String getTmeme() {
		return tmeme;
	}

	public void setTmeme(String tmeme) {
		this.tmeme = tmeme;
	}

	public String getDbcount() {
		return dbcount;
	}

	public void setDbcount(String dbcount) {
		this.dbcount = dbcount;
	}

	public String getFilecount() {
		return filecount;
	}

	public void setFilecount(String filecount) {
		this.filecount = filecount;
	}

	public String getApplyTime() {
		return applyTime;
	}

	public void setApplyTime(String applyTime) {
		this.applyTime = applyTime;
	}

	private String filecount;
	private String applyTime;    

    public String getDatabase() {
        return database;
    }

    public void setDatabase(String database) {
        this.database = database == null ? null : database.trim();
    }

    public Integer getSensitiveType() {
        return sensitiveType;
    }

    public void setSensitiveType(Integer sensitiveType) {
        this.sensitiveType = sensitiveType;
    }

    public String getTmType() {
        return tmType;
    }

    public void setTmType(String tmType) {
        this.tmType = tmType == null ? null : tmType.trim();
    }

    public String getTmResourceIndex() {
        return tmResourceIndex;
    }

    public void setTmResourceIndex(String tmResourceIndex) {
        this.tmResourceIndex = tmResourceIndex == null ? null : tmResourceIndex.trim();
    }
}