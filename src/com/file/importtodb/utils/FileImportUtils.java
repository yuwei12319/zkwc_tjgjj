/**
 * 
 */
package com.file.importtodb.utils;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.apache.log4j.Logger;

import com.core.utils.Helper;

/**
 * 文件导入到数据库工具类
 */

public class FileImportUtils {
	 Logger logger = Logger.getLogger(FileImportUtils.class);
	
	 /**
		 * 去除列里面的自增列(DB2文件导入到库使用)
		 * @param sourceDataBaseType 
		 * @param sourceConn
		 * @param table 
		 * @param string
		 * @return
		 * @throws SQLException 
		 */
		public static List<String> removeIncrementColumnsList(String sourceDataBaseType, Connection sourceConn, List<String> columns, String tableName,String tableOwner) throws SQLException{
			
			if("AS400".equals(sourceDataBaseType)){
				return columns;
			}
			
			
			Helper helper = new Helper();
			String get_auto_columns = helper.getSqlByActivityKey(sourceDataBaseType.toUpperCase(),"GET_AUTOINCREMENT_COLUMNS");
			get_auto_columns = get_auto_columns.replace("$OWNER", tableOwner).replace("$TABLENAME",tableName);
			List<String> cols=new ArrayList<String>();
			Statement st = sourceConn.createStatement();
			ResultSet rs = st.executeQuery(get_auto_columns);
			Map<String,String> tempMap =new HashMap<String, String>();
			while (rs.next()) {
				if (null != rs.getString("colname")) {
					tempMap.put(rs.getString("colname"), rs.getString("IDENTITY"));
				}
			}
			for (String column : columns) {// 为了保证列的顺序,必须遍历传过来的columns
				if(null != tempMap.get(column) && !"Y".equalsIgnoreCase(tempMap.get(column))){
					cols.add(column);
				}
			}
			if(null != st){
				st.close();
				st = null;
			}
			if(null != rs){
				rs.close();
				rs = null;
			}
			return cols;
		}
		 
		
		
		/**
		 * 去除列里面的自增列(Oracle文件导入到库使用)
		 * @param sourceDataBaseType 
		 * @param sourceConn
		 * @param table 
		 * @param string
		 * @return
		 * @throws SQLException 
		 */
		public static List<String> removeVirtualColumnsList(String sourceDataBaseType, Connection sourceConn, List<String> columns, String tableName,String tableOwner) throws SQLException{
			Helper helper = new Helper();
			String get_auto_columns = helper.getSqlByActivityKey(sourceDataBaseType.toUpperCase(),"GET_VIRTUAL_COLUMNS");
			get_auto_columns = get_auto_columns.replace("$OWNER", tableOwner).replace("$TABLENAME",tableName);
			List<String> cols=new ArrayList<String>();
			Statement st = sourceConn.createStatement();
			ResultSet rs = st.executeQuery(get_auto_columns);
			Map<String,String> tempMap =new HashMap<String, String>();
			while (rs.next()) {
				if (null != rs.getString("COLUMN_NAME")) {
					tempMap.put(rs.getString("COLUMN_NAME"), rs.getString("COLUMN_NAME"));
				}
			}
			for (String column : columns) {// 为了保证列的顺序,必须遍历传过来的columns
				if(null == tempMap.get(column)){
					cols.add(column);
				}
			}
			if(null != st){
				st.close();
				st = null;
			}
			if(null != rs){
				rs.close();
				rs = null;
			}
			return cols;
		}
}
