package com.cirrodata.mask.db2file;

import java.io.File;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Date;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentLinkedQueue;

import org.apache.log4j.Log4jUtil;
import org.apache.log4j.Logger;

import com.cirrodata.utils.CirroDataBroker;
import com.cirrodata.utils.CirroDataHelper;
import com.core.mask.DbToFileTask;
import com.core.mask.TableTaskManager;
import com.core.mask.TaskManager;
import com.core.pool.ThreadPool;
import com.core.utils.ConnectionBroker;
import com.core.utils.ContantsUtils;
import com.core.utils.DBUtils;
import com.core.utils.FileUtils;
import com.core.utils.Helper;
import com.core.utils.StringUtils;
import com.core.utils.UbLogUtils;
import com.core.utils.StringEncrypter.EncryptionException;
import com.zhhr.dao.BaseInfoMapper;
import com.zhhr.dao.TablePagingMapper;
import com.zhhr.dao.TableTaskMapper;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.TablePaging;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.entity.TaskHis;
import com.zhhr.entity.Users;
import com.zhhr.util.HttpUtils;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.SpringUtil;
import com.zhhr.util.UUIDUtil;

public class CirroDataToFileTask extends DbToFileTask {

	Logger logger = Logger.getLogger(CirroDataToFileTask.class);
	Logger task_logger = null;
	ThreadPool pool = null;
	Task task = null;
	Users users = null;
	String realPath = null;

	boolean isTaskRun = false; // 任务线程池
	boolean startFlag = false;// 启动任务的开关,重启为执行所有任务,启动是执行除了成功之外的

	boolean isTableTaskRun = false; // 表任务线程池
	TableTask tableTask = null;

	// 获取MS脱敏方式参数
	private static String dealModel = ParamUtil.paramMap.get("SYSTEM_DEAL_MODEL");// 脱敏模式--脱敏
	BaseInfoMapper baseInfoMapper = (BaseInfoMapper) SpringUtil.getBean("baseInfoMapper");

	/**
	 * 无参构造函数
	 */
	public CirroDataToFileTask() {
	}

	/**
	 * 主任务用到的构造函数
	 * 
	 * @param pool
	 * @param task
	 * @param users
	 * @param realPath
	 * @param flag
	 */
	public CirroDataToFileTask(ThreadPool pool, Task task, Users users, String realPath, Boolean flag) {
		this.pool = pool;
		this.task = task;
		this.users = users;
		this.realPath = realPath;
		this.startFlag = flag;
		this.isTaskRun = true;
		task_logger = Log4jUtil.getLogger("TASK_" + this.task.getId());
	}

	/**
	 * 单表执行脱敏任务用到的构造函数
	 * 
	 * @param pool
	 * @param task
	 * @param tableTask
	 * @param users
	 * @param realPath
	 */
	public CirroDataToFileTask(ThreadPool pool, Task task, TableTask tableTask, Users users, String realPath) {
		this.pool = pool;
		this.task = task;
		this.tableTask = tableTask;
		this.users = users;
		this.isTableTaskRun = true;
		this.realPath = realPath;
		task_logger = Log4jUtil.getLogger("TASK_" + this.task.getId());
	}

	/**
	 * get oracle connection
	 */
	@Override
	public Connection getDbConnection(String sourceTargetId) {
		CirroDataBroker ob = new CirroDataBroker();
		Connection conn;
		try {
			conn = ob.getConnectionBySourceTargetId(sourceTargetId);
		} catch (ClassNotFoundException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
			return null;
		} catch (EncryptionException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
			return null;
		} catch (SQLException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
			return null;
		}
		return conn;
	}

