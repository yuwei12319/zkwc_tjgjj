package com.sftpfile.pretreatment; 

import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Date;
import java.util.List;
import java.util.Map;
import org.apache.log4j.Logger;
import org.comet4j.core.CometContext;
import org.comet4j.core.CometEngine;
import com.core.mask.TableTaskManager;
import com.core.mask.TaskManager;
import com.core.pool.ThreadPool;
import com.core.pretreatment.AbstractFileToFilePretreat;
import com.core.pretreatment.PreTaskHis;
import com.core.utils.FileUtils;
import com.core.utils.Helper;
import com.core.utils.StringEncrypter;
import com.core.utils.StringUtils;
import com.core.utils.UbLogUtils;
import com.jcraft.jsch.JSchException;
import com.oracle.utils.OracleBroker;
import com.sftpfile.entity.SftpFile;
import com.sftpfile.utils.SftpFileUtil;
import com.zhhr.dao.SftpPackageFileMapper;
import com.zhhr.dao.SourceTargetDefMapper;
import com.zhhr.dao.TableColumnsTaskMapper;
import com.zhhr.dao.TablePartitionTaskMapper;
import com.zhhr.dao.TableTaskMapper;
import com.zhhr.dao.TaskMapper;
import com.zhhr.dao.TemplateRelationMapper;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.TableColumnsTask;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.entity.Users;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.SpringUtil;
import com.zhhr.util.UUIDUtil;
import com.zhhr.vo.ScanResultsBean;

public class SftpFileToFilePretreat extends AbstractFileToFilePretreat {
	
	Logger logger = Logger.getLogger(SftpFileToFilePretreat.class);
	Task task = null;
	
	private SourceTargetDefMapper SourceTargetDm=(SourceTargetDefMapper) SpringUtil.getBean("sourceTargetDefMapper");
	ThreadPool pool = null;
	SourceTargetDef sourceDef = null;
	SourceTargetDef targetDef = null;
	Users users = null;
	List<ScanResultsBean> scanResList = null;
	private TableTask tableTask;
	private boolean flag = false;
	// 监听 chaanel 用于页面刷新
	private static final String ASYN_REFRESH_CHANNEL = "asynRefreshListener";
	
	public SftpFileToFilePretreat(ThreadPool pool,Task task,SourceTargetDef sourceDef,SourceTargetDef targetDef,Users users,List<ScanResultsBean> scanResList){
		this.pool = pool;
		this.task = task;
		this.sourceDef = sourceDef;
		this.targetDef = targetDef;
		this.users = users;
		this.scanResList = scanResList;
	}
	
	/**
	 * 单表预处理构造
	 * @param pool
	 * @param task
	 * @param sourceDef
	 * @param targetDef
	 * @param users
	 * @param scanResList
	 */
	public SftpFileToFilePretreat(ThreadPool pool,Task task,SourceTargetDef sourceDef,SourceTargetDef targetDef,Users users,List<ScanResultsBean> scanResList,TableTask tableTask){
		this.pool = pool;
		this.task = task;
		this.sourceDef = sourceDef;
		this.targetDef = targetDef;
		this.users = users;
		this.scanResList = scanResList;
		this.tableTask = tableTask;
		this.flag = true;
	}
	@Override
	public Connection getDbConnection(String sourceTargetId) {
		OracleBroker ob = new OracleBroker();
		Connection conn = ob.getOracleConnById(sourceTargetId);
		return conn;
	}
	
