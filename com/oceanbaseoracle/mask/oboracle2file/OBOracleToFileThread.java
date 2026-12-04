package com.oceanbaseoracle.mask.oboracle2file;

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

import org.apache.log4j.Log4jUtil;
import org.apache.log4j.Logger;

import beans.JavaClassReaderInterface;

import com.core.mask.DbtoFileThread;
import com.core.pool.ThreadPool;
import com.core.scan.MaskingInfo;
import com.core.utils.Helper;
import com.core.utils.RetMsg;
import com.core.utils.StringUtils;
import com.oracle.utils.OracleBroker;
import com.oracle.utils.OracleHelper;
import com.zhhr.dao.BaseInfoMapper;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.SpringUtil;
/**
 * oracle to file execute thread
 * @author zhangxiaoshan
 *
 */
public class OBOracleToFileThread extends DbtoFileThread implements Runnable{

	Logger logger = Logger.getLogger(OBOracleToFileThread.class);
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
	
	boolean whetherCreateColumnName = false;
	//获取MS脱敏方式参数
	String dealModel = null;//脱敏模式--脱敏
	BaseInfoMapper baseInfoMapper = (BaseInfoMapper) SpringUtil.getBean("baseInfoMapper");
	
	String DBCharset;
	
	
	//同表多次脱敏区别标识
	String configIdMs = null;
	public OBOracleToFileThread(int pagingNumber, ThreadPool pool, Task task, TableTask tableTask, String sourceId,
								String sourceOwner, String sourceTable, String targetId,
								String targetOwner, String targetTable, String thread_sql, String tablePaging_id, boolean isTaskRun,
								String realPath, String databasecharacter, File file, String delimiter, boolean whetherCreateColumnName, String DBCharset) {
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
		this.DBCharset = DBCharset;
		
	}
	public OBOracleToFileThread(int pagingNumber, ThreadPool pool, Task task, TableTask tableTask, String sourceId,
								String sourceOwner, String sourceTable, String targetId,
								String targetOwner, String targetTable, String thread_sql, String tablePaging_id, boolean isTaskRun,
								String realPath, String databasecharacter, File file, String delimiter, boolean whetherCreateColumnName, String dealModel, String configIdMs) {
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
		Logger task_logger = Log4jUtil.getLogger("TASK_"+this.task.getId());
		this.delimiter = this.delimiter.replace("\\|","|");
		
		logger.info("数据库字符集==："+this.DBCharset);
		
		//如果是无头文件有列名则在第一个文件中写入列明
		//if(this.pagingNumber == 0&&this.whetherCreateColumnName){
		if(this.whetherCreateColumnName){
			super.writeHeaderColumnNameToFile(this.delimiter,this.tableTask,this.databasecharacter,this.file);
		}
		logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"启动!执行sql=:"+this.thread_sql);
		task_logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"启动!执行sql=:"+this.thread_sql);
		super.updateTableTaskStatus(this.tableTask.getTableId(), 8, 3);
		tableTask.setStatus(3);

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
			logger.error(">>>>>>>>>>>>>前提条件出错:",e2);
			task_logger.error(">>>>>>>>>>>>>前提条件出错:",e2);
			super.updateTablePagingStatus(tablePaging_id, 3);
			Helper.insertTableErrorInf(task, tableTask,"", "", this.thread_sql, 0, "前提条件异常:"+e2.getMessage());
			super.updateTableTaskRetMessage(this.tableTask.getTableId(), StringUtils.getRetMessage(e2.getMessage(),300));
			//线程结束后处理
			logger.info(tableTask.getTableName()+":分页"+pagingNumber+" 执行完成!");
			boolean onThreadFinished = super.onThreadFinished(tableTask, task, sourceConn);
			logger.debug(onThreadFinished);
			try {if (null != sourceConn && !sourceConn.isClosed()) {sourceConn.close();}} catch (SQLException e) {e.printStackTrace();}
			if (null != source_rs) {try {source_rs.close();} catch (SQLException e) {e.printStackTrace();}}
			if (null != source_st) {try {source_st.close();} catch (SQLException e) {e.printStackTrace();}
			}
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
			super.updateTableTaskRetMessage(this.tableTask.getTableId(), StringUtils.getRetMessage(e.getMessage(),300));
			return;
		}
		List<?> colNames = (List<?>)maskingInfo.getMaskCols();
		JavaClassReaderInterface[] clReader= (JavaClassReaderInterface[])maskingInfo.getClReaders();
		
		//List<TableColumnsTask> list = tctm.getTableColumnsTaskListByTableId(tableTask.getTableId());
		
		
		long submit_num = tableTask.getSubmitNumber(); // 批量提交数
		long submit_batch = 1; // 提交批次
		long sourceCount = 0L;
		String retMessage = "";//返回信息
		
		String DB_CHARACTER = ParamUtil.getParamValue("DB_CHARACTER");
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
					 column = rsmd.getColumnName(count);
					 dataType = rsmd.getColumnType(count);
					 columnTypeName =  rsmd.getColumnTypeName(count);
				//	 logger.info("column=:"+column+"|dataType=:"+dataType+"|columnTypeName=:"+columnTypeName);
					index=colNames.indexOf(column);
					
					try {
						if ((dataType == 12) || (dataType == 1)//12 VARCHAR2  1 CHAR
								|| (dataType == -15)
								|| (dataType == -16)
								|| (dataType == -9)
								|| (dataType == -1)) {
							String strValue = "";
							if(dataType == -1){
								try{
									strValue = source_rs.getString(count);	
								}catch(Exception e){
									logFlag++;
									if(20>=logFlag){
										logger.error(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"第"+count+"列异常:",e);
										task_logger.error(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"第"+count+"列异常:",e);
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

								
								if(this.DBCharset.equalsIgnoreCase("ISO8859-1")
										||	this.DBCharset.equalsIgnoreCase("WE8ISO8859P1")
										||	this.DBCharset.equalsIgnoreCase("US7ASCII"))
										{		
							//	if("WE8ISO8859P1".equals(this.databasecharacter)){
									
									if(null != strValue && !strValue.trim().equals("")){
										strValue = new String(strValue.getBytes("ISO-8859-1"),DB_CHARACTER);
										//logger.info("列"+column+"count=:"+count+"脱敏,原值=:"+strValue);
									}
									
										}
								if (index >= 0) {
									try {
										if ("".equals(strValue.trim())) {
											strValue = " ";
										}else{
												
											}
											strValue = clReader[index].encrypt(strValue);
										//	logger.info("列"+column+"count=:"+count+"脱敏,脱敏后值=:"+strValue);
									} catch (Exception e) {
										
									//	maskedString += "\""+ strValue+"\"" + delimiter;
										maskedString += strValue+ delimiter;
										
										logger.error("列"+column+"count=:"+count+"脱敏异常!原值返回!",e);
										task_logger.error("列"+column+"count=:"+count+"脱敏异常!原值返回!",e);
									}
									//maskedString += "\""+ strValue+"\""+delimiter;
									maskedString +=  strValue+delimiter;
								}else{
									//maskedString += "\""+ strValue+"\""+delimiter;
									maskedString += strValue+delimiter;
								}
							
								
						}else if ((dataType == 2) || (dataType == 3)//2 NUMBER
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
										String temp ="0";
										try{
											 temp = clReader[index].encrypt(tempLV.toString());
											tempLV = new BigDecimal(temp);
											
										//	String aa ="11";
										//	aa = aa.split(",")[3];
										}catch(Exception e1){
											tempLV = new BigDecimal("0");
											logger.error("tempLV=:"+tempLV+"temp==:"+temp+"转换异常！设置成0！");
										}
										
									}
									maskedString += tempLV+delimiter;
							}
						}else if ((dataType == 93) || (dataType == 91) || (dataType == -101) || (dataType == -102)){
							if(dataType == 93 || dataType == 91){
								if("TIMESTAMP".equalsIgnoreCase(columnTypeName)){
									Timestamp ob = source_rs.getTimestamp(count);
									if (ob == null) {
										maskedString += delimiter;
									}else{
										if (index >= 0) {
											Timestamp _ts_value = new Timestamp(clReader[index].encrypt((Date)source_rs.getDate(count)).getTime());
											maskedString += _ts_value+delimiter;
										}else{
											String oS="";
											if(ob.toString().contains(".")){
												oS = ob.toString().substring(0, ob.toString().lastIndexOf("."));
											}else{
												oS = ob.toString();
											}
											
											maskedString += oS+delimiter;
										}
										
									}
								}else{


									//java.sql.Date ob = source_rs.getDate(count);
									//java.sql.Date ob = source_rs.getTime(count);
									String ob = source_rs.getString(count);

									//logger.info("column=:"+column+"|dataType=:"+dataType+"|columnTypeName=:"+columnTypeName+"ob="+ob);

									//System.out.println(column);
									//System.out.println(dataType);
									//System.out.println(columnTypeName);
									//Timestamp ob = source_rs.getTimestamp(count);
									if (ob == null) {
										maskedString += delimiter;
									}else{
										if (index >= 0) {
											Date _ts_value = new Date(clReader[index].encrypt((Date)source_rs.getDate(count)).getTime());
											maskedString += _ts_value+delimiter;
										}else{
											String oS="";
											if(ob.contains(".")){
												oS = ob.substring(0, ob.lastIndexOf("."));
											}else{
												oS = ob;
											}

											maskedString += oS+delimiter;
										}
										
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
							 if ((dataType == 2004) || (dataType == -2)){//BLOB
								
								Blob blob = source_rs.getBlob(count);
								if(null!=blob){
									String t = new String(blob.getBytes(1L, (int) blob.length()),DB_CHARACTER);
									//String t = OracleHelper.getStringByBlob( blob, DB_CHARACTER);
									if (index >= 0) {
									//	logger.info("BLOB脱敏前=:"+t);
										t= clReader[index].encrypt(t);
										//logger.info("BLOB脱敏后=:"+t);
									}
									maskedString += t+delimiter;
									
								}else{
									maskedString += delimiter;
								} 
							}else if (dataType == 2005 || (dataType == -4)) {//CLOB
								InputStream is = null;
								try {
									is = source_rs.getBinaryStream(count);
									// source_rs.getBinaryStream(count);
									if (null != is) {
										String t = OracleHelper.getStringByIs(is);
										if (index >= 0) {
											//logger.info("CLOB脱敏前=:"+t);
											t= clReader[index].encrypt(t);
										//	logger.info("CLOB脱敏后=:"+t);
										}
										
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
										strValue = " ";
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
						retMessage = e.getMessage();
						logFlag++;
						if(20>=logFlag){
							logger.error("第"+count+"列"+column+";"+dataType+"类型异常:",e);
							task_logger.error("第"+count+"列"+column+";"+dataType+"类型异常:",e);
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
					
					logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"总数=:"+data_length+"提交"+submit_num);
					task_logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"总数=:"+data_length+"提交"+submit_num);
					
					submit_batch++;
					writeStringListToDisk(writeToDeskList,databasecharacter,this.file);
					writeToDeskList.clear();
				}

			}
			if(writeToDeskList.size()>0&&writeToDeskList.size()<submit_num){
				logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"writeToDeskList.size()=:"+writeToDeskList.size());
				task_logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"writeToDeskList.size()=:"+writeToDeskList.size());
				writeStringListToDisk(writeToDeskList,databasecharacter,this.file);
				writeToDeskList.clear();
				writeToDeskList = null;
			}
			super.updateTablePagingStatus(tablePaging_id, 2);
			
		} catch (SQLException e) {
			retMessage = e.getMessage();
			logFlag++;
			if(20>=logFlag){
				Helper.insertTableErrorInf(task, tableTask,"", "", this.thread_sql, (int)submit_batch, e.getMessage());
				e.printStackTrace();
				logger.error(this.targetOwner+this.targetTable,e);
				task_logger.error(this.targetOwner+this.targetTable,e);
			}
            //4_2.执行完分页线程更新状态
			super.updateTablePagingStatus(tablePaging_id, 3);
			
		} finally {
            //线程结束后处理
			
			
			logger.info(tableTask.getTableName()+":分页"+pagingNumber+" 执行完成!");
			task_logger.info(tableTask.getTableName()+":分页"+pagingNumber+" 执行完成!");
			
			super.superupdateTableTaskCount(this.tableTask.getTableId(),sourceCount);
			boolean onThreadFinished = false;
			if("MSMODEL".equals(dealModel)){
				onThreadFinished = super.onThreadFinishedMs(tableTask,task,sourceConn);
			}else{
				onThreadFinished = super.onThreadFinished(tableTask,task,sourceConn);
			}
			logger.info(onThreadFinished);
			task_logger.info(onThreadFinished);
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
		task_logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"结束!");
	}
	
}
