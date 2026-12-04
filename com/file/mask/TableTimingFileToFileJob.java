package com.file.mask;

import beans.JavaClassReaderInterface;
import com.core.mask.TableTaskManager;
import com.core.pool.ThreadPool;
import com.core.scan.MaskingInfo;
import com.core.utils.*;
import com.zhhr.dao.TableTaskMapper;
import com.zhhr.dao.TaskMapper;
import com.zhhr.entity.*;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.SpringUtil;
import com.zhhr.util.TaskHisUtil;
import org.apache.log4j.Logger;

import java.io.*;
import java.util.Date;
import java.util.List;

/**
 * @author yuwei
 *excle文件脱敏线程
 *Jan 2, 2017 3:44:59 PM
 */
@SuppressWarnings({"unused","rawtypes"})
public class TableTimingFileToFileJob  extends Thread{
	private static Logger logger = Logger.getLogger(TableTimingFileToFileJob.class);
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

	public TableTimingFileToFileJob(int thread_num, String sourceFilePath,
                                    String fileName, String cols, SourceTargetDef sourceDef,
                                    SourceTargetDef targetDef, Users users, Task task,
                                    String rulesPath, String interfaceUrl,
                                    String table_id, ThreadPool pool, TableTask tableTask
			){
		
		this.thread_num = thread_num;
		this.sourceFilePath  = sourceFilePath;
		this.targetId = task.getTargetId();
	//	this.selectSql = selectSql;
	//	this.insertSql = insertSql;
		this.fileHeader = sourceDef.getFileHeader();
		this.fileSeparator = sourceDef.getFileSeparator();
		this.fileSuffix = sourceDef.getFileSuffix();
		this.target_fileSeparator = targetDef.getFileSeparator();
		this.strFileCharacter = sourceDef.getFileCharset();
		this.fileName = fileName;
		this.truncateTag = task.getTruncatetgtdata();
		this.cols = cols;
		this.sourceDef = sourceDef;
		this.targetDef = targetDef;
		this.users = users;
		this.task = task;
		this.rulesPath = rulesPath;
		this.interfaceUrl = interfaceUrl;
		this.table_id = table_id;
		this.pool =  pool ;
		this.target_fileSuffix = targetDef.getFileSuffix();
		this.tableTask = tableTask;
		this.submitRate =tableTask.getSubmitNumber();
		this.target_fileHeader = targetDef.getFileHeader();
	}
	

