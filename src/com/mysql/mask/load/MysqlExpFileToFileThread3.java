package com.mysql.mask.load;

import java.io.BufferedInputStream;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.LineNumberReader;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.util.Date;
import java.util.List;
import java.util.concurrent.CountDownLatch;

import org.apache.derby.iapi.types.Like;
import org.apache.log4j.Logger;

import com.core.mask.HloadUtils;
import com.core.mask.TableTaskManager;
import com.core.pool.ThreadPool;
import com.core.scan.MaskingInfo;
import com.core.utils.DBUtils;
import com.core.utils.FileUtils;
import com.core.utils.Helper;
import com.core.utils.RetMsg;
import com.core.utils.StringUtils;
import com.zhhr.dao.TableTaskMapper;
import com.zhhr.dao.TaskMapper;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.entity.TaskHis;
import com.zhhr.entity.Users;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.SpringUtil;
import com.zhhr.util.TaskHisUtil;

import beans.JavaClassReaderInterface;

/**
 * @author yuwei
 * 库到文件
 *excle文件脱敏线程
 *Jan 2, 2017 3:44:59 PM
 */
@SuppressWarnings({"unused","rawtypes"})
public class MysqlExpFileToFileThread3 implements Runnable{

	private static Logger logger = Logger.getLogger(MysqlExpFileToFileThread3.class);  
	
	Logger noMaskingLog = Logger.getLogger("noMaskingLog");  
	
	private Task task = null;
	
	private ThreadPool pool =null;
	
	private Users users = null;//用户信息
	
	private SourceTargetDef sourceDef = null;//源信息
	
	private SourceTargetDef targetDef = null;//目标信息
	
	
	String fileHeader;//文件头文件Y:有头文件，N无头文件有列名，T无头文件无列名
	String target_fileHeader;//
//	String fileSuffix;//文件后缀
	String fileSeparator;//文件分隔符
	int thread_num;//线程数
	String sourceFilePath;//源文件全路径
	String targetId;//目标ID
//	String selectSql;//查询sql
//	String insertSql;//插入sql
	String strFileCharacter;
	String fileName;
	List cols;//列信息
	
	long submitRate = 10000L;//提交数
	
	int truncateTag;//清空目标标识[清除目标：1清除；2不清除]
	
	String rulesPath = null;//算法路径
	String interfaceUrl = null;//接口类路径
	
	String table_id = null;//表id
	
	String target_fileSeparator = null;//目标文件分隔符
	
	String fileSuffix = null;//源文件后缀
	String target_fileSuffix = null;//目标文件后缀
	
	TableTask tableTask =null;
	
	private String dbVersion = null;
	
	private String zizengCharColName  = null;
	
	private CountDownLatch downLatch ;
	
	
	/**
	 * 
	 * @param thread_num 线程数
	 * @param sourceFilePath源文件全路径
	 * @param targetId目标ID
	 * @param selectSql查询sql
	 * @param insertSql插入sql
	 * @param fileHeader文件头文件Y:有头文件，N无头文件有列名，T无头文件无列名
	 * @param fileSeparator文件分隔符
	 * @param strFileCharacter文件字符集
	 * @param fileName文件名称
	 * @param rulesPath 算法目录
	 * @param rulesMap  敏感信息-算法<敏感信息id,算法名称>
	 * @param maskColsList脱敏列list
	 */	
	
	public MysqlExpFileToFileThread3(int thread_num,String sourceFilePath,
			String fileName,List cols,Task task,
			String rulesPath,String interfaceUrl,
			String table_id,TableTask tableTask,String dbVersion,CountDownLatch latch,
			String zizengCharColName,ThreadPool pool,SourceTargetDef targetDef
			){
		
		this.thread_num = thread_num;
		this.sourceFilePath  = sourceFilePath;
		this.targetId = task.getTargetId();
		this.fileName = fileName;
		this.truncateTag = task.getTruncatetgtdata();
		this.cols = cols;
		this.task = task;
		this.rulesPath = rulesPath;
		this.interfaceUrl = interfaceUrl;
		this.table_id = table_id;
		this.tableTask = tableTask;
		this.submitRate =tableTask.getSubmitNumber();
		this.dbVersion = dbVersion;
		this.zizengCharColName = zizengCharColName;
		this.downLatch = latch;
		this.pool = pool;
		this.targetDef = targetDef;
	}
	
