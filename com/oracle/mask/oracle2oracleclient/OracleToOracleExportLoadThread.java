package com.oracle.mask.oracle2oracleclient;


import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.FileWriter;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.sql.Connection;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Queue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import org.apache.log4j.Logger;
import beans.JavaClassReaderInterface;
import com.core.mask.DbToDbThread;
import com.core.mask.TableTaskManager;
import com.core.pool.ThreadPool;
import com.core.scan.MaskingInfo;
import com.core.utils.DBUtils;
import com.core.utils.FileUtils;
import com.core.utils.Helper;
import com.core.utils.RetMsg;
import com.core.utils.StringEncrypter;
import com.core.utils.StringUtils;
import com.core.utils.StringEncrypter.EncryptionException;
import com.file.mask.OracleExpFileToFileThread;
import com.oracle.utils.OracleBroker;
import com.oracle.utils.OracleHelper;
import com.zhhr.dao.SourceTargetDefMapper;
import com.zhhr.dao.TableColumnsTaskMapper;
import com.zhhr.dao.TablePagingMapper;
import com.zhhr.dao.TableTaskMapper;
import com.zhhr.dao.TaskMapper;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.TableColumnsTask;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.SpringUtil;
import com.zhhr.util.TaskStatusContants;

/**
 * @author 
 *  oracleExpLoad
 */
@SuppressWarnings("unchecked")
public class OracleToOracleExportLoadThread extends DbToDbThread implements Runnable{
	Logger logger= Logger.getLogger(OracleToOracleExportLoadThread.class);

	private String tableName;//原表名
	private TableTask tableTask;
	private String cols;
//	private String id;//分页表主键
	private String realPath;
//	private String tableTmp;
	private Task task;
//	private long threadNumber;
	private String database = "sample";
	
	private String expUrl = "/usr/tmp";
	
	private String version = null;
	
	private ThreadPool maskingPool;//脱敏的线程池
	
	private String sourceDefId;
	private String targetDefId;	
	
	public String databasecharacter=null;
	
	private String targetFile = null;
	
	
	String DBCharset;
	String[] columns = null;
	//存放文件名称
	Queue<String> fileQueue=new LinkedList<String>();
	//脱敏数据库数量
	private AtomicLong atomicSum=new AtomicLong(0);
	private  volatile  int shellResult =Integer.MAX_VALUE;
	// 同表多次脱敏区别标识
	String configIdMs = null;
	
	
	public OracleToOracleExportLoadThread(Task task,String tableName,
							TableTask tableTask,String cols,String realPath,ThreadPool maskingPool,
	String sourceDefId,String targetDefId,String[] colums						
	){
		this.task=task;
		this.tableName=tableName;
		this.tableTask = tableTask;
		this.cols = cols ;
		this.realPath=realPath;
		this.maskingPool = maskingPool;
		this.sourceDefId=sourceDefId;
		this.targetDefId=targetDefId;
		this.columns = colums;
	}
	
	public Connection getDbConnection(String sourceTargetId) {
		OracleBroker ob=new OracleBroker();
		Connection conn=ob.getOracleConnById(sourceTargetId);
		return conn;
	}
	
