package com.file.importtodb.mongodb;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStreamReader;
import java.io.LineNumberReader;
import java.sql.Connection;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;

import org.apache.log4j.Logger;
import org.bson.Document;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.parser.Feature;
import com.core.mask.TableTaskManager;
import com.core.utils.ConnectionBroker;
import com.file.importtodb.FileImportToDbThread;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.utils.MongoDBUtils;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.TaskStatusContants;
import com.zhhr.vo.FileImportBean;

/**
 *
 * @author zxs 文件到库线程
 *
 */

public class FileImportToMongoDBThread extends FileImportToDbThread implements Runnable {

	Logger logger = Logger.getLogger(FileImportToMongoDBThread.class);

	private String fileSeparator;// 分隔符
	private String fileHeader;// 有无头文件
	private String strFileCharacter;// 字符集
	private String tableName;// 表名
	private SourceTargetDef targetDef;// 目标实体
	private File tableFile;// 文件
	private FileImportBean fileImportBean;
	private String fileSuffix;// 文件后缀
	private Task task;
	private TableTask table;

	public FileImportToMongoDBThread(String fileSeparator, String strFileCharacter, String tableName,
			SourceTargetDef targetDef, String fileHeader, FileImportBean fileImportBean, File tableFile,
			String fileSuffix) {
		if (fileSeparator.contains(" | ")) {
			this.fileSeparator = fileSeparator;
		} else if (fileSeparator.contains("|")) {
			this.fileSeparator = "|";
		} else {
			this.fileSeparator = fileSeparator;
		}
		this.fileHeader = fileHeader;
		this.strFileCharacter = strFileCharacter;
		this.tableName = tableName;
		this.targetDef = targetDef;
		this.tableFile = tableFile;
		this.fileImportBean = fileImportBean;
		this.fileSuffix = fileSuffix;
		table.setTargetTableName(tableName);

	}

	public FileImportToMongoDBThread(String fileSeparator, String strFileCharacter, String tableName,
			SourceTargetDef targetDef, String fileHeader, Task task, File tableFile, String fileSuffix,
			TableTask table) {
		if (fileSeparator.contains(" | ")) {
			this.fileSeparator = fileSeparator;
		} else if (fileSeparator.contains("|")) {
			this.fileSeparator = "|";
		} else {
			this.fileSeparator = fileSeparator;
		}
		this.fileHeader = fileHeader;
		this.strFileCharacter = strFileCharacter;
		this.tableName = tableName;
		this.targetDef = targetDef;
		this.tableFile = tableFile;
		this.task = task;
		this.fileSuffix = fileSuffix;
		this.table = table;
		table.setTargetTableName(tableName);
	}

	public Connection getDbConnection(String sourceTargetId) {
		Connection conn = null;
		ConnectionBroker connB = new ConnectionBroker();
		try {
			conn = connB.makeMysqlConnection(sourceTargetId);
		} catch (Exception e) {
			e.printStackTrace();
		}
		return conn;
	}

	@SuppressWarnings("resource")
	@Override
	public void run() {
		// 1.获取连接,定义变量,提取本次执行的前提条件
		// Connection targetConn = getDbConnection(targetDef.getSourceTargetId());
		MongoClient targetClient = MongoDBUtils.getMongoClient(targetDef.getSourceTargetId());
		InputStreamReader is = null;
		FileInputStream fi = null;
		LineNumberReader bufReader = null;
		table.setStartDate(null);
		Integer submitNum = Integer.valueOf(ParamUtil.getParamValue("MONGODB_DEFAULT_SUBMIT_NUM")); // 批量提交数
		long num = 0;// 用于判断的数量
		long totalCount = 0;// 记录总数量
		try {
			fi = new FileInputStream(tableFile);
			is = new InputStreamReader(fi, strFileCharacter);
			bufReader = new LineNumberReader(is);
			String tempString = null;
			MongoDatabase database = targetClient.getDatabase(this.table.getTargetTableOwner());
			MongoCollection<Document> targetCol = database.getCollection(this.table.getTargetTableName());
			List<Document> documents = new ArrayList<Document>(submitNum);
			Map<String, Object> map = null;
			while ((tempString = bufReader.readLine()) != null) {
				map = JSON.parseObject(tempString, Feature.OrderedField);
				Document doc = new Document();
				doc.putAll(map);
				documents.add(doc);
				if (++num >= submitNum) {
					logger.info(this.table.getTableOwner() + "." + this.table.getTableName() + "线程"
							+ this.table.getSubmitNumber() + "提交" + submitNum + "成功!");
					targetCol.insertMany(documents);
					documents.clear();
					num = 0;
				}
				totalCount++;
			}
			// 将剩余数量提交
			if (documents.size() > 0) {
				targetCol.insertMany(documents);
				logger.info(this.table.getTableName() + "线程" + Thread.currentThread().getId() + "提交"
						+ (documents.size()) + "成功!");
			}
			table.setEndDate(new Date());
			table.setStatus(TaskStatusContants.TABLE_TASK_STATUS_SUCCEED);
			TableTaskManager.updateTableTaskByTableTask(table);
		} catch (Exception e) {
			table.setEndDate(new Date());
			table.setStatus(TaskStatusContants.TABLE_TASK_STATUS_FAILURE);
			table.setRetmessage(tableName + "线程异常:" + e.getMessage());
			TableTaskManager.updateTableTaskByTableTask(table);
			logger.error(tableName + "线程异常:" + e.getMessage());
			e.printStackTrace();
			return;
		} finally {
			TableTaskManager.updateTableTargetCount(table.getTableId(), totalCount);
			if (null != targetClient) {
				targetClient.close();
			}
		}
	}
}
