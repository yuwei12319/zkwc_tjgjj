package com.db2dpf.mask.db2sftpfile;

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
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.TimeZone;

import org.apache.log4j.Logger;

import beans.JavaClassReaderInterface;

import com.core.mask.DbtoFileThread;
import com.core.pool.ThreadPool;
import com.core.scan.MaskingInfo;
import com.core.utils.Helper;
import com.core.utils.RetMsg;
import com.oracle.utils.OracleBroker;
import com.oracle.utils.OracleHelper;
import com.sftpfile.entity.SftpFile;
import com.zhhr.dao.BaseInfoMapper;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.SpringUtil;
/**
 * oracle to file execute thread
 * @author zhangxiaoshan
 *
 */
public class DB2ToSftpFileThread extends DbtoFileThread implements Runnable{

	Logger logger = Logger.getLogger(DB2ToSftpFileThread.class);
	ThreadPool pool=null;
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
	boolean isTaskRun = false; //任务线程池
	String realPath = null;
	String databasecharacter=null;
	
	SourceTargetDef targetDef = null;
	
	int pagingNumber=0;
	int logFlag=0;
	File file;
	String delimiter = null;//分隔字符
	List<String> writeToDeskList = new ArrayList<String>();
	
	boolean whetherCreateColumnName = false;
	//获取MS脱敏方式参数
	String dealModel = null;//脱敏模式--脱敏
	BaseInfoMapper baseInfoMapper = (BaseInfoMapper) SpringUtil.getBean("baseInfoMapper");
	//同表多次脱敏区别标识
	String configIdMs = null;
	public DB2ToSftpFileThread(int pagingNumber,ThreadPool pool,Task task,TableTask tableTask, String sourceId,
			String sourceOwner, String sourceTable, String targetId,
			String targetOwner, String targetTable, String thread_sql,String tablePaging_id,boolean isTaskRun,
			String realPath,String databasecharacter,File file,String delimiter,boolean whetherCreateColumnName,SourceTargetDef sot) {
		this.pagingNumber = pagingNumber;
		this.pool= pool;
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
		this.databasecharacter=databasecharacter;
		this.file = file;
		this.delimiter = delimiter;
		this.whetherCreateColumnName = whetherCreateColumnName;
		this.targetDef = sot;
		
	}
	public DB2ToSftpFileThread(int pagingNumber,ThreadPool pool,Task task,TableTask tableTask, String sourceId,
			String sourceOwner, String sourceTable, String targetId,
			String targetOwner, String targetTable, String thread_sql,String tablePaging_id,boolean isTaskRun,
			String realPath,String databasecharacter,File file,String delimiter,boolean whetherCreateColumnName,String dealModel,String configIdMs) {
		this.pagingNumber = pagingNumber;
		this.pool= pool;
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
		this.databasecharacter=databasecharacter;
		this.file = file;
		this.delimiter = delimiter;
		this.whetherCreateColumnName = whetherCreateColumnName;
		this.dealModel = dealModel;
		this.configIdMs = configIdMs;
	}
	public Connection getDbConnection(String sourceTargetId) {
		OracleBroker ob = new OracleBroker();
		Connection conn = ob.getOracleConnById(sourceTargetId);
		return conn;
	}
	@SuppressWarnings("unused")
	public void run() {
		this.delimiter = this.delimiter.replace("\\|","|");
		
		//如果是无头文件有列名则在第一个文件中写入列明
		//if(this.pagingNumber == 0&&this.whetherCreateColumnName){
		if(this.whetherCreateColumnName){
			super.writeHeaderColumnNameToFile(this.delimiter,this.tableTask,this.databasecharacter,this.file);
		}
		logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"启动!执行sql=:"+this.thread_sql);
		super.updateTableTaskStatus(this.tableTask.getTableId(), 8, 3);

        //1.获取连接,定义变量,提取本次执行的前提条件
		Connection sourceConn = getDbConnection(this.sourceId);
		Statement source_st = null;
		ResultSet source_rs = null;
		ResultSetMetaData rsmd = null;
		try {
			source_st = sourceConn.createStatement();
			source_rs = source_st.executeQuery(this.thread_sql);
			rsmd = source_rs.getMetaData();
		} catch (SQLException e2) {
			logger.error(">>>>>>>>>>>>>前提条件出错:"+e2.getMessage());
			super.updateTablePagingStatus(tablePaging_id, 3);
			Helper.insertTableErrorInf(task, tableTask,"", "", this.thread_sql, 0, "前提条件异常:"+e2.getMessage());
			return;
		}
		
