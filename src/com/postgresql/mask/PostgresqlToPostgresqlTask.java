package com.postgresql.mask;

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
import com.core.utils.ConnectionBroker;
import com.core.utils.ContantsUtils;
import com.core.utils.DBUtils;
import com.core.utils.Helper;
import com.core.utils.UbLogUtils;
import com.postgresql.mask.copy.PostgreSQLDatabase;
import com.postgresql.mask.copy.PostgreSQLProfile;
import com.postgresql.mask.copy.pgtopg.PgToPgThread;
import com.postgresql.utils.PostgresqlHelper;
import com.zhhr.dao.SourceTargetDefMapper;
import com.zhhr.dao.TablePagingMapper;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.TablePaging;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.entity.TaskHis;
import com.zhhr.entity.Users;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.SpringUtil;
import com.zhhr.util.UUIDUtil;
/**
 * 根据分页添加线程到线程池
 * 一张表有N个分页则在线程池中
 * 添加N个线程
 * 
 * 
 * @author wangjunnan
 *
 */
public class PostgresqlToPostgresqlTask extends DbToDbTask {

	Logger logger = Logger.getLogger(PostgresqlToPostgresqlTask.class);

	Task task = null;
	TableTask tableTask = null;
	ThreadPool pool = null;
	Users users = null;

	boolean isTaskRun = false; // 任务线程池
	boolean isTableTaskRun = false; // 表任务线程池
	String realPath = null;
	
	boolean startFlag=false;//启动任务的开关,重启为执行所有任务,启动是执行除了成功之外的
	public PostgresqlToPostgresqlTask(ThreadPool pool, Task task, Users users,String realPath,Boolean flag) {
		this.pool = pool;
		this.task = task;
		this.users = users;
		this.isTaskRun = true;
		this.realPath = realPath;
		this.startFlag=flag;
	}

	public PostgresqlToPostgresqlTask(ThreadPool pool, Task task, TableTask tableTask,Users users,String realPath) {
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
		ConnectionBroker  ob = new ConnectionBroker();
		Connection conn = null;
		try {
			conn = ob.makePostgresqlConnection(sourceTargetId);
		} catch (Exception e) {
			e.printStackTrace();
		}
		return conn;
	}

