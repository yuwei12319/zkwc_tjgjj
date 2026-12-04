package com.file.pretreatment; 

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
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
import com.oracle.utils.OracleBroker;
import com.zhhr.dao.FileParseEntityMapper;
import com.zhhr.dao.ScanResultsMapper;
import com.zhhr.dao.TableColumnsTaskMapper;
import com.zhhr.dao.TablePartitionTaskMapper;
import com.zhhr.dao.TableTaskMapper;
import com.zhhr.dao.TaskMapper;
import com.zhhr.dao.TemplateRelationMapper;
import com.zhhr.entity.FileParseEntity;
import com.zhhr.entity.ScanResults;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.TableColumnsTask;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.entity.Users;
import com.zhhr.util.ExcelUtil;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.SpringUtil;
import com.zhhr.util.UUIDUtil;
import com.zhhr.vo.ScanResultsBean;

public class TarFileToFilePretreat extends AbstractFileToFilePretreat {
	
	Logger logger = Logger.getLogger(TarFileToFilePretreat.class);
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
	
	public TarFileToFilePretreat(ThreadPool pool,Task task,SourceTargetDef sourceDef,SourceTargetDef targetDef,Users users,List<ScanResultsBean> scanResList){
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
	public TarFileToFilePretreat(ThreadPool pool,Task task,SourceTargetDef sourceDef,SourceTargetDef targetDef,Users users,List<ScanResultsBean> scanResList,TableTask tableTask){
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
		
		TaskMapper tm = (TaskMapper) SpringUtil.getBean("taskMapper");
		TableTaskMapper ttm = (TableTaskMapper) SpringUtil.getBean("tableTaskMapper");
		ScanResultsMapper srm = (ScanResultsMapper) SpringUtil
		.getBean("scanResultsMapper");
		TableColumnsTaskMapper tctm = (TableColumnsTaskMapper) SpringUtil.getBean("tableColumnsTaskMapper");
		Map<String, String> fileMap = new LinkedHashMap<String, String>();
		
		String source_filesPath = StringUtils.getNewFilePath(this.sourceDef.getFilePath());// 文件路径
		String target_filesPath = this.targetDef.getFilePath();// 文件路径
		
		String source_fileCharset = this.sourceDef.getFileCharset();// 字符集
		String source_fileHeader = this.sourceDef.getFileHeader();// 文件头
		String source_fileSuffix = this.sourceDef.getFileSuffix();// 文件后缀
		
		String file_default_submit_num = ParamUtil.getParamValue("file_default_submit_num");
		
		if(flag){
			this.tablePreRun();
		}else{

			FileParseEntityMapper fileParseEntityMapper = (FileParseEntityMapper) SpringUtil.getBean("fileParseEntityMapper");
			HashMap<String, Object> paramMap = new HashMap<String, Object>();
			paramMap.put("batchId", task.getScanTaskId());
			List<FileParseEntity> fileEntitys = fileParseEntityMapper.queryFileParseEntityByCondition(paramMap);
			for (FileParseEntity fileEntity : fileEntitys) {
				//解析结果 0格式化文件   1非格式化文件
				String splitChar="0".equals(fileEntity.getParseResult())?fileEntity.getSplitChar():"非格式化文件";
				fileMap.put(fileEntity.getFullPath(), splitChar);
			}
		
			if ((null == fileMap || fileMap.size() < 1) && (!"2".equals(this.task.getPretreatmentLock()))) {
				this.task.setRetmessage("获取到的文件空,请检查源路径文件!");
				this.task.setStatus(10);
				this.task.setEndDate(new Date());
				tm.updateByPrimaryKeySelective(this.task);
				return;
			}
			
			String filePath = "";// 文件全路径
			String fileName = "";// 文件名
			long fileSize = 0L;
			String cols = "";// 列信息
			String[] colss = null;// 列信息
			Helper helper = new Helper();
			// 若是增量，只脱敏文件后缀为.ok.scan 的文件 1、全量 2、增量
			if ("1".equals(this.task.getPretreatmentLock())) {
				delHistoryPre(this.task.getId());// 清除预处理.
			}
			
			PreTaskHis.insertPreHis(this.task);// 插入操作历史记录
			Map scanResultsColsMap = null;// 扫描结果Map
			Map getTableScanResultsMap = null;// 扫描表用户结果
			try {
				scanResultsColsMap = helper.getScanResults(this.task.getScanTaskId(), "FILE");
				getTableScanResultsMap = helper.getTableScanResults(this.task.getScanTaskId(), "FILE");
			} catch (SQLException e) {
				e.printStackTrace();
				this.task.setRetmessage("获取到的文件空!");
				this.task.setStatus(10);
				this.task.setEndDate(new Date());
				tm.updateByPrimaryKeySelective(this.task);
				return;
			}

			String scanRus = "";
			String elementId = "";
			String tableTaskId = "";
			int index = 0;
			for (Map.Entry<String, String> entry : fileMap.entrySet()) {
				// 文件全路径
				filePath = entry.getKey();
				fileName = FileUtils.getFileName(source_filesPath, filePath, source_fileSuffix);// 文件名去掉后缀
				fileSize = FileUtils.getFileSize(filePath);
				Date date = new Date();

				scanRus = source_filesPath + "^" + filePath;
				logger.debug(">>scanRus==:" + scanRus);

				elementId = (String) getTableScanResultsMap.get(scanRus);
				TableTask table = new TableTask();
				tableTaskId = UUIDUtil.getUUID();
				table.setTableId(tableTaskId);
				table.setTableNo(String.valueOf(index++));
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
				// 0启用1禁用
				// table.setDisableStatus(elementId ==null?1:0);
				table.setDisableStatus(0);
				// table.setSourceCount(num_rows);//num_rows
				table.setSeqLevel(5);
				table.setStatus(2);// 0初始化
				table.setCreatedBy(users.getUserId());
				table.setCreationDate(date);
				
				
				table.setThreadCount(this.task.getThreadCount());
				table.setThreadCount(1);
				table.setStoreSize(fileSize);
				// attribute8 文件分隔符
				table.setAttribute8(entry.getValue());
				ttm.insertSelective(table);

				// 有列名 按文件中的列信息获取
				try {
					String splitTag=   FileUtils.getFileSeparator(entry.getValue());

						cols = FileUtils.getfileColsByPath(filePath, source_fileHeader, source_fileSuffix,
								source_fileCharset, splitTag, FileUtils.getTargetFileSeparator(entry.getValue()));

					if (null == cols || cols.trim().equals("")) {
						logger.debug("列信息为空!!");
						continue;
					}
					colss = cols.split( splitTag, -1);
					for (int j = 0; j < colss.length; j++) {

						scanRus = table.getTableName() + "^" + colss[j];

						// logger.info(">>scanRus==:"+scanRus);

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
						column.setBussineType(elementId == null ? "MOVE" : "MASKING");
						tctm.insertSelective(column);
					}
					logger.info(filePath + ">>cols>>::" + cols + "预处理完成!");
				} catch (Exception e) {
					e.printStackTrace();
					logger.error("retCode=9982;retMessage=获取列信息异常:" + e.getMessage());
					// updateResultDetails(retMsg,id,"9999",repConn,"0");
					// retMap.put("retCode","9982");
					// retMap.put("retMessage", "获取列信息异常:"+e.getMessage());
					// 181010 状态 预处理失败
					TaskManager.updateTaskMessage(this.task.getId(), "异常信息：" + e.getMessage(),5);// 任务返回信息
					TableTaskManager.updateTableTaskStatus(tableTaskId, 5);// 失败
					TaskManager.updateTaskStatus(this.task.getId(), 10); // 预处理失败
					return;
				}

			}

			TaskManager.updateTaskStatus(this.task.getId(), 2);

			Long endTime = System.currentTimeMillis();
			// 预处理结束时间
			TaskManager.updateTaskEndDate(this.task.getId(), new Date());
			PreTaskHis.updatePreHis(this.task);// 修改历史记录
		
		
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
