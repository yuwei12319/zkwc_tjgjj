package com.core.scan;

import java.lang.reflect.Constructor;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ThreadPoolExecutor;

import com.zhhr.util.HttpUtils;
import org.apache.log4j.Logger;
import com.core.mask.bean.TaskMsg;
import com.core.pool.PausableThreadPoolExecutor;
import com.core.pool.ThreadPool;
import com.zhhr.dao.ScanTaskMapper;
import com.zhhr.entity.ScanTask;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.TaskHis;
import com.zhhr.entity.Users;
import com.zhhr.util.SpringUtil;
import com.zhhr.util.TaskHisUtil;

/**
 * @author yuwei
 *
 *2016-12-16 上午10:24:01
 */
public class ScanTaskManager {
	
	 private static Logger logger = Logger.getLogger(ScanTaskManager.class);  
	

	 public static Map<String,ThreadPool> scanTaskMap = new HashMap<String,ThreadPool>(); //scanTaskMap pool
	 
	 private static Boolean isRestart=false;
	 /* 
     * 启动扫描任务
	 * @see java.util.concurrent.Callable#call()
	 */
	@SuppressWarnings("unchecked")
	public synchronized static TaskMsg startTask(ScanTask scanTask,Users users,SourceTargetDef sourceDef,String realPath){
		    
			TaskMsg msg = new TaskMsg();
			
			//1.检查参数
			ScanTaskMapper scanTaskDm=(ScanTaskMapper) SpringUtil.getBean("scanTaskMapper");
			
			//查询该任务是否正在执行中
			int count=-1;
			if(isRestart){
				count=0;
				isRestart=false;
			}else{
				count = scanTaskDm.getTaskByscanTaskIdAndStatus(scanTask.getScanTaskId());
			}
			if(count>0){
				msg.setSuccess(false);
				msg.setMsg("任务正在执行中!,请勿重复点击!");
				return msg;
			}

			
			msg.setSuccess(true);
			msg.setMsg("启动任务成功");//传给前台的信息 赋予默认值和默认信息。
			ThreadPool scanThreadPool = null;
			if(null!=scanTaskMap.get(scanTask.getScanTaskId())){
				scanThreadPool = scanTaskMap.get(scanTask.getScanTaskId());
				PausableThreadPoolExecutor executor = scanThreadPool.pausableThreadPool;
				if(executor.getPauseState()){
					executor.resume();
					msg.setSuccess(true);
					msg.setMsg("任务开始继续执行");

					String localIP = HttpUtils.getLocalIP();
					scanTask.setExecuteCondition(localIP);//执行条件字段  放ip
					logger.info("taskID=:" + scanTask.getScanTaskId() + "|localIP=:" + localIP);

					//2.修改任务状态
					scanTask.setStartDate(new Date());
					scanTask.setStatus(1);
					scanTask.setSumTotal(1);
					scanTask.setCompleteTotal(0);
					scanTask.setRetmessage(" ");
					scanTaskDm.updateByPrimaryKeySelective(scanTask);
					
					return msg;
				}
				
			}else{
				scanThreadPool = new ThreadPool(scanTask.getThreadCount());
				scanTaskMap.put(scanTask.getScanTaskId(), scanThreadPool);
			}
			
		
		//String sourceTargetId = scanTask.getSourceTargetId();
		//HD_SOURCE_TARGET_DEF
		//MEDIA_TYPE
		//介质类型：DB数据库；FILE文件
		
		String media_type = sourceDef.getMediaType();//DB数据库；FILE文件
		String data_base = sourceDef.getDataBase();//数据库类型:ORACLE；DB2；MYSQL；SERVERSQL；GBASE；  

		String localIP = HttpUtils.getLocalIP();
		scanTask.setExecuteCondition(localIP);//执行条件字段  放ip
		logger.info("taskID=:" + scanTask.getScanTaskId() + "|localIP=:" + localIP);
		//2.修改任务状态
		scanTask.setStartDate(new Date());
		scanTask.setStatus(1);
		scanTask.setSumTotal(1);
		scanTask.setCompleteTotal(0);
		scanTask.setRetmessage(" ");
		scanTaskDm.updateByPrimaryKeySelective(scanTask);

		
		TaskHis taskHis = null;
		ScanTaskMapper tm = (ScanTaskMapper)SpringUtil.getBean("scanTaskMapper");
		//记录操作日志===主任务====begin=========
		try {
			taskHis = TaskHisUtil.scanTaskTotaskHis(tm.selectByPrimaryKey(scanTask.getScanTaskId()));
			//taskHis.setSumTotal(list.size());
			TaskHisUtil.insert(taskHis);
			scanTask.setScanTaskHisId(taskHis.getId());
			tm.updateByPrimaryKey(scanTask);
		} catch (Exception e) {
			e.printStackTrace();
			logger.info("<"+scanTask.getScanTaskName()+"> 记录主任务操作日志失败");
		}
		//==============end===================
		
		
		scanTask.setRealPath(realPath);
		
		//3.加载扫描驱动
		if(media_type.equals("FILE")){//文件扫描
			logger.info(">>文件扫描任务["+scanTask.getScanTaskName()+"]开始：：");
			   Class clazz;
			try {
				clazz = Class.forName("com.file.scan.FileScan");
				 Constructor constructor = clazz.getConstructor(ThreadPool.class,ScanTask.class,Users.class,SourceTargetDef.class);
				   AbstractScanTask scanTask1 = (AbstractScanTask) constructor.newInstance(scanThreadPool,scanTask,users,sourceDef);
				   scanTask1.start();
			} catch (Exception e) {
				msg.setSuccess(false);
				msg.setMsg("加载文件目标驱动出错!");
				e.printStackTrace();
			}
			   
			   return msg;
			
		}//3.加载扫描驱动
		if(media_type.equals("SFTP")){//文件扫描  SFTPFILE   FILE
			logger.info(">>文件扫描任务["+scanTask.getScanTaskName()+"]开始：：");
			
			   Class clazz;
			try {
				clazz = Class.forName("com.sftpfile.scan.SftpFileScan");
				 Constructor constructor = clazz.getConstructor(ThreadPool.class,ScanTask.class,Users.class,SourceTargetDef.class);
				 
				   AbstractScanTask scanTask1 = (AbstractScanTask) constructor.newInstance(scanThreadPool,scanTask,users,sourceDef);
				   scanTask1.start();
			} catch (Exception e) {
				msg.setSuccess(false);
				msg.setMsg("加载文件目标驱动出错!");
				e.printStackTrace();
			}
			   
			   return msg;
			
		}else if(media_type.equals("DB")){//数据库扫描
		
			  Class clazz =null;
			  try {
					if( data_base.equals("ORACLE")){//ORACLE
						   clazz = Class.forName("com.oracle.scan.OracleScan");
					}else if(data_base.equals("DB2")){//DB2
						   clazz = Class.forName("com.db2.scan.DB2Scan");
					}else if(data_base.equals("GREENPLUM")){
						   clazz = Class.forName("com.greenplum.scan.GreenPlumScan");
					}else if(data_base.equals("AS400")){
						   clazz = Class.forName("com.as400.scan.As400Scan");
					}else if(data_base.equals("SYBASE")){
						   clazz = Class.forName("com.sybase.scan.SybaseScan");
					} else if(data_base.equals("SQLSERVER")){
						   clazz = Class.forName("com.sqlserver.scan.SqlserverScan");
					}else if(data_base.equals("INFORMIX")){
						   clazz = Class.forName("com.informix.scan.InformixScan");
					}else if(data_base.equals("MYSQL")){
						   clazz = Class.forName("com.mysql.scan.MysqlScan");
					}else if(data_base.equals("TiDB")){
						   clazz = Class.forName("com.tidb.scan.TiDBScan");
					}else if(data_base.equals("POSTGRESQL")){
						   clazz = Class.forName("com.postgresql.scan.PostgresqlScan");
					}else if(data_base.equals("BM")){
						   clazz = Class.forName("com.bm.scan.BMScan");
					}else if(data_base.equals("HIVE")){
						   clazz = Class.forName("com.hive.scan.HiveScan");
					}else if(data_base.equals("HIVE_XH")){
						   clazz = Class.forName("com.hive_xh.scan.HiveXhScan");
					}else if(data_base.equals("DB2DPF")){
						   clazz = Class.forName("com.db2dpf.scan.DB2DPFScan");
					}else if(data_base.equals("GBASE")){
						   clazz = Class.forName("com.gbase.scan.GbaseScan");
					}else if(data_base.equals("TERADATA")){
							clazz = Class.forName("com.teradata.scan.TeradataScan");
					}else if(data_base.equals("DM")){
						clazz = Class.forName("com.dm.scan.DMScan");
					}else if(data_base.equals("UXDB")){
						clazz = Class.forName("com.ux.scan.UxDBScan");
					}else if(data_base.equals("MongoDB")){
						clazz = Class.forName("com.mongodb.scan.MongoDBScan");
					}else if(data_base.equals("HBASE")){
						clazz = Class.forName("com.hbase.scan.HbaseScan");
					}else if(data_base.equals("KINGBASE")){
						clazz = Class.forName("com.kingbase.scan.KingBaseScan");
					}else if(data_base.equals("CIRRODATA")){
						clazz = Class.forName("com.cirrodata.scan.CirroDataScan");
					}else if(data_base.equals("OBORACLE")){
						clazz = Class.forName("com.oceanbaseoracle.scan.OBOracleScan");
					}else if(data_base.equals("OBMYSQL")){
						clazz = Class.forName("com.oceanbasemysql.scan.OBMysqlScan");
					}else{
						logger.error("扫描任务失败retCode=9999；retMessage=扫描任务失败，暂不支持该数据库类型扫描data_base=["+data_base+"]");
						msg.setSuccess(false);
						msg.setMsg("暂不支持该数据库类型扫描["+data_base+"]");
						return msg;
						
					}
					
					 Constructor constructor = clazz.getConstructor(ThreadPool.class,ScanTask.class,Users.class,SourceTargetDef.class);
					   AbstractScanTask scanTask1 = (AbstractScanTask) constructor.newInstance(scanThreadPool,scanTask,users,sourceDef);
					   scanTask1.start();
			
				} catch (Exception e) {
					e.printStackTrace();
					msg.setSuccess(false);
					msg.setMsg("加载文件目标驱动出错!");
					
					 return msg;
				}
				
				msg.setSuccess(true);
				msg.setMsg("扫描任务启动成功!");
				
			  
		
		}else if(media_type.equals("HDFS")){

			logger.info("加载HDFS扫描程序");
			try {
				 Class clazz = Class.forName("com.hdfs.scan.HdfsScan");
				 Constructor constructor = clazz.getConstructor(ThreadPool.class,ScanTask.class,Users.class,SourceTargetDef.class);
				 AbstractScanTask hdfsScan = (AbstractScanTask) constructor.newInstance(scanThreadPool,scanTask,users,sourceDef);
				 hdfsScan.start();
			} catch (Exception e) {
				msg.setSuccess(false);
				msg.setMsg("加载HDFS驱动出错!");
				e.printStackTrace();
			}
			   
			return msg;
		}
		return msg;
	
	}
	
	
	/**
	 * 暂停任务
	 * @param task
	 * @return
	 */
	public synchronized static TaskMsg pauseTask(ScanTask task){
		TaskMsg msg =new TaskMsg();
		
		ThreadPool pool = scanTaskMap.get(task.getScanTaskId());
		if (null != pool) {
			PausableThreadPoolExecutor executor = pool.pausableThreadPool;
			executor.pause();
			msg.setSuccess(true);
			msg.setMsg("暂停成功");
			ScanTaskMapper scanTaskMapper=(ScanTaskMapper) SpringUtil.getBean("scanTaskMapper");
			ScanTask scanTask=new ScanTask();
			scanTask.setStatus(4);
			scanTask.setScanTaskId(task.getScanTaskId());
			scanTaskMapper.updateByPrimaryKeySelective(scanTask);
		}
		else{
			msg.setSuccess(false);
			msg.setMsg("暂停失败");
		}

		return msg;
		
	}
	/**停止任务
	 * @param task
	 * @return
	 */
	public synchronized static TaskMsg stopTask(ScanTask task){
		TaskMsg msg = new TaskMsg();
		ThreadPool pool = scanTaskMap.get(task.getScanTaskId());
		if (null != pool) {
			ThreadPoolExecutor executor = pool.pausableThreadPool;
			if(null!=executor){
				executor.shutdownNow();
				pool.IS_POOL_STOP = true;//跳出正在运行的线程
				while(executor.isTerminated()){
					scanTaskMap.remove(task.getScanTaskId());
					pool.destroyPool();
					break;
				}
			}

			//修改扫描任务状态
			ScanTaskMapper scanTaskMapper=(ScanTaskMapper) SpringUtil.getBean("scanTaskMapper");
			ScanTask scanTask=new ScanTask();
			scanTask.setStatus(5);
			scanTask.setScanTaskId(task.getScanTaskId());
			scanTaskMapper.updateByPrimaryKeySelective(scanTask);

			scanTaskMap.remove(task.getScanTaskId());

			msg.setSuccess(true);
			msg.setMsg("停止成功");
		}
		else{
			msg.setSuccess(true);
			msg.setMsg("该任务已经停止");
		}

		return msg;
	}
	/**
	 * 重新执行
	 * @param task
	 * @return
	 */
	public synchronized static TaskMsg restartTask(ScanTask scanTask,Users users,SourceTargetDef sourceDef,String realPath){
		isRestart=true;
		stopTask(scanTask);
		startTask(scanTask, users, sourceDef,realPath);
		
		TaskMsg msg =new TaskMsg();
    	msg.setSuccess(true);
		msg.setMsg("重新执行成功");
		return msg;
	}
	
    /**
     * 重新设置线程池大小
     * @param taskId
     * @return
     */
    public synchronized static TaskMsg resetThreadPoolSize(String taskId){
    	TaskMsg msg =new TaskMsg();
    	msg.setSuccess(true);
		msg.setMsg("设置线程池大小成功");
		ThreadPool pool = scanTaskMap.get(taskId);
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
   
	
	

}
