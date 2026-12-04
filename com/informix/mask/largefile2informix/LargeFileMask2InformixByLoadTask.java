package com.informix.mask.largefile2informix;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Date;
import java.util.List;

import org.apache.log4j.Logger;

import com.core.mask.FileToDbTask;
import com.core.mask.TableTaskManager;
import com.core.mask.TaskManager;
import com.core.pool.ThreadPool;
import com.core.utils.ConnectionBroker;
import com.core.utils.ContantsUtils;
import com.core.utils.DBUtils;
import com.core.utils.FileUtils;
import com.core.utils.Helper;
import com.core.utils.UbLogUtils;
import com.db2.mask.filetodb2.FileToDB2Thread;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.entity.TaskHis;
import com.zhhr.entity.Users;

/**
 * 大文件脱敏通过dbload方式到informix数据库
 * @author zhangxiaoshan
 *
 */
public class LargeFileMask2InformixByLoadTask extends FileToDbTask {
	
	Logger logger= Logger.getLogger(LargeFileMask2InformixByLoadTask.class);
	
	Task task = null;
	ThreadPool pool = null;
	Users users = null;
	boolean isTaskRun = false; // 任务线程池
	String realPath = null;
	boolean startFlag=false;
	
	TableTask tableTask = null;
	boolean isTableTaskRun = false; // 表任务线程池
	
	
	
	
	/**
	 * 无参构造函数
	 */
	public LargeFileMask2InformixByLoadTask(){
		
	}
	
	
	/**
	 * 第一版用的主任务构造函数
	 * @param threadPool
	 * @param task
	 * @param users
	 * @param realPath
	 * @param flags
	 */
	public LargeFileMask2InformixByLoadTask(ThreadPool threadPool,Task task,Users users,String realPath,Boolean flags){
		this.pool = threadPool;
		this.task = task;
		this.users = users;
		this.realPath = realPath;
		this.startFlag = flags;
		this.isTaskRun = true;
	}
	
