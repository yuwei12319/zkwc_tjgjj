package com.hive.utils;

import java.sql.Connection;
import java.util.ArrayList;
import java.util.List;

import org.apache.commons.lang.StringUtils;
import org.apache.log4j.Logger;

import com.hive.bean.HiveSqlBean;
import com.zhhr.dao.TablePartitionTaskMapper;
import com.zhhr.entity.TablePartitionTask;
import com.zhhr.entity.TableTask;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.SpringUtil;

public class PartitionsUtil {

	Logger logger = Logger.getLogger(PartitionsUtil.class);
	private static final String TEMPTABLESUFFIX="_hrtemp";
	//private static final String TEMPTABLESUFFIX="";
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
		//String fit_temp_table = tableTask.getTableOwner() + "."+ tableTask.getTableName()+TEMPTABLESUFFIX; //组成一个整体(数据库+点+表名)
	
		List<HiveSqlBean> list = new ArrayList<HiveSqlBean>();
		//HIVE源表落文件地址
		String HIVE_SOURCE_FILE_PATH = ParamUtil.getParamValue("HIVE_SOURCE_FILE_PATH");
		//是否使用hiveserver2插件
		String local = "Y".equals(ParamUtil.getParamValue("HIVE_HIVESERVE2_PLUG"))? " local ":"";
		// HDFS临时文件目录
		String targetTxtFilePathPrefix = hiveTargetHdfsPath+ tableTask.getTargetTableOwner() + "/"+ tableTask.getTargetTableName() + "/";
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
				String suffixPath= "/" + taskNo+ "/" + tableTask.getTableOwner() + "/"+ tableTask.getTableName() + "/" + partition;
				String file_dir_path = HIVE_SOURCE_FILE_PATH +suffixPath;
				String  templocalPath =HIVE_SOURCE_FILE_PATH+suffixPath;
				HiveSqlBean bean = new HiveSqlBean();
				String paging_sql = "insert overwrite "+local+" directory '"
						+ file_dir_path + "'" + partSql + " select "
						+ tableColumns + " from " + fit_table + " where "
						+ partition_where + getPartitionChildCondition(checked.getChildStatement());
//insert overwrite  table tb_orc2 partition(month='12',year='2018') select id , name ,phone , addr  from tb_partition where month='201908' ;
				String tempTable=tableTask.getTargetTableOwner()+"."+tableTask.getTargetTableName()+"_"+checked.getSeq()+TEMPTABLESUFFIX;
						String insertSql = "insert overwrite table "+tableTask.getTargetTableOwner()+"."+tableTask.getTargetTableName() +" partition ( "
								+ partitionParameters + " )  select "
								+ tableColumns + " from " + tempTable ;
						String createTempTable="create table IF NOT EXISTS "+tempTable +" as select "+ tableColumns + " from " + fit_table + " where 1>2 and "
								+ partition_where + getPartitionChildCondition(checked.getChildStatement());
						logger.info("createTempTable:"+createTempTable);
						
				bean.setSql(paging_sql);
				bean.setSourceFileDirPath(file_dir_path);// 文件所在路径
				bean.setPartition(partition);
				bean.setPartition_path(partition);
				bean.setPartitionParameters(partitionParameters);
				logger.info("分区落地sql=" + paging_sql);
				bean.setPartition(true);
				bean.setDeleteTargetPartitionData(checked.getType());//清除分区数据:Y清除；N不清除
				bean.setTempHDFSFilePath(file_dir_path);
				bean.setTemplocalFilePath(templocalPath);
				bean.setInsertSql(insertSql);
				bean.setPartitionSentence(partition_where);
				bean.setCreateTempTable(createTempTable);
				bean.setTempTable(tempTable);
				list.add(bean);

			}
			return list;

		} else {
			// 不是分区表
			String suffixPath=  "/" + taskNo + "/"+ tableTask.getTableOwner() + "/"+ tableTask.getTableName();
			String file_dir_path = HIVE_SOURCE_FILE_PATH+suffixPath;
            String  templocalPath =HIVE_SOURCE_FILE_PATH+suffixPath;
			String paging_sql = "insert overwrite "+local+" directory '"
					+ file_dir_path + "'" + partSql + " select " + tableColumns
					+ " from " + fit_table + getNoPartitionChildCondition(tableTask.getExecuteCondition());	
			String tempTable=tableTask.getTargetTableOwner()+"."+tableTask.getTargetTableName()+TEMPTABLESUFFIX;
			String insertSql = "insert overwrite table "+tableTask.getTargetTableOwner()+"."+tableTask.getTargetTableName() +
					 "   select "
					+ tableColumns + " from "+  tempTable;
			
			String createTempTable="create table "+tempTable +" as select "+ tableColumns + " from " + fit_table + " where 1>2  ";
			logger.info("createTempTable:"+createTempTable);
		
			HiveSqlBean bean = new HiveSqlBean();
			bean.setSql(paging_sql);
			logger.info(fit_table+"落地sql=" + paging_sql);
			bean.setPartition(false);
			bean.setTargetTempLocation(targetTxtFilePathPrefix);
			bean.setSourceFileDirPath(file_dir_path);// 文件所在路径
			bean.setTempHDFSFilePath(file_dir_path);
			bean.setTemplocalFilePath(templocalPath);
			bean.setInsertSql(insertSql);
			//bean.setPartitionSentence(null);
			bean.setCreateTempTable(createTempTable);
			bean.setTempTable(tempTable);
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
}