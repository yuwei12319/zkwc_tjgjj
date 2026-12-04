package com.zhhr.vo;

import java.util.Date;

public class ApplyTableBean {

	private String  applyTableId;
	private String  tableName;
	private String  tableOwner;
	private String  applyId; 
	private String  saveTime;
	private String  destroyType;
	private String  downloadRange;
	private String  downloadNum;
	private String  tableRules;
	private String  colType;
	private String  configId;
	
	
	public String getApplyTableId() {
        return applyTableId;
    }

    public void setApplyTableId(String applyTableId) {
        this.applyTableId = applyTableId  == null ? null : applyTableId.trim();
    }
    
    public String getTableName() {
		return tableName;
	}

	public void setTableName(String tableName) {
		this.tableName = tableName;
	}
	public String getTableOwner() {
		return tableOwner;
	}

	public void setTableOwner(String tableOwner) {
		this.tableOwner = tableOwner;
	}

    public String getApplyId() {
		return applyId;
	}

	public void setApplyId(String applyId) {
		this.applyId = applyId== null ? null : applyId.trim();
	}
	
	public String getSaveTime() {
		return saveTime;
	}

	public void setSaveTime(String saveTime) {
		this.saveTime = saveTime;
	}
	public String getDestroyType() {
        return destroyType;
    }

    public void setDestroyType(String destroyType) {
        this.destroyType = destroyType;
    }
	
	public String getDownloadRange() {
		return downloadRange;
	}

	public void setDownloadRange(String downloadRange) {
		this.downloadRange = downloadRange;
	}

	public String getDownloadNum() {
		return downloadNum;
	}

	public void setDownloadNum(String downloadNum) {
		this.downloadNum = downloadNum;
	}

    public String getTableRules() {
		return tableRules;
	}

	public void setTableRules(String tableRules) {
		this.tableRules = tableRules;
	}
	
	public String getColType() {
		return colType;
	}

	public void setColType(String colType) {
		this.colType = colType;
	}
	
	public String getConfigId() {
		return configId;
	}

	public void setConfigId(String configId) {
		this.configId = configId== null ? null : configId.trim();
	}
	
}
