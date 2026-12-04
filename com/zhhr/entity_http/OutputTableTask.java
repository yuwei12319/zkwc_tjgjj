package com.zhhr.entity_http;
/**
 * 传出参数
 * @author Administrator
 *
 */
public class OutputTableTask {

	//表任务id
	private String tableTaskId;
	//表名
	private String tableName;
	//源表所属的schame名称
	private String scameName;
	//目标schame名称
	private String targetScameName;
	//源表数量
	private String sourceCount;
	//目标表数量
	private String targetCount;
	//是否是分区表  1：是，2：否
	private String ifpart;
	//存储大小
	private String storeSize;
	//表任务开始时间
	private String startTime;
	//表任务结束时间
	private String endTime;
	//表任务的状态  0：初始化，1：预处理中，2：预处理完成，3：执行中，4：成功，5：失败，6：暂停，7：停止，8：等待，10：预处理失败，17：脱敏失败，22：成功有脏数据
	private String tableTaskState;
	
	//错误信息
	private String description;

	public String getTableTaskId() {
		return tableTaskId;
	}

	public void setTableTaskId(String tableTaskId) {
		this.tableTaskId = tableTaskId;
	}

	public String getTableName() {
		return tableName;
	}

	public void setTableName(String tableName) {
		this.tableName = tableName;
	}

	public String getScameName() {
		return scameName;
	}

	public void setScameName(String scameName) {
		this.scameName = scameName;
	}

	public String getTargetScameName() {
		return targetScameName;
	}

	public void setTargetScameName(String targetScameName) {
		this.targetScameName = targetScameName;
	}

	public String getSourceCount() {
		return sourceCount;
	}

	public void setSourceCount(String sourceCount) {
		this.sourceCount = sourceCount;
	}

	public String getTargetCount() {
		return targetCount;
	}

	public void setTargetCount(String targetCount) {
		this.targetCount = targetCount;
	}

	public String getIfpart() {
		return ifpart;
	}

	public void setIfpart(String ifpart) {
		this.ifpart = ifpart;
	}

	public String getStoreSize() {
		return storeSize;
	}

	public void setStoreSize(String storeSize) {
		this.storeSize = storeSize;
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

	public String getTableTaskState() {
		return tableTaskState;
	}

	public void setTableTaskState(String tableTaskState) {
		this.tableTaskState = tableTaskState;
	}

	public String getDescription() {
		return description;
	}

	public void setDescription(String description) {
		this.description = description;
	}

}
