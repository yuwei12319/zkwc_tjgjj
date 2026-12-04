package com.db2.mask;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Date;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedQueue;

import org.apache.log4j.Logger;

import com.core.mask.DbToDbTask;
import com.core.mask.TableTaskManager;
import com.core.mask.TaskManager;
import com.core.pool.ThreadPool;
import com.core.utils.ContantsUtils;
import com.core.utils.Helper;
import com.core.utils.DBUtils;
import com.core.utils.StringUtils;
import com.core.utils.UbLogUtils;
import com.db2.utils.Db2Broker;
import com.db2.utils.Db2Helper;
import com.zhhr.dao.BaseInfoMapper;
import com.zhhr.dao.MsTableTaskMapper;
import com.zhhr.dao.TablePagingMapper;
import com.zhhr.dao.TableTaskMapper;
import com.zhhr.entity.MsTableTask;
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

public class Db2ToDb2Task extends DbToDbTask {

	Logger logger = Logger.getLogger(Db2ToDb2Task.class);

	Task task = null;
	TableTask tableTask = null;
	ThreadPool pool = null;
	Users users = null;

	boolean isTaskRun = false; // 任务线程池
	boolean isTableTaskRun = false; // 表任务线程池
	String realPath = null;

	boolean startFlag = false;

	// 获取MS脱敏方式参数
	private static String dealModel = ParamUtil.paramMap.get("SYSTEM_DEAL_MODEL");// 脱敏模式--脱敏
	BaseInfoMapper baseInfoMapper = (BaseInfoMapper) SpringUtil.getBean("baseInfoMapper");
	MsTableTaskMapper msTableTaskMapper = (MsTableTaskMapper) SpringUtil.getBean("msTableTaskMapper");

	public Db2ToDb2Task(ThreadPool pool, Task task, Users users, String realPath, Boolean flag) {
		this.pool = pool;
		this.task = task;
		this.users = users;
		this.isTaskRun = true;
		this.realPath = realPath;
		this.startFlag = flag;
	}

	public Db2ToDb2Task(ThreadPool pool, Task task, TableTask tableTask, Users users, String realPath) {
		this.pool = pool;
		this.task = task;
		this.tableTask = tableTask;
		this.users = users;
		this.isTableTaskRun = true;
		this.realPath = realPath;

	}

	public int getThreadRowNum() {
		int threadRowNum = 500000;
		return threadRowNum;
	}

	@Override
	public Connection getDbConnection(String sourceTargetId) {
		Db2Broker ob = new Db2Broker();
		Connection conn = ob.getDb2ConnById(sourceTargetId);
		return conn;
	}

	@SuppressWarnings("unchecked")
	public LinkedList prepareThread(String source_Owner) {

		return null;
	}