	public void run() {
		// 1.获得 tableTask 的list
		List<TableTask> list = null;
		// 获得所有脱敏表ApplyTable 的list
	//	List<ApplyTable> applyTableList = null;

		String isPreCount = ParamUtil.getParamValue("ISPRECOUNT");// 是否在预处理时获取表count

		if (isTaskRun && startFlag) {
			list = super.getDisableTableTaskByTaskId(this.task.getId());
		}
		if (isTaskRun && !startFlag) {
			list = super.getDisableAndFailTableTaskByTaskId(this.task.getId());
		}
		if (isTableTaskRun) {
			list = super.getTableTaskByTableId(this.tableTask.getTableId());
		}
		if (null == list || list.size() == 0) {
			logger.info("全部任务已经执行成功!不再执行!");
			task_logger.info("全部任务已经执行成功!不再执行!");
			TaskManager.updateTaskStatus(this.task.getId(), 4);
			this.pool.destroyPool();
			TaskManager.taskMap.remove(this.task.getId());
			return;
		}

		// 2.设置状态及开始时间,结束时间
		TaskHis taskHis = null;

		if (isTaskRun) {
			TaskManager.updateTaskStatus(this.task.getId(), 3);// 3=执行中
			TaskManager.updateTaskStartDate(this.task.getId(), new Date());
			TaskManager.updateNullTaskEndDate(this.task.getId());// 结束时间先置空
			taskHis = super.insertMainHis(this.task);// 插入主任务历史记录
		} else if (isTableTaskRun) {
			TableTaskManager.updateTableTaskStatus(this.tableTask.getTableId(), 3); // 3=执行中
			TableTaskManager.updateNullTableTaskEndDate(this.tableTask.getTableId());// 清空结束时间
			taskHis = super.insertMainHis(this.task);// 插入主任务历史记录
		}

		//String table_id = "";

		String targetId = task.getTargetId();
		SourceTargetDef sot = getSourceOrTargetDef(targetId);

		SourceTargetDef sot1 = getSourceOrTargetDef(task.getSourceId());

		// 2 根据任务的Attribute7获得是否生成建表语句的文件

		String isGenSql = this.task.getAttribute7();

		// 3 根据任务的Attribute6获得是否合并文件

		String isMergeFile = this.task.getAttribute6();
		boolean isMerge = isMergeFile.equals("Y") ? true : false;

		// 4是否生成头文件 y 有头 n 无头有列 t 无头无列
		String genHeader = sot.getFileHeader();
		boolean isgenHeader = genHeader.equals("N") ? true : false;

		// 分隔符
		String separator = sot.getFileSeparator();
		separator = FileUtils.getControlCharacterFileSeparator(separator);

		// 文件后缀
		String fileSuffix = sot.getFileSuffix();

		// 文件字符集
		String fileCharset = sot.getFileCharset();

		String DBCharset = sot1.getFileCharset();

		// 5 sql 或者 头文件 或者数据文件的路径
		//String absolutePath = "";
		// MS脱敏方式专用--目标文件目录--targetTableOwner+taskName--直接在目标生成空文件
		//String targetPath = "";
		// 待删除源路径
		//String targetTableOwner = "";
		Connection sourceConn = getDbConnection(this.task.getSourceId());
		
		
	//	logger.info("线程启动！");
	//	Runnable cirroDataHeartbeatThread = new CirroDataHeartbeatThread(sourceConn);
	//	Thread thread = new Thread(cirroDataHeartbeatThread);
	//	thread.start();
		
		
		// 分页sql插入分页表
		TablePagingMapper tpm = (TablePagingMapper) SpringUtil.getBean("tablePagingMapper");

		try {
			// tableTaskList:for (TableTask table : list) {}
			SourceTargetDef sourceDef = getSourceTargetDef(this.task.getSourceId());
			runTask(taskHis, sourceConn, sourceDef, tpm, isMergeFile, genHeader, isGenSql, fileSuffix, separator,
					isPreCount, isMerge, isgenHeader, fileCharset, DBCharset);
			// 4.检查线程池状态(及任务结束修改状态)
			super.checkTaskState(this.pool, isTaskRun, this.task, isTableTaskRun, this.tableTask);
			// 用户行为日志记录
			UbLogUtils.insertUbLog(users, isTableTaskRun ? tableTask.getTableId() : task.getId(), isTableTaskRun);
			super.updateHis(this.task, list);// 结束时更新

		} catch (Exception e) {
			e.printStackTrace();
		} finally {
			// 5.回收资源
			
		//	logger.info("线程销毁！");
		//	thread.interrupt();
			 
			try {
				if (null != sourceConn && !sourceConn.isClosed()) {
					sourceConn.close();
					sourceConn = null;
				}
			} catch (SQLException e) {
				e.printStackTrace();
			}
			this.pool.destroyPool();
		}

	}

