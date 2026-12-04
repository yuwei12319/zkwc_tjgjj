package com.informix.utils;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import org.apache.log4j.Logger;
import com.core.utils.DBUtils;
import com.zhhr.util.ParamUtil;

public class InformixUtils {
	private static Logger logger = Logger.getLogger(InformixUtils.class);
	/**
	 * 获取扫描分页SQL
	 * @param tableOwner
	 * @param tableName
	 * @param cols
	 * @param sourceConn
	 * @param tabCount
	 * @return
	 * @throws SQLException
	 */
	public static List<String> getColNameByPagingSQL(Logger logger,String IsSysCount,String tableOwner,String tableName,String columns,long splitNumber,Connection sourceConn ,long total) throws SQLException{
		String strQuery = "";
		if(total<=0){
			logger.info(tableOwner+"."+tableName+">>数量量为空!");
			return null;
		}
		//表需线程数
		long tableThreadNum = 0l;
		if((total%splitNumber)==0){//整除
			tableThreadNum=total / splitNumber;
		}else{//有余+1
			tableThreadNum = (total / splitNumber) + 1;
		}
		List<String> list = new  ArrayList<String>();
		for (int i = 1; i <= tableThreadNum; i++) {
			//待优化
			//select SKIP $startCount FIRST $endCount $columnName from $tableOwner.$tableName where 1=1 AND $columnName IS NOT NULL
			String thread_sql ="select SKIP "+(i-1)*splitNumber+" FIRST "+splitNumber+" * from "+tableOwner+"."+tableName;
			list.add(thread_sql);
		}
		
		return list;
	}
	
	/**
	 * 根据条件获取扫描分页SQL
	 * @param tableOwner
	 * @param tableName
	 * @param cols
	 * @param sourceConn
	 * @param tabCount
	 * @return
	 * @throws SQLException
	 */
	public static List<String> getPagingTableSQLByCondition(Logger logger,
			String tableOwner, String tableName,String columns,
			long splitNumber, Connection sourceConn,
			long total, String condition) throws SQLException {
		if (total <= 0) {
			logger.info(tableOwner + "." + tableName + ">>数量量为空!");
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
			// 待优化
			// select SKIP $startCount FIRST $endCount $columnName from
			// $tableOwner.$tableName where 1=1 AND $columnName IS NOT NULL
			String thread_sql = "select SKIP " + (i - 1) * splitNumber
					+ " FIRST " + splitNumber + " * from " + tableOwner + "."
					+ tableName + " " + condition;
			list.add(thread_sql);
		}

		return list;
	}
	
	/**
	 * 获取源表的数据量
	 * @param isSysCount 是否取自系统表	
	 * @param tableOwner 表拥有者
	 * @param tableName 表名
	 * @param sourceConn 源连接
	 * @return
	 * @throws SQLException
	 */
	public static long getSourceCount(String isSysCount, String tableOwner,
			String tableName, Connection sourceConn)  throws SQLException {
		String queryCountSql = "";
		if ("Y".equals(isSysCount)) {
			
			queryCountSql = "select s.nrows NUM_ROWS from systables t,sysmaster:sysptnhdr s  "
				+ "where t.partnum = s.partnum and tabtype = 'T' and tabid > 99 and t.owner = '" + tableOwner + "' and t.tabname='"+tableName+"'";
		} else {
			queryCountSql = "SELECT count(*) FROM " + tableOwner + "." + tableName;
		}

		long tabCount = DBUtils.queryCount(queryCountSql, sourceConn);
		return tabCount;
	}
	
	/**
	 * 根据条件获取源表的数据量
	 * @param isSysCount 是否取自系统表	
	 * @param tableOwner 表拥有者
	 * @param tableName 表名
	 * @param sourceConn 源连接
	 * @return
	 * @throws SQLException
	 */
	public static long getSourceCountByCondition(String tableOwner,
			String tableName, Connection sourceConn,String condition)  throws SQLException {
		String queryCountSql = "SELECT count(*) FROM " + tableOwner + "." + tableName + " "+condition;
		long tabCount = DBUtils.queryCount(queryCountSql, sourceConn);
		return tabCount;
	}
	/**
	 *  启用index 禁用约束条件，修改表类型为row ,顺序不能变
	 */
	public static void enabledTableType(Connection sourceConn,String tableOwner ,String tableName) {
		String INFORMIX_TABLETYPE = ParamUtil.getParamValue("INFORMIX_TABLETYPE");
		if ("Y".equals(INFORMIX_TABLETYPE)) {
			String indexSql = " SET INDEXES FOR " + tableOwner + "." + tableName
					+ " ENABLED ";
			String constraintSql = " SET CONSTRAINTS FOR " + tableOwner+ "." + tableName
					+ " ENABLED ";
			String rowSql = " ALTER TABLE  " + tableOwner + "." + tableName
					+ "  TYPE(STANDARD) ";

			try {
				DBUtils.executeSql(indexSql, sourceConn);
				DBUtils.executeSql(constraintSql, sourceConn);
				DBUtils.executeSql(rowSql, sourceConn);
				logger.info(tableOwner+ "." + tableName+ "修改表的类型为TYPE(STANDARD)成功");	
			} catch (SQLException e) {
				logger.error(tableOwner + "." + tableName+ "修改表的类型为TYPE(STANDARD)失败");
				e.printStackTrace();
			}
		}
	}
	
	/**
	 *  禁用index 禁用约束条件，修改表类型为row ,顺序不能变
	 */
	public static  void disabledTableType(Connection sourceConn,String tableOwner ,String tableName) {

		String INFORMIX_TABLETYPE = ParamUtil.getParamValue("INFORMIX_TABLETYPE");
		if ("Y".equals(INFORMIX_TABLETYPE)) {
			String indexSql = " SET INDEXES FOR " + tableOwner + "." + tableName
					+ " DISABLED ";
			String constraintSql = " SET CONSTRAINTS FOR " + tableOwner + "." + tableName
					+ " DISABLED ";
			String rawSql = " ALTER TABLE  " + tableOwner + "." + tableName
					+ " TYPE(RAW) ";

			try {
				DBUtils.executeSql(indexSql, sourceConn);
				DBUtils.executeSql(constraintSql, sourceConn);
				DBUtils.executeSql(rawSql, sourceConn);
				logger.info(tableOwner + "." + tableName + "修改表的类型为TYPE(RAW)成功");	
			} catch (SQLException e) {
				logger.error(tableOwner + "." + tableName+ "修改表的类型为TYPE(RAW)失败");
				e.printStackTrace();
			}
		}
	}
}
