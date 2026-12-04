package com.zhhr.entity;

import java.io.Serializable;

//握手响应类
public class BJHandshakeResponse implements Serializable {

    /**
     * 恒定值：Success，表示握手成功了
     */
    private String result;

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

    /**
     * 概略错误原因，如网络异常、内存溢出等
     */
    private String message;

    /**
     * 对方系统在当前握手中保存的总条数
     */
    private int savedCount;

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public int getSavedCount() {
        return savedCount;
    }

    public void setSavedCount(int savedCount) {
        this.savedCount = savedCount;
    }

    public String getResult() {
        return result;
    }

    public void setResult(String result) {
        this.result = result;
    }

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
                "result='" + result + '\'' +
                ", versionNum='" + versionNum + '\'' +
                ", timestamp='" + timestamp + '\'' +
                ", total=" + total +
                '}';
    }
}
