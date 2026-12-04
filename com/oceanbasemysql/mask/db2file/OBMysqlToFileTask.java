package com.oceanbasemysql.mask.db2file;

import java.io.File;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Date;
import java.util.List;

import com.oceanbasemysql.utils.OBMysqlUtils;
import com.oceanbasemysql.mask.db2file.OBMysqlExportThread;
import com.oceanbasemysql.mask.db2file.OBMysqlToFileThread;
import org.apache.log4j.Log4jUtil;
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
import com.sftpfile.entity.SftpFile;
import com.sftpfile.utils.SftpFileUtil;
import com.oceanbasemysql.utils.OBMysqlUtils;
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
/**
 * OBMysql  库到文件脱敏任务类
 * @author zhangxiaoshan
 *
 */
public class OBMysqlToFileTask extends DbToFileTask {
	Logger logger = Logger.getLogger(OBMysqlToFileTask.class);

	Logger task_logger = null;
	ThreadPool pool = null;
	Task task = null;
	TableTask tableTask = null;
	Users users = null;
	String realPath = null;
	Boolean flag ;  //区别是否二次执行
	boolean isTaskRun = false; // 任务线程池
	boolean isTableTaskRun = false; // 表任务线程池
	//获取MS脱敏方式参数
	private static String dealModel = ParamUtil.paramMap.get("SYSTEM_DEAL_MODEL");//脱敏模式--脱敏
	BaseInfoMapper baseInfoMapper = (BaseInfoMapper) SpringUtil.getBean("baseInfoMapper");
	
	/**
	 * 添加一个无参构造函数
	 */
	public OBMysqlToFileTask(){
		
	}
	
