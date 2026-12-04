package com.file.importtodb.hive_xh.bean;

/**
 * 获取表 的信息  
 * 根据星环 system.table_v 视图提供的数据 
 * 等同于 desc formatted table
 * @author lh
 * @date 2017/8/30
 */
public class XhHiveTableBean {
	
	private String table_id;
	private String table_name;
	private String database_name;
	//private String create_time;
	private String table_type; //MANAGED_TABLE：内部表 EXTERNAL_TABLE：外部表
	//private String owner_name;
	private String transactional;
	private String table_format; //表存储格式
	private String table_location; //表的物理存放地址
	private String field_delim;  //字段分隔符
	private String line_delim;  // 换行符
	private String collection_delim; //复合类型中的分隔符 map,array 等
	
	public String getTable_id() {
		return table_id;
	}
	public void setTable_id(String table_id) {
		this.table_id = table_id;
	}
	public String getTable_name() {
		return table_name;
	}
	public void setTable_name(String table_name) {
		this.table_name = table_name;
	}
	public String getDatabase_name() {
		return database_name;
	}
	public void setDatabase_name(String database_name) {
		this.database_name = database_name;
	}
	public String getTable_type() {
		return table_type;
	}
	public void setTable_type(String table_type) {
		this.table_type = table_type;
	}
	public String getTransactional() {
		return transactional;
	}
	public void setTransactional(String transactional) {
		this.transactional = transactional;
	}
	public String getTable_format() {
		return table_format;
	}
	public void setTable_format(String table_format) {
		this.table_format = table_format;
	}
	public String getTable_location() {
		return table_location;
	}
	public void setTable_location(String table_location) {
		this.table_location = table_location;
	}
	public String getField_delim() {
		return field_delim;
	}
	public void setField_delim(String field_delim) {
		this.field_delim = field_delim;
	}
	public String getLine_delim() {
		return line_delim;
	}
	public void setLine_delim(String line_delim) {
		this.line_delim = line_delim;
	}
	public String getCollection_delim() {
		return collection_delim;
	}
	public void setCollection_delim(String collection_delim) {
		this.collection_delim = collection_delim;
	}
	
}
