package com.structure.oracle.mask; 

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Date;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;

import org.apache.log4j.Logger;

import com.core.mask.FileStruMigDbTask;
import com.core.mask.TableTaskManager;
import com.core.mask.TaskManager;
import com.core.pool.ThreadPool;
import com.core.utils.FileUtils;
import com.oracle.utils.OracleBroker;
import com.zhhr.dao.TablePagingMapper;
import com.zhhr.dao.TaskMapper;
import com.zhhr.dao.TaskTableSpaceReleationMapper;
import com.zhhr.dao.TaskTabownerRelationMapper;
import com.zhhr.entity.DbStructure;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.entity.TaskHis;
import com.zhhr.entity.TaskTableSpaceReleation;
import com.zhhr.entity.TaskTabownerRelation;
import com.zhhr.entity.Users;
import com.zhhr.util.SpringUtil;
/**
 * oracle 库结构文件迁移到数据库
 * 
 * @author liyang
 *
 */
public class FileStruMigOracleTask extends FileStruMigDbTask {

	Logger logger = Logger.getLogger(FileStruMigOracleTask.class);
	HashMap<String, String> OwnersMap = new HashMap<String, String>();
	Connection sourceConn;
	Connection targetConn;
	DbStructure ds;
	List<TaskTableSpaceReleation> ttsmList ;
	List<TaskTabownerRelation> ttrList ;
	TaskTabownerRelation ttr = null;
	TaskTableSpaceReleation ttsr = null;
	Statement stmt = null;
	int sourceTableOwnerN = 0;

	Task task = null;
	TableTask tableTask = null;
	ThreadPool pool = null;
	Users users = null;

	boolean isTaskRun = false; // 任务线程池
	boolean isTableTaskRun = false; // 表任务线程池
	String realPath = null;
	
	boolean startFlag=true;//启动任务的开关,重启为执行所有任务,启动是执行除了成功之外的
	public FileStruMigOracleTask(ThreadPool pool, Task task,DbStructure ds, Users users,String realPath,Boolean flag) {
		this.pool = pool;
		this.task = task;
		this.ds = ds;
		this.users = users;
		this.isTaskRun = true;
		this.realPath = realPath;
	}


//	public int getThreadRowNum() {
//		int threadRowNum = 500000;
//		return threadRowNum;
//	}

	@Override
	public Connection getDbConnection(String sourceTargetId) {
		OracleBroker ob = new OracleBroker();
		Connection conn = ob.getOracleConnById(sourceTargetId);
		return conn;
	}

	@SuppressWarnings("unchecked")
	public LinkedList prepareThread(String source_Owner) {

		return null;
	}

	
	  
