package com.hive.bean;

import java.util.List;
import java.util.Map;

public class HiveSqlBean {

	public String sql = null;
	public boolean isPartition = false;
	public List<String> partitionList = null;//用于创建HDFS目录
	public String maskPartition = null;//用于分区字段是脱敏字段
    public String  targetTempLocation;//临时目标表路径
    private String insertSql=null;
    private String partitionSentence=null;
    
    
    public Map<String,String> partitionParametersMap;//用于分区alter中的参数，避免再次查询与参数拼接
    
    
    //源文件所在文件夹路径
    public String sourceFileDirPath = null;
    //源文件完整路径
    public String sourceFileCompletePath = null;
    //分区信息
    public String partition;
    //分区路径
    public String partition_path;
    //拼接alert 分区字段信息 
    public String partitionParameters;
    
    //清空目标分区数据
    public String deleteTargetPartitionData;

   private String templocalFilePath=null;
   private String tempHDFSFilePath=null;
   private String createTempTable=null;
   private String tempTable=null;

	public String getTempTable() {
	return tempTable;
}

public void setTempTable(String tempTable) {
	this.tempTable = tempTable;
}

	public String getTemplocalFilePath() {
	return templocalFilePath;
}

public void setTemplocalFilePath(String templocalFilePath) {
	this.templocalFilePath = templocalFilePath;
}

public String getTempHDFSFilePath() {
	return tempHDFSFilePath;
}

public void setTempHDFSFilePath(String tempHDFSFilePath) {
	this.tempHDFSFilePath = tempHDFSFilePath;
}

	public String getSourceFileDirPath() {
		return sourceFileDirPath;
	}

	public void setSourceFileDirPath(String sourceFileDirPath) {
		this.sourceFileDirPath = sourceFileDirPath;
	}

	public String getSourceFileCompletePath() {
		return sourceFileCompletePath;
	}

	public void setSourceFileCompletePath(String sourceFileCompletePath) {
		this.sourceFileCompletePath = sourceFileCompletePath;
	}

	public String getSql() {
		return sql;
	}

	public void setSql(String sql) {
		this.sql = sql;
	}

	public boolean isPartition() {
		return isPartition;
	}
	
	public void setPartition(boolean isPartition) {
		this.isPartition = isPartition;
	}

	public List<String> getPartitionList() {
		return partitionList;
	}

	public void setPartitionList(List<String> partitionList) {
		this.partitionList = partitionList;
	}

	public String getMaskPartition() {
		return maskPartition;
	}

	public void setMaskPartition(String maskPartition) {
		this.maskPartition = maskPartition;
	}

	public String getTargetTempLocation() {
		return targetTempLocation;
	}

	public void setTargetTempLocation(String targetTempLocation) {
		this.targetTempLocation = targetTempLocation;
	}

	public Map<String, String> getPartitionParametersMap() {
		return partitionParametersMap;
	}

	public void setPartitionParametersMap(Map<String, String> partitionParametersMap) {
		this.partitionParametersMap = partitionParametersMap;
	}

	public String getPartition() {
		return partition;
	}

	public void setPartition(String partition) {
		this.partition = partition;
	}

	public String getPartition_path() {
		return partition_path;
	}

	public void setPartition_path(String partition_path) {
		this.partition_path = partition_path;
	}

	public String getPartitionParameters() {
		return partitionParameters;
	}

	public void setPartitionParameters(String partitionParameters) {
		this.partitionParameters = partitionParameters;
	}

	public String getDeleteTargetPartitionData() {
		return deleteTargetPartitionData;
	}

	public void setDeleteTargetPartitionData(String deleteTargetPartitionData) {
		this.deleteTargetPartitionData = deleteTargetPartitionData;
	}

	public String getInsertSql() {
		return insertSql;
	}

	public void setInsertSql(String insertSql) {
		this.insertSql = insertSql;
	}

	public String getPartitionSentence() {
		return partitionSentence;
	}

	public void setPartitionSentence(String partitionSentence) {
		this.partitionSentence = partitionSentence;
	}

	public String getCreateTempTable() {
		return createTempTable;
	}

	public void setCreateTempTable(String createTempTable) {
		this.createTempTable = createTempTable;
	}



}
