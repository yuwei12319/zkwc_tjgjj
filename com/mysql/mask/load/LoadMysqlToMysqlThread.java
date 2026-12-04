package com.mysql.mask.load;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.Reader;
import java.math.BigDecimal;
import java.sql.Blob;
import java.sql.Clob;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Date;
import java.util.concurrent.CountDownLatch;
import org.apache.log4j.Logger;
import beans.JavaClassReaderInterface;
import com.core.mask.DbToDbThread;
import com.core.mask.TableTaskManager;
import com.core.pool.ThreadPool;
import com.core.scan.MaskingInfo;
import com.core.utils.ConnectionBroker;
import com.core.utils.ContantsUtils;
import com.core.utils.DBUtils;
import com.core.utils.FileUtils;
import com.core.utils.Helper;
import com.core.utils.RetMsg;
import com.core.utils.ShellUtils;
import com.core.vo.DBRetMessage;
import com.zhhr.dao.TableColumnsTaskMapper;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.TableColumnsTask;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.SpringUtil;
import com.zhhr.util.TaskStatusContants;

public class LoadMysqlToMysqlThread  extends DbToDbThread implements Runnable {

	Logger logger = Logger.getLogger(LoadMysqlToMysqlThread.class);
	ThreadPool pool=null;
	String sourceId;
	String sourceOwner;
	//String sourceTable;
	String targetId;
	String targetOwner;
	String targetTable;
	String thread_sql;
	Task task;
	TableTask tableTask;
	String tablePaging_id = null;
	boolean isTaskRun = false; //任务线程池
	String realPath = null;
	private String tableName;//原表名
	private long threadNumber;
	
	private String fileCharset;
	
	SourceTargetDef sourceDef = null;
	SourceTargetDef targetDef = null;
	 
