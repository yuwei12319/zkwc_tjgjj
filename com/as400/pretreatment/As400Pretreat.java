package com.as400.pretreatment;

import java.sql.Connection;
import java.util.Date;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.apache.log4j.Logger;

import com.core.mask.TableTaskManager;
import com.core.mask.TaskManager;
import com.core.pool.ThreadPool;
import com.core.pretreatment.PreTableTaskManager;
import com.core.pretreatment.PreTaskHis;
import com.core.pretreatment.PreTaskManager;
import com.core.utils.ConnectionBroker;
import com.core.utils.UbLogUtils;
import com.zhhr.dao.TableColumnsTaskMapper;
import com.zhhr.dao.TablePartitionTaskMapper;
import com.zhhr.dao.TableTaskMapper;
import com.zhhr.dao.TaskTabownerRelationMapper;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.entity.TaskTabownerRelation;
import com.zhhr.entity.Users;
import com.zhhr.util.SpringUtil;

public class As400Pretreat extends Thread {
	
	Logger logger = Logger.getLogger(As400Pretreat.class);
	Task task = null; //任务
	ThreadPool pool = null;//线程池
	SourceTargetDef sourceDef = null;//源链接配置
	SourceTargetDef targetDef = null;//目标链接配置
	Users users = null;//操作用户
	TableTask tableTask = null;//表任务
	boolean flag = false;//是否表任务
	
	public As400Pretreat(ThreadPool pool,Task task,SourceTargetDef sourceDef,SourceTargetDef targetDef,Users users){
		this.pool = pool;
		this.task = task;
		this.sourceDef = sourceDef;
		this.targetDef = targetDef;
		this.users = users;
	}

	//表任务构造
	public As400Pretreat(ThreadPool pool,Task task,SourceTargetDef sourceDef,SourceTargetDef targetDef,Users users,TableTask tableTask){
		this.pool = pool;
		this.task = task;
		this.sourceDef = sourceDef;
		this.targetDef = targetDef;
		this.users = users;
		this.tableTask = tableTask;
		this.flag = true;
	}
	/**
	 * 得到连接
	 * @param sourceTargetId
	 * @return
	 */
	public Connection getDbConnection(String sourceTargetId) {
		ConnectionBroker cb = new ConnectionBroker();
		Connection conn = null;
		try {
			conn = cb.makeOracleConnection(sourceTargetId);
		} catch (Exception e) {
			logger.error("数据库连接错误："+e.getMessage());
			e.printStackTrace();
			new RuntimeException("数据库连接错误："+e.getMessage());
		} 
		return conn;
	}

	/**
	 * 得到表拥有者的关系
	 * @param taskId
	 * @return
	 */
	public List<TaskTabownerRelation> getOwnerList(String taskId) {
		TaskTabownerRelationMapper ttrm = (TaskTabownerRelationMapper)SpringUtil.getBean("taskTabownerRelationMapper");
		List<TaskTabownerRelation> list = ttrm.getTaskTabownerRelationByTaskId(taskId);
		return list;
	}
	
	/**
	 * 删除历史预处理（按taskId删除历史预处理表和列）
	 * @param taskId
	 * @return
	 */
	@SuppressWarnings("unchecked")
	public boolean delHistoryPre(String taskId){
		TableTaskMapper ttm = (TableTaskMapper)SpringUtil.getBean("tableTaskMapper");
		TableColumnsTaskMapper tctm = (TableColumnsTaskMapper)SpringUtil.getBean("tableColumnsTaskMapper");
		List<TableTask>  list = ttm.getTableTaskByTaskId(taskId);
		for(Iterator it= list.iterator();it.hasNext();){
			TableTask table = (TableTask) it.next();
			tctm.deleteByTableId(table.getTableId());
		    ttm.deleteByPrimaryKey(table.getTableId());
		}
		return true;
		
	}


	@SuppressWarnings("unchecked")
	public void run(){
		if(flag){
			this.tablePreRun();
		}else{
			//1.删除该任务的历史预处理
			boolean historyPre = this.delHistoryPre(this.task.getId());
			logger.debug("historyPre="+historyPre);
	        //2.设置预处理状态为“预处理中”
			TaskManager.updateTaskStatus(this.task.getId(),1); // 1=预处理中
			
			PreTaskHis.insertPreHis(this.task);//插入操作历史记录
			
			//任务的开始时间结束时间置空
			TaskManager.updateNullTaskEndDate(this.task.getId());
			TaskManager.updateNullTaskStartDate(this.task.getId());
			
			//3.抓取配置的用户下的表和列
			List<TaskTabownerRelation> list = getOwnerList(this.task.getId());
			int i=0;
			for(Iterator it = list.iterator();it.hasNext();){
				i++;
				TaskTabownerRelation ttr = (TaskTabownerRelation) it.next();
				String sourceTabowner = ttr.getSourceTabowner();
				String targetTabowner = ttr.getTargetTabowner();
				logger.debug("sourceTabowner="+sourceTabowner);
				logger.debug("targetTabowner="+targetTabowner);
				



				//是否按导数单列导数Y ，N
				if(null != this.task.getAttribute8() && this.task.getAttribute8().equals("Y")){
					As400PretreatDsdThread thread = new As400PretreatDsdThread(i,this.task,sourceTabowner,targetTabowner,this.sourceDef,this.targetDef,this.users);
					this.pool.addExecuteTask(thread);
				}else{
					As400PretreatThread thread = new As400PretreatThread(i,this.task,sourceTabowner,targetTabowner,this.sourceDef,this.targetDef,this.users);
					this.pool.addExecuteTask(thread);
				}


			}
			//4.检查预处理是否完成，如果完成后状态设置为“预处理完成”
			while(true){
				logger.debug("<"+this.task.getTaskName()+"> 检查预处理任务状态 ");
				if(this.pool.taskQueue.isEmpty()|| this.pool.IS_POOL_STOP){
					this.pool.pausableThreadPool.shutdown();
					if(this.pool.pausableThreadPool.isTerminated()){
						TaskManager.updateTaskStatus(this.task.getId(),2);//2=预处理完成
						TaskManager.updateTaskEndDate(this.task.getId(), new Date());
						logger.info("<"+this.task.getTaskName()+">预处理任务完成");
						UbLogUtils.insertUbLog(users,String.format("As400[%s],结果 预处理任务完成",task.getTaskName()));
						PreTaskManager.pretreatMap.remove(this.task.getId());
						break;
					}
				}
				try {
					Thread.sleep(2000);
				} catch (InterruptedException e) {
					e.printStackTrace();
				}
			}
			PreTaskHis.updatePreHis(this.task);//修改历史记录
			this.pool.destroyPool();
			
		}
	}

