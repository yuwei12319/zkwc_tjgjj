package com.informix.mask.informix2file;

import java.io.File;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import org.apache.log4j.Logger;

import com.core.mask.DbToFileTask;
import com.core.mask.TableTaskManager;
import com.core.mask.TaskManager;
import com.core.pool.ThreadPool;
import com.core.utils.ConnectionBroker;
import com.core.utils.ContantsUtils;
import com.core.utils.FileUtils;
import com.core.utils.Helper;
import com.core.utils.StringUtils;
import com.core.utils.UbLogUtils;
import com.informix.utils.InformixUtils;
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
 * informix   库到文件脱敏主任务
 * @author zhangxiaoshan
 *
 */
public class InformixToFileTask extends DbToFileTask  {

	Logger logger = Logger.getLogger(InformixToFileTask.class);

	Task task = null;
	TableTask tableTask = null;
	ThreadPool pool = null;
	Users users = null;

	boolean isTaskRun = false; // 任务线程池
	boolean isTableTaskRun = false; // 表任务线程池
	String realPath = null;
	
	boolean startFlag=false;
	public InformixToFileTask(ThreadPool pool, Task task, Users users,String realPath,Boolean flag) {
		this.pool = pool;
		this.task = task;
		this.users = users;
		this.isTaskRun = true;
		this.realPath = realPath;
		this.startFlag=flag;
	}

