package org.xli.dm.service.impl;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import org.apache.log4j.Logger;
import org.xli.dm.model.Column;
import org.xli.dm.service.IDataService;

public class Db2DataServiceImpl implements IDataService {
	
	private static Logger logger = Logger.getLogger(Db2DataServiceImpl.class);

	public List<String> getAllTableNameByUser(String user, Connection conn) {
		List<String> list = new ArrayList<String>();
		PreparedStatement ps = null;
		ResultSet rs = null;
		try {
			String sql = "SELECT TABNAME FROM SYSCAT.TABLES WHERE TABSCHEMA = ? AND TYPE = 'T' ORDER BY TABNAME";
			ps = conn.prepareStatement(sql);
			ps.setString(1, user);
			rs = ps.executeQuery();
			while(rs.next()){
				list.add(rs.getString("TABNAME"));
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

	public List<Column> getTableColumnsByTable(String user, Connection conn,String tableName) {
		List<Column> list = new ArrayList<Column>();
		PreparedStatement ps = null;
		ResultSet rs = null;
		try {
			String sql = "SELECT colname,typename FROM SYSCAT.COLUMNS where TABNAME=? and tabschema=? ORDER BY COLNO";
			ps = conn.prepareStatement(sql);
			ps.setString(1, tableName);
			ps.setString(2, user);
			rs = ps.executeQuery();
			while(rs.next()){
				Column c= new Column();
				c.setName(rs.getString("colname"));
				c.setType(rs.getString("typename"));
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
		String sql = null;
		try {
			 sql = "SELECT count(1) FROM ( SELECT * FROM  \"" + user.trim() + "\".\"" + tableName + "\" FETCH FIRST 100 ROW ONLY)";
			ps = conn.prepareStatement(sql);
			rs = ps.executeQuery();
			rs.next();
			count = rs.getInt(1);
		} catch (SQLException e) {
			logger.error("异常sql=:["+sql+"]"+e.toString(),e);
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
			String sql = "SELECT TABNAME FROM SYSCAT.TABLES WHERE  TABNAME like ? AND TABSCHEMA = ? AND TYPE = 'T'  ORDER BY TABNAME";
			ps = conn.prepareStatement(sql);
			ps.setString(1, tableName+"%");
			ps.setString(2, user);
			rs = ps.executeQuery();
			while(rs.next()){
				list.add(rs.getString("TABNAME"));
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
			String sql = "SELECT TABNAME FROM SYSCAT.TABLES WHERE  TABNAME = ? AND TABSCHEMA = ? AND TYPE = 'T'  ORDER BY TABNAME";
			ps = conn.prepareStatement(sql);
			ps.setString(1, tableName);
			ps.setString(2, user);
			rs = ps.executeQuery();
			while(rs.next()){
				fatherTableName = rs.getString("TABNAME");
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

	public static void main(String[] args) throws SQLException {/*
		Connection conn = null;
		try{
			String url = "jdbc:db2://localhost:50000/xli";
			String driver = "com.ibm.db2.jcc.DB2Driver";
			String user ="DB2ADMIN";
			String passwd = "qwe123";
			String tableName ="FTABLE";
			conn =	SqlConnBuilder.getConnection(url, driver, user, passwd);
//			List<String> list = new Db2DataServiceImpl().getAllTableNameByUser(user, conn);
//			List<Column> list = new Db2DataServiceImpl().getTableColumnsByTable(user, conn, tableName);
//			List<String> list = new Db2DataServiceImpl().getSonTableName(user, conn,"A24003_BI_INT_ITEM");
//			System.out.println(list);
			System.out.println(new Db2DataServiceImpl().queryTableDataCount(conn, user, tableName));
//			System.out.println(new Db2DataServiceImpl().getFatherTableName(user, conn, tableName));
		}catch(Exception e){
			logger.error(e.toString(),e);
		}finally{
			if(conn != null){
				conn.close();
			}
		}
	*/}

}
