package com.informix.mask.uploadanddbload;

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
import com.core.utils.Helper;
import com.core.utils.UbLogUtils;
import com.informix.utils.InformixUtils;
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
 * 通过upload 到文件 然后脱敏文件
 * 
 * 通过dbload方式导入数据库
 * @author zhangxiaoshan
 *
 */
public class InformixUnLoadAndDbloadInformixTask extends DbToDbTask {

	Logger logger = Logger.getLogger(InformixUnLoadAndDbloadInformixTask.class);

	Task task = null;
	TableTask tableTask = null;
	ThreadPool pool = null;
	Users users = null;

	boolean isTaskRun = false; // 任务线程池
	boolean isTableTaskRun = false; // 表任务线程池
	String realPath = null;
	
	boolean startFlag=false;
	public InformixUnLoadAndDbloadInformixTask(ThreadPool pool, Task task, Users users,String realPath,Boolean flag) {
		this.pool = pool;
		this.task = task;
		this.users = users;
		this.isTaskRun = true;
		this.realPath = realPath;
		this.startFlag=flag;
	}

	public InformixUnLoadAndDbloadInformixTask(ThreadPool pool, Task task, TableTask tableTask,Users users,String realPath) {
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
		Connection conn = null;
		ConnectionBroker connB = new ConnectionBroker();
		try {
			conn = connB.makeInformixConnection(sourceTargetId);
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
	 * 创建目标表
	 * 
	 * @param targetConn
	 * @param tableTask
	 * @throws SQLException 
	 */
	public void createTargetTableByPara(Connection targetConn,
			TableTask tableTask) throws SQLException {
	
			Statement st_target_create = targetConn.createStatement();
			String check_target_table = "select count(*) num from systables where owner='"+tableTask.getTargetTableOwner()+
										"' and tabname = '"+tableTask.getTargetTableName()+"'";
			ResultSet rs_check = st_target_create.executeQuery(check_target_table);
			String sql_create = tableTask.getCreateTableSql();
			System.out.println(sql_create);
			if (null != rs_check && rs_check.next()
					&& (rs_check.getInt("num") > 0)) {
				// 有目标表的情况下
				if ("Y".equalsIgnoreCase(tableTask.getRebuildTarget())) {
					// 重建目标表:N不重建;Y重建',
					// 当目标数据库有目标表清空下，先drop目标表
					String drop_sql = "drop table "+ tableTask.getTargetTableOwner() + "."+ tableTask.getTargetTableName();
					st_target_create.execute(drop_sql);
					st_target_create.execute(sql_create);
				}
			} else {
				// 没有目标表的情况下直接创建
				try{
					st_target_create.execute(sql_create);
				}catch(SQLException e){
					e.printStackTrace();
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
		if (null != task.getTruncatetgtdata() && 1 == task.getTruncatetgtdata()) {
			
				Statement target_create = targetConn.createStatement();
				String trucate_table = "truncate table "
						+ tableTask.getTargetTableOwner() + "."
						+ tableTask.getTargetTableName();
				logger.info("trucate_table:" + trucate_table);
				boolean flag = target_create.execute(trucate_table);
				logger.debug(flag + ":" + flag);
				target_create.close();
			
		}

	}

	public void run() {

		// 1.初始化资源
		Connection sourceConn = getDbConnection(this.task.getSourceId());
		Connection targetConn = getDbConnection(this.task.getTargetId());
		TaskHis taskHis = null;
		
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
		} else {
			list = super.getTableTaskByTableId(this.tableTask.getTableId());
		}

		// 3.设置状态及开始时间,结束时间
		if (isTaskRun) {
			TaskManager.updateTaskStatus(this.task.getId(), 3);// 3=执行中
			TaskManager.updateTaskStartDate(this.task.getId(), new Date());
			TaskManager.updateNullTaskEndDate(this.task.getId());// 结束时间先置空
			
			taskHis = super.insertMainHis(this.task);//插入主任务历史记录
		} else if(isTableTaskRun)  {
			TableTaskManager.updateTableTaskStatus(this.tableTask.getTableId(),3); // 3=执行中
			taskHis = super.insertMainHis(this.task);//插入主任务历史记录
			TaskManager.updateTaskStatus(this.task.getId(), 3);//主任务也设置同步为执行中
			TableTaskManager.updateNullTableTaskEndDate(this.tableTask.getTableId());//清空结束时间
		}
		
		long tabCount = 0L;
		String table_id = "" ;
		
		tableTaskList:for (TableTask table : list) {
			super.insertBranchHis(taskHis,table);//记录表任务  
			String isSysCount = table.getIsSysCount();
			//获取原表数据量
			try {
				if(null == sourceConn || sourceConn.isClosed()){
					logger.error(table.getTableOwner()+"."+table.getTableName()+"源连接为空!重新获取连接!");
					sourceConn = getDbConnection(this.task.getSourceId());
				}
				tabCount = InformixUtils.getSourceCount(isSysCount, table.getTableOwner(), table.getTableName(), sourceConn);
			} catch (SQLException e) {
				logger.error(table.getTableOwner()+"."+table.getTableName()+"获取原表数据异常::"+e.getMessage());
				TableTaskManager.updateFinishTableTask(table_id,5,"获取原表数据异常::"+e.getMessage(),users.getUserId());
				Helper.insertTableErrorInf(task, table, "", "", "", 0,"获取原表数据异常:"+e.getMessage());
			}
			
			table_id = table.getTableId();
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
			
			// a.创建目标表(根据设置参数创建)
			
			try{
				if(null == targetConn || targetConn.isClosed()){
					logger.error(table.getTableOwner()+"."+table.getTableName()+"源连接为空!重新获取连接!");
					targetConn = getDbConnection(this.task.getTargetId());
				}
				this.createTargetTableByPara(targetConn, table);

			}catch(SQLException e){
				logger.error(table.getTableOwner()+"."+table.getTableName()+"创建目标表异常::"+e.getMessage());
				TableTaskManager.updateFinishTableTask(table_id,5,"创建目标表异常::"+e.getMessage(),users.getUserId());
				Helper.insertTableErrorInf(task, table, "", "", "", 0,"创建目标表异常:"+e.getMessage());
				continue;
			}
			try{
				// b.清空表数据(根据设置参数清空)
				this.truncateTableData(targetConn, this.task, table);
			}catch(SQLException e){
				logger.error(table.getTableOwner()+"."+table.getTableName()+"清除目标表异常::"+e.getMessage());
				TableTaskManager.updateFinishTableTask(table_id,5,"清除目标表异常::"+e.getMessage(),users.getUserId());
				Helper.insertTableErrorInf(task, table, "", "", "", 0,"清除目标表异常:"+e.getMessage());
				continue;
			}

			// c.选择具体业务方法
			String maskWay = table.getMaskWay();
			
			
			// 执行主体
			List<String> split_sql_list =null;
			try {
				
					logger.debug(table.getTableOwner()+"."+table.getTableName()+"分页类型:"+maskWay+"获取分页开始....");
					Long startTime = System.currentTimeMillis();
			
					if (ContantsUtils.MASK_WAY_PAGING.equalsIgnoreCase(maskWay)) { // 分页
						split_sql_list = InformixUtils.getColNameByPagingSQL(logger,isSysCount,table.getTableOwner(), table.getTableName(), super.getColumns(table.getTableId()), table.getSplitNumber(), sourceConn,tabCount);	
					}else if (ContantsUtils.MASK_WAY_BLOCK.equalsIgnoreCase(maskWay)) { // 分块
						//分块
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
				Helper.insertTableErrorInf(task, table, "", "", "", 0,"获取线程分割sql异常:"+e.getMessage());
				continue;
			}
			
			// 删除分页线程记录
			super.deleteTablePagingByTableId(table.getTableId());
			//判断行数是否为零，如果为零则跳过执行
			//if(table.getSourceCount()<=0){//行数
			if(null==split_sql_list || split_sql_list.size()<=0){//行数
				TableTask tableTask_end = new TableTask();
				tableTask_end.setStartDate(new Date());
				tableTask_end.setTableId(table.getTableId());
				tableTask_end.setStatus(4);// 4=成功
				tableTask_end.setEndDate(new Date());
				TableTaskManager.updateTableTask(tableTask_end);
				continue;
			}

			//分页sql插入分页表
			TablePagingMapper tpm = (TablePagingMapper) SpringUtil.getBean("tablePagingMapper");
			
			logger.info(table.getTableOwner()+"."+table.getTableName()+"分页sql数量::"+split_sql_list.size());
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
			
			this.run_table_task(table);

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
	public void run_table_task(TableTask tableTask) {

		    TablePagingMapper tpm = (TablePagingMapper) SpringUtil.getBean("tablePagingMapper");
		    SourceTargetDefMapper stdm = (SourceTargetDefMapper) SpringUtil.getBean("sourceTargetDefMapper");
		    SourceTargetDef std = stdm.selectByPrimaryKey(tableTask.getTargetId());
		    List<TablePaging> list = tpm.getTablePagingListByTableIdAndPagingType(tableTask.getTableId(),2);
		    String transferPath = ParamUtil.getParamValue("LOG_FILE_PATH");
		    addTask:for (int i = 0; i < list.size(); i++) {
					TablePaging tablePaging =(TablePaging)list.get(i);
					InformixUnLoadAndDbloadInformixThread thread = new InformixUnLoadAndDbloadInformixThread(i,pool,task,
							tableTask, task.getSourceId(), tableTask.getTableOwner(),
							tableTask.getTableName(),task.getTargetId(),
							tableTask.getTargetTableOwner(), tableTask.getTargetTableName(),
							tablePaging.getQuerysql(),
							tablePaging.getId(), isTaskRun,this.realPath,transferPath,std.getFileCharset());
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
							logger.info("INFORMIX:"+tableTask.getTableOwner()+"."+ tableTask.getTableName()+"线程"+i+"加入线程池..");
							break;
						}

						
					}
					
			}

	}

}
