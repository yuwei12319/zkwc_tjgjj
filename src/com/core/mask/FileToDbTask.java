package com.core.mask;

import java.sql.Connection;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import org.apache.log4j.Logger;
import org.comet4j.core.CometContext;
import org.comet4j.core.CometEngine;

import com.core.pool.ThreadPool;
import com.zhhr.dao.TableColumnsTaskMapper;
import com.zhhr.dao.TableTaskMapper;
import com.zhhr.dao.TaskMapper;
import com.zhhr.entity.TableColumnsTask;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.entity.TaskHis;
import com.zhhr.util.SpringUtil;
import com.zhhr.util.TaskHisUtil;

public abstract class FileToDbTask extends Thread {
	
	public Logger logger = Logger.getLogger(DbToDbTask.class);
	
    //获得连接
	public abstract Connection getDbConnection(String sourceTargetId);
	
	//监听 chaanel 用于页面刷新
	private static final String ASYN_REFRESH_CHANNEL = "asynRefreshListener";
	
	//通过taskid得到没有禁用任务表list
	public List<TableTask> getDisableTableTaskByTaskId(String taskId) {
		
		TableTaskMapper ttm = (TableTaskMapper)SpringUtil.getBean("tableTaskMapper");
		List<TableTask> list = ttm.getDisableTableTaskByTaskId(taskId);
		return list;
	}
	
	//通过taskid得到没有禁用且不是成功状态的任务表list
	public List<TableTask> getDisableAndFailTableTaskByTaskId(String taskId) {
		TableTaskMapper ttm = (TableTaskMapper)SpringUtil.getBean("tableTaskMapper");
		List<TableTask> list = ttm.getDisableAndFailTableTaskByTaskId(taskId);
		return list;
	}
	
	//(通过表任务tableId)获取表任务
	public List<TableTask> getTableTaskByTableId(String tableId) {
		List<TableTask> list = new ArrayList<TableTask>();
		TableTaskMapper ttm = (TableTaskMapper)SpringUtil.getBean("tableTaskMapper");
		TableTask tableTask = ttm.selectByPrimaryKey(tableId);
		list.add(tableTask);
		return list;
	}

	/**
	 * 所有查询列名
	 * @param tableId
	 * @return
	 */
	public String getColumns(String tableId){
		TableColumnsTaskMapper tableColumnsTaskDm=(TableColumnsTaskMapper) SpringUtil.getBean("tableColumnsTaskMapper");
		List<TableColumnsTask> tableColumnsTasks = tableColumnsTaskDm.getTableColumnsTaskListByTableId(tableId);
		StringBuffer stringBuffer=new StringBuffer();
		for (TableColumnsTask tableColumnsTask : tableColumnsTasks) {
			stringBuffer.append("\""+tableColumnsTask.getColumnName()+"\",");
		}	
		String columns = stringBuffer.toString();
		columns=columns.substring(0,columns.length()-1);
		return columns;
	}
	
	/**根据taskId和状态数组查询数量
	 * @param taskId
	 * @param status
	 * @return
	 */
	public int getStatusCount(String taskId,Integer[] status){
		TableTaskMapper ttm = (TableTaskMapper)SpringUtil.getBean("tableTaskMapper");
		int statusCount = ttm.getStatusCount(taskId, status);
		return statusCount;
	}

	/**根据taskId修改任务
	 * @param task
	 */
	public void updateTaskStatus(Task task) {
		//大任务状态 0初始化；1.预处理中;2预处理完成;3执行中；4成功；5失败；6暂停；7停止；8禁用；9完成有失败
		Integer[] playStatus = { 3, 6 }; // 任务下表是否有执行的
		int playCount = getStatusCount(task.getId(), playStatus);
		if (playCount == 0) {
			Integer[] status = { 5};
			int statusCount = getStatusCount(task.getId(), status);
			if (statusCount > 0) {// 有失败的
				// 任务完成
				TaskManager.updateTaskStatus(task.getId(), 9);// 9=完成有失败
			} else {// 成功
				TaskManager.updateTaskStatus(task.getId(), 4);
			}
			//zxs add 2017-2-20 解决表任务异常 库任务状态为执行中
		}else{
			
			Integer[] playTaskStatus = { 3,8 };
			int playCount1 = getStatusCount(task.getId(), playTaskStatus);
			
			if(playCount1 > 0){
				updateTableTaskStatus(task);
				TaskManager.updateTaskStatus(task.getId(), 9);// 9=完成有失败
			}
		}

	}
	/**
	 * 检测task 线程池全部结束 将tableTask 状态执行中更新为执行失败
	 * zxs 
	 * 2017-02-21
	 * @param task
	 */
	public boolean  updateTableTaskStatus(Task task){
		String taskId = task.getId();
		boolean isSuccess = changeTableTaskStatus(taskId);
		return isSuccess;
	}
	
	public boolean changeTableTaskStatus(String taskId){
		boolean isSuccess = false;
		TableTaskMapper ttm = (TableTaskMapper)SpringUtil.getBean("tableTaskMapper");
		int count = ttm.updateStatusByTaskIdAndStatusAndStatus(taskId,5, 3,"请查看错误日志");
		if(count>=0){
			isSuccess = true;
		}
		return isSuccess;
	}
	
