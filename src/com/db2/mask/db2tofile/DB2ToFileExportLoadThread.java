package com.db2.mask.db2tofile;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import org.apache.log4j.Logger;

import com.core.mask.DbToDbThread;
import com.core.mask.TableTaskManager;
import com.core.utils.DBUtils;
import com.core.utils.StringEncrypter;
import com.core.utils.StringEncrypter.EncryptionException;
import com.db2.utils.Db2Broker;
import com.db2.utils.Db2Helper;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.PubMethod;

/**
 * @author 
 *  oracle本地脱敏线程
 */
public class DB2ToFileExportLoadThread extends DbToDbThread implements Runnable{
	Logger logger= Logger.getLogger(DB2ToFileExportLoadThread.class);
	
	private Task task;
	private TableTask tableTask;
	private String tableName;
	private String absolutePath;
	private boolean isMerge;
	private String genHeader;
	private String separator;
	private String fileSuffix;
	private String fileCharset;
	private String cols;
	private String realPath;
	
	private String database = "sample";
	private String version = null;
	private SourceTargetDef sot;
	
	public DB2ToFileExportLoadThread(Task task,TableTask tableTask,String tableName,String absolutePath,boolean isMerge,
		String genHeader,String separator,String fileSuffix,String fileCharset,String cols,String realPath,SourceTargetDef sot){
		this.task = task;
		this.tableTask = tableTask;
		this.tableName = tableName;
		this.absolutePath = absolutePath;
		this.isMerge = isMerge;
		this.genHeader = genHeader;
		this.separator = separator;
		this.fileSuffix = fileSuffix;
		this.fileCharset = fileCharset;
		this.cols = cols;
		this.realPath = realPath;
		this.sot = sot;
	}
	
	public Connection getDbConnection(String sourceTargetId) {
		Db2Broker ob=new Db2Broker();
		Connection conn=ob.getDb2ConnById(sourceTargetId);
		return conn;
	}
	
	public void run() {
		
		logger.info("DB2EXPORT["+tableName+"]线程,启动!");
		String tableId = this.tableTask.getTableId();
		int status = this.tableTask.getStatus();
		super.updateTableTaskStatusAndStartDateByTableID(tableId, 3);
		Connection srcConn = getDbConnection(this.tableTask.getSourceId());
		try {
			version = Db2Helper.getDB2Version(srcConn);
			logger.info("DB2EXPORT   ["+tableName+"]查询数据库 版本version is  ["+version+"]");
		} catch (Exception e) {
			logger.info("DB2EXPORT查询数据库  ["+tableName+"]版本失败！");
		}finally{
			if(srcConn!=null){
				
				try {
					srcConn.close();
				} catch (SQLException e) {
					e.printStackTrace();
				}
			}
		}
		boolean ok = false ;
		// 21导出完成，22导出失败，23拆分完成，24拆分失败，25脱敏完成，26脱敏失败，27合并完成，28合并失败，29load完成，30load失败
		//公司字典有变化21转为31导出完成，22转为32导出失败
		logger.info("DB2EXPORT["+tableName+"]begin 当前状态： "+ status);
		//1.export导出文件
		if(2==status || 32==status){
			try {
				ok = exportDB();
			} catch (Exception e) {
				logger.info("DB2EXPORT["+tableName+"]导出文件失败！");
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
				logger.info("DB2EXPORT["+tableName+"]导出文件成功！");
			}else{//导出失败
				TableTaskManager.updateTableTaskStatus(tableId, 32);
				super.updateTaleHis(tableTask, task);
				status = 32;
				logger.info("DB2EXPORT["+tableName+"]导出文件失败！");
				return ;
			}
		}
		logger.info("DB2EXPORT["+tableName+"]after export 当前状态： "+ status);
		
		//2.split文件
		if(!isMerge && (31 == status || 24 == status)){
			
			try {
				ok = split();
			} catch (Exception e) {
				logger.info("DB2EXPORT["+tableName+"]拆分文件失败！");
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
				logger.info("DB2EXPORT["+tableName+"]拆分文件成功！");
			}else{//split失败
				TableTaskManager.updateTableTaskStatus(tableId, 24);
				status = 24;
				super.updateTaleHis(tableTask, task);
				logger.info("DB2EXPORT["+tableName+"]拆分文件失败！");
				return ;
			}
		}
		logger.info("DB2EXPORT["+tableName+"]after split 当前状态： "+ status);
		
		//3.文件脱敏
		if(23 == status || 26 == status || 31==status){
			if(!isMerge){//不合并文件
				try {
					//删除临时文件
					String file = getExportFileUrl()+this.tableTask.getTableName()+this.fileSuffix+".tmp";
					File fileTmp = new File(file);
					if(fileTmp.exists()){
						fileTmp.delete();
					}
				} catch (Exception e) {
					logger.info("DB2EXPORT["+tableName+"]文件脱敏失败！");
					e.printStackTrace();
					TableTaskManager.updateTableTaskStatus(tableId, 26);
					status = 26;
					super.updateTaleHis(tableTask, task);
					return ;
				}
			}
			ok = mask();
			if(ok){//脱敏完成
				TableTaskManager.updateTableTaskStatus(tableId, 25);
				super.updateTaleHis(tableTask, task);
				status = 25;
				logger.info("DB2EXPORT["+tableName+"]文件脱敏成功！");
			}else{//脱敏失败
				TableTaskManager.updateTableTaskStatus(tableId, 26);
				status = 26;
				super.updateTaleHis(tableTask, task);
				logger.info("DB2EXPORT["+tableName+"]文件脱敏失败！");
				return ;
			}
		}
		logger.info("DB2EXPORT["+tableName+"]after mask 当前状态： "+ status);
		
		//4.结束更新任务状态
		//TableTaskManager.updateTableTaskStatus(tableId, 4);
		//源条数
		srcConn = getDbConnection(this.tableTask.getSourceId());
		long sourceCount;
		try {
			sourceCount = Db2Helper.getSourceCount("N", tableTask.getTableOwner(), tableTask.getTableName(), srcConn);
		} catch (SQLException e) {
			logger.info("DB2EXPORT查询原表  ["+tableName+"]总记录数失败！");
			sourceCount = 0;
		}finally{
			if(srcConn!=null){
				try {
					srcConn.close();
				} catch (SQLException e) {
					e.printStackTrace();
				}
			}
		}
		TableTask table = new TableTask();
		table.setTableId(tableId);
		table.setEndDate(new Date());  
		table.setStatus(4);
		table.setTargetCount(sourceCount);
		table.setMaskWay("11");
		TableTaskManager.updateTableTask(table);
		super.updateTaleHis(table, task);
		logger.info("DB2EXPORT["+tableName+"]线程,结束!");

	}

