package com.db2.pretreatment;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Date;
import java.util.HashMap;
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
import com.core.utils.DBUtils;
import com.core.utils.Helper;
import com.core.utils.StringUtils;
import com.core.utils.UbLogUtils;
import com.db2.utils.Db2Helper;
import com.zhhr.dao.BaseInfoMapper;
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

public class Db2ToFilePretreat extends Thread {
	
	Logger logger = Logger.getLogger(Db2ToFilePretreat.class);
	Task task = null; //任务
	ThreadPool pool = null;//线程池
	SourceTargetDef sourceDef = null;//源链接配置
	SourceTargetDef targetDef = null;//目标链接配置
	Users users = null;//操作用户
	Helper helper = new Helper();
	private boolean flag = false;
	TableTask tableTask = null;//表任务
	//获取MS脱敏方式参数
	private static String dealModel = ParamUtil.paramMap.get("SYSTEM_DEAL_MODEL");//脱敏模式--预处理
	private static String msTabbytesDb2 = ParamUtil.paramMap.get("MS_TABBYTES_DB2");//脱敏模式--预处理
	
	public Db2ToFilePretreat(ThreadPool pool,Task task,SourceTargetDef sourceDef,SourceTargetDef targetDef,Users users){
		this.pool = pool;
		this.task = task;
		this.sourceDef = sourceDef;
		this.targetDef = targetDef;
		this.users = users;
	}
	
