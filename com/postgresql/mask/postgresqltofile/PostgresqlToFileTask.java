package com.postgresql.mask.postgresqltofile;

import java.io.File;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Date;
import java.util.List;
import java.util.Map;

import org.apache.log4j.Logger;

import beans.JavaClassReaderInterface;

import com.core.mask.DbToFileTask;
import com.core.mask.TableTaskManager;
import com.core.mask.TaskManager;
import com.core.pool.ThreadPool;
import com.core.utils.ConnectionBroker;
import com.core.utils.ContantsUtils;
import com.core.utils.FileUtils;
import com.core.utils.Helper;
import com.core.utils.UbLogUtils;
import com.postgresql.mask.copy.PostgreSQLDatabase;
import com.postgresql.mask.copy.PostgreSQLProfile;
import com.postgresql.mask.copy.pgtofile.PgToFileThread;
import com.postgresql.utils.PostgresqlHelper;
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

public class PostgresqlToFileTask extends DbToFileTask{

	Logger logger = Logger.getLogger(PostgresqlToFileTask.class);

	Task task = null;
	TableTask tableTask = null;
	ThreadPool pool = null;
	Users users = null;

	boolean isTaskRun = false; // 任务线程池
	boolean isTableTaskRun = false; // 表任务线程池
	String realPath = null;
	
	boolean startFlag=false;//启动任务的开关,重启为执行所有任务,启动是执行除了成功之外的
	public PostgresqlToFileTask(ThreadPool pool, Task task, Users users,String realPath,Boolean flag) {
		this.pool = pool;
		this.task = task;
		this.users = users;
		this.isTaskRun = true;
		this.realPath = realPath;
		this.startFlag=flag;
	}

	public PostgresqlToFileTask(ThreadPool pool, Task task, TableTask tableTask,Users users,String realPath) {
		this.pool = pool;
		this.task = task;
		this.tableTask = tableTask;
		this.users = users;
		this.isTableTaskRun = true;
		this.realPath = realPath;

	}


	@Override
	public Connection getDbConnection(String sourceTargetId) {
		ConnectionBroker  ob = new ConnectionBroker();
		Connection conn = null;
		try {
			conn = ob.makePostgresqlConnection(sourceTargetId);
		} catch (Exception e) {
			e.printStackTrace();
		}
		return conn;
	}

