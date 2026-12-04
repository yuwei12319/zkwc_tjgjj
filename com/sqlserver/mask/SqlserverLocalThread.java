package com.sqlserver.mask;

import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;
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
import java.util.List;

import org.apache.log4j.Logger;

import beans.JavaClassReaderInterface;

import com.as400.utils.As400Broker;
import com.core.mask.DbToDbThread;
import com.core.scan.MaskingInfo;
import com.core.utils.ConnectionBroker;
import com.core.utils.Helper;
import com.core.utils.RetMsg;
import com.db2.utils.Db2Broker;
import com.sqlserver.utils.SqlserverUtils;
import com.zhhr.dao.TableColumnsTaskMapper;
import com.zhhr.entity.TableColumnsTask;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.SpringUtil;

/**
 * @author mysql本地脱敏线程
 */
@SuppressWarnings({ "unchecked", "unused" })
public class SqlserverLocalThread extends DbToDbThread implements Runnable {
	Logger logger = Logger.getLogger(SqlserverLocalTask.class);
	private String tableName;// 原表名
	private TableTask tableTask;
	private String thread_sql;// 分页脱敏sql
	private String id;// 分页表主键
	private String realPath;
	private String tableTmp;
	private Task task;
	private long threadNumber;
	private int logFlag;

	public SqlserverLocalThread(Task task, String tableName,
			TableTask tableTask, String thread_sql, String id, String realPath,
			String tableTmp, long threadNumber) {
		this.task = task;
		this.tableName = tableName;
		this.tableTask = tableTask;
		this.thread_sql = thread_sql;
		this.id = id;
		this.realPath = realPath;
		this.tableTmp = tableTmp;
		this.threadNumber = threadNumber;
	}
	public Connection getDbConnection(String sourceTargetId) {
		Connection conn = null;
		ConnectionBroker connB = new ConnectionBroker();
		try {
			conn = connB.makeSqlserverConnection(sourceTargetId);
		} catch (Exception e) {
			e.printStackTrace();
		}
		return conn;
	}

