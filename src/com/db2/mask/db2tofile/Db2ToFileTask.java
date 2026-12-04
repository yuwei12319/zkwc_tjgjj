package com.db2.mask.db2tofile;

import java.io.File;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Date;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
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
import com.core.utils.StringUtils;
import com.core.utils.UbLogUtils;
//import com.core.utils.UbLogUtils;
import com.db2.utils.Db2Helper;
import com.zhhr.dao.BaseInfoMapper;
import com.zhhr.dao.TablePagingMapper;
import com.zhhr.entity.ApplyTable;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.TablePaging;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.entity.TaskHis;
import com.zhhr.entity.Users;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.SpringUtil;
import com.zhhr.util.UUIDUtil;

public class Db2ToFileTask extends DbToFileTask {

	Logger logger = Logger.getLogger(Db2ToFileTask.class);

	Task task = null;
	TableTask tableTask = null;
	ThreadPool pool = null;
	Users users = null;

	boolean isTaskRun = false; // 任务线程池
	boolean isTableTaskRun = false; // 表任务线程池
	String realPath = null;
	
	boolean startFlag=false;//启动任务的开关,重启为执行所有任务,启动是执行除了成功之外的
	//获取MS脱敏方式参数
	private static String dealModel = ParamUtil.paramMap.get("SYSTEM_DEAL_MODEL");//脱敏模式--脱敏
	BaseInfoMapper baseInfoMapper = (BaseInfoMapper) SpringUtil.getBean("baseInfoMapper");
	
	public Db2ToFileTask(ThreadPool pool, Task task, Users users,String realPath,Boolean flag) {
		this.pool = pool;
		this.task = task;
		this.users = users;
		this.isTaskRun = true;
		this.realPath = realPath;
		this.startFlag=flag;
	}

	public Db2ToFileTask(ThreadPool pool, Task task, TableTask tableTask,Users users,String realPath) {
		this.pool = pool;
		this.task = task;
		this.tableTask = tableTask;
		this.users = users;
		this.isTableTaskRun = true;
		this.realPath = realPath;

	}


	@Override
	public Connection getDbConnection(String sourceTargetId) {
		ConnectionBroker ob = new ConnectionBroker();
		Connection conn = null;
		try {
			conn = ob.makeDB2Connection(sourceTargetId);
		} catch (Exception e) {
			e.printStackTrace();
		}
		return conn;
	}

