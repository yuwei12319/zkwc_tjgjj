package com.teradata.utils;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import org.apache.log4j.Logger;

import com.core.utils.DBUtils;

public class TeradataUtils {
	static Logger logger = Logger.getLogger(TeradataUtils.class);
	
	/**
	 * 获取源表数据量
	 * @param IsSysCount
	 * @param tableOwner
	 * @param tableName
	 * @param sourceConn
	 * @return
	 * @throws SQLException
	 */
	public static long getSourceCount(String IsSysCount,String tableOwner,String tableName,Connection sourceConn) throws SQLException{
		String strQuery = "";
		if ("Y".equals(IsSysCount)) {
			strQuery = "select count(*) from " + tableOwner + "." + tableName;
		} else {
			strQuery = "select count(*) from " + tableOwner + "." + tableName;
		}
		long total = DBUtils.queryCount(strQuery, sourceConn);
		return total;
	}
	
	/**
	 * 根据条件获取源表数据量
	 * @param IsSysCount
	 * @param tableOwner
	 * @param tableName
	 * @param sourceConn
	 * @return
	 * @throws SQLException
	 */
	public static long getSourceCountByCondition(String tableOwner,String tableName,Connection sourceConn,String condition) throws SQLException{
		String strQuery = "select count(*) from " + tableOwner + "." + tableName + " " + condition;
		long total = DBUtils.queryCount(strQuery, sourceConn);
		return total;
	}
	
	/**
	 * 获取分页SQL
	 * @param tableOwner
	 * @param tableName
	 * @param cols
	 * @param sourceConn
	 * @param tabCount
	 * @return
	 * @throws SQLException
	 */
	public static List<String> getPagingTableSQLByCondition(String tableOwner,String tableName,String columns,long splitNumber,Connection sourceConn ,long total,String condition) throws SQLException{
		if(total<=0){
			logger.info(tableOwner+"."+tableName+">>数量量为空!");
			return null;
		}else{
			List<String> list = new ArrayList<String>();
			list.add("SELECT " + columns+ " FROM "+ tableOwner + "." + tableName +" "+ condition);
			return list;
		}
		
		//暂时不使用分页方式
		/*	long tableThreadNum = 0l;
		if ((total % splitNumber) == 0) {// 整除
			tableThreadNum = total / splitNumber;
		} else {// 有余+1
			tableThreadNum = (total / splitNumber) + 1;
		}
		List<String> list = new ArrayList<String>();
		String col = columns.split(",")[0];
		for (int i = 1; i <= tableThreadNum; i++) {
			String thread_sql = "SELECT " + columns
					+ " FROM "+ tableOwner + "." + tableName +" "+ condition
					+ " qualify  row_number() over(order by "+col+") > " + ((i-1) * splitNumber)
					+ " and row_number() over(order by "+col+") <= " + (i * splitNumber);
			list.add(thread_sql);
		}*/
		//return list;
	}
	
	/**
	 * 获取分页SQL
	 * @param tableOwner
	 * @param tableName
	 * @param cols
	 * @param sourceConn
	 * @param tabCount
	 * @return
	 * @throws SQLException
	 */
	public static List<String> getPagingTableSQL(String IsSysCount,String tableOwner,String tableName,String columns,long splitNumber,Connection sourceConn ,long total) throws SQLException{
		if(total<=0){
			logger.info(tableOwner+"."+tableName+">>数量量为空!");
			return null;
		}else{
			List<String> list = new ArrayList<String>();
			list.add("SELECT " + columns+ " FROM "+ tableOwner + "." + tableName);
			return list;
		}
		
		/*暂时不使用分页方式
		 * //表需线程数  
		long tableThreadNum = 0l;
		if ((total % splitNumber) == 0) {// 整除
			tableThreadNum = total / splitNumber;
		} else {// 有余+1
			tableThreadNum = (total / splitNumber) + 1;
		}
		List<String> list = new ArrayList<String>();
		String col = columns.split(",")[0];
		for (int i = 1; i <= tableThreadNum; i++) {

			String thread_sql = "SELECT " + columns
					+ " FROM "+ tableOwner + "." + tableName
					+ "qualify  row_number() over(order by "+col+") > " + ((i-1) * splitNumber)
					+ " and row_number() over(order by "+col+") <= " + (i * splitNumber);
			list.add(thread_sql);
		}
		return list;*/
	}
}
