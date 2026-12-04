package com.zhhr.rpc;

import org.apache.log4j.Logger;

import com.core.mask.TaskManager;
import com.core.mask.bean.TaskMsg;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.Task;
import com.zhhr.entity.Users;

public class MaskRPCImpl implements IMaskRPC {

	public static Logger logger = Logger.getLogger(MaskRPCImpl.class);

	@Override
	public TaskMsg stopTaskRPC(Task task) {
		logger.info("  RPC 调用停止任务： " + task.getTaskName());
		long start = System.currentTimeMillis();

		TaskManager taskManager = new TaskManager();
		TaskMsg msg = taskManager.stopTask(task);

		logger.info((System.currentTimeMillis() - start) / 1000.0 + "  秒 ， RPC 调用 停止完成  ，返回状态：" + msg.isSuccess());
		return msg;
	}

	@Override
	public TaskMsg startTaskRPC(Task task, Users user, SourceTargetDef sourceDef, SourceTargetDef targetDef,
			String realPath, boolean flag) {
		logger.info(user.getUserName() + "  RPC 调用任务： " + task.getTaskName());
		long start = System.currentTimeMillis();

		TaskManager taskManager = new TaskManager();
		TaskMsg msg = taskManager.startTask(task, user, sourceDef, targetDef, realPath, flag);

		logger.info((System.currentTimeMillis() - start) / 1000.0 + "  秒 ， RPC 调用  完成  ，返回状态：" + msg.isSuccess());
		return msg;
	}

	@Override
	public TaskMsg pauseTaskRPC(Task task) {
		logger.info("  RPC 调用暂停任务： " + task.getTaskName());
		long start = System.currentTimeMillis();

		TaskManager taskManager = new TaskManager();
		TaskMsg msg = taskManager.pauseTask(task);

		logger.info((System.currentTimeMillis() - start) / 1000.0 + "  秒 ， RPC 调用 暂停完成  ，返回状态：" + msg.isSuccess());
		return msg;
	}

	

}
