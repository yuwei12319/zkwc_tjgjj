package com.zhhr.vo;

import java.util.Date;

public class ApplyColBean {
	
	private String  applyColId;
	private String  code;
	private String  dbCode;
	private String  disName;
	private String  dataType; 
	private String  isMask;
	private String  maskRule;
	private String  applyId;
	private String  dataRule;
	private String  tableId;
	
	
	public String getApplyColId() {
        return applyColId;
    }

    public void setApplyColId(String applyColId) {
        this.applyColId = applyColId  == null ? null : applyColId.trim();
    }
    
    public String getDbCode() {
		return dbCode;
	}

	public void setDbCode(String dbCode) {
		this.dbCode = dbCode;
	}
	
	public String getCode() {
		return code;
	}

	public void setCode(String code) {
		this.code = code;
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
