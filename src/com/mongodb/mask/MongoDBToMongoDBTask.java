package com.mongodb.mask;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Date;
import java.util.LinkedList;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedQueue;

import org.apache.log4j.Logger;


import com.core.mask.DbToDbTask;
import com.core.mask.TableTaskManager;
import com.core.mask.TaskManager;
import com.core.pool.ThreadPool;
import com.core.utils.ConnectionBroker;
import com.core.utils.ContantsUtils;
import com.core.utils.Helper;
import com.core.utils.StringUtils;
import com.core.utils.UbLogUtils;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoDatabase;
import com.mongodb.utils.MongoDBUtils;
import com.mongodb.utils.MongoDbConnection;
import com.zhhr.dao.SourceTargetDefMapper;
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

public class MongoDBToMongoDBTask extends DbToDbTask {

	Logger logger = Logger.getLogger(MongoDBToMongoDBTask.class);

	Task task = null;
	TableTask tableTask = null;
	ThreadPool pool = null;
	Users users = null;

	boolean isTaskRun = false; // 任务线程池
	boolean isTableTaskRun = false; // 表任务线程池
	String realPath = null;

	boolean startFlag = false;// 启动任务的开关,重启为执行所有任务,启动是执行除了成功之外的

	public MongoDBToMongoDBTask(ThreadPool pool, Task task, Users users, String realPath, Boolean flag) {
		this.pool = pool;
		this.task = task;
		this.users = users;
		this.isTaskRun = true;
		this.realPath = realPath;
		this.startFlag = flag;
	}

