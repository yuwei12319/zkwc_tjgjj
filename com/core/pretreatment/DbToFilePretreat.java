package com.core.pretreatment;

import java.sql.Connection;

import org.comet4j.core.CometContext;
import org.comet4j.core.CometEngine;


public abstract class DbToFilePretreat  extends Thread {
	
	// 监听 chaanel 用于页面刷新
	private static final String ASYN_REFRESH_CHANNEL = "asynRefreshListener";

	//获取一次线程解决的行数
	public abstract int getThreadRowNum();
	
	 //获得连接
	public abstract Connection getDbConnection(String sourceTargetId);
	/***
	 * 注册监听器用于页面异步刷新
	 */
	public void asynRefreshPage(){
		CometEngine engine = CometContext.getInstance().getEngine();
		engine.sendToAll(ASYN_REFRESH_CHANNEL, true);
	}
	
	


}
