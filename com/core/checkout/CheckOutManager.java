package com.core.checkout;

import java.lang.reflect.Constructor;
import java.util.HashMap;
import java.util.Map;

import org.apache.log4j.Logger;

import com.core.mask.bean.TaskMsg;
import com.core.pool.ThreadPool;
import com.zhhr.dao.CheckoutTaskMapper;
import com.zhhr.entity.CheckoutTask;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.Users;
import com.zhhr.util.SpringUtil;

/**
 * @author yuw 数据校验管理类
 */
@SuppressWarnings("unchecked")
public class CheckOutManager {

	public static Logger logger = Logger.getLogger(CheckOutManager.class);

	public static Map<String, ThreadPool> taskMap = new HashMap<String, ThreadPool>(); // taskMap
	
	/**
	 * 启动任务
	 * 
	 * @param task
	 * @param users
	 *            用户信息
	 * @param sourceDef
	 *            源信息
	 * @param targetDef
	 *            目标信息
	 * @param flag
	 * 			  启动任务的开关,false:执行,如果不是第一次执行,只执行不是成功状态的
	 * 						 true:重新执行,执行所有任务
	 * @return
	 */
	public synchronized static TaskMsg startTask(CheckoutTask task, Users users,
			SourceTargetDef sourceDef, SourceTargetDef targetDef,
			String realPath,Boolean flag) {

		TaskMsg msg = new TaskMsg();
		msg.setSuccess(true);
		msg.setMsg("启动任务成功,任务正在处理中");// 设置默认信息

		if(!flag){
			if (null!= task && null!=task.getStatus() && 3 == task.getStatus()) {
				msg.setSuccess(false);
				msg.setMsg("该任务不能执行,任务在执行中");
				return msg;
			}
		}

		// 2.创建线程池
		ThreadPool pool = null;// 校验线程池

		if (null != taskMap.get(task.getCheckoutTaskId())) {
			msg.setSuccess(false);
			msg.setMsg("该任务可能非正常关闭!无法启动!");
			//taskMap.remove(task.getCheckoutTaskId());
			return msg;
		} else {
			pool = new ThreadPool(task.getThreadCount());
			taskMap.put(task.getCheckoutTaskId(), pool);
		}
		
		//更新任务状态为执行中
		CheckOutManager.updateTaskStatus(task.getCheckoutTaskId());
		
		// 3.加载脱敏驱动
		//库到库

		String source_database = sourceDef.getDataBase();
		String target_database = targetDef.getDataBase();
		logger.debug("脱敏库源类型:" + source_database + "；脱敏库目标类型:"
				+ target_database);
		
		logger.info("库到库::脱敏库源类型:" + source_database + "；脱敏库目标类型:"
				+ target_database);
		try {
			Class clazz = null;
			if ("oracle".equalsIgnoreCase(source_database)
					&& "oracle".equalsIgnoreCase(target_database)) {
				clazz = Class.forName("com.oracle.checkout.OracleCheckOutTask");
			} else if ("db2".equalsIgnoreCase(source_database)
					&& "db2".equalsIgnoreCase(target_database)) {
				msg.setSuccess(false);
				msg.setMsg("DB2暂不支持!");
				return msg;
			//	clazz = Class.forName("com.db2.mask.Db2ToDb2Task");
			} else if ("DB2DPF".equalsIgnoreCase(source_database)
					&& "DB2DPF".equalsIgnoreCase(target_database)) {
				msg.setSuccess(false);
				msg.setMsg("db2分区库暂不支持!");
				return msg;
			//	clazz = Class.forName("com.db2dpf.mask.DB2DPFTask");
			}else if("GREENPLUM".equalsIgnoreCase(source_database)
					&& "GREENPLUM".equalsIgnoreCase(target_database)){
				msg.setSuccess(false);
				msg.setMsg("GREENPLUM暂不支持!");
				return msg;
			//	clazz=Class.forName("com.greenplum.mask.dbtodb.GpToGpTask");
			}else if("AS400".equalsIgnoreCase(source_database)
					&& "AS400".equalsIgnoreCase(target_database)){
				msg.setSuccess(false);
				msg.setMsg("AS400暂不支持!");
				return msg;
			//	clazz=Class.forName("com.as400.mask.dbtodb.As400toAs400Task");
			}else if("BM".equalsIgnoreCase(source_database)
					&& "BM".equalsIgnoreCase(target_database)){
				msg.setSuccess(false);
				msg.setMsg("DB2大机暂不支持!");
				return msg;
			//	clazz=Class.forName("com.bm.mask.ZosToZosTask");
			}else if("MYSQL".equalsIgnoreCase(source_database)
					&& "MYSQL".equalsIgnoreCase(target_database)){
				msg.setSuccess(false);
				msg.setMsg("MYSQL暂不支持!");
				return msg;
			//	clazz=Class.forName("com.mysql.mask.MysqlToMysqlTask");
			}else if("POSTGRESQL".equalsIgnoreCase(source_database)
					&& "POSTGRESQL".equalsIgnoreCase(target_database)){
				msg.setSuccess(false);
				msg.setMsg("POSTGRESQL暂不支持!");
				return msg;
			//	clazz=Class.forName("com.postgresql.mask.PostgresqlToPostgresqlTask");
			}else if("SQLSERVER".equalsIgnoreCase(source_database)
					&& "SQLSERVER".equalsIgnoreCase(target_database)){
				msg.setSuccess(false);
				msg.setMsg("SQLSERVER暂不支持!");
				return msg;
			//	clazz=Class.forName("com.sqlserver.mask.SqlserverToSqlserverTask");
			}else if("INFORMIX".equalsIgnoreCase(source_database)
					&& "INFORMIX".equalsIgnoreCase(target_database)){
				msg.setSuccess(false);
				msg.setMsg("INFORMIX暂不支持!");
				return msg;
			//		clazz=Class.forName("com.informix.mask.informixtoinformix.InformixtoInformixTask");
				
			}
			else if("SYBASE".equalsIgnoreCase(source_database)
					&& "SYBASE".equalsIgnoreCase(target_database)){
				msg.setSuccess(false);
				msg.setMsg("SYBASE暂不支持!");
				return msg;
			//	clazz = Class.forName("com.sybase.mask.dbtodb.SybaseToSybaseTask");
			}else if ("hive".equalsIgnoreCase(source_database)
					&& "hive".equalsIgnoreCase(target_database)) {
				msg.setSuccess(false);
				msg.setMsg("hive暂不支持!");
				return msg;
			}else if ("hive_xh".equalsIgnoreCase(source_database)
					&& "hive_xh".equalsIgnoreCase(target_database)) {
				msg.setSuccess(false);
				msg.setMsg("hive_xh暂不支持!");
				return msg;
		//		clazz = Class.forName("com.hive_xh.mask.HiveXhToHiveTask");
			}else{
				msg.setSuccess(false);
				msg.setMsg(source_database+"与"+target_database+"数据校验暂不支持!");
				return msg;
			}
			
			Constructor constructor = clazz
					.getConstructor(ThreadPool.class, CheckoutTask.class,
							Users.class, String.class,Boolean.class);
			CheckOutTask db = (CheckOutTask) constructor.newInstance(pool,
					task, users, realPath,flag);
			db.start();
		} catch (Exception e) {
			msg.setSuccess(false);
			msg.setMsg("加载目标驱动出错");
			e.printStackTrace();
		}

		return msg;

	}

	private static void updateTaskStatus(String checkoutTaskId) {
		CheckoutTaskMapper ct = (CheckoutTaskMapper) SpringUtil.getBean("checkoutTaskMapper");
		CheckoutTask checkoutTask = new CheckoutTask();
		checkoutTask.setCheckoutTaskId(checkoutTaskId);
		checkoutTask.setStatus(1);//状态:0初始化;1执行中;2成功;3失败
		ct.updateByPrimaryKeySelective(checkoutTask);
	}
}