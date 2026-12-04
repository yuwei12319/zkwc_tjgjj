package com.ux.mask;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Date;
import java.util.LinkedList;
import java.util.List;

import org.apache.log4j.Logger;

import com.core.mask.DbToDbTask;
import com.core.mask.TableTaskManager;
import com.core.mask.TaskManager;
import com.core.pool.ThreadPool;
import com.core.utils.ConnectionBroker;
import com.core.utils.ContantsUtils;
import com.core.utils.DBUtils;
import com.core.utils.Helper;
import com.core.utils.StringUtils;
import com.core.utils.UbLogUtils;

import com.mysql.mask.hload.db2db.HloadMysqlToMysqlThread;
import com.mysql.mask.load.LoadMysqlToMysqlThread;
import com.mysql.utils.MysqlUtils;
import com.zhhr.dao.SourceTargetDefMapper;
import com.zhhr.dao.TableColumnsTaskMapper;
import com.zhhr.dao.TablePagingMapper;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.TableColumnsTask;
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
 * @author zhangxiaoshan
 *
 */
public class UxDBToMysqlTask extends DbToDbTask {

	Logger logger = Logger.getLogger(UxDBToMysqlTask.class);

	Task task = null;
	TableTask tableTask = null;
	ThreadPool pool = null;
	Users users = null;

	boolean isTaskRun = false; // 任务线程池
	boolean isTableTaskRun = false; // 表任务线程池
	String realPath = null;
	
	boolean startFlag=false;//启动任务的开关,重启为执行所有任务,启动是执行除了成功之外的
	public UxDBToMysqlTask(ThreadPool pool, Task task, Users users,String realPath,Boolean flag) {
		this.pool = pool;
		this.task = task;
		this.users = users;
		this.isTaskRun = true;
		this.realPath = realPath;
		this.startFlag=flag;
	}

