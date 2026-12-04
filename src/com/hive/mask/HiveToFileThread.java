package com.hive.mask;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.sql.Blob;
import java.sql.Clob;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.TimeZone;

import org.apache.hadoop.fs.FSDataOutputStream;
import org.apache.log4j.Logger;

import beans.JavaClassReaderInterface;

import com.core.mask.DbToDbThread;
import com.core.mask.DbtoFileThread;
import com.core.pool.ThreadPool;
import com.core.scan.MaskingInfo;
import com.core.utils.FileUtils;
import com.core.utils.Helper;
import com.core.utils.RetMsg;
import com.core.utils.StringEncrypter.EncryptionException;
import com.hive.bean.HiveSqlBean;
import com.hive.utils.HiveBroker;
import com.hive.utils.HiveHelper;
import com.oracle.utils.OracleBroker;
import com.oracle.utils.OracleHelper;
import com.zhhr.dao.SourceTargetDefMapper;
import com.zhhr.dao.TableColumnsTaskMapper;
import com.zhhr.dao.TablePagingMapper;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.TableColumnsTask;
import com.zhhr.entity.TablePaging;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.SpringUtil;

/**
 * hive,insert脱敏线程
 * 
 * @author zcy
 */
@SuppressWarnings("unchecked")
public class HiveToFileThread extends DbtoFileThread implements Runnable {

	Logger logger = Logger.getLogger(HiveToFileThread.class);
	ThreadPool pool = null;
	String sourceId;
	String sourceOwner;
	String sourceTable;
	String targetId;
	String targetOwner;
	String targetTable;
	String thread_sql;
	Task task;
	TableTask tableTask;
	String tablePaging_id = null;
	boolean isTaskRun = false; // 任务线程池
	String realPath = null;
	String databasecharacter = null;

	int pagingNumber = 0;
	int logFlag = 0;

	File file;
	String delimiter = null;// 分隔字符
	List<String> writeToDeskList = new ArrayList<String>();

	long sourceCount = 0;

	boolean whetherCreateColumnName = false;

	public HiveToFileThread(int pagingNumber, ThreadPool pool, Task task,
			TableTask tableTask, String sourceId, String sourceOwner,
			String sourceTable, String targetId, String targetOwner,
			String targetTable, String thread_sql, String tablePaging_id,
			boolean isTaskRun, String realPath, String databasecharacter,
			File file, String delimiter, boolean whetherCreateColumnName) {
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
		this.databasecharacter = databasecharacter;
		this.file = file;
		this.delimiter = delimiter;
		this.whetherCreateColumnName = whetherCreateColumnName;
	}

	public Connection getDbConnection(String sourceTargetId) {
		HiveBroker hb = new HiveBroker();
		Connection conn = null;
		try {
			conn = hb.getConnectionBySourceTargetId(sourceTargetId);
		} catch (ClassNotFoundException e) {
			e.printStackTrace();
		} catch (EncryptionException e) {
			e.printStackTrace();
		} catch (SQLException e) {
			e.printStackTrace();
		}
		return conn;
	}


