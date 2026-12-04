package com.informix.mask.unloadmaskload;

import java.io.BufferedInputStream;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.io.Reader;
import java.io.Writer;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedList;
import java.util.List;

import javax.servlet.ServletContext;

import org.apache.log4j.Logger;
import org.comet4j.core.CometContext;
import org.comet4j.core.CometEngine;
import org.springframework.web.context.ContextLoader;
import org.springframework.web.context.WebApplicationContext;

import com.core.mask.DbToDbTask;
import com.core.mask.TableTaskManager;
import com.core.mask.TaskManager;
import com.core.pool.ThreadPool;
import com.core.utils.ConnectionBroker;
import com.core.utils.ContantsUtils;
import com.core.utils.Helper;
import com.core.utils.StringEncrypter;
import com.core.utils.UbLogUtils;
import com.core.utils.StringEncrypter.EncryptionException;
import com.informix.mask.uploadanddbload.InformixUnLoadAndDbloadInformixTask;
import com.informix.mask.uploadanddbload.InformixUnLoadAndDbloadInformixThread;
import com.informix.utils.InformixUtils;
import com.zhhr.dao.SourceTargetDefMapper;
import com.zhhr.dao.TablePagingMapper;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.TablePaging;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.entity.TaskHis;
import com.zhhr.entity.Users;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.SpringUtil;
import com.zhhr.util.UUIDUtil;
@SuppressWarnings("unused")
public class InformixUnloadTask extends DbToDbTask{
	Logger logger = Logger.getLogger(InformixUnloadTask.class);
	
	private ThreadPool unloadThreadPool;
	private ThreadPool maskThreadPool = null;
	private Task task;
	private Users users; 
	private String realPath;
	private boolean flag;
	private boolean isTaskRun;
	private  static final String strFileCharacter="utf-8";//文件字符集
	
	private TableTask tableTask; 
	private boolean isTableTaskRun;
	public InformixUnloadTask(ThreadPool unloadThreadPool,Task task,Users users,String realPath,Boolean flag ){
		this.unloadThreadPool = unloadThreadPool;
		this.task = task;
		this.users = users;
		this.realPath = realPath;
		this.flag = flag;
		this.maskThreadPool = TaskManager.taskMap.get((task.getId() + "_1"));
		this.isTaskRun = true;
	}
	public InformixUnloadTask(ThreadPool pool, Task task, TableTask tableTask,Users users,String realPath) {
		this.unloadThreadPool = pool;
		this.task = task;
		this.tableTask = tableTask;
		this.users = users;
		this.maskThreadPool = TableTaskManager.tableTaskMap.get((task.getId() + "_1"));
		this.isTableTaskRun = true;
		this.realPath = realPath;

	}
	
