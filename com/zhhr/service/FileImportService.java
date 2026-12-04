package com.zhhr.service;

import com.core.mask.bean.TaskMsg;
import com.zhhr.entity.Task;
import com.zhhr.entity.Users;
import com.zhhr.vo.FileImportBean;

public interface FileImportService {
	/**
	 * 校验文件路径
	 * @param filePath
	 * @return
	 */
	public String checkFilePath(String fileSourceId);
	/**
	 * 文件导入
	 */
	public TaskMsg importFileToDB(FileImportBean fileImportBean);
	
	public void pretreatment(Task task,Users users);
	
	/**
	 * 执行
	 * @param task
	 * @return 
	 */
	public TaskMsg startTask(Task task,boolean isTaskRun,boolean startFlag);
}