	public void run() {
		logger.info("SQLSERVER本地脱敏[" + tableName + "]线程" + this.threadNumber
				+ "启动!执行sql=:" + this.thread_sql);
		boolean no_skip_dirty_data = true; // 不过过脏数据
		boolean skip_dirty_data = false; // 跳过脏数据
		// 1.获取连接,定义变量,提取本次执行的前提条件
		Connection sourceConn = getDbConnection(this.tableTask.getSourceId());
		//关闭 IDENTITY_INSERT
		turnOffIdentityInsert(sourceConn ,this.tableTask);
		Statement source_st = null;
		PreparedStatement target_pst = null;
		ResultSet source_rs = null;
		ResultSetMetaData rsmd = null;
		int noOfColumns = 0;
		try {
		//	sourceConn.setAutoCommit(false);
			source_st = sourceConn.createStatement();
			logger.info("==Query=start线程" + this.threadNumber);
			source_rs = source_st.executeQuery(this.thread_sql);
			logger.info("==Query=end线程" + this.threadNumber);
			rsmd = source_rs.getMetaData();
			noOfColumns = rsmd.getColumnCount();
		} catch (SQLException e2) {
			e2.printStackTrace();
			logger.error(">>>>>>>>>>>>>前提条件出错:" + e2.getMessage());
			super.updateTablePagingStatus(id, 3);
			Helper.insertTableErrorInf(task, tableTask, tableTmp, "", this.thread_sql, 0, "获取前提条件异常:"+e2.getMessage());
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
			maskingInfo = helper.getRuleAssigns(LOG_FILE_PATH, interfaceUrl,
					tableTask.getTableId());
		} catch (IOException e) {
			e.printStackTrace();
			RetMsg retMsg = new RetMsg();
			retMsg.setRetCode("9972");
			retMsg.setRetMessage("获取算法信息异常:" + e.getMessage());
			super.updateTablePagingStatus(id, 3);
			Helper.insertTableErrorInf(task, tableTask, tableTmp, "", this.thread_sql, 0, "获取算法信息异常:"+e.getMessage());
			return;
		}
		List colNames = (List) maskingInfo.getMaskCols();

		// 获取所有的算法
		JavaClassReaderInterface[] clReader = (JavaClassReaderInterface[]) maskingInfo
				.getClReaders();

		List<TableColumnsTask> list = tctm
				.getTableColumnsTaskListByTableId(tableTask.getTableId());
		
		//移除时间戳
		try {
			list = SqlserverUtils.removeTimestampInList("SQLSERVER", sourceConn, list, tableTask);
		} catch (SQLException e) {
			e.printStackTrace();
			RetMsg retMsg = new RetMsg();
			retMsg.setRetCode("9971");
			retMsg.setRetMessage("移除时间戳失败:" + e.getMessage());
			super.updateTablePagingStatus(id, 3);
			e.printStackTrace();
			Helper.insertTableErrorInf(task, tableTask, tableTmp, "", this.thread_sql, 0, "移除时间戳类型异常:"+e.getMessage());
		}
		
		String target_insert_sql = super.getLocalPretreatSql(this.tableName,
				list);
		try {
			target_pst = sourceConn.prepareStatement(target_insert_sql);
		} catch (SQLException e2) {
			e2.printStackTrace();
			logger.error(">>>>>>>>>>>>>前提条件出错:" + e2.getMessage());
			super.updateTablePagingStatus(id, 3);
			Helper.insertTableErrorInf(task, tableTask, tableTmp, target_insert_sql, this.thread_sql, 0, "预处理sql异常:"+e2.getMessage());
			return;
		}
		long submit_num = tableTask.getSubmitNumber(); // 批量提交数
		long submit_batch = 1; // 提交批次
		int count = 1;
		int colDataType = 0;
		String columnName = null;

		Blob blob = null;
		Clob clob = null;
		BigDecimal lValue = null;
		String strValue = null;
		InputStream inputStrm = null;
		InputStream isReader = null;
		Reader reader = null;
		String srcStrValue = " ";

		boolean b_mask_not_null = true;// 脱敏的字段不能为空！
		String strHANDLE_DIRTY_DATA = this.tableTask.getSkipDirtyData();
		/*
		 * if ("Y".equalsIgnoreCase(this.mask_value_not_null)) { b_mask_not_null
		 * = true; }
		 */
		long sourceCount = 0L;
		try {
			long data_length = 0L;

			while (null != source_rs && source_rs.next()) {
				int index = -1;
				data_length++;
				count = 1;
				++sourceCount;
				for (; count <= noOfColumns; ++count) {

					colDataType = rsmd.getColumnType(count);
					columnName = rsmd.getColumnName(count);
					index = colNames.indexOf(columnName);

					if ((colDataType == 2) || (colDataType == 3)
							|| (colDataType == 4) || (colDataType == 5)
							|| (colDataType == -5) || (colDataType == -6)
							|| (colDataType == 7) || (colDataType == 6)
							|| (colDataType == -7) || (colDataType == 8)
							|| (colDataType == 100) || (colDataType == 101)) {
						lValue = source_rs.getBigDecimal(count);
						if (source_rs.wasNull()) {
							target_pst.setNull(count, -5);
						} else {
							if (lValue == null) {
								target_pst.setNull(count, -5);
							} else {
								try {
									if (index >= 0) {
										long tempLV = clReader[index]
												.encrypt(lValue.longValue());
										lValue = BigDecimal.valueOf(tempLV);
									}
									target_pst.setBigDecimal(count, lValue);
								} catch (Exception e) {
									if ("Y".equalsIgnoreCase(strHANDLE_DIRTY_DATA)) {
										target_pst.setNull(count, -5);
									} else {
										throw new Exception(e.toString());
									}
								}
							}
						}

					} else if ((colDataType == 93) || (colDataType == 91)) {
						if (colDataType == 93) {
							Object ob = source_rs.getObject(count);
							try {
								if (ob == null) {
									target_pst.setNull(count, 93);
								} else {
									if (index >= 0) {
										Timestamp _ts_value = new Timestamp(
												clReader[index]
														.encrypt(
																(Date) source_rs
																		.getDate(count))
														.getTime());
										target_pst.setTimestamp(count,
												_ts_value);
									} else {
										target_pst.setObject(count, ob);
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
							java.sql.Date dateValue = source_rs.getDate(count);
							if (source_rs.wasNull()) {
								if (b_mask_not_null && index >= 0) {
									target_pst.setString(count, " ");
								} else {
									target_pst.setNull(count, 12);
								}
							} else {
								if (index >= 0) {
									strValue = dateValue.toString();
									if ("".equals(strValue.trim())) {
										strValue = " ";
									} else {
										dateValue = clReader[index]
												.encrypt(dateValue);
									}
									if (b_mask_not_null
											&& strValue.length() < 1) {
										strValue = " ";
									}
								}

								target_pst.setDate(count, dateValue);
							}
						}
					} else {
						byte[] b;
						if ((colDataType == 12) || (colDataType == 1)
								|| (colDataType == -15) || (colDataType == -16)
								|| (colDataType == -9)) {
							strValue = source_rs.getString(count);

							// System.out.println("strValue.getBytes(GBK).length==:"+strValue.getBytes("GBK").length);
							// System.out.println("strValue.getBytes(UTF-8).length==:"+strValue.getBytes("UTF-8").length);

							if (source_rs.wasNull()) {
								if (b_mask_not_null && index >= 0) {
									target_pst.setString(count, " ");
								} else {
									target_pst.setNull(count, 12);
								}
							} else {

								try {
									if (index >= 0) {
										srcStrValue = strValue;
										if ("".equals(strValue.trim())) {
											strValue = " ";
										} else {
											// System.out.println(strValue);
											strValue = clReader[index]
													.encrypt(strValue);
											// System.out.println(strValue);
										}
										if (b_mask_not_null
												&& strValue.length() < 1) {
											strValue = " ";
										}
									}
									// /添加测试打转数据.
									target_pst.setString(count, strValue);
									// 特殊处理
									// target_pst.setString(count, strValue);
								} catch (Exception e) {
									if ("Y".equalsIgnoreCase(strHANDLE_DIRTY_DATA)) {
										target_pst.setString(count, " ");
									} else {
										throw new Exception(e.toString());
									}
								}
							}

						} else if (colDataType == -1) {// /long varchar
							strValue = source_rs.getString(count);
							if (source_rs.wasNull()) {
								// System.out.println("source_rs.wasNull()!!!!");
								if (b_mask_not_null && index >= 0) {
									target_pst.setString(count, " ");
								} else {
									target_pst.setNull(count, 12);
								}
							} else {
								try {
									if (index >= 0) {
										srcStrValue = strValue;
										if ("".equals(strValue.trim())) {
											strValue = " ";
										} else {
											// System.out.println(strValue);
											strValue = clReader[index]
													.encrypt(strValue);
											// System.out.println(strValue);
										}
										if (b_mask_not_null
												&& strValue.length() < 1) {
											strValue = " ";
										}
									}

									// longVarcharTag=true;//有long
									// varchar类型数据的不用批量提交。
									// target_pst.setString(count, strValue);
								} catch (Exception e) {
									if ("Y".equalsIgnoreCase(strHANDLE_DIRTY_DATA)) {
										target_pst.setString(count, " ");
									} else {
										throw new Exception(e.toString());
									}
								}

								// longVarcharTag=true;//有long
								// varchar类型数据的不用批量提交。
								// longVarcharTag=false;//有long
								// varchar类型数据的不用批量提交。
								
								target_pst.setString(count, strValue);
							}

						} else if (colDataType == 2004) {
							blob = source_rs.getBlob(count);
							if (source_rs.wasNull()) {
								target_pst.setNull(count, -4);
							} else {
								inputStrm = blob.getBinaryStream();
								target_pst.setBinaryStream(count, inputStrm,
										(int) blob.length());
							}
						} else if (colDataType == 2005) {
							clob = source_rs.getClob(count);
							if (source_rs.wasNull()) {
								target_pst.setNull(count, 2005);
							} else {
								reader = clob.getCharacterStream();
								target_pst.setCharacterStream(count, reader,
										(int) clob.length());
							}
						} else if ((colDataType == -4) || (colDataType == -2)) {
							b = source_rs.getBytes(count);
							if (source_rs.wasNull())
								target_pst.setNull(count, -4);
							else
								target_pst.setBytes(count, b);
						} else if (colDataType == -3) {
							InputStream inputStream = source_rs
									.getBinaryStream(count);
							if (source_rs.wasNull())
								target_pst.setNull(count, -4);
							else {
								target_pst.setBinaryStream(count, inputStream,
										inputStream.available());
							}
						} else if (colDataType == -1) {
							isReader = source_rs.getAsciiStream(count);
							if (source_rs.wasNull()) {
								target_pst.setNull(count, -1);
							} else {
								if ((isReader != null)
										&& (isReader.available() < 1000)) {
									StringBuffer strBuffer = new StringBuffer();
									int characterRead = isReader.read();
									while (characterRead != -1) {
										strBuffer.append((char) characterRead);
										characterRead = isReader.read();
									}
									target_pst.setString(count,
											strBuffer.toString());
								} else {
									target_pst.setAsciiStream(count, isReader,
											isReader.available());
								}
							}
							if (reader != null) {
								reader.close();
							}
							reader = null;
						} else if (colDataType == 1111) {
							b = source_rs.getBytes(count);
							if (source_rs.wasNull())
								target_pst.setNull(count, -4);
							else
								target_pst.setBytes(count, b);
						} else {
							strValue = source_rs.getString(count);
							if (source_rs.wasNull()) {
								if (b_mask_not_null && index >= 0) {
									target_pst.setString(count, " ");
								} else {
									target_pst.setNull(count, 12);
								}
							} else {
								if (index >= 0) {
									srcStrValue = strValue;
									if ("".equals(strValue.trim())) {
										strValue = " ";
									} else {
										strValue = clReader[index]
												.encrypt(strValue);
									}
									if (b_mask_not_null
											&& strValue.length() < 1) {
										strValue = " ";
									}
								}
								target_pst.setString(count, strValue);
							}
						}
					}

				}

				try {
					target_pst.addBatch();
					//zxs add 2017-03-31
					super.turnOffIdentityInsert(sourceConn, this.tableTask);
					//zxs add end 2017-03-31
					if (data_length == (submit_num * submit_batch)) {
						submit_batch++;
						target_pst.executeBatch();
						// sourceConn.commit();
						logger.info(tableName + "线程" + this.threadNumber + "提交"
								+ submit_num + "成功!");
					}
					skip_dirty_data = true;

				} catch (SQLException e2) {
					e2.printStackTrace();
					sourceCount = sourceCount - submit_num;
					// e2.getNextException().printStackTrace();
					no_skip_dirty_data = false;
					Helper.insertTableErrorInf(task, tableTask, tableTmp, target_insert_sql, this.thread_sql, (int)submit_batch, "批量提交异常:"+e2.getMessage());
					try {
						sourceConn.rollback();
					} catch (SQLException e1) {
						e1.printStackTrace();
						Helper.insertTableErrorInf(task, tableTask, tableTmp, target_insert_sql, this.thread_sql, (int)submit_batch, "回滚事务异常:"+e1.getMessage());
					}
					/*
					 * if(!"Y".equalsIgnoreCase(tableTask.getSkipDirtyData())){
					 * new SQLException("不能跳过脏数据:"+e2.getMessage()); }
					 */

				}

			}

			try {

				if (data_length % submit_num >= 1) {
					target_pst.executeBatch();
					skip_dirty_data = true;
					logger.info(tableName + "线程" + this.threadNumber + "提交"
							+ (data_length % submit_num) + "成功!");
				}

			} catch (SQLException e2) {
				Helper.insertTableErrorInf(task, tableTask, tableTmp, target_insert_sql, this.thread_sql, (int)submit_batch, "批量提交异常:"+e2.getMessage());
				e2.printStackTrace();
				sourceCount = sourceCount - (data_length % submit_num);
				no_skip_dirty_data = false;
				// e2.getNextException().printStackTrace();
				try {
					sourceConn.rollback();
				} catch (SQLException e1) {
					Helper.insertTableErrorInf(task, tableTask, tableTmp, target_insert_sql, this.thread_sql, (int)submit_batch, "回滚事务异常:"+e1.getMessage());
					e1.printStackTrace();
				}
				/*
				 * if(!"Y".equalsIgnoreCase(tableTask.getSkipDirtyData())){ new
				 * SQLException("不能跳过脏数据:"+e2.getMessage()); }
				 */

			}

			if (!no_skip_dirty_data) { // false //有一个提交批次失败！！！pulled_data_flag
										// =false
				// 4_1.执行完分页线程更新状态 状态：1执行中；2成功；3失败；
				super.updateTablePagingStatus(this.id, 3);
			} else { // true
				// 4_1.执行完分页线程更新状态 状态：1执行中；2成功；3失败；
				super.updateTablePagingStatus(this.id, 2);
			}

		} catch (Exception e) {
			logFlag++;
			if (20 >= logFlag) {
				Helper.insertTableErrorInf(task, tableTask, tableTmp, target_insert_sql, this.thread_sql, (int)submit_batch, e.getMessage());
				e.printStackTrace();
			}
			// 4_2.执行完分页线程更新状态
			super.updateTablePagingStatus(this.id, 3);

			try {
				sourceConn.rollback();
			} catch (SQLException e1) {
				e1.printStackTrace();
			}
			// e.printStackTrace();
		} finally {

			// 6.释放资源
			try {
				if (null != sourceConn && !sourceConn.isClosed()) {
					sourceConn.close();
				}
			} catch (SQLException e) {
				e.printStackTrace();
			}
			// 线程结束后处理
			super.superupdateTableTaskCount(this.tableTask.getTableId(),
					sourceCount);

			Connection sc = getDbConnection(this.tableTask.getSourceId());
			boolean onThreadFinished = super.onLocalThreadFinished(task,
					tableTask, tableTmp, sc, tableName);
			
			try {
				if(null !=sc && !sc.isClosed()){
					sc.close();
					sc = null;
				}
			} catch (SQLException e1) {
				e1.printStackTrace();
			}
			if (null != source_st) {
				try {
					source_st.close();
				} catch (SQLException e) {
					e.printStackTrace();
				}
			}

			if (null != source_rs) {
				try {
					source_rs.close();
				} catch (SQLException e) {
					e.printStackTrace();
				}
			}
			
			if(null != target_pst){
				try {
					target_pst.close();
					target_pst = null;
				} catch (SQLException e) {
					e.printStackTrace();
				}
			}
			logger.info("SQLSERVER本地脱敏[" + tableName + "]线程" + this.threadNumber
					+ "结束!");
		}

	}

}
