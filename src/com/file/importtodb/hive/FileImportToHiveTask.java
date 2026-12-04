package com.file.importtodb.hive;

import java.io.File;
import java.io.IOException;
import java.net.URI;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Date;
import java.util.List;

import org.apache.hadoop.conf.Configuration;
import org.apache.hadoop.fs.FileSystem;
import org.apache.log4j.Logger;

import com.core.mask.TableTaskManager;
import com.core.mask.TaskManager;
import com.core.pool.ThreadPool;
import com.core.utils.ContantsUtils;
import com.core.utils.FileFitler;
import com.core.utils.FileUtils;
import com.core.utils.StringEncrypter.EncryptionException;
import com.db2.utils.Db2Broker;
import com.file.importtodb.FileImportToDbTask;
import com.hive.utils.HiveBroker;
import com.hive.utils.HiveHelper;
import com.oracle.utils.OracleBroker;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.TaskStatusContants;
import com.zhhr.vo.FileImportBean;

/**
 * 
 * @author Tzl 文件到库任务
 * 
 */
public class FileImportToHiveTask extends FileImportToDbTask {
	Logger logger = Logger.getLogger(FileImportToHiveTask.class);

	private ThreadPool pool = null;
	private SourceTargetDef sourceDef = null;
	private SourceTargetDef targetDef = null;
	private FileImportBean fileImportBean = null;
	private Task task;
	private boolean isTaskRun,startFlag;

	public FileImportToHiveTask(SourceTargetDef sourceDef,
			SourceTargetDef targetDef, FileImportBean fileImportBean,
			ThreadPool pool) {
		this.pool = pool;
		this.sourceDef = sourceDef;
		this.targetDef = targetDef;
		this.fileImportBean = fileImportBean;
	}
	
	public FileImportToHiveTask(SourceTargetDef sourceDef,
			SourceTargetDef targetDef, Task task,
			ThreadPool pool,boolean isTaskRun,boolean startFlag) {
		this.pool = pool;
		this.sourceDef = sourceDef;
		this.targetDef = targetDef;
		this.task = task;
		this.isTaskRun = isTaskRun;
		this.startFlag = startFlag;
	}

