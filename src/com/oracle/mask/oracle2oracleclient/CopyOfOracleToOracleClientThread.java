package com.oracle.mask.oracle2oracleclient;


import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.FileWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import javax.swing.table.TableColumn;

import org.apache.log4j.Logger;
import org.springframework.jdbc.core.ParameterMapper;

import com.core.mask.DbToDbThread;
import com.core.mask.TableTaskManager;
import com.core.mask.TaskManager;
import com.core.pool.ThreadPool;
import com.core.utils.DBUtils;
import com.core.utils.FileUtils;
import com.core.utils.StringEncrypter;
import com.core.utils.StringEncrypter.EncryptionException;
import com.db2.utils.Db2Broker;
import com.db2.utils.Db2Helper;
import com.file.mask.OracleExpFileToFileThread;
import com.file.mask.ZxExpFileToFileThread;
import com.oracle.utils.OracleBroker;
import com.oracle.utils.OracleHelper;
import com.zhhr.dao.SourceTargetDefMapper;
import com.zhhr.dao.TableColumnsTaskMapper;
import com.zhhr.dao.TablePagingMapper;
import com.zhhr.dao.TableTaskMapper;
import com.zhhr.dao.TaskMapper;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.TableColumnsTask;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.PubMethod;
import com.zhhr.util.SpringUtil;

/**
 * @author 
 *  oracleExpLoad
 */
