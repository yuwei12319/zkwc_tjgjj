package com.mysql.mask;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.FilenameFilter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import org.apache.log4j.Logger;
import com.core.mask.DbToDbThread;
import com.core.mask.TableTaskManager;
import com.core.pool.ThreadPool;
import com.core.utils.ConnectionBroker;
import com.core.utils.ContantsUtils;
import com.core.utils.DBUtils;
import com.core.utils.FileUtils;
import com.core.utils.Helper;
import com.core.utils.ShellUtils;
import com.core.utils.StringUtils;
import com.mysql.mask.load.MysqlExpFileToFileThread2;
import com.mysql.utils.MysqlUtils;
import com.zhhr.dao.TableColumnsTaskMapper;
import com.zhhr.dao.TablePagingMapper;
import com.zhhr.dao.TableTaskMapper;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.TableColumnsTask;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.SpringUtil;
import com.zhhr.util.TaskStatusContants;

/**
 * @author 
 *  MYSQL本地exp_load脱敏线程
 */
public class MysqlExportToLoadThread extends DbToDbThread implements Runnable{
	Logger logger= Logger.getLogger(MysqlExportToLoadThread.class);

	private String tableName;//原表名
	private TableTask tableTask;
	private String cols;
//	private String id;//分页表主键
	private String realPath;
//	private String tableTmp;
	private Task task;
//	private long threadNumber;
	private String database = "sample";
	private int table_length;
	
	//private String expUrl = "/usr/tmp";
	
	private String version = null;
	private boolean hasMysqlLoadInsert=false;
	
	public MysqlExportToLoadThread(Task task,String tableName,
							TableTask tableTask,String cols,String realPath,int table_length){
		this.task=task;
		this.tableName=tableName;
		this.tableTask = tableTask;
		this.cols = cols ;
		this.realPath=realPath;
		this.table_length = table_length;
	
	}
	
