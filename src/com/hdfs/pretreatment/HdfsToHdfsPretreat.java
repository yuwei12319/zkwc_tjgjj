package com.hdfs.pretreatment; 

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Date;
import java.util.List;
import java.util.Map;

import org.apache.log4j.Logger;

import com.core.mask.TaskManager;
import com.core.pool.ThreadPool;
import com.core.pretreatment.AbstractHdfsToHdfsPretreat;
import com.core.pretreatment.PreTaskHis;
import com.core.utils.FileUtils;
import com.core.utils.HDFSUtils;
import com.core.utils.Helper;
import com.core.utils.StringUtils;
import com.hdfs.mask.HdfsToHdfsThread;
import com.oracle.utils.OracleBroker;
import com.zhhr.dao.TableColumnsTaskMapper;
import com.zhhr.dao.TableTaskMapper;
import com.zhhr.dao.TaskMapper;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.TableColumnsTask;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.entity.Users;
import com.zhhr.util.ExcelUtil;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.SpringUtil;
import com.zhhr.util.UUIDUtil;

public class HdfsToHdfsPretreat extends AbstractHdfsToHdfsPretreat {
	
	Logger logger = Logger.getLogger(HdfsToHdfsPretreat.class);
	Task task = null;
	ThreadPool pool = null;
	SourceTargetDef sourceDef = null;
	SourceTargetDef targetDef = null;
	Users users = null;
	
	public HdfsToHdfsPretreat(ThreadPool pool,Task task,SourceTargetDef sourceDef,SourceTargetDef targetDef,Users users){
		this.pool = pool;
		this.task = task;
		this.sourceDef = sourceDef;
		this.targetDef = targetDef;
		this.users = users;
	}
	@Override
	public Connection getDbConnection(String sourceTargetId) {
		//得到hdfs源连接
		OracleBroker ob = new OracleBroker();
		Connection conn = ob.getOracleConnById(sourceTargetId);
		return conn;
	}
	