	int logFlag=0;
	public LoadMysqlToMysqlThread(int i,ThreadPool pool,Task task,TableTask tableTask, String sourceId,
			String sourceOwner, String sourceTable, String targetId,
			String targetOwner, String targetTable, String thread_sql,String tablePaging_id,boolean isTaskRun,
			String realPath,String fileCharset,SourceTargetDef sourceDef,SourceTargetDef targetDef) {
		this.threadNumber = i;
		this.pool= pool;
		this.task = task;
		this.tableTask = tableTask;
		this.sourceId = sourceId;
		this.sourceOwner = sourceOwner;
		this.tableName = sourceTable;
		this.targetId = targetId;
		this.targetOwner = targetOwner;
		this.targetTable = targetTable;
		this.thread_sql = thread_sql;
		this.tablePaging_id = tablePaging_id;
		this.isTaskRun = isTaskRun;
		this.realPath = realPath;
		this.fileCharset = fileCharset;
		
		this.sourceDef = sourceDef;
		this.targetDef = targetDef;
		
		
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

	@SuppressWarnings({"unchecked","unused"})
	public void run() {
		
		
		String mkLogPath="";//生成日志路径
		
		//zxs add 2017-2-3
		logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程启动!");
		super.updateTableTaskStatus(this.tableTask.getTableId(), 8, 3);
		int count = 1;
		int colDataType = 0;
		int noOfColumns=0;
		ResultSetMetaData rsmd = null;
		String columnName = null;
		String strHANDLE_DIRTY_DATA = this.tableTask.getSkipDirtyData();
		String strValue = null;
		boolean b_mask_not_null = true;//脱敏的字段不能为空！
		String srcStrValue = " ";
		long sourceCount = 0L;
		
		Blob blob = null;
		Clob clob = null;
		BigDecimal lValue = null;
		InputStream inputStrm = null;
		InputStream isReader = null;
		Reader reader = null;
		//zxs add end 2017-2-3
		
		long  targetCount = 0L;
		
	   boolean no_skip_dirty_data = true; //不过过脏数据
	   boolean skip_dirty_data = false; //跳过脏数据

        //1.获取连接,定义变量,提取本次执行的前提条件
		Connection sourceConn = getDbConnection(this.sourceId);
		Connection targetConn = getDbConnection(this.targetId);
		Statement source_st = null;
		PreparedStatement target_pst = null;
		ResultSet source_rs = null;
		
		String interfaceUrl = this.realPath+"/WEB-INF/classes/beans/";//set算法接口的路径
		String LOG_FILE_PATH =  ParamUtil.getParamValue("LOG_FILE_PATH");
		
		
		String mkFilePath = System.getProperty("user.dir");;//文件路径
		 
		 String MYSQL_EXPDBFILE_PATH =  ParamUtil.getParamValue("MYSQL_EXPDBFILE_PATH");
			
		// FileUtils.mkDir(mkFilePath+"/HLOAD_LOG/");
		 
		// mkLogPath=mkFilePath+"/HLOAD_LOG/"+"HLOAD_"+this.tableTask.getTableOwner()+"_"+this.tableTask.getTableName()+".log";
		
		
		//2.正在执行中的线程设置表状态(不包含等待队列中的)
		//TableTaskManager.updateTableTaskStatus(this.tableTask.getTableId(), 3);//3执行中
		
		//3.脱敏执行
		TableColumnsTaskMapper tctm = (TableColumnsTaskMapper) SpringUtil.getBean("tableColumnsTaskMapper");

		
		//获取所有的脱敏列
		MaskingInfo maskingInfo = null;
		Helper helper = new Helper();
		
		int status=0;
		String retMessage="";
		long sucImpTotal = 0L;
		long sucExpTotal = 0L;
		try {
			maskingInfo = helper.getRuleAssigns(LOG_FILE_PATH,interfaceUrl,tableTask.getTableId());
		} catch (IOException e) {
			e.printStackTrace();
			RetMsg retMsg = new RetMsg();
			retMsg.setRetCode("9972");
			retMsg.setRetMessage("获取算法信息异常:"+e.getMessage());
			//super.updateTablePagingStatus(tablePaging_id, 3);
			
			status=TaskStatusContants.TABLE_TASK_STATUS_FAILURE;
			retMessage="获取算法信息异常:"+e.getMessage();
			
			TableTask tableTask = new TableTask();
			
			tableTask.setTableId(this.tableTask.getTableId());
			tableTask.setRetmessage(retMessage);
			tableTask.setStatus(status);
			tableTask.setEndDate(new Date());
			TableTaskManager.updateTableTask(tableTask);
			Helper.insertTableErrorInf(task, tableTask, "", "", this.thread_sql, 0, "获取算法信息异常:"+e.getMessage());
			return;
		}
		List colNames = (List)maskingInfo.getMaskCols();
		//获取所有的算法
		JavaClassReaderInterface[] clReader= (JavaClassReaderInterface[])maskingInfo.getClReaders();
		
		List<TableColumnsTask> colslist = tctm.getTableColumnsTaskListByTableId(tableTask.getTableId());
		DBRetMessage impDBRetMessage = new DBRetMessage();
		DBRetMessage expDBRetMessage = new DBRetMessage();
		try {
			long data_length = 1L; 
		
			if (pool.IS_POOL_STOP) {
				logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程停止!!");
				return;
			}
			
			Long startTime = System.currentTimeMillis();
			
			if(null!=this.fileCharset && this.fileCharset.equals("database")){
				this.fileCharset="GBK";
			}
			
			//库到文件
			logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"开始file导出....");
			
			StringBuffer command = new StringBuffer();
			
			String splitTag = new String(new char[] {0x03});
			
			//splitTag=",";
			
			//MYSQL_PATH
			
			command.append("cd "+ParamUtil.getParamValue("MYSQL_PATH")+" \n");
			command.append("mysql -A "+this.tableTask.getTableOwner()+" -h ");
			command.append(this.sourceDef.getIpAddress());
			command.append(" -u "+this.sourceDef.getDatabaseUser());
			command.append(" --port="+this.sourceDef.getPortNumber());
			command.append(" -p"+this.sourceDef.getDatabasePassword()+" -ss -e ");
			command.append("\"set names utf8;SELECT *,'#HRhr#' from "+this.tableTask.getTableName()+" \"");
			command.append("| sed 's/\\t/"+splitTag+"/g' > "+MYSQL_EXPDBFILE_PATH+"/"+tableTask.getTableOwner() +"/" +tableTask.getTableName() +"/"+this.tableTask.getTableName()+".csv");
			
			logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"开始file导出...."+command);
			
			logger.info("创建目录"+"/"+MYSQL_EXPDBFILE_PATH+"/"+tableTask.getTableOwner() +"/" +tableTask.getTableName() +"/");
			FileUtils.mkDirDel("/"+MYSQL_EXPDBFILE_PATH+"/"+tableTask.getTableOwner() +"/" +tableTask.getTableName() +"/");
			
			
			boolean mkExport = FileUtils.mkShFile(command.toString(), mkFilePath+"/", this.tableTask.getTableOwner() + "_" + this.tableTask.getTableName() + ".sh");
			String sh = "sh " + mkFilePath + "/" + this.tableTask.getTableOwner() + "_" + this.tableTask.getTableName()	+ ".sh";

			logger.info("文件file导出"+mkExport+"LOAD  命令=:" + sh + "::开始!");

			String[] str2 = new String[] { sh };

			ShellUtils.exec(str2);
			
		//	ShellUtils.callShell(command.toString());
			command.setLength(0);
			
			
		//	expDBRetMessage = HloadUtils.dbToFile( sourceConn, tableTask, mkFilePath, mkLogPath,this.fileCharset);
			
		//	long getProcessedTotal = expDBRetMessage.getProcessedTotal();
		//	logger.info(">>getProcessedTotal==:"+getProcessedTotal);
			
	//		this.tableTask.setSourceCount(getProcessedTotal);
			
	//		TableTaskManager.updateTableTask(this.tableTask);
			
			Long endTime = System.currentTimeMillis();
			
			logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"导出文件用时:"+((endTime-startTime)/1000)+"秒");
			
