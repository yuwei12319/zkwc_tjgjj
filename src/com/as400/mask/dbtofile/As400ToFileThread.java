package com.as400.mask.dbtofile;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStreamWriter;
import java.io.Reader;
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
import org.apache.log4j.Logger;
import beans.JavaClassReaderInterface;
import com.as400.utils.As400Broker;
import com.core.mask.DbtoFileThread;
import com.core.pool.ThreadPool;
import com.core.scan.MaskingInfo;
import com.core.utils.FileUtils;
import com.core.utils.Helper;
import com.core.utils.RetMsg;
import com.core.utils.StringUtils;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.util.ParamUtil;

public class As400ToFileThread extends DbtoFileThread implements Runnable {

	Logger logger = Logger.getLogger(As400ToFileThread.class);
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
	String fileCharacter=null;
	
	int pagingNumber=0;
	int logFlag=0;
	File file;
	String delimiter = null;//分隔字符
	List<String> writeToDiskList = new ArrayList<String>();
	
	public As400ToFileThread(int pagingNumber,ThreadPool pool,Task task,TableTask tableTask, String sourceId,
			String sourceOwner, String sourceTable, String targetId,
			String targetOwner, String targetTable, String thread_sql,String tablePaging_id,boolean isTaskRun,
			String realPath,String fileCharacter,File file,String delimiter) {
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
		this.fileCharacter=fileCharacter;
		this.file = file;
		this.delimiter = FileUtils.getFileSeparator(delimiter);
	}

	public Connection getDbConnection(String sourceTargetId) {
		As400Broker ob = new As400Broker();
		Connection conn = ob.getAs400ConnById(sourceTargetId);
		return conn;
	}

