/**
 * 
 */
package com.greenplum.mask.dbtofile;

import java.io.PipedInputStream;
import java.util.concurrent.atomic.AtomicLong;

import com.greenplum.mask.dbtodb.PostgreSQLDatabase;

/**
 * 写出到文件
 * @author 
 */
public class FileCopyInPg implements Runnable {

	// 数据库输入管道
	private final PipedInputStream pipedInputStream;

	// 表名
	private String tableName;

	// 分隔符
	private String delimiter;

	private AtomicLong resultCount;

	public void setTableName(String tableName) {
		this.tableName = tableName;
	}

	public void setDelimiter(String delimiter) {
		this.delimiter = delimiter;
	}


	/**
	 * 构造函数
	 * @param pipedInputStream 导入管道流
	 * @param resultCount 返回导入条数, 成功为导入条数, 失败为－1。
	 */
	public FileCopyInPg(PipedInputStream pipedInputStream, AtomicLong resultCount) {
		this.pipedInputStream = pipedInputStream;
		this.resultCount = resultCount;
	}


	/**
	 * 导出到文件线程。
	 */
	@Override
	public void run() {
		
		
	}

}
