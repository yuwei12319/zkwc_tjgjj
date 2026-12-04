package com.zhhr.entity;

public class TPushSubjectarealistTmp {
    private String subjectAreaId;

    private String subjectAreaCode;

    private String subjectAreaName;

    private String systemCode;

    private String versionId;

    private String systemId;

    public String getSubjectAreaId() {
        return subjectAreaId;
    }

    public void setSubjectAreaId(String subjectAreaId) {
        this.subjectAreaId = subjectAreaId == null ? null : subjectAreaId.trim();
    }

    public String getSubjectAreaCode() {
        return subjectAreaCode;
    }

    public void setSubjectAreaCode(String subjectAreaCode) {
        this.subjectAreaCode = subjectAreaCode == null ? null : subjectAreaCode.trim();
    }

    public String getSubjectAreaName() {
        return subjectAreaName;
    }

    public void setSubjectAreaName(String subjectAreaName) {
        this.subjectAreaName = subjectAreaName == null ? null : subjectAreaName.trim();
    }

    public String getSystemCode() {
        return systemCode;
    }

    public void setSystemCode(String systemCode) {
        this.systemCode = systemCode == null ? null : systemCode.trim();
    }

    public String getVersionId() {
        return versionId;
    }

    public void setVersionId(String versionId) {
        this.versionId = versionId == null ? null : versionId.trim();
    }

    public String getSystemId() {
        return systemId;
    }

    public void setSystemId(String systemId) {
        this.systemId = systemId == null ? null : systemId.trim();
    }
}