	@SuppressWarnings("unchecked")
	public LinkedList prepareThread(String source_Owner) {

		return null;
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

	/**
	 * 创建目标表
	 * 
	 * @param targetConn
	 * @param tableTask
	 */
	public void createTargetTableByPara(Connection targetConn,
			TableTask tableTask) {
		try {
			Statement st_target_create = targetConn.createStatement();
			//select count(*) from INFORMATION_SCHEMA.`TABLES`  where TABLE_SCHEMA =''  and  TABLE_NAME=''
			
			String check_target_table = "select count(*) num  from INFORMATION_SCHEMA.TABLES  where TABLE_SCHEMA ='"
					+ tableTask.getTargetTableOwner()
					+ "' and TABLE_NAME='"
					+ tableTask.getTargetTableName() + "'";
			ResultSet rs_check = st_target_create
					.executeQuery(check_target_table);
			String sql_create = tableTask.getCreateTableSql();
			if (null != rs_check && rs_check.next()
					&& (rs_check.getInt("num") > 0)) {
				// 有目标表的情况下
				if ("Y".equalsIgnoreCase(tableTask.getRebuildTarget())) {
					// 重建目标表:N不重建;Y重建',
					// 当目标数据库有目标表清空下，先drop目标表
					String drop_sql = "drop table \""+ tableTask.getTargetTableOwner() + "\".\""+ tableTask.getTargetTableName()+"\"";
					logger.info("删除表"+drop_sql);
					st_target_create.execute(drop_sql);
					logger.info("重新建表"+sql_create);
					st_target_create.execute(sql_create);
				}

			} else {
				// 没有目标表的情况下直接创建
				st_target_create.execute(sql_create);
			}

			rs_check.close();
			st_target_create.close();
		} catch (SQLException e) {
			e.printStackTrace();
		}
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
		if (null != tableTask.getSubcategory() && "Y".equalsIgnoreCase(tableTask.getSubcategory())) {
			
				Statement target_create = targetConn.createStatement();
				String trucate_table = "truncate table \""
						+ tableTask.getTargetTableOwner() + "\".\""
						+ tableTask.getTargetTableName()+"\"" ;
				logger.info("trucate_table:" + trucate_table);
				boolean flag = target_create.execute(trucate_table);
				logger.debug(flag + ":" + flag);
				target_create.close();
			
		}

	}
	
	public void run() {

		TaskHis taskHis = null;
		// 1.初始化资源
		Connection sourceConn = getDbConnection(this.task.getSourceId());
		Connection targetConn = getDbConnection(this.task.getTargetId());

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
					this.pool.destroyPool();
					TaskManager.taskMap.remove(this.task.getId());
					return;
				}
			}
		} else if(isTableTaskRun){
			list = super.getTableTaskByTableId(this.tableTask.getTableId());
		}

		// 3.设置状态及开始时间,结束时间
		if (isTaskRun) {
			TaskManager.updateTaskStatus(this.task.getId(), 3);// 3=执行中
			logger.info("<"+this.task.getTaskName()+"> 开始执行");
			TaskManager.updateTaskStartDate(this.task.getId(), new Date());
			TaskManager.updateNullTaskEndDate(this.task.getId());// 结束时间先置空
			
			taskHis = super.insertMainHis(this.task);//插入主任务历史记录
		} else if(isTableTaskRun) {
			TaskManager.updateTaskStatus(this.task.getId(), 3);//主任务也设置同步为执行中	
			taskHis = super.insertMainHis(this.task);//插入主任务历史记录	
			logger.info("<"+this.tableTask.getTableName()+"> 开始执行");
		}
		String table_id = "" ;
		for (TableTask table : list) {
			super.insertBranchHis(taskHis,table);//记录表任务  
			table_id = table.getTableId();
			//d.更新表任务状态，开始时间,清空结束时间
		
			TableTaskManager.updateNullTableTaskStartDate(table_id);//清空开始时间
			TableTaskManager.updateNullTableTaskEndDate(table_id);//清空结束时间
			try {
				if(null == targetConn || targetConn.isClosed()){
					logger.error(table.getTableOwner()+"."+table.getTableName()+"源连接为空!重新获取连接!");
					targetConn = getDbConnection(this.task.getTargetId());
				}
				// a.创建目标表(根据设置参数创建)
				this.createTargetTableByPara(targetConn, table);
			} catch (SQLException e) {
				TableTask table_temp = new TableTask();
				table_temp.setTableId(table_id);
				table_temp.setStartDate(new Date());
				table_temp.setEndDate(new Date());
				table_temp.setRetmessage("创建目标表异常:"+e.getMessage());
				table_temp.setStatus(5);//失败
				TableTaskManager.updateTableTask(table_temp);
				logger.error("创建目标表异常:"+e.getMessage());
				Helper.insertTableErrorInf(task, table,"", "", "", 0, "创建目标表异常:"+e.getMessage());
				continue;
			}

			// b.清空表数据(根据设置参数清空)
			try{
				this.truncateTableData(targetConn, this.task, table);
			}catch(Exception e){
				TableTask table_temp = new TableTask();
				table_temp.setTableId(table_id);
				table_temp.setStartDate(new Date());
				table_temp.setEndDate(new Date());
				table_temp.setRetmessage("清除目标表异常:"+e.getMessage());
				table_temp.setStatus(5);//失败
				TableTaskManager.updateTableTask(table_temp);
				logger.error("清除目标表异常:"+e.getMessage());
				Helper.insertTableErrorInf(task, table,"", "", "", 0, "清除目标表异常:"+e.getMessage());
				continue;
			}
			

			// c.选择具体业务方法
			String maskWay = table.getMaskWay();
			
			String isSysCount = table.getIsSysCount();
			
			// 获取表名
			String tableName = "\"" + table.getTableOwner() + "\".\"" + table.getTableName() + "\"";
			boolean isTableNull = isNull(sourceConn,tableName);
			//if中为空表
			if(!isTableNull){
				super.updateTableTaskStatusStartDateEndDate(table_id,"retCode=9064;retMessage="+tableName+"数据量为空",4);
				//修改源数据量
				super.updateSourceCount(table_id);
				continue;
			}
			
			// e.执行主体
			List<String> split_sql_list =null;
			
			//子集抽取，获取条件
			String condition = " WHERE 1 = 1 ";
			if(table.getExecuteCondition() != null && !"".equals(table.getExecuteCondition())){
				condition += "AND " + table.getExecuteCondition();
			}
			try {
				if(null == sourceConn || sourceConn.isClosed()){
					logger.error(table.getTableOwner()+"."+table.getTableName()+"源连接为空!重新获取连接!");
					sourceConn = getDbConnection(this.task.getSourceId());
				}
				
				long sourceCount = 0l;
				if(table.getExecuteCondition() != null && !"".equals(table.getExecuteCondition())){
					sourceCount = PostgresqlHelper.getSourceCountByCondition(table.getTableOwner(), table.getTableName(), sourceConn, condition);
				}else{
					sourceCount = PostgresqlHelper.getSourceCount(isSysCount, table.getTableOwner(), table.getTableName(), sourceConn);
				}
				
				TableTask table_temp = new TableTask();
				table_temp.setTableId(table_id);
				table_temp.setRetmessage(" ");
				table_temp.setSourceCount(sourceCount);
				table_temp.setTargetCount(0L);
				table_temp.setStatus(8);//8等待
				TableTaskManager.updateTableTask(table_temp);
				
				try {
					String mark_str = ParamUtil.getParamValue("ROWNUM_MARK");
					long mark = (null==mark_str?0:Long.parseLong(mark_str));
					if(sourceCount>=mark){//进行校验
						boolean compareSpace = Helper.compareSpace(table, task);
						if(!compareSpace){
							TableTask table_error = new TableTask();
							table_error.setTableId(table_id);
							table_error.setStartDate(new Date());
							table_error.setEndDate(new Date());
							table_error.setStatus(5);//8等待
							table_error.setRetmessage("表大小超过表空间的剩余容量!");
							TableTaskManager.updateTableTask(table_error);
							continue;
						}
					}
				} catch (Exception e) {
					logger.error("表空间校验失败!继续执行脱敏任务!"+e.getMessage());
				}
				logger.debug(table.getTableOwner()+"."+table.getTableName()+"分页类型:"+maskWay+"获取分页开始....");
				Long startTime = System.currentTimeMillis();
					if (ContantsUtils.MASK_WAY_PAGING.equalsIgnoreCase(maskWay)) { // 分页
						//子集抽取
						if(table.getExecuteCondition() != null && !"".equals(table.getExecuteCondition())){
							split_sql_list = PostgresqlHelper.getPagingTableSQLByCondition(table.getTableOwner(), table
									.getTableName(), super.getColumns(table
									.getTableId()), table.getSplitNumber(), sourceConn,sourceCount,condition);	
						}else{
							split_sql_list = PostgresqlHelper.getPagingTableSQL(isSysCount,table.getTableOwner(), table
									.getTableName(), super.getColumns(table
											.getTableId()), table.getSplitNumber(), sourceConn,sourceCount);	
						}
					} else if(ContantsUtils.MASK_WAY_PGCOPY.equalsIgnoreCase(maskWay)){//copy方式
						this.run_copy_table_task(table,task,condition);
						continue;
					}else if (ContantsUtils.MASK_WAY_PARTITION
							.equalsIgnoreCase(maskWay)) { // 分区
						
		
					} else if (ContantsUtils.MASK_WAY_BLOCK.equalsIgnoreCase(maskWay)) { // 分块
						
		
					} else if (ContantsUtils.MASK_WAY_SHELL_TOOL
							.equalsIgnoreCase(maskWay)) { // shell工具
		
					}
					
					Long endTime = System.currentTimeMillis();
					logger.debug(table.getTableOwner()+"."+table.getTableName()+"分页类型:"+maskWay+"获取分页结束!用时:"+(endTime-startTime)/1000+"秒");
					
			} catch (SQLException e) {
				e.printStackTrace();
				TableTask table_failure = new TableTask();
				table_failure.setTableId(table.getTableId());
				table_failure.setEndDate(new Date());
				table_failure.setLastUpdatedBy(users.getUserId());
				table_failure.setLastUpdateDate(new Date());
				table_failure.setRetmessage("获取线程分割sql失败："+e.getMessage());
				table_failure.setStatus(5);// 5失败
				TableTaskManager.updateTableTask(table_failure);
				Helper.insertTableErrorInf(task, table,"", "", "", 0, "获取线程分割sql异常:"+e.getMessage());
				continue;
			}
			
			// 删除分页线程记录
			super.deleteTablePagingByTableId(table.getTableId());
			//判断行数是否为零，如果为零则跳过执行
			//if(table.getSourceCount()<=0){//行数
			logger.info(">>脱敏>>::"+(null==split_sql_list || split_sql_list.size()<=0));
			if(null==split_sql_list || split_sql_list.size()<=0){//行数
				TableTask tableTask_end = new TableTask();
				tableTask_end.setTableId(table.getTableId());
				tableTask_end.setStatus(4);// 4=成功
				tableTask_end.setStartDate(new Date());
				tableTask_end.setEndDate(new Date());
				TableTaskManager.updateTableTask(tableTask_end);
				continue;
			}

			//分页sql插入分页表
			TablePagingMapper tpm = (TablePagingMapper) SpringUtil.getBean("tablePagingMapper");
			for(int i=0;i<split_sql_list.size();i++){
				TablePaging tablePaging = new TablePaging();
				tablePaging.setId(UUIDUtil.getUUID());
				tablePaging.setSeq(i+1);
				tablePaging.setTableId(table.getTableId());
				tablePaging.setTaskId(task.getId());
				tablePaging.setPagingType(2);//2=脱敏sql
				tablePaging.setQuerysql(split_sql_list.get(i));
				tablePaging.setCreatedBy(this.users.getUserId());
				tablePaging.setStatus(0);// 默认设置状态：1执行中；2成功；3失败；
				tablePaging.setCreationDate(new Date());
				tablePaging.setLastUpdateDate(new Date());
				tpm.insert(tablePaging);
			}
			
			this.run_table_task(table);

		}

		// 4.检查线程池状态
		super.checkTaskState(pool, isTaskRun, task, isTableTaskRun, tableTask);
		//用户行为日志记录
		UbLogUtils.insertUbLog(users,isTableTaskRun?tableTask.getTableId():task.getId(),isTableTaskRun);
		super.updateHis(this.task,list);//结束时更新
		
		// 4.回收资源
		try {
			if (null != sourceConn && !sourceConn.isClosed()) {
				sourceConn.close();
				sourceConn = null;
			}
			
			if(null != targetConn && !targetConn.isClosed()){
				targetConn.close();
				targetConn = null;
			}
		} catch (SQLException e) {
			e.printStackTrace();
		}

		this.pool.destroyPool();

	}

	/**
	 * copy方式脱敏
	 * @param table
	 * @param condition 
	 * @param task2
	 */
	private void run_copy_table_task(TableTask table, Task task, String condition) {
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
		
		// 获取执行线程数
		Integer threadCount = 1;

		// 获取数据库字符集
		String databasecharacter = sourceDef.getFileCharset();

		String interfaceUrl = this.realPath + "/WEB-INF/classes/beans/";// set算法接口的路径
		String LOG_FILE_PATH = ParamUtil.getParamValue("LOG_FILE_PATH");
		
		// 设置参数
		PostgreSQLProfile profile = new PostgreSQLProfile();
		profile.setThreadNumber(threadCount);// 线程数
		// profile.setSectionLineCount(10000);
		// 分区表名
		String loadName = "\"" + table.getTableOwner() + "\".\""
				+ table.getTableName() + "\"";
		// 目标表名
		String targetName = "\"" + table.getTargetTableOwner()
				+ "\".\"" + table.getTableName() + "\"";

		profile.setLoadTable(loadName);
		// profile.setPartitionExecuted(true);//分区执行 
		profile.setLoadTableSql("select * from "+loadName+condition);

		if ("Y".equalsIgnoreCase(table.getSkipDirtyData())) {
			profile.setSkipRowCount(100);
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
			return;
		}

		profile.setMaskMethodPairs(maskInfo);
		profile.setMethodPool(ruleAssignsMap);

		// 将任务添加进线程池
		PgToPgThread pgToPgThread = new PgToPgThread(profile,
				psqldb_source, psqldb_target, table, databasecharacter,
				task);
		while (true) {
			if (this.pool.IS_POOL_STOP) {
				break;
			}
			try {
				Thread.sleep(1000);
			} catch (InterruptedException e) {
				e.printStackTrace();
			}
			if (this.pool.taskQueue.size() <= ContantsUtils.QUEUE_SIZE) {
				this.pool.addExecuteTask(pgToPgThread);
				logger.info("PG:" + table.getTableOwner() + "."
								+ table.getTableName() + "脱敏线程加入线程池..");
				break;
			}
		}
	}

	/**
	 * 执行表任务
	 * @param tableTask
	 */
	public void run_table_task(TableTask tableTask) {

		    TablePagingMapper tpm = (TablePagingMapper) SpringUtil.getBean("tablePagingMapper");
		    List<TablePaging> list = tpm.getTablePagingListByTableIdAndPagingType(tableTask.getTableId(),2);
		    //查询数据库字符集
			SourceTargetDefMapper source = (SourceTargetDefMapper) SpringUtil.getBean("sourceTargetDefMapper");
			SourceTargetDef sourceTargetDef = source.selectByPrimaryKey(this.task.getSourceId());
			String databasecharacter=sourceTargetDef.getFileCharset();
			
		    for (int i = 0; i < list.size(); i++) {
					TablePaging tablePaging =(TablePaging)list.get(i);
					PostgresqlToPostgresqlThread thread = new PostgresqlToPostgresqlThread(i,pool,task,
							tableTask, task.getSourceId(), tableTask.getTableOwner(), tableTask.getTableName(),
							task.getTargetId(),
							tableTask.getTargetTableOwner(), tableTask
									.getTargetTableName(), tablePaging.getQuerysql(),
							tablePaging.getId(), isTaskRun,this.realPath,databasecharacter);
					
					while(true){
						try {
							Thread.sleep(1000);
						} catch (InterruptedException e) {
							e.printStackTrace();
						}
						if(this.pool.taskQueue.size()<=ContantsUtils.QUEUE_SIZE){
							this.pool.addExecuteTask(thread);
							logger.info("postgresql:"+tableTask.getTableOwner()+"."+ tableTask.getTableName()+"脱敏线程"+i+"加入线程池..");
							break;
						}

						
					}
					

			}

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
}
