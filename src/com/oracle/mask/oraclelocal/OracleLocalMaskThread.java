package com.oracle.mask.oraclelocal;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.StringReader;
import java.math.BigDecimal;
import java.sql.Blob;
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

import beans.JavaClassReaderInterface;

import com.core.mask.DbToDbThread;
import com.core.pool.ThreadPool;
import com.core.scan.MaskingInfo;
import com.core.utils.Helper;
import com.core.utils.RetMsg;
import com.oracle.utils.OracleBroker;
import com.oracle.utils.OracleHelper;
import com.zhhr.dao.TableColumnsTaskMapper;
import com.zhhr.dao.TablePagingMapper;
import com.zhhr.entity.TableColumnsTask;
import com.zhhr.entity.TablePaging;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.SpringUtil;
import com.zhhr.util.TaskStatusContants;

/**
 * oracle本地脱敏线程
 * @author sinohuarui
 *
 */
public class OracleLocalMaskThread extends DbToDbThread implements Runnable{
	Logger logger= Logger.getLogger(OracleLocalMaskThread.class);
	ThreadPool maskingPool= null;
	private String tableName;//原表名
	private TableTask tableTask;
	private String thread_sql;//分页脱敏sql
	private String id;//分页表主键
	private String realPath;
	private String tableTmp;
	private Integer num;
	private String databasecharacter;
	private Task task;
	private int logFlag=0;
	
	public OracleLocalMaskThread(Task task,ThreadPool maskingPool,
			String tableName,TableTask tableTask,String thread_sql,
			String id,String realPath,String tableTmp,Integer num,
			String databasecharacter){
		this.task=task;
		this.maskingPool=maskingPool;
		this.tableName=tableName;
		this.tableTask = tableTask;
		this.thread_sql=thread_sql;
		this.id=id;
		this.realPath=realPath;
		this.tableTmp=tableTmp;
		this.num=num;
		this.databasecharacter=databasecharacter;
	}
	
	public Connection getDbConnection(String sourceTargetId) {
		OracleBroker ob=new OracleBroker();
		Connection conn=ob.getOracleConnById(sourceTargetId);
		return conn;
	}
	
