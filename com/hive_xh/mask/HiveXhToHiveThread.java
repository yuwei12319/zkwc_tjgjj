package com.hive_xh.mask;

import java.io.IOException;
import java.io.InputStream;
import java.sql.Blob;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;

import org.apache.hive.jdbc.HivePreparedStatement;
import org.apache.log4j.Logger;

import beans.JavaClassReaderInterface;

import com.core.mask.DbToDbThread;
import com.core.pool.ThreadPool;
import com.core.scan.MaskingInfo;
import com.core.utils.Helper;
import com.core.utils.RetMsg;
import com.oracle.utils.OracleBroker;
import com.zhhr.dao.TableColumnsTaskMapper;
import com.zhhr.entity.TableColumnsTask;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.SpringUtil;

/**
 * hive,insert脱敏线程
 * @author zcy
 */
@SuppressWarnings("unchecked")
public class HiveXhToHiveThread extends DbToDbThread implements Runnable {

	Logger logger = Logger.getLogger(HiveXhToHiveThread.class);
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
	static String nullValue = "NULL";
	
	int pagingNumber=0;
	int logFlag=0;
	
	public HiveXhToHiveThread(int pagingNumber,ThreadPool pool,Task task,TableTask tableTask, String sourceId,
			String sourceOwner, String sourceTable, String targetId,
			String targetOwner, String targetTable, String thread_sql,String tablePaging_id,boolean isTaskRun,
			String realPath,String databasecharacter) {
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
	}