	public Connection getDbConnection(String sourceTargetId) {
		Connection conn = null;
		ConnectionBroker connB = new ConnectionBroker();
		try {
			conn = connB.makeMysqlConnection(sourceTargetId);
		} catch (Exception e) {
			e.printStackTrace();
		}
		return conn;
	}
	/***
	 *  删除临时表
	 * @param sourceConn
	 * @param TableOwner
	 * @param tableTmp
	 */
	private void dropTmpTable(Connection sourceConn,String TableOwner,String tableTmp) {
		//重新执行删除临时表
			String dropTableSql = "drop table `" +TableOwner +"`.`"+ tableTmp+"`";
			try{
				DBUtils.executeSql(dropTableSql, sourceConn);
				logger.info(String.format("以expload方式从新脱敏，删除临时表[%s]成功！",TableOwner+"."+tableTmp));
			}catch(Exception e){
				logger.error("retCode=9065;retMessage=删除临时表失败:"+dropTableSql);
				e.printStackTrace();
			}
	}
	@SuppressWarnings("unused")
	public void run() {

		logger.info("MysqlEXPORT["+tableName+"]线程,启动!"+this.table_length);
		String tableId = this.tableTask.getTableId();
		
		int status = this.tableTask.getStatus();
		//TableTaskManager.updateTableTaskStatus(tableId, 3);//执行中
		
		SourceTargetDef sourceTargetDef = null;
		
		ConnectionBroker  ob = new ConnectionBroker();
		hasMysqlLoadInsert=hasMysqlLoadInsert();
		try {
			String sourceId = this.task.getSourceId();
			sourceTargetDef = ob.getSourceTargetDef(sourceId);	
		}catch(Exception e){
			logger.error(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"获取源信息异常："+e.getMessage());
			logger.info("MYSQLEXPORT["+tableName+"]导出文件失败！");
			e.printStackTrace();
			TableTaskManager.updateTableTaskStatus(tableId, 22);
			super.updateTaleHis(tableTask, task);
			status = 22;
			return ;
		}
		
		Connection srcConn = null;
		
		boolean ok = false ;
		// 21导出完成，22导出失败，23拆分完成，24拆分失败，25脱敏完成，26脱敏失败，27合并完成，28合并失败，29load完成，30load失败
		logger.info("MYSQLEXPORT["+tableName+"]begin 当前状态： "+ status);
		
		//String mkFilePath = System.getProperty("user.dir");;//文件路径
		
		String mkFilePath = ParamUtil.paramMap.get("LOG_FILE_PATH");
			 
			 if(null == mkFilePath || "".equals(mkFilePath)){
				 mkFilePath = "/usr/tmp/";
			 }
			 
		 mkFilePath= mkFilePath+"/"+"MYSQL_LOAD/";	 
		 
		 String MYSQL_EXPDBFILE_PATH =  ParamUtil.getParamValue("MYSQL_EXPDBFILE_PATH");//mysql 导出文件路径
		 
		 MYSQL_EXPDBFILE_PATH = MYSQL_EXPDBFILE_PATH+"/"+task.getId()+"/";
		 
		 FileUtils.mkDir(mkFilePath+"/"+this.task.getId()+"/");
		 //------------wm---------------------------
		// srcConn = getDbConnection(this.tableTask.getSourceId());
		// List<String>  indexSqlList=getTableIndexSql(sourceTargetDef, srcConn);
		 List<String>  indexSqlList=null;
		// operationTableIndex(srcConn ,indexSqlList, "DROP");
		  
		// operationTableIndex(srcConn, "DISABLE");
			//MyIsam InnoDB
			//operationTableEngine(srcConn,"MyIsam");
		 //--------------------------------------
		 
		//1.export导出文件
		if(2==status || 22==status){
			try {
				ok = exportDB(sourceTargetDef,mkFilePath,MYSQL_EXPDBFILE_PATH);
			} catch (Exception e) {
				logger.info("MYSQLEXPORT["+tableName+"]导出文件失败！");
				e.printStackTrace();
				TableTaskManager.updateTableTaskStatus(tableId, 22);
				super.updateTaleHis(tableTask, task);
				status = 22;
				return ;
			}
			if(ok){//导出完成
				TableTaskManager.updateTableTaskStatus(tableId, 21);
				super.updateTaleHis(tableTask, task);
				status = 21;
				logger.info("MYSQLEXPORT["+tableName+"]导出文件成功！");
			}else{//导出失败
				TableTaskManager.updateTableTaskStatus(tableId, 22);
				super.updateTaleHis(tableTask, task);
				status = 22;
				logger.error("MYSQLEXPORT["+tableName+"]导出文件失败！");
				return ;
			}
		}
		logger.info("MYSQLEXPORT["+tableName+"]after export 当前状态： "+ status);
		
		//2.split文件
		if(21 == status || 24 == status){
			
			try {
				ok = split(MYSQL_EXPDBFILE_PATH);
			} catch (Exception e) {
				logger.error("MYSQLEXPORT["+tableName+"]拆分文件失败！");
				e.printStackTrace();
				TableTaskManager.updateTableTaskStatus(tableId, 24);
				super.updateTaleHis(tableTask, task);
				status = 24;
				return ;
			}
			if(ok){//split完成
				TableTaskManager.updateTableTaskStatus(tableId, 23);
				status = 23;
				super.updateTaleHis(tableTask, task);
				logger.info("MYSQLEXPORT["+tableName+"]拆分文件成功！");
			}else{//split失败
				TableTaskManager.updateTableTaskStatus(tableId, 24);
				status = 24;
				super.updateTaleHis(tableTask, task);
				logger.error("MYSQLEXPORT["+tableName+"]拆分文件失败！");
				return ;
			}
		}
		logger.info("MYSQLEXPORT["+tableName+"]after split 当前状态： "+ status);
		
		//3.脱敏执行
		TableColumnsTaskMapper tctm = (TableColumnsTaskMapper) SpringUtil.getBean("tableColumnsTaskMapper");
		List<TableColumnsTask> colslist=null;
		if(hasMysqlLoadInsert ) {
			 colslist = getTableColumnsTask();
	
		}else {
			 colslist = tctm.getTableColumnsTaskListByTableId(tableTask.getTableId());
		}
		
		
		//创建临时表
		 if(hasMysqlLoadInsert ) {
		srcConn = getDbConnection(this.tableTask.getSourceId());
		createTemporaryTable(srcConn);
		closeConnection(srcConn);
		 }
		
		//3.文件脱敏
		if(23 == status || 26 == status){
			
			try {
				ok = mask(MYSQL_EXPDBFILE_PATH,colslist);
			} catch (Exception e) {
				logger.error("MYSQLEXPORT["+tableName+"]文件脱敏失败！");
				e.printStackTrace();
				TableTaskManager.updateTableTaskStatus(tableId, 26);
				status = 26;
				super.updateTaleHis(tableTask, task);
				return ;
			}
			if(ok){//脱敏完成
				TableTaskManager.updateTableTaskStatus(tableId, 25);
				super.updateTaleHis(tableTask, task);
				status = 25;
				logger.info("MYSQLEXPORT["+tableName+"]文件脱敏成功！");
			}else{//脱敏失败
				TableTaskManager.updateTableTaskStatus(tableId, 26);
				status = 26;
				super.updateTaleHis(tableTask, task);
				logger.error("MYSQLEXPORT["+tableName+"]文件脱敏失败！");
				return ;
			}
		}
		logger.info("MYSQLEXPORT["+tableName+"]after mask 当前状态： "+ status);
		//4.合并文件
		if(25 ==status || 28==status){
			try {
				//不合并
				ok=true;
			//	ok = merge(MYSQL_EXPDBFILE_PATH,mkFilePath);
			} catch (Exception e) {
				logger.error("MYSQLEXPORT["+tableName+"]文件合并失败！");
				e.printStackTrace();
				TableTaskManager.updateTableTaskStatus(tableId, 28);
				super.updateTaleHis(tableTask, task);
				status = 28;
				return ;
			}
			if(ok){//合并完成
				TableTaskManager.updateTableTaskStatus(tableId, 27);
				super.updateTaleHis(tableTask, task);
				status = 27;
				logger.info("MYSQLEXPORT["+tableName+"]文件合并成功！");
			}else{//合并失败
				TableTaskManager.updateTableTaskStatus(tableId, 28);
				status = 28;
				super.updateTaleHis(tableTask, task);
				logger.error("MYSQLEXPORT["+tableName+"]文件合并失败！");
				return ;
			}
		}else {
			TableTaskManager.updateTableTaskStatus(tableId, 27);
			super.updateTaleHis(tableTask, task);
			status = 27;
			logger.info("MYSQLEXPORT["+tableName+"]文件合并成功！不合并。。。。。。");
		}
		
		logger.info("MYSQLEXPORT["+tableName+"]after merge 当前状态： "+ status);
		
		//srcConn = getDbConnection(this.tableTask.getSourceId());
		
		//5.load文件到库表
		if(27==status || 30==status){
			
			try {
				srcConn = getDbConnection(this.tableTask.getSourceId());
				
				DBUtils.executeSql("SET FOREIGN_KEY_CHECKS=0",srcConn);//禁用外键
				if(!hasMysqlLoadInsert()) {
					logger.info("清空源表数据：SQL："+"truncate table " + tableName);
					DBUtils.executeSql("truncate table " + tableName, srcConn);	
					
				}
			} catch (SQLException e1) {
				logger.error("清空源表数据异常：SQL："+"truncate table " + tableName);
				e1.printStackTrace();
				logger.error("MYSQLEXPORT["+tableName+"]load文件异常！");
				TableTaskManager.updateTableTaskStatus(tableId, 30);
				super.updateTaleHis(tableTask, task);
				status = 30;
				closeConnection(srcConn);
				return ;
			}
			//------------------------------参数优化
			 indexSqlList=getTableIndexSql(sourceTargetDef, srcConn);
			//operationTableIndex(srcConn ,indexSqlList, "DROP");
			//operationTableEngine(srcConn,"MyIsam");
			
//			String optimizeSQL="SET SESSION BULK_INSERT_BUFFER_SIZE=656217728";
//			try {
//				//参数优化
//				DBUtils.executeSql(optimizeSQL, srcConn);
//			} catch (SQLException e1) {
//				logger.error("load前，执行优化：SQL 异常：" + optimizeSQL);
//				e1.printStackTrace();
//			}
//			 optimizeSQL="SET SESSION MYISAM_SORT_BUFFER_SIZE=656217728";
//			try {
//				//参数优化
//				DBUtils.executeSql(optimizeSQL, srcConn);
//			} catch (SQLException e1) {
//				logger.error("load前，执行优化：SQL 异常：" + optimizeSQL);
//				e1.printStackTrace();
//			}
//			 optimizeSQL="set global KEY_BUFFER_SIZE=2562177280";
//			try {
//				//参数优化
//				DBUtils.executeSql(optimizeSQL, srcConn);
//			} catch (SQLException e1) {
//				logger.error("load前，执行优化：SQL 异常：" + optimizeSQL);
//				e1.printStackTrace();
//			}
//			//# 关闭binlog
//			 optimizeSQL="SET session SQL_LOG_BIN = 0";
//				try {
//					//参数优化
//					DBUtils.executeSql(optimizeSQL, srcConn);
//				} catch (SQLException e1) {
//					logger.error("load前，执行优化：SQL 异常：" + optimizeSQL);
//					e1.printStackTrace();
//				}
//				//# # 关闭唯一性检查
//				 optimizeSQL="set session unique_checks=0";
//					try {
//						//参数优化
//						DBUtils.executeSql(optimizeSQL, srcConn);// 禁用外键
//					} catch (SQLException e1) {
//						logger.error("load前，执行优化：SQL 异常：" + optimizeSQL);
//						e1.printStackTrace();
//					}	
//					//关闭链接
//					closeConnection(srcConn);
			//---------------------------------
			//-------------------------------	
//			//创建临时表
//			 if(hasMysqlLoadInsert ) {
//			createTemporaryTable(srcConn);
//			closeConnection(srcConn);
//			 }
				srcConn = getDbConnection(this.tableTask.getSourceId());
				operationTableIndex(srcConn ,indexSqlList, "DROP");	 
				closeConnection(srcConn);
			//-------------------------------	
			
			try {
				
				ok = load(sourceTargetDef,mkFilePath,MYSQL_EXPDBFILE_PATH);
			} catch (Exception e) {
				logger.error("MYSQLEXPORT["+tableName+"]load文件异常！");
				e.printStackTrace();
				TableTaskManager.updateTableTaskStatus(tableId, 30);
				super.updateTaleHis(tableTask, task);
				status = 30;
				return ;
			}
			if(ok){//load完成
				TableTaskManager.updateTableTaskStatus(tableId, 29);
				super.updateTaleHis(tableTask, task);
				status = 29;
				logger.info("MYSQLEXPORT["+tableName+"]load文件成功！");
			}else{//load失败
				TableTaskManager.updateTableTaskStatus(tableId, 30);
				status = 30;
				super.updateTaleHis(tableTask, task);
				logger.error("MYSQLEXPORT["+tableName+"]load文件失败！");
				//181016   qsf   统计
				
				long sourceCount;
				try {
					srcConn = getDbConnection(this.tableTask.getSourceId());
					sourceCount = MysqlUtils.getSourceCount("N", tableTask.getTableOwner(), tableTask.getTableName(), srcConn);
				} catch (SQLException e) {
					logger.error("MYSQLEXPORT查询原表  ["+tableName+"]总记录数失败！");
					sourceCount = 0;
				}finally {
					closeConnection(srcConn);
				}
				TableTask table = new TableTask();
				table.setTableId(tableId);
				table.setEndDate(new Date());  
			//	table.setStatus(4);
				table.setTargetCount(sourceCount);
				table.setMaskWay("11");
				TableTaskManager.updateTableTask(table);
				super.updateTaleHis(table, task);
				return ;
			}
		}
		//--------更新临时表、删除临时表 -------------------------------------------
		
		if(hasMysqlLoadInsert) {
		srcConn = getDbConnection(this.tableTask.getSourceId());
//		operationTableIndex(srcConn ,indexSqlList, "DROP");
		
		
		String optimizeSQL="SET SESSION BULK_INSERT_BUFFER_SIZE=656217728";
		try {
			//参数优化
			DBUtils.executeSql(optimizeSQL, srcConn);
		} catch (SQLException e1) {
			logger.error("load前，执行优化：SQL 异常：" + optimizeSQL);
			e1.printStackTrace();
		}
		 optimizeSQL="set global KEY_BUFFER_SIZE=2562177280";
		try {
			//参数优化
			DBUtils.executeSql(optimizeSQL, srcConn);
		} catch (SQLException e1) {
			logger.error("load前，执行优化：SQL 异常：" + optimizeSQL);
			e1.printStackTrace();
		}
		//# 关闭binlog
		 optimizeSQL="SET session SQL_LOG_BIN = 0";
			try {
				//参数优化
				DBUtils.executeSql(optimizeSQL, srcConn);
			} catch (SQLException e1) {
				logger.error("load前，执行优化：SQL 异常：" + optimizeSQL);
				e1.printStackTrace();
			}
			//# # 关闭唯一性检查
			 optimizeSQL="set session unique_checks=0";
				try {
					//参数优化
					DBUtils.executeSql(optimizeSQL, srcConn);// 禁用外键
				} catch (SQLException e1) {
					logger.error("load前，执行优化：SQL 异常：" + optimizeSQL);
					e1.printStackTrace();
				}	
				
		try {
			 long start=System.currentTimeMillis();
			insertTemporaryTable(srcConn);
			logger.info("更新表[" +this.tableTask.getTableName() +"],耗时 "+(System.currentTimeMillis()-start)/1000.0+" 秒");
		} catch (SQLException e2) {
			logger.error("更新表异常：" +this.tableTask.getTableName() );
			e2.printStackTrace();
			TableTask table = new TableTask();
			table.setTableId(tableId);
			table.setEndDate(new Date());  
			table.setStatus(TaskStatusContants.TABLE_TASK_STATUS_MASK_FAILURE);
		//	table.setTargetCount();
		//	table.setMaskWay("11");
			TableTaskManager.updateTableTask(table);
			super.updateTaleHis(table, task);
			return ;
		}finally {
			dropTemporaryTable(srcConn);
			closeConnection(srcConn);
		}
		
				}
		
		
		
		
		
		
		
		
		
		//-------------------------------------------------------------
		//6.结束更新任务状态
		
		//TableTaskManager.updateTableTaskStatus(tableId, 4);
		//源条数
		logger.info("MYSQLEXPORT查询原表  ["+tableName+"]总记录数...");
		long startNum =System.currentTimeMillis();
		srcConn = getDbConnection(this.tableTask.getSourceId());
		long sourceCount;
		try {
			sourceCount = MysqlUtils.getSourceCount("N", tableTask.getTableOwner(), tableTask.getTableName(), srcConn);
			logger.info("MYSQLEXPORT查询原表  ["+tableName+"]总记录数,耗时："+(System.currentTimeMillis()-startNum)/1000.0+"秒");
		} catch (SQLException e) {
			logger.error("MYSQLEXPORT查询原表  ["+tableName+"]总记录数失败！");
			sourceCount = 0;
		}/*finally{
			if(srcConn!=null){
				
				try {
					srcConn.close();
				} catch (SQLException e) {
					// TODO Auto-generated catch block
					e.printStackTrace();
				}
			}
		}*/
		TableTask table = new TableTask();
		table.setTableId(tableId);
		table.setEndDate(new Date());  
		table.setStatus(4);
		
		table.setSourceCount(sourceCount);
		table.setTargetCount(sourceCount);
		//table.setMaskWay("11");
		TableTaskManager.updateTableTask(table);
		super.updateTaleHis(table, task);
		
		//----------- create index-------------------------------
		
		//MyIsam InnoDB
		long start=System.currentTimeMillis();
		 //operationTableEngine(srcConn,"InnoDB");
		 logger.info(tableTask.getTableOwner() +" ." +tableTask.getTableName() +"跟新Engine！耗时："+(System.currentTimeMillis()-start)/1000.0+" 秒");
		start=System.currentTimeMillis();
		logger.info(tableTask.getTableOwner() +" ." +tableTask.getTableName() +"开始创建索引！");
		 operationTableIndex(srcConn ,indexSqlList, " ADD ");
		 // operationTableIndex(srcConn, "ENABLE");
		 logger.info(tableTask.getTableOwner() +" ." +tableTask.getTableName() +"创建索引！耗时："+(System.currentTimeMillis()-start)/1000.0+" 秒");
		
		try {//load 结束，删除脱敏文件
			String delFlag = ParamUtil.paramMap.get("RM_EXP_LOAD_FILE");
			if("Y".equalsIgnoreCase(delFlag) && sourceCount == tableTask.getSourceCount()
			&& (status==29)
			){
				
				logger.info(tableTask.getTableOwner() +" ." +tableTask.getTableName() +"删除文件开始！");
				
				try {
					
					FileUtils.delDir(new File(MYSQL_EXPDBFILE_PATH+"/" + tableTask.getTableOwner() +"/" + tableTask.getTableName()));
					logger.info(MYSQL_EXPDBFILE_PATH+"/" + tableTask.getTableOwner() +"/" + tableTask.getTableName() +"目标文件删除开始！");

					//					
//					logger.info(MYSQL_EXPDBFILE_PATH+"/" + tableTask.getTableOwner() +"/" + tableTask.getTableName()+"/"+tableTask.getTableName()+"-_-out.csv" +"目标文件删除开始！");
//					//删除目标csv文件
//					FileUtils.deleteFile(MYSQL_EXPDBFILE_PATH+"/" + tableTask.getTableOwner() +"/" + tableTask.getTableName()+"/"+ tableTask.getTableName()+"-_-out.csv");
//					logger.info(MYSQL_EXPDBFILE_PATH+"/" + tableTask.getTableOwner() +"/" + tableTask.getTableName()+"/"+ tableTask.getTableName()+".csv" +"源文件删除开始！");
//					//删除源csv文件
//					FileUtils.deleteFile(MYSQL_EXPDBFILE_PATH+"/" + tableTask.getTableOwner() +"/" + tableTask.getTableName()+"/"+ tableTask.getTableName()+".csv");
//					//删除源xml文件
//				//	FileUtils.deleteFile(mkFilePath+"/"+tableName+".xml");
//					
//					//删除目标csv文件
//					FileUtils.deleteFile(MYSQL_EXPDBFILE_PATH+"/" + tableTask.getTableOwner() +"/" +tableTask.getTableName() +"/"+tableName+"-_-out.csv");
//					
					//删除脚本
					FileUtils.deleteFile(mkFilePath + "/"+this.task.getId()+"/" + this.tableTask.getTableOwner() + "_" + this.tableTask.getTableName()	+ ".sh");
					FileUtils.deleteFile(mkFilePath + "/"+this.task.getId()+"/" + this.tableTask.getTableOwner() + "_" + this.tableTask.getTableName()	+ "_out.sh");
					
					FileUtils.deleteFile(mkFilePath+ "/"+this.task.getId()+"/" +this.tableTask.getTableOwner()+"/"+ tableTask.getTableName() +"_merge.sh");
					
					
					//删除目标xml文件
				//	FileUtils.deleteFile(mkFilePath+"/"+tableName+"-_-out.xml");
				} catch (Exception e1) {
					logger.error("删掉文件异常::::"+e1);
					// TODO Auto-generated catch block
					Helper.insertTableErrorInf(task, tableTask, "", "",null, 0, "删除文件异常:"+e1.getMessage());
					e1.printStackTrace();
				}
				
				logger.info(tableTask.getTableOwner() +" ." +tableTask.getTableName() +"删除文件结束！");
			
			}
			// 以expload 方式再次脱敏时若有删除临时表，需要删除
			if((!tableTask.getTargetTableName().equals(tableTask.getTableName()))&&"LOCALDB".equals(task.getTaskType())) {
			dropTmpTable(srcConn,tableTask.getTableOwner(),tableTask.getTargetTableName());
			}
		} catch (Exception e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}finally{
			if(srcConn!=null){
				
				try {
					srcConn.close();
				} catch (SQLException e) {
					// TODO Auto-generated catch block
					e.printStackTrace();
				}
			}
		}
		
		logger.info("MYSQLEXPORT["+tableName+"]线程,结束!");

	}
	
