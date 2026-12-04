package com.oracledump.pretreatment; 

import java.io.File;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Date;
import java.util.HashMap;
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
import com.core.utils.StringUtils;
import com.core.utils.UbLogUtils;
import com.oracledump.utils.OracleDataPumpAndDumpUtils;
//import com.oracledump.utils.OracleDumpUtils;
import com.zhhr.dao.ScanOracleDumpTableMapper;
import com.zhhr.dao.ScanResultsMapper;
import com.zhhr.dao.TableColumnsTaskMapper;
import com.zhhr.dao.TablePartitionTaskMapper;
import com.zhhr.dao.TableTaskMapper;
import com.zhhr.dao.TaskMapper;
import com.zhhr.dao.TaskTabownerRelationMapper;
import com.zhhr.dao.TemplateRelationMapper;
import com.zhhr.entity.ScanOracleDumpTable;
import com.zhhr.entity.ScanResults;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.TableColumnsTask;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.entity.TaskTabownerRelation;
import com.zhhr.entity.Users;
import com.zhhr.util.ExcelUtil;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.SpringUtil;
import com.zhhr.util.UUIDUtil;
import com.zhhr.vo.ScanResultsBean;

public class OracleDumpPretreat extends AbstractFileToFilePretreat {
	
	Logger logger = Logger.getLogger(OracleDumpPretreat.class);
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
	