	public Connection getDbConnection(String sourceTargetId) {
		OracleBroker ob = new OracleBroker();
		Connection conn = ob.getOracleConnById(sourceTargetId);
		return conn;
	}
	/**
	 * 从list<TableColumnsTask>中预处理类型为非分区表的sql
	 * @param list
	 * @return
	 */
	@SuppressWarnings("unchecked")
	public String getPretreatSql(String targetOwner,String targetTable,List<TableColumnsTask> list){	
	 String pre_sql="insert into " + targetOwner + "." + targetTable +" ";
		StringBuffer target_insert_coulumn = new StringBuffer();
		StringBuffer target_insert_value= new StringBuffer();
		
		for (Iterator it = list.iterator(); it.hasNext();) {
			TableColumnsTask column = (TableColumnsTask) it.next();
			target_insert_coulumn.append(column.getColumnName() + ",");
			target_insert_value.append("?,");
		}
		pre_sql += "("+target_insert_coulumn.toString()+")";
		pre_sql += " values("+target_insert_value.toString()+")";
		pre_sql = pre_sql.replace(",)", ")");
		return pre_sql;	
	}
	/**
	 *  获取预处理类型为分区表的sql
	 * @param targetOwner
	 * @param targetTable
	 * @param list
	 * @param partition_coulumns 分区地段
	 * @param partition_seqs 分区排序号
	 */
	private String getPretreatPartionSql(String targetOwner, String targetTable,List<TableColumnsTask> list,List<String> partition_coulumns,List<Integer> partition_seqs) {

		// insert into +tableName+ partition(分区字段=) (非分区字段) values(值);
		String pre_sql = "insert into " + targetOwner + "." + targetTable
				+ "  partition(";
		StringBuffer target_partition_coulumn = new StringBuffer();
		StringBuffer target_insert_coulumn = new StringBuffer();
		StringBuffer target_insert_value = new StringBuffer();
		// 拼接分区字段
		for (String coulumn : partition_coulumns) {
			target_partition_coulumn.append(coulumn).append("=?,");
		}
		// 分区字段排序号都在非分区字段的排序号大
		int minSeq = Collections.min(partition_seqs);
		// 拼接非分区字段
		for (Iterator it = list.iterator(); it.hasNext();) {
			TableColumnsTask column = (TableColumnsTask) it.next();
			if (column.getSeq() < minSeq) {
				target_insert_coulumn.append(column.getColumnName() + ",");
				target_insert_value.append("?,");
			}

		}
		// 拼接分区插入语句
		pre_sql += target_partition_coulumn.toString() + ") ";
		pre_sql += "(" + target_insert_coulumn.toString() + ") ";
		pre_sql += " values(" + target_insert_value.toString() + ")";
		pre_sql = pre_sql.replace(",)", ")");
		return pre_sql;
	}
	/**
	 *  设置预处理sql的values
	 * @param source_rs
	 * @param target_pst
	 * @param clReader
	 * @param columnTypeName
	 * @param index
	 * @param source_Index
	 * @param target_index
	 * @throws Exception
	 */
	private void setPretreatSqlValues(ResultSet source_rs,
			PreparedStatement target_pst, JavaClassReaderInterface[] clReader,
			String columnTypeName, int index, int source_Index, int target_index)
			throws Exception {
//		logger.info("in setPretreatSqlValues..............");
        //字段类型:string,char,varchar
		if ("string".equalsIgnoreCase(columnTypeName)||
				"char".equalsIgnoreCase(columnTypeName)||
				"varchar".equalsIgnoreCase(columnTypeName)) {
			
			String strValue = source_rs.getString(source_Index);
			if(null==strValue)strValue = nullValue;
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
			
//			logger.info("strValue:"+strValue);
			target_pst.setString(target_index, strValue);
		
		}
		// 字段类型:tinyint, smalint, int, bigint
		else if (("tinyint".equalsIgnoreCase(columnTypeName))
				|| ("smalint".equalsIgnoreCase(columnTypeName))
				|| ("int".equalsIgnoreCase(columnTypeName))
				|| ("bigint".equalsIgnoreCase(columnTypeName))) {
			Long longValue = source_rs.getLong(source_Index);

			if(source_rs.wasNull()){
				target_pst.setString(target_index, "");
			}else{
				if (index >= 0) {
					longValue = clReader[index].encrypt(longValue);
				}
				target_pst.setLong(target_index, longValue);
//				logger.info("longValue:"+longValue);
			}

		}
		// 字段类型:float, double
		else if (("float".equalsIgnoreCase(columnTypeName))
				|| ("double".equalsIgnoreCase(columnTypeName))) {
			Double dValue=source_rs.getDouble(source_Index);
			if(source_rs.wasNull()){
				target_pst.setString(target_index, "");
			}else{
				if (index >= 0) {
					long temp = clReader[index].encrypt(dValue.longValue());
					dValue = Double.valueOf(temp);
				}
				target_pst.setDouble(target_index, dValue);
			}
//			 logger.info("dValue:"+dValue);
		}
		//字段类型:boolean
		else if (("boolean".equalsIgnoreCase(columnTypeName))){
			 Boolean bValue=source_rs.getBoolean(source_Index);
			 if (source_rs.wasNull()) {
					target_pst.setString(target_index, " ");
			} else {
				
				target_pst.setBoolean(target_index,bValue );
			}
//			 logger.info("bValue:"+bValue);
		 }
		// 字段类型:date, timestamp
		else if (("date".equalsIgnoreCase(columnTypeName))
				|| ("timestamp".equalsIgnoreCase(columnTypeName))) {
		java.sql.Date dateValue = source_rs.getDate(source_Index);
		if (source_rs.wasNull()) {
				target_pst.setString(target_index, " ");
		} else {
			if (index >= 0) {
					dateValue = clReader[index].encrypt(dateValue);
			}
			target_pst.setDate(target_index, dateValue);
		}
//		 logger.info("dateValue:"+dateValue);
		}
		//字段类型:binary
		else if (("binary".equalsIgnoreCase(columnTypeName))||
				 ("blob".equalsIgnoreCase(columnTypeName))){
				Blob blob = source_rs.getBlob(source_Index);
				if(null!=blob){
					InputStream inputStrm = blob.getBinaryStream();
					target_pst.setBinaryStream(source_Index, inputStrm,(int) blob.length());
				}else{
					target_pst.setNull(source_Index, 2004);
				}
		 }
		else{

			
			try {
				
				String strValue = source_rs.getString(source_Index);
				if(null==strValue)strValue = "";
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
				
//				logger.info("else-strValue:"+strValue);
				target_pst.setString(target_index, strValue);
			
			} catch (Exception e) {
				target_pst.setString(target_index, "");
			}
		
		}

	}
	
