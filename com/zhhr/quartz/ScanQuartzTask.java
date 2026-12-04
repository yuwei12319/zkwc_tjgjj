package com.zhhr.quartz;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;

import org.quartz.JobDataMap;
import org.quartz.JobDetail;
import org.quartz.JobExecutionContext;
import org.quartz.JobExecutionException;
import org.quartz.StatefulJob;

import com.core.mask.TaskManager;
import com.core.mask.bean.TaskMsg;
import com.core.scan.ScanTaskManager;
import com.zhhr.entity.ScanTask;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.Task;
import com.zhhr.entity.Users;
import com.zhhr.service.ScanService;
import com.zhhr.service.SourceTargetDefService;
import com.zhhr.vo.ScanTimedVo;
import com.zhhr.vo.TimedTaskBean;

/**
 * 定时扫描任务
 * @author Tzl
 *
 */
public class ScanQuartzTask implements StatefulJob {

	@Override
	public void execute(JobExecutionContext context)
			throws JobExecutionException {
		Date startDate = null;
		Date endDate = null;
		Date currentDate = new Date();
		SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
		System.out.println("进入定时任务，当前时间："+sdf.format(currentDate)+"!!!");
		// 获取map里面的值
		JobDetail jobDetail = context.getJobDetail();
		JobDataMap dataMap = jobDetail.getJobDataMap();
		ScanTimedVo scanTimeVo = (ScanTimedVo) dataMap.get("scanTimedVo");
		ScanService scanService = (ScanService) dataMap.get("scanService");
		SourceTargetDefService sourceTargetDefService = (SourceTargetDefService) dataMap.get("sourceTargetDefService");
		Users user = (Users) dataMap.get("users");
		
		
		String realPath = dataMap.getString("realpath");
		
		ScanTask scanTask = scanService.selectByPrimaryKey(scanTimeVo.getScanTaskId());
		ScanTimedVo stv = scanService.getScanTimedVoByScanTaskId(scanTimeVo.getScanTaskId());
		
		String start_time = stv.getStart_time();
		String end_time = stv.getEnd_time();
		
		try {
			startDate = sdf.parse(start_time+" 00:00:00");
			endDate = sdf.parse(end_time+" 23:59:59");
		} catch (ParseException e) {
			startDate = new Date();
			endDate = new Date();
			e.printStackTrace();
		}
		
		
		if(currentDate.getTime() < startDate.getTime() || currentDate.getTime() > endDate.getTime()){
			System.out.println("当前执行日期不在任务规定时间之内，退出执行！");
			return;
		}

		SourceTargetDef sourceDef = sourceTargetDefService.selectByPrimaryKey(scanTask.getSourceTargetId());
		if (null != scanTask) {
			ScanTaskManager scanTaskManager = new ScanTaskManager();
			TaskMsg msg = scanTaskManager.startTask(scanTask, user, sourceDef,realPath);
			if (msg.isSuccess()) {
				System.out.println("成功");
			} else {
				System.out.println("失败");
			}
		}
	}

}
