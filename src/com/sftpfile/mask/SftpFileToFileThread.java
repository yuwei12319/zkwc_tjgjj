package com.sftpfile.mask;

import java.io.BufferedInputStream;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.LineNumberReader;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.util.Date;
import java.util.List;

import org.apache.log4j.Logger;

import com.core.mask.TableTaskManager;
import com.core.pool.ThreadPool;
import com.core.scan.MaskingInfo;
import com.core.utils.FileUtils;
import com.core.utils.Helper;
import com.core.utils.RetMsg;
import com.core.utils.StringUtils;
import com.jcraft.jsch.ChannelSftp;
import com.jcraft.jsch.JSchException;
import com.jcraft.jsch.SftpException;
import com.sftpfile.entity.SftpFile;
import com.sftpfile.utils.SftpFileUtil;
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

import Edms.StringEncrypter;
import Edms.StringEncrypter.EncryptionException;
import beans.JavaClassReaderInterface;

/**
 * @author yuwei
 *excle文件脱敏线程
 *Jan 2, 2017 3:44:59 PM
 */
@SuppressWarnings({"unused","rawtypes"})
public class SftpFileToFileThread implements Runnable{

	private static Logger logger = Logger.getLogger(SftpFileToFileThread.class);  
	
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
	
	public SftpFileToFileThread(int thread_num,String sourceFilePath,
			String fileName,String cols,SourceTargetDef sourceDef,
			SourceTargetDef targetDef,Users users,Task task,
			String rulesPath,String interfaceUrl,
			String table_id,ThreadPool pool,TableTask tableTask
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
	
	@Override
	public void run() {
		
		RetMsg  retMsg = new RetMsg();//返回信息
		
		Helper helper = new Helper();//帮助类
		this.tableTask.setStartDate(null);
		
		String skipDirtyData = this.tableTask.getSkipDirtyData();//是否跳过脏数据
		
		logger.info(this.sourceFilePath+this.fileName+"线程"+this.thread_num+"启动!脏数据是否开启::"+skipDirtyData);
		logger.info("算法rulesPath=:"+this.rulesPath+"||接口interfaceUrl=:"+this.interfaceUrl);
		
		this.fileSeparator = FileUtils.getFileSeparator(this.fileSeparator);//获取源分隔符,特殊处理下.
		
		this.target_fileSeparator = FileUtils.getFileSeparator(this.target_fileSeparator);//获取目标分割符,特殊处理下
		
		this.target_fileSeparator = this.target_fileSeparator.replace("\\|","|");
		
		String target_file_path = StringUtils.getNewFilePath(this.targetDef.getFilePath());//获取目标路径
		
		TableTaskManager.updateNullTableTaskEndDate(this.table_id);//表任务结束时间设置称空!
		TableTaskManager.updateTableTaskStatus(this.table_id, 3);//表任务状态设置称3执行中
		TableTaskManager.updateTableTaskStartDate(this.table_id, new Date());//表任务开始时间
		
		MaskingInfo maskingInfo = null;//算法信息
		
		SftpFileUtil SftpFileUtil = new SftpFileUtil();
		
		 SftpFile targetSftpFile = new SftpFile();//目标sftp
		 SftpFile sftpFile = new SftpFile(); //源sftp
		try{
		try {
			maskingInfo = helper.getRuleAssigns(this.rulesPath,this.interfaceUrl,this.table_id);//获取脱敏信息:算法及脱敏列s
		} catch (IOException e2) {
			retMsg.setRetCode("9972");
			retMsg.setRetMessage("获取算法信息异常:"+e2.getMessage());
			logger.error(this.sourceFilePath+"线程"+this.thread_num+"retCode=9972;retMessage"+"获取算法信息异常:"+e2);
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
		 
		 String targetSftpFilePath = this.targetDef.getFilePath();
		 
		
		
		 InputStream header_is = null;
		 InputStream is = null;
		  try {
				 sftpFile = getSftpFile(sourceDef);
				 sftpFile.setFileCharacter(this.sourceDef.getFileCharset());
				 targetSftpFile = getSftpFile(this.targetDef);//获取channel
				 this.sourceFilePath = this.sourceDef.getFilePath();
				logger.info("file==:"+this.sourceFilePath+this.fileName+this.fileSuffix);
				 if(this.sourceDef.getFileHeader().equals("Y")){
				header_is  = SftpFileUtil.getIsByReadFile(sftpFile, this.sourceFilePath+this.fileName+this.fileSuffix+".header");
				 }
				is = SftpFileUtil.getIsByReadFile(sftpFile, this.sourceFilePath+this.fileName+this.fileSuffix);
			  cols =  SftpFileUtil.getfileColsByPath(sftpFile, header_is, is, this.fileHeader, this.fileSuffix, this.strFileCharacter, this.fileSeparator);
			logger.info(">>cols>>::"+cols);
		} catch (Exception e) {
			//并行太多，容易造成创建目录失败，失败后停顿1秒再创建
			try {
			    Thread.sleep(1000);//停顿1秒
			   } catch (InterruptedException e1) {
			    // TODO Auto-generated catch block
			    e1.printStackTrace();
			   }
			
			  try {
				  sftpFile = getSftpFile(sourceDef);
				  sftpFile.setFileCharacter(this.sourceDef.getFileCharset());
				  targetSftpFile = getSftpFile(this.targetDef);//获取channel
					 this.sourceFilePath = this.sourceDef.getFilePath();
					logger.info("file==:"+this.sourceFilePath+this.fileName+this.fileSuffix);
					 if(this.sourceDef.getFileHeader().equals("Y")){
					header_is  = SftpFileUtil.getIsByReadFile(sftpFile, this.sourceFilePath+this.fileName+this.fileSuffix+".header");
					 }
					is = SftpFileUtil.getIsByReadFile(sftpFile, this.sourceFilePath+this.fileName+this.fileSuffix);
				  
				  cols =  SftpFileUtil.getfileColsByPath(sftpFile, header_is, is, this.fileHeader, this.fileSuffix, this.strFileCharacter, this.fileSeparator);
				
				logger.info(">>cols>>::"+cols);
			  }catch(Exception e1){
				//并行太多，容易造成获取列失败，失败后停顿2秒再创建
					try {
					    Thread.sleep(2000);//停顿2秒
					   } catch (InterruptedException e2) {
					    // TODO Auto-generated catch block
					    e1.printStackTrace();
					   }
					
					  try {
						  sftpFile = getSftpFile(sourceDef);
						  sftpFile.setFileCharacter(this.sourceDef.getFileCharset());
						  targetSftpFile = getSftpFile(this.targetDef);//获取channel
							 this.sourceFilePath = this.sourceDef.getFilePath();
							logger.info("file==:"+this.sourceFilePath+this.fileName+this.fileSuffix);
							 if(this.sourceDef.getFileHeader().equals("Y")){
							header_is  = SftpFileUtil.getIsByReadFile(sftpFile, this.sourceFilePath+this.fileName+this.fileSuffix+".header");
							 }
							is = SftpFileUtil.getIsByReadFile(sftpFile, this.sourceFilePath+this.fileName+this.fileSuffix);
						  
						  cols =  SftpFileUtil.getfileColsByPath(sftpFile, header_is, is, this.fileHeader, this.fileSuffix, this.strFileCharacter, this.fileSeparator);
						
						logger.info(">>cols>>::"+cols);
					  }catch(Exception e2){
						  logger.error(this.sourceFilePath+"线程"+this.thread_num+"retCode=9982;retMessage=获取列信息异常:",e2);
							 retMsg.setRetCode("9982");
							 retMsg.setRetMessage("获取列信息异常:"+e2.getMessage());
							 updateTableTaskStatus( retMsg, this.tableTask);//更新表任务状态
							 Helper.insertTableErrorInf(task, tableTask, "", "", "", 0, "获取列信息异常:"+e2.getMessage());
							 return;
					  }
				  
			  }
			 
		}finally{
			try {
				if(null != header_is){
					header_is.close();
				}
				if(null != is){
					is.close();
				}
			} catch (IOException e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
			}
			
		}
		
		String createpath = null;
		 try {
				//f.createNewFile();
			 createpath = targetSftpFilePath+this.fileName+this.fileSuffix;
				SftpFileUtil.createDir( createpath, targetSftpFile);
				  
			} catch (Exception e) {
				//并行太多，容易造成创建目录失败，失败后停顿1秒再创建
				try {
				    Thread.sleep(1000);//停顿1秒
				   } catch (InterruptedException e1) {
				    // TODO Auto-generated catch block
				    e1.printStackTrace();
				   }
				try{
					createpath = targetSftpFilePath+this.fileName+this.fileSuffix;
					SftpFileUtil.createDir( createpath, targetSftpFile);
				
				}catch(Exception e1){
					e1.printStackTrace();
					// TODO Auto-generated catch block
					//e.printStackTrace();
					logger.error("创建文件夹"+createpath+"异常："+e1);
					
					 retMsg.setRetCode("9999");
					 retMsg.setRetMessage("创建文件夹异常！");
					 updateTableTaskStatus( retMsg, this.tableTask);//更新表任务状态
					return;
				}
				
			}
		
		 try {
				//f.createNewFile();
				  
				 // SftpFileUtil.deleteFile(targetSftpFile, targetSftpFilePath,this.fileName+this.fileSuffix);
			 SftpFileUtil.deleteFile(targetSftpFile, targetSftpFilePath,targetSftpFilePath+this.fileName+this.fileSuffix);
				  
			} catch (Exception e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
				logger.error("删除文件"+targetSftpFilePath+this.fileName+this.fileSuffix+"异常,可能文件并不存在,继续往下执行!"+e);
			}
			
		  if(null==cols || cols.trim().length()<=0){
			  logger.info(this.sourceFilePath+this.fileName+"线程"+this.thread_num+"retCode=0001;retMessage=导入完成,文件内容为空!");
			//  File f = new File(target_file_path+this.fileName+this.target_fileSuffix);
			  
			  try {
					//f.createNewFile();
					//  SftpFileUtil.deleteFile(targetSftpFile, targetSftpFilePath,this.fileName+this.fileSuffix);
				  	logger.info("开始写文件=："+targetSftpFilePath+this.fileName+this.fileSuffix);
					  SftpFileUtil.writeFile(targetSftpFile, targetSftpFilePath, targetSftpFilePath+this.fileName+this.fileSuffix, "");
				} catch (Exception e) {
					// TODO Auto-generated catch block
					logger.error(targetSftpFilePath+this.fileName+this.fileSuffix+"写文件异常："+e);
					e.printStackTrace();
				}
			 
				 retMsg.setRetCode("0001");
				 retMsg.setRetMessage("导入完成,文件内容为空!");
				 updateTableTaskStatus( retMsg, this.tableTask);//更新表任务状态
				return;
		  }
			
		  if(this.target_fileHeader.equals("Y") ){//没有header文件有列名跳过第一行数据

			 // FileUtils.saveFile(target_file_path+this.fileName+this.target_fileSuffix+".header", cols);
			  try {
				SftpFileUtil.writeFile(targetSftpFile, targetSftpFilePath, targetSftpFilePath+this.fileName+this.target_fileSuffix+".header", cols);
			} catch (JSchException e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
				logger.error(targetSftpFilePath+this.fileName+this.target_fileSuffix+".header"+"写头文件异常："+e);
			} catch (SftpException e) {
				// TODO Auto-generated catch block
				logger.error(targetSftpFilePath+this.fileName+this.target_fileSuffix+".header"+"写头文件异常："+e);
				e.printStackTrace();
			}
		  }
		  
		  String[]  colnames=cols.split(this.fileSeparator,-1);//替换掉每行的回车符及分割字段   
		  
		  InputStream is1 = null;
			BufferedReader reader = null;
		  long length=0;
		  long error_length=0;
		try {
			is1 = sftpFile.getChannel().get( this.sourceFilePath+this.fileName+this.fileSuffix);
			reader = new BufferedReader(new InputStreamReader(is1,this.strFileCharacter));
		//	char[] buffer = new char[1024];
		//	int a;
			
			targetSftpFile.getChannel().cd(targetSftpFilePath);
			
			 String colName = "";
			 int index = -1;
			
			 StringBuffer strNew = new StringBuffer();
			 
			//while ((a = reader.read(buffer, 0, buffer.length)) != -1) {
			 String line="";
			//	while((line = reader.readLine()) != null){
			// while ((a = reader.read(buffer, 0, buffer.length)) != -1) {
			 String s =reader.readLine();
			 while (s  != null) {
				
			//	String s =line;
				 if(this.pool.IS_POOL_STOP){
		    		  logger.info("线程手动执行结束!");
						break;
					}
				 
			//	String s = new String(buffer, 0, a);
				
				length++;
				
				  if(this.fileHeader.equals("N") && length==1 ){//没有header文件有列名跳过第一行数据
						strNew.append(s).append("\n");
						s =reader.readLine();
            			continue;
				  }
				
				//--------------------------------------
				String[] temp = s.split(this.fileSeparator,-1);//若干最后n位都是切割符，split(" ")不会继续切分，split(" ", -1)会继续切分
				
			//	logger.info(">>temp>>==:"+temp);
				
				
				
				if(colnames.length!=temp.length){
					
					error_length++;
					if(error_length<=10){
						logger.error(error_length+">>colnames.length=:"+colnames.length+"||temp.length=:"+temp.length+"|this.fileSeparator=:"+this.fileSeparator
								
								//+"SS=:"+s
								);	
					}
					
            		//列s与内容s不一致!
            		
            		if("Y".equals(skipDirtyData)){//跳过脏数据
       		
            			strNew.append(s).append("\n");
            			
            			if(length%this.tableTask.getSubmitNumber()==0){
        					InputStream inputStream = null;
        					try{
        						inputStream = new ByteArrayInputStream(strNew.toString().getBytes(this.targetDef.getFileCharset()));
        						strNew.setLength(0);
        						targetSftpFile.getChannel().put(inputStream,this.fileName+this.fileSuffix,2);	
        					}catch(Exception e){
        						
        					}finally{
        						if(null != inputStream){
        							inputStream.close();	
        						}
        						
        						
        					}
        					
        					
        				}
            			 if(this.pool.IS_POOL_STOP){
       		    		  logger.info("线程手动执行结束!");
       						break;
       					}
            			
            			s =reader.readLine();
            			continue;
				  
            		}
				}
				
				for(int j=0;j<temp.length;j++){
					
					 colName = colnames[j];
					  index = colNames.indexOf(colName);
					  
					  
//					  logger.info(">>colNames==:"+colNames+"||colName=:"+colName);
           		
           		if(index>=0){
           			//脱敏
           			try {
           				if(StringUtils.isTagStartEndChar(temp[j],"\"")){
           					
           					strNew.append("\""+clReader[index].encrypt(
          							 
          							 StringUtils.subFristAndEndChar(temp[j],"\"")
          					 )+"\"");
           					
           					 
           				}else{
           					strNew.append(clReader[index].encrypt(temp[j]));
           				}
						} catch (Exception e) {
							e.printStackTrace();
						}
           		}
           		else{
           			strNew.append(temp[j]);
           		}
           		if(j!=temp.length-1){
           			strNew.append(this.target_fileSeparator);
           		}
           	}
				
				strNew.append("\n");
				//--------------------------------------
				
			//	logger.info(">>strNew==:"+strNew);
				
				/*if(length%1000==0){
					logger.info("length==:"+length);
				}*/
				
				if(length%this.tableTask.getSubmitNumber()==0){
					InputStream inputStream = null;
					try{
						inputStream = new ByteArrayInputStream(strNew.toString().getBytes(this.targetDef.getFileCharset()));
						strNew.setLength(0);
						targetSftpFile.getChannel().put(inputStream,targetSftpFilePath+this.fileName+this.fileSuffix,2);	
					}catch(Exception e){
						e.printStackTrace();
						logger.error(this.sourceFilePath+this.fileName+"线程"+this.thread_num+"写入文件脱敏失败"+e);
						retMsg.setRetCode("9999");
						retMsg.setRetMessage("脱敏失败!"+e.getMessage());
						e.printStackTrace();
						updateTableTaskStatus( retMsg, this.tableTask);//更新表任务状态
						return;
					}finally{
						inputStream.close();
					}
					
					
				}
				s =reader.readLine();
			}
				
				if(strNew.length()>=1){
					InputStream inputStream = null;
					try{
					 inputStream = new ByteArrayInputStream(strNew.toString().getBytes(this.targetDef.getFileCharset()));
					strNew.setLength(0);
					targetSftpFile.getChannel().put(inputStream, targetSftpFilePath+this.fileName+this.fileSuffix,2);
					}catch(Exception e){
						e.printStackTrace();
						logger.error(this.sourceFilePath+this.fileName+"线程"+this.thread_num+"写入文件脱敏失败"+e);
						retMsg.setRetCode("9999");
						retMsg.setRetMessage("脱敏失败!"+e.getMessage());
						e.printStackTrace();
						updateTableTaskStatus( retMsg, this.tableTask);//更新表任务状态
						return;
					}finally{
						inputStream.close();
					}
				}
				
		} catch (Exception e) {
			retMsg.setRetCode("9999");
			retMsg.setRetMessage("脱敏失败!"+e.getMessage());
			e.printStackTrace();
			logger.error(this.sourceFilePath+this.fileName+"线程"+this.thread_num+"脱敏失败"+e);
			updateTableTaskStatus( retMsg, this.tableTask);//更新表任务状态
			return;
		}finally{
			
			try {
				if(null != is1)
				is1.close();
				if(null !=reader)
				reader.close();
			} catch (IOException e1) {
				// TODO Auto-generated catch block
				e1.printStackTrace();
			}
			
		}
			
		retMsg.setRetCode("0000");
		retMsg.setRetMessage("脱敏成功!");
		
		this.tableTask.setTargetCount(length);
		this.tableTask.setSourceCount(length);
		updateTableTaskStatus( retMsg, this.tableTask);//更新表任务状态
		//更新表历史任务
		updateTaleHis(tableTask, task);
		logger.info(this.sourceFilePath+this.fileName+"线程"+this.thread_num+"结束!");

		}catch(Exception e){
			e.printStackTrace();
			logger.error(this.sourceFilePath+this.fileName+"线程"+this.thread_num+"脱敏异常："+e);
		}finally{
			try {
				SftpFileUtil.closeChannel(sftpFile);
				logger.info("关闭源sftp连接成功！");
				SftpFileUtil.closeChannel(targetSftpFile);
				logger.info("关闭目标sftp连接成功！");
			} catch (JSchException e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
			}
			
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
							  logger.info(this.sourceFilePath+this.fileName+"线程"+this.thread_num+"提交:"+this.submitRate);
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
				  logger.info(this.sourceFilePath+this.fileName+"线程"+this.thread_num+"提交:"+kLength);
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
				logger.info(this.sourceFilePath+this.fileName+"线程"+this.thread_num+"结束!");
				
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
	
	/**
	 * 获取sftp连接
	 * @param sourceTargetDef
	 * @return
	 * @throws EncryptionException
	 * @throws JSchException
	 */
	SftpFile getSftpFile(SourceTargetDef sourceTargetDef) throws EncryptionException, JSchException{
		StringEncrypter stringEncrypter = new StringEncrypter("DESede");
		
		SftpFile sftpFile =  new SftpFile(); 
		sftpFile.setHost(sourceTargetDef.getIpAddress());
		sftpFile.setPasswd(stringEncrypter.decrypt(sourceTargetDef.getDatabasePassword()));
		sftpFile.setPort(sourceTargetDef.getPortNumber());
		sftpFile.setUser(sourceTargetDef.getDatabaseUser());
		
		return SftpFileUtil.getSftpFile(sftpFile);//获取channel
		
	}
}
