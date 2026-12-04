package com.core.checkout;

import java.sql.Connection;
import java.util.Date;
import java.util.LinkedList;
import java.util.List;

import org.apache.log4j.Logger;
import org.comet4j.core.CometContext;
import org.comet4j.core.CometEngine;

import com.core.pool.ThreadPool;
import com.zhhr.dao.CheckoutNotMaskingContentMapper;
import com.zhhr.dao.CheckoutTableMapper;
import com.zhhr.dao.CheckoutTableMaskingColMapper;
import com.zhhr.dao.CheckoutTaskMapper;
import com.zhhr.entity.CheckoutTable;
import com.zhhr.entity.CheckoutTask;
import com.zhhr.util.SpringUtil;

public abstract class CheckOutTask extends Thread{
	
	public Logger logger = Logger.getLogger(CheckOutTask.class);
	
	//获取一个线程解决的行数
	public abstract int getThreadRowNum();
	
	//获得任务共计使用的线程数总和
	@SuppressWarnings("unchecked")
	public abstract LinkedList prepareThread(String source_Owner);

    //获得连接
	public abstract Connection getDbConnection(String sourceTargetId);
	//监听 chaanel 用于页面刷新
	private static final String ASYN_REFRESH_CHANNEL = "asynRefreshListener";

	
	/**
	 * 获取表任务
	 * @param taskId
	 * @return
	 */
	public List<CheckoutTable> getCheckoutTableByTaskId(String taskId){
		
		CheckoutTableMapper ttm = (CheckoutTableMapper)SpringUtil.getBean("checkoutTableMapper");
		List<CheckoutTable> list = ttm.selectCheckoutTableListByTaskId(taskId);
		return list;
		
	}
	
	
	/**
	 * 主任务开始
	 * 主校验任务状态设置成执行中,结束时间置空,开始时间设置成当前时间
	 * @param taskId,status
	 * @return boolean
	 */
	public static boolean startUpdateTask(String checkoutTaskId) {
		CheckoutTaskMapper tm = (CheckoutTaskMapper) SpringUtil.getBean("checkoutTaskMapper");
		CheckoutTask checkoutTask = new CheckoutTask();
		
		checkoutTask.setCheckoutTaskId(checkoutTaskId);
		checkoutTask.setStatus(1);//状态:0初始化;1执行中;2成功;3失败
		checkoutTask.setStartDate(new Date());
		
		tm.updateByPrimaryKeySelective(checkoutTask);
		return true;
	}
	
	/**
	 * 主任务结束
	 * 主校验任务状态设置成执行中,结束时间置空,开始时间设置成当前时间
	 * @param taskId,status
	 * @return boolean
	 */
	public static boolean endUpdateTask(String checkoutTaskId) {
		CheckoutTaskMapper tm = (CheckoutTaskMapper) SpringUtil.getBean("checkoutTaskMapper");
		CheckoutTask checkoutTask = new CheckoutTask();
		
		checkoutTask.setCheckoutTaskId(checkoutTaskId);
		checkoutTask.setStatus(2);//状态:0初始化;1执行中;2完成
		checkoutTask.setEndDate(new Date());
		
		tm.updateByPrimaryKeySelective(checkoutTask);
		return true;
	}
	
	/**
	 * 检查任务状态
	 * @param pool
	 * @param isTaskRun
	 * @param task
	 * @param isTableTaskRun
	 * @param tableTask
	 */
	@SuppressWarnings("static-access")
	public void checkTaskState(ThreadPool pool,boolean isTaskRun,CheckoutTask task,boolean isTableTaskRun,CheckoutTable tableTask){
		//TODO 检查任务状态(任务结束后修改状态)
		
		while (true) {
			logger.debug("检查任务状态");
			logger.debug("任务缓冲队列:" + pool.taskQueue.size());
			if ((pool.taskQueue.isEmpty() && pool.pausableThreadPool.getQueue().isEmpty()) || pool.IS_POOL_STOP) {
				pool.pausableThreadPool.shutdown();
				if (pool.pausableThreadPool.isTerminated()) {
					logger.info("<" + task.getCheckoutTaskName()+ ">任务完成!");
					logger.info("共计执行线程="+pool.pausableThreadPool.getCompletedTaskCount());
					if (isTaskRun) {
						CheckOutManager.taskMap.remove(task.getCheckoutTaskId());
						this.endUpdateTask(task.getCheckoutTaskId());
					} else if(isTableTaskRun) {
						
					}
					//注册监听器
					CometEngine engine = CometContext.getInstance().getEngine();
					engine.sendToAll(ASYN_REFRESH_CHANNEL, true);
					break;
				}
			}
			try {
				Thread.sleep(1000);
			} catch (InterruptedException e) {
				e.printStackTrace();
			}
		}
	}
	/**
	 * 检查线程池完成状态
	 * @param pool
	 * @param isTaskRun
	 * @param task
	 * @param isTableTaskRun
	 * @param tableTask
	 */
	public void checkPoolState(ThreadPool pool){
		while (true) {
			logger.debug("任务缓冲队列:" + pool.taskQueue.size());
			if ((pool.taskQueue.isEmpty() && pool.pausableThreadPool.getQueue().isEmpty()) || pool.IS_POOL_STOP) {
				pool.pausableThreadPool.shutdown();
				if (pool.pausableThreadPool.isTerminated()) {
					break;
				}
			}
			try {
				Thread.sleep(500);
			} catch (InterruptedException e) {
				e.printStackTrace();
			}
		}
	}

	/**
	 * 更新开始和结束时间
	 * @param checkoutTaskId
	 */
	public void updateNullDate(String checkoutTaskId) {
		CheckoutTaskMapper tm = (CheckoutTaskMapper) SpringUtil.getBean("checkoutTaskMapper");
		tm.updateNullEndDate(checkoutTaskId);
	}

	/**
	 * 清空开始和结束时间,初始化状态
	 * @param checkoutTaskId
	 */
	public void updateTableNullDate(String checkoutTaskId) {
		CheckoutTableMapper ctm = (CheckoutTableMapper)SpringUtil.getBean("checkoutTableMapper");
		ctm.updateTableNullDate(checkoutTaskId);
	}

	/**
	 * 清除上次执行的记录
	 * @param table
	 */
	public void delRecord(CheckoutTable table) {
		CheckoutTableMaskingColMapper ctmcm = (CheckoutTableMaskingColMapper)SpringUtil.getBean("checkoutTableMaskingColMapper");
		ctmcm.updateLastRecord(table.getCheckoutTableId());
		CheckoutNotMaskingContentMapper cnmcm = (CheckoutNotMaskingContentMapper)SpringUtil.getBean("checkoutNotMaskingContentMapper");
		cnmcm.deleteByTableId(table.getCheckoutTableId());
	}
}
