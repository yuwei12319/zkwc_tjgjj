package com.core.mask;

import java.io.BufferedInputStream;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.LineNumberReader;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.UnsupportedEncodingException;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.apache.log4j.Logger;

import beans.JavaClassReaderInterface;

import com.core.scan.MaskingInfo;
import com.core.utils.FileUtils;
import com.core.utils.Helper;
import com.core.utils.RetMsg;
import com.core.utils.StringUtils;
import com.core.vo.DBRetMessage;
import com.ddtek.jdbc.extensions.DDBulkLoad;
import com.ddtek.jdbc.extensions.DDBulkLoadFactory;
import com.zhhr.entity.TableColumnsTask;
import com.zhhr.entity.TableTask;
import com.zhhr.util.ParamUtil;
/**
 * sqlserver mysql  Hload方式工具类
 * @author yuw
 *
 */
public class HloadUtils {
	private static Logger logger = Logger.getLogger(HloadUtils.class);


	
	//库到文件
	
	public static  DBRetMessage  dbToFile(Connection sourceCon,
			TableTask tableTask,String mkFilePath,String mkLogPath,String strFileCharacter) throws Exception{
		logger.info(tableTask.getTableName()+"库到文件开始!");
		long startTime = System.currentTimeMillis();    //获取开始时间
		String tableName = tableTask.getTableName();//表名
		String tableowner = tableTask.getTableOwner();//表用户
		 //     得到工程的路径：
		String projectPath = "";
		
		 projectPath = mkFilePath;
		
		 logger.info("工程路径:"+projectPath);
		
		DDBulkLoad bulkLoad = null;
		Statement stmt = null;
		try{
			 stmt = sourceCon.createStatement(); 
		        // Verify the Connection
		        logger.info("连接成功!");
		        DatabaseMetaData metaData = sourceCon.getMetaData();
		        logger.info("Database Name: " + metaData.getDatabaseProductName());
		        logger.info("Database Version: " +metaData.getDatabaseProductVersion());
		        
		        
		        bulkLoad = DDBulkLoadFactory.getInstance(sourceCon);
		        //导出数据到CSV
		       
		       // String logFile = mkLogPath+"/"+tableName+"-_-exp_hload.log";
		        FileUtils.deleteFile(mkLogPath);
		        bulkLoad.setLogFile(mkLogPath);
		        bulkLoad.setCodePage(strFileCharacter);
		        bulkLoad.setTableName(tableowner+"."+tableName);
		        //设置导出文件分隔符
		        bulkLoad.setBulkLoadFieldDelimiter(DBRetMessage.fileSeparator);
		        
		        FileUtils.deleteFile(projectPath+"/"+tableName+".csv");
		        
		        FileUtils.deleteFile(projectPath+"/"+tableName+".xml");
		        bulkLoad.export(projectPath+"/"+tableName+".csv");
		        
		        DBRetMessage dbRetMessage = readLogFile( mkLogPath, "UTF-8");
		        
		        String message = dbRetMessage.getMessage();
		        long sucTotal = dbRetMessage.getSuccessExportedTotal();//成功的数据
		        long failedTotal = dbRetMessage.getFailedExportTotal();//失败的数据
		        long proTotal = dbRetMessage.getProcessedTotal();//读取的数据
		        FileUtils.deleteFile(mkLogPath);
		        if(proTotal!=0 && sucTotal==proTotal){
		        	logger.info(tableName+"导出成功!"+sucTotal+"条!");
		        	
		        }else{
		        	logger.error(tableName+"导出失败!失败条数:"+failedTotal+"条!错误信息:"+message);
		        	throw new Exception(message);
		        }
		        
		        long endTime = System.currentTimeMillis();    //获取结束时间
		         logger.info(projectPath+"/"+tableName+".csv生成完成!程序运行时间：" + (endTime - startTime)/1000 + "s   "+(endTime - startTime)+"ms   "); //输出程序运行时间
		         return dbRetMessage;
		}catch(SQLException e){
			e.printStackTrace();
			throw e;
		}finally{

        	logger.info("关闭资源!!");
        	if(null != bulkLoad ){
        		bulkLoad.close();
	        	bulkLoad = null;
        	}
        	
        	try {
				if(null!=stmt ){
					stmt.close();
					 stmt = null;
				}
			} catch (SQLException e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
			}
    		
		}
       
	}
	
	//文件入库
	public static DBRetMessage fileToDb(Connection targetCon,
			TableTask tableTask,String mkFilePath,String mkLogPath,String strFileCharacter) throws Exception{
		logger.info(tableTask.getTableName()+"文件入库开始!");
		long startTime = System.currentTimeMillis();    //获取开始时间
		String tableName = tableTask.getTargetTableName();//表名
		String tableOwner = tableTask.getTargetTableOwner();//表用户
		
		 //     得到工程的路径：
		//String projectPath = System.getProperty("user.dir");
		String projectPath = mkFilePath;
		
		logger.info("工程路径:"+projectPath);
		
		DDBulkLoad bulkLoad = null;
		Statement stmt = null;
		try{
			 stmt = targetCon.createStatement(); 
		        // Verify the Connection
		        logger.info("连接成功!");
		        DatabaseMetaData metaData = targetCon.getMetaData();
		        logger.info("Database Name: " + metaData.getDatabaseProductName());
		        logger.info("Database Version: " +metaData.getDatabaseProductVersion());
		        
		        bulkLoad = DDBulkLoadFactory.getInstance(targetCon);
		        //设置导出文件分隔符
		        bulkLoad.setBulkLoadFieldDelimiter(DBRetMessage.fileSeparator);
		         //结束导出
		         //导入数据
		        
		      //  String logFile = mkLogPath+"/"+tableName+"-_-imp_hload.log";
		        FileUtils.deleteFile(mkLogPath);
		        bulkLoad.setLogFile(mkLogPath);
		        bulkLoad.setCodePage(strFileCharacter);
		         bulkLoad.setTableName(tableOwner+"."+tableName);
		         
		         logger.info(mkFilePath+"/"+tableName+"-_-out.csv入库到:"+tableOwner+"."+tableName);
		         bulkLoad.load(tableName+"-_-out.csv");
		         
		         DBRetMessage dbRetMessage = readLogFile( mkLogPath, "UTF-8");
		         String message = dbRetMessage.getMessage();
			        long sucTotal = dbRetMessage.getSuccessTotal();//成功的数据
			        long failedTotal = dbRetMessage.getFailedTotal();//失败的数据
			        long readTotal = dbRetMessage.getReadTotal();//读取的数据
			        FileUtils.deleteFile(mkLogPath);
			        if(readTotal!=0 && sucTotal==readTotal){
			        	logger.info(tableOwner+"."+tableName+"导入成功!"+sucTotal+"条!");
			        }else{
			        	logger.error(tableOwner+"."+tableName+"导入失败!失败条数:"+failedTotal+"条!错误信息:"+message);
			        	throw new Exception(message);
			        }
		         
		         logger.info(projectPath+"/"+tableName+"-_-out.csv导入完成!");
		         
		         //结束导入
		         long endTime = System.currentTimeMillis();    //获取结束时间
		         logger.info(tableName+".csv导入完成!程序运行时间：" + (endTime - startTime)/1000 + "s   "+(endTime - startTime)+"ms   "); //输出程序运行时间
		        return dbRetMessage;
		}catch(SQLException e){
			logger.error(e);
			throw e;
		}finally{

        	logger.info("关闭资源!!");
        	if(null != bulkLoad ){
        		bulkLoad.close();
	        	bulkLoad = null;
        	}
        	
        	try {
				if(null!=stmt ){
					stmt.close();
					 stmt = null;
				}
			} catch (SQLException e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
			}
    		
		}
       
	}
	
