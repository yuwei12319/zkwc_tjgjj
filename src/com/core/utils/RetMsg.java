package com.core.utils;

import java.util.List;

/**
 * @author yuwei
 *流程返回信息
 *Jan 11, 2017 10:26:15 PM
 */
public class RetMsg {
	
	private String retCode;//返回码0000-9999[0000,0001为成功;其他为失败]
	
	private String retMessage;//返回信息
	
	private List eleList;//敏感项[正则表达式]
	
	private Long sourceCount = 0l;
	
	private Long targetCount = 0l;

	public Long getSourceCount() {
		return sourceCount;
	}

	public void setSourceCount(Long sourceCount) {
		this.sourceCount = sourceCount;
	}

	public Long getTargetCount() {
		return targetCount;
	}

	public void setTargetCount(Long targetCount) {
		this.targetCount = targetCount;
	}

	/**
	 * @return the retCode
	 * 返回码0000-9999[0000,0001为成功;其他为失败]
	 */
	public String getRetCode() {
		return retCode;
	}

	/**
	 * @param retCode the retCode to set
	 * 返回码0000-9999[0000,0001为成功;其他为失败]
	 */
	public void setRetCode(String retCode) {
		this.retCode = retCode;
	}

	/**
	 * @return the retMessage
	 * 返回信息
	 */
	public String getRetMessage() {
		return retMessage;
	}

	/**
	 * @param retMessage the retMessage to set
	 * 返回信息
	 */
	public void setRetMessage(String retMessage) {
		this.retMessage = retMessage;
	}

	/**
	 * @return the eleList
	 * 敏感项[正则表达式]
	 */
	public List getEleList() {
		return eleList;
	}

	/**
	 * @param eleList the eleList to set
	 * 敏感项[正则表达式]
	 */
	public void setEleList(List eleList) {
		this.eleList = eleList;
	}
	
	
	public RetMsg retMsg(RetMsg retMsg ,String retCode,String retMessage){
		retMsg.setRetCode(retCode);
		retMsg.setRetMessage(retMessage);
		return  retMsg;
	}
	

}
