package org.xli.dm.service.impl;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.apache.log4j.Logger;
import org.xli.dm.Constant;
import org.xli.dm.model.Column;
import org.xli.dm.service.IDataService;

public class HiveDataServiceImpl implements IDataService {
	
	private static Logger logger = Logger.getLogger(HiveDataServiceImpl.class);
	private static final Map<String,String> checkDbOwner = new HashMap<String,String>();

	public List<String> getAllTableNameByUser(String user, Connection conn) {
		List<String> list = new ArrayList<String>();
		PreparedStatement ps = null;
		ResultSet rs = null;
		try {
			checkDBOwner(user,conn);
			String sql  = "show tables";
			ps = conn.prepareStatement(sql);
			rs = ps.executeQuery();
			while(rs.next()){
				list.add(rs.getString("tab_name"));
			}
		} catch (SQLException e) {
			logger.error(e.toString(),e);
		}finally{
			try {
				if(rs != null){
					rs.close();
				}
			} catch (SQLException e) {
				logger.error(e.toString(),e);
			}
			try {
				if(ps != null){
					ps.close();
				}
			} catch (SQLException e) {
				logger.error(e.toString(),e);
			}
		}
		//是否检测hive view true则对view进行检查剔除掉 false则不进行检查删除
		if(Constant.getSystemParameter().isCheckHiveView()){
			logger.info("remove view start:"+System.currentTimeMillis());
			for(int i=0;i<list.size();i++){
				if(!checkTable(list.get(i),conn)){
					list.remove(i);
					i--;
				}
			}
			logger.info("remove view end:"+System.currentTimeMillis());
		}
		return list;
	}
	private boolean checkTable(String tableName, Connection conn){
		PreparedStatement ps = null;
		ResultSet rs = null;
		String sql  = "desc formatted "+tableName;
		try {
			ps = conn.prepareStatement(sql);
			rs = ps.executeQuery();
			while(rs.next()){
//				Table Type:            VIRTUAL_VIEW
//				Table Type:            MANAGED_TABLE          null
				if("Table Type:".equals(rs.getString(1).trim())){
					if("MANAGED_TABLE".equals(rs.getString(2).trim())){
						return true;
					}else{
						return false;
					}
				}
			}
		} catch (SQLException e) {
			logger.error(e.toString(),e);
		}finally{
			try {
				if(rs != null){
					rs.close();
				}
			} catch (SQLException e) {
				logger.error(e.toString(),e);
			}
			try {
				if(ps != null){
					ps.close();
				}
			} catch (SQLException e) {
				logger.error(e.toString(),e);
			}
		}
		return false;
	}

	public List<Column> getTableColumnsByTable(String user, Connection conn,String tableName) {
		List<Column> list = new ArrayList<Column>();
		PreparedStatement ps = null;
		ResultSet rs = null;
		try {
			checkDBOwner(user,conn);
			String sql = "desc "+tableName;
			ps = conn.prepareStatement(sql);
			rs = ps.executeQuery();
			while(rs.next()){
				Column c= new Column();
				c.setName(rs.getString("col_name"));
				c.setType(rs.getString("data_type"));
				list.add(c);
			}
		} catch (SQLException e) {
			logger.error(e.toString(),e);
		}finally{
			try {
				if(rs != null){
					rs.close();
				}
			} catch (SQLException e) {
				logger.error(e.toString(),e);
			}
			try {
				if(ps != null){
					ps.close();
				}
			} catch (SQLException e) {
				logger.error(e.toString(),e);
			}
		}
		return list;
	}
	
	@Override
	public int queryTableDataCount(Connection conn,String user,String tableName) {
		int count = 0;
		PreparedStatement ps = null;
		ResultSet rs = null;
		try {
			String sql = "SELECT 1 from "+user+"."+tableName+" limit 2 ";
			ps = conn.prepareStatement(sql);
			rs = ps.executeQuery();
			if(rs.next()){
				count = rs.getInt(1);
			}
		} catch (SQLException e) {
			logger.error(e.toString(),e);
		}finally{
			try {
				if(rs != null){
					rs.close();
				}
			} catch (SQLException e) {
				logger.error(e.toString(),e);
			}
			try {
				if(ps != null){
					ps.close();
				}
			} catch (SQLException e) {
				logger.error(e.toString(),e);
			}
		}
		return count;
	}

	@Override
	public List<String> getSonTableName(String user, Connection conn,
			String tableName) {
		List<String> list = new ArrayList<String>();
		PreparedStatement ps = null;
		ResultSet rs = null;
		try {
			checkDBOwner(user,conn);
			String sql = "show tables '"+tableName+"*'";
			ps = conn.prepareStatement(sql);
			rs = ps.executeQuery();
			while(rs.next()){
				list.add(rs.getString("tab_name"));
			}
		} catch (SQLException e) {
			logger.error(e.toString(),e);
		}finally{
			try {
				if(rs != null){
					rs.close();
				}
			} catch (SQLException e) {
				logger.error(e.toString(),e);
			}
			try {
				if(ps != null){
					ps.close();
				}
			} catch (SQLException e) {
				logger.error(e.toString(),e);
			}
		}
		return list;
	}

