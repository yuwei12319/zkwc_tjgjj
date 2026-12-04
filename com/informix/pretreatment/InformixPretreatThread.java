package com.informix.pretreatment;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Date;
import java.util.List;
import java.util.Map;

import org.apache.log4j.Logger;

import com.core.utils.ConnectionBroker;
import com.core.utils.ContantsUtils;
import com.core.utils.DBUtils;
import com.core.utils.DbHelper;
import com.core.utils.Helper;
import com.core.utils.StringUtils;
import com.zhhr.dao.ScanResultsMapper;
import com.zhhr.dao.TableColumnsTaskMapper;
import com.zhhr.dao.TableTaskMapper;
import com.zhhr.dao.TemplateRelationMapper;
import com.zhhr.entity.ScanResults;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.TableColumnsTask;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.entity.Users;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.SpringUtil;
import com.zhhr.util.UUIDUtil;

public class InformixPretreatThread implements Runnable {


	Logger logger = Logger.getLogger(InformixPretreatThread.class);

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
	int threadCount;
	Map<String,String> registerThreadStatusMap  = null;
	private boolean flag = false;
	
	public InformixPretreatThread(int threadCount,Task task, String sourceOwner, String targetOwner,
			SourceTargetDef sourceDef, SourceTargetDef targetDef, Users users,Map<String,String> registerThreadStatusMap) {
		
		this.task = task;
		this.sourceOwner = sourceOwner;
		this.targetOwner = targetOwner;
		this.sourceDef = sourceDef;
		this.targetDef = targetDef;
		this.users = users;
		this.threadCount =threadCount;
		this.registerThreadStatusMap = registerThreadStatusMap;
		
		this.sourceDataBaseType = sourceDef.getDataBase();
		if(!ContantsUtils.MASKING_TYPE_LOCALDB.equalsIgnoreCase(task.getTaskType())){//不是本地脱敏
			this.targetDataBaseType = targetDef.getDataBase();
		}
	}

	public InformixPretreatThread(int i, Task task, String sourceTabowner,
			String targetTabowner, SourceTargetDef sourceDef,
			SourceTargetDef targetDef, TableTask table, Users users,
			Map<String, String> registerThreadStatusMap,String sourceDataBase,boolean flag) {
		this.threadCount =i;
		this.task = task;
		this.sourceOwner = sourceTabowner;
		this.targetOwner = targetTabowner;
		this.sourceDef = sourceDef;
		this.targetDef = targetDef;
		this.table = table;
		this.users = users;
		this.registerThreadStatusMap = registerThreadStatusMap;
		this.sourceDataBaseType = sourceDataBase;
		this.flag = flag;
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
			conn = cb.makeInformixConnection(sourceTargetId);
		} catch (Exception e) {
			logger.error("数据库连接错误："+e.getMessage());
			e.printStackTrace();
			new RuntimeException("数据库连接错误："+e.getMessage());
		} 
		return conn;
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
			 
