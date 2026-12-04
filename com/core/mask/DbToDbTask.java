package com.core.mask;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.*;
import java.util.stream.Collectors;

import com.core.utils.DbHelper;
import com.zhhr.entity.*;
import com.zhhr.entity.Dictionary;
import com.zhhr.util.DictUtil;
import org.apache.log4j.Logger;
import org.comet4j.core.CometContext;
import org.comet4j.core.CometEngine;

import com.core.pool.ThreadPool;
import com.core.utils.OSUtils;
import com.zhhr.dao.BaseInfoMapper;
import com.zhhr.dao.ScanResultsMapper;
import com.zhhr.dao.ScanTaskMapper;
import com.zhhr.dao.SourceTargetDefMapper;
import com.zhhr.dao.TableColumnsTaskMapper;
import com.zhhr.dao.TablePagingMapper;
import com.zhhr.dao.TableTaskMapper;
import com.zhhr.dao.TaskMapper;
import com.zhhr.dao.TaskTabownerRelationMapper;
import com.zhhr.dao.TemplateRelationMapper;
import com.zhhr.dao.ZxBaseInfoMapper;
import com.zhhr.dao.ZxDbSrcMapper;
import com.zhhr.dao.ZxTmDetailMapper;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.SpringUtil;
import com.zhhr.util.TaskHisUtil;

public abstract class DbToDbTask extends Thread{
	
	public Logger logger = Logger.getLogger(DbToDbTask.class);
	
	//获取一个线程解决的行数
	public abstract int getThreadRowNum();
	//IP地址初始值
	protected  static final String TEMPIPSTATE="未分配";
	//失败的任务
	protected  AbstractQueue<TableTask> failTableQueue =null;
	
	//获得任务共计使用的线程数总和
	public abstract LinkedList<?> prepareThread(String source_Owner);

    //获得连接
	public abstract Connection getDbConnection(String sourceTargetId);
	//监听 chaanel 用于页面刷新
	private static final String ASYN_REFRESH_CHANNEL = "asynRefreshListener";
	//通过taskid得到没有禁用任务表list
	public List<TableTask> getDisableTableTaskByTaskId(String taskId) {
		
		TableTaskMapper ttm = (TableTaskMapper)SpringUtil.getBean("tableTaskMapper");
		List<TableTask> list = ttm.getDisableTableTaskByTaskId(taskId);
		ttm.setMainTaskStatusByTaskId(taskId);
		return list;
	}
	
	//通过taskid得到没有禁用且不是成功状态的任务表list
	public List<TableTask> getDisableAndFailTableTaskByTaskId(String taskId) {
		TableTaskMapper ttm = (TableTaskMapper)SpringUtil.getBean("tableTaskMapper");
		List<TableTask> list = ttm.getDisableAndFailTableTaskByTaskId(taskId);
		ttm.setMainTaskStatusByTaskId(taskId);
		return list;
	}
	