	//表任务预处理
	public Db2ToFilePretreat(ThreadPool pool,Task task,SourceTargetDef sourceDef,SourceTargetDef targetDef,Users users,TableTask tableTask){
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
			conn = cb.makeDB2Connection(sourceTargetId);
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
		logger.info(this.task.getTaskName()+"预处理,已启动,请稍等...");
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
			//记录预处理表线程执行的状态
			Map<String,String> registerThreadStatusMap = new LinkedHashMap<String,String>();
			ScanResultsMapper srm = (ScanResultsMapper) SpringUtil.getBean("scanResultsMapper");
			ScanTaskMapper stm = (ScanTaskMapper) SpringUtil.getBean("scanTaskMapper");
			ImpTaskTablesMapper ittm = (ImpTaskTablesMapper) SpringUtil.getBean("impTaskTablesMapper");
			//获取所有导入表
			BaseInfoMapper bim = (BaseInfoMapper) SpringUtil.getBean("baseInfoMapper");
			boolean flag_file = false;//导入文件判断
			int i=0;
			for(Iterator it = list.iterator();it.hasNext();){
				i++;
				Statement st_table = null;
				ResultSet rs_table = null;
				TaskTabownerRelation ttr = (TaskTabownerRelation) it.next();
				try{
					ScanTask scanTask = stm.selectByPrimaryKey(task.getScanTaskId());
					List<?> tableList = null;
					List<String> tableFileList = null;
					if("MSMODEL".equals(dealModel)){
						//获取所有导入表configId为0的表名
						tableList = bim.getApplyTableNameByNoAndSource0( this.task.getTaskName(), ttr.getSourceTabowner());
					}else{
						tableList = srm.getAllTableNamesByScanTaskIdAndTableOwner(this.task.getScanTaskId(),ttr.getSourceTabowner());// '状态：3敏感；4误扫；  暂时不使用:1初始；2已配置脱敏；',
						if(("2".equalsIgnoreCase(scanTask.getAttribute1())||
								"3".equalsIgnoreCase(scanTask.getAttribute1())) &&
								!"N".equals(this.task.getAllTab())){//按导入信息扫描和按表扫描
							ScanTaskTablesMapper sttm = (ScanTaskTablesMapper) SpringUtil.getBean("scanTaskTablesMapper");
							tableList = sttm.queryTables(this.task.getScanTaskId(),ttr.getSourceTabowner());
						}else{
							tableFileList = ittm.selectByTaskIdAndOwner(this.task.getId(),ttr.getSourceTabowner());
							tableList = srm.getAllTableNamesByScanTaskIdAndTableOwner(this.task.getScanTaskId(),ttr.getSourceTabowner());// '状态：3敏感；4误扫；  暂时不使用:1初始；2已配置脱敏；',
							if(null != tableFileList && tableFileList.size() !=0){//导入文件
								flag_file = true;
								if("N".equals(this.task.getAllTab())){
									tableList.retainAll(tableFileList);
								}else{
									tableList = tableFileList;
								}
							}
						}
					}
					
					Connection sourceConn = getDbConnection(sourceDef.getSourceTargetId());
					
					String sourceDataBase = sourceDef.getDataBase();
					String sourceTabowner = ttr.getSourceTabowner();
					String targetTabowner = ttr.getTargetTabowner();
					logger.debug("sourceTabowner="+sourceTabowner);
					logger.debug("targetTabowner="+targetTabowner);
					
					//获取分析表SQL
					String sql = helper.getSqlByActivityKey(sourceDef.getDataBase().toUpperCase(),"GET_TABLES_ANALYZED");
					sql = sql.replace("$OWNER", sourceTabowner);
					
					String tableSql = StringUtils.getSqlByList(tableList, 900,"TABNAME");
					if(("2".equalsIgnoreCase(scanTask.getAttribute1())||
							"3".equalsIgnoreCase(scanTask.getAttribute1())) &&
							!"N".equals(this.task.getAllTab())){
						sql = sql +" AND (TABNAME" +tableSql+")" ; 
					}else{
						if(flag_file){//导入文件
							sql = sql +" AND (TABNAME"+tableSql +")";  
						}else{
							// 是否抓全表
							if("N".equalsIgnoreCase(this.task.getAllTab())){
								sql += "AND (TABNAME  "+tableSql +")";
							}
						}
					}
					logger.info("获取脱敏表数据信息sql==:"+sql);
					
					String version = "";
					if(sourceDataBase.equalsIgnoreCase("DB2")){
						version = Db2Helper.getDB2Version(sourceConn);
					}
					
					Map<String,Long> tableBytesMap = null;
					try{
						if(sourceDataBase.equalsIgnoreCase("DB2") && version.contains("v8")){
							tableBytesMap = getDB2TableBytesMapByOwner(sourceConn,sourceTabowner);
							sql = sql.replaceAll(",LAST_REGEN_TIME", ",STATS_TIME");
						}else{
							if(dealModel!=null&&"MSMODEL".equals(dealModel)){
								if(msTabbytesDb2!=null&&"Y".equals(msTabbytesDb2)){
									tableBytesMap = getTableBytesMapByOwner(sourceConn,sourceTabowner,sourceDataBase,tableSql);
								}
							}else{
							//	tableBytesMap = getTableBytesMapByOwner(sourceConn,sourceTabowner,sourceDataBase,tableSql);
								
								
								if ("N".equals(this.task.getAllTab())) {
									
									if(sourceDataBase.equalsIgnoreCase("db2")){
										tableBytesMap =getDB2TableBytesMapByOwner(sourceConn,sourceTabowner,sourceDataBase,tableList,version);
									}else{
										tableBytesMap = getTableBytesMapByOwner(sourceConn,	sourceTabowner, sourceDataBase, tableSql);
									}
									logger.info("非抓取全表!!>>tableBytesMap==:"+tableBytesMap.toString());
								} else {
									
									if(version.contains("v8")){
										tableBytesMap = getDB2TableBytesMapByOwner(sourceConn,sourceTabowner,sourceDataBase,null,version);
										logger.info("抓取全表!!>v8>tableBytesMap==:"+tableBytesMap.toString());
									}else{
										tableBytesMap = getTableBytesMapByOwner(sourceConn,	sourceTabowner, sourceDataBase);
										logger.info("抓取全表!!>非v8>tableBytesMap==:"+tableBytesMap.toString());
									}
									
								}
								
								
								
							//	tableBytesMap = getTableBytesMapByOwner(sourceConn,	sourceTabowner, sourceDataBase);
								
							}
						}
					}catch(Exception e){
						tableBytesMap = new HashMap<String,Long>();
						logger.error("预处理,获取表大小异常:"+e.getMessage());
						e.printStackTrace();
						}
					st_table = sourceConn.createStatement();
					rs_table = st_table.executeQuery(sql);
					while (rs_table.next()) {
						TableTask table = new TableTask();
						String tableOwner = rs_table.getString("OWNER");
						String sourceTable = rs_table.getString("TABLE_NAME");
						Date last_analyzed = rs_table.getDate("LAST_ANALYZED");
						long num_rows = rs_table.getLong("NUM_ROWS");
						long bytes = 0;
						if(tableBytesMap!=null){
							bytes = (null==tableBytesMap.get(tableOwner+"^"+sourceTable)?0:tableBytesMap.get(tableOwner+"^"+sourceTable));
						}
						table.setTableId(UUIDUtil.getUUID());
						table.setStoreSize(bytes);// 存储大小(字节)
						table.setTableName(sourceTable);// 表名
						table.setTableOwner(tableOwner);// 表OWNER
						table.setSourceCount(num_rows);// 行数
						table.setLastAnalyzed(last_analyzed);// 分析日期
						
						Db2ToFilePretreatThread thread = new Db2ToFilePretreatThread(i,this.task,sourceTabowner,targetTabowner,this.sourceDef,this.targetDef,table,this.users,dealModel,false);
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
						if(registerThreadStatusMap.containsValue("failed")){
							TaskManager.updateTaskStatus(this.task.getId(),10);//10=预处理完成有失败
							TaskManager.updateTaskEndDate(this.task.getId(), new Date());
						}else{
							//System.out.println(registerThreadStatusMap.size());
							TaskManager.updateTaskStatus(this.task.getId(),2);//2=预处理完成
							TaskManager.updateTaskEndDate(this.task.getId(), new Date());
						}
						TaskManager.updateTaskEndDate(this.task.getId(), new Date());
						
						logger.info("<"+this.task.getTaskName()+">预处理任务完成");
						UbLogUtils.insertUbLog(users,String.format("Db2[%s],结果 预处理任务完成",task.getTaskName()));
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
	 * 得到表字节数
	 * 
	 * @param sourceConn
	 * @param tableOwner
	 * @param sourceTable
	 * @return
	 * @throws SQLException 
	 */
	public Map<String,Long> getTableBytesMapByOwner(Connection sourceConn, String tableOwner,String sourceDataBase,String tableSql) throws SQLException {
			String sql_table_bytes = helper.getSqlByActivityKey(sourceDataBase.toUpperCase(),"GET_TABLE_BYTES_BY_OWNER");
			sql_table_bytes = sql_table_bytes.replace("$OWNER", tableOwner);
				  sql_table_bytes = sql_table_bytes +" AND ( tabname " +tableSql+") group by tabname";
				  System.out.println(sql_table_bytes);
			logger.info("获取数据库表信息中,时间会比较长,请稍等...sql_table_bytes=:"+sql_table_bytes);
			return DBUtils.queryLongMap(sql_table_bytes, sourceConn);
			

	}

	/*针对DB2 v8 以及多表预处理获取表字节数*/
	public Map<String,Long> getDB2TableBytesMapByOwner(Connection sourceConn, String tableOwner) throws SQLException{
		
		StringBuffer sql_table_bytes = new StringBuffer();  

		String sql_bytes = "select '"+tableOwner+"'||'^'||TABNAME TABLENAME,colcount*(case card when -1 then 0 else card end)*100 BYTES FROM SYSCAT.tables where tabschema='"+tableOwner+"' ";
		logger.info("获取数据库表信息中,时间会比较长,请稍等...sql_bytes=:"+sql_bytes);
		return DBUtils.queryLongMap(sql_bytes, sourceConn);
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
			String sourceDataBase = sourceDef.getDataBase();
			Connection sourceConn = getDbConnection(sourceDef.getSourceTargetId());
			logger.debug("sourceTabowner="+sourceTabowner);
			logger.debug("targetTabowner="+targetTabowner);
			
			String version = "";
			if("DB2".equalsIgnoreCase(sourceDataBase)){
				version = Db2Helper.getDB2Version(sourceConn);
			}
			
			
			//获取分析表SQL
			String sql = helper.getSqlByActivityKey(sourceDef.getDataBase().toUpperCase(),"GET_TABLES_ANALYZED");
			sql = sql.replace("$OWNER", sourceTabowner);
			// 表名
			sql = sql +" AND tabname ='"+tableName+"'";  
			logger.info("获取脱敏表数据信息sql==:"+sql);
			if("DB2".equalsIgnoreCase(sourceDataBase) && version.contains("v8")){
				sql = sql.replaceAll(",LAST_REGEN_TIME", ",STATS_TIME");
			}
			st_table = sourceConn.createStatement();
			rs_table = st_table.executeQuery(sql);
			while (rs_table.next()) {
				TableTask table = new TableTask();
				String tableOwner = rs_table.getString("OWNER");
				String sourceTable = rs_table.getString("TABLE_NAME");
				Date last_analyzed = rs_table.getDate("LAST_ANALYZED");
				long num_rows = rs_table.getLong("NUM_ROWS");
				Map<String,Long> tableBytesMap = null;
			try{
				if("DB2".equalsIgnoreCase(sourceDataBase) && version.contains("v8")){
					tableBytesMap = getDB2TableBytesMapByOwner(sourceConn,sourceTabowner,sourceDataBase,null,version);
					logger.info("抓取全表!!>v8>tableBytesMap==:"+tableBytesMap.toString());
				}else{
					tableBytesMap = getTableBytesMapByOwner(sourceConn,	sourceTabowner, sourceDataBase);
					logger.info("抓取全表!!>非v8>tableBytesMap==:"+tableBytesMap.toString());
				}
			}catch(Exception e){
				tableBytesMap = new HashMap<String,Long>();
				logger.error("预处理,获取表大小异常:"+e.getMessage());
				e.printStackTrace();
				}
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
				Db2ToFilePretreatThread thread = new Db2ToFilePretreatThread(1,this.task,sourceTabowner,targetTabowner,this.sourceDef,this.targetDef,table,this.users,dealModel,this.flag);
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
					UbLogUtils.insertUbLog(users,String.format("DB2[%s],结果 预处理任务完成",task.getTaskName()));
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
	
	/*中信针对DB2 v8 以及多表预处理获取表字节数*/
	public Map<String,Long> getDB2TableBytesMapByOwner(Connection sourceConn, String tableOwner,String sourceDataBase,List tableList,String version) throws SQLException{
		
		StringBuffer sql_table_bytes = new StringBuffer();  
//		 SELECT TABNAME,SUM(DATA_OBJECT_P_SIZE) FROM TABLE (SYSPROC.ADMIN_GET_TAB_INFO('EBANK5','PB_NETLNPRD_SIGNINF'))AS T GROUP BY TABNAME
	
		if(version.contains("v8")){
			String sql_bytes = "select '"+tableOwner+"'||'^'||TABNAME TABLENAME,colcount*(case card when -1 then 0 else card end)*100 BYTES FROM SYSCAT.tables where tabschema='"+tableOwner+"' ";
			logger.info("获取数据库表信息中,时间会比较长,请稍等...v8_sql_bytes=:"+sql_bytes);
			return DBUtils.queryLongMap(sql_bytes, sourceConn);
		}
		
		if(tableList.size()>50){
			Map<String,Long> mapAll = new LinkedHashMap<String,Long>();
			for(int i=0;i<tableList.size();i++){
				String tableName = tableList.get(i) + "";
				sql_table_bytes.append("SELECT '"+tableOwner+"'||'^'||TABNAME TABLENAME,SUM(DATA_OBJECT_P_SIZE)*1024 BYTES FROM TABLE (SYSPROC.ADMIN_GET_TAB_INFO('"+tableOwner+"','"+tableName+"'))AS T GROUP BY TABNAME");
				if(i%50 == 0 && i > 0){
					logger.info("获取数据库表信息中,时间会比较长,请稍等...sql_table_bytes=:"+sql_table_bytes.toString());
					Map<String, Long> map;
					map = DBUtils.queryLongMap(sql_table_bytes.toString(), sourceConn);
					
					mapAll.putAll(map);
					sql_table_bytes.setLength(0);
				}else{
					if(i == tableList.size()-1){
						logger.info("获取数据库表信息中,时间会比较长,请稍等...sql_table_bytes=:"+sql_table_bytes.toString());
						Map<String,Long> map = DBUtils.queryLongMap(sql_table_bytes.toString(), sourceConn);
						mapAll.putAll(map);
					}else{
						
						sql_table_bytes.append(" UNION ALL ");
					}
				}
			}
			return mapAll;
		}
		
		for(int i=0;i<tableList.size();i++){
			String tableName = tableList.get(i) + "";
					
			sql_table_bytes.append("SELECT '"+tableOwner+"'||'^'||TABNAME TABLENAME,SUM(DATA_OBJECT_P_SIZE)*1024 BYTES FROM TABLE (SYSPROC.ADMIN_GET_TAB_INFO('"+tableOwner+"','"+tableName+"'))AS T GROUP BY TABNAME");
			if(i != tableList.size()-1){
				sql_table_bytes.append(" UNION ALL ");
			}
		}
		logger.info("获取数据库表信息中,时间会比较长,请稍等...sql_table_bytes=:"+sql_table_bytes.toString());
		return DBUtils.queryLongMap(sql_table_bytes.toString(), sourceConn);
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
		//String sql_table_bytes =
		// "select d.BYTES from dba_segments d where d.owner='"
		// + tableOwner + "' and d.segment_name='" + sourceTable + "'";
		String sql_table_bytes = helper.getSqlByActivityKey(
				sourceDataBase.toUpperCase(), "GET_TABLE_BYTES_BY_OWNER");
		sql_table_bytes = sql_table_bytes.replace("$OWNER", tableOwner);

		if (sourceDataBase.equalsIgnoreCase("oracle")) {
			sql_table_bytes = sql_table_bytes;
		} else if (sourceDataBase.equalsIgnoreCase("db2")) {
			sql_table_bytes = sql_table_bytes + "group by tabname";
		}

		logger.info("获取数据库表信息中,时间会比较长,请稍等...sql_table_bytes=:"
				+ sql_table_bytes);
		return DBUtils.queryLongMap(sql_table_bytes, sourceConn);
	}
}
