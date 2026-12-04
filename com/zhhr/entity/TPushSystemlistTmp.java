package com.zhhr.entity;

public class TPushSystemlistTmp {
    private String systemId;

    private String systemName;

    private String systemCode;

    private String systemParentName;

    private String systemParentCode;

    private String department;

    private String systemGroupName;

    private String systemOfficeName;

    private String versionId;

    public String getSystemId() {
        return systemId;
    }

    public void setSystemId(String systemId) {
        this.systemId = systemId == null ? null : systemId.trim();
    }

    public String getSystemName() {
        return systemName;
    }

    public void setSystemName(String systemName) {
        this.systemName = systemName == null ? null : systemName.trim();
    }

    public String getSystemCode() {
        return systemCode;
    }

    public void setSystemCode(String systemCode) {
        this.systemCode = systemCode == null ? null : systemCode.trim();
    }

    public String getSystemParentName() {
        return systemParentName;
    }

    public void setSystemParentName(String systemParentName) {
        this.systemParentName = systemParentName == null ? null : systemParentName.trim();
    }

    public String getSystemParentCode() {
        return systemParentCode;
    }

    public void setSystemParentCode(String systemParentCode) {
        this.systemParentCode = systemParentCode == null ? null : systemParentCode.trim();
    }

    public String getDepartment() {
        return department;
    }

    public void setDepartment(String department) {
        this.department = department == null ? null : department.trim();
    }

    public String getSystemGroupName() {
        return systemGroupName;
    }

    public void setSystemGroupName(String systemGroupName) {
        this.systemGroupName = systemGroupName == null ? null : systemGroupName.trim();
    }

    public String getSystemOfficeName() {
        return systemOfficeName;
    }

    public void setSystemOfficeName(String systemOfficeName) {
        this.systemOfficeName = systemOfficeName == null ? null : systemOfficeName.trim();
    }

    public String getVersionId() {
        return versionId;
    }

    public void setVersionId(String versionId) {
        this.versionId = versionId == null ? null : versionId.trim();
    }
}