	/**
	 * 创建目标表
	 * 
	 * @param targetConn
	 * @param tableTask
	 * @throws SQLException
	 */
	public void createTargetTableByPara(Connection targetConn, TableTask tableTask) throws SQLException {

		Statement st_target_create = targetConn.createStatement();
		String check_target_table = "SELECT count(*) NUM FROM  SYSCAT.TABLES WHERE TABSCHEMA='"
				+ tableTask.getTargetTableOwner() + "' and TABNAME='" + tableTask.getTargetTableName() + "'";

		ResultSet rs_check = st_target_create.executeQuery(check_target_table);
		String sql_create = tableTask.getCreateTableSql();

		if (null != rs_check && rs_check.next() && (rs_check.getInt("NUM") > 0)) {
			// 有目标表的情况下
			if ("Y".equalsIgnoreCase(tableTask.getRebuildTarget())) {

				if ((null == sql_create || "".equals(sql_create.trim()))) {
					logger.error(tableTask.getTableOwner() + "." + tableTask.getTableName() + "建表语句为空!!");

					TableTask table_temp = new TableTask();
					table_temp.setTableId(tableTask.getTableId());
					table_temp.setStartDate(new Date());
					table_temp.setEndDate(new Date());
					table_temp.setStatus(5);// 8等待
					table_temp.setRetmessage("创建目标表异常::建表语句为空!");
					TableTaskManager.updateTableTask(table_temp);
					return;
				}

				// 重建目标表:N不重建;Y重建',
				// 当目标数据库有目标表清空下，先drop目标表
				String drop_sql = "drop table \"" + tableTask.getTargetTableOwner() + "\".\""
						+ tableTask.getTargetTableName() + "\"";
				st_target_create.execute(drop_sql);
				// st_target_create.execute(sql_create);

				String[] sql_creates = sql_create.split(";");

				for (int i = 0; i < sql_creates.length; i++) {
					logger.debug("重建目标表sql==:" + sql_creates[i]);
					st_target_create.execute(sql_creates[i]);
				}
				logger.info(tableTask.getTableOwner() + "." + tableTask.getTableName() + "创建目标表成功!");

			}

		} else {
			// 没有目标表的情况下直接创建

			if ((null == sql_create || "".equals(sql_create.trim()))) {
				logger.error(tableTask.getTableOwner() + "." + tableTask.getTableName() + "建表语句为空!!");

				TableTask table_temp = new TableTask();
				table_temp.setTableId(tableTask.getTableId());
				table_temp.setStartDate(new Date());
				table_temp.setEndDate(new Date());
				table_temp.setStatus(5);// 8等待
				table_temp.setRetmessage("创建目标表异常::建表语句为空!");
				TableTaskManager.updateTableTask(table_temp);
				return;
			}

			String[] sql_creates = sql_create.split(";");

			for (int i = 0; i < sql_creates.length; i++) {
				logger.debug("没有目标表的建表sql==:" + sql_creates[i]);
				st_target_create.execute(sql_creates[i]);
			}
			logger.info(tableTask.getTableOwner() + "." + tableTask.getTableName() + "创建目标表成功!");
			// st_target_create.execute(sql_create);
		}

		rs_check.close();
		st_target_create.close();

	}

	/**
	 * 清空目标表数据
	 * 
	 * @param targetConn
	 * @param tableTask
	 * @throws SQLException
	 */
	public void truncateTableData(Connection targetConn, Task task, TableTask tableTask) throws SQLException {
		// 清除目标：1清除；2不清除
		if (null != tableTask.getSubcategory() && "Y".equalsIgnoreCase(tableTask.getSubcategory())) {

			Statement target_create = targetConn.createStatement();
			// String trucate_table = "truncate table \""+ tableTask.getTargetTableOwner() +
			// "\".\""+ tableTask.getTargetTableName() + "\" IMMEDIATE";

			String trucate_table = "ALTER TABLE \"" + tableTask.getTargetTableOwner() + "\".\""
					+ tableTask.getTargetTableName() + "\"  ACTIVATE NOT LOGGED INITIALLY WITH EMPTY TABLE";

			logger.info("trucate_table:" + trucate_table);

			// ALTER TABLE "SHJD"."NDS_KER_BDFMHQAB_TEST" ACTIVATE NOT LOGGED INITIALLY WITH
			// EMPTY TABLE;

			boolean flag = false;

			flag = target_create.execute(trucate_table);

			/*
			 * String detele_table = "delete from  \"" + tableTask.getTargetTableOwner() +
			 * "\".\"" + tableTask.getTargetTableName() + "\" ";
			 * 
			 * logger.info("detele_table:" + detele_table);
			 * 
			 * flag = target_create.execute(detele_table);
			 */

			logger.debug(flag + ":" + flag);
			target_create.close();

		}

	}