	public void run(){
		TaskHis taskHis = null;
		List<TableTask> list = null;
		if (isTaskRun) {
			if(flag){//重新执行
				list = super.getDisableTableTaskByTaskId(this.task.getId());
			}else{//执行(只执行失败的,但是第一次执行执行所有)
				list = super.getDisableAndFailTableTaskByTaskId(this.task.getId());
				if(null==list || list.size()==0){
					logger.info("全部任务已经执行成功!不再执行!");
					TaskManager.updateTaskStatus(this.task.getId(), 4);
					this.unloadThreadPool.destroyPool();
					TaskManager.taskMap.remove(this.task.getId());
					return;
				}
			}
		} else {
			list = super.getTableTaskByTableId(this.tableTask.getTableId());
		}

		// 3.设置状态及开始时间,结束时间
		if (isTaskRun) {
			TaskManager.updateTaskStatus(this.task.getId(), 3);// 3=执行中
			TaskManager.updateTaskStartDate(this.task.getId(), new Date());
			TaskManager.updateNullTaskEndDate(this.task.getId());// 结束时间先置空
			
			taskHis = super.insertMainHis(this.task);//插入主任务历史记录
		} else if(isTableTaskRun)  {
			TableTaskManager.updateTableTaskStatus(this.tableTask.getTableId(),3); // 3=执行中
			taskHis = super.insertMainHis(this.task);//插入主任务历史记录
			TaskManager.updateTaskStatus(this.task.getId(), 3);//主任务也设置同步为执行中
			TableTaskManager.updateNullTableTaskEndDate(this.tableTask.getTableId());//清空结束时间
		}
		
		//生成sqlhosts文件追加本次任务的连接信息
		String [] lineToBeInserteds = getDatabasaMessage(this.task);
		String oldSqlhostsPath =  ParamUtil.getParamValue("INFORMIX_SQLHOSTS");
		logger.info("sqlhosts路径 :"+oldSqlhostsPath);
		File sqlhosts = new File(oldSqlhostsPath);
		try{
			 InformixUnloadTask.insertStringInFile(sqlhosts, lineToBeInserteds);
		} catch (Exception e) {
			logger.info("修改sqlhosts配置文件异常");
			TaskManager.updateTaskStatus(task.getId(), 5);//状态修改成失败
			TaskManager.updateTaskEndDate(this.task.getId(), new Date());//更新结束时间
		    e.printStackTrace();
		    return;
		}
		
		//生成切文件的脚本
		String INFORMIX_UNLOAD_PATH = ParamUtil.getParamValue("INFORMIX_UNLOAD_PATH");
		if(null==INFORMIX_UNLOAD_PATH||"".equalsIgnoreCase(INFORMIX_UNLOAD_PATH)){
			logger.info("请在系统参数中添加INFORMIX_UNLOAD_PATH参数，参数值为将要卸载数据的上级路径,然后重新执行任务");
			TaskManager.updateTaskStatus(task.getId(), 5);//状态修改成失败
			TaskManager.updateTaskEndDate(this.task.getId(), new Date());//更新结束时间
			return;
		}
		File fileUnload = new File(INFORMIX_UNLOAD_PATH);
		if(fileUnload.exists()){
			fileUnload.delete();
		}
		fileUnload.mkdirs();
		String pathSplit =INFORMIX_UNLOAD_PATH+"split.sh";
		File splitFile = new File (pathSplit);
		
		WebApplicationContext webApplicationContext = ContextLoader.getCurrentWebApplicationContext();
		ServletContext servletContext = webApplicationContext.getServletContext();
		String realPath=servletContext.getRealPath("/").replace("\\", "/");
		//切割脚本文件路径
		String splitFilePath = realPath+"/WEB-INF/classes/shell"+File.separator+"split.sh";
		BufferedReader bufferedReader = null;
		try {
			bufferedReader =getBufferedReaderByPath(0,splitFilePath,strFileCharacter);
		} catch (IOException e1) {
			TaskManager.updateTaskStatus(task.getId(), 5);//状态修改成失败
			TaskManager.updateTaskEndDate(this.task.getId(), new Date());//更新结束时间
			e1.printStackTrace();
			return;
			
		}
		BufferedWriter bufferedWrite = null;
		try {
			bufferedWrite = getBufferedWriter(pathSplit,strFileCharacter);
		} catch (IOException e1) {
			TaskManager.updateTaskStatus(task.getId(), 5);//状态修改成失败
			TaskManager.updateTaskEndDate(this.task.getId(), new Date());//更新结束时间
			e1.printStackTrace();
			return;
		}
		String line = null;
		try {
			while((line = bufferedReader.readLine())!=null ){
				bufferedWrite.write(line+"\n");
			}
			bufferedWrite.flush();
		}catch(Exception e){
			TaskManager.updateTaskStatus(task.getId(), 5);//状态修改成失败
			TaskManager.updateTaskEndDate(this.task.getId(), new Date());//更新结束时间
			e.printStackTrace();
			return;
		}finally{
			if(null!=bufferedReader){
				try {
					bufferedReader.close();
				} catch (IOException e) {
					e.printStackTrace();
				}
			}
			if(null!=bufferedWrite){
				try {
					bufferedWrite.close();
				} catch (IOException e) {
					e.printStackTrace();
				}
			}
		}
		String chmod = "chmod 777 "+pathSplit;
		exec(new String[]{chmod});
		//生成切文件的脚本结束
		long tabCount = 0L;
		String table_id = "" ;
		Connection sourceConn = getDbConnection(this.task.getSourceId());
		Connection targetConn = getDbConnection(this.task.getTargetId());
		tableTaskList:for (TableTask table : list) {
			super.insertBranchHis(taskHis,table);//记录表任务  
			String isSysCount = table.getIsSysCount();
			//获取原表数据量
			try {
				if(null == sourceConn || sourceConn.isClosed()){
					logger.error(table.getTableOwner()+"."+table.getTableName()+"源连接为空!重新获取连接!");
					sourceConn = getDbConnection(this.task.getSourceId());
				}
				tabCount = InformixUtils.getSourceCount(isSysCount, table.getTableOwner(), table.getTableName(), sourceConn);
				
			} catch (SQLException e) {
				logger.error(table.getTableOwner()+"."+table.getTableName()+"获取原表数据异常::"+e.getMessage());
				TableTaskManager.updateFinishTableTask(table_id,5,"获取原表数据异常::"+e.getMessage(),users.getUserId());
				e.printStackTrace();
				Helper.insertTableErrorInf(task, table, "", "", "", 0,"获取原表数据异常:"+e.getMessage());
			}
			
			table_id = table.getTableId();
			//d.更新表任务状态，开始时间,清空结束时间
			TableTask table_temp = new TableTask();
			table_temp.setTableId(table_id);
			table_temp.setRetmessage(" ");
			table_temp.setSourceCount(tabCount);
			table_temp.setTargetCount(0L);
			table_temp.setStatus(8);//8等待
			TableTaskManager.updateTableTask(table_temp);
			TableTaskManager.updateNullTableTaskStartDate(table_id);//清空开始时间
			TableTaskManager.updateNullTableTaskEndDate(table_id);//清空结束时间
			
			// a.创建目标表(根据设置参数创建)
			
			try{
				if(null == targetConn || targetConn.isClosed()){
					logger.error(table.getTableOwner()+"."+table.getTableName()+"源连接为空!重新获取连接!");
					targetConn = getDbConnection(this.task.getTargetId());
				}
				this.createTargetTableByPara(targetConn, table);

			}catch(SQLException e){
				logger.error(table.getTableOwner()+"."+table.getTableName()+"创建目标表异常::"+e.getMessage());
				TableTaskManager.updateFinishTableTask(table_id,5,"创建目标表异常::"+e.getMessage(),users.getUserId());
				e.printStackTrace();
				Helper.insertTableErrorInf(task, table, "", "", "", 0,"创建目标表异常:"+e.getMessage());
				continue;
			}
			try{
				// b.清空表数据(根据设置参数清空)
				this.truncateTableData(targetConn, this.task, table);
			}catch(SQLException e){
				logger.error(table.getTableOwner()+"."+table.getTableName()+"清除目标表异常::"+e.getMessage());
				TableTaskManager.updateFinishTableTask(table_id,5,"清除目标表异常::"+e.getMessage(),users.getUserId());
				e.printStackTrace();
				Helper.insertTableErrorInf(task, table, "", "", "", 0,"清除目标表数据异常:"+e.getMessage());
				continue;
			}
			//如果源表行数为0 执行完建表之后则直接修改状态和开始时间结束时间
			if(tabCount==0){
				TableTaskManager.updateTableTaskStatus(table.getTableId(),4);
				TableTaskManager.updateTableTaskEndDate(table.getTableId(), new Date());
				TableTaskManager.updateTableTaskEndDate(table.getTableId(), new Date());
				continue;
			}
			InformixUnloadThread thread = new InformixUnloadThread(this.maskThreadPool ,table,this.task,splitFile);
			this.unloadThreadPool.addExecuteTask(thread);
		}

		// 4.检查线程池状态(及任务结束修改状态)
		this.checkUnloadThreadPoolTaskState(this.unloadThreadPool, isTaskRun,this.task, isTableTaskRun, this.tableTask);
		super.checkTaskState(this.maskThreadPool, isTaskRun,this.task, isTableTaskRun, this.tableTask);
		//用户行为日志记录
		UbLogUtils.insertUbLog(users,isTableTaskRun?tableTask.getTableId():task.getId(),isTableTaskRun);
		//将unload线程中创建的文件夹删除
		if(splitFile.exists()){
			splitFile.delete();
		}
		super.updateHis(this.task,list);
		// 5.回收资源
		try {
			if (null != sourceConn && !sourceConn.isClosed()) {
				sourceConn.close();
				sourceConn = null;
			}
			if(null != targetConn && !targetConn.isClosed()){
				targetConn.close();
				targetConn = null;
			}
		} catch (SQLException e) {
			e.printStackTrace();
		}
		this.unloadThreadPool.destroyPool();
		this.maskThreadPool.destroyPool();

	
	}

	
	/**
	 * 检查任务状态
	 * @param pool
	 * @param isTaskRun
	 * @param task
	 * @param isTableTaskRun
	 * @param tableTask
	 */
	private void checkUnloadThreadPoolTaskState(ThreadPool pool,boolean isTaskRun,Task task,boolean isTableTaskRun,TableTask tableTask){
		//TODO 检查任务状态(任务结束后修改状态)
		
		while (true) {
			logger.debug("检查任务状态");
			logger.debug("任务缓冲队列:" + pool.taskQueue.size());
			if ((pool.taskQueue.isEmpty() && pool.pausableThreadPool.getQueue().isEmpty()) || pool.IS_POOL_STOP) {
				pool.pausableThreadPool.shutdown();
				if (pool.pausableThreadPool.isTerminated()) {
					if (isTaskRun) {
						if(pool.IS_POOL_STOP){
							TaskManager.updateTaskStatus(task.getId(), 7);
						}
						TaskManager.taskMap.remove(task.getId());
					} else if(isTableTaskRun) {
						if(pool.IS_POOL_STOP){
							TableTaskManager.updateTableTaskStatus(tableTask.getTableId(),7);
						}
						TableTaskManager.tableTaskMap.remove(tableTask.getTableId());
					}
					break;
				}
			}
		}
	}
	
	
	
	
	public BufferedWriter getBufferedWriter(String absolutePath, String charsetName) throws IOException{
		File f = new File(absolutePath);
		if(f.exists()){
			f.delete();
		}
		f.createNewFile();
		OutputStream out = new FileOutputStream(f);
		Writer writer = new OutputStreamWriter(out,charsetName);
		BufferedWriter bufferedWriter = new BufferedWriter(writer);//, bufferSize);
		return bufferedWriter;
		
	}
	
	
	/**
	 * 根据给定的路径和缓存大小
	 * 返回缓冲reader
	 * @param bufferSize
	 * @param absolutePath
	 * @return
	 * @throws IOException 
	 */
	public BufferedReader getBufferedReaderByPath(int bufferSize,String absolutePath,String  charsetName) throws IOException{
		File maskFile = new File(absolutePath);
		InputStream maskIs = new FileInputStream(maskFile);
		InputStream maskBis = new BufferedInputStream(maskIs);//,bufferSize);
		Reader maskIsr = new InputStreamReader(maskBis,charsetName);
		BufferedReader bufferedReader = new BufferedReader(maskIsr);//,bufferSize);
		return bufferedReader;
	}
	
