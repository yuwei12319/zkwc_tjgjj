package com.hive.filetodb.pretreatment;

import java.io.File;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.apache.commons.lang.StringUtils;
import org.apache.log4j.Logger;
import org.comet4j.core.CometContext;
import org.comet4j.core.CometEngine;

import com.core.mask.TaskManager;
import com.core.pool.ThreadPool;
import com.core.pretreatment.PreTaskHis;
import com.core.pretreatment.PreTaskManager;
import com.core.tablePartition.TablePartitionUtil;
import com.core.utils.FileUtils;
import com.core.utils.Helper;
import com.core.utils.UbLogUtils;
import com.hive.utils.HiveBroker;
import com.hive.utils.HiveFileUtils;
import com.hive.utils.HiveHelper;
import com.zhhr.dao.ScanResultsMapper;
import com.zhhr.dao.TableColumnsTaskMapper;
import com.zhhr.dao.TablePartitionTaskMapper;
import com.zhhr.dao.TableTaskMapper;
import com.zhhr.dao.TaskTabownerRelationMapper;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.TableColumnsTask;
import com.zhhr.entity.TablePartitionTask;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.entity.TaskTabownerRelation;
import com.zhhr.entity.Users;
import com.zhhr.util.SpringUtil;
import com.zhhr.util.UUIDUtil;

public class HdpFileToHivePretreat extends Thread {

	Logger logger = Logger.getLogger(HdpFileToHivePretreat.class);
	Task task = null; // 任务
	ThreadPool pool = null;// 线程池
	SourceTargetDef sourceDef = null;// 源链接配置
	SourceTargetDef targetDef = null;// 目标链接配置
	Users users = null;// 操作用户
	// 注册channel
	final String ASYN_REFRESH_CHANNEL = "asynRefreshListener";
	// 刷新页面
	CometEngine engine = CometContext.getInstance().getEngine();

	public HdpFileToHivePretreat(ThreadPool pool, Task task,
			SourceTargetDef sourceDef, SourceTargetDef targetDef, Users users) {
		this.pool = pool;
		this.task = task;
		this.sourceDef = sourceDef;
		this.targetDef = targetDef;
		this.users = users;
	}

	/**
	 * 得到连接
	 * 
	 * @param sourceTargetId
	 * @return
	 */
	public Connection getDbConnection(String sourceTargetId) {
		HiveBroker hb = new HiveBroker();
		Connection conn = null;
		try {
			conn = hb.getConnectionBySourceTargetId(sourceTargetId);
		} catch (Exception e) {
			logger.error("数据库连接错误：" + e.getMessage());
			e.printStackTrace();
			new RuntimeException("数据库连接错误：" + e.getMessage());
		}
		return conn;
	}

	/**
	 * 删除历史预处理（按taskId删除历史预处理表和列）
	 * 
	 * @param taskId
	 * @return
	 */
	@SuppressWarnings("unchecked")
	public boolean delHistoryPre(String taskId) {
		TableTaskMapper ttm = (TableTaskMapper) SpringUtil
				.getBean("tableTaskMapper");
		TableColumnsTaskMapper tctm = (TableColumnsTaskMapper) SpringUtil
				.getBean("tableColumnsTaskMapper");
		TablePartitionTaskMapper tptm = (TablePartitionTaskMapper) SpringUtil
				.getBean("tablePartitionTaskMapper");
		tptm.deleteTablePartitionTaskByTaskId(taskId);
		List<TableTask> list = ttm.getTableTaskByTaskId(taskId);
		for (Iterator it = list.iterator(); it.hasNext();) {
			TableTask table = (TableTask) it.next();
			tctm.deleteByTableId(table.getTableId());
			ttm.deleteByPrimaryKey(table.getTableId());
		}
		return true;

	}

