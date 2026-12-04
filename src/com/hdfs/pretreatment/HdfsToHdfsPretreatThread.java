package com.hdfs.pretreatment;

import java.util.Date;
import java.util.List;
import java.util.Map;

import org.apache.log4j.Logger;

import com.core.utils.FileUtils;
import com.core.utils.HDFSUtils;
import com.core.utils.StringUtils;
import com.zhhr.dao.TableColumnsTaskMapper;
import com.zhhr.dao.TableTaskMapper;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.TableColumnsTask;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.entity.Users;
import com.zhhr.util.UUIDUtil;

public class HdfsToHdfsPretreatThread implements Runnable {

	private static Logger logger = Logger.getLogger(HdfsToHdfsPretreatThread.class);

	private int num = 0;
	private Task task = null;
	private Users users = null;
	private String absolutepath = null;
	private String fileName = null;
	private long fileSize = 0L;
	private SourceTargetDef sourceDef = null;
	private SourceTargetDef targetDef = null;
	private Map<?, ?> scanResultsColsMap = null;
	private Map<?, ?> getTableScanResultsMap = null;
	private TableTaskMapper ttm = null;
	private TableColumnsTaskMapper tctm = null;

	public HdfsToHdfsPretreatThread(int num,Task task, Users users,String absolutepath, String fileName, long fileSize,SourceTargetDef sourceDef,
			SourceTargetDef targetDef,  Map<?, ?> scanResultsColsMap,Map<?, ?> getTableScanResultsMap,
			TableTaskMapper ttm, TableColumnsTaskMapper tctm
			) {
		this.num=num;
		this.task = task;
		this.users = users;
		this.absolutepath=absolutepath;
		this.fileName=fileName;
		this.fileSize=fileSize;
		this.sourceDef = sourceDef;
		this.targetDef = targetDef;
		this.scanResultsColsMap = scanResultsColsMap;
		this.getTableScanResultsMap = getTableScanResultsMap;
		this.ttm = ttm;
		this.tctm = tctm;
		
	}

	@Override
	public void run() {
		logger.info(String.format("[%s]开始预处理",absolutepath));

		String souceDBUser = sourceDef.getDatabaseUser();

		String sourceFileCharacter = sourceDef.getFileCharset();

		String sourceFilePath = StringUtils.getNewFilePath(sourceDef.getFilePath());
		// 目标文件目录
		String targetFilePath = StringUtils.getNewFilePath(targetDef.getFilePath());

		String souceFileSeparator = FileUtils.getFileSeparator(sourceDef.getFileSeparator());

		// FILE_HEADER Y:有头文件，N无头文件有列名，T无头文件无列名
		String fileHeader = sourceDef.getFileHeader();

		long sourceCount = HDFSUtils.getHDFSFileLine(souceDBUser, absolutepath, sourceFileCharacter,sourceDef.getUrl());

		Date date = new Date();

		String scanRus = sourceFilePath + "^" + absolutepath;

		String elementId = (String) getTableScanResultsMap.get(scanRus);
		TableTask table = new TableTask();
		table.setTableId(UUIDUtil.getUUID());
		table.setTableNo(String.valueOf(num));
		table.setTaskId(this.task.getId());
		table.setSourceId(this.sourceDef.getSourceTargetId());
		table.setTableName(fileName);
		table.setTableOwner(sourceFilePath);
		table.setTargetTableOwner(targetFilePath);
		table.setTargetTableName(fileName);// 目标表和源表名称一样
		table.setSourceId(this.task.getSourceId());
		table.setTargetId(this.task.getTargetId());
		table.setSubmitNumber(10000L);
		table.setSkipDirtyData(this.task.getSkipDirtyData());

		table.setBussineType(elementId == null ? "MOVE" : "MASKING");
		// 0启用1禁用
		table.setDisableStatus(elementId == null ? 1 : 0);

		table.setSourceCount(sourceCount);
		table.setSeqLevel(5);
		table.setStatus(2);// 0初始化
		table.setCreatedBy(users.getUserId());
		table.setCreationDate(date);
		// table.setThreadCount(this.task.getThreadCount());
		table.setThreadCount(1);
		table.setStoreSize(fileSize);
		ttm.insertSelective(table);

		// 有列名 按文件中的列信息获取 暂未实现 20181124
		try {

			List<String> fieldList = HDFSUtils.getHDFSFieldNames(souceDBUser, absolutepath, sourceFileCharacter,
					souceFileSeparator, fileHeader,sourceDef.getUrl());

			if (null == fieldList || fieldList.size() == 0) {
				logger.error(String.format("[%s]列名为空", absolutepath));
				return;
			}

			int fieldNum = 0;
			for (String field : fieldList) {

				scanRus = absolutepath + "^" + field;

				elementId = (String) scanResultsColsMap.get(scanRus);

				TableColumnsTask column = new TableColumnsTask();
				column.setColumnId(UUIDUtil.getUUID());
				column.setSeq(++fieldNum);
				column.setTableId(table.getTableId());
				column.setColumnName(field);
				column.setDataType("");
				column.setPkFlag("");// 是否为主键
				column.setDataLength(0);
				column.setNullable("");
				column.setElementId(elementId);
				column.setCreatedBy(users.getUserId());
				column.setCreationDate(date);
				column.setSynTag("N");
				column.setDisableStatus(0);
				column.setBussineType(elementId == null ? "MOVE" : "MASKING");
				tctm.insertSelective(column);
			}
			logger.info(String.format("[%s]预处理完成", absolutepath));
		} catch (Exception e) {
			logger.error("retCode=9982;retMessage=获取列信息异常:" + e.getMessage());
			e.printStackTrace();
			return;
		}

	}

}
