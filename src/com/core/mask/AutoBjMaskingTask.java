package com.core.mask;

import java.io.File;
import java.sql.Connection;
import java.util.Date;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.apache.log4j.Logger;
import org.comet4j.core.CometContext;
import org.comet4j.core.CometEngine;
import com.core.mask.TableTaskManager;
import com.core.pool.ThreadPool;
import com.core.utils.ContantsUtils;
import com.core.utils.DBUtils;
import com.core.utils.Helper;
import com.oracle.utils.OracleBroker;
import com.zhhr.dao.BaseInfoMapper;
import com.zhhr.dao.TablePagingMapper;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.TablePaging;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.entity.Users;
import com.zhhr.entity_http.AutoDsdTask;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.SpringUtil;
/**
 * 
 * 自动导入，自动脱敏 
 * @author yuw
 *
 */
public class AutoBjMaskingTask extends AutoDbToFileTask {
	
	Logger logger = Logger.getLogger(AutoBjMaskingTask.class);
	Logger task_logger = null;
	ThreadPool pool = null;
	Task task = null;
	Users users = null;
	String realPath = null;
	AutoDsdTask autoTasks = null;
	
	boolean isTaskRun = false; // 任务线程池
	boolean flag=false;//启动任务的开关,重启为执行所有任务,启动是执行除了成功之外的
	
	boolean isTableTaskRun = false; // 表任务线程池
	TableTask tableTask  = null;
	
	/**
	 * 主任务用到的构造函数
	 * @param pool
	 * @param task
	 * @param users
	 * @param realPath
	 * @param flag
	 */
	public  AutoBjMaskingTask(ThreadPool pool, Task task, Users users,String realPath,Boolean flag,AutoDsdTask autoTasks){
		this.pool = pool;
		this.task = task;
		this.users = users;
		this.realPath = realPath;
		this.flag = flag;
		this.isTaskRun = true;
		this.autoTasks = autoTasks;
		//task_logger = Log4jUtil.getLogger("TASK_"+this.task.getId());
	}
	
	/**
	 * get  oracle connection
	 */
	@Override
	public Connection getDbConnection(String sourceTargetId) {
		OracleBroker ob = new OracleBroker();
		Connection conn = ob.getOracleConnById(sourceTargetId);
		return conn;
	}
	