	@Override
	public String getFatherTableName(String user, Connection conn,String tableName) {
		String fatherTableName = null;
		PreparedStatement ps = null;
		ResultSet rs = null;
		try {
			checkDBOwner(user,conn);
			String sql  = "show tables '"+tableName+"'";
			ps = conn.prepareStatement(sql);
			rs = ps.executeQuery();
			while(rs.next()){
				fatherTableName = rs.getString("tab_name");
			}
		} catch (SQLException e) {
			logger.error(e.toString(),e);
		}finally{
			try {
				if(rs != null){
					rs.close();
				}
			} catch (SQLException e) {
				logger.error(e.toString(),e);
			}
			try {
				if(ps != null){
					ps.close();
				}
			} catch (SQLException e) {
				logger.error(e.toString(),e);
			}
		}
		return fatherTableName;
	}
	
	private void checkDBOwner(String dbOwner,Connection conn) throws SQLException{
		PreparedStatement ps = null;
		String curDbOwner = checkDbOwner.get(conn.toString());
		if(curDbOwner == null){
			synchronized (checkDbOwner) {
				if(checkDbOwner.get(conn.toString()) == null){
					checkDbOwner.put(conn.toString(), dbOwner);
				}
			}
		}
		if(!dbOwner.equals(curDbOwner)){
			String sql = "use "+dbOwner;
			try {
				ps = conn.prepareStatement(sql);
				ps.execute();
			} catch (SQLException e) {
				logger.error(e.toString(),e);
				throw e;
			}finally{
				if(ps != null){
					try {
						ps.close();
					} catch (SQLException e) {
						logger.error(e.toString(),e);
						throw e;
					}
				}
			}
		}
		
	}
	
	public static void main(String args[]){
//	    String driver =  "org.apache.hive.jdbc.HiveDriver";
//	    String url = "jdbc:hive2://10.4.66.60:10000/default";
//	    Connection connection = null;
//	    ResultSet resultSet = null;
//	      try {
//	    	  connection = SqlConnBuilder.getConnection(url, driver,"zhangsan","zhangsan123");
//////	    	  String sql = "CREATE TABLE IF NOT EXISTS A24003_BI_INT_ITEM_20171211("+
//////			    		"ID INT,"+
//////						"NAME STRING,"+
//////						"DOC STRING,"+
//////						"DOCS STRING,"+
//////						"NO STRING,"+
//////						"NO1 STRING"+
//////						")";
//////	    	  String sql = "insert into A24003_BI_INT_ITEM_20171211 values(1,'NAME STRING','DOC STRING','DOCS STRING','NO STRING','NO1 STRING')";
////	    	  String sql = "select * from tabletest";
////	    	  String sql = "desc formatted view_test";
////	    	  String sql = "desc formatted mytest";
////	    	  Statement statement = connection.createStatement();
////	    	  statement.execute(sql);
////	    	  resultSet = statement.executeQuery(sql);
////	    	  System.out.println(resultSet.getMetaData().getColumnCount());
////	    	  while(resultSet.next()){
////	    		  System.out.println(resultSet.getObject(1)+"   "+resultSet.getObject(2)+"   "+resultSet.getObject(3));
////	    	  }
//	    	  System.out.println(System.currentTimeMillis());
//	    	  System.out.println(new HiveDataServiceImpl().getAllTableNameByUser("default", connection));
//	    	  System.out.println(System.currentTimeMillis());
//////	    	  System.out.println(new HiveDataServiceImpl().getTableColumnsByTable("weidu", connection, "A24003_BI_INT_ITEM_20171211"));
////	    	  System.out.println(new HiveDataServiceImpl().queryTableDataCount( connection, "weidu","A24003_BI_INT_ITEM_YYYYMMDD"));
//////	    	  System.out.println(new HiveDataServiceImpl().getSonTableName("weidu", connection, "a24003_bi_int_item"));
//////	    	  System.out.println(new HiveDataServiceImpl().getFatherTableName("default", connection, "a24003_bi_int_item_20171211"));
////    	  System.out.println(new HiveDataServiceImpl().checkTable("view_test", connection));
//////	    	  System.out.println(connection);
//		} catch (ClassNotFoundException e) {
//			e.printStackTrace();
//		} catch (SQLException e) {
//			e.printStackTrace();
//		}finally{
//			if(resultSet != null){
//				try {
//					resultSet.close();
//				} catch (SQLException e) {
//					e.printStackTrace();
//				}
//			}
//			 try {
//				 if(connection != null)
//				connection.close();
//			} catch (SQLException e) {
//				e.printStackTrace();
//			}
//		}
//	   
//	   
	  }

}