	public void run() {

		// 1.初始化资源
		Connection sourceConn = getDbConnection(this.task.getSourceId());
		Connection targetConn = getDbConnection(this.task.getTargetId());

		// 2.得到脱敏或迁移表
		List<TableTask> list = null;
		// 获得所有复合脱敏表MsTableTask 的list
		/**
		 * List<MsTableTask> msTableTaskList = null; if (isTaskRun) { if(startFlag ||
		 * (null != task.getBusinessChannel() && !"".equals(task.getBusinessChannel())
		 * && "Shell".equals(task.getBusinessChannel()))){//重新执行 list =
		 * super.getDisableTableTaskByTaskId(this.task.getId());
		 * }else{//执行(只执行失败的,但是第一次执行执行所有)
		 * 
		 * //shell命令的输入参数表 执行 if(null != task.getBusinessChannel() &&
		 * !"".equals(task.getBusinessChannel()) &&
		 * "Shell_tables".equals(task.getBusinessChannel())){ list =
		 * task.getTableTasks(); }else{ list =
		 * super.getDisableAndFailTableTaskByTaskId(this.task.getId()); }
		 * 
		 * if(null==list || list.size()==0){ logger.info("全部任务已经执行成功!不再执行!");
		 * TaskManager.updateTaskStatus(this.task.getId(), 4); this.pool.destroyPool();
		 * TaskManager.taskMap.remove(this.task.getId()); return; } } } else { list =
		 * super.getTableTaskByTableId(this.tableTask.getTableId()); }
		 */
		TaskHis taskHis = null;
		// 3.设置状态及开始时间,结束时间
		if (isTaskRun) {
			TaskManager.updateTaskStatus(this.task.getId(), 3);// 3=执行中
			TaskManager.updateTaskStartDate(this.task.getId(), new Date());
			TaskManager.updateNullTaskEndDate(this.task.getId());// 结束时间先置空

			taskHis = super.insertMainHis(this.task);// 插入主任务历史记录

		} else if (isTableTaskRun) {
			TableTaskManager.updateTableTaskStatus(this.tableTask.getTableId(), 3); // 3=执行中
			taskHis = super.insertMainHis(this.task);// 插入主任务历史记录
			TaskManager.updateTaskStatus(this.task.getId(), 3);// 主任务也设置同步为执行中
			TableTaskManager.updateNullTableTaskEndDate(this.tableTask.getTableId());// 清空结束时间
		}

		runTask(sourceConn, targetConn, taskHis);
		// 4.检查线程池状态
		super.checkTaskState(this.pool, isTaskRun, this.task, isTableTaskRun, this.tableTask);
		// 用户行为日志记录
		UbLogUtils.insertUbLog(users, isTableTaskRun ? tableTask.getTableId() : task.getId(), isTableTaskRun);
		super.updateHis(this.task, list);// 结束时更新

		// 5.回收资源
		try {
			if (null != sourceConn && !sourceConn.isClosed()) {
				sourceConn.close();
				sourceConn = null;
			}
			if (null != targetConn && !targetConn.isClosed()) {
				targetConn.close();
				targetConn = null;
			}
		} catch (SQLException e) {
			e.printStackTrace();
		}
		this.pool.destroyPool();

	}

