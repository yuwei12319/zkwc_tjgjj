package com.oracle.mask;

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
import java.util.concurrent.ConcurrentLinkedQueue;

import org.apache.log4j.Log4jUtil;
import org.apache.log4j.Logger;

import beans.JavaClassReaderInterface;

import com.core.mask.DbToDbTask;
import com.core.mask.TableTaskManager;
import com.core.mask.TaskManager;
import com.core.pool.ThreadPool;
import com.core.scan.MaskingInfo;
import com.core.utils.ConnectionBroker;
import com.core.utils.ContantsUtils;
import com.core.utils.DBUtils;
import com.core.utils.DbHelper;
import com.core.utils.Helper;
import com.core.utils.StringUtils;
import com.core.utils.UbLogUtils;
import com.oracle.mask.oracle2oracleclient.OracleToOracleExportInsertThread;
import com.oracle.utils.OracleBroker;
import com.oracle.utils.OracleHelper;
import com.zhhr.dao.SourceTargetDefMapper;
import com.zhhr.dao.TableColumnsTaskMapper;
import com.zhhr.dao.TablePagingMapper;
import com.zhhr.dao.TableTaskMapper;
import com.zhhr.dao.TempClientInfoMapper;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.TablePaging;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.entity.TaskHis;
import com.zhhr.entity.TempClientInfo;
import com.zhhr.entity.Users;
import com.zhhr.util.HttpUtils;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.SpringUtil;
import com.zhhr.util.UUIDUtil;

public class OracleToOracleTask extends DbToDbTask {

	Logger logger = Logger.getLogger(OracleToOracleTask.class);
	
	Logger task_logger = null;
	
	Task task = null;
	TableTask tableTask = null;
	ThreadPool pool = null;
	Users users = null;

	boolean isTaskRun = false; // 任务线程池
	boolean isTableTaskRun = false; // 表任务线程池
	String realPath = null;
	String sourceDefId = null;
	String targetDefId = null;
	boolean startFlag=false;//启动任务的开关,重启为执行所有任务,启动是执行除了成功之外的
	public OracleToOracleTask(ThreadPool pool, Task task, Users users,String realPath,Boolean flag) {
		this.pool = pool;
		this.task = task;
		this.users = users;
		this.isTaskRun = true;
		this.realPath = realPath;
		this.startFlag=flag;
		this.sourceDefId =  task.getSourceId();
		this.targetDefId = task.getTargetId();
		task_logger =	Log4jUtil.getLogger("TASK_"+this.task.getId());
	}

	public OracleToOracleTask(ThreadPool pool, Task task, TableTask tableTask,Users users,String realPath) {
		this.pool = pool;
		this.task = task;
		this.tableTask = tableTask;
		this.users = users;
		this.isTableTaskRun = true;
		this.realPath = realPath;
		this.sourceDefId =  task.getSourceId();
		this.targetDefId = task.getTargetId();
		task_logger =	Log4jUtil.getLogger("TASK_"+this.task.getId());
	}

	public int getThreadRowNum() {
		int threadRowNum = 500000;
		return threadRowNum;
	}

	@Override
	public Connection getDbConnection(String sourceTargetId) {
		OracleBroker ob = new OracleBroker();
		Connection conn = ob.getOracleConnById(sourceTargetId);
		
		if(null==conn){
			logger.error("获取数据库连接为空!!!");
			task_logger.error("获取数据库连接为空!!!");
		}
		
		return conn;
	}

	public LinkedList<?> prepareThread(String source_Owner) {
		return null;
	}