	private void runTask(TaskHis taskHis, Connection sourceConn, SourceTargetDef sourceDef, TablePagingMapper tpm,
			String isMergeFile, String genHeader, String isGenSql, String fileSuffix, String separator,
			String isPreCount, boolean isMerge, boolean isgenHeader, String fileCharset, String DBCharset)
			throws SQLException {

		TableTaskMapper tableTaskMapper = (TableTaskMapper) SpringUtil.getBean("tableTaskMapper");
		String localIP = HttpUtils.getLocalIP();
		//int table_length = 0;
		TableTask tableTask = null;
		if (isTaskRun) {
			// 执行，首先执行有IP 地址的表任务
			List<TableTask> failtableTasks = null;
			// 重新执行
			if (startFlag) {
				// ip 制默认值
				tableTaskMapper.updateBathIPByTaskId(this.task.getId(), TEMPIPSTATE);
				logger.info(task.getTaskName() + " 任务重新执行！IP 地址制空");
				task_logger.info(task.getTaskName() + " 任务重新执行！IP 地址制空");
			} else {
				// 执行
				failtableTasks = tableTaskMapper.getFailTableTaskByTaskId(this.task.getId(), localIP, null);
			}

			if (failtableTasks != null && failtableTasks.size() > 0) {

				failTableQueue = new ConcurrentLinkedQueue<TableTask>();
				for (TableTask failtableTask : failtableTasks) {
					failTableQueue.offer(failtableTask);
				}

			}
			Double cpuusage = Double.valueOf(ParamUtil.getParamValue("CPUUSAGE"));
			Double memoryusage = Double.valueOf(ParamUtil.getParamValue("MEMORYUSAGE"));

			String taskId = this.task.getId();
			String tableId = this.tableTask == null ? null : this.tableTask.getTableId();
			while (true) {
				tableTask = getTableTask(tableTaskMapper, localIP, cpuusage, memoryusage, taskId, tableId, isTaskRun,
						startFlag);
				if (tableTask == null) {
					break;
				}
				// boolean label = runTableTask(tableTask, taskHis, sourceConn, sourceDef, tpm);
				boolean label = runTableTask(tableTask, taskHis, sourceConn, sourceDef, tpm, isMergeFile, genHeader,
						isGenSql, fileSuffix, separator, isPreCount, isMerge, isgenHeader, fileCharset, DBCharset);
				if (label) {
					break;
				}
			}
		} else {
			// 单表执行

			if (TEMPIPSTATE.equals(this.tableTask.getAttribute7()) || this.tableTask.getAttribute7() == null) {
				tableTaskMapper.updateIPByTableId(this.tableTask.getTableId(), localIP);
			}

			// runTableTask(this.tableTask, taskHis, sourceConn, targetConn, sourceDef,
			// targetDef, tpm);
			runTableTask(this.tableTask, taskHis, sourceConn, sourceDef, tpm, isMergeFile, genHeader, isGenSql,
					fileSuffix, separator, isPreCount, isMerge, isgenHeader, fileCharset, DBCharset);
		}

	}

