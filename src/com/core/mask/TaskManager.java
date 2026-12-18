package com.core.mask;

import java.io.File;
import java.lang.reflect.Constructor;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadPoolExecutor;

import org.apache.log4j.Logger;

import plugin.util.Constant;

import com.core.mask.bean.TaskMsg;
import com.core.pool.PausableThreadPoolExecutor;
import com.core.pool.ThreadPool;
import com.core.utils.ContantsUtils;
import com.core.utils.TaskNotifyUtil;
import com.file.importtodb.FileImportToDbTask;
import com.structure.oracle.mask.DmpStruMigOracleTask;
import com.structure.oracle.mask.FileStruMigOracleTask;
import com.structure.oracle.mask.OracleStruMigDmpTask;
import com.structure.oracle.mask.OracleStruMigOracleTask;
import com.zhhr.dao.DbStructureMapper;
import com.zhhr.dao.ParametersMapper;
import com.zhhr.dao.SourceTargetDefMapper;
import com.zhhr.dao.TableTaskMapper;
import com.zhhr.dao.TaskMapper;
import com.zhhr.entity.DbStructure;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.entity.Users;
import com.zhhr.entity_http.AutoDsdDownLoadTask;
import com.zhhr.entity_http.AutoDsdTask;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.SpringUtil;
import com.zhhr.util.TaskStatusContants;
import com.zhhr.vo.FileImportBean;

/**
 * @author zcy 脱敏任务管理类
 */
@SuppressWarnings("unchecked")
public class TaskManager {

	public static Logger logger = Logger.getLogger(TaskManager.class);

	public static Map<String, ThreadPool> taskMap = new HashMap<String, ThreadPool>(); // taskMap
	//命令行标识 默认是web执行脱敏
	public Boolean is_commandline_masking=false; 
	private String dealModel = ParamUtil.paramMap.get("SYSTEM_DEAL_MODEL");
	
