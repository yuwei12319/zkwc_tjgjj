package com.zhhr.service;

import com.zhhr.entity.BJHandshakeResponse;
import com.zhhr.entity.BJPosTableDataResponse;
import com.zhhr.entity.BJPostingDataResponse;

public interface BJMateDataPushService {

    //握手接口
    BJHandshakeResponse Handshake(String requestJson, String flag);

    //（元数据平台推送数据）处理接口
    BJPostingDataResponse PostingData(String requestJson, String flag);

    //（元数据平台推送数据）表级增量处理接口
    public BJPosTableDataResponse PostTableData(String requestJson, String flag);


    public BJPostingDataResponse postSysAndRoomGroup(String requestJson, String createdName);

    // 总行通过systemid查到版本系统数据库表字段数据同步给分行
    public String postDataBranch(String requestJson);
}
