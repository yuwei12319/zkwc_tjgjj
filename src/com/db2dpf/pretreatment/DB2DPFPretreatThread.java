package com.db2dpf.pretreatment;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Date;
import java.util.List;
import java.util.Map;
import org.apache.log4j.Logger;
import com.core.mask.TaskManager;
import com.core.scan.YunnanMobileUtil;
import com.core.utils.ConnectionBroker;
import com.core.utils.ContantsUtils;
import com.core.utils.DBUtils;
import com.core.utils.DbHelper;
import com.core.utils.Helper;
import com.core.utils.StringUtils;
import com.db2dpf.utils.Db2DpfHelper;
import com.zhhr.dao.ImpTaskTablesMapper;
import com.zhhr.dao.ScanResultsMapper;
import com.zhhr.dao.ScanTaskMapper;
import com.zhhr.dao.ScanTaskTablesMapper;
import com.zhhr.dao.TableColumnsTaskMapper;
import com.zhhr.dao.TableTaskMapper;
import com.zhhr.dao.TemplateRelationMapper;
import com.zhhr.entity.ScanResults;
import com.zhhr.entity.ScanTable;
import com.zhhr.entity.ScanTask;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.TableColumnsTask;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.entity.Users;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.SpringUtil;
import com.zhhr.util.UUIDUtil;
/**
 * 1.db2分区库预处理
 * 2.判断是否是分区表
 * @author zhangxiaoshan
 *
 */
public class DB2DPFPretreatThread implements Runnable {
	
