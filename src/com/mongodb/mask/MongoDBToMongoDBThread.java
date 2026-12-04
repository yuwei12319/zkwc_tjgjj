package com.mongodb.mask;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.apache.log4j.Logger;
import org.bson.Document;

import beans.JavaClassReaderInterface;
import com.core.mask.DbToDbThread;
import com.core.mask.TableTaskManager;
import com.core.pool.ThreadPool;
import com.core.scan.MaskingInfo;
import com.core.utils.ConnectionBroker;
import com.core.utils.Helper;
import com.core.utils.RetMsg;
import com.core.utils.StringUtils;
import com.mongodb.client.FindIterable;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoCollection;
import com.mongodb.utils.MongoDBUtils;
import com.mongodb.utils.MongoDbConnection;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.util.ParamUtil;
/**
 * oracle脱敏线程
 * @author zcy
 */
public class MongoDBToMongoDBThread extends DbToDbThread implements Runnable {

	Logger logger = Logger.getLogger(MongoDBToMongoDBThread.class);
	ThreadPool pool=null;
	String thread_sql;
	Task task;
	TableTask tableTask;
	String tablePaging_id = null;
	boolean isTaskRun = false; //任务线程池
	String realPath = null;
	String databasecharacter=null;
	int pagingNumber=0;
	int logFlag=0;
	
	public MongoDBToMongoDBThread(int pagingNumber,ThreadPool pool,Task task,TableTask tableTask, 
 String thread_sql,String tablePaging_id,boolean isTaskRun,
			String realPath,String databasecharacter) {
		this.pagingNumber = pagingNumber;
		this.pool= pool;
		this.task = task;
		this.tableTask = tableTask;
		this.thread_sql = thread_sql;
		this.tablePaging_id = tablePaging_id;
		this.isTaskRun = isTaskRun;
		this.realPath = realPath;
		this.databasecharacter=databasecharacter;
	}

/*	public MongoClient getMongoClient(String sourceTargetId) {
		ConnectionBroker cb = new ConnectionBroker();
		MongoClient client = null;
		try {
			MongoDbConnection conn = (MongoDbConnection) cb.makeMongoDBConnection(sourceTargetId);
			client = conn.getMongoClient();
		} catch (Exception e) {
			logger.error("数据库连接错误：" + e.getMessage());
			e.printStackTrace();
			new RuntimeException("数据库连接错误：" + e.getMessage());

		}
		return client;
	}*/

	public void run() {
		
	   logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"启动!执行sql=:"+this.thread_sql);
			   
	   super.updateTableTaskStatus(this.tableTask.getTableId(), 8, 3);
	   boolean no_skip_dirty_data = true; //不过过脏数据
	//   boolean skip_dirty_data = false; //跳过脏数据

