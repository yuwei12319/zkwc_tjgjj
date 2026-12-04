package com.greenplum.mask.dblocal;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Date;
import java.util.Map;

import org.apache.log4j.Logger;

import beans.JavaClassReaderInterface;

import com.core.mask.DbToDbThread;
import com.core.mask.TableTaskManager;
import com.core.pool.ThreadPool;
import com.core.utils.ContantsUtils;
import com.core.utils.Helper;
import com.greenplum.mask.dbtodb.PostgreSQLDatabase;
import com.greenplum.mask.dbtodb.PostgreSQLMasking;
import com.greenplum.mask.dbtodb.PostgreSQLProfile;
import com.zhhr.dao.SourceTargetDefMapper;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.SpringUtil;

/**
 * pg复制线程
 * @author tzl
 */
public class GpLocalCopyThread extends DbToDbThread implements Runnable {

	Logger logger = Logger.getLogger(GpLocalCopyThread.class);
	
	private PostgreSQLProfile profile;//脱敏所需的信息
	private PostgreSQLDatabase psqldb_source;//源库信息
	private PostgreSQLDatabase psqldb_target;//目标库信息
	private TableTask tableTask;//表任务
	private String databasecharacter;//数据库字符集
	private Task task;
	private ThreadPool maskingPool;//脱敏线程池
	private String tableTmp;//临时表名
	private String realPath;
	
	public Connection getGpConnection(SourceTargetDef sourceTargetDef) {
		Connection conn =null;
		PostgreSQLDatabase postgreSQLDatabase = new PostgreSQLDatabase(sourceTargetDef.getIpAddress(),sourceTargetDef.getPortNumber().toString(),sourceTargetDef.getDatabaseName(),sourceTargetDef.getDatabaseUser(),sourceTargetDef.getDatabasePassword());
		conn = postgreSQLDatabase.getConnection();
		return conn;
	
	}
	
	/**
	 * 获取源和目标的信息
	 * @param sourceTargetId
	 * @return
	 */
	public SourceTargetDef getConnectionInfo(String sourceTargetId) {
		SourceTargetDefMapper stdm = (SourceTargetDefMapper) SpringUtil
				.getBean("sourceTargetDefMapper");
		SourceTargetDef std = stdm.selectByPrimaryKey(sourceTargetId);
		return std;
	}
	
	public GpLocalCopyThread(PostgreSQLProfile profile, PostgreSQLDatabase psqldb_source,
			PostgreSQLDatabase psqldb_target,TableTask tableTask,String databasecharacter,Task task,
			ThreadPool maskingPool,String tableTmp,String realPath) {
		this.profile=profile;
		this.psqldb_source = psqldb_source;
		this.psqldb_target = psqldb_target;
		this.tableTask=tableTask;
		this.databasecharacter=databasecharacter;
		this.task = task;
		this.maskingPool = maskingPool;
		this.tableTmp = tableTmp;
		this.realPath = realPath;
	}
	
