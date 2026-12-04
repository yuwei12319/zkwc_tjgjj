package com.zhhr.entity;


/**
 * 唯约校验
 * @author lihuan
 *
 */
public class MaskCheck {
	//源的id
	private  String sourceId ;
	
	//源下的用户名称
	
	private String schema;
	
	//源下的表名称
	
	private String tableName;
	
	//源下的字段名称
	private String columnName;
	
	//算法id
	private String algorithmId;
	
	//源类型： 文件、数据库
	private String sourceType;
	
	public String getSourceId() {
		return sourceId;
	}

	public void setSourceId(String sourceId) {
		this.sourceId = sourceId;
	}

	public String getSchema() {
		return schema;
	}

	public void setSchema(String schema) {
		this.schema = schema;
	}

	public String getTableName() {
		return tableName;
	}

	public void setTableName(String tableName) {
		this.tableName = tableName;
	}
	
	public String getColumnName() {
		return columnName;
	}

	public void setColumnName(String columnName) {
		this.columnName = columnName;
	}

	public String getAlgorithmId() {
		return algorithmId;
	}

	public void setAlgorithmId(String algorithmId) {
		this.algorithmId = algorithmId;
	}

	public String getSourceType() {
		return sourceType;
	}

	public void setSourceType(String sourceType) {
		this.sourceType = sourceType;
	}
	
}
