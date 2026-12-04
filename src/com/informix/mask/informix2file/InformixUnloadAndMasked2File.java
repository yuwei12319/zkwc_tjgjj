package com.informix.mask.informix2file;

import java.io.BufferedInputStream;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.DataOutputStream;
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

import com.core.mask.DbtoFileThread;
import com.core.pool.ThreadPool;
import com.core.scan.MaskingInfo;
import com.core.utils.ConnectionBroker;
import com.core.utils.Helper;
import com.core.utils.StringEncrypter;
import com.core.utils.StringEncrypter.EncryptionException;
import com.zhhr.dao.SourceTargetDefMapper;
import com.zhhr.dao.TableColumnsTaskMapper;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.SpringUtil;

/**
 * informix 通过load方式到文件
 * 然后文件脱敏成文件
 * @author zhangxiaoshan
 *
 */
public class InformixUnloadAndMasked2File  extends DbtoFileThread implements Runnable {
	Logger logger = Logger.getLogger(InformixUnloadAndMasked2File.class);
	ThreadPool pool=null;
	String sourceId;
	String sourceOwnerName;
	String sourceTableName;
	String targetOwner;
	String targetTable;
	Task task;
	TableTask tableTask;
	boolean isTaskRun = false; //任务线程池
	String realPath = null;
	String databaseCharacter=null; //informix 源库的字符集，生成脱敏文件的字符集统一
	File file;
	String delimiter = null;//脱敏后文件的分隔字符
	boolean whetherCreateColumnName = false;
	//静态不可修改
	static final String  UNLOADFILEDELIMITER ="\\|"; //unload 的文件分割符固定为"|"
	
	
	public InformixUnloadAndMasked2File(ThreadPool pool,Task task,TableTask tableTask, String sourceId,
			String sourceOwner, String sourceTable,
			String targetOwner, String targetTable,boolean isTaskRun,
			String realPath,String databaseCharacter,File file,String delimiter,boolean whetherCreateColumnName) {
		this.pool= pool;
		this.task = task;
		this.tableTask = tableTask;
		this.sourceId = sourceId;
		this.sourceOwnerName = sourceOwner;
		this.sourceTableName = sourceTable;
		this.targetOwner = targetOwner;
		this.targetTable = targetTable;
		this.isTaskRun = isTaskRun;
		this.realPath = realPath;
		this.databaseCharacter = databaseCharacter;
		this.file = file;
		this.delimiter = delimiter;
		this.whetherCreateColumnName = whetherCreateColumnName;
		
	}
	@Override
	public void run() {
		//1 UNLOAD
		int bufferSize= 512*1024*1024;
		//以上两个局部变量暂时无用
		String queryTableStructure  ="SELECT * FROM  "+this.sourceOwnerName+"."+this.sourceTableName +" WHERE 1=2";
		logger.info(this.sourceTableName+" 库到文件脱敏开始");
		logger.info(this.sourceTableName+" 查询数据语句"+queryTableStructure);
		Connection sourceConn = null;
		Statement source_st = null;
		ResultSet source_rs = null;
		ResultSetMetaData rsmd = null;
		try {
			sourceConn = getDbConnection(this.sourceId);
			source_st = sourceConn.createStatement();
			source_rs =source_st.executeQuery(queryTableStructure);
			rsmd = source_rs.getMetaData();
		}catch(Exception e){
			logger.info("获取源库信息异常");
			e.printStackTrace();
			Helper.insertTableErrorInf(task, tableTask, "", "", "", 0, "获取源库信息异常:"+e.getMessage());
			return;
		}
		//中转数据文件路径
		this.file.getName();
		String transferFilePath ="/usr/tmp/"+ this.file.getName().substring(0, this.file.getName().lastIndexOf("."));
		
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
			Helper.insertTableErrorInf(task, tableTask, "", "", "", 0, "获取源库登录密码异常:"+e3.getMessage());
			return;
		}
		String pwd = std.getDatabasePassword();
		try {
			pwd = stringEncrypter.decrypt(pwd);
		} catch (EncryptionException e3) {
			super.updateTableTaskStatus(tableTask.getTableId(),"",5);
			logger.info("获取源库登录转换明文异常");
			e3.printStackTrace();
			Helper.insertTableErrorInf(task, tableTask, "", "", "", 0, "获取源库登录转换明文异常:"+e3.getMessage());
			return;
		}
		String serverName = std.getMachineName();
		String userName = std.getDatabaseUser();
		String databaseInformix = std.getDatabaseName();
		File[] filesu = null;
		try {
			filesu = createUnloadShell(transferFilePath,databaseInformix, this.sourceTableName,serverName,userName,pwd);
		} catch (IOException e3) {
			super.updateTableTaskStatus(tableTask.getTableId(),"",5);
			logger.info("创建unload文件异常异常");
			e3.printStackTrace();
			Helper.insertTableErrorInf(task, tableTask, "", "", "", 0, "创建unload文件异常:"+e3.getMessage());
			return;
		}
		
		logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程unload命令执行开始");
		//执行脚本本
		
		String chmod = "chmod 777 "+transferFilePath+"*";
		//this.exec(new String[]{chmod});
		executeChmod(chmod);
		logger.info(chmod);
		logger.info("unload文件授权成功");
		String startShell ="";
		try {
			logger.info("unload执行中请等待。。。。。。。。。。。。。");
			startShell = "sh "+filesu[1].getAbsolutePath();
			this.exec(new String[]{startShell});
		} catch (Exception e3) {
			super.updateTableTaskStatus(tableTask.getTableId(),"",5);
			logger.info("unload数据异常");
			e3.printStackTrace();
			Helper.insertTableErrorInf(task, tableTask, "", "", "", 0, "unload数据异常:"+e3.getMessage());
			return;
		}
		logger.info("unload执行完成");
		
		
		//2 MASK SMALL FILE
		String absolutePath = filesu[2].getAbsolutePath();
		
		logger.info(absolutePath+"文件到文件脱敏开始请等待。。。。。。。。。。。。");
		List<?> maskColumnsList = null;
		try {
			maskColumnsList = getMaskColumnsList();
		} catch (IOException e1) {
			super.updateTableTaskStatus(tableTask.getTableId(),"",5);
			logger.info("获取脱敏字段异常");
			e1.printStackTrace();
			Helper.insertTableErrorInf(task, tableTask, "", "", "", 0, "获取脱敏字段异常:"+e1.getMessage());
			return;
		}
		
		JavaClassReaderInterface[] clReader = null;
		try {
			clReader = getJavaClassReaderInterface() ;
		} catch (IOException e1) {
			super.updateTableTaskStatus(tableTask.getTableId(),"",5);
			logger.info("获得算法接口异常");
			e1.printStackTrace();
			Helper.insertTableErrorInf(task, tableTask, "", "", "", 0, "获取脱敏字段异常:"+e1.getMessage());
			return;
		}
		
		BufferedReader bufferedReader = null;
		try {
			bufferedReader = this.getBufferedReaderByPath(bufferSize, absolutePath,this.databaseCharacter);
		} catch (IOException e) {
			super.updateTableTaskStatus(tableTask.getTableId(),"",5);
			logger.info("获得文件流异常");
			e.printStackTrace();
			Helper.insertTableErrorInf(task, tableTask, "", "", "", 0, "获取文件流异常:"+e.getMessage());
			return;
		}
		
		BufferedWriter bufferedWriter = null;
		try {
			bufferedWriter = getBufferedWriter(this.file,this.databaseCharacter);
		} catch (IOException e1) {
			// TODO Auto-generated catch block
			e1.printStackTrace();
		}
		
		
		//5脱敏到文件
		String line = null;
		
