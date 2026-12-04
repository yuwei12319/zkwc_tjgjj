package com.zhhr.service.imp;

import java.util.List;
import java.util.Map;

import javax.annotation.Resource;

import org.apache.log4j.Logger;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.zhhr.dao.DesensitizeTaskMapper;
import com.zhhr.entity.DesensitizeTask;
import com.zhhr.service.DesensitizeTaskService;
import com.zhhr.util.UUIDUtil;

@Service(value="desensitizeTaskServiceImpl")
public class DesensitizeTaskServiceImpl implements DesensitizeTaskService {

	private Logger logger = Logger.getLogger(getClass());
	
	@Resource
	private DesensitizeTaskMapper desensitizeTaskMapper;

	@Override
	@Transactional
	public int addTask(DesensitizeTask task) {
		try {
			task.setDesensitizeTaskId(UUIDUtil.getUUID());
			int num=desensitizeTaskMapper.insertDesensitizeTask(task);
			return num;
		} catch (Exception e) {
			logger.error("添加脱敏任务失败!"+e.getMessage());
			return -1;
		}
	}

	@Override
	@Transactional
	public int editTask(DesensitizeTask task) {
		try {
			int num=desensitizeTaskMapper.updateTask(task);
			return num;
		} catch (Exception e) {
			logger.error("修改脱敏任务失败!"+e.getMessage());
			return -1;
		}
	}

	@Override
	public List<DesensitizeTask> getTaskList(
			Map<String, Object> param) {
		return desensitizeTaskMapper.queryTaskList(param);
	}

	@Override
	public DesensitizeTask getTaskById(String id) {
		return desensitizeTaskMapper.queryTaskById(id);
	}
	
	@Override
	public void batchDeleteByTaskId(String taskIds) {
		desensitizeTaskMapper.batchDeleteByTaskId(taskIds.split(","));
		
	}
	
	@Override
	public List<DesensitizeTask> getTaskListByMap(DesensitizeTask desensitizeTask){
	
		return desensitizeTaskMapper.queryTaskListByMap(desensitizeTask);
	}
	
	@Override
	public List<DesensitizeTask> getTaskListByTask(DesensitizeTask desensitizeTask){
		return desensitizeTaskMapper.queryTaskListByTask(desensitizeTask);
	}

}
