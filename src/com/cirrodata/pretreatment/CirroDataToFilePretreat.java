package com.cirrodata.pretreatment;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Date;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import org.apache.log4j.Logger;
import com.cirrodata.utils.CirroDataBroker;
import com.core.mask.TableTaskManager;
import com.core.mask.TaskManager;
import com.core.pool.ThreadPool;
import com.core.pretreatment.DbToFilePretreat;
import com.core.pretreatment.PreTableTaskManager;
import com.core.pretreatment.PreTaskHis;
import com.core.pretreatment.PreTaskManager;
import com.core.utils.Helper;
import com.core.utils.StringUtils;
import com.core.utils.UbLogUtils;
import com.core.utils.StringEncrypter.EncryptionException;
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
import com.zhhr.util.SpringUtil;
import com.zhhr.util.UUIDUtil;

/**
 * cirrodata
 * 预处理 
 * @author yuw
 */
public class CirroDataToFilePretreat extends DbToFilePretreat {
	
	Logger logger = Logger.getLogger(CirroDataToFilePretreat.class);
	Task task = null; //任务
	ThreadPool pool = null;//线程池
	SourceTargetDef sourceDef = null;//源链接配置
	SourceTargetDef targetDef = null;
	Users users = null;//操作用户
	Helper helper = new Helper();
	TableTask tableTask = null;//表任务
	boolean flag = false;//是否表任务
	
	public CirroDataToFilePretreat(){
		
	}
	
	/**
	 * 第一版使用的构造函数
	 * @param task
	 * @param pool
	 * @param sourceDef
	 * @param users
	 */
	public CirroDataToFilePretreat(ThreadPool pool,Task task,SourceTargetDef sourceDef,SourceTargetDef targetDef,Users users){
		this.task = task; 
		this.pool = pool;
		this.sourceDef = sourceDef;
		this.users = users;
		this.targetDef = targetDef;
	}
	

	/**
	 * 表任务构造
	 * @param task
	 * @param pool
	 * @param sourceDef
	 * @param users
	 */
	public CirroDataToFilePretreat(ThreadPool pool,Task task,SourceTargetDef sourceDef,SourceTargetDef targetDef,Users users,TableTask tableTask){
		this.task = task; 
		this.pool = pool;
		this.sourceDef = sourceDef;
		this.users = users;
		this.targetDef = targetDef;
		this.tableTask = tableTask;
		this.flag = true;
	}
	
	
	/**
	 * 与oracle建立连接
	 * 返回Connection 类型实例
	 */
	public Connection getDbConnection(String sourceTargetId) {
		Connection conn = null;
		if(null == sourceTargetId || "".equals(sourceTargetId)){
			logger.info("源Id不存在");
			return null;
		}else{
			CirroDataBroker cirroDataBroker =  new CirroDataBroker(); 
			try {

				conn = cirroDataBroker.getConnectionBySourceTargetId(sourceTargetId);
			} catch (ClassNotFoundException e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
				return null;
			} catch (EncryptionException e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
				return null;
			} catch (SQLException e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
				return null;
			}
			return conn;
		}
	}

	/**
	 * 获得一个线程解决的记录数
	 */
	public int getThreadRowNum() {
		logger.info("获得线程写入文件记录数");
		return 100000;
	}
	
