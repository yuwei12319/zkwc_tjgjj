package com.hive.pretreatment;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.apache.commons.lang.StringEscapeUtils;
import org.apache.commons.lang.math.NumberUtils;
import org.apache.hive.jdbc.HiveQueryResultSet;
import org.apache.log4j.Logger;

import com.core.scan.YunnanMobileUtil;
import com.core.tablePartition.TablePartitionUtil;
import com.core.utils.ContantsUtils;
import com.core.utils.DbHelper;
import com.core.utils.Helper;
import com.hive.bean.FileFormat;
import com.hive.bean.HiveTbBean;
import com.hive.utils.HiveBroker;
import com.hive.utils.HiveHelper;
import com.zhhr.dao.ImpTaskTablesMapper;
import com.zhhr.dao.ScanResultsMapper;
import com.zhhr.dao.ScanTaskMapper;
import com.zhhr.dao.ScanTaskTablesMapper;
import com.zhhr.dao.TableColumnsTaskMapper;
import com.zhhr.dao.TablePartitionTaskMapper;
import com.zhhr.dao.TableTaskMapper;
import com.zhhr.dao.TemplateRelationMapper;
import com.zhhr.entity.ScanResults;
import com.zhhr.entity.ScanTable;
import com.zhhr.entity.ScanTask;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.TableColumnsTask;
import com.zhhr.entity.TablePartitionTask;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.entity.Users;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.SpringUtil;
import com.zhhr.util.UUIDUtil;

public class HiveToHivePreThread implements Runnable {

	Logger logger = Logger.getLogger(HiveToHivePreThread.class);

	Task task = null;
	TableTask tableTask=null;
	String sourceOwner = null;
	String targetOwner = null;
	SourceTargetDef sourceDef = null;
	SourceTargetDef targetDef = null;
	Users users = null;
	Map<String, String> registerThreadStatusMap = null;

	Helper helper = new Helper();

	String sourceDataBaseType = null; // 源链接类型
	String targetDataBaseType = null; // 目标链接类型
	private int threadCount;
	boolean  isTask=true;//任务标识
	public HiveToHivePreThread(int threadCount, Task task, String sourceOwner,
			String targetOwner, SourceTargetDef sourceDef,
			SourceTargetDef targetDef, Users users,
			Map<String, String> registerThreadStatusMap) {

		this.task = task;
		this.sourceOwner = sourceOwner;
		this.targetOwner = targetOwner;
		this.sourceDef = sourceDef;
		this.targetDef = targetDef;
		this.users = users;
		this.threadCount = threadCount;
		this.registerThreadStatusMap = registerThreadStatusMap;
		this.sourceDataBaseType = sourceDef.getDataBase();
		//this.targetDataBaseType = targetDef.getDataBase();

	}
	public HiveToHivePreThread(int threadCount, Task task,TableTask tableTask, SourceTargetDef sourceDef,
			SourceTargetDef targetDef, Users users,
			Map<String, String> registerThreadStatusMap) {

		this.task = task;
		this.tableTask=tableTask;
		this.sourceOwner = tableTask.getTableOwner();
		this.targetOwner = tableTask.getTargetTableOwner();
		this.sourceDef = sourceDef;
		this.targetDef = targetDef;
		this.users = users;
		this.threadCount = threadCount;
		this.registerThreadStatusMap = registerThreadStatusMap;
		this.sourceDataBaseType = sourceDef.getDataBase();
	//	this.targetDataBaseType = targetDef.getDataBase();
		this.isTask=false;

	}
	public Connection getDbConnection(String sourceTargetId) {
		HiveBroker hb = new HiveBroker();
		Connection conn = null;
		try {
			conn = hb.getConnectionBySourceTargetId(sourceTargetId);
		} catch (Exception e) {
			logger.error("数据库连接错误：" + e.getMessage());
			e.printStackTrace();
			new RuntimeException("数据库连接错误：" + e.getMessage());

		}
		return conn;
	}