	public Connection getDbConnection(String sourceTargetId) {
		HiveBroker hive = new HiveBroker();
		Connection conn = null;
		try {
			conn = hive.getConnectionBySourceTargetId(sourceTargetId);
		} catch (ClassNotFoundException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		} catch (EncryptionException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		} catch (SQLException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
		return conn;
	}


	public void run() {
		// 1.初始化资源
		Connection targetConn = getDbConnection(this.targetDef.getSourceTargetId());
		
		Configuration targetHdfsConf = new Configuration();
		FileSystem fs =null;
		// 2.获取源文件对象
		String filePath = sourceDef.getFilePath();
	
		String fileSeparator = sourceDef.getFileSeparator();// 文件分隔符
		//转义分隔符
		fileSeparator = FileUtils.getFileSeparator(fileSeparator);
		
		String fileSuffix = sourceDef.getFileSuffix();//文件后缀
		
		String isMergeFile = this.task.getAttribute6();
		//转义分隔符
		fileSeparator = FileUtils.getFileSeparator(fileSeparator);
		String strFileCharacter = sourceDef.getFileCharset();// 文件字符集
		
		String targetTableOwner ="";
		String targetTableName = "";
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
			
			TableTaskManager.updateNullTableTaskStartDate(table.getTableId());
			TableTaskManager.updateNullTableTaskEndDate(table.getTableId());
			TableTaskManager.updateTableTaskStartDate(table.getTableId(), new Date());
			TableTaskManager.updateTableTaskStatus(table.getTableId(), TaskStatusContants.TABLE_TASK_STATUS_RUNNING);
			
			table.setTargetCount(0L);
			//目标库
			targetTableOwner = table.getTargetTableOwner();
			//目标表名 即为源表表名
			targetTableName = table.getTableName().toLowerCase();
			table.setTargetTableName(targetTableName);
			
		   // 目标表路径
			String 	target_hdfs_path = HiveHelper.getTableLocation2(targetConn,targetTableOwner, targetTableName)+ "/";
			logger.info("获取hive 目标表路径：-->"+target_hdfs_path);
			if(null==target_hdfs_path||"".equals(target_hdfs_path)) {
				logger.error("--->获取Hive目标表："+targetTableOwner+"."+targetTableName +" 的HDFS路径失败！");
				table.setEndDate(new Date());
				table.setStatus(TaskStatusContants.TABLE_TASK_STATUS_FAILURE);
				table.setRetmessage("获取Hive目标表："+targetTableOwner+"."+targetTableName +" 的HDFS路径失败！");
				TableTaskManager.updateTableTaskByTableTask(table);
				//获取目标表路径 失败 	
				continue;
			}
			// 表结构
			String typeDescription = HiveHelper.getTypeDescription(targetConn, targetTableOwner,targetTableName);
			if(null==typeDescription||"".equals(typeDescription)) {
				logger.error("---->获取Hive目标表："+targetTableOwner+"."+targetTableName +" 的表结构失败！");
				//获取目标表路径 失败 
				table.setEndDate(new Date());
				table.setStatus(TaskStatusContants.TABLE_TASK_STATUS_FAILURE);
				table.setRetmessage("获取Hive目标表："+targetTableOwner+"."+targetTableName +" 的表结构失败！");
				TableTaskManager.updateTableTaskByTableTask(table);
				continue;
			}
			//表字段分隔符
			String hiveTableFieldsTerminated = HiveHelper.getHiveFieldsTerminated(targetConn, targetTableOwner, targetTableName);
			if(null==hiveTableFieldsTerminated||"".equals(hiveTableFieldsTerminated)) {
				hiveTableFieldsTerminated ="\001";
			}
			
			
			//String HIVE_TARGET_HDFS_USER = ParamUtil.getParamValue("HIVE_TARGET_HDFS_USER");
			if(this.task.getTruncatetgtdata() == 1) {
				// e.清空表数据(根据设置参数清空)
				logger.info("清空hive目标表数据：--->"+targetTableOwner+"."+targetTableName);
				Statement statement=null;
				try {
					statement=targetConn.createStatement();
					String truncateSql="truncate table "+targetTableOwner+"."+targetTableName;
					logger.info("清除Hive目标表:" + truncateSql);
					statement.execute(truncateSql);
					//fs = FileSystem.get(URI.create(target_hdfs_path),targetHdfsConf, HIVE_TARGET_HDFS_USER);
					//HiveHelper.truncateTableDataByHdoopCommand2(fs,targetConn, this.task, table);
				} catch (Exception e) {	
					e.printStackTrace();
					table.setTableId(table.getTableId());
					table.setStartDate(new Date());
					table.setEndDate(new Date());
					// table_temp.setStatus(3);//3执行中
					// table_temp.setSourceCount(sourceCount);
					table.setStatus(5);// 失败
					table.setRetmessage("清空Hive目标表："+targetTableOwner+"."+targetTableName +" 失败！   "+e.getMessage());
					TableTaskManager.updateTableTaskByTableTask(table);
					logger.error("清除Hive目标表异常:" + e.getMessage());
					continue;
				}finally {
					if(statement!=null) {
						try {
							statement.close();
						} catch (SQLException e) {
							e.printStackTrace();
						}
					}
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
				if(tableFile.isFile()){//当前表的所有文件,中含有 "-_-"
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
						
						logger.info("开始上传文件： "+tableFile.getAbsolutePath());
						FileImportToHiveThread fileImportToHdfsThread = new FileImportToHiveThread(totalfiles, task, table, tableFile, target_hdfs_path,typeDescription,hiveTableFieldsTerminated,fileSeparator);
						while (true) {
							try {
								Thread.sleep(10000);
							} catch (InterruptedException e) {
								e.printStackTrace();
							}
							if (this.pool.taskQueue.size() <= ContantsUtils.QUEUE_SIZE) {
								this.pool.addExecuteTask(fileImportToHdfsThread);
								logger.info("导入文件到Hive: " + targetTableOwner+"."+targetTableName + "加入线程池..");
								break;
							}
						}
					}
				}else{//再有文件夹不再考虑
					continue;
				}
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
}
