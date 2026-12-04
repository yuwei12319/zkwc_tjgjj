package com.file.importtodb.informix;

import java.io.File;
import java.io.IOException;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Date;
import java.util.List;

import org.apache.log4j.Logger;

import com.core.mask.TableTaskManager;
import com.core.mask.TaskManager;
import com.core.pool.ThreadPool;
import com.core.utils.ConnectionBroker;
import com.core.utils.ContantsUtils;
import com.core.utils.FileFitler;
import com.core.utils.FileUtils;
import com.file.importtodb.FileImportToDbTask;
import com.zhhr.dao.TableTaskMapper;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.util.SpringUtil;
import com.zhhr.util.TaskStatusContants;
import com.zhhr.vo.FileImportBean;
/**
 * informix masked  file import  to informix database
 * @author zhangxiaoshan
 *
 */
public class FileImportToInformixTask extends FileImportToDbTask {
	Logger logger = Logger.getLogger(FileImportToInformixTask.class);

	private ThreadPool pool = null;
	private SourceTargetDef sourceDef = null;
	private SourceTargetDef targetDef = null;
	private FileImportBean fileImportBean = null;
	private Task task;
	private boolean isTaskRun,startFlag;

	public FileImportToInformixTask(SourceTargetDef sourceDef,
			SourceTargetDef targetDef, FileImportBean fileImportBean,
			ThreadPool pool) {
		this.pool = pool;
		this.sourceDef = sourceDef;
		this.targetDef = targetDef;
		this.fileImportBean = fileImportBean;
	}
	
	public FileImportToInformixTask(SourceTargetDef sourceDef,
			SourceTargetDef targetDef, Task task,
			ThreadPool pool,boolean isTaskRun,boolean startFlag) {
		this.pool = pool;
		this.sourceDef = sourceDef;
		this.targetDef = targetDef;
		this.task = task;
		this.isTaskRun = isTaskRun;
		this.startFlag = startFlag;
	}

	public Connection getDbConnection(String sourceTargetId){
		ConnectionBroker cb = new ConnectionBroker();
		Connection conn = null;
		try {
			conn = cb.makeInformixConnection(sourceTargetId);
		} catch (Exception e) {
			logger.info("与 INFORMIX 数据库连接异常");
			e.printStackTrace();
		}
		return conn;
	}

	/**
	 * 清空目标表数据
	 * 
	 * @param targetConn
	 * @param tableTask
	 * @throws SQLException
	 */
	public void truncateTableData(Connection targetConn,String tableName) 
			throws SQLException {
		// 清除目标：1清除；2不清除
		if (null != this.task.getTruncatetgtdata() && this.task.getTruncatetgtdata() == 1) {
			Statement target_create = targetConn.createStatement();
			String trucate_table = "truncate table  "+ this.task.getAttribute4() + "."+ tableName ;
			logger.info("trucate_table:" + trucate_table);
			boolean flag = false;
			flag = target_create.execute(trucate_table);
			logger.info(flag + ":" + flag);
			target_create.close();
		}
	}
	

