package com.greenplum.pretreatment;

import com.core.pretreatment.DbPretreatThread;
import com.core.tablePartition.TablePartitionUtil;
import com.core.utils.ContantsUtils;
import com.core.utils.DBUtils;
import com.core.utils.Helper;
import com.core.utils.StringUtils;
import com.greenplum.mask.dbtodb.PostgreSQLDatabase;
import com.greenplum.utils.GreenPlumHelper;
import com.zhhr.dao.*;
import com.zhhr.entity.*;
import com.zhhr.util.SpringUtil;
import com.zhhr.util.UUIDUtil;
import org.apache.log4j.Logger;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class GreenplumToGreenplumPretreatDsdThread implements Runnable {
	Logger logger = Logger.getLogger(DbPretreatThread.class);

	Task task = null;
	String sourceOwner = null;
	String targetOwner = null;
	SourceTargetDef sourceDef = null;
	SourceTargetDef targetDef = null;
	Users users = null;
	TableTask table;
	Helper helper = new Helper();

	String sourceDataBaseType = null; // 源链接类型
	String targetDataBaseType = null; // 目标链接类型
	private int threadCount;
	private boolean flag = false;
	/**
	 * 添加无参构造函数
	 */
	public GreenplumToGreenplumPretreatDsdThread(){

	}

	/**
	 * 第一版使用的构造函数
	 * @param pool
	 * @param task
	 * @param sourceDef
	 * @param targetDef
	 * @param users
	 */
	public GreenplumToGreenplumPretreatDsdThread(int i, Task task,
                                                 String sourceTabowner, String targetTabowner,
                                                 SourceTargetDef sourceDef, SourceTargetDef targetDef, Users users) {
		this.task = task;
		this.sourceOwner = sourceTabowner;
		this.targetOwner = targetTabowner;
		this.sourceDef = sourceDef;
		this.targetDef = targetDef;
		this.users = users;
		this.threadCount =i;
		this.sourceDataBaseType = sourceDef.getDataBase();
		if(!ContantsUtils.MASKING_TYPE_LOCALDB.equalsIgnoreCase(task.getTaskType())){//不是本地脱敏
			this.targetDataBaseType = targetDef.getDataBase();
		}


	}

	public GreenplumToGreenplumPretreatDsdThread(int i, Task task, String sourceTabowner,
                                                 String targetTabowner, SourceTargetDef sourceDef,
                                                 SourceTargetDef targetDef, TableTask table, Users users,
                                                 String sourceDataBase, boolean flag) {
		this.threadCount =i;
		this.task = task;
		this.sourceOwner = sourceTabowner;
		this.targetOwner = targetTabowner;
		this.sourceDef = sourceDef;
		this.targetDef = targetDef;
		this.table = table;
		this.users = users;
		this.sourceDataBaseType = sourceDataBase;
		this.flag = flag;
	}

	public void run() {
		logger.info(this.sourceOwner+"预处理线程"+this.threadCount+"开始!");
		
		TableTaskMapper ttm = (TableTaskMapper) SpringUtil.getBean("tableTaskMapper");
		
		TableTask tableTask = ttm.selectByPrimaryKey(table.getTableId());
		
		TableColumnsTaskMapper tctm = (TableColumnsTaskMapper) SpringUtil.getBean("tableColumnsTaskMapper");
		ScanResultsMapper srm = (ScanResultsMapper) SpringUtil.getBean("scanResultsMapper");		
		TemplateRelationMapper trm = (TemplateRelationMapper) SpringUtil.getBean("templateRelationMapper");
		TablePartitionTaskMapper tptm =  (TablePartitionTaskMapper)SpringUtil.getBean("tablePartitionTaskMapper");
		
		Connection sourceConn = getGPConnection(sourceDef);
		Statement st_table = null;
		try {
			String tableOwner = this.table.getTableOwner();
			Date date = new Date();
			String sourceTable = this.table.getTableName();
			String targetTable = sourceTable;
			Date last_analyzed = new Date();
			// 添加表任务
			table.setTaskId(this.task.getId());
			table.setSourceId(this.sourceDef.getSourceTargetId());
			if(!ContantsUtils.MASKING_TYPE_LOCALDB.equalsIgnoreCase(task.getTaskType())){//不是本地脱敏
				table.setTargetId(this.targetDef.getSourceTargetId());
			}
			table.setTableName(sourceTable);
			table.setTableOwner(sourceOwner);
			if(!ContantsUtils.MASKING_TYPE_LOCALDB.equalsIgnoreCase(task.getTaskType())){//不是本地脱敏
				table.setTargetTableOwner(targetOwner);
			}
			table.setTargetTableName(sourceTable);// 目标表和源表名称一样
			table.setLastAnalyzed(last_analyzed);// 分析日期
			table.setSeqLevel(5);// 默认优先级
			table.setStatus(2);// 2=预处理完成;
			table.setThreadCount(this.task.getThreadCount());// 线程数取任务的线程数
			table.setCreatedBy(users.getUserId());
			table.setCreationDate(date);
			//table.setSplitNumber(0l);// 分页数
			//table.setSubmitNumber(0l);// 提交数
			
			table.setSubmitNumber(10000L);
			table.setSplitNumber(500000L);
			
			table.setRebuildTarget(task.getRebuildTarget());//重建目标表
			table.setDropTmp(task.getDropTmp());//是否删除临时表
			table.setIsSysCount(task.getIsSysCount());//数据量是否来自系统表
			table.setAttribute7(ContantsUtils.SERVERIP_TEMPORARY_STATE);
			table.setSubcategory(task.getTruncatetgtdata()==1?"Y":"N");
			table.setBussineType(getBussineTypeTable(srm, this.task
					.getScanTaskId(), tableOwner, sourceTable,(null==tableTask?null:tableTask.getExecuteCondition())));
			if(ContantsUtils.MASKING_TYPE_LOCALDB.equalsIgnoreCase(task.getTaskType())){//本地脱敏(不论是之执行脱敏还是脱敏加迁移,迁移都是禁用)
				table.setDisableStatus("MOVE".equalsIgnoreCase(table.getBussineType()) ? 1 : 0);
			}else{
				if(1==this.task.getExecuteType()){  //(执行类型：1只执行脱敏；2脱敏加迁移)  
					//只执行脱敏时，迁移表设置为禁用
					table.setDisableStatus("MOVE".equalsIgnoreCase(table.getBussineType()) ? 1 : 0);
				}
				else{
					table.setDisableStatus(0);   //禁用状态：0启用1禁用  
				}
			}
			

			String sql_column = helper.getSqlByActivityKey(this.sourceDataBaseType.toUpperCase(),"GET_TABLE_COLUMNS_MSG");
				   sql_column = sql_column.replace("$OWNER", sourceOwner);
				   sql_column = sql_column.replace("$TABLENAME", sourceTable);

			Statement st_column = null; 
			ResultSet rs_column = null; 
			int dataLength = 0;

			List<ScanResults> scanResults = srm.getScanResultsByUpperOwnerAndTableName(this.task.getScanTaskId(),sourceOwner,sourceTable);
			Map<String,Integer> colMap = new HashMap<String,Integer>();
			boolean dsTag = false;//导数标记（扫描结果中无字段）

			if(null!=scanResults && scanResults.size()>=1){
				for(ScanResults scanResult:scanResults){
					//	logger.info(scanResult.getColumnName()+"--"+scanResult.getSearchedCriteria());
					colMap.put(scanResult.getColumnName(),scanResult.getSearchedCriteria());
					colMap.put(scanResult.getColumnName().toUpperCase(),scanResult.getSearchedCriteria());
					colMap.put(scanResult.getColumnName().toLowerCase(),scanResult.getSearchedCriteria());
				}
			}else{
				dsTag = true;
			}
			
			try{
				st_column = sourceConn.createStatement();
				rs_column = st_column.executeQuery(sql_column);
				while (rs_column.next()) {
					int columnId = rs_column.getInt("COLUMN_ID");
					String columnName = rs_column.getString("COLUMN_NAME");
					String dataType = rs_column.getString("DATA_TYPE");
					dataLength = rs_column.getInt("DATA_LENGTH");
					String nullable = rs_column.getString("NULLABLE");
					if("YES".equalsIgnoreCase(nullable)){
						nullable ="Y";
					}else{
						nullable ="N";
					}
					String pk_column = rs_column.getString("pk_column");
					if("NO".equalsIgnoreCase(pk_column)){
						pk_column= "N";
					}else{
						pk_column= "Y";
					}
					// 添加列任务
					TableColumnsTask column = new TableColumnsTask();
					column.setColumnId(UUIDUtil.getUUID());
					if("DB2".equalsIgnoreCase(this.sourceDataBaseType.toUpperCase())){
						//DB2查出列序号从0开始，转换从1开始
						++columnId;
						column.setAttribute1(rs_column.getString("CODEPAGE"));//DB2 CODEPAGE
					}
					column.setSeq(columnId);//数据库列序号
					column.setTableId(table.getTableId());
					column.setColumnName(columnName);
					column.setDataType(dataType);
					column.setPkFlag(null == pk_column ? "N" : "Y");// 是否为主键
					column.setDataLength(dataLength);
					column.setNullable(nullable);
					column.setCreatedBy(users.getUserId());
					column.setCreationDate(date);
					column.setSynTag("N");
					column.setDisableStatus(0);
					String element_id = getBussineTypeColumn(srm, this.task
							.getScanTaskId(), tableOwner, sourceTable,
							columnName);
					if (null != element_id) {
						column.setElementId(element_id);
						column.setBussineType("MASKING");
						Map<String, String> map = trm.getSecurityRuleIdByElementId(this.task.getTemplateId(), element_id);
						column.setSecurityRuleId(map.get("securityRuleId"));// 算法id
					}

					if(null!=colMap.get(columnName.toUpperCase())){
						column.setStatus(colMap.get(columnName.toUpperCase()));//按配置列导数的导出序号；
						column.setAttribute1("DSD");//按导数单里的列导数
					}
					if(dsTag){
						column.setStatus(columnId);//按配置列导数的导出序号；
						column.setAttribute1("DSD");//按导数单里的列导数
					}

					tctm.insertSelective(column);

				}
			}catch(Exception e){
				e.printStackTrace();
			}finally{
				 if(null!=st_column){
					   st_column.close();   
				   }
				   
				   if(null!=rs_column){
					   rs_column.close();
				   }
			}
			
			//logger.info(this.sourceOwner+"预处理线程"+this.threadCount+sourceTable+"去获取建表语句!"+task.getTaskType());
			String creatSql =null;
			if(ContantsUtils.MASKING_TYPE_LOCALDB.equalsIgnoreCase(task.getTaskType())){//本地脱敏
				//获取临时表名
				String tableTmp = "\""+StringUtils.getTmpTableName(table.getTableName(), 100)+"\"";
				creatSql = GreenPlumHelper.getCreateSqlBySourceTable_ddl(
						sourceConn, sourceOwner, sourceTable, sourceOwner,
						tableTmp);
				if(null == creatSql || "".equals(creatSql)){
					logger.error(sourceOwner+"."+sourceTable+"GP获取建表语句为空!");
				}
			}else{//库到库
				//Connection srcCon,String sourceOwner,String srcTableName,String targetOwner,String tgtTableName
//					creatSql = GreenPlumHelper.getCreateSqlByDatabaseMetaData(
//							sourceConn, sourceOwner, sourceTable, targetOwner,
//							targetTable);
				creatSql = GreenPlumHelper.getCreateSqlBySourceTable_ddl(
						sourceConn, sourceOwner, sourceTable, targetOwner,
						targetTable);
				
				if(null == creatSql || "".equals(creatSql)){
					logger.error(sourceOwner+"."+sourceTable+"GP获取建表语句为空!");
				}
				
			}
			table.setCreateTableSql(creatSql);
			if(flag){
				ttm.updateByPrimaryKeySelective(table);
			}else{
				ttm.insertSelective(table);
			}
			
			//Y 是分区表 。 添加表的分区信息
			if("Y".equals(table.getPartitionTable())) {
				TablePartitionUtil  tpUtil = new TablePartitionUtil();
				List<TablePartitionTask> tptList = tpUtil.getTablePartitionList(table.getTaskId(),table.getTableId(),sourceDef.getDataBase(),sourceConn,table.getTableOwner(), table.getTableName(),table.getSubcategory());
				if(tptList.size()>0) {
					tptm.insertTablePartitionTaskByList(tptList);
				}
				// 获取表下分区选中的数量
				int count = tptm.getTablePartitionTaskCustomCount(table.getTaskId(), table.getTableOwner(), table.getTableName(), "Y");
				String attribute5 = "N";
				if(count>0){
					attribute5 = "Y";
					ttm.updateTableTaskPartitionInfo(table.getTaskId(),table.getTableName(),attribute5);
				}else{
					ttm.updateTableTaskPartitionInfo(table.getTaskId(),table.getTableName(),attribute5);
				 }
			}
			
			
			logger.info(this.sourceOwner+"预处理线程"+this.threadCount+sourceTable+"预处理完成了!");
		} catch (SQLException e) {
			e.printStackTrace();
		} finally {
			if (null != st_table) {
				try {
					st_table.close();
					st_table = null;
				} catch (SQLException e) {
					e.printStackTrace();
				}
			}
			if (null != sourceConn) {
				try {
					sourceConn.close();
					sourceConn = null;
				} catch (SQLException e) {
					e.printStackTrace();
				}

			}
		}
		logger.info(this.sourceOwner+"预处理线程"+this.threadCount+"结束!");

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
	 * 得到表字节数
	 * 
	 * @param sourceConn
	 * @param tableOwner
	 * @param sourceTable
	 * @return
	 * @throws SQLException 
	 */
	public Map<String,Long> getTableBytesMapByOwner(Connection sourceConn, String tableOwner) throws SQLException {
	
			String sql_table_bytes = helper.getSqlByActivityKey(this.sourceDataBaseType.toUpperCase(),"GET_TABLE_BYTES_BY_OWNER");
			sql_table_bytes = sql_table_bytes.replace("$OWNER", sourceOwner);

			logger.info("获取数据库表信息中,时间会比较长,请稍等...sql_table_bytes=:"+sql_table_bytes);
			return DBUtils.queryLongMap(sql_table_bytes, sourceConn);
			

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
	 * 从扫描结果得到表业务（脱敏还是迁移）
	 * 
	 * @return
	 */
	public String getBussineTypeTable(ScanResultsMapper srm, String scanTaskId,
			String tableOwner, String tableName,String executeContion) {
		String bussineType = "MOVE";
		//北京银行不区分大小20211111
		//List<ScanResults> list = srm.getScanResultsByTableName(scanTaskId,
		//		tableOwner, tableName);
		
		List<ScanResults> list = srm.getScanResultsByUpperTableName(scanTaskId,
				tableOwner.toUpperCase(), tableName.toUpperCase());
		if (list.size() > 0) {
			
			if(null == executeContion || "".equals(executeContion.trim())){
				bussineType = "MASKING";	
			}else{
				 bussineType = "ZMASK";
			}
			
		}else{
			if(null == executeContion || "".equals(executeContion.trim())){
				
			}else{
				 bussineType = "ZMOVE";
			}
		}
		return bussineType;
	}
	
	/**
	 * 从扫描结果得到列业务（得到扫描elementid）
	 * 
	 * @return
	 */
	public String getBussineTypeColumn(ScanResultsMapper srm,
			String scanTaskId, String tableOwner, String tableName,
			String columnName) {
		String elementId = null;
		//List<ScanResults> list = srm.getScanResultsByColumnName(scanTaskId,
		//		tableOwner, tableName, columnName);
		
		List<ScanResults> list = srm.getScanResultsByUpperColumnName(scanTaskId,
				tableOwner, tableName, columnName);
		if (list.size() > 0) {
			ScanResults sr = list.get(0);
			elementId = sr.getElementId();
		}
		return elementId;
	}

}
