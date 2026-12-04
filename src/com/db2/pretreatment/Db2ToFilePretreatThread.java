package com.db2.pretreatment;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Date;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import org.apache.log4j.Logger;

import com.core.utils.ConnectionBroker;
import com.core.utils.ContantsUtils;
import com.core.utils.DBUtils;
import com.core.utils.DbHelper;
import com.core.utils.Helper;
import com.core.utils.StringUtils;
import com.db2.utils.Db2Helper;
import com.oracle.utils.OracleHelper;
import com.zhhr.dao.BaseInfoMapper;
import com.zhhr.dao.ScanResultsMapper;
import com.zhhr.dao.TableColumnsTaskMapper;
import com.zhhr.dao.TableTaskMapper;
import com.zhhr.dao.TemplateRelationMapper;
import com.zhhr.entity.ApplyCol;
import com.zhhr.entity.ScanResults;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.TableColumnsTask;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.entity.Users;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.SpringUtil;
import com.zhhr.util.UUIDUtil;

public class Db2ToFilePretreatThread implements Runnable {

	Logger logger = Logger.getLogger(Db2ToFilePretreatThread.class);

	Task task = null;
	String sourceOwner = null;
	String targetOwner = null;
	SourceTargetDef sourceDef = null;
	SourceTargetDef targetDef = null;
	Users users = null;
	Map<String,String> registerThreadStatusMap  = null;
	
	Helper helper = new Helper();

	String sourceDataBaseType = null; // 源链接类型
	String targetDataBaseType = null; // 目标链接类型
	private int threadCount;
	TableTask table;
	private boolean flag = false;
	//获取MS脱敏方式参数
	String dealModel = null;//脱敏模式--预处理
	
	public Db2ToFilePretreatThread(int threadCount,Task task, String sourceOwner, String targetOwner,
			SourceTargetDef sourceDef, SourceTargetDef targetDef,TableTask table, Users users,String dealModel,boolean flag) {
		this.task = task;
		this.sourceOwner = sourceOwner;
		this.targetOwner = targetOwner;
		this.sourceDef = sourceDef;
		this.targetDef = targetDef;
		this.table = table;
		this.users = users;
		this.threadCount =threadCount;
		
		this.sourceDataBaseType = sourceDef.getDataBase();
		if(!ContantsUtils.MASKING_TYPE_LOCALDB.equalsIgnoreCase(task.getTaskType())){//不是本地脱敏
			this.targetDataBaseType = targetDef.getDataBase();
		}
		this.dealModel = dealModel;
		this.flag = flag;
	}