		String interfaceUrl = this.realPath+"/WEB-INF/classes/beans/";//set算法接口的路径
		String LOG_FILE_PATH =  ParamUtil.getParamValue("LOG_FILE_PATH");
		
		
		//3.脱敏执行
		//获取所有的脱敏列
		MaskingInfo maskingInfo = null;
		Helper helper = new Helper();
		try {
      			maskingInfo = helper.getRuleAssigns(LOG_FILE_PATH,interfaceUrl,tableTask.getTableId());
			if(!"0000".equals(maskingInfo.getRetCode())){
				Helper.insertTableErrorInf(task, tableTask,"", "", this.thread_sql, 0, maskingInfo.getRetMessage());
				return;
			}
		} catch (IOException e) {
			e.printStackTrace();
			RetMsg retMsg = new RetMsg();
			retMsg.setRetCode("9972");
			retMsg.setRetMessage("获取算法信息异常:"+e.getMessage());
			super.updateTablePagingStatus(tablePaging_id, 3);
			Helper.insertTableErrorInf(task, tableTask,"", "", this.thread_sql, 0, "获取算法信息异常:"+e.getMessage());
			return;
		}
		List<?> colNames = (List<?>)maskingInfo.getMaskCols();
		JavaClassReaderInterface[] clReader= (JavaClassReaderInterface[])maskingInfo.getClReaders();
		
		//List<TableColumnsTask> list = tctm.getTableColumnsTaskListByTableId(tableTask.getTableId());
		
		long submit_num = tableTask.getSubmitNumber(); // 批量提交数
		long submit_batch = 1; // 提交批次
		long sourceCount = 0L;
		String retMessage = "";//返回信息
		
		 SftpFile targetSftpFile = new SftpFile();//目标sftp
			long errorCount=0; 
		 
