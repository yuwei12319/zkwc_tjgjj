package com.sftpfile.mask;

import java.util.Date;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;

import Edms.StringEncrypter;
import Edms.StringEncrypter.EncryptionException;

import com.core.mask.AbstractFileToFileTask;
import com.core.mask.TableTaskManager;
import com.core.mask.TaskManager;
import com.core.pool.ThreadPool;
import com.core.utils.FileUtils;
import com.core.utils.StringUtils;
import com.core.utils.UbLogUtils;
import com.jcraft.jsch.JSchException;
import com.jcraft.jsch.Session;
import com.sftpfile.entity.SftpFile;
import com.sftpfile.utils.SftpFileUtil;
import com.zhhr.dao.SftpPackageFileMapper;
import com.zhhr.dao.SourceTargetDefMapper;
import com.zhhr.entity.SftpPackageFile;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.entity.TaskHis;
import com.zhhr.entity.Users;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.SpringUtil;
import com.zhhr.util.UUIDUtil;
/**
 * sftp文件脱敏文件
 * @author yuwei
 *
 *Jan 3, 2017 10:56:26 AM
 */
public class SftpFileToFileTask extends AbstractFileToFileTask{
	
	
	Task task = null;
	TableTask tableTask = null;
	ThreadPool pool = null ;

	private Users users = null;//用户信息
	
	private SourceTargetDef sourceDef = null;//源信息
	
	private SourceTargetDefMapper SourceTargetDm=(SourceTargetDefMapper) SpringUtil.getBean("sourceTargetDefMapper");
	
	private SourceTargetDef targetDef = null;//目标信息
	
	String realPath = "";//接口路径
	boolean isTaskRun = false; // 任务线程池
	boolean isTableTaskRun = false; // 表任务线程池
	boolean startFlag=false;
	
