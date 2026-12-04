/**
 * 
 */
package com.greenplum.mask.dbtodb;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

import org.apache.log4j.Logger;

import com.core.utils.StringEncrypter;
import com.core.utils.StringEncrypter.EncryptionException;
import com.zhhr.util.ParamUtil;

/**
 * 脱敏数据库连接
 * @author Charles Young
 */
public class PostgreSQLDatabase {
	
	private Logger logger = Logger.getLogger(PostgreSQLDatabase.class);
	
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
		  if (connection != null) {
			connection.close();
		  }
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
	/***
	 *  失败后重新连接数据库
	 *  
	 * @return
	 */
	public Connection getGreenplumConnection() throws SQLException {
		//重复连接数据库的次数
		Integer gp_failed_conn_rep_times = ParamUtil.getParamValue("GP_FAILED_CONN_REP_TIMES") == null ? 3
				: Integer.parseInt(ParamUtil.getParamValue("GP_FAILED_CONN_REP_TIMES"));
		Connection con = null;

		int repeatedTimes = 0;
		while (true) {
			repeatedTimes++;
			try {
				StringEncrypter stringEncrypter = new StringEncrypter("DESede");
				String pass = stringEncrypter.decrypt(password);
				con = DriverManager.getConnection(getURL(hostname, port,databaseName), user, pass);
			} catch (SQLException e) {
				con = null;
				logger.warn("Greenplum JDBC 尝试连接:" + repeatedTimes+ " 次，未获取连接！");
			} catch (EncryptionException e) {
				con = null;
				logger.warn("Greenplum JDBC 尝试连接:" + repeatedTimes+ " 次，未获取连接！");
			}

			if (con != null) {
				break;
			}

			if (gp_failed_conn_rep_times == repeatedTimes) {
				logger.error("Greenplum JDBC 尝试连接:" + repeatedTimes+ " 次！仍未获取连接,连接Greenplum数据仓库失败");
				throw new SQLException("Greenplum JDBC 尝试连接:" + repeatedTimes	+ " 次！仍未获取连接,连接Hive数据仓库失败");
			}

			try {
				//休眠3s
				Thread.sleep(3000);
			} catch (InterruptedException e) {
				e.printStackTrace();
			}
			logger.info("Greenplum JDBC 连接数据仓库失败！ 尝试连接:" + repeatedTimes);
		}
		return con;
	}
}