	/**
	 * 执行表任务
	 * 
	 * @param tableTask
	 */
	public void run_table_task(TableTask tableTask, SourceTargetDef sourceDef, SourceTargetDef targetDef) {

		TablePagingMapper tpm = (TablePagingMapper) SpringUtil.getBean("tablePagingMapper");
		List<TablePaging> list = tpm.getTablePagingListByTableIdAndPagingType(tableTask.getTableId(), 2);
		addTask: for (int i = 0; i < list.size(); i++) {
			TablePaging tablePaging = (TablePaging) list.get(i);
			Db2ToDb2Thread thread = null;
			if ("COMPLEXMODEL".equals(dealModel) && tablePaging.getAttribute4() != null
					&& !"".equals(tablePaging.getAttribute4())) {
				thread = new Db2ToDb2Thread(i, pool, task, tableTask, task.getSourceId(), tableTask.getTableOwner(),
						tableTask.getTableName(), task.getTargetId(), tableTask.getTargetTableOwner(),
						tableTask.getTargetTableName(), tablePaging.getQuerysql(), tablePaging.getId(), isTaskRun,
						this.realPath, sourceDef, targetDef, dealModel, tablePaging.getAttribute3(),
						tablePaging.getAttribute4());
			} else {
				thread = new Db2ToDb2Thread(i, pool, task, tableTask, task.getSourceId(), tableTask.getTableOwner(),
						tableTask.getTableName(), task.getTargetId(), tableTask.getTargetTableOwner(),
						tableTask.getTargetTableName(), tablePaging.getQuerysql(), tablePaging.getId(), isTaskRun,
						this.realPath, sourceDef, targetDef);
			}

			// this.pool.addExecuteTask(thread);

			while (true) {
				if (this.pool.IS_POOL_STOP) {
					logger.info("任务终止，添加线程终止...");
					break addTask;
				}
				try {
					Thread.sleep(1000);
				} catch (InterruptedException e) {
					e.printStackTrace();
				}
				if (this.pool.taskQueue.size() <= ContantsUtils.QUEUE_SIZE) {
					this.pool.addExecuteTask(thread);
					logger.info("DB2:" + tableTask.getTableOwner() + "." + tableTask.getTableName() + "脱敏线程" + i
							+ "加入线程池..");
					break;
				}

			}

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
	 * EXP_LOAD方式脱敏
	 */
	private void run_table_task_exp(TableTask tableTask, String tableName) {

		String cols = super.getColumns(tableTask.getTableId());
		// 分页方式update
		DB2ToDB2ExportLoadThread expThread = new DB2ToDB2ExportLoadThread(task, tableName, tableTask, cols, realPath,
				this.pool);
		this.pool.addExecuteTask(expThread);
		logger.info("DB2:" + tableTask.getTableOwner() + "." + tableTask.getTableName() + "EXPORT线程,加入线程池..");

	}

	private void runTask(Connection sourceConn, Connection targetConn, TaskHis taskHis) {

		TableTaskMapper tableTaskMapper = (TableTaskMapper) SpringUtil.getBean("tableTaskMapper");
		String localIP = HttpUtils.getLocalIP();
		SourceTargetDef sourceDef = getsourceTargeDefById(this.task.getSourceId());
		SourceTargetDef targetDef = getsourceTargeDefById(this.task.getTargetId());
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

			//	if (this.task.getRunMode().trim().equals("N")) {// 单机
			//		failtableTasks = tableTaskMapper.getFailTableTaskByTaskId(this.task.getId(), null, null);
			//	} else {
					failtableTasks = tableTaskMapper.getFailTableTaskByTaskId(this.task.getId(), localIP, null);
			//	}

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
				boolean label = runTableTask(tableTask, taskHis, sourceConn, targetConn, sourceDef, targetDef);
				if (label) {
					break;
				}
			}
		} else {
			// 单表执行

			if (TEMPIPSTATE.equals(this.tableTask.getAttribute7()) || this.tableTask.getAttribute7() == null) {
				tableTaskMapper.updateIPByTableId(this.tableTask.getTableId(), localIP);
			}

			runTableTask(this.tableTask, taskHis, sourceConn, targetConn, sourceDef, targetDef);
		}

	}