	@SuppressWarnings("unchecked")
	public void run() {

		// 1.删除该任务的历史预处理
		boolean historyPre = this.delHistoryPre(this.task.getId());
		logger.debug("historyPre=" + historyPre);
		// 2.设置预处理状态为“预处理中”
		TaskManager.updateTaskStatus(this.task.getId(), 1); // 1=预处理中

		PreTaskHis.insertPreHis(this.task);// 插入操作历史记录
		// 任务的开始时间结束时间置空
		TaskManager.updateNullTaskEndDate(this.task.getId());
		TaskManager.updateNullTaskStartDate(this.task.getId());

		String source_fileCharset = this.sourceDef.getFileCharset();// 字符集
		String source_fileHeader = this.sourceDef.getFileHeader();// 文件头
		String source_filesPath = this.sourceDef.getFilePath();// 文件路径
		String source_fileSeparator = this.sourceDef.getFileSeparator();// 文件分割符
		String source_fileSuffix = this.sourceDef.getFileSuffix();// 文件后缀

		source_fileSeparator = FileUtils.getFileSeparator(source_fileSeparator);
		
		// 配置的文件目录
		String sourceFilePath = "";
		// 目标库名
		String targetTableOwner = "";
		// 文件路径下的 表的 用户名
		String fileTableOwner = "";
		
		//3.抓取配置的用户下的表和列
		TaskTabownerRelationMapper ttrm = (TaskTabownerRelationMapper)SpringUtil.getBean("taskTabownerRelationMapper");
		List<TaskTabownerRelation> list = ttrm.getTaskTabownerRelationByTaskId(this.task.getId());
		for(int i=0; i<list.size();i++){	
			TaskTabownerRelation ttr =(TaskTabownerRelation)list.get(i);
			sourceFilePath = ttr.getSourceTabowner();
			targetTableOwner = ttr.getTargetTabowner();
			logger.debug("sourceFilePath="+sourceFilePath);
			logger.debug("targetTabowner="+targetTableOwner);
		}
		if("".equals(targetTableOwner)) {
			targetTableOwner = this.targetDef.getDatabaseName();
		}
		if("".equals(targetTableOwner)) {
			sourceFilePath = source_filesPath;
		}
		 

		// 遍历目录下的所有文件
		List<String> filesList = HiveFileUtils.getfilePartitionNameListByPath(sourceFilePath, source_fileHeader, source_fileSuffix);

		// 记录预处理表线程执行的状态
		Map<String, String> registerThreadStatusMap = new LinkedHashMap<String, String>();

		logger.info(">>文件总数： filesList.size()==:" + filesList.size());

		

		
	
		

		// 表 Map  表：分区Map
		Map<String, Map<String, Integer>> tableMap = new HashMap<String, Map<String, Integer>>();

		// 文件路径 list
		for (int i = 0; i < filesList.size(); i++) {
			String filePath = (String) filesList.get(i);// 文件全路径
			String fileTableName = ""; // 文件表名
			if ("".equals(fileTableOwner)) {
				// 库名
				fileTableOwner = StringUtils.substringBetween(filePath,source_filesPath, File.separator);
			}
			if (fileTableOwner == null || "".equals(fileTableOwner)) {
				continue;
			}
			// 文件 表名
			fileTableName = StringUtils.substringBetween(filePath,
					fileTableOwner, File.separator);
			if (fileTableName == null || "".equals(fileTableName)) {
				continue;
			}
			String tablePath = source_filesPath + File.separator
					+ fileTableOwner + File.separator + fileTableName
					+ File.separator;
			// 分区名
			String tablePartitionName = StringUtils.substringBeforeLast(tablePath, File.separator);
			//表名未存入tableMap
			if (tableMap.get(fileTableName) == null) {
				Map<String, Integer> tmpPartitionMap1 = new HashMap<String, Integer>();
				// 是分区表
				if (tablePartitionName != null&& !"".equals(tablePartitionName)) {
					tmpPartitionMap1.put(tablePartitionName, 1);
				}
				tableMap.put(fileTableName, tmpPartitionMap1);
			} else {
				Map<String, Integer> tmpPartitionMap2 = tableMap.get(fileTableName);
				// 是分区表
				if (tablePartitionName != null&& !"".equals(tablePartitionName)) {
					if(tmpPartitionMap2.get(tablePartitionName)==null) {
						tmpPartitionMap2.put(tablePartitionName, 1);
						tableMap.put(fileTableName, tmpPartitionMap2);
					}		
				}
			}
		}

		int threadCount = 0;
		for (String tableName : tableMap.keySet()) {	
			Map<String, Integer> partitionMap = tableMap.get(tableName);
			threadCount++;
			HdpFileToHivePreThread thread = new HdpFileToHivePreThread(threadCount, task, sourceFilePath, targetTableOwner, sourceDef, targetDef, users, registerThreadStatusMap, fileTableOwner, tableName, partitionMap);
			this.pool.addExecuteTask(thread);
		}

		

		// 4.检查预处理是否完成，如果完成后状态设置为“预处理完成”
		while (true) {
			logger.debug("<" + this.task.getTaskName() + "> 检查预处理任务状态 ");
			if (this.pool.taskQueue.isEmpty() || this.pool.IS_POOL_STOP) {
				this.pool.pausableThreadPool.shutdown();
				if (this.pool.pausableThreadPool.isTerminated()) {
					if (registerThreadStatusMap.containsValue("failed")) {
						TaskManager.updateTaskStatus(this.task.getId(), 10);// 10=预处理完成有失败
					} else {
						TaskManager.updateTaskStatus(this.task.getId(), 2);// 2=预处理完成
					}

					logger.info("<" + this.task.getTaskName() + ">预处理任务完成");
					UbLogUtils.insertUbLog(users,String.format("HdpFileToHive[%s],结果 预处理任务完成",task.getTaskName()));
					PreTaskManager.pretreatMap.remove(this.task.getId());
					// 刷新页面
					// CometEngine engine =
					// CometContext.getInstance().getEngine();
					engine.sendToAll(ASYN_REFRESH_CHANNEL, true);
					break;
				}
			}
			try {
				Thread.sleep(2000);
			} catch (InterruptedException e) {
				e.printStackTrace();
			}
		}
		PreTaskHis.updatePreHis(this.task);// 修改历史记录
		this.pool.destroyPool();
		
		TaskManager.updateTaskEndDate(this.task.getId(), new Date());
		logger.info(source_filesPath + "预处理线程" + "结束!");
	}

}