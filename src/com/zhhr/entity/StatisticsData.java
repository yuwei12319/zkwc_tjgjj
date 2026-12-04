package com.zhhr.entity;

import java.util.Date;


/**
 * 首页统计图统计表数据
 * HD_STATISTICS_DATA
 */
public class StatisticsData {

    /**
     * 数据类型标识
     */
    private String type;
    /**
     * 字段名
     */
    private String field;
    /**
     * 数据值
     */
    private String value;
    /**
     * 顺序号
     */
    private int orderNum;
    /**
     * 写入时间
     */
    private Date creatTime;


    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getField() {
        return field;
    }

    public void setField(String field) {
        this.field = field;
    }

    public String getValue() {
        return value;
    }

    public void setValue(String value) {
        this.value = value;
    }

    public int getOrderNum() {
        return orderNum;
    }

    public void setOrderNum(int orderNum) {
        this.orderNum = orderNum;
    }

    public Date getCreatTime() {
        return creatTime;
    }

    public void setCreatTime(Date creatTime) {
        this.creatTime = creatTime;
    }
}
