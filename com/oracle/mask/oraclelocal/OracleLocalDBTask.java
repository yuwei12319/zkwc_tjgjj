package com.oracle.mask.oraclelocal;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedList;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedQueue;

import org.apache.log4j.Logger;

import com.core.mask.DbToDbTask;
import com.core.mask.TableTaskManager;
import com.core.mask.TaskManager;
import com.core.pool.ThreadPool;
import com.core.utils.ContantsUtils;
import com.core.utils.DBUtils;
import com.core.utils.Helper;
import com.core.utils.StringUtils;
import com.core.utils.UbLogUtils;
import com.oracle.mask.oraclelocal.client.OracleLocalExportInsertThread;
import com.oracle.mask.oraclelocal.client.OracleLocalExportLoadThread;
import com.oracle.utils.OracleBroker;
import com.oracle.utils.OracleHelper;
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
import com.zhhr.util.TaskStatusContants;
import com.zhhr.util.UUIDUtil;

public class OracleLocalDBTask extends DbToDbTask{

	private static Logger logger = Logger.getLogger(OracleLocalDBTask.class);

	private Task task = null;
	private ThreadPool maskingPool = null;// 脱敏线程
	private ThreadPool copyTaskPool = null;// 复制到临时表的线程池
	private Users users = null;// 用户信息
	private String realPath = null;
	private TableTask table;//表任务
	boolean isTaskRun = false; // 任务线程池
	boolean isTableTaskRun = false; // 表任务线程池
	boolean startFlag=false;
	private long sourceCount;
	/**
	 * 主任务执行构造函数
	 * @param localTaskpool
	 * @param pool
	 * @param task
	 * @param users
	 * @param realPath
	 * @param flag
	 */
	public OracleLocalDBTask(ThreadPool localTaskpool, ThreadPool pool,
			Task task, Users users, String realPath,Boolean flag) {
		this.copyTaskPool = localTaskpool;
		this.maskingPool = pool;
		this.task = task;
		this.isTaskRun = true;
		this.users = users;
		this.realPath = realPath;
		this.startFlag=flag;
	}

