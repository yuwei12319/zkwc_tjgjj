package com.kingbase.pretreatment;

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
import com.kingbase.utils.KingBaseHelper;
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

public class KingBasePretreatThread implements Runnable {

	Logger logger = Logger.getLogger(KingBasePretreatThread.class);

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
	public KingBasePretreatThread(int threadCount,Task task, String sourceOwner, String targetOwner,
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
			conn = cb.makeKingBaseConnection(sourceTargetId);
			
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
		String part_sql = null;
		try {
			 st = sourceConn.createStatement();
			 part_sql = helper.getSqlByActivityKey(this.sourceDataBaseType.toUpperCase(),"CHK_PARTITION_TABLE");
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
//			logger.error("异常SQL=："+part_sql,e);
			logger.error("异常SQL=："+part_sql);
			//throw new SQLException(e);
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
	 * 判断是否含有Blob\Clob
	 * 
	 * @param sourceConn
	 * @param sourceOwner
	 * @param sourceTable
	 * @return
	 */
	public boolean hasLob(Connection sourceConn, String sourceOwner,
			String sourceTable) {
		boolean flag = false;
		try {
			Statement st = sourceConn.createStatement();
			String sql = "SELECT COUNT(1) FROM SYSCAT.COLUMNS WHERE LOWER(tabschema)=LOWER('"+sourceOwner+"') " +
			 "and  LOWER(TABNAME)=LOWER('"+sourceTable+"') and TYPENAME IN('BLOB','CLOB')";
			ResultSet rs = st.executeQuery(sql);
			if (null != rs && rs.next()) {
				int num = rs.getInt(1);
				if (num > 0) {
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
	 * 判断是否含有Generated
	 * 
	 * @param sourceConn
	 * @param sourceOwner
	 * @param sourceTable
	 * @return
	 */
	public boolean isGenerated(Connection sourceConn, String sourceOwner,
			String sourceTable) {
		boolean flag = false;
		try {
			Statement st = sourceConn.createStatement();
			String sql = "SELECT COUNT(1) FROM SYSCAT.COLUMNS WHERE LOWER(tabschema)=LOWER('"+sourceOwner+"') " +
			 "and  LOWER(TABNAME)=LOWER('"+sourceTable+"') and  GENERATED in('A','D') ";
			
			ResultSet rs = st.executeQuery(sql);
			if (null != rs && rs.next()) {
				int num = rs.getInt(1);
				if (num > 0) {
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
	 * 判断是否含有Identity
	 * 
	 * @param sourceConn
	 * @param sourceOwner
	 * @param sourceTable
	 * @return
	 */
	public boolean isIdentity(Connection sourceConn, String sourceOwner,
			String sourceTable) {
		boolean flag = false;
		try {
			Statement st = sourceConn.createStatement();
			String sql = "SELECT COUNT(1) FROM SYSCAT.COLUMNS where LOWER(tabschema)=LOWER('"+sourceOwner+"') " +
				"and  LOWER(TABNAME)=LOWER('"+sourceTable+"') and IDENTITY='Y'";
			
			ResultSet rs = st.executeQuery(sql);
			if (null != rs && rs.next()) {
				int num = rs.getInt(1);
				if (num > 0) {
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
	 * 得到表字节数
	 * 
	 * @param sourceConn
	 * @param tableOwner
	 * @param sourceTable
	 * @return
	 * @throws SQLException 
	 */
	public long getTableBytes(Connection sourceConn, String tableOwner,
			String sourceTable) throws SQLException {
		long bytes = 0;
		ResultSet rs = null;
		Statement st = null;
		try {
			 st = sourceConn.createStatement();
			String sql_table_bytes = helper.getSqlByActivityKey(this.sourceDataBaseType.toUpperCase(),"GET_TABLE_BYTES");
			sql_table_bytes = sql_table_bytes.replace("$OWNER", sourceOwner);
			sql_table_bytes = sql_table_bytes.replace("$TABLENAME", sourceTable);
			rs = st.executeQuery(sql_table_bytes);
			if (null != rs && rs.next()) {
				bytes = rs.getLong("BYTES");
			}

		} catch (SQLException e) {
			e.printStackTrace();
			throw new SQLException(e);
		}finally{
			try {
				
				if(null !=st){
					st.close();
				}
				if(null!= rs){
					rs.close();
				}
				
			} catch (SQLException e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
			}
			
		}
		return bytes;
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
		
	// 3  分块	6   exp_load
		
		
		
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

	public List<ScanResults> getLikeScanResultsByXmlColumnName(ScanResultsMapper srm,
			String scanTaskId, String tableOwner, String tableName,
			String columnName) {
		List<ScanResults> list = srm.getLikeScanResultsByXmlColumnName(scanTaskId,
				tableOwner, tableName, columnName);
		return list;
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
			
			boolean isPartition =  false;
			try{
				isPartition	= isPartition(sourceConn, tableOwner, sourceTable);	
			}catch(Exception e){
				logger.error("判断分区表异常！",e);
			}
			 

			if ( isPartition) {
				table.setMaskWay("2");//2=分区
				table.setPartitionTable("Y");//分区表Y是；N不是
			} else {
				table.setMaskWay(getDefaultMaskWayRW(this.table.getStoreSize()));
				table.setPartitionTable("N");
			}
				
			if(ContantsUtils.MASKING_TYPE_LOCALDB.equalsIgnoreCase(task.getTaskType()) &&
					"KINGBASE".equalsIgnoreCase(sourceDataBase)){
				//KINGBASE 本地脱敏 含有blob、clob
				String oraMaskWay = oraMaskWay(sourceConn, tableOwner, sourceTable,table.getMaskWay());
				table.setMaskWay(oraMaskWay);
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
			
			long sourceCount = DBUtils.getSourceCount(table.getSourceCount(), "KINGBASE", sourceConn, tableOwner, sourceTable);
		
			table.setSourceCount(sourceCount);
			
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
				try{
					rs_column = st_column.executeQuery(sql_column);	
				}catch(Exception e){
					logger.error("异常SQL："+sql_column,e);	
					throw new Exception(e);
				}
				
				int dataLength = 0;
				int columnId_new = 0;
				int columnId = 0;
				while (rs_column.next()) {
					++columnId_new;
					columnId = columnId_new;
					String columnName = rs_column.getString("COLUMN_NAME");
					
					List<ScanResults> scanResults = getLikeScanResultsByXmlColumnName(srm, this.task
							.getScanTaskId(), tableOwner, sourceTable,
							columnName);
						
						for(ScanResults scanResult:scanResults){
						
						//	System.out.println(">>scanResult.getColumnName()==:"+scanResult.getColumnName());
							
							++columnId_new;
							columnId = columnId_new;
							
							String dataType = "xml_node";
							dataLength = 0;
							String nullable = "N";
							String pk_column = "N";
							// 添加列任务
							TableColumnsTask column = new TableColumnsTask();
							column.setColumnId(UUIDUtil.getUUID());
							column.setSeq(columnId);//数据库列序号
							column.setTableId(table.getTableId());
							column.setColumnName(scanResult.getColumnName());
							column.setDataType(dataType);
							//column.setPkFlag(null == pk_column ? "N" : "Y");// 是否为主键
							column.setPkFlag("N");// 是否为主键
							column.setDataLength(dataLength);
							column.setNullable(nullable);
							column.setCreatedBy(users.getUserId());
							column.setCreationDate(date);
							column.setSynTag("N");
							column.setDisableStatus(0);
							String element_id = getBussineTypeColumn(srm, this.task
									.getScanTaskId(), tableOwner, sourceTable,
									scanResult.getColumnName());
							if (null != element_id) {
								column.setElementId(element_id);
								column.setBussineType("MASKING");
								Map<String, String> map = trm.getSecurityRuleIdByElementId(this.task.getTemplateId(), element_id);
								column.setSecurityRuleId(map.get("securityRuleId"));// 算法id
							}
							tctm.insertSelective(column);
						}
						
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
						//column.setPkFlag(null == pk_column ? "N" : "Y");// 是否为主键
						column.setPkFlag( "N" );// 是否为主键
						column.setDataLength(dataLength);
						column.setNullable(
								(null!=nullable && nullable.trim().equalsIgnoreCase("YES"))?"Y":"N"
						);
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
				
				
				registerThreadStatusMap.put(tableOwner+"."+sourceTable,"failed");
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
					//KINGBASE本地脱敏
					String tableTmp = StringUtils.getTmpTableName(table.getTableOwner(), table.getTableName(), 30);
					creatSql=KingBaseHelper.getLocalCreateTableSqlByDatebase(sourceConn, table.getTableOwner(), table.getTableName(), tableTmp);
					if(null!=this.task.getTgtTmpTableSpace() && !this.task.getTgtTmpTableSpace().trim().equals("")){
						creatSql = creatSql +" tablespace "+this.task.getTgtTmpTableSpace();
					}
				
				}else{//库到库
					//KINGBASE
					
					KingBaseHelper KingBaseHelper  = new KingBaseHelper();
					creatSql = KingBaseHelper.getCreateTableSqlByDbType(
							sourceConn, sourceOwner, sourceTable, targetOwner,
							targetTable, this.sourceDataBaseType,this.task.getTgtTmpTableSpace());
				}
			}catch(Exception e){
				table.setStatus(TaskStatusContants.TABLE_TASK_STATUS_FAILURE);
				table.setRetmessage(StringUtils.getRetMessage(e.getMessage(),150));
			}
			
			table.setCreateTableSql(creatSql);
			//Attribute7 用于存放分布式脱敏的ip,预处理是默认，未分配
			table.setAttribute7(ContantsUtils.SERVERIP_TEMPORARY_STATE);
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
	
	
	/**KINGBASE脱敏方式
	 * @param sourceConn
	 * @param tableOwner
	 * @param sourceTable
	 * @param maskWay
	 * @throws SQLException 
	 */
	private String oraMaskWay(Connection sourceConn, String tableOwner,
			String sourceTable, String maskWay) throws SQLException {
		
		Statement st = null;
		ResultSet rs = null;
		try {
			st = sourceConn.createStatement();
			String sql ="select COUNT(1) from ALL_TAB_COLS where TABLE_NAME='"+sourceTable+
			"' and OWNER='"+sourceOwner+"' and DATA_TYPE in ('CLOB','BLOB')";
		
			rs = st.executeQuery(sql);
			if (null != rs && rs.next()) {
				int num = rs.getInt(1);
				if (num > 0) {//包含CLOB,BLOB
						return ContantsUtils.MASK_WAY_KINGBASE_UPDATE;
				}
			}
			
		} catch (SQLException e) {
			e.printStackTrace();
			throw new SQLException(e);
		}finally{
			try{
				if(null != rs){
					rs.close();
				}
				
				if(null != st){
					st.close();
				}
			}catch(SQLException e){
				e.printStackTrace();
			}
			
		}
		return maskWay;
	}

}