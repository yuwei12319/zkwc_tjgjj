package com.informix.mask.uploadanddbload;


import java.io.BufferedInputStream;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.Reader;
import java.io.Writer;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

import org.apache.log4j.Logger;

import beans.JavaClassReaderInterface;

import com.core.mask.DbToDbThread;
import com.core.mask.TableTaskManager;
import com.core.pool.ThreadPool;
import com.core.scan.MaskingInfo;
import com.core.utils.ConnectionBroker;
import com.core.utils.DBUtils;
import com.core.utils.Helper;
import com.core.utils.StringEncrypter;
import com.core.utils.StringEncrypter.EncryptionException;
import com.zhhr.dao.SourceTargetDefMapper;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.SpringUtil;
/**
 * 通过unload 到大文件，然后脱敏成小文件5万行一个脱敏后的小文件
 * 
 * 然后load到目标数据库中
 * @author 
 *
 */
public class InformixUnloadAndLoadInformixThread extends DbToDbThread implements Runnable{
	Logger logger = Logger.getLogger(InformixUnLoadAndDbloadInformixTask.class);
	
	
	ThreadPool pool=null;
	String sourceId;
	String sourceOwner;
	String targetId;
	String targetOwner;
	String targetTable;
	String thread_sql;
	Task task;
	TableTask tableTask;
	String tablePaging_id = null;
	boolean isTaskRun = false; //任务线程池
	String realPath = null;
	private String tableName;//原表名
	private long pagingNumber;
	//需要修改
	
	String databasecharacter=null;
	String transferFilePath =null;
	List<String> writeToDeskList = new ArrayList<String>();
	//需要修改 
	int logFlag=0;
	
	
	//以下临时启用
	static final String delimiter ="|";//脱敏后文件的分隔符
	static final String fileHeader ="T";//无头文件无列名
    String strFileCharacter="gbk";//文件字符集
	static final String fileSeparator="\\|";//分割源数据的分隔符
	static final int LOADCOUNT = 50000;//load 数量
	