	  /**
	     * 执行创建语句
	     * @param rss
	     */
	  	public void batchExecution(List rss)
	  	{
	  		logger.info("FileStruMigOracleTask.java:entered into batchExecution(): ");
	  		long success = 0;
	  		long error = 0;
	  		String sql = null;
	  		try
	  		{
	  			targetConn = getDbConnection(task.getTargetId());
		  		for (Iterator iter = rss.iterator(); iter.hasNext(); ) {
		  			sql = (String)iter.next();
		  			try {
			  			try{
			  				stmt = targetConn.createStatement();
			  			}catch(Exception e){
			  				e.printStackTrace();
			  				logger.info("FileStruMigOracleTask.java:batchExecution(): conn.createStatement()创建statement出现错误，重新创建连接");
			  				if(targetConn!=null){
			  					targetConn.close();
							}
			  				targetConn = getDbConnection(task.getTargetId());
			  	  			stmt = targetConn.createStatement();
			  			}
			  			
			  			if ("".equals(sql.trim())) {
			  				success++;
			  				continue;
			  			}
		  			
			  			logger.info("FileStruMigOracleTask.java:=====执行==START============================================");
			  			logger.info("FileStruMigOracleTask.java:开始执行替换前SQL:");
		  				//如果需要替换用户和表空间
			  			for(int i=0;i<ttrList.size();i++){
			  				ttr = (TaskTabownerRelation)ttrList.get(i);
		  					sql = sql.replace("\""+ttr.getSourceTabowner().trim()+"\".","\""+ttr.getTargetTabowner().trim()+"\".");
		  				}
		  				for(int j=0;j<ttsmList.size();j++){
		  					ttsr = (TaskTableSpaceReleation)ttsmList.get(j);
		  					sql = sql.replace( "TABLESPACE \""+ttsr.getSourceTabspace().trim()+"\"" , "TABLESPACE \""+ttsr.getTargetTabspace().trim()+"\"");
		  				}
		  				logger.info("FileStruMigOracleTask.java:开始执行替换后: SQL:");
		  				stmt.execute(sql);
		  				
		  				success++;
		  				stmt.close();
		  			} catch (SQLException e) {
		  				e.printStackTrace();
		  				logger.info("FileStruMigOracleTask.java:报错: SQL:" + sql);
		  				error++;
		  			} finally {
		  				if (stmt != null) {
		  					stmt.close();
		  				}
		  			}
		  			logger.info("FileStruMigOracleTask.java:=====执行==END============================================");
		  		}
		  		
				TaskMapper taskMapper = (TaskMapper) SpringUtil.getBean("taskMapper");
				Task task = taskMapper.selectByPrimaryKey(this.task.getId());
				Long sumtotal = success+error;
				Long completeTotal = success;
				task.setSumTotal(sumtotal.intValue());
				task.setCompleteTotal(completeTotal.intValue());
				super.updateHis(task);//历史记录
				
				
		  		logger.info("FileStruMigOracleTask.java:batchExecution(): 执行SQL总量:" + (success+error));
		  		logger.info("FileStruMigOracleTask.java:batchExecution(): 执行成功SQL数量:" + success);
		  		logger.info("FileStruMigOracleTask.java:batchExecution(): 执行失败SQL数量:" + error);
	  		
//	  			stmt.close();
//	  			conn.commit();
//	  			conn.close();
	  		} catch (Exception e) {
	  			e.printStackTrace();
	  			
	  		} finally {
	  			try {
	  				if (stmt != null) {
	  					stmt.close();
	  				}
	  				if (targetConn != null) {
	  					targetConn.close();
	  				}
	  			}
	  			catch (SQLException e) {
	  				logger.error(e.getMessage());
	  				e.printStackTrace();
	  				logger.info("FileStruMigOracleTask.java:batchExecution(): SQLEXCEPTION:" + e);
	  			}
	  		}
	  		
	  		logger.info("FileStruMigOracleTask.java:exited batchExecution(): ");
	  	}
	  @SuppressWarnings("deprecation")
	  public void run() {
		  
  		  try {
  			  
  			if (isTaskRun) {
  				if(startFlag){//重新执行
//  					list = super.getDisableTableTaskByTaskId(this.task.getId());
  				}else{//执行(只执行失败的,但是第一次执行执行所有)
//  					list = super.getDisableAndFailTableTaskByTaskId(this.task.getId());
  					logger.info("全部任务已经执行成功!不再执行!");
					TaskManager.updateTaskStatus(this.task.getId(), 4);
					this.pool.destroyPool();
					TaskManager.taskMap.remove(this.task.getId());
					return;
  				}
  			} else if(isTableTaskRun){
//  				list = super.getTableTaskByTableId(this.tableTask.getTableId());
  			}
  			if (isTaskRun) {
  				// 更新主任务的状态
  				TaskManager.updateTaskStatus(this.task.getId(), 3);// 3=执行中
  				TaskManager.updateTaskStartDate(this.task.getId(), new Date());
  				TaskManager.updateNullTaskEndDate(this.task.getId());// 结束时间先置空
  				
  				TaskHis taskHis = super.insertMainHis(this.task);//插入主任务历史记录
  			} 
//  			this.tgtCon = ConnectionBroker.makeConnection(this.database);
  			
  			//表用户list
			TaskTabownerRelationMapper ttrm = (TaskTabownerRelationMapper)SpringUtil.getBean("taskTabownerRelationMapper");
			ttrList = ttrm.getTaskTabownerRelationByTaskId(task.getAttribute1());
			//表空间list
			TaskTableSpaceReleationMapper ttsrm = (TaskTableSpaceReleationMapper)SpringUtil.getBean("taskTableSpaceReleationMapper");
			ttsmList = ttsrm.getTableSpaceByTaskId(ds.getId());
  			
  			
  		// 1.初始化资源
//  			sourceConn = getDbConnection(task.getSourceId());
//  			targetConn = getDbConnection(task.getTargetId());
  			
  			
  			FileUtils eds = new FileUtils();
  		  	List rssL = null;
  		  	String path = ds.getFilePath()+ds.getFileName();
  		  	rssL = eds.deListAndReadFile(ds.getFilePath()+ds.getFileName(),"UTF-8");
  		  	
  		  	batchExecution(rssL);
  		  	 
  		// 4.检查线程池状态
  		  while (true) {
				logger.debug("检查任务状态");
				logger.debug("任务缓冲队列:" + this.pool.taskQueue.size());
				if (this.pool.taskQueue.isEmpty() || this.pool.IS_POOL_STOP) {
					this.pool.pausableThreadPool.shutdown();
					if (this.pool.pausableThreadPool.isTerminated()) {
						TaskManager.updateTaskStatus(task.getId(), 4);
						logger.info("<" + this.task.getTaskName()+ ">任务完成");
						if (isTaskRun) {
							TaskManager.taskMap.remove(this.task.getId());
						} else if(isTableTaskRun) {
							TableTaskManager.tableTaskMap.remove(this.tableTask
									.getTableId());
						}
						break;
					}
				}
				try {
					Thread.sleep(3000);
				} catch (InterruptedException e) {
					e.printStackTrace();
				}
			}
			TaskManager.updateTaskEndDate(this.task.getId(), new Date());// 结束时间
			super.updateHis(this.task);//结束时更新
    	}catch (Exception e)
    	{
    		e.printStackTrace();
    		while (true) {
  				logger.debug("检查任务状态");
  				logger.debug("任务缓冲队列:" + this.pool.taskQueue.size());
  				if (this.pool.taskQueue.isEmpty() || this.pool.IS_POOL_STOP) {
  					this.pool.pausableThreadPool.shutdown();
  					if (this.pool.pausableThreadPool.isTerminated()) {
  						TaskManager.updateTaskStatus(task.getId(), 5);
  						logger.info("<" + this.task.getTaskName()+ ">任务失败");
  						if (isTaskRun) {
  							TaskManager.taskMap.remove(this.task.getId());
  						} else if(isTableTaskRun) {
  							TableTaskManager.tableTaskMap.remove(this.tableTask
  									.getTableId());
  						}
  						break;
  					}
  				}
  				try {
  					Thread.sleep(3000);
  				} catch (InterruptedException e1) {
  					e1.printStackTrace();
  				}
  			}
			TaskManager.updateTaskEndDate(this.task.getId(), new Date());// 结束时间
			super.updateHis(this.task);//结束时更新
    	}
//    	finally{
//    		if(this.tgtCon!=null){
//    			try {
//    				this.tgtCon.close();
//    			} catch (SQLException e) {
//    				e.printStackTrace();
//    			}
//    		}
//    	}
    	logger.info("FileStruMigOracleTask.java:exited out run(): 文件库结构导入到库结束"); 	  
  }

}
