package com.file.mask;

import java.io.BufferedInputStream;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.charset.Charset;
import java.util.Arrays;
import java.util.Date;
import java.util.List;

import org.apache.log4j.Logger;

import beans.JavaClassReaderInterface;

import com.core.mask.TableTaskManager;
import com.core.pool.ThreadPool;
import com.core.scan.MaskingInfo;
import com.core.utils.FileUtils;
import com.core.utils.FiledSize;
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
 *excle文件脱敏线程
 *Jan 2, 2017 3:44:59 PM
 */
public class FileFixCommonThread implements Runnable{

	private static Logger logger = Logger.getLogger(FileFixCommonThread.class);  
	
	private static Charset CHARSET = Charset.forName("GB2312");
    private String SPLIT_CHAR = "";   //',';
	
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
	
	public FileFixCommonThread(int thread_num,String sourceFilePath,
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
	}
	
	@Override
	public void run() {
		
		RetMsg  retMsg = new RetMsg();//返回信息
		
		Helper helper = new Helper();//帮助类
		this.tableTask.setStartDate(null);
		
		String skipDirtyData = this.tableTask.getSkipDirtyData();//是否跳过脏数据
		
		logger.info(this.sourceFilePath+"线程"+this.thread_num+"启动!脏数据是否开启::"+skipDirtyData);
		
		this.fileSeparator = FileUtils.getFileSeparator(this.fileSeparator);//获取源分隔符,特殊处理下.
		
		this.target_fileSeparator = FileUtils.getFileSeparator(this.target_fileSeparator);//获取目标分割符,特殊处理下
		
		String target_file_path = StringUtils.getNewFilePath(this.targetDef.getFilePath());//获取目标路径
		
		TableTaskManager.updateNullTableTaskEndDate(this.table_id);//表任务结束时间设置称空!
		TableTaskManager.updateTableTaskStatus(this.table_id, 3);//表任务状态设置称3执行中
		TableTaskManager.updateTableTaskStartDate(this.table_id, new Date());//表任务开始时间
		
		MaskingInfo maskingInfo = null;//算法信息
		
		try {
			maskingInfo = helper.getRuleAssigns_fl(this.rulesPath,this.interfaceUrl,this.table_id);//获取脱敏信息:算法及脱敏列s
		} catch (IOException e2) {
			retMsg.setRetCode("9972");
			retMsg.setRetMessage("获取算法信息异常:"+e2.getMessage());
			logger.error("retCode=9972;retMessage"+"获取算法信息异常:"+e2.getMessage());
			updateTableTaskStatus( retMsg, this.tableTask);//更新表任务状态
			Helper.insertTableErrorInf(task, tableTask, "", "", "", 0, "获取算法信息异常:"+e2.getMessage());
			return ;
		}
		
		String retCode = maskingInfo.getRetCode();
		String retMessage = maskingInfo.getRetMessage();
		
		if(!"0000".equals(retCode)){
			retMsg.setRetCode(retCode);
			retMsg.setRetMessage(retMessage);
			logger.error("获取算法异常:retCode="+retCode+";retMessage="+retMessage);
			updateTableTaskStatus( retMsg, this.tableTask);//更新表任务状态
			return;
		}
		
		List colNames = (List)maskingInfo.getMaskCols();
		JavaClassReaderInterface[] clReader= (JavaClassReaderInterface[])maskingInfo.getClReaders();
		
		 String cols= "";//列信息
		 String cols_len= "";//列长度信息
			
		//有列名   按文件中的列信息获取
		  try {
			  cols =  FileUtils.getfileColsByPath(this.sourceFilePath,"Y", this.fileSuffix, this.strFileCharacter, this.fileSeparator);
//			  cols =  FileUtils.getfileColsByPath_FL(this.sourceFilePath, this.strFileCharacter, this.fileSeparator);
			  cols_len =  FileUtils.getfileColsLengthByPath(this.sourceFilePath,this.fileHeader, this.fileSuffix, this.strFileCharacter, this.fileSeparator);
			logger.debug(">>cols>>::"+cols);
		} catch (Exception e) {
			 logger.error("retCode=9982;retMessage=获取列信息异常:"+e.getMessage());
			 retMsg.setRetCode("9982");
			 retMsg.setRetMessage("获取列信息异常:"+e.getMessage());
			 updateTableTaskStatus( retMsg, this.tableTask);//更新表任务状态
			 Helper.insertTableErrorInf(task, tableTask, "", "", "", 0, "获取列信息异常:"+e.getMessage());
			 return;
		}
		  
		  if(null==cols || cols.trim().length()<=0){
			  logger.info("retCode=0001;retMessage=导入完成,文件内容为空!");
				 retMsg.setRetCode("0001");
				 retMsg.setRetMessage("导入完成,文件内容为空!");
				 updateTableTaskStatus( retMsg, this.tableTask);//更新表任务状态
				return;
		  }
			
		  String[]  colnames=cols.split(this.fileSeparator,-1);//替换掉每行的回车符及分割字段   
		  String[]  colLens=cols_len.split(this.fileSeparator,-1);//替换掉每行的回车符及分割字段   

		  //=-=======================获取文件数据===========end===========
		  BufferedInputStream bis = null;
		  BufferedReader reader   = null;
//		  FileWriter fw = null;
		  OutputStreamWriter printW = null;
		  InputStreamReader inputStreamReader = null;
		  
		  String splitChr = ParamUtil.getParamValue("SPLITCHR");
		  
		  if(null!=splitChr || "".equals(splitChr)){
			  SPLIT_CHAR=splitChr;
		  }
		  logger.info("SPLITCHR is :" + SPLIT_CHAR);
		  int cacheSize = 0;
		  
		  String strCacheSize = ParamUtil.getParamValue("CACHESIZE");
		  
		  if(null!=strCacheSize || "".equals(strCacheSize)){
			  cacheSize=200;
		  }
		  
		  cacheSize = Integer.parseInt(strCacheSize);
		  long kLength=0L;
			try {
			//System.out.println("aaaaaaaaaaaa");
			   bis = new BufferedInputStream(new FileInputStream(new File(this.tableTask.getTableName())));
			   try {
				   
				   inputStreamReader =  new InputStreamReader(bis, this.strFileCharacter);
				   
				   //reader  = new BufferedReader(inputStreamReader, 200 * 1024 * 1024);//200M缓存
				   reader  = new BufferedReader(inputStreamReader, cacheSize * 1024 * 1024);//200M缓存
			   }catch (Exception e) {
				   e.printStackTrace();
				   Helper.insertTableErrorInf(task, tableTask, "", "", "", 0, "创建流对象异常:"+e.getMessage());
			   }
		     //  fw = new FileWriter(target_file_path+this.fileName+this.target_fileSuffix);
		       String TFileName = target_file_path+this.fileName;
		       if(!TFileName.endsWith(this.target_fileSuffix)){
		    	   TFileName += this.target_fileSuffix ;
		       }
		       printW = new OutputStreamWriter(new FileOutputStream(TFileName,false),strFileCharacter);
	            String line = "";
	            long i = 0;
				
		    int index = 0;//
		    String colName = "";
		    int fieldSizes[] = new int[colnames.length];
		    for(int m = 0; m<colnames.length; m++){
		    	fieldSizes[m] = Integer.parseInt(colLens[m]);
		    }
		    int FlushCount=0;
		    String _line = "";
	    	while((line = reader.readLine()) != null){
		    	if(this.pool.IS_POOL_STOP){
		    		  logger.info("线程手动执行结束!");
						break;
					}
		    	 ++kLength;
		    	//将一行内容转为逗号分隔的 内容
		    	line = beforeProcess(line, fieldSizes,strFileCharacter,SPLIT_CHAR);
            	String[] temp = line.split(SPLIT_CHAR+"",-1);
            	
            	if(colnames.length!=temp.length){
            		//列s与内容s不一致!
            		if("Y".equals(skipDirtyData)){//跳过脏数据
            			printW.write(line);
            			printW.write(10);
            			continue;
            		}else{
            			logger.error("不跳过脏数据!!");
            			 throw new RuntimeException("数据截取异常!列数:"+colnames.length+"实际列数:"+temp.length);
            		}
            	}
            	StringBuffer sb = new StringBuffer();
            	for(int j=0;j<temp.length;j++){
            		 colName = colnames[j];
					 index = colNames.indexOf(colName);
            		
            		if(index>=0){
            			//脱敏
            			try {
//            				System.out.println(temp[j]);
//            				System.out.println(clReader[index].encrypt(temp[j]));
//            				System.out.println(clReader[index].encrypt("张三"));
            				sb.append(clReader[index].encrypt(temp[j]+""));
//            				fw.append(clReader[index].encrypt(temp[j]));
						} catch (Exception e) {
							e.printStackTrace();
						}
            		}
            		else{
            			sb.append(temp[j]);
            			//fw.append(temp[j]);
            		}
            		if(j!=temp.length-1){
            			sb.append(SPLIT_CHAR);
//            			fw.append(SPLIT_CHAR);
            		}
            	}
            	String sRow = afterProcess(sb.toString(), fieldSizes,SPLIT_CHAR);   
            	printW.write(sRow);
            	printW.write(10);
		        FlushCount++;
		        if((FlushCount==20000) && (printW != null)) {
		        	   printW.flush();
		        	   FlushCount=0;
		        }
	  	    	sb = new StringBuffer();
            }
	    	
	    
		      reader.close();
		      if((FlushCount>0) && (printW != null)) {
	        	   printW.flush();
	        	   FlushCount=0;
	        }
		     // fw.flush();
			  retMsg.setRetCode("0000");
			  retMsg.setRetMessage("脱敏完成");
			  
			} catch (Exception e) {
				e.printStackTrace();
				logger.error("文件脱敏异常"+e.getMessage());
				// TODO Auto-generated catch block
				retMsg.setRetCode("9999");
				retMsg.setRetMessage("文件脱敏异常"+e.getMessage());
				Helper.insertTableErrorInf(task, tableTask, "", "", "", 0, e.getMessage());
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
					 if(null!=printW ){
						 printW.close(); printW=null;
					  }
					 
				}catch(Exception e){
					
				}
				
				
				
				this.tableTask.setSourceCount(kLength);
				updateTableTaskStatus( retMsg, this.tableTask);//更新表任务状态
				//更新表历史任务状态
				updateTaleHis(tableTask, task);
				logger.info(this.sourceFilePath+"线程"+this.thread_num+"结束!");
				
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
		 if("0000".equals(retCode) || "0001".equals(retCode)){
				tableTask.setStatus(4);
		 }else{
			 tableTask.setStatus(5);
		 }
		 logger.debug(tableTask.getTableName()+"|||tableTask.getStartDate()==:"+tableTask.getStartDate());
	  	tableTask.setRetmessage(retCode+";"+retMessage);
	  	tableTask.setEndDate(new Date());
		
		helper.updateTableTask(tableTask);//更新表状态
	}
	
	
	public static String beforeProcess(String row, int[] fieldSizes,String charset,String splitChr) {
		logger.debug("=============before======================");
		logger.debug("转换前："+row);
        if (row.lastIndexOf(splitChr) > -1) {
        	logger.error("字段中包含分割符");
            //System.exit(1);
        }
        CHARSET = Charset.forName(charset);
        byte[] bytes = row.getBytes(CHARSET);
        
        StringBuilder stringBuilder = new StringBuilder(row.length());
        
        int index = 0;
        for (int i = 0; i < fieldSizes.length; i++) {
            if (i > 0) {
                stringBuilder.append(splitChr);
            }
            int length = fieldSizes[i];
            if((length+index)>bytes.length)length = bytes.length-index;
            String fieldValue = new String(bytes, index, length, CHARSET);
            
            stringBuilder.append(fieldValue.trim());
            
            index += length;
        }
        logger.debug("转换后："+stringBuilder.toString());
        return stringBuilder.toString();
    }
	