	/**
	 * 执行脚本命令的方法
	 */
	 public  List<String> exec(String args[]) {  
		 	List<String> list = new ArrayList<String>();
	 		String execStr = "";
	 		if(args.length>=1){
	 			execStr = args[0];
	 		}else{
	 			logger.info("shell 命令不能为空");
	 			return null;
	 		}
	 		Process process = null;  
	 		try {  
 	           process = Runtime.getRuntime().exec(execStr);  
 	           BufferedReader input = new BufferedReader(new InputStreamReader(process.getInputStream())); 
 	          
 	           String line = "";  
 	           while ((line = input.readLine()) != null) {  
 	               logger.info(line);
 	           } 
 	           line = "";  
 	           input = new BufferedReader(new InputStreamReader(process.getErrorStream())); 
 	           while ((line = input.readLine()) != null) {
 	        	  logger.info(line);
 	        	  list.add(line);
 	           } 
 	           input.close();
 	           process.waitFor();
 	           process.destroy();
 	       	} catch (Exception e) {  
 	           e.printStackTrace();  
 	      	}  
 	        return list;
	    }  
	/**
	 * 创建目标表
	 * 
	 * @param targetConn
	 * @param tableTask
	 * @throws SQLException 
	 */
	public void createTargetTableByPara(Connection targetConn,
			TableTask tableTask) throws SQLException {
	
			Statement st_target_create = targetConn.createStatement();
			String check_target_table = "select count(*) num from systables where owner='"+tableTask.getTargetTableOwner()+
										"' and tabname = '"+tableTask.getTargetTableName()+"'";
			ResultSet rs_check = st_target_create.executeQuery(check_target_table);
			String sql_create = tableTask.getCreateTableSql();
			System.out.println(sql_create);
			if (null != rs_check && rs_check.next()&& (rs_check.getInt("num") > 0)) {
				// 有目标表的情况下
				if ("Y".equalsIgnoreCase(tableTask.getRebuildTarget())) {
					// 重建目标表:N不重建;Y重建',
					// 当目标数据库有目标表清空下，先drop目标表
					String drop_sql = "drop table "+ tableTask.getTargetTableOwner() + "."+ tableTask.getTargetTableName();
					st_target_create.execute(drop_sql);
					st_target_create.execute(sql_create);
				}
			} else {
				// 没有目标表的情况下直接创建
				try{
					st_target_create.execute(sql_create);
				}catch(SQLException e){
					e.printStackTrace();
				}
				
			}

			rs_check.close();
			st_target_create.close();
		
	}

