package com.postgresql.mask.postgresqllocal;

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

import com.core.mask.DbToDbThread;
import com.core.pool.ThreadPool;
import com.core.scan.MaskingInfo;
import com.core.utils.ConnectionBroker;
import com.core.utils.Helper;
import com.core.utils.RetMsg;
import com.zhhr.dao.TableColumnsTaskMapper;
import com.zhhr.dao.TaskMapper;
import com.zhhr.entity.TableColumnsTask;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.SpringUtil;

/**
 * @author 
 *  oracle本地脱敏线程
 */
@SuppressWarnings("unchecked")
public class PostgresqlLocalThread extends DbToDbThread implements Runnable{
	Logger logger= Logger.getLogger(PostgresqlLocalThread.class);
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
	
	public PostgresqlLocalThread(Task task,ThreadPool maskingPool,String tableName,
							TableTask tableTask,String thread_sql,String id,String realPath,String tableTmp,Integer num,String databasecharacter){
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
		ConnectionBroker  ob = new ConnectionBroker();
		Connection conn = null;
		try {
			conn = ob.makePostgresqlConnection(sourceTargetId);
		} catch (Exception e) {
			e.printStackTrace();
		}
		return conn;
	}
	
	@SuppressWarnings("unused")
	public void run() {
			logger.info(">>>>>>>>>>>"+this.tableName+"脱敏线程"+num+"开始了<<<<<<<<<this.thread_sql"+this.thread_sql);
		
		   boolean no_skip_dirty_data = true; //不过过脏数据
		   boolean skip_dirty_data = false; //跳过脏数据

	        //1.获取连接,定义变量,提取本次执行的前提条件
			Connection sourceConn = getDbConnection(this.tableTask.getSourceId());
			Statement source_st = null;
			PreparedStatement target_pst = null;
			ResultSet source_rs = null;
			ResultSetMetaData rsmd=null;
			try {
				source_st = sourceConn.createStatement();
				source_rs = source_st.executeQuery(this.thread_sql);
				rsmd = source_rs.getMetaData();
			} catch (SQLException e2) {
				logger.error(this.tableName+"脱敏线程"+num+">>>>>>>>>>>>>前提条件出错:"+e2.getMessage());
				super.updateTablePagingStatus(id, 3);
				super.updateTableTaskStatusRetMessage(this.tableTask.getTableId(), "前提条件出错:"+e2.getMessage(), 3);
				Helper.insertTableErrorInf(task, tableTask,tableTmp, "", this.thread_sql, 0, "前提条件异常:"+e2.getMessage());
				return;
			}
			
			String interfaceUrl = this.realPath+"/WEB-INF/classes/beans/";//set算法接口的路径
			String LOG_FILE_PATH =  ParamUtil.getParamValue("LOG_FILE_PATH");
			
			//3.脱敏执行
			TableColumnsTaskMapper tctm = (TableColumnsTaskMapper) SpringUtil.getBean("tableColumnsTaskMapper");
			TaskMapper taskMapper = (TaskMapper) SpringUtil.getBean("taskMapper");

			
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
				logger.error(this.tableName+"脱敏线程"+num+"获取算法信息异常:"+e.getMessage());
				super.updateTablePagingStatus(id, 3);
				super.updateTableTaskStatusRetMessage(this.tableTask.getTableId(), "获取算法信息异常:"+e.getMessage(), 3);
				Helper.insertTableErrorInf(task, tableTask,tableTmp, "", this.thread_sql, 0, "获取算法信息异常:"+e.getMessage());
				return;
			}
			List colNames = (List)maskingInfo.getMaskCols();
			//获取所有的算法
			JavaClassReaderInterface[] clReader= (JavaClassReaderInterface[])maskingInfo.getClReaders();
			
			List<TableColumnsTask> list = tctm.getTableColumnsTaskListByTableId(tableTask.getTableId());
			
