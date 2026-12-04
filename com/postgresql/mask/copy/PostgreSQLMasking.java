/**
 * 
 */
package com.postgresql.mask.copy;

import java.io.IOException;
import java.io.PipedInputStream;
import java.io.PipedOutputStream;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;

import org.apache.log4j.Logger;

import com.core.mask.TableTaskManager;
import com.core.utils.Helper;
import com.postgresql.mask.copy.output.CopyInFile;
import com.postgresql.mask.copy.output.CopyInMaskThread;
import com.postgresql.mask.copy.output.CopyInPg;
import com.postgresql.mask.copy.output.InsertPg;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;

/**
 * 主线程, 执行mask启动脱敏。
 * @author Charles Young
 */
public class PostgreSQLMasking {
	
	Logger logger = Logger.getLogger(PostgreSQLMasking.class);
    // 导出数据库配置
	private PostgreSQLDatabase exportDB;

	// 导入数据库配置, 默认和导出数据库配置相同
	private PostgreSQLDatabase importDB;

	// 脱敏配置
	private PostgreSQLProfile profile;

	// 表字段信息数组, 用于保存每行数据的字段信息
	private Object[] columnInfos;
	
	//数据库字符集
	private String databasecharacter;
	
	//表任务
	private TableTask tableTask;
	//主任务
	private Task task;
	
	//目标文件信息
	private SourceTargetDef targetDef;
	
	//目标是否为文件(初始为否)
	private boolean targetIsFile = false;
	/**
	 * 构造函数, 当目标库和源库相同时使用。
	 * @param profile 脱敏配置
	 * @param exportDB 目标数据库/源数据库
	 */
	public PostgreSQLMasking(PostgreSQLProfile profile, PostgreSQLDatabase exportDB) {
		this.profile = profile;
		this.exportDB = exportDB;
		this.importDB = exportDB;
	}

	/**
	 * 构造函数(目标是文件会进入)
	 * @param profile 脱敏配置
	 * @param exportDB  源数据库
	 * @param importDB  目标数据库
	 * @param databasecharacter 数据库字符集
	 */
	public PostgreSQLMasking(PostgreSQLProfile profile, PostgreSQLDatabase exportDB,
			SourceTargetDef targetDef,String databasecharacter,TableTask tableTask,Task task) {
		this.profile = profile;
		this.exportDB = exportDB;
		this.targetDef = targetDef;
		this.databasecharacter=databasecharacter;
		this.tableTask=tableTask;
		this.task = task;
		this.targetIsFile = true;
	}
	
	/**
	 * 构造函数(目标是库进入)
	 * @param profile 脱敏配置
	 * @param exportDB  源数据库
	 * @param importDB  目标数据库
	 * @param databasecharacter 数据库字符集
	 */
	public PostgreSQLMasking(PostgreSQLProfile profile, PostgreSQLDatabase exportDB,
			PostgreSQLDatabase importDB,String databasecharacter,TableTask tableTask,Task task) {
		this.profile = profile;
		this.exportDB = exportDB;
		this.importDB = importDB;
		this.databasecharacter=databasecharacter;
		this.tableTask=tableTask;
		this.task = task;
	}

