package com.greenplum.mask.dblocal;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Date;

import org.apache.log4j.Logger;

import com.core.mask.DbToDbThread;
import com.core.mask.TableTaskManager;
import com.core.utils.Helper;
import com.greenplum.mask.dbtodb.PostgreSQLDatabase;
import com.greenplum.mask.dbtodb.PostgreSQLMasking;
import com.greenplum.mask.dbtodb.PostgreSQLProfile;
import com.zhhr.dao.SourceTargetDefMapper;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.util.SpringUtil;

/**
 * pg脱敏线程
 * @author tzl
 */
public class GpLocalMaskThread extends DbToDbThread implements Runnable {

	Logger logger = Logger.getLogger(GpLocalMaskThread.class);
	
	private PostgreSQLProfile profile;//脱敏所需的信息
	private PostgreSQLDatabase psqldb_source;//源库信息
	private PostgreSQLDatabase psqldb_target;//目标库信息
	private TableTask tableTask;//表任务
	private String databasecharacter;//数据库字符集
	private Task task;
	private String tableTmp;//临时表名
	
	public GpLocalMaskThread(PostgreSQLProfile profile, PostgreSQLDatabase psqldb_source,
			PostgreSQLDatabase psqldb_target,TableTask tableTask,String databasecharacter,Task task,String tableTmp) {
		this.profile=profile;
		this.psqldb_source = psqldb_source;
		this.psqldb_target = psqldb_target;
		this.tableTask=tableTask;
		this.databasecharacter=databasecharacter;
		this.task = task;
		this.tableTmp = tableTmp;
	}

	public Connection getGpConnection(String sourceTargetId) {
		SourceTargetDefMapper stdm = (SourceTargetDefMapper) SpringUtil
				.getBean("sourceTargetDefMapper");
		SourceTargetDef sourceTargetDef = stdm.selectByPrimaryKey(sourceTargetId);
		Connection conn =null;
		PostgreSQLDatabase postgreSQLDatabase = new PostgreSQLDatabase(sourceTargetDef.getIpAddress(),sourceTargetDef.getPortNumber().toString(),sourceTargetDef.getDatabaseName(),sourceTargetDef.getDatabaseUser(),sourceTargetDef.getDatabasePassword());
		conn = postgreSQLDatabase.getConnection();
		return conn;
	}
	
	public void run() {
		//更新表状态为执行中
		super.updateTableTaskStatus(this.tableTask.getTableId(), 8, 3);
	
		//执行脱敏
		PostgreSQLMasking psqlMasking = new PostgreSQLMasking(profile, psqldb_source,psqldb_target,databasecharacter,tableTask,task);
		long retNumber= psqlMasking.mask();
		if(-1l==retNumber){//脱敏失败
			//更新表任务状态
			TableTask table=new TableTask();
			table.setTableId(tableTask.getTableId());
			table.setStatus(5);//失败
			table.setEndDate(new Date());
			TableTaskManager.updateTableTask(table);
		}else{
			if ("Y".equalsIgnoreCase(task.getDropTmp())) {
				// 删除临时表
				Connection sourceConn = null;
				Statement delStat = null;
				try {
					sourceConn = getGpConnection(this.tableTask.getSourceId());
					delStat = sourceConn.createStatement();
					// 删除临时表
					delStat = sourceConn.createStatement();
					delStat.execute("drop table " + tableTmp);
				} catch (Exception e) {
					logger.error(this.tableTask.getTableName()
							+ "脱敏线程;retMessage=删除临时表出现错误:" + e.getMessage());
					// 更新表任务状态
					TableTask table = new TableTask();
					table.setTableId(tableTask.getTableId());
					table.setStatus(5);// 失败
					table.setEndDate(new Date());
					table.setRetmessage("copy方式删除临时表异常:" + e.getMessage());
					TableTaskManager.updateTableTask(table);
					Helper.insertTableErrorInf(task, tableTask, tableTmp, "",
							"", 0, "copy方式删除临时表异常:" + e.getMessage());
					return;
				} finally {
					try {
						if (null != sourceConn) {
							sourceConn.close();
							sourceConn = null;
						}
						if (null != delStat) {
							delStat.close();
							delStat = null;
						}
					} catch (SQLException e) {
						e.printStackTrace();
					}
				}
			}
			//更新表任务状态(任务成功)
			TableTask table=new TableTask();
			table.setTableId(tableTask.getTableId());
			table.setStatus(4);//成功
			table.setTargetCount(retNumber);
			table.setEndDate(new Date());
			TableTaskManager.updateTableTask(table);
		}
		super.updateTaleHis(tableTask, task);
	}

}