package com.db2dpf.mask.db2tofile;


import java.io.File;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Date;
import java.util.LinkedList;
import java.util.List;

import org.apache.log4j.Logger;

import com.core.mask.DbToFileTask;
import com.core.mask.TableTaskManager;
import com.core.mask.TaskManager;
import com.core.pool.ThreadPool;
import com.core.utils.ConnectionBroker;
import com.core.utils.ContantsUtils;
import com.core.utils.FileUtils;
import com.core.utils.UbLogUtils;
import com.db2.utils.Db2Helper;
import com.db2dpf.utils.Db2DpfHelper;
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
/**
 * db2 库到文件任务线程
 * 
 * @author zhangxiaoshan
 *
 */
public class PartationDb2ToFileTask extends DbToFileTask {

	Logger logger = Logger.getLogger(PartationDb2ToFileTask.class);

	Task task = null;
	TableTask tableTask = null;
	ThreadPool pool = null;
	Users users = null;

	boolean isTaskRun = false; // 任务线程池
	boolean isTableTaskRun = false; // 表任务线程池
	String realPath = null;
	
	boolean startFlag=false;//启动任务的开关,重启为执行所有任务,启动是执行除了成功之外的
	public PartationDb2ToFileTask(ThreadPool pool, Task task, Users users,String realPath,Boolean flag) {
		this.pool = pool;
		this.task = task;
		this.users = users;
		this.isTaskRun = true;
		this.realPath = realPath;
		this.startFlag=flag;
	}

	public PartationDb2ToFileTask(ThreadPool pool, Task task, TableTask tableTask,Users users,String realPath) {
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
		ConnectionBroker ob = new ConnectionBroker();
		Connection conn = null;
		try {
			conn = ob.makeDB2Connection(sourceTargetId);
		} catch (Exception e) {
			e.printStackTrace();
		}
		return conn;
	}

	@SuppressWarnings("unchecked")
	public LinkedList prepareThread(String source_Owner) {

		return null;
	}

	

