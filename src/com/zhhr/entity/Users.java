package com.zhhr.entity;

import java.io.Serializable;
import java.util.Date;
import java.util.List;
import java.util.Map;

public class Users implements Serializable {
	/**
	 * 
	 */
	private static final long serialVersionUID = 1L;
	private UserGroupRelational userGroupRelational;
	public Map<String, String> getTaskColMap() {
		return taskColMap;
	}

	public void setTaskColMap(Map<String, String> taskColMap) {
		this.taskColMap = taskColMap;
	}

	public Map<String, String> getTableTaskColMap() {
		return tableTaskColMap;
	}

	public void setTableTaskColMap(Map<String, String> tableTaskColMap) {
		this.tableTaskColMap = tableTaskColMap;
	}

	private Map<String,String> map;
	private String sourceTargetId;
	private String sourceOrTargetName;
	private String type;
	
	public String[] getUserIdss() {
		return userIdss;
	}

	public void setUserIdss(String[] userIdss) {
		this.userIdss = userIdss;
	}

	private List<String> userIdList;//用户IDs
	
	private String userIds;//用户IDs
	
	private String[]userIdss;//用户IDs
	
	private Account account;
	
	
	public Account getAccount() {
		return account;
	}

	public void setAccount(Account account) {
		this.account = account;
	}

	public String getUserIds() {
		return userIds;
	}

	public void setUserIds(String userIds) {
		this.userIds = userIds;
	}

	public List<String> getUserIdList() {
		return userIdList;
	}

	public void setUserIdList(List<String> userIdList) {
		this.userIdList = userIdList;
	}

	private List<String> bj_roles;
	
	
	public List<String> getBj_roles() {
		return bj_roles;
	}

	public void setBj_roles(List<String> bjRoles) {
		bj_roles = bjRoles;
	}

	//主任务列信息Map
	private Map<String,String> taskColMap;
	//表任务列信息Map
	private Map<String,String> tableTaskColMap;
	
	
    public String getSourceTargetId() {
		return sourceTargetId;
	}

	public void setSourceTargetId(String sourceTargetId) {
		this.sourceTargetId = sourceTargetId;
	}

	public String getSourceOrTargetName() {
		return sourceOrTargetName;
	}

	public void setSourceOrTargetName(String sourceOrTargetName) {
		this.sourceOrTargetName = sourceOrTargetName;
	}

	private String userId;

    private String userLogin;

    private String userPassword;

    private String userName;

    private String userEmail;

    private String userPhone;

    private Date startDate;

    private Date endDate;

    private String customerName;

    private String createdBy;

    private Date creationDate;

    private String lastUpdatedBy;

    private Date lastUpdateDate;

    private String ipAddress;

    private String description;

    private String status;

    private String changetemplate;

    private String attribute1;

    private String attribute2;

    private String attribute3;

    private String attribute4;

    private String attribute5;

    private String attribute6;

    private String attribute7;

    private String attribute8;

    private String attribute9;

    private String attribute10;
    
    private String groupattribute1;

    private String groupattribute2;

    private String groupattribute3;

    private String groupattribute4;
    
    private String groupattribute5;
    
    //北京银行安全认证返回码
    private String resultCode;
  //北京银行安全认证返信息
    private String message;
    

    public String getResultCode() {
		return resultCode;
	}

	public void setResultCode(String resultCode) {
		this.resultCode = resultCode;
	}

	public String getMessage() {
		return message;
	}

	public void setMessage(String message) {
		this.message = message;
	}

