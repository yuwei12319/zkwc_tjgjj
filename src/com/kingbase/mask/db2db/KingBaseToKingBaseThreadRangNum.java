package com.kingbase.mask.db2db;

import java.io.BufferedReader;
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
import java.text.DecimalFormat;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.TimeZone;

import oracle.sql.ARRAY;

import org.apache.log4j.Log4jUtil;
import org.apache.log4j.Logger;

import beans.JavaClassReaderInterface;

import com.core.mask.DbToDbThread;
import com.core.mask.TableTaskManager;
import com.core.mask.TaskManager;
import com.core.pool.ThreadPool;
import com.core.scan.MaskingInfo;
import com.core.utils.Helper;
import com.core.utils.RetMsg;
import com.core.utils.StringUtils;
import com.oracle.utils.OracleBroker;
import com.oracle.utils.OracleHelper;
import com.zhhr.dao.TableColumnsTaskMapper;
import com.zhhr.entity.TableColumnsTask;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.SpringUtil;

/**
 * oracle脱敏线程
 * @author zcy
 */
@SuppressWarnings("unchecked")
public class KingBaseToKingBaseThreadRangNum extends DbToDbThread implements Runnable {

	Logger logger = Logger.getLogger(KingBaseToKingBaseThreadRangNum.class);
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
	List<String> num_cols = null;//需要特殊处理的数字列
	List<String> per_cols = null;//百分比上下浮动30%的列
	String cols = "";
	
	int pagingNumber=0;
	int logFlag=0;
	
	Map<String,Boolean> tempClientInfoMap;
	String colName;
	
	public KingBaseToKingBaseThreadRangNum(int pagingNumber,ThreadPool pool,Task task,TableTask tableTask, String sourceId,
			String sourceOwner, String sourceTable, String targetId,
			String targetOwner, String targetTable, String thread_sql,String tablePaging_id,boolean isTaskRun,
			String realPath,String databasecharacter,Map tempClientInfoMap,String colName,String cols,List<String> num_cols,List<String> per_cols) {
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
		this.tempClientInfoMap =tempClientInfoMap;
		this.colName = colName;
		this.cols = cols;
		this.num_cols = num_cols;
		this.per_cols = per_cols;
	}

	public Connection getDbConnection(String sourceTargetId) throws Exception {
		OracleBroker ob = new OracleBroker();
		//Connection conn = ob.getOracleConnById(sourceTargetId);
		Connection conn = ob.getOracleConnById(sourceTargetId,null);
		return conn;
	}

