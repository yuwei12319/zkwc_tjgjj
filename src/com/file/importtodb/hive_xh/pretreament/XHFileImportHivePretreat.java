package com.file.importtodb.hive_xh.pretreament;

import java.io.File;
import java.sql.Connection;
import java.util.Date;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.apache.commons.lang.StringUtils;
import org.apache.log4j.Logger;
import com.core.mask.TaskManager;
import com.core.pool.ThreadPool;
import com.core.pretreatment.PreTaskHis;
import com.core.pretreatment.PreTaskManager;
import com.core.utils.FileUtils;
import com.core.utils.UbLogUtils;
import com.file.importtodb.hive_xh.util.XhHiveBroker;
import com.file.importtodb.hive_xh.util.XhHiveFileUtils;
import com.zhhr.dao.SourceTargetDefMapper;
import com.zhhr.dao.TableColumnsTaskMapper;
import com.zhhr.dao.TablePartitionTaskMapper;
import com.zhhr.dao.TableTaskMapper;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.entity.Users;
import com.zhhr.util.SpringUtil;
import com.zhhr.util.TaskStatusContants;

public class XHFileImportHivePretreat extends Thread {

	Logger logger = Logger.getLogger(XHFileImportHivePretreat.class);
	Task task = null; // 任务
	ThreadPool pool = null;// 线程池
	Users users = null;// 操作用户

	public XHFileImportHivePretreat(ThreadPool pool, Task task, Users users) {
		this.pool = pool;
		this.task = task;
		this.users = users;
	}

	/**
	 * 得到连接
	 * 
	 * @param sourceTargetId
	 * @return
	 */
	public Connection getDbConnection(String sourceTargetId) {
		XhHiveBroker hb = new XhHiveBroker();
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
		logger.info("进入文件入库预处理线程！");
		// 2.设置预处理状态为“预处理中”
		TaskManager.updateTaskStatus(this.task.getId(), TaskStatusContants.TASK_STATUS_PRE_RUNNING);
		
		SourceTargetDefMapper sourceTargetMapper = (SourceTargetDefMapper)SpringUtil.getBean("sourceTargetDefMapper");
		TableTaskMapper ttm = (TableTaskMapper) SpringUtil.getBean("tableTaskMapper");
		SourceTargetDef sourceDef = sourceTargetMapper.selectByPrimaryKey(task.getSourceId());
		SourceTargetDef targetDef = sourceTargetMapper.selectByPrimaryKey(task.getTargetId());
		
		//String isGenSql = this.task.getAttribute7();
		
		PreTaskHis.insertPreHis(this.task);// 插入操作历史记录
		// 任务的开始时间结束时间置空
		TaskManager.updateNullTaskEndDate(this.task.getId());
		TaskManager.updateNullTaskStartDate(this.task.getId());

		String source_fileCharset = sourceDef.getFileCharset();// 字符集
		String source_fileHeader = sourceDef.getFileHeader();// 文件头
		// 配置的文件目录
		String source_filesPath = sourceDef.getFilePath();// 文件路径
		String source_fileSeparator = sourceDef.getFileSeparator();// 文件分割符
		String source_fileSuffix = sourceDef.getFileSuffix();// 文件后缀
		source_fileSeparator = FileUtils.getFileSeparator(source_fileSeparator);		
		// 目标库名
		String targetTableOwner = targetDef.getDatabaseName();
		
		// 遍历目录下的所有文件
		List<String> filesList = XhHiveFileUtils.getfilePartitionNameListByPath(source_filesPath, source_fileHeader, source_fileSuffix);

		// 记录预处理表线程执行的状态
		Map<String, String> registerThreadStatusMap = new LinkedHashMap<String, String>();

		logger.info(">>文件总数： filesList.size()==:" + filesList.size());

		// 表 Map  表：分区Map
		Map<String, Map<String, Integer>> tableMap = new HashMap<String, Map<String, Integer>>();
		
		//源文件目录
		String fileTableOwner = source_filesPath;
		String fileTableName;  // 文件表名
		// 文件路径 list
		for (int i = 0; i < filesList.size(); i++) {
			String filePath = (String) filesList.get(i);// 文件全路径		
			// 文件表名
			fileTableName = StringUtils.substringBetween(filePath,fileTableOwner, File.separator);
			if (fileTableName == null || "".equals(fileTableName)) {
				continue;
			}
			String tablePath = fileTableOwner + fileTableName+ File.separator;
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
			XHFileImportHivePreThread thread = new XHFileImportHivePreThread(threadCount, task,sourceDef, targetDef, users, registerThreadStatusMap, fileTableOwner, tableName, targetTableOwner,partitionMap);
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
					UbLogUtils.insertUbLog(users,String.format("XH[%s],结果 预处理任务完成",task.getTaskName()));
					PreTaskManager.pretreatMap.remove(this.task.getId());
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