	private boolean runTableTask(TableTask table, TaskHis taskHis, Connection sourceConn, SourceTargetDef sourceDef,
			TablePagingMapper tpm, String isMergeFile, String genHeader, String isGenSql, String fileSuffix,
			String separator, String isPreCount, boolean isMerge, boolean isgenHeader, String fileCharset,
			String DBCharset) {
		boolean label = false;
		super.insertBranchHis(taskHis, table);// 插入表任务
		String table_id = table.getTableId();

		// d.更新表任务状态，开始时间,清空结束时间

		TableTaskManager.updateNullTableTaskStartDate(table_id);// 清空开始时间
		TableTaskManager.updateNullTableTaskEndDate(table_id);// 清空结束时间
		// c.选择具体业务方法
		String maskWay = table.getMaskWay();

		String isSysCount = table.getIsSysCount();

		// String tableName = "\"" + table.getTableOwner() + "\".\"" +
		// table.getTableName() + "\"";
		String tableName = table.getTableOwner() + "." + table.getTableName();
		//logger.info("任务[" + this.task.getTaskName() + "]>>>>>>>>>>创建清除目标表结束,脱敏任务开始...判断表是否为空表[" + tableName + "]开始!");
		//task_logger.info("任务[" + this.task.getTaskName() + "]>>>>>>>>>>创建清除目标表结束,脱敏任务开始...判断表是否为空表[" + tableName + "]开始!");
		boolean isTableNull = false;
		
		try {
				
				try {
					DBUtils.executeSql("select 1 from dual", sourceConn);
				} catch (SQLException e) {
					// TODO Auto-generated catch block
					e.printStackTrace();
					logger.error(table.getTableOwner()+"."+table.getTableName()+"源连接为空!重新获取连接!");
					sourceConn = getDbConnection(this.task.getSourceId());
				}
				
			isTableNull = isNull(sourceConn, tableName);
		} catch (Exception e) {
			TableTask tableTask_end = new TableTask();
			tableTask_end.setTableId(table.getTableId());
			tableTask_end.setStatus(5);// 4=成功
			// tableTask_end.setSourceCount(0l);
			tableTask_end.setStartDate(new Date());
			tableTask_end.setEndDate(new Date());
			tableTask_end.setRetmessage(StringUtils.getRetMessage("判断源表是否为空异常::" + e.getMessage(), 300));
			TableTaskManager.updateTableTask(tableTask_end);
			return label;
		}

		logger.info("任务[" + this.task.getTaskName() + "]>>>>>>>>>>判断表是否为空表[" + tableName + "]结束!结果[false为空!]:"
				+ isTableNull);
		task_logger.info("任务[" + this.task.getTaskName() + "]>>>>>>>>>>判断表是否为空表[" + tableName + "]结束!结果[false为空!]:"
				+ isTableNull);

		List<String> split_sql_list = null;

		String sql = table.getCreateTableSql();
		String absolutePath = null;
		if (isMerge) {
			// 合并文件的路径为 c:/usr/databaseName/tableName
			absolutePath = table.getTargetTableOwner() + File.separator + table.getTableOwner() + File.separator
					+ table.getTableName();
		} else {
			// 不合并文件的路径为 c:/usr/databaseName/tableName/tableName
			absolutePath = table.getTargetTableOwner() + File.separator + table.getTableOwner() + File.separator
					+ table.getTableName() + File.separator + table.getTableName();
		}
		String dataFileAbsolutePath = null;
		dataFileAbsolutePath = table.getTargetTableOwner() + File.separator + table.getTableOwner() + File.separator
				+ table.getTableName();
		if (isTaskRun) {
			File f = new File(absolutePath);
			super.deleteHistoryFile(f);
		} else {
		}

		logger.info("文件绝对路径" + absolutePath);
		task_logger.info("文件绝对路径" + absolutePath);
		// 是否生成sql文件
		if (isGenSql != null && "Y".equals(isGenSql)) {
			String sqlabsolutePath = absolutePath + ".sql";
			FileUtils.saveFile(sqlabsolutePath, sql);
		}
		// 是否生成头文件
		if ("Y".equalsIgnoreCase(genHeader)) {
			String headerAbsolutePath = "";
			if ("".equals(fileSuffix.trim())) {
				headerAbsolutePath = absolutePath + ".header";
			} else {
				headerAbsolutePath = absolutePath + fileSuffix + ".header";
			}

			String sb = super.getHeader(table, separator);
			FileUtils.saveFile(headerAbsolutePath, sb);
		}
		// if中为空表
		if (!isTableNull) {
			String dataAbsolutePath = "";

			if ("".equals(fileSuffix.trim())) {
				dataAbsolutePath = absolutePath;
			} else {
				dataAbsolutePath = absolutePath + fileSuffix;
			}

			String sb = "";
			if (genHeader.equalsIgnoreCase("N")) {
				sb = super.getHeader(table, separator);
			}
			FileUtils.saveFile(dataAbsolutePath, sb);
			// 生成一个空数据文件
			logger.error("retCode=9064;retMessage=" + tableName + "数据量为空");
			task_logger.error("retCode=9064;retMessage=" + tableName + "数据量为空");
			TableTask tableTask_end = new TableTask();
			tableTask_end.setTableId(table.getTableId());
			tableTask_end.setStatus(4);// 4=成功
			tableTask_end.setSourceCount(0l);
			tableTask_end.setStartDate(new Date());
			tableTask_end.setEndDate(new Date());
			tableTask_end.setRetmessage("retCode=9064;retMessage=" + tableName + "数据量为空");
			TableTaskManager.updateTableTask(tableTask_end);
			return label;
		}

		// 子集抽取，获取条件
		String condition = " WHERE 1 = 1 ";
		if (table.getExecuteCondition() != null && !"".equals(table.getExecuteCondition())) {
			// condition += "AND " + table.getExecuteCondition();

			condition = condition + " AND "+table.getExecuteCondition();
		}

		try {
			long sourceCount = 0;
			if (table.getExecuteCondition() != null && !"".equals(table.getExecuteCondition())) {
				sourceCount = CirroDataHelper.getSourceCountByCondition(table.getTableOwner(), table.getTableName(),
						sourceConn, condition);
			} else {

				if (isPreCount.equalsIgnoreCase("Y")) {
					sourceCount = table.getSourceCount();
				} else {
					sourceCount = CirroDataHelper.getSourceCount(isSysCount, table.getTableOwner(),
							table.getTableName(), sourceConn);
				}

			}

			TableTask table_temp = new TableTask();
			table_temp.setTableId(table_id);
			table_temp.setRetmessage(" ");
			table_temp.setSourceCount(sourceCount);
			table_temp.setTargetCount(0l);
			
			
			if(0 == sourceCount){
				table_temp.setStatus(4);//4=成功	
				table_temp.setStartDate(new Date());
				table_temp.setEndDate(new Date());
				TableTaskManager.updateTableTask(table_temp);
				logger.info(table.getTableOwner()+"."+table.getTableName()+"数据量为空 ！");
				return label;
			}else{
				table_temp.setStatus(8);//8等待	
				TableTaskManager.updateTableTask(table_temp);
			}
			
			//table_temp.setStatus(8);// 8等待
			//TableTaskManager.updateTableTask(table_temp);

//			if(maskWay.equals("6")){
//				logger.info("============ maskWay=6 进入 export-load 模式===================");
//				task_logger.info("============ maskWay=6 进入 export-load 模式===================");
//				table.setStatus(table.getStatus());
//				this.run_table_task_exp(task,table,tableName,absolutePath,isMerge,genHeader,separator,fileSuffix,fileCharset,sot);
//				continue;
//			}

			logger.debug(table.getTableOwner() + "." + table.getTableName() + "分页类型:" + maskWay + "获取分页开始....");
			task_logger.debug(table.getTableOwner() + "." + table.getTableName() + "分页类型:" + maskWay + "获取分页开始....");
			Long startTime = System.currentTimeMillis();

			if (ContantsUtils.MASK_WAY_LAND_HDFS.equalsIgnoreCase(maskWay)) {
				// 6 落文件到hdfs
				split_sql_list = CirroDataHelper.getBigTabSplitHDFSSQL(table.getTableOwner(), table.getTableName(),
						sourceConn);
			} else if ((sourceCount <= table.getSplitNumber()) && sourceCount != 0) {
				split_sql_list = new ArrayList<String>();
				if (table.getExecuteCondition() != null && !"".equals(table.getExecuteCondition())) {
					split_sql_list.add("select " + super.getCirroDataColumns(table.getTableId()) + " from "
							+ table.getTableOwner() + "." + table.getTableName() + " " + condition);
				} else {
					split_sql_list.add("select " + super.getCirroDataColumns(table.getTableId()) + " from "
							+ table.getTableOwner() + "." + table.getTableName());
				}
			} else {
				if (ContantsUtils.MASK_WAY_PAGING.equalsIgnoreCase(maskWay)) { // 分页
					if (table.getExecuteCondition() != null && !"".equals(table.getExecuteCondition())) {
						split_sql_list = CirroDataHelper.getPagingTableSQLByCondition(table.getTableOwner(),
								table.getTableName(), super.getCirroDataColumns(table.getTableId()),
								table.getSplitNumber(), sourceConn, sourceCount, condition, table);
					} else {
						split_sql_list = CirroDataHelper.getPagingTableSQL(table, isSysCount, table.getTableOwner(),
								table.getTableName(), super.getCirroDataColumns(table.getTableId()),
								table.getSplitNumber(), sourceConn, sourceCount);
					}
				} else if (ContantsUtils.MASK_WAY_PARTITION.equalsIgnoreCase(maskWay)) { // 分区
					if (table.getExecuteCondition() != null && !"".equals(table.getExecuteCondition())) {
						split_sql_list = CirroDataHelper.getPartitionsTableSQLByCondition(table.getTableOwner(),
								table.getTableName(), super.getCirroDataColumns(table.getTableId()),
								table.getSplitNumber(), sourceConn, condition, table);
					} else {
						split_sql_list = CirroDataHelper.getPartitionsTableSQL(table.getTableOwner(),
								table.getTableName(), super.getCirroDataColumns(table.getTableId()),
								table.getSplitNumber(), sourceConn, table);
					}
				} else if (ContantsUtils.MASK_WAY_BLOCK.equalsIgnoreCase(maskWay)) { // 分块
					if (table.getExecuteCondition() != null && !"".equals(table.getExecuteCondition())) {
						split_sql_list = CirroDataHelper.getBigTabSplitSQLByCondition(isSysCount, table.getTableOwner(),
								table.getTableName(), super.getCirroDataColumns(table.getTableId()),
								table.getSplitNumber(), sourceConn, sourceCount, condition);
					} else {
						split_sql_list = CirroDataHelper.getBigTabSplitSQL(isSysCount, table.getTableOwner(),
								table.getTableName(), super.getCirroDataColumns(table.getTableId()),
								table.getSplitNumber(), sourceConn, sourceCount);
					}
				}
			}

			Long endTime = System.currentTimeMillis();
			logger.debug(table.getTableOwner() + "." + table.getTableName() + "分页类型:" + maskWay + "获取分页结束!用时:"
					+ (endTime - startTime) / 1000 + "秒");
			task_logger.debug(table.getTableOwner() + "." + table.getTableName() + "分页类型:" + maskWay + "获取分页结束!用时:"
					+ (endTime - startTime) / 1000 + "秒");
		} catch (SQLException e) {
			e.printStackTrace();
			TableTask table_failure = new TableTask();
			table_failure.setTableId(table.getTableId());
			table_failure.setEndDate(new Date());
			table_failure.setLastUpdatedBy(users.getUserId());
			table_failure.setLastUpdateDate(new Date());
			table_failure.setRetmessage("获取线程分割sql失败：" + e.getMessage());
			table_failure.setStatus(5);// 5失败
			TableTaskManager.updateTableTask(table_failure);
			Helper.insertTableErrorInf(task, table, "", "", "", 0, "获取线程分割sql异常:" + e.getMessage());
			return label;
		}

		// 删除分页线程记录
		super.deleteTablePagingByTableId(table.getTableId());
		// 判断行数是否为零，如果为零则跳过执行
		// if(table.getSourceCount()<=0){//行数
		logger.info(">>脱敏>>::" + (null == split_sql_list || split_sql_list.size() <= 0));
		task_logger.info(">>脱敏>>::" + (null == split_sql_list || split_sql_list.size() <= 0));

		// 分页sql插入分页表
		// TablePagingMapper tpm = (TablePagingMapper)
		// SpringUtil.getBean("tablePagingMapper");

		for (int i = 0; i < split_sql_list.size(); i++) {
			if (this.pool.IS_POOL_STOP) {
				// break tableTaskList;
				label = true;
				return label;
			}
			String pagesql = split_sql_list.get(i);
			// 子集抽取
			/*
			 * if(table.getExecuteCondition() != null &&
			 * !"".equals(table.getExecuteCondition())){ pagesql =
			 * "select "+super.getCirroDataColumns(table.getTableId())+" from (" +
			 * split_sql_list.get(i) + ") where " + table.getExecuteCondition(); }
			 */
			logger.info("库到文件分页SQL：" + pagesql);
			task_logger.info("库到文件分页SQL：" + pagesql);
			TablePaging tablePaging = new TablePaging();
			tablePaging.setId(UUIDUtil.getUUID());
			tablePaging.setSeq(i + 1);
			tablePaging.setTableId(table.getTableId());
			tablePaging.setTaskId(task.getId());
			tablePaging.setPagingType(2);// 2=脱敏sql
			tablePaging.setQuerysql(pagesql);
			tablePaging.setCreatedBy(this.users.getUserId());
			tablePaging.setStatus(0);// 默认设置状态：1执行中；2成功；3失败；
			tablePaging.setCreationDate(new Date());
			tablePaging.setLastUpdateDate(new Date());
			tpm.insert(tablePaging);
		}

		this.run_table_task(table, separator, fileCharset, dataFileAbsolutePath, isgenHeader, isMergeFile, DBCharset);

		return label;
	}