			String target_insert_sql = super.getLocalPretreatSql(this.tableName, list);
			try {
				target_pst= sourceConn.prepareStatement(target_insert_sql);
				sourceConn.setAutoCommit(false);
			} catch (SQLException e2) {
				logger.error(this.tableName+"脱敏线程"+num+">>>前提条件出错:"+e2.getMessage());
				super.updateTablePagingStatus(id, 3);
				super.updateTableTaskStatusRetMessage(this.tableTask.getTableId(), "前提条件出错:"+e2.getMessage(), 3);
				Helper.insertTableErrorInf(task, tableTask,tableTmp, target_insert_sql, this.thread_sql, 0, "预处理sql异常:"+e2.getMessage());
				return;
			}
			long submit_num = tableTask.getSubmitNumber(); // 批量提交数
			long submit_batch = 1; // 提交批次
			String retMessage = "";//返回信息
			long sourceCount = 0L;
			try {
				long data_length = 1L; 
				int noOfColumns = rsmd.getColumnCount();//列的数量
				String column ="";
				for ( ; source_rs.next(); data_length++) {
					++sourceCount;
					if(maskingPool.IS_POOL_STOP){
						break;
					}
					
					int index=-1;
					for (int count=1;count<=noOfColumns;count++) {
						 column = rsmd.getColumnName(count);
						int dataType = rsmd.getColumnType(count);
						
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
											logger.error(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.num+"第"+count+"列异常:"+e.getMessage());
										}
										strValue ="";
										
									}
									 
								}else{
									 strValue = source_rs.getString(count);
								}
								
