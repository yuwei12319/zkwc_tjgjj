package com.sybase.mask.filetodb;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Date;
import java.util.List;

import org.apache.log4j.Log4jUtil;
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
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.entity.TaskHis;
import com.zhhr.entity.Users;
/**
 * 
 * @author Tzl
 * 文件到库任务
 */
public class FileToSybaseTask extends FileToDbTask{
	Logger logger= Logger.getLogger(FileToSybaseTask.class);
	
	Logger task_logger = null;
	Task task = null;
	TableTask tableTask = null;
	ThreadPool pool = null;
	Users users = null;

	boolean isTaskRun = false; // 任务线程池
	boolean isTableTaskRun = false; // 表任务线程池
	String realPath = null;
	
	boolean startFlag=false;//启动任务的开关,重启为执行所有任务,启动是执行除了成功之外的
	
	public FileToSybaseTask(ThreadPool pool, Task task, Users users,String realPath,Boolean flag){
		this.pool = pool;
		this.task = task;
		this.users = users;
		this.isTaskRun = true;
		this.realPath = realPath;
		this.startFlag=flag;
		task_logger = Log4jUtil.getLogger("TASK_"+this.task.getId());
	}
	
	public FileToSybaseTask(ThreadPool pool, Task task, TableTask tableTask,Users users,String realPath) {
		this.pool = pool;
		this.task = task;
		this.tableTask = tableTask;
		this.users = users;
		this.isTableTaskRun = true;
		this.realPath = realPath;
		task_logger = Log4jUtil.getLogger("TASK_"+this.task.getId());
	}
	
	public Connection getDbConnection(String sourceTargetId) {
		ConnectionBroker cb = new ConnectionBroker(); 
		Connection conn = null;
		try {
			conn = cb.makeSybaseConnection(sourceTargetId);
		} catch (Exception e) {
			e.printStackTrace();
		}
		return conn;
	}
	
