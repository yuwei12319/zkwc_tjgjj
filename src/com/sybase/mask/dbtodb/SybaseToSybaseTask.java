package com.sybase.mask.dbtodb;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Date;
import java.util.LinkedList;
import java.util.List;

import org.apache.log4j.Log4jUtil;
import org.apache.log4j.Logger;

import com.core.mask.DbToDbTask;
import com.core.mask.TableTaskManager;
import com.core.mask.TaskManager;
import com.core.pool.ThreadPool;
import com.core.utils.ConnectionBroker;
import com.core.utils.ContantsUtils;
import com.core.utils.DBUtils;
import com.core.utils.Helper;
import com.core.utils.UbLogUtils;
import com.zhhr.dao.SourceTargetDefMapper;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.entity.TaskHis;
import com.zhhr.entity.Users;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.SpringUtil;



public class SybaseToSybaseTask extends DbToDbTask {

	Logger logger = Logger.getLogger(SybaseToSybaseTask.class);
	Logger task_logger = null;
	ThreadPool pool = null;
	Task task = null;
	TableTask tableTask = null;
	Users users = null;
	String realPath = null;
	Boolean flag ;  //区别是否二次执行
	boolean isTaskRun = false; // 任务线程池
	boolean isTableTaskRun = false; // 表任务线程池
	
	/**
	 * 单表执行构造函数
	 * @param pool
	 * @param task
	 * @param tableTask
	 * @param users
	 * @param realPath
	 */
	public SybaseToSybaseTask(ThreadPool pool,Task task, TableTask tableTask, Users users, String realPath){
		this.pool = pool;
		this.task = task;
		this.tableTask = tableTask;
		this.users = users;
		this.realPath = realPath;
		this.isTableTaskRun = true;
		task_logger = Log4jUtil.getLogger("TASK_"+this.task.getId());
	}
	
	/**
	 * 主任务构造函数
	 * @param pool
	 * @param task
	 * @param users
	 * @param realPath
	 * @param flag
	 */
	public SybaseToSybaseTask(ThreadPool pool, Task task, Users users,String realPath,Boolean flag){
		this.pool = pool;
		this.task = task;
		this.flag = flag;
		this.users = users;
		this.realPath = realPath;
		this.isTaskRun = true;
		task_logger = Log4jUtil.getLogger("TASK_"+this.task.getId());
	}
	
	@Override
	public Connection getDbConnection(String sourceTargetId) {
		ConnectionBroker cb = new ConnectionBroker();
		Connection conn = null;
		try {
			conn = cb.makeSybaseConnection(sourceTargetId);
		} catch (Exception e) {
			e.printStackTrace();
		}
		return conn;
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
		if (null != tableTask.getSubcategory() && "Y".equalsIgnoreCase(tableTask.getSubcategory())) {
			
				Statement target_create = targetConn.createStatement();
				String trucate_table = "truncate table "
						+ tableTask.getTargetTableOwner() + "."
						+ tableTask.getTargetTableName();
				logger.debug("trucate_table:" + trucate_table);
				task_logger.debug("trucate_table:" + trucate_table);
				boolean flag = target_create.execute(trucate_table);
				logger.debug(flag + ":" + flag);
				task_logger.debug(flag + ":" + flag);
				target_create.close();
				logger.info(tableTask.getTableOwner()+"."+tableTask.getTableName()+"清空目标表成功!");
				task_logger.info(tableTask.getTableOwner()+"."+tableTask.getTableName()+"清空目标表成功!");
		}else{
			logger.info(tableTask.getTableOwner()+"."+tableTask.getTableName()+"无需清空目标表!");
			task_logger.info(tableTask.getTableOwner()+"."+tableTask.getTableName()+"无需清空目标表!");
		}
	}