        //1.获取连接,定义变量,提取本次执行的前提条件
	   MongoClient  sourceClient= null;
		try {
			  logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"获取源连接开始..!");
			  sourceClient =MongoDBUtils.getMongoClient(task.getSourceId());
			  
		} catch (Exception e) {
			logger.error(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+">>获取源连接异常:"+e.getMessage());
			super.updateTablePagingStatus(tablePaging_id, 3);
			Helper.insertTableErrorInf(task, tableTask, "", "", this.thread_sql, 0, "获取源链接异常:"+e.getMessage());
			TableTask TableTask = new TableTask();
			TableTask.setTableId(this.tableTask.getTableId());
			TableTask.setStatus(5);
			TableTask.setRetmessage(StringUtils.getRetMessage(">>获取源连接异常:"+e.getMessage(), 300));
			TableTaskManager.updateTableTask(TableTask);
			if (null != sourceClient ) {
					sourceClient.close();
			}
			
			return;
		}
		MongoClient targetClient  = null;
		try {
			 logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"获取目标连接开始..!");
			 targetClient = MongoDBUtils.getMongoClient(task.getTargetId());
		} catch (Exception e ) {
			logger.error(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+">>获取目标连接异常:"+e.getMessage());
			super.updateTablePagingStatus(tablePaging_id, 3);
			TableTask TableTask = new TableTask();
			TableTask.setTableId(this.tableTask.getTableId());
			TableTask.setStatus(5);
			TableTask.setRetmessage(StringUtils.getRetMessage(">>获取目标连接异常:"+e.getMessage(), 300));
			TableTaskManager.updateTableTask(TableTask);
			Helper.insertTableErrorInf(task, tableTask, "", "", this.thread_sql, 0, "获取目标链接异常:"+e.getMessage());
				if (null != targetClient) {
					targetClient.close();
				}
			return;
		}		
		//3.脱敏执行
		String interfaceUrl = this.realPath+"/WEB-INF/classes/beans/";//set算法接口的路径
		String LOG_FILE_PATH =  ParamUtil.getParamValue("LOG_FILE_PATH");
		
		//获取所有的脱敏列
		MaskingInfo maskingInfo = null;
		Helper helper = new Helper();
		try {
			logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"获取脱敏信息开始..");
			maskingInfo = helper.getRuleAssigns(LOG_FILE_PATH,interfaceUrl,tableTask.getTableId());
			logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"获取脱敏信息成功!");
		} catch (Exception e) {
			logger.error(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+">>获取脱敏信息出错:"+e.getMessage());
			e.printStackTrace();
			RetMsg retMsg = new RetMsg();
			retMsg.setRetCode("9972");
			retMsg.setRetMessage("获取算法信息异常:"+e.getMessage());
			super.updateTablePagingStatus(tablePaging_id, 3);
			Helper.insertTableErrorInf(task, tableTask, "", "", this.thread_sql, 0, "获取算法信息异常:"+e.getMessage());
			return;
		}
		List colNames = (List)maskingInfo.getMaskCols();
		//获取所有的算法
		JavaClassReaderInterface[] clReader= (JavaClassReaderInterface[])maskingInfo.getClReaders();
		// 批量提交数
		Integer submitNum =Integer.valueOf(tableTask.getSubmitNumber().toString())==0?2000:Integer.valueOf(tableTask.getSubmitNumber().toString()); 
		long submit_batch = 1; // 提交批次
		long targetCount = 0L;
		String retMessage = "";//返回信息
		int index=-1;
		int num=0;
		try {
			
			MongoCollection<Document> sourceCol=	sourceClient.getDatabase(this.tableTask.getTableOwner()).getCollection(this.tableTask.getTableName());
			MongoCollection<Document> targetCol=	targetClient.getDatabase(this.tableTask.getTargetTableOwner()).getCollection(this.tableTask.getTargetTableName());
			FindIterable<Document> findIterable=	sourceCol.find().skip(Integer.valueOf(thread_sql)).limit(Integer.valueOf(this.tableTask.getSplitNumber().toString()));
			
			List<Document> documents = new ArrayList<Document>(submitNum);
			   for(Document document: findIterable) {
				   
				   if(pool.IS_POOL_STOP){
						break;
					}
				   
	            	//Document doc = new Document();
	            	
				   MongoDBUtils.recursionDocument (document, colNames, clReader, "" ) ;
	            	/*for(Map.Entry<String, Object> entry: document.entrySet()) {
	            		index=colNames.indexOf(entry.getKey());
	            		doc.append(entry.getKey(), index==-1?entry.getValue():clReader[index].encrypt(String.valueOf(entry.getValue())));
	            	}*/
	            	documents.add(document);
	            	if(num++>=submitNum) {
						logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"提交"+submitNum+"成功!");
						targetCol.insertMany(documents);
	            		documents.clear();
	            		num=0;
	            	}
	            	targetCount++;
	            }	
			   if(documents.size()>0) {
				   targetCol.insertMany(documents);
			   }
            //4_2.执行完分页线程更新状态 ：1执行中；2成功；3失败；
		//	super.updateTablePagingStatus(tablePaging_id, 2);
		}catch (Exception e) {
			no_skip_dirty_data =false;
			logFlag++;
			if(20>=logFlag){
				logger.error(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"异常:"+e.getMessage());
				e.printStackTrace();
				Helper.insertTableErrorInf(task, tableTask, "", "", this.thread_sql, (int)submit_batch, "批量提交数据异常:"+e.getMessage());
			}

		} finally {
            //线程结束后处理
				
				if(!no_skip_dirty_data ){  
					//false   //有一个提交批次失败！！！pulled_data_flag =false
					//4_1.执行完分页线程更新状态 状态：1执行中；2成功；3失败；
					super.updateTablePagingStatus(tablePaging_id, 3);
					super.updateTableTaskStatusRetMessage(this.tableTask.getTableId(), retMessage, 3);
				}else{  //true
					//4_1.执行完分页线程更新状态 状态：1执行中；2成功；3失败；
					super.updateTablePagingStatus(tablePaging_id, 2);
				}
				
			super.superupdateTableTaskCount(this.tableTask.getTableId(),targetCount);
			if (sourceClient!=null)
					sourceClient.close();
			if (targetClient!=null)
					targetClient.close();
		}
		super.onThreadFinished(tableTask,task,null,null);
		logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"结束!");
	}
 	

}