	private boolean load(SourceTargetDef targetDef,String mkFilePath,String MYSQL_EXPDBFILE_PATH) {
		
		 String  loadDataDirectory =MYSQL_EXPDBFILE_PATH+"/" + tableTask.getTableOwner() +"/" +tableTask.getTableName() ;
		 
		File directoryfile=new File(loadDataDirectory);
		File[] 	files=  directoryfile.listFiles(new FilenameFilter() {

			@Override
			public boolean accept(File dir, String name) {
				return name.endsWith(".enc");
			}});
		logger.info("文件个数："+files.length+"  ,.enc= "+loadDataDirectory);
		int residue=files.length;
		final  CountDownLatch cdl = new CountDownLatch(residue);
		final AtomicInteger  integer=new AtomicInteger (residue);
		ExecutorService executorService = Executors.newFixedThreadPool(5);
		for(int i=0;i< files.length;i++) {
			
			logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"开始file入库...."+files[i].getName());
			
			Long endTime1 = System.currentTimeMillis();
			//_______________________切割文件______脱敏文件_____合并文件________End__________
			StringBuffer command = new StringBuffer();
			String splitTag = new String(new char[] {0x03});
		//	splitTag = splitTag+"zhhr"+splitTag;
			
			
			String MYSQL_EXP_LOAD_SPLIT_TAG = ParamUtil.getParamValue("MYSQL_EXP_LOAD_SPLIT_TAG");
			MYSQL_EXP_LOAD_SPLIT_TAG = 
	(null == MYSQL_EXP_LOAD_SPLIT_TAG || "".equals(MYSQL_EXP_LOAD_SPLIT_TAG.trim()))?"0x03":MYSQL_EXP_LOAD_SPLIT_TAG;
			
			splitTag = FileUtils.getExpLoadFileSeparator(MYSQL_EXP_LOAD_SPLIT_TAG);
			
			
			command.append("cd "+ParamUtil.getParamValue("MYSQL_PATH")+" \n");
			command.append("mysql -h ");
			command.append(targetDef.getIpAddress());
			command.append(" --local-infile -u "+targetDef.getDatabaseUser());
			command.append(" --port="+targetDef.getPortNumber());
			command.append(" -p'"+targetDef.getDatabasePassword());
			command.append("' "+this.tableTask.getTableOwner()+" -e \"");
		//	command.append("set SESSION unique_checks=0;  set  SESSION foreign_key_checks=0; SET SESSION BULK_INSERT_BUFFER_SIZE=256217728;SET SESSION MYISAM_SORT_BUFFER_SIZE=256217728; ");
			command.append("SET SESSION BULK_INSERT_BUFFER_SIZE=656217728;set global KEY_BUFFER_SIZE=2562177280;SET session SQL_LOG_BIN = 0;set session unique_checks=0; ");
			command.append(" LOAD DATA LOCAL INFILE '"+MYSQL_EXPDBFILE_PATH+"/" + tableTask.getTableOwner() +"/" +tableTask.getTableName() +"/"+files[i].getName()+"' INTO TABLE ");
			//command.append(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+" FIELDS TERMINATED BY '"+splitTag+"' LINES TERMINATED BY '\\n'\"");
			if(hasMysqlLoadInsert) {
				command.append(this.tableTask.getTableOwner()+"."+getTemporaryTableName()+" FIELDS TERMINATED BY '"+splitTag+"' LINES TERMINATED BY '\\n'");
				command.append("( ");
				command.append(getMaskCols());
				command.append(" )\"");
			
			}else {
				command.append(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+" FIELDS TERMINATED BY '"+splitTag+"' LINES TERMINATED BY '\\n'\"");
			}
		
			logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"开始file导入...."+command);
		