	/**
	 * 创建目标表
	 * 
	 * @param targetConn
	 * @param tableTask
	 * @throws SQLException 
	 */
	public void createTargetTableByPara(Connection targetConn, TableTask tableTask) throws SQLException {
			Statement st_target_create = targetConn.createStatement();
			//查询是否存在该表
			String check_target_table = "select count(1) num from sysobjects O INNER JOIN systabstats T  ON "+
										" O.id=T.id INNER JOIN sysusers U ON O.uid=U.uid and O.type = 'U' and U.suid>=1 " +
										" and U.name ='"+tableTask.getTargetTableOwner()+
										"' and O.name = '"+tableTask.getTargetTableName()+"'";
			ResultSet rs_check = st_target_create.executeQuery(check_target_table);
			String sql_create = tableTask.getCreateTableSql();
			
			if(null==sql_create){
				logger.error(tableTask.getTargetTableOwner()+"."+tableTask.getTargetTableName() +"建表语句获取为空!");
				task_logger.error(tableTask.getTargetTableOwner()+"."+tableTask.getTargetTableName() +"建表语句获取为空!");
				return;
			}
			if (null != rs_check && rs_check.next()
					&& (rs_check.getInt("num") > 0)) {
				// 有目标表的情况下
				if ("Y".equalsIgnoreCase(tableTask.getRebuildTarget())) {
					// 重建目标表:N不重建;Y重建',
					// 当目标数据库有目标表清空下，先drop目标表
					String drop_sql = "drop table "+ tableTask.getTargetTableOwner() + "."+ tableTask.getTargetTableName();
					st_target_create.execute(drop_sql);
					DBUtils.executeSql(sql_create, targetConn);
				} 
			}else{
				// 没有目标表的情况下直接创建
				DBUtils.executeSql(sql_create, targetConn);
			}
			rs_check.close();
			st_target_create.close();
	}
	
	/**
	 * 获取原表数量
	 * @param IsSysCount
	 * @param tableOwner
	 * @param tableName
	 * @param sourceConn
	 * @return
	 * @throws SQLException
	 */
	public long getSourceCount(String IsSysCount,String tableOwner,String tableName,Connection sourceConn) throws SQLException{
		   String strQuery = "";
			
			if("Y".equals(IsSysCount)){
				strQuery = "SELECT T.rowcnt NUM_ROWS FROM sysobjects O "+
					" INNER JOIN systabstats T ON O.id=T.id"+
					" INNER JOIN sysusers U ON O.uid=U.uid"+
					" AND O.type = 'U' AND U.suid>=1 AND "+
					" U.name ='"+tableOwner+"' AND O.name = '"+tableName+"' ";
	            
			}else{
				strQuery = "select count(1) from \""+tableOwner+"\".\""+tableName+"\"";
			}
			long total = DBUtils.queryCount(strQuery, sourceConn);
			return total;
	   }
	
