package com.zhhr.vo;

import java.util.Date;

import org.springframework.format.annotation.DateTimeFormat;

/**扫描结果回显的bean
 * @author zhhr
 *
 */
public class ScanResultsBean {
	private String scanNo; //扫描任务编号
	private String scanTaskId; //扫描任务ID
	private String scanResultsId;//主键
	private String tableOwner;//表所有者
	private String tableName;//表名
	private String columnName;//列名
	private String elementId;//敏感匹配项id
	private String elementName;//敏感匹配项名称
	private String selectedAlgorithm;//选中的算法
	private String securityRuleName;//算法名称
	private String attribute1;//算法名称
	private String attribute3;//敏感等级
	private String attribute4;//敏感类别
	private String attribute5;//审核状态
	private Integer searchedCriteria;//导数单导入序列号
	@DateTimeFormat(pattern="yyyy-MM-dd")
	private Date scanDate;//扫描日期
	private Integer status;//状态
	private Integer scanWay;//扫描方式
	@DateTimeFormat(pattern="yyyy-MM-dd")
	private Date startDate;//扫描起始日期
	@DateTimeFormat(pattern="yyyy-MM-dd")
	private Date endDate;//扫描结束日期
	
	private String sensitive;//显示所有，还是非敏感隐藏标示

	public Integer getSearchedCriteria() {
		return searchedCriteria;
	}

	public void setSearchedCriteria(Integer searchedCriteria) {
		this.searchedCriteria = searchedCriteria;
	}

	public String getSensitive() {
		return sensitive;
	}
	public void setSensitive(String sensitive) {
		this.sensitive = sensitive;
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
	public String getScanResultsId() {
		return scanResultsId;
	}
	public void setScanResultsId(String scanResultsId) {
		this.scanResultsId = scanResultsId;
	}
	public String getTableOwner() {
		return tableOwner;
	}
	public void setTableOwner(String tableOwner) {
		this.tableOwner = tableOwner;
	}
	public String getTableName() {
		return tableName;
	}
	public void setTableName(String tableName) {
		this.tableName = tableName;
	}
	public String getColumnName() {
		return columnName;
	}
	public void setColumnName(String columnName) {
		this.columnName = columnName;
	}
	public String getElementId() {
		return elementId;
	}
	public void setElementId(String elementId) {
		this.elementId = elementId;
	}
	public String getElementName() {
		return elementName;
	}
	public void setElementName(String elementName) {
		this.elementName = elementName;
	}
	public String getSelectedAlgorithm() {
		return selectedAlgorithm;
	}
	public void setSelectedAlgorithm(String selectedAlgorithm) {
		this.selectedAlgorithm = selectedAlgorithm;
	}
	public String getSecurityRuleName() {
		return securityRuleName;
	}
	public void setSecurityRuleName(String securityRuleName) {
		this.securityRuleName = securityRuleName;
	}
	public Date getScanDate() {
		return scanDate;
	}
	public void setScanDate(Date scanDate) {
		this.scanDate = scanDate;
	}
	public Integer getStatus() {
		return status;
	}
	public void setStatus(Integer status) {
		this.status = status;
	}
	public Integer getScanWay() {
		return scanWay;
	}
	public void setScanWay(Integer scanWay) {
		this.scanWay = scanWay;
	}
	public String getScanTaskId() {
		return scanTaskId;
	}
	public void setScanTaskId(String scanTaskId) {
		this.scanTaskId = scanTaskId;
	}
	public String getScanNo() {
		return scanNo;
	}
	public void setScanNo(String scanNo) {
		this.scanNo = scanNo;
	}
	public String getAttribute1() {
		return attribute1;
	}
	public void setAttribute1(String attribute1) {
		this.attribute1 = attribute1;
	}
	public String getAttribute3() {
		return attribute3;
	}
	public void setAttribute3(String attribute3) {
		this.attribute3 = attribute3;
	}
	public String getAttribute4() {
		return attribute4;
	}
	public void setAttribute4(String attribute4) {
		this.attribute4 = attribute4;
	}
	public String getAttribute5() {
		return attribute5;
	}
	public void setAttribute5(String attribute5) {
		this.attribute5 = attribute5;
	}
	
}