	//(通过表任务tableId)获取表任务
	public List<TableTask> getTableTaskByTableId(String tableId) {
		List<TableTask> list = new ArrayList<TableTask>();
		TableTaskMapper ttm = (TableTaskMapper)SpringUtil.getBean("tableTaskMapper");
		TableTask tableTask = ttm.selectByPrimaryKey(tableId);
		ttm.setSubTaskStatusByTableId(tableId);
		list.add(tableTask);
		return list;
	}
	/**
	 * 删除表分页线程记录
	 * @return
	 */
	public int deleteTablePagingByTableId(String tableId){
		TablePagingMapper tpm = (TablePagingMapper) SpringUtil.getBean("tablePagingMapper");
		return tpm.deleteByTableId(tableId);
	}
	/**
	 * 删除任务分页线程记录
	 * @return
	 */
	public int deleteTablePagingByTaskId(String taskId){
		TablePagingMapper tpm = (TablePagingMapper) SpringUtil.getBean("tablePagingMapper");
		return tpm.deleteByTaskId(taskId);
	}
	/**
	 * 所有查询列名
	 * @param tableId
	 * @return
	 */
	public String getColumns(String tableId){
		TableColumnsTaskMapper tableColumnsTaskDm=(TableColumnsTaskMapper) SpringUtil.getBean("tableColumnsTaskMapper");
		SourceTargetDefMapper stdm = (SourceTargetDefMapper)SpringUtil.getBean("sourceTargetDefMapper");
		TableTaskMapper ttm = (TableTaskMapper)SpringUtil.getBean("tableTaskMapper");
		TableTask tableTask = ttm.selectByPrimaryKey(tableId);
		SourceTargetDef sourceTargetDef = stdm.selectByPrimaryKey(tableTask.getSourceId());
		String type = sourceTargetDef.getDataBase();
		List<TableColumnsTask> tableColumnsTasks = tableColumnsTaskDm.getTableColumnsTaskListByTableId(tableId);
		StringBuffer stringBuffer=new StringBuffer();
		
		String DATA_XML_MASKING =  ParamUtil.getParamValue("DATA_XML_MASKING");
		
		
		
		
		for (TableColumnsTask tableColumnsTask : tableColumnsTasks) {
			
			if(null != DATA_XML_MASKING && DATA_XML_MASKING.equals("Y")) {
				if(tableColumnsTask.getColumnName().indexOf("xml☆☆")==0){
					continue;
				}
			}
			String delimiter = "\"";
			if("MYSQL".equalsIgnoreCase(type)){
				delimiter = "`";
			}else if("INFORMIX".equalsIgnoreCase(type)||"teradata".equalsIgnoreCase(type)){
				delimiter = "";
			}
			stringBuffer.append(delimiter+tableColumnsTask.getColumnName()+delimiter+",");
		}	
		String columns = stringBuffer.toString();
		logger.info("所有列:"+columns);
		columns=columns.substring(0,columns.lastIndexOf(","));
		return columns;
	}
	public String getColumnsMs(String taskName,String tableOwner,String tableName){
		//获取所有导入表
		BaseInfoMapper bim = (BaseInfoMapper) SpringUtil.getBean("baseInfoMapper");
		List<ApplyCol> tableColumns = bim.getApplyColByTable(taskName,tableName,tableOwner);
		StringBuffer stringBuffer=new StringBuffer();
		for (ApplyCol applyCol : tableColumns) {
			stringBuffer.append("\""+applyCol.getCode()+"\",");
		}	
		String columns = stringBuffer.toString();
		
		if(null!=columns && columns.length()>=1){
			columns=columns.substring(0,columns.length()-1);
			
			logger.info("任务["+taskName+"]表:"+tableOwner+"."+ tableName+"::columns==:"+columns);
			
			return columns;
		}else{
			logger.error("任务["+taskName+"]表:"+tableOwner+"."+ tableName+"获取列信息为空!");
			columns=columns.substring(0,columns.length()-1);
			return null;
		}
	}
	/**
	 * 符合算法
	 * @param taskName
	 * @param tableOwner
	 * @param tableName
	 * @param tableId
	 * @return
	 */
//	public String getColumnsMsTableTask(String taskName,String tableOwner,String tableName,String tableId){
//		//获取所有导入表
//		MsTableColumnsTaskMapper bim = (MsTableColumnsTaskMapper) SpringUtil.getBean("msTableColumnsTaskMapper");
//		List<MsTableColumnsTask> tableColumns = bim.getTableColumnsTaskListByTableId(tableId);
//		StringBuffer stringBuffer=new StringBuffer();
//		for (MsTableColumnsTask msTableColumnsTask : tableColumns) {
//			stringBuffer.append("\""+msTableColumnsTask.getColumnName()+"\",");
//		}	
//		String columns = stringBuffer.toString();
//		
//		if(null!=columns && columns.length()>=1){
//			columns=columns.substring(0,columns.length()-1);
//			
//			logger.info("任务["+taskName+"]表:"+tableOwner+"."+ tableName+"::columns==:"+columns);
//			
//			return columns;
//		}else{
//			logger.error("任务["+taskName+"]表:"+tableOwner+"."+ tableName+"获取列信息为空!");
//			columns=columns.substring(0,columns.length()-1);
//			return null;
//		}
//		
//		
//	}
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
	
	public int getTableTaskCount(String taskId){
		TableTaskMapper ttm = (TableTaskMapper)SpringUtil.getBean("tableTaskMapper");
		int count = ttm.getTableTaskCount(taskId);
		return count;
	}

