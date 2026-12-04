package com.oracle.mask.oracle2file;

import java.io.File;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Date;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.apache.log4j.Logger;

import com.core.mask.DbToFileMsTask;
import com.core.mask.MsTableTaskManager;
import com.core.mask.TableTaskManager;
import com.core.mask.TaskManager;
import com.core.pool.ThreadPool;
import com.core.utils.ContantsUtils;
import com.core.utils.DBUtils;
import com.core.utils.FileUtils;
import com.core.utils.Helper;
import com.core.utils.ShellUtils;
import com.core.utils.StringUtils;
import com.core.utils.UbLogUtils;
import com.oracle.utils.OracleBroker;
import com.oracle.utils.OracleHelper;
import com.zhhr.dao.SourceTargetDefMapper;
import com.zhhr.dao.TablePagingMapper;
import com.zhhr.dao.TableTaskMapper;
import com.zhhr.dao.TaskMapper;
import com.zhhr.entity.MsTableTask;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.TablePaging;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.entity.TaskHis;
import com.zhhr.entity.Users;
import com.zhhr.util.SpringUtil;
import com.zhhr.util.TaskHisUtil;
import com.zhhr.util.UUIDUtil;
/**
 * oracle  to file 
 * 一个分页一个线程一个文件
 * @author zhangxiaoshan
 *
 */
public class OracleToFileMsTask extends DbToFileMsTask {
	
	Logger logger = Logger.getLogger(OracleToFileMsTask.class);
	
	ThreadPool pool = null;
	Task task = null;
	Users users = null;
	String realPath = null;
	
	boolean isTaskRun = false; // 任务线程池
	boolean flag=false;//启动任务的开关,重启为执行所有任务,启动是执行除了成功之外的
	