	public UxDBToMysqlTask(ThreadPool pool, Task task, TableTask tableTask,Users users,String realPath) {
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
			conn = ob.makeMysqlConnection(sourceTargetId);
		} catch (Exception e) {
			e.printStackTrace();
		}
		return conn;
	}
	
	
	public SourceTargetDef getSourceTargetDef(String sourceTargetId) throws Exception {
		ConnectionBroker  ob = new ConnectionBroker();
		return ob.getSourceTargetDef(sourceTargetId);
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
			//select count(*) from INFORMATION_SCHEMA.`TABLES`  where TABLE_SCHEMA =''  and  TABLE_NAME=''
			String check_target_table = "select count(*) num  from INFORMATION_SCHEMA.`TABLES`  where TABLE_SCHEMA ='"
					+ tableTask.getTargetTableOwner()
					+ "' and TABLE_NAME='"
					+ tableTask.getTargetTableName() + "'";
			ResultSet rs_check = st_target_create
					.executeQuery(check_target_table);
			String sql_create = tableTask.getCreateTableSql();
			logger.info(tableTask.getTargetTableOwner()+"."+tableTask.getTargetTableName()+"建表语句::"+sql_create);
			if (null != rs_check && rs_check.next()
					&& (rs_check.getInt("num") > 0)) {
				// 有目标表的情况下
				if ("Y".equalsIgnoreCase(tableTask.getRebuildTarget())) {
					// 重建目标表:N不重建;Y重建',
					// 当目标数据库有目标表清空下，先drop目标表
					String drop_sql = "drop table `"+ tableTask.getTargetTableOwner() + "`.`"+ tableTask.getTargetTableName()+"`";
					
					try{
						st_target_create.execute(drop_sql);
					}catch(Exception e){
							logger.error(tableTask.getTargetTableOwner()+"."+tableTask.getTargetTableName()+"删表异常::"+e.getMessage()+"||删表语句=:"+drop_sql);
							throw new SQLException(e.getMessage());
					}
					
					String[] sqls = sql_create.split("；");
					for (int i = 0; i < sqls.length; i++) {
					//	st_target_create.execute(sqls[i]);
						
						try{
							st_target_create.execute(sqls[i]);	
						}catch(Exception e){
							if(i==0){
								logger.error(tableTask.getTargetTableOwner()+"."+tableTask.getTargetTableName()+"建表异常::"+e.getMessage()+"||建表语句=:"+sqls[i]);
								throw new SQLException(e.getMessage());
							}else{
								logger.error(tableTask.getTargetTableOwner()+"."+tableTask.getTargetTableName()+"建表其他异常可忽略::"+e.getMessage()+"||建表语句=:"+sqls[i]);
								e.printStackTrace();
							}
						}
					}
				}

			} else {
				// 没有目标表的情况下直接创建
				String[] sqls = sql_create.split("；");
				for (int i = 0; i < sqls.length; i++) {
					
					try{
						st_target_create.execute(sqls[i]);	
					}catch(Exception e){
						if(i==0){
							logger.error(tableTask.getTargetTableOwner()+"."+tableTask.getTargetTableName()+"建表异常::"+e.getMessage()+"||建表语句=:"+sqls[i]);
							throw new SQLException(e.getMessage());
						}else{
							logger.error(tableTask.getTargetTableOwner()+"."+tableTask.getTargetTableName()+"建表其他异常可忽略::"+e.getMessage()+"||建表语句=:"+sqls[i]);
							e.printStackTrace();
						}
					}
					
				}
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
	//	if (null != task.getTruncatetgtdata() && 1 == task.getTruncatetgtdata()) {
			if (null != tableTask.getSubcategory() && "Y".equals(tableTask.getSubcategory())) {	
				Statement target_create = targetConn.createStatement();
				String trucate_table = "truncate table `"
						+ tableTask.getTargetTableOwner() + "`.`"
						+ tableTask.getTargetTableName() +"`";
				logger.debug("trucate_table:" + trucate_table);
				
				logger.info(tableTask.getTableOwner()+"."+tableTask.getTableName()+"清空表start...");
				
				boolean flag = target_create.execute(trucate_table);
				
				logger.info(tableTask.getTableOwner()+"."+tableTask.getTableName()+"清空表end...");
				
				
				logger.debug(flag + ":" + flag);
				target_create.close();
			
		}

	}
	
	public void run() {

		// 1.初始化资源
		Connection sourceConn = getDbConnection(this.task.getSourceId());
		Connection targetConn = getDbConnection(this.task.getTargetId());
		
	//	String primaryKey = ParamUtil.getParamValue("MYSQLPRIKEY");
		
	//	logger.info(">>>primaryKey===:"+primaryKey);
		
		
	//	}
		
	//	logger.info(">>>column_key===:"+column_key);
		
		SourceTargetDef sourceDef = null;
		try {
			sourceDef = getSourceTargetDef(this.task.getSourceId());
		} catch (Exception e1) {
			// TODO Auto-generated catch block
			e1.printStackTrace();
		}
		
		SourceTargetDef targetDef = null;
		try {
			targetDef = getSourceTargetDef(this.task.getTargetId());
		} catch (Exception e1) {
			// TODO Auto-generated catch block
			e1.printStackTrace();
		}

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

		TaskHis taskHis = null;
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
		SourceTargetDefMapper source = (SourceTargetDefMapper) SpringUtil.getBean("sourceTargetDefMapper");
		SourceTargetDef sourceTargetDef = source.selectByPrimaryKey(this.task.getSourceId());
		//分页sql插入分页表
		TablePagingMapper tpm = (TablePagingMapper) SpringUtil.getBean("tablePagingMapper");
		
		tableTaskList:for (TableTask table : list) {
			
			
			String column_key = null;
			int key_size=0;
			
		//	if(null != primaryKey && !primaryKey.trim().equals("")&& primaryKey.trim().equals("Y")){
				TableColumnsTaskMapper tableColumnsTaskDm=(TableColumnsTaskMapper) SpringUtil.getBean("tableColumnsTaskMapper");
			//	List<String> cols = tableColumnsTaskDm.getKeyColsByid(this.tableTask.getTableId());
				List<TableColumnsTask> TableColumnsTasks = tableColumnsTaskDm.getTableColumnsTaskListByTableIdOnlyDisable(table.getTableId());
				for(TableColumnsTask TableColumnsTask:TableColumnsTasks){
					// FK_TAG               char(1) default 'N' comment '外键【Y外键，N非外键】',
					//DATA_TYPE            varchar(512) comment '字段类型',
					logger.info("TableColumnsTask.getColumnName()==:"+TableColumnsTask.getColumnName());
					logger.info("TableColumnsTask.getPkFlag()==:"+TableColumnsTask.getPkFlag());
					if(TableColumnsTask.getPkFlag().equals("Y")){
						/**
						 * INTEGER   TINYINT SMALLINT  MEDIUMINT  BIGINT 
						 */
						if(MysqlUtils.examineNumberColType(TableColumnsTask.getDataType())){
							column_key = TableColumnsTask.getColumnName();
						
						}
						
						key_size++;
					}
				}
			
			
			
			
			boolean tag=false;
			super.insertBranchHis(taskHis, table);//插入表任务
			table_id = table.getTableId();
			//d.更新表任务状态，开始时间,清空结束时间
			TableTaskManager.updateNullTableTaskStartDate(table_id);//清空开始时间
			TableTaskManager.updateNullTableTaskEndDate(table_id);//清空结束时间
			TableTaskManager.updateNullTableTaskRetMessage(table_id);//清空返回信息
		//	TableTaskManager.updateTableTaskStatus(table_id, 8);//更新状态为等待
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
			String tableName = "`" + table.getTableOwner() + "`.`" + table.getTableName() + "`";
			
			logger.info(table.getTableOwner()+"."+table.getTableName()+"判断是否为空表start...");
			
			boolean isTableNull = false;
			
			try{
				isTableNull = isNull(sourceConn,tableName);
			}catch(Exception e){
			e.printStackTrace();
				super.updateTableTaskStatusStartDateEndDate(table_id,StringUtils.getRetMessage("判断源表是否为空异常::"+e.getMessage(), 300),5);
				continue;
			}
			//if中为空表
			if(!isTableNull){
				super.updateTableTaskStatusStartDateEndDate(table_id,"retCode=9064;retMessage="+tableName+"数据量为空",4);
				//修改源数据量
				super.updateSourceCount(table_id);
				continue;
			}
			
			logger.info(table.getTableOwner()+"."+table.getTableName()+"判断是否为空表end...");
			
			// e.执行主体
			List<String> split_sql_list =null;
			//子集抽取，获取条件
			String condition = " WHERE 1 = 1 ";
			if(table.getExecuteCondition() != null && !"".equals(table.getExecuteCondition())){
				condition += "AND " + table.getExecuteCondition();
			}
			try {
				// 删除分页线程记录
				super.deleteTablePagingByTableId(table.getTableId());
				if(null == sourceConn || sourceConn.isClosed()){
					logger.error(table.getTableOwner()+"."+table.getTableName()+"源连接为空!重新获取连接!");
					sourceConn = getDbConnection(this.task.getSourceId());
				}
				
				long sourceCount = 0l;
				logger.info(table.getTableOwner()+"."+table.getTableName()+"获取表数据量中count(1)..");
				if(table.getExecuteCondition() != null && !"".equals(table.getExecuteCondition())){
					sourceCount = MysqlUtils.getSourceCountByCondition(table.getTableOwner(), table.getTableName(), sourceConn, condition);
				}else{
					
					
					
					
					
				//	if(null != primaryKey && !primaryKey.trim().equals("")&& primaryKey.trim().equals("Y")  && null != column_key){
					if(key_size ==1  && null != column_key){
						sourceCount = MysqlUtils.getSourceCountByPrimaryKey(isSysCount, table.getTableOwner(), table.getTableName(), sourceConn,column_key);
					}else{
						sourceCount = MysqlUtils.getSourceCount(isSysCount, table.getTableOwner(), table.getTableName(), sourceConn);
					}
				}
				logger.info(table.getTableOwner()+"."+table.getTableName()+"获取表数据量完成!");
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
							continue tableTaskList;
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
							split_sql_list = MysqlUtils.getPagingTableSQLByCondition(table.getTableOwner(), table
									.getTableName(), super.getColumns(table
									.getTableId()), table.getSplitNumber(), sourceConn,sourceCount,condition);	
						}else{


							//if(null != primaryKey && !primaryKey.trim().equals("")&& primaryKey.trim().equals("Y")  && null != column_key){
							/*	if(key_size ==1  && null != column_key){
									
								split_sql_list = MysqlUtils.getPagingTableSQLByPrimaryKey(isSysCount,table.getTableOwner(), table
										.getTableName(), super.getColumns(table
										.getTableId()), table.getSplitNumber(), sourceConn,sourceCount,column_key);	
								
								
							}else{*/
								split_sql_list = MysqlUtils.getPagingTableSQL(table.getTableId(),isSysCount,table.getTableOwner(), table
										.getTableName(), super.getColumns(table
										.getTableId()), table.getSplitNumber(), sourceConn,sourceCount);	
									
						//	}
							
							
							
							
						}
					} else if (ContantsUtils.MASK_WAY_PARTITION
							.equalsIgnoreCase(maskWay)) { // 分区
						//子集抽取
						if(table.getExecuteCondition() != null && !"".equals(table.getExecuteCondition())){
							split_sql_list = MysqlUtils.getPagingTableSQLByCondition(table.getTableOwner(), table
									.getTableName(), super.getColumns(table
									.getTableId()), table.getSplitNumber(), sourceConn,sourceCount,condition);	
						}else{
							split_sql_list = MysqlUtils.getPagingTableSQL(table.getTableId(),isSysCount,table.getTableOwner(), table
									.getTableName(), super.getColumns(table
									.getTableId()), table.getSplitNumber(), sourceConn,sourceCount);	
						}
					} else if (ContantsUtils.MASK_WAY_BLOCK.equalsIgnoreCase(maskWay)) { // 分块
						
		
					} else if (ContantsUtils.MASK_WAY_SHELL_TOOL
							.equalsIgnoreCase(maskWay)) { // shell工具
		
					}else if(ContantsUtils.MASK_WAY_HLOAD.equalsIgnoreCase(maskWay)){//Hload方式脱敏
						tag =true;
						TablePaging tablePaging = new TablePaging();
						tablePaging.setId(UUIDUtil.getUUID());
						tablePaging.setSeq(1);
						tablePaging.setTableId(table.getTableId());
						tablePaging.setTaskId(task.getId());
						tablePaging.setPagingType(4);//2=脱敏sql   4hload方式脱敏
						tablePaging.setQuerysql(" ");
						tablePaging.setCreatedBy(this.users.getUserId());
						tablePaging.setStatus(0);// 默认设置状态：1执行中；2成功；3失败；
						tablePaging.setCreationDate(new Date());
						tablePaging.setLastUpdateDate(new Date());
						tpm.insert(tablePaging);
					}else if(ContantsUtils.MASK_WAY_DBLOAD.equalsIgnoreCase(maskWay)){//DBload方式脱敏
						tag =true;
						TablePaging tablePaging = new TablePaging();
						tablePaging.setId(UUIDUtil.getUUID());
						tablePaging.setSeq(1);
						tablePaging.setTableId(table.getTableId());
						tablePaging.setTaskId(task.getId());
						tablePaging.setPagingType(5);//2=脱敏sql   4hload方式脱敏   load方式脱敏
						tablePaging.setQuerysql(" ");
						tablePaging.setCreatedBy(this.users.getUserId());
						tablePaging.setStatus(0);// 默认设置状态：1执行中；2成功；3失败；
						tablePaging.setCreationDate(new Date());
						tablePaging.setLastUpdateDate(new Date());
						tpm.insert(tablePaging);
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
		//	super.deleteTablePagingByTableId(table.getTableId());
			//判断行数是否为零，如果为零则跳过执行
			//if(table.getSourceCount()<=0){//行数
			logger.info(">>脱敏>>::"+(null==split_sql_list || split_sql_list.size()<=0));
			if((null==split_sql_list || split_sql_list.size()<=0)  && tag==false){//行数
				TableTask tableTask_end = new TableTask();
				tableTask_end.setTableId(table.getTableId());
				tableTask_end.setStatus(4);// 4=成功
				tableTask_end.setStartDate(new Date());
				tableTask_end.setEndDate(new Date());
				TableTaskManager.updateTableTask(tableTask_end);
				continue;
			}
			//分页sql插入分页表
			if(split_sql_list!=null && split_sql_list.size()>=1){
			for(int i=0;i<split_sql_list.size();i++){
				if(this.pool.IS_POOL_STOP){
					break tableTaskList;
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
			}
			
			this.run_table_task(table,sourceTargetDef.getFileCharset(),sourceDef,targetDef);

		}

		// 4.检查线程池状态(及任务结束修改状态)
		super.checkTaskState(this.pool, isTaskRun,this.task, isTableTaskRun, this.tableTask);
		//用户行为日志记录
		UbLogUtils.insertUbLog(users,isTableTaskRun?tableTask.getTableId():task.getId(),isTableTaskRun);
		
		super.updateHis(this.task,list);//结束时更新
		
		// 5.回收资源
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
	 * 执行表任务
	 * @param tableTask
	 */
	public void run_table_task(TableTask tableTask,String getFileCharset,SourceTargetDef sourceDef,SourceTargetDef targetDef) {

		    TablePagingMapper tpm = (TablePagingMapper) SpringUtil.getBean("tablePagingMapper");
		    Integer[] types = {2,4,5};
		    List<TablePaging> list = tpm.getTablePagingListByTableIdAndPagingTypes(tableTask.getTableId(),types);
			
			addTask:for (int i = 0; i < list.size(); i++) {
					TablePaging tablePaging =(TablePaging)list.get(i);
					
					
					while(true){
						if(this.pool.IS_POOL_STOP){
							logger.info("任务终止，添加线程终止...");
							break addTask;
						}
						try {
							Thread.sleep(1000);
						} catch (InterruptedException e) {
							e.printStackTrace();
						}
						if(this.pool.taskQueue.size()<=ContantsUtils.QUEUE_SIZE){
							
							if(tablePaging.getPagingType()==4){//4hload方式脱敏
								
								HloadMysqlToMysqlThread thread = new HloadMysqlToMysqlThread(0,pool,task,
										tableTask, task.getSourceId(), tableTask.getTableOwner(),
										tableTask.getTableName(),task.getTargetId(),
										tableTask.getTargetTableOwner(), tableTask.getTargetTableName(),
										null,
										null, isTaskRun,this.realPath,getFileCharset);
								if(null != this.pool){
								this.pool.addExecuteTask(thread);
								}
								
							}if(tablePaging.getPagingType()==5){//5load方式脱敏
								
								LoadMysqlToMysqlThread thread = new LoadMysqlToMysqlThread(0,pool,task,
										tableTask, task.getSourceId(), tableTask.getTableOwner(),
										tableTask.getTableName(),task.getTargetId(),
										tableTask.getTargetTableOwner(), tableTask.getTargetTableName(),
										null,
										null, isTaskRun,this.realPath,getFileCharset,sourceDef,targetDef);
								if(null != this.pool){
								this.pool.addExecuteTask(thread);
								}
							}else{
								
								UxDBToUxDBThread thread = new UxDBToUxDBThread(i,pool,task,
										tableTask, task.getSourceId(), tableTask.getTableOwner(), tableTask.getTableName(),
										task.getTargetId(),
										tableTask.getTargetTableOwner(), tableTask
												.getTargetTableName(), tablePaging.getQuerysql(),
										tablePaging.getId(), isTaskRun,this.realPath,getFileCharset);
								if(null != this.pool){
									this.pool.addExecuteTask(thread);
								}
								
							}
							
							logger.info("MYSQL:"+tableTask.getTableOwner()+"."+ tableTask.getTableName()+"脱敏线程"+i+"加入线程池..");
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
	public boolean isNull(Connection conn,String tableName)throws Exception{

		boolean isNull =false;
		String isNullTableSql = "select count(*) from (select * from " +tableName+" limit 0,1) t";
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
}
