package com.cirrodata.utils;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import org.apache.commons.lang.StringUtils;
import org.apache.log4j.Logger;

import com.core.utils.Helper;
import com.hive_xh.bean.HiveSqlBean;
import com.zhhr.dao.TableColumnsTaskMapper;
import com.zhhr.dao.TablePartitionTaskMapper;
import com.zhhr.entity.TablePartitionTask;
import com.zhhr.entity.TableTask;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.SpringUtil;
import com.zhhr.util.UUIDUtil;

public class CirroDataPartitionsUtil {

	Logger logger = Logger.getLogger(CirroDataPartitionsUtil.class);
	
	/**
	 * @category 获取表数据落地sql
	 * @param tableOwner
	 * @param tableName
	 * @throws Exception
	 */
	@SuppressWarnings("unchecked")
	public List<HiveSqlBean> getInsertLocalSql(String IsSysCount,
			String realPath, Connection sourceConn, TableTask tableTask,
			String hiveTargetHdfsPath, String tableColumns, String taskNo,
			String partSql) throws Exception {

		String fit_table = tableTask.getTableOwner() + "."+ tableTask.getTableName(); //组成一个整体(数据库+点+表名)
		
		List<HiveSqlBean> list = new ArrayList<HiveSqlBean>();
		//HIVE源表落文件地址
		String HIVE_SOURCE_FILE_PATH = ParamUtil.getParamValue("HIVE_XH_SOURCE_FILE_PATH");
       
		// HDFS临时文件目录
		String targetTxtFilePathPrefix = hiveTargetHdfsPath+ tableTask.getTargetTableOwner() + "/"+ tableTask.getTargetTableName() + "/";
		//文件导出字段分隔符
		//String hive_fields_separaror="\\001";
		//是否使用hiveserver2插件
	  String localTab=	"Y".equals(ParamUtil.getParamValue("HIVE_XH_HIVESERVE2_PLUG"))?" local ":"";
		if ("Y".equals(tableTask.getPartitionTable())) {
			// TODO 得到进行选择分区的数据进行脱敏()
			TablePartitionTaskMapper tptm = (TablePartitionTaskMapper) SpringUtil.getBean("tablePartitionTaskMapper");
			List<TablePartitionTask> part_checked = tptm.getCheckedTablePartitionTaskListByTableId(tableTask.getTableId());

			for (TablePartitionTask checked : part_checked) {
				
				String partition = checked.getPartitionName();
				logger.info(fit_table+"表选择了分区" + partition + "进行落地数据");

				String partition_where = "";
				String partitionParameters = "";
				
				String[] part_slash = partition.split("/", -1);
				for (String pt : part_slash) {
						String pt_name = pt.split("=")[0].toString();
						String pt_value = pt.split("=")[1].toString();
						
						partition_where += pt_name + "='" + pt_value + "' and ";
						partitionParameters += pt_name + "='" + pt_value + "',";

				}

				partition_where = StringUtils.stripEnd(partition_where.trim()," and");
				partitionParameters = StringUtils.strip(partitionParameters.trim(),",");
                //落文件路径 file_dir_path
				String file_dir_path = HIVE_SOURCE_FILE_PATH + "/" + taskNo
						+ "/" + tableTask.getTableOwner() + "/"
						+ tableTask.getTableName() + "/" + partition;
				
				HiveSqlBean bean = new HiveSqlBean();
				
				
				String paging_sql = "insert overwrite "+localTab+" directory '"
						+ file_dir_path + "'" + partSql + " select "
						+ tableColumns + " from " + fit_table + " where "
						+ partition_where + getPartitionChildCondition(checked.getChildStatement());;
			

				bean.setSql(paging_sql);
				bean.setSourceFileDirPath(file_dir_path);// 文件所在路径
				bean.setPartition(partition);
				bean.setPartition_path(partition);
				bean.setPartitionParameters(partitionParameters);
				logger.info("分区落地sql=" + paging_sql);
				bean.setPartition(true);
				bean.setDeleteTargetPartitionData(checked.getType());//清除分区数据:Y清除；N不清除
				list.add(bean);

			}
			return list;

		} else {
			// 不是分区表
			String file_dir_path = HIVE_SOURCE_FILE_PATH + "/" + taskNo + "/"+ tableTask.getTableOwner() + "/"+ tableTask.getTableName();

			String paging_sql = "insert overwrite "+localTab+" directory '"
					+ file_dir_path + "'" + partSql + " select " + tableColumns
					+ " from " + fit_table + getNoPartitionChildCondition(tableTask.getExecuteCondition());		
			HiveSqlBean bean = new HiveSqlBean();
			bean.setSql(paging_sql);
			logger.info(fit_table+"落地sql=" + paging_sql);
			bean.setPartition(false);
			bean.setTargetTempLocation(targetTxtFilePathPrefix);
			bean.setSourceFileDirPath(file_dir_path);// 文件所在路径
			list.add(bean);
		}

		return list;
	}
	