	public void run() {

		TaskHis taskHis = null;
		// 1.初始化资源
		Connection sourceConn = getDbConnection(this.task.getSourceId());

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
		//	TaskManager.updateTaskStatus(this.task.getId(), 3);//主任务也设置同步为执行中	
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
		separator = FileUtils.getControlCharacterFileSeparator(separator);
		
		//文件后缀
		String fileSuffix = sot.getFileSuffix();
		
		//文件字符集
		String fileCharset= sot.getFileCharset();
		
		//5 sql 或者 头文件 或者数据文件的路径
		String absolutePath = "";
		tableTaskList:for (TableTask table : list) {
			super.insertBranchHis(taskHis, table);//插入表任务
			table_id = table.getTableId();
			
			//d.更新表任务状态，开始时间,清空结束时间
			TableTaskManager.updatNullTableTaskExecuteCount(table.getTableId());//清空复核数量
			TableTaskManager.updateNullTableTaskStartDate(table_id);//清空开始时间
			TableTaskManager.updateNullTableTaskEndDate(table_id);//清空结束时间
			// c.选择具体业务方法
			String maskWay = table.getMaskWay();
			
			String isSysCount = table.getIsSysCount();
			
			String tableName = "\"" + table.getTableOwner() + "\".\""	+ table.getTableName() + "\"";
			
			List<String> split_sql_list =null;
			
			String sql = table.getCreateTableSql();
			if(ContantsUtils.MASK_WAY_PGCOPY.equalsIgnoreCase(maskWay) || isMerge){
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
			
			long tabCount = 0L;
			//获取原表数据量
			try {
				if(null == sourceConn || sourceConn.isClosed()){
					logger.error(table.getTableOwner()+"."+table.getTableName()+"源连接为空!重新获取连接!");
					sourceConn = getDbConnection(this.task.getSourceId());
				}
				if(table.getExecuteCondition() != null && !"".equals(table.getExecuteCondition())){
					tabCount = PostgresqlHelper.getSourceCountByCondition(table.getTableOwner(), table.getTableName(), sourceConn, condition);
				}else{
					tabCount = PostgresqlHelper.getSourceCount(isSysCount, table.getTableOwner(), table.getTableName(), sourceConn);
				}
			} catch (SQLException e) {
				logger.error(table.getTableOwner()+"."+table.getTableName()+"获取原表数据异常::"+e.getMessage());
				TableTaskManager.updateFinishTableTask(table_id,5,"获取原表数据异常::"+e.getMessage(),users.getUserId());
				Helper.insertTableErrorInf(task, table,"", "", "", 0, "获取原表数据异常:"+e.getMessage());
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
			
			
			
			try {
				logger.debug(table.getTableOwner()+"."+table.getTableName()+"分页类型:"+maskWay+"获取分页开始....");
				Long startTime = System.currentTimeMillis();
				//获取分页sql
				if (ContantsUtils.MASK_WAY_PAGING.equalsIgnoreCase(maskWay) || "8".equalsIgnoreCase(maskWay)) { // 分页
					//子集抽取
					if(table.getExecuteCondition() != null && !"".equals(table.getExecuteCondition())){
						split_sql_list = PostgresqlHelper.getPagingTableSQLByCondition(table.getTableOwner(), table
								.getTableName(), super.getColumns(table
								.getTableId()), table.getSplitNumber(), sourceConn,tabCount,condition);	
					}else{
						split_sql_list = PostgresqlHelper.getPagingTableSQL(isSysCount,table.getTableOwner(), table
								.getTableName(), super.getColumns(table
										.getTableId()), table.getSplitNumber(), sourceConn,tabCount);	
					}
				}else if(ContantsUtils.MASK_WAY_PGCOPY.equalsIgnoreCase(maskWay)
						||"7".equalsIgnoreCase(maskWay)){//copy方式
					this.run_copy_table_task(table,task,condition,tabCount);
					continue;
				}else if (ContantsUtils.MASK_WAY_BLOCK.equalsIgnoreCase(maskWay)) { // 分块
					logger.error("暂不支持分块脱敏");
					throw new SQLException();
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
	 * copy方式脱敏到文件
	 * @param table
	 * @param task2
	 * @param condition
	 * @param tabCount 
	 */
	private void run_copy_table_task(TableTask table, Task task2,
			String condition, long tabCount) {

		// 获取源和目标的连接
		SourceTargetDef sourceDef = this.getConnectionInfo(task.getSourceId());
		// 创建源
		PostgreSQLDatabase psqldb_source = new PostgreSQLDatabase(sourceDef
				.getIpAddress(), sourceDef.getPortNumber() + "", sourceDef
				.getDatabaseName(), sourceDef.getDatabaseUser(), sourceDef
				.getDatabasePassword());
		//文件目标
		SourceTargetDef targetDef = this.getConnectionInfo(task.getTargetId());
		 //查询数据库字符集
		String fileCharacter=targetDef.getFileCharset();
		String path = table.getTargetTableOwner()+table.getTableOwner();
		//创建目标文件夹
		File dir = new File(path+File.separator);
		if(!dir.isDirectory()){
			dir.mkdirs();
		}
		//创建头文件
		super.writeHeaderFile(targetDef, table);
		if(tabCount == 0){
			//处理空文件
			super.handleNullTable(task2, table, "Y");
			//生成一个空数据文件
			TableTask tableTask_end = new TableTask();
			tableTask_end.setTableId(table.getTableId());
			tableTask_end.setStatus(4);// 4=成功
			tableTask_end.setStartDate(new Date());
			tableTask_end.setEndDate(new Date());
			tableTask_end.setTargetCount(0L);
			tableTask_end.setRetmessage("retCode=9064;retMessage="+table.getTableName()+"数据量为空");
			TableTaskManager.updateTableTask(tableTask_end);
		}
		// 获取执行线程数
		Integer threadCount = 1;

		String interfaceUrl = this.realPath + "/WEB-INF/classes/beans/";// set算法接口的路径
		String LOG_FILE_PATH = ParamUtil.getParamValue("LOG_FILE_PATH");
		
		// 设置参数
		PostgreSQLProfile profile = new PostgreSQLProfile();
		profile.setThreadNumber(threadCount);// 线程数
		profile.setLogFilePath(LOG_FILE_PATH);
		profile.setInterfaceUrl(interfaceUrl);
		// profile.setSectionLineCount(10000);
		// 分区表名
		String loadName = "\"" + table.getTableOwner() + "\".\""
				+ table.getTableName() + "\"";

		profile.setLoadTable(loadName);
		profile.setLoadTableSql("select * from "+loadName+condition);
		//目标表名放入路径信息
		profile.setTargetTable(path);
	//	profile.setDelimiter(FileUtils.getFileSeparator(targetDef.getFileSeparator()));
		//wangmin  20200610
		profile.setDelimiter("\001");
		Helper helper = new Helper();
		// 获取列名和算法名称的map
		Map<String, String> maskInfo = null;
		Map<String, JavaClassReaderInterface[]> ruleAssignsMap = null;
		try {
			maskInfo = helper.getMaskInfo(table.getTableId());
			ruleAssignsMap = helper.getRuleAssignsMap(LOG_FILE_PATH,
					interfaceUrl, table.getTableId(), threadCount);
		} catch (Exception e) {
			TableTask table_tem = new TableTask();
			table_tem.setTableId(table.getTableId());
			table_tem.setStartDate(new Date());
			table_tem.setEndDate(new Date());
			table_tem.setRetmessage("获取列名或算法名称异常:" + e.getMessage());
			table_tem.setStatus(5);// 失败
			TableTaskManager.updateTableTask(table_tem);
			logger.error("获取列名或算法名称异常");
			Helper.insertTableErrorInf(task, table, "", "", "", 0,
					"获取列名或算法名称异常:" + e.getMessage());
			return;
		}

		profile.setMaskMethodPairs(maskInfo);
		profile.setMethodPool(ruleAssignsMap);

		// 将任务添加进线程池
		PgToFileThread pgToPgThread = new PgToFileThread(profile,
				psqldb_source, targetDef, table,
				task,fileCharacter);
		while (true) {
			if (this.pool.IS_POOL_STOP) {
				break;
			}
			try {
				Thread.sleep(1000);
			} catch (InterruptedException e) {
				e.printStackTrace();
			}
			if (this.pool.taskQueue.size() <= ContantsUtils.QUEUE_SIZE) {
				this.pool.addExecuteTask(pgToPgThread);
				logger.info("PG:" + table.getTableOwner() + "."
								+ table.getTableName() + "脱敏线程加入线程池..");
				break;
			}
		}
	
	}
	
	/**
	 * 获取源和目标的信息
	 * @param sourceTargetId
	 * @return
	 */
	public SourceTargetDef getConnectionInfo(String sourceTargetId) {
		SourceTargetDefMapper stdm = (SourceTargetDefMapper) SpringUtil
				.getBean("sourceTargetDefMapper");
		SourceTargetDef std = stdm.selectByPrimaryKey(sourceTargetId);
		return std;
	}
	
	/**
	 * 执行表任务
	 * @param tableTask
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
				PostgresqlToFileThread thread = new PostgresqlToFileThread(i,pool,task,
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
						logger.info(tableTask.getTableOwner()+"."+ tableTask.getTableName()+"库到文件线程"+i+"加入线程池..");
						break;
					}
				}
		}
	}
}