	public void run() {
		// 如果是无头文件有列名则在第一个文件中写入列明
		// if(this.pagingNumber == 0&&this.whetherCreateColumnName){
		if (this.whetherCreateColumnName) {
			super.writeHeaderColumnNameToFile(this.delimiter, this.tableTask,
					this.databasecharacter, this.file);
		}
		logger.info(this.tableTask.getTableOwner() + "."+ this.tableTask.getTableName() + "线程" + this.pagingNumber
				+ "启动!执行sql=:" + this.thread_sql);
		super.updateTableTaskStatus(this.tableTask.getTableId(), 8, 3);
		//boolean no_skip_dirty_data = true; // 不过过脏数据
		//boolean skip_dirty_data = false; // 跳过脏数据

		// 1.获取连接,定义变量,提取本次执行的前提条件
		Connection sourceConn = getDbConnection(this.sourceId);
		Statement source_st = null;
		ResultSet source_rs = null;
		// ResultSetMetaData rsmd = null;
		try {
			source_st = sourceConn.createStatement();
			source_rs = source_st.executeQuery(this.thread_sql);
			// rsmd = source_rs.getMetaData();
		} catch (SQLException e2) {
			logger.error(">>>>>>>>>>>>>前提条件出错:" + e2.getMessage());
			super.updateTablePagingStatus(tablePaging_id, 3);
			return;
		}

		String interfaceUrl = this.realPath + "/WEB-INF/classes/beans/";// set算法接口的路径
		String LOG_FILE_PATH = ParamUtil.getParamValue("LOG_FILE_PATH");

		// 3.脱敏执行
		TableColumnsTaskMapper tctm = (TableColumnsTaskMapper) SpringUtil
				.getBean("tableColumnsTaskMapper");

		// 获取所有的脱敏列
		MaskingInfo maskingInfo = null;
		Helper helper = new Helper();
		try {
			maskingInfo = helper.getRuleAssigns(LOG_FILE_PATH, interfaceUrl,tableTask.getTableId());
		} catch (IOException e) {
			e.printStackTrace();
			RetMsg retMsg = new RetMsg();
			retMsg.setRetCode("9972");
			retMsg.setRetMessage("获取算法信息异常:" + e.getMessage());
			super.updateTablePagingStatus(tablePaging_id, 3);
			return;
		}
		List<?> colNames = (List<?>) maskingInfo.getMaskCols();
		JavaClassReaderInterface[] clReader = (JavaClassReaderInterface[]) maskingInfo.getClReaders();
		List<TableColumnsTask> list = tctm.getTableColumnsTaskListByTableId(tableTask.getTableId());

		long submit_num = tableTask.getSubmitNumber(); // 批量提交数
		long submit_batch = 1; // 提交批次
		long sourceCount = 0L;

		try {
			long data_length = 0L;
			int noOfColumns = list.size();// 列的数量
		    //Long noOfColumns = tableTask.getSourceCount();
			// int noOfColumns = rsmd.getColumnCount();
			String column = "";
			while ((source_rs != null) && (source_rs.next())) {
				data_length++;
				++sourceCount;
				if (pool.IS_POOL_STOP) {
					break;
				}
				int index = -1;
				String columnTypeName = null;
				String maskedString = "";// 脱敏后的字符串
				for (int count = 0; count < noOfColumns; count++) {
					// column = rsmd.getColumnName(count);
					column = list.get(count).getColumnName();
					columnTypeName = list.get(count).getDataType();
					index = colNames.indexOf(column);
					try {
						String strValue = "";
						try {
							
							strValue = source_rs.getObject(column)==null?"\\N":source_rs.getObject(column).toString()
									.trim();
						} catch (Exception e) {
							logFlag++;
							if (20 >= logFlag) {
								logger.error(this.tableTask.getTableOwner()
										+ "." + this.tableTask.getTableName()
										+ "线程" + this.pagingNumber + "第"
										+ count + "列异常:" + e.getMessage());
							}
							strValue = "";
						}
						if (null == strValue) { //
							maskedString += delimiter;
							continue;
						}else {
							if (index >= 0) {
								if ("".equals(strValue.trim())) {
									strValue = " ";
								} else {
									strValue = clReader[index].encrypt(strValue);
								}
								if (strValue.length() < 1) {
									strValue = " ";
								}
							}
						}
							
						maskedString += strValue + delimiter;
					} catch (Exception e) {
						logFlag++;
						if (20 >= logFlag) {
							logger.error(this.tableTask.getTableOwner() + "."
									+ this.tableTask.getTableName() + "线程"
									+ this.pagingNumber + "第" + count + "列异常:"
									+ e.getMessage());
						}
					}
				}
				// 结果集中一行数据拼接的字符串添加到数组
				maskedString = maskedString.replace("\n", "").replace("\r", "");
				maskedString = maskedString.substring(0,
						maskedString.lastIndexOf(delimiter));

				writeToDeskList.add(maskedString);
				maskedString = null;
				if (data_length == (submit_num * submit_batch)) {
					submit_batch++;
					writeStringListToDisk(writeToDeskList, databasecharacter,
							this.file);
					writeToDeskList.clear();
				}
			}
			if (writeToDeskList.size() > 0
					&& writeToDeskList.size() < submit_num) {
				writeStringListToDisk(writeToDeskList, databasecharacter,
						this.file);
				writeToDeskList.clear();
				writeToDeskList = null;
			}
			super.updateTablePagingStatus(tablePaging_id, 2);

		} catch (SQLException e) {
			logFlag++;
			if (20 >= logFlag) {
				e.printStackTrace();
				logger.error(this.targetOwner + this.targetTable
						+ e.getMessage());
			}
			// 4_2.执行完分页线程更新状态
			super.updateTablePagingStatus(tablePaging_id, 3);

		} finally {
			// 线程结束后处理
			logger.info(tableTask.getTableName() + ":分页" + pagingNumber
					+ " 执行完成!");

			super.superupdateTableTaskCount(this.tableTask.getTableId(),
					sourceCount);
			boolean onThreadFinished = super.onThreadFinished(tableTask, task,
					sourceConn);
			logger.debug(onThreadFinished);
			if (null != source_rs) {
				try {
					source_rs.close();
				} catch (SQLException e) {
					e.printStackTrace();
				}
			}
			if (null != source_st) {
				try {
					source_st.close();
				} catch (SQLException e) {
					e.printStackTrace();
				}
			}
			try {
				if (null != sourceConn && !sourceConn.isClosed()) {
					sourceConn.close();
				}
			} catch (SQLException e) {
				e.printStackTrace();
			}

		}
		logger.info(this.tableTask.getTableOwner() + "."
				+ this.tableTask.getTableName() + "线程" + this.pagingNumber
				+ "结束!");
	}

}