@SuppressWarnings("unchecked")
public class CopyOfOracleToOracleClientThread extends DbToDbThread implements Runnable{
	Logger logger= Logger.getLogger(CopyOfOracleToOracleClientThread.class);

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
	
	
	public CopyOfOracleToOracleClientThread(Task task,String tableName,
							TableTask tableTask,String cols,String realPath,ThreadPool maskingPool){
		this.task=task;
		this.tableName=tableName;
		this.tableTask = tableTask;
		this.cols = cols ;
		this.realPath=realPath;
		this.maskingPool = maskingPool;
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
		this.tableTask.setStartDate(new Date());
		this.tableTask.setEndDate(null);
		TableTaskManager.updateTableTask(tableTask);
		
		int status = this.tableTask.getStatus();
		//TableTaskManager.updateTableTaskStatus(tableId, 3);//执行中
		
		Connection srcConn = getDbConnection(this.tableTask.getSourceId());

		boolean ok = false ;
		// 21导出完成，22导出失败，23拆分完成，24拆分失败，25脱敏完成，26脱敏失败，27合并完成，28合并失败，29load完成，30load失败
		//公司字典有变化21转为31导出完成，22转为32导出失败
		logger.info("OracleEXPORT["+tableName+"]begin 当前状态： "+ status);
		//1.export导出文件
		if(2==status || 32==status){
			try {
				ok = exportDB();
			} catch (Exception e) {
				logger.info("OracleEXPORT["+tableName+"]导出文件失败！");
				e.printStackTrace();
				TableTaskManager.updateTableTaskStatus(tableId, 32);
				super.updateTaleHis(tableTask, task);
				status = 32;
				return ;
			}
			if(ok){//导出完成
				TableTaskManager.updateTableTaskStatus(tableId, 31);
				super.updateTaleHis(tableTask, task);
				status = 31;
				logger.info("OracleEXPORT["+tableName+"]导出文件成功！");
			}else{//导出失败
				TableTaskManager.updateTableTaskStatus(tableId, 32);
				super.updateTaleHis(tableTask, task);
				status = 32;
				logger.info("OracleEXPORT["+tableName+"]导出文件失败！");
				return ;
			}
		}
		logger.info("OracleEXPORT["+tableName+"]after export 当前状态： "+ status);
		
		//2.split文件
	/*	if(31 == status || 24 == status){
			
			try {
				ok = split();
			} catch (Exception e) {
				logger.info("OracleEXPORT["+tableName+"]拆分文件失败！");
				e.printStackTrace();
				TableTaskManager.updateTableTaskStatus(tableId, 24);
				super.updateTaleHis(tableTask, task);
				status = 24;
				return ;
			}
			if(ok){//split完成
				TableTaskManager.updateTableTaskStatus(tableId, 23);
				status = 23;
				super.updateTaleHis(tableTask, task);
				logger.info("OracleEXPORT["+tableName+"]拆分文件成功！");
			}else{//split失败
				TableTaskManager.updateTableTaskStatus(tableId, 24);
				status = 24;
				super.updateTaleHis(tableTask, task);
				logger.info("OracleEXPORT["+tableName+"]拆分文件失败！");
				return ;
			}
		}
		logger.info("OracleEXPORT["+tableName+"]after split 当前状态： "+ status);
		*/
		//3.文件脱敏
		if(31 == status){
			
			try {
				ok = mask();
			} catch (Exception e) {
				logger.info("OracleEXPORT["+tableName+"]文件脱敏失败！");
				e.printStackTrace();
				TableTaskManager.updateTableTaskStatus(tableId, 26);
				status = 26;
				super.updateTaleHis(tableTask, task);
				return ;
			}
			if(ok){//脱敏完成
				TableTaskManager.updateTableTaskStatus(tableId, 25);
				super.updateTaleHis(tableTask, task);
				status = 25;
				logger.info("OracleEXPORT["+tableName+"]文件脱敏成功！");
			}else{//脱敏失败
				TableTaskManager.updateTableTaskStatus(tableId, 26);
				status = 26;
				super.updateTaleHis(tableTask, task);
				logger.info("OracleEXPORT["+tableName+"]文件脱敏失败！");
				return ;
			}
		}
		logger.info("OracleEXPORT["+tableName+"]after mask 当前状态： "+ status);
		//4.合并文件
		if(25 ==status || 28==status){
			
			try {
				ok = merge();
			} catch (Exception e) {
				logger.info("OracleEXPORT["+tableName+"]文件合并失败！");
				e.printStackTrace();
				TableTaskManager.updateTableTaskStatus(tableId, 28);
				super.updateTaleHis(tableTask, task);
				status = 28;
				return ;
			}
			if(ok){//合并完成
				TableTaskManager.updateTableTaskStatus(tableId, 27);
				super.updateTaleHis(tableTask, task);
				status = 27;
				logger.info("OracleEXPORT["+tableName+"]文件合并成功！");
			}else{//合并失败
				TableTaskManager.updateTableTaskStatus(tableId, 28);
				status = 28;
				super.updateTaleHis(tableTask, task);
				logger.info("OracleEXPORT["+tableName+"]文件合并失败！");
				return ;
			}
		}
		
		logger.info("OracleEXPORT["+tableName+"]after merge 当前状态： "+ status);
		
		//5.load文件到库表
		if(27==status || 30==status){
			
			try {
				ok = load();
			} catch (Exception e) {
				logger.info("OracleEXPORT["+tableName+"]load文件失败！");
				e.printStackTrace();
				TableTaskManager.updateTableTaskStatus(tableId, 30);
				super.updateTaleHis(tableTask, task);
				status = 30;
				return ;
			}
			if(ok){//load完成
				TableTaskManager.updateTableTaskStatus(tableId, 29);
				super.updateTaleHis(tableTask, task);
				status = 29;
				logger.info("OracleEXPORT["+tableName+"]load文件成功！");
			}else{//load失败
				TableTaskManager.updateTableTaskStatus(tableId, 30);
				status = 30;
				super.updateTaleHis(tableTask, task);
				logger.info("OracleEXPORT["+tableName+"]load文件失败！");
				return ;
			}
		}
		
		//6.结束更新任务状态
		
		//TableTaskManager.updateTableTaskStatus(tableId, 4);
		//源条数
		srcConn = getDbConnection(this.tableTask.getSourceId());
		long sourceCount;
		try {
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
		table.setStatus(4);
		table.setTargetCount(sourceCount);
		table.setMaskWay("6");
		TableTaskManager.updateTableTask(table);
		super.updateTaleHis(table, task);
		
		try {//load 结束，删除脱敏文件
			String delFlag = ParamUtil.paramMap.get("RM_EXP_LOAD_FILE");
			if("Y".equalsIgnoreCase(delFlag) && sourceCount == tableTask.getSourceCount()){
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

	
	
	private boolean load() {
		String isCreate = ParamUtil.paramMap.get("ORACLE_SHELL_ISCREATE");
		String fi = getShellUrl() + tableTask.getTargetTableOwner()+"."+tableTask.getTableName() +"_sqlldr.ctl" ;
		//fi="D:\\1734\\TEST.YANGJIG_sqlldr.ctl";
		File filename = new File(fi);
		InputStreamReader reader=null;
		try {
			reader = new InputStreamReader(  
			        new FileInputStream(filename));

			 BufferedReader br = new BufferedReader(reader); 
			 String line ="";
			 
			 List list = new ArrayList();
			 while ((line = br.readLine())!=null) {
				 list.add(line);
	         }  
			 File writename = new File(getShellUrl() + tableTask.getTargetTableOwner()+"."+tableTask.getTableName() +"_sqlldr.ctl" );
			 //File writename = new File("D:\\1734\\TEST.YANGJIG_sqlldr.ctl");
			 BufferedWriter out = new BufferedWriter(new FileWriter(writename));
			 //特殊处理load脚本
			 for(int i=0;i<list.size();i++){
				 line = (String) list.get(i);
				 if(i==list.size()-3){
					 line = line.replace(",", "");
				 }
				 line = line.replace(tableTask.getTableName()+".spl_%b.txt", tableTask.getTableOwner()+"."+tableTask.getTableName()+".del");
				 line = line.replace("\"'#HRHR#'\" CHAR(12) NULLIF \"'#HRHR#'\"=BLANKS", "");	
				 line = line.replace("INSERT INTO","replace into");
				//处理blob clob
				 if(i<list.size()-3){
					 String nextLine = (String) list.get(i+1);
					 //blob clob 包涵TERMINATED BY EOF且LOBFILE跳过本行
					 if(nextLine.contains("TERMINATED BY EOF") && nextLine.contains("LOBFILE")){
						 continue;
					 }
				 }
				 if(line.contains("TERMINATED BY EOF") && line.contains("LOBFILE")){
					 String lineArr[] = line.split("\"");
					 if(i==list.size()-3){
						 line = "  \""+lineArr[1]+"\"" +" CHAR(327670)"; 
					 }else{
						 line = "  \""+lineArr[1]+"\"" +" CHAR(327670),"; 
					 }
				 }
				 
				 if(line.contains("replace into TABLE")){
					 String lineArr[] = line.split("\\.");
					 line = lineArr[0] +".\""+lineArr[1]+"\"";
				 }
				 out.write(line+"\n");				 
			 }
             out.close();	 
			 

		} catch (Exception e1) {
			// TODO Auto-generated catch block
			e1.printStackTrace();
		}		 
		logger.info("========loadShell file name=====" + fi);		
		if("Y".equalsIgnoreCase(isCreate)){//是否重新生成脚本		
			//StringBuffer loadShell = getLoadShell();
			//logger.info("========loadShell=====" + loadShell);
			//writeFile(loadShell, fi);
		}
	   	TaskMapper taskMapper = (TaskMapper) SpringUtil.getBean("taskMapper");
	   	Task task = taskMapper.selectByPrimaryKey(tableTask.getTaskId());
	   	SourceTargetDefMapper sourceTargetMapper = (SourceTargetDefMapper) SpringUtil.getBean("sourceTargetDefMapper");
	   	SourceTargetDef targetDef = sourceTargetMapper.selectByPrimaryKey(task.getTargetId());
	   	StringEncrypter encrDecr =null;
	   	String pwd =null;
	   	try{
	   		encrDecr = new StringEncrypter("DESede");
	   		pwd = encrDecr.decrypt(targetDef.getDatabasePassword());
	   	}catch(Exception e){
	   		logger.error("解密密码失败!");
	   	}
		String cmd ="sqlldr "+targetDef.getDatabaseUser()+"/"+pwd+"@"
				+targetDef.getIpAddress()+":"+targetDef.getPortNumber()+"/"+targetDef.getDatabaseName()+" control="+fi;
		//cmd += " direct=true parallel=true"; 
		cmd += " log="+getShellUrl()+tableTask.getTableName()+".log ";
		logger.info("导入执行命令:"+cmd);
	    String [] str = new String[]{cmd};
	    if(exec(str)){
	    	return true;
	    }else{
	    	return false;
	    }	
		
	}

	private boolean merge() {
		StringBuffer mergeShell = getMergeShell();
		logger.info("========mergeShell=====" + mergeShell);
		String fi = getShellUrl() + tableTask.getTableName() +"_merge.sh" ;
		logger.info("========mergeShell file name=====" + fi);
		String isCreate = ParamUtil.paramMap.get("ORACLE_SHELL_ISCREATE");//是否重新执行脚本
		if("Y".equalsIgnoreCase(isCreate)){
			writeFile(mergeShell, fi);
		}
		String[] str=new String[]{"sh "+fi+" 1" };
	     
	   	logger.info( "执行合并命令:"+str[0]);
	     
	    if(exec(str)){
	    	return true;
	    }else{
	    	return false;
	    }	
		
	}

	private boolean mask() {
		
		logger.info("in mask==="+tableTask.getTableName());
		try {
			String fileUrl = getExportFileUrl();
			SourceTargetDef sourceTargetDef = DBUtils.getsourceTargeDefById(this.task.getSourceId());
			this.database = sourceTargetDef.getDatabaseName();
			fileUrl = fileUrl + "/"+this.database +"/" + tableTask.getTableOwner() +"/" +tableTask.getTableName() +"/";
			logger.info("fileUrl==="+fileUrl);
			File file=new File(fileUrl);
			
			List<String> fs = new ArrayList<String>();
			for(File f: file.listFiles()){
				if(f.isFile()&&f.getName().indexOf(".txt")>0)
					try {
						fs.add(f.getCanonicalPath()) ;
					} catch (IOException e) {
						// TODO Auto-generated catch block
						e.printStackTrace();
					}
			}
			String[] fl = new String[fs.size()];
			for(int i = 0; i<fs.size(); i++){
				fl[i] = fs.get(i);
			}
			
			logger.info("文件:"+tableTask.getTableOwner()+"."+ tableTask.getTableName()+"共有["+fl.length+"]个文件");
			if(fl.length==0){
				return false;
			}
			String table_id = this.tableTask.getTableId();
			String rulesPath =  ParamUtil.paramMap.get("LOG_FILE_PATH");;// 算法目录
			String interfaceUrl = this.realPath+"/WEB-INF/classes/beans/";//算法接口路径
			
			CountDownLatch latch = new CountDownLatch(fl.length);
			ExecutorService fixedThreadPool = Executors.newFixedThreadPool(10); 
			for(int i=0;i<fl.length;i++){
				
				OracleExpFileToFileThread thread = new OracleExpFileToFileThread(i,
						fileUrl,fl[i],this.cols,	this.task,
						rulesPath,interfaceUrl,table_id,tableTask,version,latch
				);
				
//				this.maskingPool.addExecuteTask(thread);
				fixedThreadPool.execute(thread);
				logger.info("文件:"+tableTask.getTableOwner()+"."+ tableTask.getTableName()+"脱敏线程"+i+"加入线程池..");
			}
			
			 fixedThreadPool.shutdown(); 
			 latch.await();
//			   while (true) {
//			          if (fixedThreadPool.isTerminated()) {  
//			             logger.info("文件:"+tableTask.getTableOwner()+"."+ tableTask.getTableName()+"线程池中所有线程全部结束！！！");
//			            break;  
//			          }  
//			          try {
//						Thread.sleep(2000);
//					} catch (InterruptedException e) {
//						e.printStackTrace();
//					}  
//			        }
		} catch (Exception e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
			return false;
		} 
	 	   
	
		return true;
		
	}

	private boolean split() {

		String shellUrl = getShellUrl();
		String fileUrl = getExportFileUrl();
		SourceTargetDef sourceTargetDef = DBUtils.getsourceTargeDefById(this.task.getSourceId());
		this.database = sourceTargetDef.getDatabaseName();
		fileUrl = fileUrl + "/"+this.database +"/" + tableTask.getTableOwner() +"/" +tableTask.getTableName() +"/";
		
		logger.info("==============shellUrl============"+shellUrl);
		logger.info("==============fileUrl============"+fileUrl);
		int splitFileNumber = 100000;
		String splitNum = ParamUtil.paramMap.get("EXP_FILE_SPLIT_NUM");
		if(null!=splitNum){
			splitFileNumber = Integer.parseInt(splitNum);
		}
		
		
		// 获取表名
		String tableName =  tableTask.getTableName() ;
	   	String[] str=new String[]{"sh "+shellUrl+"/split.sh " +
	     		(fileUrl + "/" + tableName+".txt")+
	     		" "+splitFileNumber+" "+tableName+".spl "+fileUrl};
	     
	     
	   	logger.info( "执行分割命令:"+str[0]);
	     
	   //	3拆分完成，4拆分失败
	    if(exec(str)){
	    	return true;
	    }else{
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
}
