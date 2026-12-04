package com.oceanbasemysql.pretreatment;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Date;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.tidb.pretreatment.TiDBPretreatThread;
import org.apache.log4j.Logger;

import com.core.mask.TableTaskManager;
import com.core.mask.TaskManager;
import com.core.pool.ThreadPool;
import com.core.pretreatment.PreTableTaskManager;
import com.core.pretreatment.PreTaskHis;
import com.core.pretreatment.PreTaskManager;
import com.core.utils.ConnectionBroker;
import com.core.utils.DBUtils;
import com.core.utils.FileUtils;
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

/**
 * TiDB 预处理线程根据配置脱敏任务的数据库用户数启动
 * 线程，每个用户一个线程
 * 1.删除历史预处理的结果 ，
 *    删除tableTask 系统表的数据
 *    删除columnTask  系统表的数据
 *    
 * 2.更显页面显示的开始结束时间，状态
 * 3.启动线程    ,加入线程池
 * 4.检测线程是否执行结束，销毁线程池，更显状态
 * @author zhangxiaoshan
 *
 */
public class OBMysqlPretreat implements Runnable{
	
	Logger logger = Logger.getLogger(OBMysqlPretreat.class);
	ThreadPool pool;
	Task task;
	SourceTargetDef sourceDef;
	SourceTargetDef targetDef;
	Users users;
	String sourceDataBaseType;
	Helper helper = new Helper();
	TableTask tableTask = null;//表任务
	boolean flag = false;//是否表任务
	/**
	 * 无参构造函数
	 */
	public OBMysqlPretreat(){
		
	}
	/**
	 * 第一版用的构造函数
	 * @param pool
	 * @param task
	 * @param sourceDef
	 * @param targetDef
	 * @param users
	 */
	public OBMysqlPretreat(ThreadPool pool, Task task, SourceTargetDef sourceDef, SourceTargetDef targetDef, Users users){
		this.pool = pool;
		this.task = task;
		this.sourceDef = sourceDef;
		this.targetDef = targetDef;
		this.users = users;
	}
	
	/**
	 * 表任务构造
	 */
	public OBMysqlPretreat(ThreadPool pool, Task task, SourceTargetDef sourceDef, SourceTargetDef targetDef, Users users, TableTask tableTask){
		this.pool = pool;
		this.task = task;
		this.sourceDef = sourceDef;
		this.targetDef = targetDef;
		this.users = users;
		this.tableTask = tableTask;
		this.flag = true;
	}
	
