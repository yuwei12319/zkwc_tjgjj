package com.hive.utils;

import java.io.IOException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

import org.apache.hadoop.conf.Configuration;
import org.apache.hadoop.security.UserGroupInformation;
import org.apache.log4j.Logger;

import com.core.utils.StringEncrypter;
import com.core.utils.StringEncrypter.EncryptionException;
import com.zhhr.dao.SourceTargetDefMapper;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.SpringUtil;

public class HiveBroker {
	
	private Logger logger = Logger.getLogger(HiveBroker.class);
	
	/**
	 * 根据sourceTargetId得到hive数据源连接
	 * @param sourceTargetId
	 * @return
	 * @throws EncryptionException
	 * @throws ClassNotFoundException
	 * @throws SQLException
	 */
/*	public Connection getConnectionBySourceTargetId(String sourceTargetId) throws EncryptionException, ClassNotFoundException, SQLException{
		SourceTargetDefMapper stdm = (SourceTargetDefMapper)SpringUtil.getBean("sourceTargetDefMapper");
		SourceTargetDef std = stdm.selectByPrimaryKey(sourceTargetId);
		
		StringEncrypter stringEncrypter = new StringEncrypter("DESede");
		 String ip = std.getIpAddress();
		 int port = std.getPortNumber();
		 String dataBaseName = std.getDatabaseName();
		 String user = std.getDatabaseUser();
		 String pass = std.getDatabasePassword();
		 pass = stringEncrypter.decrypt(pass);
		 String jdbcURL = "jdbc:hive2://"+ ip + ":" + port +"/"+dataBaseName;
		 Class.forName("org.apache.hive.jdbc.HiveDriver");
		 long start = System.currentTimeMillis();
		 Connection con = DriverManager.getConnection(jdbcURL, user, pass);
		 long end = System.currentTimeMillis();
		 logger.info("hive连接耗时:"+((end-start)/1000.0)+"s");
		 return con;
	}*/
	public Connection getConnectionBySourceTargetId(String sourceTargetId) throws EncryptionException, ClassNotFoundException, SQLException {
		SourceTargetDefMapper stdm = (SourceTargetDefMapper)SpringUtil.getBean("sourceTargetDefMapper");
		SourceTargetDef std = stdm.selectByPrimaryKey(sourceTargetId);
		
		 StringEncrypter stringEncrypter = new StringEncrypter("DESede");
		 String ip = std.getIpAddress();
		 int port = std.getPortNumber();
		 String dataBaseName = std.getDatabaseName();
		 String user = std.getDatabaseUser();
		 String pass = std.getDatabasePassword();
		 pass = stringEncrypter.decrypt(pass);
		 String jdbcURL = "jdbc:hive2://"+ ip + ":" + port +"/"+dataBaseName;
		 if("SOURCE".equals(std.getBusinessType())) {
			
			 //源
			 if("Y".equalsIgnoreCase(ParamUtil.getParamValue("HIVE_SOURCE_KERBEROS"))){
				    String krb5File = ParamUtil.getParamValue("HIVE_SOURCE_KERBEROS_KRB5_PATH");
				    /** kerberos principal*/
			        String kerUser =ParamUtil.getParamValue("HIVE_SOURCE_KERBEROS_LOGINUSER");
			        /** 对应kerberos principal的keytab文件,从服务器获取放置本地*/
			        String keyPath =ParamUtil.getParamValue("HIVE_SOURCE_KERBEROS_KEYTAB_PATH");
		
					System.setProperty("java.security.krb5.conf",krb5File);
					 //jdbcURL = ""jdbc:hive2://oc-etl-data-new-120:10000/;principal=hive/oc-etl-data-new-120@ynmobile.com"
					// jdbcURL = "jdbc:hive2://"+ ip + ":" + port +"/"+dataBaseName+";principal="+ParamUtil.getParamValue("HIVE_JDBC_PRINCIPAL");
				     jdbcURL = "jdbc:hive2://"+ ip + ":" + port +"/"+dataBaseName+";principal="+user;
					 // logger.info("链接信息:"+jdbcURL);
					 Configuration conf = new Configuration();
					 conf.set("hadoop.security.authentication", "kerberos");
					 UserGroupInformation.setConfiguration(conf);
					try {
						UserGroupInformation.loginUserFromKeytab(kerUser, keyPath);
					} catch (IOException e) {
						e.printStackTrace();
					}
				 }
		 }else {
			 //目标
			 if("Y".equalsIgnoreCase(ParamUtil.getParamValue("HIVE_TARGET_KERBEROS"))){
				    String krb5File = ParamUtil.getParamValue("HIVE_TARGET_KERBEROS_KRB5_PATH");
				    /** kerberos principal*/
			        String kerUser =ParamUtil.getParamValue("HIVE_TARGET_KERBEROS_LOGINUSER");
			        /** 对应kerberos principal的keytab文件,从服务器获取放置本地*/
			        String keyPath =ParamUtil.getParamValue("HIVE_TARGET_KERBEROS_KEYTAB_PATH");
		
					System.setProperty("java.security.krb5.conf",krb5File);
					 //jdbcURL = ""jdbc:hive2://oc-etl-data-new-120:10000/;principal=hive/oc-etl-data-new-120@ynmobile.com"
					// jdbcURL = "jdbc:hive2://"+ ip + ":" + port +"/"+dataBaseName+";principal="+ParamUtil.getParamValue("HIVE_JDBC_PRINCIPAL");
				     jdbcURL = "jdbc:hive2://"+ ip + ":" + port +"/"+dataBaseName+";principal="+user;
					 // logger.info("链接信息:"+jdbcURL);
					 Configuration conf = new Configuration();
					 conf.set("hadoop.security.authentication", "kerberos");
					 UserGroupInformation.setConfiguration(conf);
					try {
						UserGroupInformation.loginUserFromKeytab(kerUser, keyPath);
					} catch (IOException e) {
						e.printStackTrace();
					}
				 } 
		 }
		
		 Class.forName("org.apache.hive.jdbc.HiveDriver");
		 Connection con =null;
		 Integer HIVE_FAILED_CONN_REP_TIMES = Integer.valueOf( ParamUtil.getParamValue("HIVE_FAILED_CONN_REP_TIMES"));
		 int repeatedTimes=0;
		 while (true) {
			repeatedTimes++;
			try {
				 if("Y".equalsIgnoreCase(ParamUtil.getParamValue("HIVE_SOURCE_KERBEROS"))||
						 "Y".equalsIgnoreCase(ParamUtil.getParamValue("HIVE_TARGET_KERBEROS"))	 
						 ){
					 con = DriverManager.getConnection(jdbcURL);
				 }else{
					 con = DriverManager.getConnection(jdbcURL, user, pass);
				 }
			} catch (SQLException e) {
				con=null;
				logger.warn("Hive JDBC 尝试连接:" + repeatedTimes+ " 次，未获取连接！");
			}
			if (con != null) {
				break;
			}
			if (HIVE_FAILED_CONN_REP_TIMES == repeatedTimes) {
				//logger.error("Hive JDBC 尝试连接:" + repeatedTimes+ " 次！仍未获取连接,连接Hive数据仓库失败");
				throw new SQLException("Hive JDBC 尝试连接:" + repeatedTimes+ " 次！仍未获取连接,连接Hive数据仓库失败");
			}
			try {
				Thread.sleep(3000);
			} catch (InterruptedException e) {
				e.printStackTrace();
			}
			logger.info("Hive JDBC 连接数据仓库失败！ 尝试连接:" + repeatedTimes);
		}
		 return con;
	}
	/**
	 * 测试hive连接
	 * 
	 * @param ip
	 * @param port
	 * @param instanceName
	 * @param userName
	 * @param passWord
	 * @return
	 */
	public Boolean testConnection(String ip,String port,String dataBaseName,String userName,String passWord,String businessType){
		String jdbcURL = "jdbc:hive2://"+ ip + ":" + port +"/"+dataBaseName;
		
		try {
			 if("SOURCE".equals(businessType)) {
					
				 //源
				 if("Y".equalsIgnoreCase(ParamUtil.getParamValue("HIVE_SOURCE_KERBEROS"))){
					    String krb5File = ParamUtil.getParamValue("HIVE_SOURCE_KERBEROS_KRB5_PATH");
					    /** kerberos principal*/
				        String kerUser =ParamUtil.getParamValue("HIVE_SOURCE_KERBEROS_LOGINUSER");
				        /** 对应kerberos principal的keytab文件,从服务器获取放置本地*/
				        String keyPath =ParamUtil.getParamValue("HIVE_SOURCE_KERBEROS_KEYTAB_PATH");
			
						System.setProperty("java.security.krb5.conf",krb5File);
						 //jdbcURL = ""jdbc:hive2://oc-etl-data-new-120:10000/;principal=hive/oc-etl-data-new-120@ynmobile.com"
						// jdbcURL = "jdbc:hive2://"+ ip + ":" + port +"/"+dataBaseName+";principal="+ParamUtil.getParamValue("HIVE_JDBC_PRINCIPAL");
					     jdbcURL = "jdbc:hive2://"+ ip + ":" + port +"/"+dataBaseName+";principal="+userName;
						 // logger.info("链接信息:"+jdbcURL);
						 Configuration conf = new Configuration();
						 conf.set("hadoop.security.authentication", "kerberos");
						 UserGroupInformation.setConfiguration(conf);
						try {
							UserGroupInformation.loginUserFromKeytab(kerUser, keyPath);
						} catch (IOException e) {
							e.printStackTrace();
						}
					 }
			 }else {
				 //目标
				 if("Y".equalsIgnoreCase(ParamUtil.getParamValue("HIVE_TARGET_KERBEROS"))){
					    String krb5File = ParamUtil.getParamValue("HIVE_TARGET_KERBEROS_KRB5_PATH");
					    /** kerberos principal*/
				        String kerUser =ParamUtil.getParamValue("HIVE_TARGET_KERBEROS_LOGINUSER");
				        /** 对应kerberos principal的keytab文件,从服务器获取放置本地*/
				        String keyPath =ParamUtil.getParamValue("HIVE_TARGET_KERBEROS_KEYTAB_PATH");
			
						System.setProperty("java.security.krb5.conf",krb5File);
						 //jdbcURL = ""jdbc:hive2://oc-etl-data-new-120:10000/;principal=hive/oc-etl-data-new-120@ynmobile.com"
						// jdbcURL = "jdbc:hive2://"+ ip + ":" + port +"/"+dataBaseName+";principal="+ParamUtil.getParamValue("HIVE_JDBC_PRINCIPAL");
					     jdbcURL = "jdbc:hive2://"+ ip + ":" + port +"/"+dataBaseName+";principal="+userName;
						 // logger.info("链接信息:"+jdbcURL);
						 Configuration conf = new Configuration();
						 conf.set("hadoop.security.authentication", "kerberos");
						 UserGroupInformation.setConfiguration(conf);
						try {
							UserGroupInformation.loginUserFromKeytab(kerUser, keyPath);
						} catch (IOException e) {
							e.printStackTrace();
						}
					 } 
			 }
			 
				Class.forName("org.apache.hive.jdbc.HiveDriver");
				 if("Y".equalsIgnoreCase(ParamUtil.getParamValue("HIVE_SOURCE_KERBEROS"))||
						 "Y".equalsIgnoreCase(ParamUtil.getParamValue("HIVE_TARGET_KERBEROS"))	 
						 ){
					 DriverManager.getConnection(jdbcURL);
				 }else {
				DriverManager.getConnection(jdbcURL,userName,passWord);
				 }
				logger.info("测试连接hive成功!");
				return true;	
//			if("Y".equalsIgnoreCase(ParamUtil.getParamValue("HIVE_KERBEROS"))){
//				String path = ParamUtil.getParamValue("HIVE_KERBEROS_PATH");
//				System.setProperty("java.security.krb5.conf",path+"krb5.conf");
//				String loginUser = ParamUtil.getParamValue("HIVE_KERBEROS_LOGINUSER");
//				 //jdbcURL = ""jdbc:hive2://oc-etl-data-new-120:10000/;principal=hive/oc-etl-data-new-120@ynmobile.com"
//				 jdbcURL = "jdbc:hive2://"+ ip + ":" + port +"/"+instanceName+";principal="+ParamUtil.getParamValue("HIVE_JDBC_PRINCIPAL");
//				 logger.info("链接信息:"+jdbcURL);
//				 Configuration conf = new Configuration();
//				 conf.set("hadoop.security.authentication", "kerberos");
//				 UserGroupInformation.setConfiguration(conf);
//				UserGroupInformation.loginUserFromKeytab(loginUser, path+ParamUtil.getParamValue("HIVE_KERBEROS_KEYTAB"));
//				Class.forName("org.apache.hive.jdbc.HiveDriver");
//				DriverManager.getConnection(jdbcURL);
//				logger.info("测试连接hive成功!");
//				return true;
//			}else{
//				Class.forName("org.apache.hive.jdbc.HiveDriver");
//				DriverManager.getConnection(jdbcURL,userName,passWord);
//				logger.info("测试连接hive成功!");
//				return true;
//			}
		} catch (ClassNotFoundException e) {
			logger.error("没有找到HIVE驱动类");  
            e.printStackTrace(); 
            return false;
		}catch (SQLException e) {
			logger.error("连接Hive的信息出错："+e.getMessage());  
			e.printStackTrace();
			return false;
		}  catch (Exception e) {
			logger.error("连接Hive的信息出错："+e.getMessage());  
			e.printStackTrace();
			return false;
		}
		
	}
	/**
	 * 得到hive连接
	 * @param ip
	 * @param port
	 * @param instanceName
	 * @param userName
	 * @param passWord
	 * @return
	 */
	public Connection getConnection(String ip,String port,String dataBaseName,String userName,String passWord,String businessType){
		String jdbcURL = "jdbc:hive2://"+ ip + ":" + port +"/"+dataBaseName;
		Connection conn = null;
		try {
//			if("Y".equalsIgnoreCase(ParamUtil.getParamValue("HIVE_KERBEROS"))){
//				String path = ParamUtil.getParamValue("HIVE_KERBEROS_PATH");
//				System.setProperty("java.security.krb5.conf",path+"krb5.conf");
//				String loginUser = ParamUtil.getParamValue("HIVE_KERBEROS_LOGINUSER");
//				 //jdbcURL = ""jdbc:hive2://oc-etl-data-new-120:10000/;principal=hive/oc-etl-data-new-120@ynmobile.com"
//				 jdbcURL = "jdbc:hive2://"+ ip + ":" + port +"/"+instanceName+";principal="+ParamUtil.getParamValue("HIVE_JDBC_PRINCIPAL");
//				 logger.info("链接信息:"+jdbcURL);
//				 Configuration conf = new Configuration();
//				 conf.set("hadoop.security.authentication", "kerberos");
//				 UserGroupInformation.setConfiguration(conf);
//				UserGroupInformation.loginUserFromKeytab(loginUser, path+ParamUtil.getParamValue("HIVE_KERBEROS_KEYTAB"));
//				Class.forName("org.apache.hive.jdbc.HiveDriver");
//				conn = DriverManager.getConnection(jdbcURL);
//				logger.info("测试连接hive成功!");
//				return conn;
//			}else{
			
			 if("SOURCE".equals(businessType)) {
					
				 //源
				 if("Y".equalsIgnoreCase(ParamUtil.getParamValue("HIVE_SOURCE_KERBEROS"))){
					    String krb5File = ParamUtil.getParamValue("HIVE_SOURCE_KERBEROS_KRB5_PATH");
					    /** kerberos principal*/
				        String kerUser =ParamUtil.getParamValue("HIVE_SOURCE_KERBEROS_LOGINUSER");
				        /** 对应kerberos principal的keytab文件,从服务器获取放置本地*/
				        String keyPath =ParamUtil.getParamValue("HIVE_SOURCE_KERBEROS_KEYTAB_PATH");
			
						System.setProperty("java.security.krb5.conf",krb5File);
						 //jdbcURL = ""jdbc:hive2://oc-etl-data-new-120:10000/;principal=hive/oc-etl-data-new-120@ynmobile.com"
						// jdbcURL = "jdbc:hive2://"+ ip + ":" + port +"/"+dataBaseName+";principal="+ParamUtil.getParamValue("HIVE_JDBC_PRINCIPAL");
					     jdbcURL = "jdbc:hive2://"+ ip + ":" + port +"/"+dataBaseName+";principal="+userName;
						 // logger.info("链接信息:"+jdbcURL);
						 Configuration conf = new Configuration();
						 conf.set("hadoop.security.authentication", "kerberos");
						 UserGroupInformation.setConfiguration(conf);
						try {
							UserGroupInformation.loginUserFromKeytab(kerUser, keyPath);
						} catch (IOException e) {
							e.printStackTrace();
						}
					 }
			 }else {
				 //目标
				 if("Y".equalsIgnoreCase(ParamUtil.getParamValue("HIVE_TARGET_KERBEROS"))){
					    String krb5File = ParamUtil.getParamValue("HIVE_TARGET_KERBEROS_KRB5_PATH");
					    /** kerberos principal*/
				        String kerUser =ParamUtil.getParamValue("HIVE_TARGET_KERBEROS_LOGINUSER");
				        /** 对应kerberos principal的keytab文件,从服务器获取放置本地*/
				        String keyPath =ParamUtil.getParamValue("HIVE_TARGET_KERBEROS_KEYTAB_PATH");
			
						System.setProperty("java.security.krb5.conf",krb5File);
						 //jdbcURL = ""jdbc:hive2://oc-etl-data-new-120:10000/;principal=hive/oc-etl-data-new-120@ynmobile.com"
						// jdbcURL = "jdbc:hive2://"+ ip + ":" + port +"/"+dataBaseName+";principal="+ParamUtil.getParamValue("HIVE_JDBC_PRINCIPAL");
					     jdbcURL = "jdbc:hive2://"+ ip + ":" + port +"/"+dataBaseName+";principal="+userName;
						 // logger.info("链接信息:"+jdbcURL);
						 Configuration conf = new Configuration();
						 conf.set("hadoop.security.authentication", "kerberos");
						 UserGroupInformation.setConfiguration(conf);
						try {
							UserGroupInformation.loginUserFromKeytab(kerUser, keyPath);
						} catch (IOException e) {
							e.printStackTrace();
						}
					 } 
			 }
				Class.forName("org.apache.hive.jdbc.HiveDriver");
				 if("Y".equalsIgnoreCase(ParamUtil.getParamValue("HIVE_SOURCE_KERBEROS"))||
						 "Y".equalsIgnoreCase(ParamUtil.getParamValue("HIVE_TARGET_KERBEROS"))	 
						 ){
					 conn = DriverManager.getConnection(jdbcURL);
				 }else{
				conn = DriverManager.getConnection(jdbcURL,userName,passWord);
				 }
				logger.info("测试连接hive成功!");
				return conn;
			//}
		} catch (ClassNotFoundException e) {
			logger.error("没有找到HIVE驱动类");  
            e.printStackTrace(); 
		}catch (SQLException e) {
			logger.error("连接Hive的信息出错："+e.getMessage());  
			e.printStackTrace();
		} catch (Exception e) {
			// TODO Auto-generated catch block
			logger.error("连接Hive的信息出错："+e.getMessage()); 
			e.printStackTrace();
		} 
		return conn;
		
	}
	/**
	 * 得到hive连接(连接不成功的抛异常)
	 * @param ip
	 * @param port
	 * @param instanceName
	 * @param userName
	 * @param passWord
	 * @return
	 * @throws ClassNotFoundException 
	 * @throws SQLException 
	 */
	public Connection getConnection_exception(String ip,String port,String instanceName,String userName,String passWord) throws ClassNotFoundException, SQLException{
		String jdbcURL = "jdbc:hive2://"+ ip + ":" + port +"/"+instanceName;
		Connection conn = null;
		Class.forName("org.apache.hive.jdbc.HiveDriver");
		conn = DriverManager.getConnection(jdbcURL,userName,passWord);
		logger.info("测试连接hive成功!");
		return conn;
	
	}
	