	/**
	 * 清空目标表数据
	 * 
	 * @param targetConn
	 * @param tableTask
	 * @throws SQLException 
	 */
	public void truncateTableData(Connection targetConn, Task task,
			TableTask tableTask) throws SQLException {
		// 清除目标：1清除；2不清除
		if (null != task.getTruncatetgtdata() && 1 == task.getTruncatetgtdata()) {
			
				Statement target_create = targetConn.createStatement();
				String trucate_table = "truncate table "
						+ tableTask.getTargetTableOwner() + "."
						+ tableTask.getTargetTableName();
				logger.info("trucate_table:" + trucate_table);
				boolean flag = target_create.execute(trucate_table);
				logger.debug(flag + ":" + flag);
				target_create.close();
			
		}

	}
	
	@Override
	public Connection getDbConnection(String sourceTargetId) {
		Connection conn = null;
		ConnectionBroker connB = new ConnectionBroker();
		try {
			conn = connB.makeInformixConnection(sourceTargetId);
		} catch (Exception e) {
			e.printStackTrace();
		}
		return conn;
	}

	@SuppressWarnings("unchecked")
	public LinkedList prepareThread(String source_Owner) {
		return null;
	}


	@Override
	public int getThreadRowNum() {
		int threadRowNum = 500000;
		return threadRowNum;
	}
	