	public void run() {
		
	   logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"启动!执行sql=:"+this.thread_sql);
	   super.updateTableTaskStatus(this.tableTask.getTableId(), 8, 3);
	   boolean no_skip_dirty_data = true; //不过过脏数据
	   boolean skip_dirty_data = false; //跳过脏数据

        //1.获取连接,定义变量,提取本次执行的前提条件
		Connection sourceConn = getDbConnection(this.sourceId);
		Connection targetConn = getDbConnection(this.targetId);
		Statement source_st = null;
		PreparedStatement target_pst = null;
		ResultSet source_rs = null;
		//ResultSetMetaData rsmd = null;
		try {
			source_st = sourceConn.createStatement();
			source_rs = source_st.executeQuery(this.thread_sql);
			
			//	rsmd = source_rs.getMetaData();
		} catch (SQLException e2) {
			logger.error(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+">>前提条件出错:"+e2.getMessage());
			super.updateTablePagingStatus(tablePaging_id, 3);
			Helper.insertTableErrorInf(task, tableTask, "", "", this.thread_sql, 0, "前提条件出错:" + e2.getMessage());
			return;
		}
		
		String interfaceUrl = this.realPath+"/WEB-INF/classes/beans/";//set算法接口的路径
		String LOG_FILE_PATH =  ParamUtil.getParamValue("LOG_FILE_PATH");
		
		
		//2.正在执行中的线程设置表状态(不包含等待队列中的)
        //TableTaskManager.updateTableTaskStatus(this.tableTask.getTableId(), 3);//3执行中
		//logger.info(tableTask.getTableName()+":分页"+pagingNumber+" 开始执行!");
		
