package com.core.scan;

import java.util.List;

import beans.JavaClassReaderInterface;

/**
 * @author yuwei
 *脱敏信息
 *Jan 10, 2017 10:07:20 AM
 */
public class MaskingInfo {
	/**
	 * 脱敏列s
	 */
	public List maskCols;
	/**
	 * 算法s
	 */
	public JavaClassReaderInterface[] clReaders;
	/**
	 * 返回码
	 */
	public String retCode;
	/**
	 * 返回信息
	 */
	public String retMessage;
	/**
	 * @return the maskCols
	 */
	public List getMaskCols() {
		return maskCols;
	}
	/**
	 * @param maskCols the maskCols to set
	 */
	public void setMaskCols(List maskCols) {
		this.maskCols = maskCols;
	}
	
	/**
	 * @return the clReaders
	 */
	public JavaClassReaderInterface[] getClReaders() {
		return clReaders;
	}
	/**
	 * @param clReaders the clReaders to set
	 */
	public void setClReaders(JavaClassReaderInterface[] clReaders) {
		this.clReaders = clReaders;
	}
	/**
	 * @return the retCode
	 */
	public String getRetCode() {
		return retCode;
	}
	/**
	 * @param retCode the retCode to set
	 */
	public void setRetCode(String retCode) {
		this.retCode = retCode;
	}
	/**
	 * @return the retMessage
	 */
	public String getRetMessage() {
		return retMessage;
	}
	/**
	 * @param retMessage the retMessage to set
	 */
	public void setRetMessage(String retMessage) {
		this.retMessage = retMessage;
	}
	

}
