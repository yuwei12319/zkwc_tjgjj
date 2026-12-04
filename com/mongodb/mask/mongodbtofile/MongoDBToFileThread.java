package com.mongodb.mask.mongodbtofile;

import static java.lang.String.format;

import java.io.File;
import java.io.IOException;
import java.io.StringWriter;
import java.sql.Connection;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.apache.log4j.Logger;
import org.bson.Document;
import org.bson.codecs.DocumentCodec;
import org.bson.codecs.Encoder;
import org.bson.codecs.EncoderContext;
import org.bson.json.Converter;
import org.bson.json.JsonMode;
import org.bson.json.JsonWriter;
import org.bson.json.JsonWriterSettings;
import org.bson.json.StrictJsonWriter;
import org.bson.types.ObjectId;

import beans.JavaClassReaderInterface;
import org.bson.json.Converter;
import org.bson.json.StrictJsonWriter;
import org.bson.types.ObjectId;
import com.alibaba.fastjson.JSON;
import com.core.mask.DbtoFileThread;
import com.core.pool.ThreadPool;
import com.core.scan.MaskingInfo;
import com.core.utils.ConnectionBroker;
import com.core.utils.Helper;
import com.core.utils.RetMsg;
import com.mongodb.client.FindIterable;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoCollection;
import com.mongodb.utils.MongoDBUtils;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.util.ParamUtil;

public class MongoDBToFileThread extends DbtoFileThread  implements Runnable {


	Logger logger = Logger.getLogger(MongoDBToFileThread.class);
	ThreadPool pool=null;
	String sourceId;
	String sourceOwner;
	String sourceTable;
	String targetId;
	String targetOwner;
	String targetTable;
	String thread_sql;
	Task task;
	TableTask tableTask;
	String tablePaging_id = null;
	boolean isTaskRun = false; //任务线程池
	String realPath = null;
	String databasecharacter=null;
	
	int pagingNumber=0;
	int logFlag=0;
	File file;
	String delimiter = null;//分隔字符
	String retMessage;
	
	private boolean whetherCreateColumnName ;
	private static Encoder<Document> encoder=  new DocumentCodec();
	public MongoDBToFileThread(int pagingNumber,ThreadPool pool,Task task,TableTask tableTask, String sourceId,
			String sourceOwner, String sourceTable, String targetId,
			String targetOwner, String targetTable, String thread_sql,String tablePaging_id,boolean isTaskRun,
			String realPath,String databasecharacter,File file,String delimiter) {
		this.pagingNumber = pagingNumber;
		this.pool= pool;
		this.task = task;
		this.tableTask = tableTask;
		this.sourceId = sourceId;
		this.sourceOwner = sourceOwner;
		this.sourceTable = sourceTable;
		this.targetId = targetId;
		this.targetOwner = targetOwner;
		this.targetTable = targetTable;
		this.thread_sql = thread_sql;
		this.tablePaging_id = tablePaging_id;
		this.isTaskRun = isTaskRun;
		this.realPath = realPath;
		this.databasecharacter=databasecharacter;
		this.file = file;
		this.delimiter = delimiter;
		
	}
	
	public MongoDBToFileThread(int pagingNumber,ThreadPool pool,Task task,TableTask tableTask, String sourceId,
			String sourceOwner, String sourceTable, String targetId,
			String targetOwner, String targetTable, String thread_sql,String tablePaging_id,boolean isTaskRun,
			String realPath,String databasecharacter,File file,String delimiter,boolean whetherCreateColumnName) {
		this.pagingNumber = pagingNumber;
		this.pool= pool;
		this.task = task;
		this.tableTask = tableTask;
		this.sourceId = sourceId;
		this.sourceOwner = sourceOwner;
		this.sourceTable = sourceTable;
		this.targetId = targetId;
		this.targetOwner = targetOwner;
		this.targetTable = targetTable;
		this.thread_sql = thread_sql;
		this.tablePaging_id = tablePaging_id;
		this.isTaskRun = isTaskRun;
		this.realPath = realPath;
		this.databasecharacter=databasecharacter;
		this.file = file;
		this.delimiter = delimiter;
		this.whetherCreateColumnName = whetherCreateColumnName;
		
	}

	public Connection getDbConnection(String sourceTargetId) {
		ConnectionBroker cb = new ConnectionBroker();
		Connection conn = null;
		try {
			conn = cb.makeDMConnection(sourceTargetId);
		} catch (Exception e) {
			e.printStackTrace();
		}
		return conn;
	}

	public static String toJson(Document document) {
		JsonWriterSettings writerSettings = JsonWriterSettings.builder().outputMode(JsonMode.RELAXED)
				.objectIdConverter(new Converter<ObjectId>() {
					@Override
					public void convert(final ObjectId value, final StrictJsonWriter writer) {
						writer.writeRaw(format("\"%s\"", value.toHexString()));
					}
				}).build();
		JsonWriter writer = new JsonWriter(new StringWriter(), writerSettings);
		encoder.encode(writer, document, EncoderContext.builder().isEncodingCollectibleDocument(true).build());
		return writer.getWriter().toString();
	}
	public void run() {
		this.delimiter = this.delimiter.replace("\\|","|");
		if(this.whetherCreateColumnName){
			super.writeHeaderColumnNameToFile(this.delimiter,this.tableTask,this.databasecharacter,this.file);
		}
		
		logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"启动!执行sql=:"+this.thread_sql);
		super.updateTableTaskStatus(this.tableTask.getTableId(), 8, 3);

