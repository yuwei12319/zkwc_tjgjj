package com.core.mask;

import java.sql.Connection;


public abstract class DbToFileTable  extends Thread {
	
	//获取一次线程解决的行数
	public abstract int getThreadRowNum();
	
	 //获得连接
	public abstract Connection getDbConnection(String sourceTargetId);
	


}