		try {
			
			long data_length = 0L;
			int noOfColumns = rsmd.getColumnCount();//列的数量
			String column ="";
			int dataType=0;
			String columnTypeName="";
			while ((source_rs != null) && (source_rs.next())) {
				data_length++;
				++sourceCount;
				if(pool.IS_POOL_STOP){
					break;
				}
				int index=-1;
				String maskedString="";//脱敏后的字符串
				for (int count=1;count<=noOfColumns;count++) {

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
					} else if ((dataType == 93) || (dataType == 91) || (dataType == -101) || (dataType == -102)){
						SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
						if(dataType == 93 || dataType == 91){
							Timestamp ob = source_rs.getTimestamp(count);
							if (ob == null) {
								maskedString += delimiter;
							}else{
								if (index >= 0) {
									Timestamp _ts_value = new Timestamp(clReader[index].encrypt((Date)source_rs.getDate(count)).getTime());
									maskedString += sdf.format(_ts_value)+delimiter;
								}else{
									maskedString += sdf.format(ob)+delimiter;
								}
							}
						}else if(dataType == -101){
							Timestamp ob = source_rs.getTimestamp(count,Calendar.getInstance(TimeZone.getTimeZone("GMT")));
							if (ob == null) {
								maskedString += delimiter;
							}else{
								if (index >= 0) {
									Timestamp _ts_value = new Timestamp(clReader[index].encrypt((Date)source_rs.getDate(count)).getTime());
									maskedString += _ts_value+delimiter;
								}else{
									maskedString += ob+delimiter;
								}
							}
						}else if(dataType == -102){
							Object ob = source_rs.getTimestamp(count,Calendar.getInstance(TimeZone.getDefault()));
							if (ob == null) {
								maskedString += delimiter;
							}else{
								if (index >= 0) {
									Timestamp _ts_value = new Timestamp(clReader[index].encrypt((Date)source_rs.getDate(count)).getTime());
									maskedString += _ts_value+delimiter;
								}else{
									maskedString += ob+delimiter;
								}
							}
						}
					} else {
						if ((dataType == 12) || (dataType == 1)
								|| (dataType == -15) || (dataType == -16)
								|| (dataType == -9)) {
							String strValue = source_rs.getString(count);

							if (source_rs.wasNull()) {
								maskedString += delimiter;
							} else {
								if("MSMODEL".equals(dealModel)){
									try {
										if (index >= 0) {
											strValue = clReader[index]
													.encrypt(strValue);
											maskedString += "" + strValue + "" + delimiter;
										} else {
											maskedString += "" + strValue + "" + delimiter;
										}
									} catch (Exception e) {
										
										errorCount++;
										
										
										
										maskedString += "" + strValue+ "" + delimiter;
										
										if(errorCount<=20){
											logger.error(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"列"+column+"count=:"+count+"脱敏异常!原值返回!"+strValue);
											e.printStackTrace();
										}
										
										/*try {
											throw new Exception(e.toString());
										} catch (Exception e1) {
										
										}*/
									}
								}else{
									try {
										if (index >= 0) {
											strValue = clReader[index]
													.encrypt(strValue);
											maskedString += "\"" + strValue + "\"" + delimiter;
										} else {
											maskedString += "\"" + strValue + "\"" + delimiter;
										}
									} catch (Exception e) {
										
										errorCount++;
										
										
										
										maskedString += "\"" + strValue+ "\"" + delimiter;
										
										if(errorCount<=20){
											logger.error(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"列"+column+"count=:"+count+"脱敏异常!原值返回!"+strValue);
											e.printStackTrace();
										}
										
										/*try {
											throw new Exception(e.toString());
										} catch (Exception e1) {
										
										}*/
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
											maskedString += delimiter;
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
										maskedString += delimiter;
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
				//结果集中一行数据拼接的字符串添加到数组
				maskedString = maskedString.replace("\n", "").replace("\r", "");
				maskedString = maskedString.substring(0, maskedString.lastIndexOf(delimiter));
				
//				logger.info(">>maskedString==:"+maskedString);
				writeToDeskList.add(maskedString);
				maskedString = null;
				if (data_length == (submit_num * submit_batch)) {
					
					logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"总数=:"+data_length+"提交"+submit_num);
					
					submit_batch++;
					
					writeStringListToSftpDisk(this.tableTask,targetSftpFile,writeToDeskList,databasecharacter,this.file,this.targetDef,this.tableTask.getTableName()+"_"+this.pagingNumber);
					writeToDeskList.clear();
				}

			}
			if(writeToDeskList.size()>0&&writeToDeskList.size()<submit_num){
				logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"writeToDeskList.size()=:"+writeToDeskList.size());
				writeStringListToSftpDisk(this.tableTask,targetSftpFile,writeToDeskList,databasecharacter,this.file,this.targetDef,this.tableTask.getTableName()+"_"+this.pagingNumber);
				writeToDeskList.clear();
				writeToDeskList = null;
			}
			super.updateTablePagingStatus(tablePaging_id, 2);
			
		} catch (Exception e) {
			retMessage = e.getMessage();
			logFlag++;
			if(20>=logFlag){
				Helper.insertTableErrorInf(task, tableTask,"", "", this.thread_sql, (int)submit_batch, e.getMessage());
				e.printStackTrace();
				logger.error(this.targetOwner+this.targetTable+e.getMessage());
			}
            //4_2.执行完分页线程更新状态
			super.updateTablePagingStatus(tablePaging_id, 3);
			
		}  finally {
            //线程结束后处理
			
			logger.info(tableTask.getTableName()+":分页"+pagingNumber+" 执行完成!");
			
			super.superupdateTableTaskCount(this.tableTask.getTableId(),sourceCount);
			boolean onThreadFinished = false;

			onThreadFinished = super.onSftpFileThreadFinished(this.targetDef,tableTask,task,sourceConn);
			
			logger.info(onThreadFinished);
			try {
				if (null != sourceConn && !sourceConn.isClosed()) {
					sourceConn.close();
					sourceConn = null;
				}
				if (null != source_rs) {
					source_rs.close();
					source_rs = null;
				}
				if (null != source_st) {
					source_st.close();
					source_st = null;
				}
			} catch (SQLException e) {
				e.printStackTrace();
			}
			
		}
		logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"结束!");
	}
	
}