	public void run() {
		/*try {
			Thread.sleep(20*1000);
		} catch (InterruptedException e) {
			e.printStackTrace();
		}*/

		RetMsg  retMsg = new RetMsg();//返回信息
		Helper helper = new Helper();//帮助类
		this.tableTask.setStartDate(null);
		long notMaskingTotal = 0L;
		String skipDirtyData = this.tableTask.getSkipDirtyData();//是否跳过脏数据
		logger.info(this.sourceFilePath+"线程"+this.thread_num+"启动!脏数据是否开启::"+skipDirtyData);
		logger.info("算法rulesPath=:"+this.rulesPath+"||接口interfaceUrl=:"+this.interfaceUrl);
		String FILE_END_ENTER = ParamUtil.getParamValue("FILE_END_ENTER");
		FILE_END_ENTER = (FILE_END_ENTER==null)?"Y":FILE_END_ENTER;
		//-----------------------------------------------------------------------------------
		boolean exceedAutoCheckNumber = false;//未脱敏数据量超过未脱敏阈值。
		boolean autoCheck = false;//是否开启自动复核。
		autoCheck = (null != ParamUtil.getParamValue("AUTOCHECK") && "Y".equals(ParamUtil.getParamValue("AUTOCHECK")))?true:false;
		//------------------------------------------------------------------------------------
		String fileSeparatorStr = FileUtils.getTargetFileSeparator(this.fileSeparator);
		/*	压缩文件路径
		 * 文件是abc.tar，指定的输出目录是/tmp/，那么：
			 a)系统自动创建/tmp/abc.succ子目录，存放所有不用脱敏的文件和脱敏后的文件，保持原来的目录结构,无需打包。 
			b)系统自动创建/tmp/abc.fail子目录，存放所有格式支持，但是脱敏失败的文件，保持原来的目录结构,无需打包。
			 c)系统自动创建/tmp/abc.illegal子目录，存放所有格式不支持的文件，保持原来的目录结构,无需打包。*/
			String target_file_path = StringUtils.getNewFilePath(this.targetDef.getFilePath());//获取目标路径
				this.fileSeparator = FileUtils.getFileSeparator(this.fileSeparator);//获取源分隔符,特殊处理下.
				this.target_fileSeparator = FileUtils.getTargetFileSeparator(this.target_fileSeparator);//获取目标分割符,特殊处理下
		TableTaskManager.updateNullTableTaskEndDate(this.table_id);//表任务结束时间设置称空!
		TableTaskManager.updateTableTaskStatus(this.table_id, 3);//表任务状态设置称3执行中
		TableTaskManager.updateTableTaskStartDate(this.table_id, new Date());//表任务开始时间
		MaskingInfo maskingInfo = null;//算法信息
		try {
			maskingInfo = helper.getRuleAssigns(this.rulesPath,this.interfaceUrl,this.table_id);//获取脱敏信息:算法及脱敏列s
		} catch (IOException e2) {
			retMsg.setRetCode("9972");
			retMsg.setRetMessage("获取算法信息异常:"+e2.getMessage());
			logger.error(this.sourceFilePath+"线程"+this.thread_num+"retCode=9972;retMessage"+"获取算法信息异常:"+e2.getMessage());
			updateTableTaskStatus( retMsg, this.tableTask);//更新表任务状态
			Helper.insertTableErrorInf(task, tableTask, "", "", "", 0, "获取算法信息异常:"+e2.getMessage());
			return ;
		}
		String retCode = maskingInfo.getRetCode();
		String retMessage = maskingInfo.getRetMessage();
		if(!"0000".equals(retCode)){
			retMsg.setRetCode(retCode);
			retMsg.setRetMessage(retMessage);
			logger.error(this.sourceFilePath+"线程"+this.thread_num+"获取算法异常:retCode="+retCode+";retMessage="+retMessage);
			updateTableTaskStatus( retMsg, this.tableTask);//更新表任务状态
			return;
		}
		List colNames = (List)maskingInfo.getMaskCols();
		JavaClassReaderInterface[] clReader= (JavaClassReaderInterface[])maskingInfo.getClReaders();
		 String cols= "";//列信息
		//有列名   按文件中的列信息获取
		  try {
			cols =  FileUtils.getfileColsByPath(this.sourceFilePath,this.fileHeader, this.fileSuffix, this.strFileCharacter, this.fileSeparator,fileSeparatorStr);
			logger.info("文件正在脱敏...>>cols>>::"+cols);
		} catch (Exception e) {
			 logger.error(this.sourceFilePath+"线程"+this.thread_num+"retCode=9982;retMessage=获取列信息异常:"+e.getMessage());
			 retMsg.setRetCode("9982");
			 retMsg.setRetMessage("获取列信息异常:"+e.getMessage());
			 updateTableTaskStatus( retMsg, this.tableTask);//更新表任务状态
			 Helper.insertTableErrorInf(task, tableTask, "", "", "", 0, "获取列信息异常:"+e.getMessage());
			 return;
		}
		  if(null==cols || cols.trim().length()<=0){
			  logger.info(this.sourceFilePath+"线程"+this.thread_num+"retCode=0001;retMessage=导入完成,文件内容为空!");
			  File f = new File(target_file_path+this.fileName+this.target_fileSuffix+".gtp!");
			  try {
				f.createNewFile();
			} catch (IOException e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
			}
				 retMsg.setRetCode("0001");
				 retMsg.setRetMessage("导入完成,文件内容为空!");
				 updateTableTaskStatus( retMsg, this.tableTask);//更新表任务状态
			  //-----------------------copy--校验文件 -------start--------------------
			  String sh = "cp "+this.tableTask.getTableName().replace(this.sourceDef.getFileSuffix(),".verf") +" "+target_file_path+"/";
			  logger.info(sh+"复制验证文件开始！");
			  String[] str2=new String[]{sh};
			  ShellUtils.exec(str2);
//-----------------------copy--校验文件 -------end---------------授权--start---
			  String targetId = task.getTargetId();
			  String BJ_BANK_CHOWN = ParamUtil.getParamValue("BJ_BANK_CHOWNFILE");
			  String chown = BJ_BANK_CHOWN+" "+target_file_path+this.fileName+this.target_fileSuffix;
			  logger.info("授权命令=："+chown);
			  ShellUtils.callShellStr(chown);
			  chown = BJ_BANK_CHOWN+" "+target_file_path+this.fileName+".verf";
			  logger.info("授权命令=："+chown);
			  ShellUtils.callShellStr(chown);
//--------------------------------------------------------------授权---end--
				return;
		  }
			
		  if(this.target_fileHeader.equals("Y") ){//没有header文件有列名跳过第一行数据

			  FileUtils.saveFile(target_file_path+this.fileName+this.target_fileSuffix+".header", cols);
		  }
		  
		  String[]  colnames=cols.split(this.fileSeparator,-1);//替换掉每行的回车符及分割字段   
		  //=-=======================获取文件数据===========end===========
		  BufferedInputStream bis = null;
		  BufferedReader reader   = null;
		 // FileWriter fw = null;
		  InputStreamReader inputStreamReader = null;
		  
		  if(fileName.indexOf("/")>=0){
				int index = fileName.lastIndexOf("/");
				String fielPathNew = fileName.substring(0,index);
				logger.info("创建目录:"+target_file_path +"/"+ fielPathNew+"/");
				FileUtils.mkDir(target_file_path +"/"+ fielPathNew+"/");	
			}else{
			}
		  File f = new File(target_file_path+this.fileName+this.target_fileSuffix+".gtp!");
		    OutputStreamWriter writer = null;
		    BufferedWriter bw = null;
		  int cacheSize = 0;
		  String strCacheSize = ParamUtil.getParamValue("CACHESIZE");
		  if(null!=strCacheSize || "".equals(strCacheSize)){
			  cacheSize=200;
		  }
		  cacheSize = Integer.parseInt(strCacheSize);
		  long kLength=0L;
		  long sLength=0L;
			try {
			   bis = new BufferedInputStream(new FileInputStream(new File(this.tableTask.getTableName())));
			   try {
				   inputStreamReader =  new InputStreamReader(bis, this.strFileCharacter);
				   reader  = new BufferedReader(inputStreamReader, cacheSize * 1024 * 1024);//200M缓存
			   }catch (Exception e) {
				   e.printStackTrace();
				   Helper.insertTableErrorInf(task, tableTask, "", "", "", 0, "创建流异常:"+e.getMessage());
			   }
			   //创建父目录
			   if(!f.getParentFile().exists()) {
				   f.getParentFile().mkdirs();
			   }
			   OutputStream os = new FileOutputStream(f,false);
		        writer = new OutputStreamWriter(os,strFileCharacter);
				bw = new BufferedWriter(writer);
			   String line = "";
	            long i = 0;
		    int index = 0;//
		    String colName = "";
		  //没有header文件有列名跳过第一行数据
		    long mLength=0L;
			StringBuffer maskingStr1 = null;
        	maskingStr1 = new StringBuffer("");
		    if(this.fileHeader.equals("N") ){//没有header文件有列名跳过第一行数据
		    	OK:
		    	while((line = reader.readLine()) != null){
			    	/*if(this.pool.IS_POOL_STOP){
			    		  logger.info(this.sourceFilePath+"线程"+this.thread_num+"线程手动执行结束!");
			    		  retMsg.setRetCode("9998");
						  retMsg.setRetMessage("停止");
						  this.tableTask.setStatus(7);
						  updateTableTaskStatus( retMsg, this.tableTask);//更新表任务状态
							 return;
						}*/
			    	
			    	maskingStr1.setLength(0);
			    	/*StringBuffer maskingStr1 = null;
	            	maskingStr1 = new StringBuffer("");*/
			    	++sLength;
			    	 ++kLength;
			    	 if( kLength==1){
			    		 bw.write(line+"\n");
			    		  continue;//没有header文件有列名跳过第一行数据
			    	 }
	            	String[] temp = line.split(this.fileSeparator,-1);//若干最后n位都是切割符，split(" ")不会继续切分，split(" ", -1)会继续切分

	            	if(colnames.length!=temp.length){
	            		//列s与内容s不一致!
	            		
	            		if("Y".equals(skipDirtyData)){//跳过脏数据
	            			//bw.write(line);
	            			// bw.write("\n"+line);	// bw.write("\n"+line);  为防止敏感信息泄露，该数据删除。
	            			kLength = kLength - 1;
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
	            				
	            				if(StringUtils.isTagStartEndChar(temp[j],"\"")){
	            					
	            					String beforeStr =  StringUtils.subFristAndEndChar(temp[j],"\"");
	            					
	            					String maskingStr  = clReader[index].encrypt(beforeStr);
	            					
	            					if( !"".equals(beforeStr.trim()) && beforeStr.equals(maskingStr) && autoCheck){//自动复核
	            						
	            						if(!Helper.checkMasking(beforeStr,maskingStr)){
											noMaskingLog.info("任务名："+this.task.getTaskName()+"表名："+this.tableTask.getTableName()+"列名："+colName+"脱敏算法："+clReader[index].getClass()+"脱敏前:"+beforeStr+"|脱敏后："+maskingStr);	
										//	kLength = kLength - 1;
											notMaskingTotal = notMaskingTotal+1;
												Helper.getExecuteCount(this.tableTask.getTableId(), 1);
												//retMessage = "脱敏["+this.tableTask.getTableName()+"."+colName+"]出现异常:表中未脱敏的数据量超过  未脱敏数据量阈值" ;
												kLength = kLength - 1;
												continue OK;	
											
												//	throw new RuntimeException("retCode=9062;retMessage=脱敏["+this.tableName+"."+columnName+"]出现异常:出现异常:表中未脱敏的数据量超过  未脱敏数据量阈值" );
										}else{
										//	maskingStr1.append("\""+maskingStr+"\"");
											// bw.write("\""+maskingStr+"\"");
										}
	            						
	            						maskingStr1.append("\""+maskingStr+"\"");
	            						
	            					}else{
	            						maskingStr1.append("\""+maskingStr+"\"");
	            						// bw.write("\""+maskingStr+"\"");
	            					}
	            					
	            				}else{
	            					//String newStr = clReader[index].encrypt(temp[j]);
	            					
	            					String beforeStr =  temp[j];
	            					
	            					String maskingStr  = clReader[index].encrypt(temp[j]);
	            					
	            					if( !"".equals(beforeStr.trim()) && beforeStr.equals(maskingStr) && autoCheck){//自动复核
	            						
	            						if(!Helper.checkMasking(beforeStr,maskingStr)){
											noMaskingLog.info("任务名："+this.task.getTaskName()+"表名："+this.tableTask.getTableName()+"列名："+colName+"脱敏算法："+clReader[index].getClass()+"脱敏前:"+beforeStr+"|脱敏后："+maskingStr);	
											//kLength = kLength - 1;
											notMaskingTotal = notMaskingTotal+1;
												Helper.getExecuteCount(this.tableTask.getTableId(), 1);
											//	retMessage = "脱敏["+this.tableTask.getTableName()+"."+colName+"]出现异常:表中未脱敏的数据量超过  未脱敏数据量阈值" ;
											
												kLength = kLength - 1;
												continue OK;	
											
												//	throw new RuntimeException("retCode=9062;retMessage=脱敏["+this.tableName+"."+columnName+"]出现异常:出现异常:表中未脱敏的数据量超过  未脱敏数据量阈值" );
										}else{
											// bw.write(null == maskingStr ?"":maskingStr);
											 //maskingStr1.append(null == maskingStr ?"":maskingStr);
										}
	            						maskingStr1.append(null == maskingStr ?"":maskingStr);
	            					}else{
	            						// bw.write(null == maskingStr ?"":maskingStr);
	            						 maskingStr1.append(null == maskingStr ?"":maskingStr);
	            					}
	            					
	            				}
	            				
							} catch (Exception e) {
								e.printStackTrace();
							}
	            		}
	            		else{
	            		//	bw.write(temp[j]);
	            			maskingStr1.append(temp[j]);
	            		}
	            		if(j!=temp.length-1){
	            			//bw.write(this.target_fileSeparator);
	            			maskingStr1.append(this.target_fileSeparator);
	            		}
	            	}
	            	
	            	 ++mLength;
	            	 if(1!=mLength){
	            	//	 logger.info(mLength+">maskingStr.toString()=:"+maskingStr.toString());
		            	 bw.write("\n"+maskingStr1.toString());
	            	 }else{
	            		// logger.info(mLength+">maskingStr.toString()=:"+maskingStr.toString());
	            		 bw.write(maskingStr1.toString());
	            	 }
	            }
		    
		    }
		    
		    
		    if(!this.fileHeader.equals("N") ){
		    	//有header文件 或 无头文件无列名
		    	OK:
		    	while((line = reader.readLine()) != null){
		    		
//		    		logger.info(">>line==:"+line);
		    		
		    		
			    	/*if(this.pool.IS_POOL_STOP){
			    		 logger.info(this.sourceFilePath+"线程"+this.thread_num+"线程手动执行结束!");
			    		  retMsg.setRetCode("9998");
						  retMsg.setRetMessage("停止");
						  this.tableTask.setStatus(7);
						  updateTableTaskStatus( retMsg, this.tableTask);//更新表任务状态
							 return;
							
						}*/
			    	
			    	maskingStr1.setLength(0);
			    	 ++kLength;
			    	 ++sLength;
	            	String[] temp = line.split(this.fileSeparator,-1);
	            	if(colnames.length!=temp.length){
	            		
	            		//logger.error(">>line==:"+(new String(line.getBytes(),"UTF-8")));
	            		//列s与内容s不一致!
	            		if("Y".equals(skipDirtyData)){//跳过脏数据
	            			// bw.write("\n"+line);  为防止敏感信息泄露，该数据删除。
	            			kLength = kLength - 1;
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
	            				
	            				if(StringUtils.isTagStartEndChar(temp[j],"\"")){
	            					
	            					String beforeStr =  StringUtils.subFristAndEndChar(temp[j],"\"");
	            					
	            					String maskingStr  = clReader[index].encrypt(beforeStr);
	            					
	            					if( !"".equals(beforeStr.trim()) && beforeStr.equals(maskingStr) && autoCheck){//自动复核
	            						
	            						if(!Helper.checkMasking(beforeStr,maskingStr)){
											noMaskingLog.info("任务名："+this.task.getTaskName()+"表名："+this.tableTask.getTableName()+"列名："+colName+"脱敏算法："+clReader[index].getClass()+"脱敏前:"+beforeStr+"|脱敏后："+maskingStr);	
										//	kLength = kLength - 1;
											notMaskingTotal = notMaskingTotal+1;
												Helper.getExecuteCount(this.tableTask.getTableId(), 1);
												retMessage = "脱敏["+this.tableTask.getTableName()+"."+colName+"]出现异常:表中未脱敏的数据量超过  未脱敏数据量阈值" ;
												
												kLength = kLength - 1;
												continue OK;	
												
												//	throw new RuntimeException("retCode=9062;retMessage=脱敏["+this.tableName+"."+columnName+"]出现异常:出现异常:表中未脱敏的数据量超过  未脱敏数据量阈值" );
										}else{
											//maskingStr1.append("\""+maskingStr+"\"");
											// bw.write("\""+maskingStr+"\"");
										}
	            						
	            						maskingStr1.append("\""+maskingStr+"\"");
	            					}else{
	            						maskingStr1.append("\""+maskingStr+"\"");
	            						// bw.write("\""+maskingStr+"\"");
	            					}
	            					
	            				}else{
	            					//String newStr = clReader[index].encrypt(temp[j]);
	            					String beforeStr =  temp[j];
	            					String maskingStr  = clReader[index].encrypt(temp[j]);
	            					
	            					if( !"".equals(beforeStr.trim()) && beforeStr.equals(maskingStr) && autoCheck){//自动复核
	            						
	            						if(!Helper.checkMasking(beforeStr,maskingStr)){
											noMaskingLog.info("任务名："+this.task.getTaskName()+"表名："+this.tableTask.getTableName()+"列名："+colName+"脱敏算法："+clReader[index].getClass()+"脱敏前:"+beforeStr+"|脱敏后："+maskingStr);	
										//	kLength = kLength - 1;
											notMaskingTotal = notMaskingTotal+1;
												Helper.getExecuteCount(this.tableTask.getTableId(), 1);
												retMessage = "脱敏["+this.tableTask.getTableName()+"."+colName+"]出现异常:表中未脱敏的数据量超过  未脱敏数据量阈值" ;
												
												kLength = kLength - 1;
												continue OK;	
											
												//	throw new RuntimeException("retCode=9062;retMessage=脱敏["+this.tableName+"."+columnName+"]出现异常:出现异常:表中未脱敏的数据量超过  未脱敏数据量阈值" );
										}else{
											// bw.write(null == maskingStr ?"":maskingStr);
											//	maskingStr1.append(null == maskingStr ?"":maskingStr);
										}
	            						maskingStr1.append(null == maskingStr ?"":maskingStr);
	            					}else{
	            						// bw.write(null == maskingStr ?"":maskingStr);
	            							maskingStr1.append(null == maskingStr ?"":maskingStr);
	            					}
	            				}
	            				
							} catch (Exception e) {
								e.printStackTrace();
							}
	            		}
	            		else{
	            			maskingStr1.append(temp[j]);
	            			// bw.write(temp[j]);
	            		}
	            		if(j!=temp.length-1){
	            			maskingStr1.append(this.target_fileSeparator);
	            		//	 bw.write(this.target_fileSeparator);
	            		}
	            	}
	            	
	            	 ++mLength;
	            	 if(1!=mLength){
	            	//	 logger.info(mLength+">maskingStr.toString()=:"+maskingStr.toString());
		            	 bw.write("\n"+maskingStr1.toString());
	            	 }else{
	            		// logger.info(mLength+">maskingStr.toString()=:"+maskingStr.toString());
	            		 bw.write(maskingStr1.toString());
	            	 }
	            }
		    	
		    }
		      reader.close();
		      
