package com.core.mask;

import java.lang.reflect.Constructor;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadPoolExecutor;

import org.apache.log4j.Logger;

import com.core.mask.bean.TableTaskMsg;
import com.core.pool.PausableThreadPoolExecutor;
import com.core.pool.ThreadPool;
import com.core.utils.ContantsUtils;
import com.zhhr.dao.SourceTargetDefMapper;
import com.zhhr.dao.TableTaskMapper;
import com.zhhr.dao.TaskMapper;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.entity.Users;
import com.zhhr.util.SpringUtil;

public class Jingzhuang_TableTaskManager {

	public static Logger logger = Logger.getLogger(Jingzhuang_TableTaskManager.class);

	public static Map<String, ThreadPool> tableTaskMap = new HashMap<String, ThreadPool>(); // tableTaskMap

	/**
	 * 表任务启动任务
	 * 
	 * @param table
	 * @param users用户信息
	 * @return
	 */
	@SuppressWarnings("unchecked")
	public static TableTaskMsg startTableTask(TableTask tableTask, Users users,
			String realPath) {

		TableTaskMsg msg = new TableTaskMsg();
		msg.setSuccess(false);
		msg.setMsg("未找到驱动执行程序");// 设置默认信息

		ThreadPool pool = null;// 脱敏线程池
		ThreadPool copyTaskPool = null;// 本地脱敏的复制线程池

		TaskMapper taskMapper = (TaskMapper) SpringUtil.getBean("taskMapper");

		// 1.检查是否可以启动表任务
		// 检查表任务状态 状态：0初始化；1.预处理中;2预处理完成;3执行中；4成功；5失败；6暂停；7停止；8禁用；9完成
		if (0 == tableTask.getStatus() || 1 == tableTask.getStatus()) {
			msg.setSuccess(false);
			msg.setMsg("该任务不能执行，请先初始化");
			logger.error("该任务不能执行，请先初始化");
			return msg;
		}
		if (3 == tableTask.getStatus()) {
			msg.setSuccess(false);
			msg.setMsg("任务已在执行中，不能重复执行");
			logger.error("任务已在执行中，不能重复执行");
			return msg;
		}
		if (8 == tableTask.getStatus()) {
			msg.setSuccess(false);
			msg.setMsg("该任务已被禁用，不能执行");
			logger.error("该任务已被禁用，不能执行");
			return msg;
		}
		// 检查任务状态
		Task task = taskMapper.selectByPrimaryKey(tableTask.getTaskId());
		// 判断主任务状态
		// 状态：0初始化；1.预处理中;2预处理完成;3执行中；4成功；5失败；6暂停；7停止；8禁用；9完成
		if (0 == task.getStatus()) {
			msg.setSuccess(false);
			msg.setMsg("该任务不能执行,请先预处理");
			logger.error("该任务不能执行,请先预处理");
			return msg;
		}
		if (1 == task.getStatus()) {
			msg.setSuccess(false);
			msg.setMsg("该任务不能执行,任务在预处理中");
			logger.error("该任务不能执行,任务在预处理中");
			return msg;
		}
		//当大任务执行中，表任务不能执行
		if ((3 == task.getStatus() || 6 == task.getStatus()) && null!=TaskManager.taskMap.get(task.getId())) {
			msg.setSuccess(false);
			msg.setMsg("该任务不能执行,任务在执行中");
			logger.error("该任务不能执行,任务在执行中");
			return msg;
		}

		SourceTargetDef sourceDef = getSourceTargetDef(tableTask.getSourceId());
		SourceTargetDef targetDef = getSourceTargetDef(tableTask.getTargetId());
		
		// 2.创建线程池
		if (("LOCALDB".equalsIgnoreCase(task.getTaskType()) && !"SYBASE".equalsIgnoreCase(sourceDef.getDataBase())) 
				|| "HIVE".equalsIgnoreCase(sourceDef.getDataBase())
		     ) {
			
			msg.setSuccess(false);
			msg.setMsg("暂不支持该本地脱敏!");
			return msg;
			
			/*// 本地脱敏 2个线程池
			if (null != tableTaskMap.get(tableTask.getTableId())
					&& null != tableTaskMap.get(tableTask.getTableId() + "_1")) {
				pool = tableTaskMap.get(tableTask.getTableId());// 脱敏线程池
				copyTaskPool = tableTaskMap.get(tableTask.getTableId() + "_1");// 本地脱敏的复制线程池
				PausableThreadPoolExecutor executor = pool.pausableThreadPool;
				PausableThreadPoolExecutor localTaskExecutor = copyTaskPool.pausableThreadPool;
				if (localTaskExecutor.getPauseState() && executor.getPauseState() && isTableTaskPauseStatus(tableTask.getTableId()) ) {
					localTaskExecutor.resume();
					executor.resume();
					Jingzhuang_TableTaskManager.updateTableTaskStatus(tableTask.getTableId(),
							3);//执行中
					msg.setSuccess(true);
					msg.setMsg("任务开始继续执行");
					logger.info("任务开始继续执行");
					return msg;
				} else {
					int copy_threadcount = 0;
					int mask_threadcount = 0;

					if (task.getThreadCount() <= 1) {
						copy_threadcount = 1;
						mask_threadcount = 1;
					} else {
						int num = task.getThreadCount() % 2;
						if (num == 0) {
							copy_threadcount = task.getThreadCount() / 2;
							mask_threadcount = copy_threadcount;

						} else {
							copy_threadcount = task.getThreadCount() / 2;
							mask_threadcount = copy_threadcount + 1;
						}
					}
					copyTaskPool = new ThreadPool(copy_threadcount);
					pool = new ThreadPool(mask_threadcount);

					tableTaskMap.put(tableTask.getTableId(), pool);
					tableTaskMap.put(tableTask.getTableId() + "_1", copyTaskPool);

				}
			} else {
				int copy_threadcount = 0;
				int mask_threadcount = 0;

				if (task.getThreadCount() <= 1) {
					copy_threadcount = 1;
					mask_threadcount = 1;
				} else {
					int num = task.getThreadCount() % 2;
					if (num == 0) {
						copy_threadcount = task.getThreadCount() / 2;
						mask_threadcount = copy_threadcount;

					} else {
						copy_threadcount = task.getThreadCount() / 2;
						mask_threadcount = copy_threadcount + 1;
					}
				}
				copyTaskPool = new ThreadPool(copy_threadcount);
				pool = new ThreadPool(mask_threadcount);

				tableTaskMap.put(tableTask.getTableId(), pool);
				tableTaskMap.put(tableTask.getTableId() + "_1", copyTaskPool);
			}
		*/} else {
			if (null != tableTaskMap.get(tableTask.getTableId())) {
				pool = tableTaskMap.get(tableTask.getTableId());
				PausableThreadPoolExecutor executor = pool.pausableThreadPool;
				// 判断如果是暂停，让继续执行
				if (executor.getPauseState()
						&& isTableTaskPauseStatus(tableTask.getTableId())) {
					executor.resume();
					
					Jingzhuang_TableTaskManager.updateTableTaskStatus(tableTask.getTableId(),
							3);//执行中
					msg.setSuccess(true);
					msg.setMsg("表任务开始继续执行");
					return msg;
				} else {
					pool = new ThreadPool(tableTask.getThreadCount());
					tableTaskMap.put(tableTask.getTableId(), pool);
				}
			} else {
				pool = new ThreadPool(tableTask.getThreadCount());
				tableTaskMap.put(tableTask.getTableId(), pool);
			}
		}

		//修改任务状态
		TaskManager.updateTaskStatus(task.getId(), 3);// 3=执行中
		
		// 3.加载脱敏驱动
		if (ContantsUtils.MASKING_TYPE_DB_TO_DB.equalsIgnoreCase(task
				.getTaskType())) {// 库到库

			String source_database = sourceDef.getDataBase();
			String target_database = targetDef.getDataBase();
			logger.debug("脱敏库源类型:" + source_database + "；脱敏库目标类型:"+ target_database);

			try {
				Class clazz = null;
				if ("oracle".equalsIgnoreCase(source_database)
						&& "oracle".equalsIgnoreCase(target_database)) {
					clazz = Class.forName("com.oracle.mask.OracleToOracleTask");
				/*} else if ("db2".equalsIgnoreCase(source_database)
						&& "db2".equalsIgnoreCase(target_database)) {
					clazz = Class.forName("com.db2.mask.Db2ToDb2Task");
				} else if ("DB2DPF".equalsIgnoreCase(source_database)
						&& "DB2DPF".equalsIgnoreCase(target_database)) {
					clazz = Class.forName("com.db2dpf.mask.DB2DPFTask");
				} else if("GREENPLUM".equalsIgnoreCase(source_database)&&"GREENPLUM".equalsIgnoreCase(target_database)){
					clazz=Class.forName("com.greenplum.mask.dbtodb.GpToGpTask");
				}else if("AS400".equalsIgnoreCase(source_database)
						&& "AS400".equalsIgnoreCase(target_database)){
					clazz=Class.forName("com.as400.mask.dbtodb.As400toAs400Task");
				}else if("BM".equalsIgnoreCase(source_database)
						&& "BM".equalsIgnoreCase(target_database)){
					clazz=Class.forName("com.bm.mask.ZosToZosTask");
				}else if("SQLSERVER".equalsIgnoreCase(source_database)
						&& "SQLSERVER".equalsIgnoreCase(target_database)){
					clazz=Class.forName("com.sqlserver.mask.SqlserverToSqlserverTask");
				*/}else if("MYSQL".equalsIgnoreCase(source_database)
						&& "MYSQL".equalsIgnoreCase(target_database)){
					clazz=Class.forName("com.mysql.mask.MysqlToMysqlTask");
				/*}else if("POSTGRESQL".equalsIgnoreCase(source_database)
						&& "POSTGRESQL".equalsIgnoreCase(target_database)){
					clazz=Class.forName("com.postgresql.mask.PostgresqlToPostgresqlTask");
				}else if("INFORMIX".equalsIgnoreCase(source_database)
						&& "INFORMIX".equalsIgnoreCase(target_database)){
					
						clazz=Class.forName("com.informix.mask.informixtoinformix.InformixtoInformixTask");

				}
				else if("HIVE".equalsIgnoreCase(source_database)
						&& "HIVE".equalsIgnoreCase(target_database)){
					//clazz=Class.forName("com.hive.mask.HiveToHiveMultiTask");
					clazz=Class.forName("com.hive.mask.HdpToHdpTask");
					Constructor constructor = clazz.getConstructor(ThreadPool.class,
							ThreadPool.class, Task.class, TableTask.class,
							Users.class, String.class);
					DbToDbTask db = (DbToDbTask) constructor.newInstance(copyTaskPool,pool,
							task, tableTask, users, realPath);
					db.start();
					msg.setSuccess(true);
					msg.setMsg("启动成功");
					return msg;
	
				}else if("HIVE_XH".equalsIgnoreCase(source_database)
						&& "HIVE_XH".equalsIgnoreCase(target_database)){
					clazz=Class.forName("com.hive_xh.mask.HiveXhToHiveTask");
				}
				else if("SYBASE".equalsIgnoreCase(source_database)
						&& "SYBASE".equalsIgnoreCase(target_database)){
					clazz = Class.forName("com.sybase.mask.dbtodb.SybaseToSybaseTask");*/
			
				}else{
					msg.setSuccess(false);
					msg.setMsg("暂不支持该["+source_database+"]数据库!");
					return msg;
				}
				Constructor constructor = clazz.getConstructor(
						ThreadPool.class, Task.class, TableTask.class,
						Users.class, String.class);
				DbToDbTask db = (DbToDbTask) constructor.newInstance(pool,
						task, tableTask, users, realPath);
				db.start();
				msg.setSuccess(true);
				msg.setMsg("启动成功");
				return msg;
			} catch (Exception e) {
				e.printStackTrace();
				msg.setSuccess(false);
				msg.setMsg("加载目标驱动出错");
				return msg;
			}

		}
		// 库到文件脱敏
		else if (ContantsUtils.MASKING_TYPE_DB_TO_FILE.equalsIgnoreCase(task
				.getTaskType())) {
			
			
			msg.setSuccess(false);
			msg.setMsg("暂不支持库到文件!");
			return msg;
			
			/*String source_database = getSourceTargetDef(task.getSourceId()).getDataBase();
			try {
				Class clazz = null;
				if ("oracle".equalsIgnoreCase(source_database)) {
					clazz=Class.forName("com.oracle.mask.oracle2file.OracleToFileTask");
				}else if ("db2".equalsIgnoreCase(source_database)) {
					clazz=Class.forName("com.db2.mask.db2tofile.Db2ToFileTask");
				}else if ("DB2DPF".equalsIgnoreCase(source_database)){
					clazz = Class.forName("com.db2dpf.mask.db2tofile.PartationDb2ToFileTask");
				}else if("GREENPLUM".equalsIgnoreCase(source_database)){
					clazz=Class.forName("com.greenplum.mask.dbtofile.GpToFileTask");
				}else if("AS400".equalsIgnoreCase(source_database)){
					clazz=Class.forName("com.as400.mask.dbtofile.As400toFileTask");
				}else if("INFORMIX".equalsIgnoreCase(source_database)){
					clazz = Class.forName("com.informix.mask.informix2file.InformixToFileTask");
				}else if("MYSQL".equalsIgnoreCase(source_database)){
					clazz = Class.forName("com.mysql.mask.db2file.MysqlToFileTask");
				}else if("MYSQL".equalsIgnoreCase(source_database)){
					clazz = Class.forName("com.mysql.mask.db2file.MysqlToFileTask");
				}else if("SQLSERVER".equalsIgnoreCase(source_database)){
					clazz = Class.forName("com.sqlserver.mask.db2file.SqlserverToFileTask");
				}else if("POSTGRESQL".equalsIgnoreCase(source_database)){
					clazz=Class.forName("com.postgresql.mask.postgresqltofile.PostgresqlToFileTask");
				}else if("SYBASE".equalsIgnoreCase(source_database)){
					clazz = Class.forName("com.sybase.mask.dbtofile.SybaseToFileTask");
				}
				else if("HIVE".equalsIgnoreCase(source_database)){
					clazz = Class.forName("com.hive.mask.HiveToFileTask");
				}
				else if("HIVE_XH".equalsIgnoreCase(source_database)){
					clazz = Class.forName("com.hive_xh.mask.HiveXhToFileTask");
				
				}else{
					msg.setSuccess(false);
					msg.setMsg("暂不支持该["+source_database+"]数据库!");
					return msg;
				}
				
				//ThreadPool pool, Task task, TableTask tableTask,Users users, String realPath
				Constructor constructor = clazz.getConstructor(
						ThreadPool.class, Task.class, TableTask.class,
						Users.class, String.class);
				DbToFileTask db = (DbToFileTask) constructor.newInstance(pool,
						task, tableTask, users, realPath);
				db.start();
				msg.setSuccess(true);
				msg.setMsg("启动成功");
				return msg;
			} catch (Exception e) {
				e.printStackTrace();
				msg.setSuccess(false);
				msg.setMsg("加载目标驱动出错");
				return msg;
			}*/
		}
		// 文件到库脱敏
		else if (ContantsUtils.MASKING_TYPE_FILE_TO_DB.equalsIgnoreCase(task.getTaskType())) {
			
			msg.setSuccess(false);
			msg.setMsg("暂不支持文件到库脱敏!");
			return msg;
			/*

				String target_database = getSourceTargetDef(tableTask.getTargetId()).getDataBase();

				try {
					Class clazz = null;
					if ("oracle".equalsIgnoreCase(target_database)) {
						clazz = Class.forName("com.oracle.mask.filetooracle.FileToOracleTask");
					}else if("db2".equalsIgnoreCase(target_database)){
						clazz=Class.forName("com.db2.mask.filetodb2.FileToDB2Task");
					}else if("mysql".equalsIgnoreCase(target_database)){
						clazz = Class.forName("com.mysql.mask.file2db.FileToMysqlTask");
					}else{
						msg.setSuccess(false);
						msg.setMsg("暂不支持该["+target_database+"]数据库!");
						return msg;
					}
					
					
					Constructor constructor = clazz.getConstructor(
							ThreadPool.class, Task.class, TableTask.class,
							Users.class, String.class);
					FileToDbTask df = (FileToDbTask) constructor.newInstance(
							pool,task, tableTask, users, realPath);
					df.start();
					msg.setSuccess(true);
					msg.setMsg("启动成功");
					return msg;
				} catch (Exception e) {
					e.printStackTrace();
					msg.setSuccess(false);
					msg.setMsg("加载目标驱动出错");
					return msg;
				}


		*/}
		// 文件到文件脱敏
		else if (ContantsUtils.MASKING_TYPE_FILE_TO_FILE.equalsIgnoreCase(task
				.getTaskType())) {
			msg.setSuccess(false);
			msg.setMsg("暂不支持文件到文件脱敏!");
			return msg;
			
			/*
			try {
				Class clazz = Class.forName("com.file.mask.FileToFileTask");
				Constructor constructor = clazz.getConstructor(
						ThreadPool.class, Task.class, TableTask.class,
						Users.class, SourceTargetDef.class,
						SourceTargetDef.class, String.class);
				AbstractFileToFileTask df = (AbstractFileToFileTask) constructor
						.newInstance(pool, task, tableTask, users, sourceDef,
								targetDef, realPath);
				df.start();
				msg.setSuccess(true);
				msg.setMsg("启动成功");
				return msg;
			} catch (Exception e) {
				e.printStackTrace();
				msg.setSuccess(false);
				msg.setMsg("加载目标驱动出错");
				return msg;
			}
		*/}
		// 本地脱敏
		else if (ContantsUtils.MASKING_TYPE_LOCALDB.equalsIgnoreCase(task
				.getTaskType())) {
			msg.setSuccess(false);
			msg.setMsg("暂不支持本地脱敏!");
			return msg;
			
			/*

			String source_database = getSourceTargetDef(tableTask.getSourceId())
					.getDataBase();

			Class clazz = null;
			try {
				if ("oracle".equalsIgnoreCase(source_database)) {
					clazz = Class.forName("com.oracle.mask.oraclelocal.OracleLocalDBTask");
				} else if ("db2".equalsIgnoreCase(source_database)) {
					//clazz = Class.forName("com.db2.mask.DB2LocalTask");
					clazz = Class.forName("com.db2.mask.db2local.DB2LocalDBTask");
				}else if("AS400".equalsIgnoreCase(source_database)){
					clazz=Class.forName("com.as400.mask.local.AS400LocalTask");
				}else if("INFORMIX".equalsIgnoreCase(source_database)){
					clazz=Class.forName("com.informix.mask.informixlocal.InformixLocalTask");
				}else if("POSTGRESQL".equalsIgnoreCase(source_database)){
					clazz=Class.forName("com.postgresql.mask.postgresqllocal.PostgresqlLocalTask");
				}else if("SQLSERVER".equalsIgnoreCase(source_database)){
					clazz=Class.forName("com.sqlserver.mask.SqlserverLocalTask");
				}else if("MYSQL".equalsIgnoreCase(source_database)){
					clazz=Class.forName("com.mysql.mask.MysqlLocalTask");
				}else if("SYBASE".equalsIgnoreCase(source_database)){
					clazz=Class.forName("com.sybase.mask.dblocal.SybaseLocalTask");
					Constructor constructor = clazz.getConstructor(
							ThreadPool.class, Task.class,
							TableTask.class, Users.class, String.class);
					DbToDbTask df = (DbToDbTask) constructor.newInstance(
							pool, task, tableTask, users, realPath);
					df.start();
					msg.setSuccess(true);
					msg.setMsg("启动成功");
					return msg;
				}else{
					msg.setSuccess(false);
					msg.setMsg("暂不支持该["+source_database+"]数据库!");
					return msg;
				}
				Constructor constructor = clazz.getConstructor(
						ThreadPool.class, ThreadPool.class, Task.class,
						TableTask.class, Users.class, String.class);
				DbToDbTask df = (DbToDbTask) constructor.newInstance(
						copyTaskPool, pool, task, tableTask, users, realPath);
				df.start();
				msg.setSuccess(true);
				msg.setMsg("启动成功");
			} catch (Exception e) {
				e.printStackTrace();
				msg.setSuccess(false);
				msg.setMsg("加载目标驱动出错");
				return msg;
			}
		*/}
		return msg;
	}

