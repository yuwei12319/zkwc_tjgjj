package com.oracle.mask.oraclelocal;

import java.io.IOException;
import java.io.InputStream;
import java.io.StringReader;
import java.math.BigDecimal;
import java.sql.Blob;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.TimeZone;

import org.apache.log4j.Logger;

import beans.JavaClassReaderInterface;

import com.core.mask.DbToDbThread;
import com.core.mask.TableTaskManager;
import com.core.scan.MaskingInfo;
import com.core.utils.Helper;
import com.core.utils.RetMsg;
import com.oracle.utils.OracleBroker;
import com.oracle.utils.OracleHelper;
import com.zhhr.dao.TableColumnsTaskMapper;
import com.zhhr.dao.TablePagingMapper;
import com.zhhr.dao.TableTaskMapper;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.SpringUtil;

/**
 * @author 
 *  oracle本地脱敏线程
 */
@SuppressWarnings("unchecked")
public class OracleLocalUpdateThread extends DbToDbThread implements Runnable{
	Logger logger= Logger.getLogger(OracleLocalUpdateThread.class);

	private String tableName;//原表名
	private TableTask tableTask;
	private String thread_sql;//分页脱敏sql
	private String id;//分页表主键
	private String realPath;
	private String tableTmp;
	private Task task;
	private long threadNumber;
	private int logFlag;
	private String databasecharacter;
	public OracleLocalUpdateThread(Task task,String tableName,
							TableTask tableTask,String thread_sql,String id,String realPath,String tableTmp,long threadNumber,String databasecharacter){
		this.task=task;
		this.tableName=tableName;
		this.tableTask = tableTask;
		this.thread_sql=thread_sql;
		this.id=id;
		this.realPath=realPath;
		this.tableTmp=tableTmp;
		this.threadNumber = threadNumber;
		this.databasecharacter=databasecharacter;
	}
	
	public Connection getDbConnection(String sourceTargetId) {
		OracleBroker ob = new OracleBroker();
		Connection oracleConnById = ob.getOracleConnById(sourceTargetId);
		return oracleConnById;
	}
	
	@SuppressWarnings("unused")
	public void run() {
		   //更新为执行中
		   super.updateTablePagingStatus(id, 1);
		   super.updateTableTaskStatus(this.tableTask.getTableId(), 8, 3);
		   logger.info("Oracle本地脱敏["+tableName+"]线程"+this.threadNumber+"启动!执行sql=:"+this.thread_sql);
		
		   boolean no_skip_dirty_data = true; //不过过脏数据
		   boolean skip_dirty_data = false; //跳过脏数据

	        //1.获取连接,定义变量,提取本次执行的前提条件
			Connection sourceConn = getDbConnection(this.tableTask.getSourceId());
			
			Connection targetConn = getDbConnection(this.tableTask.getSourceId());
			//Connection targetConn = sourceConn;
			
			Statement source_st = null;
			PreparedStatement target_pst = null;
			ResultSet source_rs = null;
			ResultSetMetaData rsmd = null;
			int noOfColumns=0;
			
			
			String interfaceUrl = this.realPath+"/WEB-INF/classes/beans/";//set算法接口的路径
			String LOG_FILE_PATH =  ParamUtil.getParamValue("LOG_FILE_PATH");
			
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
				super.updateTablePagingStatus(id, 3);
				Helper.insertTableErrorInf(task, tableTask,"", "", this.thread_sql, 0, "获取算法信息异常:"+e.getMessage());
				return;
			}
			List colNames = (List)maskingInfo.getMaskCols();
			
			String selectSql = getRidSelectSql(colNames);
			
