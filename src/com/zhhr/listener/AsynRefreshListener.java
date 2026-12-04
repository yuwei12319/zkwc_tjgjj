package com.zhhr.listener;


import javax.servlet.ServletContextEvent;
import javax.servlet.ServletContextListener;

import org.comet4j.core.CometContext;

/**
 *  异步刷新监听器
 *  用于执行管理中页面的异步刷新
 * @author wm
 * @since 20150524
 */
public class AsynRefreshListener implements ServletContextListener {

	private static final String ASYN_REFRESH_CHANNEL = "asynRefreshListener";


	public void contextInitialized(ServletContextEvent arg0) {
		CometContext context = CometContext.getInstance();
		context.registChannel(ASYN_REFRESH_CHANNEL);

	}

	@Override
	public void contextDestroyed(ServletContextEvent sce) {

	}

}