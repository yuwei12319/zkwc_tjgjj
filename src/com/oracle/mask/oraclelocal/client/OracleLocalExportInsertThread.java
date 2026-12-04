package com.oracle.mask.oraclelocal.client;


import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Time;
import java.sql.Timestamp;
import java.sql.Types;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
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
import com.core.utils.StringEncrypter.EncryptionException;
import com.oracle.utils.OracleBroker;
import com.oracle.utils.OracleHelper;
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
import com.zhhr.util.TaskStatusContants;

/**
 * @author 
 *  oracleExpLoad
 */
@SuppressWarnings("unchecked")
public class OracleLocalExportInsertThread extends DbToDbThread implements Runnable{
	Logger logger= Logger.getLogger(OracleLocalExportInsertThread.class);

	private String tableName;//原表名
	private TableTask tableTask;
	private String cols;
//	private String id;//分页表主键
	private String realPath;
//	private String tableTmp;
	private Task task;
//	private long threadNumber;
	private String database = "sample";
	
	private String expUrl = "/usr/tmp";
	
	private String version = null;
	
	private ThreadPool maskingPool;//脱敏的线程池
	
	private String sourceDefId;
	private String targetDefId;	
	
	public String databasecharacter=null;
	
	private String targetFile = null;
	
	
	String DBCharset;
	String[] columns = null;
	//存放文件名称
	Queue<String> fileQueue=new LinkedList<String>();
	//脱敏数据库数量
	private AtomicLong atomicSum=new AtomicLong(0);
	private  volatile  int shellResult =Integer.MAX_VALUE;
	// 同表多次脱敏区别标识
	String configIdMs = null;
	
	
	public OracleLocalExportInsertThread(Task task,String tableName,
							TableTask tableTask,String cols,String realPath,ThreadPool maskingPool,
	String sourceDefId,String targetDefId,String[] colums						
	){
		this.task=task;
		this.tableName=tableName;
		this.tableTask = tableTask;
		this.cols = cols ;
		this.realPath=realPath;
		this.maskingPool = maskingPool;
		this.sourceDefId=sourceDefId;
		this.targetDefId=targetDefId;
		this.columns = colums;
	}
	
	public Connection getDbConnection(String sourceTargetId) {
		OracleBroker ob=new OracleBroker();
		Connection conn=ob.getOracleConnById(sourceTargetId);
		return conn;
	}
	