	/**
	 * 清空目标表数据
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
			String trucate_table = "truncate table "
					+ tableTask.getTargetTableOwner() + "."
					+ tableTask.getTargetTableName();
			logger.debug("trucate_table:" + trucate_table);
			task_logger.debug("trucate_table:" + trucate_table);
			boolean flag = target_create.execute(trucate_table);
			logger.debug(flag + ":" + flag);
			task_logger.debug(flag + ":" + flag);
			target_create.close();
			logger.info(tableTask.getTableOwner()+"."+tableTask.getTableName()+"清空目标表成功!");
			task_logger.info(tableTask.getTableOwner()+"."+tableTask.getTableName()+"清空目标表成功!");
	}else{
		logger.info(tableTask.getTableOwner()+"."+tableTask.getTableName()+"无需清空目标表!");
		task_logger.info(tableTask.getTableOwner()+"."+tableTask.getTableName()+"无需清空目标表!");
	}
	}
	public boolean createTargetTableByPara(Connection targetConn,
			TableTask tableTask) {
		try {
			Statement st_target_create = targetConn.createStatement();
			String check_target_table = "select count(1) num from sysobjects O INNER JOIN systabstats T  ON "+
			" O.id=T.id INNER JOIN sysusers U ON O.uid=U.uid and O.type = 'U' and U.suid>=1 " +
			" and U.name ='"+tableTask.getTargetTableOwner()+
			"' and O.name = '"+tableTask.getTargetTableName()+"'";
			ResultSet rs_check = st_target_create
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
							DBUtils.executeSql(string, targetConn);
						}catch(Exception e){
							if(i==1){
								logger.error(tableTask.getTargetTableOwner()+"."+tableTask.getTargetTableName() +"建表失败:"+e.getMessage());
								task_logger.error(tableTask.getTargetTableOwner()+"."+tableTask.getTargetTableName() +"建表失败:"+e.getMessage());
								return false; 
							}
						}
						
						
						//st_target_create.execute(string);
					}
				}

			} else {
				// 没有目标表的情况下直接创建
				int i=0;
				for (String string : sql_creates) {
					
					++i;
					try{
						DBUtils.executeSql(string, targetConn);
					}catch(Exception e){
						if(i==1){
							logger.error(tableTask.getTargetTableOwner()+"."+tableTask.getTargetTableName() +"建表失败:"+e.getMessage());
							task_logger.error(tableTask.getTargetTableOwner()+"."+tableTask.getTargetTableName() +"建表失败:"+e.getMessage());
							return false; 
							
							//throw new RuntimeException("建表失败!!");
						}
					}
					//st_target_create.execute(string);
				}
			}

			rs_check.close();
			st_target_create.close();
			
			logger.info(tableTask.getTargetTableOwner()+"."+tableTask.getTargetTableName()+"创建目标表成功!");
			task_logger.info(tableTask.getTargetTableOwner()+"."+tableTask.getTargetTableName()+"创建目标表成功!");
			return true;
		} catch (SQLException e) {
			logger.error(tableTask.getTargetTableOwner()+"."+tableTask.getTargetTableName() +"建表失败:"+e.getMessage());
			task_logger.error(tableTask.getTargetTableOwner()+"."+tableTask.getTargetTableName() +"建表失败:"+e.getMessage());
			e.printStackTrace();
			return false;
			
			
		}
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
					task_logger.info("全部任务已经执行成功!不再执行!");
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
			task_logger.info("<"+this.task.getTaskName()+"> 开始执行");
			TaskManager.updateTaskStartDate(this.task.getId(), new Date());
			TaskManager.updateNullTaskEndDate(this.task.getId());// 结束时间先置空
			
			taskHis = super.insertMainHis(this.task);//插入主任务历史记录

		} else if(isTableTaskRun) {
			TaskManager.updateTaskStatus(this.task.getId(), 3);//主任务也设置同步为执行中	
			taskHis = super.insertMainHis(this.task);//插入主任务历史记录	
			logger.info("<"+this.tableTask.getTableName()+"> 开始执行");
			task_logger.info("<"+this.tableTask.getTableName()+"> 开始执行");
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
			
			createTargetTableByPara(targetConn,table);
			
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
				task_logger.error("清除目标表异常:"+e.getMessage());
				Helper.insertTableErrorInf(task, table,"", "", "", 0, "清除目标表异常:"+e.getMessage());
				continue;
			}
			
			//不带后缀的原文件名(表名)
			String fileName = table.getTargetTableName();
			
			String filepath = table.getTableName();
			long size = FileUtils.getFileSizeByNIO(filepath);
			if(size == 0){
				TableTask table_temp = new TableTask();
				table_temp.setTableId(table_id);
				table_temp.setStartDate(new Date());
				table_temp.setEndDate(new Date());
				table_temp.setRetmessage("文件大小为空");
				table_temp.setStatus(4);//如果文件为空，则成功
				TableTaskManager.updateTableTask(table_temp);
				continue;
			}
			//执行主体
			FileToSybaseThread thread=new FileToSybaseThread(i,pool,task,
						table,FileUtils.getFileSeparator(fileSeparator),strFileCharacter,isTaskRun,this.realPath,fileName,targetDef.getFileCharset(),fileHeader);
			
			while(true){
				if(this.pool.IS_POOL_STOP){
					logger.info("任务终止，添加线程终止...");
					task_logger.info("任务终止，添加线程终止...");
					break;
				}
				try {
					Thread.sleep(1000);
				} catch (InterruptedException e) {
					e.printStackTrace();
				}
				if(this.pool.taskQueue.size()<=ContantsUtils.QUEUE_SIZE){
					this.pool.addExecuteTask(thread);
					logger.info("文件到SYBASE: "+ table.getTableName()+"脱敏线程"+i+"加入线程池..");
					task_logger.info("文件到SYBASE: "+ table.getTableName()+"脱敏线程"+i+"加入线程池..");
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
	
	
}
