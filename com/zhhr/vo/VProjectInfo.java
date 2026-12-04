package com.zhhr.vo;

public class VProjectInfo {
    String id ;//京征程系统id，⾃增唯⼀
    String projectCode ;//项⽬编号
    String projectName ;//项⽬名称
    String projectType;// 项⽬等级 1-A级； 2-B级；3-C级； 4-D级；
    String rsvStr2 ;//SA
    String testManager;//测试经理
    String testPrincipal;//测试负责⼈
    String exploitPrincipal;//开发负责⼈
    String technicalManager;//技术经理
    String planStartDate;//计划开始时间（yyyy-MMdd）
    String planEndDate ;//计划结束时间（yyyy-MMdd）
    String classId ;//类别
    String statusId ;//状态
    String parentProjectCode;//⽗级项⽬编码
    String pmoLeaderCode;//PMO组长编码
    String endDate;//结项日期

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getProjectCode() {
        return projectCode;
    }

    public void setProjectCode(String projectCode) {
        this.projectCode = projectCode;
    }

    public String getProjectName() {
        return projectName;
    }

    public void setProjectName(String projectName) {
        this.projectName = projectName;
    }

    public String getProjectType() {
        return projectType;
    }

    public void setProjectType(String projectType) {
        this.projectType = projectType;
    }

    public String getRsvStr2() {
        return rsvStr2;
    }

    public void setRsvStr2(String rsvStr2) {
        this.rsvStr2 = rsvStr2;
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

    public String getEndDate() {
        return endDate;
    }

    public void setEndDate(String endDate) {
        this.endDate = endDate;
    }
}