	public Connection getDbConnection(String sourceTargetId) {
		ConnectionBroker cb = new ConnectionBroker();
		Connection conn = null;
		try {
			if("ORACLE".equalsIgnoreCase(sourceDataBaseType)){
				conn = cb.makeOracleConnection(sourceTargetId);
			}
			else if("DB2".equalsIgnoreCase(sourceDataBaseType)){
				conn = cb.makeDB2Connection(sourceTargetId);
			}
			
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
			mask_value = "3"; // 小表  <1  分页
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
		String tableOwner = this.table.getTableOwner();
		String sourceTable = this.table.getTableName();
		String targetTable = sourceTable;
		
		String version = "";
		if("DB2".equalsIgnoreCase(sourceDef.getDataBase())){
			version = Db2Helper.getDB2Version(sourceConn);   
		}
		
		try {
			int taskNo = 1;
			Date date = new Date();
			if (!version.contains("v8") && isPartition(sourceConn, tableOwner, sourceTable)) {
				table.setMaskWay("2");//2=分区
				table.setPartitionTable("Y");//分区表Y是；N不是
			} else {
				table.setMaskWay("3");
				table.setPartitionTable("N");
			}
			
			//DB2(v8)版本全部分页
			if("DB2".equalsIgnoreCase(sourceDef.getDataBase()) && version.contains("v8")){
				table.setMaskWay("1");
			}

			// 添加表任务
			if(!flag){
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
				table.setTargetTableOwner(targetOwner);
			}
			table.setTargetTableName(sourceTable+targetDef.getFileSuffix());// 目标表和源表名称一样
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
			table.setBussineType(getBussineTypeTable(srm, this.task
					.getScanTaskId(), tableOwner, sourceTable));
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
				
			//excle导入的用户下某个表的所有字段--MS模式预处理使用
			List<ApplyCol> colList = null;
			try{
				st_column = sourceConn.createStatement();
				rs_column = st_column.executeQuery(sql_column);
				
				//如果为MS脱敏使用--非重名表的所有字段
				if("MSMODEL".equals(dealModel)){
					BaseInfoMapper baseInfoMapper = (BaseInfoMapper) SpringUtil.getBean("baseInfoMapper");
					colList = baseInfoMapper.getApplyColByTable(this.task.getTaskName(),table.getTableName(),table.getTableOwner());
					while (rs_column.next()) {
//						int columnId = rs_column.getInt("COLUMN_ID");
						String columnName = rs_column.getString("COLUMN_NAME");
						String dataType = rs_column.getString("DATA_TYPE");
						dataLength = rs_column.getInt("DATA_LENGTH");
						String nullable = rs_column.getString("NULLABLE");
						String pk_column = rs_column.getString("pk_column");
						
						for(Iterator it = colList.iterator();it.hasNext();){
							ApplyCol applyCol = (ApplyCol)it.next();
							String columnName1 = applyCol.getCode();
							if(columnName!=null&&columnName1!=null){
								if(columnName.equals(columnName1)){
									// 添加列任务
									TableColumnsTask column = new TableColumnsTask();
									column.setColumnId(UUIDUtil.getUUID());
									if("DB2".equalsIgnoreCase(this.sourceDataBaseType.toUpperCase())){
										//DB2查出列序号从0开始，转换从1开始
//										++columnId;
										column.setAttribute1(rs_column.getString("CODEPAGE"));//DB2 CODEPAGE
									}
									int columnId = Integer.valueOf(applyCol.getDataRule());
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
							}
						
						}
					}
				}else{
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

						tctm.insertSelective(column);

					}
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
				if("ORACLE".equalsIgnoreCase(this.sourceDataBaseType)){//oracle本地脱敏
					String tableTmp = StringUtils.getTmpTableName(table.getTableOwner(), table.getTableName(), 30);
					creatSql=OracleHelper.getLocalCreateTableSqlByDatebase(sourceConn, table.getTableOwner(), table.getTableName(), tableTmp);
					if(null!=this.task.getTgtTmpTableSpace() && !this.task.getTgtTmpTableSpace().trim().equals("")){
						creatSql = creatSql +" tablespace "+this.task.getTgtTmpTableSpace();
					}
				}else{//"DB2"本地脱敏
					/*creatSql=Db2Helper.getCreateSqlByDatabaseMetaData(sourceConn, table.getTableOwner(), table.getTableName(), 
							table.getTableOwner(), table.getTableName()+"_HRTMP");
					if(null!=this.task.getTgtTmpTableSpace() && !this.task.getTgtTmpTableSpace().trim().equals("")){
						creatSql = creatSql +" in "+this.task.getTgtTmpTableSpace();
					}*/
					
				}
			}else{//库到库
				if("ORACLE".equalsIgnoreCase(this.sourceDataBaseType)){//oracle
					creatSql = DbHelper.getCreateTableSqlByDbType(
							sourceConn, sourceOwner, sourceTable, targetOwner,
							targetTable, this.sourceDataBaseType,this.task.getTgtTmpTableSpace());
				}else{//DB2
					
					if(version.contains("v8")){
						creatSql=Db2Helper.getCreateSqlByDatabaseMetaData2(sourceConn, sourceOwner, table.getTableName(), 
								"$SCHEMA", table.getTableName(),"");
					}else{
						creatSql = Db2Helper.getCreateSqlByDatabaseMetaData(sourceConn, sourceOwner, table.getTableName(), 
								"$SCHEMA", table.getTableName(),"");
					}
				}
			}
			table.setCreateTableSql(creatSql);
			if(flag){
				ttm.updateByPrimaryKeySelective(table);
			}else{
				ttm.insertSelective(table);
			}
			logger.info(this.sourceOwner+"预处理线程"+this.threadCount+sourceTable+"预处理完成!");
		} catch (SQLException e) {
			logger.info(e.getSQLState()+"语句执行错误:"+e.getMessage());
			e.printStackTrace();
		} catch (Exception e) {
			logger.info(e.getMessage());
			e.printStackTrace();
		}  finally {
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
				  sql_table_bytes = sql_table_bytes +" AND ( tabname " +tableSql+") group by tabname";
				  System.out.println(sql_table_bytes);
			//sql_table_bytes = " SELECT TABNAME,SUM(DATA_OBJECT_P_SIZE) FROM TABLE (SYSPROC.ADMIN_GET_TAB_INFO('EBANK5','PB_NETLNPRD_SIGNINF'))AS T GROUP BY TABNAME "	;	  
			logger.info("获取数据库表信息中,时间会比较长,请稍等...sql_table_bytes=:"+sql_table_bytes);
			return DBUtils.queryLongMap(sql_table_bytes, sourceConn);
			

	}
	
	

}