	/**
	 * 暂停表任务
	 * 
	 * @param tableTask
	 * @return
	 */
	public static TableTaskMsg pauseTableTask(TableTask tableTask) {
		TableTaskMsg msg = new TableTaskMsg();
		TaskMapper taskMapper = (TaskMapper) SpringUtil.getBean("taskMapper");
		Task task = taskMapper.selectByPrimaryKey(tableTask.getTaskId());
		//获取源对象
		SourceTargetDefMapper source = (SourceTargetDefMapper) SpringUtil.getBean("sourceTargetDefMapper");
		SourceTargetDef sourceDef = source.selectByPrimaryKey(task.getSourceId());
			if (("LOCALDB".equalsIgnoreCase(task.getTaskType()) && !"SYBASE".equalsIgnoreCase(sourceDef.getDataBase())) 
					|| "HIVE".equalsIgnoreCase(sourceDef.getDataBase())
			    ) {// 本地脱敏
			ThreadPool copyTaskPool = Jingzhuang_TableTaskManager.tableTaskMap.get(tableTask.getTableId() + "_1");
			ThreadPool pool = Jingzhuang_TableTaskManager.tableTaskMap.get(tableTask.getTableId());
			if (null != pool && null != copyTaskPool) {
				PausableThreadPoolExecutor executor = pool.pausableThreadPool;
				PausableThreadPoolExecutor localTaskExecutor = copyTaskPool.pausableThreadPool;
				executor.pause();
				localTaskExecutor.pause();
				
				if (pool.pausableThreadPool.getPauseState()
						&& copyTaskPool.pausableThreadPool.getPauseState()) {
					//TableTaskManager.updateTableTaskStatus(tableTask.getTableId(),6);
					msg.setSuccess(true);
					msg.setMsg("暂停成功");
				} else {
					msg.setSuccess(false);
					msg.setMsg("暂停失败");
				}
			} else {
				msg.setSuccess(false);
				msg.setMsg("暂停失败");
			}

			return msg;
		} else {
			ThreadPool pool = Jingzhuang_TableTaskManager.tableTaskMap.get(tableTask
					.getTableId());
			if (null != pool) {
				PausableThreadPoolExecutor executor = pool.pausableThreadPool;
				executor.pause();
				if (pool.pausableThreadPool.getPauseState()) {
					Jingzhuang_TableTaskManager.updateTableTaskStatus(tableTask.getTableId(),
							6);
					msg.setSuccess(true);
					msg.setMsg("暂停成功");
				} else {
					msg.setSuccess(false);
					msg.setMsg("暂停失败");
				}
			} else {
				msg.setSuccess(false);
				msg.setMsg("暂停失败");
			}

			return msg;
		}
	}