	/**
	 * 文件到文件脱敏
	 * @throws Exception 
	 */
	public static void fileToFile(TableTask tableTask, List<TableColumnsTask> colslist,String rulesPath,
			String interfaceUrl,String mkFilePath,String mkLogPath,String strFileCharacter,String target_fileSeparator,String target_file_path) throws Exception{

		logger.info(tableTask.getTableName()+"文件到文件脱敏开始!");
		long startTime = System.currentTimeMillis();    //获取开始时间
		RetMsg  retMsg = new RetMsg();//返回信息
		String sourceFilePath = tableTask.getTableName();
		
		String fileSeparator= DBRetMessage.fileSeparator;
		
		if(null == target_fileSeparator){
			target_fileSeparator = DBRetMessage.fileSeparator;
		}
		
		if(strFileCharacter.equals("database")){
			strFileCharacter="GBK";
		}
		
		
		Helper helper = new Helper();//帮助类
		tableTask.setStartDate(null);
		
		String skipDirtyData = tableTask.getSkipDirtyData();//是否跳过脏数据
		
		logger.info(sourceFilePath+"线程启动!脏数据是否开启::"+skipDirtyData);
		logger.info("算法rulesPath=:"+rulesPath+"||接口interfaceUrl=:"+interfaceUrl);
		
		fileSeparator = FileUtils.getFileSeparator(fileSeparator);//获取源分隔符,特殊处理下.
		
		target_fileSeparator = FileUtils.getFileSeparator(target_fileSeparator);//获取目标分割符,特殊处理下
		
		target_fileSeparator = target_fileSeparator.replace("\\|","|");
		
		//String target_file_path = mkFilePath;//StringUtils.getNewFilePath(this.targetDef.getFilePath());//获取目标路径
		
		if(null == target_file_path){
			target_file_path = mkFilePath;
		}
		
		String source_file_path = mkFilePath;
		
		//TableTaskManager.updateNullTableTaskEndDate(this.table_id);//表任务结束时间设置称空!
		//TableTaskManager.updateTableTaskStatus(this.table_id, 3);//表任务状态设置称3执行中
		//TableTaskManager.updateTableTaskStartDate(this.table_id, new Date());//表任务开始时间
		
		MaskingInfo maskingInfo = null;//算法信息
		
		try {
			maskingInfo = helper.getRuleAssigns(rulesPath,interfaceUrl,tableTask.getTableId());//获取脱敏信息:算法及脱敏列s
		} catch (IOException e2) {
			retMsg.setRetCode("9972");
			retMsg.setRetMessage("获取算法信息异常:"+e2.getMessage());
			logger.error(sourceFilePath+"线程retCode=9972;retMessage"+"获取算法信息异常:"+e2.getMessage());
			//updateTableTaskStatus( retMsg, tableTask);//更新表任务状态
			throw new Exception(sourceFilePath+"线程retCode=9972;retMessage"+"获取算法信息异常:"+e2.getMessage());
		}
		
		String retCode = maskingInfo.getRetCode();
		String retMessage = maskingInfo.getRetMessage();
		
		if(!"0000".equals(retCode)){
			retMsg.setRetCode(retCode);
			retMsg.setRetMessage(retMessage);
			logger.error(sourceFilePath+"线程获取算法异常:retCode="+retCode+";retMessage="+retMessage);
			//updateTableTaskStatus( retMsg, tableTask);//更新表任务状态
			throw new Exception(sourceFilePath+"线程获取算法异常:retCode="+retCode+";retMessage="+retMessage);
		}
		
		List<String> colNames = (List<String>)maskingInfo.getMaskCols();
		
		
		 if(null!=colNames && colNames.size()>=1){
			 for( String col1:colNames){
				 logger.info("敏感列==:"+col1);
			 }
		 }else{
			 logger.info("敏感列为空!!!");
		 }
		
		JavaClassReaderInterface[] clReader= (JavaClassReaderInterface[])maskingInfo.getClReaders();
		
		 String cols= "";//列信息
			
		//有列名   按文件中的列信息获取
		//3.脱敏执行
		 
		 String[] colnames = list2Array(colslist);
		 
		 if(null!=colnames && colnames.length>=1){
			 for( String col:colnames){
				 logger.info("文件列==:"+col);
			 }
		 }else{
			 logger.info("文件列为空!!!");
		 }
		
		 /* try {
			cols =  FileUtils.getfileColsByPath(sourceFilePath,this.fileHeader, this.fileSuffix, this.strFileCharacter, fileSeparator);
			logger.debug(">>cols>>::"+cols);
		} catch (Exception e) {
			 logger.error(sourceFilePath+"线程retCode=9982;retMessage=获取列信息异常:"+e.getMessage());
			 retMsg.setRetCode("9982");
			 retMsg.setRetMessage("获取列信息异常:"+e.getMessage());
			 updateTableTaskStatus( retMsg, tableTask);//更新表任务状态
			return;
		}
		  
		  if(null==cols || cols.trim().length()<=0){
			  logger.info(sourceFilePath+"线程retCode=0001;retMessage=导入完成,文件内容为空!");
				 retMsg.setRetCode("0001");
				 retMsg.setRetMessage("导入完成,文件内容为空!");
				 updateTableTaskStatus( retMsg, tableTask);//更新表任务状态
				return;
		  }
			
		  String[]  colnames=cols.split(fileSeparator,-1);//替换掉每行的回车符及分割字段   
*/
		  //=-=======================获取文件数据===========end===========
		  BufferedInputStream bis = null;
		  BufferedReader reader   = null;
		 // FileWriter fw = null;
		  InputStreamReader inputStreamReader = null;
		  
		  
		  FileUtils.copyFile(target_file_path+"/"+tableTask.getTableName()+".xml",target_file_path+"/"+tableTask.getTableName()+"-_-out.xml");
		  logger.info("生成的文件::"+target_file_path+"/"+tableTask.getTableName()+"-_-out.csv");
		  File f = new File(target_file_path+"/"+tableTask.getTableName()+"-_-out.csv");
		    OutputStreamWriter writer = null;
		    BufferedWriter bw = null;
		  
		  
		  int cacheSize = 0;
		  
		  String strCacheSize = ParamUtil.getParamValue("CACHESIZE");
		  
		  if(null!=strCacheSize || "".equals(strCacheSize)){
			  cacheSize=200;
		  }
		  
		  cacheSize = Integer.parseInt(strCacheSize);
		  long kLength=0L;
		  
		  
			try {
			//System.out.println("aaaaaaaaaaaa");
				logger.info("读取的文件::"+source_file_path+"/"+tableTask.getTableName()+".csv");
			   bis = new BufferedInputStream(new FileInputStream(new File(source_file_path+"/"+tableTask.getTableName()+".csv")));
			   
			 //  strFileCharacter = "GBK";
			   
				   inputStreamReader =  new InputStreamReader(bis, strFileCharacter);
				   
				   //reader  = new BufferedReader(inputStreamReader, 200 * 1024 * 1024);//200M缓存
				   reader  = new BufferedReader(inputStreamReader, cacheSize * 1024 * 1024);//200M缓存
			 
		     //  fw = new FileWriter(target_file_path+this.fileName+this.target_fileSuffix);
	           
			   OutputStream os = new FileOutputStream(f,false);
		        writer = new OutputStreamWriter(os,strFileCharacter);
		      
				bw = new BufferedWriter(writer);
			   
			   String line = "";
	            long i = 0;
				
		    int index = 0;//
		    String colName = "";
		   
		    
		  //没有header文件有列名跳过第一行数据
		    
	    	while((line = reader.readLine()) != null){
		    	 ++kLength;
		    	 if( kLength!=1){
            		 bw.write("\n");
            		 
            	 }else{
            		 logger.info("第一行内容====::"+line);
            	 }
            	String[] temp = line.split(fileSeparator,-1);
            	
            	if(colnames.length!=temp.length){
            		
            		logger.error("文件列数量与内容列数据量不一致!!!文件列数量:::"+colnames.length+"|||内容列数量::"+temp.length);
            		//列s与内容s不一致!
            		if("Y".equals(skipDirtyData)){//跳过脏数据
            			//fw.append(line);
            			//fw.append("\r\n");
            			
            			 bw.write(line);
            			// bw.write(line);
            			continue;
            		}else{
            			logger.error("不跳过脏数据!!");
            			 throw new RuntimeException("数据截取异常!列数:"+colnames.length+"实际列数:"+temp.length);
            		}
            	}
            	
            	for(int j=0;j<temp.length;j++){
            		 colName = colnames[j];
					 index = colNames.indexOf(colName);
					 
    				//	logger.info("字段["+colName+"]脱敏列序号::"+index);
					 
            		if(index>=0){
            			//脱敏
            			try {
            				
            				if(StringUtils.isTagStartEndChar(temp[j],"\"")){
            					
            				//	logger.info("字段["+colName+"]脱敏前内容为::"+temp[j]);
            				//	logger.info("字段["+colName+"]脱敏后内容为::\""+clReader[index].encrypt(
           					//		 StringUtils.subFristAndEndChar(temp[j],"\"")
           					// )+"\"");
            					
            					 bw.write("\""+clReader[index].encrypt(StringUtils.subFristAndEndChar(temp[j],"\""))+"\"");
            				}else{
            					 bw.write(clReader[index].encrypt(temp[j]));
            				}
            				
            				//fw.append(clReader[index].encrypt(temp[j]));
						} catch (Exception e) {
							e.printStackTrace();
						}
            		}
            		else{
            			 bw.write(temp[j]);
            			//fw.append(temp[j]);
            		}
            		if(j!=temp.length-1){
            			 bw.write(target_fileSeparator);
            			//fw.append(target_fileSeparator);
            		}
            	}
            	//bw.append("\r\n");
            }
	    	
		      reader.close();
		    //  fw.flush();
		      bw.append("\n");
		      bw.flush();
			  retMsg.setRetCode("0000");
			  retMsg.setRetMessage("脱敏完成");
			  
			} catch (Exception e) {
				logger.error(sourceFilePath+"线程文件脱敏异常"+e.getMessage());
				// TODO Auto-generated catch block
				retMsg.setRetCode("9999");
				retMsg.setRetMessage("文件脱敏异常"+e.getMessage());
				  throw e;
			}finally{
				
				try{
					if(null!=inputStreamReader ){
						inputStreamReader.close(); inputStreamReader=null;
					  }
					
					 if(null!=bis ){
						 bis.close(); bis=null;
					  }
					 if(null!=reader ){
						 reader.close(); reader=null;
					  }
					/* if(null!=fw ){
						 fw.close(); fw=null;
					  }*/
					 if(null!=bw ){
						 bw.close(); bw=null;
					  }
					 
					 if(null!=writer ){
						 writer.close(); writer=null;
					  }
					 
					 
				}catch(Exception e){
					
				}
				
			//	tableTask.setTargetCount(kLength);
			//	tableTask.setSourceCount(kLength);
			//	updateTableTaskStatus( retMsg, tableTask);//更新表任务状态
				
				   long endTime = System.currentTimeMillis();    //获取结束时间
				   
			       logger.info(target_file_path+"/"+tableTask.getTableName()+"-_-out.csv文件到文件脱敏结束：" + (endTime - startTime)/1000 + "s   "+(endTime - startTime)+"ms   "); //输出程序运行时间
				
			}
		
	}
	
	
	
