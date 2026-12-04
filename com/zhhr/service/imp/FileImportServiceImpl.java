package com.zhhr.service.imp;

import java.io.File;

import javax.annotation.Resource;

import org.springframework.stereotype.Service;

import com.core.mask.TaskManager;
import com.core.mask.bean.TaskMsg;
import com.core.pretreatment.filetodb.FileImportPretreatment;
import com.core.pretreatment.filetodb.HiveImportPretreatment;
import com.zhhr.dao.SourceTargetDefMapper;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.Task;
import com.zhhr.entity.Users;
import com.zhhr.service.FileImportService;
import com.zhhr.vo.FileImportBean;

@Service("fileImportService")
public class FileImportServiceImpl implements FileImportService {
	@Resource
	private SourceTargetDefMapper sourceTargetMapper;
	
	@Resource
	private com.zhhr.dao.TaskMapper taskMapper;

	/**
	 * 检验文件路径
	 */
	public String checkFilePath(String fileSourceId) {
		SourceTargetDef source = sourceTargetMapper
				.selectByPrimaryKey(fileSourceId);
		String filePath = source.getFilePath();
		File file = new File(filePath);
		if (!file.exists()) {
			filePath = filePath + "_failre";
			return filePath;
		} else {
			return filePath;
		}
	}

	/**
	 * 文件导入到库
	 */
	public TaskMsg importFileToDB(FileImportBean fileImportBean) {
		// 获取文件源实体
		SourceTargetDef sourceDef = sourceTargetMapper.selectByPrimaryKey(fileImportBean.getFileSourceId());
		// 获取数据库目标实体
		SourceTargetDef targetDef = sourceTargetMapper.selectByPrimaryKey(fileImportBean.getDataBaseTarget());
		// 启动任务
		TaskMsg msg = TaskManager.startFileImportTask(sourceDef, targetDef,	fileImportBean);
		return msg;
	}

	/**
	 * 预处理
	 */
	@Override
	public void pretreatment(Task task,Users users) {
		String[] IDArr = new String[]{task.getId()};
		//删除原有数据
		taskMapper.delTable(IDArr);
		if("HIVE".equals(task.getAttribute10())){
			HiveImportPretreatment hipt = new HiveImportPretreatment(task,users);
			hipt.start();
		}else{
			FileImportPretreatment fipt = new FileImportPretreatment(task,users);
			fipt.start();
		}
	}

	@Override
	public TaskMsg startTask(Task task,boolean isTaskRun,boolean startFlag) {
		// 获取文件源实体
		SourceTargetDef sourceDef = sourceTargetMapper.selectByPrimaryKey(task.getSourceId());

		// 获取数据库目标实体
		SourceTargetDef targetDef = sourceTargetMapper.selectByPrimaryKey(task.getTargetId());
		if(task.getAttribute1()!=null){
			sourceDef.setFilePath(sourceDef.getFilePath()+task.getAttribute1().replace("-","")+"/");
		}
		TaskMsg msg = TaskManager.startTask(sourceDef, targetDef, task,isTaskRun,startFlag);
		return msg;
	}

}
