package com.sftpfile.scan;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.apache.log4j.Logger;
import Edms.StringEncrypter;
import com.core.pool.ThreadPool;
import com.core.scan.AbstractScanTask;
import com.core.scan.ScanTaskManager;
import com.core.scan.ScanUtil;
import com.core.utils.RetMsg;
import com.core.utils.StringUtils;
import com.core.utils.UbLogUtils;
import com.hbase.utils.HbaseUtils;
import com.jcraft.jsch.JSchException;
import com.sftpfile.entity.SftpFile;
import com.sftpfile.utils.SftpFileUtil;
import com.zhhr.dao.ScanTaskErrorInfMapper;
import com.zhhr.dao.ScanTaskMapper;
import com.zhhr.dao.SftpPackageFileMapper;
import com.zhhr.dao.SourceTargetDefMapper;
import com.zhhr.entity.ScanTask;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.TaskHis;
import com.zhhr.entity.Users;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.SpringUtil;
import com.zhhr.util.TaskHisUtil;
import com.zhhr.util.UUIDUtil;

/**
 * @author yuwei
 *
 *2016-12-15 上午10:54:59
 */

public class SftpFileScan  extends AbstractScanTask{
	
	private static Logger logger = Logger.getLogger(SftpFileScan.class);  
	
	
	private ScanTaskMapper scanTaskDm=(ScanTaskMapper) SpringUtil.getBean("scanTaskMapper");
	
	private SourceTargetDefMapper SourceTargetDm=(SourceTargetDefMapper) SpringUtil.getBean("sourceTargetDefMapper");

	
	private ThreadPool scanThreadPool = null;
	
	private ScanTask scanTask;

	private Users users;
	
	private SourceTargetDef sourceTargetDef;
	
	//ScanThreadPool.class,ScanTask.class,Users.class,SourceTargetDef.class
	
