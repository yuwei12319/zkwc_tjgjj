package com.oracle.mask;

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
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.List;
import java.util.Map;
import java.util.TimeZone;
import oracle.sql.ARRAY;

import org.apache.log4j.Log4jUtil;
import org.apache.log4j.Logger;
import beans.JavaClassReaderInterface;
import com.core.mask.DbToDbThread;
import com.core.mask.TableTaskManager;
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
import com.zhhr.util.TaskStatusContants;
/**
 * oracle脱敏线程
 * @author zcy
 */
@SuppressWarnings("unchecked")
public class OracleToOracleThread extends DbToDbThread implements Runnable {

	Logger logger = Logger.getLogger(OracleToOracleThread.class);
	

	Logger noMaskingLog = Logger.getLogger("noMaskingLog");  
	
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
	
	String cols = "";
	
	int pagingNumber=0;
	int logFlag=0;
	
	Map<String,Boolean> tempClientInfoMap;
	String colName;
	
	public OracleToOracleThread(int pagingNumber,ThreadPool pool,Task task,TableTask tableTask, String sourceId,
			String sourceOwner, String sourceTable, String targetId,
			String targetOwner, String targetTable, String thread_sql,String tablePaging_id,boolean isTaskRun,
			String realPath,String databasecharacter,Map tempClientInfoMap,String colName,String cols) {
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
		//-----------------------------------------------------------------------------------
		boolean exceedAutoCheckNumber = false;//未脱敏数据量超过未脱敏阈值。
		boolean autoCheck = false;//是否开启自动复核。
		long noMaskingCount = null == ParamUtil.getParamValue("NOMASKINGCOUNT")?10:Long.valueOf(ParamUtil.getParamValue("NOMASKINGCOUNT"));
		autoCheck = (null != ParamUtil.getParamValue("AUTOCHECK") && "Y".equals(ParamUtil.getParamValue("AUTOCHECK")))?true:false;
		//------------------------------------------------------------------------------------
		
		
		
	   String as400Dirty = "N";//浙江农信测试这里是"ON";
		String as400Dirty1 =  ParamUtil.getParamValue("ORACLE_DIRTY_HANDLE");
		if(as400Dirty1!=null){
			as400Dirty = as400Dirty1;
		}
		
	   
	   super.updateTableTaskStatus(this.tableTask.getTableId(), 8, 3);
	   boolean no_skip_dirty_data = true; //不过过脏数据
	   boolean skip_dirty_data = false; //跳过脏数据

        //1.获取连接,定义变量,提取本次执行的前提条件
		Connection sourceConn = null;
		try {
			  logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"获取源连接开始..!");
			  task_logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"获取源连接开始..!");
			  sourceConn = getDbConnection(this.sourceId);
			  logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"获取源连接开始..!");
			  task_logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"获取源连接开始..!");
			  
			//  String aa = "aa".split(",")[1];  模拟异常测试!!
			  
		} catch (Exception e4) {
			logger.error(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+">>获取源连接异常:",e4);
			task_logger.error(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+">>获取源连接异常:",e4);
			super.updateTablePagingStatus(tablePaging_id, 3);
			Helper.insertTableErrorInf(task, tableTask, "", "", this.thread_sql, 0, "获取源链接异常:"+e4.getMessage());
			TableTask TableTask = new TableTask();
			TableTask.setTableId(this.tableTask.getTableId());
			TableTask.setStatus(5);
			TableTask.setRetmessage(StringUtils.getRetMessage(">>获取源连接异常:"+e4.getMessage(), 300));
			TableTaskManager.updateTableTask(TableTask);
		//	TaskManager.updateTaskStatus(this.tableTask.getTaskId(), 5);
			
		//	TaskManager.updateTaskEndDate(this.tableTask.getTaskId(), new java.util.Date());
			
			try {
				if (null != sourceConn && !sourceConn.isClosed()) {
					sourceConn.close();
					sourceConn = null;
				}
			} catch (SQLException e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
			}
			
		//	this.pool.destroyPool();
		//	TaskManager.taskMap.remove(this.task.getId());
			
			//-----------
			
			examineSqlException(9999,task.getId(), this.pool);
			
			/*if (null != this.pool) {
				ThreadPoolExecutor executor = this.pool.pausableThreadPool;
				// 销毁任务释放资源
				executor.shutdownNow();
				this.pool.IS_POOL_STOP = true;
				while (true) {
					if (executor.isTerminated()) {
						TaskManager.taskMap.remove(task.getId());
						break;
					}
					try {
						Thread.sleep(1000);
					} catch (InterruptedException e) {
						e.printStackTrace();
					}
				}
				logger.error(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+">线程池停止!>获取源连接异常:"+e4.getMessage());
			} */
			//--------------
			return;
		}
		Connection targetConn  = null;
		try {
			 logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"获取目标连接开始..!");
			 task_logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"获取目标连接开始..!");
			targetConn = getDbConnection(this.targetId);
			 logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"获取目标连接成功!");
			 task_logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"获取目标连接开始..!");
		} catch (Exception e4) {
			logger.error(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+">>获取目标连接异常:",e4);
			task_logger.error(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+">>获取目标连接异常:",e4);
			super.updateTablePagingStatus(tablePaging_id, 3);
			TableTask TableTask = new TableTask();
			TableTask.setTableId(this.tableTask.getTableId());
			TableTask.setStatus(5);
			TableTask.setRetmessage(StringUtils.getRetMessage(">>获取目标连接异常:"+e4.getMessage(), 300));
			TableTaskManager.updateTableTask(TableTask);
			
		//	TaskManager.updateTaskStatus(this.tableTask.getTaskId(), 5);
		//	TaskManager.updateTaskEndDate(this.tableTask.getTaskId(), new java.util.Date());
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
			
			//-----------
			
			examineSqlException(9999,task.getId(), this.pool);
			
			/*if (null != this.pool) {
				ThreadPoolExecutor executor = this.pool.pausableThreadPool;

				// 销毁任务释放资源
				executor.shutdownNow();
				this.pool.IS_POOL_STOP = true;

				while (true) {
					if (executor.isTerminated()) {
						TaskManager.taskMap.remove(task.getId());
						break;
					}
					try {
						Thread.sleep(1000);
					} catch (InterruptedException e) {
						e.printStackTrace();
					}
				}

				logger.error(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+">线程池停止!>获取目标连接异常:"+e4.getMessage());
			} */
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
		
		/*if((BLOB && LONG_RAW_1 ) || (NLOB  && LONG_RAW_1) || (CLOB  && LONG_RAW_1)){ //没有CLOB，NLOB，BLOB 但是有LONG_RAW
			LONG_RAW=false;
		}else if(LONG_RAW_1){ //有LONG_RAW
			LONG_RAW=true;
		}else{
			LONG_RAW=false;
		}*/
		
		
		 if(LONG_RAW_1){ //有LONG_RAW
				LONG_RAW=true;
			}
		logger.info("LONG_RAW===："+LONG_RAW);
		
		try {
			
			logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"执行查询语句开始..");
			task_logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"执行查询语句开始..");
			source_st = sourceConn.createStatement();
			logger.info("处理前查询语句>>："+this.thread_sql);
			task_logger.info("处理前查询语句>>："+this.thread_sql);
			
			
			//select * from (select * from application_version ) where rownum=1
			//union all 
			//SELECT "SN","FILE_NAME","FILE_CONTENT","LAST_MODIFY","FILE_SIZE","OP","FLAG","TERMINAL","FILE_TYPE" FROM "CSSIMIS"."APPLICATION_VERSION" where rownum=1
			
			if(LONG_RAW){//带有long_raw类型字段的表的查询第一条数据会丢失,所以加了了一条没用的数据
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
			logger.error(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+">>前提条件出错:"+e2.getMessage()+"执行sql==:["+this.thread_sql+"]",e2);
			task_logger.error(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+">>前提条件出错:"+e2.getMessage()+"执行sql==:["+this.thread_sql+"]",e2);
			super.updateTablePagingStatus(tablePaging_id, 3);
			Helper.insertTableErrorInf(task, tableTask, "", "", this.thread_sql, 0, "获取前提条件异常:"+e2.getMessage());
			return;
		}
		
		/*if(this.pagingNumber%5==0){
			OutOfMemoryError();	
		}*/
		/*try{
			String[] aa = {"0","1"};
			String aaa = aa[4];
		}catch(Exception e){
			logger.error(">>>>"+e.getStackTrace(),e);
			task_logger.error(">>>>"+e.getStackTrace(),e);
		}*/
		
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
			logger.error(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+">>获取脱敏信息出错:",e);
			task_logger.error(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+">>获取脱敏信息出错:",e);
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
			logger.error("ORACLE  :"+this.tableTask.getTableName()+": 移除虚拟列失败!",e3);
			task_logger.error("ORACLE  :"+this.tableTask.getTableName()+": 移除虚拟列失败!",e3);
			e3.printStackTrace();
		
			super.updateTablePagingStatus(tablePaging_id, 3);
			Helper.insertTableErrorInf(task, tableTask, "", "", this.thread_sql, 0, "移除虚拟列异常:"+e3.getMessage());
			return;
		}
		
		String target_insert_sql = super.getOraclePretreatSql(targetOwner,targetTable,list);
		
		logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"插入sql=:"+target_insert_sql);
		task_logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"插入sql=:"+target_insert_sql);
		long tempClientInfo=0L;
		try {
			target_pst= targetConn.prepareStatement(target_insert_sql);
			targetConn.setAutoCommit(false);
		} catch (Exception e2) {
			logger.error(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+">>预处理sql出现错误"+e2.getMessage()+"执行SQL=:["+target_insert_sql+"]",e2);
			task_logger.error(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+">>预处理sql出现错误"+e2.getMessage()+"执行SQL=:["+target_insert_sql+"]",e2);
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
		
		long sourceCount = 0L;
		
		BigDecimal lValue = null;
		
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
				
			}
			OK:
			while ((source_rs != null) && (source_rs.next())) {
				
				++sourceCount;
				++targetCount;
				if(null!=this.colName){//白名单
					try{
					//	logger.info(">>tempClientInfoMap==:"+this.tempClientInfoMap.toString());
					//	logger.info(">>this.colName==:"+this.colName);
						
						String colNameValue = source_rs.getString(this.colName);
						
						if(null == this.tempClientInfoMap.get(colNameValue) || this.tempClientInfoMap.get(colNameValue)!=true){//不在白名单的跳过
							continue;//==null的就跳过!
						}else{
							++tempClientInfo;
						}
					}catch(Exception e){
						e.printStackTrace();
					}
					
				}
				
				data_length++;
				if(pool.IS_POOL_STOP){
					break;
				}
				int index=-1;
				
				for (int count=1;count<=noOfColumns;count++) {
					 column = rsmd.getColumnName(count);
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
							
								if(null==strValue){
								//if(source_rs.wasNull()){
									target_pst.setNull(count, 12);
									continue;
								}
								
								
								if("Y".equals(as400Dirty)){
									if(dataType == 1){
										strValue = StringUtils.rtrim(strValue);
									}
									strValue = StringUtils.ascii(strValue);
								}
								
								
								//strValue = strValue.replace("ÿ", ""); 
								String strValue2 = "";
								if (index >= 0) {
									if ("".equals(strValue.trim())) {
										strValue2 = " ";
									}else{
										if(this.databasecharacter!=null&&(("WE8ISO8859P1".equals(this.databasecharacter.trim())||"US7ASCII".equals(this.databasecharacter.trim())))){
											strValue = new String(strValue.getBytes("ISO-8859-1"),"GBK");
										}
										//strValue = clReader[index].encrypt(strValue);
										strValue2 = clReader[index].encrypt(strValue);
									}
									//target_pst.setString(count,strValue);
									
									
									long notMaskingCount = 
										Helper.autoStringCheckMasking(autoCheck, strValue, strValue2, column, this.task.getTaskName(),
												tableTask, clReader[index]);
									
									if(notMaskingCount>=0 && notMaskingCount<noMaskingCount){
										sourceCount = sourceCount-1;
										targetCount = targetCount-1;
										continue OK;	
									}

									if(notMaskingCount>=noMaskingCount){
										sourceCount = sourceCount-1;
										targetCount = targetCount-1;
										exceedAutoCheckNumber = true;
										continue OK;	
									}else{
										target_pst.setString(count, strValue2);
									}
									
									
								}else{
									target_pst.setString(count,strValue);
								}
						}else if ((dataType == 2) || (dataType == 3)
								|| (dataType == 4) || (dataType == 5)
								|| (dataType == -5) || (dataType == -6)
								|| (dataType == 7) || (dataType == 6)
								|| (dataType == -7) || (dataType == 8)
								|| (dataType == 100) || (dataType == 101)) {
							lValue = source_rs.getBigDecimal(count);
							if (source_rs.wasNull()) {
								target_pst.setNull(count, -5);
							} else {
								if (lValue == null) {
									target_pst.setNull(count, -5);
								} else {
									try {
										if (index >= 0) {
											String tempLV = clReader[index]
													.encrypt(lValue.toString());
											BigDecimal lValue2 = new BigDecimal(tempLV);
											
											long notMaskingCount = 
												Helper.autoBigDecimalCheckMasking(autoCheck, lValue, lValue2, column, this.task.getTaskName(),
														tableTask, clReader[index]);
											
											if(notMaskingCount>=0 && notMaskingCount<noMaskingCount){
												sourceCount = sourceCount-1;
												targetCount = targetCount-1;
												continue OK;	
											}

											if(notMaskingCount>=noMaskingCount){
												exceedAutoCheckNumber = true;
												sourceCount = sourceCount-1;
												targetCount = targetCount-1;
												continue OK;	
											}
											target_pst.setBigDecimal(count,
													lValue2);	
										}else{
											target_pst.setBigDecimal(count, lValue);	
										}
										
									} catch (Exception e) {
										//if ("Y".equalsIgnoreCase(strHANDLE_DIRTY_DATA)) {
										//	target_pst.setNull(count, -5);
										//} else {
											throw new Exception(e.toString());
									//	}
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
								if (ob == null) {
									target_pst.setNull(count, dataType);
								}else{
									if (index >= 0) {
										Timestamp _ts_value = new Timestamp(clReader[index].encrypt((Date)source_rs.getDate(count)).getTime());
										
										long notMaskingCount = 
											Helper.autoDateCheckMasking(autoCheck, ob, _ts_value, column, this.task.getTaskName(),
													tableTask, clReader[index]);
										
										if(notMaskingCount>=0 && notMaskingCount<noMaskingCount){
											sourceCount = sourceCount-1;
											targetCount = targetCount-1;
											continue OK;	
										}

										if(notMaskingCount>=noMaskingCount){
											exceedAutoCheckNumber = true;
											sourceCount = sourceCount-1;
											targetCount = targetCount-1;
											continue OK;	
										}else{
											target_pst.setTimestamp(count, _ts_value);
										}
										
									}else{
										target_pst.setTimestamp(count, ob);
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
								if (ob == null) {
									target_pst.setNull(count, -101);
								}else{
									if (index >= 0) {
										Timestamp _ts_value = new Timestamp(clReader[index].encrypt((Date)source_rs.getDate(count)).getTime());
									
										long notMaskingCount = 
											Helper.autoDateCheckMasking(autoCheck, ob, _ts_value, column, this.task.getTaskName(),
													tableTask, clReader[index]);
										
										if(notMaskingCount>=0 && notMaskingCount<noMaskingCount){
											sourceCount = sourceCount-1;
											targetCount = targetCount-1;
											continue OK;	
										}

										if(notMaskingCount>=noMaskingCount){
											exceedAutoCheckNumber = true;
											sourceCount = sourceCount-1;
											targetCount = targetCount-1;
											continue OK;	
										}else{
											target_pst.setTimestamp(count, _ts_value);
										}
									}else{
										target_pst.setObject(count, ob);
									}
								}
							}else if(dataType == -102){
								Object ob = source_rs.getTimestamp(count,Calendar.getInstance(TimeZone.getDefault()));
								if (ob == null) {
									target_pst.setNull(count, -102);
								}else{
									if (index >= 0) {
										Timestamp _ts_value = new Timestamp(clReader[index].encrypt((Date)source_rs.getDate(count)).getTime());
										
										long notMaskingCount = 
											Helper.autoDateCheckMasking(autoCheck, ob, _ts_value, column, this.task.getTaskName(),
													tableTask, clReader[index]);
										
										if(notMaskingCount>=0 && notMaskingCount<noMaskingCount){
											sourceCount = sourceCount-1;
											targetCount = targetCount-1;
											continue OK;	
										}

										if(notMaskingCount>=noMaskingCount){
											exceedAutoCheckNumber = true;
											sourceCount = sourceCount-1;
											targetCount = targetCount-1;
											continue OK;	
										}else{
											target_pst.setTimestamp(count, _ts_value);
										}
									}else{
										target_pst.setObject(count, ob);
									}
								}
							}
								
						}else{
							 if ((dataType == 2004) || (dataType == -2)){
								Blob blob = source_rs.getBlob(count);
								if(null!=blob){
									InputStream inputStrm = blob.getBinaryStream();
									target_pst.setBinaryStream(count, inputStrm,(int) blob.length());
								}else{
									target_pst.setNull(count, 2004);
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
											logger.error(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"第"+count+"列异常:",e);
											task_logger.error(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"第"+count+"列异常:",e);
										}
									}
									
								}else if (dataType == -4) {// LONG RAW
								
								byte[] bytes = {};      
								
								
							//	InputStream is = null;
								try {
								//	try {
									bytes = source_rs.getBytes(count);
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
									
								} catch (Exception e) {
									
									no_skip_dirty_data =false;
									logFlag++;
									
									/* column = rsmd.getColumnName(count);
									 dataType = rsmd.getColumnType(count); 
									 ColumnTypeName 
*/									
									retMessage = "第"+count+"列字段["+column+"]类型["+ColumnTypeName+"]异常:"+ e.getMessage();
									if(20>=logFlag){
										
										logger.error(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"第"+count+"列异常:",e);
										task_logger.error(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"第"+count+"列异常:",e);
									
										if(!"Y".equalsIgnoreCase(tableTask.getSkipDirtyData())){	
											throw new Exception(e);
										}
									}
								}finally{
									bytes = null;
								}
								
							}else if (dataType == 2007 ) {//=SYS.ANYDATA
								
									Object ob = source_rs.getObject(count);
									
									if(null==ob){
									//	target_pst.setString(count, "");
										target_pst.setNull(count, 2007,"SYS.ANYDATA" );
									}else{
										
										target_pst.setObject(count, ob);
									}
								
								/* ARRAY array1 = (ARRAY)source_rs.getObject(count);
								 if(null==array1){
										target_pst.setNull(count, 2003);
									}else{
										target_pst.setArray(count, array1);
									}*/
								
							}else if (dataType == 2003) {//用户定义的集合
								 ARRAY array1 = (ARRAY)source_rs.getObject(count);
								 if(null==array1){
										target_pst.setNull(count, 2003);
									}else{
										target_pst.setArray(count, array1);
									}
								 
							}else if (dataType == -3) {
								InputStream inputStream = source_rs.getBinaryStream(count);
								
								if(null!=inputStream){
									target_pst.setBinaryStream(count, inputStream,inputStream.available());
								}else{
									target_pst.setNull(count, -3);
								}
								
							}else if (dataType == -13) {
								Object object = source_rs.getObject(count);
								if(null!=object){
									target_pst.setObject(count, object);	
								}else{
									target_pst.setNull(count,-13);
								}
							}
							//--------------------
							else{
								String strValue = source_rs.getString(count);
								
								String strValue2 = "";
								if (index >= 0) {
									
									if(null==strValue){
										//if(source_rs.wasNull()){
											target_pst.setNull(count, 12);
											continue;
										}
									if ("".equals(strValue.trim())) {
										target_pst.setString(count, strValue);
									} else {
										strValue2 = clReader[index].encrypt(strValue);
										
										long notMaskingCount = 
											Helper.autoStringCheckMasking(autoCheck, strValue, strValue2, column, this.task.getTaskName(),
													tableTask, clReader[index]);
										
										if(notMaskingCount>=0 && notMaskingCount<noMaskingCount){
											sourceCount = sourceCount-1;
											targetCount = targetCount-1;
											continue OK;	
										}

										if(notMaskingCount>=noMaskingCount){
											sourceCount = sourceCount-1;
											targetCount = targetCount-1;
											exceedAutoCheckNumber = true;
											continue OK;	
										}else{
											target_pst.setString(count, strValue2);
										}
										
									}
								}else{
									target_pst.setString(count, strValue);
								}
							
							}
						}
					}catch (Exception e) {
						no_skip_dirty_data =false;
						retMessage = !"".equals(retMessage.trim())?retMessage:e.getMessage();
						logFlag++;
						
						if(20>=logFlag){
							
							logger.error(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"第"+count+"列"+column+";"+dataType+"类型异常:",e);
							task_logger.error(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"第"+count+"列"+column+";"+dataType+"类型异常:",e);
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
						logger.error(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"异常信息::",e2);
						task_logger.error(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"异常信息::",e2);
						e2.printStackTrace();
						Helper.insertTableErrorInf(task, tableTask, "", target_insert_sql, this.thread_sql, (int)submit_batch, "批量提交数据异常:"+e2.getMessage());
						try {
							targetConn.rollback();
						} catch (SQLException e1) {
							logger.error(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"异常信息::",e1);
							task_logger.error(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"异常信息::",e1);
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
							logger.error(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"异常:",e);
							task_logger.error(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"异常:",e);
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
				logger.error(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"批量提交数据异常:",e2);
				task_logger.error(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"批量提交数据异常:",e2);
				no_skip_dirty_data =false;
				Helper.insertTableErrorInf(task, tableTask, "", target_insert_sql, this.thread_sql, (int)submit_batch, "批量提交数据异常:"+e2.getMessage());
				try {
					targetConn.rollback();
				} catch (SQLException e1) {
					logger.error(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"异常信息::",e1);
					task_logger.error(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"异常信息::",e1);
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
					logger.error(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"异常:",e);
					task_logger.error(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"异常:",e);
					e.printStackTrace();
					Helper.insertTableErrorInf(task, tableTask, "", target_insert_sql, this.thread_sql, (int)submit_batch, "批量提交数据异常:"+e.getMessage());
				}
			}

			
			
		} catch (SQLException e) {
			no_skip_dirty_data =false;
			retMessage = e.getMessage();
			logFlag++;
			if(20>=logFlag){
				logger.error(this.targetOwner+this.targetTable+"线程"+this.pagingNumber+"异常:",e);
				task_logger.error(this.targetOwner+this.targetTable+"线程"+this.pagingNumber+"异常:",e);
				e.printStackTrace();
				Helper.insertTableErrorInf(task, tableTask, "", target_insert_sql, this.thread_sql, (int)submit_batch, e.getMessage());
			}
            //4_2.执行完分页线程更新状态
			super.updateTablePagingStatus(tablePaging_id, 3);
			
			try {
				targetConn.rollback();
			} catch (SQLException e1) {
				logger.error(this.targetOwner+this.targetTable+"线程"+this.pagingNumber+"异常:",e1);
				task_logger.error(this.targetOwner+this.targetTable+"线程"+this.pagingNumber+"异常:",e1);
				e1.printStackTrace();
			}
			examineSqlException(e.getErrorCode(),task.getId(), this.pool);
		} finally {
            //线程结束后处理
			
			if("Y".equalsIgnoreCase(tableTask.getSkipDirtyData())){//跳过脏数据
				
				
				if(autoCheck){//开启自动复核   可能所有数据都复核不通过，都丢失，但是阈值未到 也算成功
					if(exceedAutoCheckNumber){  //false 复核不通过
						super.updateTablePagingStatus(tablePaging_id, 3);
						super.updateTableTaskStatusRetMessage(this.tableTask.getTableId(), retMessage, 3);
					}else{
					//	if(sourceCount ==0){
					//		super.updateTablePagingStatus(tablePaging_id, 2);
					//	}else{
							//super.updateTablePagingStatus(tablePaging_id, 2);
						if(skip_dirty_data || 0 == data_length  ){   //true 有一个提交批次成功！！！skip_dirty_data =true   或是结果集为空
							//4_1.执行完分页线程更新状态 状态：1执行中；2成功；3失败；
							super.updateTablePagingStatus(tablePaging_id, 2);
						}else {  //false 
							super.updateTablePagingStatus(tablePaging_id, 3);
							super.updateTableTaskStatusRetMessage(this.tableTask.getTableId(), retMessage, 3);
						}
					//	}
					}
				}else{
					if(skip_dirty_data || 0 == data_length  ){   //true 有一个提交批次成功！！！skip_dirty_data =true   或是结果集为空
						//4_1.执行完分页线程更新状态 状态：1执行中；2成功；3失败；
						super.updateTablePagingStatus(tablePaging_id, 2);
					}else {  //false 
						super.updateTablePagingStatus(tablePaging_id, 3);
						super.updateTableTaskStatusRetMessage(this.tableTask.getTableId(), retMessage, 3);
					}
				}
				
				
				
			}else{//不跳过脏数据
				
				if(autoCheck){//开启自动复核   可能所有数据都复核不通过，都丢失，但是阈值未到 也算成功
					//4_1.执行完分页线程更新状态 状态：1执行中；2成功；3失败；
					if(exceedAutoCheckNumber){  //false   //有一个提交批次失败！！！pulled_data_flag =false
						//4_1.执行完分页线程更新状态 状态：1执行中；2成功；3失败；
					//	super.updateTablePagingStatus(tablePaging_id, TaskStatusContants.TABLE_PAGING_TASK_STATUS_FAILURE);
						
						super.updateTablePagingStatus(tablePaging_id, 3);
						super.updateTableTaskStatusRetMessage(this.tableTask.getTableId(), retMessage, 3);
					}else{
						if(!no_skip_dirty_data ){  //false   //有一个提交批次失败！！！pulled_data_flag =false
							//4_1.执行完分页线程更新状态 状态：1执行中；2成功；3失败；
							super.updateTablePagingStatus(tablePaging_id, 3);
							super.updateTableTaskStatusRetMessage(this.tableTask.getTableId(), retMessage, 3);
						}else{
							super.updateTablePagingStatus(tablePaging_id, 2);
						}
					//	super.updateTablePagingStatus(tablePaging_id, 2);
					}
				}else{
					if(!no_skip_dirty_data ){  //false   //有一个提交批次失败！！！pulled_data_flag =false
						//4_1.执行完分页线程更新状态 状态：1执行中；2成功；3失败；
						super.updateTablePagingStatus(tablePaging_id, 3);
						super.updateTableTaskStatusRetMessage(this.tableTask.getTableId(), retMessage, 3);
					}else{
						super.updateTablePagingStatus(tablePaging_id, 2);
					}
				}
			}
			
			
			logger.info(tableTask.getTableName()+":分页"+pagingNumber+" 执行完成!targetCount="+targetCount);
			task_logger.info(tableTask.getTableName()+":分页"+pagingNumber+" 执行完成!targetCount="+targetCount);
			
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
				logger.error(this.targetOwner+this.targetTable+"线程"+this.pagingNumber+"异常:",e);
				task_logger.error(this.targetOwner+this.targetTable+"线程"+this.pagingNumber+"异常:",e);
				e.printStackTrace();
				examineSqlException(e.getErrorCode(),task.getId(), this.pool);
			}
		}
		
		//examineSqlException(8888,task.getId(), this.pool);
		
		logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"结束!");
		task_logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"结束!");
	}
	
	
/*    public static  String ascii(String s){
    	return s.replaceAll("[^\\p{ASCII}\\u4e00-\\u9fa5]", "");
	}
    
    
    public static  String  rtrim(String str){
    	if (str == null || str.equals("")) {
    		   return str;
    		  } else {
    		   return str.replaceAll("[　 ]+$", "");
    		  }
    }*/
    

	public static void OutOfMemoryError(){
		 String name = "hello";
	        for (int i = 0; i < 10000000; i++) {
	            name += name;
	        }
	}
	
}