			try {
				source_st = sourceConn.createStatement();
				
				//System.out.println(">{}>selectSql==:"+selectSql);
				
				source_rs = source_st.executeQuery(selectSql);
				
				rsmd = source_rs.getMetaData();
				noOfColumns = rsmd.getColumnCount();
				
			} catch (SQLException e2) {
				logger.error("Oracle本地脱敏["+tableName+"]线程"+this.threadNumber+"前提条件出错::"+e2.getMessage());
				super.updateTablePagingStatus(id, 3);
				Helper.insertTableErrorInf(task, tableTask,"", "", this.thread_sql, 0, "获取前提条件异常:"+e2.getMessage());
				return;
			}
			//获取所有的算法
			JavaClassReaderInterface[] clReader= (JavaClassReaderInterface[])maskingInfo.getClReaders();
			
			String target_insert_sql = getRidUpdateSql(colNames);
			logger.info("Oracle本地脱敏["+tableName+"]线程"+this.threadNumber+":update_sql=:"+target_insert_sql);
			try {
				target_pst= targetConn.prepareStatement(target_insert_sql);
				targetConn.setAutoCommit(false);
			} catch (SQLException e2) {
				logger.error("Oracle本地脱敏["+tableName+"]线程"+this.threadNumber+"前提条件出错::"+e2.getMessage());
				Helper.insertTableErrorInf(task, tableTask,"", target_insert_sql, this.thread_sql, 0, "预处理sql异常:"+e2.getMessage());
				super.updateTablePagingStatus(id, 3);
				return;
			}
			long submit_num = tableTask.getSubmitNumber(); // 批量提交数
			long submit_batch = 1; // 提交批次
			int colDataType = 0;
			String columnName = null;
			String retMessage = "";// 返回信息
			long sourceCount = 0L,targetCount = 0L;
			
