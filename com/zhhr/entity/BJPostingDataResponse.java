package com.zhhr.entity;

import java.io.Serializable;

//推送数据响应类
public class BJPostingDataResponse implements Serializable {

    /**
     * 恒定值：Success，表示成功了
     */
    private String result;

    /**
     * 版本号
     */
    private String versionNum;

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

}