	public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId == null ? null : userId.trim();
    }

    public String getUserLogin() {
        return userLogin;
    }

    public void setUserLogin(String userLogin) {
        this.userLogin = userLogin == null ? null : userLogin.trim();
    }

    public String getUserPassword() {
        return userPassword;
    }

    public void setUserPassword(String userPassword) {
        this.userPassword = userPassword == null ? null : userPassword.trim();
    }

    public String getUserName() {
        return userName;
    }

    public void setUserName(String userName) {
        this.userName = userName == null ? null : userName.trim();
    }

    public String getUserEmail() {
        return userEmail;
    }

    public void setUserEmail(String userEmail) {
        this.userEmail = userEmail == null ? null : userEmail.trim();
    }

    public String getUserPhone() {
        return userPhone;
    }

    public void setUserPhone(String userPhone) {
        this.userPhone = userPhone == null ? null : userPhone.trim();
    }

    public Date getStartDate() {
        return startDate;
    }

    public void setStartDate(Date startDate) {
        this.startDate = startDate;
    }

    public Date getEndDate() {
        return endDate;
    }

    public void setEndDate(Date endDate) {
        this.endDate = endDate;
    }

    public String getCustomerName() {
        return customerName;
    }

    public void setCustomerName(String customerName) {
        this.customerName = customerName == null ? null : customerName.trim();
    }

    public String getCreatedBy() {
        return createdBy;
    }

    public void setCreatedBy(String createdBy) {
        this.createdBy = createdBy == null ? null : createdBy.trim();
    }

    public Date getCreationDate() {
        return creationDate;
    }

    public void setCreationDate(Date creationDate) {
        this.creationDate = creationDate;
    }

    public String getLastUpdatedBy() {
        return lastUpdatedBy;
    }

    public void setLastUpdatedBy(String lastUpdatedBy) {
        this.lastUpdatedBy = lastUpdatedBy == null ? null : lastUpdatedBy.trim();
    }

    public Date getLastUpdateDate() {
        return lastUpdateDate;
    }

    public void setLastUpdateDate(Date lastUpdateDate) {
        this.lastUpdateDate = lastUpdateDate;
    }

    public String getIpAddress() {
        return ipAddress;
    }

    public void setIpAddress(String ipAddress) {
        this.ipAddress = ipAddress == null ? null : ipAddress.trim();
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description == null ? null : description.trim();
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status == null ? null : status.trim();
    }

    public String getChangetemplate() {
        return changetemplate;
    }

    public void setChangetemplate(String changetemplate) {
        this.changetemplate = changetemplate == null ? null : changetemplate.trim();
    }

    public String getAttribute1() {
        return attribute1;
    }

    public void setAttribute1(String attribute1) {
        this.attribute1 = attribute1 == null ? null : attribute1.trim();
    }

    public String getAttribute2() {
        return attribute2;
    }

    public void setAttribute2(String attribute2) {
        this.attribute2 = attribute2 == null ? null : attribute2.trim();
    }

    public String getAttribute3() {
        return attribute3;
    }

    public void setAttribute3(String attribute3) {
        this.attribute3 = attribute3 == null ? null : attribute3.trim();
    }

    public String getAttribute4() {
        return attribute4;
    }

    public void setAttribute4(String attribute4) {
        this.attribute4 = attribute4 == null ? null : attribute4.trim();
    }

    public String getAttribute5() {
        return attribute5;
    }

    public void setAttribute5(String attribute5) {
        this.attribute5 = attribute5 == null ? null : attribute5.trim();
    }

    public String getAttribute6() {
        return attribute6;
    }

    public void setAttribute6(String attribute6) {
        this.attribute6 = attribute6 == null ? null : attribute6.trim();
    }

    public String getAttribute7() {
        return attribute7;
    }

    public void setAttribute7(String attribute7) {
        this.attribute7 = attribute7 == null ? null : attribute7.trim();
    }

    public String getAttribute8() {
        return attribute8;
    }

    public void setAttribute8(String attribute8) {
        this.attribute8 = attribute8 == null ? null : attribute8.trim();
    }

    public String getAttribute9() {
        return attribute9;
    }

    public void setAttribute9(String attribute9) {
        this.attribute9 = attribute9 == null ? null : attribute9.trim();
    }

    public String getAttribute10() {
        return attribute10;
    }
    /**
     * 存储token
     * @param attribute10
     */
    public void setAttribute10(String attribute10) {
        this.attribute10 = attribute10 == null ? null : attribute10.trim();
    }

	public void setUserGroupRelational(UserGroupRelational userGroupRelational) {
		this.userGroupRelational = userGroupRelational;
	}

	public UserGroupRelational getUserGroupRelational() {
		return userGroupRelational;
	}

	public void setMap(Map<String,String> map) {
		this.map = map;
	}

	public Map<String,String> getMap() {
		return map;
	}

	public void setType(String type) {
		this.type = type;
	}

	public String getType() {
		return type;
	}
	
	 public String getGroupattribute1() {
	        return groupattribute1;
	    }

	    public void setGroupattribute1(String groupattribute1) {
	        this.groupattribute1 = groupattribute1 == null ? null : groupattribute1.trim();
	    }

	    public String getGroupattribute2() {
	        return groupattribute2;
	    }

	    public void setGroupattribute2(String groupattribute2) {
	        this.groupattribute2 = groupattribute2 == null ? null : groupattribute2.trim();
	    }

	    public String getGroupattribute3() {
	        return groupattribute3;
	    }

	    public void setGroupattribute3(String groupattribute3) {
	        this.groupattribute3 = groupattribute3 == null ? null : groupattribute3.trim();
	    }

	    public String getGroupattribute4() {
	        return groupattribute4;
	    }

	    public void setGroupattribute4(String groupattribute4) {
	        this.groupattribute4 = groupattribute4 == null ? null : groupattribute4.trim();
	    }
	    
	    public String getGroupattribute5() {
	        return groupattribute5;
	    }

	    public void setGroupattribute5(String groupattribute5) {
	        this.groupattribute5 = groupattribute5 == null ? null : groupattribute5.trim();
	    }
}


