package com.file.pretreatment; 

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Date;
import java.util.List;
import java.util.Map;

import com.sinohuarui.utils.DateUtil;
import com.zhhr.dao.*;
import com.zhhr.entity.*;
import com.zhhr.service.TimingFileInDatabaseRecordService;
import org.apache.log4j.Logger;
import org.apache.tools.ant.util.DateUtils;
import org.comet4j.core.CometContext;
import org.comet4j.core.CometEngine;

import com.core.mask.TableTaskManager;
import com.core.mask.TaskManager;
import com.core.pool.ThreadPool;
import com.core.pretreatment.AbstractFileToFilePretreat;
import com.core.pretreatment.PreTaskHis;
import com.core.utils.FileUtils;
import com.core.utils.Helper;
import com.core.utils.StringUtils;
import com.core.utils.UbLogUtils;
import com.oracle.utils.OracleBroker;
import com.zhhr.util.ExcelUtil;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.SpringUtil;
import com.zhhr.util.UUIDUtil;
import com.zhhr.vo.ScanResultsBean;

public class FileToFilePretreat extends AbstractFileToFilePretreat {
	
	Logger logger = Logger.getLogger(FileToFilePretreat.class);
	Task task = null;
	ThreadPool pool = null;
	SourceTargetDef sourceDef = null;
	SourceTargetDef targetDef = null;
	Users users = null;
	List<ScanResultsBean> scanResList = null;
	private TableTask tableTask;
	private boolean flag = false;
	// 监听 chaanel 用于页面刷新
	private static final String ASYN_REFRESH_CHANNEL = "asynRefreshListener";
	
