package com.as400.mask.local;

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
import com.core.utils.Helper;
import com.core.utils.RetMsg;
import com.core.utils.StringUtils;
import com.db2.utils.Db2Broker;
import com.zhhr.dao.TableColumnsTaskMapper;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.TableColumnsTask;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.SpringUtil;

/**
 * @author 
 *  oracle本地脱敏线程
 */
@SuppressWarnings({"unchecked","unused"})
public class AS400LocalThread extends DbToDbThread implements Runnable{
	Logger logger= Logger.getLogger(AS400LocalThread.class);

	private String tableName;//原表名
	private TableTask tableTask;
	private String thread_sql;//分页脱敏sql
	private String id;//分页表主键
	private String realPath;
	private String tableTmp;
	private Task task;
	private long threadNumber;
	private int logFlag;
	private SourceTargetDef sourceTargetDef;
	
	public AS400LocalThread(Task task,String tableName,
							TableTask tableTask,String thread_sql,String id,String realPath,String tableTmp,
							long threadNumber,SourceTargetDef sourceTargetDef){
		this.task=task;
		this.tableName=tableName;
		this.tableTask = tableTask;
		this.thread_sql=thread_sql;
		this.id=id;
		this.realPath=realPath;
		this.tableTmp=tableTmp;
		this.threadNumber = threadNumber;
		this.sourceTargetDef = sourceTargetDef;
	}
	
	public Connection getDbConnection(String sourceTargetId) {
		As400Broker ob = new As400Broker();
		Connection conn = ob.getAs400ConnById(sourceTargetId);
		return conn;
	}
	
