package com.oceanbaseoracle.utils;

import java.sql.Connection;
import java.sql.DriverManager;

import org.apache.log4j.Logger;

import com.core.utils.ConnectionBroker;
import com.core.utils.StringEncrypter;
import com.zhhr.dao.SourceTargetDefMapper;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.util.SpringUtil;

public class OBOracleBroker {
	
	private static Logger logger = Logger.getLogger(OBOracleBroker.class);
	
   //通过源与目标id获取连接
   public Connection getOBOracleConnById(String sourceTargetId){
	   
	   ConnectionBroker connectionBroker = new ConnectionBroker();
	   
	   try {
		   return  connectionBroker.makeConnection(sourceTargetId,null);
		} catch (Exception e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
			logger.error("oboracle数据库连接获取异常::"+e.getMessage());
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
   
   
   /**
    *通过服务名连接oracle。
    * @param sourceTargetId
    * @return
    * @throws Exception
    */
	public Connection makeOBOracleServiceNameConnection(String sourceTargetId) throws  Exception {
		Connection conn = null;
		String pass ="";
		StringEncrypter stringEncrypter = new StringEncrypter("DESede");
		SourceTargetDefMapper stdm = (SourceTargetDefMapper)SpringUtil.getBean("sourceTargetDefMapper");
		SourceTargetDef std = stdm.selectByPrimaryKey(sourceTargetId);
		 String ip = std.getIpAddress();
		 int port = std.getPortNumber();
		// String dataBaseName = std.getDatabaseName();
		 String serviceName = std.getMachineName();
		 String user = std.getDatabaseUser();
		 pass = std.getDatabasePassword();
		 pass = stringEncrypter.decrypt(pass);
		 //jdbc:oracle:thin:@//10.116.7.40:1521/bangsun1
		// String url = "jdbc:oracle:thin:@//"+ip+":"+port+"/"+serviceName;
		String url = "jdbc:oceanbase://"+ip+":"+port+"/"+serviceName+"?pool=false";
		 String driName =  "com.oceanbase.jdbc.Driver";
				 logger.debug(url);
		         Class.forName(driName);//指定连接类型  
		         conn = DriverManager.getConnection(url, user, pass);//获取连接  
		         logger.info("获取OBORACLE数据库连接成功！！");
		return conn;
	}
   
   
   //通过源与目标id获取连接
   public Connection getOracleConnById(String sourceTargetId,String test1) throws Exception{
	   
	   ConnectionBroker connectionBroker = new ConnectionBroker();
	   
		   return  connectionBroker.makeConnection(sourceTargetId,null);
   }
     

}
