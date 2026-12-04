package com.oracle.mask;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.sql.Blob;
import java.sql.Connection;
import java.sql.Date;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.TimeZone;

import org.apache.log4j.Logger;





import beans.JavaClassReaderInterface;

import com.core.mask.DbtoFileThread;
import com.core.pool.ThreadPool;
import com.core.scan.MaskingInfo;
import com.core.utils.FileUtils;
import com.core.utils.Helper;
import com.core.utils.RetMsg;
import com.oracle.utils.OracleBroker;
import com.oracle.utils.OracleHelper;
import com.zhhr.dao.SourceTargetDefMapper;
import com.zhhr.dao.TablePagingMapper;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.TablePaging;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.SpringUtil;
/**
 * oracle 库到文件 脱敏执行线程
 * @author zhangxiaoshan
 *
 */

public class OracleToFileThreadBeta extends DbtoFileThread implements Runnable {

	Logger logger = Logger.getLogger(OracleToOracleThread.class);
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
	
	int pagingNumber=0;
	int logFlag=0;
	File file;
	String delimiter = null;//分隔字符
	List<String> writeToDeskList = new ArrayList<String>();
	
	public OracleToFileThreadBeta(int pagingNumber,ThreadPool pool,Task task,TableTask tableTask, String sourceId,
			String sourceOwner, String sourceTable, String targetId,
			String targetOwner, String targetTable,boolean isTaskRun,
			String realPath,File file) {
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
		//this.thread_sql = thread_sql;
		//this.tablePaging_id = tablePaging_id;
		this.isTaskRun = isTaskRun;
		this.realPath = realPath;
		this.file = file;
		
	}