	@SuppressWarnings("unused")
	public void run() {

		logger.info("OracleEXPORT["+tableName+"]线程,启动!");
		String tableId = this.tableTask.getTableId();
		TableTask tableTask2 = new TableTask();
		tableTask2.setStartDate(new Date());
		tableTask2.setTableId(tableId);
		tableTask2.setEndDate(null);
		tableTask2.setRetmessage("");
		tableTask2.setStatus(null);
		TableTaskManager.updateTableTask(tableTask2);
		
		
		this.sourceDefId=sourceDefId;
	//	this.targetDefId=targetDefId;
		
		SourceTargetDef sourceDef = getSourceOrTargetDef(this.sourceDefId);
		
		//SourceTargetDef targetDef = getSourceOrTargetDef(this.targetDefId);
		
		
	
	//	int status = this.tableTask.getStatus();
		//TableTaskManager.updateTableTaskStatus(tableId, 3);//执行中
		
		Connection srcConn = getDbConnection(this.tableTask.getSourceId());

		boolean ok = false ;
		// 21导出完成，22导出失败，23拆分完成，24拆分失败，25脱敏完成，26脱敏失败，27合并完成，28合并失败，29load完成，30load失败
		//公司字典有变化21转为31导出完成，22转为32导出失败
	//	logger.info("OracleEXPORT["+tableName+"]begin 当前状态： "+ status);
		//1.export导出文件
		String interfaceUrl1 = this.realPath + "/WEB-INF/classes/beans/";// set算法接口的路径
		String LOG_FILE_PATH1 = ParamUtil.getParamValue("LOG_FILE_PATH");

		
		
		final String interfaceUrl = interfaceUrl1;// set算法接口的路径
		final String LOG_FILE_PATH = LOG_FILE_PATH1;
		
		final long submitNum = tableTask.getSubmitNumber(); // 批量提交数
		
		final	String databasecharacter = sourceDef.getFileCharset();
		
		//List<String> split_sql_list=OracleHelper.getD2DTableShell(this.tableTask,sourceDef,targetDef,super.getColumns(this.tableTask.getTableId()));
		List<String> split_sql_list=OracleHelper.getLocalTableShell(this.tableTask,sourceDef,super.getColumns(this.tableTask.getTableId()));
		
		List<String> targetFiles =  new ArrayList<String>();
		
		String threadCount = ParamUtil.getParamValue("ORACLECLIENTTHREADCOUNT");
		int count1 = 10;
		
		if(null == threadCount || "".equals(threadCount.trim())){
			 count1 = 10;
		}else{
			 count1 = Integer.parseInt(threadCount.trim());
		}
		
		logger.info(tableName+">>tableTask.getStatus()==:"+tableTask.getStatus());
		if(		tableTask.getStatus()==TaskStatusContants.TABLE_TASK_STATUS_TRUNCATE_SOURCE_SUCCEED//清空源表成功
				||tableTask.getStatus()==TaskStatusContants.TABLE_TASK_STATUS_TRUNCATE_SOURCE_FAILURE//清空源表失败
				||tableTask.getStatus()==TaskStatusContants.TABLE_TASK_STATUS_FAILURE//失败
				||tableTask.getStatus()==TaskStatusContants.TABLE_TASK_STATUS_EXPORT_SUCCEED){//导出完成
			logger.info("清空源表成功;清空源表失败;失败;导出完成状态不需要导出文件！");
			//以上4中情况不需要导出文件
		}else{
			logger.info("执行导出命令开始："+split_sql_list.get(0));
			execShell(split_sql_list.get(0));//执行导出命令	
			
			
			//	String sourcePath=null;
			//	String maskPath=null;
				//shell 没有执行完成
				//if(shellResult==Integer.MAX_VALUE) {
			
			
				 ExecutorService pool = Executors.newFixedThreadPool(count1);
					while(true) {
						
					
					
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
							
							targetFiles.add(targetFile);
							
							if ("MASKING".equals(tableTask.getBussineType())) {
								
							}else{
								continue;
							}
							
	            			logger.info(sourcePath+"，添加到线程池中。。。");
							pool.execute(
									new Runnable() {
						                @Override
						                public void run() {

						                
						                
						                }	
									
									});
									
							//maskFile( sourcePath, sourcePath.replace(".mask", ""), colNames, clReader, submitNum,this.delimiter);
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
					
					
					logger.info("shellResult=："+shellResult+"|Integer.MAX_VALUE=:"+Integer.MAX_VALUE+"|fileQueue.size()=:"+fileQueue.size());
						
		}
		
		
	
	
				
				logger.info("this.tableTask.getTableId()=:"+this.tableTask.getTableId());
				TableTask tableTask1 = TableTaskManager.getTableTaskByTableId(this.tableTask.getTableId());
				
				logger.info("tableTask.getStatus()=:"+tableTask1.getStatus());
				logger.info("tableTask.getRetmessage()=:"+tableTask1.getRetmessage());
				if(null!=tableTask1 && tableTask1.getStatus()!=TaskStatusContants.TABLE_TASK_STATUS_EXPORT_FAILURE){//32EXPORT导出失败
					
				}else{
					logger.error(tableName+"EXPORT导出失败！");
					return;
				}
		
				if(		tableTask.getStatus()==TaskStatusContants.TABLE_TASK_STATUS_TRUNCATE_SOURCE_SUCCEED//清空源表成功
						||tableTask.getStatus()==TaskStatusContants.TABLE_TASK_STATUS_TRUNCATE_SOURCE_FAILURE//清空源表失败
						||tableTask.getStatus()==TaskStatusContants.TABLE_TASK_STATUS_FAILURE//失败
						||tableTask.getStatus()==TaskStatusContants.TABLE_TASK_STATUS_EXPORT_SUCCEED){//导出完成
					//以上4中情况不需要导出文件
					logger.info("清空源表成功;清空源表失败;失败;导出完成状态不需要导出文件！");
				}else{
					logger.info("状态更新成导出成功！");
					TableTaskManager.updateTableTaskStatus(this.tableTask.getTableId(), TaskStatusContants.TABLE_TASK_STATUS_EXPORT_SUCCEED);
					
				}
		
				
				
	//	logger.info("OracleEXPORT["+tableName+"]after merge 当前状态： "+ status+"开始load文件！");
		String delFlag = ParamUtil.paramMap.get("RM_EXP_LOAD_FILE");
		//5.load文件到库表
		//if(27==status || 30==status){}
		
		
		boolean truncateTable = false;
		
		try {
			srcConn = getDbConnection(this.tableTask.getSourceId());
			
			truncateTable = truncateDataToSourceTable(srcConn);
			
			TableTaskManager.updateTableTaskStatus(this.tableTask.getTableId(), TaskStatusContants.TABLE_TASK_STATUS_TRUNCATE_SOURCE_SUCCEED);
			logger.info("状态更新成删除源表成功！");
		} catch (Exception e2) {
			
			// TODO Auto-generated catch block
			e2.printStackTrace();
		}finally{
			if(srcConn!=null){
				
				try {
					srcConn.close();
				} catch (SQLException e) {
					// TODO Auto-generated catch block
					e.printStackTrace();
				}
			}
		}


		if(!truncateTable){
			TableTaskManager.updateTableTaskStatus(this.tableTask.getTableId(), TaskStatusContants.TABLE_TASK_STATUS_TRUNCATE_SOURCE_FAILURE);
			logger.error("清空源表失败！");
			return ;
		}
		
		
		if(		tableTask.getStatus()==TaskStatusContants.TABLE_TASK_STATUS_TRUNCATE_SOURCE_SUCCEED//清空源表成功
				||tableTask.getStatus()==TaskStatusContants.TABLE_TASK_STATUS_TRUNCATE_SOURCE_FAILURE//清空源表失败
				||tableTask.getStatus()==TaskStatusContants.TABLE_TASK_STATUS_FAILURE//失败
				||tableTask.getStatus()==TaskStatusContants.TABLE_TASK_STATUS_EXPORT_SUCCEED){//导出完成
			//以上4中情况不需要导出文件
			
			logger.info("清空源表成功;清空源表失败;失败;导出完成状态文件已经导出成功！");
			String ORACLE_EXPDBFILE_PATH = ParamUtil.getParamValue("ORACLE_EXPDBFILE_PATH");
			
			String filePath = ORACLE_EXPDBFILE_PATH+"/"+this.tableTask.getTableOwner()+"/"+this.tableTask.getTableName()+"/";
			
			logger.info(">>filePath==:"+filePath);
			List<String> targetFiles1 = FileUtils.getfileNameListByPath(filePath);
			
			List<String> targetFiles2 = new ArrayList<String>();
			
			if(null!=targetFiles1 && targetFiles1.size()>=1){
				for(String targetFilePath :targetFiles1){
					logger.info(">>targetFilePath=:"+targetFilePath);
					if(targetFilePath.endsWith(".mask")){
						targetFiles2.add(targetFilePath);
					}
				}
				targetFiles = targetFiles2;
			}else{
			
				logger.info("导出文件为空！");
				return;
			}
			
			
		}else{
			logger.info("文件导出！");
		}
		
		
		if(null != targetFiles && targetFiles.size()>=1){
			logger.info("targetFiles=:"+targetFiles);
			 ExecutorService pool1 = Executors.newFixedThreadPool(count1);
				for(final String targetFile:targetFiles){

					OracleLocalMaskingInsertThread OracleLocalMaskingInsertThread = new OracleLocalMaskingInsertThread(
							this.task,this.tableName,this.tableTask,this.cols,this.realPath,this.maskingPool,
							this.sourceDefId,null,this.columns,databasecharacter,LOG_FILE_PATH,interfaceUrl,targetFile);
					pool1.execute(OracleLocalMaskingInsertThread);
					
					/*while(true){
						try {
							Thread.sleep(1000);
						} catch (InterruptedException e) {
							logger.error("线程正在等待，正在强制执行停止...");
							//e.printStackTrace();
						}
						if(this.maskingPool.taskQueue.size()<=ContantsUtils.QUEUE_SIZE){
							this.maskingPool.addExecuteTask(OracleLocalMaskingInsertThread);
							logger.info("ORACLE:"+tableTask.getTableOwner()+"."+ tableTask.getTableName()+"脱敏线程"+targetFile+"加入线程池..");
							break;
						}
						
					}*/
			}
				
				pool1.shutdown();
				while (true) {  
		            if (pool1.isTerminated()) {  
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
			
		}else{
			logger.info("targetFiles为空！");
		}
	
		
		//6.结束更新任务状态
		
		//TableTaskManager.updateTableTaskStatus(tableId, 4);
		//源条数
		
		long sourceCount;
		try {
			srcConn = getDbConnection(this.tableTask.getSourceId());
			sourceCount = OracleHelper.getSourceCount("N", tableTask.getTableOwner(), tableTask.getTableName(), srcConn);
		} catch (SQLException e) {
			logger.info("OracleEXPORT查询原表  ["+tableName+"]总记录数失败！");
			sourceCount = 0;
		}finally{
			if(srcConn!=null){
				
				try {
					srcConn.close();
				} catch (SQLException e) {
					// TODO Auto-generated catch block
					e.printStackTrace();
				}
			}
		}
		TableTask table = new TableTask();
		table.setTableId(tableId);
		table.setEndDate(new Date());  
		logger.info("sourceCount=:"+sourceCount+"|tableTask.getSourceCount()=:"+tableTask.getSourceCount());
		if(sourceCount == tableTask.getSourceCount()){
			table.setRetmessage("脱敏成功！");
			table.setStatus(TaskStatusContants.TABLE_TASK_STATUS_SUCCEED);	
		}else{
			table.setStatus(TaskStatusContants.TABLE_TASK_STATUS_FAILURE);	
			
		}
		
		
		
		table.setTargetCount(sourceCount);
		table.setMaskWay("6");
		TableTaskManager.updateTableTask(table);
		super.updateTaleHis(table, task);
		
		try {//load 结束，删除脱敏文件
			
			if("Y".equalsIgnoreCase(delFlag)){
				
				String ORACLE_EXPDBFILE_PATH = ParamUtil.getParamValue("ORACLE_EXPDBFILE_PATH");
				
				String logPath = ORACLE_EXPDBFILE_PATH+"/"+this.tableTask.getTableOwner()+"/"+this.tableTask.getTableName()+"/log.log";
				
				logger.info(">删除日志文件>logPath==:"+logPath);
				FileUtils.deleteFile(logPath);
			}
					
			
			if("Y".equalsIgnoreCase(delFlag) && sourceCount == tableTask.getSourceCount() && table.getStatus()==4){
				SourceTargetDef sourceTargetDef = DBUtils.getsourceTargeDefById(this.task.getSourceId());
				this.database = sourceTargetDef.getDatabaseName();
				String fileUrl = getExportFileUrl();
				fileUrl = fileUrl + "/"+this.database +"/" + tableTask.getTableOwner() +"/" +tableTask.getTableName() +"/";
				String[] str=new String[]{"rm -rf " +fileUrl};
			     
			   	logger.info( "load 结束，执行删除命令:"+str[0]);
			    exec(str); 
			}
		} catch (Exception e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
		logger.info("OracleEXPORT["+tableName+"]线程,结束!");

	}

	
	private boolean truncateDataToSourceTable(Connection sourceConn) throws Exception {
		Statement source_st = null;

		try {
			// 删除原表数据
			source_st = sourceConn.createStatement();
			source_st.execute("truncate table " + tableName);
			//updateTablePaging(this.id,TaskStatusContants.TABLE_PAGING_TASK_STATUS_SUCCEED);//成功
			super.updateTableTaskStatusByTableID(this.tableTask.getTableId(), "retCode=9058;retMessage=删除原表["+tableName+"]数据成功", TaskStatusContants.TABLE_TASK_STATUS_TRUNCATE_SOURCE_SUCCEED);
			tableTask.setRetmessage("retCode=9058;retMessage=删除原表["+tableName+"]数据成功");
			tableTask.setStatus(TaskStatusContants.TABLE_TASK_STATUS_TRUNCATE_SOURCE_SUCCEED);
			return true;
		} catch (Exception e) {
			e.printStackTrace();
			logger.error("retCode=9059;retMessage=删除原表数据出现错误:"+ e.getMessage());
			//改变分页表中执行状态
			//updateTablePaging(this.id,TaskStatusContants.TABLE_PAGING_TASK_STATUS_FAILURE);//失败
			super.updateTableTaskStatus(this.tableTask.getTableId(), "retCode=9059;retMessage=删除原表数据失败:"+ e.getMessage(), TaskStatusContants.TABLE_TASK_STATUS_TRUNCATE_SOURCE_FAILURE);
			//更新表的历史记录
			super.updateTaleHis(tableTask, task);
		//	Helper.insertTableErrorInf(task, tableTask,tableTmp, "", this.thread_sql, 0, "删除原表数据异常:"+e.getMessage());
			return false;
		} 
	
	}
	

	private StringBuffer getConfigShell(){
		
	   	SourceTargetDefMapper sourceTargetMapper = (SourceTargetDefMapper) SpringUtil.getBean("sourceTargetDefMapper");
	   	SourceTargetDef sourceTargetDef = sourceTargetMapper.selectByPrimaryKey(task.getSourceId());
	   	String pwd="";
		try {
			StringEncrypter encrDecr = new StringEncrypter("DESede");
			String srcPasswd = sourceTargetDef.getDatabasePassword();
			pwd = encrDecr.decrypt(srcPasswd);
		} catch (EncryptionException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}	 		
		String fi = getShellUrl() + tableTask.getTableName() +"_exp.sql" ;
		String fileUrl = getExportFileUrl();
		fileUrl = fileUrl + "/"+this.database +"/" + tableTask.getTableOwner() +"/" +tableTask.getTableName() +"/";		
		StringBuffer sb = new StringBuffer();
		String strLineSp="\n";
		sb.append("source  ~/.bash_profile").append(strLineSp);
		sb.append("cd "+fileUrl).append(strLineSp);
		sb.append("rm -rf *").append(strLineSp);	
		sb.append("export NLS_LANG=AMERICAN_AMERICA.ZHS16GBK").append(strLineSp);
		String cmd="sqlplus "+sourceTargetDef.getDatabaseUser()+"/"+pwd+"@"+sourceTargetDef.getIpAddress()+":"+sourceTargetDef.getPortNumber()+"/"+sourceTargetDef.getDatabaseName()+" @"+fi;			
		sb.append(cmd);
		return sb;
	}
	
	/**
	 * shell脚本生成路径
	 */
	private String getShellUrl(){
		String url = this.realPath + "/zxshell/";
		File dirFile=new File(url);
		if(!dirFile.isDirectory()){
			dirFile.mkdirs();
		}
		return url ;
	}
	
	/**
	 * 导出文件所在路径
	 */
	private String getExportFileUrl(){
		String url = ParamUtil.paramMap.get("ORACLE_EXPDBFILE_PATH");
		if(url==null){
			url = "/usr/tmp/";
		}else if(!url.startsWith("/")){
			url = "/"+url;
		}
		url = url + "/expdbfile/";
		File dirFile=new File(url);
		if(!dirFile.isDirectory()){
			dirFile.mkdirs();
		}
		return url;
	}
	

	
	
	
	private StringBuffer getExpShell() {
		String tableName = tableTask.getTableName() ;
		String tableOwner = tableTask.getTableOwner();
		String sourceId = this.task.getSourceId();
		SourceTargetDef sourceTargetDef = DBUtils.getsourceTargeDefById(sourceId);
		String userName = sourceTargetDef.getDatabaseUser();
		String password = "";
		try{
			StringEncrypter stringEncrypter = new StringEncrypter("DESede");
			password = stringEncrypter.decrypt(sourceTargetDef.getDatabasePassword());
		}catch(Exception e){
			e.printStackTrace();
		}
		String ip = sourceTargetDef.getIpAddress();
		Integer port = sourceTargetDef.getPortNumber();
		this.database = sourceTargetDef.getDatabaseName();
		
		String fileUrl = getExportFileUrl();
		fileUrl = fileUrl + "/"+this.database +"/" + tableTask.getTableOwner() +"/" +tableTask.getTableName() +"/";
		File dirFile=new File(fileUrl);
		if(!dirFile.isDirectory()){
			dirFile.mkdirs();
		}
		
		StringBuffer columns=new StringBuffer();
		TableColumnsTaskMapper tableColumnsTaskMapper = (TableColumnsTaskMapper) SpringUtil.getBean("tableColumnsTaskMapper");
		List<TableColumnsTask> list= tableColumnsTaskMapper.getTableColumnsTaskListByTableId(tableTask.getTableId());
		String fileSeparator = FileUtils.getFileSeparator("0x03");
		for(int i=0;i<list.size();i++){
			String columnName = list.get(i).getColumnName();
			String dataType =  list.get(i).getDataType();
			if(dataType.equalsIgnoreCase("date") || dataType.equalsIgnoreCase("datetime") || dataType.equalsIgnoreCase("timestamp")|| dataType.startsWith("TIMESTAMP")){
				//columns.append("case when "+ columnName +" is null then 'NULL' else to_char("+columnName+",'yyyy-mm-dd hh24:mi:ss') end ,");
				columns.append(columnName+", ");
				continue;
			}
			if(dataType.equalsIgnoreCase("NUMBER")||dataType.equalsIgnoreCase("float")||dataType.equalsIgnoreCase("double")){
				columns.append(" to_char("+columnName+"), ");
				continue;
			}
			columns.append(columnName+", ");
			
		}
		String shellUrl = getShellUrl();
		String strLineSp = " \n";
		StringBuffer sb = new StringBuffer("");
		sb.append("cd "+fileUrl).append(strLineSp);
		sb.append("rm -rf "+fileUrl+"*").append(strLineSp);		
		sb.append("cd "+shellUrl).append(strLineSp);
		sb.append("./sqluldr2_linux64_10204.bin ");
		sb.append(userName+"/"+password+"@"+ip+":"+port+"/"+database);
		sb.append(" query=");
		sb.append("\" select ").append("h.*,").append("'#HRhr#' from "+ tableOwner +"."+tableName+" h \"");
		sb.append(" head=no field=0x03 quote=0x22 rows=500000 ");
		sb.append(" file="+fileUrl+tableName+".spl_%b.txt");
		sb.append(" batch=yes safe=yes table="+tableTask.getTargetTableOwner()+"."+tableName+" \n charset="+sourceTargetDef.getFileCharset());
		return sb;
	}
	
	 /**
	    * 执行分割任务
	    * @param args
	    */
	   public static boolean exec(String args[]) {  

		   System.out.println("in exec()");
			String execStr = "";
			if(args.length>=1){
				execStr = args[0];
			}else{
				System.out.println("参数为空!!!!");
				return false;
			}
		       Process process = null;  
		       List<String> processList = new ArrayList<String>(); 
		       //String execString = "source /home/Oracleinst1/sqllib/Oracleprofile";
		       try {  
		    	   //Runtime.getRuntime().exec(execString);
		    	   System.out.println("==================="+execStr);
		           process = Runtime.getRuntime().exec(execStr);  
		           BufferedReader input = new BufferedReader(new InputStreamReader(process.getInputStream()));  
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
	   
	   
	   public  boolean callShell(String shellString ) {  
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
		 * @param filePath文件全路径
		 * @return
		 */
		public static long getFileSize(String filePath) {

			//字节B  /1024/1204  M
			File f= new File(filePath);
			if (f.exists() && f.isFile()){
				return f.length()/(1024*1024);///1024/1204;
			}else{
				return 0;
			}

			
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
			}
		return true;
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
	
	private void execShell(final String shell) {
		Thread thread = new Thread(new Runnable() {
			@Override
			public void run() {
				try {
					Long start = System.currentTimeMillis();
					
					
					String[] shells = { "/bin/sh", "-c", shell };
					Process process = Runtime.getRuntime().exec(shells);
					StreamGobbler2 errorGobbler = new StreamGobbler2(tableTask, null, process.getErrorStream(),
							LogType2.ERROR);
					StreamGobbler2 outputGobbler = new StreamGobbler2(tableTask, fileQueue, process.getInputStream(),
							LogType2.OUTPUT);
					errorGobbler.start();
					outputGobbler.start();
					shellResult = process.waitFor();
					logger.info("Oracle 执行完成结果: " + shellResult + ",耗时：" + (System.currentTimeMillis() - start) / 1000.0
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
 * @author wangmin	
 *
 */
class StreamGobbler2 extends Thread {
	Logger logger = Logger.getLogger(StreamGobbler2.class);
	InputStream is;
	LogType2 logType;
	TableTask tableTask = null;
	Queue<String> fileList=null;

	StreamGobbler2(TableTask tableTask, Queue<String> fileList,InputStream is, LogType2 logType) {
		this.tableTask = tableTask;
		this.fileList=fileList;
		this.is = is;
		this.logType = logType;
	}

	public void run() {
		try {
			InputStreamReader isr = new InputStreamReader(is);
			BufferedReader br = new BufferedReader(isr);
			String line = null;
			boolean statusTag = false;//成功标识
			
			while ((line = br.readLine()) != null) {
				logger.info(tableTask.getTableName() + "->输出日志类型：[" + logType + "]>" + line);
				if(logType.equals(LogType2.OUTPUT)&&line.contains("output file")&&line.contains("closed at")) {
					String path= line.substring(line.indexOf("output file")+"output file ".length(),line.indexOf("closed at")).trim();
					logger.info( "生成文件->" + path);
					statusTag=true;
					fileList.add(path);
				}else if(line.contains("rows exported at")){
					continue;
				}else{
					statusTag=false;
					logger.error("导出文件异常："+line);
					TableTask table = new TableTask();
					logger.info("this.tableTask.getTableId()==:"+this.tableTask.getTableId());
					table.setTableId(this.tableTask.getTableId());
					table.setEndDate(new Date());  
					table.setStatus(TaskStatusContants.TABLE_TASK_STATUS_EXPORT_FAILURE);//32EXPORT导出失败
					table.setRetmessage(StringUtils.getRetMessage("导出文件异常："+line, 300));	
					TableTaskManager.updateTableTask(table);
				}
			}
			
			if(statusTag){
				TableTaskManager.updateTableTaskStatus(this.tableTask.getTableId(), TaskStatusContants.TABLE_TASK_STATUS_EXPORT_SUCCEED);
			}
			
		} catch (IOException ioe) {
			ioe.printStackTrace();
		}
	}
}

//枚举类型，使用关键字enum
enum LogType2 {
	ERROR,OUTPUT
}




