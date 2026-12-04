package com.informix.mask.informixtoinformix;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Date;
import java.util.LinkedList;
import java.util.List;

import org.apache.log4j.Logger;

import com.core.mask.DbToDbTask;
import com.core.mask.TableTaskManager;
import com.core.mask.TaskManager;
import com.core.pool.ThreadPool;
import com.core.utils.ConnectionBroker;
import com.core.utils.ContantsUtils;
import com.core.utils.DBUtils;
import com.core.utils.Helper;
import com.core.utils.StringUtils;
import com.core.utils.UbLogUtils;
import com.informix.mask.hload.dbtodb.HloadInformixtoInformixThread;
import com.informix.mask.unloadmaskload.InformixUnloadTask;
import com.informix.mask.uploadanddbload.InformixUnloadAndLoadInformixThread;
import com.informix.utils.InformixUtils;
import com.mysql.utils.MysqlUtils;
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

public class InformixtoInformixTask extends DbToDbTask{

	Logger logger = Logger.getLogger(InformixtoInformixTask.class);

	Task task = null;
	TableTask tableTask = null;
	ThreadPool pool = null;
	Users users = null;

	boolean isTaskRun = false; // 任务线程池
	boolean isTableTaskRun = false; // 表任务线程池
	String realPath = null;
	
	boolean startFlag=false;
	public InformixtoInformixTask(ThreadPool pool, Task task, Users users,String realPath,Boolean flag) {
		this.pool = pool;
		this.task = task;
		this.users = users;
		this.isTaskRun = true;
		this.realPath = realPath;
		this.startFlag=flag;
	}

	public InformixtoInformixTask(ThreadPool pool, Task task, TableTask tableTask,Users users,String realPath) {
		this.pool = pool;
		this.task = task;
		this.tableTask = tableTask;
		this.users = users;
		this.isTableTaskRun = true;
		this.realPath = realPath;

	}

