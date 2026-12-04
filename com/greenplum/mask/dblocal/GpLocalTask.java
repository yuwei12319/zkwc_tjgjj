package com.greenplum.mask.dblocal;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;

import org.apache.log4j.Logger;

import beans.JavaClassReaderInterface;

import com.core.mask.DbToDbTask;
import com.core.mask.TableTaskManager;
import com.core.mask.TaskManager;
import com.core.pool.ThreadPool;
import com.core.utils.ContantsUtils;
import com.core.utils.DBUtils;
import com.core.utils.Helper;
import com.core.utils.StringUtils;
import com.greenplum.mask.dbtodb.PostgreSQLDatabase;
import com.greenplum.mask.dbtodb.PostgreSQLProfile;
import com.postgresql.utils.PostgresqlHelper;
import com.zhhr.dao.SourceTargetDefMapper;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.entity.TaskHis;
import com.zhhr.entity.Users;
import com.zhhr.util.SpringUtil;

public class GpLocalTask extends DbToDbTask {

	private static Logger logger = Logger.getLogger(GpLocalTask.class);

	private Task task = null;
	private ThreadPool maskingPool = null;// 脱敏线程
	private ThreadPool copyTaskPool = null;// 复制到临时表的线程池
	@SuppressWarnings("unused")
	private Users users = null;// 用户信息
	private String realPath = null;
	private TableTask table;
	boolean isTaskRun = false; // 任务线程池
	boolean isTableTaskRun = false; // 表任务线程池
	boolean startFlag=false;
	
	public GpLocalTask(ThreadPool localTaskpool, ThreadPool pool,
			Task task, Users users, String realPath,Boolean flag) {
		this.copyTaskPool = localTaskpool;
		this.maskingPool = pool;
		this.task = task;
		this.isTaskRun = true;
		this.users = users;
		this.realPath = realPath;
		this.startFlag=flag;
	}

	public GpLocalTask(ThreadPool localTaskpool, ThreadPool pool,
			Task task, TableTask table, Users users, String realPath) {
		this.copyTaskPool = localTaskpool;
		this.maskingPool = pool;
		this.task = task;
		this.users = users;
		this.realPath = realPath;
		this.table = table;
		this.isTableTaskRun = true;
	}

	/**
	 * 与gp获得连接
	 * @param sourceTargetId
	 * @return
	 */
	public Connection getGPConnection(SourceTargetDef sourceTargetDef) {
		Connection conn =null;
		PostgreSQLDatabase postgreSQLDatabase = new PostgreSQLDatabase(sourceTargetDef.getIpAddress(),sourceTargetDef.getPortNumber().toString(),sourceTargetDef.getDatabaseName(),sourceTargetDef.getDatabaseUser(),sourceTargetDef.getDatabasePassword());
		conn = postgreSQLDatabase.getConnection();
		return conn;
	}


	@Override
	public int getThreadRowNum() {
		return 0;
	}

	@SuppressWarnings("unchecked")
	@Override
	public LinkedList prepareThread(String sourceOwner) {
		return null;
	}
	
	/**
	 * 判断源表是否为空
	 * 空则返回false 
	 * 非空则返回 true
	 * @param conn
	 * @param tableName
	 * @return
	 */
	public boolean isNull (Connection conn,String tableName){
		boolean isNull =false;
		String isNullTableSql = "select count(*) from (select * from  " +tableName+" limit 1 offset 0) t";
		try{
			long count = DBUtils.queryCount(isNullTableSql, conn);
			if(count>=1){
				isNull = true;
			}
		}catch(Exception e){
			e.printStackTrace();
			logger.error("retCode=9064;retMessage="+tableName+"数据量为空:"+e.getMessage());
			return isNull;
		}
		return isNull;
	}
	
