package com.zhhr.entity;

import java.util.Date;

public class MsLog {
	
	private String  id;
	private Date    optDate;
	private String  optUser;
	private String  applyNo; 
	private String  applyType;
	private String  optFlag;
	private String  delFlag;
	
	
	public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id  == null ? null : id.trim();
    }
    
    public Date getOptDate() {
		return optDate;
	}

	public void setOptDate(Date optDate) {
		this.optDate = optDate;
	}
	
	public String getOptUser() {
		return optUser;
	}

	public void setOptUser(String optUser) {
		this.optUser = optUser;
	}

    public String getApplyNo() {
		return applyNo;
	}

	public void setApplyNo(String applyNo) {
		this.applyNo = applyNo== null ? null : applyNo.trim();
	}
	
	public String getApplyType() {
		return applyType;
	}

	public void setApplyType(String applyType) {
		this.applyType = applyType;
	}
	
	public String getOptFlag() {
        return optFlag;
    }

    public void setOptFlag(String optFlag) {
        this.optFlag = optFlag;
    }
	
	public String getDelFlag() {
		return delFlag;
	}

	public void setDelFlag(String delFlag) {
		this.delFlag = delFlag;
	}
	
	
	
}
