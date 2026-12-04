package com.hive.bean;

import java.util.List;
import java.util.Map;

public class TableVo {
	
	
	private List<String> tableNames;
	
	private Map<String,String> parentTableMap ;
	
	

	public List<String> getTableNames() {
		return tableNames;
	}



	public void setTableNames(List<String> tableNames) {
		this.tableNames = tableNames;
	}



	public Map<String, String> getParentTableMap() {
		return parentTableMap;
	}



	public void setParentTableMap(Map<String, String> parentTableMap) {
		this.parentTableMap = parentTableMap;
	}



	/**
	 * @param args
	 */
	public static void main(String[] args) {
		// TODO Auto-generated method stub

	}

}
