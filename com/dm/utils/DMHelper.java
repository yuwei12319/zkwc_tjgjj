package com.dm.utils;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import org.apache.log4j.Logger;

import com.core.utils.DBUtils;

/**
 * @author Administrator
 *  
 */
public class DMHelper {
   public static Logger logger = Logger.getLogger(DMHelper.class);
   
   /**
	 * 根据条件获取表数据量
	 * @param IsSysCount
	 * @param tableOwner
	 * @param tableName
	 * @param sourceConn
	 * @return 数据量
	 * @throws SQLException
	 */
	public static long getSourceCountByCondition(String tableOwner,String tableName, Connection sourceConn,String condition) throws SQLException {
		String strQuery = "";
		strQuery = "select count(1) from \"" + tableOwner + "\".\""	+ tableName + "\"" + condition;
		long total = DBUtils.queryCount(strQuery, sourceConn);
		return total;
	}
	
	public static long getSourceCount(String IsSysCount,String tableOwner,String tableName,Connection sourceConn) throws SQLException{
		String strQuery = "";
		if("Y".equals(IsSysCount)){
			strQuery = "select NUM_ROWS from all_all_tables  where owner='"+tableOwner+"' and table_name='"+tableName+"'";
            
		}else{
			strQuery = "select count(1) from \""+tableOwner+"\".\""+tableName+"\"";
		}
		long total = DBUtils.queryCount(strQuery, sourceConn);
		if("Y".equals(IsSysCount) && total==0){
			strQuery = "select count(1) from \""+tableOwner+"\".\""+tableName+"\"";
			total = DBUtils.queryCount(strQuery, sourceConn);
		}
		return total;
   }
	
	/**
	 * 根据条件获取分页执行sql
	 * 
	 * @param tableOwner
	 * @param tableName
	 * @param columns
	 * @param splitNumber
	 * @param sourceConn
	 * @return
	 * @throws SQLException
	 */
	public static List<String> getPagingTableSQLByCondition(String tableOwner, String tableName, String columns,
			long splitNumber, Connection sourceConn, long total,String condition) throws SQLException {
		String strQuery = "";
		if (total <= 0) {
			logger.info(tableOwner + "\".\"" + tableName + ">>数量量为空!");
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
			String thread_sql = "SELECT " + columns	+ " FROM (SELECT t.*, ROWNUM \"HuaRui_Rn\" FROM (SELECT * FROM \""
					+ tableOwner + "\".\"" + tableName + "\" "+condition+") t WHERE ROWNUM <= " + (i * splitNumber)
					+ ") WHERE \"HuaRui_Rn\" > " + ((i - 1) * splitNumber);
			list.add(thread_sql);
		}
		return list;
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
		if (total <= 0) {
			logger.info(tableOwner + "\".\"" + tableName + ">>数量量为空!");
			return null;
		}else if(splitNumber >= total){//分页数量>=表的总量
			List<String> list = new ArrayList<String>();
			list.add("SELECT " + columns+ " FROM \""+ tableOwner + "\".\"" + tableName+ "\"");
			return list;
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
			String thread_sql = "SELECT " + columns
					+ " FROM (SELECT t.*, ROWNUM \"HuaRui_Rn\" FROM (SELECT * FROM \""
					+ tableOwner + "\".\"" + tableName
					+ "\") t WHERE ROWNUM <= " + (i * splitNumber)
					+ ") WHERE \"HuaRui_Rn\" > " + ((i - 1) * splitNumber);
			list.add(thread_sql);
		}
		return list;
	}
}
