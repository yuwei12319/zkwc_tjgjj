package com.zhhr.vo;

import java.util.Date;

public class ScanTimedVo {
	 //定时任务部分
    private String exec_mode;
    private String timed_id;
	private int exec_type;
	private String start_time;
	private String end_time;
	private String exec_time1;
	private String exec_time2;
	private String cron_expression;
	private String extend01;
	private String extend02;
	private String extend03;
	private String allTab;
	
	//zxs add  2017-03-10
	private Integer scanNameWf;//0全表   1数据量
    public Integer getScanNameWf() {
		return scanNameWf;
	}

	public void setScanNameWf(Integer scanNameWf) {
		this.scanNameWf = scanNameWf;
	}
	private Integer mateNameWf;
	//zxs add end 2017-03-10
	private String scanTaskId;

    private String scanTaskName;

    private String sourceTargetId;

    private String templateId;

    private Integer configWay;

    private Integer scanWay;

    private Integer scanType;//1:数据库 2文件

    private Date lastUpdateDate;

    private String lastUpdatedBy;

    private Date creationDate;

    private String createdBy;

    private Integer status;

    private String retmessage;

    private Date startDate;

    private Date endDate;

    private Integer sumTotal;

    private Integer completeTotal;

    private String tabowners;

    private Integer scanCount;

    private Integer scanNumber;

    private String scanNo;

    private Integer scanRate;

    private String description;

    private String attribute8;

    private String attribute7;

    private String attribute6;

    private String attribute5;

    private String attribute4;

    private String attribute3;

    private String attribute2;

    private String attribute1;

    private String attribute9;

    private String attribute10;

    private Integer threadCount;

    private Integer executeCount;

    private String executeCondition;
    private Integer businessType;
    private String matchingColnames;
    private String scanTaskHisId;//任务历史ID

    public String getScanTaskHisId() {
		return scanTaskHisId;
	}

	public void setScanTaskHisId(String scanTaskHisId) {
		this.scanTaskHisId = scanTaskHisId;
	}

	public String getScanTaskId() {
        return scanTaskId;
    }

    public void setScanTaskId(String scanTaskId) {
        this.scanTaskId = scanTaskId == null ? null : scanTaskId.trim();
    }

    public String getScanTaskName() {
        return scanTaskName;
    }

    public void setScanTaskName(String scanTaskName) {
        this.scanTaskName = scanTaskName == null ? null : scanTaskName.trim();
    }

    public String getSourceTargetId() {
        return sourceTargetId;
    }

    public void setSourceTargetId(String sourceTargetId) {
        this.sourceTargetId = sourceTargetId == null ? null : sourceTargetId.trim();
    }

    public String getTemplateId() {
        return templateId;
    }

    public void setTemplateId(String templateId) {
        this.templateId = templateId == null ? null : templateId.trim();
    }

    public Integer getConfigWay() {
        return configWay;
    }

    public void setConfigWay(Integer configWay) {
        this.configWay = configWay;
    }

    public Integer getScanWay() {
        return scanWay;
    }

    public void setScanWay(Integer scanWay) {
        this.scanWay = scanWay;
    }
    /**
     * 1.通过数据扫描
	2.通过列名扫描
     * @return
     */
    public Integer getScanType() {
        return scanType;
    }
    /**
     * 1.通过数据扫描
	2.通过列名扫描
     * @return
     */
    public void setScanType(Integer scanType) {
        this.scanType = scanType;
    }

    public Date getLastUpdateDate() {
        return lastUpdateDate;
    }

    public void setLastUpdateDate(Date lastUpdateDate) {
        this.lastUpdateDate = lastUpdateDate;
    }

    public String getLastUpdatedBy() {
        return lastUpdatedBy;
    }

    public void setLastUpdatedBy(String lastUpdatedBy) {
        this.lastUpdatedBy = lastUpdatedBy == null ? null : lastUpdatedBy.trim();
    }

    public Date getCreationDate() {
        return creationDate;
    }

    public void setCreationDate(Date creationDate) {
        this.creationDate = creationDate;
    }

    public String getCreatedBy() {
        return createdBy;
    }

    public void setCreatedBy(String createdBy) {
        this.createdBy = createdBy == null ? null : createdBy.trim();
    }
    /**
     * 状态：0初始化；1执行中；2失败；3成功；4暂停；5停止；6禁用,9完成
     * @param status
     */
    public Integer getStatus() {
        return status;
    }

   /**
    * 状态：0初始化；1执行中；2失败；3成功；4暂停；5停止；6禁用,9完成
    * @param status
    */
    
    public void setStatus(Integer status) {
        this.status = status;
    }

    public String getRetmessage() {
        return retmessage;
    }

