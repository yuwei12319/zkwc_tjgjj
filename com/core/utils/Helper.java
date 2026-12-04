package com.core.utils; 

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.RandomAccessFile;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.apache.log4j.Logger;

import Edms.StringEncrypter;
import beans.JavaClassReaderInterface;
import beans.PathFounder;

import com.as400.utils.As400Helper;
import com.core.scan.MaskingInfo;
import com.core.scan.MaskingText;
import com.db2.utils.Db2Helper;
import com.db2dpf.utils.Db2DpfHelper;
import com.dm.utils.DMHelper;
import com.gbase.utils.GbaseUtils;
import com.hbase.utils.HbaseConnection;
import com.hbase.utils.HbaseUtils;
import com.hive.utils.HiveHelper;
import com.hive_xh.utils.HiveXhHelper;
import com.informix.utils.InformixUtils;
import com.mongodb.client.MongoClient;
import com.mongodb.utils.MongoDBUtils;
import com.mongodb.utils.MongoDbConnection;
import com.mysql.utils.MysqlUtils;
import com.oracle.utils.OracleHelper;
import com.oracledump.bean.OracleFieldType;
import com.oracledump.utils.OracleDumpUtils;
import com.sftpfile.entity.SftpFile;
import com.sftpfile.utils.SftpFileUtil;
import com.sqlserver.utils.SqlserverUtils;
import com.teradata.utils.TeradataUtils;
import com.zhhr.dao.BaseInfoMapper;
import com.zhhr.dao.DatabaseActivitiesMapper;
import com.zhhr.dao.ElementSearchDetailsMapper;
import com.zhhr.dao.HdFstableInfoMapper;
import com.zhhr.dao.MsTableColumnsTaskMapper;
import com.zhhr.dao.ParametersMapper;
import com.zhhr.dao.ScanOracleDumpTableMapper;
import com.zhhr.dao.ScanResultsMapper;
import com.zhhr.dao.ScanTemplateMapper;
import com.zhhr.dao.SecurityRulesMapper;
import com.zhhr.dao.SecurityRulesParameterMapper;
import com.zhhr.dao.SourceTargetDefMapper;
import com.zhhr.dao.TableColumnsTaskMapper;
import com.zhhr.dao.TablePagingMapper;
import com.zhhr.dao.TableTaskErrorInfMapper;
import com.zhhr.dao.TableTaskMapper;
import com.zhhr.dao.TaskMapper;
import com.zhhr.entity.DatabaseActivities;
import com.zhhr.entity.DatabaseActivitiesKey;
import com.zhhr.entity.ElementSearchDetails;
import com.zhhr.entity.HdFstableInfo;
import com.zhhr.entity.MsTableTask;
import com.zhhr.entity.Parameters;
import com.zhhr.entity.ScanOracleDumpTable;
import com.zhhr.entity.SecurityRules;
import com.zhhr.entity.SecurityRulesParameter;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.TablePaging;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.TableTaskErrorInf;
import com.zhhr.entity.Task;
import com.zhhr.util.ExcelUtil;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.RuleUtil;
import com.zhhr.util.SpringUtil;
import com.zhhr.util.UUIDUtil;
import com.zhhr.vo.MaskCol;
import com.zhhr.vo.RetMessage;
import com.zhhr.vo.ScanResultsVo;
import com.zhhr.vo.SecurityRulesInf;

/**
 * 帮助类
 * @author yuwei
 *
 *Dec 31, 2016 10:24:33 AM
 */
public class Helper {
	 private static Logger logger = Logger.getLogger(Helper.class);  
	 
	 static Logger  noMaskingLog = Logger.getLogger("noMaskingLog");
	 
	 private RuleUtil ruleFactory = new RuleUtil();
	
	 /**
	 * 本地脱敏查看复制数据是否全部成功,执行脱敏的状态TERADATA,并插入脱敏分页SQL
	 * 
	 * @param tableTask
	 * @param userId
	 * @param columns
	 * @param sourceConn
	 * @return
	 * @throws Exception
	 */
	public boolean getTeradataStatus(TableTask tableTask, String userId,
			String columns, Connection sourceConn, String tablePageId,
			long sourceCount) throws Exception {
		synchronized (this) {
			// 查看执行中和失败的数量
			TablePagingMapper tablePagingMapper = (TablePagingMapper) SpringUtil
					.getBean("tablePagingMapper");// 表任务分页表mapper
			// 改变分页表中执行状态
			TablePaging tablePaging = new TablePaging();
			tablePaging.setId(tablePageId);
			tablePaging.setStatus(2);// 成功
			tablePaging.setLastUpdateDate(new Date());
			tablePaging.setLastUpdatedBy(userId);
			tablePagingMapper.updateByPrimaryKeySelective(tablePaging);
			// 复制线程的个数
			int num = tablePagingMapper.getCountByTableIdAndStatus(tableTask
					.getTableId());
			if (num == 0) {// 复制完成
				// 获取运行中的脱敏状态
				int count = tablePagingMapper.getRuningCountByTableId(tableTask
						.getTableId());
				List<String> split_sql_list = new ArrayList<String>();

				// 获取临时表名
				String tableTmp = StringUtils.getTmpTableName(
						tableTask.getTableName(), 30);
				if (count == 0) {// 执行中的
					if (ContantsUtils.MASK_WAY_PAGING
							.equalsIgnoreCase(tableTask.getMaskWay())) {// 分页
						// 更新脱敏任务状态为执行中
						// tablePagingMapper.updateStatusbyTableId(tableTask.getTableId(),1);//1.执行中
						// 插入本地脱敏的分页语句
						split_sql_list = TeradataUtils.getPagingTableSQL(
								tableTask.getIsSysCount(),
								tableTask.getTableOwner(), tableTmp, columns,
								tableTask.getSplitNumber(), sourceConn,
								sourceCount);
						for (int j = 0; j < split_sql_list.size(); j++) {
							TablePaging mask_tablePaging = new TablePaging();
							mask_tablePaging.setId(UUIDUtil.getUUID());
							mask_tablePaging.setSeq(j + 1);
							mask_tablePaging.setTableId(tableTask.getTableId());
							mask_tablePaging.setTaskId(tableTask.getTaskId());
							mask_tablePaging.setPagingType(2);// 2=脱敏sql
							mask_tablePaging.setQuerysql(split_sql_list.get(j));
							mask_tablePaging.setCreatedBy(userId);
							mask_tablePaging.setStatus(1);// 默认设置状态：1执行中；2成功；3失败；
							mask_tablePaging.setCreationDate(new Date());
							mask_tablePaging.setLastUpdateDate(new Date());
							tablePagingMapper.insert(mask_tablePaging);
						}
					}
					return true;
				} else {
					return false;
				}
			} else {
				return false;
			}
		}
	}
	/**
	 * 本地脱敏查看复制数据是否全部成功,执行脱敏的状态MYSQL,并插入脱敏分页SQL
	 * 
	 * @param tableTask
	 * @param userId
	 * @param columns
	 * @param sourceConn
	 * @return
	 * @throws Exception
	 */
	public boolean getSQLSERVERStatus(TableTask tableTask, String userId,
			String columns, Connection sourceConn, String tablePageId,
			long sourceCount) throws Exception {
		synchronized (this) {
			// 查看执行中和失败的数量
			TablePagingMapper tablePagingMapper = (TablePagingMapper) SpringUtil
					.getBean("tablePagingMapper");// 表任务分页表mapper
			// 改变分页表中执行状态
			TablePaging tablePaging = new TablePaging();
			tablePaging.setId(tablePageId);
			tablePaging.setStatus(2);// 成功
			tablePaging.setLastUpdateDate(new Date());
			tablePaging.setLastUpdatedBy(userId);
			tablePagingMapper.updateByPrimaryKeySelective(tablePaging);
			// 复制线程的个数
			int num = tablePagingMapper.getCountByTableIdAndStatus(tableTask
					.getTableId());
			if (num == 0) {// 复制完成
				// 获取运行中的脱敏状态
				int count = tablePagingMapper.getRuningCountByTableId(tableTask
						.getTableId());
				List<String> split_sql_list = new ArrayList<String>();

				// 获取临时表名
				String tableTmp = StringUtils.getTmpTableName(
						tableTask.getTableName(), 400);
				if (count == 0) {// 执行中的
					if (ContantsUtils.MASK_WAY_PAGING
							.equalsIgnoreCase(tableTask.getMaskWay())) {// 分页
						// 更新脱敏任务状态为执行中
						// tablePagingMapper.updateStatusbyTableId(tableTask.getTableId(),1);//1.执行中
						// 插入本地脱敏的分页语句
						split_sql_list = SqlserverUtils.getPagingTableSQL(
								tableTask.getIsSysCount(),
								tableTask.getTableOwner(), tableTmp, columns,
								tableTask.getSplitNumber(), sourceConn,
								sourceCount,tableTask.getTableId());
						for (int j = 0; j < split_sql_list.size(); j++) {
							TablePaging mask_tablePaging = new TablePaging();
							mask_tablePaging.setId(UUIDUtil.getUUID());
							mask_tablePaging.setSeq(j + 1);
							mask_tablePaging.setTableId(tableTask.getTableId());
							mask_tablePaging.setTaskId(tableTask.getTaskId());
							mask_tablePaging.setPagingType(2);// 2=脱敏sql
							mask_tablePaging.setQuerysql(split_sql_list.get(j));
							mask_tablePaging.setCreatedBy(userId);
							mask_tablePaging.setStatus(1);// 默认设置状态：1执行中；2成功；3失败；
							mask_tablePaging.setCreationDate(new Date());
							mask_tablePaging.setLastUpdateDate(new Date());
							tablePagingMapper.insert(mask_tablePaging);
						}
					}
					return true;
				} else {
					return false;
				}
			} else {
				return false;
			}
		}
	}
	 
	/**
	 * 本地脱敏查看复制数据是否全部成功,执行脱敏的状态MYSQL,并插入脱敏分页SQL
	 * 
	 * @param tableTask
	 * @param userId
	 * @param columns
	 * @param sourceConn
	 * @return
	 * @throws Exception
	 */
	public boolean getINFORMIXStatus(TableTask tableTask, String userId,
			String columns, Connection sourceConn, String tablePageId,
			long sourceCount) throws Exception {
		synchronized (this) {
			// 查看执行中和失败的数量
			TablePagingMapper tablePagingMapper = (TablePagingMapper) SpringUtil.getBean("tablePagingMapper");// 表任务分页表mapper
			// 改变分页表中执行状态
			TablePaging tablePaging = new TablePaging();
			tablePaging.setId(tablePageId);
			tablePaging.setStatus(2);// 成功
			tablePaging.setLastUpdateDate(new Date());
			tablePaging.setLastUpdatedBy(userId);
			tablePagingMapper.updateByPrimaryKeySelective(tablePaging);
			// 复制线程的个数
			int num = tablePagingMapper.getCountByTableIdAndStatus(tableTask
					.getTableId());
			if (num == 0) {// 复制完成
				// 获取运行中的脱敏状态
				int count = tablePagingMapper.getRuningCountByTableId(tableTask.getTableId());
				List<String> split_sql_list = new ArrayList<String>();

				// 获取临时表名
				String tableTmp = StringUtils.getOtherDBTmpTableName("INFORMIX",tableTask.getTableOwner(),tableTask.getTableName(), 30);
				if (count == 0) {// 执行中的
					if (ContantsUtils.MASK_WAY_PAGING
							.equalsIgnoreCase(tableTask.getMaskWay())) {// 分页
						// 更新脱敏任务状态为执行中
						// tablePagingMapper.updateStatusbyTableId(tableTask.getTableId(),1);//1.执行中
						// 插入本地脱敏的分页语句
						split_sql_list = InformixUtils.getColNameByPagingSQL(logger,
								tableTask.getIsSysCount(),
								tableTask.getTableOwner(), tableTmp, columns,
								tableTask.getSplitNumber(), sourceConn,
								sourceCount);
						for (int j = 0; j < split_sql_list.size(); j++) {
							TablePaging mask_tablePaging = new TablePaging();
							mask_tablePaging.setId(UUIDUtil.getUUID());
							mask_tablePaging.setSeq(j + 1);
							mask_tablePaging.setTableId(tableTask.getTableId());
							mask_tablePaging.setTaskId(tableTask.getTaskId());
							mask_tablePaging.setPagingType(2);// 2=脱敏sql
							mask_tablePaging.setQuerysql(split_sql_list.get(j));
							mask_tablePaging.setCreatedBy(userId);
							mask_tablePaging.setStatus(1);// 默认设置状态：1执行中；2成功；3失败；
							mask_tablePaging.setCreationDate(new Date());
							mask_tablePaging.setLastUpdateDate(new Date());
							tablePagingMapper.insert(mask_tablePaging);
						}
					}
					return true;
				} else {
					return false;
				}
			} else {
				return false;
			}
		}
	}
	
	/**
	 * 本地脱敏查看复制数据是否全部成功,执行脱敏的状态MYSQL,并插入脱敏分页SQL
	 * 
	 * @param tableTask
	 * @param userId
	 * @param columns
	 * @param sourceConn
	 * @return
	 * @throws Exception
	 */
	public boolean getMYSQLStatus(TableTask tableTask, String userId,
			String columns, Connection sourceConn, String tablePageId,
			long sourceCount) throws Exception {
		synchronized (this) {
			// 查看执行中和失败的数量
			TablePagingMapper tablePagingMapper = (TablePagingMapper) SpringUtil
					.getBean("tablePagingMapper");// 表任务分页表mapper
			// 改变分页表中执行状态
			TablePaging tablePaging = new TablePaging();
			tablePaging.setId(tablePageId);
			tablePaging.setStatus(2);// 成功
			tablePaging.setLastUpdateDate(new Date());
			tablePaging.setLastUpdatedBy(userId);
			tablePagingMapper.updateByPrimaryKeySelective(tablePaging);
			// 复制线程的个数
			int num = tablePagingMapper.getCountByTableIdAndStatus(tableTask
					.getTableId());
			if (num == 0) {// 复制完成
				// 获取运行中的脱敏状态
				int count = tablePagingMapper.getRuningCountByTableId(tableTask
						.getTableId());
				List<String> split_sql_list = new ArrayList<String>();

				// 获取临时表名
				String tableTmp = StringUtils.getTmpTableName(
						tableTask.getTableName(), 64);
				if (count == 0) {// 执行中的
					if (ContantsUtils.MASK_WAY_PAGING
							.equalsIgnoreCase(tableTask.getMaskWay())) {// 分页
						// 更新脱敏任务状态为执行中
						// tablePagingMapper.updateStatusbyTableId(tableTask.getTableId(),1);//1.执行中
						// 插入本地脱敏的分页语句
						split_sql_list = MysqlUtils.getPagingTableSQL(
								tableTask.getTableId(),
								tableTask.getIsSysCount(),
								tableTask.getTableOwner(), tableTmp, columns,
								tableTask.getSplitNumber(), sourceConn,
								sourceCount);
						for (int j = 0; j < split_sql_list.size(); j++) {
							TablePaging mask_tablePaging = new TablePaging();
							mask_tablePaging.setId(UUIDUtil.getUUID());
							mask_tablePaging.setSeq(j + 1);
							mask_tablePaging.setTableId(tableTask.getTableId());
							mask_tablePaging.setTaskId(tableTask.getTaskId());
							mask_tablePaging.setPagingType(2);// 2=脱敏sql
							mask_tablePaging.setQuerysql(split_sql_list.get(j));
							mask_tablePaging.setCreatedBy(userId);
							mask_tablePaging.setStatus(1);// 默认设置状态：1执行中；2成功；3失败；
							mask_tablePaging.setCreationDate(new Date());
							mask_tablePaging.setLastUpdateDate(new Date());
							tablePagingMapper.insert(mask_tablePaging);
						}
					}
					return true;
				} else {
					return false;
				}
			} else {
				return false;
			}
		}
	}
	/**
	 * 本地脱敏查看复制数据是否全部成功,执行脱敏的状态GBASE,并插入脱敏分页SQL
	 * 
	 * @param tableTask
	 * @param userId
	 * @param columns
	 * @param sourceConn
	 * @return
	 * @throws Exception
	 */
	public boolean getGBASEStatus(TableTask tableTask, String userId,String columns, Connection sourceConn, String tablePageId,long sourceCount) throws Exception {
		synchronized (this) {
			// 查看执行中和失败的数量
			TablePagingMapper tablePagingMapper = (TablePagingMapper) SpringUtil.getBean("tablePagingMapper");// 表任务分页表mapper
			// 改变分页表中执行状态
			TablePaging tablePaging = new TablePaging();
			tablePaging.setId(tablePageId);
			tablePaging.setStatus(2);// 成功
			tablePaging.setLastUpdateDate(new Date());
			tablePaging.setLastUpdatedBy(userId);
			tablePagingMapper.updateByPrimaryKeySelective(tablePaging);
			// 复制线程的个数
			int num = tablePagingMapper.getCountByTableIdAndStatus(tableTask.getTableId());
			if (num == 0) {// 复制完成
				//获取运行中的脱敏状态
				int count = tablePagingMapper.getRuningCountByTableId(tableTask.getTableId());
				List<String> split_sql_list = new ArrayList<String>();

				// 获取临时表名
				String tableTmp = StringUtils.getTmpTableName(tableTask.getTableName(), 30);
				if (count == 0) {//执行中的
					if (ContantsUtils.MASK_WAY_PAGING
							.equalsIgnoreCase(tableTask.getMaskWay())) {// 分页
						// 更新脱敏任务状态为执行中
						// tablePagingMapper.updateStatusbyTableId(tableTask.getTableId(),1);//1.执行中
						// 插入本地脱敏的分页语句
						split_sql_list = GbaseUtils.getPagingTableSQL(
								tableTask.getIsSysCount(),
								tableTask.getTableOwner(), tableTmp, columns,
								tableTask.getSplitNumber(), sourceConn,
								sourceCount);
						for (int j = 0; j < split_sql_list.size(); j++) {
							TablePaging mask_tablePaging = new TablePaging();
							mask_tablePaging.setId(UUIDUtil.getUUID());
							mask_tablePaging.setSeq(j + 1);
							mask_tablePaging.setTableId(tableTask.getTableId());
							mask_tablePaging.setTaskId(tableTask.getTaskId());
							mask_tablePaging.setPagingType(2);// 2=脱敏sql
							mask_tablePaging.setQuerysql(split_sql_list.get(j));
							mask_tablePaging.setCreatedBy(userId);
							mask_tablePaging.setStatus(1);// 默认设置状态：1执行中；2成功；3失败；
							mask_tablePaging.setCreationDate(new Date());
							mask_tablePaging.setLastUpdateDate(new Date());
							tablePagingMapper.insert(mask_tablePaging);
						}
					} else {// 分块表或分区表,插入脱敏语句
							// 传入N是为了使其不查系统表,只去select count(1)方式查询数量
						if (ContantsUtils.MASK_WAY_PARTITION
								.equalsIgnoreCase(tableTask.getMaskWay())) {// 分区
							split_sql_list = OracleHelper
									.getPartitionsTableSQL(
											tableTask.getTableOwner(),
											tableTmp, columns,
											tableTask.getSplitNumber(),
											sourceConn,tableTask);
						} else {// 分块
							split_sql_list = OracleHelper.getBigTabSplitSQL(
									tableTask.getIsSysCount(),
									tableTask.getTableOwner(), tableTmp,
									columns, tableTask.getSplitNumber(),
									sourceConn, tableTask.getTableName(),
									sourceCount);
						}
						for (int j = 0; j < split_sql_list.size(); j++) {
							TablePaging mask_tablePaging = new TablePaging();
							mask_tablePaging.setId(UUIDUtil.getUUID());
							mask_tablePaging.setSeq(j + 1);
							mask_tablePaging.setTableId(tableTask.getTableId());
							mask_tablePaging.setTaskId(tableTask.getTaskId());
							mask_tablePaging.setPagingType(2);// 2=脱敏sql
							logger.info(split_sql_list.get(j));
							mask_tablePaging.setQuerysql(split_sql_list.get(j));
							mask_tablePaging.setCreatedBy(userId);
							mask_tablePaging.setStatus(1);// 默认设置状态：1执行中；2成功；3失败；
							mask_tablePaging.setCreationDate(new Date());
							mask_tablePaging.setLastUpdateDate(new Date());
							tablePagingMapper.insert(mask_tablePaging);
						}
					}
					return true;
				} else {
					return false;
				}
			} else {
				return false;
			}
		}
	}
	
	/**
	 * 本地脱敏查看复制数据是否全部成功,执行脱敏的状态oracle,并插入脱敏分页SQL
	 * 
	 * @param tableTask
	 * @param userId
	 * @param columns
	 * @param sourceConn
	 * @return
	 * @throws Exception
	 */
	public boolean getORACLEStatus(TableTask tableTask, String userId,String columns, Connection sourceConn, String tablePageId,long sourceCount) throws Exception {
		synchronized (this) {
			// 查看执行中和失败的数量
			TablePagingMapper tablePagingMapper = (TablePagingMapper) SpringUtil.getBean("tablePagingMapper");// 表任务分页表mapper
			// 改变分页表中执行状态
			TablePaging tablePaging = new TablePaging();
			tablePaging.setId(tablePageId);
			tablePaging.setStatus(2);// 成功
			tablePaging.setLastUpdateDate(new Date());
			tablePaging.setLastUpdatedBy(userId);
			tablePagingMapper.updateByPrimaryKeySelective(tablePaging);
			// 复制线程的个数
			int num = tablePagingMapper.getCountByTableIdAndStatus(tableTask.getTableId());
			if (num == 0) {// 复制完成
				//获取运行中的脱敏状态
				int count = tablePagingMapper.getRuningCountByTableId(tableTask.getTableId());
				List<String> split_sql_list = new ArrayList<String>();

				// 获取临时表名
				String tableTmp = StringUtils.getTmpTableName(tableTask.getTableName(), 30);
				if (count == 0) {//执行中的
					if (ContantsUtils.MASK_WAY_PAGING
							.equalsIgnoreCase(tableTask.getMaskWay())) {// 分页
						// 更新脱敏任务状态为执行中
						// tablePagingMapper.updateStatusbyTableId(tableTask.getTableId(),1);//1.执行中
						// 插入本地脱敏的分页语句
						split_sql_list = OracleHelper.getPagingTableSQL(tableTask,
								tableTask.getIsSysCount(),
								tableTask.getTableOwner(), tableTmp, columns,
								tableTask.getSplitNumber(), sourceConn,
								sourceCount);
						for (int j = 0; j < split_sql_list.size(); j++) {
							TablePaging mask_tablePaging = new TablePaging();
							mask_tablePaging.setId(UUIDUtil.getUUID());
							mask_tablePaging.setSeq(j + 1);
							mask_tablePaging.setTableId(tableTask.getTableId());
							mask_tablePaging.setTaskId(tableTask.getTaskId());
							mask_tablePaging.setPagingType(2);// 2=脱敏sql
							mask_tablePaging.setQuerysql(split_sql_list.get(j));
							mask_tablePaging.setCreatedBy(userId);
							mask_tablePaging.setStatus(1);// 默认设置状态：1执行中；2成功；3失败；
							mask_tablePaging.setCreationDate(new Date());
							mask_tablePaging.setLastUpdateDate(new Date());
							tablePagingMapper.insert(mask_tablePaging);
						}
					} else {// 分块表或分区表,插入脱敏语句
							// 传入N是为了使其不查系统表,只去select count(1)方式查询数量
						if (ContantsUtils.MASK_WAY_PARTITION
								.equalsIgnoreCase(tableTask.getMaskWay())) {// 分区
							split_sql_list = OracleHelper
									.getPartitionsTableSQL(
											tableTask.getTableOwner(),
											tableTmp, columns,
											tableTask.getSplitNumber(),
											sourceConn,tableTask);
						} else {// 分块
							split_sql_list = OracleHelper.getBigTabSplitSQL(
									tableTask.getIsSysCount(),
									tableTask.getTableOwner(), tableTmp,
									columns, tableTask.getSplitNumber(),
									sourceConn, tableTask.getTableName(),
									sourceCount);
						}
						for (int j = 0; j < split_sql_list.size(); j++) {
							TablePaging mask_tablePaging = new TablePaging();
							mask_tablePaging.setId(UUIDUtil.getUUID());
							mask_tablePaging.setSeq(j + 1);
							mask_tablePaging.setTableId(tableTask.getTableId());
							mask_tablePaging.setTaskId(tableTask.getTaskId());
							mask_tablePaging.setPagingType(2);// 2=脱敏sql
							logger.info(split_sql_list.get(j));
							mask_tablePaging.setQuerysql(split_sql_list.get(j));
							mask_tablePaging.setCreatedBy(userId);
							mask_tablePaging.setStatus(1);// 默认设置状态：1执行中；2成功；3失败；
							mask_tablePaging.setCreationDate(new Date());
							mask_tablePaging.setLastUpdateDate(new Date());
							tablePagingMapper.insert(mask_tablePaging);
						}
					}
					return true;
				} else {
					return false;
				}
			} else {
				return false;
			}
		}
	}

