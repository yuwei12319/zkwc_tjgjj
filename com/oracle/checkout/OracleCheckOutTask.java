package com.oracle.checkout;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Date;
import java.util.LinkedList;
import java.util.List;

import org.apache.log4j.Logger;

import com.core.checkout.CheckOutTask;
import com.core.pool.ThreadPool;
import com.core.utils.ContantsUtils;
import com.core.utils.DBUtils;
import com.oracle.utils.OracleBroker;
import com.zhhr.dao.CheckoutTableMapper;
import com.zhhr.entity.CheckoutTable;
import com.zhhr.entity.CheckoutTask;
import com.zhhr.entity.Users;
import com.zhhr.util.SpringUtil;

public class OracleCheckOutTask extends CheckOutTask {

	Logger logger = Logger.getLogger(OracleCheckOutTask.class);

	CheckoutTask task = null;
	CheckoutTable tableTask = null;
	ThreadPool pool = null;
	Users users = null;

	boolean isTaskRun = false; // 任务线程池
	boolean isTableTaskRun = false; // 表任务线程池
	String realPath = null;

	boolean startFlag = false;// 启动任务的开关,重启为执行所有任务,启动是执行除了成功之外的

	public OracleCheckOutTask(ThreadPool pool, CheckoutTask task, Users users,
			String realPath, Boolean flag) {
		this.pool = pool;
		this.task = task;
		this.users = users;
		this.isTaskRun = true;
		this.realPath = realPath;
		this.startFlag = flag;
	}

	public OracleCheckOutTask(ThreadPool pool, CheckoutTask task,
			CheckoutTable tableTask, Users users, String realPath) {
		this.pool = pool;
		this.task = task;
		this.tableTask = tableTask;
		this.users = users;
		this.isTableTaskRun = true;
		this.realPath = realPath;

	}

	public int getThreadRowNum() {
		int threadRowNum = 500000;
		return threadRowNum;
	}

	@Override
	public Connection getDbConnection(String sourceTargetId) {
		OracleBroker ob = new OracleBroker();
		Connection conn = ob.getOracleConnById(sourceTargetId);

		if (null == conn) {
			logger.error("获取数据库连接为空!!!");
		}

		return conn;
	}

	@SuppressWarnings("unchecked")
	public LinkedList prepareThread(String source_Owner) {
		return null;
	}

	public void run() {

		logger.info("任务[" + this.task.getCheckoutTaskName() + "]开始启动!");

		// 1.初始化资源
		Connection sourceConn = null;
		Connection targetConn = null;
		try {
			sourceConn = getDbConnection(this.task.getSourceId());
			logger.info("任务[" + this.task.getCheckoutTaskName() + "]获取源库链接完成!");

			targetConn = getDbConnection(this.task.getTargetId());
			logger.info("任务[" + this.task.getCheckoutTaskName() + "]获取目标库链接完成!");

			// 2.得到校验的表
			List<CheckoutTable> list = null;
			logger.info("执行主任务[" + this.task.getCheckoutTaskName()+ "]开始获取子任务们!");

			list = super.getCheckoutTableByTaskId(this.task.getCheckoutTaskId());
			logger.info("任务[" + this.task.getCheckoutTaskName()+ "]获取子任务们完成,设置任务状态及开始结束时间!");

			//主任务清空开始和结束时间
			super.updateNullDate(this.task.getCheckoutTaskId());
			//表任务清空开始和结束时间,状态进行初始化
			super.updateTableNullDate(this.task.getCheckoutTaskId());
			// 3.设置主任务的状态为执行中,及开始时间置值
			super.startUpdateTask(this.task.getCheckoutTaskId());// 1=执行中

			logger.info("<" + this.task.getCheckoutTaskName() + "> 开始执行");
			String tableName ="";
			// 校验
			for (CheckoutTable table : list) {
				//用户名+表名
				tableName = "\""+table.getSourceOwner()+"\".\""+table.getTableName()+"\"";
				//查询原表数据量是否为空
				boolean flag = this.isNull(sourceConn, tableName);
				if(!flag){//源数据量为空
					//判断目标表数据量是否为空
					String targetTableName = "\""+table.getTargetOwner()+"\".\""+table.getTableName()+"\"";
					boolean tar_flag = this.isNull(targetConn, targetTableName);
					CheckoutTable table_end = new CheckoutTable();
					if(tar_flag){//目标数据量不为空,查询目标数据量
						table_end.setStartDate(new Date());
						table_end.setCheckoutTableId(table.getCheckoutTableId());
						table_end.setStatus(2);//不正常
						table_end.setSourceCount(0l);
						table_end.setTargetCount(this.getCount(targetConn,targetTableName));
						table_end.setEndDate(new Date());
						table_end.setRetmessage("源表数据量与目标表数据量不一致!");
					}else{//目标数据量为空
						table_end.setStartDate(new Date());
						table_end.setCheckoutTableId(table.getCheckoutTableId());
						table_end.setStatus(1);//正常
						table_end.setSourceCount(0l);
						table_end.setTargetCount(0l);
						table_end.setEndDate(new Date());
					}
					//更新表任务
					CheckoutTableMapper ctm = (CheckoutTableMapper)SpringUtil.getBean("checkoutTableMapper");
					ctm.updateByPrimaryKeySelective(table_end);
					continue;
				}
				
				//清空上次执行的记录
				super.delRecord(table);
				
				this.run_table_task(table);
			}

			// 4.检查线程池状态(及任务结束修改状态)
			logger.info("任务[" + this.task.getCheckoutTaskName()
							+ "]检查线程池开始...");
			super.checkTaskState(this.pool, isTaskRun, this.task,
					isTableTaskRun, this.tableTask);
			logger.info("任务[" + this.task.getCheckoutTaskName() + "]检查线程池结束!");
		} catch (Exception e1) {
			e1.printStackTrace();
		} finally {
			// 5.回收资源
			try {
				if (null != sourceConn && !sourceConn.isClosed()) {
					sourceConn.close();
					sourceConn = null;
				}
				
				if (null != targetConn && !targetConn.isClosed()) {
					targetConn.close();
					targetConn = null;
				}
			} catch (SQLException e) {
				logger.error(this.task.getCheckoutTaskName() + "任务完成!关闭资源异常::"
						+ e.getMessage());
				e.printStackTrace();
			}
			this.pool.destroyPool();
		}
	}

