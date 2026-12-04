package com.hive_xh.mask;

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
import com.core.utils.ContantsUtils;
import com.core.utils.Helper;
import com.core.utils.StringEncrypter.EncryptionException;
import com.hive_xh.utils.HiveBroker;
import com.hive_xh.utils.HiveHelper;
import com.zhhr.dao.SourceTargetDefMapper;
import com.zhhr.dao.TableColumnsTaskMapper;
import com.zhhr.dao.TablePagingMapper;
import com.zhhr.dao.TableTaskMapper;
import com.zhhr.dao.TaskMapper;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.TableColumnsTask;
import com.zhhr.entity.TablePaging;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.entity.TaskHis;
import com.zhhr.entity.Users;
import com.zhhr.util.SpringUtil;
import com.zhhr.util.TaskHisUtil;
import com.zhhr.util.UUIDUtil;

public class HiveXhToHiveTask extends DbToDbTask {

	Logger logger = Logger.getLogger(HiveXhToHiveTask.class);

	Task task = null;
	TableTask tableTask = null;
	ThreadPool pool = null;
	Users users = null;

	boolean isTaskRun = false; // 任务线程池
	boolean isTableTaskRun = false; // 表任务线程池
	String realPath = null;
	
	boolean startFlag=false;//启动任务的开关,重启为执行所有任务,启动是执行除了成功之外的
	public HiveXhToHiveTask(ThreadPool pool, Task task, Users users,String realPath,Boolean flag) {
		this.pool = pool;
		this.task = task;
		this.users = users;
		this.isTaskRun = true;
		this.realPath = realPath;
		this.startFlag=flag;
	}

