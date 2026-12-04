package com.mysql.pretreatment;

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
import java.util.Map.Entry;

import org.apache.log4j.Logger;

import com.core.mask.TaskManager;
import com.core.utils.ConnectionBroker;
import com.core.utils.ContantsUtils;
import com.core.utils.DBUtils;
import com.core.utils.DbHelper;
import com.core.utils.FileUtils;
import com.core.utils.Helper;
import com.core.utils.StringUtils;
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
/**
 * 1.与myslq 建立连接
 * 2.判断是否是分区表
 * @author zhangxiaoshan
 *
 */
public class MysqlPretreatThread implements Runnable {
	
	Logger logger = Logger.getLogger(MysqlPretreatThread.class);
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
	//获取MS脱敏方式参数
	private static String dealModel = ParamUtil.paramMap.get("SYSTEM_DEAL_MODEL");//脱敏模式--预处理
	/**
	 * 无参构造函数
	 */
	public MysqlPretreatThread(){
		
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
	public MysqlPretreatThread(int threadCount,Task task, String sourceOwner, String targetOwner,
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
	
	public MysqlPretreatThread(int i, Task task, String sourceTabowner,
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
	 * 与mysql建立连接
	 * 返回Connection
	 * @param sourceTargetId
	 * @return conn
	 */
	public Connection getDbConnection(String sourceTargetId){
		Connection conn = null;
		ConnectionBroker connB = new ConnectionBroker();
		try {
			conn = connB.makeMysqlConnection(sourceTargetId);
		} catch (Exception e) {
			e.printStackTrace();
		}
		return conn;
	}
	
	/**
	 * 根据 逻辑用户和表名称 查询mysql系统表
	 * 判断表是否为分区表
	 * @param sourceConn
	 * @param sourceOwner
	 * @param sourceTable
	 * @return
	 */
	public boolean isPartition(Connection sourceConn, String sourceOwner,String sourceTable){
		boolean flag = false;
		try {
			Statement st = sourceConn.createStatement();
			String isPartitionSql = helper.getSqlByActivityKey(this.sourceDataBaseType, "CHK_PARTITION_TABLE");
			//String isPartitionSql =" select count(*) num from INFORMATION_SCHEMA.PARTITIONS where TABLE_SCHEMA='$OWNER' and TABLE_NAME ='$TABLENAME' ";

			isPartitionSql = isPartitionSql.replace("$OWNER", sourceOwner).replace("$TABLENAME", sourceTable);
			// 结果集中大于1 则 说明该表为分区表
			ResultSet rs = st.executeQuery(isPartitionSql);
			if(null!=rs&&rs.next()){
				int partitionAmount = rs.getInt(1);
				if(partitionAmount>1){
					flag = true;
				}
			}
		} catch (SQLException e) {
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
	public Map<String,Long> getTableBytesMapByOwner(Connection sourceConn, String tableOwner,String sourceDataBase,String tableSql) throws SQLException {
		String sql_table_bytes = helper.getSqlByActivityKey(this.sourceDataBaseType.toUpperCase(),"GET_TABLE_BYTES_BY_OWNER");
		sql_table_bytes = sql_table_bytes.replace("$OWNER", sourceOwner);
	    sql_table_bytes = sql_table_bytes +" AND ( TABLE_NAME " +tableSql+")";  
		logger.info("获取数据库表信息中,时间会比较长,请稍等...sql_table_bytes=:"+sql_table_bytes);
		return DBUtils.queryLongMap(sql_table_bytes, sourceConn);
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
		
		String SMALL_SIZE =ParamUtil.getParamValue(this.sourceDataBaseType.toUpperCase()+"_SMALL_SIZE"); //MYSQL_SMALL_SIZE
		String BIG_SIZE = ParamUtil.getParamValue(this.sourceDataBaseType.toUpperCase()+"_MID_SIZE");//MYSQL_MID_SIZE
		String HUGE_SIZE = ParamUtil.getParamValue(this.sourceDataBaseType.toUpperCase()+"_LARGE_SIZE");//MYSQL_LARGE_SIZE

		if (megabyte < Long.parseLong(SMALL_SIZE)*1024) {
			mask_value = "1"; // 小表  <1  分页
		} else if (megabyte >= Long.parseLong(BIG_SIZE.split(",")[0].replace("[",""))*1024 && megabyte < Long.parseLong(BIG_SIZE.split(",")[1].replace(")", ""))*1024) {
			mask_value = "1"; // 大表  [1,10)  export_load
		} else if (megabyte >= Long.parseLong(HUGE_SIZE)*1024) {
			mask_value = "1";// 超级大表  >=10  export_load
		} 
		return mask_value;
	}
	/**
	 * 根据字节数和系统参数判断表为 大 ，中，小，表
	 * @param bytes
	 * @return
	 */
	public String getDefaultMaskWay(long bytes) {
		long megabyte = bytes / 1024 / 1024;
		String mask_value = "";
		
		String SMALL_SIZE =ParamUtil.getParamValue(this.sourceDataBaseType.toUpperCase()+"_SMALL_SIZE"); //(String)parametersMapper.getValueByCode(this.sourceDataBaseType.toUpperCase()+"_SMALL_SIZE");
		String BIG_SIZE = ParamUtil.getParamValue(this.sourceDataBaseType.toUpperCase()+"_MID_SIZE");
		String HUGE_SIZE = ParamUtil.getParamValue(this.sourceDataBaseType.toUpperCase()+"_LARGE_SIZE");
		
		String mysql_path = ParamUtil.getParamValue("MYSQL_PATH");
		
		if (megabyte < Long.parseLong(SMALL_SIZE)*1024) {
			mask_value = "1"; // 小表  <1  分页
		} else if (megabyte >= Long.parseLong(BIG_SIZE.split(",")[0].replace("[",""))*1024 && megabyte < Long.parseLong(BIG_SIZE.split(",")[1].replace(")", ""))*1024) {
			mask_value = "1"; // 大表  [1,10)  export_load
			
			if(FileUtils.isDirectory(mysql_path)){
				mask_value = "5";
			}
			
		} else if (megabyte >= Long.parseLong(HUGE_SIZE)*1024) {
			//mask_value = "1";// 超级大表  >=10  export_load
			
			if(FileUtils.isDirectory(mysql_path)){
				mask_value = "5";
			}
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
			String tempTable = "";
			if(ContantsUtils.MASKING_TYPE_LOCALDB.equalsIgnoreCase(task
					.getTaskType())){
				tempTable = StringUtils.getOtherDBTmpTableName("MYSQL",sourceOwner, srcTableName, 64);
			}else{
				tempTable ="`"+ targetOwner + "`.`" + tgtTableName+"`";
			}
			
		    Statement st = null;
		    ResultSet rst = null;
			String sql ="select    ORDINAL_POSITION column_id,COLUMN_NAME,DATA_TYPE, COLUMN_TYPE data_length,IS_NULLABLE nullable,COLUMN_KEY pk_column  from INFORMATION_SCHEMA.COLUMNS  where   TABLE_SCHEMA= '"+sourceOwner+ "' and   TABLE_NAME='"+srcTableName+ "' order by ORDINAL_POSITION";
			String sql_pre_uni = "SELECT a.CONSTRAINT_NAME,a.COLUMN_NAME,b.CONSTRAINT_TYPE FROM " +
					"information_schema.KEY_COLUMN_USAGE a,information_schema.TABLE_CONSTRAINTS b " +
					"WHERE a.TABLE_SCHEMA=b.TABLE_SCHEMA and a.TABLE_NAME=b.TABLE_NAME AND " +
					"a.CONSTRAINT_NAME=b.CONSTRAINT_NAME and " +
					"a.TABLE_SCHEMA='"+sourceOwner+"'  AND a.TABLE_NAME='"+srcTableName+"'";
			try {
				strBuf.append("CREATE TABLE  ").append(tempTable).append("(").toString();
				st = srcCon.createStatement();
				rst = st.executeQuery(sql);
				while(null!=rst&&rst.next()){
					String columnType = rst.getString("DATA_TYPE");
					String columnName = rst.getString("COLUMN_NAME"); //获取指定列的列名称
					String columnTypeName =rst.getString("data_length"); //返回指定列的数据类型在数据源中的名称。它的返回值是一个String对象；
					if("timestamp".equalsIgnoreCase(columnType)){
						columnTypeName += " DEFAULT CURRENT_"+columnTypeName;
					}
					strBuf.append("`").append(columnName).append("`").append("  ").append(columnTypeName).append(",");
				}
				strBuf.append(")");
				String createTableSql = strBuf.toString().replace(",)", ")；");
				//查询主键,索引
				rst = st.executeQuery(sql_pre_uni);
				StringBuilder sql2 = new StringBuilder();
				Map<String,String> uniques = new HashMap<String, String>();
				Map<String,String> priKeys = new HashMap<String, String>();
				while(null!=rst && rst.next()){
					String constraintType = rst.getString("CONSTRAINT_TYPE");
					String constraintName = rst.getString("CONSTRAINT_NAME");
					if("PRIMARY KEY".equalsIgnoreCase(constraintType)){//主键
						if(priKeys.containsKey(constraintName)){
							String priKey = priKeys.get(constraintName)+","+rst.getString("COLUMN_NAME");
							priKeys.put(constraintName, priKey);
						}else{
							priKeys.put(constraintName, rst.getString("COLUMN_NAME"));
						}
					}else if("UNIQUE".equalsIgnoreCase(constraintType)){//唯一索引
						if(uniques.containsKey(constraintName)){
							String unique = uniques.get(constraintName)+","+rst.getString("COLUMN_NAME");
							uniques.put(constraintName, unique);
						}else{
							uniques.put(constraintName, rst.getString("COLUMN_NAME"));
						}
					}else{
						//外键,不做处理
					}
				}
				if(null != priKeys&&priKeys.size()>0){//主键
					for (Entry<String, String> pri_sql : priKeys.entrySet()) {
						sql2.append("ALTER TABLE ").append(tempTable).
						append(" ADD PRIMARY KEY (").append(pri_sql.getValue()).append(")；");
					}
				}
				if(null != uniques&&uniques.size()>0){//拼接索引sql
					for (Entry<String, String> uni_sql : uniques.entrySet()) {
						sql2.append("ALTER TABLE ").append(tempTable).append(" ADD UNIQUE ")
						.append(uni_sql.getKey()).append("(").append(uni_sql.getValue()).append(")；");
					}
				}
				
				
				StringBuffer index_sql = new StringBuffer();
				
				index_sql.append("SELECT index_name,GROUP_CONCAT(column_name) as column_names FROM information_schema.STATISTICS where table_name='");
				index_sql.append(srcTableName);
				index_sql.append("' and table_schema='");
				index_sql.append(sourceOwner);
				index_sql.append("' and non_unique=1 group by index_name");
				

				List<LinkedHashMap<String,String>> index_list = DBUtils.queryListMap(index_sql.toString(), srcCon);
				String indexs = "";
				if(null!=index_list && index_list.size()>=1){
				
					for(Map map:index_list){
						
						indexs = indexs +"ALTER TABLE "+tempTable+" ADD INDEX "+map.get("index_name") +" ("+map.get("column_names")+")；";
						
					}
					
				}
				
				
				
				
				logger.info("建表语句:"+createTableSql+sql2.toString()+indexs);
				return createTableSql+sql2.toString()+indexs;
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
			table.setAttribute7(ContantsUtils.SERVERIP_TEMPORARY_STATE);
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
			//excle导入的用户下某个表的所有字段--MS模式预处理使用
			List<ApplyCol> colList = null;
			try{	   
				   
				st_column = sourceConn.createStatement();
				rs_column = st_column.executeQuery(sql_column);
				
				int dataLength = 0;
				//如果为MS脱敏使用--非重名表的所有字段
				if("MSMODEL".equals(dealModel)){
					BaseInfoMapper baseInfoMapper = (BaseInfoMapper) SpringUtil.getBean("baseInfoMapper");
					colList = baseInfoMapper.getApplyColByTable(this.task.getTaskName(),table.getTableName(),table.getTableOwner());
					while (rs_column.next()) {
//						int columnId = rs_column.getInt("COLUMN_ID");
						String columnName = rs_column.getString("COLUMN_NAME");
						String dataType = rs_column.getString("DATA_TYPE");
						long tempDataLength = rs_column.getLong("DATA_LENGTH");
						dataLength = new Long(tempDataLength).intValue();
						String nullable = rs_column.getString("NULLABLE");
						String pk_column = rs_column.getString("pk_column");
						for(Iterator it = colList.iterator();it.hasNext();){
							ApplyCol applyCol = (ApplyCol)it.next();
							String columnName1 = applyCol.getCode();
							if(columnName!=null&&columnName1!=null){
								if(columnName.equals(columnName1)){
									int columnId = Integer.valueOf(applyCol.getDataRule());
									// 添加列任务
									TableColumnsTask column = new TableColumnsTask();
									column.setColumnId(UUIDUtil.getUUID());
									column.setSeq(columnId);//数据库列序号
									column.setTableId(table.getTableId());
									column.setColumnName(columnName);
									column.setDataType(dataType);
									column.setPkFlag("PRI".equals(pk_column) ? "Y" : "N");// 是否为主键
									
									column.setDataLength(dataLength);
									column.setNullable("YES".equals(nullable) ? "Y" : "N");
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
						column.setNullable("YES".equals(nullable) ? "Y" : "N");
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
			if(task.getTaskType().equalsIgnoreCase("DB_TO_FILE")){
				creatSql = getCreateTableSqlByDatebase(sourceConn, sourceOwner, table.getTableName(),"$SCHEMA", table.getTableName());
			}else{
				creatSql = getCreateTableSqlByDatebase(sourceConn, sourceOwner, table.getTableName(),table.getTargetTableOwner(), table.getTableName());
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
