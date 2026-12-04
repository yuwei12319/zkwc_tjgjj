/**
 * 
 */
package com.zhhr.vo;

/**
 * 文件导出javaBean
 * @author lgw
 * @date 2017-3-1 上午09:54:34
 */
public class ExportFIleBean {

	private String sourceTargetId;
	private String userNames;
	private String filePath;
	private String issecret;
	private String ispaic;
	private String tabs;
	private String fileSeparator;
	public String getFileSeparator() {
		return fileSeparator;
	}
	public void setFileSeparator(String fileSeparator) {
		this.fileSeparator = fileSeparator;
	}
	public String getSourceTargetId() {
		return sourceTargetId;
	}
	public void setSourceTargetId(String sourceTargetId) {
		this.sourceTargetId = sourceTargetId;
	}
	public String getUserNames() {
		return userNames;
	}
	public void setUserNames(String userNames) {
		this.userNames = userNames;
	}
	public String getFilePath() {
		return filePath;
	}
	public void setFilePath(String filePath) {
		this.filePath = filePath;
	}
	public String getIssecret() {
		return issecret;
	}
	public void setIssecret(String issecret) {
		this.issecret = issecret;
	}
	public String getIspaic() {
		return ispaic;
	}
	public void setIspaic(String ispaic) {
		this.ispaic = ispaic;
	}
	public String getTabs() {
		return tabs;
	}
	public void setTabs(String tabs) {
		this.tabs = tabs;
	}
	
}
