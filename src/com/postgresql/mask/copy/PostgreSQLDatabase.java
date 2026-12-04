/**
 * 
 */
package com.postgresql.mask.copy;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

import com.core.utils.StringEncrypter;

/**
 * 脱敏数据库连接
 * @author Charles Young
 */
public class PostgreSQLDatabase {

	private String hostname;

	private String port;

	private String databaseName;

	private String user;

	private String password;

	public PostgreSQLDatabase() {
		this.hostname = "127.0.0.1";
		this.port = "5432";
		this.databaseName = "gpadmin";
		this.user = "gpadmin";
		this.password = "";
	}

	public PostgreSQLDatabase(String hostname, String port, String databaseName, String user, String password) {
		this.hostname = hostname;
		this.port = port;
		this.databaseName = databaseName;
		this.user = user;
		this.password = password;
	}

	public String getURL( String hostname, String port, String databaseName ) {
		return "jdbc:postgresql://" + hostname + ":" + port + "/" + databaseName;
    }

	static {
		try {
			Class.forName("org.postgresql.Driver");
		} catch (ClassNotFoundException e) {
			throw new RuntimeException("postgresql jdbc jar not Found.", e);
		}
	}

	public Connection getConnection() {
		Connection connection;
		try {
			StringEncrypter stringEncrypter = new StringEncrypter("DESede");
			String pass = stringEncrypter.decrypt(password);
			connection = DriverManager.getConnection(getURL(hostname, port, databaseName), user, pass);
		} catch (Exception e) {
			throw new RuntimeException("connect gostgresl failed.", e);
		}
		return connection;
	}

	public void closeConnection(Connection connection) {
		try {
			connection.close();
		} catch (SQLException e) {
			throw new RuntimeException("close connection failed.", e);
		}
	}

	public Connection getConnection(int times) {
		Connection connection = null;
		for (int i=0; i<times ; i++) {
			try {
				StringEncrypter stringEncrypter = new StringEncrypter("DESede");
				String pass = stringEncrypter.decrypt(password);
				connection = DriverManager.getConnection(getURL(hostname, port, databaseName), user, pass);
				return connection;
			} catch (Exception e) {
				try {
					Thread.sleep(10);
				} catch (InterruptedException e1) {
				}
			}
		}
		return null;
	}

	public boolean isDisconnection(Connection connection) {
		try {
			return !connection.isValid(10);
		} catch (SQLException e) {
			// 异常不可能发生, 除非isValid为负数
		}
		return true;
	}

}
