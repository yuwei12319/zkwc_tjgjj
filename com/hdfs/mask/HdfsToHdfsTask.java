package com.hdfs.mask;

import java.util.Date;
import java.util.LinkedList;
import java.util.List;

import com.core.mask.AbstractFileToFileTask;
import com.core.mask.AbstractHdfsToHdfsTask;
import com.core.mask.TableTaskManager;
import com.core.mask.TaskManager;
import com.core.pool.ThreadPool;
import com.core.utils.FileUtils;
import com.core.utils.StringUtils;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.entity.TaskHis;
import com.zhhr.entity.Users;
import com.zhhr.util.ParamUtil;

/**
 * hdfs脱敏
 * 
 * @author zcy Jan 3, 2017 10:56:26 AM
 */
public class HdfsToHdfsTask extends AbstractFileToFileTask {

	Task task = null;
	TableTask tableTask = null;
	ThreadPool pool = null;
	boolean startFlag = false;
	private Users users = null;// 用户信息

	private SourceTargetDef sourceDef = null;// 源信息

	private SourceTargetDef targetDef = null;// 目标信息

	String realPath = "";// 接口路径
	boolean isTaskRun = false; // 任务线程池
	boolean isTableTaskRun = false; // 表任务线程池

	public HdfsToHdfsTask(ThreadPool pool, Task task, Users users, SourceTargetDef sourceDef, SourceTargetDef targetDef,
			String realPath, Boolean flag) {
		this.pool = pool;
		this.task = task;
		this.users = users;
		this.sourceDef = sourceDef;
		this.targetDef = targetDef;
		this.realPath = realPath;
		this.isTaskRun = true;
		this.startFlag = flag;
	}

	public HdfsToHdfsTask(ThreadPool pool, Task task, TableTask tableTask, Users users, SourceTargetDef sourceDef,
			SourceTargetDef targetDef, String realPath) {
		this.pool = pool;
		this.task = task;
		this.users = users;
		this.sourceDef = sourceDef;
		this.targetDef = targetDef;
		this.realPath = realPath;
		this.tableTask = tableTask;
		this.isTableTaskRun = true;
	}

	public void run() {

		String filesPath = this.sourceDef.getFilePath();// 文件目录

		filesPath = StringUtils.getNewFilePath(filesPath);

		String fileSuffix = this.sourceDef.getFileSuffix();// 文件后缀
		// -----------------------------------------------------------------------------
		String fileName = "";// 文件名称
		String filePath = "";// 文件路径
		String cols = "";// 列名s

		TaskHis taskHis = null;
		// 1.得到脱敏或迁移表

		List<TableTask> tempList = null;

		TaskManager.updateTaskStatus(this.task.getId(), 3);// 主任务3=执行中
		TaskManager.updateTaskStartDate(this.task.getId(), new Date());// 主任务 设置开始时间
		TaskManager.updateNullTaskEndDate(this.task.getId());// 主任务 结束时间先置空

		if (isTaskRun) {// 主任务
			tempList = super.getDisableTableTaskByTaskId(this.task.getId());
			taskHis = super.insertMainHis(this.task);// 插入主任务历史记录
		} else if (isTableTaskRun) {// 子任务(表任务)
			taskHis = super.insertMainHis(this.task);// 插入主任务历史记录
			TableTaskManager.updateTableTaskStatus(this.tableTask.getTableId(), 3); // 子任务3=执行中
			TableTaskManager.updateTableTaskStartDate(this.tableTask.getTableId(), new Date());// 子任务设置开始时间
			TableTaskManager.updateNullTableTaskEndDate(this.tableTask.getTableId());// 子任务清空结束时间
			tempList = super.getTableTaskByTableId(this.tableTask.getTableId());
		}

		String rulesPath = ParamUtil.getParamValue("LOG_FILE_PATH");
		// 算法目录
		String interfaceUrl = this.realPath + "/WEB-INF/classes/beans/";// 算法接口路径

		// 普通文本
		for (int i = 0; i < tempList.size(); i++) {

			TableTask tableTask = tempList.get(i);

			super.insertBranchHis(taskHis, tableTask);// 插入表任务历史记录

			filePath = tableTask.getTableName();// 文件全路径
			fileName = FileUtils.getFileName(filesPath, filePath, fileSuffix);// 文件名去掉后缀
			String table_id = tableTask.getTableId();
			if (!isMaskingSucess(filePath)) {// 还未导入成功
				HdfsToHdfsThread thread = new HdfsToHdfsThread(i, this.sourceDef,
						this.targetDef, this.task, rulesPath, interfaceUrl,tableTask);
				this.pool.addExecuteTask(thread);
			} else {
				logger.info("已经导入成功!");
			}
		}

		while (true) {
			logger.debug("<" + this.task.getTaskName() + "> check is over ");
			if (this.pool.taskQueue.isEmpty() || this.pool.IS_POOL_STOP) {// this.pool.taskQueue.isEmpty() 等待的线程为空
				this.pool.pausableThreadPool.shutdown();// 线程池停止接收任何线程
				if (this.pool.pausableThreadPool.isTerminated()) {

					break;

				}
			}

			try {
				Thread.sleep(1000);
			} catch (InterruptedException e) {
				e.printStackTrace();
			}
		}

		// super.updateTaskStatus(this.task);
		if (isTaskRun) {// 0初始化；1.预处理中;2预处理完成;3执行中；4成功；5失败；6暂停；7停止；8禁用；9完成
			logger.info("<" + this.task.getTaskName() + ">任务完成");
			TaskManager.taskMap.remove(this.task.getId());
		} else if (isTableTaskRun) {
			logger.info("<" + this.tableTask.getTableName() + ">任务完成");
			TableTaskManager.tableTaskMap.remove(this.tableTask.getTableId());
		}

		logger.info("文件脱敏任务完成!!");
		super.updateTaskStatus(this.task);

		super.updateHis(this.task, tempList);// 结束时更新
		// 释放资源
		this.pool.destroyPool();

	}

	@Override
	public int getThreadRowNum() {
		return 0;
	}

	@SuppressWarnings("unchecked")
	@Override
	public LinkedList prepareThread(String sourceOwner) {
		return null;
	}

}