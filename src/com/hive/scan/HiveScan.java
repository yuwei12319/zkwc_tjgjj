package com.hive.scan;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;

import org.apache.log4j.Logger;
import com.core.pool.ThreadPool;
import com.core.scan.AbstractScanTask;
import com.core.utils.DBUtils;
import com.core.utils.RetMsg;
import com.zhhr.entity.ScanTask;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.Users;

/**
 * @author yuwei
 * 
 *         2016-12-15 上午10:54:59
 */

public class HiveScan extends AbstractScanTask {

	private static Logger logger = Logger.getLogger(HiveScan.class);

	private ThreadPool scanThreadPool = null;

	private ScanTask scanTask;

	private Users users;

	private SourceTargetDef sourceTargetDef;

	public HiveScan(ThreadPool pool, ScanTask task, Users user,
			SourceTargetDef sourceTargetDef) {
		this.scanThreadPool = pool;
		this.scanTask = task;
		this.users = user;
		this.sourceTargetDef = sourceTargetDef;
	}

	public void run() {
		logger.info("HIVE扫描开始！！");
		RetMsg retMsg = new RetMsg();
		if (this.scanTask.getBusinessType() == 4
				|| this.scanTask.getBusinessType() == 5) {// 全库扫描
			logger.info("HIVE全表扫描开始！！");
			retMsg = gotoAllDataScan(this.scanTask, this.users,
					this.sourceTargetDef, "DB", this.scanThreadPool);
		} else {
			retMsg = gotoScan(this.scanTask, this.users, this.sourceTargetDef,"DB", this.scanThreadPool);
		}

		String retCode = retMsg.getRetCode();
		String retMessage = retMsg.getRetMessage();

		logger.info("HIVE扫描结束！！结果：" + retCode + ";" + retMessage);

	}
	
	
	
}
