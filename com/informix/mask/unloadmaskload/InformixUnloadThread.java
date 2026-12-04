package com.informix.mask.unloadmaskload;

import java.io.BufferedReader;

import java.io.DataOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import javax.servlet.ServletContext;

import org.apache.log4j.Logger;
import org.springframework.web.context.ContextLoader;
import org.springframework.web.context.WebApplicationContext;

import com.core.mask.DbToDbThread;
import com.core.mask.TableTaskManager;
import com.core.mask.TaskManager;
import com.core.pool.ThreadPool;
import com.core.utils.ConnectionBroker;
import com.core.utils.Helper;
import com.core.utils.StringEncrypter;
import com.core.utils.StringEncrypter.EncryptionException;
import com.informix.utils.InformixUtils;
import com.zhhr.dao.SourceTargetDefMapper;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.SpringUtil;
/**
 * 
 * informix卸载线程 ，每个表任务启动一个线程
 * 当卸载完成启动一个或多个脱敏线程
 * @author zhangxiaoshan
 *
 */
@SuppressWarnings("unused")
public class InformixUnloadThread extends DbToDbThread implements Runnable{
	Logger logger = Logger.getLogger(InformixUnloadThread.class);
	private TableTask table;
	private Task task;
	private ThreadPool maskThreadPool;
	private File splitFile;
	public InformixUnloadThread(ThreadPool maskThreadPool,TableTask table,Task task,File splitFile){
		this.table = table;
		this.task = task;
		this.maskThreadPool =maskThreadPool;
		this.splitFile = splitFile;
	}
	@Override
	public void run() {
		//1 准备创建卸载数据的脚本的数据
		
		
		String tableSchema = this.table.getTableOwner();
		String  tableName = this.table.getTableName();
		logger.info(tableSchema+"."+tableName+"开始UNLOAD");
		TableTaskManager.updateTableTaskStartDate(this.table.getTableId(), new Date());
		TableTaskManager.updateTableTaskStatus(this.table.getTableId(), 19);
		String transferFilePath =ParamUtil.getParamValue("INFORMIX_UNLOAD_PATH");
		super.updateTableTaskStatus(this.table.getTableId(), 8, 3);//更改任务状态
		SourceTargetDefMapper stdm = (SourceTargetDefMapper)SpringUtil.getBean("sourceTargetDefMapper");
		SourceTargetDef std = stdm.selectByPrimaryKey(this.task.getSourceId());
		StringEncrypter stringEncrypter = null;
		try {
			stringEncrypter = new StringEncrypter("DESede");
		} catch (EncryptionException e3) {
			logger.info("获取源库登录密码异常");
			super.updateTableTaskStatus(this.table.getTableId(),"",5);
			e3.printStackTrace();
			Helper.insertTableErrorInf(task, table, "", "", "", 0,"获取源库登录密码异常:"+e3.getMessage());
			return;
		}
		String pwd = std.getDatabasePassword();
		try {
			pwd = stringEncrypter.decrypt(pwd);
		} catch (EncryptionException e3) {
			super.updateTableTaskStatus(this.table.getTableId(),"",5);
			logger.info("获取源库登录转换明文异常");
			e3.printStackTrace();
			Helper.insertTableErrorInf(task, table, "", "", "", 0,"获取源库登录转换明文异常:"+e3.getMessage());
			return;
		}
		String serverName = std.getMachineName();
		String userName = std.getDatabaseUser();
		String databaseInformix = std.getDatabaseName();
		String strFileCharacter = std.getFileCharset();
		File[] filesu = null;
		try {
			filesu = createUnloadShell(transferFilePath,databaseInformix+tableName,databaseInformix, tableName,serverName,userName,pwd);
		} catch (IOException e3) {
			super.updateTableTaskStatus(this.table.getTableId(),"",5);
			logger.info("创建unload文件异常异常");
			e3.printStackTrace();
			Helper.insertTableErrorInf(task, table, "", "", "", 0,"创建unload文件异常:"+e3.getMessage());
			return;
		}
		
		//logger.info(this.table.getTableOwner()+"."+this.table.getTableName()+"线程unload命令执行开始");
		//2 创建好卸载数据的脚本的进行授权
		String chmod ="";
		//String chmod = "chmod 777 "+filesu[1].getAbsolutePath().substring(0,filesu[1].getAbsolutePath().lastIndexOf("."))+"*";
		//this.exec(new String[]{chmod});
		//logger.info(chmod);
		//logger.info("unload文件授权成功");
		String startShell ="";
		try {
			logger.info("unload执行中请等待。。。。。。。。。。。。。");
			startShell = "sh "+filesu[1].getAbsolutePath();
			
			
		//3  执行创建好卸载数据的脚本	
			
			
			this.exec(new String[]{startShell});
		} catch (Exception e3) {
			super.updateTableTaskStatus(this.table.getTableId(),"",5);
			logger.info("unload数据异常");
			e3.printStackTrace();
			Helper.insertTableErrorInf(task, table, "", "", "", 0,"unload数据异常:"+e3.getMessage());
			return;
		}
		String unloadDataFilePath = filesu[2].getAbsolutePath();
		logger.info(unloadDataFilePath+"unload执行完成");
		//logger.info(unloadDataFilePath+"分割成小文件开始");
		
		
		//4  准备切割数据文件，并创建文件夹存放切割后的小数据文件	
		
		
		
		String splitFilePath = splitFile.getAbsolutePath();
		//logger.info("切割脚本文件路径:"+splitFilePath);
		
		//logger.info("unload 数据文件路径:"+unloadDataFilePath);
		String smallFilePath = unloadDataFilePath.substring(0, unloadDataFilePath.lastIndexOf("."));
		//logger.info("切割后数据文件路径:"+smallFilePath);
		File smallFiledir = new File(smallFilePath);
		if(smallFiledir.exists()){
			smallFiledir.delete();
		}
		smallFiledir.mkdirs();
		String smallFileName = unloadDataFilePath.substring(unloadDataFilePath.lastIndexOf("/")+1, unloadDataFilePath.lastIndexOf("."));
		Connection sourceConn = getDbConnection(this.task.getSourceId());
		long tabCount=0l;
		try {
			tabCount = InformixUtils.getSourceCount(table.getIsSysCount(), table.getTableOwner(), table.getTableName(), sourceConn);
		} catch (SQLException e) {
			logger.info("获取源表行数异常");
			e.printStackTrace();
			Helper.insertTableErrorInf(task, table, "", "", "", 0,"获取源表行数异常:"+e.getMessage());
			return;
		}finally{
			if(null!=sourceConn){
				try {
					sourceConn.close();
				} catch (SQLException e) {
					e.printStackTrace();
				}
			}
		}
		
		int page =100;
		long fileCapacity =100000l;//fileCapacity页面容量
		if(tabCount<=10000000){
			logger.info("切割后小文件页面容量"+fileCapacity);
		}else{
			if((tabCount%page)==0){//整除
				fileCapacity=tabCount / page;
			}else{//有余+1
				fileCapacity = (tabCount / page) + 1;
			}
			logger.info("切割后小文件页面容量"+fileCapacity);
		}
		
		chmod ="sh "+ splitFilePath+" "+filesu[2].getAbsolutePath()+" "+fileCapacity+" "+smallFileName+" "+smallFiledir+"/";
		//logger.info("调用切割脚本命令:"+chmod);
		
		//5 开始切割   
		
		
		
		this.exec(new String [] {chmod});
		//logger.info(unloadDataFilePath+"切割完成");
		File[] splitedSmallFile = smallFiledir.listFiles();
		logger.info(filesu[2]+"共被切割成"+splitedSmallFile.length+"个小文件");
		//6 删除卸载文件时候创建的脚本和数据文件
		
		
		
		for(int i=0;i<filesu.length;i++){
			if(filesu[i].exists()){
				filesu[i].delete();
				logger.info(filesu[i].getAbsolutePath()+"删除成功");
			}
		}
		// 7 按照切割的文件数据量创建脱敏和装载线程
		
		
		for(File file : splitedSmallFile){
			InformixMaskAndLoadThread thread = new InformixMaskAndLoadThread(file,this.table,this.maskThreadPool,this.task,strFileCharacter);
			this.maskThreadPool.addExecuteTask(thread);
		}
	}

	
	
	
	/**
	 * 创建unload脚本及数据文件
	 * @param path
	 * @param shellName
	 * @param databaseName
	 * @param tableName
	 * @param serverName
	 * @param userName
	 * @param pwd
	 * @return
	 * @throws IOException
	 */
	public File[] createUnloadShell(String path,String shellName,String databaseName,String tableName,String serverName,String userName,String pwd) throws IOException{
		File[] files  = new File[3];
		//创建文件
		File f = new File(path+shellName+".sql");
		if(f.exists()){
			f.delete();
		}
		f.createNewFile();
		
		
		//写入脚本内容
		String shellc ="connect to '"+databaseName+"@"+serverName+"' user '"+userName+"' using '"+pwd+"' ;";
		logger.info(f.getAbsolutePath().substring(0,f.getAbsolutePath().lastIndexOf("."))+".unl");
		String shellContent = "unload to "+f.getAbsolutePath().substring(0,f.getAbsolutePath().lastIndexOf("."))+".unl select * from "+tableName;
		FileOutputStream  fos = new FileOutputStream(f);
		OutputStreamWriter  osw  = new OutputStreamWriter(fos);
		osw.write(shellc, 0, shellc.length());
		osw.write("\t\n");
		osw.write(shellContent, 0, shellContent.length());
		osw.flush();
		files[0]= f;
		String fName = f.getAbsolutePath();
		
		
		//创建启动脚本
		f = new File(path+shellName+".sh");
		if(f.exists()){
			f.delete();
		}
		f.createNewFile();
		
		//写入脚本内容
		
		
		String shellContent0 ="#/bin/sh";
	//	String shellContent1 = "sudo su - informix <<EOF";
	//	System.out.println(shellContent1);
		String shellContent2 ="dbaccess - "+fName+";";
	//	String shellContent3="EOF";
		fos = new FileOutputStream(f);
		osw  = new OutputStreamWriter(fos);
		
		osw.write(shellContent0, 0, shellContent0.length());
		osw.write("\t\n");
		//osw.write(shellContent1, 0, shellContent1.length());
		//osw.write("\t\n");
		osw.write(shellContent2, 0, shellContent2.length());
		osw.write("\t\n");
	//	osw.write(shellContent3, 0, shellContent3.length());
	
		osw.flush();
		files[1]= f;
		
		String unl = fName.substring(0,fName.lastIndexOf(".")+1)+"unl";
		files[2] = new File(unl); 
		logger.info("落地路径为:"+files[2].getAbsolutePath());
		//写入完成，释放资源
		if(fos!=null){
			fos.close();
		}
		if(osw!=null){
			osw.close();
		}
		
		return files;
		
		
	}
	