		//3.脱敏执行
		TableColumnsTaskMapper tctm = (TableColumnsTaskMapper) SpringUtil.getBean("tableColumnsTaskMapper");

		
		//获取所有的脱敏列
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
			Helper.insertTableErrorInf(task, tableTask, "", "", this.thread_sql, 0, "获取算法信息异常:" + e.getMessage());
			return;
		}
		List colNames = (List)maskingInfo.getMaskCols();
		//获取所有的算法
		JavaClassReaderInterface[] clReader= (JavaClassReaderInterface[])maskingInfo.getClReaders();
		
		List<TableColumnsTask> list = tctm.getTableColumnsTaskListByTableId(tableTask.getTableId());
		
		// 判断是否为分区表
	      List<String> partition_coulumns=new ArrayList<String>();
	      List<Integer> partition_seqs=new ArrayList<Integer>();
		 for(TableColumnsTask tct: list){
			 if(tct.getDescription()!=null){
				 partition_coulumns.add(tct.getColumnName());
				 partition_seqs.add(tct.getSeq());
			 }
		 }
			//获取预处理sql
		String target_insert_sql ="";
		if(partition_coulumns.size()>0){
			//分区表
			 target_insert_sql = this.getPretreatPartionSql(targetOwner,targetTable,list,partition_coulumns,partition_seqs);
		}else{
			//非分区
			 target_insert_sql = this.getPretreatSql(targetOwner,targetTable,list);
		}
			
		logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"插入sql=:"+target_insert_sql);
		
		try {
//			logger.info("targetConn :"+targetConn==null?"null":"not null");
			target_pst= targetConn.prepareStatement(target_insert_sql);
//			logger.info("target_pst :"+target_pst==null?"null":"not null");
			//targetConn.setAutoCommit(false);
		} catch (SQLException e2) {
			logger.error(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+">>预处理sql出现错误"+e2.getMessage());
			super.updateTablePagingStatus(tablePaging_id, 3);
			Helper.insertTableErrorInf(task, tableTask, "", target_insert_sql, this.thread_sql, 0, "预处理sql出现错误:" + e2.getMessage());
			return;
		}
		//long submit_num = tableTask.getSubmitNumber(); // 批量提交数
		//long submit_batch = 1; // 提交批次
		long sourceCount = 0L;
		String retMessage = "";//返回信息
	
		try {
			long data_length = 1L;
			//int noOfColumns = rsmd.getColumnCount();//列的数量
			int   noOfColumns=list.size();
			String column ="";
			int dataType=0;
		//	for ( ; source_rs.next(); data_length++) {
			
			while ((source_rs != null) && (source_rs.next())) {
				
				data_length++;
				++sourceCount;
				if(pool.IS_POOL_STOP){
					break;
				}
				int index=-1;
				
				String columnTypeName = null;
				int pstIndex=partition_seqs.size();
				 if(partition_coulumns.size()>0){
					 //分区表
					 //设置分区值
					 for(int count=0;count<partition_seqs.size();count++ ){
						 //查询出的数据第一例为row_number 所以 seq 相应的也要+1
						 columnTypeName = list.get(count).getDataType();
						 try {
						    setPretreatSqlValues( source_rs, target_pst, clReader,columnTypeName,index,partition_seqs.get(count)+1 ,count+1) ;
							}catch (Exception e) {
								retMessage = e.getMessage();
								logFlag++;
								if(20>=logFlag){
									
									logger.error(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"第"+count+"列"+column+";"+dataType+"类型异常:"+e.getMessage());
									e.printStackTrace();
								}
								
							} 
					 }
					 //设置values 
					  	for (int count = 0; count < noOfColumns&& count < (Collections.min(partition_seqs) - 1); count++) {
						column = list.get(count).getColumnName();
						columnTypeName = list.get(count).getDataType();
						index = colNames.indexOf(column);
						try {
							// 查询出的数据第一例为row_number 所以 seq 相应的也要+1
							setPretreatSqlValues(source_rs, target_pst,clReader, columnTypeName, index, count + 2,pstIndex + count + 1);
						} catch (Exception e) {
							retMessage = e.getMessage();
							logFlag++;
							if (20 >= logFlag) {

								logger.error(this.tableTask.getTableOwner()
										+ "." + this.tableTask.getTableName()
										+ "第" + count + "列" + column + ";"
										+ dataType + "类型异常:" + e.getMessage());
								e.printStackTrace();
							}

						}
					}
				 }else{
					 //非分区表
					  	for (int count=0;count<noOfColumns;count++) {
			     			  column=list.get(count).getColumnName();	
			     			  columnTypeName=list.get(count).getDataType();
							  index=colNames.indexOf(column);
							try {
								//查询出的数据第一例为row_number 所以 seq 相应的也要+1
//								logger.info("column:"+column);
//								logger.info("columnTypeName:"+columnTypeName);
								setPretreatSqlValues( source_rs, target_pst, clReader,columnTypeName,index,count+1 ,count+1) ;				
							}catch (Exception e) {
								retMessage = e.getMessage();
								logFlag++;
								if(20>=logFlag){
									
									logger.error(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"第"+sourceCount+"行");
									logger.error(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"第"+count+"列"+column+";"+dataType+"类型异常:"+e.getMessage());
									e.printStackTrace();
								}
								
							}
						}
				 }
//				 logger.info("before execute"+"第"+sourceCount+"行");
				target_pst.execute();
//				 logger.info("after execute"+"第"+sourceCount+"行");
				skip_dirty_data = true;
				no_skip_dirty_data=false;

			}


			
			
		} catch (SQLException e) {
			retMessage = e.getMessage();
			logFlag++;
			if(20>=logFlag){
				e.printStackTrace();
				logger.error(this.targetOwner+this.targetTable+e.getMessage());
			}
            //4_2.执行完分页线程更新状态
			super.updateTablePagingStatus(tablePaging_id, 3);
			Helper.insertTableErrorInf(task, tableTask, "", target_insert_sql, this.thread_sql, 0, e.getMessage());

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
			
			super.superupdateTableTaskCount(this.tableTask.getTableId(),sourceCount);
			
			
			boolean onThreadFinished = super.onThreadFinished(tableTask,task,targetConn,sourceConn);
			logger.debug(onThreadFinished);
			
			//6.释放资源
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
			if (null != sourceConn) {
				try {
					sourceConn.close();
				} catch (SQLException e) {
					e.printStackTrace();
				}
			}

			
			if (null != targetConn) {
				try {
					targetConn.close();
				} catch (SQLException e) {
					e.printStackTrace();
				}
			}
		}
		logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"结束!");
	}

}
