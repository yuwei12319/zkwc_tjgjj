package com.oracledump.mask;

import com.core.mask.AbstractFileToFileTask;
import com.core.mask.TableTaskManager;
import com.core.mask.TaskManager;
import com.core.pool.ThreadPool;
import com.core.utils.FileUtils;
import com.core.utils.StringUtils;
import com.core.utils.UbLogUtils;
import com.oracledump.mask.OracleDumpToOracleDumpTask;
import com.oracledump.mask.OracleDumpToOracleDumpThread;
import com.oracledump.utils.OracleDataPumpAndDumpUtils;
import com.oracledump.utils.OracleDumpUtils;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.entity.TaskHis;
import com.zhhr.entity.Users;
import com.zhhr.util.ParamUtil;

import java.io.File;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedList;
import java.util.List;
import org.apache.log4j.Log4jUtil;
import org.apache.log4j.Logger;
import plugin.util.Messages;

public class OracleDumpToOracleDumpTask extends AbstractFileToFileTask {
	Logger task_logger;
	Task task;
	TableTask tableTask;
	ThreadPool pool;
	private Users users;
	private SourceTargetDef sourceDef;
	private SourceTargetDef targetDef;
	String realPath;
	boolean isTaskRun;
	boolean isTableTaskRun;
	boolean startFlag;

	public OracleDumpToOracleDumpTask(ThreadPool pool, Task task, Users users, SourceTargetDef sourceDef,
			SourceTargetDef targetDef, String realPath, Boolean flag) {
		this.task_logger = null;
		this.task = null;
		this.tableTask = null;
		this.pool = null;

		this.users = null;

		this.sourceDef = null;

		this.targetDef = null;

		this.realPath = "";
		this.isTaskRun = false;
		this.isTableTaskRun = false;
		this.startFlag = false;

		this.pool = pool;
		this.task = task;
		this.users = users;
		this.sourceDef = sourceDef;
		this.targetDef = targetDef;
		this.realPath = realPath;
		this.isTaskRun = true;
		this.startFlag = flag.booleanValue();
		Thread.currentThread().setName("file_to_file_task_" + task.getId());
		this.task_logger = Log4jUtil.getLogger("TASK_" + this.task.getId());
	}

	public OracleDumpToOracleDumpTask(ThreadPool pool, Task task, TableTask tableTask, Users users,
			SourceTargetDef sourceDef, SourceTargetDef targetDef, String realPath) {
		this.task_logger = null;
		this.task = null;
		this.tableTask = null;
		this.pool = null;
		this.users = null;
		this.sourceDef = null;
		this.targetDef = null;
		this.realPath = "";
		this.isTaskRun = false;
		this.isTableTaskRun = false;
		this.startFlag = false;
		this.pool = pool;
		this.task = task;
		this.users = users;
		this.sourceDef = sourceDef;
		this.targetDef = targetDef;
		this.realPath = realPath;
		this.tableTask = tableTask;
		this.isTableTaskRun = true;
		Thread.currentThread().setName("file_to_file_tableTask_" + tableTask.getTableId());
		this.task_logger = Log4jUtil.getLogger("TASK_" + this.task.getId());
	}

