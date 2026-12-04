package org.xli.dm.service;

import java.sql.Connection;
import java.util.List;

import org.xli.dm.model.Column;

public interface IDataService {
	
	/**
	 * 获取用户下所有表名
	 * @param user
	 * @param conn
	 * @return
	 */
	List<String> getAllTableNameByUser(String user,Connection conn);

	/**
	 * 获取用户下该表的字段信息
	 * @param user
	 * @param conn
	 * @param tableName
	 * @return
	 */
	List<Column> getTableColumnsByTable(String user,Connection conn,String tableName);
	
	/**
	 * 查询某表有多少条数据
	 * @param user
	 * @param conn
	 * @param tableName
	 * @return
	 */
	int queryTableDataCount(Connection conn,String user,String tableName);
	
	/**
	 * 获取父表的所有子表名称
	 * @param user
	 * @param conn
	 * @param tableName
	 * @return
	 */
	List<String> getSonTableName(String user,Connection conn,String tableName);
	
	/**
	 * 获取父表名称
	 * @param user
	 * @param conn
	 * @param tableName
	 * @return
	 */
	String getFatherTableName(String user,Connection conn,String tableName);
}
