package com.db2.mask.db2local;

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
import java.util.Calendar;
import java.util.List;
import java.util.TimeZone;

import org.apache.log4j.Logger;

import plugin.util.Constant;

import beans.JavaClassReaderInterface;

import com.core.mask.DbToDbThread;
import com.core.pool.ThreadPool;
import com.core.scan.MaskingInfo;
import com.core.utils.Helper;
import com.core.utils.RetMsg;
import com.core.utils.StringUtils;
import com.db2.utils.Db2Broker;
import com.db2.utils.Db2Helper;
import com.zhhr.dao.TableColumnsTaskMapper;
import com.zhhr.dao.TablePagingMapper;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.TableColumnsTask;
import com.zhhr.entity.TablePaging;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.SpringUtil;
import com.zhhr.util.TaskStatusContants;

/**
 * @author 
 *  oracle本地脱敏线程
 */
@SuppressWarnings("unchecked")
public class DB2LocalMaskThread extends DbToDbThread implements Runnable{
	Logger logger= Logger.getLogger(DB2LocalMaskThread.class);

	private String tableName;//原表名
	private TableTask tableTask;
	private String thread_sql;//分页脱敏sql
	private String id;//分页表主键
	private String realPath;
	private String tableTmp;
	private Task task;
	private long threadNumber;
	private int logFlag;
	
	private SourceTargetDef sourceDef;
	
	private ThreadPool copyTaskPool;
	private ThreadPool maskingPool;
	
	public DB2LocalMaskThread(Task task,String tableName,
							TableTask tableTask,String thread_sql,String id,String realPath,String tableTmp,
							long threadNumber,SourceTargetDef sourceDef,ThreadPool copyTaskPool,ThreadPool maskingPool){
		this.task=task;
		this.tableName=tableName;
		this.tableTask = tableTask;
		this.thread_sql=thread_sql;
		this.id=id;
		this.realPath=realPath;
		this.tableTmp=tableTmp;
		this.threadNumber = threadNumber;
		this.sourceDef = sourceDef;
		this.copyTaskPool = copyTaskPool;
		this.maskingPool = maskingPool;
	}
	
	public Connection getDbConnection(String sourceTargetId) {
		Db2Broker ob=new Db2Broker();
		Connection conn=ob.getDb2ConnById(sourceTargetId);
		return conn;
	}
	
