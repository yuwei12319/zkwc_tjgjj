package com.dm.pretreatment;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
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
import com.zhhr.util.ParamUtil;
import com.zhhr.util.SpringUtil;
import com.zhhr.util.TaskStatusContants;
import com.zhhr.util.UUIDUtil;

public class DMPretreatThread implements Runnable {

	Logger logger = Logger.getLogger(DMPretreatThread.class);

	Task task = null;
	String sourceOwner = null;
	String targetOwner = null;
	SourceTargetDef sourceDef = null;
	SourceTargetDef targetDef = null;
	TableTask table;
	Users users = null;
	Map<String,String> registerThreadStatusMap  = null;
	
	Helper helper = new Helper();

	String sourceDataBaseType = null; // 源链接类型
	String targetDataBaseType = null; // 目标链接类型
	private int threadCount;
	private boolean flag = false;
	public DMPretreatThread(int threadCount,Task task, String sourceOwner, String targetOwner,
			SourceTargetDef sourceDef, SourceTargetDef targetDef,TableTask table, Users users,Map<String,String> registerThreadStatusMap,boolean flag) {
		this.task = task;
		this.sourceOwner = sourceOwner;
		this.targetOwner = targetOwner;
		this.sourceDef = sourceDef;
		this.targetDef = targetDef;
		this.table = table;
		this.users = users;
		this.threadCount =threadCount;
		this.registerThreadStatusMap = registerThreadStatusMap;
		this.sourceDataBaseType = sourceDef.getDataBase();
		if(!ContantsUtils.MASKING_TYPE_LOCALDB.equalsIgnoreCase(task.getTaskType())){//不是本地脱敏
			this.targetDataBaseType = targetDef.getDataBase();
		}
		this.flag=flag;
	}

