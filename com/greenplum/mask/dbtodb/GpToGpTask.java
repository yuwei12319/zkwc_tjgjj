package com.greenplum.mask.dbtodb;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Date;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;

import org.apache.log4j.Logger;

import beans.JavaClassReaderInterface;

import com.core.mask.DbToDbTask;
import com.core.mask.TableTaskManager;
import com.core.mask.TaskManager;
import com.core.pool.ThreadPool;
import com.core.utils.ContantsUtils;
import com.core.utils.DBUtils;
import com.core.utils.Helper;
import com.greenplum.utils.GreenPlumHelper;
import com.zhhr.dao.SourceTargetDefMapper;
import com.zhhr.dao.TablePagingMapper;
import com.zhhr.dao.TablePartitionTaskMapper;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.TablePaging;
import com.zhhr.entity.TablePartitionTask;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.entity.TaskHis;
import com.zhhr.entity.Users;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.SpringUtil;
import com.zhhr.util.UUIDUtil;

public class GpToGpTask extends DbToDbTask {

	Logger logger = Logger.getLogger(GpToGpTask.class);

	Task task = null;
	TableTask tableTask = null;
	ThreadPool pool = null;
	Users users = null;

	boolean isTaskRun = false; // 任务线程池
	boolean isTableTaskRun = false; // 表任务线程池
	String realPath = null;
	boolean startFlag = false;

	public GpToGpTask(ThreadPool pool, Task task, Users users, String realPath,
			Boolean flag) {
		this.pool = pool;
		this.task = task;
		this.users = users;
		this.isTaskRun = true;
		this.realPath = realPath;
		this.startFlag = flag;
	}

	public GpToGpTask(ThreadPool pool, Task task, TableTask tableTask,
			Users users, String realPath) {
		this.pool = pool;
		this.task = task;
		this.tableTask = tableTask;
		this.users = users;
		this.isTableTaskRun = true;
		this.realPath = realPath;

	}

	@Override
	public int getThreadRowNum() {
		return 0;
	}

	@Override
	public Connection getDbConnection(String sourceTargetId) {
		return null;
	}

