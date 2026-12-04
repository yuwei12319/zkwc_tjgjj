package com.as400.utils;

import java.sql.Connection;

import org.apache.log4j.Logger;

import com.core.utils.ConnectionBroker;

public class As400Broker {
	
	private static Logger logger = Logger.getLogger(As400Broker.class);  
	   //通过源与目标id获取连接
	   public Connection getAs400ConnById(String sourceTargetId){
		   ConnectionBroker connectionBroker = new ConnectionBroker();
		   try {
			   return  connectionBroker.makeConnection(sourceTargetId,null);
			} catch (Exception e) {
				e.printStackTrace();
				logger.error("db2数据库连接获取异常::"+e.getMessage());
			}
			return null;
	   }

}
