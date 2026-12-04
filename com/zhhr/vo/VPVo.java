package com.zhhr.vo;

import java.util.List;
import java.util.Map;

public class VPVo {
    private Map<String,String> head;
    private Map<String,List<VProjectInfo>> body;
    private List<VProjectInfo> projectInfoList;

    public Map<String, String> getHead() {
        return head;
    }

    public void setHead(Map<String, String> head) {
        this.head = head;
    }

    public Map<String, List<VProjectInfo>> getBody() {
        return body;
    }

    public void setBody(Map<String, List<VProjectInfo>> body) {
        this.body = body;
    }

    public List<VProjectInfo> getProjectInfoList() {
        return projectInfoList;
    }

    public void setProjectInfoList(List<VProjectInfo> projectInfoList) {
        this.projectInfoList = projectInfoList;
    }

}
