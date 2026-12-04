package com.as400.pretreatment;

import com.as400.utils.As400Helper;
import com.core.mask.TaskManager;
import com.core.utils.*;
import com.zhhr.dao.*;
import com.zhhr.entity.*;
import com.zhhr.util.ParamUtil;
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

public class As400PretreatDsdThread implements Runnable {

	Logger logger = Logger.getLogger(As400PretreatDsdThread.class);

	Task task = null;
	String sourceOwner = null;
	String targetOwner = null;
	SourceTargetDef sourceDef = null;
	SourceTargetDef targetDef = null;
	Users users = null;

	Helper helper = new Helper();

	String sourceDataBaseType = null; // 源链接类型
	String targetDataBaseType = null; // 目标链接类型
	private int threadCount;
	private TableTask tableTask;
	private boolean flag = false;

	public As400PretreatDsdThread(int threadCount, Task task, String sourceOwner, String targetOwner,
                                  SourceTargetDef sourceDef, SourceTargetDef targetDef, Users users) {

		this.task = task;
		this.sourceOwner = sourceOwner;
		this.targetOwner = targetOwner;
		this.sourceDef = sourceDef;
		this.targetDef = targetDef;
		this.users = users;
		this.threadCount =threadCount;

		this.sourceDataBaseType = sourceDef.getDataBase();
		if(!ContantsUtils.MASKING_TYPE_LOCALDB.equalsIgnoreCase(task.getTaskType())){//不是本地脱敏
			this.targetDataBaseType = targetDef.getDataBase();
		}
	}

	//表任务预处理
	public As400PretreatDsdThread(int threadCount, Task task, String sourceOwner, String targetOwner,
                                  SourceTargetDef sourceDef, SourceTargetDef targetDef, Users users, TableTask tableTask, boolean flag) {

		this.task = task;
		this.sourceOwner = sourceOwner;
		this.targetOwner = targetOwner;
		this.sourceDef = sourceDef;
		this.targetDef = targetDef;
		this.users = users;
		this.threadCount =threadCount;

		this.sourceDataBaseType = sourceDef.getDataBase();
		if(!ContantsUtils.MASKING_TYPE_LOCALDB.equalsIgnoreCase(task.getTaskType())){//不是本地脱敏
			this.targetDataBaseType = targetDef.getDataBase();
		}
		this.tableTask = tableTask;
		this.flag = flag;
	}
	public Connection getDbConnection(String sourceTargetId) {
		ConnectionBroker cb = new ConnectionBroker();
		Connection conn = null;
		try {
			conn=cb.makeAs400Connection(sourceTargetId);
		} catch (Exception e) {
			logger.error("数据库连接错误："+e.getMessage());
			e.printStackTrace();
			new RuntimeException("数据库连接错误："+e.getMessage());

		}
		return conn;
	}

	/**
	 * 得到表字节数
	 *
	 * @param sourceConn
	 * @param tableOwner
	 * @param sourceTable
	 * @return
	 */
	public long getTableBytes(Connection sourceConn, String tableOwner,
							  String sourceTable) {
		long bytes = 0;
		try {
			Statement st = sourceConn.createStatement();
			String sql_table_bytes = helper.getSqlByActivityKey(this.sourceDataBaseType.toUpperCase(),"GET_TABLE_BYTES");
			sql_table_bytes = sql_table_bytes.replace("$OWNER", sourceOwner);
			sql_table_bytes = sql_table_bytes.replace("$TABLENAME", sourceTable);
			ResultSet rs = st.executeQuery(sql_table_bytes);
			if (null != rs && rs.next()) {
				bytes = rs.getLong("BYTES");
			}
			rs.close();
			st.close();

		} catch (SQLException e) {
			e.printStackTrace();
		}
		return bytes;
	}

