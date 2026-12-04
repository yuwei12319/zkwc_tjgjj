package com.oceanbaseoracle.mask.oboracle2file;

import beans.JavaClassReaderInterface;
import com.core.mask.DbtoFileThread;
import com.core.pool.ThreadPool;
import com.core.scan.MaskingInfo;
import com.core.utils.*;
import com.core.utils.StringEncrypter.EncryptionException;
import com.oceanbaseoracle.utils.OBOracleBroker;
import com.zhhr.dao.BaseInfoMapper;
import com.zhhr.dao.SourceTargetDefMapper;
import com.zhhr.dao.TableTaskMapper;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.SpringUtil;
import org.apache.commons.lang3.StringEscapeUtils;
import org.apache.log4j.Log4jUtil;
import org.apache.log4j.Logger;

import java.io.*;
import java.sql.Connection;
import java.util.LinkedList;
import java.util.List;
import java.util.Queue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

/**
 * oracle to file execute thread
 * 
 * @author zhangxiaoshan
 *
 */
public class OBOracleExpFileToFileThread extends DbtoFileThread implements Runnable {

	Logger logger = Logger.getLogger(OBOracleExpFileToFileThread.class);
	ThreadPool pool = null;
	String sourceId;
	String sourceOwner;
	String sourceTable;
	String targetId;
	String targetOwner;
	String targetTable;
	String thread_sql;
	String filePath;
	Task task;
	TableTask tableTask;
	String tablePaging_id = null;
	boolean isTaskRun = false; // 任务线程池
	String realPath = null;
	String fileCharset = null;
	SourceTargetDef sourceDef;

	int pagingNumber = 0;
	int logFlag = 0;
	File file;
	String delimiter = null;// 分隔字符
	// List<String> writeToDeskList = new ArrayList<String>();

	boolean whetherCreateColumnName = false;
	// 获取MS脱敏方式参数
	String dealModel = null;// 脱敏模式--脱敏
	BaseInfoMapper baseInfoMapper = (BaseInfoMapper) SpringUtil.getBean("baseInfoMapper");

	String DBCharset;
	String[] columns = null;
	// 存放文件名称
	Queue<String> fileQueue = new LinkedList<String>();
	// 脱敏数据库数量
	private AtomicLong atomicSum = new AtomicLong(0);
	private volatile int shellResult = Integer.MAX_VALUE;
	// 同表多次脱敏区别标识
	String configIdMs = null;

	public OBOracleExpFileToFileThread(int pagingNumber, ThreadPool pool, Task task, TableTask tableTask, String sourceId,
			String sourceOwner, String sourceTable, String targetId, String targetOwner, String targetTable,
			String thread_sql, String tablePaging_id, boolean isTaskRun, String realPath, String fileCharset, File file,
			String delimiter, boolean whetherCreateColumnName, String DBCharset, String[] columns,String filePath,SourceTargetDef sourceDef) {
		this.pagingNumber = pagingNumber;
		this.pool = pool;
		this.task = task;
		this.tableTask = tableTask;
		this.sourceId = sourceId;
		this.sourceOwner = sourceOwner;
		this.sourceTable = sourceTable;
		this.targetId = targetId;
		this.targetOwner = targetOwner;
		this.targetTable = targetTable;
		this.thread_sql = thread_sql;
		this.tablePaging_id = tablePaging_id;
		this.isTaskRun = isTaskRun;
		this.realPath = realPath;
		this.fileCharset = fileCharset;
		this.file = file;
		this.delimiter = delimiter;
		this.whetherCreateColumnName = whetherCreateColumnName;
		this.DBCharset = DBCharset;
		this.columns = columns;
		this.filePath = filePath;
		this.sourceDef = sourceDef;
	}

	public OBOracleExpFileToFileThread(int pagingNumber, ThreadPool pool, Task task, TableTask tableTask, String sourceId,
			String sourceOwner, String sourceTable, String targetId, String targetOwner, String targetTable,
			String thread_sql, String tablePaging_id, boolean isTaskRun, String realPath, String databasecharacter,
			File file, String delimiter, boolean whetherCreateColumnName, String dealModel, String configIdMs,
			String[] columns,String filePath,SourceTargetDef sourceDef) {
		this.pagingNumber = pagingNumber;
		this.pool = pool;
		this.task = task;
		this.tableTask = tableTask;
		this.sourceId = sourceId;
		this.sourceOwner = sourceOwner;
		this.sourceTable = sourceTable;
		this.targetId = targetId;
		this.targetOwner = targetOwner;
		this.targetTable = targetTable;
		this.thread_sql = thread_sql;
		this.tablePaging_id = tablePaging_id;
		this.isTaskRun = isTaskRun;
		this.realPath = realPath;
		//this.fileCharset = fileCharset;
		this.file = file;
		this.delimiter = delimiter;
		this.whetherCreateColumnName = whetherCreateColumnName;
		this.dealModel = dealModel;
		this.configIdMs = configIdMs;
		this.columns = columns;
		this.filePath = filePath;
		this.sourceDef = sourceDef;
	}

