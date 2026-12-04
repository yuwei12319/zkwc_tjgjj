package com.core.pretreatment;

import java.lang.reflect.Constructor;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.oceanbasemysql.pretreatment.OBMysqlPretreat;
import com.oceanbaseoracle.pretreatment.OBOracleToFilePretreat;
import org.apache.log4j.Logger;

import com.as400.pretreatment.As400Pretreat;
import com.bm.pretreatment.ZosPretreat;
import com.cirrodata.pretreatment.CirroDataToFilePretreat;
import com.core.mask.TableTaskManager;
import com.core.pool.ThreadPool;
import com.core.pretreatment.bean.PreMsg;
import com.core.utils.ContantsUtils;
import com.db2.pretreatment.Db2ToFilePretreat;
import com.db2dpf.pretreatment.DB2DPFPretreat;
import com.dm.pretreatment.DMPretreat;
import com.gbase.pretreatment.GbasePretreat;
import com.greenplum.pretreatment.GreenplumToGreenplumPretreat;
import com.hive.dbtofile.pretreatment.HdpHiveToFilePretreat;
import com.hive_xh.pretreatment.HiveXhToFilePretreat;
import com.hive_xh.pretreatment.HiveXhToHivePretreat;
import com.informix.pretreatment.InformixPretreat;
import com.kingbase.pretreatment.KingBasePretreat;
import com.mongodb.pretreatment.MongoDBPretreat;
import com.mysql.pretreatment.MysqlPretreat;
import com.oracle.pretreatment.OraclePretreat;
import com.oracle.pretreatment.OracleToFilePretreat;
import com.postgresql.pretreatment.PostgresqlPretreat;
import com.sqlserver.pretreatment.SqlserverPretreat;
import com.sybase.pretreatment.SybasePretreat;
import com.teradata.pretreatment.TeradataPretreat;
import com.tidb.pretreatment.TiDBPretreat;
import com.zhhr.dao.ScanResultsMapper;
import com.zhhr.dao.SourceTargetDefMapper;
import com.zhhr.dao.TableTaskMapper;
import com.zhhr.dao.TaskMapper;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.entity.Users;
import com.zhhr.util.SpringUtil;
import com.zhhr.vo.ScanResultsBean;

/**
 * @author tzl
 *  预处理脱敏任务
 */
public class PreTableTaskManager {
	
	public static Logger logger = Logger.getLogger(PreTableTaskManager.class);
	
	public static Map<String, ThreadPool> pretreatMap = new HashMap<String, ThreadPool>(); // pretreatMap
	

