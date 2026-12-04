package com.zhhr.entity;

public class UserbehaviorConfig {
    private String pageUrl;

    private String pageName;

    private String pageParentname;

    private String operation;

    public String getPageUrl() {
        return pageUrl;
    }

    public void setPageUrl(String pageUrl) {
        this.pageUrl = pageUrl == null ? null : pageUrl.trim();
    }

    public String getPageName() {
        return pageName;
    }

    public void setPageName(String pageName) {
        this.pageName = pageName == null ? null : pageName.trim();
    }

    public String getPageParentname() {
        return pageParentname;
    }

    public void setPageParentname(String pageParentname) {
        this.pageParentname = pageParentname == null ? null : pageParentname.trim();
    }

    public String getOperation() {
        return operation;
    }

    public void setOperation(String operation) {
        this.operation = operation == null ? null : operation.trim();
    }
}