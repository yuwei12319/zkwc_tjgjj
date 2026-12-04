package com.hive.bean;

import java.util.Map;

import org.apache.commons.lang.StringEscapeUtils;

/**
 * Hive desc formatted tableName 元数据信息
 * @author wm  
 * @date 2017/4/11
 */
public class HiveTbBean {
    private String database;
    private String Owner;
    //表名称
    private String table_name;
    private String Location;
    private String table_type;
    //表字段
    private Map<String,String> col_names;
    //分区字段
    private Map<String,String> col_partition_names;
    //文件数量
    private long numFiles;
    //表行数
    private long numRows=0;
    //行数据大小
    private long rawDataSize;
    //表大小
    private long totalSize;
    //事务
    private boolean transactional;
    //最后修改时间
    private long transient_lastDdlTime;
    // 桶数量
    private int num_buckets = -1;
    //桶名
    //private List<String> bucket_columns;
    private String bucket_columns;
    //字段分隔符 默认为\001
    private String field_delim =  StringEscapeUtils.escapeJava("\001");
    //默认\n
    private String line_delim = "\n";
    //目标临时建表语句
   // private String tempCreateTargetSQL;
    //目标建表语句
   // private String targetCreateSQL;
    //是否是分区表
    private boolean bPartitions=false;

    private String inputFormat=null;
    public String getDatabase() {
        return database;
    }

    public void setDatabase(String database) {
        this.database = database;
    }

    public String getOwner() {
        return Owner;
    }

    public void setOwner(String owner) {
        Owner = owner;
    }

    public String getTable_name() {
        return table_name;
    }

    public void setTable_name(String table_name) {
        this.table_name = table_name;
    }

    public String getLocation() {
        return Location;
    }

    public void setLocation(String location) {
        Location = location;
    }

    public String getTable_type() {
        return table_type;
    }

    public void setTable_type(String table_type) {
        this.table_type = table_type;
    }

    public Map<String,String> getCol_names() {
        return col_names;
    }

    public void setCol_names(Map<String,String> col_names) {
        this.col_names = col_names;
    }

    public Map<String,String> getCol_partition_names() {
        return col_partition_names;
    }

    public void setCol_partition_names(Map<String,String> col_partition_names) {
        this.col_partition_names = col_partition_names;
    }

    public long getNumFiles() {
        return numFiles;
    }

    public void setNumFiles(long numFiles) {
        this.numFiles = numFiles;
    }

    public long getNumRows() {
        return numRows;
    }

    public void setNumRows(long numRows) {
        this.numRows = numRows;
    }

    public long getRawDataSize() {
        return rawDataSize;
    }

    public void setRawDataSize(long rawDataSize) {
        this.rawDataSize = rawDataSize;
    }

    public long getTotalSize() {
        return totalSize;
    }

    public void setTotalSize(long totalSize) {
        this.totalSize = totalSize;
    }

    public boolean isTransactional() {
        return transactional;
    }

    public void setTransactional(boolean transactional) {
        this.transactional = transactional;
    }

    public long getTransient_lastDdlTime() {
        return transient_lastDdlTime;
    }

    public void setTransient_lastDdlTime(long transient_lastDdlTime) {
        this.transient_lastDdlTime = transient_lastDdlTime;
    }

    public int getNum_buckets() {
        return num_buckets;
    }

    public void setNum_buckets(int num_buckets) {
        this.num_buckets = num_buckets;
    }

    public String getBucket_columns() {
        return bucket_columns;
    }

    public void setBucket_columns(String bucket_columns) {
        this.bucket_columns = bucket_columns;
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

    public boolean isBPartitions() {
		return bPartitions;
	}

	public void setBPartitions(boolean partitions) {
		bPartitions = partitions;
	}

	public String getInputFormat() {
		return inputFormat;
	}

	public void setInputFormat(String inputFormat) {
		this.inputFormat = inputFormat;
	}

}
