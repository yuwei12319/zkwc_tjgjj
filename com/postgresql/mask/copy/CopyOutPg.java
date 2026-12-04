/**
 * 
 */
package com.postgresql.mask.copy;

import java.io.IOException;
import java.io.PipedOutputStream;
import java.sql.SQLException;
import java.text.SimpleDateFormat;
import java.util.Date;

import org.apache.log4j.Logger;
import org.postgresql.copy.CopyManager;
import org.postgresql.core.BaseConnection;

import com.core.utils.Helper;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;

/**
 * postgresql 导出线程
 * @author Charles Young
 */
public class CopyOutPg implements Runnable {
	
	Logger logger = Logger.getLogger(CopyOutPg.class);
	// 脱敏目标库
	private final PostgreSQLDatabase psqldb;

	// 接收管道
	private final PipedOutputStream pipedOutputStream;

	// 表名
	private String tableName;

	// 分隔符
	private String delimiter;
	
	//参数
	private PostgreSQLProfile profile;
	
	private TableTask tableTask;
	
	private Task task;

	public void setTableName(String tableName) {
		this.tableName = tableName;
	}

	public void setDelimiter(String delimiter) {
		this.delimiter = delimiter;
	}
	
	
	public TableTask getTableTask() {
		return tableTask;
	}

	public void setTableTask(TableTask tableTask) {
		this.tableTask = tableTask;
	}

	public Task getTask() {
		return task;
	}

	public void setTask(Task task) {
		this.task = task;
	}

	/**
	 * 构造函数
	 * @param psqldb 导出数据库
	 * @param pipedOutputStream 导出流
	 */
	public CopyOutPg(PostgreSQLDatabase psqldb, PipedOutputStream pipedOutputStream) {
		this.psqldb = psqldb;
		this.pipedOutputStream = pipedOutputStream;
	}

	/**
	 * 生成copy sql语句
	 * @return copy sql语句
	 */
	private String getCopyCommand() {
		this.delimiter = this.delimiter.replace("\\|","|");
		StringBuilder contents = new StringBuilder(500);
		contents.append("COPY ");
//			contents.append("(SELECT * FROM ");
//			contents.append(tableName);
//			contents.append(") TO STDOUT WITH DELIMITER '");
		
		contents.append("(");
		contents.append(profile.getLoadTableSql());
		contents.append(")");
		
		
		contents.append(" TO STDOUT WITH DELIMITER '");
		contents.append(delimiter);
		contents.append("'");
//		System.out.println(contents.toString());
		return contents.toString();
	}

	/**
	 * 导出线程run方法
	 */
	public void run() {
		CopyManager copyManager;
		BaseConnection connection = null;
		SimpleDateFormat sdf = new SimpleDateFormat("yyyy/MM/dd HH:mm:ss.SSS");
		logger.info(">>>>>>>>>>>>>>>>>>>>读取数据库数据开始<<<<<<<<<<<<<<<"+sdf.format(new Date()));
		try {
		    // 建立数据库连接
			connection =  (BaseConnection) psqldb.getConnection();
			copyManager = new CopyManager(connection);
			// copy to stdout
			String copyCommand = getCopyCommand();
			logger.info("copyCommand="+copyCommand);
			copyManager.copyOut(copyCommand, pipedOutputStream);
		} catch (SQLException e) {
			Helper.insertTableErrorInf(task, tableTask, "", "", "", 0, e.getMessage());
			// TODO Auto-generated catch block
			e.printStackTrace();
		} catch (IOException e) {
			Helper.insertTableErrorInf(task, tableTask, "", "", "", 0, e.getMessage());
			e.printStackTrace();
		} finally {
			try {
				pipedOutputStream.close();
				logger.info(">>>>>>>>>>>>>>>>>>>>读取数据库数据结束<<<<<<<<<<<<<<<"+sdf.format(new Date()));
			} catch (IOException e) {
				e.printStackTrace();
			}
			psqldb.closeConnection(connection);
		}
	}

	public PostgreSQLProfile getProfile() {
		return profile;
	}

	public void setProfile(PostgreSQLProfile profile) {
		this.profile = profile;
	}
}