	/**
	 * 脱敏过程
	 * @return 脱敏结果, 成功返回脱敏条数, 失败返回－1。
	 */
	public long mask() {
	    // 脱敏结果
		AtomicLong resultCount = new AtomicLong(-1L);
		// ＊导出数据管道流。用于数据导出到脱敏线程。
		PipedOutputStream pipedOutputStream = new PipedOutputStream();
		PipedInputStream pipedInputStream = null;
		try {
			pipedInputStream = new PipedInputStream(pipedOutputStream, 1 * 1024 * 1024);
		} catch (IOException e) {
			logger.error(">>>>>>>>>>>>>>>创建管道流失败!<<<<<<<<<<<<<<<<<<<<<<"+e.getMessage());
			TableTask table=new TableTask();
			table.setTableId(tableTask.getTableId());
			table.setSourceCount(-1l);
			table.setStatus(5);//失败
			table.setRetmessage("创建管道流失败");
			TableTaskManager.updateTableTask(table);
			Helper.insertTableErrorInf(task, tableTask, "", "", "", 0, "创建管道流异常:"+e.getMessage());
			return -1;
		};

		// 启动导出线程
		CopyOutPg copyOutPg = new CopyOutPg(exportDB, pipedOutputStream);
		copyOutPg.setDelimiter(profile.getDelimiter());
		copyOutPg.setTableName(profile.getLoadTable());
		copyOutPg.setProfile(profile);
		copyOutPg.setTableTask(tableTask);
		copyOutPg.setTask(task);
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
			AtomicBoolean insertFinish = new AtomicBoolean(false);
			// ＊阻塞队列, 用于脱敏线程导入数据到目标表。
			BlockingQueue<String> blockingQueue = new LinkedBlockingQueue<String>(profile.getSectionLineCount() * 2);
			try {
				//maskThread = new InsertMaskThread(pipedInputStream, blockingQueue, insertFinish,databasecharacter);
			} catch (Exception e) {
				e.printStackTrace();
			}
			maskThreads = startMaskThread(maskThread, thread_number);

			//插入线程
			InsertPg insertPg = new InsertPg(importDB, blockingQueue);
			insertPg.setColumns((String[]) columnInfos[0]);
			insertPg.setColumnTypes((int[]) columnInfos[1]);
			insertPg.setDelimiter(profile.getDelimiter());
			insertPg.setTableName(profile.getTargetTable());
			insertPg.setSectionLineCount(profile.getSectionLineCount());
			// 启动多个插入线程
			int insert_thread_number = profile.getInsertThreadNumber();
			importThread = startThread(insertPg, insert_thread_number, "Thread-Insert");
//			int insert_thread_number = profile.getInsertThreadNumber();
//			PartCopyInPg pcipg = new PartCopyInPg(importDB, blockingQueue, insertFinish);
//			pcipg.setDelimiter(profile.getDelimiter());
//			pcipg.setTableName(profile.getTargetTable());
//			pcipg.setSectionLineCount(profile.getSectionLineCount());
//			pcipg.setSectionBufferSize(100 * 1024 * 1024);
//			startThread(pcipg, insert_thread_number, "Thread-Part-CopyIn");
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
				maskThread = new CopyInMaskThread(pipedInputStream, pipedOutputStream2,databasecharacter,profile.getDelimiter());
			} catch (Exception e) {
				e.printStackTrace();
				Helper.insertTableErrorInf(task, tableTask, "", "", "", 0, "启动脱敏线程异常:"+e.getMessage());
			}
			maskThreads = startMaskThread(maskThread, thread_number);
			
			if(targetIsFile){//脱敏到文件
				// 启动导入线程
				CopyInFile copyInFile = new CopyInFile(targetDef, pipedInputStream2, resultCount);
				copyInFile.setTableTask(tableTask);
				copyInFile.setTask(task);
				copyInFile.setPath(profile.getTargetTable());
				copyInFile.setDatabaseCharacter(databasecharacter);
				importThread = new Thread[1];
				importThread[0] = startThread(copyInFile, "Thread-CopyIn");
			}else{//脱敏到库
				// 启动导入线程
				CopyInPg copyInPg = new CopyInPg(importDB, pipedInputStream2, resultCount);
				copyInPg.setDelimiter(profile.getDelimiter());
				copyInPg.setTableName(profile.getTargetTable());
				copyInPg.setSkipRowCount(profile.getSkipRowCount());
				copyInPg.setErrorTable(profile.getErrorTable());
				copyInPg.setTableTask(tableTask);
				copyInPg.setTask(task);
				importThread = new Thread[1];
				importThread[0] = startThread(copyInPg, "Thread-CopyIn");
			}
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
		maskThread.setTableTask(tableTask);
		maskThread.setTask(task);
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
			logger.error(">>>>>>>>>>>>>>>>>获取字段信息失败!<<<<<<<<<<<<<<<<"+e.getMessage());
			Helper.insertTableErrorInf(task, tableTask, "", "", "", 0, "获取字段信息异常:"+e.getMessage());
			e.printStackTrace();
		}
		columnInfos = new Object[] {columns, columnTypes};
	}

}