	@SuppressWarnings("unused")
	public void run() {
		logger.info(this.tableName + "第"+num+"个脱敏线程开始执行，执行SQL：" + this.thread_sql);
		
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
		Statement source_st = null;
		PreparedStatement target_pst = null;
		ResultSet source_rs = null;
		ResultSetMetaData rsmd = null;
		try {
			source_st = sourceConn.createStatement();
			source_rs = source_st.executeQuery(this.thread_sql);
			rsmd = source_rs.getMetaData();
		} catch (SQLException e) {
			e.printStackTrace();
			logger.error("retCode=9060;retMessage=脱敏["+this.tableName+"]表失败，前提条件出错:"+ e.getMessage());
			super.updateTablePagingStatus(id, TaskStatusContants.TABLE_PAGING_TASK_STATUS_FAILURE);
			super.updateTableTaskStatusRetMessage(this.tableTask.getTableId(),"脱敏表失败，前提条件出错:" + e.getMessage(), 3);
			Helper.insertTableErrorInf(task, tableTask,tableTmp, "", this.thread_sql, 0, "前提条件异常:"+e.getMessage());
			return;
		}
			
		String interfaceUrl = this.realPath + "/WEB-INF/classes/beans/";// set算法接口的路径
		String LOG_FILE_PATH =  ParamUtil.getParamValue("LOG_FILE_PATH");
			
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
		
		//所有要脱敏的列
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
			
		// 移除虚拟列
		try {
			list = OracleHelper.removeVirtualColumnsInList("ORACLE",sourceConn, list, this.tableTask);
		} catch (SQLException e) {
			e.printStackTrace();
			logger.error("retCode=9051;retMessage=移除虚拟列失败:" + e.getMessage());
			super.updateTablePagingStatus(id, TaskStatusContants.TABLE_PAGING_TASK_STATUS_FAILURE);
			Helper.insertTableErrorInf(task, tableTask,tableTmp, "", this.thread_sql, 0, "移除虚拟列异常:"+e.getMessage());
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
			Helper.insertTableErrorInf(task, tableTask,tableTmp, target_insert_sql, this.thread_sql, 0, "预处理sql异常:"+e.getMessage());
			return;
		}
		
		   String as400Dirty = "N";//
			String as400Dirty1 =  ParamUtil.getParamValue("ORACLE_DIRTY_HANDLE");
			if(as400Dirty1!=null){
				as400Dirty = as400Dirty1;
			}
			
			logger.info("as400Dirty=:"+as400Dirty);
		
		long submit_num = tableTask.getSubmitNumber(); // 批量提交数
		long submit_batch = 1; // 提交批次
		String retMessage = "";// 返回信息
		long sourceCount = 0L,targetCount = 0L;
		try {
			long data_length = 1L;
			int noOfColumns = rsmd.getColumnCount();// 列的数量
			String column = "";
			for (; source_rs.next(); data_length++) {//循环数据
				++sourceCount;
				++targetCount;
				if (maskingPool.IS_POOL_STOP) {
					//break;
					return;
				}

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
							if (dataType == 93 || dataType == 91) {//Timestamp类型
								Timestamp ob = source_rs.getTimestamp(count);
								if (ob == null) {
									target_pst.setNull(count, 93);
								} else {
									if (index >= 0) {
										Timestamp _ts_value = new Timestamp(clReader[index].encrypt((Date) source_rs.getDate(count)).getTime());
										target_pst.setTimestamp(count,_ts_value);
									} else {
										target_pst.setTimestamp(count, ob);
									}
								}
							}else if (dataType == -101) {//国际时区
								Object ob = source_rs.getTimestamp(count,Calendar.getInstance(TimeZone.getTimeZone("GMT")));
								if (ob == null) {
									target_pst.setNull(count, 93);
								} else {
									if (index >= 0) {
										Timestamp _ts_value = new Timestamp(clReader[index].encrypt((Date) source_rs.getDate(count)).getTime());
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
										Timestamp _ts_value = new Timestamp(clReader[index].encrypt((Date) source_rs.getDate(count)).getTime());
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
								String strValue = source_rs.getString(count);
								if (null == strValue) {
									target_pst.setNull(count, 12);
								} else {
									
									if("Y".equals(as400Dirty)){
										if(dataType == 1){
											strValue = rtrim(strValue);
										}
										strValue = ascii(strValue);
									}
									
									if (index >= 0) {
										if ("".equals(strValue.trim())) {
											strValue = " ";
										} else {
											if ("WE8ISO8859P1".equals(this.databasecharacter)||"US7ASCII".equals(this.databasecharacter)) {
												strValue = new String(strValue.getBytes("ISO-8859-1"),"GBK");
											}
											strValue = clReader[index].encrypt(strValue);
										}
										target_pst.setString(count, strValue);
									} else {
										target_pst.setString(count, strValue);
									}
								}
							}
							else if ((dataType == 2004) || (dataType == -2)) {
								Blob blob = source_rs.getBlob(count);
								if (null != blob) {
									InputStream inputStrm = blob
											.getBinaryStream();
									target_pst.setBinaryStream(count,
											inputStrm, (int) blob.length());
								} else {
									target_pst.setNull(count, dataType);
								}

							} else if (dataType == 2005 ) {
									
									oracle.sql.CLOB contents=null; 
										contents = (oracle.sql.CLOB) source_rs.getClob(count);
										
										
										if (null != contents) {
											String content=""; 
											BufferedReader a = new BufferedReader(contents.getCharacterStream()); //以字符流的方式读入BufferedReader
											String str = "";
											while ((str = a.readLine()) != null) {
											content = content.concat(str); //最后以String的形式得到
											}
											//String t = OracleHelper.getStringByIs(is);
											StringReader sr = new StringReader(content);
											target_pst.setCharacterStream(count, sr,(int) content.length());
										} else {
											target_pst.setNull(count, dataType);
										}
									
								}else if (dataType == -4) {
								InputStream is = null;
								
									is = source_rs.getBinaryStream(count);
									if (null != is) {
										String t = OracleHelper
												.getStringByIs(is);
										StringReader sr = new StringReader(t);
										target_pst.setCharacterStream(count,
												sr, (int) t.length());
									} else {
										target_pst.setNull(count, -4);
									}
								
							}  else if (dataType == -3) {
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
						sourceConn.commit();
						logger.info(">>>>>>>>>>>" + this.tableName + "脱敏线程" + num + "提交了" + submit_num + "条数据<<<<<<<<<");
					}
					skip_dirty_data = true;
				} catch (SQLException e) {
					e.printStackTrace();
					logger.error("retCode=9063;retMessage=脱敏["+this.tableName+"]提交数据出现异常:" + e.getMessage());
					Helper.insertTableErrorInf(task, tableTask,tableTmp, target_insert_sql, this.thread_sql, (int)submit_batch, "批量提交数据异常:"+e.getMessage());
					targetCount = targetCount - submit_num;
					no_skip_dirty_data = false;
					try {
						sourceConn.rollback();
					} catch (SQLException e1) {
						Helper.insertTableErrorInf(task, tableTask,tableTmp, target_insert_sql, this.thread_sql, (int)submit_batch, "事务回滚异常:"+e1.getMessage());
						e1.printStackTrace();
					}

					retMessage = this.tableName + e.getMessage();
					if(!"Y".equalsIgnoreCase(tableTask.getSkipDirtyData())){	
					throw new RuntimeException("脱敏["+this.tableName+"]提交数据出现异常:" + e.getMessage());
					}
				}
			}
			
			try {
				target_pst.executeBatch();
				sourceConn.commit();
				skip_dirty_data = true;
				logger.info(this.tableName + "第"+num+"个脱敏线程执行完成，最后提交了剩余" + (data_length % submit_num) + "的数据");
			} catch (SQLException e2) {
				e2.printStackTrace();
				logger.error("retCode=9063;retMessage=脱敏["+this.tableName+"]提交数据出现异常:" + e2.getMessage());
				Helper.insertTableErrorInf(task, tableTask,tableTmp, target_insert_sql, this.thread_sql, (int)submit_batch, "批量提交数据异常:"+e2.getMessage());
				targetCount = targetCount - (data_length % submit_num);
				no_skip_dirty_data = false;
				try {
					sourceConn.rollback();
				} catch (SQLException e1) {
					e1.printStackTrace();
					Helper.insertTableErrorInf(task, tableTask,tableTmp, target_insert_sql, this.thread_sql, (int)submit_batch, "回滚事务异常:"+e1.getMessage());
				}
				retMessage = this.tableName + e2.getMessage();
				if(!"Y".equalsIgnoreCase(tableTask.getSkipDirtyData())){	
					throw new RuntimeException("脱敏["+this.tableName+"]提交数据出现异常:" + e2.getMessage());
				}
			}

		} catch (SQLException e) {
			logFlag++;
			if (20 >= logFlag) {
				e.printStackTrace();
				Helper.insertTableErrorInf(task, tableTask,tableTmp, target_insert_sql, this.thread_sql, (int)submit_batch, e.getMessage());
				logger.error(this.tableName + "脱敏线程" + num + e.getMessage());
			}
			// 4_2.执行完分页线程更新状态
			super.updateTablePagingStatus(this.id, TaskStatusContants.TABLE_PAGING_TASK_STATUS_FAILURE);
			retMessage = this.tableName + e.getMessage();
			try {
				sourceConn.rollback();
			} catch (SQLException e1) {
				e1.printStackTrace();
			}

		} finally {
			
			
			if (maskingPool.IS_POOL_STOP) {
				//break;
				
				// 6.释放资源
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
					if (null != target_pst) {
						target_pst.close();
						target_pst = null;
					}
				} catch (SQLException e) {
					e.printStackTrace();
				}
				
				return;
			}
			
			
			//跳过脏数据
			super.superupdateTableTaskCount(this.tableTask.getTableId(),targetCount);
			
			if(!no_skip_dirty_data ){
				super.updateTablePagingStatus(this.id, TaskStatusContants.TABLE_PAGING_TASK_STATUS_FAILURE);
				super.updateTableTaskStatusRetMessage(this.tableTask.getTableId(), retMessage, 3);
			}else{  //true
				//4_1.执行完分页线程更新状态 状态：1执行中；2成功；3失败；
				super.updateTablePagingStatus(this.id, TaskStatusContants.TABLE_PAGING_TASK_STATUS_SUCCEED);
			}
			
			// 线程结束后处理
			boolean onThreadFinished = super.onLocalThreadFinished(task,tableTask, tableTmp, sourceConn, tableName);

			// 6.释放资源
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
				if (null != target_pst) {
					target_pst.close();
					target_pst = null;
				}
			} catch (SQLException e) {
				e.printStackTrace();
			}
		}

		logger.info(this.tableName + "脱敏线程" + num + "结束!");
	}
	
	 public static  String  rtrim(String str){
	    	if (str == null || str.equals("")) {
	    		   return str;
	    		  } else {
	    		   return str.replaceAll("[　 ]+$", "");
	    		  }
	    }
	  
	  /**
	     * 库到库时使用
	     * 非 ascii1-127位和中文替换掉.
	     * @param s
	     * @return
	     */
	    public static  String ascii(String s){
	    	
	    	System.out.println("ssssssssss==:"+s);
	    	
	    	String new_s = s.replaceAll("[^\\p{ASCII}\\u4e00-\\u9fa5]", "");
	    	

	    	System.out.println("new_s==:"+new_s);
	    	
	    	
	    	return new_s;
	    }
}