	 /**
	   * 在文件里面的最后加入两行数据
	   * 
	   * @param inFile
	   *          文件
	   * @param lineToBeInserted
	   *          要插入的数据
	   * @throws Exception
	   *           IO操作引发的异常
	   */
	  public static void insertStringInFile(File inFile, String[] lineToBeInserted)
	      throws Exception {
	    // 临时文件
	    File outFile = File.createTempFile("name", ".tmp");
	    // 输入
	    FileInputStream fis = new FileInputStream(inFile);
	    BufferedReader in = new BufferedReader(new InputStreamReader(fis));
	    // 输出
	    FileOutputStream fos = new FileOutputStream(outFile);
	    PrintWriter out = new PrintWriter(fos);
	    // 保存一行数据
	    String thisLine;
	    // 行号从1开始
	    int i = 1;
	    while (((thisLine = in.readLine()) != null)&&i<=62) {
	        
	      // 输出读取到的数据
	      out.println(thisLine);
	      // 行号增加
	      i++;
	    }
	  //   将追加的内容添加到文件
	    for(int j = 0;j<lineToBeInserted.length;j++){
	    	System.out.println(lineToBeInserted[j]);
	    	out.println(lineToBeInserted[j]);
	    	out.println("\n");
	    }
	    
	    out.flush();
	    out.close();
	    in.close();
	    // 删除原始文件
	    inFile.delete();
	    // 把临时文件改名为原文件名
	    outFile.renameTo(inFile);
	  }
	  
	  
	  public String[] getDatabasaMessage(Task task){
		  // lo_demo_on onsoctcp 172.16.1.202 lo_demo_on
		  
		    StringBuilder sb = new StringBuilder();
		    SourceTargetDefMapper stdm = (SourceTargetDefMapper)SpringUtil.getBean("sourceTargetDefMapper");
			SourceTargetDef std = stdm.selectByPrimaryKey(task.getSourceId());
			sb.append(std.getMachineName()).append("  ").append("onsoctcp").append("  ").append(std.getIpAddress()).append("  ").append(std.getPortNumber()) ;
		    std = stdm.selectByPrimaryKey(task.getTargetId());
		    StringBuilder  sb2 = new StringBuilder();
		    sb2.append(std.getMachineName()).append("  ").append("onsoctcp").append("  ").append(std.getIpAddress()).append("  ").append(std.getPortNumber()) ;
			return new String[]{sb.toString(),sb2.toString()};
	  }
}