	public void run() {
		// 1.初始化资源
		Connection targetConn = getDbConnection(this.targetDef
				.getSourceTargetId());
		// 2.获取源文件对象
		String filePath = sourceDef.getFilePath();
		String fileHeader = sourceDef.getFileHeader();// 文件头文件Y:有头文件，N无头文件有列名，T无头文件无列名
		String fileSeparator = sourceDef.getFileSeparator();// 文件分隔符
		String fileSuffix = sourceDef.getFileSuffix();//文件后缀
		String isGenSql = this.task.getAttribute7();
		String isMergeFile = this.task.getAttribute6();
		//转义分隔符
		fileSeparator = FileUtils.getFileSeparator(fileSeparator);
		String strFileCharacter = sourceDef.getFileCharset();// 文件字符集
		String tableOwner = this.task.getAttribute4().trim();
		
		//得到所有表任务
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
					TaskManager.taskMap.remove(this.task.getId()+ "_1");
					return;
				}
			}
		} 
		
		TaskManager.updateNullTaskStartDate(this.task.getId());
		TaskManager.updateNullTaskEndDate(this.task.getId());
		TaskManager.updateTaskStartDate(this.task.getId(),new Date());
		TaskManager.updateTaskStatus(this.task.getId(), TaskStatusContants.TASK_STATUS_RUNNING);
		//遍历路径下所有文件夹
		File sourceFile = new File(filePath);
		
		for(int i = 0;i < list.size();i++){
			TableTask table = list.get(i);
			FileFitler fileFitler;
			if(isMergeFile != null && "Y".equals(isMergeFile)){
				fileFitler = new FileFitler(table.getTableName() + fileSuffix);
			}else{
				fileFitler = new FileFitler(table.getTableName());
			}
			File[] file = sourceFile.listFiles(fileFitler);
			if(file.length<=0){
				TableTaskManager.updateTableTaskEndDate(table.getTableId(), new Date());
				TableTaskManager.updateTableTaskStatus(table.getTableId(), TaskStatusContants.TABLE_TASK_STATUS_FAILURE);
				logger.error("文件"+table.getTableName()+"不存在!");
				continue;
			}
			TableTaskManager.updateNullTableTaskStartDate(table.getTableId());
			TableTaskManager.updateNullTableTaskEndDate(table.getTableId());
			TableTaskManager.updateTableTaskStartDate(table.getTableId(), new Date());
			TableTaskManager.updateTableTaskStatus(table.getTableId(), TaskStatusContants.TABLE_TASK_STATUS_RUNNING);
			//清空目标表
			TableTaskMapper tm = (TableTaskMapper) SpringUtil.getBean("tableTaskMapper");
			tm.updateTableTargetCount(table.getTableId(),0l);
			//目标表名
			String tableName = table.getTableName();
			
			String tableStructureFileAbsolutepath = null;
			if(isGenSql != null && "Y".equals(isGenSql)){
				try {
					String schema = table.getTargetTableOwner();
					tableStructureFileAbsolutepath = table.getCreateTableSql();
					tableStructureFileAbsolutepath = tableStructureFileAbsolutepath.replace("$SCHEMA", tableOwner);
					super.createTargetTable(this.targetDef,targetConn,schema,tableName,tableStructureFileAbsolutepath);
				} catch (IOException e1) {
					TableTaskManager.updateTableTaskEndDate(table.getTableId(), new Date());
					TableTaskManager.updateTableTaskStatus(table.getTableId(), TaskStatusContants.TABLE_TASK_STATUS_FAILURE);
					logger.info(tableStructureFileAbsolutepath+"不存在");
					e1.printStackTrace();
					continue;
				} catch (SQLException e) {
					TableTaskManager.updateTableTaskEndDate(table.getTableId(), new Date());
					TableTaskManager.updateTableTaskStatus(table.getTableId(), TaskStatusContants.TABLE_TASK_STATUS_FAILURE);
					logger.info(tableName+"创建失败");
					e.printStackTrace();
					continue;
				}
			}
			
			//禁用外键
			try {
				disableFK(targetConn,tableName);
			} catch (SQLException e1) {
				TableTaskManager.updateTableTaskEndDate(table.getTableId(), new Date());
				TableTaskManager.updateTableTaskStatus(table.getTableId(), TaskStatusContants.TABLE_TASK_STATUS_FAILURE);
				logger.error(this.task.getAttribute4()+"."+tableName+"禁用外键异常!!"+e1.getMessage());
				e1.printStackTrace();
				continue;
			}
			
			//清除目标表数据
			if(this.task.getTruncatetgtdata() == 1){
				try {
					truncateTableData(targetConn, tableName);
				} catch (SQLException e) {
					TableTaskManager.updateTableTaskEndDate(table.getTableId(), new Date());
					TableTaskManager.updateTableTaskStatus(table.getTableId(), TaskStatusContants.TABLE_TASK_STATUS_FAILURE);
					logger.error(this.task.getAttribute4()+"."+tableName+"清除目标表异常!!"+e.getMessage());
					continue;
				}
			}
			//获取当前文件夹下的所有文件(一张表的所有文件)
			File[] tableFilesList;
			if(isMergeFile != null && "Y".equals(isMergeFile)){
				tableFilesList = file;
			}else{
				String tableFilesStr = file[0].getAbsolutePath()+File.separator;
				File tableFiles = new File(tableFilesStr);
				tableFilesList = tableFiles.listFiles();
			}
			int totalfiles = 0;
			for (File tableFile : tableFilesList) {
				if(tableFile.isFile()){//当前表的所有文件
					//针对无后缀名的文件
					if(tableFile.getName().endsWith(".header") || tableFile.getName().endsWith(".EOK") || tableFile.getName().endsWith(".sql")){
						continue;
					}
					File isImport = new File(tableFile+".EOK");
					if(isImport.exists()&& !startFlag){//导入成功后会写入一个.EOK文件,如果存在,且不是重新执行 跳过
						TableTaskManager.updateTableTaskEndDate(table.getTableId(), new Date());
						TableTaskManager.updateTableTaskStatus(table.getTableId(), TaskStatusContants.TABLE_TASK_STATUS_SUCCEED);
						logger.error("文件名："+tableFile.getName()+"，EOK文件已存在，不再执行！");
						continue;
					}else if(!tableFile.getName().endsWith(fileSuffix)){
						TableTaskManager.updateTableTaskEndDate(table.getTableId(), new Date());
						TableTaskManager.updateTableTaskStatus(table.getTableId(), TaskStatusContants.TABLE_TASK_STATUS_FAILURE);
						logger.error("源配置后缀名："+fileSuffix+"，文件名："+tableFile.getName()+"，后缀名不匹配！");
						continue;
					}else{
						if(isMergeFile == null || "N".equals(isMergeFile)){//不是合并源
							if(!tableFile.getName().contains("-_-")){
								TableTaskManager.updateTableTaskEndDate(table.getTableId(), new Date());
								TableTaskManager.updateTableTaskStatus(table.getTableId(), TaskStatusContants.TABLE_TASK_STATUS_SUCCEED);
								continue;
							}
						}
						totalfiles++;
						//执行导入
						FileImportToInformixThread fileImportToDB2Thread = new FileImportToInformixThread(
								fileSeparator, strFileCharacter,tableName,targetDef, fileHeader,this.task,tableFile,fileSuffix,table);
						while (true) {
							try {
								Thread.sleep(1000);
							} catch (InterruptedException e) {
								e.printStackTrace();
							}
							if (this.pool.taskQueue.size() <= ContantsUtils.QUEUE_SIZE) {
								this.pool.addExecuteTask(fileImportToDB2Thread);
								logger.info("导入文件到DB2: " + tableName + "加入线程池..");
								break;
							}
						}
					}
				}else{//再有文件夹不再考虑
					continue;
				}
			}
			try {
				enableFK(targetConn,tableName);
			} catch (SQLException e) {
				logger.error(fileImportBean.getDataBaseUser()+"."+tableName+"启用外键异常!!"+e.getMessage());
				e.printStackTrace();
			}
			if(totalfiles == 0){
				TableTaskManager.updateTableTaskEndDate(table.getTableId(), new Date());
				TableTaskManager.updateTableTaskStatus(table.getTableId(), TaskStatusContants.TABLE_TASK_STATUS_SUCCEED);
			}
		}
		// 检查线程池状态
		super.checkTaskState(this.pool, this.sourceDef.getSourceTargetId(),this.task.getId());
		
		// 回收资源
		try {
			if (null != targetConn && !targetConn.isClosed()) {
				targetConn.close();
				targetConn = null;
			}
		} catch (SQLException e) {
			e.printStackTrace();
		}
		this.pool.destroyPool();
	}
	/**
	 * 禁用一张表的外键
	 * @throws SQLException 
	 */
	private void disableFK(Connection conn,String tableName) throws SQLException{
		Statement st = conn.createStatement();
		String sql ="select constrname from sysconstraints where tabid =(select tabid from systables where owner ='"+this.task.getAttribute4()+"'and tabname ='"+tableName+"') and constrtype = \"R\"";
		st.execute(sql);
		if(st!=null){
			st.close();
			st = null;
		}
	}
	/**
	 * 启用一张表的外键
	 * @throws SQLException 
	 */
	private void enableFK(Connection conn,String tableName) throws SQLException{
		Statement st = conn.createStatement();
		String sql ="select \"set constraints \" || trim(constrname) || \" enabled  ;\"from sysconstraints where tabid =(select tabid from systables where owner ='"+this.task.getAttribute4()+"'and tabname ='"+tableName+"') and constrtype = \"R\"";
		st.execute(sql);
		if(st!=null){
			st.close();
			st = null;
		}
	}
}