	@SuppressWarnings("unused")
	public void run() {
		logger.info(this.tableName + "第"+threadNumber+"个脱敏线程开始执行，执行SQL：" + this.thread_sql);
		// 更新脱敏任务状态为执行中
		//更新分页表状态
		TablePagingMapper tpm = (TablePagingMapper) SpringUtil.getBean("tablePagingMapper");
		TablePaging tablePaging=new TablePaging();
		tablePaging.setId(this.id);
		tablePaging.setStatus(TaskStatusContants.TABLE_PAGING_TASK_STATUS_RUNNING);//执行中
		tpm.updateByPrimaryKeySelective(tablePaging);
		boolean no_skip_dirty_data = true; // 不过过脏数据
		boolean skip_dirty_data = false; // 跳过脏数据

		// 1.获取连接,定义变量,提取本次执行的前提条件
		Connection sourceConn = getDbConnection(this.tableTask.getSourceId());
		
		if(null == sourceConn){
			examineSqlException(9999,task.getId(), this.maskingPool,this.copyTaskPool);	
		}
		
		
		Statement source_st = null;
		PreparedStatement target_pst = null;
		ResultSet source_rs = null;
		ResultSetMetaData rsmd = null;
		int noOfColumns = 0;
		try {
			source_st = sourceConn.createStatement();
			source_rs = source_st.executeQuery(this.thread_sql);
			rsmd = source_rs.getMetaData();
			noOfColumns = rsmd.getColumnCount();
		} catch (SQLException e) {
			e.printStackTrace();
			logger.error("retCode=9060;retMessage=脱敏["+this.tableName+"]表失败，前提条件出错:"+ e.getMessage());
			super.updateTablePagingStatus(id, TaskStatusContants.TABLE_PAGING_TASK_STATUS_FAILURE);
			super.updateTableTaskStatusRetMessage(this.tableTask.getTableId(),"retCode=9060;retMessage=脱敏["+this.tableName+"]表失败，前提条件出错" + e.getMessage(), 3);
			//更新表的历史记录
			super.updateTaleHis(tableTask, task);
			Helper.insertTableErrorInf(task, tableTask,tableTmp, "", this.thread_sql, 0, "前提条件出错:"+e.getMessage());
			return;
		}

		String interfaceUrl = this.realPath + "/WEB-INF/classes/beans/";// set算法接口的路径
		String LOG_FILE_PATH = ParamUtil.getParamValue("LOG_FILE_PATH");

		// 3.脱敏执行
		TableColumnsTaskMapper tctm = (TableColumnsTaskMapper) SpringUtil.getBean("tableColumnsTaskMapper");
			
		// 获取所有的脱敏列
		MaskingInfo maskingInfo = null;
		Helper helper = new Helper();
		try {
			maskingInfo = helper.getRuleAssigns(LOG_FILE_PATH, interfaceUrl,tableTask.getTableId());
		} catch (IOException e) {
			e.printStackTrace();
			RetMsg retMsg = new RetMsg();
			retMsg.setRetCode("9061");
			retMsg.setRetMessage("获取算法信息异常:" + e.getMessage());
			logger.error("retCode=9061;retMessage=脱敏["+this.tableName+"]表失败，获取算法信息异常:"+ e.getMessage());
			super.updateTablePagingStatus(id, TaskStatusContants.TABLE_PAGING_TASK_STATUS_FAILURE);
			super.updateTableTaskStatusRetMessage(this.tableTask.getTableId(), "获取算法信息异常:" + e.getMessage(), TaskStatusContants.TABLE_TASK_STATUS_MASK_FAILURE);
			Helper.insertTableErrorInf(task, tableTask,tableTmp, "", this.thread_sql, 0, "获取算法信息异常:"+e.getMessage());
			return;
		}
		List<String> colNames = (List<String>)maskingInfo.getMaskCols();
		if(colNames == null || colNames.size() == 0){
			RetMsg retMsg = new RetMsg();
			retMsg.setRetCode("9061");
			retMsg.setRetMessage("获取算法信息异常");
			logger.error("retCode=9061;retMessage=脱敏["+this.tableName+"]表失败，获取算法信息异常");
			super.updateTablePagingStatus(id, TaskStatusContants.TABLE_PAGING_TASK_STATUS_FAILURE);
			super.updateTableTaskStatusRetMessage(this.tableTask.getTableId(), "获取算法信息异常", TaskStatusContants.TABLE_TASK_STATUS_MASK_FAILURE);
			Helper.insertTableErrorInf(task, tableTask,tableTmp, "", this.thread_sql, 0, "获取算法信息异常");
			return;
		}
			
		// 获取所有的算法
		JavaClassReaderInterface[] clReader = (JavaClassReaderInterface[]) maskingInfo.getClReaders();
		List<TableColumnsTask> list = tctm.getTableColumnsTaskListByTableId(tableTask.getTableId());
		try {
			list = Db2Helper.removeIncrementColumnsInList("DB2", sourceConn,list, this.tableTask);
		} catch (SQLException e) {
			e.printStackTrace();
			logger.error("retCode=9051;retMessage=移除自增列失败:" + e.getMessage());
			super.updateTablePagingStatus(id, TaskStatusContants.TABLE_PAGING_TASK_STATUS_FAILURE);
			Helper.insertTableErrorInf(task, tableTask,tableTmp, "", this.thread_sql, 0, "移除自增列失败:"+e.getMessage());
			return;
		}
		String target_insert_sql = super.getLocalPretreatSql(this.tableName,list);
		try {
			target_pst = sourceConn.prepareStatement(target_insert_sql);
			sourceConn.setAutoCommit(false);
		} catch (SQLException e) {
			logger.error("retCode=9060;retMessage=脱敏["+this.tableName+"]表失败，前提条件出错:"+ e.getMessage());
			super.updateTablePagingStatus(id, TaskStatusContants.TABLE_PAGING_TASK_STATUS_FAILURE);
			super.updateTableTaskStatusRetMessage(this.tableTask.getTableId(),"脱敏["+this.tableName+"]表失败，前提条件出错:" + e.getMessage(), TaskStatusContants.TABLE_TASK_STATUS_MASK_FAILURE);
			Helper.insertTableErrorInf(task, tableTask,tableTmp, target_insert_sql, this.thread_sql, 0, "获取预处理sql异常:"+e.getMessage());
			return;
		}
		
		// TODO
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
		//String srcStrValue = " ";

		boolean b_mask_not_null = false;// 脱敏的字段不能为空！
		String strHANDLE_DIRTY_DATA = this.tableTask.getSkipDirtyData();
			
		boolean longvarcharFlag = false;
		String retMessage = "";// 返回信息
		long sourceCount = 0L,targetCount = 0L;
		
		String DB_CHARACTER = ParamUtil.getParamValue("DB_CHARACTER");
		
		
		String DB2Dirty = "N";//浙江农信测试这里是"ON";
		String DB2Dirty1 =  ParamUtil.getParamValue("DB2_DIRTY_HANDLE");
		if(DB2Dirty1!=null){
			DB2Dirty = DB2Dirty1;
		}
		
		try {
			long data_length = 0L;
			while (null != source_rs && source_rs.next()) {
				
				
				if (maskingPool.IS_POOL_STOP) {
					//break;
					return;
				}
				
				int index = -1;
				data_length++;
				count = 1;
				++sourceCount;
				++targetCount;
				for (; count <= noOfColumns; ++count) {
					colDataType = rsmd.getColumnType(count);
					columnName = rsmd.getColumnName(count);
					index = colNames.indexOf(columnName);
					try{
						if ((colDataType == 2) || (colDataType == 3)
								|| (colDataType == 4) || (colDataType == 5)
								|| (colDataType == -5) || (colDataType == -6)
								|| (colDataType == 7) || (colDataType == 6)
								|| (colDataType == -7) || (colDataType == 8)
								|| (colDataType == 100) || (colDataType == 101)
								|| (colDataType == 1111)) {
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
						} else if ((colDataType == 93) || (colDataType == 91) || (colDataType == -101) || (colDataType == -102)){
							if(colDataType == 91 || colDataType == 93){
								Timestamp ob = source_rs.getTimestamp(count);
								if (ob == null) {
									target_pst.setNull(count, colDataType);
								}else{
									if (index >= 0) {
										Timestamp _ts_value = new Timestamp(clReader[index].encrypt((Date)source_rs.getDate(count)).getTime());
										target_pst.setTimestamp(count,_ts_value);
									}else{
										target_pst.setTimestamp(count, ob);
									}
								}
							}else if(colDataType == -101){
								Object ob = source_rs.getTimestamp(count,Calendar.getInstance(TimeZone.getTimeZone("GMT")));
								if (ob == null) {
									target_pst.setNull(count, -101);
								}else{
									if (index >= 0) {
										Timestamp _ts_value = new Timestamp(clReader[index].encrypt((Date)source_rs.getDate(count)).getTime());
										target_pst.setTimestamp(count,_ts_value);
									}else{
										target_pst.setObject(count, ob);
									}
								}
							}else if(colDataType == -102){
								Object ob = source_rs.getTimestamp(count,Calendar.getInstance(TimeZone.getDefault()));
								if (ob == null) {
									target_pst.setNull(count, -102);
								}else{
									if (index >= 0) {
										Timestamp _ts_value = new Timestamp(clReader[index].encrypt((Date)source_rs.getDate(count)).getTime());
										target_pst.setTimestamp(count,_ts_value);
									}else{
										target_pst.setObject(count, ob);
									}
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
								//	if (b_mask_not_null && index >= 0) {
								//		target_pst.setString(count, " ");
								//	} else {
										target_pst.setNull(count, colDataType);
								//	}
								} else {
									if(this.sourceDef.getFileCharset().equalsIgnoreCase("ISO8859-1")){
										strValue = new String(strValue.getBytes("ISO8859-1"),DB_CHARACTER);
									}
									
									try {
										if (index >= 0) {
											//srcStrValue = strValue;
											//if ("".equals(strValue.trim())) {
											//	strValue = " ";
											//} else {
												// System.out.println(strValue);
												strValue = clReader[index]
														.encrypt(strValue);
												// System.out.println(strValue);
											//}
											/*if (b_mask_not_null
													&& strValue.length() < 1) {
												strValue = " ";
											}*/
										}
										
										if("Y".equalsIgnoreCase(DB2Dirty)){
											if(colDataType == 1){//char型去掉右边的空格
												strValue = StringUtils.rtrim(strValue);
											}
											
											strValue = StringUtils.ascii(strValue);
											
										}
										
										
										// /添加测试打转数据.
										if(Constant.isZXYH){
											
											strValue = strValue.replaceAll("","龚");
											strValue = strValue.replaceAll("","燕");
										}
	
										// longVarcharTag=true;//有long
										// varchar类型数据的不用批量提交。
										
										if(this.sourceDef.getFileCharset().equalsIgnoreCase("ISO8859-1")){
											strValue = new String(strValue.getBytes(DB_CHARACTER),"ISO8859-1");
										}
										
										target_pst.setString(count, strValue);
										
//										if (colDataType == 12) {
//											longvarcharFlag = true;
//										}
										// target_pst.setBytes(count,
										// strValue.getBytes());
	
										// target_pst.setString(count, strValue);
									} catch (Exception e) {
										logger.error(this.tableName + "第"+threadNumber+"个脱敏线程异常：" + e.getMessage());
										e.printStackTrace();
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
									
										target_pst.setNull(count, colDataType);
										
								} else {
									try {
										if (index >= 0) {
											//srcStrValue = strValue;

											// System.out.println(strValue);
											strValue = clReader[index]
													.encrypt(strValue);
											// System.out.println(strValue);
										
										}
	
										if(strValue.getBytes("UTF-8").length>30000)
											strValue = strValue.substring(0,10000);
										// longVarcharTag=true;//有long
										// varchar类型数据的不用批量提交。
										// target_pst.setString(count, strValue);
									} catch (Exception e) {
										logger.error(this.tableName + "第"+threadNumber+"个脱敏线程异常：" + e.getMessage());
										e.printStackTrace();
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
							} 
							
							
							/*else if (colDataType == -1) {
	
								// System.out.println("---------------1111111111111111111111111");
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
							} */
							
							
							else {
								strValue = source_rs.getString(count);
								if (source_rs.wasNull()) {
										target_pst.setNull(count, colDataType);
								} else {
									if (index >= 0) {
										//srcStrValue = strValue;
											strValue = clReader[index]
													.encrypt(strValue);
									}
									target_pst.setString(count, strValue);
								}
							}
						}
					} catch (Exception e) {
						e.printStackTrace();
						logger.error("retCode=9062;retMessage=脱敏["+this.tableName+"."+columnName+"]出现异常:" + e.getMessage());
						retMessage = "脱敏["+this.tableName+"."+columnName+"]出现异常:" + e.getMessage();
						throw new RuntimeException("retCode=9062;retMessage=脱敏["+this.tableName+"."+columnName+"]出现异常:" + e.getMessage());
					}
				}

				try {
					if (longvarcharFlag) {
						target_pst.execute();
						sourceConn.commit();
					} else {
						target_pst.addBatch();
					}
					longvarcharFlag = false;

					if (data_length == (submit_num * submit_batch)) {
						submit_batch++;
						target_pst.executeBatch();
						sourceConn.commit();
						logger.info(">>>>>>>>>>>" + this.tableName + "脱敏线程" + threadNumber + "提交了" + submit_num + "条数据<<<<<<<<<");
					}
					skip_dirty_data = true;

				} catch (SQLException e2) {
					e2.printStackTrace();
					logger.error("retCode=9063;retMessage=脱敏["+this.tableName+"]提交数据出现异常:" + e2.getNextException().getMessage());
					try {
						e2.getNextException().printStackTrace();
					} catch (Exception e) {
					}
					//logger.error("retCode=9063;retMessage=脱敏["+this.tableName+"]提交数据出现异常:" + e2.getMessage());
					targetCount = targetCount - submit_num;
					sourceCount = sourceCount - submit_num;
					no_skip_dirty_data = false;
					try {
						sourceConn.rollback();
					} catch (SQLException e1) {
						Helper.insertTableErrorInf(task, tableTask,tableTmp, target_insert_sql, this.thread_sql, (int)submit_batch, "回滚事务异常:"+e1.getMessage());
						e1.printStackTrace();
					}
					retMessage = this.tableName + e2.getMessage();
					throw new RuntimeException("脱敏["+this.tableName+"]提交数据出现异常:" + e2.getMessage());
				}

			}
				
			try {

				if (data_length % submit_num >= 1) {
					// target_pst.addBatch();
					target_pst.executeBatch();
					sourceConn.commit();
					skip_dirty_data = true;
					logger.info(this.tableName + "第"+threadNumber+"个脱敏线程执行完成，最后提交了剩余" + (data_length % submit_num) + "的数据");
				}

			} catch (SQLException e2) {
				e2.printStackTrace();
				try {
					e2.getNextException().printStackTrace();
					Helper.insertTableErrorInf(task, tableTask,tableTmp, target_insert_sql, this.thread_sql, (int)submit_batch, e2.getNextException().getMessage());
				} catch (Exception e) {
				}
				logger.error("retCode=9063;retMessage=脱敏["+this.tableName+"]提交数据出现异常:" + e2.getNextException().getMessage());
				targetCount = targetCount - (data_length % submit_num);
				no_skip_dirty_data = false;
				try {
					sourceConn.rollback();
				} catch (SQLException e1) {
					Helper.insertTableErrorInf(task, tableTask,tableTmp, target_insert_sql, this.thread_sql, (int)submit_batch, "回滚事务异常:"+e1.getMessage());
					e1.printStackTrace();
				}
				retMessage = this.tableName + e2.getMessage();

				throw new RuntimeException("脱敏["+this.tableName+"]提交数据出现异常:" + e2.getNextException().getMessage());
			}

		}catch (SQLException e) {
			logFlag++;
			logFlag++;
			if (20 >= logFlag) {
				e.printStackTrace();
				logger.error(this.tableName + "脱敏线程" + threadNumber
						+ e.getMessage());
				e.getNextException().printStackTrace();
				Helper.insertTableErrorInf(task, tableTask,tableTmp, target_insert_sql, this.thread_sql, (int)submit_batch, e.getNextException().getMessage());
				logger.error(this.tableName + "脱敏线程" + threadNumber
						+ e.getNextException().getMessage());
			}
			Helper.insertTableErrorInf(task, tableTask,tableTmp, target_insert_sql, this.thread_sql, (int)submit_batch, e.getMessage());
			// 4_2.执行完分页线程更新状态
			super.updateTablePagingStatus(this.id,TaskStatusContants.TABLE_PAGING_TASK_STATUS_FAILURE);
			retMessage = this.tableName + e.getMessage();
			try {
				sourceConn.rollback();
			} catch (SQLException e1) {
				Helper.insertTableErrorInf(task, tableTask,tableTmp, target_insert_sql, this.thread_sql, (int)submit_batch, "回滚事务异常:"+e.getMessage());
				e1.printStackTrace();
			}
		}  catch (Exception e) {
			logFlag++;
			if (20 >= logFlag) {
				e.printStackTrace();
			}
			logFlag++;
			if (20 >= logFlag) {
				e.printStackTrace();
				logger.error(this.tableName + "脱敏线程" + threadNumber
						+ e.getMessage());
			}
			Helper.insertTableErrorInf(task, tableTask,tableTmp, target_insert_sql, this.thread_sql, (int)submit_batch, e.getMessage());
			// 4_2.执行完分页线程更新状态
			super.updateTablePagingStatus(this.id,TaskStatusContants.TABLE_PAGING_TASK_STATUS_FAILURE);
			retMessage = this.tableName + e.getMessage();
			try {
				sourceConn.rollback();
			} catch (SQLException e1) {
				Helper.insertTableErrorInf(task, tableTask,tableTmp, target_insert_sql, this.thread_sql, (int)submit_batch, "回滚事务异常:"+e.getMessage());
				e1.printStackTrace();
			}
		} finally {
			// 跳过脏数据
			super.superupdateTableTaskCount(this.tableTask.getTableId(),sourceCount);
			if(!no_skip_dirty_data ){  //false   //有一个提交批次失败！！！pulled_data_flag =false
				//4_1.执行完分页线程更新状态 状态：1执行中；2成功；3失败；
				super.updateTablePagingStatus(this.id, TaskStatusContants.TABLE_PAGING_TASK_STATUS_FAILURE);
			}else{  //true
				//4_1.执行完分页线程更新状态 状态：1执行中；2成功；3失败；
				super.updateTablePagingStatus(this.id, TaskStatusContants.TABLE_PAGING_TASK_STATUS_SUCCEED);
			}
			// 线程结束后处理
			boolean onThreadFinished = super.onLocalThreadFinished(task,tableTask, tableTmp, sourceConn, tableName);

			// 6.释放资源
			if (null != source_st) {
				try {
					source_st.close();
				} catch (SQLException e) {
					e.printStackTrace();
				}
			}

			if (null != target_pst) {
				try {
					target_pst.close();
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

			try {
				if (null != sourceConn && !sourceConn.isClosed()) {
					sourceConn.commit();
					sourceConn.close();
				}
			} catch (SQLException e) {
				e.printStackTrace();
			}
			logger.info("DB2本地脱敏[" + tableName + "]线程" + this.threadNumber + "结束!");
		}
	}

}