	public SftpFileToFileTask(ThreadPool pool,Task task,Users users,SourceTargetDef sourceDef,SourceTargetDef targetDef,String realPath,Boolean flag){
		this.pool = pool;
		this.task = task;
		this.users = users;
		this.sourceDef = sourceDef;
		this.targetDef = targetDef;
		this.realPath = realPath;
		this.isTaskRun = true;
		this.startFlag=flag;
		Thread.currentThread().setName("file_to_file_task_"+task.getId());
	}
	
	
	public SftpFileToFileTask(ThreadPool pool,Task task,TableTask tableTask,Users users,SourceTargetDef sourceDef,SourceTargetDef targetDef,String realPath){
		this.pool = pool;
		this.task = task;
		this.users = users;
		this.sourceDef = sourceDef;
		this.targetDef = targetDef;
		this.realPath = realPath;
		this.tableTask = tableTask;
		this.isTableTaskRun = true;
		Thread.currentThread().setName("file_to_file_tableTask_"+tableTask.getTableId());
	}
	public void run(){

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
		
		
		//--------------------------------主任务执行----start-----------------------------------------------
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
						TaskManager.updateTaskStatus(this.task.getId(), 4);
						this.pool.destroyPool();
						TaskManager.taskMap.remove(this.task.getId());
						return;
					}
				}
				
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
			
		}
		
		 //------判断tar是否解压，未解压先解压----Start------------------------------------------------------------------
		String source_fileHeader = this.sourceDef.getFileHeader();//文件头
		 if("C".equals(source_fileHeader)) {//递归 第一层.tar 第二层 .Z
			 
			 SftpFile sftpFile = new SftpFile();
				try {
				sftpFile.setHost(this.sourceDef.getIpAddress());
				StringEncrypter stringEncrypter = new StringEncrypter("DESede");
				sftpFile.setPasswd(stringEncrypter.decrypt(this.sourceDef.getDatabasePassword()));
				sftpFile.setPort(this.sourceDef.getPortNumber());
				sftpFile.setUser(this.sourceDef.getDatabaseUser());
				
				 sftpFile = SftpFileUtil.getSftpFile(sftpFile);//获取channel
				 
				 sftpFile.setFileCharacter(this.sourceDef.getFileCharset());
			 
				SftpPackageFileMapper fileMapper = (SftpPackageFileMapper) SpringUtil.getBean("sftpPackageFileMapper");
				
				String  source_filesPath = this.sourceDef.getFilePath();
				String source_fileSuffix = this.sourceDef.getFileSuffix();//文件后缀
				
			 List<String> tabDirs = null;
			 //根据脱敏任务ID清除tar包数据
			 if(null == this.sourceDef.getAttribute3() || "N".equals(this.sourceDef.getAttribute3())){
				 
				 //根据源ID清除tar包数据
				 fileMapper.deleteBySourceId(this.sourceDef.getSourceTargetId());
				 tabDirs = SftpFileUtil.getSftpFileAndDirNameListByPath(sftpFile, source_filesPath, source_fileSuffix, source_fileHeader);
				 
				// tabDirs = SftpFileUtil.getSftpFileNameListByPath(sftpFile, source_filesPath, source_fileSuffix, source_fileHeader);
				 
					//-------------------记录空文件夹---------------------------start---------------------
	 				
	 				if(null != tabDirs && tabDirs.size()>=0)	{
	 					 SftpFile sourceSftpFile = new SftpFile();//源sftp
	 							try{
	 								sourceSftpFile.setHost(this.sourceDef.getIpAddress());
	 								sourceSftpFile.setPasswd(stringEncrypter.decrypt(this.sourceDef.getDatabasePassword()));
	 								sourceSftpFile.setPort(this.sourceDef.getPortNumber());
	 								sourceSftpFile.setUser(this.sourceDef.getDatabaseUser());
	 								sourceSftpFile = SftpFileUtil.getSftpFile(sourceSftpFile);//获取channel
	 								sourceSftpFile.setFileCharacter(this.sourceDef.getFileCharset());
	 								//SftpPackageFileMapper fileMapper = (SftpPackageFileMapper) SpringUtil.getBean("sftpPackageFileMapper");
	 									for(String tableDir:tabDirs){
	 													if(SftpFileUtil.isDir(sourceSftpFile,tableDir)){//目录
	 														logger.info("文件扫描线程["+tableDir+"是目录！");
	 														boolean isEmpty = SftpFileUtil.isEmptySftpFileByPath( sourceSftpFile,  tableDir, source_fileSuffix, source_fileHeader);
	 														
	 														if(isEmpty){
	 															logger.info(tableDir+"文件夹，且目录下文件为空！");
	 															SftpFileUtil.addEmptySftpFile(UUIDUtil.getUUID(), this.sourceDef.getSourceTargetId(), "-1", this.task.getId(), this.users.getUserId(), "-1", tableDir, "DIR", "OLD", "");
	 															
	 														}else{
	 															logger.info(tableDir+"文件夹，单目录下有文件");
	 														}
	 													
	 													}else{
	 													logger.info("文件扫描线程["+tableDir+"不是目录！");
	 													}	
	 									}
	 							}catch(Exception e){
	 								e.printStackTrace();
	 							}finally{
	 								try {
	 								SftpFileUtil.closeChannel(sourceSftpFile);
	 							} catch (JSchException e) {
	 								// TODO Auto-generated catch block
	 								e.printStackTrace();
	 							}
	 							}
	 				}			
	 			
	 			
	 			//-----------------记录空文件夹-----------------------------end---------------------
				 SftpFileUtil.unTarZSftpFileNameListByPath(sftpFile, source_filesPath, source_fileSuffix, source_fileHeader,
						 null,this.task,this.users,"-1",sourceDef);
				 
				 this.sourceDef.setAttribute3("Y");
				 SourceTargetDm.updateByPrimaryKeySelective( this.sourceDef);//设置成已解压	 
			 }
			 
			// SftpFileUtil.unTarGzSftpFileNameListByPath(sftpFile, filePath, fileSuffix, fileHeader);
			 
				 } catch (Exception e) {
					 
					 logger.error("脱敏异常："+e.getMessage(),e);
					 TaskManager.updateTaskMessage(task.getId(), StringUtils.getRetMessage("脱敏异常："+e.getMessage(),100), 5);//失败
					 
						this.pool.destroyPool();
						TaskManager.taskMap.remove(this.task.getId());
						
					// e.printStackTrace();
						// TODO Auto-generated catch block
						try {
							SftpFileUtil.closeChannel(sftpFile);
						} catch (JSchException e1) {
							// TODO Auto-generated catch block
							e1.printStackTrace();
						}
						 this.task.setRetmessage("获取到的文件空,请检查源路径文件!");
						  return ;
						
					}finally{
						
						try {
							SftpFileUtil.closeChannel(sftpFile);
						} catch (JSchException e) {
							// TODO Auto-generated catch block
							e.printStackTrace();
						}
					}
		 }
				
	
		 
		 //------判断tar是否解压，未解压先解压----End------------------------------------------------------------------
		
		String rulesPath =  ParamUtil.getParamValue("LOG_FILE_PATH");;// 算法目录
		String interfaceUrl = this.realPath+"/WEB-INF/classes/beans/";//算法接口路径
		//shell命令的输入参数表 执行
		
		logger.info(">>tempList.size()==:"+tempList.size());
		String table_id = null;
		TableTask tableTask = null;
		
		if(fileSuffix == null)
			fileSuffix = "";

		//普通文本
		for (int i = 0; i < tempList.size(); i++) {
			tableTask =  tempList.get(i);
			if("X".equals(this.sourceDef.getFileHeader())){

			}else {
				super.insertBranchHis(taskHis,tableTask);  					
			}
			filePath = tableTask.getTableName();//文件全路径
			fileName = FileUtils.getFileName(filesPath,filePath,fileSuffix);//文件名去掉后缀
			table_id = tableTask.getTableId();
			if(!isMaskingSucess(filePath)){//还未导入成功
				
				if("F".equalsIgnoreCase(this.sourceDef.getFileHeader())){//固定长度文件脱敏
					logger.error("暂不支持固定长度文件SFTP脱敏!");
				}else if("W".equalsIgnoreCase(this.sourceDef.getFileHeader())){//按位脱敏
					logger.error("暂不支持按位SFTP脱敏!");
				}else if("Z".equalsIgnoreCase(this.sourceDef.getFileHeader())){//中信ODS文件脱敏
					logger.error("暂不支持ODS文件SFTP脱敏!");
				}else if("X".equals(this.sourceDef.getFileHeader())){
					logger.error("暂不支持该文件类型SFTP脱敏!");
				}
				else{//普通文件
					SftpFileToFileThread thread = new SftpFileToFileThread(i,
					    	filePath,fileName,cols,
					    	this.sourceDef,this.targetDef,this.users,this.task,
					    	rulesPath,interfaceUrl,table_id,this.pool,tableTask 
						);
					    this.pool.addExecuteTask(thread);
					    logger.info("文件:"+tableTask.getTableOwner()+"."+ tableTask.getTableName()+"脱敏线程"+i+"加入线程池..");
				}
					
				
			}else{
				logger.info("已经导入成功!");
			}
	    }	 
		
		while(true){
			logger.debug("<"+this.task.getTaskName()+"> check is over ");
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
		
		
		//-----------再检查下有误失败---------------------主任务执行----end-----------------------------------------------
		
		
	//	super.updateTaskStatus(this.task);
		if (isTaskRun) {//0初始化；1.预处理中;2预处理完成;3执行中；4成功；5失败；6暂停；7停止；8禁用；9完成		
			 
			
		//	logger.info("<" + this.task.getTaskName()+ ">任务完成");
			 
		//	TaskManager.taskMap.remove(this.task.getId());

			//大任务状态 0初始化；1.预处理中;2预处理完成;3执行中；4成功；5失败；6暂停；7停止；8禁用；9完成有失败
			Integer[] playStatus1 = { 3, 6 }; // 任务下表是否有执行的
			int playCount = getStatusCount(task.getId(), playStatus1);
			if (playCount == 0) {
				Integer[] status = { 5};
				int statusCount = getStatusCount(task.getId(), status);
				if (statusCount > 0) {// 有失败的
					
					this.pool = new ThreadPool(this.task.getThreadCount());
					// 任务完成
					
					//--------------------------------主任务执行----start-----------------------------------------------

						//执行(只执行失败的,但是第一次执行执行所有)
						
						if( null!=this.task.getBusinessChannel() 
								&& !this.task.getBusinessChannel().trim().equals("")
								&& this.task.getBusinessChannel().trim().equals("Shell_tables")){
							tempList = this.task.getTableTasks();
						}else{
							tempList = super.getDisableAndFailTableTaskByTaskId(this.task.getId());	
						}
						
					if(null==tempList || tempList.size()==0){
						logger.info("全部任务已经执行成功!不再执行!");
						TaskManager.updateTaskStatus(this.task.getId(), 4);
						this.pool.destroyPool();
						TaskManager.taskMap.remove(this.task.getId());
						return;
					}
//					logger.info(">>tempList.size()==:"+tempList.size());
					
					if(fileSuffix == null)
						fileSuffix = "";
					//普通文本
					for (int i = 0; i < tempList.size(); i++) {
						tableTask =  tempList.get(i);
						if("X".equals(this.sourceDef.getFileHeader())){

						}else {
							super.insertBranchHis(taskHis,tableTask);  					
						}
						filePath = tableTask.getTableName();//文件全路径
						fileName = FileUtils.getFileName(filesPath,filePath,fileSuffix);//文件名去掉后缀
						table_id = tableTask.getTableId();
						if(!isMaskingSucess(filePath)){//还未导入成功
							
							if("F".equalsIgnoreCase(this.sourceDef.getFileHeader())){//固定长度文件脱敏
								logger.error("暂不支持固定长度文件SFTP脱敏!");
							}else if("W".equalsIgnoreCase(this.sourceDef.getFileHeader())){//按位脱敏
								logger.error("暂不支持按位SFTP脱敏!");
							}else if("Z".equalsIgnoreCase(this.sourceDef.getFileHeader())){//中信ODS文件脱敏
								logger.error("暂不支持ODS文件SFTP脱敏!");
							}else if("X".equals(this.sourceDef.getFileHeader())){
								logger.error("暂不支持该文件类型SFTP脱敏!");
							}
							else{//普通文件
								SftpFileToFileThread thread = new SftpFileToFileThread(i,
								    	filePath,fileName,cols,
								    	this.sourceDef,this.targetDef,this.users,this.task,
								    	rulesPath,interfaceUrl,table_id,this.pool,tableTask 
									);
								    this.pool.addExecuteTask(thread);
								    logger.info("文件:"+tableTask.getTableOwner()+"."+ tableTask.getTableName()+"脱敏线程"+i+"加入线程池..");
							}
								
							
						}else{
							logger.info("已经导入成功!");
						}
				    }	 
					
					while(true){
						logger.debug("<"+this.task.getTaskName()+"> check is over ");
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
					
					//--------------------------------主任务执行----end-----------------------------------------------
					//TaskManager.updateTaskStatus(task.getId(), 9);// 9=完成有失败
				}
				
				logger.info("<" + this.task.getTaskName()+ ">任务完成");
				 
				TaskManager.taskMap.remove(this.task.getId());

				//大任务状态 0初始化；1.预处理中;2预处理完成;3执行中；4成功；5失败；6暂停；7停止；8禁用；9完成有失败
				Integer[]  playStatus = { 3, 6 }; // 任务下表是否有执行的
				 playCount = getStatusCount(task.getId(), playStatus);
				if (playCount == 0) {
					Integer[] status1 = { 5};
					int statusCount1 = getStatusCount(task.getId(), status1);
					if (statusCount1 > 0) {
						TaskManager.updateTaskStatus(task.getId(), 9);// 9=完成有失败
						
					}else{
						// 成功
						if("C".equalsIgnoreCase(this.sourceDef.getFileHeader())
						//&& false
						){//tar包压缩
							//-----状态成功将目标压缩回去---------------Start----------------------------------------
							SftpPackageFileMapper fileMapper = (SftpPackageFileMapper) SpringUtil.getBean("sftpPackageFileMapper");
							List<TableTask> tableTasks = super.getTableTaskByTaskId(this.task.getId());
							if(null!=tableTasks && tableTasks.size()>=1){
								Map<String,String> table_map = new HashMap<String,String>();
								Map<String,String> owner_map = new HashMap<String,String>();
							//	Map<String,String> owner_source_map = new HashMap<String,String>();
								for(TableTask table:tableTasks){
									///root/yuw/sftp_t/NFCP/ADD/20200311/file_add/DBHTXX_DZYXX/DBHTXX_DZYXX.tgz/DBHTXX_DZYXX/DBHTXX_DZYXX.del
									
									String tableName = table.getTableName();
									String targetName = tableName.replace(this.sourceDef.getFilePath(),this.targetDef.getFilePath());
									
									
									String lastIndexName = FileUtils.getLastDirectoryByFilePath(targetName, "");
									
									String lastIndex3Name = FileUtils.getLast3DirectoryByFilePath(targetName, "");
									
								//	String lastIndex4Name = FileUtils.getLast4DirectoryByFilePath(targetName, "");
									//root/yuw/sftp_t/NFCP/ADD/20200311/file_add/DBHTXX_DZYXX/DBHTXX_DZYXX.tgz/DBHTXX_DZYXX/
									
									//\S-999000\CORE\ADD\20200101/CORE_GGSBZL_20200101_ADD_873.del
								
									 if(lastIndexName.endsWith(".Z")) {//IBS_PB_CSTINF_HISTORY_20130807_ALL_873
									///root/yuw/sftp_t/T-s90000_0402/BILING/ADD/20200102/ODS_873000_20130807_ALL/IBS_PB_CSTINF_HISTORY_20130807_ALL_873/IBS_PB_CSTINF_HISTORY_20130807_ALL_873.del.Z	
										table_map.put(lastIndexName,lastIndexName);
										//String sourceLastIndex3Name = FileUtils.getLast3DirectoryByFilePath(tableName, "");
										String lastIndex2Name = FileUtils.getLast2DirectoryByFilePath(targetName, "");
										owner_map.put(lastIndexName, lastIndex2Name);
										//owner_source_map.put(sourceLastIndex3Name, sourcelastIndexName);
									}else if(lastIndexName.endsWith(".tar.Z")) {//IBS_PB_CSTINF_HISTORY_20130807_ALL_873
									///root/yuw/sftp_t/T-s90000_0402/BILING/ADD/20200102/ODS_873000_20130807_ALL/IBS_PB_CSTINF_HISTORY_20130807_ALL_873/IBS_PB_CSTINF_HISTORY_20130807_ALL_873.del.Z	
										table_map.put(lastIndexName,lastIndexName);
										//String sourceLastIndex3Name = FileUtils.getLast3DirectoryByFilePath(tableName, "");
										String lastIndex2Name = FileUtils.getLast2DirectoryByFilePath(targetName, "");
										owner_map.put(lastIndexName, lastIndex2Name);
										//owner_source_map.put(sourceLastIndex3Name, sourcelastIndexName);
									}else{
										table_map.put(targetName,targetName);
										///S-999000_0402/ODS/ALL/20200101/IBS_PB_CSTINF_20130807_ALL.del
									}
								}
								
								
								for(TableTask table:tableTasks){
									///root/yuw/sftp_t/NFCP/ADD/20200311/file_add/DBHTXX_DZYXX/DBHTXX_DZYXX.tgz/DBHTXX_DZYXX/DBHTXX_DZYXX.del
									
									String tableName = table.getTableName();
									String targetName = tableName.replace(this.sourceDef.getFilePath(),this.targetDef.getFilePath());
									
									String lastIndexName = FileUtils.getLastDirectoryByFilePath(targetName, "");
									
									String lastIndex3Name = FileUtils.getLast3DirectoryByFilePath(targetName, "");
									
									if(lastIndex3Name.endsWith(".tar")){//IBS_PB_CSTINF_20130807_ALL.tar
										///root/yuw/sftp_t/T-s90000_0402/BILING/ADD/20200102/CARD_873000_20130522_ADD.tar.Z
											String lastIndex4Name = FileUtils.getLast4DirectoryByFilePath(targetName, "");
											
											table_map.put(lastIndex3Name,lastIndexName);
											owner_map.put(lastIndex3Name, lastIndex4Name);
											//String sourceLastIndex2Name = FileUtils.getLast2DirectoryByFilePath(tableName, "");
											//owner_source_map.put(sourceLastIndex2Name, sourcelastIndexName);
										}
									}
								logger.info("table_map==:"+table_map.toString());
								logger.info("owner_map==:"+owner_map.toString());
								//  /root/yuw/sftp_t/T-s90000_0402/BILING/ADD/20200102/ODS_873000_20130807_ALL/IBS_PB_CSTINF_HISTORY_20130807_ALL_873/IBS_PB_CSTINF_HISTORY_20130807_ALL_873.del.Z
								// IBS_PB_CSTINF_HISTORY_20130807_ALL_873.del
							
								// /root/yuw/sftp_t/T-s90000_0402/BILING/ADD/20200102/CARD_873000_20130522_ADD/CARD_873000_20130522_ADD.tar.Z
								// CARD_CDSXFLS_20130522_ADD_873.del  CARD_CDTYSHZL_20130522_ADD_873.del  CARD_GGSBZL_20130522_ADD_873.del
								 SftpFile targetSftpFile = new SftpFile();//目标sftp
								 SftpFile sourceSftpFile = new SftpFile();//源sftp
								 StringEncrypter stringEncrypter;
								try {
									stringEncrypter = new StringEncrypter("DESede");
									targetSftpFile.setHost(this.targetDef.getIpAddress());
									 targetSftpFile.setPasswd(stringEncrypter.decrypt(this.targetDef.getDatabasePassword()));
									 targetSftpFile.setPort(this.targetDef.getPortNumber());
									 targetSftpFile.setUser(this.targetDef.getDatabaseUser());
									 targetSftpFile = SftpFileUtil.getSftpFile(targetSftpFile);//获取channel
								} catch (EncryptionException e) {
									// TODO Auto-generated catch block
									logger.error("获取目标sftp异常",e);
									TaskManager.updateTaskMessage(task.getId(), StringUtils.getRetMessage("获取目标sftp异常："+e.getMessage(),100), 5);//失败
									return;
								} catch (JSchException e) {
									// TODO Auto-generated catch block
									logger.error("获取目标sftp异常",e);
									TaskManager.updateTaskMessage(task.getId(), StringUtils.getRetMessage("获取目标sftp异常："+e.getMessage(),100), 5);//失败
									return;
								}
								
								try {
									stringEncrypter = new StringEncrypter("DESede");
									sourceSftpFile.setHost(this.sourceDef.getIpAddress());
									sourceSftpFile.setPasswd(stringEncrypter.decrypt(this.sourceDef.getDatabasePassword()));
									sourceSftpFile.setPort(this.sourceDef.getPortNumber());
									sourceSftpFile.setUser(this.sourceDef.getDatabaseUser());
										
									sourceSftpFile = SftpFileUtil.getSftpFile(sourceSftpFile);//获取channel
								} catch (EncryptionException e) {
									// TODO Auto-generated catch block
									logger.error("获取源sftp异常",e);
									TaskManager.updateTaskMessage(task.getId(), StringUtils.getRetMessage("获取源sftp异常："+e.getMessage(),100), 5);//失败
									return;
								} catch (JSchException e) {
									// TODO Auto-generated catch block
									logger.error("获取源sftp异常",e);
									TaskManager.updateTaskMessage(task.getId(), StringUtils.getRetMessage("获取源sftp异常："+e.getMessage(),100), 5);//失败
									return;
								}
								 Session  targetSession = targetSftpFile.getSession();
								 
								 Session  sourceSession = sourceSftpFile.getSession();
								 
								//------按源结构创建空文件夹-----------start-------------------------------------------------
									 
									 SftpPackageFile whereSftpPackageFile = new SftpPackageFile();
									 
									 whereSftpPackageFile.setSourceId(this.sourceDef.getSourceTargetId());
									 whereSftpPackageFile.setFileMark("OLD");
									 whereSftpPackageFile.setFileType("DIR");
									 whereSftpPackageFile.setAttribute1("EMPTY");
									 
									 List<SftpPackageFile> fileList = fileMapper.selectBysftpPackageFile(whereSftpPackageFile);
									 
									 if(null != fileList && fileList.size()>=1){
										 
										 for(SftpPackageFile packFile:fileList){
											 
											 String targetPath = packFile.getFileFullName().replace(this.sourceDef.getFilePath(),this.targetDef.getFilePath());
											 
											 String target_command = "mkdir "+targetPath;
											 logger.info("按源结构创建空文件夹："+target_command);
											 
											 try {
													SftpFileUtil.exec2(targetSession, target_command);
												} catch (Exception e) {
													 TaskManager.updateTaskMessage(task.getId(), "按源结构创建空文件夹失败！", 5);//失败
													 return;
												}
												
										 }
										 
									 }
									 
								//------按源结构创建空文件夹-----------end-------------------------------------------------
								 
								 //------打包前先删掉目标下原来的包-----------start-------------------------------------------------
								 for (Map.Entry<String,String> entry : owner_map.entrySet()) {  
									   String ownerKey = entry.getKey();  
									   
									  
									   //root/yuw/sftp_t/T-s90000_0402//ODS2/CARD_CDSXFLS_20130522_ALL_874/CARD_CDSXFLS_20130522_ALL_874.del.Z
									   String ownerValue = entry.getValue();
									   
									   String lastName = FileUtils.getLastName(ownerValue);
									   //root/yuw/sftp_t/T-s90000_0402//ODS2/CARD_CDSXFLS_20130522_ALL_874
									   
									   String rmTarZ = "";
									   
										if(ownerKey.endsWith(".tar")){
											// /root/yuw/sftp_t/T-s90000_0402//ODS2/CARD_CDSXFLS_20130522_ALL_873.del.Z/CARD_CDSXFLS_20130522_ALL_873.del.Z.tar
											// /root/yuw/sftp_t/T-s90000_0402//ODS2/CARD_CDSXFLS_20130522_ALL_873.del.Z
											rmTarZ = "rm -rf "+ownerKey.replace(lastName,"");
										//	logger.info("rm -rf "+ownerKey.replace(lastName,"")); //重新执行时先删掉原来的.tar.Z包
										}else if(ownerKey.endsWith(".Z")){
											// /root/yuw/sftp_t/T-s90000_0402//ODS2/CARD_CDSXFLS_20130522_ALL_874/CARD_CDSXFLS_20130522_ALL_874.del.Z
											// /root/yuw/sftp_t/T-s90000_0402//ODS2/CARD_CDSXFLS_20130522_ALL_874
											rmTarZ = "rm -rf "+ownerKey.replace(lastName,"");
											//logger.info("rm -rf "+ownerKey.replace(lastName,"")); //重新执行时先删掉原来的.tar包
										}else{///root/yuw/sftp_s/S-999000_0402/ODS2/IBS_PB_CSTINF_20130807_ALL.del
										//	logger.info("rm -rf "+ownerKey); //重新执行时先删掉原来的.tar包
										}
									   
									   // String lastIndex3Name = FileUtils.getLast3DirectoryByFilePath(tatlbName, "");
									 //   logger.info("lastIndex3Name=:"+lastIndex3Name);
										
										
										 try {
												SftpFileUtil.exec2(targetSession, rmTarZ);
											} catch (Exception e) {
												 TaskManager.updateTaskMessage(task.getId(), StringUtils.getRetMessage(rmTarZ+"删除源文件失败！",100), 5);//失败
												 return;
											}
											
									//yuw SftpFileUtil.exec(session,"rm -rf "+tatlbName+".tar");//删除tar
								 }
								 
								 ///////////////////////////////////////////////////////////////
								 
								 SftpPackageFile whereRmSftpPackageFile = new SftpPackageFile();
								 
								 whereRmSftpPackageFile.setSourceId(this.sourceDef.getSourceTargetId());
								 whereRmSftpPackageFile.setFileMark("OLD");
								 whereRmSftpPackageFile.setFileType("PAC");
								 
								 List<SftpPackageFile> old_pac_fileList = fileMapper.selectBysftpPackageFile(whereRmSftpPackageFile);
								 
								 if(null != old_pac_fileList && old_pac_fileList.size()>=1){
									 
									 for(SftpPackageFile packFile:old_pac_fileList){
										 
										 String targetPath = packFile.getFileFullName().replace(this.sourceDef.getFilePath(),this.targetDef.getFilePath());
										 
										 String target_command = "rm -rf "+targetPath;
										 logger.info("删除旧压缩包："+target_command);
										 
										 try {
												SftpFileUtil.exec2(targetSession, target_command);
											} catch (Exception e) {
												 TaskManager.updateTaskMessage(task.getId(), "删除旧压缩包失败！", 5);//失败
												 return;
											}
											
									 }
									 
								 }
								 
								//------打包前先删掉目标下原来的包-----------end-------------------------------------------------
								 
								 //---------将脱敏文件按源格式打包---start------------------
								for (Map.Entry<String,String> entry : table_map.entrySet()) {  
								    String tatlbNameKey = entry.getKey() ;
								    
								    String tatlbName = entry.getValue() ;
								  //  logger.info("tatlbName=:"+tatlbName);
								    if(tatlbNameKey.endsWith(".tar")){

								    	 /*String lastIndex4Name = FileUtils.getLast4DirectoryByFilePath(tatlbName, "");
								    	 String lastIndex3Name = FileUtils.getLast3DirectoryByFilePath(tatlbName, "");
								    		logger.info("tar1Z==lastIndex4Name=:"+lastIndex4Name);
								    		logger.info("tar1Z==lastIndex3Name=:"+lastIndex3Name);
								    	 String lastName = FileUtils.getLastName(tatlbName);
								    	 String last3Name = FileUtils.getLastName(lastIndex3Name);
								    	 String getEndFileName = FileUtils.getEndFileName(lastName, lastName, ".Z");
								    		logger.info("tar1.Z==getEndFileName=:"+getEndFileName);
								    	 String delZ ="cd " +tatlbName +" \n"+ "  compress -c "+getEndFileName +" > " +lastName;
									    logger.info("tar1.Z==delZ=:"+delZ);
										//SftpFileUtil.exec(targetSession,delZ);
									    
									    try {
											SftpFileUtil.exec2(targetSession, delZ);
										} catch (Exception e) {
											 TaskManager.updateTaskMessage(task.getId(),StringUtils.getRetMessage("压缩异常："+delZ,100), 5);//失败
											 return;
										}
									    	
								 		logger.info("tar1Z==lastName=:"+lastName);
								    //	String tarZ = "cd "+tatlbName+" \n tar -cZf "+lastIndex5Name +"/"+lastName +" *";
								    //	logger.info("tarZ===:"+tarZ);
								    	
								    	//-rvf  追加文件     不追加  -cZf 
								    	//String tar ="cd " +tatlbName +" \n"+ "  tar -rvf "+lastIndex4Name +"/"+last3Name+".tar " +lastName;
								    	
								 	//	String tar ="tar -cZf "+lastIndex4Name +"/"+last3Name+".tar " +lastName;
								 		
								 		String tar ="cd " +tatlbName +" \n"+ "  tar -rvf "+lastIndex4Name +"/"+last3Name+".tar " +lastName;
								 		
								    	logger.info("tar1Z==tar=:"+tar);
								    	//SftpFileUtil.exec(targetSession,tar);
								    	try {
											SftpFileUtil.exec2(targetSession, tar);
										} catch (Exception e) {
											 TaskManager.updateTaskMessage(task.getId(),StringUtils.getRetMessage("tar压缩异常："+tar,100), 5);//失败
											 return;
										}*/
								    	
								    }else if(tatlbNameKey.endsWith("tar.Z")){
								    	/**
								    	 * 
								    	 * /root/yuw/sftp_t/T-s90000_0402//BILING/ADD/20200102/ODS_873000_20130807_ALL/IBS_PB_CSTINF_HISTORY_20130807_ALL_873/IBS_PB_CSTINF_HISTORY_20130807_ALL_873.del.Z
								    	 *  /root/yuw/sftp_t/T-s90000_0402//BILING/ADD/20200102/ODS_873000_20130807_ALL/IBS_PB_CSTINF_HISTORY_20130807_ALL_873/IBS_PB_CSTINF_HISTORY_20130807_ALL_873.cvs.Z
									     *  compress IBS_PB_CSTINF_HISTORY_20130807_ALL_873.del
									     *  compress -c source.dat > target.dat.Z
									     *  变成 
									     *  IBS_PB_CSTINF_HISTORY_20130807_ALL_873.del.Z
									     */
								    	 String lastIndex2Name = FileUtils.getLast2DirectoryByFilePath(tatlbName, "");
								    	 
								    	 String lastName = FileUtils.getLastName(tatlbName);
								    		logger.info("tar2.Z==lastName=:"+lastName);
								    	//String delZ ="cd " +tatlbName +" \n"+ "  compress -c "+getEndFileName +" > " +lastName;
								    	
								      String tarZ ="cd " +tatlbName +" \n"+ "  tar -cZf "+lastIndex2Name +"/"+lastName +" *";
								    		
								  	logger.info("tar2.Z==tarZ=:"+tarZ);
								    	//SftpFileUtil.exec(targetSession,tarZ);
								    	
								    	 try {
												SftpFileUtil.exec2(targetSession, tarZ);
											} catch (Exception e) {
												 TaskManager.updateTaskMessage(task.getId(),StringUtils.getRetMessage("tar.Z压缩异常："+tarZ,100), 5);//失败
												 return;
											}
								    	
								    //	SftpFileUtil.exec(targetSession,delZ);
								    	//-rvf  追加文件   
								    //	String tar ="cd " +tatlbName +" \n"+ "  tar -rvf "+lastIndex3Name +"/"+lastName2+".tar " +lastName;
								    //	logger.info(".Z===:"+tar);
								    //	SftpFileUtil.exec(targetSession,tar);
								    }else if(tatlbNameKey.endsWith(".Z")){
								    	/**
								    	 * 
								    	 * /root/yuw/sftp_t/T-s90000_0402//BILING/ADD/20200102/ODS_873000_20130807_ALL/IBS_PB_CSTINF_HISTORY_20130807_ALL_873/IBS_PB_CSTINF_HISTORY_20130807_ALL_873.del.Z
								    	 *  /root/yuw/sftp_t/T-s90000_0402//BILING/ADD/20200102/ODS_873000_20130807_ALL/IBS_PB_CSTINF_HISTORY_20130807_ALL_873/IBS_PB_CSTINF_HISTORY_20130807_ALL_873.cvs.Z
									     *  compress IBS_PB_CSTINF_HISTORY_20130807_ALL_873.del
									     *  compress -c source.dat > target.dat.Z
									     *  变成 
									     *  IBS_PB_CSTINF_HISTORY_20130807_ALL_873.del.Z
									     */
								    	 String lastIndex2Name = FileUtils.getLast2DirectoryByFilePath(tatlbName, "");
								    	 
								    	 String lastIndex3Name = FileUtils.getLast3DirectoryByFilePath(tatlbName, "");
								    	 
								    	 String lastName = FileUtils.getLastName(tatlbName);
								    		logger.info(".Z==lastName=:"+lastName);
								    	 String getEndFileName = FileUtils.getEndFileName(lastName, lastName, ".Z");
								    		logger.info(".Z==getEndFileName=:"+getEndFileName);
								    	String delZ ="cd " +tatlbName +" \n"+ "  compress -c "+getEndFileName +" > " +lastName;
								    	
								    	
								    	logger.info(".Z==delZ=:"+delZ);
								    	
								    	//SftpFileUtil.exec(targetSession,delZ);
								    	
								    	 try {
												SftpFileUtil.exec2(targetSession, delZ);
											} catch (Exception e) {
												TaskManager.updateTaskMessage(task.getId(),StringUtils.getRetMessage(".Z压缩异常："+delZ,100), 5);//失败
												 return;
											}
											
											String moveDelZ = "";
											if(lastIndex2Name.endsWith(".tar")){//IBS_PB_CSTINF_20130807_ALL.tar
											
												 try {
														//SftpFileUtil.exec2(targetSession, "mkdir "+lastIndex3Name+"/zhhr_dZ/");
													 
													 SftpFileUtil.createDir(lastIndex3Name+"/zhhr_dZ/", targetSftpFile);
														logger.info(".Z==mkdir=:"+"mkdir "+lastIndex3Name+"/zhhr_dZ/");
													} catch (Exception e) {
														TaskManager.updateTaskMessage(task.getId(),StringUtils.getRetMessage("创建.Z压缩目录异常："+delZ,100), 5);//失败
														 return;
													}
													 moveDelZ = "cd " +tatlbName +" \n"+ " mv "+lastName +" "+lastIndex3Name+"/zhhr_dZ/";
											
											}else{
												 moveDelZ = "cd " +tatlbName +" \n"+ " mv "+lastName +" "+lastIndex2Name;
											}
								    	
								    	logger.info(".Z==mvZ=:"+moveDelZ);
								    	
								    	//SftpFileUtil.exec(targetSession,moveDelZ);
								    	
								    	 try {
												SftpFileUtil.exec2(targetSession, moveDelZ);
											} catch (Exception e) {
												 TaskManager.updateTaskMessage(task.getId(),StringUtils.getRetMessage("移动.Z异常："+moveDelZ,100), 5);//失败
												 return;
											}
								    	
								    //	SftpFileUtil.exec(targetSession,delZ);
								    	//-rvf  追加文件   
								    //	String tar ="cd " +tatlbName +" \n"+ "  tar -rvf "+lastIndex3Name +"/"+lastName2+".tar " +lastName;
								    //	logger.info(".Z===:"+tar);
								    //	SftpFileUtil.exec(targetSession,tar);
								    }
								}  
								
								
								
								//-------------
								for (Map.Entry<String,String> entry : table_map.entrySet()) {  
								    String tatlbNameKey = entry.getKey() ;
								    
								    String tatlbName = entry.getValue() ;
								  //  logger.info("tatlbName=:"+tatlbName);
								    if(tatlbNameKey.endsWith(".tar")){

								    	 String lastIndex4Name = FileUtils.getLast4DirectoryByFilePath(tatlbName, "");
								    	 String lastIndex3Name = FileUtils.getLast3DirectoryByFilePath(tatlbName, "");
								    		logger.info("tar1Z==lastIndex4Name=:"+lastIndex4Name);
								    		logger.info("tar1Z==lastIndex3Name=:"+lastIndex3Name);
								    	 String lastName = FileUtils.getLastName(tatlbName);
								    	 String last3Name = FileUtils.getLastName(lastIndex3Name);
								    	 String getEndFileName = FileUtils.getEndFileName(lastName, lastName, ".Z");
								    		logger.info("tar1.Z==getEndFileName=:"+getEndFileName);
								    //	 String delZ ="cd " +tatlbName +" \n"+ "  compress -c "+getEndFileName +" > " +lastName;
									 //   logger.info("tar1.Z==delZ=:"+delZ);
										//SftpFileUtil.exec(targetSession,delZ);
									    
									   /* try {
											SftpFileUtil.exec2(targetSession, delZ);
										} catch (Exception e) {
											 TaskManager.updateTaskMessage(task.getId(),StringUtils.getRetMessage("压缩异常："+delZ,100), 5);//失败
											 return;
										}*/
									    	
								 		logger.info("tar1Z==lastName=:"+lastName);
								    //	String tarZ = "cd "+tatlbName+" \n tar -cZf "+lastIndex5Name +"/"+lastName +" *";
								    //	logger.info("tarZ===:"+tarZ);
								    	
								    	//-rvf  追加文件     不追加  -cZf 
								    	//String tar ="cd " +tatlbName +" \n"+ "  tar -rvf "+lastIndex4Name +"/"+last3Name+".tar " +lastName;
								    	
								 	//	String tar ="tar -cZf "+lastIndex4Name +"/"+last3Name+".tar " +lastName;
								 		
								 		String tar ="cd " +lastIndex3Name+"/zhhr_dZ/" +" \n"+ "  tar -rvf "+lastIndex4Name +"/"+last3Name+".tar *" ;
								 		
								    	logger.info("tar1Z==tar=:"+tar);
								    	//SftpFileUtil.exec(targetSession,tar);
								    	try {
											SftpFileUtil.exec2(targetSession, tar);
										} catch (Exception e) {
											 TaskManager.updateTaskMessage(task.getId(),StringUtils.getRetMessage("tar压缩异常："+tar,100), 5);//失败
											 return;
										}
								    	
								    }
								}
								//------------
								
								 //---------将脱敏文件按源格式打包---end------------------
								
								  whereSftpPackageFile = new SftpPackageFile();
								 
								 whereSftpPackageFile.setSourceId(this.sourceDef.getSourceTargetId());
								 whereSftpPackageFile.setFileMark("NEW");
								 whereSftpPackageFile.setFileType("DIR");
								 
								 List<SftpPackageFile> fileList2 = fileMapper.selectBysftpPackageFile(whereSftpPackageFile);
								 
								 //--删除源和目标下面新建的目录----------start----------------------------------
								 if(null != fileList2 && fileList2.size()>=1){
									 
									 for(SftpPackageFile packFile:fileList2){
										 String source_full_name = packFile.getFileFullName();
										 
										 String target_full_name = source_full_name.replace(this.sourceDef.getFilePath(),this.targetDef.getFilePath());
										 
										 String source_command = "rm -rf "+source_full_name;
										 
										 String target_command = "rm -rf "+target_full_name;
										 
										 logger.info("source文件删除："+source_command);
										 
										 logger.info("target文件删除："+target_command);
										 logger.info("-----------------------------------------------------------------");
										 
										 try {
												SftpFileUtil.exec2(sourceSession, source_command);
											} catch (Exception e) {
												 TaskManager.updateTaskMessage(task.getId(), "源文件删除失败！", 5);//失败
												 return;
											}
										 
											 try {
													SftpFileUtil.exec2(targetSession, target_command);
												} catch (Exception e) {
													 TaskManager.updateTaskMessage(task.getId(), "目标文件删除失败！", 5);//失败
													 return;
												}
									 }
								 }else{
									 logger.info("删除文件夹为空！");
								 }
								 //--删除源和目标下面新建的目录----------end----------------------------------
								
							}
							
							
							this.sourceDef.setAttribute3("N");
							 SourceTargetDm.updateByPrimaryKeySelective(this.sourceDef);//设置成未解压
						
						}
						
						TaskManager.updateTaskStatus(task.getId(), 4);
					
					
					}
				
				}else{}	
				
				TaskManager.updateTaskEndDate(task.getId(), new Date());
			}
			
		}else if(isTableTaskRun){
			 logger.info("<" + this.tableTask.getTableName()+ ">任务完成");
			TableTaskManager.tableTaskMap.remove(this.tableTask.getTableId());
		}
		
		logger.info("文件脱敏任务完成!!");
		
		super.updateTableTaskStatus(this.task);
		
		super.updateHis(this.task,tempList);//结束时更新
				
		//用户行为日志记录
		UbLogUtils.insertUbLog(users,isTableTaskRun?tableTask.getTableId():task.getId(),isTableTaskRun);
		// 释放资源
		this.pool.destroyPool();  	
		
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