package com.db2.mask;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import org.apache.log4j.Logger;
import com.core.mask.DbToDbThread;
import com.core.mask.TableTaskManager;
import com.core.pool.ThreadPool;
import com.core.utils.ContantsUtils;
import com.core.utils.DBUtils;
import com.core.utils.StringEncrypter;
import com.core.utils.StringEncrypter.EncryptionException;
import com.db2.utils.Db2Broker;
import com.db2.utils.Db2Helper;
import com.file.mask.ZxExpFileToFileThread;
import com.zhhr.controller.data.SourceTargetDefController;
import com.zhhr.dao.TablePagingMapper;
import com.zhhr.dao.TableTaskMapper;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.SpringUtil;
import com.zhhr.util.TaskStatusContants;
import com.zhhr.vo.RetMessage;

/**
 * @author 
 *  Db2本地exp_load脱敏线程
 */
public class DB2ExportLoadThread extends DbToDbThread implements Runnable{
	Logger logger= Logger.getLogger(DB2ExportLoadThread.class);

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
	
	public DB2ExportLoadThread(Task task,String tableName,
							TableTask tableTask,String cols,String realPath,int table_length){
		this.task=task;
		this.tableName=tableName;
		this.tableTask = tableTask;
		this.cols = cols ;
		this.realPath=realPath;
		this.table_length = table_length;
	
	}
	
