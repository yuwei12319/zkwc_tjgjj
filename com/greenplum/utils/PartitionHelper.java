package com.greenplum.utils;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;

import org.apache.log4j.Logger;

public class PartitionHelper {
	public static Logger logger = Logger.getLogger(PartitionHelper.class);
	
	/**
	 * 判断是否分区表(父表)
	 * 
	 * @param sourceConn
	 * @param sourceOwner
	 * @param sourceTable
	 * @return
	 */
	public static boolean  isPartitionParentTable(Connection sourceConn, String sourceOwner,
			String sourceTable) {
		boolean flag = false;
		String complete_tableName = "\""+sourceOwner+"\".\""+sourceTable+"\"";
		try {
			Statement st = sourceConn.createStatement();
			//select count(*) from pg_partition where parrelid='ming1.sales1'::regclass
			String part_sql = "select count(1) NUM from pg_partition where parrelid='"+complete_tableName+"'::regclass";
			ResultSet rs = st.executeQuery(part_sql);
			if (null != rs && rs.next()) {
				int num = rs.getInt("NUM");
				if (num > 0) {
					flag = true;
				}
			}
			rs.close();
			st.close();
		} catch (Exception e) {
			flag = false;
			e.printStackTrace();
			logger.error("判断是否分区异常");
			return flag;
		}
		return flag;
	}
	/**
	 * 判断是否分区表(子表)
	 * 
	 * @param sourceConn
	 * @param sourceOwner
	 * @param sourceTable
	 * @return
	 */
	public static String  getParentNameByChildName(Connection sourceConn, String sourceOwner,
			String sourceTable) {
		String result = null;
		String complete_tableName = "\""+sourceOwner+"\".\""+sourceTable+"\"";
		try {
			Statement st = sourceConn.createStatement();
			/*
			 * select pp.parrelid::regclass tablename
			FROM pg_partition pp, pg_partition_rule pr1 
			 WHERE pp.paristemplate = false and pr1.paroid= pp.oid and pr1.parchildrelid ='ming1.sales1_1_prt_7'::regclass
			 */
			String part_sql = "select pp.parrelid::regclass tablename from pg_partition pp, pg_partition_rule pr1 where pp.paristemplate = false and pr1.paroid= pp.oid and pr1.parchildrelid ='"+complete_tableName+"'::regclass";	  
			ResultSet rs = st.executeQuery(part_sql);
			if (null != rs && rs.next()) {
				result = rs.getString("tablename");
			}
			rs.close();
			st.close();
		} catch (Exception e) {
			e.printStackTrace();
			logger.error("判断是否分区异常");

		}
		return result;
	}	
	/**
	 * 判断是否分区表(子表)
	 * 
	 * @param sourceConn
	 * @param sourceOwner
	 * @param sourceTable
	 * @return
	 */
	public static boolean  isPartitionChildTable(Connection sourceConn, String sourceOwner,
			String sourceTable) {
		boolean flag = false;
		String complete_tableName = sourceOwner+"."+sourceTable;
		try {
			Statement st = sourceConn.createStatement();
			String part_sql = "select parchildrelid from pg_partition_rule b where b.parchildrelid='"+complete_tableName+"'::regclass";
			ResultSet rs = st.executeQuery(part_sql);
			if (null != rs && rs.next()) {
				int num = rs.getInt("NUM");
				if (num > 0) {
					flag = true;
				}
			}
			rs.close();
			st.close();
		} catch (Exception e) {
			flag = false;
			e.printStackTrace();
			logger.error("判断是否分区异常");
			return flag;

		}
		return flag;
	}
}