	/**
	 * 单表执行构造函数
	 * @param pool
	 * @param task
	 * @param tableTask
	 * @param users
	 * @param realPath
	 */
	public OBMysqlToFileTask(ThreadPool pool, Task task, TableTask tableTask, Users users, String realPath){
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
	public OBMysqlToFileTask(ThreadPool pool, Task task, Users users, String realPath, Boolean flag){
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
			conn = cb.makeOBMysqlConnection(sourceTargetId);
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
		//获得所有脱敏表ApplyTable 的list
		List<ApplyTable> applyTableList = null;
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
		if (isTaskRun){
			TaskManager.updateTaskStatus(this.task.getId(), 3);// 3=执行中	
		}
		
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
		SourceTargetDef targetDef = getSourceOrTargetDef(targetId);
		
		boolean issftpWrite=targetDef.getIpAddress()==null?false:true;
		// 2 根据任务的Attribute7获得是否生成建表语句的文件
		
		String isGenSql = this.task.getAttribute7();
		
		//3 根据任务的Attribute6获得是否合并文件
		
		String isMergeFile = this.task.getAttribute6();
		boolean isMerge = isMergeFile.equals("Y")? true : false;
		
		//4是否生成头文件 y  有头     n 无头有列     t 无头无列
		String genHeader = targetDef.getFileHeader();
		boolean isgenHeader = genHeader.equals("N")? true : false;
		
		//分隔符
		String separator =  targetDef.getFileSeparator();
		separator = FileUtils.getControlCharacterFileSeparator(separator);
		
		//文件后缀
		String fileSuffix = targetDef.getFileSuffix();
		
		//文件字符集
		String fileCharset= targetDef.getFileCharset();
		
		//5 sql 或者 头文件 或者数据文件的路径
		String absolutePath = "";
		//MS脱敏方式专用--目标文件目录--targetTableOwner+taskName--直接在目标生成空文件
		String targetPath = "";
		//待删除源路径
		String targetTableOwner = "";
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
			
			String tableName = "`" + table.getTableOwner() + "`.`"	+ table.getTableName() + "`";
			logger.info("任务["+this.task.getTaskName()+"]>>>>>>>>>>创建清除目标表结束,脱敏任务开始...判断表是否为空表["+tableName+"]开始!");
			task_logger.info("任务["+this.task.getTaskName()+"]>>>>>>>>>>创建清除目标表结束,脱敏任务开始...判断表是否为空表["+tableName+"]开始!");
			boolean isTableNull = false;
			
			try{
				isTableNull	= isNull(sourceConn,tableName);// 空则返回false * 非空则返回 true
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
			task_logger.info("任务["+this.task.getTaskName()+"]>>>>>>>>>>判断表是否为空表["+tableName+"]结束!结果[false为空!]:"+isTableNull);
			
			
			if(!isTableNull){//空表
				TableTask tableTask_end = new TableTask();
				tableTask_end.setTableId(table.getTableId());
				tableTask_end.setStatus(4);// 4=成功
				//tableTask_end.setSourceCount(0l);
				tableTask_end.setStartDate(new Date());
				tableTask_end.setEndDate(new Date());
				tableTask_end.setRetmessage("该表为空！");
				TableTaskManager.updateTableTask(tableTask_end);
				continue;
			}
			
			
			List<String> split_sql_list =null;
			
			String sql = table.getCreateTableSql();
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
				absolutePath = table.getTargetTableOwner()+File.separator+table.getTableOwner()+ File.separator + table.getTableName() + File.separator + table.getTableName();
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
			}else{
				if("MSMODEL".equals(dealModel)){
					File f = new File(absolutePath);
					super.deleteHistoryFile(f);
				}
			}
			if(issftpWrite) {
			try {
				super.createSftpPathAndFile(targetDef,dataFileAbsolutePath,table,0);
			} catch (Exception e1) {
				e1.printStackTrace();
				TableTask table_failure = new TableTask();
				table_failure.setTableId(table.getTableId());
				table_failure.setEndDate(new Date());
				table_failure.setLastUpdatedBy(users.getUserId());
				table_failure.setLastUpdateDate(new Date());
				table_failure.setRetmessage(StringUtils.getRetMessage("创建文件夹异常"+e1.getMessage(), 30));
				table_failure.setStatus(5);// 5失败
				TableTaskManager.updateTableTask(table_failure);
				Helper.insertTableErrorInf(task, table,"", "", "", 0,StringUtils.getRetMessage("创建文件夹异常"+e1.getMessage(), 30));
				continue;
			}
			}
			logger.info("文件绝对路径"+absolutePath);
			task_logger.info("文件绝对路径"+absolutePath);
			//是否生成sql文件
			if(isGenSql != null && "Y".equals(isGenSql)){
				String sqlabsolutePath = absolutePath+".sql";
				//FileUtils.saveFile(sqlabsolutePath, sql);
				saveSqlFile( issftpWrite, targetDef , table, sqlabsolutePath, sql);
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
				//FileUtils.saveFile(headerAbsolutePath, sb);
				 saveHeaderFile( issftpWrite, targetDef , table, headerAbsolutePath, sb);
			}
			//MS脱敏方式
			if("MSMODEL".equals(dealModel)){
				//if中为空表
				if(!isTableNull){
					String dataAbsolutePath = "";
					if("".equals(fileSuffix.trim())){
						dataAbsolutePath = targetPath;
					}else{
						dataAbsolutePath = targetPath+fileSuffix;
					}
					String sb="";
					if(genHeader.equalsIgnoreCase("N")){
						sb = super.getHeader(table, separator);
					}
					FileUtils.saveFile(dataAbsolutePath, sb);
					//生成一个空数据文件
					logger.error("retCode=9064;retMessage="+tableName+"数据量为空");
					task_logger.error("retCode=9064;retMessage="+tableName+"数据量为空");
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
			}
			
			//子集抽取，获取条件
			String condition = " WHERE 1 = 1 ";
			if(table.getExecuteCondition() != null && !"".equals(table.getExecuteCondition())){
				condition += "AND " + table.getExecuteCondition();
			}
			try {
				if(null == sourceConn || sourceConn.isClosed()){
					logger.error(table.getTableOwner()+"."+table.getTableName()+"源连接为空!重新获取连接!");
					task_logger.error(table.getTableOwner()+"."+table.getTableName()+"源连接为空!重新获取连接!");
					sourceConn = getDbConnection(this.task.getSourceId());
				}
				long sourceCount = 0l;
				if(table.getExecuteCondition() != null && !"".equals(table.getExecuteCondition())){
					sourceCount = OBMysqlUtils.getSourceCountByCondition(table.getTableOwner(), table.getTableName(), sourceConn, condition);
				}else{
					sourceCount = OBMysqlUtils.getSourceCount(isSysCount, table.getTableOwner(), table.getTableName(), sourceConn);
				}
				
				TableTask table_temp = new TableTask();
				table_temp.setTableId(table_id);
				table_temp.setRetmessage(" ");
				table_temp.setSourceCount(sourceCount);
				table_temp.setTargetCount(0l);
				table_temp.setStatus(8);//8等待
				TableTaskManager.updateTableTask(table_temp);
				
				if(0==sourceCount){
					//生成一个空数据文件
					logger.error("retCode=9064;retMessage="+tableName+"数据量为空");
					task_logger.error("retCode=9064;retMessage="+tableName+"数据量为空");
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
				
				logger.debug(table.getTableOwner()+"."+table.getTableName()+"分页类型:"+maskWay+"获取分页开始....");
				task_logger.debug(table.getTableOwner()+"."+table.getTableName()+"分页类型:"+maskWay+"获取分页开始....");
				Long startTime = System.currentTimeMillis();

				if (ContantsUtils.MASK_WAY_PAGING.equalsIgnoreCase(maskWay)) { // 分页
					//子集抽取
					if(table.getExecuteCondition() != null && !"".equals(table.getExecuteCondition())){
						logger.info("table.getTableId()=:"+table.getTableId());
						logger.info("=columns="+super.getOBMysqlColumns(table.getTableId()));
						split_sql_list = OBMysqlUtils.getPagingTableSQLByCondition2(table.getTableId(),isSysCount,table.getTableOwner(), table
								.getTableName(), super.getOBMysqlColumns(table
								.getTableId()), table.getSplitNumber(), sourceConn,sourceCount,condition);	
					}else{
						split_sql_list = OBMysqlUtils.getPagingTableSQL(table.getTableId(),isSysCount,table.getTableOwner(), table
								.getTableName(), super.getOBMysqlColumns(table
								.getTableId()), table.getSplitNumber(), sourceConn,sourceCount);	
					}
				} else if (ContantsUtils.MASK_WAY_PARTITION.equalsIgnoreCase(maskWay)) { // 分区

				} else if (ContantsUtils.MASK_WAY_BLOCK.equalsIgnoreCase(maskWay)) { // 分块
					
				} else if (ContantsUtils.MASK_WAY_SHELL_TOOL.equalsIgnoreCase(maskWay)) { // shell工具
	
				}
			
					
				Long endTime = System.currentTimeMillis();
				logger.debug(table.getTableOwner()+"."+table.getTableName()+"分页类型:"+maskWay+"获取分页结束!用时:"+(endTime-startTime)/1000+"秒");
				task_logger.debug(table.getTableOwner()+"."+table.getTableName()+"分页类型:"+maskWay+"获取分页结束!用时:"+(endTime-startTime)/1000+"秒");
					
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
			task_logger.info(">>脱敏>>::"+(null==split_sql_list || split_sql_list.size()<=0));
			

			//分页sql插入分页表
			TablePagingMapper tpm = (TablePagingMapper) SpringUtil.getBean("tablePagingMapper");
			 if (ContantsUtils.MASK_WAY_DBLOAD.equalsIgnoreCase(maskWay)) {// DBload方式脱敏
				TablePaging tablePaging = new TablePaging();
				tablePaging.setId(UUIDUtil.getUUID());
				tablePaging.setSeq(1);
				tablePaging.setTableId(table.getTableId());
				tablePaging.setTaskId(task.getId());
				tablePaging.setPagingType(5);// 2=脱敏sql 4hload方式脱敏 load方式脱敏
				tablePaging.setQuerysql(" ");
				tablePaging.setCreatedBy(this.users.getUserId());
				tablePaging.setStatus(0);// 默认设置状态：1执行中；2成功；3失败；
				tablePaging.setCreationDate(new Date());
				tablePaging.setLastUpdateDate(new Date());
				tpm.insert(tablePaging);
			}else{
				if(null!=split_sql_list && split_sql_list.size()>=1){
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
					logger.info(table.getTableOwner()+"."+table.getTableName()+"分页为空！");
					task_logger.info(table.getTableOwner()+"."+table.getTableName()+"分页为空！");
				}
				
			}
			
				if (ContantsUtils.MASK_WAY_DBLOAD.equalsIgnoreCase(maskWay)) { // OBMysql exp_load
					Helper helper = new Helper();
					this.run_table_task_exp(tableTask, tableName, helper,targetDef, 0);
				}else{
					this.run_table_task(table,targetDef,separator,fileCharset,dataFileAbsolutePath,isgenHeader,isMergeFile);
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
				task_logger.error("源路径"+delSourcePath+"删除失败！");
			}
			super.updateTaskStatus(this.task);
		}
	}
	/**
	 * 执行表任务
	 * @param tableTask
	 * @param sourceConn 
	 */
	public void run_table_task(TableTask tableTask,SourceTargetDef targetDef,String separator,String fileCharset,String path,boolean whetherCreateColumnName,String isMergeFile) {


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
					break addTask;
				//	return;
					
				}
				TablePaging tablePaging =(TablePaging)list.get(i);
				
				OBMysqlToFileThread thread = null;

				thread = new OBMysqlToFileThread(i,pool,task,
						tableTask, targetDef,task.getSourceId(), tableTask.getTableOwner(), tableTask.getTableName(),
						task.getTargetId(),
						tableTask.getTargetTableOwner(), tableTask
								.getTargetTableName(), tablePaging.getQuerysql(),
						tablePaging.getId(), isTaskRun,this.realPath,fileCharset,file,separator,whetherCreateColumnName);
							while(true){
					if(this.pool.IS_POOL_STOP){
						logger.info("任务终止，添加线程终止...");
						task_logger.info("任务终止，添加线程终止...");
						break addTask;
					}
					try {
						Thread.sleep(1000);
					} catch (InterruptedException e) {
						e.printStackTrace();
					}
					if(this.pool.taskQueue.size()<=ContantsUtils.QUEUE_SIZE){
						this.pool.addExecuteTask(thread);
						logger.info("OBMysql:"+tableTask.getTableOwner()+"."+ tableTask.getTableName()+"库到文件线程"+i+"加入线程池..");
						task_logger.info("OBMysql:"+tableTask.getTableOwner()+"."+ tableTask.getTableName()+"库到文件线程"+i+"加入线程池..");
						break;
					}
	
					
				}
			
				
	
		}
	
	
	}
	
	
	
	/**
	 * EXPORT方式脱敏
	 */
	private void run_table_task_exp(TableTask tableTask, String tableName, Helper helper,SourceTargetDef targetDef,int table_length) {

		String cols = super.getColumns(tableTask.getTableId());
		// 分页方式update

			// DB2ExportLoadThread expThread = new DB2ExportLoadThread(task,tableName,
			// tableTask,cols,realPath,this.maskingPool);
		OBMysqlExportThread expThread = new OBMysqlExportThread(task, tableName, tableTask, cols, realPath,
					targetDef,table_length);
		while(true){
			if(this.pool.IS_POOL_STOP){
				logger.info("任务终止，添加线程终止...");
				task_logger.info("任务终止，添加线程终止...");
				break ;
			}
			try {
				Thread.sleep(1000);
			} catch (InterruptedException e) {
				e.printStackTrace();
			}
			if(this.pool.taskQueue.size()<=ContantsUtils.QUEUE_SIZE){
				this.pool.addExecuteTask(expThread);
				logger.info("OBMysql:"+tableTask.getTableOwner()+"."+ tableTask.getTableName()+"库到文件线程加入线程池..");
				task_logger.info("OBMysql:"+tableTask.getTableOwner()+"."+ tableTask.getTableName()+"库到文件线程加入线程池..");
				break;
			}

			
		}

		logger.info("OBMysql:" + tableTask.getTableOwner() + "." + tableTask.getTableName() + "EXPORT线程,加入线程池..");
	}
	
	/**
	 * MS脱敏模式--去掉where字符
	 * @param saMapStr
	 * @return
	 */
//	public String getDropWhere(String saMapStr){
//		saMapStr = " "+saMapStr+" ";
//		String wordReg = " (?i)where ";//用(?i)来忽略大小写  
//		StringBuffer sb = new StringBuffer();  
//		Matcher matcher = Pattern.compile(wordReg).matcher(saMapStr);  
//		while(matcher.find()){  
//			 matcher.appendReplacement(sb, " ");//保证原文的大小写没有发生变化  
//			 matcher.appendTail(sb);  
//			 saMapStr = sb.toString();  
//		}
//		return saMapStr;
//	}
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
		task_logger.info("新的"+tableName+"判断源表是否为空SQL==:"+isNullTableSql);
		try{
			long count = DBUtils.queryCount(isNullTableSql, conn);
			if(count>=1){
				return true;
			}
		}catch(Exception e){
			e.printStackTrace();
			logger.error("retCode=9064;retMessage="+tableName+"判断表是否为空异常:",e);
			task_logger.error("retCode=9064;retMessage="+tableName+"判断表是否为空异常:",e);
			throw new Exception(e);
		}
		return false;
	}
	