	/**
	 * 文件到文件脱敏
	 * @throws Exception 
	 */
	public static void loadFileToFile(TableTask tableTask, List<TableColumnsTask> colslist,String rulesPath,
			String interfaceUrl,String mkFilePath,String mkLogPath,String strFileCharacter,String target_fileSeparator,String target_file_path,String fileSeparator) throws Exception{

		logger.info(tableTask.getTableName()+"文件到文件脱敏开始!");
		long startTime = System.currentTimeMillis();    //获取开始时间
		RetMsg  retMsg = new RetMsg();//返回信息
		String sourceFilePath = tableTask.getTableName();
		
		// fileSeparator= DBRetMessage.fileSeparator;
		
		target_fileSeparator = fileSeparator;
		
		if(strFileCharacter.equals("database")){
			strFileCharacter="GBK";
		}
		
		
		Helper helper = new Helper();//帮助类
		tableTask.setStartDate(null);
		
		String skipDirtyData = tableTask.getSkipDirtyData();//是否跳过脏数据
		
		logger.info(sourceFilePath+"线程启动!脏数据是否开启::"+skipDirtyData);
		logger.info("算法rulesPath=:"+rulesPath+"||接口interfaceUrl=:"+interfaceUrl);
		
		fileSeparator = FileUtils.getFileSeparator(fileSeparator);//获取源分隔符,特殊处理下.
		
		target_fileSeparator = FileUtils.getFileSeparator(target_fileSeparator);//获取目标分割符,特殊处理下
		
		target_fileSeparator = target_fileSeparator.replace("\\|","|");
		
		//String target_file_path = mkFilePath;//StringUtils.getNewFilePath(this.targetDef.getFilePath());//获取目标路径
		
		if(null == target_file_path){
			target_file_path = mkFilePath;
		}
		
		String source_file_path = mkFilePath;
		
		//TableTaskManager.updateNullTableTaskEndDate(this.table_id);//表任务结束时间设置称空!
		//TableTaskManager.updateTableTaskStatus(this.table_id, 3);//表任务状态设置称3执行中
		//TableTaskManager.updateTableTaskStartDate(this.table_id, new Date());//表任务开始时间
		
		MaskingInfo maskingInfo = null;//算法信息
		
		try {
			maskingInfo = helper.getRuleAssigns(rulesPath,interfaceUrl,tableTask.getTableId());//获取脱敏信息:算法及脱敏列s
		} catch (IOException e2) {
			retMsg.setRetCode("9972");
			retMsg.setRetMessage("获取算法信息异常:"+e2.getMessage());
			logger.error(sourceFilePath+"线程retCode=9972;retMessage"+"获取算法信息异常:"+e2.getMessage());
			//updateTableTaskStatus( retMsg, tableTask);//更新表任务状态
			throw new Exception(sourceFilePath+"线程retCode=9972;retMessage"+"获取算法信息异常:"+e2.getMessage());
		}
		
		String retCode = maskingInfo.getRetCode();
		String retMessage = maskingInfo.getRetMessage();
		
		if(!"0000".equals(retCode)){
			retMsg.setRetCode(retCode);
			retMsg.setRetMessage(retMessage);
			logger.error(sourceFilePath+"线程获取算法异常:retCode="+retCode+";retMessage="+retMessage);
			//updateTableTaskStatus( retMsg, tableTask);//更新表任务状态
			throw new Exception(sourceFilePath+"线程获取算法异常:retCode="+retCode+";retMessage="+retMessage);
		}
		
		List<String> colNames = (List<String>)maskingInfo.getMaskCols();
		
		
		 if(null!=colNames && colNames.size()>=1){
			 for( String col1:colNames){
				 logger.info("敏感列==:"+col1);
			 }
		 }else{
			 logger.info("敏感列为空!!!");
		 }
		
		JavaClassReaderInterface[] clReader= (JavaClassReaderInterface[])maskingInfo.getClReaders();
		
		 String cols= "";//列信息
			
		//有列名   按文件中的列信息获取
		//3.脱敏执行
		 
		 String[] colnames = list2Array(colslist);
		 
		 if(null!=colnames && colnames.length>=1){
			 for( String col:colnames){
				 logger.info("文件列==:"+col);
			 }
		 }else{
			 logger.info("文件列为空!!!");
		 }
		
		 /* try {
			cols =  FileUtils.getfileColsByPath(sourceFilePath,this.fileHeader, this.fileSuffix, this.strFileCharacter, fileSeparator);
			logger.debug(">>cols>>::"+cols);
		} catch (Exception e) {
			 logger.error(sourceFilePath+"线程retCode=9982;retMessage=获取列信息异常:"+e.getMessage());
			 retMsg.setRetCode("9982");
			 retMsg.setRetMessage("获取列信息异常:"+e.getMessage());
			 updateTableTaskStatus( retMsg, tableTask);//更新表任务状态
			return;
		}
		  
		  if(null==cols || cols.trim().length()<=0){
			  logger.info(sourceFilePath+"线程retCode=0001;retMessage=导入完成,文件内容为空!");
				 retMsg.setRetCode("0001");
				 retMsg.setRetMessage("导入完成,文件内容为空!");
				 updateTableTaskStatus( retMsg, tableTask);//更新表任务状态
				return;
		  }
			
		  String[]  colnames=cols.split(fileSeparator,-1);//替换掉每行的回车符及分割字段   
*/
		  //=-=======================获取文件数据===========end===========
		  BufferedInputStream bis = null;
		  BufferedReader reader   = null;
		 // FileWriter fw = null;
		  InputStreamReader inputStreamReader = null;
		  
		  
		//  FileUtils.copyFile(target_file_path+"/"+tableTask.getTableName()+".xml",target_file_path+"/"+tableTask.getTableName()+"-_-out.xml");
		//  logger.info("生成的文件::"+target_file_path+"/"+tableTask.getTableName()+"-_-out.csv");
		  File f = new File(target_file_path+"/"+tableTask.getTableName()+"-_-out.csv");
		    OutputStreamWriter writer = null;
		    BufferedWriter bw = null;
		  
		  
		  int cacheSize = 0;
		  
		  String strCacheSize = ParamUtil.getParamValue("CACHESIZE");
		  
		  if(null!=strCacheSize || "".equals(strCacheSize)){
			  cacheSize=200;
		  }
		  
		  cacheSize = Integer.parseInt(strCacheSize);
		  long kLength=0L;
		  
		  
			try {
			//System.out.println("aaaaaaaaaaaa");
				logger.info("读取的文件::"+source_file_path+"/"+tableTask.getTableName()+".csv");
			   bis = new BufferedInputStream(new FileInputStream(new File(source_file_path+"/"+tableTask.getTableName()+".csv")));
			   
			 //  strFileCharacter = "GBK";
			   
				   inputStreamReader =  new InputStreamReader(bis, strFileCharacter);
				   
				   //reader  = new BufferedReader(inputStreamReader, 200 * 1024 * 1024);//200M缓存
				   reader  = new BufferedReader(inputStreamReader, cacheSize * 1024 * 1024);//200M缓存
			 
		     //  fw = new FileWriter(target_file_path+this.fileName+this.target_fileSuffix);
	           
			   OutputStream os = new FileOutputStream(f,false);
		        writer = new OutputStreamWriter(os,strFileCharacter);
		      
				bw = new BufferedWriter(writer);
			   
			   String line = "";
	            long i = 0;
				
		    int index = 0;//
		    String colName = "";
		   
		    
		  //没有header文件有列名跳过第一行数据
		    
	    	while((line = reader.readLine()) != null){
		    	 ++kLength;
		    	 if( kLength!=1){
            		 bw.write("\n");
            		 
            	 }else{
            		 logger.info("第一行内容====::"+line);
            	 }
            	String[] temp = line.split(fileSeparator,-1);
            	
            	if(colnames.length!=temp.length){
            		
            		logger.error("文件列数量与内容列数据量不一致!!!文件列数量:::"+colnames.length+"|||内容列数量::"+temp.length);
            		//列s与内容s不一致!
            		if("Y".equals(skipDirtyData)){//跳过脏数据
            			//fw.append(line);
            			//fw.append("\r\n");
            			
            			 bw.write(line);
            			// bw.write(line);
            			continue;
            		}else{
            			logger.error("不跳过脏数据!!");
            			 throw new RuntimeException("数据截取异常!列数:"+colnames.length+"实际列数:"+temp.length);
            		}
            	}
            	
            	for(int j=0;j<temp.length;j++){
            		 colName = colnames[j];
					 index = colNames.indexOf(colName);
					 
    				//	logger.info("字段["+colName+"]脱敏列序号::"+index);
					 
            		if(index>=0){
            			//脱敏
            			try {
            				
            				if(StringUtils.isTagStartEndChar(temp[j],"\"")){
            					
            				//	logger.info("字段["+colName+"]脱敏前内容为::"+temp[j]);
            				//	logger.info("字段["+colName+"]脱敏后内容为::\""+clReader[index].encrypt(
           					//		 StringUtils.subFristAndEndChar(temp[j],"\"")
           					// )+"\"");
            					
            					 bw.write("\""+clReader[index].encrypt(StringUtils.subFristAndEndChar(temp[j],"\""))+"\"");
            				}else{
            					 bw.write(clReader[index].encrypt(temp[j]));
            				}
            				
            				//fw.append(clReader[index].encrypt(temp[j]));
						} catch (Exception e) {
							e.printStackTrace();
						}
            		}
            		else{
            			 bw.write(temp[j]);
            			//fw.append(temp[j]);
            		}
            		if(j!=temp.length-1){
            			 bw.write(target_fileSeparator);
            			//fw.append(target_fileSeparator);
            		}
            	}
            	//bw.append("\r\n");
            }
	    	
		      reader.close();
		    //  fw.flush();
		      bw.append("\n");
		      bw.flush();
			  retMsg.setRetCode("0000");
			  retMsg.setRetMessage("脱敏完成");
			  
			} catch (Exception e) {
				logger.error(sourceFilePath+"线程文件脱敏异常"+e.getMessage());
				// TODO Auto-generated catch block
				retMsg.setRetCode("9999");
				retMsg.setRetMessage("文件脱敏异常"+e.getMessage());
				  throw e;
			}finally{
				
				try{
					if(null!=inputStreamReader ){
						inputStreamReader.close(); inputStreamReader=null;
					  }
					
					 if(null!=bis ){
						 bis.close(); bis=null;
					  }
					 if(null!=reader ){
						 reader.close(); reader=null;
					  }
					/* if(null!=fw ){
						 fw.close(); fw=null;
					  }*/
					 if(null!=bw ){
						 bw.close(); bw=null;
					  }
					 
					 if(null!=writer ){
						 writer.close(); writer=null;
					  }
					 
					 
				}catch(Exception e){
					
				}
				
			//	tableTask.setTargetCount(kLength);
			//	tableTask.setSourceCount(kLength);
			//	updateTableTaskStatus( retMsg, tableTask);//更新表任务状态
				
				   long endTime = System.currentTimeMillis();    //获取结束时间
				   
			       logger.info(target_file_path+"/"+tableTask.getTableName()+"-_-out.csv文件到文件脱敏结束：" + (endTime - startTime)/1000 + "s   "+(endTime - startTime)+"ms   "); //输出程序运行时间
				
			}
		
	}
	
	
	//读取日志文件
	 public static DBRetMessage readLogFile(String fileName,String FILE_CHARACTER){
		   FileInputStream fi=null;
			 LineNumberReader   bufReader =null;
			 InputStreamReader is =null;
			 DBRetMessage dbRetMessage = new DBRetMessage();
			 
			 Map<String,String> retMap = new LinkedHashMap<String,String>();
			 
			try {
				logger.info(fileName);
				
				fi = new FileInputStream(fileName);
				is = new InputStreamReader(fi,FILE_CHARACTER);
				  bufReader = new LineNumberReader(is);
				   String sb = bufReader.readLine();
				   
				   logger.info("读取出来的"+sb);
				//   sb = bufReader.readLine();
				   String line="";
				int i=0;
			
				StringBuffer message = new StringBuffer();
				
				List<String> messageList = new ArrayList<String>();
				
				while((line = bufReader.readLine()) != null){
					   
					   ++i;
					//   System.out.println(">>>>>>>>>>>>>"+line);
					   
					   if(null!=line && line.split("=").length>=2 && line.indexOf("Message=")<0){
						  retMap.put(line.split("=")[0],line.split("=")[1]);
					   }
					   
					   if(line.indexOf("Total number of rows read ")>=0){
						   retMap.put("readTotal", line.split("Total number of rows read ")[1]);
					   }else if(line.indexOf("Total number of rows successfully loaded ")>=0){
						   retMap.put("successfullyTotal", line.split("Total number of rows successfully loaded ")[1]);
					   }else if(line.indexOf("Total number of rows that failed to load ")>=0){
						   retMap.put("failedTotal", line.split("Total number of rows that failed to load ")[1]);
					   }else if(line.indexOf("Total number of rows processed ")>=0){
						   retMap.put("processedTotal", line.split("Total number of rows processed ")[1]);
					   }else if(line.indexOf("Total number of rows successfully exported ")>=0){
						   retMap.put("successExportedTotal", line.split("Total number of rows successfully exported ")[1]);
					   }else if(line.indexOf("Total number of rows that failed to export ")>=0){
						   retMap.put("failedExportTotal", line.split("Total number of rows that failed to export ")[1]);
					   }
					   
					   messageList.add(line);
					   
					  /* if(line.indexOf("Message=")>=0 ){
						   message.append(line.split("=")[1]);
						   continue;
					   }else{
						   if(line.indexOf("Total number of rows read ")<0){
							   message.append(line).append("\n");
						   }
					   }
					   */
					   
					   retMap.put("Message", message.toString());
					   
				   }
				
				int jj =0;
				
				for(int j=0;j<messageList.size();j++){
					String str = messageList.get(j);
					
					if(jj>0){
						jj++;
					}
					
					if(str.indexOf("Message=")>=0){
						message.append(str.split("=")[1]).append("\n");
						jj =j;
						jj++;
						continue;
					}
					
				//	System.out.println("jj=:"+jj+"||||||||j="+j);
					
					if(jj>j && str.indexOf("Total number of rows read ")<0){
					//	System.out.println(str);
						message.append(str).append("\n");
					}
					
					if(str.indexOf("Total number of rows read ")>=0){
						jj=j;
					}
					
				}
				
				   retMap.put("Message", message.toString());
				   
			} catch (FileNotFoundException e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
			} catch (UnsupportedEncodingException e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
			} catch (IOException e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
			}finally{
				
					try {
						if(fi!=null){
							fi.close();
							fi=null;
						}
						
						if(is!=null){
							is.close();
							is=null;
						}
						
						if(bufReader!=null){
							bufReader.close();
							bufReader=null;
						}
					} catch (IOException e) {
						// TODO Auto-generated catch block
						e.printStackTrace();
					}
			}
			
			
			dbRetMessage.setErrorCode(retMap.get("Error code"));
			dbRetMessage.setFailedTotal(Long.parseLong(retMap.get("failedTotal")==null?"-1":retMap.get("failedTotal")));
			dbRetMessage.setSqlState(retMap.get("SQL state"));
			dbRetMessage.setReadTotal(Long.parseLong(retMap.get("readTotal")==null?"-1":retMap.get("readTotal")));
			dbRetMessage.setSuccessTotal(Long.parseLong(retMap.get("successfullyTotal")==null?"-1":retMap.get("successfullyTotal")));
			dbRetMessage.setFailedTotal(Long.parseLong(retMap.get("failedTotal")==null?"-1":retMap.get("failedTotal")));
			dbRetMessage.setMessage(retMap.get("Message"));
			dbRetMessage.setFailedExportTotal(Long.parseLong(retMap.get("failedExportTotal")==null?"-1":retMap.get("failedExportTotal")));
			dbRetMessage.setSuccessExportedTotal(Long.parseLong(retMap.get("successExportedTotal")==null?"-1":retMap.get("successExportedTotal")));
			dbRetMessage.setProcessedTotal(Long.parseLong(retMap.get("processedTotal")==null?"-1":retMap.get("processedTotal")));
			
		return dbRetMessage;
	 }
	 
	
	
	
	
	
	
	

