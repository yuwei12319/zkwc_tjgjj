/**
 * 
 */
package com.greenplum.mask.dbtodb.output;

import java.io.IOException;
import java.io.PipedInputStream;
import java.sql.SQLException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.concurrent.atomic.AtomicLong;

import org.apache.log4j.Logger;
import org.postgresql.copy.CopyManager;
import org.postgresql.core.BaseConnection;

import com.core.utils.Helper;
import com.greenplum.mask.dbtodb.GpToGpThread;
import com.greenplum.mask.dbtodb.PostgreSQLDatabase;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;

/**
 * copy from stdin 方式导入到数据库
 * @author Charles Young
 */
public class CopyInPg implements Runnable {
	Logger logger = Logger.getLogger(CopyInPg.class);
    // 数据库连接信息
	private final PostgreSQLDatabase psqldb;

	// 数据库输入管道
	private final PipedInputStream pipedInputStream;

	// 表名
	private String tableName;

	// 分隔符
	private String delimiter;

	// 跳过错误行数
	private int skipRowCount = 10;

	// 保存错误记录的表格
	private String errorTable;

	private AtomicLong resultCount;
	
	private Task task;
	
	private TableTask tableTask;
	
	public void setTableName(String tableName) {
		this.tableName = tableName;
	}

	public void setDelimiter(String delimiter) {
		this.delimiter = delimiter;
	}

	public void setSkipRowCount(int skip) {
		this.skipRowCount = skip;
	}

	public void setErrorTable(String errorTable) {
		this.errorTable = errorTable;
	}

	
	public Task getTask() {
		return task;
	}

	public void setTask(Task task) {
		this.task = task;
	}

	public TableTask getTableTask() {
		return tableTask;
	}

	public void setTableTask(TableTask tableTask) {
		this.tableTask = tableTask;
	}

	/**
	 * 构造函数
	 * @param psqldb 导入数据库连接
	 * @param pipedInputStream 导入管道流
	 * @param resultCount 返回导入条数, 成功为导入条数, 失败为－1。
	 */
	public CopyInPg(PostgreSQLDatabase psqldb, PipedInputStream pipedInputStream, AtomicLong resultCount) {
		this.psqldb = psqldb;
		this.pipedInputStream = pipedInputStream;
		this.resultCount = resultCount;
	}

	/**
	 * 生成导入sql语句
	 * @return
	 */
	private String getCopyCommand() {
		StringBuilder contents = new StringBuilder(500);
		contents.append("COPY ");
		contents.append(tableName);
		contents.append(" FROM STDIN WITH DELIMITER '");
		contents.append(delimiter);
		contents.append("'");
		//记录错误行数到表，记录的不是表数据，是行数。需要自己创建
		if (errorTable!=null && !errorTable.equals("")) {
			contents.append(" LOG ERRORS INTO ");
			contents.append(errorTable);
		}
		contents.append(" SEGMENT REJECT LIMIT ");
		contents.append(skipRowCount);
		contents.append(" ROWS");
		logger.info(">>>>>>>>>导入sql : "+contents.toString());
		return contents.toString();
	}

	/**
	 * 导入线程。
	 */
	@Override
	public void run() {
		CopyManager copyManager;
		BaseConnection connection = null;
		SimpleDateFormat sdf = new SimpleDateFormat("yyyy/MM/dd HH:mm:ss.SSS");
		logger.info(">>>>>>>>>>>>>>>>开始导入数据 : "+sdf.format(new Date()));
		try {
		    // 建立连接
			connection =  (BaseConnection) psqldb.getConnection();			
			copyManager = new CopyManager(connection);
			// copy from stdin
			long count = copyManager.copyIn(getCopyCommand(), pipedInputStream, 10 * 1024 * 1024);
			resultCount.set(count);
			logger.info(">>>>>>>>>>>>导入结束 :"+sdf.format(new Date()) + ">>>>>>导入总量 :" + count);
		} catch (SQLException e) {
			Helper.insertTableErrorInf(task, tableTask, "", "", "", 0, e.getMessage());
			// TODO Auto-generated catch block
			e.printStackTrace();
		} catch (IOException e) {
			Helper.insertTableErrorInf(task, tableTask, "", "", "", 0, e.getMessage());
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
	}

}
