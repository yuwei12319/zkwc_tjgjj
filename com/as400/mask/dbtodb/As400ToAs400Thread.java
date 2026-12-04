package com.as400.mask.dbtodb;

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
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.apache.log4j.Logger;

import beans.JavaClassReaderInterface;

import com.as400.utils.As400Broker;
import com.core.mask.DbToDbThread;
import com.core.pool.ThreadPool;
import com.core.scan.MaskingInfo;
import com.core.utils.Helper;
import com.core.utils.RetMsg;
import com.core.utils.StringUtils;
import com.zhhr.dao.TableColumnsTaskMapper;
import com.zhhr.entity.TableColumnsTask;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.SpringUtil;

public class As400ToAs400Thread  extends DbToDbThread implements Runnable {

	Logger logger = Logger.getLogger(As400ToAs400Thread.class);
	ThreadPool pool=null;
	String sourceId;
	String sourceOwner;
	//String sourceTable;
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
	private long threadNumber;
	 
	int logFlag=0;
	public As400ToAs400Thread(int i,ThreadPool pool,Task task,TableTask tableTask, String sourceId,
			String sourceOwner, String sourceTable, String targetId,
			String targetOwner, String targetTable, String thread_sql,String tablePaging_id,boolean isTaskRun,
			String realPath) {
		this.threadNumber = i;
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
	}

	public Connection getDbConnection(String sourceTargetId) {
		As400Broker ob = new As400Broker();
		Connection conn = ob.getAs400ConnById(sourceTargetId);
		return conn;
	}

	@SuppressWarnings({"unused","unchecked"})
	public void run() {
		//zxs add 2017-2-3
		logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.threadNumber+this.thread_sql+"启动!");
		super.updateTableTaskStatus(this.tableTask.getTableId(), 8, 3);
		int count = 1;
		int colDataType = 0;
		int noOfColumns=0;
		ResultSetMetaData rsmd = null;
		String columnName = null;
		
		int columnSize=0;
		String strHANDLE_DIRTY_DATA = this.tableTask.getSkipDirtyData();
		String strValue = null;
		boolean b_mask_not_null = false;//脱敏的字段不能为空！
		String srcStrValue = " ";

		Blob blob = null;
		Clob clob = null;
		BigDecimal lValue = null;
		InputStream inputStrm = null;
		InputStream isReader = null;
		Reader reader = null;
		//zxs add end 2017-2-3
		
	   boolean no_skip_dirty_data = true; //不过过脏数据
	   boolean skip_dirty_data = false; //跳过脏数据

        //1.获取连接,定义变量,提取本次执行的前提条件
		Connection sourceConn = getDbConnection(this.sourceId);
		Connection targetConn = getDbConnection(this.targetId);
		Statement source_st = null;
		PreparedStatement target_pst = null;
		ResultSet source_rs = null;
		try {
			source_st = sourceConn.createStatement();
			logger.info("thread_sql="+thread_sql);
			source_rs = source_st.executeQuery(this.thread_sql);
			rsmd = source_rs.getMetaData();
			noOfColumns = rsmd.getColumnCount();
			
		} catch (SQLException e2) {
			logger.error(">>>>>>>>>>>>>前提条件出错:"+e2.getMessage());
			super.updateTablePagingStatus(tablePaging_id, 3);
			Helper.insertTableErrorInf(task, tableTask, "", "", thread_sql, 0, "前提条件出错:"+e2.getMessage());
			return;
		}
		
		String interfaceUrl = this.realPath+"/WEB-INF/classes/beans/";//set算法接口的路径
		String LOG_FILE_PATH =  ParamUtil.getParamValue("LOG_FILE_PATH");
		
		
		//2.正在执行中的线程设置表状态(不包含等待队列中的)
		//TableTaskManager.updateTableTaskStatus(this.tableTask.getTableId(), 3);//3执行中
		
