package com.zhhr.vo;

import java.util.Date;

import org.springframework.format.annotation.DateTimeFormat;


/**回显扫描配置的实体
 * @author zhhr
 *
 */
public class ScanTaskBean {
	private String scanTaskId;//扫描配置id
	private String scanTaskName;//扫描配置名称
	private String sourceName;//数据源名称
	private String sourceId;//数据源主键
	private String templateName;//模板名称
	private String templateId;//模板id
	private String tabowners;//表所属者
	private String createName;//操作员
	private String status;//执行状态
	private Integer scanWay;//扫描方式
	private Integer threadCount;//并行线程数
	private String scanNo;//扫描编号
	@DateTimeFormat(pattern ="yyyy-MM-dd")
	private Date startDate;//开始时间
	@DateTimeFormat(pattern ="yyyy-MM-dd")
	private Date endDate;//结束时间
	private String execuProgress;//执行进度
	private String executeCondition;//执行IP
	private String execuCompareProgress;//对比执行进度

	//zxs add
	private Date creationDate;//添加日期
	private String description;//描述
	private String userId;//用户id
	private Integer businessType;//列名称扫描，还是字段内容扫描；1字段内容 2列名称
	private String matchingColnames;//匹配字段列明通过英文的“,”分割
	private String attribute1;
	private String attribute2;
	private String attribute3;//MERGE合并标识

	private Integer compareStatus;//扫描结果与元数据对比_状态：0初始化；1执行中；2失败；3成功；4暂停；5停止；6禁用'

	private String compareRetmessage;//扫描结果与元数据对比_返回信息

	private Date compareStartDate;//扫描结果与元数据对比_开始时间

	private Date compareEndDate;//扫描结果与元数据对比_结束时间

	private Integer compareSumTotal;//扫描结果与元数据对比_总数

	private Integer compareCompleteTotal;//扫描结果与元数据对比_完成数
	/**
	 * 分行名称
	 */
	private String orgName;

	public String getExecuteCondition() {
		return executeCondition;
	}

	public void setExecuteCondition(String executeCondition) {
		this.executeCondition = executeCondition;
	}

	public String getExecuCompareProgress() {
		return execuCompareProgress;
	}

	public void setExecuCompareProgress(String execuCompareProgress) {
		this.execuCompareProgress = execuCompareProgress;
	}

	public Integer getCompareStatus() {
		return compareStatus;
	}

	public void setCompareStatus(Integer compareStatus) {
		this.compareStatus = compareStatus;
	}

	public String getCompareRetmessage() {
		return compareRetmessage;
	}

	public void setCompareRetmessage(String compareRetmessage) {
		this.compareRetmessage = compareRetmessage;
	}

	public Date getCompareStartDate() {
		return compareStartDate;
	}

	public void setCompareStartDate(Date compareStartDate) {
		this.compareStartDate = compareStartDate;
	}

	public Date getCompareEndDate() {
		return compareEndDate;
	}

	public void setCompareEndDate(Date compareEndDate) {
		this.compareEndDate = compareEndDate;
	}

	public Integer getCompareSumTotal() {
		return compareSumTotal;
	}

	public void setCompareSumTotal(Integer compareSumTotal) {
		this.compareSumTotal = compareSumTotal;
	}

	public Integer getCompareCompleteTotal() {
		return compareCompleteTotal;
	}

	public void setCompareCompleteTotal(Integer compareCompleteTotal) {
		this.compareCompleteTotal = compareCompleteTotal;
	}

	public String getAttribute1() {
		return attribute1;
	}
	public void setAttribute1(String attribute1) {
		this.attribute1 = attribute1;
	}
	public String getAttribute2() {
		return attribute2;
	}
	public void setAttribute2(String attribute2) {
		this.attribute2 = attribute2;
	}
	
	public String getAttribute3() {
		return attribute3;
	}
	public void setAttribute3(String attribute3) {
		this.attribute3 = attribute3;
	}
	//zxs add end 
	public String getScanTaskId() {
		return scanTaskId;
	}
	public void setScanTaskId(String scanTaskId) {
		this.scanTaskId = scanTaskId;
	}
	public String getTabowners() {
		return tabowners;
	}
	public void setTabowners(String tabowners) {
		this.tabowners = tabowners;
	}
	public String getScanTaskName() {
		return scanTaskName;
	}
	public void setScanTaskName(String scanTaskName) {
		this.scanTaskName = scanTaskName;
	}
	public String getSourceName() {
		return sourceName;
	}
	public void setSourceName(String sourceName) {
		this.sourceName = sourceName;
	}
	public String getSourceId() {
		return sourceId;
	}
	public void setSourceId(String sourceId) {
		this.sourceId = sourceId;
	}
	public String getTemplateName() {
		return templateName;
	}
	public void setTemplateName(String templateName) {
		this.templateName = templateName;
	}
	public String getTemplateId() {
		return templateId;
	}
	public void setTemplateId(String templateId) {
		this.templateId = templateId;
	}
	public String getCreateName() {
		return createName;
	}
	public void setCreateName(String createName) {
		this.createName = createName;
	}

	public String getStatus() {
		return status;
	}

	public void setStatus(String status) {
		this.status = status;
	}

	public Integer getScanWay() {
		return scanWay;
	}
	public void setScanWay(Integer scanWay) {
		this.scanWay = scanWay;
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
	public String getExecuProgress() {
		return execuProgress;
	}
	public void setExecuProgress(String execuProgress) {
		this.execuProgress = execuProgress;
	}
	public void setCreationDate(Date creationDate) {
		this.creationDate = creationDate;
	}
	public Date getCreationDate() {
		return creationDate;
	}
	public void setUserId(String userId) {
		this.userId = userId;
	}
	public String getUserId() {
		return userId;
	}
	public void setDescription(String description) {
		this.description = description;
	}
	public String getDescription() {
		return description;
	}
	public Integer getThreadCount() {
		return threadCount;
	}
	public void setThreadCount(Integer threadCount) {
		this.threadCount = threadCount;
	}
	public String getScanNo() {
		return scanNo;
	}
	public void setScanNo(String scanNo) {
		this.scanNo = scanNo;
	}
	public void setBusinessType(Integer businessType) {
		this.businessType = businessType;
	}
	public Integer getBusinessType() {
		return businessType;
	}
	public void setMatchingColnames(String matchingColnames) {
		this.matchingColnames = matchingColnames;
	}
	public String getMatchingColnames() {
		return matchingColnames;
	}

	public String getOrgName() {
		return orgName;
	}

	public void setOrgName(String orgName) {
		this.orgName = orgName;
	}
}