	private boolean runTableTask(TableTask table, TaskHis taskHis, Connection sourceConn, Connection targetConn,
			SourceTargetDef sourceDef, SourceTargetDef targetDef) {
		boolean label = false;
		super.insertBranchHis(taskHis, table);// 插入表任务

		String table_id = table.getTableId();
		// d.更新表任务状态，开始时间,清空结束时间

		TableTaskManager.updateNullTableTaskStartDate(table_id);// 清空开始时间
		TableTaskManager.updateNullTableTaskEndDate(table_id);// 清空结束时间

		// a.创建目标表(根据设置参数创建)

		try {
			this.createTargetTableByPara(targetConn, table);

		} catch (SQLException e) {
			logger.error(table.getTableOwner() + "." + table.getTableName() + "创建目标表异常::" + e.getMessage());

			TableTask table_temp = new TableTask();
			table_temp.setTableId(table_id);
			table_temp.setStartDate(new Date());
			table_temp.setEndDate(new Date());
			table_temp.setStatus(5);// 8等待
			table_temp.setRetmessage("创建目标表异常::" + e.getMessage());
			TableTaskManager.updateTableTask(table_temp);
			Helper.insertTableErrorInf(task, table, "", "", "", 0, "创建目标表异常:" + e.getMessage());
			return label;
		}
		try {
			// b.清空表数据(根据设置参数清空)
			this.truncateTableData(targetConn, this.task, table);
		} catch (SQLException e) {
			logger.error(table.getTableOwner() + "." + table.getTableName() + "清除目标表异常::" + e.getMessage());
			TableTaskManager.updateFinishTableTask(table_id, 5, "清除目标表异常::" + e.getMessage(), users.getUserId());
			TableTask table_temp = new TableTask();
			table_temp.setTableId(table_id);
			table_temp.setStartDate(new Date());
			table_temp.setEndDate(new Date());
			table_temp.setStatus(5);// 8等待
			table_temp.setRetmessage("清除目标表异常::" + e.getMessage());
			TableTaskManager.updateTableTask(table_temp);
			Helper.insertTableErrorInf(task, table, "", "", "", 0, "清空目标表异常:" + e.getMessage());
			return label;
		}

		String isSysCount = table.getIsSysCount();

		table_id = table.getTableId();

		int status = table.getStatus();

		if (startFlag) {// 重新执行
			status = 2;// 预处理完成
		}
		// 确定需要复合脱敏方式
		boolean complexflag = false;
		// d.更新表任务状态，开始时间,清空结束时间

		// c.选择具体业务方法
		String maskWay = table.getMaskWay();

		// 获取表名
		String tableName = "\"" + table.getTableOwner() + "\".\"" + table.getTableName() + "\"";
		boolean isTableNull = false;
		try {
			isTableNull = isNull(sourceConn, tableName);
		} catch (Exception e) {
			TableTask table_error = new TableTask();
			table_error.setTableId(table_id);
			table_error.setStartDate(new Date());
			table_error.setEndDate(new Date());
			table_error.setStatus(5);// 8等待
			table_error.setRetmessage(StringUtils.getRetMessage("判断源表是否为空异常::" + e.getMessage(), 300));
			TableTaskManager.updateTableTask(table_error);
			Helper.insertTableErrorInf(task, table, "", "", "", 0,
					StringUtils.getRetMessage("判断源表是否为空异常::" + e.getMessage(), 300));
			return label;
		}

		// if中为空表
		if (!isTableNull) {
			super.updateTableTaskStatusStartDateEndDate(table_id, "retCode=9064;retMessage=" + tableName + "数据量为空", 4);
			// 修改源数据量
			super.updateSourceCount(table_id);
			return label;
		}
		// 执行主体
		List<String> split_sql_list = null;
		// 子集抽取，获取条件
		String condition = " WHERE 1 = 1 ";
		if (table.getExecuteCondition() != null && !"".equals(table.getExecuteCondition())) {
			condition += "AND " + table.getExecuteCondition();
		}
		try {
			if (null == sourceConn || sourceConn.isClosed()) {
				logger.error(table.getTableOwner() + "." + table.getTableName() + "源连接为空!重新获取连接!");
				sourceConn = getDbConnection(this.task.getSourceId());
			}
			long tabCount = 0L;
			try {
				if (table.getExecuteCondition() != null && !"".equals(table.getExecuteCondition())) {
					tabCount = Db2Helper.getDB2DBSourceCountByCondition(table.getTableOwner(), table.getTableName(),
							sourceConn, condition);
				} else {
					tabCount = Db2Helper.getSourceCount(isSysCount, table.getTableOwner(), table.getTableName(),
							sourceConn);
				}
			} catch (Exception e) {
				logger.error(table.getTableOwner() + "." + table.getTableName() + "获取源表数据量异常::" + e.getMessage()
						+ "重新获取下数据库连接!");
				sourceConn = getDbConnection(this.task.getSourceId());
				tabCount = Db2Helper.getSourceCount(isSysCount, table.getTableOwner(), table.getTableName(),
						sourceConn);
			}

			TableTask table_temp = new TableTask();
			table_temp.setTableId(table_id);
			table_temp.setStartDate(new Date());
			// table_temp.setStatus(3);//3执行中
			table_temp.setStatus(8);// 8等待
			table_temp.setRetmessage(" ");
			table_temp.setSourceCount(tabCount);
			table_temp.setTargetCount(0L);
			TableTaskManager.updateTableTask(table_temp);

//			//新增大表直接导出文件，脱敏文件，再导入文件
//			String tableSize = ParamUtil.paramMap.get("DB2_EXP_TAB_SIZE");
//			String tableCount = ParamUtil.paramMap.get("DB2_EXP_TAB_COUNT");
//			if(ContantsUtils.MASK_WAY_BLOCK.equalsIgnoreCase(maskWay)
//					|| ContantsUtils.MASK_WAY_PAGING.equalsIgnoreCase(maskWay)){//分块,分页
//				long storeSize =table.getStoreSize();
//				int s;
//				int tabcount;
//				try {
//					tabcount = Integer.parseInt(tableCount);
//					s = Integer.parseInt(tableSize);
//				} catch (Exception e) {
//					s = 30;
//					tabcount = 10000000; 
//				}
//				
//				if(storeSize/1024/1024/1024 > s || tabCount > tabcount*10000){//大于10G的表export导出
//					maskWay = ContantsUtils.MASK_WAY_DBLOAD ;
//					logger.info("============ maskWay=11 进入 export-load 模式===================");
//					table.setStatus(status);
//					this.run_table_task_exp(table,tableName);
//					continue;
//				}
//				
//			}
			try {
				String mark_str = ParamUtil.getParamValue("ROWNUM_MARK");
				long mark = (null == mark_str ? 0 : Long.parseLong(mark_str));
				if (tabCount >= mark) {// 进行校验
					boolean compareSpace = Helper.compareSpace(table, task);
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

			if (ContantsUtils.MASK_WAY_DBLOAD.equalsIgnoreCase(maskWay)) {
				logger.info("============ maskWay=11 进入 export-load 模式===================");
				table.setStatus(status);
				this.run_table_task_exp(table, tableName);
				return label;
			}

			String cols = "";
			try {
				logger.info(table.getTableOwner() + "." + table.getTableName() + "移除自增列!");
				cols = Db2Helper.removeIncrementColumns("DB2", sourceConn, super.getColumns(table.getTableId()), table);
			} catch (Exception e) {
				e.printStackTrace();
				logger.error(table.getTableOwner() + "." + table.getTableName() + "移除自增列失败::" + e.getMessage());
				TableTaskManager.updateFinishTableTask(table_id, 5, "移除自增列失败::" + e.getMessage(), users.getUserId());
				TableTask table_error = new TableTask();
				table_error.setTableId(table_id);
				table_error.setStartDate(new Date());
				table_error.setEndDate(new Date());
				table_error.setStatus(5);// 8等待
				table_error.setRetmessage("移除自增列失败!::" + e.getMessage());
				TableTaskManager.updateTableTask(table_error);
				Helper.insertTableErrorInf(task, table, "", "", "", 0, "移除自增列失败:" + e.getMessage());
				label = true;
				return label;
			}

			logger.debug(table.getTableOwner() + "." + table.getTableName() + "分页类型:" + maskWay + "获取分页开始....");
			Long startTime = System.currentTimeMillis();
			String sourceId = table.getSourceId();
			String tableOwner = table.getTableOwner();
			String tableNames = table.getTableName();
			List<MsTableTask> msTableTaskList = msTableTaskMapper.getMsTableTaskByTable(sourceId, tableOwner,
					tableNames);
			// 确定是复合脱敏
			if ("COMPLEXMODEL".equals(dealModel) && msTableTaskList.size() > 0) {
				for (Iterator it = msTableTaskList.iterator(); it.hasNext();) {
					MsTableTask at = (MsTableTask) it.next();
					String downloadRange = at.getExecuteCondition();
					String endStr = "##%%##" + "0" + "##%%##" + downloadRange + "##%%##" + at.getTableId();

					// 子集抽取，获取条件
					String conditionMs = " ";
					if (at.getExecuteCondition() != null && !"".equals(at.getExecuteCondition().trim())) {
						conditionMs += downloadRange;
					} else {
						conditionMs += " WHERE 1=1 ";
					}
					// 再次获取脱敏数据总数
					long tabCountMs = 0;
					if (at.getExecuteCondition() != null && !"".equals(at.getExecuteCondition())) {
						tabCountMs = Db2Helper.getSourceCountByCondition(table.getTableOwner(), table.getTableName(),
								sourceConn, conditionMs);
					} else {
						tabCountMs = Db2Helper.getSourceCount(isSysCount, table.getTableOwner(), table.getTableName(),
								sourceConn);
					}
					List<String> split_sql_list_ms = new ArrayList<String>();

					if (tabCountMs <= table.getSplitNumber() && tabCountMs != 0) {

						if (at.getExecuteCondition() != null && !"".equals(at.getExecuteCondition())) {
							split_sql_list_ms.add("select " + cols + " from \"" + table.getTableOwner() + "\".\""
									+ table.getTableName() + "\"" + conditionMs);
						} else {
							split_sql_list_ms.add("select " + cols + " from \"" + table.getTableOwner() + "\".\""
									+ table.getTableName() + "\"");
						}
					} else {
						if (ContantsUtils.MASK_WAY_BLOCK.equalsIgnoreCase(maskWay)) { // 分页
							if (at.getExecuteCondition() != null && !"".equals(at.getExecuteCondition())) {
								split_sql_list_ms = Db2Helper.getPagingTableSQLByCondition(table.getTableOwner(),
										table.getTableName(), cols, table.getSplitNumber(), sourceConn, tabCountMs,
										conditionMs);
							} else {
								split_sql_list_ms = Db2Helper.getPagingTableSQL(isSysCount, table.getTableOwner(),
										table.getTableName(), cols, table.getSplitNumber(), sourceConn, tabCountMs);
							}
						} else if (ContantsUtils.MASK_WAY_PARTITION.equalsIgnoreCase(maskWay)) { // 分区
							if (at.getExecuteCondition() != null && !"".equals(at.getExecuteCondition())) {
								split_sql_list_ms = Db2Helper.getPartitionsTablePagingSQLByCondition(
										table.getTableOwner(), table.getTableName(), cols, table.getSplitNumber(),
										sourceConn, conditionMs, table);
							} else {
								split_sql_list_ms = Db2Helper.getPartitionsTablePagingSQL(isSysCount,
										table.getTableOwner(), table.getTableName(), cols, table.getSplitNumber(),
										sourceConn, table);
							}
						} else if (ContantsUtils.MASK_WAY_BLOCK.equalsIgnoreCase(maskWay)) { // 分块
							if (at.getExecuteCondition() != null && !"".equals(at.getExecuteCondition())) {
								split_sql_list_ms = Db2Helper.getBlockPagingSQLByCondition(table.getTableOwner(),
										table.getTableName(), cols, table.getSplitNumber(), sourceConn, tabCountMs,
										conditionMs);
							} else {
								split_sql_list_ms = Db2Helper.getBlockPagingSQL(isSysCount, table.getTableOwner(),
										table.getTableName(), cols, table.getSplitNumber(), sourceConn, tabCountMs);
							}
						} else if (ContantsUtils.MASK_WAY_SHELL_TOOL.equalsIgnoreCase(maskWay)) { // shell工具

						}
					}

					for (Iterator itt = split_sql_list_ms.iterator(); itt.hasNext();) {
						if (split_sql_list == null) {
							split_sql_list = new ArrayList<String>();
						}
						String sqlStr = (String) itt.next();
						split_sql_list.add(sqlStr + endStr);
					}
				}
				complexflag = true;
			} else {
				if (ContantsUtils.MASK_WAY_PAGING.equalsIgnoreCase(maskWay)) { // 分页
					if (table.getExecuteCondition() != null && !"".equals(table.getExecuteCondition())) {
						split_sql_list = Db2Helper.getPagingTableSQLByCondition(table.getTableOwner(),
								table.getTableName(), cols, table.getSplitNumber(), sourceConn, tabCount, condition);
					} else {
						split_sql_list = Db2Helper.getPagingTableSQL(isSysCount, table.getTableOwner(),
								table.getTableName(), cols, table.getSplitNumber(), sourceConn, tabCount);
					}
				} else if (ContantsUtils.MASK_WAY_PARTITION.equalsIgnoreCase(maskWay)) { // 分区
					if (table.getExecuteCondition() != null && !"".equals(table.getExecuteCondition())) {
						split_sql_list = Db2Helper.getPartitionsTablePagingSQLByCondition(table.getTableOwner(),
								table.getTableName(), cols, table.getSplitNumber(), sourceConn, condition, table);
					} else {
						split_sql_list = Db2Helper.getPartitionsTablePagingSQL(isSysCount, table.getTableOwner(),
								table.getTableName(), cols, table.getSplitNumber(), sourceConn, table);
					}
				} else if (ContantsUtils.MASK_WAY_BLOCK.equalsIgnoreCase(maskWay)) { // 分块
					if (table.getExecuteCondition() != null && !"".equals(table.getExecuteCondition())) {
						split_sql_list = Db2Helper.getBlockPagingSQLByCondition(table.getTableOwner(),
								table.getTableName(), cols, table.getSplitNumber(), sourceConn, tabCount, condition);
					} else {
						split_sql_list = Db2Helper.getBlockPagingSQL(isSysCount, table.getTableOwner(),
								table.getTableName(), cols, table.getSplitNumber(), sourceConn, tabCount);
					}
				} else if (ContantsUtils.MASK_WAY_SHELL_TOOL.equalsIgnoreCase(maskWay)) { // shell工具

				}
			}

			Long endTime = System.currentTimeMillis();
			logger.debug(table.getTableOwner() + "." + table.getTableName() + "分页类型:" + maskWay + "获取分页结束!用时:"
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
			Helper.insertTableErrorInf(task, table, "", "", "", 0, "获取线程分割sql失败:" + e.getMessage());
			return label;
		}
		// 删除分页线程记录
		super.deleteTablePagingByTableId(table.getTableId());
		// 判断行数是否为零，如果为零则跳过执行
		// if(table.getSourceCount()<=0){//行数
		if (null == split_sql_list || split_sql_list.size() <= 0) {// 行数
			TableTask tableTask_end = new TableTask();
			tableTask_end.setTableId(table.getTableId());
			tableTask_end.setStatus(4);// 4=成功
			tableTask_end.setEndDate(new Date());
			TableTaskManager.updateTableTask(tableTask_end);
			return label;
		}
		// 分页sql插入分页表
		TablePagingMapper tpm = (TablePagingMapper) SpringUtil.getBean("tablePagingMapper");
		logger.info(table.getTableOwner() + "." + table.getTableName() + "分页sql数量::" + split_sql_list.size());
		if ("COMPLEXMODEL".equals(dealModel) && complexflag) {
			for (int i = 0; i < split_sql_list.size(); i++) {
				if (this.pool.IS_POOL_STOP) {
					label = true;
					return label;
				}
				String pagesqlall = split_sql_list.get(i);
				String[] pagesqlalls = pagesqlall.split("##%%##", -1);
				// sql语句
				String pagesql = pagesqlalls[0];
				// 同名表sql区分序号
				String ids = pagesqlalls[1];
				// table条件
				String conditions = pagesqlalls[2];
				// 复合脱敏表id
				String msTableId = pagesqlalls[3];
				// 子集抽取
//				if(conditions != null && !"".equals(conditions)){
//					pagesql = "select "+super.getColumns(table.getTableId())+" from (" + pagesqlalls[0] + ") where " + conditions;
//				}
				logger.info("库到库分页SQL：" + pagesql);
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
				tablePaging.setAttribute3(ids);
				tablePaging.setAttribute4(msTableId);
				tpm.insert(tablePaging);
			}
		} else {
			for (int i = 0; i < split_sql_list.size(); i++) {
				if (this.pool.IS_POOL_STOP) {
					label = true;
					return label;
				}
				TablePaging tablePaging = new TablePaging();
				tablePaging.setId(UUIDUtil.getUUID());
				tablePaging.setSeq(i + 1);
				tablePaging.setTableId(table.getTableId());
				tablePaging.setTaskId(task.getId());
				tablePaging.setPagingType(2);// 2=脱敏sql
				tablePaging.setQuerysql(split_sql_list.get(i));
				tablePaging.setCreatedBy(this.users.getUserId());
				tablePaging.setStatus(0);// 默认设置状态：1执行中；2成功；3失败；
				tablePaging.setCreationDate(new Date());
				tablePaging.setLastUpdateDate(new Date());
				tpm.insert(tablePaging);
			}
		}

		this.run_table_task(table, sourceDef, targetDef);
		return label;
	}
}