	/**根据taskId修改任务
	 * @param task
	 */
	public void updateTaskStatus(Task task) {
		/*0初始化;1预处理中;2预处理完成;3执行中；4成功；5失败；6暂停；7停止；8等待;11创建临时表失败;12创建临时表成功;13复制数据到临时表失败;14复制数据到临时表成功;15清空源表失败;
		 16清空源表成功;17脱敏失败;18完成有失败;19卸载中;20脱敏中;21装载中;22成功有脏数据;23拆分完成;24拆分失败;25LOAD文件脱敏脱敏完成;
		 26LOAD文件脱敏失败;27合并完成;28合并失败;29load完成;30load失败;31EXPORT导出完成;32EXPORT导出失败;33DROPTMP_FAILURE临时表删除失败;
		*/    
		Integer[] source_status = {2,3,4,5,6,7,8,11,12,13,14,15,16,17,18,19,20,21,22,23,24,25,26,27,28,29,30,31,32,33};
		int tableTaskCount = getStatusCount(task.getId(), source_status);//所有启动的表任务个数
		Integer[] status = {3,5,11,12,13,14,15,16,17,18,19,20,21,22,23,24,25,26,27,28,29,30,31,32,33};
		int statusCount = getStatusCount(task.getId(), status);//非成功，暂停，停止的表任务个数
		logger.info("所有启动的表任务个数=:"+tableTaskCount);
		
		logger.info("非成功，暂停，停止的表任务个数=:"+statusCount);
		if (statusCount > 0 && statusCount == tableTaskCount) {// 全部表失败
			TaskManager.updateTaskStatus(task.getId(), 5);// 5：失败
		} else if(statusCount > 0 && statusCount < tableTaskCount){
			TaskManager.updateTaskStatus(task.getId(), 9);// 9=完成有失败
		} else {// 成功
			TaskManager.updateTaskStatus(task.getId(), 4);
		}
		
		/*
		//大任务状态 0初始化；1.预处理中;2预处理完成;3执行中；4成功；5失败；6暂停；7停止；8禁用；9完成有失败;19卸载中;20脱敏中;21装载中
		//20190514 wm 添加 状态12,14,16 解决表任务中清空源表成功，但是任务的状态已经为成功了的bug
		Integer[] playStatus = { 3, 6 ,8,12,14,16,19,20,21,23,25,27,29,31}; // 任务下表是否有执行的
		int playCount = getStatusCount(task.getId(), playStatus);
		if (playCount == 0) {//没有执行中的表任务
			//该任务下的所有表任务个数
			int tableTaskCount = getTableTaskCount(task.getId());
			Integer[] status = {5,11,13,15,17,24,26,28,30,32,33};//EXPORT导出完成 31  load失败30
			int statusCount = getStatusCount(task.getId(), status);
			if (statusCount > 0 && statusCount == tableTaskCount) {// 全部表失败
				TaskManager.updateTaskStatus(task.getId(), 5);// 5：失败
			} else if(statusCount > 0 && statusCount < tableTaskCount){
				TaskManager.updateTaskStatus(task.getId(), 9);// 9=完成有失败
			} else {// 成功
				TaskManager.updateTaskStatus(task.getId(), 4);
			}
			//zxs add 2017-2-20 解决表任务异常 库任务状态为执行中
		}else{
			Integer[] playTaskStatus = {3,8};
			int playCount1 = getStatusCount(task.getId(), playTaskStatus);
			
			if(playCount1 > 0){
			//	updateTableTaskStatus(task);
			//	TaskManager.updateTaskStatus(task.getId(), 9);// 9=完成有失败
			}
		}

	*/}
	
