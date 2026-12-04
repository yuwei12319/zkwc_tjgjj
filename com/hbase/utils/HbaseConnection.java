package com.hbase.utils;

import java.io.IOException;
import java.sql.Array;
import java.sql.Blob;
import java.sql.CallableStatement;
import java.sql.Clob;
import java.sql.DatabaseMetaData;
import java.sql.NClob;
import java.sql.PreparedStatement;
import java.sql.SQLClientInfoException;
import java.sql.SQLException;
import java.sql.SQLWarning;
import java.sql.SQLXML;
import java.sql.Savepoint;
import java.sql.Statement;
import java.sql.Struct;
import java.util.Map;
import java.util.Properties;
import java.util.concurrent.Executor;

import org.apache.hadoop.conf.Configuration;
import org.apache.hadoop.hbase.HBaseConfiguration;
import org.apache.hadoop.hbase.client.Connection;
import org.apache.hadoop.hbase.client.ConnectionFactory;
import org.apache.hadoop.security.UserGroupInformation;
import org.apache.log4j.Logger;

import com.zhhr.util.ParamUtil;

public class HbaseConnection implements java.sql.Connection {
	private static Logger logger = Logger.getLogger(HbaseConnection.class);

	
	private String quorum = null;
	private String clientPort = null;
	private String znodeParent = null;
	private String businessType = null;
	private Connection connection = null;

