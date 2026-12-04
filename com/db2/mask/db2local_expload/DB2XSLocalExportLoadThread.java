package com.db2.mask.db2local_expload;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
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

import org.apache.log4j.Logger;

import com.core.mask.DbToDbThread;
import com.core.mask.TableTaskManager;
import com.core.pool.ThreadPool;
import com.core.utils.DBUtils;
import com.core.utils.DbHelper;
import com.core.utils.StringEncrypter;
import com.core.utils.StringEncrypter.EncryptionException;
import com.db2.utils.Db2Broker;
import com.db2.utils.Db2Helper;
import com.file.mask.ZxExpFileToFileThread;
import com.zhhr.dao.TablePagingMapper;
import com.zhhr.dao.TableTaskMapper;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.PubMethod;
import com.zhhr.util.SpringUtil;

/**
 * @author 
 *  萧山银行定制 DB2本地脱敏线程
 */
@SuppressWarnings("unchecked")
public class DB2XSLocalExportLoadThread extends DbToDbThread implements Runnable{
	Logger logger= Logger.getLogger(DB2XSLocalExportLoadThread.class);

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
	
	
	public DB2XSLocalExportLoadThread(Task task,String tableName,
							TableTask tableTask,String cols,String realPath,ThreadPool maskingPool){
		this.task=task;
		this.tableName=tableName;
		this.tableTask = tableTask;
		this.cols = cols ;
		this.realPath=realPath;
		this.maskingPool = maskingPool;
	}
	
	public Connection getDbConnection(String sourceTargetId) {
		Db2Broker ob=new Db2Broker();
		Connection conn=ob.getDb2ConnById(sourceTargetId);
		return conn;
	}
	
	@SuppressWarnings("unused")
	public void run() {

		logger.info("DB2EXPORT["+tableName+"]线程,启动!");
		String tableId = this.tableTask.getTableId();
		
		int status = this.tableTask.getStatus();
		//TableTaskManager.updateTableTaskStatus(tableId, 3);//执行中
		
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
		if(2==status || 32==status){//2预处理完成  32EXPORT导出失败
			try {
				ok = exportDB();
			} catch (Exception e) {
				logger.info("DB2EXPORT["+tableName+"]导出文件失败！");
				e.printStackTrace();
				TableTaskManager.updateTableTaskStatus(tableId, 32);//32EXPORT导出失败
				super.updateTaleHis(tableTask, task);
				status = 32;
				return ;
			}
			if(ok){//导出完成
				TableTaskManager.updateTableTaskStatus(tableId, 31);//31EXPORT导出完成
				super.updateTaleHis(tableTask, task);
				status = 31;
				logger.info("DB2EXPORT["+tableName+"]导出文件成功！");
			}else{//导出失败
				TableTaskManager.updateTableTaskStatus(tableId, 32);//32EXPORT导出失败
				super.updateTaleHis(tableTask, task);
				status = 32;
				logger.info("DB2EXPORT["+tableName+"]导出文件失败！");
				return ;
			}
		}
		logger.info("DB2EXPORT["+tableName+"]after export 当前状态： "+ status);
		
		//2.split文件
		if(31 == status || 24 == status){//24拆分失败;31EXPORT导出完成
			
			try {
				ok = split();
			} catch (Exception e) {
				logger.info("DB2EXPORT["+tableName+"]拆分文件失败！");
				e.printStackTrace();
				TableTaskManager.updateTableTaskStatus(tableId, 24);//24拆分失败
				super.updateTaleHis(tableTask, task);
				status = 24;
				return ;
			}
			if(ok){//split完成
				TableTaskManager.updateTableTaskStatus(tableId, 23);//23拆分完成
				status = 23;
				super.updateTaleHis(tableTask, task);
				logger.info("DB2EXPORT["+tableName+"]拆分文件成功！");
			}else{//split失败
				TableTaskManager.updateTableTaskStatus(tableId, 24);//24拆分失败
				status = 24;
				super.updateTaleHis(tableTask, task);
				logger.info("DB2EXPORT["+tableName+"]拆分文件失败！");
				return ;
			}
		}
		logger.info("DB2EXPORT["+tableName+"]after split 当前状态： "+ status);
		
		//3.文件脱敏
		if(23 == status || 26 == status){//23拆分完成;26LOAD文件脱敏失败;
			
			try {
				ok = mask();
			} catch (Exception e) {
				logger.info("DB2EXPORT["+tableName+"]文件脱敏失败！");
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
		//4.合并文件
		if(25 ==status || 28==status){//25LOAD文件脱敏脱敏完成 ; 28合并失败;
			
			try {
				ok = merge();
			} catch (Exception e) {
				logger.info("DB2EXPORT["+tableName+"]文件合并失败！");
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
				logger.info("DB2EXPORT["+tableName+"]文件合并成功！");
			}else{//合并失败
				TableTaskManager.updateTableTaskStatus(tableId, 28);
				status = 28;
				super.updateTaleHis(tableTask, task);
				logger.info("DB2EXPORT["+tableName+"]文件合并失败！");
				return ;
			}
		}
		
		logger.info("DB2EXPORT["+tableName+"]after merge 当前状态： "+ status);
		
		
		String retMessage = "";
		
		//5.load文件到库表
		if(27==status || 30==status){//27合并完成;30load失败;
			
			try {
				ok = load();
			} catch (Exception e) {
				logger.info("DB2EXPORT["+tableName+"]load文件失败！");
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
				logger.info("DB2EXPORT["+tableName+"]load文件成功！");
			}else{//load失败
				TableTaskManager.updateTableTaskStatus(tableId, 30);
				super.updateTaleHis(tableTask, task);
				logger.info("DB2EXPORT["+tableName+"]load文件失败！");
			
				
				ok = source_load();
				
				if(ok){
					retMessage = "脱敏失败,源数据已还原!";
				}else{
					retMessage = "exp_load数据异常!请还原备份数据换其他脱敏方式执行!";
				}
				
				status = 30;
				
				//return ;
			}
		}
		
		//6.结束更新任务状态
		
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
					// TODO Auto-generated catch block
					e.printStackTrace();
				}
			}
		}
		TableTask table = new TableTask();
		table.setTableId(tableId);
		table.setEndDate(new Date());  
		
