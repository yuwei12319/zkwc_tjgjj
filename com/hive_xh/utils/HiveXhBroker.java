package com.hive_xh.utils;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

import org.apache.log4j.Logger;

import com.core.utils.StringEncrypter;
import com.core.utils.StringEncrypter.EncryptionException;
import com.zhhr.dao.SourceTargetDefMapper;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.util.SpringUtil;

public class HiveXhBroker {
	
	private Logger logger = Logger.getLogger(HiveXhBroker.class);
	
	/**
	 * 根据sourceTargetId得到hive数据源连接
	 * @param sourceTargetId
	 * @return
	 * @throws EncryptionException
	 * @throws ClassNotFoundException
	 * @throws SQLException
	 */
	public Connection getConnectionBySourceTargetId(String sourceTargetId) throws EncryptionException, ClassNotFoundException, SQLException{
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
		
		 Connection con = DriverManager.getConnection(jdbcURL, user, pass);
		 logger.info(sourceTargetId+":连接星环hive数据库成功!");
		 return con;
	}
	/**
	 * 测试hive连接
	 * @param ip
	 * @param port
	 * @param instanceName
	 * @param userName
	 * @param passWord
	 * @return
	 */
	public Boolean testConnection(String ip,String port,String instanceName,String userName,String passWord){
		String jdbcURL = "jdbc:hive2://"+ ip + ":" + port +"/"+instanceName;
		System.out.println("_ jdbcURL _ :"+jdbcURL);
		try {
			Class.forName("org.apache.hive.jdbc.HiveDriver");
			DriverManager.getConnection(jdbcURL,userName,passWord);
			logger.info("测试连接星环hive成功!");
			return true;
		} catch (ClassNotFoundException e) {
			logger.error("没有找到星环hive驱动类");  
            e.printStackTrace(); 
            return false;
		}catch (SQLException e) {
			logger.error("连接星环hive的信息出错："+e.getMessage());  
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
	public Connection getConnection(String ip,String port,String instanceName,String userName,String passWord){
		String jdbcURL = "jdbc:hive2://"+ ip + ":" + port +"/"+instanceName;
		Connection conn = null;
		try {
			Class.forName("org.apache.hive.jdbc.HiveDriver");
			conn = DriverManager.getConnection(jdbcURL,userName,passWord);
			logger.info("测试连接星环hive成功!");
			return conn;
		} catch (ClassNotFoundException e) {
			logger.error("没有找到星环hive驱动类");  
            e.printStackTrace(); 
		}catch (SQLException e) {
			logger.error("连接星环hive的信息出错："+e.getMessage());  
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
		logger.info("测试连接星环hive成功!");
		return conn;
	
	}
	
	/**
	 * 测试hive连接
	 * @param ip
	 * @param port
	 * @param instanceName
	 * @param userName
	 * @param passWord
	 * @return
	 */
	public Boolean test2Connection(String ip,String port,String instanceName,String userName,String passWord)
	throws Exception{
		String jdbcURL = "jdbc:hive2://"+ ip + ":" + port +"/"+instanceName;
		System.out.println("_ jdbcURL _ :"+jdbcURL);
		try {
			Class.forName("org.apache.hive.jdbc.HiveDriver");
			DriverManager.getConnection(jdbcURL,userName,passWord);
			logger.info("测试连接星环hive成功!");
			return true;
		} catch (ClassNotFoundException e) {
			logger.error("没有找到星环hive驱动类");  
			throw new ClassNotFoundException("没有找到星环hive驱动类"+e.getMessage());
			
		//	e.printStackTrace(); 
         //   return false;
		}catch (SQLException e) {
			logger.error("连接星环hive的信息出错："+e.getMessage());  
			
			throw new ClassNotFoundException("连接星环hive的信息出错："+e.getMessage());
			//e.printStackTrace();
			//return false;
		} 
		
	//	return false;
		
	}
}
