package com.informix.mask.unloadmaskload;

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
import java.util.Date;
import java.util.List;

import javax.servlet.ServletContext;

import org.apache.log4j.Logger;
import org.springframework.web.context.ContextLoader;
import org.springframework.web.context.WebApplicationContext;

import beans.JavaClassReaderInterface;

import com.core.mask.DbToDbThread;
import com.core.mask.TableTaskManager;
import com.core.pool.ThreadPool;
import com.core.scan.MaskingInfo;
import com.core.utils.ConnectionBroker;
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
 * informix脱敏和装载线程，每个报表任务执行完卸载后启动一个或多个
 * 此线程来进行脱敏和装载
 * @author zhangxiaoshan
 *
 */
public class InformixMaskAndLoadThread extends DbToDbThread implements Runnable{
	Logger logger = Logger.getLogger(InformixMaskAndLoadThread.class);

	private  File maskFile ;
	private TableTask table;
	private Task task;
	private ThreadPool maskThreadPool;
	private  String strFileCharacter;//文件字符集
	//private boolean found = false;
	static final String fileSeparator="\\|";//分割源数据的分隔符
	static final String delimiter ="|";//脱敏后文件的分隔符
	
	
	public InformixMaskAndLoadThread(){}
	public InformixMaskAndLoadThread(File maskFile,TableTask table,ThreadPool maskThreadPool, Task task,String strFileCharacter){
		this.maskFile = maskFile;
		this.table= table;
		this.maskThreadPool =  maskThreadPool;
		this.task = task;
		this.strFileCharacter = strFileCharacter;
	}
	
	
	