			if (pool.IS_POOL_STOP) {
				logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"导出文件结束,线程停止!!");
				return;
			}
			
			
			
			//_______________________切割文件______脱敏文件_____合并文件_______Start__________
			
			logger.info("文件切割开始--------MYSQL_EXPDBFILE_PATH------"+MYSQL_EXPDBFILE_PATH);
			
			 split( MYSQL_EXPDBFILE_PATH);
			 logger.info("文件切割结束--------------");
			 logger.info("文件脱敏开始--------------");
			 mask( MYSQL_EXPDBFILE_PATH,colslist);
			 logger.info("文件脱敏结束--------------");
			 logger.info("文件合并开始--------------");
			 merge(MYSQL_EXPDBFILE_PATH) ;
			 logger.info("文件合并结束--------------");
			 
			 
			 /**
			 
			
			logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"开始file脱敏....");
			// 文件到文件脱敏
			HloadUtils.loadFileToFile( tableTask,  colslist, LOG_FILE_PATH, interfaceUrl, MYSQL_EXPDBFILE_PATH+"/", mkLogPath,this.fileCharset,null,null,splitTag);
			
			logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"file脱敏用时:"+((endTime1-endTime)/1000)+"秒");
			//删除源csv文件
			FileUtils.deleteFile(MYSQL_EXPDBFILE_PATH+"/"+tableName+".csv");
			if (pool.IS_POOL_STOP) {
				logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"脱敏结束,线程停止!!");
				return;
			}
			**/
			logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"开始file入库....");
			Long endTime1 = System.currentTimeMillis();
			//_______________________切割文件______脱敏文件_____合并文件________End__________
			
			
			command.append("cd "+ParamUtil.getParamValue("MYSQL_PATH")+" \n");
			command.append("mysql -h ");
			command.append(this.targetDef.getIpAddress());
			command.append(" --local-infile -u "+this.targetDef.getDatabaseUser());
			command.append(" --port="+this.targetDef.getPortNumber());
			command.append(" -p"+this.targetDef.getDatabasePassword());
			command.append(" "+this.tableTask.getTargetTableOwner()+" -e ");
			command.append("\"LOAD DATA LOCAL INFILE '"+MYSQL_EXPDBFILE_PATH+"/" + tableTask.getTableOwner() +"/" +tableTask.getTableName() +"/"+this.tableTask.getTableName()+"-_-out.csv' INTO TABLE ");
			command.append(this.tableTask.getTargetTableOwner()+"."+this.tableTask.getTargetTableName()+" FIELDS TERMINATED BY '"+splitTag+"' LINES TERMINATED BY '\\n'\"");
			logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"开始file导入...."+command);
		
			boolean mkShFile = FileUtils.mkShFile(command.toString(), mkFilePath+"/", this.tableTask.getTableOwner() + "_" + this.tableTask.getTableName() + "_out.sh");
			String sh1 = "sh " + mkFilePath + "/" + this.tableTask.getTableOwner() + "_" + this.tableTask.getTableName()	+ "_out.sh";

			logger.info("文件"+mkShFile+"LOAD  命令=:" + sh1 + "::file导入开始!");

			String[] str3 = new String[] { sh1 };

			ShellUtils.exec(str3);
			
			Long endTime2 = System.currentTimeMillis();
			
			logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"file入库用时:"+((endTime2-endTime1)/1000)+"秒");
			
			
			

			try {
				//load完数据在count可能有延迟,线程停顿10秒
				Thread.sleep(10000);
			} catch (InterruptedException e) {
				e.printStackTrace();
			}
			String countSQL = "select count(1) from `"+this.tableTask.getTargetTableOwner()+"`.`"+this.tableTask.getTargetTableName()+"`";
			
			targetCount = DBUtils.queryCount(countSQL, targetConn);
			
			logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程targetCount==:"+targetCount+"|||countSQL==:"+countSQL);
			
			
			if(targetCount< this.tableTask.getSourceCount()){
				status = TaskStatusContants.TABLE_TASK_STATUS_FAILURE;
				retMessage="失败!";
			}else{
				status=TaskStatusContants.TABLE_TASK_STATUS_SUCCEED;
				retMessage="成功!";	
			}
			
		} catch (Exception e) {
			Helper.insertTableErrorInf(task, tableTask, "", "", this.thread_sql, 0, "脱敏异常:"+e.getMessage());
			status=TaskStatusContants.TABLE_TASK_STATUS_FAILURE;
			retMessage="脱敏异常:"+e.getMessage();
			
			e.printStackTrace();
		} finally {
		//	super.superupdateTableTaskCount(this.tableTask.getTableId(),sourceCount);
            //线程结束后处理
		//	boolean onThreadFinished = super.onThreadFinished(tableTask,task,targetConn,sourceConn);
		//	logger.debug(onThreadFinished);
			
			
			
			
			//删除源csv文件
			try {
				
				
				
				 String RM_EXP_LOAD_FILE =  ParamUtil.getParamValue("RM_EXP_LOAD_FILE");
				
				 RM_EXP_LOAD_FILE = null == RM_EXP_LOAD_FILE?"Y":RM_EXP_LOAD_FILE;
				 
				 if(RM_EXP_LOAD_FILE.equals("Y")){
					 
					//删除目标csv文件
						FileUtils.deleteFile(MYSQL_EXPDBFILE_PATH+"/" + tableTask.getTableOwner() +"/" +tableTask.getTableName() +"/"+tableName+"-_-out.csv");
						
					 FileUtils.deleteFile(MYSQL_EXPDBFILE_PATH+"/" + tableTask.getTableOwner() +"/" +tableTask.getTableName() +"/"+tableName+".csv");
						//删除源xml文件
					//	FileUtils.deleteFile(mkFilePath+"/"+tableName+".xml");
					
						
						//删除脚本
						FileUtils.deleteFile(mkFilePath + "/" + this.tableTask.getTableOwner() + "_" + this.tableTask.getTableName()	+ ".sh");
						FileUtils.deleteFile(mkFilePath + "/" + this.tableTask.getTableOwner() + "_" + this.tableTask.getTableName()	+ "_out.sh");
							 
				 }else{
					 logger.info("源文件："+MYSQL_EXPDBFILE_PATH+"/" + tableTask.getTableOwner() +"/" +tableTask.getTableName() +"/"+tableName+".csv");
					 logger.info("目标文件："+MYSQL_EXPDBFILE_PATH+"/" + tableTask.getTableOwner() +"/" +tableTask.getTableName() +"/"+tableName+"-_-out.csv");
					 logger.info("源脚本文件："+mkFilePath + "/" + this.tableTask.getTableOwner() + "_" + this.tableTask.getTableName()	+ ".sh");
					 logger.info("目标脚本文件："+mkFilePath + "/" + this.tableTask.getTableOwner() + "_" + this.tableTask.getTableName()	+ "_out.sh");
				 }
				
				
				
				//删除目标xml文件
			//	FileUtils.deleteFile(mkFilePath+"/"+tableName+"-_-out.xml");
			} catch (Exception e1) {
				logger.error("删掉文件异常::::"+e1);
				// TODO Auto-generated catch block
				Helper.insertTableErrorInf(task, tableTask, "", "", this.thread_sql, 0, "删除文件异常:"+e1.getMessage());
				e1.printStackTrace();
			}
			
			//6.释放资源
			try {
				if (null != sourceConn && !sourceConn.isClosed()) {
					sourceConn.close();
					sourceConn = null;
				}
				if (null != targetConn && !targetConn.isClosed()) {
					targetConn.close();
					targetConn = null;
				}
				if (null != source_rs) {
					source_rs.close();
					source_rs = null;
				}
				if(null != source_st){
					source_st.close();
					source_st = null;
				}
				if(null != target_pst){
					target_pst.close();
					target_pst = null;
				}
			} catch (SQLException e) {
				e.printStackTrace();
			}
		}
		
		
		TableTask tableTask = new TableTask();
		
		tableTask.setTableId(this.tableTask.getTableId());
		tableTask.setRetmessage(retMessage);
		tableTask.setStatus(status);
		tableTask.setEndDate(new Date());
		tableTask.setTargetCount(targetCount);
		
		TableTaskManager.updateTableTask(tableTask);
		
		logger.info(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"线程"+this.threadNumber+"结束!");
	}
	
	
	private boolean split(String MYSQL_EXPDBFILE_PATH) {

		String shellUrl = getShellUrl();
		String fileUrl = MYSQL_EXPDBFILE_PATH;
		fileUrl = fileUrl +  tableTask.getTableOwner() +"/" +tableTask.getTableName() +"/";
		
		int splitFileNumber = 100000;
		String splitNum = ParamUtil.paramMap.get("EXP_FILE_SPLIT_NUM");
		if(null!=splitNum){
			splitFileNumber = Integer.parseInt(splitNum);
		}
		
		
		// 获取表名
		String tableName =  tableTask.getTableName() ;
	   	String[] str=new String[]{"sh "+shellUrl+"/split.sh " +
	     		(fileUrl + "/" + tableName+".csv")+
	     		" "+splitFileNumber+" "+tableName+".spl "+fileUrl};
	     
	     
	   	logger.info( "执行分割命令:"+str[0]);
	     
	   //	3拆分完成，4拆分失败
	    if(exec(str)){
	    	return true;
	    }else{
	    	return false;
	    }	
		
	}
	
	