		      if("Y".equals(FILE_END_ENTER) && 0!=kLength){
	    		  bw.write("\n");  
	    	  }else{
	    		  logger.info(this.sourceFilePath+"线程"+this.thread_num+"最后不添加换行符！");
	    	  }
		      
		      
		      bw.flush();
			  retMsg.setRetCode("0000");
			  retMsg.setRetMessage("脱敏完成");

				//-----------------------copy--校验文件 -------start--------------------
				String sh = "cp "+this.tableTask.getTableName().replace(this.sourceDef.getFileSuffix(),".verf") +" "+target_file_path+"/";
				logger.info(sh+"复制验证文件开始！");
				String[] str2=new String[]{sh};
				ShellUtils.exec(str2);
//-----------------------copy--校验文件 -------end---------------授权--start---

				String SJH_DEL_TAG = ParamUtil.getParamValue("SJH_DEL_FILE_TAG");
				if(null!=SJH_DEL_TAG && "Y".equals(SJH_DEL_TAG)){
					//删除源文件
					try{
						String rmSourceFile ="rm -rf "+this.tableTask.getTableName();
						String rmSourceHeaderFile ="rm -rf "+this.tableTask.getTableName()+".header";
						String rmVerfFile="rm -rf "+this.tableTask.getTableName().replace(this.sourceDef.getFileSuffix(),".verf");
						//        C_CT_LOC_DOM_BUYER_ARRIV_PROD_CONT.dat
						//EDA_DDP_C_CT_LOC_DOM_BUYER_ARRIV_PROD_CONT_U_20230526.dat
						//        O_CCS_ACCT.dat
						//DLA_DDP_O_CCS_ACCT_20230510.dat
						String rmFartherFile = "rm -rf "+fatherFileName(this.tableTask.getTableName(),this.sourceDef.getFileSuffix())+this.sourceDef.getFileSuffix();
						String rmFartherHeaderFile ="rm -rf "+ fatherFileName(this.tableTask.getTableName(),this.sourceDef.getFileSuffix())+this.sourceDef.getFileSuffix()+".header";
						logger.info("开始删除！"+rmSourceFile);
						logger.info("开始删除！"+rmSourceHeaderFile);
						logger.info("开始删除！"+rmVerfFile);
						logger.info("开始删除！"+rmFartherFile);
						logger.info("开始删除！"+rmFartherHeaderFile);
						ShellUtils.callShellStr(rmSourceFile);
						ShellUtils.callShellStr(rmVerfFile);
						ShellUtils.callShellStr(rmSourceHeaderFile);
						ShellUtils.callShellStr(rmFartherFile);
						ShellUtils.callShellStr(rmFartherHeaderFile);
					}catch(Exception e){
						e.printStackTrace();
						logger.error("删文件异常"+e.getMessage());
					}
				}

