package com.file.importtodb.hive_xh.pretreament;

import java.io.File;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
import org.apache.log4j.Logger;
import com.core.mask.TaskManager;
import com.core.utils.FileUtils;
import com.zhhr.dao.TablePartitionTaskMapper;
import com.zhhr.dao.TableTaskMapper;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.TablePartitionTask;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.entity.Users;
import com.zhhr.util.SpringUtil;
import com.zhhr.util.UUIDUtil;

public class XHFileImportHivePreThread implements Runnable {

	Logger logger = Logger.getLogger(XHFileImportHivePreThread.class);
	
	private int threadCount;
	Task task = null;	
	SourceTargetDef sourceDef = null;
	SourceTargetDef targetDef = null;
	Users users = null;
	Map<String, String> registerThreadStatusMap = null;
	String fileTableOwner = null;
	String fileTableName = null;
	String targetOwner = null;
	Map<String,Integer> partitionMap = null;
	
	public XHFileImportHivePreThread(int threadCount, Task task,
			SourceTargetDef sourceDef, SourceTargetDef targetDef, Users users,
			Map<String, String> registerThreadStatusMap, String fileTableOwner,
			String fileTableName, String targetOwner,
			Map<String, Integer> partitionMap) {
		
		this.threadCount = threadCount;
		this.task = task;
		this.sourceDef = sourceDef;
		this.targetDef = targetDef;
		this.users = users;
		this.registerThreadStatusMap = registerThreadStatusMap;
		this.fileTableOwner = fileTableOwner;
		this.fileTableName = fileTableName;
		this.targetOwner = targetOwner;
		this.partitionMap = partitionMap;
	}

	@Override
	public void run() {
		logger.info(this.fileTableOwner + "预处理线程" + this.threadCount + "开始!");
		TaskManager.updateTaskStartDate(this.task.getId(), new Date());
		TableTaskMapper ttm = (TableTaskMapper) SpringUtil.getBean("tableTaskMapper");
		
		// 在二元库tablePartition中存入表的分区信息
		TablePartitionTaskMapper tptm = (TablePartitionTaskMapper) SpringUtil.getBean("tablePartitionTaskMapper");
		
		String firstPartitionName = null;
		Date date = new Date();
		
		TableTask table = new TableTask();
		
		table.setTableId(UUIDUtil.getUUID());
		table.setTableNo(threadCount + "");
		table.setTaskId(this.task.getId());
		table.setSourceId(this.sourceDef.getSourceTargetId());
		table.setTargetId(this.targetDef.getSourceTargetId());
		table.setTableName(fileTableName);
		table.setTableOwner(fileTableOwner);
		table.setTargetTableOwner(targetOwner);
		table.setTargetTableName(fileTableName);// 目标表和源表名称一样
		// table.setSourceCount(num_rows);//num_rows
		if (partitionMap.size() > 0) {
			table.setMaskWay("2");// 2=分区
			table.setPartitionTable("Y");// 分区表Y是；N不是
		} else {
			// 1=分页
			table.setMaskWay("1");
			table.setPartitionTable("N");
		}
		table.setSeqLevel(5);
		table.setStatus(2);// 0初始化
		table.setCreatedBy(users.getUserId());
		table.setCreationDate(date);
		//是否重建目标表
		table.setSubcategory(task.getTruncatetgtdata() == 1 ? "Y" : "N");
		table.setBussineType("MOVE");
		String sqlPath=fileTableOwner+fileTableName+File.separator+fileTableName+".sql";
		String createSQL = FileUtils.getFileContent(sqlPath);
		table.setCreateTableSql(createSQL);
		ttm.insertSelective(table);
		
		
		if("Y".equals(table.getPartitionTable())){
			List<TablePartitionTask> tablePartitionList = new ArrayList<TablePartitionTask>();
			int partitionNum = 0;
			for(String partitionName : partitionMap.keySet()) {
				TablePartitionTask tpt = new TablePartitionTask();
				tpt.setSeq(partitionNum);
				tpt.setPartitionName(partitionName);
				tpt.setTaskId(this.task.getId());
				tpt.setTableId(table.getTableId());
				tpt.setTableName(table.getTableName());
				tpt.setTableOwner(table.getTableOwner());
			    tpt.setPartitionId(UUIDUtil.getUUID());
				tpt.setCreationDate(new Date());
				// 是否重建目标表
				String subcategory = table.getSubcategory();
				if(null != subcategory&&"Y".equals(subcategory)){//hive库到文件中subcategory为null
					tpt.setType(subcategory);
				}
				tpt.setStatus("Y");  
				tablePartitionList.add(tpt); 
				partitionNum++;
				if(firstPartitionName==null) {
					firstPartitionName=partitionName;
				}
			}
			if(tablePartitionList.size()>0) {
				tptm.insertTablePartitionTaskByList(tablePartitionList);
			}else {
				logger.error(">>>>>>>>目录："+sourceDef.getFilePath()+File.separator+table.getTableOwner()+table.getTableName()+" 分区数为0 ！");
			}
			// 获取表下分区选中的数量
			int count = tptm.getTablePartitionTaskCustomCount(table
					.getTaskId(), table.getTableOwner(), table
					.getTableName(), "Y");
			String attribute5 = "N";
			if (count > 0) {
				attribute5 = "Y";
				ttm.updateTableTaskPartitionInfo(table.getTaskId(),
						table.getTableName(), attribute5);
			} else {
				ttm.updateTableTaskPartitionInfo(table.getTaskId(),
						table.getTableName(), attribute5);
			}
		}	
		TaskManager.updateTaskEndDate(this.task.getId(), new Date());
		logger.info(this.fileTableOwner + "预处理线程" + this.threadCount + "结束!");
	}
}