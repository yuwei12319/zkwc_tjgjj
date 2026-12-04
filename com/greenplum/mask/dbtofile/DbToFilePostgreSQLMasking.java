/**
 * 
 */
package com.greenplum.mask.dbtofile;

import java.io.IOException;
import java.io.PipedInputStream;
import java.io.PipedOutputStream;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.util.concurrent.atomic.AtomicLong;

import org.apache.log4j.Logger;

import com.greenplum.mask.dbtodb.CopyOutPg;
import com.greenplum.mask.dbtodb.PostgreSQLDatabase;
import com.greenplum.mask.dbtodb.PostgreSQLMaskThread;
import com.greenplum.mask.dbtodb.PostgreSQLProfile;
import com.greenplum.mask.dbtodb.output.CopyInMaskThread;
import com.greenplum.mask.dbtodb.output.CopyInPg;


/**
 * 主线程, 执行mask启动脱敏。
 * @author Charles Young
 */
public class DbToFilePostgreSQLMasking {
	
	Logger logger = Logger.getLogger(DbToFilePostgreSQLMasking.class);
	
    // 导出源库
	private PostgreSQLDatabase exportDB;

	// 脱敏配置
	private PostgreSQLProfile profile;

	// 表字段信息数组, 用于保存每行数据的字段信息
	private Object[] columnInfos;
	
	//数据库字符集
	private String databasecharacter;

	/**
	 * 构造函数, 当目标库和源库相同时使用。
	 * @param profile 脱敏配置
	 * @param exportDB 源数据库
	 */
	public DbToFilePostgreSQLMasking(PostgreSQLProfile profile, PostgreSQLDatabase exportDB) {
		this.profile = profile;
		this.exportDB = exportDB;
	}

	/**
	 * 脱敏过程
	 * @return 脱敏结果, 成功返回脱敏条数, 失败返回－1。
	 */
	public long mask() {
	    // 脱敏结果
		AtomicLong resultCount = new AtomicLong(-1L);
		// ＊读取源库数据。用于数据导出到脱敏线程。
		PipedOutputStream pipedOutputStream = new PipedOutputStream();
		PipedInputStream pipedInputStream = null;
		try {
			//将管道流链接
			pipedInputStream = new PipedInputStream(pipedOutputStream, 1 * 1024 * 1024);
		} catch (IOException e) {
			// 不可能异常
		};

		// 启动导出线程
		CopyOutPg copyOutPg = new CopyOutPg(exportDB, pipedOutputStream);
		copyOutPg.setDelimiter(profile.getDelimiter());
		copyOutPg.setTableName(profile.getLoadTable());
		Thread copyOutThread = new Thread(copyOutPg, "Thread-Export");
		copyOutThread.start();

		// 获取表的表字段和字段类型
		getColumnInfos();

		int thread_number = profile.getThreadNumber();
		PostgreSQLMaskThread maskThread = null;
		Thread[] maskThreads = null;
		Thread[] importThread = null;
		// 插入方式
		if (profile.isSectionCommit()) {
			logger.error("===============进入了非分段提交方式,暂时无法处理=================");
		} else {
		    // ＊导入数据管道流, 用于脱敏线程导入数据到目标表。
			PipedInputStream pipedInputStream2 = new PipedInputStream(1 * 1024 * 1024);
			PipedOutputStream pipedOutputStream2 = null;
			try {
				pipedOutputStream2 = new PipedOutputStream(pipedInputStream2);
			} catch (IOException e) {
				// 不可能异常
			}

			// 启动脱敏线程
			try {
				maskThread = new CopyInMaskThread(pipedInputStream, pipedOutputStream2,databasecharacter);
			} catch (Exception e) {
				e.printStackTrace();
			}
			maskThreads = startMaskThread(maskThread, thread_number);

			// 启动导入线程
			FileCopyInPg copyInPg = new FileCopyInPg(pipedInputStream2, resultCount);
			copyInPg.setDelimiter(profile.getDelimiter());
			copyInPg.setTableName(profile.getTargetTable());
			importThread = new Thread[1];
			importThread[0] = startThread(copyInPg, "Thread-CopyIn");
		}

		try {
		    // 等待导出线程结束
			copyOutThread.join();
			// 通知脱敏线程结束
			maskThread.finish();
			for (Thread t : maskThreads) {
				t.join();
			}
			// 释放脱敏线程资源
			maskThread.close();
			for (Thread ith : importThread) {
				ith.join();
			}
		} catch (InterruptedException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}

		return resultCount.get();
	}

	/**
	 * 启动一个命名线程。
	 * @param runnable 线程实例
	 * @param threadName 线程名称
	 * @return 线程
	 */
	private Thread startThread(Runnable runnable, String threadName) {
		Thread thread = new Thread(runnable, threadName);
		thread.start();
		return thread;
	}

	/**
	 * 启动脱敏线程。
	 * @param maskThread 脱敏线程实例
	 * @param threadNumber 线程数量
	 * @return 线程数组
	 */
	private Thread[] startMaskThread(PostgreSQLMaskThread maskThread, int threadNumber) {
		prepareMaskThread(maskThread);
		return startThread(maskThread, threadNumber, "Thread-Mask");
	}

	/**
	 * 启动多个命名线程。
	 * @param runnable 线程实例
	 * @param threadNumber 线程数目
	 * @param threadName 线程名称
	 * @return 线程数组
	 */
	private Thread[] startThread(Runnable runnable, int threadNumber, String threadName) {
		Thread[] threads = new Thread[threadNumber];
		for (int i=0; i<threadNumber; i++) {
			threads[i] = new Thread(runnable, threadName + "-" + i);
			threads[i].start();
		}
		return threads;
	}

	/**
	 * 配置脱敏线程参数
	 * @param maskThread 脱敏实例
	 */
	private void prepareMaskThread(PostgreSQLMaskThread maskThread) {
		maskThread.setColumns((String[]) columnInfos[0]);
		maskThread.setColumnTypes((int[]) columnInfos[1]);
		maskThread.setMaskMethodPairs(profile.getMaskMethodPairs());
		maskThread.setMaskPool(profile.getMethodPool());
	}

	/**
	 * 获取表字段信息。
	 */
	private void getColumnInfos() {
		Connection connection = exportDB.getConnection();
		String[] columns = null;
		int[] columnTypes = null;
		try {
			PreparedStatement stat = connection.prepareStatement(
					"SELECT * FROM " + profile.getLoadTable() + " LIMIT 1");
			ResultSet rs = stat.executeQuery();
			ResultSetMetaData rsmd = rs.getMetaData();
			int count = rsmd.getColumnCount();
			columns = new String[count];
			columnTypes = new int[count];
			for (int i=0; i<count; i++) {
				columns[i] = rsmd.getColumnName(i + 1);
				columnTypes[i] = rsmd.getColumnType(i + 1);
			}
		} catch (SQLException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
		columnInfos = new Object[] {columns, columnTypes};
	}

}
