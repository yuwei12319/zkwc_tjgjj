package com.hdfs.scan;
import org.apache.log4j.Logger;
import com.core.pool.ThreadPool;
import com.core.scan.AbstractScanTask;
import com.core.utils.RetMsg;
import com.core.utils.UbLogUtils;
import com.zhhr.entity.ScanTask;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.Users;

/**
 * @author zcy
 * 2016-2-10 上午10:54:59
 */

public class HdfsScan  extends AbstractScanTask{
	
	private static Logger logger = Logger.getLogger(HdfsScan.class);  
	
	private ThreadPool scanThreadPool = null;
	
	private ScanTask scanTask;

	private Users users;
	
	private SourceTargetDef sourceTargetDef;
	
	
	public HdfsScan(ThreadPool pool,ScanTask task,Users user,SourceTargetDef sourceTargetDef){		
		logger.info("扫描分割符:"+sourceTargetDef.getFileSeparator());	
		this.scanThreadPool = pool;
		this.scanTask = task;
		this.users = user;
		this.sourceTargetDef = sourceTargetDef;
	}

	
   public void run(){
	   logger.info("文件扫描开始！！");
	   
	   RetMsg retMsg = gotoScan(this.scanTask,this.users,this.sourceTargetDef,sourceTargetDef.getMediaType(),this.scanThreadPool);
	   
	   //String retCode = (String) retMap.get("retCode");
	   //String retMessage = (String) retMap.get("retMessage");
		  
	   logger.info("文件扫描结束！！结果："+retMsg.getRetCode()+";"+retMsg.getRetMessage());
	   UbLogUtils.insertUbLog(users,String.format("HDFS[%s],结果[%s];[%s]",scanTask.getScanTaskName(),retMsg.getRetCode(), retMsg.getRetMessage()));
   }

}