	/**
	 * 判断是否分区表
	 * 
	 * @param sourceConn
	 * @param sourceOwner
	 * @param sourceTable
	 * @return boolean
	 */
	public boolean isPartition(Connection sourceConn, String sourceOwner,
			String sourceTable) {
		boolean flag = false;
		try {
			Statement st = sourceConn.createStatement();
			String part_sql = "desc " +sourceOwner+"." +sourceTable;
			ResultSet rs = st.executeQuery(part_sql);
			while (null != rs && rs.next()) {
				String col_name = rs.getString("col_name");
				if ("# Partition Information".equalsIgnoreCase(col_name)) {
					flag = true;
				}
			}
			rs.close();
			st.close();
		} catch (SQLException e) {
			flag = false;
			// e.printStackTrace();
		}
		return flag;
	}

	/**
	 * 得到表字节数
	 * 
	 * @param sourceConn
	 * @param tableOwner
	 * @param sourceTable
	 * @return long
	 */
	public long getTableBytes(Connection sourceConn, String tableOwner,
			String sourceTable) {
		long totalSize = 0;
		try {
			HiveTbBean bean = getTableMetadata(sourceConn, tableOwner,sourceTable);
			totalSize = bean.getTotalSize();
			//if (totalSize == 0L) {
				String location = bean.getLocation();
				totalSize = getTableBytesByHdfs(sourceConn, location);
				// 通过命令获取获取hive 表的大小
			//}
		} catch (SQLException e) {
			e.printStackTrace();
		}
		return totalSize;
	}
	
	public long getTableBytesByHdfs(Connection sourceConn, String path) {
		long totalSize = 0;
		String sql_table_bytes = "dfs -du -s " + path;
		try {
			Statement st = sourceConn.createStatement();
			ResultSet rs = st.executeQuery(sql_table_bytes);
			while (null != rs && rs.next()) {
				// String output = rs.getString("DFS Output");
				String output = rs.getString(1);
				totalSize = NumberUtils.toLong(output.split(" ")[0]);
				break;
			}
			rs.close();
			st.close();
		} catch (Exception e) {
			logger.warn("获取hive数据大小异常:" + sql_table_bytes);
			//e.printStackTrace();
		}
		return totalSize;
	}
	/**
	 * 得到表字节数
	 * 
	 * @param sourceConn
	 * @param tableOwner
	 * @param sourceTable
	 * @return long
	 */
	public long getTableBytes2(Connection sourceConn, String tableOwner,
			String sourceTable) {
		long totalSize = 0;
		try {
			Statement st = sourceConn.createStatement();
			String sql_table_bytes = "desc formatted " + tableOwner + "."
					+ sourceTable;
			ResultSet rs = st.executeQuery(sql_table_bytes);
			while (null != rs && rs.next()) {
				String data_type = rs.getString("data_type");
				if (null != data_type) {
					data_type = data_type.replace(" ", "");
				}
				if ("totalSize".equalsIgnoreCase(data_type)) {
					String size = rs.getString("comment");
					if (null != size) {
						size = size.replace(" ", "");
					}
					totalSize = Long.parseLong(size);
					// System.out.println("totalSize="+totalSize);
					break;
				}
			}
			rs.close();
			st.close();

		} catch (SQLException e) {
			e.printStackTrace();
		}
		return totalSize;
	}

