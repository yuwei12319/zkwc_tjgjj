package com.zhhr.rpc;

import com.core.mask.bean.TaskMsg;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.Task;
import com.zhhr.entity.Users;

public interface IMaskRPC {

	TaskMsg stopTaskRPC(Task task);
	TaskMsg pauseTaskRPC(Task task);
	

	TaskMsg startTaskRPC(Task task, Users user, SourceTargetDef sourceDef, SourceTargetDef targetDef, String realPath,
			boolean flag);

}