	public HbaseConnection( String quorum, String clientPort,String znodeParent,String businessType) throws Exception {
		this.quorum = quorum;
		this.clientPort = clientPort;
		this.znodeParent = znodeParent;
		this.businessType=businessType;
		initConnection();
	}
	private void  initConnection() throws IOException  {
    	Configuration configuration = HBaseConfiguration.create();
		configuration.set("hbase.zookeeper.quorum", quorum);
		if (clientPort != null) {
			configuration.set("hbase.zookeeper.property.clientPort", clientPort);
		}
		configuration.set("zookeeper.znode.parent", znodeParent == null||"".equals(znodeParent) ? "/hbase" : znodeParent);
		   // 重试次数，默认为14，可配置为3
	    configuration.set("hbase.client.retries.number", "3");
	    configuration.set("dfs.socket.timeout", "300000");
	  //配置kerberos
	  		if ("Y".equalsIgnoreCase(ParamUtil.getParamValue("HBASE_TARGET_KERBEROS"))
	  				&&"TARGET".equals(businessType)) {
	  			
	  			   String krb5File = ParamUtil.getParamValue("HBASE_TARGET_KERBEROS_KRB5_PATH");
	  			    /** kerberos principal*/
	  		        String kerUser =ParamUtil.getParamValue("HBASE_TARGET_KERBEROS_LOGINUSER");
	  		        /** 对应kerberos principal的keytab文件,从服务器获取放置本地*/
	  		        String keyPath =ParamUtil.getParamValue("HBASE_TARGET_KERBEROS_KEYTAB_PATH");
	  		      String kerberosPrincipal =ParamUtil.getParamValue("HBASE_TARGET_KERBEROS_PRINCIPAL");
	  			/** 设置安全认证方式为kerberos */
	  		      configuration.set("hadoop.security.authentication", "kerberos");
	  		      if(kerberosPrincipal!=null&&"".equals(kerberosPrincipal)) {
	  			configuration.set("kerberos.principal" ,kerberosPrincipal );
	  	  		configuration.set("hbase.master.kerberos.principal",kerberosPrincipal);
	  	  		configuration.set("hbase.regionserver.kerberos.principal",kerberosPrincipal);
	  		      }
	  			 /** 设置krb5.conf到环境变量*/
	  			System.setProperty("java.security.krb5.conf",krb5File);
	  			UserGroupInformation.setConfiguration(configuration);
	  			try {
	  				UserGroupInformation.loginUserFromKeytab(kerUser, keyPath);
	  				logger.info("目标HBASE 身份验证成功：kerUser="+kerUser+",keyPath="+keyPath+",krb5File="+krb5File+",kerberosPrincipal="+kerberosPrincipal);
	  			} catch (IOException e) {
	  				e.printStackTrace();
	  			}
	  		}else if("Y".equalsIgnoreCase(ParamUtil.getParamValue("HBASE_SOURCE_KERBEROS"))
	  				&&"SOURCE".equals(businessType)
	  				) {
	  			   String krb5File = ParamUtil.getParamValue("HBASE_SOURCE_KERBEROS_KRB5_PATH");
	  			    /** kerberos principal*/
	  		        String kerUser =ParamUtil.getParamValue("HBASE_SOURCE_KERBEROS_LOGINUSER");
	  		        /** 对应kerberos principal的keytab文件,从服务器获取放置本地*/
	  		        String keyPath =ParamUtil.getParamValue("HBASE_SOURCE_KERBEROS_KEYTAB_PATH");
		  		    String kerberosPrincipal =ParamUtil.getParamValue("HBASE_SOURCE_KERBEROS_PRINCIPAL");

	  			/** 设置安全认证方式为kerberos */
	  		    configuration.set("hadoop.security.authentication", "kerberos");
	  		  if(kerberosPrincipal!=null&&"".equals(kerberosPrincipal)) {
	  		  configuration.set("kerberos.principal" ,kerberosPrincipal );
	  		configuration.set("hbase.master.kerberos.principal",kerberosPrincipal);
	  		configuration.set("hbase.regionserver.kerberos.principal",kerberosPrincipal);
	  		  }
	  			 /** 设置krb5.conf到环境变量*/
	  			System.setProperty("java.security.krb5.conf",krb5File);
	  			UserGroupInformation.setConfiguration(configuration);
	  			try {
	  				UserGroupInformation.loginUserFromKeytab(kerUser, keyPath);
	  				logger.info("源 HBASE 身份验证成功：kerUser="+kerUser+",keyPath="+keyPath+",krb5File="+krb5File+",kerberosPrincipal="+kerberosPrincipal);
	  			} catch (IOException e) {
	  				e.printStackTrace();
	  			}
	  		
	  		}
	    
	    
	    
		try {
			connection = ConnectionFactory.createConnection(configuration);
			connection.getAdmin().getNamespaceDescriptor("default");
		} catch (IOException e) {
			e.printStackTrace();
			throw new IOException("获取HBASE数据库连接异常："+e.getMessage());
		}
	//	logger.info("HBASE，连接成功.....");
    }
	public Connection getHbaseConnection() throws IOException {
		
		if(connection==null) {
			throw new IOException("获取HBASE数据库连接方式异常");
			
		}else {
			return connection;
		}
		
		
	}

