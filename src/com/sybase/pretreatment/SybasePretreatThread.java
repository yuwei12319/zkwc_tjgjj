package com.sybase.pretreatment;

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
import com.zhhr.util.SpringUtil;
import com.zhhr.util.UUIDUtil;

public class SybasePretreatThread implements Runnable {


	Logger logger = Logger.getLogger(SybasePretreatThread.class);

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
	boolean flag = false;
	
	public SybasePretreatThread(int threadCount,Task task, String sourceOwner, String targetOwner,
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

	public SybasePretreatThread(int i, Task task, String sourceTabowner,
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
			conn = cb.makeSybaseConnection(sourceTargetId);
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
		
		TableTaskMapper ttm = (TableTaskMapper) SpringUtil.getBean("tableTaskMapper");
		TableColumnsTaskMapper tctm = (TableColumnsTaskMapper) SpringUtil.getBean("tableColumnsTaskMapper");
		ScanResultsMapper srm = (ScanResultsMapper) SpringUtil.getBean("scanResultsMapper");		
		TemplateRelationMapper trm = (TemplateRelationMapper) SpringUtil.getBean("templateRelationMapper");

		Connection sourceConn = getDbConnection(sourceDef.getSourceTargetId());
		Statement st_table = null;
		try {
			String tableOwner = this.table.getTableOwner();
			String sourceDataBase = this.sourceDef.getDataBase();
			String sourceTable = this.table.getTableName();
			registerThreadStatusMap.put(tableOwner+"."+sourceTable,"failed");
			String targetTable = sourceTable;
			Date last_analyzed = new Date();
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
			table.setCreationDate(last_analyzed);
			table.setSplitNumber(DbHelper.getDefaultPagingNumRW(sourceDataBaseType));// 分页数
			//table.setSubmitNumber(DbHelper.getDefaultSubmitNumRW(sourceDataBaseType));// 提交数
			table.setRebuildTarget(task.getRebuildTarget());//重建目标表
			table.setDropTmp(task.getDropTmp());//是否删除临时表
			table.setIsSysCount(task.getIsSysCount());//数据量是否来自系统表
			table.setSkipDirtyData(task.getSkipDirtyData());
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
			//String sql_column = helper.getSqlByActivityKey(this.sourceDataBaseType.toUpperCase(),"GET_TABLE_COLUMNS_MSG");
			String sql_column = " SELECT c.colid COLUMN_ID,c.name COLUMN_NAME," +
					"a.name DATA_TYPE,c.length DATA_LENGTH FROM sysusers u join " +
					"sysobjects t on u.uid=t.uid INNER JOIN syscolumns c ON c.id = t.id " +
					"INNER JOIN systypes a on c.usertype=a.usertype " +
					"WHERE t.type = 'U' and t.name='$TABLENAME' and u.name='$OWNER'";
				   sql_column = sql_column.replace("$OWNER", sourceOwner);
				   sql_column = sql_column.replace("$TABLENAME", sourceTable);
			Statement st_column = sourceConn.createStatement();
			ResultSet rs_column = st_column.executeQuery(sql_column);
			int dataLength = 0;
			while (rs_column.next()) {
				int columnId = rs_column.getInt("COLUMN_ID");
				String columnName = rs_column.getString("COLUMN_NAME");
				String dataType = rs_column.getString("DATA_TYPE");
				dataLength = rs_column.getInt("DATA_LENGTH");
				//boolean nullable = rs_column.getBoolean("NULLABLE");
				//String pk_column = rs_column.getString("pk_column");
				// 添加列任务
				TableColumnsTask column = new TableColumnsTask();
				column.setColumnId(UUIDUtil.getUUID());
				column.setSeq(columnId);//数据库列序号
				column.setTableId(table.getTableId());
				column.setColumnName(columnName);
				column.setDataType(dataType);
				//column.setPkFlag(null == pk_column ? "N" : "Y");// 是否为主键
				column.setDataLength(dataLength);
				//column.setNullable(false == nullable  ? "N" :"Y");
				column.setCreatedBy(users.getUserId());
				column.setCreationDate(last_analyzed);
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
			if(!ContantsUtils.MASKING_TYPE_DB_TO_FILE.equalsIgnoreCase(task.getTaskType())){
				String creatSql = getCreateTableSqlByDatebase(sourceConn, sourceOwner, table.getTableName(),targetOwner, table.getTableName());
				table.setCreateTableSql(creatSql);
			}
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
	
	
	public String getCreateTableSqlByDatebase(Connection srcCon,String sourceOwner,String srcTableName, String targetOwner,String tgtTableName){
		StringBuilder strBuf = new StringBuilder();
		String tempTable = "";
		if(ContantsUtils.MASKING_TYPE_LOCALDB.equalsIgnoreCase(task
				.getTaskType())){
			tempTable = StringUtils.getOtherDBTmpTableName("SYBASE",sourceOwner, srcTableName, 300);
		}else{
			tempTable = targetOwner + "." + tgtTableName;
		}
	    Statement st = null;
	    ResultSet rst = null;
		String sql = "SELECT c.name COLUMN_NAME,a.name DATA_TYPE,"+
					"c.length DATA_LENGTH,c.prec SIZE,c.scale  DIGITS"+
					" FROM sysusers u JOIN sysobjects t ON u.uid=t.uid"+
					" INNER JOIN syscolumns c ON c.id = t.id INNER JOIN"+
					" systypes a ON c.usertype=a.usertype WHERE t.type = 'U'"+
					" AND t.name='"+srcTableName+"' AND u.name='"+sourceOwner+
					"' order by c.colid asc";
		try {
			st = srcCon.createStatement();
			strBuf.append("CREATE TABLE ").append(tempTable).append("(").toString();
			rst = st.executeQuery(sql);
			while(null!=rst && rst.next()){
				String columnName = rst.getString("COLUMN_NAME"); //列名
				String columnTypeName =rst.getString("DATA_TYPE");//类型
				String colLength =rst.getString("DATA_LENGTH");//长度
				String colSize = rst.getString("SIZE");//列的大小
				String colDigits = rst.getString("DIGITS");//列的精度
				if("DATETIME".equalsIgnoreCase(columnTypeName)
						||"SMALLDATETIME".equalsIgnoreCase(columnTypeName)
						||"BIGDATETIME".equalsIgnoreCase(columnTypeName)
						||"REAL".equalsIgnoreCase(columnTypeName)
						||"SMALLINT".equalsIgnoreCase(columnTypeName)
						||"TINYINT".equalsIgnoreCase(columnTypeName)
						||"MONEY".equalsIgnoreCase(columnTypeName)
						||"TIMESTAMP".equalsIgnoreCase(columnTypeName)
						||"TIME".equalsIgnoreCase(columnTypeName)
						||"BIGTIME".equalsIgnoreCase(columnTypeName)
						||"TEXT".equalsIgnoreCase(columnTypeName)
						||"UNITEXT".equalsIgnoreCase(columnTypeName)
						||"IMAGE".equalsIgnoreCase(columnTypeName)
						||"INT".equalsIgnoreCase(columnTypeName)
						||"SMALLMONEY".equalsIgnoreCase(columnTypeName)
						||"BIT".equalsIgnoreCase(columnTypeName)
						||"BIGINT".equalsIgnoreCase(columnTypeName)
						||"DATE".equalsIgnoreCase(columnTypeName)
						||"LONGSYSNAME".equalsIgnoreCase(columnTypeName)
						||"NVARCHAR".equalsIgnoreCase(columnTypeName)
						||"NCHAR".equalsIgnoreCase(columnTypeName)
						){
					strBuf.append(columnName + " " + columnTypeName.trim());
				}else if("NUMERIC".equalsIgnoreCase(columnTypeName)
						||"DECIMAL".equalsIgnoreCase(columnTypeName)){
					strBuf.append(columnName + " " + columnTypeName.trim()+ "(" +colSize+","+colDigits+ ")");
				}else {
					strBuf.append(columnName + " " + columnTypeName.trim()+ "(" + colLength + ")");
				}
				
				strBuf.append(",");
			}
			strBuf.append(")");
			String createTableSql = strBuf.toString().replace(",)", ")");
			logger.info("建表语句:"+createTableSql);
			return createTableSql;
		} catch (Exception e) {
			e.printStackTrace();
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
