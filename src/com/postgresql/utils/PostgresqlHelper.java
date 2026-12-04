package com.postgresql.utils;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import org.apache.log4j.Logger;

import com.core.utils.DBUtils;

/**
 * @author Tzl
 * 
 */
public class PostgresqlHelper {

	static Logger logger = Logger.getLogger(PostgresqlHelper.class);

	/**
	 * 获取原表数据量
	 * @param IsSysCount
	 * @param tableOwner
	 * @param tableName
	 * @param sourceConn
	 * @return
	 * @throws SQLException
	 */
	public static long getSourceCount(String IsSysCount, String tableOwner,
			String tableName, Connection sourceConn) throws SQLException {
		String strQuery = "";

		if ("Y".equals(IsSysCount)) {
			strQuery = "select reltuples::int as total from pg_class where relname = '"+tableName+"' and relnamespace = (select oid from pg_namespace where nspname = '"+tableOwner+"')";
		} else {
			strQuery = "select count(*) from \"" + tableOwner + "\".\"" + tableName+"\"";
		}
		long total = DBUtils.queryCount(strQuery, sourceConn);
		return total;
	}
	
	/**
	 * 根据条件获取原表数据量
	 * @param IsSysCount
	 * @param tableOwner
	 * @param tableName
	 * @param sourceConn
	 * @return
	 * @throws SQLException
	 */
	public static long getSourceCountByCondition(String tableOwner,
			String tableName, Connection sourceConn,String condition) throws SQLException {
		String strQuery = "select count(*) from \"" + tableOwner + "\".\"" + tableName+"\" " + condition;
		long total = DBUtils.queryCount(strQuery, sourceConn);
		return total;
	}

	/**
	 * 获取分页sql
	 * @param IsSysCount
	 * @param tableOwner
	 * @param tableName
	 * @param columns
	 * @param splitNumber
	 * @param sourceConn
	 * @param total
	 * @return
	 * @throws SQLException
	 */
	public static List<String> getPagingTableSQL(String IsSysCount, String tableOwner,
			String tableName, String columns, long splitNumber,
			Connection sourceConn, long total) throws SQLException {

		String strQuery = "";

		if (total <= 0) {
			if ("Y".equals(IsSysCount)) {
				strQuery = "select count(*) from \"" + tableOwner + "\".\""
						+ tableName+"\"";
				total = DBUtils.queryCount(strQuery, sourceConn);
			}

			if (total <= 0) {
				logger.info(tableOwner + "\".\"" + tableName + ">>数量量为空!");
				return null;
			}
		}
		// 表需线程数
		long tableThreadNum = 0l;
		if ((total % splitNumber) == 0) {// 整除
			tableThreadNum = total / splitNumber;
		} else {// 有余+1
			tableThreadNum = (total / splitNumber) + 1;
		}
		List<String> list = new ArrayList<String>();
		for (int i = 1; i <= tableThreadNum; i++) {
			long startCount = (i - 1) * splitNumber;
			// 待优化
			// select $columnName from $tableOwner.$tableName where 1=1 limit
			// $endCount OFFSET $startCount
			String thread_sql = "select * from \"" + tableOwner + "\".\"" + tableName
					+ "\" limit " + splitNumber + " OFFSET " + startCount;
			//System.out.println(thread_sql);
			list.add(thread_sql);
		}

		return list;
	}
	
	/**
	 * 根据条件获取分页sql
	 * @param IsSysCount
	 * @param tableOwner
	 * @param tableName
	 * @param columns
	 * @param splitNumber
	 * @param sourceConn
	 * @param total
	 * @return
	 * @throws SQLException
	 */
	public static List<String> getPagingTableSQLByCondition(String tableOwner,
			String tableName, String columns, long splitNumber,
			Connection sourceConn, long total,String condition) throws SQLException {
		if (total <= 0) {
			logger.info("\""+tableOwner + "\".\"" + tableName + "\">>数量量为空!");
			return null;
		}
		// 表需线程数
		long tableThreadNum = 0l;
		if ((total % splitNumber) == 0) {// 整除
			tableThreadNum = total / splitNumber;
		} else {// 有余+1
			tableThreadNum = (total / splitNumber) + 1;
		}
		List<String> list = new ArrayList<String>();
		for (int i = 1; i <= tableThreadNum; i++) {
			long startCount = (i - 1) * splitNumber;
			// 待优化
			String thread_sql = "select * from \"" + tableOwner + "\".\"" + tableName
					+ "\" "+condition+" limit " + splitNumber + " OFFSET " + startCount;
			list.add(thread_sql);
		}

		return list;
	}
}
