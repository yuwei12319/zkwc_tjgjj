package com.zhhr.entity;

import java.util.Date;

public class ABasSys {

    private String id;

    /**
     * 系统名称
     */
    private String sysName;

    /**
     * 元数据代码
     */
    private String ydCode;

    /**
     * 备注
     */
    private String remarks;

    /**
     * 创建人
     */
    private String createName;

    /**
     * 创建时间
     */
    private String createTime;

    /**
     * 对应科室
     */
    private String belonggkeshi;

    /**
     * 操作类型0新增1删除2修改
     */
    private String operType;

    private String orgTag;

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getSysName() {
        return sysName;
    }

    public void setSysName(String sysName) {
        this.sysName = sysName;
    }

    public String getYdCode() {
        return ydCode;
    }

    public void setYdCode(String ydCode) {
        this.ydCode = ydCode;
    }

    public String getRemarks() {
        return remarks;
    }

    public void setRemarks(String remarks) {
        this.remarks = remarks;
    }

    public String getCreateName() {
        return createName;
    }

    public void setCreateName(String createName) {
        this.createName = createName;
    }

    public String getCreateTime() {
        return createTime;
    }

    public void setCreateTime(String createTime) {
        this.createTime = createTime;
    }

    public String getBelonggkeshi() {
        return belonggkeshi;
    }

    public void setBelonggkeshi(String belonggkeshi) {
        this.belonggkeshi = belonggkeshi;
    }

    public String getOperType() {
        return operType;
    }

    public void setOperType(String operType) {
        this.operType = operType;
    }

    public String getOrgTag() {
        return orgTag;
    }

    public void setOrgTag(String orgTag) {
        this.orgTag = orgTag;
    }

    @Override
    public String toString() {
        return "ABasSys{" +
                "id='" + id + '\'' +
                ", sysName='" + sysName + '\'' +
                ", ydCode='" + ydCode + '\'' +
                ", remarks='" + remarks + '\'' +
                ", createName='" + createName + '\'' +
                ", createTime='" + createTime + '\'' +
                ", belonggkeshi='" + belonggkeshi + '\'' +
                ", operType='" + operType + '\'' +
                ", orgTag='" + orgTag + '\'' +
                '}';
    }
}