private boolean mask(String MYSQL_EXPDBFILE_PATH,List colslist) {
		
		logger.info("in mask==="+tableTask.getTableName());
		ThreadPool maskingTaskPool=null;
		try {
			String fileUrl = MYSQL_EXPDBFILE_PATH;
			SourceTargetDef sourceTargetDef = DBUtils.getsourceTargeDefById(this.task.getSourceId());
			fileUrl = fileUrl + "/" + tableTask.getTableOwner() +"/" +tableTask.getTableName() +"/";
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
			}
			String table_id = this.tableTask.getTableId();
			String rulesPath =  ParamUtil.paramMap.get("LOG_FILE_PATH");;// 算法目录
			String interfaceUrl = this.realPath+"/WEB-INF/classes/beans/";//算法接口路径
			
			CountDownLatch latch = new CountDownLatch(fl.length);
	
			 maskingTaskPool =new ThreadPool(10);// 本地脱敏需要的复制线程池
			
			for(int i=0;i<fl.length;i++){
				
				logger.info(">>>>>>>fl["+i+"]===:"+fl[i]);
				MysqlExpFileToFileThread thread = new MysqlExpFileToFileThread(i,
						fileUrl,fl[i],colslist,	this.task,
						rulesPath,interfaceUrl,table_id,tableTask,null,latch,
						null);
				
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
	 	   
		logger.info(tableTask.getTableOwner()+"."+ tableTask.getTableName()+" 脱敏线程池结束！");
		return true;
		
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
		       try {  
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
		 
		      /* for (String line : processList) {  
		           System.out.println(line);  
		       }  */
		       System.out.println("exec() end...");
		       return true;
		   
	   }  
	   
		private boolean merge(String MYSQL_EXPDBFILE_PATH) {
			StringBuffer mergeShell = getMergeShell(MYSQL_EXPDBFILE_PATH);
			logger.info("========mergeShell=====" + mergeShell);
			String fi = getShellUrl() + tableTask.getTableName() +"_merge.sh" ;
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
		
		
		private StringBuffer getMergeShell(String MYSQL_EXPDBFILE_PATH) {
			
			SourceTargetDef sourceTargetDef = DBUtils.getsourceTargeDefById(this.task.getSourceId());
			String fileUrl = MYSQL_EXPDBFILE_PATH;
			fileUrl = fileUrl  +"/" + tableTask.getTableOwner() +"/" +tableTask.getTableName() +"/";
			String strLineSp = " \n";
					
			StringBuffer mergeSb = new StringBuffer();
			mergeSb.append("#!/bin/sh").append(strLineSp);
			mergeSb.append(". ~/.bash_profile").append(strLineSp);
			mergeSb.append("cd "+fileUrl).append(strLineSp);
			mergeSb.append("cat *.enc >> "+tableName+"-_-out.csv").append(strLineSp);
			mergeSb.append("rm -rf *.enc ").append(strLineSp);
			
			return mergeSb;
		}
		
}