		//3.脱敏执行
		TableColumnsTaskMapper tctm = (TableColumnsTaskMapper) SpringUtil.getBean("tableColumnsTaskMapper");

		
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
			super.updateTablePagingStatus(tablePaging_id, 3);
			Helper.insertTableErrorInf(task, tableTask, "", "", thread_sql, 0, "获取算法信息异常:"+e.getMessage());
			return;
		}
		List colNames = (List)maskingInfo.getMaskCols();
		//获取所有的算法
		JavaClassReaderInterface[] clReader= (JavaClassReaderInterface[])maskingInfo.getClReaders();
		
		
		List<TableColumnsTask> list = tctm.getTableColumnsTaskListByTableId(tableTask.getTableId());
		
		String target_insert_sql = super.getPretreatSql(targetOwner,targetTable,list);
		//String target_insert_sql = super.getLocalPretreatSql(this.tableName, list);
		try {
			target_pst= targetConn.prepareStatement(target_insert_sql);
			//targetConn.setAutoCommit(false);
		} catch (SQLException e2) {
			logger.error(">>>>>>>>>>>预处理sql出现错误"+e2.getMessage());
			super.updateTablePagingStatus(tablePaging_id, 3);
			Helper.insertTableErrorInf(task, tableTask, "", target_insert_sql, thread_sql, 0, "预处理sql出现错误:"+e2.getMessage());
			return;
		}
		long submit_num = tableTask.getSubmitNumber(); // 批量提交数
		long submit_batch = 1; // 提交批次
		long targetCount = 0L;
		
		
	//	Map maskingMap = new HashMap();
		
		//maskingMap.put("", value);
		
		String as400Dirty = "ON";//浙江农信测试这里是"ON";
		String as400Dirty1 =  ParamUtil.getParamValue("AS400_DIRTY_HANDLE");
		if(as400Dirty1!=null){
			as400Dirty = as400Dirty1;
		}
		
		
		try {
			long data_length = 0L; 
			data:
			for ( ; source_rs.next(); data_length++) {
				int index=-1;
				targetCount++ ;
				count = 1;
				for (; count <= noOfColumns; ++count) {

					colDataType = rsmd.getColumnType(count);
					columnName = rsmd.getColumnName(count);
					index = colNames.indexOf(columnName);
					columnSize = rsmd.getColumnDisplaySize(count);

					if ((colDataType == 2) || (colDataType == 3)
							|| (colDataType == 4) || (colDataType == 5)
							|| (colDataType == -5) || (colDataType == -6)
							|| (colDataType == 7) || (colDataType == 6)
							|| (colDataType == -7) || (colDataType == 8)
							|| (colDataType == 100) || (colDataType == 101)) {
						lValue = source_rs.getBigDecimal(count);
						if (source_rs.wasNull()) {
							target_pst.setNull(count, colDataType);
						} else {
							if (lValue == null) {
								target_pst.setNull(count,colDataType);
							} else {
								try {
									if (index >= 0) {
										long tempLV = clReader[index]
												.encrypt(lValue
														.longValue());
										lValue = BigDecimal
												.valueOf(tempLV);
									}
									target_pst.setBigDecimal(count,
											lValue);
								} catch (Exception e) {

									if ("Y".equalsIgnoreCase(strHANDLE_DIRTY_DATA)) {
										target_pst.setBigDecimal(count,new BigDecimal("0"));
									} else {
										throw new Exception(
												e.toString());
									}
								}
							}
						}
					
					} else if ((colDataType == 93) || (colDataType == 91)) {
						if(colDataType == 93){
							Object ob = source_rs.getObject(count);
							try {
								if (ob == null) {
									target_pst.setNull(count, colDataType);
								}else{
									if (index >= 0) {
										Timestamp _ts_value = new Timestamp(clReader[index].encrypt((Date)source_rs.getDate(count)).getTime());
										target_pst.setTimestamp(count,_ts_value);
									}else{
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
						}else{
							java.sql.Date dateValue = source_rs.getDate(count);
							if (source_rs.wasNull() || null == dateValue) {
								//if (b_mask_not_null && index >= 0) {
								//	target_pst.setString(count, " ");
								//} else {
								target_pst.setDate(count, new Date(1));
								//}
							} else {
								if (index >= 0) {
									strValue = dateValue.toString();
									//if ("".equals(strValue.trim())) {
									//	strValue = " ";
									//} else {
										dateValue = clReader[index]
										                     .encrypt(dateValue);
									//}
									//if (b_mask_not_null
									//		&& strValue.length() < 1) {
									//	strValue = " ";
									//}
								}
								
								target_pst.setDate(count, dateValue);
							}
						}
					} else {
						byte[] b;
						if ((colDataType == 12) || (colDataType == 1)
								|| (colDataType == -15)
								|| (colDataType == -16)
								|| (colDataType == -9)
								) {
							
							strValue = source_rs.getString(count);
							String oldValue = strValue;
							if (source_rs.wasNull()) {
									target_pst.setNull(count, colDataType);
							} else {
//								if(colDataType == 1){
//									strValue = strValue.trim();
//								}
								
								boolean MMIDCARD22 = false;
								try {
									if (index >= 0) {
											strValue = clReader[index].encrypt(strValue);
											
											if(clReader[index].getClass().getName().equals("MMIDCARD22")){
												MMIDCARD22 = true;
											}	
											
											//System.out.println("clReader["+index+"].getClass().getName()==:"+clReader[index].getClass().getName());
											
											
									}
									///添加测试打转数据.
								//	longVarcharTag=true;//有long varchar类型数据的不用批量提交。
									//colDataType=:1>>>>>colDataTypeName=CHAR>>>>getColumnDisplaySize=1
									if(colDataType == 1){
										strValue = StringUtils.rtrim(strValue);
									}
									/*if(strValue.getBytes("x-IBM935").length > columnSize){//如果还超长直接扔掉
										logger.error("字段["+columnName+"]超长内容:oldValue=:"+oldValue+">长度为:"
												+oldValue.getBytes("x-IBM935").length+
												"|newValue="+strValue+">长度为:"+strValue.getBytes("x-IBM935").length);
										logger.error("strValue=:"+strValue+">转成成十六进制为:"+HexUtil.encode(strValue.getBytes())+"|");
									}*/
									if("ON".equals(as400Dirty)){
									//	strValue = new String(strValue.getBytes("x-IBM935"),"x-IBM935");
										//strValue = strValue.replaceAll("\\s*", "");
									//	strValue = StringUtils.ascii(strValue);
										
										if(MMIDCARD22){
										//	System.out.println("MMIDCARD22====");
										//	strValue = StringUtils.subString(strValue,columnSize);
										}else{
											strValue = StringUtils.interceptStr(strValue,columnSize);
											
											if(strValue.getBytes("x-IBM935").length > columnSize){
												
												logger.error("字段["+columnName+"]超长内容:oldValue=:"+oldValue+">长度为:"
														+oldValue.getBytes("x-IBM935").length+
														"|newValue="+strValue+">长度为:"+strValue.getBytes("x-IBM935").length+"跳过!");
											//	data_length = data_length-1;
											//	targetCount = targetCount-1;
											//	continue data;
											}
										}
										
										
									}
										//特殊处理
										/*if("ON".equals(as400Dirty)){
											if(colDataType == 1 && strValue.trim().length()>20){//char类型脏数据,浙江农信9000万大表特殊处理
												target_pst.setString(count, strValue.substring(0,20));
											}
										}*/
									
									
										target_pst.setString(count, strValue);
										
									
									
									/*if(colDataType == 12){
										longvarcharFlag=true;
									}*/
									//target_pst.setBytes(count, strValue.getBytes());
									
									//target_pst.setString(count, strValue);
								} catch (Exception e) {
									if ("Y".equalsIgnoreCase(strHANDLE_DIRTY_DATA)) {
										target_pst.setString(count, " ");
									} else {
										throw new Exception(
												e.toString());
									}
								}
							}
							 
						}else if (colDataType == -1) {///long varchar
							strValue = source_rs.getString(count);
							if (source_rs.wasNull()) {
								//System.out.println("source_rs.wasNull()!!!!");
								//if (b_mask_not_null && index >= 0) {
								//	target_pst.setString(count, " ");
							//	} else {
									target_pst.setNull(count, colDataType);
							//	}
							}else{
								try {
									if (index >= 0) {
									//	srcStrValue = strValue;
									//	if ("".equals(strValue.trim())) {
									//		strValue = " ";
									//	} else {
											//System.out.println(strValue);
											strValue = clReader[index]
													.encrypt(strValue);
											//System.out.println(strValue);
									//	}
									//	if (b_mask_not_null
									//			&& strValue.length() < 1) {
									//		strValue = " ";
									//	}
									}
									
								//	longVarcharTag=true;//有long varchar类型数据的不用批量提交。
								//		target_pst.setString(count, strValue);
								} catch (Exception e) {
									
									if ("Y".equalsIgnoreCase(strHANDLE_DIRTY_DATA)) {
										target_pst.setString(count, " ");
									} else {
										throw new Exception(
												e.toString());
									}
								}
								
							//	longVarcharTag=true;//有long varchar类型数据的不用批量提交。
							//	longVarcharTag=false;//有long varchar类型数据的不用批量提交。
								
									target_pst.setString(count, strValue);
							}
							
						}else if (colDataType == 2004) {
							blob = source_rs.getBlob(count);
							if (source_rs.wasNull()) {
								target_pst.setNull(count, colDataType);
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
						} else if ((colDataType == -4)
								|| (colDataType == -2)) {
								b = source_rs.getBytes(count);
								if (source_rs.wasNull())
									target_pst.setNull(count, colDataType);
								else
									target_pst.setBytes(count, b);
						} else if (colDataType == -3) {
							InputStream inputStream = source_rs
									.getBinaryStream(count);
							if (source_rs.wasNull())
								target_pst.setNull(count, colDataType);
							else {
								target_pst.setBinaryStream(count, inputStream,
										inputStream.available());
							}
						}
						
						/*else if (colDataType == -1) {
							
							//System.out.println("---------------1111111111111111111111111");
							isReader = source_rs.getAsciiStream(count);
							if (source_rs.wasNull()) {
								target_pst.setNull(count, -1);
							} else {
								if ((isReader != null)
										&& (isReader.available() < 1000)) {
									StringBuffer strBuffer = new StringBuffer();
									int characterRead = isReader.read();
									while (characterRead != -1) {
										strBuffer
												.append((char) characterRead);
										characterRead = isReader.read();
									}
									target_pst.setString(count,
											strBuffer.toString());
								} else {
									target_pst.setAsciiStream(count,
											isReader,
											isReader.available());
								}
							}
							if (reader != null) {
								reader.close();
							}
							reader = null;
						}*/
						
						
						else if (colDataType == 1111) {
							b = source_rs.getBytes(count);
							if (source_rs.wasNull())
								target_pst.setNull(count, colDataType);
							else
								target_pst.setBytes(count, b);
						} else {
							strValue = source_rs.getString(count);
							if (source_rs.wasNull()) {
							//	if (b_mask_not_null && index >= 0) {
							//		target_pst.setString(count, " ");
							//	} else {
									target_pst.setNull(count, colDataType);
							//	}
							} else {
								if (index >= 0) {
							//		srcStrValue = strValue;
							//		if ("".equals(strValue.trim())) {
							//			strValue = " ";
							//		} else {
										strValue = clReader[index]
												.encrypt(strValue);
							//		}
								//	if (b_mask_not_null && strValue.length() < 1) {
								//		strValue = " ";
								//	}
								}
								target_pst.setString(count, strValue);
							}
						}
					}
				
				}

					try{
					    try {
							target_pst.addBatch();
						} catch (SQLException e) {
							targetCount = targetCount - data_length;
							e.printStackTrace();
							e.getNextException().printStackTrace();
							Helper.insertTableErrorInf(task, tableTask, "", target_insert_sql, thread_sql, (int)submit_batch, "添加到批处理错误:"+e.getMessage());
						}

						if (data_length == (submit_num * submit_batch)) {
							submit_batch++;
							target_pst.executeBatch();
							//targetConn.commit();
							logger.info(tableName+"线程"+this.threadNumber+"提交"+submit_num+"成功!");
						}
						skip_dirty_data = true;
						
					}catch(SQLException e2){
						//e2.printStackTrace();
						e2.printStackTrace();
						e2.getNextException().printStackTrace();
						no_skip_dirty_data =false;
						try {
							targetConn.rollback();
						} catch (SQLException e1) {
							e1.printStackTrace();
							Helper.insertTableErrorInf(task, tableTask, "", target_insert_sql, thread_sql, (int)submit_batch, "回滚事务出现错误:"+e1.getMessage());
						}
						targetCount = targetCount - submit_num ;
						if(!"Y".equalsIgnoreCase(tableTask.getSkipDirtyData())){	
							new SQLException("不能跳过脏数据:"+e2.getMessage());
						}
						Helper.insertTableErrorInf(task, tableTask, "", target_insert_sql, thread_sql, (int)submit_batch, "批量提交出现错误:"+e2.getMessage());
					}catch(Exception e2){
						e2.printStackTrace();
						//e2.getNextException().printStackTrace();
						no_skip_dirty_data =false;
						try {
							targetConn.rollback();
						} catch (SQLException e1) {
							e1.printStackTrace();
							Helper.insertTableErrorInf(task, tableTask, "", target_insert_sql, thread_sql, (int)submit_batch, "回滚事务出现错误:"+e1.getMessage());
						}
						targetCount = targetCount - submit_num ;
						if(!"Y".equalsIgnoreCase(tableTask.getSkipDirtyData())){	
							new SQLException("不能跳过脏数据:"+e2.getMessage());
						}
						Helper.insertTableErrorInf(task, tableTask, "", target_insert_sql, thread_sql, (int)submit_batch, "批量提交出现错误:"+e2.getMessage());
					}

			}
			
			
			try{
			    target_pst.executeBatch();
			    //targetConn.commit();
			    skip_dirty_data = true;
			    logger.info(tableName+"线程"+this.threadNumber+"提交"+(data_length%submit_num)+"成功!");	    
			}catch(SQLException e2){
				no_skip_dirty_data =false;
				e2.printStackTrace();
				e2.getNextException().printStackTrace();		
				try {
					targetConn.rollback();
				} catch (SQLException e1) {
					e1.printStackTrace();
					Helper.insertTableErrorInf(task, tableTask, "", target_insert_sql, thread_sql, (int)submit_batch, "回滚事务出现错误:"+e1.getMessage());
				}
				targetCount = targetCount - (data_length%submit_num);
				Helper.insertTableErrorInf(task, tableTask, "", target_insert_sql, thread_sql, (int)submit_batch, "批量提交出现错误:"+e2.getMessage());
				if(!"Y".equalsIgnoreCase(tableTask.getSkipDirtyData())){
					new SQLException("不能跳过脏数据:"+e2.getMessage());
				}
				
				
			}

			if("Y".equalsIgnoreCase(tableTask.getSkipDirtyData())){//跳过脏数据
				if(skip_dirty_data){   //true 有一个提交批次成功！！！skip_dirty_data =true
					//4_1.执行完分页线程更新状态 状态：1执行中；2成功；3失败；
					super.updateTablePagingStatus(tablePaging_id, 2);
				}else{  //false 
					super.updateTablePagingStatus(tablePaging_id, 3);
				}
				
			}else{//不跳过脏数据
				
				if(!no_skip_dirty_data ){  //false   //有一个提交批次失败！！！pulled_data_flag =false
					//4_1.执行完分页线程更新状态 状态：1执行中；2成功；3失败；
					super.updateTablePagingStatus(tablePaging_id, 3);
				}else{  //true
					//4_1.执行完分页线程更新状态 状态：1执行中；2成功；3失败；
					super.updateTablePagingStatus(tablePaging_id, 2);
				}
			}
			
		} catch (SQLException e) {
			logFlag++;
			if(20>=logFlag){
				e.printStackTrace();
			}
            //4_2.执行完分页线程更新状态
			super.updateTablePagingStatus(tablePaging_id, 3);
			Helper.insertTableErrorInf(task, tableTask, "", target_insert_sql, thread_sql, (int)submit_batch,e.getMessage());
			try {
				targetConn.rollback();
			} catch (SQLException e1) {
				Helper.insertTableErrorInf(task, tableTask, "", target_insert_sql, thread_sql, (int)submit_batch, "回滚事务出现错误:"+e1.getMessage());
				e1.printStackTrace();
			}
		} catch (Exception e) {
			logFlag++;
			if(20>=logFlag){
				e.printStackTrace();
			}
            //4_2.执行完分页线程更新状态
			super.updateTablePagingStatus(tablePaging_id, 3);
			Helper.insertTableErrorInf(task, tableTask, "", target_insert_sql, thread_sql, (int)submit_batch,e.getMessage());
			try {
				targetConn.rollback();
			} catch (SQLException e1) {
				Helper.insertTableErrorInf(task, tableTask, "", target_insert_sql, thread_sql, (int)submit_batch, "回滚事务出现错误:"+e1.getMessage());
				e1.printStackTrace();
			}
		}finally {
			
			super.superupdateTableTaskCount(this.tableTask.getTableId(),targetCount);
            //线程结束后处理
			boolean onThreadFinished = super.onThreadFinished(tableTask,task,targetConn,sourceConn);
			logger.debug(onThreadFinished);
			
			//6.释放资源
			try {
				if (null != sourceConn && !sourceConn.isClosed()) {
					sourceConn.close();
				}
				if (null != targetConn && !targetConn.isClosed()) {
					targetConn.close();
				}
				if(null != source_rs){
					source_rs.close();
					source_rs = null;
				}
				if(null != source_st){
					source_st.close();
					source_st = null;
				}
				if(null != target_pst){
					target_pst.close();
					target_pst = null;
				}
			} catch (SQLException e) {
				e.printStackTrace();
			}
		}
		logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.threadNumber+"结束!");
	}

}