	public String getPartitionParameters(String partition) {
		String partitionParameters = "";
		if(null!=partition&&!"".equals(partition.trim()) ){
			String[] part_slash = partition.split("/", -1);
			for (String pt : part_slash) {
				String pt_name = pt.split("=")[0].toString();
				String pt_value = pt.split("=")[1].toString();
				
				partitionParameters += pt_name + "='" + pt_value + "',";
		    }
		}
		partitionParameters = StringUtils.strip(partitionParameters.trim(),",");
		return partitionParameters;
	}
	
	
	/**
	 * @category 获取表数据落地sql
	 * @param tableOwner
	 * @param tableName
	 * @throws Exception
	 */
	@SuppressWarnings("unchecked")
	public List<HiveSqlBean> getInsertLocalSql1(String IsSysCount,
			String realPath, Connection sourceConn, TableTask tableTask, String tableColumns, String taskNo,
			String partSql) throws Exception {

		String fit_table = tableTask.getTableOwner() + "."+ tableTask.getTableName(); //组成一个整体(数据库+点+表名)
		
		List<HiveSqlBean> list = new ArrayList<HiveSqlBean>();
		//HIVE源表落文件地址
		String HIVE_SOURCE_FILE_PATH = ParamUtil.getParamValue("HIVE_SOURCE_FILE_PATH");
       
		// HDFS临时文件目录
		//String targetTxtFilePathPrefix = hiveTargetHdfsPath+ tableTask.getTargetTableOwner() + "/"+ tableTask.getTargetTableName() + "/";
		//文件导出字段分隔符
		//String hive_fields_separaror="\\001";

		if ("Y".equals(tableTask.getPartitionTable())) {
			// TODO 得到进行选择分区的数据进行脱敏()
			TablePartitionTaskMapper tptm = (TablePartitionTaskMapper) SpringUtil.getBean("tablePartitionTaskMapper");
			List<TablePartitionTask> part_checked = tptm.getCheckedTablePartitionTaskListByTableId(tableTask.getTableId());

			for (TablePartitionTask checked : part_checked) {
				
				String partition = checked.getPartitionName();
				logger.info(fit_table+"表选择了分区" + partition + "进行落地数据");

				String partition_where = "";
				String partitionParameters = "";
				
				String[] part_slash = partition.split("/", -1);
				for (String pt : part_slash) {
						String pt_name = pt.split("=")[0].toString();
						String pt_value = pt.split("=")[1].toString();
						
						partition_where += pt_name + "='" + pt_value + "' and ";
						partitionParameters += pt_name + "='" + pt_value + "',";

				}

				partition_where = StringUtils.stripEnd(partition_where.trim()," and");
				partitionParameters = StringUtils.strip(partitionParameters.trim(),",");
                //落文件路径 file_dir_path
				String file_dir_path = HIVE_SOURCE_FILE_PATH + "/" + taskNo
						+ "/" + tableTask.getTableOwner() + "/"
						+ tableTask.getTableName() + "/" + partition;
				
				HiveSqlBean bean = new HiveSqlBean();
				String paging_sql = "insert overwrite local directory '"
						+ file_dir_path + "'" + partSql + " select "
						+ tableColumns + " from " + fit_table + " where "
						+ partition_where + getPartitionChildCondition(checked.getChildStatement());;
			

				bean.setSql(paging_sql);
				bean.setSourceFileDirPath(file_dir_path);// 文件所在路径
				bean.setPartition(partition);
				bean.setPartition_path(partition);
				bean.setPartitionParameters(partitionParameters);
				logger.info("分区落地sql=" + paging_sql);
				bean.setPartition(true);
				bean.setDeleteTargetPartitionData(checked.getType());//清除分区数据:Y清除；N不清除
				list.add(bean);

			}
			return list;

		} else {
			// 不是分区表
			String file_dir_path = HIVE_SOURCE_FILE_PATH + "/" + taskNo + "/"+ tableTask.getTableOwner() + "/"+ tableTask.getTableName();

			String paging_sql = "insert overwrite local directory '"
					+ file_dir_path + "'" + partSql + " select " + tableColumns
					+ " from " + fit_table + getNoPartitionChildCondition(tableTask.getExecuteCondition());		
			HiveSqlBean bean = new HiveSqlBean();
			bean.setSql(paging_sql);
			logger.info(fit_table+"落地sql=" + paging_sql);
			bean.setPartition(false);
			//bean.setTargetTempLocation(targetTxtFilePathPrefix);
			bean.setSourceFileDirPath(file_dir_path);// 文件所在路径
			list.add(bean);
		}

		return list;
	}
	