	public SftpFileScan(ThreadPool pool,ScanTask task,Users user,SourceTargetDef sourceTargetDef){
		
		
		logger.debug(">>sourceTargetDef.getFileSeparator()::::"+sourceTargetDef.getFileSeparator());
		
		this.scanThreadPool = pool;
		this.scanTask = task;
		this.users = user;
		this.sourceTargetDef = sourceTargetDef;
	}

	
   public void run(){
	   logger.info("文件扫描开始！！");
	   
	   scanTaskDm.updateNullScanTaskEndDate(scanTask.getScanTaskId());
	   
	   SftpPackageFileMapper fileMapper = (SftpPackageFileMapper) SpringUtil.getBean("sftpPackageFileMapper");
	   
	   ScanTaskErrorInfMapper	error_dm= (ScanTaskErrorInfMapper) SpringUtil.getBean("scanTaskErrorInfMapper");
		
	   error_dm.deleteByScanTaskId(this.scanTask.getScanTaskId());
	   
	   ScanUtil scanUtil = new ScanUtil();
	   
	 //  RetMsg retMsg = gotoScan(this.scanTask,this.users,this.sourceTargetDef,"FILE",this.scanThreadPool);

		RetMsg retMsg = new RetMsg();
		
		String templateId = scanTask.getTemplateId();//模版id
		long scanCount = scanTask.getScanCount();//扫描数量
		int scanNumber = scanTask.getScanNumber();//匹配数
		int scanRate = scanTask.getScanRate();//匹配率
		String  scanTaskId = scanTask.getScanTaskId();//扫描任务ID
		int  scanWay = scanTask.getScanWay();//扫描任务ID
		
		String imp_type = scanTask.getAttribute1();//按用户扫描 1 按表扫描2 按导入信息扫描3
		//-------------------------------------------------------------
		String filePath = StringUtils.getNewFilePath(sourceTargetDef.getFilePath());//文件目录
		String strFileCharacter = sourceTargetDef.getFileCharset();//文件字符集
		String splitTag =sourceTargetDef.getFileSeparator();//文件分隔符
		
		logger.debug(">>splitTag==:"+splitTag);
		String fileHeader = sourceTargetDef.getFileHeader();//FILE_HEADER Y:有头文件，N无头文件有列名，T无头文件无列名
		String fileSuffix = sourceTargetDef.getFileSuffix();//FILE_SUFFIX   文件后缀
		
		//String fileHeader = "Y";//FILE_HEADER Y:有头文件，N无头文件有列名，T无头文件无列名
		//String fileSuffix = " ";//FILE_SUFFIX   文件后缀  
		
	//  int scan_way  = 1;//'扫描方式 1:全量；2:增量。',
		//  int scan_type = 1;//'扫描类型：1:数据库；2:文件',
		
		   Map<String,String> comMap = new HashMap<String,String>();

		 //  FileUtils fileUtils = new FileUtils();
		   
		   logger.info("FILE文件扫描任务开始：：");
		   String userId = null;
		   List<String> tabDirs = null;
			List<String> tabs = null;
			try{
			
			 userId = users.getUserId();
			
			comMap.put("scanTaskId", scanTaskId);
			
			comMap.put("create_by",userId);
			List eleList = null;
			//扫描准备工作：获取正则list于判断是否全量清除结果表
			retMsg = readyScan(scanTask, userId, scanTaskId, templateId, scanTask.getScanWay(), retMsg, "FILE");
			if("0000".equals(retMsg.getRetCode())){
				eleList = retMsg.getEleList();
			}else{
				logger.error("FILE_retCode="+retMsg.getRetCode()+";retMessage="+retMsg.getRetMessage());
				scanUtil.insertScanErrorInf(scanTaskId,"扫描准备异常", retMsg.getRetMessage(), "FILE", userId);
			}
			
			List sourceDataList = null;//源数据list
			String eleName = "";//正则表达式
			String rule_id = "";//算法ID
			String element_id = "";//正则表达式ID
			
			String owner = filePath;
			//-------------------------------------------------------
		
			
			SftpFile sftpFile = new SftpFile();
			
			try {
				//获取文件目录下的所有文件名.
				StringEncrypter stringEncrypter = new StringEncrypter("DESede");
				
				sftpFile.setHost(sourceTargetDef.getIpAddress());
				sftpFile.setPasswd(stringEncrypter.decrypt(sourceTargetDef.getDatabasePassword()));
				sftpFile.setPort(sourceTargetDef.getPortNumber());
				sftpFile.setUser(sourceTargetDef.getDatabaseUser());
				
				 sftpFile = SftpFileUtil.getSftpFile(sftpFile);//获取channel
				 
				 filePath = sourceTargetDef.getFilePath();
				 sftpFile.setFileCharacter(sourceTargetDef.getFileCharset());
				 
				 if("C".equals(sourceTargetDef.getFileHeader())) {//递归 第一层.tar 第二层  .tgz   .tar.gz  
					 
					// SftpFileUtil.unTarGzSftpFileNameListByPath(sftpFile, filePath, fileSuffix, fileHeader);
					 
					 if(null == this.sourceTargetDef.getAttribute3() || "N".equals(this.sourceTargetDef.getAttribute3())){
						 
						 //根据源ID清除tar包数据
						 fileMapper.deleteBySourceId(this.sourceTargetDef.getSourceTargetId());
						 tabDirs = SftpFileUtil.getSftpFileAndDirNameListByPath(sftpFile, filePath, fileSuffix, fileHeader);
						 
						 
						//-------------------记录空文件夹---------------------------start---------------------
								
								if(null != tabDirs && tabDirs.size()>=0)	{
									 SftpFile sourceSftpFile = new SftpFile();//源sftp
											try{
												sourceSftpFile.setHost(this.sourceTargetDef.getIpAddress());
												sourceSftpFile.setPasswd(stringEncrypter.decrypt(this.sourceTargetDef.getDatabasePassword()));
												sourceSftpFile.setPort(this.sourceTargetDef.getPortNumber());
												sourceSftpFile.setUser(this.sourceTargetDef.getDatabaseUser());
												sourceSftpFile = SftpFileUtil.getSftpFile(sourceSftpFile);//获取channel
												sourceSftpFile.setFileCharacter(this.sourceTargetDef.getFileCharset());
												//SftpPackageFileMapper fileMapper = (SftpPackageFileMapper) SpringUtil.getBean("sftpPackageFileMapper");
													for(String tableDir:tabDirs){
																	if(SftpFileUtil.isDir(sourceSftpFile,tableDir)){//目录
																		logger.info("文件扫描线程["+tableDir+"是目录！");
																		
																		boolean isEmpty = SftpFileUtil.isEmptySftpFileByPath( sourceSftpFile,  tableDir, fileSuffix, fileHeader);
				 														
				 														if(isEmpty){
				 															logger.info(tableDir+"文件夹，且目录下文件为空！");
				 															SftpFileUtil.addEmptySftpFile(UUIDUtil.getUUID(), sourceTargetDef.getSourceTargetId(), this.scanTask.getScanTaskId(), "-1", this.users.getUserId(), "-1", tableDir, "DIR", "OLD", "");
				 															
				 														}else{
				 															logger.info(tableDir+"文件夹，单目录下有文件");
				 														}
				 														
																	
																	}else{
																	logger.info("文件扫描线程["+tableDir+"不是目录！");
																	}	
													}
											}catch(Exception e){
												
												logger.error("记录空文件夹异常",e);
												retMsg.setRetCode("9986");
												retMsg.setRetMessage("FILE获取文件异常:"+e.getMessage());
												
											}finally{
												try {
													SftpFileUtil.closeChannel(sourceSftpFile);
												} catch (JSchException e) {
													// TODO Auto-generated catch block
													e.printStackTrace();
												}
											}
								}			
							
							//-----------------记录空文件夹-----------------------------end---------------------
						 
						 SftpFileUtil.unTarZSftpFileNameListByPath(sftpFile, filePath, fileSuffix, fileHeader,
								 this.scanTask,null,this.users,"-1",this.sourceTargetDef);
						 
						 this.sourceTargetDef.setAttribute3("Y");
						 SourceTargetDm.updateByPrimaryKeySelective(this.sourceTargetDef);//设置成已解压	 
					 }
					 
					 
					 
					 tabs = SftpFileUtil.getTarGzSftpFileNameListByPath(sftpFile, filePath, fileSuffix, fileHeader);
					 
				 }else{
					 tabs = SftpFileUtil.getSftpFileNameListByPath(sftpFile, filePath, fileSuffix, fileHeader);	 
				 }
				 
				//tabs = DBUtils.queryListString(querySql.toString().replace("$owner",owner), sourceConn);
			} catch (Exception e) {
				// TODO Auto-generated catch block
				logger.error("FILE_retCode=9986;retMessage=FILE获取文件异常:"+e.getMessage());
				scanUtil.insertScanErrorInf(scanTaskId,"文件目录："+filePath, e.getMessage(), "FILE", userId);
				
				retMsg.setRetCode("9986");
				retMsg.setRetMessage("FILE获取文件异常:"+e.getMessage());
				
			}finally{
				try {
					SftpFileUtil.closeChannel(sftpFile);
				} catch (JSchException e) {
					// TODO Auto-generated catch block
					e.printStackTrace();
				}
			}
			
			int tab_size = 0;
			if(null==tabs || tabs.size()<=0  ){
				
				if("0000".equals(retMsg.getRetCode())){
					logger.info("FILE_retCode=0000;retMessage=文件数量为0");
					retMsg.setRetCode("0001");
					retMsg.setRetMessage("文件数量为0");
				}
				
			}else{
				tab_size =  tabs.size();
			}
			
			if(tab_size==0){
				logger.error("无扫描文件，请检查路径或文件源配置是否正确！");
			}else{
				
				for(String table:tabs){
					logger.info("扫描文件==table=："+table);
				}
				
			}
			long error_sourceData_size=0;//获取文件数据异常的文件数
			long error_scan_size=0;//扫描异常的文件数列数
			long error_result_size=0;//扫描结果记录异常的文件数
			long success_result_size=0;//扫描结果记录成功的文件数
			
			for(int n=0;n<tab_size;n++){
				//==================
				logger.info("tabs.get("+n+")==:"+tabs.get(n));
				
				SftpFileScanThread fileScanThread= new SftpFileScanThread(n,tabs.get(n),scanCount,strFileCharacter,splitTag,fileHeader,fileSuffix,
						eleList,scanTaskId,owner,scanNumber,scanRate,userId,scanWay,scanThreadPool,scanTask.getBusinessType(),
						sourceTargetDef,this.scanTask);
				scanThreadPool.addExecuteTask(fileScanThread);
			}
			
			while(true){
				logger.debug("<"+scanTask.getScanTaskName()+"> check is over ");
				if(scanThreadPool.taskQueue.isEmpty() || scanThreadPool.IS_POOL_STOP){
					scanThreadPool.pausableThreadPool.shutdown();
					if(scanThreadPool.pausableThreadPool.isTerminated()){
						ScanTaskManager.scanTaskMap.remove(scanTask.getScanTaskId());//清除掉当前扫描任务的线程池
						break;
					}
				} 
				
				try {
					Thread.sleep(1000);
				} catch (InterruptedException e) {
					e.printStackTrace();
				}
			}
			
			logger.info("文件总数=："+tab_size+
					"|获取文件数据异常的文件数error_sourceData_size=:"+error_sourceData_size+
					"|扫描异常的文件数error_scan_size=:"+error_scan_size+
					"|扫描结果记录异常的文件数error_result_size=:"+error_result_size+
					"|扫描结果记录成功的文件数success_result_size=:"+success_result_size);
			
				if(tab_size!=0 && error_sourceData_size==tab_size){//如果获取文件数据异常的文件数==全部的文件数 算扫描失败；否则算扫描成功！
					logger.error("FILE_retCode=9985;retMessage=FILE所有的文件均获取文件数据异常");
					
					retMsg.setRetCode("9985");
					retMsg.setRetMessage("所有的文件均获取文件数据异常");
					
				}
			
			}catch(Exception e){
				logger.error("FILE_retCode=9999;retMessage=",e);
				scanUtil.insertScanErrorInf(scanTaskId,"FILE文件扫描异常", e.getMessage(), "FILE", userId);
				
				retMsg.setRetCode("9999");
				retMsg.setRetMessage("FILE文件扫描异常:"+e.getMessage());
				
			}finally{
				scanThreadPool.destroyPool();
			}
			
			
			
//------------------非敏感字段记录-----------start--------------------------------------
			
			String SCAN_UNSENSITIVITY_INSERT = ParamUtil.getParamValue("SCAN_UNSENSITIVITY_INSERT");
			
			if(null == SCAN_UNSENSITIVITY_INSERT || "".equals(SCAN_UNSENSITIVITY_INSERT.trim())){
				SCAN_UNSENSITIVITY_INSERT = "N";
			}
			
			if("Y".equalsIgnoreCase(SCAN_UNSENSITIVITY_INSERT.toLowerCase())){

				if(null != tabs){
					Connection sourceConn1= null;
					try {
					
					
					 for (String tabName : tabs) {  
						 logger.info(">tabName==:"+tabName);
						String tableOwner = filePath;
							comMap = new HashMap();
							scanUtil = new ScanUtil();
							comMap.put("scanTaskId", scanTaskId);
							comMap.put("create_by", userId);
							comMap.put("SCAN_WAY",scanWay+"");
							comMap.put("SECURITY_RULE_ID", "");
							comMap.put("ELEMENT_ID", "");
							/*
							try {
								ArrayList<String> columnNameList = HbaseUtils.getColnames(sourceConn,tableOwner,tabName);
							scanUtil.insertUnmatchHbaseResult(columnNameList,tableOwner,tabName,comMap);
							logger.info("获取列名sql=："+tabName+"结束！");
							} catch (Exception e) {
								logger.error(tableOwner+":"+tabName+"，获取非敏感列异常");
								e.printStackTrace();
							}
						 UnSensitiveDBScanThread UnSensitiveDBScanThread = new UnSensitiveDBScanThread(entry.getKey(),entry.getValue(),sourceTargetId
									,userId,scanTaskId,scanWay);
						 Thread thread = new Thread(UnSensitiveDBScanThread);
						 thread.start();*/
						// UnSensitiveDBScanThread.run();
						/*	MyThread myThread = new MyThread(); 
							Thread thread = new Thread(myThread); 
							thread.start(); */
							
					   }  
					 
					}catch(Exception e){
						e.printStackTrace();
					}finally{
						if(null!=sourceConn1){
							try {
								sourceConn1.close();
							} catch (SQLException e) {
								// TODO Auto-generated catch block
								e.printStackTrace();
							}	
						}
						
					}
				}
				
			}else{
				logger.info("非敏感字段不做记录！");
			}
			//------------------非敏感字段记录-----------end--------------------------------------
			
			
			
			
			
			
		   
			logger.info("FILE_retCode=0000;retMessage=文件扫描成功");
			if(null !=retMsg.getRetCode()  && (retMsg.getRetCode().equals("0001") || retMsg.getRetCode().equals("0000")) ){
				retMsg.setRetCode("0000");
				retMsg.setRetMessage( "文件扫描成功");	
			}
			
			 String retCode = retMsg.getRetCode();
			 String retMessage = retMsg.getRetMessage();
			//状态：0初始化；1执行中；2失败；3成功；4暂停；5停止；6禁用,9完成 
			 if(retCode.equals("0000") || retCode.equals("0001")){
				 
				
				 List error_list = error_dm.getScanErrorInfByScanTaskId(scanTaskId);
				 
				 if(null != error_list && error_list.size()>=1){
					 scanTask.setStatus(2);
					 retMessage = "请查看错误信息";
				 }else{
					 scanTask.setStatus(3);
				 }
				 
				
			 }else{
				 scanTask.setStatus(2);
			 }
			 scanTask.setEndDate(new Date());
			 scanTask.setLastUpdateDate(new Date());
			 scanTask.setLastUpdatedBy(users.getUserId());
			 scanTask.setRetmessage(retMessage);
			 scanTask.setCompleteTotal(scanTask.getSumTotal());
				 
			 ScanTaskMapper scanTaskDm=(ScanTaskMapper) SpringUtil.getBean("scanTaskMapper");
			 
			 scanTaskDm.updateByPrimaryKeySelective(scanTask);
			 
			ScanTaskMapper tm = (ScanTaskMapper)SpringUtil.getBean("scanTaskMapper");
			//====更新操作日志============
			try {
				ScanTask ts = tm.selectByPrimaryKey(scanTask.getScanTaskId());
				TaskHis th = TaskHisUtil.scanTaskTotaskHis(ts);
				th.setId(ts.getScanTaskHisId());
				th.setStatus(scanTask.getStatus());
				th.setSumTotal(scanTask.getSumTotal());
				th.setCompleteTotal(scanTask.getCompleteTotal());
				TaskHisUtil.update(th);
				
			} catch (Exception e) {
				e.printStackTrace();
				logger.info("<"+scanTask.getScanTaskName()+"> 插入表任务操作日志失败");
			}
			
			
	   	// 注册监听器
	   asynRefreshPage(); 
	   logger.info("文件扫描结束！！结果："+retMsg.getRetCode()+";"+retMsg.getRetMessage());
	   UbLogUtils.insertUbLog(users,String.format("文件[%s]结果[%s];[%s]",scanTask.getScanTaskName(),retMsg.getRetCode(), retMsg.getRetMessage()));
	   
   }

}
