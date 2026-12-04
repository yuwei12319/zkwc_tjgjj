package com.zhhr.quartz;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;

import org.apache.log4j.Logger;
import org.quartz.JobDataMap;
import org.quartz.JobDetail;
import org.quartz.JobExecutionContext;
import org.quartz.JobExecutionException;
import org.quartz.StatefulJob;

import com.core.mask.TaskManager;
import com.core.mask.bean.TaskMsg;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.Task;
import com.zhhr.entity.Users;
import com.zhhr.service.SourceTargetDefService;
import com.zhhr.service.TaskService;
import com.zhhr.servlet.ContextLoaderServlet;
import com.zhhr.vo.TimedTaskBean;

/**
 * 定时任务
 * @author sinohuarui
 *
 */
public class QuartzTask implements StatefulJob {
	
	Logger logger=Logger.getLogger(QuartzTask.class);

	@Override
	public void execute(JobExecutionContext context)
			throws JobExecutionException {
		Date startDate = null;
		Date endDate = null;
		Date currentDate = new Date();
		SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
		logger.info("进入定时任务，当前时间："+sdf.format(currentDate)+"!!!");
		// 获取map里面的值
		JobDetail jobDetail = context.getJobDetail();
		JobDataMap dataMap = jobDetail.getJobDataMap();
		TimedTaskBean taskvo = (TimedTaskBean) dataMap.get("task");
		TaskService taskService = (TaskService) dataMap.get("taskService");
		SourceTargetDefService sourceTargetDefService = (SourceTargetDefService) dataMap.get("sourceTargetDefService");
		Users user = (Users) dataMap.get("users");
		String realPath = dataMap.getString("realpath");
		
		Task task = taskService.selectByPrimaryKey(taskvo.getId());
		
		//TimedTaskBean timedTaskBean = taskService.getTimedTaskByTaskId(taskvo.getId());
		
		List<TimedTaskBean> timedTaskBeans = taskService.getTimedTasksByTaskId(taskvo.getId());
		TimedTaskBean timedTaskBean = null;
		if(null !=timedTaskBeans && timedTaskBeans.size()==1){
			 timedTaskBean = timedTaskBeans.get(0);
		}else{
			timedTaskBean = timedTaskBeans.get(0);
		}
		
		
		String start_time = timedTaskBean.getStart_time();
		String end_time = timedTaskBean.getEnd_time();
		
		try {
			startDate = sdf.parse(start_time+" 00:00:00");
			endDate = sdf.parse(end_time+" 23:59:59");
		} catch (ParseException e) {
			startDate = new Date();
			endDate = new Date();
			e.printStackTrace();
		}
		
		
		if(currentDate.getTime() < startDate.getTime() || currentDate.getTime() > endDate.getTime()){
			logger.info("当前执行日期不在任务规定时间之内，退出执行！执行时间：["+start_time+"到"+end_time+"]");
			return;
		}

		SourceTargetDef sourceDef = null;// 源信息

		SourceTargetDef targetDef = null;// 目标信息
		
		if (null == task) {
			logger.error("任务为空！");
			return ;
		}

		sourceDef = sourceTargetDefService.selectByPrimaryKey(task
				.getSourceId());

		targetDef = sourceTargetDefService.selectByPrimaryKey(task
				.getTargetId());

		// TASK_TYPE
		// 任务类型：DB_TO_DB库到库；DB_TO_FILE库到文件；FILE_TO_DB文件到库；FILE_TO_FILE文件到文件；LOCALDB本地库；
		if (null != task) {
			TaskMsg taskMsg = taskService.checkExecuted(task, sourceDef,
					targetDef);
			if (!("0000".equals(taskMsg.getRetCode()))
					&& !("0001".equalsIgnoreCase(taskMsg.getRetCode()))) {
				// 失败状态,返回错误码和错误信息
				logger.error("失败"+task.getTaskName()+taskMsg.getRetMessage());
				return;
			}
			TaskManager taskManager=new TaskManager();
			TaskMsg msg = taskManager.startTask(task, user, sourceDef, targetDef, realPath,true);
			if (msg.isSuccess()) {
				logger.error("成功");
			} else {
				logger.error("失败");
			}
		}
	}

}
