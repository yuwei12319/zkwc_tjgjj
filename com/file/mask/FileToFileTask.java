package com.file.mask;

import java.io.File;

import com.sinohuarui.utils.DateUtil;
import com.zhhr.service.TimingFileInDatabaseRecordService;
import com.zhhr.util.TimingStepContants;
import org.apache.log4j.Log4jUtil;
import org.apache.log4j.Logger;
import java.util.Date;
import java.util.LinkedList;
import java.util.List;

import org.apache.tools.ant.util.DateUtils;
import plugin.mask.ZxFileToFileThread;
import plugin.mask.ZxXmlFileToFileThread;
import plugin.util.Messages;
import com.core.mask.AbstractFileToFileTask;
import com.core.mask.TableTaskManager;
import com.core.mask.TaskManager;
import com.core.pool.ThreadPool;
import com.core.utils.FileUtils;
import com.core.utils.StringUtils;
import com.core.utils.UbLogUtils;
import com.zhhr.dao.TableTaskMapper;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.entity.TaskHis;
import com.zhhr.entity.Users;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.SpringUtil;
import com.zhhr.util.TaskHisUtil;
/**
 * 文件脱敏文件
 * @author yuwei
 *
 *Jan 3, 2017 10:56:26 AM
 */
public class FileToFileTask extends AbstractFileToFileTask{
	
	Logger task_logger = null;
	Task task = null;
	TableTask tableTask = null;
	ThreadPool pool = null ;

	private Users users = null;//用户信息
	
	private SourceTargetDef sourceDef = null;//源信息
	
	private SourceTargetDef targetDef = null;//目标信息
	
	String realPath = "";//接口路径
	boolean isTaskRun = false; // 任务线程池
	boolean isTableTaskRun = false; // 表任务线程池
	boolean startFlag=false;
	
