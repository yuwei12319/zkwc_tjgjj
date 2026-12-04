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

public class GBaseDataServiceImpl implements IDataService {

	private static Logger logger = Logger.getLogger(GBaseDataServiceImpl.class);
	
	public List<String> getAllTableNameByUser(String user, Connection conn) {
		List<String> list = new ArrayList<String>();
		PreparedStatement ps = null;
		ResultSet rs = null;
		try {
			String sql = "SELECT table_name FROM information_schema.TABLES WHERE table_schema = ? and table_type='BASE TABLE' order by table_name";
			ps = conn.prepareStatement(sql);
			ps.setString(1, user);
			rs = ps.executeQuery();
			while(rs.next()){
				list.add(rs.getString("table_name"));
			}
		} catch (SQLException e) {
			e.printStackTrace();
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
			String sql = "select COLUMN_NAME,DATA_TYPE from INFORMATION_SCHEMA.COLUMNS where TABLE_SCHEMA=? and   TABLE_NAME=?";
			ps = conn.prepareStatement(sql);
			ps.setString(1, user);
			ps.setString(2, tableName);
			rs = ps.executeQuery();
			while(rs.next()){
				Column c= new Column();
				c.setName(rs.getString("COLUMN_NAME"));
				c.setType(rs.getString("DATA_TYPE"));
				list.add(c);
			}
		} catch (SQLException e) {
			e.printStackTrace();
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
		//	String sql = "SELECT count(*) FROM "+user+"."+tableName;
			
			String sql =	"select count(1) from (SELECT 1 FROM "+user+"."+tableName+" limit 2) as t";
			
		//	String sql = "SELECT count(*) FROM "+user+"."+tableName;
			
			ps = conn.prepareStatement(sql);
			rs = ps.executeQuery();
			rs.next();
			count = rs.getInt(1);
		} catch (SQLException e) {
			e.printStackTrace();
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
			String sql = "SELECT table_name FROM information_schema.TABLES WHERE table_name like ? and table_schema = ? and table_type='BASE TABLE' order by table_name ";
			ps = conn.prepareStatement(sql);
			ps.setString(1, tableName+"%");
			ps.setString(2, user);
			rs = ps.executeQuery();
			while(rs.next()){
				list.add(rs.getString("table_name"));
			}
		} catch (SQLException e) {
			e.printStackTrace();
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
	public String getFatherTableName(String user, Connection conn,
			String tableName) {
		String fatherTableName = null;
		PreparedStatement ps = null;
		ResultSet rs = null;
		String sql = null;
		try {
			 sql = "SELECT table_name FROM information_schema.TABLES WHERE table_name = ? and table_schema = ? and table_type='BASE TABLE' order by table_name ";
			ps = conn.prepareStatement(sql);
			ps.setString(1, tableName);
			ps.setString(2, user);
			rs = ps.executeQuery();
			while(rs.next()){
				fatherTableName = rs.getString("table_name");
			}
		} catch (SQLException e) {
			logger.error("异常sql=:"+sql+":tableName=:"+tableName+":user=:"+user);
			e.printStackTrace();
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

	public static void main(String[] args) throws ClassNotFoundException, SQLException{/*
		String url = "jdbc:gbase://10.4.66.46:5258";
		String driver = "com.gbase.jdbc.Driver";
		String user ="gbase";
		String passwd = "gbase";
		Connection conn =	SqlConnBuilder.getConnection(url, driver, user, passwd);
		String sql = "SELECT table_name FROM information_schema.TABLES WHERE table_type='BASE TABLE' order by table_name";
		PreparedStatement ps = conn.prepareStatement(sql);
		ResultSet rs = ps.executeQuery();
		while(rs.next()){
			System.out.println(rs.getString("table_name"));
		}
		conn.close();
	*/}
}
