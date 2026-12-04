package com.db2.mask.db2local;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentLinkedQueue;

import org.apache.log4j.Logger;

import plugin.mask.Db2ToFileThread;
import plugin.util.Constant;

import com.core.mask.DbToDbTask;
import com.core.mask.TableTaskManager;
import com.core.mask.TaskManager;
import com.core.pool.ThreadPool;
import com.core.utils.ContantsUtils;
import com.core.utils.DBUtils;
import com.core.utils.FileUtils;
import com.core.utils.Helper;
import com.core.utils.StringEncrypter;
import com.core.utils.StringUtils;
import com.core.utils.UbLogUtils;
import com.core.utils.StringEncrypter.EncryptionException;
//import com.core.utils.UbLogUtils;
import com.db2.mask.DB2ExportDBThread;
import com.db2.mask.DB2ExportLoadThread;
import com.db2.mask.DB2LocalUpdateThread;
import com.db2.mask.DB2V8LocalUpdateThread;
import com.db2.mask.db2local_expload.DB2XSLocalExportLoadThread;
import com.db2.utils.Db2Helper;
import com.oracle.utils.OracleBroker;
import com.zhhr.controller.data.SourceTargetDefController;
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
import com.zhhr.util.TaskStatusContants;
import com.zhhr.util.UUIDUtil;

public class DB2LocalDBTask extends DbToDbTask {

	private static Logger logger = Logger.getLogger(DB2LocalDBTask.class);

	private Task task = null;
	private ThreadPool maskingPool = null;// 脱敏线程
	private ThreadPool copyTaskPool = null;// 复制到临时表的线程池
	private Users users = null;// 用户信息
	private String realPath = null;
	private TableTask table;// 表任务
	boolean isTaskRun = false; // 任务线程池
	boolean isTableTaskRun = false; // 表任务线程池
	boolean startFlag = false;
	private String version = null;
	private long sourceCount;

	/**
	 * 主任务执行构造函数
	 * 
	 * @param localTaskpool
	 * @param pool
	 * @param task
	 * @param users
	 * @param realPath
	 * @param flag
	 */
	public DB2LocalDBTask(ThreadPool localTaskpool, ThreadPool pool, Task task, Users users, String realPath,
			Boolean flag) {
		this.copyTaskPool = localTaskpool;
		this.maskingPool = pool;
		this.task = task;
		this.isTaskRun = true;
		this.users = users;
		this.realPath = realPath;
		this.startFlag = flag;
	}

	/**
	 * 表任务执行构造函数
	 * 
	 * @param localTaskpool
	 * @param pool
	 * @param task
	 * @param table
	 * @param users
	 * @param realPath
	 */
	public DB2LocalDBTask(ThreadPool localTaskpool, ThreadPool pool, Task task, TableTask table, Users users,
			String realPath,Boolean flag) {
		this.copyTaskPool = localTaskpool;
		this.maskingPool = pool;
		this.task = task;
		this.users = users;
		this.realPath = realPath;
		this.table = table;
		this.isTableTaskRun = true;
		this.startFlag = flag;
	}

	@Override
	public int getThreadRowNum() {
		return 0;
	}

	@SuppressWarnings("rawtypes")
	@Override
	public LinkedList prepareThread(String source_Owner) {
		return null;
	}

	@Override
	public Connection getDbConnection(String sourceTargetId) {
		OracleBroker ob = new OracleBroker();
		Connection conn = ob.getOracleConnById(sourceTargetId);
		return conn;
	}

