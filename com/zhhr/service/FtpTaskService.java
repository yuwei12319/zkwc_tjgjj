package com.zhhr.service;

import com.core.utils.RetMsg;
import com.github.pagehelper.PageInfo;
import com.zhhr.entity.FtpTask;
import com.zhhr.entity.FtpTimedTask;
import com.zhhr.entity.Task;
import com.zhhr.vo.TimedTaskBean;

import java.text.ParseException;
import java.util.List;
import java.util.Map;

public interface FtpTaskService {

	PageInfo<FtpTask> queryListByPage(Integer page, Integer rows,FtpTask task);

	/**
	 * 定时上传下载分页
	 * @param page
	 * @param rows
	 * @param task
	 * @return
	 */
	PageInfo<FtpTimedTask> queryListByFtpPage(Integer page, Integer rows, FtpTask task);

	int add(FtpTask task);

	/**
	 * 定时上传下载新增
	 * @param task
	 * @return
	 */
	TimedTaskBean addTimed(FtpTimedTask task);

	int delete(String id);

	FtpTask selectByPrimaryKey(String id);


	FtpTimedTask selectFtpByPrimaryKey(String id);

	RetMsg start(FtpTask task);
	RetMsg startTimed(FtpTask task);

	int update(FtpTask task);
	/**
	 * 定时上传下载新增
	 * @param task
	 * @return
	 */
	TimedTaskBean updateTimed(FtpTimedTask task) throws ParseException;
	
	FtpTask selectByName(String name);


	//校验是否状态是否正确
	boolean queryFtpTaskStatus(String taskName,String executeDate);


	//获取新的任务名称 名称_日期
	 Task getNewTask(String taskName,String dateStr);
	public List<Map> getTaskMaps();

}