	/**
	 * 与OBMYSQL建立连接
	 * 返回Connection
	 * @param sourceTargetId
	 * @return conn
	 */
	public Connection getDbConnection(String sourceTargetId){
		Connection conn = null;
		ConnectionBroker connB = new ConnectionBroker();
		try {
			conn = connB.makeOBMysqlConnection(sourceTargetId);
		} catch (Exception e) {
			e.printStackTrace();
		}
		return conn;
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
			if(null!=this.task&&null!=this.sourceDef){
				taskId= this.task.getId();
				sourceTargetId = this.sourceDef.getSourceTargetId();
				if(null!= taskId&&!"".equals(taskId)&&null!= sourceTargetId&&!"".equals(sourceTargetId)){
					deleteHistoryRecords(taskId);
					updateStatus(taskId);
					PreTaskHis.insertPreHis(this.task);//插入操作历史记录
					
					//任务的开始时间结束时间置空
					TaskManager.updateNullTaskEndDate(this.task.getId());
					TaskManager.updateNullTaskStartDate(this.task.getId());
					
					TaskManager.updateTaskStartDate(this.task.getId(), new Date());
					List<TaskTabownerRelation> list = getTaskSourceAndTargetRelation(taskId);
					
					//获取所有表
					ScanResultsMapper srm = (ScanResultsMapper) SpringUtil.getBean("scanResultsMapper");
					ScanTaskMapper stm = (ScanTaskMapper) SpringUtil.getBean("scanTaskMapper");
					//记录预处理表线程执行的状态
					Map<String,String> registerThreadStatusMap = new LinkedHashMap<String,String>();
					ImpTaskTablesMapper ittm = (ImpTaskTablesMapper) SpringUtil.getBean("impTaskTablesMapper");
					boolean flag_file = false;//导入文件判断
					int i=0;
					for(Iterator<TaskTabownerRelation> it = list.iterator();it.hasNext();){
						Statement st_table = null;
						ResultSet rs_table = null;
						TaskTabownerRelation ttr = (TaskTabownerRelation) it.next();
						try{
							ScanTask scanTask = stm.selectByPrimaryKey(task.getScanTaskId());
							List<?> tableList = null;
							List<String> tableFileList = null;
							if(("2".equalsIgnoreCase(scanTask.getAttribute1())||
									"3".equalsIgnoreCase(scanTask.getAttribute1())) &&
									!"N".equals(this.task.getAllTab())){//按导入信息扫描
								ScanTaskTablesMapper sttm = (ScanTaskTablesMapper) SpringUtil.getBean("scanTaskTablesMapper");
								//北京银行不区分大小20211111
								//tableList = sttm.queryTables(this.task.getScanTaskId(),ttr.getSourceTabowner());
								
								tableList = sttm.queryUpperTables(this.task.getScanTaskId(),ttr.getSourceTabowner());
							}else{
								//北京银行不区分大小20211111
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
							//String tableSql = StringUtils.getSqlByList(tableList, 900,"t.tabname");
							String tableSql = StringUtils.getSqlByList("UPPER(",")",tableList, 900,"t.tabname");
							
							String sourceDataBase = sourceDef.getDataBase();
							this.sourceDataBaseType = sourceDataBase;
							String sourceTabowner = ttr.getSourceTabowner();
							String targetTabowner = ttr.getTargetTabowner();
							logger.debug("sourceTabowner="+sourceTabowner);
							logger.debug("targetTabowner="+targetTabowner);
							
							//获取分析表SQL
							String sql = helper.getSqlByActivityKey(sourceDef.getDataBase().toUpperCase(),"GET_TABLES_ANALYZED");
							sql = sql.replace("$OWNER", sourceTabowner);
						    sql = sql.replace("$DATABASE", this.sourceDef.getDatabaseName());
						    if(("2".equalsIgnoreCase(scanTask.getAttribute1())||
									"3".equalsIgnoreCase(scanTask.getAttribute1())) &&
									!"N".equals(this.task.getAllTab())){
						    	sql = sql +" AND (UPPER(TABLE_NAME) " +tableSql+")"; 
						    }else{
						    	if(flag_file){//导入文件
									sql = sql +" AND (UPPER(TABLE_NAME)  "+tableSql +")";  
								}else{
									// 是否抓全表
									if("N".equals(this.task.getAllTab())){
										sql = sql +" AND (UPPER(TABLE_NAME) " +tableSql+")"; 
									}
								}
						    }
							
							logger.info("获取脱敏表数据信息sql==:"+sql);
							
							st_table = sourceConn.createStatement();
							rs_table = st_table.executeQuery(sql);
							
							Map<String,Long> tableBytesMap =getTableBytesMapByOwner(sourceConn,sourceTabowner,sourceDef.getDataBase(),tableSql);
							
							while (rs_table.next()) {
								i++;
								TableTask table = new TableTask();
								String tableOwner = rs_table.getString("OWNER");
								String sourceTable = rs_table.getString("TABLE_NAME");
								Date last_analyzed = rs_table.getDate("LAST_ANALYZED");
								long num_rows = rs_table.getLong("NUM_ROWS");
								
								long bytes = (null==tableBytesMap.get(tableOwner+"^"+sourceTable)?0:tableBytesMap.get(tableOwner+"^"+sourceTable));
								
								table.setTableId(UUIDUtil.getUUID());
								table.setStoreSize(bytes);// 存储大小(字节)
								table.setTableName(sourceTable);// 表名
								table.setTableOwner(tableOwner);// 表OWNER
								table.setSourceCount(num_rows);// 行数
								table.setLastAnalyzed(last_analyzed);// 分析日期
								table.setTableNo((i) + "");
								
								if (isPartition(sourceConn, tableOwner, sourceTable)) {
									table.setMaskWay("1");//2=分区  暂时按照分页处理
									table.setPartitionTable("Y");//分区表Y是；N不是
								} else {
									table.setMaskWay(getDefaultMaskWayRW(bytes));
									table.setPartitionTable("N");
								}
								//是否按导数单列导数Y ，N
								if(null != this.task.getAttribute8() && this.task.getAttribute8().equals("Y")){
									OBMysqlPretreatDsdThread thread = new OBMysqlPretreatDsdThread(i,this.task,sourceTabowner,targetTabowner,this.sourceDef,this.targetDef,table,this.users,registerThreadStatusMap,sourceDataBase,false);
									this.pool.addExecuteTask(thread);
								}else{
									OBMysqlPretreatThread thread = new OBMysqlPretreatThread(i,this.task,sourceTabowner,targetTabowner,this.sourceDef,this.targetDef,table,this.users,registerThreadStatusMap,sourceDataBase,false);
									this.pool.addExecuteTask(thread);
								}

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
								if(registerThreadStatusMap.containsValue("failed")){
									TaskManager.updateTaskStatus(this.task.getId(),10);//10=预处理完成有失败
								}else{
									TaskManager.updateTaskStatus(this.task.getId(),2);//2=预处理完成
								}
								logger.info("<"+this.task.getTaskName()+">预处理任务完成");
								UbLogUtils.insertUbLog(users,String.format("TiDB[%s],结果 预处理任务完成",task.getTaskName()));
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
	 * 表任务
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
			String sql = helper.getSqlByActivityKey(sourceDef.getDataBase().toUpperCase(),"GET_TABLES_ANALYZED");
			sql = sql.replace("$OWNER", sourceTabowner);
			// 表名
			sql = sql +" AND TABLE_NAME ='"+tableName+"'";  
			logger.info("获取脱敏表数据信息sql==:"+sql);
			
			st_table = sourceConn.createStatement();
			rs_table = st_table.executeQuery(sql);
			
			Map<String,Long> tableBytesMap =getTableBytesMapByOwner(sourceConn,sourceTabowner,sourceDef.getDataBase(),"='"+tableName+"'");
			
			while (rs_table.next()) {
				TableTask table = new TableTask();
				String tableOwner = rs_table.getString("OWNER");
				String sourceTable = rs_table.getString("TABLE_NAME");
				Date last_analyzed = rs_table.getDate("LAST_ANALYZED");
				long num_rows = rs_table.getLong("NUM_ROWS");
				
				long bytes = (null==tableBytesMap.get(tableOwner+"^"+sourceTable)?0:tableBytesMap.get(tableOwner+"^"+sourceTable));
				table.setTableId(tableTask.getTableId());
				table.setStoreSize(bytes);// 存储大小(字节)
				table.setTableName(sourceTable);// 表名
				table.setTableOwner(tableOwner);// 表OWNER
				table.setSourceCount(num_rows);// 行数
				table.setLastAnalyzed(last_analyzed);// 分析日期
				table.setTableNo(tableTask.getTableNo());
				table.setTargetCount(0l);
				table.setRetmessage("");
				if (isPartition(sourceConn, tableOwner, sourceTable)) {
					table.setMaskWay("1");//2=分区
					table.setPartitionTable("Y");//分区表Y是；N不是
				} else {
					table.setMaskWay(getDefaultMaskWayRW(bytes));
					table.setPartitionTable("N");
				}

				//是否按导数单列导数Y ，N
				if(null != this.task.getAttribute8() && this.task.getAttribute8().equals("Y")){
					OBMysqlPretreatDsdThread thread = new OBMysqlPretreatDsdThread(1,this.task,sourceTabowner,targetTabowner,this.sourceDef,this.targetDef,table,this.users,registerThreadStatusMap,sourceDataBase,this.flag);
					this.pool.addExecuteTask(thread);
				}else{
					OBMysqlPretreatThread thread = new OBMysqlPretreatThread(1,this.task,sourceTabowner,targetTabowner,this.sourceDef,this.targetDef,table,this.users,registerThreadStatusMap,sourceDataBase,this.flag);
					this.pool.addExecuteTask(thread);
				}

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
					UbLogUtils.insertUbLog(users,String.format("TiDB[%s],结果 预处理任务完成",task.getTaskName()));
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
	 * 通过表字节大小获取默认脱敏方式
	 * 
	 * @param m
	 * @return
	 */
	public String getDefaultMaskWayRW(long bytes) {
		long megabyte = bytes / 1024 / 1024;
		String mask_value = "";
		
		String SMALL_SIZE =ParamUtil.getParamValue(this.sourceDataBaseType.toUpperCase()+"_SMALL_SIZE"); //TiDB_SMALL_SIZE
		String BIG_SIZE = ParamUtil.getParamValue(this.sourceDataBaseType.toUpperCase()+"_MID_SIZE");//TiDB_MID_SIZE
		String HUGE_SIZE = ParamUtil.getParamValue(this.sourceDataBaseType.toUpperCase()+"_LARGE_SIZE");//TiDB_LARGE_SIZE
		
		String TiDB_path = ParamUtil.getParamValue("TiDB_PATH");
		
		if (megabyte < Long.parseLong(SMALL_SIZE)*1024) {
			mask_value = "1"; // 小表  <1  分页
		} else if (megabyte >= Long.parseLong(BIG_SIZE.split(",")[0].replace("[",""))*1024 && megabyte < Long.parseLong(BIG_SIZE.split(",")[1].replace(")", ""))*1024) {
			//mask_value = "1"; // 大表  [1,10)  export_load
			if(FileUtils.isDirectory(TiDB_path)){
				mask_value = "11";
			}else{
				mask_value = "1";
			}
		} else if (megabyte >= Long.parseLong(HUGE_SIZE)*1024) {
			//mask_value = "3";// 超级大表  >=10  export_load
			if(FileUtils.isDirectory(TiDB_path)){
				mask_value = "11";
			}else{
				mask_value = "1";
			}
		} 
		return mask_value;
	}

	/**
	 * 根据 逻辑用户和表名称 查询TiDB系统表
	 * 判断表是否为分区表
	 * @param sourceConn
	 * @param sourceOwner
	 * @param sourceTable
	 * @return
	 */
	public boolean isPartition(Connection sourceConn, String sourceOwner,String sourceTable){
		boolean flag = false;
		try {
			Statement st = sourceConn.createStatement();
			String isPartitionSql = helper.getSqlByActivityKey(this.sourceDataBaseType, "CHK_PARTITION_TABLE");
			//String isPartitionSql =" select count(*) num from INFORMATION_SCHEMA.PARTITIONS where TABLE_SCHEMA='$OWNER' and TABLE_NAME ='$TABLENAME' ";

			isPartitionSql = isPartitionSql.replace("$OWNER", sourceOwner).replace("$TABLENAME", sourceTable);
			// 结果集中大于1 则 说明该表为分区表
			ResultSet rs = st.executeQuery(isPartitionSql);
			if(null!=rs&&rs.next()){
				int partitionAmount = rs.getInt(1);
				if(partitionAmount>1){
					flag = true;
				}
			}
		} catch (SQLException e) {
			e.printStackTrace();
		}
		return flag;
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
	public Map<String,Long> getTableBytesMapByOwner(Connection sourceConn, String tableOwner,String sourceDataBase,String tableSql) throws SQLException {
		String sql_table_bytes = helper.getSqlByActivityKey(sourceDataBase,"GET_TABLE_BYTES_BY_OWNER");
		sql_table_bytes = sql_table_bytes.replace("$OWNER", tableOwner);
	    sql_table_bytes = sql_table_bytes +" AND ( TABLE_NAME " +tableSql+")";  
		logger.info("获取数据库表信息中,时间会比较长,请稍等...sql_table_bytes=:"+sql_table_bytes);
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