        //1.获取连接,定义变量,提取本次执行的前提条件
		//Connection sourceConn = getDbConnection(this.sourceId);
		MongoClient  sourceClient= null;
		//Statement source_st = null;
	//ResultSet source_rs = null;
		//ResultSetMetaData rsmd = null;
		try {
			sourceClient =MongoDBUtils.getMongoClient(task.getSourceId());
			
			/*	source_st = sourceConn.createStatement();
			source_rs = source_st.executeQuery(this.thread_sql);
			rsmd = source_rs.getMetaData();*/
		} catch (Exception e2) {
			logger.error(">>>>>>>>>>>>>前提条件出错:"+e2.getMessage());
			super.updateTablePagingStatus(tablePaging_id, 3);
			Helper.insertTableErrorInf(task, tableTask, "", "", this.thread_sql, 0,"前提条件出错:"+e2.getMessage());
			return;
		}
		
		String interfaceUrl = this.realPath+"/WEB-INF/classes/beans/";//set算法接口的路径
		String LOG_FILE_PATH = ParamUtil.getParamValue("LOG_FILE_PATH");
		//3.脱敏执行
		//获取所有的脱敏列
		MaskingInfo maskingInfo = null;
		Helper helper = new Helper();
		try {
			maskingInfo = helper.getRuleAssigns(LOG_FILE_PATH,interfaceUrl,tableTask.getTableId());
		} catch (IOException e) {
			e.printStackTrace();
			RetMsg retMsg = new RetMsg();
			retMsg.setRetCode("9972");
			retMsg.setRetMessage("获取算法信息异常:"+e.getMessage());
			super.updateTablePagingStatus(tablePaging_id, 3);
			Helper.insertTableErrorInf(task, tableTask, "", "", this.thread_sql, 0,"获取算法信息异常:"+e.getMessage());
			return;
		}
		List<?> colNames = (List<?>)maskingInfo.getMaskCols();
		JavaClassReaderInterface[] clReader= (JavaClassReaderInterface[])maskingInfo.getClReaders();
		long submit_num = tableTask.getSubmitNumber(); // 批量提交数
		long submit_batch = 1; // 提交批次
		long sourceCount = 0L;
		retMessage = "";
		try {
			long data_length = 0L;
			MongoCollection<Document> sourceCol=	sourceClient.getDatabase(this.tableTask.getTableOwner()).getCollection(this.tableTask.getTableName());
			FindIterable<Document> findIterable=	sourceCol.find().skip(Integer.valueOf(thread_sql)).limit(Integer.valueOf(this.tableTask.getSplitNumber().toString()));
			//LinkedHashMap<String,String> maskedMap=new LinkedHashMap<String,String>();
			List<String> writeToDeskList = new ArrayList<String>(Integer.valueOf(String.valueOf(submit_num * submit_batch)));
			 // 自定义json格式
			for(Document document: findIterable) {
				data_length++;
				++sourceCount;
				if(pool.IS_POOL_STOP){
					break;
				}
				
				MongoDBUtils.recursionDocument (document, colNames, clReader, "" ) ;
				writeToDeskList.add(toJson(document));
				if (data_length == (submit_num * submit_batch)) {
					submit_batch++;
					writeStringListToDisk(writeToDeskList,databasecharacter,this.file);
					writeToDeskList.clear();
				}

			}
			
			if(writeToDeskList.size()>0&&writeToDeskList.size()<submit_num){
				writeStringListToDisk(writeToDeskList,databasecharacter,this.file);
				writeToDeskList.clear();
				writeToDeskList = null;
			}
			super.updateTablePagingStatus(tablePaging_id, 2);
		} catch (Exception e) {
			retMessage = e.getMessage();
			logFlag++;
			if(20>=logFlag){
				e.printStackTrace();
				Helper.insertTableErrorInf(task, tableTask, "", "", this.thread_sql, (int)submit_batch, e.getMessage());
				logger.error(this.targetOwner+this.targetTable+e.getMessage());
			}
            //4_2.执行完分页线程更新状态
			super.updateTablePagingStatus(tablePaging_id, 3);
			
		} finally {
            //线程结束后处理
			
			
			logger.info(tableTask.getTableName()+":分页"+pagingNumber+" 执行完成!");
			
			super.superupdateTableTaskCount(this.tableTask.getTableId(),sourceCount);
			boolean onThreadFinished = super.onThreadFinished(tableTask,task,null);
			logger.debug(onThreadFinished);
			if (null != sourceClient ) {
				sourceClient.close();
			}
		}
		logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.pagingNumber+"结束!");
	}
	


}