	Logger logger = Logger.getLogger(DB2DPFPretreatThread.class);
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
	Map<String,String> registerThreadStatusMap  = null;
	TableTask tableTask;
	boolean flag = false;
	/**
	 * 无参构造函数
	 */
	public DB2DPFPretreatThread(){
		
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
	public DB2DPFPretreatThread(int threadCount,Task task, String sourceOwner, String targetOwner,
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
	public DB2DPFPretreatThread(int threadCount,Task task, String sourceOwner, String targetOwner,
			SourceTargetDef sourceDef, SourceTargetDef targetDef, Users users,Map<String,String> registerThreadStatusMap,TableTask tableTask,boolean flag) {
		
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
		this.tableTask = tableTask;
		this.flag = flag;
	}
	/**
	 * 与mysql建立连接
	 * 返回Connection
	 * @param sourceTargetId
	 * @return conn
	 */
	public Connection makeDb2Connection(String sourceTargetId){
		Connection conn = null;
		ConnectionBroker connB = new ConnectionBroker();
		try {
			conn = connB.makeDB2Connection(sourceTargetId);
		} catch (Exception e) {
			e.printStackTrace();
		}
		return conn;
	}
	
	/**
	 * 根据 逻辑用户和表名称 查询系统表
	 * 判断表是否为分区表
	 * @param sourceConn
	 * @param sourceOwner
	 * @param sourceTable
	 * @return
	 */
	public boolean isPartition(Connection sourceConn, String sourceOwner,String sourceTable){
		boolean flag = false;
		Statement st = null;
		ResultSet rs = null;
		try {
			 st = sourceConn.createStatement();
			String isPartitionSql = helper.getSqlByActivityKey(this.sourceDataBaseType, "CHK_PARTITION_TABLE");
			//String isPartitionSql =" select count(*) num from INFORMATION_SCHEMA.PARTITIONS where TABLE_SCHEMA='$OWNER' and TABLE_NAME ='$TABLENAME' ";

			isPartitionSql = isPartitionSql.replace("$OWNER", sourceOwner).replace("$TABLENAME", sourceTable);
			// 结果集中大于1 则 说明该表为分区表
			rs = st.executeQuery(isPartitionSql);
			if(null!=rs&&rs.next()){
				int partitionAmount = rs.getInt(1);
				if(partitionAmount>1){
					flag = true;
				}
			}
		} catch (SQLException e) {
			e.printStackTrace();
			flag = false;
		}finally{
			//关闭顺序最好是:
			//1>ResultSet   2>PreparedStatement ,Statement,CallableStatement 3>Connection
			
			if (rs != null) {
				try {
					rs.close();
				} catch (SQLException e) {
					// TODO Auto-generated catch block
					e.printStackTrace();
				}
	        }
			
			if (st != null) {
				try {
					st.close();
				} catch (SQLException e) {
					// TODO Auto-generated catch block
					e.printStackTrace();
				}
	        }
			
			
			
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
		// String sql_table_bytes =
		// "select d.BYTES from dba_segments d where d.owner='"
		// + tableOwner + "' and d.segment_name='" + sourceTable + "'";
		String sql_table_bytes = helper.getSqlByActivityKey(
				this.sourceDataBaseType.toUpperCase(),
				"GET_TABLE_BYTES_BY_OWNER");
		sql_table_bytes = sql_table_bytes.replace("$OWNER", sourceOwner);

		sql_table_bytes = sql_table_bytes + " GROUP BY TABNAME";
		
		logger.info("获取数据库表信息中,时间会比较长,请稍等...sql_table_bytes=:"
				+ sql_table_bytes);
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
	public Map<String,Long> getTableBytesMapByOwner(Connection sourceConn, String tableOwner,String sourceDataBase) throws SQLException {
		// String sql_table_bytes =
		// "select d.BYTES from dba_segments d where d.owner='"
		// + tableOwner + "' and d.segment_name='" + sourceTable + "'";
		String sql_table_bytes = helper.getSqlByActivityKey(
				this.sourceDataBaseType.toUpperCase(),
				"GET_TABLE_BYTES_BY_OWNER");
		sql_table_bytes = sql_table_bytes.replace("$OWNER", sourceOwner);
		
			sql_table_bytes = sql_table_bytes + " GROUP BY TABNAME";
		

		logger.info("获取数据库表信息中,时间会比较长,请稍等...sql_table_bytes=:"
				+ sql_table_bytes);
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
		
		String SMALL_SIZE =ParamUtil.getParamValue(this.sourceDataBaseType.toUpperCase()+"_SMALL_SIZE"); //DB2DPF_SMALL_SIZE小表
		String BIG_SIZE = ParamUtil.getParamValue(this.sourceDataBaseType.toUpperCase()+"_MID_SIZE");//DB2DPF_MID_SIZE大表
		String HUGE_SIZE = ParamUtil.getParamValue(this.sourceDataBaseType.toUpperCase()+"_LARGE_SIZE");//DB2DPF_LARGE_SIZE超大表

		if (megabyte < Long.parseLong(SMALL_SIZE)*1024) {
			mask_value = "1"; // 小表  <1  分页
		} else{
			mask_value = "7";// 超级大表  >=10  export_load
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
		
		String SMALL_SIZE =ParamUtil.getParamValue(this.sourceDataBaseType.toUpperCase()+"_SMALL_SIZE"); //小表
		String BIG_SIZE = ParamUtil.getParamValue(this.sourceDataBaseType.toUpperCase()+"_MID_SIZE");//大表
		String HUGE_SIZE = ParamUtil.getParamValue(this.sourceDataBaseType.toUpperCase()+"_LARGE_SIZE");//超大表
		
		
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
			String tableOwner, String tableName,String YUNNANMOBILE) {
		String bussineType = "MOVE";
		
		List<ScanResults> list = null;
		
		if("Y".equals(YUNNANMOBILE)){
			list = srm.getPassScanResultsByTableName(scanTaskId,
					tableOwner, tableName);
		}else{
			list = srm.getScanResultsByTableName(scanTaskId,
					tableOwner, tableName);
		}
		 
		if (null!= list && list.size() > 0) {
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
			String columnName,String YUNNANMOBILE) {
		String elementId = null;
		List<ScanResults> list = null;
		if("Y".equals(YUNNANMOBILE)){
			list = srm.getPassScanResultsByColumnName(scanTaskId,
					tableOwner, tableName, columnName);
		}else{
			list = srm.getScanResultsByColumnName(scanTaskId,
					tableOwner, tableName, columnName);
		}
		 
		if (null!= list && list.size() > 0) {
			ScanResults sr = list.get(0);
			elementId = sr.getElementId();
		}else{
			//System.out.println("空空空!!!!!!!!!");
		}
		return elementId;
	}

	public void run() {
		logger.info(this.sourceOwner+"预处理线程"+this.threadCount+"开始!");
		if(!flag){
			TaskManager.updateTaskStartDate(this.task.getId(), new Date());
		}
		
		TableTaskMapper ttm = (TableTaskMapper) SpringUtil
				.getBean("tableTaskMapper");
		TableColumnsTaskMapper tctm = (TableColumnsTaskMapper) SpringUtil
				.getBean("tableColumnsTaskMapper");
		ScanResultsMapper srm = (ScanResultsMapper) SpringUtil
				.getBean("scanResultsMapper");
		TemplateRelationMapper trm = (TemplateRelationMapper) SpringUtil
				.getBean("templateRelationMapper");
		ImpTaskTablesMapper ittm = (ImpTaskTablesMapper) SpringUtil.getBean("impTaskTablesMapper");
		ScanTaskMapper stm = (ScanTaskMapper) SpringUtil.getBean("scanTaskMapper");
		ScanTask scanTask = stm.selectByPrimaryKey(task.getScanTaskId());
		List<?> tableList = null;
		List<String> tableFileList = null;
		boolean flag_file = false;//导入文件判断
		List<String> flag_tabs = ittm.selectByTaskId(this.task.getId());
		if(null !=flag_tabs && flag_tabs.size() >=1){
			flag_file = true;
		}
		
	    String YUNNANMOBILE =  ParamUtil.getParamValue("YUNNANMOBILE");
		YunnanMobileUtil YunnanMobileUtil = new YunnanMobileUtil();
		
		
		if(("2".equalsIgnoreCase(scanTask.getAttribute1())||
				"3".equalsIgnoreCase(scanTask.getAttribute1())) &&
				!"N".equals(this.task.getAllTab())){//按导入信息扫描和按表扫描
			ScanTaskTablesMapper sttm = (ScanTaskTablesMapper) SpringUtil.getBean("scanTaskTablesMapper");
			tableList = sttm.queryTables(this.task.getScanTaskId(),this.sourceOwner);
		}else{
			tableFileList = ittm.selectByTaskIdAndOwner(this.task.getId(),this.sourceOwner);
			tableList = srm.getAllTableNamesByScanTaskIdAndTableOwner(this.task.getScanTaskId(),this.sourceOwner);//扫描结果 '状态：3敏感；4误扫；  暂时不使用:1初始；2已配置脱敏；',
			if(flag_file){//导入文件
				if("N".equals(this.task.getAllTab()) && !YUNNANMOBILE.equals("Y")){
					
					//通过主表获取子表
					//List<ScanTable> getSubTables(String dbtype,Connection con,String task_id,String tableOwner,String MainTableName){
					
					tableList.retainAll(tableFileList);
				}else{
					tableList = tableFileList;
				}
			}
		}
		//List<?> tableList = srm.getTableNamesByScanTaskIdAndTableOwner(this.task.getScanTaskId(),this.sourceOwner,3);// '状态：3敏感；4误扫；  暂时不使用:1初始；2已配置脱敏；',
		//String tableSql = StringUtils.getSqlByList(tableList, 900);
		String tableSql = StringUtils.getSqlByList(tableList, 900,"tabname");
		Connection sourceConn = makeDb2Connection(sourceDef.getSourceTargetId());
		Statement st_table = null;
		ResultSet rs_table = null;
		String sql = helper.getSqlByActivityKey(this.sourceDataBaseType.toUpperCase(),"GET_TABLES_ANALYZED");
	    sql = sql.replace("$OWNER", sourceOwner);
	    
	    if(flag){
	    	sql = sql +" AND TABNAME = '"+tableTask.getTableName()+"'";
	    }else{
	    	if(("2".equalsIgnoreCase(scanTask.getAttribute1())||
					"3".equalsIgnoreCase(scanTask.getAttribute1())) &&
					!"N".equals(this.task.getAllTab())){//按导入和按表扫描
				sql = sql +" AND (TABNAME" +tableSql+")" ; 
			}else{
				if(flag_file){//导入文件
					sql = sql +" AND (TABNAME"+tableSql +")";  
				}else{
					if("N".equals(this.task.getAllTab()) && !YUNNANMOBILE.equals("Y")){
						sql = sql +" AND (TABNAME" +tableSql+")";   
					}
				}
			}
	    }
		try {
			logger.info("获取脱敏表数据信息sql==:"+sql);
			Map<String,Long> tableBytesMap = null;
			if(flag){
				tableBytesMap =getTableBytesMapByOwner(sourceConn,sourceOwner,this.sourceDataBaseType);
			}else{
				if("N".equals(this.task.getAllTab())  && !YUNNANMOBILE.equals("Y")){
					tableBytesMap =getTableBytesMapByOwner(sourceConn,sourceOwner,this.sourceDataBaseType,tableSql);
				}else{
					tableBytesMap =getTableBytesMapByOwner(sourceConn,sourceOwner,this.sourceDataBaseType);
				}
			}
			st_table = sourceConn.createStatement();
			rs_table = st_table.executeQuery(sql);
			int taskNo = 1;
			while (rs_table.next()) {
				TableTask table = new TableTask();
				Date date = new Date();
				String tableOwner = rs_table.getString("OWNER");
				String sourceTable = rs_table.getString("TABLE_NAME");
				
				String mainSourceTableName = null;
				if(null != YUNNANMOBILE && !"".equals(YUNNANMOBILE) && "Y".equals(YUNNANMOBILE.trim())){//云南移动
					ScanTable ScanTable = YunnanMobileUtil.getMianTable(task.getTaskName(),sourceDef.getDataBase(), sourceConn, this.task.getId(), tableOwner, sourceTable);
					if(null!=ScanTable){
						 mainSourceTableName = ScanTable.getMainTableName();
						 
						 logger.info("获取到主表mainSourceTableName==:"+mainSourceTableName+"||sourceTable=:"+sourceTable);
						 
					}else{
						mainSourceTableName = sourceTable;
						
						logger.info("未取到主表mainSourceTableName==:"+mainSourceTableName+"||sourceTable=:"+sourceTable);
						
					}
				}
				//System.out.println(">>mainSourceTableName==:"+mainSourceTableName+"||sourceTable==:"+sourceTable);
				
				registerThreadStatusMap.put(tableOwner+"."+sourceTable,"failed");
				Date last_analyzed = rs_table.getDate("LAST_ANALYZED");

				long num_rows = rs_table.getLong("NUM_ROWS");
				long bytes = (null==tableBytesMap.get(tableOwner+"^"+sourceTable)?0:tableBytesMap.get(tableOwner+"^"+sourceTable));
				
				table.setStoreSize(bytes);// 存储大小(字节)

				if (isPartition(sourceConn, tableOwner, sourceTable)) {
					table.setMaskWay("2");//2=分区
					table.setPartitionTable("Y");//分区表Y是；N不是
				} else {
					//小于小表，则分页1，否则走分区7
					table.setMaskWay(getDefaultMaskWayRW(bytes));
					table.setPartitionTable("N");
				}

				// 添加表任务
				if(flag){
					table.setTableId(tableTask.getTableId());
					table.setTableNo(tableTask.getTableNo());
					table.setTargetCount(0l);
					table.setRetmessage("");
					
				}else{
					table.setTableId(UUIDUtil.getUUID());
					table.setTableNo(Integer.toString((taskNo++)));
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
				table.setTargetTableName(sourceTable);// 目标表和源表名称一样
				table.setSourceCount(num_rows);// 行数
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
				
				
				if(null != YUNNANMOBILE && !"".equals(YUNNANMOBILE) && "Y".equals(YUNNANMOBILE.trim())){//云南移动
					
					table.setBussineType(getBussineTypeTable(srm, this.task
						.getScanTaskId(), tableOwner, mainSourceTableName,YUNNANMOBILE));
				}else{
					table.setBussineType(getBussineTypeTable(srm, this.task
							.getScanTaskId(), tableOwner, sourceTable,"N"));
				}
					
				
				
				
				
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
				try {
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
						column.setSeq(columnId);// 数据库列序号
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
						
						String element_id = null;
						
						if(null != YUNNANMOBILE && !"".equals(YUNNANMOBILE) && "Y".equals(YUNNANMOBILE.trim())){//云南移动
							
							element_id = getBussineTypeColumn(srm,
									this.task.getScanTaskId(), tableOwner,
									mainSourceTableName, columnName,YUNNANMOBILE);
							
						}else{
							element_id =	getBussineTypeColumn(srm,
									this.task.getScanTaskId(), tableOwner,
									sourceTable, columnName,"N");
						}
						 
						
						
						if (null != element_id) {
							column.setElementId(element_id);
							column.setBussineType("MASKING");
							Map<String, String> map = trm
									.getSecurityRuleIdByElementId(
											this.task.getTemplateId(),
											element_id);
							column.setSecurityRuleId(map.get("securityRuleId"));// 算法id
						}
						if(YUNNANMOBILE.equals("Y")){//云南移动父子表
							
							if("N".equals(this.task.getAllTab())&&table.getBussineType().equals("MOVE")){//不抓取全表;迁移表
								
							}else{
								tctm.insertSelective(column);
							}
							
						}else{
							tctm.insertSelective(column);
						}
					}
				} catch (Exception e) {
					e.printStackTrace();
				}finally{
					 if(null!=st_column){
						   st_column.close();   
					   }
					   
					   if(null!=rs_column){
						   rs_column.close();
					   }
				}
				if(task.getTaskType().equals("DB_TO_FILE")){
					String creatSql=Db2DpfHelper.getCreateSqlByDatabaseMetaData(sourceConn, sourceOwner, table.getTableName(), 
							"$SCHEMA", table.getTableName(),null);
					table.setCreateTableSql(creatSql);	
				}else if(ContantsUtils.MASKING_TYPE_LOCALDB.equalsIgnoreCase(task.getTaskType())){
					String creatSql=Db2DpfHelper.getCreateSqlByDatabaseMetaData(sourceConn, sourceOwner, table.getTableName(), 
							sourceOwner, StringUtils.getTmpTableName(table.getTableName(),100),this.task.getTgtTmpTableSpace());
					table.setCreateTableSql(creatSql);
				}else{
					String creatSql=Db2DpfHelper.getCreateSqlByDatabaseMetaData(sourceConn, sourceOwner, table.getTableName(), 
							targetOwner, table.getTableName(),this.task.getTgtTmpTableSpace());
					table.setCreateTableSql(creatSql);
				}
			    if(flag){
			    	ttm.updateByPrimaryKeySelective(table);
			    }else{
			    	
			    
			    if(YUNNANMOBILE.equals("Y")){//云南移动父子表
					
					if("N".equals(this.task.getAllTab())&&table.getBussineType().equals("MOVE")){//不抓取全表;迁移表
						
					}else{
						ttm.insertSelective(table);
					}
					
				}else{
					ttm.insertSelective(table);
				}
			    
			    
			    }
				registerThreadStatusMap.put(tableOwner+"."+sourceTable,"successed");
				logger.info(this.sourceOwner+"预处理线程"+this.threadCount+sourceTable+"预处理完成!");
			}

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
			
			if (null != rs_table) {
				try {
					rs_table.close();
					rs_table = null;
				} catch (SQLException e) {
					e.printStackTrace();
				}

			}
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