	public void run() {
		//System.out.println("====in AS400LocalThread run=========AS400=RUN=1=====");
		   logger.info("AS400本地脱敏["+tableName+"]线程"+this.threadNumber+"启动!执行sql=:"+this.thread_sql);
//		   System.out.println("AS400本地脱敏["+tableName+"]线程"+this.threadNumber+"启动!执行sql=:"+this.thread_sql);
		
		   boolean no_skip_dirty_data = true; //不过过脏数据
		   boolean skip_dirty_data = false; //跳过脏数据
		   
	        //1.获取连接,定义变量,提取本次执行的前提条件
			Connection sourceConn = getDbConnection(this.tableTask.getSourceId());
			Statement source_st = null;
			PreparedStatement target_pst = null;
			ResultSet source_rs = null;
			ResultSetMetaData rsmd = null;
			int noOfColumns=0;
			int columnSize=0;
			try {
				source_st = sourceConn.createStatement();
			//	logger.info(tableName+"==线程"+this.threadNumber+"||Query=start");
			//	System.out.println("====0==========AS400=RUN=1=====");
				source_rs = source_st.executeQuery(this.thread_sql);
			//	logger.info(tableName+"==线程"+this.threadNumber+"||Query=end");
			//	System.out.println("====1==========AS400=RUN=2=====");
				rsmd = source_rs.getMetaData();
				noOfColumns = rsmd.getColumnCount();
//				logger.info("====noOfColumns======"+noOfColumns);
			//	logger.info(tableName+"==线程"+this.threadNumber+"=noOfColumns=:"+noOfColumns);
				//System.out.println(tableName+"==线程"+this.threadNumber+"=noOfColumns=:"+noOfColumns);
				
			} catch (SQLException e2) {
				e2.printStackTrace();
				logger.error(tableName+"==线程"+this.threadNumber+">>>>>源>>>>>>前提条件出错:"+e2.getMessage());
				super.updateTablePagingStatus(id, 3);
				Helper.insertTableErrorInf(task, tableTask, tableTmp, "", thread_sql, 0, "前提条件出错:"+e2.getMessage());
				return;
			}
			
			String interfaceUrl = this.realPath+"/WEB-INF/classes/beans/";//set算法接口的路径
			String LOG_FILE_PATH =  ParamUtil.getParamValue("LOG_FILE_PATH");
			String as400Dirty = "ON";//浙江农信测试这里是"ON";
			String as400Dirty1 =  ParamUtil.getParamValue("AS400_DIRTY_HANDLE");
			if(as400Dirty1!=null){
				as400Dirty = as400Dirty1;
			}
//			logger.info("====2==========AS400=RUN======");
//			System.out.println("====2==========AS400=RUN======");
			//3.脱敏执行
			TableColumnsTaskMapper tctm = (TableColumnsTaskMapper) SpringUtil.getBean("tableColumnsTaskMapper");
			
			//获取所有的脱敏列
			MaskingInfo maskingInfo = null;
			Helper helper = new Helper();
			try {
				maskingInfo = helper.getRuleAssigns(LOG_FILE_PATH,interfaceUrl,tableTask.getTableId());
//				logger.info("====3==========AS400=RUN=3=====");
				//System.out.println("====3==========AS400=RUN=3=====");
			} catch (IOException e) {
				e.printStackTrace();
				RetMsg retMsg = new RetMsg();
				retMsg.setRetCode("9972");
				retMsg.setRetMessage("获取算法信息异常:"+e.getMessage());
				super.updateTablePagingStatus(id, 3);
				Helper.insertTableErrorInf(task, tableTask, tableTmp, "", thread_sql, 0, "获取算法信息异常:"+e.getMessage());
				return;
			}
			List colNames = (List)maskingInfo.getMaskCols();
			
			//获取所有的算法
			JavaClassReaderInterface[] clReader= (JavaClassReaderInterface[])maskingInfo.getClReaders();
			
			List<TableColumnsTask> list = tctm.getTableColumnsTaskListByTableId(tableTask.getTableId());
			
			String target_insert_sql = super.getLocalPretreatSql(this.tableName, list);
//			logger.info("====4==========AS400=RUN=4=====");
		//	System.out.println("====4==========AS400=RUN=4=====");
			try {
				target_pst= sourceConn.prepareStatement(target_insert_sql);
				//sourceConn.setAutoCommit(false);
//				logger.info("====5==========AS400=RUN=5=====");
			//	System.out.println("====5==========AS400=RUN=5=====");
			} catch (SQLException e2) {
				e2.printStackTrace();
				logger.error(tableName+"==线程"+this.threadNumber+">>>>>目标>>>>>>前提条件出错:"+e2.getMessage());
				super.updateTablePagingStatus(id, 3);
				Helper.insertTableErrorInf(task, tableTask, tableTmp, target_insert_sql, thread_sql, 0, "前提条件出错:"+e2.getMessage());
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
			//String srcStrValue = " ";
			
		//	boolean b_mask_not_null = true;//脱敏的字段不能为空！
			String strHANDLE_DIRTY_DATA = this.tableTask.getSkipDirtyData();
//			logger.info("====strHANDLE_DIRTY_DATA======"+strHANDLE_DIRTY_DATA);
		//	System.out.println("====strHANDLE_DIRTY_DATA======"+strHANDLE_DIRTY_DATA);
			boolean longvarcharFlag=false;
			/*if ("Y".equalsIgnoreCase(this.mask_value_not_null)) {
				b_mask_not_null = true;
			}*/
			long sourceCount = 0L;
			try {
				long data_length = 0L; 
				data:
				while(null!=source_rs && source_rs.next()){
					int index=-1;
					data_length++;
					count = 1;
				//	if(0==sourceCount){
						
//						logger.info("====6=====in=while=====AS400=RUN=6=====");
					//	System.out.println("====6=====in=while=====AS400=RUN=6=====");
				//	}
					++sourceCount;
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
								|| (colDataType == 100) || (colDataType == 101)) {//数字类型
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
						
						} else if ((colDataType == 93) || (colDataType == 91)) {//日期类型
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
						} else {//其他类型
							byte[] b;
							if ((colDataType == 12) || (colDataType == 1)
									|| (colDataType == -15)
									|| (colDataType == -16)
									|| (colDataType == -9)
									) {//字符串类型
								strValue = source_rs.getString(count);
								
								//System.out.println("strValue.getBytes(GBK).length==:"+strValue.getBytes("GBK").length);
								//System.out.println("strValue.getBytes(UTF-8).length==:"+strValue.getBytes("UTF-8").length);
								
								if (source_rs.wasNull()) {
										target_pst.setNull(count, colDataType);
								} else {
									String oldValue = strValue;
									try {
										
										
										boolean MMIDCARD22 = false;
										
										if (index >= 0) {
												strValue = clReader[index].encrypt(strValue);
												
												if(clReader[index].getClass().getName().equals("MMIDCARD22")){
													MMIDCARD22 = true;
												}	
												
										}
										///添加测试打转数据.
										//strValue = new String(strValue.getBytes(this.sourceTargetDef.getFileCharset()));
										if(colDataType == 1){
											strValue = StringUtils.rtrim(strValue);
										}

										if("ON".equals(as400Dirty)){
											//  strValue = new String(strValue.getBytes("x-IBM935"), "x-IBM935");
											//strValue = StringUtils.ascii(strValue);  //剔除内容中非法字符
											
											if(MMIDCARD22){
											//	System.out.println("MMIDCARD22====");
											//	strValue = StringUtils.subString(strValue,columnSize);
											}else{
												strValue = StringUtils.interceptStr(strValue,columnSize);//按x-IBM935字符集截取
												if(strValue.getBytes("x-IBM935").length > columnSize){//如果还超长直接扔掉
													logger.error("字段["+columnName+"]超长内容:oldValue=:"+oldValue+">长度为:"
															+oldValue.getBytes("x-IBM935").length+
															"|newValue="+strValue+">长度为:"+strValue.getBytes("x-IBM935").length+"跳过!");
													data_length = data_length-1;
													sourceCount = sourceCount-1;
													continue data;
												}
											}
											
											
											
										}
											target_pst.setString(count, strValue);
									} catch (Exception e) {
										if ("Y".equalsIgnoreCase(strHANDLE_DIRTY_DATA)) {
											target_pst.setString(count, strValue);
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
											throw new Exception(e.toString());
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
							
							
						/*	else if (colDataType == -1) {
								

								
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
							
							} */
							
							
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
							if(longvarcharFlag){
								
								try{
									target_pst.execute();
								}catch(SQLException e3){
									if(20>=logFlag){
										e3.printStackTrace();
										e3.getNextException().printStackTrace();;
										logger.error(tableName+"==线程"+this.threadNumber+">>>>>单条提交数据异常:"+e3.getMessage());
										//Helper.insertTableErrorInf(task, tableTask, tableTmp, target_insert_sql, thread_sql, (int)submit_batch, "批量提交数据出错:"+e2.getMessage());
									}
								}
								
								//sourceConn.commit();
							}else{
								try{
									target_pst.addBatch();
								}catch(SQLException e3){
									if(20>=logFlag){
										e3.printStackTrace();
										e3.getNextException().printStackTrace();
										logger.error(tableName+"==线程"+this.threadNumber+">>>>>批量添加数据异常:"+e3.getMessage());
										//Helper.insertTableErrorInf(task, tableTask, tableTmp, target_insert_sql, thread_sql, (int)submit_batch, "批量提交数据出错:"+e2.getMessage());
									}
								}
							}
							longvarcharFlag=false;

							if (data_length == (submit_num * submit_batch)) {
								submit_batch++;
								
								
								target_pst.executeBatch();
								//sourceConn.commit();
								logger.info(tableName+"线程"+this.threadNumber+"提交"+submit_num+"成功!");
							}
							skip_dirty_data = true;
							
						}catch(SQLException e2){
							
							logFlag++;
							if(longvarcharFlag){
								sourceCount = sourceCount-1;
							}else{
								sourceCount = sourceCount-submit_num;	
							}
							
							if(20>=logFlag){
								e2.printStackTrace();
								logger.error(tableName+"==线程"+this.threadNumber+">>>>>批量提交数据异常:"+e2.getMessage());
								e2.getNextException().printStackTrace();
								logger.error(tableName+"==线程"+this.threadNumber+">>>>>批量提交数据异常-_-具体异常:"+e2.getNextException().getMessage());
								Helper.insertTableErrorInf(task, tableTask, tableTmp, target_insert_sql, thread_sql, (int)submit_batch, "批量提交数据出错:"+e2.getMessage());
							}
							
//							e2.getNextException().printStackTrace();				
							no_skip_dirty_data =false;
							
							/*try {
								sourceConn.rollback();
							} catch (SQLException e1) {
								e1.printStackTrace();
								Helper.insertTableErrorInf(task, tableTask, tableTmp, target_insert_sql, thread_sql, (int)submit_batch, "数据回滚出错:"+e1.getMessage());
							}*/
							/*if(!"Y".equalsIgnoreCase(tableTask.getSkipDirtyData())){	
								new SQLException("不能跳过脏数据:"+e2.getMessage());
							}*/
							
						}

				}
				
				try{
					
					if(data_length%submit_num>=1){
//						    target_pst.addBatch();
						    target_pst.executeBatch();
						    //sourceConn.commit();
						    skip_dirty_data = true;
					logger.info(tableName+"线程"+this.threadNumber+"提交"+(data_length%submit_num)+"成功!");	    
						    
					}
				    
				}catch(SQLException e2){
					logFlag++;
					sourceCount = sourceCount-(data_length%submit_num);
					if(20>=logFlag){
						e2.printStackTrace();
						
					//	e2.printStackTrace();
						logger.error(tableName+"==线程"+this.threadNumber+">>>>>批量提交数据异常:"+e2.getMessage());
						e2.getNextException().printStackTrace();
						logger.error(tableName+"==线程"+this.threadNumber+">>>>>批量提交数据异常-_-具体异常:"+e2.getNextException().getMessage());
						
						no_skip_dirty_data =false;
//						e2.getNextException().printStackTrace();		
						Helper.insertTableErrorInf(task, tableTask, tableTmp, target_insert_sql, thread_sql, (int)submit_batch, "批量提交数据出错:"+e2.getMessage());
						/*try {
							sourceConn.rollback();
						} catch (SQLException e1) {
							e1.printStackTrace();
							Helper.insertTableErrorInf(task, tableTask, tableTmp, target_insert_sql, thread_sql, (int)submit_batch, "回滚数据出错:"+e1.getMessage());
						}*/
					}
					
					/*if(!"Y".equalsIgnoreCase(tableTask.getSkipDirtyData())){
						new SQLException("不能跳过脏数据:"+e2.getMessage());
					}*/
					
					
				}

					if(!no_skip_dirty_data ){  //false   //有一个提交批次失败！！！pulled_data_flag =false
						//4_1.执行完分页线程更新状态 状态：1执行中；2成功；3失败；
						super.updateTablePagingStatus(this.id, 3);
					}else{  //true
						//4_1.执行完分页线程更新状态 状态：1执行中；2成功；3失败；
						super.updateTablePagingStatus(this.id, 2);
					}
					

			}catch (SQLException e) {
				logFlag++;
				if(20>=logFlag){
					e.printStackTrace();
					e.getNextException().printStackTrace();
					logger.error(tableName+"==线程"+this.threadNumber+">>>>>最终异常:"+e.getMessage());
					Helper.insertTableErrorInf(task, tableTask, tableTmp, target_insert_sql, thread_sql, (int)submit_batch, e.getMessage());
				}
				
				//4_2.执行完分页线程更新状态
				super.updateTablePagingStatus(this.id, 3);
				
				/*try {
					sourceConn.rollback();
				} catch (SQLException e1) {
					e1.printStackTrace();
					Helper.insertTableErrorInf(task, tableTask, tableTmp, target_insert_sql, thread_sql, (int)submit_batch, "事务回滚出错:"+e1.getMessage());
				}*/
//				e.printStackTrace();
			} catch (Exception e) {
				logFlag++;
				if(20>=logFlag){
					e.printStackTrace();
					logger.error(tableName+"==线程"+this.threadNumber+">>>>>最终异常:"+e.getMessage());
					Helper.insertTableErrorInf(task, tableTask, tableTmp, target_insert_sql, thread_sql, (int)submit_batch, e.getMessage());
				}
				
				//4_2.执行完分页线程更新状态
				super.updateTablePagingStatus(this.id, 3);
				
				/*try {
					sourceConn.rollback();
				} catch (SQLException e1) {
					e1.printStackTrace();
					Helper.insertTableErrorInf(task, tableTask, tableTmp, target_insert_sql, thread_sql, (int)submit_batch, "事务回滚出错:"+e1.getMessage());
				}*/
//				e.printStackTrace();
			} finally {
	            //线程结束后处理
				super.superupdateTableTaskCount(this.tableTask.getTableId(),sourceCount);
				boolean onThreadFinished = super.onLocalThreadFinished(task,tableTask,tableTmp,sourceConn,tableName);
				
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
					} catch (SQLException e) {
						e.printStackTrace();
					}
					target_pst = null;
				}
				
				//6.释放资源
				try {
					if (null != sourceConn && !sourceConn.isClosed()) {
						// sourceConn.commit();
						sourceConn.close();
					}
				} catch (SQLException e) {
					e.printStackTrace();
				}
				
				
				logger.info("AS400本地脱敏["+tableName+"]线程"+this.threadNumber+"结束!");
			}

	}


	//快速排序算法
public static void quickSort(int[] arr, int low, int high) {
		int i, j, temp, t;
		if (low > high) {
			return;
		}
		i = low;
		j = high;
		// temp就是基准位
		temp = arr[low];

		while (i < j) {
			// 先看右边，依次往左递减
			while (temp <= arr[j] && i < j) {
				j--;
			}
			// 再看左边，依次往右递增
			while (temp >= arr[i] && i < j) {
				i++;
			}
			// 如果满足条件则交换
			if (i < j) {
				t = arr[j];
				arr[j] = arr[i];
				arr[i] = t;
			}

		}
		// 最后将基准为与i和j相等位置的数字交换
		arr[low] = arr[i];
		arr[i] = temp;
		// 递归调用左半数组
		quickSort(arr, low, j - 1);
		// 递归调用右半数组
		quickSort(arr, j + 1, high);
	}




	public static void main(String[] arg){
//定义数组
		int[] arr = { 72, 6, 57, 88, 60, 42, 83, 73, 48, 85 };
		quickSort(arr,2, 5);

		
		
	}
	
	

}