	private boolean mask() {
		
		logger.info("in mask==="+tableTask.getTableName());
		try {
			String fileUrl = getExportFileUrl();
			logger.info("fileUrl==="+fileUrl);
			File file=new File(fileUrl);
			List<String> fs = new ArrayList<String>();
			for(File f: file.listFiles()){
				if(f.getCanonicalPath().contains(tableTask.getTableName()) && f.isFile() && 
						!f.getCanonicalPath().contains(fileSuffix+".header") && !f.getCanonicalPath().contains(".sql"))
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
				
				DB2ExpFileToFileThread thread = new DB2ExpFileToFileThread(i,
						fileUrl,fl[i],this.cols,this.task,
						rulesPath,interfaceUrl,table_id,tableTask,latch,
						fileCharset,fileSuffix,separator,absolutePath,isMerge,genHeader
				);
				
				//this.maskingPool.addExecuteTask(thread);
				fixedThreadPool.execute(thread);
				logger.info("文件:"+tableTask.getTableOwner()+"."+ tableTask.getTableName()+"脱敏线程"+i+"加入线程池..");
			}
			
			 fixedThreadPool.shutdown(); 
			 latch.await();
		} catch (Exception e) {
			e.printStackTrace();
			return false;
		} 
	 	   
	
		return true;
		
	}

	private boolean split() {

		String shellUrl = getShellUrl();
		String fileUrl = getExportFileUrl();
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
	     		(fileUrl + "/" + tableName+this.fileSuffix+".tmp")+
	     		" "+splitFileNumber+" "+tableName+" "+fileUrl};
	     
	   	logger.info( "执行分割命令:"+str[0]);
	     
