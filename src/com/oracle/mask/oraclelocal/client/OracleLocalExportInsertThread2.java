package com.oracle.mask.oraclelocal.client;

import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Time;
import java.sql.Timestamp;
import java.sql.Types;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.apache.log4j.Logger;
import beans.JavaClassReaderInterface;
import com.core.mask.DbToDbThread;
import com.core.mask.TableTaskManager;
import com.core.pool.ThreadPool;
import com.core.scan.MaskingInfo;
import com.core.utils.DBUtils;
import com.core.utils.FileUtils;
import com.core.utils.Helper;
import com.core.utils.RetMsg;
import com.core.utils.StringEncrypter;
import com.core.utils.StringUtils;
import com.core.utils.TypeChange;
import com.oracle.utils.OracleBroker;
import com.oracle.utils.OracleHelper;
import com.zhhr.dao.TableColumnsTaskMapper;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.TableColumnsTask;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.SpringUtil;

/**
 * @author oracleExpLoad
 */
@SuppressWarnings("unchecked")
public class OracleLocalExportInsertThread2 extends DbToDbThread implements
		Runnable {
	Logger logger = Logger.getLogger(OracleLocalExportInsertThread2.class);

	private String tableName;// 原表名
	private TableTask tableTask;
	private String cols;
	// private String id;//分页表主键
	private String realPath;
	// private String tableTmp;
	private Task task;
	// private long threadNumber;
	private String database = "sample";

	private String expUrl = "/usr/tmp";

	private String version = null;

	private ThreadPool maskingPool;// 脱敏的线程池

	private String sourceDefId;
	private String targetDefId;

	public String databasecharacter = null;

	private String targetFile = null;

	String DBCharset;
	String[] columns = null;
	// 存放文件名称
	Queue<String> fileQueue = new LinkedList<String>();
	// 脱敏数据库数量
	//private AtomicLong atomicSum = new AtomicLong(0);
	private volatile int shellResult = Integer.MAX_VALUE;
	// 同表多次脱敏区别标识
	String configIdMs = null;

	public OracleLocalExportInsertThread2(Task task, String tableName,
			TableTask tableTask, String cols, String realPath,
			ThreadPool maskingPool, String sourceDefId, String targetDefId,
			String[] colums) {
		this.task = task;
		this.tableName = tableName;
		this.tableTask = tableTask;
		this.cols = cols;
		this.realPath = realPath;
		this.maskingPool = maskingPool;
		this.sourceDefId = sourceDefId;
		this.targetDefId = targetDefId;
		this.columns = colums;
	}

	public Connection getDbConnection(String sourceTargetId) {
		OracleBroker ob = new OracleBroker();
		Connection conn = ob.getOracleConnById(sourceTargetId);
		return conn;
	}

	@SuppressWarnings("unused")
	public void run() {

		logger.info("OracleLocalEXPORT["+tableName+"]线程,启动!");
		String tableId = this.tableTask.getTableId();
		this.tableTask.setStartDate(new Date());
		this.tableTask.setEndDate(null);
		this.tableTask.setStatus(3);
		
		TableTask tableTask1 = new TableTask();
		
		tableTask1.setStartDate(new Date());
		tableTask1.setEndDate(null);
		tableTask1.setStatus(3);
		tableTask1.setTableId(this.tableTask.getTableId());
		
		TableTaskManager.updateTableTask(tableTask1);
		
		SourceTargetDef sourceDef = getSourceOrTargetDef(this.sourceDefId);
		
		SourceTargetDef targetDef = getSourceOrTargetDef(this.targetDefId);
		
	
		int status = this.tableTask.getStatus();
		//TableTaskManager.updateTableTaskStatus(tableId, 3);//执行中
		
		Connection srcConn = getDbConnection(this.tableTask.getSourceId());

		boolean ok = false ;
		// 21导出完成，22导出失败，23拆分完成，24拆分失败，25脱敏完成，26脱敏失败，27合并完成，28合并失败，29load完成，30load失败
		//公司字典有变化21转为31导出完成，22转为32导出失败
		logger.info("OracleEXPORT["+tableName+"]begin 当前状态： "+ status);
		//1.export导出文件
		String interfaceUrl = this.realPath + "/WEB-INF/classes/beans/";// set算法接口的路径
		String LOG_FILE_PATH = ParamUtil.getParamValue("LOG_FILE_PATH");

		
		final long submitNum = tableTask.getSubmitNumber(); // 批量提交数
		
		final	String databasecharacter = sourceDef.getFileCharset();
		// 3.脱敏执行
		// 获取所有的脱敏列
		MaskingInfo maskingInfo = null;
		Helper helper = new Helper();
		try {
				maskingInfo = helper.getRuleAssigns(LOG_FILE_PATH, interfaceUrl, tableTask.getTableId());
			if (!"0000".equals(maskingInfo.getRetCode())) {
				logger.error("获取算法异常RetMessage()=:"+maskingInfo.getRetMessage());
			//	Helper.insertTableErrorInf(task, tableTask, "", "", this.thread_sql, 0, maskingInfo.getRetMessage());
				return;
			}
		} catch (IOException e) {
			e.printStackTrace();
			RetMsg retMsg = new RetMsg();
			retMsg.setRetCode("9972");
			retMsg.setRetMessage("获取算法信息异常:" + e.getMessage());
		//	super.updateTablePagingStatus(tablePaging_id, 3);
		//	Helper.insertTableErrorInf(task, tableTask, "", "", this.thread_sql, 0, "获取算法信息异常:" + e.getMessage());
			return;
		}
		
		logger.info("获取算法完成！");
		final List<?> colNames = (List<?>) maskingInfo.getMaskCols();
		final JavaClassReaderInterface[] clReader = (JavaClassReaderInterface[]) maskingInfo.getClReaders();

		List<String> split_sql_list=OracleHelper.getD2DTableShell(this.tableTask,sourceDef,targetDef,super.getColumns(this.tableTask.getTableId()));
		
		final TableTask tableTask = this.tableTask;
		
		execShell(split_sql_list.get(0));
		

		
		String threadCount = ParamUtil.getParamValue("ORACLECLIENTTHREADCOUNT");
		int count1 = 10;
		
		if(null == threadCount || "".equals(threadCount.trim())){
			 count1 = 10;
		}else{
			 count1 = Integer.parseInt(threadCount.trim());
		}
		final List<String> fileLists = new ArrayList<String>();
		final long startTime = System.currentTimeMillis();//开始时间 
		
		
			 ExecutorService pool = Executors.newFixedThreadPool(count1);
				while(true) {
					
				logger.info("shellResult=："+shellResult+"|Integer.MAX_VALUE=:"+Integer.MAX_VALUE+"|fileQueue.size()=:"+fileQueue.size());
					
				
				logger.info("this.tableTask.getTableId()=:"+this.tableTask.getTableId());
				TableTask tableTask2 = TableTaskManager.getTableTaskByTableId(this.tableTask.getTableId());
				
				logger.info("tableTask.getStatus()=:"+tableTask2.getStatus());
				logger.info("tableTask.getRetmessage()=:"+tableTask2.getRetmessage());
				if(null!=tableTask2 && tableTask2.getStatus()!=5){
					
				}else{
					logger.error(tableName+"脱敏失败！");
					return;
				}
				
				if (shellResult<Integer.MAX_VALUE&&fileQueue.size()==0) {
					//	continue
					
					logger.info("shellResult<Integer.MAX_VALUE&&fileQueue.size()==0");
					
						break;
					}else if(fileQueue.isEmpty()) {
						logger.info("fileQueue.isEmpty()");
						//休眠5s
						try {
							TimeUnit.SECONDS.sleep(5);
						} catch (InterruptedException e) {
							// TODO Auto-generated catch block
							e.printStackTrace();
						}
					}else {
						logger.info("else");
						
						final String sourcePath=fileQueue.poll();
						
						targetFile = sourcePath;
						
						fileLists.add(sourcePath);
            			logger.info(sourcePath+"，添加到线程池中。。。");
						pool.execute(
								new Runnable() {
					                @Override
					                public void run() {
					                	
					                	
					                	
					                	try  
					                    {  
					                		logger.info("sourcePath>>>:"+sourcePath);
					                        Thread.sleep(13000);  
					                    }  
					                    catch (InterruptedException e)  
					                    {  
					                    }  
					                	
					                	
					                	//_________________________start________________
					                	
/*					                	

		
					                	
					                	
					                	
					                	String delFlag = ParamUtil.paramMap.get("RM_EXP_LOAD_FILE");
					                	 String retMessage="";
					                	//____________start________________________
					                	
					                	 Connection targetConn = getDbConnection(tableTask.getTargetId());
						         		 	PreparedStatement target_pst = null;
						         		 	
						                	//获取预处理sql
						            		String pretreatSql1 = null;
						            		
						            		List<String> no_header_column_cols1 = null;
						            		 List<String> cols_12 = null;//去除虚拟列的list
						            		
						            		try {
						            			no_header_column_cols1=getTargetColStr(targetConn,tableTask.getTargetTableOwner(),"ORACLE",tableTask.getTargetTableName());
						            			
						            		} catch (SQLException e) {
						            			logger.error(tableTask.getTableName()+"线程"+"获取目标表列名错误!",e);
						            			//task_logger.error(this.tableTask.getTableName()+"线程"+this.threadNum+"获取目标表列名错误!",e);
						            			TableTask table=new TableTask();
						            			table.setTableId(tableTask.getTableId());
						            			table.setRetmessage(StringUtils.getRetMessage("获取目标表列名错误!"+e.getMessage(),100));
						            			table.setStatus(5);//失败
						            			TableTaskManager.updateTableTask(table);
						            			Helper.insertTableErrorInf(task, tableTask,"", "", "", 0, "获取目标列名异常:"+e.getMessage());
						            			return;
						            		}
						            		final List<String> no_header_column_cols =no_header_column_cols1;
						            		
						            		try {
						            			cols_12 = OracleHelper.removeVirtualColumnsList("ORACLE", targetConn, no_header_column_cols, tableTask);
						            		} catch (SQLException e) {
						            			logger.error(tableTask.getTableName()+"线程"+"移除虚拟列失败!",e);
						            			//task_logger.error(this.tableTask.getTableName()+"线程"+this.threadNum+"移除虚拟列失败!",e);
						            			TableTask table=new TableTask();
						            			table.setTableId(tableTask.getTableId());
						            			table.setRetmessage(StringUtils.getRetMessage("移除虚拟列失败!"+e.getMessage(),100));
						            			table.setStatus(5);//失败
						            			TableTaskManager.updateTableTask(table);
						            			Helper.insertTableErrorInf(task, tableTask,"", "", "", 0, "移除虚拟列异常:"+e.getMessage());
						            			return;
						            		}
						            		
						            		final List<String> cols_1 = cols_12;//去除虚拟列的list
						            		
						            		pretreatSql1 = getPretreatSql1(tableTask.getTargetTableOwner(), tableTask.getTargetTableName(), cols_1);
						            		
						            		final String pretreatSql =pretreatSql1;
						            		
						                  	try {
						            			target_pst= targetConn.prepareStatement(pretreatSql);
						            			targetConn.setAutoCommit(false);
						            		} catch (SQLException e2) {
						            			logger.error(tableTask.getTableName()+"线程"+"预处理sql出现错误",e2);
						            		//	task_logger.error(this.tableTask.getTableName()+"线程"+this.threadNum+"预处理sql出现错误",e2);
						            			TableTask table=new TableTask();
						            			table.setTableId(tableTask.getTableId());
						            			table.setRetmessage(StringUtils.getRetMessage("预处理sql出现错误!"+e2.getMessage(),100));
						            			table.setStatus(5);//失败
						            			TableTaskManager.updateTableTask(table);
						            			Helper.insertTableErrorInf(task, tableTask,"", pretreatSql, "", 0, "预处理sql异常:"+e2.getMessage());
						            			return;
						            		}
						            		
						            		Map<String,String> colsMap = null;
						            		
						            		
						             		//2.获取目标表的所有列名及类型
						            		try {
						            			colsMap = getColsMap(targetConn,tableTask.getTargetTableOwner(), "ORACLE" ,tableTask.getTargetTableName());
						            		} catch (SQLException e) {
						            			logger.error("获取目标列名错误! ",e);
						            			//task_logger.error("获取目标列名错误! ",e);
						            			e.printStackTrace();
						            			TableTask table=new TableTask();
						            			table.setTableId(tableTask.getTableId());
						            			table.setRetmessage(StringUtils.getRetMessage("获取目标列名错误!"+e.getMessage(),100));
						            			table.setStatus(5);//失败
						            			TableTaskManager.updateTableTask(table);
						            			Helper.insertTableErrorInf(task, tableTask,"", "", "", 0, "获取目标列名异常:"+e.getMessage());
						            			return;
						            		}
						            	
						                	logger.info(" run()");
						                	
						                	//_________________start_________________________
						               
						            		BufferedReader reader = null;
						            		long totalCount = 0;//记录总数量
							            		try {
							            			// 脱敏
							            			logger.info(">>databasecharacter=:"+databasecharacter);
							            			
							            			if("WE8ISO8859P1".equals(databasecharacter)) {
							            				reader = new BufferedReader(new InputStreamReader(new FileInputStream(sourcePath), "iso8859-1"));
								            		//	writer = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(sourcePath.replace(".mask", "")+".csv"), "iso8859-1"));
							            			}else{
							            				reader = new BufferedReader(new InputStreamReader(new FileInputStream(sourcePath), databasecharacter));
								            		//	writer = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(sourcePath.replace(".mask", "")+".csv"), databasecharacter));
							            			}
							            			
							            			long start = System.currentTimeMillis();
							            			// while ((source_rs != null) && (source_rs.next())) {
							            		//	StringBuffer maskLineBuffer = new StringBuffer();
							            			int index = -1;
							            			int count = 0;
							            			
							            			StringBuffer newLine = new StringBuffer("");
							            			
							            			long submit_num = tableTask.getSubmitNumber(); // 批量提交数
							            			long submit_batch = 1; // 提交批次
							            			long commitCount = 0;//用于判断的数量
							            			
							            			String dataType="";
							            			
							            			//no_header_column_cols==:[NUM,
						            				logger.info("no_header_column_cols==:"+no_header_column_cols);
						            	 			
													{COMPANY=VARCHAR2, CHINESE_NAME=VARCHAR2, MOBILE=VARCHAR2, CREATE_TIME=DATE,
													 *  ADDRESS=VARCHAR2, CHINESE_ID=VARCHAR2, MAIL=VARCHAR2, NUM=VARCHAR2}
										            logger.info("columns====:"+getCols(columns));
						            				////colsMap==:{COMPANY=VARCHAR2
										            logger.info("colsMap==:"+colsMap);
						            				
						            				logger.info("columns==:"+columns);
						            				int logFlag=0;
							            			
							            			while (reader.ready()) {
							            				// data_length++;
//							            				if (pool.IS_POOL_STOP) {
//							            					break;
//							            				}
							            				String lineeee = reader.readLine();
							            				lineeee = lineeee.replace("\n", "").replace("\r","");
							            				String[] lines = lineeee.split("\001", -1);
							            				
							            		//		logger.info("lineeee==:"+lineeee);
							            				
							            				if(lines.length!=columns.length){
							            					logger.error("截取出的文件内容长度不一致：lines.length=："+lines.length +"|columns.length=:"+columns.length
							            						//	+lineeee
							            					);
							            						continue;
							            				//	maskLineBuffer.append(reader.readLine()+"\n");
							            				}
							            				
							            				int colSetNum = 0;
							            				for (int i = 0; i < columns.length; i++) {
							            					index = colNames.indexOf(columns[i]);
							            					colSetNum++;
							            					String data = lines[i];
							            					
							            					dataType=colsMap.get(no_header_column_cols.get(i));//数据类型
							            					
							            					maskLineBuffer.append((index > -1 ? 
							            							clReader[index].encrypt(
							            									
							            									data
							            							
							            							) 
							            							: lines[i]) +"\001");
							            					
							            					
							            					//--------------------------------------
							            					 if(null!=data && !"".equals(data)){
							           						  if("VARCHAR2".equals(dataType)||"CHAR".equals(dataType)||"NCHAR".equals(dataType)||
							           								  "NVARCHAR2".equals(dataType)||"CHARACTER".equals(dataType)
							           								  || "VARGRAPHIC".equals(dataType) || "VARCHAR".equals(dataType)||"LONG".equals(dataType)
							           								 || "LONGVARCHAR".equals(dataType) || "NVARCHAR".equals(dataType)
							           						  ){
							           							  String strValue = TypeChange.tranStr(data);
							           							  
							           							//  logger.info("脱敏前："+strValue);
							           							  if(index>=0){
							           								if(null!= strValue){
							           									
							           									if(databasecharacter!=null&&(("WE8ISO8859P1".equals(databasecharacter.trim())||"US7ASCII".equals(databasecharacter.trim())))){
																			strValue = new String(strValue.getBytes("ISO-8859-1"),"GBK");
																		//	logger.info("strValue==:"+strValue);
																		}
									            					}
							           								  strValue = clReader[index].encrypt(strValue);
							           							  }
							           							  
							           							//  logger.info("脱敏后："+strValue);
							           							  
							           							  target_pst.setString(colSetNum, strValue);
							           						  }else if("INT".equals(dataType)||"INTEGER".equals(dataType)||"SMALLINT".equals(dataType)
							           								  || "FLOAT".equals(dataType) || "BIT".equals(dataType) || "TINYINT".equals(dataType)
							           							|| "BIGINT".equals(dataType) || "REAL".equals(dataType)	 || "REAL".equals(dataType)  
							           							|| "DOUBLE".equals(dataType) || "NUMERIC".equals(dataType)
							           							 || "BIGDECIMAL".equals(dataType) || "DECIMAL".equals(dataType)
							           								  || "NUMBER".equals(dataType)
							           						  	){
							           							   BigDecimal lValue = TypeChange.stringToBigDecimal(data);
							           							   if(index>=0){
							           								  long tempLV = clReader[index].encrypt(lValue.longValue());
							           								  lValue = BigDecimal.valueOf(tempLV);
							           							   }
							           							   target_pst.setBigDecimal(colSetNum,lValue);
							           						  }else if("BINARY_DOUBLE".equals(dataType)
							           								   || "BINARY_FLOAT".equals(dataType)){
							           							   BigDecimal lValue = TypeChange.stringToBigDecimal(data);
							           							   if(index>=0){
							           								  long tempLV = clReader[index].encrypt(lValue.longValue());
							           								  lValue = BigDecimal.valueOf(tempLV);
							           							   }
							           							   target_pst.setBigDecimal(colSetNum,lValue);
							           						  }else if("TIME".equals(dataType)){
							           							  SimpleDateFormat sdf = new SimpleDateFormat("hh:mm:ss"); 
							           							  Time btime=new Time(sdf.parse(data).getTime());   
							           							  if(index>=0){
							           								  Date date = sdf.parse(data);
							           								  java.sql.Date sqlDate = new java.sql.Date(date.getTime());
							           								  Time time= new Time(clReader[index].encrypt(sqlDate).getTime());
							           								  target_pst.setTime(colSetNum,time);
							           							  }else{
							           								  target_pst.setTime(colSetNum, btime);
							           							  }
							           						  }else if("DATE".equals(dataType)){
							           						  	 if(data.length()>=10){
							           						  		  SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");                
							           								  Date date = sdf.parse(data);     
							           								  java.sql.Date sqlDate = new java.sql.Date(date.getTime());
							           								  if(index>=0){
							           									  try {
							           										sqlDate = clReader[index].encrypt(sqlDate);
							           									  } catch (Exception e) {
							           									  }
							           								  }
							           								  target_pst.setDate(colSetNum,sqlDate);
							           						  	 }else{
							           						  		  target_pst.setDate(colSetNum,null);
							           						  	 }
							           						  }
							           						  
							           						  else if("CLOB".equals(dataType) || "NCLOB".equals(dataType)){
							           							  target_pst.setString(colSetNum, TypeChange.tranStr(data));
							           						  }else if("BLOB".equals(dataType) || "BINARY".equals(dataType) || "VARBINARY".equals(dataType)){
							           							  ByteArrayInputStream bais1= new ByteArrayInputStream(TypeChange.tranStr(data).getBytes("GBK"));
							           						  	  target_pst.setBinaryStream(colSetNum,bais1,TypeChange.tranStr(data).getBytes("GBK").length);
							           						  }else if(dataType.indexOf("TIMESTAMP")>=0){
							           							  Timestamp tValue = TypeChange.stringToTimestamp(data);
							           							  if(index>=0){
							           								  Date date = new Date(tValue.getTime());
							           								  java.sql.Date sqlDate = new java.sql.Date(date.getTime());
							           								  Timestamp _ts_value = new Timestamp(clReader[index].encrypt(sqlDate).getTime());
							           								  target_pst.setTimestamp(colSetNum,_ts_value);
							           							  }else{
							           								  target_pst.setObject(colSetNum, tValue);
							           							  }
							           						  }else if("LONG RAW".equals(dataType) ||"LONGVARBINARY".equals(dataType) ){
							           						  	  ByteArrayInputStream bais1 = new ByteArrayInputStream(TypeChange.tranStr(data).getBytes());
							           						  	  target_pst.setBinaryStream(colSetNum,bais1,TypeChange.tranStr(data).getBytes().length);
							           						 //zxs add 2017-04-07
							           						  }else if(dataType.contains("INTERVAL") || "BFILE".equals(dataType)){
							           							  target_pst.setObject(colSetNum, data);
							           						//zxs add end  2017-04-07  
							           						  }else if(dataType.contains("ARRAY") ){
							           							 
							           							 //target_pst.setArray(colSetNum, data.);
							           							target_pst.setString(colSetNum, data);
									           				}else{
							           							//logger.info("此字段类型["+dataType+"]暂不支持");
							           							logFlag++;
							           							if(5>=logFlag){
							           								logger.error(tableTask.getTableOwner()+"."+tableTask.getTargetTableName()+"此字段类型["+dataType+"]暂不支持!当做String处理！");
							           							}
							           							target_pst.setString(colSetNum, data);
							           						  }
							           					  }else{
							           						  if("BIGDECIMAL".equals(dataType) || "DECIMAL".equals(dataType)||"NUMBER".equals(dataType)){
							           						  	  target_pst.setNull(colSetNum, Types.DECIMAL);
							           						  }else if("INTEGER".equals(dataType)||"INT".equals(dataType)||"LONG".equals(dataType)||"BIGINT".equals(dataType)){
							           							  target_pst.setNull(colSetNum, Types.INTEGER);
							           						  }else if("NUMERIC".equals(dataType)){
							           							  target_pst.setNull(colSetNum, Types.NUMERIC);
							           						  }else if("VARCHAR2".equals(dataType)||
							           								  "NVARCHAR2".equals(dataType)||
							           								  "VARGRAPHIC".equals(dataType) || "VARCHAR".equals(dataType)){
							           							  target_pst.setNull(colSetNum,Types.VARCHAR);
							           						  }else if("GRAPHIC".equals(dataType)||"CHARACTER".equals(dataType)||"CHAR".equals(dataType)||"NCHAR".equals(dataType)){
							           							  target_pst.setNull(colSetNum,Types.CHAR);
							           						  }else if("N/A".equals(dataType)){
							           							  target_pst.setNull(colSetNum,Types.BIT);
							           						  }else if("CHAR FOR BIT DATA".equals(dataType)){
							           							  target_pst.setNull(colSetNum,Types.BINARY);
							           						  }else if("BLOB".equals(dataType) || "BINARY_DOUBLE".equals(dataType)
							           								   || "BINARY_FLOAT".equals(dataType)){
							           							  target_pst.setNull(colSetNum,Types.BLOB);
							           						  }else if("BIGINT".equals(dataType)){
							           							  target_pst.setNull(colSetNum,Types.BIGINT);
							           						  }else if("FLOAT".equals(dataType)){
							           							  target_pst.setNull(colSetNum, Types.FLOAT);
							           						  }else if("DOUBLE".equals(dataType)){
							           						  	  target_pst.setNull(colSetNum, Types.DOUBLE);
							           						  }else if("LONG VARCHAR FOR BIT DATA".equals(dataType)){
							           							  target_pst.setNull(colSetNum, Types.LONGVARBINARY);
							           						  }else if("LONG VARCHAR".equals(dataType)|| "LONG VARGRAPHIC".equals(dataType)){
							           							  target_pst.setNull(colSetNum, Types.LONGNVARCHAR);
							           						  }else if("CLOB".equals(dataType)|| "DBCLOB".equals(dataType) || "NCLOB".equals(dataType)){
							           							  target_pst.setNull(colSetNum, Types.CLOB);
							           						  }else if("DATE".equals(dataType)){
							           							  target_pst.setNull(colSetNum, Types.DATE);
							           						  }else if("JAVA_OBJECT".equals(dataType)){
							           							  target_pst.setNull(colSetNum, Types.JAVA_OBJECT);
							           						  }else if("OTHER".equals(dataType)){
							           							  target_pst.setNull(colSetNum, Types.OTHER);
							           						  }else if("REAL".equals(dataType)){
							           							  target_pst.setNull(colSetNum, Types.REAL);
							           						  }else if("SMALLINT".equals(dataType)){
							           							  target_pst.setNull(colSetNum, Types.SMALLINT);
							           						  }else if("TIME".equals(dataType)){
							           							  target_pst.setNull(colSetNum, Types.TIME);
							           						  }else if("TIMESTAMP".equals(dataType)){
							           							  target_pst.setNull(colSetNum, Types.TIMESTAMP);
							           						  }else if("SMALLINT".equals(dataType)){
							           							  target_pst.setNull(colSetNum, Types.SMALLINT);
							           						  }else if("VARCHAR FOR BIT DATA".equals(dataType)){
							           							  target_pst.setNull(colSetNum, Types.VARBINARY);
							           						  }else{
							           							  target_pst.setNull(colSetNum,Types.VARCHAR);
							           						  }
							           						
							           					  }
							           				  }
							           				
							           					try{
							           						target_pst.addBatch();	
							           					}catch(SQLException e){
							           						retMessage = "添加数据异常:"+e.getMessage();
							           						logger.error("添加数据异常:",e);
							           						e.printStackTrace();
							           						throw new RuntimeException("添加数据异常:"+e.getMessage());
							           					}
							           						
							           					++totalCount;
							            				++commitCount;
							           					try {
							           						
							           						//logger.info("commitCount=:"+commitCount);
							           					//	logger.info("submit_num=:"+submit_num);
							           					//	logger.info("submit_batch=:"+submit_batch);
							           						if (commitCount == (submit_num * submit_batch)) {
							           							submit_batch++;
							           							target_pst.executeBatch();
							           							targetConn.commit();
							           						//	isCommit=true;
							           							logger.info(tableTask.getTableName()+"线程"+"提交"+submit_num+"成功!");
							           						//	task_logger.info(this.tableTask.getTableName()+"线程"+this.threadNum+"提交"+submit_num+"成功!");
							           						}
							           					} catch (SQLException e) {
							           						totalCount=totalCount-submit_num;
							           						e.printStackTrace();
							           						retMessage = tableTask.getTableName()+"线程"+"异常:"+e.getMessage();
							           						logger.error(tableTask.getTableName()+"线程"+"异常:",e);
							           						//task_logger.error(this.tableTask.getTableName()+"线程"+this.threadNum+"异常:",e);
							           						Helper.insertTableErrorInf(task, tableTask,"", pretreatSql, "", (int)submit_batch, "批量提交数据异常:"+e.getMessage());
							           						try {
							           							targetConn.rollback();
							           						} catch (SQLException e1) {
							           							logger.error(tableTask.getTableName()+"线程"+"回滚异常:",e1);
							           							//task_logger.error(this.tableTask.getTableName()+"线程"+this.threadNum+"回滚异常:",e1);
							           							Helper.insertTableErrorInf(task, tableTask,"", pretreatSql, "", (int)submit_batch, "回滚事务异常:"+e1.getMessage());
							           							e1.printStackTrace();
							           						}
							           						
							           						
							           						//examineSqlException(e.getErrorCode(),task.getId(), this.pool);
							           					}
							            					//--------------------------------------
							            					
							            					
							            				}
							            			//	writer.write(maskLineBuffer.substring(0, maskLineBuffer.lastIndexOf("\001")) +"\r\n");
							            				//maskLineBuffer.setLength(0);
							            			//	atomicSum.incrementAndGet();
							            				count++;
							            				//logger.info("count=:"+count);
							            				
							            			//}
							            			
							            			//------------------
							            			//将剩余数量提交
							        			 	try {
							        					target_pst.executeBatch();
							        					targetConn.commit();
							        					logger.info(tableTask.getTableName()+"线程"+"提交"+(commitCount%submit_num)+"成功!");
							        					//task_logger.info(this.tableTask.getTableName()+"线程"+this.threadNum+"提交"+(commitCount%submit_num)+"成功!");
							        				} catch (SQLException e) {
							        					totalCount = totalCount-(commitCount%submit_num);
							        					e.printStackTrace();
							        					retMessage = tableTask.getTableName()+"线程"+"异常:"+e.getMessage();
							        				//	Helper.insertTableErrorInf(task, tableTask,"", pretreatSql, "", (int)submit_batch, "批量提交数据异常:"+e.getMessage());
							        					logger.error(tableTask.getTableName()+"线程"+"异常:",e);
							        					//task_logger.error(this.tableTask.getTableName()+"线程"+this.threadNum+"异常:",e);
							        					try {
							        						targetConn.rollback();
							        					} catch (SQLException e1) {
							        						logger.error(tableTask.getTableName()+"线程"+"回滚异常:",e1);
							        					//	task_logger.error(this.tableTask.getTableName()+"线程"+this.threadNum+"回滚异常:",e1);
							        					//	Helper.insertTableErrorInf(task, tableTask,"", pretreatSql, "", (int)submit_batch, "回滚事务异常:"+e1.getMessage());
							        						e1.printStackTrace();
							        					}
							        					
							        				}
							            			logger.info(sourcePath.replace(".mask", "") + " 脱敏完成，耗时:" + (System.currentTimeMillis() - start) / 1000.0 + " 秒");
							            			//if ("MASKING".equals(tableTask.getBussineType())) {
							            			if("Y".equalsIgnoreCase(delFlag)){
							            				File file = new File(sourcePath);
							            				logger.info(sourcePath + " ,删除文件成功.............");
							            				file.delete();
							            			}
							                }catch(Exception e){
							                	logger.error("脱敏异常：",e);
							                	retMessage = "脱敏异常："+e.getMessage();
							                }finally{
							                	try {
													target_pst.close();
													targetConn.close();
												} catch (SQLException e) {
													// TODO Auto-generated catch block
													e.printStackTrace();
												}
							                	
							                }	
							                
							                String name = "hello";
							    	        for (int i = 0; i < 10000000; i++) {
							    	            name += name;
							    	        }
							                
							                //super.u
							                
							    	        logger.info("totalCount==:"+totalCount);
							            	superupdateTableTaskCount(tableTask.getTableId(),totalCount);
							            	
							            	updateTableRetMessage(tableTask.getTableId(),retMessage);
								
							            	*/
					                	//_________________________END___________________
					                	
					                	
					                	
					                	
					                	
					                }
								});
					}
				}
				pool.shutdown();
				while (true) {  
		            if (pool.isTerminated()) {  
		                logger.info(this.tableName+"结束了！！！！！！！！！！！！！！！！！！！！！！！！！");  
		                break;  
		            }  
		            try {
						Thread.sleep(200);
					} catch (InterruptedException e) {
						// TODO Auto-generated catch block
						e.printStackTrace();
					}  
		        }  
				
		try {
			
		
			String delFlag = ParamUtil.paramMap.get("RM_EXP_LOAD_FILE");
			if("Y".equalsIgnoreCase(delFlag)){
				logger.info("删除脱敏mask："+targetFile.replace(".mask", ""));
				logger.info("删除脱敏ctl："+targetFile.replace(".mask", "")+".ctl");
				FileUtils.deleteFile(targetFile.replace(".mask", ""));
				FileUtils.deleteFile(targetFile.replace(".mask", "")+".ctl");
			}
		} catch (Exception e1) {
			logger.error("删除脱敏mask或ctl异常：",e1);
			// TODO Auto-generated catch block
			e1.printStackTrace();
		}
		
		//6.结束更新任务状态
		
		//TableTaskManager.updateTableTaskStatus(tableId, 4);
		
		
		final long endTime = System.currentTimeMillis();//开始时间
		
		
		logger.info(this.tableTask.getTableOwner()+""+this.tableTask.getTableName()
		+"文件导出脱敏用时："+(endTime-startTime)/1000+"秒！"	);
		
		//源条数
		TableTask table = new TableTask();
		table.setTableId(tableId);
		table.setEndDate(new Date());  
		
		TableTask targetTableTask = super.getTableTaskByID(tableId);
		
		long sourceCount = targetTableTask.getSourceCount();
		
		long targetCount = targetTableTask.getTargetCount();
		
		if(targetCount<sourceCount){//目标数量小于源数量脱敏失败
			table.setStatus(5);	
		}else if(targetCount==sourceCount){//目标数量等于源数量脱敏成功
			table.setStatus(4);	
		}else{//目标数据量变多，脱敏失败
			//table.setStatus(4);
		}
		
	
		if(null != fileLists && fileLists.size()>=1){
			for(String filePath :fileLists){
				logger.info("文件==："+filePath);
			}
		}
		
		
	     
		
		
		table.setMaskWay("6");
		TableTaskManager.updateTableTask(table);
		super.updateTaleHis(table, task);
		
		try {//load 结束，删除脱敏文件
			String delFlag = ParamUtil.paramMap.get("RM_EXP_LOAD_FILE");
			
			if("Y".equalsIgnoreCase(delFlag)){
				
				String ORACLE_EXPDBFILE_PATH = ParamUtil.getParamValue("ORACLE_EXPDBFILE_PATH");
				
				String logPath = ORACLE_EXPDBFILE_PATH+"/"+this.tableTask.getTableOwner()+"/"+this.tableTask.getTableName()+"/log.log";
				
				logger.info(">删除日志文件>logPath==:"+logPath);
				FileUtils.deleteFile(logPath);
			}
					
		} catch (Exception e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
		logger.info("OracleEXPORT["+tableName+"]线程,结束!");

	}

	/**
	 * 更新表数据量
	 * @param tableId
	 * @param status
	 */
	public void superupdateTableTaskCount(String  tableId,long sourceCount){
		
		TableTaskManager.updateTableTaskCount(tableId,sourceCount);
		
	}
	
	/**
	 * 更新表数据量
	 * @param tableId
	 * @param status
	 */
	public void updateTableRetMessage(String  tableId,String retMessage){
		
		
		if(null != retMessage && !"".equals(retMessage.trim())){
			TableTask tableTask = new TableTask();
			tableTask.setTableId(tableId);
			tableTask.setRetmessage(StringUtils.getRetMessage(retMessage,100));
			
			TableTaskManager.updateTableTask(tableTask);	
		}
		
		
	}

	
	private String getCols(String[] col){
		StringBuffer colBuf = new StringBuffer();
		if(null != col && col.length>=1){
			
			for(String col1:col){
				colBuf.append(col1).append(",");
			}
		}else{
			return null;
		}
		
		return colBuf.toString();
	}
	


/**
 * 对于无头文件无列名的情况,查询目标表的列
 * @param targetConn
 * @param targetTableOwner
 * @param string
 * @param tarTableName
 * @return
 * @throws SQLException 
 */
public List<String> getTargetColStr(Connection targetConn, String tableOwner, String sourceDataBaseType, String tarTableName) throws SQLException {
	List<String> list = new ArrayList<String>();
	Helper helper=new Helper();
	String get_col_map = null;
		get_col_map = helper.getSqlByActivityKey(sourceDataBaseType.toUpperCase(),"GET_TABLE_COLUMNS_MSG");
	get_col_map=get_col_map.replace("$OWNER", tableOwner);
	get_col_map=get_col_map.replace("$TABLENAME", tarTableName);
	
	Statement st = targetConn.createStatement();
	
	logger.info("get_col_map==:"+get_col_map);
	ResultSet rs = st.executeQuery(get_col_map);
	
	while(rs.next()){
		list.add(rs.getString(2));
	}
	
	if(null!=st){
		st.close();
	}
	if(null!=rs){
		rs.close();
	}
	return list;
}

/**
 * 查询
 * @param targetConn
 * @param string
 * @param tarTableName
 * @param sourceDataBaseType 
 * @return
 * @throws SQLException 
 */
public Map<String,String> getColsMap(Connection targetConn, String tableOwner, String sourceDataBaseType, String tarTableName) throws SQLException{
	Map<String,String> map = new HashMap<String, String>();
	Helper helper=new Helper();
	String get_col_map = helper.getSqlByActivityKey(sourceDataBaseType.toUpperCase(),"GET_COL_MAP");
	get_col_map=get_col_map.replace("$OWNER", tableOwner);
	get_col_map=get_col_map.replace("$TABLENAME", tarTableName);
	
	Statement st = targetConn.createStatement();
	logger.info("取列SQLget_col_map=:"+get_col_map);
	ResultSet rs = st.executeQuery(get_col_map);
	
	while(rs.next()){
		map.put(rs.getString(1), rs.getString(2));
	}
	
	if(null!=st){
		st.close();
	}
	if(null!=rs){
		rs.close();
	}
	return map;
}



/**
 * 从list<TableColumnsTask>中预处理sql
 * @param list
 * @return
 */
public String getPretreatSql1(String targetOwner,String targetTable,List<String> cols){
	
	String pre_sql="insert into \"" + targetOwner + "\".\"" + targetTable +"\" ";
	StringBuffer target_insert_coulumn = new StringBuffer();
	StringBuffer target_insert_value= new StringBuffer();
	
	for (Iterator it = cols.iterator(); it.hasNext();) {
		String column = (String) it.next();
		target_insert_coulumn.append("\""+column+ "\",");
		target_insert_value.append("?,");
	}
	pre_sql += "("+target_insert_coulumn.toString()+")";
	pre_sql += " values("+target_insert_value.toString()+")";
	pre_sql = pre_sql.replace(",)", ")");
	return pre_sql;		
}




	/**
	 * shell脚本生成路径
	 */
	private String getShellUrl() {
		String url = this.realPath + "/zxshell/";
		File dirFile = new File(url);
		if (!dirFile.isDirectory()) {
			dirFile.mkdirs();
		}
		return url;
	}

	/**
	 * 导出文件所在路径
	 */
	private String getExportFileUrl() {
		String url = ParamUtil.paramMap.get("ORACLE_EXPDBFILE_PATH");
		if (url == null) {
			url = "/usr/tmp/";
		} else if (!url.startsWith("/")) {
			url = "/" + url;
		}
		url = url + "/expdbfile/";
		File dirFile = new File(url);
		if (!dirFile.isDirectory()) {
			dirFile.mkdirs();
		}
		return url;
	}


	private HashMap<String, StringBuffer> shellMap = new HashMap<String, StringBuffer>();

	private StringBuffer getExpShell() {
		String tableName = tableTask.getTableName();
		String tableOwner = tableTask.getTableOwner();
		String sourceId = this.task.getSourceId();
		SourceTargetDef sourceTargetDef = DBUtils
				.getsourceTargeDefById(sourceId);
		String userName = sourceTargetDef.getDatabaseUser();
		String password = "";
		try {
			StringEncrypter stringEncrypter = new StringEncrypter("DESede");
			password = stringEncrypter.decrypt(sourceTargetDef
					.getDatabasePassword());
		} catch (Exception e) {
			e.printStackTrace();
		}
		String ip = sourceTargetDef.getIpAddress();
		Integer port = sourceTargetDef.getPortNumber();
		this.database = sourceTargetDef.getDatabaseName();

		String fileUrl = getExportFileUrl();
		fileUrl = fileUrl + "/" + this.database + "/"
				+ tableTask.getTableOwner() + "/" + tableTask.getTableName()
				+ "/";
		File dirFile = new File(fileUrl);
		if (!dirFile.isDirectory()) {
			dirFile.mkdirs();
		}

		StringBuffer columns = new StringBuffer();
		TableColumnsTaskMapper tableColumnsTaskMapper = (TableColumnsTaskMapper) SpringUtil
				.getBean("tableColumnsTaskMapper");
		List<TableColumnsTask> list = tableColumnsTaskMapper
				.getTableColumnsTaskListByTableId(tableTask.getTableId());
		String fileSeparator = FileUtils.getFileSeparator("0x03");
		for (int i = 0; i < list.size(); i++) {
			String columnName = list.get(i).getColumnName();
			String dataType = list.get(i).getDataType();
			if (dataType.equalsIgnoreCase("date")
					|| dataType.equalsIgnoreCase("datetime")
					|| dataType.equalsIgnoreCase("timestamp")
					|| dataType.startsWith("TIMESTAMP")) {
				// columns.append("case when "+ columnName
				// +" is null then 'NULL' else to_char("+columnName+",'yyyy-mm-dd hh24:mi:ss') end ,");
				columns.append(columnName + ", ");
				continue;
			}
			if (dataType.equalsIgnoreCase("NUMBER")
					|| dataType.equalsIgnoreCase("float")
					|| dataType.equalsIgnoreCase("double")) {
				columns.append(" to_char(" + columnName + "), ");
				continue;
			}
			columns.append(columnName + ", ");

		}
		String shellUrl = getShellUrl();
		String strLineSp = " \n";
		StringBuffer sb = new StringBuffer("");
		sb.append("cd " + fileUrl).append(strLineSp);
		sb.append("rm -rf " + fileUrl + "*").append(strLineSp);
		sb.append("cd " + shellUrl).append(strLineSp);
		sb.append("./sqluldr2_linux64_10204.bin ");
		sb.append(userName + "/" + password + "@" + ip + ":" + port + "/"
				+ database);
		sb.append(" query=");
		sb.append("\" select ").append("h.*,").append(
				"'#HRhr#' from " + tableOwner + "." + tableName + " h \"");
		sb.append(" head=no field=0x03 quote=0x22 rows=500000 ");
		sb.append(" file=" + fileUrl + tableName + ".spl_%b.txt");
		sb.append(" batch=yes safe=yes table="
				+ tableTask.getTargetTableOwner() + "." + tableName
				+ " \n charset=" + sourceTargetDef.getFileCharset());
		return sb;
	}



	/**
	 * 执行分割任务
	 * 
	 * @param args
	 */
	public static boolean exec1(String args[]) {

		System.out.println("in exec1()");
		Process process = null;
		List<String> processList = new ArrayList<String>();
		// String execString = "source /home/Oracleinst1/sqllib/Oracleprofile";

		// Runtime.getRuntime().exec(execString);
		try {
			for (int i = 0; i < args.length; i++) {
				process = Runtime.getRuntime().exec(args[i]);
				BufferedReader input = new BufferedReader(
						new InputStreamReader(process.getInputStream()));
				String line = "";
				while ((line = input.readLine()) != null) {
					processList.add(line);
				}
				input.close();
			}
		} catch (Exception e) {
			e.printStackTrace();
			return false;
		}

		for (String line : processList) {
			System.out.println(line);
		}
		System.out.println("exec() end...");
		return true;

	}

	/**
	 * 执行分割任务
	 * 
	 * @param args
	 */
	public static boolean exec(String args[]) {

		System.out.println("in exec()");
		String execStr = "";
		if (args.length >= 1) {
			execStr = args[0];
		} else {
			System.out.println("参数为空!!!!");
			return false;
		}
		Process process = null;
		List<String> processList = new ArrayList<String>();
		// String execString = "source /home/Oracleinst1/sqllib/Oracleprofile";
		try {
			// Runtime.getRuntime().exec(execString);
			System.out.println("===================" + execStr);
			process = Runtime.getRuntime().exec(execStr);
			BufferedReader input = new BufferedReader(new InputStreamReader(
					process.getInputStream()));
			String line = "";
			while ((line = input.readLine()) != null) {
				processList.add(line);
			}
			input.close();
		} catch (IOException e) {
			e.printStackTrace();
			return false;
		}

		for (String line : processList) {
			System.out.println(line);
		}
		System.out.println("exec() end...");
		return true;

	}

	public boolean callShell(String shellString) {
		try {
			Process process = Runtime.getRuntime().exec(shellString);
			int exitValue = process.waitFor();
			if (0 != exitValue) {

				logger.info("call shell failed. error code is :" + exitValue);
				return false;
			}
		} catch (Throwable e) {
			logger.info("call shell failed. " + e);
			return false;
		}
		return true;
	}

	/**
	 * 判断文件是否存在!
	 * 
	 * @param file
	 * @return
	 */
	public static boolean judeFileExists(String file1) {
		File file = new File(file1);

		if (file.exists()) {
			return true;
		} else {
			return false;
		}

	}

	public boolean deleteFile(String sPath) {
		boolean flag = false;
		File file = new File(sPath);
		// 路径为文件且不为空则进行删除
		if (file.isFile() && file.exists()) {
			file.delete();
			flag = true;
		}
		return flag;
	}

	/**
	 * 获取文件大小（M）
	 * 
	 * @param filePath文件全路径
	 * @return
	 */
	public static long getFileSize(String filePath) {

		// 字节B /1024/1204 M
		File f = new File(filePath);
		if (f.exists() && f.isFile()) {
			return f.length() / (1024 * 1024);// /1024/1204;
		} else {
			return 0;
		}

	}


	private void execShell(final String shell) {
		Thread thread = new Thread(new Runnable() {
			@Override
			public void run() {
				try {
					Long start = System.currentTimeMillis();

					String[] shells = { "/bin/sh", "-c", shell };
					Process process = Runtime.getRuntime().exec(shells);
					StreamGobbler errorGobbler = new StreamGobbler(tableTask,
							null, process.getErrorStream(), LogType.ERROR);
					StreamGobbler outputGobbler = new StreamGobbler(tableTask,
							fileQueue, process.getInputStream(), LogType.OUTPUT);
					errorGobbler.start();
					outputGobbler.start();
					shellResult = process.waitFor();
					logger.info("Oracle 执行完成结果: " + shellResult + ",耗时："
							+ (System.currentTimeMillis() - start) / 1000.0
							+ " 秒。");

				} catch (Exception e) {
				}
			}
		});
		thread.start();
	}


}

/**
 * shell 日志输出
 * 
 * @author wangmin
 * 
 */
class StreamGobbler extends Thread {
	Logger logger = Logger.getLogger(StreamGobbler.class);
	InputStream is;
	LogType logType;
	TableTask tableTask = null;
	Queue<String> fileList = null;

	StreamGobbler(TableTask tableTask, Queue<String> fileList, InputStream is,
			LogType logType) {
		this.tableTask = tableTask;
		this.fileList = fileList;
		this.is = is;
		this.logType = logType;
	}

	public void run() {
		try {
			InputStreamReader isr = new InputStreamReader(is);
			BufferedReader br = new BufferedReader(isr);
			String line = null;
			while ((line = br.readLine()) != null) {
				logger.info(tableTask.getTableName() + "->输出日志类型：[" + logType
						+ "]>" + line);
				if (logType.equals(LogType.OUTPUT)
						&& line.contains("output file")
						&& line.contains("closed at")) {
					String path = line.substring(
							line.indexOf("output file")
									+ "output file ".length(),
							line.indexOf("closed at")).trim();
					logger.info("生成文件->" + path);
					fileList.add(path);
				}
			}
		} catch (IOException ioe) {
			ioe.printStackTrace();
		}
	}
}

// 枚举类型，使用关键字enum
enum LogType {
	ERROR, OUTPUT
}
