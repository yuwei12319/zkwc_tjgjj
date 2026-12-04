package com.file.scan;
import org.apache.log4j.Logger;
import com.core.pool.ThreadPool;
import com.core.scan.AbstractScanTask;
import com.core.utils.RetMsg;
import com.core.utils.UbLogUtils;
import com.zhhr.entity.ScanTask;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.Users;

/**
 * @author yuwei
 *
 *2016-12-15 上午10:54:59
 */

public class FileScan  extends AbstractScanTask{
	
	private static Logger logger = Logger.getLogger(FileScan.class);  
	
	private ThreadPool scanThreadPool = null;
	
	private ScanTask scanTask;

	private Users users;
	
	private SourceTargetDef sourceTargetDef;
	
	//ScanThreadPool.class,ScanTask.class,Users.class,SourceTargetDef.class
	
	public FileScan(ThreadPool pool,ScanTask task,Users user,SourceTargetDef sourceTargetDef){
		
		
		logger.debug(">>sourceTargetDef.getFileSeparator()::::"+sourceTargetDef.getFileSeparator());
		
		this.scanThreadPool = pool;
		this.scanTask = task;
		this.users = user;
		this.sourceTargetDef = sourceTargetDef;
	}

	
   public void run(){
	   logger.info("文件扫描开始！！");
	   
	   RetMsg retMsg = gotoScan(this.scanTask,this.users,this.sourceTargetDef,"FILE",this.scanThreadPool);
	   
	   //String retCode = (String) retMap.get("retCode");
	   //String retMessage = (String) retMap.get("retMessage");
	   	// 注册监听器
	   asynRefreshPage(); 
	   logger.info("文件扫描结束！！结果："+retMsg.getRetCode()+";"+retMsg.getRetMessage());
	   UbLogUtils.insertUbLog(users,String.format("文件[%s]结果[%s];[%s]",scanTask.getScanTaskName(),retMsg.getRetCode(), retMsg.getRetMessage()));
	   
   }

}
