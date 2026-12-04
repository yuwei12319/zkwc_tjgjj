package com.informix.mask.uploadanddbload;

import java.io.BufferedInputStream;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.LineNumberReader;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.Reader;
import java.io.UnsupportedEncodingException;
import java.io.Writer;
import java.sql.Clob;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.apache.log4j.Logger;

import beans.JavaClassReaderInterface;

import com.core.mask.DbToDbThread;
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
 * informix  库到文件脱敏 然后再导入到目标库
 * 生成无头文件无列名 然后导入到数据库
 * @author zhangxiaoshan
 *
 */
public class InformixUnLoadAndDbloadInformixThread extends DbToDbThread implements Runnable {

	Logger logger = Logger.getLogger(InformixUnLoadAndDbloadInformixThread.class);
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
	//static final String delimiter =FileUtils.getFileSeparator("0x01");
	static final String delimiter ="|";
	String databasecharacter=null;
	String transferFilePath =null;
	List<String> writeToDeskList = new ArrayList<String>();
	//需要修改 
	int logFlag=0;
	
	
	//以下临时启用
	static final String fileHeader ="T";//有无头文件	
	static final String strFileCharacter="utf-8";//文件字符集
	static final String fileSeparator="\\|";//分隔符
	
	//以上临时启用
	public InformixUnLoadAndDbloadInformixThread(int i,ThreadPool pool,Task task,TableTask tableTask, String sourceId,
			String sourceOwner, String sourceTable, String targetId,
			String targetOwner, String targetTable, String thread_sql,String tablePaging_id,boolean isTaskRun,
			String realPath,String transferFilePath,String databasecharacter) {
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
		this.transferFilePath = transferFilePath;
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

	public void run() {
		this.thread_sql ="SELECT * FROM  "+this.sourceOwner+"."+this.tableName;
		logger.info(this.tableName+" 库到库脱敏开始");
		logger.info(this.tableName+" 查询数据语句"+this.thread_sql);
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
			e.printStackTrace();
			Helper.insertTableErrorInf(task, tableTask, "", "", this.thread_sql, 0,"获取源库信息异常:"+e.getMessage());
			return;
		}
		
		this.transferFilePath ="/usr/tmp/";
		//unload 到文件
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
			Helper.insertTableErrorInf(task, tableTask, "", "", this.thread_sql, 0,"获取源库登录密码转换明文异常:"+e3.getMessage());
			return;
		}
		String serverName = std.getMachineName();
		String userName = std.getDatabaseUser();
		String databaseInformix = std.getDatabaseName();
		File[] filesu = null;
		try {
			filesu = createUnloadShell(this.transferFilePath,databaseInformix+tableName+pagingNumber,databaseInformix, tableName,serverName,userName,pwd);
		} catch (IOException e3) {
			super.updateTableTaskStatus(tableTask.getTableId(),"",5);
			logger.info("创建unload文件异常异常");
			e3.printStackTrace();
			Helper.insertTableErrorInf(task, tableTask, "", "", this.thread_sql, 0,"创建unload文件异常:"+e3.getMessage());
			return;
		}
		logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程unload命令执行开始");
		//执行脚本本
		
		String chmod = "chmod 777 "+filesu[1].getAbsolutePath().substring(0,filesu[1].getAbsolutePath().lastIndexOf("."))+"*";
		this.executeChmod(chmod);
		logger.info(chmod);
		logger.info("unload文件授权成功");
		Process proc=null;
		String  startShell ="";
		try {
			logger.info("unload执行中请等待。。。。。。。。。。。。。");
			startShell = "sh "+filesu[1].getAbsolutePath();
			proc = Runtime.getRuntime().exec(startShell);
			proc.waitFor();
			proc.destroy();
		} catch (Exception e3) {
			super.updateTableTaskStatus(tableTask.getTableId(),"",5);
			logger.info("unload数据异常");
			e3.printStackTrace();
			Helper.insertTableErrorInf(task, tableTask, "", "", this.thread_sql, 0,"unload数据异常:"+e3.getMessage());
			return;
		}
		logger.info("unload执行完成");
		//文件脱成文件
		String absolutePath = filesu[1].getAbsolutePath().substring(0,filesu[1].getAbsolutePath().lastIndexOf(".")+1)+"unl";
		logger.info(absolutePath+"文件到库脱敏开始");
		String maskedfileSeparator ="|";//脱敏后文件分隔符
		int bufferSize= 512*1024*1024;
		int loadcount = 100000;
		
		
		
		
		//2获得该表的所有脱敏字段的list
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
		
		
		//3获得算法接口类型数据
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
		
		
		
