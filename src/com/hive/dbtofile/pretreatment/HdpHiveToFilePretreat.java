package com.hive.dbtofile.pretreatment;

import java.sql.Connection;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.apache.log4j.Logger;
import org.comet4j.core.CometContext;
import org.comet4j.core.CometEngine;

import com.core.mask.TaskManager;
import com.core.pool.ThreadPool;
import com.core.pretreatment.DbToFilePretreat;
import com.core.pretreatment.PreTaskHis;
import com.core.pretreatment.PreTaskManager;
import com.core.utils.UbLogUtils;
import com.hive.utils.HiveBroker;
import com.zhhr.dao.ImpTaskTablesMapper;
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

public class HdpHiveToFilePretreat extends DbToFilePretreat {
	
	Logger logger = Logger.getLogger(HdpHiveToFilePretreat.class);
	Task task = null; //任务
	ThreadPool pool = null;//线程池
	SourceTargetDef sourceDef = null;//源链接配置
	SourceTargetDef targetDef = null;//目标链接配置
	Users users = null;//操作用户
	//注册channel
    final String ASYN_REFRESH_CHANNEL = "asynRefreshListener";
		//刷新页面
     CometEngine engine = CometContext.getInstance().getEngine();

	public HdpHiveToFilePretreat(ThreadPool pool,Task task,SourceTargetDef sourceDef,SourceTargetDef targetDef,Users users){
		this.pool = pool;
		this.task = task;
		this.sourceDef = sourceDef;
		this.targetDef = targetDef;
		this.users = users;
	}

	/**
	 * 得到连接
	 * @param sourceTargetId
	 * @return
	 */
	public Connection getDbConnection(String sourceTargetId) {
		HiveBroker hb = new HiveBroker();
		Connection conn = null;
		try {
			conn = hb.getConnectionBySourceTargetId(sourceTargetId);
		} catch (Exception e) {
			logger.error("数据库连接错误："+e.getMessage());
			e.printStackTrace();
			new RuntimeException("数据库连接错误："+e.getMessage());
		} 
		return conn;
	}

	/**
	 * 得到表拥有者的关系(hive是数据库)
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
		TablePartitionTaskMapper tptm =  (TablePartitionTaskMapper)SpringUtil.getBean("tablePartitionTaskMapper");
		tptm.deleteTablePartitionTaskByTaskId(taskId);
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
		//记录预处理表线程执行的状态
		Map<String,String> registerThreadStatusMap = new LinkedHashMap<String,String>();
		int i=0;
		ImpTaskTablesMapper ittm = (ImpTaskTablesMapper) SpringUtil.getBean("impTaskTablesMapper");
		List<String> flag_tabs = ittm.selectByTaskId(this.task.getId());
		boolean flag_file = false;//导入文件判断
		List<String> owners = null;
		if(null !=flag_tabs && flag_tabs.size() >=1){
			//查询需要脱敏的用户
			flag_file = true;
			owners = ittm.selectOwnerByTaskId(this.task.getId());
		}
		for(Iterator it = list.iterator();it.hasNext();){
			TaskTabownerRelation ttr = (TaskTabownerRelation) it.next();
			String sourceTabowner = ttr.getSourceTabowner();
			String targetTabowner = ttr.getTargetTabowner();
			logger.debug("sourceTabowner="+sourceTabowner);
			logger.debug("targetTabowner="+targetTabowner);
			if(flag_file){//导入文件预处理
				if(!owners.contains(sourceTabowner)){
					continue;
				}
			}
			i++;
			HdpHiveToFilePreThread thread = new HdpHiveToFilePreThread(i,this.task,sourceTabowner,targetTabowner,this.sourceDef,this.targetDef,this.users,registerThreadStatusMap);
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
					UbLogUtils.insertUbLog(users,String.format("HdphiveToFile[%s],结果 预处理任务完成",task.getTaskName()));
					PreTaskManager.pretreatMap.remove(this.task.getId());
					//刷新页面
					//CometEngine engine = CometContext.getInstance().getEngine();
					engine.sendToAll(ASYN_REFRESH_CHANNEL, true);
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

	@Override
	public int getThreadRowNum() {
		// TODO Auto-generated method stub
		return 0;
	}

}