		if(status==29){
			table.setStatus(4);	
		}
		
		table.setTargetCount(sourceCount);
		table.setMaskWay("11");
		table.setRetmessage(retMessage);
		TableTaskManager.updateTableTask(table);
		super.updateTaleHis(table, task);
		
		try {//load 结束，删除脱敏文件
			String delFlag = ParamUtil.paramMap.get("RM_EXP_LOAD_FILE");
			
			logger.info("["+tableName+"]>>sourceCount=:"+sourceCount+"|| tableTask.getSourceCount()==:"+ tableTask.getSourceCount());
			if(sourceCount != tableTask.getSourceCount()){
		    	table.setRetmessage("exp_load数据异常!请还原备份数据更换其他脱敏方式执行!");
		    	
		    	TableTaskManager.updateTableTask(table);
		    }
			if("Y".equalsIgnoreCase(delFlag)){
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
		logger.info("DB2EXPORT["+tableName+"]线程,结束!");

	}

	
	
	private boolean load() {
		StringBuffer loadShell = getLoadShell();
		//logger.info("========loadShell=====" + loadShell);
		String fi = getShellUrl() + tableTask.getTableName() +"_load.sh" ;
		logger.info("========loadShell file name=====" + fi);
		writeFile(loadShell, fi);
		
		String[] str=new String[]{"sh "+fi+" 1" };
	     
	   	logger.info( "执行load命令:"+str[0]);
	   	
	   	List<String> result = list_exec(str);
	   	
	   	if(null == result){
	   		return false;
	   	}else{
	   		/*
	   		 主键唯一约束,行数不一致   10条只进了6条
			Number of rows read       = 10    读取
			Number of rows skipped    = 0       跳过
			Number of rows loaded     = 8       装载
			Number of rows rejected   = 2       拒绝
			Number of rows deleted    = 2       删除
			Number of rows committed  = 10     提交
	   		*/
	   		
	   		return Db2Helper.loadResult(result);
	   		
	   		
	   	}
	     
	  /*  if(exec(str)){
	    	return true;
	    }else{
	    	return false;
	    }	*/
		
	}
	
	
	
	private boolean source_load() {
		StringBuffer loadShell = getLoadSourceShell();
		//logger.info("========loadShell=====" + loadShell);
		String fi = getShellUrl() + tableTask.getTableName() +"_source_load.sh" ;
		logger.info("========loadShell file name=====" + fi);
		writeFile(loadShell, fi);
		
		String[] str=new String[]{"sh "+fi+" 1" };
	     
	   	logger.info( "脱敏失败源数据执行load命令:"+str[0]);
	   	
	   	List<String> result = list_exec(str);
	   	
	   	if(null == result){
	   		return false;
	   	}else{
	   		/*:Number of rows read         = 10
	   		:Number of rows skipped      = 0
	   		:Number of rows loaded       = 10
	   		:Number of rows rejected     = 0
	   		:Number of rows deleted      = 0
	   		:Number of rows committed    = 10*/
	   		return Db2Helper.loadResult(result);
	   	}
	
	}

	private boolean merge() {
		StringBuffer mergeShell = getMergeShell();
		logger.info("========mergeShell=====" + mergeShell);
		String fi = getShellUrl() + tableTask.getTableName() +"_merge.sh" ;
		logger.info("========mergeShell file name=====" + fi);
		writeFile(mergeShell, fi);
		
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
				if(f.isFile()&&f.getName().indexOf(".spl_")>0)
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
//			ExecutorService fixedThreadPool = Executors.newFixedThreadPool(10); 
			for(int i=0;i<fl.length;i++){
				
				DB2XSLocalExpFileToFileThread thread = new DB2XSLocalExpFileToFileThread(i,
						fileUrl,fl[i],this.cols,	this.task,
						rulesPath,interfaceUrl,table_id,tableTask,version,latch
				);

				this.maskingPool.addExecuteTask(thread);
//				fixedThreadPool.execute(thread);
				logger.info("文件:"+tableTask.getTableOwner()+"."+ tableTask.getTableName()+"脱敏线程"+i+"加入线程池..");
				
			}
			
//			 fixedThreadPool.shutdown(); 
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
	     		(fileUrl + "/" + tableName+".del")+
	     		" "+splitFileNumber+" "+tableName+".spl "+fileUrl};
	     
	     
	   	logger.info( "执行分割命令:"+str[0]);
	     
	   //	3拆分完成，4拆分失败
	    if(exec(str)){
	    	return true;
	    }else{
	    	return false;
	    }	
		
	}

