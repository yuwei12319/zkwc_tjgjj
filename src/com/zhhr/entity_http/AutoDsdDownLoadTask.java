package com.zhhr.entity_http;

/**
 *下发任务
 * @author Administrator
 *
 */
public class AutoDsdDownLoadTask {
	//1导数单号   不能为空
	private String dsdCode;
	//2项目code
	private String xmCode;
	//4.所属室    不能为空
	private String xmSSS; 
	//5.技术经理    不能为空
	private String SJJSR; 
	//6.业务人员
	private String WYRY; 
	//7.创建人      不能为空
	private String createName;
	//8.执行人（提交人）   不能为空
	private String executeUserId; 
	//16备用字段1
	private String attribute1;
	//17备用字段2
	private String attribute2;
	//18备用字段3
	private String attribute3;
	//19备用字段4
	private String attribute4;
	//下载路径
	private String downloadPath;
	public String getDsdCode() {
		return dsdCode;
	}
	public void setDsdCode(String dsdCode) {
		this.dsdCode = dsdCode;
	}
	public String getXmCode() {
		return xmCode;
	}
	public void setXmCode(String xmCode) {
		this.xmCode = xmCode;
	}
	public String getXmSSS() {
		return xmSSS;
	}
	public void setXmSSS(String xmSSS) {
		this.xmSSS = xmSSS;
	}
	public String getSJJSR() {
		return SJJSR;
	}
	public void setSJJSR(String sJJSR) {
		SJJSR = sJJSR;
	}
	public String getWYRY() {
		return WYRY;
	}
	public void setWYRY(String wYRY) {
		WYRY = wYRY;
	}
	public String getCreateName() {
		return createName;
	}
	public void setCreateName(String createName) {
		this.createName = createName;
	}
	public String getExecuteUserId() {
		return executeUserId;
	}
	public void setExecuteUserId(String executeUserId) {
		this.executeUserId = executeUserId;
	}
	public String getAttribute1() {
		return attribute1;
	}
	public void setAttribute1(String attribute1) {
		this.attribute1 = attribute1;
	}
	public String getAttribute2() {
		return attribute2;
	}
	public void setAttribute2(String attribute2) {
		this.attribute2 = attribute2;
	}
	public String getAttribute3() {
		return attribute3;
	}
	public void setAttribute3(String attribute3) {
		this.attribute3 = attribute3;
	}
	public String getAttribute4() {
		return attribute4;
	}
	public void setAttribute4(String attribute4) {
		this.attribute4 = attribute4;
	}
	public String getDownloadPath() {
		return downloadPath;
	}
	public void setDownloadPath(String downloadPath) {
		this.downloadPath = downloadPath;
	}
	
	


}