	public static String afterProcess(String row, int[] fieldSizes,String splitChr) {
		logger.debug("转换前："+row);
		row = row + splitChr;
		 	int len = getLength(fieldSizes);
	        byte[] bytes = new byte[len];
	        Arrays.fill(bytes, (byte)' ');;
	        
	        int index = 0;
	        int fieldIndex = 0;
	        int byteIndex = 0;
	        for (int i = 0; i < row.length(); i++) {
//	            if (row.charAt(i) == SPLIT_CHAR) {
	           	if (splitChr.equals(row.charAt(i)+"")) {
	                String fieldValue = row.substring(index, i);
	                
	                byte[] fieldBytes = fieldValue.getBytes(CHARSET);
	                
	                for (int j = 0; j < fieldBytes.length; j++) {
	                    bytes[byteIndex + j] = fieldBytes[j];
	                }
	                
	                index = i + 1;
	                byteIndex = byteIndex + fieldSizes[fieldIndex];
	                fieldIndex = fieldIndex + 1;
	            }
	        }
	        String retRow = new String(bytes, CHARSET);
	        logger.debug("转换后："+retRow);
	        logger.debug("=============after======================");
	        return retRow;
	    }
	
	 public static int getLength(int[] fieldSizes){
		 int j = 0;
		 for(int i : fieldSizes){
			 j += i;
		 }
		 return j;
		 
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