	/**
	 * 停止表任务
	 * 
	 * @param tableTask
	 * @return
	 */
	public static TableTaskMsg stopTableTask(TableTask tableTask) {
		TableTaskMsg msg = new TableTaskMsg();
		TaskMapper taskMapper = (TaskMapper) SpringUtil.getBean("taskMapper");
		Task task = taskMapper.selectByPrimaryKey(tableTask.getTaskId());
		//获取源对象
		SourceTargetDefMapper source = (SourceTargetDefMapper) SpringUtil.getBean("sourceTargetDefMapper");
		SourceTargetDef sourceDef = source.selectByPrimaryKey(task.getSourceId());
		if (("LOCALDB".equalsIgnoreCase(task.getTaskType()) && !"SYBASE".equalsIgnoreCase(sourceDef.getDataBase())) 
				|| "HIVE".equalsIgnoreCase(sourceDef.getDataBase())
		    ) {// 本地脱敏
			ThreadPool pool = Jingzhuang_TableTaskManager.tableTaskMap.get(tableTask
					.getTableId());
			ThreadPool copyTaskPool = Jingzhuang_TableTaskManager.tableTaskMap
					.get(tableTask.getTableId() + "_1");
			if (null != pool && null != copyTaskPool) {
				ThreadPoolExecutor executor = pool.pausableThreadPool;
				ThreadPoolExecutor localTaskExecutor = copyTaskPool.pausableThreadPool;
				executor.shutdownNow();
				localTaskExecutor.shutdownNow();

				// 销毁任务释放资源
				pool.IS_POOL_STOP = true;
				copyTaskPool.IS_POOL_STOP = true;
				
				
				while (true) {
					if (pool.pausableThreadPool.isTerminated()
							&& copyTaskPool.pausableThreadPool.isTerminated()) {
						tableTaskMap.remove(tableTask.getTableId());
						tableTaskMap.remove(tableTask.getTableId() + "_1");
						
						pool.destroyPool();
						copyTaskPool.destroyPool();
						
						Jingzhuang_TableTaskManager.updateTableTaskStatus(tableTask.getTableId(),7);//7=停止
						break;
					}
					try {
						Thread.sleep(1000);
					} catch (InterruptedException e) {
						e.printStackTrace();
					}
				}

				msg.setSuccess(true);
				msg.setMsg("停止成功");
			} else {
				msg.setSuccess(true);
				msg.setMsg("该任务已经停止");
			}

			return msg;
		} else {
			ThreadPool pool = Jingzhuang_TableTaskManager.tableTaskMap.get(tableTask
					.getTableId());
			if (null != pool) {
				ThreadPoolExecutor executor = pool.pausableThreadPool;
				List<Runnable> list = executor.shutdownNow();
				logger.debug("阻止未执行的线程数:" + list.size());

				// 销毁任务释放资源
				pool.IS_POOL_STOP = true;
				while (true) {
					if (pool.pausableThreadPool.isTerminated()) {
						Jingzhuang_TableTaskManager.updateTableTaskStatus(tableTask.getTableId(),7);
						tableTaskMap.remove(tableTask.getTableId());
						pool.destroyPool();
						break;
					}
					try {
						Thread.sleep(1000);
					} catch (InterruptedException e) {
						e.printStackTrace();
					}
				}

				msg.setSuccess(true);
				msg.setMsg("停止成功");
			} else {
				msg.setSuccess(true);
				msg.setMsg("该任务已经停止");
			}

			return msg;
		}
	}

