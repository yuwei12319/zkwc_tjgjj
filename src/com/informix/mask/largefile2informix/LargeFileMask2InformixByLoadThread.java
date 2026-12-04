package com.informix.mask.largefile2informix;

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
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.Reader;
import java.io.UnsupportedEncodingException;
import java.io.Writer;
import java.sql.Connection;
import java.util.ArrayList;
import java.util.List;

import org.apache.log4j.Logger;


import beans.JavaClassReaderInterface;

import com.core.mask.FileToDbThread;
import com.core.pool.ThreadPool;
import com.core.scan.MaskingInfo;
import com.core.utils.ConnectionBroker;
import com.core.utils.FileUtils;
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
 * 文件脱敏到文件然后通过dbload方式导入到informix数据库的执行线程
 * @author zhangxiaoshan
 *
 */

public class LargeFileMask2InformixByLoadThread extends FileToDbThread implements Runnable  {
	
	Logger logger= Logger.getLogger(LargeFileMask2InformixByLoadThread.class);
	
	Integer threadNum;//当前线程数
	ThreadPool pool;//线程池
	Task task;//当前任务
	TableTask tableTask;//当前表任务
	String fileSeparator;//分隔符
	String strFileCharacter;//文件字符集
	String realPath;//算法路径
	boolean isTaskRun;//是否主任务
	String tarTableName;//目标表名
	String tarCharset;//数据库字符集
	String fileHeader;//有无头文件
	
	public LargeFileMask2InformixByLoadThread(Integer i, ThreadPool pool, Task task,
			TableTask tableTask, String fileSeparator, String strFileCharacter,
			boolean isTaskRun, String realPath,String tarTableName,String tarCharset,String fileHeader) {
		this.threadNum = i;
		this.pool = pool;
		this.task = task;
		this.tableTask = tableTask;
		this.fileSeparator = fileSeparator;
		this.strFileCharacter = strFileCharacter;
		this.realPath = realPath;
		this.isTaskRun = isTaskRun;
		this.tarTableName = tarTableName;
		this.tarCharset = tarCharset;
		this.fileHeader = fileHeader;
	}


	/**
	 * 与informix目标库建立连接
	 */

	public Connection getDbConnection(String targetId) {
		ConnectionBroker cb = new ConnectionBroker();
		Connection c= null;
		try {
			c = cb.makeInformixConnection(targetId);
		} catch (Exception e) {
			e.printStackTrace();
		}
		return c;
	}
	
