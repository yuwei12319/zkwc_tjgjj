package com.db2.mask.filetodb2;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Date;
import java.util.Iterator;
import java.util.List;

import org.apache.log4j.Logger;

import com.core.mask.FileToDbTask;
import com.core.mask.TableTaskManager;
import com.core.mask.TaskManager;
import com.core.pool.ThreadPool;
import com.core.utils.ContantsUtils;
import com.core.utils.DBUtils;
import com.core.utils.FileUtils;
import com.core.utils.Helper;
import com.core.utils.UbLogUtils;
import com.db2.utils.Db2Broker;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.entity.TaskHis;
import com.zhhr.entity.Users;
/**
 * 
 * @author Tzl
 * 文件到库任务
 *
 */
public class FileToDB2Task extends FileToDbTask{
	Logger logger= Logger.getLogger(FileToDB2Task.class);
	
	Task task = null;
	TableTask tableTask = null;
	ThreadPool pool = null;
	Users users = null;

	boolean isTaskRun = false; // 任务线程池
	boolean isTableTaskRun = false; // 表任务线程池
	String realPath = null;
	
	boolean startFlag=false;//启动任务的开关,重启为执行所有任务,启动是执行除了成功之外的
	
	public FileToDB2Task(ThreadPool pool, Task task, Users users,String realPath,Boolean flag){
		this.pool = pool;
		this.task = task;
		this.users = users;
		this.isTaskRun = true;
		this.realPath = realPath;
		this.startFlag=flag;
	}
	
	public FileToDB2Task(ThreadPool pool, Task task, TableTask tableTask,Users users,String realPath) {
		this.pool = pool;
		this.task = task;
		this.tableTask = tableTask;
		this.users = users;
		this.isTableTaskRun = true;
		this.realPath = realPath;
	}
	
	public Connection getDbConnection(String sourceTargetId) {
		Db2Broker ob = new Db2Broker();
		Connection conn = ob.getDb2ConnById(sourceTargetId);
		return conn;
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
			String check_target_table = "SELECT count(*) NUM FROM  SYSCAT.TABLES WHERE TABSCHEMA='"+ tableTask.getTargetTableOwner()
					+ "' and TABNAME='"+ tableTask.getTargetTableName() + "'";

			ResultSet rs_check = st_target_create
					.executeQuery(check_target_table);
			String sql_create = tableTask.getCreateTableSql();
			
			
			
			
			if (null != rs_check && rs_check.next()
					&& (rs_check.getInt("NUM") > 0)) {
				// 有目标表的情况下
				if ("Y".equalsIgnoreCase(tableTask.getRebuildTarget())) {
					
					
					if((null==sql_create || "".equals(sql_create.trim())) ){
						logger.error(tableTask.getTableOwner()+"."+tableTask.getTableName()+"建表语句为空!!");
						
						TableTask table_temp = new TableTask();
						table_temp.setTableId(tableTask.getTableId());
						table_temp.setStartDate(new Date());
						table_temp.setEndDate(new Date());
						table_temp.setStatus(5);//8等待
						table_temp.setRetmessage("创建目标表异常::建表语句为空!");
						TableTaskManager.updateTableTask(table_temp);
						return;
					}
					
					
					
					// 重建目标表:N不重建;Y重建',
					// 当目标数据库有目标表清空下，先drop目标表
					String drop_sql = "drop table \""+ tableTask.getTargetTableOwner() + "\".\""+ tableTask.getTargetTableName()+"\"";
					st_target_create.execute(drop_sql);
					//st_target_create.execute(sql_create);
					
					
					String[] sql_creates = sql_create.split(";");
					
					for(int i=0;i<sql_creates.length;i++){
						
						if(!"".equals(sql_creates[i].trim())){
							logger.debug("重建目标表sql==:"+sql_creates[i]);
							st_target_create.execute(sql_creates[i]);	
						}
						
					}
					
					
				}

			} else {
				// 没有目标表的情况下直接创建
				
				
				if((null==sql_create || "".equals(sql_create.trim())) ){
					logger.error(tableTask.getTableOwner()+"."+tableTask.getTableName()+"建表语句为空!!");
					
					TableTask table_temp = new TableTask();
					table_temp.setTableId(tableTask.getTableId());
					table_temp.setStartDate(new Date());
					table_temp.setEndDate(new Date());
					table_temp.setStatus(5);//8等待
					table_temp.setRetmessage("创建目标表异常::建表语句为空!");
					TableTaskManager.updateTableTask(table_temp);
					return;
				}
				
				
				String[] sql_creates = sql_create.split(";");
				
				for(int i=0;i<sql_creates.length;i++){
					
					if(!"".equals(sql_creates[i].trim())){
					logger.debug("没有目标表的建表sql==:"+sql_creates[i]);
					st_target_create.execute(sql_creates[i]);
					}
				}
				//st_target_create.execute(sql_create);
			}

			rs_check.close();
			st_target_create.close();
			
			logger.info(tableTask.getTableOwner()+"."+tableTask.getTableName()+"创建目标表成功!");
		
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
		if (null != tableTask.getSubcategory() && "Y".equalsIgnoreCase(tableTask.getSubcategory())) {
				
				Statement target_create = targetConn.createStatement();
				String trucate_table = "";
				boolean flag = false;
				try {
					trucate_table = "truncate table \""
							+ tableTask.getTargetTableOwner() + "\".\""
							+ tableTask.getTargetTableName() + "\"  IMMEDIATE";
					
					flag = target_create.execute(trucate_table);
						
					logger.debug(flag + ":" + flag);
				} catch (Exception e) {
					trucate_table ="ALTER TABLE \""+tableTask.getTargetTableOwner()+"\".\""+ tableTask.getTargetTableName() + "\"  ACTIVATE NOT LOGGED INITIALLY WITH EMPTY TABLE";
					flag = target_create.execute(trucate_table);
				} finally{
					target_create.close();
					logger.info("trucate_table:" + trucate_table);
				}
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
			if(startFlag
					|| (null!=this.task.getBusinessChannel()
							&& !this.task.getBusinessChannel().trim().equals("") 
							&& this.task.getBusinessChannel().trim().equals("Shell"))		
			
			){//重新执行
				list = super.getDisableTableTaskByTaskId(this.task.getId());
			}else{//执行(只执行失败的,但是第一次执行执行所有)
				
				
				
				if( null!=this.task.getBusinessChannel() 
						&& !this.task.getBusinessChannel().trim().equals("")
						&& this.task.getBusinessChannel().trim().equals("Shell_tables")){
					list = this.task.getTableTasks();
				}else{
					list = super.getDisableAndFailTableTaskByTaskId(this.task.getId());
				}
					
				
			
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
				this.createTargetTableByPara(targetConn, table);

			}catch(SQLException e){
				logger.error(table.getTableOwner()+"."+table.getTableName()+"创建目标表异常::"+e.getMessage());
				
				TableTask table_temp = new TableTask();
				table_temp.setTableId(table_id);
				table_temp.setStartDate(new Date());
				table_temp.setEndDate(new Date());
				table_temp.setStatus(5);//8等待
				table_temp.setRetmessage("创建目标表异常::"+e.getMessage());
				TableTaskManager.updateTableTask(table_temp);
				Helper.insertTableErrorInf(task, table, "", "", "", 0, "创建目标表异常:"+e.getMessage());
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
			FileToDB2Thread thread=new FileToDB2Thread(i,pool,task,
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
}