	@SuppressWarnings({ "unchecked", "rawtypes" })
	public static PreMsg startPretreatment(TableTask tableTask,Users users){
		PreMsg pm = new PreMsg();
		pm.setSuccess(true);
		pm.setMsg("成功启动预处理程序");//默认值
		
		//1.检查参数
		if(null==tableTask){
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
		if(null != pretreatMap.get(tableTask.getTableId())){
			pool = new ThreadPool(tableTask.getThreadCount());
			pretreatMap.put(tableTask.getTableId(), pool);
			
		}else{
			pool = new ThreadPool(tableTask.getThreadCount());
			pretreatMap.put(tableTask.getTableId(), pool);
		}
		
		
		//2.是否可以启动预处理
		if(!checkAllowPretreat(tableTask.getTableId())){
			pm.setSuccess(false);
			pm.setMsg("该任务在运行中,不能预处理,请检查任务状态");
			return pm;
		}
		TableTaskManager.updateTableTaskStatus(tableTask.getTableId(), 1); // 1=预处理中
		
		SourceTargetDef sourceDef = getSourceTargetDef(tableTask.getSourceId());
		SourceTargetDef targetDef = getSourceTargetDef(tableTask.getTargetId());
		logger.info(tableTask.getTableName()+"预处理,已启动,请稍等...");//System.out.println();
		//获取主任务
		TaskMapper tm = (TaskMapper) SpringUtil.getBean("taskMapper");
		Task task = tm.selectByPrimaryKey(tableTask.getTaskId());
		//3.加载脱敏驱动
		if (ContantsUtils.MASKING_TYPE_DB_TO_DB.equalsIgnoreCase(task.getTaskType())) {
			//库到库预处理
			String source_database = sourceDef.getDataBase();
			String target_database = targetDef.getDataBase();
			logger.info("预处理源类型:"+source_database+"；预处理目标类型:"+target_database);		
			try {
				//zxs add 2017-02-08
				// gp数据库到库预处理执行com.greenplum.pretreatment.GreenplumToGreenplumPretreat 线程
				if("GREENPLUM".equalsIgnoreCase(source_database)&&"GREENPLUM".equalsIgnoreCase(target_database)){
					Class clazz = Class.forName("com.greenplum.pretreatment.GreenplumToGreenplumPretreat");
					Constructor constructor = clazz.getConstructor(ThreadPool.class,Task.class,SourceTargetDef.class,SourceTargetDef.class,Users.class,TableTask.class);
					GreenplumToGreenplumPretreat gptogp =(GreenplumToGreenplumPretreat) constructor.newInstance(pool,task,sourceDef,targetDef,users,tableTask);
					Thread t = new Thread(gptogp);
					t.start();
					return pm;
				}else if("AS400".equalsIgnoreCase(source_database)&&"AS400".equalsIgnoreCase(target_database)){
					Class clazz = Class.forName("com.as400.pretreatment.As400Pretreat");
					Constructor constructor = clazz.getConstructor(ThreadPool.class,Task.class,SourceTargetDef.class,SourceTargetDef.class,Users.class,TableTask.class);
					As400Pretreat as400ToAs400 =(As400Pretreat) constructor.newInstance(pool,task,sourceDef,targetDef,users,tableTask);
					Thread t = new Thread(as400ToAs400);
					t.start();
					return pm;
				}else if("BM".equalsIgnoreCase(source_database)&&"BM".equalsIgnoreCase(target_database)){
					Class clazz = Class.forName("com.bm.pretreatment.ZosPretreat");
					Constructor constructor = clazz.getConstructor(ThreadPool.class,Task.class,SourceTargetDef.class,SourceTargetDef.class,Users.class,TableTask.class);
					ZosPretreat zosPretreat =(ZosPretreat) constructor.newInstance(pool,task,sourceDef,targetDef,users,tableTask);
					Thread t = new Thread(zosPretreat);
					t.start();
					return pm;
				}else if("MYSQL".equalsIgnoreCase(source_database)&&"MYSQL".equalsIgnoreCase(target_database)){
					Class clazz = Class.forName("com.mysql.pretreatment.MysqlPretreat");
					Constructor constructor = clazz.getConstructor(ThreadPool.class,Task.class,SourceTargetDef.class,SourceTargetDef.class,Users.class,TableTask.class);
					MysqlPretreat mysqlPretreat =(MysqlPretreat) constructor.newInstance(pool,task,sourceDef,targetDef,users,tableTask);
					Thread t = new Thread(mysqlPretreat);
					t.start();
					return pm;
				}else if("POSTGRESQL".equalsIgnoreCase(source_database)&&"POSTGRESQL".equalsIgnoreCase(target_database)){
					Class clazz = Class.forName("com.postgresql.pretreatment.PostgresqlPretreat");
					Constructor constructor = clazz.getConstructor(ThreadPool.class,Task.class,SourceTargetDef.class,SourceTargetDef.class,Users.class,TableTask.class);
					PostgresqlPretreat postgresqlPretreat =(PostgresqlPretreat) constructor.newInstance(pool,task,sourceDef,targetDef,users,tableTask);
					Thread t = new Thread(postgresqlPretreat);
					t.start();
					return pm;
				}else if("INFORMIX".equalsIgnoreCase(source_database)&&"INFORMIX".equalsIgnoreCase(target_database)){
					Class clazz = Class.forName("com.informix.pretreatment.InformixPretreat");
					Constructor constructor = clazz.getConstructor(ThreadPool.class,Task.class,SourceTargetDef.class,SourceTargetDef.class,Users.class,TableTask.class);
					InformixPretreat informixPretreat =(InformixPretreat) constructor.newInstance(pool,task,sourceDef,targetDef,users,tableTask);
					Thread t = new Thread(informixPretreat);
					t.start();
					return pm;
				}else if("SQLSERVER".equalsIgnoreCase(source_database)&&"SQLSERVER".equalsIgnoreCase(target_database)){
					Class clazz = Class.forName("com.sqlserver.pretreatment.SqlserverPretreat");
					Constructor constructor = clazz.getConstructor(ThreadPool.class,Task.class,SourceTargetDef.class,SourceTargetDef.class,Users.class,TableTask.class);
					SqlserverPretreat sqlserverPretreat =(SqlserverPretreat) constructor.newInstance(pool,task,sourceDef,targetDef,users,tableTask);
					Thread t = new Thread(sqlserverPretreat);
					t.start();
					return pm;
				}else if(
						("HIVE".equalsIgnoreCase(source_database)&&"HIVE".equalsIgnoreCase(target_database))
					||("HIVE_XH".equalsIgnoreCase(source_database)&&"HIVE_XH".equalsIgnoreCase(target_database))	
						){
					Class clazz = Class.forName("com.hive.pretreatment.HiveToHivePretreat");
					Constructor constructor = clazz.getConstructor(ThreadPool.class,Task.class,SourceTargetDef.class,SourceTargetDef.class,Users.class,TableTask.class);
					DbToDbPretreat hiveP = (DbToDbPretreat) constructor.newInstance(pool,task,sourceDef,targetDef,users,tableTask);
					hiveP.start();
					return pm;
				}else if("HIVE_XH".equalsIgnoreCase(source_database)&&"HIVE_XH".equalsIgnoreCase(target_database)){
					Class clazz = Class.forName("com.hive_xh.pretreatment.HiveXhToHivePretreat");
					Constructor constructor = clazz.getConstructor(ThreadPool.class,Task.class,SourceTargetDef.class,SourceTargetDef.class,Users.class);
					HiveXhToHivePretreat hiveP = (HiveXhToHivePretreat) constructor.newInstance(pool,task,sourceDef,targetDef,users);
					hiveP.start();
					return pm;
				}
				else if("DB2DPF".equalsIgnoreCase(source_database)&&"DB2DPF".equalsIgnoreCase(target_database)){
					Class clazz = Class.forName("com.db2dpf.pretreatment.DB2DPFPretreat");
					Constructor constructor = clazz.getConstructor(ThreadPool.class,Task.class,SourceTargetDef.class,SourceTargetDef.class,Users.class,TableTask.class);
					DB2DPFPretreat db2dpfPretreat = (DB2DPFPretreat) constructor.newInstance(pool,task,sourceDef,targetDef,users,tableTask);
					Thread t = new Thread(db2dpfPretreat);
					t.start();
					return pm;
				}else if("SYBASE".equalsIgnoreCase(source_database)&&"SYBASE".equalsIgnoreCase(target_database)){
					Class clazz = Class.forName("com.sybase.pretreatment.SybasePretreat");
					Constructor constructor = clazz.getConstructor(ThreadPool.class,Task.class,SourceTargetDef.class,SourceTargetDef.class,Users.class,TableTask.class);
					SybasePretreat sybasePretreat = (SybasePretreat) constructor.newInstance(pool,task,sourceDef,targetDef,users,tableTask);
					Thread t = new Thread(sybasePretreat);
					t.start();
					return pm;
				}else if("GBASE".equalsIgnoreCase(source_database)&&"GBASE".equalsIgnoreCase(target_database)){
					Class clazz = Class.forName("com.gbase.pretreatment.GbasePretreat");
					Constructor constructor = clazz.getConstructor(ThreadPool.class,Task.class,SourceTargetDef.class,SourceTargetDef.class,Users.class,TableTask.class);
					GbasePretreat gbasePretreat = (GbasePretreat) constructor.newInstance(pool,task,sourceDef,targetDef,users,tableTask);
					Thread t = new Thread(gbasePretreat);
					t.start();
					return pm;
				}else if("ORACLE".equalsIgnoreCase(source_database)&&"ORACLE".equalsIgnoreCase(target_database)){
					Class clazz = Class.forName("com.oracle.pretreatment.OraclePretreat");
					Constructor constructor = clazz.getConstructor(ThreadPool.class,Task.class,SourceTargetDef.class,SourceTargetDef.class,Users.class,TableTask.class);
					OraclePretreat oraclePretreat = (OraclePretreat) constructor.newInstance(pool,task,sourceDef,targetDef,users,tableTask);
					Thread t = new Thread(oraclePretreat);
					t.start();
					return pm;
				}else if("Teradata".equalsIgnoreCase(source_database)&&"Teradata".equalsIgnoreCase(target_database)){
					Class clazz = Class.forName("com.teradata.pretreatment.TeradataPretreat");
					Constructor constructor = clazz.getConstructor(ThreadPool.class,Task.class,SourceTargetDef.class,SourceTargetDef.class,Users.class,TableTask.class);
					TeradataPretreat teradataPretreat =(TeradataPretreat) constructor.newInstance(pool,task,sourceDef,targetDef,users,tableTask);
					Thread t = new Thread(teradataPretreat);
					t.start();
					return pm;
				}else if("DM".equalsIgnoreCase(source_database)&&"DM".equalsIgnoreCase(target_database)){
					Class clazz = Class.forName("com.dm.pretreatment.DMPretreat");
					Constructor constructor = clazz.getConstructor(ThreadPool.class,Task.class,SourceTargetDef.class,SourceTargetDef.class,Users.class,TableTask.class);
					DMPretreat dmPretreat =(DMPretreat) constructor.newInstance(pool,task,sourceDef,targetDef,users,tableTask);
					Thread t = new Thread(dmPretreat);
					t.start();
					return pm;
				}else if("MongoDB".equalsIgnoreCase(sourceDef.getDataBase())){
					Class clazz = Class.forName("com.mongodb.pretreatment.MongoDBPretreat");
					Constructor constructor = clazz.getConstructor(ThreadPool.class,Task.class,SourceTargetDef.class,SourceTargetDef.class,Users.class,TableTask.class);
					MongoDBPretreat mongoDBPretreat = (MongoDBPretreat) constructor.newInstance(pool,task,sourceDef,targetDef,users,tableTask);
					Thread t = new Thread(mongoDBPretreat);
					t.start();
					return pm;
				}else if("KINGBASE".equalsIgnoreCase(source_database)&&"KINGBASE".equalsIgnoreCase(target_database)){
					Class clazz = Class.forName("com.kingbase.pretreatment.KingBasePretreat");
					Constructor constructor = clazz.getConstructor(ThreadPool.class,Task.class,SourceTargetDef.class,SourceTargetDef.class,Users.class,TableTask.class);
					KingBasePretreat mysqlPretreat =(KingBasePretreat) constructor.newInstance(pool,task,sourceDef,targetDef,users,tableTask);
					Thread t = new Thread(mysqlPretreat);
					t.start();
					return pm;
				}
				//zxs add end
				Class clazz = Class.forName("com.core.pretreatment.DbPretreat");
				Constructor constructor = clazz.getConstructor(ThreadPool.class,Task.class,SourceTargetDef.class,SourceTargetDef.class,Users.class,TableTask.class);
				DbPretreat dbp = (DbPretreat) constructor.newInstance(pool,task,sourceDef,targetDef,users,tableTask);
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
				// gp 库到文件 启动预处理线程
				if ("GREENPLUM".equalsIgnoreCase(sourceDef.getDataBase())) {
					clazz = Class
							.forName("com.greenplum.pretreatment.GreenplumToGreenplumPretreat");
					Constructor constructor = clazz.getConstructor(
							ThreadPool.class, Task.class,
							SourceTargetDef.class, SourceTargetDef.class,
							Users.class,TableTask.class);
					GreenplumToGreenplumPretreat gptfgp = (GreenplumToGreenplumPretreat) constructor
							.newInstance(pool, task, sourceDef, targetDef,
									users,tableTask);
					Thread t = new Thread(gptfgp);
					t.start();
					return pm;
				}else if("AS400".equalsIgnoreCase(sourceDef.getDataBase())){
					clazz = Class.forName("com.as400.pretreatment.As400Pretreat");
					Constructor constructor = clazz.getConstructor(ThreadPool.class,Task.class,SourceTargetDef.class,SourceTargetDef.class,Users.class,TableTask.class);
					As400Pretreat as400ToFile =(As400Pretreat) constructor.newInstance(pool,task,sourceDef,targetDef,users,tableTask);
					Thread t = new Thread(as400ToFile);
					t.start();
					return pm;
				}else if("ORACLE".equalsIgnoreCase(sourceDef.getDataBase())){
					clazz = Class.forName("com.oracle.pretreatment.OracleToFilePretreat");
					Constructor constructor = clazz.getConstructor(ThreadPool.class,Task.class,SourceTargetDef.class,SourceTargetDef.class,Users.class,TableTask.class);
					OracleToFilePretreat oracleToFile =(OracleToFilePretreat) constructor.newInstance(pool,task,sourceDef,targetDef,users,tableTask);
					oracleToFile.start();
					return pm;
				}else if("DB2".equalsIgnoreCase(sourceDef.getDataBase())){
					clazz = Class.forName("com.db2.pretreatment.Db2ToFilePretreat");
					Constructor constructor = clazz.getConstructor(ThreadPool.class,Task.class,SourceTargetDef.class,SourceTargetDef.class,Users.class,TableTask.class);
					Db2ToFilePretreat dbp = (Db2ToFilePretreat) constructor.newInstance(pool,task,sourceDef,targetDef,users,tableTask);
					dbp.start();
					return pm;
				}else if("DB2DPF".equalsIgnoreCase(sourceDef.getDataBase())){
					clazz = Class.forName("com.db2dpf.pretreatment.DB2DPFPretreat");
					Constructor constructor = clazz.getConstructor(ThreadPool.class,Task.class,SourceTargetDef.class,SourceTargetDef.class,Users.class,TableTask.class);
					DB2DPFPretreat db2dpfPretreat = (DB2DPFPretreat) constructor.newInstance(pool,task,sourceDef,targetDef,users,tableTask);
					Thread t = new Thread(db2dpfPretreat);
					t.start();
					return pm;
				}else if("INFORMIX".equalsIgnoreCase(sourceDef.getDataBase())){
					clazz = Class.forName("com.informix.pretreatment.InformixPretreat");
					Constructor constructor = clazz.getConstructor(ThreadPool.class,Task.class,SourceTargetDef.class,SourceTargetDef.class,Users.class,TableTask.class);
					InformixPretreat informixPretreat = (InformixPretreat) constructor.newInstance(pool,task,sourceDef,targetDef,users,tableTask);
					Thread t = new Thread(informixPretreat);
					t.start();
					return pm;
				}else if("MYSQL".equalsIgnoreCase(sourceDef.getDataBase())){
					clazz = Class.forName("com.mysql.pretreatment.MysqlPretreat");
					Constructor constructor = clazz.getConstructor(ThreadPool.class,Task.class,SourceTargetDef.class,SourceTargetDef.class,Users.class,TableTask.class);
					MysqlPretreat mysqlPretreat = (MysqlPretreat) constructor.newInstance(pool,task,sourceDef,targetDef,users,tableTask);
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
				}else if("SQLSERVER".equalsIgnoreCase(sourceDef.getDataBase())){
					clazz = Class.forName("com.sqlserver.pretreatment.SqlserverPretreat");
					Constructor constructor = clazz.getConstructor(ThreadPool.class,Task.class,SourceTargetDef.class,SourceTargetDef.class,Users.class,TableTask.class);
					SqlserverPretreat sqlserverPretreat =(SqlserverPretreat) constructor.newInstance(pool,task,sourceDef,targetDef,users,tableTask);
					Thread t = new Thread(sqlserverPretreat);
					t.start();
					return pm;
				}else if("POSTGRESQL".equalsIgnoreCase(sourceDef.getDataBase())){
					clazz = Class.forName("com.postgresql.pretreatment.PostgresqlPretreat");
					Constructor constructor = clazz.getConstructor(ThreadPool.class,Task.class,SourceTargetDef.class,SourceTargetDef.class,Users.class,TableTask.class);
					PostgresqlPretreat postgresqlPretreat =(PostgresqlPretreat) constructor.newInstance(pool,task,sourceDef,targetDef,users,tableTask);
					Thread t = new Thread(postgresqlPretreat);
					t.start();
					return pm;
				}else if("SYBASE".equalsIgnoreCase(sourceDef.getDataBase())){
					clazz = Class.forName("com.sybase.pretreatment.SybasePretreat");
					Constructor constructor = clazz.getConstructor(ThreadPool.class,Task.class,SourceTargetDef.class,SourceTargetDef.class,Users.class,TableTask.class);
					SybasePretreat sybasePretreat =(SybasePretreat) constructor.newInstance(pool,task,sourceDef,targetDef,users,tableTask);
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
					Constructor constructor = clazz.getConstructor(ThreadPool.class,Task.class,SourceTargetDef.class,SourceTargetDef.class,Users.class,TableTask.class);
					GbasePretreat gbasePretreat=(GbasePretreat) constructor.newInstance(pool,task,sourceDef,targetDef,users,tableTask);
					Thread t = new Thread(gbasePretreat);
					t.start();
					return pm;
				}else if("Teradata".equalsIgnoreCase(sourceDef.getDataBase())){
					clazz = Class.forName("com.teradata.pretreatment.TeradataPretreat");
					Constructor constructor = clazz.getConstructor(ThreadPool.class,Task.class,SourceTargetDef.class,SourceTargetDef.class,Users.class,TableTask.class);
					TeradataPretreat teradataPretreat =(TeradataPretreat) constructor.newInstance(pool,task,sourceDef,targetDef,users,tableTask);
					Thread t = new Thread(teradataPretreat);
					t.start();
					return pm;
				}else if("BM".equalsIgnoreCase(sourceDef.getDataBase())){
					clazz = Class.forName("com.bm.pretreatment.ZosPretreat");
					Constructor constructor = clazz.getConstructor(ThreadPool.class,Task.class,SourceTargetDef.class,SourceTargetDef.class,Users.class,TableTask.class);
					ZosPretreat zosPretreat =(ZosPretreat) constructor.newInstance(pool,task,sourceDef,targetDef,users,tableTask);
					Thread t = new Thread(zosPretreat);
					t.start();
					return pm;
				}else if("DM".equalsIgnoreCase(sourceDef.getDataBase())){
					clazz = Class.forName("com.dm.pretreatment.DMPretreat");
					Constructor constructor = clazz.getConstructor(ThreadPool.class,Task.class,SourceTargetDef.class,SourceTargetDef.class,Users.class,TableTask.class);
					DMPretreat dmPretreat =(DMPretreat) constructor.newInstance(pool,task,sourceDef,targetDef,users,tableTask);
					Thread t = new Thread(dmPretreat);
					t.start();
					return pm;
				}else if("MongoDB".equalsIgnoreCase(sourceDef.getDataBase())){
					clazz = Class.forName("com.mongodb.pretreatment.MongoDBPretreat");
					Constructor constructor = clazz.getConstructor(ThreadPool.class,Task.class,SourceTargetDef.class,SourceTargetDef.class,Users.class,TableTask.class);
					MongoDBPretreat mongoDBPretreat = (MongoDBPretreat) constructor.newInstance(pool,task,sourceDef,targetDef,users,tableTask);
					Thread t = new Thread(mongoDBPretreat);
					t.start();
					return pm;
				}else if("CIRRODATA".equalsIgnoreCase(sourceDef.getDataBase())){
					clazz = Class.forName("com.cirrodata.pretreatment.CirroDataToFilePretreat");
					Constructor constructor = clazz.getConstructor(ThreadPool.class,Task.class,SourceTargetDef.class,SourceTargetDef.class,Users.class,TableTask.class);
					CirroDataToFilePretreat cirroDataToFilePretreat = (CirroDataToFilePretreat) constructor.newInstance(pool,task,sourceDef,targetDef,users,tableTask);
					Thread t = new Thread(cirroDataToFilePretreat);
					t.start();
					return pm;
				}else if("OBMYSQL".equalsIgnoreCase(sourceDef.getDataBase())){
					clazz = Class.forName("com.oceanbasemysql.pretreatment.OBMysqlPretreat");
					Constructor constructor = clazz.getConstructor(ThreadPool.class,Task.class,SourceTargetDef.class,SourceTargetDef.class,Users.class);
					OBMysqlPretreat obMysqlPretreat = (OBMysqlPretreat) constructor.newInstance(pool,task,sourceDef,targetDef,users);
					Thread t = new Thread(obMysqlPretreat);
					t.start();
					return pm;
				}else if("OBORACLE".equalsIgnoreCase(sourceDef.getDataBase())){
					clazz = Class.forName("com.oceanbaseoracle.pretreatment.OBOracleToFilePretreat");
					Constructor constructor = clazz.getConstructor(ThreadPool.class,Task.class,SourceTargetDef.class,SourceTargetDef.class,Users.class);
					OBOracleToFilePretreat obOracleToFilePretreat = (OBOracleToFilePretreat) constructor.newInstance(pool,task,sourceDef,targetDef,users);
					Thread t = new Thread(obOracleToFilePretreat);
					t.start();
					return pm;
				}
			} catch (Exception e) {
				pm.setSuccess(false);
				pm.setMsg("加载驱动出错");
				e.printStackTrace();
			}

		}
		else if(ContantsUtils.MASKING_TYPE_LOCALDB.equalsIgnoreCase(task.getTaskType())){//本地脱敏预处理
			String source_database = sourceDef.getDataBase();
			logger.debug("本地脱敏预处理数据库类型:"+source_database);
			try {
				if("AS400".equalsIgnoreCase(source_database)){
					Class clazz = Class.forName("com.as400.pretreatment.As400Pretreat");
					Constructor constructor = clazz.getConstructor(ThreadPool.class,Task.class,SourceTargetDef.class,SourceTargetDef.class,Users.class,TableTask.class);
					As400Pretreat as400local =(As400Pretreat) constructor.newInstance(pool,task,sourceDef,targetDef,users,tableTask);
					Thread t = new Thread(as400local);
					t.start();
					return pm;
				}else if("INFORMIX".equalsIgnoreCase(source_database)){
					Class clazz = Class.forName("com.informix.pretreatment.InformixPretreat");
					Constructor constructor = clazz.getConstructor(ThreadPool.class,Task.class,SourceTargetDef.class,SourceTargetDef.class,Users.class,TableTask.class);
					InformixPretreat informixPretreat =(InformixPretreat) constructor.newInstance(pool,task,sourceDef,targetDef,users,tableTask);
					Thread t = new Thread(informixPretreat);
					t.start();
					return pm;
				}else if("MYSQL".equalsIgnoreCase(source_database)){
					Class clazz = Class.forName("com.mysql.pretreatment.MysqlPretreat");
					Constructor constructor = clazz.getConstructor(ThreadPool.class,Task.class,SourceTargetDef.class,SourceTargetDef.class,Users.class,TableTask.class);
					MysqlPretreat mysqlPretreat =(MysqlPretreat) constructor.newInstance(pool,task,sourceDef,targetDef,users,tableTask);
					Thread t = new Thread(mysqlPretreat);
					t.start();
					return pm;
				}else if("POSTGRESQL".equalsIgnoreCase(source_database)){
					Class clazz = Class.forName("com.postgresql.pretreatment.PostgresqlPretreat");
					Constructor constructor = clazz.getConstructor(ThreadPool.class,Task.class,SourceTargetDef.class,SourceTargetDef.class,Users.class,TableTask.class);
					PostgresqlPretreat postgresqlPretreat =(PostgresqlPretreat) constructor.newInstance(pool,task,sourceDef,targetDef,users,tableTask);
					Thread t = new Thread(postgresqlPretreat);
					t.start();
					return pm;
				}else if("SQLSERVER".equalsIgnoreCase(source_database)){
					Class clazz = Class.forName("com.sqlserver.pretreatment.SqlserverPretreat");
					Constructor constructor = clazz.getConstructor(ThreadPool.class,Task.class,SourceTargetDef.class,SourceTargetDef.class,Users.class,TableTask.class);
					SqlserverPretreat sqlserverPretreat =(SqlserverPretreat) constructor.newInstance(pool,task,sourceDef,targetDef,users,tableTask);
					Thread t = new Thread(sqlserverPretreat);
					t.start();
					return pm;
				}else if("GBASE".equalsIgnoreCase(source_database)){
					Class clazz = Class.forName("com.gbase.pretreatment.GbasePretreat");
					Constructor constructor = clazz.getConstructor(ThreadPool.class,Task.class,SourceTargetDef.class,SourceTargetDef.class,Users.class,TableTask.class);
					GbasePretreat sqlserverPretreat =(GbasePretreat) constructor.newInstance(pool,task,sourceDef,targetDef,users,tableTask);
					Thread t = new Thread(sqlserverPretreat);
					t.start();
					return pm;
				}else if("SYBASE".equalsIgnoreCase(source_database)){
					Class clazz = Class.forName("com.sybase.pretreatment.SybasePretreat");
					Constructor constructor = clazz.getConstructor(ThreadPool.class,Task.class,SourceTargetDef.class,SourceTargetDef.class,Users.class,TableTask.class);
					SybasePretreat sybasePretreat = (SybasePretreat) constructor.newInstance(pool,task,sourceDef,targetDef,users,tableTask);
					Thread t = new Thread(sybasePretreat);
					t.start();
					return pm;
				}else if("GREENPLUM".equalsIgnoreCase(source_database)){
					Class clazz = Class.forName("com.greenplum.pretreatment.GreenplumToGreenplumPretreat");
					Constructor constructor = clazz.getConstructor(ThreadPool.class,Task.class,SourceTargetDef.class,SourceTargetDef.class,Users.class,TableTask.class);
					GreenplumToGreenplumPretreat gptogp =(GreenplumToGreenplumPretreat) constructor.newInstance(pool,task,sourceDef,targetDef,users,tableTask);
					Thread t = new Thread(gptogp);
					t.start();
					return pm;
				}else if("ORACLE".equalsIgnoreCase(source_database)){
					Class clazz = Class.forName("com.oracle.pretreatment.OraclePretreat");
					Constructor constructor = clazz.getConstructor(ThreadPool.class,Task.class,SourceTargetDef.class,SourceTargetDef.class,Users.class,TableTask.class);
					OraclePretreat oraclePretreat = (OraclePretreat) constructor.newInstance(pool,task,sourceDef,targetDef,users,tableTask);
					Thread t = new Thread(oraclePretreat);
					t.start();
					return pm;
				}else if("DB2DPF".equalsIgnoreCase(source_database)){
					Class clazz = Class.forName("com.db2dpf.pretreatment.DB2DPFPretreat");
					Constructor constructor = clazz.getConstructor(ThreadPool.class,Task.class,SourceTargetDef.class,SourceTargetDef.class,Users.class,TableTask.class);
					DB2DPFPretreat db2dpfPretreat = (DB2DPFPretreat) constructor.newInstance(pool,task,sourceDef,targetDef,users,tableTask);
					Thread t = new Thread(db2dpfPretreat);
					t.start();
					return pm;
				}else if("Teradata".equalsIgnoreCase(sourceDef.getDataBase())){
					Class clazz = Class.forName("com.teradata.pretreatment.TeradataPretreat");
					Constructor constructor = clazz.getConstructor(ThreadPool.class,Task.class,SourceTargetDef.class,SourceTargetDef.class,Users.class,TableTask.class);
					TeradataPretreat teradataPretreat =(TeradataPretreat) constructor.newInstance(pool,task,sourceDef,targetDef,users,tableTask);
					Thread t = new Thread(teradataPretreat);
					t.start();
					return pm;
				}else if("DM".equalsIgnoreCase(sourceDef.getDataBase())){
					Class clazz = Class.forName("com.dm.pretreatment.DMPretreat");
					Constructor constructor = clazz.getConstructor(ThreadPool.class,Task.class,SourceTargetDef.class,SourceTargetDef.class,Users.class,TableTask.class);
					DMPretreat dmPretreat =(DMPretreat) constructor.newInstance(pool,task,sourceDef,targetDef,users,tableTask);
					Thread t = new Thread(dmPretreat);
					t.start();
					return pm;
				}
				Class clazz = Class.forName("com.core.pretreatment.DbPretreat");
				Constructor constructor = clazz.getConstructor(ThreadPool.class,Task.class,SourceTargetDef.class,SourceTargetDef.class,Users.class,TableTask.class);
				DbPretreat dbp = (DbPretreat) constructor.newInstance(pool,task,sourceDef,targetDef,users,tableTask);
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
				}else if("X".equalsIgnoreCase(sourceDef.getFileHeader())){//中信XML文件预处理
					clazz = Class.forName("plugin.pretreatment.ZxXmlPretreat");
				}
				//List<ScanResultsBean> list = getScanResult(task.getId());
				
				Constructor constructor = clazz.getConstructor(ThreadPool.class,Task.class,SourceTargetDef.class,SourceTargetDef.class,Users.class,List.class,TableTask.class);
				AbstractFileToFilePretreat fileP = (AbstractFileToFilePretreat) constructor.newInstance(pool,task,sourceDef,targetDef,users,list,tableTask);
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
					Class clazz = Class.forName("com.core.pretreatment.DbPretreat");
					Constructor constructor = clazz.getConstructor(ThreadPool.class,Task.class,SourceTargetDef.class,SourceTargetDef.class,Users.class,TableTask.class);
					DbPretreat dbp = (DbPretreat) constructor.newInstance(pool,task,sourceDef,targetDef,users,tableTask);
					dbp.start();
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
	public static boolean checkAllowPretreat(String tableTaskId) {
		TableTaskMapper tm = (TableTaskMapper)SpringUtil.getBean("tableTaskMapper");
		//状态：0初始化；1.预处理中;2预处理完成;3执行中；4成功；5失败；6暂停；7停止；8禁用；9完成
		TableTask tableTask = tm.selectByPrimaryKey(tableTaskId);
		if(1==tableTask.getStatus() || 3==tableTask.getStatus() || 6 ==tableTask.getStatus()
				|| 14 ==tableTask.getStatus()|| 12 ==tableTask.getStatus()|| 8 ==tableTask.getStatus()
				|| 16 ==tableTask.getStatus()|| 19 ==tableTask.getStatus()|| 20 ==tableTask.getStatus()
				|| 21 ==tableTask.getStatus()|| 23 ==tableTask.getStatus()|| 25 ==tableTask.getStatus()
				|| 27 ==tableTask.getStatus()|| 29 ==tableTask.getStatus()|| 31 ==tableTask.getStatus()){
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
	
}