	/**
	 * 执行脚本命令的方法
	 */
	 public  List<String> exec(String args[]) {  
		 	List<String> list = new ArrayList<String>();
	 		String execStr = "";
	 		if(args.length>=1){
	 			execStr = args[0];
	 		}else{
	 			logger.info("shell 命令不能为空");
	 			return null;
	 		}
	 		Process process = null;  
	 		try {  
 	           process = Runtime.getRuntime().exec(execStr);  
 	           BufferedReader input = new BufferedReader(new InputStreamReader(process.getInputStream())); 
 	          
 	           String line = "";  
 	           while ((line = input.readLine()) != null) {  
 	               logger.info(line);
 	           } 
 	           line = "";  
 	           input = new BufferedReader(new InputStreamReader(process.getErrorStream())); 
 	           while ((line = input.readLine()) != null) {
 	        	  logger.info(line);
 	        	  list.add(line);
 	           } 
 	           input.close();
 	           process.waitFor();
 	           process.destroy();
 	       	} catch (Exception e) {  
 	           e.printStackTrace();  
 	      	}  
 	        return list;
	    }  
	 public Connection getDbConnection(String sourceTargetId) {
			Connection conn = null;
			ConnectionBroker connB = new ConnectionBroker();
			try {
				conn = connB.makeInformixConnection(sourceTargetId);
			} catch (Exception e) {
				e.printStackTrace();
			}
			return conn;
		}
}
