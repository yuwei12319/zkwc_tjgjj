package com.zhhr.vo;

/**
 * 扫描结果
 * @author yuwei
 *
 *Jan 11, 2017 5:31:31 PM
 */
public class ScanResultsVo {
	
	private String key;//表用户&表名&列名
	
	private String elementId;//敏感信息

	/**
	 * @return the key
	 */
	public String getKey() {
		return key;
	}

	/**
	 * @param key the key to set
	 */
	public void setKey(String key) {
		this.key = key;
	}

	/**
	 * @return the elementId
	 */
	public String getElementId() {
		return elementId;
	}

	/**
	 * @param elementId the elementId to set
	 */
	public void setElementId(String elementId) {
		this.elementId = elementId;
	}
	
	
	
	

}