	/**
	 * 单表预处理
	 */
	private void tablePreRun() {

		//1.删除该表任务的历史预处理
		boolean historyPre = this.delHistoryTablePre(this.tableTask.getTableId());
		logger.debug(historyPre);
		//2.设置预处理状态为“预处理中”
		TableTaskManager.updateTableTaskStatus(this.tableTask.getTableId(), 1); // 1=预处理中
		
		//任务的开始时间结束时间置空
		TableTaskManager.updateNullTableTaskStartDate(this.tableTask.getTableId());
		TableTaskManager.updateNullTableTaskEndDate(this.tableTask.getTableId());
		
		TableTaskManager.updateTableTaskStartDate(this.tableTask.getTableId(), new Date());
		String sourceTargetId = this.sourceDef.getSourceTargetId();
		if(null!=this.tableTask&&null!=this.sourceDef){
			if(null!= tableTask&&!"".equals(tableTask.getTableId())&&null!= sourceTargetId&&!"".equals(sourceTargetId)){
				//记录预处理表线程执行的状态
				Map<String,String> registerThreadStatusMap = new LinkedHashMap<String,String>();
				String sourceTabowner = tableTask.getTableOwner();
				String targetTabowner = tableTask.getTargetTableOwner();



				//是否按导数单列导数Y ，N
				if(null != this.task.getAttribute8() && this.task.getAttribute8().equals("Y")){
					As400PretreatDsdThread thread = new As400PretreatDsdThread(1,this.task,sourceTabowner,targetTabowner,this.sourceDef,this.targetDef,this.users,this.tableTask,this.flag);
					this.pool.addExecuteTask(thread);
				}else{
					As400PretreatThread thread = new As400PretreatThread(1,this.task,sourceTabowner,targetTabowner,this.sourceDef,this.targetDef,this.users,this.tableTask,this.flag);
					this.pool.addExecuteTask(thread);
				}



				//4.检查预处理是否完成，如果完成后状态设置为“预处理完成”
				while(true){
					logger.debug("<"+this.tableTask.getTableName()+"> 检查预处理任务状态 ");
					if(this.pool.taskQueue.isEmpty()|| this.pool.IS_POOL_STOP){
						this.pool.pausableThreadPool.shutdown();
						if(this.pool.pausableThreadPool.isTerminated()){
							TableTaskManager.updateTableTaskStatus(this.tableTask.getTableId(),2);//2=预处理完成
							TableTaskManager.updateTableTaskEndDate(this.tableTask.getTableId(), new Date());
							logger.info("<"+this.tableTask.getTableName()+">预处理任务完成");
							UbLogUtils.insertUbLog(users,String.format("As400[%s],结果 预处理任务完成",task.getTaskName()));
							PreTableTaskManager.pretreatMap.remove(this.tableTask.getTableId());
							break;
						}
					}
					try {
						Thread.sleep(2000);
					} catch (InterruptedException e) {
						e.printStackTrace();
					}
				}
				this.pool.destroyPool();
			}else{
				logger.info("tableId 为空或者 源id 为空");
				//跳出线程不在继续执行
			}
		}else{
			logger.info("tableTask 为空");
			//跳出线程不在继续执行
		}
		logger.info("预处理结束");
	}

	/**
	 * 删除表任务历史预处理（按taskId删除历史预处理表和列）
	 * @param taskId
	 * @return
	 */
	public boolean delHistoryTablePre(String tableId){
		//TableTaskMapper ttm = (TableTaskMapper)SpringUtil.getBean("tableTaskMapper");
		TableColumnsTaskMapper tctm = (TableColumnsTaskMapper)SpringUtil.getBean("tableColumnsTaskMapper");
		TablePartitionTaskMapper tptm =  (TablePartitionTaskMapper)SpringUtil.getBean("tablePartitionTaskMapper");
		tptm.deleteTablePartitionTaskByTableId(tableId);
		tctm.deleteByTableId(tableId);
	    //ttm.deleteByPrimaryKey(tableId);
		return true;
		
	}
}