	/**
	 * 根据表任务id将执行中的状态更新为失败!
	 * @param tableId
	 */
	public void updateTableTaskStatusByTableId(String tableId) {
		TableTaskMapper ttm = (TableTaskMapper)SpringUtil.getBean("tableTaskMapper");
		ttm.updateStatusByTableTaskIdAndStatusAndStatus(tableId,5, 3,"请查看错误日志");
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
	 * 查询只包含脱敏的任务表 [暂时不用本地脱敏预留,目前用的 getDisableTableTaskByTaskId()]
	 * 通过taskid得到没有禁用任务表list
	public List<TableTask> getDisableTableTaskByTaskId(String taskId) {
	 */
	public List<TableTask> getLocalTaskByTaskId(String taskId){
		TableTaskMapper ttm = (TableTaskMapper)SpringUtil.getBean("tableTaskMapper");
		return ttm.getLocalTaskByTaskId(taskId);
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
	 * 更新表状态，不含时间
	 * @param tableId
	 * @param retMessage
	 * @param status
	 */
	public void updateTableTaskStatusByTableID(String  tableId,String retMessage,int status){
		TableTask table = new TableTask();
		table.setTableId(tableId);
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
				//	if(isTaskRun){
				//		this.updateTaskStatus(task);	
				//	}else{
				//		this.updateTableTaskStatusByTableId(tableTask.getTableId());
				//	}
				
					logger.info("pool.taskQueue.isEmpty()= "+pool.taskQueue.isEmpty() +"pool.pausableThreadPool.getQueue().isEmpty()="+pool.pausableThreadPool.getQueue().isEmpty()+" pool.IS_POOL_STOP="+ pool.IS_POOL_STOP+"<" + task.getTaskName()+ ">任务完成!");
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
					try {
						CometEngine engine = CometContext.getInstance().getEngine();
						if(engine!=null){
							engine.sendToAll(ASYN_REFRESH_CHANNEL, true);
						}
						
					} catch (Exception e) {
						e.printStackTrace();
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
	/**
	 * 检查线程池完成状态
	 * @param pool
	 * @param isTaskRun
	 * @param task
	 * @param isTableTaskRun
	 * @param tableTask
	 */
	public void checkPoolState(ThreadPool pool){
		while (true) {
			logger.debug("任务缓冲队列:" + pool.taskQueue.size());
			if ((pool.taskQueue.isEmpty() && pool.pausableThreadPool.getQueue().isEmpty()) || pool.IS_POOL_STOP) {
				pool.pausableThreadPool.shutdown();
				if (pool.pausableThreadPool.isTerminated()) {
					break;
				}
			}
			try {
				Thread.sleep(500);
			} catch (InterruptedException e) {
				e.printStackTrace();
			}
		}
	}
	
	/**
	 * 检查本地脱敏任务状态
	 * @param copyTaskPool
	 * @param maskingPool
	 * @param isTaskRun
	 * @param task
	 * @param isTableTaskRun
	 * @param table
	 */
	public void checkLocalMaskingTaskState(ThreadPool copyTaskPool,ThreadPool maskingPool,boolean isTaskRun,Task task,boolean isTableTaskRun,TableTask table){
		while (true) {
			if ((copyTaskPool.taskQueue.isEmpty() && copyTaskPool.pausableThreadPool.getQueue().isEmpty()) 
					|| copyTaskPool.IS_POOL_STOP) {// 判断复制线程池等待队列是否为空
				copyTaskPool.pausableThreadPool.shutdown();// 为空,等待任务停止
				if (copyTaskPool.pausableThreadPool.isTerminated()) {// 判断复制线程池是否结束
					if ((maskingPool.taskQueue.isEmpty() && maskingPool.pausableThreadPool.getQueue().isEmpty())
							|| maskingPool.IS_POOL_STOP) {// 判断脱敏线程等待队列是否为空
						if(null != maskingPool.pausableThreadPool){
							maskingPool.pausableThreadPool.shutdown();// 为空,等待任务停止
						}
						if (null == maskingPool.pausableThreadPool || maskingPool.pausableThreadPool.isTerminated()) {// 判断脱敏线程池是否结束
							//this.updateTableTaskStatus(task);
							this.updateTaskStatus(task);
							logger.info("<" + task.getTaskName()+ ">任务完成");
							logger.info("复制共计执行线程="+copyTaskPool.pausableThreadPool.getCompletedTaskCount());
							logger.info("脱敏共计执行线程="+maskingPool.pausableThreadPool.getCompletedTaskCount());
							if (isTaskRun) {
								//TaskManager.updateTaskEndDate(task.getId(), new Date());//主任务执行完，增加结束时间
								TaskManager.updateTaskEndDateBasedState(task.getId());
								if(null!= copyTaskPool   && copyTaskPool.IS_POOL_STOP && null != maskingPool && maskingPool.IS_POOL_STOP){
									TaskManager.updateTaskStatus(task.getId(), 7);
								}
								TaskManager.taskMap.remove(task.getId());
								TaskManager.taskMap.remove(task.getId()+ "_1");
							} else {
								if(copyTaskPool.IS_POOL_STOP && maskingPool.IS_POOL_STOP){
									//TableTaskManager.updateTableTaskStatus(table.getTableId(),7);
								}
								TableTaskManager.tableTaskMap.remove(table.getTableId());
								TableTaskManager.tableTaskMap.remove(table.getTableId()+ "_1");
							}
							//注册监听器
							
							logger.info("task.getBusinessChannel()==:"+task.getBusinessChannel());
							if(null == task.getBusinessChannel() || task.getBusinessChannel().trim().equals("")){
								try {
								CometEngine engine = CometContext.getInstance().getEngine();
								engine.sendToAll(ASYN_REFRESH_CHANNEL, true);
								} catch (Exception e) {
									e.printStackTrace();
								}
							} 
							
							
							break;
						}
					}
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
		//TableTaskMapper ttm = (TableTaskMapper)SpringUtil.getBean("tableTaskMapper");		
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
		//TaskMapper tm = (TaskMapper)SpringUtil.getBean("taskMapper");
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
	
	/** 
	 * 更新表任务的历史记录
	 * @param tableTask
	 * @param task
	 */
	public void updateTaleHis(TableTask tableTask, Task task){
		TaskMapper tm = (TaskMapper)SpringUtil.getBean("taskMapper");
		TableTaskMapper ttm = (TableTaskMapper)SpringUtil.getBean("tableTaskMapper");
		Task ts = tm.selectByPrimaryKey(task.getId());
		TaskHis th = new TaskHis();
		th.setId(ts.getTaskHisId());
		TableTask tt = ttm.selectByPrimaryKey(tableTask.getTableId());
		TaskHis sth = TaskHisUtil.tableTaskTotaskHis(tt, th);
		sth.setId(tt.getTableHisId());
		TaskHisUtil.update(sth);
	}
	
	//按照表大小排序
	public List<TableTask> getDisableAndFailTableTaskByTaskId2(String taskId) {
		TableTaskMapper ttm = (TableTaskMapper)SpringUtil.getBean("tableTaskMapper");
		List<TableTask> list = ttm.getDisableAndFailTableTaskByTaskId2(taskId);
		return list;
	}
	
	//中信银行添加脱敏详细报表展现报表
	public void insertZxTmDetail(String taskId){
		try {
			TaskMapper tm = (TaskMapper)SpringUtil.getBean("taskMapper");
			Task task = tm.selectByPrimaryKey(taskId);
			TaskTabownerRelationMapper taskTabOwnRelationMapper = (TaskTabownerRelationMapper)SpringUtil.getBean("taskTabownerRelationMapper");
			ScanTaskMapper scanTaskMapper = (ScanTaskMapper)SpringUtil.getBean("scanTaskMapper");
			TemplateRelationMapper templateRelationMapper = (TemplateRelationMapper)SpringUtil.getBean("templateRelationMapper");
			TableTaskMapper tableTaskMapper = (TableTaskMapper)SpringUtil.getBean("tableTaskMapper");
			ScanResultsMapper scanResultsMapper = (ScanResultsMapper)SpringUtil.getBean("scanResultsMapper");
			ZxBaseInfoMapper zxBaseInfoMapper = (ZxBaseInfoMapper)SpringUtil.getBean("zxBaseInfoMapper");
			ZxTmDetailMapper zxTmDetailMapper = (ZxTmDetailMapper)SpringUtil.getBean("zxTmDetailMapper");
			ZxDbSrcMapper zxDbSrcMapper = (ZxDbSrcMapper)SpringUtil.getBean("zxDbSrcMapper");

			String templateId = scanTaskMapper.selectByPrimaryKey(task.getScanTaskId()).getTemplateId();
			List<TemplateRelation> templateRelationList =  templateRelationMapper.getElementAndRuleById(templateId);
			ZxBaseInfo zxBaseInfo = zxBaseInfoMapper.selectByPrimaryKey(scanTaskMapper.selectByPrimaryKey(task.getScanTaskId()).getAttribute1());
			if(zxBaseInfo==null){
				return;
			}
			//库
			List<TaskTabownerRelation> list = taskTabOwnRelationMapper.getTaskTabownerRelationByTaskId(taskId);
			for(int i=0;i<list.size();i++){
					ZxTmDetail zxTmDetail = new ZxTmDetail();
					String tabowner = list.get(i).getSourceTabowner();
					zxTmDetail.setDatabase(tabowner);
					zxTmDetail.setSensitiveType(templateRelationList.size());//敏感字段类别数量
					List<ScanResults> scanResultList = scanResultsMapper.getScanTableByTableOwner(task.getScanTaskId(),tabowner);
					zxTmDetail.setSensitiveField(scanResultList.size());//敏感字段数量
					List<TableTask> tableTaskList = tableTaskMapper.getTaskByTaskIdAndTabOwner(taskId, tabowner);			
					zxTmDetail.setTmTable(tableTaskList.size());//脱敏表数量
					zxTmDetail.setTmStartdate(task.getStartDate());//开始时间
					zxTmDetail.setTmEnddate(task.getEndDate());//结束时间
					zxTmDetail.setAppno(zxBaseInfo.getTaskNo());//任务单号
					zxTmDetail.setTmType("C");//脱敏类型
					List<ZxDbSrc> DbSrcList = zxDbSrcMapper.selectByTaskId(zxBaseInfo.getTaskId());
					if(DbSrcList.get(0).getResourceIndex().equals("D")){
						zxTmDetail.setDatabase("库");//库
					}
					zxTmDetail.setTmResourceIndex(DbSrcList.get(0).getResourceIndex());
					zxTmDetailMapper.insert(zxTmDetail);
					
				}
		} catch (Exception e) {
			// TODO Auto-generated catch block
			logger.info("中信银行添加脱敏详细报表展现报表  失败! ");
			e.printStackTrace();
		}
	}

	/**
	 * 更新原表数据量
	 * @param tableId
	 */
	public void updateSourceCount(String tableId) {
		TableTask table = new TableTask();
		table.setTableId(tableId);
		table.setSourceCount(0l);
		TableTaskManager.updateTableTask(table);
	}
	
	/**
	 *  获取源目标库信息
	 * @param sourceTargetId
	 * @param sysCon
	 * @return
	 * @throws SQLException
	 */
	public SourceTargetDef getsourceTargeDefById(String sourceTargetId){//通过模版id获取正则及脱敏算法集合
		SourceTargetDefMapper sourceTargetDefDm=(SourceTargetDefMapper) SpringUtil.getBean("sourceTargetDefMapper");
		
		return sourceTargetDefDm.selectByPrimaryKey(sourceTargetId);
	
	}
	/**
	 * 分布式脱敏，采用从数据库取单个表放入到线程池中 1、判断cpu、mem 使用状况、若>80% ,(默认、系统参数可配置)休眠5分钟，再查询
	 * ，若<=80%(默认、系统参数可配置) 执行以下步骤 2、修改表任务的ip。 3、取出该ip表任务。 4、加入线程池 5、若任务下无表任务，就跳出循环
	 */
			
	protected TableTask getTableTask(TableTaskMapper tableTaskMapper, String localIP,Double cpuUsage,Double memoryUsage,String taskId,String tableId,boolean isTaskRun,boolean startFlag) {
		// 1、判断cpu、mem 使用状况、若>80% ,(默认、系统参数可配置)休眠5分钟，再查询 ，若<=80%(默认、系统参数可配置) 执行以下步骤
		TableTask tableTask = null;
		while (true) {
			 Double currentcpuUsage = OSUtils.cpuUsage();
			 Double currentmemoryUsage = OSUtils.memoryUsage();
		   logger.info("CPU 使用率："+currentcpuUsage+"% ， 内存使用率："+currentmemoryUsage+"%");
			if (currentcpuUsage <= cpuUsage && currentmemoryUsage <= memoryUsage) {
				// 首先从队列里取表任务：
				int rowCountResult = 0;
				// 任务
				if (isTaskRun) {
					if (failTableQueue == null || failTableQueue.isEmpty()) {
						//重新执行
						if (startFlag) {
							// 获取一个表任务
							tableId=tableTaskMapper.getlimitOneTableByTaskId(taskId,null);
						} else {
						  // 执行，执行所有未禁用的表、状态不是成功的。失败的表未考虑。
							tableId=tableTaskMapper.getlimitOneTableByTaskId(taskId,TEMPIPSTATE);
						}
						
						if (tableId!=null) {
							rowCountResult = tableTaskMapper.updateIPByTableId(tableId, localIP);
						}
						if (rowCountResult == 1) {
							tableTask = tableTaskMapper.selectByPrimaryKey(tableId);
						}else {
							//说明，发生了并发获取、获取任务下IP地址为未分配、状态为预处理的表任务个数。在重新获取一次
							int preNum=tableTaskMapper.getPreStateTableNumByTaskId(taskId);
						  if(preNum>1) {
						     logger.info("获取表任务失败，从新获取，剩余 "+preNum+" 表任务未加入线程池中！ ");
							  continue;
						  }else{
							  break;
						  }
						}

					} else {
						tableTask = failTableQueue.poll();
					}
				} else {
					// 表任务 ，在本机上执行
					// 先判断表任务是否有ip，若没有ip，重新分配ip，若有ip，直接在所在机器上执行脱敏

					tableTask = tableTaskMapper.selectByPrimaryKey(tableId);
					// 未分配 IP
					if (TEMPIPSTATE.equals(tableTask.getAttribute7()) || tableTask.getAttribute7() == null) {
						// 修改ip
						rowCountResult = tableTaskMapper.updateIPByTableId(tableId, localIP);
				} else {
						// 已经分配过ip
						if (!localIP.equals(tableTask.getAttribute7())) {
							tableTask = null;
						}
					}
				}
				
				logger.info("获取表名==：IP=:"+localIP+"_"+tableTask.getTableOwner()+""+tableTask.getTableName());
				break;
			} else {
				logger.info(String.format("CPU[%f],MEM[%f] 、使用率过大，休眠5分钟再加入线程池！", currentcpuUsage, currentmemoryUsage));
				// 休眠5分钟
				try {
					Thread.sleep(300000);
				} catch (InterruptedException e) {
					e.printStackTrace();
				}
			}
		}
		if(tableTask==null) {
			logger.info("任务已全部加入脱敏服务器线程池上！");
	
		}else {
			logger.info(String.format("表[%s.%s],加入脱敏服务器[%s]线程池上脱敏！",tableTask==null?null: tableTask.getTableOwner(),tableTask==null?null:tableTask.getTableName(), localIP));
		}
		return tableTask;
	}	
	
	public String getCirroDataColumns(String tableId){
		TableColumnsTaskMapper tableColumnsTaskDm=(TableColumnsTaskMapper) SpringUtil.getBean("tableColumnsTaskMapper");
		List<TableColumnsTask> tableColumnsTasks = tableColumnsTaskDm.getTableColumnsTaskListByTableId(tableId);
		List<Dictionary> listDict = DictUtil.getdictDetailByParentCode(DbHelper.DB_CIRRO_KEY_WORD);
		Map<String, String> dbKeyWordMap = listDict.stream().collect(Collectors.toMap(k -> k.getCode().toUpperCase(), Dictionary::getValue));
		StringBuffer stringBuffer=new StringBuffer();
		for (TableColumnsTask tableColumnsTask : tableColumnsTasks) {
			
			
		//	if("TIMESTAMP(6)".equals(tableColumnsTask.getDataType())){
		//		stringBuffer.append("to_char("+tableColumnsTask.getColumnName()+"),");
		//	}
		 //else if("DATE".equals(tableColumnsTask.getDataType())){
		//		stringBuffer.append("to_char("+tableColumnsTask.getColumnName()+",'yyyy-mm-dd HH24:MI:SS'),");
		//	}else{

			//this.thread_sql = ;
			//	stringBuffer.append(tableColumnsTask.getColumnName()+",");

			stringBuffer.append(DbHelper.sqlKeyWordsReplace(dbKeyWordMap, tableColumnsTask.getColumnName())+",");
		//	}
			
		}	
		String columns = stringBuffer.toString();
		columns=columns.substring(0,columns.length()-1);
		return columns;
	}
}