	/**
	 * 本地脱敏查看复制数据是否全部成功
	 * 
	 * @param tableTask
	 * @param userId
	 * @param sourceConn
	 * @param tablePageId
	 * @return
	 * @throws Exception
	 */
	public synchronized boolean getStatus(TableTask tableTask, String userId,
			Connection sourceConn, String tablePageId) throws Exception {
			// 查看执行中和失败的数量
			TablePagingMapper tablePagingMapper = (TablePagingMapper) SpringUtil
					.getBean("tablePagingMapper");// 表任务分页表mapper
			// 复制线程的个数
			int num = tablePagingMapper.getCountByTableIdAndStatus(tableTask.getTableId());
			
			logger.info("*0:"+num+"-"+tablePageId);
			if (num == 0) {// 复制完成
				logger.info("*1:"+tablePageId);
				// 查看是否有非成功的脱敏状态0无状态，1执行中，3失败
				int count = tablePagingMapper.getRuningCountByTableId(tableTask
						.getTableId());
				if (count == 0) {// 没有成功的
					logger.info("*2:"+count);
					return true;
				} else {
					return false;
				}
			} else {
				return false;
			}
	}
	
	/**
	 * 本地脱敏查看复制数据是否全部成功,执行脱敏的状态db2
	 * @param userId 
	 * @param pageSql 
	 */
	public boolean getDB2Status(TableTask tableTask, String userId,String columns, Connection sourceConn, String tablePageId,long sourceCount) throws Exception{
		synchronized (this) {
			// 查看执行中和失败的数量
			TablePagingMapper tablePagingMapper = (TablePagingMapper) SpringUtil.getBean("tablePagingMapper");// 表任务分页表mapper
			// 改变分页表中执行状态
			TablePaging tablePaging = new TablePaging();
			tablePaging.setId(tablePageId);
			tablePaging.setStatus(2);// 成功
			tablePaging.setLastUpdateDate(new Date());
			tablePaging.setLastUpdatedBy(userId);
			tablePagingMapper.updateByPrimaryKeySelective(tablePaging);
			int num = tablePagingMapper.getCountByTableIdAndStatus(tableTask.getTableId());
			if (num == 0) {
				List<String> split_sql_list = new ArrayList<String>();
				// 获取临时表名
				String tableTmp = StringUtils.getTmpTableNameOnly(tableTask.getTableOwner(),tableTask.getTableName(),100);
				// 查看是否有执行中的脱敏状态 2
				int count = tablePagingMapper.getRuningCountByTableId(tableTask.getTableId());
				if (count == 0) {// 没有执行中的
					if (ContantsUtils.MASK_WAY_PAGING.equalsIgnoreCase(tableTask.getMaskWay())) { //分页
						split_sql_list = Db2Helper.getMaskPagingTableSQL(tableTask.getTableName(),tableTask.getIsSysCount(),tableTask.getTableOwner(), tableTmp, columns, tableTask.getSplitNumber(), sourceConn,sourceCount);	
						//split_sql_list = Db2Helper.getPagingTableSQL(tableTask.getIsSysCount(),tableTask.getTableOwner(), tableTmp, columns, tableTask.getSplitNumber(), sourceConn,sourceCount);
					} else if (ContantsUtils.MASK_WAY_PARTITION.equalsIgnoreCase(tableTask.getMaskWay())) { //分区
						split_sql_list = Db2Helper.getPartitionsTablePagingSQL(tableTask.getIsSysCount(),tableTask.getTableOwner(), tableTmp, columns
								, tableTask.getSplitNumber(), sourceConn,tableTask);
					} else if (ContantsUtils.MASK_WAY_BLOCK.equalsIgnoreCase(tableTask.getMaskWay())) { //分块
						split_sql_list = Db2Helper.getBlockPagingSQL(tableTask.getIsSysCount(),tableTask.getTableOwner(), tableTmp,columns
								,tableTask.getSplitNumber(),sourceConn,sourceCount);
					}
					
					for (int j = 0; j < split_sql_list.size(); j++) {
						String sql = split_sql_list.get(j);
						logger.info("========================================="+split_sql_list.get(j));
						TablePaging mask_tablePaging = new TablePaging();
						mask_tablePaging.setId(UUIDUtil.getUUID());
						mask_tablePaging.setSeq(j + 1);
						mask_tablePaging.setTableId(tableTask.getTableId());
						mask_tablePaging.setTaskId(tableTask.getTaskId());
						mask_tablePaging.setPagingType(2);// 2=脱敏sql
						mask_tablePaging.setQuerysql(sql);
						mask_tablePaging.setCreatedBy(userId);
						mask_tablePaging.setStatus(1);// 默认设置状态：1执行中；2成功；3失败；
						mask_tablePaging.setCreationDate(new Date());
						mask_tablePaging.setLastUpdateDate(new Date());
						tablePagingMapper.insert(mask_tablePaging);
					}
					return true;
				} else {
					return false;
				}
			} else {
				return false;
			}
		}
	 }
	
	
	
	/**
	 * 本地脱敏查看复制数据是否全部成功,执行脱敏的状态db2
	 * @param userId 
	 * @param pageSql 
	 */
	public boolean getAS400Status(TableTask tableTask, String userId,String columns, Connection sourceConn, String tablePageId,long sourceCount) throws Exception{
		synchronized (this) {
			// 查看执行中和失败的数量
			TablePagingMapper tablePagingMapper = (TablePagingMapper) SpringUtil.getBean("tablePagingMapper");// 表任务分页表mapper
			// 改变分页表中执行状态
			TablePaging tablePaging = new TablePaging();
			tablePaging.setId(tablePageId);
			tablePaging.setStatus(2);// 成功
			tablePaging.setLastUpdateDate(new Date());
			tablePaging.setLastUpdatedBy(userId);
			tablePagingMapper.updateByPrimaryKeySelective(tablePaging);
			int num = tablePagingMapper.getCountByTableIdAndStatus(tableTask.getTableId());
			if (num == 0) {
				List<String> split_sql_list = new ArrayList<String>();
				// 获取临时表名
				String tableTmp = StringUtils.getTmpTableNameOnly(tableTask.getTableOwner(),tableTask.getTableName(),100);
				// 查看是否有执行中的脱敏状态 2
				int count = tablePagingMapper.getRuningCountByTableId(tableTask.getTableId());
				if (count == 0) {// 没有执行中的
					if (ContantsUtils.MASK_WAY_PAGING.equalsIgnoreCase(tableTask.getMaskWay())) { //分页
						split_sql_list = As400Helper.getMaskPagingTableSQL(tableTask.getTableName(),tableTask.getIsSysCount(),tableTask.getTableOwner(), tableTmp, columns, tableTask.getSplitNumber(), sourceConn,sourceCount);	
						//split_sql_list = Db2Helper.getPagingTableSQL(tableTask.getIsSysCount(),tableTask.getTableOwner(), tableTmp, columns, tableTask.getSplitNumber(), sourceConn,sourceCount);
					} else if (ContantsUtils.MASK_WAY_PARTITION.equalsIgnoreCase(tableTask.getMaskWay())) { //分区
						split_sql_list = Db2Helper.getPartitionsTablePagingSQL(tableTask.getIsSysCount(),tableTask.getTableOwner(), tableTmp, columns
								, tableTask.getSplitNumber(), sourceConn,tableTask);
					} else if (ContantsUtils.MASK_WAY_BLOCK.equalsIgnoreCase(tableTask.getMaskWay())) { //分块
						split_sql_list = Db2Helper.getBlockPagingSQL(tableTask.getIsSysCount(),tableTask.getTableOwner(), tableTmp,columns
								,tableTask.getSplitNumber(),sourceConn,sourceCount);
					}else if (ContantsUtils.MASK_WAY_DB2UPDATE.equalsIgnoreCase(tableTask.getMaskWay())) { //更新
					//	split_sql_list = Db2Helper.getBlockPagingSQL(tableTask.getIsSysCount(),tableTask.getTableOwner(), tableTask.getTableName(),columns
					//			,tableTask.getSplitNumber(),sourceConn,sourceCount);

						split_sql_list = Db2Helper.getBlockPagingSQL("Y", tableTask.getTableOwner(),
								tableTask.getTableName(), columns, tableTask.getSplitNumber(), sourceConn, sourceCount);
					}
					
					for (int j = 0; j < split_sql_list.size(); j++) {
						String sql = split_sql_list.get(j);
						logger.info("========================================="+split_sql_list.get(j));
						TablePaging mask_tablePaging = new TablePaging();
						mask_tablePaging.setId(UUIDUtil.getUUID());
						mask_tablePaging.setSeq(j + 1);
						mask_tablePaging.setTableId(tableTask.getTableId());
						mask_tablePaging.setTaskId(tableTask.getTaskId());
						mask_tablePaging.setPagingType(2);// 2=脱敏sql
						mask_tablePaging.setQuerysql(sql);
						mask_tablePaging.setCreatedBy(userId);
						mask_tablePaging.setStatus(1);// 默认设置状态：1执行中；2成功；3失败；
						mask_tablePaging.setCreationDate(new Date());
						mask_tablePaging.setLastUpdateDate(new Date());
						tablePagingMapper.insert(mask_tablePaging);
					}
					return true;
				} else {
					return false;
				}
			} else {
				return false;
			}
		}
	 }
	
	 /**
	 * 本地脱敏查看复制数据是否全部成功,执行脱敏的状态db2
	 * @param userId 
	 * @param pageSql 
	 */
	public boolean getStatus(TableTask tableTask, String userId) throws Exception{
		synchronized (this) {
			// 查看执行中和失败的数量
			TablePagingMapper tablePagingMapper = (TablePagingMapper) SpringUtil
					.getBean("tablePagingMapper");// 表任务分页表mapper
			//select count(1) from hd_table_paging where TABLE_ID=#{tableId} and PAGING_TYPE=1 and `STATUS` !=2;
			logger.info(tableTask.getTableId());
			
			int num = tablePagingMapper.getCountByTableIdAndStatus(tableTask
					.getTableId());
			if (num == 0) {
				// 查看是否有执行中的脱敏状态
				int count = tablePagingMapper.getCountByTableId(tableTask
						.getTableId());
				if (count == 0) {// 没有成功的
					// 更新脱敏任务状态为执行中
					tablePagingMapper.updateStatusbyTableId(
							tableTask.getTableId(), 1);// 1.执行中
					return true;
				} else {
					return false;
				}
			} else {
				return false;
			}
		}
	 }
	 
	 /**
	  * 通过源目标Id获取表用户s
	  * @param sourceTargetId
	  * @return
	 * @throws Exception 
	  */
	 public List<String> getOwners(String sourceTargetId) throws Exception{
		 
		 ConnectionBroker connectionBroker = new ConnectionBroker();
		 
		 Connection con = connectionBroker.makeConnection(sourceTargetId, null);
		 
		 SourceTargetDef sourceTargetDef  = DBUtils.getsourceTargeDefById(sourceTargetId);
		 String dataBaseType = sourceTargetDef.getDataBase();
		 try{
			 if ("MongoDB".equals(dataBaseType)) {
			        return MongoDBUtils.getMongoDbs((MongoDbConnection)con);
			   }else if ("HBASE".equals(dataBaseType)) {
			        return HbaseUtils.getNamespaces((HbaseConnection)con);
			   }
			 String sql = getSqlByActivityKey(dataBaseType.toUpperCase(),"GET_ALL_OWNER");
			 logger.info("通过源目标Id获取表用户sSQL:"+sql);
			 List<String> list = DBUtils.queryListString(sql, con);
			
			 return list;
		 }catch(SQLException e){
			 throw new SQLException(e);
			 
		 }finally{
			 con.close();
		 }
	 }
	 
	 /**
	  * 通过源目标Id Connection获取表用户s
	  * @param sourceTargetId
	  * @return
	 * @throws Exception 
	  */
	 public List<String> getOwners(String sourceTargetId, Connection  con) throws Exception{
		 
		 
		 SourceTargetDef sourceTargetDef  = DBUtils.getsourceTargeDefById(sourceTargetId);
		 String dataBaseType = sourceTargetDef.getDataBase();
		 try{
			 if ("MongoDB".equals(dataBaseType)) {
			        return MongoDBUtils.getMongoDbs((MongoDbConnection)con);
			   }else if ("HBASE".equals(dataBaseType)) {
			        return HbaseUtils.getNamespaces((HbaseConnection)con);
			   }
			 String sql = getSqlByActivityKey(dataBaseType.toUpperCase(),"GET_ALL_OWNER");
			 logger.info("通过源目标Id获取表用户sSQL:"+sql);
			 List<String> list = DBUtils.queryListString(sql, con);
			
			 return list;
		 }catch(SQLException e){
			 throw new SQLException(e);
			 
		 }finally{
			
		 }
	 }
	 
	 
	/**
	 * 获取数据库列信息
	 * @param targetCon
	 * @param sysConn
	 * @param dbType
	 * @return
	 * @throws SQLException
	 */
		@SuppressWarnings("rawtypes")
		public Map getColtpMap(Connection targetCon,Connection sysConn,String dbType,String tableName,String tableOwner) throws SQLException{
			Map sqlMap = DBUtils.getSysSqlMap(dbType, sysConn);
			String queryColsSQL = (String)sqlMap.get("GET_COLS_BY_TAB");//通过表名获取列信息
			queryColsSQL = queryColsSQL.replace("$tableName", tableName);
			logger.info("获取数据库列信息SQL:"+queryColsSQL);
			return DBUtils.queryMap(queryColsSQL,targetCon);
			
		}
		
		
		
		
		 /**
		  * 通过源目标Id,表用户获取表名
		  * @param sourceTargetId 源库id
		  * @param owner表用户
		  * @return
		  * @throws Exception
		  */
	public List<String> getTabsByOwner(String sourceTargetId, String owner)
			throws Exception {

		ConnectionBroker connectionBroker = new ConnectionBroker();

		Connection con = connectionBroker.makeConnection(sourceTargetId, null);

		SourceTargetDef sourceTargetDef = DBUtils
				.getsourceTargeDefById(sourceTargetId);

		String dataBaseType = sourceTargetDef.getDataBase();
		String sql = getSqlByActivityKey(dataBaseType.toUpperCase(), "GET_TABS_BY_OWNER")
				.replace("$OWNER", owner);

		try {

			if ("HIVE".equals(dataBaseType)) {

				DBUtils.executeSql("use " + owner, con);
				List<String> list = DBUtils.queryListString(sql, con);
				return list;
			} else if ("HIVE_XH".equals(dataBaseType)) {

				DBUtils.executeSql("use " + owner, con);
				List<String> list = DBUtils.queryListString(sql, con);
				return list;
			} else {
				logger.info("通过源目标Id,表用户获取表名SQL:" + sql);
				List<String> list = DBUtils.queryListString(sql, con);
				return list;
			}
		} catch (SQLException e) {
			throw new SQLException(e);

		} finally {
			con.close();
		}

		// return null;
		// null;
	}
	
	
	
	 /**
	  * 通过源目标Id,表用户获取表名
	  * @param sourceTargetId 源库id
	  * @param owner表用户
	  * @return
	  * @throws Exception
	  */
public List<String> getTabsByOwner(String sourceTargetId, String owner,Connection con)
		throws Exception {

	SourceTargetDef sourceTargetDef = DBUtils
			.getsourceTargeDefById(sourceTargetId);

	String dataBaseType = sourceTargetDef.getDataBase();
	String sql = getSqlByActivityKey(dataBaseType.toUpperCase(), "GET_TABS_BY_OWNER")
			.replace("$OWNER", owner);

	try {

		if ("HIVE".equals(dataBaseType)) {

			DBUtils.executeSql("use " + owner, con);
			List<String> list = DBUtils.queryListString(sql, con);
			return list;
		} else if ("HIVE_XH".equals(dataBaseType)) {

			DBUtils.executeSql("use " + owner, con);
			List<String> list = DBUtils.queryListString(sql, con);
			return list;
		} else {
			logger.info("通过源目标Id,表用户获取表名SQL:" + sql);
			List<String> list = DBUtils.queryListString(sql, con);
			return list;
		}
	} catch (SQLException e) {
		throw new SQLException(e);

	} finally {
		//con.close();
	}

	// return null;
	// null;
}

		 
		 /**
		  * 通过源目标Id,表用户,表名获取列名
		  * @param sourceTargetId 源库id
		  * @param owner  表用户
		  * @param tableName 表名
		  * @return
		  * 北京银行不区分大小写修改20211111
		  * @throws Exception
		  */
		 public List<String> getColsByOwnerTabName(String sourceTargetId,String owner,String tableName) throws Exception{
			 
			 ConnectionBroker connectionBroker = new ConnectionBroker();
			 
			 Connection con = connectionBroker.makeConnection(sourceTargetId, null);
			 
			 SourceTargetDef sourceTargetDef  = DBUtils.getsourceTargeDefById(sourceTargetId);

			 String dataBaseType = sourceTargetDef.getDataBase();
			 String sql = getSqlByActivityKey(dataBaseType,"GET_COLUMN_NAMES_BY_OWNER_AND_OWNER").replace("$OWNER", owner).replace("$TABLE_NAME", tableName);
			 
			try{
				if("HIVE".equals(dataBaseType)){
					
					
					String[] sqls =sql.split(";");
					
						DBUtils.executeSql(sqls[0], con);
						List<String> list = DBUtils.queryListColName(sqls[1], con);
						
						return list;
					
				}else if("HIVE_XH".equals(dataBaseType)){
					
					
					String[] sqls =sql.split(";");
					
						DBUtils.executeSql(sqls[0], con);
						List<String> list = DBUtils.queryListColName(sqls[1], con);
						
						return list;
					
				}else{
					logger.info("通过源目标Id,表用户,表名获取列名SQL:"+sql);
					
					List<String> list = DBUtils.queryListString(sql, con);
					return list;
				}
				
				
			 }catch(SQLException e){
				 throw new SQLException(e);
				 
			 }finally{
				 con.close();
			 }
			 
			//return null;
			
			
			//  null;
		 }
		 
		 
		 /**
		  * 通过源目标Id,表用户,表名获取列名
		  * @param sourceTargetId 源库id
		  * @param owner  表用户
		  * @param tableName 表名
		  * @return
		  * 北京银行不区分大小写修改20211111
		  * @throws Exception
		  */
		 public List<String> getColsByOwnerTabName(String sourceTargetId,Connection con,String owner,String tableName) throws Exception{
			 
		//	 ConnectionBroker connectionBroker = new ConnectionBroker();
			 
			// Connection con = connectionBroker.makeConnection(sourceTargetId, null);
			 
			 SourceTargetDef sourceTargetDef  = DBUtils.getsourceTargeDefById(sourceTargetId);

			 String dataBaseType = sourceTargetDef.getDataBase();
			 String sql = getSqlByActivityKey(dataBaseType,"GET_COLUMN_NAMES_BY_OWNER_AND_OWNER").replace("$OWNER", owner).replace("$TABLE_NAME", tableName);
			 
			try{
				if("HIVE".equals(dataBaseType)){
					
					
					String[] sqls =sql.split(";");
					
						DBUtils.executeSql(sqls[0], con);
						List<String> list = DBUtils.queryListColName(sqls[1], con);
						
						return list;
					
				}else if("HIVE_XH".equals(dataBaseType)){
					
					
					String[] sqls =sql.split(";");
					
						DBUtils.executeSql(sqls[0], con);
						List<String> list = DBUtils.queryListColName(sqls[1], con);
						
						return list;
					
				}else{
					logger.info("通过源目标Id,表用户,表名获取列名SQL:"+sql);
					
					List<String> list = DBUtils.queryListString(sql, con);
					return list;
				}
				
				
			 }catch(SQLException e){
				 throw new SQLException(e);
				 
			 }finally{
				// con.close();
			 }
			 
			//return null;
			
			
			//  null;
		 }
		 
		 /**
		  * 通过源目标Id,表用户,表名获取列名
		  * @param sourceTargetId 源库id
		  * @param owner  表用户
		  * @param tableName 表名
		  * @return
		  * @throws Exception
		  */
		 public List<String> getColsByOwnerTabName(String sourceTargetId,String owner,String tableName,Connection con) throws Exception{
			 
			// ConnectionBroker connectionBroker = new ConnectionBroker();
			 
		//	 Connection con = connectionBroker.makeConnection(sourceTargetId, null);
			 
			 SourceTargetDef sourceTargetDef  = DBUtils.getsourceTargeDefById(sourceTargetId);

			 String dataBaseType = sourceTargetDef.getDataBase();
			 String sql = getSqlByActivityKey(dataBaseType,"GET_COLUMN_NAMES_BY_OWNER_AND_OWNER").replace("$OWNER", owner).replace("$TABLE_NAME", tableName);
			 
			try{
				if("HIVE".equals(dataBaseType)){
					
					
					String[] sqls =sql.split(";");
					
						DBUtils.executeSql(sqls[0], con);
						List<String> list = DBUtils.queryListColName(sqls[1], con);
						
						return list;
					
				}else if("HIVE_XH".equals(dataBaseType)){
					
					
					String[] sqls =sql.split(";");
					
						DBUtils.executeSql(sqls[0], con);
						List<String> list = DBUtils.queryListColName(sqls[1], con);
						
						return list;
					
				}else{
					logger.info("通过源目标Id,表用户,表名获取列名SQL:"+sql);
					
					List<String> list = DBUtils.queryListString(sql, con);
					return list;
				}
				
				
			 }catch(SQLException e){
				 throw new SQLException(e);
				 
			 }finally{
				
			 }
			 
			//return null;
			
			
			//  null;
		 }
		 