	public Connection getDbConnection(String sourceTargetId) {
		OBOracleBroker ob = new OBOracleBroker();
		Connection conn = ob.getOBOracleConnById(sourceTargetId);
		return conn;
	}
	
	public Connection getServiceDbConnection(String sourceTargetId) throws Exception {
		OBOracleBroker ob = new OBOracleBroker();
		Connection conn = ob.makeOBOracleServiceNameConnection(sourceTargetId);
		return conn;
	}

	/**
	 * 使用shell脚本脱敏
	 */
	public void run() {
	//	if(true){
	//		FileUtils.mkDirDel(tableTask.getTargetTableOwner()+tableTask.getTableOwner()+"/"+tableTask.getTableName());
		//	return;
		//}
		Logger task_logger = Log4jUtil.getLogger("TASK_" + this.task.getId());
		this.delimiter = this.delimiter.replace("\\|", "|");
		logger.info("filePath=:"+filePath+"|fileCharset-" + fileCharset + "shellMaskrun 数据库字符集==：" + this.DBCharset);
		//logger.info("filePath=:"+file.getPath());
		// 如果是无头文件有列名则在第一个文件中写入列明
		// if(this.pagingNumber == 0&&this.whetherCreateColumnName){
		if (this.whetherCreateColumnName) {
			super.writeHeaderColumnNameToFile(this.delimiter, this.tableTask, this.fileCharset, this.file);
		}
		logger.info(this.tableTask.getTableOwner() + "." + this.tableTask.getTableName() + "线程" + this.pagingNumber
				+ "启动!执行sql=:" + this.thread_sql);
		task_logger.info(this.tableTask.getTableOwner() + "." + this.tableTask.getTableName() + "线程" + this.pagingNumber
				+ "启动!执行sql=:" + this.thread_sql);
		super.updateTableTaskStatus(this.tableTask.getTableId(), 8, 3);
		// 1.获取连接,定义变量,提取本次执行的前提条件
		Connection sourceConn = getDbConnection(this.sourceId);
		String interfaceUrl = this.realPath + "/WEB-INF/classes/beans/";// set算法接口的路径
		String LOG_FILE_PATH = ParamUtil.getParamValue("LOG_FILE_PATH");
		// 3.脱敏执行
		// 获取所有的脱敏列
		MaskingInfo maskingInfo = null;
		Helper helper = new Helper();
		try {
			if ("MSMODEL".equals(dealModel)) {
				maskingInfo = helper.getRuleAssignsMs(LOG_FILE_PATH, interfaceUrl, tableTask.getTableId(), configIdMs);
			} else {
				maskingInfo = helper.getRuleAssigns(LOG_FILE_PATH, interfaceUrl, tableTask.getTableId());
			}
			if (!"0000".equals(maskingInfo.getRetCode())) {
				Helper.insertTableErrorInf(task, tableTask, "", "", this.thread_sql, 0, maskingInfo.getRetMessage());
				return;
			}
		} catch (IOException e) {
			e.printStackTrace();
			RetMsg retMsg = new RetMsg();
			retMsg.setRetCode("9972");
			retMsg.setRetMessage("获取算法信息异常:" + e.getMessage());
			super.updateTablePagingStatus(tablePaging_id, 3);
			Helper.insertTableErrorInf(task, tableTask, "", "", this.thread_sql, 0, "获取算法信息异常:" + e.getMessage());
			return;
		}
		final List<?> colNames = (List<?>) maskingInfo.getMaskCols();
		final JavaClassReaderInterface[] clReader = (JavaClassReaderInterface[]) maskingInfo.getClReaders();
		// List<TableColumnsTask> list =
		// tctm.getTableColumnsTaskListByTableId(tableTask.getTableId());
		final long submitNum = tableTask.getSubmitNumber(); // 批量提交数
		long submit_batch = 1; // 提交批次
		// long sourceCount = 0L;
		String retMessage = "";// 返回信息
		Connection service_conn = null;
		try {
		//	long data_length = 0L;
			//登陆验证：
			service_conn = getServiceDbConnection(this.sourceId);
			//execShell(this.thread_sql);
			Long startTime = System.currentTimeMillis();
			String[] shells = { "/bin/sh", "-c", this.thread_sql };
			Process process = Runtime.getRuntime().exec(shells);
			process.waitFor();
			InputStream in = process.getInputStream();
			BufferedReader read = new BufferedReader(new InputStreamReader(in));
			String line = null;
			while((line = read.readLine())!=null){
				logger.info(line);
			}

			//String[] str2=new String[]{this.thread_sql };

//			ShellUtils.exec(str2);
			Long endTime = System.currentTimeMillis();

			logger.info("daochu完成!用时"+(endTime-startTime)/1000+"秒！"+this.thread_sql);
			// 读取 MASKING MOVE
			long start = System.currentTimeMillis();

			{
				final String sourcePath = fileQueue.poll();
				final String tableId = tableTask.getTableId();
				// final String sourceDBharset=this.DBCharset;


				String maskFilePath = tableTask.getTargetTableOwner()+tableTask.getTableOwner()+"_"+tableTask.getTableName()+"/data/DDP1/TABLE/"+tableTask.getTableName()+".mask";
				//DDP1_HR_TEST2/data/DDP1/TABLE/CUSTOM_SQL.csv
//-------------
				logger.info(maskFilePath + "，添加到线程池中。。。");
					BufferedWriter writer = null;
					BufferedReader reader = null;
					try {
						// 脱敏
						// reader = new BufferedReader(new InputStreamReader(new
						// FileInputStream(sourcePath),
						// "WE8ISO8859P1".equals(DBCharset)?"ISO-8859-1":fileCharset));
						reader = new BufferedReader(new InputStreamReader(new FileInputStream(maskFilePath),
								"WE8ISO8859P1".equals(DBCharset) ? "GBK" : DBCharset));
						//writer = new BufferedWriter(new OutputStreamWriter(
						//		new FileOutputStream(maskFilePath.replace(".mask", "")), fileCharset));
						writer = new BufferedWriter(new OutputStreamWriter(
										new FileOutputStream(filePath), fileCharset));
						logger.info("DBCharset="+DBCharset + "read:"
								+ ("WE8ISO8859P1".equals(DBCharset) ? "ISO-8859-1" : fileCharset)
								+ " write=" + fileCharset);
						StringBuffer maskLineBuffer = new StringBuffer();
						int index = -1;
						int count = 0;
						while (reader.ready()) {
							// data_length++;
//							            				if (pool.IS_POOL_STOP) {
//							            					break;
//							            				}

							String[] lines = reader.readLine().split(StringEscapeUtils.unescapeJava("\003"), -1);
							try {
								for (int i = 0; i < columns.length; i++) {
									index = colNames.indexOf(columns[i]);
									try{
										maskLineBuffer.append((index > -1 ? clReader[index].encrypt(lines[i]) : lines[i])+ delimiter);
										//String[] aa = "a".split(",");
										//System.out.println(aa[4]);
									}catch(Exception e){
										logger.error(maskFilePath + " ，有脏数据，原值保留！"+e);
										maskLineBuffer.append(lines[i]+ delimiter);
									}

								}
							} catch (Exception e) {
								logger.error(maskFilePath + " ，有脏数据，跳过..."+e);
								//e.printStackTrace();
								continue;
							}
							writer.write(maskLineBuffer.substring(0, maskLineBuffer.lastIndexOf(delimiter))+ "\r\n");
							maskLineBuffer.setLength(0);
							atomicSum.incrementAndGet();
							count++;
							if (count % (submitNum * 10) == 0) {
								logger.info(filePath + " 写入文件:" + atomicSum.get());
								writer.flush();
							}
						}
						writer.flush();
						maskLineBuffer.setLength(0);
						writer.close();
						logger.info(filePath + " 脱敏完成，耗时:"+ (System.currentTimeMillis() - start) / 1000.0 + " 秒");
					} catch (Exception e) {
						logger.info(sourcePath + " ,脱敏异常");
						e.printStackTrace();
					} finally {
						if (null != writer) {
							try {
								writer.close();
							} catch (IOException e) {
								e.printStackTrace();
							}
						}
						updateTargetCount(tableId, atomicSum.get());
						//if ("MASKING".equals(tableTask.getBussineType()) || "ZMASK".equals(tableTask.getBussineType())) {
						if (true) {
							File file = new File(maskFilePath);
							logger.info(maskFilePath + " ,删除文件成功.............");
							file.delete();
							FileUtils.delDir(tableTask.getTargetTableOwner()+tableTask.getTableOwner()+"_"+tableTask.getTableName());

							FileUtils.delDir(tableTask.getTargetTableOwner()+tableTask.getTableOwner()+"/"+tableTask.getTableName());

						}
					}

				}
//-------------
			logger.info(this.targetOwner + this.targetTable + " 脱敏成功，耗时：" + (System.currentTimeMillis() - start) / 1000.0);
			super.updateTablePagingStatus(tablePaging_id, 2);
		} catch (Exception e) {
			e.printStackTrace();
			retMessage = e.getMessage();
			logFlag++;
			if (20 >= logFlag) {
				Helper.insertTableErrorInf(task, tableTask, "", "", this.thread_sql, (int) submit_batch,e.getMessage());
				e.printStackTrace();
				logger.error(this.targetOwner + this.targetTable + ":" + e.getMessage());
				task_logger.error(this.targetOwner + this.targetTable + ":" + e.getMessage());
			}
			// 4_2.执行完分页线程更新状态
			super.updateTablePagingStatus(tablePaging_id, 3);
			super.updateTableTaskStatus(tableTask.getTableId(), StringUtils.getRetMessage(retMessage,300), 5);
		} finally {
			// 线程结束后处理
			logger.info(tableTask.getTableName() + ":分页" + pagingNumber + " 执行完成!");
			task_logger.info(tableTask.getTableName() + ":分页" + pagingNumber + " 执行完成!");

			// TableTaskManager.updateTableTargetCount(this.tableTask.getTableId(),
			// atomicSum.get());
			//if ("MASKING".equals(tableTask.getBussineType()) || "ZMASK".equals(tableTask.getBussineType())) {
			if(true){
				updateTargetCount(this.tableTask.getTableId(), atomicSum.get());
			}
			boolean onThreadFinished = false;
				onThreadFinished = super.onOcenbaseOracleThreadFinished(tableTask, task, sourceConn);
			logger.info(onThreadFinished);
			task_logger.info(onThreadFinished);
			try {
				if (null != sourceConn && !sourceConn.isClosed()) {
					sourceConn.close();
					sourceConn = null;
				}
				if (null != service_conn && !service_conn.isClosed()) {
					service_conn.close();
					service_conn = null;
				}
				
			} catch (Exception e) {
				e.printStackTrace();
			}

		}
		logger.info(this.tableTask.getTableOwner() + "." + this.tableTask.getTableName() + "线程" + this.pagingNumber
				+ "结束!");
		task_logger.info(this.tableTask.getTableOwner() + "." + this.tableTask.getTableName() + "线程" + this.pagingNumber
				+ "结束!");
	}

