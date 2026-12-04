package com.zhhr.entity;

import java.io.Serializable;
import java.util.List;


public class BJPostingTableDataInfo implements Serializable {
    private  MetaHead head;
    private  MetaBoby body;
    public MetaHead getHead() { return head; }
    public void setHead(MetaHead head) { this.head = head; }
    public MetaBoby getBody() { return body; }
    public void setBody(MetaBoby body) { this.body = body; }
}