	public FileToFileTask(ThreadPool pool,Task task,Users users,SourceTargetDef sourceDef,SourceTargetDef targetDef,String realPath,Boolean flag){
		this.pool = pool;
		this.task = task;
		this.users = users;
		this.sourceDef = sourceDef;
		this.targetDef = targetDef;
		this.realPath = realPath;
		this.isTaskRun = true;
		this.startFlag=flag;
		Thread.currentThread().setName("file_to_file_task_"+task.getId());
		task_logger = Log4jUtil.getLogger("TASK_"+this.task.getId());
	}
	
	
	public FileToFileTask(ThreadPool pool,Task task,TableTask tableTask,Users users,SourceTargetDef sourceDef,SourceTargetDef targetDef,String realPath){
		this.pool = pool;
		this.task = task;
		this.users = users;
		this.sourceDef = sourceDef;
		this.targetDef = targetDef;
		this.realPath = realPath;
		this.tableTask = tableTask;
		this.isTableTaskRun = true;
		Thread.currentThread().setName("file_to_file_tableTask_"+tableTask.getTableId());
		task_logger = Log4jUtil.getLogger("TASK_"+this.task.getId());
	}
	public void run(){

		//String path = "F:/temp/export";
//		String path = sourceDef.getFilePath();
		String filesPath = this.sourceDef.getFilePath();//文件目录

		filesPath = StringUtils.getNewFilePath(filesPath);
		
		TaskHis taskHis = null;
		
		String fileSuffix = this.sourceDef.getFileSuffix();//文件后缀
		//-----------------------------------------------------------------------------
		String fileName = "";//文件名称
		String filePath = "";//文件路径
		String cols = "";//列名s
		
		//1.得到脱敏或迁移表
		
		List<TableTask> tempList = null;
		
    	//发送短信
    	@SuppressWarnings("unused")
		String smsContact =  Messages.getString("sms.mobile");
		if (isTaskRun) {//主任务
				if(startFlag || (null!=this.task.getBusinessChannel() 
						&& !this.task.getBusinessChannel().trim().equals("")  
						&& this.task.getBusinessChannel().trim().equals("Shell"))){//重新执行
					tempList = super.getDisableTableTaskByTaskId(this.task.getId());
				}else{//执行(只执行失败的,但是第一次执行执行所有)
					
					if( null!=this.task.getBusinessChannel() 
							&& !this.task.getBusinessChannel().trim().equals("")
							&& this.task.getBusinessChannel().trim().equals("Shell_tables")){
						tempList = this.task.getTableTasks();
					}else{
						tempList = super.getDisableAndFailTableTaskByTaskId(this.task.getId());	
					}
					
					
					if(null==tempList || tempList.size()==0){
						logger.info("全部任务已经执行成功!不再执行!");
						task_logger.info("全部任务已经执行成功!不再执行!");
						TaskManager.updateTaskStatus(this.task.getId(), 4);
						this.pool.destroyPool();
						TaskManager.taskMap.remove(this.task.getId());
						return;
					}
				}
				//发送文件脱敏正在执行短信
				/*try {
					TaskMapper taskMapper = (TaskMapper) SpringUtil.getBean("taskMapper");
					ZxBaseInfoMapper zxBaseInfoMapper = (ZxBaseInfoMapper) SpringUtil.getBean("zxBaseInfoMapper");
					List<Map<String,String>> listMap =taskMapper.getScanResAttrByTaskId(task.getId());
					String attribute1 = listMap.get(0).get("ATTRIBUTE1");
					ZxBaseInfo zxBaseInfo = zxBaseInfoMapper.selectByPrimaryKey(attribute1.split(",")[1]);
					String taskNo = zxBaseInfo.getTaskNo();
					if(smsContact != null && taskNo!=null){
						String smsContent = Messages.getString("sms.ZxFileToFileRun");
						smsContent = smsContent.replace("taskNo", taskNo);				
						  String smsContactArr[] = smsContact.split(",");
						  for(int i=0;i<smsContactArr.length;i++){
								SocketUtil.sendSms(smsContactArr[i], smsContent);
						  }
					}
				} catch (IOException e) {
					
					e.printStackTrace();
				}	*/		
				
				TaskManager.updateTaskStartDate(this.task.getId(), new Date());//主任务 设置开始时间
				TaskManager.updateNullTaskEndDate(this.task.getId());//主任务 结束时间先置空
				TaskManager.updateTaskStatus(this.task.getId(), 3);// 主任务3=执行中
		} else if(isTableTaskRun) {//子任务(表任务)
			 tempList = super.getTableTaskByTableId(this.tableTask.getTableId());
		}
		
		

		
		taskHis = super.insertMainHis(this.task);//插入主任务历史记录
		
		//System.out.println(taskHis.getId());
		if(isTableTaskRun){
			TableTaskManager.updateTableTaskStatus(this.tableTask.getTableId(),3); // 子任务3=执行中
			TableTaskManager.updateTableTaskStartDate(this.tableTask.getTableId(), new Date());//子任务设置开始时间
			TableTaskManager.updateNullTableTaskEndDate(this.tableTask.getTableId());//子任务清空结束时间
			
			//发送文件脱敏正在执行短信
//			try {
//				TaskMapper taskMapper = (TaskMapper) SpringUtil.getBean("taskMapper");
//				ZxBaseInfoMapper zxBaseInfoMapper = (ZxBaseInfoMapper) SpringUtil.getBean("zxBaseInfoMapper");
//				List<Map<String,String>> listMap =taskMapper.getScanResAttrByTaskId(this.tableTask.getTaskId());
//				
//				if(null!=listMap.get(0)){
//					String attribute1 = listMap.get(0).get("ATTRIBUTE1");
//					ZxBaseInfo zxBaseInfo = zxBaseInfoMapper.selectByPrimaryKey(attribute1.split(",")[1]);
//					String taskNo = zxBaseInfo.getTaskNo();
//					if(smsContact != null && taskNo!=null){
//						String smsContent = Messages.getString("sms.ZxFileToFileRun");
//						smsContent = smsContent.replace("taskNo", taskNo);				
//						  String smsContactArr[] = smsContact.split(",");
//						  for(int i=0;i<smsContactArr.length;i++){
//								SocketUtil.sendSms(smsContactArr[i], smsContent);
//						  }
//					}
//				}
//				
//			} catch (Exception e) {
//			
//				e.printStackTrace();
//				Helper.insertTableErrorInf(task, tableTask, "", "", "", 0, "发送短信出错:"+e.getMessage());
//			}			
		}
		
		String rulesPath =  ParamUtil.getParamValue("LOG_FILE_PATH");;// 算法目录
		String interfaceUrl = this.realPath+"/WEB-INF/classes/beans/";//算法接口路径
		//shell命令的输入参数表 执行
		
		logger.info(">>tempList.size()==:"+tempList.size());
		task_logger.info(">>tempList.size()==:"+tempList.size());
		String table_id = null;
		TableTask tableTask = null;
		
		if(fileSuffix == null)
			fileSuffix = "";
		if(".xls".equalsIgnoreCase(fileSuffix.toLowerCase())||".xlsx".equalsIgnoreCase(fileSuffix.toLowerCase())){//excel
			//	liyang
			
			String DATA_XML_MASKING =  ParamUtil.getParamValue("DATA_XML_MASKING");
			if(null != DATA_XML_MASKING && DATA_XML_MASKING.equals("Y")) {
				
				for (int i = 0; i < tempList.size(); i++) {
					tableTask =  tempList.get(i);
					
					TableTaskManager.initNotMaskingCount(table_id);//初始化未脱敏数据量为0  状态设置成初始化
					TableTaskManager.updateNullTableTaskRetMessage(table_id);//返回信息清空
					
					super.insertBranchHis(taskHis,tableTask);//记录表任务  
					
					filePath = tableTask.getTableName();//文件全路径
					fileName = FileUtils.getFileName(filesPath,filePath,fileSuffix);//文件名去掉后缀
					table_id = tableTask.getTableId();
					if(!isMaskingSucess(filePath)){//还未导入成功
						FileExcelToFileExcelXmlThread thread = new FileExcelToFileExcelXmlThread(i,
					    	filePath,fileName,cols,fileSuffix,
					    	this.sourceDef,this.targetDef,this.users,this.task,
					    	rulesPath,interfaceUrl,table_id,this.pool 
						);  
					    this.pool.addExecuteTask(thread);
					    logger.info("文件用户:"+tableTask.getTableOwner()+";文件路径:"+ tableTask.getTableName()+"脱敏线程"+i+"加入线程池..");
					    task_logger.info("文件用户:"+tableTask.getTableOwner()+";文件路径:"+ tableTask.getTableName()+"脱敏线程"+i+"加入线程池..");
					}else{
						logger.info("已经导入成功!");
						task_logger.info("已经导入成功!");
					}	
			    }	
				
				
			}else{
				for (int i = 0; i < tempList.size(); i++) {
					tableTask =  tempList.get(i);
					
					super.insertBranchHis(taskHis,tableTask);//记录表任务  
					
					filePath = tableTask.getTableName();//文件全路径
					fileName = FileUtils.getFileName(filesPath,filePath,fileSuffix);//文件名去掉后缀
					table_id = tableTask.getTableId();
					if(!isMaskingSucess(filePath)){//还未导入成功
						FileExcelToFileExcelThread thread = new FileExcelToFileExcelThread(i,
					    	filePath,fileName,cols,fileSuffix,
					    	this.sourceDef,this.targetDef,this.users,this.task,
					    	rulesPath,interfaceUrl,table_id,this.pool 
						);  
					    this.pool.addExecuteTask(thread);
					    logger.info("文件用户:"+tableTask.getTableOwner()+";文件路径:"+ tableTask.getTableName()+"脱敏线程"+i+"加入线程池..");
					    task_logger.info("文件用户:"+tableTask.getTableOwner()+";文件路径:"+ tableTask.getTableName()+"脱敏线程"+i+"加入线程池..");
					}else{
						logger.info("已经导入成功!");
						task_logger.info("已经导入成功!");
					}	
			    }	
				
				
			}
			
			
			
			 
		}else{//普通文本
			for (int i = 0; i < tempList.size(); i++) {
				tableTask =  tempList.get(i);
				if("X".equals(this.sourceDef.getFileHeader())){
					TableTaskMapper ttm = (TableTaskMapper)SpringUtil.getBean("tableTaskMapper");		
					try {
						TaskHis tableTaskHis = TaskHisUtil.tableTaskTotaskHis(ttm.selectByPrimaryKey(tableTask.getTableId()),taskHis);
						TaskHisUtil.insert(tableTaskHis);
						TableTask table =  ttm.selectByPrimaryKey(tableTask.getTableId());
						table.setTableHisId(tableTaskHis.getId());
						ttm.updateByPrimaryKey(table);
						tableTask.setTableHisId(tableTaskHis.getId());
					} catch (Exception e) {
						logger.info("<"+taskHis.getTaskName()+"> 插入表任务操作日志失败");
						task_logger.info("<"+taskHis.getTaskName()+"> 插入表任务操作日志失败");
					}
				}else {
					super.insertBranchHis(taskHis,tableTask);  					
				}
				filePath = tableTask.getTableName();//文件全路径
				fileName = FileUtils.getFileName(filesPath,filePath,fileSuffix);//文件名去掉后缀
				table_id = tableTask.getTableId();
				if(!isMaskingSucess(filePath)){//还未导入成功
					
					if("F".equalsIgnoreCase(this.sourceDef.getFileHeader())){//固定长度文件脱敏
						FileFixLengthThread thread = new FileFixLengthThread(i,
						    	filePath,fileName,cols,
						    	this.sourceDef,this.targetDef,this.users,this.task,
						    	rulesPath,interfaceUrl,table_id,this.pool,tableTask 
							);
						    this.pool.addExecuteTask(thread);
						    logger.info("文件:"+tableTask.getTableOwner()+"."+ tableTask.getTableName()+"脱敏线程"+i+"加入线程池..");
						    task_logger.info("文件:"+tableTask.getTableOwner()+"."+ tableTask.getTableName()+"脱敏线程"+i+"加入线程池..");
					}else if("W".equalsIgnoreCase(this.sourceDef.getFileHeader())){//按位脱敏
						FileFixCommonThread thread = new FileFixCommonThread(i,
						    	filePath,fileName,cols,
						    	this.sourceDef,this.targetDef,this.users,this.task,
						    	rulesPath,interfaceUrl,table_id,this.pool,tableTask 
							);
						    this.pool.addExecuteTask(thread);
						    logger.info("文件:"+tableTask.getTableOwner()+"."+ tableTask.getTableName()+"脱敏线程"+i+"加入线程池..");
						    task_logger.info("文件:"+tableTask.getTableOwner()+"."+ tableTask.getTableName()+"脱敏线程"+i+"加入线程池..");
					}else if("Z".equalsIgnoreCase(this.sourceDef.getFileHeader())){//中信ODS文件脱敏
						//判断文件名字是否全名,返回文件全名
//						String tarFilePath = this.targetDef.getFilePath();
//						String fileName1=filePath.substring(filePath.lastIndexOf("/")+1);
//						String tarUrl=tarFilePath+fileName1;
//						logger.info("mubiaowenj:"+tarUrl);
//						if(FileUtil.isSourceExist(tarUrl)){
//							logger.info("目标文件已存在! 跳过此文件! tarUrl= "+tarUrl);
//							continue;
//						}
						ZxFileToFileThread thread = new ZxFileToFileThread(i,
								filePath,fileName,cols,
								this.sourceDef,this.targetDef,this.users,this.task,
								rulesPath,interfaceUrl,table_id,this.pool,tableTask 
						);
						this.pool.addExecuteTask(thread);
						logger.info("文件:"+tableTask.getTableOwner()+"."+ tableTask.getTableName()+"脱敏线程"+i+"加入线程池..");
						task_logger.info("文件:"+tableTask.getTableOwner()+"."+ tableTask.getTableName()+"脱敏线程"+i+"加入线程池..");
					}else if("X".equals(this.sourceDef.getFileHeader())){
						File file=new File(filePath);
						if(file.isFile()&&file.getName().trim().equals(fileName.trim())&&(fileName.endsWith(".xml")||fileName.endsWith(".XML"))&&fileName.length()>4){
							fileName=fileName.substring(0,fileName.length()-4);
						}
						ZxXmlFileToFileThread thread = new ZxXmlFileToFileThread(i,filePath,fileName,cols,this.sourceDef,this.targetDef,this.users,this.task,rulesPath,interfaceUrl,table_id,this.pool,tableTask);
						this.pool.addExecuteTask(thread);//业务类型：迁移、脱敏
						logger.info("文件:"+tableTask.getTableOwner()+"."+ tableTask.getTableName()+"脱敏线程"+i+"加入线程池..");
						task_logger.info("文件:"+tableTask.getTableOwner()+"."+ tableTask.getTableName()+"脱敏线程"+i+"加入线程池..");
					}else if("J".equals(this.sourceDef.getFileHeader())){//JSON文件
						JSONToJSONThread thread = new JSONToJSONThread(i,
						    	filePath,fileName,cols,
						    	this.sourceDef,this.targetDef,this.users,this.task,
						    	rulesPath,interfaceUrl,table_id,this.pool,tableTask 
							);
						    this.pool.addExecuteTask(thread);
						    logger.info("文件:"+tableTask.getTableOwner()+"."+ tableTask.getTableName()+"脱敏线程"+i+"加入线程池..");
						    task_logger.info("文件:"+tableTask.getTableOwner()+"."+ tableTask.getTableName()+"脱敏线程"+i+"加入线程池..");
					}
					else{//普通文件
						FileToFileThread thread = new FileToFileThread(i,
						    	filePath,fileName,cols,
						    	this.sourceDef,this.targetDef,this.users,this.task,
						    	rulesPath,interfaceUrl,table_id,this.pool,tableTask 
							);
						    this.pool.addExecuteTask(thread);
						    logger.info("文件:"+tableTask.getTableOwner()+"."+ tableTask.getTableName()+"脱敏线程"+i+"加入线程池..");
						    task_logger.info("文件:"+tableTask.getTableOwner()+"."+ tableTask.getTableName()+"脱敏线程"+i+"加入线程池..");
					}
						
					
				}else{
					logger.info("已经导入成功!");
					task_logger.info("已经导入成功!");
				}
		    }	 
		}
		while(true){
			logger.debug("<"+this.task.getTaskName()+"> check is over ");
			task_logger.debug("<"+this.task.getTaskName()+"> check is over ");
			//logger.debug("this.pool.taskQueue.isEmpty()==: "+(this.pool.taskQueue.isEmpty()));
			//logger.debug("this.pool.IS_POOL_STOP==: "+(this.pool.IS_POOL_STOP));
			if( this.pool.taskQueue.isEmpty() ||  this.pool.IS_POOL_STOP){//this.pool.taskQueue.isEmpty() 等待的线程为空
				 this.pool.pausableThreadPool.shutdown();//线程池停止接收任何线程
				 if(this.pool.pausableThreadPool.isTerminated()){
					
					break;
					
				}
			} 
			
			try {
				Thread.sleep(1000);
			} catch (InterruptedException e) {
				e.printStackTrace();
			}
		}
		
	//	super.updateTaskStatus(this.task);
		if (isTaskRun) {//0初始化；1.预处理中;2预处理完成;3执行中；4成功；5失败；6暂停；7停止；8禁用；9完成		
			 logger.info("<" + this.task.getTaskName()+ ">任务完成");
			 task_logger.info("<" + this.task.getTaskName()+ ">任务完成");
			TaskManager.taskMap.remove(this.task.getId());
			super.updateTaskStatus(this.task);
		}else if(isTableTaskRun){
			 logger.info("<" + this.tableTask.getTableName()+ ">任务完成");
			 task_logger.info("<" + this.tableTask.getTableName()+ ">任务完成");
			TableTaskManager.tableTaskMap.remove(this.tableTask.getTableId());
			if("X".equals(this.sourceDef.getFileHeader())){
				TaskManager.updateTaskStatus(this.task.getId(), 4);
			}
		}

		TimingFileInDatabaseRecordService timingFileInDatabaseRecordService = (TimingFileInDatabaseRecordService)SpringUtil.getBean("timingFileInDatabaseRecordService");
		timingFileInDatabaseRecordService.updateTimingFileInDatabaseRecordBydesensitizationTaskId(task.getTimingId(), "0", 0,
				TimingStepContants.DESENSITIZATION_STATUS_SUCCESS, null, null,DateUtil.getCurrenDateTime(),
				"4", this.task.getTaskName()+"文件脱敏任务完成!!");
		logger.info("文件脱敏任务完成!!");
		task_logger.info("文件脱敏任务完成!!");
		
		
		super.updateTableTaskStatus(this.task);
		
		super.updateHis(this.task,tempList);//结束时更新
//		if(Constant.isZXYH){
//			Constant.zxTmFileCount.remove(this.task.getId());
//			super.insertZxTmDetail(this.task.getId());
//		}
				
		//用户行为日志记录
		UbLogUtils.insertUbLog(users,isTableTaskRun?tableTask.getTableId():task.getId(),isTableTaskRun);
		// 释放资源
		this.pool.destroyPool();  	
		//脱敏任务结束时发送短信
//		try {
//			if(isTaskRun){/*
//				TaskMapper taskMapper = (TaskMapper) SpringUtil.getBean("taskMapper");
//				ZxBaseInfoMapper zxBaseInfoMapper = (ZxBaseInfoMapper) SpringUtil.getBean("zxBaseInfoMapper");
//				Task task1= taskMapper.selectByPrimaryKey(task.getId());
//				List<Map<String,String>> listMap =taskMapper.getScanResAttrByTaskId(task.getId());
//				String attribute1 = listMap.get(0).get("ATTRIBUTE1");
//				ZxBaseInfo zxBaseInfo = zxBaseInfoMapper.selectByPrimaryKey(attribute1.split(",")[1]);
//				String taskNo = zxBaseInfo.getTaskNo();			
//				if(taskNo!=null && smsContact!=null){ 
//					String smsContent = Messages.getString("sms.ZxFileToFileEnd");
//					long startTime = task1.getStartDate().getTime();
//					long endTime = task1.getEndDate().getTime();
//					smsContent = smsContent.replace("processTime", secToTime(endTime-startTime));
//					smsContent = smsContent.replace("taskNo", taskNo);
//					SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd hh:mm:ss");
//					smsContent = smsContent.replace("endTime",sdf.format(task1.getEndDate()));
//					System.out.println(smsContact);
//					  String smsContactArr[] = smsContact.split(",");
//					  for(int i=0;i<smsContactArr.length;i++){
//							SocketUtil.sendSms(smsContactArr[i], smsContent);
//					  }
//					String serverIp = Messages.getString("sms.SocketServerIp");
//					String serverPort = Messages.getString("sms.SocketServerPort");
//					SocketUtil.callSocketServer(serverIp, Integer.parseInt(serverPort), "*#huarui#*|"+taskNo+"|1");//结束回调接口						
//				}	
//			*/}
//			if(isTableTaskRun){
//				TaskMapper taskMapper = (TaskMapper) SpringUtil.getBean("taskMapper");
//				ZxBaseInfoMapper zxBaseInfoMapper = (ZxBaseInfoMapper) SpringUtil.getBean("zxBaseInfoMapper");
//				Task task1= taskMapper.selectByPrimaryKey(this.tableTask.getTaskId());
//				List<Map<String,String>> listMap =taskMapper.getScanResAttrByTaskId(task.getId());
//				
//
//				if(null!=listMap.get(0)){
//				String attribute1 = listMap.get(0).get("ATTRIBUTE1");
//				ZxBaseInfo zxBaseInfo = zxBaseInfoMapper.selectByPrimaryKey(attribute1.split(",")[1]);
//				String taskNo = zxBaseInfo.getTaskNo();			
//				if(taskNo!=null && smsContact!=null){ 
//					String smsContent = Messages.getString("sms.ZxFileToFileEnd");
//					long startTime = task1.getStartDate().getTime();
//					long endTime = task1.getEndDate().getTime();
//					smsContent = smsContent.replace("processTime", secToTime(endTime-startTime));
//					smsContent = smsContent.replace("taskNo", taskNo);
//					SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd hh:mm:ss");
//					smsContent = smsContent.replace("endTime",sdf.format(task1.getEndDate()));
//					System.out.println(smsContact);
//					  String smsContactArr[] = smsContact.split(",");
//					  for(int i=0;i<smsContactArr.length;i++){
//							SocketUtil.sendSms(smsContactArr[i], smsContent);
//					  }
//					String serverIp = Messages.getString("sms.SocketServerIp");
//					String serverPort = Messages.getString("sms.SocketServerPort");
//					SocketUtil.callSocketServer(serverIp, Integer.parseInt(serverPort), "*#huarui#*|"+taskNo+"|1");//结束回调接口						
//				}	
//				}
//			}
//		} catch (NumberFormatException e) {
//			
//			e.printStackTrace();
//			Helper.insertTableErrorInf(task, tableTask, "", "", "", 0, "发送脱敏成功短信出错:"+e.getMessage());
//		} catch (IOException e) {
//			
//			e.printStackTrace();
//			Helper.insertTableErrorInf(task, tableTask, "", "", "", 0, "发送脱敏成功短信出错:"+e.getMessage());
//		}
		asynRefreshPage();
	}
	/* 
	 * 毫秒转化时分秒毫秒 
	 */  
	public static String secToTime(Long ms) {  
	    Integer ss = 1000;  
	    Integer mi = ss * 60;  
	    Integer hh = mi * 60;  
	    Integer dd = hh * 24;  
	  
	    Long day = ms / dd;  
	    Long hour = (ms - day * dd) / hh;  
	    Long minute = (ms - day * dd - hour * hh) / mi;  
	    Long second = (ms - day * dd - hour * hh - minute * mi) / ss;  
	    Long milliSecond = ms - day * dd - hour * hh - minute * mi - second * ss;  
	      
	    StringBuffer sb = new StringBuffer();  
	    if(day > 0) {  
	        sb.append(day+"天");  
	    }  
	    if(hour > 0) {  
	        sb.append(hour+"小时");  
	    }  
	    if(minute > 0) {  
	        sb.append(minute+"分");  
	    }  
	    if(second > 0) {  
	        sb.append(second+"秒");  
	    }  
	    if(milliSecond > 0) {  
	        sb.append(milliSecond+"毫秒");  
	    }  
	    return sb.toString();  
	}  	
	/* (non-Javadoc)
	 * @see com.core.mask.AbstractFileToFileTask#getThreadRowNum()
	 */
	@Override
	public int getThreadRowNum() {
		
		return 0;
	}
	/* (non-Javadoc)
	 * @see com.core.mask.AbstractFileToFileTask#prepareThread(java.lang.String)
	 */
	@SuppressWarnings("rawtypes")
	@Override
	public LinkedList prepareThread(String sourceOwner) {
		
		return null;
	}
}