				// 若是增量、定时脱敏 ，生成 .mask 文件 的文件 1、全量 2、增量  1、定时 2、手动
				if ("2".equals(this.task.getPretreatmentLock())
					//	&&1==this.task.getExecuteWay() 
						) {
					FileUtils.saveFile(this.tableTask.getTableName()+".mask","");
				}
			} catch (Exception e) {
				e.printStackTrace();
				logger.error(this.sourceFilePath+"线程"+this.thread_num+"文件脱敏异常"+e.getMessage());
				// TODO Auto-generated catch block
				retMsg.setRetCode("9999");
				retMsg.setRetMessage("文件脱敏异常"+e.getMessage());
				Helper.insertTableErrorInf(task, tableTask, "", "", "", 0, "文件脱敏异常:"+e.getMessage());  
			}finally{
				try{
					if(null!=inputStreamReader ){ inputStreamReader.close(); inputStreamReader=null; }
					 if(null!=bis ){ bis.close(); bis=null; }
					 if(null!=reader ){ reader.close(); reader=null; }
					 if(null!=bw ){ bw.close(); bw=null; }
					 if(null!=writer ){ writer.close(); writer=null; }
				}catch(Exception e){
					
				}
				
				this.tableTask.setSourceCount(sLength);
				this.tableTask.setExecuteCount(null);
				
				if("0000".equals(retMsg.getRetCode())){
					this.tableTask.setTargetCount(kLength);
				
				}
				
				long noMaskingCount = null == ParamUtil.getParamValue("NOMASKINGCOUNT")?10:Long.valueOf(ParamUtil.getParamValue("NOMASKINGCOUNT"));
				
				//long noMaskingCount = null == ParamUtil.getParamValue("NOMASKINGCOUNT")?10:Long.valueOf(ParamUtil.getParamValue("NOMASKINGCOUNT"));
				
				//logger.info("源表数据量tableTotal+："+sLength+"未脱敏阈值noMaskingCount=：" +noMaskingCount+"|未脱敏数据量=:"+notMaskingTotal);
				
				//long noMaskingCount = sLength*noMaskingRate/100;
				//logger.info("源表数据量tableTotal+："+sLength+ "未脱敏阈值noMaskingCount=："+noMaskingCount+"|未脱敏数据量=:"+notMaskingTotal);
				
				 noMaskingCount = noMaskingCount==0?1:noMaskingCount;
				
				 updateTableTaskStatus( retMsg, this.tableTask);//更新表任务状态
				 
				 if(autoCheck){//自动复核
						TableTaskMapper tableTaskMapper = (TableTaskMapper)SpringUtil.getBean("tableTaskMapper");
						TableTask _tableTask = tableTaskMapper.selectByPrimaryKey(tableTask.getTableId());
						if(notMaskingTotal >= noMaskingCount){
							tableTask.setRetmessage("未脱敏数据量超过"+notMaskingTotal+"条！");
							tableTask.setStatus(5);//失败
							TableTaskManager.updateTableTask(tableTask);
						}
					}
				 
				//更新表历史任务
				updateTaleHis(tableTask, task);


				String targetId = task.getTargetId();
				String BJ_BANK_CHOWN = ParamUtil.getParamValue("BJ_BANK_CHOWNFILE");



				String chown = "mv "+target_file_path+this.fileName+this.target_fileSuffix+".gtp! "+target_file_path+this.fileName+this.target_fileSuffix;
				logger.info("文件重命名命令=："+chown);
				ShellUtils.callShellStr(chown);

				 chown = BJ_BANK_CHOWN+" "+target_file_path+this.fileName+this.target_fileSuffix;
				logger.info("授权命令=："+chown);
				ShellUtils.callShellStr(chown);
				chown = BJ_BANK_CHOWN+" "+target_file_path+this.fileName+".verf";
				logger.info("授权命令=："+chown);
				ShellUtils.callShellStr(chown);
				String BJ_CHMOD = "chmod 777 ";

				String chomd = BJ_CHMOD+" "+target_file_path+this.fileName+this.target_fileSuffix;
				logger.info("授权命令=："+chomd);
				ShellUtils.callShellStr(chomd);
				chomd =  BJ_CHMOD+" "+target_file_path+this.fileName+".verf";
				logger.info("授权命令=："+chomd);
				ShellUtils.callShellStr(chomd);
//--------------------------------------------------------------授权---end--


				logger.info(this.sourceFilePath+"线程"+this.thread_num+"|目标文件=："+target_file_path+this.fileName+this.target_fileSuffix+"结束!");
				
				try {//脱敏后生成 .OK文件
					String okFile = ParamUtil.getParamValue("CREATE_OK_FILE");
					logger.info("okFile ==" + okFile);
					if("Y".equalsIgnoreCase(okFile)){
						File f1 = new File(target_file_path+this.fileName+this.target_fileSuffix+".OK");
					}
				} catch (Exception e1) {
					logger.error(e1.getMessage());
				}
			}



			//脱敏失败的处理方式
			/*	压缩文件路径
			 * 文件是abc.tar，指定的输出目录是/tmp/，那么：
				 a)系统自动创建/tmp/abc.succ子目录，存放所有不用脱敏的文件和脱敏后的文件，保持原来的目录结构,无需打包。 
				b)系统自动创建/tmp/abc.fail子目录，存放所有格式支持，但是脱敏失败的文件，保持原来的目录结构,无需打包。
				 c)系统自动创建/tmp/abc.illegal子目录，存放所有格式不支持的文件，保持原来的目录结构,无需打包。*/
			//	String target_file_path = StringUtils.getNewFilePath(this.targetDef.getFilePath());//获取目标路径
		//	moveFailFiles(retMsg);
		
	}
	
	
	/**
	 * 更新表任务状态
	 * @param retMsg
	 */
	private void updateTableTaskStatus(RetMsg retMsg,TableTask tableTask){
		
		logger.info("tableTask.getExecuteCount()==:"+tableTask.getExecuteCount());
		Helper helper = new Helper();
		 String retCode = retMsg.getRetCode();
		 String retMessage = retMsg.getRetMessage();
		 
		 logger.info("retCode==:"+retCode+"|retMessage=:"+retMessage);
		 
		 if(null!= retCode && (retCode.equals("0000") || retCode.equals("0001"))){
				tableTask.setStatus(4);
		 }else if(null!= retCode && retCode.equals("9998")){
			 tableTask.setStatus(7);
		 }else{
			 tableTask.setStatus(5);
		 }
		 logger.debug(tableTask.getTableName()+"|||tableTask.getStartDate()==:"+tableTask.getStartDate());
	  	tableTask.setRetmessage(retCode+";"+retMessage);
	  	tableTask.setEndDate(new Date());
		
		helper.updateTableTask(tableTask);//更新表状态
	}
	