	public void run() {
		
		TableTaskManager.updateTableTaskStatus(this.table.getTableId(), 20);//改状态为脱敏中
		String tableSchema = this.table.getTableOwner();
		String  tableName = this.table.getTableName();
		int bufferSize =0;
		String smallFileAbsolutePath = this.maskFile.getAbsolutePath();
		logger.info(smallFileAbsolutePath+"脱敏开始");
		logger.info("文件字符集:"+strFileCharacter);
		List<?> maskColumnsList = null;
		try {
			maskColumnsList = getMaskColumnsList(this.table.getTableId());
		} catch (IOException e1) {
			super.updateTableTaskStatus(table.getTableId(),"",5);
			logger.info("获取脱敏字段异常");
			e1.printStackTrace();
			Helper.insertTableErrorInf(task, table, "", "", "", 0,"获取脱敏字段异常:"+e1.getMessage());
			return;
		}
		JavaClassReaderInterface[] clReader = null;
		try {
			clReader = getJavaClassReaderInterface(this.table.getTableId()) ;
		} catch (IOException e1) {
			super.updateTableTaskStatus(table.getTableId(),"",5);
			logger.info("获得算法接口异常");
			e1.printStackTrace();
			Helper.insertTableErrorInf(task, table, "", "", "", 0,"获取算法接口异常:"+e1.getMessage());
			return;
		}
		String maskedSmallFilepath = smallFileAbsolutePath;
		
		String line = null;
		long amountLine = 0l;
		String[] columnsInRow= null;
		int columnAmount = 0;
		//long startf2f = System.currentTimeMillis();
		BufferedWriter bufferedWriter = null;
		BufferedReader bufferedReader = null;
		String tableStructuresql ="SELECT * FROM  "+tableSchema+"."+tableName +" WHERE 1=2";
		Connection sourceConn = null;
		Statement source_st = null;
		ResultSet source_rs = null;
		ResultSetMetaData rsmd = null;
		try {
			bufferedReader = this.getBufferedReaderByPath(bufferSize, smallFileAbsolutePath,strFileCharacter);
			bufferedWriter = getBufferedWriter(maskedSmallFilepath, strFileCharacter);
			sourceConn = getDbConnection(this.task.getSourceId());
			source_st = sourceConn.createStatement();
			source_rs =source_st.executeQuery(tableStructuresql);
			rsmd = source_rs.getMetaData();
			while((line = bufferedReader.readLine())!=null ){
				if(this.maskThreadPool.IS_POOL_STOP){
					logger.info("线程终止!");
					break;
				}
				//通过分隔符分割获得一行数据的字段数组
				columnsInRow = line.split(fileSeparator, -1);
				columnAmount =rsmd.getColumnCount();
				
				if(columnsInRow.length!=columnAmount+1){
					logger.info("文件中第"+amountLine+"行字段个数:"+columnsInRow.length+"表中字段个数:"+columnAmount+"此行数据:"+line);
					continue;
				}
				if(columnsInRow.length==2){
					logger.info("切割丢了");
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
						}else{
							
							logger.info("line==:"+line+":i="+i+"---columnsInRow.length = "+columnsInRow.length);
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
				bufferedWriter.write(maskedLineStr);
				maskedLineStr =null;
				}
			if(null!=bufferedWriter){
				bufferedWriter.flush();
				bufferedWriter.close();
			}
			//long endf2f = System.currentTimeMillis();
			//logger.info("文件到文件脱敏耗时： "+((endf2f-startf2f)/1000)+"秒");
		} catch (Exception e) {
			super.updateTableTaskStatus(this.table.getTableId(),"",5);
			logger.info("文件到文件脱敏异常");
			e.printStackTrace();
			Helper.insertTableErrorInf(task, table, "", "", "", 0,"文件到文件脱敏异常:"+e.getMessage());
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
		//脱敏完删除源数据文件
		if(this.maskFile.exists()){
			this.maskFile.delete();
		}
		// 开始load到数据库
		TableTaskManager.updateTableTaskStatus(this.table.getTableId(), 21);//改状态为装载中
		SourceTargetDefMapper stdm = (SourceTargetDefMapper)SpringUtil.getBean("sourceTargetDefMapper");
		SourceTargetDef std = stdm.selectByPrimaryKey(this.task.getTargetId());
		StringEncrypter stringEncrypter = null;
		try {
			stringEncrypter = new StringEncrypter("DESede");
		} catch (EncryptionException e3) {
			logger.info("获取目标数据库密码异常");
			super.updateTableTaskStatus(this.table.getTableId(),"",5);
			e3.printStackTrace();
			Helper.insertTableErrorInf(task, table, "", "", "", 0,"获取目标库登录密码异常:"+e3.getMessage());
			return;
		}
		String pwd = std.getDatabasePassword();
		try {
			pwd = stringEncrypter.decrypt(pwd);
		} catch (EncryptionException e3) {
			logger.info("获取目标数据库明文密码异常");
			super.updateTableTaskStatus(this.table.getTableId(),"",5);
			e3.printStackTrace();
			Helper.insertTableErrorInf(task, table, "", "", "", 0,"获取目标数据库明文密码异常:"+e3.getMessage());
			return;
		}
		String serverName = std.getMachineName();
		String userName = std.getDatabaseUser();
		String databaseInformix = std.getDatabaseName();
		try{
			logger.info(maskedSmallFilepath+"文件到到库load开始");
			maskedSmallFilepath = maskedSmallFilepath+"masked.unl";
			//创建load所需的脚本
			File[] files = createShell(maskedSmallFilepath,databaseInformix, tableName,serverName,userName,pwd);
			logger.info("进行创建的临时文件授权");
			//String chmod = "chmod 777 "+maskedSmallFilepath.substring(0, maskedSmallFilepath.lastIndexOf("."))+"*";
			//logger.info("创建的临时文件授权命令"+chmod);
			//this.exec(new String[]{chmod});
			//logger.info("进行创建的临时文件授权结束");
			String startShell = "sh "+files[1].getAbsolutePath();
			logger.info("执行load命令 "+startShell+"请等待...........");
			//执行load
			this.execLoad(new String[]{startShell});
			//logger.info("执行load结束");
			//删除load创建的脚本
			for(int j=0;j<files.length;j++){
				if(files[j].exists()){
					files[j].delete();
					logger.info(files[j].getAbsolutePath()+"删除成功");
				}
			}
			//删除脱敏后文件
			boolean yesOrNot = true;
			this.doYouWantToDeleteTheMaskedFile(yesOrNot,maskedSmallFilepath);
			//检查文件夹如果为空说明整个表装载完成
			maskedSmallFilepath =maskedSmallFilepath.substring(0, maskedSmallFilepath.lastIndexOf("/"));
			File checkFile = new File(maskedSmallFilepath); 
			File[] checkFiles = checkFile.listFiles();
			if(null!=checkFiles&&checkFiles.length==0){
				//删除存放小数据文件的文件夹
				checkFile.delete();
				TableTaskManager.updateTableTaskEndDate(this.table.getTableId(), new Date());
				super.updateTableTaskStatus(this.table.getTableId(),"",4);//修改状态为完成
			}
			super.superupdateTableTaskCount(this.table.getTableId(),amountLine);
			logger.info("本次提交:"+amountLine);
		}catch(Exception e){
			super.updateTableTaskStatus(this.table.getTableId(),"",5);
			logger.info(maskedSmallFilepath+"文件到到库load失败");
			e.printStackTrace();
			Helper.insertTableErrorInf(task, table, "", "", "", 0,"文件到库load异常:"+e.getMessage());
			return;
		}
	}
	
	
	/**
	 * 删除文件
	 * @param yesOrNot
	 * @param maskedSmallFilepath
	 * @return
	 */
	public boolean doYouWantToDeleteTheMaskedFile(boolean yesOrNot,String maskedSmallFilepath){
		boolean doDeleteSucccess = false;
		File file = new File (maskedSmallFilepath);
		if(yesOrNot&&file.exists()){
			file.delete();
			doDeleteSucccess = true;
		}
		return doDeleteSucccess;
	}
	/**
	 * 执行脚本命令的方法
	 */
	 public   List<String> exec(String args[]) {  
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
	
	 public  synchronized List<String> execLoad(String args[]) {  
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
	public File[] createShell(String allpathf ,String databaseName,String tableName,String serverName,String userName,String pwd) throws IOException{
		String allpath = allpathf.substring(0,allpathf.lastIndexOf(".")+1);
		System.out.println("装载文件路径"+allpathf);
		File[] files  = new File[2];
		//创建文件
		File f = new File(allpath+"sql");
		if(f.exists()){
			f.delete();
		}
		f.createNewFile();
		
		//写入脚本内容
		String shellc ="connect to '"+databaseName+"@"+serverName+"' user '"+userName+"' using '"+pwd+"' ;";
		String shellContent = "load from "+allpathf+" insert into "+tableName+";";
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
	//	String shellContent1 = "sudo su - informix  <<EOF";
		String shellContent2 ="dbaccess - "+fName+";";
		//String shellContent3="EOF";
		fos = new FileOutputStream(f);
		osw  = new OutputStreamWriter(fos);
		
		osw.write(shellContent0, 0, shellContent0.length());
		osw.write("\t\n");
	//	osw.write(shellContent1, 0, shellContent1.length());
		//osw.write("\t\n");
		osw.write(shellContent2, 0, shellContent2.length());
		osw.write("\t\n");
	//	osw.write(shellContent3, 0, shellContent3.length());
	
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
	 * 创建中转文件
	 * @param bufferSize
	 * @param absolutePath
	 * @param charsetName
	 * @return
	 * @throws IOException
	 */
	private BufferedWriter getBufferedWriter(String absolutePath, String charsetName) throws IOException{
		absolutePath = absolutePath+"masked.unl";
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
	public JavaClassReaderInterface[] getJavaClassReaderInterface(String tableId) throws IOException{
		WebApplicationContext webApplicationContext = ContextLoader.getCurrentWebApplicationContext();
		ServletContext servletContext = webApplicationContext.getServletContext();
		String realPath=servletContext.getRealPath("/").replace("\\", "/");
		Helper helper = new Helper();//帮助类
		String rulesPath =  ParamUtil.getParamValue("LOG_FILE_PATH");// 算法目录
		String interfaceUrl = realPath+"/WEB-INF/classes/beans/";//算法接口路径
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
	public List<?> getMaskColumnsList(String tableId) throws IOException{
		WebApplicationContext webApplicationContext = ContextLoader.getCurrentWebApplicationContext();
		ServletContext servletContext = webApplicationContext.getServletContext();
		String realPath=servletContext.getRealPath("/").replace("\\", "/");
		List<?> columnsList = null;
		Helper helper = new Helper();//帮助类	
		String rulesPath =  ParamUtil.getParamValue("LOG_FILE_PATH");// 算法目录
		logger.info("算法目录:"+rulesPath);
		String interfaceUrl = realPath+"/WEB-INF/classes/beans/";//算法接口路径
		MaskingInfo maskingInfo = null;//脱敏信息
		maskingInfo = helper.getRuleAssigns(rulesPath,interfaceUrl,tableId);//获取脱敏信息:算法及脱敏列s
		columnsList = (List<?>)maskingInfo.getMaskCols();
		return columnsList;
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
	public static void main(String[]args) throws IOException{
		File maskFile= new File("C:/usr/zxs.txt");
		maskFile.createNewFile();
		if(maskFile.exists()){
			
			maskFile.delete();
		}
	}
}