		/**
		 *  通过源目标Id,表用户,表名,列名获取数据
		 * @param sourceTargetId 源库id
		 * @param owner  表用户
		 * @param tableName  表名
		 * @param colName  列名
		 * @return
		 * @throws Exception
		 */
		 @SuppressWarnings({ "rawtypes", "unchecked" })
		public List<Map> getDataByOwnerTabNameCol(String sourceTargetId,String owner,String tableName,String colName,String scanTaskId) throws Exception{
			 
			 ConnectionBroker connectionBroker = new ConnectionBroker();
			 
			 Connection con = connectionBroker.makeConnection(sourceTargetId, null);
			 SourceTargetDef sourceTargetDef  = DBUtils.getsourceTargeDefById(sourceTargetId);
 			
			String dataBaseType = sourceTargetDef.getDataBase();
			
			logger.info(">>colName==:"+colName);
			
			
			String DATA_XML_MASKING =  ParamUtil.getParamValue("DATA_XML_MASKING");

			
			String columns = null;
			
			if(null != DATA_XML_MASKING && DATA_XML_MASKING.equals("Y")) {
				columns = colName;
			}else {
				columns = StringUtils.getCols(colName);
			}
			
			
		//	System.out.println(">>columns==:"+columns);
			
			String YUNNANMOBILE =  ParamUtil.getParamValue("YUNNANMOBILE");
			
			HdFstableInfoMapper hdFstableInfoMapper = (HdFstableInfoMapper)SpringUtil.getBean("hdFstableInfoMapper");
			
			
			if(null != YUNNANMOBILE && !"".equals(YUNNANMOBILE) && "Y".equals(YUNNANMOBILE.trim())){//云南移动
				
			//	System.out.println(">>scanTaskId==:"+scanTaskId+"||tableName==:"+tableName+"||owner==:"+owner);
				
				HdFstableInfo hdFstableInfo  =	hdFstableInfoMapper.selectInfoByStableName(scanTaskId, tableName, owner);
				if(null==hdFstableInfo){
				}else{
					tableName = hdFstableInfo.getStable();
				}
			}
			
			String sql = getSqlByActivityKey(dataBaseType,"GET_TOP10_RECODERS_BY_OWNER_AND_TABLE").replace("$OWNER", owner).replace("$TABLE_NAME", tableName).replace("$COLUMNS", columns);
		
			//if(!"INFORMIX".equals(sourceTargetDef.getDataBase()) && !"TERADATA".equals(sourceTargetDef.getDataBase())  && !"SQLSERVER".equals(sourceTargetDef.getDataBase())   ){
			//	sql = sqlSampleIsNotNull(owner, tableName, colName, con, dataBaseType, sql);	
			//}else{
				sql = getSqlByActivityKey(dataBaseType,"GET_TOP10_RECODERS_BY_OWNER_AND_TABLE").replace("$OWNER", owner).replace("$TABLE_NAME", tableName).replace("$COLUMNS", columns.replace("\"",""));
		//	}
			
			
			
			
			try{
				 logger.info("通过源目标Id,表用户,表名,列名获取数据SQL:"+sql);
				List list = null;
				if(sourceTargetDef.getFileCharset()!=null&&("WE8ISO8859P1".equals(sourceTargetDef.getFileCharset())||"US7ASCII".equals(sourceTargetDef.getFileCharset()))){
					list = DBUtils.queryListMapByCharacter(sql, con,"GBK");
				}else if(sourceTargetDef.getFileCharset()!=null&&"ISO8859-1".equalsIgnoreCase(sourceTargetDef.getFileCharset())){
					String DB_CHARACTER = ParamUtil.getParamValue("DB_CHARACTER");
					
					list = DBUtils.queryListMapByCharacter(sql, con,DB_CHARACTER);
				}else{
				//	list = DBUtils.queryListMap(sql, con);
					
					list = DBUtils.queryltgtListMap(sql, con,null);
				}
				
				return list;
			 }catch(SQLException e){
				 throw new SQLException(e);
				 
			 }finally{
				 con.close();
			 }
			
			//return null;
			//  null;
		 }
		private String sqlSampleIsNotNull(String owner, String tableName, String colName, Connection con, String dataBaseType, String sql) {
			try {
				
				//System.out.println("sql==:"+sql);
			
			//sql=sql.toUpperCase();
		//////////样本非空
			String[] split = colName.split(",");
			StringBuffer sqlAdd=new StringBuffer(" where ");
			for (int i = 0; i < split.length; i++) {
				/*if(i==(split.length-1)){
					sqlAdd.append(split[i]).append(" is not null  ");	
				}else {*/
				 if("MYSQL".equals(dataBaseType) ){
					sqlAdd.append("`"+split[i]+"`").append(" is not null and ");	
				 }else if("DB2".equals(dataBaseType) || "ORACLE".equals(dataBaseType)){
					sqlAdd.append("\""+split[i]+"\"").append(" is not null and ");	
				 }else{
					// sqlAdd.append(split[i]).append(" is not null and ");
					 sqlAdd.append(split[i]).append(" is not null and ");
				 }
					 
				//}
			}
//			AS400	select $COLUMNS from "$OWNER"."$TABLE_NAME"     fetch first 10 row only
//			BM	select $COLUMNS from "$OWNER"."$TABLE_NAME"   fetch first 10 rows only
//			DB2	select $COLUMNS from "$OWNER"."$TABLE_NAME"     fetch first 10 row only
//			DB2DPF	select $COLUMNS from "$OWNER"."$TABLE_NAME"   fetch first 10 row only
			if("AS400".equals(dataBaseType)||"BM".equals(dataBaseType)||"DB2".equals(dataBaseType)||"DB2DPF".equals(dataBaseType)){
				sql=sql.replace("FETCH", sqlAdd.substring(0, sqlAdd.length()-4)+" FETCH ");
				logger.info(sql);
				sqlAdd=new StringBuffer(" where ");
//			DM	select $COLUMNS from "$OWNER"."$TABLE_NAME"  rownum<=10
//			ORACLE	select $COLUMNS from "$OWNER"."$TABLE_NAME" where rownum<=10
			}else if("DM".equals(dataBaseType)||"ORACLE".equals(dataBaseType)){
				sql=sql.replace("WHERE", " ");
				sql=sql.replace("where", " ");
				sql=sql.replace("ROWNUM", sqlAdd+" ROWNUM ");
				sql=sql.replace("rownum", sqlAdd+" ROWNUM ");
				
			//	System.out.println("sqlAdd=:"+sqlAdd);
				logger.info(sql);
				sqlAdd=new StringBuffer(" where ");
//			GBASE	select $COLUMNS from $OWNER.$TABLE_NAME  limit 10
//			GREENPLUM	select $COLUMNS from "$OWNER"."$TABLE_NAME"  limit 10
//			POSTGRESQL	select $COLUMNS from "$OWNER"."$TABLE_NAME"  limit 10
//			UXDB	select $COLUMNS from "$OWNER"."$TABLE_NAME"  limit 10
			}else	if("GBASE".equals(dataBaseType)||"GREENPLUM".equals(dataBaseType)||"POSTGRESQL".equals(dataBaseType)||"UXDB".equals(dataBaseType)){
				sql=sql.replace("LIMIT", sqlAdd+" LIMIT ");
				logger.info(sql);
				sqlAdd=new StringBuffer(" where ");
//			SQLSERVER	SELECT TOP 10 $COLUMNS from "$OWNER"."$TABLE_NAME" 
//			SYBASE	SELECT TOP 10 $COLUMNS from "$OWNER"."$TABLE_NAME"  
//			TERADATA	SELECT TOP 10 $COLUMNS from $OWNER.$TABLE_NAME  
			}else if("SQLSERVER".equals(dataBaseType)||"SYBASE".equals(dataBaseType)||"TERADATA".equals(dataBaseType)){
				sql+=sqlAdd;
				logger.info(sql);
				sqlAdd=new StringBuffer(" where ");
//			MYSQL	select $COLUMNS from $OWNER.$TABLE_NAME   limit 10
			}else if("MYSQL".equals(dataBaseType) ){//如果为Mysql数据库，则将定界符替换为`
				sql = sql.replaceAll("\"", "`");
				//sql=sql.replace("LIMIT", sqlAdd.substring(0, sqlAdd.length()-4)+" LIMIT ");
                //sql=sql.replace("limit", sqlAdd.substring(0, sqlAdd.length()-4)+" LIMIT ");
                //logger.info(sql);
                
                sql=sql.replace("LIMIT 10", sqlAdd.substring(0, sqlAdd.length()-4)+" LIMIT 10");
                sql=sql.replace("limit 10", sqlAdd.substring(0, sqlAdd.length()-4)+" LIMIT 10");
                logger.info(sql);
				
				sqlAdd=new StringBuffer(" where ");
//			INFORMIX	SELECT first 10 $COLUMNS from $OWNER.$TABLE_NAME 
			}else if("INFORMIX".equals(dataBaseType)){
				sql = sql.replaceAll("\"", "");
				sql+=sqlAdd;
			//	System.out.println(sql);
				sqlAdd=new StringBuffer(" where ");
//			HIVE	select $COLUMNS from $OWNER.$TABLE_NAME   LIMIT 10
//			HIVE_XH	select $COLUMNS from $OWNER.$TABLE_NAME   LIMIT 10
			}else if("HIVE".equals(dataBaseType)){//如果为HIVE数据库，则将定界符替换为 
				sql = sql.replaceAll("\"", "");
				//hive分区表 sql 要转换带分区条件的sql
				boolean isPartition = HiveHelper.isPartition(con, owner,tableName);
				if(isPartition){
				    StringBuffer sb = new StringBuffer();
				    List<String> part_list = HiveHelper.getPartitionFields(con,owner,tableName);
					for (String partitionField:part_list) {
						sb.append(partitionField).append(" is not null and ");	
				    }
					sb.append("1=1");
					sql= sql.replace("$WHERE", " where "+sb.toString());
				}
				else{
					sql= sql.replace("$WHERE", " ");
				}
               logger.info("样本查询sql="+sql);
			}else if("HIVE_XH".equals(dataBaseType)){//如果为HIVE星环数据库，则将定界符替换为 
				sql = sql.replaceAll("\"", "");
				//hive分区表 sql 要转换带分区条件的sql
				boolean isPartition = HiveXhHelper.isPartition(con, owner,tableName);
				if(isPartition){
				    StringBuffer sb = new StringBuffer();
				    List<String> part_list = HiveXhHelper.getPartitionFields(con,owner,tableName);
					for (String partitionField:part_list) {
						sb.append(partitionField).append(" is not null and ");	
				    }
					sb.append("1=1");
					
					sql= sql.replace("$WHERE", " where "+sb.toString());
				}
				else{
					sql= sql.replace("$WHERE", " ");
				}
               logger.info("样本查询sql="+sql);
			}
			} catch (Exception e) {
				logger.error(e.toString());
			}
			
			if(sql.endsWith("and")){
					String sql1 = sql.substring(0,sql.length()-3);
					return sql1;
				}else if(sql.endsWith("and ")){
					String sql1 = sql.substring(0,sql.length()-4);
					return sql1;
				}
			
			return sql;
		}
		 
		 
			/**
			 *  通过源目标Id,表用户,表名,列名获取数据
			 * @param sourceTargetId 源库id
			 * @param owner  表用户
			 * @param tableName  表名
			 * @param colName  列名
			 * @return
			 * @throws Exception
			 */
			 public List<LinkedHashMap<String,String>> getDataByOwnerTabNameColXML(String sourceTaregetLabel,String sourceTargetId,String owner,String tableName,String scanTaskId,String orderColumn,String cols) throws Exception{
				 
				 ConnectionBroker connectionBroker = new ConnectionBroker();
				 
				 Connection con = connectionBroker.makeConnection(sourceTargetId, null);
				 SourceTargetDef sourceTargetDef  = DBUtils.getsourceTargeDefById(sourceTargetId);
				String dataBaseType = sourceTargetDef.getDataBase();
				
				String YUNNANMOBILE =  ParamUtil.getParamValue("YUNNANMOBILE");
				String CHECK_SAMPLE_VALUE =  ParamUtil.getParamValue("CHECK_SAMPLE_VALUE");//显示行数
				if(!CHECK_SAMPLE_VALUE.matches("^[0-9]*$"))CHECK_SAMPLE_VALUE=10+"";
				HdFstableInfoMapper hdFstableInfoMapper = (HdFstableInfoMapper)SpringUtil.getBean("hdFstableInfoMapper");
				
				
				if(null != YUNNANMOBILE && !"".equals(YUNNANMOBILE) && "Y".equals(YUNNANMOBILE.trim())){//云南移动
					
					HdFstableInfo hdFstableInfo  =	hdFstableInfoMapper.selectInfoByStableName(scanTaskId, tableName, owner);
					if(null==hdFstableInfo){
					}else{
						tableName = hdFstableInfo.getStable();
					}
				}
				
				String sql = getSqlByActivityKey(dataBaseType,"GET_TOP10_RECODERS_BY_OWNER_AND_TABLE").replace("$OWNER", owner).replace("$TABLE_NAME", tableName).replace("$COLUMNS", " * ");
								if("MYSQL".equals(dataBaseType)){//如果为Mysql数据库，则将定界符替换为`
					sql = sql.replaceAll("\"", "`");
				}else if("INFORMIX".equals(dataBaseType)){
					sql = sql.replaceAll("\"", "");
				}else if("HIVE".equals(dataBaseType)){//如果为HIVE数据库，则将定界符替换为 
					sql = sql.replaceAll("\"", "");
					//hive分区表 sql 要转换带分区条件的sql
					boolean isPartition = HiveHelper.isPartition(con, owner,tableName);
					if(isPartition){
					    StringBuffer sb = new StringBuffer();
					    List<String> part_list = HiveHelper.getPartitionFields(con,owner,tableName);
						for (String partitionField:part_list) {
							sb.append(partitionField).append(" is not null and ");	
					    }
						sb.append("1=1");
						sql= sql.replace("$WHERE", " where "+sb.toString());
					}
					else{
						sql= sql.replace("$WHERE", " ");
					}
	               logger.info("样本查询sql="+sql);
				}else if("HIVE_XH".equals(dataBaseType)){//如果为HIVE星环数据库，则将定界符替换为 
					sql = sql.replaceAll("\"", "");
					//hive分区表 sql 要转换带分区条件的sql
					boolean isPartition = HiveXhHelper.isPartition(con, owner,tableName);
					if(isPartition){
					    StringBuffer sb = new StringBuffer();
					    List<String> part_list = HiveXhHelper.getPartitionFields(con,owner,tableName);
						for (String partitionField:part_list) {
							sb.append(partitionField).append(" is not null and ");	
					    }
						sb.append("1=1");
						
						sql= sql.replace("$WHERE", " where "+sb.toString());
					}
					else{
						sql= sql.replace("$WHERE", " ");
					}
	               logger.info("样本查询sql="+sql);
				}
				
				
				try{
					 StringBuilder sqSb= new StringBuilder();
					 if(dataBaseType.equalsIgnoreCase("ORACLE")||dataBaseType.equalsIgnoreCase("DB2")||dataBaseType.equalsIgnoreCase("MYSQL")||
							 dataBaseType.equalsIgnoreCase("SQLSERVER")||dataBaseType.equalsIgnoreCase("INFORMIX")||
							 dataBaseType.equalsIgnoreCase("SYBASE")||dataBaseType.equalsIgnoreCase("POSTGRESQL") ){
						 if(orderColumn.endsWith(",")){
							 orderColumn=orderColumn.substring(0,orderColumn.length()-1);
								String[] split = orderColumn.split(",");
								orderColumn="";
								for (int i = 0; i < split.length; i++) {
									if(i==split.length-1){
										orderColumn+=split[i]+" ";
									}else {
										orderColumn+=split[i]+" ASC , ";					
									}
								}
							}
					 }
					 if(dataBaseType.equalsIgnoreCase("DB2")){
						 sqSb.append("SELECT ").append(cols).append(" FROM ( SELECT ROW_NUMBER() OVER( ORDER BY  ").append(orderColumn+" ASC").append(" ) AS ROWNUM , \"")
						 .append(owner).append("\".\"").append(tableName).append("\".* FROM \"")
						 .append(owner).append("\".\"").append(tableName).append("\"")
						 .append(") A WHERE ").append(cols).append(" is not null ROWNUM<=").append(Long.valueOf(CHECK_SAMPLE_VALUE)/2);
					 }else if (dataBaseType.equalsIgnoreCase("ORACLE")) {
						 sqSb.append("SELECT * FROM (SELECT * FROM (SELECT * FROM \"").append(owner).append("\".\"").append(tableName).append("\"  ORDER BY ")
						 .append(orderColumn).append(" asc").append(" ) ) WHERE ").append(cols).append(" is not null ROWNUM <=").append(Long.valueOf(CHECK_SAMPLE_VALUE)/2);			 						
					}else if (dataBaseType.equalsIgnoreCase("MYSQL")) {
						sqSb.append("SELECT * FROM `").append(owner).append("`.`").append(tableName).
						append("`  WHERE ").append(cols).append(" is not null ORDER BY ").append(orderColumn).append(" asc LIMIT ").append(Long.valueOf(CHECK_SAMPLE_VALUE)/2);
					}else if (dataBaseType.equalsIgnoreCase("SQLSERVER")) {
							sqSb.append(" SELECT * FROM (SELECT TOP ").append(Long.valueOf(CHECK_SAMPLE_VALUE)/2).
							append(" * FROM ").append(owner+"."+tableName).append(" order by ").
							append(orderColumn).append(" asc ) w  ");	
					}else if (dataBaseType.equalsIgnoreCase("INFORMIX")) {
						sqSb.append("SELECT * FROM (select skip 0 first ").append(Long.valueOf(CHECK_SAMPLE_VALUE)/2).
						append(" * from ").append(owner+"."+tableName).append(" order by ").
						append(orderColumn).append(" asc ) w");
					}else if (dataBaseType.equalsIgnoreCase("SYBASE")) {
						sqSb.append("SELECT * FROM (SELECT * FROM ").append(owner+"."+tableName).
						append(" a ORDER BY ").append(orderColumn).append(" ASC WHERE ROWID(a)>=1 AND ROWID(a)<").append(Long.valueOf(CHECK_SAMPLE_VALUE)/2).
						append(" ) w ");
					}else if (dataBaseType.equalsIgnoreCase("POSTGRESQL")) {
						sqSb.append("select * from (SELECT * FROM ").append(owner+"."+tableName).append(" order by ").append(orderColumn).append(" asc ").
						append(" limit ").append(Long.valueOf(CHECK_SAMPLE_VALUE)/2).append(" ) w ");
					}else {
						sqSb.append("SELECT * FROM (SELECT * FROM \"")
						.append(owner)
						.append("\".\"")
						.append(tableName)
						.append("\"  ORDER BY ")
						.append(orderColumn)
//					.append(" ASC) WHERE ROWNUM <= 3");
						.append(" ASC) WHERE ROWNUM <=").append(Long.valueOf(CHECK_SAMPLE_VALUE)/2);				 				
					}
					 sql=sqSb.toString();
					 logger.info("通过源目标Id,表用户,表名,列名获取数据SQL:"+sql);
					 
					 List<LinkedHashMap<String,String>> list = null;
					if(sourceTargetDef.getFileCharset()!=null&&("WE8ISO8859P1".equals(sourceTargetDef.getFileCharset())||"US7ASCII".equals(sourceTargetDef.getFileCharset()))){
						list = DBUtils.queryListMapByCharacter(sql, con,"GBK");
					}else if(sourceTargetDef.getFileCharset()!=null&&"ISO8859-1".equalsIgnoreCase(sourceTargetDef.getFileCharset())){
						String DB_CHARACTER = ParamUtil.getParamValue("DB_CHARACTER");
						
						list = DBUtils.queryListMapByCharacter(sql, con,DB_CHARACTER);
					}else{
					//	list = DBUtils.queryListMap(sql, con);
						
						list = DBUtils.queryltgtListMap(sql, con,sourceTaregetLabel);
					}
					return list;
				 }catch(SQLException e){
					 throw new SQLException(e);
					 
				 }finally{
					 con.close();
				 }
				
				//return null;
				//  null;
			 }	 	 
		 
		 
			/**
			 *  通过源目标Id,表用户,表名,列名获取数据
			 * @param sourceTargetId 源库id
			 * @param owner  表用户
			 * @param tableName  表名
			 * @param colName  列名
			 * @return
			 * @throws Exception
			 */
			 @SuppressWarnings({ "rawtypes", "unchecked" })
			public List<Map> getDataByTaskIdOwnerTabNameCol(String scanTaskId,String sourceTargetId,String owner,String tableName,String colName) throws Exception{
				 
				 ConnectionBroker connectionBroker = new ConnectionBroker();
				 
				 Connection con = connectionBroker.makeConnection(sourceTargetId, null);
				 SourceTargetDef sourceTargetDef  = DBUtils.getsourceTargeDefById(sourceTargetId);
	 			
				String dataBaseType = sourceTargetDef.getDataBase();
				String columns = StringUtils.getCols(colName);
				
				
				String YUNNANMOBILE =  ParamUtil.getParamValue("YUNNANMOBILE");
				
				HdFstableInfoMapper hdFstableInfoMapper = (HdFstableInfoMapper)SpringUtil.getBean("hdFstableInfoMapper");
				
				
				if(null != YUNNANMOBILE && !"".equals(YUNNANMOBILE) && "Y".equals(YUNNANMOBILE.trim())){//云南移动
					
				//	System.out.println(">>scanTaskId==:"+scanTaskId+"||tableName==:"+tableName+"||owner==:"+owner);
					
					HdFstableInfo hdFstableInfo  =	hdFstableInfoMapper.selectInfoByStableName(scanTaskId, tableName, owner);
					
					if(null==hdFstableInfo){
					}else{
						tableName = hdFstableInfo.getStable()==null?tableName:hdFstableInfo.getStable();
					}

				}
				
			//	System.out.println(">>tableName==:"+tableName);
				//字段中为XML时 字段为 xml☆☆数据库列名☆☆xml节点名称，例如：xml☆☆COL6☆☆object_name  需要截取字段名
				columns=columns.indexOf("☆☆")==-1?columns:("\""+columns.split("☆☆")[1]+"\"");
				String sql = "";
				
				owner = owner.replace("\"", "");
				tableName = tableName.replace("\"", "");
				colName = colName.replace("\"", "");
				columns = columns.replace("\"","");
				if("AS400".equals(dataBaseType) || "GREENPLUM".equals(dataBaseType) || "ORACLE".equals(dataBaseType) ){
					sql = getSqlByActivityKey(dataBaseType,"GET_TOP10_RECODERS_BY_OWNER_AND_TABLE").replace("\"$OWNER\"", owner).replace("\"$TABLE_NAME\"", tableName).replace("$COLUMNS", columns );//+" \""+colName+"\""
				}else{
					sql = getSqlByActivityKey(dataBaseType,"GET_TOP10_RECODERS_BY_OWNER_AND_TABLE").replace("$OWNER", owner).replace("$TABLE_NAME", tableName).replace("$COLUMNS", columns );//+" \""+colName+"\""
				}
				
				
				if(!"INFORMIX".equals(dataBaseType) && !"TERADATA".equals(dataBaseType)  && !"SQLSERVER".equals(dataBaseType)){
					sql = sqlSampleIsNotNull(owner, tableName, colName, con, dataBaseType, sql);
				}else if("CIRRODATA".equals(dataBaseType) ){
					sql = getSqlByActivityKey(dataBaseType,"GET_TOP10_RECODERS_BY_OWNER_AND_TABLE").replace("$OWNER", owner).replace("$TABLE_NAME", tableName).replace("$COLUMNS", columns.replace("\"","") );//+" \""+colName+"\""
				}else{
					sql = getSqlByActivityKey(dataBaseType,"GET_TOP10_RECODERS_BY_OWNER_AND_TABLE").replace("$OWNER", owner).replace("$TABLE_NAME", tableName).replace("$COLUMNS", columns.replace("\"","") );//+" \""+colName+"\""
				}
//				if("MYSQL".equals(dataBaseType)){//如果为Mysql数据库，则将定界符替换为`
//					sql = sql.replaceAll("\"", "`");
//				}else if("INFORMIX".equals(dataBaseType)){
//					sql = sql.replaceAll("\"", "");
//				}else if("HIVE".equals(dataBaseType)){//如果为HIVE数据库，则将定界符替换为 
//					sql = sql.replaceAll("\"", "");
//					//hive分区表 sql 要转换带分区条件的sql
//					boolean isPartition = HiveHelper.isPartition(con, owner,tableName);
//					if(isPartition){
//					    StringBuffer sb = new StringBuffer();
//					    List<String> part_list = HiveHelper.getPartitionFields(con,owner,tableName);
//						for (String partitionField:part_list) {
//							sb.append(partitionField).append(" is not null and ");	
//					    }
//						sb.append("1=1");
//						
//						sql= sql.replace("$WHERE", " where "+sb.toString());
//					}
//					else{
//						sql= sql.replace("$WHERE", " ");
//					}
//	               logger.info("样本查询sql="+sql);
//				}else if("HIVE_XH".equals(dataBaseType)){//如果为HIVE星环数据库，则将定界符替换为 
//					sql = sql.replaceAll("\"", "");
//					//hive分区表 sql 要转换带分区条件的sql
//					boolean isPartition = HiveXhHelper.isPartition(con, owner,tableName);
//					if(isPartition){
//					    StringBuffer sb = new StringBuffer();
//					    List<String> part_list = HiveXhHelper.getPartitionFields(con,owner,tableName);
//						for (String partitionField:part_list) {
//							sb.append(partitionField).append(" is not null and ");	
//					    }
//						sb.append("1=1");
//						
//						sql= sql.replace("$WHERE", " where "+sb.toString());
//					}
//					else{
//						sql= sql.replace("$WHERE", " ");
//					}
//	              
//				}
//				
//				 logger.info("样本查询sql="+sql);
				try{
					 logger.info("通过源目标Id,表用户,表名,列名获取数据SQL:"+sql);
					List list = null;
					if(sourceTargetDef.getFileCharset()!=null&&(
							"WE8ISO8859P1".equals(sourceTargetDef.getFileCharset())||
							"US7ASCII".equals(sourceTargetDef.getFileCharset())
							)
					){
						list = DBUtils.queryListMapByCharacter(sql, con,"GBK");
					}else if(sourceTargetDef.getFileCharset()!=null&&"ISO8859-1".equalsIgnoreCase(sourceTargetDef.getFileCharset())){
						
						String DB_CHARACTER = ParamUtil.getParamValue("DB_CHARACTER");
						
						list = DBUtils.queryListMapByCharacter(sql, con,DB_CHARACTER);
					}else{
						
						String DATA_XML_MASKING =  ParamUtil.getParamValue("DATA_XML_MASKING");

						if(null != DATA_XML_MASKING && DATA_XML_MASKING.equals("Y")) {
							list = DBUtils.queryXmlListMap(sql, con,colName);
						//	list = DBUtils.queryXmlListMap(sql, con,columns);
							
						}else{
							list = DBUtils.queryListMap(sql, con);	
						}

						
						
					}
					
					return list;
				 }catch(SQLException e){
					 throw new SQLException(e);
					 
				 }finally{
					 con.close();
				 }
				
				//return null;
				//  null;
			 }
			 
		
		 /** 获取脱敏列和脱敏算法名称的map
		 * @param rulesPath
		 * @param interfaceUrl
		 * @param table_id
		 * @return
		 * @throws Exception
		 */
		public Map<String,String> getMaskInfo(String table_id) throws Exception{
			 	
				Map<String,String> columnsAndRuleClass=new HashMap<String, String>();
				TableColumnsTaskMapper tableColumnsTaskMapper=(TableColumnsTaskMapper) SpringUtil.getBean("tableColumnsTaskMapper");
				//通过表任务id获取脱敏列和算法名称
				List<Map<String, String>> lists = tableColumnsTaskMapper.getMaskColsAndRuleName(table_id);
				for (Map<String, String> map : lists) {
					String columnName=map.get("COLUMNNAME");
					String securityRuleName=map.get("SECURITYRULENAME");
					columnsAndRuleClass.put(columnName, securityRuleName.split("\\.")[0]);
				}
				return columnsAndRuleClass;
		}
		
		/**获取算法map(装载算法名称和算法数组)
		 * @param rulesPath 算法路径
		 * @param interfaceUrl 接口类路径
		 * @param table_id 表任务ID
		 * @param threadNum 线程数量
		 * @return
		 * @throws Exception
		 */
		@SuppressWarnings("rawtypes")
		public Map<String,JavaClassReaderInterface[]> getRuleAssignsMap(String rulesPath,String interfaceUrl,String table_id,int threadNum ) throws Exception{
			//获取算法
			MaskingInfo maskInfo = this.getRuleAssigns(rulesPath, interfaceUrl, table_id);
			Map<String,JavaClassReaderInterface[]> map =new HashMap<String, JavaClassReaderInterface[]>();
			//根据表id查询Map
			Map<String, String> columnsAndRuleClass = this.getMaskInfo(table_id);
			//获取列名集合
			List maskCols = maskInfo.getMaskCols();
			//获取算法数组
			JavaClassReaderInterface[] clReaders = maskInfo.getClReaders();
			for (int i=0;i<maskCols.size();i++) {
				//列名
				String column=(String)maskCols.get(i);
				//获取class名称
				String securityRuleName = columnsAndRuleClass.get(column);
				JavaClassReaderInterface[] classArr=new JavaClassReaderInterface[threadNum];
				for(int j=0;j<threadNum;j++){
					classArr[j]=clReaders[i];
				}
				
				map.put(securityRuleName, classArr);
			}
			return map;
		}
		
