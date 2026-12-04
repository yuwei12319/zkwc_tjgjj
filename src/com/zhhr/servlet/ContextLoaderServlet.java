package com.zhhr.servlet;

import java.util.List;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;

import com.zhhr.entity.Task;
import com.zhhr.util.OrgService;
import org.apache.log4j.Logger;

import com.zhhr.quartz.QuartzManager;
import com.zhhr.quartz.QuartzTask;
import com.zhhr.service.SourceTargetDefService;
import com.zhhr.service.TaskService;
import com.zhhr.service.imp.SourceTargetDefServiceImpl;
import com.zhhr.util.DictUtil;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.SpringUtil;
import com.zhhr.vo.TimedTaskBean;

/**
 *类描述：
 *@author: blank
 *@date： 日期：Nov 18, 2016 时间：3:16:11 PM
 *@version 1.0
 */
public class ContextLoaderServlet extends HttpServlet{

	private static final long serialVersionUID = -6791963407696325914L;
	Logger logger=Logger.getLogger(ContextLoaderServlet.class);
	public void init() throws ServletException {

		logger.info("---开始加载系统数据字典---");

		DictUtil.setList();//加载系统字典参数
		/*for (Entry<String, Map<String,String>> entry : DictUtil.dicMap.entrySet()) {
			String	name=entry.getKey();
			Map<String, String> value = entry.getValue();
			for (Entry<String, String> entry2 : value.entrySet()) {
			}
		}*/
		logger.info("---加载系统数据字典完成---");
		/**如需其它可以继续加载*/
		logger.info("---开始加载系统参数---");
		ParamUtil.setParam();
		logger.info("---加载系统参数完成---");

//		logger.info("---开始初始化算法---");
//		RuleUtil.initRules();
//		logger.info("---初始化算法完成---");
//
//		try {//中信启动Socket服务
//			SocketThread st = new SocketThread();
//			st.start();
//			logger.info("---SocketThread 启动成功---");
//		} catch (Exception e) {
//			logger.info("---SocketThread 启动失败---");
//		}
		//数据库链接
//		DictUtil.setConnProperty();
//		logger.info("---加载数据库链接信息完成---");
//		logger.info("");
//		logger.info("");
		logger.info("加载定时任务！start");
		startQuartz();
		logger.info("加载定时任务！end");

		//组织机构
		OrgService.init();
	}


	/**
	 * Close the root web application context.
	 */
	public void destroy() {
		logger.info("销毁上下文：--ContextLoaderServlet-- ");
	}


	public void startQuartz(){
		TaskService taskService=(TaskService) SpringUtil.getBean("taskService");
		SourceTargetDefService sourceTargetDefService= new SourceTargetDefServiceImpl();
		List<TimedTaskBean> taskvos = taskService.getTimedTaskss("871e367a380f492498964d0bbe63e2cb");
		if(null != taskvos && taskvos.size()>=1){
			for(TimedTaskBean taskvo :taskvos){


				Task task = taskService.selectByPrimaryKey(taskvo.getId());
				if(null!=task){
					logger.info("taskvo.getId()==:"+taskvo.getId()+"|"+task.getTaskName());
					try{
						QuartzTask job = new QuartzTask();
						//QuartzManager.addJob(taskvo.getId()+"&"+taskvo.getTaskName(), job, taskvo, taskService, sourceTargetDefService, null, "");
						QuartzManager.addJob(task.getId()+"&"+task.getTaskName(), job, taskvo, taskService, sourceTargetDefService, null, "");
					}catch(Exception e){
						e.printStackTrace();
					}
				}

			}


		}else{
			logger.info("null == taskvos !!!!!");
		}

	}
}
