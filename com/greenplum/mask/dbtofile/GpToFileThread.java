package com.greenplum.mask.dbtofile;

import org.apache.log4j.Logger;

import com.core.mask.DbToDbThread;
import com.greenplum.mask.dbtodb.PostgreSQLDatabase;
import com.greenplum.mask.dbtodb.PostgreSQLMasking;
import com.greenplum.mask.dbtodb.PostgreSQLProfile;
import com.zhhr.entity.TableTask;

/**
 * gp脱敏线程
 * @author tzl
 */
public class GpToFileThread extends DbToDbThread implements Runnable {

	Logger logger = Logger.getLogger(GpToFileThread.class);
	
	private PostgreSQLProfile profile;//脱敏所需的信息
	private PostgreSQLDatabase psqldb_source;//源库信息
	private TableTask tableTask;//表任务
	public GpToFileThread(PostgreSQLProfile profile, PostgreSQLDatabase psqldb_source,TableTask tableTask) {
		this.profile=profile;
		this.psqldb_source=psqldb_source;
		this.tableTask=tableTask;
	}

	public void run() {
		//更新表状态为执行中
		super.updateTableTaskStatus(this.tableTask.getTableId(), 8, 3);
		//执行脱敏
		PostgreSQLMasking psqlMasking = new PostgreSQLMasking(profile, psqldb_source);
		long retNumber= psqlMasking.mask();
		
		//更新表任务状态(任务成功)
		
		
	}

}