		/**
		 * 获取算法
		 * @param rulesPath 算法路径
		 * @param interfaceUrl接口类路径
		 * @param table_id表任务ID
		 * @param con 系统库连接
		 * @return MaskingInfo
		  * 用法:
		  * int index = colNames.indexOf(colName);
			orgstr = clReader[index].encrypt(orgstr);
		 * @throws SQLException
		 * @throws IOException
		 */
		 @SuppressWarnings({ "unused", "unchecked", "rawtypes" })
		public MaskingInfo getRuleAssigns(String rulesPath,String interfaceUrl,String table_id ) throws IOException {
			 
			 
			/* String ruleLoadType = ParamUtil.getParamValue("RULE_LOAD_TYPE");
			 if(null!=ruleLoadType&&"Y".equalsIgnoreCase(ruleLoadType)){
				 return getRuleAssigns2(rulesPath,interfaceUrl,table_id);
			 }*/
			 
			 
			 if(null == rulesPath || "".equals(rulesPath)){
				 logger.error("算法路径获取为空!!用默认的:/usr/tmp/");
				 rulesPath = "/usr/tmp/";
			 }
			 
			 MaskingInfo maskingInfo = new MaskingInfo();
			 
			 SecurityRulesParameterMapper securityRulesParameterMapper = (SecurityRulesParameterMapper) SpringUtil.getBean("securityRulesParameterMapper");//表任务分页表mapper
			 ParametersMapper parametersMapper = (ParametersMapper) SpringUtil.getBean("parametersMapper");//系统参数mapper
			 
			 try {
				createJavaClassReaderInterface(rulesPath,interfaceUrl);
			} catch (Exception e2) {
				logger.error("retCode=9975;retMessage=算法接口类创建异常:"+e2.getMessage());
				
				maskingInfo.setRetCode("9975");
				maskingInfo.setRetMessage("算法接口类创建异常!"+StringUtils.getRetMessage(e2.getMessage(),300));
				return maskingInfo;
			}
			 
				List colNames = new ArrayList();
				
				try {
					
					logger.info("加载算法地址rulesPath=:"+rulesPath);
					
					PathFounder.addFile(rulesPath);
					
					try {
						logger.info("desens-1.0.0-SNAPSHOT.jar path="+rulesPath+"desens-1.0.0-SNAPSHOT.jar");
						File f = new File(rulesPath+"desens-1.0.0-SNAPSHOT.jar");
						PathFounder.addJarFile(f);
						
					//	PathFounder.addJarFile(new File(rulesPath+"algorithmfordm.jar"));
					} catch (Exception e) {
						logger.info(e.getMessage());
					}
				} catch (IOException e1) {
					logger.error("retCode=9974;retMessage=加载算法目录异常:"+e1.getMessage());
					maskingInfo.setRetCode("9974");
					maskingInfo.setRetMessage("加载算法目录异常:"+StringUtils.getRetMessage(e1.getMessage(),300));
					return maskingInfo;
				}
				
				List<MaskCol> colsList = null;
				
				colsList = this.getMaskCols( table_id, rulesPath);//获取脱敏列信息
				
				JavaClassReaderInterface[] clReader= new JavaClassReaderInterface[colsList.size()];

				String colName = "";//脱敏列名
				String ruleClass = "";//算法名
				String ruleNameClass = "";
				//TableColumnsTask tableColumnsTask = null;
				
				String ELEMENT_ID = "";//敏感id
				
				//,Map rulesMap,
				
				Map<String, SecurityRulesInf> rulesMap = null;
				try {
					rulesMap = this.getRuleMap(colsList, rulesPath);
				} catch (SQLException e1) {
					logger.error("retCode=9969;retMessage=获取敏感信息于算法关系  及创建算法class异常:"+e1.getMessage());
					maskingInfo.setRetCode("9969");
					maskingInfo.setRetMessage("获取敏感信息于算法关系  及创建算法class异常:"+StringUtils.getRetMessage(e1.getMessage(),300));
					return maskingInfo;
				}
				StringBuffer cols = new StringBuffer();
				for(int i=0;i<colsList.size();i++){
					if(i==0){
						cols.append(colsList.get(i).getTableName()).append(".").append(colsList.get(i).getTableOwner())
						.append("[");
					}
					cols.append(colsList.get(i).getColumnName()).append("&");
				}
				
				logger.debug(">>算法>rulesMap===:"+rulesMap+"||脱敏列colsList=:"+cols);
				
				MaskCol maskCol = null;
				for(int i=0;i<colsList.size();i++){
					maskCol = colsList.get(i);
					
				//	tableColumnsTask = (TableColumnsTask)colsList.get(i);
					
					//tableColumnsTask.getColumnName();
					//tableColumnsTask.getSecurityRuleId();
					//ELEMENT_ID = tableColumnsTask.getElementId();//敏感信息ID  ELEMENT_ID
					//colNames.add(tableColumnsTask.getColumnName());
					
					ELEMENT_ID = maskCol.getElementId();//敏感信息ID  ELEMENT_ID
				//	if("15".equals(ELEMENT_ID)||"27".equals(ELEMENT_ID))
				//		continue ;
					colNames.add(maskCol.getColumnName());
					
				//	logger.debug(">>>敏感信息ELEMENT_ID===:"+ELEMENT_ID+"||||脱敏列ColumnName()==:"+maskCol.getColumnName());
					Object obj = null;
					
					SecurityRulesInf securityRulesInf = rulesMap.get(ELEMENT_ID);
					
					String securityRuleId =securityRulesInf.getRuleId();
					
					String description = securityRulesInf.getDescription();
					
					List<SecurityRulesParameter>  securityRulesParameterList = securityRulesParameterMapper.getParameterBySRId(securityRuleId);
					
					try {
						ruleNameClass = securityRulesInf.getSecurityRuleActualName();
						
						//logger.debug(">>ruleNameClass==:"+ruleNameClass);
						ruleClass = ruleNameClass.split("\\.")[0];
						//logger.debug(">>>ruleClass===:"+ruleClass);
						obj = Class.forName(ruleClass).newInstance();
						
						clReader[i] = (JavaClassReaderInterface)obj;
						
						if(null!=description && "OLD".equals(description)){
							//老系统倒过来的算法不增加秘钥跟参数
						}else{

							//String secretkey = ParamUtil.getParamValue("secretkey");
							
							Parameters parameters = parametersMapper.selectParameterByCode("secretkey");
							
							Map objectMap = new HashMap();
							objectMap.put("SECRETKEY16", parameters.getAttribute1());
							
							if(null!=securityRulesParameterList && securityRulesParameterList.size()>=1){
								for(int c=0;c<securityRulesParameterList.size();c++){
									SecurityRulesParameter SecurityRulesParameter = securityRulesParameterList.get(c);
									String type = SecurityRulesParameter.getType();//1下拉；2文本
									
									if("2".equals(type)||"1".equals(type)){
										objectMap.put(SecurityRulesParameter.getParameterName(), SecurityRulesParameter.getParameterValue());
									}
									
								}
							}
							//根据敏感信息配置，设置算法参数
							setEncryptParamObject(ELEMENT_ID,objectMap);
							
							clReader[i].setParam(objectMap);
						
						}
						
					} catch (Exception e) {
						e.printStackTrace();
						logger.error(">>实例化算法异常===:"+rulesMap);
						
						maskingInfo.setRetCode("9973");
						maskingInfo.setRetMessage("实例化算法异常:"+StringUtils.getRetMessage(e.getMessage(),300));
						return maskingInfo;
						
					}
					
				}
				
				
				maskingInfo.setRetCode("0000");
				maskingInfo.setRetMessage("算法获取成功!");
				maskingInfo.setMaskCols(colNames);
				maskingInfo.setClReaders(clReader);
				return maskingInfo;
				
		 }
		 /**
			 * 获取算法--MS模式脱敏使用
			 * @param rulesPath 算法路径
			 * @param interfaceUrl接口类路径
			 * @param table_id表任务ID
			 * @param con 系统库连接
			 * @param configIdMs 同表同任务多次脱敏区别标识--MS模式脱敏使用ms_apply_table中configid字段
			 * @return MaskingInfo
			  * 用法:
			  * int index = colNames.indexOf(colName);
				orgstr = clReader[index].encrypt(orgstr);
			 * @throws SQLException
			 * @throws IOException
			 */
			 @SuppressWarnings({ "unchecked", "unused", "rawtypes" })
			public MaskingInfo getRuleAssignsMs(String rulesPath,String interfaceUrl,String table_id,String configIdMs ) throws IOException {
				 
				 
				/* String ruleLoadType = ParamUtil.getParamValue("RULE_LOAD_TYPE");
				 if(null!=ruleLoadType&&"Y".equalsIgnoreCase(ruleLoadType)){
					 return getRuleAssigns2(rulesPath,interfaceUrl,table_id);
				 }*/
				 
				 
				 if(null == rulesPath || "".equals(rulesPath)){
					 logger.error("算法路径获取为空!!用默认的:/usr/tmp/");
					 rulesPath = "/usr/tmp/";
				 }
				 
				 MaskingInfo maskingInfo = new MaskingInfo();
				 
				 SecurityRulesParameterMapper securityRulesParameterMapper = (SecurityRulesParameterMapper) SpringUtil.getBean("securityRulesParameterMapper");//表任务分页表mapper
				 ParametersMapper parametersMapper = (ParametersMapper) SpringUtil.getBean("parametersMapper");//系统参数mapper
				 
				 try {
					createJavaClassReaderInterface(rulesPath,interfaceUrl);
				} catch (Exception e2) {
					logger.error("retCode=9975;retMessage=算法接口类创建异常:"+e2.getMessage());
					
					maskingInfo.setRetCode("9975");
					maskingInfo.setRetMessage("算法接口类创建异常!"+StringUtils.getRetMessage(e2.getMessage(),300));
					return maskingInfo;
				}
				 
					List colNames = new ArrayList();
					
					try {
						
						logger.info("加载算法地址rulesPath=:"+rulesPath);
						
						PathFounder.addFile(rulesPath);
						
						try {
							logger.info("desens-1.0.0-SNAPSHOT.jar path="+rulesPath+"desens-1.0.0-SNAPSHOT.jar");
							File f = new File(rulesPath+"desens-1.0.0-SNAPSHOT.jar");
							PathFounder.addJarFile(f);
						} catch (Exception e) {
							logger.info(e.getMessage());
						}
					} catch (IOException e1) {
						logger.error("retCode=9974;retMessage=加载算法目录异常:"+e1.getMessage());
						maskingInfo.setRetCode("9974");
						maskingInfo.setRetMessage("加载算法目录异常:"+StringUtils.getRetMessage(e1.getMessage(),300));
						return maskingInfo;
					}
					
					List<MaskCol> colsList = null;
					
					colsList = this.getMaskColsMs( table_id, rulesPath,configIdMs);//获取脱敏列信息
					
					JavaClassReaderInterface[] clReader= new JavaClassReaderInterface[colsList.size()];

					String colName = "";//脱敏列名
					String ruleClass = "";//算法名
					String ruleNameClass = "";
					//TableColumnsTask tableColumnsTask = null;
					
					String ELEMENT_ID = "";//敏感id
					
					//,Map rulesMap,
					
					Map<String, SecurityRulesInf> rulesMap = null;
					try {
						rulesMap = this.getRuleMap(colsList, rulesPath);
					} catch (SQLException e1) {
						logger.error("retCode=9969;retMessage=获取敏感信息于算法关系  及创建算法class异常:"+e1.getMessage());
						maskingInfo.setRetCode("9969");
						maskingInfo.setRetMessage("获取敏感信息于算法关系  及创建算法class异常:"+StringUtils.getRetMessage(e1.getMessage(),300));
						return maskingInfo;
					}
					StringBuffer cols = new StringBuffer();
					for(int i=0;i<colsList.size();i++){
						if(i==0){
							cols.append(colsList.get(i).getTableName()).append(".").append(colsList.get(i).getTableOwner())
							.append("[");
						}
						cols.append(colsList.get(i).getColumnName()).append("&");
					}
					
					logger.debug(">>算法>rulesMap===:"+rulesMap+"||脱敏列colsList=:"+cols);
					
					MaskCol maskCol = null;
					for(int i=0;i<colsList.size();i++){
						maskCol = colsList.get(i);
						
					//	tableColumnsTask = (TableColumnsTask)colsList.get(i);
						
						//tableColumnsTask.getColumnName();
						//tableColumnsTask.getSecurityRuleId();
						//ELEMENT_ID = tableColumnsTask.getElementId();//敏感信息ID  ELEMENT_ID
						//colNames.add(tableColumnsTask.getColumnName());
						
						ELEMENT_ID = maskCol.getElementId();//敏感信息ID  ELEMENT_ID
					//	if("15".equals(ELEMENT_ID)||"27".equals(ELEMENT_ID))
					//		continue ;
						colNames.add(maskCol.getColumnName());
						
					//	logger.debug(">>>敏感信息ELEMENT_ID===:"+ELEMENT_ID+"||||脱敏列ColumnName()==:"+maskCol.getColumnName());
						Object obj = null;
						
						SecurityRulesInf securityRulesInf = rulesMap.get(ELEMENT_ID);
						
						String securityRuleId =securityRulesInf.getRuleId();
						
						String description = securityRulesInf.getDescription();
						
						List<SecurityRulesParameter>  securityRulesParameterList = securityRulesParameterMapper.getParameterBySRId(securityRuleId);
						
						try {
							ruleNameClass = securityRulesInf.getSecurityRuleActualName();
							
							//logger.debug(">>ruleNameClass==:"+ruleNameClass);
							ruleClass = ruleNameClass.split("\\.")[0];
							//logger.debug(">>>ruleClass===:"+ruleClass);
							obj = Class.forName(ruleClass).newInstance();
							
							clReader[i] = (JavaClassReaderInterface)obj;
							
							if(null!=description && "OLD".equals(description)){
								//老系统倒过来的算法不增加秘钥跟参数
							}else{

								//String secretkey = ParamUtil.getParamValue("secretkey");
								
								Parameters parameters = parametersMapper.selectParameterByCode("secretkey");
								
								Map objectMap = new HashMap();
								objectMap.put("SECRETKEY16", parameters.getAttribute1());
								
								if(null!=securityRulesParameterList && securityRulesParameterList.size()>=1){
									for(int c=0;c<securityRulesParameterList.size();c++){
										SecurityRulesParameter SecurityRulesParameter = securityRulesParameterList.get(c);
										String type = SecurityRulesParameter.getType();//1下拉；2文本
										
										if("2".equals(type)||"1".equals(type)){
											objectMap.put(SecurityRulesParameter.getParameterName(), SecurityRulesParameter.getParameterValue());
										}
										
									}
								}
								//根据敏感信息配置，设置算法参数
								setEncryptParamObject(ELEMENT_ID,objectMap);
								
								clReader[i].setParam(objectMap);
							
							}
							
						} catch (Exception e) {
							e.printStackTrace();
							logger.error(">>实例化算法异常===:"+rulesMap);
							
							maskingInfo.setRetCode("9973");
							maskingInfo.setRetMessage("实例化算法异常:"+StringUtils.getRetMessage(e.getMessage(),300));
							return maskingInfo;
							
						}
						
					}
					
					
					maskingInfo.setRetCode("0000");
					maskingInfo.setRetMessage("算法获取成功!");
					maskingInfo.setMaskCols(colNames);
					maskingInfo.setClReaders(clReader);
					return maskingInfo;
					
			 }
			 /**
			  * 复合脱敏表
			  * @param rulesPath
			  * @param interfaceUrl
			  * @param ms_table_id
			  * @return
			  * @throws IOException
			  */
			 @SuppressWarnings({ "unused", "unchecked", "rawtypes" })
			public MaskingInfo getRuleAssignsMsTableTask(String rulesPath,String interfaceUrl,String table_id,String configIdMs,String ms_table_id ) throws IOException {
			 
				  
				/* String ruleLoadType = ParamUtil.getParamValue("RULE_LOAD_TYPE");
				 if(null!=ruleLoadType&&"Y".equalsIgnoreCase(ruleLoadType)){
					 return getRuleAssigns2(rulesPath,interfaceUrl,table_id);
				 }*/
				 
				 
				 if(null == rulesPath || "".equals(rulesPath)){
					 logger.error("算法路径获取为空!!用默认的:/usr/tmp/");
					 rulesPath = "/usr/tmp/";
				 }
				 
				 MaskingInfo maskingInfo = new MaskingInfo();
				 
				 SecurityRulesParameterMapper securityRulesParameterMapper = (SecurityRulesParameterMapper) SpringUtil.getBean("securityRulesParameterMapper");//表任务分页表mapper
				 ParametersMapper parametersMapper = (ParametersMapper) SpringUtil.getBean("parametersMapper");//系统参数mapper
				 
				 try {
					createJavaClassReaderInterface(rulesPath,interfaceUrl);
				} catch (Exception e2) {
					logger.error("retCode=9975;retMessage=算法接口类创建异常:"+e2.getMessage());
					
					maskingInfo.setRetCode("9975");
					maskingInfo.setRetMessage("算法接口类创建异常!"+StringUtils.getRetMessage(e2.getMessage(),300));
					return maskingInfo;
				}
				 
					List colNames = new ArrayList();
					
					try {
						
						logger.info("加载算法地址rulesPath=:"+rulesPath);
						
						PathFounder.addFile(rulesPath);
						
						try {
							logger.info("desens-1.0.0-SNAPSHOT.jar path="+rulesPath+"desens-1.0.0-SNAPSHOT.jar");
							File f = new File(rulesPath+"desens-1.0.0-SNAPSHOT.jar");
							PathFounder.addJarFile(f);
						} catch (Exception e) {
							logger.info(e.getMessage());
						}
					} catch (IOException e1) {
						logger.error("retCode=9974;retMessage=加载算法目录异常:"+e1.getMessage());
						maskingInfo.setRetCode("9974");
						maskingInfo.setRetMessage("加载算法目录异常:"+StringUtils.getRetMessage(e1.getMessage(),300));
						return maskingInfo;
					}
					
					List<MaskCol> colsList = null;
					
					colsList = this.getMaskMsCols( table_id,ms_table_id, rulesPath);//获取脱敏列信息
					
					JavaClassReaderInterface[] clReader= new JavaClassReaderInterface[colsList.size()];

					String colName = "";//脱敏列名
					String ruleClass = "";//算法名
					String ruleNameClass = "";
					//TableColumnsTask tableColumnsTask = null;
					
					String ELEMENT_ID = "";//敏感id
					
					//,Map rulesMap,
					
					Map<String, SecurityRulesInf> rulesMap = null;
					try {
						rulesMap = this.getRuleMap(colsList, rulesPath);
					} catch (SQLException e1) {
						logger.error("retCode=9969;retMessage=获取敏感信息于算法关系  及创建算法class异常:"+e1.getMessage());
						maskingInfo.setRetCode("9969");
						maskingInfo.setRetMessage("获取敏感信息于算法关系  及创建算法class异常:"+StringUtils.getRetMessage(e1.getMessage(),300));
						return maskingInfo;
					}
					StringBuffer cols = new StringBuffer();
					for(int i=0;i<colsList.size();i++){
						if(i==0){
							cols.append(colsList.get(i).getTableName()).append(".").append(colsList.get(i).getTableOwner())
							.append("[");
						}
						cols.append(colsList.get(i).getColumnName()).append("&");
					}
					
					logger.debug(">>算法>rulesMap===:"+rulesMap+"||脱敏列colsList=:"+cols);
					
					MaskCol maskCol = null;
					for(int i=0;i<colsList.size();i++){
						maskCol = colsList.get(i);
						
					//	tableColumnsTask = (TableColumnsTask)colsList.get(i);
						
						//tableColumnsTask.getColumnName();
						//tableColumnsTask.getSecurityRuleId();
						//ELEMENT_ID = tableColumnsTask.getElementId();//敏感信息ID  ELEMENT_ID
						//colNames.add(tableColumnsTask.getColumnName());
						
						ELEMENT_ID = maskCol.getElementId();//敏感信息ID  ELEMENT_ID
					//	if("15".equals(ELEMENT_ID)||"27".equals(ELEMENT_ID))
					//		continue ;
						colNames.add(maskCol.getColumnName());
						
					//	logger.debug(">>>敏感信息ELEMENT_ID===:"+ELEMENT_ID+"||||脱敏列ColumnName()==:"+maskCol.getColumnName());
						Object obj = null;
						
						SecurityRulesInf securityRulesInf = rulesMap.get(ELEMENT_ID);
						
						String securityRuleId =securityRulesInf.getRuleId();
						
						String description = securityRulesInf.getDescription();
						
						List<SecurityRulesParameter>  securityRulesParameterList = securityRulesParameterMapper.getParameterBySRId(securityRuleId);
						
						try {
							ruleNameClass = securityRulesInf.getSecurityRuleActualName();
							
							//logger.debug(">>ruleNameClass==:"+ruleNameClass);
							ruleClass = ruleNameClass.split("\\.")[0];
							//logger.debug(">>>ruleClass===:"+ruleClass);
							obj = Class.forName(ruleClass).newInstance();
							
							clReader[i] = (JavaClassReaderInterface)obj;
							
							if(null!=description && "OLD".equals(description)){
								//老系统倒过来的算法不增加秘钥跟参数
							}else{

								//String secretkey = ParamUtil.getParamValue("secretkey");
								
								Parameters parameters = parametersMapper.selectParameterByCode("secretkey");
								
								Map objectMap = new HashMap();
								objectMap.put("SECRETKEY16", parameters.getAttribute1());
								
								if(null!=securityRulesParameterList && securityRulesParameterList.size()>=1){
									for(int c=0;c<securityRulesParameterList.size();c++){
										SecurityRulesParameter SecurityRulesParameter = securityRulesParameterList.get(c);
										String type = SecurityRulesParameter.getType();//1下拉；2文本
										
										if("2".equals(type)||"1".equals(type)){
											objectMap.put(SecurityRulesParameter.getParameterName(), SecurityRulesParameter.getParameterValue());
										}
										
									}
								}
								//根据敏感信息配置，设置算法参数
								setEncryptParamObject(ELEMENT_ID,objectMap);
								
								clReader[i].setParam(objectMap);
							
							}
							
						} catch (Exception e) {
							e.printStackTrace();
							logger.error(">>实例化算法异常===:"+rulesMap);
							
							maskingInfo.setRetCode("9973");
							maskingInfo.setRetMessage("实例化算法异常:"+StringUtils.getRetMessage(e.getMessage(),300));
							return maskingInfo;
							
						}
						
					}
					
					
					maskingInfo.setRetCode("0000");
					maskingInfo.setRetMessage("算法获取成功!");
					maskingInfo.setMaskCols(colNames);
					maskingInfo.setClReaders(clReader);
					return maskingInfo;
					
			 }
		 @SuppressWarnings({ "unchecked", "rawtypes" })
		private void setEncryptParamObject(String elementId, Map objectMap) {

			 try {
				 ElementSearchDetailsMapper elementSearchDetailsMapper = (ElementSearchDetailsMapper) SpringUtil.getBean("elementSearchDetailsMapper");
				 ElementSearchDetails elementSearchDetails = elementSearchDetailsMapper.selectByPrimaryKey(elementId);
				 if(null!=elementSearchDetails){
					 if("Y".equalsIgnoreCase(elementSearchDetails.getAttribute4())){
						 objectMap.put("ALGORITHM", elementSearchDetails.getAttribute5());
					 }
				 }
			} catch (Exception e) {
				//e.printStackTrace();
				logger.info(e.getMessage());
			}
			 
		}

@SuppressWarnings({ "rawtypes", "unchecked", "unused" })
public MaskingInfo getRuleAssigns_fl(String rulesPath,String interfaceUrl,String table_id ) throws IOException {
			 
					 
			 MaskingInfo maskingInfo = new MaskingInfo();
			 
			 SecurityRulesParameterMapper securityRulesParameterMapper = (SecurityRulesParameterMapper) SpringUtil.getBean("securityRulesParameterMapper");//表任务分页表mapper
			 TableColumnsTaskMapper tableColumnsTaskDm=(TableColumnsTaskMapper) SpringUtil.getBean("tableColumnsTaskMapper");
			 SecurityRulesMapper securityRulesMapper = (SecurityRulesMapper) SpringUtil.getBean("securityRulesMapper");
			 try {
				 
				createJavaClassReaderInterface(rulesPath,interfaceUrl);
			} catch (Exception e2) {
				logger.error("retCode=9975;retMessage=算法接口类创建异常:"+e2.getMessage());
				
				maskingInfo.setRetCode("9975");
				maskingInfo.setRetMessage("算法接口类创建异常!"+e2.getMessage());
				return maskingInfo;
			}
			 
				List colNames = new ArrayList();
				
				try {
					PathFounder.addFile(rulesPath);
				} catch (IOException e1) {
					logger.error("retCode=9974;retMessage=加载算法目录异常:"+e1.getMessage());
					maskingInfo.setRetCode("9974");
					maskingInfo.setRetMessage("加载算法目录异常:"+e1.getMessage());
					return maskingInfo;
				}
				
				
				List<MaskCol> colsList = null;
				
				//colsList = this.getMaskCols( table_id, rulesPath);//获取脱敏列信息
				
				colsList = tableColumnsTaskDm.getMaskColsFl(table_id);
				
				JavaClassReaderInterface[] clReader= new JavaClassReaderInterface[colsList.size()];

				String colName = "";//脱敏列名
				String ruleClass = "";//算法名
				String ruleNameClass = "";
				//TableColumnsTask tableColumnsTask = null;
				
				String ELEMENT_ID = "";//敏感id
				
				//,Map rulesMap,
				
				Map<String, SecurityRulesInf> rulesMap = null;
				try {
					rulesMap = this.getRuleMap(colsList, rulesPath);
				} catch (SQLException e1) {
	
					logger.debug(e1.getMessage());
					//e1.printStackTrace();
				}
				StringBuffer cols = new StringBuffer();
				for(int i=0;i<colsList.size();i++){
					if(i==0){
						cols.append(colsList.get(i).getTableName()).append(".").append(colsList.get(i).getTableOwner())
						.append("[");
					}
					cols.append(colsList.get(i).getColumnName()).append("&");
				}
				
				logger.debug(">>算法>rulesMap===:"+rulesMap+"||脱敏列colsList=:"+cols);
				
				MaskCol maskCol = null;
				
				 List<SecurityRulesInf> sfList = new ArrayList<SecurityRulesInf>();
				 for(int i=0;i<colsList.size();i++){
					 maskCol = colsList.get(i);
					 String securityRuleId = maskCol.getSecurityRuleId();
					 SecurityRulesInf srf = securityRulesMapper.querySecurityRulesInfById(securityRuleId);
//					 ruleFactory.createRuleOne(srf);
					
					 sfList.add(srf);
				 }
				 
				 try {
					createRules(rulesPath, sfList);
				} catch (SQLException e1) {
					e1.printStackTrace();
				}
				
				for(int i=0;i<colsList.size();i++){
					maskCol = colsList.get(i);
					
					//ELEMENT_ID = maskCol.getElementId();//敏感信息ID  ELEMENT_ID
					colNames.add(maskCol.getColumnName());
					
				//	logger.debug(">>>敏感信息ELEMENT_ID===:"+ELEMENT_ID+"||||脱敏列ColumnName()==:"+maskCol.getColumnName());
					Object obj = null;
					
//					SecurityRulesInf securityRulesInf = rulesMap.get(ELEMENT_ID);
					SecurityRulesInf securityRulesInf = sfList.get(i);
					
					String securityRuleId =securityRulesInf.getRuleId();
					
					String description = securityRulesInf.getDescription();
					
					
					List<SecurityRulesParameter>  securityRulesParameterList = securityRulesParameterMapper.getParameterBySRId(securityRuleId);
					
					
					try {
						ruleNameClass = securityRulesInf.getSecurityRuleActualName();
						
						//logger.debug(">>ruleNameClass==:"+ruleNameClass);
						ruleClass = ruleNameClass.split("\\.")[0];
						//logger.debug(">>>ruleClass===:"+ruleClass);
						obj = Class.forName(ruleClass).newInstance();
						
						clReader[i] = (JavaClassReaderInterface)obj;
						
						if(null!=description && "OLD".equals(description)){
							//老系统倒过来的算法不增加秘钥跟参数
						}else{

							String secretkey = ParamUtil.getParamValue("secretkey");
							
							Map objectMap = new HashMap();
							objectMap.put("SECRETKEY16", secretkey);
							
							if(null!=securityRulesParameterList && securityRulesParameterList.size()>=1){
								for(int c=0;c<securityRulesParameterList.size();c++){
									SecurityRulesParameter SecurityRulesParameter = securityRulesParameterList.get(c);
									String type = SecurityRulesParameter.getType();//1下拉；2文本
									
									if("2".equals(type)||"1".equals(type)){
										objectMap.put(SecurityRulesParameter.getParameterName(), SecurityRulesParameter.getParameterValue());
									}
									
								}
							}
							
							clReader[i].setParam(objectMap);
						
						}
						
					} catch (Exception e) {
						e.printStackTrace();
						logger.error(">>实例化算法异常===:"+rulesMap);
						
						maskingInfo.setRetCode("9973");
						maskingInfo.setRetMessage("实例化算法异常:"+e.getMessage());
						return maskingInfo;
						
					}
					
				}
				
				
				maskingInfo.setRetCode("0000");
				maskingInfo.setRetMessage("算法获取成功!");
				maskingInfo.setMaskCols(colNames);
				maskingInfo.setClReaders(clReader);
				return maskingInfo;
				
		 }
		 
