package com.core.tablePartition;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.apache.log4j.Logger;

import com.core.utils.ConnectionBroker;
import com.zhhr.dao.SourceTargetDefMapper;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.TablePartitionTask;
import com.zhhr.util.SpringUtil;
import com.zhhr.util.UUIDUtil;
import com.zhhr.vo.TablePartitionTaskBean;

//表分区获取类
public class TablePartitionUtil {
	private static Logger logger = Logger.getLogger(TablePartitionUtil.class);

	private String sourceId;
	private String tableOwner;
	private String tableName;
		
	public TablePartitionUtil() {
		super();
	}
	
	public TablePartitionUtil(String sourceId, String tableOwner,
			String tableName) {
		super();
		this.sourceId = sourceId;
		this.tableOwner = tableOwner;
		this.tableName = tableName;
	}

	Map<String, String> partitionMap = new HashMap<String, String>();
	
	/**
	 * 
	 * @param taskId
	 * @param tableId
	 * @param database
	 * @param sourceConn
	 * @param tableOwner
	 * @param tableName
	 * @param subcategory  是否清空目标表数据（追加或者覆盖 ）
	 * @return
	 */
	public List<TablePartitionTask> getTablePartitionList(String taskId,String tableId,String database,Connection sourceConn, String tableOwner,String tableName,String subcategory) {
		logger.info("开始执行查询表分区信息！ 表名： "+tableOwner+"."+tableName);
		Statement statement = null;
		ResultSet result = null;
		//ResultSetMetaData resultMetaData = null;
		List<TablePartitionTask> part_list = new ArrayList<TablePartitionTask>();
		
		try {
			
			String queryPartitionSql = null;
			String partitionNameInfo = "partition";
		  
			//String part_sql = "select count(*) NUM from ( select p.partition_id,o.object_id table_id,o.name table_name,o.schema_id,s.name  from sys.partitions p right join sys.objects o on  p.object_id= o.object_id   right join sys.schemas  s on  s.schema_id  =o.schema_id where s.name='$OWNER' and o.name='$TABLENAME') ops";
			if ("HIVE".equals(database)||"HIVE_XH".equals(database)) {
				queryPartitionSql = "show partitions "+ tableOwner + "." + tableName;
			}else if ("GREENPLUM".equals(database)){				
				queryPartitionSql = "select partitiontablename as partition from pg_partitions where schemaname='" + tableOwner + "' and tablename='"+ tableName+ "'";
			}
			/*else if ("ORACLE".equals(database)){
				queryPartitionSql = "select partition_name as partition from all_tab_partitions where table_owner='"+ tableOwner+ "' and table_name='" + tableName + "'";
			}*/
			if(queryPartitionSql ==null ) {
				return part_list;
			}
			logger.info("开始执行获取任表分区信息SQL:" + queryPartitionSql);
			statement = sourceConn.createStatement();
			result = statement.executeQuery(queryPartitionSql);
			int seqNum = 1;
			Date creationDate = new Date();
			while (null != result && result.next()) {
				TablePartitionTask tpt = new TablePartitionTask();
				String partition = result.getString(partitionNameInfo);
				tpt.setSeq(seqNum);
				tpt.setPartitionName(partition);
				tpt.setTaskId(taskId);
				tpt.setTableId(tableId);
				tpt.setTableName(tableName);
				tpt.setTableOwner(tableOwner);
			    tpt.setPartitionId(UUIDUtil.getUUID());
				tpt.setCreationDate(creationDate);
				if(null != subcategory){//hive库到文件中subcategory为null
					//tpt.setType(subcategory);
					tpt.setType("Y");
				}
				tpt.setStatus("Y");
				part_list.add(tpt);
				seqNum++;
			}	
			//resultMetaData = result.getMetaData();	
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

	public List<TablePartitionTaskBean> getTablePartitionList() {
		logger.info("开始执行查询表分区信息！ 表名： "+tableOwner+"."+tableName);
		// 根据maskCheck查库类型
		SourceTargetDefMapper sourceTargetDefMapper = (SourceTargetDefMapper) SpringUtil
				.getBean("sourceTargetDefMapper");
		SourceTargetDef sourceTargetDef = sourceTargetDefMapper
				.selectByPrimaryKey(sourceId);
		String database = sourceTargetDef.getDataBase();

		// 建立连接
		ConnectionBroker cb = new ConnectionBroker();
		Connection conn = null;
		Statement statement = null;
		ResultSet result = null;
		//ResultSetMetaData resultMetaData = null;
		List<TablePartitionTaskBean> part_list = new ArrayList<TablePartitionTaskBean>();
		
		try {
			conn = cb.makeConnection(sourceId, "");
			String queryPartitionSql = null;
			String partitionNameInfo = "partition";
		  
			//String part_sql = "select count(*) NUM from ( select p.partition_id,o.object_id table_id,o.name table_name,o.schema_id,s.name  from sys.partitions p right join sys.objects o on  p.object_id= o.object_id   right join sys.schemas  s on  s.schema_id  =o.schema_id where s.name='$OWNER' and o.name='$TABLENAME') ops";
			if ("HIVE".equals(database)) {
				queryPartitionSql = "show partitions "+ tableOwner + "." + tableName;
			}else if ("ORACLE".equals(database)){
				queryPartitionSql = "select partition_name as partition from all_tab_partitions where table_owner='"+ tableOwner+ "' and table_name='" + tableName + "'";
			}else if ("GREENPLUM".equals(database)){				
				queryPartitionSql = "select partitiontablename as partition from pg_partitions where schemaname='" + tableOwner + "' and tablename='"+ tableName+ "'";
			}
			if(queryPartitionSql ==null ) {
				return part_list;
			}
			logger.info("开始执行获取任表分区信息SQL:" + queryPartitionSql);
			statement = conn.createStatement();
			result = statement.executeQuery(queryPartitionSql);
			int seqNum = 1;
			while (null != result && result.next()) {
				TablePartitionTaskBean tPartitionTBean = new TablePartitionTaskBean();
				String partition = result.getString(partitionNameInfo);
				tPartitionTBean.setSeq(seqNum);
				tPartitionTBean.setPartitionName(partition);
				part_list.add(tPartitionTBean);
				seqNum++;
			}	
			//resultMetaData = result.getMetaData();	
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
				if (null != conn) {
					conn.close();
				}
				conn = null;
			  } catch (SQLException e) {
			    logger.error(e.getMessage());
				//e.printStackTrace();
			  }
		}
		return part_list;
	}
	
	
}