		//计数
		long amountLine = -1l;
		String[] columnsInRow= null;
		int columnAmount = 0;
		
		
		long startf2f = System.currentTimeMillis();
		
		try {
			if(this.whetherCreateColumnName){
				String header = this.getTableColumnName(this.delimiter,this.tableTask);
				bufferedWriter.write(header+"\n");
				header =null;
			}
			while((line = bufferedReader.readLine())!=null ){
				if(this.pool.IS_POOL_STOP){
					logger.info("线程终止!");
					break;
				}
				//通过分隔符分割获得一行数据的字段数组
				columnsInRow = line.split(UNLOADFILEDELIMITER, -1);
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
							maskedLine.append(clReader[index].encrypt(columnsInRow[i])).append(this.delimiter);
						}
					}else{
						if(i<columnsInRow.length){
							maskedLine.append(columnsInRow[i]).append(this.delimiter);
						}else{
							
							logger.info("line==:"+line+":i="+i+"---columnsInRow.length = "+columnsInRow.length);
						}
						
					}
				}
				
				String maskedLineStr = maskedLine.toString();
				maskedLineStr = maskedLineStr.replace("\n","").replace("\r", "")+"\n";
				bufferedWriter.write(maskedLineStr);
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
			Helper.insertTableErrorInf(task, tableTask, "", "", "", 0, "文件到文件脱敏异常:"+e.getMessage());
			return;
		}
		logger.info("文件到文件脱敏结束");
		for(int i=0;i<filesu.length;i++){
			if(filesu[i].exists()){
				filesu[i].delete();
				logger.info(filesu[i].getAbsolutePath()+"删除成功");
			}
		}
		
		//修改状态
		super.superupdateTableTaskCount(this.tableTask.getTableId(),amountLine+1);
		super.onThreadFinished(tableTask,task,sourceConn);
		super.updateTableTaskStatus(tableTask.getTableId(),"",4);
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
	public File[] createUnloadShell(String path,String databaseName,String tableName,String serverName,String userName,String pwd) throws IOException{
		File[] files  = new File[3];
		//创建文件
		File f = new File(path+".sql");
		if(f.exists()){
			f.delete();
		}
		f.createNewFile();
		
		
		//写入脚本内容
		String shellc ="connect to '"+databaseName+"@"+serverName+"' user '"+userName+"' using '"+pwd+"' ;";
		logger.info(path+".unl");
		String shellContent = "unload to "+path+".unl select * from "+tableName;
		FileOutputStream  fos = new FileOutputStream(f);
		OutputStreamWriter  osw  = new OutputStreamWriter(fos);
		osw.write(shellc, 0, shellc.length());
		osw.write("\t\n");
		osw.write(shellContent, 0, shellContent.length());
		osw.flush();
		files[0]= f;
		String fName = f.getAbsolutePath();
		
		
		//创建启动脚本
		f = new File(path+".sh");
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
		String unl = path+".unl";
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
		
		private String getTableColumnName(String delimiter,TableTask tableTask){
			TableColumnsTaskMapper tableColumnsTaskDm=(TableColumnsTaskMapper) SpringUtil.getBean("tableColumnsTaskMapper");
			List<String> cols = tableColumnsTaskDm.getColsListByTableId(tableTask.getTableId());
			StringBuilder header=new StringBuilder();
			for(int i =0;i<cols.size();i++){
				header.append(cols.get(i)).append(delimiter);
			}
			return header.toString();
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
		/**
		 * 创建中转文件
		 * @param bufferSize
		 * @param absolutePath
		 * @param charsetName
		 * @return
		 * @throws IOException
		 */
		public BufferedWriter getBufferedWriter(File file,String charsetName) throws IOException{
			OutputStream out = new FileOutputStream(file);
			Writer writer = new OutputStreamWriter(out,charsetName);
			BufferedWriter bufferedWriter = new BufferedWriter(writer);//, bufferSize);
			return bufferedWriter;
			
		}
}