									if(null==strValue){
										target_pst.setNull(count, 12);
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
										target_pst.setString(count,strValue);
									}else{
										target_pst.setString(count,strValue);
									}
							}else if ((dataType == 2) || (dataType == 3)
									|| (dataType == 4) || (dataType == 5)
									|| (dataType == -5) || (dataType == -6)
									|| (dataType == 7) || (dataType == 6)
									|| (dataType == -7) || (dataType == 8)
									|| (dataType == 100) || (dataType == 101)) {
								
								BigDecimal tempLV = source_rs.getBigDecimal(count);
								if (tempLV == null) {
									target_pst.setNull(count, -5);
								} else {
										if (index >= 0) {
											long temp = clReader[index].encrypt(tempLV.longValue());
											tempLV = BigDecimal.valueOf(temp);
										}
										target_pst.setBigDecimal(count,tempLV);
								}
							} else if ((dataType == 93) || (dataType == 91) || (dataType == 92)){
								if(dataType == 93 || dataType == 92){
									Object ob = source_rs.getObject(count);
									if (ob == null) {
										target_pst.setNull(count, 93);
									}else{
										if (index >= 0) {
											Timestamp _ts_value = new Timestamp(clReader[index].encrypt((Date)source_rs.getDate(count)).getTime());
											target_pst.setTimestamp(count,_ts_value);
										}else{
											target_pst.setObject(count, ob);
										}
									}
								}else{
									java.sql.Date dateValue = source_rs.getDate(count);
									if (source_rs.wasNull()) {
											target_pst.setNull(count, 91);
									} else {
										if (index >= 0) {
											try {
												dateValue = clReader[index]
												                     .encrypt(dateValue);
											} catch (Exception e) {
											}
										}
										target_pst.setDate(count, dateValue);
									}
								}
									
							}else{
								 if ((dataType == 2004) || (dataType == -4) || (dataType == -2)){
									Blob blob = source_rs.getBlob(count);
									if(null!=blob){
										InputStream inputStrm = blob.getBinaryStream();
										target_pst.setBinaryStream(count, inputStrm,(int) blob.length());
									}else{
										target_pst.setNull(count, 2004);
									}
									
								}else if (dataType == 2005) {
									Clob clob = source_rs.getClob(count);
									if(null!=clob){
										Reader reader = clob.getCharacterStream();
										target_pst.setCharacterStream(count, reader,(int) clob.length());
									}else{
										target_pst.setNull(count, 2005);
									}
									
								}else if (dataType == -3) {
									InputStream inputStream = source_rs.getBinaryStream(count);
									
									if(null!=inputStream){
										target_pst.setBinaryStream(count, inputStream,inputStream.available());
									}else{
										target_pst.setNull(count, -3);
									}
									
								}else if( dataType == -102 ){
									Timestamp ts = source_rs.getTimestamp(count);
									if(null!=ts){
										target_pst.setTimestamp(count, ts);
									}else{
										target_pst.setNull(count, -102);
									}
									
								}else{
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
									target_pst.setString(count, strValue);
								}
							}
						}catch (Exception e) {
							logger.error(column+this.tableName+"脱敏线程"+num+"异常"+e.getMessage());
							e.printStackTrace();
							retMessage = column+this.tableName+"脱敏线程"+num+"异常"+e.getMessage();
							 throw new RuntimeException(column+this.tableName+"脱敏线程"+num+"异常"+e.getMessage());
						}
					}
	                
					
					
						try{
						    target_pst.addBatch();

							if (data_length == (submit_num * submit_batch)) {
								submit_batch++;
								target_pst.executeBatch();
								sourceConn.commit();
								logger.info(">>>>>>>>>>>"+this.tableName+"脱敏线程"+num+"提交了"+submit_num+"条数据<<<<<<<<<");
							}
							skip_dirty_data = true;
							
						}catch(SQLException e2){
							sourceCount = sourceCount-submit_num;
							e2.printStackTrace();
							no_skip_dirty_data =false;
							//Helper.insertTableErrorInf(task, tableTask,tableTmp, target_insert_sql, this.thread_sql, (int)submit_batch, "批量提交数据异常:"+e2.getMessage());
							try {
								sourceConn.rollback();
							} catch (SQLException e1) {
								Helper.insertTableErrorInf(task, tableTask,tableTmp, target_insert_sql, this.thread_sql, (int)submit_batch, "回滚事务异常:"+e1.getMessage());
								e1.printStackTrace();
							}
							logger.error(this.tableName+"脱敏线程"+num+e2.getMessage());
							
							retMessage = this.tableName+e2.getMessage();
							throw new RuntimeException("本地脱敏异常:"+e2.getMessage());
							
						}
				}
				
				try{
					
				    target_pst.executeBatch();
				    sourceConn.commit();
				    skip_dirty_data = true;
					logger.info(">>>>>>>>>>>"+this.tableName+"脱敏线程"+num+"最后提交了剩余"+(data_length%submit_num)+"的数据<<<<<<<<<");
				    
				}catch(SQLException e2){
					sourceCount = sourceCount-(data_length%submit_num);
					no_skip_dirty_data =false;
					try {
						sourceConn.rollback();
					} catch (SQLException e1) {
						Helper.insertTableErrorInf(task, tableTask,tableTmp, target_insert_sql, this.thread_sql, (int)submit_batch, "回滚事务异常:"+e1.getMessage());
						e1.printStackTrace();
					}
					logger.error(this.tableName+"脱敏线程"+num+e2.getMessage());
					retMessage = this.tableName+e2.getMessage();
					
					 throw new RuntimeException("本地脱敏异常:"+e2.getMessage());
					
				}
			} catch (SQLException e) {
				logFlag++;
				if(20>=logFlag){
					e.printStackTrace();
					Helper.insertTableErrorInf(task, tableTask,tableTmp, target_insert_sql, this.thread_sql, (int)submit_batch, e.getMessage());
					logger.error(this.tableName+"脱敏线程"+num+e.getMessage());
					
				}
	            //4_2.执行完分页线程更新状态
				super.updateTablePagingStatus(this.id, 3);
				retMessage = this.tableName+e.getMessage();
				try {
					sourceConn.rollback();
				} catch (SQLException e1) {
					e1.printStackTrace();
				}
				
			} finally {
				
				
				if(!no_skip_dirty_data ){  //false   //有一个提交批次失败！！！pulled_data_flag =false
					super.updateTablePagingStatus(this.id, 3);
					
					super.updateTableTaskStatusRetMessage(this.tableTask.getTableId(), retMessage, 3);
					
				}else{  //true
					//4_1.执行完分页线程更新状态 状态：1执行中；2成功；3失败；
					super.updateTablePagingStatus(this.id, 2);
				}
				
				super.superupdateTableTaskCount(this.tableTask.getTableId(),sourceCount);
	            //线程结束后处理
				boolean onThreadFinished = super.onLocalThreadFinished(task,tableTask,tableTmp,sourceConn,tableName);
				logger.debug(onThreadFinished);
				
				//6.释放资源
				try {
					if (null != sourceConn && !sourceConn.isClosed()) {
						sourceConn.close();
						sourceConn = null;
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
			
			logger.info(this.tableName+"脱敏线程"+num+"结束!");

	}

}
