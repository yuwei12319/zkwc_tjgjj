package com.zhhr.entity;

public class MaskPreview {
	
	//源的id
	private  String sourceId ;
	
	//源下的用户名称
	private String schemas;
	
	//源下的表名称
	private String tableName;
	
	private String columnName;
	
	private String algorithmId;
	
	//预览的字段名称和算法id（数组或list）
	private String [] columnNameAndAlgorithmId;
	
	//全部0 自定义1
	private Integer viewRadio;


	public String getSourceId() {
		return sourceId;
	}

	public void setSourceId(String sourceId) {
		this.sourceId = sourceId;
	}

	public String getSchemas() {
		return schemas;
	}

	public void setSchemas(String schemas) {
		this.schemas = schemas;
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

	public void setColumnNameAndAlgorithmId(String [] columnNameAndAlgorithmId) {
		this.columnNameAndAlgorithmId = columnNameAndAlgorithmId;
	}

	public String [] getColumnNameAndAlgorithmId() {
		return columnNameAndAlgorithmId;
	}

	public void setViewRadio(Integer viewRadio) {
		this.viewRadio = viewRadio;
	}

	public Integer getViewRadio() {
		return viewRadio;
	}

	
}