	/**
	 * 关闭hive连接
	 * @param conn
	 */
	public void closeConnection(Connection conn){
		try {
			if(null!=conn){
				if(!conn.isClosed()){
					conn.close();
					//logger.info("关闭(释放)hive连接资源成功!");
				}
			}	
		}
		catch (SQLException e) {
			logger.error("关闭hive连接异常!");
			e.printStackTrace();
		}
	}
	
	
	
	/**
	 * 测试hive连接
	 * 
	 * @param ip
	 * @param port
	 * @param instanceName
	 * @param userName
	 * @param passWord
	 * @return
	 */
	public Boolean test2Connection(String ip,String port,String dataBaseName,
			String userName,String passWord,String businessType) throws Exception{
		String jdbcURL = "jdbc:hive2://"+ ip + ":" + port +"/"+dataBaseName;
		
		try {
			 if("SOURCE".equals(businessType)) {
					
				 //源
				 if("Y".equalsIgnoreCase(ParamUtil.getParamValue("HIVE_SOURCE_KERBEROS"))){
					    String krb5File = ParamUtil.getParamValue("HIVE_SOURCE_KERBEROS_KRB5_PATH");
					    /** kerberos principal*/
				        String kerUser =ParamUtil.getParamValue("HIVE_SOURCE_KERBEROS_LOGINUSER");
				        /** 对应kerberos principal的keytab文件,从服务器获取放置本地*/
				        String keyPath =ParamUtil.getParamValue("HIVE_SOURCE_KERBEROS_KEYTAB_PATH");
			
						System.setProperty("java.security.krb5.conf",krb5File);
						 //jdbcURL = ""jdbc:hive2://oc-etl-data-new-120:10000/;principal=hive/oc-etl-data-new-120@ynmobile.com"
						// jdbcURL = "jdbc:hive2://"+ ip + ":" + port +"/"+dataBaseName+";principal="+ParamUtil.getParamValue("HIVE_JDBC_PRINCIPAL");
					     jdbcURL = "jdbc:hive2://"+ ip + ":" + port +"/"+dataBaseName+";principal="+userName;
						 // logger.info("链接信息:"+jdbcURL);
						 Configuration conf = new Configuration();
						 conf.set("hadoop.security.authentication", "kerberos");
						 UserGroupInformation.setConfiguration(conf);
					//	try {
							UserGroupInformation.loginUserFromKeytab(kerUser, keyPath);
					//	} catch (IOException e) {
					//		e.printStackTrace();
					//	}
					 }
			 }else {
				 //目标
				 if("Y".equalsIgnoreCase(ParamUtil.getParamValue("HIVE_TARGET_KERBEROS"))){
					    String krb5File = ParamUtil.getParamValue("HIVE_TARGET_KERBEROS_KRB5_PATH");
					    /** kerberos principal*/
				        String kerUser =ParamUtil.getParamValue("HIVE_TARGET_KERBEROS_LOGINUSER");
				        /** 对应kerberos principal的keytab文件,从服务器获取放置本地*/
				        String keyPath =ParamUtil.getParamValue("HIVE_TARGET_KERBEROS_KEYTAB_PATH");
			
						System.setProperty("java.security.krb5.conf",krb5File);
						 //jdbcURL = ""jdbc:hive2://oc-etl-data-new-120:10000/;principal=hive/oc-etl-data-new-120@ynmobile.com"
						// jdbcURL = "jdbc:hive2://"+ ip + ":" + port +"/"+dataBaseName+";principal="+ParamUtil.getParamValue("HIVE_JDBC_PRINCIPAL");
					     jdbcURL = "jdbc:hive2://"+ ip + ":" + port +"/"+dataBaseName+";principal="+userName;
						 // logger.info("链接信息:"+jdbcURL);
						 Configuration conf = new Configuration();
						 conf.set("hadoop.security.authentication", "kerberos");
						 UserGroupInformation.setConfiguration(conf);
					//	try {
							UserGroupInformation.loginUserFromKeytab(kerUser, keyPath);
					//	} catch (IOException e) {
					//		e.printStackTrace();
					//	}
					 } 
			 }
			 
				Class.forName("org.apache.hive.jdbc.HiveDriver");
				 if("Y".equalsIgnoreCase(ParamUtil.getParamValue("HIVE_SOURCE_KERBEROS"))||
						 "Y".equalsIgnoreCase(ParamUtil.getParamValue("HIVE_TARGET_KERBEROS"))	 
						 ){
					 DriverManager.getConnection(jdbcURL);
				 }else {
				DriverManager.getConnection(jdbcURL,userName,passWord);
				 }
				logger.info("测试连接hive成功!");
				return true;	
//			if("Y".equalsIgnoreCase(ParamUtil.getParamValue("HIVE_KERBEROS"))){
//				String path = ParamUtil.getParamValue("HIVE_KERBEROS_PATH");
//				System.setProperty("java.security.krb5.conf",path+"krb5.conf");
//				String loginUser = ParamUtil.getParamValue("HIVE_KERBEROS_LOGINUSER");
//				 //jdbcURL = ""jdbc:hive2://oc-etl-data-new-120:10000/;principal=hive/oc-etl-data-new-120@ynmobile.com"
//				 jdbcURL = "jdbc:hive2://"+ ip + ":" + port +"/"+instanceName+";principal="+ParamUtil.getParamValue("HIVE_JDBC_PRINCIPAL");
//				 logger.info("链接信息:"+jdbcURL);
//				 Configuration conf = new Configuration();
//				 conf.set("hadoop.security.authentication", "kerberos");
//				 UserGroupInformation.setConfiguration(conf);
//				UserGroupInformation.loginUserFromKeytab(loginUser, path+ParamUtil.getParamValue("HIVE_KERBEROS_KEYTAB"));
//				Class.forName("org.apache.hive.jdbc.HiveDriver");
//				DriverManager.getConnection(jdbcURL);
//				logger.info("测试连接hive成功!");
//				return true;
//			}else{
//				Class.forName("org.apache.hive.jdbc.HiveDriver");
//				DriverManager.getConnection(jdbcURL,userName,passWord);
//				logger.info("测试连接hive成功!");
//				return true;
//			}
		} catch (ClassNotFoundException e) {
			logger.error("没有找到HIVE驱动类");  
			throw new  ClassNotFoundException("没有找到HIVE驱动类"+e.getMessage());
          //  e.printStackTrace(); 
         //   return false;
		}catch (SQLException e) {
			logger.error("连接Hive的信息出错："+e.getMessage());  
			
			throw new  SQLException("连接Hive的信息出错："+e.getMessage());
			
			//e.printStackTrace();
			//return false;
		}  catch (Exception e) {
			logger.error("连接Hive的信息出错："+e.getMessage());  
			throw new  Exception("连接Hive的信息出错："+e.getMessage());
			//e.printStackTrace();
			//return false;
		}
		
	}
}