		 @SuppressWarnings({ "static-access", "unchecked", "rawtypes" })
		public MaskingInfo _getRuleAssigns_fl(String rulesPath,String interfaceUrl,String table_id ) throws IOException {
			 
			 MaskingInfo maskingInfo = new MaskingInfo();
			 List<MaskCol> colsList = null;
			 String ruleClass = "";//算法名
			 String ruleNameClass = "";
			 List colNames = new ArrayList();
			 
			 SecurityRulesParameterMapper securityRulesParameterMapper = (SecurityRulesParameterMapper) SpringUtil.getBean("securityRulesParameterMapper");//表任务分页表mapper
			 SecurityRulesMapper securityRulesMapper = (SecurityRulesMapper) SpringUtil.getBean("securityRulesMapper");
			 TableColumnsTaskMapper tableColumnsTaskDm=(TableColumnsTaskMapper) SpringUtil.getBean("tableColumnsTaskMapper");
				
			 colsList = tableColumnsTaskDm.getMaskColsFl(table_id);//this.getMaskCols( table_id, rulesPath);//获取脱敏列信息
				
			 JavaClassReaderInterface[] clReader= new JavaClassReaderInterface[colsList.size()];
			 MaskCol maskCol = null;
			 
//			 List<SecurityRulesInf> sfList = new ArrayList<SecurityRulesInf>();
			 for(int i=0;i<colsList.size();i++){
				 maskCol = colsList.get(i);
				 String securityRuleId = maskCol.getSecurityRuleId();
				 SecurityRulesInf srf = securityRulesMapper.querySecurityRulesInfById(securityRuleId);
				 ruleFactory.createRuleOne(srf);
				 
//				 sfList.add(srf);
			 }
				
				for(int i=0;i<colsList.size();i++){
					maskCol = colsList.get(i);
					colNames.add(maskCol.getColumnName());
					String securityRuleId = maskCol.getSecurityRuleId();
				//	logger.debug(">>>敏感信息ELEMENT_ID===:"+ELEMENT_ID+"||||脱敏列ColumnName()==:"+maskCol.getColumnName());
					Object obj = null;
					
//					SecurityRulesInf securityRulesInf = rulesMap.get(ELEMENT_ID);
//					String securityRuleId =securityRulesInf.getRuleId();
					SecurityRules securityRules = securityRulesMapper.selectByPrimaryKey(securityRuleId);
					
					String description = securityRules.getDescription();
					
					
					List<SecurityRulesParameter>  securityRulesParameterList = securityRulesParameterMapper.getParameterBySRId(securityRuleId);
					
					
					try {
						ruleNameClass = securityRules.getSecurityRuleActualName();
						
						//logger.debug(">>ruleNameClass==:"+ruleNameClass);
						ruleClass = ruleNameClass.split("\\.")[0];
						//logger.debug(">>>ruleClass===:"+ruleClass);
//						obj = Class.forName(ruleClass).newInstance();
						 obj = ruleFactory.loadClassByName(ruleClass);
						
						clReader[i] = (JavaClassReaderInterface)obj;
						
						if(null!=description && "OLD".equals(description)){
							//老系统倒过来的算法不增加秘钥跟参数
						}else{

							String secretkey = ParamUtil.getParamValue("secretkey");
							
							Map objectMap = new HashMap();
							objectMap.put("SECRETKEY16", secretkey);
							
							if(null!=securityRulesParameterList && securityRulesParameterList.size()>=1){
								for(int c=0;c<securityRulesParameterList.size();c++){
									SecurityRulesParameter SecurityRulesParameter = securityRulesParameterList.get(c);
									String type = SecurityRulesParameter.getType();//1下拉；2文本
									
									if("2".equals(type)||"1".equals(type)){
										objectMap.put(SecurityRulesParameter.getParameterName(), SecurityRulesParameter.getParameterValue());
									}
									
								}
							}
							
							clReader[i].setParam(objectMap);
						
						}
						
					} catch (Exception e) {
						e.printStackTrace();
						logger.error(">>实例化算法异常===:"+e.getMessage());
						
						maskingInfo.setRetCode("9973");
						maskingInfo.setRetMessage("实例化算法异常:"+e.getMessage());
						return maskingInfo;
						
					}
					
				}
				
				maskingInfo.setRetCode("0000");
				maskingInfo.setRetMessage("算法获取成功!");
				maskingInfo.setMaskCols(colNames);
				maskingInfo.setClReaders(clReader);
				return maskingInfo;
				
		 }
		 

		 @SuppressWarnings({ "rawtypes", "unused", "unchecked" })
		public MaskingInfo getRuleAssigns2(String rulesPath,String interfaceUrl,String table_id ) throws IOException {
			 
			 MaskingInfo maskingInfo = new MaskingInfo();
			 
			 SecurityRulesParameterMapper securityRulesParameterMapper = (SecurityRulesParameterMapper) SpringUtil.getBean("securityRulesParameterMapper");//表任务分页表mapper
			 
			 
				List colNames = new ArrayList();
				
				List<MaskCol> colsList = null;
				
				colsList = this.getMaskCols( table_id, rulesPath);//获取脱敏列信息
				
				
				JavaClassReaderInterface[] clReader= new JavaClassReaderInterface[colsList.size()];

				String colName = "";//脱敏列名
				String ruleClass = "";//算法名
				String ruleNameClass = "";
				//TableColumnsTask tableColumnsTask = null;
				
				String ELEMENT_ID = "";//敏感id
				
				//,Map rulesMap,
				
				Map<String, SecurityRulesInf> rulesMap = null;
				try {
					rulesMap = this.getRuleMap2(colsList, rulesPath);
				} catch (SQLException e1) {
					
					e1.printStackTrace();
				}
				StringBuffer cols = new StringBuffer();
				for(int i=0;i<colsList.size();i++){
					if(i==0){
						cols.append(colsList.get(i).getTableName()).append(".").append(colsList.get(i).getTableOwner())
						.append("[");
					}
					cols.append(colsList.get(i).getColumnName()).append("&");
				}
				
				logger.debug(">>算法>rulesMap===:"+rulesMap+"||脱敏列colsList=:"+cols);
				
				
				MaskCol maskCol = null;
				for(int i=0;i<colsList.size();i++){
					maskCol = colsList.get(i);
					
				//	tableColumnsTask = (TableColumnsTask)colsList.get(i);
					
					//tableColumnsTask.getColumnName();
					//tableColumnsTask.getSecurityRuleId();
					//ELEMENT_ID = tableColumnsTask.getElementId();//敏感信息ID  ELEMENT_ID
					//colNames.add(tableColumnsTask.getColumnName());
					
					ELEMENT_ID = maskCol.getElementId();//敏感信息ID  ELEMENT_ID
					colNames.add(maskCol.getColumnName());
					
				//	logger.debug(">>>敏感信息ELEMENT_ID===:"+ELEMENT_ID+"||||脱敏列ColumnName()==:"+maskCol.getColumnName());
					Object obj = null;
					
					SecurityRulesInf securityRulesInf = rulesMap.get(ELEMENT_ID);
					
					String securityRuleId =securityRulesInf.getRuleId();
					
					String description = securityRulesInf.getDescription();
					
					List<SecurityRulesParameter>  securityRulesParameterList = securityRulesParameterMapper.getParameterBySRId(securityRuleId);
					
					try {
						ruleNameClass = securityRulesInf.getSecurityRuleActualName();
						
						//logger.debug(">>ruleNameClass==:"+ruleNameClass);
						ruleClass = ruleNameClass.split("\\.")[0];
						//logger.debug(">>>ruleClass===:"+ruleClass);
						 obj = ruleFactory.loadClassByName(ruleClass);
						
						clReader[i] = (JavaClassReaderInterface)obj;
						
						if(null!=description && "OLD".equals(description)){
							//老系统倒过来的算法不增加秘钥跟参数
						}else{

							String secretkey = ParamUtil.getParamValue("secretkey");
							
							Map objectMap = new HashMap();
							objectMap.put("SECRETKEY16", secretkey);
							
							if(null!=securityRulesParameterList && securityRulesParameterList.size()>=1){
								for(int c=0;c<securityRulesParameterList.size();c++){
									SecurityRulesParameter SecurityRulesParameter = securityRulesParameterList.get(c);
									String type = SecurityRulesParameter.getType();//1下拉；2文本
									
									if("2".equals(type)||"1".equals(type)){
										objectMap.put(SecurityRulesParameter.getParameterName(), SecurityRulesParameter.getParameterValue());
									}
									
								}
							}
							
							clReader[i].setParam(objectMap);
						
						}
						
					} catch (Exception e) {
						e.printStackTrace();
						logger.error(">>实例化算法异常===:"+rulesMap);
						
						maskingInfo.setRetCode("9973");
						maskingInfo.setRetMessage("实例化算法异常:"+e.getMessage());
						return maskingInfo;
						
					}
					
				}
				
				
				maskingInfo.setRetCode("0000");
				maskingInfo.setRetMessage("算法获取成功!");
				maskingInfo.setMaskCols(colNames);
				maskingInfo.setClReaders(clReader);
				return maskingInfo;
				
		 }
		 
	
		 /**
		  * 创建接口类
		  * @param rulesPath
		 * @throws IOException 
		  */
		 void createJavaClassReaderInterface(String rulesPath,String interfaceUrl) throws Exception{
			 
			 File temp = new File(rulesPath+"beans/");
			 temp.mkdirs();
			 String classInterfaceEntryPath = new StringBuilder().append(interfaceUrl).append("JavaClassReaderInterface.class").toString();
			 //复制接口
			 FileUtils.moveFile(classInterfaceEntryPath, new StringBuilder().append(rulesPath).append("beans/JavaClassReaderInterface.class").toString());
			 String arrayInterfaceEntryPath = new StringBuilder().append(interfaceUrl).append("JavaClassReaderArrayInterface.class").toString();
			 //复制接口数组
			 FileUtils.moveFile(arrayInterfaceEntryPath, new StringBuilder().append(rulesPath).append("beans/JavaClassReaderArrayInterface.class").toString());
			 String lib_url = interfaceUrl.replace("/classes/beans/","/lib/");
			String desensEntryPath = new StringBuilder().append(lib_url).append("desens-1.0.0-SNAPSHOT.jar").toString();
			 //复制用于加解密的jar
			 FileUtils.moveFile(desensEntryPath, new StringBuilder().append(
						rulesPath).append(
						"desens-1.0.0-SNAPSHOT.jar").toString());

		 }
		 
		 
		 @SuppressWarnings("unused")
		void test() throws SQLException, IOException{

			 String rulesPath = "D:\\work\\test\\";
			 String interfaceUrl =rulesPath;
			 String table_id = "";
			 Connection con = null;
			 Helper helper = new Helper();
			 
			// String rulesPath,String interfaceUrl,String table_id,Connection con
			 
			 MaskingInfo MaskingInfo = helper.getRuleAssigns(rulesPath,interfaceUrl,table_id);
			 
				JavaClassReaderInterface[] clReader = (JavaClassReaderInterface[])MaskingInfo.getClReaders();
				
				try {
					logger.debug(clReader[0].encrypt("北京市"));
				} catch (Exception e) {
					
					e.printStackTrace();
				}
		 }
		 
		 
		 /**
		  * 获取文件名们
		  * @param sourceTargetDef
		  * @return
		 * @throws Exception 
		  */
		 public List<String> getFiles(SourceTargetDef sourceTargetDef) throws Exception{
			 String filePath = sourceTargetDef.getFilePath();
			 String fileHeader = sourceTargetDef.getFileHeader();
			 String fileSuffix = sourceTargetDef.getFileSuffix();
			 
			 if(sourceTargetDef.getMediaType().equals("SFTP")){
				 return FileUtils.getSftpfileNameListByPath(sourceTargetDef,filePath,fileHeader,fileSuffix);
			 }else{
				 return FileUtils.getfileNameListByPath(filePath,fileHeader,fileSuffix);	 
			 }
			 
		 }

		/**
		 * 通过文件名获取列名
		 * @param fileName
		 * @param sourceTargetDef
		 * @return
		 * @throws Exception
		 */
		 @SuppressWarnings({ "rawtypes", "unchecked", "unused" })
		public List<String> getColsByFile(String fileName,SourceTargetDef sourceTargetDef) throws Exception{
			 String fileUrl = sourceTargetDef.getFilePath();
			 String fileHeader = sourceTargetDef.getFileHeader();
			 String filePath = fileUrl+fileName;
			 String strFileCharacter = sourceTargetDef.getFileCharset();
			 
			 String splitTag = sourceTargetDef.getFileSeparator();
			 
			 splitTag = FileUtils.getFileSeparator(splitTag);
			 
			 List<String> list = new ArrayList();
			 
			 if(fileHeader.equals("Y")){// Y:有头文件
				 fileName = fileName+".header";
			 }
			 
			 Map<String,String> colMap = null;
			 String fileSuffix = fileName.substring(fileName.lastIndexOf(".") + 1);  
			//读取excel文件信息
			if(fileSuffix.toLowerCase().equals("xls")||fileSuffix.toLowerCase().equals(".xls")){
				colMap = ExcelUtil.getFristMapByFileExcelToName2003(fileName, strFileCharacter, splitTag, fileSuffix);
			}else if(fileSuffix.toLowerCase().equals("xlsx")||fileSuffix.toLowerCase().equals(".xlsx")){
				colMap = ExcelUtil.getFristMapByFileExcelToName2007A(fileName,strFileCharacter,splitTag,fileSuffix);
				
			}else{
				colMap = FileUtils.getFristMapByFile(fileName,strFileCharacter,splitTag);
			}
				  
				  
			  if(fileHeader.equals("Y") || fileHeader.equals("N")){// Y:有头文件 N无头文件有列名
				  
				  
				  for (Map.Entry<String,String> entry : colMap.entrySet()) {  
					     
					  list.add(entry.getValue());
					  
						//cols.append(entry.getKey()).append(",");
						     
						   }  
				  
			  }else  if(fileHeader.equals("T")){// T:无头文件无列名
				  
				  int i =0;
				  for (Map.Entry<String,String> entry : colMap.entrySet()) {  
					     ++i;
					  list.add("NAME"+i);
					  
						//cols.append(entry.getKey()).append(",");
						     
						   }  
			  }
			  
			 return list;
		 }
		 
		 
		 /**
			 * 通过文件名获取列名
			 * @param fileName
			 * @param sourceTargetDef
			 * @return
			 * @throws Exception
			 */
			 @SuppressWarnings({ "rawtypes", "unchecked", "unused" })
			public List<String> getSftpColsByFile(String fileName,SourceTargetDef sourceTargetDef) throws Exception{
				 String fileUrl = sourceTargetDef.getFilePath();
				 String fileHeader = sourceTargetDef.getFileHeader();
				 String filePath = fileUrl+fileName;
				 String strFileCharacter = sourceTargetDef.getFileCharset();
				 
				 String splitTag = sourceTargetDef.getFileSeparator();
				 
				 splitTag = FileUtils.getFileSeparator(splitTag);
				 
				 List<String> list = new ArrayList();
				 
				 if(fileHeader.equals("Y")){// Y:有头文件
					 fileName = fileName+".header";
				 }
				 
				 Map<String,String> colMap = null;
				 String fileSuffix = fileName.substring(fileName.lastIndexOf(".") + 1);  
				//读取excel文件信息


				 SftpFileUtil SftpFileUtil = new SftpFileUtil();
				 SftpFile sftpFileNew = null;
					InputStream header_is = null;
					InputStream is = null;
					try {
						sftpFileNew = SftpFileUtil.getSftpFile(SftpFileUtil.setSftpFile(sourceTargetDef));
						
						if(fileHeader.equals("Y")){
							logger.info( ">>remotePath_fileName==:"+fileName);
							
							 header_is = SftpFileUtil.getIsByReadFile(sftpFileNew,fileName);
							colMap = SftpFileUtil.getFristMapByIsAndSftpFile(header_is,strFileCharacter,splitTag);		
						}else if(fileHeader.equals("T")){
							
							//colMap = SftpFileUtils.getFristMapBySftpFile(is,strFileCharacter,splitTag);	
							 is = SftpFileUtil.getIsByReadFile(sftpFileNew, fileName);
							colMap = SftpFileUtil.getFristMapByIsAndSftpFile(is,strFileCharacter,splitTag);	
						}else if(fileHeader.equals("N")){
							 is = SftpFileUtil.getIsByReadFile(sftpFileNew, fileName);
							colMap = SftpFileUtil.getFristMapByIsAndSftpFile(is,strFileCharacter,splitTag);	
						}
					}catch(Exception e){
						e.printStackTrace();
					}finally{
						SftpFileUtil.closeChannel(sftpFileNew);
					}
				 
					  
				  if(fileHeader.equals("Y") || fileHeader.equals("N")){// Y:有头文件 N无头文件有列名
					  
					  
					  for (Map.Entry<String,String> entry : colMap.entrySet()) {  
						     
						  list.add(entry.getValue());
						  
							//cols.append(entry.getKey()).append(",");
							     
							   }  
					  
				  }else  if(fileHeader.equals("T")){// T:无头文件无列名
					  
					  int i =0;
					  for (Map.Entry<String,String> entry : colMap.entrySet()) {  
						     ++i;
						  list.add("NAME"+i);
						  
							//cols.append(entry.getKey()).append(",");
							     
							   }  
				  }
				  
				 return list;
			 }
			 
		 
		 /**
		  * 样本获取文件内容
		  * @param fileName  文件名
		  * @param cols  列名们
		  * @param fileFrontLength  前多少条数据
		  * @param sourceTargetDef  文件源
		  * @return
		  * @throws Exception
		  */
		 @SuppressWarnings({ "rawtypes", "unchecked", "unused" })
		public List<Map> getSftpFileData(String fileName,String cols,long fileFrontLength,SourceTargetDef sourceTargetDef) throws Exception{
			 
			 String fileUrl= sourceTargetDef.getFilePath();
			 String strFileCharacter=sourceTargetDef.getFileCharset();
			 String splitTag=sourceTargetDef.getFileSeparator();
			 String fileHeader=sourceTargetDef.getFileHeader();
			 String fileSuffix=sourceTargetDef.getFileSuffix();
			// String filePath = fileUrl+fileName;
			 
			 List<Map> list = new ArrayList();
			 
			 splitTag = FileUtils.getFileSeparator(splitTag);
		//	 splitTag = splitTag.replace("|","\\|");
			 
			 
			 SftpFile sftpFile = new SftpFile();
				
				
				try {
					
					StringEncrypter stringEncrypter = new StringEncrypter("DESede");
					
					
					sftpFile.setHost(sourceTargetDef.getIpAddress());
					sftpFile.setPasswd(stringEncrypter.decrypt(sourceTargetDef.getDatabasePassword()));
					sftpFile.setPort(sourceTargetDef.getPortNumber());
					sftpFile.setUser(sourceTargetDef.getDatabaseUser());
				//	 sftpFile = SftpFileUtil.getSftpFile(sftpFile);//获取channel
					 
				//	sourceDataList = FileUtils.getListMapByFile(this.tableName,this.scanCount,this.character,this.splitTag,this.fileHeader,this.fileSuffix);
					
					 List<Map> oldList = SftpFileUtil.getSftpFileScanData(sftpFile, strFileCharacter, splitTag, fileHeader, fileSuffix, fileName, fileFrontLength);
				
			 
			/* List<Map> oldList = FileUtils.getListMapByFile( fileName, fileFrontLength, strFileCharacter
						, splitTag, fileHeader, fileSuffix);*/
			
			 if(null==oldList || oldList.size()<=0){
				 return null;
			 }
			 
			 
			 logger.info(">>cols=:"+cols);
			 
			 String[] colss = cols.split(","); 
			 
			 
			 
			 Map oldMap = new LinkedHashMap();
			 Map newMap =null;
			 for(int i=0;i<oldList.size();i++){
				// logger.info(">>oldList.get("+i+")==:"+oldList.get(i));
				 oldMap = oldList.get(i);
				 
				  newMap = new  LinkedHashMap();
				 for(int j=0;j<colss.length;j++){
					 newMap.put(colss[j], oldMap.get(colss[j]));
				 }
				 list.add(newMap);
				 
			 }
			 return list;	
				}catch(Exception e){
					e.printStackTrace();
				}finally{
					//SftpFileUtil.closeChannel(sftpFile);
				}
			 
				 return null;	
		 }
		
				
				
				
		 /**
		  * 样本获取文件内容
		  * @param fileName  文件名
		  * @param cols  列名们
		  * @param fileFrontLength  前多少条数据
		  * @param sourceTargetDef  文件源
		  * @return
		  * @throws Exception
		  */
		 @SuppressWarnings({ "rawtypes", "unchecked", "unused" })
		public List<Map> getFileData(String fileName,String cols,long fileFrontLength,SourceTargetDef sourceTargetDef) throws Exception{
			 
			 String fileUrl= sourceTargetDef.getFilePath();
			 String strFileCharacter=sourceTargetDef.getFileCharset();
			 String splitTag=sourceTargetDef.getFileSeparator();
			 String fileHeader=sourceTargetDef.getFileHeader();
			 String fileSuffix=sourceTargetDef.getFileSuffix();
			// String filePath = fileUrl+fileName;
			 
			 List<Map> list = new ArrayList();
			 
			 splitTag = FileUtils.getFileSeparator(splitTag);
		//	 splitTag = splitTag.replace("|","\\|");
			 
			 List<Map> oldList =null;
			 
					oldList	= FileUtils.getListMapByFile( fileName, fileFrontLength, strFileCharacter
							, splitTag, fileHeader, fileSuffix);
			
			 if(null==oldList || oldList.size()<=0){
				 return null;
			 }
			 
			 String[] colss = cols.split(","); 
			 
			 Map oldMap = new LinkedHashMap();
			 Map newMap =null;
			 for(int i=0;i<oldList.size();i++){
				 oldMap = oldList.get(i);
				 
				  newMap = new  LinkedHashMap();
				 for(int j=0;j<colss.length;j++){
					 
			//		 logger.info(colss[j]+"==:"+oldMap.get(colss[j]));
					 
					// newMap.put(colss[j], oldMap.get(colss[j]));
					// logger.info("oldMap=:"+oldMap.toString());
					 //logger.info("colss[j]=:"+colss[j]);
					 String newStr = oldMap.get(colss[j].toLowerCase())==null?(String)oldMap.get(colss[j].toUpperCase()):(String)oldMap.get(colss[j].toLowerCase());
					 
					 newStr = (null!= newStr && !"".equals(newStr))?newStr.replace("<","&lt;").replace(">", "&gt;"):"";
					 
					 newMap.put(colss[j],newStr );
					/* &lt;     <       小于号
					 &gt;     >       大于号
					 &amp;    &       和
					 &apos;   '       单引号
					 &quot;   "       双引号
*/				 }
				 
				// logger.info("newMap.ToS=:"+newMap.toString());
				 list.add(newMap);
				 
			 }
			 
			 return list;	 
		 }
public List<Map> getJSONFileData(String fileName,String cols,long fileFrontLength,SourceTargetDef sourceTargetDef) throws Exception{
			 
			 String fileUrl= sourceTargetDef.getFilePath();
			 String strFileCharacter=sourceTargetDef.getFileCharset();
			 String splitTag=sourceTargetDef.getFileSeparator();
			 String fileHeader=sourceTargetDef.getFileHeader();
			 String fileSuffix=sourceTargetDef.getFileSuffix();
			 
			 List<Map> list = new ArrayList();
			 
			 splitTag = FileUtils.getFileSeparator(splitTag);
			 
			 List<Map> oldList = FileUtils.getListMapByFile( fileName, fileFrontLength, strFileCharacter
							, splitTag, fileHeader, fileSuffix);
			
			 if(null==oldList || oldList.size()<=0){
				 return null;
			 }
			 
			 List<String> colss=Arrays.asList(cols.split(","));
			 
			 for(int i=0;i<oldList.size();i++){
				 Map newMap =new LinkedHashMap();
					 JSONUtils.recursionJSON(oldList.get(i), newMap,"");
					 //去除非敏感字段
					 Iterator<String> iter = newMap.keySet().iterator();
				        while(iter.hasNext()){
				            String key = iter.next();
				            if(!colss.contains(key)){
				                iter.remove();
				            }
				        }
				        if(newMap.size()>0) 
						 list.add(newMap);  
					 }
			 return list;	 
		 }
public List<Map> getDumpFileData(String scanTaskId,SourceTargetDef sourceTargetDef, String owner,
			String tableName, String colName) throws Exception {
		OracleDumpUtils dumpUtils = new OracleDumpUtils();
		RandomAccessFile raf = new RandomAccessFile(owner, "r");
		ScanOracleDumpTableMapper dumpMapper = (ScanOracleDumpTableMapper) SpringUtil
				.getBean("scanOracleDumpTableMapper");
		ScanOracleDumpTable dumpTable = dumpMapper.getDumpTableByScanIdAndTableName(scanTaskId, tableName);
		String createSql = dumpTable.getCreatTableSql();
		List<String> columNameList = dumpUtils.getColumNames(createSql);
		List<OracleFieldType> fieldTypeList = dumpUtils.getColumTypes(createSql);
		String charsetName = sourceTargetDef.getFileCharset();
		long dataStartIndex = dumpTable.getStartDataIndex();
		List<Map> list = new ArrayList();
		List<Map<String, String>> oldList = dumpUtils.readRangeTableDatas(raf, columNameList, fieldTypeList,
				charsetName, tableName, dataStartIndex, 10);

		if (null == oldList || oldList.size() <= 0) {
			return null;
		}
		for (int i = 0; i < oldList.size(); i++) {
			Map newMap = new LinkedHashMap();
			newMap.put(colName, oldList.get(i).get(colName));

			list.add(newMap);
		}
		return list;
	}
		 public static void main(String[] arg) throws SQLException, IOException{
			 
		 }
		 
