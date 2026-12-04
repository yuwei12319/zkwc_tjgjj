package com.db2dpf.pretreatment;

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

/**
 * db2分区库 预处理线程根据配置脱敏任务的数据库用户数启动
 *
 */
public class DB2DPFPretreat implements Runnable{
	
	Logger logger = Logger.getLogger(DB2DPFPretreat.class);
	ThreadPool pool;
	Task task;
	SourceTargetDef sourceDef;
	SourceTargetDef targetDef;
	Users users;
	TableTask tableTask = null;//表任务
	boolean flag = false;//是否表任务
	
	/**
	 * 无参构造函数
	 */
	public DB2DPFPretreat(){
		
	}
	/**
	 * 第一版用的构造函数
	 * @param pool
	 * @param task
	 * @param sourceDef
	 * @param targetDef
	 * @param users
	 */
	public DB2DPFPretreat(ThreadPool pool,Task task,SourceTargetDef sourceDef,SourceTargetDef targetDef,Users users){
		this.pool = pool;
		this.task = task;
		this.sourceDef = sourceDef;
		this.targetDef = targetDef;
		this.users = users;
	}
	
	//表任务构造
	public DB2DPFPretreat(ThreadPool pool,Task task,SourceTargetDef sourceDef,SourceTargetDef targetDef,Users users,TableTask tableTask){
		this.pool = pool;
		this.task = task;
		this.sourceDef = sourceDef;
		this.targetDef = targetDef;
		this.users = users;
		this.tableTask = tableTask;
		this.flag = true;
	}

	
	/**
	 * 删除历史预处理的结果
	 * isSuccess
	 * @param taskId
	 * @return type boolean
	 */
	public boolean  deleteHistoryRecords(String  taskId){
		boolean isSuccess = false;
		if(null==taskId||taskId.isEmpty()){
			return isSuccess;
		}
		TableTaskMapper ttm = (TableTaskMapper)SpringUtil.getBean("tableTaskMapper");
		TableColumnsTaskMapper tctm = (TableColumnsTaskMapper)SpringUtil.getBean("tableColumnsTaskMapper");
		List<TableTask>  list = ttm.getTableTaskByTaskId(taskId);
		for(Iterator<TableTask> it= list.iterator();it.hasNext();){
			TableTask table = (TableTask) it.next();
			tctm.deleteByTableId(table.getTableId());
		    ttm.deleteByPrimaryKey(table.getTableId());
		}
		isSuccess = true;
		return isSuccess;
	}
	/**
	 * 获得任务配置的源和目标的组合
	 * @param taskId
	 * @return
	 */
	public List<TaskTabownerRelation> getTaskSourceAndTargetRelation(String  taskId){
		if(null==taskId||taskId.isEmpty()){
			return null;
		}
		TaskTabownerRelationMapper ttrm = (TaskTabownerRelationMapper)SpringUtil.getBean("taskTabownerRelationMapper");
		List<TaskTabownerRelation> list = ttrm.getTaskTabownerRelationByTaskId(taskId);
		return list;
	}
	
	/**
	 * 更改任务状态为预处理中
	 * 开始时间和结束时间设置为空
	 * @return
	 */
	public boolean updateStatus(String taskId){
		TaskManager.updateTaskStatus(taskId,1); 
		TaskManager.updateNullTaskEndDate(taskId);
		TaskManager.updateNullTaskStartDate(taskId);
		return true;
	}
	
	public void run() {
		if(flag){
			this.tablePreRun();
		}else{
			logger.info("预处理开始");
			String taskId = null;
			String sourceTargetId = null;
			String sourceTabowner = null;
			String targetTabowner = null;
			if(null!=this.task&&null!=this.sourceDef){
				taskId= this.task.getId();
				sourceTargetId = this.sourceDef.getSourceTargetId();
				if(null!= taskId&&!"".equals(taskId)&&null!= sourceTargetId&&!"".equals(sourceTargetId)){
					deleteHistoryRecords(taskId);
					updateStatus(taskId);
					PreTaskHis.insertPreHis(this.task);//插入操作历史记录
					List<TaskTabownerRelation> list = getTaskSourceAndTargetRelation(taskId);
					//记录预处理表线程执行的状态
					Map<String,String> registerThreadStatusMap = new LinkedHashMap<String,String>();
					int i=0;
					for(Iterator<TaskTabownerRelation> it = list.iterator();it.hasNext();){
						i++;
						TaskTabownerRelation ttr = (TaskTabownerRelation) it.next();
						sourceTabowner = ttr.getSourceTabowner();
						targetTabowner = ttr.getTargetTabowner();
						DB2DPFPretreatThread thread = new DB2DPFPretreatThread(i,this.task,sourceTabowner,targetTabowner,this.sourceDef,this.targetDef,this.users,registerThreadStatusMap);
						this.pool.addExecuteTask(thread);
									
					}
					//4.检查预处理是否完成，如果完成后状态设置为“预处理完成”
					while(true){
						logger.debug("<"+this.task.getTaskName()+"> 检查预处理任务状态 ");
						if(this.pool.taskQueue.isEmpty()|| this.pool.IS_POOL_STOP){
							this.pool.pausableThreadPool.shutdown();
							if(this.pool.pausableThreadPool.isTerminated()){
								if(registerThreadStatusMap.containsValue("failed")){
									TaskManager.updateTaskStatus(this.task.getId(),10);//10=预处理完成有失败
								}else{
									TaskManager.updateTaskStatus(this.task.getId(),2);//2=预处理完成
								}
								logger.info("<"+this.task.getTaskName()+">预处理任务完成");
								UbLogUtils.insertUbLog(users,String.format("DB2DPF[%s],结果 预处理任务完成",task.getTaskName()));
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
					this.pool.destroyPool();
				}else{
					logger.info("taskid 为空或者 源id 为空");
					//跳出线程不在继续执行
				}
			}else{
				logger.info("task 为空");
				//跳出线程不在继续执行
				
			}
			TaskManager.updateTaskEndDate(this.task.getId(), new Date());
			PreTaskHis.updatePreHis(this.task);//修改历史记录
			logger.info("预处理结束");
		
		}
	}
	
	/**
	 * 表任务预处理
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
				DB2DPFPretreatThread thread = new DB2DPFPretreatThread(1,this.task,sourceTabowner,targetTabowner,this.sourceDef,this.targetDef,this.users,registerThreadStatusMap,this.tableTask,this.flag);
				this.pool.addExecuteTask(thread);
								
				//4.检查预处理是否完成，如果完成后状态设置为“预处理完成”
				while(true){
					logger.debug("<"+this.tableTask.getTableName()+"> 检查预处理任务状态 ");
					if(this.pool.taskQueue.isEmpty()|| this.pool.IS_POOL_STOP){
						this.pool.pausableThreadPool.shutdown();
						if(this.pool.pausableThreadPool.isTerminated()){
							TableTaskManager.updateTableTaskStatus(this.tableTask.getTableId(),2);//2=预处理完成
							TableTaskManager.updateTableTaskEndDate(this.tableTask.getTableId(), new Date());
							logger.info("<"+this.tableTask.getTableName()+">预处理任务完成");
							UbLogUtils.insertUbLog(users,String.format("DB2DPF[%s],结果 预处理任务完成",task.getTaskName()));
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
