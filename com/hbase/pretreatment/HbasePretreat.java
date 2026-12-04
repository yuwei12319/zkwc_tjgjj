package com.hbase.pretreatment;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Date;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.apache.hadoop.hbase.HTableDescriptor;
import org.apache.log4j.Logger;
import org.comet4j.core.CometContext;
import org.comet4j.core.CometEngine;

import com.core.mask.TableTaskManager;
import com.core.mask.TaskManager;
import com.core.pool.ThreadPool;
import com.core.pretreatment.PreTableTaskManager;
import com.core.pretreatment.PreTaskHis;
import com.core.pretreatment.PreTaskManager;
import com.core.utils.ContantsUtils;
import com.core.utils.DBUtils;
import com.core.utils.Helper;
import com.core.utils.UbLogUtils;
import com.hbase.utils.HbaseConnection;
import com.hbase.utils.HbaseUtils;
import com.mongodb.pretreatment.MongoDBPretreatThread;
import com.mongodb.utils.MongoDBUtils;
import com.mongodb.utils.MongoDbConnection;
import com.zhhr.dao.ImpTaskTablesMapper;
import com.zhhr.dao.ScanResultsMapper;
import com.zhhr.dao.ScanTaskMapper;
import com.zhhr.dao.ScanTaskTablesMapper;
import com.zhhr.dao.TableColumnsTaskMapper;
import com.zhhr.dao.TablePartitionTaskMapper;
import com.zhhr.dao.TableTaskMapper;
import com.zhhr.dao.TaskMapper;
import com.zhhr.dao.TaskTabownerRelationMapper;
import com.zhhr.entity.ScanTask;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.entity.TaskTabownerRelation;
import com.zhhr.entity.Users;
import com.zhhr.util.SpringUtil;
import com.zhhr.util.TaskStatusContants;
import com.zhhr.util.UUIDUtil;

public class HbasePretreat extends Thread {

	
	Logger logger = Logger.getLogger(HbasePretreat.class);
	Task task = null; //任务
	ThreadPool pool = null;//线程池
	SourceTargetDef sourceDef = null;//源链接配置
	SourceTargetDef targetDef = null;//目标链接配置
	Users users = null;//操作用户
	Helper helper = new Helper();
	String sourceDataBaseType;
	TableTask tableTask = null;//表任务
	boolean flag = false;//是否表任务
	// 监听 chaanel 用于页面刷新
	private static final String ASYN_REFRESH_CHANNEL = "asynRefreshListener";
	
	public HbasePretreat(ThreadPool pool,Task task,SourceTargetDef sourceDef,SourceTargetDef targetDef,Users users){
		this.pool = pool;
		this.task = task;
		this.sourceDef = sourceDef;
		this.targetDef = targetDef;
		this.users = users;
	}
	