	public void run_table_task(TableTask tableTask, String separator, String fileCharset, String path,
			boolean whetherCreateColumnName, String isMergeFile, String DBCharset) {

		TablePagingMapper tpm = (TablePagingMapper) SpringUtil.getBean("tablePagingMapper");
		List<TablePaging> list = tpm.getTablePagingListByTableIdAndPagingType(tableTask.getTableId(), 2);

		StringBuffer partitioninfo = new StringBuffer();
		addTask: for (int i = 0; i < list.size(); i++) {
			File file = null;
			try {
				file = super.createPathAndFile(path, tableTask, i);
			} catch (Exception e) {
				TableTask table_failure = new TableTask();
				table_failure.setTableId(tableTask.getTableId());
				table_failure.setEndDate(new Date());
				table_failure.setLastUpdatedBy(users.getUserId());
				table_failure.setLastUpdateDate(new Date());
				table_failure.setRetmessage("创建目标文件异常 ：" + e.getMessage());
				table_failure.setStatus(5);// 5失败
				TableTaskManager.updateTableTask(table_failure);
				Helper.insertTableErrorInf(task, tableTask, "", "", "", 0, "创建目标文件异常:" + e.getMessage());
				return;
			}
			TablePaging tablePaging = (TablePaging) list.get(i);

			Map<String, List<String>> partition = tableTask.getPartition();
			if (ContantsUtils.MASK_WAY_PARTITION.equalsIgnoreCase(tableTask.getMaskWay()) && partition != null) {
				Set<String> keySet = partition.keySet();
				Iterator<String> iterator = keySet.iterator();
				while (iterator.hasNext()) {
					String key = iterator.next();
					List<String> list2 = partition.get(key);
					partitioninfo.append("分区：" + key + "，文件：");
					for (int y = 0; y < list2.size(); y++) {
						String sql = list2.get(y).trim();
						String sql2 = tablePaging.getQuerysql().trim();
						if (sql.equals(sql2)) {
							if ("MSMODEL".equals(dealModel)) {
								partitioninfo.append(
										(tableTask.getTableOwner() + "." + tableTask.getTableName() + "_" + i) + ",");
							} else {
								partitioninfo.append((tableTask.getTableName() + "_" + i) + ",");
							}

						}
					}
				}
			}
			partitioninfo.append("&&&");

			Runnable thread = null;

			if (ContantsUtils.MASK_WAY_LAND_HDFS.equalsIgnoreCase(tableTask.getMaskWay()) ) {
				// export HDFS
				thread = new CirroDataExportHDFSToFileThread(i, pool, task, tableTask, task.getSourceId(),
						tableTask.getTableOwner(), tableTask.getTableName(), task.getTargetId(),
						tableTask.getTargetTableOwner(), tableTask.getTargetTableName(), tablePaging.getQuerysql(),
						tablePaging.getId(), isTaskRun, this.realPath, fileCharset, file, separator,
						whetherCreateColumnName, DBCharset,
						super.getCirroDataColumns(tableTask.getTableId()).split(","));
			} else {
				// 分页
				thread = new CirroDataToFileThread(i, pool, task, tableTask, task.getSourceId(),
						tableTask.getTableOwner(), tableTask.getTableName(), task.getTargetId(),
						tableTask.getTargetTableOwner(), tableTask.getTargetTableName(), tablePaging.getQuerysql(),
						tablePaging.getId(), isTaskRun, this.realPath, fileCharset, file, separator,
						whetherCreateColumnName, DBCharset);

			}

			while (true) {
				if (this.pool.IS_POOL_STOP) {
					logger.info("任务终止，添加线程终止...");
					task_logger.info("任务终止，添加线程终止...");
					break addTask;
				}
				try {
					Thread.sleep(1000);
				} catch (InterruptedException e) {
					e.printStackTrace();
				}
				if (this.pool.taskQueue.size() <= ContantsUtils.QUEUE_SIZE) {
					this.pool.addExecuteTask(thread);
					logger.info("CIRRODATA:" + tableTask.getTableOwner() + "." + tableTask.getTableName() + "库到文件线程" + i
							+ "加入线程池..");
					task_logger.info("CIRRODATA:" + tableTask.getTableOwner() + "." + tableTask.getTableName() + "库到文件线程"
							+ i + "加入线程池..");
					break;
				}
			}

			/*
			 * 生成分区信息 if(partitioninfo != null && partitioninfo.length() > 0 &&
			 * "N".equals(isMergeFile)){
			 * FileUtils.saveFile(path+File.separator+tableTask.getTableName()+".part",
			 * partitioninfo.toString()); }
			 */
		}
	}