	public static void main(String[] args) {
		
		String tableName = "yuw_test1";
		
		 //     得到工程的路径：
		String projectPath = System.getProperty("user.dir");
		
		logger.info("工程路径:"+projectPath);
		DDBulkLoad bulkLoad = null;
		Statement stmt = null;
		Connection conn = null;
		File csv_file = null;
		File xml_file = null;
		 try{   
	            
	            Class.forName("com.ddtek.jdbc.informix.InformixDriver");
		         // Establish the Connection
		         String url ="jdbc:datadirect:informix://172.16.1.202:6065;InformixServer=lo_demo_on;DatabaseName=source";

		         conn = DriverManager.getConnection(url, "informix", "informix");
		         stmt = conn.createStatement(); 
		         // Verify the Connection
		         logger.info("连接成功!");
		         DatabaseMetaData metaData = conn.getMetaData();
		         logger.info("Database Name: " + metaData.getDatabaseProductName());
		         logger.info("Database Version: " +metaData.getDatabaseProductVersion());
		         
		         long startTime = System.currentTimeMillis();    //获取开始时间
		         bulkLoad = DDBulkLoadFactory.getInstance(conn);
		         //导出数据到CSV
		         bulkLoad.setLogFile("D:\\informix_\\bulk_load_informix.log");
		         bulkLoad.setConfigFile("D:\\informix_\\");
		         
		         bulkLoad.setDiscardFile("D:\\informix_\\");
		         
		         bulkLoad.setTableName(tableName);
		         //设置导出文件分隔符
		         bulkLoad.setBulkLoadFieldDelimiter("ā,ā");
		         
		         csv_file = new File(projectPath+"/"+tableName+".csv");
		         
		         if(csv_file.exists()){//表内容存在
		        	 System.out.println(csv_file.getPath()+"存在!删除!");
		        	 csv_file.delete();
		         }
		         
		          xml_file = new File(projectPath+"/"+tableName+".xml");
		         
		         if(xml_file.exists()){//表结构配置信息存在
		        	 System.out.println(xml_file.getPath()+"存在!删除!");
		        	 xml_file.delete();
		         }
		         
		         
		         bulkLoad.export(tableName+".csv");
		         
		         
		         
		        
		         //结束导出
		         //导入数据
		         //bulkLoad.setLogFile("G:\\temp\\bulk_load.log");
		         //bulkLoad.setTableName("cust4_1");
		         //bulkLoad.load("1493289332918_1.csv");
		         
		         //结束导入
		         long endTime = System.currentTimeMillis();    //获取结束时间
		         logger.info("程序运行时间：" + (endTime - startTime)/1000 + "s   "+(endTime - startTime)+"ms   "); //输出程序运行时间
	        }catch (Exception e) {   
	        	logger.error(e);
	        	//System.out.println(e);
	        }finally{
	        	logger.info("关闭资源!!");
	        	if(null != bulkLoad ){
	        		bulkLoad.close();
		        	bulkLoad = null;
	        	}
	        	
	        	try {
					if(null!=stmt ){
						stmt.close();
						 stmt = null;
					}
					if(null!=conn && !conn.isClosed()){
						conn.close();
						conn = null;
					}
					
				} catch (SQLException e) {
					// TODO Auto-generated catch block
					e.printStackTrace();
				}
	    		
				if(null!=csv_file ){
					 csv_file = null;
				}
	    		
				if(null!=xml_file ){
					 xml_file = null;
				}
	    		
	        }   
	}

