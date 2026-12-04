package com.greenplum.advancedMask;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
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
import com.greenplum.mask.dbtodb.PostgreSQLDatabase;
import com.greenplum.mask.dbtodb.PostgreSQLProfile;
import com.greenplum.utils.GreenPlumHelper;
import com.zhhr.dao.SourceTargetDefMapper;
import com.zhhr.dao.TableColumnsTaskMapper;
import com.zhhr.dao.TablePagingMapper;
import com.zhhr.dao.TablePartitionTaskMapper;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.TableColumnsTask;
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
	ThreadPool mask_pool = null;
	ThreadPool copy_pool = null;
	Users users = null;

	boolean isTaskRun = false; // 任务线程池
	boolean isTableTaskRun = false; // 表任务线程池
	String realPath = null;
	boolean startFlag = false;

	public GpToGpTask(ThreadPool copy_pool, ThreadPool mask_pool, Task task,
			Users users, String realPath, Boolean flag) {
		this.copy_pool = copy_pool;
		this.mask_pool = mask_pool;
		this.task = task;
		this.users = users;
		this.isTaskRun = true;
		this.realPath = realPath;
		this.startFlag = flag;
	}

	public GpToGpTask(ThreadPool copy_pool, ThreadPool mask_pool, Task task,
			TableTask tableTask, Users users, String realPath) {
		this.mask_pool = mask_pool;
		this.copy_pool = copy_pool;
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
						+ tableTask.getTargetTableName() + "\"" 
						+ " CASCADE";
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

	public void addTableLocal(List<PostgreSQLProfile> profiles,
			PostgreSQLDatabase psqldb_source, PostgreSQLDatabase psqldb_target,
			TableTask tableTask, String databasecharacter, Task task,
			List<TablePaging> paging_list, String gp_source_file_path,
			String interfaceUrl) {
		GreenPlumHelper gpHelper=	new GreenPlumHelper();
		addTask: for (int i = 0; i < paging_list.size(); i++) {
			String path = gp_source_file_path + this.task.getTaskNo() + "/"
					+ tableTask.getTableOwner() + "/"
					+ paging_list.get(i).getAttribute1() + "/";
			// 删除
			GreenPlumHelper.deleteLocalFileByPath(path);
			GpToFileThread gpToFileThread = new GpToFileThread(copy_pool,
					mask_pool, users, profiles.get(i), psqldb_source,
					psqldb_target, tableTask, databasecharacter, task,
					paging_list.get(i), path, interfaceUrl);
			while (true) {
				if (this.copy_pool.IS_POOL_STOP) {
					logger.info("任务终止，添加线程终止...");
					break addTask;
				}
				try {
					Thread.sleep(1000);

				} catch (InterruptedException e) {
					e.printStackTrace();
				}
				if (this.copy_pool.taskQueue.size() <= ContantsUtils.QUEUE_SIZE) {
					//0.检查任务要求和执行的条件
			        logger.info("检查落地文件空间要求");
			        gpHelper.checkDirectoryFreeSize();//落文件前检查文件夹剩余空间
					this.copy_pool.addExecuteTask(gpToFileThread);
					logger.debug("GP:" + tableTask.getTableOwner() + "."
							+ tableTask.getTableName() + "<>"
							+ paging_list.get(0).getAttribute1() + "落地线程" + i
							+ "加入线程池..");
					break;
				}
			}
		}
	}
	
	/**
	 * gp落文件前检查文件夹剩余空间
	 * @return
	 *//*
	public void checkDirectoryFreeSize(){
		String GP_SOURCE_FILE_PATH = ParamUtil.getParamValue("GP_SOURCE_FILE_PATH");
		File file = new File(GP_SOURCE_FILE_PATH);
		while (true) {
			String GP_CHECK_LAND_DIRECTORY_FREESIZE = ParamUtil.getParamValue("GP_CHECK_LAND_DIRECTORY_FREESIZE");
			String GP_LAND_DIRECTORY_FREESIZE = ParamUtil.getParamValue("GP_LAND_DIRECTORY_FREESIZE");// 单位为g
			long g_freesize = Long.parseLong(GP_LAND_DIRECTORY_FREESIZE);
			try {
				long freeSpace = file.getFreeSpace();
				long b_freesize = g_freesize * 1024 * 1024 * 1024;
				logger.info("== freeSpace="+freeSpace+",g_freesize="+g_freesize+",b_freesize="+b_freesize);
				if (b_freesize > freeSpace && "enable".equalsIgnoreCase(GP_CHECK_LAND_DIRECTORY_FREESIZE)) {
					logger.info("剩余空间"+(freeSpace/1024/1024/1024)+"G,不到"+g_freesize+"G,落文件线程休眠60s");
					Thread.sleep(60 * 1000); // 休眠60s
				} else {
					break;
				}

			} catch (InterruptedException e) {
				e.printStackTrace();
			}
		}
    }*/
	
	
	
	/**
	 * 获取分区表的分区名
	 * @param targetConn
	 * @param tableTask
	 * @return List<String> 
	 */
	private List<String> getTablePartitionNames(Connection sourceConn,TableTask tableTask) {
		List<String> tablePartitions = new ArrayList<String>();
		Statement st = null;
		ResultSet rst = null;
		Helper helper = new Helper();
		String sql = helper.getSqlByActivityKey("GREENPLUM","GET_TABLE_PARTITIONS_NAME");
		sql = sql.replace("$OWNER", tableTask.getTableOwner()).replace("$TABLENAME", tableTask.getTableName());
        //logger.info("查询表结构信息："+sql);
		try {
			st = sourceConn.createStatement();
			rst = st.executeQuery(sql);
			while (null != rst && rst.next()) {
				String partition = rst.getString("partition");
				tablePartitions.add(partition);
			}
		} catch (SQLException e) {
			e.printStackTrace();
		} finally {
			try {
				if (null != rst) {
					rst.close();
				}
				if (null != st) {
					st.close();
				}
			} catch (SQLException e) {
				e.printStackTrace();
			}

		}
		return tablePartitions;
	}
	/**
	 * 获取源的表结构信息
	 * @param targetConn
	 * @param tableTask
	 * @return List<String> 
	 */
	private List<String> getTableColumns(Connection sourceConn,TableTask tableTask) {
		List<String> tableStructures = new ArrayList<String>();
		Statement st = null;
		ResultSet rst = null;
		Helper helper = new Helper();
		String sql = helper.getSqlByActivityKey("GREENPLUM","CET_TABLE_COLUMNS_TYPES");
		sql = sql.replace("$OWNER", tableTask.getTableOwner()).replace("$TABLENAME", tableTask.getTableName());
        //logger.info("查询表结构信息："+sql);
		try {
			st = sourceConn.createStatement();
			rst = st.executeQuery(sql);
			while (null != rst && rst.next()) {
				String column_id = rst.getString("column_id");
				String column_name = rst.getString("column_name");
				String data_type = rst.getString("data_type");
				Integer data_length = rst.getInt("data_length");
				tableStructures.add(column_id+column_name+data_type+data_length);
			}
		} catch (SQLException e) {
			e.printStackTrace();
		} finally {
			try {
				if (null != rst) {
					rst.close();
				}
				if (null != st) {
					st.close();
				}
			} catch (SQLException e) {
				e.printStackTrace();
			}

		}
		return tableStructures;
	}
	/**
	 * 对比源表跟二源库中目标表的表结构是否相同：对比包括：字段顺序，字段名称，字段类型，字段长度
	 * 0:表示数据结构没有发生变化 
	 * @param sourceConn
	 * @param tctm
	 * @param tableTask
	 * @throws int 
	 */
	private boolean checkTableColumns(Connection sourceConn,TableColumnsTaskMapper tctm,TableTask tableTask) {
		List<String> sourceCols = getTableColumns(sourceConn, tableTask);
		List<String> secondSourceCols = new ArrayList<String>();
		
		//获取二源库中的表结构信息
		List<TableColumnsTask> tableColumns = tctm.getTableColumnsTaskListByTableId(tableTask.getTableId());
		for (TableColumnsTask tableColumnsTask : tableColumns) {
			secondSourceCols.add(tableColumnsTask.getSeq()
					+ tableColumnsTask.getColumnName()
					+ tableColumnsTask.getDataType()
					+ tableColumnsTask.getDataLength());
		}
		if (sourceCols.containsAll(secondSourceCols)&& secondSourceCols.containsAll(sourceCols)) {
			return false;
		}else{
			logger.error(tableTask.getTableOwner()+"."+tableTask.getTableName()+"源表结构发生变化!");
			TableTask tableTask_err = new TableTask();
			tableTask_err.setTableId(tableTask.getTableId());
			tableTask_err.setStatus(5);// 5=失败
			tableTask_err.setStartDate(new Date());
			tableTask_err.setEndDate(new Date());
			tableTask_err.setRetmessage("源表结构发生变化!");
			TableTaskManager.updateTableTask(tableTask_err);
			//Helper.insertTableErrorInf(task, tableTask, "", "", "", 0,"源表结构发生变化!");
			return true;
		}
	}
	/**
	 * 对比源跟二源库中目标表的表分区是否相同
	 * 0:表示数据结构没有发生变化 
	 * @param sourceConn
	 * @param tptm
	 * @param tableTask
	 * @return boolean 
	 */
	private boolean checkTablePartitions(Connection sourceConn,TablePartitionTaskMapper tptm,TableTask tableTask) {
		//获取二源库中的表结构信息
		if ("Y".equals(tableTask.getPartitionTable())) {
			List<TablePartitionTask>  tablePartitionTasks= tptm.getCheckedTablePartitionTaskListByTableId(tableTask.getTableId());
			List<String> secondSourceTablePars= new ArrayList<String>();
			for(TablePartitionTask partitionName:tablePartitionTasks){
				secondSourceTablePars.add(partitionName.getPartitionName());
			}
			List<String> sourceTablePars = getTablePartitionNames(sourceConn, tableTask);
			if (sourceTablePars.containsAll(secondSourceTablePars)) {
				return false;
			} else {
				logger.error(tableTask.getTableOwner()+"."+tableTask.getTableName()+"源表与目标表分区不同!");
				TableTask tableTask_err = new TableTask();
				tableTask_err.setTableId(tableTask.getTableId());
				tableTask_err.setStatus(5);// 5=失败
				tableTask_err.setStartDate(new Date());
				tableTask_err.setEndDate(new Date());
				tableTask_err.setRetmessage("源表与目标表分区不同!");
				TableTaskManager.updateTableTask(tableTask_err);
				return true;
			}	
		}else{
			return false;
		}
	}
	
	public void run() {
		
		
		String GP_SOURCE_FILE_PATH = ParamUtil.getParamValue("GP_SOURCE_FILE_PATH");
		String GP_CHECK_TABLE_STRUCTURE = ParamUtil.getParamValue("GP_CHECK_TABLE_STRUCTURE");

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

		TablePartitionTaskMapper tptm = (TablePartitionTaskMapper) SpringUtil.getBean("tablePartitionTaskMapper");
		TableColumnsTaskMapper tctm = (TableColumnsTaskMapper) SpringUtil.getBean("tableColumnsTaskMapper");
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
					this.mask_pool.destroyPool();
					this.copy_pool.destroyPool();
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
			TaskManager.updateTaskStatus(this.task.getId(), 3);// 主任务也设置同步为执行中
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
			// 判断源表表结构是否发生变化 若发生变化就把该表置为失败
			if ("Y".equals(GP_CHECK_TABLE_STRUCTURE)) {
				boolean isChangeCols = checkTableColumns(psqldb_source.getConnection(),tctm, table);
				boolean isChangePars = checkTablePartitions(psqldb_source.getConnection(),tptm, table);
				if (isChangeCols||isChangePars) {
					continue ;
				}
			}
			//else{
			++i;
			super.insertBranchHis(taskHis, table);// 记录表任务
			// 更新表任务状态，开始时间,清空结束时间
			TableTask table_temp = new TableTask();
			table_temp.setTableId(table.getTableId());
			// table_temp.setStartDate(new Date());
			table_temp.setStatus(8);// 8等待
			table_temp.setTargetCount(0L);//目标数量设置为0
			TableTaskManager.updateTableTask(table_temp);
			TableTaskManager.updateNullTableTaskStartDate(table.getTableId());// 清空开始时间
			TableTaskManager.updateNullTableTaskEndDate(table.getTableId());// 清空结束时间
			TableTaskManager.updateNullTableTaskRetMessage(table.getTableId());//清空返回信息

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
				logger.info("源表统计sql >> " + sql_count);
				try {
					sourceNum = DBUtils.queryCount(sql_count, psqldb_source
							.getConnection());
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
					// 分区子表
					for (TablePartitionTask checked_partition : checked_partition_list) {
						TablePaging tablePaging = new TablePaging();
						tablePaging.setId(UUIDUtil.getUUID());
						tablePaging.setSeq(i + 1);
						tablePaging.setTableId(table.getTableId());
						tablePaging.setTaskId(task.getId());
						tablePaging.setPagingType(1);// 1=sql
						// 分区子表名
						String loadName = "\"" + table.getTableOwner()
								+ "\".\""
								+ checked_partition.getPartitionName() + "\"";
						// 目标表名
						String targetName = "\"" + table.getTargetTableOwner()
								+ "\".\""
								+ checked_partition.getPartitionName() + "\"";
						try {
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
						//tablePaging.setUploadState("Y");
						tpm.insert(tablePaging);
					}
				} else {
					// 分区主表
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
					//tablePaging.setUploadState("Y");
					tpm.insert(tablePaging);
				}

			} else {
				// 非分区表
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
				//tablePaging.setUploadState("Y");
				tpm.insert(tablePaging);
			}
			// 分页入库 -- on end --

			// 脱敏 加入线程池
			List<TablePaging> paging_list = tpm
					.getTablePagingListByTableIdAndPagingType(table
							.getTableId(), 1);

			// TODO 加入线程池
			List<PostgreSQLProfile> profiles = new ArrayList<PostgreSQLProfile>();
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
				profiles.add(profile);
				// 将任务添加进线程池
			}
			// 将任务添加进线程池
			this.addTableLocal(profiles, psqldb_source, psqldb_target, table,
					databasecharacter, task, paging_list, GP_SOURCE_FILE_PATH,
					interfaceUrl);
		//}
	}
		// 检查线程池状态
		// super.checkTaskState(this.pool, isTaskRun, this.task,
		// isTableTaskRun,this.tableTask);
		// 2个线程池
		super.checkPoolState(this.copy_pool);
		super.checkPoolState(this.mask_pool);
		// 更新状态
		if (isTaskRun) {
			TaskManager.taskMap.remove(task.getId());
			TaskManager.taskMap.remove(task.getId() + "_1");
			TaskManager.updateTaskEndDate(task.getId(), new Date());
			// 删除表落地的全部临时文件
			String local_temp_path = GP_SOURCE_FILE_PATH
					+ this.task.getTaskNo();// 文件夹路径
			GreenPlumHelper.deleteLocalFileByPath(local_temp_path);
		}
		if (isTableTaskRun) {
			TableTaskManager.tableTaskMap.remove(tableTask.getTableId());
			TableTaskManager.tableTaskMap.remove(tableTask.getTableId() + "_1");

			// 删除表落地的全部临时文件
			String local_temp_path = GP_SOURCE_FILE_PATH
					+ this.task.getTaskNo() + "/" + tableTask.getTableOwner()
					+ "/" + tableTask.getTableName();// 文件夹路径
			GreenPlumHelper.deleteLocalFileByPath(local_temp_path);

		}
		// super.updateHis(this.task, list);// 结束时更新
		super.updateHis(this.task, list);
		// 回收资源
		super.updateTaskStatus(task);// 更新任务状态
		this.copy_pool.destroyPool("落地线程池资源回收完成!");
		this.mask_pool.destroyPool("脱敏线程池资源回收完成!");

	}
}