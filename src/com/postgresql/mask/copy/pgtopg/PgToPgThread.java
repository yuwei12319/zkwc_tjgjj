package com.postgresql.mask.copy.pgtopg;

import java.util.Date;

import org.apache.log4j.Logger;

import com.core.mask.DbToDbThread;
import com.core.mask.TableTaskManager;
import com.postgresql.mask.copy.PostgreSQLDatabase;
import com.postgresql.mask.copy.PostgreSQLMasking;
import com.postgresql.mask.copy.PostgreSQLProfile;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;

/**
 * gp脱敏线程
 * @author tzl
 */
public class PgToPgThread extends DbToDbThread implements Runnable {

	Logger logger = Logger.getLogger(PgToPgThread.class);
	
	private PostgreSQLProfile profile;//脱敏所需的信息
	private PostgreSQLDatabase psqldb_source;//源库信息
	private PostgreSQLDatabase psqldb_target;//目标库信息
	private TableTask tableTask;//表任务
	private String databasecharacter;//数据库字符集
	private Task task;
	
	public PgToPgThread(PostgreSQLProfile profile, PostgreSQLDatabase psqldb_source,
			PostgreSQLDatabase psqldb_target,TableTask tableTask,String databasecharacter,Task task) {
		this.profile=profile;
		this.psqldb_source = psqldb_source;
		this.psqldb_target = psqldb_target;
		this.tableTask=tableTask;
		this.databasecharacter=databasecharacter;
		this.task = task;
	}

	public void run() {
		//更新表状态为执行中
		super.updateTableTaskStatus(this.tableTask.getTableId(), 8, 3);
	
		//执行脱敏
		PostgreSQLMasking psqlMasking = new PostgreSQLMasking(profile, psqldb_source,psqldb_target,databasecharacter,tableTask,task);
		long retNumber= psqlMasking.mask();
		if(-1l==retNumber){//脱敏失败
			//更新表任务状态(任务成功)
			TableTask table=new TableTask();
			table.setTableId(tableTask.getTableId());
			table.setStatus(5);//失败
			table.setEndDate(new Date());
			TableTaskManager.updateTableTask(table);
		}else{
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