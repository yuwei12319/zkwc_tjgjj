package com.mongodb.pretreatment;

import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.apache.log4j.Logger;

import com.core.utils.ContantsUtils;
import com.core.utils.DbHelper;
import com.core.utils.Helper;
import com.mongodb.client.MongoClient;
import com.mongodb.utils.MongoDBUtils;
import com.zhhr.dao.ScanResultsMapper;
import com.zhhr.dao.TableColumnsTaskMapper;
import com.zhhr.dao.TableTaskMapper;
import com.zhhr.dao.TemplateRelationMapper;
import com.zhhr.entity.ScanResults;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.TableColumnsTask;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.entity.Users;
import com.zhhr.util.SpringUtil;
import com.zhhr.util.TaskStatusContants;
import com.zhhr.util.UUIDUtil;

public class MongoDBPretreatThread implements Runnable {

	Logger logger = Logger.getLogger(MongoDBPretreatThread.class);

	Task task = null;
	SourceTargetDef sourceDef = null;
	SourceTargetDef targetDef = null;
	TableTask table;
	Users users = null;
	Map<String, String> registerThreadStatusMap = null;
	Helper helper = new Helper();
	String sourceDataBaseType = null; // 源链接类型
	String targetDataBaseType = null; // 目标链接类型
	private int threadCount;
	private boolean flag = false;

	public MongoDBPretreatThread(int threadCount, Task task, SourceTargetDef sourceDef, SourceTargetDef targetDef,
			TableTask table, Users users,Map<String,String> registerThreadStatusMap, boolean flag) {
		this.task = task;
		this.sourceDef = sourceDef;
		this.targetDef = targetDef;
		this.table = table;
		this.users = users;
		this.threadCount = threadCount;
		this.sourceDataBaseType = sourceDef.getDataBase();
		this.registerThreadStatusMap = registerThreadStatusMap;
		this.flag = flag;
	}

	/**
	 * 从扫描结果得到表业务（脱敏还是迁移）
	 * 
	 * @return
	 */
	public String getBussineTypeTable(ScanResultsMapper srm, String scanTaskId, String tableOwner, String tableName) {
		String bussineType = "MOVE";
		List<ScanResults> list = srm.getScanResultsByTableName(scanTaskId, tableOwner, tableName);
		if (list.size() > 0) {
			bussineType = "MASKING";
		}
		return bussineType;
	}

	/**
	 * 从扫描结果得到列业务（得到扫描elementid）
	 * 
	 * @return
	 */

	private Map<String,String> getScanResults(ScanResultsMapper srm, String scanTaskId, String tableOwner, String tableName) {
		List<ScanResults> list = srm.getScanResultsByTableName(scanTaskId, tableOwner, tableName);
		Map<String,String> map=new HashMap<String,String>();
		if(list!=null) {
			for(ScanResults scanResults:list) {
				map.put(scanResults.getColumnName(),scanResults.getElementId());
			}	
		}
		
		return map;
	}
	public List<ScanResults> getLikeScanResultsByXmlColumnName(ScanResultsMapper srm, String scanTaskId,
			String tableOwner, String tableName, String columnName) {
		List<ScanResults> list = srm.getLikeScanResultsByXmlColumnName(scanTaskId, tableOwner, tableName, columnName);
		return list;
	}