	public Connection getDbConnection(String sourceTargetId) {
		OracleBroker ob = new OracleBroker();
		Connection conn = ob.getOracleConnById(sourceTargetId);
		return conn;
	}
	/**
	 * 获得写入文件的分隔符和字符集
	 */
	public void  getDelimiter(Task task){
			
		    //查询数据库字符集
			SourceTargetDefMapper source = (SourceTargetDefMapper) SpringUtil.getBean("sourceTargetDefMapper");
			SourceTargetDef t = source.selectByPrimaryKey(this.task.getTargetId());
			String fileSeparator = FileUtils.getFileSeparator(t.getFileSeparator());
			String fileCharset = t.getFileCharset();
			this.databasecharacter = fileCharset;
			this.delimiter = fileSeparator;
	}
	/**
	 * 获得分页sql，实例化
	 * this.thread_sql和 this.tablePaging_id两个变量
	 * @return
	 * @throws SQLException 
	 */
	public   List<TablePaging>  getPagingList( TableTask tableTask) throws SQLException{
		TablePagingMapper tpm = (TablePagingMapper) SpringUtil.getBean("tablePagingMapper");
	    List<TablePaging> list = tpm.getTablePagingListByTableIdAndPagingType(tableTask.getTableId(),2);
	   return list;
	}
	@SuppressWarnings("unused")
	public void run() {
		this.getDelimiter(this.task);
		logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程启动!");
		super.updateTableTaskStatus(this.tableTask.getTableId(), 8, 3);

		String interfaceUrl = this.realPath+"/WEB-INF/classes/beans/";//set算法接口的路径
		String LOG_FILE_PATH =  ParamUtil.getParamValue("LOG_FILE_PATH");
		
		
		//3.脱敏执行
		//获取所有的脱敏列
		MaskingInfo maskingInfo = null;
		Helper helper = new Helper();
		try {
			maskingInfo = helper.getRuleAssigns(LOG_FILE_PATH,interfaceUrl,tableTask.getTableId());
		} catch (IOException e) {
			e.printStackTrace();
			RetMsg retMsg = new RetMsg();
			retMsg.setRetCode("9972");
			retMsg.setRetMessage("获取算法信息异常:"+e.getMessage());
			super.onThreadFinished(this.tableTask,this.task,5);
			return;
		}
		List<?> colNames = (List<?>)maskingInfo.getMaskCols();
		JavaClassReaderInterface[] clReader= (JavaClassReaderInterface[])maskingInfo.getClReaders();
		
		//List<TableColumnsTask> list = tctm.getTableColumnsTaskListByTableId(tableTask.getTableId());
		
		
		long submit_num = tableTask.getSubmitNumber(); // 批量提交数
		
		long sourceCount = 0L;
		String retMessage = "";//返回信息
        //1.获取连接,定义变量,提取本次执行的前提条件
		Connection sourceConn = getDbConnection(this.sourceId);
		Statement source_st = null;
		ResultSet source_rs = null;
		ResultSetMetaData rsmd = null;
		 List<TablePaging> list = null;
		try {
			source_st = sourceConn.createStatement();
			list = getPagingList(this.tableTask);
			
		} catch (SQLException e2) {
			super.onThreadFinished(this.tableTask,this.task,5);
			e2.printStackTrace();
			return;
		}
		try {
		mask:for(TablePaging tablePaging:list){
			long submit_batch = 1; // 提交批次
			try {
				source_rs = source_st.executeQuery(tablePaging.getQuerysql());
				rsmd = source_rs.getMetaData();
			} catch (SQLException e1) {
				super.onThreadFinished(this.tableTask,this.task,5);
				e1.printStackTrace();
			}
			
				long data_length = 0L;
				int noOfColumns = rsmd.getColumnCount();//列的数量
				String column ="";
				int dataType=0;
				while ((source_rs != null) && (source_rs.next())) {
					data_length++;
					++sourceCount;
					if(pool.IS_POOL_STOP){
						break mask;
					}
					int index=-1;
					String maskedString="";//脱敏后的字符串
					for (int count=1;count<=noOfColumns;count++) {
						 column = rsmd.getColumnName(count);
						 dataType = rsmd.getColumnType(count);
						
						index=colNames.indexOf(column);
						
						try {
							if ((dataType == 12) || (dataType == 1)
									|| (dataType == -15)
									|| (dataType == -16)
									|| (dataType == -9)
									|| (dataType == -1)) {
								String strValue = "";
								if(dataType == -1){
									try{
										strValue = source_rs.getString(count);	
									}catch(Exception e){
										super.onThreadFinished(this.tableTask,this.task,5);
										logFlag++;
										if(20>=logFlag){
											logger.error(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"第"+count+"列异常:"+e.getMessage());
										}
										strValue ="";
										
									}
									 
								}else{
									 strValue = source_rs.getString(count);
								}
								
									if(null==strValue){
										maskedString += delimiter;
										continue;
									}
									
									if (index >= 0) {
										if ("".equals(strValue.trim())) {
										}else{
											if("WE8ISO8859P1".equals(this.databasecharacter)){
												strValue = new String(strValue.getBytes("ISO-8859-1"),"GBK");
											}
											strValue = clReader[index].encrypt(strValue);
										}
										maskedString += strValue+delimiter;
									}else{
										maskedString += strValue+delimiter;
									}
							}else if ((dataType == 2) || (dataType == 3)
									|| (dataType == 4) || (dataType == 5)
									|| (dataType == -5) || (dataType == -6)
									|| (dataType == 7) || (dataType == 6)
									|| (dataType == -7) || (dataType == 8)
									|| (dataType == 100) || (dataType == 101)) {
								
								BigDecimal tempLV = source_rs.getBigDecimal(count);
								if (tempLV == null) {
									maskedString += delimiter;
								} else {
										if (index >= 0) {
											String temp = clReader[index].encrypt(tempLV.toString());
											tempLV = new BigDecimal(temp);
										}
										maskedString += tempLV+delimiter;
								}
							}else if ((dataType == 93) || (dataType == 91) || (dataType == -101) || (dataType == -102)){
								if(dataType == 93 || dataType == 91){
									Timestamp ob = source_rs.getTimestamp(count);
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
									
							}else{
								 if ((dataType == 2004) || (dataType == -2)){
									
									Blob blob = source_rs.getBlob(count);
									if(null!=blob){
										String t = new String(blob.getBytes(1L, (int) blob.length()),"utf-8");
										maskedString += t+delimiter;
									}else{
										maskedString += delimiter;
									} 
								}else if (dataType == 2005 || (dataType == -4)) {
									InputStream is = null;
									try {
										is = source_rs.getBinaryStream(count);
										// source_rs.getBinaryStream(count);
										if (null != is) {
											String t = OracleHelper.getStringByIs(is);
											maskedString += t+delimiter;
										} else {
											maskedString += delimiter;
										}
									} catch (Exception e) {
										e.printStackTrace();
									}
									/*
									Clob clob = source_rs.getClob(count);
									if(null!=clob){
										maskedString += getStringByClob(clob)+delimiter;
									}else{
										maskedString += delimiter;
									}
									*/
								}else if (dataType == -3) {
									InputStream inputStream = source_rs.getBinaryStream(count);
									
									if(null!=inputStream){
										maskedString += "" +delimiter;
									}else{
										maskedString += delimiter;
									}
									
								}
								else{
									String strValue = source_rs.getString(count);
									if (index >= 0) {
										if ("".equals(strValue.trim())) {
										} else {
											strValue = clReader[index].encrypt(strValue);
										}
										if (strValue.length() < 1) {
											strValue = " ";
										}
									}
									maskedString += strValue +delimiter;
								}
							}
						}catch (Exception e) {
							super.onThreadFinished(this.tableTask,this.task,5);
							retMessage = e.getMessage();
							logFlag++;
							if(20>=logFlag){
								logger.error("第"+count+"列"+column+";"+dataType+"类型异常:"+e.getMessage());
								e.printStackTrace();
							}
							
						}
					}
					//结果集中一行数据拼接的字符串添加到数组
					maskedString = maskedString.replace("\n", "").replace("\r", "");
					maskedString = maskedString.substring(0, maskedString.lastIndexOf(delimiter));
					
					writeToDeskList.add(maskedString);
					maskedString = null;
					if (data_length == (submit_num * submit_batch)) {
						submit_batch++;
						writeStringListToDisk(writeToDeskList,databasecharacter,this.file);
						super.superupdateTableTaskCount(this.tableTask.getTableId(),writeToDeskList.size());
						logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程提交了:"+writeToDeskList.size());
						writeToDeskList.clear();
					}

				}
				
				if(writeToDeskList.size()>0&&writeToDeskList.size()<submit_num){
					writeStringListToDisk(writeToDeskList,databasecharacter,this.file);
					super.superupdateTableTaskCount(this.tableTask.getTableId(),writeToDeskList.size());
					logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程提交了:"+writeToDeskList.size());
					writeToDeskList.clear();
				}
		}
		super.onThreadFinished(tableTask,task,4);
			} catch (Exception e) {
				super.onThreadFinished(tableTask,task,5);
				retMessage = e.getMessage();
				logFlag++;
				if(20>=logFlag){
					e.printStackTrace();
					logger.error(this.targetOwner+this.targetTable+e.getMessage());
				}
				
			} finally {
	            //线程结束后处理
				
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
			logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程结束!");
		}
		
		
	}
	
