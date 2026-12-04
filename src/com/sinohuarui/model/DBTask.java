package com.sinohuarui.model;

/**
 * dmp数据导入与导出任务
 * @author miaofei
 *
 */
public class DBTask implements java.io.Serializable {
	private static final long serialVersionUID = 6003251735440218709L;
	private Long id;
	private String taskId;//任务编号
	private String taskName;//任务名称
	private int type;//类型，0:导出,1:导入
	private int state;//状态，0:失败,1:执行完成,2:执行中,3:等待执行
	private String cmd;//命令
	private String filePath;//文件地址
	private String logPath;//日志文件
	
	private String dbUser;//dba用户
	private String dbPassword;//dba用户密码
	private String appUser;//导入与导出用户
	private String message;//消息,失败与成功
	
	private String ip;//ip
	private String port;//端口
	private String serviceName;//服务名
	
	private String startTime;//开始时间
	private String endTime;//结束时间
	private String createTime;//创建时间
	
	private String autoRadomCode;//12位随机字符
	private String verifyCode;//校验码
	
	public Long getId() {
		return id;
	}
	public void setId(Long id) {
		this.id = id;
	}
	public String getTaskId() {
		return taskId;
	}
	public void setTaskId(String taskId) {
		this.taskId = taskId;
	}
	public String getTaskName() {
		return taskName;
	}
	public void setTaskName(String taskName) {
		this.taskName = taskName;
	}
	public int getType() {
		return type;
	}
	public void setType(int type) {
		this.type = type;
	}
	public int getState() {
		return state;
	}
	public void setState(int state) {
		this.state = state;
	}
	public String getCmd() {
		return cmd;
	}
	public void setCmd(String cmd) {
		this.cmd = cmd;
	}
	public String getFilePath() {
		return filePath;
	}
	public void setFilePath(String filePath) {
		this.filePath = filePath;
	}
	public String getLogPath() {
		return logPath;
	}
	public void setLogPath(String logPath) {
		this.logPath = logPath;
	}
	public String getDbUser() {
		return dbUser;
	}
	public void setDbUser(String dbUser) {
		this.dbUser = dbUser;
	}
	public String getDbPassword() {
		return dbPassword;
	}
	public void setDbPassword(String dbPassword) {
		this.dbPassword = dbPassword;
	}
	public String getAppUser() {
		return appUser;
	}
	public void setAppUser(String appUser) {
		this.appUser = appUser;
	}
	public String getMessage() {
		return message;
	}
	public void setMessage(String message) {
		this.message = message;
	}
	public String getIp() {
		return ip;
	}
	public void setIp(String ip) {
		this.ip = ip;
	}
	public String getPort() {
		return port;
	}
	public void setPort(String port) {
		this.port = port;
	}
	public String getServiceName() {
		return serviceName;
	}
	public void setServiceName(String serviceName) {
		this.serviceName = serviceName;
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
	public String getCreateTime() {
		return createTime;
	}
	public void setCreateTime(String createTime) {
		this.createTime = createTime;
	}
	public String getAutoRadomCode() {
		return autoRadomCode;
	}
	public void setAutoRadomCode(String autoRadomCode) {
		this.autoRadomCode = autoRadomCode;
	}
	public String getVerifyCode() {
		return verifyCode;
	}
	public void setVerifyCode(String verifyCode) {
		this.verifyCode = verifyCode;
	}
}