	boolean isTableTaskRun = false; // 表任务线程池
	TableTask tableTask  = null;
//	MsTableTask msTableTask  = null;
	
	
	/**
	 * 无参构造函数
	 */
	public  OracleToFileMsTask(){
	}
	
	
	/**
	 * 主任务用到的构造函数
	 * @param pool
	 * @param task
	 * @param users
	 * @param realPath
	 * @param flag
	 */
	public  OracleToFileMsTask(ThreadPool pool, Task task, Users users,String realPath,Boolean flag){
		this.pool = pool;
		this.task = task;
		this.users = users;
		this.realPath = realPath;
		this.flag = flag;//执行成功失败标识
		this.isTaskRun = true;//是否主任务执行
	}
	/**
	 * 单表执行脱敏任务用到的构造函数
	 * @param pool
	 * @param task
	 * @param tableTask
	 * @param users
	 * @param realPath
	 */
	public  OracleToFileMsTask(ThreadPool pool, Task task, TableTask tableTask, Users users, String realPath){
		this.pool = pool;
		this.task = task;
		this.tableTask = tableTask;
		this.users = users;
		this.isTableTaskRun = true;//表任务执行
		this.realPath = realPath;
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
		//1.获得 tableTask 的list
		List<TableTask> list = null;
		if (isTaskRun&&flag){//通过taskid得到没有禁用任务表list
			list = super.getDisableTableTaskByTaskId(this.task.getId());
		}
		if(isTaskRun&&!flag){//通过taskid得到没有禁用并且失败的任务表list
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
		TaskManager.updateTaskStatus(this.task.getId(), 3);// 3=执行中
		if (isTaskRun) {
			TaskManager.updateTaskStartDate(this.task.getId(), new Date());
			TaskManager.updateNullTaskEndDate(this.task.getId());// 结束时间先置空
			taskHis = super.insertMainHis(this.task);//插入主任务历史记录	
		} else if(isTableTaskRun)  {
			TableTaskManager.updateTableTaskStatus(this.tableTask.getTableId(),3); // 3=执行中
			TableTaskManager.updateNullTableTaskEndDate(this.tableTask.getTableId());//清空结束时间
			taskHis = super.insertMainHis(this.task);//插入主任务历史记录	
		}
		
		String table_id = "" ;

		String targetId= task.getTargetId();
		SourceTargetDef sot = getSourceOrTargetDef(targetId);
		
		// 2 根据任务的Attribute7获得是否生成建表语句的文件
		
		String isGenSql = this.task.getAttribute7();
		
		//3 根据任务的Attribute6获得是否合并文件
		
		String isMergeFile = this.task.getAttribute6();
		boolean isMerge = isMergeFile.equals("Y")? true : false;
		
		//4是否生成头文件 y  有头     n 无头有列     t 无头无列
		String genHeader = sot.getFileHeader();
		boolean isgenHeader = genHeader.equals("N")? true : false;
		
		//分隔符
		String separator =  sot.getFileSeparator();
		separator = FileUtils.getControlCharacterFileSeparator(separator);
		
		//文件后缀
		String fileSuffix = sot.getFileSuffix();
		
		//文件字符集
		String fileCharset= sot.getFileCharset();
		
		//5 sql 或者 头文件 或者数据文件的路径
		String absolutePath = "";
		String absoluteParentPath = "";
		Connection sourceConn = getDbConnection(this.task.getSourceId());
		tableTaskList:for (TableTask table : list) {
			super.insertBranchHis(taskHis, table);//插入表任务
			table_id = table.getTableId();
			
			//d.更新表任务状态，开始时间,清空结束时间
		
			TableTaskManager.updateNullTableTaskStartDate(table_id);//清空开始时间
			TableTaskManager.updateNullTableTaskEndDate(table_id);//清空结束时间
			// c.选择具体业务方法
			String maskWay = table.getMaskWay();
			
			String isSysCount = table.getIsSysCount();
			
			String tableName = "\"" + table.getTableName() + "\"";
			String tableOwner = "\"" + table.getTableOwner() + "\"";
			logger.info("任务["+this.task.getTaskName()+"]>>>>>>>>>>创建清除目标表结束,脱敏任务开始...判断表是否为空表["+tableName+"]开始!");
			boolean isTableNull = false;
			try{
				isTableNull = isNull(sourceConn,tableOwner,tableName);
				
			}catch(Exception e){
				TableTask table_failure = new TableTask();
				table_failure.setTableId(table.getTableId());
				table_failure.setEndDate(new Date());
				table_failure.setLastUpdatedBy(users.getUserId());
				table_failure.setLastUpdateDate(new Date());
				table_failure.setRetmessage(StringUtils.getRetMessage("判断源表是否为空异常::"+e.getMessage(), 300));
				table_failure.setStatus(5);// 5失败
				TableTaskManager.updateTableTask(table_failure);
				Helper.insertTableErrorInf(task, table,"", "", "", 0, StringUtils.getRetMessage("判断源表是否为空异常::"+e.getMessage(), 300));
				continue;
			}
			
			logger.info("任务["+this.task.getTaskName()+"]>>>>>>>>>>判断表是否为空表["+tableName+"]结束!结果[false为空!]:"+isTableNull);
			
			List<String> split_sql_list =null;
			
			String sql = table.getCreateTableSql();
			if(isMerge){
				//合并文件的路径为 c:/usr/databaseName/tableName
				absolutePath = table.getTargetTableOwner()+File.separator+(this.task.getTaskName())+"HDMS"+ File.separator+table.getTableOwner()+ File.separator + table.getTableName()+ File.separator;
				absoluteParentPath = table.getTargetTableOwner()+File.separator+(this.task.getTaskName())+"HDMS"+ File.separator;
//				absolutePath = table.getTargetTableOwner()+File.separator+(this.task.getTaskName())+File.separator;
			}else{
				//不合并文件的路径为 c:/usr/databaseName/tableName/tableName
				absolutePath = table.getTargetTableOwner()+File.separator+(this.task.getTaskName())+"HDMS"+ File.separator+(this.task.getTaskName())+"HDMS"+ File.separator
						+table.getTableOwner()+ File.separator + table.getTableName()+ File.separator + table.getTableName();
				absoluteParentPath = table.getTargetTableOwner()+File.separator+(this.task.getTaskName())+"HDMS"+ File.separator;
//				absolutePath = table.getTargetTableOwner()+File.separator+(this.task.getTaskName())+File.separator+ table.getTableName() + File.separator + table.getTableName();
			}
//			String dataFileAbsolutePath  = table.getTargetTableOwner()+File.separator+table.getTableOwner()+ File.separator + table.getTableName() ;
			String dataFileAbsolutePathMs  = table.getTargetTableOwner()+File.separator+(this.task.getTaskName())+"HDMS"+ File.separator+table.getTableOwner()+ File.separator + table.getTableName()+ File.separator;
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
			
			try {
				long sourceCount = 0;
				if(table.getExecuteCondition() != null && !"".equals(table.getExecuteCondition())){
					sourceCount = OracleHelper.getSourceCountByCondition(table.getTableOwner(), table.getTableName(), sourceConn,condition);
				}else{
					sourceCount = OracleHelper.getSourceCount(isSysCount, table.getTableOwner(), table.getTableName(), sourceConn);
				}
				
				TableTask table_temp = new TableTask();
				table_temp.setTableId(table_id);
				table_temp.setRetmessage(" ");
				table_temp.setSourceCount(sourceCount);
				table_temp.setTargetCount(0l);
				table_temp.setStatus(8);//8等待
				TableTaskManager.updateTableTask(table_temp);
				
				if(maskWay.equals("6")){
					logger.info("============ maskWay=6 进入 export-load 模式===================");
					table.setStatus(table.getStatus());
					this.run_table_task_exp(task,table,tableName,absolutePath,isMerge,genHeader,separator,fileSuffix,fileCharset,sot);
					continue;
				}
				
				logger.info(table.getTableOwner()+"."+table.getTableName()+"分页类型:"+maskWay+"获取分页开始....");
				Long startTime = System.currentTimeMillis();
				if((sourceCount<=table.getSplitNumber())&&sourceCount!=0){
					split_sql_list= new ArrayList<String>();
					if(table.getExecuteCondition() != null && !"".equals(table.getExecuteCondition())){
						split_sql_list.add("select "+super.getColumns(table.getTableId())+" from \""+table.getTableOwner()+"\".\""+table.getTableName()+"\"" + condition);
					}else{
						split_sql_list.add("select "+super.getColumns(table.getTableId())+" from \""+table.getTableOwner()+"\".\""+table.getTableName()+"\"");
					}
				}else{
					if (ContantsUtils.MASK_WAY_PAGING.equalsIgnoreCase(maskWay)) { // 分页
						if(table.getExecuteCondition() != null && !"".equals(table.getExecuteCondition())){
							split_sql_list = OracleHelper.getPagingTableSQLByConditionMs(table.getTableOwner(), table.getTableName(), super.getColumns(table
									.getTableId()), table.getSplitNumber(), sourceConn,sourceCount,condition);	
						}else{
							split_sql_list = OracleHelper.getPagingTableSQL(table,isSysCount,table.getTableOwner(), table
									.getTableName(), super.getColumns(table
									.getTableId()), table.getSplitNumber(), sourceConn,sourceCount);	
						}
					} else if (ContantsUtils.MASK_WAY_PARTITION.equalsIgnoreCase(maskWay)) { // 分区
						if(table.getExecuteCondition() != null && !"".equals(table.getExecuteCondition())){
							split_sql_list= OracleHelper.getPartitionsTableSQLByConditionMs(table.getTableOwner(), table.getTableName(), super.getColumns(table
									.getTableId()), table.getSplitNumber(), sourceConn,condition,table);
						}else{
							split_sql_list= OracleHelper.getPartitionsTableSQL(table.getTableOwner(), table.getTableName(), super.getColumns(table
									.getTableId()), table.getSplitNumber(), sourceConn,table);
						}
					} else if (ContantsUtils.MASK_WAY_BLOCK.equalsIgnoreCase(maskWay)) { // 分块
						if(table.getExecuteCondition() != null && !"".equals(table.getExecuteCondition())){
							split_sql_list=OracleHelper.getBigTabSplitSQLByCondition(isSysCount,table.getTableOwner(), table.getTableName(),super.getColumns(table
									.getTableId()),table.getSplitNumber(),sourceConn,sourceCount,condition);
						}else{
							split_sql_list=OracleHelper.getBigTabSplitSQL(isSysCount,table.getTableOwner(), table.getTableName(),super.getColumns(table
									.getTableId()),table.getSplitNumber(),sourceConn,sourceCount);
						}
					} else if (ContantsUtils.MASK_WAY_SHELL_TOOL
							.equalsIgnoreCase(maskWay)) { // shell工具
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
				Helper.insertTableErrorInf(task, table,"", "", "", 0, "获取线程分割sql异常:"+e.getMessage());
				continue;
			}

			// 删除分页线程记录
			super.deleteTablePagingByTableId(table.getTableId());
			//判断行数是否为零，如果为零则生成空表
			//分页sql插入分页表
			TablePagingMapper tpm = (TablePagingMapper) SpringUtil.getBean("tablePagingMapper");
			
			for(int i=0;i<split_sql_list.size();i++){
				if(this.pool.IS_POOL_STOP){
					break tableTaskList;
				}
				String pagesql = split_sql_list.get(i);
				//子集抽取
				if(table.getExecuteCondition() != null && !"".equals(table.getExecuteCondition().trim())){
					pagesql = "select "+super.getColumnsDisable(table.getTableId())+" from (" + split_sql_list.get(i) + ") where " + table.getExecuteCondition();
				}else {
					pagesql = "select "+super.getColumnsDisable(table.getTableId())+" from (" + split_sql_list.get(i) + ") ";
				}
				logger.info("库到文件分页SQL："+pagesql);
				TablePaging tablePaging = new TablePaging();
				tablePaging.setId(UUIDUtil.getUUID());
				tablePaging.setSeq(i+1);
				tablePaging.setTableId(table.getTableId());
				tablePaging.setTaskId(task.getId());
				tablePaging.setPagingType(2);//2=脱敏sql
				tablePaging.setQuerysql(pagesql);
				tablePaging.setCreatedBy(this.users.getUserId());
				tablePaging.setStatus(0);// 默认设置状态：1执行中；2成功；3失败；
				tablePaging.setCreationDate(new Date());
				tablePaging.setLastUpdateDate(new Date());
				tpm.insert(tablePaging);
			}
			
			String mstable_id = "" ;
			//获得msTableTask 的list
			List<MsTableTask> mlist = null;
			if (isTaskRun&&flag){
				mlist = super.getMsTableTaskByTaskAndTable(this.task.getId(),table.getSourceId(),table.getTargetTableOwner(),table.getTableOwner(),table.getTableName());
			}
			if(isTaskRun&&!flag){
				mlist = super.getMsTableTaskByTaskAndTable(this.task.getId(),table.getSourceId(),table.getTargetTableOwner(),table.getTableOwner(),table.getTableName());
			}
			if(isTableTaskRun){
				mlist = super.getMsTableTaskByTaskAndTable(table.getTaskId(),table.getSourceId(),table.getTargetTableOwner(),table.getTableOwner(),table.getTableName());
			}
			//5 sql 或者 头文件 或者数据文件的路径
			String absolutePathMs = "";
			msTableTaskList:for (MsTableTask mstable : mlist) {
				//插入表任务
				super.insertBranchHis(taskHis, mstable);
				mstable_id = mstable.getTableId();
				//d.更新表任务状态，开始时间,清空结束时间
				MsTableTaskManager.updateNullTableTaskStartDate(mstable_id);//清空开始时间
				MsTableTaskManager.updateNullTableTaskEndDate(mstable_id);//清空结束时间
				// c.选择具体业务方法
				String maskMsWay = mstable.getMaskWay();
				
				String isSysMsCount = mstable.getIsSysCount();
				
				String msTableName = "\""	+ mstable.getTableName() + "\"";
				String mstableOwner = "\"" + mstable.getTableOwner() + "\"";
				logger.info("任务["+this.task.getTaskName()+"]>>>>>>>>>>创建清除目标表结束,脱敏任务开始...判断表是否为空表["+msTableName+"]开始!");
				boolean isMsTableNull = false;
				
				try{
					isMsTableNull	 = isNull(sourceConn,mstableOwner,msTableName);
				}catch(Exception e){
					MsTableTask table_failure = new MsTableTask();
					table_failure.setTableId(mstable.getTableId());
					table_failure.setEndDate(new Date());
					table_failure.setLastUpdatedBy(users.getUserId());
					table_failure.setLastUpdateDate(new Date());
					table_failure.setRetmessage(StringUtils.getRetMessage("判断源表是否为空异常::"+e.getMessage(), 300));
					table_failure.setStatus(5);// 5失败
					MsTableTaskManager.updateTableTask(table_failure);
					Helper.insertTableErrorInf(task, mstable,"", "", "", 0, StringUtils.getRetMessage("判断源表是否为空异常::"+e.getMessage(), 300));
					continue;
				}
				
				logger.info("任务["+this.task.getTaskName()+"]>>>>>>>>>>判断表是否为空表["+msTableName+"]结束!结果[false为空!]:"+isMsTableNull);
				
				List<String> split_ms_sql_list =null;
				
				String ms_sql = mstable.getCreateTableSql();
				if(isMerge){
					//合并文件的路径为 c:/usr/databaseName/tableName
//					absolutePath = table.getTargetTableOwner()+File.separator+table.getTableOwner() +File.separator+table.getTableName();
					absolutePathMs = mstable.getTargetTableOwner()+File.separator+(this.task.getTaskName())+"HDMS"+ File.separator+mstable.getTableOwner()+ File.separator + mstable.getTableName();
									
				}else{
					//不合并文件的路径为 c:/usr/databaseName/tableName/tableName
//					absolutePath = table.getTargetTableOwner()+File.separator+table.getTableOwner()+ File.separator + table.getTableName() + File.separator + table.getTableName();
					absolutePathMs = mstable.getTargetTableOwner()+File.separator+(this.task.getTaskName())+"HDMS"+ File.separator+(this.task.getTaskName())+"HDMS"+ File.separator
							+mstable.getTableOwner()+ File.separator + mstable.getTableName()+ File.separator + mstable.getTableName();
				}
//				String dataFileAbsolutePath  = table.getTargetTableOwner()+File.separator+table.getTableOwner()+ File.separator + table.getTableName() ;
//				String dataFileAbsolutePathMs  = mstable.getTargetTableOwner()+File.separator+this.task.getTaskName()+ File.separator + mstable.getTableOwner() +"."+ mstable.getTableName() ;
				if(isTaskRun){
					File f = new File(absolutePathMs);
					super.deleteHistoryFile(f);
				}
				
				logger.info("文件绝对路径"+absolutePathMs);
				//是否生成sql文件
				if(isGenSql != null && "Y".equals(isGenSql)){
					String sqlabsolutePathMs = absolutePathMs+".sql";
					FileUtils.saveFile(sqlabsolutePathMs, sql);
				}
				//是否生成头文件
				if("Y".equalsIgnoreCase(genHeader)){
					String headerAbsolutePathMs = "";
					if("".equals(fileSuffix.trim())){
						headerAbsolutePathMs =absolutePathMs+".header";
					}else{
						headerAbsolutePathMs = absolutePathMs+fileSuffix+".header";
					}
					
					String sb = super.getHeader(mstable, separator);
					FileUtils.saveFile(headerAbsolutePathMs, sb);
				}
				
				//子集抽取，获取条件
				String conditionms = " WHERE 1 = 1 ";
				if(mstable.getExecuteCondition() != null && !"".equals(mstable.getExecuteCondition())){
					conditionms += "AND " + mstable.getExecuteCondition();
				}
				
				try {
					long sourceCount = 0;
					if(mstable.getExecuteCondition() != null && !"".equals(mstable.getExecuteCondition())){
						sourceCount = OracleHelper.getSourceCountByCondition(mstable.getTableOwner(), mstable.getTableName(), sourceConn,conditionms);
					}else{
						sourceCount = OracleHelper.getSourceCount(isSysMsCount, mstable.getTableOwner(), mstable.getTableName(), sourceConn);
					}
					
					MsTableTask mstable_temp = new MsTableTask();
					mstable_temp.setTableId(mstable_id);
					mstable_temp.setRetmessage(" ");
					mstable_temp.setSourceCount(sourceCount);
					mstable_temp.setTargetCount(0l);
					mstable_temp.setStatus(8);//8等待
					MsTableTaskManager.updateTableTask(mstable_temp);
					
					if(maskMsWay.equals("6")){
						logger.info("============ maskWay=6 进入 export-load 模式===================");
						mstable.setStatus(mstable.getStatus());
//						this.run_table_task_exp(task,table,tableName,absolutePath,isMerge,genHeader,separator,fileSuffix,fileCharset,sot);
						continue;
					}
					
					logger.debug(mstable.getTableOwner()+"."+mstable.getTableName()+"分页类型:"+maskMsWay+"获取分页开始....");
					Long startTime = System.currentTimeMillis();
					if((sourceCount<=mstable.getSplitNumber())&&sourceCount!=0){
						split_ms_sql_list= new ArrayList<String>();
						if(mstable.getExecuteCondition() != null && !"".equals(mstable.getExecuteCondition())){
							split_ms_sql_list.add("select "+super.getMsColumns(mstable.getTableId())+" from \""+mstable.getTableOwner()+"\".\""+mstable.getTableName()+"\"" + conditionms);
						}else{
							split_ms_sql_list.add("select "+super.getMsColumns(mstable.getTableId())+" from \""+mstable.getTableOwner()+"\".\""+mstable.getTableName()+"\"");
						}
					}else{
						if (ContantsUtils.MASK_WAY_PAGING.equalsIgnoreCase(maskMsWay)) { // 分页
							if(mstable.getExecuteCondition() != null && !"".equals(mstable.getExecuteCondition())){
								split_ms_sql_list = OracleHelper.getPagingTableSQLByConditionMs(mstable.getTableOwner(), mstable.getTableName(), super.getMsColumns(mstable
										.getTableId()), mstable.getSplitNumber(), sourceConn,sourceCount,conditionms);	
							}else{
								split_ms_sql_list = OracleHelper.getPagingTableSQLMs(isSysMsCount,mstable.getTableOwner(), mstable
										.getTableName(), super.getMsColumns(mstable
										.getTableId()), mstable.getSplitNumber(), sourceConn,sourceCount);	
							}
						} else if (ContantsUtils.MASK_WAY_PARTITION.equalsIgnoreCase(maskMsWay)) { // 分区
							if(mstable.getExecuteCondition() != null && !"".equals(mstable.getExecuteCondition())){
								split_ms_sql_list= OracleHelper.getPartitionsTableSQLByCondition(mstable.getTableOwner(), mstable.getTableName(), super.getMsColumns(mstable
										.getTableId()), mstable.getSplitNumber(), sourceConn,conditionms,mstable);
							}else{
								split_ms_sql_list= OracleHelper.getPartitionsTableSQLMs(mstable.getTableOwner(), mstable.getTableName(), super.getMsColumns(mstable
										.getTableId()), mstable.getSplitNumber(), sourceConn,mstable);
							}
						} else if (ContantsUtils.MASK_WAY_BLOCK.equalsIgnoreCase(maskMsWay)) { // 分块
							if(mstable.getExecuteCondition() != null && !"".equals(mstable.getExecuteCondition())){
								split_ms_sql_list=OracleHelper.getBigTabSplitSQLByCondition(isSysMsCount,mstable.getTableOwner(), mstable.getTableName(),super.getMsColumns(mstable
										.getTableId()),mstable.getSplitNumber(),sourceConn,sourceCount,conditionms);
							}else{
								split_ms_sql_list=OracleHelper.getBigTabSplitSQL(isSysMsCount,mstable.getTableOwner(), mstable.getTableName(),super.getMsColumns(mstable
										.getTableId()),mstable.getSplitNumber(),sourceConn,sourceCount);
							}
						} else if (ContantsUtils.MASK_WAY_SHELL_TOOL
								.equalsIgnoreCase(maskMsWay)) { // shell工具
						}
					}
					Long endTime = System.currentTimeMillis();
					logger.info(mstable.getTableOwner()+"."+mstable.getTableName()+"分页类型:"+maskMsWay+"获取分页结束!用时:"+(endTime-startTime)/1000+"秒");
				} catch (SQLException e) {
					e.printStackTrace();
					MsTableTask table_failure = new MsTableTask();
					table_failure.setTableId(mstable.getTableId());
					table_failure.setEndDate(new Date());
					table_failure.setLastUpdatedBy(users.getUserId());
					table_failure.setLastUpdateDate(new Date());
					table_failure.setRetmessage("获取线程分割sql失败："+e.getMessage());
					table_failure.setStatus(5);// 5失败
					MsTableTaskManager.updateTableTask(table_failure);
					Helper.insertTableErrorInf(task, mstable,"", "", "", 0, "获取线程分割sql异常:"+e.getMessage());
					continue;
				}

				// 删除分页线程记录
				super.deleteTablePagingByTableId(mstable.getTableId());
				//判断行数是否为零，如果为零则生成空表
				
				//分页sql插入分页表
//				TablePagingMapper tpmms = (TablePagingMapper) SpringUtil.getBean("tablePagingMapper");
				for(int i=0;i<split_ms_sql_list.size();i++){
					if(this.pool.IS_POOL_STOP){
						break msTableTaskList;
					}
					String pagesqlms = split_ms_sql_list.get(i);
					//子集抽取
					if(mstable.getExecuteCondition() != null && !"".equals(mstable.getExecuteCondition().trim())){
						pagesqlms = "select "+super.getMsColumnsDisable(mstable.getTableId())+" from (" + split_ms_sql_list.get(i) + ") where " + mstable.getExecuteCondition();
					}else {
						pagesqlms = "select "+super.getMsColumnsDisable(mstable.getTableId())+" from (" + split_ms_sql_list.get(i) + ") ";
					}
					logger.info("库到文件分页SQL："+pagesqlms);
					TablePaging tablePaging = new TablePaging();
					tablePaging.setId(UUIDUtil.getUUID());
					tablePaging.setSeq(i+1);
					tablePaging.setTableId(mstable.getTableId());
					tablePaging.setTaskId(task.getId());
					tablePaging.setPagingType(2);//2=脱敏sql
					tablePaging.setQuerysql(pagesqlms);
					tablePaging.setCreatedBy(this.users.getUserId());
					tablePaging.setStatus(0);// 默认设置状态：1执行中；2成功；3失败；
					tablePaging.setCreationDate(new Date());
					tablePaging.setLastUpdateDate(new Date());
					tpm.insert(tablePaging);
				}
				
//				this.run_ms_table_task(mstable,separator,fileCharset,dataFileAbsolutePath,isgenHeader,isMergeFile);
			
			}
			//----------------------------------------------------------------------------------------------------
			
			this.run_ms_table_task(table,mlist,separator,fileCharset,dataFileAbsolutePathMs,isgenHeader,isMergeFile);
			
		}
		// 4.检查线程池状态(及任务结束修改状态)
		super.checkTaskState(this.pool, isTaskRun,this.task, isTableTaskRun, this.tableTask);
		//用户行为日志记录
		UbLogUtils.insertUbLog(users,isTableTaskRun?tableTask.getTableId():task.getId(),isTableTaskRun);
		super.updateHis(this.task,list);//结束时更新
		//删除过渡文件夹
		logger.info("合并前文件路径1："+absoluteParentPath);
		File file1 = new File(absoluteParentPath);
		
		logger.info("合并前文件路径2："+file1.getAbsolutePath());
		if(file1.exists()){
			file1.delete();
			logger.info("执行删除shell脚本:"+"rm -rf "+absoluteParentPath);
			ShellUtils.callShell("rm -rf "+absoluteParentPath);
			File file2 = new File(absoluteParentPath);
			
			logger.info("合并后分割文件删除成功file1.exists()=:"+file2.exists());
		}
		// 5.回收资源
		try {
			
			if (null != sourceConn && !sourceConn.isClosed()) {
				sourceConn.close();
				sourceConn = null;
			}
			//删除临时数据目录
//			File f = new File(absoluteParentPath);
//			boolean delflag = super.deleteHistoryPath(f);
//			if(!delflag){
//				logger.error(task.getTaskName()+"任务脱敏后数据未完全合并！");
//			}
		} catch (SQLException e) {
			e.printStackTrace();
			logger.error(e);
		}
		this.pool.destroyPool();
	}
	/**
	 * 主表及各子集脱敏并生成文件及合并
	 * @param tableTask
	 * @param mlist
	 * @param separator
	 * @param fileCharset
	 * @param path
	 * @param whetherCreateColumnName
	 * @param isMergeFile
	 * @param sourceConn
	 */
	public void run_ms_table_task(TableTask tableTask,List<MsTableTask> mlist,String separator,String fileCharset,
			String path,boolean whetherCreateColumnName,String isMergeFile) {

	    TablePagingMapper tpm = (TablePagingMapper) SpringUtil.getBean("tablePagingMapper");
	    List<TablePaging> list = tpm.getTablePagingListByTableIdAndPagingType(tableTask.getTableId(),2);
		
		StringBuffer partitioninfo = new StringBuffer();
		int ii = 0;
//		addTask:for (int i = 0; i < list.size(); i++) {
		//是否文件合并
		String FILE_MERGE = task.getAttribute6();
		logger.info("表"+tableTask.getTableName()+"文件合并   FILE_MERGE=:"+FILE_MERGE);
		//数据文件合并目标路径及文件名
		String mergePath = null;
		String mergeName = null;
		if(null!=FILE_MERGE && "Y".equals(FILE_MERGE)){
			SourceTargetDefMapper stdm = (SourceTargetDefMapper)SpringUtil.getBean("sourceTargetDefMapper");
			String targetId = task.getTargetId();
			SourceTargetDef sourceDef = stdm.selectByPrimaryKey(targetId);
			String fileSuffix = sourceDef.getFileSuffix();
			//目标文件路径
			mergePath = tableTask.getTargetTableOwner()+"/"+task.getTaskName()+"/";
			//目标文件名
			mergeName = tableTask.getTableOwner()+"."+tableTask.getTableName()+fileSuffix;
			File mergefile = new File(mergePath+mergeName);
			logger.info("合并后目标文件路径："+mergefile.getAbsolutePath());
			//如果已存在同名文件
			if(mergefile.exists()){
				logger.info("存在原有合并文件同名文件！");
				mergefile.delete();
				logger.info("原有合并文件同名文件删除成功！");
			}
		}else{
			mergePath += File.separator+tableTask.getTableOwner()+"."+tableTask.getTableName();
		}
		
		addTask:for(Iterator ittp = list.iterator();ittp.hasNext();){
			
			File file = null;
			try {
				//分页文件创建
				file = super.createPathAndFileMss(path,tableTask,ii);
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
//			TablePaging tablePaging =(TablePaging)list.get(i);
			TablePaging tablePaging =(TablePaging)ittp.next();
			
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
							partitioninfo.append((tableTask.getTableName()+"_"+ii)+",");
						}
					}
				}
			}
			partitioninfo.append("&&&");
			
			OracleToFileMssThread thread = new OracleToFileMssThread(ii,pool,task,
					tableTask, task.getSourceId(), tableTask.getTableOwner(), tableTask.getTableName(),
					task.getTargetId(),
					tableTask.getTargetTableOwner(), tableTask
							.getTargetTableName(), tablePaging.getQuerysql(),
					tablePaging.getId(), isTaskRun,this.realPath,fileCharset,file,separator,whetherCreateColumnName,mergePath,mergeName);
			logger.info(partitioninfo.toString());
			while(true){
				if(this.pool.IS_POOL_STOP){
					logger.info("任务终止，添加线程终止...");
					break addTask;
				}
				try {
					Thread.sleep(1000);
				} catch (InterruptedException e) {
					e.printStackTrace();
					logger.error(e);
				}
				if(this.pool.taskQueue.size()<=ContantsUtils.QUEUE_SIZE){
					this.pool.addExecuteTask(thread);
					logger.info("ORACLE:"+tableTask.getTableOwner()+"."+ tableTask.getTableName()+"库到文件线程"+ii+"加入线程池..");
					break;
				}
			}
			
			/*生成分区信息
			if(partitioninfo != null && partitioninfo.length() > 0 && "N".equals(isMergeFile)){
				FileUtils.saveFile(path+File.separator+tableTask.getTableName()+".part", partitioninfo.toString());
			}
			*/
			ii++;
		}
		for (Iterator itmt = mlist.iterator();itmt.hasNext();) {
			MsTableTask msTableTask = (MsTableTask)itmt.next();
			List<TablePaging> tmlist = tpm.getTablePagingListByTableIdAndPagingType(msTableTask.getTableId(),2);
			
			StringBuffer partitioninfoms = new StringBuffer();
//			i = 0;
//			addTask:for (int i = 0; i < list.size(); i++) {
			addMsTask:for(Iterator itmstp = tmlist.iterator();itmstp.hasNext();){
				
				File file = null;
				try {
					file = super.createPathAndFileMs(path,msTableTask,ii);
				} catch (Exception e) {
					MsTableTask table_failure = new MsTableTask();
					table_failure.setTableId(msTableTask.getTableId());
					table_failure.setEndDate(new Date());
					table_failure.setLastUpdatedBy(users.getUserId());
					table_failure.setLastUpdateDate(new Date());
					table_failure.setRetmessage("创建目标文件异常 ："+e.getMessage());
					table_failure.setStatus(5);// 5失败
					MsTableTaskManager.updateTableTask(table_failure);
					Helper.insertTableErrorInf(task, msTableTask,"", "", "", 0, "创建目标文件异常:"+e.getMessage());
					return;
				}
//				TablePaging tablePaging =(TablePaging)list.get(i);
				TablePaging tablePaging =(TablePaging)itmstp.next();
				
				Map<String, List<String>> partition = msTableTask.getPartition();
				if(ContantsUtils.MASK_WAY_PARTITION.equalsIgnoreCase(msTableTask.getMaskWay()) && partition != null){
					Set<String> keySet = partition.keySet();
					Iterator<String> iterator = keySet.iterator();
					while(iterator.hasNext()){
						String key = iterator.next();
						List<String> list2 = partition.get(key);
						partitioninfoms.append("分区："+key+"，文件：");
						for(int y = 0;y < list2.size();y++){
							String sql = list2.get(y).trim();
							String sql2 = tablePaging.getQuerysql().trim();
							if(sql.equals(sql2)){
								partitioninfoms.append((msTableTask.getTableName()+"_"+ii)+",");
							}
						}
					}
				}
				partitioninfoms.append("&&&");
				
				OracleToFileMsThread thread = new OracleToFileMsThread(ii,pool,task,
						msTableTask, task.getSourceId(), msTableTask.getTableOwner(), msTableTask.getTableName(),
						task.getTargetId(),
						msTableTask.getTargetTableOwner(), msTableTask
								.getTargetTableName(), tablePaging.getQuerysql(),
						tablePaging.getId(), isTaskRun,this.realPath,fileCharset,file,separator,whetherCreateColumnName,mergePath,mergeName);
				logger.info(partitioninfoms);
				while(true){
					if(this.pool.IS_POOL_STOP){
						logger.info("任务终止，添加线程终止...");
						break addMsTask;
					}
					try {
						Thread.sleep(1000);
					} catch (InterruptedException e) {
						e.printStackTrace();
						logger.error(e);
					}
					if(this.pool.taskQueue.size()<=ContantsUtils.QUEUE_SIZE){
						this.pool.addExecuteTask(thread);
						logger.info("ORACLE:"+msTableTask.getTableOwner()+"."+ msTableTask.getTableName()+"库到文件线程"+ii+"加入线程池..");
						break;
					}
				}
				
				/*生成分区信息
				if(partitioninfo != null && partitioninfo.length() > 0 && "N".equals(isMergeFile)){
					FileUtils.saveFile(path+File.separator+tableTask.getTableName()+".part", partitioninfo.toString());
				}
				*/
				ii++;
			}
		}	
		
	}
			