		 /**
		  * 获取脱敏列
		  * @param table_id
		  * @param con
		  * @param rulePath
		  * @return
		  * @throws SQLException
		  */
		public List<MaskCol> getMaskCols(String table_id,String rulePath) {
			
			/*List list = new ArrayList();
			String template_id = null;//模版id
			StringBuffer getMaskColsSql = new StringBuffer();
			StringBuffer element_ids = new StringBuffer();
			getMaskColsSql.append("SELECT TABS.TABLE_OWNER,TABS.TABLE_NAME,TABS.TARGET_TABLE_OWNER,TABS.TARGET_TABLE_NAME");
			getMaskColsSql.append(",COLS.COLUMN_NAME,TASK.TEMPLATE_ID,");
			getMaskColsSql.append("COLS.ELEMENT_ID,COLS.SECURITY_RULE_ID");
			getMaskColsSql.append(" FROM HD_TABLE_COLUMNS_TASK COLS,HD_TASK TASK,HD_TABLE_TASK TABS ");
			getMaskColsSql.append("WHERE COLS.TABLE_ID=TABS.TABLE_ID AND TASK.ID = TABS.TASK_ID ");
			getMaskColsSql.append("AND COLS.BUSSINE_TYPE='MASKING' AND TABS.TABLE_ID='").append(table_id).append("'");//58897c8af19a49eb9f7c19d97e2973e5
			getMaskColsSql.append("");
			return DBUtils.queryListMap(getMaskColsSql.toString(), con);
			logger.debug(">>获取脱敏列SQL==:"+getMaskColsSql.toString());
			*/
			
			TableColumnsTaskMapper tableColumnsTaskDm=(TableColumnsTaskMapper) SpringUtil.getBean("tableColumnsTaskMapper");
			logger.info("table_id=:"+table_id);
			return tableColumnsTaskDm.getMaskCols(table_id);
			
		}
		/**
		  * 获取脱敏列
		  * @param table_id
		  * @param con
		  * @param rulePath
		  * @param configIdMs--MS脱敏方式使用
		  * @return
		  * @throws SQLException
		  */
		public List<MaskCol> getMaskColsMs(String table_id,String rulePath,String configIdMs) {
			
			String config_id = configIdMs;
			BaseInfoMapper baseInfoMapper = (BaseInfoMapper) SpringUtil.getBean("baseInfoMapper");
			
			List<MaskCol> list= baseInfoMapper.getMaskColsMs(table_id,config_id);
			return list;
			
		}
		/**
		 * 复合脱敏表
		 */
		public List<MaskCol> getMaskMsCols(String table_id,String ms_table_id,String rulePath) {
			
			/*List list = new ArrayList();
			String template_id = null;//模版id
			StringBuffer getMaskColsSql = new StringBuffer();
			StringBuffer element_ids = new StringBuffer();
			getMaskColsSql.append("SELECT TABS.TABLE_OWNER,TABS.TABLE_NAME,TABS.TARGET_TABLE_OWNER,TABS.TARGET_TABLE_NAME");
			getMaskColsSql.append(",COLS.COLUMN_NAME,TASK.TEMPLATE_ID,");
			getMaskColsSql.append("COLS.ELEMENT_ID,COLS.SECURITY_RULE_ID");
			getMaskColsSql.append(" FROM HD_TABLE_COLUMNS_TASK COLS,HD_TASK TASK,HD_TABLE_TASK TABS ");
			getMaskColsSql.append("WHERE COLS.TABLE_ID=TABS.TABLE_ID AND TASK.ID = TABS.TASK_ID ");
			getMaskColsSql.append("AND COLS.BUSSINE_TYPE='MASKING' AND TABS.TABLE_ID='").append(table_id).append("'");//58897c8af19a49eb9f7c19d97e2973e5
			getMaskColsSql.append("");
			return DBUtils.queryListMap(getMaskColsSql.toString(), con);
			logger.debug(">>获取脱敏列SQL==:"+getMaskColsSql.toString());
			*/
			
			MsTableColumnsTaskMapper tableColumnsTaskDm=(MsTableColumnsTaskMapper) SpringUtil.getBean("msTableColumnsTaskMapper");
			
			return tableColumnsTaskDm.getMaskCols(table_id,ms_table_id);
			
		}
		/**
		 * 获取敏感信息于算法关系  及创建算法class
		 * @param maskCols 脱敏列
		 * @param con  系统连接
		 * @param rulePath 算法路径
		 * @return  Map<String 敏感信息id,String 算法.class> 
		 * @throws SQLException
		 * @throws IOException
		 */
		@SuppressWarnings({ "unchecked", "rawtypes", "unused" })
		private Map<String,SecurityRulesInf> getRuleMap(List<MaskCol> maskCols,String rulePath) throws SQLException, IOException {
			ScanTemplateMapper scanTemplateDm=(ScanTemplateMapper) SpringUtil.getBean("scanTemplateMapper");
			String template_id = null;//模版id
			String[] element_ids = null;
			//StringBuffer element_idss = new StringBuffer();
			 Map ruleMap = null;
			
			if(null!=maskCols && maskCols.size()>=1){
				 MaskCol maskCol = null;
				template_id = maskCols.get(0).getTemplateId();
				element_ids = new String[maskCols.size()];
				for(int i=0;i<maskCols.size();i++){
					maskCol = maskCols.get(i);
					
					//element_idss.append("'").append(maskCol.getElementId()).append("',");
					
					element_ids[i]= maskCol.getElementId();
				}
				
				
				 StringBuffer rulesSql = new StringBuffer();
				 
				// 25bee3cfc6af45e3a14faae06a05485c'
				// and element_id in ()
				 
				/* rulesSql.append("select rules.SECURITY_RULE_ID,rel.template_id,rules.SECURITY_RULE_ACTUAL_NAME,");
				 rulesSql.append(" rules.JAVA_CLASS,rules.SECURITY_RULE_NAME,rel.ELEMENT_ID ");
				 rulesSql.append("from hd_SECURITY_RULES rules,HD_TEMPLATE_RELATION rel ");
				 rulesSql.append("where rel.SECURITY_RULE_ID = rules.SECURITY_RULE_ID and rel.template_id='");
				 rulesSql.append(template_id).append("' and element_id in (").append(element_ids.toString()).append(")");
				 
				 logger.debug(">>rulesSql==:"+rulesSql);*/
				 
				// List ruleList = scanTemplateDm.getSecurityRulesInfsByTemplateId(template_id,element_idss.toString());
				 
				 List ruleList = scanTemplateDm.getSecurityRulesInfsByTemplateId(template_id,element_ids);
				 
				 
				 if(null!=ruleList && ruleList.size()>=1){
					 ruleMap = new HashMap();
					 
					 for(int i=0;i<ruleList.size();i++){
						 
						 SecurityRulesInf securityRulesInf = (SecurityRulesInf)ruleList.get(i);
						 
						 ruleMap.put(securityRulesInf.getElementId(),securityRulesInf) ;
						 
					 }
					 
					 
				 }
				 
				createRules(rulePath,ruleList);
				
			}
			return ruleMap;
			
			
		}
		 
		 
		@SuppressWarnings({ "rawtypes", "unused", "unchecked" })
		private Map<String,SecurityRulesInf> getRuleMap2(List<MaskCol> maskCols,String rulePath) throws SQLException, IOException {
			ScanTemplateMapper scanTemplateDm=(ScanTemplateMapper) SpringUtil.getBean("scanTemplateMapper");
			String template_id = null;//模版id
			String[] element_ids = null;
			//StringBuffer element_idss = new StringBuffer();
			 Map ruleMap = null;
			
			if(null!=maskCols && maskCols.size()>=1){
				 MaskCol maskCol = null;
				template_id = maskCols.get(0).getTemplateId();
				element_ids = new String[maskCols.size()];
				for(int i=0;i<maskCols.size();i++){
					maskCol = maskCols.get(i);
					
					//element_idss.append("'").append(maskCol.getElementId()).append("',");
					
					element_ids[i]= maskCol.getElementId();
				}
				
				
				 StringBuffer rulesSql = new StringBuffer();
				 
				// 25bee3cfc6af45e3a14faae06a05485c'
				// and element_id in ()
				 
				/* rulesSql.append("select rules.SECURITY_RULE_ID,rel.template_id,rules.SECURITY_RULE_ACTUAL_NAME,");
				 rulesSql.append(" rules.JAVA_CLASS,rules.SECURITY_RULE_NAME,rel.ELEMENT_ID ");
				 rulesSql.append("from hd_SECURITY_RULES rules,HD_TEMPLATE_RELATION rel ");
				 rulesSql.append("where rel.SECURITY_RULE_ID = rules.SECURITY_RULE_ID and rel.template_id='");
				 rulesSql.append(template_id).append("' and element_id in (").append(element_ids.toString()).append(")");
				 
				 logger.debug(">>rulesSql==:"+rulesSql);*/
				 
				// List ruleList = scanTemplateDm.getSecurityRulesInfsByTemplateId(template_id,element_idss.toString());
				 
				 List ruleList = scanTemplateDm.getSecurityRulesInfsByTemplateId(template_id,element_ids);
				 
				 
				 if(null!=ruleList && ruleList.size()>=1){
					 ruleMap = new HashMap();
					 
					 for(int i=0;i<ruleList.size();i++){
						 
						 SecurityRulesInf securityRulesInf = (SecurityRulesInf)ruleList.get(i);
						 
						 ruleMap.put(securityRulesInf.getElementId(),securityRulesInf) ;
						 
					 }
					 
					 
				 }
				 
				//createRules(rulePath,ruleList);
				
			}
			return ruleMap;
			
			
		}
		 
		 
		
			/**
			 * 创建算法s
			 * @param rulePath 算法地址
			 * @param list  算法信息s
			 * @throws SQLException
			 * @throws IOException
			 */
			@SuppressWarnings("unused")
			private static void createRules(String rulePath,List<SecurityRulesInf> list) throws SQLException, IOException 
			  {
				File temp = new File(rulePath);
				temp.mkdirs();
		    	byte[] buffer = null;  
		    	if(null!=list && list.size()>=1){
		    		try{
		    			for(int i=0;i<list.size();i++){
				    		SecurityRulesInf SecurityRulesInf = list.get(i);
				    		String filePath = rulePath+SecurityRulesInf.getSecurityRuleActualName();
				    		logger.debug("算法实体生成::"+filePath);
				    		 File file = new File(filePath);
				    		 if (file.exists()) {
				    			 logger.info(">>算法已经存在!无需创建!"+filePath);
				    			 continue;
				    		 }else{
				    			 logger.info(">>算法不存在!去创建!"+filePath);
				    		 }
				    		 FileOutputStream fo = new  FileOutputStream (filePath);
				    		 FileOutputStream fos = new FileOutputStream(file);
				    		 byte[] b = SecurityRulesInf.getJavaClass();
				    		 fos.write(b);
				    		 fos.close();  
					         fo.close();
				    	}
		    		}catch(Exception e){
		    			e.printStackTrace();
		    		}
		    	}

			  }
			
			/**
			 * 获取扫描结果
			 * @param scan_task_id   扫描任务ID
			 * @param media_type 介质类型  DB,FILE
			 * @param sysCon  系统库连接
			 * @return Map<String,String> 
			 * DB:Map<table_owner+&+table_name+&+column_name,element_id> 
			 * FILE:Map<table_name+&+column_name,element_id>
			 * @throws SQLException 
			 */
			@SuppressWarnings("rawtypes")
			public Map getScanResults(String scan_task_id,String media_type) throws SQLException{
				
				ScanResultsMapper scanResultDm=(ScanResultsMapper) SpringUtil.getBean("scanResultsMapper");
				
				Map<String,String> scanResMap = new HashMap<String,String>();
				List<ScanResultsVo> list = new ArrayList<ScanResultsVo>();
				if("FILE".equals(media_type)){
					list = scanResultDm.getFileScanResultsByScanTaskId(scan_task_id);
				 }else if("DB".equals(media_type)){
					 list = scanResultDm.getDBScanResultsByScanTaskId(scan_task_id);
				 }else{
					 
				 }
				
					if(null!=list && list.size()>=1){
						for(int i=0;i<list.size();i++){
							
							ScanResultsVo scanResultsVo = list.get(i);
							
							scanResMap.put(scanResultsVo.getKey(), scanResultsVo.getElementId());
							
						}
					}
				
				
				 /*StringBuffer querySql = new StringBuffer();
				 if("FILE".equals(media_type)){
					 querySql.append("select concat(table_name,'&',column_name),element_id from "); 
				 }else if("DB".equals(media_type)){
					 querySql.append("select concat(table_owner,'&',table_name,'&',column_name),element_id from ");
				 }else{
					 logger.error("暂不支持此["+media_type+"]介质类型!");
					 return null;
				 }
				 
				 querySql.append("HD_SCAN_RESULTS where scan_task_id = '");
				 querySql.append(scan_task_id);
				 querySql.append("'");
				 
					logger.debug(">>>querySql==:"+querySql);
					scanResMap =  DBUtils.queryMap(querySql.toString(), sysCon);
					
					logger.debug(">>>map==:"+scanResMap);*/
				
				
				return scanResMap;
				
			}
			
			/**
			 * 获取源目标数据库系统sql
			 * @param dataBase  数据库类型
			 * @param activity  业务
			 * @param versions  版本
			 * @return
			 */
			public String getSqlByActivity(String dataBase,String activity,String versions){
				DatabaseActivitiesMapper databaseActivitiesDm=(DatabaseActivitiesMapper) SpringUtil.getBean("databaseActivitiesMapper");
				DatabaseActivities databaseActivities = new DatabaseActivities();
				
				databaseActivities.setActivity(activity);
				databaseActivities.setDataBase(dataBase);
				databaseActivities.setSqlStatementType(versions);
				
				databaseActivities = databaseActivitiesDm.selectByActivitie(databaseActivities);
				
				if(null!=databaseActivities){
					
					String sql = databaseActivities.getSqlStatement();
					
					if(null!=sql && sql.trim().equals("")){
						return sql;
					}else{
						logger.error("获取["+dataBase+"]数据库["+activity+"]业务["+versions+"]的sql为空!");
						return null;
					}
					
				}else{
					logger.error("获取["+dataBase+"]数据库["+activity+"]业务["+versions+"]的sql为空!");
						return null;
				}
				
			}
			/**
			 *获取源目标数据库系统sql
			 * @param dataBase  数据库类型
			 * @param activity  业务
			 * @return
			 */
			public String getSqlByActivityKey(String dataBase,String activity){
				DatabaseActivitiesMapper databaseActivitiesDm=(DatabaseActivitiesMapper) SpringUtil.getBean("databaseActivitiesMapper");
				
				DatabaseActivitiesKey databaseActivitiesKey = new DatabaseActivitiesKey();
				
				databaseActivitiesKey.setActivity(activity);
				databaseActivitiesKey.setDataBase(dataBase);
				
				DatabaseActivities databaseActivities = databaseActivitiesDm.selectByPrimaryKey(databaseActivitiesKey);
				
				if(null!=databaseActivities){
					
					String sql = databaseActivities.getSqlStatement();
					
					if(null!=sql && !sql.trim().equals("")){
						return sql;
					}else{
						logger.error("获取["+dataBase+"]数据库["+activity+"]的sql为空!");
						return null;
					}
					
				}else{
					logger.error("获取["+dataBase+"]数据库["+activity+"]的sql为空!");
						return null;
				}
				
			}
			

			//更新表任务
			public int updateTableTask(TableTask task) {
				
				TableTaskMapper ttm = (TableTaskMapper)SpringUtil.getBean("tableTaskMapper");
				
				return ttm.updateByPrimaryKeySelective(task);
			}
			
			
			/**
			 * 获取表用户表名扫描结果
			 * @param scan_task_id   扫描任务ID
			 * @param media_type 介质类型  DB,FILE
			 * @param sysCon  系统库连接
			 * @return Map<String,String> 
			 * DB:Map<table_owner+&+table_name+&+column_name,element_id> 
			 * FILE:Map<table_name+&+column_name,element_id>
			 * @throws SQLException 
			 */
			@SuppressWarnings("rawtypes")
			public Map getTableScanResults(String scan_task_id,String media_type) throws SQLException{
				
				ScanResultsMapper scanResultDm=(ScanResultsMapper) SpringUtil.getBean("scanResultsMapper");
				
				Map<String,String> scanResMap = new HashMap<String,String>();
				List<ScanResultsVo> list = new ArrayList<ScanResultsVo>();
				
					 list = scanResultDm.getTableScanResultsByScanTaskId(scan_task_id);
				 
				
					if(null!=list && list.size()>=1){
						for(int i=0;i<list.size();i++){
							
							ScanResultsVo scanResultsVo = list.get(i);
							
							scanResMap.put(scanResultsVo.getKey(), scanResultsVo.getElementId());
							
						}
					}
				
				
				 /*StringBuffer querySql = new StringBuffer();
				 if("FILE".equals(media_type)){
					 querySql.append("select concat(table_name,'&',column_name),element_id from "); 
				 }else if("DB".equals(media_type)){
					 querySql.append("select concat(table_owner,'&',table_name,'&',column_name),element_id from ");
				 }else{
					 logger.error("暂不支持此["+media_type+"]介质类型!");
					 return null;
				 }
				 
				 querySql.append("HD_SCAN_RESULTS where scan_task_id = '");
				 querySql.append(scan_task_id);
				 querySql.append("'");
				 
					logger.debug(">>>querySql==:"+querySql);
					scanResMap =  DBUtils.queryMap(querySql.toString(), sysCon);
					
					logger.debug(">>>map==:"+scanResMap);*/
				
				
				return scanResMap;
				
			}
			
			
			/**本地脱敏根据tableid,taskid判断任务是否脱敏完成
			 * @param id
			 * @param tableId
			 * @param i 
			 * @param seq 
			 * @return
			 */
			public boolean getPagingStatus(String taskId, String tableId, Integer seq) throws Exception{
				synchronized (this) {
					TablePagingMapper tablePagingMapper = (TablePagingMapper) SpringUtil.getBean("tablePagingMapper");//表任务分页表mapper
					int count = tablePagingMapper.updateByTableIdAndTaskId(taskId, tableId,seq, 2);
					if(count>=0){
						int num=tablePagingMapper.getMaskStatus(taskId,tableId);//查询是否有执行中或失败的任务
						if(num>0){
							return false;
						}else{
							return true;
						}
					}else{
						return false;
					}
				}
			}
			
			
			//更新主任务
			public int updateTask(Task task) {
				
				TaskMapper ttm = (TaskMapper)SpringUtil.getBean("taskMapper");
				
				return ttm.updateByPrimaryKeySelective(task);
			}
			
			/**
			 * 
			 * @param dbType  数据库类型
			 * @param con     数据库连接
			 * @param tableOwner  表用户/模式名
			 * @param tableName  表名
			 * @return  表系统数据量
			 * @throws SQLException
			 */
			public long getTabSysCount(String dbType,Connection con,String tableOwner,String tableName) throws SQLException{
				
				String sql = "";
				if(ContantsUtils.DB2.equals(dbType)){
					sql = "SELECT card NUM_ROWS FROM SYSCAT.TABLES WHERE TABSCHEMA ='"+tableOwner+"' AND tabname='"+tableName+"'";
				}else if(ContantsUtils.ORACLE.equals(dbType)){
					
				}
				
				long count = DBUtils.queryCount(sql, con);
				
				return count;
				
				
				
				
			}
			
			/**
			 * 获取源表的数据量
			 * @param isSysCount 是否取自系统表	
			 * @param tableOwner 表拥有者
			 * @param tableName 表名
			 * @param sourceConn 源连接
			 * @return
			 * @throws SQLException
			 */
			public long getSourceCount(String isSysCount, String tableOwner,
					String tableName, Connection sourceConn)  throws SQLException {
				String queryCountSql = "";
				if ("Y".equals(isSysCount)) {
					queryCountSql = "SELECT NUMBER_ROWS NUM_ROWS FROM QSYS2.SYSTABLESTAT WHERE TABSCHEMA ='"
						+ tableOwner + "' AND tabname='" + tableName + "'";
				} else {
					queryCountSql = "SELECT count(*) FROM " + tableOwner + "." + tableName;
				}

				long tabCount = DBUtils.queryCount(queryCountSql, sourceConn);
				return tabCount;
			}
		public JavaClassReaderInterface getObject(String algorithmName){
			Object obj = null;
			try {
				obj = Class.forName(algorithmName).newInstance();
			} catch (InstantiationException e) {
				e.printStackTrace();
			} catch (IllegalAccessException e) {
				e.printStackTrace();
			} catch (ClassNotFoundException e) {
				e.printStackTrace();
			}
			JavaClassReaderInterface clReader = (JavaClassReaderInterface)obj;
			return clReader;
			}
		