	/**
	 * 表任务执行构造函数
	 * @param localTaskpool
	 * @param pool
	 * @param task
	 * @param table
	 * @param users
	 * @param realPath
	 */
	public OracleLocalDBTask(ThreadPool localTaskpool, ThreadPool pool,
			Task task, TableTask table, Users users, String realPath) {
		this.copyTaskPool = localTaskpool;
		this.maskingPool = pool;
		this.task = task;
		this.users = users;
		this.realPath = realPath;
		this.table = table;
		this.isTableTaskRun = true;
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
		/*Helper helper = new Helper();

		//得到所有表任务
		List<TableTask> list = null;
		if (isTaskRun) {
			if(startFlag){//重新执行
				list = super.getDisableTableTaskByTaskId(this.task.getId());
			}else{//执行(只执行失败的,但是第一次执行执行所有)
				list = super.getDisableAndFailTableTaskByTaskId(this.task.getId());
				if(null==list || list.size()==0){
					logger.info("全部任务已经执行成功!不再执行!");
					TaskManager.updateTaskStatus(this.task.getId(), 4);
					//用户行为日志记录
					UbLogUtils.insertUbLog(users,isTableTaskRun?table.getTableId():task.getId(),isTableTaskRun);
					this.copyTaskPool.destroyPool();
					this.maskingPool.destroyPool();
					TaskManager.taskMap.remove(this.task.getId());
					TaskManager.taskMap.remove(this.task.getId()+ "_1");
					return;
				}
			}
		} else {
			list = super.getTableTaskByTableId(this.table.getTableId());
		}*/
		
		TaskHis taskHis = null;
		if (isTaskRun) {
			// 更新主任务的状态
			TaskManager.updateTaskStatus(this.task.getId(), 3);// 3=执行中
			TaskManager.updateTaskStartDate(this.task.getId(), new Date());
			TaskManager.updateNullTaskEndDate(this.task.getId());// 结束时间先置空
			taskHis = super.insertMainHis(this.task);//插入主任务历史记录
		} else if(isTableTaskRun) {
		//	TableTaskManager.updateTableTaskStatus(table.getTableId(), TaskStatusContants.TABLE_TASK_STATUS_RUNNING);
			taskHis = super.insertMainHis(this.task);//插入主任务历史记录	
		}
		
		try {
			sourceConn = getDbConnection(this.task.getSourceId());
			//String table_id;//表ID
		//	tableTaskList:for (TableTask tableTask : list) {}
			runTask( sourceConn, taskHis);
			
			// 4.检查线程池状态(及完成后修改状态)
			super.checkLocalMaskingTaskState(copyTaskPool, maskingPool, isTaskRun, task, isTableTaskRun, table);

			//super.updateHis(this.task,list);//结束时更新
		} catch (SQLException e) {
			e.printStackTrace();
			logger.error("retCode=9053;retMessage=本地脱敏任务执行失败:"+e.getMessage());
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
		//用户行为日志记录
		UbLogUtils.insertUbLog(users,isTableTaskRun?table.getTableId():task.getId(),isTableTaskRun);
		// 释放资源
		this.copyTaskPool.destroyPool();
		this.maskingPool.destroyPool();
	}
	private void runTask( Connection sourceConn,TaskHis taskHis) throws SQLException {

		TableTaskMapper tableTaskMapper = (TableTaskMapper) SpringUtil.getBean("tableTaskMapper");
		String localIP = HttpUtils.getLocalIP();
		Helper helper = new Helper();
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
			String tableId = this.table == null ? null : this.table.getTableId();
			while (true) {
				tableTask = getTableTask(tableTaskMapper, localIP, cpuusage, memoryusage, taskId, tableId, isTaskRun,
						startFlag);
				if (tableTask == null) {
					break;
				}
				boolean label = runTableTask(tableTask, taskHis, sourceConn,helper);
				if (label) {
					break;
				}
			}
		} else {
			// 单表执行

			if (TEMPIPSTATE.equals(this.table.getAttribute7()) || this.table.getAttribute7() == null) {
				tableTaskMapper.updateIPByTableId(this.table.getTableId(), localIP);
			}

			runTableTask(this.table, taskHis, sourceConn,helper);
		}

	}
	private boolean runTableTask(TableTask tableTask ,TaskHis taskHis,	Connection sourceConn,Helper helper ) throws SQLException {
		boolean label = false;
		
		if(this.copyTaskPool.IS_POOL_STOP && this.maskingPool.IS_POOL_STOP){
			// 释放资源
			TableTaskManager.updateTableTaskStatus(tableTask.getTableId(), TaskStatusContants.TABLE_TASK_STATUS_CREATE_TMP_FAILURE);
			this.copyTaskPool.destroyPool();
			this.maskingPool.destroyPool();
			label = true;
			return label;
		}
		
		super.insertBranchHis(taskHis, tableTask);//插入表任务
		if(null == sourceConn || sourceConn.isClosed()){
			logger.error(table.getTableOwner()+"."+table.getTableName()+"源连接为空!重新获取连接!");
			sourceConn = getDbConnection(this.task.getSourceId());
		}
		
		//表数据量是否取自系统表:Y是通过系统表;N通过count(1)取
		String isSysCount = tableTask.getIsSysCount();
		int status = tableTask.getStatus();
		// 临时表名
		String tableTmpName = StringUtils.getTmpTableNameOnly(tableTask.getTableOwner(), tableTask.getTableName(), 30);
		if(status == TaskStatusContants.TABLE_TASK_STATUS_COPY_DATA_TO_TMP_SUCCEED ||//复制数据到临时表成功
				status == TaskStatusContants.TABLE_TASK_STATUS_TRUNCATE_SOURCE_SUCCEED ||//清空源表成功
				status == TaskStatusContants.TABLE_TASK_STATUS_MASK_FAILURE){//脱敏失败
			//取临时表数据量
			sourceCount = OracleHelper.getSourceCount(isSysCount, tableTask.getTableOwner(), tableTmpName, sourceConn);
		}else{
			
			String isPreCount= ParamUtil.getParamValue("ISPRECOUNT");//是否在预处理时获取表count
			
			if(null != isPreCount && isPreCount.equalsIgnoreCase("Y")){
				//源条数在预处理时获取，脱敏是直接使用
				sourceCount = tableTask.getSourceCount();
			}else{
				//源条数
				sourceCount = OracleHelper.getSourceCount(isSysCount, tableTask.getTableOwner(), tableTask.getTableName(), sourceConn);	
			}
			
			
		}
		
		
		String table_id = tableTask.getTableId();
		//d.更新表任务状态，开始时间,清空结束时间
		TableTask table_temp = new TableTask();
		table_temp.setTableId(table_id);
		table_temp.setRetmessage(" ");
		table_temp.setSourceCount(sourceCount);
		tableTask.setSourceCount(sourceCount);
		table_temp.setTargetCount(0L);
		table_temp.setStartDate(new Date());
		//table_temp.setStatus(TaskStatusContants.TABLE_TASK_STATUS_WAIT);//8等待
		TableTaskManager.updateTableTask(table_temp);
		//TableTaskManager.updateNullTableTaskStartDate(table_id);//清空开始时间
		TableTaskManager.updateNullTableTaskEndDate(table_id);//清空结束时间
		
		try {
			String mark_str = ParamUtil.getParamValue("ROWNUM_MARK");
			long mark = (null==mark_str?0:Long.parseLong(mark_str));
			if(sourceCount>=mark && !tableTask.getMaskWay().equals("6")){
				
				String checkTableSpace = ParamUtil.getParamValue("CHECKTABLESPACE");
				
				checkTableSpace = (null == checkTableSpace || "".equals(checkTableSpace.trim()))?"Y":checkTableSpace;
				if("Y".equalsIgnoreCase(checkTableSpace)){
				//非exp_load方式   进行校验  
					boolean compareSpace = Helper.compareSpace(tableTask, task);
					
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
			logger.error("表空间校验失败!继续执行脱敏任务!"+e.getMessage());
		}
		
		// 获取表名
		String tableName = "\"" + tableTask.getTableOwner() + "\".\"" + tableTask.getTableName() + "\"";
		String tableTmp = StringUtils.getTmpTableName(tableTask.getTableOwner(), tableTask.getTableName(), 30);
		
		boolean isTableNull = false;
		try{
			if(status == TaskStatusContants.TABLE_TASK_STATUS_COPY_DATA_TO_TMP_SUCCEED || status == TaskStatusContants.TABLE_TASK_STATUS_TRUNCATE_SOURCE_SUCCEED || status == TaskStatusContants.TABLE_TASK_STATUS_MASK_FAILURE){
				isTableNull = isNull(sourceConn,tableTmp);
			}else{
				isTableNull = isNull(sourceConn,tableName);
			}
		}catch(Exception e){
			TableTask table_error = new TableTask();
			table_error.setTableId(table_id);
			table_error.setStartDate(new Date());
			table_error.setEndDate(new Date());
			table_error.setStatus(status);//5失败
			table_error.setRetmessage(StringUtils.getRetMessage("判断源表是否为空异常::"+e.getMessage(), 300));
			TableTaskManager.updateTableTask(table_error);
			return label;
		}
		
		
		//if中为空表
		if(!isTableNull){
			super.updateTableTaskStatusStartDateEndDate(table_id,"retCode=9064;retMessage="+tableName+"数据量为空",4);
			//修改源数据量
			super.updateSourceCount(table_id);
			return label;
		}
		
		// 获取脱敏方式1.分页2.分区3.分块4.shell工具 6.exp_load
		String maskWay = tableTask.getMaskWay();
		boolean needTempTable = true;
		//是否需要临时表(原表更新方式)
		if(ContantsUtils.MASK_WAY_ORACLEUPDATE.equalsIgnoreCase(maskWay)
		|| ContantsUtils.MASK_WAY_LAND_HDFS.equalsIgnoreCase(maskWay)	//exp_load	
		){
			needTempTable = false;
		}
		
		//移除虚拟列
		String cols ="";
		try {
			cols = OracleHelper.removeVirtualColumns("ORACLE",sourceConn,super.getColumns(tableTask.getTableId()),tableTask);
		} catch (Exception e) {
			e.printStackTrace();
			logger.error("retCode=9051;retMessage=["+tableTask.getTableOwner()+"."+tableTask.getTableName()+"] 移除虚拟列失败:"+e.getMessage());
			TableTaskManager.updateFinishTableTask(table_id,5,"移除虚拟列失败::"+e.getMessage(),users.getUserId());
			TableTask table_error = new TableTask();
			table_error.setTableId(table_id);
			table_error.setStartDate(new Date());
			table_error.setEndDate(new Date());
			table_error.setStatus(TaskStatusContants.TABLE_TASK_STATUS_FAILURE);//5失败
			table_error.setRetmessage("移除虚拟列失败!::"+e.getMessage());
			TableTaskManager.updateTableTask(table_error);
			//更新表的历史记录
			super.updateTaleHis(tableTask, task);
			Helper.insertTableErrorInf(task, tableTask,"", "", "", 0, "移除虚拟列异常:"+e.getMessage());
			label = true;
			return label;
		}
		
		List<String> split_sql_list = new ArrayList<String>();
		try {
			if (ContantsUtils.MASK_WAY_PAGING.equalsIgnoreCase(maskWay)) { // 分页
				split_sql_list = OracleHelper.getPagingTableSQL(tableTask,
						isSysCount, tableTask.getTableOwner(),
						tableTask.getTableName(), cols,
						tableTask.getSplitNumber(), sourceConn,sourceCount);
			} else if (ContantsUtils.MASK_WAY_PARTITION.equalsIgnoreCase(maskWay)
					|| (ContantsUtils.MASK_WAY_ORACLEUPDATE.equalsIgnoreCase(maskWay) && 
							"Y".equalsIgnoreCase(tableTask.getPartitionTable()))) { // 分区或者是原表更新,且是分区表
				split_sql_list = OracleHelper.getPartitionsTableSQL(
						tableTask.getTableOwner(), tableTask
								.getTableName(), cols,
						tableTask.getSplitNumber(), sourceConn,tableTask);
			} else if (ContantsUtils.MASK_WAY_BLOCK.equalsIgnoreCase(maskWay)) { // 分块
				split_sql_list = OracleHelper.getBigTabSplitSQL(
						isSysCount, tableTask.getTableOwner(),
						tableTask.getTableName(), cols,
						tableTask.getSplitNumber(), sourceConn,sourceCount);
			}else if(ContantsUtils.MASK_WAY_ORACLEUPDATE.equalsIgnoreCase(maskWay)){//原表更新分块
				split_sql_list = OracleHelper.getLocalUpdateBigTabSplitSQL(
						isSysCount, tableTask.getTableOwner(),
						tableTask.getTableName(), cols,
						tableTask.getSplitNumber(), sourceConn,sourceCount);
			}else if (ContantsUtils.MASK_WAY_SHELL_TOOL.equalsIgnoreCase(maskWay)) { // shell工具
				//暂不处理
			}else if(ContantsUtils.MASK_WAY_LAND_HDFS.equalsIgnoreCase(maskWay)){//6.exp_load
				
				List exp_load_list = new ArrayList<String>();
				exp_load_list.add("exp_load");
				split_sql_list = exp_load_list;
			}
			
			
		} catch (SQLException e) {
			
			e.printStackTrace();
			logger.error("retCode=9052;retMessage=["+tableTask.getTableOwner()+"."+tableTask.getTableName()+"] 获取线程分割SQL失败:"+e.getMessage());
			TableTask table_failure = new TableTask();
			table_failure.setTableId(tableTask.getTableId());
			table_failure.setEndDate(new Date());
			table_failure.setLastUpdatedBy(users.getUserId());
			table_failure.setLastUpdateDate(new Date());
			table_failure.setRetmessage("获取线程分割sql失败：" + e.getMessage());
			table_failure.setStatus(TaskStatusContants.TABLE_TASK_STATUS_FAILURE);// 5失败
			TableTaskManager.updateTableTask(table_failure);
			//更新表的历史记录
			super.updateTaleHis(tableTask, task);
			Helper.insertTableErrorInf(task, tableTask,"", "", "", 0, "获取线程分割sql异常:"+e.getMessage());
			return label;
		}
		// 删除分页线程记录
		super.deleteTablePagingByTableId(tableTask.getTableId());

		// 分页sql插入分页表
		TablePagingMapper tpm = (TablePagingMapper) SpringUtil.getBean("tablePagingMapper");
		if(null == split_sql_list || split_sql_list.size() <= 0){
			logger.error(tableTask.getTableOwner()+"."+tableTask.getTableName()+"线程分割sql为空");
			return label;
		}
		
		if(needTempTable){
			if(startFlag){
				String dropTableSql = "drop table " + tableTmp;
				try{
					DBUtils.executeSql(dropTableSql, sourceConn);
					logger.info("retCode=9066;retMessage=重新执行，删除临时表成功");
				}catch(Exception e){
					logger.error("retCode=9065;retMessage=重新执行，删除临时表失败:" + e.getMessage());
				}
			}
		}
		// 插入复制到临时表的分页语句
		for (int i = 0; i < split_sql_list.size(); i++) {
			if(copyTaskPool.IS_POOL_STOP && maskingPool.IS_POOL_STOP){
				label = true;
				return label;
			}
			if(needTempTable){//需要临时表
				// 获取脱敏的分页sql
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
			}else{
				TablePaging copy_tablePaging = new TablePaging();
				copy_tablePaging.setId(UUIDUtil.getUUID());
				copy_tablePaging.setSeq(i + 1);
				copy_tablePaging.setTableId(tableTask.getTableId());
				copy_tablePaging.setTaskId(task.getId());
				copy_tablePaging.setPagingType(2);//2 脱敏到源库
				copy_tablePaging.setQuerysql(split_sql_list.get(i));
				copy_tablePaging.setCreatedBy(this.users.getUserId());
				copy_tablePaging.setStatus(0);// 默认设置状态：1执行中；2成功；3失败；
				copy_tablePaging.setCreationDate(new Date());
				copy_tablePaging.setLastUpdateDate(new Date());
				tpm.insert(copy_tablePaging);
			}
		}
		
		if(startFlag || status == TaskStatusContants.TABLE_TASK_STATUS_PRE_COMPLETE || 
				status == TaskStatusContants.TABLE_TASK_STATUS_SUCCEED || 
				status == TaskStatusContants.TABLE_TASK_STATUS_FAILURE || 
				status == TaskStatusContants.TABLE_TASK_STATUS_CREATE_TMP_FAILURE){//创建临时表>复制数据>清除源表数据>开启脱敏线程
			try{
				if(needTempTable){//需要临时表,创建临时表
					String tableSql = tableTask.getCreateTableSql();
					DBUtils.executeSql(tableSql, sourceConn);
					logger.info("retCode=9054;retMessage=创建临时表成功");
					super.updateTableTaskStatusByTableID(tableTask.getTableId(), "retCode=9054;retMessage=创建临时表成功", TaskStatusContants.TABLE_TASK_STATUS_CREATE_TMP_SUCCEED);
					tableTask.setRetmessage("retCode=9054;retMessage=创建临时表成功");
					tableTask.setStatus(TaskStatusContants.TABLE_TASK_STATUS_CREATE_TMP_SUCCEED);
				}
			}catch(Exception e){
				e.printStackTrace();
				logger.error("retCode=9055;retMessage=创建临时表失败:" + e.getMessage());
				super.updateTableTaskStatus(tableTask.getTableId(), "retCode=9055;retMessage=创建临时表失败:"+ e.getMessage(), TaskStatusContants.TABLE_TASK_STATUS_CREATE_TMP_FAILURE);
				//更新表的历史记录
				super.updateTaleHis(tableTask, task);
				Helper.insertTableErrorInf(task, tableTask,tableTmp, "", "", 0, "创建临时表异常:"+e.getMessage());
				return label; 
			}
		}else if(startFlag || status == TaskStatusContants.TABLE_TASK_STATUS_CREATE_TMP_SUCCEED || 
				   status == TaskStatusContants.TABLE_TASK_STATUS_COPY_DATA_TO_TMP_FAILURE){//复制数据>清除源表数据>开启脱敏线程
			
			if(needTempTable){//需要临时表,创建临时表
			}
			//临时表可能有复制的数据   需要清除下临时表
			truncateTmpTab(tableTmp,sourceConn);
			
		}
		
		if(ContantsUtils.MASK_WAY_ORACLEUPDATE.equalsIgnoreCase(maskWay)){//源表更新
			this.run_table_task_update(tableTask,tableTmp,tableName,helper,cols);
		}else if(ContantsUtils.MASK_WAY_LAND_HDFS.equalsIgnoreCase(maskWay)){//exp_load
			this.run_table_task_client(tableTask,tableTmp,tableName,
					cols,this.realPath,this.maskingPool,task.getSourceId(),
					task.getSourceId(),super.getColumns(tableTask.getTableId()).replace("\"", "").split(","));
		}else{
			// 执行主体
			this.run_table_task(tableTask, tableTmp, tableName, helper,cols);
		}
		return label;
		
	
	}
	
	/**
	 * 清除临时表数据
	 * @param tableTmp
	 * @param con
	 * @throws SQLException
	 */
	public void truncateTmpTab(String tableTmp,Connection con) throws SQLException{
		String truncateSql = "truncate table "+tableTmp;
		
		DBUtils.executeSql(truncateSql, con);
	}
	
	
	/**
	 * 判断源表是否为空
	 * 空则返回false 
	 * 非空则返回 true
	 * @param conn
	 * @param tableName
	 * @return
	 */
	public boolean isNull(Connection conn,String tableName)throws Exception{
		boolean isNull =false;
		String isNullTableSql = "select count(*) from " +tableName+" where rownum = 1 ";
		try{
			long count = DBUtils.queryCount(isNullTableSql, conn);
			if(count>=1){
				isNull = true;
			}
		}catch(Exception e){
			e.printStackTrace();
			logger.error("retCode=9064;retMessage="+tableName+"判断表是否为空异常:"+e.getMessage());
			throw new Exception(e);

		}
		return isNull;
	}
	
	/**
	 * UPDATE方式脱敏
	 */
	private void run_table_task_update(TableTask tableTask, String tableTmp, String tableName, Helper helper, String cols) {
		TablePagingMapper tpm = (TablePagingMapper) SpringUtil.getBean("tablePagingMapper");
		List<TablePaging> list = tpm.getTablePagingListByTableIdAndPagingType(tableTask.getTableId(),2);
		//获取数据库字符集
		SourceTargetDefMapper source = (SourceTargetDefMapper) SpringUtil.getBean("sourceTargetDefMapper");
		SourceTargetDef sourceTargetDef = source.selectByPrimaryKey(this.task.getSourceId());
		String databasecharacter=sourceTargetDef.getFileCharset();
		addTask:for (int i = 0; i < list.size(); i++) {
			TablePaging tablePaging =list.get(i);
			// 分页方式update
			OracleLocalUpdateThread updateThread = new OracleLocalUpdateThread(task,tableName, tableTask,
					tablePaging.getQuerysql(),tablePaging.getId(),realPath,tableTmp,i,databasecharacter);
			
			while(true){
				if(copyTaskPool.IS_POOL_STOP && maskingPool.IS_POOL_STOP){
					logger.info("任务终止，添加线程终止...");
					break addTask;
				}
				try {
					Thread.sleep(1000);
				} catch (InterruptedException e) {
					e.printStackTrace();
				}
				if(this.maskingPool.taskQueue.size()<=ContantsUtils.QUEUE_SIZE){
					this.copyTaskPool.addExecuteTask(updateThread);
					logger.info("Oracle:"+tableTask.getTableOwner()+"."+ tableTask.getTableName()+"复制线程"+i+"加入线程池..");
					break;
				}
				
			}
		}
	}
	
	/**
	 * 执行主体
	 * @param tableTask
	 * @param tableTmp
	 * @param tableName
	 * @param helper
	 * @param cols
	 */
	private void run_table_task(TableTask tableTask, String tableTmp,String tableName, Helper helper, String cols) {
		TablePagingMapper tpm = (TablePagingMapper) SpringUtil.getBean("tablePagingMapper");
		//查询复制线程分页SQL
		List<TablePaging> list = tpm.getTablePagingListByTableIdAndPagingType(tableTask.getTableId(), 1);
		SourceTargetDefMapper source = (SourceTargetDefMapper) SpringUtil.getBean("sourceTargetDefMapper");
		SourceTargetDef sourceTargetDef = source.selectByPrimaryKey(this.task.getSourceId());
		//获取数据库字符集
		String databasecharacter=sourceTargetDef.getFileCharset();
		addTask:for (int i = 0; i < list.size(); i++) {
			TablePaging tablePaging = list.get(i);
			// 分页方式向临时表复制数据线程
			OracleLocalCopyThread InsertTmpThread = new OracleLocalCopyThread(task,
					this.copyTaskPool,maskingPool, tableTmp, tablePaging.getQuerysql(),
					tableTask, tablePaging.getId(), this.users, tableName,
					helper, realPath, i, cols,databasecharacter,this.sourceCount);
			
			while(true){
				if(copyTaskPool.IS_POOL_STOP && maskingPool.IS_POOL_STOP){
					logger.info("任务终止，添加线程终止...");
					break addTask;
				}
				try {
					Thread.sleep(1000);
				} catch (InterruptedException e) {
					e.printStackTrace();
				}
				if(this.maskingPool.taskQueue.size()<=ContantsUtils.QUEUE_SIZE){
					this.copyTaskPool.addExecuteTask(InsertTmpThread);
					logger.info("ORACLE["+tableTask.getTableOwner()+"."+ tableTask.getTableName()+"]脱敏线程"+i+"加入线程池..");
					break;
				}
			}
		}
	}
	
	
	/**
	 * UPDATE方式脱敏
	 */
	private void run_table_task_client(TableTask tableTask, String tableTmp, String tableName, 
			String cols,String realPath,ThreadPool maskingPool, String sourceDefId, String targetDefId,
			String[] colums) {
		TablePagingMapper tpm = (TablePagingMapper) SpringUtil.getBean("tablePagingMapper");
		List<TablePaging> list = tpm.getTablePagingListByTableIdAndPagingType(tableTask.getTableId(),2);
		//获取数据库字符集
		SourceTargetDefMapper source = (SourceTargetDefMapper) SpringUtil.getBean("sourceTargetDefMapper");
		SourceTargetDef sourceTargetDef = source.selectByPrimaryKey(this.task.getSourceId());
		String databasecharacter=sourceTargetDef.getFileCharset();
		addTask:for (int i = 0; i < list.size(); i++) {
			
			TablePaging tablePaging =list.get(i);
			// 分页方式update
			OracleLocalExportInsertThread updateThread = new OracleLocalExportInsertThread(task,tableName, tableTask,
					cols,realPath,maskingPool,sourceDefId,targetDefId,colums);
			
			//OracleLocalExportLoadThread updateThread = new OracleLocalExportLoadThread(task,tableName, tableTask,
			//				cols,realPath,maskingPool,sourceDefId,targetDefId,colums);
			
			while(true){
				if(copyTaskPool.IS_POOL_STOP && maskingPool.IS_POOL_STOP){
					logger.info("任务终止，添加线程终止...");
					break addTask;
				}
				try {
					Thread.sleep(1000);
				} catch (InterruptedException e) {
					e.printStackTrace();
				}
				if(this.maskingPool.taskQueue.size()<=ContantsUtils.QUEUE_SIZE){
					this.copyTaskPool.addExecuteTask(updateThread);
					logger.info("Oracle:"+tableTask.getTableOwner()+"."+ tableTask.getTableName()+"复制线程"+i+"加入线程池..");
					break;
				}
				
			}
		}
	}

}