	@SuppressWarnings("unchecked")
	public void run(){
		
		TemplateRelationMapper trm = (TemplateRelationMapper) SpringUtil
		.getBean("templateRelationMapper");
		
		
		boolean successTag = true;
		
		  List<String> tabDirs = null;
		
		if(flag){
			this.tablePreRun();
		}else{
			Long startTime = System.currentTimeMillis();
			
			logger.info(this.task.getTaskName()+"预处理开始!");
			TableTaskMapper ttm = (TableTaskMapper)SpringUtil.getBean("tableTaskMapper");
			TaskMapper tm = (TaskMapper)SpringUtil.getBean("taskMapper");
			TableColumnsTaskMapper tctm = (TableColumnsTaskMapper)SpringUtil.getBean("tableColumnsTaskMapper");
			
			SftpPackageFileMapper fileMapper = (SftpPackageFileMapper) SpringUtil.getBean("sftpPackageFileMapper");
			
			String file_default_submit_num = ParamUtil.getParamValue("file_default_submit_num");
			  
			TaskManager.updateNullTaskEndDate(this.task.getId());
			TaskManager.updateNullTaskStartDate(this.task.getId());
			//记录预处理开始时间
		    TaskManager.updateTaskStartDate(this.task.getId(), new Date());
			String source_fileCharset = this.sourceDef.getFileCharset();//字符集
			String source_fileHeader = this.sourceDef.getFileHeader();//文件头
			String source_filesPath =  StringUtils.getNewFilePath(this.sourceDef.getFilePath());//文件路径
			String source_fileSeparator = this.sourceDef.getFileSeparator();//文件分割符
			String source_fileSuffix = this.sourceDef.getFileSuffix();//文件后缀
			source_fileSeparator = FileUtils.getFileSeparator(source_fileSeparator);
			String target_filesPath = this.targetDef.getFilePath();//文件路径
			SftpFile sftpFile = new SftpFile();
			List tempList = null;
			try {
			sftpFile.setHost(this.sourceDef.getIpAddress());
			StringEncrypter stringEncrypter = new StringEncrypter("DESede");
			sftpFile.setPasswd(stringEncrypter.decrypt(this.sourceDef.getDatabasePassword()));
			sftpFile.setPort(this.sourceDef.getPortNumber());
			sftpFile.setUser(this.sourceDef.getDatabaseUser());
			
			 sftpFile = SftpFileUtil.getSftpFile(sftpFile);//获取channel
			 
			 sftpFile.setFileCharacter(this.sourceDef.getFileCharset());
			 source_filesPath = this.sourceDef.getFilePath();
			
			 if("C".equals(source_fileHeader)) {//递归 第一层.tar 第二层 .Z
				 
				 //根据脱敏任务ID清除tar包数据
				 if(null == this.sourceDef.getAttribute3() || "N".equals(this.sourceDef.getAttribute3())){
					 
					 //根据源ID清除tar包数据
					 fileMapper.deleteBySourceId(this.sourceDef.getSourceTargetId());
					tabDirs = SftpFileUtil.getSftpFileAndDirNameListByPath(sftpFile, source_filesPath, source_fileSuffix, source_fileHeader);
					 
					 //tabDirs = SftpFileUtil.getSftpFileNameListByPath(sftpFile, source_filesPath, source_fileSuffix, source_fileHeader);
					 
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
			 }
			 
			 tempList = SftpFileUtil.getSftpFileNameListByPath(sftpFile, source_filesPath, source_fileSuffix, source_fileHeader);
			} catch (Exception e) {
				// TODO Auto-generated catch block
				logger.error("读取文件异常："+e);
				try {
					SftpFileUtil.closeChannel(sftpFile);
				} catch (JSchException e1) {
					// TODO Auto-generated catch block
					e1.printStackTrace();
				}
				 this.task.setRetmessage("获取到的文件空,请检查源路径文件!");
				 this.task.setStatus(10);
				  this.task.setEndDate(new Date());
				  tm.updateByPrimaryKeySelective(this.task);
				  return ;
				
			}finally{
				
				/*try {
					SftpFileUtil.closeChannel(sftpFile);
				} catch (JSchException e) {
					// TODO Auto-generated catch block
					e.printStackTrace();
				}*/
			}
			
			if(null==tempList || tempList.size()<1){
				
				try {
					SftpFileUtil.closeChannel(sftpFile);
				} catch (JSchException e) {
					// TODO Auto-generated catch block
					e.printStackTrace();
				}
				 this.task.setRetmessage("获取到的文件空,请检查源路径文件!");
				 this.task.setStatus(10);
				  this.task.setEndDate(new Date());
				  tm.updateByPrimaryKeySelective(this.task);
				  return ;
			}
			
			logger.info(">>tempList.size()==:"+tempList.size());
			
			String filePath = "";//文件全路径
			String fileName = "";//文件名
			long fileSize=0L;
			 String cols= "";//列信息
			 String[] colss= null;//列信息
			 String table_id=null;
			 
			 Helper helper = new Helper();
			 
			 delHistoryPre(this.task.getId());//清除预处理.
			 
			 PreTaskHis.insertPreHis(this.task);//插入操作历史记录
			 
			 	Map scanResultsColsMap = null;//扫描结果Map
			 	Map getTableScanResultsMap = null;//扫描表用户结果
			 	
			//	logger.debug(">>>querySql==:"+querySql);
				try {
					scanResultsColsMap =  helper.getScanResults(this.task.getScanTaskId(), "FILE");
					
					getTableScanResultsMap = helper.getTableScanResults(this.task.getScanTaskId(), "FILE");
				} catch (SQLException e1) {
					// TODO Auto-generated catch block
					
					try {
						SftpFileUtil.closeChannel(sftpFile);
					} catch (JSchException e) {
						// TODO Auto-generated catch block
						e.printStackTrace();
					}
						 this.task.setRetmessage("获取到的文件空!");
						 this.task.setStatus(10);
						  this.task.setEndDate(new Date());
						  tm.updateByPrimaryKeySelective(this.task);
						  return ;
				}
				
				logger.info(">>扫描结果>scanResultsColsMap==:"+scanResultsColsMap);
				 logger.info(">>getTableScanResultsMap==:"+getTableScanResultsMap);
				String scanRus = "";
				String elementId = "";
				
				SftpFileUtil SftpFileUtil = new SftpFileUtil();
				  for (int i = 0; i < tempList.size(); i++) {
					  filePath = (String)tempList.get(i);//文件全路径
					  fileName = FileUtils.getFileName(source_filesPath,filePath,source_fileSuffix);//文件名去掉后缀
					  fileSize = FileUtils.getFileSize(filePath);
					  Date date = new Date();
					  scanRus = source_filesPath+"^"+filePath;
					  logger.info(">>scanRus==:"+scanRus);
					  elementId =  (String)getTableScanResultsMap.get(scanRus);
					  TableTask table = new TableTask();
					  table.setTableId(UUIDUtil.getUUID());
						table.setTableNo(i+1+"");
						table.setTaskId(this.task.getId());
						table.setSourceId(this.sourceDef.getSourceTargetId());
						table.setTableName(filePath);
						table.setTableOwner(source_filesPath);
						table.setTargetTableOwner(target_filesPath);
						table.setTargetTableName(fileName);//目标表和源表名称一样
						table.setSourceId(this.task.getSourceId());
						table.setTargetId(this.task.getTargetId());
						table.setSubmitNumber(Long.parseLong(file_default_submit_num));
						table.setSkipDirtyData(this.task.getSkipDirtyData());
						table.setMaskWay("7");//文件脱敏
						table.setBussineType(elementId ==null?"MOVE":"MASKING");
						//0启用1禁用
						//table.setDisableStatus(elementId ==null?1:0);
						table.setDisableStatus(0);
					//	table.setSourceCount(num_rows);//num_rows
						table.setSeqLevel(5);
						table.setStatus(0);//0初始化
						table.setCreatedBy(users.getUserId());
						table.setCreationDate(date);
						table.setThreadCount(this.task.getThreadCount());
						table.setStoreSize(fileSize);
						
						try{
							ttm.insertSelective(table);	
						}catch(Exception e){
							successTag = false;
							logger.error(filePath+"保存表信息异常！",e);
						}
						
						
						//有列名   按文件中的列信息获取
						 InputStream header_is = null;
						 InputStream is = null;
							  try {
									//cols =  FileUtils.getfileColsByPath(filePath,source_fileHeader, source_fileSuffix, source_fileCharset, source_fileSeparator);
								   
								  if(this.sourceDef.getFileHeader().equals("Y")){
									  header_is = SftpFileUtil.getIsByReadFile(sftpFile, filePath+".header");
								  }
								   
								   is = SftpFileUtil.getIsByReadFile(sftpFile, filePath);
								  
								  cols =  SftpFileUtil.getfileColsByPath(sftpFile, header_is, is, source_fileHeader, source_fileSuffix, source_fileCharset, source_fileSeparator);
								
								logger.info(">filePath=:"+filePath+"|cols=:"+cols);	
									
								if(null == cols || cols.trim().equals("")){
									
									if(table.getBussineType().equals("MOVE")){
										
										table.setStatus(2);
										ttm.updateByPrimaryKeySelective(table);
										logger.info(filePath+">>cols>>::"+cols+"预处理完成!");
									}else{
										logger.error("列信息为空!!");
									}
									
									continue;
								}
								colss = cols.split(source_fileSeparator,-1);
								
								for(int j=0;j<colss.length;j++){
									
									scanRus = table.getTableName()+"^"+colss[j];
									
									logger.debug(">>scanRus==:"+scanRus);
									
									elementId =  (String)scanResultsColsMap.get(scanRus);
								//	System.out.println(">>elementId==:"+elementId);
									
									TableColumnsTask column  = new TableColumnsTask();
									column.setColumnId(UUIDUtil.getUUID());
									column.setSeq(j);
									column.setTableId(table.getTableId());
									column.setColumnName(colss[j]);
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
									
									if (null != elementId) {
										Map<String, String> map = trm.getSecurityRuleIdByElementId(this.task.getTemplateId(), elementId);
										column.setSecurityRuleId(map.get("securityRuleId"));// 算法id
									}
									
									tctm.insertSelective(column);   
								}
								
								table.setStatus(2);
								ttm.updateByPrimaryKeySelective(table);
								logger.info(filePath+">>cols>>::"+cols+"预处理完成!");
							  } catch (Exception e) {
								  
								  table.setStatus(5);
								  ttm.updateByPrimaryKeySelective(table);
									e.printStackTrace();
								 logger.error(filePath+";retCode=9982;retMessage=获取列信息异常:"+e.getMessage());
								 //  updateResultDetails(retMsg,id,"9999",repConn,"0");
								//retMap.put("retCode","9982");
							//	retMap.put("retMessage", "获取列信息异常:"+e.getMessage());
								/* TaskManager.updateTaskStatus(this.task.getId(), 10);
								  //预处理结束时间
								  TaskManager.updateTaskEndDate(this.task.getId(), new Date());
								  PreTaskHis.updatePreHis(this.task);//修改历史记录
*/								//return;
							}finally{
								try {
									if(null != header_is)
									header_is.close();
									if(null != is)
									is.close();
								} catch (IOException e) {
									// TODO Auto-generated catch block
									e.printStackTrace();
								}
							}
				  }
				  try {
						SftpFileUtil.closeChannel(sftpFile);
					} catch (JSchException e) {
						// TODO Auto-generated catch block
						e.printStackTrace();
					}
					
					if(successTag){
						TaskManager.updateTaskStatus(this.task.getId(), 2);		
					}else{
						TaskManager.updateTaskStatus(this.task.getId(), 10);		
					}
				 
				  
				  Long endTime = System.currentTimeMillis();
				  //预处理结束时间
				  TaskManager.updateTaskEndDate(this.task.getId(), new Date());
				  PreTaskHis.updatePreHis(this.task);//修改历史记录
				  this.pool.destroyPool();
				  logger.info(this.task.getTaskName()+"预处理完成!用时:"+(endTime-startTime)/1000+"秒!");
			
		}
		CometEngine engine = CometContext.getInstance().getEngine();
		if(engine!=null){
			engine.sendToAll(ASYN_REFRESH_CHANNEL, true);
		}
		//用户行为日志记录
		UbLogUtils.insertUbLog(users,String.format("文件到文件[%s],结果 预处理任务完成",task.getTaskName()));
	}
	
	/**
	 * 表任务预处理
	 */
	private void tablePreRun() {
		SftpFileUtil SftpFileUtil = new SftpFileUtil();
		Long startTime = System.currentTimeMillis();
		
		TemplateRelationMapper trm = (TemplateRelationMapper) SpringUtil
		.getBean("templateRelationMapper");

		logger.info(this.task.getTaskName() + "预处理开始!");
		TableTaskMapper ttm = (TableTaskMapper) SpringUtil.getBean("tableTaskMapper");
		TaskMapper tm = (TaskMapper) SpringUtil.getBean("taskMapper");
		TableColumnsTaskMapper tctm = (TableColumnsTaskMapper) SpringUtil.getBean("tableColumnsTaskMapper");

		String file_default_submit_num = ParamUtil.getParamValue("file_default_submit_num");

		//1.删除该表任务的历史预处理
		boolean historyPre = this.delHistoryTablePre(this.tableTask.getTableId());
		logger.debug(historyPre);
		//2.设置预处理状态为“预处理中”
		TableTaskManager.updateNullTableTaskStartDate(this.tableTask.getTableId());
		TableTaskManager.updateNullTableTaskEndDate(this.tableTask.getTableId());
		
		TableTaskManager.updateTableTaskStartDate(this.tableTask.getTableId(), new Date());
		TableTaskManager.updateTableTaskStatus(this.tableTask.getTableId(), 1); // 1=预处理中
		
		String source_fileCharset = this.sourceDef.getFileCharset();// 字符集
		String source_fileHeader = this.sourceDef.getFileHeader();// 文件头
		String source_filesPath = StringUtils.getNewFilePath(this.sourceDef
				.getFilePath());// 文件路径
		String source_fileSeparator = this.sourceDef.getFileSeparator();// 文件分割符
		String source_fileSuffix = this.sourceDef.getFileSuffix();// 文件后缀

		source_fileSeparator = FileUtils.getFileSeparator(source_fileSeparator);

		String target_filesPath = this.targetDef.getFilePath();// 文件路径
		
		String filePath = "";// 文件全路径
		String fileName = "";// 文件名
		long fileSize = 0L;
		String cols = "";// 列信息
		String[] colss = null;// 列信息
		String table_id = null;

		Helper helper = new Helper();

		Map scanResultsColsMap = null;// 扫描结果Map
		Map getTableScanResultsMap = null;// 扫描表用户结果

		try {
			scanResultsColsMap = helper.getScanResults(
					this.task.getScanTaskId(), "FILE");

			getTableScanResultsMap = helper.getTableScanResults(
					this.task.getScanTaskId(), "FILE");
		} catch (SQLException e1) {
			this.task.setRetmessage("获取到的文件空!");
			return;
		}

		logger.debug(">>扫描结果>scanResultsColsMap==:" + scanResultsColsMap);
		String scanRus = "";
		String elementId = "";
		filePath = tableTask.getTableName();
		fileName = FileUtils.getFileName(source_filesPath, filePath,source_fileSuffix);// 文件名去掉后缀
		fileSize = FileUtils.getFileSize(filePath);
		Date date = new Date();

		scanRus = source_filesPath + "^" + filePath;
		logger.debug(">>scanRus==:" + scanRus);

		elementId = (String) getTableScanResultsMap.get(scanRus);
		TableTask table = new TableTask();
		table.setTableId(tableTask.getTableId());
		table.setTableNo(tableTask.getTableNo());
		table.setTaskId(this.task.getId());
		table.setSourceId(this.sourceDef.getSourceTargetId());
		table.setTableName(filePath);
		table.setTableOwner(source_filesPath);
		table.setTargetTableOwner(target_filesPath);
		table.setTargetTableName(fileName);// 目标表和源表名称一样
		table.setSourceId(this.task.getSourceId());
		table.setTargetId(this.task.getTargetId());
		table.setSubmitNumber(Long.parseLong(file_default_submit_num));
		table.setSkipDirtyData(this.task.getSkipDirtyData());
		table.setMaskWay("7");// 文件脱敏

		table.setBussineType(elementId == null ? "MOVE" : "MASKING");
		table.setDisableStatus(0);
		table.setSeqLevel(5);
		table.setStatus(2);// 0初始化
		table.setCreatedBy(users.getUserId());
		table.setCreationDate(date);
		table.setThreadCount(this.task.getThreadCount());
		table.setStoreSize(fileSize);
		table.setRetmessage("");
		table.setTargetCount(0l);
		ttm.updateByPrimaryKeySelective(table);
		// 有列名 按文件中的列信息获取
		
		
		 InputStream header_is = null;
		 InputStream is = null;
		 SftpFile sftpFile = new SftpFile();
		try {
			sftpFile.setHost(this.sourceDef.getIpAddress());
			// pass = stringEncrypter.decrypt(pass);
			StringEncrypter stringEncrypter = new StringEncrypter("DESede");
			sftpFile.setPasswd(stringEncrypter.decrypt(this.sourceDef.getDatabasePassword()));
			sftpFile.setPort(this.sourceDef.getPortNumber());
			sftpFile.setUser(this.sourceDef.getDatabaseUser());
			
			 sftpFile = SftpFileUtil.getSftpFile(sftpFile);//获取channel
			 
			 source_filesPath = this.sourceDef.getFilePath();
			

				/*cols = FileUtils.getfileColsByPath(filePath,
						source_fileHeader, source_fileSuffix,
						source_fileCharset, source_fileSeparator);*/
				
				  header_is = SftpFileUtil.getIsByReadFile(sftpFile, filePath);
				   is = SftpFileUtil.getIsByReadFile(sftpFile, filePath);
				  
				  cols =  SftpFileUtil.getfileColsByPath(sftpFile, header_is, is, source_fileHeader, source_fileSuffix, source_fileCharset, source_fileSeparator);
				  
			if (null == cols || cols.trim().equals("")) {
				logger.error("列信息为空!!");
				return;
			}
			colss = cols.split(source_fileSeparator, -1);

		for (int j = 0; j < colss.length; j++) {

				scanRus = table.getTableName() + "^" + colss[j];

				logger.debug(">>scanRus==:" + scanRus);

				elementId = (String) scanResultsColsMap.get(scanRus);

				TableColumnsTask column = new TableColumnsTask();
				column.setColumnId(UUIDUtil.getUUID());
				column.setSeq(j);
				column.setTableId(table.getTableId());
				column.setColumnName(colss[j]);
				column.setDataType("");
				column.setPkFlag("");// 是否为主键
				column.setDataLength(0);
				column.setNullable("");
				column.setElementId(elementId);
				
				if (null != elementId) {
					 Map<String, String> map = trm.getSecurityRuleIdByElementId(this.task.getTemplateId(), elementId);
					 column.setSecurityRuleId(map.get("securityRuleId"));// 算法id
					 }
				
				column.setCreatedBy(users.getUserId());
				column.setCreationDate(date);
				column.setSynTag("N");
				column.setDisableStatus(0);
				column.setBussineType(elementId == null ? "MOVE": "MASKING");
				tctm.insertSelective(column);
			}
				logger.info(filePath + ">>cols>>::" + cols + "预处理完成!");
			} catch (Exception e) {
				e.printStackTrace();
				logger.error(filePath + ";retCode=9982;retMessage=获取列信息异常:"
						+ e.getMessage());
				return;
			}finally{
				try {
					if(null!=header_is)
					header_is.close();
					if(null!=is)
					is.close();
				} catch (IOException e) {
					// TODO Auto-generated catch block
					e.printStackTrace();
				}
				
				try {
					SftpFileUtil.closeChannel(sftpFile);
				} catch (JSchException e) {
					// TODO Auto-generated catch block
					e.printStackTrace();
				}
			}

		TableTaskManager.updateTableTaskStatus(this.tableTask.getTableId(), 2); // 2=预处理完成

		Long endTime = System.currentTimeMillis();
		// 预处理结束时间
		TaskManager.updateTaskEndDate(this.task.getId(), new Date());
		TableTaskManager.updateTableTaskEndDate(this.tableTask.getTableId(), new Date());
		logger.info(this.task.getTaskName() + "预处理完成!用时:"
				+ (endTime - startTime) / 1000 + "秒!");
	}

	/* (non-Javadoc)
	 * @see com.core.pretreatment.AbstractFileToFilePretreat#getThreadRowNum()
	 */
	@Override
	public int getThreadRowNum() {
		// TODO Auto-generated method stub
		return 0;
	}

	
	/**
	 * 删除表任务历史预处理（按taskId删除历史预处理表和列）
	 * @param taskId
	 * @return
	 */
	public boolean delHistoryTablePre(String tableId){
		//TableTaskMapper ttm = (TableTaskMapper)SpringUtil.getBean("tableTaskMapper");
		TableColumnsTaskMapper tctm = (TableColumnsTaskMapper)SpringUtil.getBean("tableColumnsTaskMapper");
		TablePartitionTaskMapper tptm =  (TablePartitionTaskMapper)SpringUtil.getBean("tablePartitionTaskMapper");
		tptm.deleteTablePartitionTaskByTableId(tableId);
		tctm.deleteByTableId(tableId);
	    //ttm.deleteByPrimaryKey(tableId);
		return true;
		
	}
	
	public static void main(String[] arg){
		
		String filePath = "H:/file/YUWEI_TEST";
		String source_fileHeader = "T";
		String source_fileCharset = "GBK";
		String source_fileSeparator = ",";
		
		try {
			String cols =  FileUtils.getfileColsByPath(filePath,source_fileHeader, null, source_fileCharset, source_fileSeparator);

		} catch (Exception e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
		
	}


}