	/**
	 * 从扫描结果得到表业务（脱敏还是迁移）
	 *
	 * @return
	 */
	public String getBussineTypeTable(ScanResultsMapper srm, String scanTaskId,
									  String tableOwner, String tableName) {
		String bussineType = "MOVE";
		//List<ScanResults> list = srm.getScanResultsByTableName(scanTaskId,
		//		tableOwner, tableName);

		//srm.batchDeleteByScanTaskIds(null);

		List<ScanResults> list = srm.getScanResultsByUpperTableName(scanTaskId,
				tableOwner.toUpperCase(), tableName.toUpperCase());

		if(null == list || list.size()<=0){
			list = srm.getScanResultsByTableName(scanTaskId,
					tableOwner.toLowerCase(), tableName.toLowerCase());
		}

		if (list.size() > 0) {
			bussineType = "MASKING";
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
		//	List<ScanResults> list = srm.getScanResultsByColumnName(scanTaskId,
		//			tableOwner, tableName, columnName);

		List<ScanResults> list = srm.getScanResultsByUpperColumnName(scanTaskId,
				tableOwner, tableName, columnName);

		if (list.size() > 0) {
			ScanResults sr = list.get(0);
			elementId = sr.getElementId();
		}
		return elementId;
	}

	@Override
	public void run() {

		logger.info(this.sourceOwner+"预处理线程"+this.threadCount+"开始!");
		if(!flag){
			TaskManager.updateTaskStartDate(this.task.getId(), new Date());
		}
		TableTaskMapper ttm = (TableTaskMapper) SpringUtil.getBean("tableTaskMapper");
		TableColumnsTaskMapper tctm = (TableColumnsTaskMapper) SpringUtil.getBean("tableColumnsTaskMapper");
		ScanResultsMapper srm = (ScanResultsMapper) SpringUtil.getBean("scanResultsMapper");
		TemplateRelationMapper trm = (TemplateRelationMapper) SpringUtil.getBean("templateRelationMapper");
		ScanTaskMapper stm = (ScanTaskMapper) SpringUtil.getBean("scanTaskMapper");
		ScanTask scanTask = stm.selectByPrimaryKey(task.getScanTaskId());
		List<?> tableList = null;
		if("3".equalsIgnoreCase(scanTask.getAttribute1())){//按导入信息扫描
			ScanTaskTablesMapper sttm = (ScanTaskTablesMapper) SpringUtil.getBean("scanTaskTablesMapper");
			//北京银行不区分大小20211111
			//tableList = sttm.queryTables(this.task.getScanTaskId(),this.sourceOwner);
			tableList = sttm.queryUpperTables(this.task.getScanTaskId(),this.sourceOwner);
		}else{
			//tableList = srm.getAllTableNamesByScanTaskIdAndTableOwner(this.task.getScanTaskId(),this.sourceOwner);

			tableList = srm.getAllTableNamesByScanTaskIdAndUpperTableOwner(this.task.getScanTaskId(),this.sourceOwner);// '状态：3敏感；4误扫；  暂时不使用:1初始；2已配置脱敏；',

		}
		//List<String> tableList = srm.getTableNamesByScanTaskIdAndTableOwner(this.task.getScanTaskId(),this.sourceOwner,3);// '状态：3敏感；4误扫；  暂时不使用:1初始；2已配置脱敏；',
		//String tableSql = StringUtils.getSqlByList(tableList, 900);
		String tableSql = StringUtils.getSqlByList("UPPER(",")",tableList, 900,"table_name");

		logger.info("tableSql==:"+tableSql);

		Connection sourceConn = getDbConnection(sourceDef.getSourceTargetId());
		Statement st_table = null;
		ResultSet rs_table = null;

		String sql = helper.getSqlByActivityKey(this.sourceDataBaseType.toUpperCase(),"GET_TABLES_ANALYZED");
		sql = sql.replace("$OWNER", sourceOwner);
		if(flag){
			sql = sql +" AND UPPER(TABLE_NAME)=UPPER('"+tableTask.getTableName()+"')";
		}else{
			if("3".equalsIgnoreCase(scanTask.getAttribute1())){
				sql = sql +" AND UPPER(TABLE_NAME)" +tableSql;
			}else{
				if("N".equals(this.task.getAllTab())){
					sql = sql +" AND UPPER(TABLE_NAME)" +tableSql;
				}
			}
		}
		try {

			Map<String,Long> tableBytesMap =getTableBytesMapByOwner(sourceConn,sourceOwner);
			//	logger.info("tableBytesMap==:"+tableBytesMap);

			st_table = sourceConn.createStatement();
			logger.info("执行SQL=："+sql);
			rs_table = st_table.executeQuery(sql);
			//
			int taskNo = 1;
			while (rs_table.next()) {
				TableTask table = new TableTask();
				Date date = new Date();
				String tableOwner = rs_table.getString("OWNER");
				String sourceTable = rs_table.getString("TABLE_NAME");
				Date last_analyzed = rs_table.getDate("LAST_ANALYZED");
				long num_rows = rs_table.getLong("NUM_ROWS");

				long bytes = (null==tableBytesMap.get(tableOwner+"^"+sourceTable)?0:tableBytesMap.get(tableOwner+"^"+sourceTable));
				table.setStoreSize(bytes);// 存储大小(字节)

				//table.setMaskWay("1");//分页
				if(-2L==num_rows){
					table.setMaskWay("3");
				}else{
					table.setMaskWay(getDefaultMaskWayRW(bytes));
				}

				table.setPartitionTable("N");

				table.setPartitionTable("N");

				// 添加表任务
				if(flag){
					table.setTableId(tableTask.getTableId());
					table.setTableNo(tableTask.getTableNo());
					table.setTargetCount(0l);
					table.setRetmessage("");
				}else{
					table.setTableId(UUIDUtil.getUUID());
					table.setTableNo((taskNo++) + "");
				}
				table.setTaskId(this.task.getId());
				table.setSourceId(this.sourceDef.getSourceTargetId());
				if(!ContantsUtils.MASKING_TYPE_LOCALDB.equalsIgnoreCase(task.getTaskType())){//不是本地脱敏
					table.setTargetId(this.targetDef.getSourceTargetId());
				}
				table.setTableName(sourceTable);
				table.setTableOwner(sourceOwner);
				if(!ContantsUtils.MASKING_TYPE_LOCALDB.equalsIgnoreCase(task.getTaskType())){//不是本地脱敏
					table.setTargetTableOwner(targetOwner);//文件存放的就是路径,库存放的是表拥有者
				}
				if(ContantsUtils.MASKING_TYPE_DB_TO_FILE.equalsIgnoreCase(task.getTaskType())){//库到文件(带上后缀名)
					table.setTargetTableName(sourceTable);// 目标表和源表名称一样
				}else{//库到库脱敏和本地脱敏
					table.setTargetTableName(sourceTable);// 目标表和源表名称一样
				}
				table.setSourceCount(num_rows);// 行数
				table.setLastAnalyzed(last_analyzed);// 分析日期
				table.setSeqLevel(5);// 默认优先级
				table.setStatus(2);// 2=预处理完成;
				table.setThreadCount(this.task.getThreadCount());// 线程数取任务的线程数
				table.setCreatedBy(users.getUserId());
				table.setCreationDate(date);
				table.setSplitNumber(DbHelper.getDefaultPagingNumRW(sourceDataBaseType));// 分页数
				table.setSubmitNumber(DbHelper.getDefaultSubmitNumRW(sourceDataBaseType));// 提交数
				table.setAttribute7(ContantsUtils.SERVERIP_TEMPORARY_STATE);
				if(!ContantsUtils.MASKING_TYPE_DB_TO_FILE.equalsIgnoreCase(task.getTaskType())){//库到文件
					table.setRebuildTarget(task.getRebuildTarget());//重建目标表
					table.setDropTmp(task.getDropTmp());//是否删除临时表
				}
				table.setIsSysCount(task.getIsSysCount());//数据量是否来自系统表
				table.setSubcategory(task.getTruncatetgtdata()==1?"Y":"N");
				table.setBussineType(getBussineTypeTable(srm, this.task.getScanTaskId(), tableOwner, sourceTable));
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


		        /*
		          select a.column_id,a.column_name,a.data_type,a.data_length,a.nullable,b.column_name pk_column from ( select
		                COLUMN_ID,COLUMN_NAME,DATA_TYPE,DATA_LENGTH,NULLABLE from
		                all_tab_columns where OWNER='HDMS1' and TABLE_NAME='TEST'
		                order by COLUMN_ID asc ) a
		                 left join( select column_name from all_cons_columns where
		                OWNER='HDMS1' and TABLE_NAME='TEST' and constraint_name
		       				  in( select constraint_name from all_constraints where
		       				  OWNER='HDMS1' and TABLE_NAME='TEST' and constraint_type =
		       				  'P') ) b on a.COLUMN_NAME=b.column_name

      	       */
				String sql_column = helper.getSqlByActivityKey(this.sourceDataBaseType.toUpperCase(),"GET_TABLE_COLUMNS_MSG");
				sql_column = sql_column.replace("$OWNER", sourceOwner);
				sql_column = sql_column.replace("$TABLENAME", sourceTable);

				Statement st_column = null;
				ResultSet rs_column = null;
				int dataLength = 0;

				List<ApplyCol> colList = null;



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
						String pk_column = rs_column.getString("pk_column");
						// 添加列任务
						TableColumnsTask column = new TableColumnsTask();
						column.setColumnId(UUIDUtil.getUUID());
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


				String creatSql =null;
				if(ContantsUtils.MASKING_TYPE_LOCALDB.equalsIgnoreCase(task.getTaskType())){//本地脱敏
					creatSql=As400Helper.getCreateSqlByDatabaseMetaDataLocal(sourceConn, table.getTableOwner(), table.getTableName(),
							table.getTableOwner(), table.getTableName()+"_hrtmp");
					if(null!=this.task.getTgtTmpTableSpace() && !this.task.getTgtTmpTableSpace().trim().equals("")){
						creatSql = creatSql +" in "+this.task.getTgtTmpTableSpace();
					}
				}else if(ContantsUtils.MASKING_TYPE_DB_TO_FILE.equalsIgnoreCase(task.getTaskType())){//库到文件
					creatSql =null;

					creatSql=As400Helper.getCreateSqlByDatabaseMetaData(sourceConn, sourceOwner, table.getTableName(),
							"$SCHEMA", table.getTableName());

				}else{//库到库
					creatSql=As400Helper.getCreateSqlByDatabaseMetaData(sourceConn, sourceOwner, table.getTableName(),
							targetOwner, table.getTableName());
				}
				table.setCreateTableSql(creatSql);
				if(flag){
					ttm.updateByPrimaryKeySelective(table);
				}else{
					ttm.insertSelective(table);
				}
				logger.info(this.sourceOwner+"预处理线程"+this.threadCount+sourceTable+"预处理完成!");
			}
		} catch (SQLException e) {
			e.printStackTrace();
		} finally {
			try {
				if (null != sourceConn) {
					sourceConn.close();
					sourceConn = null;
				}
				if(null!=st_table){
					st_table.close();
					st_table=null;
				}
				if(null!=rs_table){
					rs_table.close();
					rs_table=null;
				}
			} catch (SQLException e) {
				e.printStackTrace();
			}

		}

		logger.info(this.sourceOwner+"预处理线程"+this.threadCount+"结束!");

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

//			String sql_table_bytes = "select d.BYTES from dba_segments d where d.owner='"
//					+ tableOwner + "' and d.segment_name='" + sourceTable + "'";
		String sql_table_bytes = helper.getSqlByActivityKey(this.sourceDataBaseType.toUpperCase(),"GET_TABLE_BYTES_BY_OWNER");
		sql_table_bytes = sql_table_bytes.replace("$OWNER", sourceOwner);

		logger.info("获取数据库表信息中,时间会比较长,请稍等...sql_table_bytes=:"+sql_table_bytes);
		return DBUtils.queryLongMap(sql_table_bytes, sourceConn);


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

//			String sql_table_bytes = "select d.BYTES from dba_segments d where d.owner='"
//					+ tableOwner + "' and d.segment_name='" + sourceTable + "'";
		String sql_table_bytes = helper.getSqlByActivityKey(this.sourceDataBaseType.toUpperCase(),"GET_TABLE_BYTES_BY_OWNER");
		sql_table_bytes = sql_table_bytes.replace("$OWNER", sourceOwner);

		sql_table_bytes = sql_table_bytes.replace("$TABLESQL", tableSql);

		logger.info("获取数据库表信息中,时间会比较长,请稍等...sql_table_bytes=:"+sql_table_bytes);
		return DBUtils.queryLongMap(sql_table_bytes, sourceConn);


	}

	/**
	 * 通过表字节大小获取默认脱敏方式
	 *
	 * @param
	 * @return
	 */
	@SuppressWarnings("unchecked")
	public String getDefaultMaskWayRW(long bytes) {
		long megabyte = bytes / 1024 / 1024;
		String mask_value = "";
		//Map size_map = DictUtil.dicMap.get(this.sourceDataBaseType.toUpperCase()+"_SIZE_LARGE");

		String SMALL_SIZE =ParamUtil.getParamValue(this.sourceDataBaseType.toUpperCase()+"_SMALL_SIZE"); //(String)parametersMapper.getValueByCode(this.sourceDataBaseType.toUpperCase()+"_SMALL_SIZE");
		String BIG_SIZE = ParamUtil.getParamValue(this.sourceDataBaseType.toUpperCase()+"_MID_SIZE");
		String HUGE_SIZE = ParamUtil.getParamValue(this.sourceDataBaseType.toUpperCase()+"_LARGE_SIZE");


		if (megabyte < Long.parseLong(SMALL_SIZE)*1024) {
			mask_value = "1"; // 小表  <1  分页
		} else if (megabyte >= Long.parseLong(BIG_SIZE.split(",")[0].replace("[",""))*1024 && megabyte < Long.parseLong(BIG_SIZE.split(",")[1].replace(")", ""))*1024) {
			mask_value = "1"; // 大表  [1,10)  export_load
		} else if (megabyte >= Long.parseLong(HUGE_SIZE)*1024) {
			mask_value = "3";// 超级大表  >=10  export_load
		}
		return mask_value;
	}


}