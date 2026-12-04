package com.zhhr.entity;
/**
 * 云南移动扫描表信息
 * @author Administrator
 *
 */
public class ScanTable {
	
	/**
	 * 主表
	 */
	public String MainTableName;
	/**
	 * 子表
	 */
	public String SubTableName;
	
	/**
	 * 表类型:有主表MAIN,无主表SUB,普通表COMMON
	 */
	public String TableType;
	/**
	 * 主表,子表结构是否一致
	 * true一致;false不一致
	 */
	public boolean TableSame;
	
	public String getTableType() {
		return TableType;
	}
	public void setTableType(String tableType) {
		TableType = tableType;
	}
	public boolean isTableSame() {
		return TableSame;
	}
	public void setTableSame(boolean tableSame) {
		TableSame = tableSame;
	}
	
	
	
	public String getMainTableName() {
		return MainTableName;
	}
	public void setMainTableName(String mainTableName) {
		MainTableName = mainTableName;
	}
	public String getSubTableName() {
		return SubTableName;
	}
	public void setSubTableName(String subTableName) {
		SubTableName = subTableName;
	}
	
	
	

}
