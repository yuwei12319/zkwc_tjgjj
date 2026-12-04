package com.db2.mask;

import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;
import java.math.BigDecimal;
import java.sql.Blob;
import java.sql.Clob;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.apache.log4j.Logger;

import beans.JavaClassReaderInterface;

import com.core.mask.DbToDbThread;
import com.core.mask.TableTaskManager;
import com.core.scan.MaskingInfo;
import com.core.utils.Helper;
import com.core.utils.RetMsg;
import com.db2.utils.Db2Broker;
import com.db2.utils.Db2Helper;
import com.zhhr.dao.SourceTargetDefMapper;
import com.zhhr.dao.TableColumnsTaskMapper;
import com.zhhr.dao.TablePagingMapper;
import com.zhhr.dao.TableTaskMapper;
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
@SuppressWarnings("unchecked")
public class DB2V8LocalUpdateThread extends DbToDbThread implements Runnable{
	Logger logger= Logger.getLogger(DB2V8LocalUpdateThread.class);

	private String tableName;//原表名
	private TableTask tableTask;
	private String thread_sql;//分页脱敏sql
	private String id;//分页表主键
	private String realPath;
	private String tableTmp;
	private Task task;
	private long threadNumber;
	private int logFlag;
	
	public DB2V8LocalUpdateThread(Task task,String tableName,
							TableTask tableTask,String thread_sql,String id,String realPath,String tableTmp,long threadNumber){
		this.task=task;
		this.tableName=tableName;
		this.tableTask = tableTask;
		this.thread_sql=thread_sql;
		this.id=id;
		this.realPath=realPath;
		this.tableTmp=tableTmp;
		this.threadNumber = threadNumber;
	}
	
	public Connection getDbConnection(String sourceTargetId) {
		Db2Broker ob=new Db2Broker();
		Connection conn=ob.getDb2ConnById(sourceTargetId);
		return conn;
	}
	
	@SuppressWarnings("unused")
	public void run() {

		logger.info("DB2本地脱敏["+tableName+"]线程"+this.threadNumber+"启动!执行sql=:"+this.thread_sql);
		
		super.updateTableTaskStatus(this.tableTask.getTableId(), 8, 3);
		super.updateTaleHis(tableTask, task);
		
		   boolean no_skip_dirty_data = true; //不过过脏数据
		   boolean skip_dirty_data = false; //跳过脏数据

	        //1.获取连接,定义变量,提取本次执行的前提条件
			Connection sourceConn = getDbConnection(this.tableTask.getSourceId());
			Statement source_st = null;
			PreparedStatement target_pst = null;
			ResultSet source_rs = null;
			ResultSetMetaData rsmd = null;
			int noOfColumns=0;
			
			
			String interfaceUrl = this.realPath+"/WEB-INF/classes/beans/";//set算法接口的路径
			String LOG_FILE_PATH =  ParamUtil.paramMap.get("LOG_FILE_PATH");
			
			//3.脱敏执行
			TableColumnsTaskMapper tctm = (TableColumnsTaskMapper) SpringUtil.getBean("tableColumnsTaskMapper");
		//	TaskMapper taskMapper = (TaskMapper) SpringUtil.getBean("taskMapper");

			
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
				return;
			}
			List colNames = (List)maskingInfo.getMaskCols();
			
		
			
			String selectSql = getPrimarySelectSql(colNames);
			
			try {
				source_st = sourceConn.createStatement();
				source_rs = source_st.executeQuery(selectSql);
				
				rsmd = source_rs.getMetaData();
				noOfColumns = rsmd.getColumnCount();
				
			} catch (SQLException e2) {
				logger.error("DB2本地脱敏["+tableName+"]线程"+this.threadNumber+"前提条件出错::"+e2.getMessage());
				super.updateTablePagingStatus(id, 3);
				return;
			}
			//获取所有的算法
			JavaClassReaderInterface[] clReader= (JavaClassReaderInterface[])maskingInfo.getClReaders();
			
			
			List<TableColumnsTask> list = tctm.getTableColumnsTaskListByTableId(tableTask.getTableId());
//			try {
//				list = Db2Helper.removeIncrementColumnsInList("DB2", sourceConn, list, this.tableTask);
//			} catch (SQLException e3) {
//				e3.printStackTrace();
//				logger.error("DB2  :"+this.tableName+": 移除自增列失败!");
//				super.updateTablePagingStatus(id, 3);
//				return;
//			}
			