	public FileToFilePretreat(ThreadPool pool,Task task,SourceTargetDef sourceDef,SourceTargetDef targetDef,Users users,List<ScanResultsBean> scanResList){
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
	public FileToFilePretreat(ThreadPool pool,Task task,SourceTargetDef sourceDef,SourceTargetDef targetDef,Users users,List<ScanResultsBean> scanResList,TableTask tableTask){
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
		
		ScanResultsMapper srm = (ScanResultsMapper) SpringUtil
		.getBean("scanResultsMapper");
		
		if(flag){
			this.tablePreRun();
		}else{
			Long startTime = System.currentTimeMillis();
			
			logger.info(this.task.getTaskName()+"预处理开始!");
			TableTaskMapper ttm = (TableTaskMapper)SpringUtil.getBean("tableTaskMapper");
			TaskMapper tm = (TaskMapper)SpringUtil.getBean("taskMapper");
			TableColumnsTaskMapper tctm = (TableColumnsTaskMapper)SpringUtil.getBean("tableColumnsTaskMapper");
			
			
			String file_default_submit_num = ParamUtil.getParamValue("file_default_submit_num");
			
			//Connection sourceConn = getDbConnection(sourceDef.getSourceTargetId());
			
			  /*this.task.setStartDate(new Date());
			  this.task.setEndDate(null);
			  tm.updateByPrimaryKeySelective(this.task);*/
			  
			  TaskManager.updateNullTaskEndDate(this.task.getId());
			  TaskManager.updateNullTaskStartDate(this.task.getId());
			//记录预处理开始时间
		    TaskManager.updateTaskStartDate(this.task.getId(), new Date());
			  
			String source_fileCharset = this.sourceDef.getFileCharset();//字符集
			String source_fileHeader = this.sourceDef.getFileHeader();//文件头
			String source_filesPath =  StringUtils.getNewFilePath(this.sourceDef.getFilePath());//文件路径

			source_filesPath= source_filesPath.replace("//","/");

			String source_fileSeparator = this.sourceDef.getFileSeparator();//文件分割符
			String source_fileSuffix = this.sourceDef.getFileSuffix();//文件后缀
			
			source_fileSeparator = FileUtils.getFileSeparator(source_fileSeparator);
			
		//	String target_fileCharset = this.targetDef.getFileCharset();//字符集
		//	String target_fileHeader = this.targetDef.getFileHeader();//文件头
			String target_filesPath = this.targetDef.getFilePath();//文件路径
		//	String target_fileSeparator = this.targetDef.getFileSeparator();//文件分割符
		//	String target_fileSuffix = this.targetDef.getFileSuffix();//文件后缀


			ImpTaskTablesMapper ittm = (ImpTaskTablesMapper) SpringUtil.getBean("impTaskTablesMapper");
			ScanTaskMapper stm = (ScanTaskMapper) SpringUtil.getBean("scanTaskMapper");

			List<String> tableFileList = ittm.selectByTaskIdAndOwner(this.task.getId(),source_filesPath);
			ScanTask scanTask = stm.selectByPrimaryKey(task.getScanTaskId());

			List<TaskTabownerRelation> list = getOwnerList(this.task.getId());
			TaskTabownerRelation ttr = (TaskTabownerRelation) list.get(0);
			List tempList = null;
			try{

				logger.info("scanTask.getAttribute1()=:"+scanTask.getAttribute1()+"|this.task.getAllTab()=:"+this.task.getAllTab());
				if(("2".equalsIgnoreCase(scanTask.getAttribute1())||
						"3".equalsIgnoreCase(scanTask.getAttribute1())) &&
						!"N".equals(this.task.getAllTab())) {//按导入信息扫描和按表扫描
					ScanTaskTablesMapper sttm = (ScanTaskTablesMapper) SpringUtil.getBean("scanTaskTablesMapper");
					//北京银行不区分大小20211111
					//tableList = sttm.queryTables(this.task.getScanTaskId(),ttr.getSourceTabowner());
					logger.info("queryUpperTables");
					tempList = sttm.queryUpperTables(this.task.getScanTaskId(), ttr.getSourceTabowner());
				}else{
					tempList = FileUtils.getfileNameListByPath(source_filesPath,source_fileHeader,source_fileSuffix);
					logger.info("queryUpperTables_OTHER");
					if(null!=tempList || tempList.size()>=1){
						if(null!=tableFileList && tableFileList.size()>=1){
							tempList.retainAll(tableFileList);
						}

					}
				}


			}catch(Exception e){
				this.task.setRetmessage(StringUtils.getRetMessage(e.getMessage(), 50));
				 this.task.setStatus(10);
				  this.task.setEndDate(new Date());
				  tm.updateByPrimaryKeySelective(this.task);
				  return ;
			}
			 
			
			if(null==tempList || tempList.size()<1){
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
						 this.task.setRetmessage("获取到的文件空!");
						 this.task.setStatus(10);
						  this.task.setEndDate(new Date());
						  tm.updateByPrimaryKeySelective(this.task);
						  return ;
				}
				
				logger.info(">>扫描结果>scanResultsColsMap==:"+scanResultsColsMap);

			logger.info(">>扫描结果>getTableScanResultsMap==:"+getTableScanResultsMap);
				String scanRus = "";
				String elementId = "";
				  for (int i = 0; i < tempList.size(); i++) {
					  filePath = (String)tempList.get(i);//文件全路径
					  logger.info(">>filePath==:"+filePath);
					  fileName = FileUtils.getFileName(source_filesPath,filePath,source_fileSuffix);//文件名去掉后缀
					  fileSize = FileUtils.getFileSize(filePath);
					  Date date = new Date();
					  
					  scanRus = source_filesPath+"^"+filePath;
					  logger.info(">>scanRus==:"+scanRus);
					  
					  elementId =  (String)getTableScanResultsMap.get(scanRus);

					 /* String element_id = getBussineTypeColumn(srm, this.task
									  .getScanTaskId(), tableOwner, sourceTable,
							  scanResult.getColumnName());*/

					  TableTask table = new TableTask();
					  table.setTableId(UUIDUtil.getUUID());
						table.setTableNo(i+1+"");
						table.setTaskId(this.task.getId());
						table.setSourceId(this.sourceDef.getSourceTargetId());

					/*  if(!"shujuhu220719".equals(this.sourceDef.getName())){//不是沙箱，沙箱可能有特殊处理
						  filePath = source_filesPath.replace("//","/")+filePath+source_fileSuffix;
					  }*/
					  logger.info(">>filePath==:"+filePath);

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
						table.setStatus(2);//0初始化
						table.setCreatedBy(users.getUserId());
						table.setCreationDate(date);
						table.setThreadCount(this.task.getThreadCount());
						table.setStoreSize(fileSize);
						ttm.insertSelective(table);
						
						//有列名   按文件中的列信息获取
							  try {
								  //json文件处理逻辑
									if("J".equals(source_fileHeader)) {
										 //json文件处理逻辑
										colss = FileUtils.getJSONfileColsByPath(filePath,source_fileCharset);
								} else {
								if(".xls".equalsIgnoreCase(source_fileSuffix)||".XLS".equalsIgnoreCase(source_fileSuffix)||
										".xlsx".equalsIgnoreCase(source_fileSuffix)||".XLSX".equalsIgnoreCase(source_fileSuffix)){
									cols = ExcelUtil.getFristMapByFileExcelToName(source_fileHeader,filePath,source_fileCharset,
											source_fileSeparator,source_fileSuffix);
								}else{
									
									cols =  FileUtils.getfileColsByPath(filePath,source_fileHeader, source_fileSuffix, source_fileCharset, source_fileSeparator);
								}
								
								if(null == cols || cols.trim().equals("")){
									logger.debug("列信息为空!!");
									continue;
								}
								colss = cols.split(source_fileSeparator,-1);
								}
									
									int columnId_new = 0;
									int columnId = 0;
									
								for(int j=0;colss!=null&&j<colss.length;j++){
									++columnId_new;
									columnId = columnId_new;
									scanRus = table.getTableName()+"^"+colss[j];
									
									logger.debug(">>scanRus==:"+scanRus);
									
									elementId =  (String)scanResultsColsMap.get(scanRus);
								//	System.out.println(">>elementId==:"+elementId);
									
									String columnName = colss[j];
									String tableOwner = table.getTableOwner();
									String sourceTable = table.getTableName();
									//================================
									List<ScanResults> scanResults = getLikeScanResultsByXmlColumnName(srm, this.task
											.getScanTaskId(), tableOwner, sourceTable,
											columnName);
										
										for(ScanResults scanResult:scanResults){
										
											
										//	System.out.println(">>scanResult.getColumnName()==:"+scanResult.getColumnName());
											
											++columnId_new;
											columnId = columnId_new;
											
											String dataType = "xml_node";
											String nullable = "N";
											String pk_column = "N";
											// 添加列任务
											TableColumnsTask column = new TableColumnsTask();
											column.setColumnId(UUIDUtil.getUUID());
											column.setSeq(columnId);//数据库列序号
											column.setTableId(table.getTableId());
											column.setColumnName(scanResult.getColumnName());
											column.setDataType(dataType);
											column.setPkFlag(null == pk_column ? "N" : "Y");// 是否为主键
											column.setDataLength(0);
											column.setNullable(nullable);
											column.setCreatedBy(users.getUserId());
											column.setCreationDate(date);
											column.setSynTag("N");
											column.setDisableStatus(0);
											String element_id = getBussineTypeColumn(srm, this.task
													.getScanTaskId(), tableOwner, sourceTable,
													scanResult.getColumnName());
											if (null != element_id) {
												column.setElementId(element_id);
												column.setBussineType("MASKING");
												Map<String, String> map = trm.getSecurityRuleIdByElementId(this.task.getTemplateId(), element_id);
												column.setSecurityRuleId(map.get("securityRuleId"));// 算法id

												String elementName =	getElementNameBussineTypeColumn(srm, this.task
																.getScanTaskId(), tableOwner, sourceTable,
														scanResult.getColumnName());
												column.setDescription(elementName);

											}
											tctm.insertSelective(column);
										}
									//================================
									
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

										String elementName =	getElementNameBussineTypeColumn(srm, this.task
														.getScanTaskId(), tableOwner, sourceTable,
												colss[j]);
										column.setDescription(elementName);
									}
									
									
									tctm.insertSelective(column);   
								}
								logger.info(filePath+">>cols>>::"+cols+"预处理完成!");
							  } catch (Exception e) {
								 logger.error(filePath+";retCode=9982;retMessage=获取列信息异常:"+e.getMessage());
								 //  updateResultDetails(retMsg,id,"9999",repConn,"0");
								//retMap.put("retCode","9982");
							//	retMap.put("retMessage", "获取列信息异常:"+e.getMessage());
								 TaskManager.updateTaskStatus(this.task.getId(), 10);
								  //预处理结束时间
								  TaskManager.updateTaskEndDate(this.task.getId(), new Date());
								  PreTaskHis.updatePreHis(this.task);//修改历史记录
								return;
							}
						
				  }
				  
				 TaskManager.updateTaskStatus(this.task.getId(), 2);
				  
				  Long endTime = System.currentTimeMillis();
				  //预处理结束时间
				  TaskManager.updateTaskEndDate(this.task.getId(), new Date());
				  PreTaskHis.updatePreHis(this.task);//修改历史记录
				  this.pool.destroyPool();
				  logger.info(this.task.getTaskName()+"预处理完成!用时:"+(endTime-startTime)/1000+"秒!");
				  TimingFileInDatabaseRecordService timingFileInDatabaseRecordService = (TimingFileInDatabaseRecordService)SpringUtil.getBean("timingFileInDatabaseRecordService");
				  timingFileInDatabaseRecordService.updateTimingFileInDatabaseRecord(task.getTimingId(), "0", 0,
					2, null, null, DateUtil.getCurrenDateTime(), "2", this.task.getTaskName()+"预处理完成!");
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

		Long startTime = System.currentTimeMillis();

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
		try {
			if (".xls".equalsIgnoreCase(source_fileSuffix)
					|| ".XLS".equalsIgnoreCase(source_fileSuffix)
					|| ".xlsx".equalsIgnoreCase(source_fileSuffix)
					|| ".XLSX".equalsIgnoreCase(source_fileSuffix)) {
				cols = ExcelUtil.getFristMapByFileExcelToName(
						source_fileHeader, filePath, source_fileCharset,
						source_fileSeparator, source_fileSuffix);
			} else {

				cols = FileUtils.getfileColsByPath(filePath,
						source_fileHeader, source_fileSuffix,
						source_fileCharset, source_fileSeparator);
			}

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
				column.setCreatedBy(users.getUserId());
				column.setCreationDate(date);
				column.setSynTag("N");
				column.setDisableStatus(0);
				column.setBussineType(elementId == null ? "MOVE"
						: "MASKING");
			if (null != elementId) {
				TemplateRelationMapper trm = (TemplateRelationMapper) SpringUtil
						.getBean("templateRelationMapper");
				ScanResultsMapper srm = (ScanResultsMapper) SpringUtil
						.getBean("scanResultsMapper");
				Map<String, String> map = trm.getSecurityRuleIdByElementId(this.task.getTemplateId(), elementId);
				column.setSecurityRuleId(map.get("securityRuleId"));// 算法id
				String elementName =	getElementNameBussineTypeColumn(srm, this.task
								.getScanTaskId(), source_filesPath, filePath,
						colss[j]);
				logger.info("ScanTaskId=:"+this.task
						.getScanTaskId()+"|source_filesPath=:"+source_filesPath+"|fileName=:"+filePath+"|colss[j]=:"+colss[j]+"|elementName=:"+elementName);
				column.setDescription(elementName);
			}
				tctm.insertSelective(column);
			}
				logger.info(filePath + ">>cols>>::" + cols + "预处理完成!");
			} catch (Exception e) {
				logger.error(filePath + ";retCode=9982;retMessage=获取列信息异常:"
						+ e.getMessage());
				return;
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
	 * @param tableId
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

		String source_filesPath="/data/file//";

		System.out.println(source_filesPath.replace("//","/"));

		source_filesPath.replace("////","/");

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


	public List<ScanResults> getLikeScanResultsByXmlColumnName(ScanResultsMapper srm,
			String scanTaskId, String tableOwner, String tableName,
			String columnName) {
		List<ScanResults> list = srm.getLikeScanResultsByXmlColumnName(scanTaskId,
				tableOwner, tableName, columnName);
		return list;
	}
	
	/**
	 * 从扫描结果得到列业务（得到扫描elementid）
	 * 
	 * @return
	 */
	public String getBussineTypeColumn(ScanResultsMapper srm,
			String scanTaskId, String tableOwner, String tableName,
			String columnName) {
		String elementId = null;
		List<ScanResults> list = srm.getScanResultsByColumnName(scanTaskId,
				tableOwner, tableName, columnName);
		if (list.size() > 0) {
			ScanResults sr = list.get(0);
			elementId = sr.getElementId();
		}
		return elementId;
	}

	/**
	 * 从扫描结果得到列业务（得到扫描elementid）
	 *
	 * @return
	 */
	public String getElementNameBussineTypeColumn(ScanResultsMapper srm,
									   String scanTaskId, String tableOwner, String tableName,
									   String columnName) {
		String elementName = null;
		List<ScanResults> list = srm.getScanResultsByColumnName(scanTaskId,
				tableOwner, tableName, columnName);
		if (list.size() > 0) {
			ScanResults sr = list.get(0);
			elementName = sr.getElementName();
		}
		return elementName;
	}

	/**
	 * 得到表拥有者的关系
	 * @param taskId
	 * @return
	 */
	public List<TaskTabownerRelation> getOwnerList(String taskId) {
		TaskTabownerRelationMapper ttrm = (TaskTabownerRelationMapper)SpringUtil.getBean("taskTabownerRelationMapper");
		List<TaskTabownerRelation> list = ttrm.getTaskTabownerRelationByTaskId(taskId);
		return list;
	}
	
}
