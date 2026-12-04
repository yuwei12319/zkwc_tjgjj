package com.db2dpf.utils;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.apache.log4j.Logger;

import com.core.utils.ConnectionBroker;
import com.core.utils.DBUtils;
import com.zhhr.dao.SourceTargetDefMapper;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.util.SpringUtil;

public class Db2Broker {
	
	private static Logger logger = Logger.getLogger(Db2Broker.class);  
	
	   //通过源与目标id获取连接
	   public Connection getDb2ConnById(String sourceTargetId){
		   
		   ConnectionBroker connectionBroker = new ConnectionBroker();
		   
		   try {
			   return  connectionBroker.makeConnection(sourceTargetId,null);
			} catch (Exception e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
				logger.error("db2数据库连接获取异常::"+e.getMessage());
			}
			return null;
		   
			/*	SourceTargetDefMapper stdm = (SourceTargetDefMapper)SpringUtil.getBean("sourceTargetDefMapper");
				SourceTargetDef std = stdm.selectByPrimaryKey(sourceTargetId);
				
				Connection conn = null;

				String ip = std.getIpAddress();
				int port = std.getPortNumber();
				String dataBaseName = std.getDatabaseName();
				String user = std.getDatabaseUser();
				String pass = std.getDatabasePassword();

				try {  
					 String url = "jdbc:db2://"+ip+":"+port+"/"+dataBaseName;

			         Class.forName("com.ibm.db2.jcc.DB2Driver");//指定连接类型  
			         conn = DriverManager.getConnection(url, user, pass);//获取连接  

				}catch(SQLException e){
					 e.printStackTrace();
				} catch (ClassNotFoundException e) {
					 e.printStackTrace();
				}
				return conn;*/
	   }
	   
	   
	
	   
	   

}
