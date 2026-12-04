package com.informix.mask.informix2file2informix;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.LineNumberReader;
import java.io.OutputStreamWriter;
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
import java.sql.Time;
import java.sql.Timestamp;
import java.sql.Types;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Map;
import java.util.TimeZone;

import org.apache.log4j.Logger;

import beans.JavaClassReaderInterface;

import com.core.mask.DbToDbThread;
import com.core.pool.ThreadPool;
import com.core.scan.MaskingInfo;
import com.core.utils.ConnectionBroker;
import com.core.utils.DBUtils;
import com.core.utils.FileUtils;
import com.core.utils.Helper;
import com.core.utils.RetMsg;
import com.core.utils.StringUtils;
import com.core.utils.TypeChange;
import com.oracle.utils.OracleHelper;
import com.zhhr.dao.TableColumnsTaskMapper;
import com.zhhr.entity.TableColumnsTask;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.SpringUtil;
/**
 * informix  库到文件脱敏 然后再导入到目标库
 * 生成无头文件无列名 然后导入到数据库
 * @author zhangxiaoshan
 *
 */
public class InformixFileInformixThread extends DbToDbThread implements Runnable {

	Logger logger = Logger.getLogger(InformixFileInformixThread.class);
	ThreadPool pool=null;
	String sourceId;
	String sourceOwner;
	String targetId;
	String targetOwner;
	String targetTable;
	String thread_sql;
	Task task;
	TableTask tableTask;
	String tablePaging_id = null;
	boolean isTaskRun = false; //任务线程池
	String realPath = null;
	private String tableName;//原表名
	private long pagingNumber;
	//需要修改
	static final String delimiter =FileUtils.getFileSeparator("0x01");;
	String databasecharacter=null;
	String transferFilePath =null;
	File file = null;
	List<String> writeToDeskList = new ArrayList<String>();
	//需要修改 
	int logFlag=0;
	public InformixFileInformixThread(int i,ThreadPool pool,Task task,TableTask tableTask, String sourceId,
			String sourceOwner, String sourceTable, String targetId,
			String targetOwner, String targetTable, String thread_sql,String tablePaging_id,boolean isTaskRun,
			String realPath,String transferFilePath,String databasecharacter) {
		this.pagingNumber = i;
		this.pool= pool;
		this.task = task;
		this.tableTask = tableTask;
		this.sourceId = sourceId;
		this.sourceOwner = sourceOwner;
		this.tableName = sourceTable;
		this.targetId = targetId;
		this.targetOwner = targetOwner;
		this.targetTable = targetTable;
		this.thread_sql = thread_sql;
		this.tablePaging_id = tablePaging_id;
		this.isTaskRun = isTaskRun;
		this.realPath = realPath;
		this.databasecharacter = databasecharacter;
		this.transferFilePath = transferFilePath;
	}

	public Connection getDbConnection(String sourceTargetId) {
		Connection conn = null;
		ConnectionBroker connB = new ConnectionBroker();
		try {
			conn = connB.makeInformixConnection(sourceTargetId);
		} catch (Exception e) {
			e.printStackTrace();
		}
		return conn;
	}

	@SuppressWarnings({"unchecked","unused"})
	public void run() {

			
		   logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"启动!执行sql=:"+this.thread_sql);
		   super.updateTableTaskStatus(this.tableTask.getTableId(), 8, 3);
		   
		   boolean no_skip_dirty_data = true; //不过过脏数据
		   boolean skip_dirty_data = false; //跳过脏数据
		   String aa = this.transferFilePath+targetOwner+"."+tableName+pagingNumber+".txt";
		   
		   file = new File(aa);
		   if(file.exists()){
			   file.delete();
		   }
		   try {
			file.createNewFile();
		   } catch (IOException e1) {
			   logger.info("this.transferFilePath 无操作权限");
				e1.printStackTrace();
		   }
		   FileInputStream is = null;
		   InputStreamReader isr = null;
		   LineNumberReader bufReader = null;
	        //1.获取连接,定义变量,提取本次执行的前提条件
			Connection sourceConn = getDbConnection(this.sourceId);
			Connection targetConn = getDbConnection(this.targetId);
			Statement source_st = null;
			PreparedStatement target_pst = null;
			ResultSet source_rs = null;
			ResultSetMetaData rsmd = null;
			try {
				source_st = sourceConn.createStatement();
				source_rs = source_st.executeQuery(this.thread_sql);
				rsmd = source_rs.getMetaData();
			} catch (SQLException e2) {
				logger.error(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+">>前提条件出错:"+e2.getMessage());
				super.updateTablePagingStatus(tablePaging_id, 3);
				Helper.insertTableErrorInf(task, tableTask, "", "", this.thread_sql, 0,"前提条件出错:"+e2.getMessage());
				return;
			}
			
