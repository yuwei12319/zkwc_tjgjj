package com.greenplum.pretreatment;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Date;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import org.apache.log4j.Logger;

import com.core.mask.TableTaskManager;
import com.core.mask.TaskManager;
import com.core.pool.ThreadPool;
import com.core.pretreatment.PreTableTaskManager;
import com.core.pretreatment.PreTaskHis;
import com.core.pretreatment.PreTaskManager;
import com.core.utils.DBUtils;
import com.core.utils.Helper;
import com.core.utils.StringUtils;
//import com.core.utils.UbLogUtils;
import com.greenplum.mask.dbtodb.PostgreSQLDatabase;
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
 * gp预处理线程
 * @author zhangxiaoshan
 *
 */
	public class GreenplumToGreenplumPretreat implements Runnable {
		Logger logger = Logger.getLogger(GreenplumToGreenplumPretreat.class);
		Task task = null; //任务
	ThreadPool pool = null;//线程池
	SourceTargetDef sourceDef = null;//源链接配置
	SourceTargetDef targetDef = null;//目标链接配置
	Users users = null;//操作用户
	String sourceDataBaseType;
	Helper helper = new Helper();
	TableTask tableTask = null;//表任务
	boolean flag = false;//是否表任务
	/**
	 * 添加无参构造函数
	 */
	public GreenplumToGreenplumPretreat(){
		
	}
	
	/**
	 * 表任务构造
	 * @param pool
	 * @param task
	 * @param sourceDef
	 * @param targetDef
	 * @param users
	 */
	public GreenplumToGreenplumPretreat(ThreadPool pool,Task task,SourceTargetDef sourceDef,SourceTargetDef targetDef,Users users,TableTask tableTask){
		this.pool = pool;
		this.task = task;
		this.sourceDef = sourceDef;
		this.targetDef = targetDef;
		this.users = users;
		this.tableTask = tableTask;
		this.flag = true;
	}
	
	/**
	 * 第一版使用的构造函数
	 * @param pool
	 * @param task
	 * @param sourceDef
	 * @param targetDef
	 * @param users
	 */
	public GreenplumToGreenplumPretreat(ThreadPool pool,Task task,SourceTargetDef sourceDef,SourceTargetDef targetDef,Users users){
		this.pool = pool;
		this.task = task;
		this.sourceDef = sourceDef;
		this.targetDef = targetDef;
		this.users = users;
	}
	/**
	 * 与gp获得连接
	 * @param sourceTargetId
	 * @return
	 */
	public Connection getGPConnection(SourceTargetDef sourceTargetDef) {
		Connection conn =null;
		//String hostname, String port, String databaseName, String user, String password
	
		PostgreSQLDatabase postgreSQLDatabase = new PostgreSQLDatabase(sourceTargetDef.getIpAddress(),sourceTargetDef.getPortNumber().toString(),sourceTargetDef.getDatabaseName(),sourceTargetDef.getDatabaseUser(),sourceTargetDef.getDatabasePassword());
		conn = postgreSQLDatabase.getConnection();
		return conn;
	}
	
	/**
	 * 该线程运行方法
	 */
	
	@SuppressWarnings("unchecked")
	public void run() {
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
			ImpTaskTablesMapper ittm = (ImpTaskTablesMapper) SpringUtil.getBean("impTaskTablesMapper");
			boolean flag_file = false;//导入文件判断
			int i=0;
			Connection sourceConn =null;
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
							!"N".equals(this.task.getAllTab())){//按导入信息扫描或按表扫描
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
					
					sourceConn = getGPConnection(sourceDef);
					
					String sourceDataBase = sourceDef.getDataBase();
					this.sourceDataBaseType = sourceDataBase;
					String sourceTabowner = ttr.getSourceTabowner();
					String targetTabowner = ttr.getTargetTabowner();
					logger.debug("sourceTabowner="+sourceTabowner);
					logger.debug("targetTabowner="+targetTabowner);
					
					//获取分析表SQL
					String sql = helper.getSqlByActivityKey(sourceDef.getDataBase().toUpperCase(),"GET_TABLES_ANALYZED");
					sql = sql.replace("$OWNER", sourceTabowner);
					
					//String tableSql = StringUtils.getSqlByList(tableList, 900,"relname");
					String tableSql = StringUtils.getSqlByList("UPPER(",")",tableList, 900,"relname");
					
					if(("2".equalsIgnoreCase(scanTask.getAttribute1()) ||
							"3".equalsIgnoreCase(scanTask.getAttribute1()))
							&& !"N".equals(this.task.getAllTab())){
						sql = sql +" AND (UPPER(relname)  "+tableSql +")";
					}else{
						if(flag_file){//导入文件
							sql = sql +" AND (UPPER(relname)  "+tableSql +")";  
						}else{
							// 是否抓全表
							if("N".equals(this.task.getAllTab())){
								sql = sql +" AND (UPPER(relname)  "+tableSql +")";  
							}
						}
					}
					
					logger.info("获取脱敏表数据信息sql==:"+sql);
					
					st_table = sourceConn.createStatement();
					rs_table = st_table.executeQuery(sql);
					while (rs_table.next()) {
						i++;
						TableTask table = new TableTask();
						String tableOwner = rs_table.getString("OWNER");
						String sourceTable = rs_table.getString("TABLE_NAME");
						Date last_analyzed = rs_table.getDate("LAST_ANALYZED");
						long num_rows = rs_table.getLong("NUM_ROWS");
						
						table.setTableId(UUIDUtil.getUUID());
						table.setTableName(sourceTable);// 表名
						table.setTableOwner(tableOwner);// 表OWNER
						table.setSourceCount(num_rows);// 行数
						table.setLastAnalyzed(last_analyzed);// 分析日期
						table.setTableNo((i) + "");
						table.setSubmitNumber(10000L);
						table.setSplitNumber(500000L);
						if (isPartition(sourceConn, tableOwner, sourceTable)) {
							//table.setMaskWay("6");//6管道
							//table.setMaskWay("7");//7落文件
							//table.setMaskWay("8");//8 gpfdist
							table.setPartitionTable("Y");//分区表Y是；N不是
						} else {
							//table.setMaskWay("6");//6 管道
							//table.setMaskWay("7");//7落文件
							//table.setMaskWay("8");//8 gpfdist
							table.setPartitionTable("N");
						}
						if("DB".equals(sourceDef.getMediaType())&&
								"DB".equals(targetDef.getMediaType())		
								) {
							if("0".equals(ParamUtil.getParamValue("GP_MASK_TYPE"))
									) {
								table.setMaskWay("7");//7落文件
							}else {
								table.setMaskWay("8");//8 gpfdist
							}	
							
						}else {
							table.setMaskWay("7");//8 gpfdist	
						}
						
						
						long bytes = getTableBytes(sourceConn,sourceTabowner,sourceTable,sourceDef.getDataBase(),table.getPartitionTable());
						table.setStoreSize(bytes);// 存储大小(字节)
						//closeConn(sourceConn);

						//是否按导数单列导数Y ，N
						if(null != this.task.getAttribute8() && this.task.getAttribute8().equals("Y")){
							GreenplumToGreenplumPretreatDsdThread thread = new GreenplumToGreenplumPretreatDsdThread(i,this.task,sourceTabowner,targetTabowner,this.sourceDef,this.targetDef,table,this.users,sourceDataBase,false);
							this.pool.addExecuteTask(thread);
						}else{
							GreenplumToGreenplumPretreatThread thread = new GreenplumToGreenplumPretreatThread(i,this.task,sourceTabowner,targetTabowner,this.sourceDef,this.targetDef,table,this.users,sourceDataBase,false);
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
					closeConn(sourceConn);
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
						//UbLogUtils.insertUbLog(users,String.format("Greenplum[%s],结果 预处理任务完成",task.getTaskName()));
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
		String targetTabowner = tableTask.getTargetTableOwner();
		
		Statement st_table = null;
		ResultSet rs_table = null;
		try{
			Connection sourceConn = getGPConnection(sourceDef);
			String sourceDataBase = sourceDef.getDataBase();
			this.sourceDataBaseType = sourceDataBase;
			logger.debug("sourceTabowner="+sourceTabowner);
			logger.debug("targetTabowner="+targetTabowner);
				
			//获取分析表SQL
			String sql = helper.getSqlByActivityKey(sourceDef.getDataBase().toUpperCase(),"GET_TABLES_ANALYZED");
			sql = sql.replace("$OWNER", sourceTabowner);
			// 表名
			sql = sql +" AND upper(relname) =upper('"+tableName+"')";  
			logger.info("获取脱敏表数据信息sql==:"+sql);
			
			st_table = sourceConn.createStatement();
			rs_table = st_table.executeQuery(sql);
			while (rs_table.next()) {
				TableTask table = new TableTask();
				String tableOwner = rs_table.getString("OWNER");
				String sourceTable = rs_table.getString("TABLE_NAME");
				Date last_analyzed = rs_table.getDate("LAST_ANALYZED");
				long num_rows = rs_table.getLong("NUM_ROWS");

				table.setTableId(tableTask.getTableId());
				
				table.setTableName(sourceTable);// 表名
				table.setTableOwner(tableOwner);// 表OWNER
				table.setSourceCount(num_rows);// 行数
				table.setLastAnalyzed(last_analyzed);// 分析日期
				table.setTableNo(tableTask.getTableNo());
				table.setTargetCount(0l);
				table.setRetmessage("");
				if (isPartition(sourceConn, tableOwner, sourceTable)) {
					//table.setMaskWay("6");//6管道
					table.setMaskWay("7");//7落文件
					//table.setMaskWay("8");//8 gpfdist
					table.setPartitionTable("Y");//分区表Y是；N不是
				} else {
					//table.setMaskWay("6");//6 管道
					table.setMaskWay("7");//7落文件
				//	table.setMaskWay("8");//8 gpfdist
					table.setPartitionTable("N");
				}
				
				long bytes = getTableBytes(sourceConn,sourceTabowner,sourceTable,sourceDef.getDataBase(),table.getPartitionTable());
				table.setStoreSize(bytes);// 存储大小(字节)

				//是否按导数单列导数Y ，N
				if(null != this.task.getAttribute8() && this.task.getAttribute8().equals("Y")){
					GreenplumToGreenplumPretreatDsdThread thread = new GreenplumToGreenplumPretreatDsdThread(1,this.task,sourceTabowner,targetTabowner,this.sourceDef,this.targetDef,table,this.users,sourceDataBase,flag);
					this.pool.addExecuteTask(thread);
				}else{
					GreenplumToGreenplumPretreatThread thread = new GreenplumToGreenplumPretreatThread(1,this.task,sourceTabowner,targetTabowner,this.sourceDef,this.targetDef,table,this.users,sourceDataBase,flag);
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
					//UbLogUtils.insertUbLog(users,String.format("Greenplum[%s],结果 预处理任务完成",task.getTaskName()));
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

	/**
	 * 得到表字节数
	 * 
	 * @param sourceConn
	 * @param tableOwner
	 * @param tableSql 
	 * @param sourceDataBaseType 
	 * @param sourceTable
	 * @return
	 * @throws SQLException 
	 */
	public Map<String,Long> getTableBytesMapByOwner(Connection sourceConn, String tableOwner, String sourceDataBaseType, String tableSql) throws SQLException {
		String sql_table_bytes = helper.getSqlByActivityKey(sourceDataBaseType,"GET_TABLE_BYTES_BY_OWNER");
		sql_table_bytes = sql_table_bytes.replace("$OWNER", tableOwner);

		logger.info("获取数据库表信息中,时间会比较长,请稍等...sql_table_bytes=:"+sql_table_bytes);
		return DBUtils.queryLongMap(sql_table_bytes, sourceConn);
	}
	
	/**
	 * 得到表字节数 单表查询  by zhangcy
	 * @param sourceConn
	 * @param tableOwner
	 * @param tableName 
	 * @param sourceDataBaseType 
	 * @return LONG
	 * @throws SQLException 
	 */
	public long getTableBytes(Connection sourceConn, String tableOwner,String tableName, String sourceDataBaseType,String isPartition) throws SQLException {
		long table_size =0;
		Statement st = sourceConn.createStatement();
		String sql_table_bytes = "";
		if("Y".equalsIgnoreCase(isPartition)){
			sql_table_bytes = helper.getSqlByActivityKey(sourceDataBaseType,"GET_TABLE_BYTES_PARTITION");
		}
		else{
			sql_table_bytes = helper.getSqlByActivityKey(sourceDataBaseType,"GET_TABLE_BYTES_NO_PARTITION");
		}
		
		sql_table_bytes = sql_table_bytes.replace("$SCHEMA", tableOwner);
		sql_table_bytes = sql_table_bytes.replace("$TABLENAME", tableName);
		ResultSet rs = st.executeQuery(sql_table_bytes);
		logger.info("获取数据库表信息中,请稍等...sql_table_bytes=:"+sql_table_bytes);
		while (null != rs && rs.next()) {
			table_size = table_size + rs.getLong("pg_size");
		}
		return table_size;
	}

	/**
	 * 判断是否分区表
	 * 
	 * @param sourceConn
	 * @param sourceOwner
	 * @param sourceTable
	 * @return
	 */
	public boolean isPartition(Connection sourceConn, String sourceOwner,
			String sourceTable) {
		boolean flag = false;
		try {
			Statement st = sourceConn.createStatement();
			// String part_sql = "select count(*) num from all_tab_partitions
			// where table_owner='"+ sourceOwner + "' and table_name='" +
			// sourceTable + "'";
			// String part_sql = "select count(*) num from all_tab_partitions
			// where table_owner='\"$OWNER\"' and table_name='\"$TABLENAME\"'";
			
			String part_sql = helper.getSqlByActivityKey(this.sourceDataBaseType.toUpperCase(),"CHK_PARTITION_TABLE");
			       part_sql = part_sql.replace("$OWNER", sourceOwner);
			       part_sql = part_sql.replace("$TABLENAME", sourceTable);
			ResultSet rs = st.executeQuery(part_sql);
			if (null != rs && rs.next()) {
				int num = rs.getInt("NUM");
				if (num > 0) {
					flag = true;
				}
			}
			rs.close();
			st.close();
		} catch (Exception e) {
			flag = false;
			e.printStackTrace();
			logger.error("判断是否分区异常");
			return flag;
		}
		return flag;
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
	/***
	 * 关闭数据库连接
	 * @param sourceConn
	 */
	private  void closeConn(Connection sourceConn){
		if(null!=sourceConn){
			try {
				sourceConn.close();
			} catch (SQLException e) {
				logger.info("预处理，关闭数据库异常!");
				e.printStackTrace();
			}
		}
	}
}
