package com.cirrodata.utils;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

import org.apache.log4j.Logger;

import com.core.utils.ConnectionBroker;
import com.core.utils.StringEncrypter;
import com.core.utils.StringEncrypter.EncryptionException;
import com.zhhr.dao.SourceTargetDefMapper;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.util.SpringUtil;

public class CirroDataBroker {
	
	private Logger logger = Logger.getLogger(CirroDataBroker.class);
	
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
		 String jdbcURL = "jdbc:xcloud:@"+ip+":"+port+"/"+dataBaseName;
		 Class.forName("com.bonc.xcloud.jdbc.XCloudDriver");

		 String url = std.getUrl();
		 if(null!=url && !"".equals(url.trim())){
			 logger.info("jdbcURL1=:"+jdbcURL);
			 jdbcURL=url;
		 }
		logger.info("jdbcURL2=:"+jdbcURL);
		 Connection con = DriverManager.getConnection(jdbcURL, user, pass);
		 logger.info(sourceTargetId+jdbcURL+":连接行云数据库成功!");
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
		String jdbcURL = "jdbc:xcloud:@"+ip+":"+port+"/"+instanceName;
		Connection conn = null;
		try {
			Class.forName("com.bonc.xcloud.jdbc.XCloudDriver");  
			conn = DriverManager.getConnection(jdbcURL,userName,passWord);
			logger.info("测试连接行云数据库成功!");
			return conn;
		} catch (ClassNotFoundException e) {
			logger.error("没有找到行云数据库驱动类");  
            e.printStackTrace(); 
		}catch (SQLException e) {
			logger.error("连接行云数据库的信息出错："+e.getMessage());  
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
		String jdbcURL = "jdbc:xcloud:@"+ip+":"+port+"/"+instanceName;
		Connection conn = null;
		Class.forName("com.bonc.xcloud.jdbc.XCloudDriver");  
		conn = DriverManager.getConnection(jdbcURL,userName,passWord);
		logger.info("测试连接行云数据库成功!");
		return conn;
	
	}
	
	 //通过源与目标id获取连接
	   public Connection getCirroDataConnById(String sourceTargetId){
		   
		   ConnectionBroker connectionBroker = new ConnectionBroker();
		   
		   try {
			   return  connectionBroker.makeConnection(sourceTargetId,null);
			} catch (Exception e) {
				e.printStackTrace();
				logger.error("cirroData数据库连接获取异常::"+e.getMessage());
			}
			return null;
	   }
}