	/**
	 * @category HDP Hive库到文件    获取表数据落地sql
	 * @param tableOwner
	 * @param tableName
	 * @throws Exception
	 */
	@SuppressWarnings("unchecked")
	public List<HiveSqlBean> getInsertLocalSql2(String IsSysCount,
			String realPath, Connection sourceConn, TableTask tableTask, String tableColumns, String taskNo,
			String partSql) throws Exception {

		String fit_table = tableTask.getTableOwner() + "."+ tableTask.getTableName(); //组成一个整体(数据库+点+表名)
		
		List<HiveSqlBean> list = new ArrayList<HiveSqlBean>();
		//HIVE源表落文件地址
		String HIVE_SOURCE_FILE_PATH = ParamUtil.getParamValue("HIVE_SOURCE_FILE_PATH");

		if ("Y".equals(tableTask.getPartitionTable())) {
			// TODO 得到进行选择分区的数据进行脱敏()
			TablePartitionTaskMapper tptm = (TablePartitionTaskMapper) SpringUtil.getBean("tablePartitionTaskMapper");
			List<TablePartitionTask> part_checked = tptm.getCheckedTablePartitionTaskListByTableId(tableTask.getTableId());

			for (TablePartitionTask checked : part_checked) {
				
				String partition = checked.getPartitionName();
				logger.info(fit_table+"表选择了分区" + partition + "进行落地数据");

				String partition_where = "";
				String partitionParameters = "";
				
				String[] part_slash = partition.split("/", -1);
				for (String pt : part_slash) {
						String pt_name = pt.split("=")[0].toString();
						String pt_value = pt.split("=")[1].toString();					
						partition_where += pt_name + "='" + pt_value + "' and ";
						partitionParameters += pt_name + "='" + pt_value + "',";
				}

				partition_where = StringUtils.stripEnd(partition_where.trim()," and");
				partitionParameters = StringUtils.strip(partitionParameters.trim(),",");
                //落文件路径 file_dir_path
				String file_dir_path = HIVE_SOURCE_FILE_PATH + "/" + taskNo
						+ "/" + tableTask.getTableOwner() + "/"
						+ tableTask.getTableName() + "/" + partition;
				
				HiveSqlBean bean = new HiveSqlBean();
				String paging_sql = "insert overwrite local directory '"
						+ file_dir_path + "'" + partSql + " select "
						+ tableColumns + " from " + fit_table + " where "
						+ partition_where + getPartitionChildCondition(checked.getChildStatement());;
			

				bean.setSql(paging_sql);
				bean.setSourceFileDirPath(file_dir_path);// 文件所在路径
				bean.setPartition(partition);
				bean.setPartition_path(partition);
				bean.setPartitionParameters(partitionParameters);
				logger.info("分区落地sql=" + paging_sql);
				bean.setPartition(true);
				bean.setDeleteTargetPartitionData(checked.getType());//清除分区数据:Y清除；N不清除
				list.add(bean);

			}
			return list;

		} else {
			// 不是分区表
			String file_dir_path = HIVE_SOURCE_FILE_PATH + "/" + taskNo + "/"+ tableTask.getTableOwner() + "/"+ tableTask.getTableName();

			String paging_sql = "insert overwrite local directory '"
					+ file_dir_path + "'" + partSql + " select " + tableColumns
					+ " from " + fit_table + getNoPartitionChildCondition(tableTask.getExecuteCondition());		
			HiveSqlBean bean = new HiveSqlBean();
			bean.setSql(paging_sql);
			logger.info(fit_table+"落地sql=" + paging_sql);
			bean.setPartition(false);
			bean.setSourceFileDirPath(file_dir_path);// 文件所在路径
			list.add(bean);
		}
     	return list;
	}
	