	public  void run (){
		//--------------------------start---------------
		logger.info(" 自动导入，自动脱敏 ");
		Runnable thread = null;
		thread = new AutoBjMaskingThread(this.autoTasks,this.users,this.realPath);
		while(true){
			if(this.pool.IS_POOL_STOP){
				logger.info("任务终止，添加线程终止...");
				task_logger.info("任务终止，添加线程终止...");
			}
			try {
				Thread.sleep(1000);
			} catch (InterruptedException e) {
				e.printStackTrace();
			}
			if(this.pool.taskQueue.size()<=ContantsUtils.QUEUE_SIZE){
				this.pool.addExecuteTask(thread);
				break;
			}
		}
		//--------------------------end-----------------
		// 4.检查线程池状态(及任务结束修改状态)
		checkTaskState2(this.pool, isTaskRun,this.task, isTableTaskRun, this.tableTask);
		//用户行为日志记录
		//UbLogUtils.insertUbLog(users,isTableTaskRun?tableTask.getTableId():task.getId(),isTableTaskRun);
		// 5.回收资源
		this.pool.destroyPool();
		logger.info("自动脱敏执行完成！");
	}
	public void run_table_task(TableTask tableTask,String separator,String fileCharset,String path,boolean whetherCreateColumnName,
			String isMergeFile,String DBCharset,Task task,SourceTargetDef sot1,String filePath) {

	    TablePagingMapper tpm = (TablePagingMapper) SpringUtil.getBean("tablePagingMapper");
	    List<TablePaging> list = tpm.getTablePagingListByTableIdAndPagingType(tableTask.getTableId(),2);
	    
	    String bussineType = tableTask.getBussineType();
		String maskWay = tableTask.getMaskWay();
		String dataBase = sot1.getDataBase();
		
		StringBuffer partitioninfo = new StringBuffer();
		addTask:for (int i = 0; i < list.size(); i++) {
			File file = null;
			try {
				
					file = super.createPathAndFile(path,tableTask,i);
					
			} catch (Exception e) {
				TableTask table_failure = new TableTask();
				table_failure.setTableId(tableTask.getTableId());
				table_failure.setEndDate(new Date());
				table_failure.setLastUpdatedBy(users.getUserId());
				table_failure.setLastUpdateDate(new Date());
				table_failure.setRetmessage("创建目标文件异常 ："+e.getMessage());
				table_failure.setStatus(5);// 5失败
				TableTaskManager.updateTableTask(table_failure);
				Helper.insertTableErrorInf(task, tableTask,"", "", "", 0, "创建目标文件异常:"+e.getMessage());
				return;
			}
			TablePaging tablePaging =(TablePaging)list.get(i);
			
			Map<String, List<String>> partition = tableTask.getPartition();
			if(ContantsUtils.MASK_WAY_PARTITION.equalsIgnoreCase(tableTask.getMaskWay()) && partition != null){
				Set<String> keySet = partition.keySet();
				Iterator<String> iterator = keySet.iterator();
				while(iterator.hasNext()){
					String key = iterator.next();
					List<String> list2 = partition.get(key);
					partitioninfo.append("分区："+key+"，文件：");
					for(int y = 0;y < list2.size();y++){
						String sql = list2.get(y).trim();
						String sql2 = tablePaging.getQuerysql().trim();
						if(sql.equals(sql2)){
							
								partitioninfo.append((tableTask.getTableName()+"_"+i)+",");
							
							
						}
					}
				}
			}
			partitioninfo.append("&&&");
			
			Runnable thread = null;
			

			//thread = new AutoBjMaskingThread(null);
		
			
			while(true){
				if(this.pool.IS_POOL_STOP){
					logger.info("任务终止，添加线程终止...");
					task_logger.info("任务终止，添加线程终止...");
					break addTask;
				}
				try {
					Thread.sleep(1000);
				} catch (InterruptedException e) {
					e.printStackTrace();
				}
				if(this.pool.taskQueue.size()<=ContantsUtils.QUEUE_SIZE){
					this.pool.addExecuteTask(thread);
					logger.info("ORACLE:"+tableTask.getTableOwner()+"."+ tableTask.getTableName()+"库到文件线程"+i+"加入线程池..");
					task_logger.info("ORACLE:"+tableTask.getTableOwner()+"."+ tableTask.getTableName()+"库到文件线程"+i+"加入线程池..");
					break;
				}
			}
			
			/*生成分区信息
			if(partitioninfo != null && partitioninfo.length() > 0 && "N".equals(isMergeFile)){
				FileUtils.saveFile(path+File.separator+tableTask.getTableName()+".part", partitioninfo.toString());
			}
			*/
		}
	}
	
