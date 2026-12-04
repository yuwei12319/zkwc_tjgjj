package com.as400.mask.dbtofile;

import com.as400.utils.As400Broker;
import com.as400.utils.As400Helper;
import com.core.mask.DbToFileTask;
import com.core.mask.TableTaskManager;
import com.core.mask.TaskManager;
import com.core.pool.ThreadPool;
import com.core.utils.ContantsUtils;
import com.core.utils.FileUtils;
import com.core.utils.Helper;
import com.core.utils.UbLogUtils;
import com.db2.utils.Db2Helper;
import com.zhhr.dao.SourceTargetDefMapper;
import com.zhhr.dao.TablePagingMapper;
import com.zhhr.entity.*;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.SpringUtil;
import com.zhhr.util.UUIDUtil;
import org.apache.log4j.Logger;

import java.io.File;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Date;
import java.util.List;

public class As400toFileDsdTask extends DbToFileTask{

	Logger logger = Logger.getLogger(As400toFileDsdTask.class);

	Task task = null;
	TableTask tableTask = null;
	ThreadPool pool = null;
	Users users = null;

	boolean isTaskRun = false; // 任务线程池
	boolean isTableTaskRun = false; // 表任务线程池
	String realPath = null;

	boolean startFlag=false;//启动任务的开关,重启为执行所有任务,启动是执行除了成功之外的
	public As400toFileDsdTask(ThreadPool pool, Task task, Users users, String realPath, Boolean flag) {
		this.pool = pool;
		this.task = task;
		this.users = users;
		this.isTaskRun = true;
		this.realPath = realPath;
		this.startFlag=flag;
	}

	public As400toFileDsdTask(ThreadPool pool, Task task, TableTask tableTask, Users users, String realPath) {
		this.pool = pool;
		this.task = task;
		this.tableTask = tableTask;
		this.users = users;
		this.isTableTaskRun = true;
		this.realPath = realPath;

	}


	@Override
	public Connection getDbConnection(String sourceTargetId) {
		As400Broker ob = new As400Broker();
		Connection conn = ob.getAs400ConnById(sourceTargetId);
		return conn;
	}

	public void run() {

		TaskHis taskHis = null;
		// 1.初始化资源
		Connection sourceConn = getDbConnection(this.task.getSourceId());
		String isGenSql = this.task.getAttribute7();
		String isMergeFile = this.task.getAttribute6();
		boolean isMerge = isMergeFile.equals("Y")? true : false;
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
		} else if(isTableTaskRun){
			list = super.getTableTaskByTableId(this.tableTask.getTableId());
		}

		// 3.设置状态及开始时间,结束时间
		if (isTaskRun) {
			TaskManager.updateTaskStatus(this.task.getId(), 3);// 3=执行中
			logger.info("<"+this.task.getTaskName()+"> 开始执行");
			TaskManager.updateTaskStartDate(this.task.getId(), new Date());
			TaskManager.updateNullTaskEndDate(this.task.getId());// 结束时间先置空
			
			taskHis = super.insertMainHis(this.task);//插入主任务历史记录

		} else if(isTableTaskRun) {
			//TaskManager.updateTaskStatus(this.task.getId(), 3);//主任务也设置同步为执行中	
			taskHis = super.insertMainHis(this.task);//插入主任务历史记录
			logger.info("<"+this.tableTask.getTableName()+"> 开始执行");
		}
		
		long tabCount = 0L;
		String table_id = "" ;
		
		String absolutePath = "";
		