	//以上临时启用
	/**
	 * 构造函数
	 */
	public InformixUnloadAndLoadInformixThread(int i,ThreadPool pool,Task task,TableTask tableTask, String sourceId,
			String sourceOwner, String sourceTable, String targetId,
			String targetOwner, String targetTable, String thread_sql,String tablePaging_id,boolean isTaskRun,
			String realPath,String databasecharacter){
		this.pagingNumber = i;
		this.pool= pool;
		this.task = task;
		this.tableTask = tableTask;
		this.sourceId = sourceId;
		this.sourceOwner = sourceOwner;
		this.tableName = sourceTable;
		this.targetId = targetId;
		this.targetOwner = targetOwner;
		this.targetTable = targetTable;
		this.thread_sql = thread_sql;
		this.tablePaging_id = tablePaging_id;
		this.isTaskRun = isTaskRun;
		this.realPath = realPath;
		this.databasecharacter = databasecharacter;
	}
	
	
	/**
	 * 执行主体
	 */
	@Override
	public void run() {
		
		//1 UNLOAD
		int bufferSize= 512*1024*1024;
		this.thread_sql ="SELECT * FROM  "+this.sourceOwner+"."+this.tableName +" WHERE 1=2";
		logger.info(this.tableName+" 库到库脱敏开始");
		Connection sourceConn = null;
		Statement source_st = null;
		ResultSet source_rs = null;
		ResultSetMetaData rsmd = null;
		try {
			sourceConn = getDbConnection(this.sourceId);
			source_st = sourceConn.createStatement();
			source_rs =source_st.executeQuery(this.thread_sql);
			rsmd = source_rs.getMetaData();
		}catch(Exception e){
			logger.info("获取源库信息异常");
			Helper.insertTableErrorInf(task, tableTask, "", "", this.thread_sql, 0,"获取源库信息异常:"+e.getMessage());
			e.printStackTrace();
			return;
		}
		
		this.transferFilePath =ParamUtil.getParamValue("INFORMIX_UNLOAD_PATH");
		if("".equalsIgnoreCase(this.transferFilePath)||null==this.transferFilePath){
			this.transferFilePath=this.realPath;
		}
		logger.info("中转文件路径为:"+this.transferFilePath);
		super.updateTableTaskStatus(this.tableTask.getTableId(), 8, 3);//更改任务状态
		SourceTargetDefMapper stdm = (SourceTargetDefMapper)SpringUtil.getBean("sourceTargetDefMapper");
		SourceTargetDef std = stdm.selectByPrimaryKey(sourceId);
		StringEncrypter stringEncrypter = null;
		try {
			stringEncrypter = new StringEncrypter("DESede");
		} catch (EncryptionException e3) {
			logger.info("获取源库登录密码异常");
			super.updateTableTaskStatus(tableTask.getTableId(),"",5);
			e3.printStackTrace();
			Helper.insertTableErrorInf(task, tableTask, "", "", this.thread_sql, 0,"获取源库登录密码异常:"+e3.getMessage());
			return;
		}
		String pwd = std.getDatabasePassword();
		try {
			pwd = stringEncrypter.decrypt(pwd);
		} catch (EncryptionException e3) {
			super.updateTableTaskStatus(tableTask.getTableId(),"",5);
			logger.info("获取源库登录转换明文异常");
			e3.printStackTrace();
			Helper.insertTableErrorInf(task, tableTask, "", "", this.thread_sql, 0,"获取源库登录转换明文异常:"+e3.getMessage());
			return;
		}
		String serverName = std.getMachineName();
		String userName = std.getDatabaseUser();
		String databaseInformix = std.getDatabaseName();
		strFileCharacter = std.getFileCharset();
		File[] filesu = null;
		try {
			filesu = createUnloadShell(this.transferFilePath,databaseInformix+tableName+pagingNumber,databaseInformix, tableName,serverName,userName,pwd);
		} catch (IOException e3) {
			super.updateTableTaskStatus(tableTask.getTableId(),"",5);
			logger.info("创建unload文件异常");
			e3.printStackTrace();
			Helper.insertTableErrorInf(task, tableTask, "", "", this.thread_sql, 0,"创建unload文件异常:"+e3.getMessage());
			return;
		}
		
		logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程unload命令执行开始");
		//String chmod = "chmod 777 "+filesu[1].getAbsolutePath().substring(0,filesu[1].getAbsolutePath().lastIndexOf("."))+"*";
		//this.exec(new String[]{chmod});
		//logger.info(chmod);
		//logger.info("unload文件授权成功");
		String startShell ="";
		try {
			logger.info("sh "+filesu[1].getAbsolutePath()+"unload执行中请等待。。。。。。。。。。。。。");
			TableTaskManager.updateTableTaskStatus(tableTask.getTableId(), 19);
			startShell = "sh "+filesu[1].getAbsolutePath();
			this.exec(new String[]{startShell});
		} catch (Exception e3) {
			super.updateTableTaskStatus(tableTask.getTableId(),"",5);
			logger.info("unload数据异常");
			e3.printStackTrace();
			Helper.insertTableErrorInf(task, tableTask, "", "", this.thread_sql, 0,"unload数据异常:"+e3.getMessage());
			return;
		}
		logger.info("unload执行完成");
		
		
		//2 MASK SMALL FILE
		
		String absolutePath = filesu[1].getAbsolutePath().substring(0,filesu[1].getAbsolutePath().lastIndexOf(".")+1)+"unl";
		logger.info(absolutePath+"脱敏开始请等待。。。。。。。。。。。。");
		TableTaskManager.updateTableTaskStatus(this.tableTask.getTableId(), 20);
		List<?> maskColumnsList = null;
		try {
			maskColumnsList = getMaskColumnsList();
		} catch (IOException e1) {
			super.updateTableTaskStatus(tableTask.getTableId(),"",5);
			logger.info("获取脱敏字段异常");
			e1.printStackTrace();
			Helper.insertTableErrorInf(task, tableTask, "", "", this.thread_sql, 0,"获取脱敏字段异常:"+e1.getMessage());
			return;
		}
		
		JavaClassReaderInterface[] clReader = null;
		try {
			clReader = getJavaClassReaderInterface() ;
		} catch (IOException e1) {
			super.updateTableTaskStatus(tableTask.getTableId(),"",5);
			logger.info("获得算法接口异常");
			e1.printStackTrace();
			Helper.insertTableErrorInf(task, tableTask, "", "", this.thread_sql, 0,"获取算法接口异常:"+e1.getMessage());
			return;
		}
		
		BufferedReader bufferedReader = null;
		try {
			bufferedReader = this.getBufferedReaderByPath(bufferSize, absolutePath,strFileCharacter);
		} catch (IOException e) {
			super.updateTableTaskStatus(tableTask.getTableId(),"",5);
			logger.info("获得文件流异常");
			e.printStackTrace();
			Helper.insertTableErrorInf(task, tableTask, "", "", this.thread_sql, 0,"获取文件流异常:"+e.getMessage());
			return;
		}
		
		BufferedWriter bufferedWriter = null;
		String line = null;
		long amountLine = -1l;
		String[] columnsInRow= null;
		int columnAmount = 0;
		int page = 0;
		long startf2f = System.currentTimeMillis();
		List<File> maskedFiles = new ArrayList<File>();
		try {
			while((line = bufferedReader.readLine())!=null ){
				if(this.pool.IS_POOL_STOP){
					logger.info("线程终止!");
					break;
				}
				//通过分隔符分割获得一行数据的字段数组
				columnsInRow = line.split(fileSeparator, -1);
				columnAmount =rsmd.getColumnCount();
				if(columnsInRow.length==2){//如果是2个字段unload不支持;;unload的时候会多出数据,多出的脏数据就是 一个分隔符的数据.
					continue;
				}
				amountLine++;
				StringBuilder maskedLine = new StringBuilder();
				for(int i = 0;i<columnAmount;i++){
					String columnName = rsmd.getColumnName(i+1);
					//是否脱敏字段
					boolean isMask = maskColumnsList.contains(columnName);
					//确定算法下标
					int index = maskColumnsList.indexOf(columnName);
					if(isMask){
						if(i<columnsInRow.length){
							maskedLine.append(clReader[index].encrypt(columnsInRow[i])).append(delimiter);
						}
					}else{
						if(i<columnsInRow.length){
							maskedLine.append(columnsInRow[i]).append(delimiter);
						}else{
							
							logger.info("line==:"+line+":i="+i+"---columnsInRow.length = "+columnsInRow.length);
						}
					}
				}
				
				String maskedLineStr = maskedLine.toString();
				maskedLineStr = maskedLineStr.replace("\n","").replace("\r", "")+"\n";
				File maskedSmallFile = null;
				if(page*LOADCOUNT == amountLine){  //5w一个文件    表名0masked.unl   表名1masked.unl
					if(page!=0){
						bufferedWriter.flush();
						if(null!=bufferedWriter){
							bufferedWriter.close();
						}
					}
					absolutePath = transferFilePath+databaseInformix+tableName+page+"masked.unl";
					maskedSmallFile = new File(absolutePath);
					maskedFiles.add(maskedSmallFile);
					OutputStream out = new FileOutputStream(maskedSmallFile);
					Writer writer = new OutputStreamWriter(out,strFileCharacter);
					bufferedWriter = new BufferedWriter(writer);
					page++;
				}
				bufferedWriter.write(maskedLineStr);
				maskedLineStr =null;
			}
			
			
			if(null!=bufferedWriter){
				bufferedWriter.flush();
				bufferedWriter.close();
			}
			long endf2f = System.currentTimeMillis();
			logger.info("文件到文件脱敏耗时： "+((endf2f-startf2f)/1000)+"秒");
		} catch (Exception e) {
			super.updateTableTaskStatus(tableTask.getTableId(),"",5);
			logger.info(absolutePath+"文件到文件脱敏异常");
			e.printStackTrace();
			Helper.insertTableErrorInf(task, tableTask, "", "", this.thread_sql, 0,"文件到文件脱敏异常:"+e.getMessage());
			return;
		}
		logger.info("文件到文件脱敏结束");
		for(int i=0;i<filesu.length;i++){
			if(filesu[i].exists()){
				filesu[i].delete();
			}
		}
		logger.info("脱敏后文件load入库开始");
		//3 LOAD SMALL FILE TO DATABASE
		stdm = (SourceTargetDefMapper)SpringUtil.getBean("sourceTargetDefMapper");
		std = stdm.selectByPrimaryKey(targetId);
		stringEncrypter = null;
		try {
			stringEncrypter = new StringEncrypter("DESede");
		} catch (EncryptionException e3) {
			logger.info("获取目标数据库密码异常");
			super.updateTableTaskStatus(tableTask.getTableId(),"",5);
			e3.printStackTrace();
			Helper.insertTableErrorInf(task, tableTask, "", "", this.thread_sql, 0,"获取目标数据库密码异常:"+e3.getMessage());
			return;
		}
		pwd = std.getDatabasePassword();
		try {
			pwd = stringEncrypter.decrypt(pwd);
		} catch (EncryptionException e3) {
			logger.info("获取目标数据库明文密码异常");
			super.updateTableTaskStatus(tableTask.getTableId(),"",5);
			e3.printStackTrace();
			Helper.insertTableErrorInf(task, tableTask, "", "", this.thread_sql, 0,"获取目标数据库明文密码异常:"+e3.getMessage());
			return;
		}
		serverName = std.getMachineName();
		userName = std.getDatabaseUser();
		databaseInformix = std.getDatabaseName();
		String tableName =this.tableTask.getTableName();
		TableTaskManager.updateTableTaskStatus(this.tableTask.getTableId(), 21);
		for(int i =0;i<maskedFiles.size();i++){
			try{
				File[] files = createShell(maskedFiles.get(i),databaseInformix, tableName,serverName,userName,pwd);
				//logger.info("进行创建的临时文件授权");
				//chmod = "chmod 777 "+absolutePath.substring(0, absolutePath.lastIndexOf("."))+"*";
				//logger.info("创建的临时文件授权命令"+chmod);
				//this.exec(new String[]{chmod});
				//logger.info("进行创建的临时文件授权结束");
				startShell = "sh "+files[1].getAbsolutePath();
				//logger.info("执行load命令 "+startShell);
				List<String> returnMessage = this.exec(new String[]{startShell});
				if(null!=returnMessage&&returnMessage.size()==10){
					String amount =  returnMessage.get(5);
					amount = amount.substring(0, amount.lastIndexOf("r")-1);
					super.superupdateTableTaskCount(this.tableTask.getTableId(),Integer.valueOf(amount));
				}
				
				for(int j=0;j<files.length;j++){
					if(files[j].exists()){
						files[j].delete();
						//logger.info(files[j].getAbsolutePath()+"删除成功");
					}
				}
				//删除脱敏后文件
				boolean yesOrNot = true;
				this.doYouWantToDeleteTheMaskedFile(yesOrNot,maskedFiles.get(i));
				
			}catch(Exception e){
				super.updateTableTaskStatus(tableTask.getTableId(),"",5);
				logger.info(absolutePath+"文件到到库load失败");
				e.printStackTrace();
				Helper.insertTableErrorInf(task, tableTask, "", "", this.thread_sql, 0,"文件到库load异常:"+e.getMessage());
				return;
			}finally{
				if(bufferedReader!=null){
					try {
						bufferedReader.close();
					} catch (IOException e) {
						e.printStackTrace();
					}
				}
				if(bufferedWriter!=null){
					try {
						bufferedWriter.close();
					} catch (IOException e) {
						e.printStackTrace();
					}
				}
			}
		}
		
		//修改状态
		Connection targetConn = getDbConnection(this.targetId);
		super.onThreadFinished(tableTask,task,targetConn,sourceConn);

		try {
			logger.info(this.tableName+"获取目标库数据量并更新到二元库！");
			long targetCount = DBUtils.queryCount("select count(*) from "+tableTask.getTargetTableOwner()+"."+tableTask.getTargetTableName(), targetConn);
			updateTableTargetCount(tableTask.getTableId(),targetCount);
		} catch (SQLException e1) {
			logger.error(this.tableName+"更新目标数据量异常！"+e1.getMessage());
			// TODO Auto-generated catch block
			e1.printStackTrace();
		}
		
		super.updateTableTaskStatus(tableTask.getTableId(),"",4);
		logger.info(this.tableTask.getTableName()+"库到库脱敏结束!");
		//释放资源
		if(targetConn!=null){
			try {
				targetConn.close();
			} catch (SQLException e) {
				e.printStackTrace();
			}
		}
		if(sourceConn!=null){
			try {
				sourceConn.close();
			} catch (SQLException e) {
				e.printStackTrace();
			}
		}
		if(source_st!=null){
			try {
				source_st.close();
			} catch (SQLException e) {
				e.printStackTrace();
			}
		}
		if(source_rs!=null){
			try {
				source_rs.close();
			} catch (SQLException e) {
				e.printStackTrace();
			}
		}
		if(bufferedReader!=null){
			try {
				bufferedReader.close();
			} catch (IOException e) {
				e.printStackTrace();
			}
		}
		if(bufferedWriter!=null){
			try {
				bufferedWriter.close();
			} catch (IOException e) {
				e.printStackTrace();
			}
		}
		
	}
	
	
	
	
	//---------------------------用的方法----------------------------------------
	public boolean doYouWantToDeleteTheMaskedFile(boolean yesOrNot, File file){
		boolean doDeleteSucccess = false;
		if(yesOrNot&&file.exists()){
			file.delete();
			doDeleteSucccess = true;
		}
		return doDeleteSucccess;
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
	/**
	 * 创建load的脚本文件
	 * @param path
	 * @param shellName
	 * @param databaseName
	 * @param tableName
	 * @param columnAmount
	 * @return
	 * @throws IOException 
	 */
	public File[] createShell(File file ,String databaseName,String tableName,String serverName,String userName,String pwd) throws IOException{
		String allpath = file.getAbsolutePath().substring(0,file.getAbsolutePath().lastIndexOf(".")+1);
		
		File[] files  = new File[2];
		//创建文件
		File f = new File(allpath+"sql");
		if(f.exists()){
			f.delete();
		}
		f.createNewFile();
		
		//写入脚本内容
		String shellc ="connect to '"+databaseName+"@"+serverName+"' user '"+userName+"' using '"+pwd+"' ;";
		String shellContent = "load from "+file.getAbsolutePath()+" insert into "+tableName+";";
		FileOutputStream  fos = new FileOutputStream(f);
		OutputStreamWriter  osw  = new OutputStreamWriter(fos);
		osw.write(shellc, 0, shellc.length());
		osw.write("\t\n");
		osw.write(shellContent, 0, shellContent.length());
		osw.flush();
		files[0]= f;
		String fName = f.getAbsolutePath();
		logger.info(fName+"创建成功");
		
		//创建启动脚本
		f = new File(allpath+"sh");
		if(f.exists()){
			f.delete();
		}
		f.createNewFile();
		
		//写入脚本内容
		
		
		String shellContent0 ="#/bin/sh";
	//	String shellContent1 = "su - informix <<EOF";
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
		//osw.write(shellContent3, 0, shellContent3.length());
	
		osw.flush();
		files[1]= f;
		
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
	 * 根据给定的路径和缓存大小
	 * 返回缓冲reader
	 * @param bufferSize
	 * @param absolutePath
	 * @return
	 * @throws IOException 
	 */
	public BufferedReader getBufferedReaderByPath(int bufferSize,String absolutePath,String  charsetName) throws IOException{
		File maskFile = new File(absolutePath);
		InputStream maskIs = new FileInputStream(maskFile);
		InputStream maskBis = new BufferedInputStream(maskIs);//,bufferSize);
		Reader maskIsr = new InputStreamReader(maskBis,charsetName);
		BufferedReader bufferedReader = new BufferedReader(maskIsr);//,bufferSize);
		return bufferedReader;
	}
	
	/**
	 * 获得所有算法
	 * @return
	 * @throws IOException
	 */
	public JavaClassReaderInterface[] getJavaClassReaderInterface() throws IOException{
		Helper helper = new Helper();//帮助类
		String rulesPath =  ParamUtil.getParamValue("LOG_FILE_PATH");;// 算法目录
		String interfaceUrl = this.realPath+"/WEB-INF/classes/beans/";//算法接口路径
		String tableId = this.tableTask.getTableId();
		MaskingInfo maskingInfo = null;//脱敏信息
		maskingInfo = helper.getRuleAssigns(rulesPath,interfaceUrl,tableId);//获取脱敏信息:算法及脱敏列s
		JavaClassReaderInterface[] clReader = (JavaClassReaderInterface[])maskingInfo.getClReaders();
		return clReader;
	}
	
	/**
	 * 获得脱敏列信息的list
	 * @return
	 * @throws IOException
	 */
	public List<?> getMaskColumnsList() throws IOException{
		List<?> columnsList = null;
		Helper helper = new Helper();//帮助类
		String rulesPath =  ParamUtil.getParamValue("LOG_FILE_PATH");;// 算法目录
		String interfaceUrl = this.realPath+"/WEB-INF/classes/beans/";//算法接口路径
		String tableId = this.tableTask.getTableId();
		MaskingInfo maskingInfo = null;//脱敏信息
		maskingInfo = helper.getRuleAssigns(rulesPath,interfaceUrl,tableId);//获取脱敏信息:算法及脱敏列s
		columnsList = (List<?>)maskingInfo.getMaskCols();
		return columnsList;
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
		
		File fileUnload = new File(path);
		if(fileUnload.exists()){
			fileUnload.delete();
		}
		fileUnload.mkdirs();
		
		
		File[] files  = new File[3];
		//创建文件
		logger.info(path+shellName+".sql");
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
		logger.info(path+shellName+".sh");
		f = new File(path+shellName+".sh");
		if(f.exists()){
			f.delete();
		}
		f.createNewFile();
		
		//写入脚本内容
		
		
		String shellContent0 ="#/bin/sh";
		//String shellContent1 = "su - informix <<EOF";
		//System.out.println(shellContent1);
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
		//osw.write(shellContent3, 0, shellContent3.length());
	
		osw.flush();
		files[1]= f;
		String unl = fName.substring(0,fName.lastIndexOf(".")+1)+"unl";
		files[2] = new File(unl); 
		
		//写入完成，释放资源
		if(fos!=null){
			fos.close();
		}
		if(osw!=null){
			osw.close();
		}
		
		return files;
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
