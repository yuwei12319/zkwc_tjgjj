package com.zhhr.entity;

import java.io.Serializable;

public class RetMetaHead implements Serializable {
    //只把必填的填一下就行 consumerId  retCode 和 consumerSeqNo  如果是异常返回的话可以再加一个retMsg
    private String consumerId="";
    private String consumerSeqNo="";
    private String retCode="";
    private String retMsg="";
    private String adminUserId="";
    private String agentBranchId="";
    private String apprUserId="";
    private String areaCode="";
    private String batch="";
    private String branchId="";
    private String ctrlBits="";
    private String digitalSign="";
    private String extra;

    public String getConsumerId() {
        return consumerId;
    }

    public void setConsumerId(String consumerId) {
        this.consumerId = consumerId;
    }

    public String getConsumerSeqNo() {
        return consumerSeqNo;
    }

    public void setConsumerSeqNo(String consumerSeqNo) {
        this.consumerSeqNo = consumerSeqNo;
    }

    public String getRetCode() {
        return retCode;
    }

    public void setRetCode(String retCode) {
        this.retCode = retCode;
    }

    public String getRetMsg() {
        return retMsg;
    }

    public void setRetMsg(String retMsg) {
        this.retMsg = retMsg;
    }

    public String getApprUserId() {
        return apprUserId;
    }

    public void setApprUserId(String apprUserId) {
        this.apprUserId = apprUserId;
    }

    public String getAreaCode() {
        return areaCode;
    }

    public void setAreaCode(String areaCode) {
        this.areaCode = areaCode;
    }

    public String getBatch() {
        return batch;
    }

    public void setBatch(String batch) {
        this.batch = batch;
    }

    public String getBranchId() {
        return branchId;
    }

    public void setBranchId(String branchId) {
        this.branchId = branchId;
    }

    public String getCtrlBits() {
        return ctrlBits;
    }

    public void setCtrlBits(String ctrlBits) {
        this.ctrlBits = ctrlBits;
    }

    public String getDigitalSign() {
        return digitalSign;
    }

    public void setDigitalSign(String digitalSign) {
        this.digitalSign = digitalSign;
    }

    public String getExtra() {
        return extra;
    }

    public void setExtra(String extra) {
        this.extra = extra;
    }

    public String getFileFlag() {
        return fileFlag;
    }

    public void setFileFlag(String fileFlag) {
        this.fileFlag = fileFlag;
    }

    public String getFilePath() {
        return filePath;
    }

    public void setFilePath(String filePath) {
        this.filePath = filePath;
    }

    public String getIsBatch() {
        return isBatch;
    }

    public void setIsBatch(String isBatch) {
        this.isBatch = isBatch;
    }

    public String getMsgId() {
        return msgId;
    }

    public void setMsgId(String msgId) {
        this.msgId = msgId;
    }

    public String getOrigSender() {
        return origSender;
    }

    public void setOrigSender(String origSender) {
        this.origSender = origSender;
    }

    public String getPageIndex() {
        return pageIndex;
    }

    public void setPageIndex(String pageIndex) {
        this.pageIndex = pageIndex;
    }

    public String getPageSize() {
        return pageSize;
    }

    public void setPageSize(String pageSize) {
        this.pageSize = pageSize;
    }

    public String getRetMsg2() {
        return retMsg2;
    }

    public void setRetMsg2(String retMsg2) {
        this.retMsg2 = retMsg2;
    }

    public String getRetStatus() {
        return retStatus;
    }

    public void setRetStatus(String retStatus) {
        this.retStatus = retStatus;
    }

    public String getSpanId() {
        return spanId;
    }

    public void setSpanId(String spanId) {
        this.spanId = spanId;
    }

    public String getTraceId() {
        return traceId;
    }

    public void setTraceId(String traceId) {
        this.traceId = traceId;
    }

    public String getTranCode() {
        return tranCode;
    }

    public void setTranCode(String tranCode) {
        this.tranCode = tranCode;
    }

    public String getTranDate() {
        return tranDate;
    }

    public void setTranDate(String tranDate) {
        this.tranDate = tranDate;
    }

    private String fileFlag="";
    private String filePath="";
    private String isBatch="";
    private String msgId="";
    private String origSender="";
    private String pageIndex="";
    private String pageSize="";
    private String retMsg2="";
    private String retStatus="";
    private String spanId="";
    private String traceId="";
    private String tranCode="";
    private String tranDate="";


    public String getAdminUserId() {
        return adminUserId;
    }

    public void setAdminUserId(String adminUserId) {
        this.adminUserId = adminUserId;
    }

    public String getAgentBranchId() {
        return agentBranchId;
    }

    public void setAgentBranchId(String agentBranchId) {
        this.agentBranchId = agentBranchId;
    }
}
