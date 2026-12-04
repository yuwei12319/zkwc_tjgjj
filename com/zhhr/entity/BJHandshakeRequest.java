package com.zhhr.entity;

import java.io.Serializable;

//握手请求类
public class BJHandshakeRequest implements Serializable {

    /**
     * 版本号
     */
    private String versionNum;

    /**
     * 时间戳
     */
    private String timestamp;

    /**
     * 该版本包含数据总条数，即要推送的数据总条数
     */
    private int total;

    public String getVersionNum() {
        return versionNum;
    }

    public void setVersionNum(String versionNum) {
        this.versionNum = versionNum;
    }

    public String getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(String timestamp) {
        this.timestamp = timestamp;
    }

    public int getTotal() {
        return total;
    }

    public void setTotal(int total) {
        this.total = total;
    }

    @Override
    public String toString() {
        return "HandshakeInfo{" +
                ", versionNum='" + versionNum + '\'' +
                ", timestamp='" + timestamp + '\'' +
                ", total=" + total +
                '}';
    }
}
