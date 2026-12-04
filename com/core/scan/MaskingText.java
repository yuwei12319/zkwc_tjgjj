package com.core.scan;

import java.util.List;
import java.util.Map;

public class MaskingText {
	/**
	 * 脱敏列s
	 */
	public List maskCols;
	/**
	 * 算法名称s
	 */
	public String[] clReaderNames;
	/**
	 * 返回码
	 */
	public String retCode;
	/**
	 * 返回信息
	 */
	public String retMessage;
	
	/**
	 * 密匙
	 */
	public Map objectMap;
	
	public List getMaskCols() {
		return maskCols;
	}
	public void setMaskCols(List maskCols) {
		this.maskCols = maskCols;
	}
	public String[] getClReaderNames() {
		return clReaderNames;
	}
	public void setClReaderNames(String[] clReaderNames) {
		this.clReaderNames = clReaderNames;
	}
	public String getRetCode() {
		return retCode;
	}
	public void setRetCode(String retCode) {
		this.retCode = retCode;
	}
	public String getRetMessage() {
		return retMessage;
	}
	public void setRetMessage(String retMessage) {
		this.retMessage = retMessage;
	}
	public Map getObjectMap() {
		return objectMap;
	}
	public void setObjectMap(Map objectMap) {
		this.objectMap = objectMap;
	}
	
}
