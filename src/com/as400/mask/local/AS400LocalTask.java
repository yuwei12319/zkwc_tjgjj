package com.as400.mask.local;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Date;
import java.util.LinkedList;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedQueue;

import com.db2.mask.DB2LocalUpdateThread;
import com.db2.mask.DB2V8LocalUpdateThread;
import org.apache.log4j.Logger;

import com.as400.utils.As400Broker;
import com.as400.utils.As400Helper;
import com.core.mask.DbToDbTask;
import com.core.mask.TableTaskManager;
import com.core.mask.TaskManager;
import com.core.pool.ThreadPool;
import com.core.utils.ContantsUtils;
import com.core.utils.DBUtils;
import com.core.utils.Helper;
import com.core.utils.StringUtils;
import com.db2.utils.Db2Helper;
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

public class AS400LocalTask extends DbToDbTask {

	private static Logger logger = Logger.getLogger(AS400LocalTask.class);

	Task task = null;
	ThreadPool maskingPool = null;//脱敏线程
	ThreadPool copyTaskPool=null;//复制到临时表的线程池
	private Users users = null;// 用户信息
	String realPath=null;
	boolean isTaskRun = false; // 任务线程池
	boolean isTableTaskRun = false; // 表任务线程池
	private TableTask table;
	private boolean startFlag;
	
	public AS400LocalTask(ThreadPool localTaskpool,ThreadPool pool, Task task, Users users,String realPath,Boolean flag) {
		this.copyTaskPool=localTaskpool;
		this.maskingPool = pool;
		this.task = task;
		this.users = users;
		this.realPath=realPath;
		this.isTaskRun = true;
		this.startFlag=flag;
	}
	
	public AS400LocalTask(ThreadPool localTaskpool,ThreadPool pool, Task task,TableTask table, Users users,String realPath) {
		this.copyTaskPool=localTaskpool;
		this.maskingPool = pool;
		this.task = task;
		this.users = users;
		this.realPath=realPath;
		this.isTableTaskRun = true;
		this.table = table;
	}

	public Connection getDbConnection(String sourceTargetId) {
		As400Broker ob = new As400Broker();
		Connection conn = ob.getAs400ConnById(sourceTargetId);
		return conn;
	}
	
	@Override
	public int getThreadRowNum() {
		return 0;
	}
	
	@Override
	public LinkedList<?> prepareThread(String sourceOwner) {
		return null;
	}
	
