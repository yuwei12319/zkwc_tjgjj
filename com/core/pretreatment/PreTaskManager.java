package com.core.pretreatment;

import java.io.File;
import java.lang.reflect.Constructor;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

import com.oceanbasemysql.pretreatment.OBMysqlPretreat;
import com.oceanbaseoracle.pretreatment.OBOracleToFilePretreat;
import com.sinohuarui.utils.DateUtil;
import com.zhhr.dao.ParametersMapper;
import org.apache.log4j.Logger;

import com.as400.pretreatment.As400Pretreat;
import com.bm.pretreatment.ZosPretreat;
import com.cirrodata.pretreatment.CirroDataPretreat;
import com.cirrodata.pretreatment.CirroDataToFilePretreat;
import com.core.mask.TaskManager;
import com.core.pool.ThreadPool;
import com.core.pretreatment.bean.PreMsg;
import com.core.utils.ContantsUtils;
import com.db2.pretreatment.Db2ToFilePretreat;
import com.db2dpf.pretreatment.DB2DPFPretreat;
import com.dm.pretreatment.DMPretreat;
import com.gbase.pretreatment.GbasePretreat;
import com.greenplum.pretreatment.GreenplumToGreenplumPretreat;
import com.hbase.pretreatment.HbasePretreat;
import com.hive.dbtofile.pretreatment.HdpHiveToFilePretreat;
import com.hive_xh.pretreatment.HiveXhToFilePretreat;
import com.informix.pretreatment.InformixPretreat;
import com.kingbase.pretreatment.KingBasePretreat;
import com.mongodb.pretreatment.MongoDBPretreat;
import com.mysql.pretreatment.MysqlPretreat;
import com.oracle.pretreatment.OraclePretreat;
import com.oracle.pretreatment.OracleToFilePretreat;
import com.oracledump.pretreatment.OracleDumpPretreat;
import com.postgresql.pretreatment.PostgresqlPretreat;
import com.sqlserver.pretreatment.SqlserverPretreat;
import com.sybase.pretreatment.SybasePretreat;
import com.teradata.pretreatment.TeradataPretreat;
import com.tidb.pretreatment.TiDBPretreat;
import com.ux.pretreatment.UxDBPretreat;
import com.zhhr.dao.ScanResultsMapper;
import com.zhhr.dao.SourceTargetDefMapper;
import com.zhhr.dao.TaskMapper;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.Task;
import com.zhhr.entity.Users;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.SpringUtil;
import com.zhhr.vo.ScanResultsBean;

/**
 * @author zcy
 *  预处理脱敏任务
 */
public class PreTaskManager {
	
	public static Logger logger = Logger.getLogger(PreTaskManager.class);
	
	public static ConcurrentHashMap<String, ThreadPool> pretreatMap = new ConcurrentHashMap<String, ThreadPool>(); // pretreatMap
	
//	private static String dealModel = ParamUtil.paramMap.get("SYSTEM_DEAL_MODEL");//脱敏模式--预处理