	/**
	 * 从扫描结果得到表业务（脱敏还是迁移）
	 * 
	 * @return
	 */
	public String getBussineTypeTable(ScanResultsMapper srm, String scanTaskId,
			String tableOwner, String tableName,String YUNNANMOBILE) {
		String bussineType = "MOVE";
		List<ScanResults> list = new ArrayList<ScanResults>();
		
		if("Y".equals(YUNNANMOBILE)){
			
		//	System.out.println("scanTaskId=:"+scanTaskId+"|tableOwner=:"+tableOwner+"|tableName=:"+tableName);
			
			list = srm.getPassScanResultsByTableName(scanTaskId,
					tableOwner, tableName);
			
		}else{
			
			list = srm.getScanResultsByTableName(scanTaskId,
					tableOwner, tableName);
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
			String columnName,String YUNNANMOBILE) {
		String elementId = null;
		List<ScanResults> list = new ArrayList<ScanResults>();
		
		if("Y".equals(YUNNANMOBILE)){
			
			list = srm.getPassScanResultsByColumnName(scanTaskId,
					tableOwner, tableName, columnName);
		}else{
			
			list = srm.getScanResultsByColumnName(scanTaskId,
					tableOwner, tableName, columnName);
		}
		
		if (list.size() > 0) {
			ScanResults sr = list.get(0);
			elementId = sr.getElementId();
		}
		return elementId;
	}

	/**
	 * 获取表的元数据信息
	 * 
	 * @param sourceConn
	 * @param sourceOwne
	 * @param sourceTable
	 * @return
	 * @throws NumberFormatException
	 * @throws SQLException
	 */
	public HiveTbBean getTableMetadata(Connection sourceConn,
			String sourceOwne, String sourceTable)
			throws  SQLException {

		StringBuilder sql_metedatea = new StringBuilder();
		sql_metedatea.append("desc formatted ").append(sourceOwner).append(".")
				.append(sourceTable);
		Statement st = sourceConn.createStatement();
		logger.info("预处理得到表元数据信息SQL:" + sql_metedatea);
		HiveQueryResultSet res = (HiveQueryResultSet) st
				.executeQuery(sql_metedatea.toString());
		HiveTbBean tbBean = new HiveTbBean();
		Map<String, String> map_cols = new LinkedHashMap<String, String>();
		Map<String, String> map_partitions = new LinkedHashMap<String, String>();
		boolean flage = false;
		boolean bPartitions = false;
		if ("HIVE_XH".equals(sourceDef.getDataBase())) {
			while (res.next()) {

				String col_name = res.getString(1).trim();
				String data_type = res.getString(2) == null ? null : res.getString(2).trim();
				if (col_name.startsWith("# Partition Information")) {
					flage = false;
					bPartitions = true;
					continue;
				}
				if (col_name.startsWith("# Category")) {
					continue;
				}
				if (col_name.startsWith("# Detailed Table Information")) {
					bPartitions = false;
					continue;
				}
				if (flage) {
					map_cols.put(col_name, data_type);
					continue;
				} else if (bPartitions) {
					map_partitions.put(col_name, data_type);
					tbBean.setBPartitions(true);
					continue;
				}

				if ("Database:".equals(col_name)) {
					tbBean.setDatabase(data_type);
					continue;
				} else if ("Owner:".equals(col_name)) {
					tbBean.setOwner(data_type);
					continue;
				} else if ("Location:".equals(col_name)) {
					tbBean.setLocation(data_type);
					continue;
				} else if ("Table Type:".equals(col_name)) {
					tbBean.setTable_type(data_type);
					continue;
				} else if ("Num Buckets:".equals(col_name)) {
					tbBean.setNum_buckets(Integer.valueOf(data_type));
					continue;
				} else if ("Bucket Columns:".equals(col_name)) {
					tbBean.setBucket_columns(data_type);
					continue;
				} else if ("numFiles".equals(data_type)) {
					// tbBean.setNumFiles(Long.valueOf(comment));
					continue;
				} else if ("numRows".equals(data_type)) {
					// tbBean.setNumRows(Long.valueOf(comment) < 0 ? 0 : Long.valueOf(comment));
					continue;
				} else if ("rawDataSize".equals(data_type)) {
					// tbBean.setRawDataSize(Long.valueOf(comment));
					continue;
				} else if ("totalSize".equals(data_type)) {
					// tbBean.setTotalSize(Long.valueOf(comment) < 0 ? 0 : Long.valueOf(comment));
					continue;
				} else if ("transactional".equals(data_type)) {
					// tbBean.setTransactional(Boolean.valueOf(comment));
					continue;
				} else if ("transient_lastDdlTime".equals(data_type)) {
					// tbBean.setTransient_lastDdlTime(Long.valueOf(comment) * 1000);
					continue;
				} else if ("field.delim".equals(data_type)) {
					// tbBean.setField_delim(StringEscapeUtils.escapeJava(comment));
					continue;
				} else if ("line.delim".equals(data_type)) {
					// tbBean.setLine_delim(comment);
					continue;
				}
			}
		}else {
		while (res.next()) {
			String col_name = res.getString("col_name").trim();
			String data_type = res.getString("data_type") == null ? null : res
					.getString("data_type").trim();
			String comment = res.getString("comment") == null ? null : res
					.getString("comment").trim();

			if ("# col_name".equals(col_name)) {
				flage = true;
			} else if (col_name.contains("#")) {
				flage = false;
				if ("# Partition Information".equals(col_name)) {
					bPartitions = true;
				}
			}
			if ((!"".equals(col_name)) && flage
					&& (!"# col_name".equals(col_name))) {
				if (bPartitions) {
					// 分区字段
					map_partitions.put(col_name, data_type);
					tbBean.setBPartitions(true);
					continue;
				} else {
					map_cols.put(col_name, data_type);
					continue;
				}

			}

			if ("Database:".equals(col_name)) {
				tbBean.setDatabase(data_type);
				continue;
			} else if ("Owner:".equals(col_name)) {
				tbBean.setOwner(data_type);
				continue;
			} else if ("Location:".equals(col_name)) {
				tbBean.setLocation(data_type);
				continue;
			} else if ("Table Type:".equals(col_name)) {
				tbBean.setTable_type(data_type);
				continue;
			} else if ("Num Buckets:".equals(col_name)) {
				tbBean.setNum_buckets(Integer.valueOf(data_type));
				continue;
			} else if ("Bucket Columns:".equals(col_name)) {
				tbBean.setBucket_columns(data_type);
				continue;
			} else if ("InputFormat:".equals(col_name)) {
				if("org.apache.hadoop.mapred.TextInputFormat".equals(data_type)) {
					tbBean.setInputFormat(FileFormat.TEXTFILE.toString());
				}else if("org.apache.hadoop.hive.ql.io.orc.OrcInputFormat".equals(data_type)) {
					tbBean.setInputFormat(FileFormat.ORC.toString());
				}else if("org.apache.hadoop.mapred.SequenceFileInputFormat".equals(data_type)) {
					tbBean.setInputFormat(FileFormat.SEQUENCEFILE.toString());
				}
				continue;
			}  else if ("numFiles".equals(data_type)) {
				tbBean.setNumFiles(Long.valueOf(comment));
				continue;
			} else if ("numRows".equals(data_type)) {
				tbBean.setNumRows(Long.valueOf(comment) < 0 ? 0 : Long
						.valueOf(comment));
				continue;
			} else if ("rawDataSize".equals(data_type)) {
				tbBean.setRawDataSize(Long.valueOf(comment));
				continue;
			} else if ("totalSize".equals(data_type)) {
				tbBean.setTotalSize(Long.valueOf(comment) < 0 ? 0 : Long
						.valueOf(comment));
				continue;
			} else if ("transactional".equals(data_type)) {
				tbBean.setTransactional(Boolean.valueOf(comment));
				continue;
			} else if ("transient_lastDdlTime".equals(data_type)) {
				tbBean.setTransient_lastDdlTime(Long.valueOf(comment) * 1000);
				continue;
			} else if ("field.delim".equals(data_type)) {
				tbBean.setField_delim(StringEscapeUtils.escapeJava(comment));
				continue;
			} else if ("line.delim".equals(data_type)) {
				tbBean.setLine_delim(comment);
				continue;
			}
		}
		}
		res.close();
		st.close();
		tbBean.setCol_names(map_cols);
		tbBean.setCol_partition_names(map_partitions);
	/*	if (tbBean.getNumRows() <= 0 && "N".equals(this.task.getIsSysCount())) {
			Long numRows = HiveHelper.getTableCount("Y", sourceOwne,sourceTable, sourceConn);
			tbBean.setNumRows(numRows);
		}*/
		return tbBean;
	}

	@Override
	public void run() {

		logger.info(this.sourceOwner + "预处理线程" + this.threadCount + "开始!");
		//TaskManager.updateTaskStartDate(this.task.getId(), new Date());

		TableTaskMapper ttm = (TableTaskMapper) SpringUtil
				.getBean("tableTaskMapper");
		TableColumnsTaskMapper tctm = (TableColumnsTaskMapper) SpringUtil
				.getBean("tableColumnsTaskMapper");
		ScanResultsMapper srm = (ScanResultsMapper) SpringUtil
				.getBean("scanResultsMapper");
		TemplateRelationMapper trm = (TemplateRelationMapper) SpringUtil
				.getBean("templateRelationMapper");
		// 在二元库tablePartition中存入表的分区信息
		TablePartitionTaskMapper tptm = (TablePartitionTaskMapper) SpringUtil
				.getBean("tablePartitionTaskMapper");
		ScanTaskMapper stm = (ScanTaskMapper) SpringUtil
				.getBean("scanTaskMapper");
		ImpTaskTablesMapper ittm = (ImpTaskTablesMapper) SpringUtil.getBean("impTaskTablesMapper");
		List<String> pre_tables_list = new ArrayList<String>(); // 预处理的表集合
		Connection sourceConn = getDbConnection(sourceDef.getSourceTargetId());
		Statement st_table = null;
		ResultSet rs_table = null;
		ScanTask scanTask = stm.selectByPrimaryKey(task.getScanTaskId());
		
		  String YUNNANMOBILE =  ParamUtil.getParamValue("YUNNANMOBILE");
			YunnanMobileUtil YunnanMobileUtil = new YunnanMobileUtil();
			
		
		try {
			//任务预处理
		if (isTask) {
				String sql = helper.getSqlByActivityKey(this.sourceDataBaseType
						.toUpperCase(), "GET_TABLES_ANALYZED");
				sql = sql.replace("$OWNER", sourceOwner);

				logger.info("获取脱敏表数据信息sql==:" + sql);

				st_table = sourceConn.createStatement();
				try {
					st_table.execute("use " + sourceOwner);// 切换到源库
				} catch (SQLException e1) {
					e1.printStackTrace();
				}
				rs_table = st_table.executeQuery(sql); // 执行show tables

				while (rs_table.next()) {
					pre_tables_list.add(rs_table.getString("tab_name"));
				}
				
				if (("2".equalsIgnoreCase(scanTask.getAttribute1()) || "3"
						.equalsIgnoreCase(scanTask.getAttribute1()))) {// 按导入信息扫描和按表扫描
					ScanTaskTablesMapper sttm = (ScanTaskTablesMapper) SpringUtil
							.getBean("scanTaskTablesMapper");
					pre_tables_list = sttm.queryTables(this.task.getScanTaskId(),
							this.sourceOwner);
				}else{
					//查看是否上传文件
					List<String> tabs = ittm.selectByTaskIdAndOwner(this.task.getId(),this.sourceOwner);
					if(null != tabs && tabs.size() >= 1){//上传了文件
						pre_tables_list = tabs;
					}
				}
			} else {
				//表任务预处理
				pre_tables_list.add(tableTask.getTableName());
			}  
		

			//
			int taskNo = 1;
			
			
			//排除指定表
			String viewSuffixs = ParamUtil.getParamValue("HIVE_SCAN_FILTER_VIEW_SUFFIX");
			String viewPrefixs = ParamUtil.getParamValue("HIVE_SCAN_FILTER_VIEW_PREFIX");
			
			for (String sourceTable : pre_tables_list) {
				try {// 这里try目的是有错误表跳过继续执行下面的表
					TableTask table = new TableTask();
					Date date = new Date();

					String tableOwner = this.sourceOwner;

					registerThreadStatusMap.put(tableOwner + "." + sourceTable,
							"failed");

					long bytes = getTableBytes(sourceConn, tableOwner,sourceTable);
					HiveTbBean tbBean= getTableMetadata( sourceConn,tableOwner,  sourceTable);
					table.setStoreSize(bytes);// 存储大小(字节)
					table.setAttribute1(tbBean.getInputFormat());
					table.setAttribute2(tbBean.getField_delim());
					if (isPartition(sourceConn, tableOwner, sourceTable)) {
						table.setMaskWay("2");// 2=分区
						table.setPartitionTable("Y");// 分区表Y是；N不是
					} else {
						// 1=分页
						table.setMaskWay("1");
						table.setPartitionTable("N");
					}
					if ("2".equalsIgnoreCase(ParamUtil
							.getParamValue("HIVE_SUBMIT_WAY"))) {
						// 采取默认落文件到hdfs方式预处理
						table.setMaskWay(ContantsUtils.MASK_WAY_LAND_HDFS);
					}

					// 添加表任务
					String table_id =tableTask==null? UUIDUtil.getUUID():tableTask.getTableId();
					table.setTableId(table_id);
					table.setTableNo((taskNo++) + "");
					table.setTaskId(this.task.getId());
					table.setSourceId(this.sourceDef.getSourceTargetId());

					table.setTargetId(this.targetDef==null?null:this.targetDef.getSourceTargetId());

					table.setTableName(sourceTable);
					table.setTableOwner(sourceOwner);

					table.setTargetTableOwner(targetOwner);

					table.setTargetTableName(sourceTable);// 目标表和源表名称一样
					table.setSourceCount(0L);
					table.setTargetCount(0L);
					// table.setSourceCount(num_rows);// 行数
					// table.setLastAnalyzed(last_analyzed);// 分析日期
					table.setSeqLevel(5);// 默认优先级
					table.setStatus(2);// 2=预处理完成;
					table.setThreadCount(this.task.getThreadCount());// 线程数取任务的线程数
					table.setCreatedBy(users.getUserId());
					table.setCreationDate(date);
					table.setSplitNumber(DbHelper
							.getDefaultPagingNumRW(sourceDataBaseType));// 分页数
					table.setSubmitNumber(DbHelper
							.getDefaultSubmitNumRW(sourceDataBaseType));// 提交数
					table.setRebuildTarget(task.getRebuildTarget());// 重建目标表
					// if("2".equalsIgnoreCase(ParamUtil.getParamValue("HIVE_SUBMIT_WAY"))){
					// //采取默认落文件到hdfs方式预处理
					// table.setRebuildTarget("Y");//重建目标表
					// }
					table.setDropTmp(task.getDropTmp());// 是否删除临时表
					table.setIsSysCount(task.getIsSysCount());// 数据量是否来自系统表
					table.setSkipDirtyData(task.getSkipDirtyData());
					String mainSourceTableName = null;
					if("Y".equals(YUNNANMOBILE)){
						ScanTable ScanTable = YunnanMobileUtil.getMianTable(task.getTaskName(),sourceDef.getDataBase(), sourceConn, this.task.getId(), tableOwner, sourceTable);
						
						if(null!=ScanTable){
							 mainSourceTableName = ScanTable.getMainTableName();
						}else{
							mainSourceTableName = sourceTable;
						}
						
						table.setBussineType(getBussineTypeTable(srm, this.task
								.getScanTaskId(), tableOwner, mainSourceTableName,YUNNANMOBILE));
					}else{
						table.setBussineType(getBussineTypeTable(srm, this.task
								.getScanTaskId(), tableOwner, sourceTable,YUNNANMOBILE));
					}
					
					
					
					table.setSubcategory(task.getTruncatetgtdata() == 1 ? "Y": "N");
					if ("Y".equalsIgnoreCase(this.task.getAllTab())) {// 是否抓取全表
						if (1 == this.task.getExecuteType()) { // (执行类型：1只执行脱敏；2脱敏加迁移)
							table.setDisableStatus("MOVE".equalsIgnoreCase(table.getBussineType()) ? 1 : 0);
						} else {
							table.setDisableStatus(0); // 禁用状态：0启用1禁用
						}

					} else {
						// 只抓取脱敏表
						if ("MOVE".equalsIgnoreCase(table.getBussineType())) {
							registerThreadStatusMap.put(tableOwner + "."+ sourceTable, "successed");
							continue;
						}
						else {
							table.setDisableStatus(0); // 禁用状态：0启用1禁用
						}
					}

					String sql_column = helper.getSqlByActivityKey(
							this.sourceDataBaseType.toUpperCase(),
							"GET_TABLE_COLUMNS_MSG");
					sql_column = sql_column.replace("$OWNER", sourceOwner);
					sql_column = sql_column.replace("$TABLENAME", sourceTable);

					Statement st_column = sourceConn.createStatement();
					ResultSet rs_column = st_column.executeQuery(sql_column);
					// int dataLength = 0;

					int columnId = 0;
					int start_partition = 0;
					while (rs_column.next()) {
						// int columnId = rs_column.getInt("COLUMN_ID");
						String columnName = rs_column.getString("col_name");
						if (null == columnName
								|| "".equalsIgnoreCase(columnName)) {
							continue;
						}
						// 抓取分区字段
						if (null != columnName
								&& "# Partition Information"
										.equalsIgnoreCase(columnName)) {
							++start_partition;
							continue;
						}
						// 跳过#开头的列
						if (null != columnName
								&& !"".equalsIgnoreCase(columnName)
								&& "#".equals(columnName.substring(0, 1))) {
							continue;
						}

						if (start_partition > 0) {
							tctm.modifyColumnDescription(table.getTableId(),
									columnName, "partition_key");
							continue;
						}
						String dataType = rs_column.getString("data_type");
						// dataLength = rs_column.getInt("DATA_LENGTH");
						// String nullable = rs_column.getString("NULLABLE");
						// String pk_column = rs_column.getString("pk_column");
						// 添加列任务
						TableColumnsTask column = new TableColumnsTask();
						column.setColumnId(UUIDUtil.getUUID());

						column.setSeq(++columnId);// 数据库列序号
						column.setTableId(table.getTableId());
						column.setColumnName(columnName);

						// 数据类型处理
						if(dataType!=null) {
						if (dataType.indexOf("<") != -1) {
							dataType = dataType.split("<")[0].toString();
						} else if (dataType.indexOf("(") != -1) {
							dataType = dataType.split("\\(")[0].toString();
						}
						}
						column.setDataType(dataType);

						// column.setPkFlag(null == pk_column ? "N" : "Y");//
						// 是否为主键
						// column.setDataLength(dataLength);
						// column.setNullable(nullable);
						column.setCreatedBy(users.getUserId());
						column.setCreationDate(date);
						column.setSynTag("N");
						column.setDisableStatus(0);
						
						String element_id = null;
						
						if("Y".equals(YUNNANMOBILE)){
							element_id = getBussineTypeColumn(srm, this.task
									.getScanTaskId(), tableOwner, mainSourceTableName,
									columnName,YUNNANMOBILE);
						}else{
							element_id = getBussineTypeColumn(srm, this.task
									.getScanTaskId(), tableOwner, sourceTable,
									columnName,YUNNANMOBILE);
						}
						if (null != element_id) {
							column.setElementId(element_id);
							column.setBussineType("MASKING");
							Map<String, String> map = trm
									.getSecurityRuleIdByElementId(this.task
											.getTemplateId(), element_id);
							column.setSecurityRuleId(map.get("securityRuleId"));// 算法id
						}
						tctm.insertSelective(column);
					}
					if (rs_column != null) {
						rs_column.close();
					}
					if (st_column != null) {
						st_column.close();
					}

					// 提前创建表语句到系统库
					String creatSql = null;
                    if("HIVE_XH".equals(sourceDef.getDataBase())) {
                    	//星环
                    	creatSql = HiveHelper.getXHTargetCreateSql(sourceConn, 
    							sourceOwner,
    							 table.getTableName(),
    							 targetOwner, 
    							 table.getTableName());
                    }else {
                    	//CDH  HDP
                    	if("DB_TO_DB".equals(task.getTaskType())) {
                    		//库到库
                    		creatSql = HiveHelper.getCreateSqlByShowResourceCreate2(
        							sourceConn, sourceOwner, table.getTableName(),
        							targetOwner, table.getTableName());
                    	}else {
                    	//	本地
                    		creatSql = HiveHelper.getCreateTempSqlByShowResourceCreate(
        							sourceConn, sourceOwner, table.getTableName());
                    	}
                    	
                    }
					
					logger.info("建表语句："+creatSql);
					table.setCreateTableSql(creatSql);
					//ttm.insertSelective(table);
					table.setRetmessage("");//单表返回信息应该制空
					//---------------------视图禁用

					if (viewSuffixs != null) {
						boolean b = false;
						for (String viewSuffix : viewSuffixs.split(",")) {
							if (sourceTable.endsWith(viewSuffix)) {
								b = true;
								break;
							}
						}
						if (b) {
							logger.info(viewSuffixs+"扫描去除表或视图："+table);
							//continue;
							table.setDisableStatus(1); // 禁用状态：0启用1禁用
						}
					}
					
					if (viewPrefixs != null) {
						boolean b = false;
						for (String viewPrefix : viewPrefixs.split(",")) {
							if (sourceTable.startsWith(viewPrefix)) {
								b = true;
								break;
							}
						}
						if (b) {
							logger.info(viewPrefixs+"扫描去除表或视图："+table);
							//continue;
							table.setDisableStatus(1); // 禁用状态：0启用1禁用
						}
					}
				//---禁止视图
					
					
					if(isTask){
						ttm.insertSelective(table);
					}else{
						ttm.updateByPrimaryKeySelective(table);
					}

					// Y 是分区表 。 添加表的分区信息
					if ("Y".equals(table.getPartitionTable())) {
						TablePartitionUtil tpUtil = new TablePartitionUtil();
						List<TablePartitionTask> tptList = tpUtil
								.getTablePartitionList(table.getTaskId(), table
										.getTableId(), sourceDef.getDataBase(),
										sourceConn, table.getTableOwner(),
										table.getTableName(), table
												.getSubcategory());
						if(tptList.size()>0) {
							//tptm.insertTablePartitionTaskByList(tptList);
							for (TablePartitionTask tpTask:tptList){
								tptm.insertSelective(tpTask);
							}
						}
						// 获取表下分区选中的数量
						int count = tptm.getTablePartitionTaskCustomCount(table
								.getTaskId(), table.getTableOwner(), table
								.getTableName(), "Y");
						String attribute5 = "N";
						if (count > 0) {
							attribute5 = "Y";
							ttm.updateTableTaskPartitionInfo(table.getTaskId(),
									table.getTableName(), attribute5);
						} else {
							ttm.updateTableTaskPartitionInfo(table.getTaskId(),
									table.getTableName(), attribute5);
						}
					}

					registerThreadStatusMap.put(tableOwner + "." + sourceTable,"successed");
					logger.info(this.sourceOwner + "预处理线程" + this.threadCount+ "表" + sourceTable + "预处理完成!");

				} catch (Exception e) {
					if (null != registerThreadStatusMap
							&& registerThreadStatusMap.size() > 0) {
						String tableOwnerAndName = "";
						for (java.util.Iterator<String> it = registerThreadStatusMap
								.keySet().iterator(); it.hasNext();) {
							tableOwnerAndName = it.next();
						}
						if (!"".equals(tableOwnerAndName)) {
							logger.info(tableOwnerAndName + "表预处理失败!!");
						}
					}

					e.printStackTrace();
				}
			}

		} catch (Exception e) {
			if (null != registerThreadStatusMap
					&& registerThreadStatusMap.size() > 0) {
				String tableOwnerAndName = "";
				for (java.util.Iterator<String> it = registerThreadStatusMap
						.keySet().iterator(); it.hasNext();) {
					tableOwnerAndName = it.next();
				}
				if (!"".equals(tableOwnerAndName)) {
					logger.info(tableOwnerAndName + "表预处理失败!!");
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

		//TaskManager.updateTaskEndDate(this.task.getId(), new Date());
		logger.info(this.sourceOwner + "预处理线程" + this.threadCount + "结束!");
	}
}