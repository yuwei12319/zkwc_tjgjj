package com.sqlserver.pretreatment;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Date;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.apache.log4j.Logger;
import org.comet4j.core.CometContext;
import org.comet4j.core.CometEngine;

import com.core.mask.TableTaskManager;
import com.core.mask.TaskManager;
import com.core.pool.ThreadPool;
import com.core.pretreatment.PreTableTaskManager;
import com.core.pretreatment.PreTaskHis;
import com.core.pretreatment.PreTaskManager;
import com.core.utils.ConnectionBroker;
import com.core.utils.Helper;
import com.core.utils.StringUtils;
import com.core.utils.UbLogUtils;
import com.zhhr.dao.ImpTaskTablesMapper;
import com.zhhr.dao.ScanResultsMapper;
import com.zhhr.dao.ScanTaskMapper;
import com.zhhr.dao.ScanTaskTablesMapper;
import com.zhhr.dao.TableColumnsTaskMapper;
import com.zhhr.dao.TablePartitionTaskMapper;
import com.zhhr.dao.TableTaskMapper;
import com.zhhr.dao.TaskTabownerRelationMapper;
import com.zhhr.entity.ScanTask;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.entity.TaskTabownerRelation;
import com.zhhr.entity.Users;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.SpringUtil;
import com.zhhr.util.UUIDUtil;

public class SqlserverPretreat implements Runnable {
	Logger logger = Logger.getLogger(SqlserverPretreat.class);
	Task task = null; //任务
	ThreadPool pool = null;//线程池
	SourceTargetDef sourceDef = null;//源链接配置
	SourceTargetDef targetDef = null;//目标链接配置
	Users users = null;//操作用户
	String sourceDataBaseType = null;
	Helper helper = new Helper();
	TableTask tableTask = null;//表任务
	boolean flag = false;//是否表任务
	// 监听 chaanel 用于页面刷新
	private static final String ASYN_REFRESH_CHANNEL = "asynRefreshListener";
	public SqlserverPretreat(ThreadPool pool,Task task,SourceTargetDef sourceDef,SourceTargetDef targetDef,Users users){
		this.pool = pool;
		this.task = task;
		this.sourceDef = sourceDef;
		this.targetDef = targetDef;
		this.users = users;
	}

