package com.zhhr.entity;

public class ABasProinfo {
    private Integer id;

    private String xmcode;

    private String xmname;

    private String remarks;

    private String createname;

    private String createtime;

    private String proStatus;

	String jzc_id ;//京征程系统id，自增唯一
	String projectType;// 项目等级 1-A级； 2-B级；3-C级； 4-D级；
	String rsvStr2_SA ;//SA
	String testManager;//测试经理
	String testPrincipal;//测试负责人
	String exploitPrincipal;//开发负责人
	String technicalManager;//技术经理
	String planStartDate;//计划开始时间（yyyy-MMdd）
	String planEndDate ;//计划结束时间（yyyy-MMdd）
	String classId ;//类别
	String statusId ;//状态
	String parentProjectCode;//父级项目编码
	String pmoLeaderCode;//PMO组长编码
	String endDate;//结项日期

	public String getJzc_id() {
		return jzc_id;
	}

	public void setJzc_id(String jzc_id) {
		this.jzc_id = jzc_id;
	}

	public String getProjectType() {
		return projectType;
	}

	public void setProjectType(String projectType) {
		this.projectType = projectType;
	}

	public String getRsvStr2_SA() {
		return rsvStr2_SA;
	}

	public void setRsvStr2_SA(String rsvStr2_SA) {
		this.rsvStr2_SA = rsvStr2_SA;
	}

	public String getTestManager() {
		return testManager;
	}

	public void setTestManager(String testManager) {
		this.testManager = testManager;
	}

	public String getTestPrincipal() {
		return testPrincipal;
	}

	public void setTestPrincipal(String testPrincipal) {
		this.testPrincipal = testPrincipal;
	}

	public String getExploitPrincipal() {
		return exploitPrincipal;
	}

	public void setExploitPrincipal(String exploitPrincipal) {
		this.exploitPrincipal = exploitPrincipal;
	}

	public String getTechnicalManager() {
		return technicalManager;
	}

	public void setTechnicalManager(String technicalManager) {
		this.technicalManager = technicalManager;
	}

	public String getPlanStartDate() {
		return planStartDate;
	}

	public void setPlanStartDate(String planStartDate) {
		this.planStartDate = planStartDate;
	}

	public String getPlanEndDate() {
		return planEndDate;
	}

	public void setPlanEndDate(String planEndDate) {
		this.planEndDate = planEndDate;
	}

	public String getClassId() {
		return classId;
	}

	public void setClassId(String classId) {
		this.classId = classId;
	}

	public String getStatusId() {
		return statusId;
	}

	public void setStatusId(String statusId) {
		this.statusId = statusId;
	}

	public String getParentProjectCode() {
		return parentProjectCode;
	}

	public void setParentProjectCode(String parentProjectCode) {
		this.parentProjectCode = parentProjectCode;
	}

	public String getPmoLeaderCode() {
		return pmoLeaderCode;
	}

	public void setPmoLeaderCode(String pmoLeaderCode) {
		this.pmoLeaderCode = pmoLeaderCode;
	}

	public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getXmcode() {
        return xmcode;
    }

    public void setXmcode(String xmcode) {
        this.xmcode = xmcode == null ? null : xmcode.trim();
    }

    public String getXmname() {
        return xmname;
    }

    public void setXmname(String xmname) {
        this.xmname = xmname == null ? null : xmname.trim();
    }

    public String getRemarks() {
        return remarks;
    }

    public void setRemarks(String remarks) {
        this.remarks = remarks == null ? null : remarks.trim();
    }

    public String getCreatename() {
        return createname;
    }

    public void setCreatename(String createname) {
        this.createname = createname == null ? null : createname.trim();
    }

    @Override
	public int hashCode() {
		final int prime = 31;
		int result = 1;
		result = prime * result
				+ ((createname == null) ? 0 : createname.hashCode());
		result = prime * result + ((id == null) ? 0 : id.hashCode());
		result = prime * result
				+ ((proStatus == null) ? 0 : proStatus.hashCode());
		result = prime * result + ((remarks == null) ? 0 : remarks.hashCode());
		result = prime * result + ((xmcode == null) ? 0 : xmcode.hashCode());
		result = prime * result + ((xmname == null) ? 0 : xmname.hashCode());
		return result;
	}

	@Override
	public boolean equals(Object obj) {
		if (this == obj)
			return true;
		if (obj == null)
			return false;
		if (getClass() != obj.getClass())
			return false;
		ABasProinfo other = (ABasProinfo) obj;
		if (createname == null) {
			if (other.createname != null)
				return false;
		} else if (!createname.equals(other.createname))
			return false;
		if (id == null) {
			if (other.id != null)
				return false;
		} else if (!id.equals(other.id))
			return false;
		if (proStatus == null) {
			if (other.proStatus != null)
				return false;
		} else if (!proStatus.equals(other.proStatus))
			return false;
		if (remarks == null) {
			if (other.remarks != null)
				return false;
		} else if (!remarks.equals(other.remarks))
			return false;
		if (xmcode == null) {
			if (other.xmcode != null)
				return false;
		} else if (!xmcode.equals(other.xmcode))
			return false;
		if (xmname == null) {
			if (other.xmname != null)
				return false;
		} else if (!xmname.equals(other.xmname))
			return false;
		return true;
	}

	public String getCreatetime() {
        return createtime;
    }

    public void setCreatetime(String createtime) {
        this.createtime = createtime == null ? null : createtime.trim();
    }

    public String getProStatus() {
        return proStatus;
    }

    public void setProStatus(String proStatus) {
        this.proStatus = proStatus == null ? null : proStatus.trim();
    }

	public String getEndDate() {
		return endDate;
	}

	public void setEndDate(String endDate) {
		this.endDate = endDate;
	}
}