	public InformixToFileTask(ThreadPool pool, Task task, TableTask tableTask,Users users,String realPath) {
		this.pool = pool;
		this.task = task;
		this.tableTask = tableTask;
		this.users = users;
		this.isTableTaskRun = true;
		this.realPath = realPath;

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

	public void run() {

		// 初始化资源
		Connection sourceConn = getDbConnection(this.task.getSourceId());
		// 得到脱敏或迁移表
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
		
		// 设置状态及开始时间,结束时间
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
		boolean isgenSqlB = isGenSql.equals("Y")? true : false;
		
		//3 根据任务的Attribute6获得是否合并文件
		
		String isMergeFile = this.task.getAttribute6();
		boolean isMerge = isMergeFile.equals("Y")? true : false;
		
		//4是否生成头文件 y  有头     n 无头有列     t 无头无列
		String genHeader = sot.getFileHeader();
		boolean isgenHeader = genHeader.equalsIgnoreCase("Y")? true : false;
		boolean isgenHeaderToDataFile = genHeader.equalsIgnoreCase("N")? true : false;
		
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
		//分页sql插入分页表
		TablePagingMapper tpm = (TablePagingMapper) SpringUtil.getBean("tablePagingMapper");
		tableTaskList:for (TableTask table : list) {
			boolean tag = false;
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
				tableTask_end.setStatus(5);// 4=成功
				//tableTask_end.setSourceCount(0l);
				tableTask_end.setStartDate(new Date());
				tableTask_end.setEndDate(new Date());
				tableTask_end.setRetmessage(StringUtils.getRetMessage("判断源表是否为空异常::"+e.getMessage(), 300));
				TableTaskManager.updateTableTask(tableTask_end);
				continue;
			}
			
			logger.info("任务["+this.task.getTaskName()+"]>>>>>>>>>>判断表是否为空表["+tableName+"]结束!结果[false为空!]:"+isTableNull);
			
			List<String> split_sql_list =null;
			
			if(isMerge){
				//合并文件的路径为 c:/usr/databaseName/tableName
				absolutePath = table.getTargetTableOwner()+File.separator+table.getTableOwner() +File.separator+table.getTableName();
			}else{
				//不合并文件的路径为 c:/usr/databaseName/tableName/tableName
				absolutePath = table.getTargetTableOwner()+File.separator+table.getTableOwner()+ File.separator+table.getTableName() + File.separator + table.getTableName();
			}
			String dataFileAbsolutePath  = table.getTargetTableOwner()+File.separator+table.getTableOwner()+ File.separator + table.getTableName() ;
			if(isTaskRun){
				File f = new File(absolutePath);
				super.deleteHistoryFile(f);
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
				tableTask_end.setSourceCount(0l);
				tableTask_end.setStartDate(new Date());
				tableTask_end.setEndDate(new Date());
				tableTask_end.setRetmessage("retCode=9064;retMessage="+tableName+"数据量为空");
				TableTaskManager.updateTableTask(tableTask_end);
				continue;
			}
			//子集抽取，获取条件
			String condition = " WHERE 1 = 1 ";
			if(table.getExecuteCondition() != null && !"".equals(table.getExecuteCondition())){
				condition += "AND " + table.getExecuteCondition();
			}
			
			try {
				long tabCount = 0;
				if(table.getExecuteCondition() != null && !"".equals(table.getExecuteCondition())){
					tabCount = InformixUtils.getSourceCountByCondition(table.getTableOwner(), table.getTableName(), sourceConn,condition);
				}else{
					tabCount = InformixUtils.getSourceCount(isSysCount, table.getTableOwner(), table.getTableName(), sourceConn);
				}
				
				TableTask table_temp = new TableTask();
				table_temp.setTableId(table_id);
				table_temp.setRetmessage(" ");
				table_temp.setSourceCount(tabCount);
				table_temp.setTargetCount(0L);
				table_temp.setStatus(8);//8等待
				TableTaskManager.updateTableTask(table_temp);
				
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
					
					//没有
				}else if (ContantsUtils.MASK_WAY_HLOAD.equalsIgnoreCase(maskWay)) { // HLOAD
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
					split_sql_list = new ArrayList<String>();
					split_sql_list.add("select * from "+table.getTableOwner()+"."+table.getTableName());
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
			if (!ContantsUtils.MASK_WAY_HLOAD.equalsIgnoreCase(maskWay)) {
				super.deleteTablePagingByTableId(table.getTableId());
			}
			//判断行数是否为零，如果为零则跳过执行
			logger.info(">>脱敏>>::"+(null==split_sql_list || split_sql_list.size()<=0));

			
			//分页sql插入分页表
			if(null != split_sql_list && split_sql_list.size()>=1){
				for(int i=0;i<split_sql_list.size();i++){
					if(this.pool.IS_POOL_STOP){
						break tableTaskList;
					}
					String pagesql = split_sql_list.get(i);
					//子集抽取
					if(table.getExecuteCondition() != null && !"".equals(table.getExecuteCondition())){
						pagesql = "select "+super.getColumns(table.getTableId())+" from (" + split_sql_list.get(i) + ") where " + table.getExecuteCondition();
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

	}

	/**
	 * 执行表任务
	 * @param tableTask
	 */
	public void run_table_task(TableTask tableTask,String separator,String fileCharset,String path,boolean whetherCreateColumnName,String isMergeFile) {

	    TablePagingMapper tpm = (TablePagingMapper) SpringUtil.getBean("tablePagingMapper");
	    
	    Integer[] types = {2,4};
	    
	    List<TablePaging> list = tpm.getTablePagingListByTableIdAndPagingTypes(tableTask.getTableId(),types);
	    //查询数据库字符集
		SourceTargetDefMapper source = (SourceTargetDefMapper) SpringUtil.getBean("sourceTargetDefMapper");
		SourceTargetDef t = source.selectByPrimaryKey(this.task.getTargetId());
		String fileSeparator = FileUtils.getFileSeparator(t.getFileSeparator());
		String header = t.getFileHeader();
		String fileSuffix = t.getFileSuffix();
		
		
		if(!tableTask.getMaskWay().equals("10")){
			if("N".equalsIgnoreCase(header)){
				whetherCreateColumnName =true;
			}else{
				//super.writeHeaderFileRw(path,t,tableTask);
			}
		}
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
							/*HloadInformixtoFileThread thread = new HloadInformixtoFileThread(0,pool,task,
									tableTask, task.getSourceId(), tableTask.getTableOwner(),
									tableTask.getTableName(),task.getTargetId(),
									tableTask.getTargetTableOwner(), tableTask.getTargetTableName(),
									null,
									null, isTaskRun,this.realPath,fileCharset,fileSeparator,fileSuffix,header);*/
						//	this.pool.addExecuteTask(thread);
							
						}else{
							
							/*InformixUnloadAndMasked2File thread = new 	InformixUnloadAndMasked2File( pool,task,tableTask, task.getSourceId(),
									tableTask.getTableOwner(), tableTask.getTableName(),
									tableTask.getTargetTableOwner(), tableTask.getTargetTableName(),isTaskRun,
									this.realPath,fileCharset,file,fileSeparator,whetherCreateColumnName);*/
							
							
							InformixToFileThread thread = new InformixToFileThread(i,pool,task,
									tableTask, task.getSourceId(), tableTask.getTableOwner(), tableTask.getTableName(),
									task.getTargetId(),
									tableTask.getTargetTableOwner(), tableTask
											.getTargetTableName(), tablePaging.getQuerysql(),
									tablePaging.getId(), isTaskRun,this.realPath,fileCharset,file,separator,whetherCreateColumnName);
							this.pool.addExecuteTask(thread);
						}
						
						logger.info("INFORMIX:"+tableTask.getTableOwner()+"."+ tableTask.getTableName()+"库到文件线程"+i+"加入线程池..");
						break;
					}

					
				}
				

		}
		

}
	public boolean isNull(Connection conn,String tableName)throws Exception{
		boolean isNull =false;
		//select first 1 * from
		tableName =tableName.replace("\"", "");
		String isNullTableSql = "select first 1 * from " +tableName;
		Statement st = null;
		ResultSet rs = null;
		
		try{
			st = conn.createStatement();
			rs= st.executeQuery(isNullTableSql);
			if(rs!=null&&rs.next()){
				isNull = true;
			}
		}catch(Exception e){
			e.printStackTrace();
			logger.error("retCode=9064;retMessage="+tableName+"判断表是否为空异常:"+e.getMessage());
			throw new Exception(e);
		}finally{
			if(rs!=null){
				try {
					rs.close();
				} catch (SQLException e) {
					e.printStackTrace();
				}
			}
			if(st!=null){
				try {
					st.close();
				} catch (SQLException e) {
					e.printStackTrace();
				}
			}
		}
		return isNull;
	}
}