		//4获得脱敏源文件的BufferedReader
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
		
		//获得一个BufferedWriter
		BufferedWriter bufferedWriter = null;
		try {
			bufferedWriter = getBufferedWriter(bufferSize,absolutePath, strFileCharacter);
		} catch (UnsupportedEncodingException e1) {
			super.updateTableTaskStatus(tableTask.getTableId(),"",5);
			logger.info("不支持的字符集");
			e1.printStackTrace();
			Helper.insertTableErrorInf(task, tableTask, "", "", this.thread_sql, 0,"不支持的字符集:"+e1.getMessage());
			return;
		} catch (FileNotFoundException e1) {
			super.updateTableTaskStatus(tableTask.getTableId(),"",5);
			logger.info("创建脱敏文件失败");
			e1.printStackTrace();
			Helper.insertTableErrorInf(task, tableTask, "", "", this.thread_sql, 0,"创建脱敏文件异常:"+e1.getMessage());
			return;
		} catch (IOException e) {
			super.updateTableTaskStatus(tableTask.getTableId(),"",5);
			logger.info("写入文件异常");
			e.printStackTrace();
			Helper.insertTableErrorInf(task, tableTask, "", "", this.thread_sql, 0,"写入文件异常:"+e.getMessage());
			return;
		} 
		
		//5脱敏到文件
		String line = null;
		
		//计数
		long amountLine = 0l;
		String[] columnsInRow= null;
		int columnAmount = 0;
		