	/**
	 * 清除之前的预处理
	 * 根据task 的id 删除掉二元库中
	 * hd_table_task和hd_table_columns_task
	 * @param taskId
	 * @return
	 */
	public boolean delHistoryPre(String taskId){
		TableTaskMapper ttm = (TableTaskMapper)SpringUtil.getBean("tableTaskMapper");
		TableColumnsTaskMapper tctm = (TableColumnsTaskMapper)SpringUtil.getBean("tableColumnsTaskMapper");
		List<TableTask>  list = ttm.getTableTaskByTaskId(taskId);
		for(Iterator<TableTask> it= list.iterator();it.hasNext();){
			TableTask table = (TableTask) it.next();
			tctm.deleteByTableId(table.getTableId());
		    ttm.deleteByPrimaryKey(table.getTableId());
		}
		return true;
		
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
	
	public void run(){
		logger.info("预处理开始");
		if(flag){
			this.tablePreRun();
		}else{
			String taskId = null;
			String sourceTargetId = null;
			if(null!=this.task&&null!=this.sourceDef){
				taskId= this.task.getId();
				sourceTargetId = this.sourceDef.getSourceTargetId();
				if(null!= taskId&&!"".equals(taskId)&&null!= sourceTargetId&&!"".equals(sourceTargetId)){
					delHistoryPre(taskId);
					updateStatus(taskId);
					//任务的开始时间结束时间置空
					TaskManager.updateNullTaskEndDate(this.task.getId());
					TaskManager.updateNullTaskStartDate(this.task.getId());
					
					TaskManager.updateTaskStartDate(this.task.getId(), new Date());
					PreTaskHis.insertPreHis(this.task);//插入操作历史记录
					List<TaskTabownerRelation> list = getOwnerList(taskId);
					//获取所有表
					ScanResultsMapper srm = (ScanResultsMapper) SpringUtil.getBean("scanResultsMapper");
					ScanTaskMapper stm = (ScanTaskMapper) SpringUtil.getBean("scanTaskMapper");
					int i=0;
					ImpTaskTablesMapper ittm = (ImpTaskTablesMapper) SpringUtil.getBean("impTaskTablesMapper");
					boolean flag_file = false;//导入文件判断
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
								//北京银行不区分大小20211111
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
							
							if(null == sourceConn){
								TaskManager.updateTaskMessage(this.task.getId(),"数据库连接为空！",10);
								//TaskManager.updateTaskStatus(this.task.getId(),10);//10=预处理失败
								return;
							}
							
							String sourceDataBase = sourceDef.getDataBase();
							String sourceTabowner = ttr.getSourceTabowner();
							String targetTabowner = ttr.getTargetTabowner();
							logger.debug("sourceTabowner="+sourceTabowner);
							logger.debug("targetTabowner="+targetTabowner);
							
							//获取分析表SQL
							String sql = helper.getSqlByActivityKey(sourceDef.getDataBase().toUpperCase(),"GET_TABLES_ANALYZED");
							sql = sql.replace("$OWNER", sourceTabowner);
							
							String tableSql = StringUtils.getSqlByList("UPPER(",")",tableList, 900,"table_name");
							if(("2".equalsIgnoreCase(scanTask.getAttribute1())||
									"3".equalsIgnoreCase(scanTask.getAttribute1())) &&
									!"N".equals(this.task.getAllTab())){
								//sql = sql +" AND (table_name" +tableSql+")" ; 
								sql = sql +" AND (UPPER(table_name) " +tableSql+")" ;
							}else{
								if(flag_file){//导入文件
									sql = sql +" AND (UPPER(table_name) "+tableSql +")";  
								}else{
									// 是否抓全表
									if("N".equals(this.task.getAllTab())){
										sql = sql +" AND (UPPER(table_name) " +tableSql+")" ; 
									}
								}
							}
							logger.info("获取脱敏表数据信息sql==:"+sql);
							tableSql = StringUtils.getSqlByList("UPPER(",")",tableList, 900,"segment_name");
							Map<String,Long> tableBytesMap = null;
							try {
								tableBytesMap = getTableBytesMapByOwner(sourceConn,sourceTabowner,sourceDataBase,tableSql);
							} catch (Exception e) {
								logger.error("获取表大小失败"+e.getMessage());
							}
							
							st_table = sourceConn.createStatement();
							rs_table = st_table.executeQuery(sql);
							while (rs_table.next()) {
								i++;
								TableTask table = new TableTask();
								String tableOwner = rs_table.getString("OWNER");
								String sourceTable = rs_table.getString("TABLE_NAME");
							//	Date last_analyzed = rs_table.getDate("LAST_ANALYZED");
								long num_rows = rs_table.getLong("NUM_ROWS");
								long bytes = 0;
								if(null!=tableBytesMap){
									bytes = (null==tableBytesMap.get(tableOwner+"^"+sourceTable)?0:tableBytesMap.get(tableOwner+"^"+sourceTable));
								}
								table.setTableId(UUIDUtil.getUUID());
								table.setStoreSize(bytes);// 存储大小(字节)
								table.setTableName(sourceTable);// 表名
								table.setTableOwner(tableOwner);// 表OWNER
								table.setSourceCount(num_rows);// 行数
								table.setLastAnalyzed(null);// 分析日期

								//是否按导数单列导数Y ，N
								if(null != this.task.getAttribute8() && this.task.getAttribute8().equals("Y")){
									CirroDataToFileDsdPreThread thread = new CirroDataToFileDsdPreThread(i,this.task,sourceTabowner,targetTabowner,this.sourceDef,this.targetDef,table,this.users,false);
									this.pool.addExecuteTask(thread);
								}else{
									CirroDataToFilePreThread thread = new CirroDataToFilePreThread(i,this.task,sourceTabowner,targetTabowner,this.sourceDef,this.targetDef,table,this.users,false);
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
								TaskManager.updateTaskStatus(this.task.getId(),2);//2=预处理完成
								TaskManager.updateTaskEndDate(this.task.getId(), new Date());
								logger.info("<"+this.task.getTaskName()+">预处理任务完成");
								UbLogUtils.insertUbLog(users,String.format("OracleToFile[%s],结果 预处理任务完成",task.getTaskName()));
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
				}else{
					logger.info("taskid 为空或者 源id 为空");
					//跳出线程不在继续执行
				}
			}else{
				logger.info("task 为空");
				//跳出线程不在继续执行
				
			}
			logger.info("预处理结束");
		}
		// 注册监听器用于页面异步刷新
		asynRefreshPage();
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
	public Map<String,Long> getTableBytesMapByOwner(Connection sourceConn, String tableOwner,String databaseType,String tableSql) throws SQLException {
	
			String sql_table_bytes = helper.getSqlByActivityKey(databaseType.toUpperCase(),"GET_TABLE_BYTES_BY_OWNER");
			sql_table_bytes = sql_table_bytes.replace("$OWNER", tableOwner);
			sql_table_bytes = sql_table_bytes +" AND ( segment_name  " +tableSql+")"; 
			
			sql_table_bytes = sql_table_bytes + " group by owner||'^'||segment_name";
			logger.info("获取数据库表信息中,时间会比较长,请稍等...sql_table_bytes=:"+sql_table_bytes);
		//	return DBUtils.queryLongMap(sql_table_bytes, sourceConn);
			return null;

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
			Connection sourceConn = getDbConnection(sourceDef.getSourceTargetId());
			String sourceDataBase = sourceDef.getDataBase();
			//this.sourceDataBaseType = sourceDataBase;
			logger.debug("sourceTabowner="+sourceTabowner);
			logger.debug("targetTabowner="+targetTabowner);
				
			//获取分析表SQL
			String sql = helper.getSqlByActivityKey(sourceDef.getDataBase().toUpperCase(),"GET_TABLES_ANALYZED");
			sql = sql.replace("$OWNER", sourceTabowner);
			// 表名
			sql = sql +" AND upper(TABLE_NAME) =upper('"+tableName+"')";  
			logger.info("获取脱敏表数据信息sql==:"+sql);
			
			st_table = sourceConn.createStatement();
			rs_table = st_table.executeQuery(sql);
			while (rs_table.next()) {
				TableTask table = new TableTask();
				String tableOwner = rs_table.getString("OWNER");
				String sourceTable = rs_table.getString("TABLE_NAME");
			//	Date last_analyzed = rs_table.getDate("LAST_ANALYZED");
				long num_rows = rs_table.getLong("NUM_ROWS");
				Map<String,Long> tableBytesMap = null ;
				try {
					tableBytesMap =	getTableBytesMapByOwner(sourceConn,sourceTabowner,sourceDef.getDataBase());
				} catch (Exception e) {
					logger.error("获取表大小错误"+e.getMessage());
				}
				long bytes = 0;
				if(null!=tableBytesMap){
					bytes = (null==tableBytesMap.get(tableOwner+"^"+sourceTable)?0:tableBytesMap.get(tableOwner+"^"+sourceTable));
				}
				table.setTableId(tableTask.getTableId());
				table.setStoreSize(bytes);// 存储大小(字节)
				table.setTableName(sourceTable);// 表名
				table.setTableOwner(tableOwner);// 表OWNER
				table.setSourceCount(num_rows);// 行数
				table.setLastAnalyzed(null);// 分析日期
				table.setTableNo(tableTask.getTableNo());
				table.setTargetCount(0l);
				table.setRetmessage("");
				//是否按导数单列导数Y ，N
				if(null != this.task.getAttribute8() && this.task.getAttribute8().equals("Y")){
					CirroDataToFileDsdPreThread thread = new CirroDataToFileDsdPreThread(1,this.task,sourceTabowner,targetTabowner,this.sourceDef,this.targetDef,table,this.users,this.flag);
					this.pool.addExecuteTask(thread);
				}else{
					CirroDataToFilePreThread thread = new CirroDataToFilePreThread(1,this.task,sourceTabowner,targetTabowner,this.sourceDef,this.targetDef,table,this.users,this.flag);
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
					UbLogUtils.insertUbLog(users,String.format("OracleToFile[%s],结果 预处理任务完成",task.getTaskName()));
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
		sql_table_bytes = sql_table_bytes + " group by owner||'^'||segment_name";

		logger.info("获取数据库表信息中,时间会比较长,请稍等...sql_table_bytes=:"
				+ sql_table_bytes);
		//return DBUtils.queryLongMap(sql_table_bytes, sourceConn);
		return null;
	}
}