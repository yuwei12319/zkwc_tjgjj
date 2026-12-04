package com.zhhr.vo;

/**
 * 脱敏列信息
 * @author yuwei
 *
 *Jan 11, 2017 2:49:46 PM
 */
public class MaskCol {
	
	private String  tableOwner;//表用户
	private String  tableName;//表名
	private String  targetTableOwner;//目标表所有者
	private String  targetTableName;//目标表名
	private String  columnName;//列名
	private String  templateId;//模版id
	private String  elementId;//敏感项id
	private String  securityRuleId;//算法id
	private int  dataLength;//算法id
	/**
	 * @return the tableOwner
	 */
	public String getTableOwner() {
		return tableOwner;
	}
	/**
	 * @param tableOwner the tableOwner to set
	 */
	public void setTableOwner(String tableOwner) {
		this.tableOwner = tableOwner;
	}
	/**
	 * @return the tableName
	 */
	public String getTableName() {
		return tableName;
	}
	/**
	 * @param tableName the tableName to set
	 */
	public void setTableName(String tableName) {
		this.tableName = tableName;
	}
	/**
	 * @return the targetTableOwner
	 */
	public String getTargetTableOwner() {
		return targetTableOwner;
	}
	/**
	 * @param targetTableOwner the targetTableOwner to set
	 */
	public void setTargetTableOwner(String targetTableOwner) {
		this.targetTableOwner = targetTableOwner;
	}
	/**
	 * @return the targetTableName
	 */
	public String getTargetTableName() {
		return targetTableName;
	}
	/**
	 * @param targetTableName the targetTableName to set
	 */
	public void setTargetTableName(String targetTableName) {
		this.targetTableName = targetTableName;
	}
	/**
	 * @return the columnName
	 */
	public String getColumnName() {
		return columnName;
	}
	/**
	 * @param columnName the columnName to set
	 */
	public void setColumnName(String columnName) {
		this.columnName = columnName;
	}
	/**
	 * @return the templateId
	 */
	public String getTemplateId() {
		return templateId;
	}
	/**
	 * @param templateId the templateId to set
	 */
	public void setTemplateId(String templateId) {
		this.templateId = templateId;
	}
	/**
	 * @return the elementId
	 */
	public String getElementId() {
		return elementId;
	}
	/**
	 * @param elementId the elementId to set
	 */
	public void setElementId(String elementId) {
		this.elementId = elementId;
	}
	/**
	 * @return the securityRuleId
	 */
	public String getSecurityRuleId() {
		return securityRuleId;
	}
	/**
	 * @param securityRuleId the securityRuleId to set
	 */
	public void setSecurityRuleId(String securityRuleId) {
		this.securityRuleId = securityRuleId;
	}
	public int getDataLength() {
		return dataLength;
	}
	public void setDataLength(int dataLength) {
		this.dataLength = dataLength;
	}
	

}
