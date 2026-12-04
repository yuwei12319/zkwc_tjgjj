package com.zhhr.controller_cli;

import org.apache.log4j.Logger;
import org.springframework.context.support.ClassPathXmlApplicationContext;

import com.core.pretreatment.PreTaskManager;
import com.zhhr.dao.TaskMapper;
import com.zhhr.entity.Task;
import com.zhhr.entity.Users;
import com.zhhr.util.SpringUtil;

/**
 * 使用Shell方式 预处理
 * 
 * @author wm 2017-12-22
 */
public class ShellPretreatmentTaskController {

	private static Logger logger = Logger.getLogger(ShellPretreatmentTaskController.class);

	/***
	 * 使用Shell方式 预处理入口方法
	 * 
	 * @param arg
	 */
	public static void main(String[] arg) {

		if (null == arg || arg.length <= 0) {
			logger.error("预处理脱敏任务缺少任务名称参数!");
			return;
		}

		new ClassPathXmlApplicationContext(new String[] { "spring-mybatis.xml" });
		
		ShellUsersController usersController = new ShellUsersController();
		Users user = usersController.login();
		if (null == user) {
			System.out.println("登陆失败请重新登陆!");
			return;
		}
		TaskMapper taskMapper = (TaskMapper) SpringUtil.getBean("taskMapper");
		Task task = taskMapper.selectByTaskName(arg[0].trim());

		if (task == null) {
			logger.error(String.format("任务名称[%s]不存在!", arg[0]));
			return;
		}
		// 启动预处理程序
		PreTaskManager.startPretreatment(task, user);
	}

}