	/**
	 * 更新表状态
	 * @param tableId
	 * @param retMessage
	 * @param status
	 */
	public void updateTableTaskStatus(String  tableId,String retMessage,int status){
		
		TableTask table = new TableTask();
		
		table.setTableId(tableId);
		table.setEndDate(new Date());
		
		table.setStatus(status);
		table.setRetmessage(retMessage);
		TableTaskManager.updateTableTask(table);
		
	}
	
	
	/**
	 * 更新表状态及开始时间结束时间
	 * @param tableId
	 * @param retMessage
	 * @param status
	 */
	public void updateTableTaskStatusStartDateEndDate(String  tableId,String retMessage,int status){
		
		TableTask table = new TableTask();
		
		table.setTableId(tableId);
		table.setStartDate(new Date());
		table.setEndDate(new Date());
		
		table.setStatus(status);
		table.setRetmessage(retMessage);
		TableTaskManager.updateTableTask(table);
		
	}
	
	
	/**
	 * 检查任务状态
	 * @param pool
	 * @param isTaskRun
	 * @param task
	 * @param isTableTaskRun
	 * @param tableTask
	 */
	public void checkTaskState(ThreadPool pool,boolean isTaskRun,Task task,boolean isTableTaskRun,TableTask tableTask){
		//TODO 检查任务状态(任务结束后修改状态)
		while (true) {
			logger.debug("检查任务状态");
			logger.debug("任务缓冲队列:" + pool.taskQueue.size());
			if ((pool.taskQueue.isEmpty() && pool.pausableThreadPool.getQueue().isEmpty()) || pool.IS_POOL_STOP) {
				pool.pausableThreadPool.shutdown();
				if (pool.pausableThreadPool.isTerminated()) {
					//this.updateTableTaskStatus(task);
					this.updateTaskStatus(task);
				
					logger.info("<" + task.getTaskName()+ ">任务完成!");
					logger.info("共计执行线程="+pool.pausableThreadPool.getCompletedTaskCount());
					if (isTaskRun) {
						if(pool.IS_POOL_STOP){
							TaskManager.updateTaskStatus(task.getId(), 7);
						}
						TaskManager.taskMap.remove(task.getId());
						TaskManager.updateTaskEndDate(task.getId(), new Date());//主任务执行完，增加结束时间
					} else if(isTableTaskRun) {
						if(pool.IS_POOL_STOP){
							TableTaskManager.updateTableTaskStatus(tableTask.getTableId(),7);
						}
						TableTaskManager.tableTaskMap.remove(tableTask.getTableId());
					}
					//注册监听器
					
					if(null == task.getBusinessChannel() || task.getBusinessChannel().trim().equals("")){
						
						CometEngine engine = CometContext.getInstance().getEngine();
						engine.sendToAll(ASYN_REFRESH_CHANNEL, true);
					
					}
					break;
				}
			}
			try {
				Thread.sleep(1000);
			} catch (InterruptedException e) {
				e.printStackTrace();
			}
		}
	}
	//插入主历史记录
	public TaskHis insertMainHis(Task task){
		
		TaskHis taskHis = null;
		TaskMapper tm = (TaskMapper)SpringUtil.getBean("taskMapper");
		TableTaskMapper ttm = (TableTaskMapper)SpringUtil.getBean("tableTaskMapper");		
		try {
			Task task1 = tm.selectByPrimaryKey(task.getId());
			taskHis = TaskHisUtil.taskTotaskHis(task1);
			//taskHis.setSumTotal(list.size());
			TaskHisUtil.insert(taskHis);
			task1.setTaskHisId(taskHis.getId());
			tm.updateByPrimaryKey(task1);
		} catch (Exception e) {
			logger.info("<"+task.getTaskName()+"> 记录主任务操作日志失败");
		}
		
		return taskHis;
	}
	//插入表任务历史记录
	public void insertBranchHis(TaskHis taskHis,TableTask tableTask){
		TaskMapper tm = (TaskMapper)SpringUtil.getBean("taskMapper");
		TableTaskMapper ttm = (TableTaskMapper)SpringUtil.getBean("tableTaskMapper");		
		try {
			TaskHis tableTaskHis = TaskHisUtil.tableTaskTotaskHis(ttm.selectByPrimaryKey(tableTask.getTableId()),taskHis);
			TaskHisUtil.insert(tableTaskHis);
			TableTask table =  ttm.selectByPrimaryKey(tableTask.getTableId());
			table.setTableHisId(tableTaskHis.getId());
			ttm.updateByPrimaryKey(table);
		} catch (Exception e) {
			logger.info("<"+taskHis.getTaskName()+"> 插入表任务操作日志失败");
		}		
	}	
	//编辑历史记录
	public void updateHis(Task task,List<TableTask> list){
		TaskMapper tm = (TaskMapper)SpringUtil.getBean("taskMapper");
		TableTaskMapper ttm = (TableTaskMapper)SpringUtil.getBean("tableTaskMapper");		
		try {
			Task ts = tm.selectByPrimaryKey(task.getId());
			TaskHis th = TaskHisUtil.taskTotaskHis(ts);
			if(th!=null){
				
				th.setId(ts.getTaskHisId());
			}
			Long sumcount=0L;
			Long compcount=0L;
			for(TableTask tt : list){//更新表任务
				tt = ttm.selectByPrimaryKey(tt.getTableId());
				if(tt.getSourceCount()!=null){
					Long sourcecount = tt.getSourceCount();
					sumcount+=sourcecount;//总数
				}
				if(tt.getTargetCount()!=null){
					Long targetcount = tt.getTargetCount();
					compcount+=targetcount;//完成数
				}
				//表任务记录的更新移到每张表结束的时候更新
				TaskHis sth = TaskHisUtil.tableTaskTotaskHis(tt, th);
				sth.setId(tt.getTableHisId());
				TaskHisUtil.update(sth);
			}
			th.setSumTotal(sumcount.intValue());
			th.setCompleteTotal(compcount.intValue());
			TaskHisUtil.update(th);
			
		} catch (Exception e1) {
			logger.info("<"+task.getTaskName()+"> 更新操作日志失败");
		}
	}		
}
