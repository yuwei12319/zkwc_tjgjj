package com.oracle.mask.oraclelocal.client;


import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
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
public class OracleLocalMaskingInsertThread extends DbToDbThread implements Runnable{
	Logger logger= Logger.getLogger(OracleLocalMaskingInsertThread.class);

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
	
	private String fileCharset;
	private String LOG_FILE_PATH;
	private String interfaceUrl;
	private String sourcePath;
	
	
	public OracleLocalMaskingInsertThread(Task task,String tableName,
							TableTask tableTask,String cols,String realPath,ThreadPool maskingPool,
	String sourceDefId,String targetDefId,String[] colums,
	String fileCharset,String LOG_FILE_PATH,String interfaceUrl,String sourcePath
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
		this.fileCharset = fileCharset;
		this.LOG_FILE_PATH = LOG_FILE_PATH;
		this.interfaceUrl = interfaceUrl;
		this.sourcePath = sourcePath;
	}
	
	public Connection getDbConnection(String sourceTargetId) {
		OracleBroker ob=new OracleBroker();
		Connection conn=ob.getOracleConnById(sourceTargetId);
		return conn;
	}
	
	@SuppressWarnings("unused")
	public void run() {

		logger.info("OracleEXPORT["+sourcePath+"]线程,启动!");

		insertDb( LOG_FILE_PATH, interfaceUrl, sourcePath,null,null,fileCharset);
		
		logger.info("OracleEXPORT["+sourcePath+"]线程,结束!");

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
	
	private boolean exportDB() {

		logger.info( "============in exportDB()============================");
		String isCreate = ParamUtil.paramMap.get("ORACLE_SHELL_ISCREATE");
		String fi = getShellUrl() + tableTask.getTableName() +"_exp.sh" ;
		logger.info( ">>>>expShell file name===" + fi);
		if("Y".equalsIgnoreCase(isCreate)){//是否重新生成脚本		
			StringBuffer expShell = getExpShell();
			logger.info( ">>>>expShell===" + expShell);
			writeFile(expShell, fi);
		}		
//		StringBuffer configShell = getConfigShell();
//		String config = getShellUrl() +tableTask.getTableName()+"_config.sh";
//		if(isCreate.equalsIgnoreCase("Y")){
//			writeFile(configShell, config);
//		}
		
		
	   	String fileUrl = getExportFileUrl();
	   	fileUrl = fileUrl + "/"+this.database +"/" + tableTask.getTableOwner() +"/" +tableTask.getTableName() +"/" ;
	   	logger.info( "导出文件位置:" + fileUrl);
	   	
		String[] cmd = { "/bin/sh", "-c","sh "+  fi};
		logger.info("执行导出命令:"+cmd[2]);
		TableTaskManager.updateTableTaskStatus(tableTask.getTableId(), 8);
		// 执行Shell命令
		try{
			Process process = Runtime.getRuntime().exec(cmd);
	        BufferedReader input = new BufferedReader(new InputStreamReader(process.getInputStream()));  
	        String line = ""; 
	        StringBuffer resultMessage = new StringBuffer();
	        while ((line = input.readLine()) != null) {  
	     	   resultMessage.append(line);
	        }  
	        logger.info("执行导出shell命令返回结果:"+resultMessage.toString());
	        logger.info("======文件====="+fileUrl+tableTask.getTableName()+".spl_1.txt");
	    	File file=new File(fileUrl+tableTask.getTableName()+".spl_1.txt");
	        if(file.exists()){
	        	return true;
	        }
	        return false;
		}catch(Exception e){
			e.printStackTrace();
			return false;
		}
		
		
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
	
	private void writeFile(StringBuffer fileSb,String fileName){
		try {
			OutputStream os = new FileOutputStream(new File(fileName));
			os.write(fileSb.toString().getBytes());
			os.flush();
			os.close();
		} catch (FileNotFoundException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		} catch (IOException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
	}

	private HashMap<String, StringBuffer> shellMap = new HashMap<String, StringBuffer>();
	
	
	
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
	
	private StringBuffer getLoadShell() {
		String tableName = tableTask.getTableName() ;

		
		String fileUrl = getExportFileUrl();
		fileUrl = fileUrl + "/"+this.database +"/" + tableTask.getTableOwner() +"/" +tableTask.getTableName() +"/";


		StringBuffer columns=new StringBuffer("(");
		TableColumnsTaskMapper tableColumnsTaskMapper = (TableColumnsTaskMapper) SpringUtil.getBean("tableColumnsTaskMapper");
		List<TableColumnsTask> list= tableColumnsTaskMapper.getTableColumnsTaskListByTableId(tableTask.getTableId());
		for(int i=0;i<list.size();i++){
			String columnName = list.get(i).getColumnName();
			String dataType =  list.get(i).getDataType();
			Integer length =  list.get(i).getDataLength();
			
			if(i==list.size()-1){
				if(dataType.equalsIgnoreCase("date") || dataType.equalsIgnoreCase("datetime")
						|| dataType.equalsIgnoreCase("timestamp") || dataType.startsWith("TIMESTAMP")){
					//loadshell时间类型处理
					columns.append(columnName +" DATE \"YYYY-MM-DD HH24:MI:SS\" NULLIF("+columnName+"='NULL')) ");
					break;
				}
				if(dataType.equalsIgnoreCase("blob")||dataType.equalsIgnoreCase("clob")
						||dataType.equalsIgnoreCase("long")||dataType.equalsIgnoreCase("NCLOB")){
					//loadshell blob类型处理
					columns.append(" \""+columnName +"\" char(1000000))");
					break;
				}				
				if(dataType.equalsIgnoreCase("varchar2") || dataType.equalsIgnoreCase("varchar") 
						||dataType.equalsIgnoreCase("char")){
					//char类型处理
					columnName = "\"" +columnName+"\"" +" char("+length+")";
					columns.append(""+columnName+")");
					break;
				}
//				if(dataType.equalsIgnoreCase("nchar") ||dataType.equalsIgnoreCase("nvarchar2")){
//					columns.append(" "+columnName+ " \"trim(:"+columnName+")\")");
//					break;
//				}
				if(dataType.equalsIgnoreCase("rowid")){
					//rowid类型处理
					columns.append("\""+columnName+"\" FILLER)");
					break;
				}
				columns.append("\""+columnName+"\")");
			}else{
			
				if(dataType.equalsIgnoreCase("varchar2") || dataType.equalsIgnoreCase("varchar") 
						 ||dataType.equalsIgnoreCase("char")){
					//char类型处理
					columnName = "\"" +columnName+"\"" +" char("+length+")";
					columns.append(columnName+",");			
				}else{
					if(dataType.equalsIgnoreCase("date") || dataType.equalsIgnoreCase("datetime")
							|| dataType.equalsIgnoreCase("timestamp") || dataType.startsWith("TIMESTAMP")){
						//时间类型处理
						columns.append(columnName +" DATE \"YYYY-MM-DD HH24:MI:SS\" NULLIF("+columnName+"='NULL'), ");
						continue;
					}
					if(dataType.equalsIgnoreCase("blob")||dataType.equalsIgnoreCase("clob")
							||dataType.equalsIgnoreCase("long")||dataType.equalsIgnoreCase("NCLOB")){
						//blob类型处理
						columns.append(" \""+columnName +"\" char(1000000), ");
						continue;
					}	
//					if(dataType.equalsIgnoreCase("nchar") ||dataType.equalsIgnoreCase("nvarchar2")){
//						//char类型处理
//						columns.append(" "+columnName+ " \"trim(:"+columnName+")\",");
//						continue;
//					}	
					if(dataType.equalsIgnoreCase("rowid")){
						//rowid处理
						columns.append("\""+columnName+"\" FILLER,");
						continue;
					}
					columns.append("\""+columnName+"\",");
				}
			}
			
		}		
		String strLineSp = " \n";
		String fileSeparator = FileUtils.getFileSeparator("0x03");
		
		StringBuffer loadSb = new StringBuffer();
		loadSb.append("load data").append(strLineSp);
		loadSb.append("infile '"+ fileUrl+tableTask.getTableOwner()+"."+tableName+".del").append("'"+strLineSp);
		loadSb.append("replace into table "+ tableTask.getTargetTableOwner()+"."+tableName).append(strLineSp);
		loadSb.append("fields terminated by '"+fileSeparator).append("'"+strLineSp);
		loadSb.append("trailing nullcols").append(strLineSp);
		loadSb.append(columns).append(strLineSp);
		return loadSb;
	}
	private StringBuffer getMergeShell() {
		
		SourceTargetDef sourceTargetDef = DBUtils.getsourceTargeDefById(this.task.getSourceId());
		this.database = sourceTargetDef.getDatabaseName();
		String fileUrl = getExportFileUrl();
		fileUrl = fileUrl + "/"+this.database +"/" + tableTask.getTableOwner() +"/" +tableTask.getTableName() +"/";
		String strLineSp = " \n";
				
		StringBuffer mergeSb = new StringBuffer();
		mergeSb.append("#!/bin/sh").append(strLineSp);
		mergeSb.append(". ~/.bash_profile").append(strLineSp);
		mergeSb.append("cd "+fileUrl).append(strLineSp);
		mergeSb.append("cat *.enc >> "+tableName+".del").append(strLineSp);
		mergeSb.append("rm -rf *.enc ").append(strLineSp);
		
		return mergeSb;
	}
	
	 /**
	    * 执行分割任务
	    * @param args
	    */
	   public static boolean exec1(String args[]) {  

		   	   System.out.println("in exec1()");
		       Process process = null;  
		       List<String> processList = new ArrayList<String>(); 
		       //String execString = "source /home/Oracleinst1/sqllib/Oracleprofile";
		         
		    	   //Runtime.getRuntime().exec(execString);
		       try{
		    	   for(int i=0;i<args.length;i++){
				           process = Runtime.getRuntime().exec(args[i]);  
				           BufferedReader input = new BufferedReader(new InputStreamReader(process.getInputStream()));  
				           String line = "";  
				           while ((line = input.readLine()) != null) {  
				               processList.add(line);  
				           }  
				           input.close(); 
		    	   } 
		       }catch(Exception e){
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
	
	
	
	
	private boolean insertDb(String LOG_FILE_PATH,String interfaceUrl,String sourcePath,JavaClassReaderInterface[] clReader1 ,List<?> colNames1,String fileCharset){

    	
		// 3.脱敏执行
		// 获取所有的脱敏列
		MaskingInfo maskingInfo = null;
		Helper helper = new Helper();
		try {
				maskingInfo = helper.getRuleAssigns(LOG_FILE_PATH, interfaceUrl, tableTask.getTableId());
			if (!"0000".equals(maskingInfo.getRetCode())) {
				logger.error("获取算法异常RetMessage()=:"+maskingInfo.getRetMessage());
			//	Helper.insertTableErrorInf(task, tableTask, "", "", this.thread_sql, 0, maskingInfo.getRetMessage());
				return false;
			}
		} catch (IOException e) {
			e.printStackTrace();
			RetMsg retMsg = new RetMsg();
			retMsg.setRetCode("9972");
			retMsg.setRetMessage("获取算法信息异常:" + e.getMessage());
		//	super.updateTablePagingStatus(tablePaging_id, 3);
		//	Helper.insertTableErrorInf(task, tableTask, "", "", this.thread_sql, 0, "获取算法信息异常:" + e.getMessage());
			return false;
		}
		
		logger.info("获取算法完成！");
		 List<?> colNames = (List<?>) maskingInfo.getMaskCols();
		final JavaClassReaderInterface[] clReader = (JavaClassReaderInterface[]) maskingInfo.getClReaders();

		
    	String delFlag = ParamUtil.paramMap.get("RM_EXP_LOAD_FILE");
    	 String retMessage="";
    	//____________start________________________
    	
    	 Connection targetConn = getDbConnection(tableTask.getSourceId());
 		 	PreparedStatement target_pst = null;
 		 	
        	//获取预处理sql
    		String pretreatSql1 = null;
    		
    		List<String> no_header_column_cols1 = null;
    		 List<String> cols_12 = null;//去除虚拟列的list
    		
    		try {
    			no_header_column_cols1=getTargetColStr(targetConn,tableTask.getTableOwner(),"ORACLE",tableTask.getTableName());
    			
    		} catch (SQLException e) {
    			logger.error(tableTask.getTableName()+"线程"+"获取目标表列名错误!",e);
    			//task_logger.error(this.tableTask.getTableName()+"线程"+this.threadNum+"获取目标表列名错误!",e);
    			TableTask table=new TableTask();
    			table.setTableId(tableTask.getTableId());
    			table.setRetmessage(StringUtils.getRetMessage("获取目标表列名错误!"+e.getMessage(),100));
    			table.setStatus(5);//失败
    			TableTaskManager.updateTableTask(table);
    			Helper.insertTableErrorInf(task, tableTask,"", "", "", 0, "获取目标列名异常:"+e.getMessage());
    			return false;
    		}
    		final List<String> no_header_column_cols =no_header_column_cols1;
    		
    		try {
    			cols_12 = OracleHelper.removeLocalVirtualColumnsList("ORACLE", targetConn, no_header_column_cols, tableTask);
    		} catch (SQLException e) {
    			logger.error(tableTask.getTableName()+"线程"+"移除虚拟列失败!",e);
    			//task_logger.error(this.tableTask.getTableName()+"线程"+this.threadNum+"移除虚拟列失败!",e);
    			TableTask table=new TableTask();
    			table.setTableId(tableTask.getTableId());
    			table.setRetmessage(StringUtils.getRetMessage("移除虚拟列失败!"+e.getMessage(),100));
    			table.setStatus(5);//失败
    			TableTaskManager.updateTableTask(table);
    			Helper.insertTableErrorInf(task, tableTask,"", "", "", 0, "移除虚拟列异常:"+e.getMessage());
    			return false;
    		}
    		
    		final List<String> cols_1 = cols_12;//去除虚拟列的list
    		
    		pretreatSql1 = getPretreatSql1(tableTask.getTableOwner(), tableTask.getTableName(), cols_1);
    		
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
    			return false;
    		}
    		
    		Map<String,String> colsMap = null;
    		
    		
     		//2.获取目标表的所有列名及类型
    		try {
    			colsMap = OracleHelper.getColsMap(targetConn,tableTask.getTableOwner(), "ORACLE" ,tableTask.getTableName());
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
    			return false;
    		}
    	
        	logger.info(" run()");
        	
        	//_________________start_________________________
       
    		BufferedReader reader = null;
    		long totalCount = 0;//记录总数量
        		try {
        			// 脱敏
        			logger.info(">>fileCharset=:"+fileCharset);
        			 
        			if("WE8ISO8859P1".equals(fileCharset)) {
        				reader = new BufferedReader(new InputStreamReader(new FileInputStream(sourcePath), "iso8859-1"));
            		//	writer = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(sourcePath.replace(".mask", "")+".csv"), "iso8859-1"));
        			}else{
        				reader = new BufferedReader(new InputStreamReader(new FileInputStream(sourcePath), fileCharset));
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
    	 			
					/*{COMPANY=VARCHAR2, CHINESE_NAME=VARCHAR2, MOBILE=VARCHAR2, CREATE_TIME=DATE,
					 *  ADDRESS=VARCHAR2, CHINESE_ID=VARCHAR2, MAIL=VARCHAR2, NUM=VARCHAR2}*/
		            logger.info("columns====:"+getCols(columns));
    				////colsMap==:{COMPANY=VARCHAR2
		            logger.info("colsMap==:"+colsMap);
    				
    				logger.info("columns==:"+columns);
    				int logFlag=0;
        			
        			while (reader.ready()) {
        				// data_length++;
//        				if (pool.IS_POOL_STOP) {
//        					break;
//        				}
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
        					
        					/*maskLineBuffer.append((index > -1 ? 
        							clReader[index].encrypt(
        									
        									data
        							
        							) 
        							: lines[i]) +"\001");*/
        					
        					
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
       								  String tempLV = clReader[index].encrypt(lValue.toString());
       								  lValue = new BigDecimal(tempLV);
       							   }
       							   target_pst.setBigDecimal(colSetNum,lValue);
       						  }else if("BINARY_DOUBLE".equals(dataType)
       								   || "BINARY_FLOAT".equals(dataType)){
       							   BigDecimal lValue = TypeChange.stringToBigDecimal(data);
       							   if(index>=0){
       								  String tempLV = clReader[index].encrypt(lValue.toString());
       								  lValue = new BigDecimal(tempLV);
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
       						  if("BIGDECIMAL".equals(dataType) || "DECIMAL".equals(dataType)||"NUMBER".equals(dataType)
       								  || "BIT".equals(dataType) || "TINYINT".equals(dataType)
       	 							 || "NUMERIC".equals(dataType)){
       						  	  target_pst.setNull(colSetNum, Types.DECIMAL);
       						  }else if("INTEGER".equals(dataType)||"INT".equals(dataType)||"BIGINT".equals(dataType)){
       							  target_pst.setNull(colSetNum, Types.INTEGER);
       						  }else if("NUMERIC".equals(dataType)){
       							  target_pst.setNull(colSetNum, Types.NUMERIC);
       						  }else if("VARCHAR2".equals(dataType)||
       								  "NVARCHAR2".equals(dataType)||
       								  "VARGRAPHIC".equals(dataType) || "VARCHAR".equals(dataType)){
       							  target_pst.setNull(colSetNum,Types.VARCHAR);
       						  }else if(
       								"GRAPHIC".equals(dataType)||"VARCHAR2".equals(dataType)||"CHAR".equals(dataType)||"NCHAR".equals(dataType)||
   								  "NVARCHAR2".equals(dataType)||"CHARACTER".equals(dataType)
   								  || "VARGRAPHIC".equals(dataType) || "VARCHAR".equals(dataType)||"LONG".equals(dataType)
   								 || "LONGVARCHAR".equals(dataType) || "NVARCHAR".equals(dataType)
       						  ){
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
            
          /*  String name = "hello";
	        for (int i = 0; i < 10000000; i++) {
	            name += name;
	        }*/
            
            //super.u
            
	        logger.info("totalCount==:"+totalCount);
        	superupdateTableTaskCount(tableTask.getTableId(),totalCount);
        	
        //	updateTableRetMessage(tableTask.getTableId(),retMessage);
        	
        	return true;

	}
	
	
	
	private void execShell(final String shell) {
		Thread thread = new Thread(new Runnable() {
			@Override
			public void run() {
				try {
					Long start = System.currentTimeMillis();
					
					
					String[] shells = { "/bin/sh", "-c", shell };
					Process process = Runtime.getRuntime().exec(shells);
					StreamGobbler1 errorGobbler = new StreamGobbler1(tableTask, null, process.getErrorStream(),
							LogType1.ERROR);
					StreamGobbler1 outputGobbler = new StreamGobbler1(tableTask, fileQueue, process.getInputStream(),
							LogType1.OUTPUT);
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
	
	
	private void execLoadShell(final String shell) {
		Thread thread = new Thread(new Runnable() {
			@Override
			public void run() {
				try {
					Long start = System.currentTimeMillis();
					
					String exportToolPath = ParamUtil.getParamValue("ORACLE_EXPORTTOOL_PATH");
					
					String importShell = exportToolPath.replace("/bin/sqluldr2", "/bin/sqlldr");
					
					StringBuffer importBuffer = new StringBuffer("");
					importBuffer.append(importShell);
					
					///usr/lib/oracle/11.1/client64/bin/sqluldr2
					logger.info("执行导入shell==："+shell);
					String[] shells = { "/bin/sh", "-c", shell };
					
					
					///usr/lib/oracle/11.1/client64/bin/sqlldr  userid=yuw_test33/yuw_test33@172.16.1.201:1521/orcl    control='/home/jiaxing/oracle_ctl_yw/data.ctl'  log='/home/jiaxing/oracle_ctl_yw/log.log' skip=1  rows=5000   bindsize=5242880 readsize=10485760 
					Process process = Runtime.getRuntime().exec(shells);
					
					
					//StreamGobbler errorGobbler = new StreamGobbler(tableTask, null, process.getErrorStream(),LogType.ERROR);
					//StreamGobbler outputGobbler = new StreamGobbler(tableTask, fileQueue, process.getInputStream(),LogType.OUTPUT);
				//	errorGobbler.start();
				//	outputGobbler.start();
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


