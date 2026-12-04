package com.mongodb.mask.filetomongodb;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.LineNumberReader;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.apache.log4j.Logger;
import org.bson.Document;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.parser.Feature;
import com.core.mask.FileToDbThread;
import com.core.mask.TableTaskManager;
import com.core.pool.ThreadPool;
import com.core.scan.MaskingInfo;
import com.core.utils.Helper;
import com.core.utils.JSONUtils;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.utils.MongoDBUtils;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.util.ParamUtil;

import beans.JavaClassReaderInterface;
/**
 *
 * @author Tzl
 * 文件到库线程
 *
 */

public class FileToMongoDBThread extends FileToDbThread implements Runnable{
	
	Logger logger= Logger.getLogger(FileToMongoDBThread.class);
	
	private Integer threadNum;//当前线程数
	private ThreadPool pool;//线程池
	private Task task;//当前任务
	private TableTask tableTask;//当前表任务
	//private String fileSeparator;//分隔符
	private String strFileCharacter;//文件字符集
	private String realPath;//算法路径
	@SuppressWarnings("unused")
	private boolean isTaskRun;//是否主任务
	private String tarTableName;//目标表名
	private String tarCharset;//数据库字符集
	//private String fileHeader;//有无头文件
	
	public FileToMongoDBThread(Integer i, ThreadPool pool, Task task,
			TableTask tableTask
			//, String fileSeparator
			, String strFileCharacter,
			boolean isTaskRun, String realPath,String tarTableName,String tarCharset
			//,String fileHeader
			) {
		this.threadNum = i;
		this.pool = pool;
		this.task = task;
		this.tableTask = tableTask;
	//	this.fileSeparator = fileSeparator;
		this.strFileCharacter = strFileCharacter;
		this.realPath = realPath;
		this.isTaskRun = isTaskRun;
		this.tarTableName = tarTableName;
		this.tarCharset = tarCharset;
		//this.fileHeader = fileHeader;
	}

	/*public Connection getDbConnection(String sourceTargetId) {
		Db2Broker ob = new Db2Broker();
		Connection conn = ob.getDb2ConnById(sourceTargetId);
		return conn;
	}*/
	