		tableTaskList:for (TableTask table : list) {
			super.insertBranchHis(taskHis, table);//插入表任务	
			String isSysCount = table.getIsSysCount();
			table_id = table.getTableId();
			//获取原表数据量
			try {
				if(null == sourceConn || sourceConn.isClosed()){
					logger.error(table.getTableOwner()+"."+table.getTableName()+"源连接为空!重新获取连接!");
					sourceConn = getDbConnection(this.task.getSourceId());
				}
				
				if(table.getExecuteCondition() != null && !"".equals((table.getExecuteCondition()).trim())){
					tabCount = As400Helper.getSourceCountByCondition(table.getTableOwner(), table.getTableName(), sourceConn,table.getExecuteCondition());
				}else{
					tabCount = As400Helper.getSourceCount(isSysCount, table.getTableOwner(), table.getTableName(), sourceConn);
				}
				
				//tabCount = As400Helper.getSourceCount(isSysCount, table.getTableOwner(), table.getTableName(), sourceConn);
			} catch (SQLException e) {
				logger.error(table.getTableOwner()+"."+table.getTableName()+"获取原表数据异常::"+e.getMessage());
				TableTaskManager.updateFinishTableTask(table_id,5,"获取原表数据异常::"+e.getMessage(),users.getUserId());
				Helper.insertTableErrorInf(task, table, "", "", "", 0, "获取原表数据异常:"+e.getMessage());
				continue;
			}
			
		
			//d.更新表任务状态，开始时间,清空结束时间
			TableTask table_temp = new TableTask();
			table_temp.setTableId(table_id);
			table_temp.setRetmessage(" ");
			table_temp.setSourceCount(tabCount);
			table_temp.setTargetCount(0L);
			//table_temp.setStatus(8);//8等待
			//TableTaskManager.updateTableTask(table_temp);
			TableTaskManager.updateNullTableTaskStartDate(table_id);//清空开始时间
			TableTaskManager.updateNullTableTaskEndDate(table_id);//清空结束时间
			
			
			if(0 == tabCount){
				table_temp.setStatus(4);//4=成功	
				table_temp.setStartDate(new Date());
				table_temp.setEndDate(new Date());
				TableTaskManager.updateTableTask(table_temp);
				logger.info(table.getTableOwner()+"."+table.getTableName()+"数据量为空 ！");
				continue;
			}else{
				logger.info(table.getTableOwner()+"."+table.getTableName()+"数据量为=:"+tabCount);
				table_temp.setStatus(8);//8等待
				table_temp.setSourceCount(tabCount);
				TableTaskManager.updateTableTask(table_temp);
			}
			
			
			//创建目标文件
		//	File file = super.createMaskFile(table);
			
			

			// c.选择具体业务方法
			String maskWay = table.getMaskWay();
			
			// e.执行主体
			List<String> split_sql_list =null;
			String sql = table.getCreateTableSql();
			if(isMerge){
					//合并文件的路径为 c:/usr/databaseName/tableName
					absolutePath = table.getTargetTableOwner()+File.separator+table.getTableOwner() +File.separator+table.getTableName();
				
			}else{
				//不合并文件的路径为 c:/usr/databaseName/tableName/tableName
				absolutePath = table.getTargetTableOwner()+File.separator+table.getTableOwner()+ File.separator + table.getTableName() + File.separator + table.getTableName();
			}
			
			
			if(isTaskRun){
				File f = new File(absolutePath);
				super.deleteHistoryFile(f);
			}
			
			logger.info("文件绝对路径"+absolutePath);
			//是否生成sql文件
			if(isGenSql != null && "Y".equals(isGenSql)){
				
			//	FileUtils.mkDir(absolutePath);
				
				String sqlabsolutePath = absolutePath+".sql";
				FileUtils.saveFile(sqlabsolutePath, sql);
			}
			
			try {
				logger.debug(table.getTableOwner()+"."+table.getTableName()+"分页类型:"+maskWay+"获取分页开始....");
				Long startTime = System.currentTimeMillis();
				
				String executeCondition = table.getExecuteCondition();
				//获取分页sql
				if (ContantsUtils.MASK_WAY_PAGING.equalsIgnoreCase(maskWay)) { // 分页
					
					if(null != executeCondition && !"".equals(executeCondition)){
						
						executeCondition=" where  1=1 and "+executeCondition;
						split_sql_list = As400Helper.getPagingTableSQLCondition(isSysCount,table.getTableOwner(), table
								.getTableName(), super.getDsdColumns(table
								.getTableId()), table.getSplitNumber(), sourceConn,tabCount,executeCondition);	
					}else{
						split_sql_list=As400Helper.getPagingTableSQL(isSysCount, table.getTableOwner(), table.getTableName(), super.getDsdColumns(table
								.getTableId()), table.getSplitNumber(), sourceConn,tabCount);
						
					}
					
				}else if (ContantsUtils.MASK_WAY_BLOCK.equalsIgnoreCase(maskWay)) { // 分块
//					System.out.println("=in MASK_WAY_BLOCK==");
					
					if(null != executeCondition && !"".equals(executeCondition)){
						
						executeCondition=" where  1=1 and "+executeCondition;
						
						split_sql_list=Db2Helper.getBlockPagingSQLByCondition(table.getTableOwner(), table.getTableName(),super.getDsdColumns(table
								.getTableId()),table.getSplitNumber(),sourceConn,tabCount,executeCondition);
					}else{
						split_sql_list=Db2Helper.getBlockPagingSQL(isSysCount,table.getTableOwner(), table.getTableName(),super.getDsdColumns(table
								.getTableId()),table.getSplitNumber(),sourceConn,tabCount);
						
					}
					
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
			if(null==split_sql_list || split_sql_list.size()<=0){//行数
				TableTask tableTask_end = new TableTask();
				tableTask_end.setTableId(table.getTableId());
				tableTask_end.setStatus(4);// 4=成功
				tableTask_end.setStartDate(new Date());
				tableTask_end.setEndDate(new Date());
				TableTaskManager.updateTableTask(tableTask_end);
				continue;
			}

			//分页sql插入分页表
			TablePagingMapper tpm = (TablePagingMapper) SpringUtil.getBean("tablePagingMapper");
			for(int i=0;i<split_sql_list.size();i++){
				if(this.pool.IS_POOL_STOP){
					break tableTaskList;
				}
				try{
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
				//	logger.info(split_sql_list.get(i)+"完成");
				}catch(Exception e){
					e.printStackTrace();
				}
			}
			logger.info("--开始run_table_task----");
			this.run_table_task(table,null,absolutePath);

		}

		// 4.检查线程池状态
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
		
		
		String HLJNX = ParamUtil.getParamValue("HLJNX");//黑龙江农信个别表分页数过大会报数据库连接异常。重跑的时候将分页数调小即可。
		
		//再次执行一遍失败的
		if(null != HLJNX && "Y".equals(HLJNX.trim())){
			fail_run();
		}

	}

	
	public void fail_run() {

		
		this.pool = new ThreadPool(task.getThreadCount());
		TaskManager.taskMap.put(task.getId(),this.pool);
		
		TaskHis taskHis = null;
		// 1.初始化资源
		Connection sourceConn = getDbConnection(this.task.getSourceId());

		String isGenSql = this.task.getAttribute7();
		String isMergeFile = this.task.getAttribute6();
		boolean isMerge = isMergeFile.equals("Y")? true : false;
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
		} else if(isTableTaskRun){
			list = super.getTableTaskByTableId(this.tableTask.getTableId());
		}

		// 3.设置状态及开始时间,结束时间
		if (isTaskRun) {
			TaskManager.updateTaskStatus(this.task.getId(), 3);// 3=执行中
			logger.info("<"+this.task.getTaskName()+"> 开始执行");
			TaskManager.updateTaskStartDate(this.task.getId(), new Date());
			TaskManager.updateNullTaskEndDate(this.task.getId());// 结束时间先置空
			
			taskHis = super.insertMainHis(this.task);//插入主任务历史记录

		} else if(isTableTaskRun) {
			TaskManager.updateTaskStatus(this.task.getId(), 3);//主任务也设置同步为执行中	
			taskHis = super.insertMainHis(this.task);//插入主任务历史记录
			logger.info("<"+this.tableTask.getTableName()+"> 开始执行");
		}
		
		long tabCount = 0L;
		String table_id = "" ;
		
		String absolutePath = "";
		
		tableTaskList:for (TableTask table : list) {
			table.setSplitNumber(1000L);
			table.setSubmitNumber(500L);
			super.insertBranchHis(taskHis, table);//插入表任务	
			String isSysCount = table.getIsSysCount();
			//获取原表数据量
			try {
				if(null == sourceConn || sourceConn.isClosed()){
					logger.error(table.getTableOwner()+"."+table.getTableName()+"源连接为空!重新获取连接!");
					sourceConn = getDbConnection(this.task.getSourceId());
				}
				tabCount = As400Helper.getSourceCount(isSysCount, table.getTableOwner(), table.getTableName(), sourceConn);
			} catch (SQLException e) {
				logger.error(table.getTableOwner()+"."+table.getTableName()+"获取原表数据异常::"+e.getMessage());
				TableTaskManager.updateFinishTableTask(table_id,5,"获取原表数据异常::"+e.getMessage(),users.getUserId());
				Helper.insertTableErrorInf(task, table, "", "", "", 0, "获取原表数据异常:"+e.getMessage());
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
			
			//创建目标文件
		//	File file = super.createMaskFile(table);
			
			

			// c.选择具体业务方法
			String maskWay = table.getMaskWay();
			
			// e.执行主体
			List<String> split_sql_list =null;
			String sql = table.getCreateTableSql();
			if(isMerge){
					//合并文件的路径为 c:/usr/databaseName/tableName
					absolutePath = table.getTargetTableOwner()+File.separator+table.getTableOwner() +File.separator+table.getTableName();
				
			}else{
				//不合并文件的路径为 c:/usr/databaseName/tableName/tableName
				absolutePath = table.getTargetTableOwner()+File.separator+table.getTableOwner()+ File.separator + table.getTableName() + File.separator + table.getTableName();
			}
			
			
			if(isTaskRun){
				File f = new File(absolutePath);
				super.deleteHistoryFile(f);
			}
			
			logger.info("文件绝对路径"+absolutePath);
			//是否生成sql文件
			if(isGenSql != null && "Y".equals(isGenSql)){
				
			//	FileUtils.mkDir(absolutePath);
				
				String sqlabsolutePath = absolutePath+".sql";
				FileUtils.saveFile(sqlabsolutePath, sql);
			}
			
			try {
				logger.debug(table.getTableOwner()+"."+table.getTableName()+"分页类型:"+maskWay+"获取分页开始....");
				Long startTime = System.currentTimeMillis();
				//获取分页sql
				if (ContantsUtils.MASK_WAY_PAGING.equalsIgnoreCase(maskWay)) { // 分页
					
				//	if(null != table.getExecuteCondition() && "".equals(table.getExecuteCondition())){
				//		String executeCondition = table.getExecuteCondition();
				//		split_sql_list = As400Helper.getPagingTableSQLCondition(isSysCount,table.getTableOwner(), table
				//				.getTableName(), super.getColumns(table
				//				.getTableId()), table.getSplitNumber(), sourceConn,tabCount,executeCondition);	
				//	}else{
						split_sql_list=As400Helper.getPagingTableSQL(isSysCount, table.getTableOwner(), table.getTableName(), super.getDsdColumns(table
								.getTableId()), table.getSplitNumber(), sourceConn,tabCount);
						
				//	}
					
				}else if (ContantsUtils.MASK_WAY_BLOCK.equalsIgnoreCase(maskWay)) { // 分块
//					System.out.println("=in MASK_WAY_BLOCK==");
					split_sql_list=Db2Helper.getBlockPagingSQL(isSysCount,table.getTableOwner(), table.getTableName(),super.getDsdColumns(table
							.getTableId()),table.getSplitNumber(),sourceConn,tabCount);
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
			if(null==split_sql_list || split_sql_list.size()<=0){//行数
				TableTask tableTask_end = new TableTask();
				tableTask_end.setTableId(table.getTableId());
				tableTask_end.setStatus(4);// 4=成功
				tableTask_end.setStartDate(new Date());
				tableTask_end.setEndDate(new Date());
				TableTaskManager.updateTableTask(tableTask_end);
				continue;
			}

			//分页sql插入分页表
			TablePagingMapper tpm = (TablePagingMapper) SpringUtil.getBean("tablePagingMapper");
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
			
			this.run_table_task(table,null,absolutePath);

		}

		// 4.检查线程池状态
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
	 */
	public void run_table_task(TableTask tableTask,File file,String dataFileAbsolutePath) {
			logger.info("----run_table_task----");
		    TablePagingMapper tpm = (TablePagingMapper) SpringUtil.getBean("tablePagingMapper");
		    List<TablePaging> list = tpm.getTablePagingListByTableIdAndPagingType(tableTask.getTableId(),2);
		    //查询数据库字符集
			SourceTargetDefMapper source = (SourceTargetDefMapper) SpringUtil.getBean("sourceTargetDefMapper");
		//	SourceTargetDef sourceDef = source.selectByPrimaryKey(this.task.getSourceId());
			SourceTargetDef targetDef = source.selectByPrimaryKey(this.task.getTargetId());
			String fileSeparator = FileUtils.getFileSeparator(targetDef.getFileSeparator());
			String fileCharacter=targetDef.getFileCharset();
			//是否创建头文件
			super.writeHeaderFile(targetDef,tableTask);
			addTask:for (int i = 0; i < list.size(); i++) {
					TablePaging tablePaging =(TablePaging)list.get(i);
					
					try {
						file = super.createPathAndFile(dataFileAbsolutePath,tableTask,i);
						logger.info(">>dataFileAbsolutePath=:"+dataFileAbsolutePath);
					} catch (Exception e1) {
						// TODO Auto-generated catch block
						TableTask table_failure = new TableTask();
						table_failure.setTableId(tableTask.getTableId());
						table_failure.setEndDate(new Date());
						table_failure.setLastUpdatedBy(users.getUserId());
						table_failure.setLastUpdateDate(new Date());
						table_failure.setRetmessage("创建目标文件异常 ："+e1.getMessage());
						table_failure.setStatus(5);// 5失败
						TableTaskManager.updateTableTask(table_failure);
						Helper.insertTableErrorInf(task, tableTask,"", "", "", 0, "创建目标文件异常:"+e1.getMessage());
						return;
					}
					
					As400ToFileThread thread = new As400ToFileThread(i,pool,task,
							tableTask, task.getSourceId(), tableTask.getTableOwner(), tableTask.getTableName(),
							task.getTargetId(),
							tableTask.getTargetTableOwner(), tableTask
									.getTargetTableName(), tablePaging.getQuerysql(),
							tablePaging.getId(), isTaskRun,this.realPath,fileCharacter,file,fileSeparator);
					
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
							this.pool.addExecuteTask(thread);
							logger.info("AS400:"+tableTask.getTableOwner()+"."+ tableTask.getTableName()+"线程"+i+"加入线程池..");
							break;
						}
					}
			}
	}
}