	@SuppressWarnings("unchecked")
	public void run(){
		
		Long startTime = System.currentTimeMillis();
		
		logger.info(this.task.getTaskName()+"预处理开始!");
		TableTaskMapper ttm = (TableTaskMapper)SpringUtil.getBean("tableTaskMapper");
		TaskMapper tm = (TaskMapper)SpringUtil.getBean("taskMapper");
		TableColumnsTaskMapper tctm = (TableColumnsTaskMapper)SpringUtil.getBean("tableColumnsTaskMapper");
		
		
		String file_default_submit_num = ParamUtil.getParamValue("file_default_submit_num");
		
		
		  
		  TaskManager.updateNullTaskEndDate(this.task.getId());
		  TaskManager.updateNullTaskStartDate(this.task.getId());
		  TaskManager.updateTaskStartDate(this.task.getId(), new Date());
		  
		  
		String source_fileCharset = this.sourceDef.getFileCharset();//字符集
		String source_fileHeader = this.sourceDef.getFileHeader();//文件头
		//String source_filesPath =  StringUtils.getNewFilePath(this.sourceDef.getFilePath());//文件路径
		String source_fileSeparator = this.sourceDef.getFileSeparator();//文件分割符
		String source_fileSuffix = this.sourceDef.getFileSuffix();//文件后缀
		
		source_fileSeparator = FileUtils.getFileSeparator(source_fileSeparator);
		String souceFileSeparator=FileUtils.getFileSeparator(sourceDef.getFileSeparator());
	//	String target_fileCharset = this.targetDef.getFileCharset();//字符集
	//	String target_fileHeader = this.targetDef.getFileHeader();//文件头
		
	//	String target_fileSeparator = this.targetDef.getFileSeparator();//文件分割符
	//	String target_fileSuffix = this.targetDef.getFileSuffix();//文件后缀
		
		
	/*	List tempList = null;
		try{
			tempList = FileUtils.getfileNameListByPath(source_filesPath,source_fileHeader,source_fileSuffix);	
		}catch(Exception e){
			this.task.setRetmessage(StringUtils.getRetMessage(e.getMessage(), 50));
			 this.task.setStatus(10);
			  this.task.setEndDate(new Date());
			  tm.updateByPrimaryKeySelective(this.task);
			  return ;
		}*/
		//获取文件目录下的所有文件名.
		String souceDBUser=sourceDef.getDatabaseUser();
		//源文件目录
		String sourceFilePath = StringUtils.getNewFilePath(sourceDef.getFilePath());
		//目标文件目录
		String targetFilePath = StringUtils.getNewFilePath(targetDef.getFilePath());//文件路径
		//hdfs地址  eg:"hdfs://172.16.1.223:8020/tmp/"
		String sourceHDFSPath="hdfs://"+sourceDef.getIpAddress()+":"+sourceDef.getPortNumber()+sourceFilePath;
		//文件字符集
		String sourceFileCharacter = sourceDef.getFileCharset();
		//FILE_HEADER Y:有头文件，N无头文件有列名，T无头文件无列名
		String fileHeader = sourceDef.getFileHeader();
		//FILE_SUFFIX   文件后缀
		String fileSuffix = sourceDef.getFileSuffix();
		
		List<Map<String,String>> attributeList  = HDFSUtils.listHDFSAttributes(souceDBUser,sourceHDFSPath,fileHeader,fileSuffix,sourceDef.getUrl());
		if(null==attributeList ||attributeList.size()<1){
			 this.task.setRetmessage("获取到的文件空!");
			 this.task.setStatus(10);
			 this.task.setEndDate(new Date());
			 tm.updateByPrimaryKeySelective(this.task);
			 return ;
		}
		
		logger.info(String.format("任务[%s]下文件数量[%s]", task.getTaskName(),attributeList.size()));
		
		//String filePath = "";//文件全路径
		//String fileName = "";//文件名
		
		// String cols= "";//列信息
		// String[] colss= null;//列信息
		 
		 Helper helper = new Helper();
		//清除预处理.
		 delHistoryPre(this.task.getId());
		//插入操作历史记录
		 PreTaskHis.insertPreHis(this.task);
		//扫描结果Map
		 Map scanResultsColsMap = null;
		 Map getTableScanResultsMap = null;//扫描表用户结果
		 	
			try {
				scanResultsColsMap =  helper.getScanResults(this.task.getScanTaskId(), "FILE");
				
				getTableScanResultsMap = helper.getTableScanResults(this.task.getScanTaskId(), "FILE");
		} catch (SQLException e) {
			logger.error("从二源库中获取HDFS文件异常");
			e.printStackTrace();
			this.task.setRetmessage("获取到的文件空!");
			this.task.setStatus(10);
			this.task.setEndDate(new Date());
			tm.updateByPrimaryKeySelective(this.task);
			return;
		}
			//String scanRus = "";
			String elementId = "";
			  //for (int i = 0; i < attributeList.size(); i++) {
			int num=0;
			for(Map<String,String> attributeMap:attributeList) {
				
				//文件全路径
				  String  absolutepath = attributeMap.get("hdfsPath");
				 //文件名去掉后缀
				  String fileName =attributeMap.get("hdfsFileName");
				  //FileUtils.getFileName(source_filesPath,filePath,source_fileSuffix);
				  //文件大小
				  long  fileSize = Long.valueOf(attributeMap.get("hdfsFileSize"));
				  
				
				HdfsToHdfsPretreatThread thread = new HdfsToHdfsPretreatThread(num++,
						task,users,absolutepath,fileName,fileSize ,sourceDef,targetDef,scanResultsColsMap,
						getTableScanResultsMap,ttm,tctm
						);
				this.pool.addExecuteTask(thread);
				/*
				  //文件全路径
				  String  absolutepath = attributeMap.get("hdfsPath");
				 //文件名去掉后缀
				  String fileName =attributeMap.get("hdfsFileName");
				  //FileUtils.getFileName(source_filesPath,filePath,source_fileSuffix);
				  //文件大小
				  long  fileSize = Long.valueOf(attributeMap.get("hdfsFileSize"));
				  // 文件行数
				  long sourceCount=HDFSUtils.getHDFSFileLine(souceDBUser,absolutepath,sourceFileCharacter);
				 // String dbUser, String hdfsPath,String fileCharacter
				  Date date = new Date();
				  
				  String scanRus = sourceFilePath+"^"+absolutepath;
				  
				  elementId =  (String)getTableScanResultsMap.get(scanRus);
				  TableTask table = new TableTask();
				  table.setTableId(UUIDUtil.getUUID());
					table.setTableNo(String.valueOf(num++));
					table.setTaskId(this.task.getId());
					table.setSourceId(this.sourceDef.getSourceTargetId());
					table.setTableName(fileName);
					table.setTableOwner(sourceFilePath);
					table.setTargetTableOwner(targetFilePath);
					table.setTargetTableName(fileName);//目标表和源表名称一样
					table.setSourceId(this.task.getSourceId());
					table.setTargetId(this.task.getTargetId());
					table.setSubmitNumber(10000L);
					table.setSkipDirtyData(this.task.getSkipDirtyData());
					
					table.setBussineType(elementId ==null?"MOVE":"MASKING");
					//0启用1禁用
					table.setDisableStatus(elementId ==null?1:0);
					
					table.setSourceCount(sourceCount);
					table.setSeqLevel(5);
					table.setStatus(2);//0初始化
					table.setCreatedBy(users.getUserId());
					table.setCreationDate(date);
					//table.setThreadCount(this.task.getThreadCount());
					table.setThreadCount(1);
					table.setStoreSize(fileSize);
					ttm.insertSelective(table);
					
					//有列名   按文件中的列信息获取  暂未实现  20181124 
						  try {
						
								List<String>  fieldList= HDFSUtils.getHDFSFieldNames(souceDBUser, absolutepath, 
										sourceFileCharacter, souceFileSeparator, fileHeader);
										
							
							if(null == fieldList || fieldList.size()==0){
								logger.error(String.format("[%s]列名为空", absolutepath));
								continue;
							}
							
						//	for(int j=0;j<colss.length;j++){
							int fieldNum=0;
							for(String field:fieldList) {
								
								scanRus = absolutepath+"^"+field;
								
								
								elementId =  (String)scanResultsColsMap.get(scanRus);
								
								TableColumnsTask column  = new TableColumnsTask();
								column.setColumnId(UUIDUtil.getUUID());
								column.setSeq(++fieldNum);
								column.setTableId(table.getTableId());
								column.setColumnName(field);
								column.setDataType("");
								column.setPkFlag("");//是否为主键
								column.setDataLength(0);
								column.setNullable("");
								column.setElementId(elementId);
								column.setCreatedBy(users.getUserId());
								column.setCreationDate(date);
								column.setSynTag("N");
								column.setDisableStatus(0);
								column.setBussineType(elementId ==null?"MOVE":"MASKING");
								tctm.insertSelective(column);   
							}
							logger.info(String.format("[%s]预处理完成",absolutepath));
						  } catch (Exception e) {
							 logger.error("retCode=9982;retMessage=获取列信息异常:"+e.getMessage());
							 e.printStackTrace();
							return;
						}
					
			  */}
			 TaskManager.updateTaskEndDate(this.task.getId(), new Date());
			 TaskManager.updateTaskStatus(this.task.getId(), 2);
			  
			  Long endTime = System.currentTimeMillis();
			  
			  logger.info(this.task.getTaskName()+"预处理完成!用时:"+(endTime-startTime)/1000.0+"秒!");
			  
			  PreTaskHis.updatePreHis(this.task);//修改历史记录
	}

	@Override
	public int getThreadRowNum() {
		return task.getThreadCount();
	}

}
