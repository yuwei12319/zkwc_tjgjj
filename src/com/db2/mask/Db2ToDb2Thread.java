package com.db2.mask;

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
import java.sql.SQLXML;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.TimeZone;

import org.apache.log4j.Logger;

import beans.JavaClassReaderInterface;

import com.core.mask.DbToDbThread;
import com.core.pool.ThreadPool;
import com.core.scan.MaskingInfo;
import com.core.utils.FileUtils;
import com.core.utils.Helper;
import com.core.utils.RetMsg;
import com.core.utils.StringUtils;
import com.db2.utils.Db2Broker;
import com.db2.utils.Db2Helper;
import com.zhhr.dao.BaseInfoMapper;
import com.zhhr.dao.TableColumnsTaskMapper;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.TableColumnsTask;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.SpringUtil;

public class Db2ToDb2Thread  extends DbToDbThread implements Runnable {

	Logger logger = Logger.getLogger(Db2ToDb2Thread.class);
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
	int logFlag1=0;
	int logFlag2=0;
	private String sourceFileCharset="";
	private String targetFileCharset="";
	//获取MS脱敏方式参数
	String dealModel = null;//脱敏模式--脱敏
	BaseInfoMapper baseInfoMapper = (BaseInfoMapper) SpringUtil.getBean("baseInfoMapper");
	//同表多次脱敏区别标识
	String configIdMs = null;
	//复合脱敏表ID
	String msTableId = null;
	public Db2ToDb2Thread(int i,ThreadPool pool,Task task,TableTask tableTask, String sourceId,
			String sourceOwner, String sourceTable, String targetId,
			String targetOwner, String targetTable, String thread_sql,String tablePaging_id,boolean isTaskRun,
			String realPath , SourceTargetDef sourceDef, SourceTargetDef targetDef) {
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
		this.sourceFileCharset = sourceDef.getFileCharset();
		this.targetFileCharset = targetDef.getFileCharset();
	}
	public Db2ToDb2Thread(int i,ThreadPool pool,Task task,TableTask tableTask, String sourceId,
			String sourceOwner, String sourceTable, String targetId,
			String targetOwner, String targetTable, String thread_sql,String tablePaging_id,boolean isTaskRun,
			String realPath , SourceTargetDef sourceDef, SourceTargetDef targetDef,String dealModel,String configIdMs,String msTableId) {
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
		this.sourceFileCharset = sourceDef.getFileCharset();
		this.targetFileCharset = targetDef.getFileCharset();
		this.dealModel = dealModel;
		this.configIdMs = configIdMs;
		this.msTableId = msTableId;
	}
	public Connection getDbConnection(String sourceTargetId) {
		Db2Broker ob = new Db2Broker();
		Connection conn = ob.getDb2ConnById(sourceTargetId);
		return conn;
	}

	@SuppressWarnings("unchecked")
	public void run() {
		//zxs add 2017-2-3
		logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.threadNumber+"启动!");
		super.updateTableTaskStatus(this.tableTask.getTableId(), 8, 3);
		int count = 1;
		int colDataType = 0;
		int noOfColumns=0;
		ResultSetMetaData rsmd = null;
		String columnName = null;
		String strHANDLE_DIRTY_DATA = this.tableTask.getSkipDirtyData();
		String strValue = null;
		boolean b_mask_not_null = true;//脱敏的字段不能为空！
		String srcStrValue = " ";
		
		String retMessage = "";
		long sourceCount = 0L;

		Blob blob = null;
		Clob clob = null;
		BigDecimal lValue = null;
		InputStream inputStrm = null;
		InputStream isReader = null;
		Reader reader = null;
		String columnTypeName = null;
		//zxs add end 2017-2-3
		
	   boolean no_skip_dirty_data = true; //不跳过脏数据
	   boolean skip_dirty_data = false; //跳过脏数据

