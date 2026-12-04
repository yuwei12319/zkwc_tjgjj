package plugin.pretreatment;

import java.io.File;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.apache.log4j.Logger;
import org.comet4j.core.CometContext;
import org.comet4j.core.CometEngine;
import org.dom4j.Document;
import org.dom4j.Element;
import org.dom4j.io.SAXReader;

import com.core.mask.TableTaskManager;
import com.core.mask.TaskManager;
import com.core.pool.ThreadPool;
import com.core.pretreatment.AbstractFileToFilePretreat;
import com.core.pretreatment.PreTaskHis;
import com.core.utils.FileUtils;
import com.core.utils.Helper;
import com.core.utils.StringUtils;
import com.oracle.utils.OracleBroker;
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

public class ZxXmlPretreat extends AbstractFileToFilePretreat {

	@Override
	public int getThreadRowNum() {
		return 0;
	}

	@Override
	public Connection getDbConnection(String sourceTargetId) {
		OracleBroker ob = new OracleBroker();
		Connection conn = ob.getOracleConnById(sourceTargetId);
		return conn;
	}

	// ///////////////////////////////////////////////////////////////////////
	Logger logger = Logger.getLogger(ZxXmlPretreat.class);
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

	// task预处理构造
	public ZxXmlPretreat(ThreadPool pool, Task task, SourceTargetDef sourceDef, SourceTargetDef targetDef, Users users, List<ScanResultsBean> scanResList) {
		this.pool = pool;
		this.task = task;
		this.sourceDef = sourceDef;
		this.targetDef = targetDef;
		this.users = users;
		this.scanResList = scanResList;
	}

	// singleFilePreConstructor预处理构造
	public ZxXmlPretreat(ThreadPool pool, Task task, SourceTargetDef sourceDef, SourceTargetDef targetDef, Users users, List<ScanResultsBean> scanResList,
			TableTask tableTask) {
		this.pool = pool;
		this.task = task;
		this.sourceDef = sourceDef;
		this.targetDef = targetDef;
		this.users = users;
		this.scanResList = scanResList;
		this.tableTask = tableTask;
		this.flag = true;
	}

