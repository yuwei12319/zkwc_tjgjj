package com.sqlserver.mask.db2file;

import java.io.File;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Date;
import java.util.List;
import org.apache.log4j.Logger;
import com.core.mask.DbToFileTask;
import com.core.mask.TableTaskManager;
import com.core.mask.TaskManager;
import com.core.pool.ThreadPool;
import com.core.utils.ConnectionBroker;
import com.core.utils.ContantsUtils;
import com.core.utils.DBUtils;
import com.core.utils.FileUtils;
import com.core.utils.Helper;
import com.core.utils.UbLogUtils;
import com.sqlserver.utils.SqlserverUtils;
import com.zhhr.dao.SourceTargetDefMapper;
import com.zhhr.dao.TablePagingMapper;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.TablePaging;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.entity.TaskHis;
import com.zhhr.entity.Users;
import com.zhhr.util.SpringUtil;
import com.zhhr.util.UUIDUtil;

public class SqlserverToFileTask extends DbToFileTask {

	Logger logger = Logger.getLogger(SqlserverToFileTask.class);
	
	ThreadPool pool = null;
	Task task = null;
	TableTask tableTask = null;
	Users users = null;
	String realPath = null;
	Boolean flag ;  //区别是否二次执行
	boolean isTaskRun = false; // 任务线程池
	boolean isTableTaskRun = false; // 表任务线程池
	
	
	/**
	 * 添加一个无参构造函数
	 */
	public SqlserverToFileTask(){
		
	}
	
	/**
	 * 单表执行构造函数
	 * @param pool
	 * @param task
	 * @param tableTask
	 * @param users
	 * @param realPath
	 */
	public SqlserverToFileTask(ThreadPool pool,Task task, TableTask tableTask, Users users, String realPath){
		this.pool = pool;
		this.task = task;
		this.tableTask = tableTask;
		this.users = users;
		this.realPath = realPath;
		this.isTableTaskRun = true;
		
	}
	
	/**
	 * 主任务构造函数
	 * @param pool
	 * @param task
	 * @param users
	 * @param realPath
	 * @param flag
	 */
	public SqlserverToFileTask(ThreadPool pool, Task task, Users users,String realPath,Boolean flag){
		this.pool = pool;
		this.task = task;
		this.flag = flag;
		this.users = users;
		this.realPath = realPath;
		this.isTaskRun = true;
	}
	@Override
	public Connection getDbConnection(String sourceTargetId) {
		ConnectionBroker cb = new ConnectionBroker();
		Connection conn = null;
		try {
			conn = cb.makeSqlserverConnection(sourceTargetId);
		} catch (Exception e) {
			e.printStackTrace();
		}
		return conn;
	}
	
