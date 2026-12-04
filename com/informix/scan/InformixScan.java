package com.informix.scan;

import org.apache.log4j.Logger;

import com.as400.scan.As400Scan;
import com.core.pool.ThreadPool;
import com.core.scan.AbstractScanTask;
import com.core.utils.RetMsg;
import com.core.utils.UbLogUtils;
import com.zhhr.entity.ScanTask;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.Users;

public class InformixScan extends AbstractScanTask {
	


	
	private static Logger logger = Logger.getLogger(As400Scan.class);  
	
	private ThreadPool scanThreadPool = null;
	
	private ScanTask scanTask;

	private Users users;
	
	private SourceTargetDef sourceTargetDef;
	
	
	public InformixScan(ThreadPool pool,ScanTask task,Users user,SourceTargetDef sourceTargetDef){
		this.scanThreadPool = pool;
		this.scanTask = task;
		this.users = user;
		this.sourceTargetDef = sourceTargetDef;
	}
	
   public void run(){

	  logger.info("INFORMIX扫描开始！！");
	  RetMsg retMsg = new RetMsg();
		if (this.scanTask.getBusinessType() == 4
				|| this.scanTask.getBusinessType() == 5) {// 全库扫描
			logger.info("INFORMIX全表扫描开始！！");
			retMsg = gotoAllDataScan(this.scanTask, this.users,
					this.sourceTargetDef, "DB", this.scanThreadPool);
		} else {
			retMsg = gotoScan(this.scanTask, this.users, this.sourceTargetDef,"DB", this.scanThreadPool);
		}
	  
	  String retCode = retMsg.getRetCode();
	  String retMessage = retMsg.getRetMessage();
	  
	  logger.info("INFORMIX扫描结束！！结果："+retCode+";"+retMessage);
	  UbLogUtils.insertUbLog(users,String.format("INFORMIX[%s],结果[%s];[%s]",scanTask.getScanTaskName(),retCode, retMessage));
   }

}