	/**
	 * 非分区表拼接where后子条件
	 * @param executeCondition
	 * @return 返回非分区表子执行条件
	 */
	public String getNoPartitionChildCondition(String childCondition){
		String condition = "";
		if(null!= childCondition && !"".equals(childCondition)){
			childCondition = childCondition.trim();
			if(childCondition.length()>=4 && "and ".equalsIgnoreCase(childCondition.substring(0,4))){
				condition = " where 1=1 " + childCondition;
			}
			else if(childCondition.length()>=6 && "limit ".equalsIgnoreCase(childCondition.substring(0,6))){
				condition = " " + childCondition;
			}
			else if(childCondition.length()>=6 && "where ".equalsIgnoreCase(childCondition.substring(0,6))){
				condition = " " + childCondition;
			}
			else{
				condition = " where " + childCondition;
			}

		}
		return condition;
	}
	/**
	 * 分区表拼接where后子条件
	 * @param executeCondition
	 * @return 返回分区表子执行条件
	 */
	public String getPartitionChildCondition(String childCondition){
		String condition = "";
		if(null!= childCondition && !"".equals(childCondition)){
			childCondition = childCondition.trim();
			if(childCondition.length()>=4 && "and ".equalsIgnoreCase(childCondition.substring(0,4))){
				condition = " " + childCondition;
			}
			else if(childCondition.length()>=6 && "limit ".equalsIgnoreCase(childCondition.substring(0,6))){
				condition = " " + childCondition;
			}
			else{
				condition = " and " + childCondition;
			}

		}
		return condition;
	}
	
