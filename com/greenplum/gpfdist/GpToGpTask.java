package com.greenplum.gpfdist;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentLinkedQueue;

import org.apache.log4j.Logger;
import org.comet4j.core.CometContext;
import org.comet4j.core.CometEngine;

import beans.JavaClassReaderInterface;

import com.core.mask.DbToDbTask;
import com.core.mask.TableTaskManager;
import com.core.mask.TaskManager;
import com.core.pool.ThreadPool;
import com.core.utils.DBUtils;
import com.core.utils.Helper;
import com.greenplum.mask.dbtodb.PostgreSQLDatabase;
import com.greenplum.mask.dbtodb.PostgreSQLProfile;
import com.greenplum.utils.GreenPlumHelper;
import com.greenplum.utils.JSchUtils;
import com.jcraft.jsch.JSchException;
import com.zhhr.dao.SourceTargetDefMapper;
import com.zhhr.dao.TablePagingMapper;
import com.zhhr.dao.TablePartitionTaskMapper;
import com.zhhr.dao.TableTaskMapper;
import com.zhhr.dao.TaskMapper;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.TablePaging;
import com.zhhr.entity.TablePartitionTask;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.entity.TaskHis;
import com.zhhr.entity.Users;
import com.zhhr.util.HttpUtils;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.SpringUtil;
import com.zhhr.util.UUIDUtil;

public class GpToGpTask extends DbToDbTask {