			boolean mkShFile = FileUtils.mkShFile(command.toString(), mkFilePath+"/"+this.task.getId()+"/", this.tableTask.getTableOwner() + "_" + this.tableTask.getTableName() + "_out.sh");
			String sh1 = "sh " + mkFilePath + "/" +this.task.getId()+"/"+ this.tableTask.getTableOwner() + "_" + this.tableTask.getTableName()	+ "_out.sh";

			logger.info("文件"+mkShFile+"LOAD  命令=:" + sh1 + "::file["+files[i].getName()+"]导入开始!");

			final String[] str3 = new String[] { sh1 };
			final TableTask table=this.tableTask;
			final String fileName=files[i].getName();
			//ShellUtils.exec(str3);
			
			//Long endTime2 = System.currentTimeMillis();
			
			//logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"file["+files[i].getName()+"]入库用时:"+((endTime2-endTime1)/1000)+"秒,剩余："+(residue--)+" 个文件未load 进入数据库。");
			executorService.submit(new Runnable(){
				public void run() {
					try {
						Long endTime1 = System.currentTimeMillis();
						ShellUtils.exec(str3);
						Long endTime2 = System.currentTimeMillis();
						integer.decrementAndGet();
						logger.info(table.getTableOwner()+"."+table.getTableName()+"file["+fileName+"]入库用时:"+((endTime2-endTime1)/1000)+"秒，剩余："+integer.get());
						
					} catch (Exception e) {
						e.printStackTrace();
					}finally {
						cdl.countDown();
	                }
							
				}});
			}
		
		try {
			cdl.await();
		} catch (InterruptedException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}finally {
			logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+" ,入库用时完成");
		  executorService.shutdown();
		}
		if(integer.get()==0) {return true;}else {
			return false;
		}
		
	
	}

	private boolean merge(String MYSQL_EXPDBFILE_PATH,String logPath) {
		StringBuffer mergeShell = getMergeShell(MYSQL_EXPDBFILE_PATH);
		logger.info("========mergeShell=====" + mergeShell);
		
		FileUtils.mkDir(logPath+this.task.getId()+"/" +this.tableTask.getTableOwner()+"/");
		
		String fi = logPath+this.task.getId()+"/" +this.tableTask.getTableOwner()+"/"+ tableTask.getTableName() +"_merge.sh" ;
		logger.info("========mergeShell file name=====" + fi);
		writeFile(mergeShell, fi);
		
		String[] str=new String[]{"sh "+fi+" 1" };
	     
	   	logger.info( "执行合并命令:"+str[0]);
	     
	    if(exec(str)){
	    	return true;
	    }else{
	    	return false;
	    }	
		
	}
	
	
	public static void main(String[] arg){
		
		
		
		
		
		
		
		FileUtils FileUtils = new FileUtils();
		
		
		String splitTag = "àí0x03zhhrí0x03";
		
		System.out.println(">>splitTag==:"+splitTag);
		
		splitTag = FileUtils.getExpLoadFileSeparator(splitTag);
		
		System.out.println(">>splitTag==:"+splitTag);
		
		
		
		String fileName = "D:\\FILE\\aaa\\asd.txt";
		
		
		FileUtils.mkDir("D:\\FILE\\aaa\\");
		
		StringBuffer fileSb = new StringBuffer();
		fileSb.append("aaa");
		try {
			OutputStream os = new FileOutputStream(new File(fileName));
			os.write(fileSb.toString().getBytes());
			os.flush();
			os.close();
		} catch (FileNotFoundException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		} catch (IOException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
	}

	private boolean mask(String MYSQL_EXPDBFILE_PATH,List colslist) {
		
		logger.info("in mask==="+tableTask.getTableName());
		ThreadPool maskingTaskPool=null;
		String fileUrl = MYSQL_EXPDBFILE_PATH;
		List<String> fs = new ArrayList<String>();
		try {
			
			SourceTargetDef sourceTargetDef = DBUtils.getsourceTargeDefById(this.task.getSourceId());
			fileUrl = fileUrl + "/" + tableTask.getTableOwner() +"/" +tableTask.getTableName() +"/";
			File file=new File(fileUrl);
		
			for(File f: file.listFiles()){
				if(f.isFile()&&f.getName().indexOf(".spl_")>0&&f.getName().indexOf(".enc")<0)
					try {
						fs.add(f.getCanonicalPath()) ;
					} catch (IOException e) {
						e.printStackTrace();
					}
			}
			String[] fl = new String[fs.size()];
			for(int i = 0; i<fs.size(); i++){
				fl[i] = fs.get(i);
			}
			
			logger.info("文件:"+tableTask.getTableOwner()+"."+ tableTask.getTableName()+"共有["+fl.length+"]个文件");
			if(fl.length==0){
				return false;
			}
			String table_id = this.tableTask.getTableId();
			String rulesPath =  ParamUtil.paramMap.get("LOG_FILE_PATH");;// 算法目录
			String interfaceUrl = this.realPath+"/WEB-INF/classes/beans/";//算法接口路径
			
			CountDownLatch latch = new CountDownLatch(fl.length);
	
			 maskingTaskPool =new ThreadPool(15);// 本地脱敏需要的复制线程池
			
			for(int i=0;i<fl.length;i++){
				MysqlExpFileToFileThread2 thread = new MysqlExpFileToFileThread2(i,
						fileUrl,fl[i],colslist,	this.task,
						rulesPath,interfaceUrl,table_id,tableTask,null,latch,
						null,maskingTaskPool);
				
				while(true){
					try {
						Thread.sleep(1000);
					} catch (InterruptedException e) {
						e.printStackTrace();
					}
					if(maskingTaskPool.taskQueue.size()<=ContantsUtils.QUEUE_SIZE){
						maskingTaskPool.addExecuteTask(thread);
						logger.info("文件:"+tableTask.getTableOwner()+"."+ tableTask.getTableName()+"脱敏线程"+i+"加入线程池..");
						break;
					}
					
				}
			}
			
			latch.await();
			while (true) {
				if ((maskingTaskPool.taskQueue.isEmpty() && maskingTaskPool.pausableThreadPool.getQueue().isEmpty()) || maskingTaskPool.IS_POOL_STOP) {
					maskingTaskPool.pausableThreadPool.shutdown();
					if (maskingTaskPool.pausableThreadPool.isTerminated()) {
						logger.info("pool.taskQueue.isEmpty()= "+maskingTaskPool.taskQueue.isEmpty() +
								"pool.pausableThreadPool.getQueue().isEmpty()="+maskingTaskPool.pausableThreadPool.getQueue().isEmpty()+
								" pool.IS_POOL_STOP="+ maskingTaskPool.IS_POOL_STOP+"<" + "文件:"+tableTask.getTableOwner()+"."+ tableTask.getTableName()+ ">任务完成!");
						logger.info("共计执行线程="+maskingTaskPool.pausableThreadPool.getCompletedTaskCount());
						break;
					}
				}
				try {
					Thread.sleep(1000);
				} catch (InterruptedException e) {
					e.printStackTrace();
				}
			}

		} catch (Exception e) {
			logger.error(tableTask.getTableOwner()+"."+ tableTask.getTableName()+" 添加线程池出现异常");
			e.printStackTrace();
			return false;
		}finally {
			if(maskingTaskPool!=null)
			maskingTaskPool.destroyPool();
		}
	 	
	/*	TableTaskMapper tableTaskMapper = (TableTaskMapper)SpringUtil.getBean("tableTaskMapper");
				TableTask _tableTask = tableTaskMapper.selectByPrimaryKey(this.tableTask.getTableId());
				logger.info(">>this.tableTask.getTableId()=:"+this.tableTask.getTableId());
				logger.info(">>_tableTask.getStatus()=:"+_tableTask.getStatus());		
		if(_tableTask.getStatus()==26){
			return false;
		}	
		*/
		
		File file=new File(fileUrl);
		for(File f: file.listFiles()){
			if(f.isFile()&&f.getName().indexOf(".spl_")>0&&f.getName().indexOf(".enc")<0)
				try {
					String newFilePath = f.getCanonicalPath();
					
					for(String sourceFilePath:fs){
						
						logger.info("脱敏后文件："+newFilePath+"脱敏前文件："+sourceFilePath);
						
						
						if(newFilePath.equals(sourceFilePath)){
							return false;
						}
					}
							
				} catch (IOException e) {
					e.printStackTrace();
				}
		}
		
		
		logger.info(tableTask.getTableOwner()+"."+ tableTask.getTableName()+" 脱敏线程池结束！");
		return true;
		
	}

	private boolean split(String MYSQL_EXPDBFILE_PATH) {



		String shellUrl = getShellUrl();
		String fileUrl = MYSQL_EXPDBFILE_PATH;
		fileUrl = fileUrl +  tableTask.getTableOwner() +"/" +tableTask.getTableName() +"/";
		
		long splitFileNumber = 100000;
		String splitNum = ParamUtil.paramMap.get("EXP_FILE_SPLIT_NUM");
		if(null!=splitNum){
			splitFileNumber = Long.parseLong(splitNum);
		}
		
		
		// 获取表名
		String tableName =  tableTask.getTableName() ;
	   	String[] str=new String[]{"sh "+shellUrl+"/split.sh " +
	     		(fileUrl + "/" + tableName+".csv")+
	     		" "+splitFileNumber+" "+tableName+".spl "+fileUrl};
	     
	     
	   	logger.info( fileUrl+"执行分割命令:"+str[0]);
	   	
	    
		   //	3拆分完成，4拆分失败
		    if(exec(str)){
		    	//return true;
		    }else{
		    	return false;
		    }	
			
	   	
	   	File file=new File(fileUrl);
		List<String> fs = new ArrayList<String>();
		for(File f: file.listFiles()){
			if(f.isFile()&&f.getName().indexOf(".spl_")>0)
				try {
					fs.add(f.getCanonicalPath()) ;
				} catch (IOException e) {
					e.printStackTrace();
				}
		}
		String[] fl = new String[fs.size()];
		for(int i = 0; i<fs.size(); i++){
			fl[i] = fs.get(i);
		}
		
		logger.info("文件:"+tableTask.getTableOwner()+"."+ tableTask.getTableName()+"共有["+fl.length+"]个文件");
		if(fl.length==0){
			return false;
		}else{
			return true;
		}
		
	}

	private boolean exportDB(SourceTargetDef sourceDef,String mkFilePath,String MYSQL_EXPDBFILE_PATH) {

		//库到文件
		logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"开始file导出....");
		
		StringBuffer command = new StringBuffer();
		
		Long startTime= System.currentTimeMillis();
		
		String splitTag = new String(new char[] {0x03});
		
	//	splitTag = splitTag+"zhhr"+splitTag;
		
		
		String MYSQL_EXP_LOAD_SPLIT_TAG = ParamUtil.getParamValue("MYSQL_EXP_LOAD_SPLIT_TAG");
		MYSQL_EXP_LOAD_SPLIT_TAG = 
(null == MYSQL_EXP_LOAD_SPLIT_TAG || "".equals(MYSQL_EXP_LOAD_SPLIT_TAG.trim()))?"0x03":MYSQL_EXP_LOAD_SPLIT_TAG;
		
		logger.info("MYSQL_EXP_LOAD_SPLIT_TAG=:"+MYSQL_EXP_LOAD_SPLIT_TAG);
		
		splitTag = FileUtils.getExpLoadFileSeparator(MYSQL_EXP_LOAD_SPLIT_TAG);
		
		logger.info("splitTag=:"+splitTag);
		
		command.append("cd "+ParamUtil.getParamValue("MYSQL_PATH")+" \n");
		command.append("mysql -A "+this.tableTask.getTableOwner()+" -h ");
		command.append(sourceDef.getIpAddress());
		command.append(" -u "+sourceDef.getDatabaseUser());
		command.append(" --port="+sourceDef.getPortNumber());
		command.append(" -p'"+sourceDef.getDatabasePassword()+"' -ss -e ");
		
		
				
		command.append("\"set names utf8;SELECT ");
		if(hasMysqlLoadInsert) {
			command.append(isNullCol(getMaskCols()));
		}else {
			command.append(isNullCol(this.cols));
		}
		//command.append(isNullCol(this.cols));
		//command.append(isNullCol(getMaskCols()));
		command.append(",'#HRhr#' from \\`"+this.tableTask.getTableOwner()+"\\`.\\`"+this.tableTask.getTableName()+"\\` \"");
		command.append("| sed 's/\\t/"+splitTag+"/g' > "+MYSQL_EXPDBFILE_PATH+"/"+tableTask.getTableOwner() +"/" +tableTask.getTableName() +"/"+this.tableTask.getTableName()+".csv");
		
		logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"开始file导出...."+command);
		
		logger.info("创建目录"+"/"+MYSQL_EXPDBFILE_PATH+"/"+tableTask.getTableOwner() +"/" +tableTask.getTableName() +"/");
		FileUtils.mkDirDel("/"+MYSQL_EXPDBFILE_PATH+"/"+tableTask.getTableOwner() +"/" +tableTask.getTableName() +"/");
		
		
		boolean mkExport = FileUtils.mkShFile(command.toString(), mkFilePath+"/"+this.task.getId()+"/", this.tableTask.getTableOwner() + "_" + this.tableTask.getTableName() + ".sh");
		String sh = "sh " + mkFilePath + "/"+this.task.getId()+"/" + this.tableTask.getTableOwner() + "_" + this.tableTask.getTableName()	+ ".sh";

		logger.info("文件file导出"+mkExport+"LOAD  命令=:" + sh + "::开始!");

		String[] str2 = new String[] { sh };

		ShellUtils.exec(str2);
		
		command.setLength(0);
	
		Long endTime = System.currentTimeMillis();
		
		logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"导出文件用时:"+((endTime-startTime)/1000)+"秒");
		
		long file_size = FileUtils.getFileSizeByNIO(MYSQL_EXPDBFILE_PATH+"/"+tableTask.getTableOwner() +"/" +tableTask.getTableName() +"/"+this.tableTask.getTableName()+".csv");
		
		if(file_size<=0){
			logger.error(MYSQL_EXPDBFILE_PATH+"/"+tableTask.getTableOwner() +"/" +tableTask.getTableName() +"/"+this.tableTask.getTableName()+".csv 文件大小为0，导出失败");
			return false;
		}else{
			logger.info(MYSQL_EXPDBFILE_PATH+"/"+tableTask.getTableOwner() +"/" +tableTask.getTableName() +"/"+this.tableTask.getTableName()+".csv 文件大小为:"+file_size);
			return true;
		}
		
		
		
	}
	
	/**
	 * shell脚本生成路径
	 */
	private String getShellUrl(){
		String url = this.realPath + "/zxshell/";
		File dirFile=new File(url);
		if(!dirFile.isDirectory()){
			dirFile.mkdirs();
		}
		return url ;
	}
	
	/**
	 * 导出文件所在路径
	 */
	private String getExportFileUrl(){
		String url = ParamUtil.paramMap.get("LOG_FILE_PATH");
		if(url==null)
			url = "/usr/tmp/";
		url = url + "/expdbfile/";
		File dirFile=new File(url);
		if(!dirFile.isDirectory()){
			dirFile.mkdirs();
		}
		return url;
	}
	
	private void writeFile(StringBuffer fileSb,String fileName){
		try {
			OutputStream os = new FileOutputStream(new File(fileName));
			os.write(fileSb.toString().getBytes());
			os.flush();
			os.close();
		} catch (FileNotFoundException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		} catch (IOException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
	}

	//private HashMap<String, StringBuffer> shellMap = new HashMap<String, StringBuffer>();
	
	
	private StringBuffer getMergeShell() {
		
		SourceTargetDef sourceTargetDef = DBUtils.getsourceTargeDefById(this.task.getSourceId());
		this.database = sourceTargetDef.getDatabaseName();
		String fileUrl = getExportFileUrl();
		fileUrl = fileUrl + "/"+this.database +"/" + tableTask.getTableOwner() +"/" +tableTask.getTableName() +"/";
		String strLineSp = " \n";
				
		StringBuffer mergeSb = new StringBuffer();
		mergeSb.append("#!/bin/sh").append(strLineSp);
		mergeSb.append(". ~/.bash_profile").append(strLineSp);
		mergeSb.append("cd "+fileUrl).append(strLineSp);
		mergeSb.append("cat *.enc >> "+tableName+".del").append(strLineSp);
		mergeSb.append("rm -rf *.enc ").append(strLineSp);
		
		return mergeSb;
	}
	
	 /**
	    * 执行分割任务
	    * @param args
	    */
	   public  boolean exec(String args[]) {  

		   logger.info("in exec()");
			String execStr = "";
			if(args.length>=1){
				execStr = args[0];
			}else{
				System.out.println("参数为空!!!!");
				return false;
			}
			
		       Process process = null;  
		       List<String> processList = new ArrayList<String>();  
		       try {  
		           process = Runtime.getRuntime().exec(execStr);  
		           BufferedReader input = new BufferedReader(new InputStreamReader(process.getInputStream()));  
		           String line = "";  
		           while ((line = input.readLine()) != null) {  
		        	   
		        	   logger.info(">>>>"+line);
		        	   
		               processList.add(line);  
		           }  
		           input.close();  
		       } catch (IOException e) {  
		           e.printStackTrace();  
		           return false;
		       }  
		 
		       if(null!=processList && processList.size()>=1){
		    	   for (String line : processList) {  
			    	   logger.info(">>>>>>:"+line);  
			       }  
		       }else{
		    	   logger.info("processList  为空！");
		       }
		       
		       logger.info("exec() end...");
		       return true;
		   
	   }  
	   
	   
	   public  boolean callShell(String shellString ) {  
	       try {  
	           Process process = Runtime.getRuntime().exec(shellString);  
	           int exitValue = process.waitFor();  
	           if (0 != exitValue) {  
	        	   
	        	   logger.info("call shell failed. error code is :" + exitValue);
	        	   return false;
	           }  
	       } catch (Throwable e) {  
	    	   logger.info("call shell failed. " + e);
	    	   return false;
	       }  
	       return true;
	   }  
	   /**
	    * 判断文件是否存在!
	    * @param file
	    * @return
	    */
	   public static boolean judeFileExists(String file1) {
		   File file = new File(file1);
		   
		        if (file.exists()) {
		        	return true;
		          } else {
		        	return false;
		          }
		   
		       }
	   
	   
	   public boolean deleteFile(String sPath) {  
		   boolean flag = false;  
		   File file = new File(sPath);  
		    // 路径为文件且不为空则进行删除  
		    if (file.isFile() && file.exists()) {  
		        file.delete();  
		        flag = true;  
		    }  
		    return flag;  
		}  
	   
	   
	   /**
		 * 获取文件大小（M）
		 * @param filePath文件全路径
		 * @return
		 */
		public static long getFileSize(String filePath) {

			//字节B  /1024/1204  M
			File f= new File(filePath);
			if (f.exists() && f.isFile()){
				return f.length()/(1024*1024);///1024/1204;
			}else{
				return 0;
			}

			
		}

	/**
	 * 线程结束（设置表状态）
	 * @param tableTmp 
	 * @param sourceConn 
	 * @param tableName 
	 * @return
	 */
	public boolean onLocalThreadFinished(Task task,TableTask tableTask, String tableTmp, Connection sourceConn, String tableName){
		//Statement st=null;
		String tableId = tableTask.getTableId();
		String skipDirtyData = tableTask.getSkipDirtyData();//是否跳过脏数据
        // 表任务状态：0初始化；1.预处理中;2预处理完成;3执行中；4成功；5失败；6暂停；7停止；8禁用；9完成
		//判断表分页线程是否都执行完
		if(isTablePagingExecuted(tableTask)){ 
				TablePagingMapper tpm = (TablePagingMapper) SpringUtil.getBean("tablePagingMapper");
				TableTask table = new TableTask();
				//查询脱敏后的完成数量
				TableTaskMapper tableTaskMapper = (TableTaskMapper)SpringUtil.getBean("tableTaskMapper");
				TableTask _tableTask = tableTaskMapper.selectByPrimaryKey(tableTask.getTableId());
				long tableTotal=_tableTask.getSourceCount();//原表数据量
				long tableTmpTotal =_tableTask.getTargetCount();//脱敏的数据量
			
				table.setTableId(tableId);
				table.setEndDate(new Date());
				if("Y".equals(skipDirtyData)){//跳过脏数据
					//创建跳过脏数据文件
					if((tableTotal-tableTmpTotal)>0){//脱敏后的数量少于原表数量,写入到文件
						writeDirtyInfo(task,tableTask,tableTotal,tableTmpTotal);
					}
				}
				//分页表状态：1执行中；2成功；3失败；
				int fail_executed = tpm.getCountByStatus(tableId, 3);//失败数量
				if(fail_executed>=1){//有一条失败就算失败！！！
					//TableTaskManager.updateTableTaskStatus(tableId, 5);
					table.setStatus(5);
					TableTaskManager.updateTableTask(table);
				}else{
					table.setStatus(4);
					TableTaskManager.updateTableTask(table);
					
				}
			}
		return true;
	}
	
	 /**
	    * 执行分割任务
	    * @param args
	    */
	   public static List<String> list_exec(String args[]) {  

		 //  System.out.println("in exec()");
			String execStr = "";
			if(args.length>=1){
				execStr = args[0];
			}else{
				System.out.println("参数为空!!!!");
				return null;
			}
			
		       Process process = null;  
		       List<String> processList = new ArrayList<String>(); 
		       BufferedReader input = null;
		       try {  
		           process = Runtime.getRuntime().exec(execStr);  
		           input = new BufferedReader(new InputStreamReader(process.getInputStream()));  
		           String line = "";  
		           while ((line = input.readLine()) != null) {  
		               processList.add(line);  
		           }  
		           
		           return processList;
		          
		       } catch (IOException e) {  
		           e.printStackTrace();  
		           return null;
		       }finally{
		    	   try {
					input.close();
				} catch (IOException e) {
					// TODO Auto-generated catch block
					e.printStackTrace();
				}  
		       }  
	   }  
	   
	private StringBuffer getMergeShell(String MYSQL_EXPDBFILE_PATH) {
			
			String fileUrl = MYSQL_EXPDBFILE_PATH;
			fileUrl = fileUrl  +"/" + tableTask.getTableOwner() +"/" +tableTask.getTableName() +"/";
			String strLineSp = " \n";
					
			StringBuffer mergeSb = new StringBuffer();
			mergeSb.append("#!/bin/sh").append(strLineSp);
			mergeSb.append(". ~/.bash_profile").append(strLineSp);
			mergeSb.append("cd "+fileUrl).append(strLineSp);
			mergeSb.append("cat *.enc >> "+tableTask.getTableName()+"-_-out.csv").append(" && rm -rf *.enc ");
			mergeSb.append(strLineSp);
			
			return mergeSb;
		}

	private String isNullCol(String col){
		
		if(null==cols){
			return "*";
		}
		
		String newCol = "";
		String[] cols1 = col.split(",");
		
		StringBuffer colStr = new StringBuffer();
		
		for(String col1:cols1){
			//ifnull(name3,'\\N')  as name3 
			col1 = col1.replace("`","");
			col1 = col1.replace("\"","");
			col1 = "ifnull(\\`"+col1+"\\`,'\\\\\\N') as \\`"+col1+"\\`";
			
			colStr.append(col1).append(",");
		}
		
		if(null !=colStr && colStr.length()>=1){
			newCol = colStr.substring(0,colStr.length()-1);
		}
		
		return newCol;
		
	}
	private List<String> getTableIndexSql(SourceTargetDef sourceTargetDef,Connection connection) {
		
		//获取分析表SQL
		//tableTask
		Helper helper = new Helper();
		String sql = helper.getSqlByActivityKey(sourceTargetDef.getDataBase().toUpperCase(),"GET_OPERATION_INDEXSQL");
			sql = sql.replace("$OWNER", this.tableTask.getTableOwner());
		  //  sql = sql.replace("$OPERATION", this.sourceDef.getDatabaseName());
		    sql = sql.replace("$TABLENAME", tableTask.getTableName());
		    
	//		logger.info("获取[ "+tableTask.getTableName()+"] inex SQL="+sql);
		   List<String> list=null;
		try {
			list = DBUtils.queryListString(sql,connection );
		} catch (SQLException e) {
			logger.error("获取[ "+tableTask.getTableName()+"] inex SQL="+sql);
			e.printStackTrace();
		}
	return 	list ;
	}
	
	private void operationTableIndex(Connection connection,List<String> list,String operation){
		if(list!=null&&list.size()>0) {
			 for(String sql:list){ 
				 long start=System.currentTimeMillis();
				 sql = sql.replace("$OPERATION", operation);
				 if("DROP".equals(operation)) {
					 sql =  sql.substring(0,sql.indexOf("USING"));
				 }
				 try {
					DBUtils.executeSql(sql,  connection) ;
					  logger.info("操作[ "+tableTask.getTableName()+"] inex SQL="+sql +"[耗时：]"+(System.currentTimeMillis()-start)/1000.0+"秒");
				} catch (SQLException e) {
					logger.error("异常操作[ "+tableTask.getTableName()+"] inex SQL="+sql);
					e.printStackTrace();
				} 
			 }
		 }
	}
	private void operationTableIndex(Connection connection,String operation){
				 long start=System.currentTimeMillis();
				String sql = "ALTER TABLE "+tableTask.getTableOwner()+"."+tableTask.getTableName()+" $OPERATION KEYS";//sql.replace("", operation);
				 try {
					sql = sql.replace("$OPERATION", operation);
					DBUtils.executeSql(sql,  connection) ;
					  logger.info("操作[ "+tableTask.getTableName()+"] inex SQL="+sql +"[耗时：]"+(System.currentTimeMillis()-start)/1000.0+"秒");
				} catch (SQLException e) {
					logger.error("异常操作[ "+tableTask.getTableName()+"] inex SQL="+sql);
					e.printStackTrace();
				} 
	}
	private void operationTableEngine(Connection connection,String operation){
				String  sql ="alter table "+tableTask.getTableName()+" ENGINE= $OPERATION";
						sql = sql.replace("$OPERATION", operation);
				 long start=System.currentTimeMillis();
				  logger.info("操作[ "+tableTask.getTableName()+"] ENGINE SQL="+sql);
				 try {
					DBUtils.executeSql(sql,  connection) ;
				} catch (SQLException e) {
					logger.error("异常操作[ "+tableTask.getTableName()+"] inex SQL="+sql+"[耗时：]"+(System.currentTimeMillis()-start)/1000.0+"秒");
					e.printStackTrace();
				} 
	} 
	private  String getMaskCols() {
		
		List<TableColumnsTask> tableColumnList=  getTableColumnsTask();
		StringBuffer sb=new StringBuffer(); 
		for(TableColumnsTask tableColumn:tableColumnList) {
			//if("MASKING".equals(tableColumn.getBussineType())||"Y".equals(tableColumn.getPkFlag())) 
		//	{
				sb.append(tableColumn.getColumnName()).append(",");
		//	}
				
		 }
		return sb.substring(0, sb.length()-1);
	}
private String getTransferCols(){
		
		TableColumnsTaskMapper tableColumnsTaskMapper = (TableColumnsTaskMapper)SpringUtil.getBean("tableColumnsTaskMapper");
		
		List<TableColumnsTask> tableColumnList= tableColumnsTaskMapper.getTableColumnsTaskListByTableId(tableTask.getTableId());
		StringBuffer sb=new StringBuffer();
		for(TableColumnsTask tableColumn:tableColumnList) {
			if("MOVE".equals(tableColumn.getBussineType())||"Y".equals(tableColumn.getPkFlag())) 
			{
				sb.append(tableColumn.getColumnName()).append(",");
			}
				
		 }
		return sb.substring(0, sb.length()-1);
	}

private List<TableColumnsTask>  getTableColumnsTask() {
	
	TableColumnsTaskMapper tableColumnsTaskMapper = (TableColumnsTaskMapper)SpringUtil.getBean("tableColumnsTaskMapper");
	
	List<TableColumnsTask> tableColumnList= tableColumnsTaskMapper.getTableColumnsTaskListByTableId(tableTask.getTableId());
	List<TableColumnsTask> tableMaskColumnList=new ArrayList<TableColumnsTask>();
	for(TableColumnsTask tableColumn:tableColumnList) {
		if("MASKING".equals(tableColumn.getBussineType())||"Y".equals(tableColumn.getPkFlag())) 
		{
			tableMaskColumnList.add(tableColumn);
		}
			
	 }
	return tableMaskColumnList;
}
	private void closeConnection (Connection srcConn) {
		if(srcConn!=null) {
			try {
				srcConn.close();
			} catch (SQLException e) {
				e.printStackTrace();
			}
		}
	}
	/**
	 * 系统表获得建表语句
	 * @param srcCon
	 * @param sourceOwner
	 * @param srcTableName
	 * @param targetOwner
	 * @param tgtTableName
	 * @return
	 */
	public String getCreateTableSqlByDatebase(Connection srcCon,String sourceOwner,String srcTableName){
			
			StringBuilder strBuf = new StringBuilder();
			String tempTable = StringUtils.getOtherDBTmpTableName("MYSQL",sourceOwner, srcTableName, 64);
			
		    Statement st = null;
		    ResultSet rst = null;
			String sql ="select   ORDINAL_POSITION column_id,COLUMN_NAME,DATA_TYPE, COLUMN_TYPE data_length,IS_NULLABLE nullable,COLUMN_KEY pk_column" +
					",CHARACTER_SET_NAME,COLLATION_NAME    from INFORMATION_SCHEMA.COLUMNS  where   TABLE_SCHEMA= '"+sourceOwner+ "' and   TABLE_NAME='"+srcTableName+ "' order by ORDINAL_POSITION";
			try {
				strBuf.append("CREATE TABLE  ").append(tempTable).append("(").toString();
				st = srcCon.createStatement();
				logger.info(tempTable+"获取列信息SQL=："+sql);
				rst = st.executeQuery(sql);
				while(null!=rst&&rst.next()){
					String columnType = rst.getString("DATA_TYPE");
					String columnName = rst.getString("COLUMN_NAME"); //获取指定列的列名称
					String columnTypeName =rst.getString("data_length"); //返回指定列的数据类型在数据源中的名称。它的返回值是一个String对象；
					
					String character_set_name = rst.getString("CHARACTER_SET_NAME");
					String nullable=rst.getString("nullable");
					String COLLATION_NAME = rst.getString("COLLATION_NAME");
					
					if("timestamp".equalsIgnoreCase(columnType)){
						columnTypeName += " DEFAULT CURRENT_"+columnTypeName;
					}
					strBuf.append("`").append(columnName).append("`").append("  ").append(columnTypeName);
					
					if(null != character_set_name && null != COLLATION_NAME){
					if(character_set_name.toLowerCase().indexOf("_bin")>=0 || COLLATION_NAME.toLowerCase().indexOf("_bin")>=0){
						strBuf.append(" COLLATE ").append(COLLATION_NAME);
					}else {
						strBuf.append(" CHARACTER SET ").append(character_set_name);
					}
					}
					if("NO".equals(nullable)) {
						strBuf.append(" NOT NULL ");
						if("date".equals(columnType)) {
							strBuf.append(" DEFAULT '1000-01-01' ");
						}else if("datetime".equals(columnType)) {
							strBuf.append(" DEFAULT '1000-01-01 00:00:00' ");
						}else if("timestamp".equals(columnType)) {
							strBuf.append(" DEFAULT  '1970-01-01 00:00:01' UTC ");
						}
					}
					
					strBuf.append(",");
				}
				strBuf.append(")");
				String createTableSql = strBuf.toString().replace(",)", ")");
				
				logger.info("建表语句:"+createTableSql);
				return createTableSql;
			} catch (Exception e) {
				e.printStackTrace();
				return null;
			}finally{
				try {
					if(st != null)
						st.close();
					if(rst != null)
						rst.close();
				} catch (Exception e2) {
					e2.printStackTrace();
				}
				
			}
		}

	private void createTemporaryTable(Connection srcConn) {

		String creatSql = getCreateTableSqlByDatebase( srcConn,tableTask.getTableOwner(),tableTask.getTableName());
		logger.info("创建临时表：" + creatSql);
		try {
			dropTemporaryTable( srcConn);
			DBUtils.executeSql(creatSql, srcConn);
		} catch (SQLException e) {
			logger.error("异常创建临时表:"+ creatSql);
			e.printStackTrace();
		}

	}
	
	private void dropTemporaryTable(Connection srcConn) {

		String dropSql = "drop table "+tableTask.getTableOwner()+"."+getTemporaryTableName();
		logger.info("删除临时表：" +dropSql );
		try {
			DBUtils.executeSql(dropSql, srcConn);
		} catch (SQLException e) {
			logger.warn("异常创建临时表:"+ dropSql);
		}

	}
	
	private void insertTemporaryTable(Connection srcConn) throws SQLException {
	      String maskColsStr=getMaskCols();
         StringBuffer sb=new StringBuffer();
         sb.append("INSERT INTO ")
         .append(tableTask.getTableOwner())
         .append(".")
         .append(tableTask.getTableName())
         .append(" SELECT * ")
         //.append(maskColsStr)
         .append(" FROM ")
         .append(tableTask.getTableOwner())
         .append(".")
         .append(getTemporaryTableName())
         .append(" ON DUPLICATE KEY UPDATE ");
         String[] maskCols=maskColsStr.split(",");
         for(String maskCol:maskCols) {
        	 sb.append(maskCol)
             .append("= VALUES( ")
             .append(maskCol)
             .append("),");
         }
         
         
		String insertSql = sb.substring(0, sb.length()-1);
		logger.info("更新表：" +insertSql );
			DBUtils.executeSql(insertSql, srcConn);

	}
	private String getTemporaryTableName() {

		return tableTask.getTableName()+"_hrtmp";

	}
	
	private boolean hasMysqlLoadInsert() {

		String mysqlLoadInsert = ParamUtil.getParamValue("MYSQL_LOAD_INSERT");
		if ("Y".equals(mysqlLoadInsert)&&this.tableTask.getStoreSize()/1024/1024/1024 >30) {
			TableColumnsTaskMapper tableColumnsTaskMapper = (TableColumnsTaskMapper) SpringUtil
					.getBean("tableColumnsTaskMapper");
			List<TableColumnsTask> tableColumnList = tableColumnsTaskMapper
					.getTableColumnsTaskListByTableId(tableTask.getTableId());
			for (TableColumnsTask tableColumn : tableColumnList) {
				if ("MOVE".equals(tableColumn.getBussineType()) && "Y".equals(tableColumn.getPkFlag())) {
					return true;
				}
			}
			return false;
		} else {
			return false;
		}
	} 
}