	   //	3拆分完成，4拆分失败
	    if(exec(str)){
	    	return true;
	    }else{
	    	return false;
	    }	
		
	}

	private boolean exportDB() {
//		db2 connect to eximdb user db2inst1 using  'db2@#$p;'
//		db2 "export to SEC_USER_INFO.del of del modified by coldel0x03 select * from EXIMUSER.SEC_USER_INFO"
//		touch SEC_USER_INFO.EOK
//		db2 "connect reset"
		logger.info( "============in exportDB()============================");
		StringBuffer expShell = getExpShell();
		logger.info( ">>>>expShell===" + expShell);
		String fi = getShellUrl() + tableTask.getTableName() +"_exp.sh" ;
		logger.info( ">>>>expShell file name===" + fi);
		writeFile(expShell, fi);
		
		String[] str=new String[]{"sh "+fi+" 1" };
	     
	   	logger.info( "执行导出命令:"+str[0]);
	   	
	   	String fileUrl = getExportFileUrl();
	   	String fileName = tableTask.getTableName() +this.fileSuffix+".tmp";
	   	fileName = fileUrl + fileName ;
	   	logger.info( "导出文件位置:" + fileName);
	   	File file=new File(fileName);
	    if(exec(str) && file.exists()){
	    	return true;
	    }else{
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
	 * @param isMerge 是否合并
	 * @return
	 */
	private String getExportFileUrl(){
		String path = null;
		if(this.isMerge){
			path = tableTask.getTargetTableOwner()+File.separator+tableTask.getTableOwner() +File.separator;
			return path;
		}else{
			path = tableTask.getTargetTableOwner()+File.separator+tableTask.getTableOwner()+ File.separator+tableTask.getTableName() + File.separator;
			return path;
		}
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
	
	
	
	/**
	 * 生成导出脚本
	 * @return
	 */
	private StringBuffer getExpShell() {
		String tableName = tableTask.getTableName() ;
		String sourceId = this.task.getSourceId();
		SourceTargetDef sourceTargetDef = DBUtils.getsourceTargeDefById(sourceId);
		String db2_environment_path = ParamUtil.paramMap.get("db2_client_name");
		String user = "db2inst1";
		String pwd = "123456";
		user = sourceTargetDef.getDatabaseUser();
		this.database = sourceTargetDef.getDatabaseName();
		String srcPasswd = "";
		StringEncrypter encrDecr = null;
		try {
			 encrDecr = new StringEncrypter("DESede");
			 srcPasswd = sourceTargetDef.getDatabasePassword();
			 pwd = encrDecr.decrypt(srcPasswd);
		} catch (EncryptionException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
		
		String fileUrl = getExportFileUrl();
		File dirFile=new File(fileUrl);
		if(!dirFile.isDirectory()){
			dirFile.mkdirs();
		}
		
		String codepage = "";
		if("UTF-8".equalsIgnoreCase(this.fileCharset)){
			codepage = "codepage=1208";
		}else if("GBK".equalsIgnoreCase(this.fileCharset)){
			codepage = "codepage=1386";
		}
		logger.info("====codepage====" +codepage);
		if(PubMethod.isEmpty(codepage)){
			codepage = "";
		}
		
		//=========分隔符=========
		
//		String codedel = "coldel0x03";
//		if(version!=null && version.contains("v8")){
//			codedel = "";
//		}
		
		//=================
		
		String strLineSp = " \n";
		StringBuffer sb = new StringBuffer();
		sb.append("#!/bin/sh").append(strLineSp);
		//sb.append(". ~/.bash_profile").append(strLineSp);
		sb.append("source "+db2_environment_path).append(strLineSp);
		sb.append("cd "+fileUrl).append(strLineSp);
		//sb.append("rm -rf ").append(fileUrl).append("*").append(strLineSp);
		//sb.append("su - db2inst1").append(strLineSp);
		sb.append("db2 connect to "+this.database+" user "+user+" using  '"+pwd+"'").append(strLineSp);
		String temp = "";
		//判断表名是否小写
		if(!tableName.toUpperCase().equals(tableName)){
			sb.append("db2 'drop alias "+"alias_"+tableName+"'").append(strLineSp);
			sb.append("db2 'create alias alias_"+tableName+" for TABLE "+tableTask.getTableOwner()+".\""+tableName+"\"'").append(strLineSp);
			temp = "alias_"+tableName;
		}else{
			temp = tableTask.getTableOwner()+"."+tableName; 
		}
		sb.append("db2 \"export to "+fileUrl +tableName+fileSuffix+".tmp of del modified by "+codepage+" coldel"+sot.getFileSeparator()+" select T.*,'#HRhr#' from "+temp+" T \"").append(strLineSp);
		//sb.append("touch "+fileUrl+tableName+".EOK").append(strLineSp);
		sb.append("db2 \"connect reset \"").append(strLineSp);
		return sb;
	}
	
	 /**
	    * 执行导出任务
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
		       try {  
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
	   
}