	public Connection getDbConnection(String sourceTargetId) {
		ConnectionBroker cb = new ConnectionBroker();
		Connection conn = null;
		try {
			conn = cb.makeDMConnection(sourceTargetId);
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
	 * @throws SQLException 
	 */
	public boolean isPartition(Connection sourceConn, String sourceOwner,
			String sourceTable) throws SQLException {
		boolean flag = false;
		Statement st = null;
		ResultSet rs =null;
		try {
			 st = sourceConn.createStatement();
			String part_sql = helper.getSqlByActivityKey(this.sourceDataBaseType.toUpperCase(),"CHK_PARTITION_TABLE");
			       part_sql = part_sql.replace("$OWNER", sourceOwner);
			       part_sql = part_sql.replace("$TABLENAME", sourceTable);
			 rs = st.executeQuery(part_sql);
			if (null != rs && rs.next()) {
				int num = rs.getInt("NUM");
				if (num > 0) {
					flag = true;
				}
			}
			
		} catch (SQLException e) {
			flag = false;
			e.printStackTrace();
			throw new SQLException(e);
		}finally{
			try {
				if(null != rs){
					rs.close();
				}
				
				if(null!=st){
					st.close();
				}
				
			} catch (SQLException e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
			}
			;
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
		
		String SMALL_SIZE =ParamUtil.getParamValue(this.sourceDataBaseType.toUpperCase()+"_SMALL_SIZE"); //(String)parametersMapper.getValueByCode(this.sourceDataBaseType.toUpperCase()+"_SMALL_SIZE");
		String BIG_SIZE = ParamUtil.getParamValue(this.sourceDataBaseType.toUpperCase()+"_MID_SIZE");
		String HUGE_SIZE = ParamUtil.getParamValue(this.sourceDataBaseType.toUpperCase()+"_LARGE_SIZE");
		
		
		if (megabyte < Long.parseLong(SMALL_SIZE)*1024) {
			mask_value = "1"; // 小表  <1  分页
		} else if (megabyte >= Long.parseLong(BIG_SIZE.split(",")[0].replace("[",""))*1024 && megabyte < Long.parseLong(BIG_SIZE.split(",")[1].replace(")", ""))*1024) {
			mask_value = "3"; // 大表  [1,10)  export_load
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
		
		
		TableTaskMapper ttm = (TableTaskMapper) SpringUtil
				.getBean("tableTaskMapper");
		TableColumnsTaskMapper tctm = (TableColumnsTaskMapper) SpringUtil
				.getBean("tableColumnsTaskMapper");
		ScanResultsMapper srm = (ScanResultsMapper) SpringUtil
				.getBean("scanResultsMapper");
		TemplateRelationMapper trm = (TemplateRelationMapper) SpringUtil
				.getBean("templateRelationMapper");
		Connection sourceConn = getDbConnection(sourceDef.getSourceTargetId());
		Statement st_table = null;
		try {
			int taskNo = 1;
			String tableOwner = this.table.getTableOwner();
			String sourceDataBase = this.sourceDef.getDataBase();
			Date date = new Date();
			String sourceTable = this.table.getTableName();
			registerThreadStatusMap.put(tableOwner+"."+sourceTable,"failed");
			String targetTable = sourceTable;

			if ( isPartition(sourceConn, tableOwner, sourceTable)) {
				table.setMaskWay("1");//2=分区
				table.setPartitionTable("Y");//分区表Y是；N不是
			} else {
				table.setMaskWay("1");
				table.setPartitionTable("N");
			}

			// 添加表任务
			if(!flag){
				table.setTableNo(String.valueOf(taskNo++));
			}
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
			table.setBussineType(getBussineTypeTable(srm, this.task.getScanTaskId(), tableOwner, sourceTable));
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
			sql_column = sql_column.replace("$OWNER", sourceOwner);
			sql_column = sql_column.replace("$TABLENAME", sourceTable);
			Statement st_column =null;
			ResultSet rs_column = null;
			try{
				st_column = sourceConn.createStatement();
				rs_column = st_column.executeQuery(sql_column);
				int dataLength = 0;
				int columnId_new = 0;
				while (rs_column.next()) {
					++columnId_new;
					int columnId = columnId_new;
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
			try{
			
				if(ContantsUtils.MASKING_TYPE_LOCALDB.equalsIgnoreCase(task.getTaskType())){//本地脱敏
					//达梦本地脱敏
					String tableTmp = StringUtils.getTmpTableName(table.getTableOwner(), table.getTableName(), 30);
					creatSql=getCreateTableSqlByDatebaseLocal(sourceConn, table.getTableOwner(), table.getTableName(), tableTmp);
					if(null!=this.task.getTgtTmpTableSpace() && !this.task.getTgtTmpTableSpace().trim().equals("")){
						creatSql = creatSql +" tablespace "+this.task.getTgtTmpTableSpace();
					}
				
				}else if(task.getTaskType().equalsIgnoreCase("DB_TO_FILE")){//库到文件
					creatSql = getCreateTableSqlByDatebase(sourceConn, sourceOwner.trim(), table.getTableName().trim(),"$SCHEMA", table.getTableName().trim());
				}else{//库到库
					//达梦
					creatSql = getCreateTableSqlByDatebase(
							sourceConn, sourceOwner, sourceTable, targetOwner,targetTable);
				}
			}catch(Exception e){
				table.setStatus(TaskStatusContants.TABLE_TASK_STATUS_FAILURE);
				table.setRetmessage(StringUtils.getRetMessage(e.getMessage(),150));
			}
			
			table.setCreateTableSql(creatSql);
			if(flag){
				ttm.updateByPrimaryKeySelective(table);
			}else{
				ttm.insertSelective(table);
			}
			
			if(table.getStatus() == TaskStatusContants.TABLE_TASK_STATUS_FAILURE){
				registerThreadStatusMap.put(tableOwner+"."+sourceTable,"failed");
			}else{
				registerThreadStatusMap.put(tableOwner+"."+sourceTable,"successed");
			}
			
			logger.info(this.sourceOwner+"预处理线程"+this.threadCount+sourceTable+"预处理完成!");
		} catch (Exception e) {
			//table.setStatus(3);
			if(null!= registerThreadStatusMap&&registerThreadStatusMap.size()>0){
				String tableOwnerAndName ="";
				for(java.util.Iterator<String> it =registerThreadStatusMap.keySet().iterator();it.hasNext();){
					tableOwnerAndName = it.next();
				}
				if(!"".equals(tableOwnerAndName)){
					logger.error(tableOwnerAndName +"表预处理失败!!");
				}
			}
			e.printStackTrace();
		} finally {
			if (null != st_table ) {
				try {
					st_table .close();
					st_table  = null;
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
	 * 系统表获得建表语句
	 * @param srcCon
	 * @param sourceOwner
	 * @param srcTableName
	 * @param targetOwner
	 * @param tgtTableName
	 * @return
	 */
	public String getCreateTableSqlByDatebase(Connection srcCon,String sourceOwner,String srcTableName, String targetOwner,String tgtTableName){
			
			StringBuilder strBuf = new StringBuilder();
		    Statement st = null;
		    ResultSet columns = null;
			String sql ="";
			try {
				strBuf.append("CREATE TABLE  \"").append(targetOwner).append("\".\"").append(tgtTableName).append("\"(").toString();
				st = srcCon.createStatement();
				sql = "select * from \""+sourceOwner+ "\".\""+srcTableName+ "\" where 1=2";
				columns = st.executeQuery(sql);
				ResultSetMetaData metaData = columns.getMetaData();
				for(int i = 1;i <= metaData.getColumnCount();i++){
					String columnName = metaData.getColumnName(i); //获取指定列的列名称
					String columnType = metaData.getColumnTypeName(i);
					int dataLength = metaData.getColumnDisplaySize(i);
					int columnTypeName = metaData.getColumnType(i); //返回指定列的数据类型在数据源中的名称。它的返回值是一个String对象；
					if(Types.SMALLINT == columnTypeName){//SQL 类型 ARRAY
						strBuf.append(columnName).append(" ").append(columnType);
					}else if(Types.INTEGER == columnTypeName || -6 == columnTypeName){
						//-6 tinyint
						strBuf.append(columnName).append(" ").append("INTEGER");
					}else if(Types.BIGINT == columnTypeName || 2005 == columnTypeName 
							|| -4 == columnTypeName || 2004 == columnTypeName || -1 == columnTypeName){
						//2005 TEXT CLOB   -4 LONGVARBINARY 2004 BLOB   -1 LONGVARCHAR
						strBuf.append(columnName).append(" ").append(columnType);
					}else if(Types.DECIMAL == columnTypeName){
						strBuf.append(columnName).append(" ").append(columnType+"("+dataLength).append(")");
					}else if(Types.NUMERIC == columnTypeName){
						strBuf.append(columnName).append(" ").append(columnType);
					}else if(Types.REAL == columnTypeName){
							strBuf.append(columnName).append(" ").append(columnType);
					}else if(Types.DOUBLE == columnTypeName || 6 == columnTypeName || -7 == columnTypeName){
						//6 float   -7 bit
						strBuf.append(columnName).append(" ").append(columnType);
					}else if(Types.CHAR == columnTypeName){
						strBuf.append(columnName).append(" ").append(columnType+"("+dataLength).append(")");
					}else if(Types.VARCHAR == columnTypeName){
						if(2147483647==dataLength){
							strBuf.append(columnName).append(" ").append(columnType);
						}else{
							strBuf.append(columnName).append(" ").append(columnType+"("+dataLength).append(")");
						}
					}else if(Types.DATE == columnTypeName){
						strBuf.append(columnName).append(" ").append(columnType);
					}else if(Types.TIMESTAMP == columnTypeName || columnTypeName == 2000){//2000 DATETIME WITH TIME ZONE
						strBuf.append(columnName).append(" ").append(columnType);
					}else if(Types.BOOLEAN  == columnTypeName){
						strBuf.append(columnName).append(" ").append(columnType);
					}else if(Types.TIME == columnTypeName){
						strBuf.append(columnName).append(" ").append(columnType);
					}
					if(i != metaData.getColumnCount()){
						strBuf.append(",");
					}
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
				} catch (Exception e2) {
					e2.printStackTrace();
				}
				
			}
		}
	
	/**
	 * 系统表获得建表语句
	 * @param srcCon
	 * @param sourceOwner
	 * @param srcTableName
	 * @param targetOwner
	 * @param tgtTableName
	 * @return
	 */
	public String getCreateTableSqlByDatebaseLocal(Connection srcCon,String sourceOwner,String srcTableName, String targetTmp){
		
		StringBuilder strBuf = new StringBuilder();
	    Statement st = null;
	    ResultSet columns = null;
		String sql ="";
		try {
			strBuf.append("CREATE TABLE ").append(targetTmp).append(" (").toString();
			st = srcCon.createStatement();
			sql = "select * from \""+sourceOwner+ "\".\""+srcTableName+ "\" where 1=2";
			columns = st.executeQuery(sql);
			ResultSetMetaData metaData = columns.getMetaData();
			for(int i = 1;i <= metaData.getColumnCount();i++){
				String columnName = metaData.getColumnName(i); //获取指定列的列名称
				String columnType = metaData.getColumnTypeName(i);
				int dataLength = metaData.getColumnDisplaySize(i);
				int columnTypeName = metaData.getColumnType(i); //返回指定列的数据类型在数据源中的名称。它的返回值是一个String对象；
				if(Types.SMALLINT == columnTypeName){//SQL 类型 ARRAY
					strBuf.append(columnName).append(" ").append(columnType);
				}else if(Types.INTEGER == columnTypeName || -6 == columnTypeName){
					strBuf.append(columnName).append(" ").append("INTEGER");
				}else if(Types.BIGINT == columnTypeName || 2005 == columnTypeName 
						|| -4 == columnTypeName || 2004 == columnTypeName || -1 == columnTypeName){
					//2005 TEXT CLOB   -4 LONGVARBINARY 2004 BLOB
					strBuf.append(columnName).append(" ").append(columnType);
				}else if(Types.DECIMAL == columnTypeName){
					strBuf.append(columnName).append(" ").append(columnType+"("+dataLength).append(")");
				}else if(Types.NUMERIC == columnTypeName){
					strBuf.append(columnName).append(" ").append(columnType);
				}else if(Types.REAL == columnTypeName){
						strBuf.append(columnName).append(" ").append(columnType);
				}else if(Types.DOUBLE == columnTypeName || 6 == columnTypeName || -7 == columnTypeName){
					//6 float  -7 bit
					strBuf.append(columnName).append(" ").append(columnType);
				}else if(Types.CHAR == columnTypeName){
					strBuf.append(columnName).append(" ").append(columnType+"("+dataLength).append(")");
				}else if(Types.VARCHAR == columnTypeName){
					if(2147483647==dataLength){
						strBuf.append(columnName).append(" ").append(columnType);
					}else{
						strBuf.append(columnName).append(" ").append(columnType+"("+dataLength).append(")");
					}
				}else if(Types.DATE == columnTypeName){
					strBuf.append(columnName).append(" ").append(columnType);
				}else if(Types.TIMESTAMP == columnTypeName || columnTypeName == 2000){//2000 DATETIME WITH TIME ZONE
					strBuf.append(columnName).append(" ").append(columnType);
				}else if(Types.BOOLEAN  == columnTypeName){
					strBuf.append(columnName).append(" ").append(columnType);
				}else if(Types.TIME == columnTypeName){
					strBuf.append(columnName).append(" ").append(columnType);
				}
				if(i != metaData.getColumnCount()){
					strBuf.append(",");
				}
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
			} catch (Exception e2) {
				e2.printStackTrace();
			}
			
		}
	}
}