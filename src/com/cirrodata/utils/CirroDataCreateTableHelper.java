package com.cirrodata.utils;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;

import org.apache.log4j.Logger;

import com.zhhr.util.ParamUtil;


public class CirroDataCreateTableHelper {

	public Logger logger = Logger.getLogger(CirroDataCreateTableHelper.class);

	public CirroDataCreateTableHelper() {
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
	public static String getTargetCreateSql(Connection srcCon, 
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
			System.out.println("srcRs_columns_sql:" + srcRs_columns_sql);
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
			String partition_sql = "select distinct(partition_key) from system.partitions_v where database_name='"
					+ tableOwner + "' and table_name='" + srcTableName + "'";
			srcRs = srcStmt.executeQuery(partition_sql);
			int partition_key_number = 0;
			String partition_key_string = "";
			while (null != srcRs && srcRs.next()) {
				partition_key_number = partition_key_number + 1;
				partition_key_string = srcRs.getString("partition_key")
						+ " STRING,";
			}
			if (partition_key_number != 0) {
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
			
			String target_store_format = ParamUtil.getParamValue("HIVE_XH_STORE_FORMAT");
			if("ORC".equalsIgnoreCase(target_store_format)){
				//strBuf.append(" STORED AS ORC TBLPROPERTIES(\"transactional\"=\"true\")");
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

}