	public SourceTargetDef getConnectionInfo(String sourceTargetId) {
		SourceTargetDefMapper stdm = (SourceTargetDefMapper) SpringUtil
				.getBean("sourceTargetDefMapper");
		SourceTargetDef std = stdm.selectByPrimaryKey(sourceTargetId);
		return std;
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
	public void createTargetTableByPara(Connection targetConn,
			TableTask tableTask) throws SQLException {
		Statement st_target_create = targetConn.createStatement();
		String check_target_table = "select count(1) num from pg_stat_user_tables where schemaname='"
				+ tableTask.getTargetTableOwner()
				+ "' and relname='"
				+ tableTask.getTargetTableName() + "'";
		ResultSet rs_check = st_target_create.executeQuery(check_target_table);
		String sql_create = tableTask.getCreateTableSql();
		if (null != rs_check && rs_check.next() && (rs_check.getInt("num") > 0)) {
			// 有目标表的情况下
			if ("Y".equalsIgnoreCase(tableTask.getRebuildTarget())) {
				// 重建目标表:N不重建;Y重建',
				// 当目标数据库有目标表清空下，先drop目标表
				String drop_sql = "drop table \""
						+ tableTask.getTargetTableOwner() + "\".\""
						+ tableTask.getTargetTableName() + "\"";
				st_target_create.execute(drop_sql);
				logger.info("drop_sql=" + drop_sql);
				st_target_create.execute(sql_create);
				logger.info("sql_create=" + sql_create);
			}

		} else {
			// 没有目标表的情况下直接创建
			st_target_create.execute(sql_create);
			logger.info("sql_create=" + sql_create);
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
	public void truncateTableData(Connection targetConn, Task task,
			TableTask tableTask) throws SQLException {
		// 清除目标：1清除；2不清除
		if (null != tableTask.getSubcategory()
				&& "Y".equalsIgnoreCase(tableTask.getSubcategory())) {
			Statement target_create = targetConn.createStatement();
			String trucate_table = "truncate table \""
					+ tableTask.getTargetTableOwner() + "\".\""
					+ tableTask.getTargetTableName() + "\"";
			logger.info("trucate_table:" + trucate_table);
			boolean flag = target_create.execute(trucate_table);
			logger.debug(flag + ":" + flag);
			target_create.close();
		}

	}

	/**
	 * 清空分区目标表数据
	 * 
	 * @param targetConn
	 * @param tableTask
	 * @throws SQLException
	 */
	public void truncatePartTableData(Connection targetConn,
			String partTableName, TablePartitionTask checked_partition)
			throws SQLException {
		// 清除分区表:Y清除；N不清除
		if (null != checked_partition.getType()
				&& "Y".equalsIgnoreCase(checked_partition.getType())) {
			Statement target_create = targetConn.createStatement();
			String trucate_table = "truncate table " + partTableName;
			logger.info("trucate_table:" + trucate_table);
			boolean flag = target_create.execute(trucate_table);
			logger.debug(flag + ":" + flag);
			target_create.close();
		}

	}
	/**
	 * 增加分区目标表
	 * @param targetConn
	 * @param tableTask
	 * @throws SQLException
	 */
	public void addPartTableData(Connection targetConn,
			String add_part_sql)
			throws SQLException {
		if (null != add_part_sql) {
			Statement target_add = targetConn.createStatement();
			logger.info("创建目标分区表add_part_sql="+add_part_sql);
			boolean flag = target_add.execute(add_part_sql);
			logger.debug(flag + ":" + flag);
			target_add.close();
		}

	}
	public void run() {

		TaskHis taskHis = null;
		// 获取源和目标的连接
		SourceTargetDef sourceDef = this.getConnectionInfo(task.getSourceId());
		// 创建源
		PostgreSQLDatabase psqldb_source = new PostgreSQLDatabase(sourceDef
				.getIpAddress(), sourceDef.getPortNumber() + "", sourceDef
				.getDatabaseName(), sourceDef.getDatabaseUser(), sourceDef
				.getDatabasePassword());

		SourceTargetDef targetDef = this.getConnectionInfo(task.getTargetId());
		PostgreSQLDatabase psqldb_target = new PostgreSQLDatabase(targetDef
				.getIpAddress(), targetDef.getPortNumber() + "", targetDef
				.getDatabaseName(), targetDef.getDatabaseUser(), targetDef
				.getDatabasePassword());

		TablePartitionTaskMapper tptm = (TablePartitionTaskMapper) SpringUtil
				.getBean("tablePartitionTaskMapper");
		// 1.得到脱敏或迁移表
		List<TableTask> list = null;
		if (isTaskRun) {
			if (startFlag) {// 重新执行
				list = super.getDisableTableTaskByTaskId(this.task.getId());
			} else {// 执行(只执行失败的,但是第一次执行执行所有)
				list = super.getDisableAndFailTableTaskByTaskId(this.task
						.getId());
				if (null == list || list.size() == 0) {
					logger.info("全部任务已经执行成功!不再执行!");
					TaskManager.updateTaskStatus(this.task.getId(), 4);
					this.pool.destroyPool();
					TaskManager.taskMap.remove(this.task.getId());
					return;
				}
			}
		} else if (isTableTaskRun) {
			list = super.getTableTaskByTableId(this.tableTask.getTableId());
		}

		// 2.设置状态及开始时间,结束时间
		if (isTaskRun) {
			TaskManager.updateTaskStatus(this.task.getId(), 3);// 3=执行中
			logger.info("<" + this.task.getTaskName() + "> 开始执行");
			TaskManager.updateTaskStartDate(this.task.getId(), new Date());
			TaskManager.updateNullTaskEndDate(this.task.getId());// 结束时间先置空

			taskHis = super.insertMainHis(this.task);// 插入主任务历史记录
		} else if (isTableTaskRun) {
			//TaskManager.updateTaskStatus(this.task.getId(), 3);// 主任务也设置同步为执行中
			taskHis = super.insertMainHis(this.task);// 插入主任务历史记录
			logger.info("<" + this.tableTask.getTableName() + "> 开始执行");
		}

		// 获取执行线程数
		Integer threadCount = 1;

		// 获取数据库字符集
		SourceTargetDefMapper source = (SourceTargetDefMapper) SpringUtil
				.getBean("sourceTargetDefMapper");
		SourceTargetDef sourceTargetDef = source.selectByPrimaryKey(this.task
				.getSourceId());
		String databasecharacter = sourceTargetDef.getFileCharset();

		String interfaceUrl = this.realPath + "/WEB-INF/classes/beans/";// set算法接口的路径
		String LOG_FILE_PATH = ParamUtil.getParamValue("LOG_FILE_PATH");

		TablePagingMapper tpm = (TablePagingMapper) SpringUtil
				.getBean("tablePagingMapper");

		int i = 0;
		tableTaskList: for (TableTask table : list) {
			++i;

			super.insertBranchHis(taskHis, table);// 记录表任务
			// 更新表任务状态，开始时间,清空结束时间
			TableTask table_temp = new TableTask();
			table_temp.setTableId(table.getTableId());
			// table_temp.setStartDate(new Date());
			table_temp.setStatus(8);// 8等待
			table_temp.setRetmessage("");//清空上次执行的异常信息
			TableTaskManager.updateTableTask(table_temp);
			TableTaskManager.updateNullTableTaskStartDate(table.getTableId());// 清空开始时间
			TableTaskManager.updateNullTableTaskEndDate(table.getTableId());// 清空结束时间

			try {
				// 创建目标表(根据设置参数清空)
				this.createTargetTableByPara(psqldb_target.getConnection(),
						table);
			} catch (SQLException e) {
				TableTask table_tem = new TableTask();
				table_tem.setTableId(table.getTableId());
				table_tem.setStartDate(new Date());
				table_tem.setEndDate(new Date());
				table_tem.setRetmessage("创建目标表异常:" + e.getMessage());
				table_tem.setStatus(5);// 失败
				TableTaskManager.updateTableTask(table_tem);
				logger.info(e.getSQLState() + "语句执行错误:" + e.getMessage());
				logger.error("创建目标表异常:" + e.getMessage());
				Helper.insertTableErrorInf(task, table, "", "", "", 0,
						"创建目标表异常:" + e.getMessage());
				continue tableTaskList;
			}

			try {
				// 清空表数据(根据设置参数清空)
				this.truncateTableData(psqldb_target.getConnection(),
						this.task, table);
			} catch (Exception e) {
				TableTask table_tem = new TableTask();
				table_tem.setTableId(table.getTableId());
				table_tem.setStartDate(new Date());
				table_tem.setEndDate(new Date());
				table_tem.setRetmessage("清空目标表异常:" + e.getMessage());
				table_tem.setStatus(5);// 失败
				TableTaskManager.updateTableTask(table_tem);
				logger.error("清空目标表异常:" + e.getMessage());
				Helper.insertTableErrorInf(task, table, "", "", "", 0,
						"清空目标表异常:" + e.getMessage());
				continue tableTaskList;
			}
			// 统计行数
			if ("Y".equalsIgnoreCase(ParamUtil
					.getParamValue("GP_COUNT_SOURCE_NUM"))) {// 统计源表数量
				String sql_count = "select count(1) from " + "\""
						+ table.getTableOwner() + "\".\""
						+ table.getTableName() + "\"";
				long sourceNum = 0l;

				TableTask tableCount = new TableTask();
				tableCount.setTableId(table.getTableId());
				// 查询源表数据量
				logger.info("源表统计sql >> "+sql_count);
				try {
					sourceNum = DBUtils.queryCount(sql_count, psqldb_source.getConnection());
				} catch (SQLException e) {
					e.printStackTrace();
					Helper.insertTableErrorInf(task, tableCount, "", "", "", 0,
							"查询源表数据异常:" + e.getMessage());
					table.setRetmessage("详情查看日志!" + e.getMessage());
				}
				tableCount.setSourceCount(sourceNum);
				TableTaskManager.updateTableTask(tableCount);
			}

			// 删除分页线程记录
			super.deleteTablePagingByTableId(table.getTableId());
			// 分页入库 -- on start --
			if ("Y".equals(table.getPartitionTable())) {
				// 分区表
				List<TablePartitionTask> checked_partition_list = tptm
						.getCheckedTablePartitionTaskListByTableId(table
								.getTableId());
				if (checked_partition_list.size() > 0) {
					//分区子表
					for (TablePartitionTask checked_partition : checked_partition_list) {
						TablePaging tablePaging = new TablePaging();
						tablePaging.setId(UUIDUtil.getUUID());
						tablePaging.setSeq(i + 1);
						tablePaging.setTableId(table.getTableId());
						tablePaging.setTaskId(task.getId());
						tablePaging.setPagingType(1);// 1=sql
						// 分区子表名
						String loadName = "\"" + table.getTableOwner()+ "\".\""+ checked_partition.getPartitionName() + "\"";
						// 目标表名
						String targetName = "\"" + table.getTargetTableOwner()+ "\".\""+ checked_partition.getPartitionName() + "\"";
						
						
						try {
							//判断分区子表是否存在，如果不存在创建
							if(!GreenPlumHelper.checkTableExist(psqldb_target.getConnection(), table.getTargetTableOwner(),checked_partition.getPartitionName())){
								String add_part_sql=GreenPlumHelper.getPartTableCreateSqlBySourceTable_ddl(
										psqldb_source.getConnection(), table.getTableOwner(), checked_partition.getPartitionName(), table.getTargetTableOwner());
								addPartTableData(psqldb_target.getConnection(),
										add_part_sql);
							}
							
							
							truncatePartTableData(
									psqldb_target.getConnection(), targetName,
									checked_partition);
						} catch (SQLException e1) {
							TableTask table_tem = new TableTask();
							table_tem.setTableId(table.getTableId());
							table_tem.setStartDate(new Date());
							table_tem.setEndDate(new Date());
							table_tem.setRetmessage("清除分区子表异常:"
									+ e1.getMessage());
							table_tem.setStatus(5);// 失败
							TableTaskManager.updateTableTask(table_tem);
							logger.error("清除分区子表异常");
							Helper.insertTableErrorInf(task, table, "", "", "",
									0, "清除分区子表异常:" + e1.getMessage());
							continue;
						}

						String query_sql = "SELECT * FROM " + loadName;

						String childStatement = null;
						if (null != checked_partition.getChildStatement()) {
							childStatement = checked_partition
									.getChildStatement();
							childStatement = childStatement.trim();
							if (!"".equals(childStatement)) {
								query_sql = "SELECT * FROM " + loadName
										+ " where " + childStatement; // 分区带where子条件
							}

						}
						tablePaging.setQuerysql(query_sql);
						tablePaging.setCreatedBy(this.users.getUserId());
						tablePaging.setStatus(0);// 默认设置状态：1执行中；2成功；3失败；
						tablePaging.setCreationDate(new Date());
						tablePaging.setLastUpdateDate(new Date());
						tablePaging.setAttribute1(checked_partition
								.getPartitionName());// copy源表
						tablePaging.setAttribute2(checked_partition
								.getPartitionName());// copy目标表
						tpm.insert(tablePaging);
					}
				} else {
					//分区主表
					TablePaging tablePaging = new TablePaging();
					tablePaging.setId(UUIDUtil.getUUID());
					tablePaging.setSeq(i + 1);
					tablePaging.setTableId(table.getTableId());
					tablePaging.setTaskId(task.getId());
					tablePaging.setPagingType(1);// 1=sql
					String loadName = "\"" + table.getTableOwner() + "\".\""
							+ table.getTableName() + "\"";
					String query_sql = "SELECT * FROM " + loadName;
					if (null != table.getExecuteCondition()
							&& !"".equalsIgnoreCase(table.getExecuteCondition()
									.trim())) {
						query_sql = "SELECT * FROM " + loadName + " where "
								+ table.getExecuteCondition();
					}
					tablePaging.setQuerysql(query_sql);
					tablePaging.setCreatedBy(this.users.getUserId());
					tablePaging.setStatus(0);// 默认设置状态：1执行中；2成功；3失败；
					tablePaging.setCreationDate(new Date());
					tablePaging.setLastUpdateDate(new Date());
					tablePaging.setAttribute1(table.getTableName());// copy源表
					tablePaging.setAttribute2(table.getTargetTableName());// copy目标表
					tpm.insert(tablePaging);
				}

			} else {
				//非分区表
				TablePaging tablePaging = new TablePaging();
				tablePaging.setId(UUIDUtil.getUUID());
				tablePaging.setSeq(i + 1);
				tablePaging.setTableId(table.getTableId());
				tablePaging.setTaskId(task.getId());
				tablePaging.setPagingType(1);// 1=sql
				String loadName = "\"" + table.getTableOwner() + "\".\""
						+ table.getTableName() + "\"";
				String query_sql = "SELECT * FROM " + loadName;
				if (null != table.getExecuteCondition()
						&& !"".equalsIgnoreCase(table.getExecuteCondition()
								.trim())) {
					query_sql = "SELECT * FROM " + loadName + " where "
							+ table.getExecuteCondition();
				}
				tablePaging.setQuerysql(query_sql);
				tablePaging.setCreatedBy(this.users.getUserId());
				tablePaging.setStatus(0);// 默认设置状态：1执行中；2成功；3失败；
				tablePaging.setCreationDate(new Date());
				tablePaging.setLastUpdateDate(new Date());
				tablePaging.setAttribute1(table.getTableName());// copy源表
				tablePaging.setAttribute2(table.getTargetTableName());// copy目标表
				tpm.insert(tablePaging);
			}
			// 分页入库 -- on end --

			// 脱敏 加入线程池
			List<TablePaging> paging_list = tpm
					.getTablePagingListByTableIdAndPagingType(table
							.getTableId(), 1);

			// TODO 加入线程池
			for (TablePaging paging : paging_list) {
				// 设置参数
				PostgreSQLProfile profile = new PostgreSQLProfile();
				profile.setThreadNumber(threadCount);// 线程数
				// profile.setSectionLineCount(10000);
				// 分区表名
				String loadName = "\"" + table.getTableOwner() + "\".\""
						+ paging.getAttribute1() + "\"";
				// 目标表名
				String targetName = "\"" + table.getTargetTableOwner()
						+ "\".\"" + paging.getAttribute2() + "\"";

				profile.setLoadTable(loadName);
				// profile.setPartitionExecuted(true);//分区执行
				profile.setLoadTableSql(paging.getQuerysql());

				if ("Y".equalsIgnoreCase(table.getSkipDirtyData())) {
					String dirtyCount = ParamUtil
							.getParamValue("GP_SKIP_DIRTY_COUNT");
					profile.setSkipRowCount(Integer.parseInt(dirtyCount));
				} else {
					profile.setSkipRowCount(2);
				}
				profile.setTargetTable(targetName);
				profile.setErrorTable("product_error");
				Helper helper = new Helper();
				// 获取列名和算法名称的map
				Map<String, String> maskInfo = null;
				Map<String, JavaClassReaderInterface[]> ruleAssignsMap = null;
				try {
					maskInfo = helper.getMaskInfo(table.getTableId());
					ruleAssignsMap = helper.getRuleAssignsMap(LOG_FILE_PATH,
							interfaceUrl, table.getTableId(), threadCount);
				} catch (Exception e) {
					TableTask table_tem = new TableTask();
					table_tem.setTableId(table.getTableId());
					table_tem.setStartDate(new Date());
					table_tem.setEndDate(new Date());
					table_tem.setRetmessage("获取列名或算法名称异常:" + e.getMessage());
					table_tem.setStatus(5);// 失败
					TableTaskManager.updateTableTask(table_tem);
					logger.error("获取列名或算法名称异常");
					Helper.insertTableErrorInf(task, table, "", "", "", 0,
							"获取列名或算法名称异常:" + e.getMessage());
					continue tableTaskList;
				}

				profile.setMaskMethodPairs(maskInfo);
				profile.setMethodPool(ruleAssignsMap);

				// 将任务添加进线程池
				GpToGpThread gpToGpThread = new GpToGpThread(profile,
						psqldb_source, psqldb_target, table, databasecharacter,
						task,paging);
				while (true) {
					if (this.pool.IS_POOL_STOP) {
						break tableTaskList;
					}
					try {
						Thread.sleep(1000);
					} catch (InterruptedException e) {
						e.printStackTrace();
					}
					if (this.pool.taskQueue.size() <= ContantsUtils.QUEUE_SIZE) {
						this.pool.addExecuteTask(gpToGpThread);
						logger.info("GP:" + table.getTableOwner() + "."
										+ table.getTableName() + "脱敏线程" + i
										+ "加入线程池..");
						break;
					}
				}
			}
		}

		// 检查线程池状态
		super.checkTaskState(this.pool, isTaskRun, this.task, isTableTaskRun,
				this.tableTask);

		super.updateHis(this.task, list);// 结束时更新
		// 回收资源
		this.pool.destroyPool();
	}
}