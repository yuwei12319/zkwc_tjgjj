package com.db2.mask;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.UnsupportedEncodingException;
import java.math.BigDecimal;
import java.sql.Blob;
import java.sql.Clob;
import java.sql.Connection;
import java.sql.Date;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Scanner;

import org.apache.log4j.Logger;

import beans.JavaClassReaderInterface;

import com.core.mask.DbtoFileThread;
import com.core.mask.TableTaskManager;
import com.core.pool.ThreadPool;
import com.core.scan.MaskingInfo;
import com.core.utils.Helper;
import com.oracle.utils.OracleBroker;
import com.zhhr.dao.TablePagingMapper;
import com.zhhr.entity.TablePaging;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.SpringUtil;

public class Db2ToFileThreadBeta extends DbtoFileThread implements Runnable {

	Logger logger = Logger.getLogger(Db2ToFileThreadBeta.class);
	ThreadPool pool = null;
	String sourceId;
	String sourceOwner;
	String sourceTable;
	String targetId;
	String targetOwner;
	String targetTable;
	Task task;
	TableTask tableTask;
	boolean isTaskRun = false; // 任务线程池
	String realPath = null;
	String databasecharacter = null;

	int logFlag = 0;
	File file;
	String delimiter = null;// 分隔字符
	List<String> writeToDiskList = new ArrayList<String>();
	Map<String, Long> amountOfWritedToFile = null;

	public Db2ToFileThreadBeta(ThreadPool pool, Task task, TableTask tableTask,
			String sourceId, String sourceOwner, String sourceTable,
			String targetId, String targetOwner, String targetTable,
			boolean isTaskRun, String realPath, String databasecharacter,
			File file, String delimiter, Map<String, Long> amountOfWritedToFile) {
		this.pool = pool;
		this.task = task;
		this.tableTask = tableTask;
		this.sourceId = sourceId;
		this.sourceOwner = sourceOwner;
		this.sourceTable = sourceTable;
		this.targetId = targetId;
		this.targetOwner = targetOwner;
		this.targetTable = targetTable;
		this.isTaskRun = isTaskRun;
		this.realPath = realPath;
		this.databasecharacter = databasecharacter;
		this.file = file;
		this.delimiter = delimiter;
		this.amountOfWritedToFile = amountOfWritedToFile;
	}

	public Connection getDbConnection(String sourceTargetId) {
		OracleBroker ob = new OracleBroker();
		Connection conn = ob.getOracleConnById(sourceTargetId);
		return conn;
	}