	/**
	 * 单表执行构造函数
	 * @param pool
	 * @param task
	 * @param tableTask
	 * @param users
	 * @param realPath
	 */
	public LargeFileMask2InformixByLoadTask(ThreadPool pool, Task task, TableTask tableTask,Users users,String realPath){
		this.pool = pool;
		this.task = task;
		this.tableTask = tableTask;
		this.users = users;
		this.isTableTaskRun = true;
		this.realPath = realPath;
		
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
		//if (null != task.getTruncatetgtdata() && 1 == task.getTruncatetgtdata()) {
		if (null != tableTask.getSubcategory() && "Y".equals(tableTask.getSubcategory())) {	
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
	/**
	 * 创建目标表
	 * 
	 * @param targetConn
	 * @param tableTask
	 * @throws SQLException 
	 */
	public void createTargetTableByPara(Connection targetConn,
			TableTask tableTask) throws SQLException {
	
		//	Statement st_target_create = targetConn.createStatement();
		/*	String check_target_table = "select count(*) num from systables where owner='"+tableTask.getTargetTableOwner()+
										"' and tabname = '"+tableTask.getTargetTableName()+"'";*/
			
			
			String check_target_table = "select count(*)  from systables where owner='"+tableTask.getTargetTableOwner()+
			"' and tabname ='"+tableTask.getTargetTableName()+"'";
			String sql_create = tableTask.getCreateTableSql();	
			
			try{
			long count =	DBUtils.queryCount(check_target_table, targetConn);
			
			if(count>=1){
				logger.info(tableTask.getTargetTableOwner()+"."+tableTask.getTargetTableName()+"目标表已存在!!");
				if ("Y".equalsIgnoreCase(tableTask.getRebuildTarget())) {
					// 重建目标表:N不重建;Y重建',
					// 当目标数据库有目标表清空下，先drop目标表
					String drop_sql = "drop table "+ tableTask.getTargetTableOwner() + "."+ tableTask.getTargetTableName();
					
					DBUtils.executeSql(drop_sql, targetConn);
					DBUtils.executeSql(sql_create, targetConn);
					//st_target_create.execute(drop_sql);
					//st_target_create.execute(sql_create);
				}
			}else{
				logger.info(tableTask.getTargetTableOwner()+"."+tableTask.getTargetTableName()+"目标表不存在!!执行创建语句...");
				DBUtils.executeSql(sql_create, targetConn);
			}
				
			}catch(Exception e){
				logger.error(tableTask.getTargetTableOwner()+
						"."+tableTask.getTargetTableName()+"创建目标表异常信息："+e.getMessage());
			}
			
			
		/*	ResultSet rs_check = st_target_create.executeQuery(check_target_table);
			
			if (null != rs_check && rs_check.next()
					&& (rs_check.getInt("num") > 0)) {
				// 有目标表的情况下
				
			} else {
				// 没有目标表的情况下直接创建
				st_target_create.execute(sql_create);
			}

			rs_check.close();
			st_target_create.close();*/
		
	}
	public void run(){

		TaskHis taskHis = null;
		// 1.初始化资源
		Connection targetConn = getDbConnection(this.task.getTargetId());
		//获取源文件对象
		SourceTargetDef sourceDef = DBUtils.getsourceTargeDefById(this.task.getSourceId());
		SourceTargetDef targetDef = DBUtils.getsourceTargeDefById(this.task.getTargetId());
		String fileHeader = sourceDef.getFileHeader();//文件头文件Y:有头文件，N无头文件有列名，T无头文件无列名
		String fileSeparator = sourceDef.getFileSeparator();//文件分隔符
		String strFileCharacter = sourceDef.getFileCharset();//文件字符集
		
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
		int i = 1;
		for (TableTask table : list) {
			i++;
			super.insertBranchHis(taskHis, table);//插入表任务
			table_id = table.getTableId();
			//d.更新表任务状态，开始时间,清空结束时间
			TableTaskManager.updateNullTableTaskStartDate(table_id);//清空开始时间
			TableTaskManager.updateNullTableTaskEndDate(table_id);//清空结束时间
			
			TableTask table_tem = new TableTask();
			table_tem.setTableId(table_id);
			table_tem.setStatus(8);//8等待
			table_tem.setRetmessage(" ");
			table_tem.setSourceCount(0L);
			table_tem.setTargetCount(0L);
			TableTaskManager.updateTableTask(table_tem);
			try{
				if(null == targetConn || targetConn.isClosed()){
					logger.error(table.getTableOwner()+"."+table.getTableName()+"源连接为空!重新获取连接!");
					targetConn = getDbConnection(this.task.getTargetId());
				}
				this.createTargetTableByPara(targetConn, table);
			}catch(SQLException e){
				logger.error(table.getTableOwner()+"."+table.getTableName()+"创建目标表异常::"+e.getMessage());
				TableTaskManager.updateFinishTableTask(table_id,5,"创建目标表异常::"+e.getMessage(),users.getUserId());
				//continue;
				Helper.insertTableErrorInf(task, table, "", "", "", 0,"创建目标表异常:"+e.getMessage());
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
				Helper.insertTableErrorInf(task, tableTask, "", "", "", 0,"清除目标表异常:"+e.getMessage());
				continue;
			}
			
			//不带后缀的原文件名(表名)
			String fileName = table.getTargetTableName();
			
			
			//执行主体
			LargeFileMask2InformixByLoadThread thread=new LargeFileMask2InformixByLoadThread(i,pool,task,
						table,FileUtils.getFileSeparator(fileSeparator),strFileCharacter,isTaskRun,this.realPath,fileName,targetDef.getFileCharset(),fileHeader);
			
			while(true){
				if(this.pool.IS_POOL_STOP){
					logger.info("任务终止，添加线程终止...");
					break;
				}
				try {
					Thread.sleep(1000);
				} catch (InterruptedException e) {
					e.printStackTrace();
				}
				if(this.pool.taskQueue.size()<=ContantsUtils.QUEUE_SIZE){
					this.pool.addExecuteTask(thread);
					logger.info("文件到DB2: "+ table.getTableName()+"脱敏线程"+i+"加入线程池..");
					break;
				}
			}
		}
		
		// 4.检查线程池状态
		super.checkTaskState(this.pool, isTaskRun,this.task, isTableTaskRun, this.tableTask);
		//用户行为日志记录
		UbLogUtils.insertUbLog(users,isTableTaskRun?tableTask.getTableId():task.getId(),isTableTaskRun);
		super.updateHis(this.task,list);//结束时更新	
		// 5.回收资源
		try {
			if (null != targetConn && !targetConn.isClosed()) {
				targetConn.close();
				targetConn = null;
			}
		} catch (SQLException e) {
			e.printStackTrace();
		}
		this.pool.destroyPool();
	
	}
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	/**
	 * 与informix目标库建立连接
	 */

	@Override
	public Connection getDbConnection(String targetId) {
		ConnectionBroker cb = new ConnectionBroker();
		Connection c= null;
		try {
			c = cb.makeInformixConnection(targetId);
		} catch (Exception e) {
			e.printStackTrace();
		}
		return c;
	}
	
	
}