	@Override
	public void run() {
		String absolutePath = this.tableTask.getTableName();
		logger.info(absolutePath+"文件到库脱敏开始");
		super.updateTableTaskStatus(this.tableTask.getTableId(), 8, 3);//更改任务状态
		String maskedfileSeparator ="|";//脱敏后文件分隔符
		int bufferSize= 512*1024*1024;
		int loadcount = 100000;
		
		//1获得该表的所有字段
		String fileSuffix = this.getFileSuffix();
		String allColumnsStr = null;
		try {
			allColumnsStr=FileUtils.getfileColsByPath(absolutePath,this.fileHeader, fileSuffix, this.strFileCharacter, this.fileSeparator);
		} catch (Exception e2) {
			logger.info("获得文件字段信息异常");
			e2.printStackTrace();
			Helper.insertTableErrorInf(task, tableTask, "", "", "", 0,"获取文件字段信息异常:"+e2.getMessage());
		}
		String[] allColumns = allColumnsStr.split(this.fileSeparator,-1);
		
		
		
		//2获得该表的所有脱敏字段的list
		List<?> maskColumnsList = null;
		try {
			maskColumnsList = getMaskColumnsList();
		} catch (IOException e1) {
			e1.printStackTrace();
			Helper.insertTableErrorInf(task, tableTask, "", "", "", 0,"获取脱敏列信息异常:"+e1.getMessage());
		}
		
		
		//3获得算法接口类型数据
		JavaClassReaderInterface[] clReader = null;
		try {
			clReader = getJavaClassReaderInterface() ;
		} catch (IOException e1) {
			logger.info("获得算法接口异常");
			e1.printStackTrace();
			Helper.insertTableErrorInf(task, tableTask, "", "", "", 0,"获取算法接口异常:"+e1.getMessage());
		}
		
		
		
		//4获得脱敏源文件的BufferedReader
		BufferedReader bufferedReader = null;
		try {
			bufferedReader = this.getBufferedReaderByPath(bufferSize, absolutePath,this.strFileCharacter);
		} catch (IOException e) {
			e.printStackTrace();
			Helper.insertTableErrorInf(task, tableTask, "", "", "", 0,"获取文件流异常:"+e.getMessage());
		}
		
		//获得一个BufferedWriter
		BufferedWriter bufferedWriter = null;
		try {
			bufferedWriter = getBufferedWriter(bufferSize,absolutePath, this.strFileCharacter);
		} catch (UnsupportedEncodingException e1) {
			logger.info("不支持的字符集");
			e1.printStackTrace();
			Helper.insertTableErrorInf(task, tableTask, "", "", "", 0,"不支持的字符集:"+e1.getMessage());
		} catch (FileNotFoundException e1) {
			logger.info("创建脱敏文件失败");
			e1.printStackTrace();
			Helper.insertTableErrorInf(task, tableTask, "", "", "", 0,"创建脱敏文件异常:"+e1.getMessage());
		} catch (IOException e) {
			logger.info("写入文件异常");
			e.printStackTrace();
			Helper.insertTableErrorInf(task, tableTask, "", "", "", 0,"写入文件异常:"+e.getMessage());
		} 
		
		//5脱敏到文件
		String line = null;
		
		//计数
		long amountLine = 0l;
		try {
			logger.info(absolutePath+"文件到文件脱敏开始");
			long startf2f = System.currentTimeMillis();
			while((line = bufferedReader.readLine())!=null ){
				if(this.pool.IS_POOL_STOP){
					logger.info("线程终止!");
					break;
				}
				amountLine++;
				//通过分隔符分割获得一行数据的字段数组
				String[] columnsInRow = line.split(this.fileSeparator, -1);
				StringBuilder maskedLine = new StringBuilder();
				for(int i = 0;i<columnsInRow.length;i++){
					//是否脱敏字段
					boolean isMask = maskColumnsList.contains(allColumns[i]);
					//确定算法下标
					int index = maskColumnsList.indexOf(allColumns[i]);
					if(isMask){
						maskedLine.append(clReader[index].encrypt(columnsInRow[i])).append(maskedfileSeparator);
					}else{
						maskedLine.append(columnsInRow[i]).append(maskedfileSeparator);
					}
				}
				String maskedLineStr = maskedLine.toString();
				maskedLineStr = maskedLineStr.replace("\n","").replace("\r", "")+"\n";
				bufferedWriter.write(maskedLineStr, 0, maskedLineStr.length());
				//if(bufferedWriter.)
				maskedLineStr =null;
			}
			bufferedWriter.flush();
			long endf2f = System.currentTimeMillis();
			logger.info("文件到文件脱敏耗时： "+((endf2f-startf2f)/1000)+"秒");
			
			logger.info(absolutePath+"文件到文件脱敏结束");
		} catch (Exception e) {
			e.printStackTrace();
			Helper.insertTableErrorInf(task, tableTask, "", "", "", 0,e.getMessage());
		}
		
		//6 dbload到informix 数据库中
		try{
			//创建脚本
			logger.info(absolutePath+"文件到到库dbload开始");
			
			long startf2db = System.currentTimeMillis();
			SourceTargetDefMapper stdm = (SourceTargetDefMapper)SpringUtil.getBean("sourceTargetDefMapper");
			SourceTargetDef std = stdm.selectByPrimaryKey(task.getTargetId());
			StringEncrypter stringEncrypter = null;
			try {
				stringEncrypter = new StringEncrypter("DESede");
			} catch (EncryptionException e3) {
				e3.printStackTrace();
				Helper.insertTableErrorInf(task, tableTask, "", "", "", 0,e3.getMessage());
			}
			String pwd = std.getDatabasePassword();
			try {
				pwd = stringEncrypter.decrypt(pwd);
			} catch (EncryptionException e3) {
				e3.printStackTrace();
				Helper.insertTableErrorInf(task, tableTask, "", "", "", 0,e3.getMessage());
			}
			String serverName = std.getMachineName();
			String userName = std.getDatabaseUser();
			String databaseInformix = std.getDatabaseName();
			String tableName =this.tableTask.getTableName().substring(this.tableTask.getTableName().lastIndexOf("/")+1,this.tableTask.getTableName().lastIndexOf("."));
			File[] files = createShell(absolutePath,databaseInformix, tableName,serverName,userName,pwd,allColumns.length,loadcount);
			logger.info("进行创建的临时文件授权");
			String chmod = "chmod 777 "+absolutePath.substring(0, absolutePath.lastIndexOf("."))+"masked*";
			logger.info("创建的临时文件授权命令"+chmod);
			this.executeChmod(chmod);
			logger.info("进行创建的临时文件授权结束");
			String  startShell = "sh "+files[1].getAbsolutePath();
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
			
			long endf2db = System.currentTimeMillis();
			logger.info("文件到文件脱敏耗时： "+((endf2db-startf2db)/1000)+"秒");
			logger.info(absolutePath+"文件到到库dbload结束");
		}catch(Exception e){
			e.printStackTrace();
			Helper.insertTableErrorInf(task, tableTask, "", "", "", 0,e.getMessage());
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
		super.updateTableTaskStatus(tableTask.getTableId(),4,amountLine);
		logger.info(this.tableTask.getTableName()+"文件到库脱敏结束!");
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
	 	       } catch (IOException e) {  
	 	           e.printStackTrace();  
	 	       }  
	    }  

}