	@SuppressWarnings("rawtypes")
	public void run() {
		TemplateRelationMapper trm = (TemplateRelationMapper) SpringUtil.getBean("templateRelationMapper");
		if (flag) {
			this.tablePreRun();
		} else {
			Long startTime = System.currentTimeMillis();
			logger.info(this.task.getTaskName() + "预处理开始!");
			TableTaskMapper ttm = (TableTaskMapper) SpringUtil.getBean("tableTaskMapper");
			TaskMapper tm = (TaskMapper) SpringUtil.getBean("taskMapper");
			TableColumnsTaskMapper tctm = (TableColumnsTaskMapper) SpringUtil.getBean("tableColumnsTaskMapper");
			String file_default_submit_num = ParamUtil.getParamValue("file_default_submit_num");
			TaskManager.updateNullTaskEndDate(this.task.getId());
			TaskManager.updateNullTaskStartDate(this.task.getId());
			// 记录预处理开始时间
			TaskManager.updateTaskStartDate(this.task.getId(), new Date());
			String source_fileCharset = this.sourceDef.getFileCharset();// 字符集
			String source_fileHeader = this.sourceDef.getFileHeader();// 文件头
			String source_filesPath = StringUtils.getNewFilePath(this.sourceDef.getFilePath());// 文件路径
			String source_fileSeparator = this.sourceDef.getFileSeparator();// 文件分割符
			String source_fileSuffix = this.sourceDef.getFileSuffix();// 文件后缀
			source_fileSeparator = FileUtils.getFileSeparator(source_fileSeparator);
			// String target_fileCharset = this.targetDef.getFileCharset();//字符集
			// String target_fileHeader = this.targetDef.getFileHeader();//文件头
			String target_filesPath = this.targetDef.getFilePath();// 文件路径
			// String target_fileSeparator =
			// this.targetDef.getFileSeparator();//文件分割符
			// String target_fileSuffix = this.targetDef.getFileSuffix();//文件后缀
			// 1,预处理开始计时,获取 字符集、文件头、文件路径、文件后缀、目标文件路径 gbk/X/path/.xml/path
			List tempList = getfileNameListByPath(source_filesPath, source_fileHeader, source_fileSuffix);
			if (null == tempList || tempList.size() < 1) {
				this.task.setRetmessage("获取到的文件空,请检查源路径文件!");
				this.task.setStatus(10);
				this.task.setEndDate(new Date());
				tm.updateByPrimaryKeySelective(this.task);
				return;
			}
			logger.info(">>tempList.size()==:" + tempList.size());
			String filePath = "";// 文件全路径
			String fileName = "";// 文件名
			long fileSize = 0L;
			Helper helper = new Helper();
			// 2,清除表列的预处理
			delHistoryPre(this.task.getId());// 清除预处理.
			// 3,insert histask and update this.task
			PreTaskHis.insertPreHis(this.task);// 插入操作历史记录
			Map scanResultsColsMap = null;// 扫描结果Map
			Map getTableScanResultsMap = null;// 扫描表用户结果
			try {
				scanResultsColsMap = helper.getScanResults(this.task.getScanTaskId(), "FILE");
				getTableScanResultsMap = helper.getTableScanResults(this.task.getScanTaskId(), "FILE");
			} catch (SQLException e1) {
				this.task.setRetmessage("获取到的文件空!");
				this.task.setStatus(10);
				this.task.setEndDate(new Date());
				tm.updateByPrimaryKeySelective(this.task);
				return;
			}
			logger.debug(">>扫描结果>scanResultsColsMap==:" + scanResultsColsMap);
			String scanRus = "";
			String elementId = "";
			String cols = "";
			for (int i = 0; i < tempList.size(); i++) {
				filePath = (String) tempList.get(i);// 文件全路径
				fileName = FileUtils.getFileName(source_filesPath, filePath, source_fileSuffix);// 文件名去掉后缀
				if (fileName.endsWith(".xml")) {
					fileName = filePath.replace(source_filesPath, "").replace(".xml", "");
				}
				if (fileName.endsWith(".XML")) {
					fileName = filePath.replace(source_filesPath, "").replace(".XML", "");
				}
				fileSize = FileUtils.getFileSize(filePath);// /文件大小 bit
				Date date = new Date();
				scanRus = source_filesPath + "^" + filePath;
				logger.debug(">>scanRus==:" + scanRus);
				elementId = (String) getTableScanResultsMap.get(scanRus);
				TableTask table = new TableTask();
				table.setTableId(UUIDUtil.getUUID());
				table.setTableNo(i + 1 + "");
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
				// move迁移 masking脱敏
				table.setBussineType(elementId == null ? "MOVE" : "MASKING");
				// 0启用1禁用
				// table.setDisableStatus(elementId ==null?1:0);
				table.setDisableStatus(0);
				// table.setSourceCount(num_rows);//num_rows
				table.setSeqLevel(5);// 优先级
				table.setStatus(2);// 0初始化 1预处理中 2预处理完成
				table.setCreatedBy(users.getUserId());
				table.setCreationDate(date);
				table.setThreadCount(this.task.getThreadCount());
				table.setStoreSize(fileSize);
				ttm.insertSelective(table);
				// 4,XML获取根元素信息 子元素信息(第一级）按根元素和第一次子元素
				try {
					// xml是否含有scanResultsColsMap
					Set<String>set=new HashSet<String>();
					for (Object o : scanResultsColsMap.keySet()) {
						// System.out.println("key=" + o + " value=" +
						// scanResultsColsMap.get(o));
						String mask = (o.toString()).split("\\^")[1];
						String file = (o.toString()).split("\\^")[0];
						if (isContainElement(file, mask, source_fileCharset)) {
							set.add(mask);//colsList.add(mask);
						}
					}
					List<String> colsList = new ArrayList<String>(set); 
					for (int j = 0; j < colsList.size(); j++) {
						scanRus = table.getTableName() + "^" + colsList.get(j);
						logger.debug(">>scanRus==:" + scanRus);
						elementId = (String) scanResultsColsMap.get(scanRus);
						// System.out.println(">>elementId==:" + elementId);
						TableColumnsTask column = new TableColumnsTask();
						column.setColumnId(UUIDUtil.getUUID());
						column.setSeq(j);
						column.setTableId(table.getTableId());
						column.setColumnName(colsList.get(j));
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
						if (null != elementId) {
							Map<String, String> map = trm.getSecurityRuleIdByElementId(this.task.getTemplateId(), elementId);
							column.setSecurityRuleId(map.get("securityRuleId"));// 算法id
							tctm.insertSelective(column);
						}
						// tctm.insertSelective(column);
					}
					logger.info(filePath + ">>cols>>::" + cols + "预处理完成!");
				} catch (Exception e) {
					logger.error(filePath + ";retCode=9982;retMessage=获取元素信息异常:" + e.getMessage());
					TaskManager.updateTaskStatus(this.task.getId(), 10);
					// 预处理结束时间
					TaskManager.updateTaskEndDate(this.task.getId(), new Date());
					PreTaskHis.updatePreHis(this.task);// 修改历史记录
					return;
				}
			}
			TaskManager.updateTaskStatus(this.task.getId(), 2);// SET 2预处理完成
			Long endTime = System.currentTimeMillis();
			// 预处理结束时间
			TaskManager.updateTaskEndDate(this.task.getId(), new Date());
			PreTaskHis.updatePreHis(this.task);// 修改历史记录
			logger.info(this.task.getTaskName() + "预处理完成!用时:" + (endTime - startTime) / 1000 + "秒!");
		}
		CometEngine engine = CometContext.getInstance().getEngine();
		engine.sendToAll(ASYN_REFRESH_CHANNEL, true);

	}

