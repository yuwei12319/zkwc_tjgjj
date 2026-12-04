package com.hive_xh.mask;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Date;
import java.util.LinkedList;
import java.util.List;
import java.net.URI;
import org.apache.log4j.Logger;
import org.comet4j.core.CometContext;
import org.comet4j.core.CometEngine;
import org.apache.hadoop.conf.Configuration;
import org.apache.hadoop.fs.FileSystem;
import com.core.mask.DbToDbTask;
import com.core.mask.TableTaskManager;
import com.core.mask.TaskManager;
import com.core.pool.ThreadPool;
import com.core.utils.ContantsUtils;
import com.core.utils.StringEncrypter.EncryptionException;
import com.hive_xh.bean.HiveSqlBean;

import com.hive_xh.mask.xhthread.XhInsertOverwriteLocalDirectoryThread;
import com.hive_xh.utils.HiveXhBroker;
import com.hive_xh.utils.XhHelper;
import com.hive_xh.utils.XhPartitionsUtil;
import com.zhhr.dao.SourceTargetDefMapper;
import com.zhhr.dao.TablePagingMapper;
import com.zhhr.dao.TableTaskMapper;
import com.zhhr.dao.TaskMapper;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.TablePaging;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.entity.TaskHis;
import com.zhhr.entity.Users;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.SpringUtil;
import com.zhhr.util.TaskHisUtil;
import com.zhhr.util.UUIDUtil;

/**
 * 星环Hive多线程脱敏
 * 
 * @author zcy
 * 
 */
public class XhToXhHiveTask extends DbToDbTask {

	Logger logger = Logger.getLogger(XhToXhHiveTask.class);

	Task task = null;
	TableTask tableTask = null;
	ThreadPool mask_pool = null;
	ThreadPool copy_pool = null;
	Users users = null;

	boolean isTaskRun = false; // 任务线程池
	boolean isTableTaskRun = false; // 表任务线程池
	String realPath = null;

	boolean startFlag = false;// 启动任务的开关,重启为执行所有任务,启动是执行除了成功之外的
	// 监听 chaanel 用于页面刷新
	private static final String ASYN_REFRESH_CHANNEL = "asynRefreshListener";

	public XhToXhHiveTask(ThreadPool copy_pool, ThreadPool mask_pool, Task task,
			Users users, String realPath, Boolean flag) {
		Thread.currentThread().setName("hivetask_" + task.getTaskNo());
		this.mask_pool = mask_pool;
		this.copy_pool = copy_pool;
		this.task = task;
		this.users = users;
		this.isTaskRun = true;
		this.realPath = realPath;
		this.startFlag = flag;
	}

	public XhToXhHiveTask(ThreadPool copy_pool, ThreadPool mask_pool, Task task,
			TableTask tableTask, Users users, String realPath) {
		Thread.currentThread().setName(
				"hivetask_" + task.getTaskNo() + "_table_"
						+ tableTask.getTableNo());
		this.mask_pool = mask_pool;
		this.copy_pool = copy_pool;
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
		HiveXhBroker hb = new HiveXhBroker();
		Connection conn = null;
		try {
			conn = hb.getConnectionBySourceTargetId(sourceTargetId);
		} catch (ClassNotFoundException e) {
			e.printStackTrace();
		} catch (EncryptionException e) {
			e.printStackTrace();
		} catch (SQLException e) {
			e.printStackTrace();
		}
		return conn;
	}

	@SuppressWarnings("unchecked")
	public LinkedList prepareThread(String source_Owner) {

		return null;
	}