	/**
	 * 创建目标表
	 * 
	 * @param targetConn
	 * @param tableTask
	 */
	public boolean createTargetTableByPara(String targetId,
			TableTask tableTask) {
		Connection targetConn = null;
		Statement st_target_create = null;
		ResultSet rs_check = null;
		ConnectionBroker cb = new ConnectionBroker();
		try {
			targetConn = cb.makeOracleConnection(targetId);
			st_target_create = targetConn.createStatement();
			String check_target_table = "select count(*) num from all_all_tables  where owner='"
					+ tableTask.getTargetTableOwner()
					+ "' and table_name='"
					+ tableTask.getTargetTableName() + "'";
			rs_check = st_target_create
					.executeQuery(check_target_table);
			String sql_create = tableTask.getCreateTableSql();
			
			if(null==sql_create){
				logger.error(tableTask.getTargetTableOwner()+"."+tableTask.getTargetTableName() +"建表语句获取为空!");
				task_logger.error(tableTask.getTargetTableOwner()+"."+tableTask.getTargetTableName() +"建表语句获取为空!");
				return false;
			}
			
		//	String[] sql_creates = sql_create.split(new String(new char[] {0x01}));
			String[] sql_creates = sql_create.split(";");
			
			if (null != rs_check && rs_check.next()
					&& (rs_check.getInt("num") > 0)) {
				// 有目标表的情况下
				if ("Y".equalsIgnoreCase(tableTask.getRebuildTarget())) {
					// 重建目标表:N不重建;Y重建',
					// 当目标数据库有目标表清空下，先drop目标表
					String drop_sql = "drop table \""+ tableTask.getTargetTableOwner() + "\".\""+ tableTask.getTargetTableName()+"\"";
					st_target_create.execute(drop_sql);
					
					int i=0;
					for (String string : sql_creates) {
						++i;
						try{
							if(null != string && !"".equals(string.trim())){
								DBUtils.executeSql(string, targetConn);	
							}
							
						}catch(Exception e){
							if(i==1){
								logger.error(tableTask.getTargetTableOwner()+"."+tableTask.getTargetTableName() +"建表失败:",e);
								task_logger.error(tableTask.getTargetTableOwner()+"."+tableTask.getTargetTableName() +"建表失败:",e);
								return false; 
							}
						}
						//st_target_create.execute(string);
					}
					logger.info(tableTask.getTargetTableOwner()+"."+tableTask.getTargetTableName()+"目标表重建成功!");
				}else{
					logger.info(tableTask.getTargetTableOwner()+"."+tableTask.getTargetTableName()+"目标表已存在无需创建!!");
				}

			} else {
				// 没有目标表的情况下直接创建
				int i=0;
				for (String string : sql_creates) {
					
					++i;
					try{
						if(null != string && !"".equals(string.trim())){
							DBUtils.executeSql(string, targetConn);
						}
						
					}catch(Exception e){
						if(i==1){
							logger.error(tableTask.getTargetTableOwner()+"."+tableTask.getTargetTableName() +"建表失败:",e);
							task_logger.error(tableTask.getTargetTableOwner()+"."+tableTask.getTargetTableName() +"建表失败:",e);
							return false; 
							//throw new RuntimeException("建表失败!!");
						}
					}
					//st_target_create.execute(string);
				}
				logger.info(tableTask.getTargetTableOwner()+"."+tableTask.getTargetTableName()+"创建目标表成功!");
			}
			return true;
		} catch (Exception e) {
			logger.error(tableTask.getTargetTableOwner()+"."+tableTask.getTargetTableName() +"建表失败:",e);
			task_logger.error(tableTask.getTargetTableOwner()+"."+tableTask.getTargetTableName() +"建表失败:",e);
			e.printStackTrace();
			return false;
		}finally{
			try {
				if(null!=rs_check){
					rs_check.close();
					rs_check = null;
				}
				if(null!=st_target_create){
					st_target_create.close();
					st_target_create=null;
				}
				if(null!=targetConn){
					targetConn.close();
					targetConn=null;
				}
			} catch (SQLException e) {
				e.printStackTrace();
			}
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
	//	if (null != task.getTruncatetgtdata() && 1 == task.getTruncatetgtdata()) {
		if (null != tableTask.getSubcategory() && "Y".equals(tableTask.getSubcategory()) && tableTask.getRebuildTarget().equals("N")) {
				Statement target_create = targetConn.createStatement();
				String trucate_table = "truncate table \""
						+ tableTask.getTargetTableOwner() + "\".\""
						+ tableTask.getTargetTableName() + "\"";
				logger.debug("trucate_table:" + trucate_table);
				boolean flag = target_create.execute(trucate_table);
				logger.debug(flag + ":" + flag);
				target_create.close();
				
				logger.info(tableTask.getTableOwner()+"."+tableTask.getTableName()+"清空目标表成功!");
			
		}else{
			logger.info(tableTask.getTableOwner()+"."+tableTask.getTableName()+"无需清空目标表!");
		}

	}

	public void run() {

		logger.info("任务["+this.task.getTaskName()+"]开始启动!");
		task_logger.info("任务["+this.task.getTaskName()+"]开始启动!");
		
		// 1.初始化资源
		Connection sourceConn = null;
		sourceConn = getDbConnection(this.task.getSourceId());
		
		logger.info("任务["+this.task.getTaskName()+"]获取源库链接完成!");
		task_logger.info("任务["+this.task.getTaskName()+"]获取源库链接完成!");
		Connection targetConn = null;
		targetConn = getDbConnection(this.task.getTargetId());
		logger.info("任务["+this.task.getTaskName()+"]获取目标库链接完成!");
		task_logger.info("任务["+this.task.getTaskName()+"]获取目标库链接完成!");
		TaskHis taskHis = null;
		// 2.得到脱敏或迁移表
		/*List<TableTask> list = null;
	
		if (isTaskRun) {
			logger.info("执行主任务["+this.task.getTaskName()+"]开始获取子任务们!");
			
			if(null!=this.task.getBusinessChannel() && !this.task.getBusinessChannel().trim().equals("")){
				list = this.task.getTableTasks();
				if(null==list || list.size()==0){
					logger.info("全部任务已经执行成功!不再执行!");
					TaskManager.updateTaskStatus(this.task.getId(), 4);
					this.pool.destroyPool();
					TaskManager.taskMap.remove(this.task.getId());
					return;
				}
			}else{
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
			}
			
			
		} else if(isTableTaskRun){
			logger.info("执行表任务["+this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"]开始!");
			list = super.getTableTaskByTableId(this.tableTask.getTableId());
		}

		logger.info("任务["+this.task.getTaskName()+"]获取子任务们完成,设置任务状态及开始结束时间!");*/
		
		// 3.设置状态及开始时间,结束时间
		if (isTaskRun) {
			
			if(null==sourceConn || null==targetConn){
				
				logger.error(this.task.getTaskName()+"源或目标连接为空!!!");
				task_logger.error(this.task.getTaskName()+"源或目标连接为空!!!");
				TaskManager.updateTaskStatus(this.task.getId(), 5);
				this.pool.destroyPool();
				TaskManager.taskMap.remove(this.task.getId());
				return;
			}
			
			
		//	TaskManager.updateTaskStatus(this.task.getId(), 3);// 3=执行中
			TaskManager.updateTaskMessage(this.task.getId()," ", 3);
			logger.info("<"+this.task.getTaskName()+"> 开始执行");
			task_logger.info("<"+this.task.getTaskName()+"> 开始执行");
			TaskManager.updateTaskStartDate(this.task.getId(), new Date());
			TaskManager.updateNullTaskEndDate(this.task.getId());// 结束时间先置空
			
			taskHis = super.insertMainHis(this.task);//插入主任务历史记录

		} else if(isTableTaskRun) {
			TaskManager.updateTaskStatus(this.task.getId(), 3);//主任务也设置同步为执行中	
			
		/*	if(null!=list && list.size()>=1){
				TableTask table_temp = new TableTask();
				table_temp.setTableId(list.get(0).getTableId());
				table_temp.setStatus(3);//3执行中
				TableTaskManager.updateTableTask(table_temp);
			}*/
			
			taskHis = super.insertMainHis(this.task);//插入主任务历史记录
			logger.info("<"+this.tableTask.getTableName()+"> 开始执行");
			task_logger.info("<"+this.tableTask.getTableName()+"> 开始执行");
		}
		//String table_id = "" ;
		//int status =0;
		//脱敏
		//tableTaskList:for (TableTask table : list) {}
		runTask(  sourceConn, targetConn,taskHis);
		
		// 4.检查线程池状态(及任务结束修改状态)
		logger.info("任务["+this.task.getTaskName()+"]检查线程池开始...");
		task_logger.info("任务["+this.task.getTaskName()+"]检查线程池开始...");
		super.checkTaskState(this.pool, isTaskRun,this.task, isTableTaskRun, this.tableTask);
		//用户行为日志记录
		UbLogUtils.insertUbLog(users,isTableTaskRun?tableTask.getTableId():task.getId(),isTableTaskRun);
		logger.info("任务["+this.task.getTaskName()+"]检查线程池结束!");
		task_logger.info("任务["+this.task.getTaskName()+"]检查线程池结束!");
		
		//super.updateHis(this.task,list);//结束时更新
		// 5.回收资源
		try {
			if (null != sourceConn && !sourceConn.isClosed()) {
				sourceConn.close();
				sourceConn = null;
			}
			
		} catch (SQLException e) {
			logger.error(this.task.getTaskName()+"任务完成!关闭资源异常::",e);
			task_logger.error(this.task.getTaskName()+"任务完成!关闭资源异常::",e);
			e.printStackTrace();
		}
		finally{
			this.pool.destroyPool();
		}
	}
	private void runTask( Connection sourceConn,Connection targetConn,TaskHis taskHis) {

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
				task_logger.info(task.getTaskName() + " 任务重新执行！IP 地址制空");
			} else {
				// 执行
				
			//	if(this.task.getRunMode().trim().equals("N")){//单机
			//		failtableTasks = tableTaskMapper.getFailTableTaskByTaskId(this.task.getId(),null, null);	
			//	}else{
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
				boolean label = runTableTask(tableTask, taskHis, sourceConn,targetConn);
				if (label) {
					break;
				}
			}
		} else {
			// 单表执行

			if (TEMPIPSTATE.equals(this.tableTask.getAttribute7()) || this.tableTask.getAttribute7() == null) {
				tableTaskMapper.updateIPByTableId(this.tableTask.getTableId(), localIP);
			}

			runTableTask(this.tableTask, taskHis, sourceConn,targetConn);
		}

	}	
	
