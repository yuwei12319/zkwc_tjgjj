package com.structure.oracle.mask; 

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedList;
import java.util.List;

import org.apache.commons.lang.StringUtils;
import org.apache.log4j.Logger;

import com.core.mask.DbStruMigFileTask;
import com.core.mask.TableTaskManager;
import com.core.mask.TaskManager;
import com.core.pool.ThreadPool;
import com.core.utils.FileUtils;
import com.core.utils.StringEncrypter;
import com.oracle.utils.OracleBroker;
import com.zhhr.dao.SourceTargetDefMapper;
import com.zhhr.dao.TaskMapper;
import com.zhhr.dao.TaskTabownerRelationMapper;
import com.zhhr.entity.DbStructure;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.entity.TaskHis;
import com.zhhr.entity.TaskTableSpaceReleation;
import com.zhhr.entity.TaskTabownerRelation;
import com.zhhr.entity.Users;
import com.zhhr.util.SpringUtil;
/**
 * oracle 库结构迁移到文件
 * 
 * @author liyang
 *
 */
public class OracleStruMigDmpTask extends DbStruMigFileTask {

	Logger logger = Logger.getLogger(OracleStruMigDmpTask.class);
	Connection sourceConn;
	Connection targetConn;
	DbStructure ds;
	List<TaskTableSpaceReleation> ttsmList ;
	List<TaskTabownerRelation> ttrList ;
	Statement stmt = null;
	int sourceTableOwnerN = 0;

	Task task = null;
	TableTask tableTask = null;
	ThreadPool pool = null;
	Users users = null;
	List rss = new ArrayList();

	boolean isTaskRun = false; // 任务线程池
	boolean isTableTaskRun = false; // 表任务线程池
	String realPath = null;
	
	boolean startFlag=true;//启动任务的开关,启动是执行除了成功之外的
	public OracleStruMigDmpTask(ThreadPool pool, Task task, DbStructure ds, Users users,String realPath,Boolean flag) {
		this.pool = pool;
		this.task = task;
		this.ds = ds;
		this.users = users;
		this.isTaskRun = true;
		this.isTableTaskRun = true;
		this.realPath = realPath;
//		this.startFlag=flag;
	}

//	public int getThreadRowNum() {
//		int threadRowNum = 500000;
//		return threadRowNum;
//	}

	@Override
	public Connection getDbConnection(String sourceTargetId) {
		OracleBroker ob = new OracleBroker();
		Connection conn = ob.getOracleConnById(sourceTargetId);
		return conn;
	}

	@SuppressWarnings("unchecked")
	public LinkedList prepareThread(String source_Owner) {

		return null;
	}
	