	public void run() {
		// 1.初始化资源
		Connection sourceConn = null;
		// 查询只包含脱敏的任务表
		// 2.得到脱敏或迁移表
		List<TableTask> list = null;
		if (isTaskRun) {
			if(startFlag){//重新执行
				list = super.getDisableTableTaskByTaskId(this.task.getId());
			}else{//执行(只执行失败的,但是第一次执行执行所有)
				list = super.getDisableAndFailTableTaskByTaskId(this.task.getId());
				if(null==list || list.size()==0){
					logger.info("全部任务已经执行成功!不再执行!");
					TaskManager.updateTaskStatus(this.task.getId(), 4);
					this.copyTaskPool.destroyPool();
					this.maskingPool.destroyPool();
					TaskManager.taskMap.remove(this.task.getId());
					TaskManager.taskMap.remove(this.task.getId()+ "_1");
					return;
				}
			}
		} else {
			list = super.getTableTaskByTableId(this.table.getTableId());
		}
		
		TaskHis taskHis = null;
		
		if (isTaskRun) {
			// 更新主任务的状态
			TaskManager.updateTaskStatus(this.task.getId(), 3);// 3=执行中
			TaskManager.updateTaskStartDate(this.task.getId(), new Date());
			TaskManager.updateNullTaskEndDate(this.task.getId());// 结束时间先置空
			
			taskHis = super.insertMainHis(this.task);//插入主任务历史记录
		} else if(isTableTaskRun) {
			TableTaskManager.updateTableTaskStatus(table.getTableId(), 3);
			taskHis = super.insertMainHis(this.task);//插入主任务历史记录	
		}
		
		try {
			// 获取源和目标的连接
			SourceTargetDef sourceDef = this.getConnectionInfo(task.getSourceId());
			sourceConn = getGPConnection(sourceDef);
			String table_id = "" ;
			for (TableTask tableTask : list) {
				super.insertBranchHis(taskHis, tableTask);//插入表任务
				String isSysCount = tableTask.getIsSysCount();
				
				if(null == sourceConn || sourceConn.isClosed()){
					logger.error(tableTask.getTableOwner()+"."+tableTask.getTableName()+"源连接为空!重新获取连接!");
					sourceConn = getDbConnection(this.task.getSourceId());
				}
				long sourceCount = PostgresqlHelper.getSourceCount(isSysCount, tableTask.getTableOwner(), tableTask.getTableName(), sourceConn);
				
				table_id = tableTask.getTableId();
				//d.更新表任务状态，开始时间,清空结束时间
				TableTask table_temp = new TableTask();
				table_temp.setTableId(table_id);
				table_temp.setRetmessage(" ");
				table_temp.setSourceCount(sourceCount);
				table_temp.setTargetCount(0L);
				table_temp.setStatus(8);//8等待
				TableTaskManager.updateTableTask(table_temp);
				TableTaskManager.updateNullTableTaskStartDate(table_id);//清空开始时间
				TableTaskManager.updateNullTableTaskEndDate(table_id);//清空结束时间
				
				
				// 获取表名
				String tableName = "\"" + tableTask.getTableOwner() + "\".\""
						+ tableTask.getTableName() + "\"";
				//zxs add 2017-03-16  本地脱敏源表为空则不创建临时表，将表状态改为成功
				boolean isTableNull = isNull(sourceConn,tableName);
				//if中为空表
				if(!isTableNull){
					super.updateTableTaskStatusStartDateEndDate(table_id,"空表",4);
					//修改源数据量
					super.updateSourceCount(table_id);
					continue;
				}
				//zxs add end 2017-03-16  
				// 临时表名
				String tableTmp = "\""+tableTask.getTableOwner() + "\".\"" + StringUtils.getTmpTableName(tableTask.getTableName(), 100)+"\"";
				try {
					// 创建临时表
					String tableSql = tableTask.getCreateTableSql();
					DBUtils.executeSql(tableSql, sourceConn);
				} catch (Exception e) {// 创建临时表失败
					logger.error("retCode=8998;retMessage=创建临时表失败:"
							+ e.getMessage());
					super.updateTableTaskStatusStartDateEndDate(tableTask.getTableId(), "retCode=8998;retMessage=创建临时表失败:"+ e.getMessage(), 5);
					Helper.insertTableErrorInf(task, tableTask,tableTmp, "", "", 0, "创建临时表异常:"+e.getMessage());
					continue;
				}
				// 执行主体
				this.run_copy_table_task(tableTask, task, tableTmp);

			}
			// 4.检查线程池状态(及完成后修改状态)
			super.checkLocalMaskingTaskState(copyTaskPool, maskingPool, isTaskRun, task, isTableTaskRun, table);
			
			super.updateHis(this.task,list);//结束时更新
			
		} catch (Exception e) {
			e.printStackTrace();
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
		// 释放资源
		this.copyTaskPool.destroyPool();
		this.maskingPool.destroyPool();
	}

	/**
	 * copy方式脱敏
	 * @param table2
	 * @param task2
	 * @param tableTmp
	 */
	private void run_copy_table_task(TableTask table, Task task,
			String tableTmp) {

		// 获取源和目标的连接
		SourceTargetDef sourceDef = this.getConnectionInfo(task.getSourceId());
		// 创建源
		PostgreSQLDatabase psqldb_source = new PostgreSQLDatabase(sourceDef
				.getIpAddress(), sourceDef.getPortNumber() + "", sourceDef
				.getDatabaseName(), sourceDef.getDatabaseUser(), sourceDef
				.getDatabasePassword());
		//创建目标(读取到临时表)
		PostgreSQLDatabase psqldb_target = new PostgreSQLDatabase(sourceDef
				.getIpAddress(), sourceDef.getPortNumber() + "", sourceDef
				.getDatabaseName(), sourceDef.getDatabaseUser(), sourceDef
				.getDatabasePassword());
		
		// 获取执行线程数
		Integer threadCount = 1;

		// 获取数据库字符集
		String databasecharacter = sourceDef.getFileCharset();

		// 设置参数
		PostgreSQLProfile profile = new PostgreSQLProfile();
		profile.setThreadNumber(threadCount);// 线程数
		// 源表名
		String loadName = "\"" + table.getTableOwner() + "\".\""
				+ table.getTableName() + "\"";

		profile.setLoadTable(loadName);
		// profile.setPartitionExecuted(true);//分区执行 
		profile.setLoadTableSql("select * from "+loadName);
		if ("Y".equalsIgnoreCase(table.getSkipDirtyData())) {
			profile.setSkipRowCount(100);
		} else {
			profile.setSkipRowCount(2);
		}
		profile.setTargetTable(tableTmp);//复制数据到临时表
		profile.setErrorTable("product_error");
		profile.setMaskMethodPairs(new HashMap<String, String>());
		profile.setMethodPool(new HashMap<String, JavaClassReaderInterface[]>());
		// 将任务添加进线程池
		GpLocalCopyThread pgToPgThread = new GpLocalCopyThread(profile,
				psqldb_source, psqldb_target, table, databasecharacter,
				task,maskingPool,tableTmp,this.realPath);
		while (true) {
			if (this.copyTaskPool.IS_POOL_STOP) {
				break;
			}
			try {
				Thread.sleep(1000);
			} catch (InterruptedException e) {
				e.printStackTrace();
			}
			if (this.copyTaskPool.taskQueue.size() <= ContantsUtils.QUEUE_SIZE) {
				this.copyTaskPool.addExecuteTask(pgToPgThread);
				logger.info("PG:" + table.getTableOwner() + "."
								+ table.getTableName() + "脱敏线程加入线程池..");
				break;
			}
		}
	}

	/**
	 * 获取源和目标的信息
	 * @param sourceTargetId
	 * @return
	 */
	public SourceTargetDef getConnectionInfo(String sourceTargetId) {
		SourceTargetDefMapper stdm = (SourceTargetDefMapper) SpringUtil
				.getBean("sourceTargetDefMapper");
		SourceTargetDef std = stdm.selectByPrimaryKey(sourceTargetId);
		return std;
	}
	
	@Override
	public Connection getDbConnection(String sourceTargetId) {
		return null;
	}

}