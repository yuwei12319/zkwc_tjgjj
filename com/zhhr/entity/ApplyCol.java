package com.zhhr.entity;

import java.util.Date;

public class ApplyCol {
	
	private String  id;
	private String  code;
	private String  disName;
	private String  dataType; 
	private String  isMask;
	private String  maskRule;
	private String  applyId;
	private String  dataRule;
	private String  tableId;
	private String  dbCode;
	
	
	public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id  == null ? null : id.trim();
    }
    
    public String getCode() {
		return code;
	}

	public void setCode(String code) {
		this.code = code;
	}
	
	public String getDbCode() {
		return dbCode;
	}

	public void setDbCode(String dbCode) {
		this.dbCode = dbCode;
	}
	
	public String getDisName() {
		return disName;
	}

	public void setDisName(String disName) {
		this.disName = disName;
	}

    public String getApplyId() {
		return applyId;
	}

	public void setApplyId(String applyId) {
		this.applyId = applyId== null ? null : applyId.trim();
	}
	
	public String getDataType() {
		return dataType;
	}

	public void setDataType(String dataType) {
		this.dataType = dataType;
	}
	
	public String getIsMask() {
        return isMask;
    }

    public void setIsMask(String isMask) {
        this.isMask = isMask;
    }
	
	public String getMaskRule() {
		return maskRule;
	}

	public void setMaskRule(String maskRule) {
		this.maskRule = maskRule;
	}

	public String getDataRule() {
		return dataRule;
	}

	public void setDataRule(String dataRule) {
		this.dataRule = dataRule;
	}

    public String getTableId() {
		return tableId;
	}

	public void setTableId(String tableId) {
		this.tableId = tableId== null ? null : tableId.trim();
	}
	
	
	
}