	private void checkServiceName() {
		
		//Connection 
	}
	/**
	 * 验证登陆->客户端方式导出，用的是oracle 的serviceName服务名 不是sid 实例名
	 * @return
	 */
	private boolean checkSqlplus() {
		// TODO Auto-generated method stub
		SourceTargetDefMapper sourceTargetDefDao = (SourceTargetDefMapper)SpringUtil.getBean("sourceTargetDefMapper");
		SourceTargetDef sourceTargetDef = sourceTargetDefDao.selectByPrimaryKey(this.sourceId);
		String ORACLE_EXPORTTOOL_PATH = ParamUtil.getParamValue("ORACLE_EXPORTTOOL_PATH");
		ORACLE_EXPORTTOOL_PATH = ORACLE_EXPORTTOOL_PATH.replace("/sqluldr2", "/sqlplus");
		String password="";
		String userName = sourceTargetDef.getDatabaseUser();
		String SID = sourceTargetDef.getDatabaseName();
		String IP = sourceTargetDef.getIpAddress();
		int port = sourceTargetDef.getPortNumber();
		try {
			StringEncrypter stringEncrypter = new StringEncrypter("DESede");
			 password = stringEncrypter.decrypt(sourceTargetDef.getDatabasePassword());
		} catch (EncryptionException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
		String executeSqlplus = ORACLE_EXPORTTOOL_PATH +" "+userName+"/"+password+"@"+IP+":"+port+"/"+SID;
		logger.info("sqlplus执行语句=："+executeSqlplus);
		//ORACLE导出工具地址
		//ORACLE_EXPORTTOOL_PATH
		///usr/lib/oracle/11.1/client64/bin/sqluldr2
		/**
		 * SQL*Plus: Release 11.1.0.7.0 - Production on Thu Nov 25 10:50:15 2021
Copyright (c) 1982, 2008, Oracle.  All rights reserved.
Connected to:
Oracle Database 19c Enterprise Edition Release 19.0.0.0.0 - Production
-------------------------------
SQL*Plus: Release 11.1.0.7.0 - Production on Thu Nov 25 10:53:35 2021
Copyright (c) 1982, 2008, Oracle.  All rights reserved.
ERROR:
ORA-12514: TNS:listener does not currently know of service requested in connect
descriptor
--------------------------------------
SQL*Plus: Release 11.1.0.7.0 - Production on Thu Nov 25 10:54:52 2021
Copyright (c) 1982, 2008, Oracle.  All rights reserved.
ERROR:
ORA-01017: invalid username/password; logon denied
--------------------------------------
SQL*Plus: Release 11.1.0.7.0 - Production on Thu Nov 25 10:56:53 2021
Copyright (c) 1982, 2008, Oracle.  All rights reserved.
ERROR:
ORA-12541: TNS:no listene
		 */
		ShellUtils ShellUtils  = new ShellUtils (); 
		String result = ShellUtils.callShellStr(executeSqlplus);
		logger.info("sqlplus登陆返回结果=："+result);
		//exit;
		 result = ShellUtils.callShellStr("exit;");
		logger.info("sqlplus登陆返回结果=："+result);
		return false;
	}

	private synchronized void updateTargetCount(String tableId, long targetCount) {
		TableTaskMapper tm = (TableTaskMapper) SpringUtil.getBean("tableTaskMapper");
		tm.updateTableTargetCount(tableId, targetCount);
	}


	private void execShell(final String shell) {
		Thread thread = new Thread(new Runnable() {
			@Override
			public void run() {
				try {
					Long start = System.currentTimeMillis();
					String[] shells = { "/bin/sh", "-c", shell };
					Process process = Runtime.getRuntime().exec(shells);
					StreamGobbler errorGobbler = new StreamGobbler(tableTask, null, process.getErrorStream(),
							LogType.ERROR);
					StreamGobbler outputGobbler = new StreamGobbler(tableTask, fileQueue, process.getInputStream(),
							LogType.OUTPUT);
					errorGobbler.start();
					outputGobbler.start();
					shellResult = process.waitFor();
					logger.info("Oracle 执行完成结果: " + shellResult + ",耗时：" + (System.currentTimeMillis() - start) / 1000.0
							+ " 秒。");

				} catch (Exception e) {
				}
			}
		});
		thread.start();
	}
//	private void execShell(final String shell) {
//		Thread thread = new Thread(new Runnable() {
//			@Override
//			public void run() {
//				try {
//					Long start = System.currentTimeMillis();
//					String[] shells = { "/bin/sh", "-c", shell };
//					Process process = Runtime.getRuntime().exec(shells);
//					StreamGobbler errorGobbler = new StreamGobbler(tableTask, null, process.getErrorStream(),
//							LogType.ERROR);
//					StreamGobbler outputGobbler = new StreamGobbler(tableTask, fileQueue, process.getInputStream(),
//							LogType.OUTPUT);
//					errorGobbler.start();
//					outputGobbler.start();
//					shellResult = process.waitFor();
//					logger.info("Oracle 执行完成结果: " + shellResult + ",耗时：" + (System.currentTimeMillis() - start) / 1000.0
//							+ " 秒。");
//
//				} catch (Exception e) {
//				}
//			}
//		});
//		thread.start();
//	}
}

/**
 * shell 日志输出
 * 
 * @author wangmin
 *
 */
class StreamGobbler extends Thread {
	Logger logger = Logger.getLogger(StreamGobbler.class);
	InputStream is;
	LogType logType;
	TableTask tableTask = null;
	Queue<String> fileList = null;

	StreamGobbler(TableTask tableTask, Queue<String> fileList, InputStream is, LogType logType) {
		this.tableTask = tableTask;
		this.fileList = fileList;
		this.is = is;
		this.logType = logType;
	}

	public void run() {
		try {
			InputStreamReader isr = new InputStreamReader(is);
			BufferedReader br = new BufferedReader(isr);
			String line = null;
			while ((line = br.readLine()) != null) {
				logger.info(tableTask.getTableName() + "->输出日志类型：[" + logType + "]>" + line);
				if (logType.equals(LogType.OUTPUT) && line.contains("output file") && line.contains("closed at")) {
					String path = line
							.substring(line.indexOf("output file") + "output file ".length(), line.indexOf("closed at"))
							.trim();
					logger.info("生成文件->" + path);
					fileList.add(path);
				}
			}
		} catch (IOException ioe) {
			ioe.printStackTrace();
		}
	}
	
}

//枚举类型，使用关键字enum
enum LogType {
	ERROR, OUTPUT
}