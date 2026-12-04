package com.zhhr.util;

import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Properties;


public class JdbcUtil {
	
	private static Properties properties = new Properties();
	static{
		InputStream inputStream =  JdbcUtil.class.getClassLoader().getResourceAsStream("db.properties");
		try {
			properties.load(inputStream);
			Class.forName(properties.getProperty("driver"));
			inputStream.close();
			System.out.println("驱动加载成功！！");
		} catch (IOException e) {
			e.printStackTrace();
		} catch (ClassNotFoundException e) {
			e.printStackTrace();
		}
	}

	public static Connection getConnection()   {
		try {
			
			String url = properties.getProperty("url");
			System.out.println(url+"******************");
			return DriverManager.getConnection(url, properties.getProperty("username"), properties.getProperty("password"));
		} catch (SQLException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
		return null;
	}
	

	public static void release(ResultSet rs, Statement stmt, Connection conn) {
		if (rs != null) {
			try {
				rs.close();
			} catch (SQLException e) {
				e.printStackTrace();
			}
			rs = null;
		}
		if (stmt != null) {
			try {
				stmt.close();
			} catch (SQLException e) {
				e.printStackTrace();
			}
			stmt = null;
		}
		if (conn != null) {
			try {
				conn.close();
			} catch (SQLException e) {
				e.printStackTrace();
			}
			conn = null;
		}
	}
	public static void main(String[] args) {
		String bb = "te,s,t,";
		bb = bb.replace(",", ";");
		System.out.println(bb);
		Connection conn = JdbcUtil.getConnection();
		System.out.println(conn);		
	}
}