		long startf2f = System.currentTimeMillis();
		try {
			while((line = bufferedReader.readLine())!=null ){
				if(this.pool.IS_POOL_STOP){
					logger.info("线程终止!");
					break;
				}
				//通过分隔符分割获得一行数据的字段数组
				columnsInRow = line.split(fileSeparator, -1);
				columnAmount =rsmd.getColumnCount();
				if(columnsInRow.length==2){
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
							maskedLine.append(clReader[index].encrypt(columnsInRow[i])).append(maskedfileSeparator);
						}
					}else{
						if(i<columnsInRow.length){
							maskedLine.append(columnsInRow[i]).append(maskedfileSeparator);
						}else{
							
							logger.info("line==:"+line+":i="+i+"---columnsInRow.length = "+columnsInRow.length);
						}
						
					}
				}
				String maskedLineStr = maskedLine.toString();
				maskedLineStr = maskedLineStr.replace("\n","").replace("\r", "")+"\n";
				bufferedWriter.write(maskedLineStr);
				maskedLineStr =null;
			}
			bufferedWriter.flush();
			long endf2f = System.currentTimeMillis();
			logger.info("文件到文件脱敏耗时： "+((endf2f-startf2f)/1000)+"秒");
			
			logger.info(absolutePath+"文件到文件脱敏结束");
		} catch (Exception e) {
			super.updateTableTaskStatus(tableTask.getTableId(),"",5);
			logger.info(absolutePath+"文件到文件脱敏异常");
			e.printStackTrace();
			Helper.insertTableErrorInf(task, tableTask, "", "", this.thread_sql, 0,"文件到文件脱敏异常:"+e.getMessage());
			return;
		}
		//6 dbload到informix 数据库中
		try{
			//创建脚本
			logger.info(absolutePath+"文件到到库dbload开始");
			
			long startf2db = System.currentTimeMillis();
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
			}
			serverName = std.getMachineName();
			userName = std.getDatabaseUser();
			databaseInformix = std.getDatabaseName();
			String tableName =this.tableTask.getTableName();
			File[] files = createShell(absolutePath,databaseInformix, tableName,serverName,userName,pwd,columnAmount,loadcount);
			
			logger.info("进行创建的临时文件授权");
			chmod = "chmod 777 "+absolutePath.substring(0, absolutePath.lastIndexOf("."))+"masked*";
			logger.info("创建的临时文件授权命令"+chmod);
			this.executeChmod(chmod);
			logger.info("进行创建的临时文件授权结束");
			startShell = "sh "+files[1].getAbsolutePath();
			logger.info("执行dbload命令 "+startShell);
			this.exec(new String[]{startShell});
			logger.info("执行dbload结束");
			//将创建的脚本删除
			for(int i=0;i<files.length;i++){
				if(files[i].exists()){
					files[i].delete();
					logger.info(files[i].getAbsolutePath()+"删除脚本成功");
				}
			}
			for(int i=0;i<filesu.length;i++){
				if(filesu[i].exists()){
					filesu[i].delete();
					logger.info(filesu[i].getAbsolutePath()+"删除脚本成功");
				}
			}
			
			long endf2db = System.currentTimeMillis();
			logger.info("文件到文件脱敏耗时： "+((endf2db-startf2db)/1000)+"秒");
			logger.info(absolutePath+"文件到到库dbload结束");
		}catch(Exception e){
			super.updateTableTaskStatus(tableTask.getTableId(),"",5);
			logger.info(absolutePath+"文件到到库dbload失败");
			e.printStackTrace();
			Helper.insertTableErrorInf(task, tableTask, "", "", this.thread_sql, 0,"文件到库dbload异常:"+e.getMessage());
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
		
		//删除脱敏后文件
		boolean yesOrNot = true;
		this.doYouWantToDeleteTheMaskedFile(yesOrNot,absolutePath);
		//修改状态
		super.superupdateTableTaskCount(this.tableTask.getTableId(),amountLine);
		Connection targetConn = getDbConnection(this.targetId);
		super.onThreadFinished(tableTask,task,targetConn,sourceConn);
		super.updateTableTaskStatus(tableTask.getTableId(),"",4);
		logger.info(this.tableTask.getTableName()+"文件到库脱敏结束!");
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
		
	}	
	public boolean doYouWantToDeleteTheMaskedFile(boolean yesOrNot, String absolutePath ){
		absolutePath = absolutePath.substring(0,absolutePath.lastIndexOf("."))+"masked.unl";
		boolean doDeleteSucccess = false;
		File f = new File(absolutePath);
		if(yesOrNot&&f.exists()){
			f.delete();
			doDeleteSucccess = true;
		}
		return doDeleteSucccess;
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
	 * 获得文件源的格式
	 * @return
	 */
	public String getFileSuffix(){
		String sourceId = this.task.getSourceId();
		SourceTargetDefMapper source = (SourceTargetDefMapper) SpringUtil.getBean("sourceTargetDefMapper");
		SourceTargetDef s = source.selectByPrimaryKey(sourceId);
		String fileSuffix = s.getFileSuffix(); 
		return fileSuffix;
	}
	
	/**
	 * 创建中转文件
	 * @param bufferSize
	 * @param absolutePath
	 * @param charsetName
	 * @return
	 * @throws IOException
	 */
	public BufferedWriter getBufferedWriter(int bufferSize,String absolutePath, String charsetName) throws IOException{
		absolutePath = absolutePath.substring(0, absolutePath.lastIndexOf("."))+"masked.unl";
		File f = new File(absolutePath);
		if(f.exists()){
			f.delete();
		}
		f.createNewFile();
		OutputStream out = new FileOutputStream(f);
		Writer writer = new OutputStreamWriter(out,charsetName);
		BufferedWriter bufferedWriter = new BufferedWriter(writer);//, bufferSize);
		return bufferedWriter;
		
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
		String shellContent1 = "su - informix <<EOF";
		System.out.println(shellContent1);
		String shellContent2 ="dbaccess - "+fName+";";
		String shellContent3="EOF";
		fos = new FileOutputStream(f);
		osw  = new OutputStreamWriter(fos);
		
		osw.write(shellContent0, 0, shellContent0.length());
		osw.write("\t\n");
		osw.write(shellContent1, 0, shellContent1.length());
		osw.write("\t\n");
		osw.write(shellContent2, 0, shellContent2.length());
		osw.write("\t\n");
		osw.write(shellContent3, 0, shellContent3.length());
	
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
	/**
	 * 创建dbload的脚本文件
	 * @param path
	 * @param shellName
	 * @param databaseName
	 * @param tableName
	 * @param columnAmount
	 * @return
	 * @throws IOException 
	 */
	public File[] createShell(String absolutePath ,String databaseName,String tableName,String serverName,String userName,String pwd,int delimiterAmount,int loadcount) throws IOException{
		File[] files  = new File[2];
		File f = new File(absolutePath.substring(0, absolutePath.lastIndexOf("."))+"masked.sh");
		if(f.exists()){
			f.delete();
		}
		f.createNewFile();
		
		//写入脚本内容 1
		
		
		String shellContent0 ="#/bin/sh";
		String shellContent1 = "su - informix <<EOF";
		String shellContent2 = "dbload -d "+databaseName+" -c "+f.getAbsolutePath().substring(0,f.getAbsolutePath().lastIndexOf(".")+1)+"ctl -l /dev/null -n "+loadcount;
		String shellContent3="EOF";
		FileOutputStream  fos = new FileOutputStream(f);
		OutputStreamWriter  osw  = new OutputStreamWriter(fos);
		
		osw.write(shellContent0, 0, shellContent0.length());
		osw.write("\t\n");
		osw.write(shellContent1, 0, shellContent1.length());
		osw.write("\t\n");
		osw.write(shellContent2, 0, shellContent2.length());
		osw.write("\t\n");
		osw.write(shellContent3, 0, shellContent3.length());
	
		osw.flush();
		files[1]= f;
		
		
		//创建配置文件  ctl  中配unl
		f = new File(absolutePath.substring(0, absolutePath.lastIndexOf("."))+"masked.ctl");
		if(f.exists()){
			f.delete();
		}
		f.createNewFile();
		
		//写入脚本内容3
		String ctl0 ="FILE "+f.getAbsolutePath().substring(0, f.getAbsolutePath().lastIndexOf("."))+".unl DELIMITER '|' "+delimiterAmount+";";
		tableName = tableName.replace("-_-", "");
		String ctl1 = "INSERT INTO "+tableName+";";
		fos = new FileOutputStream(f);
		osw  = new OutputStreamWriter(fos);
		
		osw.write(ctl0, 0, ctl0.length());
		osw.write("\t\n");
		osw.write(ctl1, 0, ctl1.length());
	
		osw.flush();
		files[0]= f;
		
		
		
		//写入完成，释放资源
		if(fos!=null){
			fos.close();
		}
		if(osw!=null){
			osw.close();
		}
		
		return files;
	}
	public void executeChmod(String chmod){
		
		String[] commands = new String[] { chmod }; 
		Process process = null;
		DataOutputStream dataOutputStream = null;
		try {
			process = Runtime.getRuntime().exec("su"); 
			dataOutputStream = new DataOutputStream(process.getOutputStream());
			int length = commands.length; 
			for (int i = 0; i < length; i++) {
				dataOutputStream.writeBytes(commands[i] + "\n");
			} 
			dataOutputStream.writeBytes("exit\n");
			dataOutputStream.flush(); 
			process.waitFor(); 
		} catch (Exception e) {
			e.printStackTrace();
		} finally { 
			try { 
				if (dataOutputStream != null) {
					dataOutputStream.close();
				}
				process.destroy();
			} catch (Exception e) {
				e.printStackTrace();
			}
		}
		
		
	}
	
	  public  void exec(String args[]) {  

	 		String execStr = "";
	 		if(args.length>=1){
	 			execStr = args[0];
	 		}else{
	 			logger.info("shell 命令不能为空");
	 			return;
	 		}
	 		
	 	       Process process = null;  
	 	       try {  
	 	           process = Runtime.getRuntime().exec(execStr);  
	 	           BufferedReader input = new BufferedReader(new InputStreamReader(process.getInputStream()));  
	 	           String line = "";  
	 	           while ((line = input.readLine()) != null) {  
	 	               logger.info(line);
	 	           }  
	 	           input.close();
	 	           process.waitFor();
	 	           process.destroy();
	 	       } catch (Exception e) {  
	 	           e.printStackTrace();  
	 	       }  
	    }  

	
	
	public  String getStringByClob(Clob clob){
		 Reader inputStrm = null;
		 char[] c =null;
		 try {
			inputStrm = clob.getCharacterStream();
			  c=new char[(int)clob.length()];
			  inputStrm.read(c);
			  
		} catch (SQLException e) {
			logger.info(" Clob 转String异常"+e.toString());
		} catch (IOException e) {
			logger.info(" Clob 转String异常"+e.toString());
		}finally{
			try {
				inputStrm.close();
				inputStrm=null;
			} catch (IOException e) {
				logger.info(" Clob 转String异常"+e.toString());
			}
		}
		return new String(c);
		
	}
	/**
	 * InputStream 转String
	 * @param uLogger
	 * @param is
	 * @return
	 */
	public  String getStringByIs(InputStream is){
		String line ="";
		
		 BufferedReader reader1 = new BufferedReader(new InputStreamReader(is));
	  	 StringBuffer sbs = new StringBuffer("");
	  	 
	  	 try {
			while((line=reader1.readLine())!=null){
				sbs.append(line);
			 }
		} catch (IOException e) {
			return "";
		}
		return "".equals(sbs.toString())?" ":sbs.toString();
		
	}
	
	/**
	 * 根据字符串的数组和字符集，写入文件的对象
	 * 向指定文件写数据
	 */
	public boolean writeStringListToDisk(List<String> list,String characterSet,File file){
		
		boolean isSuccess = false;

		FileOutputStream fos = null;
		OutputStreamWriter osw = null;
		BufferedWriter bw = null;
		try {
			fos = new FileOutputStream(file.getAbsolutePath(),true);
			osw = new OutputStreamWriter(fos,characterSet);
			bw = new BufferedWriter(osw);
			for(int i =0;i<list.size();i++){
				bw.write(list.get(i)+"\r\n");
			}
			
			bw.flush();
			isSuccess = true;
		} catch (Exception e) {
			e.printStackTrace();
		}finally{
			if(null!=fos){
				try {
					fos.close();
				} catch (IOException e) {
					e.printStackTrace();
				}
				fos = null;
			}
			if(null!=osw){
				try {
					osw.close();
				} catch (IOException e) {
					e.printStackTrace();
				}
				osw = null;
			}
			if(null!=bw){
				try {
					bw.close();
				} catch (IOException e) {
					e.printStackTrace();
				}
				bw = null;
			}
		}

		
		return isSuccess;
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
	public Map<String,String> getColsNewMap(Connection targetConn, String tableOwner, String sourceDataBaseType, String tarTableName) throws SQLException{
		
		String sql = "select * from \""+tableOwner+"\".\""+tarTableName+"\" where 1=2";
		logger.info(sql);
		
		return	DBUtils.queryColMap(sql, targetConn);
		
	
	}
	/**
	 * 获取列名
	 * @param tableFile 目标文件
	 * @param fileSeparator 分隔符
	 * @param fileHeader 是否有头文件
	 * @param strFileCharacter 文件字符集
	 * @return 
	 */
	public List<String> getColStr(File tableFile, String fileSeparator, String strFileCharacter) {
		InputStreamReader is =null;
		FileInputStream fi=null;
	    LineNumberReader bufReader =null;
		List<String> cols=new ArrayList<String>();
		try {
			String tempString = null;
			
				fi = new FileInputStream(tableFile);
				is = new InputStreamReader(fi,strFileCharacter);
				bufReader = new LineNumberReader(is);
				while((tempString = bufReader.readLine()) != null){
					String[] fields = tempString.split("\\"+fileSeparator+"",-1);
					for (String column: fields) {
						cols.add(column);
					}
					break;
				}
			
		} catch (Exception e) {
			cols = null;
		}finally{
			try {
				if(null!=is){
					is.close();
				}
				if(null!=fi){
					fi.close();
				}
				if(null != bufReader){
					bufReader.close();
				}
			} catch (IOException e) {
				e.printStackTrace();
			}
		}
		
		return cols;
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
	 
	public File[] createShell(File file ,String path,String shellName,String databaseName,String tableName,String serverName,String userName,String pwd) throws IOException{
		File[] files  = new File[2];
		//创建文件
		File f = new File(path+shellName+".sql");
		if(f.exists()){
			f.delete();
		}
		f.createNewFile();
		
		//写入脚本内容
		String shellc ="connect to '"+databaseName+"@"+"lo_demo_on"+"' user '"+userName+"' using '"+pwd+"' ;";
		String shellContent = "load from "+file.getAbsolutePath()+" insert into "+tableName+";";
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
		String shellContent1 = "su - informix <<EOF";
		String shellContent2 ="dbaccess - "+fName+";";
		String shellContent3="EOF";
		fos = new FileOutputStream(f);
		osw  = new OutputStreamWriter(fos);
		
		osw.write(shellContent0, 0, shellContent0.length());
		osw.write("\t\n");
		osw.write(shellContent1, 0, shellContent1.length());
		osw.write("\t\n");
		osw.write(shellContent2, 0, shellContent2.length());
		osw.write("\t\n");
		osw.write(shellContent3, 0, shellContent3.length());
	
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
	}*/
	
}