	/**
	 * 判断源表是否为空 空则返回false 非空则返回 true
	 * 
	 * @param conn
	 * @param tableName
	 * @return
	 */
	public boolean isNull(Connection conn, String tableName) throws Exception {
		// String isNullTableSql = "select * from (select t.*,rownum rn from "
		// +tableName+" t) where rn = 1";
		// logger.info("旧的"+tableName+"判断源表是否为空SQL==:"+isNullTableSql);
		String isNullTableSql = "select count(*) from " + tableName + " LIMIT 1";
		logger.info("新的" + tableName + "判断源表是否为空SQL==:" + isNullTableSql);
		task_logger.info("新的" + tableName + "判断源表是否为空SQL==:" + isNullTableSql);
		try {
			long count = DBUtils.queryCount(isNullTableSql, conn);
			if (count >= 1) {
				return true;
			}
		} catch (Exception e) {
			e.printStackTrace();
			logger.error("retCode=9064;retMessage=" + tableName + "判断表是否为空异常:", e);
			task_logger.error("retCode=9064;retMessage=" + tableName + "判断表是否为空异常:", e);
			throw new Exception(e);
		}
		return false;
	}

	public SourceTargetDef getSourceTargetDef(String sourceTargetId) throws Exception {
		ConnectionBroker ob = new ConnectionBroker();
		return ob.getSourceTargetDef(sourceTargetId);
	}

}