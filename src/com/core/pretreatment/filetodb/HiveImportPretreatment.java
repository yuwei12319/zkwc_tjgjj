package com.core.pretreatment.filetodb;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

import org.apache.log4j.Logger;

import com.core.mask.TaskManager;
import com.core.utils.FileUtils;
import com.zhhr.dao.SourceTargetDefMapper;
import com.zhhr.dao.TableTaskMapper;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.entity.Users;
import com.zhhr.util.SpringUtil;
import com.zhhr.util.TaskStatusContants;
import com.zhhr.util.UUIDUtil;

public class HiveImportPretreatment extends Thread {
	Logger logger = Logger.getLogger(HiveImportPretreatment.class);
	private Users users;
	private Task task;
	private String database;
	
	public HiveImportPretreatment(Task task,Users users) {
		this.task = task;
		this.users = users;
	}

	@Override
	public void run() {
		logger.info("进入文件入库预处理线程！");
		TaskManager.updateTaskStatus(this.task.getId(), TaskStatusContants.TASK_STATUS_PRE_RUNNING);
		SourceTargetDefMapper sourceTargetMapper = (SourceTargetDefMapper)SpringUtil.getBean("sourceTargetDefMapper");
		TableTaskMapper ttm = (TableTaskMapper) SpringUtil.getBean("tableTaskMapper");
		SourceTargetDef sourceDef = sourceTargetMapper.selectByPrimaryKey(task.getSourceId());
		SourceTargetDef targetDef = sourceTargetMapper.selectByPrimaryKey(task.getTargetId());
		String fileSuffix = sourceDef.getFileSuffix();//文件后缀
		//String isGenSql = this.task.getAttribute7();
		//String isMergeFile = this.task.getAttribute6();
		String isGenSql = "N";
		String isMergeFile = "N";
		
		this.database = targetDef.getDataBase();
		
		//任务的开始时间结束时间置空
		TaskManager.updateNullTaskEndDate(this.task.getId());
		TaskManager.updateNullTaskStartDate(this.task.getId());
		TaskManager.updateTaskStartDate(this.task.getId(), new Date());
		
		String fileHeader = sourceDef.getFileHeader();
		
		String dir = sourceDef.getFilePath();
		logger.info("源目录：" + dir);
		File root = new File(dir);
		if(!root.exists()){
			logger.info("源目录不存在！" + dir);
			return;
		}
		
		File[] tables = root.listFiles();
		
		if(tables.length <= 0){
			logger.info("源目录下文件数量为0！");
			TaskManager.updateTaskStatus(this.task.getId(), TaskStatusContants.TASK_STATUS_PRE_COMPLETE);
			TaskManager.updateTaskEndDate(this.task.getId(), new Date());
			return;
		}
		
		int taskNo = 0;
		for(int i = 0;i < tables.length;i++){
			File table = tables[i];
			String fileName = table.getName();
			
			if(null != sourceDef.getFileSuffix() && "".equals(sourceDef.getFileSuffix())){
				if(fileName.endsWith(".sql") || fileName.endsWith(".SQL")){
					continue;
				}  
			}
			
			if(fileName.lastIndexOf(".") != -1){
				String suffix = fileName.substring(fileName.lastIndexOf("."));
				logger.info("文件名："+fileName + ",拓展名为："+suffix);
				if(".sql".equals(suffix) || ".header".equals(suffix) || ".EOK".equals(suffix)){
					continue;
				}
			}
			
			if(isMergeFile != null && "Y".equals(isMergeFile)){
				if(table.isDirectory()){
					logger.info("源为合并文件，暂不处理文件夹！文件路径："+table.getAbsolutePath());
					continue;
				}
			}else{
				if(table.isFile()){
					logger.info("源为非合并文件，暂不处理文件！文件路径："+table.getAbsolutePath());
					continue;
				}
			}
			
			TableTask tableTask = new TableTask();
			tableTask.setTableId(UUIDUtil.getUUID());
			tableTask.setTableNo(taskNo + "");
			tableTask.setTaskId(this.task.getId());
			String tblName = table.getName();
			if(isMergeFile != null && "Y".equals(isMergeFile)){
				tblName = tblName.substring(0, tblName.lastIndexOf(fileSuffix));
			}
			tableTask.setTableName(tblName);// 表名
			tableTask.setTableOwner(table.getParentFile().getName());// 表OWNER
			
			//Map<String, Long> map = getTotalLines(table.getParent(),table,fileHeader);
			tableTask.setStoreSize(0L);// 存储大小(字节)
			tableTask.setSourceCount(0L);// 行数
			tableTask.setLastAnalyzed(new Date());// 分析日期
			tableTask.setMaskWay("1");//2=分区
			tableTask.setPartitionTable("N");//分区表Y是；N不是
			tableTask.setSourceId(this.task.getSourceId());
			tableTask.setTargetId(this.task.getTargetId());
			tableTask.setTargetTableOwner(this.task.getAttribute4());
			tableTask.setTargetTableName(null);// 目标表和源表名称一样
			tableTask.setSeqLevel(5);// 默认优先级
			tableTask.setStatus(2);// 2=预处理完成;
			tableTask.setThreadCount(this.task.getThreadCount());// 线程数取任务的线程数
			tableTask.setCreatedBy(users.getUserId());
			tableTask.setCreationDate(new Date());
			tableTask.setSplitNumber(0L);// 分页数
			tableTask.setSubmitNumber(0L);// 提交数
			tableTask.setRebuildTarget(this.task.getRebuildTarget());//重建目标表
			tableTask.setDropTmp(this.task.getDropTmp());//是否删除临时表
			tableTask.setIsSysCount(this.task.getIsSysCount());//数据量是否来自系统表
			tableTask.setSkipDirtyData(this.task.getSkipDirtyData());
			tableTask.setBussineType("MOVE");
			tableTask.setDisableStatus(0);
			
			if(isGenSql != null && "Y".equals(isGenSql)){
				String sqlPath = table.getParent() + File.separator;
				if(isMergeFile != null && "Y".equals(isMergeFile)){
					sqlPath += tblName + ".sql";
				}else{
					sqlPath += tblName + File.separator + tblName + ".sql";
				}
				String createSQL = FileUtils.getFileContent(sqlPath);
				tableTask.setCreateTableSql(createSQL);
			}
			ttm.insertSelective(tableTask);
			taskNo++;
		}
		//更新结束时间
		TaskManager.updateTaskEndDate(this.task.getId(), new Date());
		TaskManager.updateTaskStatus(this.task.getId(), TaskStatusContants.TASK_STATUS_PRE_COMPLETE);
		logger.info("文件入库预处理线程预处理完成!");
	}
	
	
	public Map<String,Long> getTotalLines(String filePath,File table,String fileHeader) {
		String isGenSql = this.task.getAttribute7();
		String isMergeFile = this.task.getAttribute6();
		
		Map<String,Long> fileInfo = new HashMap<String,Long>();
		File dir;
		File[] files = null;
		if(isMergeFile != null && "Y".equals(isMergeFile)){
			dir = new File(filePath);
			files = new File[]{table};
		}else{
			dir = new File(filePath + File.separator + table.getName());
			files = dir.listFiles();
		}
		InputStream is = null;
		BufferedReader br = null;
		long count = 0;
		long size = 0;
		try{
			f:for(int j = 0;j < files.length;j++){
				String fileName = files[j].getName();
				if(fileName.lastIndexOf(".") != -1){
					String suffix = fileName.substring(fileName.lastIndexOf("."));
					logger.info("文件名："+fileName + ",拓展名为："+suffix);
					if(".sql".equals(suffix) || ".header".equals(suffix) || ".EOK".equals(suffix)){
						continue f;
					}
				}
				FileInputStream fis = new FileInputStream(files[j]);
				size += fis.getChannel().size();
				
				br = new BufferedReader(new InputStreamReader(fis));
				while(true){
					String line = br.readLine();
					if(line != null && !"".equals(line.trim())){
						++count;
					}else{
						break;
					}
				}
			}
		
			if("N".equals(fileHeader)){
				count = count - 1;
			}
			
			fileInfo.put("line", count);
			fileInfo.put("size", size);
		} catch(Exception e){
			e.printStackTrace();
		} finally{
			try {
				if(is != null){
					is.close();
				}
				if(br != null){
					br.close();
				}
			} catch (IOException e) {
				e.printStackTrace();
			}
		}
		return fileInfo;
    }
}