		/**
		 * 获取算法
		 * @param rulesPath 算法路径
		 * @param interfaceUrl接口类路径
		 * @param table_id表任务ID
		 * @param con 系统库连接
		 * @return MaskingInfo
		  * 用法:
		  * int index = colNames.indexOf(colName);
			orgstr = clReader[index].encrypt(orgstr);
		 * @throws SQLException
		 * @throws IOException
		 */
		 @SuppressWarnings({ "unchecked", "unused", "rawtypes" })
		public MaskingText getRuleAssignsSybase(String rulesPath,String interfaceUrl,String table_id ) throws IOException {
			 MaskingText maskingText = new MaskingText();
			 
			 SecurityRulesParameterMapper securityRulesParameterMapper = (SecurityRulesParameterMapper) SpringUtil.getBean("securityRulesParameterMapper");//表任务分页表mapper
			 ParametersMapper parametersMapper = (ParametersMapper) SpringUtil.getBean("parametersMapper");//系统参数mapper
			 
			 try {
				 
				createJavaClassReaderInterface(rulesPath,interfaceUrl);
			} catch (Exception e2) {
				logger.error("retCode=9975;retMessage=算法接口类创建异常:"+e2.getMessage());
				
				maskingText.setRetCode("9975");
				maskingText.setRetMessage("算法接口类创建异常!"+e2.getMessage());
				return maskingText;
			}
			 
				List colNames = new ArrayList();
				
				try {
					
					logger.info("加载算法地址rulesPath=:"+rulesPath);
					
					PathFounder.addFile(rulesPath);
				} catch (IOException e1) {
					logger.error("retCode=9974;retMessage=加载算法目录异常:"+e1.getMessage());
					maskingText.setRetCode("9974");
					maskingText.setRetMessage("加载算法目录异常:"+e1.getMessage());
					return maskingText;
				}
				
				
				List<MaskCol> colsList = null;
				
				colsList = this.getMaskCols( table_id, rulesPath);//获取脱敏列信息
				
				
				String[] clReaderNames= new String[colsList.size()];

				String colName = "";//脱敏列名
				String ruleClass = "";//算法名
				String ruleNameClass = "";
				String ELEMENT_ID = "";//敏感id
				
				Map<String, SecurityRulesInf> rulesMap = null;
				try {
					rulesMap = this.getRuleMap(colsList, rulesPath);
				} catch (SQLException e1) {
					e1.printStackTrace();
				}
				StringBuffer cols = new StringBuffer();
				for(int i=0;i<colsList.size();i++){
					if(i==0){
						cols.append(colsList.get(i).getTableName()).append(".").append(colsList.get(i).getTableOwner())
						.append("[");
					}
					cols.append(colsList.get(i).getColumnName()).append("&");
				}
				
				logger.debug(">>算法>rulesMap===:"+rulesMap+"||脱敏列colsList=:"+cols);
				
				MaskCol maskCol = null;
				for(int i=0;i<colsList.size();i++){
					maskCol = colsList.get(i);
					ELEMENT_ID = maskCol.getElementId();//敏感信息ID  ELEMENT_ID
					colNames.add(maskCol.getColumnName());
					Object obj = null;
					SecurityRulesInf securityRulesInf = rulesMap.get(ELEMENT_ID);
					String securityRuleId =securityRulesInf.getRuleId();
					String description = securityRulesInf.getDescription();
					List<SecurityRulesParameter>  securityRulesParameterList = securityRulesParameterMapper.getParameterBySRId(securityRuleId);
					try {
						ruleNameClass = securityRulesInf.getSecurityRuleActualName();
						ruleClass = ruleNameClass.split("\\.")[0];
						clReaderNames[i]  = ruleClass;
						
						if(null!=description && "OLD".equals(description)){
							//老系统倒过来的算法不增加秘钥跟参数
						}else{
							Parameters parameters = parametersMapper.selectParameterByCode("secretkey");
							Map objectMap = new HashMap();
							objectMap.put("SECRETKEY16", parameters.getAttribute1());
							
							if(null!=securityRulesParameterList && securityRulesParameterList.size()>=1){
								for(int c=0;c<securityRulesParameterList.size();c++){
									SecurityRulesParameter SecurityRulesParameter = securityRulesParameterList.get(c);
									String type = SecurityRulesParameter.getType();//1下拉；2文本
									
									if("2".equals(type)||"1".equals(type)){
										objectMap.put(SecurityRulesParameter.getParameterName(), SecurityRulesParameter.getParameterValue());
									}
									
								}
							}
							maskingText.setObjectMap(objectMap);
						}
					} catch (Exception e) {
						e.printStackTrace();
						logger.error(">>实例化算法异常===:"+rulesMap);
						
						maskingText.setRetCode("9973");
						maskingText.setRetMessage("实例化算法异常:"+e.getMessage());
						return maskingText;
						
					}
					
				}
				maskingText.setRetCode("0000");
				maskingText.setRetMessage("算法获取成功!");
				maskingText.setMaskCols(colNames);
				maskingText.setClReaderNames(clReaderNames);
				return maskingText;
				
		 }
		 
	 /**
	 * 插入脱敏过程中的错误信息
	 * @param task
	 * @param tableTask
	 */
	public static void insertTableErrorInf(Task task,TableTask tableTask,String tmpTableName,
			String insertSql,String querysql,int submitBatch,String exceptionInf){
		try {
			TableTaskErrorInfMapper tableTaskErrorInfMapper = (TableTaskErrorInfMapper) SpringUtil.getBean("tableTaskErrorInfMapper");// 表任务分页表mapper
			TableTaskErrorInf tableTaskErrorInf = new TableTaskErrorInf();
			tableTaskErrorInf.setId(UUIDUtil.getUUID());
			tableTaskErrorInf.setTableId(tableTask.getTableId());
			tableTaskErrorInf.setTableowner(tableTask.getTableOwner());
			tableTaskErrorInf.setTablename(tableTask.getTableName());
			tableTaskErrorInf.setTmptablename(tmpTableName);
			tableTaskErrorInf.setInsertsql(StringUtils.getRetMessage(insertSql, 300));
			tableTaskErrorInf.setQuerysql(StringUtils.getRetMessage(querysql, 300));
			tableTaskErrorInf.setThreadcount(tableTask.getThreadCount());
			tableTaskErrorInf.setSubmitcount((null==tableTask.getSubmitNumber())?0:tableTask.getSubmitNumber().intValue());
			tableTaskErrorInf.setSubmitbatch(submitBatch);
			tableTaskErrorInf.setExceptioninf(StringUtils.getRetMessage(exceptionInf, 300));
			tableTaskErrorInf.setBusinessType(task.getTaskType());
			Date date = new Date();
			tableTaskErrorInf.setLastUpdateDate(date);
			tableTaskErrorInf.setCreationDate(date);
			tableTaskErrorInfMapper.insertSelective(tableTaskErrorInf);
		} catch (Exception e) {
			logger.error("插入到错误统计表失败"+e.getMessage());
			e.printStackTrace();
		}
	}
	/**
	 * 插入脱敏过程中的错误信息
	 * @param task
	 * @param msTableTask
	 */
	public static void insertTableErrorInf(Task task,MsTableTask msTableTask,String tmpTableName,
			String insertSql,String querysql,int submitBatch,String exceptionInf){
		try {
			TableTaskErrorInfMapper tableTaskErrorInfMapper = (TableTaskErrorInfMapper) SpringUtil.getBean("tableTaskErrorInfMapper");// 表任务分页表mapper
			TableTaskErrorInf tableTaskErrorInf = new TableTaskErrorInf();
			tableTaskErrorInf.setId(UUIDUtil.getUUID());
			tableTaskErrorInf.setTableId(msTableTask.getTableId());
			tableTaskErrorInf.setTableowner(msTableTask.getTableOwner());
			tableTaskErrorInf.setTablename(msTableTask.getTableName());
			tableTaskErrorInf.setTmptablename(tmpTableName);
			tableTaskErrorInf.setInsertsql(insertSql);
			tableTaskErrorInf.setQuerysql(querysql);
			tableTaskErrorInf.setThreadcount(msTableTask.getThreadCount());
			tableTaskErrorInf.setSubmitcount((null==msTableTask.getSubmitNumber())?0:msTableTask.getSubmitNumber().intValue());
			tableTaskErrorInf.setSubmitbatch(submitBatch);
			tableTaskErrorInf.setExceptioninf(StringUtils.getRetMessage(exceptionInf, 300));
			tableTaskErrorInf.setBusinessType(task.getTaskType());
			Date date = new Date();
			tableTaskErrorInf.setLastUpdateDate(date);
			tableTaskErrorInf.setCreationDate(date);
			tableTaskErrorInfMapper.insertSelective(tableTaskErrorInf);
		} catch (Exception e) {
			logger.error("插入到错误统计表失败"+e.getMessage());
			e.printStackTrace();
		}
	}
	 /**
	  * 通过源目标Id获取表用户s
	  * @param sourceTargetId
	  * @return
	 * @throws Exception 
	  */
	 public List<String> checkOwners(String sourceTargetId) throws Exception{
		 ConnectionBroker connectionBroker = new ConnectionBroker();
		 Connection con = connectionBroker.makeConnection(sourceTargetId, null);
		 
		 SourceTargetDef sourceTargetDef  = DBUtils.getsourceTargeDefById(sourceTargetId);
		 String dataBaseType = sourceTargetDef.getDataBase();
		 String sql = getSqlByActivityKey(dataBaseType,"GET_ALL_OWNER");
		 List<String> list = new ArrayList<String>();
		 Statement statement = null;
	     ResultSet rstSrc = null;
	     ResultSetMetaData rsmd = null;
	     StringBuffer str = new StringBuffer();
	     try{
	    	statement = con.createStatement();
			logger.debug(sql);
			rstSrc = statement.executeQuery(sql);
			rsmd = rstSrc.getMetaData();
			int noOfColumns = rsmd.getColumnCount();
			while ((rstSrc != null) && (rstSrc.next())) {
				for (int i = 1; i <= noOfColumns; i++) {
					str.append(rstSrc.getString(i)).append("&");
				}
				if (!str.equals("") && str.length() >= 1) {
					list.add(str.substring(0, str.length() - 1).trim());
					str.setLength(0);
				}
			}
			return list;
		} catch (SQLException e) {
			throw new SQLException(e);

		} finally {
			if (rstSrc != null) {
				rstSrc.close();
			}
			rstSrc = null;
			if (rsmd != null) {
				rsmd = null;
			}
			if (statement != null) {
				statement.close();
			}
			statement = null;
			if (con != null) {
				con.close();
			}
			con = null;
		}
	}

	public boolean getDB2DPFStatus(TableTask tableTask, String userId,String columns, Connection sourceConn, String tablePageId,long sourceCount) throws Exception {
		synchronized (this) {
			// 查看执行中和失败的数量
			TablePagingMapper tablePagingMapper = (TablePagingMapper) SpringUtil.getBean("tablePagingMapper");// 表任务分页表mapper
			// 改变分页表中执行状态
			TablePaging tablePaging = new TablePaging();
			tablePaging.setId(tablePageId);
			tablePaging.setStatus(2);// 成功
			tablePaging.setLastUpdateDate(new Date());
			tablePaging.setLastUpdatedBy(userId);
			tablePagingMapper.updateByPrimaryKeySelective(tablePaging);
			int num = tablePagingMapper.getCountByTableIdAndStatus(tableTask.getTableId());
			if (num == 0) {
				List<String> split_sql_list = new ArrayList<String>();
				// 获取临时表名
				String tableTmp = StringUtils.getTmpTableNameOnly(tableTask.getTableOwner(),tableTask.getTableName(),100);
				// 查看是否有执行中的脱敏状态 2
				int count = tablePagingMapper.getRuningCountByTableId(tableTask.getTableId());
				if (count == 0) {// 没有执行中的
					if (ContantsUtils.MASK_WAY_PAGING.equalsIgnoreCase(tableTask.getMaskWay())) { // 表大小
						split_sql_list = Db2DpfHelper.getPagingTableSQL(tableTask.getIsSysCount(), tableTask.getTableOwner(), tableTmp,
								columns, tableTask.getSplitNumber(),sourceConn, sourceCount);
					} else if (ContantsUtils.MASK_WAY_PARTITION.equalsIgnoreCase(tableTask.getMaskWay())) { // 分区
						split_sql_list = Db2DpfHelper.getPartitionsTablePagingSQL(tableTask.getIsSysCount(),tableTask.getTableOwner(), 
								tableTmp, columns,tableTask.getSplitNumber(), sourceConn);
					} else if (ContantsUtils.MASK_WAY_DB2DPF.equalsIgnoreCase(tableTask.getMaskWay())) { 
						logger.info("DB2分区库:" + tableTask.getTableOwner() + "."+ tableTask.getTableName()+ "表大小 大于小表走db2dpf专用分页方式::");
						logger.info("DB2分区库:" + tableTask.getTableOwner() + "."+ tableTask.getTableName()+ "表大小 大于小表走db2dpf专用分页方式::");
						split_sql_list = Db2DpfHelper.getAllColsPartitionPagingSQL(tableTask.getTableOwner(), tableTmp,
								columns,sourceConn, sourceCount);
					}
					for (int j = 0; j < split_sql_list.size(); j++) {
						String sql = split_sql_list.get(j);
						logger.info("========================================="+split_sql_list.get(j));
						TablePaging mask_tablePaging = new TablePaging();
						mask_tablePaging.setId(UUIDUtil.getUUID());
						mask_tablePaging.setSeq(j + 1);
						mask_tablePaging.setTableId(tableTask.getTableId());
						mask_tablePaging.setTaskId(tableTask.getTaskId());
						mask_tablePaging.setPagingType(2);// 2=脱敏sql
						mask_tablePaging.setQuerysql(sql);
						mask_tablePaging.setCreatedBy(userId);
						mask_tablePaging.setStatus(1);// 默认设置状态：1执行中；2成功；3失败；
						mask_tablePaging.setCreationDate(new Date());
						mask_tablePaging.setLastUpdateDate(new Date());
						tablePagingMapper.insert(mask_tablePaging);
					}
					return true;
				} else {
					return false;
				}
			} else {
				return false;
			}
		}
	 }
	
	
	/**
	 * 判断表空间是否足够
	 * @param tableTask
	 * @param Task
	 * @return
	 * @throws Exception 
	 */
	public static boolean compareSpace(TableTask tableTask,Task task) throws Exception{
		SourceTargetDef targetDef = null;
		ConnectionBroker connectionBroker =new ConnectionBroker();
		Connection conn = null;
		Helper helper = new Helper();
		String targetOwner = "";
		SourceTargetDefMapper sourceTargetDefMapper = (SourceTargetDefMapper) SpringUtil.getBean("sourceTargetDefMapper");
		if(ContantsUtils.MASKING_TYPE_LOCALDB.equalsIgnoreCase(task.getTaskType())){
			targetOwner = tableTask.getTableOwner();
			targetDef = sourceTargetDefMapper.selectByPrimaryKey(tableTask.getSourceId());
		}else{
			targetOwner = tableTask.getTargetTableOwner();
			targetDef = sourceTargetDefMapper.selectByPrimaryKey(tableTask.getTargetId());
		}
		try{
			conn = connectionBroker.makeConnection(targetDef, "");
			if(null == task.getTgtTmpTableSpace() || "".equals(task.getTgtTmpTableSpace())){//未指定表空间
				//获取原表大小所占空间
				long tableSize = (null==tableTask.getStoreSize()?0:tableTask.getStoreSize())/(1024*1024);
				//获取目标用户所剩空间
				String sql = helper.getSqlByActivityKey(targetDef.getDataBase(), "GET_TABLESPACE_BY_USER");
				if(null==sql){
					return true;
				}else{
					sql = sql.replace("$OWNER",targetOwner);
				}
				long targetFreeSize = DBUtils.queryCount(sql, conn);
				if(targetFreeSize>tableSize){
					return true;
				}else{
					return false;
				}
			}else{//指定表空间
				//获取原数据的空间
				long tableSize = (null==tableTask.getStoreSize()?0:tableTask.getStoreSize())/(1024*1024);
				//获取表空间剩余容量
				String sql = helper.getSqlByActivityKey(targetDef.getDataBase(), "GET_TABLESPACE_BY_SPACENAME");
				if(null==sql){
					return true;
				}else{
					sql = sql.replace("$SPACENAME", task.getTgtTmpTableSpace());
				}
				long targetFreeSize = DBUtils.queryCount(sql, conn);
				if(targetFreeSize>tableSize){
					return true;
				}else{
					return false;
				}
			}
		}finally{
			if(null!=conn){
				conn.close();
				conn = null;
			}
		}
	
	}
	
	/**
	 * 本地脱敏查看复制数据是否全部成功,执行脱敏的状态oracle,并插入脱敏分页SQL
	 * 
	 * @param tableTask
	 * @param userId
	 * @param columns
	 * @param sourceConn
	 * @return
	 * @throws Exception
	 */
	public boolean getDMStatus(TableTask tableTask, String userId,String columns, Connection sourceConn, String tablePageId,long sourceCount) throws Exception {
		synchronized (this) {
			// 查看执行中和失败的数量
			TablePagingMapper tablePagingMapper = (TablePagingMapper) SpringUtil.getBean("tablePagingMapper");// 表任务分页表mapper
			// 改变分页表中执行状态
			TablePaging tablePaging = new TablePaging();
			tablePaging.setId(tablePageId);
			tablePaging.setStatus(2);// 成功
			tablePaging.setLastUpdateDate(new Date());
			tablePaging.setLastUpdatedBy(userId);
			tablePagingMapper.updateByPrimaryKeySelective(tablePaging);
			// 复制线程的个数
			int num = tablePagingMapper.getCountByTableIdAndStatus(tableTask.getTableId());
			if (num == 0) {// 复制完成
				//获取运行中的脱敏状态
				int count = tablePagingMapper.getRuningCountByTableId(tableTask.getTableId());
				List<String> split_sql_list = new ArrayList<String>();

				// 获取临时表名
				String tableTmp = StringUtils.getTmpTableName(tableTask.getTableName(), 30);
				if (count == 0) {//执行中的
					if (ContantsUtils.MASK_WAY_PAGING
							.equalsIgnoreCase(tableTask.getMaskWay())) {// 分页
						// 更新脱敏任务状态为执行中
						// tablePagingMapper.updateStatusbyTableId(tableTask.getTableId(),1);//1.执行中
						// 插入本地脱敏的分页语句
						split_sql_list = DMHelper.getPagingTableSQL(
								tableTask.getIsSysCount(),
								tableTask.getTableOwner(), tableTmp, columns,
								tableTask.getSplitNumber(), sourceConn,
								sourceCount);
						for (int j = 0; j < split_sql_list.size(); j++) {
							TablePaging mask_tablePaging = new TablePaging();
							mask_tablePaging.setId(UUIDUtil.getUUID());
							mask_tablePaging.setSeq(j + 1);
							mask_tablePaging.setTableId(tableTask.getTableId());
							mask_tablePaging.setTaskId(tableTask.getTaskId());
							mask_tablePaging.setPagingType(2);// 2=脱敏sql
							mask_tablePaging.setQuerysql(split_sql_list.get(j));
							mask_tablePaging.setCreatedBy(userId);
							mask_tablePaging.setStatus(1);// 默认设置状态：1执行中；2成功；3失败；
							mask_tablePaging.setCreationDate(new Date());
							mask_tablePaging.setLastUpdateDate(new Date());
							tablePagingMapper.insert(mask_tablePaging);
						}
					}
					return true;
				} else {
					return false;
				}
			} else {
				return false;
			}
		}
	}
	 public List<LinkedHashMap<String,String>> getDataByOwnerTabNameColXML(String sourceTaregetLabel,String sourceTargetId,String owner,String tableName,String scanTaskId,String pkColumn,String sort,String order,String columns) throws Exception{
		 
		 ConnectionBroker connectionBroker = new ConnectionBroker();
		 
		 Connection con = connectionBroker.makeConnection(sourceTargetId, null);
		 SourceTargetDef sourceTargetDef  = DBUtils.getsourceTargeDefById(sourceTargetId);
			
		String dataBaseType = sourceTargetDef.getDataBase();
		
		String YUNNANMOBILE =  ParamUtil.getParamValue("YUNNANMOBILE");
		String CHECK_SAMPLE_VALUE =  ParamUtil.getParamValue("CHECK_SAMPLE_VALUE");//显示行数
		if(!CHECK_SAMPLE_VALUE.matches("^[0-9]*$"))CHECK_SAMPLE_VALUE=10+"";
		HdFstableInfoMapper hdFstableInfoMapper = (HdFstableInfoMapper)SpringUtil.getBean("hdFstableInfoMapper");
		
		
		if(null != YUNNANMOBILE && !"".equals(YUNNANMOBILE) && "Y".equals(YUNNANMOBILE.trim())){//云南移动
			
			HdFstableInfo hdFstableInfo  =	hdFstableInfoMapper.selectInfoByStableName(scanTaskId, tableName, owner);
			if(null==hdFstableInfo){
			}else{
				tableName = hdFstableInfo.getStable();
			}
		}
		
		String sql = getSqlByActivityKey(dataBaseType,"GET_TOP10_RECODERS_BY_OWNER_AND_TABLE").replace("$OWNER", owner).replace("$TABLE_NAME", tableName).replace("$COLUMNS", " * ");
		if("MYSQL".equals(dataBaseType)){//如果为Mysql数据库，则将定界符替换为`
			sql = sql.replaceAll("\"", "`");
		}else if("INFORMIX".equals(dataBaseType)){
			sql = sql.replaceAll("\"", "");
		}else if("HIVE".equals(dataBaseType)){//如果为HIVE数据库，则将定界符替换为 
			sql = sql.replaceAll("\"", "");
			//hive分区表 sql 要转换带分区条件的sql
			boolean isPartition = HiveHelper.isPartition(con, owner,tableName);
			if(isPartition){
			    StringBuffer sb = new StringBuffer();
			    List<String> part_list = HiveHelper.getPartitionFields(con,owner,tableName);
				for (String partitionField:part_list) {
					sb.append(partitionField).append(" is not null and ");	
			    }
				sb.append("1=1");
				sql= sql.replace("$WHERE", " where "+sb.toString());
			}
			else{
				sql= sql.replace("$WHERE", " ");
			}
           logger.info("样本查询sql="+sql);
		}else if("HIVE_XH".equals(dataBaseType)){//如果为HIVE星环数据库，则将定界符替换为 
			sql = sql.replaceAll("\"", "");
			//hive分区表 sql 要转换带分区条件的sql
			boolean isPartition = HiveXhHelper.isPartition(con, owner,tableName);
			if(isPartition){
			    StringBuffer sb = new StringBuffer();
			    List<String> part_list = HiveXhHelper.getPartitionFields(con,owner,tableName);
				for (String partitionField:part_list) {
					sb.append(partitionField).append(" is not null and ");	
			    }
				sb.append("1=1");
				
				sql= sql.replace("$WHERE", " where "+sb.toString());
			}
			else{
				sql= sql.replace("$WHERE", " ");
			}
           logger.info("样本查询sql="+sql);
		}
		
		
		try{
			 StringBuilder sqSb= new StringBuilder();
			 if(dataBaseType.equalsIgnoreCase("ORACLE")||dataBaseType.equalsIgnoreCase("DB2")||dataBaseType.equalsIgnoreCase("MYSQL")||
					 dataBaseType.equalsIgnoreCase("SQLSERVER")||dataBaseType.equalsIgnoreCase("INFORMIX")||dataBaseType.equalsIgnoreCase("SYBASE")||
					 dataBaseType.equalsIgnoreCase("POSTGRESQL")){
				 if(pkColumn.endsWith(",")){
						pkColumn=pkColumn.substring(0,pkColumn.length()-1);
						String[] split = pkColumn.split(",");
						pkColumn="";
						for (int i = 0; i < split.length; i++) {
							if(i==split.length-1){
								pkColumn+=split[i]+" ";
							}else {
								pkColumn+=split[i]+" ASC , ";					
							}
						}
					}
					if(sort.endsWith(",")){
						sort=sort.substring(0,sort.length()-1);
						String[] split = sort.split(",");
						sort="";
						for (int i = 0; i < split.length; i++) {
							if(i==split.length-1){
								sort+=split[i]+" ";
							}else {
								sort+=split[i]+" "+order+" , ";
							}
						}
					}
			 }
			 if(dataBaseType.equalsIgnoreCase("DB2")){
				 //select * from (select ROW_NUMBER() OVER(ORDER BY NUM DESC) AS ROWNUM , TEST1.*    from TEST1  ) a  where  ROWNUM <=10 ORDER BY NUM DESC
				 sqSb.append("SELECT ").append(columns).append(" FROM ( SELECT ROW_NUMBER() OVER( ORDER BY  ").append(pkColumn+" ASC").append(" ) AS ROWNUM , \"")
				 .append(owner).append("\".\"").append(tableName).append("\".* FROM \"")
				 .append(owner).append("\".\"").append(tableName).append("\"")
				 .append(") A WHERE ROWNUM<=").append(Long.valueOf(CHECK_SAMPLE_VALUE)/2)
				 .append(" ORDER BY ").append(sort+" "+order);
			 }else if (dataBaseType.equalsIgnoreCase("ORACLE")) {
				 //select * from (SELECT * FROM (SELECT * FROM "SOURCE"."DEMO3"  ORDER BY ID asc ) ) WHERE ROWNUM <=5  order by AGE1 ASC
				 sqSb.append("SELECT * FROM (SELECT * FROM (SELECT * FROM \"").append(owner).append("\".\"").append(tableName).append("\"  ORDER BY ")
				 .append(pkColumn).append(" asc").append(" ) ) WHERE ROWNUM <=").append(Long.valueOf(CHECK_SAMPLE_VALUE)/2)
				 .append(" order by ").append(sort +" "+order);				 				
			}else if (dataBaseType.equalsIgnoreCase("MYSQL")) {
				//SELECT * FROM (SELECT * FROM `webtest`.`products`  ORDER BY id ASC LIMIT 5) s ORDER BY id DESC
				sqSb.append("SELECT * FROM (SELECT * FROM `").append(owner).append("`.`").append(tableName).
				append("`  ORDER BY ").append(pkColumn).append(" asc LIMIT ").append(Long.valueOf(CHECK_SAMPLE_VALUE)/2).
				append(" ) s ORDER BY ").append(sort+" "+order);
			}else if (dataBaseType.equalsIgnoreCase("SQLSERVER")) {
				//  SELECT * FROM (SELECT TOP 2 * FROM dbo.books order by name asc) w order by name desc
				sqSb.append(" SELECT * FROM (SELECT TOP ").append(Long.valueOf(CHECK_SAMPLE_VALUE)/2).
				append(" * FROM ").append(owner+"."+tableName).append(" order by ").
				append(pkColumn).append(" asc ) w order by ").append(sort+" "+order);
			}else if (dataBaseType.equalsIgnoreCase("INFORMIX")) {
				//select * FROM (select skip 0 first 5 * from test1  order by col asc) w order by col DESC
				sqSb.append("SELECT * FROM (SELECT SKIP 0 FIRST  ").append(Long.valueOf(CHECK_SAMPLE_VALUE)/2).
				append(" * from ").append(owner+"."+tableName).append(" order by ").
				append(pkColumn).append(" asc ) w order by ").append(sort+" "+order);
			}else if (dataBaseType.equalsIgnoreCase("SYBASE")) {
				//SELECT * FROM (SELECT * FROM TAB a ORDER BY COL ASC WHERE ROWID(a)>=1 AND ROWID(a)<11) w ORDER BY COL DESC
				sqSb.append("SELECT * FROM (SELECT * FROM ").append(owner+"."+tableName).
				append(" a ORDER BY ").append(pkColumn).append(" ASC WHERE ROWID(a)>=1 AND ROWID(a)<").append(Long.valueOf(CHECK_SAMPLE_VALUE)/2).
				append(" ) w ORDER BY ").append(sort+" "+order);
			}else if (dataBaseType.equalsIgnoreCase("POSTGRESQL")) {
				//SELECT * FROM qsf_s.newtable order by id desc limit 2 
				sqSb.append("select * from (SELECT * FROM ").append(owner+"."+tableName).append(" order by ").append(pkColumn).append(" asc ").
				append(" limit ").append(Long.valueOf(CHECK_SAMPLE_VALUE)/2).append(" ) w order by ").append(sort+" "+order);
			}else {
				sqSb.append("SELECT * FROM (SELECT * FROM (SELECT * FROM \"")
				.append(owner)
				.append("\".\"")
				.append(tableName)
				.append("\"  ORDER BY ")
				.append(pkColumn).append(" "+order)
				.append(" ) ) WHERE ROWNUM <=").append(Long.valueOf(CHECK_SAMPLE_VALUE)/2).append(" order by ").append(sort +" "+order);	;				 				
			}
			 sql=sqSb.toString();
			 logger.info("通过源目标Id,表用户,表名,列名获取数据SQL:"+sql);			 
			 List<LinkedHashMap<String,String>> list = null;
			if(sourceTargetDef.getFileCharset()!=null&&("WE8ISO8859P1".equals(sourceTargetDef.getFileCharset())||"US7ASCII".equals(sourceTargetDef.getFileCharset()))){
				list = DBUtils.queryListMapByCharacter(sql, con,"GBK");
			}else if(sourceTargetDef.getFileCharset()!=null&&"ISO8859-1".equalsIgnoreCase(sourceTargetDef.getFileCharset())){
				String DB_CHARACTER = ParamUtil.getParamValue("DB_CHARACTER");				
				list = DBUtils.queryListMapByCharacter(sql, con,DB_CHARACTER);
			}else{
				list = DBUtils.queryltgtListMap(sql, con,sourceTaregetLabel);
			}
			return list;
		 }catch(SQLException e){
			 throw new SQLException(e);			 
		 }finally{
			 con.close();
		 }
	 }	 	
	 
	 

