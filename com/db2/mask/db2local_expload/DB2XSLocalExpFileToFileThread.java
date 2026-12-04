package com.db2.mask.db2local_expload;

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

import org.apache.log4j.Logger;

import beans.JavaClassReaderInterface;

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

/**
 * @author yuwei
 *excle  萧山银行定制_文件脱敏线程
 *Jan 2, 2017 3:44:59 PM
 */
@SuppressWarnings({"unused","rawtypes"})
public class DB2XSLocalExpFileToFileThread implements Runnable{

	private static Logger logger = Logger.getLogger(DB2XSLocalExpFileToFileThread.class);  
	
	private Task task = null;
	
	private ThreadPool pool =null;
	
	private Users users = null;//用户信息
	
	private SourceTargetDef sourceDef = null;//源信息
	
	private SourceTargetDef targetDef = null;//目标信息
	
	private CountDownLatch downLatch ;
	
	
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
	String cols;//列信息
	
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
	
	public DB2XSLocalExpFileToFileThread(int thread_num,String sourceFilePath,
			String fileName,String cols,Task task,
			String rulesPath,String interfaceUrl,
			String table_id,TableTask tableTask,String dbVersion,CountDownLatch downLatch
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
		this.downLatch = downLatch;
	}
	
	@Override
	public void run() {
		
		try {
			RetMsg  retMsg = new RetMsg();//返回信息
			
			Helper helper = new Helper();//帮助类
			//this.tableTask.setStartDate(null);
			
			String skipDirtyData = this.tableTask.getSkipDirtyData();//是否跳过脏数据
			
			logger.info(this.sourceFilePath+"线程"+this.thread_num+"启动!脏数据是否开启::"+skipDirtyData);
			logger.info("算法rulesPath=:"+this.rulesPath+"||接口interfaceUrl=:"+this.interfaceUrl);
			this.fileSeparator = "0x03";
//		if(this.dbVersion!=null && this.dbVersion.contains("v8"))
//			this.fileSeparator = ",";
			this.fileSeparator = FileUtils.getFileSeparator(this.fileSeparator);//获取源分隔符,特殊处理下.
			
			this.target_fileSeparator = fileSeparator;//获取目标分割符,特殊处理下
			
			this.target_fileSeparator = this.target_fileSeparator.replace("\\|","|");
			
			String target_file_path = StringUtils.getNewFilePath(this.sourceFilePath);//获取目标路径
			
//		TableTaskManager.updateNullTableTaskEndDate(this.table_id);//表任务结束时间设置称空!
//		TableTaskManager.updateTableTaskStatus(this.table_id, 3);//表任务状态设置称3执行中
//		TableTaskManager.updateTableTaskStartDate(this.table_id, new Date());//表任务开始时间
			
			MaskingInfo maskingInfo = null;//算法信息
			
			try {
				maskingInfo = helper.getRuleAssigns(this.rulesPath,this.interfaceUrl,this.table_id);//获取脱敏信息:算法及脱敏列s
			} catch (IOException e2) {
				retMsg.setRetCode("9972");
				retMsg.setRetMessage("获取算法信息异常:"+e2.getMessage());
				logger.error(this.sourceFilePath+"线程"+this.thread_num+"retCode=9972;retMessage"+"获取算法信息异常:"+e2.getMessage());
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
			JavaClassReaderInterface[] clReader= (JavaClassReaderInterface[])maskingInfo.getClReaders();
			
			 String cols= this.cols;//列信息
				
			  
			  if(null==cols || cols.trim().length()<=0){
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
			  
			  
			  String[]  colnames=cols.split(",",-1);//替换掉每行的回车符及分割字段   

			  //=-=======================获取文件数据===========end===========
			  BufferedInputStream bis = null;
			  BufferedReader reader   = null;
			 // FileWriter fw = null;
			  InputStreamReader inputStreamReader = null;
			  
			  File f = new File(this.fileName+".enc");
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
			  
			  
			  logger.info("DB2XSLocalExpFileToFileThread "+this.fileName +" strFileCharacter is " + this.strFileCharacter);
			  
			  String strCacheSize = ParamUtil.getParamValue("CACHESIZE");
			  
			  if(null!=strCacheSize || "".equals(strCacheSize)){
				  cacheSize=100;
			  }
			  
			  cacheSize = Integer.parseInt(strCacheSize);
			  long kLength=0L;
			  
			  
				try {
				//System.out.println("aaaaaaaaaaaa");
				   bis = new BufferedInputStream(new FileInputStream(new File(this.fileName)));
				   String dbCharacter = ParamUtil.getParamValue("DB_CHARACTER");
				   try {
					   
					   inputStreamReader =  new InputStreamReader(bis, this.strFileCharacter);
					   //reader  = new BufferedReader(inputStreamReader, 200 * 1024 * 1024);//200M缓存
					   reader  = new BufferedReader(inputStreamReader, cacheSize * 1024 * 1024);//200M缓存
				   }catch (Exception e) {
					   e.printStackTrace();
				   }
			     //  fw = new FileWriter(target_file_path+this.fileName+this.target_fileSuffix);
			       
				   
				   OutputStream os = new FileOutputStream(f,false);
			        writer = new OutputStreamWriter(os,strFileCharacter);
			      
					bw = new BufferedWriter(writer);
				   
				   
				   
				   String line = "";
			        long i = 0;
					
			    int index = 0;//
			    String colName = "";
			   
				String tmpLine = "";
			    	
			    	while((line = reader.readLine()) != null){
			    		
			    		/*tmpLine += line;
			    		if(!line.endsWith("\"#HRhr#\"")){
			    			continue;
			    		}else{
			    			line = tmpLine;//.substring(0,tmpLine.indexOf("#HRhr#"));
			    			tmpLine = "";
			    		}*/
				    	
			    		 ++kLength;
				    	 //line = line.replaceAll("\n", "");
				    	 if( kLength!=1){
			        		 bw.write("\n");
			        	 }
			        	String[] temp = line.split(this.fileSeparator,-1);
			        
			        	 
			        	if(colnames.length!=temp.length){
			        		logger.error("错误的行error_line>>:"+line+
			        			"|colnames.length=:"+colnames.length+
			        			"temp.length==:"+(temp.length)
			        		);
			        		//列s与内容s不一致!
			        		if("Y".equals(skipDirtyData)){//跳过脏数据
			        			//fw.append(line);
			        			//fw.append("\r\n");
			        			
			        			 bw.write(line);
			        			continue;
			        		}else{
			        			logger.error("不跳过脏数据!!");
			        			 throw new RuntimeException("数据截取异常!列数:"+colnames.length+"实际列数:"+(temp.length));
			        		}
			        	}
			        	
			        	
			       // 	logger.info(">>colNames==:"+colNames);
			        	
			        	for(int j=0;j<temp.length;j++){
			        		 colName = colnames[j];
			        		 colName = colName.replaceAll("\"", "");
							 index = colNames.indexOf(colName);
			        	
							// logger.info(">>colName=["+j+"]=:"+colName);
							 
							 
			        		if(index>=0){
			        			//脱敏
			        			try {
//			        				System.out.println("脱敏列名::"+colName);
//			        				System.out.println("脱敏前::"+temp[j]);
			        				if(StringUtils.isTagStartEndChar(temp[j],"\"")){
			        					if("ISO8859-1".equalsIgnoreCase(this.strFileCharacter)){
			        						String data = new String(StringUtils.subFristAndEndChar(temp[j],"\"").getBytes("ISO8859-1"),
			        								dbCharacter);
			        						data = new String(clReader[index].encrypt(data).getBytes(dbCharacter),"ISO8859-1");
			        						bw.write("\""+data+"\"");
			        					}else{
			        						 bw.write("\""+clReader[index].encrypt(
				        							 
				        							 StringUtils.subFristAndEndChar(temp[j],"\"")
				        					 )+"\"");
			        					}
			        					 
//			        					 System.out.println("脱敏后::"+clReader[index].encrypt(
//			        							 
//			        							 StringUtils.subFristAndEndChar(temp[j],"\"")
//			        					 ));
			        				}else{
			        					if("ISO8859-1".equalsIgnoreCase(this.strFileCharacter)){
			        						String data = new String(temp[j].getBytes("ISO8859-1"),dbCharacter);
			        						data = new String(clReader[index].encrypt(data).getBytes(dbCharacter),"ISO8859-1");
			        						bw.write(data);
			        					}else{
			        						bw.write(clReader[index].encrypt(temp[j]));
			        					}
			        				}
			        				
			        				//fw.append(clReader[index].encrypt(temp[j]));
								} catch (Exception e) {
									e.printStackTrace();
								}
			        		}
			        		else{
			        			
			        			//logger.info("写内容="+j+"=:"+temp[j]);
			        			
			        			 bw.write(temp[j]);
			        			//fw.append(temp[j]);
			        		}
			        		if(j!=temp.length-1){
			        			 bw.write(this.target_fileSeparator);
			        			//fw.append(this.target_fileSeparator);
			        		}
			        	}
			        //	fw.append("\r\n");
			        }
			    	
			    	
			    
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
					logger.info(this.sourceFilePath+"线程"+this.thread_num+"结束!");
					if("0000".equals(retMsg.getRetCode())){
						
						File sf = new File(this.fileName);
						if(sf.exists()){
							sf.delete();//删除源文件
						}
					}
				}
		} catch (NumberFormatException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}finally{
			this.downLatch.countDown();
		}
		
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
