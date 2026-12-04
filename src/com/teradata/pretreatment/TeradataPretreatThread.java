package com.teradata.pretreatment;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Date;
import java.util.List;
import java.util.Map;

import org.apache.log4j.Logger;

import com.core.mask.TaskManager;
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
/**
 * 1.与teradata 建立连接
 * 2.判断是否是分区表
 * @author zhangxiaoshan
 *
 */
public class TeradataPretreatThread implements Runnable {
	
	Logger logger = Logger.getLogger(TeradataPretreatThread.class);
	Task task = null;
	String sourceOwner = null;
	String targetOwner = null;
	SourceTargetDef sourceDef = null;
	SourceTargetDef targetDef = null;
	Users users = null;
	Helper helper = new Helper();
	String sourceDataBaseType = null; // 源链接类型
	String targetDataBaseType = null; // 目标链接类型
	int threadCount;
	TableTask table;
	Map<String,String> registerThreadStatusMap  = null;
	private boolean flag = false;
	/**
	 * 无参构造函数
	 */
	public TeradataPretreatThread(){
		
	}
	
	/**
	 * 第一版中用的构造函数
	 * @param threadCount
	 * @param task
	 * @param sourceOwner
	 * @param targetOwner
	 * @param sourceDef
	 * @param targetDef
	 * @param users
	 */
	public TeradataPretreatThread(int threadCount,Task task, String sourceOwner, String targetOwner,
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
	
	public TeradataPretreatThread(int i, Task task, String sourceTabowner,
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
	 * 与teradata建立连接
	 * 返回Connection
	 * @param sourceTargetId
	 * @return conn
	 */
	public Connection getDbConnection(String sourceTargetId){
		Connection conn = null;
		ConnectionBroker connB = new ConnectionBroker();
		try {
			conn = connB.makeTeradataConnection(sourceTargetId);
		} catch (Exception e) {
			e.printStackTrace();
		}
		return conn;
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
			
			String tempTable = "";
			if(ContantsUtils.MASKING_TYPE_LOCALDB.equalsIgnoreCase(task
					.getTaskType())){
				tempTable = StringUtils.getOtherDBTmpTableName("Teradata",sourceOwner, srcTableName, 30);
			}else{
				tempTable = targetOwner + "." + tgtTableName;
			}
			
		    Statement st = null;
		    ResultSet rst = null;
			String sql ="show table "+sourceOwner+"."+srcTableName;
			try{
				st = srcCon.createStatement();
				rst = st.executeQuery(sql);
				if(rst.next()){
					String CreateSql = rst.getString(1);
					CreateSql = CreateSql.replace(sourceOwner+"."+srcTableName, tempTable);
					return CreateSql;
				}
				return null;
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


	public void run() {
		logger.info(this.sourceOwner+"预处理线程"+this.threadCount+"开始!");
		if(!flag){
			TaskManager.updateTaskStartDate(this.task.getId(), new Date());
		}
		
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
			table.setSeqLevel(5);// 默认优先级
			table.setStatus(2);// 2=预处理完成;
			//table.setMaskWay("1");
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
			//String sql_column = " select    ORDINAL_POSITION column_id,COLUMN_NAME,DATA_TYPE,CHARACTER_MAXIMUM_LENGTH data_length ,IS_NULLABLE nullable,COLUMN_KEY pk_column  from INFORMATION_SCHEMA.COLUMNS  where   TABLE_SCHEMA='$OWNER' and   TABLE_NAME='$TABLENAME'";
			//String sql_column = "select    ORDINAL_POSITION column_id,COLUMN_NAME,DATA_TYPE, COLUMN_TYPE data_length,IS_NULLABLE nullable,COLUMN_KEY pk_column  from INFORMATION_SCHEMA.COLUMNS  where   TABLE_SCHEMA='$OWNER' and   TABLE_NAME='$TABLENAME' ";
			sql_column = sql_column.replace("$OWNER", sourceOwner);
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
					long tempDataLength = rs_column.getLong("DATA_LENGTH");
					dataLength = new Long(tempDataLength).intValue();
					String nullable = rs_column.getString("NULLABLE");
					String pk_column = rs_column.getString("pk_column");
					// 添加列任务
					TableColumnsTask column = new TableColumnsTask();
					column.setColumnId(UUIDUtil.getUUID());
					column.setSeq(columnId);//数据库列序号
					column.setTableId(table.getTableId());
					column.setColumnName(columnName);
					column.setDataType(dataType);
					column.setPkFlag("PRI".equals(pk_column) ? "Y" : "N");// 是否为主键
					
					column.setDataLength(dataLength);
					column.setNullable("Y".equals(nullable) ? "Y" : "N");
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
			if(task.getTaskType().equalsIgnoreCase("DB_TO_FILE")){
				creatSql = getCreateTableSqlByDatebase(sourceConn, sourceOwner.trim(), table.getTableName().trim(),"$SCHEMA", table.getTableName().trim());
			}else{
				creatSql = getCreateTableSqlByDatebase(sourceConn, sourceOwner.trim(), table.getTableName().trim(),table.getTargetTableOwner(), table.getTableName());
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
				String  tableOwnerAndName = new String();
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

}
