package com.core.mask;

import java.sql.Connection;
import java.util.LinkedList;


public abstract class DbToDbTable extends Thread{
	
	//获取一个线程解决的行数
	public abstract int getThreadRowNum();
	
	//获得任务共计使用的线程数总和
	@SuppressWarnings("unchecked")
	public abstract LinkedList prepareThread(String source_Owner);

    //获得连接
	public abstract Connection getDbConnection(String sourceTargetId);
	



}