			String target_insert_sql = getPrimaryUpdateSql(colNames);
			
			logger.info("DB2本地脱敏["+tableName+"]线程"+this.threadNumber+":update_sql=:"+target_insert_sql);
			try {
				target_pst= sourceConn.prepareStatement(target_insert_sql);
				sourceConn.setAutoCommit(false);
			} catch (SQLException e2) {
				logger.error("DB2本地脱敏["+tableName+"]线程"+this.threadNumber+"前提条件出错::"+e2.getMessage());
				super.updateTablePagingStatus(id, 3);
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
			String srcStrValue = " ";
			
			boolean b_mask_not_null = true;//脱敏的字段不能为空！
			String strHANDLE_DIRTY_DATA = this.tableTask.getSkipDirtyData();
			
			boolean longvarcharFlag=false;
			/*if ("Y".equalsIgnoreCase(this.mask_value_not_null)) {
				b_mask_not_null = true;
			}*/
			long sourceCount = 0L;
			try {
				long data_length = 0L; 
				
				while(null!=source_rs && source_rs.next()){
					int index=-1;
					data_length++;
					count = 1;
					++sourceCount;
					for (; count <= noOfColumns; ++count) {

						colDataType = rsmd.getColumnType(count);
						columnName = rsmd.getColumnName(count);
						index = colNames.indexOf(columnName);
						
						if ((colDataType == 2) || (colDataType == 3)
								|| (colDataType == 4) || (colDataType == 5)
								|| (colDataType == -5) || (colDataType == -6)
								|| (colDataType == 7) || (colDataType == 6)
								|| (colDataType == -7) || (colDataType == 8)
								|| (colDataType == 100) || (colDataType == 101)
								|| (colDataType == 1111)) {
							lValue = source_rs.getBigDecimal(count);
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
										target_pst.setBigDecimal(count,
												lValue);
									} catch (Exception e) {
										if ("Y".equalsIgnoreCase(strHANDLE_DIRTY_DATA)) {
											target_pst.setNull(count, -5);
										} else {
											throw new Exception(
													e.toString());
										}
									}
								}
							}
						
						} else if ((colDataType == 93) || (colDataType == 91)) {
								java.sql.Date dateValue = source_rs.getDate(count);
							if (source_rs.wasNull()) {
								if (b_mask_not_null && index >= 0) {
									target_pst.setString(count, " ");
								} else {
									target_pst.setNull(count, 12);
								}
							} else {
								if (index >= 0) {
									strValue = dateValue.toString();
									if ("".equals(strValue.trim())) {
										strValue = " ";
									} else {
										dateValue = clReader[index]
												.encrypt(dateValue);
									}
									if (b_mask_not_null
											&& strValue.length() < 1) {
										strValue = " ";
									}
								}
									
									target_pst.setDate(count, dateValue);
							}
						} else {
							byte[] b;
							if ((colDataType == 12) || (colDataType == 1)
									|| (colDataType == -15)
									|| (colDataType == -16)
									|| (colDataType == -9)
									) {
								strValue = source_rs.getString(count);
								
								//System.out.println("strValue.getBytes(GBK).length==:"+strValue.getBytes("GBK").length);
								//System.out.println("strValue.getBytes(UTF-8).length==:"+strValue.getBytes("UTF-8").length);
								
								
								if (source_rs.wasNull()) {
									if (b_mask_not_null && index >= 0) {
										target_pst.setString(count, " ");
									} else {
										target_pst.setNull(count, 12);
									}
								} else {
									
									try {
										if (index >= 0) {
											srcStrValue = strValue;
											if ("".equals(strValue.trim())) {
												strValue = " ";
											} else {
											//	System.out.println(strValue);
												strValue = clReader[index]
														.encrypt(strValue);
											//	System.out.println(strValue);
											}
											if (b_mask_not_null
													&& strValue.length() < 1) {
												strValue = " ";
											}
										}
										///添加测试打转数据.
										
										
									//	longVarcharTag=true;//有long varchar类型数据的不用批量提交。
											target_pst.setString(count, strValue);
										if(colDataType == 12){
											longvarcharFlag=true;
										}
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
									target_pst.setNull(count, -4);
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
										target_pst.setNull(count, -4);
									else
										target_pst.setBytes(count, b);
							} else if (colDataType == -3) {
								InputStream inputStream = source_rs
										.getBinaryStream(count);
								if (source_rs.wasNull())
									target_pst.setNull(count, -4);
								else {
									target_pst.setBinaryStream(count, inputStream,
											inputStream.available());
								}
							} else if (colDataType == -1) {
								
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
							} else {
								strValue = source_rs.getString(count);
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
											strValue = clReader[index]
													.encrypt(strValue);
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
							if(longvarcharFlag){
								target_pst.execute();
								sourceConn.commit();
							}else{
								target_pst.addBatch();
							}
							longvarcharFlag=false;

							if (data_length == (submit_num * submit_batch)) {
								submit_batch++;
								target_pst.executeBatch();
								sourceConn.commit();
								logger.info(tableName+"线程"+this.threadNumber+"提交"+submit_num+"成功!");
							}
							skip_dirty_data = true;
							
						}catch(SQLException e2){
							//e2.printStackTrace();
							sourceCount = sourceCount-submit_num;
							e2.getNextException().printStackTrace();				
							no_skip_dirty_data =false;
							try {
								sourceConn.rollback();
							} catch (SQLException e1) {
								e1.printStackTrace();
							}
							/*if(!"Y".equalsIgnoreCase(tableTask.getSkipDirtyData())){	
								new SQLException("不能跳过脏数据:"+e2.getMessage());
							}*/
							
						}

				}
				
				
				try{
					
					if(data_length%submit_num>=1){
//						    target_pst.addBatch();
						    target_pst.executeBatch();
						    sourceConn.commit();
						    skip_dirty_data = true;
					logger.info(tableName+"线程"+this.threadNumber+"提交"+(data_length%submit_num)+"成功!");	    
						    
					}
				    
				}catch(SQLException e2){
					sourceCount = sourceCount-(data_length%submit_num);
					no_skip_dirty_data =false;
					e2.getNextException().printStackTrace();		
					try {
						sourceConn.rollback();
					} catch (SQLException e1) {
						e1.printStackTrace();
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
					

			} catch (Exception e) {
				logFlag++;
				if(20>=logFlag){
					e.printStackTrace();
				}
	            //4_2.执行完分页线程更新状态
				super.updateTablePagingStatus(this.id, 3);
				
				try {
					sourceConn.rollback();
				} catch (SQLException e1) {
					e1.printStackTrace();
				}
				e.printStackTrace();
			} finally {
	            //线程结束后处理
				super.superupdateTableTaskCount(this.tableTask.getTableId(),sourceCount);
				boolean onThreadFinished = onLocalThreadFinished(task,tableTask,tableTmp,sourceConn,tableName);
				super.updateTaleHis(tableTask, task);
				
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
						sourceConn.commit();
						sourceConn.close();
					}
				} catch (SQLException e) {
					e.printStackTrace();
				}
				
				
				logger.info("DB2本地脱敏["+tableName+"]线程"+this.threadNumber+"结束!");
			}

	}

	private String getRidSelectSql(List colNames) {
		
		String where = this.thread_sql.substring(this.thread_sql.indexOf("where"));
		StringBuffer sb = new StringBuffer();
		sb.append(" select ");
		for(int i=0;i<colNames.size();i++){
			String colName = colNames.get(i) + "";
			sb.append(colName).append(",");
		}
		String selectSql = sb.append("rid("+this.tableName+") rn").append(" from ").append(this.tableName)
		.append(" ").append(where).toString();
		logger.info(">>DB2LocalUpdateThread>>selectSql>>>:"+selectSql);
		
		return selectSql;
	}
	private String getRidUpdateSql(List colNames) {
		
		StringBuffer updateSb = new StringBuffer();
		updateSb.append("update ").append(this.tableName).append(" set ");
		for(int i=0;i<colNames.size();i++){
			String colName = colNames.get(i) + "";
			updateSb.append(colName).append("=?");
			if(i != colNames.size()-1)
				updateSb.append(",");
		}
		String updateSql = updateSb.append(" where rid(").append(this.tableName).append(")=? ").toString();
		logger.info(">>DB2LocalUpdateThread>>updateSql>>>:"+updateSql);
		
		return updateSql;
	}
	/*********************************针对DB2(v8版本)**********************************************************/
    private String getPrimarySelectSql(List colNames) {
		
    	List<String> list = getPrimaryList();
    	logger.info(">>DB2LocalUpdateThread>>this.thread_sql>>>:"+this.thread_sql);
		String tempString = this.thread_sql.substring(this.thread_sql.indexOf(" from ")+6);
		logger.info(">>DB2LocalUpdateThread>>tempString>>>:"+tempString);
		StringBuffer sb = new StringBuffer();
		sb.append(" select ");
		//Map<String,String> map = new HashMap<String, String>();
		
		for(int i=0;i<colNames.size();i++){
			String colName = colNames.get(i) + "";
			sb.append(colName).append(",");
			//map.put(colName, colName);
		}
		for (int k=0; k<list.size();k++) {
			
			//if(!map.containsKey(list.get(k))){
				sb.append(list.get(k)+" TAB_"+k+",");
			//}
		}
		String selectSql = sb.toString().substring(0,sb.toString().lastIndexOf(","))+" from "+tempString ;
		logger.info(">>DB2LocalUpdateThread>>selectSql>>>:"+selectSql);
		
		return selectSql;
	}
	private String getPrimaryUpdateSql(List colNames) {
		
		List<String> list = getPrimaryList();
		StringBuffer updateSb = new StringBuffer();
		updateSb.append("update ").append(this.tableName).append(" set ");
		for(int i=0;i<colNames.size();i++){
			String colName = colNames.get(i) + "";
			updateSb.append(colName).append("=?");
			if(i != colNames.size()-1)
				updateSb.append(",");
		}
		updateSb.append(" where ");
		for (String primaryKey : list) {
			
			updateSb.append(primaryKey).append(" =? and ");
		}
		String updateSql = updateSb.toString().substring(0, updateSb.toString().lastIndexOf("and"));
		logger.info(">>DB2LocalUpdateThread>>updateSql>>>:"+updateSql);
		
		return updateSql;
	}
	
	private List<String> getPrimaryList(){
		
		Connection conn = null;
		Statement statement = null;
		ResultSet rst = null;
		List<String> list = new ArrayList<String>();
		String tabName = tableName.substring(tableName.lastIndexOf(".")+1).replace("\"", "\'");
		try {
			String  sql = "select A.TABNAME, B.COLNAME  from syscat.tabconst A ,SYSCAT.KEYCOLUSE B "+
				      "WHERE A.CONSTNAME = B.CONSTNAME  AND  A.TABNAME = B.TABNAME AND  A.TYPE='P' AND A.TABNAME= "+tabName;
			conn = getDbConnection(this.tableTask.getSourceId());
			statement = conn.createStatement();
			rst = statement.executeQuery(sql);
			while(rst.next()){
				String primaryKey = rst.getString("COLNAME");
				list.add(primaryKey);
			}
		} catch (Exception e) {
			e.printStackTrace();
		}finally{
				try {
					
					if(statement !=null)
					statement.close();
					
					if(rst != null)
					rst.close();
					
					if(conn !=null)
				    conn.close();
				} catch (SQLException e) {
					// TODO Auto-generated catch block
					e.printStackTrace();
				}
				
		}
		
		return list;
	}
	
	/*****************************************针对DB2(v8版本)*****************************************************/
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
			}
		return true;
	}

}