	public void run() {
		//更新表状态为执行中
		super.updateTableTaskStatus(this.tableTask.getTableId(), 8, 3);
		logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"复制线程开始!");
		//执行复制
		PostgreSQLMasking psqlMasking = new PostgreSQLMasking(profile, psqldb_source,psqldb_target,databasecharacter,tableTask,task);
		long retNumber= psqlMasking.mask();
		if(-1l==retNumber){//复制到临时表失败
			TableTask table=new TableTask();
			table.setTableId(tableTask.getTableId());
			table.setStatus(5);//失败
			table.setEndDate(new Date());
			TableTaskManager.updateTableTask(table);
			logger.error(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"copy方式复制到临时表失败!");
			Helper.insertTableErrorInf(task, table, tableTmp, "", "", 0, "copy方式复制到临时表失败");
		}else{
			//复制到临时表成功,执行脱敏
			//清除原表数据
			Connection sourceConn = null;
			Statement delStat = null;
			// 目标表名
			String targetName ="\"" + tableTask.getTableOwner() + "\".\""
				+ tableTask.getTableName() + "\"";
			// 获取源和目标的连接
			SourceTargetDef sourceDef = this.getConnectionInfo(task.getSourceId());
			try {
				sourceConn = getGpConnection(sourceDef);
				delStat = sourceConn.createStatement();
				// 删除原表数据
				delStat = sourceConn.createStatement();
				delStat.execute("truncate table " + targetName);
			} catch (Exception e) {
				logger.error(this.tableTask.getTableName()+"复制线程::retCode=8994;retMessage=删除原表数据出现错误:"+ e.getMessage());
				super.updateTableTaskStatus(this.tableTask.getTableId(),3,5);
				super.updateTableTaskStatus(this.tableTask.getTableId(), 
						"删除原表数据出现错误:"+ e.getMessage(), 5);
				Helper.insertTableErrorInf(task, tableTask,tableTmp, "","", 0, "copy方式删除原表数据异常:"+e.getMessage());
				return;
			}finally{
				try {
					if(null != sourceConn){
						sourceConn.close();
						sourceConn = null;
					}
					if(null != delStat){
						delStat.close();
						delStat = null;
					}
				} catch (SQLException e) {
					e.printStackTrace();
				}
			}
			// 创建源
			PostgreSQLDatabase psqldb_source = new PostgreSQLDatabase(sourceDef
					.getIpAddress(), sourceDef.getPortNumber() + "", sourceDef
					.getDatabaseName(), sourceDef.getDatabaseUser(), sourceDef
					.getDatabasePassword());
			//创建目标(和源相同)
			PostgreSQLDatabase psqldb_target = new PostgreSQLDatabase(sourceDef
					.getIpAddress(), sourceDef.getPortNumber() + "", sourceDef
					.getDatabaseName(), sourceDef.getDatabaseUser(), sourceDef
					.getDatabasePassword());
			
			// 获取执行线程数
			Integer threadCount = 1;

			// 获取数据库字符集
			String databasecharacter = sourceDef.getFileCharset();

			String interfaceUrl = this.realPath + "/WEB-INF/classes/beans/";// set算法接口的路径
			String LOG_FILE_PATH = ParamUtil.getParamValue("LOG_FILE_PATH");
			
			// 设置参数
			PostgreSQLProfile profile = new PostgreSQLProfile();
			profile.setThreadNumber(threadCount);// 线程数
			profile.setLoadTable(tableTmp);//临时表名就是源
			// profile.setPartitionExecuted(true);//分区执行 
			profile.setLoadTableSql("select * from "+tableTmp);
			profile.setTargetTable(targetName);
			profile.setErrorTable("product_error");
			Helper helper = new Helper();
			// 获取列名和算法名称的map
			Map<String, String> maskInfo = null;
			Map<String, JavaClassReaderInterface[]> ruleAssignsMap = null;
			try {
				maskInfo = helper.getMaskInfo(tableTask.getTableId());
				ruleAssignsMap = helper.getRuleAssignsMap(LOG_FILE_PATH,
						interfaceUrl, tableTask.getTableId(), threadCount);
			} catch (Exception e) {
				TableTask table_tem = new TableTask();
				table_tem.setTableId(tableTask.getTableId());
				table_tem.setStartDate(new Date());
				table_tem.setEndDate(new Date());
				table_tem.setRetmessage("获取列名或算法名称异常:" + e.getMessage());
				table_tem.setStatus(5);// 失败
				TableTaskManager.updateTableTask(table_tem);
				logger.error("获取列名或算法名称异常");
				Helper.insertTableErrorInf(task, tableTask, "", "", "", 0,
						"获取列名或算法名称异常:" + e.getMessage());
				return;
			}

			profile.setMaskMethodPairs(maskInfo);
			profile.setMethodPool(ruleAssignsMap);

			// 将任务添加进线程池
			GpLocalMaskThread pgToPgThread = new GpLocalMaskThread(profile,
					psqldb_source, psqldb_target, tableTask, databasecharacter,
					task,tableTmp);
			while (true) {
				if (this.maskingPool.IS_POOL_STOP) {
					break;
				}
				try {
					Thread.sleep(1000);
				} catch (InterruptedException e) {
					e.printStackTrace();
				}
				if (this.maskingPool.taskQueue.size() <= ContantsUtils.QUEUE_SIZE) {
					this.maskingPool.addExecuteTask(pgToPgThread);
					logger.info("PG:" + tableTask.getTableOwner() + "."
									+ tableTask.getTableName() + "脱敏线程加入线程池..");
					break;
				}
			}
		}
	}
}