package com.zhhr.entity;

import java.io.Serializable;

//推送数据响应类
public class BJPosTableDataResponse implements Serializable {

private RetMetaBody body;
private RetMetaHead head;

    public RetMetaBody getBody() {
        return body;
    }

    public void setBody(RetMetaBody body) {
        this.body = body;
    }

    public RetMetaHead getHead() {
        return head;
    }

    public void setHead(RetMetaHead head) {
        this.head = head;
    }
/*    “body”:{
“result”: “Success”,
“message”:”连接成功”,
“data” : {
“acceptId”:”本次需求的唯一ID”
        }
    }
“head”:{
        "adminUserId": "",
                "agentBranchId": "",*/



}