	@Override
	public void run() {

		logger.info(this.table.getTableOwner() + "预处理线程" + this.threadCount + "开始!");

		TableTaskMapper ttm = (TableTaskMapper) SpringUtil.getBean("tableTaskMapper");
		TableColumnsTaskMapper tctm = (TableColumnsTaskMapper) SpringUtil.getBean("tableColumnsTaskMapper");
		ScanResultsMapper srm = (ScanResultsMapper) SpringUtil.getBean("scanResultsMapper");
		TemplateRelationMapper trm = (TemplateRelationMapper) SpringUtil.getBean("templateRelationMapper");
		MongoClient mongoClient = MongoDBUtils.getMongoClient(sourceDef.getSourceTargetId());
		try {
			int taskNo = 1;
			String tableOwner = this.table.getTableOwner();
			Date date = new Date();
			String sourceTable = this.table.getTableName();

			// 添加表任务
			if (!flag) {
				table.setTableNo(String.valueOf(taskNo++));
			}
			table.setSourceId(this.sourceDef.getSourceTargetId());
			if (!ContantsUtils.MASKING_TYPE_LOCALDB.equalsIgnoreCase(task.getTaskType())) {// 不是本地脱敏
				table.setTargetId(this.targetDef.getSourceTargetId());
			}
			table.setTableName(sourceTable);
			table.setTableOwner(this.table.getTableOwner());

			if (!ContantsUtils.MASKING_TYPE_LOCALDB.equalsIgnoreCase(task.getTaskType())) {// 不是本地脱敏
				table.setTargetTableOwner(this.table.getTargetTableOwner());
			}
			
			table.setMaskWay("1");
			table.setPartitionTable("N");
			table.setTargetTableName(sourceTable);// 目标表和源表名称一样
			table.setSeqLevel(5);// 默认优先级
			table.setStatus(2);// 2=预处理完成;
			table.setThreadCount(this.task.getThreadCount());// 线程数取任务的线程数
			table.setCreatedBy(users.getUserId());
			table.setCreationDate(date);
			table.setSplitNumber(DbHelper.getDefaultPagingNumRW(sourceDataBaseType));// 分页数
			table.setSubmitNumber(DbHelper.getDefaultSubmitNumRW(sourceDataBaseType));// 提交数
			table.setRebuildTarget(task.getRebuildTarget());// 重建目标表
			table.setDropTmp(task.getDropTmp());// 是否删除临时表
			table.setIsSysCount(task.getIsSysCount());// 数据量是否来自系统表
			table.setSkipDirtyData(task.getSkipDirtyData());
			table.setBussineType(getBussineTypeTable(srm, this.task.getScanTaskId(), tableOwner, sourceTable));
			table.setSubcategory(task.getTruncatetgtdata() == 1 ? "Y" : "N");

			if (ContantsUtils.MASKING_TYPE_LOCALDB.equalsIgnoreCase(task.getTaskType())) {
				// 本地脱敏(不论是之执行脱敏还是脱敏加迁移,迁移都是禁用)
				table.setDisableStatus("MOVE".equalsIgnoreCase(table.getBussineType()) ? 1 : 0);
			} else {
				if (1 == this.task.getExecuteType()) { // (执行类型：1只执行脱敏；2脱敏加迁移)
					// 只执行脱敏时，迁移表设置为禁用
					table.setDisableStatus("MOVE".equalsIgnoreCase(table.getBussineType()) ? 1 : 0);
				} else {
					table.setDisableStatus(0); // 禁用状态：0启用1禁用
				}
			}

			LinkedHashMap<String, String> colMap = MongoDBUtils.getMongoColFileds(mongoClient, this.table.getTableOwner(),
					this.table.getTableName());
			Map<String,String> scanResultMap = getScanResults(srm, this.task.getScanTaskId(), tableOwner, sourceTable);
			
			try {
				int dataLength = 0;
				int columnId_new = 0;
				int columnId = 0;
				for (Map.Entry<String, String> entry : colMap.entrySet()) {
					++columnId_new;
					columnId = columnId_new;
					String columnName = entry.getKey();
					// 添加列任务
					TableColumnsTask column = new TableColumnsTask();
					column.setColumnId(UUIDUtil.getUUID());
					column.setSeq(columnId);// 数据库列序号
					column.setTableId(table.getTableId());
					column.setColumnName(columnName);
					column.setDataType(entry.getValue());
					column.setPkFlag("_id".equals(columnName) ? "Y" : "N");// 是否为主键
					column.setDataLength(dataLength);
					// column.setNullable(nullable);
					column.setCreatedBy(users.getUserId());
					column.setCreationDate(date);
					column.setSynTag("N");
					column.setDisableStatus(0);
			
					if (scanResultMap.containsKey(columnName)) {
						column.setElementId(scanResultMap.get(columnName));
						column.setBussineType("MASKING");
						Map<String, String> map = trm.getSecurityRuleIdByElementId(this.task.getTemplateId(),
								scanResultMap.get(columnName));
						column.setSecurityRuleId(map.get("securityRuleId"));// 算法id
					}
					tctm.insertSelective(column);
				}

			} catch (Exception e) {
				e.printStackTrace();
			} finally {

			}
			// table.setCreateTableSql(creatSql);
			if (flag) {
				ttm.updateByPrimaryKeySelective(table);
			} else {
				ttm.insertSelective(table);
			}

			if (table.getStatus() == TaskStatusContants.TABLE_TASK_STATUS_FAILURE) {
				registerThreadStatusMap.put(tableOwner + "." + sourceTable, "failed");
			} else {
				registerThreadStatusMap.put(tableOwner + "." + sourceTable, "successed");
			}

			logger.info(this.table.getTableOwner() + "预处理线程[" + this.threadCount + "]-处理表名[" + sourceTable + "]预处理完成!");
		} catch (Exception e) {
			if (null != registerThreadStatusMap && registerThreadStatusMap.size() > 0) {
				String tableOwnerAndName = "";
				for (java.util.Iterator<String> it = registerThreadStatusMap.keySet().iterator(); it.hasNext();) {
					tableOwnerAndName = it.next();
				}
				if (!"".equals(tableOwnerAndName)) {
					logger.error(tableOwnerAndName + "表预处理失败!!");
				}
			}
			e.printStackTrace();
		} finally {
			mongoClient.close();

		}
		logger.info(this.table.getTableOwner() + "预处理线程" + this.threadCount + "结束!");
	}
}