	@SuppressWarnings("deprecation")
	public void run() {
		int flag=0;
		try {	  
			if (isTaskRun) {
  				if(startFlag){//重新执行
//  					list = super.getDisableTableTaskByTaskId(this.task.getId());
  				}else{//执行(只执行失败的,但是第一次执行执行所有)
//  					list = super.getDisableAndFailTableTaskByTaskId(this.task.getId());
  					logger.info("全部任务已经执行成功!不再执行!");
  					TaskManager.updateTaskStatus(this.task.getId(), 4);
  					this.pool.destroyPool();
  					TaskManager.taskMap.remove(this.task.getId());
  					return;
  				}
			} else if(isTableTaskRun){
//  				list = super.getTableTaskByTableId(this.tableTask.getTableId());
  			}
  			
  			if (isTaskRun) {
  				// 更新主任务的状态
  				TaskManager.updateTaskStatus(this.task.getId(), 3);// 3=执行中
  				TaskManager.updateTaskStartDate(this.task.getId(), new Date());
  				TaskManager.updateNullTaskEndDate(this.task.getId());// 结束时间先置空
  				
  				TaskHis taskHis = super.insertMainHis(this.task);//插入主任务历史记录
  			}

  			//表用户list
  			TaskTabownerRelationMapper ttrm = (TaskTabownerRelationMapper)SpringUtil.getBean("taskTabownerRelationMapper");
  			ttrList = ttrm.getTaskTabownerRelationByTaskId(task.getAttribute1());
  			TaskTabownerRelation ttr = null;
  			//表用户字符串
  			String appUser = "";
  			if(ttrList!=null&&ttrList.size()>0){
  				for(int i=0;i<ttrList.size();i++){
  					ttr = (TaskTabownerRelation)ttrList.get(i);
  					if(i==ttrList.size()-1){
  						appUser = appUser+ttr.getSourceTabowner();
  					}else{
  						appUser = appUser+ttr.getSourceTabowner()+",";
  					}
  					
  				}
  				
  			}else{
  				logger.error("无导出导入用户！");
  				throw new Exception("无导出导入用户！");
  			}
  			
  			//1.初始化资源
  			StringEncrypter stringEncrypter = new StringEncrypter("DESede");
  			SourceTargetDefMapper stdm = (SourceTargetDefMapper)SpringUtil.getBean("sourceTargetDefMapper");
  			SourceTargetDef std = stdm.selectByPrimaryKey(task.getSourceId());
//  		String source_url = std.getUrl();
//  		String driName =  "oracle.jdbc.OracleDriver";  
  			//2.拼接导出语句
  			String dbUser = std.getDatabaseUser();//登陆源用户
  			String pass = std.getDatabasePassword();//登陆密码
  			String dbPassword = stringEncrypter.decrypt(pass);
//			String taskName=request.getParameter("taskName");
  			String ip = std.getIpAddress();
  			String port = String.valueOf(std.getPortNumber());
  			String serviceName = std.getDatabaseName();//数据库服务名
//  			String appUser = ttr.getSourceTabowner();
//			String client = request.getParameter("client");
//			String oracle_home_imp_select = request.getParameter("oracle_home_imp_select");
			
  			String path_exp = ds.getFilePath();
//			String path_dmp_imp = 
//			String path_log_imp = std.getFilePath();
//			String linux_cmd00 = null;
  			String cmd = null;
  			String linux_cmd = null;
  			String win_cmd = null;
  			String logName = null;
  			String fileName = ds.getFileName();
			
  			File file=new File((path_exp+fileName).replace("|", File.separator));
			
  			if(file.exists()){
  				logger.error("导出文件已存在!");
  				throw new Exception("导出文件已存在!");
  			}else{
  				String[] filenames = fileName.split(".dmp"); 
  				if(filenames.length>0){
  					fileName = filenames[0];
  				}
  				SimpleDateFormat dateTimeFormatter2 = new SimpleDateFormat("yyyyMMddHHmmssSSS");
  				logName=dateTimeFormatter2.format(new Date())+"_"+ip.replace(".","_")+"_"+fileName;
  				if(System.getProperty("os.name").toLowerCase().startsWith("win")){ 
  					win_cmd = "exp "+dbUser+"/\"\"\""+dbPassword+"\"\"\"@"+ip+":"+port+"/"+serviceName+" file=FILE_PATH owner=("+appUser+") rows=n compress=n statistics=none log=LOG_PATH ";
  					win_cmd = win_cmd.replace("FILE_PATH", path_exp+fileName+".dmp").replace("LOG_PATH", path_exp+logName+".log");//替换源文件目录与日志文件目录;
  				}else{
//  					linux_cmd00 = "source  /home/oracle/.bash_profile";
  					linux_cmd = "exp '"+dbUser+"/\""+dbPassword+"\"@"+ip+":"+port+"/"+serviceName+"' file=FILE_PATH owner=\"("+appUser+")\" rows=n compress=n statistics=none log=LOG_PATH ";
  					linux_cmd = linux_cmd.replace("FILE_PATH", path_exp+fileName+".dmp").replace("LOG_PATH", path_exp+logName+".log");//替换源文件目录与日志文件目录;
  				}
  				//保存任务到数据库
  				Runtime run = Runtime.getRuntime();
  				Process process = null;
//		        InputStream in = null; 
//		        BufferedReader read = null;
//		        String result = null;
		    	//判断操作类型
//		        logger.info("linux_cmd00:======"+linux_cmd00);
  				logger.info("linux_cmd:======"+linux_cmd);
  				logger.info("win_cmd:======"+win_cmd);
  				if(System.getProperty("os.name").toLowerCase().startsWith("win")){  
  					try{
  						process = run.exec("cmd.exe /k start " + win_cmd); 
  						//方案2：可实现，长时间等待
//		    			InputStream in = process.getErrorStream();
//		    			InputStreamReader inr = new InputStreamReader(in);
//		    			BufferedReader read = new BufferedReader(inr,4096);
//		    			String line = null;
//		    			while((line = read.readLine())!=null){
//		    				logger.info(read);
//		    			}
//		    			int exitVal = process.waitFor();
  						if(process != null){
  							process = null;
  						}
		    			// 4.检查线程池状态
  						while (true) {
  							logger.debug("检查任务状态");
  							logger.debug("任务缓冲队列:" + this.pool.taskQueue.size());
  							if (this.pool.taskQueue.isEmpty() || this.pool.IS_POOL_STOP) {
  								this.pool.pausableThreadPool.shutdown();
  								if (this.pool.pausableThreadPool.isTerminated()) {
  									File filewinexp = new File(path_exp+fileName+".dmp");
  									if(filewinexp.exists()){
  										TaskManager.updateTaskStatus(task.getId(), 4);
  										logger.info("<" + this.task.getTaskName()+ ">任务完成");
  					  				}else{
  					  					TaskManager.updateTaskStatus(task.getId(), 5);
  										logger.info("<" + this.task.getTaskName()+ ">任务失败");
  					  				}
  									if (isTaskRun) {
  										TaskManager.taskMap.remove(this.task.getId());
  									} else if(isTableTaskRun) {
  										TableTaskManager.tableTaskMap.remove(this.tableTask
		      									.getTableId());
  									}
  									break;
  								}
  							}
  							try {
  								Thread.sleep(3000);
  							} catch (InterruptedException e) {
  								e.printStackTrace();
  							}
  						}
  						TaskManager.updateTaskEndDate(this.task.getId(), new Date());// 结束时间
  						super.updateHis(this.task);//结束时更新
  					}catch(Exception e){
  						e.printStackTrace();
  						logger.error(e);
  						logger.info(dbUser+"-"+ds.getCreationDate()+"-"+ip+"-"+path_exp+fileName+"-导出失败");
  						process.getOutputStream().close();
  						process.getInputStream().close();
  						process.getErrorStream().close();
		    			
  						while (true) {
  							logger.debug("检查任务状态");
  							logger.debug("任务缓冲队列:" + this.pool.taskQueue.size());
  							if (this.pool.taskQueue.isEmpty() || this.pool.IS_POOL_STOP) {
  								this.pool.pausableThreadPool.shutdown();
  								if (this.pool.pausableThreadPool.isTerminated()) {
  									TaskManager.updateTaskStatus(task.getId(), 5);
  									logger.info("<" + this.task.getTaskName()+ ">任务失败");
  									if (isTaskRun) {
  										TaskManager.taskMap.remove(this.task.getId());
  									} else if(isTableTaskRun) {
  										TableTaskManager.tableTaskMap.remove(this.tableTask
		      									.getTableId());
  									}
  									break;
  								}
  							}
  							try {
  								Thread.sleep(3000);
  							} catch (InterruptedException e1) {
  								e1.printStackTrace();
  							}
  						}
  						TaskManager.updateTaskEndDate(this.task.getId(), new Date());// 结束时间
  						super.updateHis(this.task);//结束时更新
  					}
  				}else{
  					try{
//  						String[] cmdA= { "/bin/sh", "-c", linux_cmd00+";"+linux_cmd };  
//  						String[] cmdA= { "/bin/sh", "-c", linux_cmd };  
  						String[] cmdA= { "/home/com/app/product/11.2.0/dbhome/bin/sh", "-c", linux_cmd };
  						logger.info(cmdA[2]);
  						process =Runtime.getRuntime().exec(cmdA[2]);
  						InputStream in = process.getErrorStream();
  						InputStreamReader inr = new InputStreamReader(in);
  						BufferedReader read = new BufferedReader(inr,4096);
  						String line = null;
  						while((line = read.readLine())!=null){
  							logger.info(line);
  						}
  						int exitVal = process.waitFor();
  						if(process != null){
  							process = null;
  						}
		    			
  						// 4.检查线程池状态
  						while (true) {
  							logger.debug("检查任务状态");
  							logger.debug("任务缓冲队列:" + this.pool.taskQueue.size());
  							if (this.pool.taskQueue.isEmpty() || this.pool.IS_POOL_STOP) {
  								this.pool.pausableThreadPool.shutdown();
  								if (this.pool.pausableThreadPool.isTerminated()) {
  									File filelinuxexp = new File(path_exp+fileName+".dmp");
  									if(filelinuxexp.exists()){
  										TaskManager.updateTaskStatus(task.getId(), 4);
  										logger.info("<" + this.task.getTaskName()+ ">任务完成");
  					  				}else{
  					  					TaskManager.updateTaskStatus(task.getId(), 5);
  										logger.info("<" + this.task.getTaskName()+ ">任务失败");
  					  				}
  									
  									if (isTaskRun) {
  										TaskManager.taskMap.remove(this.task.getId());
  									} else if(isTableTaskRun) {
  										TableTaskManager.tableTaskMap.remove(this.tableTask
  		  									.getTableId());
  									}
  									break;
  								}
  							}
  							try {
  								Thread.sleep(3000);
  							} catch (InterruptedException e) {
  		  					e.printStackTrace();
  							}
  						}
  						TaskManager.updateTaskEndDate(this.task.getId(), new Date());// 结束时间
  						super.updateHis(this.task);//结束时更新
  					}catch(Exception e){
  						e.printStackTrace();
  						logger.error(e);
  						logger.info(dbUser+"-"+ds.getCreationDate()+"-"+ip+"-"+path_exp+fileName+"-导出失败");
  						process.getOutputStream().close();
  						process.getInputStream().close();
  						process.getErrorStream().close();
  					}
  				} 
  				
  					
  				logger.info(dbUser+"-"+ds.getCreationDate()+"-"+ip+"-"+path_exp+fileName+"-导出完成");

  			}
  		}catch (Exception e)
  		{
  			e.printStackTrace();
  			while (true) {
  				logger.debug("检查任务状态");
  				logger.debug("任务缓冲队列:" + this.pool.taskQueue.size());
  				if (this.pool.taskQueue.isEmpty() || this.pool.IS_POOL_STOP) {
  					this.pool.pausableThreadPool.shutdown();
  					if (this.pool.pausableThreadPool.isTerminated()) {
  						TaskManager.updateTaskStatus(task.getId(), 5);
  						logger.info("<" + this.task.getTaskName()+ ">任务失败");
  						if (isTaskRun) {
  							TaskManager.taskMap.remove(this.task.getId());
  						} else if(isTableTaskRun) {
  							TableTaskManager.tableTaskMap.remove(this.tableTask
  									.getTableId());
  						}
  						break;
  					}
  				}
  				try {
  					Thread.sleep(3000);
  				} catch (InterruptedException e1) {
  					e1.printStackTrace();
  				}
  			}
  			TaskManager.updateTaskEndDate(this.task.getId(), new Date());// 结束时间
  			super.updateHis(this.task);//结束时更新
  		}
  		logger.info("OracleStruMigFileTask.java:exited out run(): 导出库结构到文件结束"); 	  
	}

}