	@Override
	public void run() {
		try{
		RetMsg  retMsg = new RetMsg();//返回信息
		
		Helper helper = new Helper();//帮助类
		//this.tableTask.setStartDate(null);
		
		String skipDirtyData = this.tableTask.getSkipDirtyData();//是否跳过脏数据
		
		///home/zhouyy/mysql_export_path/6306f13579fa42fa8e36b79d8cf51ae2/
		
	
		
		////home/zhouyy/mysql_export_path/6306f13579fa42fa8e36b79d8cf51ae2/test15g/test3/test3.spl_0000
		
		String targetPath = this.targetDef.getFilePath();
		///home/zhouyy/mysqlFileT/
		String owner = this.tableTask.getTableOwner();
		String tableName = this.tableTask.getTableName();
		String sourcePath = this.sourceFilePath.replace("//","/");
		///home/zhouyy/mysql_export_path//6306f13579fa42fa8e36b79d8cf51ae2//test15g/test3/
		
	//	this.fileName = this.fileName.replace(sourcePath, targetPath+owner+"/"+tableName+"/");
		
		
		String targetFileName = this.fileName.replace(sourcePath, targetPath+owner+"/"+tableName+"/");
		
		targetFileName = targetFileName.replace(".spl","-_-");
		
		String targetPath2 = FileUtils.getLastDirectoryByFilePath(targetFileName,"");
		
		
		//FileUtils.createNewFile(this.fileName);
		
		
		logger.info(this.fileName+"线程"+this.thread_num+"启动!脏数据是否开启::"+skipDirtyData);
		
		logger.info(this.fileName+"线程"+this.thread_num+"启动!sourceFilePath:"+this.sourceFilePath);
		
		
		logger.info(this.fileName+"线程"+this.thread_num+"启动!targetFilePath:"+this.targetDef.getFilePath());
		
		logger.info(this.fileName+"线程"+this.thread_num+"启动!targetFileSeparator:"+this.targetDef.getFileSeparator());
		
		
		logger.info("算法rulesPath=:"+this.rulesPath+"||接口interfaceUrl=:"+this.interfaceUrl);
		this.fileSeparator = "0x03";
//		if(this.dbVersion!=null && this.dbVersion.contains("v8"))
//			this.fileSeparator = ",";

		
		String MYSQL_EXP_LOAD_SPLIT_TAG = ParamUtil.getParamValue("MYSQL_EXP_LOAD_SPLIT_TAG");
		MYSQL_EXP_LOAD_SPLIT_TAG = 
(null == MYSQL_EXP_LOAD_SPLIT_TAG || "".equals(MYSQL_EXP_LOAD_SPLIT_TAG.trim()))?"0x03":MYSQL_EXP_LOAD_SPLIT_TAG;
		
		this.fileSeparator = FileUtils.getExpLoadFileSeparator(MYSQL_EXP_LOAD_SPLIT_TAG);//获取源分隔符,特殊处理下.
		
		
		//this.fileSeparator = this.fileSeparator+"zhhr"+this.fileSeparator;
		
		this.target_fileSeparator = FileUtils.getExpLoadFileSeparator(this.targetDef.getFileSeparator());
		
	//	this.target_fileSeparator = this.target_fileSeparator.replace("\\|","|");
		
		String target_file_path = StringUtils.getNewFilePath(this.sourceFilePath);//获取目标路径
		logger.info("目标文件==："+this.fileName+".enc");
		
//		TableTaskManager.updateNullTableTaskEndDate(this.table_id);//表任务结束时间设置称空!
//		TableTaskManager.updateTableTaskStatus(this.table_id, 3);//表任务状态设置称3执行中
//		TableTaskManager.updateTableTaskStartDate(this.table_id, new Date());//表任务开始时间
		
		MaskingInfo maskingInfo = null;//算法信息
		
		try {
			maskingInfo = helper.getExpLoadRuleAssigns(this.rulesPath,this.interfaceUrl,this.table_id,this.zizengCharColName);//获取脱敏信息:算法及脱敏列s
		} catch (IOException e2) {
			retMsg.setRetCode("9972");
			retMsg.setRetMessage("获取算法信息异常:"+e2.getMessage());
			logger.error(this.sourceFilePath+"线程"+this.thread_num+"retCode=9972;retMessage"+"获取算法信息异常:"+e2.getMessage());
			//updateTableTaskStatus( retMsg, this.tableTask);//更新表任务状态
			return ;
		}
		
		  try {
				FileUtils.deleteFile(targetFileName);
			} catch (Exception e1) {
				// TODO Auto-generated catch block
				retMsg.setRetCode("9971");
				retMsg.setRetMessage("获取算法信息异常:"+e1.getMessage());
				logger.error(this.fileName+"线程"+this.thread_num+"retCode=9971;retMessage"+"删除目标文件异常:"+e1.getMessage());
				//updateTableTaskStatus( retMsg, this.tableTask);//更新表任务状态
				return ;
			}
			
			
		String retCode = maskingInfo.getRetCode();
		String retMessage = maskingInfo.getRetMessage();
		
		if(!"0000".equals(retCode)){
			retMsg.setRetCode(retCode);
			retMsg.setRetMessage(retMessage);
			logger.error(this.sourceFilePath+"线程"+this.thread_num+"获取算法异常:retCode="+retCode+";retMessage="+retMessage);
			//updateTableTaskStatus( retMsg, this.tableTask);//更新表任务状态
			return;
		}
		
		List colNames = (List)maskingInfo.getMaskCols();
		
		
		/*if(null != this.zizengCharColName){
			colNames.remove(this.zizengCharColName);
		}*/
		JavaClassReaderInterface[] clReader= (JavaClassReaderInterface[])maskingInfo.getClReaders();
		
		
	//	System.out.println("CCCCCcolNames=:"+colNames+"|clReader=:"+clReader.length);
		
		  
		  if(null==this.cols || this.cols.size()<=0){
			  logger.info(this.sourceFilePath+"线程"+this.thread_num+"retCode=0001;retMessage=导入完成,文件内容为空!");
				 retMsg.setRetCode("0001");
				 retMsg.setRetMessage("导入完成,文件内容为空!");
				// updateTableTaskStatus( retMsg, this.tableTask);//更新表任务状态
				return;
		  }
			
//		  if(this.target_fileHeader.equals("Y") ){//没有header文件有列名跳过第一行数据
//
//			  FileUtils.saveFile(target_file_path+this.fileName+this.target_fileSuffix+".header", cols);
//		  }
		  
		  
	//	  String[]  colnames=cols.split(",",-1);//替换掉每行的回车符及分割字段
		  
		  String[]  colnames= HloadUtils.list2Array(this.cols);

		  //=-=======================获取文件数据===========end===========
		  BufferedInputStream bis = null;
		  BufferedReader reader   = null;
		 // FileWriter fw = null;
		  InputStreamReader inputStreamReader = null;
		  
		
		  
		// File f = new File(this.fileName+".enc");
		  
		  String targetSuffix = (null == this.target_fileSuffix?"":this.target_fileSuffix);
		  
		  File targetF = new File(targetFileName+targetSuffix);
		  
		  
		    OutputStreamWriter writer = null;
		    BufferedWriter bw = null;
		  
		  
		  int cacheSize = 0;
		  
		  SourceTargetDef sourceTargetDef = DBUtils.getsourceTargeDefById(this.task.getSourceId());
		  this.strFileCharacter = sourceTargetDef.getFileCharset();
		  
		  if(null == this.strFileCharacter ){
			  this.strFileCharacter = "GBK";
		  }
//		  String fileCharacter = ParamUtil.getParamValue("EXP_LOAD_FILE_CHARACTER");//系统参数字符集
//		  if(null!=fileCharacter && !"null".equalsIgnoreCase(fileCharacter) && !"".equals(fileCharacter))
//		  {
//			  this.strFileCharacter = fileCharacter;
//		  }
//		  else
//			  this.strFileCharacter = "GBK";
		  
		  
		  logger.info(this.fileName +" strFileCharacter is " + this.strFileCharacter);
		  
		  String strCacheSize = ParamUtil.getParamValue("CACHESIZE");
		  
		  if(null!=strCacheSize || "".equals(strCacheSize)){
			  cacheSize=100;
		  }
		  
		  cacheSize = Integer.parseInt(strCacheSize);
		  long kLength=0L;
		  long mLength=0L;
		  long nmLength=0L;
		  
			try {
			//System.out.println("aaaaaaaaaaaa");
			   bis = new BufferedInputStream(new FileInputStream(new File(this.fileName)));
			   try {
				   
				   inputStreamReader =  new InputStreamReader(bis, this.strFileCharacter);
				   
				   //reader  = new BufferedReader(inputStreamReader, 200 * 1024 * 1024);//200M缓存
				   reader  = new BufferedReader(inputStreamReader, cacheSize * 1024 * 1024);//200M缓存
			   }catch (Exception e) {
				   e.printStackTrace();
			   }
		     //  fw = new FileWriter(target_file_path+this.fileName+this.target_fileSuffix);
	           
			   
			   OutputStream os = new FileOutputStream(targetF,false);
		        writer = new OutputStreamWriter(os,this.targetDef.getFileCharset());
		      
				bw = new BufferedWriter(writer);
			   
			   String line = "";
	            long i = 0;
				
		    int index = 0;//
		    String colName = "";
		   
	    	String tmpLine = "";
	    		OK:
		    	while((line = reader.readLine()) != null){
		    		
		    		//logger.info(">>>>>>>>>>>>>"+line);
		    		
		    		if(this.pool.IS_POOL_STOP){
			    		  logger.info("线程手动执行结束!");
							break;
						}

		    		StringBuffer maskingStr = null;
	            	maskingStr = new StringBuffer("");
	            	
		    		tmpLine += line;
		    		if(!line.endsWith("#HRhr#")){
		    			continue;
		    		}else{
		    			line = tmpLine;//.substring(0,tmpLine.indexOf("#HRhr#"));
		    			tmpLine = "";
		    		}
			    	 ++kLength;
			    	 //line = line.replaceAll("\n", "");
			    	/* if( kLength!=1){
			    		 maskingStr.append("\n");
	            		 //bw.write("\n");
	            	 }*/
	            	String[] temp = line.split(this.fileSeparator,-1);
	            	if(colnames.length!=temp.length-1){
	            		//列s与内容s不一致!
	            			logger.error("不跳过脏数据!!"+"数据截取异常!列数:"+colnames.length+"实际列数:"+(temp.length-1)+"line=:"+line);
	            			updateTableInf(this.tableTask.getTableId(),"数据截取异常!列数:"+colnames.length+"实际列数:"+(temp.length-1));	
	            	
	            			/*try {
	        					Thread.sleep(300*1000);
	        				} catch (InterruptedException e) {
	        					e.printStackTrace();
	        				}*/
	            			
	            			throw new RuntimeException("数据截取异常!列数:"+colnames.length+"实际列数:"+(temp.length-1));
	            	}
	            	
	            	for(int j=0;j<temp.length-1;j++){
	            		/*if(j==0){
	            			maskingStr = new StringBuffer("");
	            		}*/
	            		 colName = colnames[j];
	            		 colName = colName.replaceAll("\"", "");
						 index = colNames.indexOf(colName);
							String oldValue = temp[j];
							
	            		if(index>=0){
	            			//脱敏
	            			try {
	            				if(StringUtils.isTagStartEndChar(oldValue,"\"")){
	            					
	            					if("\\\\N".equals(oldValue)){
	            						maskingStr.append("\\N");	
	            					continue;	
	            					}
	            					
	            					//logger.info("带双引号！==========");
	            					String newValue ="\""+clReader[index].encrypt(StringUtils.subFristAndEndChar(temp[j],"\""))+"\"";
										//logger.info("正常脱敏=========="+colName+"脱敏前:"+oldValue+"脱敏后:"+newValue);
										
										maskingStr.append(newValue);
										// bw.write(newValue);
	            				}else{
	            					//logger.info("不带双引号！==========");
	            					
	            					if("\\\\N".equals(oldValue)){
	            						maskingStr.append("\\N");	
	            					continue;	
	            					}
	            					
	            					String newValue = clReader[index].encrypt(oldValue);

									//logger.info("正常脱敏=========="+colName+"脱敏前:"+oldValue+"脱敏后:"+newValue);
								
									maskingStr.append(newValue);
									// bw.write(newValue);
								
	            				}
							} catch (Exception e) {
								e.printStackTrace();
							}
	            		}
	            		else{
	            			
	            			if("\\\\N".equals(oldValue)){
        						maskingStr.append("\\N");	
        						//continue OK;	
        					}else{
        						maskingStr.append(oldValue);	
        					}
	            			
	            		//	 bw.write(oldValue);
	            		}
	            		if(j!=temp.length-2){
	            			maskingStr.append(this.target_fileSeparator);
	            		//	 bw.write(this.target_fileSeparator);
	            		}
	            	}
	            	
	            	 ++mLength;
	            	 
	            	 if(mLength%100000==0){
	            		 logger.info(this.sourceFilePath+"脱敏"+mLength+"条！");
	            	 }
	            	 
	            	 if(1!=mLength){
	            	//	 logger.info(mLength+">maskingStr.toString()=:"+maskingStr.toString());
		            	 bw.write("\n"+maskingStr.toString());
	            	 }else{
	            		// logger.info(mLength+">maskingStr.toString()=:"+maskingStr.toString());
	            		 bw.write(maskingStr.toString());
	            	 }
	            	
		    	}
	    	 logger.info(this.sourceFilePath+"脱敏"+mLength+"条！");
	    	 reader.close();
			    //  fw.flush();
			      bw.write("\n");
			      bw.flush();
				  retMsg.setRetCode("0000");
				  retMsg.setRetMessage("脱敏完成");
			  
			} catch (Exception e) {
				e.printStackTrace();
				logger.error(this.sourceFilePath+"线程"+this.thread_num+"文件脱敏异常"+e.getMessage());
				// TODO Auto-generated catch block
				retMsg.setRetCode("9999");
				retMsg.setRetMessage("文件脱敏异常"+e.getMessage());
				  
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
				
				//this.tableTask.setTargetCount(kLength);
				//this.tableTask.setSourceCount(kLength);
				//updateTableTaskStatus( retMsg, this.tableTask);//更新表任务状态
				//更新表历史任务
				//updateTaleHis(tableTask, task);
				logger.info(this.fileName+"线程"+this.thread_num+"结束!");
				if("0000".equals(retMsg.getRetCode()) ){//脱敏成功！
					
					File sf = new File(this.fileName);
					if(sf.exists()){
						sf.delete();//删除源文件
					}
				}else{//脱敏失败！
					
					/*if(exceedAutoCheckNumber){
						updateTableInf(this.tableTask.getTableId(),"未脱敏数据量超过"+noMaskingCount+"条！");
					}else{*/
						updateTableInf(this.tableTask.getTableId(),null);	
					//}
					
				}
			}
			
		} catch (NumberFormatException e) {
			e.printStackTrace();
		}finally{
			
			this.downLatch.countDown();
			logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+" 释放线程锁："+this.downLatch.getCount());
		}
		
	}
	
	
	public void updateTableInf(String tableId,String retMessage){
		TableTaskMapper tpm = (TableTaskMapper) SpringUtil.getBean("tableTaskMapper");
		
		TableTask tt = new TableTask();
		tt.setTableId(tableId);
		
		/*if(null != retMessage){
			tt.setRetmessage(retMessage);	
		}*/
		
		tt.setStatus(26);
		
		tpm.updateByPrimaryKeySelective(tt);
	}
	
	/**
	 * 更新表任务状态
	 * @param retMsg
	 */
	private void updateTableTaskStatus(RetMsg retMsg,TableTask tableTask){
		Helper helper = new Helper();
		 String retCode = retMsg.getRetCode();
		 String retMessage = retMsg.getRetMessage();
		 if(null!= retCode && (retCode.equals("0000") || retCode.equals("0001"))){
				tableTask.setStatus(4);
		 }else{
			 tableTask.setStatus(5);
		 }
		 logger.debug(tableTask.getTableName()+"|||tableTask.getStartDate()==:"+tableTask.getStartDate());
	  	tableTask.setRetmessage(retCode+";"+retMessage);
	  	tableTask.setEndDate(new Date());
		
		helper.updateTableTask(tableTask);//更新表状态
	}
	
	
	private void maskingFile(String target_file_path,String sb,
			LineNumberReader bufReader,long textLength,String[] colnames,
			String skipDirtyData,List colNames,JavaClassReaderInterface[] clReader,
			RetMsg retMsg){
		  //=-=======================获取文件数据===========end===========
		 OutputStreamWriter outStream = null;
		 FileOutputStream fo = null;
			try {
			logger.debug(">>>this.targetDef.getFilePath()+==:"+this.targetDef.getFilePath());
			logger.debug(">>>this.targetDef.getFileCharset()+==:"+this.targetDef.getFileCharset());
			logger.debug(">>>this.targetDef.getFileSuffix()+==:"+this.targetDef.getFileSuffix());
			fo = new  FileOutputStream (target_file_path+this.fileName+this.target_fileSuffix);
		    outStream = new OutputStreamWriter(fo,this.targetDef.getFileCharset());
		    String CRLF="";//回车符号;
		    String s="";
		    long kLength=0L;
		    String colName="";//列名
		    String orgstr = "";//列内容
		    
		    StringBuffer strBuf = new StringBuffer();
		    int index = 0;//
		    
			   OK://将下面的while (sb != null) {	循环定义成OK  这样在嵌套循环中使用break OK 就可以跳出整个循环
		      while (sb != null) {
		    	  if(this.pool.IS_POOL_STOP){
		    		  logger.info("线程手动执行结束!");
						break;
					}
		    	 ++kLength;
		    	  s = sb.toString();
		    	 if(this.fileHeader.equals("N") && kLength==1){
		    		  try {
							sb = bufReader.readLine();
						} catch (IOException e) {
							logger.error("获取文件内容异常:"+e.getMessage());
						}
		    		  continue;//没有header文件有列名跳过第一行数据
		    	 }
					  String[] fields = s.split(this.fileSeparator,-1);
						  textLength = fields.length;
						  if(textLength!=colnames.length){
							  if(skipDirtyData.equals("Y")){
								  strBuf.append(s).append(this.target_fileSeparator);  
								//  logger.debug("跳过脏数据:!列数:"+colnames.length+"实际列数:"+textLength);
							  }else{
								  throw new RuntimeException("数据截取异常!列数:"+colnames.length+"实际列数:"+textLength);
							  }
						  }else{
							  for (int j = 0; j <textLength ; j++) {
								  colName = colnames[j].replaceAll("\r|\n", "");
								  index = colNames.indexOf(colName);
								  orgstr = fields[j].replaceAll("\r|\n", "");
								  if(index>=0 ){
									  try {
										orgstr = clReader[index].encrypt(orgstr);
									} catch (Exception e) {
										
									}
								  }
								  strBuf.append(orgstr).append(this.target_fileSeparator);
							  }
						  }
						  if(strBuf.length()>=1){
							  strBuf.setLength(strBuf.length()-1);
							  strBuf.append("\n");
						  }
						  // 把一个SQL命令加入命令列表
						  // 批量提交一次  
						  if (kLength == this.submitRate) {  //this.submitRate 提交一次
							  kLength=0;
							  outStream.write(strBuf.toString());
							  outStream.flush();//释放IO写入硬盘
							  strBuf.setLength(0);
							  logger.info(this.sourceFilePath+"线程"+this.thread_num+"提交:"+this.submitRate);
						  }  
						  
			          try {
						sb = bufReader.readLine();
					} catch (IOException e) {
						logger.error("获取文件内容异常:"+e.getMessage());
					}
		        }
	  
			  if(kLength>=1 ){
				  outStream.write(strBuf.toString());
				  outStream.flush();//释放IO写入硬盘
				  logger.info(this.sourceFilePath+"线程"+this.thread_num+"提交:"+kLength);
			  }
			  
			  retMsg.setRetCode("0000");
			  retMsg.setRetMessage("脱敏完成");
			  
			} catch (Exception e) {
				e.printStackTrace();
				logger.error("文件脱敏异常"+e.getMessage());
				// TODO Auto-generated catch block
				retMsg.setRetCode("9999");
				retMsg.setRetMessage("文件脱敏异常"+e.getMessage());
				  
			}finally{
				
				try{
					 
					 
					 if(null!=outStream ){
						 outStream.close(); outStream=null;
					  }
					 if(null!=fo ){
						 fo.close(); fo=null;
					  }
					 
				}catch(Exception e){
					
				}
				//this.tableTask.setSourceCount(sourceCount);
				updateTableTaskStatus( retMsg, tableTask);//更新表任务状态
				logger.info(this.sourceFilePath+"线程"+this.thread_num+"结束!");
				
			}
	}
	
	/** 
	 * 更新表任务的历史记录
	 * @param tableTask
	 * @param task
	 */
	public void updateTaleHis(TableTask tableTask, Task task){
		TaskMapper tm = (TaskMapper)SpringUtil.getBean("taskMapper");
		TableTaskMapper ttm = (TableTaskMapper)SpringUtil.getBean("tableTaskMapper");
		Task ts = tm.selectByPrimaryKey(task.getId());
		TaskHis th = new TaskHis();
		th.setId(ts.getTaskHisId());
		TableTask tt = ttm.selectByPrimaryKey(tableTask.getTableId());
		TaskHis sth = TaskHisUtil.tableTaskTotaskHis(tt, th);
		sth.setId(tt.getTableHisId());
		TaskHisUtil.update(sth);
	}
}