	public void run() {
		
		TaskHis taskHis = null;
		//1.初始化资源
		Connection sourceConn = null;
	/*	if (isTaskRun) {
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
		}*/

		
		if(isTaskRun){
			//更新主任务的状态
			TaskManager.updateTaskStatus(this.task.getId(), 3);// 3=执行中
			TaskManager.updateTaskStartDate(this.task.getId(), new Date());//主任务 设置开始时间
			TaskManager.updateNullTaskEndDate(this.task.getId());//主任务 结束时间先置空
			taskHis = super.insertMainHis(this.task);//插入主任务历史记录
			
		}else{
			TableTaskManager.updateTableTaskStatus(table.getTableId(), 3);
			
			taskHis = super.insertMainHis(this.task);//插入主任务历史记录
		}
		
		try {
			sourceConn = getDbConnection(this.task.getSourceId());
			runTask(  sourceConn, taskHis);
			// 检查线程池状态(及完成后修改状态)
			super.checkLocalMaskingTaskState(copyTaskPool, maskingPool, isTaskRun, task, isTableTaskRun, table);
		
		}catch (Exception e) {
			e.printStackTrace();
		}finally{
				try {
					if(sourceConn!=null && !sourceConn.isClosed()){
						
						sourceConn.close();
						logger.info("数据库连接关闭!!!");
						sourceConn=null;
					}
				} catch (SQLException e) {
					e.printStackTrace();
				}
		}
		// 释放资源
		this.copyTaskPool.destroyPool();
		this.maskingPool.destroyPool();
	}
	private void runTask( Connection sourceConn,TaskHis taskHis) throws SQLException {


		TableTaskMapper tableTaskMapper = (TableTaskMapper) SpringUtil.getBean("tableTaskMapper");
		String localIP = HttpUtils.getLocalIP();
		SourceTargetDef sourceDef = getsourceTargeDefById(this.task.getSourceId());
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
			Double cpuusage = Double.valueOf(ParamUtil.getParamValue("CPUUSAGE")==null?"100":ParamUtil.getParamValue("CPUUSAGE"));
			Double memoryusage = Double.valueOf(ParamUtil.getParamValue("MEMORYUSAGE")==null?"100":ParamUtil.getParamValue("MEMORYUSAGE"));

			String taskId = this.task.getId();
			String tableId = this.table == null ? null : this.table.getTableId();
			
			while (true) {
				tableTask = getTableTask(tableTaskMapper, localIP, cpuusage, memoryusage, taskId, tableId, isTaskRun,
						startFlag);
				if (tableTask == null) {
					break;
				}
				boolean label = runTableTask(tableTask, taskHis, sourceConn,sourceDef,helper);
				if (label) {
					break;
				}
			}
		} else {
			// 单表执行

			if (TEMPIPSTATE.equals(this.table.getAttribute7()) || this.table.getAttribute7() == null) {
				tableTaskMapper.updateIPByTableId(this.table.getTableId(), localIP);
			}

			runTableTask(this.table, taskHis, sourceConn,sourceDef,helper);
		}

	
	}
	private boolean   runTableTask(TableTask tableTask,TaskHis taskHis,Connection sourceConn,SourceTargetDef sourceDef,
			Helper helper) throws SQLException {

		long tabCount = 0L;
		boolean label = false;
		super.insertBranchHis(taskHis, tableTask);//插入表任务	
		
		String isSysCount = tableTask.getIsSysCount();
		int status = tableTask.getStatus();
		//获取原表数据量
		if(null == sourceConn || sourceConn.isClosed()){
			logger.error(table.getTableOwner()+"."+table.getTableName()+"源连接为空!重新获取连接!");
			sourceConn = getDbConnection(this.task.getSourceId());
		}
		// 临时表名
		String tableTmpName = StringUtils.getTmpTableNameOnly(tableTask.getTableOwner(), tableTask.getTableName(), 30);
		
		if(status == TaskStatusContants.TABLE_TASK_STATUS_TRUNCATE_SOURCE_SUCCEED //16	清空源表成功
				|| status == TaskStatusContants.TABLE_TASK_STATUS_MASK_FAILURE){//17	脱敏失败
			tabCount = As400Helper.getSourceCount(isSysCount, tableTask.getTableOwner(), tableTmpName, sourceConn);
		}else{
			tabCount = As400Helper.getSourceCount(isSysCount, tableTask.getTableOwner(), tableTask.getTableName(), sourceConn);
		}
		
		String table_id = tableTask.getTableId();
		//d.更新表任务状态，开始时间,清空结束时间
		TableTask table_temp = new TableTask();
		table_temp.setTableId(table_id);
		table_temp.setRetmessage(" ");
		table_temp.setSourceCount(tabCount);
		table_temp.setTargetCount(0L);
		table_temp.setStatus(8);//8等待
		TableTaskManager.updateTableTask(table_temp);
		TableTaskManager.updateNullTableTaskStartDate(table_id);//清空开始时间
		TableTaskManager.updateNullTableTaskEndDate(table_id);//清空结束时间
		
		try {
			String mark_str = ParamUtil.getParamValue("ROWNUM_MARK");
			long mark = (null==mark_str?0:Long.parseLong(mark_str));
			if(tabCount>=mark){//进行校验
				boolean compareSpace = Helper.compareSpace(tableTask, task);
				if(!compareSpace){
					TableTask table_error = new TableTask();
					table_error.setTableId(table_id);
					table_error.setStartDate(new Date());
					table_error.setEndDate(new Date());
					table_error.setStatus(5);//8等待
					table_error.setRetmessage("表大小超过表空间的剩余容量!");
					TableTaskManager.updateTableTask(table_error);
					return label;
				}
			}
		} catch (Exception e) {
			logger.error("表空间校验失败!继续执行脱敏任务!"+e.getMessage());
		}
		
		//获取脱敏方式1.分页2.分区3.分块4.shell工具
		String maskWay = tableTask.getMaskWay();
		// 获取表名
		String tableName = "\""+tableTask.getTableOwner() + "\".\""
				+ tableTask.getTableName()+"\"";
		// 临时表名
		String tableTmp = "";
		tableTmp = StringUtils.getTmpTableName(tableTask.getTableOwner(),tableTask.getTableName(),30);
		
		if(status == TaskStatusContants.TABLE_TASK_STATUS_DROPTMP_FAILURE){//33删除临时表失败
			
			String dropTableSql = "drop table " + tableTmp;
			try{
				DBUtils.executeSql(dropTableSql, sourceConn);
				logger.info(tableName+"_临时表删除成功!!");
				super.updateTableTaskStatusStartDateEndDate(table_id,"临时表删除成功!",4);
			}catch(SQLException e){
				logger.error(tableName+"_临时表删除失败!!");
				Helper.insertTableErrorInf(task, tableTask,tableTmp, "", "", 0, "删除临时表失败 :"+e.getMessage());
			}
			
			return label;
			
		
		}
		
			boolean isTableNull = false;
		try{
			isTableNull = isNull(sourceConn,tableName);
		}catch(Exception e){
			e.printStackTrace();
			super.updateTableTaskStatusStartDateEndDate(table_id,StringUtils.getRetMessage(tableName+"判断是否为空表异常"+e.getMessage(),300),status);
			return label;
		}

		if(status != TaskStatusContants.TABLE_TASK_STATUS_TRUNCATE_SOURCE_SUCCEED && status != TaskStatusContants.TABLE_TASK_STATUS_MASK_FAILURE){//16 清空源表成功  //17 脱敏失败
			//if中为空表
			if(!isTableNull){
				super.updateTableTaskStatusStartDateEndDate(table_id,"retCode=9064;retMessage="+tableName+"数据量为空",4);
				//更新表的历史记录
				super.updateTaleHis(tableTask, task);
				return label;
			}
		}
		
		
		//重新执行删除临时表
		if(startFlag || status == TaskStatusContants.TABLE_TASK_STATUS_CREATE_TMP_FAILURE){//11	创建临时表失败
			String dropTableSql = "drop table " + tableTmp;
			try{
				DBUtils.executeSql(dropTableSql, sourceConn);
				logger.info("retCode=9066;retMessage=重新执行，删除临时表成功");
			}catch(Exception e){
				logger.error("retCode=9065;retMessage=重新执行，删除临时表失败:" + e.getMessage());
				Helper.insertTableErrorInf(task, tableTask,tableTmp, "", "", 0, "删除临时表失败 :"+e.getMessage());
			}
		}
		
		List<String> split_sql_list =null;
		
		try {
			if (ContantsUtils.MASK_WAY_PAGING.equalsIgnoreCase(maskWay)) { // 分页
				split_sql_list=As400Helper.getPagingTableSQL(isSysCount, tableTask.getTableOwner(), tableTask.getTableName(), super.getColumns(tableTask
						.getTableId()), tableTask.getSplitNumber(), sourceConn,tabCount);
			}else if (ContantsUtils.MASK_WAY_BLOCK.equalsIgnoreCase(maskWay)) { // 分块
//				System.out.println("=in MASK_WAY_BLOCK==");
				split_sql_list=Db2Helper.getBlockPagingSQL(isSysCount,tableTask.getTableOwner(), tableTask.getTableName(),super.getColumns(tableTask
						.getTableId()),tableTask.getSplitNumber(),sourceConn,tabCount);

			}else if (ContantsUtils.MASK_WAY_DB2UPDATE.equalsIgnoreCase(maskWay)) { // UPDATE方式
				/*	split_sql_list = Db2Helper.getBlockPagingSQL(isSysCount, tableTask.getTableOwner(),
							tableTask.getTableName(), super.getColumns(tableTask
									.getTableId()), tableTask.getSplitNumber(), sourceConn, tabCount);*/
				split_sql_list=Db2Helper.getBlockPagingSQL(isSysCount,tableTask.getTableOwner(), tableTask.getTableName(),super.getColumns(tableTask
						.getTableId()),tableTask.getSplitNumber(),sourceConn,tabCount);
			}
		} catch (SQLException e) {
			e.printStackTrace();
			TableTask table_failure = new TableTask();
			table_failure.setTableId(tableTask.getTableId());
			table_failure.setEndDate(new Date());
			table_failure.setLastUpdatedBy(users.getUserId());
			table_failure.setLastUpdateDate(new Date());
			table_failure.setRetmessage("获取线程分割sql失败："+e.getMessage());
			table_failure.setStatus(5);// 5失败
			TableTaskManager.updateTableTask(table_failure);
			Helper.insertTableErrorInf(task, tableTask, "", "", "", 0, "获取线程分割sql失败:"+e.getMessage());
			return label;
		}
		// 删除分页线程记录
		super.deleteTablePagingByTableId(tableTask.getTableId());
	
		//分页sql插入分页表
		TablePagingMapper tpm = (TablePagingMapper) SpringUtil.getBean("tablePagingMapper");
		
		if(null==split_sql_list){
			logger.error("表用户:"+tableTask.getTableOwner()+"||表名:"+tableTask.getTableName()+
					"||脱敏方式:"+tableTask.getMaskWay()+"||"+tableTask.getStoreSize()/1024+"M");
			return label;
		}

		
		for(int i=0;i<split_sql_list.size();i++){
			if(copyTaskPool.IS_POOL_STOP && maskingPool.IS_POOL_STOP){
				label = true;
				return label;
			}
			if(i==0){
				logger.info(">>size>>>"+split_sql_list.size());
			}
			//获取脱敏的分页sql
		//	String mask_split_sql=split_sql_list.get(i).replace(tableName, tableTmp);
			//插入复制到临时表的分页语句

//			if (!ContantsUtils.MASK_WAY_DB2UPDATE.equalsIgnoreCase(maskWay) ) { // UPDATE方式
				TablePaging copy_tablePaging = new TablePaging();
				copy_tablePaging.setId(UUIDUtil.getUUID());
				copy_tablePaging.setSeq(i+1);
				copy_tablePaging.setTableId(tableTask.getTableId());
				copy_tablePaging.setTaskId(task.getId());
				copy_tablePaging.setPagingType(1);//1=复制到分页表sql
				copy_tablePaging.setQuerysql(split_sql_list.get(i));
				copy_tablePaging.setCreatedBy(this.users.getUserId());
				copy_tablePaging.setStatus(0);// 默认设置状态：1执行中；2成功；3失败；
				copy_tablePaging.setCreationDate(new Date());
				copy_tablePaging.setLastUpdateDate(new Date());
				tpm.insert(copy_tablePaging);
//			}else{
//				String  mask_split_sql = split_sql_list.get(i);
//				// 插入本地脱敏的分页语句
//				TablePaging mask_tablePaging = new TablePaging();
//				mask_tablePaging.setId(UUIDUtil.getUUID());
//				mask_tablePaging.setSeq(i + 1);
//				mask_tablePaging.setTableId(tableTask.getTableId());
//				mask_tablePaging.setTaskId(task.getId());
//				mask_tablePaging.setPagingType(2);// 2=脱敏sql
//				mask_tablePaging.setQuerysql(mask_split_sql);
//				mask_tablePaging.setCreatedBy(this.users.getUserId());
//				mask_tablePaging.setStatus(0);// 默认设置状态：1执行中；2成功；3失败；
//				mask_tablePaging.setCreationDate(new Date());
//				mask_tablePaging.setLastUpdateDate(new Date());
//				tpm.insert(mask_tablePaging);
			//}




		}     
		
		
		if(startFlag || status == TaskStatusContants.TABLE_TASK_STATUS_PRE_COMPLETE || //2	预处理完成
				status == TaskStatusContants.TABLE_TASK_STATUS_SUCCEED || //4	成功
				status == TaskStatusContants.TABLE_TASK_STATUS_FAILURE || //5	失败
				status == TaskStatusContants.TABLE_TASK_STATUS_CREATE_TMP_FAILURE){//11	创建临时表失败
			try {
				String tableSql = tableTask.getCreateTableSql();
				logger.info("创建临时表sql=:"+tableSql);
				DBUtils.executeSql(tableSql, sourceConn);
				super.updateTableTaskStatusByTableID(tableTask.getTableId(), "retCode=9054;retMessage=创建临时表成功", TaskStatusContants.TABLE_TASK_STATUS_CREATE_TMP_SUCCEED);
				tableTask.setRetmessage("retCode=9054;retMessage=创建临时表成功");
				tableTask.setStartDate(new Date());
				tableTask.setStatus(TaskStatusContants.TABLE_TASK_STATUS_CREATE_TMP_SUCCEED);
				tableTask.setTargetCount(0L);
				TableTaskManager.updateTableTask(tableTask);
			} catch (Exception e) {// 创建临时表失败
				logger.error("retCode=8998;retMessage=创建临时表失败:"+ e.getMessage());
				super.updateTableTaskStatus(tableTask.getTableId(), "retCode=9055;retMessage=创建临时表失败:"+ e.getMessage(), TaskStatusContants.TABLE_TASK_STATUS_CREATE_TMP_FAILURE);
				Helper.insertTableErrorInf(task, tableTask, "", "", "", 0, "创建临时表失败:"+e.getMessage());
				return label;
			}
			
		}
		//执行主体

		//if (ContantsUtils.MASK_WAY_DB2UPDATE.equalsIgnoreCase(maskWay)) {
		//	this.run_table_task_update(tableTask, tableTmp, tableName, helper, super.getColumns(tableTask
		//			.getTableId()));
		//}else{
			this.run_table_task(tableTask,tableTmp,tableName,helper, tabCount, super.getColumns(tableTask
					.getTableId()), sourceDef);
		//}

		return label;
		//super.updateHis(this.task,list);//结束时更新
	
	}
	/**执行主体
	 * @param tableTask 表任务
	 * @param tableTmp 临时表名
	 * @param tableName 原表名
	 * @param helper 
	 */
	private void run_table_task(TableTask tableTask, String tableTmp, String tableName, Helper helper,long tabCount,String cols,SourceTargetDef sourceDef) {
		TablePagingMapper tpm = (TablePagingMapper) SpringUtil.getBean("tablePagingMapper");
	    List<TablePaging> list = tpm.getTablePagingListByTableIdAndPagingType(tableTask.getTableId(),1);
	    addTask:for (int i = 0; i < list.size(); i++) {
				TablePaging tablePaging =list.get(i);
				// 分页方式向临时表复制数据线程
				AS400LocalInsertTmpThread InsertTmpThread = new AS400LocalInsertTmpThread(task,
						maskingPool,tableTmp, tablePaging.getQuerysql(),tableTask,tablePaging.getId()
						,this.users,tableName,helper,realPath,i,cols,tabCount,sourceDef);
				
				logger.debug("进入队列:::"+i);
				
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
					if(this.copyTaskPool.taskQueue.size()<=ContantsUtils.QUEUE_SIZE){
						this.copyTaskPool.addExecuteTask(InsertTmpThread);
						logger.info(tableName+"第"+tablePaging.getSeq()+"分页复制任务，加入线程池");
						break;
					}

				}
				
				//this.copyTaskPool.addExecuteTask(InsertTmpThread);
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
		boolean isNull =false;
		String isNullTableSql = "select count(*) from " +tableName+" where 1 = 1 FETCH FIRST 1 ROW only";
		try{
			long count = DBUtils.queryCount(isNullTableSql, conn);
			if(count>=1){
				isNull = true;
			}
		}catch(Exception e){
			e.printStackTrace();
			logger.error("retCode=9064;retMessage="+tableName+"判断表是否为空异常:"+e.getMessage());
			//return true;
			throw new Exception(e);
		}
		return isNull;
	}


	/**
	 * UPDATE方式脱敏
	 */
	private void run_table_task_update(TableTask tableTask, String tableTmp, String tableName, Helper helper,
									   String cols) {
		TablePagingMapper tpm = (TablePagingMapper) SpringUtil.getBean("tablePagingMapper");
		List<TablePaging> list = tpm.getTablePagingListByTableIdAndPagingType(tableTask.getTableId(), 2);
		addTask: for (int i = 0; i < list.size(); i++) {
			TablePaging tablePaging = list.get(i);
			// 分页方式update

			// 分页方式update
			AS400LocalUpdateThread updateThread = new AS400LocalUpdateThread(task, tableName, tableTask,
					tablePaging.getQuerysql(), tablePaging.getId(), realPath, tableTmp, i, copyTaskPool,
					maskingPool);
			while (true) {
				if (copyTaskPool.IS_POOL_STOP && maskingPool.IS_POOL_STOP) {
					logger.info("任务终止，添加线程终止...");
					break addTask;
				}
				try {
					Thread.sleep(1000);
				} catch (InterruptedException e) {
					e.printStackTrace();
				}
				if (this.maskingPool.taskQueue.size() <= ContantsUtils.QUEUE_SIZE) {
					this.maskingPool.addExecuteTask(updateThread);
					logger.info("AS400:" + tableTask.getTableOwner() + "." + tableTask.getTableName() + "复制线程" + i
							+ "加入线程池..");
					break;
				}

			}
		}
	}
}