package com.cirrodata.mask.db2file;

import java.sql.Connection;
import java.sql.SQLException;

import org.apache.log4j.Logger;

import com.core.utils.DBUtils;


public class CirroDataHeartbeatThread  implements Runnable  {
	Logger logger = Logger.getLogger(CirroDataHeartbeatThread.class);
	
	Connection con1;
	
	public CirroDataHeartbeatThread(Connection con){
		this.con1 = con;
	}
	@Override
	public void run() {
		// TODO Auto-generated method stub
		while(true){
			logger.info("发心跳连接！");
			try {
				DBUtils.executeSql("select 1 from dual", con1);
			} catch (SQLException e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
			}
			
			try {
				Thread.sleep(60*1000);
			} catch (InterruptedException e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
			}
		}
	}

}
