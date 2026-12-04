package com.zhhr.entity;

public class TPushDependencylistTmp {
    private String fromInstanceId;

    private String fromSystemCode;

    private String fromSystemName;

    private String toInstanceId;

    private String toSystemCode;

    private String toSystemName;

    private String relationshipType;

    private String versionId;

    private String systemId;

    public String getFromInstanceId() {
        return fromInstanceId;
    }

    public void setFromInstanceId(String fromInstanceId) {
        this.fromInstanceId = fromInstanceId == null ? null : fromInstanceId.trim();
    }

    public String getFromSystemCode() {
        return fromSystemCode;
    }

    public void setFromSystemCode(String fromSystemCode) {
        this.fromSystemCode = fromSystemCode == null ? null : fromSystemCode.trim();
    }

    public String getFromSystemName() {
        return fromSystemName;
    }

    public void setFromSystemName(String fromSystemName) {
        this.fromSystemName = fromSystemName == null ? null : fromSystemName.trim();
    }

    public String getToInstanceId() {
        return toInstanceId;
    }

    public void setToInstanceId(String toInstanceId) {
        this.toInstanceId = toInstanceId == null ? null : toInstanceId.trim();
    }

    public String getToSystemCode() {
        return toSystemCode;
    }

    public void setToSystemCode(String toSystemCode) {
        this.toSystemCode = toSystemCode == null ? null : toSystemCode.trim();
    }

    public String getToSystemName() {
        return toSystemName;
    }

    public void setToSystemName(String toSystemName) {
        this.toSystemName = toSystemName == null ? null : toSystemName.trim();
    }

    public String getRelationshipType() {
        return relationshipType;
    }

    public void setRelationshipType(String relationshipType) {
        this.relationshipType = relationshipType == null ? null : relationshipType.trim();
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