	/**
	 * MS模块表文件合并---取消
	 * @param tableTask
	 * @param task
	 * @param sourceConn
	 * @return
	 */
//	public boolean onThreadFinishedMs(TableTask tableTask,List<MsTableTask> mlist, Task task ,Connection sourceConn){
//		
//		String tableId = tableTask.getTableId();
//        // 表任务状态：0初始化；1.预处理中;2预处理完成;3执行中；4成功；5失败；6暂停；7停止；8禁用；9完成
//		//判断表分页线程是否都执行完
////		if(isTablePagingExecuted(tableId)){
//		TablePagingMapper tpm = (TablePagingMapper) SpringUtil.getBean("tablePagingMapper");
//			
//		TableTask table = new TableTask();
//		table.setTableId(tableId);
//		table.setEndDate(new Date());
//		//分页表状态：1执行中；2成功；3失败；
//		int fail_executed = tpm.getCountByStatus(tableId, 3);//失败数量
//		int fail_executed1 = 0;
//		MsTableTask mtt = null;
//		for (Iterator it = mlist.iterator();it.hasNext();){
//			mtt = (MsTableTask)it.next();
//			fail_executed += tpm.getCountByStatus(mtt.getTableId(), 3);
//		}
//		if(fail_executed>0||fail_executed>0){//有一条失败就算失败！！！
//			table.setStatus(5);
//			TableTaskManager.updateTableTask(table);
//			for (Iterator it = mlist.iterator();it.hasNext();){
//				mtt = (MsTableTask)it.next();
//				mtt.setStatus(5);
//				MsTableTaskManager.updateTableTask(mtt);
//			}
//			logger.info("<"+tableTask.getTableName()+">脱敏失败");
//		}else{
//			//任务文件是否合并标识   FILE_MERGE
//			String FILE_MERGE = task.getAttribute6();
//			String user_dir = System.getProperty("user.dir");
//			//String FILE_MERGE_SH_PATH = ParamUtil.getParamValue("FILE_MERGE_SH_PATH");
//			String FILE_MERGE_SH_PATH = user_dir.replace("hdmsweb/bin", "hdmsweb/webapps/hdm/WEB-INF/classes/shell/");
//			logger.info("文件合并   FILE_MERGE=:"+FILE_MERGE);
//			logger.info("文件合并 SH  FILE_MERGE_SH_PATH=:"+FILE_MERGE_SH_PATH);
//			if(null!=FILE_MERGE && "Y".equals(FILE_MERGE)){
//				String isMergeFile = task.getAttribute6();
//				String path = tableTask.getTargetTableOwner()+task.getTaskName();
//				if(isMergeFile == null || "N".equals(isMergeFile)){
//					path += File.separator+tableTask.getTableOwner()+"."+tableTask.getTableName();
//				}
//				File file = new File(path);
//				logger.info("合并后文件路径："+file.getAbsolutePath());
//				if(file.exists()){
//					file.delete();
//					logger.info("已存在合并后文件夹删除成功");
//				}
//					
//				SourceTargetDefMapper stdm = (SourceTargetDefMapper)SpringUtil.getBean("sourceTargetDefMapper");
//				String targetId = task.getTargetId();
//				SourceTargetDef sourceDef = stdm.selectByPrimaryKey(targetId);
//				String fileSuffix = sourceDef.getFileSuffix();
//					
//				logger.info("合并前文件路径"+tableTask.getTargetTableOwner() + "/" + task.getTaskName() + "/" +
//						tableTask.getTableOwner() +"/"+ tableTask.getTableName() +"/"+
//						tableTask.getTableOwner() +"."+ tableTask.getTableName() +"文件后缀==:"+fileSuffix);
//				
//			    // 源文件的目录
//				String sourcePath = tableTask.getTargetTableOwner()+"/"+task.getTaskName()+"HDMS"+"/"+tableTask.getTableOwner()+"/"+tableTask.getTableName()+"/";
//				// 源文件的名字
//				String sourceName = tableTask.getTableOwner()+"."+tableTask.getTableName();
//				// 目标文件的目录
//				String targetPath = tableTask.getTargetTableOwner()+"/"+task.getTaskName()+"/";
//				// 目标文件名
//				String targetTmpName = tableTask.getTableOwner()+"."+tableTask.getTableName()+fileSuffix;
//				String targetName = tableTask.getTableOwner()+"."+tableTask.getTableName()+fileSuffix;
//				String sh = "sh "+FILE_MERGE_SH_PATH+"/FILE_MERGE2.sh " + sourcePath + " " + sourceName + " " + targetPath + " " + targetTmpName; 
//				
//				logger.info(tableTask.getTargetTableOwner() + "/" + tableTask.getTableOwner()+"文件合并 SH  命令=:"+sh+"::开始!");
//				
//				String[] str2=new String[]{sh};
//				
//				ShellUtils.exec(str2);
//				
//				//合并完成删除表目录
//				File sourcePathFile = new File(sourcePath);
//				if(sourcePathFile.exists() && sourcePathFile.isDirectory()){
//					sourcePathFile.delete();
//				}
//				
//				File targetTmpFile = new File(targetPath+targetTmpName);
//				File targetFile = new File(targetPath+targetName);
//				targetTmpFile.renameTo(targetFile);
//				
//				logger.info(tableTask.getTargetTableOwner() + "/" + tableTask.getTableOwner()+"文件合并 SH  命令=:"+sh+"::结束!");
//			}	
//				
////			if(task.getAttribute2() != null && "Y".equals(task.getAttribute2())){
////				//再入库
////				String targetId = task.getAttribute3();
////				SourceTargetDefMapper stdm = (SourceTargetDefMapper)SpringUtil.getBean("sourceTargetDefMapper");
////				SourceTargetDef targetDef = stdm.selectByPrimaryKey(targetId);
////				String sourceId = task.getTargetId();
////				SourceTargetDef sourceDef = stdm.selectByPrimaryKey(sourceId);
////				String separator = sourceDef.getFileSeparator();
////				String rebuildTarget = task.getRebuildTarget();
////				int truncateData = task.getTruncatetgtdata();
////				String path = sourceDef.getFilePath() + tableTask.getTableOwner() + File.separator;
////				if(task.getAttribute6() == null || "N".equals(task.getAttribute6())){
////					path = path + tableTask.getTableName();
////				}
////				String tableOwner = tableTask.getTargetTableOwner();
////				String tableName = tableTask.getTableName();
////				
////				String sql = tableTask.getCreateTableSql().replace("$SCHEMA", task.getAttribute4());
////				logger.info(path + "/" + tableName + ".sql");
////				logger.info(sql);
////				File sqlfile = new File(path + "/" + tableName + ".sql");
////				if(sqlfile.exists()){
////					sqlfile.delete();
////				}
////				//生成SQL文件
////				if(task.getAttribute7() != null && "Y".equals(task.getAttribute7())){
////					FileUtils.saveFile(path + "/" + tableName + ".sql", sql);
////				}
////				
////				FileImportToDB2ByShellThread fidt = new FileImportToDB2ByShellThread(sourceDef,targetDef,separator,task,path,tableTask,rebuildTarget,truncateData);
////				boolean b = fidt.importDB();
////				if(!b){
////					return false;
////				}
////			}	
//				
//			table.setStatus(4);
//			TableTaskManager.updateTableTask(table);
//			for (Iterator it = mlist.iterator();it.hasNext();){
//				mtt = (MsTableTask)it.next();
//				mtt.setStatus(4);
//				MsTableTaskManager.updateTableTask(mtt);
//			}
//			logger.info("<"+tableTask.getTableName()+">脱敏文件合并脱敏成功");
//		}
//			
//			
//		logger.info("=getTableOwner==:"+tableTask.getTableOwner());
//		logger.info("=getTargetTableOwner==:"+tableTask.getTargetTableOwner());
//		logger.info("=getTableName==:"+tableTask.getTableName());
//		logger.info("=getTableName=文件=:"+tableTask.getTableName()+"-_-" +"0");
//			
//			
//		/**
//		 * getTableOwner==:DB2INST1
//		 * getTargetTableOwner==:D:/FILE/v20/no_cols_tat/
//		 * getTableName==:YUW_TEST_FILE
//		 * getTableName=文件=:YUW_TEST_FILE-_-0
//		 * 
//		 * 
//		 *  sh cc.sh  /root/yuw/file/v20/DB2INST1/YUW_TEST_FILE   /root/yuw/file/v20/DB2INST1/ y.txt 
//			sh  cc       源路径     目标路径   目标文件名  
//		 * 
//		 * 
//		 */
//			
//		//更新表历史任务状态
//		updateTaleHis(tableTask,mlist, task);
//
//		return true;
//	}
	/** 
	 * 更新表任务的历史记录
	 * @param tableTask
	 * @param task
	 */
	public void updateTaleHis(TableTask tableTask,List<MsTableTask> mlist, Task task){
		TaskMapper tm = (TaskMapper)SpringUtil.getBean("taskMapper");
		TableTaskMapper ttm = (TableTaskMapper)SpringUtil.getBean("tableTaskMapper");
		Task ts = tm.selectByPrimaryKey(task.getId());
		TaskHis th = new TaskHis();
		th.setId(ts.getTaskHisId());
		TableTask tt = ttm.selectByPrimaryKey(tableTask.getTableId());
		TaskHis sth = TaskHisUtil.tableTaskTotaskHis(tt, th);
		sth.setId(tt.getTableHisId());
		TaskHisUtil.update(sth);
	}
	/**
	 * 判断源表是否为空
	 * 空则返回false 
	 * 非空则返回 true
	 * @param conn
	 * @param tableName
	 * @return
	 */
	public boolean isNull(Connection conn,String tableOwner,String tableName)throws Exception{
		//String isNullTableSql = "select * from (select t.*,rownum rn from " +tableName+" t) where rn = 1";
		//logger.info("旧的"+tableName+"判断源表是否为空SQL==:"+isNullTableSql);
		String isNullTableSql = "select count(*) from "+tableOwner+"."+tableName +" where rownum=1";
		logger.info("新的"+tableName+"判断源表是否为空SQL==:"+isNullTableSql);
		try{
			long count = DBUtils.queryCount(isNullTableSql, conn);
			if(count>=1){
				return true;
			}
		}catch(Exception e){
			e.printStackTrace();
			logger.error("retCode=9064;retMessage="+tableName+"判断表是否为空异常:"+e.getMessage());
			throw new Exception(e);
		}
		return false;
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
	private void run_table_task_exp(Task task, TableTask table, String tableName, String absolutePath,boolean isMerge,
			String genHeader, String separator, String fileSuffix,
			String fileCharset, SourceTargetDef sot) {
		String cols = super.getColumns(table.getTableId());
		// load方式
		OracleToFileExpLoadThread expThread = new OracleToFileExpLoadThread(
				task, table, tableName, absolutePath, isMerge, genHeader,
				separator, fileSuffix, fileCharset, cols, realPath, sot);
		
		while (true) {
			if (this.pool.IS_POOL_STOP) {
				logger.info("任务终止，添加线程终止...");
				break;
			}
			try {
				Thread.sleep(1000);
			} catch (InterruptedException e) {
				e.printStackTrace();
			}
			if (this.pool.taskQueue.size() <= ContantsUtils.QUEUE_SIZE) {
				this.pool.addExecuteTask(expThread);
				logger.info("DB2:" + table.getTableOwner() + "."
						+ table.getTableName() + "库到文件线程加入线程池..");
				break;
			}
		}
	}	
}