		/**
		 * 获取算法
		 * @param rulesPath 算法路径
		 * @param interfaceUrl接口类路径
		 * @param table_id表任务ID
		 * @param con 系统库连接
		 * @return MaskingInfo
		  * 用法:
		  * int index = colNames.indexOf(colName);
			orgstr = clReader[index].encrypt(orgstr);
		 * @throws SQLException
		 * @throws IOException
		 */
		 public MaskingInfo getExpLoadRuleAssigns(String rulesPath,String interfaceUrl,String table_id ,String zizengCharColName) throws IOException {
			 
			 String LOG_FILE_PATH = ParamUtil.paramMap.get("LOG_FILE_PATH");
			 
			 if(null == rulesPath || "".equals(rulesPath)){
				 logger.error("算法路径获取为空!!用默认的:/usr/tmp/");
				 
				  rulesPath = ParamUtil.paramMap.get("LOG_FILE_PATH");
				 
				 if(null == rulesPath || "".equals(rulesPath)){
					 rulesPath = "/usr/tmp/";
				 }
				 
				
			 }
			 
			 String ruleLoadType = ParamUtil.getParamValue("RULE_LOAD_TYPE");
			 if("Y".equalsIgnoreCase(ruleLoadType)){
				 return getRuleAssigns2(rulesPath,interfaceUrl,table_id);
			 }
			 
			 MaskingInfo maskingInfo = new MaskingInfo();
			 
			 SecurityRulesParameterMapper securityRulesParameterMapper = (SecurityRulesParameterMapper) SpringUtil.getBean("securityRulesParameterMapper");//表任务分页表mapper
			 ParametersMapper parametersMapper = (ParametersMapper) SpringUtil.getBean("parametersMapper");//系统参数mapper
			 
			 try {
				 
				createJavaClassReaderInterface(rulesPath,interfaceUrl);
			} catch (Exception e2) {
				logger.error("retCode=9975;retMessage=算法接口类创建异常:"+e2.getMessage());
				
				maskingInfo.setRetCode("9975");
				maskingInfo.setRetMessage("算法接口类创建异常!"+e2.getMessage());
				return maskingInfo;
			}
			 
				List colNames = new ArrayList();
				
				try {
					
					logger.info("加载算法地址rulesPath=:"+rulesPath);
					
					PathFounder.addFile(rulesPath);
				} catch (IOException e1) {
					logger.error("retCode=9974;retMessage=加载算法目录异常:"+e1.getMessage());
					maskingInfo.setRetCode("9974");
					maskingInfo.setRetMessage("加载算法目录异常:"+e1.getMessage());
					return maskingInfo;
				}
				
				
				List<MaskCol> colsList = null;
				
				colsList = this.getMaskCols( table_id, rulesPath);//获取脱敏列信息
				
				
				if(null != colsList && colsList.size()>=1){
					
					for(MaskCol col:colsList){
						if(null !=zizengCharColName  && zizengCharColName.equals(col.getColumnName())){
							logger.info("跳过非字符串类型自增列"+zizengCharColName);
							colsList.remove(col);
							continue;
						}
						
					}
				}
				
				
				
				JavaClassReaderInterface[] clReader= new JavaClassReaderInterface[colsList.size()];

				String colName = "";//脱敏列名
				String ruleClass = "";//算法名
				String ruleNameClass = "";
				//TableColumnsTask tableColumnsTask = null;
				
				String ELEMENT_ID = "";//敏感id
				
				//,Map rulesMap,
				
				Map<String, SecurityRulesInf> rulesMap = null;
				try {
					rulesMap = this.getRuleMap(colsList, rulesPath);
				} catch (SQLException e1) {
					// TODO Auto-generated catch block
					e1.printStackTrace();
				}
				StringBuffer cols = new StringBuffer();
				for(int i=0;i<colsList.size();i++){
					if(i==0){
						cols.append(colsList.get(i).getTableName()).append(".").append(colsList.get(i).getTableOwner())
						.append("[");
					}
					cols.append(colsList.get(i).getColumnName()).append("&");
				}
				
				logger.debug(">>算法>rulesMap===:"+rulesMap+"||脱敏列colsList=:"+cols);
				
				
				MaskCol maskCol = null;
				for(int i=0;i<colsList.size();i++){
					maskCol = colsList.get(i);
					
				
					
					
				//	tableColumnsTask = (TableColumnsTask)colsList.get(i);
					
					//tableColumnsTask.getColumnName();
					//tableColumnsTask.getSecurityRuleId();
					//ELEMENT_ID = tableColumnsTask.getElementId();//敏感信息ID  ELEMENT_ID
					//colNames.add(tableColumnsTask.getColumnName());
					
					ELEMENT_ID = maskCol.getElementId();//敏感信息ID  ELEMENT_ID
					if("15".equals(ELEMENT_ID)||"27".equals(ELEMENT_ID))
						continue ;
					colNames.add(maskCol.getColumnName());
					
				//	logger.debug(">>>敏感信息ELEMENT_ID===:"+ELEMENT_ID+"||||脱敏列ColumnName()==:"+maskCol.getColumnName());
					Object obj = null;
					
					SecurityRulesInf securityRulesInf = rulesMap.get(ELEMENT_ID);
					
					String securityRuleId =securityRulesInf.getRuleId();
					
					String description = securityRulesInf.getDescription();
					
					
					List<SecurityRulesParameter>  securityRulesParameterList = securityRulesParameterMapper.getParameterBySRId(securityRuleId);
					
					
					try {
						ruleNameClass = securityRulesInf.getSecurityRuleActualName();
						
						//logger.debug(">>ruleNameClass==:"+ruleNameClass);
						ruleClass = ruleNameClass.split("\\.")[0];
						//logger.debug(">>>ruleClass===:"+ruleClass);
						obj = Class.forName(ruleClass).newInstance();
						
						clReader[i] = (JavaClassReaderInterface)obj;
						
						if(null!=description && "OLD".equals(description)){
							//老系统倒过来的算法不增加秘钥跟参数
						}else{

							//String secretkey = ParamUtil.getParamValue("secretkey");
							
							Parameters parameters = parametersMapper.selectParameterByCode("secretkey");
							
							Map objectMap = new HashMap();
							objectMap.put("SECRETKEY16", parameters.getAttribute1());
							
							if(null!=securityRulesParameterList && securityRulesParameterList.size()>=1){
								for(int c=0;c<securityRulesParameterList.size();c++){
									SecurityRulesParameter SecurityRulesParameter = securityRulesParameterList.get(c);
									String type = SecurityRulesParameter.getType();//1下拉；2文本
									
									if("2".equals(type)||"1".equals(type)){
										objectMap.put(SecurityRulesParameter.getParameterName(), SecurityRulesParameter.getParameterValue());
									}
									
								}
							}
							
							clReader[i].setParam(objectMap);
						
						}
						
					} catch (Exception e) {
						e.printStackTrace();
						logger.error(">>实例化算法异常===:"+rulesMap);
						
						maskingInfo.setRetCode("9973");
						maskingInfo.setRetMessage("实例化算法异常:"+e.getMessage());
						return maskingInfo;
						
					}
					
				}
				
				
				maskingInfo.setRetCode("0000");
				maskingInfo.setRetMessage("算法获取成功!");
				maskingInfo.setMaskCols(colNames);
				maskingInfo.setClReaders(clReader);
				return maskingInfo;
				
		 }
			public List<Map> getMongoDBDataByTaskIdOwnerTabNameCol(String scanTaskId,String sourceTargetId,String owner,String tableName,String colName,int limit) throws Exception{
				MongoClient client=null;
				List<Map> dataList =null;
				try {
					ConnectionBroker cb = new ConnectionBroker();
					MongoDbConnection conn = (MongoDbConnection) cb.makeMongoDBConnection(sourceTargetId);
					 client = conn.getMongoClient();
				     dataList=	MongoDBUtils.getDataByTaskIdOwnerTabNameCol( client,  owner,  tableName,colName, limit);
			
				}finally{
					client.close();
				}
				 	return dataList;


			 }
			
			
			/**
			 * 验证脱敏，true 均不需要脱敏
			 * false有需要脱敏的
			 * @param oldValue
			 * @param newValue
			 * @return
			 */
			public static boolean checkMasking(String oldValue,String newValue){
				
				String noNeedMaskingValue = null == ParamUtil.getParamValue("NONEEDMASKINGVALUE")?"":ParamUtil.getParamValue("NONEEDMASKINGVALUE");
				 
				String[] noNeedmaskingValues = noNeedMaskingValue.split(";");
				
				for(String value:noNeedmaskingValues){
					oldValue = oldValue.replace(value, "");
				}
				
				//不需要脱敏的正则表达式
				String noNeedMaskingRegex = null == ParamUtil.getParamValue("NONEEDMASKINGREGEX")?"":ParamUtil.getParamValue("NONEEDMASKINGREGEX");
				
				
				String[] noNeedMaskingRegexs = noNeedMaskingRegex.split(";;");
				
				for(String value:noNeedMaskingRegexs){
					oldValue = oldValue.replaceAll(value, "");
				}
				
				if(oldValue.trim().equals("")){//脱敏内容均为不需要脱敏的字符。
					return true;
				}else{
					return false;
				}
				
			}
			
			public static long autoStringCheckMasking(boolean autoCheck,String oldValue,String newValue,
					String column,String taskName,TableTask tableTask,
					JavaClassReaderInterface clReader){
				
				if(oldValue.equals(newValue) && !"".equals(oldValue.trim()) && autoCheck){
					
					if(!Helper.checkMasking(oldValue,newValue)){
						noMaskingLog.info("任务名："+taskName+"表名："+tableTask.getTableName()+"列名："+column+"脱敏算法："+clReader.getClass()+"脱敏前:"+oldValue+"|脱敏后："+newValue);	
						return Helper.getExecuteCountByTableId(tableTask.getTableId(), 1);
							//	throw new RuntimeException("retCode=9062;retMessage=脱敏["+this.tableName+"."+columnName+"]出现异常:出现异常:表中未脱敏的数据量超过  未脱敏数据量阈值" );
					}else{
						return -1;
					}
					
				}else{
					return -1;
				}
				
			}
			
			
			public static long autoDateCheckMasking(boolean autoCheck,Date oldValue,Date newValue,
					String column,String taskName,TableTask tableTask,
					JavaClassReaderInterface clReader){

				if(oldValue == newValue && autoCheck){//自动复核
					
					return Helper.getExecuteCountByTableId(tableTask.getTableId(), 1);
				}else{
					return -1;
				}
			}
			
			
			public static long autoDateCheckMasking(boolean autoCheck,Object oldValue,Date newValue,
					String column,String taskName,TableTask tableTask,
					JavaClassReaderInterface clReader){

				if(oldValue == newValue && autoCheck){//自动复核
					
					return Helper.getExecuteCountByTableId(tableTask.getTableId(), 1);
				}else{
					return -1;
				}
			}
			
			public static long autoTimeCheckMasking(boolean autoCheck,Object oldValue,Timestamp newValue,
					String column,String taskName,TableTask tableTask,
					JavaClassReaderInterface clReader){

				if(oldValue == newValue && autoCheck){//自动复核
					
					return Helper.getExecuteCountByTableId(tableTask.getTableId(), 1);
				}else{
					return -1;
				}
			}
			
			public static long autoBigDecimalCheckMasking(boolean autoCheck,BigDecimal oldValue,BigDecimal newValue,
					String column,String taskName,TableTask tableTask,
					JavaClassReaderInterface clReader){
				
				if(oldValue == newValue && autoCheck){//自动复核
					
					return Helper.getExecuteCountByTableId(tableTask.getTableId(), 1);
				}else{
					return -1;
				}
				
			}
			
			
			 /**
			 * 获取未脱敏数行数
			 * false   未超脱敏行数阈值
			 * true    超了脱敏行数阈值
			 * @return
			 */
			public static synchronized long getExecuteCountByTableId(String tableId,long targetCount){
				TableTaskMapper tpm = (TableTaskMapper) SpringUtil.getBean("tableTaskMapper");
				
				/*boolean autoCheck = false;//是否开启自动复核。
				autoCheck = (null != ParamUtil.getParamValue("AUTOCHECK") && "Y".equals(ParamUtil.getParamValue("AUTOCHECK")))?true:false;
				
				if(){
					return false;
				}*/
				logger.info("--------------------------start!----");
				/*try {
					
					Thread.sleep(1*1000);
				} catch (InterruptedException e) {
					e.printStackTrace();
				}*/
				
				logger.info("--------------------------end!----tableId="+tableId);
				
				tpm.updateExecuteCount(tableId, targetCount);
				
				long executeCount = tpm.getTableTaskExecuteCount(tableId);
				//未脱敏数据量阈值
				//long noMaskingCount = null == ParamUtil.getParamValue("NOMASKINGCOUNT")?10:Long.valueOf(ParamUtil.getParamValue("NOMASKINGCOUNT"));
				
				//logger.info("--------------------------noMaskingCount----"+noMaskingCount);
				return executeCount;
				/*if(executeCount >= noMaskingCount){//表中未脱敏的数据量超过  未脱敏数据量阈值
					logger.info("-------true----------noMaskingCount----"+noMaskingCount+"表中未脱敏的数据量超过  未脱敏数据量阈值---executeCount="+executeCount);
					return true;
				}else{
					
					logger.info("-------false----------noMaskingCount----"+noMaskingCount+"|executeCount----"+executeCount);
					return false;
				}*/
				
			}
			
			 /**
			 * 获取未脱敏数行数
			 * false   未超脱敏行数阈值
			 * true    超了脱敏行数阈值
			 * @return
			 */
			public static synchronized boolean getExecuteCount(String tableId,long targetCount){
				TableTaskMapper tpm = (TableTaskMapper) SpringUtil.getBean("tableTaskMapper");
				
				/*boolean autoCheck = false;//是否开启自动复核。
				autoCheck = (null != ParamUtil.getParamValue("AUTOCHECK") && "Y".equals(ParamUtil.getParamValue("AUTOCHECK")))?true:false;
				
				if(){
					return false;
				}*/
			//	logger.info("--------------------------start!----");
				/*try {
					
					Thread.sleep(1*1000);
				} catch (InterruptedException e) {
					e.printStackTrace();
				}*/
				
		//		logger.info("--------------------------end!----tableId="+tableId);
				
				tpm.updateExecuteCount(tableId, targetCount);
				
				long executeCount = tpm.getTableTaskExecuteCount(tableId);
				//未脱敏数据量阈值
				long noMaskingCount = null == ParamUtil.getParamValue("NOMASKINGCOUNT")?10:Long.valueOf(ParamUtil.getParamValue("NOMASKINGCOUNT"));
				
				logger.info("--------------------------noMaskingCount----"+noMaskingCount);
				
				if(executeCount >= noMaskingCount){//表中未脱敏的数据量超过  未脱敏数据量阈值
					logger.info("-------true----------noMaskingCount----"+noMaskingCount+"表中未脱敏的数据量超过  未脱敏数据量阈值---executeCount="+executeCount);
					return true;
				}else{
					
					logger.info("-------false----------noMaskingCount----"+noMaskingCount+"|executeCount----"+executeCount);
					return false;
				}
				
			}
			
			/**
			 * 校验子集条件
			 * @param sourceTargetId
			 * @param owner
			 * @param tableName
			 * @param dateName  sql条件
			 * @return
			 * @throws Exception
			 */
			 public RetMessage checkdateName(String sourceTargetId,String owner,String tableName,String dateName) throws Exception{
				 ConnectionBroker connectionBroker = new ConnectionBroker();
				 Helper helper = new Helper();
				 Connection con = connectionBroker.makeConnection(sourceTargetId, null);
				 SourceTargetDef sourceTargetDef  = DBUtils.getsourceTargeDefById(sourceTargetId);
				 String dataBaseType = sourceTargetDef.getDataBase();
				 RetMessage retMessage = new RetMessage();
				 if(null == dateName || "".equals(dateName.trim())){
					 dateName ="1=1";
				 }
				 String sql = helper.getSqlByActivityKey(dataBaseType.toUpperCase(),"CHECK_BY_OWNER_AND_OWNER_AND_DATENAME");
				 String strInsert =  sql.replace("$owner", owner).replace("$tableName", tableName).replace("$dateName", dateName);
				 //$owner.$tableName $dateName
				 //String strInsert = "";
				 if("ORACLE".equalsIgnoreCase(dataBaseType) ){
					 //select count(1) from (select * from tuomin.t_test1 where rownum<=1) where name1='1' ;
					 //strInsert =  "select count(1) from (select * from "+owner+"."+tableName+" where rownum<=1) where "+dateName;
				 }else if("GREENPLUM".equalsIgnoreCase(dataBaseType) ){
					//	  strInsert = "select count(1) from (select * from "+owner+"."+tableName+" limit 1 ) ss where "+dateName;
				 }else if("AS400".equalsIgnoreCase(dataBaseType) ){
					//	  strInsert = "select count(1) from (select * from "+owner+"."+tableName+" limit 1 ) ss where "+dateName;
				 }else if("CIRRODATA".equalsIgnoreCase(dataBaseType) ){
					//	  strInsert = "select count(1) from (select * from "+owner+"."+tableName+" limit 1 ) ss where "+dateName;
				 }else if("TiDB".equalsIgnoreCase(dataBaseType) ){
					//	  strInsert = "select count(1) from (select * from "+owner+"."+tableName+" limit 1 ) ss where "+dateName;
				 }else if("SQLSERVER".equalsIgnoreCase(dataBaseType) ){
					//	  strInsert = "select count(1) from (select * from "+owner+"."+tableName+" limit 1 ) ss where "+dateName;
				 }else{
					 retMessage.setRetCode("0000");
					 retMessage.setRetMessage("暂不校验执行sql");
					 logger.info(dataBaseType.toUpperCase()+"暂不校验执行sql");
					 return retMessage;
				 }
				try{
						logger.info("校验SQL==:"+strInsert);
						 DBUtils.executeSql(strInsert, con);	
						 retMessage.setRetCode("0000");
						 retMessage.setRetMessage("验证成功！");
					 }catch(SQLException e){
						 e.getMessage();
						 retMessage.setRetCode("9999");
						 retMessage.setRetMessage(e.getMessage());
					 }finally{
						 con.close();
					 }
				 
				 return retMessage;
			 }
			 
			 /**
				 * 校验子集条件
				 * @param sourceTargetId
				 * @param owner
				 * @param tableName
				 * @param dateName  sql条件
				 * @return
				 * @throws Exception
				 */
				 public RetMessage checkdateName(String sourceTargetId,Connection con,String owner,String tableName,String dateName) throws Exception{
					 //ConnectionBroker connectionBroker = new ConnectionBroker();
					 Helper helper = new Helper();
					// Connection con = connectionBroker.makeConnection(sourceTargetId, null);
					 SourceTargetDef sourceTargetDef  = DBUtils.getsourceTargeDefById(sourceTargetId);
					 String dataBaseType = sourceTargetDef.getDataBase();
					 RetMessage retMessage = new RetMessage();
					 if(null == dateName || "".equals(dateName.trim())){
						 dateName ="1=1";
					 }
					 String sql = helper.getSqlByActivityKey(dataBaseType.toUpperCase(),"CHECK_BY_OWNER_AND_OWNER_AND_DATENAME");
					 String strInsert =  sql.replace("$owner", owner).replace("$tableName", tableName).replace("$dateName", dateName);
					 //$owner.$tableName $dateName
					 //String strInsert = "";
					 if("ORACLE".equalsIgnoreCase(dataBaseType) ){
						 //select count(1) from (select * from tuomin.t_test1 where rownum<=1) where name1='1' ;
						 //strInsert =  "select count(1) from (select * from "+owner+"."+tableName+" where rownum<=1) where "+dateName;
					 }else if("GREENPLUM".equalsIgnoreCase(dataBaseType) ){
						//	  strInsert = "select count(1) from (select * from "+owner+"."+tableName+" limit 1 ) ss where "+dateName;
					 }else if("AS400".equalsIgnoreCase(dataBaseType) ){
						//	  strInsert = "select count(1) from (select * from "+owner+"."+tableName+" limit 1 ) ss where "+dateName;
					 }else if("CIRRODATA".equalsIgnoreCase(dataBaseType) ){
						//	  strInsert = "select count(1) from (select * from "+owner+"."+tableName+" limit 1 ) ss where "+dateName;
					 }else if("TiDB".equalsIgnoreCase(dataBaseType) ){
						//	  strInsert = "select count(1) from (select * from "+owner+"."+tableName+" limit 1 ) ss where "+dateName;
					 }else if("SQLSERVER".equalsIgnoreCase(dataBaseType) ){
						//	  strInsert = "select count(1) from (select * from "+owner+"."+tableName+" limit 1 ) ss where "+dateName;
					 }else if("OBORACLE".equalsIgnoreCase(dataBaseType) ){
						 //	  strInsert = "select count(1) from (select * from "+owner+"."+tableName+" limit 1 ) ss where "+dateName;
					 }else if("OBMYSQL".equalsIgnoreCase(dataBaseType) ){
						 //	  strInsert = "select count(1) from (select * from "+owner+"."+tableName+" limit 1 ) ss where "+dateName;
					 }else if("MYSQL".equalsIgnoreCase(dataBaseType) ){
						 //	  strInsert = "select count(1) from (select * from "+owner+"."+tableName+" limit 1 ) ss where "+dateName;
					 }else{
						 retMessage.setRetCode("0000");
						 retMessage.setRetMessage("暂不校验执行sql");
						 logger.info(dataBaseType.toUpperCase()+"暂不校验执行sql");
						 return retMessage;
					 }
					try{
							logger.info("校验SQL==:"+strInsert);
							 DBUtils.executeSql(strInsert, con);	
							 retMessage.setRetCode("0000");
							 retMessage.setRetMessage("验证成功！");
						 }catch(SQLException e){
							 e.getMessage();
							 retMessage.setRetCode("9999");
							 retMessage.setRetMessage(e.getMessage());
						 }finally{
							// con.close();
						 }
					 
					 return retMessage;
				 }
			
}