	//表任务构造
	public HbasePretreat(ThreadPool pool,Task task,SourceTargetDef sourceDef,SourceTargetDef targetDef,Users users,TableTask tableTask){
		this.pool = pool;
		this.task = task;
		this.sourceDef = sourceDef;
		this.targetDef = targetDef;
		this.users = users;
		this.tableTask = tableTask;
		this.flag = true;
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
	public void run(){
		if(flag){
			this.tablePreRun();
		}else{
			logger.info(this.task.getTaskName()+"预处理,已启动,请稍等...");
			
			//1.删除该任务的历史预处理
			boolean historyPre = this.delHistoryPre(this.task.getId());
			logger.debug("historyPre="+historyPre);
	        //2.设置预处理状态为“预处理中”
			TaskManager.updateTaskStatus(this.task.getId(),1); // 1=预处理中
			
			PreTaskHis.insertPreHis(this.task);//插入操作历史记录
			
			//任务的开始时间结束时间置空
			TaskManager.updateNullTaskEndDate(this.task.getId());
			TaskManager.updateNullTaskStartDate(this.task.getId());
			//任务的抽取数量置空
			TaskMapper tm = (TaskMapper)SpringUtil.getBean("taskMapper");
			tm.updateAttribute9ByTaskId(this.task.getId());
			TaskManager.updateTaskStartDate(this.task.getId(), new Date());
			//3.抓取配置的用户下的表和列
			List<TaskTabownerRelation> list = getOwnerList(this.task.getId());
			//获取所有表
			ScanResultsMapper srm = (ScanResultsMapper) SpringUtil.getBean("scanResultsMapper");
			ScanTaskMapper stm = (ScanTaskMapper) SpringUtil.getBean("scanTaskMapper");
			//记录预处理表线程执行的状态
			Map<String,String> registerThreadStatusMap = new LinkedHashMap<String,String>();
			int i=0;
	
			ImpTaskTablesMapper ittm = (ImpTaskTablesMapper) SpringUtil.getBean("impTaskTablesMapper");
			boolean flag_file = false;//导入文件判断
			List<String> flag_tabs = ittm.selectByTaskId(this.task.getId());
			if(null !=flag_tabs && flag_tabs.size() >=1){
				flag_file = true;
			}
			this.sourceDataBaseType = sourceDef.getDataBase();
			
			HbaseConnection sourceConnection=null;
			try {
				sourceConnection=HbaseUtils.getDbConnection(sourceDef.getSourceTargetId());
			for( TaskTabownerRelation ttr:list) {
					ScanTask scanTask = stm.selectByPrimaryKey(task.getScanTaskId());
					List<?> tableList = null;
					List<String> tableFileList = null;
					if(("2".equalsIgnoreCase(scanTask.getAttribute1()) || 
							"3".equalsIgnoreCase(scanTask.getAttribute1())) &&
							!"N".equals(this.task.getAllTab())){//按导入信息扫描或按表扫描
						ScanTaskTablesMapper sttm = (ScanTaskTablesMapper) SpringUtil.getBean("scanTaskTablesMapper");
						tableList = sttm.queryTables(this.task.getScanTaskId(),ttr.getSourceTabowner());
					}else{
						tableFileList = ittm.selectByTaskIdAndOwner(this.task.getId(),ttr.getSourceTabowner());
						tableList = srm.getAllTableNamesByScanTaskIdAndTableOwner(this.task.getScanTaskId(),ttr.getSourceTabowner());// '状态：3敏感；4误扫；  暂时不使用:1初始；2已配置脱敏；',
						if(flag_file){//导入文件
							flag_file = true;
							if("N".equals(this.task.getAllTab())){
								tableList.retainAll(tableFileList);
							}else{
								tableList = tableFileList;
							}
						}
					}
					List<String> tableNames=	HbaseUtils.getTables(sourceConnection, ttr.getSourceTabowner());
				//	HTableDescriptor[] tableDess=HbaseUtils.getHTableDescriptors(sourceConnection, ttr.getSourceTabowner());
					for(String tableName: tableNames) {
						i++;
						TableTask table = new TableTask();
						long bytes = 0;
						table.setTableId(UUIDUtil.getUUID());
						table.setStoreSize(bytes);// 存储大小(字节)
						table.setTableName(tableName);// 表名
						table.setTableOwner(ttr.getSourceTabowner());// 表OWNER
						table.setTargetTableOwner(ttr.getTargetTabowner());
						//Long count=HbaseUtils.rowCountByCoprocessor(sourceConnection, ttr.getSourceTabowner()+":"+tableName);
						Long count=0L;
						table.setSourceCount(count);// 行数
						table.setLastAnalyzed(new Date());// 分析日期
						table.setTaskId(this.task.getId());
						table.setAttribute7(ContantsUtils.SERVERIP_TEMPORARY_STATE);
						HbasePretreatThread thread = new HbasePretreatThread(i,this.task,this.sourceDef,this.targetDef,table,this.users,registerThreadStatusMap,false);
						this.pool.addExecuteTask(thread);
					}
			}
			}finally {
					sourceConnection.close();
			}
			
			//4.检查预处理是否完成，如果完成后状态设置为“预处理完成”
			while(true){
				logger.debug("<"+this.task.getTaskName()+"> 检查预处理任务状态 ");
				if(this.pool.taskQueue.isEmpty()|| this.pool.IS_POOL_STOP){
					this.pool.pausableThreadPool.shutdown();
					if(this.pool.pausableThreadPool.isTerminated()){
						if(registerThreadStatusMap.containsValue("failed")){
							TaskManager.updateTaskStatus(this.task.getId(),TaskStatusContants.TASK_STATUS_PRE_FAILURE );//10=预处理失败
						}else{
							TaskManager.updateTaskStatus(this.task.getId(),TaskStatusContants.TASK_STATUS_PRE_COMPLETE );//2=预处理完成
						}
						TaskManager.updateTaskEndDate(this.task.getId(), new Date());
						// 注册监听器用于页面异步刷新
						CometEngine engine = CometContext.getInstance().getEngine();
						engine.sendToAll(ASYN_REFRESH_CHANNEL, true);
						logger.info("<"+this.task.getTaskName()+">预处理任务完成");
						UbLogUtils.insertUbLog(users,String.format("HBASE[%s],结果 预处理任务完成",task.getTaskName()));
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
		
		//3.获取当前表任务的用户和表名
		String sourceTabowner = tableTask.getTableOwner();
		String tableName = tableTask.getTableName();
		//记录预处理表线程执行的状态
		Map<String,String> registerThreadStatusMap = new LinkedHashMap<String,String>();
		MongoDbConnection mongoConnection=null;
		try{
			 mongoConnection=MongoDBUtils.getDbConnection(sourceDef.getSourceTargetId());
				TableTask table = new TableTask();
				Long num_rows=MongoDBUtils.getMongoColCount(mongoConnection, sourceTabowner, tableName);
				table.setTableId(tableTask.getTableId());
				table.setStoreSize(0L);// 存储大小(字节)
				table.setTableName(tableName);// 表名
				table.setTableOwner(sourceTabowner);// 表OWNER
				table.setSourceCount(num_rows);// 行数
				table.setLastAnalyzed(new Date());// 分析日期
				table.setTableNo(tableTask.getTableNo());
				table.setTargetCount(0l);
				table.setRetmessage("");
				MongoDBPretreatThread thread = new MongoDBPretreatThread(1,this.task,this.sourceDef,this.targetDef,table,this.users,registerThreadStatusMap,this.flag);	
				this.pool.addExecuteTask(thread);
		}catch(Exception e){
			e.printStackTrace();
		}finally{
			try {
				mongoConnection.close();
			} catch (SQLException e) {
				e.printStackTrace();
			}
		}
		//4.检查预处理是否完成，如果完成后状态设置为“预处理完成”
		while(true){
			logger.debug("<"+this.tableTask.getTableName()+"> 检查预处理任务状态 ");
			if(this.pool.taskQueue.isEmpty()|| this.pool.IS_POOL_STOP){
				this.pool.pausableThreadPool.shutdown();
				if(this.pool.pausableThreadPool.isTerminated()){
					//TableTaskManager.updateTableTaskStatus(this.tableTask.getTableId(),2);//2=预处理完成
					
					TableTaskManager.updateTableTaskEndDate(this.tableTask.getTableId(), new Date());
					
					logger.info("<"+this.tableTask.getTableName()+">预处理任务完成");
					UbLogUtils.insertUbLog(users,String.format("Oracle[%s],结果 预处理任务完成",task.getTaskName()));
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
	}

	/**
	 * 得到表字节数
	 * 
	 * @param sourceConn
	 * @param tableOwner
	 * @param sourceTable
	 * @return
	 * @throws SQLException 
	 */
	public Map<String,Long> getTableBytesMapByOwner(MongoDbConnection sourceConn, String sourceDataBase,String sourceDataBasetableOwner){
		
		//return DBUtils.queryLongMap(sql_table_bytes, sourceConn);
		
		return null;
	}
	
	/**
	 * 得到表字节数
	 * 
	 * @param sourceConn
	 * @param tableOwner
	 * @param sourceTable
	 * @return
	 * @throws SQLException 
	 */
	public Map<String,Long> getTableBytesMapByOwner(Connection sourceConn, String tableOwner,String sourceDataBase) throws SQLException {
		String sql_table_bytes = helper.getSqlByActivityKey(
				sourceDataBase.toUpperCase(), "GET_TABLE_BYTES_BY_OWNER");
		sql_table_bytes = sql_table_bytes.replace("$OWNER", tableOwner);
		sql_table_bytes = sql_table_bytes +" group by segment_name,owner";
		logger.info("获取数据库表信息中,时间会比较长,请稍等...sql_table_bytes=:"
				+ sql_table_bytes);
		return DBUtils.queryLongMap(sql_table_bytes, sourceConn);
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