	/**
	 * 负责创建脱敏线程
	 */
	public void run(){
		
		// zxs add 2017-06-20客户端配置文件添加目标信息
		String clientInterfacesPath = ParamUtil.getParamValue("SYBASE_CLIENT_PATH");
		clientInterfacesPath+="/sybase/interfaces";
		if(null == clientInterfacesPath||"".equalsIgnoreCase(clientInterfacesPath)){
			logger.info("请在系统参数中添加 SYBASE_CLIENT_PATH 参数，参数值是客户端的绝对路径,然后重新执行任务");
			task_logger.info("请在系统参数中添加 SYBASE_CLIENT_PATH 参数，参数值是客户端的绝对路径,然后重新执行任务");
			TaskManager.updateTaskStatus(task.getId(), 5);//状态修改成失败
			TaskManager.updateTaskEndDate(task.getId(), new Date());//更新结束时间
			return;
		}
		logger.info("interfaces路径 :"+clientInterfacesPath);
		task_logger.info("interfaces路径 :"+clientInterfacesPath);
		File sqlhosts = new File(clientInterfacesPath);
		//如果文件不存在则退出并提示安装客户端
		if(!sqlhosts.exists()){
			logger.info("请先安装 SYBASE客户端,并确认SYBASE_CLIENT_PATH 参数值与安装客户端的路径相同,然后重新执行任务");
			task_logger.info("请先安装 SYBASE客户端,并确认SYBASE_CLIENT_PATH 参数值与安装客户端的路径相同,然后重新执行任务");
			TaskManager.updateTaskStatus(task.getId(), 5);//状态修改成失败
			TaskManager.updateTaskEndDate(task.getId(), new Date());//更新结束时间
			return;
		}
		String [] lineToBeInserteds = getDatabasaMessage(this.task);
		try{
			 insertStringInFile(sqlhosts, lineToBeInserteds);
		} catch (Exception e) {
			logger.info("修改interfaces配置文件异常");
			task_logger.info("修改interfaces配置文件异常");
			TaskManager.updateTaskStatus(task.getId(), 5);//状态修改成失败
			TaskManager.updateTaskEndDate(this.task.getId(), new Date());//更新结束时间
		    e.printStackTrace();
		    return;
		}
		// zxs add 2017-06-20 end
		
		//1.获得 tableTask 的list
		List<TableTask> list = null;
		if (isTaskRun&&flag){
			list = super.getDisableTableTaskByTaskId(this.task.getId());
			}
		if(isTaskRun&&!flag){
			list = super.getDisableAndFailTableTaskByTaskId(this.task.getId());
			}
		if(isTableTaskRun){
			list = super.getTableTaskByTableId(this.tableTask.getTableId());
		}
		if(null==list || list.size()==0){
			logger.info("全部任务已经执行成功!不再执行!");
			task_logger.info("全部任务已经执行成功!不再执行!");
			TaskManager.updateTaskStatus(this.task.getId(), 4);
			this.pool.destroyPool();
			TaskManager.taskMap.remove(this.task.getId());
			return;
		}

		// 2.设置状态及开始时间,结束时间
		TaskHis taskHis = null;
		TaskManager.updateTaskStatus(this.task.getId(), 3);// 3=执行中
		if (isTaskRun) {
			TaskManager.updateTaskStartDate(this.task.getId(), new Date());
			TaskManager.updateNullTaskEndDate(this.task.getId());// 结束时间先置空
			taskHis = super.insertMainHis(this.task);//插入主任务历史记录	
		} 
		if(isTableTaskRun)  {
			TableTaskManager.updateTableTaskStatus(this.tableTask.getTableId(),3); // 3=执行中
			taskHis = super.insertMainHis(this.task);//插入主任务历史记录	
			TableTaskManager.updateNullTableTaskEndDate(this.tableTask.getTableId());//清空结束时间
		}
		
		String table_id = "" ;
		Connection sourceConn = getDbConnection(this.task.getSourceId());
		Connection targetConn = getDbConnection(this.task.getTargetId());
		// 3.执行主体
		for (TableTask table : list) {
			super.insertBranchHis(taskHis, table);//插入表任务	
			table_id = table.getTableId();
			//d.更新表任务状态，开始时间,清空结束时间
			TableTaskManager.updateNullTableTaskStartDate(table_id);//清空开始时间
			TableTaskManager.updateNullTableTaskEndDate(table_id);//清空结束时间

			String isSysCount = table.getIsSysCount();
			
			long sourceCount = 0l;
			try {
				if(null == sourceConn || sourceConn.isClosed()){
					logger.error(table.getTableOwner()+"."+table.getTableName()+"源连接为空!重新获取连接!");
					task_logger.error(table.getTableOwner()+"."+table.getTableName()+"源连接为空!重新获取连接!");
					sourceConn = getDbConnection(this.task.getSourceId());
				}
				sourceCount = this.getSourceCount(isSysCount, table.getTableOwner(), table.getTableName(), sourceConn);
			} catch (SQLException e) {
				e.printStackTrace();
				TableTask table_failure = new TableTask();
				table_failure.setTableId(table.getTableId());
				table_failure.setEndDate(new Date());
				table_failure.setLastUpdatedBy(users.getUserId());
				table_failure.setLastUpdateDate(new Date());
				table_failure.setRetmessage("获取原表数据失败!"+e.getMessage());
				table_failure.setStatus(5);// 5失败
				TableTaskManager.updateTableTask(table_failure);
				Helper.insertTableErrorInf(task, table, "", "", "", 0, "获取原表数据异常:"+e.getMessage());
				continue;
			}
			//更新源表数据量和状态
			TableTask table_temp = new TableTask();
			table_temp.setTableId(table_id);
			table_temp.setRetmessage(" ");
			table_temp.setSourceCount(sourceCount);
			table_temp.setTargetCount(0l);
			table_temp.setStatus(8);//8等待
			TableTaskManager.updateTableTask(table_temp);
			
			//是否创建目标表
			try {
				createTargetTableByPara(targetConn, table);
			} catch (SQLException e) {
				logger.error(table.getTableName()+"创建目标表失败!"+e.getMessage());
				task_logger.error(table.getTableName()+"创建目标表失败!"+e.getMessage());
				e.printStackTrace();
				TableTask table_failure = new TableTask();
				table_failure.setTableId(table.getTableId());
				table_failure.setEndDate(new Date());
				table_failure.setLastUpdatedBy(users.getUserId());
				table_failure.setLastUpdateDate(new Date());
				table_failure.setRetmessage("创建目标表失败 : "+e.getMessage());
				table_failure.setStatus(5);// 5失败
				TableTaskManager.updateTableTask(table_failure);
				Helper.insertTableErrorInf(task, table, "", "", "", 0, "创建目标表异常:"+e.getMessage());
				continue;
			}
			
			//是否删除目标表数据
			try {
				truncateTableData(targetConn, task, table);
			} catch (SQLException e) {
				logger.error(table.getTableName()+"删除目标表数据失败 !"+ e.getMessage());
				task_logger.error(table.getTableName()+"删除目标表数据失败 !"+ e.getMessage());
				e.printStackTrace();
				TableTask table_failure = new TableTask();
				table_failure.setTableId(table.getTableId());
				table_failure.setEndDate(new Date());
				table_failure.setLastUpdatedBy(users.getUserId());
				table_failure.setLastUpdateDate(new Date());
				table_failure.setRetmessage("删除目标表数据失败 : "+e.getMessage());
				table_failure.setStatus(5);// 5失败
				TableTaskManager.updateTableTask(table_failure);
				Helper.insertTableErrorInf(task, table, "", "", "", 0, "删除目标表数据异常:"+e.getMessage());
				continue;
			}
			//判断原表数据是否为空,如果为空,跳过
			if(sourceCount == 0){
				TableTask table_success = new TableTask();
				table_success.setTableId(table.getTableId());
				table_success.setEndDate(new Date());
				table_success.setLastUpdatedBy(users.getUserId());
				table_success.setLastUpdateDate(new Date());
				table_success.setStatus(4);// 4成功
				TableTaskManager.updateTableTask(table_success);
				continue;
			}
			
			//获取源和目标的对象
			SourceTargetDefMapper source = (SourceTargetDefMapper) SpringUtil.getBean("sourceTargetDefMapper");
			SourceTargetDef targetDef = source.selectByPrimaryKey(this.task.getTargetId());
			SourceTargetDef sourceDef = source.selectByPrimaryKey(this.task.getSourceId());
			
			SybaseToSybaseThread thread = new SybaseToSybaseThread(targetDef,sourceDef,table,realPath,this.task,sourceCount);
			
			while(true){
				if(this.pool.IS_POOL_STOP){
					logger.info("任务终止，添加线程终止...");
					task_logger.info("任务终止，添加线程终止...");
					break;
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
		}
		// 4.检查线程池状态(及任务结束修改状态)
		super.checkTaskState(this.pool, isTaskRun,this.task, isTableTaskRun, this.tableTask);
		//用户行为日志记录
		UbLogUtils.insertUbLog(users,isTableTaskRun?tableTask.getTableId():task.getId(),isTableTaskRun);
		super.updateHis(this.task,list);//结束时更新
		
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

		this.pool.destroyPool();
	}
	
	@Override
	public int getThreadRowNum() {
		return 0;
	}
	
	@SuppressWarnings("unchecked")
	@Override
	public LinkedList prepareThread(String sourceOwner) {
		return null;
	}
	 public String[] getDatabasaMessage(Task task){
		  // master tcp ether 172.16.1.209 5000
		    StringBuilder sb = new StringBuilder();
		    StringBuilder sb2 = new StringBuilder();
		    SourceTargetDefMapper stdm = (SourceTargetDefMapper)SpringUtil.getBean("sourceTargetDefMapper");
			SourceTargetDef std = stdm.selectByPrimaryKey(task.getTargetId());
			String serverName = std.getMachineName();
			sb.append("\t").append(std.getDatabaseName()).append("  ").append("tcp  ether").append("  ").append(std.getIpAddress()).append("  ").append(std.getPortNumber()) ;
			sb2.append("\t").append("query").append("  ").append("tcp  ether").append("  ").append(std.getIpAddress()).append("  ").append(std.getPortNumber()) ;
			return new String[]{serverName , sb.toString(),sb2.toString()};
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
	    FileOutputStream fos = new FileOutputStream(outFile,true);
	    PrintWriter out = new PrintWriter(fos);
	    //   将追加的内容添加到文件
	    for(int j = 0;j<lineToBeInserted.length;j++){
	    	System.out.println(lineToBeInserted[j]);
	    	out.println(lineToBeInserted[j]);
	    }
	    out.flush();
	    out.close();
	    in.close();
	    // 删除原始文件
	    inFile.delete();
	    // 把临时文件改名为原文件名
	    outFile.renameTo(inFile);
	  }
	  
}