	public OracleDumpPretreat(ThreadPool pool,Task task,SourceTargetDef sourceDef,SourceTargetDef targetDef,Users users,List<ScanResultsBean> scanResList){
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
	public OracleDumpPretreat(ThreadPool pool,Task task,SourceTargetDef sourceDef,SourceTargetDef targetDef,Users users,List<ScanResultsBean> scanResList,TableTask tableTask){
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
		//OracleBroker ob = new OracleBroker();
	//	/Connection conn = ob.getOracleConnById(sourceTargetId);
		return null;
	}
	/**
	 * 得到表拥有者的关系
	 * @param taskId
	 * @return
	 */
	private List<TaskTabownerRelation> getOwnerList(String taskId) {
		TaskTabownerRelationMapper ttrm = (TaskTabownerRelationMapper)SpringUtil.getBean("taskTabownerRelationMapper");
		List<TaskTabownerRelation> list = ttrm.getTaskTabownerRelationByTaskId(taskId);
		return list;
	}
	private String  getTargetOwner(String sourceFile) {

		if("DB".equals(this.targetDef.getMediaType())) {
			List<TaskTabownerRelation> list=getOwnerList(this.task.getId());
			List<TaskTabownerRelation> taskRelationlist = getOwnerList(this.task.getId());	
			return taskRelationlist.get(0).getTargetTabowner();
		}else {
			return this.targetDef.getFilePath()+Paths.get(sourceFile).getFileName();
		}
	}
	
	private String getCreateTableSql(String targetTableOwner,String sql) {
		if("DB".equals(this.targetDef.getMediaType())) {
	       sql="CREATE TABLE \""+targetTableOwner+"\"."+sql.substring("CREATE TABLE".length()).trim();
			return sql;
		}else {
			return sql;
		}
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
			String source_fileSeparator = this.sourceDef.getFileSeparator();//文件分割符
			String source_fileSuffix = this.sourceDef.getFileSuffix();//文件后缀
			
			source_fileSeparator = FileUtils.getFileSeparator(source_fileSeparator);
			
		//	String target_fileCharset = this.targetDef.getFileCharset();//字符集
		//	String target_fileHeader = this.targetDef.getFileHeader();//文件头
			//String targetTableOwner = this.targetDef.getFilePath();//文件路径
		//	String target_fileSeparator = this.targetDef.getFileSeparator();//文件分割符
		//	String target_fileSuffix = this.targetDef.getFileSuffix();//文件后缀
			
			//String targetTableOwner =?this.targetDef.getDatabaseName(): this.targetDef.getFilePath();
			//3.抓取配置的用户下的表和列
			
			
			List tempList = null;
			try{
				tempList = FileUtils.getfileNameListByPath(source_filesPath,source_fileHeader,source_fileSuffix);	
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
			// String cols= "";//列信息
			// String[] colss= null;//列信息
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
				String scanRus = "";
				String elementId = "";
				
				ScanOracleDumpTableMapper scanOracleDumpTableMapper = (ScanOracleDumpTableMapper) SpringUtil.getBean("scanOracleDumpTableMapper");

				List<ScanOracleDumpTable> dumpTableList=	scanOracleDumpTableMapper.selectByScanTaskId(this.task.getScanTaskId());
			Map<String,OracleDataPumpAndDumpUtils>  utilsMap=new HashMap<String,OracleDataPumpAndDumpUtils>();
			 OracleDataPumpAndDumpUtils utils=null;	 
			for (int i = 0; i < dumpTableList.size(); i++) {
					 
					  ScanOracleDumpTable dumpTable=dumpTableList.get(i);
					  filePath =dumpTable.getFilePath(); //文件全路径
					  fileName = FileUtils.getFileName(source_filesPath,filePath,source_fileSuffix);//文件名去掉后缀
					  fileSize = FileUtils.getFileSize(filePath);
					  Date date = new Date();
					  //减少创建对象
					  if(utilsMap.get(filePath)==null) {
						  utils=new OracleDataPumpAndDumpUtils(new File(filePath));  
						  utilsMap.put(filePath, utils);
					  }else {
						  utils=utilsMap.get(filePath);
					  }
					  //scanRus = source_filesPath+"^"+filePath;
					  scanRus = dumpTable.getFilePath()+"^"+dumpTable.getTablename();
					  logger.info(">>scanRus==:"+scanRus);
					  
					  //elementId =  (String)getTableScanResultsMap.get(scanRus);
					  elementId =  (String)getTableScanResultsMap.get(scanRus);
					  TableTask table = new TableTask();
					  table.setTableId(UUIDUtil.getUUID());
						table.setTableNo(i+1+"");
						table.setTaskId(this.task.getId());
						table.setSourceId(this.sourceDef.getSourceTargetId());
						//table.setTableName(filePath);
						table.setTableOwner(dumpTable.getFilePath());
//						table.setTargetTableOwner(target_filesPath);
//						table.setTargetTableName(fileName);//目标表和源表名称一样
						
						//table.setTableOwner(dumpTable.getTabowner());
						table.setTableName(dumpTable.getTablename());
						String targetTableOwner=getTargetOwner(dumpTable.getFilePath());
						table.setTargetTableOwner(targetTableOwner);
						table.setTargetTableName(dumpTable.getTablename());//目标表和源表名称一样
						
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
						table.setCreateTableSql(getCreateTableSql(targetTableOwner,dumpTable.getCreatTableSql()));
						//dump数据开始位置
						table.setAttribute1(dumpTable.getStartDataIndex().toString());
						table.setAttribute2(filePath);
						ttm.insertSelective(table);
						
						//有列名   按文件中的列信息获取
							  try {
									int columnId_new = 0;
									int index=0;
									int columnId = 0;
									Map<String, String> columnNameAndTypeMap=utils.getTableColumnNameAndType(dumpTable.getCreatTableSql());	
							//	for(int j=0;colss!=null&&j<colss.length;j++){
									for( Map.Entry<String, String> entry:columnNameAndTypeMap.entrySet()) {
									++columnId_new;
									columnId = columnId_new;
									scanRus = table.getTableName()+"^"+entry.getKey();
									
									logger.debug(">>scanRus==:"+scanRus);
									
									elementId =  (String)scanResultsColsMap.get(scanRus);
								//	System.out.println(">>elementId==:"+elementId);
									
									String columnName = entry.getKey();
									String tableOwner = table.getTableOwner();
									String sourceTable = table.getTableName();
									//================================
									List<ScanResults> scanResults = getLikeScanResultsByXmlColumnName(srm, this.task.getScanTaskId(), tableOwner, sourceTable,columnName);
										
										for(ScanResults scanResult:scanResults){
										
											++columnId_new;
											columnId = columnId_new;
											
											//String dataType = "xml_node";
											String nullable = "N";
											String pk_column = "N";
											// 添加列任务
											TableColumnsTask column = new TableColumnsTask();
											column.setColumnId(UUIDUtil.getUUID());
											column.setSeq(columnId);//数据库列序号
											column.setTableId(table.getTableId());
											column.setColumnName(scanResult.getColumnName());
											column.setDataType(entry.getValue());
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
											}
											tctm.insertSelective(column);
										}
									//================================
									
									
									
									
									TableColumnsTask column  = new TableColumnsTask();
									column.setColumnId(UUIDUtil.getUUID());
									column.setSeq(index++);
									column.setTableId(table.getTableId());
									column.setColumnName(entry.getKey());
									column.setDataType(entry.getValue());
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
									logger.info("oracle dump文件："+filePath+"中表::"+dumpTable.getTablename()+"预处理完成,完成进度："+(new BigDecimal((float) index / Files.size( Paths.get(filePath))* 100).setScale(3, BigDecimal.ROUND_HALF_UP).doubleValue())+ "%");
								}
							  } catch (Exception e) {
								 logger.error(filePath+";retCode=9982;retMessage=获取列信息异常:"+e.getMessage());
								e.printStackTrace();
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
	
}
