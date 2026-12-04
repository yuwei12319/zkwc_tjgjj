package com.bm.scan;

import org.apache.log4j.Logger;

import com.core.pool.ThreadPool;
import com.core.scan.AbstractScanTask;
import com.core.utils.RetMsg;
import com.core.utils.UbLogUtils;
import com.zhhr.entity.ScanTask;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.Users;

public class BMScan extends AbstractScanTask{

	
	private static Logger logger = Logger.getLogger(BMScan.class);  
	
	private ThreadPool scanThreadPool = null;
	
	private ScanTask scanTask;

	private Users users;

	private SourceTargetDef sourceTargetDef;
	
	public BMScan(ThreadPool pool,ScanTask task,Users user,SourceTargetDef sourceTargetDef){
		this.scanThreadPool = pool;
		this.scanTask = task;
		this.users = user;
		this.sourceTargetDef = sourceTargetDef;
	}
	
   public void run(){
	   logger.info("BM扫描开始！！");
	      RetMsg retMsg = gotoScan(this.scanTask, this.users,this.sourceTargetDef,"DB",this.scanThreadPool);
		  
		  String retCode = retMsg.getRetCode();
		  String retMessage = retMsg.getRetMessage();
		  
		  
	   logger.info("BM扫描结束！！结果："+retCode+";"+retMessage);
	   UbLogUtils.insertUbLog(users,String.format("BM[%s],结果[%s];[%s]",scanTask.getScanTaskName(),retCode, retMessage));
   }



}
