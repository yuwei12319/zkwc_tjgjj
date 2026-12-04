package com.core.pool;

import java.util.Queue;
import java.util.concurrent.Executors;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.RejectedExecutionHandler;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

import org.apache.log4j.Logger;

/**
 * @author zcy
 * 线程池管理
 */

public class ThreadPool {
	
	private Logger logger = Logger.getLogger(ThreadPool.class);
	
	// 线程是否停止变量
	public volatile boolean IS_POOL_STOP = false; 

	// 线程池维护线程的最少数量
	private  int CORE_POOL_SIZE = 0;

	// 线程池维护线程的最大数量	
	@SuppressWarnings("unused")
	private int MAX_POOL_SIZE = 10;

	// 线程池维护线程所允许的空闲时间
	private  int KEEP_ALIVE_TIME = 0;

	// 线程池所使用的缓冲队列大小
	private int WORK_QUEUE_SIZE = 10;

	// 任务调度周期
	private final int TASK_QOS_PERIOD = 100;

	// 任务缓冲队列
	public Queue<Runnable> taskQueue = new LinkedBlockingQueue<Runnable>();
	
	// 优先级队列
//	public PriorityQueue<Runnable> taskPriorityQueue = new PriorityQueue<Runnable>();


	/*
	 * 线程池
	 */
	
	//ThreadPoolExecutor threadPool = null;
	
	

	/*
	 * 可暂停的线程池
	 */
	public PausableThreadPoolExecutor pausableThreadPool = null;
	
	public ThreadPool(int SIZE) {
		   this.CORE_POOL_SIZE = SIZE;
           this.MAX_POOL_SIZE = SIZE;
           pausableThreadPool = new PausableThreadPoolExecutor(
       			CORE_POOL_SIZE, MAX_POOL_SIZE, KEEP_ALIVE_TIME, TimeUnit.SECONDS,
       			new LinkedBlockingQueue<Runnable>(WORK_QUEUE_SIZE), this.handler);
	}
	public ThreadPool(int SIZE,String pool_name) {
		   this.CORE_POOL_SIZE = SIZE;
        this.MAX_POOL_SIZE = SIZE;
        WorkerThreadFactory threadFactory = new WorkerThreadFactory(pool_name);
        pausableThreadPool = new PausableThreadPoolExecutor(
    			CORE_POOL_SIZE, MAX_POOL_SIZE, KEEP_ALIVE_TIME, TimeUnit.SECONDS,
    			new LinkedBlockingQueue<Runnable>(WORK_QUEUE_SIZE),threadFactory,this.handler);
	}
	
	
	/*
	 * 线程池超出界线时将任务加入缓冲队列
	 */
	 RejectedExecutionHandler handler = new RejectedExecutionHandler() {
		public void rejectedExecution(Runnable task, ThreadPoolExecutor executor) {
			boolean b = taskQueue.offer(task);
		}
	};

	/*
	 * 将缓冲队列中的任务重新加载到线程池
	 */
	 Runnable accessBufferThread = new Runnable() {
		public void run() {
			if (hasMoreAcquire()) {
				pausableThreadPool.execute(taskQueue.poll());
			}
		}
	};

	/*
	 * 创建一个调度线程池
	 */
	 ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(1);

	/*
	 * 通过调度线程周期性的执行缓冲队列中任务
	 */
	 ScheduledFuture<?> taskHandler = scheduler.scheduleAtFixedRate(
			accessBufferThread, 0, TASK_QOS_PERIOD, TimeUnit.MILLISECONDS);



	/*
	 * 消息队列检查方法
	 */
	private boolean hasMoreAcquire() {
		return !taskQueue.isEmpty();
	}

	/*
	 * 向线程池中添加任务方法
	 */
	public void addExecuteTask(Runnable task) {
		if (null!=task) {
			pausableThreadPool.execute(task);
			//taskQueue.offer(task);
		}
	}
	//销毁线程池
	public void destroyPool(){
		scheduler.shutdownNow();
		scheduler=null;
		pausableThreadPool.shutdownNow();
		pausableThreadPool = null;
		accessBufferThread = null;
		handler = null;
		
		Runtime.getRuntime().gc();
		logger.info(this.getClass().getName()+":回收资源完成!");
		
	}
	//销毁线程池(带提示信息)
	public void destroyPool(String message){
		scheduler.shutdownNow();
		scheduler=null;
		pausableThreadPool.shutdownNow();
		pausableThreadPool = null;
		accessBufferThread = null;
		handler = null;
		
		Runtime.getRuntime().gc();
		logger.info(message);
		
	}
	public int getMAX_POOL_SIZE() {
		return MAX_POOL_SIZE;
	}

	public void setMAX_POOL_SIZE(int mAXPOOLSIZE) {
		MAX_POOL_SIZE = mAXPOOLSIZE;
	}

}