	public void run() {

		// 1.初始化资源
		Connection sourceConn = getDbConnection(this.task.getSourceId());
		// 2.得到脱敏或迁移表
		List<TableTask> list = null;
		// 查询只包含脱敏的任务表
		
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

		
		TaskHis taskHis = null;
		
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
		
		//文件后缀
		String fileSuffix = sot.getFileSuffix();
		separator = FileUtils.getControlCharacterFileSeparator(separator);
		
		//文件字符集
		String fileCharset= sot.getFileCharset();
		
		//5 sql 或者 头文件 或者数据文件的路径
		String absolutePath = "";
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
			String condition = "";
			if(table.getExecuteCondition() != null && !"".equals(table.getExecuteCondition())){
				condition += "AND " + table.getExecuteCondition();
			}
			
			try {
				if(null == sourceConn || sourceConn.isClosed()){
					logger.error(table.getTableOwner()+"."+table.getTableName()+"源连接为空!重新获取连接!");
					sourceConn = getDbConnection(this.task.getSourceId());
				}
				logger.info("DB2分区库:"+table.getTableOwner()+"."+ table.getTableName()+"获取表大小开始::");
				long tabCount = 0L;
				try{
					if(table.getExecuteCondition() != null && !"".equals(table.getExecuteCondition())){
						tabCount = Db2Helper.getSourceCountByCondition(table.getTableOwner(), table.getTableName(), sourceConn," WHERE 1 = 1 "+condition);
					}else{
						tabCount = Db2Helper.getSourceCount(isSysCount, table.getTableOwner(), table.getTableName(), sourceConn);
					}
				}catch(Exception e){
					logger.error(table.getTableOwner()+"."+table.getTableName()+"获取源表数据量异常::"+e.getMessage()+"重新获取下数据库连接!");
					sourceConn = getDbConnection(this.task.getSourceId());
					tabCount = Db2Helper.getSourceCount(isSysCount, table.getTableOwner(), table.getTableName(), sourceConn);
				}
				logger.info("DB2分区库:"+table.getTableOwner()+"."+ table.getTableName()+"获取表大小结束::"+tabCount);
				
				TableTask table_temp = new TableTask();
				table_temp.setTableId(table_id);
				table_temp.setRetmessage(" ");
				table_temp.setSourceCount(tabCount);
				table_temp.setTargetCount(0L);
				table_temp.setStatus(8);//8等待
				TableTaskManager.updateTableTask(table_temp);
				
				logger.debug(table.getTableOwner()+"."+table.getTableName()+"分页类型:"+maskWay+"获取分页开始....");
				Long startTime = System.currentTimeMillis();
				if (ContantsUtils.MASK_WAY_PAGING.equalsIgnoreCase(maskWay)) { // 表大小 小于小表走分页
					if (table.getExecuteCondition() != null	&& !"".equals(table.getExecuteCondition())) {
						split_sql_list = Db2DpfHelper.getPagingTableSQLByCondition(table.getTableOwner(),table.getTableName(), 
								super.getColumns(table.getTableId()),table.getSplitNumber(), sourceConn,tabCount, condition);
					} else {
						split_sql_list = Db2DpfHelper.getPagingTableSQL(isSysCount, table.getTableOwner(),
								table.getTableName(), super.getColumns(table.getTableId()),	table.getSplitNumber(), sourceConn, 
								tabCount);
					}
				} else if (ContantsUtils.MASK_WAY_PARTITION
						.equalsIgnoreCase(maskWay)) { // 分区
					if (table.getExecuteCondition() != null	&& !"".equals(table.getExecuteCondition())) {
						split_sql_list = Db2DpfHelper.getPartitionsTablePagingSQLByCondition(table.getTableOwner(),
										table.getTableName(), super.getColumns(table.getTableId()),	table.getSplitNumber(), sourceConn,	condition);
					} else {
						split_sql_list = Db2DpfHelper.getPartitionsTablePagingSQL(isSysCount, table.getTableOwner(),
								table.getTableName(), super.getColumns(table.getTableId()),	table.getSplitNumber(), sourceConn);
					}
				} else if (ContantsUtils.MASK_WAY_DB2DPF.equalsIgnoreCase(maskWay)) { //表大小 大于小表走db2dpf专用分页方式
					logger.info("DB2分区库:"+table.getTableOwner()+"."+ table.getTableName()+"表大小 大于小表走db2dpf专用分页方式::");
					if (table.getExecuteCondition() != null	&& !"".equals(table.getExecuteCondition())) {
						split_sql_list = Db2DpfHelper.getAllColsPartitionPagingSQLByCondition(table.getTableOwner(), table.getTableName(), super.getColumns(table
								.getTableId()), sourceConn ,tabCount ,condition);
					} else {
						split_sql_list = Db2DpfHelper.getAllColsPartitionPagingSQL(table.getTableOwner(), table.getTableName(), super.getColumns(table
								.getTableId()), sourceConn ,tabCount);
					}
				}
				Long endTime = System.currentTimeMillis();
				logger.debug(table.getTableOwner()+"."+table.getTableName()+"分页类型:"+maskWay+"获取分页结束!用时:"+(endTime-startTime)/1000+"秒");
			} catch (Exception e) {
				e.printStackTrace();
				TableTask table_failure = new TableTask();
				table_failure.setTableId(table.getTableId());
				table_failure.setEndDate(new Date());
				table_failure.setLastUpdatedBy(users.getUserId());
				table_failure.setLastUpdateDate(new Date());
				table_failure.setRetmessage("获取线程分割sql失败："+e.getMessage());
				table_failure.setStatus(5);// 5失败
				TableTaskManager.updateTableTask(table_failure);
				continue;
			}
			
			// 删除分页线程记录
			super.deleteTablePagingByTableId(table.getTableId());
			//判断行数是否为零，如果为零则跳过执行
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
			
			this.run_table_task(table,separator,fileCharset,dataFileAbsolutePath,isgenHeader,isMergeFile);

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

	}
	/**
	 * 执行表任务
	 * @param tableTask
	 */
	public void  run_table_task(TableTask tableTask,String separator,String fileCharset,String path,boolean whetherCreateColumnName,String isMergeFile) {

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
						return;
					}
					TablePaging tablePaging =(TablePaging)list.get(i);
					PartationDb2ToFileThread thread = new PartationDb2ToFileThread(i,pool,task,
							tableTask, task.getSourceId(), tableTask.getTableOwner(), tableTask.getTableName(),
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
							logger.info("DB2:"+tableTask.getTableOwner()+"."+ tableTask.getTableName()+"库到文件线程"+i+"加入线程池..");
							break;
						}

						
					}
					

			}
			

	}

}