	private boolean   exportDB() {
//		db2 connect to eximdb user db2inst1 using  'db2@#$p;'
//		db2 "export to SEC_USER_INFO.del of del modified by coldel0x03 select * from EXIMUSER.SEC_USER_INFO"
//		touch SEC_USER_INFO.EOK
//		db2 "connect reset"
		logger.info( "============in exportDB()============================");
		StringBuffer expShell = getExpShell();
		//logger.info( ">>>>expShell===" + expShell);
		String fi = getShellUrl() + tableTask.getTableName() +"_exp.sh" ;
		logger.info( ">>>>expShell file name===" + fi);
		writeFile(expShell, fi);
		
		String[] str=new String[]{"sh "+fi+" 1" };
	     
	   	logger.info( "执行导出命令:"+str[0]);
	   	
	   	String fileUrl = getExportFileUrl();
	   	String fileName = tableTask.getTableName() +".del";
	   	fileUrl = fileUrl + "/"+this.database +"/" + tableTask.getTableOwner() +"/" +tableTask.getTableName() +"/" ;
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
	 */
	private String getExportFileUrl(){
		String url = ParamUtil.paramMap.get("EXPDBFILE_PATH");
		if(url==null){
			url = "/usr/tmp/";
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
		String sourceId = this.task.getSourceId();
		String db2_environment_path = ParamUtil.paramMap.get("db2_client_name");
		SourceTargetDef sourceTargetDef = DBUtils.getsourceTargeDefById(sourceId);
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
		fileUrl = fileUrl + "/"+this.database +"/" + tableTask.getTableOwner() +"/" +tableTask.getTableName() +"/";
		File dirFile=new File(fileUrl);
		if(!dirFile.isDirectory()){
			dirFile.mkdirs();
		}
		/*String codepage = ParamUtil.paramMap.get("DB2_CODEPAGE");
		logger.info("====codepage====" +codepage);
		if(PubMethod.isEmpty(codepage)){
			codepage = "";
		}*/
		
		
//		String codepage = ParamUtil.paramMap.get("DB2_CODEPAGE");
		String codepage = "";
	//	logger.info("====codepage====" +codepage);
	//	if(PubMethod.isEmpty(codepage)){
	//		codepage = "";
	//	}
		//"UTF-8"设置codepage=1208,"GBK"设置codepage=1386,"ISO8859-1"设置codepage=819
		String fileCharset = sourceTargetDef.getFileCharset();
		if(fileCharset != null && !fileCharset.trim().equals("") ){
			if(fileCharset.equals("UTF-8")){
				codepage = "codepage=1208";
			}else if(fileCharset.equals("GBK")){
				codepage = "codepage=1386";
			}else if(fileCharset.equals("ISO8859-1")){
				codepage = "codepage=819";
			}
		}else{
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
		//sb.append("source "+db2_environment_path).append(strLineSp);
		//sb.append(". ~/.bash_profile").append(strLineSp);
		String db2_client_name = ParamUtil.getParamValue("db2_client_name");
		
		sb.append("source "+db2_client_name).append(strLineSp);
		
		sb.append("cd "+fileUrl).append(strLineSp);
		sb.append("rm -rf "+fileUrl+"*").append(strLineSp);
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
		sb.append("db2 \"export to "+fileUrl +tableName+".del of del modified by "+codepage+" coldel0x03 select T.* from "+temp+" T \"").append(strLineSp);
		//sb.append("touch "+fileUrl+tableName+".EOK").append(strLineSp);
		sb.append("db2 \"connect reset \"").append(strLineSp);
		
		return sb;
	}
	private StringBuffer getLoadShell() {
		String tabname = tableTask.getTableName() ;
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
		fileUrl = fileUrl + "/"+this.database +"/" + tableTask.getTableOwner() +"/" +tableTask.getTableName() +"/";

		/*String codepage = ParamUtil.paramMap.get("DB2_CODEPAGE");
		logger.info("====codepage====" +codepage);
		if(PubMethod.isEmpty(codepage)){
			codepage = "";
		}
		*/
		String codepage = "";
		//	logger.info("====codepage====" +codepage);
		//	if(PubMethod.isEmpty(codepage)){
		//		codepage = "";
		//	}
			//"UTF-8"设置codepage=1208,"GBK"设置codepage=1386,"ISO8859-1"设置codepage=819
			String fileCharset = sourceTargetDef.getFileCharset();
			if(fileCharset != null && !fileCharset.trim().equals("") ){
				if(fileCharset.equals("UTF-8")){
					codepage = "codepage=1208";
				}else if(fileCharset.equals("GBK")){
					codepage = "codepage=1386";
				}else if(fileCharset.equals("ISO8859-1")){
					codepage = "codepage=819";
				}
			}else{
				codepage = "";
			}
		

		//=========分隔符=========
		
//		String codedel = "coldel0x03";
//		if(version!=null && version.contains("v8")){
//			codedel = "";
//		}
				
		//===========end======
		
		String strLineSp = " \n";
		
		StringBuffer loadSb = new StringBuffer();
		loadSb.append("#!/bin/sh").append(strLineSp);
	//	loadSb.append(". ~/.bash_profile").append(strLineSp);
		//loadSb.append("source "+db2_environment_path).append(strLineSp);
		
		
		
		String db2_client_name = ParamUtil.getParamValue("db2_client_name");
		
		loadSb.append("source "+db2_client_name).append(strLineSp);
		
		
		loadSb.append("db2 connect to "+this.database+" user "+user+" using  '"+pwd+"'").append(strLineSp);
		//判断表名小写处理
		String temp = "";
		if(!tabname.toUpperCase().equals(tabname)){
			temp = "alias_"+tabname;
		}else{
			temp = tableTask.getTableOwner()+"."+tabname; 
		}
		loadSb.append("#db2 \"load from  /dev/null of del replace into "+tableTask.getTableOwner()+"."+tableTask.getTableName()+" nonrecoverable\"").append(strLineSp);
		loadSb.append("db2 \"load client  from  "+fileUrl +tableName+".del of del   modified by DELPRIORITYCHAR "+codepage+" coldel0x03  replace  into "+temp+" nonrecoverable\"").append(strLineSp);
		loadSb.append("# db2 \"set integrity for "+tableName+"  IMMEDIATE CHECKED \"").append(strLineSp);
		
		loadSb.append("db2 \"connect reset \"").append(strLineSp);
		
		return loadSb;
	}
	
	
	
	/**
	 * load回源表
	 * @return
	 */
	private StringBuffer getLoadSourceShell() {
		String tabname = tableTask.getTableName() ;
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
		fileUrl = fileUrl + "/"+this.database +"/" + tableTask.getTableOwner() +"/" +tableTask.getTableName() +"/";
		String codepage = "";
			//"UTF-8"设置codepage=1208,"GBK"设置codepage=1386,"ISO8859-1"设置codepage=819
			String fileCharset = sourceTargetDef.getFileCharset();
			if(fileCharset != null && !fileCharset.trim().equals("") ){
				if(fileCharset.equals("UTF-8")){
					codepage = "codepage=1208";
				}else if(fileCharset.equals("GBK")){
					codepage = "codepage=1386";
				}else if(fileCharset.equals("ISO8859-1")){
					codepage = "codepage=819";
				}
			}else{
				codepage = "";
			}
		String strLineSp = " \n";
		
		StringBuffer loadSb = new StringBuffer();
		loadSb.append("#!/bin/sh").append(strLineSp);
		String db2_client_name = ParamUtil.getParamValue("db2_client_name");
		
		loadSb.append("source "+db2_client_name).append(strLineSp);
		
		loadSb.append("db2 connect to "+this.database+" user "+user+" using  '"+pwd+"'").append(strLineSp);
		//判断表名小写处理
		String temp = "";
		if(!tabname.toUpperCase().equals(tabname)){
			temp = "alias_"+tabname;
		}else{
			temp = tableTask.getTableOwner()+"."+tabname; 
		}
		loadSb.append("#db2 \"load from  /dev/null of del replace into "+tableTask.getTableOwner()+"."+tableTask.getTableName()+" nonrecoverable\"").append(strLineSp);
		loadSb.append("db2 \"load client  from  "+fileUrl +tableTask.getTableName()+".del of del   modified by DELPRIORITYCHAR "+codepage+" coldel0x03  replace  into "+temp+" nonrecoverable\"").append(strLineSp);
		loadSb.append("# db2 \"set integrity for "+tableName+"  IMMEDIATE CHECKED \"").append(strLineSp);
		loadSb.append("db2 \"connect reset \"").append(strLineSp);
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
	   
	   
	   /**
	    * 执行分割任务
	    * @param args
	    */
	   public static List<String> list_exec(String args[]) {  

		   System.out.println("in exec()");
			String execStr = "";
			if(args.length>=1){
				execStr = args[0];
			}else{
				System.out.println("参数为空!!!!");
				return null;
			}
			
		       Process process = null;  
		       List<String> processList = new ArrayList<String>(); 
		       BufferedReader input = null;
		       try {  
		           process = Runtime.getRuntime().exec(execStr);  
		           input = new BufferedReader(new InputStreamReader(process.getInputStream()));  
		           String line = "";  
		           while ((line = input.readLine()) != null) {  
		               processList.add(line);  
		           }  
		           
		           return processList;
		          
		       } catch (IOException e) {  
		           e.printStackTrace();  
		           return null;
		       }finally{
		    	   try {
					input.close();
				} catch (IOException e) {
					// TODO Auto-generated catch block
					e.printStackTrace();
				}  
		       }  
		 
		       
		   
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