	/**
	 * 执行表数据落地
	 * 
	 * @param tableTask
	 */
	public void addTableLocal(TableTask tableTask, String maskWay,
			long sourceCount, String hiveTargetHdfsPath,
			String typeDescription, String tableColumns) {

		TablePagingMapper tpm = (TablePagingMapper) SpringUtil
				.getBean("tablePagingMapper");
		List<TablePaging> list = tpm.getTablePagingListByTableIdAndPagingType(
				tableTask.getTableId(), 1);
		// 查询数据库字符集
		SourceTargetDefMapper source = (SourceTargetDefMapper) SpringUtil
				.getBean("sourceTargetDefMapper");
		SourceTargetDef sourceTargetDef = source.selectByPrimaryKey(this.task
				.getSourceId());
		String databasecharacter = sourceTargetDef.getFileCharset();

		addTask: for (int i = 0; i < list.size(); i++) {
			TablePaging tablePaging = (TablePaging) list.get(i);
			String sourceFileDirPath = tablePaging.getAttribute3();
			String userId = users.getUserId();
			XhInsertOverwriteLocalDirectoryThread thread = new XhInsertOverwriteLocalDirectoryThread(
					i, copy_pool, mask_pool, task, tableTask, task
							.getSourceId(), tableTask.getTableOwner(),
					tableTask.getTableName(), task.getTargetId(), tableTask
							.getTargetTableOwner(), tableTask
							.getTargetTableName(), tablePaging.getQuerysql(),
					tablePaging.getId(), isTaskRun, this.realPath,
					databasecharacter, sourceCount,
					tablePaging.getAttribute1(), tablePaging.getId(),
					hiveTargetHdfsPath, sourceFileDirPath, userId,
					typeDescription, tablePaging, tableColumns,tablePaging.getAttribute3());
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
					this.copy_pool.addExecuteTask(thread);
					logger
							.debug("HIVE:" + tableTask.getTableOwner() + "."
									+ tableTask.getTableName() + "落地线程" + i
									+ "加入线程池..");
					break;
				}

			}

		}

	}

	@SuppressWarnings("unchecked")
	public void run() {

		// 1.初始化资源
		Connection sourceConn = getDbConnection(this.task.getSourceId());
		Connection targetConn = getDbConnection(this.task.getTargetId());

		String HIVE_SOURCE_FILE_PATH = ParamUtil.getParamValue("HIVE_XH_SOURCE_FILE_PATH");
		
		
		// 2.得到脱敏或迁移表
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
					TaskManager.taskMap.remove(this.task.getId());
					return;
				}
			}
		} else if (isTableTaskRun) {
			list = super.getTableTaskByTableId(this.tableTask.getTableId());
		}

		TaskHis taskHis = null;
		TaskMapper tm = (TaskMapper) SpringUtil.getBean("taskMapper");
		TableTaskMapper ttm = (TableTaskMapper) SpringUtil
				.getBean("tableTaskMapper");

		// 3.设置状态及开始时间,结束时间
		if (isTaskRun) {
			TaskManager.updateTaskStatus(this.task.getId(), 3);// 3=执行中
			logger.info("<" + this.task.getTaskName() + "> 开始执行");
			TaskManager.updateTaskStartDate(this.task.getId(), new Date());
			TaskManager.updateNullTaskEndDate(this.task.getId());// 结束时间先置空

			// 记录操作日志===主任务====begin=========
			try {
				taskHis = TaskHisUtil.taskTotaskHis(tm
						.selectByPrimaryKey(this.task.getId()));
				TaskHisUtil.insert(taskHis);
			} catch (Exception e) {
				logger.info("<" + this.task.getTaskName() + "> 记录主任务操作日志失败");
			}
			// ==============end===================

		} else if (isTableTaskRun) {
			TableTaskManager.updateTableTaskStatus(this.tableTask.getTableId(),
					3);
			TaskManager.updateTaskStatus(this.task.getId(), 3);// 主任务也设置同步为执行中
			logger.info("<" + this.tableTask.getTableName() + "> 开始执行");
		}

		String table_id = "";
		TablePagingMapper tpm = (TablePagingMapper) SpringUtil
				.getBean("tablePagingMapper");
		String hiveTargetHdfsPath = ParamUtil
				.getParamValue("HIVE_TARGET_HDFS_PATH");
		
		String targetFilePath = ParamUtil.getParamValue("HIVE_TARGET_HDFS_PATH_PRE") ;
		Configuration targetConf = new Configuration();
		String HIVE_TARGET_HDFS_USER = ParamUtil.getParamValue("HIVE_TARGET_HDFS_USER");
		FileSystem fs =null;
		tableTaskList: for (TableTask table : list) {
			// a.清空落地任务文件夹下内容

			//XhHelper.chmodLocalFilesByPath(HIVE_SOURCE_FILE_PATH);
			
			// 删除表落地的全部临时文件
			String local_temp_path = HIVE_SOURCE_FILE_PATH + "/"
					+ this.task.getTaskNo() + "/" + table.getTableOwner()
					+ "/" + table.getTableName();// 文件夹路径
			XhHelper.deleteLocalFileByPath(local_temp_path);
			
			
			table_id = table.getTableId();
			// b.更新表任务状态，开始时间,清空结束时间
			TableTaskManager.updateNullTableTaskStartDate(table_id);// 清空开始时间
			TableTaskManager.updateNullTableTaskEndDate(table_id);// 清空结束时间
			TableTaskManager.updateTableTaskStartDate(table_id, new Date());// 表开始时间
			// c.选择具体业务方法
			String maskWay = table.getMaskWay();
			// d.创建目标表(根据设置参数创建)
			XhHelper.createTargetTableByPara(targetConn, table, sourceConn);
			// e.清空表数据(根据设置参数清空)
			try {
				fs = FileSystem.get(URI.create(targetFilePath),targetConf, HIVE_TARGET_HDFS_USER);
				XhHelper.truncateTableDataByHdoopCommand(fs,targetConn, this.task, table);
			} catch (Exception e) {
				TableTask table_temp = new TableTask();
				table_temp.setTableId(table_id);
				table_temp.setStartDate(new Date());
				table_temp.setEndDate(new Date());
				// table_temp.setStatus(3);//3执行中
				table_temp.setRetmessage("清除目标表异常:" + e.getMessage());
				// table_temp.setSourceCount(sourceCount);
				table_temp.setStatus(5);// 失败
				TableTaskManager.updateTableTask(table_temp);
				logger.error("清除目标表异常:" + e.getMessage());
				continue;
			}

			String isSysCount = table.getIsSysCount();
			// e.执行主体
			List<HiveSqlBean> split_sql_list = null;

			long sourceCount = 0;

			try {
				sourceCount = XhHelper.getTableCount(isSysCount, table
						.getTableOwner(), table.getTableName(), sourceConn);

				TableTask table_temp = new TableTask();
				table_temp.setTableId(table_id);
				// table_temp.setStartDate(new Date());
				// table_temp.setStatus(3);//3执行中
				table_temp.setRetmessage(" ");
				table_temp.setSourceCount(sourceCount);
				table_temp.setTargetCount(0L);
				table_temp.setStatus(8);// 8等待
				TableTaskManager.updateTableTask(table_temp);
				// =====记录操作日志 表任务 begin======
				try {
					TaskHis tableTaskHis = TaskHisUtil.tableTaskTotaskHis(ttm
							.selectByPrimaryKey(table_id), taskHis);
					TaskHisUtil.insert(tableTaskHis);
				} catch (Exception e) {
					logger.info("<" + this.task.getTaskName()+ "> 插入表任务操作日志失败");
					e.printStackTrace();
				}
				// =========end============
				// 是否为同一集群
				Boolean isCluster = Boolean.valueOf(ParamUtil
						.getParamValue("HIVE_CLUSTER_EQUAL"));
				String hive_pre_localtion = ParamUtil
						.getParamValue("HIVE_PRE_LOCALTION");

				String path_final = hive_pre_localtion.substring(0,
						hive_pre_localtion.length() - 1);
				String target_hdfs_path = "";

				if (isCluster) {
					target_hdfs_path = path_final
							+ XhHelper.getTableLocation(sourceConn, table
									.getTableOwner(), table.getTableName())
							+ "";
				} else {
					// 不同集群目标表跟源表路径相同
					target_hdfs_path = XhHelper.getTableLocation(sourceConn,
							table.getTableOwner(), table.getTableName())
							+ "";
				}

				String tableColumns = XhHelper.getTableColumns(table);// 表查询的列

				// 获取HIVE指定的存储格式
				String HIVE_STORE_FORMAT = ParamUtil.getParamValue("HIVE_STORE_FORMAT");

				// 当sequencefile存储格式时，获取分隔符
				String partSql = "";
				if ("sequencefile".equalsIgnoreCase(HIVE_STORE_FORMAT)) {
					partSql = XhHelper.getTableDelimsPartSql(sourceConn,
							table.getTableOwner(), table.getTableName());
				}
				else if("ORC".equalsIgnoreCase(HIVE_STORE_FORMAT)){
					partSql = " row format delimited fields terminated by '\\001' escaped  by '\\000' ";
				}

				// 删除分页线程记录
				super.deleteTablePagingByTableId(table.getTableId());

				// TODO 落本地文件sql(存入分页表的语句,执行的内容)
				split_sql_list = new XhPartitionsUtil().getInsertLocalSql(
						isSysCount, realPath, sourceConn, table,
						hiveTargetHdfsPath, tableColumns,
						this.task.getTaskNo(), partSql);

				// 分页sql入库
				for (int i = 0; i < split_sql_list.size(); i++) {
					if (this.copy_pool.IS_POOL_STOP) {
						break tableTaskList;
					}
					TablePaging tablePaging = new TablePaging();
					tablePaging.setId(UUIDUtil.getUUID());
					tablePaging.setSeq(i + 1);
					tablePaging.setTableId(table.getTableId());
					tablePaging.setTaskId(task.getId());
					tablePaging.setPagingType(1);// 1=落源sql
					HiveSqlBean bean = split_sql_list.get(i);
					tablePaging.setQuerysql(bean.getSql());
					// logger.info(task.getTaskName() + " HDFS临时目录路径为:"+
					// bean.getTargetTempLocation() + i);
					// HDFS临时目录路径
					tablePaging.setAttribute1(bean.getTargetTempLocation() + i);
					// 分区信息
					tablePaging.setAttribute2(bean.getPartition());
					// 文件所在路径
					tablePaging.setAttribute3(bean.getSourceFileDirPath());
					// 目标hdfs 路径
					String target_hdfs_path_temp = "";
					if ("Y".equals(table.getPartitionTable())) {
						target_hdfs_path_temp = target_hdfs_path + "/"
								+ bean.getPartition_path();
					} else {
						target_hdfs_path_temp = target_hdfs_path;
					}
					tablePaging.setAttribute4(target_hdfs_path_temp);

					tablePaging.setCreatedBy(this.users.getUserId());
					tablePaging.setStatus(0);// 默认设置状态：1执行中；2成功；3失败；
					tablePaging.setCreationDate(new Date());
					tablePaging.setLastUpdateDate(new Date());
					tpm.insert(tablePaging);

					if ("Y".equals(table.getPartitionTable())) {
						// 按选中则进行分区脱敏
						// 如果目标表是分区表更新目标表分区
						String deleteTargetPartitionData = bean.getDeleteTargetPartitionData();
						if (null!=deleteTargetPartitionData && "Y".equalsIgnoreCase(deleteTargetPartitionData)) {
							//根据追加/覆盖 则删除目标分区数据
							XhHelper.deleteHDFSTempFiles(fs,target_hdfs_path_temp);
						}
						XhHelper.addPartitions(targetConn, table, bean.getPartitionParameters(),target_hdfs_path_temp);

					}

				}
				if(null==split_sql_list || split_sql_list.size()==0){
					//当没有迁移或脱敏，修改状态
					TableTask table_completed = new TableTask();
					table_completed.setTableId(tableTask.getTableId());
					table_completed.setEndDate(new Date());
					table_completed.setStatus(4);
					TableTaskManager.updateTableTask(table_completed);
				}
				// 表结构
				String typeDescription = XhHelper
						.getTypeDescription(sourceConn, table.getTableOwner(),
								table.getTableName());
				// 一.数据落地
				this.addTableLocal(table, maskWay, sourceCount,
						hiveTargetHdfsPath, typeDescription, tableColumns);

			} catch (SQLException e) {
				e.printStackTrace();
				TableTask table_failure = new TableTask();
				table_failure.setTableId(table.getTableId());
				table_failure.setEndDate(new Date());
				table_failure.setLastUpdatedBy(users.getUserId());
				table_failure.setLastUpdateDate(new Date());
				table_failure.setRetmessage(e.getMessage());
				table_failure.setStatus(5);// 5失败
				TableTaskManager.updateTableTask(table_failure);
				continue;
			} catch (Exception e) {
				e.printStackTrace();
				TableTask table_failure = new TableTask();
				table_failure.setTableId(table.getTableId());
				table_failure.setEndDate(new Date());
				table_failure.setLastUpdatedBy(users.getUserId());
				table_failure.setLastUpdateDate(new Date());
				table_failure.setRetmessage(e.getMessage());
				table_failure.setStatus(5);// 5失败
				TableTaskManager.updateTableTask(table_failure);
				continue;
			}

		}

		// 2个线程池
		super.checkPoolState(this.copy_pool);
		super.checkPoolState(this.mask_pool);

		// 更新状态
		if (isTaskRun) {
			TaskManager.taskMap.remove(task.getId());
			TaskManager.taskMap.remove(task.getId() + "_1");
			TaskManager.updateTaskEndDate(task.getId(), new Date());
			// 删除表落地的全部临时文件
//			String temp_path = HIVE_SOURCE_FILE_PATH + "/"
//					+ this.task.getTaskNo() + "/" + tableTask.getTableOwner()
//					+ "/" + tableTask.getTableName() + "/*";// 文件夹路径
			// 删除表落地的全部临时文件
			String local_temp_path = HIVE_SOURCE_FILE_PATH + "/"
					+ this.task.getTaskNo();// 文件夹路径
			XhHelper.deleteLocalFileByPath(local_temp_path);
		}
		if (isTableTaskRun) {
			TableTaskManager.tableTaskMap.remove(tableTask.getTableId());
			TableTaskManager.tableTaskMap.remove(tableTask.getTableId() + "_1");

			// 删除表落地的全部临时文件
			String local_temp_path = HIVE_SOURCE_FILE_PATH + "/"
			+ this.task.getTaskNo() + "/" + tableTask.getTableOwner()
			+ "/" + tableTask.getTableName();// 文件夹路径
			XhHelper.deleteLocalFileByPath(local_temp_path);
			/*
			 * //更新结束时间和完成状态 TableTask table_completed = new TableTask();
			 * table_completed.setTableId(tableTask.getTableId());
			 * table_completed.setEndDate(new Date());
			 * table_completed.setStatus(4);
			 * TableTaskManager.updateTableTask(table_completed);
			 */
		}

		super.updateTaskStatus(task);// 更新任务状态
		this.copy_pool.destroyPool("落地线程池资源回收完成!");
		this.mask_pool.destroyPool("脱敏线程池资源回收完成!");

		// 更新操作日志
		try {
			Task ts = tm.selectByPrimaryKey(this.task.getId());
			TaskHis th = TaskHisUtil.taskTotaskHis(ts);
			if (th != null) {

				th.setId(ts.getTaskHisId());
				TaskHisUtil.update(th); // 更新主任务
			}
			List<TableTask> ls = ttm.getTableTaskByTaskId(this.task.getId());
			for (TableTask tt : ls) {// 更新表任务
				TaskHis sth = TaskHisUtil.tableTaskTotaskHis(tt, th);
				sth.setId(tt.getTableHisId());
				TaskHisUtil.update(sth);
			}
		} catch (Exception e1) {
			logger.info("<" + this.task.getTaskName() + "> 更新操作日志失败");
			e1.printStackTrace();
		} finally {
			// 注册监听器
			CometEngine engine = CometContext.getInstance().getEngine();
			engine.sendToAll(ASYN_REFRESH_CHANNEL, true);
			try {
				if (null != sourceConn) {
					sourceConn.close();
					sourceConn = null;
				}
			} catch (SQLException e) {
				e.printStackTrace();
			}
			try {
				if (null != targetConn) {
					targetConn.close();
					targetConn = null;
				}
			} catch (SQLException e) {
				e.printStackTrace();
			}

		}
	}

}