	public void run() {

		// 初始化资源
		Connection sourceConn = getDbConnection(this.task.getSourceId());
		// 得到脱敏或迁移表
		List<TableTask> list = null;
		//获得所有脱敏表ApplyTable 的list
		List<ApplyTable> applyTableList = null;
		// 查询只包含脱敏的任务表
		
		if (isTaskRun) {
			if(startFlag || (null!=this.task.getBusinessChannel() && !this.task.getBusinessChannel().trim().equals("")  && this.task.getBusinessChannel().trim().equals("Shell"))){//重新执行
				list = super.getDisableTableTaskByTaskId(this.task.getId());
			}else{//执行(只执行失败的,但是第一次执行执行所有)
				
				if(null!=this.task.getBusinessChannel() 
						&& !this.task.getBusinessChannel().trim().equals("")
						&& this.task.getBusinessChannel().trim().equals("Shell_tables")){
					
					list = this.task.getTableTasks();
				}else{
					list = super.getDisableAndFailTableTaskByTaskId(this.task.getId());
				}
				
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

		
		TaskHis taskHis = null;
		
		// 设置状态及开始时间,结束时间
		if (isTaskRun) {
			TaskManager.updateTaskStatus(this.task.getId(), 3);// 3=执行中
			logger.info("<"+this.task.getTaskName()+"> 开始执行");
			TaskManager.updateTaskStartDate(this.task.getId(), new Date());
			TaskManager.updateNullTaskEndDate(this.task.getId());// 结束时间先置空
			
			taskHis = super.insertMainHis(this.task);//插入主任务历史记录				

		} else if(isTableTaskRun) {
		//	TaskManager.updateTaskStatus(this.task.getId(), 3);//主任务也设置同步为执行中	
			taskHis = super.insertMainHis(this.task);//插入主任务历史记录
			logger.info("<"+this.tableTask.getTableName()+"> 开始执行");
		}
		String table_id = "" ;
		
		String targetId= task.getTargetId();
		SourceTargetDef sot = getSourceOrTargetDef(targetId);
		
		// 2 根据任务的Attribute7获得是否生成建表语句的文件
		
		String isGenSql = this.task.getAttribute7();
		boolean isgenSqlB = null !=  isGenSql && isGenSql.equals("Y")? true : false;
		
		//3 根据任务的Attribute6获得是否合并文件
		
		String isMergeFile = this.task.getAttribute6();
		boolean isMerge = null !=  isMergeFile && isMergeFile.equals("Y")? true : false;
		
		//4是否生成头文件 y  有头     n 无头有列     t 无头无列
		String genHeader = sot.getFileHeader();
		boolean isgenHeader = null != genHeader && genHeader.equalsIgnoreCase("Y")? true : false;
		boolean isgenHeaderToDataFile = null !=genHeader && genHeader.equalsIgnoreCase("N")? true : false;
		
		//分隔符
		String separator =  sot.getFileSeparator();
		//if(""separator)separator
		separator = FileUtils.getControlCharacterFileSeparator(separator);
		//文件后缀
		String fileSuffix = sot.getFileSuffix();
		
		//文件字符集
		String fileCharset= sot.getFileCharset();
		
		//5 sql 或者 头文件 或者数据文件的路径
		String absolutePath = "";
		//MS脱敏方式专用--目标文件目录--targetTableOwner+taskName--直接在目标生成空文件
		String targetPath = "";
		//待删除源路径
		String targetTableOwner = "";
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
			logger.info("任务["+this.task.getTaskName()+"]>>>>>>>>>>创建清除目标表结束,脱敏任务开始...判断表是否为空表["+tableName+"]开始!");
			boolean isTableNull = false;
			try{
				isTableNull = isNull(sourceConn,tableName);
			}catch(Exception e){
				TableTask tableTask_end = new TableTask();
				tableTask_end.setTableId(table.getTableId());
			//	tableTask_end.setSourceCount(0l);
				tableTask_end.setStatus(5);// 5=失败
				tableTask_end.setStartDate(new Date());
				tableTask_end.setEndDate(new Date());
				tableTask_end.setRetmessage(StringUtils.getRetMessage("判断源表是否为空异常::"+e.getMessage(), 300));
				TableTaskManager.updateTableTask(tableTask_end);
				continue;
			}
			
			
			
			logger.info("任务["+this.task.getTaskName()+"]>>>>>>>>>>判断表是否为空表["+tableName+"]结束!结果[false为空!]:"+isTableNull);
			
			List<String> split_sql_list =null;
			
			if(isMerge){
				if("MSMODEL".equals(dealModel)){
					targetTableOwner =  table.getTargetTableOwner();
					//合并文件的路径为 c:/usr/databaseName/tableName
					absolutePath = table.getTargetTableOwner()+File.separator+this.task.getTaskName()+File.separator+table.getTableOwner() +File.separator+table.getTableName();
					targetPath = table.getTargetTableOwner()+File.separator+this.task.getTaskName()+File.separator+table.getTableOwner() +"."+table.getTableName();
				}else{
					//合并文件的路径为 c:/usr/databaseName/tableName
					absolutePath = table.getTargetTableOwner()+File.separator+table.getTableOwner() +File.separator+table.getTableName();
				}
				
				
			}else{
				//不合并文件的路径为 c:/usr/databaseName/tableName/tableName
				absolutePath = table.getTargetTableOwner()+File.separator+table.getTableOwner()+ File.separator+table.getTableName() + File.separator + table.getTableName();
			}
			String dataFileAbsolutePath  = null;
			if("MSMODEL".equals(dealModel)){
				dataFileAbsolutePath = table.getTargetTableOwner()+File.separator+this.task.getTaskName()+"_"+File.separator+table.getTableOwner()+ File.separator + table.getTableName() ;
			}else{
				dataFileAbsolutePath = table.getTargetTableOwner()+File.separator+table.getTableOwner()+ File.separator + table.getTableName() ;
			}
			
			
			
			if(isTaskRun){
				File f = new File(absolutePath);
				super.deleteHistoryFile(f);
				if("MSMODEL".equals(dealModel)){
					File g = new File(targetPath);
					super.deleteHistoryFile(g);
				}
			}else{
				if("MSMODEL".equals(dealModel)){
					File g = new File(targetPath);
					super.deleteHistoryFile(g);
				}
			}
			
			logger.info("文件绝对路径"+absolutePath);
			//是否生成sql文件
			if(isgenSqlB){
				String sql = table.getCreateTableSql();
				String sqlabsolutePath = absolutePath+".sql";
				FileUtils.saveFile(sqlabsolutePath, sql);
			}
			//是否生成头文件
			if(isgenHeader){
				String headerAbsolutePath = "";
				if("".equals(fileSuffix.trim())){
					headerAbsolutePath =absolutePath+".header";
				}else{
					headerAbsolutePath = absolutePath+fileSuffix+".header";
				}
				
				String sb = super.getHeader(table, separator);
				FileUtils.saveFile(headerAbsolutePath, sb);
			}
			//if中为空表
			if(!isTableNull){
				String dataAbsolutePath = "";
				if("MSMODEL".equals(dealModel)){
					if("".equals(fileSuffix.trim())){
						dataAbsolutePath = targetPath;
					}else{
						dataAbsolutePath = targetPath+fileSuffix;
					}
				}else{
					if("".equals(fileSuffix.trim())){
						dataAbsolutePath = absolutePath;
					}else{
						dataAbsolutePath = absolutePath+fileSuffix;
					}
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
				tableTask_end.setSourceCount(0l);
				tableTask_end.setStatus(4);// 4=成功
				tableTask_end.setStartDate(new Date());
				tableTask_end.setEndDate(new Date());
				tableTask_end.setRetmessage("retCode=9064;retMessage="+tableName+"数据量为空");
				TableTaskManager.updateTableTask(tableTask_end);
				continue;
			}
			
			if(ContantsUtils.MASK_WAY_DBLOAD.equalsIgnoreCase(maskWay)){
				logger.info("============ maskWay=11 进入 export-load 模式===================");
				table.setStatus(table.getStatus());
				this.run_table_task_exp(task,table,tableName,absolutePath,isMerge,genHeader,separator,fileSuffix,fileCharset,sot);
				continue;
			}
			//子集抽取，获取条件
			String condition = " WHERE 1 = 1 ";
			if(table.getExecuteCondition() != null && !"".equals((table.getExecuteCondition()).trim())){
				condition += "AND " + table.getExecuteCondition();
			} 
			
			try {
				long tabCount = 0;
				logger.info("显示执行查询表"+table.getTableName()+"count(*)条件========="+table.getExecuteCondition());
				if(table.getExecuteCondition() != null && !"".equals((table.getExecuteCondition()).trim())){
					tabCount = Db2Helper.getSourceCountByCondition(table.getTableOwner(), table.getTableName(), sourceConn,table.getExecuteCondition());
				}else{
					tabCount = Db2Helper.getSourceCount(isSysCount, table.getTableOwner(), table.getTableName(), sourceConn);
				}
				
				TableTask table_temp = new TableTask();
				table_temp.setTableId(table_id);
				table_temp.setRetmessage(" ");
				table_temp.setSourceCount(tabCount);
				table_temp.setTargetCount(0L);
				//table_temp.setStatus(8);//8等待
				//TableTaskManager.updateTableTask(table_temp);
				
				if(0 == tabCount){
					table_temp.setStatus(4);//4=成功	
					TableTaskManager.updateTableTask(table_temp);
					logger.info(table.getTableOwner()+"."+table.getTableName()+"数据量为空 ！");
					continue;
				}else{
					table_temp.setStatus(8);//8等待	
					TableTaskManager.updateTableTask(table_temp);
				}
				
				logger.debug(table.getTableOwner()+"."+table.getTableName()+"分页类型:"+maskWay+"获取分页开始....");
				Long startTime = System.currentTimeMillis();
				
				if("MSMODEL".equals(dealModel)){
					applyTableList = baseInfoMapper.getImportApplyTablePageSort(this.task.getTaskName());
					for(Iterator it = applyTableList.iterator();it.hasNext();){
						ApplyTable at = (ApplyTable)it.next();
//						String downloadRange = getDropWhere(at.getDownloadRange());
						String downloadRange = at.getDownloadRange();
						String endStr = "##%%##"+at.getConfigId()+"##%%##"+downloadRange;
						if((at.getTableName()).equals(table.getTableName())&&(at.getTableOwner()).equalsIgnoreCase(table.getTableOwner())){
							//子集抽取，获取条件
							String conditionMs = " ";
							if(at.getDownloadRange() != null && !"".equals(at.getDownloadRange().trim())){
								conditionMs += downloadRange;
							}else{
								conditionMs += " WHERE 1=1 ";
							}
							
							//再次获取脱敏数据总数
							long tabCountMs = 0;
							if(at.getDownloadRange() != null && !"".equals(at.getDownloadRange())){
								tabCountMs = Db2Helper.getSourceCountByCondition(table.getTableOwner(), table.getTableName(), sourceConn,conditionMs);
							}else{
								tabCountMs = Db2Helper.getSourceCount(isSysCount, table.getTableOwner(), table.getTableName(), sourceConn);
							}
							List <String> split_sql_list_ms = new ArrayList<String>();
							
							if(tabCountMs<=table.getSplitNumber()&&tabCountMs!=0){
								
								if(at.getDownloadRange() != null && !"".equals(at.getDownloadRange())){
									split_sql_list_ms.add("select "+super.getColumnsMs(this.task.getTaskName(),table.getTableOwner(),table.getTableName())+" from \""+table.getTableOwner()+"\".\""+table.getTableName()+"\"" + conditionMs);
								}else{
									split_sql_list_ms.add("select "+super.getColumnsMs(this.task.getTaskName(),table.getTableOwner(),table.getTableName())+" from \""+table.getTableOwner()+"\".\""+table.getTableName()+"\"");
								}
							}else{
								if (ContantsUtils.MASK_WAY_PAGING.equalsIgnoreCase(maskWay)||
										ContantsUtils.MASK_WAY_PARTITION.equalsIgnoreCase(maskWay)||
										 ContantsUtils.MASK_WAY_BLOCK.equalsIgnoreCase(maskWay)) { // 分页/分区/分块 都走分页
									if(at.getDownloadRange() != null && !"".equals(at.getDownloadRange())){
										split_sql_list_ms = Db2Helper.getPagingTableSQLByCondition(table.getTableOwner(), 
												table.getTableName(), super.getColumnsMs(this.task.getTaskName(),table.getTableOwner(),table.getTableName()), table.getSplitNumber(), 
												sourceConn,tabCountMs,conditionMs);	
									}else{
										split_sql_list_ms = Db2Helper.getPagingTableSQL(isSysCount,table.getTableOwner(), table
												.getTableName(), super.getColumnsMs(this.task.getTaskName(),table.getTableOwner(),table.getTableName()), table.getSplitNumber(), sourceConn,tabCountMs);
									}
								} 
//								else if (ContantsUtils.MASK_WAY_PARTITION.equalsIgnoreCase(maskWay)) { // 分区
//									if(at.getDownloadRange() != null && !"".equals(at.getDownloadRange())){
//										split_sql_list_ms= Db2Helper.getPartitionsTablePagingSQLByCondition(table.getTableOwner(), table.getTableName(), super.getColumns(table
//												.getTableId()), table.getSplitNumber(), sourceConn,conditionMs,table);
//									}else{
//										split_sql_list_ms= Db2Helper.getPartitionsTablePagingSQL(isSysCount,table.getTableOwner(), table.getTableName(), super.getColumns(table
//												.getTableId()), table.getSplitNumber(), sourceConn,table);
//									}
//								} else if (ContantsUtils.MASK_WAY_BLOCK.equalsIgnoreCase(maskWay)) { // 分块
//									if(at.getDownloadRange() != null && !"".equals(at.getDownloadRange())){
//										split_sql_list_ms=Db2Helper.getBlockPagingSQLByCondition(table.getTableOwner(), table.getTableName(),super.getColumns(table
//												.getTableId()),table.getSplitNumber(),sourceConn,tabCountMs,conditionMs);
//									}else{
//										split_sql_list_ms=Db2Helper.getBlockPagingSQL(isSysCount,table.getTableOwner(), table.getTableName(),super.getColumns(table
//												.getTableId()),table.getSplitNumber(),sourceConn,tabCountMs);
//									}
//								} 
								else if (ContantsUtils.MASK_WAY_SHELL_TOOL
										.equalsIgnoreCase(maskWay)) { // shell工具
					
								}
							}
							for(Iterator itt = split_sql_list_ms.iterator();itt.hasNext();){
								if(split_sql_list==null){
									split_sql_list= new ArrayList<String>();
								}
								String sqlStr = (String)itt.next();
								split_sql_list.add(sqlStr+endStr);
							}
						}
					}
				}else{
					if(tabCount<=table.getSplitNumber()){
						split_sql_list= new ArrayList<String>();
						if(table.getExecuteCondition() != null && !"".equals(table.getExecuteCondition())){
							split_sql_list.add("select "+super.getColumns(table.getTableId())+" from \""+table.getTableOwner()+"\".\""+table.getTableName()+"\"" + condition);
						}else{
							split_sql_list.add("select "+super.getColumns(table.getTableId())+" from \""+table.getTableOwner()+"\".\""+table.getTableName()+"\"");
						}
					}else{
						if (ContantsUtils.MASK_WAY_PAGING.equalsIgnoreCase(maskWay)) { // 分页
							if(table.getExecuteCondition() != null && !"".equals(table.getExecuteCondition())){
								split_sql_list = Db2Helper.getPagingTableSQLByCondition(table.getTableOwner(), 
										table.getTableName(), super.getColumns(table.getTableId()), table.getSplitNumber(), 
										sourceConn,tabCount,condition);	
							}else{
								split_sql_list = Db2Helper.getPagingTableSQL(isSysCount,table.getTableOwner(), table
										.getTableName(), super.getColumns(table
												.getTableId()), table.getSplitNumber(), sourceConn,tabCount);
							}
						} else if (ContantsUtils.MASK_WAY_PARTITION.equalsIgnoreCase(maskWay)) { // 分区
							if(table.getExecuteCondition() != null && !"".equals(table.getExecuteCondition())){
								split_sql_list= Db2Helper.getPartitionsTablePagingSQLByCondition(table.getTableOwner(), table.getTableName(), super.getColumns(table
										.getTableId()), table.getSplitNumber(), sourceConn,condition,table);
							}else{
								split_sql_list= Db2Helper.getPartitionsTablePagingSQL(isSysCount,table.getTableOwner(), table.getTableName(), super.getColumns(table
										.getTableId()), table.getSplitNumber(), sourceConn,table);
							}
						} else if (ContantsUtils.MASK_WAY_BLOCK.equalsIgnoreCase(maskWay)) { // 分块
							if(table.getExecuteCondition() != null && !"".equals(table.getExecuteCondition())){
								split_sql_list=Db2Helper.getBlockPagingSQLByCondition(table.getTableOwner(), table.getTableName(),super.getColumns(table
										.getTableId()),table.getSplitNumber(),sourceConn,tabCount,condition);
							}else{
								split_sql_list=Db2Helper.getBlockPagingSQL(isSysCount,table.getTableOwner(), table.getTableName(),super.getColumns(table
										.getTableId()),table.getSplitNumber(),sourceConn,tabCount);
							}
						} else if (ContantsUtils.MASK_WAY_SHELL_TOOL
								.equalsIgnoreCase(maskWay)) { // shell工具
			
						}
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
			//判断行数是否为零，如果为零则跳过执行
			logger.info(">>脱敏>>::"+(null==split_sql_list || split_sql_list.size()<=0));

			
			//分页sql插入分页表
			TablePagingMapper tpm = (TablePagingMapper) SpringUtil.getBean("tablePagingMapper");
			if("MSMODEL".equals(dealModel)){
				for(int i=0;i<split_sql_list.size();i++){
					if(this.pool.IS_POOL_STOP){
						break tableTaskList;
					}
					String pagesqlall = split_sql_list.get(i);
					String[] pagesqlalls = pagesqlall.split("##%%##",-1);
					//sql语句
					String pagesql = pagesqlalls[0];
					//同名表sql区分序号
					String ids = pagesqlalls[1];
					//table条件
					String conditions = pagesqlalls[2];
					//子集抽取
//					if(conditions != null && !"".equals(conditions)){
//						pagesql = "select "+super.getColumns(table.getTableId())+" from (" + pagesqlalls[0] + ") where " + conditions;
//					}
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
					tablePaging.setAttribute3(ids);
					tpm.insert(tablePaging);
				}
			}else{
				for(int i=0;i<split_sql_list.size();i++){
					if(this.pool.IS_POOL_STOP){
						break tableTaskList;
					}
					String pagesql = split_sql_list.get(i);
					//子集抽取
					if(table.getExecuteCondition() != null && !"".equals(table.getExecuteCondition())){
						pagesql = "select "+super.getColumns(table.getTableId())+" from (" + split_sql_list.get(i) + ") " +
								"where 1=1 and " + table.getExecuteCondition();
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
			}
			
			
			this.run_table_task(table,separator,fileCharset,dataFileAbsolutePath,isgenHeaderToDataFile,isMergeFile);

		}

		// 4.检查线程池状态(及任务结束修改状态)
		super.checkTaskState(this.pool, isTaskRun,this.task, isTableTaskRun, this.tableTask);
		//用户行为日志记录
		UbLogUtils.insertUbLog(users,isTableTaskRun?tableTask.getTableId():task.getId(),isTableTaskRun);
		//更新脱敏到文件的数量
		//super.updateTableTaskTargetCount(amountOfWritedToFile);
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
		
		
		if("MSMODEL".equals(dealModel)){
			// 源文件的目录
			String delSourcePath = targetTableOwner+File.separator+this.task.getTaskName()+"_";
			//合并完成删除表目录
			File pathFile = new File(delSourcePath);
			if(pathFile.exists() && pathFile.isDirectory()){
//				pathFile.delete();
				super.deleteHistoryFile(pathFile);
			}
			if(pathFile.exists()){
				logger.error("源路径"+delSourcePath+"删除失败！");
			}
			super.updateTaskStatus(this.task);
		}
		
	}


	/**
	 * DB2 load方式库到文件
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
	 */
	private void run_table_task_exp(Task task,TableTask table, String tableName,String absolutePath,
			boolean isMerge, String genHeader, String separator,
			String fileSuffix, String fileCharset,SourceTargetDef sot) {
		String cols = super.getColumns(table.getTableId());
		// 分页方式update
		DB2ToFileExportLoadThread expThread = new DB2ToFileExportLoadThread(task,table,tableName,absolutePath,
				isMerge, genHeader, separator,fileSuffix, fileCharset,cols,realPath,sot);
		while(true){
			if(this.pool.IS_POOL_STOP){
				logger.info("任务终止，添加线程终止...");
				break;
			}
			try {
				Thread.sleep(1000);
			} catch (InterruptedException e) {
				e.printStackTrace();
			}
			if(this.pool.taskQueue.size()<=ContantsUtils.QUEUE_SIZE){
				this.pool.addExecuteTask(expThread);
				logger.info("DB2:"+table.getTableOwner()+"."+ table.getTableName()+"库到文件线程加入线程池..");
				break;
			}
			
		}
	}

	/**
	 * 执行表任务
	 * @param tableTask
	 */
	public void run_table_task(TableTask tableTask,String separator,String fileCharset,String path,boolean whetherCreateColumnName,String isMergeFile) {

	    TablePagingMapper tpm = (TablePagingMapper) SpringUtil.getBean("tablePagingMapper");
	    List<TablePaging> list = tpm.getTablePagingListByTableIdAndPagingType(tableTask.getTableId(),2);
		
		StringBuffer partitioninfo = new StringBuffer();
		addTask:for (int i = 0; i < list.size(); i++) {
			File file = null;
			try {
				if("MSMODEL".equals(dealModel)){
					file = super.createPathAndFileMs(path,tableTask,i);
				}else{
					file = super.createPathAndFile(path,tableTask,i);
				}
				
			} catch (Exception e) {
				TableTask table_failure = new TableTask();
				table_failure.setTableId(tableTask.getTableId());
				table_failure.setEndDate(new Date());
				table_failure.setLastUpdatedBy(users.getUserId());
				table_failure.setLastUpdateDate(new Date());
				logger.error("创建目标文件异常 ："+path+e.getMessage());
				table_failure.setRetmessage(StringUtils.getRetMessage("创建目标文件异常 ："+path+e.getMessage(),300));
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
					for(int y = 0;y < list2.size();y++){
						String sql = list2.get(y).trim();
						String sql2 = tablePaging.getQuerysql().trim();
						if(sql.equals(sql2)){
							if("MSMODEL".equals(dealModel)){
								partitioninfo.append("分区："+key+"，文件："+(tableTask.getTableOwner()+"."+tableTask.getTableName()+"_"+i)+"\r\n");
							}else{
								partitioninfo.append("分区："+key+"，文件："+(tableTask.getTableName()+"_"+i)+"\r\n");
							}
							
						}
					}
				}
			}
			
			Db2ToFileThread thread = null;
			if("MSMODEL".equals(dealModel)){
				thread = new Db2ToFileThread(i,pool,task,
						tableTask, task.getSourceId(), tableTask.getTableOwner(), tableTask.getTableName(),
						task.getTargetId(),
						tableTask.getTargetTableOwner(), tableTask
								.getTargetTableName(), tablePaging.getQuerysql(),
						tablePaging.getId(), isTaskRun,this.realPath,fileCharset,file,separator,whetherCreateColumnName,dealModel,tablePaging.getAttribute3());
			}else{
				thread = new Db2ToFileThread(i,pool,task,
						tableTask, task.getSourceId(), tableTask.getTableOwner(), tableTask.getTableName(),
						task.getTargetId(),
						tableTask.getTargetTableOwner(), tableTask
								.getTargetTableName(), tablePaging.getQuerysql(),
						tablePaging.getId(), isTaskRun,this.realPath,fileCharset,file,separator,whetherCreateColumnName);
			}
			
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
					logger.info("DB2:"+tableTask.getTableOwner()+"."+ tableTask.getTableName()+"库到文件线程"+i+"加入线程池..");
					break;
				}
				
			}
		}
		
		/*生成分区信息
		if(partitioninfo != null && partitioninfo.length() > 0 && "N".equals(isMergeFile)){
			FileUtils.saveFile(path+File.separator+tableTask.getTableName()+".part", partitioninfo.toString());
		}
		*/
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
		String isNullTableSql = "select count(*) from "+"(select * from " +tableName+" where 1 = 1 FETCH FIRST 1 ROW only)";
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
	/**
	 * MS脱敏模式--去掉where字符
	 * @param saMapStr
	 * @return
	 */
	public String getDropWhere(String saMapStr){
		saMapStr = " "+saMapStr+" ";
		String wordReg = " (?i)where ";//用(?i)来忽略大小写  
		StringBuffer sb = new StringBuffer();  
		Matcher matcher = Pattern.compile(wordReg).matcher(saMapStr);  
		while(matcher.find()){  
			 matcher.appendReplacement(sb, " ");//保证原文的大小写没有发生变化  
			 matcher.appendTail(sb);  
			 saMapStr = sb.toString();  
		}
		return saMapStr;
	}
}