/*	private void maskingFile(String target_file_path,String sb,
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
		    		  logger.info(this.sourceFilePath+"线程"+this.thread_num+"线程手动执行结束!");
		    		  retMsg.setRetCode("9998");
					  retMsg.setRetMessage("停止");
					  this.tableTask.setStatus(7);
					  updateTableTaskStatus( retMsg, this.tableTask);//更新表任务状态
					  return;
					//	break;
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
				updateTableTaskStatus( retMsg, tableTask);//更新表任务状态
				logger.info(this.sourceFilePath+"线程"+this.thread_num+"结束!");
				
			}
	}*/
	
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
	/**
	 * 脱敏失败后对失败后的文件
	 */
	private void moveFailFiles(RetMsg retMsg) {
		// 失败状态
		if ("C".equals(this.sourceDef.getFileHeader()) &&retMsg.getRetCode()!=null&& !("0000").equals(retMsg.getRetCode()) && !("0001").equals(retMsg.getRetCode())) {
			String prefix = tableTask.getTargetTableName().indexOf(File.separatorChar) == -1 ? null
					: tableTask.getTargetTableName().substring(0,
							tableTask.getTargetTableName().indexOf(File.separatorChar));
			//目标成功路径
			String target_succ_fileName = StringUtils.getNewFilePath(this.targetDef.getFilePath()) + this.fileName + this.target_fileSuffix;
			// 失败文件夹路径：
			File target_fail_File_path = new File(StringUtils.getNewFilePath(this.targetDef.getFilePath()) + new StringBuilder(tableTask.getTargetTableName())
					.insert(prefix.length(), (prefix.length() == 0 ? "fail/" : ".fail")).toString()+this.target_fileSuffix);
			if(!target_fail_File_path.getParentFile().exists()) {
				target_fail_File_path.getParentFile().mkdirs();
			}
			try {
				org.apache.commons.io.FileUtils.moveFile(new File(target_succ_fileName),target_fail_File_path);
			} catch (IOException e) {
				logger.info("移动脱敏失败的文件时异常：" +target_succ_fileName);
				e.printStackTrace();
			}
		/*	String[] sedStr = new String[] {
					// 移动到失败的文件夹中
					//" mkdir -p "+target_fail_File_path.getParentFile().getPath() +";"+
					"mv -f " + target_succ_fileName + " " + target_fail_File_path.getParentFile().getPath() + " ; " };
			logger.info("脱敏失败，移动到失败文件夹中：" + sedStr[0]);
			ShellUtils.exec(sedStr);*/

		}
	}





	private static String fatherFileName(String fileName,String fileSuffix){
		String fatherFileName = "";
		try {
			if (null != fileName && fileName.indexOf("EDA_DDP") >= 0) {
				//        C_CT_LOC_DOM_BUYER_ARRIV_PROD_CONT.dat
				//EDA_DDP_C_CT_LOC_DOM_BUYER_ARRIV_PROD_CONT_U_20230526.dat
				fatherFileName = fileName.split("_U_")[0];
				fatherFileName = fatherFileName.replace("EDA_DDP_", "");

			} else if (null != fileName && fileName.indexOf("DLA_DDP") >= 0) {
				//        O_CCS_ACCT.dat
				//DLA_DDP_O_CCS_ACCT_20230510.dat
				fatherFileName = fileName.replace("DLA_DDP_", "");
				fatherFileName = fatherFileName.substring(0, fatherFileName.length() - (9 + fileSuffix.length()));
			} else if (null != fileName && fileName.indexOf("AIP_DDP") >= 0) {
				//        F_BDP_R_CORP_CUST_DZH_LABEL.dat
				//AIP_DDP_F_BDP_R_CORP_CUST_DZH_LABEL_20231012.dat
				fatherFileName = fileName.replace("AIP_DDP_", "");
				fatherFileName = fatherFileName.substring(0, fatherFileName.length() - (9 + fileSuffix.length()));
			}else if (null != fileName && fileName.indexOf("PIM_DDP_MML") >= 0) {
				//        MML_F_EVT_DEBIT_EPC_TRANS_20231225.dat
				//PIM_DDP_MML_F_EVT_DEBIT_EPC_TRANS_20231225.dat
/*
				M_PIM_S_CODE_TRANS_CODE_DCIND.dat
				M_PIM_S_CODE_TRANS_CODE_DCIND.dat.header
				rm -rf /data/shujuhu/PIM_DDP_MML_M_PIM_S_CODE_TRANS_CODE_DCIND_20240111.dat
						rm -rf /data/shujuhu/PIM_DDP_MML_M_PIM_S_CODE_TRANS_CODE_DCIND_20240111.dat.header
						开始删除！rm -rf /data/shujuhu/PIM_DDP_MML_M_PIM_S_CODE_TRANS_CODE_DCIND_20240111.verf
						开始删除！rm -rf /data/shujuhu/MML_M_PIM_S_CODE_TRANS_CODE_DCIND.dat
						开始删除！rm -rf /data/shujuhu/MML_M_PIM_S_CODE_TRANS_CODE_DCIND.dat.header*/

				fatherFileName = fileName.replace("PIM_DDP_MML_", "");
				fatherFileName = fatherFileName.substring(0, fatherFileName.length() - (9 + fileSuffix.length()));
			}else if (null != fileName && fileName.indexOf("PIM_DDP_BUM") >= 0) {
				//        MML_F_EVT_DEBIT_EPC_TRANS_20231225.dat
				//PIM_DDP_MML_F_EVT_DEBIT_EPC_TRANS_20231225.dat
/*
				M_PIM_S_CODE_TRANS_CODE_DCIND.dat
				M_PIM_S_CODE_TRANS_CODE_DCIND.dat.header
				rm -rf /data/shujuhu/PIM_DDP_MML_M_PIM_S_CODE_TRANS_CODE_DCIND_20240111.dat
						rm -rf /data/shujuhu/PIM_DDP_MML_M_PIM_S_CODE_TRANS_CODE_DCIND_20240111.dat.header
						开始删除！rm -rf /data/shujuhu/PIM_DDP_MML_M_PIM_S_CODE_TRANS_CODE_DCIND_20240111.verf
						开始删除！rm -rf /data/shujuhu/MML_M_PIM_S_CODE_TRANS_CODE_DCIND.dat
						开始删除！rm -rf /data/shujuhu/MML_M_PIM_S_CODE_TRANS_CODE_DCIND.dat.header*/

				fatherFileName = fileName.replace("PIM_DDP_BUM_", "");
				fatherFileName = fatherFileName.substring(0, fatherFileName.length() - (9 + fileSuffix.length()));
			}else if (null != fileName && fileName.contains("EDW_DDP_")) {
				fatherFileName = fileName.replace("EDW_DDP_", "");
				fatherFileName = fatherFileName.substring(0, fatherFileName.length() - (9 + fileSuffix.length()));
				if(fileName.contains("WEXP_")) {
					fatherFileName = fatherFileName.replace("WEXP_", "");
				}
			}else {
				fatherFileName = fileName;

			}
		}catch(Exception e){
			return null;
		}

		return fatherFileName;
	}

	public static void main(String[] arg){
		//        C_CT_LOC_DOM_BUYER_ARRIV_PROD_CONT.dat
		//EDA_DDP_C_CT_LOC_DOM_BUYER_ARRIV_PROD_CONT_U_20230526.dat
		//        O_CCS_ACCT.dat
		//DLA_DDP_O_CCS_ACCT_20230510.dat
		String f1 = "/data/shujuhu/EDA_DDP_C_CT_LOC_DOM_BUYER_ARRIV_PROD_CONT_U_20230526.dat";
		String f2 = "/data/shujuhu/DLA_DDP_O_CCS_ACCT_20230510.dat";

		System.out.println(f1+"|"+fatherFileName(f1,".dat"));
		System.out.println(f2+"|"+fatherFileName(f2,".dat"));
	}
	
}
