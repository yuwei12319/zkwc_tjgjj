package com.core.vo;
/**
 * db返回信息
 * @author Administrator
 *
 */
public class DBRetMessage {

	/**
	 * 分隔符 ā,ā
	 */
	public static String fileSeparator="ā,ā";
	/**
	 * 返回信息
	 */
	private  String message = "";
	/**
	 * 返回错误码
	 */
	private  String errorCode="";
	/**
	 * sql状态
	 */
	private  String sqlState="";
	
	/**
	 * 读取的数据行数
	 */
	private  long readTotal=0L;
	/**
	 * 成功的数据行数
	 */
	private  long successTotal=0L;
	
	/**
	 * 失败的数据行数
	 */
	private long failedTotal=0L;
	
	/**
	 * 导出读取数据行数
	 */
	private long processedTotal=0L;
	/**
	 * 导出失败的数据行数
	 */
	private long failedExportTotal=0L;
	/**
	 * 导出成功的数据行数
	 */
	private long successExportedTotal=0L;
	
	public static String getFileSeparator() {
		return fileSeparator;
	}

	public static void setFileSeparator(String fileSeparator) {
		DBRetMessage.fileSeparator = fileSeparator;
	}

	public String getMessage() {
		return message;
	}

	public void setMessage(String message) {
		this.message = (message!=null&&message.length()>=300?message.substring(0,300):message);
	}

	public String getErrorCode() {
		return errorCode;
	}

	public void setErrorCode(String errorCode) {
		this.errorCode = errorCode;
	}

	public String getSqlState() {
		return sqlState;
	}

	public void setSqlState(String sqlState) {
		this.sqlState = sqlState;
	}

	public long getReadTotal() {
		return readTotal;
	}

	public void setReadTotal(long readTotal) {
		this.readTotal = readTotal;
	}

	public long getSuccessTotal() {
		return successTotal;
	}

	public void setSuccessTotal(long successTotal) {
		this.successTotal = successTotal;
	}

	public long getFailedTotal() {
		return failedTotal;
	}

	public void setFailedTotal(long failedTotal) {
		this.failedTotal = failedTotal;
	}

	public long getProcessedTotal() {
		return processedTotal;
	}

	public void setProcessedTotal(long processedTotal) {
		this.processedTotal = processedTotal;
	}

	public long getFailedExportTotal() {
		return failedExportTotal;
	}

	public void setFailedExportTotal(long failedExportTotal) {
		this.failedExportTotal = failedExportTotal;
	}

	public long getSuccessExportedTotal() {
		return successExportedTotal;
	}

	public void setSuccessExportedTotal(long successExportedTotal) {
		this.successExportedTotal = successExportedTotal;
	}

	
}