	private static Logger logger = Logger.getLogger(GpToGpTask.class);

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
		SourceTargetDefMapper stdm = (SourceTargetDefMapper) SpringUtil.getBean("sourceTargetDefMapper");
		SourceTargetDef std = stdm.selectByPrimaryKey(sourceTargetId);
		return std;
	}

	public LinkedList<?> prepareThread(String source_Owner) {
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
						+ tableTask.getTargetTableName() + "\"" + " CASCADE";
				logger.info("drop_sql=" + drop_sql);
				st_target_create.execute(drop_sql);
				logger.info("sql_create=" + sql_create);
				st_target_create.execute(sql_create);
			}

		} else {
			// 没有目标表的情况下直接创建
			logger.info("sql_create=" + sql_create);
			st_target_create.execute(sql_create);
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
	public void truncateTableData(Connection targetConn, Task task,TableTask tableTask) throws SQLException {
		// 清除目标：1清除；2不清除
		if (null != tableTask.getSubcategory()&& "Y".equalsIgnoreCase(tableTask.getSubcategory())) {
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
		if (null != checked_partition.getType()&& "Y".equalsIgnoreCase(checked_partition.getType())) {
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
			String interfaceUrl, String gp_external_path, String gp_gpfdist_ip,String gp_file_server_ip,
			String gp_file_server_user_password,
			String gp_file_server_user_name, Integer gp_file_server_sftp_port,
			Integer gp_gpfdist_port) {
		GreenPlumHelper gpHelper = new GreenPlumHelper();
		addTask: for (int i = 0; i < paging_list.size(); i++) {
			String path = gp_source_file_path + this.task.getTaskNo() + "/"
					+ tableTask.getTableOwner() + "/"
					+ paging_list.get(i).getAttribute1() + "/";
			// 删除
			GreenPlumHelper.deleteLocalFileByPath(path);
			GpToFileThread gpToFileThread = new GpToFileThread(copy_pool,
					mask_pool, users, profiles.get(i), psqldb_source,
					psqldb_target, tableTask, databasecharacter, task,
					paging_list.get(i), path, interfaceUrl, gp_external_path,
					gp_gpfdist_ip,gp_file_server_ip, gp_file_server_user_password,
					gp_file_server_user_name, gp_file_server_sftp_port,
					gp_gpfdist_port);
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
				//if (this.copy_pool.taskQueue.size() <= ContantsUtils.QUEUE_SIZE) {
				//由于落文件线程线程数比较小。ContantsUtils.QUEUE_SIZE 默认为50,会造成表任务执行时间比较长
				if (this.copy_pool.taskQueue.size() <= this.copy_pool.getMAX_POOL_SIZE()*2) {
					// 0.检查任务要求和执行的条件
					logger.info("检查落地文件空间要求");
					gpHelper.checkDirectoryFreeSize();// 落文件前检查文件夹剩余空间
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
	 * 获取分区表的分区名
	 * 
	 * @param targetConn
	 * @param tableTask
	 * @return List<String>
	 */
	private List<String> getTablePartitionNames(Connection sourceConn,
			String  tableOwner,String tableName) {
		List<String> tablePartitions = new ArrayList<String>();
		Statement st = null;
		ResultSet rst = null;
		Helper helper = new Helper();
		String sql = helper.getSqlByActivityKey("GREENPLUM",
				"GET_TABLE_PARTITIONS_NAME");
		sql = sql.replace("$OWNER", tableOwner).replace(
				"$TABLENAME", tableName);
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
	 * 
	 * @param targetConn
	 * @param tableTask
	 * @return List<String>
	 */
	private List<String> getTableColumns(Connection sourceConn,String tableOwner,String tableName
			) {
		List<String> tableStructures = new ArrayList<String>();
		Statement st = null;
		ResultSet rst = null;
		Helper helper = new Helper();
		String sql = helper.getSqlByActivityKey("GREENPLUM",
				"CET_TABLE_COLUMNS_TYPES");
		sql = sql.replace("$OWNER", tableOwner).replace(
				"$TABLENAME", tableName);
		// logger.info("查询表结构信息："+sql);
		try {
			st = sourceConn.createStatement();
			rst = st.executeQuery(sql);
			while (null != rst && rst.next()) {
				String column_id = rst.getString("column_id");
				String column_name = rst.getString("column_name");
				String data_type = rst.getString("data_type");
				Integer data_length = rst.getInt("data_length");
				tableStructures.add(column_id + column_name + data_type
						+ data_length);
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
	 * 对比源表跟二源库中目标表的表结构是否相同：对比包括：字段顺序，字段名称，字段类型，字段长度 0:表示数据结构没有发生变化
	 * 
	 * @param sourceConn
	 * @param tctm
	 * @param tableTask
	 * @throws int
	 */
	private boolean checkTableColumns(Connection sourceConn,Connection targetConn, TableTask tableTask) {
		//从源获取列
		List<String> sourceCols = getTableColumns(sourceConn, tableTask.getTableOwner(),tableTask.getTableName());
		//从目标获取列
		List<String> targetCols = getTableColumns(targetConn, tableTask.getTargetTableOwner(),tableTask.getTargetTableName());
		
		if (sourceCols.containsAll(targetCols)
				&& targetCols.containsAll(sourceCols)) {
			return false;
		} else {
			logger.error(tableTask.getTableOwner() + "."+ tableTask.getTableName() + "源表结构发生变化!");
			TableTask tableTask_err = new TableTask();
			tableTask_err.setTableId(tableTask.getTableId());
			tableTask_err.setStatus(5);// 5=失败
			tableTask_err.setStartDate(new Date());
			tableTask_err.setEndDate(new Date());
			tableTask_err.setRetmessage("源表结构发生变化!");
			TableTaskManager.updateTableTask(tableTask_err);
			return true;
		}
	}

	/**
	 * 对比源跟二源库中目标表的表分区是否相同 0:表示数据结构没有发生变化
	 * 
	 * @param sourceConn
	 * @param tptm
	 * @param tableTask
	 * @return boolean
	 */
	private boolean checkTablePartitions(Connection sourceConn,Connection targetConn,
			 TableTask tableTask) {
		// 获取二源库中的表结构信息
		if ("Y".equals(tableTask.getPartitionTable())) {
			
			List<String> sourceTablePars = getTablePartitionNames(sourceConn,tableTask.getTableOwner(),tableTask.getTableName());
			List<String> targetTablePars = getTablePartitionNames(targetConn,tableTask.getTargetTableOwner(),tableTask.getTargetTableName());

			if (sourceTablePars.containsAll(targetTablePars)) {
				return false;
			} else {
				logger.error(tableTask.getTableOwner() + "."
						+ tableTask.getTableName() + "源表与目标表分区不同!");
				TableTask tableTask_err = new TableTask();
				tableTask_err.setTableId(tableTask.getTableId());
				tableTask_err.setStatus(5);// 5=失败
				tableTask_err.setStartDate(new Date());
				tableTask_err.setEndDate(new Date());
				tableTask_err.setRetmessage("源表与目标表分区不同!");
				TableTaskManager.updateTableTask(tableTask_err);
				return true;
			}
		} else {
			return false;
		}
	}

	/**
	 * 判断 ip服务是否开启
	 * 
	 * @param host
	 * @param port
	 * @return
	 */
	private boolean isHostConnectable(String host, int port) {
		Socket socket = new Socket();
		try {
			socket.connect(new InetSocketAddress(host, port));
		} catch (IOException e) {
			logger.error(String.format("脱敏服务器连接gpfdist[%s]失败！", host+" "+port));
			e.printStackTrace();
			return false;
		} finally {
			try {
				socket.close();
			} catch (IOException e) {
			}
		}
		return true;
	}
/***
 * 检查gpfdist 服务是否开启
 * @param tableTask
 * @param ip
 * @param port
 * @return
 */
	private boolean checkGpfdistServiceOpen(TableTask tableTask, String ip,
			int port) {
		boolean isHostConnectable = isHostConnectable(ip, port);
		if (isHostConnectable) {
			return true;
		} else {
			logger.error("使用gpfdist方式脱敏，gpfdist服务未开启!");
			TableTask tableTask_err = new TableTask();
			tableTask_err.setTableId(tableTask.getTableId());
			tableTask_err.setStatus(5);// 5=失败
			tableTask_err.setStartDate(new Date());
			tableTask_err.setEndDate(new Date());
			tableTask_err.setRetmessage("使用gpfdist方式脱敏，" + ip + ":" + port+ " gpfdist服务未开启!");
			TableTaskManager.updateTableTask(tableTask_err);
			return false;
		}
	}
	/***
	 *  增加目标分区
	 * @param conn
	 * @param sql
	 */
	private  void addTargetPartition(Connection conn,String sql) {
		Statement st = null;
		try {
			st = conn.createStatement();
			logger.info(String.format("增加目标表分区[%s]", sql));
			st.execute(sql);
		} catch (SQLException e) {
			logger.error(String.format("增加目标表分区异常[%s]", sql));
			e.printStackTrace();
		}finally {
			try {
				if (null != st) {
					st.close();
				}
				
			} catch (SQLException e) {
				e.printStackTrace();
			}
		}
	}
	/***
	 *  获取创建分区语句
	 * @param conn
	 * @param tableOwner
	 * @param tableName
	 * @param targetOwner
	 * @return
	 */
	private HashMap<String,String> getCreatePartitionsSql(Connection conn, String tableOwner,String tableName,String targetOwner){
		HashMap<String,String> partitionMap=new HashMap<String,String>();
		Statement st = null;
		ResultSet rst = null;
		Helper helper = new Helper();
		String sql = helper.getSqlByActivityKey("GREENPLUM","GET_CREATE_PARTITION_SQL");
		sql = sql.replace("$OWNER", tableOwner).replace("$TABLENAME", tableName).replace("$TARGETOWNER", targetOwner);
		try {
			st = conn.createStatement();
			rst = st.executeQuery(sql);
			while (null != rst && rst.next()) {
				String partition_name = rst.getString("partition_name");
				String partition_altersql = rst.getString("partition_altersql");
				partitionMap.put(partition_name, partition_altersql);
			}
		} catch (SQLException e) {
			logger.error(String.format("[%s]gp获取分区表信息异常",sql));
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
		return  partitionMap;
	}
	/***
	 *  检查目标分区，自动创建目标分区
	 * @param sourceConn
	 * @param targetConn
	 * @param tableTask
	 */
    private void autoCreatePartition(Connection sourceConn,Connection targetConn,
			 TableTask tableTask) {
    	HashMap<String,String> lackPartitionMap=new HashMap<String,String>();
    	//从源中获取分区表列表
    	HashMap<String,String> soucePartMap=getCreatePartitionsSql(sourceConn,tableTask.getTableOwner(),tableTask.getTableName(),tableTask.getTargetTableOwner());
    	//从目标获取分区表列表
    	HashMap<String,String> targetPartMap=getCreatePartitionsSql(targetConn,tableTask.getTargetTableOwner(),tableTask.getTargetTableName(),tableTask.getTargetTableOwner());
    	//对比分区表中差异
    	for (Entry<String, String> entry:soucePartMap.entrySet()) {
    		String key=entry.getKey();
    		if(!targetPartMap.containsKey(key)) {
    			lackPartitionMap.put(key, entry.getValue());
    		}
    	}
    	//创建目标分区
    	for(Entry<String, String> entry:lackPartitionMap.entrySet()) {
    		String  sql=entry.getValue();
    		addTargetPartition(targetConn,sql);
    	}
    }
	public void run() {

		String gp_source_file_path = ParamUtil.getParamValue("GP_SOURCE_FILE_PATH");
		String gp_external_path = ParamUtil.getParamValue("GP_EXTERNAL_PATH");// gpfdist 路径
		String gp_check_table_structure = ParamUtil.getParamValue("GP_CHECK_TABLE_STRUCTURE");
		String gp_file_server_ip = ParamUtil.getParamValue("GP_FILE_SERVER_IP");//gpfdist 服务器的ip
		String gp_file_server_user_password = ParamUtil.getParamValue("GP_FILE_SERVER_USER_PASSWORD");
		String gp_file_server_user_name = ParamUtil.getParamValue("GP_FILE_SERVER_USER_NAME");
		Integer gp_file_server_sftp_port = Integer.valueOf(ParamUtil.getParamValue("GP_FILE_SERVER_SFTP_PORT"));//gpfdist 服务器 sftp的端口
		Integer gp_gpfdist_port = Integer.valueOf(ParamUtil.getParamValue("GP_GPFDIST_PORT"));//gpfdist 服务的端口
		String gp_gpfdist_ip = ParamUtil.getParamValue("GP_GPFDIST_IP");//gpfdist 服务的ip
		String log_file_path = ParamUtil.getParamValue("LOG_FILE_PATH");
		String interfaceUrl = this.realPath + "/WEB-INF/classes/beans/";// set算法接口的路径
		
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
		//TableColumnsTaskMapper tctm = (TableColumnsTaskMapper) SpringUtil.getBean("tableColumnsTaskMapper");
		// 1.得到脱敏或迁移表
		List<TableTask> list = null;
		if (isTaskRun) {
			if (startFlag) {// 重新执行
				list = super.getDisableTableTaskByTaskId(this.task.getId());
			} else {// 执行(只执行失败的,但是第一次执行执行所有)
				list = super.getDisableAndFailTableTaskByTaskId(this.task.getId());
				if (null == list || list.size() == 0) {
					logger.info("全部任务已经执行成功!不再执行!");
					TaskManager.updateTaskStatus(this.task.getId(), 4);
					this.mask_pool.destroyPool();
					this.copy_pool.destroyPool();
					TaskManager.taskMap.remove(this.task.getId());
					return;
				}
			}
			
			//shell命令的输入参数表 执行
			if(null != task.getBusinessChannel() && !"".equals(task.getBusinessChannel())){
				list = task.getTableTasks();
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
		//SourceTargetDefMapper source = (SourceTargetDefMapper) SpringUtil.getBean("sourceTargetDefMapper");
		//SourceTargetDef sourceTargetDef = source.selectByPrimaryKey(this.task.getSourceId());
		//String databasecharacter = sourceTargetDef.getFileCharset();
		
		
		TablePagingMapper tpm = (TablePagingMapper) SpringUtil.getBean("tablePagingMapper");

		//int i = 0;
		//tableTaskList: for (TableTask table : list) {}
		try {
		// 执行表任务
		runTask(taskHis, psqldb_source, psqldb_target, sourceDef, targetDef, tpm,
				tptm, threadCount, log_file_path, interfaceUrl,
				 gp_gpfdist_ip,  gp_gpfdist_port,  gp_check_table_structure,
				 gp_source_file_path,  gp_external_path, gp_file_server_ip,
					gp_file_server_user_password,  gp_file_server_user_name,
				 gp_file_server_sftp_port
				);
	
		// 检查线程池状态
		// super.checkTaskState(this.pool, isTaskRun, this.task,
		// isTableTaskRun,this.tableTask);
		// 2个线程池
		super.checkPoolState(this.copy_pool);
		super.checkPoolState(this.mask_pool);
		//用户行为日志记录
		//UbLogUtils.insertUbLog(users,isTableTaskRun?tableTask.getTableId():task.getId(),isTableTaskRun);
		
		} catch (Exception e) {
			e.printStackTrace();
		} finally {
			String local_temp_path = null;
			CometEngine cometEngine= CometContext.getInstance().getEngine();
			// 更新状态
			if (isTaskRun) {
				TaskManager.taskMap.remove(task.getId());
				TaskManager.taskMap.remove(task.getId() + "_1");
				TaskManager.updateTaskEndDate(task.getId(), new Date());
				//判断是否是在web下执行
				
				// 删除表落地的全部临时文件
				local_temp_path = gp_source_file_path + this.task.getTaskNo();// 文件夹路径
				// 删除表脱敏后的全部临时文件
				String gp_gpfdist_path = gp_external_path + this.task.getTaskNo()+ "/";// 文件夹路径
//				if(cometEngine!=null){
//					try {
//						JSchUtils jSchUtils = new JSchUtils(gp_file_server_user_name,gp_file_server_user_password, gp_file_server_ip,gp_file_server_sftp_port);
//						jSchUtils.rm(gp_gpfdist_path);
//						logger.info(gp_gpfdist_path+" 删除文件服务器文件成功！");
//						jSchUtils.close();
//					} catch (JSchException e) {
//						e.printStackTrace();
//					}
//				}
			}
			if (isTableTaskRun) {
				TableTaskManager.tableTaskMap.remove(tableTask.getTableId());
				TableTaskManager.tableTaskMap.remove(tableTask.getTableId() + "_1");
				// 删除表落地的全部临时文件
				local_temp_path = gp_source_file_path + this.task.getTaskNo() + "/"
						+ tableTask.getTableOwner() + "/"
						+ tableTask.getTableName();// 文件夹路径
			}

			GreenPlumHelper.deleteLocalFileByPath(local_temp_path);
			
		}
		
		super.updateHis(this.task, list);
		// 回收资源
		super.updateTaskStatus(task);// 更新任务状态
		
		
		this.copy_pool.destroyPool("落地线程池资源回收完成!");
		this.mask_pool.destroyPool("脱敏线程池资源回收完成!");
		
		TaskMapper taskMapper = (TaskMapper) SpringUtil.getBean("taskMapper");
		//3 执行中
				if(taskMapper.selectByPrimaryKey(task.getId()).getStatus()!=3){
					// 删除表落地的全部临时文件
					//String local_temp_path = gp_source_file_path + this.task.getTaskNo();// 文件夹路径
					// 删除表脱敏后的全部临时文件
					String gp_gpfdist_path = gp_external_path + this.task.getTaskNo()+ "/";// 文件夹路径

					try {
						JSchUtils jSchUtils = new JSchUtils(gp_file_server_user_name,gp_file_server_user_password, gp_file_server_ip,gp_file_server_sftp_port);
						jSchUtils.rm(gp_gpfdist_path);
						logger.info(gp_gpfdist_path+" 删除文件服务器文件成功！");
						jSchUtils.close();
					} catch (JSchException e) {
						//e.printStackTrace();
						logger.error(gp_gpfdist_path+"清空目录发生异常："+e.getMessage());
					}
				}
	}
	
	private boolean runTableTask(int i,TableTask table, TaskHis taskHis, PostgreSQLDatabase psqldb_source, PostgreSQLDatabase psqldb_target,
			SourceTargetDef sourceDef, SourceTargetDef targetDef, TablePagingMapper tpm,TablePartitionTaskMapper tptm,int threadCount,String log_file_path,String interfaceUrl,
			String gp_gpfdist_ip, int gp_gpfdist_port,final String gp_check_table_structure,
			String gp_source_file_path, String gp_external_path,String gp_file_server_ip,
			String	gp_file_server_user_password, String gp_file_server_user_name,
			Integer gp_file_server_sftp_port
			) {
		boolean label = false;

		// 检查gpfdist是否开启
		if (!checkGpfdistServiceOpen(table, gp_gpfdist_ip, gp_gpfdist_port)) {
			label = true;
			return label;
		}
		//获取源连接
		Connection source_conn=null;
		try {
			source_conn = psqldb_source.getGreenplumConnection();
		} catch (SQLException e) {
			psqldb_source.closeConnection(source_conn);
			TableTask table_tem = new TableTask();
			table_tem.setTableId(table.getTableId());
			table_tem.setStartDate(new Date());
			table_tem.setEndDate(new Date());
			table_tem.setRetmessage("获取数据源连接异常:" + e.getMessage());
			table_tem.setStatus(5);// 失败
			TableTaskManager.updateTableTask(table_tem);
			Helper.insertTableErrorInf(task, table, "", "", "", 0,"获取数据源连接异常：" + e.getMessage());
			logger.error("获取数据源连接异常:" + e.getMessage());
			e.printStackTrace();
			label = true;
			return label;
		}
		//获取目标连接
		Connection target_conn=null;
		try {
			target_conn =psqldb_target.getGreenplumConnection();
		} catch (SQLException e) {
			TableTask table_tem = new TableTask();
			table_tem.setTableId(table.getTableId());
			table_tem.setStartDate(new Date());
			table_tem.setEndDate(new Date());
			table_tem.setRetmessage("获取目标数据库连接异常:" + e.getMessage());
			table_tem.setStatus(5);// 失败
			TableTaskManager.updateTableTask(table_tem);
			Helper.insertTableErrorInf(task, table, "", "", "", 0,"获取目标数据库连接异常：" + e.getMessage());
			logger.error("获取目标数据库连接异常：" );
			e.printStackTrace();
			psqldb_target.closeConnection(target_conn);
			label = true;
			return label;
		}
		
		// 判断源表表结构是否发生变化 若发生变化就把该表置为失败
		if ("Y".equals(gp_check_table_structure)) {
			boolean isChangeCols = checkTableColumns(source_conn, target_conn ,table);
			boolean isChangePars = checkTablePartitions(source_conn, target_conn, table);
			if (isChangeCols || isChangePars) {
				return label;
			}
		}
		
		++i;
		super.insertBranchHis(taskHis, table);// 记录表任务
		// 更新表任务状态，开始时间,清空结束时间
		TableTask table_temp = new TableTask();
		table_temp.setTableId(table.getTableId());
		// table_temp.setStartDate(new Date());
		table_temp.setStatus(8);// 8等待
		table_temp.setTargetCount(0L);// 目标数量设置为0
		TableTaskManager.updateTableTask(table_temp);
		TableTaskManager.updateNullTableTaskStartDate(table.getTableId());// 清空开始时间
		TableTaskManager.updateNullTableTaskEndDate(table.getTableId());// 清空结束时间
		TableTaskManager.updateNullTableTaskRetMessage(table.getTableId());// 清空返回信息
		//Connection target_conn=psqldb_target.getConnection();
		
		try {
			// 创建目标表(根据设置参数清空)
			this.createTargetTableByPara(target_conn,table);
		} catch (SQLException e) {
			TableTask table_tem = new TableTask();
			table_tem.setTableId(table.getTableId());
			table_tem.setStartDate(new Date());
			table_tem.setEndDate(new Date());
			table_tem.setRetmessage("创建目标表异常:" + e.getMessage());
			table_tem.setStatus(5);// 失败
			TableTaskManager.updateTableTask(table_tem);
			//logger.info(e.getSQLState() + "语句执行错误:" + e.getMessage());
			logger.error("创建目标表异常:" + e.getMessage());
			Helper.insertTableErrorInf(task, table, "", "", "", 0,"创建目标表异常:" + e.getMessage());
			e.printStackTrace();
			psqldb_target.closeConnection(target_conn);
			label = true;
			return label;
		}finally{
			
		}

		try {
			// 清空表数据(根据设置参数清空)
			this.truncateTableData(target_conn,this.task, table);
		} catch (Exception e) {
			TableTask table_tem = new TableTask();
			table_tem.setTableId(table.getTableId());
			table_tem.setStartDate(new Date());
			table_tem.setEndDate(new Date());
			table_tem.setRetmessage("清空目标表异常:" + e.getMessage());
			table_tem.setStatus(5);// 失败
			TableTaskManager.updateTableTask(table_tem);
			logger.error("清空目标表异常:" + e.getMessage());
			Helper.insertTableErrorInf(task, table, "", "", "", 0,"清空目标表异常:" + e.getMessage());
			e.printStackTrace();
			psqldb_target.closeConnection(target_conn);
			label = true;
			return label;
		}
		//表结构没有变化，并且是分区表自动创建
		if ("N".equalsIgnoreCase(table.getRebuildTarget())&&"Y".equals(table.getPartitionTable())) {
			autoCreatePartition(source_conn,target_conn,table);
		}
		
		// 统计行数
		try {
			if ("Y".equalsIgnoreCase(ParamUtil.getParamValue("GP_COUNT_SOURCE_NUM"))) {// 统计源表数量
				String sql_count = "select count(1) from " + "\""
						+ table.getTableOwner() + "\".\""
						+ table.getTableName() + "\"";
				long sourceNum = 0l;
				TableTask tableCount = new TableTask();
				tableCount.setTableId(table.getTableId());
				// 查询源表数据量
				long start=System.currentTimeMillis();
				sourceNum = DBUtils.queryCount(sql_count, source_conn);
				logger.info(table.getTableOwner()+"."+table.getTableName()+" 统计源表数量："+sourceNum+" , 统计用时："+(System.currentTimeMillis()-start)/1000.0+" 秒");
				tableCount.setSourceCount(sourceNum);
				TableTaskManager.updateTableTask(tableCount);
			}
		} catch (SQLException e) {
			logger.error(table.getTableOwner()+"."+table.getTableName()+" 获取源表数据量异常！");
			e.printStackTrace();
		}finally{
			psqldb_source.closeConnection(source_conn);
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
						this.truncatePartTableData(target_conn, targetName,checked_partition);
					} catch (SQLException e1) {
						TableTask table_tem = new TableTask();
						table_tem.setTableId(table.getTableId());
						table_tem.setStartDate(new Date());
						table_tem.setEndDate(new Date());
						table_tem.setRetmessage("清除分区子表异常:"+ e1.getMessage());
						table_tem.setStatus(5);// 失败
						TableTaskManager.updateTableTask(table_tem);
						logger.error("清除分区子表异常!");
						Helper.insertTableErrorInf(task, table, "", "", "",0, "清除分区子表异常:" + e1.getMessage());
						e1.printStackTrace();
						//psqldb_target.closeConnection(target_conn);
						continue;
					}finally{
						//psqldb_target.closeConnection(target_conn);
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
					// tablePaging.setUploadState("Y");
					tpm.insert(tablePaging);
				}
				//psqldb_target.closeConnection(target_conn);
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
				// tablePaging.setUploadState("Y");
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
			// tablePaging.setUploadState("Y");
			tpm.insert(tablePaging);
		}
		//关闭数据库连接
		try{
			if (target_conn != null) {
				target_conn.close();
			  }
		}catch(SQLException e){
			e.printStackTrace();
		}finally{
			target_conn=null;
		}
		
		// 分页入库 -- on end --

		// 脱敏 加入线程池
		List<TablePaging> paging_list = tpm.getTablePagingListByTableIdAndPagingType(table.getTableId(), 1);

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
				String dirtyCount = ParamUtil.getParamValue("GP_SKIP_DIRTY_COUNT");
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
				ruleAssignsMap = helper.getRuleAssignsMap(log_file_path,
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
				label = true;
				return label;
			}

			profile.setMaskMethodPairs(maskInfo);
			profile.setMethodPool(ruleAssignsMap);
			profiles.add(profile);
			// 将任务添加进线程池
		}
		// 将任务添加进线程池
		this.addTableLocal(profiles, psqldb_source, psqldb_target, table,
				sourceDef.getFileCharset(), task, paging_list, gp_source_file_path,
				interfaceUrl, gp_external_path, gp_gpfdist_ip,gp_file_server_ip,
				gp_file_server_user_password, gp_file_server_user_name,
				gp_file_server_sftp_port, gp_gpfdist_port);
		// }
		return label;
	
		
	}

	private void runTask(TaskHis taskHis, PostgreSQLDatabase psqldb_source, PostgreSQLDatabase psqldb_target, SourceTargetDef sourceDef,
			SourceTargetDef targetDef, TablePagingMapper tpm,TablePartitionTaskMapper tptm,
		int threadCount,String log_file_path,String interfaceUrl,
			String gp_gpfdist_ip, int gp_gpfdist_port,final String gp_check_table_structure,
			String gp_source_file_path, String gp_external_path,String gp_file_server_ip,
			String	gp_file_server_user_password, String gp_file_server_user_name,
			Integer gp_file_server_sftp_port	
			) throws SQLException {

		TableTaskMapper tableTaskMapper = (TableTaskMapper) SpringUtil.getBean("tableTaskMapper");
		String localIP = HttpUtils.getLocalIP();
		//int table_length = 0;
		int i=0;
		TableTask tableTask = null;
		if (isTaskRun) {
			// 执行，首先执行有IP 地址的表任务
			List<TableTask> failtableTasks = null;
			// 重新执行
			if (startFlag) {
				// ip 制默认值
				tableTaskMapper.updateBathIPByTaskId(this.task.getId(), TEMPIPSTATE);
				logger.info(task.getTaskName() + " 任务重新执行！IP 地址制空");
				//task_logger.info(task.getTaskName() + " 任务重新执行！IP 地址制空");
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
				//boolean label = runTableTask(tableTask, taskHis,  psqldb_source,  psqldb_target, sourceDef, targetDef, tpm);
				boolean label =	runTableTask( i++,tableTask, taskHis,  psqldb_source,  psqldb_target,
						 sourceDef,  targetDef,  tpm, tptm, threadCount, log_file_path, interfaceUrl,
						 gp_gpfdist_ip,  gp_gpfdist_port,  gp_check_table_structure,
						 gp_source_file_path,  gp_external_path, gp_file_server_ip,
							gp_file_server_user_password,  gp_file_server_user_name,
						 gp_file_server_sftp_port);
				if (label) {
					break;
				}
			}
		} else {
			// 单表执行

			if (TEMPIPSTATE.equals(this.tableTask.getAttribute7()) || this.tableTask.getAttribute7() == null) {
				tableTaskMapper.updateIPByTableId(this.tableTask.getTableId(), localIP);
			}
			runTableTask( i,this.tableTask, taskHis,  psqldb_source,  psqldb_target,
					 sourceDef,  targetDef,  tpm, tptm, threadCount, log_file_path, interfaceUrl,
					 gp_gpfdist_ip,  gp_gpfdist_port,  gp_check_table_structure,
					 gp_source_file_path,  gp_external_path, gp_file_server_ip,
						gp_file_server_user_password,  gp_file_server_user_name,
					 gp_file_server_sftp_port
					);
			//runTableTask(this.tableTask, taskHis, sourceConn, targetConn, sourceDef, targetDef, tpm);
		}

	}
}