			String part_sql = helper.getSqlByActivityKey(this.sourceDataBaseType.toUpperCase(),"CHK_PARTITION_TABLE");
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
	 * 从扫描结果得到表业务（脱敏还是迁移）
	 * 
	 * @return
	 */
	public String getBussineTypeTable(ScanResultsMapper srm, String scanTaskId,
			String tableOwner, String tableName) {
		String bussineType = "MOVE";
		List<ScanResults> list = srm.getScanResultsByTableName(scanTaskId,
				tableOwner, tableName);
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
		List<ScanResults> list = srm.getScanResultsByColumnName(scanTaskId,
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
		//TaskManager.updateTaskStartDate(this.task.getId(), new Date());
		
		TableTaskMapper ttm = (TableTaskMapper) SpringUtil.getBean("tableTaskMapper");
		TableColumnsTaskMapper tctm = (TableColumnsTaskMapper) SpringUtil.getBean("tableColumnsTaskMapper");
		ScanResultsMapper srm = (ScanResultsMapper) SpringUtil.getBean("scanResultsMapper");
		TemplateRelationMapper trm = (TemplateRelationMapper) SpringUtil.getBean("templateRelationMapper");

		Connection sourceConn = getDbConnection(sourceDef.getSourceTargetId());
		Statement st_table = null;
		try {
			
			String tableOwner = this.table.getTableOwner();
			String sourceDataBase = this.sourceDef.getDataBase();
			Date date = new Date();
			String sourceTable = this.table.getTableName();
			registerThreadStatusMap.put(tableOwner+"."+sourceTable,"failed");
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
			table.setSplitNumber(DbHelper.getDefaultPagingNumRW(sourceDataBaseType));// 分页数
			table.setSubmitNumber(DbHelper.getDefaultSubmitNumRW(sourceDataBaseType));// 提交数
			table.setRebuildTarget(task.getRebuildTarget());//重建目标表
			table.setDropTmp(task.getDropTmp());//是否删除临时表
			table.setIsSysCount(task.getIsSysCount());//数据量是否来自系统表
			table.setSkipDirtyData(task.getSkipDirtyData());
			
			//INFORMIX数据库HLOAD方式脱敏的阈值 默认1万
			long INFORMIX_HLOAD_COUNT = Long.parseLong(ParamUtil.getParamValue("INFORMIX_HLOAD_COUNT"));
			
		//	String count_sql = "select count(*) from (sELECT first "+INFORMIX_HLOAD_COUNT+" * from "+tableOwner+"."+sourceTable+")";
			
		//	long count_table = DBUtils.queryCount(count_sql, sourceConn);
			//	DBLOAD11   	HLOAD10

			/*logger.info(">>INFORMIX_HLOAD_COUNT=:"+INFORMIX_HLOAD_COUNT+"|count_table=:"+count_table);
			
			if(count_table>=INFORMIX_HLOAD_COUNT){
				logger.info(sourceTable+"|Hload");
			//	table.setMaskWay("10");//HLOAD方式
				table.setMaskWay("11");//HLOAD方式
				table.setPartitionTable("N");
			}else if (isPartition(sourceConn, tableOwner, sourceTable)) {
				logger.info(sourceTable+"|分区");
				table.setMaskWay("2");//2=分区
				table.setPartitionTable("Y");//分区表Y是；N不是
			} else {
				logger.info(sourceTable+"|Dbload");
			//	table.setMaskWay(getDefaultMaskWayRW(bytes));
				table.setMaskWay("1");
				table.setPartitionTable("N");
			}*/
			
			
		//	table.setMaskWay("1");
			table.setBussineType(getBussineTypeTable(srm, this.task
					.getScanTaskId(), tableOwner, sourceTable));
			
			table.setSubcategory(task.getTruncatetgtdata()==1?"Y":"N");
			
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
			sql_column = sql_column.replace("$OWNER", tableOwner);
			sql_column = sql_column.replace("$TABLENAME", sourceTable);
			
			Statement st_column = null;
			ResultSet rs_column = null;
			try{
				 st_column = sourceConn.createStatement();
				 rs_column = st_column.executeQuery(sql_column);
				int dataLength = 0;
				while (rs_column.next()) {
					int columnId = rs_column.getInt("COLUMN_ID");
					String columnName = rs_column.getString("COLUMN_NAME");
					String dataType = rs_column.getString("DATA_TYPE");
					
//					logger.info("表："+sourceTable+",列："+columnName+",类型："+dataType);
					//System.out.println("===dataType===="+dataType+"||||>>>>>>>>"+("DATETIME".equals(dataType.trim())));
					
					if("DATETIME".equals(dataType.trim())){
					//	System.out.println("===DATETIME====");
						if(table.getMaskWay().equals("10")){
							table.setMaskWay("1");
						}
					}
					
					dataLength = rs_column.getInt("DATA_LENGTH");
					boolean nullable = rs_column.getBoolean("NULLABLE");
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
					column.setNullable(false == nullable  ? "N" :"Y");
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
					tctm.insertSelective(column);
				}
			}catch(Exception e){
				logger.error(e.getMessage());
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
				String tableTmp = "";
				tableTmp = StringUtils.getOtherDBTmpTableName("INFORMIX",sourceOwner,table.getTableName(),30);
				creatSql = getCreateTableSqlByDatebase(sourceConn, sourceOwner, table.getTableName(),sourceOwner, tableTmp);
				if(null!=this.task.getTgtTmpTableSpace() && !this.task.getTgtTmpTableSpace().trim().equals("")){
					creatSql = creatSql +" in "+this.task.getTgtTmpTableSpace();
				}
			}else if(ContantsUtils.MASKING_TYPE_DB_TO_FILE.equalsIgnoreCase(task.getTaskType())){//库到库
				creatSql=getCreateTableSqlByDatebase(sourceConn, sourceOwner, table.getTableName(),"$SCHEMA", table.getTargetTableName());
			}else{//库到库
				creatSql=getCreateTableSqlByDatebase(sourceConn, sourceOwner, table.getTableName(),targetOwner, table.getTargetTableName());
			}
			table.setCreateTableSql(creatSql);
			if(flag){
				ttm.updateByPrimaryKeySelective(table);
			}else{
				ttm.insertSelective(table);
			}
			registerThreadStatusMap.put(tableOwner+"."+sourceTable,"successed");
			logger.info(this.sourceOwner+"预处理线程"+this.threadCount+sourceTable+"预处理完成!");
		} catch (Exception e) {
			if(null!= registerThreadStatusMap&&registerThreadStatusMap.size()>0){
				String tableOwnerAndName ="";
				for(java.util.Iterator<String> it =registerThreadStatusMap.keySet().iterator();it.hasNext();){
					tableOwnerAndName = it.next();
				}
				if(!"".equals(tableOwnerAndName)){
					logger.info(tableOwnerAndName +"表预处理失败!!");
				}
				
			}
			logger.error(e.getMessage());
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
		
		//TaskManager.updateTaskEndDate(this.task.getId(), new Date());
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
	public Map<String,Long> getTableBytesMapByOwner(Connection sourceConn, String tableOwner,String sourceDataBase,String tableSql) throws SQLException {
		String sql_table_bytes = helper.getSqlByActivityKey(this.sourceDataBaseType.toUpperCase(),"GET_TABLE_BYTES_BY_OWNER");
		sql_table_bytes = sql_table_bytes.replace("$OWNER", sourceOwner);
	    sql_table_bytes = sql_table_bytes +" AND ( NAME " +tableSql+")";  
		logger.info("获取数据库表信息中,时间会比较长,请稍等...sql_table_bytes=:"+sql_table_bytes);
		return DBUtils.queryLongMap(sql_table_bytes, sourceConn);
	}
	
	public String getCreateTableSqlByDatebase(Connection srcCon,String sourceOwner,String srcTableName, String targetOwner,String tgtTableName){
		StringBuilder strBuf = new StringBuilder();
	    Statement st = null;
	    ResultSet rst = null;
		StringBuffer sql = new StringBuffer("select a.tabname,b.colname,b.coltype,b.collength,");
		sql.append("case b.coltype ");
		sql.append("when '0' then 'CHAR' ");
		sql.append("when '1' then 'SMALLINT' ");
		sql.append("when '2' then 'INTEGER' ");
		sql.append("when '3' then 'FLOAT' ");
		sql.append("when '4' then 'SMALLFLOAT' ");
		sql.append("when '5' then 'DECIMAL' ");
		sql.append("when '6' then 'SERIAL' ");
		sql.append("when '7' then 'DATE' ");
		sql.append("when '8' then 'MONEY' ");
		sql.append("when '9' then 'NULL' ");
		sql.append("when '10' then 'DATETIME' ");
		sql.append("when '11' then 'BYTE' ");
		sql.append("when '12' then 'TEXT' ");
		sql.append("when '13' then 'VARCHAR' ");
		sql.append("when '14' then 'INTERVAL' ");
		sql.append("when '15' then 'NCHAR' ");
		sql.append("when '16' then 'NVARCHAR' ");
		sql.append("when '17' then 'INT8' ");
		sql.append("when '18' then 'SERIAL8' ");
		sql.append("when '19' then 'SET' ");
		sql.append("when '20' then 'MULTISET' ");
		sql.append("when '21' then 'LIST' ");
		sql.append("when '22' then 'Unnamed ROW' ");
		sql.append("when '40' then 'LVARCHAR' ");
		sql.append("when '41' then 'CLOB' ");
		sql.append("when '43' then 'BLOB' ");
		sql.append("when '44' then 'BOOLEAN' ");
		sql.append("when '52' then 'BIGINT' ");
		sql.append("when '256' then 'CHAR' ");
		sql.append("when '257' then 'SMALLINT' ");
		sql.append("when '258' then 'INTEGER' ");
		sql.append("when '259' then 'FLOAT' ");
		sql.append("when '260' then 'REAL' ");
		sql.append("when '261' then 'DECIMAL' ");
		sql.append("when '262' then 'SERIAL' ");
		sql.append("when '263' then 'DATE' ");
		sql.append("when '264' then 'MONEY' ");
		sql.append("when '266' then 'DATETIME' ");
		sql.append("when '267' then 'BYTE' ");
		sql.append("when '268' then 'TEXT' ");
		sql.append("when '269' then 'VARCHAR' ");
		sql.append("when '270' then 'INTERVAL' ");
		sql.append("when '271' then 'NCHAR' ");
		sql.append("when '272' then 'NVARCHAR' ");
		sql.append("when '273' then 'INT8' ");
		sql.append("when '274' then 'SERIAL8' ");
		sql.append("when '275' then 'SET' ");
		sql.append("when '276' then 'MULTISET' ");
		sql.append("when '277' then 'LIST' ");
		sql.append("when '278' then 'Unnamed ROW' ");
		sql.append("when '296' then 'LVARCHAR' ");
		sql.append("when '297' then 'CLOB' ");
		sql.append("when '298' then 'BLOB' ");
		sql.append("when '299' then 'BOOLEAN' ");
		sql.append("when '308' then 'BIGINT' ");
		sql.append("when '4118' then 'Named ROW' ");
		sql.append("end as coltypename, b.colno from systables a left join syscolumns b on a.tabid=b.tabid where a.owner = '"+sourceOwner+"' and a.tabname = '"+srcTableName+"' and a.tabtype='T' order by a.tabname,b.colno");
		
		logger.info("建表语句分析SQL："+sql.toString());
		try {
			st = srcCon.createStatement();
			strBuf.append("CREATE TABLE ").append(targetOwner).append(".").append(tgtTableName).append("(").toString();
			rst = st.executeQuery(sql.toString());
			while(rst.next()){
				String columnName = rst.getString("colname"); 
				String columnType = rst.getString("coltypename");
				columnType = columnType.trim();
				int dataLength = rst.getInt("collength");
				
				if("CHAR".equals(columnType)){
					strBuf.append(columnName).append(" ").append(columnType+"("+dataLength+")");
				}else if("SMALLINT".equals(columnType)){
					strBuf.append(columnName).append(" ").append(columnType);
				}else if("BIGINT".equals(columnType)){
					strBuf.append(columnName).append(" ").append(columnType);
				}else if("INTEGER".equals(columnType)){
					strBuf.append(columnName).append(" ").append(columnType);
				}else if("FLOAT".equals(columnType)){
					strBuf.append(columnName).append(" ").append(columnType+"("+dataLength+")");
				}else if("SMALLFLOAT".equals(columnType)){
					strBuf.append(columnName).append(" ").append(columnType+"("+dataLength+")");
				}else if("DECIMAL".equals(columnType)){
					//strBuf.append(columnName).append(" ").append(columnType+"("+dataLength+")");
					strBuf.append(columnName).append(" ").append(columnType);
				}else if("SERIAL".equals(columnType)){
					strBuf.append(columnName).append(" ").append(columnType+"("+dataLength+")");
				}else if("DATE".equals(columnType)){
					strBuf.append(columnName).append(" ").append(columnType);
				}else if("MONEY".equals(columnType)){
					strBuf.append(columnName).append(" ").append(columnType+"("+dataLength+")");
				}else if("NULL".equals(columnType)){
					strBuf.append(columnName).append(" ").append(columnType+"("+dataLength+")");
				}else if("DATETIME".equals(columnType)){
					strBuf.append(columnName).append(" ").append("datetime year to fraction");
				}else if("BYTE".equals(columnType)){
					strBuf.append(columnName).append(" ").append(columnType);
				}else if("TEXT".equals(columnType)){
					strBuf.append(columnName).append(" ").append(columnType);
				}else if("VARCHAR".equals(columnType)){
					strBuf.append(columnName).append(" ").append(columnType+"("+dataLength+")");
				}else if("INTERVAL".equals(columnType)){
					if(1642==dataLength){
						strBuf.append(columnName).append(" ").append(columnType +" HOUR TO SECOND");
					}else if(546==dataLength){
						strBuf.append(columnName).append(" ").append(columnType +" MONTH TO MONTH");
					}else if(1024==dataLength){
						strBuf.append(columnName).append(" ").append(columnType +" YEAR TO YEAR");
					}else if(2818==dataLength){
						strBuf.append(columnName).append(" ").append(columnType +" year TO month");
					}else if(614==dataLength){
						strBuf.append(columnName).append(" ").append(columnType +" HOUR TO HOUR");
					}else if(682==dataLength){
						strBuf.append(columnName).append(" ").append(columnType +" SECOND TO SECOND");
					}else{
						strBuf.append(columnName).append(" ").append(columnType +" year TO month");
					}
				}else if("NCHAR".equals(columnType)){
					strBuf.append(columnName).append(" ").append(columnType+"("+dataLength+")");
				}else if("NVARCHAR".equals(columnType)){
					strBuf.append(columnName).append(" ").append(columnType+"("+dataLength+")");
				}else if("INT8".equals(columnType)){
					strBuf.append(columnName).append(" ").append(columnType);
				}else if("SERIAL8".equals(columnType)){
					strBuf.append(columnName).append(" ").append(columnType+"("+dataLength+")");
				}else if("SET".equals(columnType)){
					strBuf.append(columnName).append(" ").append(columnType+"("+dataLength+")");
				}else if("MULTISET".equals(columnType)){
					strBuf.append(columnName).append(" ").append(columnType+"("+dataLength+")");
				}else if("LIST".equals(columnType)){
					strBuf.append(columnName).append(" ").append(columnType+"("+dataLength+")");
				}else if("ROW".equals(columnType)){
					strBuf.append(columnName).append(" ").append(columnType+"("+dataLength+")");
				}else if("LVARCHAR".equals(columnType)){
					strBuf.append(columnName).append(" ").append(columnType+"("+dataLength+")");
				}else if("CLOB".equals(columnType)){
					strBuf.append(columnName).append(" ").append(columnType+"("+dataLength+")");
				}else if("BLOB".equals(columnType)){
					strBuf.append(columnName).append(" ").append(columnType+"("+dataLength+")");
				}else if("BOOLEAN".equals(columnType)){
					strBuf.append(columnName).append(" ").append(columnType+"("+dataLength+")");
				}
				strBuf.append(",");
			}
			String createTableSql = strBuf.substring(0, strBuf.length()-1);
			createTableSql +=")";
			logger.info("建表语句:"+createTableSql);
			return createTableSql;
		} catch (Exception e) {
			e.printStackTrace();
			logger.error(e.getMessage());
			return null;
		}finally{
			try {
				if(st != null)
					st.close();
				if(rst != null)
					rst.close();
			} catch (Exception e2) {
				e2.printStackTrace();
			}
			
		}
	}

}