	@SuppressWarnings({ "unchecked", "rawtypes" })
	public static PreMsg startPretreatment(Task task,Users users){
		PreMsg pm = new PreMsg();
		pm.setSuccess(true);
		pm.setMsg("成功启动预处理程序");//默认值
		
		//1.检查参数
		if(null==task){
			pm.setSuccess(false);
			pm.setMsg("任务为空,不能运行任务");
			return pm;
		}
		if(null==users){
			pm.setSuccess(false);
			pm.setMsg("操作用户为空,不能运行任务");
			return pm;
		}
		
		
	    ThreadPool pool = null;
	   
	    SourceTargetDef sourceDef = getSourceTargetDef(task.getSourceId());

		SourceTargetDef targetDef = getSourceTargetDef(task.getTargetId());
		if(task.getAttribute1()!=null){
			task.getAttribute1();
			sourceDef.setFilePath(sourceDef.getFilePath()+task.getAttribute1().replace("-","")+"/");
			targetDef.setFilePath(targetDef.getFilePath()+task.getAttribute1().replace("-","")+"/");
		}
		String source_database = sourceDef.getDataBase();
		
		String target_database = null;
		if(null != targetDef  ){
			target_database = targetDef.getDataBase();	
		}
		
		 //Greenplum 源连接有限制 ,顾线程池设置为落文件时的线程数量
		Integer threadCount=task.getThreadCount();
	    if(ContantsUtils.MASKING_TYPE_DB_TO_DB.equalsIgnoreCase(task.getTaskType())&&
	    		"GREENPLUM".equalsIgnoreCase(source_database)&&"GREENPLUM".equalsIgnoreCase(target_database)){
	    	 threadCount =Integer.parseInt(ParamUtil.getParamValue("GP_COPY_THREAD_NUM"));
	    }
		if(null != pretreatMap.get(task.getId())){
			pool = new ThreadPool(threadCount);
			pretreatMap.put(task.getId(), pool);
			
		}else{
			pool = new ThreadPool(threadCount);
			pretreatMap.put(task.getId(), pool);
		}
		logger.info(task.getTaskName()+" 预处理线程数量："+threadCount);
		
		//2.是否可以启动预处理
		if(!checkAllowPretreat(task.getId())){
			pm.setSuccess(false);
			pm.setMsg("该任务在运行中,不能预处理,请检查任务状态");
			return pm;
		}
		TaskManager.updateTaskStatus(task.getId(),1); // 1=预处理中
		
		//SourceTargetDef sourceDef = getSourceTargetDef(task.getSourceId());
		//SourceTargetDef targetDef = getSourceTargetDef(task.getTargetId());
		logger.info(task.getTaskName()+"预处理,已启动,请稍等...");//System.out.println();
		//3.加载脱敏驱动
		if (ContantsUtils.MASKING_TYPE_DB_TO_DB.equalsIgnoreCase(task.getTaskType())) {
			//库到库预处理
			//String source_database = sourceDef.getDataBase();
			//String target_database = targetDef.getDataBase();
			logger.info("预处理源类型:"+source_database+"；预处理目标类型:"+target_database);		
			try {
				//zxs add 2017-02-08
				// gp数据库到库预处理执行com.greenplum.pretreatment.GreenplumToGreenplumPretreat 线程
				if("GREENPLUM".equalsIgnoreCase(source_database)&&"GREENPLUM".equalsIgnoreCase(target_database)){
					Class clazz = Class.forName("com.greenplum.pretreatment.GreenplumToGreenplumPretreat");
					Constructor constructor = clazz.getConstructor(ThreadPool.class,Task.class,SourceTargetDef.class,SourceTargetDef.class,Users.class);
					GreenplumToGreenplumPretreat gptogp =(GreenplumToGreenplumPretreat) constructor.newInstance(pool,task,sourceDef,targetDef,users);
					Thread t = new Thread(gptogp);
					t.start();
					return pm;
				}else if("AS400".equalsIgnoreCase(source_database)&&"AS400".equalsIgnoreCase(target_database)){
					Class clazz = Class.forName("com.as400.pretreatment.As400Pretreat");
					Constructor constructor = clazz.getConstructor(ThreadPool.class,Task.class,SourceTargetDef.class,SourceTargetDef.class,Users.class);
					As400Pretreat as400ToAs400 =(As400Pretreat) constructor.newInstance(pool,task,sourceDef,targetDef,users);
					Thread t = new Thread(as400ToAs400);
					t.start();
					return pm;
				}else if("BM".equalsIgnoreCase(source_database)&&"BM".equalsIgnoreCase(target_database)){
					Class clazz = Class.forName("com.bm.pretreatment.ZosPretreat");
					Constructor constructor = clazz.getConstructor(ThreadPool.class,Task.class,SourceTargetDef.class,SourceTargetDef.class,Users.class);
					ZosPretreat zosPretreat =(ZosPretreat) constructor.newInstance(pool,task,sourceDef,targetDef,users);
					Thread t = new Thread(zosPretreat);
					t.start();
					return pm;
				}else if("MYSQL".equalsIgnoreCase(source_database)&&"MYSQL".equalsIgnoreCase(target_database)){
					Class clazz = Class.forName("com.mysql.pretreatment.MysqlPretreat");
					Constructor constructor = clazz.getConstructor(ThreadPool.class,Task.class,SourceTargetDef.class,SourceTargetDef.class,Users.class);
					MysqlPretreat mysqlPretreat =(MysqlPretreat) constructor.newInstance(pool,task,sourceDef,targetDef,users);
					Thread t = new Thread(mysqlPretreat);
					t.start();
					return pm;
				}else if("UXDB".equalsIgnoreCase(source_database)&&"UXDB".equalsIgnoreCase(target_database)){
					Class clazz = Class.forName("com.ux.pretreatment.UxDBPretreat");
					Constructor constructor = clazz.getConstructor(ThreadPool.class,Task.class,SourceTargetDef.class,SourceTargetDef.class,Users.class);
					UxDBPretreat uxDBPretreat =(UxDBPretreat) constructor.newInstance(pool,task,sourceDef,targetDef,users);
					Thread t = new Thread(uxDBPretreat);
					t.start();
					return pm;
				}else if("POSTGRESQL".equalsIgnoreCase(source_database)&&"POSTGRESQL".equalsIgnoreCase(target_database)){
					Class clazz = Class.forName("com.postgresql.pretreatment.PostgresqlPretreat");
					Constructor constructor = clazz.getConstructor(ThreadPool.class,Task.class,SourceTargetDef.class,SourceTargetDef.class,Users.class);
					PostgresqlPretreat postgresqlPretreat =(PostgresqlPretreat) constructor.newInstance(pool,task,sourceDef,targetDef,users);
					Thread t = new Thread(postgresqlPretreat);
					t.start();
					return pm;
				}else if("INFORMIX".equalsIgnoreCase(source_database)&&"INFORMIX".equalsIgnoreCase(target_database)){
					Class clazz = Class.forName("com.informix.pretreatment.InformixPretreat");
					Constructor constructor = clazz.getConstructor(ThreadPool.class,Task.class,SourceTargetDef.class,SourceTargetDef.class,Users.class);
					InformixPretreat informixPretreat =(InformixPretreat) constructor.newInstance(pool,task,sourceDef,targetDef,users);
					Thread t = new Thread(informixPretreat);
					t.start();
					return pm;
				}else if("SQLSERVER".equalsIgnoreCase(source_database)&&"SQLSERVER".equalsIgnoreCase(target_database)){
					Class clazz = Class.forName("com.sqlserver.pretreatment.SqlserverPretreat");
					Constructor constructor = clazz.getConstructor(ThreadPool.class,Task.class,SourceTargetDef.class,SourceTargetDef.class,Users.class);
					SqlserverPretreat sqlserverPretreat =(SqlserverPretreat) constructor.newInstance(pool,task,sourceDef,targetDef,users);
					Thread t = new Thread(sqlserverPretreat);
					t.start();
					return pm;
				}else if(("HIVE".equalsIgnoreCase(source_database)&&"HIVE".equalsIgnoreCase(target_database))
						||("HIVE_XH".equalsIgnoreCase(source_database)&&"HIVE_XH".equalsIgnoreCase(target_database))
						){
					Class clazz = Class.forName("com.hive.pretreatment.HiveToHivePretreat");
					Constructor constructor = clazz.getConstructor(ThreadPool.class,Task.class,SourceTargetDef.class,SourceTargetDef.class,Users.class);
					DbToDbPretreat hiveP = (DbToDbPretreat) constructor.newInstance(pool,task,sourceDef,targetDef,users);
					hiveP.start();
					return pm;
				}/*else if("HIVE_XH".equalsIgnoreCase(source_database)&&"HIVE_XH".equalsIgnoreCase(target_database)){
					Class clazz = Class.forName("com.hive_xh.pretreatment.HiveXhToHivePretreat");
					Constructor constructor = clazz.getConstructor(ThreadPool.class,Task.class,SourceTargetDef.class,SourceTargetDef.class,Users.class);
					HiveXhToHivePretreat hiveP = (HiveXhToHivePretreat) constructor.newInstance(pool,task,sourceDef,targetDef,users);
					hiveP.start();
					return pm;
				}*/
				else if("DB2DPF".equalsIgnoreCase(source_database)&&"DB2DPF".equalsIgnoreCase(target_database)){
					Class clazz = Class.forName("com.db2dpf.pretreatment.DB2DPFPretreat");
					Constructor constructor = clazz.getConstructor(ThreadPool.class,Task.class,SourceTargetDef.class,SourceTargetDef.class,Users.class);
					DB2DPFPretreat db2dpfPretreat = (DB2DPFPretreat) constructor.newInstance(pool,task,sourceDef,targetDef,users);
					Thread t = new Thread(db2dpfPretreat);
					t.start();
					return pm;
				}else if("SYBASE".equalsIgnoreCase(source_database)&&"SYBASE".equalsIgnoreCase(target_database)){
					Class clazz = Class.forName("com.sybase.pretreatment.SybasePretreat");
					Constructor constructor = clazz.getConstructor(ThreadPool.class,Task.class,SourceTargetDef.class,SourceTargetDef.class,Users.class);
					SybasePretreat sybasePretreat = (SybasePretreat) constructor.newInstance(pool,task,sourceDef,targetDef,users);
					Thread t = new Thread(sybasePretreat);
					t.start();
					return pm;
				}else if("GBASE".equalsIgnoreCase(source_database)&&"GBASE".equalsIgnoreCase(target_database)){
					Class clazz = Class.forName("com.gbase.pretreatment.GbasePretreat");
					Constructor constructor = clazz.getConstructor(ThreadPool.class,Task.class,SourceTargetDef.class,SourceTargetDef.class,Users.class);
					GbasePretreat gbasePretreat = (GbasePretreat) constructor.newInstance(pool,task,sourceDef,targetDef,users);
					Thread t = new Thread(gbasePretreat);
					t.start();
					return pm;
				}else if("ORACLE".equalsIgnoreCase(source_database)&&"ORACLE".equalsIgnoreCase(target_database)){
					Class clazz = Class.forName("com.oracle.pretreatment.OraclePretreat");
					Constructor constructor = clazz.getConstructor(ThreadPool.class,Task.class,SourceTargetDef.class,SourceTargetDef.class,Users.class);
					OraclePretreat oraclePretreat = (OraclePretreat) constructor.newInstance(pool,task,sourceDef,targetDef,users);
					Thread t = new Thread(oraclePretreat);
					t.start();
					return pm;
				}else if("Teradata".equalsIgnoreCase(source_database)&&"Teradata".equalsIgnoreCase(target_database)){
					Class clazz = Class.forName("com.teradata.pretreatment.TeradataPretreat");
					Constructor constructor = clazz.getConstructor(ThreadPool.class,Task.class,SourceTargetDef.class,SourceTargetDef.class,Users.class);
					TeradataPretreat teradataPretreat =(TeradataPretreat) constructor.newInstance(pool,task,sourceDef,targetDef,users);
					Thread t = new Thread(teradataPretreat);
					t.start();
					return pm;
				}else if("DM".equalsIgnoreCase(source_database)&&"DM".equalsIgnoreCase(target_database)){
					Class clazz = Class.forName("com.dm.pretreatment.DMPretreat");
					Constructor constructor = clazz.getConstructor(ThreadPool.class,Task.class,SourceTargetDef.class,SourceTargetDef.class,Users.class);
					DMPretreat dmPretreat =(DMPretreat) constructor.newInstance(pool,task,sourceDef,targetDef,users);
					Thread t = new Thread(dmPretreat);
					t.start();
					return pm;
				}else if("MongoDB".equalsIgnoreCase(source_database)&&"MongoDB".equalsIgnoreCase(target_database)){
					Class clazz = Class.forName("com.mongodb.pretreatment.MongoDBPretreat");
					Constructor constructor = clazz.getConstructor(ThreadPool.class,Task.class,SourceTargetDef.class,SourceTargetDef.class,Users.class);
					MongoDBPretreat mongoDBPretreat = (MongoDBPretreat) constructor.newInstance(pool,task,sourceDef,targetDef,users);
					Thread t = new Thread(mongoDBPretreat);
					t.start();
					return pm;
				}else if("HBASE".equalsIgnoreCase(source_database)&&"HBASE".equalsIgnoreCase(target_database)){
					Class clazz = Class.forName("com.hbase.pretreatment.HbasePretreat");
					Constructor constructor = clazz.getConstructor(ThreadPool.class,Task.class,SourceTargetDef.class,SourceTargetDef.class,Users.class);
					HbasePretreat hbasePretreat = (HbasePretreat) constructor.newInstance(pool,task,sourceDef,targetDef,users);
					Thread t = new Thread(hbasePretreat);
					t.start();
					return pm;
				}else if("KINGBASE".equalsIgnoreCase(source_database)&&"KINGBASE".equalsIgnoreCase(target_database)){
					Class clazz = Class.forName("com.kingbase.pretreatment.KingBasePretreat");
					Constructor constructor = clazz.getConstructor(ThreadPool.class,Task.class,SourceTargetDef.class,SourceTargetDef.class,Users.class);
					KingBasePretreat mysqlPretreat =(KingBasePretreat) constructor.newInstance(pool,task,sourceDef,targetDef,users);
					Thread t = new Thread(mysqlPretreat);
					t.start();
					return pm;
				}else if("CIRRODATA".equalsIgnoreCase(source_database)&&"CIRRODATA".equalsIgnoreCase(target_database)){
					Class clazz = Class.forName("com.cirrodata.pretreatment.CirroDataPretreat");
					Constructor constructor = clazz.getConstructor(ThreadPool.class,Task.class,SourceTargetDef.class,SourceTargetDef.class,Users.class);
					CirroDataPretreat cirroDataPretreat =(CirroDataPretreat) constructor.newInstance(pool,task,sourceDef,targetDef,users);
					Thread t = new Thread(cirroDataPretreat);
					t.start();
					return pm;
				}
				//zxs add end
				Class clazz = Class.forName("com.core.pretreatment.DbPretreat");
				Constructor constructor = clazz.getConstructor(ThreadPool.class,Task.class,SourceTargetDef.class,SourceTargetDef.class,Users.class);
				DbPretreat dbp = (DbPretreat) constructor.newInstance(pool,task,sourceDef,targetDef,users);
				dbp.start();
			} catch (Exception e) {
				pm.setSuccess(false);
				pm.setMsg("加载目标驱动出错");
				e.printStackTrace();
			}

		}
		// 库到文件预处理
		else if (ContantsUtils.MASKING_TYPE_DB_TO_FILE.equalsIgnoreCase(task
				.getTaskType())) {
			Class clazz = null;
			try {
				//MS模式脱敏预处理
//				logger.info("SYSTEM_DEAL_MODEL值为"+dealModel); 
//				if("MSMODEL".equals(dealModel)){
//					logger.info("MSMODEL格式预处理开始");
//					if("ORACLE".equalsIgnoreCase(sourceDef.getDataBase())){
//						clazz = Class.forName("com.oracle.pretreatment.OracleToFileMsPretreat");
//						Constructor constructor = clazz.getConstructor(ThreadPool.class,Task.class,SourceTargetDef.class,SourceTargetDef.class,Users.class);
//						OracleToFileMsPretreat oracleToFile =(OracleToFileMsPretreat) constructor.newInstance(pool,task,sourceDef,targetDef,users);
//						oracleToFile.start();
//						return pm;
//					}else 
//					if("DB2".equalsIgnoreCase(sourceDef.getDataBase())){
//						clazz = Class.forName("com.db2.pretreatment.Db2ToFileMsPretreat");
//						Constructor constructor = clazz.getConstructor(ThreadPool.class,Task.class,SourceTargetDef.class,SourceTargetDef.class,Users.class);
//						Db2ToFileMsPretreat dbp = (Db2ToFileMsPretreat) constructor.newInstance(pool,task,sourceDef,targetDef,users);
//						dbp.start();
//						return pm;
//					}else if("MYSQL".equalsIgnoreCase(sourceDef.getDataBase())){
//						clazz = Class.forName("com.mysql.pretreatment.MysqlMsPretreat");
//						Constructor constructor = clazz.getConstructor(ThreadPool.class,Task.class,SourceTargetDef.class,SourceTargetDef.class,Users.class);
//						MysqlMsPretreat mysqlPretreat = (MysqlMsPretreat) constructor.newInstance(pool,task,sourceDef,targetDef,users);
//						Thread t = new Thread(mysqlPretreat);
//						t.start();
//						return pm;
//					}
//				}else{
					// gp 库到文件 启动预处理线程
					if ("GREENPLUM".equalsIgnoreCase(sourceDef.getDataBase())) {
						clazz = Class
								.forName("com.greenplum.pretreatment.GreenplumToGreenplumPretreat");
						Constructor constructor = clazz.getConstructor(
								ThreadPool.class, Task.class,
								SourceTargetDef.class, SourceTargetDef.class,
								Users.class);
						GreenplumToGreenplumPretreat gptfgp = (GreenplumToGreenplumPretreat) constructor
								.newInstance(pool, task, sourceDef, targetDef,
										users);
						Thread t = new Thread(gptfgp);
						t.start();
						return pm;
					}else if("AS400".equalsIgnoreCase(sourceDef.getDataBase())){
						clazz = Class.forName("com.as400.pretreatment.As400Pretreat");
						Constructor constructor = clazz.getConstructor(ThreadPool.class,Task.class,SourceTargetDef.class,SourceTargetDef.class,Users.class);
						As400Pretreat as400ToFile =(As400Pretreat) constructor.newInstance(pool,task,sourceDef,targetDef,users);
						Thread t = new Thread(as400ToFile);
						t.start();
						return pm;
					}else if("ORACLE".equalsIgnoreCase(sourceDef.getDataBase())){
						clazz = Class.forName("com.oracle.pretreatment.OracleToFilePretreat");
						Constructor constructor = clazz.getConstructor(ThreadPool.class,Task.class,SourceTargetDef.class,SourceTargetDef.class,Users.class);
						OracleToFilePretreat oracleToFile =(OracleToFilePretreat) constructor.newInstance(pool,task,sourceDef,targetDef,users);
						oracleToFile.start();
						return pm;
					}else if("DB2".equalsIgnoreCase(sourceDef.getDataBase())){
						clazz = Class.forName("com.db2.pretreatment.Db2ToFilePretreat");
						Constructor constructor = clazz.getConstructor(ThreadPool.class,Task.class,SourceTargetDef.class,SourceTargetDef.class,Users.class);
						Db2ToFilePretreat dbp = (Db2ToFilePretreat) constructor.newInstance(pool,task,sourceDef,targetDef,users);
						dbp.start();
						return pm;
					}else if("DB2DPF".equalsIgnoreCase(sourceDef.getDataBase())){
						clazz = Class.forName("com.db2dpf.pretreatment.DB2DPFPretreat");
						Constructor constructor = clazz.getConstructor(ThreadPool.class,Task.class,SourceTargetDef.class,SourceTargetDef.class,Users.class);
						DB2DPFPretreat db2dpfPretreat = (DB2DPFPretreat) constructor.newInstance(pool,task,sourceDef,targetDef,users);
						Thread t = new Thread(db2dpfPretreat);
						t.start();
						return pm;
					}else if("INFORMIX".equalsIgnoreCase(sourceDef.getDataBase())){
						clazz = Class.forName("com.informix.pretreatment.InformixPretreat");
						Constructor constructor = clazz.getConstructor(ThreadPool.class,Task.class,SourceTargetDef.class,SourceTargetDef.class,Users.class);
						InformixPretreat informixPretreat = (InformixPretreat) constructor.newInstance(pool,task,sourceDef,targetDef,users);
						Thread t = new Thread(informixPretreat);
						t.start();
						return pm;
					}else if("MYSQL".equalsIgnoreCase(sourceDef.getDataBase())){
						clazz = Class.forName("com.mysql.pretreatment.MysqlPretreat");
						Constructor constructor = clazz.getConstructor(ThreadPool.class,Task.class,SourceTargetDef.class,SourceTargetDef.class,Users.class);
						MysqlPretreat mysqlPretreat = (MysqlPretreat) constructor.newInstance(pool,task,sourceDef,targetDef,users);
						Thread t = new Thread(mysqlPretreat);
						t.start();
						return pm;
					}else if("TiDB".equalsIgnoreCase(sourceDef.getDataBase())){
						clazz = Class.forName("com.tidb.pretreatment.TiDBPretreat");
						Constructor constructor = clazz.getConstructor(ThreadPool.class,Task.class,SourceTargetDef.class,SourceTargetDef.class,Users.class);
						TiDBPretreat tiDBPretreat = (TiDBPretreat) constructor.newInstance(pool,task,sourceDef,targetDef,users);
						Thread t = new Thread(tiDBPretreat);
						t.start();
						return pm;
					}else if("UXDB".equalsIgnoreCase(source_database)&&"UXDB".equalsIgnoreCase(target_database)){
						 clazz = Class.forName("com.ux.pretreatment.UxDBPretreat");
						Constructor constructor = clazz.getConstructor(ThreadPool.class,Task.class,SourceTargetDef.class,SourceTargetDef.class,Users.class);
						UxDBPretreat uxDBPretreat =(UxDBPretreat) constructor.newInstance(pool,task,sourceDef,targetDef,users);
						Thread t = new Thread(uxDBPretreat);
						t.start();
						return pm;
					}else if("SQLSERVER".equalsIgnoreCase(sourceDef.getDataBase())){
						clazz = Class.forName("com.sqlserver.pretreatment.SqlserverPretreat");
						Constructor constructor = clazz.getConstructor(ThreadPool.class,Task.class,SourceTargetDef.class,SourceTargetDef.class,Users.class);
						SqlserverPretreat sqlserverPretreat =(SqlserverPretreat) constructor.newInstance(pool,task,sourceDef,targetDef,users);
						Thread t = new Thread(sqlserverPretreat);
						t.start();
						return pm;
					}else if("POSTGRESQL".equalsIgnoreCase(sourceDef.getDataBase())){
						clazz = Class.forName("com.postgresql.pretreatment.PostgresqlPretreat");
						Constructor constructor = clazz.getConstructor(ThreadPool.class,Task.class,SourceTargetDef.class,SourceTargetDef.class,Users.class);
						PostgresqlPretreat postgresqlPretreat =(PostgresqlPretreat) constructor.newInstance(pool,task,sourceDef,targetDef,users);
						Thread t = new Thread(postgresqlPretreat);
						t.start();
						return pm;
					}else if("SYBASE".equalsIgnoreCase(sourceDef.getDataBase())){
						clazz = Class.forName("com.sybase.pretreatment.SybasePretreat");
						Constructor constructor = clazz.getConstructor(ThreadPool.class,Task.class,SourceTargetDef.class,SourceTargetDef.class,Users.class);
						SybasePretreat sybasePretreat =(SybasePretreat) constructor.newInstance(pool,task,sourceDef,targetDef,users);
						Thread t = new Thread(sybasePretreat);
						t.start();
						return pm;
					}
					else if("HIVE".equalsIgnoreCase(sourceDef.getDataBase())){
						clazz = Class.forName("com.hive.dbtofile.pretreatment.HdpHiveToFilePretreat");
						Constructor constructor = clazz.getConstructor(ThreadPool.class,Task.class,SourceTargetDef.class,SourceTargetDef.class,Users.class);
					    HdpHiveToFilePretreat hive=(HdpHiveToFilePretreat) constructor.newInstance(pool,task,sourceDef,targetDef,users);
						hive.start();
						return pm;
					}
					else if("HIVE_XH".equalsIgnoreCase(sourceDef.getDataBase())){
						clazz = Class.forName("com.hive_xh.pretreatment.HiveXhToFilePretreat");
						Constructor constructor = clazz.getConstructor(ThreadPool.class,Task.class,SourceTargetDef.class,SourceTargetDef.class,Users.class);
						HiveXhToFilePretreat hive=(HiveXhToFilePretreat) constructor.newInstance(pool,task,sourceDef,targetDef,users);
						hive.start();
						return pm;
					}
					else if("GBASE".equalsIgnoreCase(sourceDef.getDataBase())){
						clazz = Class.forName("com.gbase.pretreatment.GbasePretreat");
						Constructor constructor = clazz.getConstructor(ThreadPool.class,Task.class,SourceTargetDef.class,SourceTargetDef.class,Users.class);
						GbasePretreat gbasePretreat=(GbasePretreat) constructor.newInstance(pool,task,sourceDef,targetDef,users);
						Thread t = new Thread(gbasePretreat);
						t.start();
						return pm;
					}else if("Teradata".equalsIgnoreCase(sourceDef.getDataBase())){
						clazz = Class.forName("com.teradata.pretreatment.TeradataPretreat");
						Constructor constructor = clazz.getConstructor(ThreadPool.class,Task.class,SourceTargetDef.class,SourceTargetDef.class,Users.class);
						TeradataPretreat teradataPretreat =(TeradataPretreat) constructor.newInstance(pool,task,sourceDef,targetDef,users);
						Thread t = new Thread(teradataPretreat);
						t.start();
						return pm;
					}else if("BM".equalsIgnoreCase(sourceDef.getDataBase())){
						clazz = Class.forName("com.bm.pretreatment.ZosPretreat");
						Constructor constructor = clazz.getConstructor(ThreadPool.class,Task.class,SourceTargetDef.class,SourceTargetDef.class,Users.class);
						ZosPretreat zosPretreat =(ZosPretreat) constructor.newInstance(pool,task,sourceDef,targetDef,users);
						Thread t = new Thread(zosPretreat);
						t.start();
						return pm;
					
					}else if("DM".equalsIgnoreCase(sourceDef.getDataBase())){
						clazz = Class.forName("com.dm.pretreatment.DMPretreat");
						Constructor constructor = clazz.getConstructor(ThreadPool.class,Task.class,SourceTargetDef.class,SourceTargetDef.class,Users.class);
						DMPretreat dmPretreat =(DMPretreat) constructor.newInstance(pool,task,sourceDef,targetDef,users);
						Thread t = new Thread(dmPretreat);
						t.start();
						return pm;
					}else if("MongoDB".equalsIgnoreCase(source_database)){
						clazz = Class.forName("com.mongodb.pretreatment.MongoDBPretreat");
						Constructor constructor = clazz.getConstructor(ThreadPool.class,Task.class,SourceTargetDef.class,SourceTargetDef.class,Users.class);
						MongoDBPretreat mongoDBPretreat = (MongoDBPretreat) constructor.newInstance(pool,task,sourceDef,targetDef,users);
						Thread t = new Thread(mongoDBPretreat);
						t.start();
						return pm;
					}else if("HBASE".equalsIgnoreCase(source_database)){
						 clazz = Class.forName("com.hbase.pretreatment.HbasePretreat");
						Constructor constructor = clazz.getConstructor(ThreadPool.class,Task.class,SourceTargetDef.class,SourceTargetDef.class,Users.class);
						HbasePretreat hbasePretreat = (HbasePretreat) constructor.newInstance(pool,task,sourceDef,targetDef,users);
						Thread t = new Thread(hbasePretreat);
						t.start();
						return pm;
					}else if("CIRRODATA".equalsIgnoreCase(source_database)){
						 clazz = Class.forName("com.cirrodata.pretreatment.CirroDataToFilePretreat");
							Constructor constructor = clazz.getConstructor(ThreadPool.class,Task.class,SourceTargetDef.class,SourceTargetDef.class,Users.class);
							CirroDataToFilePretreat cirroDataToFilePretreat = (CirroDataToFilePretreat) constructor.newInstance(pool,task,sourceDef,targetDef,users);
							Thread t = new Thread(cirroDataToFilePretreat);
							t.start();
							return pm;
					}else if("OBMYSQL".equalsIgnoreCase(source_database)){
						clazz = Class.forName("com.oceanbasemysql.pretreatment.OBMysqlPretreat");
						Constructor constructor = clazz.getConstructor(ThreadPool.class,Task.class,SourceTargetDef.class,SourceTargetDef.class,Users.class);
						OBMysqlPretreat obMysqlPretreat = (OBMysqlPretreat) constructor.newInstance(pool,task,sourceDef,targetDef,users);
						Thread t = new Thread(obMysqlPretreat);
						t.start();
						return pm;
					}else if("OBORACLE".equalsIgnoreCase(source_database)){
						clazz = Class.forName("com.oceanbaseoracle.pretreatment.OBOracleToFilePretreat");
						Constructor constructor = clazz.getConstructor(ThreadPool.class,Task.class,SourceTargetDef.class,SourceTargetDef.class,Users.class);
						OBOracleToFilePretreat obOracleToFilePretreat = (OBOracleToFilePretreat) constructor.newInstance(pool,task,sourceDef,targetDef,users);
						Thread t = new Thread(obOracleToFilePretreat);
						t.start();
						return pm;
					}
//				}
				
			} catch (Exception e) {
				pm.setSuccess(false);
				pm.setMsg("加载驱动出错");
				e.printStackTrace();
				TaskManager.updateTaskStatus(task.getId(), 5);
				logger.error("启动预处理任务加载目标驱动出错!");
			}

		}
		else if(ContantsUtils.MASKING_TYPE_LOCALDB.equalsIgnoreCase(task.getTaskType())){//本地脱敏预处理
			//String source_database = sourceDef.getDataBase();
			logger.debug("本地脱敏预处理数据库类型:"+source_database);
			try {
				if("AS400".equalsIgnoreCase(source_database)){
					Class clazz = Class.forName("com.as400.pretreatment.As400Pretreat");
					Constructor constructor = clazz.getConstructor(ThreadPool.class,Task.class,SourceTargetDef.class,SourceTargetDef.class,Users.class);
					As400Pretreat as400local =(As400Pretreat) constructor.newInstance(pool,task,sourceDef,targetDef,users);
					Thread t = new Thread(as400local);
					t.start();
					return pm;
				}else if("INFORMIX".equalsIgnoreCase(source_database)){
					Class clazz = Class.forName("com.informix.pretreatment.InformixPretreat");
					Constructor constructor = clazz.getConstructor(ThreadPool.class,Task.class,SourceTargetDef.class,SourceTargetDef.class,Users.class);
					InformixPretreat informixPretreat =(InformixPretreat) constructor.newInstance(pool,task,sourceDef,targetDef,users);
					Thread t = new Thread(informixPretreat);
					t.start();
					return pm;
				}else if("MYSQL".equalsIgnoreCase(source_database)){
					Class clazz = Class.forName("com.mysql.pretreatment.MysqlPretreat");
					Constructor constructor = clazz.getConstructor(ThreadPool.class,Task.class,SourceTargetDef.class,SourceTargetDef.class,Users.class);
					MysqlPretreat mysqlPretreat =(MysqlPretreat) constructor.newInstance(pool,task,sourceDef,targetDef,users);
					Thread t = new Thread(mysqlPretreat);
					t.start();
					return pm;
				}else if("UXDB".equalsIgnoreCase(source_database)&&"UXDB".equalsIgnoreCase(target_database)){
					Class clazz = Class.forName("com.ux.pretreatment.UxDBPretreat");
					Constructor constructor = clazz.getConstructor(ThreadPool.class,Task.class,SourceTargetDef.class,SourceTargetDef.class,Users.class);
					UxDBPretreat uxDBPretreat =(UxDBPretreat) constructor.newInstance(pool,task,sourceDef,targetDef,users);
					Thread t = new Thread(uxDBPretreat);
					t.start();
					return pm;
				}else if("POSTGRESQL".equalsIgnoreCase(source_database)){
					Class clazz = Class.forName("com.postgresql.pretreatment.PostgresqlPretreat");
					Constructor constructor = clazz.getConstructor(ThreadPool.class,Task.class,SourceTargetDef.class,SourceTargetDef.class,Users.class);
					PostgresqlPretreat postgresqlPretreat =(PostgresqlPretreat) constructor.newInstance(pool,task,sourceDef,targetDef,users);
					Thread t = new Thread(postgresqlPretreat);
					t.start();
					return pm;
				}else if("SQLSERVER".equalsIgnoreCase(source_database)){
					Class clazz = Class.forName("com.sqlserver.pretreatment.SqlserverPretreat");
					Constructor constructor = clazz.getConstructor(ThreadPool.class,Task.class,SourceTargetDef.class,SourceTargetDef.class,Users.class);
					SqlserverPretreat sqlserverPretreat =(SqlserverPretreat) constructor.newInstance(pool,task,sourceDef,targetDef,users);
					Thread t = new Thread(sqlserverPretreat);
					t.start();
					return pm;
				}else if("GBASE".equalsIgnoreCase(source_database)){
					Class clazz = Class.forName("com.gbase.pretreatment.GbasePretreat");
					Constructor constructor = clazz.getConstructor(ThreadPool.class,Task.class,SourceTargetDef.class,SourceTargetDef.class,Users.class);
					GbasePretreat sqlserverPretreat =(GbasePretreat) constructor.newInstance(pool,task,sourceDef,targetDef,users);
					Thread t = new Thread(sqlserverPretreat);
					t.start();
					return pm;
				}else if("SYBASE".equalsIgnoreCase(source_database)){
					Class clazz = Class.forName("com.sybase.pretreatment.SybasePretreat");
					Constructor constructor = clazz.getConstructor(ThreadPool.class,Task.class,SourceTargetDef.class,SourceTargetDef.class,Users.class);
					SybasePretreat sybasePretreat = (SybasePretreat) constructor.newInstance(pool,task,sourceDef,targetDef,users);
					Thread t = new Thread(sybasePretreat);
					t.start();
					return pm;
				}else if("GREENPLUM".equalsIgnoreCase(source_database)){
					Class clazz = Class.forName("com.greenplum.pretreatment.GreenplumToGreenplumPretreat");
					Constructor constructor = clazz.getConstructor(ThreadPool.class,Task.class,SourceTargetDef.class,SourceTargetDef.class,Users.class);
					GreenplumToGreenplumPretreat gptogp =(GreenplumToGreenplumPretreat) constructor.newInstance(pool,task,sourceDef,targetDef,users);
					Thread t = new Thread(gptogp);
					t.start();
					return pm;
				}else if("ORACLE".equalsIgnoreCase(source_database)){
					Class clazz = Class.forName("com.oracle.pretreatment.OraclePretreat");
					Constructor constructor = clazz.getConstructor(ThreadPool.class,Task.class,SourceTargetDef.class,SourceTargetDef.class,Users.class);
					OraclePretreat oraclePretreat = (OraclePretreat) constructor.newInstance(pool,task,sourceDef,targetDef,users);
					Thread t = new Thread(oraclePretreat);
					t.start();
					return pm;
				}else if("DB2DPF".equalsIgnoreCase(source_database)){
					Class clazz = Class.forName("com.db2dpf.pretreatment.DB2DPFPretreat");
					Constructor constructor = clazz.getConstructor(ThreadPool.class,Task.class,SourceTargetDef.class,SourceTargetDef.class,Users.class);
					DB2DPFPretreat db2dpfPretreat = (DB2DPFPretreat) constructor.newInstance(pool,task,sourceDef,targetDef,users);
					Thread t = new Thread(db2dpfPretreat);
					t.start();
					return pm;
				}else if("Teradata".equalsIgnoreCase(sourceDef.getDataBase())){
					Class clazz = Class.forName("com.teradata.pretreatment.TeradataPretreat");
					Constructor constructor = clazz.getConstructor(ThreadPool.class,Task.class,SourceTargetDef.class,SourceTargetDef.class,Users.class);
					TeradataPretreat teradataPretreat =(TeradataPretreat) constructor.newInstance(pool,task,sourceDef,targetDef,users);
					Thread t = new Thread(teradataPretreat);
					t.start();
					return pm;
				}else if("DM".equalsIgnoreCase(sourceDef.getDataBase())){
					Class clazz = Class.forName("com.dm.pretreatment.DMPretreat");
					Constructor constructor = clazz.getConstructor(ThreadPool.class,Task.class,SourceTargetDef.class,SourceTargetDef.class,Users.class);
					DMPretreat dmPretreat =(DMPretreat) constructor.newInstance(pool,task,sourceDef,targetDef,users);
					Thread t = new Thread(dmPretreat);
					t.start();
					return pm;
				}else if("HIVE".equalsIgnoreCase(sourceDef.getDataBase())){
					Class clazz = Class.forName("com.hive.pretreatment.HiveToHivePretreat");
					Constructor constructor = clazz.getConstructor(ThreadPool.class,Task.class,SourceTargetDef.class,SourceTargetDef.class,Users.class);
					DbToDbPretreat hiveP = (DbToDbPretreat) constructor.newInstance(pool,task,sourceDef,targetDef,users);
					hiveP.start();
					return pm;
				}
				Class clazz = Class.forName("com.core.pretreatment.DbPretreat");
				Constructor constructor = clazz.getConstructor(ThreadPool.class,Task.class,SourceTargetDef.class,SourceTargetDef.class,Users.class);
				DbPretreat dbp = (DbPretreat) constructor.newInstance(pool,task,sourceDef,targetDef,users);
				dbp.start();
			} catch (Exception e) {
				pm.setSuccess(false);
				pm.setMsg("加载目标驱动出错");
				e.printStackTrace();
			}

		}
		//文件到文件
		else if (ContantsUtils.MASKING_TYPE_FILE_TO_FILE.equalsIgnoreCase(task.getTaskType())) {

			
			
			logger.debug("文件预处理开始!");
			
			try {
				List<ScanResultsBean> list = null;
				
				Class clazz = null;
				
				if("SFTP".equalsIgnoreCase(sourceDef.getMediaType())){//SFTP远程文件预处理
					clazz=Class.forName("com.sftpfile.pretreatment.SftpFileToFilePretreat");
				}else if("C".equalsIgnoreCase(sourceDef.getFileHeader())){
					clazz = Class.forName("com.file.pretreatment.TarFileToFilePretreat");	
				}else{
					clazz = Class.forName("com.file.pretreatment.FileToFilePretreat");	
				}
				
				if("F".equalsIgnoreCase(sourceDef.getFileHeader())){//华泰证券固定长度文件预处理
					clazz = Class.forName("com.file.pretreatment.FileFixLengthPretreat");
				}
				else if("W".equalsIgnoreCase(sourceDef.getFileHeader())){//按位脱敏文件预处理
					clazz = Class.forName("com.file.pretreatment.FileFixCommonPretreat");
				}
				else if("Z".equalsIgnoreCase(sourceDef.getFileHeader())){//中信ODS文件预处理
					clazz = Class.forName("plugin.pretreatment.ZxFilePretreat");
					ScanResultsBean scanResultsBean = new ScanResultsBean();
					//logger.info("task.getScanTaskId()="+task.getScanTaskId());
					scanResultsBean.setScanTaskId(task.getScanTaskId());
					list = new ArrayList<ScanResultsBean>();
					
					list.add(scanResultsBean);
					//list = getScanResult(task.getScanTaskId());
				}else  if("X".equalsIgnoreCase(sourceDef.getFileHeader())){//中信XML文件预处理
					clazz=Class.forName("plugin.pretreatment.ZxXmlPretreat");
				}else if("D".equalsIgnoreCase(sourceDef.getFileHeader())){
					clazz = Class.forName("com.oracledump.pretreatment.OracleDumpPretreat");	
				}
				
				//List<ScanResultsBean> list = getScanResult(task.getId());
				
				Constructor constructor = clazz.getConstructor(ThreadPool.class,Task.class,SourceTargetDef.class,SourceTargetDef.class,Users.class,List.class);
				AbstractFileToFilePretreat fileP = (AbstractFileToFilePretreat) constructor.newInstance(pool,task,sourceDef,targetDef,users,list);
				fileP.start();
			} catch (Exception e) {
				pm.setSuccess(false);
				pm.setMsg("加载文件驱动出错");
				e.printStackTrace();
			}

		
		}
		else if (ContantsUtils.MASKING_TYPE_HDFS_TO_HDFS.equalsIgnoreCase(task.getTaskType())) {		
			try {
				logger.info("加载hdfs预处理程序!");
				Class clazz = null;
				clazz = Class.forName("com.hdfs.pretreatment.HdfsToHdfsPretreat");
				Constructor constructor = clazz.getConstructor(ThreadPool.class,Task.class,SourceTargetDef.class,SourceTargetDef.class,Users.class);
				AbstractHdfsToHdfsPretreat hdfsP = (AbstractHdfsToHdfsPretreat) constructor.newInstance(pool,task,sourceDef,targetDef,users);
				hdfsP.start();
			} catch (Exception e) {
				pm.setSuccess(false);
				pm.setMsg("加载文件驱动出错");
				e.printStackTrace();
			}

		
		}else if (ContantsUtils.MASKING_TYPE_FILE_TO_DB.equalsIgnoreCase(task.getTaskType())) {		
			try {
				/*logger.info("文件到库预处理开始");
				String target_database = targetDef.getDataBase();
				if("HIVE".equalsIgnoreCase(target_database)){
					Class clazz = Class.forName("com.hive.filetodb.pretreatment.HdpFileToHivePretreat");
					Constructor constructor = clazz.getConstructor(ThreadPool.class,Task.class,SourceTargetDef.class,SourceTargetDef.class,Users.class);
					HdpFileToHivePretreat FileToHivePretreat = (HdpFileToHivePretreat) constructor.newInstance(pool,task,sourceDef,targetDef,users);
					
					FileToHivePretreat.start();
				}else {*/
				//D 表示ORACLE dump 文件
				Class clazz = null;
				if("D".equalsIgnoreCase(sourceDef.getFileHeader())) {
					
					clazz = Class.forName("com.oracledump.pretreatment.OracleDumpPretreat");
					Constructor constructor = clazz.getConstructor(ThreadPool.class,Task.class,SourceTargetDef.class,SourceTargetDef.class,Users.class,List.class);
					OracleDumpPretreat dbp = (OracleDumpPretreat) constructor.newInstance(pool,task,sourceDef,targetDef,users,null);
					dbp.start();
				}else {
					clazz = Class.forName("com.core.pretreatment.DbPretreat");
					Constructor constructor = clazz.getConstructor(ThreadPool.class,Task.class,SourceTargetDef.class,SourceTargetDef.class,Users.class);
					DbPretreat dbp = (DbPretreat) constructor.newInstance(pool,task,sourceDef,targetDef,users);
					dbp.start();
				}
				
				//}
			} catch (Exception e) {
				pm.setSuccess(false);
				pm.setMsg("加载文件驱动出错");
				e.printStackTrace();
			}

		
		}
		else{
			pm.setSuccess(false);
			pm.setMsg("未找到驱动程序");
		}
		return pm;
		
	}
	/**
	 * 检查是否可以启动预处理
	 * @param taskId
	 * @return boolean
	 */
	public static boolean checkAllowPretreat(String taskId) {
		TaskMapper tm = (TaskMapper)SpringUtil.getBean("taskMapper");
		//状态：0初始化；1.预处理中;2预处理完成;3执行中；4成功；5失败；6暂停；7停止；8禁用；9完成
		Task task = tm.selectByPrimaryKey(taskId);
		if(1==task.getStatus() || 3==task.getStatus() || 6 ==task.getStatus()){
			return false;
		}
		else{
			return true;
		}
		
	}
	/**
	 * 通过id获取源和目标的连接
	 * @param id
	 * @return
	 */
	public static SourceTargetDef getSourceTargetDef(String id) {
		SourceTargetDefMapper stdm = (SourceTargetDefMapper)SpringUtil.getBean("sourceTargetDefMapper");
		SourceTargetDef std = stdm.selectByPrimaryKey(id);
		return std;
	}

	/**
	 * 通过扫描任务id获取扫描结果
	 * @param id
	 * @return
	 */
	@SuppressWarnings("unused")
	private static List<ScanResultsBean> getScanResult(String scanTaskId) {
		ScanResultsMapper scanResdm = (ScanResultsMapper)SpringUtil.getBean("scanResultsMapper");
		 
		List<ScanResultsBean> list = scanResdm.getScanConfResult(scanTaskId, new ScanResultsBean());
		return list;
	}

	public static Date dateAddOne(Date date, int amount) {
		Calendar calendar = new GregorianCalendar();
		calendar.setTime(date);
		calendar.add(calendar.DATE, amount);
		Date newTime = calendar.getTime();
		return newTime;

	}
	
}