	@Override
	public <T> T unwrap(Class<T> iface) throws SQLException {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public boolean isWrapperFor(Class<?> iface) throws SQLException {
		// TODO Auto-generated method stub
		return false;
	}

	@Override
	public Statement createStatement() throws SQLException {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public PreparedStatement prepareStatement(String sql) throws SQLException {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public CallableStatement prepareCall(String sql) throws SQLException {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public String nativeSQL(String sql) throws SQLException {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public void setAutoCommit(boolean autoCommit) throws SQLException {
		// TODO Auto-generated method stub

	}

	@Override
	public boolean getAutoCommit() throws SQLException {
		// TODO Auto-generated method stub
		return false;
	}

	@Override
	public void commit() throws SQLException {
		// TODO Auto-generated method stub

	}

	@Override
	public void rollback() throws SQLException {
		// TODO Auto-generated method stub

	}

	@Override
	public void close(){
		// TODO Auto-generated method stub
		if (connection != null) {
			try {
				connection.close();
			} catch (IOException e) {
				e.printStackTrace();
			}
		}

	}

	@Override
	public boolean isClosed() throws SQLException {
		// TODO Auto-generated method stub
		return false;
	}

	@Override
	public DatabaseMetaData getMetaData() throws SQLException {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public void setReadOnly(boolean readOnly) throws SQLException {
		// TODO Auto-generated method stub

	}

	@Override
	public boolean isReadOnly() throws SQLException {
		// TODO Auto-generated method stub
		return false;
	}

	@Override
	public void setCatalog(String catalog) throws SQLException {
		// TODO Auto-generated method stub

	}

	@Override
	public String getCatalog() throws SQLException {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public void setTransactionIsolation(int level) throws SQLException {
		// TODO Auto-generated method stub

	}

	@Override
	public int getTransactionIsolation() throws SQLException {
		// TODO Auto-generated method stub
		return 0;
	}

	@Override
	public SQLWarning getWarnings() throws SQLException {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public void clearWarnings() throws SQLException {
		// TODO Auto-generated method stub

	}

	@Override
	public Statement createStatement(int resultSetType, int resultSetConcurrency) throws SQLException {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public PreparedStatement prepareStatement(String sql, int resultSetType, int resultSetConcurrency)
			throws SQLException {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public CallableStatement prepareCall(String sql, int resultSetType, int resultSetConcurrency) throws SQLException {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Map<String, Class<?>> getTypeMap() throws SQLException {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public void setTypeMap(Map<String, Class<?>> map) throws SQLException {
		// TODO Auto-generated method stub

	}

	@Override
	public void setHoldability(int holdability) throws SQLException {
		// TODO Auto-generated method stub

	}

	@Override
	public int getHoldability() throws SQLException {
		// TODO Auto-generated method stub
		return 0;
	}

	@Override
	public Savepoint setSavepoint() throws SQLException {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Savepoint setSavepoint(String name) throws SQLException {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public void rollback(Savepoint savepoint) throws SQLException {
		// TODO Auto-generated method stub

	}

	@Override
	public void releaseSavepoint(Savepoint savepoint) throws SQLException {
		// TODO Auto-generated method stub

	}

	@Override
	public Statement createStatement(int resultSetType, int resultSetConcurrency, int resultSetHoldability)
			throws SQLException {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public PreparedStatement prepareStatement(String sql, int resultSetType, int resultSetConcurrency,
			int resultSetHoldability) throws SQLException {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public CallableStatement prepareCall(String sql, int resultSetType, int resultSetConcurrency,
			int resultSetHoldability) throws SQLException {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public PreparedStatement prepareStatement(String sql, int autoGeneratedKeys) throws SQLException {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public PreparedStatement prepareStatement(String sql, int[] columnIndexes) throws SQLException {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public PreparedStatement prepareStatement(String sql, String[] columnNames) throws SQLException {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Clob createClob() throws SQLException {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Blob createBlob() throws SQLException {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public NClob createNClob() throws SQLException {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public SQLXML createSQLXML() throws SQLException {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public boolean isValid(int timeout) throws SQLException {
		// TODO Auto-generated method stub
		return false;
	}

	@Override
	public void setClientInfo(String name, String value) throws SQLClientInfoException {
		// TODO Auto-generated method stub

	}

	@Override
	public void setClientInfo(Properties properties) throws SQLClientInfoException {
		// TODO Auto-generated method stub

	}

	@Override
	public String getClientInfo(String name) throws SQLException {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Properties getClientInfo() throws SQLException {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Array createArrayOf(String typeName, Object[] elements) throws SQLException {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Struct createStruct(String typeName, Object[] attributes) throws SQLException {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public void setSchema(String schema) throws SQLException {
		// TODO Auto-generated method stub

	}

	@Override
	public String getSchema() throws SQLException {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public void abort(Executor executor) throws SQLException {
		// TODO Auto-generated method stub

	}

	@Override
	public void setNetworkTimeout(Executor executor, int milliseconds) throws SQLException {
		// TODO Auto-generated method stub

	}

	@Override
	public int getNetworkTimeout() throws SQLException {
		// TODO Auto-generated method stub
		return 0;
	}

}