	/**
	 * 执行表任务
	 * 
	 * @param tableTask
	 */
	public void run_table_task(CheckoutTable tableTask) {
		logger.info("任务[" + this.task.getCheckoutTaskName() + "]"
				+ tableTask.getSourceOwner() + "." + tableTask.getTableName()
				+ "执行表任务..");

		OracleCheckOutThread thread = new OracleCheckOutThread(pool, task,tableTask);

		while (true) {
			if (this.pool.IS_POOL_STOP) {
				logger.info("任务终止，添加线程终止...");
				break;
			}
			try {
				Thread.sleep(1000);
			} catch (InterruptedException e) {
				e.printStackTrace();
			}
			if (this.pool.taskQueue.size() <= ContantsUtils.QUEUE_SIZE) {
				this.pool.addExecuteTask(thread);
				logger.info("ORACLE:" + tableTask.getSourceOwner() + "."
						+ tableTask.getTableName() + "数据校验线程加入线程池..");
				break;
			}

		}
	}

	/**
	 * 判断源表是否为空 空则返回false 非空则返回 true
	 * 
	 * @param conn
	 * @param tableName
	 * @return
	 */
	public boolean isNull(Connection conn, String tableName) throws Exception{
		String isNullTableSql = "select count(*) from " + tableName
				+ " where rownum=1";
		logger.info( tableName + "判断源表是否为空SQL==:" + isNullTableSql);
		try {
			long count = DBUtils.queryCount(isNullTableSql, conn);
			if (count >= 1) {
				return true;
			}
		} catch (Exception e) {
			e.printStackTrace();
			logger.error("retCode=9064;retMessage="+tableName+"判断表是否为空异常:"+e.getMessage());
			throw new Exception(e);
		}
		return false;
	}

	/**
	 * 获取目标表数据量
	 * @param targetConn
	 * @param targetTableName
	 * @return
	 */
	private Long getCount(Connection targetConn, String targetTableName) {

		String sql = "select count(1) from " + targetTableName;
		logger.info( targetTableName + "获取目标表数据量sql==:" + sql);
		
		try {
			long count = DBUtils.queryCount(sql, targetConn);
			return count;
		} catch (Exception e) {
			e.printStackTrace();
			logger.error("retCode=9064;retMessage=" + targetTableName + "数据量为空:"
					+ e.getMessage());
			return -1l;
		}
	}

}