    public void setRetmessage(String retmessage) {
        this.retmessage = retmessage == null ? null : retmessage.trim();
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

    public Integer getSumTotal() {
        return sumTotal;
    }

    public void setSumTotal(Integer sumTotal) {
        this.sumTotal = sumTotal;
    }

    public Integer getCompleteTotal() {
        return completeTotal;
    }

    public void setCompleteTotal(Integer completeTotal) {
        this.completeTotal = completeTotal;
    }

    public String getTabowners() {
        return tabowners;
    }

    public void setTabowners(String tabowners) {
        this.tabowners = tabowners == null ? null : tabowners.trim();
    }

    public Integer getScanCount() {
        return scanCount;
    }

    public void setScanCount(Integer scanCount) {
        this.scanCount = scanCount;
    }

    public Integer getScanNumber() {
        return scanNumber;
    }

    public void setScanNumber(Integer scanNumber) {
        this.scanNumber = scanNumber;
    }

    public String getScanNo() {
        return scanNo;
    }

    public void setScanNo(String scanNo) {
        this.scanNo = scanNo == null ? null : scanNo.trim();
    }

    public Integer getScanRate() {
        return scanRate;
    }

    public void setScanRate(Integer scanRate) {
        this.scanRate = scanRate;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description == null ? null : description.trim();
    }

    public String getAttribute8() {
        return attribute8;
    }

    public void setAttribute8(String attribute8) {
        this.attribute8 = attribute8 == null ? null : attribute8.trim();
    }

    public String getAttribute7() {
        return attribute7;
    }

    public void setAttribute7(String attribute7) {
        this.attribute7 = attribute7 == null ? null : attribute7.trim();
    }

    public String getAttribute6() {
        return attribute6;
    }

    public void setAttribute6(String attribute6) {
        this.attribute6 = attribute6 == null ? null : attribute6.trim();
    }

    public String getAttribute5() {
        return attribute5;
    }

    public void setAttribute5(String attribute5) {
        this.attribute5 = attribute5 == null ? null : attribute5.trim();
    }

    public String getAttribute4() {
        return attribute4;
    }

    public void setAttribute4(String attribute4) {
        this.attribute4 = attribute4 == null ? null : attribute4.trim();
    }

    public String getAttribute3() {
        return attribute3;
    }

    public void setAttribute3(String attribute3) {
        this.attribute3 = attribute3 == null ? null : attribute3.trim();
    }

    public String getAttribute2() {
        return attribute2;
    }

    public void setAttribute2(String attribute2) {
        this.attribute2 = attribute2 == null ? null : attribute2.trim();
    }

    public String getAttribute1() {
        return attribute1;
    }

    public void setAttribute1(String attribute1) {
        this.attribute1 = attribute1 == null ? null : attribute1.trim();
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

    public void setAttribute10(String attribute10) {
        this.attribute10 = attribute10 == null ? null : attribute10.trim();
    }

    public Integer getThreadCount() {
        return threadCount;
    }

    public void setThreadCount(Integer threadCount) {
        this.threadCount = threadCount;
    }

    public Integer getExecuteCount() {
        return executeCount;
    }

    public void setExecuteCount(Integer executeCount) {
        this.executeCount = executeCount;
    }

    public String getExecuteCondition() {
        return executeCondition;
    }

    public void setExecuteCondition(String executeCondition) {
        this.executeCondition = executeCondition == null ? null : executeCondition.trim();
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

	public void setMateNameWf(Integer mateNameWf) {
		this.mateNameWf = mateNameWf;
	}

	public Integer getMateNameWf() {
		return mateNameWf;
	}

	public String getExec_mode() {
		return exec_mode;
	}

	public void setExec_mode(String exec_mode) {
		this.exec_mode = exec_mode;
	}

	public String getTimed_id() {
		return timed_id;
	}

	public void setTimed_id(String timed_id) {
		this.timed_id = timed_id;
	}

	public int getExec_type() {
		return exec_type;
	}

	public void setExec_type(int exec_type) {
		this.exec_type = exec_type;
	}

	public String getStart_time() {
		return start_time;
	}

	public void setStart_time(String start_time) {
		this.start_time = start_time;
	}

	public String getEnd_time() {
		return end_time;
	}

	public void setEnd_time(String end_time) {
		this.end_time = end_time;
	}

	public String getExec_time1() {
		return exec_time1;
	}

	public void setExec_time1(String exec_time1) {
		this.exec_time1 = exec_time1;
	}

	public String getExec_time2() {
		return exec_time2;
	}

	public void setExec_time2(String exec_time2) {
		this.exec_time2 = exec_time2;
	}

	public String getCron_expression() {
		return cron_expression;
	}

	public void setCron_expression(String cron_expression) {
		this.cron_expression = cron_expression;
	}

	public String getExtend01() {
		return extend01;
	}

	public void setExtend01(String extend01) {
		this.extend01 = extend01;
	}

	public String getExtend02() {
		return extend02;
	}

	public void setExtend02(String extend02) {
		this.extend02 = extend02;
	}

	public String getExtend03() {
		return extend03;
	}

	public void setExtend03(String extend03) {
		this.extend03 = extend03;
	}

	public String getAllTab() {
		return allTab;
	}

	public void setAllTab(String allTab) {
		this.allTab = allTab;
	}
	
}