	private void saveSqlFile(boolean issftpWrite,SourceTargetDef targetDef ,TableTask table,String path,String sql) {
		if(issftpWrite) {
			SftpFile targetSftpFile = SftpFileUtil.setSftpFile(targetDef);
			 try {
				targetSftpFile = SftpFileUtil.getSftpFile(targetSftpFile);
				 SftpFileUtil sftpFileUtil = new SftpFileUtil();
					// sftpFileUtil.writeFile(targetSftpFile, path, sql);
			sftpFileUtil.writeFile(targetSftpFile, targetDef.getFilePath()+"/"+table.getTableOwner()+"/", table.getTableName()+".sql", sql);
				
			} catch (Exception e) {
				e.printStackTrace();
			}
		}else {
			FileUtils.saveFile(path, sql);
		}
	}
	private void saveHeaderFile(boolean issftpWrite,SourceTargetDef targetDef ,TableTask table,String path,String data) {
		SftpFile targetSftpFile =null;
		if(issftpWrite) {
			 targetSftpFile = SftpFileUtil.setSftpFile(targetDef);
			 try {
				targetSftpFile = SftpFileUtil.getSftpFile(targetSftpFile);
				 SftpFileUtil sftpFileUtil = new SftpFileUtil();
					// sftpFileUtil.writeFile(targetSftpFile, path, sql);
			//sftpFileUtil.writeFile(targetSftpFile, targetDef.getFilePath()+"/"+table.getTableOwner()+"/", table.getTableName()+".sql", sql);
			sftpFileUtil.writeFile(targetSftpFile, targetDef.getFilePath()+"/"+table.getTableOwner()+"/", path, data);
			 } catch (Exception e) {
				e.printStackTrace();
			}
		}else {
			FileUtils.saveFile(path, data);
		}
	}
}