	public HiveXhToHiveTask(ThreadPool pool, Task task, TableTask tableTask,Users users,String realPath) {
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
		HiveBroker hb = new HiveBroker();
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
	 * 创建目标表
	 * 
	 * @param targetConn
	 * @param tableTask
	 */
	public void createTargetTableByPara(Connection targetConn,TableTask tableTask) {
		try {
			Statement st_target_create = targetConn.createStatement();
			
			//Statement st =con.createStatement();
			st_target_create.execute("use "+tableTask.getTargetTableOwner());//切换到目标库
			
			String check_target_table = "show tables like '"+ tableTask.getTargetTableName() + "'";
			ResultSet rs_check = st_target_create.executeQuery(check_target_table);
			String sql_create = tableTask.getCreateTableSql();
			
			//===================
			if(sql_create.indexOf("CLUSTERED BY") < 0){
				
				TableColumnsTaskMapper tctm = (TableColumnsTaskMapper) SpringUtil.getBean("tableColumnsTaskMapper");
				List<TableColumnsTask> list = tctm.getTableColumnsTaskListByTableId(tableTask.getTableId());
				TableColumnsTask tabCol = list.get(0);
				String sql_c[] = sql_create.split("STORED AS");
				//测试用。。。。。。。
				sql_create = sql_c[0] + " CLUSTERED BY ("+tabCol.getColumnName()+") INTO 10 BUCKETS  STORED AS" + sql_c[1];
			}
			//测试用。。。。。。。
			//sql_create = sql_create.replace("ifs_cor_base", "ifs_bor_base");
		    logger.info("sql_create: "+sql_create);
			String[] sql_creates = sql_create.split(";");
			
			if (null != rs_check && rs_check.next()) {
				logger.info("RebuildTarget :"+tableTask.getRebuildTarget());
				// 有目标表的情况下
				if ("Y".equalsIgnoreCase(tableTask.getRebuildTarget())) {
					// 重建目标表:N不重建;Y重建',
					// 当目标数据库有目标表清空下，先drop目标表
					String drop_sql = "drop table "+ tableTask.getTargetTableName();
					st_target_create.execute(drop_sql);
					for (String string : sql_creates) {
						st_target_create.execute(string);
					}
				}

			} else {
				logger.info("没有目标表.....");
				// 没有目标表的情况下直接创建
				for (String string : sql_creates) {
					st_target_create.execute(string);
				}
			}

			rs_check.close();
			st_target_create.close();
		} catch (SQLException e) {
			e.printStackTrace();
		}
	}

	/**
	 * 创建目标表
	 * 
	 * @param targetConn
	 * @param tableTask
	 */
	public void dropTableByPara(Connection targetConn,TableTask tableTask) {
		try {
			Statement st_target_create = targetConn.createStatement();
			
			//Statement st =con.createStatement();
			st_target_create.execute("use "+tableTask.getTargetTableOwner());//切换到目标库
			
			String check_target_table = "show tables like '"+ tableTask.getTargetTableName() + "'";
			ResultSet rs_check = st_target_create.executeQuery(check_target_table);
			
			if (null != rs_check && rs_check.next()) {
				// 有目标表的情况下
				if ("Y".equalsIgnoreCase(tableTask.getRebuildTarget())) {
					// 重建目标表:N不重建;Y重建',
					// 当目标数据库有目标表清空下，先drop目标表
					String drop_sql = "drop table "+ tableTask.getTargetTableName();
					st_target_create.execute(drop_sql);
					logger.info("发现目标表 先drop drop_sql="+drop_sql);
				}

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
		if (null != task.getTruncatetgtdata() && 1 == task.getTruncatetgtdata()) {
			
				Statement target_create = targetConn.createStatement();
				String trucate_table = "truncate table "+ tableTask.getTargetTableName();
				logger.debug("trucate_table:" + trucate_table);
				boolean flag = target_create.execute(trucate_table);
				logger.debug(flag + ":" + flag);
				target_create.close();
			
		}

	}

	@SuppressWarnings("deprecation")
	public void run() {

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

		TaskHis taskHis = null;
		TaskMapper tm = (TaskMapper)SpringUtil.getBean("taskMapper");
		TableTaskMapper ttm = (TableTaskMapper)SpringUtil.getBean("tableTaskMapper");
		// 3.设置状态及开始时间,结束时间
		if (isTaskRun) {
			TaskManager.updateTaskStatus(this.task.getId(), 3);// 3=执行中
			logger.info("<"+this.task.getTaskName()+"> 开始执行");
			TaskManager.updateTaskStartDate(this.task.getId(), new Date());
			TaskManager.updateNullTaskEndDate(this.task.getId());// 结束时间先置空
			
			//记录操作日志===主任务====begin=========
			try {
				taskHis = TaskHisUtil.taskTotaskHis(tm.selectByPrimaryKey(this.task.getId()));
				//taskHis.setSumTotal(list.size());
				TaskHisUtil.insert(taskHis);
			} catch (Exception e) {
				logger.info("<"+this.task.getTaskName()+"> 记录主任务操作日志失败");
			}
			//==============end===================

		} else if(isTableTaskRun) {
			TableTaskManager.updateTableTaskStatus(this.tableTask.getTableId(), 3);
			TaskManager.updateTaskStatus(this.task.getId(), 3);//主任务也设置同步为执行中	
			logger.info("<"+this.tableTask.getTableName()+"> 开始执行");
		}
		String table_id = "" ;
		tableTaskList:for (TableTask table : list) {
			
			table_id = table.getTableId();
			//d.更新表任务状态，开始时间,清空结束时间
		
			TableTaskManager.updateNullTableTaskStartDate(table_id);//清空开始时间
			TableTaskManager.updateNullTableTaskEndDate(table_id);//清空结束时间
			TableTaskManager.updateTableTaskStartDate(table_id, new Date());//表开始时间
			
			// a.选择具体业务方法
			String maskWay = table.getMaskWay();
			
			//测试用。。。。。。。。。。。。。。
			//table.setTargetTableName(table.getTargetTableName().replace("ifs_cor_base", "ifs_bor_base"));
			//*落hdfs文件在倒完数据在创建外部表指向文件路径，所以落hdfs方式此处不创建目标表
			if(!ContantsUtils.MASK_WAY_LAND_HDFS.equalsIgnoreCase(maskWay)){
				// a.创建目标表(根据设置参数创建)
				this.createTargetTableByPara(targetConn, table);

				// b.清空表数据(根据设置参数清空)
				try{
					this.truncateTableData(targetConn, this.task, table);
				}catch(Exception e){
					TableTask table_temp = new TableTask();
					table_temp.setTableId(table_id);
					table_temp.setStartDate(new Date());
					table_temp.setEndDate(new Date());
					//table_temp.setStatus(3);//3执行中
					table_temp.setRetmessage("清除目标表异常:"+e.getMessage());
					//table_temp.setSourceCount(sourceCount);
					table_temp.setStatus(5);//失败
					TableTaskManager.updateTableTask(table_temp);
					logger.error("清除目标表异常:"+e.getMessage());
					Helper.insertTableErrorInf(task, table, "", "", "", 0, "清除目标表异常:" + e.getMessage());
					continue;
				}
			}
			else{
				//drop表
				this.dropTableByPara(targetConn, table);
			}

			

			
			
			
			String isSysCount = table.getIsSysCount();
			
			// e.执行主体
			List<String> split_sql_list =null;
			
			long sourceCount =0;
			
			try {
				sourceCount = HiveHelper.getTableCount(isSysCount, table.getTableOwner(), table.getTableName(), sourceConn);
				
				TableTask table_temp = new TableTask();
				table_temp.setTableId(table_id);
				//table_temp.setStartDate(new Date());
				//table_temp.setStatus(3);//3执行中
				table_temp.setRetmessage(" ");
				table_temp.setSourceCount(sourceCount);
				table_temp.setTargetCount(0L);
				table_temp.setStatus(8);//8等待
				TableTaskManager.updateTableTask(table_temp);
				
				//=====记录操作日志 表任务 begin======
				
				try {
					TaskHis tableTaskHis = TaskHisUtil.tableTaskTotaskHis(ttm.selectByPrimaryKey(table_id),taskHis);
					TaskHisUtil.insert(tableTaskHis);
				} catch (Exception e) {
					logger.info("<"+this.task.getTaskName()+"> 插入表任务操作日志失败");
				}
				//=========end============
				
				logger.debug(table.getTableOwner()+"."+table.getTableName()+"分页类型:"+maskWay+"获取分页开始....");
				Long startTime = System.currentTimeMillis();
					if (ContantsUtils.MASK_WAY_PAGING.equalsIgnoreCase(maskWay)) {
						//分页 		
						split_sql_list = HiveHelper.getPagingTableSQL(isSysCount,table.getTableOwner(), table
									.getTableName(), super.getColumns(table
									.getTableId()), table.getSplitNumber(), sourceConn,sourceCount);	
		
					}
					else if(ContantsUtils.MASK_WAY_PARTITION.equalsIgnoreCase(maskWay)){
						//分区
						split_sql_list = HiveHelper.getPartitionsPagingTableSQL(isSysCount,table.getTableOwner(), table
								.getTableName(), super.getColumns(table
								.getTableId()), table.getSplitNumber(), sourceConn,sourceCount);
					}
					else if(ContantsUtils.MASK_WAY_LAND_HDFS.equalsIgnoreCase(maskWay)){
						//落hdfs(一表只一个线程)
						split_sql_list = HiveHelper.getTableSql_singleThread(table.getTableOwner(), table.getTableName());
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
				Helper.insertTableErrorInf(task, table, "", "", "", 0, "获取线程分割sql失败:" + e.getMessage());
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

			this.run_table_task(table,maskWay,sourceCount);

		}

		// 4.检查线程池状态(及任务结束修改状态)
		super.checkTaskState(this.pool, isTaskRun,this.task, isTableTaskRun, this.tableTask);
		
		//====更新操作日志============
		try {
			Task ts = tm.selectByPrimaryKey(this.task.getId());
			TaskHis th = TaskHisUtil.taskTotaskHis(ts);
			if(th!=null){
				
				th.setId(ts.getTaskHisId());
				TaskHisUtil.update(th); //更新主任务
			}
			List<TableTask> ls = ttm.getTableTaskByTaskId(this.task.getId());
			for(TableTask tt : ls){//更新表任务
				TaskHis sth = TaskHisUtil.tableTaskTotaskHis(tt, th);
				sth.setId(tt.getTableHisId());
				TaskHisUtil.update(sth);
			}
		} catch (Exception e1) {
			logger.info("<"+this.task.getTaskName()+"> 更新操作日志失败");
		}
		//========================
		// 5.回收资源
		try {
			if (null != sourceConn) {
				sourceConn.close();
				sourceConn = null;
			}
			
		} catch (SQLException e) {
			e.printStackTrace();
		}
		finally{
			this.pool.destroyPool();
		}
	}

	/**
	 * 执行表任务
	 * @param tableTask
	 */
	public void run_table_task(TableTask tableTask,String maskWay,long sourceCount) {

		    TablePagingMapper tpm = (TablePagingMapper) SpringUtil.getBean("tablePagingMapper");
		    List<TablePaging> list = tpm.getTablePagingListByTableIdAndPagingType(tableTask.getTableId(),2);
		    //查询数据库字符集
			SourceTargetDefMapper source = (SourceTargetDefMapper) SpringUtil.getBean("sourceTargetDefMapper");
			SourceTargetDef sourceTargetDef = source.selectByPrimaryKey(this.task.getSourceId());
			String databasecharacter=sourceTargetDef.getFileCharset();
			
			addTask:for (int i = 0; i < list.size(); i++) {
					TablePaging tablePaging =(TablePaging)list.get(i);

//					if(ContantsUtils.MASK_WAY_LAND_HDFS.equalsIgnoreCase(maskWay)){
//						//落hdfs(一表只一个线程)
//						HiveToHiveLandHdfsThread thread = new HiveToHiveLandHdfsThread(i,pool,task,
//								tableTask, task.getSourceId(), tableTask.getTableOwner(), tableTask.getTableName(),
//								task.getTargetId(),
//								tableTask.getTargetTableOwner(), tableTask
//										.getTargetTableName(), tablePaging.getQuerysql(),
//								tablePaging.getId(), isTaskRun,this.realPath,databasecharacter,sourceCount);
//						while(true){
//							if(this.pool.IS_POOL_STOP){
//								logger.info("任务终止，添加线程终止...");
//								break addTask;
//							}
//							try {
//								Thread.sleep(1000);
//							} catch (InterruptedException e) {
//								e.printStackTrace();
//							}
//							if(this.pool.taskQueue.size()<=ContantsUtils.QUEUE_SIZE){
//								this.pool.addExecuteTask(thread);
//								logger.info("HIVE:"+tableTask.getTableOwner()+"."+ tableTask.getTableName()+"脱敏线程"+i+"加入线程池..");
//								break;
//							}
//
//							
//						}
//					}
//					else{
					//测试用。。。。。。。。。。。。。。
					//tableTask.setTargetTableName(tableTask.getTargetTableName().replace("ifs_cor_base", "ifs_bor_base"));
					
						HiveXhToHiveThread thread = new HiveXhToHiveThread(i,pool,task,
								tableTask, task.getSourceId(), tableTask.getTableOwner(), tableTask.getTableName(),
								task.getTargetId(),
								tableTask.getTargetTableOwner(), tableTask
										.getTargetTableName(), tablePaging.getQuerysql(),
								tablePaging.getId(), isTaskRun,this.realPath,databasecharacter);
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
								this.pool.addExecuteTask(thread);
								logger.info("HIVE:"+tableTask.getTableOwner()+"."+ tableTask.getTableName()+"脱敏线程"+i+"加入线程池..");
								break;
							}

							
						}
//					}
					
					
					

					

			}

	}

}