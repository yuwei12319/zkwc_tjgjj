package com.oracledump.bean;

import java.util.List;
import java.util.Map;

public class OracleDumpBean {
	private Long startDataIndex;
	private String tableOwner;
	private String tableName;
	private String createTableSql;
	private String createIndexSql;
	private List<String> columNames;
	private List<OracleFieldType> filedTypeList;
	private Map<String, String> tableNameAndTypeMap;

	public Long getStartDataIndex() {
		return startDataIndex;
	}

	public void setStartDataIndex(Long startDataIndex) {
		this.startDataIndex = startDataIndex;
	}

	public String getTableOwner() {
		return tableOwner;
	}

	public void setTableOwner(String tableOwner) {
		this.tableOwner = tableOwner;
	}

	public String getTableName() {
		return tableName;
	}

	public void setTableName(String tableName) {
		this.tableName = tableName;
	}

	public String getCreateTableSql() {
		return createTableSql;
	}

	public void setCreateTableSql(String createTableSql) {
		this.createTableSql = createTableSql;
	}

	public String getCreateIndexSql() {
		return createIndexSql;
	}

	public void setCreateIndexSql(String createIndexSql) {
		this.createIndexSql = createIndexSql;
	}

	public List<String> getColumNames() {
		return columNames;
	}

	public void setColumNames(List<String> columNames) {
		this.columNames = columNames;
	}

	public List<OracleFieldType> getFiledTypeList() {
		return filedTypeList;
	}

	public void setFiledTypeList(List<OracleFieldType> filedTypeList) {
		this.filedTypeList = filedTypeList;
	}

	public Map<String, String> getTableNameAndTypeMap() {
		return tableNameAndTypeMap;
	}

	public void setTableNameAndTypeMap(Map<String, String> tableNameAndTypeMap) {
		this.tableNameAndTypeMap = tableNameAndTypeMap;
	}

	@Override
	public int hashCode() {
		return super.hashCode();
	}

	@Override
	public boolean equals(Object obj) {
		return super.equals(obj);
	}

}