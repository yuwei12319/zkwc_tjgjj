package com.sqlserver.utils;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import org.apache.log4j.Logger;

import com.core.utils.DBUtils;
import com.core.utils.Helper;
import com.sqlserver.mask.SqlserverToSqlserverTask;
import com.zhhr.dao.TableColumnsTaskMapper;
import com.zhhr.entity.TableColumnsTask;
import com.zhhr.entity.TableTask;
import com.zhhr.util.SpringUtil;

public class SqlserverUtils {
	private static Logger logger = Logger.getLogger(SqlserverToSqlserverTask.class);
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
	public  static List<String> getPagingTableSQL(String IsSysCount,String tableOwner,String tableName,String columns,long splitNumber,Connection sourceConn ,long total,String tableId) throws SQLException{
		
		String strQuery = "";
		
		if(total<=0){
			if("Y".equals(IsSysCount)){
				strQuery = "select count(1) from \""+tableOwner+"\".["+tableName+"] WITH(NOLOCK) ";
				total = DBUtils.queryCount(strQuery, sourceConn);
			}
			
			if(total<=0){
				logger.info(tableOwner+"\".\""+tableName+">>数量量为空!");
				return null;
			}
		}else if(splitNumber >= total){//分页数量>=表的总量
			
			List<String> list = new ArrayList<String>();
			list.add("SELECT " + columns+ " FROM "+ tableOwner + ".[" + tableName+ "] WITH(NOLOCK) ");
			return list;
		}
		
		
		

		
		
		//表需线程数
		long tableThreadNum = 0l;
		if((total%splitNumber)==0){//整除
			tableThreadNum=total / splitNumber;
		}else{//有余+1
			tableThreadNum = (total / splitNumber) + 1;
		}
		List<String> list = new  ArrayList<String>();
		//String column = columns.split(",",-1)[0];
		TableColumnsTaskMapper tableColumnsTaskDm=(TableColumnsTaskMapper) SpringUtil.getBean("tableColumnsTaskMapper");
		
		List<String> cols1 = tableColumnsTaskDm.getColsByid(tableId);
		List<String> cols = tableColumnsTaskDm.getKeyColsByid(tableId);
		String column ="";
		if(null != cols && cols.size()>=1){
			
			for(String col:cols){
				column = column +"\""+col+"\",";	
			}
			
			column = column.substring(0,column.length()-1);
		}else{
			column = cols1.get(0);
		}
		
		for (int i = 1; i <= tableThreadNum; i++) {
			//待优化
			String thread_sql="SELECT TOP ("+splitNumber+") "+columns+" FROM ( SELECT TOP ("+(splitNumber*i)+") row_number() over(order by "
			+column+" ASC) as rownumber,*  FROM \""+tableOwner+"\".["+tableName+ "] WITH(NOLOCK) )  A  where A.rownumber > "+(splitNumber*(i-1));
			logger.info(thread_sql);
			list.add(thread_sql);
		}
		
		return list;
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
	public  static List<String> getPagingTableSQLByCondition(String tableOwner,String tableName,String columns,long splitNumber,Connection sourceConn ,long total,String condition,TableTask tableTask) throws SQLException{
		if(total<=0){
			logger.info(tableOwner+"\".\""+tableName+">>数量量为空!");
			return null;
		}else if(splitNumber >= total){//分页数量>=表的总量
			
			List<String> list = new ArrayList<String>();
			list.add("SELECT " + columns+ " FROM "+ tableOwner + ".[" + tableName+ "] WITH(NOLOCK) "+condition);
			return list;
		}
		//表需线程数
		long tableThreadNum = 0l;
		if((total%splitNumber)==0){//整除
			tableThreadNum = total / splitNumber;
		}else{//有余+1
			tableThreadNum = (total / splitNumber) + 1;
		}
		List<String> list = new  ArrayList<String>();
		//String column = columns.split(",",-1)[0];
		
		TableColumnsTaskMapper tableColumnsTaskDm=(TableColumnsTaskMapper) SpringUtil.getBean("tableColumnsTaskMapper");
		
		List<String> cols1 = tableColumnsTaskDm.getColsByid(tableTask.getTableId());
		List<String> cols = tableColumnsTaskDm.getKeyColsByid(tableTask.getTableId());
		String column ="";
		if(null != cols && cols.size()>=1){
			
			for(String col:cols){
				column = column +"\""+col+"\",";	
			}
			
			column = column.substring(0,column.length()-1);
		}else{
			column = cols1.get(0);
		}
		
		
		for (int i = 1; i <= tableThreadNum; i++) {
			//待优化
			String thread_sql = "SELECT TOP ("+splitNumber+") "+columns+" FROM ( SELECT TOP ("+(splitNumber*i)+") row_number() over(order by "
			+column+" ASC) as rownumber,*  FROM \""+tableOwner+"\".["+tableName+ "] WITH(NOLOCK)  "+condition+")  A " +
					" where A.rownumber > "+(splitNumber*(i-1));
			logger.info(thread_sql);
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
	public static long getSourceCount(String IsSysCount, String tableOwner,
			String tableName, Connection sourceConn) throws SQLException {
		String strQuery = "";
		if ("Y".equals(IsSysCount)) {
			strQuery = "select  sum(ROWS) from sys.partitions where object_id = (select object_id from sys.tables   where name ='"
					+ tableName + "' and schema_id=(select schema_id from sys.schemas where name ='" + tableOwner + "'))";
		} else {
			strQuery = "select count(1) from \"" + tableOwner + "\".[" + tableName + "]";
		}
		long total = DBUtils.queryCount(strQuery, sourceConn);
		return total;
	}
	
	/**
	 * 根据条件获取数据量
	 * @param IsSysCount
	 * @param tableOwner
	 * @param tableName
	 * @param sourceConn
	 * @return
	 * @throws SQLException
	 */
	public static long getSourceCountByCondition(String tableOwner, String tableName, Connection sourceConn,String condition) throws SQLException {
		String strQuery = "select count(*) from \"" + tableOwner + "\".[" + tableName + "] " + condition;
		long total = DBUtils.queryCount(strQuery, sourceConn);
		return total;
	}
	
	/**
	 * 去除列里面的时间戳类型
	 * @param sourceDataBaseType 
	 * @param sourceConn
	 * @param table 
	 * @param string
	 * @return
	 * @throws SQLException 
	 */
	public static String removeTimestampColumns(String sourceDataBaseType, Connection sourceConn, String columns, TableTask table) throws SQLException{
		Helper helper = new Helper();
		String get_timestamp_column = helper.getSqlByActivityKey(sourceDataBaseType.toUpperCase(),"GET_TIMESTAMP_COL");
		get_timestamp_column = get_timestamp_column.replace("$TABLENAME",table.getTableName());
		
		Statement st = sourceConn.createStatement();
		ResultSet rs = st.executeQuery(get_timestamp_column);
		while(rs.next()){
			if(null != rs.getString("colName") && ("timestamp".equalsIgnoreCase(rs.getString("type"))
				)){
				columns = columns.replace(",\""+rs.getString("colName")+"\"", "").replace("\""+rs.getString("colName")+"\",", "");
				logger.info("移除时间戳列>>"+rs.getString("colName"));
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
		return columns;
	}
	
	/**
	 * 去除列里面的时间戳
	 * @param sourceDataBaseType 
	 * @param sourceConn
	 * @param table 
	 * @param string
	 * @return
	 * @throws SQLException 
	 */
	public static List<TableColumnsTask> removeTimestampInList(String sourceDataBaseType, Connection sourceConn, List<TableColumnsTask> tableColumnsTasks, TableTask table) throws SQLException{
		Helper helper = new Helper();
		String get_timestamp_column = helper.getSqlByActivityKey(sourceDataBaseType.toUpperCase(),"GET_TIMESTAMP_COL");
		get_timestamp_column = get_timestamp_column.replace("$TABLENAME",table.getTableName());
		
		Statement st = sourceConn.createStatement();
		ResultSet rs = st.executeQuery(get_timestamp_column);
		while(rs.next()){
			if(null != rs.getString("colName") && ("timestamp".equalsIgnoreCase(rs.getString("type")) 
				)){
				for(Iterator it = tableColumnsTasks.iterator(); it.hasNext();){
					TableColumnsTask tableColumnsTask = (TableColumnsTask) it.next();
					if(rs.getString("colName").equals(tableColumnsTask.getColumnName())){
						it.remove();
						logger.info("移除时间戳列>>"+rs.getString("colName"));
					}
				}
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
		return tableColumnsTasks;
	}
	
	public static void turnOffIdentityInsert(Connection conn ,TableTask tableTask){
		if(null!=conn&&tableTask!=null){
			String sqlIdentity = "select is_identity from sys.columns where object_id =(select object_id from sys.tables where name ='TABLENAME' and schema_id = (select schema_id from sys.schemas where name ='OWNER')) ";
			sqlIdentity = sqlIdentity.replace("TABLENAME",tableTask.getTableName()).replace("OWNER", tableTask.getTableOwner());
			String sql = "SET IDENTITY_INSERT \""+tableTask.getTableOwner()+"\".\""+tableTask.getTableName() +"\" ON";
			Statement st =null;
			ResultSet rs  =null;
			try {
				logger.info("turnOffIdentityInsert==:"+sql);
				logger.info("sqlIdentity==:"+sqlIdentity);
				DBUtils.executeSql(sqlIdentity, conn);
				DBUtils.executeSql(sql, conn);
				
				st = conn.createStatement();
			} catch (SQLException e1) {
				e1.printStackTrace();
			}
			try {
				rs = st.executeQuery(sqlIdentity);
				while(null!=rs&&rs.next()){
					if(true ==rs.getBoolean(1)){
					//	st.execute(sql);
						return;
					}
				}
				
			} catch (SQLException e) {
				e.printStackTrace();
			}finally{
				if(st!=null){
					try {
						st.close();
						st = null;
					} catch (SQLException e) {
						e.printStackTrace();
					}
				}
				if(rs!=null){
					try {
						rs.close();
						rs = null;
					} catch (SQLException e) {
						e.printStackTrace();
					}
				}
				sqlIdentity =null;
				sql = null;
			}
		}
		else{
			throw new NullPointerException(" 连接或表任务为空");
		}
	}
	
}