	public void run() {
		String filesPath = this.sourceDef.getFilePath();

		filesPath = StringUtils.getNewFilePath(filesPath);

		TaskHis taskHis = null;

		String fileSuffix = this.sourceDef.getFileSuffix();

		List<TableTask> tableTaskList = null;

		String smsContact = Messages.getString("sms.mobile");
		if (this.isTaskRun) {
			if (this.startFlag
					|| (this.task.getBusinessChannel() != null && !this.task.getBusinessChannel().trim().equals("")
							&& this.task.getBusinessChannel().trim().equals("Shell"))) {
				tableTaskList = getDisableTableTaskByTaskId(this.task.getId());
			} else {

				if (this.task.getBusinessChannel() != null && !this.task.getBusinessChannel().trim().equals("")
						&& this.task.getBusinessChannel().trim().equals("Shell_tables")) {
					tableTaskList = this.task.getTableTasks();
				} else {
					tableTaskList = getDisableAndFailTableTaskByTaskId(this.task.getId());
				}

				if (tableTaskList == null || tableTaskList.size() == 0) {
					logger.info("全部任务已经执行成功!不再执行!");
					this.task_logger.info("全部任务已经执行成功!不再执行!");
					TaskManager.updateTaskStatus(this.task.getId(), 4);
					this.pool.destroyPool();
					TaskManager.taskMap.remove(this.task.getId());

					return;
				}
			}
			TaskManager.updateTaskStartDate(this.task.getId(), new Date());
			TaskManager.updateNullTaskEndDate(this.task.getId());
			TaskManager.updateTaskStatus(this.task.getId(), 3);
		} else if (this.isTableTaskRun) {
			tableTaskList = getTableTaskByTableId(this.tableTask.getTableId());
		}

		taskHis = insertMainHis(this.task);

		if (this.isTableTaskRun) {
			TableTaskManager.updateTableTaskStatus(this.tableTask.getTableId(), 3);
			TableTaskManager.updateTableTaskStartDate(this.tableTask.getTableId(), new Date());
			TableTaskManager.updateNullTableTaskEndDate(this.tableTask.getTableId());
		}

		String rulesPath = ParamUtil.getParamValue("LOG_FILE_PATH");
		String interfaceUrl = String.valueOf(this.realPath) + "/WEB-INF/classes/beans/";

		logger.info(">>tempList.size()==:" + tableTaskList.size());
		this.task_logger.info(">>tempList.size()==:" + tableTaskList.size());

	//	TableTask tableTask = null;
		String source_fileHeader = this.sourceDef.getFileHeader();
		String source_filesPath = StringUtils.getNewFilePath(this.sourceDef.getFilePath());
		String source_fileSeparator = this.sourceDef.getFileSeparator();
		String source_fileSuffix = this.sourceDef.getFileSuffix();
		String target_filesPath = this.targetDef.getFilePath();
		List<String> fileList = null;
		try {
			fileList = FileUtils.getfileNameListByPath(source_filesPath, source_fileHeader, source_fileSuffix);
		} catch (Exception e1) {
			e1.printStackTrace();
		}

		if (fileSuffix == null)
			fileSuffix = "";
		OracleDataPumpAndDumpUtils utils = new OracleDataPumpAndDumpUtils();
		if (this.isTableTaskRun) {
			fileList=new ArrayList<String>();
			fileList.add(tableTask.getAttribute2());
		}
		for (int i = 0; i < fileList.size(); i++) {
			utils.copyOracleDumpFile((String) fileList.get(i),
					String.valueOf(target_filesPath) + (new File((String) fileList.get(i))).getName());

			OracleDumpToOracleDumpThread thread = new OracleDumpToOracleDumpThread(i, (String) fileList.get(i),
					tableTaskList, this.sourceDef, this.targetDef, this.users, this.task, rulesPath, interfaceUrl);

			this.pool.addExecuteTask(thread);
			logger.info("文件:" + (String) fileList.get(i) + "脱敏线程" + i + "加入线程池..");
			this.task_logger.info("文件:" + (String) fileList.get(i) + "脱敏线程" + i + "加入线程池..");
		}
		while (true) {
			logger.debug("<" + this.task.getTaskName() + "> check is over ");
			this.task_logger.debug("<" + this.task.getTaskName() + "> check is over ");

			if (this.pool.taskQueue.isEmpty() || this.pool.IS_POOL_STOP) {
				this.pool.pausableThreadPool.shutdown();
				if (this.pool.pausableThreadPool.isTerminated()) {
					break;
				}
			}
			try {
				Thread.sleep(1000L);
			} catch (InterruptedException e) {
				e.printStackTrace();
			}
		}

		if (this.isTaskRun) {
			logger.info("<" + this.task.getTaskName() + ">任务完成");
			this.task_logger.info("<" + this.task.getTaskName() + ">任务完成");
			TaskManager.taskMap.remove(this.task.getId());
			updateTaskStatus(this.task);
		} else if (this.isTableTaskRun) {
			logger.info("<" + this.tableTask.getTableName() + ">任务完成");
			this.task_logger.info("<" + this.tableTask.getTableName() + ">任务完成");
			TableTaskManager.tableTaskMap.remove(this.tableTask.getTableId());
			if ("X".equals(this.sourceDef.getFileHeader())) {
				TaskManager.updateTaskStatus(this.task.getId(), 4);
			}
		}

		logger.info("文件脱敏任务完成!!");
		this.task_logger.info("文件脱敏任务完成!!");

		//updateTableTaskStatus(this.task);

		UbLogUtils.insertUbLog(this.users, this.isTableTaskRun ? tableTask.getTableId() : this.task.getId(),
				this.isTableTaskRun);

		this.pool.destroyPool();

		asynRefreshPage();
	}

	public int getThreadRowNum() {
		return 0;
	}

	public LinkedList prepareThread(String sourceOwner) {
		return null;
	}
}