	/**
	 * 重新表任务执行
	 * 
	 * @param task
	 * @return
	 */
	public static TableTaskMsg restartTableTask(TableTask tableTask,
			Users users, String realPath) {
		stopTableTask(tableTask);
		TableTaskMsg  msg = startTableTask(tableTask, users, realPath);
		//TableTaskMsg msg = new TableTaskMsg();
		//msg.setSuccess(true);
		//msg.setMsg("重新执行成功");
		return msg;
	}

	/**
	 * 重新设置任务表线程池大小
	 * 
	 * @param taskId
	 * @return
	 */
	public static TableTaskMsg resetThreadPoolSize(String tableId) {
		TableTaskMsg msg = new TableTaskMsg();
		msg.setSuccess(true);
		msg.setMsg("设置线程池大小成功");
		ThreadPool pool = tableTaskMap.get(tableId);
		if (null != pool) {
			pool.pausableThreadPool.setMaximumPoolSize(20);
			msg.setSuccess(true);
			msg.setMsg("重新设置成功");
		} else {
			msg.setSuccess(true);
			msg.setMsg("重新设置失败");
		}
		return msg;
	}

	/**
	 * 判断是否是暂停状态
	 * 
	 * @param taskId
	 * @return boolean
	 */
	public static boolean isTableTaskPauseStatus(String tableId) {
		TableTaskMapper ttm = (TableTaskMapper) SpringUtil
				.getBean("tableTaskMapper");
		// 状态：0初始化；1.预处理中;2预处理完成;3执行中；4成功；5失败；6暂停；7停止；8禁用；9完成
		TableTask table = ttm.selectByPrimaryKey(tableId);
		if (6 == table.getStatus()) {
			return true;
		} else {
			return false;
		}

	}

