package com.gbase.utils;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import org.apache.log4j.Logger;

import com.core.utils.DBUtils;

public class GbaseUtils {

	static Logger logger = Logger.getLogger(GbaseUtils.class);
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
	public static List<String> getPagingTableSQL(String IsSysCount,String tableOwner,String tableName,String columns,long splitNumber,Connection sourceConn ,long total) throws SQLException{
		String strQuery = "";
		if(total<=0){
			if("Y".equals(IsSysCount)){
				strQuery = "select count(*) from `"+tableOwner+"`.`"+tableName+"`";
				total = DBUtils.queryCount(strQuery, sourceConn);
			}
			
			if(total<=0){
				logger.info("`"+tableOwner+"`.`"+tableName+"`>>数量量为空!");
				return null;
			}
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
			String thread_sql ="select * from `"+tableOwner+"`.`"+tableName+ "` limit "+(i-1)*splitNumber+","+splitNumber;
			list.add(thread_sql);
		}
		
		return list;
	}
	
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
	public static List<String> getPagingTableSQLByCondition(String tableOwner,String tableName,String columns,long splitNumber,Connection sourceConn ,long total,String condition) throws SQLException{
		if(total<=0){
			logger.info("`"+tableOwner+"`.`"+tableName+"`>>数量量为空!");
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
		
		if(condition.indexOf(" limit ")>=0){
			list.add("select * from `"+tableOwner+"`.`"+tableName+ "` "+condition);
			return list;
		}
		
		
		for (int i = 1; i <= tableThreadNum; i++) {
			//待优化
			String thread_sql ="select * from `"+tableOwner+"`.`"+tableName+ "` "+condition+" limit "+(i-1)*splitNumber+","+splitNumber;
			list.add(thread_sql);
		}
		
		return list;
	}
	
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
			strQuery = "select  TABLE_ROWS from `information_schema`.`TABLES`  where table_schema='"
					+ tableOwner + "' and table_name='" + tableName + "'";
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

}