	public void run() {
		logger.info(this.tableTask.getTableOwner() + "."
				+ this.tableTask.getTableName() + "线程启动!");
		super.updateTableTaskStatus(this.tableTask.getTableId(), 8, 3);
		// 1.获取连接,定义变量,提取本次执行的前提条件
		Connection sourceConn = getDbConnection(this.sourceId);
		Statement source_st = null;
		ResultSet source_rs = null;
		ResultSetMetaData rsmd = null;

		String interfaceUrl = this.realPath + "/WEB-INF/classes/beans/";// set算法接口的路径
		String LOG_FILE_PATH = ParamUtil.getParamValue("LOG_FILE_PATH");
		// 获取所有的脱敏列
		MaskingInfo maskingInfo = null;
		Helper helper = new Helper();
		try {
			maskingInfo = helper.getRuleAssigns(LOG_FILE_PATH, interfaceUrl,
					tableTask.getTableId());
		} catch (IOException e) {
			logger.error(this.tableTask.getTableOwner() + "."
					+ this.tableTask.getTableName() + "获取算法信息异常!"
					+ e.getMessage());
			TableTask table = new TableTask();
			table.setTableId(tableTask.getTableId());
			table.setRetmessage("获取算法信息异常!" + e.getMessage());
			table.setStatus(5);// 失败
			TableTaskManager.updateTableTask(table);
			return;
		}

		// 脱敏列
		List<?> colNames = (List<?>) maskingInfo.getMaskCols();
		// 算法
		JavaClassReaderInterface[] clReader = (JavaClassReaderInterface[]) maskingInfo
				.getClReaders();

		// 获取分页sql
		TablePagingMapper tpm = (TablePagingMapper) SpringUtil
				.getBean("tablePagingMapper");
		List<TablePaging> list = tpm.getTablePagingListByTableIdAndPagingType(
				tableTask.getTableId(), 2);

		if (null == list || list.size() == 0) {
			logger.error(this.tableTask.getTableOwner() + "."
					+ this.tableTask.getTableName() + "分页sql为空!");
			TableTask table = new TableTask();
			table.setTableId(tableTask.getTableId());
			table.setRetmessage("分页sql为空!");
			table.setStatus(5);// 失败
			TableTaskManager.updateTableTask(table);
			return;
		}

		long submit_num = tableTask.getSubmitNumber(); // 批量提交数
		String thread_sql = "";
		try {
			mask: for (int i = 0; i < list.size(); i++) {
				thread_sql = list.get(i).getQuerysql();
				try {
					source_st = sourceConn.createStatement();
					source_rs = source_st.executeQuery(thread_sql);
					rsmd = source_rs.getMetaData();
				} catch (SQLException e) {
					logger.error(this.tableTask.getTableOwner() + "."
							+ this.tableTask.getTableName() + "前提条件出错!");
					TableTask table = new TableTask();
					table.setTableId(tableTask.getTableId());
					table.setRetmessage("前提条件出错!");
					table.setStatus(5);// 失败
					TableTaskManager.updateTableTask(table);
					return;
				}

				long submit_batch = 1; // 提交批次
				long sourceCount = 0L;
				long data_length = 0L;
				int noOfColumns = rsmd.getColumnCount();// 列的数量
				String column = "";
				int dataType = 0;
				while ((source_rs != null) && (source_rs.next())) {

					data_length++;
					++sourceCount;
					if (pool.IS_POOL_STOP) {
						break mask;
					}
					int index = -1;
					String maskedString = "";// 脱敏后的字符串
					for (int count = 1; count <= noOfColumns; count++) {

						dataType = rsmd.getColumnType(count);
						column = rsmd.getColumnName(count);
						index = colNames.indexOf(column);

						if ((dataType == 2) || (dataType == 3)
								|| (dataType == 4) || (dataType == 5)
								|| (dataType == -5) || (dataType == -6)
								|| (dataType == 7) || (dataType == 6)
								|| (dataType == -7) || (dataType == 8)
								|| (dataType == 100) || (dataType == 101)) {
							BigDecimal lValue = source_rs.getBigDecimal(count);
							if (source_rs.wasNull()) {
								maskedString += delimiter;
							} else {
								if (lValue == null) {
									maskedString += delimiter;
								} else {
									try {
										if (index >= 0) {
											long tempLV = clReader[index]
													.encrypt(lValue.longValue());
											lValue = BigDecimal.valueOf(tempLV);
										}
										maskedString += lValue + delimiter;
									} catch (Exception e) {
										try {
											throw new Exception(e.toString());
										} catch (Exception e1) {
											e1.printStackTrace();
										}
									}
								}
							}

						} else if ((dataType == 93) || (dataType == 91)) {
							if (dataType == 93) {
								Object ob = source_rs.getObject(count);
								try {
									if (ob == null) {
										maskedString += delimiter;
									} else {
										if (index >= 0) {
											Timestamp _ts_value = new Timestamp(
													clReader[index]
															.encrypt(
																	(Date) source_rs
																			.getDate(count))
															.getTime());
											maskedString += _ts_value
													+ delimiter;
										} else {
											maskedString += ob.toString()
													+ delimiter;
										}
									}
								} catch (Exception e) {
									e.printStackTrace();
									try {
										throw new Exception(e.toString());
									} catch (Exception e1) {
										e1.printStackTrace();
									}
								}
							} else {
								java.sql.Date dateValue = source_rs
										.getDate(count);
								if (source_rs.wasNull()) {
									maskedString += delimiter;
								} else {
									if (index >= 0) {
										String strValue = dateValue.toString();
										if ("".equals(strValue.trim())) {
											maskedString += delimiter;
										} else {
											try {
												dateValue = clReader[index]
														.encrypt(dateValue);

												maskedString += dateValue
														.toString()
														+ delimiter;
											} catch (Exception e) {
												e.printStackTrace();
												try {
													throw new Exception(e
															.toString());
												} catch (Exception e1) {
													e1.printStackTrace();
												}
											}
										}
									} else {
										maskedString += dateValue.toString()
												+ delimiter;
									}
								}
							}
						} else {
							byte[] b;
							if ((dataType == 12) || (dataType == 1)
									|| (dataType == -15) || (dataType == -16)
									|| (dataType == -9)) {
								String strValue = source_rs.getString(count);

								if (source_rs.wasNull()) {
									maskedString += delimiter;
								} else {
									try {
										if (index >= 0) {
											if ("".equals(strValue.trim())) {
												maskedString += strValue+delimiter;
											} else {
												strValue = clReader[index]
														.encrypt(strValue);
												maskedString += strValue
														+ delimiter;
											}
										} else {
											maskedString += strValue
													+ delimiter;
										}
									} catch (Exception e) {
										try {
											throw new Exception(e.toString());
										} catch (Exception e1) {
											e1.printStackTrace();
										}
									}
								}

							} else if (dataType == -1) {
								String strValue = source_rs.getString(count);
								if (source_rs.wasNull()) {
									maskedString += delimiter;
								} else {
									try {
										if (index >= 0) {
											if ("".equals(strValue.trim())) {
												maskedString += strValue+delimiter;
											} else {
												strValue = clReader[index]
														.encrypt(strValue);
												maskedString += strValue
														+ delimiter;
											}
										} else {
											maskedString += strValue
													+ delimiter;
										}
									} catch (Exception e) {
										try {
											throw new Exception(e.toString());
										} catch (Exception e1) {
											e1.printStackTrace();
										}
									}
								}

							} else if (dataType == 2004) {
								Blob blob = source_rs.getBlob(count);
								if (source_rs.wasNull()) {
									maskedString += delimiter;
								} else {
									String t = "";
									try {
										t = new String(blob.getBytes(1L,
												(int) blob.length()), databasecharacter);
									} catch (UnsupportedEncodingException e) {
										e.printStackTrace();
										try {
											throw new Exception(e.toString());
										} catch (Exception e1) {
											e1.printStackTrace();
										}
									}
									maskedString += t + delimiter;
								}
							} else if (dataType == 2005) {
								Clob clob = source_rs.getClob(count);
								if (source_rs.wasNull()) {
									maskedString += delimiter;
								} else {
									maskedString += getStringByClob(clob)
											+ delimiter;
								}
							} else if (dataType == -4 || dataType == -2 || dataType == -3) {
								InputStream is = source_rs.getBinaryStream(count);
								if (source_rs.wasNull())
									maskedString += delimiter;
								else
									maskedString += getStringByIs(is) + delimiter;
							}  else if (dataType == -1) {
								if (source_rs.wasNull()) {
									maskedString += delimiter;
								} else {
									maskedString += "" + delimiter;
								}
							} else if (dataType == 1111) {
								String bb = source_rs.getString(count);
								if (source_rs.wasNull())
									maskedString += delimiter;
								else
									maskedString += bb + delimiter;
							} else {
								String strValue = source_rs.getString(count);
								if (source_rs.wasNull()) {
									maskedString += delimiter;
								} else {
									if (index >= 0) {
										if ("".equals(strValue.trim())) {
											maskedString += strValue+delimiter;
										} else {
											try {
												strValue = clReader[index]
														.encrypt(strValue);
												maskedString += strValue
														+ delimiter;
											} catch (Exception e) {
												e.printStackTrace();
												try {
													throw new Exception(e
															.toString());
												} catch (Exception e1) {
													e1.printStackTrace();
												}
											}
										}
									} else {
										maskedString += strValue + delimiter;
									}
								}
							}
						}

					}
					// 结果集中一行数据拼接的字符串添加到数组
					// 回车 换行
					maskedString = maskedString.replace("\n", "").replace("\r",
							"");
					maskedString = maskedString.substring(0, maskedString
							.lastIndexOf(delimiter));

					writeToDiskList.add(maskedString);
					maskedString = null;
					if (data_length == (submit_num * submit_batch)) {
						submit_batch++;
						writeStringListToDisk(writeToDiskList,
								databasecharacter, this.file);
						logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程提交了:"+writeToDiskList.size());
						writeToDiskList.clear();
					}

				}
				if (writeToDiskList.size() > 0
						&& writeToDiskList.size() < submit_num) {
					writeStringListToDisk(writeToDiskList, databasecharacter,
							this.file);
					logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程提交了:"+writeToDiskList.size());
					writeToDiskList.clear();
				}
				// 更新每次写入的行数
				super.superupdateTableTaskCount(this.tableTask.getTableId(),
						sourceCount);
			}
			// 更新状态为成功
			TableTask table = new TableTask();
			table.setTableId(tableTask.getTableId());
			table.setEndDate(new java.util.Date());
			table.setStatus(4);// 成功
			TableTaskManager.updateTableTask(table);
			logger.info(this.tableTask.getTableOwner() + "."
					+ this.tableTask.getTableName() + "线程结束!");
		} catch (Exception e) {
			logFlag++;
			if (20 >= logFlag) {
				logger.error(this.tableTask.getTableOwner() + "."
						+ this.tableTask.getTableName() + "脱敏异常!"
						+ e.getMessage());
				e.printStackTrace();
			}
			// 修改表任务状态
			logger.error(this.tableTask.getTableOwner() + "."
					+ this.tableTask.getTableName() + "脱敏异常!" + e.getMessage());
			TableTask table = new TableTask();
			table.setTableId(tableTask.getTableId());
			table.setRetmessage("脱敏异常,详情查看日志 : " + e.getMessage());
			table.setStatus(5);// 失败
			TableTaskManager.updateTableTask(table);
			return;
		} finally {
			try {
				if (null != sourceConn && !sourceConn.isClosed()) {
					sourceConn.close();
				}
			} catch (SQLException e) {
				e.printStackTrace();
			}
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
		}
	}
	
	
	public String getStringByIs(InputStream is){
		 Scanner scanner = new Scanner(is, this.databasecharacter);
	        String text = scanner.useDelimiter("\\A").next();
	        System.out.println(text);
	        scanner.close();
			return text;
	}
	
}
