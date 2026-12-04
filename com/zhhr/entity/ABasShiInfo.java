package com.zhhr.entity;

public class ABasShiInfo {
    private String id;

    /**
     * 室编号
     */
    private String shiCode;

    /**
     * 室名称
     */
    private String shiName;

    /**
     * 创建人
     */
    private String createName;

    /**
     * 创建时间
     */
    private String createTime;

    /**
     * 室经理
     */
    private String shijingli;

    /**
     * 室经理编码
     */
    private String shijingliCode;

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getShiCode() {
        return shiCode;
    }

    public void setShiCode(String shiCode) {
        this.shiCode = shiCode;
    }

    public String getShiName() {
        return shiName;
    }

    public void setShiName(String shiName) {
        this.shiName = shiName;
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

    public String getShijingli() {
        return shijingli;
    }

    public void setShijingli(String shijingli) {
        this.shijingli = shijingli;
    }

    public String getShijingliCode() {
        return shijingliCode;
    }

    public void setShijingliCode(String shijingliCode) {
        this.shijingliCode = shijingliCode;
    }

    @Override
    public String toString() {
        return "ABasShiInfo{" +
                "id='" + id + '\'' +
                ", shiCode='" + shiCode + '\'' +
                ", shiName='" + shiName + '\'' +
                ", createName='" + createName + '\'' +
                ", createTime='" + createTime + '\'' +
                ", shijingli='" + shijingli + '\'' +
                ", shijingliCode='" + shijingliCode + '\'' +
                '}';
    }
}
