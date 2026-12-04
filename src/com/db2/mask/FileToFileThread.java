package com.db2.mask;

import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.LineNumberReader;
import java.io.OutputStreamWriter;
import java.util.Date;
import java.util.List;
import org.apache.log4j.Logger;
import beans.JavaClassReaderInterface;
import com.core.pool.ThreadPool;
import com.core.scan.MaskingInfo;
import com.core.utils.FileUtils;
import com.core.utils.Helper;
import com.core.utils.RetMsg;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.entity.Users;

/**
 * @author yuwei
 *excle文件脱敏线程
 *Jan 2, 2017 3:44:59 PM
 */
public class FileToFileThread implements Runnable{

	private static Logger logger = Logger.getLogger(FileToFileThread.class);  
	
	private Task task = null;
	
	private ThreadPool pool =null;
	
	private Users users = null;//用户信息
	
	private SourceTargetDef sourceDef = null;//源信息
	
	private SourceTargetDef targetDef = null;//目标信息
	
	
	String fileHeader;//文件头文件Y:有头文件，N无头文件有列名，T无头文件无列名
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
	
	String fileSuffix = null;//文件后缀
	
	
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
	
	public FileToFileThread(int thread_num,String sourceFilePath,
			String fileName,String cols,SourceTargetDef sourceDef,
			SourceTargetDef targetDef,Users users,Task task,
			String rulesPath,String interfaceUrl,
			String table_id,ThreadPool pool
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
	}
	
	@Override
	public void run() {
		
		this.fileSeparator = FileUtils.getFileSeparator(this.fileSeparator);
		
		//this.target_fileSeparator = this.targetDef.getFileSeparator();
		
		this.target_fileSeparator = FileUtils.getFileSeparator(this.target_fileSeparator);

		RetMsg  retMsg = new RetMsg();
		
		Helper helper = new Helper();
		
		TableTask tableTask = new TableTask();
		tableTask.setTableId(this.table_id);
		tableTask.setStartDate(new Date());
		tableTask.setStatus(3);
		tableTask.setEndDate(null);
		helper.updateTableTask(tableTask);
		
		
		MaskingInfo maskingInfo = null;//算法信息
		
		try {
			maskingInfo = helper.getRuleAssigns(this.rulesPath,this.interfaceUrl,this.table_id);
		} catch (IOException e2) {
			retMsg.setRetCode("9972");
			retMsg.setRetMessage("获取算法信息异常:"+e2.getMessage());
			
			logger.error("retCode=9972;retMessage"+"获取算法信息异常:"+e2.getMessage());
			updateTableTaskStatus( retMsg, tableTask);//更新表任务状态
			return ;
		}
		
		String retCode = maskingInfo.getRetCode();
		String retMessage = maskingInfo.getRetMessage();
		
		if(!"0000".equals(retCode)){
			retMsg.setRetCode(retCode);
			retMsg.setRetMessage(retMessage);
			logger.error("获取算法异常:retCode="+retCode+";retMessage="+retMessage);
			updateTableTaskStatus( retMsg, tableTask);//更新表任务状态
			return;
		}
		
		List colNames = (List)maskingInfo.getMaskCols();
		JavaClassReaderInterface[] clReader= (JavaClassReaderInterface[])maskingInfo.getClReaders();
		
		 String cols= "";//列信息
			
		//有列名   按文件中的列信息获取
		  try {
			cols =  FileUtils.getfileColsByPath(this.sourceFilePath,this.fileHeader, this.fileSuffix, this.strFileCharacter, this.fileSeparator);
			logger.debug(">>cols>>::"+cols);
		} catch (Exception e) {
			 logger.error("retCode=9982;retMessage=获取列信息异常:"+e.getMessage());
			 retMsg.setRetCode("9982");
			 retMsg.setRetMessage("获取列信息异常:"+e.getMessage());
			 updateTableTaskStatus( retMsg, tableTask);//更新表任务状态
			return;
		}
		  
		  if(null==cols || cols.trim().length()<=0){
			  logger.info("retCode=0001;retMessage=导入完成,文件内容为空!");
				 retMsg.setRetCode("0001");
				 retMsg.setRetMessage("导入完成,文件内容为空!");
				 updateTableTaskStatus( retMsg, tableTask);//更新表任务状态
				return;
		  }
			
		  String[]  colnames=cols.split(this.fileSeparator);//替换掉每行的回车符及分割字段   
		 long  textLength = colnames.length;//列个数
		 //=-=======================获取文件数据===========start===========
		 FileInputStream fi;
		 String sb ;
		 LineNumberReader bufReader;
		try {
			fi = new FileInputStream(this.sourceFilePath);
			InputStreamReader is = new InputStreamReader(fi,this.strFileCharacter);
			bufReader = new LineNumberReader(is);
			 sb= bufReader.readLine();
		} catch (Exception e1) {
			 logger.error("retCode=9978;retMessage=获取文件数据异常:"+e1.getMessage());
			 retMsg.setRetCode("9978");
			 retMsg.setRetMessage("获取文件数据异常:"+e1.getMessage());
			 updateTableTaskStatus( retMsg, tableTask);//更新表任务状态
			return;
		}
		  //=-=======================获取文件数据===========end===========
		 OutputStreamWriter outStream = null;
		 FileOutputStream fo = null;
			try {
			logger.debug(">>>this.targetDef.getFilePath()+==:"+this.targetDef.getFilePath());
			logger.debug(">>>this.targetDef.getFileCharset()+==:"+this.targetDef.getFileCharset());
			logger.debug(">>>this.targetDef.getFileSuffix()+==:"+this.targetDef.getFileSuffix());
			fo = new  FileOutputStream (this.targetDef.getFilePath()+this.fileName);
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
						  
						  for (int j = 0; j <textLength ; j++) {
							  colName = colnames[j].replaceAll("\r|\n", "");
							  index = colNames.indexOf(colName);
							  orgstr = fields[j].replaceAll("\r|\n", "");
							  if(index>=0){
								  try {
									orgstr = clReader[index].encrypt(orgstr);
								} catch (Exception e) {
									
								}
							  }
							  
							  strBuf.append(orgstr).append(this.target_fileSeparator);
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
			  }
			  
			  retMsg.setRetCode("0000");
			  retMsg.setRetMessage("脱敏完成");
			  
			} catch (Exception e) {
				// TODO Auto-generated catch block
				retMsg.setRetCode("9999");
				retMsg.setRetMessage("文件脱敏异常"+e.getMessage());
				  
			}finally{
				
				try{
					 if(null!=fi ){
						 fi.close(); fi=null;
					  }
					 
					 if(null!=outStream ){
						 outStream.close(); outStream=null;
					  }
					 if(null!=fo ){
						 fo.close(); fo=null;
					  }
					 
				}catch(Exception e){
					
				}
				
				updateTableTaskStatus( retMsg, tableTask);//更新表任务状态
				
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
		 if(retCode.equals("0000") || retCode.equals("0001")){
				tableTask.setStatus(4);
		 }else{
			 tableTask.setStatus(5);
		 }
		
	  	tableTask.setRetmessage(retCode+";"+retMessage);
	  	tableTask.setEndDate(new Date());
		
		helper.updateTableTask(tableTask);//更新表状态
	}
	
}