private boolean runTableTask(TableTask table,TaskHis taskHis,Connection sourceConn,Connection targetConn) {
	
	String isPreCount= ParamUtil.getParamValue("ISPRECOUNT");//是否在预处理时获取表count
	
	boolean label = false;
	int status = table.getStatus();
	super.insertBranchHis(taskHis, table);//插入表任务
	String table_id = table.getTableId();
	//d.更新表任务状态，开始时间,清空结束时间
	TableTaskManager.updateNullTableTaskStartDate(table_id);//清空开始时间
	TableTaskManager.updateNullTableTaskEndDate(table_id);//清空结束时间
	
	TableTaskManager.updateNullTableTaskEndDate(table_id);//清空结束时间
	
	TableTaskManager.updatNullTableTaskExecuteCount(table_id);//清空复核数量
	TableTaskManager.updateTableTargetCountByTableId(table_id, 0L);//将目标数据量设置为0
	
	logger.info("任务["+this.task.getTaskName()+"]>>>>>>>>>>更新表状态结束,检查创建目标表开始..");
	task_logger.info("任务["+this.task.getTaskName()+"]>>>>>>>>>>更新表状态结束,检查创建目标表开始..");
	// a.创建目标表(根据设置参数创建)
	boolean createTable = this.createTargetTableByPara(this.task.getTargetId(), table);
	
	logger.info("任务["+this.task.getTaskName()+"]>>>>>>>>>>检查创建目标表["+table.getTargetTableOwner()+"."+table.getTargetTableName()+"]结束,结果:"+createTable);
	task_logger.info("任务["+this.task.getTaskName()+"]>>>>>>>>>>检查创建目标表["+table.getTargetTableOwner()+"."+table.getTargetTableName()+"]结束,结果:"+createTable);
	if(createTable!=true){
		TableTask table_temp = new TableTask();
		table_temp.setTableId(table_id);
		table_temp.setStartDate(new Date());
		table_temp.setEndDate(new Date());
		table_temp.setRetmessage("创建目标表异常!");
		table_temp.setStatus(5);//失败
		TableTaskManager.updateTableTask(table_temp);
		logger.error(table.getTableOwner()+"."+table.getTableName()+"创建目标表异常!");
		task_logger.error(table.getTableOwner()+"."+table.getTableName()+"创建目标表异常!");
		Helper.insertTableErrorInf(task, table,"", "", "", 0, "创建目标表异常");
		//label = true;
		return label;
	}
	logger.info("任务["+this.task.getTaskName()+"]>>>>>>>>>>检查清除目标表["+table.getTargetTableOwner()+"."+table.getTargetTableName()+"]开始..");
	task_logger.info("任务["+this.task.getTaskName()+"]>>>>>>>>>>检查清除目标表["+table.getTargetTableOwner()+"."+table.getTargetTableName()+"]开始..");

	// b.清空表数据(根据设置参数清空)
	try{
		this.truncateTableData(targetConn, this.task, table);
	}catch(Exception e){
		TableTask table_temp = new TableTask();
		table_temp.setTableId(table_id);
		table_temp.setStartDate(new Date());
		table_temp.setEndDate(new Date());
		table_temp.setRetmessage(StringUtils.getRetMessage("清除目标表异常:"+e.getMessage(), 100));
		table_temp.setStatus(5);//失败
		TableTaskManager.updateTableTask(table_temp);
		logger.error("清除目标表异常:",e);
		task_logger.error("清除目标表异常:",e);
		Helper.insertTableErrorInf(task, table,"", "", "", 0, "清除目标表异常"+e.getMessage());
		label = true;
		return label;
	}
	TableTask table_temp = new TableTask();
	table_temp.setTableId(table_id);
	table_temp.setStatus(8);//8等待
	TableTaskManager.updateTableTask(table_temp);
	
	// c.选择具体业务方法
	String maskWay = table.getMaskWay();
	
	String isSysCount = table.getIsSysCount();
	
	// 获取表名
	String tableName = "\"" + table.getTableOwner() + "\".\"" + table.getTableName() + "\"";
	
	logger.info("任务["+this.task.getTaskName()+"]>>>>>>>>>>创建清除目标表结束,脱敏任务开始...判断表是否为空表["+tableName+"]开始!");
	task_logger.info("任务["+this.task.getTaskName()+"]>>>>>>>>>>创建清除目标表结束,脱敏任务开始...判断表是否为空表["+tableName+"]开始!");
	
	boolean isTableNull = false;
	try{
		 isTableNull = isNull(sourceConn,tableName);	
	}catch(Exception e){
		logger.error(table.getTableOwner()+"."+table.getTableName()+"判断源表是否为空异常::",e);
		task_logger.error(table.getTableOwner()+"."+table.getTableName()+"判断源表是否为空异常::",e);
		
		TableTask table_failure = new TableTask();
		table_failure.setTableId(table_id);
		table_failure.setStartDate(new Date());
		table_failure.setEndDate(new Date());
		table_failure.setLastUpdatedBy(users.getUserId());
		table_failure.setLastUpdateDate(new Date());
		table_failure.setRetmessage(StringUtils.getRetMessage("判断源表是否为空异常::"+e.getMessage(), 300));
		table_failure.setStatus(5);// 5失败
		TableTaskManager.updateTableTask(table_failure);
		Helper.insertTableErrorInf(task, table,"", "", "", 0, "判断源表是否为空异常"+e.getMessage());
		return label;
	}
	
	logger.info("任务["+this.task.getTaskName()+"]>>>>>>>>>>判断表是否为空表["+tableName+"]结束!结果[false为空!]:"+isTableNull);
	task_logger.info("任务["+this.task.getTaskName()+"]>>>>>>>>>>判断表是否为空表["+tableName+"]结束!结果[false为空!]:"+isTableNull);
	//if中为空表
	if(!isTableNull){   //true 为空    非true为有值
		super.updateTableTaskStatusStartDateEndDate(table_id,"retCode=9064;retMessage="+tableName+"数据量为空",4);
		//修改源数据量
		super.updateSourceCount(table_id);
		return label;
	}
	
	logger.info("任务["+this.task.getTaskName()+"]>>>>>>>>>>表["+tableName+"]获取执行条件开始..");
	task_logger.info("任务["+this.task.getTaskName()+"]>>>>>>>>>>表["+tableName+"]获取执行条件开始..");
	// e.执行主体
	List<String> split_sql_list =null;
	
	//子集抽取，获取条件
	String condition = " WHERE 1 = 1 ";
	
	String in_condition = null; // 例子:id IN ($CONDITIONS)
	
	if(table.getExecuteCondition() != null && !"".equals(table.getExecuteCondition())){
//	if(table.getExecuteCondition() != null && !"".equals(table.getExecuteCondition()) && (table.getExecuteCondition().trim().indexOf("run_on_hdm")!=0)){
		
		if(table.getExecuteCondition().trim().indexOf("RUN_IN_HDM")>=0){
			in_condition = table.getExecuteCondition().split("RUN_IN_HDM")[1];
		}else{
			condition += "AND " + table.getExecuteCondition();
		}
		
		
	}
	logger.info("任务["+this.task.getTaskName()+"]>>>>>>>>>>表["+tableName+"]获取执行条件结束..条件为:"+condition);
	task_logger.info("任务["+this.task.getTaskName()+"]>>>>>>>>>>表["+tableName+"]获取执行条件结束..条件为:"+condition);
	String cols ="";
	List<String> tempClientList =  null;//银华基金白名单字段
	String columnName = null;//银华基金白名单列名
	List<String> sqlList = null;//银华基金白名单IN条件
	try {
		long sourceCount =0L;
		try{
			
				if(null == sourceConn || sourceConn.isClosed()){
					logger.error(table.getTableOwner()+"."+table.getTableName()+"源连接为空!重新获取连接!");
					task_logger.error(table.getTableOwner()+"."+table.getTableName()+"源连接为空!重新获取连接!");
					sourceConn = getDbConnection(this.task.getSourceId());
					logger.info("重新获取链接");
					task_logger.info("重新获取链接");
				}
			
			logger.info("任务["+this.task.getTaskName()+"]>>>>>>>>>>表["+tableName+"]获取源表数据量开始...");
			task_logger.info("任务["+this.task.getTaskName()+"]>>>>>>>>>>表["+tableName+"]获取源表数据量开始...");
			
			if(null != in_condition){
				//in...
				
				TempClientInfoMapper tcim = (TempClientInfoMapper) SpringUtil.getBean("tempClientInfoMapper");
				
				logger.info(table.getTableOwner()+"."+table.getTableName()+"table.getExecuteCondition()==::"+table.getExecuteCondition().split("RUN_IN_HDM")[2]);
				task_logger.info(table.getTableOwner()+"."+table.getTableName()+"table.getExecuteCondition()==::"+table.getExecuteCondition().split("RUN_IN_HDM")[2]);
				
				
				StringBuffer in_sql = new StringBuffer("");
				String oldWhiteListName = table.getExecuteCondition().split("RUN_IN_HDM")[2];
				String whiteListName = DbHelper.getWhiteListName(oldWhiteListName);
				
				if(null == whiteListName ){
					 throw new Exception("白名单列名获取异常!["+oldWhiteListName+"]不存在!");
				}
				
				in_sql.append("SELECT distinct ").append(whiteListName).append(" FROM TEMP_CLIENT_INFO WHERE ");
				in_sql.append(whiteListName).append(" IS NOT NULL");
				
				tempClientList = tcim.queryStringListBySQL(in_sql.toString());
				
				columnName = in_condition;
				logger.info(table.getTableOwner()+"."+table.getTableName()+":columnName==::"+columnName);
				task_logger.info(table.getTableOwner()+"."+table.getTableName()+":columnName==::"+columnName);
				
				sqlList = StringUtils.getInSqlByList(tempClientList,900 ,columnName);
				
				sourceCount = OracleHelper.getSourceCountByInCondition(table.getTableOwner(), table.getTableName(), sourceConn,sqlList);
				logger.info("任务["+this.task.getTaskName()+"]>>>>>>>>>>表["+tableName+"]原表子集数量为>>>>"+sourceCount);
				task_logger.info("任务["+this.task.getTaskName()+"]>>>>>>>>>>表["+tableName+"]原表子集数量为>>>>"+sourceCount);
				
			}else{
				
				if(table.getExecuteCondition() != null && !"".equals(table.getExecuteCondition()) && (table.getExecuteCondition().trim().indexOf("run_on_hdm")!=0)){
					sourceCount = OracleHelper.getSourceCountByCondition(table.getTableOwner(), table.getTableName(), sourceConn,condition);
					logger.info("任务["+this.task.getTaskName()+"]>>>>>>>>>>表["+tableName+"]原表子集数量为>>>>"+sourceCount);
					task_logger.info("任务["+this.task.getTaskName()+"]>>>>>>>>>>表["+tableName+"]原表子集数量为>>>>"+sourceCount);
				}else{
			
					 isPreCount =  (null == isPreCount || isPreCount.trim().equals(""))?"N":isPreCount;
					 
					 if(isPreCount.equalsIgnoreCase("Y")){
						 sourceCount = table.getSourceCount();
					 }else{
						 sourceCount = OracleHelper.getSourceCount(isSysCount, table.getTableOwner(), table.getTableName(), sourceConn);	 
					 }
					
					logger.info("任务["+this.task.getTaskName()+"]>>>>>>>>>>表["+tableName+"]原表数量为>>>>"+sourceCount);
					task_logger.info("任务["+this.task.getTaskName()+"]>>>>>>>>>>表["+tableName+"]原表数量为>>>>"+sourceCount);
				}
				
			}
			
			
		}catch(Exception e){
			logger.error(table.getTableOwner()+"."+table.getTableName()+"获取源表数据量异常::",e);
			task_logger.error(table.getTableOwner()+"."+table.getTableName()+"获取源表数据量异常::",e);
			
			TableTask table_failure = new TableTask();
			table_failure.setTableId(table_id);
			table_failure.setStartDate(new Date());
			table_failure.setEndDate(new Date());
			table_failure.setLastUpdatedBy(users.getUserId());
			table_failure.setLastUpdateDate(new Date());
			table_failure.setRetmessage(StringUtils.getRetMessage("获取源表数据量异常::"+e.getMessage(), 300));
			table_failure.setStatus(5);// 5失败
			TableTaskManager.updateTableTask(table_failure);
			Helper.insertTableErrorInf(task, table,"", "", "", 0, "获取源表数据量异常"+e.getMessage());
			return label;
			
		}
		
		TableTask table_temp1 = new TableTask();
		table_temp1.setTableId(table_id);
		table_temp1.setRetmessage(" ");
		table_temp1.setSourceCount(sourceCount);
		table_temp1.setTargetCount(0L);
		TableTaskManager.updateTableTask(table_temp1);
		
		try {
			String mark_str = ParamUtil.getParamValue("ROWNUM_MARK");
			long mark = (null==mark_str?0:Long.parseLong(mark_str));
			if(sourceCount>=mark){//进行校验
				
				String checkTableSpace = ParamUtil.getParamValue("CHECKTABLESPACE");
				
				checkTableSpace = (null == checkTableSpace || "".equals(checkTableSpace.trim()))?"Y":checkTableSpace;
				if("Y".equalsIgnoreCase(checkTableSpace)){
				
					boolean compareSpace = Helper.compareSpace(table, task);
					if(!compareSpace){
						TableTask table_error = new TableTask();
						table_error.setTableId(table_id);
						table_error.setStartDate(new Date());
						table_error.setEndDate(new Date());
						table_error.setStatus(5);//8等待
						table_error.setRetmessage("表大小超过表空间的剩余容量!");
						TableTaskManager.updateTableTask(table_error);
						label = true;
						return label;
					}
				
				
				}
			}
		} catch (Exception e) {
			logger.error("表空间校验失败!继续执行脱敏任务!",e);
			task_logger.error("表空间校验失败!继续执行脱敏任务!",e);
		}
		
		try {
			logger.info("任务["+this.task.getTaskName()+"]>>>>>>>>>>表["+tableName+"]移除虚拟列开始...");
			task_logger.info("任务["+this.task.getTaskName()+"]>>>>>>>>>>表["+tableName+"]移除虚拟列开始...");
			cols = OracleHelper.removeVirtualColumns("ORACLE",sourceConn,super.getColumns(table.getTableId()),table);
			logger.info("任务["+this.task.getTaskName()+"]>>>>>>>>>>表["+tableName+"]移除虚拟列结束...");
			task_logger.info("任务["+this.task.getTaskName()+"]>>>>>>>>>>表["+tableName+"]移除虚拟列结束...");
		} catch (Exception e) {
			e.printStackTrace();
			logger.error(table.getTableOwner()+"."+table.getTableName()+"移除虚拟列失败::",e);
			task_logger.error(table.getTableOwner()+"."+table.getTableName()+"移除虚拟列失败::",e);
			TableTaskManager.updateFinishTableTask(table_id,5,"移除虚拟列失败::"+e.getMessage(),users.getUserId());
			TableTask table_error = new TableTask();
			table_error.setTableId(table_id);
			table_error.setStartDate(new Date());
			table_error.setEndDate(new Date());
			table_error.setStatus(5);//8等待
			table_error.setRetmessage(StringUtils.getRetMessage("移除虚拟列失败!::"+e.getMessage(),100));
			TableTaskManager.updateTableTask(table_error);
			Helper.insertTableErrorInf(task, table,"", "", "", 0, "移除虚拟列异常:"+e.getMessage());
			label = true;
			return label;
		}
		
		logger.info("任务["+this.task.getTaskName()+"]"+table.getTableOwner()+"."+table.getTableName()+"分页类型:"+maskWay+"获取分页开始....");
		task_logger.info("任务["+this.task.getTaskName()+"]"+table.getTableOwner()+"."+table.getTableName()+"分页类型:"+maskWay+"获取分页开始....");
		Long startTime = System.currentTimeMillis();
		
		if(maskWay.equals("6")){
			logger.info("============ maskWay=6 进入 export-load 模式===================");
			task_logger.info("============ maskWay=6 进入 export-load 模式===================");
			table.setStatus(status);
			Helper helper = new Helper();
			this.run_table_task_exp(table,tableName,helper,this.sourceDefId,this.targetDefId);
			return label;
		}
		
		//String DATA_XML_MASKING =  ParamUtil.getParamValue("DATA_XML_MASKING");
		
		if(null != in_condition){
			//in...
			if(null != ParamUtil.getParamValue("NUM_COUNT_PER_MARK")
					&& !"NULL".equalsIgnoreCase(ParamUtil.getParamValue("NUM_COUNT_PER_MARK"))){
			split_sql_list =  OracleHelper.getPagingTableSQLByInConditionAndPer(table.getTableOwner(), table.getTableName(), cols, 
					sqlList);
			}else{
				split_sql_list =  OracleHelper.getPagingTableSQLByInCondition(table.getTableOwner(), table.getTableName(), cols, 
						sqlList);
			}
			
			
			}else{
				
				if (ContantsUtils.MASK_WAY_PAGING.equalsIgnoreCase(maskWay)) { // 分页
					if(null != ParamUtil.getParamValue("NUM_COUNT_PER_MARK")
							&& !"NULL".equalsIgnoreCase(ParamUtil.getParamValue("NUM_COUNT_PER_MARK"))){
						//百分比特殊脱敏分页
						if(table.getExecuteCondition() != null && !"".equals(table.getExecuteCondition()) && (table.getExecuteCondition().trim().indexOf("run_on_hdm")!=0)){
							split_sql_list = OracleHelper.getPagingTableSQLByConditionAndPer(table.getTableOwner(), table.getTableName(), cols, 
									table.getSplitNumber(), sourceConn,sourceCount,condition);	
						}else{
							split_sql_list = OracleHelper.getPagingTableSQLPer(isSysCount,table.getTableOwner(), table.getTableName(), cols, 
									table.getSplitNumber(), sourceConn,sourceCount);	
						}
					}else{//正常脱敏分页
						if(table.getExecuteCondition() != null && !"".equals(table.getExecuteCondition()) && (table.getExecuteCondition().trim().indexOf("run_on_hdm")!=0)){
							split_sql_list = OracleHelper.getPagingTableSQLByCondition(table.getTableOwner(), table.getTableName(), cols, 
									table.getSplitNumber(), sourceConn,sourceCount,condition,table);	
						}else{
							
								split_sql_list = OracleHelper.getPagingTableSQL(table,isSysCount,table.getTableOwner(), table.getTableName(), cols, 
										table.getSplitNumber(), sourceConn,sourceCount);
								
						}
					}
				} else if (ContantsUtils.MASK_WAY_PARTITION.equalsIgnoreCase(maskWay)) { // 分区
					
					
					if(null != ParamUtil.getParamValue("NUM_COUNT_PER_MARK")
							&& !"NULL".equalsIgnoreCase(ParamUtil.getParamValue("NUM_COUNT_PER_MARK"))){
						

						if(table.getExecuteCondition() != null && !"".equals(table.getExecuteCondition())&& (table.getExecuteCondition().trim().indexOf("run_on_hdm")!=0)){
							split_sql_list= OracleHelper.getPartitionsTableSQLByConditionAndPer(table.getTableOwner(), table.getTableName(), cols, 
									table.getSplitNumber(), sourceConn,condition,table);
						}else{
							//split_sql_list= OracleHelper.getPartitionsTableSQL(table.getTableOwner(), table.getTableName(), cols, 
							//		table.getSplitNumber(), sourceConn);
							
							Map map = OracleHelper.getPartitionsTableSQLAndSourceCountAndPer(table.getTableOwner(), table.getTableName(), cols, 
									table.getSplitNumber(), sourceConn);
							
							split_sql_list= (List<String>)map.get("list");
							sourceCount = (Long)map.get("sourceCount");
							
							TableTask table_temp2 = new TableTask();
							table_temp2.setTableId(table_id);
							table_temp2.setSourceCount(sourceCount);
							TableTaskManager.updateTableTask(table_temp2);
							logger.info("任务["+this.task.getTaskName()+"]"+table.getTableOwner()+"."+table.getTableName()+"更新分区表源表数据量完成sourceCount="+sourceCount);
							task_logger.info("任务["+this.task.getTaskName()+"]"+table.getTableOwner()+"."+table.getTableName()+"更新分区表源表数据量完成sourceCount="+sourceCount);
							
						}
					
						
					}else{
						if(table.getExecuteCondition() != null && !"".equals(table.getExecuteCondition())&& (table.getExecuteCondition().trim().indexOf("run_on_hdm")!=0)){
							split_sql_list= OracleHelper.getPartitionsTableSQLByCondition(table.getTableOwner(), table.getTableName(), cols, 
									table.getSplitNumber(), sourceConn,condition,table);
						}else{
							//split_sql_list= OracleHelper.getPartitionsTableSQL(table.getTableOwner(), table.getTableName(), cols, 
							//		table.getSplitNumber(), sourceConn);
							
							Map map = OracleHelper.getPartitionsTableSQLAndSourceCount(table.getTableOwner(), table.getTableName(), cols, 
									table.getSplitNumber(), sourceConn);
							
							split_sql_list= (List<String>)map.get("list");
							sourceCount = (Long)map.get("sourceCount");
							
							TableTask table_temp2 = new TableTask();
							table_temp2.setTableId(table_id);
							table_temp2.setSourceCount(sourceCount);
							TableTaskManager.updateTableTask(table_temp2);
							logger.info("任务["+this.task.getTaskName()+"]"+table.getTableOwner()+"."+table.getTableName()+"更新分区表源表数据量完成sourceCount="+sourceCount);
							task_logger.info("任务["+this.task.getTaskName()+"]"+table.getTableOwner()+"."+table.getTableName()+"更新分区表源表数据量完成sourceCount="+sourceCount);
							
						}
					}
					
				} else if (ContantsUtils.MASK_WAY_BLOCK.equalsIgnoreCase(maskWay)) { // 分块
					
					
					if(null != ParamUtil.getParamValue("NUM_COUNT_PER_MARK")
							&& !"NULL".equalsIgnoreCase(ParamUtil.getParamValue("NUM_COUNT_PER_MARK"))){
						
						if(table.getExecuteCondition() != null && !"".equals(table.getExecuteCondition())&& (table.getExecuteCondition().trim().indexOf("run_on_hdm")!=0)){
							split_sql_list=OracleHelper.getBigTabSplitSQLByConditionAndPer(isSysCount,table.getTableOwner(), table.getTableName(),cols,
									table.getSplitNumber(),sourceConn,sourceCount,condition);
						}else{
							split_sql_list=OracleHelper.getBigTabSplitSQLAndPer(isSysCount,table.getTableOwner(), table.getTableName(),cols,
									table.getSplitNumber(),sourceConn,sourceCount);
						}
						
					}else{
						if(table.getExecuteCondition() != null && !"".equals(table.getExecuteCondition())&& (table.getExecuteCondition().trim().indexOf("run_on_hdm")!=0)){
							split_sql_list=OracleHelper.getBigTabSplitSQLByCondition(isSysCount,table.getTableOwner(), table.getTableName(),cols,
									table.getSplitNumber(),sourceConn,sourceCount,condition);
						}else{
							split_sql_list=OracleHelper.getBigTabSplitSQL(isSysCount,table.getTableOwner(), table.getTableName(),cols,
									table.getSplitNumber(),sourceConn,sourceCount);
						}
					}
					
					
					
					
				} else if (ContantsUtils.MASK_WAY_SHELL_TOOL.equalsIgnoreCase(maskWay)) { // shell工具
	
				}
			}
		
			Long endTime = System.currentTimeMillis();
			logger.info("任务["+this.task.getTaskName()+"]"+table.getTableOwner()+"."+table.getTableName()+"分页类型:"+maskWay+"获取分页结束!用时:"+(endTime-startTime)/1000+"秒");
			task_logger.info("任务["+this.task.getTaskName()+"]"+table.getTableOwner()+"."+table.getTableName()+"分页类型:"+maskWay+"获取分页结束!用时:"+(endTime-startTime)/1000+"秒");
			
	} catch (SQLException e) {
		logger.error("任务["+this.task.getTaskName()+"]"+table.getTableOwner()+"."+table.getTableName()+"获取线程分割sql失败：",e);
		task_logger.error("任务["+this.task.getTaskName()+"]"+table.getTableOwner()+"."+table.getTableName()+"获取线程分割sql失败：",e);
		e.printStackTrace();
		TableTask table_failure = new TableTask();
		table_failure.setTableId(table.getTableId());
		table_failure.setEndDate(new Date());
		table_failure.setLastUpdatedBy(users.getUserId());
		table_failure.setLastUpdateDate(new Date());
		table_failure.setRetmessage(StringUtils.getRetMessage("获取线程分割sql失败："+e.getMessage(),100));
		table_failure.setStatus(5);// 5失败
		TableTaskManager.updateTableTask(table_failure);
		Helper.insertTableErrorInf(task, table,"", "", "", 0, "获取线程分割sql异常:"+e.getMessage());
		return label;
	}
	
	// 删除分页线程记录
	super.deleteTablePagingByTableId(table.getTableId());
	//判断行数是否为零，如果为零则跳过执行
	//if(table.getSourceCount()<=0){//行数
	logger.info(">>脱敏分页SQL为空>::"+(null==split_sql_list || split_sql_list.size()<=0));
	task_logger.info(">>脱敏分页SQL为空>::"+(null==split_sql_list || split_sql_list.size()<=0));
	if(null==split_sql_list || split_sql_list.size()<=0){//行数
		TableTask tableTask_end = new TableTask();
		tableTask_end.setTableId(table.getTableId());
		tableTask_end.setStatus(4);// 4=成功
		tableTask_end.setStartDate(new Date());
		tableTask_end.setEndDate(new Date());
		TableTaskManager.updateTableTask(tableTask_end);
		return label;
	}

	//分页sql插入分页表
	
	logger.info("任务["+this.task.getTaskName()+"]"+table.getTableOwner()+"."+table.getTableName()+"分页sql插入分页表开始...");
	task_logger.info("任务["+this.task.getTaskName()+"]"+table.getTableOwner()+"."+table.getTableName()+"分页sql插入分页表开始...");
	
	TablePagingMapper tpm = (TablePagingMapper) SpringUtil.getBean("tablePagingMapper");
	try{
		for(int i=0;i<split_sql_list.size();i++){
			if(this.pool.IS_POOL_STOP){
				label = true;
				return label;
			}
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
		
		logger.info("任务["+this.task.getTaskName()+"]"+table.getTableOwner()+"."+table.getTableName()+"分页sql插入分页表结束...");
		task_logger.info("任务["+this.task.getTaskName()+"]"+table.getTableOwner()+"."+table.getTableName()+"分页sql插入分页表结束...");
	}catch(Exception e){
		logger.error("任务["+this.task.getTaskName()+"]"+table.getTableOwner()+"."+table.getTableName()+"分页sql插入分页表异常::",e);
		task_logger.error("任务["+this.task.getTaskName()+"]"+table.getTableOwner()+"."+table.getTableName()+"分页sql插入分页表异常::",e);
		e.printStackTrace();
		TableTask table_failure = new TableTask();
		table_failure.setTableId(table.getTableId()); 
		table_failure.setEndDate(new Date());
		table_failure.setLastUpdatedBy(users.getUserId());
		table_failure.setLastUpdateDate(new Date());
		table_failure.setRetmessage("分页sql入库异常："+StringUtils.getRetMessage(e.getMessage(), 300));
		table_failure.setStatus(5);// 5失败
		TableTaskManager.updateTableTask(table_failure);
		Helper.insertTableErrorInf(task, table,"", "", "", 0, "分页sql入库异常:"+e.getMessage());
		return label;
	}
	
	TempClientInfoMapper tcim = (TempClientInfoMapper) SpringUtil.getBean("tempClientInfoMapper");
	String executeCondition_sql = table.getExecuteCondition();
	Map tempClientInfoMap = null;
	String colName = null;
	
	if(null!=executeCondition_sql && !executeCondition_sql.equals("") && executeCondition_sql.trim().indexOf("run_on_hdm")==0){
	
		executeCondition_sql = executeCondition_sql.split("run_on_hdm")[1];
		
		List<TempClientInfo> tempClientInfoList = tcim.queryTempClientInfoList(executeCondition_sql);
		
		if(null!=tempClientInfoList && tempClientInfoList.size()>=1){
			
			TempClientInfo tempClientInfo = tempClientInfoList.get(0);
			
			String clientId = tempClientInfo.getClientId();
			
			String fundAccount = tempClientInfo.getFundAccount();
			
			String stockAccount = tempClientInfo.getStockAccount();
			
			String csdcAcodeAccount = tempClientInfo.getCsdcAcodeAccount();
			
			tempClientInfoMap = new HashMap();
		
			if(null!=clientId && !clientId.trim().equals("")){//客户编号
				colName="CLIENT_ID";
				for(TempClientInfo tempClientInfo1:tempClientInfoList){
					
					if(null!=tempClientInfo1 && null!=tempClientInfo1.getClientId()){
						tempClientInfoMap.put(tempClientInfo1.getClientId(), true);
					}
						
				}
			}else if(null!=fundAccount && !fundAccount.trim().equals("")){//资产账户
				colName="FUND_ACCOUNT";
				for(TempClientInfo tempClientInfo1:tempClientInfoList){
					if(null!=tempClientInfo1 && null!=tempClientInfo1.getFundAccount()){
						tempClientInfoMap.put(tempClientInfo1.getFundAccount(), true);	
					}
						
				}
			}else if(null!=stockAccount && !stockAccount.trim().equals("")){//股东账户
				colName="STOCK_ACCOUNT";
				for(TempClientInfo tempClientInfo1:tempClientInfoList){
					if(null!=tempClientInfo1 && null!=tempClientInfo1.getStockAccount()){
						tempClientInfoMap.put(tempClientInfo1.getStockAccount(), true);
					}
						
				}
			}else if(null!=csdcAcodeAccount && !csdcAcodeAccount.trim().equals("")){//一码通帐号
				colName="CSDC_ACODE_ACCOUNT";
				for(TempClientInfo tempClientInfo1:tempClientInfoList){
					if(null!=tempClientInfo1 && null!=tempClientInfo1.getCsdcAcodeAccount()){
						tempClientInfoMap.put(tempClientInfo1.getCsdcAcodeAccount(), true);
					}
						
				}
			}
			
		}
		
	}
	
	//获取需要乱序的列
	List<String> num_cols = null;
	try {
		num_cols = getReorderCols(table);
	} catch (Exception e) {
		logger.error("任务["+this.task.getTaskName()+"]"+table.getTableOwner()+"."+table.getTableName()+"获取乱序列异常::",e);
		task_logger.error("任务["+this.task.getTaskName()+"]"+table.getTableOwner()+"."+table.getTableName()+"获取乱序列异常::",e);
		e.printStackTrace();
		TableTask table_failure = new TableTask();
		table_failure.setTableId(table.getTableId()); 
		table_failure.setEndDate(new Date());
		table_failure.setLastUpdatedBy(users.getUserId());
		table_failure.setLastUpdateDate(new Date());
		table_failure.setRetmessage("获取乱序列异常："+StringUtils.getRetMessage(e.getMessage(), 300));
		table_failure.setStatus(5);// 5失败
		TableTaskManager.updateTableTask(table_failure);
		Helper.insertTableErrorInf(task, table,"", "", "", 0, "获取乱序列异常:"+e.getMessage());
		return label;
	}
	
	if((null != num_cols && num_cols.size()>0)
			&& (null == ParamUtil.getParamValue("NUM_COUNT_PER_MARK")
			|| "NULL".equalsIgnoreCase(ParamUtil.getParamValue("NUM_COUNT_PER_MARK")))){
		//乱序
		this.run_table_task_shuffle(table,tempClientInfoMap,colName,cols,num_cols);
	}else if((null == num_cols || num_cols.size()<=0)
			&& (null == ParamUtil.getParamValue("NUM_COUNT_PER_MARK")
					|| "NULL".equalsIgnoreCase(ParamUtil.getParamValue("NUM_COUNT_PER_MARK")))){
		//正常脱敏
		this.run_table_task(table,tempClientInfoMap,colName,cols);
	}else{
		//乱序一位和数字上下浮动百分比的脱敏
		this.run_table_task_num(table,tempClientInfoMap,colName,cols,num_cols);
	}
	return label;


}
	/**
	 * 获取需要乱序的列
	 * @param table
	 * @return
	 * @throws Exception 
	 */
	private List<String> getReorderCols(TableTask table) throws Exception {
		List<String> num_cols = new ArrayList<String>();
		//获取所有的脱敏列
		String interfaceUrl = this.realPath+"/WEB-INF/classes/beans/";//set算法接口的路径
		String LOG_FILE_PATH =  ParamUtil.getParamValue("LOG_FILE_PATH");
		MaskingInfo maskingInfo = null;
		Helper helper = new Helper();
		maskingInfo = helper.getRuleAssigns(LOG_FILE_PATH,interfaceUrl,table.getTableId());
		List colNames = (List)maskingInfo.getMaskCols();
		//获取所有的算法
		JavaClassReaderInterface[] clReader= (JavaClassReaderInterface[])maskingInfo.getClReaders();
		
		for (int i = 0; i < clReader.length; i++) {
			if("hua&rui_mark".equals(clReader[i].encrypt("hua_rui&mark"))){
				num_cols.add((String) colNames.get(i));
			}
			
		}
		return num_cols;
	}

	/**
	 * 针对数字进行特殊脱敏
	 * @param table
	 * @param tempClientInfoMap
	 * @param colName
	 * @param cols
	 * @param num_cols 乱序的列
	 */
	private void run_table_task_num(TableTask tableTask,
			Map tempClientInfoMap,String colName,String cols, List<String> num_cols) {

			logger.info("任务["+this.task.getTaskName()+"]"+tableTask.getTableOwner()+"."+tableTask.getTableName()+"执行表任务..");
			task_logger.info("任务["+this.task.getTaskName()+"]"+tableTask.getTableOwner()+"."+tableTask.getTableName()+"执行表任务..");
		    TablePagingMapper tpm = (TablePagingMapper) SpringUtil.getBean("tablePagingMapper");
		    List<TablePaging> list = tpm.getTablePagingListByTableIdAndPagingType(tableTask.getTableId(),2);
		    //查询数据库字符集
			SourceTargetDefMapper source = (SourceTargetDefMapper) SpringUtil.getBean("sourceTargetDefMapper");
			SourceTargetDef sourceTargetDef = source.selectByPrimaryKey(this.task.getSourceId());
			String databasecharacter=sourceTargetDef.getFileCharset();
			
			//查询表的特殊列
			TableColumnsTaskMapper tctm = (TableColumnsTaskMapper) SpringUtil.getBean("tableColumnsTaskMapper");
			
			//数值上下浮动,总和不变的列
			String[] perNames = ParamUtil.getParamValue("NUM_COUNT_PER_MARK").split(",",-1);
			List<String> per_cols = tctm.getColsByTableIdAndElementname(tableTask.getTableId(),perNames);
			
			addTask:for (int i = 0; i < list.size(); i++) {
				TaskManager.updateTaskStatus(this.task.getId(), 3);//主任务也设置同步为执行中	
					TablePaging tablePaging =(TablePaging)list.get(i);
					OracleToOracleThreadRangNum thread = new OracleToOracleThreadRangNum(i,pool,task,
							tableTask, task.getSourceId(), tableTask.getTableOwner(), tableTask.getTableName(),
							task.getTargetId(),
							tableTask.getTargetTableOwner(), tableTask
									.getTargetTableName(), tablePaging.getQuerysql(),
							tablePaging.getId(), isTaskRun,this.realPath,databasecharacter,tempClientInfoMap,colName,cols,num_cols,per_cols);
					
					while(true){
						if(this.pool.IS_POOL_STOP){
							logger.info("任务终止，添加线程终止...");
							task_logger.info("任务终止，添加线程终止...");
							break addTask;
						}
						try {
							Thread.sleep(1000);
						} catch (InterruptedException e) {
							e.printStackTrace();
						}
						if(this.pool.taskQueue.size()<=ContantsUtils.QUEUE_SIZE){
							this.pool.addExecuteTask(thread);
							logger.info("ORACLE:"+tableTask.getTableOwner()+"."+ tableTask.getTableName()+"脱敏线程"+i+"加入线程池..");
							task_logger.info("ORACLE:"+tableTask.getTableOwner()+"."+ tableTask.getTableName()+"脱敏线程"+i+"加入线程池..");
							break;
						}
					}
			}
	}

	/**
	 * 执行表任务
	 * @param tableTask
	 */
	public void run_table_task(TableTask tableTask,Map tempClientInfoMap,String colName,String cols) {
		logger.info("任务["+this.task.getTaskName()+"]"+tableTask.getTableOwner()+"."+tableTask.getTableName()+"执行表任务..");
		task_logger.info("任务["+this.task.getTaskName()+"]"+tableTask.getTableOwner()+"."+tableTask.getTableName()+"执行表任务..");
		    TablePagingMapper tpm = (TablePagingMapper) SpringUtil.getBean("tablePagingMapper");
		    List<TablePaging> list = tpm.getTablePagingListByTableIdAndPagingType(tableTask.getTableId(),2);
		    //查询数据库字符集
			SourceTargetDefMapper source = (SourceTargetDefMapper) SpringUtil.getBean("sourceTargetDefMapper");
			SourceTargetDef sourceTargetDef = source.selectByPrimaryKey(this.task.getSourceId());
			String databasecharacter=sourceTargetDef.getFileCharset();
			
			String DATA_XML_MASKING =  ParamUtil.getParamValue("DATA_XML_MASKING");
			
			if(null != DATA_XML_MASKING && DATA_XML_MASKING.equals("Y")) {
				addTask:for (int i = 0; i < list.size(); i++) {
					//TaskManager.updateTaskStatus(this.task.getId(), 3);//主任务也设置同步为执行中	
						TablePaging tablePaging =(TablePaging)list.get(i);
						
					
						
						OracleToOracleXmlThread thread = new OracleToOracleXmlThread(i,pool,task,
								tableTask, task.getSourceId(), tableTask.getTableOwner(), tableTask.getTableName(),
								task.getTargetId(),
								tableTask.getTargetTableOwner(), tableTask
										.getTargetTableName(), tablePaging.getQuerysql(),
								tablePaging.getId(), isTaskRun,this.realPath,databasecharacter,tempClientInfoMap,colName,cols);
						
						while(true){
							if(this.pool.IS_POOL_STOP){
								logger.info("任务终止，添加线程终止...");
								task_logger.info("任务终止，添加线程终止...");
								break addTask;
							}
							try {
								Thread.sleep(1000);
							} catch (InterruptedException e) {
								e.printStackTrace();
							}
							if(this.pool.taskQueue.size()<=ContantsUtils.QUEUE_SIZE){
								this.pool.addExecuteTask(thread);
								logger.info("ORACLE:"+tableTask.getTableOwner()+"."+ tableTask.getTableName()+"脱敏线程"+i+"加入线程池..");
								task_logger.info("ORACLE:"+tableTask.getTableOwner()+"."+ tableTask.getTableName()+"脱敏线程"+i+"加入线程池..");
								break;
							}

							
						}
						

				}
			}else{
				addTask:for (int i = 0; i < list.size(); i++) {
					//TaskManager.updateTaskStatus(this.task.getId(), 3);//主任务也设置同步为执行中	
						TablePaging tablePaging =(TablePaging)list.get(i);
						
					
						
						OracleToOracleThread thread = new OracleToOracleThread(i,pool,task,
								tableTask, task.getSourceId(), tableTask.getTableOwner(), tableTask.getTableName(),
								task.getTargetId(),
								tableTask.getTargetTableOwner(), tableTask
										.getTargetTableName(), tablePaging.getQuerysql(),
								tablePaging.getId(), isTaskRun,this.realPath,databasecharacter,tempClientInfoMap,colName,cols);
						
						while(true){
							if(this.pool.IS_POOL_STOP){
								logger.info("任务终止，添加线程终止...");
								task_logger.info("任务终止，添加线程终止...");
								break addTask;
							}
							try {
								Thread.sleep(1000);
							} catch (InterruptedException e) {
								e.printStackTrace();
							}
							if(this.pool.taskQueue.size()<=ContantsUtils.QUEUE_SIZE){
								this.pool.addExecuteTask(thread);
								logger.info("ORACLE:"+tableTask.getTableOwner()+"."+ tableTask.getTableName()+"脱敏线程"+i+"加入线程池..");
								task_logger.info("ORACLE:"+tableTask.getTableOwner()+"."+ tableTask.getTableName()+"脱敏线程"+i+"加入线程池..");
								break;
							}

							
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
	public boolean isNull(Connection conn,String tableName) throws Exception{
		//String isNullTableSql = "select * from (select t.*,rownum rn from " +tableName+" t) where rn = 1";
		//logger.info("旧的"+tableName+"判断源表是否为空SQL==:"+isNullTableSql);
		String isNullTableSql = "select count(*) from "+tableName +" where rownum=1";
		logger.info("新的"+tableName+"判断源表是否为空SQL==:"+isNullTableSql);
		task_logger.info("新的"+tableName+"判断源表是否为空SQL==:"+isNullTableSql);
		try{
			long count = DBUtils.queryCount(isNullTableSql, conn);
			if(count>=1){
				return true;
			}
		}catch(Exception e){
			e.printStackTrace();
			logger.error("retCode=9064;retMessage="+tableName+"数据量为空:",e);
			task_logger.error("retCode=9064;retMessage="+tableName+"数据量为空:",e);
			throw new Exception(e);
			
		}
		return false;
	}
	
	/**
	 * 判断源表是否为空
	 * 空则返回false 
	 * 非空则返回 true
	 * @param conn
	 * @param tableName
	 * @return
	 */
	public boolean isNull_bak(Connection conn,String tableName){
		boolean isNull =false;
		
		String isNullTableSql = "select * from (select t.*,rownum rn from " +tableName+" t) where rn = 1";
		
		
		logger.info(tableName+"判断源表是否为空SQL==:"+isNullTableSql);
		task_logger.info(tableName+"判断源表是否为空SQL==:"+isNullTableSql);
		
		Statement stat =null;
		ResultSet rs =null;
		try{
			stat = conn.createStatement();
			rs = stat.executeQuery(isNullTableSql);
			isNull  = rs.next();
		}catch(Exception e){
			e.printStackTrace();
			logger.error("retCode=9064;retMessage="+tableName+"数据量为空:",e);
			task_logger.error("retCode=9064;retMessage="+tableName+"数据量为空:",e);
		}finally{
			if(rs!=null){
				try {
					rs.close();
				} catch (SQLException e) {
					e.printStackTrace();
				}
			}
			if(stat!=null){
				try {
					stat.close();
				} catch (SQLException e) {
					e.printStackTrace();
				}
			}
		}
		return isNull;
	}

	/**
	 * EXPORT方式脱敏
	 */
	private void run_table_task_exp(TableTask tableTask, String tableName, Helper helper,String sourceDefId,String targetDefId) {

		String cols = super.getColumns(tableTask.getTableId());
		// 分页方式update
		/**
		 * 20191128 yuw注释 旧的expload方式
		 */
		//OracleToOracleExpLoadThread expThread = new OracleToOracleExpLoadThread(task,tableName, tableTask,cols,realPath,this.pool);
		//新的客户端方式
		OracleToOracleExportInsertThread expThread = new OracleToOracleExportInsertThread(task,tableName, tableTask,cols,realPath,this.pool,
				sourceDefId,targetDefId,super.getColumns(tableTask.getTableId()).replace("\"", "").split(",")		
		);
		
		/*OracleToOracleExportLoadThread expThread = new OracleToOracleExportLoadThread(task,tableName, tableTask,cols,realPath,this.pool,
						sourceDefId,targetDefId,super.getColumns(tableTask.getTableId()).replace("\"", "").split(",")		
				);
				*/
		
//		Thread oracleExpThread = new Thread(expThread);
//		oracleExpThread.start();
		
		while(true){
			if(this.pool.IS_POOL_STOP){
				logger.info("任务终止，添加线程终止...");
				task_logger.info("任务终止，添加线程终止...");
				break ;
			}
			try {
				Thread.sleep(1000);
			} catch (InterruptedException e) {
				e.printStackTrace();
			}
			if(this.pool.taskQueue.size()<=ContantsUtils.QUEUE_SIZE){
				this.pool.addExecuteTask(expThread);
				logger.info("ORACLE:"+tableTask.getTableOwner()+"."+ tableTask.getTableName()+"EXPORT线程,加入线程..");
				task_logger.info("ORACLE:"+tableTask.getTableOwner()+"."+ tableTask.getTableName()+"EXPORT线程,加入线程..");
				break;
			}

			
		}
		
	}	
	
	/**
	 * 针对乱序特殊脱敏
	 * @param table
	 * @param tempClientInfoMap
	 * @param colName
	 * @param cols
	 * @param num_cols 乱序的列
	 */
	private void run_table_task_shuffle(TableTask tableTask,
			Map tempClientInfoMap,String colName,String cols, List<String> num_cols) {

			logger.info("任务["+this.task.getTaskName()+"]"+tableTask.getTableOwner()+"."+tableTask.getTableName()+"执行表任务..");
			task_logger.info("任务["+this.task.getTaskName()+"]"+tableTask.getTableOwner()+"."+tableTask.getTableName()+"执行表任务..");
		    TablePagingMapper tpm = (TablePagingMapper) SpringUtil.getBean("tablePagingMapper");
		    List<TablePaging> list = tpm.getTablePagingListByTableIdAndPagingType(tableTask.getTableId(),2);
		    //查询数据库字符集
			SourceTargetDefMapper source = (SourceTargetDefMapper) SpringUtil.getBean("sourceTargetDefMapper");
			SourceTargetDef sourceTargetDef = source.selectByPrimaryKey(this.task.getSourceId());
			String databasecharacter=sourceTargetDef.getFileCharset();
			
			addTask:for (int i = 0; i < list.size(); i++) {
				TaskManager.updateTaskStatus(this.task.getId(), 3);//主任务也设置同步为执行中	
					TablePaging tablePaging =(TablePaging)list.get(i);
					OracleToOracleThreadShuffle thread = new OracleToOracleThreadShuffle(i,pool,task,
							tableTask, task.getSourceId(), tableTask.getTableOwner(), tableTask.getTableName(),
							task.getTargetId(),
							tableTask.getTargetTableOwner(), tableTask
									.getTargetTableName(), tablePaging.getQuerysql(),
							tablePaging.getId(), isTaskRun,this.realPath,databasecharacter,tempClientInfoMap,colName,cols,num_cols);
					
					while(true){
						if(this.pool.IS_POOL_STOP){
							logger.info("任务终止，添加线程终止...");
							task_logger.info("任务终止，添加线程终止...");
							break addTask;
						}
						try {
							Thread.sleep(1000);
						} catch (InterruptedException e) {
							e.printStackTrace();
						}
						if(this.pool.taskQueue.size()<=ContantsUtils.QUEUE_SIZE){
							this.pool.addExecuteTask(thread);
							logger.info("ORACLE:"+tableTask.getTableOwner()+"."+ tableTask.getTableName()+"脱敏线程"+i+"加入线程池..");
							task_logger.info("ORACLE:"+tableTask.getTableOwner()+"."+ tableTask.getTableName()+"脱敏线程"+i+"加入线程池..");
							break;
						}
					}
			}
	}
}