	/**
	 * 线程
	 */
	@Override
	public void run() {
		Connection sourceConn = null;
		//Helper helper = new Helper();
		

		TaskHis taskHis = null;
		if (isTaskRun) {
			// 更新主任务的状态
			TaskManager.updateTaskStatus(this.task.getId(), 3);// 3=执行中
			TaskManager.updateTaskStartDate(this.task.getId(), new Date());
			TaskManager.updateNullTaskEndDate(this.task.getId());// 结束时间先置空
			taskHis = super.insertMainHis(this.task);// 插入主任务历史记录
		} else if (isTableTaskRun) {
			// TableTaskManager.updateTableTaskStatus(table.getTableId(), 3);
			taskHis = super.insertMainHis(this.task);// 插入主任务历史记录
		}

		// TODO
		try {
			sourceConn = getDbConnection(this.task.getSourceId());
			version = Db2Helper.getDB2Version(sourceConn);
			
			Map nodeMap = getMapNode();	
			SourceTargetDef	sourceTargetDef = DBUtils.getsourceTargeDefById( this.task.getSourceId());
			logger.info(this.task.getTaskName()+" 检查 "+sourceTargetDef.getName()+" 编目 !");
			if(!checkNode(sourceTargetDef,nodeMap)){
				logger.error(this.task.getTaskName()+" 验证 "+sourceTargetDef.getName()+" 编目失败！");
			}
			
			 runTask(sourceConn,taskHis);
			// 4.检查线程池状态(及完成后修改状态)
			super.checkLocalMaskingTaskState(copyTaskPool, maskingPool, isTaskRun, task, isTableTaskRun, table);

			//super.updateHis(this.task, list);// 结束时更新
		} catch (Exception e) {
			e.printStackTrace();
			logger.error("retCode=9053;retMessage=本地脱敏任务执行失败:" + e.getMessage());
		} finally {
			try {

				if (sourceConn != null && !sourceConn.isClosed()) {
					sourceConn.close();
					sourceConn = null;
				}
			} catch (SQLException e) {
				e.printStackTrace();
			}
		}
		// 用户行为日志记录
		UbLogUtils.insertUbLog(users, isTableTaskRun ? table.getTableId() : task.getId(), isTableTaskRun);
		// 释放资源
		this.copyTaskPool.destroyPool();
		this.maskingPool.destroyPool();
	}
	private void runTask( Connection sourceConn,TaskHis taskHis) throws SQLException {


		TableTaskMapper tableTaskMapper = (TableTaskMapper) SpringUtil.getBean("tableTaskMapper");
		String localIP = HttpUtils.getLocalIP();
		SourceTargetDef sourceDef = getsourceTargeDefById(this.task.getSourceId());
		Helper helper = new Helper();
		int table_length = 0;
		TableTask tableTask = null;
		if (isTaskRun) {
			// 执行，首先执行有IP 地址的表任务
			List<TableTask> failtableTasks = null;
			// 重新执行
			if (startFlag) {
				// ip 制默认值
				tableTaskMapper.updateBathIPByTaskId(this.task.getId(), TEMPIPSTATE);
				logger.info(task.getTaskName() + " 任务重新执行！IP 地址制空");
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
			Double cpuusage = Double.valueOf(ParamUtil.getParamValue("CPUUSAGE")==null?"100":ParamUtil.getParamValue("CPUUSAGE"));
			Double memoryusage = Double.valueOf(ParamUtil.getParamValue("MEMORYUSAGE")==null?"100":ParamUtil.getParamValue("MEMORYUSAGE"));

			String taskId = this.task.getId();
			String tableId = this.table == null ? null : this.table.getTableId();
			
			while (true) {
				tableTask = getTableTask(tableTaskMapper, localIP, cpuusage, memoryusage, taskId, tableId, isTaskRun,
						startFlag);
				if (tableTask == null) {
					break;
				}
				boolean label = runTableTask(tableTask, taskHis, sourceConn,sourceDef,helper,table_length++);
				if (label) {
					break;
				}
			}
		} else {
			// 单表执行

			if (TEMPIPSTATE.equals(this.table.getAttribute7()) || this.table.getAttribute7() == null) {
				tableTaskMapper.updateIPByTableId(this.table.getTableId(), localIP);
			}

			runTableTask(this.table, taskHis, sourceConn,sourceDef,helper,table_length);
		}

	
	}
	private boolean runTableTask(TableTask tableTask, TaskHis taskHis, Connection sourceConn, SourceTargetDef sourceDef,
			Helper helper, Integer table_length) throws SQLException {

		boolean label = false;
		
		// table_length++;
		super.insertBranchHis(taskHis, tableTask);// 插入表任务
		if (null == sourceConn || sourceConn.isClosed()) {
			logger.error(table.getTableOwner() + "." + table.getTableName() + "源连接为空!重新获取连接!");
			sourceConn = getDbConnection(this.task.getSourceId());
		}

		// 表数据量是否取自系统表:Y是通过系统表;N通过count(1)取
		String isSysCount = tableTask.getIsSysCount();
		int status = tableTask.getStatus();
		logger.info(">>startFlag==:"+startFlag);
		if(startFlag){//重新执行
			status = 2; //预处理完成
		}
		
		// 临时表名
		String tableTmpName = StringUtils.getTmpTableNameOnly(tableTask.getTableOwner(), tableTask.getTableName(), 100);
		if (status == TaskStatusContants.TABLE_TASK_STATUS_TRUNCATE_SOURCE_SUCCEED // 16 清空源表成功
				|| status == TaskStatusContants.TABLE_TASK_STATUS_MASK_FAILURE) {// 17 脱敏失败
			sourceCount = Db2Helper.getSourceCount(isSysCount, tableTask.getTableOwner(), tableTmpName, sourceConn);
		} else {
			// 源条数
			sourceCount = Db2Helper.getSourceCount(isSysCount, tableTask.getTableOwner(), tableTask.getTableName(),
					sourceConn);
		}

		String table_id = tableTask.getTableId();
		// d.更新表任务状态，开始时间,清空结束时间
		TableTask table_temp = new TableTask();
		table_temp.setTableId(table_id);
		table_temp.setRetmessage(" ");
		table_temp.setSourceCount(sourceCount);
		table_temp.setTargetCount(0L);
		table_temp.setStartDate(new Date());
		table_temp.setStatus(TaskStatusContants.TABLE_TASK_STATUS_WAIT);// 8等待
		TableTaskManager.updateTableTask(table_temp);
		// TableTaskManager.updateNullTableTaskStartDate(table_id);//清空开始时间
		TableTaskManager.updateNullTableTaskEndDate(table_id);// 清空结束时间

		try {
			String mark_str = ParamUtil.getParamValue("ROWNUM_MARK");
			long mark = (null == mark_str ? 0 : Long.parseLong(mark_str));
			if (sourceCount >= mark) {// 进行校验
				boolean compareSpace = Helper.compareSpace(tableTask, task);
				if (!compareSpace) {
					TableTask table_error = new TableTask();
					table_error.setTableId(table_id);
					table_error.setStartDate(new Date());
					table_error.setEndDate(new Date());
					table_error.setStatus(5);// 8等待
					table_error.setRetmessage("表大小超过表空间的剩余容量!");
					TableTaskManager.updateTableTask(table_error);
					label = true;
					return label;
				}
			}
		} catch (Exception e) {
			logger.error("表空间校验失败!继续执行脱敏任务!" + e.getMessage());
		}

		// 获取脱敏方式1.分页2.分区3.分块4.shell工具
		String maskWay = tableTask.getMaskWay();
		if (ContantsUtils.MASK_WAY_SHELL_TOOL.equalsIgnoreCase(maskWay)) { // shell工具
			this.run_export_task(tableTask, null, null, helper);
		}

		// 获取表名
		String tableName = "\"" + tableTask.getTableOwner() + "\".\"" + tableTask.getTableName() + "\"";
		String tableTmp = StringUtils.getTmpTableName(tableTask.getTableOwner(), tableTask.getTableName(), 100);

		if (status == TaskStatusContants.TABLE_TASK_STATUS_DROPTMP_FAILURE) {// 33删除临时表失败

			String dropTableSql = "drop table " + tableTmp;
			try {
				DBUtils.executeSql(dropTableSql, sourceConn);
				logger.info(tableName + "_临时表删除成功!!");
				super.updateTableTaskStatusStartDateEndDate(table_id, "临时表删除成功!", 4);
			} catch (SQLException e) {
				logger.error(tableName + "_临时表删除失败!!");
				Helper.insertTableErrorInf(task, tableTask, tableTmp, "", "", 0, "删除临时表失败 :" + e.getMessage());
			}

			return label;

		}

		boolean isTableNull = false;
		try {
			isTableNull = isNull(sourceConn, tableName);
		} catch (Exception e) {
			e.printStackTrace();
			super.updateTableTaskStatusStartDateEndDate(table_id,
					StringUtils.getRetMessage(tableName + "判断空表异常" + e.getMessage(), 300), status);
			logger.error(tableName + "_判断源表是否为空异常::" + e.getMessage());
			return label;
		}

		if (ContantsUtils.MASK_WAY_DBLOAD.equalsIgnoreCase(maskWay)) { // DB2 exp_load

			// if中为空表
			if (!isTableNull) {
				super.updateTableTaskStatusStartDateEndDate(table_id, "retCode=9064;retMessage=" + tableName + "数据量为空",
						4);
				// 更新表的历史记录
				super.updateTaleHis(tableTask, task);
				// 修改源数据量
				super.updateSourceCount(table_id);
				return label;
			}
			logger.info("============ maskWay=11 进入 export-load 模式===================");
			tableTask.setStatus(status);
			tableTask.setSourceCount(sourceCount);
			this.run_table_task_exp(tableTask, tableName, helper, table_length);
			return label;
		}

		if (status != TaskStatusContants.TABLE_TASK_STATUS_TRUNCATE_SOURCE_SUCCEED) {// 16 清空源表成功

//		boolean isTableNull = isNull(sourceConn,tableName);

			// if中为空表
			if (!isTableNull) {
				super.updateTableTaskStatusStartDateEndDate(table_id, "retCode=9064;retMessage=" + tableName + "数据量为空",
						4);
				// 更新表的历史记录
				super.updateTaleHis(tableTask, task);
				return label;
			}

		}

		if (Constant.isZXYH && "ebank5".equalsIgnoreCase(tableTask.getTableOwner())
				&& "PUB_ERR_CODE_TMP".equalsIgnoreCase(tableTask.getTableName())) {
			maskWay = ContantsUtils.MASK_WAY_DB2UPDATE;
		}

		boolean needTempTable = true; // 是否需要临时表
		if (ContantsUtils.MASK_WAY_BLOCK_LAND.equalsIgnoreCase(maskWay)
				|| ContantsUtils.MASK_WAY_DB2UPDATE.equalsIgnoreCase(maskWay)
				|| ContantsUtils.MASK_WAY_LAND_LOAD.equalsIgnoreCase(maskWay)) {
			needTempTable = false;// (分块落地走的不是临时表方式，所以不需要创建临时表)
		}

		// 移除自增列
		String cols = "";
		try {
			if (!ContantsUtils.MASK_WAY_LAND_LOAD.equals(maskWay)) {
				logger.info(tableTask.getTableOwner() + "." + tableTask.getTableName() + "移除自增列!");
				cols = Db2Helper.removeIncrementColumns("DB2", sourceConn, super.getColumns(tableTask.getTableId()),
						tableTask);
			}
		} catch (Exception e) {
			e.printStackTrace();
			logger.error("retCode=9051;retMessage=[" + tableTask.getTableOwner() + "." + tableTask.getTableName()
					+ "] 移除自增列失败:" + e.getMessage());
			TableTaskManager.updateFinishTableTask(table_id, 5, "移除自增列失败::" + e.getMessage(), users.getUserId());
			TableTask table_error = new TableTask();
			table_error.setTableId(table_id);
			table_error.setStartDate(new Date());
			table_error.setEndDate(new Date());
			table_error.setStatus(TaskStatusContants.TABLE_TASK_STATUS_FAILURE);// 5失败
			table_error.setRetmessage("移除自增列失败!::" + e.getMessage());
			TableTaskManager.updateTableTask(table_error);
			// 更新表的历史记录
			super.updateTaleHis(tableTask, task);
			Helper.insertTableErrorInf(task, tableTask, "", "", "", 0, "移除自增列失败 :" + e.getMessage());
			label = true;
			return label;
		}

		List<String> split_sql_list = null;
		try {
			if (ContantsUtils.MASK_WAY_PAGING.equalsIgnoreCase(maskWay)) { // 分页
				split_sql_list = Db2Helper.getPagingTableSQL(isSysCount, tableTask.getTableOwner(),
						tableTask.getTableName(), cols, tableTask.getSplitNumber(), sourceConn, sourceCount);
			} else if (ContantsUtils.MASK_WAY_PARTITION.equalsIgnoreCase(maskWay)) { // 分区
				split_sql_list = Db2Helper.getPartitionsTablePagingSQL(isSysCount, tableTask.getTableOwner(),
						tableTask.getTableName(), cols, tableTask.getSplitNumber(), sourceConn, tableTask);
			} else if (ContantsUtils.MASK_WAY_BLOCK.equalsIgnoreCase(maskWay)) { // 分块
				split_sql_list = Db2Helper.getBlockPagingSQL(isSysCount, tableTask.getTableOwner(),
						tableTask.getTableName(), cols, tableTask.getSplitNumber(), sourceConn, sourceCount);
			} else if (ContantsUtils.MASK_WAY_BLOCK_LAND.equalsIgnoreCase(maskWay)) { // 分块_落地
				split_sql_list = Db2Helper.getBlockPagingSQL(isSysCount, tableTask.getTableOwner(),
						tableTask.getTableName(), super.getColumns(tableTask.getTableId()), tableTask.getSplitNumber(),
						sourceConn, sourceCount);
			} else if (ContantsUtils.MASK_WAY_DB2UPDATE.equalsIgnoreCase(maskWay)) { // UPDATE方式
				if (version.contains("v8")) {
					split_sql_list = Db2Helper.getPagingTableSQL(isSysCount, tableTask.getTableOwner(),
							tableTask.getTableName(), cols, tableTask.getSplitNumber(), sourceConn, sourceCount);
				} else {
					split_sql_list = Db2Helper.getBlockPagingSQL(isSysCount, tableTask.getTableOwner(),
							tableTask.getTableName(), cols, tableTask.getSplitNumber(), sourceConn, sourceCount);
				}
			} else if (ContantsUtils.MASK_WAY_LAND_LOAD.equalsIgnoreCase(maskWay)) { // 分块落地成文件，通过脚本load回库
//			if(tabCount <= 0){
//				
//				String countSql = "SELECT count(1) FROM \""+tableTask.getTableOwner()+"\".\""+tableTask.getTableName()+"\"";
//				tabCount = DBUtils.queryCount(countSql, sourceConn);
//			}
				if (sourceCount < 1000 * 10000) {// 表记录数小于1000万，采用 update
					maskWay = ContantsUtils.MASK_WAY_DB2UPDATE;

					if (version != null && version.contains("v8")) {
						split_sql_list = Db2Helper.getPagingTableSQL(isSysCount, tableTask.getTableOwner(),
								tableTask.getTableName(), cols, tableTask.getSplitNumber(), sourceConn, sourceCount);
					} else {
						split_sql_list = Db2Helper.getBlockPagingSQL(isSysCount, tableTask.getTableOwner(),
								tableTask.getTableName(), cols, tableTask.getSplitNumber(), sourceConn, sourceCount);
					}

				} else {

					// plugin.util.Helper.getBlockPagingSQL
					split_sql_list = plugin.util.Helper.getBlockPagingSQL(isSysCount, tableTask.getTableOwner(),
							tableTask.getTableName(), super.getColumns(tableTask.getTableId()),
							tableTask.getSplitNumber(), sourceConn, sourceCount);
				}
			}
		} catch (SQLException e) {
			e.printStackTrace();
			logger.error("retCode=9052;retMessage=[" + tableTask.getTableOwner() + "." + tableTask.getTableName()
					+ "] 获取线程分割SQL失败:" + e.getMessage());
			TableTask table_failure = new TableTask();
			table_failure.setTableId(tableTask.getTableId());
			table_failure.setEndDate(new Date());
			table_failure.setLastUpdatedBy(users.getUserId());
			table_failure.setLastUpdateDate(new Date());
			table_failure.setRetmessage("获取线程分割sql失败：" + e.getMessage());
			table_failure.setStatus(TaskStatusContants.TABLE_TASK_STATUS_FAILURE);// 5失败
			TableTaskManager.updateTableTask(table_failure);
			// 更新表的历史记录
			super.updateTaleHis(tableTask, task);
			Helper.insertTableErrorInf(task, tableTask, "", "", "", 0, "获取线程分割sql失败 :" + e.getMessage());
			return label;
		}

		// 删除分页线程记录
		super.deleteTablePagingByTableId(tableTask.getTableId());

		// 分页sql插入分页表
		TablePagingMapper tpm = (TablePagingMapper) SpringUtil.getBean("tablePagingMapper");
		if (null == split_sql_list) {
			logger.error(tableTask.getTableOwner() + "." + tableTask.getTableName() + "线程分割sql为空");
			return label;
		}

		for (int i = 0; i < split_sql_list.size(); i++) {
			if (copyTaskPool.IS_POOL_STOP && maskingPool.IS_POOL_STOP) {
				label = true;
				return label;
			}
			// 获取脱敏的分页sql
			String mask_split_sql = split_sql_list.get(i).replace(tableName, tableTmp);
			
			//logger.info(">>mask_split_sql=:"+mask_split_sql);

			if (needTempTable) {
				// 插入复制到临时表的分页语句
				TablePaging copy_tablePaging = new TablePaging();
				copy_tablePaging.setId(UUIDUtil.getUUID());
				copy_tablePaging.setSeq(i + 1);
				copy_tablePaging.setTableId(tableTask.getTableId());
				copy_tablePaging.setTaskId(task.getId());
				copy_tablePaging.setPagingType(1);// 1=复制到分页表sql
				copy_tablePaging.setQuerysql(split_sql_list.get(i));
				copy_tablePaging.setCreatedBy(this.users.getUserId());
				copy_tablePaging.setStatus(0);// 默认设置状态：1执行中；2成功；3失败；
				copy_tablePaging.setCreationDate(new Date());
				copy_tablePaging.setLastUpdateDate(new Date());
				tpm.insert(copy_tablePaging);
			} else {
				mask_split_sql = split_sql_list.get(i);
			}

			if (ContantsUtils.MASK_WAY_DB2UPDATE.equalsIgnoreCase(maskWay)
					|| ContantsUtils.MASK_WAY_LAND_LOAD.equalsIgnoreCase(maskWay)) { // UPDATE方式
				// 插入本地脱敏的分页语句
				TablePaging mask_tablePaging = new TablePaging();
				mask_tablePaging.setId(UUIDUtil.getUUID());
				mask_tablePaging.setSeq(i + 1);
				mask_tablePaging.setTableId(tableTask.getTableId());
				mask_tablePaging.setTaskId(task.getId());
				mask_tablePaging.setPagingType(2);// 2=脱敏sql
				mask_tablePaging.setQuerysql(mask_split_sql);
				mask_tablePaging.setCreatedBy(this.users.getUserId());
				mask_tablePaging.setStatus(0);// 默认设置状态：1执行中；2成功；3失败；
				mask_tablePaging.setCreationDate(new Date());
				mask_tablePaging.setLastUpdateDate(new Date());
				tpm.insert(mask_tablePaging);
			}
		}

		// 重新执行删除临时表
		if (startFlag || status == TaskStatusContants.TABLE_TASK_STATUS_CREATE_TMP_FAILURE) {// 11 创建临时表失败
			String dropTableSql = "drop table " + tableTmp;
			try {
				DBUtils.executeSql(dropTableSql, sourceConn);
				logger.info("retCode=9066;retMessage=重新执行，删除临时表成功");
			} catch (Exception e) {
				logger.error("retCode=9065;retMessage=重新执行，删除临时表失败:" + e.getMessage());
				Helper.insertTableErrorInf(task, tableTask, tableTmp, "", "", 0, "删除临时表失败 :" + e.getMessage());
			}
		}

		if (startFlag || status == TaskStatusContants.TABLE_TASK_STATUS_PRE_COMPLETE || // 2 预处理完成
				status == TaskStatusContants.TABLE_TASK_STATUS_SUCCEED || // 4 成功
				status == TaskStatusContants.TABLE_TASK_STATUS_FAILURE || // 5 失败
				status == TaskStatusContants.TABLE_TASK_STATUS_CREATE_TMP_FAILURE) {// 11 创建临时表失败
			// 创建临时表>复制数据>清除源表数据>开启脱敏线程
			try {
				if (needTempTable) {// 是否需要临时表
					String tableSql = tableTask.getCreateTableSql();
					logger.info("创建临时表sql=:" + tableSql);
					String[] tableSqls = tableSql.split(";");
					for (String tableSql1 : tableSqls) {
						DBUtils.executeSql(tableSql1, sourceConn);
					}
					logger.info("retCode=9054;retMessage=创建临时表成功");
					super.updateTableTaskStatusByTableID(tableTask.getTableId(), "retCode=9054;retMessage=创建临时表成功",
							TaskStatusContants.TABLE_TASK_STATUS_CREATE_TMP_SUCCEED);
					tableTask.setRetmessage("retCode=9054;retMessage=创建临时表成功");
					tableTask.setStatus(TaskStatusContants.TABLE_TASK_STATUS_CREATE_TMP_SUCCEED);
				}
			} catch (Exception e) {
				e.printStackTrace();
				logger.error("retCode=9055;retMessage=创建临时表失败:" + e.getMessage());
				super.updateTableTaskStatus(tableTask.getTableId(), "retCode=9055;retMessage=创建临时表失败:" + e.getMessage(),
						TaskStatusContants.TABLE_TASK_STATUS_CREATE_TMP_FAILURE);
				// 更新表的历史记录
				super.updateTaleHis(tableTask, task);
				Helper.insertTableErrorInf(task, tableTask, tableTmp, "", "", 0, "创建临时表失败 :" + e.getMessage());
				return label;
			}
		}
		// 执行主体
		if (ContantsUtils.MASK_WAY_BLOCK_LAND.equalsIgnoreCase(maskWay)) {
			this.run_table_task_land(tableTask, tableTmp, tableName, helper);
		} else if (ContantsUtils.MASK_WAY_DB2UPDATE.equalsIgnoreCase(maskWay)) {
			this.run_table_task_update(tableTask, tableTmp, tableName, helper, cols);
		} else if (ContantsUtils.MASK_WAY_LAND_LOAD.equalsIgnoreCase(maskWay)) {
			this.run_table_task_land_load(tableTask);
		} else {
			this.run_table_task(tableTask, tableTmp, tableName, helper, cols, sourceDef);
		}
		return label;

	}

	/**
	 * 判断源表是否为空 空则返回false 非空则返回 true
	 * 
	 * @param conn
	 * @param tableName
	 * @return
	 */
	public boolean isNull(Connection conn, String tableName) throws Exception {
		boolean isNull = false;
		String isNullTableSql = "select count(*) from " + "(select * from " + tableName
				+ " where 1 = 1 FETCH FIRST 1 ROW only)";
		try {
			long count = DBUtils.queryCount(isNullTableSql, conn);
			if (count >= 1) {
				isNull = true;
			}
		} catch (Exception e) {
			e.printStackTrace();
			logger.error("retCode=9064;retMessage=" + tableName + "判断表是否为空异常:" + e.getMessage());
			throw new Exception(e);
		}
		return isNull;
	}

	/**
	 * 执行主体
	 * 
	 * @param tableTask 表任务
	 * @param tableTmp  临时表名
	 * @param tableName 原表名
	 * @param helper
	 * @param cols
	 */
	private void run_table_task(TableTask tableTask, String tableTmp, String tableName, Helper helper, String cols,
			SourceTargetDef sourceDef) {
		TablePagingMapper tpm = (TablePagingMapper) SpringUtil.getBean("tablePagingMapper");
		List<TablePaging> list = tpm.getTablePagingListByTableIdAndPagingType(tableTask.getTableId(), 1);
		addTask: for (int i = 0; i < list.size(); i++) {
			TablePaging tablePaging = list.get(i);
			// 分页方式向临时表复制数据线程
			DB2LocalCopyThread InsertTmpThread = new DB2LocalCopyThread(task, maskingPool, tableTmp,
					tablePaging.getQuerysql(), tableTask, tablePaging.getId(), this.users, tableName, helper, realPath,
					i, cols, sourceCount, sourceDef, copyTaskPool);

			while (true) {
				if (copyTaskPool.IS_POOL_STOP && maskingPool.IS_POOL_STOP) {
					logger.info("任务终止，添加线程终止...");
					break addTask;
				}
				try {
					Thread.sleep(1000);
				} catch (InterruptedException e) {
					e.printStackTrace();
				}
				if (this.maskingPool.taskQueue.size() <= this.maskingPool.getMAX_POOL_SIZE()
						&& this.copyTaskPool.taskQueue.size() <= this.copyTaskPool.getMAX_POOL_SIZE()) {
					this.copyTaskPool.addExecuteTask(InsertTmpThread);
					logger.info("DB2:" + tableTask.getTableOwner() + "." + tableTask.getTableName() + "复制线程" + i
							+ "加入线程池..");
					break;
				}

			}
		}
	}

	/**
	 * UPDATE方式脱敏
	 */
	private void run_table_task_update(TableTask tableTask, String tableTmp, String tableName, Helper helper,
			String cols) {
		TablePagingMapper tpm = (TablePagingMapper) SpringUtil.getBean("tablePagingMapper");
		List<TablePaging> list = tpm.getTablePagingListByTableIdAndPagingType(tableTask.getTableId(), 2);
		addTask: for (int i = 0; i < list.size(); i++) {
			TablePaging tablePaging = list.get(i);
			// 分页方式update
			if (version.contains("v8")) {
				// 分页方式update
				DB2V8LocalUpdateThread v8updateThread = new DB2V8LocalUpdateThread(task, tableName, tableTask,
						tablePaging.getQuerysql(), tablePaging.getId(), realPath, tableTmp, i);
				while (true) {
					if (copyTaskPool.IS_POOL_STOP && maskingPool.IS_POOL_STOP) {
						logger.info("任务终止，添加线程终止...");
						break addTask;
					}
					try {
						Thread.sleep(1000);
					} catch (InterruptedException e) {
						e.printStackTrace();
					}
					if (this.maskingPool.taskQueue.size() <= ContantsUtils.QUEUE_SIZE) {
						this.maskingPool.addExecuteTask(v8updateThread);
						logger.info("DB2:" + tableTask.getTableOwner() + "." + tableTask.getTableName() + "复制线程" + i
								+ "加入线程池..");
						break;
					}

				}
			} else {
				// 分页方式update
				DB2LocalUpdateThread updateThread = new DB2LocalUpdateThread(task, tableName, tableTask,
						tablePaging.getQuerysql(), tablePaging.getId(), realPath, tableTmp, i, copyTaskPool,
						maskingPool);
				while (true) {
					if (copyTaskPool.IS_POOL_STOP && maskingPool.IS_POOL_STOP) {
						logger.info("任务终止，添加线程终止...");
						break addTask;
					}
					try {
						Thread.sleep(1000);
					} catch (InterruptedException e) {
						e.printStackTrace();
					}
					if (this.maskingPool.taskQueue.size() <= ContantsUtils.QUEUE_SIZE) {
						this.maskingPool.addExecuteTask(updateThread);
						logger.info("DB2:" + tableTask.getTableOwner() + "." + tableTask.getTableName() + "复制线程" + i
								+ "加入线程池..");
						break;
					}

				}
			}
		}
	}

	/**
	 * 分块落地
	 * 
	 * @param tableTask 表任务
	 * @param tableTmp  临时表名
	 * @param tableName 原表名
	 * @param helper
	 */
	private void run_table_task_land(TableTask tableTask, String tableTmp, String tableName, Helper helper) {
//		TablePagingMapper tpm = (TablePagingMapper) SpringUtil.getBean("tablePagingMapper");
//	    List<TablePaging> list = tpm.getTablePagingListByTableIdAndPagingType(tableTask.getTableId(),2);
//	    addTask:for (int i = 0; i < list.size(); i++) {
//				TablePaging tablePaging =list.get(i);
//				System.out.println(i+":"+tablePaging.getQuerysql());
//				// 分页方式向临时表复制数据线程
////				DB2LocalLandThread landThread = new DB2LocalLandThread(task,
////						maskingPool,tableTmp, tablePaging.getQuerysql(),tableTask,tablePaging.getId()
////						,this.users,tableName,helper,realPath,i);
////				
//				Db2ToFileThread thread = new Db2ToFileThread(i,maskingPool,
//						task.getSourceId(),tableTask.getTableOwner(),tableTask.getTableName(),
//						"/home/temp",tableTask.getTargetTableOwner(),tableTask.getTargetTableName(),
//						tablePaging.getQuerysql());
//				//节约内存 进行排队限制
//				while(true){
//					if(copyTaskPool.IS_POOL_STOP && maskingPool.IS_POOL_STOP){
//						logger.info("任务终止，添加线程终止...");
//						break addTask;
//					}
//					try {
//						Thread.sleep(1000);
//					} catch (InterruptedException e) {
//						e.printStackTrace();
//					}
//					if(this.copyTaskPool.taskQueue.size()<=ContantsUtils.QUEUE_SIZE){
//						this.copyTaskPool.addExecuteTask(thread);
//						logger.info("DB2:"+tableTask.getTableOwner()+"."+ tableTask.getTableName()+"复制线程"+i+"加入线程池..");
//						break;
//					}
//
//					
//				}
//				
//				logger.info("线程"+i+"进入队列:");
//
//		}
	}

	/**
	 * 分块落地(中信库到文件)
	 * 
	 * @param tableTask 表任务
	 * @param tableTmp  临时表名
	 * @param tableName 原表名
	 * @param helper
	 */
	private void run_table_task_land_load(TableTask tableTask) {

		TablePagingMapper tpm = (TablePagingMapper) SpringUtil.getBean("tablePagingMapper");
		List<TablePaging> list = tpm.getTablePagingListByTableIdAndPagingType(tableTask.getTableId(), 2);
		// 查询数据库字符集
//		SourceTargetDefMapper source = (SourceTargetDefMapper) SpringUtil.getBean("sourceTargetDefMapper");
		// SourceTargetDef t = source.selectByPrimaryKey(this.task.getTargetId());
		String fileSeparator = FileUtils.getFileSeparator("0x30");// ",";
		String fileCharset = "GBK";
		String header = "";
		// 无头文件有列名
		boolean whetherCreateColumnName = false;
//		if("N".equalsIgnoreCase(header)){
//			whetherCreateColumnName =true;
//		}else{
////			super.writeHeaderFileRw(t,tableTask);
//		}
		String targetUrl = ParamUtil.getParamValue("DB2_FILE_LOAD_URL");// "D://usr//tmp//";
		addTask: for (int i = 0; i < list.size(); i++) {
			File file = null;
			try {
				file = createPathAndFile(tableTask, i + 100, targetUrl);
			} catch (Exception e) {
				TableTask table_failure = new TableTask();
				table_failure.setTableId(tableTask.getTableId());
				table_failure.setEndDate(new Date());
				table_failure.setLastUpdatedBy(users.getUserId());
				table_failure.setLastUpdateDate(new Date());
				table_failure.setRetmessage("创建目标文件异常 ：" + e.getMessage());
				table_failure.setStatus(5);// 5失败
				TableTaskManager.updateTableTask(table_failure);
				return;
			}
			TablePaging tablePaging = (TablePaging) list.get(i);
			Db2ToFileThread thread = new Db2ToFileThread(i, copyTaskPool, task, tableTask, task.getSourceId(),
					tableTask.getTableOwner(), tableTask.getTableName(), task.getTargetId(), targetUrl,
					tableTask.getTargetTableName(), tablePaging.getQuerysql(), tablePaging.getId(), isTaskRun,
					this.realPath, fileCharset, file, fileSeparator, whetherCreateColumnName);

			while (true) {

				if (copyTaskPool.IS_POOL_STOP && maskingPool.IS_POOL_STOP) {
					logger.info("任务终止，添加线程终止...");
					break addTask;
				}
				try {
					Thread.sleep(1000);
				} catch (InterruptedException e) {
					e.printStackTrace();
				}
				if (this.copyTaskPool.taskQueue.size() <= ContantsUtils.QUEUE_SIZE) {
					this.copyTaskPool.addExecuteTask(thread);
					logger.info("DB2:" + tableTask.getTableOwner() + "." + tableTask.getTableName() + "复制线程" + i
							+ "加入线程池..");
					break;
				}

			}

		}

	}

	public File createPathAndFile(TableTask tableTask, int orderNumber, String targetUrl) throws Exception {
		String maskFilePath = targetUrl + tableTask.getTableOwner() + File.separator + tableTask.getTableName();
		String maskFileName = tableTask.getTargetTableName();// 文件名称

		String suffix = ".del";

		File dirFile = new File(maskFilePath);
		File file = null;
		if (null != suffix) {
			if (maskFileName.contains(".")) {
				maskFileName = maskFileName.substring(0, maskFileName.lastIndexOf("."));
				file = new File(maskFilePath + File.separator + maskFileName + "-_-" + orderNumber + suffix);
			} else {
				file = new File(maskFilePath + File.separator + maskFileName + "-_-" + orderNumber + suffix);
			}

		} else {
			file = new File(maskFilePath + File.separator + maskFileName + "-_-" + orderNumber);
		}
		boolean isDirExists = dirFile.exists();
		if (isDirExists) {
			dirFile.delete();
		}
		if (!dirFile.isDirectory()) {
			dirFile.mkdirs();
		}
		boolean isExists = file.exists();
		if (isExists) {// 文件存在,删除
			file.delete();
		}
		file.createNewFile();// 创建文件
		return file;
	}

	/**
	 * @param tableTask 表任务
	 * @param tableTmp  临时表名
	 * @param tableName 原表名
	 * @param helper
	 */
	private void run_export_task(TableTask tableTask, String tableTmp, String tableName, Helper helper) {
		TablePagingMapper tpm = (TablePagingMapper) SpringUtil.getBean("tablePagingMapper");
		List<TablePaging> list = tpm.getTablePagingListByTableIdAndPagingType(tableTask.getTableId(), 1);
		addTask: for (int i = 0; i < list.size(); i++) {
			TablePaging tablePaging = list.get(i);
			// 分页方式向临时表复制数据线程
			DB2ExportDBThread InsertTmpThread = new DB2ExportDBThread(maskingPool, tableTmp, tablePaging.getQuerysql(),
					tableTask, tablePaging.getId(), this.users, tableName, helper, realPath, i);
			logger.debug("进入队列:::" + i);
			while (true) {
				if (copyTaskPool.IS_POOL_STOP && maskingPool.IS_POOL_STOP) {
					logger.info("任务终止，添加线程终止...");
					break addTask;
				}
				try {
					Thread.sleep(1000);
				} catch (InterruptedException e) {
					e.printStackTrace();
				}
				if (this.maskingPool.taskQueue.size() <= ContantsUtils.QUEUE_SIZE) {
					this.copyTaskPool.addExecuteTask(InsertTmpThread);
					logger.info("DB2:" + tableTask.getTableOwner() + "." + tableTask.getTableName() + "复制线程" + i
							+ "加入线程池..");
					break;
				}

			}
		}
	}

	/**
	 * EXPORT方式脱敏
	 */
	private void run_table_task_exp(TableTask tableTask, String tableName, Helper helper, int table_length) {

		String cols = super.getColumns(tableTask.getTableId());
		// 分页方式update

		String xiaoshan = ParamUtil.getParamValue("XIAOSHAN");// 萧山

		if (null != xiaoshan && xiaoshan.equals("Y")) {
			DB2XSLocalExportLoadThread expThread = new DB2XSLocalExportLoadThread(task, tableName, tableTask, cols,
					realPath, this.maskingPool);
			this.copyTaskPool.addExecuteTask(expThread);
		} else {
			// DB2ExportLoadThread expThread = new DB2ExportLoadThread(task,tableName,
			// tableTask,cols,realPath,this.maskingPool);
			DB2ExportLoadThread expThread = new DB2ExportLoadThread(task, tableName, tableTask, cols, realPath,
					table_length);
			this.copyTaskPool.addExecuteTask(expThread);
		}

		logger.info("DB2:" + tableTask.getTableOwner() + "." + tableTask.getTableName() + "EXPORT线程,加入线程池..");
	}
	private StringBuffer getNode() {
		String sourceId = this.task.getSourceId();
		SourceTargetDef sourceTargetDef = DBUtils.getsourceTargeDefById(sourceId);
		String user = "db2inst1";
		String pwd = "123456";
		user = sourceTargetDef.getDatabaseUser();
		String database = sourceTargetDef.getDatabaseName();
		String srcPasswd = "";
		StringEncrypter encrDecr = null;
		try {
			 encrDecr = new StringEncrypter("DESede");
			 srcPasswd = sourceTargetDef.getDatabasePassword();
			 pwd = encrDecr.decrypt(srcPasswd);
		} catch (EncryptionException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
		
		String fileUrl = getExportFileUrl();
		fileUrl = fileUrl + "/"+database +"/" + sourceTargetDef.getSourceTargetId() +"/";
		File dirFile=new File(fileUrl);
		if(!dirFile.isDirectory()){
			dirFile.mkdirs();
		}
		
		String codepage = "codepage=1208";
		if("GBK".equalsIgnoreCase(sourceTargetDef.getFileCharset())){
			codepage = "codepage=1386";
		}
		System.out.println("=====exp====codepage=========" + codepage);
		
		String strLineSp = " \n";
		StringBuffer sb = new StringBuffer();
		sb.append("#!/bin/sh").append(strLineSp);
		
		String db2_environment_path =  ParamUtil.getParamValue("db2_client_name");
			
		sb.append("source "+db2_environment_path).append(strLineSp);
		
		sb.append("db2 connect to "+database+" user "+user+" using  '"+pwd+"'").append(strLineSp);
		sb.append("db2 list node directory").append(strLineSp);
		sb.append("db2 \"connect reset \"").append(strLineSp);
		
		return sb;
	}
	private Map getMapNode() {
		StringBuffer loadShell = getNode();
		logger.info("========loadShell=====" + loadShell);
		String fi = getShellUrl() + this.task.getId() +"_list_node.sh" ;
		logger.info("========loadShell file name=====" + fi);
		writeFile(loadShell, fi);
		
		String[] str=new String[]{"sh "+fi+" 1" };
	     
	   	logger.info( "执行load命令:"+str[0]);
	   	
	   	List<String> result = list_exec(str);
	   	
	   	if(null == result){
	   		return null;
	   	}else{
	   		
	   		Map map = Db2Helper.getNodeMapList(result); 
	   		
	   	//	System.out.println("map=:"+map);
	   		
	   		return map; 
	   		
	   	}
	     
	}
	 /**
	    * 执行分割任务
	    * @param args
	    */
public static List<String> list_exec(String args[]) {  

		 //  System.out.println("in exec()");
			String execStr = "";
			if(args.length>=1){
				execStr = args[0];
			}else{
				System.out.println("参数为空!!!!");
				return null;
			}
			
		       Process process = null;  
		       List<String> processList = new ArrayList<String>(); 
		       BufferedReader input = null;
		       try {  
		           process = Runtime.getRuntime().exec(execStr);  
		           input = new BufferedReader(new InputStreamReader(process.getInputStream()));  
		           String line = "";  
		           while ((line = input.readLine()) != null) {  
		               processList.add(line);  
		           }  
		           
		           return processList;
		          
		       } catch (IOException e) {  
		           e.printStackTrace();  
		           return null;
		       }finally{
		    	   try {
					input.close();
				} catch (IOException e) {
					// TODO Auto-generated catch block
					e.printStackTrace();
				}  
		       }  
	   }  	
	
	/**
	 * 检查编目
	 * @param nodeName
	 * @param nodeMap
	 * @return
	 */
	public  boolean checkNode(SourceTargetDef sourceTargetDef,Map nodeMap){
		String nodeName = sourceTargetDef.getAttribute1();
		if(null == nodeName || nodeName.trim().equals("")){
			logger.error("该源的编目名["+nodeName+"]不存在！请重新编辑该源！"+sourceTargetDef.getName());
			return false;
		}
		Map sourceNodeMap = (Map) nodeMap.get(nodeName);
		if(null == sourceNodeMap ){
				logger.info("该源的编目["+nodeName+"]未创建，现在去创建_"+sourceTargetDef.getName());
			
			SourceTargetDefController SourceTargetDefController = new  SourceTargetDefController();	
			
			sourceTargetDef.setAttribute2(getShellUrl());
			SourceTargetDefController.createCatalog(sourceTargetDef);
			
			nodeMap = getMapNode();	
			sourceNodeMap = (Map) nodeMap.get(nodeName);
			if(null == sourceNodeMap ){
				logger.error("该源"+sourceTargetDef.getName()+"的编目["+nodeName+"]创建失败");
				return false;
			}else{

   				String hoseName = (null == sourceNodeMap.get("hoseName")?null:(String)sourceNodeMap.get("hoseName"));
   				String port = (null == sourceNodeMap.get("port") ? null :(String)sourceNodeMap.get("port")); 
   				
				if(null != hoseName && hoseName.trim().equals(sourceTargetDef.getIpAddress().trim())){

					if(null != port && port.trim().equals(sourceTargetDef.getPortNumber().toString())){
						logger.info("编目_"+nodeName+"验证成功！");
						return true;
					}else{
						logger.error("编目_"+nodeName+"的端口验证失败！");
						return false;
					}
				}else{
					logger.error("编目_"+nodeName+"的IP验证失败！");
					return false;
				}
			
			}
		}else{
			
				String hoseName = (null == sourceNodeMap.get("hoseName")?null:(String)sourceNodeMap.get("hoseName"));
				String port = (null == sourceNodeMap.get("port") ? null :(String)sourceNodeMap.get("port")); 
				
			if(null != hoseName && hoseName.trim().equals(sourceTargetDef.getIpAddress().trim())){

				if(null != port && port.trim().equals(sourceTargetDef.getPortNumber().toString())){
					logger.info("编目_"+nodeName+"验证成功！");
					return true;
				}else{
					logger.error("编目_"+nodeName+"端口验证失败！");
					
					SourceTargetDefController SourceTargetDefController = new  SourceTargetDefController();	
					
					sourceTargetDef.setAttribute2(getShellUrl());
					SourceTargetDefController.createCatalog(sourceTargetDef);
					
					return false;
				}
			}else{
				
				
				logger.error("编目_"+nodeName+"的IP验证失败！");
				SourceTargetDefController SourceTargetDefController = new  SourceTargetDefController();	
				
				sourceTargetDef.setAttribute2(getShellUrl());
				SourceTargetDefController.createCatalog(sourceTargetDef);
				return false;
			}
			
		}
		
	}
	/**
	 * 导出文件所在路径
	 */
	private String getExportFileUrl(){
		String url = ParamUtil.paramMap.get("LOG_FILE_PATH");
		if(url==null)
			url = "/usr/tmp/";
		url = url + "/expdbfile/";
		File dirFile=new File(url);
		if(!dirFile.isDirectory()){
			dirFile.mkdirs();
		}
		return url;
	}

	
	/**
	 * shell脚本生成路径
	 */
	private String getShellUrl(){
		String url = this.realPath + "/zxshell/";
		File dirFile=new File(url);
		if(!dirFile.isDirectory()){
			dirFile.mkdirs();
		}
		return url ;
	}
	
	private void writeFile(StringBuffer fileSb,String fileName){
		try {
			OutputStream os = new FileOutputStream(new File(fileName));
			os.write(fileSb.toString().getBytes());
			os.flush();
			os.close();
		} catch (FileNotFoundException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		} catch (IOException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
	}
}