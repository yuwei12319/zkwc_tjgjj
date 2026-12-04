package com.kingbase.utils;

import java.sql.Connection;

import org.apache.log4j.Logger;

import com.core.utils.ConnectionBroker;

public class KingBaseBroker {
	
	private static Logger logger = Logger.getLogger(KingBaseBroker.class);  
	
   //通过源与目标id获取连接
   public Connection getKingBaseConnById(String sourceTargetId){
	   
	   ConnectionBroker connectionBroker = new ConnectionBroker();
	   
	   try {
		   return  connectionBroker.makeConnection(sourceTargetId,null);
		} catch (Exception e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
			logger.error("oracle数据库连接获取异常::"+e.getMessage());
		}
		return null;
	   
	   
	   
		/*SourceTargetDefMapper stdm = (SourceTargetDefMapper)SpringUtil.getBean("sourceTargetDefMapper");
		SourceTargetDef std = stdm.selectByPrimaryKey(sourceTargetId);
		Connection conn=null;
		 String ip = std.getIpAddress();
		 int port = std.getPortNumber();
		 String dataBaseName = std.getDatabaseName();
		 String user = std.getDatabaseUser();
		 String pass = std.getDatabasePassword();
		 String url = "jdbc:oracle:thin:@"+ip+":"+port+":"+dataBaseName;
		 try {  
	         Class.forName("oracle.jdbc.driver.OracleDriver");//指定连接类型  
	         conn = DriverManager.getConnection(url,user, pass);
		 }catch(SQLException e){
			 new RuntimeException("错误信息数据库不能正常连接,"+e.getMessage());
			 logger.debug("url="+url+";user="+user);
			 e.printStackTrace();
		 } catch (ClassNotFoundException e) {
			 e.printStackTrace();
		}
		return conn;*/
		
	}
   
   
   
   //通过源与目标id获取连接
   public Connection getKingBaseConnById(String sourceTargetId,String test1) throws Exception{
	   
	   ConnectionBroker connectionBroker = new ConnectionBroker();
	   
		   return  connectionBroker.makeConnection(sourceTargetId,null);
   }
     

}