			try {
				long data_length = 1L;
				String column = "";
				for (; source_rs.next(); data_length++) {//循环数据
					++sourceCount;
					++targetCount;
					int index = -1;
					for (int count = 1; count <= noOfColumns; count++) {//循环列
						column = rsmd.getColumnName(count);//字段名
						int dataType = rsmd.getColumnType(count);//字段类型
						index = colNames.indexOf(column);
						try {
							if ((dataType == 2) || (dataType == 3) || 
								(dataType == 4) || (dataType == 5) || 
								(dataType == -5) || (dataType == -6) || 
								(dataType == 7) || (dataType == 6) || 
								(dataType == -7) || (dataType == 8) || 
								(dataType == 100) || (dataType == 101)) {
								BigDecimal tempLV = source_rs.getBigDecimal(count);
								if (tempLV == null) {
									target_pst.setNull(count, -5);
								} else {
									if (index >= 0) {
										String temp = clReader[index].encrypt(tempLV.toString());
										tempLV = new BigDecimal(temp);
									}
									target_pst.setBigDecimal(count, tempLV);
								}
							} else if ((dataType == 93) || (dataType == 91) || (dataType == -101) || (dataType == -102)) {
								if (dataType == 93) {//Timestamp类型
									Object ob = source_rs.getTimestamp(count);
									if (ob == null) {
										target_pst.setNull(count, 93);
									} else {
										if (index >= 0) {
											Timestamp _ts_value = new Timestamp(clReader[index].encrypt((java.sql.Date) source_rs.getDate(count)).getTime());
											target_pst.setTimestamp(count,_ts_value);
										} else {
											target_pst.setObject(count, ob);
										}
									}
								} else if (dataType == 91) {//Date类型
									java.sql.Date dateValue = source_rs.getDate(count);
									if (source_rs.wasNull()) {
										target_pst.setNull(count, 91);
									} else {
										if (index >= 0) {
											try {
												dateValue = clReader[index].encrypt(dateValue);
											} catch (Exception e) {
												e.printStackTrace();
											}
										}
										target_pst.setDate(count, dateValue);
									}
								} else if (dataType == -101) {//国际时区
									Object ob = source_rs.getTimestamp(count,Calendar.getInstance(TimeZone.getTimeZone("GMT")));
									if (ob == null) {
										target_pst.setNull(count, 93);
									} else {
										if (index >= 0) {
											Timestamp _ts_value = new Timestamp(clReader[index].encrypt((java.sql.Date) source_rs.getDate(count)).getTime());
											target_pst.setTimestamp(count,_ts_value);
										} else {
											target_pst.setObject(count, ob);
										}
									}
								} else if (dataType == -102) {//本地时区
									Object ob = source_rs.getTimestamp(count,Calendar.getInstance(TimeZone.getDefault()));
									if (ob == null) {
										target_pst.setNull(count, 93);
									} else {
										if (index >= 0) {
											Timestamp _ts_value = new Timestamp(clReader[index].encrypt((java.sql.Date) source_rs.getDate(count)).getTime());
											target_pst.setTimestamp(count,_ts_value);
										} else {
											target_pst.setObject(count, ob);
										}
									}
								}

							} else {
								if ((dataType == 12) || (dataType == 1)
									|| (dataType == -15) || (dataType == -16)
									|| (dataType == -9) || (dataType == -1)) {
									
									String strValue = null;
									
									try{
										strValue = source_rs.getString(count);
//										logger.info("column==:"+column+"|dataType=:"+dataType+"|>>strValue=:"+strValue);	
									}catch(Exception e){
										logger.error("column==:"+column+"|dataType=:"+dataType+"|>>strValue=:"+strValue);	
										e.printStackTrace();
									}
									
									if (null == strValue) {
										target_pst.setNull(count, 12);
									} else {
										if (index >= 0) {
											if ("".equals(strValue.trim())) {
												strValue = " ";
											} else {
												if ("WE8ISO8859P1".equals(this.databasecharacter)) {
													strValue = new String(strValue.getBytes("ISO-8859-1"),"GBK");
												}
												strValue = clReader[index].encrypt(strValue);
												
//												logger.info("脱敏后column==:"+column+"|dataType=:"+dataType+"|>>strValue=:"+strValue);	
												
											}
											target_pst.setString(count, strValue);
										} else {
											target_pst.setString(count, strValue);
										}
									}
								}else if ((dataType == 2004) || (dataType == -2)) {
									Blob blob = source_rs.getBlob(count);
									if (null != blob) {
										InputStream inputStrm = blob
												.getBinaryStream();
										target_pst.setBinaryStream(count,
												inputStrm, (int) blob.length());
									} else {
										target_pst.setNull(count, 2004);
									}

								} else if (dataType == 2005 || dataType == -4) {
									InputStream is = null;
									try {
										is = source_rs.getBinaryStream(count);
										if (null != is) {
											String t = OracleHelper
													.getStringByIs(is);
											StringReader sr = new StringReader(t);
											target_pst.setCharacterStream(count,
													sr, (int) t.length());
										} else {
											target_pst.setNull(count, 2005);
										}
									} catch (Exception e) {
										e.printStackTrace();
									}
								} else if (dataType == -3) {
									InputStream inputStream = source_rs
											.getBinaryStream(count);

									if (null != inputStream) {
										target_pst.setBinaryStream(count,
												inputStream,
												inputStream.available());
									} else {
										target_pst.setNull(count, -3);
									}

								} else if (dataType == -13) {
									Object object = source_rs.getObject(count);
									if (null != object) {
										target_pst.setObject(count, object);
									} else {
										target_pst.setNull(count, -13);
									}
								} else {
									String strValue = source_rs.getString(count);
									if (null == strValue) {
										target_pst.setNull(count, 12);
									} else {
										if (index >= 0) {
											if ("".equals(strValue.trim())) {
												strValue = " ";
											} else {
												strValue = clReader[index]
														.encrypt(strValue);
											}
											if (strValue.length() < 1) {
												strValue = " ";
											}
										}
									}
									target_pst.setString(count, strValue);
								}
							}
						} catch (Exception e) {
							e.printStackTrace();
							logger.error("retCode=9062;retMessage=脱敏["+this.tableName+"."+column+"]出现异常:" + e.getMessage());
							retMessage = "脱敏["+this.tableName+"."+column+"]出现异常:" + e.getMessage();
							throw new RuntimeException("retCode=9062;retMessage=脱敏["+this.tableName+"."+column+"]出现异常:" + e.getMessage());
						}
					}

					try {
						target_pst.addBatch();
						if (data_length == (submit_num * submit_batch)) {
							submit_batch++;
							target_pst.executeBatch();
							targetConn.commit();
							logger.info(">>>>>>>>>>>" + this.tableName + "脱敏线程" + threadNumber + "提交了" + submit_num + "条数据<<<<<<<<<");
						}
						skip_dirty_data = true;
					} catch (Exception e) {
						e.printStackTrace();
						logger.error("retCode=9063;retMessage=脱敏["+this.tableName+"]提交数据出现异常:" + e.getMessage());
						//Helper.insertTableErrorInf(task, tableTask,"", target_insert_sql, this.thread_sql, (int)submit_batch, "批量提交数据异常:"+e.getMessage());
						targetCount = targetCount - submit_num;
						no_skip_dirty_data = false;
						try {
							targetConn.rollback();
						} catch (SQLException e1) {
							Helper.insertTableErrorInf(task, tableTask,"", target_insert_sql, this.thread_sql, (int)submit_batch, "回滚事务异常:"+e1.getMessage());
							e1.printStackTrace();
						}

						retMessage = this.tableName + e.getMessage();

						throw new RuntimeException("脱敏["+this.tableName+"]提交数据出现异常:" + e.getMessage());
					}
				}
				
				try {
					target_pst.executeBatch();
					targetConn.commit();
					skip_dirty_data = true;
					logger.info(this.tableName + "第"+threadNumber+"个脱敏线程执行完成，最后提交了剩余" + (data_length % submit_num) + "的数据");
				} catch (Exception e2) {
					e2.printStackTrace();
					logger.error("retCode=9063;retMessage=脱敏["+this.tableName+"]提交数据出现异常:" + e2.getMessage());
					targetCount = targetCount - (data_length % submit_num);
					no_skip_dirty_data = false;
					try {
						targetConn.rollback();
					} catch (SQLException e1) {
						Helper.insertTableErrorInf(task, tableTask,"", target_insert_sql, this.thread_sql, (int)submit_batch, "回滚事务异常:"+e1.getMessage());
						e1.printStackTrace();
					}
					retMessage = this.tableName + e2.getMessage();

					throw new RuntimeException("脱敏["+this.tableName+"]提交数据出现异常:" + e2.getMessage());
				}
				//更新为成功
				super.updateTablePagingStatus(id, 2);
			} catch (Exception e) {
				logFlag++;
				if(20>=logFlag){
					Helper.insertTableErrorInf(task, tableTask,"", target_insert_sql, this.thread_sql, (int)submit_batch, e.getMessage());
					e.printStackTrace();
				}
	            //4_2.执行完分页线程更新状态
				super.updateTablePagingStatus(this.id, 3);
				
				try {
					targetConn.rollback();
				} catch (SQLException e1) {
					Helper.insertTableErrorInf(task, tableTask,"", target_insert_sql, this.thread_sql, (int)submit_batch, "回滚事务异常:"+e1.getMessage());
					e1.printStackTrace();
				}
				e.printStackTrace();
			} finally {
	            //线程结束后处理
				super.superupdateTableTaskCount(this.tableTask.getTableId(),sourceCount);
				boolean onThreadFinished = onLocalThreadFinished(task,tableTask,tableTmp,sourceConn,tableName);
				
				
				//6.释放资源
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
						sourceConn.close();
					}
				} catch (SQLException e) {
					e.printStackTrace();
				}
				
				try {
					if (null != targetConn && !targetConn.isClosed()) {
						targetConn.commit();
						targetConn.close();
					}
				} catch (SQLException e) {
					e.printStackTrace();
				}
				
				logger.info("ORACLE本地脱敏["+tableName+"]线程"+this.threadNumber+"结束!");
			}

	}

	private String getRidSelectSql(List colNames) {
		
		//System.out.println(">>this.thread_sql==:"+this.thread_sql);
		String where = this.thread_sql.substring(this.thread_sql.indexOf("from"));
		
		//select "NAME1", "ROWId" "ROWID" from "YUW_TEST32"."YUW_CLOB_TEST1" partition(YUW_CLOB_TEST1_4)
		
		if(where.indexOf("rownum as rn")>=0){
			where = where.replace("rownum as rn,", "rownum as rn,ROWID \"ROWId\",");
		}
		
		//System.out.println(">>where==:"+where);
		
		StringBuffer sb = new StringBuffer();
		sb.append(" select ");
		for(int i=0;i<colNames.size();i++){
			String colName = "\""+colNames.get(i) + "\"";
			sb.append(colName).append(",");
		}
		
		//System.out.println(">>sb==:"+sb);
		String selectSql = null;
		if(where.indexOf("rownum as rn")>=0){
			selectSql = sb.append(" \"ROWId\" \"ROWID\"")+" "+where; 
		}else{
			selectSql = sb.append(" \"ROWID\"")+" "+where; 
		}
		logger.info(">>LocalUpdateThread>>selectSql>>>:"+selectSql);
		
		return selectSql;
	}
	private String getRidUpdateSql(List colNames) {
		
		StringBuffer updateSb = new StringBuffer();
		updateSb.append("update ").append(this.tableName).append(" set ");
		for(int i=0;i<colNames.size();i++){
			String colName = "\""+colNames.get(i) + "\"";
			updateSb.append(colName).append("=?");
			if(i != colNames.size()-1)
				updateSb.append(",");
		}
		String updateSql = updateSb.append(" where \"ROWID\" = ? ").toString();
		logger.info(">>OracleLocalUpdateThread>>updateSql>>>:"+updateSql);
		
		return updateSql;
	}
	
	/**
	 * 线程结束（设置表状态）
	 * @param tableTmp 
	 * @param sourceConn 
	 * @param tableName 
	 * @return
	 */
	public boolean onLocalThreadFinished(Task task,TableTask tableTask, String tableTmp, Connection sourceConn, String tableName){
		Statement st=null;
		String tableId = tableTask.getTableId();
		String skipDirtyData = tableTask.getSkipDirtyData();//是否跳过脏数据
        // 表任务状态：0初始化；1.预处理中;2预处理完成;3执行中；4成功；5失败；6暂停；7停止；8禁用；9完成
		//判断表分页线程是否都执行完
		if(isTablePagingExecuted(tableTask)){
				TablePagingMapper tpm = (TablePagingMapper) SpringUtil.getBean("tablePagingMapper");
				TableTask table = new TableTask();
				//查询脱敏后的完成数量
				TableTaskMapper tableTaskMapper = (TableTaskMapper)SpringUtil.getBean("tableTaskMapper");
				TableTask _tableTask = tableTaskMapper.selectByPrimaryKey(tableTask.getTableId());
				long tableTotal=_tableTask.getSourceCount();//原表数据量
				long tableTmpTotal =_tableTask.getTargetCount();//脱敏的数据量
			
				table.setTableId(tableId);
				table.setEndDate(new Date());
				if("Y".equals(skipDirtyData)){//跳过脏数据
					//创建跳过脏数据文件
					if((tableTotal-tableTmpTotal)>0){//脱敏后的数量少于原表数量,写入到文件
						writeDirtyInfo(task,tableTask,tableTotal,tableTmpTotal);
					}
				}
				//分页表状态：1执行中；2成功；3失败；
				int fail_executed = tpm.getCountByStatus(tableId, 3);//失败数量
				if(fail_executed>=1){//有一条失败就算失败！！！
					//TableTaskManager.updateTableTaskStatus(tableId, 5);
					table.setStatus(5);
					TableTaskManager.updateTableTask(table);
				}else{
					table.setStatus(4);
					TableTaskManager.updateTableTask(table);
				}
				//更新表的历史记录
				super.updateTaleHis(tableTask, task);	
		}
		return true;
	}

}