	public void run() {
		Logger task_logger = Log4jUtil.getLogger("TASK_"+this.task.getId());
	   logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"启动!执行sql=:"+this.thread_sql);
	   task_logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"启动!执行sql=:"+this.thread_sql);
	   super.updateTableTaskStatus(this.tableTask.getTableId(), 8, 3);
	   boolean no_skip_dirty_data = true; //不过过脏数据
	   boolean skip_dirty_data = false; //跳过脏数据

        //1.获取连接,定义变量,提取本次执行的前提条件
		Connection sourceConn = null;
		try {
			  logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"获取源连接开始..!");
			  task_logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"获取源连接开始..!");
			sourceConn = getDbConnection(this.sourceId);
			  logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"获取源连接成功!");
			  task_logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"获取源连接成功!");
		} catch (Exception e4) {
			logger.error(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+">>获取源连接异常:"+e4.getMessage());
			task_logger.error(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+">>获取源连接异常:"+e4.getMessage());
			super.updateTablePagingStatus(tablePaging_id, 3);
			Helper.insertTableErrorInf(task, tableTask, "", "", this.thread_sql, 0, "获取源链接异常:"+e4.getMessage());
			TableTask TableTask = new TableTask();
			TableTask.setTableId(this.tableTask.getTableId());
			TableTask.setStatus(5);
			TableTask.setRetmessage(StringUtils.getRetMessage(">>获取源连接异常:"+e4.getMessage(), 300));
			TableTaskManager.updateTableTask(TableTask);
			TaskManager.updateTaskStatus(this.tableTask.getTaskId(), 5);
			
			TaskManager.updateTaskEndDate(this.tableTask.getTaskId(), new java.util.Date());
			
			try {
				if (null != sourceConn && !sourceConn.isClosed()) {
					sourceConn.close();
					sourceConn = null;
				}
			} catch (SQLException e) {
				// TODO Auto-generated catch block
				
				examineSqlException(9999,task.getId(), this.pool);
				
				e.printStackTrace();
			}
			
		//	this.pool.destroyPool();
		//	TaskManager.taskMap.remove(this.task.getId());
			
			//-----------
			
			//--------------
			return;
		}
		Connection targetConn  = null;
		try {
			 logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"获取目标连接开始..!");
			 task_logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"获取目标连接开始..!");
			targetConn = getDbConnection(this.targetId);
			 logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"获取目标连接成功!");
			 task_logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"获取目标连接成功!");
		} catch (Exception e4) {
			logger.error(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+">>获取目标连接异常:"+e4.getMessage());
			task_logger.error(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+">>获取目标连接异常:"+e4.getMessage());
			super.updateTablePagingStatus(tablePaging_id, 3);
			TableTask TableTask = new TableTask();
			TableTask.setTableId(this.tableTask.getTableId());
			TableTask.setStatus(5);
			TableTask.setRetmessage(StringUtils.getRetMessage(">>获取目标连接异常:"+e4.getMessage(), 300));
			TableTaskManager.updateTableTask(TableTask);
			
			TaskManager.updateTaskStatus(this.tableTask.getTaskId(), 5);
			TaskManager.updateTaskEndDate(this.tableTask.getTaskId(), new java.util.Date());
			Helper.insertTableErrorInf(task, tableTask, "", "", this.thread_sql, 0, "获取目标链接异常:"+e4.getMessage());
			try {
				if (null != targetConn && !targetConn.isClosed()) {
					targetConn.close();
					targetConn = null;
				}
			} catch (SQLException e) {
				// TODO Auto-generated catch block
				
				e.printStackTrace();
			}
			examineSqlException(9999,task.getId(), this.pool);
			//-----------
			
			//--------------
			
			return;
		}
		Statement source_st = null;
		PreparedStatement target_pst = null;
		ResultSet source_rs = null;
		ResultSetMetaData rsmd = null;
		
		//3.脱敏执行
		TableColumnsTaskMapper tctm = (TableColumnsTaskMapper) SpringUtil.getBean("tableColumnsTaskMapper");
		List<TableColumnsTask> list = tctm.getTableColumnsTaskListByTableId(tableTask.getTableId());
		
		boolean LONG_RAW_1 = false;
		boolean LONG_RAW = false;
		boolean CLOB = false;
		boolean NLOB = false;
		boolean BLOB = false;
		
		//LONG_RAW = true;   带有long_raw  而且不带 BLOB  NLOB CLOB

		
		for(TableColumnsTask tableColumnsTask:list){
			if(tableColumnsTask.getDataType().equalsIgnoreCase("LONG RAW")){
				LONG_RAW_1 = true;
			}
			
			if(tableColumnsTask.getDataType().equalsIgnoreCase("CLOB")){
				CLOB = true;
			}
			
			if(tableColumnsTask.getDataType().equalsIgnoreCase("NLOB")){
				NLOB = true;
			}
			
			if(tableColumnsTask.getDataType().equalsIgnoreCase("BLOB")){
				BLOB = true;
			}
		}
		
		if((BLOB && LONG_RAW_1 ) || (NLOB  && LONG_RAW_1) || (CLOB  && LONG_RAW_1)){ //没有CLOB，NLOB，BLOB 但是有LONG_RAW
			LONG_RAW=false;
		}else if(LONG_RAW_1){ //有LONG_RAW
			LONG_RAW=true;
		}else{
			LONG_RAW=false;
		}
		
		
		try {
			logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"执行查询语句开始..");
			task_logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"执行查询语句开始..");
			
			source_st = sourceConn.createStatement(ResultSet.TYPE_SCROLL_SENSITIVE,ResultSet.CONCUR_READ_ONLY);
			logger.info("处理前查询语句>>："+this.thread_sql);
			task_logger.info("处理前查询语句>>："+this.thread_sql);
			
			
			//select * from (select * from application_version ) where rownum=1
			//union all 
			//SELECT "SN","FILE_NAME","FILE_CONTENT","LAST_MODIFY","FILE_SIZE","OP","FLAG","TERMINAL","FILE_TYPE" FROM "CSSIMIS"."APPLICATION_VERSION" where rownum=1
			
			if(LONG_RAW){
				this.thread_sql = 
					
					"select "+this.cols+
					
					" from ("+this.thread_sql+") where rownum=1"
					
					+" union all "+ this.thread_sql;
			}
			
			logger.info("处理后查询语句>>："+this.thread_sql);
			task_logger.info("处理后查询语句>>："+this.thread_sql);
			
			
			source_rs = source_st.executeQuery(this.thread_sql);
			rsmd = source_rs.getMetaData();
		} catch (SQLException e2) {
			examineSqlException(e2.getErrorCode(),task.getId(), this.pool);
			logger.error(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+">>前提条件出错:"+e2.getMessage()+"执行sql==:["+this.thread_sql+"]");
			task_logger.error(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+">>前提条件出错:"+e2.getMessage()+"执行sql==:["+this.thread_sql+"]");
			super.updateTablePagingStatus(tablePaging_id, 3);
			Helper.insertTableErrorInf(task, tableTask, "", "", this.thread_sql, 0, "获取前提条件异常:"+e2.getMessage());
			return;
		}
		
		String interfaceUrl = this.realPath+"/WEB-INF/classes/beans/";//set算法接口的路径
		String LOG_FILE_PATH =  ParamUtil.getParamValue("LOG_FILE_PATH");
		
		//2.正在执行中的线程设置表状态(不包含等待队列中的)
        //TableTaskManager.updateTableTaskStatus(this.tableTask.getTableId(), 3);//3执行中
		//logger.info(tableTask.getTableName()+":分页"+pagingNumber+" 开始执行!");
		
		//获取所有的脱敏列
		MaskingInfo maskingInfo = null;
		Helper helper = new Helper();
		try {
			logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"获取脱敏信息开始..");
			task_logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"获取脱敏信息开始..");
			maskingInfo = helper.getRuleAssigns(LOG_FILE_PATH,interfaceUrl,tableTask.getTableId());
			logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"获取脱敏信息成功!");
			task_logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"获取脱敏信息成功!");
		} catch (Exception e) {
			logger.error(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+">>获取脱敏信息出错:"+e.getMessage());
			task_logger.error(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+">>获取脱敏信息出错:"+e.getMessage());
			e.printStackTrace();
			RetMsg retMsg = new RetMsg();
			retMsg.setRetCode("9972");
			retMsg.setRetMessage("获取算法信息异常:"+e.getMessage());
			super.updateTablePagingStatus(tablePaging_id, 3);
			Helper.insertTableErrorInf(task, tableTask, "", "", this.thread_sql, 0, "获取算法信息异常:"+e.getMessage());
			return;
		}
		List colNames = (List)maskingInfo.getMaskCols();
		//获取所有的算法
		JavaClassReaderInterface[] clReader= (JavaClassReaderInterface[])maskingInfo.getClReaders();
		
		try {
			logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"移除虚拟列开始..");
			task_logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"移除虚拟列开始..");
			list = OracleHelper.removeVirtualColumnsInList("ORACLE", sourceConn, list, this.tableTask);
			logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"移除虚拟列成功!");
			task_logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"移除虚拟列成功!");
		} catch (Exception e3) {
			logger.error("ORACLE  :"+this.tableTask.getTableName()+": 移除虚拟列失败!"+e3.getMessage());
			task_logger.error("ORACLE  :"+this.tableTask.getTableName()+": 移除虚拟列失败!"+e3.getMessage());
			e3.printStackTrace();
		
			super.updateTablePagingStatus(tablePaging_id, 3);
			Helper.insertTableErrorInf(task, tableTask, "", "", this.thread_sql, 0, "移除虚拟列异常:"+e3.getMessage());
			return;
		}
		Map<String,Map<String,BigDecimal>> per_datas = null;
		if(null != per_cols && per_cols.size()>0){
			try {
				//对百分比列进行特殊处理
				per_datas = OracleHelper.getPerDates(sourceConn,per_cols,this.thread_sql);
				DecimalFormat df = new DecimalFormat("######0.00");
				String data_str = "";
				//对数据进行排序,更改
				for(Entry<String,Map<String,BigDecimal>> entry:per_datas.entrySet()){
					Map<String, BigDecimal> data = entry.getValue();
					//对数据进行排序
					data = OracleHelper.sortByValue(data);
					//对数据进行百分比随机
					BigDecimal temp = new BigDecimal(0);
					long i = 0l;
					for (Entry<String,BigDecimal> data_entry:data.entrySet()) {
						i++;
						if(i==data.size()){
							data_entry.setValue(data_entry.getValue().subtract(temp));
							break;
						}
						BigDecimal per_data = data_entry.getValue();
						data_str = df.format(per_data);
						if(temp.doubleValue()<=0){//为负数,相加
							BigDecimal raseData = StringUtils.raseData(data_str);
							data_entry.setValue(raseData);
							temp = temp.add(raseData.subtract(per_data));
						}else{//为正数,相减
							BigDecimal reduceData = StringUtils.reduceData(data_str);
							data_entry.setValue(reduceData);
							temp = temp.subtract(per_data.subtract(reduceData));
						}
						
						
					}
					entry.setValue(data);
				}
				//====end====
			} catch (SQLException e3) {
				logger.error("ORACLE  :"+this.tableTask.getTableName()+": 百分比获取值失败!"+e3.getMessage());
				task_logger.error("ORACLE  :"+this.tableTask.getTableName()+": 百分比获取值失败!"+e3.getMessage());
				e3.printStackTrace();
				super.updateTablePagingStatus(tablePaging_id, 3);
				Helper.insertTableErrorInf(task, tableTask, "", "", this.thread_sql, 0, "百分比获取值失败:"+e3.getMessage());
				return;
			} catch (Exception e) {
				logger.error("ORACLE  :"+this.tableTask.getTableName()+": 百分比获取值失败!"+e.getMessage());
				task_logger.error("ORACLE  :"+this.tableTask.getTableName()+": 百分比获取值失败!"+e.getMessage());
				e.printStackTrace();
				super.updateTablePagingStatus(tablePaging_id, 3);
				Helper.insertTableErrorInf(task, tableTask, "", "", this.thread_sql, 0, "百分比获取值失败:"+e.getMessage());
				return;
			}
		}
		String target_insert_sql = super.getOraclePretreatSql(targetOwner,targetTable,list);
		
		logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"插入sql=:"+target_insert_sql);
		task_logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"插入sql=:"+target_insert_sql);
		long tempClientInfo=0L;
		try {
			target_pst= targetConn.prepareStatement(target_insert_sql);
			targetConn.setAutoCommit(false);
		} catch (Exception e2) {
			logger.error(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+">>预处理sql出现错误"+e2.getMessage()+"执行SQL=:["+target_insert_sql+"]");
			task_logger.error(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+">>预处理sql出现错误"+e2.getMessage()+"执行SQL=:["+target_insert_sql+"]");
			//logger.error(">>>>>>>>>>>预处理sql出现错误"+e2.getMessage());
			super.updateTablePagingStatus(tablePaging_id, 3);
			Helper.insertTableErrorInf(task, tableTask, "", target_insert_sql, this.thread_sql, 0, "预处理sql异常:"+e2.getMessage());
			return;
		}
		long submit_num = tableTask.getSubmitNumber(); // 批量提交数
		long submit_batch = 1; // 提交批次
		long targetCount = 0L;
		String retMessage = "";//返回信息
		long data_length = 0L;
		try {
			
			int noOfColumns = rsmd.getColumnCount();//列的数量
			String column ="";
			int dataType=0;
			String ColumnTypeName="";
			
			SimpleDateFormat df = new SimpleDateFormat("yyyy-MM-dd");
			
			long new_data_length=0L;
		//	for ( ; source_rs.next(); data_length++) {
			
			if(null!=this.colName){//白名单
					logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+">>this.tempClientInfoMap==:"+this.tempClientInfoMap.toString());
					task_logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+">>this.tempClientInfoMap==:"+this.tempClientInfoMap.toString());
				
			}
			
			//===特殊处理所需===
			Map<String,BigDecimal> nums_map = new HashMap<String, BigDecimal>();//保存第一行数据所需
			Map<String,String> str_map = new HashMap<String, String>();//保存第一行数据所需
			Map<String,Date> time_map = new HashMap<String, Date>();//保存第一行数据所需
			Map<String,Blob> blob_map = new HashMap<String, Blob>();//保存第一行数据所需
			Map<String,oracle.sql.CLOB> clob_map = new HashMap<String, oracle.sql.CLOB>();//保存第一行数据所需
			Map<String,byte[]> byte_map = new HashMap<String, byte[]>();//保存第一行数据所需
			Map<String,Object> obj_map = new HashMap<String, Object>();//保存第一行数据所需
			Map<String,InputStream> stream_map = new HashMap<String, InputStream>();//保存第一行数据所需
			long count_num = 0;//判断第一行和最后一行所需
			source_rs.last();//指针移动到最后一行
			long row = source_rs.getRow();//获取结果集总行数
			source_rs.beforeFirst();//指针移动到第一行
			//===end===
			while ((source_rs != null) && (source_rs.next())) {
				
				
				if(null!=this.colName){//白名单
					try{
					//	logger.info(">>tempClientInfoMap==:"+this.tempClientInfoMap.toString());
					//	logger.info(">>this.colName==:"+this.colName);
						
						String colNameValue = source_rs.getString(this.colName);
						
						if(null == this.tempClientInfoMap.get(colNameValue) || this.tempClientInfoMap.get(colNameValue)!=true){//不在白名单的跳过
							continue;
						}else{
							++tempClientInfo;
						}
					}catch(Exception e){
						e.printStackTrace();
					}
					
					
				}
				
				count_num++;
				data_length++;
				targetCount++;
				if(pool.IS_POOL_STOP){
					break;
				}
				
				int index=-1;
				
				
				for (int count=1;count<=noOfColumns;count++) {
					 column = rsmd.getColumnName(count);
					 if("huarui_id".equalsIgnoreCase(column)){
						 continue;
					 }
					 dataType = rsmd.getColumnType(count); 
					 ColumnTypeName = rsmd.getColumnTypeName(count);
				//	 System.out.println(column+"--"+dataType+"=="+count);
//					if("AAE035".equalsIgnoreCase(column)){
//						System.out.println(column);
//					}
					index=colNames.indexOf(column);
					
					try {
						if ((dataType == 12) || (dataType == 1)
								|| (dataType == -15)
								|| (dataType == -16)
								|| (dataType == -9)
								|| (dataType == -1)) {
						//	System.out.println(">>count==:"+count);
							//System.out.println(">>count==:"+source_rs.getString(count));
							String strValue = "";
							
							if(dataType == -1){
								try{
									strValue = source_rs.getString(count);	
								//	System.out.println("count=:"+count+"||strValue==:"+strValue);
								}catch(Exception e){
									//e.printStackTrace();
									no_skip_dirty_data =false;
									retMessage = "第"+count+"列字段["+column+"]类型["+ColumnTypeName+"]异常:"+ e.getMessage();
									/*logFlag++;
									if(20>=logFlag){
										logger.error(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"第"+count+"列异常:"+e.getMessage());
									}*/
									strValue ="";
									
								}
								 
							}else{
								 strValue = source_rs.getString(count);
							}
								//乱序
								if(count_num==1){//记录第一行数据
									if(null != num_cols && num_cols.contains(column)){
										str_map.put(column, strValue);
									}
								}
								
								if(null != num_cols && num_cols.contains(column)){
									if(count_num ==row){//最后一行
										target_pst.setString(count,clReader[index].encrypt(str_map.get(column)));
									}else{
										source_rs.next();
										if (null == source_rs.getString(count)) {
											target_pst.setNull(count, 12);
										}else{
											target_pst.setString(count,clReader[index].encrypt(source_rs.getString(count)));
										}
										source_rs.previous();
									}
								}else{
									if(null==strValue){
									//if(source_rs.wasNull()){
										target_pst.setNull(count, 12);
										continue;
									}
									//strValue = strValue.replace("ÿ", ""); 
									if (index >= 0) {
										if ("".equals(strValue.trim())) {
											strValue = " ";
										}else{
											if(this.databasecharacter!=null&&(("WE8ISO8859P1".equals(this.databasecharacter.trim())||"US7ASCII".equals(this.databasecharacter.trim())))){
												strValue = new String(strValue.getBytes("ISO-8859-1"),"GBK");
											}
											strValue = clReader[index].encrypt(strValue);
										}
										target_pst.setString(count,strValue);
									}else{
										target_pst.setString(count,strValue);
									}
								}
						}else if ((dataType == 2) || (dataType == 3)
								|| (dataType == 4) || (dataType == 5)
								|| (dataType == -5) || (dataType == -6)
								|| (dataType == 7) || (dataType == 6)
								|| (dataType == -7) || (dataType == 8)
								|| (dataType == 100) || (dataType == 101)) {
							BigDecimal tempLV = source_rs.getBigDecimal(count);
							if(count_num==1){//记录第一行数据
								if(null != num_cols && num_cols.contains(column)){
									nums_map.put(column, tempLV);
								}
							}
							
							if(null != num_cols && num_cols.contains(column)){
								if(count_num ==row){//最后一行
									target_pst.setBigDecimal(count,BigDecimal.valueOf(clReader[index].encrypt(nums_map.get(column).longValue())));
								}else{
									source_rs.next();
									if (null == source_rs.getBigDecimal(count)) {
										target_pst.setNull(count, -5);
									}else{
										target_pst.setBigDecimal(count,BigDecimal.valueOf(clReader[index].encrypt(source_rs.getBigDecimal(count).longValue())));
									}
									source_rs.previous();
								}
							}else{
								if (tempLV == null) {
									target_pst.setNull(count, -5);
								}else{
									if(null != per_cols && per_cols.size()>0 && per_cols.contains(column)){//百分比浮动脱敏
										try {
											tempLV = per_datas.get(column).get(source_rs.getString("huarui_id"));
											if(null==tempLV){
												target_pst.setNull(count, -5);
											}else{
												target_pst.setBigDecimal(count,tempLV);
											}
										} catch (Exception e) {
											target_pst.setNull(count, dataType);
											logger.error(">>>>>>>>>>>>>>>>>>>>获取百分比值错误!"+e.getMessage());
											task_logger.error(">>>>>>>>>>>>>>>>>>>>获取百分比值错误!"+e.getMessage());
										}
									}else{
											if (index >= 0) {
												long temp = clReader[index].encrypt(tempLV.longValue());
												tempLV = BigDecimal.valueOf(temp);
											}
											target_pst.setBigDecimal(count,tempLV);
									}
								}
							}
						} else if ((dataType == 93) || (dataType == 91) || (dataType == -101) || (dataType == -102)){
							if(dataType == 91 || dataType == 93){
								Timestamp ob = null;
								try {
									ob = source_rs.getTimestamp(count);
//									throw  new Exception("1234");
								} catch (Exception e) {
									java.util.Date date = df.parse("0001-01-01");
									ob = new Timestamp(date.getTime());
								}
//								if("AAE035".equalsIgnoreCase(column))System.out.println(ob.toLocaleString());
								//乱序
								if(count_num==1){//记录第一行数据
									if(null != num_cols && num_cols.contains(column)){
										time_map.put(column, (Date)source_rs.getDate(count));
									}
								}
								
								if(null != num_cols && num_cols.contains(column)){
									if(count_num ==row){//最后一行
										target_pst.setTimestamp(count,new Timestamp(clReader[index].encrypt(time_map.get(column)).getTime()));
									}else{
										source_rs.next();
										if (null == source_rs.getTimestamp(count)) {
											target_pst.setNull(count, dataType);
										}else{
											target_pst.setTimestamp(count,new Timestamp(clReader[index].encrypt((Date)source_rs.getDate(count)).getTime()));
										}
										source_rs.previous();
									}
								}else{
									if (ob == null) {
										target_pst.setNull(count, dataType);
									}else{
										if (index >= 0) {
											Timestamp _ts_value = new Timestamp(clReader[index].encrypt((Date)source_rs.getDate(count)).getTime());
											target_pst.setTimestamp(count,_ts_value);
										}else{
											target_pst.setTimestamp(count, ob);
										}
									}
								}
							}
//							else if( dataType == 93){
//								Date ob = source_rs.getDate(count);
//								if (ob == null) {
//									target_pst.setNull(count, dataType);
//								}else{
//									if (index >= 0) {
//										ob = clReader[index].encrypt((Date)source_rs.getDate(count));
//										target_pst.setDate(count, ob);
//									}else{
//										target_pst.setDate(count, ob);
//									}
//								}
//							}
							else if(dataType == -101){
								Object ob = source_rs.getTimestamp(count,Calendar.getInstance(TimeZone.getTimeZone("GMT")));
								if(count_num==1){//记录第一行数据
									if(null != num_cols && num_cols.contains(column)){
										time_map.put(column, (Date)source_rs.getDate(count));
									}
								}
								
								if(null != num_cols && num_cols.contains(column)){
									if(count_num ==row){//最后一行
										target_pst.setTimestamp(count,new Timestamp(clReader[index].encrypt(time_map.get(column)).getTime()));
									}else{
										source_rs.next();
										if (null == source_rs.getTimestamp(count)) {
											target_pst.setNull(count, -101);
										}else{
											target_pst.setTimestamp(count,new Timestamp(clReader[index].encrypt((Date)source_rs.getDate(count)).getTime()));
										}
										source_rs.previous();
									}
								}else{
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
								}
							}else if(dataType == -102){
								Object ob = source_rs.getTimestamp(count,Calendar.getInstance(TimeZone.getDefault()));
								if(count_num==1){//记录第一行数据
									if(null != num_cols && num_cols.contains(column)){
										time_map.put(column, (Date)source_rs.getDate(count));
									}
								}
								
								if(null != num_cols && num_cols.contains(column)){
									if(count_num ==row){//最后一行
										target_pst.setTimestamp(count,new Timestamp(clReader[index].encrypt(time_map.get(column)).getTime()));
									}else{
										source_rs.next();
										if (null == source_rs.getTimestamp(count)) {
											target_pst.setNull(count, -102);
										}else{
											target_pst.setTimestamp(count,new Timestamp(clReader[index].encrypt((Date)source_rs.getDate(count)).getTime()));
										}
										source_rs.previous();
									}
								}else{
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
							}	
						}else{
							 if ((dataType == 2004) || (dataType == -2)){
								Blob blob = source_rs.getBlob(count);
								//乱序
								if(count_num==1){//记录第一行数据
									if(null != num_cols && num_cols.contains(column)){
										blob_map.put(column, blob);
									}
								}
								
								if(null != num_cols && num_cols.contains(column)){
									if(count_num ==row){//最后一行
										target_pst.setBinaryStream(count,blob_map.get(column).getBinaryStream(),(int)blob_map.get(column).length());
									}else{
										source_rs.next();
										if (null == source_rs.getBlob(count)) {
											target_pst.setNull(count, 2004);
										}else{
											target_pst.setBinaryStream(count,source_rs.getBlob(count).getBinaryStream(),(int)source_rs.getBlob(count).length());
										}
										source_rs.previous();
									}
								}else{
									if(null!=blob){
										InputStream inputStrm = blob.getBinaryStream();
										target_pst.setBinaryStream(count, inputStrm,(int) blob.length());
									}else{
										target_pst.setNull(count, 2004);
									}
								}
							}else if (dataType == 2005 ) {
								//	InputStream is = null;
								//	Clob clob = null;
									
									oracle.sql.CLOB contents=null; 
									
									try {
									
										//is = source_rs.getBinaryStream(count);
										
										
									//	System.out.println(">>content==:"+content);
										
									//	is = source_rs.getAsciiStream(count);
										// source_rs.getBinaryStream(count);
										contents = (oracle.sql.CLOB) source_rs.getClob(count);
										//乱序
										if(count_num==1){//记录第一行数据
											if(null != num_cols && num_cols.contains(column)){
												clob_map.put(column, contents);
											}
										}
										
										if(null != num_cols && num_cols.contains(column)){
											if(count_num ==row){//最后一行
												String content=""; 
												BufferedReader a = new BufferedReader(clob_map.get(column).getCharacterStream()); //以字符流的方式读入BufferedReader
												String str = "";
												while ((str = a.readLine()) != null) {
													content = content.concat(str); //最后以String的形式得到
												}
												StringReader sr = new StringReader(content);
												target_pst.setCharacterStream(count, sr,(int)content.length());
											}else{
												source_rs.next();
												if (null == source_rs.getClob(count)) {
													target_pst.setNull(count, dataType);
												}else{
													String content=""; 
													BufferedReader a = new BufferedReader(source_rs.getClob(count).getCharacterStream()); //以字符流的方式读入BufferedReader
													String str = "";
													while ((str = a.readLine()) != null) {
														content = content.concat(str); //最后以String的形式得到
													}
													StringReader sr = new StringReader(content);
													target_pst.setCharacterStream(count,sr,(int)content.length());
												}
												source_rs.previous();
											}
										}else{
											if (null != contents) {
												//String t = OracleHelper.getStringByIs(is);
												
												String content=""; 
												BufferedReader a = new BufferedReader(contents.getCharacterStream()); //以字符流的方式读入BufferedReader
												String str = "";
												while ((str = a.readLine()) != null) {
												content = content.concat(str); //最后以String的形式得到
												}
												StringReader sr = new StringReader(content);
												target_pst.setCharacterStream(count, sr,(int) content.length());
											} else {
												target_pst.setNull(count, dataType);
											}
										}
									//	clob = source_rs.getClob(count);
										// source_rs.getBinaryStream(count);
										/*if (null != clob) {
											
											target_pst.setClob(count, clob);
										} else {
											target_pst.setNull(count, dataType);
										}*/
										
									} catch (Exception e) {
										no_skip_dirty_data =false;
										logFlag++;
										
										/* column = rsmd.getColumnName(count);
										 dataType = rsmd.getColumnType(count); 
										 ColumnTypeName 
	*/									
										retMessage = "第"+count+"列字段["+column+"]类型["+ColumnTypeName+"]异常:"+ e.getMessage();
										if(20>=logFlag){
											logger.error(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"第"+count+"列异常:"+e.getMessage());
											task_logger.error(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"第"+count+"列异常:"+e.getMessage());
										}
									}
									
								}else if (dataType == -4) {// LONG RAW
								
								byte[] bytes = {};      
								
								
							//	InputStream is = null;
								try {
								//	try {
									bytes = source_rs.getBytes(count);
									//乱序
									if(count_num==1){//记录第一行数据
										if(null != num_cols && num_cols.contains(column)){
											byte_map.put(column, bytes);
										}
									}
									
									if(null != num_cols && num_cols.contains(column)){
										if(count_num ==row){//最后一行
											target_pst.setBytes(count,byte_map.get(column));
										}else{
											source_rs.next();
											if (null == source_rs.getBytes(count)) {
												target_pst.setNull(count, dataType);
											}else{
												target_pst.setBytes(count,source_rs.getBytes(count));
											}
											source_rs.previous();
										}
									}else{
										if (null != bytes) {
											//long len = blob.length();
								             //byte [] data = blob.getBytes(1,(int) len);
								         //    InputStream is = new ByteArrayInputStream(data);
											//String t = OracleHelper.getStringByIs(is);
											//StringReader sr = new StringReader(t);
											target_pst.setBytes(count, bytes);
											
											//System.out.println(">>>>>>>>>>>>>>>>>>>>>>>>>>>target_pst.setBytes(count, bytes)=========================:");
											
										}else {
											target_pst.setNull(count, dataType);
										}
									//	}catch(Exception e){
									//		target_pst.setNull(count, dataType);
									//	}
									//	is = source_rs.getBinaryStream(count);
										
									// source_rs.getBinaryStream(count);
									}	
								} catch (Exception e) {
									
									no_skip_dirty_data =false;
									logFlag++;
									
									/* column = rsmd.getColumnName(count);
									 dataType = rsmd.getColumnType(count); 
									 ColumnTypeName 
*/									
									retMessage = "第"+count+"列字段["+column+"]类型["+ColumnTypeName+"]异常:"+ e.getMessage();
									if(20>=logFlag){
										
										logger.error(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"第"+count+"列异常:"+e.getMessage());
										task_logger.error(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"第"+count+"列异常:"+e.getMessage());
										throw new Exception(e);
									}
								}finally{
									bytes = null;
								}
								
							}else if (dataType == 2007 ) {//=SYS.ANYDATA
								
									Object ob = source_rs.getObject(count);
									//乱序
									if(count_num==1){//记录第一行数据
										if(null != num_cols && num_cols.contains(column)){
											obj_map.put(column, ob);
										}
									}
									
									if(null != num_cols && num_cols.contains(column)){
										if(count_num ==row){//最后一行
											target_pst.setObject(count,obj_map.get(column));
										}else{
											source_rs.next();
											if (null == source_rs.getObject(count)) {
												target_pst.setNull(count, 2007,"SYS.ANYDATA" );
											}else{
												target_pst.setObject(count,source_rs.getObject(count));
											}
											source_rs.previous();
										}
									}else{
										if(null==ob){
										//	target_pst.setString(count, "");
											target_pst.setNull(count, 2007,"SYS.ANYDATA" );
										}else{
											
											target_pst.setObject(count, ob);
										}
									}
								/* ARRAY array1 = (ARRAY)source_rs.getObject(count);
								 if(null==array1){
										target_pst.setNull(count, 2003);
									}else{
										target_pst.setArray(count, array1);
									}*/
								
							}else if (dataType == 2003) {//用户定义的集合
								 ARRAY array1 = (ARRAY)source_rs.getObject(count);
								 	//乱序
									if(count_num==1){//记录第一行数据
										if(null != num_cols && num_cols.contains(column)){
											obj_map.put(column, source_rs.getObject(count));
										}
									}
									
									if(null != num_cols && num_cols.contains(column)){
										if(count_num ==row){//最后一行
											target_pst.setObject(count,(ARRAY)obj_map.get(column));
										}else{
											source_rs.next();
											if (null == source_rs.getObject(count)) {
												target_pst.setNull(count,2003);
											}else{
												target_pst.setArray(count,(ARRAY)source_rs.getObject(count));
											}
											source_rs.previous();
										}
									}else{
										if(null==array1){
											target_pst.setNull(count, 2003);
										}else{
											target_pst.setArray(count, array1);
										}
									}
							}else if (dataType == -3) {
								InputStream inputStream = source_rs.getBinaryStream(count);
								//乱序
								if(count_num==1){//记录第一行数据
									if(null != num_cols && num_cols.contains(column)){
										stream_map.put(column, inputStream);
									}
								}
								
								if(null != num_cols && num_cols.contains(column)){
									if(count_num ==row){//最后一行
										target_pst.setBinaryStream(count,stream_map.get(column),stream_map.get(column).available());
									}else{
										source_rs.next();
										if (null == source_rs.getBinaryStream(count)) {
											target_pst.setNull(count,-3);
										}else{
											target_pst.setBinaryStream(count,source_rs.getBinaryStream(count),source_rs.getBinaryStream(count).available());
										}
										source_rs.previous();
									}
								}else{
									if(null!=inputStream){
										target_pst.setBinaryStream(count, inputStream,inputStream.available());
									}else{
										target_pst.setNull(count, -3);
									}
								}
							}else if (dataType == -13) {
								Object object = source_rs.getObject(count);
								//乱序
								if(count_num==1){//记录第一行数据
									if(null != num_cols && num_cols.contains(column)){
										obj_map.put(column, object);
									}
								}
								
								if(null != num_cols && num_cols.contains(column)){
									if(count_num ==row){//最后一行
										target_pst.setObject(count,obj_map.get(column));
									}else{
										source_rs.next();
										if (null == source_rs.getObject(count)) {
											target_pst.setNull(count,-13);
										}else{
											target_pst.setObject(count,source_rs.getObject(count));
										}
										source_rs.previous();
									}
								}else{
									if(null!=object){
										target_pst.setObject(count, object);	
									}else{
										target_pst.setNull(count,-13);
									}
								}
							}
							//--------------------
							else{
								String strValue = source_rs.getString(count);
								//乱序
								if(count_num==1){//记录第一行数据
									if(null != num_cols && num_cols.contains(column)){
										str_map.put(column, strValue);
									}
								}
								
								if(null != num_cols && num_cols.contains(column)){
									if(count_num ==row){//最后一行
										target_pst.setString(count,clReader[index].encrypt(str_map.get(column)));
									}else{
										source_rs.next();
										if (null == source_rs.getString(count)) {
											target_pst.setNull(count, dataType);
										}else{
											target_pst.setString(count,clReader[index].encrypt(source_rs.getString(count)));
										}
										source_rs.previous();
									}
								}else{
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
						}
					}catch (Exception e) {
						no_skip_dirty_data =false;
						retMessage = !"".equals(retMessage.trim())?retMessage:e.getMessage();
						logFlag++;
						
						if(20>=logFlag){
							
							logger.error(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"第"+count+"列"+column+";"+dataType+"类型异常:"+e.getMessage());
							task_logger.error(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"第"+count+"列"+column+";"+dataType+"类型异常:"+e.getMessage());
							e.printStackTrace();
						}
						
					}
				}
                
					try{
						try{
							target_pst.addBatch();
							  ++new_data_length;
						}catch(SQLException e2){
							
							retMessage = !"".equals(retMessage.trim())?retMessage:e2.getMessage();
						//	System.out.println("targetCount=:"+targetCount+"||data_length==:"+data_length+"||new_data_length="+new_data_length);
							
							targetCount = targetCount-data_length;
							examineSqlException(e2.getErrorCode(),task.getId(), this.pool);
						}
						
					    
					  
						if (data_length == (submit_num * submit_batch)) {
							logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"提交"+submit_num+"开始...");
							task_logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"提交"+submit_num+"开始...");
							submit_batch++;
							target_pst.executeBatch();
							targetConn.commit();
							logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"提交"+submit_num+"成功!");
							task_logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"提交"+submit_num+"成功!");
							skip_dirty_data = true;
							new_data_length = 0L;
							
						}
					
						
					}catch(SQLException e2){
						no_skip_dirty_data =false;
						retMessage = e2.getMessage();
						logger.error(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"异常信息::"+retMessage);
						task_logger.error(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"异常信息::"+retMessage);
						e2.printStackTrace();
						Helper.insertTableErrorInf(task, tableTask, "", target_insert_sql, this.thread_sql, (int)submit_batch, "批量提交数据异常:"+e2.getMessage());
						try {
							targetConn.rollback();
						} catch (SQLException e1) {
							logger.error(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"异常信息::"+e1.getMessage());
							task_logger.error(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"异常信息::"+e1.getMessage());
							Helper.insertTableErrorInf(task, tableTask, "", target_insert_sql, this.thread_sql, (int)submit_batch, "回滚事务异常:"+e1.getMessage());
							e1.printStackTrace();
						}
						
						//System.out.println("targetCount=:"+targetCount+"||data_length==:"+data_length+"||submit_num="+submit_num);
						
						targetCount = targetCount-submit_num;
						examineSqlException(e2.getErrorCode(),task.getId(), this.pool);
						if(!"Y".equalsIgnoreCase(tableTask.getSkipDirtyData())){	
							throw new RuntimeException("不能跳过脏数据:"+e2.getMessage());
						}
						
					}catch (Exception e) {
						no_skip_dirty_data =false;
						logFlag++;
						if(20>=logFlag){
							logger.error(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"异常:"+e.getMessage());
							task_logger.error(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"异常:"+e.getMessage());
							Helper.insertTableErrorInf(task, tableTask, "", target_insert_sql, this.thread_sql, (int)submit_batch, "批量提交数据异常:"+e.getMessage());
							e.printStackTrace();
							
						}
					}

			}
			
			try{
			//	logger.info("target_pst.getFetchSize()==:"+target_pst.getFetchSize());
			//	logger.info("target_pst.getMaxRows()==:"+target_pst.getMaxRows());
			//	logger.info("target_pst.getUpdateCount()==:"+target_pst.getUpdateCount());
			//	logger.info("target_pst.getUpdateCount()==:"+target_pst.);
				if(new_data_length>=1){
					logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"提交"+(data_length%submit_num)+"开始...");
					task_logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"提交"+(data_length%submit_num)+"开始...");
					target_pst.executeBatch();
				    targetConn.commit();
				    logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"提交"+(data_length%submit_num)+"成功!");
				    task_logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"提交"+(data_length%submit_num)+"成功!");
				    skip_dirty_data = true;
				}
				   	
					    
			}catch(SQLException e2){
				retMessage = e2.getMessage();
				logger.error(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"批量提交数据异常:"+e2.getMessage());
				task_logger.error(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"批量提交数据异常:"+e2.getMessage());
				no_skip_dirty_data =false;
				Helper.insertTableErrorInf(task, tableTask, "", target_insert_sql, this.thread_sql, (int)submit_batch, "批量提交数据异常:"+e2.getMessage());
				try {
					targetConn.rollback();
				} catch (SQLException e1) {
					logger.error(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"异常信息::"+e1.getMessage());
					task_logger.error(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"异常信息::"+e1.getMessage());
					e1.printStackTrace();
					Helper.insertTableErrorInf(task, tableTask, "", target_insert_sql, this.thread_sql, (int)submit_batch, "回滚事务异常:"+e1.getMessage());
				}
				
			//	System.out.println("targetCount=:"+targetCount+"||data_length==:"+data_length+"||submit_num="+submit_num);
				if(submit_num==1){
					targetCount = targetCount-1;
				}else{
					targetCount = targetCount-(data_length%submit_num);
				}
				examineSqlException(e2.getErrorCode(),task.getId(), this.pool);
				
				if(!"Y".equalsIgnoreCase(tableTask.getSkipDirtyData())){
					throw new RuntimeException("不能跳过脏数据:"+e2.getMessage());
				}
				
			}catch (Exception e) {
				no_skip_dirty_data =false;
				logFlag++;
				if(20>=logFlag){
					logger.error(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"异常:"+e.getMessage());
					task_logger.error(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"异常:"+e.getMessage());
					e.printStackTrace();
					Helper.insertTableErrorInf(task, tableTask, "", target_insert_sql, this.thread_sql, (int)submit_batch, "批量提交数据异常:"+e.getMessage());
				}
			}

			
			
		} catch (SQLException e) {
			no_skip_dirty_data =false;
			retMessage = e.getMessage();
			logFlag++;
			if(20>=logFlag){
				logger.error(this.targetOwner+this.targetTable+"线程"+this.pagingNumber+"异常:"+e.getMessage());
				task_logger.error(this.targetOwner+this.targetTable+"线程"+this.pagingNumber+"异常:"+e.getMessage());
				e.printStackTrace();
				Helper.insertTableErrorInf(task, tableTask, "", target_insert_sql, this.thread_sql, (int)submit_batch, e.getMessage());
			}
            //4_2.执行完分页线程更新状态
			super.updateTablePagingStatus(tablePaging_id, 3);
			
			try {
				targetConn.rollback();
			} catch (SQLException e1) {
				logger.error(this.targetOwner+this.targetTable+"线程"+this.pagingNumber+"异常:"+e1.getMessage());
				task_logger.error(this.targetOwner+this.targetTable+"线程"+this.pagingNumber+"异常:"+e1.getMessage());
				e1.printStackTrace();
			}
			examineSqlException(e.getErrorCode(),task.getId(), this.pool);
		} finally {
            //线程结束后处理
			
			if("Y".equalsIgnoreCase(tableTask.getSkipDirtyData())){//跳过脏数据
				if(skip_dirty_data || 0 == data_length  ){   //true 有一个提交批次成功！！！skip_dirty_data =true   或是结果集为空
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
			task_logger.info(tableTask.getTableName()+":分页"+pagingNumber+" 执行完成!");
			
			super.superupdateTableTaskCount(this.tableTask.getTableId(),targetCount);
			
			
			if(null!=this.colName && tempClientInfo==0){
				super.updateTablePagingStatus(tablePaging_id, 2);
				boolean onThreadFinished = super.onThreadFinished(tableTask,task,targetConn,sourceConn,tempClientInfo);
			}else{
				boolean onThreadFinished = super.onThreadFinished(tableTask,task,targetConn,sourceConn);
			}
			
			/**
			 * 2,3    分页表  完成状态    0初始化,1执行中
			 */
		
	//		logger.debug(onThreadFinished);
			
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
			} catch (SQLException e) {
				logger.error(this.targetOwner+this.targetTable+"线程"+this.pagingNumber+"异常:"+e.getMessage());
				task_logger.error(this.targetOwner+this.targetTable+"线程"+this.pagingNumber+"异常:"+e.getMessage());
				e.printStackTrace();
			}
		}
		logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"结束!");
		task_logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"结束!");
	}

}