	public long getSourceCount(String IsSysCount,String tableOwner,String tableName,Connection sourceConn) throws SQLException{
		   String strQuery = "";
			
			if("Y".equals(IsSysCount)){
				strQuery = "select  sum(ROWS) from sys.partitions where object_id = (select object_id from sys.tables   where name ='"+tableName+"' and schema_id=(select schema_id from sys.schemas where name ='"+tableOwner+"'))";
	            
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
			TaskManager.updateTaskStatus(this.task.getId(), 4);
			this.pool.destroyPool();
			TaskManager.taskMap.remove(this.task.getId());
			return;
		}

		// 2.设置状态及开始时间,结束时间
		TaskHis taskHis = null;
		if (isTaskRun) {
			TaskManager.updateTaskStatus(this.task.getId(), 3);// 3=执行中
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

		String targetId= task.getTargetId();
		SourceTargetDef sot = getSourceOrTargetDef(targetId);
		
		// 2 根据任务的Attribute7获得是否生成建表语句的文件
		
		String isGenSql = this.task.getAttribute7();
		
		//3 根据任务的Attribute6获得是否合并文件
		
		String isMergeFile = this.task.getAttribute6();
		boolean isMerge = "Y".equals(isMergeFile)? true : false;
		
		//4是否生成头文件 y  有头     n 无头有列     t 无头无列
		String genHeader = sot.getFileHeader();
		boolean isgenHeader = "N".equals(genHeader)? true : false;
		
		//分隔符
		String separator =  sot.getFileSeparator();
		separator = FileUtils.getControlCharacterFileSeparator(separator);
		
		//文件后缀
		String fileSuffix = sot.getFileSuffix();
		
		//文件字符集
		String fileCharset= sot.getFileCharset();
		
		//5 sql 或者 头文件 或者数据文件的路径
		String absolutePath = "";
		Connection sourceConn = getDbConnection(this.task.getSourceId());
		
		//分页sql插入分页表
		TablePagingMapper tpm = (TablePagingMapper) SpringUtil.getBean("tablePagingMapper");
		
		tableTaskList:for (TableTask table : list) {
			super.insertBranchHis(taskHis, table);//插入表任务
			table_id = table.getTableId();
			
			//d.更新表任务状态，开始时间,清空结束时间
		
			TableTaskManager.updateNullTableTaskStartDate(table_id);//清空开始时间
			TableTaskManager.updateNullTableTaskEndDate(table_id);//清空结束时间
			// c.选择具体业务方法
			String maskWay = table.getMaskWay();
			
			String isSysCount = table.getIsSysCount();
			
			String tableName = "\"" + table.getTableOwner() + "\".\""	+ table.getTableName() + "\"";
			
			List<String> split_sql_list =null;
			
			String sql = table.getCreateTableSql();
			if(isMerge){
				//合并文件的路径为 c:/usr/databaseName/tableName
				absolutePath = table.getTargetTableOwner()+File.separator+table.getTableOwner() +File.separator+table.getTableName();
			}else{
				//不合并文件的路径为 c:/usr/databaseName/tableName/tableName
				absolutePath = table.getTargetTableOwner()+File.separator+table.getTableOwner()+ File.separator + table.getTableName() + File.separator + table.getTableName();
			}
			String dataFileAbsolutePath  = table.getTargetTableOwner()+File.separator+table.getTableOwner()+ File.separator + table.getTableName() ;
			if(isTaskRun){
				File f = new File(absolutePath);
				super.deleteHistoryFile(f);
			}
			
			logger.info("文件绝对路径"+absolutePath);
			//是否生成sql文件
			if(isGenSql != null && "Y".equals(isGenSql)){
				String sqlabsolutePath = absolutePath+".sql";
				FileUtils.saveFile(sqlabsolutePath, sql);
			}
			//是否生成头文件
			if("Y".equalsIgnoreCase(genHeader)){
				String headerAbsolutePath = "";
				if("".equals(fileSuffix.trim())){
					headerAbsolutePath =absolutePath+".header";
				}else{
					headerAbsolutePath = absolutePath+fileSuffix+".header";
				}
				
				String sb = super.getHeader(table, separator);
				FileUtils.saveFile(headerAbsolutePath, sb);
			}
			//子集抽取，获取条件
			String condition = " WHERE 1 = 1 ";
			if(table.getExecuteCondition() != null && !"".equals(table.getExecuteCondition())){
				condition += "AND " + table.getExecuteCondition();
			}
			boolean isHLOAD = false;
			try {
				if(null == sourceConn || sourceConn.isClosed()){
					logger.error(table.getTableOwner()+"."+table.getTableName()+"源连接为空!重新获取连接!");
					sourceConn = getDbConnection(this.task.getSourceId());
				}
				
				long sourceCount = 0l;
				if(table.getExecuteCondition() != null && !"".equals(table.getExecuteCondition())){
					sourceCount = SqlserverUtils.getSourceCountByCondition(table.getTableOwner(), table.getTableName(), sourceConn, condition);
				}else{
					sourceCount = SqlserverUtils.getSourceCount(isSysCount, table.getTableOwner(), table.getTableName(), sourceConn);
				}
				
				TableTask table_temp = new TableTask();
				table_temp.setTableId(table_id);
				table_temp.setRetmessage(" ");
				table_temp.setSourceCount(sourceCount);
				table_temp.setTargetCount(0l);
				table_temp.setStatus(8);//8等待
				TableTaskManager.updateTableTask(table_temp);
				
				
				logger.debug(table.getTableOwner()+"."+table.getTableName()+"分页类型:"+maskWay+"获取分页开始....");
				Long startTime = System.currentTimeMillis();
				
					if (ContantsUtils.MASK_WAY_PAGING.equalsIgnoreCase(maskWay)) { // 分页
						//子集抽取
						if(table.getExecuteCondition() != null && !"".equals(table.getExecuteCondition())){
							split_sql_list = SqlserverUtils.getPagingTableSQLByCondition(table.getTableOwner(), table
									.getTableName(), super.getColumns(table
									.getTableId()), table.getSplitNumber(), sourceConn,sourceCount,condition,table);	
						}else{
							split_sql_list = SqlserverUtils.getPagingTableSQL(isSysCount,table.getTableOwner(), table
										.getTableName(), super.getColumns(table
										.getTableId()), table.getSplitNumber(), sourceConn,sourceCount,table.getTableId());	
						}
					} else if (ContantsUtils.MASK_WAY_PARTITION.equalsIgnoreCase(maskWay)) { // 分区
		
					} else if (ContantsUtils.MASK_WAY_BLOCK.equalsIgnoreCase(maskWay)) { // 分块
						
					} else if (ContantsUtils.MASK_WAY_SHELL_TOOL.equalsIgnoreCase(maskWay)) { // shell工具
		
					} else if (ContantsUtils.MASK_WAY_HLOAD.equalsIgnoreCase(maskWay)) { // HLOAD
						isHLOAD = true;
						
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
				Helper.insertTableErrorInf(task, table, "", "", "", 0, "获取线程分割sql失败:"+e.getMessage());
				continue;
			}
			
			// 删除分页线程记录
			super.deleteTablePagingByTableId(table.getTableId());
			//判断行数是否为零，如果为零则跳过执行
			//if(table.getSourceCount()<=0){//行数
			logger.info(">>脱敏>>::"+(null==split_sql_list || split_sql_list.size()<=0));
			if(!isHLOAD){
				
				if(null==split_sql_list || split_sql_list.size()<=0){//行数
					String dataAbsolutePath = "";
					if("".equals(fileSuffix.trim())){
						dataAbsolutePath =absolutePath;
					}else{
						dataAbsolutePath = absolutePath+fileSuffix;
					}
					String sb="";
					if(genHeader.equalsIgnoreCase("N")){
						sb = super.getHeader(table, separator);
					}
					FileUtils.saveFile(dataAbsolutePath, sb);
					//生成一个空数据文件
					logger.error("retCode=9064;retMessage="+tableName+"数据量为空");
					TableTask tableTask_end = new TableTask();
					tableTask_end.setTableId(table.getTableId());
					tableTask_end.setStatus(4);// 4=成功
					tableTask_end.setStartDate(new Date());
					tableTask_end.setEndDate(new Date());
					tableTask_end.setRetmessage("retCode=9064;retMessage="+tableName+"数据量为空");
					TableTaskManager.updateTableTask(tableTask_end);
					continue;
				}
				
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
			}else{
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
			}

			
			
			this.run_table_task(table,separator,fileCharset,dataFileAbsolutePath,isgenHeader,isMergeFile);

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
			
		} catch (SQLException e) {
			e.printStackTrace();
		}

		this.pool.destroyPool();
	}
	/**
	 * 执行表任务
	 * @param tableTask
	 * @param sourceConn 
	 */
	public void run_table_task(TableTask tableTask,String separator,String fileCharset,String path,boolean whetherCreateColumnName,String isMergeFile) {


	    TablePagingMapper tpm = (TablePagingMapper) SpringUtil.getBean("tablePagingMapper");
//	    List<TablePaging> list = tpm.getTablePagingListByTableIdAndPagingType(tableTask.getTableId(),2);
	    Integer[] types = {2,4};
	    
	    List<TablePaging> list = tpm.getTablePagingListByTableIdAndPagingTypes(tableTask.getTableId(),types);
	    
	    //查询数据库字符集
		SourceTargetDefMapper source = (SourceTargetDefMapper) SpringUtil.getBean("sourceTargetDefMapper");
		SourceTargetDef t = source.selectByPrimaryKey(this.task.getTargetId());
		String fileSeparator = FileUtils.getFileSeparator(t.getFileSeparator());
		String header = t.getFileHeader();
		String fileSuffix = t.getFileSuffix();
		
		addTask:for (int i = 0; i < list.size(); i++) {
			TablePaging tablePaging =(TablePaging)list.get(i);
			File file = null;
			if(tablePaging.getPagingType()!=4){
				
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
					Helper.insertTableErrorInf(task, tableTask, "", "", "", 0, "创建目标文件异常:"+e.getMessage());
					return;
				}
				
			}
//				TablePaging tablePaging =(TablePaging)list.get(i);
				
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
						if(tablePaging.getPagingType()==4){
							HloadSqlserverToFileThread thread = new HloadSqlserverToFileThread(0,pool,task,
									tableTask, task.getSourceId(), tableTask.getTableOwner(),
									tableTask.getTableName(),task.getTargetId(),
									tableTask.getTargetTableOwner(), tableTask.getTargetTableName(),
									null,
									null, isTaskRun,this.realPath,fileCharset,fileSeparator,fileSuffix,header);
							this.pool.addExecuteTask(thread);
						}else{
							SqlserverToFileThread thread = new SqlserverToFileThread(i,pool,task,
									tableTask, task.getSourceId(), tableTask.getTableOwner(), tableTask.getTableName(),
									task.getTargetId(),
									tableTask.getTargetTableOwner(), tableTask
											.getTargetTableName(), tablePaging.getQuerysql(),
									tablePaging.getId(), isTaskRun,this.realPath,fileCharset,file,separator,whetherCreateColumnName);
							this.pool.addExecuteTask(thread);
						}
						logger.info("SQLSERVER :"+tableTask.getTableOwner()+"."+ tableTask.getTableName()+"库到文件线程"+i+"加入线程池..");
						break;
					}
	
					
				}
			
				
	
		}
	
	
	}



}