	@SuppressWarnings("unused")
	public void run() {

		logger.info("OracleEXPORT["+tableName+"]线程,启动!");
		String tableId = this.tableTask.getTableId();
		this.tableTask.setStartDate(new Date());
		this.tableTask.setEndDate(null);
		
		
TableTask tableTask1 = new TableTask();
		tableTask1.setStartDate(new Date());
		tableTask1.setEndDate(null);
		tableTask1.setStatus(3);
		tableTask1.setRetmessage("");
		tableTask1.setTableId(this.tableTask.getTableId());
		
		TableTaskManager.updateTableTask(tableTask1);
		
	//	TableTaskManager.updateTableTask(tableTask);
		
		
		this.sourceDefId=sourceDefId;
		this.targetDefId=targetDefId;
		
		SourceTargetDef sourceDef = getSourceOrTargetDef(this.sourceDefId);
		
		SourceTargetDef targetDef = getSourceOrTargetDef(this.targetDefId);
		
		
		int status = this.tableTask.getStatus();
	//	TableTaskManager.updateTableTaskStatus(tableId, 3);//执行中
		
		Connection srcConn = getDbConnection(this.tableTask.getSourceId());

		boolean ok = false ;
		// 21导出完成，22导出失败，23拆分完成，24拆分失败，25脱敏完成，26脱敏失败，27合并完成，28合并失败，29load完成，30load失败
		//公司字典有变化21转为31导出完成，22转为32导出失败
		logger.info("OracleEXPORT["+tableName+"]begin 当前状态： "+ status);
		//1.export导出文件
		String interfaceUrl = this.realPath + "/WEB-INF/classes/beans/";// set算法接口的路径
		String LOG_FILE_PATH = ParamUtil.getParamValue("LOG_FILE_PATH");

		final long submitNum = tableTask.getSubmitNumber(); // 批量提交数
		
		final	String databasecharacter = sourceDef.getFileCharset();
		// 3.脱敏执行
		// 获取所有的脱敏列
		MaskingInfo maskingInfo = null;
		Helper helper = new Helper();
		try {
				maskingInfo = helper.getRuleAssigns(LOG_FILE_PATH, interfaceUrl, tableTask.getTableId());
			if (!"0000".equals(maskingInfo.getRetCode())) {
				logger.error("获取算法异常RetMessage()=:"+maskingInfo.getRetMessage());
			//	Helper.insertTableErrorInf(task, tableTask, "", "", this.thread_sql, 0, maskingInfo.getRetMessage());
				return;
			}
		} catch (IOException e) {
			e.printStackTrace();
			RetMsg retMsg = new RetMsg();
			retMsg.setRetCode("9972");
			retMsg.setRetMessage("获取算法信息异常:" + e.getMessage());
		//	super.updateTablePagingStatus(tablePaging_id, 3);
		//	Helper.insertTableErrorInf(task, tableTask, "", "", this.thread_sql, 0, "获取算法信息异常:" + e.getMessage());
			return;
		}
		
		logger.info("获取算法完成！");
		final List<?> colNames = (List<?>) maskingInfo.getMaskCols();
		final JavaClassReaderInterface[] clReader = (JavaClassReaderInterface[]) maskingInfo.getClReaders();

		List<String> split_sql_list=OracleHelper.getD2DTableShell(this.tableTask,sourceDef,targetDef,super.getColumns(this.tableTask.getTableId()));
		
		execShell(split_sql_list.get(0));
		
		
		
		
		final List<String> targetFiles =  new ArrayList<String>();

		//	String sourcePath=null;
		//	String maskPath=null;
			//shell 没有执行完成
			//if(shellResult==Integer.MAX_VALUE) {
		String threadCount = ParamUtil.getParamValue("ORACLECLIENTTHREADCOUNT");
		int count1 = 10;
		
		if(null == threadCount || "".equals(threadCount.trim())){
			 count1 = 10;
		}else{
			 count1 = Integer.parseInt(threadCount.trim());
		}
		
			 ExecutorService pool = Executors.newFixedThreadPool(count1);
				while(true) {
					
				logger.info("shellResult=："+shellResult+"|Integer.MAX_VALUE=:"+Integer.MAX_VALUE+"|fileQueue.size()=:"+fileQueue.size());
					
				
				logger.info("this.tableTask.getTableId()=:"+this.tableTask.getTableId());
				TableTask tableTask = TableTaskManager.getTableTaskByTableId(this.tableTask.getTableId());
				
				logger.info("tableTask.getStatus()=:"+tableTask.getStatus());
				logger.info("tableTask.getRetmessage()=:"+tableTask.getRetmessage());
				if(null!=tableTask && tableTask.getStatus()!=5){
					
				}else{
					logger.error(tableName+"脱敏失败！");
					return;
				}
				
				
				
				if (shellResult<Integer.MAX_VALUE&&fileQueue.size()==0) {
					//	continue
					
					logger.info("shellResult<Integer.MAX_VALUE&&fileQueue.size()==0");
					
						break;
					}else if(fileQueue.isEmpty()) {
						logger.info("fileQueue.isEmpty()");
						//休眠5s
						try {
							TimeUnit.SECONDS.sleep(5);
						} catch (InterruptedException e) {
							// TODO Auto-generated catch block
							e.printStackTrace();
						}
					}else {
						logger.info("else");
						
						final String sourcePath=fileQueue.poll();
						
						targetFile = sourcePath;
						
						/*File file = new File(sourcePath);
						if(file.exists()){
							
						}else{
							logger.error(sourcePath+"文件不存在！");
							TableTask table = new TableTask();
							table.setTableId(this.tableTask.getTableId());
							table.setEndDate(new Date());  
							table.setStatus(5);
							table.setRetmessage(StringUtils.getRetMessage(sourcePath+"文件不存在！", 300));
							TableTaskManager.updateTableTask(table);
						}*/
						
						targetFiles.add(targetFile);
						
						if ("MASKING".equals(tableTask.getBussineType())) {
							logger.info("脱敏："+targetFile);
						}else{
							logger.info("迁移跳过脱敏过程！");
							continue;
						}
						
						
            			logger.info(sourcePath+"，添加到线程池中。。。");
						pool.execute(
								new Runnable() {
					                @Override
					                public void run() {
					                	
					                	logger.info(" run()");
					                	String delFlag = ParamUtil.paramMap.get("RM_EXP_LOAD_FILE");
					                	
					            		BufferedWriter writer = null;
					            		BufferedReader reader = null;
					            		try {
					            			// 脱敏
					            			logger.info(">>databasecharacter=:"+databasecharacter);
					            			
					            			
					            			if("WE8ISO8859P1".equals(databasecharacter)) {
					            				reader = new BufferedReader(new InputStreamReader(new FileInputStream(sourcePath), "iso8859-1"));
						            			writer = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(sourcePath.replace(".mask", "")+".csv"), "iso8859-1"));
					            			}else{
					            				reader = new BufferedReader(new InputStreamReader(new FileInputStream(sourcePath), databasecharacter));
						            			writer = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(sourcePath.replace(".mask", "")+".csv"), databasecharacter));
					            			}
					            			
					            			long start = System.currentTimeMillis();
					            			// while ((source_rs != null) && (source_rs.next())) {
					            			StringBuffer maskLineBuffer = new StringBuffer();
					            			int index = -1;
					            			int count = 0;
					            			
					            			StringBuffer newLine = new StringBuffer("");
					            			
								/*{COMPANY=VARCHAR2, CHINESE_NAME=VARCHAR2, MOBILE=VARCHAR2, CREATE_TIME=DATE,
								 *  ADDRESS=VARCHAR2, CHINESE_ID=VARCHAR2, MAIL=VARCHAR2, NUM=VARCHAR2}*/
					            			logger.info("columns====:"+getCols(columns));
					            			
					            			while (reader.ready()) {
					            				// data_length++;
//					            				if (pool.IS_POOL_STOP) {
//					            					break;
//					            				}
					            				String lineeee = reader.readLine();
					            				lineeee = lineeee.replace("\n", "").replace("\r","");
					            				String[] lines = lineeee.split("\001", -1);
					            				if(lines.length!=columns.length){
					            					logger.error("截取出的文件内容长度不一致：lines.length=："+lines.length +"|columns.length=:"+columns.length
					            						//	+lineeee
					            					);
					            					newLine.append(lineeee);
					            					if(newLine.toString().split("\001", -1).length==columns.length){
					            						lines = newLine.toString().split("\001", -1);
					            						logger.info(">>>合并OK！");
					            						newLine.setLength(0);
					            					}else{
					            						continue;
					            					}
					            				//	maskLineBuffer.append(reader.readLine()+"\n");
					            				}
					            				
					            				for (int i = 0; i < columns.length; i++) {
					            					index = colNames.indexOf(columns[i]);
					            					
					            					String colValue = lines[i];
					            					
					            				/*	if(null!= colValue){
					            						colValue = new String(colValue.getBytes("iso8859-1"), "GBK");
					            					}*/
					            					
					            					maskLineBuffer.append((index > -1 ? 
					            							clReader[index].encrypt(
					            									
					            									colValue
					            							
					            							)  +"\001"
					            							: lines[i]) +"\001");
					            				}
					            				writer.write(maskLineBuffer.substring(0, maskLineBuffer.lastIndexOf("\001")) +"\r\n");
					            				maskLineBuffer.setLength(0);
					            				atomicSum.incrementAndGet();
					            				count++;
					            				//logger.info("count=:"+count);
					            				if (count % (submitNum * 10) == 0) {
					            					logger.info(sourcePath.replace(".mask", "") +  " 写入文件:" + atomicSum.get());
					            					// task_logger.info(this.tableTask.getTableOwner() + "." +
					            					// this.tableTask.getTableName() + "线程"+ this.pagingNumber + " ,写入文件:" +
					            					// sourceCount);
					            					writer.flush();
					            				}
					            			}
					            			writer.flush();
					            			maskLineBuffer.setLength(0);
					            			writer.close();
					            			logger.info(sourcePath.replace(".mask", "") + " 脱敏完成，耗时:" + (System.currentTimeMillis() - start) / 1000.0 + " 秒");
					            		} catch (Exception e) {
					            			e.printStackTrace();
					            		} finally {
					            			if (null != writer) {
					            				try {
					            					writer.close();
					            				} catch (IOException e) {
					            					e.printStackTrace();
					            				}
					            			}
					            			//if ("MASKING".equals(tableTask.getBussineType())) {
					            			if("Y".equalsIgnoreCase(delFlag)){
					            				File file = new File(sourcePath);
					            				logger.info(sourcePath + " ,删除文件成功.............");
					            				file.delete();
					            			}	
					            			//}
					            		}
					            	//		}
					            	//	});
					            		//	thread.start();
					            			
					            	 	
					                }	
								
								});
								
						//maskFile( sourcePath, sourcePath.replace(".mask", ""), colNames, clReader, submitNum,this.delimiter);
					}
				}
				pool.shutdown();
				while (true) {  
		            if (pool.isTerminated()) {  
		                logger.info(this.tableName+"结束了！！！！！！！！！！！！！！！！！！！！！！！！！");  
		                break;  
		            }  
		            try {
						Thread.sleep(200);
					} catch (InterruptedException e) {
						// TODO Auto-generated catch block
						e.printStackTrace();
					}  
		        }  
		
		
		logger.info("OracleEXPORT["+tableName+"]after merge 当前状态： "+ status+"开始load文件！");
		String delFlag = ParamUtil.paramMap.get("RM_EXP_LOAD_FILE");
		
		
		//5.load文件到库表
		//if(27==status || 30==status){}

		if(null != targetFiles && targetFiles.size()>=1){
			
			for(String targetFile:targetFiles){
				
				try {
					
					if ("MASKING".equals(tableTask.getBussineType())) {
					targetFile = targetFile.replace(".mask", "")+".csv";
					}else{
						targetFile = targetFile;
					}
					logger.info("load到目标表："+targetFile);
					
					String bb = targetFile.substring(targetFile.lastIndexOf("/")+1,targetFile.length());
					
					logger.info("处理后目标表："+bb);
					
				//	ok = load(this.targetFile.replace(".mask", ""));
				List<String> lists = OracleHelper.getImpTableShell(this.tableTask, sourceDef , targetDef, columns,bb);
					execLoadShell(lists.get(0));
				} catch (Exception e) {
					logger.info("OracleEXPORT["+tableName+"]load文件失败！");
					e.printStackTrace();
					TableTaskManager.updateTableTaskStatus(tableId, 30);
					super.updateTaleHis(tableTask, task);
					status = 30;
					return ;
				}
				
				TableTaskManager.updateTableTaskStatus(tableId, 29);
				super.updateTaleHis(tableTask, task);
				status = 29;
				logger.info("OracleEXPORT["+tableName+"]load文件成功！");
				
				try {
					if("Y".equalsIgnoreCase(delFlag)){
					logger.info("删除脱敏mask："+targetFile.replace(".mask", "")+".csv");
					logger.info("删除脱敏ctl："+targetFile.replace(".mask", "")+".csv.ctl");
					FileUtils.deleteFile(targetFile.replace(".mask", "")+".csv");
					FileUtils.deleteFile(targetFile.replace(".mask", "")+".csv.ctl");
					}
				} catch (Exception e1) {
					logger.error("删除脱敏mask或ctl异常：",e1);
					// TODO Auto-generated catch block
					e1.printStackTrace();
				}
				
			}
			
		}
		
		//6.结束更新任务状态
		
		//TableTaskManager.updateTableTaskStatus(tableId, 4);
		//源条数
		
		
		

		TableTask targetTableTask = super.getTableTaskByID(tableId);
		
		long sourceCount = targetTableTask.getSourceCount();
		
		long targetCount = targetTableTask.getTargetCount();
		
	/*	if(targetCount<sourceCount){
			table.setStatus(5);	
		}else{
			table.setStatus(4);
		}*/
		
		TableTask table = new TableTask();
		table.setTableId(tableId);
		table.setEndDate(new Date());  
		table.setStatus(4);
		table.setTargetCount(sourceCount);
		table.setMaskWay("6");
		TableTaskManager.updateTableTask(table);
		super.updateTaleHis(table, task);
		
		try {//load 结束，删除脱敏文件
			
			if("Y".equalsIgnoreCase(delFlag)){
				
				String ORACLE_EXPDBFILE_PATH = ParamUtil.getParamValue("ORACLE_EXPDBFILE_PATH");
				
				
				String logPath = ORACLE_EXPDBFILE_PATH+"/"+this.tableTask.getTableOwner()+"/"+this.tableTask.getTableName()+"/log.log";
				
				logger.info(">删除日志文件>logPath==:"+logPath);
				FileUtils.deleteFile(logPath);
			}
					
			
			
			if("Y".equalsIgnoreCase(delFlag) && sourceCount == tableTask.getSourceCount()){
				SourceTargetDef sourceTargetDef = DBUtils.getsourceTargeDefById(this.task.getSourceId());
				this.database = sourceTargetDef.getDatabaseName();
				String fileUrl = getExportFileUrl();
				fileUrl = fileUrl + "/"+this.database +"/" + tableTask.getTableOwner() +"/" +tableTask.getTableName() +"/";
				String[] str=new String[]{"rm -rf " +fileUrl};
			     
			   	logger.info( "load 结束，执行删除命令:"+str[0]);
			    exec(str); 
			}
		} catch (Exception e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
		logger.info("OracleEXPORT["+tableName+"]线程,结束!");

	}

	
	private boolean load(String targetFile) {
		
		///usr/lib/oracle/11.1/client64/bin/sqlldr  userid=yuw_test33/yuw_test33@172.16.1.201:1521/orcl    control='/home/jiaxing/oracle_ctl_yw/data.ctl'  log='/home/jiaxing/oracle_ctl_yw/log.log' skip=1  rows=5000   bindsize=5242880 readsize=10485760 
		String isCreate = ParamUtil.paramMap.get("ORACLE_SHELL_ISCREATE");
		String fi = getShellUrl() + tableTask.getTargetTableOwner()+"."+tableTask.getTableName() +"_sqlldr.ctl" ;
		//fi="D:\\1734\\TEST.YANGJIG_sqlldr.ctl";
		File filename = new File(fi);
		InputStreamReader reader=null;
		try {
			reader = new InputStreamReader(  
			        new FileInputStream(filename));

			 BufferedReader br = new BufferedReader(reader); 
			 String line ="";
			 
			 List list = new ArrayList();
			 while ((line = br.readLine())!=null) {
				 logger.info(">>line=:"+line);
				 list.add(line);
	         }  
			 File writename = new File(getShellUrl() + tableTask.getTargetTableOwner()+"."+tableTask.getTableName() +"_sqlldr.ctl" );
			 //File writename = new File("D:\\1734\\TEST.YANGJIG_sqlldr.ctl");
			 BufferedWriter out = new BufferedWriter(new FileWriter(writename));
			 //特殊处理load脚本
			 for(int i=0;i<list.size();i++){
				 line = (String) list.get(i);
				 if(i==list.size()-3){
					 line = line.replace(",", "");
				 }
				 line = line.replace(tableTask.getTableName()+".spl_%b.txt", tableTask.getTableOwner()+"."+tableTask.getTableName()+".del");
				 line = line.replace("\"'#HRHR#'\" CHAR(12) NULLIF \"'#HRHR#'\"=BLANKS", "");	
				 line = line.replace("INSERT INTO","replace into");
				//处理blob clob
				 if(i<list.size()-3){
					 String nextLine = (String) list.get(i+1);
					 //blob clob 包涵TERMINATED BY EOF且LOBFILE跳过本行
					 if(nextLine.contains("TERMINATED BY EOF") && nextLine.contains("LOBFILE")){
						 continue;
					 }
				 }
				 if(line.contains("TERMINATED BY EOF") && line.contains("LOBFILE")){
					 String lineArr[] = line.split("\"");
					 if(i==list.size()-3){
						 line = "  \""+lineArr[1]+"\"" +" CHAR(327670)"; 
					 }else{
						 line = "  \""+lineArr[1]+"\"" +" CHAR(327670),"; 
					 }
				 }
				 
				 if(line.contains("replace into TABLE")){
					 String lineArr[] = line.split("\\.");
					 line = lineArr[0] +".\""+lineArr[1]+"\"";
				 }
				 out.write(line+"\n");				 
			 }
             out.close();	 
			 

		} catch (Exception e1) {
			// TODO Auto-generated catch block
			e1.printStackTrace();
		}		 
		logger.info("========loadShell file name=====" + fi);		
		if("Y".equalsIgnoreCase(isCreate)){//是否重新生成脚本		
			//StringBuffer loadShell = getLoadShell();
			//logger.info("========loadShell=====" + loadShell);
			//writeFile(loadShell, fi);
		}
	   	TaskMapper taskMapper = (TaskMapper) SpringUtil.getBean("taskMapper");
	   	Task task = taskMapper.selectByPrimaryKey(tableTask.getTaskId());
	   	SourceTargetDefMapper sourceTargetMapper = (SourceTargetDefMapper) SpringUtil.getBean("sourceTargetDefMapper");
	   	SourceTargetDef targetDef = sourceTargetMapper.selectByPrimaryKey(task.getTargetId());
	   	StringEncrypter encrDecr =null;
	   	String pwd =null;
	   	try{
	   		encrDecr = new StringEncrypter("DESede");
	   		pwd = encrDecr.decrypt(targetDef.getDatabasePassword());
	   	}catch(Exception e){
	   		logger.error("解密密码失败!");
	   	}
		String cmd ="sqlldr "+targetDef.getDatabaseUser()+"/"+pwd+"@"
				+targetDef.getIpAddress()+":"+targetDef.getPortNumber()+"/"+targetDef.getDatabaseName()+" control="+fi;
		//cmd += " direct=true parallel=true"; 
		cmd += " log="+getShellUrl()+tableTask.getTableName()+".log ";
		logger.info("oracle导入执行命令:"+cmd);
	    String [] str = new String[]{cmd};
	    if(exec(str)){
	    	return true;
	    }else{
	    	return false;
	    }	
		
	}

	private boolean merge() {
		StringBuffer mergeShell = getMergeShell();
		logger.info("========mergeShell=====" + mergeShell);
		String fi = getShellUrl() + tableTask.getTableName() +"_merge.sh" ;
		logger.info("========mergeShell file name=====" + fi);
		String isCreate = ParamUtil.paramMap.get("ORACLE_SHELL_ISCREATE");//是否重新执行脚本
		if("Y".equalsIgnoreCase(isCreate)){
			writeFile(mergeShell, fi);
		}
		String[] str=new String[]{"sh "+fi+" 1" };
	     
	   	logger.info( "执行合并命令:"+str[0]);
	     
	    if(exec(str)){
	    	return true;
	    }else{
	    	return false;
	    }	
		
	}

	private boolean mask() {
		
		logger.info("in mask==="+tableTask.getTableName());
		try {
			String fileUrl = getExportFileUrl();
			SourceTargetDef sourceTargetDef = DBUtils.getsourceTargeDefById(this.task.getSourceId());
			this.database = sourceTargetDef.getDatabaseName();
			fileUrl = fileUrl + "/"+this.database +"/" + tableTask.getTableOwner() +"/" +tableTask.getTableName() +"/";
			logger.info("fileUrl==="+fileUrl);
			File file=new File(fileUrl);
			
			List<String> fs = new ArrayList<String>();
			for(File f: file.listFiles()){
				if(f.isFile()&&f.getName().indexOf(".txt")>0)
					try {
						fs.add(f.getCanonicalPath()) ;
					} catch (IOException e) {
						// TODO Auto-generated catch block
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
			ExecutorService fixedThreadPool = Executors.newFixedThreadPool(10); 
			for(int i=0;i<fl.length;i++){
				
				OracleExpFileToFileThread thread = new OracleExpFileToFileThread(i,
						fileUrl,fl[i],this.cols,	this.task,
						rulesPath,interfaceUrl,table_id,tableTask,version,latch
				);
				
//				this.maskingPool.addExecuteTask(thread);
				fixedThreadPool.execute(thread);
				logger.info("文件:"+tableTask.getTableOwner()+"."+ tableTask.getTableName()+"脱敏线程"+i+"加入线程池..");
			}
			
			 fixedThreadPool.shutdown(); 
			 latch.await();
//			   while (true) {
//			          if (fixedThreadPool.isTerminated()) {  
//			             logger.info("文件:"+tableTask.getTableOwner()+"."+ tableTask.getTableName()+"线程池中所有线程全部结束！！！");
//			            break;  
//			          }  
//			          try {
//						Thread.sleep(2000);
//					} catch (InterruptedException e) {
//						e.printStackTrace();
//					}  
//			        }
		} catch (Exception e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
			return false;
		} 
	 	   
	
		return true;
		
	}

	private boolean split() {

		String shellUrl = getShellUrl();
		String fileUrl = getExportFileUrl();
		SourceTargetDef sourceTargetDef = DBUtils.getsourceTargeDefById(this.task.getSourceId());
		this.database = sourceTargetDef.getDatabaseName();
		fileUrl = fileUrl + "/"+this.database +"/" + tableTask.getTableOwner() +"/" +tableTask.getTableName() +"/";
		
		logger.info("==============shellUrl============"+shellUrl);
		logger.info("==============fileUrl============"+fileUrl);
		int splitFileNumber = 100000;
		String splitNum = ParamUtil.paramMap.get("EXP_FILE_SPLIT_NUM");
		if(null!=splitNum){
			splitFileNumber = Integer.parseInt(splitNum);
		}
		
		
		// 获取表名
		String tableName =  tableTask.getTableName() ;
	   	String[] str=new String[]{"sh "+shellUrl+"/split.sh " +
	     		(fileUrl + "/" + tableName+".txt")+
	     		" "+splitFileNumber+" "+tableName+".spl "+fileUrl};
	     
	     
	   	logger.info( "执行分割命令:"+str[0]);
	     
	   //	3拆分完成，4拆分失败
	    if(exec(str)){
	    	return true;
	    }else{
	    	return false;
	    }	
		
	}
	private StringBuffer getConfigShell(){
		
	   	SourceTargetDefMapper sourceTargetMapper = (SourceTargetDefMapper) SpringUtil.getBean("sourceTargetDefMapper");
	   	SourceTargetDef sourceTargetDef = sourceTargetMapper.selectByPrimaryKey(task.getSourceId());
	   	String pwd="";
		try {
			StringEncrypter encrDecr = new StringEncrypter("DESede");
			String srcPasswd = sourceTargetDef.getDatabasePassword();
			pwd = encrDecr.decrypt(srcPasswd);
		} catch (EncryptionException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}	 		
		String fi = getShellUrl() + tableTask.getTableName() +"_exp.sql" ;
		String fileUrl = getExportFileUrl();
		fileUrl = fileUrl + "/"+this.database +"/" + tableTask.getTableOwner() +"/" +tableTask.getTableName() +"/";		
		StringBuffer sb = new StringBuffer();
		String strLineSp="\n";
		sb.append("source  ~/.bash_profile").append(strLineSp);
		sb.append("cd "+fileUrl).append(strLineSp);
		sb.append("rm -rf *").append(strLineSp);	
		sb.append("export NLS_LANG=AMERICAN_AMERICA.ZHS16GBK").append(strLineSp);
		String cmd="sqlplus "+sourceTargetDef.getDatabaseUser()+"/"+pwd+"@"+sourceTargetDef.getIpAddress()+":"+sourceTargetDef.getPortNumber()+"/"+sourceTargetDef.getDatabaseName()+" @"+fi;			
		sb.append(cmd);
		return sb;
	}
	
	private boolean exportDB() {

		logger.info( "============in exportDB()============================");
		String isCreate = ParamUtil.paramMap.get("ORACLE_SHELL_ISCREATE");
		String fi = getShellUrl() + tableTask.getTableName() +"_exp.sh" ;
		logger.info( ">>>>expShell file name===" + fi);
		if("Y".equalsIgnoreCase(isCreate)){//是否重新生成脚本		
			StringBuffer expShell = getExpShell();
			logger.info( ">>>>expShell===" + expShell);
			writeFile(expShell, fi);
		}		
//		StringBuffer configShell = getConfigShell();
//		String config = getShellUrl() +tableTask.getTableName()+"_config.sh";
//		if(isCreate.equalsIgnoreCase("Y")){
//			writeFile(configShell, config);
//		}
		
		
	   	String fileUrl = getExportFileUrl();
	   	fileUrl = fileUrl + "/"+this.database +"/" + tableTask.getTableOwner() +"/" +tableTask.getTableName() +"/" ;
	   	logger.info( "导出文件位置:" + fileUrl);
	   	
		String[] cmd = { "/bin/sh", "-c","sh "+  fi};
		logger.info("执行导出命令:"+cmd[2]);
		TableTaskManager.updateTableTaskStatus(tableTask.getTableId(), 8);
		// 执行Shell命令
		try{
			Process process = Runtime.getRuntime().exec(cmd);
	        BufferedReader input = new BufferedReader(new InputStreamReader(process.getInputStream()));  
	        String line = ""; 
	        StringBuffer resultMessage = new StringBuffer();
	        while ((line = input.readLine()) != null) {  
	     	   resultMessage.append(line);
	        }  
	        logger.info("执行导出shell命令返回结果:"+resultMessage.toString());
	        logger.info("======文件====="+fileUrl+tableTask.getTableName()+".spl_1.txt");
	    	File file=new File(fileUrl+tableTask.getTableName()+".spl_1.txt");
	        if(file.exists()){
	        	return true;
	        }
	        return false;
		}catch(Exception e){
			e.printStackTrace();
			return false;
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
		String url = ParamUtil.paramMap.get("ORACLE_EXPDBFILE_PATH");
		if(url==null){
			url = "/usr/tmp/";
		}else if(!url.startsWith("/")){
			url = "/"+url;
		}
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

	private HashMap<String, StringBuffer> shellMap = new HashMap<String, StringBuffer>();
	
	
	
	private StringBuffer getExpShell() {
		String tableName = tableTask.getTableName() ;
		String tableOwner = tableTask.getTableOwner();
		String sourceId = this.task.getSourceId();
		SourceTargetDef sourceTargetDef = DBUtils.getsourceTargeDefById(sourceId);
		String userName = sourceTargetDef.getDatabaseUser();
		String password = "";
		try{
			StringEncrypter stringEncrypter = new StringEncrypter("DESede");
			password = stringEncrypter.decrypt(sourceTargetDef.getDatabasePassword());
		}catch(Exception e){
			e.printStackTrace();
		}
		String ip = sourceTargetDef.getIpAddress();
		Integer port = sourceTargetDef.getPortNumber();
		this.database = sourceTargetDef.getDatabaseName();
		
		String fileUrl = getExportFileUrl();
		fileUrl = fileUrl + "/"+this.database +"/" + tableTask.getTableOwner() +"/" +tableTask.getTableName() +"/";
		File dirFile=new File(fileUrl);
		if(!dirFile.isDirectory()){
			dirFile.mkdirs();
		}
		
		StringBuffer columns=new StringBuffer();
		TableColumnsTaskMapper tableColumnsTaskMapper = (TableColumnsTaskMapper) SpringUtil.getBean("tableColumnsTaskMapper");
		List<TableColumnsTask> list= tableColumnsTaskMapper.getTableColumnsTaskListByTableId(tableTask.getTableId());
		String fileSeparator = FileUtils.getFileSeparator("0x03");
		for(int i=0;i<list.size();i++){
			String columnName = list.get(i).getColumnName();
			String dataType =  list.get(i).getDataType();
			if(dataType.equalsIgnoreCase("date") || dataType.equalsIgnoreCase("datetime") || dataType.equalsIgnoreCase("timestamp")|| dataType.startsWith("TIMESTAMP")){
				//columns.append("case when "+ columnName +" is null then 'NULL' else to_char("+columnName+",'yyyy-mm-dd hh24:mi:ss') end ,");
				columns.append(columnName+", ");
				continue;
			}
			if(dataType.equalsIgnoreCase("NUMBER")||dataType.equalsIgnoreCase("float")||dataType.equalsIgnoreCase("double")){
				columns.append(" to_char("+columnName+"), ");
				continue;
			}
			columns.append(columnName+", ");
			
		}
		String shellUrl = getShellUrl();
		String strLineSp = " \n";
		StringBuffer sb = new StringBuffer("");
		sb.append("cd "+fileUrl).append(strLineSp);
		sb.append("rm -rf "+fileUrl+"*").append(strLineSp);		
		sb.append("cd "+shellUrl).append(strLineSp);
		sb.append("./sqluldr2_linux64_10204.bin ");
		sb.append(userName+"/"+password+"@"+ip+":"+port+"/"+database);
		sb.append(" query=");
		sb.append("\" select ").append("h.*,").append("'#HRhr#' from "+ tableOwner +"."+tableName+" h \"");
		sb.append(" head=no field=0x03 quote=0x22 rows=500000 ");
		sb.append(" file="+fileUrl+tableName+".spl_%b.txt");
		sb.append(" batch=yes safe=yes table="+tableTask.getTargetTableOwner()+"."+tableName+" \n charset="+sourceTargetDef.getFileCharset());
		return sb;
	}
	
	private StringBuffer getLoadShell() {
		String tableName = tableTask.getTableName() ;

		
		String fileUrl = getExportFileUrl();
		fileUrl = fileUrl + "/"+this.database +"/" + tableTask.getTableOwner() +"/" +tableTask.getTableName() +"/";


		StringBuffer columns=new StringBuffer("(");
		TableColumnsTaskMapper tableColumnsTaskMapper = (TableColumnsTaskMapper) SpringUtil.getBean("tableColumnsTaskMapper");
		List<TableColumnsTask> list= tableColumnsTaskMapper.getTableColumnsTaskListByTableId(tableTask.getTableId());
		for(int i=0;i<list.size();i++){
			String columnName = list.get(i).getColumnName();
			String dataType =  list.get(i).getDataType();
			Integer length =  list.get(i).getDataLength();
			
			if(i==list.size()-1){
				if(dataType.equalsIgnoreCase("date") || dataType.equalsIgnoreCase("datetime")
						|| dataType.equalsIgnoreCase("timestamp") || dataType.startsWith("TIMESTAMP")){
					//loadshell时间类型处理
					columns.append(columnName +" DATE \"YYYY-MM-DD HH24:MI:SS\" NULLIF("+columnName+"='NULL')) ");
					break;
				}
				if(dataType.equalsIgnoreCase("blob")||dataType.equalsIgnoreCase("clob")
						||dataType.equalsIgnoreCase("long")||dataType.equalsIgnoreCase("NCLOB")){
					//loadshell blob类型处理
					columns.append(" \""+columnName +"\" char(1000000))");
					break;
				}				
				if(dataType.equalsIgnoreCase("varchar2") || dataType.equalsIgnoreCase("varchar") 
						||dataType.equalsIgnoreCase("char")){
					//char类型处理
					columnName = "\"" +columnName+"\"" +" char("+length+")";
					columns.append(""+columnName+")");
					break;
				}
//				if(dataType.equalsIgnoreCase("nchar") ||dataType.equalsIgnoreCase("nvarchar2")){
//					columns.append(" "+columnName+ " \"trim(:"+columnName+")\")");
//					break;
//				}
				if(dataType.equalsIgnoreCase("rowid")){
					//rowid类型处理
					columns.append("\""+columnName+"\" FILLER)");
					break;
				}
				columns.append("\""+columnName+"\")");
			}else{
			
				if(dataType.equalsIgnoreCase("varchar2") || dataType.equalsIgnoreCase("varchar") 
						 ||dataType.equalsIgnoreCase("char")){
					//char类型处理
					columnName = "\"" +columnName+"\"" +" char("+length+")";
					columns.append(columnName+",");			
				}else{
					if(dataType.equalsIgnoreCase("date") || dataType.equalsIgnoreCase("datetime")
							|| dataType.equalsIgnoreCase("timestamp") || dataType.startsWith("TIMESTAMP")){
						//时间类型处理
						columns.append(columnName +" DATE \"YYYY-MM-DD HH24:MI:SS\" NULLIF("+columnName+"='NULL'), ");
						continue;
					}
					if(dataType.equalsIgnoreCase("blob")||dataType.equalsIgnoreCase("clob")
							||dataType.equalsIgnoreCase("long")||dataType.equalsIgnoreCase("NCLOB")){
						//blob类型处理
						columns.append(" \""+columnName +"\" char(1000000), ");
						continue;
					}	
//					if(dataType.equalsIgnoreCase("nchar") ||dataType.equalsIgnoreCase("nvarchar2")){
//						//char类型处理
//						columns.append(" "+columnName+ " \"trim(:"+columnName+")\",");
//						continue;
//					}	
					if(dataType.equalsIgnoreCase("rowid")){
						//rowid处理
						columns.append("\""+columnName+"\" FILLER,");
						continue;
					}
					columns.append("\""+columnName+"\",");
				}
			}
			
		}		
		String strLineSp = " \n";
		String fileSeparator = FileUtils.getFileSeparator("0x03");
		
		StringBuffer loadSb = new StringBuffer();
		loadSb.append("load data").append(strLineSp);
		loadSb.append("infile '"+ fileUrl+tableTask.getTableOwner()+"."+tableName+".del").append("'"+strLineSp);
		loadSb.append("replace into table "+ tableTask.getTargetTableOwner()+"."+tableName).append(strLineSp);
		loadSb.append("fields terminated by '"+fileSeparator).append("'"+strLineSp);
		loadSb.append("trailing nullcols").append(strLineSp);
		loadSb.append(columns).append(strLineSp);
		return loadSb;
	}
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
	   public static boolean exec1(String args[]) {  

		   	   System.out.println("in exec1()");
		       Process process = null;  
		       List<String> processList = new ArrayList<String>(); 
		       //String execString = "source /home/Oracleinst1/sqllib/Oracleprofile";
		         
		    	   //Runtime.getRuntime().exec(execString);
		       try{
		    	   for(int i=0;i<args.length;i++){
				           process = Runtime.getRuntime().exec(args[i]);  
				           BufferedReader input = new BufferedReader(new InputStreamReader(process.getInputStream()));  
				           String line = "";  
				           while ((line = input.readLine()) != null) {  
				               processList.add(line);  
				           }  
				           input.close(); 
		    	   } 
		       }catch(Exception e){
		    	   e.printStackTrace();
		    	   return false;
		       }
		    	   
		       for (String line : processList) {  
		           System.out.println(line);  
		       }  
		       System.out.println("exec() end...");
			return true;
		   
	   } 	
	 /**
	    * 执行分割任务
	    * @param args
	    */
	   public static boolean exec(String args[]) {  

		   System.out.println("in exec()");
			String execStr = "";
			if(args.length>=1){
				execStr = args[0];
			}else{
				System.out.println("参数为空!!!!");
				return false;
			}
		       Process process = null;  
		       List<String> processList = new ArrayList<String>(); 
		       //String execString = "source /home/Oracleinst1/sqllib/Oracleprofile";
		       try {  
		    	   //Runtime.getRuntime().exec(execString);
		    	   System.out.println("==================="+execStr);
		           process = Runtime.getRuntime().exec(execStr);  
		           BufferedReader input = new BufferedReader(new InputStreamReader(process.getInputStream()));  
		           String line = "";  
		           while ((line = input.readLine()) != null) { 
		               processList.add(line);  
		           }  
		           input.close();  
		       } catch (IOException e) {  
		           e.printStackTrace();  
		           return false;
		       }  
		 
		       for (String line : processList) {  
		           System.out.println(line);  
		       }  
		       System.out.println("exec() end...");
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
		Statement st=null;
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
	
	private String getCols(String[] col){
		StringBuffer colBuf = new StringBuffer();
		if(null != col && col.length>=1){
			
			for(String col1:col){
				colBuf.append(col1).append(",");
			}
		}else{
			return null;
		}
		
		return colBuf.toString();
	}
	
	
	private void execShell(final String shell) {
		Thread thread = new Thread(new Runnable() {
			@Override
			public void run() {
				try {
					Long start = System.currentTimeMillis();
					
					String[] shells = { "/bin/sh", "-c", shell };
					Process process = Runtime.getRuntime().exec(shells);
					StreamGobbler1 errorGobbler = new StreamGobbler1(tableTask, null, process.getErrorStream(),
							LogType1.ERROR);
					StreamGobbler1 outputGobbler = new StreamGobbler1(tableTask, fileQueue, process.getInputStream(),
							LogType1.OUTPUT);
					errorGobbler.start();
					outputGobbler.start();
					shellResult = process.waitFor();
					logger.info("Oracle 执行完成结果: " + shellResult + ",耗时：" + (System.currentTimeMillis() - start) / 1000.0
							+ " 秒。");
					
					/*if(1!=shellResult){
						TableTask table = new TableTask();
						table.setTableId(tableTask.getTableId());
						table.setEndDate(new Date());  
						table.setStatus(5);
						table.setRetmessage(StringUtils.getRetMessage("文件导出失败！", 300));	
						TableTaskManager.updateTableTask(table);
					}*/
					
					
				} catch (Exception e) {
					e.printStackTrace();
					logger.error("执行export命令 "+e);
						/*TableTask table = new TableTask();
						table.setTableId(tableTask.getTableId());
						table.setEndDate(new Date());  
						table.setStatus(5);
						table.setRetmessage(StringUtils.getRetMessage("执行export命令 "+e, 300));	
						TableTaskManager.updateTableTask(table);*/
				}
			}
		});
		thread.start();
	}
	
	
	private void execLoadShell(final String shell) {
		Thread thread = new Thread(new Runnable() {
			@Override
			public void run() {
				try {
					Long start = System.currentTimeMillis();
					
					String exportToolPath = ParamUtil.getParamValue("ORACLE_EXPORTTOOL_PATH");
					
					String importShell = exportToolPath.replace("/bin/sqluldr2", "/bin/sqlldr");
					
					StringBuffer importBuffer = new StringBuffer("");
					importBuffer.append(importShell);
					
					///usr/lib/oracle/11.1/client64/bin/sqluldr2
					logger.info("执行导入shell==："+shell);
					String[] shells = { "/bin/sh", "-c", shell };
					
					
					///usr/lib/oracle/11.1/client64/bin/sqlldr  userid=yuw_test33/yuw_test33@172.16.1.201:1521/orcl    control='/home/jiaxing/oracle_ctl_yw/data.ctl'  log='/home/jiaxing/oracle_ctl_yw/log.log' skip=1  rows=5000   bindsize=5242880 readsize=10485760 
					Process process = Runtime.getRuntime().exec(shells);
					
					
					//StreamGobbler errorGobbler = new StreamGobbler(tableTask, null, process.getErrorStream(),LogType.ERROR);
					//StreamGobbler outputGobbler = new StreamGobbler(tableTask, fileQueue, process.getInputStream(),LogType.OUTPUT);
				//	errorGobbler.start();
				//	outputGobbler.start();
					shellResult = process.waitFor();
					logger.info("Oracle 执行完成结果: " + shellResult + ",耗时：" + (System.currentTimeMillis() - start) / 1000.0
							+ " 秒。");

				} catch (Exception e) {
				}
			}
		});
		thread.start();
	}
	
}








/**
 * shell 日志输出
 * @author wangmin	
 *
 */
class StreamGobbler1 extends Thread {
	Logger logger = Logger.getLogger(StreamGobbler1.class);
	InputStream is;
	LogType1 logType;
	TableTask tableTask = null;
	Queue<String> fileList=null;

	StreamGobbler1(TableTask tableTask, Queue<String> fileList,InputStream is, LogType1 logType) {
		this.tableTask = tableTask;
		this.fileList=fileList;
		this.is = is;
		this.logType = logType;
	}

	public void run() {
		try {
			InputStreamReader isr = new InputStreamReader(is);
			BufferedReader br = new BufferedReader(isr);
			String line = null;
			boolean statusTag = false;//成功标识
			while ((line = br.readLine()) != null) {
				logger.info(tableTask.getTableName() + "->输出日志类型：[" + logType + "]>" + line);
				if(logType.equals(LogType1.OUTPUT)
						&&line.contains("output file")
						&&line.contains("closed at")) {
					String path= line.substring(line.indexOf("output file")+"output file ".length(),line.indexOf("closed at")).trim();
					logger.info( "生成文件->" + path);
					statusTag=true;
					fileList.add(path);
				}else if(line.contains("rows exported at")){
					continue;
				}else{
					statusTag=false;
					logger.error("导出文件异常："+line);
						TableTask table = new TableTask();
						logger.info("this.tableTask.getTableId()==:"+this.tableTask.getTableId());
						table.setTableId(this.tableTask.getTableId());
						table.setEndDate(new Date());  
						table.setStatus(5);
						table.setRetmessage(StringUtils.getRetMessage("导出文件异常："+line, 300));	
						TableTaskManager.updateTableTask(table);
				}
			}
			
			if(statusTag){
				TableTaskManager.updateTableTaskStatus(this.tableTask.getTableId(), TaskStatusContants.TABLE_TASK_STATUS_EXPORT_SUCCEED);
			}
		} catch (IOException ioe) {
			ioe.printStackTrace();
		}
	}
}

//枚举类型，使用关键字enum
enum LogType1 {
	ERROR,OUTPUT
}