	//表任务构造
	public SqlserverPretreat(ThreadPool pool,Task task,SourceTargetDef sourceDef,SourceTargetDef targetDef,Users users,TableTask tableTask){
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
			conn = cb.makeSqlserverConnection(sourceTargetId);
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
			
			TaskManager.updateTaskStartDate(this.task.getId(), new Date());
			
			//3.抓取配置的用户下的表和列
			List<TaskTabownerRelation> list = getOwnerList(this.task.getId());
			//获取所有表
			ScanResultsMapper srm = (ScanResultsMapper) SpringUtil.getBean("scanResultsMapper");
			ScanTaskMapper stm = (ScanTaskMapper) SpringUtil.getBean("scanTaskMapper");
			//记录预处理表线程执行的状态
			Map<String,String> registerThreadStatusMap = new LinkedHashMap<String,String>();
			ImpTaskTablesMapper ittm = (ImpTaskTablesMapper) SpringUtil.getBean("impTaskTablesMapper");
			boolean flag_file = false;//导入文件判断
			int i=0;
			for(Iterator it = list.iterator();it.hasNext();){
				Statement st_table = null;
				ResultSet rs_table = null;
				TaskTabownerRelation ttr = (TaskTabownerRelation) it.next();
				try{
					ScanTask scanTask = stm.selectByPrimaryKey(task.getScanTaskId());
					List<?> tableList = null;
					List<String> tableFileList = null;
					if(("2".equalsIgnoreCase(scanTask.getAttribute1())||
							"3".equalsIgnoreCase(scanTask.getAttribute1())) &&
							!"N".equals(this.task.getAllTab())){//按导入信息扫描和按表扫描
						ScanTaskTablesMapper sttm = (ScanTaskTablesMapper) SpringUtil.getBean("scanTaskTablesMapper");
						//tableList = sttm.queryTables(this.task.getScanTaskId(),ttr.getSourceTabowner());
						tableList = sttm.queryUpperTables(this.task.getScanTaskId(),ttr.getSourceTabowner());
					}else{
						//tableFileList = ittm.selectByTaskIdAndOwner(this.task.getId(),ttr.getSourceTabowner());
						
						tableFileList = ittm.selectByTaskIdAndUpperOwner(this.task.getId(),ttr.getSourceTabowner());
						//tableList = srm.getAllTableNamesByScanTaskIdAndTableOwner(this.task.getScanTaskId(),ttr.getSourceTabowner());// '状态：3敏感；4误扫；  暂时不使用:1初始；2已配置脱敏；',
						
						tableList = srm.getAllTableNamesByScanTaskIdAndUpperTableOwner(this.task.getScanTaskId(),ttr.getSourceTabowner());// '状态：3敏感；4误扫；  暂时不使用:1初始；2已配置脱敏；',
						if(null != tableFileList && tableFileList.size() !=0){//导入文件
							flag_file = true;
							if("N".equals(this.task.getAllTab())){
								tableList.retainAll(tableFileList);
							}else{
								tableList = tableFileList;
							}
						}
					}
					
					Connection sourceConn = getDbConnection(sourceDef.getSourceTargetId());
					//String tableSql = StringUtils.getSqlByList(tableList, 900,"o.NAME");
					
					String tableSql = StringUtils.getSqlByList("UPPER(",")",tableList, 900,"o.NAME");
					
					String sourceDataBase = sourceDef.getDataBase();
					this.sourceDataBaseType = sourceDataBase;
					String sourceTabowner = ttr.getSourceTabowner();
					String targetTabowner = ttr.getTargetTabowner();
					logger.debug("sourceTabowner="+sourceTabowner);
					logger.debug("targetTabowner="+targetTabowner);
					
					//获取分析表SQL
					String sql = helper.getSqlByActivityKey(sourceDef.getDataBase().toUpperCase(),"GET_TABLES_ANALYZED");
					//String sql = " select max(s.name) OWNER, max(o.name) TABLE_NAME,sum( p.rows)  NUM_ROWS  from sys.partitions p right join sys.tables o on  p.object_id= o.object_id   right join sys.schemas  s on  s.schema_id  =o.schema_id where s.name IN ('$OWNER')";
					sql = sql.replace("$OWNER", sourceTabowner);
					if(("2".equalsIgnoreCase(scanTask.getAttribute1())||
							"3".equalsIgnoreCase(scanTask.getAttribute1())) &&
							!"N".equals(this.task.getAllTab())){
						sql = sql +" AND (o.NAME" +tableSql+")" ; 
					}else{
						if(flag_file){//导入文件
							sql = sql +" AND (o.NAME"+tableSql +")";  
						}else{
							// 是否抓全表
							if("N".equals(this.task.getAllTab())){
								sql = sql +" AND (o.NAME" +tableSql+")" ; 
							}
						}
					}
				    sql = sql + "  group by o.name";
					
					logger.info("获取脱敏表数据信息sql==:"+sql);
					
					st_table = sourceConn.createStatement();
					rs_table = st_table.executeQuery(sql);
					while (rs_table.next()) {
						i++;
						TableTask table = new TableTask();
						String tableOwner = rs_table.getString("OWNER");
						String sourceTable = rs_table.getString("TABLE_NAME");
						//Date last_analyzed = rs_table.getDate("LAST_ANALYZED");
						Date last_analyzed = new Date();
						long num_rows = rs_table.getLong("NUM_ROWS");
						//Map<String,Long> tableBytesMap =getTableBytesMapByOwner(sourceConn,sourceTabowner,sourceDef.getDataBase(),tableSql);
						//long bytes = (null==tableBytesMap.get(tableOwner+"^"+sourceTable)?0:tableBytesMap.get(tableOwner+"^"+sourceTable));
						long bytes = 0l;
						
						table.setTableId(UUIDUtil.getUUID());
						table.setStoreSize(bytes);// 存储大小(字节)
						table.setTableName(sourceTable);// 表名
						table.setTableOwner(tableOwner);// 表OWNER
						table.setSourceCount(num_rows);// 行数
						table.setLastAnalyzed(last_analyzed);// 分析日期
						table.setTableNo((i) + "");
						
						if (isPartition(sourceConn, tableOwner, sourceTable)) {
							table.setMaskWay("2");//2=分区
							table.setPartitionTable("Y");//分区表Y是；N不是
						} else {
							table.setMaskWay(getDefaultMaskWayRW(bytes));
							table.setPartitionTable("N");
						}
						
						SqlserverPretreatThread thread = new SqlserverPretreatThread(i,this.task,sourceTabowner,targetTabowner,this.sourceDef,this.targetDef,table,this.users,registerThreadStatusMap,sourceDataBase,false);
						this.pool.addExecuteTask(thread);
					}
				}catch(Exception e){
					e.printStackTrace();
				}finally{
					if (null != rs_table) {
						try {
							rs_table.close();
							rs_table = null;
						} catch (SQLException e) {
							e.printStackTrace();
						}
					}
				}
							
			}
			//4.检查预处理是否完成，如果完成后状态设置为“预处理完成”
			while(true){
				logger.debug("<"+this.task.getTaskName()+"> 检查预处理任务状态 ");
				if(this.pool.taskQueue.isEmpty()|| this.pool.IS_POOL_STOP){
					this.pool.pausableThreadPool.shutdown();
					if(this.pool.pausableThreadPool.isTerminated()){
					//	TaskManager.updateTaskStatus(this.task.getId(),2);//2=预处理完成
						TaskManager.updateByNoError(this.task.getId(),2);//2=预处理完成
						logger.info("<"+this.task.getTaskName()+">预处理任务完成");
						UbLogUtils.insertUbLog(users,String.format("SqlServer[%s],结果 预处理任务完成",task.getTaskName()));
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
			
			TaskManager.updateTaskEndDate(this.task.getId(), new Date());
			PreTaskHis.updatePreHis(this.task);//修改历史记录
			this.pool.destroyPool();
			logger.info("预处理结束");
		}
		// 注册监听器
		CometEngine engine = CometContext.getInstance().getEngine();
		engine.sendToAll(ASYN_REFRESH_CHANNEL, true);	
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
		String targetTabowner = tableTask.getTargetTableOwner();
		//记录预处理表线程执行的状态
		Map<String,String> registerThreadStatusMap = new LinkedHashMap<String,String>();
		
		Statement st_table = null;
		ResultSet rs_table = null;
		try{
			Connection sourceConn = getDbConnection(sourceDef.getSourceTargetId());
			String sourceDataBase = sourceDef.getDataBase();
			this.sourceDataBaseType = sourceDataBase;
			logger.debug("sourceTabowner="+sourceTabowner);
			logger.debug("targetTabowner="+targetTabowner);
				
			//获取分析表SQL
			String sql = " select max(s.name) OWNER, max(o.name) TABLE_NAME,sum( p.rows)  NUM_ROWS  from sys.partitions p right join sys.tables o on  p.object_id= o.object_id   right join sys.schemas  s on  s.schema_id  =o.schema_id where s.name IN ('$OWNER')";
			sql = sql.replace("$OWNER", sourceTabowner);
			// 表名
			sql = sql +" AND o.NAME ='"+tableName+"'";  
			logger.info("获取脱敏表数据信息sql==:"+sql);
			
			st_table = sourceConn.createStatement();
			rs_table = st_table.executeQuery(sql);
			while (rs_table.next()) {
				TableTask table = new TableTask();
				String tableOwner = rs_table.getString("OWNER");
				String sourceTable = rs_table.getString("TABLE_NAME");
				//Date last_analyzed = rs_table.getDate("LAST_ANALYZED");
				long num_rows = rs_table.getLong("NUM_ROWS");
				long bytes = 0l;
				table.setTableId(tableTask.getTableId());
				table.setStoreSize(bytes);// 存储大小(字节)
				table.setTableName(sourceTable);// 表名
				table.setTableOwner(tableOwner);// 表OWNER
				table.setSourceCount(num_rows);// 行数
				table.setLastAnalyzed(new Date());// 分析日期
				table.setTableNo(tableTask.getTableNo());
				table.setTargetCount(0l);
				table.setRetmessage("");
				if (isPartition(sourceConn, tableOwner, sourceTable)) {
					table.setMaskWay("2");//2=分区
					table.setPartitionTable("Y");//分区表Y是；N不是
				} else {
					table.setMaskWay(getDefaultMaskWayRW(bytes));
					table.setPartitionTable("N");
				}
				
				SqlserverPretreatThread thread = new SqlserverPretreatThread(1,this.task,sourceTabowner,targetTabowner,this.sourceDef,this.targetDef,table,this.users,registerThreadStatusMap,sourceDataBase,flag);
				this.pool.addExecuteTask(thread);
			}
		}catch(Exception e){
			e.printStackTrace();
		}finally{
			if (null != rs_table) {
				try {
					rs_table.close();
					rs_table = null;
				} catch (SQLException e) {
					e.printStackTrace();
				}
			}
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
					UbLogUtils.insertUbLog(users,String.format("SqlServer[%s],结果 预处理任务完成",task.getTaskName()));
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
	 * 判断是否分区表
	 * 
	 * @param sourceConn
	 * @param sourceOwner
	 * @param sourceTable
	 * @return
	 * --表分区情况，数据库中所有表和索引的每个分区在表中各对应一行
	 * ，聚集索引即表本身，还有一个是name的非聚集索引
	 * --partition_id 即分区的ID 
	 * --hobt_id包含此分区的行的数据堆或B树的ID   
	 * SELECT * FROM SYS.PARTITIONS WHERE OBJECT_ID=5575058
	 */
	public boolean isPartition(Connection sourceConn, String sourceOwner,
			String sourceTable) {
		boolean flag = false;
		try {
			Statement st = sourceConn.createStatement();
			 
			//String part_sql = helper.getSqlByActivityKey(this.sourceDataBaseType.toUpperCase(),"CHK_PARTITION_TABLE");
			String part_sql = "select count(*) NUM from ( select p.partition_id,o.object_id table_id,o.name table_name,o.schema_id,s.name  from sys.partitions p right join sys.objects o on  p.object_id= o.object_id   right join sys.schemas  s on  s.schema_id  =o.schema_id where s.name='$OWNER' and o.name='$TABLENAME') ops";
			       part_sql = part_sql.replace("$OWNER", sourceOwner);
			       part_sql = part_sql.replace("$TABLENAME", sourceTable);
			ResultSet rs = st.executeQuery(part_sql);
			if (null != rs && rs.next()) {
				int num = rs.getInt("NUM");
				if (num > 1) {
					flag = true;
				}
			}
			rs.close();
			st.close();
		} catch (SQLException e) {
			flag = false;
			e.printStackTrace();
		}
		return flag;
	}


	/**
	 * 通过表字节大小获取默认脱敏方式
	 * 
	 * @param m
	 * @return
	 */
	public String getDefaultMaskWayRW(long bytes) {
		long megabyte = bytes / 1024 / 1024;
		String mask_value = "";
		
		String SMALL_SIZE =ParamUtil.getParamValue(this.sourceDataBaseType.toUpperCase()+"_SMALL_SIZE");//SQLSERVER_SMALL_SIZE
		String BIG_SIZE = ParamUtil.getParamValue(this.sourceDataBaseType.toUpperCase()+"_MID_SIZE");//SQLSERVER_MID_SIZE
		String HUGE_SIZE = ParamUtil.getParamValue(this.sourceDataBaseType.toUpperCase()+"_LARGE_SIZE");//SQLSERVER_LARGE_SIZE
		
		
		if (megabyte < Long.parseLong(SMALL_SIZE)*1024) {
			mask_value = "1"; // 小表  <1  分页
		} else if (megabyte >= Long.parseLong(BIG_SIZE.split(",")[0].replace("[",""))*1024 && megabyte < Long.parseLong(BIG_SIZE.split(",")[1].replace(")", ""))*1024) {
			mask_value = "1"; // 大表  [1,10)  export_load
		} else if (megabyte >= Long.parseLong(HUGE_SIZE)*1024) {
			mask_value = "3";// 超级大表  >=10  export_load
		} 
		return mask_value;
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