	/**
	 * 通过id获取源和目标的连接
	 * 
	 * @param id
	 * @return
	 */
	public static SourceTargetDef getSourceTargetDef(String id) {
		SourceTargetDefMapper stdm = (SourceTargetDefMapper) SpringUtil
				.getBean("sourceTargetDefMapper");
		SourceTargetDef std = stdm.selectByPrimaryKey(id);
		return std;
	}

	/**
	 * 更新表任务状态
	 * 
	 * @param taskId,status
	 * @return boolean
	 */
	public static boolean updateTableTaskStatus(String tableId, int status) {
		// 表任务状态：0初始化；1.预处理中;2预处理完成;3执行中；4成功；5失败；6暂停；7停止；8禁用
		TableTaskMapper ttm = (TableTaskMapper) SpringUtil.getBean("tableTaskMapper");
		TableTask tableTask = new TableTask();
		tableTask.setTableId(tableId);
		tableTask.setStatus(status);

		ttm.updateByPrimaryKeySelective(tableTask);
		return true;
	}

	/**
	 * 更新表任务
	 * 
	 * @param taskId,status
	 * @return boolean
	 */
	public static boolean updateTableTask(TableTask tableTask) {
		// 表任务状态：0初始化；1.预处理中;2预处理完成;3执行中；4成功；5失败；6暂停；7停止；8禁用
		TableTaskMapper ttm = (TableTaskMapper) SpringUtil.getBean("tableTaskMapper");
		ttm.updateByPrimaryKeySelective(tableTask);
		return true;
	}
	
	
	/**
	 * 更新结束时间为null
	 * @param tableTask
	 */
	public static boolean updateNullTableTaskEndDate(String tableId) {
		TableTaskMapper ttm = (TableTaskMapper) SpringUtil.getBean("tableTaskMapper");
		ttm.updateNullTableTaskEndDate(tableId);
		return true;
	}
	