	public int getThreadRowNum() {
		int threadRowNum = 500000;
		return threadRowNum;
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

	/**
	 * 创建目标表
	 * 
	 * @param targetConn
	 * @param tableTask
	 * @throws SQLException 
	 */
	public void createTargetTableByPara(Connection targetConn,
			TableTask tableTask) throws SQLException {
	
		//	Statement st_target_create = targetConn.createStatement();
		/*	String check_target_table = "select count(*) num from systables where owner='"+tableTask.getTargetTableOwner()+
										"' and tabname = '"+tableTask.getTargetTableName()+"'";*/
			
			
			String check_target_table = "select count(*)  from systables where owner='"+tableTask.getTargetTableOwner()+
			"' and tabname ='"+tableTask.getTargetTableName()+"'";
			String sql_create = tableTask.getCreateTableSql();	
			
			try{
			long count =	DBUtils.queryCount(check_target_table, targetConn);
			
			if(count>=1){
				logger.info(tableTask.getTargetTableOwner()+"."+tableTask.getTargetTableName()+"目标表已存在!!");
				if ("Y".equalsIgnoreCase(tableTask.getRebuildTarget())) {
					// 重建目标表:N不重建;Y重建',
					// 当目标数据库有目标表清空下，先drop目标表
					String drop_sql = "drop table "+ tableTask.getTargetTableOwner() + "."+ tableTask.getTargetTableName();
					
					DBUtils.executeSql(drop_sql, targetConn);
					DBUtils.executeSql(sql_create, targetConn);
					//st_target_create.execute(drop_sql);
					//st_target_create.execute(sql_create);
				}
			}else{
				logger.info(tableTask.getTargetTableOwner()+"."+tableTask.getTargetTableName()+"目标表不存在!!执行创建语句...");
				DBUtils.executeSql(sql_create, targetConn);
			}
				
			}catch(Exception e){
				logger.error(tableTask.getTargetTableOwner()+
						"."+tableTask.getTargetTableName()+"创建目标表异常信息："+e.getMessage());
			}
			
			
		/*	ResultSet rs_check = st_target_create.executeQuery(check_target_table);
			
			if (null != rs_check && rs_check.next()
					&& (rs_check.getInt("num") > 0)) {
				// 有目标表的情况下
				
			} else {
				// 没有目标表的情况下直接创建
				st_target_create.execute(sql_create);
			}

			rs_check.close();
			st_target_create.close();*/
		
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
		if (null != tableTask.getSubcategory() && "Y".equals(tableTask.getSubcategory())) {
			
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

	public void run() {

		// 1.初始化资源
		Connection sourceConn = getDbConnection(this.task.getSourceId());
		Connection targetConn = getDbConnection(this.task.getTargetId());
		TaskHis taskHis = null;
		
		// 2.得到脱敏或迁移表
		List<TableTask> list = null;
		if (isTaskRun) {
			if(startFlag){//重新执行
				list = super.getDisableTableTaskByTaskId(this.task.getId());
			}else{//执行(只执行失败的,但是第一次执行执行所有)
				list = super.getDisableAndFailTableTaskByTaskId(this.task.getId());
				if(null==list || list.size()==0){
					logger.info("全部任务已经执行成功!不再执行!");
					TaskManager.updateTaskStatus(this.task.getId(), 4);
					this.pool.destroyPool();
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
		
		long tabCount = 0L;
		String table_id = "" ;
		SourceTargetDefMapper source = (SourceTargetDefMapper) SpringUtil.getBean("sourceTargetDefMapper");
		SourceTargetDef sourceTargetDef = source.selectByPrimaryKey(this.task.getSourceId());
		//分页sql插入分页表
		TablePagingMapper tpm = (TablePagingMapper) SpringUtil.getBean("tablePagingMapper");
		tableTaskList:for (TableTask table : list) {
			//子集抽取，获取条件
			String condition = " WHERE 1 = 1 ";
			if(table.getExecuteCondition() != null && !"".equals(table.getExecuteCondition())){
				condition += "AND " + table.getExecuteCondition();
			}
			boolean tag=false;
			super.insertBranchHis(taskHis,table);//记录表任务  
			String isSysCount = table.getIsSysCount();
			//获取原表数据量
			try {
				if(null == sourceConn || sourceConn.isClosed()){
					logger.error(table.getTableOwner()+"."+table.getTableName()+"源连接为空!重新获取连接!");
					sourceConn = getDbConnection(this.task.getSourceId());
				}
				if(table.getExecuteCondition() != null && !"".equals(table.getExecuteCondition())){
					tabCount = InformixUtils.getSourceCountByCondition(table.getTableOwner(), table.getTableName(), sourceConn, condition);
				}else{
					tabCount = InformixUtils.getSourceCount(isSysCount, table.getTableOwner(), table.getTableName(), sourceConn);
				}
			} catch (SQLException e) {
				logger.error(table.getTableOwner()+"."+table.getTableName()+"获取原表数据异常::"+e.getMessage());
				TableTaskManager.updateFinishTableTask(table_id,5,"获取原表数据异常::"+e.getMessage(),users.getUserId());
				continue;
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
			
			//校验表空间
			try {
				String mark_str = ParamUtil.getParamValue("ROWNUM_MARK");
				long mark = (null==mark_str?0:Long.parseLong(mark_str));
				if(tabCount>=mark){//进行校验
					boolean compareSpace = Helper.compareSpace(table, task);
					if(!compareSpace){
						TableTask table_error = new TableTask();
						table_error.setTableId(table_id);
						table_error.setStartDate(new Date());
						table_error.setEndDate(new Date());
						table_error.setStatus(5);//8等待
						table_error.setRetmessage("表大小超过表空间的剩余容量!");
						TableTaskManager.updateTableTask(table_error);
						continue tableTaskList;
					}
				}
			} catch (Exception e) {
				logger.error("表空间校验失败!继续执行脱敏任务!"+e.getMessage());
			}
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
				//continue;
				Helper.insertTableErrorInf(task, table, "", "", "", 0,"创建目标表异常:"+e.getMessage());
			}
			try{
				// b.清空表数据(根据设置参数清空)
				this.truncateTableData(targetConn, this.task, table);
			}catch(SQLException e){
				logger.error(table.getTableOwner()+"."+table.getTableName()+"清除目标表异常::"+e.getMessage());
				TableTaskManager.updateFinishTableTask(table_id,5,"清除目标表异常::"+e.getMessage(),users.getUserId());
				Helper.insertTableErrorInf(task, table, "", "", "", 0,"清除目标表异常:"+e.getMessage());
				continue;
			}

			// c.选择具体业务方法
			String maskWay = table.getMaskWay();
			
			// 获取表名
			String tableName = table.getTableOwner() + "." + table.getTableName();
			boolean isTableNull = false;
			try{
				isTableNull	= isNull(sourceConn,tableName);
			}catch(Exception e){
				super.updateTableTaskStatusStartDateEndDate(table_id,StringUtils.getRetMessage("判断源表是否为空异常::"+e.getMessage(), 300),5);
				continue;
			}
			
			//if中为空表
			if(!isTableNull){
				super.updateTableTaskStatusStartDateEndDate(table_id,"retCode=9064;retMessage="+tableName+"数据量为空",4);
				//修改源数据量
				super.updateSourceCount(table_id);
				continue;
			}
			// 执行主体
			List<String> split_sql_list =null;
			
			
			try {
				// 删除分页线程记录
				super.deleteTablePagingByTableId(table.getTableId());
				logger.debug(table.getTableOwner()+"."+table.getTableName()+"分页类型:"+maskWay+"获取分页开始....");
				Long startTime = System.currentTimeMillis();
		
				if (ContantsUtils.MASK_WAY_PAGING.equalsIgnoreCase(maskWay)) { // 分页
					//子集抽取
					if(table.getExecuteCondition() != null && !"".equals(table.getExecuteCondition())){
						split_sql_list = InformixUtils.getPagingTableSQLByCondition(logger,table.getTableOwner(), table
								.getTableName(), super.getColumns(table
								.getTableId()), table.getSplitNumber(), sourceConn,tabCount,condition);	
					}else{
						split_sql_list = InformixUtils.getColNameByPagingSQL(logger,isSysCount,table.getTableOwner(), table
								.getTableName(), super.getColumns(table
										.getTableId()), table.getSplitNumber(), sourceConn,tabCount);	
					}
				}else if (ContantsUtils.MASK_WAY_BLOCK.equalsIgnoreCase(maskWay)) { // 分块
					//分块
				}else if(ContantsUtils.MASK_WAY_HLOAD.equalsIgnoreCase(maskWay)){//Hload方式脱敏
					tag =true;
					TablePaging tablePaging = new TablePaging();
					tablePaging.setId(UUIDUtil.getUUID());
					tablePaging.setSeq(1);
					tablePaging.setTableId(table.getTableId());
					tablePaging.setTaskId(task.getId());
					tablePaging.setPagingType(4);//2=脱敏sql   4hload方式脱敏
					tablePaging.setQuerysql(" ");
					tablePaging.setCreatedBy(this.users.getUserId());
					tablePaging.setStatus(0);// 默认设置状态：1执行中；2成功；3失败；
					tablePaging.setCreationDate(new Date());
					tablePaging.setLastUpdateDate(new Date());
					tpm.insert(tablePaging);
				}else if(ContantsUtils.MASK_WAY_DBLOAD.equalsIgnoreCase(maskWay)){
					tag =true;
					TablePaging tablePaging = new TablePaging();
					tablePaging.setId(UUIDUtil.getUUID());
					tablePaging.setSeq(1);
					tablePaging.setTableId(table.getTableId());
					tablePaging.setTaskId(task.getId());
					tablePaging.setPagingType(5);//2=脱敏sql   5 db load方式脱敏
					tablePaging.setQuerysql(" ");
					tablePaging.setCreatedBy(this.users.getUserId());
					tablePaging.setStatus(0);// 默认设置状态：1执行中；2成功；3失败；
					tablePaging.setCreationDate(new Date());
					tablePaging.setLastUpdateDate(new Date());
					tpm.insert(tablePaging);
				}		
					
				Long endTime = System.currentTimeMillis();
				logger.debug(table.getTableOwner()+"."+table.getTableName()+"分页类型:"+maskWay+"获取分页结束!用时:"+(endTime-startTime)/1000+"秒");
			} catch (SQLException e) {
				e.printStackTrace();
				TableTask table_failure = new TableTask();
				table_failure.setTableId(table.getTableId());
				table_failure.setEndDate(new Date());
				table_failure.setLastUpdatedBy(users.getUserId());
				table_failure.setLastUpdateDate(new Date());
				table_failure.setRetmessage("获取线程分割sql失败："+e.getMessage());
				table_failure.setStatus(5);// 5失败
				TableTaskManager.updateTableTask(table_failure);
				Helper.insertTableErrorInf(task, table, "", "", "", 0,"获取线程分割sql失败:"+e.getMessage());
				continue;
			}
			
			//判断行数是否为零，如果为零则跳过执行
			//if(table.getSourceCount()<=0){//行数
			if((null==split_sql_list || split_sql_list.size()<=0) && tag==false){//行数
				TableTask tableTask_end = new TableTask();
				tableTask_end.setStartDate(new Date());
				tableTask_end.setTableId(table.getTableId());
				tableTask_end.setStatus(4);// 4=成功
				tableTask_end.setEndDate(new Date());
				TableTaskManager.updateTableTask(tableTask_end);
				continue;
			}

		//	logger.info(table.getTableOwner()+"."+table.getTableName()+"分页sql数量::"+split_sql_list.size());
			
			if(split_sql_list!=null && split_sql_list.size()>=1){
				for(int i=0;i<split_sql_list.size();i++){
					if(this.pool.IS_POOL_STOP){
						break tableTaskList;
					}
					TablePaging tablePaging = new TablePaging();
					tablePaging.setId(UUIDUtil.getUUID());
					tablePaging.setSeq(i+1);
					tablePaging.setTableId(table.getTableId());
					tablePaging.setTaskId(task.getId());
					tablePaging.setPagingType(2);//2=脱敏sql
					tablePaging.setQuerysql(split_sql_list.get(i));
					tablePaging.setCreatedBy(this.users.getUserId());
					tablePaging.setStatus(0);// 默认设置状态：1执行中；2成功；3失败；
					tablePaging.setCreationDate(new Date());
					tablePaging.setLastUpdateDate(new Date());
					tpm.insert(tablePaging);
				}
			}
			
			this.run_table_task(table,sourceTargetDef.getFileCharset());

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

	/**
	 * 执行表任务
	 * @param tableTask
	 */
	public void run_table_task(TableTask tableTask,String getFileCharset) {

		    TablePagingMapper tpm = (TablePagingMapper) SpringUtil.getBean("tablePagingMapper");
		   // List<TablePaging> list = tpm.getTablePagingListByTableIdAndPagingType(tableTask.getTableId(),4);
		    Integer[] types = {2,4,5};
		    List<TablePaging> list = tpm.getTablePagingListByTableIdAndPagingTypes(tableTask.getTableId(),types);
		    
		    addTask:for (int i = 0; i < list.size(); i++) {
					TablePaging tablePaging =(TablePaging)list.get(i);
					
				//	this.pool.addExecuteTask(thread);			

					while(true){
						if(this.pool.IS_POOL_STOP){
							logger.info("任务终止，添加线程终止...");
							break addTask;
						}
						try {
							Thread.sleep(1000);
						} catch (InterruptedException e) {
							e.printStackTrace();
						}
						if(this.pool.taskQueue.size()<=ContantsUtils.QUEUE_SIZE){
							//System.out.println("==================:"+tablePaging.getPagingType().equals(4));
							if(tablePaging.getPagingType()==4){//4hload方式脱敏
								
								HloadInformixtoInformixThread thread = new HloadInformixtoInformixThread(0,pool,task,
										tableTask, task.getSourceId(), tableTask.getTableOwner(),
										tableTask.getTableName(),task.getTargetId(),
										tableTask.getTargetTableOwner(), tableTask.getTargetTableName(),
										null,
										null, isTaskRun,this.realPath,getFileCharset);
								
								this.pool.addExecuteTask(thread);
							}else if(tablePaging.getPagingType()==5){//5unload方式脱敏
								
								String oldSqlhostsPath =  ParamUtil.getParamValue("INFORMIX_SQLHOSTS");
								if(null == oldSqlhostsPath||"".equalsIgnoreCase(oldSqlhostsPath)){
									logger.info("请在系统参数中添加 INFORMIX_SQLHOSTS 参数，参数值是客户端sqlhosts文件的绝对路径,然后重新执行任务");
									TaskManager.updateTaskStatus(task.getId(), 5);//状态修改成失败
									TaskManager.updateTaskEndDate(task.getId(), new Date());//更新结束时间
									return;
								}
								logger.info("sqlhosts路径 :"+oldSqlhostsPath);
								File sqlhosts = new File(oldSqlhostsPath);
								//如果文件不存在则退出并提示安装客户端
								if(!sqlhosts.exists()){
									logger.info("请先安装 INFORMIX客户端,并确认INFORMIX_SQLHOSTS 参数值与安装客户端的sqlhosts文件路径相同,然后重新执行任务");
									TaskManager.updateTaskStatus(task.getId(), 5);//状态修改成失败
									TaskManager.updateTaskEndDate(task.getId(), new Date());//更新结束时间
									return;
								}
								
								//添加sqlhosts文件
								String [] lineToBeInserteds = getDatabasaMessage(this.task);
								try{
									 insertStringInFile(sqlhosts, lineToBeInserteds);
								} catch (Exception e) {
									logger.info("修改sqlhosts配置文件异常");
									TaskManager.updateTaskStatus(task.getId(), 5);//状态修改成失败
									TaskManager.updateTaskEndDate(this.task.getId(), new Date());//更新结束时间
								    e.printStackTrace();
								    return;
								}
								//添加sqlhosts结束
								
								InformixUnloadAndLoadInformixThread thread = new InformixUnloadAndLoadInformixThread(i,pool,task,
										tableTask, task.getSourceId(), tableTask.getTableOwner(),
										tableTask.getTableName(),task.getTargetId(),
										tableTask.getTargetTableOwner(), tableTask.getTargetTableName(),
										tablePaging.getQuerysql(),
										tablePaging.getId(), isTaskRun,this.realPath,getFileCharset);
								
								this.pool.addExecuteTask(thread);
							}else{
								InformixtoInformixThread thread = new InformixtoInformixThread(i,pool,task,
										tableTask, task.getSourceId(), tableTask.getTableOwner(),
										tableTask.getTableName(),task.getTargetId(),
										tableTask.getTargetTableOwner(), tableTask.getTargetTableName(),
										tablePaging.getQuerysql(),
										tablePaging.getId(), isTaskRun,this.realPath);

								this.pool.addExecuteTask(thread);
							}
							
							
							logger.info("INFORMIX:"+tableTask.getTableOwner()+"."+ tableTask.getTableName()+"线程"+i+"加入线程池..");
							break;
						}

						
					}
					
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
		boolean isNull =false;
		
		String isNullTableSql = "select count(*) from (select first 1 * from "+tableName+") t";
		try{
			long count = DBUtils.queryCount(isNullTableSql, conn);
			if(count>=1){
				isNull = true;
			}
		}catch(Exception e){
			e.printStackTrace();
			logger.error("retCode=9064;retMessage="+tableName+"判断表是否为空异常:"+e.getMessage());
			throw new Exception(e);
		}
		return isNull;
	}
	 public String[] getDatabasaMessage(Task task){
		 //  主机名               固定               ip          映射端口号 etc/services     客户端跟web应用 需要用同一个用户安装.  如果不是需要授权.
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
	  
}