	@Override
	public void run() {
		//boolean isCommit = false;//跳过脏数据
		logger.info(this.tableTask.getTableName()+"线程"+this.threadNum+"启动!");
		super.updateTableTaskStatus(this.tableTask.getTableId(), 8, 3);//更改任务状态
		
		//1.获取连接,定义变量,提取本次执行的前提条件
		//Connection targetConn = getDbConnection(this.tableTask.getTargetId());
		MongoClient targetClient  =	null;
		
		//PreparedStatement target_pst = null;
		InputStreamReader is =null;
		FileInputStream fi=null;
	    LineNumberReader bufReader =null;
	    String column="";
		String dataType="";
		String data="";
		Map<String,String> colsMap = null;
		
		//2.获取目标表的所有列名及类型
		/*try {
			//colsMap = super.getColsNewMap(targetConn,tableTask.getTargetTableOwner(),"DB2",tarTableName);
		} catch (SQLException e) {
			logger.error("获取目标列名错误! "+e.getMessage());
			e.printStackTrace();
			TableTask table=new TableTask();
			table.setTableId(tableTask.getTableId());
			table.setRetmessage("获取目标列名错误!"+e.getMessage());
			table.setStatus(5);//失败
			TableTaskManager.updateTableTask(table);
			Helper.insertTableErrorInf(task, tableTask,"", "", "", 0, "获取目标列名错误:"+e.getMessage());
			return;
		}*/
		
		/*if(null==colsMap || colsMap.size()==0){
			logger.error(this.tableTask.getTableName()+"线程"+this.threadNum+"目标表不存在!");
			TableTask table=new TableTask();
			table.setTableId(tableTask.getTableId());
			table.setRetmessage("目标表不存在!");
			table.setStatus(5);//失败
			TableTaskManager.updateTableTask(table);
			return;
		}*/
		//获取所有的脱敏列
		String interfaceUrl = this.realPath+"/WEB-INF/classes/beans/";//set算法接口的路径
		String LOG_FILE_PATH =  ParamUtil.getParamValue("LOG_FILE_PATH");
		MaskingInfo maskingInfo = null;
		Helper helper = new Helper();
		try {
			maskingInfo = helper.getRuleAssigns(LOG_FILE_PATH,interfaceUrl,tableTask.getTableId());
		} catch (IOException e) {
			logger.error(this.tableTask.getTableName()+"线程"+this.threadNum+"获取脱敏列"+e.getMessage());
			e.printStackTrace();
			TableTask table=new TableTask();
			table.setTableId(tableTask.getTableId());
			table.setRetmessage("获取脱敏列失败!"+e.getMessage());
			table.setStatus(5);//失败
			TableTaskManager.updateTableTask(table);
			Helper.insertTableErrorInf(task, tableTask,"", "", "", 0, "获取脱敏列异常:"+e.getMessage());
			return;
		}
		List<?> colNames = (List<?>)maskingInfo.getMaskCols();
		//获取所有的算法
		JavaClassReaderInterface[] clReader= (JavaClassReaderInterface[])maskingInfo.getClReaders();
		
		//获取文件的所有列名
		List<String> cols=super.getColStr(tableTask.getTableId());
		
		/*if(cols.size()!=colsMap.size()){
			logger.error(this.tableTask.getTableName()+"线程"+this.threadNum+"表的列数量和头文件的列数量不一致");
			TableTask table=new TableTask();
			table.setTableId(tableTask.getTableId());
			table.setRetmessage("表的列数量和头文件的列数量不一致!文件列数量:"+cols.size()+"数据库列数量:"+colsMap.size());
			table.setStatus(5);//失败
			TableTaskManager.updateTableTask(table);
			return;
		}
		*/
		//针对无头文件无列名处理
		List<String> no_header_column_cols = null;
		String pretreatSql = null;
		List<String> cols_1 = null;//去除自增列的列
	/*	if("T".equalsIgnoreCase(fileHeader)){//T无头文件无列名
			try {
				no_header_column_cols=super.getTargetColStr(targetConn,tableTask.getTargetTableOwner(),"DB2",tarTableName);
			} catch (SQLException e) {
				logger.error(this.tableTask.getTableName()+"线程"+this.threadNum+"获取目标表列名错误!");
				TableTask table=new TableTask();
				table.setTableId(tableTask.getTableId());
				table.setRetmessage("获取目标表列名错误!");
				table.setStatus(5);//失败
				TableTaskManager.updateTableTask(table);
				Helper.insertTableErrorInf(task, tableTask,"", "", "", 0, "获取目标列名错误:"+e.getMessage());
				return;
			}
			try {
				cols_1 = Db2Helper.removeIncrementColumnsList("DB2", targetConn, no_header_column_cols, tableTask);
			} catch (SQLException e) {
				logger.error(this.tableTask.getTableName()+"线程"+this.threadNum+"移除自增列失败!");
				TableTask table=new TableTask();
				table.setTableId(tableTask.getTableId());
				table.setRetmessage("移除自增列失败!");
				table.setStatus(5);//失败
				TableTaskManager.updateTableTask(table);
				Helper.insertTableErrorInf(task, tableTask,"", "", "", 0, "移除自增列异常:"+e.getMessage());
				return;
			}
			pretreatSql = super.getPretreatSql(tableTask.getTargetTableOwner(), tarTableName, cols_1);
			logger.info("文件到库的预处理sql :"+pretreatSql);
		}else{
			try {
				cols_1 = Db2Helper.removeIncrementColumnsList("DB2", targetConn, cols, tableTask);
			} catch (SQLException e) {
				logger.error(this.tableTask.getTableName()+"线程"+this.threadNum+"移除自增列失败!");
				TableTask table=new TableTask();
				table.setTableId(tableTask.getTableId());
				table.setRetmessage("移除自增列失败!");
				table.setStatus(5);//失败
				TableTaskManager.updateTableTask(table);
				Helper.insertTableErrorInf(task, tableTask,"", "", "", 0, "移除自增列异常:"+e.getMessage());
				return;
			}
			//获取预处理sql
			pretreatSql = super.getPretreatSql(tableTask.getTargetTableOwner(), tarTableName, cols_1);
			logger.info("文件到库的预处理sql :"+pretreatSql);
		}
		
		try {
			target_pst= targetConn.prepareStatement(pretreatSql);
			targetConn.setAutoCommit(false);
		} catch (SQLException e2) {
			logger.error(this.tableTask.getTableName()+"线程"+this.threadNum+"预处理sql出现错误"+e2.getMessage());
			TableTask table=new TableTask();
			table.setTableId(tableTask.getTableId());
			table.setRetmessage("预处理sql出现错误!"+e2.getMessage());
			table.setStatus(5);//失败
			TableTaskManager.updateTableTask(table);
			Helper.insertTableErrorInf(task, tableTask,"", pretreatSql, "", 0, "预处理sql出现异常:"+e2.getMessage());
			return;
		}
		*/
		Long submitNum = tableTask.getSubmitNumber(); // 批量提交数
		long submit_batch = 1; // 提交批次
		long num = 0;//用于判断的数量
		long totalCount = 0;//记录总数量
	//	Integer submitNum =Integer.valueOf(tableTask.getSubmitNumber().toString())==0?10000:Integer.valueOf(tableTask.getSubmitNumber().toString()); 
		try {
			fi = new FileInputStream(tableTask.getTableName());
			is = new InputStreamReader(fi,strFileCharacter);
			bufReader = new LineNumberReader(is);
			String tempString = null;
			boolean flag = true;
			targetClient=MongoDBUtils.getMongoClient(this.tableTask.getTargetId());
			MongoDatabase database=	targetClient.getDatabase(this.tableTask.getTargetTableOwner());
			MongoCollection<Document> targetCol= database.getCollection(this.tableTask.getTargetTableName());
			List<Document> documents = new ArrayList<Document>(Integer.valueOf(submitNum.toString()));
			 Map<String, Object> map = null;
			while((tempString = bufReader.readLine()) != null){
				if(pool.IS_POOL_STOP){
					break;
				}
			
				//int index=-1;
				 map = JSON.parseObject(tempString,Feature.OrderedField);
				 Document doc = new Document();
				/* for(Map.Entry<String, Object> entry: map.entrySet()) {
	            		index=colNames.indexOf(entry.getKey());
	            		doc.append(entry.getKey(), index==-1?entry.getValue():clReader[index].encrypt(String.valueOf(entry.getValue())));
	            	}*/
				 JSONUtils.recursionJSON(map,colNames,clReader,"");
				 doc.putAll(map);
				 documents.add(doc);
				 if(++num>=submitNum) {
						logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.tableTask.getSubmitNumber()+"提交"+submitNum+"成功!");
						targetCol.insertMany(documents);
	            		documents.clear();
	            		num=0;
	            	}
				 totalCount++;
				/*	try{
						target_pst.addBatch();	
					}catch(SQLException e){
						throw new RuntimeException("添加数据异常:"+e.getMessage());
					}
						
					try {
						if (commitCount == (submit_num * submit_batch)) {
							submit_batch++;
							target_pst.executeBatch();
							targetConn.commit();
							isCommit=true;
							logger.info(this.tableTask.getTableName()+"线程"+this.threadNum+"提交"+submit_num+"成功!");
						}
					} catch (SQLException e) {
						totalCount=totalCount-submit_num;
						e.printStackTrace();
						e.getNextException().printStackTrace();
						logger.error(this.tableTask.getTableName()+"线程"+this.threadNum+"异常:"+e.getMessage());
						Helper.insertTableErrorInf(task, tableTask,"", pretreatSql, "", (int)submit_batch, "提交数据异常:"+e.getMessage());
						try {
							targetConn.rollback();
						} catch (SQLException e1) {
							e1.printStackTrace();
							Helper.insertTableErrorInf(task, tableTask,"", pretreatSql, "", (int)submit_batch, "回滚事务异常:"+e1.getMessage());
						}
						if(!"Y".equalsIgnoreCase(this.task.getSkipDirtyData())){//不跳过脏数据
							//更新表任务
							TableTask table=new TableTask();
							table.setTableId(tableTask.getTableId());
							table.setRetmessage("提交数据失败!"+e.getNextException().getMessage());
							table.setStatus(5);//失败
							TableTaskManager.updateTableTask(table);
							return;
						}
					}*/
				}
			//将剩余数量提交
			  if(documents.size()>0) {
				   targetCol.insertMany(documents);
					logger.info(this.tableTask.getTableName()+"线程"+this.threadNum+"提交"+(documents.size())+"成功!");
			   }
				
			 	/*try {
					target_pst.executeBatch();
					targetConn.commit();
					isCommit=true;
				} catch (SQLException e) {
					totalCount = totalCount-(commitCount%submit_num);
					e.printStackTrace();
					e.getNextException().printStackTrace();
					logger.error(this.tableTask.getTableName()+"线程"+this.threadNum+"异常:"+e.getMessage());
					Helper.insertTableErrorInf(task, tableTask,"", pretreatSql, "", (int)submit_batch, "提交数据异常:"+e.getMessage());
					try {
						targetConn.rollback();
					} catch (SQLException e1) {
						Helper.insertTableErrorInf(task, tableTask,"", pretreatSql, "", (int)submit_batch, "回滚事务异常:"+e.getMessage());
						e1.printStackTrace();
					}
					if(!"Y".equalsIgnoreCase(this.task.getSkipDirtyData())){//不跳过脏数据
						//更新表任务
						TableTask table=new TableTask();
						table.setTableId(tableTask.getTableId());
						table.setRetmessage("提交数据失败!"+e.getNextException().getMessage());
						table.setStatus(5);//失败
						TableTaskManager.updateTableTask(table);
						return;
					}
				}*/
				
				//更新表任务状态
			   // if(isCommit){//只要提交过,就是成功
			    	super.updateTableTaskStatus(tableTask.getTableId(),4,totalCount);
			   /* }else{//没有提交过
			    	TableTask table=new TableTask();
					table.setTableId(tableTask.getTableId());
					table.setRetmessage(tarTableName+"脱敏异常,详情请查看日志!");
					table.setStatus(5);//失败
					TableTaskManager.updateTableTask(table);
			    }*/
		}/*catch (SQLException e) {
			  e.getNextException().printStackTrace();
				//更新表任务
				TableTask table=new TableTask();
				table.setTableId(tableTask.getTableId());
				table.setRetmessage(tarTableName+"脱敏异常,详情请查看日志!"+e.getNextException().getMessage());
				table.setStatus(5);//失败
				TableTaskManager.updateTableTask(table);
				Helper.insertTableErrorInf(task, tableTask,"", pretreatSql, "", (int)submit_batch, e.getMessage());
				return;
		}*/catch (Exception e) {
			e.printStackTrace();
			logger.error(this.tableTask.getTableName()+"线程异常:"+e.getMessage());
			//更新表任务
			TableTask table=new TableTask();
			table.setTableId(tableTask.getTableId());
			table.setRetmessage(tarTableName+"脱敏异常,详情请查看日志!"+e.getMessage());
			table.setStatus(5);//失败
			TableTaskManager.updateTableTask(table);
			Helper.insertTableErrorInf(task, tableTask,"", pretreatSql, "", (int)submit_batch, e.getMessage());
			return;
		}finally{
			//更新表历史记录
			super.updateTaleHis(this.tableTask, this.task);
			//更新目标数据量
				if(null != targetClient){
					targetClient.close();
				}
				
		}
	}
}
