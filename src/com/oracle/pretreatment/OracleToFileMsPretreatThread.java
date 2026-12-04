package com.oracle.pretreatment;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Date;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import org.apache.log4j.Logger;

import com.core.mask.TaskManager;
import com.core.utils.ConnectionBroker;
import com.core.utils.ContantsUtils;
import com.core.utils.DBUtils;
import com.core.utils.DbHelper;
import com.core.utils.Helper;
import com.core.utils.StringUtils;
import com.db2.utils.Db2Helper;
import com.oracle.utils.OracleHelper;
import com.zhhr.dao.BaseInfoMapper;
import com.zhhr.dao.MsTableColumnsTaskMapper;
import com.zhhr.dao.MsTableTaskMapper;
import com.zhhr.dao.ParametersMapper;
import com.zhhr.dao.ScanResultsMapper;
import com.zhhr.dao.TableColumnsTaskMapper;
import com.zhhr.dao.TableTaskMapper;
import com.zhhr.dao.TemplateRelationMapper;
import com.zhhr.entity.ApplyCol;
import com.zhhr.entity.MsTableColumnsTask;
import com.zhhr.entity.MsTableTask;
import com.zhhr.entity.ScanResults;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.TableColumnsTask;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.entity.Users;
import com.zhhr.util.SpringUtil;
import com.zhhr.util.UUIDUtil;

public class OracleToFileMsPretreatThread implements Runnable {

	Logger logger = Logger.getLogger(OracleToFileMsPretreatThread.class);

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
	TableTask table;
	MsTableTask mtable;
	List colList;
	Map<String, String> trMaps;
	Map<String, String> trMapss;
	
	public OracleToFileMsPretreatThread(int threadCount,Task task, String sourceOwner, String targetOwner,
			SourceTargetDef sourceDef, SourceTargetDef targetDef,TableTask table, Users users,List colList,Map<String, String> trMaps,Map<String, String> trMapss) {
		
		this.task = task;
		this.sourceOwner = sourceOwner;
		this.targetOwner = targetOwner;
		this.sourceDef = sourceDef;
		this.targetDef = targetDef;
		this.table = table;
		this.users = users;
		this.threadCount =threadCount;
		this.colList = colList;
		this.sourceDataBaseType = sourceDef.getDataBase();
		this.trMaps = trMaps;//根据elementName取elementId
		this.trMapss = trMapss;//根据elementName取securityRuleId
		if(!ContantsUtils.MASKING_TYPE_LOCALDB.equalsIgnoreCase(task.getTaskType())){//不是本地脱敏
			this.targetDataBaseType = targetDef.getDataBase();
		}
	}

