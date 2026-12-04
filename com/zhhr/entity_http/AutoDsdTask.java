package com.zhhr.entity_http;

import java.util.List;

import com.zhhr.entity_http.DatasourceTarget;

/**
 *导数单任务
 * @author Administrator
 *
 */
public class AutoDsdTask {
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
	//19备用字段4
	private String ifDesensByDsd;//是否按导数单字段脱敏：	 y是 n否

	public String getIfDesensByDsd() {
		return ifDesensByDsd;
	}

	public void setIfDesensByDsd(String ifDesensByDsd) {
		this.ifDesensByDsd = ifDesensByDsd;
	}

	List<AutoDsdSourceTask> AutoTasks;
	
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

	public List<AutoDsdSourceTask> getAutoTasks() {
		return AutoTasks;
	}

	public void setAutoTasks(List<AutoDsdSourceTask> autoTasks) {
		AutoTasks = autoTasks;
	}

	//任务id，可查看一个或者多个任务，用逗号分隔
	private String maskingTaskId;
	//Oracle，db2，INFORMIX等数据库类型，可写多个，用逗号分隔
	private String databasetype;
	//任务类型DB_TO_DB：库到库脱敏DB_TO_FILE：库到文件FILE_TO_FILE：文件到文件脱敏LOCALDB：本地脱敏
	private String tasktype;
	//任务状态 0：初始化，1：预处理中，2：预处理完成，3：执行中，4：成功，5：失败，6：暂停，7：停止，9：完成有失败，10：预处理失败
	private String taskstatus;
	//开始时间
	private String startTime;
	//结束时间
	private String endTime;
	//执行的scame
	private String scameName;
	//执行的表名
	private String tableName;
	//执行方式：start：开始执行Restart：重新执行
	private String runType;
	
	private DatasourceTarget datatarget;

	public String getMaskingTaskId() {
		return maskingTaskId;
	}

	public void setMaskingTaskId(String maskingTaskId) {
		this.maskingTaskId = maskingTaskId;
	}

	public String getDatabasetype() {
		return databasetype;
	}

	public void setDatabasetype(String databasetype) {
		this.databasetype = databasetype;
	}

	public String getTasktype() {
		return tasktype;
	}

	public void setTasktype(String tasktype) {
		this.tasktype = tasktype;
	}

	public String getTaskstatus() {
		return taskstatus;
	}

	public void setTaskstatus(String taskstatus) {
		this.taskstatus = taskstatus;
	}

	public String getStartTime() {
		return startTime;
	}

	public void setStartTime(String startTime) {
		this.startTime = startTime;
	}

	public String getEndTime() {
		return endTime;
	}

	public void setEndTime(String endTime) {
		this.endTime = endTime;
	}

	public String getScameName() {
		return scameName;
	}

	public void setScameName(String scameName) {
		this.scameName = scameName;
	}

	public String getTableName() {
		return tableName;
	}

	public void setTableName(String tableName) {
		this.tableName = tableName;
	}

	public String getRunType() {
		return runType;
	}

	public void setRunType(String runType) {
		this.runType = runType;
	}

	public DatasourceTarget getDatatarget() {
		return datatarget;
	}

	public void setDatatarget(DatasourceTarget datatarget) {
		this.datatarget = datatarget;
	}


}