	/**
	 * 更新开始时间为null
	 * @param tableTask
	 */
	public static boolean updateNullTableTaskStartDate(String tableId) {
		TableTaskMapper ttm = (TableTaskMapper) SpringUtil.getBean("tableTaskMapper");
		ttm.updateNullTableTaskStartDate(tableId);
		return true;
	}
	
	/**
	 * 更新表任务任务开始时间
	 * 
	 * @param taskId,status
	 * @return boolean
	 */
	public static boolean updateTableTaskStartDate(String tableTaskId, Date startDate) {
		TableTaskMapper tm = (TableTaskMapper) SpringUtil.getBean("tableTaskMapper");
		TableTask task = new TableTask();
		task.setTableId(tableTaskId);
		task.setStartDate(startDate);
		tm.updateByPrimaryKeySelective(task);
		return true;
	}

	/**
	 * 更新表任务任务结束时间
	 * 
	 * @param taskId,status
	 * @return boolean
	 */
	public static boolean updateTableTaskEndDate(String tableTaskId, Date endDate) {
		TableTaskMapper tm = (TableTaskMapper) SpringUtil.getBean("tableTaskMapper");
		TableTask task = new TableTask();
		task.setTableId(tableTaskId);
		task.setEndDate(endDate);
		tm.updateByPrimaryKeySelective(task);
		return true;
	}
	