	@SuppressWarnings("unchecked")
	private boolean isContainElement(String file, String mask, String source_fileCharset) throws Exception {
		// file=f://XML_S/报文.xml mask=user_nam
		SAXReader saxReader = new SAXReader();
		// 读取文件 转换成Document
		Document document = saxReader.read(new File(file));
		// Document document =
		// saxReader.read(newByteArrayInputStream(str.getBytes("UTF-8")));
		List<Element> listUserNam = document.selectNodes("//" + mask);
		if (listUserNam.size() > 0) {
			return true;
		}
		return false;
	}

	@SuppressWarnings({ "rawtypes", "unchecked" })
	public static List getfileNameListByPath(String filePath, String fileHeader, String fileSuffix) {
		String str[] = FileUtils.batchImpData(filePath);
		List fileNameList = new ArrayList();
		if (null == str || str.length <= 0) {
			return null;
		}
		if (fileHeader.equals("X")) {
			for (int i = 0; i < str.length; i++) {
				if (FileUtils.isFile(filePath + str[i])) {
					if (str[i].endsWith(".XML") || str[i].endsWith(".xml")) {
						fileNameList.add(filePath + str[i]);
					}
				}
			}
			return fileNameList;
		}
		return null;
	}

	// 表任务预处理
	@SuppressWarnings("rawtypes")
	private void tablePreRun() {
		Long startTime = System.currentTimeMillis();
		logger.info(this.task.getTaskName() + "预处理开始!");
		TableTaskMapper ttm = (TableTaskMapper) SpringUtil.getBean("tableTaskMapper");
		// TaskMapper tm = (TaskMapper) SpringUtil.getBean("taskMapper");
		TableColumnsTaskMapper tctm = (TableColumnsTaskMapper) SpringUtil.getBean("tableColumnsTaskMapper");
		String file_default_submit_num = ParamUtil.getParamValue("file_default_submit_num");
		// 1.删除该表任务的历史预处理
		boolean historyPre = this.delHistoryTablePre(this.tableTask.getTableId());
		logger.debug(historyPre);
		// 2.设置预处理状态为“预处理中”
		TableTaskManager.updateNullTableTaskStartDate(this.tableTask.getTableId());
		TableTaskManager.updateNullTableTaskEndDate(this.tableTask.getTableId());
		TableTaskManager.updateTableTaskStartDate(this.tableTask.getTableId(), new Date());
		TableTaskManager.updateTableTaskStatus(this.tableTask.getTableId(), 1); // 1=预处理中
		String source_fileCharset = this.sourceDef.getFileCharset();// 字符集
		// String source_fileHeader = this.sourceDef.getFileHeader();// 文件头
		String source_filesPath = StringUtils.getNewFilePath(this.sourceDef.getFilePath());// 文件路径
		String source_fileSeparator = this.sourceDef.getFileSeparator();// 文件分割符
		String source_fileSuffix = this.sourceDef.getFileSuffix();// 文件后缀
		source_fileSeparator = FileUtils.getFileSeparator(source_fileSeparator);
		String target_filesPath = this.targetDef.getFilePath();// 文件路径
		String filePath = "";// 文件全路径
		String fileName = "";// 文件名
		long fileSize = 0L;
		Helper helper = new Helper();
		Map scanResultsColsMap = null;// 扫描结果Map
		Map getTableScanResultsMap = null;// 扫描表用户结果
		String cols = "";
		try {
			scanResultsColsMap = helper.getScanResults(this.task.getScanTaskId(), "FILE");
			getTableScanResultsMap = helper.getTableScanResults(this.task.getScanTaskId(), "FILE");
		} catch (SQLException e1) {
			this.task.setRetmessage("获取到的文件空!");
			return;
		}
		logger.debug(">>扫描结果>scanResultsColsMap==:" + scanResultsColsMap);
		String scanRus = "";
		String elementId = "";
		filePath = tableTask.getTableName();
		fileName = FileUtils.getFileName(source_filesPath, filePath, source_fileSuffix);// 文件名去掉后缀
		if (fileName.endsWith(".xml")) {
			fileName = filePath.replace(source_filesPath, "").replace(".xml", "");
		}
		if (fileName.endsWith(".XML")) {
			fileName = filePath.replace(source_filesPath, "").replace(".XML", "");
		}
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
		// 4,XML 是否含有 
		try {
			Set<String>set = new HashSet<String>();
			for (Object o : scanResultsColsMap.keySet()) {
				//System.out.println("key=" + o + " value=" + scanResultsColsMap.get(o));
				String mask = (o.toString()).split("\\^")[1];
				String file = (o.toString()).split("\\^")[0];
				//System.out.println(mask);
				if (isContainElement(file, mask, source_fileCharset)) {
					set.add(mask);
				}
			}
			List<String> colsList = new ArrayList<String>(set);
			for (int j = 0; j < colsList.size(); j++) {
				scanRus = table.getTableName() + "^" + colsList.get(j);
				logger.debug(">>scanRus==:" + scanRus);
				elementId = (String) scanResultsColsMap.get(scanRus);
			//	System.out.println(">>elementId==:" + elementId);
				TableColumnsTask column = new TableColumnsTask();
				column.setColumnId(UUIDUtil.getUUID());
				column.setSeq(j);
				column.setTableId(table.getTableId());
				column.setColumnName(colsList.get(j));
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
				if (null != elementId) {
					tctm.insertSelective(column);
				}
				// tctm.insertSelective(column);
			}
			logger.info(filePath + ">>cols>>::" + cols + "预处理完成!");
		} catch (Exception e) {
			logger.error(filePath + ";retCode=9982;retMessage=获取元素信息异常:" + e.getMessage());
			return;
		}
		TableTaskManager.updateTableTaskStatus(this.tableTask.getTableId(), 2); // 2=预处理完成
		Long endTime = System.currentTimeMillis();
		// 预处理结束时间
		TaskManager.updateTaskEndDate(this.task.getId(), new Date());
		TableTaskManager.updateTableTaskEndDate(this.tableTask.getTableId(), new Date());
		logger.info(this.task.getTaskName() + "预处理完成!用时:" + (endTime - startTime) / 1000 + "秒!");
	}

	// 删除表任务历史预处理（按taskId删除历史预处理表和列）
	public boolean delHistoryTablePre(String tableId) {
		// TableTaskMapper ttm=(TableTaskMapper)SpringUtil.getBean("tableTaskMapper");
		TableColumnsTaskMapper tctm = (TableColumnsTaskMapper) SpringUtil.getBean("tableColumnsTaskMapper");
		TablePartitionTaskMapper tptm = (TablePartitionTaskMapper) SpringUtil.getBean("tablePartitionTaskMapper");
		tptm.deleteTablePartitionTaskByTableId(tableId);
		tctm.deleteByTableId(tableId);
		// ttm.deleteByPrimaryKey(tableId);
		return true;
	}

}