	public Connection getDbConnection(String sourceTargetId) {
		Db2Broker ob=new Db2Broker();
		Connection conn=ob.getDb2ConnById(sourceTargetId);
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
			String dropTableSql = "drop table \"" +TableOwner +"\".\""+ tableTmp+"\"";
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

		logger.info("DB2EXPORT["+tableName+"]线程,启动!"+this.table_length);
		String tableId = this.tableTask.getTableId();
		
		int status = this.tableTask.getStatus();
		//TableTaskManager.updateTableTaskStatus(tableId, 3);//执行中
		
		SourceTargetDef sourceTargetDef = null;
		try {
			String sourceId = this.task.getSourceId();
			sourceTargetDef = DBUtils.getsourceTargeDefById(sourceId);	
		}catch(Exception e){
			logger.error(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"获取源信息异常："+e.getMessage());
			logger.info("DB2EXPORT["+tableName+"]导出文件失败！");
			e.printStackTrace();
			TableTaskManager.updateTableTaskStatus(tableId, 22);
			super.updateTaleHis(tableTask, task);
			status = 22;
			return ;
		}
		
		try{
			logger.info("=================编目检查=======================start!==");
			
			Map nodeMap = getMapNode();	
			
			if(!checkNode(sourceTargetDef,nodeMap)){
				logger.error(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"验证编目失败！");
				logger.info("DB2EXPORT["+tableName+"]导出文件失败！");
				TableTaskManager.updateTableTaskStatus(tableId, 22);
				super.updateTaleHis(tableTask, task);
				status = 22;
				return ;
			}
			
			logger.info("=================编目检查=======================end!==");
		}catch(Exception e){
			logger.error("=================编目检查异常=======================E=="+e.getMessage());
			logger.error(this.tableTask.getTableOwner()+"."+this.tableTask.getTableName()+"验证编目异常！"+e.getMessage());
			logger.info("DB2EXPORT["+tableName+"]导出文件失败！");
			TableTaskManager.updateTableTaskStatus(tableId, 22);
			super.updateTaleHis(tableTask, task);
			status = 22;
			return ;
		}
		
		Connection srcConn = null;
		
		Boolean identity = false;//数字自增
		
		Boolean generated = false;//字符自增
		try {
			srcConn = getDbConnection(this.tableTask.getSourceId());
			version = Db2Helper.getDB2Version(srcConn);
			logger.info("DB2EXPORT   ["+tableName+"]查询数据库 版本version is  ["+version+"]");
			
			Boolean isGeneratedAlways = Db2Helper.isGeneratedAlways(srcConn, this.tableTask.getTableOwner(),this.tableTask.getTableName());
			
			Boolean isGenerated = Db2Helper.isGenerated(srcConn, this.tableTask.getTableOwner(),this.tableTask.getTableName());
			
		//	Boolean isIden = Db2Helper.isIdentity(srcConn, this.tableTask.getTableOwner(),this.tableTask.getTableName());
			
			if(isGeneratedAlways){
				identity = true;
			}
			
			if(isGenerated){
				generated = true;
			}
			
		} catch (Exception e) {
			logger.info("DB2EXPORT查询数据库  ["+tableName+"]版本失败！");
		}finally{
			if(srcConn!=null){
				
				try {
					srcConn.close();
				} catch (SQLException e) {
					e.printStackTrace();
				}
			}
		}
		boolean ok = false ;
		// 2预处理完成 ,21导出完成，22导出失败，23拆分完成，24拆分失败，25脱敏完成，26脱敏失败，
		//27合并完成，28合并失败，29load完成，30load失败   31EXPORT导出完成   32EXPORT导出失败
		logger.info("DB2EXPORT["+tableName+"]begin 当前状态： "+ status);
		//1.export导出文件
		if(2==status || 32==status){
			RetMessage retMsg = new RetMessage();
			try {
				retMsg = exportDBRetMessage(sourceTargetDef,identity,generated);
			} catch (Exception e) {
				logger.info("DB2EXPORT["+tableName+"]导出文件失败！");
				e.printStackTrace();
				TableTaskManager.updateTableTaskStatus(tableId, TaskStatusContants.TABLE_TASK_STATUS_EXPORT_FAILURE);
				super.updateTaleHis(tableTask, task);
				status = TaskStatusContants.TABLE_TASK_STATUS_EXPORT_FAILURE;
				return ;
			}
			if(null != retMsg && null != retMsg.getRetCode() && retMsg.getRetCode().equals("0000")){//导出完成
				TableTaskManager.updateTableTaskStatus(tableId, TaskStatusContants.TABLE_TASK_STATUS_EXPORT_SUCCEED);
				super.updateTaleHis(tableTask, task);
				status = TaskStatusContants.TABLE_TASK_STATUS_EXPORT_SUCCEED;
				logger.info("DB2EXPORT["+tableName+"]导出文件成功！");
			}else{//导出失败
				TableTaskManager.updateTableTaskStatus(tableId, TaskStatusContants.TABLE_TASK_STATUS_EXPORT_FAILURE);
				super.updateTaleHis(tableTask, task);
				status = TaskStatusContants.TABLE_TASK_STATUS_EXPORT_FAILURE;
				logger.error("DB2EXPORT["+tableName+"]导出文件失败！");
				return ;
			}
		}
		logger.info("DB2EXPORT["+tableName+"]after export 当前状态： "+ status);
		
		//2.split文件
		if(TaskStatusContants.TABLE_TASK_STATUS_EXPORT_SUCCEED == status || 24 == status){
			
			try {
				ok = split();
			} catch (Exception e) {
				logger.error("DB2EXPORT["+tableName+"]拆分文件失败！");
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
				logger.info("DB2EXPORT["+tableName+"]拆分文件成功！");
			}else{//split失败
				TableTaskManager.updateTableTaskStatus(tableId, 24);
				status = 24;
				super.updateTaleHis(tableTask, task);
				logger.error("DB2EXPORT["+tableName+"]拆分文件失败！");
				return ;
			}
		}
		logger.info("DB2EXPORT["+tableName+"]after split 当前状态： "+ status);


		String zizengCharColName = null;
		if(generated){//字符
					
					Connection srcConn1 = getDbConnection(this.tableTask.getSourceId());
					
					 zizengCharColName =  Db2Helper.zizengCharColName(tableTask.getTableOwner(), tableTask.getTableName(), srcConn1);
					
					String cols = Db2Helper.getColumns(tableTask.getTableId(), zizengCharColName);
					this.cols = cols;
		}
		
		
		//3.文件脱敏
		if(23 == status || 26 == status){
			
			try {
				ok = mask(zizengCharColName);
			} catch (Exception e) {
				logger.error("DB2EXPORT["+tableName+"]文件脱敏失败！");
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
				logger.info("DB2EXPORT["+tableName+"]文件脱敏成功！");
			}else{//脱敏失败
				TableTaskManager.updateTableTaskStatus(tableId, 26);
				status = 26;
				super.updateTaleHis(tableTask, task);
				logger.error("DB2EXPORT["+tableName+"]文件脱敏失败！");
				return ;
			}
		}
		logger.info("DB2EXPORT["+tableName+"]after mask 当前状态： "+ status);
		//4.合并文件
		if(25 ==status || 28==status){
			
			try {
				ok = merge();
			} catch (Exception e) {
				logger.error("DB2EXPORT["+tableName+"]文件合并失败！");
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
				logger.info("DB2EXPORT["+tableName+"]文件合并成功！");
			}else{//合并失败
				TableTaskManager.updateTableTaskStatus(tableId, 28);
				status = 28;
				super.updateTaleHis(tableTask, task);
				logger.error("DB2EXPORT["+tableName+"]文件合并失败！");
				return ;
			}
		}
		
		logger.info("DB2EXPORT["+tableName+"]after merge 当前状态： "+ status);
		
		//5.load文件到库表
		if(27==status || 30==status){
			
			try {
				ok = load(sourceTargetDef,identity,generated);
			} catch (Exception e) {
				logger.error("DB2EXPORT["+tableName+"]load文件异常！");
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
				logger.info("DB2EXPORT["+tableName+"]load文件成功！");
			}else{//load失败
				TableTaskManager.updateTableTaskStatus(tableId, 30);
				status = 30;
				super.updateTaleHis(tableTask, task);
				logger.error("DB2EXPORT["+tableName+"]load文件失败！");
				//181016   qsf   统计
				srcConn = getDbConnection(this.tableTask.getSourceId());
				long sourceCount;
				try {
					sourceCount = Db2Helper.getSourceCount("N", tableTask.getTableOwner(), tableTask.getTableName(), srcConn);
				} catch (SQLException e) {
					logger.error("DB2EXPORT查询原表  ["+tableName+"]总记录数失败！");
					sourceCount = 0;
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
		
		//6.结束更新任务状态
		
		//TableTaskManager.updateTableTaskStatus(tableId, 4);
		//源条数
		srcConn = getDbConnection(this.tableTask.getSourceId());
		long sourceCount;
		try {
			sourceCount = Db2Helper.getSourceCount("N", tableTask.getTableOwner(), tableTask.getTableName(), srcConn);
		} catch (SQLException e) {
			logger.error("DB2EXPORT查询原表  ["+tableName+"]总记录数失败！");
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
		table.setMaskWay("11");
		TableTaskManager.updateTableTask(table);
		super.updateTaleHis(table, task);
		
		try {//load 结束，删除脱敏文件
			//String delFlag = ParamUtil.paramMap.get("RM_EXP_LOAD_FILE");
			
			//if("Y".equalsIgnoreCase(delFlag) && sourceCount == tableTask.getSourceCount()){
			
			String dropTmp = tableTask.getDropTmp();
			dropTmp = (null == dropTmp)?"N":dropTmp;
			
			if("Y".equalsIgnoreCase(dropTmp) && sourceCount == tableTask.getSourceCount()){
				this.database = sourceTargetDef.getDatabaseName();
				String fileUrl = getExportFileUrl();
				fileUrl = fileUrl + "/"+this.database +"/" + tableTask.getTableOwner() +"/" +tableTask.getTableName() +"/";
				String[] str=new String[]{"rm -rf " +fileUrl};
			     
			   	logger.info( "load 结束，执行删除命令:"+str[0]);
			    exec(str); 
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
		
		
		
		logger.info("DB2EXPORT["+tableName+"]线程,结束!");

	}
	
	private boolean load(SourceTargetDef sourceTargetDef,Boolean identity,Boolean generated) {
		StringBuffer loadShell = getLoadShell(sourceTargetDef,identity,generated);
		logger.info("========loadShell=====" + loadShell);
		String fi = getShellUrl() + tableTask.getTableName() +"_load.sh" ;
		logger.info("========loadShell file name=====" + fi);
		writeFile(loadShell, fi);
		
		String[] str=new String[]{"sh "+fi+" 1" };
	     
	   	logger.info( "执行load命令:"+str[0]);
	   	
	   	List<String> result = list_exec(str);
	   	
	   	if(null == result){
	   		return false;
	   	}else{
	   		/*:Number of rows read         = 10
	   		:Number of rows skipped      = 0
	   		:Number of rows loaded       = 10
	   		:Number of rows rejected     = 0
	   		:Number of rows deleted      = 0
	   		:Number of rows committed    = 10*/
	   		/*for(String line:result){
	   			logger.info(">line=:"+line);
	   		}*/
	   		return Db2Helper.loadResult(result);
	   		
	   	}
	     
	   /* if(exec(str)){
	    	return true;
	    }else{
	    	return false;
	    }	*/
		
	}

	private boolean merge() {
		StringBuffer mergeShell = getMergeShell();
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

	private boolean mask(String zizengCharColName) {
		
		logger.info("in mask==="+tableTask.getTableName());
		ThreadPool maskingTaskPool=null;
		try {
			String fileUrl = getExportFileUrl();
			SourceTargetDef sourceTargetDef = DBUtils.getsourceTargeDefById(this.task.getSourceId());
			this.database = sourceTargetDef.getDatabaseName();
			fileUrl = fileUrl + "/"+this.database +"/" + tableTask.getTableOwner() +"/" +tableTask.getTableName() +"/";
			
			logger.info(">>fileUrl()=:"+fileUrl);
			File file=new File(fileUrl);
			List<String> fs = new ArrayList<String>();
			for(File f: file.listFiles()){
				if(f.isFile()&&f.getName().indexOf(".spl_")>0)
				//	try {
					//	logger.info(">>f.getCanonicalPath()=:"+f.getCanonicalPath());
						
					//	logger.info(">>f.getPath()=:"+f.getPath());
						
						//logger.info(">>f.getAbsolutePath()=:"+f.getAbsolutePath());
					//	fs.add(f.getCanonicalPath()) ;
						fs.add(f.getPath()) ;
					/*} catch (IOException e) {
						e.printStackTrace();
					}*/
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
				ZxExpFileToFileThread thread = new ZxExpFileToFileThread(i,
						fileUrl,fl[i],this.cols,	this.task,
						rulesPath,interfaceUrl,table_id,tableTask,version,latch,
						zizengCharColName);
				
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
	 	   
	
		return true;
		
	}

	private boolean split() {

		String shellUrl = getShellUrl();
		String fileUrl = getExportFileUrl();
		SourceTargetDef sourceTargetDef = DBUtils.getsourceTargeDefById(this.task.getSourceId());
		this.database = sourceTargetDef.getDatabaseName();
		fileUrl = fileUrl + "/"+this.database +"/" + tableTask.getTableOwner() +"/" +tableTask.getTableName() +"/";
		
		int splitFileNumber = 100000;
		String splitNum = ParamUtil.paramMap.get("EXP_FILE_SPLIT_NUM");
		if(null!=splitNum){
			splitFileNumber = Integer.parseInt(splitNum);
		}
		
		
		// 获取表名
		String tableName =  tableTask.getTableName() ;
	   	String[] str=new String[]{"sh "+shellUrl+"/split.sh " +
	     		(fileUrl + "/" + tableName+".del")+
	     		" "+splitFileNumber+" "+tableName+".spl "+fileUrl};
	     
	     
	   	logger.info( "执行分割命令:"+str[0]);
	     
	   //	3拆分完成，4拆分失败
	    if(exec(str)){
	    	return true;
	    }else{
	    	return false;
	    }	
		
	}

	private boolean exportDB(SourceTargetDef sourceTargetDef,Boolean identity,Boolean generated) {
//		db2 connect to eximdb user db2inst1 using  'db2@#$p;'
//		db2 "export to SEC_USER_INFO.del of del modified by coldel0x03 select * from EXIMUSER.SEC_USER_INFO"
//		touch SEC_USER_INFO.EOK
//		db2 "connect reset"
		logger.info( "============in exportDB()============================");
		
		StringBuffer expShell = null;
		//if(generated){//字符
			expShell = getExpShell(sourceTargetDef,generated);
		/*}else{
			expShell = getExpShell(sourceTargetDef);
		}*/

		
		
		
		logger.info( ">>>>expShell===" + expShell);
		String fi = getShellUrl() + tableTask.getTableName() +"_exp.sh" ;
		logger.info( ">>>>expShell file name===" + fi);
		writeFile(expShell, fi);
		
		String[] str=new String[]{"sh "+fi+" 1" };
	     
	   	logger.info( "执行导出命令:"+str[0]);
	   	
	   	String fileUrl = getExportFileUrl();
	   	String fileName = tableTask.getTableName() +".del";
	   	fileUrl = fileUrl + "/"+this.database +"/" + tableTask.getTableOwner() +"/" +tableTask.getTableName() +"/" ;
	   	fileName = fileUrl + fileName ;
	   	logger.info( "导出文件位置:" + fileName);
	   	File file=new File(fileName);
	    if(exec(str) && file.exists()){
	    	return true;
	    }else{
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
		String url = ParamUtil.paramMap.get("DB2_FILE_LOAD_URL");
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
	
	
	
	private StringBuffer getExpShell(SourceTargetDef sourceTargetDef,Boolean generated) {
		String tableName = tableTask.getTableName() ;
	
		String user = "db2inst1";
		String pwd = "123456";
		user = sourceTargetDef.getDatabaseUser();
		this.database = sourceTargetDef.getDatabaseName();
		String srcPasswd = "";
		StringEncrypter encrDecr = null;
		try {
			 encrDecr = new StringEncrypter("DESede");
			 srcPasswd = sourceTargetDef.getDatabasePassword();
			 pwd = encrDecr.decrypt(srcPasswd);
		} catch (EncryptionException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
		
		String fileUrl = getExportFileUrl();
		fileUrl = fileUrl + "/"+this.database +"/" + tableTask.getTableOwner() +"/" +tableTask.getTableName() +"/";
		File dirFile=new File(fileUrl);
		if(!dirFile.isDirectory()){
			dirFile.mkdirs();
		}
		
//		String codepage = ParamUtil.paramMap.get("DB2_CODEPAGE");
//		logger.info("====codepage====" +codepage);
//		if(PubMethod.isEmpty(codepage)){
//			codepage = "";
//		}
		
		String codepage = "codepage=1208";
		if("GBK".equalsIgnoreCase(sourceTargetDef.getFileCharset())){
			codepage = "codepage=1386";
		}
		logger.info("=====exp====codepage=========" + codepage);
		
		//=========分隔符=========
		
//		String codedel = "coldel0x03";
//		if(version!=null && version.contains("v8")){
//			codedel = "";
//		}
		
		//=================
		
		String strLineSp = " \n";
		StringBuffer sb = new StringBuffer();
		sb.append("#!/bin/sh").append(strLineSp);
	//	sb.append(". ~/.bash_profile").append(strLineSp);
		String db2_environment_path =  ParamUtil.getParamValue("db2_client_name");
			
		sb.append("cd "+fileUrl).append(strLineSp);
//		sb.append("rm -rf *").append(strLineSp);
		sb.append("rm -rf "+fileUrl+"/*").append(strLineSp);
		//sb.append("su - db2inst1").append(strLineSp);
		sb.append("source "+db2_environment_path).append(strLineSp);
		sb.append("db2 connect to "+sourceTargetDef.getAttribute1()+" user "+user+" using  '"+pwd+"'").append(strLineSp);
		if(generated){//字符
			
			Connection srcConn = getDbConnection(this.tableTask.getSourceId());
			
			String zizengCharColName =  Db2Helper.zizengCharColName(tableTask.getTableOwner(), tableTask.getTableName(), srcConn);
			
			String cols = Db2Helper.getColumns(tableTask.getTableId(), zizengCharColName);
			
			sb.append("db2 \"export to "+fileUrl +tableName+".del of del modified by "+codepage+" coldel0x03 select "+cols+",'#HRhr#' from "+tableTask.getTableOwner()+"."+(tableName.equals(tableTask.getTargetTableName())?tableName:("\\\""+tableTask.getTargetTableName()+"\\\""))+" T \"").append(strLineSp);
		}else{
			sb.append("db2 \"export to "+fileUrl +tableName+".del of del modified by "+codepage+" coldel0x03 select T.*,'#HRhr#' from "+tableTask.getTableOwner()+"."+(tableName.equals(tableTask.getTargetTableName())?"\\\""+tableName+"\\\"":("\\\""+tableTask.getTargetTableName()+"\\\""))+" T \"").append(strLineSp);	
		}
		
		//sb.append("touch "+fileUrl+tableName+".EOK").append(strLineSp);
		sb.append("db2 \"connect reset \"").append(strLineSp);
		
		return sb;
	}
	private StringBuffer getLoadShell(SourceTargetDef sourceTargetDef,Boolean identity,Boolean generated) {
		//String tableName = tableTask.getTableName() ;
		String user = "db2inst1";
		String pwd = "123456";
		user = sourceTargetDef.getDatabaseUser();
		this.database = sourceTargetDef.getDatabaseName();
		String srcPasswd = "";
		StringEncrypter encrDecr = null;
		try {
			encrDecr = new StringEncrypter("DESede");
			srcPasswd = sourceTargetDef.getDatabasePassword();
			pwd = encrDecr.decrypt(srcPasswd);
		} catch (EncryptionException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
		
		String fileUrl = getExportFileUrl();
		fileUrl = fileUrl + "/"+this.database +"/" + tableTask.getTableOwner() +"/" +tableTask.getTableName() +"/";

//		String codepage = ParamUtil.paramMap.get("DB2_CODEPAGE");
//		logger.info("====codepage====" +codepage);
//		if(PubMethod.isEmpty(codepage)){
//			codepage = "";
//		}
		
		String codepage = "codepage=1208";
		if("GBK".equalsIgnoreCase(sourceTargetDef.getFileCharset())){
			codepage = "codepage=1386";
		}
		logger.info("=====load====codepage=========" + codepage);

		//=========分隔符=========
		
//		String codedel = "coldel0x03";
//		if(version!=null && version.contains("v8")){
//			codedel = "";
//		}
				
		//===========end======
		String strLineSp = " \n";
		
		StringBuffer loadSb = new StringBuffer();
		loadSb.append("#!/bin/sh").append(strLineSp);
	//	loadSb.append(". ~/.bash_profile").append(strLineSp);
		String db2_environment_path =  ParamUtil.getParamValue("db2_client_name");
		loadSb.append("source "+db2_environment_path).append(strLineSp);
		loadSb.append("db2 connect to "+sourceTargetDef.getAttribute1()+" user "+user+" using  '"+pwd+"'").append(strLineSp);
		loadSb.append("db2 \"load from  /dev/null of del terminate into \\\""+tableTask.getTableOwner()+"\\\".\\\""+tableTask.getTableName()+"\\\" \"").append(strLineSp);
		loadSb.append("db2 \"reorg table  \\\""+tableTask.getTableOwner()+"\\\".\\\""+tableTask.getTableName()+"\\\" \"").append(strLineSp);

		logger.info("identity="+identity+"|||generated="+generated);
		
		
		if(identity){//数字
			loadSb.append("db2 \"load client  from  "+fileUrl +tableName+".del of del   modified by identityoverride "+codepage+" coldel0x03  replace  into \\\""+tableTask.getTableOwner()+"\\\".\\\""+tableTask.getTableName()+"\\\" nonrecoverable\"").append(strLineSp);
		}else if(generated){//字符
			
			Connection srcConn = getDbConnection(this.tableTask.getSourceId());
				
				String zizengNotCharColName =  Db2Helper.zizengCharColName(tableTask.getTableOwner(), tableTask.getTableName(), srcConn);
				
				logger.info("zizengCharColName="+zizengNotCharColName);
				
				String cols = Db2Helper.getColumns(tableTask.getTableId(), zizengNotCharColName);
				
				String seqs = Db2Helper.getSeqs(tableTask.getTableId(), zizengNotCharColName);
		//	}
				logger.info("cols="+cols);
				if(null != zizengNotCharColName){//不是字符串自增
					loadSb.append("db2 \"load client  from  "+fileUrl +tableName+".del of del   modified by  "+codepage+" coldel0x03 method P("+seqs+") replace  into \\\""+tableTask.getTableOwner()+"\\\".\\\""+tableTask.getTableName()+"\\\"("+cols+") nonrecoverable\"").append(strLineSp);	
				}else{//是字符串自增
					loadSb.append("db2 \"load client  from  "+fileUrl +tableName+".del of del   modified by generatedoverride "+codepage+" coldel0x03 replace  into \\\""+tableTask.getTableOwner()+"\\\".\\\""+tableTask.getTableName()+"\\\"("+cols+") nonrecoverable\"").append(strLineSp);
				}
							
			
		}else{
			loadSb.append("db2 \"load client  from  "+fileUrl +tableName+".del of del   modified by DELPRIORITYCHAR "+codepage+" coldel0x03  replace  into \\\""+tableTask.getTableOwner()+"\\\".\\\""+tableTask.getTableName()+"\\\" nonrecoverable\"").append(strLineSp);	
		}
		
		loadSb.append(" db2 \"set integrity for "+tableName+"  IMMEDIATE CHECKED \"").append(strLineSp);
		
		loadSb.append("db2 \"connect reset \"").append(strLineSp);
		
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
	   
	   
	   
	   
	   
	   
		private StringBuffer getNode() {
			String sourceId = this.task.getSourceId();
			SourceTargetDef sourceTargetDef = DBUtils.getsourceTargeDefById(sourceId);
			String user = "db2inst1";
			String pwd = "123456";
			user = sourceTargetDef.getDatabaseUser();
			this.database = sourceTargetDef.getDatabaseName();
			String srcPasswd = "";
			StringEncrypter encrDecr = null;
			try {
				 encrDecr = new StringEncrypter("DESede");
				 srcPasswd = sourceTargetDef.getDatabasePassword();
				 pwd = encrDecr.decrypt(srcPasswd);
			} catch (EncryptionException e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
			}
			
			String fileUrl = getExportFileUrl();
			fileUrl = fileUrl + "/"+this.database +"/" + tableTask.getTableOwner() +"/" +tableTask.getTableName() +"/";
			File dirFile=new File(fileUrl);
			if(!dirFile.isDirectory()){
				dirFile.mkdirs();
			}
			
			String codepage = "codepage=1208";
			if("GBK".equalsIgnoreCase(sourceTargetDef.getFileCharset())){
				codepage = "codepage=1386";
			}
			logger.info("=====exp====codepage=========" + codepage);
			
			String strLineSp = " \n";
			StringBuffer sb = new StringBuffer();
			sb.append("#!/bin/sh").append(strLineSp);
		
			String db2_environment_path =  ParamUtil.getParamValue("db2_client_name");
				
			sb.append("source "+db2_environment_path).append(strLineSp);
			
			sb.append("db2 connect to "+this.database+" user "+user+" using  '"+pwd+"'").append(strLineSp);
			sb.append("db2 list node directory").append(strLineSp);
			sb.append("db2 \"connect reset \"").append(strLineSp);
			
			return sb;
		}
		
		
		private Map getMapNode() {
			StringBuffer loadShell = getNode();
			logger.info("========loadShell=====" + loadShell);
			String fi = getShellUrl() + tableTask.getTableName() +"_list_node.sh" ;
			logger.info("========loadShell file name=====" + fi);
			writeFile(loadShell, fi);
			
			String[] str=new String[]{"sh "+fi+" 1" };
		     
		   	logger.info( "执行load命令:"+str[0]);
		   	
		   	List<String> result = list_exec(str);
		   	
		   	if(null == result){
		   		return null;
		   	}else{
		   		
		   		Map map = Db2Helper.getNodeMapList(result); 
		   		
		   	//	System.out.println("map=:"+map);
		   		
		   		return map; 
		   		
		   	}
		     
		}
		
		
		/**
		 * 检查编目
		 * @param nodeName
		 * @param nodeMap
		 * @return
		 */
		public  boolean checkNode(SourceTargetDef sourceTargetDef,Map nodeMap){
			String nodeName = sourceTargetDef.getAttribute1();
			if(null == nodeName || nodeName.trim().equals("")){
				logger.error("该源的编目名["+nodeName+"]不存在！请重新编辑该源！"+sourceTargetDef.getName());
				return false;
			}
			Map sourceNodeMap = (Map) nodeMap.get(nodeName);
			if(null == sourceNodeMap ){
					logger.info("该源的编目["+nodeName+"]未创建，现在去创建_"+sourceTargetDef.getName());
				
				SourceTargetDefController SourceTargetDefController = new  SourceTargetDefController();	
				
				sourceTargetDef.setAttribute2(getShellUrl());
				SourceTargetDefController.createCatalog(sourceTargetDef);
				
				nodeMap = getMapNode();	
				sourceNodeMap = (Map) nodeMap.get(nodeName);
				if(null == sourceNodeMap ){
					logger.error("该源"+sourceTargetDef.getName()+"的编目["+nodeName+"]创建失败");
					return false;
				}else{

	   				String hoseName = (null == sourceNodeMap.get("hoseName")?null:(String)sourceNodeMap.get("hoseName"));
	   				String port = (null == sourceNodeMap.get("port") ? null :(String)sourceNodeMap.get("port")); 
	   				
					if(null != hoseName && hoseName.trim().equals(sourceTargetDef.getIpAddress().trim())){

						if(null != port && port.trim().equals(sourceTargetDef.getPortNumber().toString())){
							logger.info("编目_"+nodeName+"验证成功！");
							return true;
						}else{
							logger.error("编目_"+nodeName+"的端口验证失败！");
							return false;
						}
					}else{
						logger.error("编目_"+nodeName+"的IP验证失败！");
						return false;
					}
				
				}
			}else{
				
   				String hoseName = (null == sourceNodeMap.get("hoseName")?null:(String)sourceNodeMap.get("hoseName"));
   				String port = (null == sourceNodeMap.get("port") ? null :(String)sourceNodeMap.get("port")); 
   				
				if(null != hoseName && hoseName.trim().equals(sourceTargetDef.getIpAddress().trim())){

					if(null != port && port.trim().equals(sourceTargetDef.getPortNumber().toString())){
						logger.info("编目_"+nodeName+"验证成功！");
						return true;
					}else{
						logger.error("编目_"+nodeName+"端口验证失败！");
						return false;
					}
				}else{
					logger.error("编目_"+nodeName+"的IP验证失败！");
					return false;
				}
				
			}
			
		}
	

		private RetMessage exportDBRetMessage(SourceTargetDef sourceTargetDef,Boolean identity,Boolean generated) {
//			db2 connect to eximdb user db2inst1 using  'db2@#$p;'
//			db2 "export to SEC_USER_INFO.del of del modified by coldel0x03 select * from EXIMUSER.SEC_USER_INFO"
//			touch SEC_USER_INFO.EOK
//			db2 "connect reset"
			logger.info( "============in exportDB()============================");
			RetMessage retMessage = new RetMessage();
			StringBuffer expShell = null;
			//if(generated){//字符
				expShell = getExpShell(sourceTargetDef,generated);
			/*}else{
				expShell = getExpShell(sourceTargetDef);
			}*/

			logger.info( ">>>>expShell===" + expShell);
			String fi = getShellUrl() + tableTask.getTableName() +"_exp.sh" ;
			logger.info( ">>>>expShell file name===" + fi);
			writeFile(expShell, fi);
			
			String[] str=new String[]{"sh "+fi+" 1" };
		     
		   	logger.info( "执行导出命令:"+str[0]);
		   	
		   	String fileUrl = getExportFileUrl();
		   	String fileName = tableTask.getTableName() +".del";
		   	fileUrl = fileUrl + "/"+this.database +"/" + tableTask.getTableOwner() +"/" +tableTask.getTableName() +"/" ;
		   	fileName = fileUrl + fileName ;
		   	logger.info( "导出文件位置:" + fileName);
		   	File file=new File(fileName);
		   	
		   	List<String> result = list_exec(str);
		   	
		   	//The SQL command completed successfully
		   	
		   	if(null != result && result.size()>=1){
		   		for(String retMessage1:result){
		   			logger.info("export文件返回信息:"+retMessage1);	
			   	}	
		   	}else{
		   		logger.info("export文件返回信息为null！");
		   	}
		   	
		   	
		if(null == result){
		   		
		   		retMessage.setRetCode("9999");
		   		retMessage.setRetMessage("返回信息为空！");
		   		return retMessage;
		   	}else{
		   		int i =0;
		   		
		   		StringBuffer retMessages = new StringBuffer(""); 
		   		
		   		long rL = result.size();
		   		logger.info("总行数=："+rL);
		   		
		   		for(String line:result){
		   			i++;
		   			
		   			if(rL>=200){
		   				if(i>rL-100){
		   					logger.info(">line=:"+line);
		   					retMessages.append(line).append("</br>");
		   				}
		   			}else{
		   				//if(i>rL-100){
		   					logger.info(">line=:"+line);
		   					retMessages.append(line).append("</br>");
		   				//}
		   			}
		   			
		   		}
		   		
		   		RetMessage RetMessage = Db2Helper.exportResultMessage(result);
		   		String retLoadMsg = RetMessage.getRetMessage();
		   		
		   		logger.info("retLoadMsg=:"+retLoadMsg);
		   		
		   		if(null != RetMessage && null != RetMessage.getRetCode() && RetMessage.getRetCode().equals("0000")
		   				
		   		&& file.exists()
		   		){//export成功！
		   			retMessage.setRetCode("0000");
			   		retMessage.setRetMessage(retLoadMsg);
		   		}else{//load失败！
		   			retMessage.setRetCode("9999");
			   		retMessage.setRetMessage(retMessages.length()>=300?retLoadMsg+retMessages.substring(retMessages.length()-300,retMessages.length()):retLoadMsg+retMessages.toString());
		   		}
		   		result = null;
		   		
		   		return retMessage;
			}
			
		}
		
}
