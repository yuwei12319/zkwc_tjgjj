package com.cirrodata.utils;

import java.net.URLDecoder;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.apache.commons.lang.StringUtils;
import org.apache.log4j.Logger;

import com.core.utils.DBUtils;
import com.hive_xh.bean.HiveSqlBean;
import com.zhhr.entity.TableTask;

public class CirroDataPagingUtil {
	 Logger logger = Logger.getLogger(CirroDataPagingUtil.class);
	
	@SuppressWarnings("unchecked")
	public List<HiveSqlBean> getTableAllSql(String IsSysCount,
			String realPath, Connection sourceConn, TableTask tableTask,
			String hiveTargetHdfsPath, Long total,
			String targetTxtFilePathPrefix) throws Exception {
		List<HiveSqlBean> list = new ArrayList<HiveSqlBean>();
		if ("Y".equals(tableTask.getPartitionTable())) {
			// 是分区表
			Statement source_statement = sourceConn.createStatement();
			ResultSet rs = source_statement.executeQuery("show partitions "+ tableTask.getTableOwner() + "."+ tableTask.getTableName());
			
			Map<String, String> parameters_Map = new LinkedHashMap<String, String>();
			while (null != rs && rs.next()) {

				List<String> part_list = new ArrayList<String>();

				String maskPartition = "";// 用于记录分区字段是脱敏的字段
				// partition
				String partition = rs.getString("partition");
				String partition_where = "";
				String tempHDFSPath = targetTxtFilePathPrefix;
				String parameters_key = "";
				String parameters_value = "";

				if (null != partition && partition.indexOf("/") != -1) {

					String[] part = partition.split("/");
					for (String pt : part) {

						partition_where += pt.split("=")[0] + "='"
								+ pt.split("=")[1] + "' and ";
						String value = pt.split("=")[1].toString();

						part_list.add(value);
						maskPartition += pt.split("=")[0] + "=" + value + "/";
						tempHDFSPath += value + "/";
						parameters_key += pt.split("=")[0] + "='" + value
								+ "',";
						parameters_value += value + "/";

					}
					parameters_Map.put(parameters_key.substring(0,parameters_key.length() - 1), parameters_value
							.substring(0, parameters_value.length() - 1));
					maskPartition = maskPartition.substring(0, maskPartition.length() - 1);
					partition_where += " 1=1 ";

				} else {
					partition_where = partition.split("=")[0] + "='"
							+ partition.split("=")[1] + "'";
					String value = partition.split("=")[1].toString();

					part_list.add(value);
					maskPartition = partition.split("=")[0] + "=" + value;
					tempHDFSPath += value + "/";
				}

				String strQuery = "";
				long paging_number = tableTask.getSplitNumber();

				if ("Y".equals(IsSysCount)) {
					strQuery = "select count(1) from "
							+ tableTask.getTableOwner() + "."
							+ tableTask.getTableName() + " where "
							+ URLDecoder.decode(partition_where, "utf-8")+" limit 1";
					total = DBUtils.queryCount(strQuery, sourceConn);
				} else {
					strQuery = "select count(1) from "
							+ tableTask.getTableOwner() + "."
							+ tableTask.getTableName() + " where "
							+ URLDecoder.decode(partition_where, "utf-8")+" limit 1";
					total = DBUtils.queryCount(strQuery, sourceConn);
				}

				if (total <= paging_number) {
					// 如果分区查询的数量小于默认分页数，则直接查询（不使用分页）
					HiveSqlBean bean = new HiveSqlBean();
					String paging_sql = "select * from  "
							+ tableTask.getTableOwner() + "."
							+ tableTask.getTableName() + " where "
							+ URLDecoder.decode(partition_where, "utf-8");
					bean.setSql(paging_sql);
					logger.info("分区sql=" + paging_sql);
					bean.setPartition(true);
					bean.setPartitionList(part_list);
					bean.setMaskPartition(maskPartition);
					bean.setTargetTempLocation(tempHDFSPath);
					// bean.setPartition(partition);
					bean.setPartitionParametersMap(parameters_Map);
					list.add(bean);
				} else {
					// 表需线程数
					long tableThreadNum = 0l;
					if ((total % tableTask.getSplitNumber()) == 0) {// 整除
						tableThreadNum = total / tableTask.getSplitNumber();
					} else {// 有余+1
						tableThreadNum = (total / tableTask.getSplitNumber()) + 1;
					}

					for (int i = 1; i <= tableThreadNum; i++) {
						HiveSqlBean bean = new HiveSqlBean();

						String paging_sql = "select * from "+ tableTask.getTableOwner() + "."
								+ tableTask.getTableName() +
								" where " + URLDecoder.decode(partition_where, "utf-8")
								+ " and abs(hash(*)%" + tableThreadNum + ")="
								+ (i - 1);
						logger.info("分区分页sql=" + paging_sql);
						bean.setSql(paging_sql);
						bean.setPartition(true);
						bean.setPartitionList(part_list);
						bean.setMaskPartition(maskPartition);
						bean.setTargetTempLocation(tempHDFSPath);
						// bean.setPartition(partition);
						bean.setPartitionParametersMap(parameters_Map);
						list.add(bean);
					}
				}
			}
			if (null != rs) {
				rs.close();
				rs = null;
			}
			if (null != source_statement) {
				source_statement.close();
				source_statement = null;
			}
		} else {
			// 不是分区表
			String strQuery = "";
			// if(total<=0){
			if ("Y".equals(IsSysCount)) {
				strQuery = "select count(1) from " + tableTask.getTableOwner()
						+ "." + tableTask.getTableName()+" limit 1";
				total = DBUtils.queryCount(strQuery, sourceConn);
			} else {
				strQuery = "select count(1) from " + tableTask.getTableOwner()
						+ "." + tableTask.getTableName()+" limit 1";
				total = DBUtils.queryCount(strQuery, sourceConn);

			}
			if (total <= 0) {
				logger.info(tableTask.getTableOwner() + "\".\""+ tableTask.getTableName() + ">>数量量为空!");
				//return null;
			}
			// }

			long paging_number = tableTask.getSplitNumber();
			if (total <= paging_number) {
				String paging_sql = "select * from  "
						+ tableTask.getTableOwner() + "."
						+ tableTask.getTableName();
				logger.info("paging_sql=" + paging_sql);
				HiveSqlBean bean = new HiveSqlBean();
				bean.setSql(paging_sql);
				bean.setPartition(false);
				bean.setTargetTempLocation(targetTxtFilePathPrefix);
				list.add(bean);
			} else {
				// 表需线程数
				long tableThreadNum = 0l;
				if ((total % tableTask.getSplitNumber()) == 0) {// 整除
					tableThreadNum = total / tableTask.getSplitNumber();
				} else {// 有余+1
					tableThreadNum = (total / tableTask.getSplitNumber()) + 1;
				}

				for (int i = 1; i <= tableThreadNum; i++) {

					String paging_sql = "select * from "
							+ tableTask.getTableOwner() + "."
							+ tableTask.getTableName() + " where "
							+ "abs(hash(*)%" + tableThreadNum + ")=" + (i - 1);
					logger.info("paging_sql=" + paging_sql);
					HiveSqlBean bean = new HiveSqlBean();
					bean.setSql(paging_sql);
					bean.setPartition(false);
					bean.setTargetTempLocation(targetTxtFilePathPrefix);
					list.add(bean);

				}
			}
		}
		return list;
	}
	
	
	public List<HiveSqlBean> getConditionTableSql(String IsSysCount,
			String realPath, Connection sourceConn, TableTask tableTask,
			String hiveTargetHdfsPath, Long total,
			String targetTxtFilePathPrefix, String executeConditionSql)
			throws Exception {
		List<HiveSqlBean> list = new ArrayList<HiveSqlBean>();
		executeConditionSql=StringUtils.strip(executeConditionSql.trim(),";");
		String[] executeConditionSqls = executeConditionSql.split(";", -1);
		
		for (String conditionSql : executeConditionSqls) {
			logger.info("执行子集分区sql: " + conditionSql);

			String partitions = conditionSql.split("(?i) where ")[1].replace("'","");
		if ("Y".equals(tableTask.getPartitionTable())) {
			// 是分区表
			
				
				Map<String, String> parameters_Map = new LinkedHashMap<String, String>();
				
				List<String> part_list = new ArrayList<String>(); //保存分区值

				String maskPartition = "";// 用于记录分区字段是脱敏的字段
				String tempHDFSPath = targetTxtFilePathPrefix;

				String[] parts = partitions.split("(?i) and ");
				for (String pt : parts) {
						String value = pt.split("=")[1].toString().trim();
						part_list.add(value);
						tempHDFSPath += value + "/";
						maskPartition += pt.split("=")[0] + "=" + value + "/";

				}
				maskPartition = maskPartition.substring(0, maskPartition.length() - 1);
				String strQuery = "";
				long paging_number = tableTask.getSplitNumber();

				if ("Y".equals(IsSysCount)) {
					strQuery = "select count(1) from " + conditionSql.split("(?i) from ")[1].toString()+" limit 1";
					total = DBUtils.queryCount(strQuery, sourceConn);
				} else {
					strQuery = "select count(1) from " + conditionSql.split("(?i) from ")[1].toString()+" limit 1";
					total = DBUtils.queryCount(strQuery, sourceConn);
				}

				if (total <= paging_number) {
					// 如果分区查询的数量小于默认分页数，则直接查询（不使用分页）
					HiveSqlBean bean = new HiveSqlBean();
					String paging_sql = conditionSql;
					bean.setSql(paging_sql);
					logger.info("分区sql=" + paging_sql);
					bean.setPartition(true);
					bean.setPartitionList(part_list);
					bean.setMaskPartition(maskPartition);
					bean.setTargetTempLocation(tempHDFSPath);
					// bean.setPartition(partition);
					bean.setPartitionParametersMap(parameters_Map);
					list.add(bean);
				} else {
					// 表需线程数
					long tableThreadNum = 0l;
					if ((total % tableTask.getSplitNumber()) == 0) {// 整除
						tableThreadNum = total / tableTask.getSplitNumber();
					} else {// 有余+1
						tableThreadNum = (total / tableTask.getSplitNumber()) + 1;
					}

					for (int i = 1; i <= tableThreadNum; i++) {
						HiveSqlBean bean = new HiveSqlBean();

						String paging_sql = conditionSql + " and abs(hash(*)%"+ tableThreadNum + ")=" + (i - 1);
						logger.info("分区分页sql=" + paging_sql);
						bean.setSql(paging_sql);
						bean.setPartition(true);
						bean.setPartitionList(part_list);
						bean.setMaskPartition(maskPartition);
						bean.setTargetTempLocation(tempHDFSPath);
						// bean.setPartition(partition);
						bean.setPartitionParametersMap(parameters_Map);
						list.add(bean);
					}
				}

		} else {
			
			// 不是分区表
			String strQuery = "";
			// if(total<=0){
			if ("Y".equals(IsSysCount)) {
			
				 strQuery = "select count(1) from " +conditionSql.split("(?i) from ")[1].toString()+" limit 1";
				total = DBUtils.queryCount(strQuery, sourceConn);
			} else {
				 strQuery = "select count(1) from " +conditionSql.split("(?i) from ")[1].toString() +" limit 1";
				total = DBUtils.queryCount(strQuery, sourceConn);

			}
			if (total <= 0) {
				logger.info(tableTask.getTableOwner() + "\".\""
						+ tableTask.getTableName() + ">>数量量为空!");
				return null;
			}
			// }

			long paging_number = tableTask.getSplitNumber();
			if (total <= paging_number) {
				String paging_sql = conditionSql;
				logger.info("paging_sql=" + paging_sql);
				HiveSqlBean bean = new HiveSqlBean();
				bean.setSql(paging_sql);
				bean.setPartition(false);
				bean.setTargetTempLocation(targetTxtFilePathPrefix);
				list.add(bean);
			} else {
				// 表需线程数
				long tableThreadNum = 0l;
				if ((total % tableTask.getSplitNumber()) == 0) {// 整除
					tableThreadNum = total / tableTask.getSplitNumber();
				} else {// 有余+1
					tableThreadNum = (total / tableTask.getSplitNumber()) + 1;
				}

				for (int i = 1; i <= tableThreadNum; i++) {

					String paging_sql = conditionSql+ " and abs(hash(*)%" + tableThreadNum + ")=" + (i - 1);
					logger.info("paging_sql=" + paging_sql);
					HiveSqlBean bean = new HiveSqlBean();
					bean.setSql(paging_sql);
					bean.setPartition(false);
					bean.setTargetTempLocation(targetTxtFilePathPrefix);
					list.add(bean);

				}
			}
		}
		}
		return list;
	}

	
	/**
	 * 获取分页sql
	 * @param tableOwner
	 * @param tableName
	 * @throws Exception
	 * @throws Exception
	 */
	@SuppressWarnings("unchecked")
	public List<HiveSqlBean> getTableSql(String IsSysCount, String realPath,
			Connection sourceConn, TableTask tableTask,
			String hiveTargetHdfsPath) throws Exception {

		List<HiveSqlBean> list = new ArrayList<HiveSqlBean>();
		Long total = tableTask.getSourceCount() == null ? 0 : tableTask.getSourceCount();

		// HDFS临时文件目录
		String targetTxtFilePathPrefix = hiveTargetHdfsPath
				+ tableTask.getTargetTableOwner() + "/"
				+ tableTask.getTargetTableName() + "/";

		String executeConditionSql = tableTask.getExecuteCondition();

		if (null!=executeConditionSql && !"".equals(StringUtils.trim(executeConditionSql))) {
			// 条件sql
			list = getConditionTableSql(IsSysCount, realPath, sourceConn,
					tableTask, hiveTargetHdfsPath, total,
					targetTxtFilePathPrefix, executeConditionSql);
		} else {
			// 全表sql
			list = getTableAllSql(IsSysCount, realPath, sourceConn, tableTask,
					hiveTargetHdfsPath, total, targetTxtFilePathPrefix);
		}

		return list;
	}
	
	
}
