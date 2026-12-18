package com.mysql.mask.db2file;

import java.io.File;
import java.io.IOException;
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
import com.core.mask.DbToFileTask;
import com.core.mask.MsTableTaskManager;
import com.core.mask.TableTaskManager;
import com.core.mask.TaskManager;
import com.core.pool.ThreadPool;
import com.core.utils.ConnectionBroker;
import com.core.utils.ContantsUtils;
import com.core.utils.DBUtils;
import com.core.utils.FileUtils;
import com.core.utils.Helper;
import com.core.utils.ShellUtils;
import com.core.utils.UbLogUtils;
import com.mysql.utils.MysqlUtils;
import com.zhhr.dao.SourceTargetDefMapper;
import com.zhhr.dao.TablePagingMapper;
import com.zhhr.entity.MsTableTask;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.TablePaging;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.entity.TaskHis;
import com.zhhr.entity.Users;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.SpringUtil;
import com.zhhr.util.UUIDUtil;
/**
 * mysql  库到文件脱敏任务类
 * @author zhangxiaoshan
 *
 */
public class MysqlToFileMsTask extends DbToFileMsTask {
	Logger logger = Logger.getLogger(MysqlToFileMsTask.class);
	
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
	public MysqlToFileMsTask(){
		
	}
	
	/**
	 * 单表执行构造函数
	 * @param pool
	 * @param task
	 * @param tableTask
	 * @param users
	 * @param realPath
	 */
	public MysqlToFileMsTask(ThreadPool pool,Task task, TableTask tableTask, Users users, String realPath){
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
	public MysqlToFileMsTask(ThreadPool pool, Task task, Users users,String realPath,Boolean flag){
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
			conn = cb.makeMysqlConnection(sourceTargetId);
		} catch (Exception e) {
			e.printStackTrace();
		}
		return conn;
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
		
		String target_file_path = null;
		
		
		System.out.println(">>>list.size()===:"+list.size());
		
		tableTaskList:for (TableTask table : list) {
			super.insertBranchHis(taskHis, table);//插入表任务
			table_id = table.getTableId();
			target_file_path = table.getTargetTableOwner();
			//d.更新表任务状态，开始时间,清空结束时间
		
			TableTaskManager.updateNullTableTaskStartDate(table_id);//清空开始时间
			TableTaskManager.updateNullTableTaskEndDate(table_id);//清空结束时间
			// c.选择具体业务方法
			String maskWay = table.getMaskWay();
			
			String isSysCount = table.getIsSysCount();
			
			String tableName = "`" + table.getTableOwner() + "`.`"	+ table.getTableName() + "`";
//			boolean isTableNull = isNull(sourceConn,tableName);
			List<String> split_sql_list =null;
			
			String sql = table.getCreateTableSql();
			
			
			//System.out.println(table.getTargetTableOwner()+"/"+(this.task.getTaskName())+"/"+table.getTableOwner()+ "." + table.getTableName());
			if(isMerge){
				//合并文件的路径为 c:/usr/databaseName/tableName
//				absolutePath = table.getTargetTableOwner()+File.separator+table.getTableOwner() +File.separator+table.getTableName();
				absolutePath = table.getTargetTableOwner()+File.separator+(this.task.getTaskName())+"HDMS"+ File.separator+table.getTableOwner()+ File.separator + table.getTableName();
				absoluteParentPath = table.getTargetTableOwner()+File.separator+(this.task.getTaskName())+"HDMS"+ File.separator;
			}else{
				//不合并文件的路径为 c:/usr/databaseName/tableName/tableName
//				absolutePath = table.getTargetTableOwner()+File.separator+table.getTableOwner()+ File.separator + table.getTableName() + File.separator + table.getTableName();
				absolutePath = table.getTargetTableOwner()+File.separator+(this.task.getTaskName())+"HDMS"+ File.separator+(this.task.getTaskName())+"HDMS"+ File.separator
						+table.getTableOwner()+ File.separator + table.getTableName()+ File.separator + table.getTableName();
				absoluteParentPath = table.getTargetTableOwner()+File.separator+(this.task.getTaskName())+"HDMS"+ File.separator;
			}
//			String dataFileAbsolutePath  = table.getTargetTableOwner()+File.separator+table.getTableOwner()+ File.separator + table.getTableName() ;
			String dataFileAbsolutePathMs  = table.getTargetTableOwner()+File.separator+(this.task.getTaskName())+"HDMS"+ File.separator+table.getTableOwner()+ File.separator + table.getTableName();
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
				if(null == sourceConn || sourceConn.isClosed()){
					logger.error(table.getTableOwner()+"."+table.getTableName()+"源连接为空!重新获取连接!");
					sourceConn = getDbConnection(this.task.getSourceId());
				}
				long sourceCount = 0l;
				if(table.getExecuteCondition() != null && !"".equals(table.getExecuteCondition())){
					sourceCount = MysqlUtils.getSourceCountByCondition(table.getTableOwner(), table.getTableName(), sourceConn, condition);
				}else{
					sourceCount = MysqlUtils.getSourceCount(isSysCount, table.getTableOwner(), table.getTableName(), sourceConn);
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
						split_sql_list = MysqlUtils.getMsPagingTableSQLByCondition(table.getTableOwner(), table
								.getTableName(), super.getMysqlColumns(table
								.getTableId()), table.getSplitNumber(), sourceConn,sourceCount,condition);	
					}else{
						split_sql_list = MysqlUtils.getMsPagingTableSQL(isSysCount,table.getTableOwner(), table
								.getTableName(), super.getMysqlColumns(table
								.getTableId()), table.getSplitNumber(), sourceConn,sourceCount);	
					}
				} else if (ContantsUtils.MASK_WAY_PARTITION.equalsIgnoreCase(maskWay)) { // 分区
	
				} else if (ContantsUtils.MASK_WAY_BLOCK.equalsIgnoreCase(maskWay)) { // 分块
					//子集抽取（与分页方式一致：有抽取条件走条件版，否则走主键版）
					if(table.getExecuteCondition() != null && !"".equals(table.getExecuteCondition())){
						split_sql_list = MysqlUtils.getBlockTableSQLByCondition(table.getTableOwner(), table
								.getTableName(), super.getMysqlColumns(table
								.getTableId()), table.getSplitNumber(), sourceConn,sourceCount,condition);	
					}else{
						split_sql_list = MysqlUtils.getBlockTableSQL(table.getTableId(),isSysCount,table.getTableOwner(), table
								.getTableName(), super.getMysqlColumns(table
								.getTableId()), table.getSplitNumber(), sourceConn,sourceCount);	
					}
				} else if (ContantsUtils.MASK_WAY_SHELL_TOOL.equalsIgnoreCase(maskWay)) { // shell工具
	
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
				Helper.insertTableErrorInf(task, table, "", "", "", 0,"获取线程分割sql异常:"+e.getMessage());
				continue;
			}
			
			// 删除分页线程记录
			super.deleteTablePagingByTableId(table.getTableId());
			//判断行数是否为零，如果为零则跳过执行
			//if(table.getSourceCount()<=0){//行数
			logger.info(">>脱敏>>::"+(null==split_sql_list || split_sql_list.size()<=0));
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
				FileUtils.saveFile(table.getTargetTableOwner()+"/"+(this.task.getTaskName())+"/"+table.getTableOwner()+ "." + table.getTableName(), "");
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
			//----------------------------------------------------------------------------------------------------
			String mstable_id = "" ;
			//获得msTableTask 的list
			List<MsTableTask> mlist = null;
			mlist = super.getMsTableTaskByTaskAndTable(this.task.getId(),table.getSourceId(),table.getTargetTableOwner(),table.getTableOwner(),table.getTableName());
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
				
//				String msTableName = "`" + mstable.getTableOwner() + "`.`"	+ mstable.getTableName() + "`";
//				logger.info("任务["+this.task.getTaskName()+"]>>>>>>>>>>创建清除目标表结束,脱敏任务开始...判断表是否为空表["+msTableName+"]开始!");
//				boolean isMsTableNull = isNull(sourceConn,msTableName);
//				logger.info("任务["+this.task.getTaskName()+"]>>>>>>>>>>判断表是否为空表["+msTableName+"]结束!结果[false为空!]:"+isMsTableNull);
				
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
				//if中为空表
//				if(!isTableNull){
//					String dataAbsolutePathMs = "";
//					if("".equals(fileSuffix.trim())){
//						dataAbsolutePathMs =absolutePathMs;
//					}else{
//						dataAbsolutePathMs = absolutePathMs+fileSuffix;
//					}
//					String sb="";
//					if(genHeader.equalsIgnoreCase("N")){
//						sb = super.getHeader(table, separator);
//					}
//					FileUtils.saveFile(dataAbsolutePathMs, sb);
//					//生成一个空数据文件
//					logger.error("retCode=9064;retMessage="+tableName+"数据量为空");
//					MsTableTask tableTask_end = new MsTableTask();
//					tableTask_end.setTableId(table.getTableId());
//					tableTask_end.setStatus(4);// 4=成功
//					tableTask_end.setSourceCount(0l);
//					tableTask_end.setStartDate(new Date());
//					tableTask_end.setEndDate(new Date());
//					tableTask_end.setRetmessage("retCode=9064;retMessage="+tableName+"数据量为空");
//					MsTableTaskManager.updateTableTask(tableTask_end);
//					continue;
//				}
				
				//子集抽取，获取条件
				String conditionms = " WHERE 1 = 1 ";
				if(mstable.getExecuteCondition() != null && !"".equals(mstable.getExecuteCondition())){
					conditionms += "AND " + mstable.getExecuteCondition();
				}
				
				try {
					long sourceCount = 0;
					if(mstable.getExecuteCondition() != null && !"".equals(mstable.getExecuteCondition())){
						sourceCount = MysqlUtils.getSourceCountByCondition(mstable.getTableOwner(), mstable.getTableName(), sourceConn,conditionms);
					}else{
						sourceCount = MysqlUtils.getSourceCount(isSysMsCount, mstable.getTableOwner(), mstable.getTableName(), sourceConn);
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
							//split_ms_sql_list.add("select "+super.getMsColumns(mstable.getTableId())+" from `"+mstable.getTableOwner()+"`.`"+mstable.getTableName()+"`" + conditionms);
							split_ms_sql_list.add("select "+super.getMsMysqlColumns(mstable.getTableId())+" from `"+mstable.getTableOwner()+"`.`"+mstable.getTableName()+"`" + conditionms);
						}else{
							//split_ms_sql_list.add("select "+super.getMsColumns(mstable.getTableId())+" from `"+mstable.getTableOwner()+"`.`"+mstable.getTableName()+"`");
							split_ms_sql_list.add("select "+super.getMsMysqlColumns(mstable.getTableId())+" from `"+mstable.getTableOwner()+"`.`"+mstable.getTableName()+"`");
						}
					}else{
						if (ContantsUtils.MASK_WAY_PAGING.equalsIgnoreCase(maskMsWay)) { // 分页
							if(mstable.getExecuteCondition() != null && !"".equals(mstable.getExecuteCondition())){
								split_ms_sql_list = MysqlUtils.getPagingTableSQLByCondition(mstable.getTableOwner(), mstable.getTableName(), super.getMsMysqlColumns(mstable
										.getTableId()), mstable.getSplitNumber(), sourceConn,sourceCount,conditionms);	
							}else{
								split_ms_sql_list = MysqlUtils.getPagingTableSQL(mstable.getTableId(),isSysMsCount,mstable.getTableOwner(), mstable
										.getTableName(), super.getMsMysqlColumns(mstable
										.getTableId()), mstable.getSplitNumber(), sourceConn,sourceCount);	
							}
						} else if (ContantsUtils.MASK_WAY_PARTITION.equalsIgnoreCase(maskMsWay)) { // 分区
//							if(mstable.getExecuteCondition() != null && !"".equals(mstable.getExecuteCondition())){
//								split_ms_sql_list= MysqlUtils.getPartitionsTableSQLByCondition(mstable.getTableOwner(), mstable.getTableName(), super.getMsColumns(mstable
//										.getTableId()), mstable.getSplitNumber(), sourceConn,conditionms,mstable);
//							}else{
//								split_ms_sql_list= MysqlUtils.getPartitionsTableSQL(mstable.getTableOwner(), mstable.getTableName(), super.getMsColumns(mstable
//										.getTableId()), mstable.getSplitNumber(), sourceConn,mstable);
//							}
						} else if (ContantsUtils.MASK_WAY_BLOCK.equalsIgnoreCase(maskMsWay)) { // 分块
//							if(mstable.getExecuteCondition() != null && !"".equals(mstable.getExecuteCondition())){
//								split_ms_sql_list=MysqlUtils.getBigTabSplitSQLByCondition(isSysMsCount,mstable.getTableOwner(), mstable.getTableName(),super.getMsColumns(mstable
//										.getTableId()),mstable.getSplitNumber(),sourceConn,sourceCount,conditionms);
//							}else{
//								split_ms_sql_list=MysqlUtils.getBigTabSplitSQL(isSysMsCount,mstable.getTableOwner(), mstable.getTableName(),super.getMsColumns(mstable
//										.getTableId()),mstable.getSplitNumber(),sourceConn,sourceCount);
//							}
						} else if (ContantsUtils.MASK_WAY_SHELL_TOOL
								.equalsIgnoreCase(maskMsWay)) { // shell工具
						}
					}
					Long endTime = System.currentTimeMillis();
					logger.info(mstable.getTableOwner()+"."+mstable.getTableName()+"分页类型:"+maskMsWay+"获取分页结束!用时:"+(endTime-startTime)/1000+"秒");
				} catch (SQLException e) {
					e.printStackTrace();
					MsTableTask table_failure = new MsTableTask();
					table_failure.setTableId(table.getTableId());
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
				//判断行数是否为零，如果为零则跳过执行
				//if(table.getSourceCount()<=0){//行数
				logger.info(">>脱敏>>::"+(null==split_sql_list || split_sql_list.size()<=0));
				if(null==split_sql_list || split_sql_list.size()<=0){//行数

					String dataAbsolutePath = "";
					if("".equals(fileSuffix.trim())){
						dataAbsolutePath =absolutePath;
					}else{
						dataAbsolutePath = absolutePath+fileSuffix;
					}
					String sb="";
					if(genHeader.equalsIgnoreCase("N")){
						sb = super.getHeader(mstable, separator);
					}
					FileUtils.saveFile(dataAbsolutePath, sb);
					//生成一个空数据文件
					logger.error("retCode=9064;retMessage="+tableName+"数据量为空");
					MsTableTask tableTask_end = new MsTableTask();
					tableTask_end.setTableId(mstable.getTableId());
					tableTask_end.setStatus(4);// 4=成功
					tableTask_end.setStartDate(new Date());
					tableTask_end.setEndDate(new Date());
					tableTask_end.setRetmessage("retCode=9064;retMessage="+tableName+"数据量为空");
					MsTableTaskManager.updateTableTask(tableTask_end);
					continue;
				}
				
				//分页sql插入分页表
				TablePagingMapper tpmms = (TablePagingMapper) SpringUtil.getBean("tablePagingMapper");
				for(int i=0;i<split_ms_sql_list.size();i++){
					if(this.pool.IS_POOL_STOP){
						break msTableTaskList;
					}
					String pagesqlms = split_ms_sql_list.get(i);
					//子集抽取
					if(mstable.getExecuteCondition() != null && !"".equals(mstable.getExecuteCondition().trim())){
						//pagesqlms = "select "+super.getMsColumnsDisable(mstable.getTableId())+" from (" + split_ms_sql_list.get(i) + ") where " + mstable.getExecuteCondition();
						//pagesqlms = "select "+super.getMsMysqlColumns(mstable.getTableId())+" from (" + split_ms_sql_list.get(i) + ") aa where " + mstable.getExecuteCondition();
						pagesqlms = split_ms_sql_list.get(i) ;
					}else {
						//pagesqlms = "select "+super.getMsColumnsDisable(mstable.getTableId())+" from (" + split_ms_sql_list.get(i) + ") ";
						//pagesqlms = "select "+super.getMsMysqlColumns(mstable.getTableId())+" from (" + split_ms_sql_list.get(i) + ") aa";
						pagesqlms = split_ms_sql_list.get(i);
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
//				this.run_ms_table_task(mstable,separator,fileCharset,dataFileAbsolutePath,isgenHeader,isMergeFile);}
			
//			this.run_table_task(table,separator,fileCharset,dataFileAbsolutePath,isgenHeader,isMergeFile);
			}
			this.run_ms_table_task(table,mlist,separator,fileCharset,dataFileAbsolutePathMs,isgenHeader,isMergeFile);

		}
		// 4.检查线程池状态(及任务结束修改状态)
		super.checkTaskState(this.pool, isTaskRun,this.task, isTableTaskRun, this.tableTask);
		//用户行为日志记录
		UbLogUtils.insertUbLog(users,isTableTaskRun?tableTask.getTableId():task.getId(),isTableTaskRun);
		super.updateHis(this.task,list);//结束时更新
		
		//-----------------------------------------------------------------------------------------------		
		
			
		//	/root/yuw/ms/mysql_yyyllljj8
			
			String split_file_path = target_file_path+"/"+this.task.getTaskName()+"HDMS/";
			logger.info("合并前文件路径1："+split_file_path);
			File file1 = new File(split_file_path);
			
			logger.info("合并前文件路径2："+file1.getAbsolutePath());
			if(file1.exists()){
				file1.delete();
				logger.info("执行删除shell脚本:"+"rm -rf "+split_file_path);
				ShellUtils.callShell("rm -rf "+split_file_path);
				File file2 = new File(split_file_path);
				
				logger.info("合并后分割文件删除成功file1.exists()=:"+file2.exists());
			}
		
//------------------------------------------------------------------------------------------------	
		
		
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
			
			MysqlToFileMssThread thread = new MysqlToFileMssThread(ii,pool,task,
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
					logger.info("MYSQL:"+tableTask.getTableOwner()+"."+ tableTask.getTableName()+"库到文件线程"+ii+"加入线程池..");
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
				
				MysqlToFileMsThread thread = new MysqlToFileMsThread(ii,pool,task,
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
						logger.info("MYSQL:"+msTableTask.getTableOwner()+"."+ msTableTask.getTableName()+"库到文件线程"+ii+"加入线程池..");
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
	 * 执行表任务
	 * @param tableTask
	 * @param sourceConn 
	 */
	public void run_table_task(TableTask tableTask,String separator,String fileCharset,String path,boolean whetherCreateColumnName,String isMergeFile) {


	    TablePagingMapper tpm = (TablePagingMapper) SpringUtil.getBean("tablePagingMapper");
	    List<TablePaging> list = tpm.getTablePagingListByTableIdAndPagingType(tableTask.getTableId(),2);
		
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
					Helper.insertTableErrorInf(task, tableTask, "", "", "", 0,"创建目标文件异常:"+e.getMessage());
					return;
				}
				TablePaging tablePaging =(TablePaging)list.get(i);
				MysqlToFileThread thread = new MysqlToFileThread(i,pool,task,
						tableTask, null, task.getSourceId(), tableTask.getTableOwner(), tableTask.getTableName(),
						task.getTargetId(),
						tableTask.getTargetTableOwner(), tableTask
								.getTargetTableName(), tablePaging.getQuerysql(),
						tablePaging.getId(), isTaskRun,this.realPath,fileCharset,file,separator,whetherCreateColumnName);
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
						logger.info("ORACLE:"+tableTask.getTableOwner()+"."+ tableTask.getTableName()+"库到文件线程"+i+"加入线程池..");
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
		//String isNullTableSql = "select * from (select t.*,rownum rn from " +tableName+" t) where rn = 1";
		//logger.info("旧的"+tableName+"判断源表是否为空SQL==:"+isNullTableSql);
		String isNullTableSql = "select count(*) from "+tableName +" limit 1";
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

}