        //1.获取连接,定义变量,提取本次执行的前提条件
		Connection sourceConn = getDbConnection(this.sourceId);
		Connection targetConn = getDbConnection(this.targetId);
		
		
		if(null == sourceConn || null == targetConn){
			examineSqlException(9999,task.getId(), this.pool);	
		}
		
		
		Statement source_st = null;
		PreparedStatement target_pst = null;
		ResultSet source_rs = null;
		String DB_CHARACTER = ParamUtil.getParamValue("DB_CHARACTER");
		try {
			source_st = sourceConn.createStatement();
			logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.threadNumber+"thread_sql="+thread_sql);
			source_rs = source_st.executeQuery(this.thread_sql);
			rsmd = source_rs.getMetaData();
			noOfColumns = rsmd.getColumnCount();
			
		} catch (SQLException e2) {
			logger.error(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.threadNumber+"前提条件出错:"+e2.getMessage());
			super.updateTablePagingStatus(tablePaging_id, 3);
			if("Y".equalsIgnoreCase(tableTask.getSkipDirtyData())){//跳过脏数据
				super.onThreadFinished(tableTask,task,targetConn,sourceConn);
			}else{
				super.updateTableTaskStatus(tableTask.getTableId(), "前提条件出错"+e2.getMessage(), 4);
			}
			Helper.insertTableErrorInf(task, tableTask,"", "", this.thread_sql, 0, "前提条件出错:"+e2.getMessage());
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
			if("COMPLEXMODEL".equals(dealModel)&&msTableId!=null&&!"".equals(msTableId)){
				maskingInfo = helper.getRuleAssignsMsTableTask(LOG_FILE_PATH,interfaceUrl,tableTask.getTableId(),configIdMs,msTableId);
			}else{
				maskingInfo = helper.getRuleAssigns(LOG_FILE_PATH,interfaceUrl,tableTask.getTableId());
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
		List colNames = (List)maskingInfo.getMaskCols();
		//获取所有的算法
		JavaClassReaderInterface[] clReader= (JavaClassReaderInterface[])maskingInfo.getClReaders();
		
		List<TableColumnsTask> list = tctm.getTableColumnsTaskListByTableId(tableTask.getTableId());
		try {
			logger.info(tableTask.getTableOwner()+"."+tableTask.getTableName()+"移除自增列!");
			list = Db2Helper.removeIncrementColumnsInList("DB2", sourceConn, list, this.tableTask);
		} catch (SQLException e3) {
			e3.printStackTrace();
			logger.error("DB2  :"+this.tableName+": 移除自增列失败!");
			super.updateTablePagingStatus(tablePaging_id, 3);
			Helper.insertTableErrorInf(task, tableTask,"", "", this.thread_sql, 0, "移除自增列异常:"+e3.getMessage());
			return;
		}
		String target_insert_sql = super.getPretreatSql(targetOwner,targetTable,list);
		//String target_insert_sql = super.getLocalPretreatSql(this.tableName, list);
		try {
			target_pst= targetConn.prepareStatement(target_insert_sql);
			targetConn.setAutoCommit(false);
		} catch (SQLException e2) {
			logger.error(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.threadNumber+"预处理sql出现错误"+e2.getMessage());
			super.updateTablePagingStatus(tablePaging_id, 3);
			Helper.insertTableErrorInf(task, tableTask,"", target_insert_sql, this.thread_sql, 0, "预处理sql异常:"+e2.getMessage());
			return;
		}
		long submit_num = tableTask.getSubmitNumber(); // 批量提交数
		long submit_batch = 1; // 提交批次
		long data_length = 1L; 
		List<String> dirtyDatas = new ArrayList<String>();//装载脏数据使用
		String 	recordDirtyData = ParamUtil.getParamValue("RECORD_DIRTY_DATA");//N不记录,Y记录
		String dirtyFileName = null;
		if("Y".equalsIgnoreCase(recordDirtyData)){//记录脏数据
			String dirtyUrl = ParamUtil.getParamValue("DIRTY_DATA_URL");
			//删除之前记录的脏数据
			dirtyFileName = dirtyUrl + this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"_"+this.threadNumber;
			try {
				FileUtils.deleteFile(dirtyFileName);
			} catch (Exception e) {
				logger.error("删除记录脏数据文件失败!");
			}
		}
		
		
		String DB2Dirty = "N";//浙江农信测试这里是"ON";
		String DB2Dirty1 =  ParamUtil.getParamValue("DB2_DIRTY_HANDLE");
		if(DB2Dirty1!=null){
			DB2Dirty = DB2Dirty1;
		}
		
		try {
			
			for ( ; source_rs.next(); data_length++) {
				int index=-1;
				++sourceCount;
				if(pool.IS_POOL_STOP){
					break;
				}
				count = 1;
				String dirtyData = "";
				for (; count <= noOfColumns; ++count) {
					colDataType = rsmd.getColumnType(count);
					columnTypeName = rsmd.getColumnTypeName(count);
					columnName = rsmd.getColumnName(count);
					index = colNames.indexOf(columnName);
					
					if ((colDataType == 2) || (colDataType == 3)
							|| (colDataType == 4) || (colDataType == 5)
							|| (colDataType == -5) || (colDataType == -6)
							|| (colDataType == 7) || (colDataType == 6)
							|| (colDataType == -7) || (colDataType == 8)
							|| (colDataType == 100) || (colDataType == 101)
							) {
						lValue = source_rs.getBigDecimal(count);
						dirtyData += lValue+",";
						if (source_rs.wasNull()) {
							target_pst.setNull(count, -5);
						} else {
							if (lValue == null) {
								target_pst.setNull(count, -5);
							} else {
								try {
									if (index >= 0) {
										long tempLV = clReader[index]
												.encrypt(lValue
														.longValue());
										lValue = BigDecimal
												.valueOf(tempLV);
									}
									target_pst.setBigDecimal(count,lValue);
								} catch (Exception e) {
									if ("Y".equalsIgnoreCase(strHANDLE_DIRTY_DATA)) {
										target_pst.setNull(count, -5);
									} else {
										try {
											throw new Exception(
													e.toString());
										} catch (Exception e1) {
											// TODO Auto-generated catch block
											e1.printStackTrace();
										}
									}
								}
							}
						}
					
					}  else if ((colDataType == 93) || (colDataType == 91) || (colDataType == -101) || (colDataType == -102)){
						if(colDataType == 91 || colDataType == 93){
							Timestamp ob = source_rs.getTimestamp(count);
							dirtyData += ob+",";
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
							dirtyData += ob+",";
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
							dirtyData += ob+",";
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
							
					} else if((colDataType == 1111)){
						Object srcStrValueo = source_rs.getObject(count);
						dirtyData += srcStrValueo+",";
						if (source_rs.wasNull()) {
							target_pst.setObject(count, srcStrValueo);
						} else {
							if (srcStrValue == null) {
								target_pst.setObject(count, srcStrValueo);
							} else {
								if("DECFLOAT".equalsIgnoreCase(columnTypeName)){
									target_pst.setBigDecimal(count,(BigDecimal) srcStrValueo);
								}else{
									target_pst.setSQLXML(count, (SQLXML) srcStrValueo);	
								}
														
							}
						}
					}
					else {
						byte[] b;
						if ((colDataType == 12) || (colDataType == 1)
								|| (colDataType == -15)
								|| (colDataType == -16)
								|| (colDataType == -9)
								) {
							strValue = source_rs.getString(count);
							
							dirtyData += strValue+",";
							//System.out.println("strValue.getBytes(GBK).length==:"+strValue.getBytes("GBK").length);
							//System.out.println("strValue.getBytes(UTF-8).length==:"+strValue.getBytes("UTF-8").length);
							
							if (source_rs.wasNull()) {
								//if (b_mask_not_null && index >= 0) {
								//	target_pst.setString(count, " ");
								//} else {
									target_pst.setNull(count, colDataType);
								//}
							} else {
								
								if(this.sourceFileCharset.equalsIgnoreCase("ISO8859-1")){
									try {
										strValue = new String(strValue.getBytes("iso8859-1"),DB_CHARACTER);
									}catch(Exception e){
										e.printStackTrace();
										}
									}
								
								try {
									if (index >= 0) {
										srcStrValue = strValue;
									//	if ("".equals(strValue.trim())) {
									//		strValue = " ";
									//	} else {
										//	System.out.println(strValue);
											
											try{
												strValue = clReader[index]
																	.encrypt(strValue);
											}catch(Exception e){
												
												logger.error("字段名称:"+columnName+"|字段类型"+columnTypeName+"|内容:"+strValue+"|算法脱敏异常::"+e.getMessage());
												throw new Exception(e.toString());
											}
											
										//	System.out.println(strValue);
										}
									//	if (b_mask_not_null
									//			&& strValue.length() < 1) {
									//		strValue = " ";
									//	}
								//	}
									///添加测试打转数据.
									
									
								//	longVarcharTag=true;//有long varchar类型数据的不用批量提交。
									
									
									if(this.sourceFileCharset.equalsIgnoreCase("ISO8859-1") && this.targetFileCharset.equalsIgnoreCase("ISO8859-1") ){
										try {
											strValue = new String(strValue.getBytes(DB_CHARACTER),"iso8859-1");
										}catch(Exception e){
											e.printStackTrace();
											}
										}
									
									if("Y".equalsIgnoreCase(DB2Dirty)){
										if(colDataType == 1){//char型去掉右边的空格
											strValue = StringUtils.rtrim(strValue);
										}
										
										strValue = StringUtils.ascii(strValue);
										
									}
									
									
										target_pst.setString(count, strValue);
									
									//target_pst.setBytes(count, strValue.getBytes());
									
									//target_pst.setString(count, strValue);
								} catch (Exception e) {
									if ("Y".equalsIgnoreCase(strHANDLE_DIRTY_DATA)) {
										target_pst.setString(count, " ");
									} else {
										try {
											throw new Exception(
													e.toString());
										} catch (Exception e1) {
											// TODO Auto-generated catch block
											e1.printStackTrace();
										}
									}
								}
							}
							
						}else if (colDataType == -1) {///long varchar
							strValue = source_rs.getString(count);
							dirtyData += strValue+",";
							if (source_rs.wasNull()) {
								//System.out.println("source_rs.wasNull()!!!!");
								if (b_mask_not_null && index >= 0) {
									target_pst.setString(count, " ");
								} else {
									target_pst.setNull(count, 12);
								}
							}else{
								try {
									if (index >= 0) {
										srcStrValue = strValue;
										if ("".equals(strValue.trim())) {
											strValue = " ";
										} else {
											//System.out.println(strValue);
											strValue = clReader[index]
													.encrypt(strValue);
											//System.out.println(strValue);
										}
										if (b_mask_not_null
												&& strValue.length() < 1) {
											strValue = " ";
										}
									}
									
								//	longVarcharTag=true;//有long varchar类型数据的不用批量提交。
								//		target_pst.setString(count, strValue);
								} catch (Exception e) {
									if ("Y".equalsIgnoreCase(strHANDLE_DIRTY_DATA)) {
										target_pst.setString(count, " ");
									} else {
										try {
											throw new Exception(
													e.toString());
										} catch (Exception e1) {
											// TODO Auto-generated catch block
											e1.printStackTrace();
										}
									}
								}
								
							//	longVarcharTag=true;//有long varchar类型数据的不用批量提交。
							//	longVarcharTag=false;//有long varchar类型数据的不用批量提交。
								
									target_pst.setString(count, strValue);
							}
							
						}else if (colDataType == 2004) {
							blob = source_rs.getBlob(count);
							dirtyData += blob+",";
							if (source_rs.wasNull()) {
								target_pst.setNull(count, -4);
							} else {
								inputStrm = blob.getBinaryStream();
								target_pst.setBinaryStream(count, inputStrm,
										(int) blob.length());
							}
						} else if (colDataType == 2005) {
							clob = source_rs.getClob(count);
							dirtyData += clob+",";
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
								dirtyData += b+",";
								if (source_rs.wasNull())
									target_pst.setNull(count, -4);
								else
									target_pst.setBytes(count, b);
						} else if (colDataType == -3) {
							InputStream inputStream = source_rs
									.getBinaryStream(count);
							dirtyData += ",";
							if (source_rs.wasNull())
								target_pst.setNull(count, -4);
							else {
								try {
									target_pst.setBinaryStream(count, inputStream,
											inputStream.available());
								} catch (IOException e) {
									// TODO Auto-generated catch block
									e.printStackTrace();
									try {
										throw new Exception(e.toString());
									} catch (Exception e1) {
										e1.printStackTrace();
									}
								}
							}
						} else if (colDataType == -1) {
							
							//System.out.println("---------------1111111111111111111111111");
							isReader = source_rs.getAsciiStream(count);
							dirtyData += ",";
							if (source_rs.wasNull()) {
								target_pst.setNull(count, -1);
							} else {
								try {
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
								} catch (IOException e) {
									// TODO Auto-generated catch block
									e.printStackTrace();
									try {
										throw new Exception(e.toString());
									} catch (Exception e1) {
										e1.printStackTrace();
									}
								}
							}
							if (reader != null) {
								try {
									reader.close();
								} catch (IOException e) {
									// TODO Auto-generated catch block
									e.printStackTrace();
								}
							}
							reader = null;
						} else {
							strValue = source_rs.getString(count);
							dirtyData += strValue+",";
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
										try {
											strValue = clReader[index]
													.encrypt(strValue);
										} catch (Exception e) {
											e.printStackTrace();
											try {
												throw new Exception(e.toString());
											} catch (Exception e1) {
												e1.printStackTrace();
											}
										}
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

					try{
						try{
							dirtyDatas.add(dirtyData);
							target_pst.addBatch();	
						}catch(Exception e1){
							no_skip_dirty_data = false;
							
							retMessage = e1.getMessage();
							throw new RuntimeException("添加数据异常:"+retMessage);
						}/*catch(SQLException e){
							no_skip_dirty_data = false;
							
							
							retMessage = e.getNextException().getMessage();
							throw new RuntimeException("添加数据异常:"+retMessage);
						}*/
					    

						if (data_length == (submit_num * submit_batch)) {
							submit_batch++;
							target_pst.executeBatch();
							targetConn.commit();
							//清空脏数据集合
							dirtyDatas.clear();
							logger.info(tableName+"线程"+this.threadNumber+"提交"+submit_num+"成功!");
						}
						skip_dirty_data = true;
						
					}catch(SQLException e2){
						//e2.printStackTrace();
						sourceCount = sourceCount-submit_num;
						retMessage = e2.getNextException().getMessage();
						
						logFlag++;
						if(20>=logFlag){
							logger.error(tableName+"线程"+this.threadNumber+"异常:"+e2.getNextException());
							e2.getNextException().printStackTrace();
						}
						if("Y".equalsIgnoreCase(recordDirtyData) && null != dirtyDatas){
							//记录脏数据
							FileUtils.writeDirtyData(dirtyDatas, dirtyFileName);
						}
						Helper.insertTableErrorInf(task, tableTask,"", target_insert_sql, this.thread_sql, (int)submit_batch, "提交数据异常:"+e2.getMessage());
						no_skip_dirty_data =false;
						try {
							targetConn.rollback();
						} catch (SQLException e1) {
							Helper.insertTableErrorInf(task, tableTask,"", target_insert_sql, this.thread_sql, (int)submit_batch, "回滚事务异常:"+e1.getMessage());
							e1.printStackTrace();
						}
						/*if(!"Y".equalsIgnoreCase(tableTask.getSkipDirtyData())){	
							new SQLException("不能跳过脏数据:"+e2.getMessage());
						}*/
						
					}

			}
			
			
			try{
				
			    target_pst.executeBatch();
			    targetConn.commit();
			    //清空脏数据集合
				dirtyDatas.clear();
			    skip_dirty_data = true;
			    logger.info(tableName+"线程"+this.threadNumber+"提交"+(data_length%submit_num)+"成功!");	    
			}catch(SQLException e2){
				no_skip_dirty_data =false;
				if(submit_num==1){
					sourceCount = sourceCount-1;
				}else{
					sourceCount = sourceCount-(data_length%submit_num);
				}
				retMessage = e2.getNextException().getMessage();
				
				logFlag1++;
				if(20>=logFlag1){
					logger.error(tableName+"线程"+this.threadNumber+"异常:"+e2.getNextException());
					e2.getNextException().printStackTrace();
				}
				Helper.insertTableErrorInf(task, tableTask,"", target_insert_sql, this.thread_sql, (int)submit_batch, "提交数据异常:"+e2.getMessage());		
				try {
					targetConn.rollback();
				} catch (SQLException e1) {
					Helper.insertTableErrorInf(task, tableTask,"", target_insert_sql, this.thread_sql, (int)submit_batch, "回滚事务异常:"+e1.getMessage());
					e1.printStackTrace();
				}
				if(!"Y".equalsIgnoreCase(tableTask.getSkipDirtyData())){
					new SQLException("不能跳过脏数据:"+e2.getMessage());
				}else{
					if("Y".equalsIgnoreCase(recordDirtyData) && null != dirtyDatas){
						//记录脏数据
						FileUtils.writeDirtyData(dirtyDatas, dirtyFileName);
					}
				}
				
				examineSqlException(e2.getErrorCode(),task.getId(), this.pool);	
			}

			
		} catch (Exception e) {
			if("Y".equalsIgnoreCase(recordDirtyData) && null != dirtyDatas){
				//记录脏数据
				FileUtils.writeDirtyData(dirtyDatas, dirtyFileName);
			}
			logFlag2++;
			if(20>=logFlag2){
				
				logger.error(tableName+"线程"+this.threadNumber+"异常:"+e.getMessage());
				
				e.printStackTrace();
			}
            //4_2.执行完分页线程更新状态
			super.updateTablePagingStatus(tablePaging_id, 3);
			Helper.insertTableErrorInf(task, tableTask,"", target_insert_sql, this.thread_sql, (int)submit_batch, e.getMessage());
			try {
				targetConn.rollback();
			} catch (SQLException e1) {
				Helper.insertTableErrorInf(task, tableTask,"", target_insert_sql, this.thread_sql, (int)submit_batch, "回滚事务异常:"+e1.getMessage());
				e1.printStackTrace();
			}
		}finally {
			
			
			if("Y".equalsIgnoreCase(tableTask.getSkipDirtyData())){//跳过脏数据
				if(skip_dirty_data || 1 == data_length){   //true 有一个提交批次成功！！！skip_dirty_data =true  或是结果集为空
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
			super.superupdateTableTaskCount(this.tableTask.getTableId(),sourceCount);
			
			
            //线程结束后处理
			boolean onThreadFinished = super.onThreadFinished(tableTask,task,targetConn,sourceConn);
			logger.debug(onThreadFinished);
			
			//6.释放资源
			try {
				if (null != sourceConn && !sourceConn.isClosed()) {
					sourceConn.commit();
					sourceConn.close();
				}
				if (null != targetConn && !targetConn.isClosed()) {
					targetConn.commit();
					targetConn.close();
				}
				if(null != source_st){
					source_st.close();
				}
				if(null != source_rs){
					source_rs.close();
				}
				if(null != target_pst){
					target_pst.close();
				}
			} catch (SQLException e) {
				e.printStackTrace();
			}
		}
		logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.threadNumber+"结束!");
	}
	
	
}