	/**
	 * 更新表任务
	 * 
	 * @param taskId,status
	 * @return boolean
	 */
	public static boolean updateStatusTableTask(TableTask tableTask,int oldStatus) {
		// 表任务状态：0初始化；1.预处理中;2预处理完成;3执行中；4成功；5失败；6暂停；7停止；8等待
		TableTaskMapper ttm = (TableTaskMapper) SpringUtil.getBean("tableTaskMapper");
		ttm.updateStatusByTaskIdAndStatus(tableTask.getTableId(),
				tableTask.getStartDate(),tableTask.getStatus(),oldStatus );
		return true;
	}
	
	
	/**
	 * 更新表任务任务结束时间,状态,信息
	 * @param tableTaskId
	 * @param endDate
	 * @param status
	 * @param retMessage
	 * @return
	 */
	public static boolean updateFinishTableTask(String tableTaskId,int status,String retMessage,String userId) {
		TableTaskMapper tm = (TableTaskMapper) SpringUtil.getBean("tableTaskMapper");
		TableTask task = new TableTask();
		task.setTableId(tableTaskId);
		task.setStatus(status);
		task.setRetmessage(retMessage);
		task.setLastUpdateDate(new Date());
		task.setLastUpdatedBy(userId);
		tm.updateByPrimaryKeySelective(task);
		return true;
	}
	
	
	