			String interfaceUrl = this.realPath+"/WEB-INF/classes/beans/";//set算法接口的路径
			String LOG_FILE_PATH =  ParamUtil.getParamValue("LOG_FILE_PATH");
			TableColumnsTaskMapper tctm = (TableColumnsTaskMapper) SpringUtil.getBean("tableColumnsTaskMapper");
			MaskingInfo maskingInfo = null;
			Helper helper = new Helper();
			try {
				maskingInfo = helper.getRuleAssigns(LOG_FILE_PATH,interfaceUrl,tableTask.getTableId());
			} catch (IOException e) {
				logger.error(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+">>前提条件出错:"+e.getMessage());
				e.printStackTrace();
				RetMsg retMsg = new RetMsg();
				retMsg.setRetCode("9972");
				retMsg.setRetMessage("获取算法信息异常:"+e.getMessage());
				super.updateTablePagingStatus(tablePaging_id, 3);
				Helper.insertTableErrorInf(task, tableTask, "", "", this.thread_sql, 0,"获取算法信息异常:"+e.getMessage());
				return;
			}
			List colNames = (List)maskingInfo.getMaskCols();
			JavaClassReaderInterface[] clReader= (JavaClassReaderInterface[])maskingInfo.getClReaders();
			
			List<TableColumnsTask> list = tctm.getTableColumnsTaskListByTableId(tableTask.getTableId());
			
			
			String target_insert_sql = super.getInformixPretreatSql(targetOwner,targetTable,list);
			
			logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"插入sql=:"+target_insert_sql);
			/*
			 * 
			 
			try {
				target_pst= targetConn.prepareStatement(target_insert_sql);
			} catch (SQLException e2) {
				logger.error(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+">>预处理sql出现错误"+e2.getMessage());
				super.updateTablePagingStatus(tablePaging_id, 3);
				return;
			}
			*/
			long submit_num = tableTask.getSubmitNumber(); // 批量提交数
			long submit_batch = 1; // 提交批次
			long targetCount = 0L;
			String retMessage = "";//返回信息
			try {
				long data_length = 0L;
				int noOfColumns = rsmd.getColumnCount();//列的数量
				String column ="";
				int dataType=0;
				String ColumnTypeName="";
				
				long new_data_length=0L;
				while ((source_rs != null) && (source_rs.next())) {
					data_length++;
					targetCount++;
					if(pool.IS_POOL_STOP){
						break;
					}
					int index=-1;
					String maskedString = "";// 脱敏后的字符串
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
											strValue = " ";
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
											long temp = clReader[index].encrypt(tempLV.longValue());
											tempLV = BigDecimal.valueOf(temp);
										}
										maskedString += tempLV+delimiter;
								}
							}else if ((dataType == 93) || (dataType == 91) || (dataType == -101) || (dataType == -102)){
								if(dataType == 93){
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
								}else if(dataType == 91){
									java.sql.Date dateValue = source_rs.getDate(count);
									if (source_rs.wasNull()) {
										maskedString += delimiter;
									} else {
										if (index >= 0) {
											try {
												dateValue = clReader[index]
												                     .encrypt(dateValue);
												maskedString += dateValue+delimiter;
											} catch (Exception e) {
											}
										}else{
											maskedString += dateValue+delimiter;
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
									InputStream inputStream = null;
									try {
										inputStream = source_rs.getBinaryStream(count);
										if (null != inputStream) {
											String t = OracleHelper.getStringByIs(inputStream);
											maskedString += t+delimiter;
										} else {
											maskedString += delimiter;
										}
									} catch (Exception e) {
										e.printStackTrace();
									}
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
						logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程写入文件:"+writeToDeskList.size());
						writeToDeskList.clear();
					}
				}
				if(writeToDeskList.size()>0&&writeToDeskList.size()<submit_num){
					writeStringListToDisk(writeToDeskList,databasecharacter,this.file);
					logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程写入文件:"+writeToDeskList.size());
					writeToDeskList.clear();
					writeToDeskList = null;
				}
				//写完读
				try{
					is = new FileInputStream(this.file);
					isr = new InputStreamReader(is,this.databasecharacter);
				}catch(Exception ee){
					ee.printStackTrace();
				}
				
				bufReader = new LineNumberReader(isr);
				String tempString = null;
				String [] tempStringArry = null;
				target_pst= targetConn.prepareStatement(target_insert_sql);
				long commitCount = 0;//用于判断的数量
				long totalCount = 0;//记录总数量
				submit_batch = 1;
				
				data_length =0L;
				while((tempString =bufReader.readLine()) != null){
					data_length++;
					commitCount++;
					totalCount++;
					tempStringArry = tempString.split(delimiter);
					String data = null;
					for(int i= 0;i<tempStringArry.length;i++){
						data = tempStringArry[i];
						String dataTypeName = rsmd.getColumnTypeName(i+1);
						int colSetNum =i+1;
						if(null!=data && !"".equalsIgnoreCase(data)){
							 data = StringUtils.subFristAndEndChar(data, "\"");
							  if("VARCHAR2".equalsIgnoreCase(dataTypeName)||"CHAR".equalsIgnoreCase(dataTypeName)||"NCHAR".equalsIgnoreCase(dataTypeName)||
									  "NVARCHAR2".equalsIgnoreCase(dataTypeName)||"CHARACTER".equalsIgnoreCase(dataTypeName)
									  || "VARGRAPHIC".equalsIgnoreCase(dataTypeName) || "VARCHAR".equalsIgnoreCase(dataTypeName)
									  || "LONG VARCHAR".equalsIgnoreCase(dataTypeName) || "XML".equalsIgnoreCase(dataTypeName)
									  || "GRAPHIC".equalsIgnoreCase(dataTypeName) || "LONG VARGRAPHIC".equalsIgnoreCase(dataTypeName)){
								  String strValue = TypeChange.tranStr(data);
								  target_pst.setString(colSetNum, strValue);
							  }else if("INT".equalsIgnoreCase(dataTypeName)||"INTEGER".equalsIgnoreCase(dataTypeName)||"SMALLINT".equalsIgnoreCase(dataTypeName)
									   || "FLOAT".equalsIgnoreCase(dataTypeName) || "DECFLOAT".equalsIgnoreCase(dataTypeName) || "REAL".equalsIgnoreCase(dataTypeName)){
								   BigDecimal lValue = TypeChange.stringToBigDecimal(data);
								   target_pst.setBigDecimal(colSetNum,lValue);
							  }else if("DOUBLE".equalsIgnoreCase(dataTypeName)){
								   BigDecimal lValue = TypeChange.stringToBigDecimal(data);
								   target_pst.setBigDecimal(colSetNum,lValue);
							  }else if("BIGDECIMAL".equalsIgnoreCase(dataTypeName) || "DECIMAL".equalsIgnoreCase(dataTypeName) || "NUMBER".equalsIgnoreCase(dataTypeName)){
								   BigDecimal lValue = TypeChange.stringToBigDecimal(data);
								   target_pst.setBigDecimal(colSetNum,lValue);
							  }else if("LONG".equalsIgnoreCase(dataTypeName)||"BIGINT".equalsIgnoreCase(dataTypeName)){
								   Long lValue = Long.valueOf(data);
									   target_pst.setLong(colSetNum, lValue);
							  }else if("TIME".equalsIgnoreCase(dataTypeName)){
								  SimpleDateFormat sdf = new SimpleDateFormat("hh:mm:ss"); 
								  Time btime=new Time(sdf.parse(data).getTime());   
								  target_pst.setTime(colSetNum, btime);
							  }else if("DATE".equalsIgnoreCase(dataTypeName)){
							  	 if(data.length()>=10){
							  		  SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");                
							  		  Date date = (Date) sdf.parse(data);     
									  java.sql.Date sqlDate = new java.sql.Date(date.getTime());
									  target_pst.setDate(colSetNum,sqlDate);
							  	 }else{
							  		  target_pst.setDate(colSetNum,null);
							  	 }
							  }else if("CLOB".equalsIgnoreCase(dataTypeName) || "DBCLOB".equalsIgnoreCase(dataTypeName)){
								  target_pst.setString(colSetNum, TypeChange.tranStr(data));
							  }else if("BLOB".equalsIgnoreCase(dataTypeName)){
								  ByteArrayInputStream bais1= new ByteArrayInputStream(TypeChange.tranStr(data).getBytes(this.databasecharacter));
							  	  target_pst.setBinaryStream(colSetNum,bais1,TypeChange.tranStr(data).getBytes(this.databasecharacter).length);
							  }else if(dataTypeName != null &&dataTypeName.indexOf("TIMESTAMP")>=0){
								  Timestamp tValue = TypeChange.stringToTimestamp(data);
								  target_pst.setObject(colSetNum, tValue);
							  }else if("LONG RAW".equalsIgnoreCase(dataTypeName)){
							  	  ByteArrayInputStream bais1 = new ByteArrayInputStream(TypeChange.tranStr(data).getBytes());
							  	  target_pst.setBinaryStream(colSetNum,bais1,TypeChange.tranStr(data).getBytes().length);
							  }else if("CHAR FOR BIT DATA".equalsIgnoreCase(dataTypeName) || "VARCHAR FOR BIT DATA".equalsIgnoreCase(dataTypeName) || "LONG VARCHAR FOR BIT DATA".equalsIgnoreCase(dataTypeName)){
							  	  target_pst.setBytes(colSetNum, TypeChange.tranStr(data).getBytes());
							  }else if("serial".equalsIgnoreCase(dataTypeName)){
								  target_pst.setInt(colSetNum, Integer.valueOf(data));
							  }else if("datetime year to fraction(3)".equalsIgnoreCase(dataTypeName)){
								  java.sql.Timestamp timestamp = java.sql.Timestamp.valueOf(data); 
								  target_pst.setTimestamp(colSetNum, timestamp);
							  }else{
								 logger.info("此字段类型["+dataTypeName+"]暂不支持");
								 continue;
							  }
						  }else{
							  if("BIGDECIMAL".equalsIgnoreCase(dataTypeName) || "DECIMAL".equalsIgnoreCase(dataTypeName)||"NUMBER".equalsIgnoreCase(dataTypeName)){
							  	  target_pst.setNull(colSetNum, Types.DECIMAL);
							  }else if("INTEGER".equalsIgnoreCase(dataTypeName)||"INT".equalsIgnoreCase(dataTypeName)||"LONG".equalsIgnoreCase(dataTypeName)||"BIGINT".equalsIgnoreCase(dataTypeName)){
								  target_pst.setNull(colSetNum, Types.INTEGER);
							  }else if("NUMERIC".equalsIgnoreCase(dataTypeName)){
								  target_pst.setNull(colSetNum, Types.NUMERIC);
							  }else if("VARCHAR2".equalsIgnoreCase(dataTypeName)||
									  "NVARCHAR2".equalsIgnoreCase(dataTypeName)||
									  "VARGRAPHIC".equalsIgnoreCase(dataTypeName) || "VARCHAR".equalsIgnoreCase(dataTypeName)){
								  target_pst.setNull(colSetNum,Types.VARCHAR);
							  }else if("GRAPHIC".equalsIgnoreCase(dataTypeName)||"CHARACTER".equalsIgnoreCase(dataTypeName)||"CHAR".equalsIgnoreCase(dataTypeName)||"NCHAR".equalsIgnoreCase(dataTypeName)){
								  target_pst.setNull(colSetNum,Types.CHAR);
							  }else if("N/A".equalsIgnoreCase(dataTypeName)){
								  target_pst.setNull(colSetNum,Types.BIT);
							  }else if("BLOB".equalsIgnoreCase(dataTypeName)){
								  target_pst.setNull(colSetNum,Types.BLOB);
							  }else if("BIGINT".equalsIgnoreCase(dataTypeName)){
								  target_pst.setNull(colSetNum,Types.BIGINT);
							  }else if("FLOAT".equalsIgnoreCase(dataTypeName)){
								  target_pst.setNull(colSetNum, Types.FLOAT);
							  }else if("DOUBLE".equalsIgnoreCase(dataTypeName)){
							  	  target_pst.setNull(colSetNum, Types.DOUBLE);
							  }else if("LONG VARCHAR".equalsIgnoreCase(dataTypeName)|| "LONG VARGRAPHIC".equalsIgnoreCase(dataTypeName)){
								  target_pst.setNull(colSetNum, Types.LONGVARCHAR);
							  }else if("CLOB".equalsIgnoreCase(dataTypeName)|| "DBCLOB".equalsIgnoreCase(dataTypeName)){
								  target_pst.setNull(colSetNum, Types.CLOB);
							  }else if("DATE".equalsIgnoreCase(dataTypeName)){
								  target_pst.setNull(colSetNum, Types.DATE);
							  }else if("JAVA_OBJECT".equalsIgnoreCase(dataTypeName)){
								  target_pst.setNull(colSetNum, Types.JAVA_OBJECT);
							  }else if("OTHER".equalsIgnoreCase(dataTypeName)){
								  target_pst.setNull(colSetNum, Types.OTHER);
							  }else if("REAL".equalsIgnoreCase(dataTypeName)){
								  target_pst.setNull(colSetNum, Types.REAL);
							  }else if("SMALLINT".equalsIgnoreCase(dataTypeName)){
								  target_pst.setNull(colSetNum, Types.SMALLINT);
							  }else if("TIME".equalsIgnoreCase(dataTypeName)){
								  target_pst.setNull(colSetNum, Types.TIME);
							  }else if("TIMESTAMP".equalsIgnoreCase(dataTypeName)){
								  target_pst.setNull(colSetNum, Types.TIMESTAMP);
							  }else if("SMALLINT".equalsIgnoreCase(dataTypeName)){
								  target_pst.setNull(colSetNum, Types.SMALLINT);
							  }else if("VARCHAR FOR BIT DATA".equalsIgnoreCase(dataTypeName)){
								  target_pst.setNull(colSetNum, Types.VARBINARY);
							  }else if("LONG VARCHAR FOR BIT DATA".equalsIgnoreCase(dataTypeName)){
								  target_pst.setNull(colSetNum, Types.LONGVARBINARY);
							  }else if("CHAR FOR BIT DATA".equalsIgnoreCase(dataTypeName)){
								  target_pst.setNull(colSetNum,Types.BINARY);
							  }else if("serial".equalsIgnoreCase(dataTypeName)){
								  target_pst.setNull(colSetNum,Types.INTEGER);
							  }else if("datetime year to fraction(3)".equalsIgnoreCase(dataTypeName)){
								  target_pst.setNull(colSetNum,Types.TIMESTAMP);
							  }else{
								  target_pst.setNull(colSetNum,Types.VARCHAR);
							  }
							
						  }
					  }
						try{
							try{
								target_pst.addBatch();
								  ++new_data_length;
							}catch(SQLException e2){
								
								retMessage = !"".equals(retMessage.trim())?retMessage:e2.getMessage();
								targetCount = targetCount-data_length;
								Helper.insertTableErrorInf(task, tableTask, "", "", this.thread_sql, (int)submit_batch,"添加数据异常:"+e2.getMessage());
							}
							if (data_length == (submit_num * submit_batch)) {
								submit_batch++;
								target_pst.executeBatch();
								logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"提交"+submit_num+"成功!");
								skip_dirty_data = true;
								new_data_length = 0L;
							}
						
							
						}catch(SQLException e2){
							no_skip_dirty_data =false;
							retMessage = e2.getMessage();
							logger.error(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"异常信息::"+retMessage);
							e2.printStackTrace();
							Helper.insertTableErrorInf(task, tableTask, "", "", this.thread_sql, (int)submit_batch,"批量提交数据异常:"+e2.getMessage());
							targetCount = targetCount-submit_num;
							if(!"Y".equalsIgnoreCase(tableTask.getSkipDirtyData())){	
								throw new RuntimeException("不能跳过脏数据:"+e2.getMessage());
							}
							
						}catch (Exception e) {
							no_skip_dirty_data =false;
							logFlag++;
							Helper.insertTableErrorInf(task, tableTask, "", "", this.thread_sql, (int)submit_batch,"批量提交数据异常:"+e.getMessage());
							if(20>=logFlag){
								logger.error(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"异常:"+e.getMessage());
								e.printStackTrace();
								
							}
						}

				}
				
				try{
					if(new_data_length>=1){
						target_pst.executeBatch();
					    logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"提交"+(data_length%submit_num)+"成功!");
					    skip_dirty_data = true;
					}
				}catch(SQLException e2){
					retMessage = e2.getMessage();
					no_skip_dirty_data =false;
					targetCount = targetCount-(data_length%submit_num);
					Helper.insertTableErrorInf(task, tableTask, "", "", this.thread_sql, (int)submit_batch,"批量提交数据异常:"+e2.getMessage());
					if(!"Y".equalsIgnoreCase(tableTask.getSkipDirtyData())){
						throw new RuntimeException("不能跳过脏数据:"+e2.getMessage());
					}
				}catch (Exception e) {
					no_skip_dirty_data =false;
					logFlag++;
					Helper.insertTableErrorInf(task, tableTask, "", "", this.thread_sql, (int)submit_batch,"批量提交数据异常:"+e.getMessage());
					if(20>=logFlag){
						logger.error(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"异常:"+e.getMessage());
						e.printStackTrace();
						
					}
				}
			} catch (Exception e) {
				no_skip_dirty_data =false;
				retMessage = e.getMessage();
				logFlag++;
				if(20>=logFlag){
					logger.error(this.targetOwner+this.targetTable+"线程"+this.pagingNumber+"异常:"+e.getMessage());
					e.printStackTrace();
					Helper.insertTableErrorInf(task, tableTask, "", "", this.thread_sql, (int)submit_batch,e.getMessage());
					
				}
	            //4_2.执行完分页线程更新状态
				super.updateTablePagingStatus(tablePaging_id, 3);
			} finally {
	            //线程结束后处理
				if("Y".equalsIgnoreCase(tableTask.getSkipDirtyData())){//跳过脏数据
					if(skip_dirty_data){   //true 有一个提交批次成功！！！skip_dirty_data =true
						//4_1.执行完分页线程更新状态 状态：1执行中；2成功；3失败；
						super.updateTablePagingStatus(tablePaging_id, 2);
					}else{  //false 
						super.updateTablePagingStatus(tablePaging_id, 3);
						super.updateTableTaskStatusRetMessage(this.tableTask.getTableId(), retMessage, 3);
					}
				}else{//不跳过脏数据
					if(!no_skip_dirty_data ){  //false   //有一个提交批次失败！！！pulled_data_flag =false
						//4_1.执行完分页线程更新状态 状态：1执行中；2成功；3失败；
						super.updateTablePagingStatus(tablePaging_id, 3);
						super.updateTableTaskStatusRetMessage(this.tableTask.getTableId(), retMessage, 3);
					}else{  //true
						//4_1.执行完分页线程更新状态 状态：1执行中；2成功；3失败；
						super.updateTablePagingStatus(tablePaging_id, 2);
					}
				}
				
				
				logger.info(tableTask.getTableName()+":分页"+pagingNumber+" 执行完成!");
				
				super.superupdateTableTaskCount(this.tableTask.getTableId(),targetCount);
				
				
				boolean onThreadFinished = super.onThreadFinished(tableTask,task,targetConn,sourceConn);
				//6.释放资源
				try {
					if (null != sourceConn && !sourceConn.isClosed()) {
						sourceConn.close();
						sourceConn =null;
					}
					if (null != source_rs) {
						source_rs.close();
						source_rs = null;
					}
					if (null != source_st) {
						source_st.close();
						source_st = null;
					}
					if(null != target_pst){
						target_pst.close();
						target_pst = null;
					}
					if (null != targetConn && !targetConn.isClosed()) {
						targetConn.close();
						targetConn = null;
					}
					if(is!=null){
						try {
							is.close();
						} catch (IOException e) {
							e.printStackTrace();
						}
						is = null;
					}
					if(isr!=null){
						try {
							isr.close();
						} catch (IOException e) {
							e.printStackTrace();
						}
						isr = null;
					}
					if(bufReader!=null){
						try {
							bufReader.close();
						} catch (IOException e) {
							e.printStackTrace();
						}
						bufReader = null;
					}
				} catch (SQLException e) {
					logger.error(this.targetOwner+this.targetTable+"线程"+this.pagingNumber+"异常:"+e.getMessage());
					e.printStackTrace();
				}
			}
			
			if(this.file!=null&&this.file.exists()){
				this.file.delete();
				logger.info(this.file.getAbsolutePath()+"删除成功");
			}
			
			logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"结束!");
		
	}	
	
	
	
	public  String getStringByClob(Clob clob){
		 Reader inputStrm = null;
		 char[] c =null;
		 try {
			inputStrm = clob.getCharacterStream();
			  c=new char[(int)clob.length()];
			  inputStrm.read(c);
			  
		} catch (SQLException e) {
			logger.info(" Clob 转String异常"+e.toString());
		} catch (IOException e) {
			logger.info(" Clob 转String异常"+e.toString());
		}finally{
			try {
				inputStrm.close();
				inputStrm=null;
			} catch (IOException e) {
				logger.info(" Clob 转String异常"+e.toString());
			}
		}
		return new String(c);
		
	}
	/**
	 * InputStream 转String
	 * @param uLogger
	 * @param is
	 * @return
	 */
	public  String getStringByIs(InputStream is){
		String line ="";
		
		 BufferedReader reader1 = new BufferedReader(new InputStreamReader(is));
	  	 StringBuffer sbs = new StringBuffer("");
	  	 
	  	 try {
			while((line=reader1.readLine())!=null){
				sbs.append(line);
			 }
		} catch (IOException e) {
			return "";
		}
		return "".equals(sbs.toString())?" ":sbs.toString();
		
	}
	
	/**
	 * 根据字符串的数组和字符集，写入文件的对象
	 * 向指定文件写数据
	 */
	public boolean writeStringListToDisk(List<String> list,String characterSet,File file){
		
		boolean isSuccess = false;

		FileOutputStream fos = null;
		OutputStreamWriter osw = null;
		BufferedWriter bw = null;
		try {
			fos = new FileOutputStream(file.getAbsolutePath(),true);
			osw = new OutputStreamWriter(fos,characterSet);
			bw = new BufferedWriter(osw);
			for(int i =0;i<list.size();i++){
				bw.write(list.get(i)+"\r\n");
			}
			
			bw.flush();
			isSuccess = true;
		} catch (Exception e) {
			e.printStackTrace();
		}finally{
			if(null!=fos){
				try {
					fos.close();
				} catch (IOException e) {
					e.printStackTrace();
				}
				fos = null;
			}
			if(null!=osw){
				try {
					osw.close();
				} catch (IOException e) {
					e.printStackTrace();
				}
				osw = null;
			}
			if(null!=bw){
				try {
					bw.close();
				} catch (IOException e) {
					e.printStackTrace();
				}
				bw = null;
			}
		}

		
		return isSuccess;
	}
	/**
	 * 查询
	 * @param targetConn
	 * @param string
	 * @param tarTableName
	 * @param sourceDataBaseType 
	 * @return
	 * @throws SQLException 
	 */
	public Map<String,String> getColsNewMap(Connection targetConn, String tableOwner, String sourceDataBaseType, String tarTableName) throws SQLException{
		
		String sql = "select * from \""+tableOwner+"\".\""+tarTableName+"\" where 1=2";
		logger.info(sql);
		
		return	DBUtils.queryColMap(sql, targetConn);
		
	
	}
	/**
	 * 获取列名
	 * @param tableFile 目标文件
	 * @param fileSeparator 分隔符
	 * @param fileHeader 是否有头文件
	 * @param strFileCharacter 文件字符集
	 * @return 
	 */
	public List<String> getColStr(File tableFile, String fileSeparator, String strFileCharacter) {
		InputStreamReader is =null;
		FileInputStream fi=null;
	    LineNumberReader bufReader =null;
		List<String> cols=new ArrayList<String>();
		try {
			String tempString = null;
			
				fi = new FileInputStream(tableFile);
				is = new InputStreamReader(fi,strFileCharacter);
				bufReader = new LineNumberReader(is);
				while((tempString = bufReader.readLine()) != null){
					String[] fields = tempString.split("\\"+fileSeparator+"",-1);
					for (String column: fields) {
						cols.add(column);
					}
					break;
				}
			
		} catch (Exception e) {
			cols = null;
		}finally{
			try {
				if(null!=is){
					is.close();
				}
				if(null!=fi){
					fi.close();
				}
				if(null != bufReader){
					bufReader.close();
				}
			} catch (IOException e) {
				e.printStackTrace();
			}
		}
		
		return cols;
	}
	
}
