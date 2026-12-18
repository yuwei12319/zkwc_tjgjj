package com.zhhr.entity;

import java.util.Date;

public class DesensitizeTask {

	/**主键标示*/
	private String desensitizeTaskId;
	/**任务名称*/
	private String name;
	/**状态:1:新建；2：已提交；3：审核未通过；4：审核通过；5：已受理；6：处理完成*/
	private Integer status;
	/**任务文件路径*/
	private String filePath;
	/**任务文件路径*/
	private String fileUrl;
	/**申请人UserId*/
	private String applyUserId;
	/**申请人名字*/
	private String applyName;
	/**审核人UserId*/
	private String auditUserId;
	/**审核人名字*/
	private String auditName;
	/**操作人ID*/
	private String opUserId;
	/**操作人名字*/
	private String opName;
	/**操作ID,对应具体的脱敏操作*/
	private String opId;
	/**创建时间*/
	private Date creationDt;
	/**最后更新时间*/
	private Date lastUpdateDt;
	/**审核驳回备注*/
	private String auditRemark;
	/**审批阶段:0未提交 1待审批人 2待操作用户 3可执行 4驳回*/
	private Integer auditStage;
	
	public Integer getAuditStage() {
		return auditStage;
	}
	public void setAuditStage(Integer auditStage) {
		this.auditStage = auditStage;
	}
	
	public String getDesensitizeTaskId() {
		return desensitizeTaskId;
	}
	public void setDesensitizeTaskId(String desensitizeTaskId) {
		this.desensitizeTaskId = desensitizeTaskId;
	}
	public String getName() {
		return name;
	}
	public void setName(String name) {
		this.name = name;
	}
	public Integer getStatus() {
		return status;
	}
	public void setStatus(Integer status) {
		this.status = status;
	}
	public String getFilePath() {
		return filePath;
	}
	public void setFilePath(String filePath) {
		this.filePath = filePath;
	}
	public String getFileUrl() {
		return fileUrl;
	}
	public void setFileUrl(String fileUrl) {
		this.fileUrl = fileUrl;
	}
	public String getApplyUserId() {
		return applyUserId;
	}
	public void setApplyUserId(String applyUserId) {
		this.applyUserId = applyUserId;
	}
	public String getApplyName() {
		return applyName;
	}
	public void setApplyName(String applyName) {
		this.applyName = applyName;
	}
	public String getAuditUserId() {
		return auditUserId;
	}
	public void setAuditUserId(String auditUserId) {
		this.auditUserId = auditUserId;
	}
	public String getAuditName() {
		return auditName;
	}
	public void setAuditName(String auditName) {
		this.auditName = auditName;
	}
	public String getOpUserId() {
		return opUserId;
	}
	public void setOpUserId(String opUserId) {
		this.opUserId = opUserId;
	}
	public String getOpName() {
		return opName;
	}
	public void setOpName(String opName) {
		this.opName = opName;
	}
	public String getOpId() {
		return opId;
	}
	public void setOpId(String opId) {
		this.opId = opId;
	}
	public Date getCreationDt() {
		return creationDt;
	}
	public void setCreationDt(Date creationDt) {
		this.creationDt = creationDt;
	}
	public Date getLastUpdateDt() {
		return lastUpdateDt;
	}
	public void setLastUpdateDt(Date lastUpdateDt) {
		this.lastUpdateDt = lastUpdateDt;
	}
	public String getAuditRemark() {
		return auditRemark;
	}
	public void setAuditRemark(String auditRemark) {
		this.auditRemark = auditRemark;
	}
	
	
}