	public MongoDBToMongoDBTask(ThreadPool pool, Task task, TableTask tableTask, Users users, String realPath) {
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

	public MongoClient getMongoClient(String sourceTargetId) {
		ConnectionBroker cb = new ConnectionBroker();
		MongoClient client = null;
		try {
			MongoDbConnection conn = (MongoDbConnection) cb.makeMongoDBConnection(sourceTargetId);
			client = conn.getMongoClient();
		} catch (Exception e) {
			logger.error("数据库连接错误：" + e.getMessage());
			e.printStackTrace();
			new RuntimeException("数据库连接错误：" + e.getMessage());

		}
		return client;
	}

	public LinkedList<?> prepareThread(String source_Owner) {
		return null;
	}

	/**
	 * 清空目标表数据
	 * 
	 * @param targetConn
	 * @param tableTask
	 * @throws SQLException
	 */
	public void dropCollection(MongoClient targetClient, TableTask tableTask) {
		// 清除目标：1清除；2不清除
		if ((null != tableTask.getSubcategory() && "Y".equals(tableTask.getSubcategory()))
				||(null != tableTask.getRebuildTarget() && "Y".equals(tableTask.getRebuildTarget()))
				) {
		MongoDatabase mongoDatabase = targetClient.getDatabase(tableTask.getTargetTableOwner());
		mongoDatabase.getCollection(tableTask.getTargetTableName()).drop();
		logger.info(tableTask.getTargetTableOwner() + "." + tableTask.getTargetTableName() + " 删除表成功！");
		}
	}

	public void run() {

		logger.info("任务[" + this.task.getTaskName() + "]开始启动!");

		// 1.初始化资源
		MongoClient sourceClient = null;

		sourceClient = getMongoClient(this.task.getSourceId());

		logger.info("任务[" + this.task.getTaskName() + "]获取源库链接完成!");
		MongoClient targetClient = null;
		targetClient = getMongoClient(this.task.getTargetId());
		logger.info("任务[" + this.task.getTaskName() + "]获取目标库链接完成!");
		TaskHis taskHis = null;

		// 3.设置状态及开始时间,结束时间
		if (isTaskRun) {

			if (null == sourceClient || null == targetClient) {

				logger.error(this.task.getTaskName() + "源或目标连接为空!!!");
				TaskManager.updateTaskStatus(this.task.getId(), 5);
				this.pool.destroyPool();
				TaskManager.taskMap.remove(this.task.getId());
				return;
			}

			TaskManager.updateTaskStatus(this.task.getId(), 3);// 3=执行中
			logger.info("<" + this.task.getTaskName() + "> 开始执行");
			TaskManager.updateTaskStartDate(this.task.getId(), new Date());
			TaskManager.updateNullTaskEndDate(this.task.getId());// 结束时间先置空

			taskHis = super.insertMainHis(this.task);// 插入主任务历史记录

		} else if (isTableTaskRun) {
			TaskManager.updateTaskStatus(this.task.getId(), 3);// 主任务也设置同步为执行中
			taskHis = super.insertMainHis(this.task);// 插入主任务历史记录
			logger.info("<" + this.tableTask.getTableName() + "> 开始执行");
		}

		runTask(sourceClient, targetClient, taskHis);

		// 4.检查线程池状态(及任务结束修改状态)
		logger.info("任务[" + this.task.getTaskName() + "]检查线程池开始...");
		super.checkTaskState(this.pool, isTaskRun, this.task, isTableTaskRun, this.tableTask);
		// 用户行为日志记录
		UbLogUtils.insertUbLog(users, isTableTaskRun ? tableTask.getTableId() : task.getId(), isTableTaskRun);
		logger.info("任务[" + this.task.getTaskName() + "]检查线程池结束!");

		// 5.回收资源
		try {
			if (null != sourceClient) {
				sourceClient.close();
			}
		} finally {
			this.pool.destroyPool();
		}
	}

	private void runTask(MongoClient sourceClient, MongoClient targetClient, TaskHis taskHis) {

		TableTaskMapper tableTaskMapper = (TableTaskMapper) SpringUtil.getBean("tableTaskMapper");
		String localIP = HttpUtils.getLocalIP();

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
				boolean label = runTableTask(tableTask, taskHis, sourceClient, targetClient);
				if (label) {
					break;
				}
			}
		} else {
			// 单表执行

			if (TEMPIPSTATE.equals(this.tableTask.getAttribute7()) || this.tableTask.getAttribute7() == null) {
				tableTaskMapper.updateIPByTableId(this.tableTask.getTableId(), localIP);
			}

			runTableTask(this.tableTask, taskHis, sourceClient, targetClient);
		}

	}

	private boolean runTableTask(TableTask table, TaskHis taskHis, MongoClient sourceClient, MongoClient targetClient) {

		boolean label = false;
		super.insertBranchHis(taskHis, table);// 插入表任务
		String table_id = table.getTableId();
		// d.更新表任务状态，开始时间,清空结束时间
		TableTaskManager.updateNullTableTaskStartDate(table_id);// 清空开始时间
		TableTaskManager.updateNullTableTaskEndDate(table_id);// 清空结束时间
		logger.info("任务[" + this.task.getTaskName() + "]更新表[" + table + "]状态结束.");

		// b.清空表数据(根据设置参数清空)
		try {
			this.dropCollection(targetClient, table);
		} catch (Exception e) {
			TableTask table_temp = new TableTask();
			table_temp.setTableId(table_id);
			table_temp.setStartDate(new Date());
			table_temp.setEndDate(new Date());
			table_temp.setRetmessage("清除目标表异常:" + (e.getMessage().length()>100?e.getMessage().substring(0,100):e.getMessage()));
			table_temp.setStatus(5);// 失败
			TableTaskManager.updateTableTask(table_temp);
			logger.error("清除目标表异常:" + e.getMessage());
			Helper.insertTableErrorInf(task, table, "", "", "", 0, "清除目标表异常" + e.getMessage());
			//label = true;
			return label;
		}
		TableTask table_temp = new TableTask();
		table_temp.setTableId(table_id);
		table_temp.setStatus(8);// 8等待
		TableTaskManager.updateTableTask(table_temp);
		// c.选择具体业务方法
		String maskWay = table.getMaskWay();
		// e.执行主体
		List<String> split_sql_list = null;

		long sourceCount = 0L;
		try {
			sourceCount = MongoDBUtils.getMongoDbCount(sourceClient, table.getTableOwner(), table.getTableName());
			logger.info("任务[" + this.task.getTaskName() + "]>>>>>>>>>>表[" + table.getTableOwner() + "."
					+ table.getTableName() + "]原表数量为>>>>" + sourceCount);
		} catch (Exception e) {
			logger.error(table.getTableOwner() + "." + table.getTableName() + "获取源表数据量异常::" + e.getMessage());

			TableTask table_failure = new TableTask();
			table_failure.setTableId(table_id);
			table_failure.setStartDate(new Date());
			table_failure.setEndDate(new Date());
			table_failure.setLastUpdatedBy(users.getUserId());
			table_failure.setLastUpdateDate(new Date());
			table_failure.setRetmessage(StringUtils.getRetMessage("获取源表数据量异常::" + e.getMessage(), 300));
			table_failure.setStatus(5);// 5失败
			TableTaskManager.updateTableTask(table_failure);
			Helper.insertTableErrorInf(task, table, "", "", "", 0, "获取源表数据量异常" + e.getMessage());
			return label;

		}

		TableTask table_temp1 = new TableTask();
		table_temp1.setTableId(table_id);
		table_temp1.setRetmessage(" ");
		table_temp1.setSourceCount(sourceCount);
		table_temp1.setTargetCount(0L);
		TableTaskManager.updateTableTask(table_temp1);

		logger.info("任务[" + this.task.getTaskName() + "]" + table.getTableOwner() + "." + table.getTableName() + "分页类型:"
				+ maskWay + "获取分页开始....");
		Long startTime = System.currentTimeMillis();
		if (ContantsUtils.MASK_WAY_PAGING.equalsIgnoreCase(maskWay)) { // 分页
			split_sql_list = MongoDBUtils.getPagingTableSQL(sourceClient, table.getSplitNumber(), sourceCount);
		} else if (ContantsUtils.MASK_WAY_PARTITION.equalsIgnoreCase(maskWay)) {

		} else if (ContantsUtils.MASK_WAY_BLOCK.equalsIgnoreCase(maskWay)) {

		} else if (ContantsUtils.MASK_WAY_SHELL_TOOL.equalsIgnoreCase(maskWay)) {
			// shell工具

		}

		Long endTime = System.currentTimeMillis();
		logger.info("任务[" + this.task.getTaskName() + "]" + table.getTableOwner() + "." + table.getTableName() + "分页类型:"
				+ maskWay + "获取分页结束!用时:" + (endTime - startTime) / 1000 + "秒");

		// 删除分页线程记录
		super.deleteTablePagingByTableId(table.getTableId());
		// 判断行数是否为零，如果为零则跳过执行
		// if(table.getSourceCount()<=0){//行数
		logger.info(">>脱敏分页SQL为空>::" + (null == split_sql_list || split_sql_list.size() <= 0));
		if (null == split_sql_list || split_sql_list.size() <= 0) {// 行数
			TableTask tableTask_end = new TableTask();
			tableTask_end.setTableId(table.getTableId());
			tableTask_end.setStatus(4);// 4=成功
			tableTask_end.setStartDate(new Date());
			tableTask_end.setEndDate(new Date());
			TableTaskManager.updateTableTask(tableTask_end);
			return label;
		}

		logger.info("任务[" + this.task.getTaskName() + "]" + table.getTableOwner() + "." + table.getTableName()
				+ "分页sql插入分页表开始...");

		TablePagingMapper tpm = (TablePagingMapper) SpringUtil.getBean("tablePagingMapper");
		try {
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

			logger.info("任务[" + this.task.getTaskName() + "]" + table.getTableOwner() + "." + table.getTableName()
					+ "分页sql插入分页表结束...");
		} catch (Exception e) {
			logger.error("任务[" + this.task.getTaskName() + "]" + table.getTableOwner() + "." + table.getTableName()
					+ "分页sql插入分页表异常::" + e.getMessage());
			e.printStackTrace();
			TableTask table_failure = new TableTask();
			table_failure.setTableId(table.getTableId());
			table_failure.setEndDate(new Date());
			table_failure.setLastUpdatedBy(users.getUserId());
			table_failure.setLastUpdateDate(new Date());
			table_failure.setRetmessage("分页sql入库异常：" + StringUtils.getRetMessage(e.getMessage(), 300));
			table_failure.setStatus(5);// 5失败
			TableTaskManager.updateTableTask(table_failure);
			Helper.insertTableErrorInf(task, table, "", "", "", 0, "分页sql入库异常:" + e.getMessage());
			return label;
		}
		this.run_table_task(table);
		return label;

	}

	/**
	 * 执行表任务
	 * 
	 * @param tableTask
	 */
	public void run_table_task(TableTask tableTask) {
		logger.info("任务[" + this.task.getTaskName() + "]" + tableTask.getTableOwner() + "." + tableTask.getTableName()+ "执行表任务..");
		TablePagingMapper tpm = (TablePagingMapper) SpringUtil.getBean("tablePagingMapper");
		List<TablePaging> list = tpm.getTablePagingListByTableIdAndPagingType(tableTask.getTableId(), 2);
		// 查询数据库字符集
		SourceTargetDefMapper source = (SourceTargetDefMapper) SpringUtil.getBean("sourceTargetDefMapper");
		SourceTargetDef sourceTargetDef = source.selectByPrimaryKey(this.task.getSourceId());
		String databasecharacter = sourceTargetDef.getFileCharset();

		addTask: for (int i = 0; i < list.size(); i++) {
			TablePaging tablePaging = (TablePaging) list.get(i);

			MongoDBToMongoDBThread thread = new MongoDBToMongoDBThread(i, pool, task, tableTask,tablePaging.getQuerysql(),
					tablePaging.getId(),isTaskRun, this.realPath, databasecharacter);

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
					logger.info("MongoDB:" + tableTask.getTableOwner() + "." + tableTask.getTableName() + "脱敏线程" + i
							+ "加入线程池..");
					break;
				}

			}

		}

	}

	@Override
	public Connection getDbConnection(String sourceTargetId) {
		return null;
	}
}