	/**
	 * 获取星环hive 分区表的分区信息
	 * @param taskId
	 * @param tableId
	 * @param database
	 * @param sourceConn
	 * @param tableOwner
	 * @param tableName
	 * @param subcategory  是否清空目标表数据（追加或者覆盖 ）
	 * @return List<TablePartitionTask>
	 */
	public List<TablePartitionTask> getXhHiveTablePartitionList(Helper helper,Connection sourceConn,String sourceDataBaseType,String taskId,String tableId,String tableOwner,String tableName,String subcategory) {
		logger.info("开始执行查询表分区信息！ 表名： "+tableOwner+"."+tableName);
		Statement statement = null;
		ResultSet result = null;
		//ResultSetMetaData resultMetaData = null;
		List<TablePartitionTask> part_list = new ArrayList<TablePartitionTask>();
		try {
			String queryPartitionSql = null;
			
			queryPartitionSql = helper.getSqlByActivityKey(sourceDataBaseType.toUpperCase(),"GET_TABLE_PARTITIONS_MSG");
			//queryPartitionSql = "select * from system.partitions_v where database_name='"+tableOwner+"' and table_name='"+tableName+"' order by partition_id";
			queryPartitionSql = queryPartitionSql.replace("$OWNER", tableOwner);
			queryPartitionSql = queryPartitionSql.replace("$TABLE_NAME", tableName);
			//queryPartitionSql = "show partitions "+ tableOwner + "." + tableName;
						
				logger.info("开始执行获取任表分区信息SQL:" + queryPartitionSql);
				statement = sourceConn.createStatement();
				result = statement.executeQuery(queryPartitionSql);
				int seqNum = 0;
				Date creationDate = new Date();
				while (null != result && result.next()) {
					TablePartitionTask tpt = new TablePartitionTask();
					String partitionName = result.getString("partition_name"); // partid=201701
				    String partitionKey = result.getString("partition_key");   //partid 分区列名
					String partitionValue = result.getString("partition_value"); //201701
					//logger.info("分区名："+partitionName+"分区key："+partitionKey+"分区值："+partitionValue);
					tpt.setSeq(seqNum++);
					tpt.setPartitionName(partitionName);
					tpt.setAttribute1(partitionKey);
					tpt.setAttribute2(partitionValue);
					tpt.setTaskId(taskId);
					tpt.setTableId(tableId);
					tpt.setTableName(tableName);
					tpt.setTableOwner(tableOwner);
				    tpt.setPartitionId(UUIDUtil.getUUID());
					tpt.setCreationDate(creationDate);
					if(null != subcategory){//hive库到文件中subcategory为null
						tpt.setType(subcategory);
					}
					tpt.setStatus("Y");
					part_list.add(tpt);
				}	
				
		} catch (Exception e) {
			logger.error("查询分区信息失败！---用户："+tableOwner+"---表名： "+tableName);
			logger.error("异常信息：：" + e.getMessage());
			e.printStackTrace();
		} finally {
		    try {
				if (null != result) {
					result.close();	
				}
				result = null;
				if (null != statement) {
					statement.close();
				}
				statement = null;
			  } catch (SQLException e) {
			    logger.error(e.getMessage());
				//e.printStackTrace();
			  }
		}
		return part_list;
	}
	
	public void UpdatePartitionColumnInfo(TableColumnsTaskMapper tctm,Connection sourceConn,String sourceDataBaseType,String tableId,String tableOwner,String tableName) {
		
		//Helper helper = new Helper();
		Statement statement = null;
		ResultSet result = null;
		//String sql_column = helper.getSqlByActivityKey(sourceDataBaseType.toUpperCase(),"GET_TABLE_COLUMNS_MSG");
		//sql_column = sql_column.replace("$OWNER", tableOwner);
		//sql_column = sql_column.replace("$TABLENAME", tableName);
		String sql_column = "desc "+tableOwner+"."+tableName;

		logger.info("获取分区表--分区列的信息更新到二元库！ 表名： "+tableOwner+"."+tableName);
		try {
			statement = sourceConn.createStatement();
			result = statement.executeQuery(sql_column);
			int start_partition=0; 
			while (result.next()) {	
					String columnName = result.getString("col_name");
					if(null==columnName || "".equalsIgnoreCase(columnName.trim())){
						continue;
					}
					//抓取分区字段
					if(null!=columnName && "# Partition Information".equalsIgnoreCase(columnName)){
						++start_partition;
						continue;
					}
					//跳过#开头的列
					if("#".equals(columnName.substring(0, 1))){
						continue;
					}
					if(start_partition>0){
						tctm.modifyColumnDescription(tableId, columnName, "partition_key");
						continue;
					}
			}
		} catch (SQLException e) {
			logger.error("获取分区表: "+tableOwner+"."+tableName+"--分区列的信息失败！");
			e.printStackTrace();
		}finally {
		    try {
				if (null != result) {
					result.close();	
				}
				result = null;
				if (null != statement) {
					statement.close();
				}
				statement = null;
			  } catch (SQLException e) {
			    logger.error(e.getMessage());
				//e.printStackTrace();
			  }
		}
	}
}