	@SuppressWarnings("unused")
	public void run() {
	   logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"启动!执行sql=:"+this.thread_sql);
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
			logger.error(">>>>>>>>>>>>>前提条件出错:"+e2.getMessage());
			super.updateTablePagingStatus(tablePaging_id, 3);
			Helper.insertTableErrorInf(task, tableTask, "", "", thread_sql, 0, "前提条件出错:"+e2.getMessage());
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
		String fileSeparator000 = new String(new char[] { 0x00 });//^@乱码导致文件导入不进去。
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
			super.updateTablePagingStatus(tablePaging_id, 3);
			Helper.insertTableErrorInf(task, tableTask, "", "", thread_sql, 0, "获取算法信息异常:"+e.getMessage());
			super.updateTableTaskRetMessage(this.tableTask.getTableId(), StringUtils.getRetMessage(e.getMessage(),300));
			return;
		}
		List<?> colNames = (List<?>)maskingInfo.getMaskCols();
		JavaClassReaderInterface[] clReader= (JavaClassReaderInterface[])maskingInfo.getClReaders();
		
		long submit_num = tableTask.getSubmitNumber(); // 批量提交数.
		long submit_batch = 1; // 提交批次
		long sourceCount = 0L;
		String retMessage = "";//返回信息
		try {
			long data_length = 0L;
			int noOfColumns = rsmd.getColumnCount();//列的数量
			String column ="";
			int dataType=0;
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
							|| (dataType == 100) || (dataType == 101)) {    //数字类型
						BigDecimal lValue = source_rs.getBigDecimal(count);
						if (source_rs.wasNull()) {
							maskedString += delimiter;
						} else {
							if (lValue == null) {
								maskedString += delimiter;
							} else {
								try {
									if (index >= 0) {
										
										try{
											long tempLV = clReader[index]
																	.encrypt(lValue
																			.longValue());
															lValue = BigDecimal
																	.valueOf(tempLV);
										}catch(Exception e1){
											lValue = new BigDecimal("0");
											logger.error("lValue=:"+lValue+"转换异常！设置成0！");
										}
										
										
									}
									maskedString += lValue+delimiter;
								} catch (Exception e) {
									try {
										throw new Exception(
												e.toString());
									} catch (Exception e1) {
										e1.printStackTrace();
									}
								}
							}
						}
					
					} else if ((dataType == 93) || (dataType == 91)) {  //91  date
						if(dataType == 93){
							Object ob = source_rs.getObject(count);
							try {
								if (ob == null) {
									maskedString += delimiter;
								}else{
									if (index >= 0) {
										Timestamp _ts_value = new Timestamp(clReader[index].encrypt((Date)source_rs.getDate(count)).getTime());
										maskedString += _ts_value+delimiter;
									}else{
										maskedString += ob.toString()+delimiter;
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
							if (source_rs.wasNull()) {
								maskedString += (new Date(1)).toString()+delimiter;
							}else if(null == dateValue){
								maskedString += (new Date(1)).toString()+delimiter;
							} else {
								if (index >= 0) {
									String strValue = dateValue.toString();
									if ("".equals(strValue.trim())) {
										maskedString += delimiter;
									} else {
										try {
											dateValue = clReader[index]
											                     .encrypt(dateValue);
											
											maskedString += dateValue.toString()+delimiter;
										} catch (Exception e) {
											e.printStackTrace();
											try {
												throw new Exception(e.toString());
											} catch (Exception e1) {
												e1.printStackTrace();
											}
										}
									}
								}else{
									maskedString += dateValue.toString()+delimiter;
								}
							}
						}
					} else {
						byte[] b;
						if ((dataType == 12) || (dataType == 1)
								|| (dataType == -15)
								|| (dataType == -16)
								|| (dataType == -9)
								) {
							String strValue = "";
							try{
							//	String aa = "".split("")[3];
								strValue= source_rs.getString(count);
							}catch(Exception e){
								logger.error(this.sourceOwner+this.sourceTable+"|column=:"+column+"|dataType=:"+dataType+"异常信息："+e.getMessage());
								strValue= " ";
							}

							if (source_rs.wasNull()) {
								maskedString += delimiter;
							} else {
								if(delimiter.equals(",")){
									strValue = strValue.replace(",",";");
								}
								
								try {
								//	strValue =strValue.trim();
									strValue = StringUtils.rtrim(strValue);
									if (index >= 0) {
										if ("".equals(strValue.trim())) {
											maskedString +="\" \""+delimiter;
										} else {
											
											strValue = clReader[index]
													.encrypt(strValue);
											maskedString +="\"" + strValue + "\"" +delimiter;
										//	maskedString +=strValue + delimiter;
										}
									}else{
										maskedString += "\"" + strValue + "\"" +delimiter;
									//	maskedString +=  strValue + delimiter;
									}
								} catch (Exception e) {
										try {
											throw new Exception(
													e.toString());
										} catch (Exception e1) {
											e1.printStackTrace();
											maskedString += "\"0\"" +delimiter;
										}
								}
							}
							
						}else if (dataType == -1) {
							String strValue = source_rs.getString(count);
							if (source_rs.wasNull()) {
								maskedString += delimiter;
							}else{
								//strValue =strValue.trim();
								strValue = StringUtils.rtrim(strValue);
								try {
									if (index >= 0) {
										if ("".equals(strValue.trim())) {
											maskedString += "\" \""+delimiter;
										} else {
											strValue = clReader[index]
													.encrypt(strValue);
											//maskedString += strValue+delimiter;
											
											maskedString += "\"" + strValue + "\"" +delimiter;
										}
									}else{
										//maskedString += strValue+delimiter;
										maskedString += "\"" + strValue + "\"" +delimiter;
									}
								} catch (Exception e) {
										try {
											throw new Exception(
													e.toString());
										} catch (Exception e1) {
											// TODO Auto-generated catch block
											e1.printStackTrace();
											maskedString += "\"0\"" +delimiter;
										}
								}
							}
							
						}else if (dataType == 2004) {
							Blob blob = source_rs.getBlob(count);
							if (source_rs.wasNull()) {
								maskedString += delimiter;
							} else {
								String t="";
								try {
									t = new String(blob.getBytes(1L, (int) blob.length()),"utf-8");
								} catch (UnsupportedEncodingException e) {
									e.printStackTrace();
									try {
										throw new Exception(e.toString());
									} catch (Exception e1) {
										e1.printStackTrace();
									}
								}
								maskedString += t+delimiter;
							}
						} else if (dataType == 2005) {
							Clob clob = source_rs.getClob(count);
							if (source_rs.wasNull()) {
								maskedString += delimiter;
							} else {
								maskedString += getStringByClob(clob)+delimiter;
							}
						} else if ((dataType == -4)
								|| (dataType == -2)) {
								b = source_rs.getBytes(count);
								if (source_rs.wasNull())
									maskedString += delimiter;
								else
									maskedString += b+delimiter;
						} else if (dataType == -3) {
							InputStream inputStream = source_rs
									.getBinaryStream(count);
							if(null!=inputStream){
								maskedString += "" +delimiter;
							}else{
								maskedString += delimiter;
							}
						} else if (dataType == -1) {
							InputStream isReader = source_rs.getAsciiStream(count);
							if (source_rs.wasNull()) {
								maskedString += delimiter;
							} else {
								maskedString += ""+delimiter;
							}
						} else if (dataType == 1111) {
							b = source_rs.getBytes(count);
							if (source_rs.wasNull())
								maskedString += delimiter;
							else
								maskedString += b+delimiter;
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
											maskedString += strValue+delimiter;
										} catch (Exception e) {
											e.printStackTrace();
											try {
												throw new Exception(e.toString());
											} catch (Exception e1) {
												e1.printStackTrace();
											}
										}
									}
								}else{
									maskedString += strValue+delimiter;
								}
							}
						}
					}
				
				}
				maskedString = maskedString.replace("\n", "").replace("\r", "");
			//	maskedString =  StringUtils.ascii(maskedString);//非 ascii1-127位和中文替换掉.
				//结果集中一行数据拼接的字符串添加到数组
				maskedString = maskedString.substring(0, maskedString.lastIndexOf(delimiter));
				maskedString = maskedString.replace(fileSeparator000, "@");//替换掉特殊字符000  ^@
				//bw.write(line_buffer.toString().replace(fileSeparator000, ""));
				writeToDiskList.add(maskedString);
				maskedString = null;
				//submit_num = 100;
				if (data_length == (submit_num * submit_batch)) {
					submit_batch++;
					writeStringListToDesk(writeToDiskList,fileCharacter,this.file);
					writeToDiskList.clear();
				}

			}
			if(writeToDiskList.size()>0&&writeToDiskList.size()<submit_num){
				writeStringListToDesk(writeToDiskList,fileCharacter,this.file);
				writeToDiskList.clear();
				writeToDiskList = null;
			}
			
			super.updateTablePagingStatus(tablePaging_id, 2);
		} catch (SQLException e) {
			retMessage = e.getMessage();
			logFlag++;
			if(20>=logFlag){
				e.printStackTrace();
				logger.error(this.targetOwner+this.targetTable+e.getMessage());
			}
            //4_2.执行完分页线程更新状态
			super.updateTablePagingStatus(tablePaging_id, 3);
			Helper.insertTableErrorInf(task, tableTask, "", "", thread_sql, (int)submit_batch,e.getMessage());
		} finally {
            //线程结束后处理
			logger.info(tableTask.getTableName()+":分页"+pagingNumber+" 执行完成!");
			super.superupdateTableTaskCount(this.tableTask.getTableId(),sourceCount);
			boolean onThreadFinished = super.onThreadFinished(tableTask, task, sourceConn);
			logger.debug(onThreadFinished);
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
	 * 根据字符串的数组和字符集，写入文件的对象
	 * 向指定文件写数据
	 */
	public boolean writeStringListToDesk(List<String> list,String characterSet,File file){
		
		boolean isSuccess = false;

		FileOutputStream fos = null;
		OutputStreamWriter osw = null;
		BufferedWriter bw = null;
		try {
			fos = new FileOutputStream(file.getAbsolutePath(),true);
			osw = new OutputStreamWriter(fos,characterSet);
			bw = new BufferedWriter(osw);
			for(int i =0;i<list.size();i++){
				bw.write(list.get(i)+"\n");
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
}