	public synchronized  TaskMsg startAutoTask(Task task, Users users,
			SourceTargetDef sourceDef, SourceTargetDef targetDef,
			String realPath,Boolean flag,AutoDsdTask autoTasks) {
		TaskMsg msg = new TaskMsg();
		msg.setSuccess(true);
		msg.setMsg("启动任务成功,任务正在处理中");// 设置默认信息
		// 2.创建线程池
		ThreadPool pool = null;// 脱敏线程池
		//pool = taskMap.get(task.getId());// 脱敏线程池
		pool = new ThreadPool(1);
	//	taskMap.put(task.getId(), pool);
		try {
			Class clazz = null;
			clazz = Class.forName("com.core.mask.AutoBjMaskingTask");
			Constructor constructor = clazz.getConstructor(ThreadPool.class, Task.class,
					Users.class, String.class,Boolean.class,AutoDsdTask.class);
			//(ThreadPool pool, Task task, Users users,String realPath,Boolean flag)
			AutoDbToFileTask db = (AutoDbToFileTask) constructor.newInstance(pool,task, users, realPath,flag,autoTasks);
			db.start();
		} catch (Exception e) {
			msg.setSuccess(false);
			msg.setMsg("加载目标驱动出错");
			e.printStackTrace();
		//	TaskManager.updateTaskStatus(task.getId(), 5);
			logger.error("启动脱敏任务加载目标驱动出错!");
		}
		return msg;
		/*//1.导入excel导数单
		logger.info("开始导入导数单！");
		//1.1.创建手工配置(多个)
		logger.info("开始创建手工配置！");
		//1.2.导入excel到手工配置
		logger.info("开始导入excel到手工配置！");
		//2.脱敏任务执行
		logger.info("开始脱敏任务执行！");
		//2.1创建脱敏任务
		logger.info("开始创建脱敏任务！");
		//2.2任务预处理
		logger.info("开始任务预处理！");
		//2.3执行任务
		logger.info("开始执行任务！");
		*/
	}
	
	
	
	
	public synchronized  TaskMsg startAutoDownLoadTask(Task task, Users users,
			SourceTargetDef sourceDef, SourceTargetDef targetDef,
			String realPath,Boolean flag,AutoDsdDownLoadTask autoDsdDownLoadTask) {
		TaskMsg msg = new TaskMsg();
		msg.setSuccess(true);
		msg.setMsg("启动任务成功,任务正在处理中");// 设置默认信息
		// 2.创建线程池
		ThreadPool pool = null;// 脱敏线程池
		//pool = taskMap.get(task.getId());// 脱敏线程池
		pool = new ThreadPool(1);
	//	taskMap.put(task.getId(), pool);
		try {
			Class clazz = null;
			clazz = Class.forName("com.core.mask.AutoBjDownLoadTask");
			Constructor constructor = clazz.getConstructor(ThreadPool.class, Task.class,
					Users.class, String.class,Boolean.class,AutoDsdDownLoadTask.class);
			//(ThreadPool pool, Task task, Users users,String realPath,Boolean flag)
			AutoDownLoadTask db = (AutoDownLoadTask) constructor.newInstance(pool,task, users, realPath,flag,autoDsdDownLoadTask);
			db.start();
		} catch (Exception e) {
			msg.setSuccess(false);
			msg.setMsg("加载目标驱动出错");
			e.printStackTrace();
		//	TaskManager.updateTaskStatus(task.getId(), 5);
			logger.error("启动脱敏任务加载目标驱动出错!");
		}
		return msg;
		/*//1.导入excel导数单
		logger.info("开始导入导数单！");
		//1.1.创建手工配置(多个)
		logger.info("开始创建手工配置！");
		//1.2.导入excel到手工配置
		logger.info("开始导入excel到手工配置！");
		//2.脱敏任务执行
		logger.info("开始脱敏任务执行！");
		//2.1创建脱敏任务
		logger.info("开始创建脱敏任务！");
		//2.2任务预处理
		logger.info("开始任务预处理！");
		//2.3执行任务
		logger.info("开始执行任务！");
		*/
	}
	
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
	public synchronized  TaskMsg startTask(Task task, Users users,
			SourceTargetDef sourceDef, SourceTargetDef targetDef,
			String realPath,Boolean flag) {
		
		ParametersMapper parameterMapper= (ParametersMapper) SpringUtil.getBean("parametersMapper");
		String isZXYH =  parameterMapper.getValueByCode("isZXYH");
		if(isZXYH!=null&&!isZXYH.equalsIgnoreCase("")){
			if(isZXYH.equalsIgnoreCase("Y")){
				//中信银行
				Constant.isZXYH=true;
			}else{
				Constant.isZXYH=false;
			}
		}

		TaskMsg msg = new TaskMsg();
		msg.setSuccess(true);
		msg.setMsg("启动任务成功,任务正在处理中");// 设置默认信息

		// 1.检查状态是否可以启动
		// 状态：0初始化；1.预处理中;2预处理完成;3执行中；4成功；5失败；6暂停；7停止；8禁用；9完成
		if (0 == task.getStatus()) {
			msg.setSuccess(false);
			msg.setMsg("该任务不能执行,请先预处理");
			return msg;
		}
		if (1 == task.getStatus()) {
			msg.setSuccess(false);
			msg.setMsg("该任务不能执行,任务在预处理中");
			return msg;
		}
		if(!flag){
			//命令行脱敏，不用管任务的状态
			if(!is_commandline_masking){
				if (3 == task.getStatus()) {
					msg.setSuccess(false);
					msg.setMsg("该任务不能执行,任务在执行中");
					return msg;
				}
			}
		}
		//集群环境，有可能部署部署地址不相同，realPath 的值不相同
		if("Y".equals(task.getRunMode())) {
					realPath=new File(TaskManager.class.getResource("/").getFile()).getParentFile().getParent();
		}
		// 2.创建线程池
		ThreadPool pool = null;// 脱敏线程池
		ThreadPool copyTaskPool = null;// 本地脱敏需要的复制线程池
		if (("LOCALDB".equalsIgnoreCase(task.getTaskType()) && !"SYBASE".equalsIgnoreCase(sourceDef.getDataBase())) 
				//|| "HIVE".equalsIgnoreCase(sourceDef.getDataBase())
		     ) {// 本地脱敏 2个线程池
			if (null != taskMap.get(task.getId())
					&& null != taskMap.get(task.getId() + "_1")) {
				pool = taskMap.get(task.getId());// 脱敏线程池
				copyTaskPool = taskMap.get(task.getId() + "_1");// 本地脱敏的复制线程池
				
				PausableThreadPoolExecutor executor = (null != pool ? pool.pausableThreadPool : null) ;
				PausableThreadPoolExecutor localTaskExecutor = (null != copyTaskPool ? copyTaskPool.pausableThreadPool : null) ;
				
				
				boolean exePauseState = (null == executor ?false:executor.getPauseState());
				boolean localExePauseState = (null == localTaskExecutor?false:localTaskExecutor.getPauseState());
				
				/*try{
					executor.getPauseState();
				}catch(Exception e){
					System.out.println("executor 为null");
					e.printStackTrace();
				}
				try{
					localTaskExecutor.getPauseState();
				}catch(Exception e){
					System.out.println("localTaskExecutor 为null");
					e.printStackTrace();
				}
				try{
					isPauseStatus(task.getId());
				}catch(Exception e){
					System.out.println("isPauseStatus 为null");
					e.printStackTrace();
				}*/
				
				if (exePauseState && localExePauseState && isPauseStatus(task.getId()) ) {
					localTaskExecutor.resume();
					executor.resume();
					TaskManager.updateTaskStatus(task.getId(), 3);// 3=执行中
					msg.setSuccess(true);
					msg.setMsg("任务开始继续执行");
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

					taskMap.put(task.getId(), pool);
					taskMap.put(task.getId() + "_1", copyTaskPool);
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

				taskMap.put(task.getId(), pool);
				taskMap.put(task.getId() + "_1", copyTaskPool);
			}
		}
		//GP HDP 落地脱敏
		// GP 高级模式为落文件
		else if ("GREENPLUM".equalsIgnoreCase(sourceDef.getDataBase())
			//	&&"1".endsWith(ParamUtil.getParamValue("GP_MASK_TYPE"))
				|| "HIVE".equalsIgnoreCase(sourceDef.getDataBase())
				|| "HIVE_XH".equalsIgnoreCase(sourceDef.getDataBase()) ){// 本地脱敏 2个线程池
			Integer	copy_thread_num=1;
			if("GREENPLUM".equalsIgnoreCase(sourceDef.getDataBase())){
				 copy_thread_num = Integer.valueOf(ParamUtil.getParamValue("GP_COPY_THREAD_NUM"));
			}else{
				 copy_thread_num = Integer.valueOf(ParamUtil.getParamValue("HIVE_COPY_THREAD_NUM"));
			}
			
			// 本地脱敏 2个线程池
			if (null != taskMap.get(task.getId())
					&& null != taskMap.get(task.getId() + "_1")) {
				pool = taskMap.get(task.getId());// 脱敏线程池
				copyTaskPool = taskMap.get(task.getId() + "_1");// 本地脱敏的复制线程池
				PausableThreadPoolExecutor executor = pool.pausableThreadPool;
				PausableThreadPoolExecutor localTaskExecutor = copyTaskPool.pausableThreadPool;
				
				boolean exePauseState = (null == executor ?false:executor.getPauseState());
				boolean localExePauseState = (null == localTaskExecutor?false:localTaskExecutor.getPauseState());
				
				try{
					executor.getPauseState();
				}catch(Exception e){
					
					logger.error("executor 为null");
					e.printStackTrace();
				}
				try{
					localTaskExecutor.getPauseState();
				}catch(Exception e){
					logger.error("localTaskExecutor 为null");
					e.printStackTrace();
				}
				try{
					isPauseStatus(task.getId());
				}catch(Exception e){
					System.out.println("isPauseStatus 为null");
					e.printStackTrace();
				}
				
				if (exePauseState && localExePauseState && isPauseStatus(task.getId()) ) {
					localTaskExecutor.resume();
					executor.resume();
					TaskManager.updateTaskStatus(task.getId(), 3);// 3=执行中
					msg.setSuccess(true);
					msg.setMsg("任务开始继续执行");
					return msg;
				} else {
					
					if(null != pool){pool.destroyPool();taskMap.remove(task.getId());}
					if(null != copyTaskPool){copyTaskPool.destroyPool();taskMap.remove(task.getId() + "_1");}
					
					int copy_threadcount = 0;
					int mask_threadcount = 0;

					if (task.getThreadCount() <= 1) {
						copy_threadcount = 1;
						mask_threadcount = 1;
					}
					else if (task.getThreadCount()>1&&task.getThreadCount()>copy_thread_num) {
						copy_threadcount = copy_thread_num;
						mask_threadcount = task.getThreadCount()-copy_thread_num;
					}else{
						copy_threadcount = 1;
						mask_threadcount = task.getThreadCount()-1;
					}
					logger.info("总线程个数："+task.getThreadCount()+" 落文件线程个数："+copy_threadcount+" 脱敏线程个数："+mask_threadcount);
					
					copyTaskPool = new ThreadPool(copy_threadcount);
					pool = new ThreadPool(mask_threadcount);

					taskMap.put(task.getId(), pool);
					taskMap.put(task.getId() + "_1", copyTaskPool);
				}
			} else {
				int copy_threadcount = 0;
				int mask_threadcount = 0;

				if (task.getThreadCount() <= 1) {
					copy_threadcount = 1;
					mask_threadcount = 1;
				}else if (task.getThreadCount()>1&&task.getThreadCount()>copy_thread_num) {
					copy_threadcount = copy_thread_num;
					mask_threadcount = task.getThreadCount()-copy_thread_num;
				}else{
					copy_threadcount = 1;
					mask_threadcount = task.getThreadCount()-1;
				}
				logger.info("总线程个数："+task.getThreadCount()+" 落文件线程个数："+copy_threadcount+" 脱敏线程个数："+mask_threadcount);
				copyTaskPool = new ThreadPool(copy_threadcount);
				pool = new ThreadPool(mask_threadcount);

				taskMap.put(task.getId(), pool);
				taskMap.put(task.getId() + "_1", copyTaskPool);
			}
		
		}
		else {
			if (null != taskMap.get(task.getId())) {
				pool = taskMap.get(task.getId());
				PausableThreadPoolExecutor executor = pool.pausableThreadPool;
				// 暂停后可以继续执行
				if (executor.getPauseState() && isPauseStatus(task.getId())) {
					executor.resume();
					TaskManager.updateTaskStatus(task.getId(), 3);// 3=执行中
					msg.setSuccess(true);
					msg.setMsg("任务开始继续执行");
					return msg;
				} else {

					pool = new ThreadPool(task.getThreadCount());
					taskMap.put(task.getId(), pool);
				}
			} else {
				pool = new ThreadPool(task.getThreadCount());
				taskMap.put(task.getId(), pool);
			}
		}

		
		
		//更新任务状态为执行中
		TaskManager.updateTaskStatus(task.getId(), 3);// 3=执行中
		
		
		// 3.加载脱敏驱动
		if (ContantsUtils.MASKING_TYPE_DB_TO_DB.equalsIgnoreCase(task
				.getTaskType())) {//库到库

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
					clazz = Class.forName("com.oracle.mask.OracleToOracleTask");
				} else if ("db2".equalsIgnoreCase(source_database)
						&& "db2".equalsIgnoreCase(target_database)) {
					clazz = Class.forName("com.db2.mask.Db2ToDb2Task");
				} else if ("DB2DPF".equalsIgnoreCase(source_database)
						&& "DB2DPF".equalsIgnoreCase(target_database)) {
					clazz = Class.forName("com.db2dpf.mask.DB2DPFTask");
				}else if("GREENPLUM".equalsIgnoreCase(source_database)
						&& "GREENPLUM".equalsIgnoreCase(target_database)){
				//	if("0".endsWith(ParamUtil.getParamValue("GP_MASK_TYPE"))){
						//管道脱敏
				//		clazz=Class.forName("com.greenplum.mask.dbtodb.GpToGpTask");	
				//	}else{
						//落地脱敏
						//clazz=Class.forName("com.greenplum.advancedMask.GpToGpTask");
				    	 //gpfdist 脱敏
					if("0".equals(ParamUtil.getParamValue("GP_MASK_TYPE"))) {
						clazz=Class.forName("com.greenplum.advancedMask.GpToGpTask");
					}else {
						clazz=Class.forName("com.greenplum.gpfdist.GpToGpTask"); 
					}
				    	
						Constructor constructor = clazz.getConstructor(ThreadPool.class,ThreadPool.class, Task.class,
								Users.class, String.class,Boolean.class);
						DbToDbTask db = (DbToDbTask) constructor.newInstance(copyTaskPool,pool,task, users, realPath,flag);
						db.start();
						msg.setSuccess(true);
						msg.setMsg("启动成功");
						return msg;
				//	}
				}else if("AS400".equalsIgnoreCase(source_database)
						&& "AS400".equalsIgnoreCase(target_database)){
					clazz=Class.forName("com.as400.mask.dbtodb.As400toAs400Task");
				}else if("BM".equalsIgnoreCase(source_database)
						&& "BM".equalsIgnoreCase(target_database)){
					clazz=Class.forName("com.bm.mask.ZosToZosTask");
				}else if("MYSQL".equalsIgnoreCase(source_database)
						&& "MYSQL".equalsIgnoreCase(target_database)){
					clazz=Class.forName("com.mysql.mask.MysqlToMysqlTask");
				}else if("POSTGRESQL".equalsIgnoreCase(source_database)
						&& "POSTGRESQL".equalsIgnoreCase(target_database)){
					clazz=Class.forName("com.postgresql.mask.PostgresqlToPostgresqlTask");
				}else if("SQLSERVER".equalsIgnoreCase(source_database)
						&& "SQLSERVER".equalsIgnoreCase(target_database)){
					clazz=Class.forName("com.sqlserver.mask.SqlserverToSqlserverTask");
				}else if("INFORMIX".equalsIgnoreCase(source_database)
						&& "INFORMIX".equalsIgnoreCase(target_database)){
						clazz=Class.forName("com.informix.mask.informixtoinformix.InformixtoInformixTask");
				}else if("SYBASE".equalsIgnoreCase(source_database)
						&& "SYBASE".equalsIgnoreCase(target_database)){
					clazz = Class.forName("com.sybase.mask.dbtodb.SybaseToSybaseTask");
				}else if("GBASE".equalsIgnoreCase(source_database)
						&& "GBASE".equalsIgnoreCase(target_database)){
					clazz=Class.forName("com.gbase.mask.GbaseToGbaseTask");
			}else if (("hive".equalsIgnoreCase(source_database)&& "hive".equalsIgnoreCase(target_database))
					||("hive_xh".equalsIgnoreCase(source_database)&& "hive_xh".equalsIgnoreCase(target_database))
						) {
					//clazz=Class.forName("com.hive.mask.HiveToHiveMultiTask");
					String YUNNANMOBILE =  ParamUtil.getParamValue("YUNNANMOBILE");
					if(null != YUNNANMOBILE && "Y".equals(YUNNANMOBILE.trim())){//云南移动
						clazz=Class.forName("com.hive_client.mask.HiveClientToHiveTask");
					}
					else{
						clazz=Class.forName("com.hive.mask.HdpToHdpTask");
					}
					Constructor constructor = clazz.getConstructor(ThreadPool.class,ThreadPool.class, Task.class,
							Users.class, String.class,Boolean.class);
					DbToDbTask db = (DbToDbTask) constructor.newInstance(copyTaskPool,pool,task, users, realPath,flag);
			        db.start();
					msg.setSuccess(true);
					msg.setMsg("启动成功");
					return msg;
				}else if ("hive_xh".equalsIgnoreCase(source_database)&& "hive_xh".equalsIgnoreCase(target_database)) {
					clazz = Class.forName("com.hive_xh.mask.XhToXhHiveTask");
					Constructor constructor = clazz.getConstructor(ThreadPool.class,ThreadPool.class, Task.class,
							Users.class, String.class,Boolean.class);
					DbToDbTask db = (DbToDbTask) constructor.newInstance(copyTaskPool,pool,task, users, realPath,flag);
			        db.start();
					msg.setSuccess(true);
					msg.setMsg("启动成功");
					return msg;
					
				}else if("Teradata".equalsIgnoreCase(source_database)
						&& "Teradata".equalsIgnoreCase(target_database)){
					clazz = Class.forName("com.teradata.mask.db2db.TeradatatoTeradataTask");
				}else if("DM".equalsIgnoreCase(source_database)
						&& "DM".equalsIgnoreCase(target_database)){
					clazz = Class.forName("com.dm.mask.db2db.DmtoDmTask");
				}else if("MongoDB".equalsIgnoreCase(source_database)
						&& "MongoDB".equalsIgnoreCase(target_database)){
					clazz = Class.forName("com.mongodb.mask.MongoDBToMongoDBTask");
				}else if("HBASE".equalsIgnoreCase(source_database)
						&& "HBASE".equalsIgnoreCase(target_database)){
					clazz = Class.forName("com.hbase.mask.HbaseToHbaseTask");
				}else if("KINGBASE".equalsIgnoreCase(source_database)
						&& "KINGBASE".equalsIgnoreCase(target_database)){
					clazz = Class.forName("com.kingbase.mask.db2db.KingBaseToKingBaseTask");
				}else if("CIRRODATA".equalsIgnoreCase(source_database)
						&& "CIRRODATA".equalsIgnoreCase(target_database)){
					clazz = Class.forName("com.cirrodata.mask.db2db.CirroDataToCirroDataTask");
				}
				
				Constructor constructor = clazz
						.getConstructor(ThreadPool.class, Task.class,
								Users.class, String.class,Boolean.class);
				DbToDbTask db = (DbToDbTask) constructor.newInstance(pool,
						task, users, realPath,flag);
				db.start();
			} catch (Exception e) {
				msg.setSuccess(false);
				msg.setMsg("加载目标驱动出错");
				e.printStackTrace();
			}

		}
		// 库到文件脱敏
		else if (ContantsUtils.MASKING_TYPE_DB_TO_FILE.equalsIgnoreCase(task
				.getTaskType())) {
			String source_database = sourceDef.getDataBase();
			String target_file = targetDef.getFileHeader();
			logger.debug("脱敏库源类型:" + source_database + "；脱敏库目标类型:"
					+ target_file);
			//是否按导数单列导数：attribute8 Y是，N否
			boolean dsdTag =  (null!=task.getAttribute8() && task.getAttribute8().equals("Y")?true:false);
			try {
				Class clazz = null;
				if ("ORACLE".equalsIgnoreCase(source_database)) {
					if("SFTP".equals(targetDef.getMediaType())){
						clazz=Class.forName("com.oracle.mask.oracle2sftpfile.OracleToSftpFileTask");
					}else{
						if(dsdTag){
							clazz = Class.forName("com.oracle.mask.oracle2file.OracleToFileDsdTask");
						}else{
							clazz = Class.forName("com.oracle.mask.oracle2file.OracleToFileTask");
						}
					}
				}else if ("DB2".equalsIgnoreCase(source_database)) {
					if("SFTP".equals(targetDef.getMediaType())){
						clazz=Class.forName("com.db2.mask.db2sftpfile.DB2ToSftpFileTask");
					}else{
						clazz = Class.forName("com.db2.mask.db2tofile.Db2ToFileTask");
					}
				}else if ("DB2DPF".equalsIgnoreCase(source_database)) {
					if("SFTP".equals(targetDef.getMediaType())){
						clazz=Class.forName("com.db2dpf.mask.db2sftpfile.DB2ToSftpFileTask");
					}else{
						clazz = Class.forName("com.db2dpf.mask.db2tofile.PartationDb2ToFileTask");
					}
				}else if("GREENPLUM".equalsIgnoreCase(source_database)){
					if(dsdTag){
						clazz=Class.forName("com.greenplum.mask.dbtofile.GpToFileDsdTask2");
					}else{
						clazz=Class.forName("com.greenplum.mask.dbtofile.GpToFileTask2");
					}
				//	clazz=Class.forName("com.postgresql.mask.postgresqltofile.PostgresqlToFileTask");
				}else if("AS400".equalsIgnoreCase(source_database)){
					if(dsdTag){
						clazz=Class.forName("com.as400.mask.dbtofile.As400toFileDsdTask");
					}else{
						clazz=Class.forName("com.as400.mask.dbtofile.As400toFileTask");
					}
				}else if("INFORMIX".equalsIgnoreCase(source_database)){
					clazz = Class.forName("com.informix.mask.informix2file.InformixToFileTask");
				}else if("MYSQL".equalsIgnoreCase(source_database)){
					if(dsdTag){
						clazz = Class.forName("com.mysql.mask.db2file.MysqlToFileDsdTask");
					}else{
						clazz = Class.forName("com.mysql.mask.db2file.MysqlToFileTask");
					}

				}else if("TiDB".equalsIgnoreCase(source_database)){
					if(dsdTag){
						clazz = Class.forName("com.tidb.mask.db2file.TiDBToFileDsdTask");
					}else{
						clazz = Class.forName("com.tidb.mask.db2file.TiDBToFileTask");
					}
				}else if("SQLSERVER".equalsIgnoreCase(source_database)){
					if(dsdTag){
						clazz = Class.forName("com.sqlserver.mask.db2file.SqlserverToFileDsdTask");
					}else{
						clazz = Class.forName("com.sqlserver.mask.db2file.SqlserverToFileTask");
					}

				}else if("POSTGRESQL".equalsIgnoreCase(source_database)){
					clazz = Class.forName("com.postgresql.mask.postgresqltofile.PostgresqlToFileTask");
				}else if("SYBASE".equalsIgnoreCase(source_database)){
					clazz = Class.forName("com.sybase.mask.dbtofile.SybaseToFileTask");
				}else if("HIVE".equalsIgnoreCase(source_database)){
					clazz = Class.forName("com.hive.dbtofile.mask.HdpHiveToFileTask");
					String YUNNANMOBILE =  ParamUtil.getParamValue("YUNNANMOBILE");
					if(null != YUNNANMOBILE && "Y".equals(YUNNANMOBILE.trim())){//云南移动
						clazz=Class.forName("com.hive_client.dbtofile.mask.HdpClientHiveToFileTask");
					}
					Constructor constructor = clazz.getConstructor(ThreadPool.class,ThreadPool.class, Task.class,
							Users.class, String.class,Boolean.class);
					DbToFileTask db = (DbToFileTask) constructor.newInstance(copyTaskPool,pool,task, users, realPath,flag);
			        db.start();
					msg.setSuccess(true);
					msg.setMsg("启动成功");
					return msg;
				}else if("HIVE_XH".equalsIgnoreCase(source_database)){
					clazz = Class.forName("com.hive_xh.mask.HiveXhToFileTask");
				}else if("GBASE".equalsIgnoreCase(source_database)){
					clazz = Class.forName("com.gbase.mask.db2file.GbaseToFileTask");
				}else if("Teradata".equalsIgnoreCase(source_database)){
					clazz = Class.forName("com.teradata.mask.db2file.TeradataToFileTask");
				}else if("BM".equalsIgnoreCase(source_database)){
					clazz=Class.forName("com.bm.mask.dbtofile.ZosToFileTask");
				}else if("DM".equalsIgnoreCase(source_database)){
					clazz=Class.forName("com.dm.mask.db2file.DMToFileTask");
				}else if("MongoDB".equalsIgnoreCase(source_database)){
					clazz=Class.forName("com.mongodb.mask.mongodbtofile.MongoDBToFileTask");
				}else if("HBASE".equalsIgnoreCase(source_database)){
					clazz = Class.forName("com.hbase.mask.HbaseToFileTask");
				}else if("CIRRODATA".equalsIgnoreCase(source_database)){
					if(dsdTag){
						clazz = Class.forName("com.cirrodata.mask.db2file.CirroDataToFileDsdTask");
					}else{
						clazz = Class.forName("com.cirrodata.mask.db2file.CirroDataToFileTask");
					}

				}else if("OBMYSQL".equalsIgnoreCase(source_database)){
					if(dsdTag){
						clazz = Class.forName("com.oceanbasemysql.mask.db2file.OBMysqlToFileDsdTask");
					}else{
						clazz = Class.forName("com.oceanbasemysql.mask.db2file.OBMysqlToFileTask");
					}

				}else if("OBORACLE".equalsIgnoreCase(source_database)){
					if(dsdTag){
						clazz = Class.forName("com.oceanbaseoracle.mask.oboracle2file.OBOracleToFileDsdTask");
					}else{
						clazz = Class.forName("com.oceanbaseoracle.mask.oboracle2file.OBOracleToFileTask");
					}

				}
				Constructor constructor = clazz.getConstructor(ThreadPool.class, Task.class,
						Users.class, String.class,Boolean.class);
				//(ThreadPool pool, Task task, Users users,String realPath,Boolean flag)
				DbToFileTask db = (DbToFileTask) constructor.newInstance(pool,task, users, realPath,flag);
				db.start();
				
			} catch (Exception e) {
				msg.setSuccess(false);
				msg.setMsg("加载目标驱动出错");
				e.printStackTrace();
				TaskManager.updateTaskStatus(task.getId(), 5);
				logger.error("启动脱敏任务加载目标驱动出错!");
			}
		}
		// 文件到库脱敏
		else if (ContantsUtils.MASKING_TYPE_FILE_TO_DB.equalsIgnoreCase(task
				.getTaskType())) {
				String target_database = targetDef.getDataBase();
				try {
					Class clazz = null;
					if ("oracle".equalsIgnoreCase(target_database)) {
						//oracle dump 文件入库
						if("D".equals(sourceDef.getFileHeader())) {
							clazz = Class.forName("com.oracledump.mask.OracleDumpToOracleTask");	
						}else {
							clazz = Class.forName("com.oracle.mask.filetooracle.FileToOracleTask");	
						}
					
					}else if("db2".equalsIgnoreCase(target_database)){
						clazz = Class.forName("com.db2.mask.filetodb2.FileToDB2Task");
					}else if("informix".equalsIgnoreCase(target_database)){
						
						String INFORMIXLARGEFILE2DB = ParamUtil.getParamValue("INFORMIXLARGEFILE2DB"); 
						
						if(null != INFORMIXLARGEFILE2DB && "Y".equals(INFORMIXLARGEFILE2DB)){
							clazz = Class.forName("com.informix.mask.largefile2informix.LargeFileMask2InformixByLoadTask");		
						}else{
							clazz = Class.forName("com.informix.mask.file2informix.FileToInformixTask");	
						}
					}else if("mysql".equalsIgnoreCase(target_database)){
						clazz = Class.forName("com.mysql.mask.file2db.FileToMysqlTask");
					}else if("gbase".equalsIgnoreCase(target_database)){
						clazz = Class.forName("com.gbase.mask.file2db.FileToGbaseTask");
					}else if("sqlserver".equalsIgnoreCase(target_database)){
						clazz = Class.forName("com.sqlserver.mask.file2db.FileToSqlserverTask");
					}else if("teradata".equalsIgnoreCase(target_database)){
						clazz = Class.forName("com.teradata.mask.file2db.FileToTeradataTask");
					}else if("MongoDB".equalsIgnoreCase(target_database)){
						clazz = Class.forName("com.mongodb.mask.filetomongodb.FileToMongoDBTask");
					}else if("SYBASE".equalsIgnoreCase(target_database)){
						clazz = Class.forName("com.sybase.mask.filetodb.FileToSybaseTask");
					}else if("DB2DPF".equalsIgnoreCase(target_database)){
						clazz = Class.forName("com.db2dpf.mask.file2db.FileToDB2DPFTask");
					}else if("AS400".equalsIgnoreCase(target_database)){
						clazz = Class.forName("com.as400.mask.filetodb.FileToAs400Task");
					}else{
						msg.setSuccess(false);
						msg.setMsg("暂不支持该数据！" );
						return msg;
					}
					Constructor constructor = clazz.getConstructor(ThreadPool.class, Task.class,
							Users.class, String.class,Boolean.class);
					FileToDbTask df = (FileToDbTask) constructor.newInstance(
							pool,task, users, realPath,flag);
					df.start();
				} catch (Exception e) {
					e.printStackTrace();
					msg.setSuccess(false);
					msg.setMsg("加载目标驱动出错:" + e.getMessage());
					return msg;

				}


		}
		// 文件到文件脱敏
		else if (ContantsUtils.MASKING_TYPE_FILE_TO_FILE.equalsIgnoreCase(task
				.getTaskType())||ContantsUtils.MASKING_TYPE_HDFS_TO_HDFS.equalsIgnoreCase(task
						.getTaskType())) {
//			
//			try {
//				//发送文件脱敏正在执行短信
//				TaskMapper taskMapper = (TaskMapper) SpringUtil.getBean("taskMapper");
//				ZxBaseInfoMapper zxBaseInfoMapper = (ZxBaseInfoMapper) SpringUtil.getBean("zxBaseInfoMapper");
//				List<Map<String,String>> listMap =taskMapper.getScanResAttrByTaskId(task.getId());
//				
//					if(null!=listMap && listMap.size()>=1){
//						logger.info(">>>> null!=listMap.get(0)==:"+( null!=listMap.get(0)));
//						if( null!=listMap.get(0)){
//							String attribute1 = listMap.get(0).get("ATTRIBUTE1");
//							ZxBaseInfo zxBaseInfo = zxBaseInfoMapper.selectByPrimaryKey(attribute1.split(",")[1]);
//							String taskNo = zxBaseInfo.getTaskNo();
//							//发送短信
//							String smsContact =  Messages.getString("sms.mobile");			
//							if(smsContact != null && taskNo!=null){
//								String smsContent = Messages.getString("sms.ZxFileToFileRun");
//								smsContent = smsContent.replace("taskNo", taskNo);				
//								  String smsContactArr[] = smsContact.split(",");
//								  for(int i=0;i<smsContactArr.length;i++){
//										SocketUtil.sendSms(smsContactArr[i], smsContent);
//								  }
//							}
//						}
//						
//					}
//					
//				
//				
//			} catch (IOException e1) {
//				e1.printStackTrace();
//			}			
			try {
				
				Class clazz =null;
				
				if("SFTP".equals(sourceDef.getMediaType())){
					clazz = Class.forName("com.sftpfile.mask.SftpFileToFileTask");
				}else if("HDFS".equals(sourceDef.getMediaType())){
					clazz = Class.forName("com.hdfs.mask.HdfsToHdfsTask");
				}else if("FILE".equals(sourceDef.getMediaType())&&
						"D".equals(sourceDef.getFileHeader())){
					clazz = Class.forName("com.oracledump.mask.OracleDumpToOracleDumpTask");	
				}else{
					clazz = Class.forName("com.file.mask.FileToFileTask");	
				}				
				
				// TaskThreadPool pool,Task task,Users users,SourceTargetDef
				// sourceDef,SourceTargetDef targetDef
				Constructor constructor = clazz.getConstructor(
						ThreadPool.class, Task.class, Users.class,
						SourceTargetDef.class, SourceTargetDef.class,
						String.class,Boolean.class);

				AbstractFileToFileTask df = (AbstractFileToFileTask) constructor
						.newInstance(pool, task, users, sourceDef, targetDef,
								realPath,flag);
				df.start();
			} catch (Exception e) {
				e.printStackTrace();
				msg.setSuccess(false);
				msg.setMsg("加载目标驱动出错:" + e.getMessage());
				return msg;
			}
		}
		// 本地脱敏
		else if (ContantsUtils.MASKING_TYPE_LOCALDB.equalsIgnoreCase(task
				.getTaskType())) {
			String source_database = sourceDef.getDataBase();
			Class clazz = null;

			try {
				if ("oracle".equalsIgnoreCase(source_database)) {
					//clazz = Class.forName("com.oracle.mask.OracleLocalTask");
					clazz = Class.forName("com.oracle.mask.oraclelocal.OracleLocalDBTask");
				} else if ("db2".equalsIgnoreCase(source_database)) {
					//clazz = Class.forName("com.db2.mask.DB2LocalTask");
					clazz = Class.forName("com.db2.mask.db2local.DB2LocalDBTask");
				}else if("AS400".equalsIgnoreCase(source_database)){
					clazz=Class.forName("com.as400.mask.local.AS400LocalTask");
				}else if("INFORMIX".equalsIgnoreCase(source_database)){
					clazz=Class.forName("com.informix.mask.informixlocal.InformixLocalDBTask");
				}else if("MYSQL".equalsIgnoreCase(source_database)){
					clazz=Class.forName("com.mysql.mask.mysqllocal.MysqlLocalDBTask");
				}else if("POSTGRESQL".equalsIgnoreCase(source_database)){
					clazz=Class.forName("com.postgresql.mask.postgresqllocal.PostgresqlLocalTask");
				}else if("SQLSERVER".equalsIgnoreCase(source_database)){
					clazz=Class.forName("com.sqlserver.mask.sqlserverlocal.SqlserverLocalDBTask");
				}else if("GBASE".equalsIgnoreCase(source_database)){
					clazz=Class.forName("com.gbase.mask.gbaselocal.GbaseLocalDBTask");
				}else if("GREENPLUM".equalsIgnoreCase(source_database)){
					clazz=Class.forName("com.greenplum.mask.dblocal.GpLocalTask");
				}else if("SYBASE".equalsIgnoreCase(source_database)){
					clazz=Class.forName("com.sybase.mask.dblocal.SybaseLocalTask");
					Constructor constructor = clazz.getConstructor(
							ThreadPool.class, Task.class,
							Users.class, String.class,Boolean.class);
					DbToDbTask df = (DbToDbTask) constructor.newInstance(
							pool, task, users, realPath,flag);
					df.start();
					return msg;
				}else if("DB2DPF".equalsIgnoreCase(source_database)){
					clazz=Class.forName("com.db2dpf.mask.db2local.DB2DPFLocalDBTask");
				}else if("TERADATA".equalsIgnoreCase(source_database)){
					clazz = Class.forName("com.teradata.mask.dblocal.TeradataLocalDBTask");
				}else if("DM".equalsIgnoreCase(source_database)){
					clazz = Class.forName("com.dm.mask.dmlocal.DMLocalDBTask");
				}else if("HIVE".equalsIgnoreCase(source_database)){
					clazz = Class.forName("com.hive.mask.local.HiveLocalTask");
				}
				Constructor constructor = clazz.getConstructor(
						ThreadPool.class, ThreadPool.class, Task.class,
						Users.class, String.class,Boolean.class);
				DbToDbTask df = (DbToDbTask) constructor.newInstance(
						copyTaskPool, pool, task, users, realPath,flag);
				df.start();

			} catch (Exception e) {
				e.printStackTrace();
				msg.setSuccess(false);
				msg.setMsg("加载目标驱动出错:" + e.getMessage());
				return msg;
			}
		}
		//库结构迁移
		else if (ContantsUtils.MASKING_TYPE_STRU_MIG.equalsIgnoreCase(task
				.getTaskType())) {
			DbStructureMapper ttrm = (DbStructureMapper)SpringUtil.getBean("dbStructureMapper");
			List<DbStructure> ttrmList = ttrm.getDbStructureById(task.getId());//获取启动任务
			if(ttrmList!=null){
				DbStructure ds = ttrmList.get(0);
				if(ds.getOptType().equalsIgnoreCase("DB_TO_DMP")) {
					String source_database = sourceDef.getDataBase();
					logger.debug(source_database+"类型数据库结构导出到dmp文件");
					Class clazz = null;
					try {
						if("ORACLE".equalsIgnoreCase(source_database)){
							clazz=Class.forName("com.structure.oracle.mask.OracleStruMigDmpTask");
						}
						Constructor constructor = clazz.getConstructor( 
								ThreadPool.class, Task.class,DbStructure.class,
								Users.class, String.class,Boolean.class);
						OracleStruMigDmpTask df = (OracleStruMigDmpTask) constructor.newInstance(
								pool, task, ds, users, realPath,flag);
						df.start();
					} catch (Exception e) {
						e.printStackTrace();
						msg.setSuccess(false);
						msg.setMsg("加载目标驱动出错:" + e.getMessage());
						return msg;
					}
				}else if(ds.getOptType().equalsIgnoreCase("DMP_TO_DB")){
					String target_database = targetDef.getDataBase();
					logger.debug("dmp文件导入到"+target_database+"类型数据库" );
					Class clazz = null;
					try {
						if("ORACLE".equalsIgnoreCase(target_database)){
							clazz=Class.forName("com.structure.oracle.mask.DmpStruMigOracleTask");
						}
						Constructor constructor = clazz.getConstructor(
								ThreadPool.class, Task.class,DbStructure.class,
								Users.class, String.class,Boolean.class);
						DmpStruMigOracleTask df = (DmpStruMigOracleTask) constructor.newInstance(
								pool, task,ds, users, realPath,flag);
						df.start();
					} catch (Exception e) {
						e.printStackTrace();
						msg.setSuccess(false);
						msg.setMsg("加载目标驱动出错:" + e.getMessage());
						return msg;
					}
				}else if(ds.getOptType().equalsIgnoreCase("DB_TO_FILE")) {//库结构导出到文件
					String source_database = sourceDef.getDataBase();
					logger.debug(source_database+"类型数据库结构导出到文本文件" );
					Class clazz = null;
					try {
						if("ORACLE".equalsIgnoreCase(source_database)){
							clazz=Class.forName("com.structure.oracle.mask.OracleStruMigFileTask");
						}else if("DB2".equalsIgnoreCase(source_database)){
							clazz=Class.forName("com.structure.db2.mask.DB2StruMigFileTask");
						}
						Constructor constructor = clazz.getConstructor( 
								ThreadPool.class, Task.class,DbStructure.class,
								Users.class, String.class,Boolean.class);
						DbStruMigFileTask df = (DbStruMigFileTask) constructor.newInstance(
								pool, task, ds, users, realPath,flag);
						df.start();
					} catch (Exception e) {
						e.printStackTrace();
						msg.setSuccess(false);
						msg.setMsg("加载目标驱动出错:" + e.getMessage());
						return msg;
					}
				}else if(ds.getOptType().equalsIgnoreCase("FILE_TO_DB")) {//文件库结构迁移到库
					String target_database = targetDef.getDataBase();
					logger.debug("库结构文本文件导入到"+target_database+"类型数据库" );
					Class clazz = null;
					try {
						if("ORACLE".equalsIgnoreCase(target_database)){
							clazz=Class.forName("com.structure.oracle.mask.FileStruMigOracleTask");
						}
						Constructor constructor = clazz.getConstructor(
								ThreadPool.class, Task.class,DbStructure.class,
								Users.class, String.class,Boolean.class);
						FileStruMigOracleTask df = (FileStruMigOracleTask) constructor.newInstance(
								pool, task,ds, users, realPath,flag);
						df.start();
					} catch (Exception e) {
						e.printStackTrace();
						msg.setSuccess(false);
						msg.setMsg("加载目标驱动出错:" + e.getMessage());
						return msg;
					}
				}else if(ds.getOptType().equalsIgnoreCase("DB_TO_DB")){//库结构直接迁移
					String source_database = sourceDef.getDataBase();
					String target_database = targetDef.getDataBase();
					logger.debug(source_database+"类型数据库结构迁移到" +target_database+ "类型数据库");
					Class clazz = null;
					try {
						if("ORACLE".equalsIgnoreCase(source_database)
								&& "ORACLE".equalsIgnoreCase(target_database)){
							clazz=Class.forName("com.structure.oracle.mask.OracleStruMigOracleTask");
						}
						Constructor constructor = clazz.getConstructor(
								ThreadPool.class, Task.class,DbStructure.class,
								Users.class, String.class,Boolean.class);
						OracleStruMigOracleTask df = (OracleStruMigOracleTask) constructor.newInstance(
								pool, task,ds, users, realPath,flag);
						df.start();
					} catch (Exception e) {
						e.printStackTrace();
						msg.setSuccess(false);
						msg.setMsg("加载目标驱动出错:" + e.getMessage());
						return msg;
					}
				} else {
					
				}
			}
			
			
		}
		return msg;

	}

	/**
	 * 暂停任务
	 * 
	 * @param task
	 * @return
	 */
	public synchronized static TaskMsg pauseTask(Task task) {
		TaskMsg msg = new TaskMsg();
		//获取源的对象
		SourceTargetDefMapper source = (SourceTargetDefMapper) SpringUtil.getBean("sourceTargetDefMapper");
		SourceTargetDef sourceDef = source.selectByPrimaryKey(task.getSourceId());
		
		if (("LOCALDB".equalsIgnoreCase(task.getTaskType()) && !"SYBASE".equalsIgnoreCase(sourceDef.getDataBase())) 
				|| "HIVE".equalsIgnoreCase(sourceDef.getDataBase())
				|| "GREENPLUM".equalsIgnoreCase(sourceDef.getDataBase())
		     ) {// 本地脱敏 2个线程池

			ThreadPool copyTaskPool = TaskManager.taskMap.get(task.getId()
					+ "_1");
			ThreadPool pool = TaskManager.taskMap.get(task.getId());

			if (null != pool && null != copyTaskPool) {
				PausableThreadPoolExecutor executor = pool.pausableThreadPool;
				PausableThreadPoolExecutor localTaskExecutor = copyTaskPool.pausableThreadPool;
				executor.pause();
				localTaskExecutor.pause();

				if (pool.pausableThreadPool.getPauseState()
						&& copyTaskPool.pausableThreadPool.getPauseState()) {
					TaskManager.updateTaskStatus(task.getId(), 6);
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
			ThreadPool pool = TaskManager.taskMap.get(task.getId());
			if (null != pool) {
				PausableThreadPoolExecutor executor = pool.pausableThreadPool;
				executor.pause();
				
				if (pool.pausableThreadPool.getPauseState()) {
					TaskManager.updateTaskStatus(task.getId(), 6);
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
	 * 停止任务
	 * 
	 * @param task
	 * @return
	 */
	public synchronized static TaskMsg stopTask(Task task) {
		TaskMsg msg = new TaskMsg();
		//获取源对象
		SourceTargetDefMapper source = (SourceTargetDefMapper) SpringUtil.getBean("sourceTargetDefMapper");
		SourceTargetDef sourceDef = source.selectByPrimaryKey(task.getSourceId());
		if (("LOCALDB".equalsIgnoreCase(task.getTaskType()) && !"SYBASE".equalsIgnoreCase(sourceDef.getDataBase())) 
				|| "HIVE".equalsIgnoreCase(sourceDef.getDataBase())
				|| "GREENPLUM".equalsIgnoreCase(sourceDef.getDataBase())
		     ) {// 本地脱敏 2个线程池
			ThreadPool pool = TaskManager.taskMap.get(task.getId());
			ThreadPool copyTaskPool = TaskManager.taskMap.get(task.getId()
					+ "_1");
			if (null != pool && null != copyTaskPool) {
				ThreadPoolExecutor executor = pool.pausableThreadPool;
				ThreadPoolExecutor localTaskExecutor = copyTaskPool.pausableThreadPool;

				executor.shutdownNow();
				localTaskExecutor.shutdownNow();

				// 销毁任务释放资源
				pool.IS_POOL_STOP = true;
				copyTaskPool.IS_POOL_STOP = true;

				while (true) {
					if (executor.isTerminated()
							|| localTaskExecutor.isTerminated()) {
						TaskManager.updateTaskStatus(task.getId(), 7);
						taskMap.remove(task.getId());
						taskMap.remove(task.getId() + "_1");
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
			ThreadPool pool = TaskManager.taskMap.get(task.getId());
			if (null != pool) {
				ThreadPoolExecutor executor = pool.pausableThreadPool;

				// 销毁任务释放资源
				executor.shutdownNow();
				pool.IS_POOL_STOP = true;

				while (true) {
					if (executor.isTerminated()) {
						TaskManager.updateTaskStatus(task.getId(), 7);
						taskMap.remove(task.getId());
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
	 * 重新执行
	 * 
	 * @param task
	 * @return
	 */
	public synchronized static TaskMsg restartTask(Task task, Users users,
			SourceTargetDef sourceDef, SourceTargetDef targetDef,
			String realPath) {
		stopTask(task);
		TaskManager taskManager = new TaskManager();
		taskManager.startTask(task, users, sourceDef, targetDef, realPath,true);
		TaskMsg msg = new TaskMsg();
		msg.setSuccess(true);
		msg.setMsg("任务开始重新执行");
		return msg;
	}

	/**
	 * 重新设置线程池大小
	 * 
	 * @param taskId
	 * @return
	 */
	public synchronized static TaskMsg resetThreadPoolSize(String taskId) {
		TaskMsg msg = new TaskMsg();
		msg.setSuccess(true);
		msg.setMsg("设置线程池大小成功");
		ThreadPool pool = taskMap.get(taskId);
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
	public static boolean isPauseStatus(String taskId) {
		TaskMapper tm = (TaskMapper) SpringUtil.getBean("taskMapper");
		// 状态：0初始化；1.预处理中;2预处理完成;3执行中；4成功；5失败；6暂停；7停止；8禁用；9完成
		Task task = tm.selectByPrimaryKey(taskId);
		if (6 == task.getStatus()) {
			return true;
		} else {
			return false;
		}

	}

	/**
	 * 更新任务任务开始时间
	 * 
	 * @param taskId,status
	 * @return boolean
	 */
	public static boolean updateTaskStartDate(String taskId, Date startDate) {
		TaskMapper tm = (TaskMapper) SpringUtil.getBean("taskMapper");
		Task task = new Task();
		task.setId(taskId);
		task.setStartDate(startDate);
		tm.updateByPrimaryKeySelective(task);
		return true;
	}
	
	/**
	 * 更新任务任务开始时间为空
	 * 
	 * @param taskId,status
	 * @return boolean
	 */
	public static boolean updateNullTaskStartDate(String taskId) {
		TaskMapper tm = (TaskMapper) SpringUtil.getBean("taskMapper");
		tm.updateNullTaskStartDate(taskId);
		return true;
	}
	
	/**
	 * 更新任务任务结束时间
	 * 
	 * @param taskId,status
	 * @return boolean
	 */
	public static boolean updateTaskEndDate(String taskId, Date endDate) {
		TaskMapper tm = (TaskMapper) SpringUtil.getBean("taskMapper");
		Task task = new Task();
		task.setId(taskId);
		task.setEndDate(endDate);
		tm.updateByPrimaryKeySelective(task);
		return true;
	}
	/**
	 * 根据任务的状态更新任务任务结束时间，若任务的状态为执行中，就不更新结束时间
	 * 
	 * @param taskId,status
	 * @return boolean
	 */
	public static void updateTaskEndDateBasedState(String taskId) {
		TaskMapper tm = (TaskMapper) SpringUtil.getBean("taskMapper");
		//执行中,不更新任务的结束时间
		Task	task=tm.selectByPrimaryKey(taskId);
		if(task.getStatus()!=TaskStatusContants.TASK_STATUS_RUNNING) {
			task.setEndDate(new Date());
			tm.updateByPrimaryKeySelective(task);
		}
	}
	/**
	 * 设置任务结束时间为空
	 * 
	 * @param taskId,status
	 * @return boolean
	 */
	public static boolean updateNullTaskEndDate(String taskId) {
		TaskMapper tm = (TaskMapper) SpringUtil.getBean("taskMapper");
		tm.updateNullTaskEndDate(taskId);
		return true;
	}

	/**
	 * 更新任务状态
	 * 
	 * @param taskId,status
	 * @return boolean
	 */
	public static boolean updateTaskStatus(String taskId, int status) {
		// 状态：0初始化；1.预处理中;2预处理完成;3执行中；4成功；5失败；6暂停；7停止；8禁用；9完成
		TaskMapper tm = (TaskMapper) SpringUtil.getBean("taskMapper");
		Task task = new Task();
		task.setId(taskId);
		//task.setStartDate(new Date());
		task.setStatus(status);
		tm.updateByPrimaryKeySelective(task);
		// 任务完成通知（邮件+短信）：由系统参数控制是否开启及触发状态，异常内部隔离
		TaskNotifyUtil.onTaskStatusChanged(taskId, status);
		return true;
	}

	public static boolean updateByNoError(String taskId, int status) {
		// 状态：0初始化；1.预处理中;2预处理完成;3执行中；4成功；5失败；6暂停；7停止；8禁用；9完成
		TaskMapper tm = (TaskMapper) SpringUtil.getBean("taskMapper");
		Task task = new Task();
		task.setId(taskId);
		task.setStatus(status);
		tm.updateByPrimaryKeySelective(task);
		return true;
	}


	/**
	 * @author tzl
	 * 
	 * 启动文件导入任务
	 */
	public synchronized static TaskMsg startFileImportTask(SourceTargetDef sourceDef, SourceTargetDef targetDef,
			FileImportBean fileImportBean) {

		TaskMsg msg = new TaskMsg();
		msg.setSuccess(true);
		msg.setMsg("文件导入到库启动成功!");// 设置默认信息

		// 创建线程池
		ThreadPool pool = null;// 导入线程池
		if (null != taskMap.get(sourceDef.getSourceTargetId())) {
			msg.setSuccess(false);
			msg.setMsg("文件正在导入!无法执行!");
			return msg;
		} else {
			pool = new ThreadPool(fileImportBean.getThreadCount());
			taskMap.put(sourceDef.getSourceTargetId(), pool);
		}

		// 文件导入
		try {
			Class clazz = null;
			if ("ORACLE".equalsIgnoreCase(targetDef.getDataBase())) {
				clazz = Class.forName("com.file.importtodb.oracle.FileImportToOracleTask");
			}else if("DB2".equalsIgnoreCase(targetDef.getDataBase())){
				clazz = Class.forName("com.file.importtodb.db2.FileImportToDB2Task");
			}else if("DB2DPF".equalsIgnoreCase(targetDef.getDataBase())){
				clazz = Class.forName("com.file.importtodb.db2.FileImportToDB2Task");
			}else if("INFORMIX".equalsIgnoreCase(targetDef.getDataBase())){
				clazz = Class.forName("com.file.importtodb.informix.FileImportToInformixTask");
			}else if("SQLSERVER".equalsIgnoreCase(targetDef.getDataBase())){
				clazz = Class.forName("com.file.importtodb.sqlserver.FileImportToSqlserverTask");
			}else if("MYSQL".equalsIgnoreCase(targetDef.getDataBase())){
				clazz = Class.forName("com.file.importtodb.mysql.FileImportToMysqlTask");
			}else if("GBASE".equalsIgnoreCase(targetDef.getDataBase())){
				clazz = Class.forName("com.file.importtodb.gbase.FileImportToGbaseTask");
			}else if("SYBASE".equalsIgnoreCase(targetDef.getDataBase())){
				clazz = Class.forName("com.file.importtodb.sybase.FileImportToSybaseTask");
			}else if("HIVE".equalsIgnoreCase(targetDef.getDataBase())){
				clazz = Class.forName("com.file.importtodb.hive.FileImportToHiveTask");
			}else if("MongoDB".equalsIgnoreCase(targetDef.getDataBase())){
				clazz = Class.forName("com.file.importtodb.mongodb.FileImportToMongoDBTask");
			}else if("AS400".equalsIgnoreCase(targetDef.getDataBase())){
				clazz = Class.forName("com.file.importtodb.as400.FileImportToAS400Task");
			}
			Constructor constructor = clazz.getConstructor(SourceTargetDef.class,
					SourceTargetDef.class,FileImportBean.class,ThreadPool.class);
			FileImportToDbTask importToDb = (FileImportToDbTask) constructor.newInstance(sourceDef,
					targetDef,fileImportBean,pool);
			importToDb.start();
		} catch (Exception e) {
			msg.setSuccess(false);
			msg.setMsg("加载目标驱动出错:" + e.getMessage());
			return msg;
		}
		return msg;

	}
	/**
	 * 启动任务
	 * @param sourceDef 源
	 * @param targetDef 目标
	 * @param task 任务
	 * @return
	 */
	public static TaskMsg startTask(SourceTargetDef sourceDef,
			SourceTargetDef targetDef, Task task,boolean isTaskRun,boolean startFlag) {
		TaskMsg msg = new TaskMsg();
		msg.setSuccess(true);
		msg.setMsg("文件导入到库启动成功!");// 设置默认信息

		// 创建线程池
		ThreadPool pool = null;// 导入线程池
		if (null != taskMap.get(sourceDef.getSourceTargetId())) {
			msg.setSuccess(false);
			msg.setMsg("文件正在导入!无法执行!");
			return msg;
		} else {
			pool = new ThreadPool(task.getThreadCount());
			taskMap.put(task.getId(), pool);
		}

		// 文件导入
		try {
			Class clazz = null;
			if ("ORACLE".equalsIgnoreCase(targetDef.getDataBase())) {
				clazz = Class.forName("com.file.importtodb.oracle.FileImportToOracleTask");
			}else if("DB2".equalsIgnoreCase(targetDef.getDataBase())){
				clazz = Class.forName("com.file.importtodb.db2.FileImportToDB2Task");
			}else if("DB2DPF".equalsIgnoreCase(targetDef.getDataBase())){
				clazz = Class.forName("com.file.importtodb.db2.FileImportToDB2Task");
			}else if("INFORMIX".equalsIgnoreCase(targetDef.getDataBase())){
				clazz = Class.forName("com.file.importtodb.informix.FileImportToInformixTask");
			}else if("SQLSERVER".equalsIgnoreCase(targetDef.getDataBase())){
				clazz = Class.forName("com.file.importtodb.sqlserver.FileImportToSqlserverTask");
			}else if("MYSQL".equalsIgnoreCase(targetDef.getDataBase())){
				clazz = Class.forName("com.file.importtodb.mysql.FileImportToMysqlTask");
			}else if("GBASE".equalsIgnoreCase(targetDef.getDataBase())){
				if("HIVE".equals(task.getAttribute10())){
					clazz = Class.forName("com.file.importtodb.gbase.HiveFileImportToGbaseTask");
				}else{
					clazz = Class.forName("com.file.importtodb.gbase.FileImportToGbaseTask");
				}
			}else if("POSTGRESQL".equalsIgnoreCase(targetDef.getDataBase())){
				clazz = Class.forName("com.file.importtodb.postgresql.FileImportToPostgresqlTask");
			}else if("SYBASE".equalsIgnoreCase(targetDef.getDataBase())){
				clazz = Class.forName("com.file.importtodb.sybase.FileImportToSybaseTask");
			}else if("HIVE".equalsIgnoreCase(targetDef.getDataBase())){
				clazz = Class.forName("com.file.importtodb.hive.FileImportToHiveTask");
			}else if("TERADATA".equalsIgnoreCase(targetDef.getDataBase())){
				clazz = Class.forName("com.file.importtodb.teradata.FileImportToTeradataTask");
			}else if("MongoDB".equalsIgnoreCase(targetDef.getDataBase())){
				clazz = Class.forName("com.file.importtodb.mongodb.FileImportToMongoDBTask");
			}else if("GREENPLUM".equalsIgnoreCase(targetDef.getDataBase())){
				clazz = Class.forName("com.file.importtodb.postgresql.FileImportToPostgresqlTask");
			}else if("AS400".equalsIgnoreCase(targetDef.getDataBase())){
				clazz = Class.forName("com.file.importtodb.as400.FileImportToAS400Task");
			}else if("CIRRODATA".equalsIgnoreCase(targetDef.getDataBase())){
				clazz = Class.forName("com.file.importtodb.cirrodata.FileImportToCirroDataTask");
			}
			Constructor constructor = clazz.getConstructor(SourceTargetDef.class,
					SourceTargetDef.class,Task.class,ThreadPool.class,boolean.class,boolean.class);
			FileImportToDbTask importToDb = (FileImportToDbTask) constructor.newInstance(sourceDef,
					targetDef,task,pool,isTaskRun,startFlag);
			importToDb.start();
		} catch (Exception e) {
			e.printStackTrace();
			msg.setSuccess(false);
			msg.setMsg("加载目标驱动出错:" + e.getMessage());
			return msg;
		}
		return msg;
	}
	
	/**
	 * 民生获取所有表任务
	 * @param taskId
	 * @return
	 */
	
	public static List<TableTask> getMsAllTableTaskByTaskId(String taskId) {
		TableTaskMapper tm = (TableTaskMapper) SpringUtil.getBean("tableTaskMapper");
		System.out.println("民生获取所有表任务taskId==:"+taskId);
		return tm.getMsTableTaskByTaskId(taskId);
	}
	
	/**
	 * 更新任务返回信息
	 * 
	 * @param taskId,status
	 * @return boolean
	 */
	public static boolean updateTaskMessage(String taskId, String retMessage,int status) {
		// 状态：0初始化；1.预处理中;2预处理完成;3执行中；4成功；5失败；6暂停；7停止；8禁用；9完成
		TaskMapper tm = (TaskMapper) SpringUtil.getBean("taskMapper");
		Task task = new Task();
		task.setId(taskId);
		task.setStatus(status);
		task.setEndDate(new Date());
		task.setRetmessage(retMessage);
		tm.updateByPrimaryKeySelective(task);
		// 任务完成通知（邮件+短信）：失败等场景经此落库，异常内部隔离
		TaskNotifyUtil.onTaskStatusChanged(taskId, status);
		return true;
	}
}