	/**
	 * 判断源表是否为空
	 * 空则返回false 
	 * 非空则返回 true
	 * @param conn
	 * @param tableName
	 * @return
	 */
	public boolean isNull(Connection conn,String tableName)throws Exception{
		//String isNullTableSql = "select * from (select t.*,rownum rn from " +tableName+" t) where rn = 1";
		//logger.info("旧的"+tableName+"判断源表是否为空SQL==:"+isNullTableSql);
		String isNullTableSql = "select count(*) from "+tableName +" where rownum=1";
		logger.info("新的"+tableName+"判断源表是否为空SQL==:"+isNullTableSql);
		task_logger.info("新的"+tableName+"判断源表是否为空SQL==:"+isNullTableSql);
		try{
			long count = DBUtils.queryCount(isNullTableSql, conn);
			if(count>=1){
				return true;
			}
		}catch(Exception e){
			e.printStackTrace();
			logger.error("retCode=9064;retMessage="+tableName+"判断表是否为空异常:",e);
			task_logger.error("retCode=9064;retMessage="+tableName+"判断表是否为空异常:",e);
			throw new Exception(e);
		}
		return false;
	}
	
	
	/**
	 * 检查任务状态
	 * @param pool
	 * @param isTaskRun
	 * @param task
	 * @param isTableTaskRun
	 * @param tableTask
	 */
	public void checkTaskState2(ThreadPool pool,boolean isTaskRun,Task task,boolean isTableTaskRun,TableTask tableTask){
		//TODO 检查任务状态(任务结束后修改状态)
		while (true) {
			logger.debug("检查任务状态");
			logger.debug("任务缓冲队列:" + pool.taskQueue.size());
			if ((pool.taskQueue.isEmpty() && pool.pausableThreadPool.getQueue().isEmpty()) || pool.IS_POOL_STOP) {
				pool.pausableThreadPool.shutdown();
				if (pool.pausableThreadPool.isTerminated()) {
					//this.updateTableTaskStatus(task);
					//this.updateTaskStatus(task);
				
					//logger.info("<" + task.getTaskName()+ ">任务完成!");
					logger.info("共计执行线程="+pool.pausableThreadPool.getCompletedTaskCount());
					if (isTaskRun) {
						//this.updateTaskStatus(task);
						if(pool.IS_POOL_STOP){
						//	TaskManager.updateTaskStatus(task.getId(), 7);
						}
						//TaskManager.taskMap.remove(task.getId());
						//TaskManager.updateTaskEndDate(task.getId(), new Date());//主任务执行完，增加结束时间
					} else if(isTableTaskRun) {
						if(pool.IS_POOL_STOP){
						//	TableTaskManager.updateTableTaskStatus(tableTask.getTableId(),7);
						}
						//TableTaskManager.tableTaskMap.remove(tableTask.getTableId());
					}
					//注册监听器
					try {
						String ASYN_REFRESH_CHANNEL = "asynRefreshListener";
						CometEngine engine = CometContext.getInstance().getEngine();
						if(engine!=null){
							engine.sendToAll(ASYN_REFRESH_CHANNEL, true);	
						}
					
					} catch (Exception e) {
						// TODO Auto-generated catch block
						e.printStackTrace();
					}
					break;
				}
			}
			try {
				Thread.sleep(1000);
			} catch (InterruptedException e) {
				e.printStackTrace();
			}
		}
		
	}

	/**
	 * ORACLE load方式库到文件
	 * 
	 * @param task 主任务
	 * @param table 表任务
	 * @param tableName 表名称
	 * @param absolutePath 文件绝对路径,不带后缀
	 * @param isMerge 是否合并
	 * @param genHeader  y  有头     n 无头有列     t 无头无列
	 * @param separator  分隔符
	 * @param fileSuffix 后缀名
	 * @param fileCharset 字符集
	 * @param sot 目标文件对象
	 */
//	private void run_table_task_exp(Task task, TableTask table, String tableName, String absolutePath,boolean isMerge,
//			String genHeader, String separator, String fileSuffix,
//			String fileCharset, SourceTargetDef sot) {
//		String cols = super.getColumns(table.getTableId());
//		// load方式
//		OracleToFileExpLoadThread expThread = new OracleToFileExpLoadThread(
//				task, table, tableName, absolutePath, isMerge, genHeader,
//				separator, fileSuffix, fileCharset, cols, realPath, sot);
//		
//		while (true) {
//			if (this.pool.IS_POOL_STOP) {
//				logger.info("任务终止，添加线程终止...");
//				task_logger.info("任务终止，添加线程终止...");
//				break;
//			}
//			try {
//				Thread.sleep(1000);
//			} catch (InterruptedException e) {
//				e.printStackTrace();
//			}
//			if (this.pool.taskQueue.size() <= ContantsUtils.QUEUE_SIZE) {
//				this.pool.addExecuteTask(expThread);
//				logger.info("DB2:" + table.getTableOwner() + "."+ table.getTableName() + "库到文件线程加入线程池..");
//				task_logger.info("DB2:" + table.getTableOwner() + "."+ table.getTableName() + "库到文件线程加入线程池..");
//				break;
//			}
//		}
//	}	
	/**
	 * MS脱敏模式--去掉where字符
	 * @param saMapStr
	 * @return
	 */
//	public String getDropWhere(String saMapStr){
//		saMapStr = " "+saMapStr+" ";
//		String wordReg = " (?i)where ";//用(?i)来忽略大小写  
//		StringBuffer sb = new StringBuffer();  
//		Matcher matcher = Pattern.compile(wordReg).matcher(saMapStr);  
//		while(matcher.find()){  
//			 matcher.appendReplacement(sb, " ");//保证原文的大小写没有发生变化  
//			 matcher.appendTail(sb);  
//			 saMapStr = sb.toString();  
//		}
//		return saMapStr;
//	}
}
