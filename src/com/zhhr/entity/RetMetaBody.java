package com.zhhr.entity;

import java.io.Serializable;

public class RetMetaBody implements Serializable {
    private String result;
    private String message;
    private RetMetaBodyData data;

    public RetMetaBodyData getData() {
        return data;
    }

    public void setData(RetMetaBodyData data) {
        this.data = data;
    }

    public String getResult() {
        return result;
    }

    public void setResult(String result) {
        this.result = result;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }
}
