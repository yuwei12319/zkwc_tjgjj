package com.zhhr.vo;

import org.springframework.format.annotation.DateTimeFormat;

import java.util.Date;

/**扫描结果回显的bean
 * @author zhhr
 *
 */
public class SyncScanResultsBean {
	private String scanNo; //扫描任务编号
	private String scanTaskId; //扫描任务ID
	private String scanResultsId;//主键
	private String tableOwner;//表所有者
	private String tableName;//表名
	private String columnName;//列名
	private String elementId;//敏感匹配项id
	private String elementName;//敏感匹配项名称
	private String selectedAlgorithm;//选中的算法
	private String index_name;//索引名称

	public String getIndex_name() {
		return index_name;
	}

	public void setIndex_name(String index_name) {
		this.index_name = index_name;
	}

	public String getTablename_zh() {
		return tablename_zh;
	}

	public void setTablename_zh(String tablename_zh) {
		this.tablename_zh = tablename_zh;
	}

	public String getColname_zh() {
		return colname_zh;
	}

	public void setColname_zh(String colname_zh) {
		this.colname_zh = colname_zh;
	}

	public String getData_type() {
		return data_type;
	}

	public void setData_type(String data_type) {
		this.data_type = data_type;
	}

	public Integer getColseq() {
		return colseq;
	}

	public void setColseq(Integer colseq) {
		this.colseq = colseq;
	}

	public String getIs_key() {
		return is_key;
	}

	public void setIs_key(String is_key) {
		this.is_key = is_key;
	}

	public Integer getLength() {
		return length;
	}

	public void setLength(Integer length) {
		this.length = length;
	}

	public String getInit_value() {
		return init_value;
	}

	public void setInit_value(String init_value) {
		this.init_value = init_value;
	}

	public String getIs_null() {
		return is_null;
	}

	public void setIs_null(String is_null) {
		this.is_null = is_null;
	}

	private String securityRuleName;//算法名称
	private String attribute1;//算法名称
	private String attribute3;//敏感等级
	private String attribute4;//敏感类别
	private String attribute5;//审核状态
	private String attribute2;//data_scale小数位
	private String tablename_zh;//审核状态
	private String colname_zh;//字段中文名
	private String data_type;//数据类型
	private Integer colseq;//字段顺序号
	private String is_key;//是否主键
	private Integer length;//长度
	private String init_value;//初始值
	private String is_null;//字段可空“YES”不可空“NO”
	@DateTimeFormat(pattern="yyyy-MM-dd")
	private Date scanDate;//扫描日期
	private Integer status;//状态
	private Integer scanWay;//扫描方式
	@DateTimeFormat(pattern="yyyy-MM-dd")
	private Date startDate;//扫描起始日期
	@DateTimeFormat(pattern="yyyy-MM-dd")
	private Date endDate;//扫描结束日期
	
	private String sensitive;//显示所有，还是非敏感隐藏标示
	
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

	public String getAttribute2() {
		return attribute2;
	}

	public void setAttribute2(String attribute2) {
		this.attribute2 = attribute2;
	}
}