	public Connection getOracleConnection(String sourceTargetId) {
		ConnectionBroker cb = new ConnectionBroker();
		Connection conn = null;
		try {
				conn = cb.makeOracleConnection(sourceTargetId);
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
		String part_sql = null;
		try {
			Statement st = sourceConn.createStatement();
			part_sql = helper.getSqlByActivityKey(this.sourceDataBaseType.toUpperCase(),"CHK_PARTITION_TABLE");
			part_sql = part_sql.replace("$OWNER", sourceOwner).replace("$TABLENAME", sourceTable);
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
			logger.info(e.getSQLState()+"语句执行错误:"+e.getMessage());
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
			logger.info(e.getSQLState()+"语句执行错误:"+e.getMessage());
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
	public String getDefaultMaskWay(long bytes) {
		long megabyte = bytes / 1024 / 1024;
		String mask_value = "";

		ParametersMapper parametersMapper = (ParametersMapper) SpringUtil.getBean("parametersMapper");
		String SMALL_SIZE = (String)parametersMapper.getValueByCode(this.sourceDataBaseType.toUpperCase()+"_SMALL_SIZE");
		String BIG_SIZE = (String)parametersMapper.getValueByCode(this.sourceDataBaseType.toUpperCase()+"_MID_SIZE");
		String HUGE_SIZE = (String)parametersMapper.getValueByCode(this.sourceDataBaseType.toUpperCase()+"_LARGE_SIZE");
		if (megabyte < Long.parseLong(SMALL_SIZE.replace("<",""))*1024) {
			mask_value = "1"; // 小表  <1  分页
		} else if (megabyte >= Long.parseLong(BIG_SIZE.split(",")[0].replace("[",""))*1024 && megabyte < Long.parseLong(BIG_SIZE.split(",")[1].replace(")", ""))*1024) {
			mask_value = "1"; // 大表  [1,10)  export_load
		} else if (megabyte >= Long.parseLong(HUGE_SIZE.replace(">=",""))*1024) {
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
		//所有查询字段
		Map<String, String> colnameMap = new HashMap<String, String>();
		//所有字段maskrule
		Map<String, String> colmaskruleMap = new HashMap<String, String>();
		for(Iterator itc= colList.iterator();itc.hasNext();){
			ApplyCol ac = (ApplyCol)itc.next();
			colnameMap.put(ac.getCode(), ac.getCode());
			colmaskruleMap.put(ac.getCode(), ac.getMaskRule());
		}				
		
		BaseInfoMapper baseInfoMapper = (BaseInfoMapper) SpringUtil.getBean("baseInfoMapper");
		MsTableTaskMapper ttm = (MsTableTaskMapper) SpringUtil
				.getBean("msTableTaskMapper");
		MsTableColumnsTaskMapper tctm = (MsTableColumnsTaskMapper) SpringUtil
				.getBean("msTableColumnsTaskMapper");
		ScanResultsMapper srm = (ScanResultsMapper) SpringUtil
				.getBean("scanResultsMapper");
		TemplateRelationMapper trm = (TemplateRelationMapper) SpringUtil
				.getBean("templateRelationMapper");
		Connection sourceConn = getOracleConnection(sourceDef.getSourceTargetId());
		
		String tableOwner = this.table.getTableOwner();
		String sourceTable = this.table.getTableName();
		String targetTable = sourceTable;
		try {
			int taskNo = 1;
			mtable = new MsTableTask();
			Date date = new Date();
			if (isPartition(sourceConn, tableOwner, sourceTable)) {
				mtable.setMaskWay("2");//2=分区
				mtable.setPartitionTable("Y");//分区表Y是；N不是
			} else {
				mtable.setMaskWay(getDefaultMaskWay(table.getStoreSize()));
				mtable.setPartitionTable("N");
			}
			// 添加表任务
			mtable.setTableId(table.getTableId());
			
			mtable.setStoreSize(table.getStoreSize());// 存储大小(字节)
			mtable.setTableName(table.getTableName());// 表名
			mtable.setTableOwner(table.getTableOwner());// 表OWNER
			mtable.setSourceCount(table.getSourceCount());// 行数
//			mtable.setLastAnalyzed(table.getLastAnalyzed());// 分析日期
			mtable.setLastAnalyzed(new Date());// 分析日期
			mtable.setAttribute6(table.getAttribute6());//MS_APPLY_TABLE id号
			
			mtable.setTableNo((taskNo++) + "");
			mtable.setTaskId(this.task.getId());
			mtable.setSourceId(this.sourceDef.getSourceTargetId());
			mtable.setTargetId(this.targetDef.getSourceTargetId());
			mtable.setTableOwner(sourceOwner);
			mtable.setTargetTableOwner(targetOwner);
			mtable.setTargetTableName(sourceTable+targetDef.getFileSuffix());// 目标表和源表名称一样
			mtable.setSeqLevel(5);// 默认优先级
			mtable.setStatus(2);// 2=预处理完成;
			mtable.setThreadCount(this.task.getThreadCount());// 线程数取任务的线程数
			mtable.setCreatedBy(users.getUserId());
			mtable.setCreationDate(date);
			mtable.setSplitNumber(DbHelper.getDefaultPagingNumRW(sourceDataBaseType));// 分页数
			mtable.setSubmitNumber(DbHelper.getDefaultSubmitNumRW(sourceDataBaseType));// 提交数
			mtable.setRebuildTarget(task.getRebuildTarget());//重建目标表
			mtable.setDropTmp(task.getDropTmp());//是否删除临时表
			mtable.setIsSysCount(task.getIsSysCount());//数据量是否来自系统表
			mtable.setSkipDirtyData(task.getSkipDirtyData());
			if(table.getBussineType()==null||"".equals((table.getBussineType()).trim())){
				mtable.setBussineType(getBussineTypeTable(srm, this.task.getScanTaskId(), tableOwner, sourceTable));
			}else {
				mtable.setBussineType(table.getBussineType());
			}
			mtable.setExecuteCondition(table.getExecuteCondition());
			if(1==this.task.getExecuteType()){  //(执行类型：1只执行脱敏；2脱敏加迁移)  
				//只执行脱敏时，迁移表设置为禁用
				mtable.setDisableStatus("MOVE".equalsIgnoreCase(table.getBussineType()) ? 1 : 0);
			}else{
				mtable.setDisableStatus(0);   //禁用状态：0启用1禁用  
			}
			
			
			/*
			 * select a.column_id,a.column_name,a.data_type,a.data_length,a.nullable,b.column_name pk_column from 
( select  COLUMN_ID,COLUMN_NAME,DATA_TYPE,DATA_LENGTH,NULLABLE from all_tab_columns where OWNER='$OWNER' 
and TABLE_NAME='$TABLENAME'order by COLUMN_ID asc ) a left join( select column_name from all_cons_columns where OWNER='$OWNER'
 and TABLE_NAME='$TABLENAME' and constraint_name in( select constraint_name from all_constraints where OWNER='$OWNER' 
 and TABLE_NAME='$TABLENAME' and constraint_type ='P') ) b on a.COLUMN_NAME=b.column_name 
			 */
			String sql_column ="select a.column_id,a.column_name,a.data_type,a.data_length,a.nullable,b.column_name pk_column from  ( select  COLUMN_ID,COLUMN_NAME,DATA_TYPE,DATA_LENGTH,NULLABLE from all_tab_columns where OWNER='$OWNER' and TABLE_NAME='$TABLENAME'order by COLUMN_ID asc ) a left join( select column_name from all_cons_columns where OWNER='$OWNER' and TABLE_NAME='$TABLENAME' and constraint_name in( select constraint_name from all_constraints where OWNER='$OWNER'  and TABLE_NAME='$TABLENAME' and constraint_type ='P') ) b on a.COLUMN_NAME=b.column_name ";
			sql_column = sql_column.replace("$OWNER", sourceOwner).replace("$TABLENAME", sourceTable);
			
			int dataLength = 0;
			
			Statement st_column =null;
			ResultSet rs_column =null;
			try{
				st_column = sourceConn.createStatement();
				rs_column = st_column.executeQuery(sql_column);
				int columnId_new = 0;
				while (rs_column.next()) {
					String columnName = rs_column.getString("COLUMN_NAME");
					++columnId_new;
					int columnId = columnId_new;
					String dataType = rs_column.getString("DATA_TYPE");
					dataLength = rs_column.getInt("DATA_LENGTH");
					String nullable = rs_column.getString("NULLABLE");
					String pk_column = rs_column.getString("pk_column");
					MsTableColumnsTask mcolumn = new MsTableColumnsTask();
					mcolumn.setColumnId(UUIDUtil.getUUID());
					mcolumn.setSeq(columnId);//数据库列序号
					mcolumn.setTableId(table.getTableId());
					mcolumn.setColumnName(columnName);
					mcolumn.setDataType(dataType);
					mcolumn.setPkFlag(null == pk_column ? "N" : "Y");// 是否为主键
					mcolumn.setDataLength(dataLength);
					mcolumn.setNullable(nullable);
					mcolumn.setCreatedBy(users.getUserId());
					mcolumn.setCreationDate(date);
					mcolumn.setSynTag("N");
					if(colnameMap.get(columnName)!=null){//大小写必须一直
						mcolumn.setDisableStatus(0);
					}else{
						mcolumn.setDisableStatus(1);
					}
//					String element_id = getBussineTypeColumn(srm, this.task.getScanTaskId(), tableOwner, sourceTable,columnName);
					String element_id = trMaps.get(colmaskruleMap.get(columnName));
					if (null != element_id) {
						mcolumn.setElementId(element_id);
						mcolumn.setBussineType("MASKING");
//						Map<String, String> map = trm.getSecurityRuleIdByElementId(this.task.getTemplateId(), element_id);
						mcolumn.setSecurityRuleId(trMapss.get(colmaskruleMap.get(columnName)));// 算法id
					}
					tctm.insertSelective(mcolumn);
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
				}else{//库到文件
					if("ORACLE".equalsIgnoreCase(this.sourceDataBaseType)){//oracle
						creatSql = DbHelper.getCreateTableSqlByDbType(
								sourceConn, sourceOwner, sourceTable, "$SCHEMA",
								targetTable, this.sourceDataBaseType,"");
					}else{//DB2
						creatSql = Db2Helper.getCreateSqlByDatabaseMetaData(sourceConn, sourceOwner, table.getTableName(), 
								"$SCHEMA", table.getTableName(),"");
						
					}
				}
				mtable.setCreateTableSql(creatSql);
				ttm.insertSelective(mtable);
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
			logger.info(this.sourceOwner+"预处理线程"+this.threadCount+sourceTable+"预处理完成!");
		} catch (SQLException e) {
			logger.info(e.getSQLState()+"语句执行错误:"+e.getMessage());
			e.printStackTrace();
		} finally {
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

}