	/**
	 * 更新表数据量
	 * 
	 * @param taskId,status
	 * @return boolean
	 */
	public static boolean updateTableTaskCount(String tableId,long count) {
		// 表任务状态：0初始化；1.预处理中;2预处理完成;3执行中；4成功；5失败；6暂停；7停止；8禁用
		TableTaskMapper ttm = (TableTaskMapper) SpringUtil.getBean("tableTaskMapper");
		ttm.updateSourceCount( tableId, count);
		return true;
	}
	
	
	/**
	 * 更新表任务任务结束时间,状态,信息
	 * @param tableTaskId
	 * @param endDate
	 * @param status
	 * @param retMessage
	 * @return
	 */
	public static boolean updateFinishTableTask(String tableTaskId,int status,String retMessage,String userId,Date date) {
		TableTaskMapper tm = (TableTaskMapper) SpringUtil.getBean("tableTaskMapper");
		TableTask task = new TableTask();
		task.setTableId(tableTaskId);
		task.setStatus(status);
		task.setRetmessage(retMessage);
		task.setLastUpdateDate(new Date());
		task.setLastUpdatedBy(userId);
		task.setEndDate(date);
		tm.updateByPrimaryKeySelective(task);
		return true;
	}
	
	
	/**
	 * 更新表任务
	 * 
	 * @param taskId,status
	 * @return boolean
	 */
	public static boolean updateTableTaskByTableTask(TableTask tableTask) {
		TableTaskMapper tm = (TableTaskMapper) SpringUtil.getBean("tableTaskMapper");
		tm.updateByPrimaryKeySelective(tableTask);
		return true;
	}

	public static void updateTableTargetCount(String tableID, long l) {
		TableTaskMapper tm = (TableTaskMapper) SpringUtil.getBean("tableTaskMapper");
		tm.updateTableTargetCount(tableID,l);
	}
	
	
}
