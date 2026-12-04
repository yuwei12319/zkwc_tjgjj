package com.hive.filetodb.pretreatment;

import java.io.File;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.apache.commons.lang.StringEscapeUtils;
import org.apache.commons.lang.StringUtils;
import org.apache.hive.jdbc.HiveQueryResultSet;
import org.apache.log4j.Logger;

import com.core.mask.TaskManager;
import com.core.tablePartition.TablePartitionUtil;
import com.core.utils.ContantsUtils;
import com.core.utils.DbHelper;
import com.core.utils.FileUtils;
import com.core.utils.Helper;
import com.hive.bean.HiveTbBean;
import com.hive.utils.HiveBroker;
import com.hive.utils.HiveHelper;
import com.zhhr.dao.ScanResultsMapper;
import com.zhhr.dao.ScanTaskMapper;
import com.zhhr.dao.ScanTaskTablesMapper;
import com.zhhr.dao.TableColumnsTaskMapper;
import com.zhhr.dao.TablePartitionTaskMapper;
import com.zhhr.dao.TableTaskMapper;
import com.zhhr.dao.TemplateRelationMapper;
import com.zhhr.entity.ScanResults;
import com.zhhr.entity.ScanTask;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.TableColumnsTask;
import com.zhhr.entity.TablePartitionTask;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.entity.Users;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.SpringUtil;
import com.zhhr.util.UUIDUtil;

public class HdpFileToHivePreThread implements Runnable {

	Logger logger = Logger.getLogger(HdpFileToHivePreThread.class);

	Task task = null;
	String sourceOwner = null;
	String targetOwner = null;
	
	SourceTargetDef sourceDef = null;
	SourceTargetDef targetDef = null;
	Users users = null;
	Map<String, String> registerThreadStatusMap = null;

	private int threadCount;
	
	String fileTableOwner = null;
	String fileTableName = null;
	Map<String,Integer> partitionMap = null;
	
	
	
	public HdpFileToHivePreThread(int threadCount, Task task, String sourceOwner,
			String targetOwner, SourceTargetDef sourceDef,
			SourceTargetDef targetDef, Users users,
			Map<String, String> registerThreadStatusMap,String fileTableOwner,String fileTableName,Map<String,Integer> partitionMap) {
		this.task = task;
		this.sourceOwner = sourceOwner;
		this.targetOwner = targetOwner;
		this.sourceDef = sourceDef;
		this.targetDef = targetDef;
		this.users = users;
		this.threadCount = threadCount;
		this.registerThreadStatusMap = registerThreadStatusMap;
		this.fileTableOwner = fileTableOwner;
		this.fileTableName = fileTableName;
		this.partitionMap = partitionMap;
	}


	/**
	 * 从扫描结果得到表业务（脱敏还是迁移）
	 * 
	 * @return
	 */
	public String getBussineTypeTable(ScanResultsMapper srm, String scanTaskId,
			String tableOwner, String tableName) {
		String bussineType = "MOVE";
		List<ScanResults> list = srm.getScanResultsByTableName(scanTaskId,
				tableOwner, tableName);
		if (list.size() > 0) {
			bussineType = "MASKING";
		}
		return bussineType;
	}

	

	@Override
	public void run() {
		logger.info(this.sourceOwner + "预处理线程" + this.threadCount + "开始!");
		TaskManager.updateTaskStartDate(this.task.getId(), new Date());
		ScanResultsMapper srm = (ScanResultsMapper) SpringUtil.getBean("scanResultsMapper");
		TableTaskMapper ttm = (TableTaskMapper) SpringUtil.getBean("tableTaskMapper");
		TableColumnsTaskMapper tctm = (TableColumnsTaskMapper) SpringUtil.getBean("tableColumnsTaskMapper");
		
		// 在二元库tablePartition中存入表的分区信息
		TablePartitionTaskMapper tptm = (TablePartitionTaskMapper) SpringUtil.getBean("tablePartitionTaskMapper");
		
		
		String source_fileCharset = this.sourceDef.getFileCharset();// 字符集
		String source_fileHeader = this.sourceDef.getFileHeader();// 文件头
		String source_filesPath = this.sourceDef.getFilePath();// 文件路径
		String source_fileSeparator = this.sourceDef.getFileSeparator();// 文件分割符
		String source_fileSuffix = this.sourceDef.getFileSuffix();// 文件后缀
		Helper helper = new Helper();
		String cols = "";// 列信息
		String[] colss = null;// 列信息
		String filePath = null;
		String firstPartitionName = null;
		Date date = new Date();
		Map map = null;
		try {
			map = helper.getScanResults(this.task.getScanTaskId(), "FILE");
		} catch (SQLException e1) {
			// TODO Auto-generated catch block
			e1.printStackTrace();
		}

		logger.debug(">>>map==:" + map);
		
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
		table.setBussineType(getBussineTypeTable(srm, this.task.getScanTaskId(), fileTableOwner, fileTableName));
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
			
		// 有列名 按文件中的列信息获取
			try {
				if("Y".equals(source_fileHeader)) {
					filePath = source_filesPath+table.getTableOwner()+File.separator+table.getTableName()+File.separator;
				}else {
					filePath =  source_filesPath+table.getTableOwner()+File.separator+table.getTableName()+File.separator+firstPartitionName+File.separator;
				}
				
				cols = FileUtils.getfileColsByPath(filePath, source_fileHeader,
						null, source_fileCharset, source_fileSeparator);
				logger.info(">>cols>>::" + cols);

				colss = cols.split(source_fileSeparator);

				String elementId = "";
				String scanRus = "";

				for (int j = 0; j < colss.length; j++) {

					scanRus = table.getTableName() + "^" + colss[j];

					logger.debug(">>scanRus==:" + scanRus);

					elementId = (String) map.get(scanRus);

					TableColumnsTask column = new TableColumnsTask();
					column.setColumnId(UUIDUtil.getUUID());
					column.setSeq(j);
					column.setTableId(table.getTableId());
					column.setColumnName(colss[j]);
					column.setDataType("");
					column.setPkFlag("");// 是否为主键
					column.setDataLength(0);
					column.setNullable("");
					column.setElementId(elementId == null ? "-1" : elementId);
					column.setCreatedBy(users.getUserId());
					column.setCreationDate(new Date());
					column.setSynTag("N");
					column.setDisableStatus(0);
					column.setBussineType(elementId == null ? "MOVE"
							: "MASKING");
					tctm.insertSelective(column);
				}
			} catch (Exception e) {
				logger.error("retCode=9982;retMessage=获取列信息异常:" + e.getMessage());
				//return;
				if (null != registerThreadStatusMap
						&& registerThreadStatusMap.size() > 0) {
					String tableOwnerAndName = "";
					for (java.util.Iterator<String> it = registerThreadStatusMap
							.keySet().iterator(); it.hasNext();) {
						tableOwnerAndName = it.next();
					}
					if (!"".equals(tableOwnerAndName)) {
						logger.info(tableOwnerAndName + "表预处理失败!!");
					}

				}
			}
		
		TaskManager.updateTaskEndDate(this.task.getId(), new Date());
		logger.info(this.sourceOwner + "预处理线程" + this.threadCount + "结束!");
	}
}