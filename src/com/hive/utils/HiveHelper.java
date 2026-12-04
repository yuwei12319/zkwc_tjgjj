package com.hive.utils;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.Closeable;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.URLDecoder;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.apache.commons.lang.StringEscapeUtils;
import org.apache.commons.lang.StringUtils;
import org.apache.hadoop.fs.FileStatus;
import org.apache.hadoop.fs.FileSystem;
import org.apache.hadoop.fs.Path;
import org.apache.log4j.Logger;

import beans.JavaClassReaderInterface;

import com.core.mask.TableTaskManager;
import com.core.utils.DBUtils;
import com.core.utils.Helper;
import com.hive.bean.HiveSqlBean;
import com.zhhr.dao.ScanResultsMapper;
import com.zhhr.dao.SourceTargetDefMapper;
import com.zhhr.dao.TableColumnsTaskMapper;
import com.zhhr.dao.TablePagingMapper;
import com.zhhr.dao.TableTaskMapper;
import com.zhhr.entity.ScanResults;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.SpringUtil;
import com.zhhr.vo.TableColumnTaskBean;

public class HiveHelper {

	public static Logger logger = Logger.getLogger(HiveHelper.class);
	
	private static final String TEMPTABLESUFFIX="_hrtemp";
	/**
	 * 目标表保存与源表格式、压缩方式一致
	 */
	public static String getCreateSqlByShowResourceCreate2(Connection srcCon,
			String sourceOwner, String srcTableName, String targetOwner,
			String tgtTableName) {

		Statement st = null;
		ResultSet rst = null;
		ResultSet rs = null;

		String resourceTableSql = "";// 原sql
		StringBuilder createTableSql = new StringBuilder(); // 目标创建sql
		String sql = "show create table " + srcTableName;
		try {
			st = srcCon.createStatement();
			st.execute("use "+sourceOwner);
			rst = st.executeQuery(sql);

			while (rst != null && rst.next()) {
				resourceTableSql += rst.getString("createtab_stmt") + "\n";

			}
			String[] subsqls=resourceTableSql.split("\n");
			for(String subsql:subsqls) {
				if(subsql.indexOf("LOCATION")>-1||subsql.indexOf("hdfs:")>-1){
					continue;
				}else {
					createTableSql.append(subsql+" \n");
				}
			}
			logger.info("建表语句："+createTableSql);
			return createTableSql.toString();
		} catch (Exception e) {
			e.printStackTrace();
			return null;

		} finally {
			try {
				if (rst != null)
					rst.close();
				if (st != null)
					st.close();
				if (rs != null)
					rs.close();
			} catch (Exception e2) {
				e2.printStackTrace();
			}
		}
	}
	/**
	 * 方式一 根据源表的创建sql生成目标表的创建语句
	 */
	public static String getCreateSqlByShowResourceCreate(Connection srcCon,
			String sourceOwner, String srcTableName, String targetOwner,
			String tgtTableName) {

		Statement st = null;
		ResultSet rst = null;
		ResultSet rs = null;

		String resourceTableSql = "";// 原sql
		String createTableSql = ""; // 目标创建sql
		// TODO ORC
		String table_type = "ORC";// 表类型(现场确认不管什么类型最终都是orc格式)

		String HIVE_STORE_FORMAT = ParamUtil.getParamValue("HIVE_STORE_FORMAT");
		table_type = HIVE_STORE_FORMAT;

		boolean is_transactional = false; // 是否有事务

		//String sql = "show create table "+sourceOwner+"." + srcTableName;
		
		String sql = "show create table " + srcTableName;
		try {
			st = srcCon.createStatement();
			st.execute("use "+sourceOwner);
			rst = st.executeQuery(sql);

			while (rst != null && rst.next()) {
				resourceTableSql += rst.getString("createtab_stmt") + "\n";

			}

			// //1.判断表类型
			// if(-1!=resourceTableSql.indexOf("'org.apache.hadoop.mapred.TextInputFormat'")){
			// table_type="TEXTFILE";
			// }
			// else
			// if(-1!=resourceTableSql.indexOf("'org.apache.hadoop.hive.ql.io.orc.OrcOutputFormat'")){
			// table_type="ORC";
			// }else{
			// table_type="ORC";
			// }
              
			// 2.判断是否有事务
			if (-1 != resourceTableSql.indexOf("'transactional'='true'")) {
				is_transactional = true;
			}

			// 3.提前STORED AS INPUTFORMAT 前面的语句
			String stored_befor = resourceTableSql
					.split("STORED AS INPUTFORMAT")[0].toString();// STORED AS
																	// INPUTFORMAT前面的sql

			// 创建语句去掉ROW FORMAT SERDE
			stored_befor = stored_befor.split("ROW FORMAT SERDE")[0].toString();

			// 目标sql= stored_befor + " STORED AS 表类型 "+ 事务（判断是否有事务）
			createTableSql = stored_befor
					+ " STORED AS "
					+ table_type
					+ (is_transactional ? " TBLPROPERTIES(\"transactional\"=\"true\")"
							: "");

			if (createTableSql.indexOf("WITH SERDEPROPERTIES") != -1) {// 建表语句中有WITH
																		// SERDEPROPERTIES的时候处理
				String with_pre = createTableSql.split("WITH SERDEPROPERTIES")[0]
						.toString();
				String with_after = createTableSql
						.split("WITH SERDEPROPERTIES")[1].toString();
				String stored_afer = with_after.split("STORED AS")[1]
						.toString();
				createTableSql = with_pre + " STORED AS " + stored_afer;
			}

			// 目标表都建成内部表
			//createTableSql = createTableSql.replace("CREATE EXTERNAL TABLE","CREATE TABLE");

			return createTableSql;
		} catch (Exception e) {
			e.printStackTrace();
			return null;

		} finally {
			try {
				if (rst != null)
					rst.close();
				if (st != null)
					st.close();
				if (rs != null)
					rs.close();
			} catch (Exception e2) {
				e2.printStackTrace();
			}
		}
	}
	public static String getCreateTempSqlByShowResourceCreate(Connection srcCon,
			String sourceOwner, String srcTableName) {

		Statement st = null;
		ResultSet rst = null;
		ResultSet rs = null;

		String resourceTableSql = "";// 原sql
		String createTableSql = ""; // 目标创建sql

		boolean is_transactional = false; // 是否有事务

		String sql = "show create table " + srcTableName;
		try {
			st = srcCon.createStatement();
			st.execute("use "+sourceOwner);
			rst = st.executeQuery(sql);

			while (rst != null && rst.next()) {
				resourceTableSql += rst.getString("createtab_stmt") + "\n";

			}
		
			// 2.判断是否有事务
			if (-1 != resourceTableSql.indexOf("'transactional'='true'")) {
				is_transactional = true;
			}

			// 3.提前STORED AS INPUTFORMAT 前面的语句
		//	String stored_befor = resourceTableSql.split("STORED AS INPUTFORMAT")[0].toString();// STORED AS
																	// INPUTFORMAT前面的sql
			String stored_befor = resourceTableSql.split("ROW FORMAT DELIMITED")[0].toString();

			// 创建语句去掉ROW FORMAT SERDE
			stored_befor = stored_befor.split("ROW FORMAT SERDE")[0].toString();

			// 目标sql= stored_befor + " STORED AS 表类型 "+ 事务（判断是否有事务）
			createTableSql = stored_befor
					+ " STORED AS TEXTFILE   "
					+ (is_transactional ? " TBLPROPERTIES(\"transactional\"=\"true\")"
							: "");

			if (createTableSql.indexOf("WITH SERDEPROPERTIES") != -1) {// 建表语句中有WITH
																		// SERDEPROPERTIES的时候处理
				String with_pre = createTableSql.split("WITH SERDEPROPERTIES")[0]
						.toString();
				String with_after = createTableSql
						.split("WITH SERDEPROPERTIES")[1].toString();
				String stored_afer = with_after.split("STORED AS")[1]
						.toString();
				createTableSql = with_pre + " STORED AS " + stored_afer;
			}

			// 目标表都建成内部表
			createTableSql = "CREATE  TABLE "+sourceOwner+"."+srcTableName +TEMPTABLESUFFIX+" "+createTableSql.substring(createTableSql.indexOf("("));

			return createTableSql;
		} catch (Exception e) {
			e.printStackTrace();
			return null;

		} finally {
			try {
				if (st != null)
					st.close();
				if (rst != null)
					rst.close();
				if (rs != null)
					rs.close();
			} catch (Exception e2) {
				e2.printStackTrace();
			}
		}
	}
	/**
	 * TODO INCEPTOR目标库中创建表
	 * @param srcCon
	 * @param srcTableName
	 * @param tgtTableName
	 * @param tableOwner
	 * @param targetOwner
	 * @throws Exception
	 */
	public static String getXHTargetCreateSql(Connection srcCon, 
			 String tableOwner,
			 String srcTableName,
			 String targetOwner, 
			 String tgtTableName
			) throws Exception {
		
		StringBuilder strBuf = new StringBuilder();
		try {
			// 开始构造创建sql语句
			strBuf.append("CREATE TABLE " + targetOwner+"."+tgtTableName);
			Statement srcStmt = srcCon.createStatement();

			// 列
			int column_num = 0;
			String column_string = "";
			String srcRs_columns_sql = "select column_id,column_name,column_type,commentstring,default_value,nullable  "
					+ "from system.columns_v  where database_name='"
					+ tableOwner
					+ "' and table_name='"
					+ srcTableName
					+ "' order by column_id asc";
			ResultSet srcRs = srcStmt.executeQuery(srcRs_columns_sql);

			while (null != srcRs && srcRs.next()) {
				column_num = column_num + 1;
				String column_name = srcRs.getString("column_name");
				String column_type = srcRs.getString("column_type");
				String column_comment = srcRs.getString("commentstring");
				column_string = column_string
						+ (column_name + " " + column_type + " COMMENT '"
								+ column_comment + "',");
			}
			if (column_num > 0) {
				column_string = "(" + column_string + ")";
				column_string = column_string.replace(",)", ")");
				strBuf.append(column_string);
			}

			// 分区
			//String partition_sql = "select distinct(partition_key) from system.partitions_v where database_name='"+ tableOwner + "' and table_name='" + srcTableName + "'";
			String partition_sql = "DESCRIBE FORMATTED "+ tableOwner + "." + srcTableName ;
			srcRs = srcStmt.executeQuery(partition_sql);
			int partition_key_number = 0;
			 StringBuffer partSql = new StringBuffer(); 
			 boolean flage=false;
			while (null != srcRs && srcRs.next()) {
				partition_key_number = partition_key_number + 1;
				//partition_key_string = srcRs.getString("partition_key") + " STRING,";
				 String col_name=	srcRs.getString(1).trim();
				 if(col_name.startsWith("# Partition Information")) {
					 flage=true;
					 continue;
				 }
				 if(col_name.startsWith("# Category")) {
					 continue;
				 }
				 if(col_name.startsWith("# Detailed Table Information")) {
					 break;
				 }
				 if(flage) {
					 partSql.append(col_name).append("  ").append(srcRs.getString(2).trim()).append(" ,");
				 }
			}
			String partition_key_string= partSql.substring(0, partSql.length()>0?partSql.length()-1:0);
			if (!"".equals(partition_key_string)) {
				String paritioned_string = " PARTITIONED BY("
						+ partition_key_string + ")";
				paritioned_string = paritioned_string.replace(",)", ")");
				strBuf.append(paritioned_string);

			}

			// 分桶
			String bucket_sql = "select bucket_column,bucket_number from system.buckets_v where database_name='"
					+ tableOwner + "' and table_name='" + srcTableName + "' ";
			srcRs = srcStmt.executeQuery(bucket_sql);
			while (null != srcRs && srcRs.next()) {

				String bucket_column = srcRs.getString("bucket_column");
				int bucket_number = srcRs.getInt("bucket_number");
				strBuf.append(" CLUSTERED BY (" + bucket_column + ") INTO "
						+ bucket_number + " BUCKETS ");

			}
			
			String target_store_format = ParamUtil.getParamValue("HIVE_STORE_FORMAT");
			
			if("ORC".equalsIgnoreCase(target_store_format)){
				strBuf.append(" STORED AS ORC  ");
			}
			else if("sequencefile".equalsIgnoreCase(target_store_format)){
				strBuf.append(" STORED AS sequencefile "); 
			}
			else if("textfile".equalsIgnoreCase(target_store_format)){
				strBuf.append(" STORED AS textfile "); 
			}
			   
			// 构造创建sql完毕
			String cteate_sql = strBuf.toString();
			return cteate_sql;

		} catch (Exception e) {
			e.printStackTrace();
			return "";
		}

	}
	/**
	 * 判断是否分区表
	 * 
	 * @param sourceConn
	 * @param sourceOwner
	 * @param sourceTable
	 * @return
	 */
	public static boolean isPartition(Connection sourceConn,
			String sourceOwner, String sourceTable) {
		boolean flag = false;
		try {
			Statement st = sourceConn.createStatement();
			String part_sql = "desc " + sourceOwner + "." + sourceTable;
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
	 * 获取分区表分区地段
	 * 
	 * @param sourceConn
	 * @param sourceOwner
	 * @param sourceTable
	 * @return
	 */
	public static List<String> getPartitionFields(Connection sourceConn,
			String sourceOwner, String sourceTable) {
		boolean flag = false;
		List<String> list = new ArrayList<String>();
		try {
			Statement st = sourceConn.createStatement();
			String part_sql = "desc " + sourceOwner + "." + sourceTable;
			ResultSet rs = st.executeQuery(part_sql);
			while (null != rs && rs.next()) {
				String col_name = rs.getString("col_name");
				if ("# Partition Information".equalsIgnoreCase(col_name)) {
					flag = true;
					continue;
				}
				if (flag) {
					if (!"#col_name"
							.equalsIgnoreCase(col_name.replace(" ", ""))
							&& (!"".equals(col_name))) {
						list.add(col_name);
					}
				}
			}
			rs.close();
			st.close();
		} catch (SQLException e) {
			flag = false;
			// e.printStackTrace();
		}
		return list;
	}

	/**
	 * 获取Hive表的字段名称
	 * 
	 * @param IsSysCount
	 * @param tableOwner
	 * @param tableName
	 * @param sourceConn
	 * @returnl
	 * @throws SQLException
	 */
	public static long getTableCount(String IsSysCount, String tableOwner,
			String tableName, Connection sourceConn) throws SQLException {

		boolean isPartition = HiveHelper.isPartition(sourceConn, tableOwner,
				tableName);
		String count_sql = "";
		Statement statement = null;
		ResultSet rstSrc = null;
		long total_num = 0;// 表总行数
		long start=System.currentTimeMillis();
		try {
			statement = sourceConn.createStatement();
			executeMapreduceJob(statement);
			if (isPartition) {
				// 获取分区表的数量（由于生产环境会对Hive进行限制，在做查询与统计的时候必须有分区的条件）
				StringBuffer sb = new StringBuffer();
				List<String> part_list = HiveHelper.getPartitionFields(
						sourceConn, tableOwner, tableName);
				for (String partitionField : part_list) {
					sb.append(partitionField).append(" is not null and ");
				}
				sb.append("1=1");
				count_sql = "select count(1) from " + tableOwner + "." + tableName+ " where " + sb.toString();
				count_sql = StringUtils.stripEnd(count_sql, "and 1=1")+" limit 1";
				logger.info(String.format("开始统计表数量[%s]",count_sql));
				rstSrc = statement.executeQuery(count_sql);
				if ((rstSrc != null) && (rstSrc.next())) {
					total_num += rstSrc.getLong(1);
				}
			} else {
				// 非分区表
				if ("Y".equals(IsSysCount)) {
					count_sql = "select count(1) from " + tableOwner + "."+ tableName +" limit 1";
				} else {
					count_sql = "select count(1) from " + tableOwner + "."+ tableName+" limit 1";
				}
				logger.info(String.format("开始统计表数量[%s]",count_sql));
				rstSrc = statement.executeQuery(count_sql);
				while ((rstSrc != null) && (rstSrc.next())) {
					total_num = rstSrc.getLong(1);
				}
			}
			logger.info(String.format("统计表[%s]数量[%d],统计表数量耗时[%f]秒",(tableOwner + "."+ tableName ), total_num,(System.currentTimeMillis()-start)/1000.0));
		} catch (SQLException e) {
			logger.error("异常信息：" + e.getMessage() + "执行count_sql=：" + count_sql);
			e.printStackTrace();
		} finally {
			try {
				if (rstSrc != null) {
					rstSrc.close();
				}
				rstSrc = null;
				if (statement != null) {
					statement.close();
				}
				statement = null;
			} catch (Exception e) {
				logger.error(e.getMessage());
			}
		}
		return total_num;
	}

	/**
	 * 获取分页执行sql
	 * 
	 * @param tableOwner
	 * @param tableName
	 * @param columns
	 * @param splitNumber
	 * @param sourceConn
	 * @return
	 * @throws SQLException
	 */
	public static List<String> getPagingTableSQL(String IsSysCount,
			String tableOwner, String tableName, String columns,
			long splitNumber, Connection sourceConn, long total)
			throws SQLException {

		String strQuery = "";
		List<String> list = new ArrayList<String>();

		if (total <= 0) {
			if ("Y".equals(IsSysCount)) {
				strQuery = "select count(1) from " + tableOwner + "."
						+ tableName +" limit 1";
				total = DBUtils.queryCount(strQuery, sourceConn);
			}

			if (total <= 0) {
				logger.info(tableOwner + "\".\"" + tableName + ">>数量量为空!");
				return null;
			}
		}

		long paging_number = splitNumber;
		if (total <= paging_number) {
			String paging_sql = "select * from  " + tableOwner + "."
					+ tableName;
			logger.info("paging_sql=" + paging_sql);
			list.add(paging_sql);
			return list;
		}
		// 表需线程数
		long tableThreadNum = 0l;
		if ((total % splitNumber) == 0) {// 整除
			tableThreadNum = total / splitNumber;
		} else {// 有余+1
			tableThreadNum = (total / splitNumber) + 1;
		}

		for (int i = 1; i <= tableThreadNum; i++) {
			// 待优化
			// select * from ( select row_number() over() row_number,* from
			// zhhr_orc) as temp where row_number between 1 and 5
			// String paging_sql ="select * from (select row_number() over()
			// row_number,* from "+tableOwner+"."+tableName+ " ) as temp where
			// row_number between "+((i-1)*splitNumber+1)+" and "+
			// i*splitNumber;
			String paging_sql = "select * from " + tableOwner + "." + tableName
					+ " where " + "abs(hash(*)%" + tableThreadNum + ")="
					+ (i - 1);
			logger.info("paging_sql=" + paging_sql);
			list.add(paging_sql);
		}

		return list;

	}

	/**
	 * 得到分区表分区信息
	 * 
	 * @param sourceConn
	 * @param tableOwner
	 * @param tableName
	 * @return
	 */
	public static List<String> getShowPartitions(Connection sourceConn,
			String tableOwner, String tableName) {
		List<String> part_list = new ArrayList<String>();
		Statement source_statement = null;
		try {
			source_statement = sourceConn.createStatement();
			ResultSet rs = source_statement.executeQuery("show partitions "
					+ tableOwner + "." + tableName);
			while (null != rs && rs.next()) {
				// partition
				String partition = rs.getString("partition");
				part_list.add(partition);
			}
			if (null != rs) {
				rs.close();
			}
		} catch (SQLException e) {
			e.printStackTrace();
		} finally {
			if (null != source_statement) {
				try {
					source_statement.close();
				} catch (SQLException e) {
					e.printStackTrace();
				}
			}
		}

		return part_list;
	}

	/**
	 * 获取分区分页执行sql
	 * 
	 * @param tableOwner
	 * @param tableName
	 * @param columns
	 * @param splitNumber
	 * @param sourceConn
	 * @return
	 * @throws SQLException
	 */
	public static List<String> getPartitionsPagingTableSQL(String IsSysCount,
			String tableOwner, String tableName, String columns,
			long splitNumber, Connection sourceConn, long total)
			throws SQLException {

		List<String> list = new ArrayList<String>();

		Statement source_statement = sourceConn.createStatement();
		ResultSet rs = source_statement.executeQuery("show partitions "
				+ tableOwner + "." + tableName);

		while (null != rs && rs.next()) {
			// partition
			String partition = rs.getString("partition");

			String strQuery = "";

			if (total <= 0) {
				if ("Y".equals(IsSysCount)) {
					strQuery = "select count(1) from " + tableOwner + "."
							+ tableName + " where " + partition +" limit 1";
					total = DBUtils.queryCount(strQuery, sourceConn);
				} else {
					strQuery = "select count(1) from " + tableOwner + "."
							+ tableName + " where " + partition +" limit 1";
					total = DBUtils.queryCount(strQuery, sourceConn);
				}

				if (total <= 0) {
					logger.info(tableOwner + "\".\"" + tableName + ">>数量量为空!");
					continue;
				}
			}
			// 表需线程数
			long tableThreadNum = 0l;
			if ((total % splitNumber) == 0) {// 整除
				tableThreadNum = total / splitNumber;
			} else {// 有余+1
				tableThreadNum = (total / splitNumber) + 1;
			}

			for (int i = 1; i <= tableThreadNum; i++) {
				// 待优化
				// select * from ( select row_number() over() row_number,* from
				// zhhr_orc) as temp where row_number between 1 and 5
				String thread_sql = "select * from (select row_number() over() row_number,* from "
						+ tableOwner
						+ "."
						+ tableName
						+ " where "
						+ partition
						+ " ) as temp where row_number between "
						+ ((i - 1) * splitNumber + 1)
						+ " and  "
						+ i
						* splitNumber;
				logger.info("thread_sql=" + thread_sql);
				list.add(thread_sql);
			}
		}

		if (null != rs) {
			rs.close();
			rs = null;
		}
		if (null != source_statement) {
			source_statement.close();
			source_statement = null;
		}

		return list;

	}

	/**
	 * 获取分区分页执行bean(HiveSqlBean)
	 * 
	 * @param tableOwner
	 * @param tableName
	 * @param columns
	 * @param splitNumber
	 * @param sourceConn
	 * @return
	 * @throws Exception
	 */
	public static List<HiveSqlBean> getHiveSqlBeanPartitionsPagingTableSQL(
			String IsSysCount, String tableOwner, String tableName,
			String columns, long splitNumber, Connection sourceConn,
			long total, List<String> colNames,
			JavaClassReaderInterface[] clReader) throws Exception {

		List<HiveSqlBean> list = new ArrayList<HiveSqlBean>();

		Statement source_statement = sourceConn.createStatement();
		ResultSet rs = source_statement.executeQuery("show partitions "
				+ tableOwner + "." + tableName);

		while (null != rs && rs.next()) {

			List<String> part_list = new ArrayList<String>();
			String maskPartition = "";// 用于记录分区字段是脱敏的字段
			// partition
			String partition = rs.getString("partition");
			String partition_where = "";
			int index = -1;
			if (null != partition && partition.indexOf("/") != -1) {

				String[] part = partition.split("/");
				for (String pt : part) {

					partition_where += pt.split("=")[0] + "='"
							+ pt.split("=")[1] + "' and ";
					index = colNames.indexOf(pt.split("=")[0]);// 检查是否脱敏列
					String value = pt.split("=")[1].toString();
					if (index >= 0) {
						value = clReader[index].encrypt(pt.split("=")[1]
								.toString());
					}
					part_list.add(value);
					maskPartition += pt.split("=")[0] + "=" + value + "/";
				}
				maskPartition = maskPartition.substring(0, maskPartition
						.length() - 1);
				partition_where += " 1=1 ";

			} else {
				partition_where = partition.split("=")[0] + "='"
						+ partition.split("=")[1] + "'";
				index = colNames.indexOf(partition.split("=")[0].toString());// 检查是否脱敏列
				String value = partition.split("=")[1].toString();
				if (index >= 0) {
					value = clReader[index].encrypt(partition.split("=")[1]
							.toString());
				}
				part_list.add(value);
				maskPartition = partition.split("=")[0] + "=" + value;
			}

			String strQuery = "";
			long paging_number = splitNumber;

			if ("Y".equals(IsSysCount)) {
				strQuery = "select count(1) from " + tableOwner + "."
						+ tableName + " where "
						+ URLDecoder.decode(partition_where, "utf-8") +" limit 1";
				total = DBUtils.queryCount(strQuery, sourceConn);
			} else {
				strQuery = "select count(1) from " + tableOwner + "."
						+ tableName + " where "
						+ URLDecoder.decode(partition_where, "utf-8") +" limit 1";
				total = DBUtils.queryCount(strQuery, sourceConn);
			}

			if (total <= paging_number) {
				// 如果分区查询的数量小于默认分页数，则直接查询（不使用分页）
				HiveSqlBean bean = new HiveSqlBean();
				String paging_sql = "select * from  " + tableOwner + "."
						+ tableName + " where "
						+ URLDecoder.decode(partition_where, "utf-8");
				bean.setSql(paging_sql);
				logger.info("分区sql=" + paging_sql);
				bean.setPartition(true);
				bean.setPartitionList(part_list);
				bean.setMaskPartition(maskPartition);
				list.add(bean);
			} else {
				// 表需线程数
				long tableThreadNum = 0l;
				if ((total % splitNumber) == 0) {// 整除
					tableThreadNum = total / splitNumber;
				} else {// 有余+1
					tableThreadNum = (total / splitNumber) + 1;
				}

				for (int i = 1; i <= tableThreadNum; i++) {
					HiveSqlBean bean = new HiveSqlBean();
					String paging_sql = "";
					// 待优化
					// select * from ( select row_number() over() row_number,*
					// from zhhr_orc) as temp where row_number between 1 and 5
					// paging_sql ="select * from (select row_number() over()
					// row_number,* from "+tableOwner+"."+tableName+" where
					// "+partition_where+ " ) as temp where row_number between
					// "+((i-1)*splitNumber+1)+" and "+ i*splitNumber;
					paging_sql = "select * from " + tableOwner + "."
							+ tableName + " where "
							+ URLDecoder.decode(partition_where, "utf-8")
							+ " and abs(hash(*)%" + tableThreadNum + ")="
							+ (i - 1);
					logger.info("分区分页sql=" + paging_sql);
					bean.setSql(paging_sql);
					bean.setPartition(true);
					bean.setPartitionList(part_list);
					bean.setMaskPartition(maskPartition);
					list.add(bean);
				}
			}

		}

		if (null != rs) {
			rs.close();
			rs = null;
		}
		if (null != source_statement) {
			source_statement.close();
			source_statement = null;
		}

		return list;

	}

	/**
	 * 落hdfs的sql线程(一表只一个线程)
	 * 
	 * @param tableOwner
	 * @param tableName
	 */
	public static List<String> getTableSql_singleThread(String tableOwner,
			String tableName) {

		List<String> list = new ArrayList<String>();
		String thread_sql = "select * from  " + tableOwner + "." + tableName;
		logger.info("land hdfs single sql =" + thread_sql);
		list.add(thread_sql);
		return list;

	}

	/**
	 * 获取Hive表字段分割符(Hive 默认分隔符为:\001)
	 * 
	 * @param TableTask
	 * @return 分隔符
	 */
	public static String getHiveFieldsTerminated(TableTask tableTask) {

		String sql = tableTask.getCreateTableSql();
		if (sql.indexOf("FIELDS TERMINATED BY") > 0) {
			// 指定分割符
			String sql_after = sql.split("FIELDS TERMINATED BY")[1];
			int fistIndex = sql_after.indexOf("'");
			int secondIndex = sql_after.indexOf("'", fistIndex + 1);
			String temp = sql_after.substring(fistIndex + 1, secondIndex);
			temp = StringEscapeUtils.unescapeJava(temp);// 转义字符
			return temp;
		} else {
			// 默认分隔符
			return "\001";
		}

	}
	
	/**
	 * 获取Hive表字段分割符(Hive 默认分隔符为:\001)
	 * 
	 * @param TableTask
	 * @return 分隔符
	 */
	public static String getHiveFieldsTerminated(Connection hiveConn,String tableOwner,
			String tableName) {
		Statement st = null;
		ResultSet rs = null;
		
		String sql = "show create table " + tableOwner + "." + tableName;
		String tableCreateInfo = "";
		try {
			st = hiveConn.createStatement();
			rs = st.executeQuery(sql);		
			while (rs != null && rs.next()) {
				tableCreateInfo += rs.getString("createtab_stmt") + "\n";
			}
		} catch (SQLException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
			
		if (tableCreateInfo.indexOf("FIELDS TERMINATED BY") > 0) {
			// 指定分割符
			String sql_after = tableCreateInfo.split("FIELDS TERMINATED BY")[1];
			int fistIndex = sql_after.indexOf("'");
			int secondIndex = sql_after.indexOf("'", fistIndex + 1);
			String temp = sql_after.substring(fistIndex + 1, secondIndex);
			temp = StringEscapeUtils.unescapeJava(temp);// 转义字符
			return temp;
		} else {
			// 默认分隔符
			return "\001";
		}
	}
	/**
	 * 获取Hive数组分割符(Hive 默认分隔符为:\002)
	 * 
	 * @param TableTask
	 * @return 分隔符
	 */
	public static String getHiveArrayFieldsTerminated(TableTask tableTask) {

		String sql = tableTask.getCreateTableSql();
		if (sql.indexOf("COLLECTION ITEMS TERMINATED BY") > 0) {
			// 指定分割符
			String sql_after = sql.split("COLLECTION ITEMS TERMINATED BY")[1];
			int fistIndex = sql_after.indexOf("'");
			int secondIndex = sql_after.indexOf("'", fistIndex + 1);
			String temp = sql_after.substring(fistIndex + 1, secondIndex);
			temp = StringEscapeUtils.unescapeJava(temp);// 转义字符
			return temp;
		} else {
			// 默认分隔符
			return "\002";
		}

	}
	/**
	 * 删除hdfs文件系统中临时文件或文件夹
	 * 
	 * @param targetConn
	 *            目标源
	 * @param filePath
	 *            需要删除的文件目录或文件
	 */
	public static void deleteHDFSTempFiles(Connection targetConn,
			String filePath) {
		//公司:dfs -rm -r  $PATH;
		//现场：hadoop fs -rm -r -skipTrash '$PATH'
		Helper helper = new Helper();
		String sql_delete_hdfs = helper.getSqlByActivityKey("HIVE","DELETE_HDFS_DATA");
		sql_delete_hdfs = sql_delete_hdfs.replace("$PATH", filePath);
		Statement target_statement = null;
		try {
			target_statement = targetConn.createStatement();
			logger.info("删除目标HDFS文件 sql_delete_hdfs=" + sql_delete_hdfs);
			// 在hive中执行hdfs中的命令一定要注意命令前不能有空格，不然会报错。
			target_statement.execute(sql_delete_hdfs);
		} catch (SQLException e) {
			logger.info("删除提示：目标HDFS没有" + filePath + "文件目录或目录下无文件！ 信息："+e.getMessage());
			// e.printStackTrace();
		} finally {
			if (null != target_statement) {
				try {
					target_statement.close();
				} catch (SQLException e) {
					e.printStackTrace();
				}
			}
		}
	}
	/**
	 * 删除hdfs文件系统中临时文件或文件夹,中信银行在beeline中没有赋予操作hdfs 的权限只能使用java来删除hdfs 文件
	 * 
	 * @param filePath 需要删除的文件目录或文件
	 */
	public static void deleteHDFSTempFiles(FileSystem fs,String filePath) {
		
	/*	String targetFilePath = ParamUtil.getParamValue("HIVE_TARGET_HDFS_PATH_PRE") ;
		Configuration targetConf = new Configuration();
		String HIVE_TARGET_HDFS_USER = ParamUtil.getParamValue("HIVE_TARGET_HDFS_USER");*/
		try {
			//FileSystem fs = FileSystem.get(URI.create(targetFilePath),targetConf, HIVE_TARGET_HDFS_USER);
			Path path = new Path(filePath);
			fs.delete(path,true);
			logger.info("删除提示：目标HDFS= " + filePath + "目录下文件删除成功！");	
		} catch (IOException e) {
			logger.error("删除提示：目标HDFS= " + filePath + "目录下文件删除异常！");	
			e.printStackTrace();
		}/* catch (InterruptedException e) {
			logger.error("删除提示：目标HDFS" + filePath + "目录下文件删除成功！");	
			e.printStackTrace();
		}*/
		
		/*
	
		Helper helper = new Helper();
		String sql_delete_hdfs = helper.getSqlByActivityKey("HIVE","DELETE_HDFS_DATA");
		String hive_target_hdfs_user = ParamUtil.getParamValue("HIVE_TARGET_HDFS_USER");
		sql_delete_hdfs = sql_delete_hdfs.replace("$PATH", filePath);
		try {
			logger.info("使用java程序来删除目标HDFS文件 sql_delete_hdfs=" + sql_delete_hdfs);
			// 在hive中执行hdfs中的命令一定要注意命令前不能有空格，不然会报错。
			Process process = Runtime.getRuntime().exec(sql_delete_hdfs);
			
			BufferedReader br = new BufferedReader(new InputStreamReader(process.getErrorStream()));  
            StringBuffer sb = new StringBuffer();  
            String line="";  
            while ((line = br.readLine()) != null) {  
                sb.append(line).append("\n");  
            } 
            br.close();
			int exitValue =process.waitFor();
			
			if(line!=null){
	            logger.warn("删除提示： 发回执行代码："+exitValue+" 删除目标HDFS出现异常信息："+ sb.toString());	
			}else{
				logger.info("删除提示：目标HDFS" + filePath + "目录下文件删除成功！");	
			}
		
             
		} catch (InterruptedException e) {
			logger.warn("删除提示：目标HDFS没有" + filePath + "文件目录或目录下无文件！InterruptedException 信息："+ e.getMessage());
		} catch (IOException e) {
			logger.warn("删除提示：目标HDFS没有" + filePath + "文件目录或目录下无文件！IOException 信息："+ e.getMessage());
		}
	*/}
	
	public static void deleteHDFSTempFiles2(FileSystem fs,String filePath) {
		

		try {
			//FileSystem fs = FileSystem.get(URI.create(targetFilePath),targetConf, HIVE_TARGET_HDFS_USER);
			Path path = new Path(filePath);
			FileStatus files[] = fs.listStatus(path);
			 for (FileStatus file : files) {
				     fs.delete(file.getPath(),true);
		     }  
			//fs.delete(path,true);
			logger.info("删除提示：目标HDFS= " + filePath + "目录下文件删除成功！");	
		} catch (IOException e) {
			logger.error("删除提示：目标HDFS= " + filePath + "目录下文件删除成功！");	
			e.printStackTrace();
		}/* catch (InterruptedException e) {
	
	*/}
	/**
	 * hive创建目标表
	 * 
	 * @param targetConn
	 * @param tableTask
	 * @throws SQLException
	 */
	public static void createTargetTable(Connection sourceConn,
			Connection targetConn, TableTask tableTask,
			boolean isPartitionTable, Set<String> maskPartition_set)
			throws SQLException {

		Statement st_target_create = targetConn.createStatement();
		st_target_create.execute("use " + tableTask.getTargetTableOwner());// 切换到目标库
		logger.info("use " + tableTask.getTargetTableOwner());

		String sql_create = tableTask.getCreateTableSql();
		String sql_trunsactional="";
		if(sql_create.contains("TBLPROPERTIES(\"transactional\"=\"true\")")){
			//如果建表语句中包含 ("transactional"="true") 需要把事物的语句放到location 后
			sql_create=sql_create.substring(0,sql_create.indexOf( "TBLPROPERTIES(\"transactional\"=\"true\")"));
			sql_trunsactional="TBLPROPERTIES(\"transactional\"=\"true\")";
		}
		String HIVE_TARGET_HDFS_PATH = ParamUtil.getParamValue("HIVE_TARGET_HDFS_PATH");
		String path_temp = HIVE_TARGET_HDFS_PATH.split("://")[1].toString();
		String path_final = path_temp.substring(path_temp.indexOf("/"),path_temp.length());
		
		if("".equals(path_temp)||"/".equals(path_temp)){
			sql_create+=" location '"+getTableLocation( sourceConn, tableTask.getTableOwner(), tableTask.getTableName())+"' " +sql_trunsactional;
		}else{
			sql_create+=" location '"+path_final.substring(0,path_final.length()-1)+getTableLocation( sourceConn, tableTask.getTableOwner(), tableTask.getTableName())+"' " +sql_trunsactional;
		}
		
		logger.info("创建目标表sql:" + sql_create);
		st_target_create.execute(sql_create);

		

		String tableColumns = getTableColumns(tableTask);
		// 分区表增加分区信息
		if (isPartitionTable) {
			for (String partition : maskPartition_set) {
				String part_target_where = "";
				String par_temp_where = "";
				if (null != partition && partition.indexOf("/") != -1) {
					// 2个或2个以上分区
					String[] part = partition.split("/");
					part_target_where += "(";

					for (String pt : part) {
						String value = pt.split("=")[1].toString();
						part_target_where += pt.split("=")[0] + "='" + value
								+ "',";
						par_temp_where += pt.split("=")[0] + "='" + value
								+ "' and ";
					}
					part_target_where += ")";
					part_target_where = part_target_where.replace(",)", ")");
					par_temp_where += " 1=1";
				} else {
					// 1个分区
					part_target_where = "(" + partition.split("=")[0] + "='"
							+ partition.split("=")[1] + "')";
					par_temp_where = partition.split("=")[0] + "='"
							+ partition.split("=")[1] + "'";
				}
				//overwrite
				String insert_sql = "insert into table "
						+ tableTask.getTargetTableOwner() + "."
						+ tableTask.getTargetTableName() + " partition "
						+ part_target_where + " select " + tableColumns
						+ " from " + tableTask.getTargetTableOwner() + ".temp_"
						+ tableTask.getTargetTableName() + " where "
						+ par_temp_where;

				logger.info("分区目标表  insert_sql=" + insert_sql);
				st_target_create.execute(insert_sql);

			}

		} else {
			// 不是分区表 overwrite
			String insert_sql = "insert into table "
					+ tableTask.getTargetTableOwner() + "."
					+ tableTask.getTargetTableName() + " select "
					+ tableColumns + " from " + tableTask.getTargetTableOwner()
					+ ".temp_" + tableTask.getTargetTableName();

			logger.info("目标表  insert_sql=" + insert_sql);
			st_target_create.execute(insert_sql);
		}
		st_target_create.close();
	}
	/**
	 * insert overwrite 目标表数据
	 * @param targetConn
	 * @param tableTask
	 * @throws SQLException
	 */
	public static void insertOverwriteTargetTable(Connection sourceConn,
			Connection targetConn, TableTask tableTask,
			boolean isPartitionTable, Set<String> maskPartition_set)
			throws SQLException {

		Statement st_target_create = targetConn.createStatement();
		st_target_create.execute("use " + tableTask.getTargetTableOwner());// 切换到目标库
		logger.info("use " + tableTask.getTargetTableOwner());

		// Hive 中如果表中支持事物，就不能insert overwrite
	//	boolean isTransactional =tableTask.getCreateTableSql().contains("(\"transactional\"=\"true\")");
		
		String tableColumns = getTableColumns(tableTask);
		// 分区表增加分区信息
		if (isPartitionTable) {
			for (String partition : maskPartition_set) {
				String part_target_where = "";
				String par_temp_where = "";
				if (null != partition && partition.indexOf("/") != -1) {
					// 2个或2个以上分区
					String[] part = partition.split("/");
					part_target_where += "(";

					for (String pt : part) {
						String value = pt.split("=")[1].toString();
						part_target_where += pt.split("=")[0] + "='" + value
								+ "',";
						par_temp_where += pt.split("=")[0] + "='" + value
								+ "' and ";
					}
					part_target_where += ")";
					part_target_where = part_target_where.replace(",)", ")");
					par_temp_where += " 1=1";
				} else {
					// 1个分区
					part_target_where = "(" + partition.split("=")[0] + "='"
							+ partition.split("=")[1] + "')";
					par_temp_where = partition.split("=")[0] + "='"
							+ partition.split("=")[1] + "'";
				}
				//overwrite
				String insert_sql = "insert overwrite table "
						+ tableTask.getTargetTableOwner() + "."
						+ tableTask.getTargetTableName() + " partition "
						+ part_target_where + " select " + tableColumns
						+ " from " + tableTask.getTargetTableOwner() + ".temp_"
						+ tableTask.getTargetTableName() + " where "
						+ par_temp_where;

				logger.info("分区目标表  insert_sql=" + insert_sql);
				st_target_create.execute(insert_sql);

			}

		} else {
			// 不是分区表 overwrite
			String insert_sql = "insert overwrite table "
					+ tableTask.getTargetTableOwner() + "."
					+ tableTask.getTargetTableName() + " select "
					+ tableColumns + " from " + tableTask.getTargetTableOwner()
					+ ".temp_" + tableTask.getTargetTableName();

			logger.info("insert_sql=" + insert_sql);
			st_target_create.execute(insert_sql);
		}
		//如果源表支持事务，insert overwrite 后，需要增加事务。
	/*	if(isTransactional){
			String alter_sql ="alter table "+ tableTask.getTargetTableOwner() + "."
				   + tableTask.getTargetTableName() 
				   + " set TBLPROPERTIES ('transactional'='true')";
			logger.info("alter_sql=" + alter_sql);
			st_target_create.execute(alter_sql);
		}*/
		st_target_create.close();
	}
	public static String getTableColumns(TableTask tableTask) {
		TableColumnsTaskMapper tctm = (TableColumnsTaskMapper) SpringUtil
				.getBean("tableColumnsTaskMapper");
		List<TableColumnTaskBean> tcbList = tctm
				.getTableColumnsTaskBeanListByTableId(tableTask.getTableId());

		String returnString = "";
		StringBuffer clumns = new StringBuffer();
		for (TableColumnTaskBean tcb : tcbList) {
			if (!"partition_key".equalsIgnoreCase(tcb.getDescription())) {
				clumns.append(tcb.getColumnName()).append(",");
			}
		}
		clumns.append(")");
		returnString = clumns.toString().replace(",)", "");

		return returnString;
	}

	/**
	 * 根据参数drop目标表
	 * 
	 * @param targetConn
	 * @param tableTask
	 */
	public static void dropTargetTableByPara(Connection targetConn,
			TableTask tableTask) {
		try {
			Statement st_target = targetConn.createStatement();
			st_target.execute("use " + tableTask.getTargetTableOwner());// 切换到目标库

			String check_target_table = "show tables like '"
					+ tableTask.getTargetTableName() + "'";
			ResultSet rs_check = st_target.executeQuery(check_target_table);

			if (null != rs_check && rs_check.next()) {
				// 有目标表的情况下
				if ("Y".equalsIgnoreCase(tableTask.getRebuildTarget())) {
					//禁用表的受保护状态
					String alterSql = "ALTER TABLE "+tableTask.getTargetTableOwner()+"."+tableTask.getTargetTableName()+" DISABLE NO_DROP";
					logger.info("禁用表的NO_DROP SQL:" + alterSql);
					st_target.execute(alterSql);
					// 重建目标表:N不重建;Y重建',
					// 当目标数据库有目标表清空下，先drop目标表表
					String filePath=getTableLocation(targetConn,tableTask.getTargetTableOwner(),tableTask.getTargetTableName());
					String drop_sql = "drop table "+ tableTask.getTargetTableName();
					logger.info("创建目标表前首先删除目标表 SQL:" + drop_sql);
					//如果目标表是外部表，还需要删除目标表的临时文件
					deleteHDFSTempFiles(targetConn,filePath);
					st_target.execute(drop_sql);
				}

			}

			rs_check.close();
			st_target.close();
		} catch (SQLException e) {
			e.printStackTrace();
		}
	}

	/**
	 * hive删除临时外部目标表
	 * 
	 * @param targetConn
	 * @param tableTask
	 * @throws SQLException
	 */
	public static void dropTemporaryTargetTable(Connection targetConn,
			TableTask tableTask) throws SQLException {

		Statement st_target_create = targetConn.createStatement();

		st_target_create.execute("use " + tableTask.getTargetTableOwner());// 切换到目标库

		String check_target_table = "show tables like 'temp_"
				+ tableTask.getTargetTableName() + "'";
		ResultSet rs_check = st_target_create.executeQuery(check_target_table);

		if (null != rs_check && rs_check.next()) {
			StringBuffer sql_drop = new StringBuffer();
			sql_drop.append("drop table ").append(
					tableTask.getTargetTableOwner()).append(".temp_").append(
					tableTask.getTargetTableName());

			logger.info("删除临时目标表sql:" + sql_drop);
			st_target_create.execute(sql_drop.toString());
		}

		rs_check.close();
		st_target_create.close();

	}

	/**
	 * 脱敏完成后跟新目标表数量
	 * 
	 * @param targetConn
	 * @param isAccumulator
	 * @throws SQLException
	 */
	public static void updateTargetTableCount(Connection targetConn,
			TableTask tableTask)  {

		Long count=0L;
		try {
			count = HiveHelper.getTableCount("Y", tableTask
					.getTargetTableOwner(), tableTask.getTargetTableName(),
					targetConn);
		} catch (SQLException e) {
			e.printStackTrace();
		}
		TableTaskMapper ttm = (TableTaskMapper) SpringUtil.getBean("tableTaskMapper");
		ttm.updateTableTargetCount(tableTask.getTableId(), count);
	}
	public static void updateSouceTableCount(Connection sourceConn,TableTask tableTask)  {

		Long count=0L;
		try {
			count = HiveHelper.getTableCount("Y", tableTask
					.getTableOwner(), tableTask.getTableName(),
					sourceConn);
		} catch (SQLException e) {
			e.printStackTrace();
		}
		TableTaskMapper ttm = (TableTaskMapper) SpringUtil.getBean("tableTaskMapper");
		ttm.updateSourceCount(tableTask.getTableId(), count);
	}
	public static void updateLocalTableCount(Connection sourceConn,
			TableTask tableTask)  {

		Long count=0L;
		try {
			count = HiveHelper.getTableCount("Y", tableTask.getTableOwner(), tableTask.getTableName(),sourceConn);
		} catch (SQLException e) {
			e.printStackTrace();
		}
		TableTaskMapper ttm = (TableTaskMapper) SpringUtil.getBean("tableTaskMapper");
		ttm.updateSourceCount(tableTask.getTableId(), count);
	}
	/**
	 * hive目标创建外部临时表
	 * 
	 * @param targetConn
	 * @param tableTask
	 * @throws SQLException
	 * @throws Exception
	 */
	public static boolean createExternalTargetTable(Connection sourceConn,
			Connection targetConn, Task task, TableTask tableTask,
			boolean isPartitionTable, String HIVE_TARGET_HDFS_PATH,
			Set<String> maskPartition_set) throws SQLException {
		// boolean isExternal=false;
		Statement st_target_create = targetConn.createStatement();
		st_target_create.execute("use " + tableTask.getTargetTableOwner());// 切换到目标库
		logger.info("use " + tableTask.getTargetTableOwner());

		String sql_create = tableTask.getCreateTableSql();

		if (sql_create.indexOf("STORED AS") != -1) {// 截取STORED AS前sql
			sql_create = sql_create.split("STORED AS")[0].toString();
			//
		}

		String befor_table = sql_create.split("TABLE")[0].toString();
		String after_and_table = sql_create.substring(
				sql_create.indexOf("`") + 1, sql_create.length()).trim();
		if (befor_table.indexOf("EXTERNAL") == -1) {
			// 截取CREATE 变成 CREATE EXTERNAL
			befor_table = befor_table.replace("CREATE",
					"CREATE EXTERNAL TABLE `temp_").trim();
			sql_create = befor_table + after_and_table;
		} else {
			// 外部表,截取CREATE 变成 CREATE EXTERNAL
			// if(after_and_table.indexOf("org.apache.hadoop.hive.ql.io.orc.OrcSerde")!=-1){
			// 外部orc 表

			befor_table = "CREATE EXTERNAL TABLE `temp_";
			// after_and_table=after_and_table.split("ROW FORMAT
			// SERDE")[0].toString();
			sql_create = befor_table + after_and_table;
			// }

		}

		String path_temp = HIVE_TARGET_HDFS_PATH.split("://")[1].toString();
		String path_final = path_temp.substring(path_temp.indexOf("/"),
				path_temp.length());
		// 创建临时表指定存储格式为 TEXTFILE
		// (Hive 默认存储格式为TEXTFILE，有些生产环境会修改为ORC,会报错: Execution Error, return code
		// 2 from org.apache.hadoop.hive.ql.exec.mr.MapRedTask)
		String sql_create_external = sql_create
				+ "  STORED AS TEXTFILE  location '" + path_final
				+ tableTask.getTargetTableOwner() + "/"
				+ tableTask.getTargetTableName() + "'";

		logger.info("创建临时目标表sql:" + sql_create_external);
		st_target_create.execute(sql_create_external);

		// 分区表增加分区信息
		if (isPartitionTable) {
			for (String partition : maskPartition_set) {
				String partition_where = "";
				String partition_location = "";

				if (null != partition && partition.indexOf("/") != -1) {
					// 2个或2个以上分区
					String[] part = partition.split("/");
					partition_where += "(";
					for (String pt : part) {
						String value = pt.split("=")[1].toString();
						partition_where += pt.split("=")[0] + "='" + value
								+ "',";
						partition_location += value + "/";
					}
					partition_where += ")";
					partition_where = partition_where.replace(",)", ")");
				} else {
					// 1个分区
					partition_where = "(" + partition.split("=")[0] + "='"
							+ partition.split("=")[1] + "')";
					partition_location = partition.split("=")[1].toString();
				}
				String temp = ".temp_";
				// TODO 1.去外部临时表
				// if(isExternal){
				// //外部表
				// temp=".";
				// }
				String alert_sql = "alter table "
						+ tableTask.getTargetTableOwner() + temp
						+ tableTask.getTargetTableName() + " add partition "
						+ partition_where + " location '" + partition_location
						+ "'";
				logger.info("临时分区目标表 alert_sql=" + alert_sql);
				st_target_create.execute(alert_sql);

			}

		}

		st_target_create.close();

		return true;

	}

	/**
	 * 清空目标表数据
	 * 
	 * @param targetConn
	 * @param tableTask
	 * @throws SQLException
	 */
	public static void truncateTableData(Connection targetConn, Task task,
			TableTask tableTask) throws SQLException {
		// 清除目标：subcategory=='Y' 清除
		if (null != tableTask.getSubcategory() && "Y".equalsIgnoreCase(tableTask.getSubcategory())) {
			//外部表不能 truncate table 所以不能使用
		/*	Statement target_create = targetConn.createStatement();
			String trucate_table = "truncate table "
					+ tableTask.getTargetTableName();
			logger.debug("trucate_table:" + trucate_table);
			boolean flag = target_create.execute(trucate_table);
			logger.debug(flag + ":" + flag);
			target_create.close();*/
			String filePath=getTableLocation(targetConn,tableTask.getTargetTableOwner(),tableTask.getTargetTableName())+"/*";
			//如果目标表是外部表，还需要删除目标表的临时文件
			deleteHDFSTempFiles(targetConn,filePath);

		}

	}
	/**
	 * 清空目标表数据，
	 * 如果是外部表使用hadoop命令直接删除数据
	 * 中信银行在beeline中没有赋予操作hdfs 的权限只能使用java来删除hdfs 文件
	 * @param targetConn
	 * @param tableTask
	 * @throws SQLException
	 */
	public static void truncateTableDataByHdoopCommand(FileSystem fs,Connection targetConn, Task task,TableTask tableTask) throws SQLException {
		// 清除目标：subcategory=='Y' 清除
		if (null != tableTask.getSubcategory() && "Y".equalsIgnoreCase(tableTask.getSubcategory())) {
			//外部表不能 truncate table 所以不能使用
			String filePath=getTableLocation(targetConn,tableTask.getTargetTableOwner(),tableTask.getTargetTableName());
			//如果目标表是外部表，还需要删除目标表的临时文件
			deleteHDFSTempFiles(fs,filePath);
		}
	}
	
	/**
	 * 清空目标表数据，
	 * 如果是外部表使用hadoop命令直接删除数据
	 * 中信银行在beeline中没有赋予操作hdfs 的权限只能使用java来删除hdfs 文件
	 * @param targetConn
	 * @param tableTask
	 * @throws SQLException
	 */
	public static void truncateTableDataByHdoopCommand2(FileSystem fs,Connection targetConn, Task task,TableTask tableTask) throws SQLException {
		
			//外部表不能 truncate table 所以不能使用
			String filePath=getTableLocation2(targetConn,tableTask.getTargetTableOwner(),tableTask.getTargetTableName());
			//如果目标表是外部表，还需要删除目标表的临时文件
			deleteHDFSTempFiles2(fs,filePath);
		
	}
	/**
	 * 创建目标表
	 * 
	 * @param targetConn
	 * @param tableTask
	 */
	public static void createTargetTableByPara(Connection targetConn,
			TableTask tableTask,Connection sourceConn) {
		try {
			Statement st_target_create = targetConn.createStatement();

			//st_target_create.execute("use " + tableTask.getTargetTableOwner());// 切换到目标库

			//String check_target_table = "show tables like '" + tableTask.getTargetTableName() + "'";
			//ResultSet rs_check = st_target_create.executeQuery(check_target_table);
			
			
			//
			String sql_create = tableTask.getCreateTableSql();
			String sql_trunsactional="";
			if(sql_create.contains("TBLPROPERTIES(\"transactional\"=\"true\")")){
				//如果建表语句中包含 ("transactional"="true") 需要把事物的语句放到location 后
				sql_create=sql_create.substring(0,sql_create.indexOf( "TBLPROPERTIES(\"transactional\"=\"true\")"));
				//设置为false ，是为了在能够执行  insert overwrite
				sql_trunsactional="TBLPROPERTIES(\"transactional\"=\"false\")";
			}
			//是否为同一集群
			//Boolean isCluster = Boolean.valueOf(ParamUtil.getParamValue("HIVE_CLUSTER_EQUAL"));
			//String hive_pre_localtion = ParamUtil.getParamValue("HIVE_PRE_LOCALTION");
			
			//String path_final = hive_pre_localtion.substring(0,hive_pre_localtion.length()-1);
			
			//if(isCluster){
				
				//sql_create+=" location '"+path_final+getTableLocation( sourceConn, tableTask.getTableOwner(), tableTask.getTableName())+"' " +sql_trunsactional;
			//}else{
				//同一集群目标表跟源表路径相同
				//sql_create+=" location '"+getTableLocation( sourceConn, tableTask.getTableOwner(), tableTask.getTableName())+"' " +sql_trunsactional;
			//}
			//
			//判断目标表是否存在；
			st_target_create.execute("use " + tableTask.getTargetTableOwner());// 切换到目标库
			boolean isTableNameExist =checkTableNameExist(st_target_create , tableTask.getTableName()) ;
			//if (null != rs_check && rs_check.next()) {
			//true 存在
			if(isTableNameExist) {
				// 有目标表的情况下
				if ("Y".equalsIgnoreCase(tableTask.getRebuildTarget())) {
					String drop_sql ="";
					try {
					//禁用表的受保护状态
					String alterSql = "ALTER TABLE "+tableTask.getTargetTableOwner()+"."+tableTask.getTargetTableName()+" DISABLE NO_DROP";
					logger.info("禁用表的NO_DROP SQL:" + alterSql);
					//st_target_create.execute(alterSql);
					// 重建目标表:N不重建;Y重建',
					// 当目标数据库有目标表清空下，先drop目标表
					 drop_sql = "drop table "+ tableTask.getTargetTableOwner()+"."+tableTask.getTargetTableName();
					logger.info("创建目标表前首先删除目标表 SQL:" + drop_sql);
					st_target_create.execute(drop_sql);
					} catch (SQLException e) {
						logger.error("创建目标表前首先删除目标表异常 SQL:" + drop_sql);
						e.printStackTrace();
					}
					//如果目标表是外部表，还需要删除目标表的临时文件 (drop表，如果外部表，有清空数据选项，所以此处不删除删除。)
//					String filePath=getTableLocation(targetConn,tableTask.getTargetTableOwner(),tableTask.getTargetTableName());
//					deleteHDFSTempFiles(targetConn,filePath);
					st_target_create.execute("use " + tableTask.getTargetTableOwner());// 切换到目标库
					logger.info("切换到目标库sql: use" + tableTask.getTargetTableOwner());
					logger.info("创建目标表sql:" + sql_create);
					st_target_create.execute(sql_create);

				//}

			} else {
			//	logger.info("创建目标表sql:" + sql_create);
			//	st_target_create.execute(sql_create);
			}
			}else {
				//true 不存在
					logger.info("目标表不存在创建目标表sql:" + sql_create);
					st_target_create.execute(sql_create);	
				
			}
				

			//rs_check.close();
			st_target_create.close();
		} catch (SQLException e) {
			e.printStackTrace();
		}
	}
	/**
	 * 
	 */
	private static boolean checkTableNameExist(Statement st_target_create ,String tableName) {
		ResultSet rs=null;
		boolean b=false;
		String sql="show tables like '"+tableName+"'";
		try {
			rs = st_target_create.executeQuery(sql);
			while (null != rs && rs.next()) {
				String col_name = rs.getString(1).trim();
				if (col_name != null) {
					b = true;
				}
			}
		} catch (SQLException e) {
			logger.warn("执行sql异常:"+sql);
		}finally {
			if(rs!=null)
				try {
					rs.close();
				} catch (SQLException e) {
				}
		}
		logger.info("执行sql:"+sql+",返回值："+b);
		return b;
	}
	/**
	 * 创建目标表
	 * 
	 * @param targetConn
	 * @param tableTask
	 */
	public static void createTempTableByPara(TableTask tableTask, Connection sourceConn) {
		Statement st_source_create = null;
		try {
			st_source_create = sourceConn.createStatement();
			String sql_create = tableTask.getCreateTableSql();
			//却换库
			st_source_create.execute("use "+tableTask.getTableOwner());
			// 当目标数据库有目标表清空下，先drop目标表
			String drop_sql = "drop table " + tableTask.getTableOwner() + "." + tableTask.getTableName()
					+ TEMPTABLESUFFIX;
			logger.info("创建目标表前首先删除目标表 SQL:" + drop_sql);
			st_source_create.execute(drop_sql);
			logger.info("创建目标表sql:" + sql_create);
			st_source_create.execute(sql_create);
		} catch (SQLException e) {
			e.printStackTrace();
		} finally {
			if (st_source_create != null)
				try {
					st_source_create.close();
				} catch (SQLException e) {
					e.printStackTrace();
				}
		}
	}
	
	/**
	 * 创建目标表
	 * 
	 * @param targetConn
	 * @param tableTask
	 */
	public static void createTargetTableByPara2(Connection targetConn,
			TableTask tableTask,Connection sourceConn) {
		try {
			Statement st_target_create = targetConn.createStatement();
			st_target_create.execute("use " + tableTask.getTargetTableOwner());// 切换到目标库
			String check_target_table = "show tables like '"+ tableTask.getTargetTableName() + "'";
			ResultSet rs_check = st_target_create.executeQuery(check_target_table);
						
			//
			String sql_create = tableTask.getCreateTableSql();
			String sql_trunsactional="";
			if(sql_create.contains("TBLPROPERTIES(\"transactional\"=\"true\")")){
				//如果建表语句中包含 ("transactional"="true") 需要把事物的语句放到location 后
				sql_create=sql_create.substring(0,sql_create.indexOf( "TBLPROPERTIES(\"transactional\"=\"true\")"));
				//设置为false ，是为了在能够执行  insert overwrite
				sql_trunsactional="TBLPROPERTIES(\"transactional\"=\"false\")";
			}
			//是否为同一集群
			Boolean isCluster = Boolean.valueOf(ParamUtil.getParamValue("HIVE_CLUSTER_EQUAL"));
			String hive_pre_localtion = ParamUtil.getParamValue("HIVE_PRE_LOCALTION");			
			String path_final = hive_pre_localtion.substring(0,hive_pre_localtion.length()-1);
			
			if(isCluster){
				
				sql_create+=" location '"+path_final+getTableLocation( targetConn, tableTask.getTargetTableOwner(), tableTask.getTargetTableName())+"' " +sql_trunsactional;
			}else{
				//同一集群目标表跟源表路径相同
				sql_create+=" location '"+getTableLocation( targetConn, tableTask.getTargetTableOwner(), tableTask.getTargetTableName())+"' " +sql_trunsactional;
			}
			//

			if (null != rs_check && rs_check.next()) {
				// 有目标表的情况下
				if ("Y".equalsIgnoreCase(tableTask.getRebuildTarget())) {
					//禁用表的受保护状态
					String alterSql = "ALTER TABLE "+tableTask.getTargetTableOwner()+"."+tableTask.getTargetTableName()+" DISABLE NO_DROP";
					logger.info("禁用表的NO_DROP SQL:" + alterSql);
					st_target_create.execute(alterSql);
					// 重建目标表:N不重建;Y重建',
					// 当目标数据库有目标表清空下，先drop目标表
					String drop_sql = "drop table "+ tableTask.getTargetTableOwner()+"."+tableTask.getTargetTableName();
					logger.info("创建目标表前首先删除目标表 SQL:" + drop_sql);
					st_target_create.execute(drop_sql);
					//如果目标表是外部表，还需要删除目标表的临时文件 (drop表，如果外部表，有清空数据选项，所以此处不删除删除。)
//					String filePath=getTableLocation(targetConn,tableTask.getTargetTableOwner(),tableTask.getTargetTableName());
//					deleteHDFSTempFiles(targetConn,filePath);
					logger.info("创建目标表sql:" + sql_create);
					st_target_create.execute(sql_create);

				}

			} else {
				logger.info("创建目标表sql:" + sql_create);
				st_target_create.execute(sql_create);
			}

			rs_check.close();
			st_target_create.close();
		} catch (SQLException e) {
			e.printStackTrace();
		}
	}
	
	/**
	 * 获取源表的存放路径
	 * 
	 * @param sourceConn
	 * @param sourceOwner
	 * @param sourceTable
	 * @return
	 */
	public static String getTableLocation(Connection sourceConn,String sourceOwner, String sourceTable) {
		String location="";
		try {
			Statement st = sourceConn.createStatement();
			String part_sql = "desc formatted " + sourceOwner + "." + sourceTable;
			ResultSet rs = st.executeQuery(part_sql);
			
			while (null != rs && rs.next()) {
				String col_name = rs.getString(1).trim();
		            if("Location:".equalsIgnoreCase(col_name.trim())){
		            location=rs.getString(2).trim();
                    break;
		            }
			}
			rs.close();
			st.close();
		} catch (SQLException e) {
			e.printStackTrace();
		}
		 String[] locations = location.split("://");

		 return locations.length == 2 ? locations[1].substring(locations[1].indexOf("/"), locations[1].length()) : "";
	}
	
	
	public static String getTableLocation2(Connection sourceConn,String sourceOwner, String sourceTable) {
		String location="";
		try {
			Statement st = sourceConn.createStatement();
			String part_sql = "desc formatted " + sourceOwner + "." + sourceTable;
			ResultSet rs = st.executeQuery(part_sql);
			
			while (null != rs && rs.next()) {
				String col_name = rs.getString("col_name").trim();
		            if("Location:".equalsIgnoreCase(col_name.trim())){
		            location=rs.getString("data_type").trim();
                    break;
		            }
			}
			rs.close();
			st.close();
		} catch (SQLException e) {
			e.printStackTrace();
		}
		
		 return location;
	}
	
	/**
	 * 获取hive 表结构信息，用于写ORC文件
	 * 
	 * @param sourceConn
	 * @param sourceOwner
	 * @param sourceTable
	 * @return
	 */
	public static String getTypeDescription(Connection sourceConn,String sourceOwner, String sourceTable) {
		StringBuilder  strutSb=new StringBuilder();
        strutSb.append("struct<");
		try {
			Statement st = sourceConn.createStatement();
			String part_sql = "desc formatted " + sourceOwner + "." + sourceTable;
			ResultSet rs = st.executeQuery(part_sql);
	        while (rs.next()) {
	            String col_name=rs.getString(1);
	            String data_type=rs.getString(2)==null?"":rs.getString(2);
	            
	            if ("# Category".equals(col_name.trim()))  {
   	                continue;
   	            }
	            if ((!"# col_name".equalsIgnoreCase(col_name.trim()))&&(col_name.trim()).startsWith("#"))  {
	                break;
	            }
	                if (!"#col_name".equalsIgnoreCase(col_name.replace(" ", "")) && (!"".equals(col_name))) {
	                	//处理当为varchar(5)时会有中文乱码的问题
	                	//data_type=data_type.toLowerCase().contains("varchar")?"string":data_type.trim();
	                	if(data_type.toLowerCase().contains("varchar")){
	                		// varchar(数字)替换 string
	  	        		 data_type=data_type.replaceAll("varchar[\\(]\\d+[)]", "string");
	                	}
	                    strutSb.append(col_name.trim()).append(":").append(data_type.trim()).append(",");
	                }
	        }
			rs.close();
			st.close();
		} catch (SQLException e) {
			 e.printStackTrace();
		}
		return strutSb.substring(0,strutSb.length()-1)+">";
	}
	/**
	 *  目标分区表增加分区信息
	 * @param targetConn
	 * @param tableTask
	 * @param target_hdfs_path_temp
	 */
	public static  void addPartitions(Connection targetConn,TableTask tableTask,String partition,String target_hdfs_path_temp)throws SQLException{
	//	alter table li.person add partition (pubdate='20170603') location '/tmp/apps/hive/warehouse/resource.db/person/20170417/';
			Statement	target_statement = targetConn.createStatement();
			target_statement.execute("use "+tableTask.getTargetTableOwner());
		//	String alert_sql="alter table "+tableTask.getTargetTableOwner()+"."+tableTask.getTargetTableName()+" add IF NOT EXISTS partition ( "+partition+" ) location '"+target_hdfs_path_temp+"/'";
			String alert_sql="alter table "+tableTask.getTargetTableName()+" add IF NOT EXISTS partition ( "+partition+" ) ";
			logger.info("增加目标表分区SQL:" + alert_sql);
			target_statement.execute(alert_sql);
	}
	public static  void addTempTablePartitions(Connection sourceConn,TableTask tableTask,String partition)throws SQLException{
	//	alter table li.person add partition (pubdate='20170603') location '/tmp/apps/hive/warehouse/resource.db/person/20170417/';
			Statement	source_statement =null;
			try {
				source_statement=sourceConn.createStatement();
		//	String alert_sql="alter table "+tableTask.getTargetTableOwner()+"."+tableTask.getTargetTableName()+" add IF NOT EXISTS partition ( "+partition+" ) location '"+target_hdfs_path_temp+"/'";
			String alert_sql="alter table "+tableTask.getTableOwner()+"."+tableTask.getTableName()+TEMPTABLESUFFIX+" add IF NOT EXISTS partition ( "+partition+" ) ";
			
			logger.info("增加临时表分区SQL:" + alert_sql);
			source_statement.execute(alert_sql);
			}finally {
				if(source_statement!=null) {
					source_statement.close();
				}
			}
	}
	/***
	 *  获取hive源表的分隔符
	 * @param sourceConn
	 * @param sourceOwner
	 * @param sourceTable
	 * @return
	 */
	public static Map<String, String> getTableDelims(Connection sourceConn,
			String sourceOwner, String sourceTable) {
		Map<String, String> map = new HashMap<String, String>() {
			private static final long serialVersionUID = 1L;
			{
				put("field.delim", "\\001");
				put("colelction.delim","\\002");
				put("mapkey.delim", "\\003");
			}
		};
		try {
			Statement st = sourceConn.createStatement();
			String part_sql = "desc formatted " + sourceOwner + "."+ sourceTable;
			ResultSet res = st.executeQuery(part_sql);
			while (res.next()) {
				String data_type = res.getString("data_type") == null ? null
						: res.getString("data_type").trim();
				String comment = res.getString("comment") == null ? null : res
						.getString("comment").trim();
				if ("field.delim".equals(data_type)) {
					map.put(data_type, comment);
				} else if ("line.delim".equals(data_type)) {
					map.put(data_type, comment);
				} else if ("colelction.delim".equals(data_type)) {
					map.put(data_type, comment);
				} else if ("mapkey.delim".equals(data_type)) {
					map.put(data_type, comment);
				}
			}
			res.close();
			st.close();
		} catch (SQLException e) {
			e.printStackTrace();
		}
		return map;
	}
	/**
	 * 获取HIVE导出语句风格符语句
	 * 
	 * @param sourceConn
	 * @param sourceOwner
	 * @param sourceTable
	 * @return
	 */
	public static String getTableDelimsPartSql(Connection sourceConn,String sourceOwner, String sourceTable) {
		
		Map<String, String> map = HiveHelper.getTableDelims(sourceConn,sourceOwner, sourceTable);
		StringBuilder partSqlSb = new StringBuilder();
		partSqlSb.append(" row format delimited fields terminated by '")
				 .append(map.get("field.delim"))
				 .append("' collection items terminated by '")
				 .append(map.get("colelction.delim"))
				 .append("' map keys terminated by '")
				 .append(map.get("mapkey.delim")).append("' ");

		return partSqlSb.toString();
	}
	
	 /** Hive 检查任务上传状态 返回0 说明全部已经上传成功。
	 * 
	 * @param tableTask
	 * @param @param tableTask
	 * @param tpm
	 * @param pagingType
	 */
	public synchronized static boolean checkUploadStateState(TableTask tableTask,Task task,
			TablePagingMapper tpm) {

		int num = tpm.getUploadState(tableTask.getTaskId(), tableTask.getTableId());
		
		logger.info(String.format("[%s]剩余[%d]个文件没人写入HDFS集群中", tableTask.getTableName(),num));
		if (num == 0) {
			TableTaskManager.tableTaskMap.remove(tableTask.getTableId());
			logger.info(String.format("任务[%s][%s]写入HDFS集群完成", task.getTaskName(),tableTask.getTargetTableOwner()+"."+tableTask.getTargetTableName()));
			return true;
		} else {
			return false;
		}
	}
	public synchronized static boolean getPartitionUploadState(TableTask tableTask,Task task,String path,TablePagingMapper tpm) {

		int num = tpm.getPartitionUploadState(tableTask.getTaskId(), tableTask.getTableId(),path);
		
		logger.info(String.format("[%s][%s]剩余[%d]个文件没人写入HDFS集群中", tableTask.getTableName(),path,num));
		if (num == 0) {
			TableTaskManager.tableTaskMap.remove(tableTask.getTableId());
			logger.info(String.format("任务[%s][%s][%s]写入HDFS集群完成", task.getTaskName(),tableTask.getTargetTableOwner()+"."+tableTask.getTargetTableName(),path));
			return true;
		} else {
			return false;
		}
	}
	/**
	 * 删除本地路径下 源表落的文件
	 * @param taskNo
	 * @param tableOwer
	 * @param tableName
	 * @return
	 */
//	public static boolean deleteLocalFilesByPath(String path){
//		// 删除本地路径下 源表落的文件
//		String[] cmd = new String[] { "/bin/sh", "-c", "rm -rf "+path }; 
//		try{
//			//Process process = Runtime.getRuntime().exec(cmd);
//			Runtime.getRuntime().exec(cmd);
//			logger.info("删除本地文件"+path+"完成!");
//		}catch(IOException e){
//		    e.printStackTrace();
//		}
//		
//		return true;
//	}

	/**
	 * 删除本地文件夹
	 * @param path
	 */
/*	public static void deleteLocalFileByPath(String path) {
		// 删除本地文件夹
		File f = new File(path);
		if (f.exists()) {
			//f.delete();//但是如果是一个非空目录的话，就无法成功删除		
			String[] cmd = new String[] { "/bin/sh", "-c", "rm -rf "+path }; 
			try{
				//Process process = Runtime.getRuntime().exec(cmd);
				Runtime.getRuntime().exec(cmd);
				logger.info("删除本地文件"+path+"完成!");
			}catch(IOException e){
			    e.printStackTrace();
			}
		}
	}*/
	public static void deleteLocalFileByPath(String path) {
		// 删除本地文件夹
		File f = new File(path);
		if (f.exists()) {
			//f.delete();//但是如果是一个非空目录的话，就无法成功删除		
			String[] cmd = new String[] { "/bin/sh", "-c", "rm -rf "+path }; 
			try{
				//Process process = Runtime.getRuntime().exec(cmd);
				//Runtime.getRuntime().exec(cmd);
				//logger.info("删除本地文件"+path+"完成!");
				execShell(cmd);
			}catch(Exception e){
			    e.printStackTrace();
			}
		}
	}
	/**
	 * 赋权
	 * 
	 * @param taskNo
	 * @param tableOwer
	 * @param tableName
	 * @return
	 */
	/*public static boolean chmodLocalFilesByPath(String path){
		// 删除本地路径下 源表落的文件
		String chmod_local_file = new Helper().getSqlByActivityKey("HIVE","CHMOD_LOCAL_FILE");
		chmod_local_file = chmod_local_file.replace("$PATH", path);
		logger.info("chmod_local_file="+chmod_local_file);
		String[] cmd = new String[] { "/bin/sh", "-c", chmod_local_file }; 
		try{
			//Process process = Runtime.getRuntime().exec(cmd);
			Runtime.getRuntime().exec(cmd);
			logger.info("赋权"+path+"完成!chmod_local_file="+chmod_local_file);
		}catch(IOException e){
		    e.printStackTrace();
		}
		
		return true;
	}*/
	
	public static boolean chmodLocalFilesByPath(String path){
		// 删除本地路径下 源表落的文件
		boolean bResult=false;
		String chmod_local_file = new Helper().getSqlByActivityKey("HIVE","CHMOD_LOCAL_FILE");
		chmod_local_file = chmod_local_file.replace("$PATH", path);
		String[] cmd = new String[] { "/bin/sh", "-c", chmod_local_file }; 
		try{
			//Process process = Runtime.getRuntime().exec(cmd);
		//	Runtime.getRuntime().exec(cmd);
			bResult =execShell(cmd);
		//	logger.info("赋权"+path+"完成!chmod_local_file="+chmod_local_file);
		}catch(Exception e){
		    e.printStackTrace();
		}
		
		return bResult;
	}
	  /**
     * 执行系统命令, 返回执行结果
     *
     * @param shell 需要执行的命令
	 * @throws IOException 
	 * @throws InterruptedException 
     */
    public static boolean execShell(String[] shell) throws IOException, InterruptedException {
        StringBuilder result = new StringBuilder();
        StringBuilder errorResult = new StringBuilder();
        boolean  bResult=false;
        Process process = null;
        BufferedReader bufrIn = null;
        BufferedReader bufrError = null;

        try {
            // 执行命令, 返回一个子进程对象（命令在子进程中执行）
            process = Runtime.getRuntime().exec(shell);

            // 方法阻塞, 等待命令执行完成（成功会返回0）
            process.waitFor();

            // 获取命令执行结果, 有两个结果: 正常的输出 和 错误的输出
            bufrIn = new BufferedReader(new InputStreamReader(process.getInputStream(), "UTF-8"));
            bufrError = new BufferedReader(new InputStreamReader(process.getErrorStream(), "UTF-8"));

            // 读取输出
            String line = null;
            while ((line = bufrIn.readLine()) != null) {
                result.append(line).append('\n');
            }
            while ((line = bufrError.readLine()) != null) {
            	errorResult.append(line).append('\n');
                
            }
            result.append(errorResult);
            //判断是非执行成功
             if(errorResult.length()==0) {
            	 bResult=true;
             }
             
        } finally {
            closeStream(bufrIn);
            closeStream(bufrError);

            // 销毁子进程
            if (process != null) {
                process.destroy();
            }
            logger.info(String.format("执行[%s]命令,返回结果[%s]", Arrays.toString(shell),result.toString()));
        }

        // 返回执行结果
        return bResult;
    }

    private static void closeStream(Closeable stream) {
        if (stream != null) {
            try {
                stream.close();
            } catch (Exception e) {
                // nothing
            }
        }
    }

	/**
	 * 计算日期距离1970-01-01 的天数
	 * 改方法用于写ORC格式是的Date类型
	 * @param smdate
	 * @return
	 * @throws java.text.ParseException
	 */
	 public static Long getDateDiff(String smdate) throws  java.text.ParseException{  
	        SimpleDateFormat sdf=new SimpleDateFormat("yyyy-MM-dd");  
	        Calendar cal = Calendar.getInstance();    
	        cal.setTime(sdf.parse("1970-01-01"));  
	        long start = cal.getTimeInMillis();                 
	        cal.setTime(sdf.parse(smdate)); 
	        long end = cal.getTimeInMillis();         
	        long between_days=(end-start)/(1000*3600*24);  
	            
	       return Long.parseLong(String.valueOf(between_days));     
	    }  
	 
	 //HDP hive 写头文件
	 public static void writeHeaderFileRw(String path,SourceTargetDef targetDef, TableTask tableTask, Task task,String fileSeparator,String tableColumns) {
			//查询所有列名
			//TableColumnsTaskMapper tableColumnsTaskDm=(TableColumnsTaskMapper) SpringUtil.getBean("tableColumnsTaskMapper");
			//List<String> cols = tableColumnsTaskDm.getColsListByTableId(tableTask.getTableId());
			String dirName = path;
			String fileName = path + tableTask.getTableName()+targetDef.getFileSuffix() +".header";

			File dirFile = new File(dirName);
			
			if(!dirFile.isDirectory() || !dirFile.exists()){
				dirFile.mkdirs();
			}
			File file = new File(fileName);
			if(file.exists()){
				logger.info("头文件已经存在，先删除头文件! "+fileName);
				file.delete();
				try {
					file.createNewFile();
				} catch (IOException e) {
					e.printStackTrace();
				}
			}else{
				try {
					file.createNewFile();
				} catch (IOException e) {
					e.printStackTrace();
				}
			}
			FileOutputStream fos = null;
			OutputStreamWriter osw = null;
			BufferedWriter bw = null;
			try {
				fos = new FileOutputStream(fileName);
				osw = new OutputStreamWriter(fos,targetDef.getFileCharset());
				bw = new BufferedWriter(osw);
				String header="";
				String[] columns = tableColumns.split(",");
				//String fileSeparator = FileUtils.getFileSeparator(targetDef.getFileSeparator());
				if(columns.length>0){
					for(int i =0;i<columns.length;i++){
						header +=columns[i]+fileSeparator;
					}
				}
				
				header = header.substring(0,header.lastIndexOf(fileSeparator));
				bw.write(header);
				bw.newLine();
				bw.flush();
			} catch (Exception e) {
				e.printStackTrace();
			}finally{
				if(null!=fos){
					try {
						fos.close();
					} catch (IOException e) {
						e.printStackTrace();
					}
					fos = null;
				}
				if(null!=osw){
					try {
						osw.close();
					} catch (IOException e) {
						e.printStackTrace();
					}
					osw = null;
				}
				if(null!=bw){
					try {
						bw.close();
					} catch (IOException e) {
						e.printStackTrace();
					}
					bw = null;
				}
			}
		}
	 
	 
	
		
		public static File createPathAndFile(String path,TableTask tableTask,int orderNumber) throws Exception{
			String maskFilePath  = path;
			String maskFileName = tableTask.getTargetTableName();//文件名称
			logger.info("生成文件目录："+maskFilePath+"/"+maskFileName);
			String targetId = tableTask.getTargetId();
			SourceTargetDefMapper stdm = (SourceTargetDefMapper) SpringUtil.getBean("sourceTargetDefMapper");
			String suffix = stdm.selectByPrimaryKey(targetId).getFileSuffix();
			
			File dirFile=new File(maskFilePath);
			File file  =null;
			if(null!=suffix){
				if(maskFileName.contains(".")){
					maskFileName= maskFileName.substring(0,maskFileName.lastIndexOf(".") );
					file  = new File(maskFilePath+File.separator+maskFileName+"-_-"+orderNumber+suffix);
				}else{
					file  = new File(maskFilePath+File.separator+maskFileName+"-_-"+orderNumber+suffix);
				}
				
			}else{
				file = new File(maskFilePath+File.separator+maskFileName+"-_-"+orderNumber);
			}
			boolean isDirExists = dirFile.exists();
			if(!isDirExists){
				dirFile.mkdirs();
			}
			boolean isExists = file.exists();
			if(isExists){//文件存在,删除
				logger.info(file+"已存在");
				file.delete();
			}
			file.createNewFile();//创建文件
			return file;
		}
		

		public static File createPathAndFile(String path,TableTask tableTask) throws Exception{
			String maskFilePath  = path;
			String maskFileName = tableTask.getTargetTableName();//文件名称
			logger.info("生成文件目录："+maskFilePath+"/"+maskFileName);
			String targetId = tableTask.getTargetId();
			SourceTargetDefMapper stdm = (SourceTargetDefMapper) SpringUtil.getBean("sourceTargetDefMapper");
			String suffix = stdm.selectByPrimaryKey(targetId).getFileSuffix();
			
			File dirFile=new File(maskFilePath);
			File file  =null;
			if(null!=suffix){
				if(maskFileName.contains(".")){
					maskFileName= maskFileName.substring(0,maskFileName.lastIndexOf(".") );
					file  = new File(maskFilePath+File.separator+maskFileName+"-_-"+suffix);
				}else{
					file  = new File(maskFilePath+File.separator+maskFileName+"-_-"+suffix);
				}
				
			}else{
				file = new File(maskFilePath+File.separator+maskFileName+"-_-");
			}
			boolean isDirExists = dirFile.exists();
			if(!isDirExists){
				dirFile.mkdirs();
			}
			boolean isExists = file.exists();
			if(isExists){//文件存在,删除
				logger.info(file+"已存在");
				file.delete();
			}
			file.createNewFile();//创建文件
			return file;
		}
		
		/**
		 * 从扫描结果得到表业务（脱敏还是迁移）
		 * 
		 * @return
		 */
		public static String getBussineTypeTable(ScanResultsMapper srm, String scanTaskId,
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
		 * HIVE落文件前检查文件夹剩余空间
		 * @return
		 */
		public void checkDirectoryFreeSize(){
			String HIVE_SOURCE_FILE_PATH = ParamUtil.getParamValue("HIVE_SOURCE_FILE_PATH");
			File file = new File(HIVE_SOURCE_FILE_PATH);
			while (true) {
				String HIVE_CHECK_LAND_DIRECTORY_FREESIZE = ParamUtil.getParamValue("HIVE_CHECK_LAND_DIRECTORY_FREESIZE");
				String HIVE_LAND_DIRECTORY_FREESIZE = ParamUtil.getParamValue("HIVE_LAND_DIRECTORY_FREESIZE");// 单位为g
				long g_freesize = Long.parseLong(HIVE_LAND_DIRECTORY_FREESIZE);
				try {
					long freeSpace = file.getFreeSpace();
					long b_freesize = g_freesize * 1024 * 1024 * 1024;
					//System.out.println("== freeSpace="+freeSpace+",g_freesize="+g_freesize+",b_freesize="+b_freesize);
					if (b_freesize > freeSpace && "enable".equalsIgnoreCase(HIVE_CHECK_LAND_DIRECTORY_FREESIZE)) {
						logger.info("剩余空间"+(freeSpace/1024/1024/1024)+"G,不到"+g_freesize+"G,落文件线程休眠60s");
						Thread.sleep(60 * 1000); // 休眠60s
					} else {
						break;
					}

				} catch (InterruptedException e) {
					e.printStackTrace();
				}
			}
	    }
		/***
		 *  通过二源库中获取HIVE的所有字段(包括分区字段)
		 * @param tableTask
		 * @return
		 */
		public  List<String> getTableAllColumnsBySecondSourceDb(String tableId) {
			TableColumnsTaskMapper tctm = (TableColumnsTaskMapper) SpringUtil.getBean("tableColumnsTaskMapper");
			List<TableColumnTaskBean> tcbList = tctm.getTableColumnsTaskBeanListByTableId(tableId);
			List<String> cols=new ArrayList<String>();
			for (TableColumnTaskBean tcb : tcbList) {
				cols.add(tcb.getColumnName());
			}
			return cols;
		}	
		/**
		 * 通过源库获取表的所有字段
		 * 
		 * @param sourceConn
		 * @param sourceOwner
		 * @param sourceTable
		 * @return
		 */
		public  List<String> getTableAllColumnsBySourceDb(Connection sourceConn,
				String sourceOwner, String sourceTable) {
			boolean flag = true;
			List<String> list = new ArrayList<String>();
			try {
				Statement st = sourceConn.createStatement();
				String part_sql = "desc " + sourceOwner + "." + sourceTable;
				ResultSet rs = st.executeQuery(part_sql);
				while (null != rs && rs.next()) {
					String col_name = rs.getString("col_name");
					if ("# Partition Information".equalsIgnoreCase(col_name)) {
						flag = false;
						break;
					}
					if (flag) {
						if (!"#col_name".equalsIgnoreCase(col_name.replace(" ", ""))
								&& (!"".equals(col_name))) {
							list.add(col_name);
						}
					}
				}
				rs.close();
				st.close();
			} catch (SQLException e) {
				flag = false;
				 e.printStackTrace();
			}
			return list;
		}
		
		/**
		 * 创建临时表
		 * 
		 * @param targetConn
		 * @param tableTask
		 * @throws SQLException 
		 */
	public static void createTempTable(TableTask tableTask, Connection sourceConn) throws SQLException {
		Statement st_create = null;
		try {
			st_create = sourceConn.createStatement();
			String sql_dropTempTable ="drop table "+tableTask.getTableOwner()+"."+ tableTask.getTableName()+TEMPTABLESUFFIX;
			String sql_create = tableTask.getCreateTableSql();
			logger.info("删除临时表sql:" + sql_dropTempTable);
			logger.info("创建临时表sql:" + sql_create);
			st_create.execute(sql_dropTempTable);
			st_create.execute(sql_create);
		} catch (SQLException e) {
			e.printStackTrace();
			throw new SQLException("创建临时表异常！"+e.getMessage());
		} finally {
			if (st_create != null)
				try {
					st_create.close();
				} catch (SQLException e) {
					e.printStackTrace();
				}
		}
	}

	public static void truncateTableData(Connection sourceConn,String tableOwner,String tableName,String partition) {
		Statement st_truncate = null;
		//alter table 表名 drop partition (etl_dt=20161118);
		try {
			st_truncate = sourceConn.createStatement();
			String trucate_table = "truncate table " + tableOwner + "." + tableName;
			if (partition!=null) {
			trucate_table = "alter table " + tableOwner + "." + tableName +" drop partition ( "+ partition+")";

			}
			logger.info("trucate_table:" + trucate_table);
			st_truncate.execute(trucate_table);
		} catch (SQLException e) {
			e.printStackTrace();
		} finally {
			if (st_truncate != null) {
				try {
					st_truncate.close();
				} catch (SQLException e) {
					e.printStackTrace();
				}
			}
		}
	}
	public static void insertTableDatafromTempTable(Connection sourceConn,String insertSql) {
		Statement st_insert = null;
		//alter table 表名 drop partition (etl_dt=20161118);
		try {
			logger.info("临时表插入源表:" + insertSql);
			st_insert = sourceConn.createStatement();
			st_insert.execute(insertSql);
		} catch (SQLException e) {
			logger.error("临时表插入源表，反生异常");
			e.printStackTrace();
		} finally {
			if (st_insert != null) {
				try {
					st_insert.close();
				} catch (SQLException e) {
					e.printStackTrace();
				}
			}
		}
	}
	public static void dropTableDatafromTempTable(Connection sourceConn,String tableOwer,String tableName) {
		Statement st_drop = null;
		//alter table 表名 drop partition (etl_dt=20161118);
		try {
			String dropSql= "drop table "+tableOwer+"."+tableName+TEMPTABLESUFFIX;
			logger.info("删除临时表:" + dropSql);
			st_drop = sourceConn.createStatement();
			st_drop.execute(dropSql);
		} catch (SQLException e) {
			logger.error("删除临源表，反生异常");
			e.printStackTrace();
		} finally {
			if (st_drop != null) {
				try {
					st_drop.close();
				} catch (SQLException e) {
					e.printStackTrace();
				}
			}
		}
	}
	
	public static void  executeMapreduceJob( Statement statement) {
		Helper helper=new Helper();
		String mapreduceSQL = helper.getSqlByActivityKey("HIVE","GET_MAPREDUCE_JOB_SQL");
         if(mapreduceSQL!=null) {
        	String[] sqls= mapreduceSQL.split(";");
        	for(String sql:sqls) {
        		logger.info("执行sql:"+sql);
        		 try {
					statement.execute(sql);
				} catch (SQLException e) {
					e.printStackTrace();
				}
        	}
        	
         }
		
		
	}
}