	/**
	 * list 转 数组
	 * @param list
	 * @return
	 */
	public static String[] list2Array(List<TableColumnsTask> list){
		
		String[] arry = null;
		if(null!=list && list.size()>=1){
		
			arry = new String[list.size()];
			
			for(int i=0;i<list.size();i++){
				TableColumnsTask tableColumnsTask = list.get(i);
				arry[i]=tableColumnsTask.getColumnName();
			}
			
		}
		
		return arry;
	}
	
	public static long fileToMaskingFile(TableTask tableTask, List<TableColumnsTask> colslist,String rulesPath,
			String interfaceUrl,String mkFilePath,String mkLogPath,String strFileCharacter,
			String target_fileSeparator,String target_file_path,String fileSuffix,String header,String merge) throws Exception{

		
		
		String fileSeparator= DBRetMessage.fileSeparator;
		
		if(null == target_fileSeparator){
			target_fileSeparator = DBRetMessage.fileSeparator;
		}
		
		fileSeparator = FileUtils.getFileSeparator(fileSeparator);//获取源分隔符,特殊处理下.
		
		target_fileSeparator = FileUtils.getFileSeparator(target_fileSeparator);//获取目标分割符,特殊处理下
		
		target_fileSeparator = target_fileSeparator.replace("\\"+"|","|");
		
		if("\\|".equals(target_fileSeparator)){
			target_fileSeparator = "|";
		}
		
		//Y:有头文件，N无头文件有列名，T无头文件无列名
		StringBuffer data = new StringBuffer();
		
		if(null!=colslist && colslist.size()>=1){
			
			for(TableColumnsTask TableColumnsTask:colslist){
				data.append(TableColumnsTask.getColumnName()).append(target_fileSeparator);
			}
			
			data.substring(0, data.length()-target_fileSeparator.length());
			logger.info("头文件内容==:"+data);
		}
		
		
		
		logger.info(tableTask.getTableName()+"文件到文件脱敏开始!");
		long startTime = System.currentTimeMillis();    //获取开始时间
		RetMsg  retMsg = new RetMsg();//返回信息
		String sourceFilePath = tableTask.getTableName();
		
		
		if(strFileCharacter.equals("database")){
			strFileCharacter="GBK";
		}
		
		logger.info("strFileCharacter ="+strFileCharacter);
		Helper helper = new Helper();//帮助类
		tableTask.setStartDate(null);
		
		String skipDirtyData = tableTask.getSkipDirtyData();//是否跳过脏数据
		
		logger.info(sourceFilePath+"线程启动!脏数据是否开启::"+skipDirtyData);
		logger.info("算法rulesPath=:"+rulesPath+"||接口interfaceUrl=:"+interfaceUrl);
		
		//String target_file_path = mkFilePath;//StringUtils.getNewFilePath(this.targetDef.getFilePath());//获取目标路径
		
		if(null == target_file_path){
			target_file_path = mkFilePath;
		}
		
		String source_file_path = mkFilePath;
		
		//TableTaskManager.updateNullTableTaskEndDate(this.table_id);//表任务结束时间设置称空!
		//TableTaskManager.updateTableTaskStatus(this.table_id, 3);//表任务状态设置称3执行中
		//TableTaskManager.updateTableTaskStartDate(this.table_id, new Date());//表任务开始时间
		
		MaskingInfo maskingInfo = null;//算法信息
		
		try {
			maskingInfo = helper.getRuleAssigns(rulesPath,interfaceUrl,tableTask.getTableId());//获取脱敏信息:算法及脱敏列s
		} catch (IOException e2) {
			retMsg.setRetCode("9972");
			retMsg.setRetMessage("获取算法信息异常:"+e2.getMessage());
			logger.error(sourceFilePath+"线程retCode=9972;retMessage"+"获取算法信息异常:"+e2.getMessage());
			//updateTableTaskStatus( retMsg, tableTask);//更新表任务状态
			throw new Exception(sourceFilePath+"线程retCode=9972;retMessage"+"获取算法信息异常:"+e2.getMessage());
		}
		
		String retCode = maskingInfo.getRetCode();
		String retMessage = maskingInfo.getRetMessage();
		
		if(!"0000".equals(retCode)){
			retMsg.setRetCode(retCode);
			retMsg.setRetMessage(retMessage);
			logger.error(sourceFilePath+"线程获取算法异常:retCode="+retCode+";retMessage="+retMessage);
			//updateTableTaskStatus( retMsg, tableTask);//更新表任务状态
			throw new Exception(sourceFilePath+"线程获取算法异常:retCode="+retCode+";retMessage="+retMessage);
		}
		
		List colNames = (List)maskingInfo.getMaskCols();
		JavaClassReaderInterface[] clReader= (JavaClassReaderInterface[])maskingInfo.getClReaders();
		
		 String cols= "";//列信息
			
		//有列名   按文件中的列信息获取
		//3.脱敏执行
		 
		 String[] colnames = list2Array(colslist);
		 
		 
		 /* try {
			cols =  FileUtils.getfileColsByPath(sourceFilePath,this.fileHeader, this.fileSuffix, this.strFileCharacter, fileSeparator);
			logger.debug(">>cols>>::"+cols);
		} catch (Exception e) {
			 logger.error(sourceFilePath+"线程retCode=9982;retMessage=获取列信息异常:"+e.getMessage());
			 retMsg.setRetCode("9982");
			 retMsg.setRetMessage("获取列信息异常:"+e.getMessage());
			 updateTableTaskStatus( retMsg, tableTask);//更新表任务状态
			return;
		}
		  
		  if(null==cols || cols.trim().length()<=0){
			  logger.info(sourceFilePath+"线程retCode=0001;retMessage=导入完成,文件内容为空!");
				 retMsg.setRetCode("0001");
				 retMsg.setRetMessage("导入完成,文件内容为空!");
				 updateTableTaskStatus( retMsg, tableTask);//更新表任务状态
				return;
		  }
			
		  String[]  colnames=cols.split(fileSeparator,-1);//替换掉每行的回车符及分割字段   
*/
		  //=-=======================获取文件数据===========end===========
		  BufferedInputStream bis = null;
		  BufferedReader reader   = null;
		 // FileWriter fw = null;
		  InputStreamReader inputStreamReader = null;
		  
		  String targetFilePath = target_file_path+"/"+tableTask.getTableOwner()+"/";
		  if(!"Y".equalsIgnoreCase(merge)){
			  targetFilePath = target_file_path+"/"+tableTask.getTableOwner()+"/"+tableTask.getTableName()+"/";
		  }
		  //创建目录
		  FileUtils.mkDir(targetFilePath);
		  
		  
		  if("Y".equals(header) && org.springframework.util.StringUtils.isEmpty(fileSuffix)){
				String path=targetFilePath+"/"+tableTask.getTableName()+".header";
				
				FileUtils.saveFile( path, data.toString());
			
			}
		  
		 
		  logger.info("生成的文件::"+targetFilePath+"/"+tableTask.getTableName()+StringUtils.getFileSuffix(fileSuffix));
		  File f = new File(targetFilePath+tableTask.getTableName()+""+StringUtils.getFileSuffix(fileSuffix));
		  
		//  FileUtils.copyFile(source_file_path+"/"+tableTask.getTableName()+".xml",targetFilePath+tableTask.getTableName()+fileSuffix+".xml");
		  
		    OutputStreamWriter writer = null;
		    BufferedWriter bw = null;
		  
		  int cacheSize = 0;
		  
		  String strCacheSize = ParamUtil.getParamValue("CACHESIZE");
		  
		  if(null!=strCacheSize || "".equals(strCacheSize)){
			  cacheSize=200;
		  }
		  
		  cacheSize = Integer.parseInt(strCacheSize);
		  //cacheSize=20;
		  long kLength=0L;
		  
		  
			try {
			//System.out.println("aaaaaaaaaaaa");
				logger.info("读取的文件::"+source_file_path+"/"+tableTask.getTableName()+".csv");
			   bis = new BufferedInputStream(new FileInputStream(new File(source_file_path+"/"+tableTask.getTableName()+".csv")));
			   
				   inputStreamReader =  new InputStreamReader(bis, strFileCharacter);
				   
				   //reader  = new BufferedReader(inputStreamReader, 200 * 1024 * 1024);//200M缓存
				   reader  = new BufferedReader(inputStreamReader, cacheSize * 1024 * 1024);//200M缓存
			 
		     //  fw = new FileWriter(target_file_path+this.fileName+this.target_fileSuffix);
	           
			   OutputStream os = new FileOutputStream(f,false);
		        writer = new OutputStreamWriter(os,strFileCharacter);
		      
				bw = new BufferedWriter(writer);
				
				if("N".equals(header)){
					bw.write(data.toString()+"\n");
				}
				
			   String line = "";
	            long i = 0;
				
		    int index = 0;//
		    String colName = "";
		   
		    
		  //没有header文件有列名跳过第一行数据
		    
	    	while((line = reader.readLine()) != null){
		    	 ++kLength;
		    	 if( kLength!=1){
            		 bw.write("\n");
            	 }
            	String[] temp = line.split(fileSeparator,-1);
            	
            	if(colnames.length!=temp.length){
            		//列s与内容s不一致!
            		if("Y".equals(skipDirtyData)){//跳过脏数据
            			//fw.append(line);
            			//fw.append("\r\n");
            			
            			 bw.write(line);
            			// bw.write(line);
            			continue;
            		}else{
            			logger.error("不跳过脏数据!!");
            			 throw new RuntimeException("数据截取异常!列数:"+colnames.length+"实际列数:"+temp.length);
            		}
            	}
            	
            	for(int j=0;j<temp.length;j++){
            		 colName = colnames[j];
					 index = colNames.indexOf(colName);
            		
            		if(index>=0){
            			//脱敏
            			try {
//            				logger.info("colName="+colName+" ,val="+temp[j]);
//            				logger.info("colName="+colName+" ,enc="+clReader[index].encrypt( StringUtils.subFristAndEndChar(temp[j],"\"") ));
            				if(StringUtils.isTagStartEndChar(temp[j],"\"")){
            					 bw.write("\""+clReader[index].encrypt(
            							 
            							 StringUtils.subFristAndEndChar(temp[j],"\"")
            					 )+"\"");
            				}else{
            					 bw.write(clReader[index].encrypt(temp[j]));
            				}
            				
            				//fw.append(clReader[index].encrypt(temp[j]));
						} catch (Exception e) {
							e.printStackTrace();
						}
            		}
            		else{
            			 bw.write(temp[j]);
            			//fw.append(temp[j]);
            		}
            		if(j!=temp.length-1){
            			 bw.write(target_fileSeparator);
            			//fw.append(target_fileSeparator);
            		}
            	}
            	//bw.append("\r\n");
            }
	    	
		      reader.close();
		    //  fw.flush();
		      bw.append("\n");
		      bw.flush();
			  retMsg.setRetCode("0000");
			  retMsg.setRetMessage("脱敏完成");
			  return kLength;
			  
			} catch (Exception e) {
				logger.error(sourceFilePath+"线程文件脱敏异常"+e.getMessage());
				// TODO Auto-generated catch block
				retMsg.setRetCode("9999");
				retMsg.setRetMessage("文件脱敏异常"+e.getMessage());
				  throw e;
			}finally{
				
				try{
					if(null!=inputStreamReader ){
						inputStreamReader.close(); inputStreamReader=null;
					  }
					
					 if(null!=bis ){
						 bis.close(); bis=null;
					  }
					 if(null!=reader ){
						 reader.close(); reader=null;
					  }
					/* if(null!=fw ){
						 fw.close(); fw=null;
					  }*/
					 if(null!=bw ){
						 bw.close(); bw=null;
					  }
					 
					 if(null!=writer ){
						 writer.close(); writer=null;
					  }
					 
					 
				}catch(Exception e){
					
				}
				
			//	tableTask.setTargetCount(kLength);
			//	tableTask.setSourceCount(kLength);
			//	updateTableTaskStatus( retMsg, tableTask);//更新表任务状态
				
				   long endTime = System.currentTimeMillis();    //获取结束时间
				   
			       logger.info(target_file_path+"/"+tableTask.getTableName()+"-_-out.csv文件到文件脱敏结束：" + (endTime - startTime)/1000 + "s   "+(endTime - startTime)+"ms   "); //输出程序运行时间
				
			}
		
	
	}
		
	
	/**
	 * 
	 * 文件到文件脱敏
	 * 
	 * @param tableTask
	 * @param colslist
	 * @param rulesPath
	 * @param interfaceUrl
	 * @param mkFilePath
	 * @param mkLogPath
	 * @param strFileCharacter
	 * @param target_fileSeparator
	 * @param target_file_path
	 * @throws Exception
	 */
	public static long fileToMaskingFile(TableTask tableTask, List<TableColumnsTask> colslist,String rulesPath,
			String interfaceUrl,String mkFilePath,String mkLogPath,String strFileCharacter,
			String target_fileSeparator,String target_file_path,String fileSuffix,String header) throws Exception{
			
		return fileToMaskingFile(tableTask, colslist,rulesPath,
				interfaceUrl,mkFilePath,mkLogPath,strFileCharacter,
				target_fileSeparator,target_file_path,fileSuffix,header,"");
	}
	
	
	
	//文件入库
	public static DBRetMessage mysqlFileToDb(Connection targetCon,
			TableTask tableTask,String mkFilePath,String mkLogPath,String strFileCharacter) throws Exception{
		logger.info(tableTask.getTableName()+"文件入库开始!");
		long startTime = System.currentTimeMillis();    //获取开始时间
		String tableName = tableTask.getTargetTableName();//表名
		String tableOwner = tableTask.getTargetTableOwner();//表用户
		
		 //     得到工程的路径：
		//String projectPath = System.getProperty("user.dir");
		String projectPath = mkFilePath;
		
		logger.info("工程路径:"+projectPath);
		
		DDBulkLoad bulkLoad = null;
		Statement stmt = null;
		try{
			 stmt = targetCon.createStatement(); 
		        // Verify the Connection
		        logger.info("连接成功!");
		        DatabaseMetaData metaData = targetCon.getMetaData();
		        logger.info("Database Name: " + metaData.getDatabaseProductName());
		        logger.info("Database Version: " +metaData.getDatabaseProductVersion());
		        
		        bulkLoad = DDBulkLoadFactory.getInstance(targetCon);
		        //设置导出文件分隔符
		        bulkLoad.setBulkLoadFieldDelimiter(DBRetMessage.fileSeparator);
		         //结束导出
		         //导入数据
		        
		      //  String logFile = mkLogPath+"/"+tableName+"-_-imp_hload.log";
		        FileUtils.deleteFile(mkLogPath);
		        bulkLoad.setLogFile(mkLogPath);
		        bulkLoad.setCodePage(strFileCharacter);
		         bulkLoad.setTableName(tableOwner+"."+tableName);
		         
		         logger.info(mkFilePath+"/"+tableName+"-_-out.csv入库到:"+tableOwner+"."+tableName);
		         bulkLoad.load(tableName+"-_-out.csv");
		         
		         DBRetMessage dbRetMessage = readLogFile( mkLogPath, "UTF-8");
		         String message = dbRetMessage.getMessage();
			        long sucTotal = dbRetMessage.getSuccessTotal();//成功的数据
			        long failedTotal = dbRetMessage.getFailedTotal();//失败的数据
			        long readTotal = dbRetMessage.getReadTotal();//读取的数据
			        FileUtils.deleteFile(mkLogPath);
			        if(readTotal!=0 && sucTotal==readTotal){
			        	logger.info(tableOwner+"."+tableName+"导入成功!"+sucTotal+"条!");
			        }else{
			        	logger.error(tableOwner+"."+tableName+"导入失败!失败条数:"+failedTotal+"条!错误信息:"+message);
			        	throw new Exception(message);
			        }
		         
		         logger.info(projectPath+"/"+tableName+"-_-out.csv导入完成!");
		         
		         //结束导入
		         long endTime = System.currentTimeMillis();    //获取结束时间
		         logger.info(tableName+".csv导入完成!程序运行时间：" + (endTime - startTime)/1000 + "s   "+(endTime - startTime)+"ms   "); //输出程序运行时间
		        return dbRetMessage;
		}catch(SQLException e){
			logger.error(e);
			throw e;
		}finally{

        	logger.info("关闭资源!!");
        	if(null != bulkLoad ){
        		bulkLoad.close();
	        	bulkLoad = null;
        	}
        	
        	try {
				if(null!=stmt ){
					stmt.close();
					 stmt = null;
				}
			} catch (SQLException e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
			}
    		
		}
       
	}
	
	
	
}
