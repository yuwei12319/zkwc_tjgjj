package com.hive_xh.utils;

import java.io.IOException;
import java.io.UnsupportedEncodingException;
import java.net.URLDecoder;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.apache.commons.lang.StringEscapeUtils;
import org.apache.commons.lang.StringUtils;
import org.apache.log4j.Logger;

import beans.JavaClassReaderInterface;

import com.core.scan.MaskingInfo;
import com.core.utils.DBUtils;
import com.core.utils.Helper;
import com.core.utils.RetMsg;
import com.hive_xh.bean.HiveSqlBean;
import com.zhhr.dao.TableColumnsTaskMapper;
import com.zhhr.dao.TablePagingMapper;
import com.zhhr.dao.TablePartitionTaskMapper;
import com.zhhr.dao.TableTaskMapper;
import com.zhhr.entity.TablePaging;
import com.zhhr.entity.TablePartitionTask;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.SpringUtil;
import com.zhhr.vo.TableColumnTaskBean;

public class HiveXhHelper {
	
	 public static Logger logger = Logger.getLogger(HiveXhHelper.class);
	/**
	 * 方式一 根据源表的创建sql生成目标表的创建语句
	 */
	public static String getCreateSqlByShowResourceCreate(Connection srcCon,String sourceOwner,String srcTableName,String targetOwner,String tgtTableName){
		

		Statement st = null;
		ResultSet rst = null;
		ResultSet rs = null;

		
		String resourceTableSql="";//原sql
		String createTableSql=""; //目标创建sql
		// TODO ORC
		String table_type ="ORC";//表类型(现场确认不管什么类型最终都是orc格式)
		
		String HIVE_STORE_FORMAT = ParamUtil.getParamValue("HIVE_STORE_FORMAT");
		table_type= HIVE_STORE_FORMAT;
		
		
		boolean is_transactional= false; //是否有事务
		
		String sql = "show create table "+srcTableName;
		try {
			st = srcCon.createStatement();
			rst = st.executeQuery(sql);
			

			while(rst != null && rst.next()){
					resourceTableSql += rst.getString("createtab_stmt")+"\n"; 
				
			}
			
//			//1.判断表类型
//			if(-1!=resourceTableSql.indexOf("'org.apache.hadoop.mapred.TextInputFormat'")){
//				table_type="TEXTFILE";
//			}
//			else if(-1!=resourceTableSql.indexOf("'org.apache.hadoop.hive.ql.io.orc.OrcOutputFormat'")){
//				table_type="ORC";
//			}else{
//				table_type="ORC";	
//			}
			
			
			//2.判断是否有事务
			if(-1!=resourceTableSql.indexOf("'transactional'='true'")){
				is_transactional= true;
			}
			
			
			//3.提前STORED AS INPUTFORMAT 前面的语句
			String stored_befor =resourceTableSql.split("STORED AS INPUTFORMAT")[0].toString();//STORED AS INPUTFORMAT前面的sql
			
			
	         //创建语句去掉ROW FORMAT SERDE
			stored_befor=stored_befor.split("ROW FORMAT SERDE")[0].toString();      
			
			//目标sql= stored_befor + " STORED AS 表类型 "+ 事务（判断是否有事务）
			createTableSql=stored_befor+" STORED AS "+ table_type + (is_transactional ? " TBLPROPERTIES(\"transactional\"=\"true\")" : "");
			
			
		
          
          if(createTableSql.indexOf("WITH SERDEPROPERTIES")!=-1){//建表语句中有WITH SERDEPROPERTIES的时候处理
        	  String with_pre= createTableSql.split("WITH SERDEPROPERTIES")[0].toString();
        	  String with_after = createTableSql.split("WITH SERDEPROPERTIES")[1].toString();
        	  String stored_afer = with_after.split("STORED AS")[1].toString();
        	  createTableSql= with_pre+" STORED AS "+ stored_afer;
          }
          
          
          
        //目标表都建成内部表
         createTableSql = createTableSql.replace("CREATE EXTERNAL TABLE", "CREATE TABLE");

		  return createTableSql;
		} catch (Exception e) {
			e.printStackTrace();
			return null;
			
		}finally{
			try {
				if(st != null)
					st.close();
				if(rst != null)
					rst.close();
				if(rs != null)
					rs.close();
			} catch (Exception e2) {
				e2.printStackTrace();
			}
		}
	}
	/**
	 * 判断是否分区表
	 * 
	 * @param sourceConn
	 * @param sourceOwner
	 * @param sourceTable
	 * @return
	 */
	public static boolean isPartition(Connection sourceConn, String sourceOwner,String sourceTable) {
		boolean flag = false;
		try {
			Statement st = sourceConn.createStatement();
			String part_sql="desc "+sourceOwner+"."+sourceTable;
			ResultSet rs = st.executeQuery(part_sql);
			while (null != rs && rs.next()) {
				    String col_name = rs.getString("col_name");
				    
				    if("# Partition Information".equalsIgnoreCase(col_name)){
				    	flag = true;
				    }
					
			}
			rs.close();
			st.close();
		} catch (SQLException e) {
			flag = false;
			//e.printStackTrace();
		}
		return flag;
	}
	/**
	 * 获取分区表分区地段
	 * 
	 * @param sourceConn
	 * @param sourceOwner
	 * @param sourceTable
	 * @return
	 */
	public static List<String> getPartitionFields(Connection sourceConn,
			String sourceOwner, String sourceTable) {
		boolean flag = false;
		List<String> list = new ArrayList<String>();
		try {
			Statement st = sourceConn.createStatement();
			String part_sql = "desc " + sourceOwner + "." + sourceTable;
			ResultSet rs = st.executeQuery(part_sql);
			while (null != rs && rs.next()) {
				String col_name = rs.getString("col_name");
				if ("# Partition Information".equalsIgnoreCase(col_name)) {
					flag = true;
					continue;
				}
				if (flag) {
					if (!"#col_name".equalsIgnoreCase(col_name.replace(" ", ""))&& (!"".equals(col_name))) {
						list.add(col_name);
					}
				}
			}
			rs.close();
			st.close();
		} catch (SQLException e) {
			flag = false;
			// e.printStackTrace();
		}
		return list;
	}
	
	 /**
	 * 获取Hive表的字段名称
	 * @param IsSysCount
	 * @param tableOwner
	 * @param tableName
	 * @param sourceConn
	 * @returnl
	 * @throws SQLException
	 */
	public static long getTableCount(String IsSysCount,String tableOwner,String tableName,Connection sourceConn) throws SQLException{
		
		boolean isPartition = HiveXhHelper.isPartition(sourceConn, tableOwner,tableName);
		String sql = "";
		Statement statement = null;
		ResultSet rstSrc = null;
	    long total_num=0;//表总行数
		 try {
			 statement = sourceConn.createStatement();
			 if(isPartition){
				 // 获取分区表的数量（由于生产环境会对Hive进行限制，在做查询与统计的时候必须有分区的条件）
//					List<String> part_list = HiveHelper.getShowPartitions(sourceConn, tableOwner, tableName);
//					for (String partitions : part_list) {
//						String partition_where = "";
//
//						if (null != partitions && partitions.indexOf("/") != -1) {
//							String[] part = partitions.split("/");
//							for (String pt : part) {
//								partition_where += pt.split("=")[0] + "='"+ pt.split("=")[1] + "' and ";
//							}
//							partition_where = partition_where.substring(0,partition_where.lastIndexOf("and"));
//
//						} else {
//							partition_where = partitions.split("=")[0] + "='"
//									+ partitions.split("=")[1] + "'";
//						}
//						sql = "select count(*) from " + tableOwner + "." + tableName+ " where " + URLDecoder.decode(partition_where,"utf-8");  ;
//
//						logger.info("获取分区表数量sql=" + sql);
//						rstSrc = statement.executeQuery(sql);
//						while ((rstSrc != null) && (rstSrc.next())) {
//							total_num += rstSrc.getLong(1);
//					}
//					}
				    StringBuffer sb = new StringBuffer();
				    List<String> part_list = HiveXhHelper.getPartitionFields(sourceConn,tableOwner, tableName);
					for (String partitionField:part_list) {
						//sb.append(partitionField).append("<>'' and ");
						sb.append(partitionField).append(" is not null and ");
				    }
					sb.append("1=1");
					sql = "select count(*) from " + tableOwner + "." + tableName+ " where " + sb.toString();
					logger.info("统计表行数sql=" + sql);
					rstSrc = statement.executeQuery(sql);
					if ((rstSrc != null) && (rstSrc.next())) {
						total_num += rstSrc.getLong(1);
				    }
			 }else{
				// 非分区表			
					if("Y".equals(IsSysCount)){
						sql = "select count(1) from "+tableOwner+"."+tableName;
					}else{
						sql = "select count(1) from "+tableOwner+"."+tableName;
					}
					logger.info("统计表行数sql=" + sql);
				      rstSrc = statement.executeQuery(sql);
						while ((rstSrc != null) && (rstSrc.next())) {
							total_num= rstSrc.getLong(1);
						}
			 }
			} catch (SQLException e) {	
				logger.error("异常信息："+e.getMessage()+"执行sql=："+sql);
				e.printStackTrace();
			} finally {
				try {
					if (rstSrc != null) {
						rstSrc.close();
					}
					rstSrc = null;
					if (statement != null) {
						statement.close();
					}
					statement = null;
				} catch (Exception e) {
					logger.error(e.getMessage());
				}
			}
			return total_num;
	}
	
	/**
	 * 获取星环Hive表的字段总数
	 * 
	 * @param IsSysCount
	 * @param tableOwner
	 * @param tableName
	 * @param sourceConn
	 * @returnl
	 * @throws SQLException
	 */
	public static long getXhTableCount(String IsSysCount, TableTask table ,Connection sourceConn) throws SQLException {

	
		String count_sql = "";
		Statement statement = null;
		ResultSet rstSrc = null;
		long total_num = 0;// 表总行数
		try {
			statement = sourceConn.createStatement();
		
			
			String condition ="";
			String executeCondition = table.getExecuteCondition();
			if(null!=executeCondition && !"".equals(executeCondition.trim())){
				condition = " where "+ executeCondition;
			}
			
			
				if ("Y".equals(IsSysCount)) {
					count_sql = "select count(1) from " + table.getTableOwner() + "."+ table.getTableName() + condition + " limit 1";
				} else {
					count_sql = "select count(1) from " + table.getTableOwner() + "."+ table.getTableName() + condition + " limit 1";
				}
				logger.info("统计表行数count_sql=" + count_sql);
				rstSrc = statement.executeQuery(count_sql);
				while ((rstSrc != null) && (rstSrc.next())) {
					total_num = rstSrc.getLong(1);
				}
			
		} catch (SQLException e) {
			logger.error("异常信息：" + e.getMessage() + "执行count_sql=：" + count_sql);
			e.printStackTrace();
		} finally {
			try {
				if (rstSrc != null) {
					rstSrc.close();
				}
				rstSrc = null;
				if (statement != null) {
					statement.close();
				}
				statement = null;
			} catch (Exception e) {
				logger.error(e.getMessage());
			}
		}
		return total_num;
	}
	/**
	 * 获取星环Hive表的字段总数
	 * 
	 * @param IsSysCount
	 * @param tableOwner
	 * @param tableName
	 * @param sourceConn
	 * @returnl
	 * @throws SQLException
	 */
	public static long getXhTableCount(String IsSysCount, String tableOwner,
			String tableName, Connection sourceConn) throws SQLException {

	
		String count_sql = "";
		Statement statement = null;
		ResultSet rstSrc = null;
		long total_num = 0;// 表总行数
		try {
			statement = sourceConn.createStatement();
		
				if ("Y".equals(IsSysCount)) {
					count_sql = "select count(1) from " + tableOwner + "."+ tableName +" limit 1";
				} else {
					count_sql = "select count(1) from " + tableOwner + "."+ tableName+" limit 1";
				}
				logger.info("统计表行数count_sql=" + count_sql);
				rstSrc = statement.executeQuery(count_sql);
				while ((rstSrc != null) && (rstSrc.next())) {
					total_num = rstSrc.getLong(1);
				}
			
		} catch (SQLException e) {
			logger.error("异常信息：" + e.getMessage() + "执行count_sql=：" + count_sql);
			e.printStackTrace();
		} finally {
			try {
				if (rstSrc != null) {
					rstSrc.close();
				}
				rstSrc = null;
				if (statement != null) {
					statement.close();
				}
				statement = null;
			} catch (Exception e) {
				logger.error(e.getMessage());
			}
		}
		return total_num;
	}
	
		/**
		 * 获取分页执行sql
		 * @param tableOwner
		 * @param tableName
		 * @param columns
		 * @param splitNumber
		 * @param sourceConn
		 * @return
		 * @throws SQLException
		 */
		public static List<String> getPagingTableSQL(TableTask tableTask,String IsSysCount,String tableOwner,String tableName,String columns,long splitNumber,Connection sourceConn ,long total) throws SQLException{
			

			 String  tableColumns=getTableColumns( tableTask) ;
			String strQuery = "";
			List<String> list = new  ArrayList<String>();
			
			if(total<=0){
				if("Y".equals(IsSysCount)){
					strQuery = "select count(1) from "+tableOwner+"."+tableName;
					total = DBUtils.queryCount(strQuery, sourceConn);
				}
				
				if(total<=0){
					logger.info(tableOwner+"\".\""+tableName+">>数量量为空!");
					return null;
				}
			}

			long paging_number = splitNumber ;
			if(total<= paging_number){
				String paging_sql ="select "+tableColumns+" from  "+tableOwner+"."+tableName;
				logger.info("paging_sql="+paging_sql);
				list.add(paging_sql);
				return list;
			}
			//表需线程数
			long tableThreadNum = 0l;
			if((total%splitNumber)==0){//整除
				tableThreadNum=total / splitNumber;
			}else{//有余+1
				tableThreadNum = (total / splitNumber) + 1;
			}
			
			for (int i = 1; i <= tableThreadNum; i++) {
				//待优化
				//select * from ( select row_number() over() row_number,* from zhhr_orc) as temp where row_number between 1 and 5
				//String paging_sql ="select * from (select row_number() over() row_number,* from "+tableOwner+"."+tableName+ " ) as temp where row_number between "+((i-1)*splitNumber+1)+" and  "+ i*splitNumber;
				String paging_sql ="select "+tableColumns+" from "+tableOwner+"."+tableName+" where "+"abs(hash(*)%"+tableThreadNum+")="+(i-1);
				logger.info("paging_sql="+paging_sql);
				list.add(paging_sql);
			}
			
			return list;
		
		}
		
		/**得到分区表分区信息
		 * @param sourceConn
		 * @param tableOwner
		 * @param tableName
		 * @return
		 */
		public static List<String> getShowPartitions(Connection sourceConn,String tableOwner,String tableName){
			List<String> part_list = new  ArrayList<String>();
			Statement source_statement =null;
			try {
				source_statement = sourceConn.createStatement();
				ResultSet rs = source_statement.executeQuery("show partitions "+tableOwner+"."+tableName);
				while(null!=rs && rs.next()){
					//partition
					String partition = rs.getString("partition");
					part_list.add(partition);
			    }
				if(null!=rs){
					rs.close();
				}
			} catch (SQLException e) {
				e.printStackTrace();
			}
			finally{
				if(null!=source_statement){
					try {
						source_statement.close();
					} catch (SQLException e) {
						e.printStackTrace();
					}
				}
			}
			
			return part_list;
		}
		
		
		
		/**
		 * 获取分区分页执行sql
		 * @param tableOwner
		 * @param tableName
		 * @param columns
		 * @param splitNumber
		 * @param sourceConn
		 * @return
		 * @throws SQLException
		 */
		public static List<String> getPartitionsPagingTableSQL(String IsSysCount,String tableOwner,String tableName,String columns,long splitNumber,Connection sourceConn ,long total) throws SQLException{
			
			List<String> list = new  ArrayList<String>();
			
			Statement source_statement = sourceConn.createStatement();
			ResultSet rs = source_statement.executeQuery("show partitions "+tableOwner+"."+tableName);
			
			
			while(null!=rs && rs.next()){
				//partition
				String partition = rs.getString("partition");
				
				String strQuery = "";
				
				if(total<=0){
					if("Y".equals(IsSysCount)){
						strQuery = "select count(1) from "+tableOwner+"."+tableName+" where "+partition;
						total = DBUtils.queryCount(strQuery, sourceConn);
					}else{
						strQuery = "select count(1) from "+tableOwner+"."+tableName+" where "+partition;
						total = DBUtils.queryCount(strQuery, sourceConn);
					}
					
					if(total<=0){
						logger.info(tableOwner+"\".\""+tableName+">>数量量为空!");
						continue;
					}
				}
				//表需线程数
				long tableThreadNum = 0l;
				if((total%splitNumber)==0){//整除
					tableThreadNum=total / splitNumber;
				}else{//有余+1
					tableThreadNum = (total / splitNumber) + 1;
				}
				
				for (int i = 1; i <= tableThreadNum; i++) {
					//待优化
					//select * from ( select row_number() over() row_number,* from zhhr_orc) as temp where row_number between 1 and 5
					String thread_sql ="select * from (select row_number() over() row_number,* from "+tableOwner+"."+tableName+" where "+partition+ " ) as temp where row_number between "+((i-1)*splitNumber+1)+" and  "+ i*splitNumber;
					logger.info("thread_sql="+thread_sql);
					list.add(thread_sql);
				}
			}
			
			if(null!=rs){
			   rs.close();
			   rs = null;
			}
			if(null!=source_statement){
				source_statement.close();
				source_statement=null;
			}
			
			return list;
		
		}
		/**
		 * 获取分区分页执行bean(HiveSqlBean)
		 * @param tableOwner
		 * @param tableName
		 * @param columns
		 * @param splitNumber
		 * @param sourceConn
		 * @return
		 * @throws Exception 
		 */
		public static List<HiveSqlBean> getHiveSqlBeanPartitionsPagingTableSQL(TableTask tableTask,String IsSysCount,String tableOwner,String tableName,String columns,long splitNumber,Connection sourceConn ,long total,List<String> colNames ,JavaClassReaderInterface[] clReader) throws Exception{
			
			List<HiveSqlBean> list = new  ArrayList<HiveSqlBean>();
			
			Statement source_statement = sourceConn.createStatement();
			ResultSet rs = source_statement.executeQuery("show partitions "+tableOwner+"."+tableName);
			
			 String  tableColumns=getTableColumns( tableTask) ;
			
			while(null!=rs && rs.next()){
				
				List<String> part_list  = new ArrayList<String> ();
				String maskPartition  ="";//用于记录分区字段是脱敏的字段
				//partition
				String partition = rs.getString("partition");
				String partition_where = "";
				int index = -1;
				if(null!=partition && partition.indexOf("/")!=-1){
					
					String[] part = partition.split("/");
					for(String pt : part){
						
						partition_where += pt.split("=")[0]+"='"+pt.split("=")[1]+"' and ";
						index = colNames.indexOf(pt.split("=")[0]);// 检查是否脱敏列
						String value=pt.split("=")[1].toString();
						/*if (index >= 0) {
							value=clReader[index].encrypt(pt.split("=")[1].toString());
						}*/
						part_list.add(value);
						maskPartition+=pt.split("=")[0]+"="+value+"/";
					}
					maskPartition=maskPartition.substring(0,maskPartition.length()-1);
					partition_where += " 1=1 ";
					
				}else{
					partition_where = partition.split("=")[0]+"='"+partition.split("=")[1]+"'";
					index = colNames.indexOf(partition.split("=")[0].toString());// 检查是否脱敏列
					String value=partition.split("=")[1].toString();
					/*if (index >= 0) {
						value=clReader[index].encrypt(partition.split("=")[1].toString());
					}*/
					part_list.add(value);
					maskPartition=partition.split("=")[0]+"="+value;
				}
				
				
				
				String strQuery = "";
				long paging_number = splitNumber ;

				if("Y".equals(IsSysCount)){
					strQuery = "select count(1) from "+tableOwner+"."+tableName+" where "+URLDecoder.decode(partition_where,"utf-8");
					total = DBUtils.queryCount(strQuery, sourceConn);
				}else{
					strQuery = "select count(1) from "+tableOwner+"."+tableName+" where "+URLDecoder.decode(partition_where,"utf-8");
					total = DBUtils.queryCount(strQuery, sourceConn);
				}

				
				if(total<= paging_number){
					//如果分区查询的数量小于默认分页数，则直接查询（不使用分页）
					HiveSqlBean bean = new HiveSqlBean();
					
					String paging_sql ="select "+tableColumns+" from  "+tableOwner+"."+tableName+" where "+URLDecoder.decode(partition_where,"utf-8") ;
					bean.setSql(paging_sql);
					logger.info("分区sql="+paging_sql);
					bean.setPartition(true);
					bean.setPartitionList(part_list);
					bean.setMaskPartition(maskPartition);
					list.add(bean);
				}
				else{
						//表需线程数
						long tableThreadNum = 0l;
						if((total%splitNumber)==0){//整除
							tableThreadNum=total / splitNumber;
						}else{//有余+1
							tableThreadNum = (total / splitNumber) + 1;
						}
						
						for (int i = 1; i <= tableThreadNum; i++) {
							HiveSqlBean bean = new HiveSqlBean();
							String paging_sql ="";
							//待优化
							//select * from ( select row_number() over() row_number,* from zhhr_orc) as temp where row_number between 1 and 5
							//paging_sql ="select * from (select row_number() over() row_number,* from "+tableOwner+"."+tableName+" where "+partition_where+ " ) as temp where row_number between "+((i-1)*splitNumber+1)+" and  "+ i*splitNumber;
							paging_sql ="select "+tableColumns+" from "+tableOwner+"."+tableName+" where "+URLDecoder.decode(partition_where,"utf-8")+" and abs(hash(*)%"+tableThreadNum+")="+(i-1);
							logger.info("分区分页sql="+paging_sql);
							bean.setSql(paging_sql);
							bean.setPartition(true);
							bean.setPartitionList(part_list);
							bean.setMaskPartition(maskPartition);
							list.add(bean);
						}
				}
				

			}
			
			if(null!=rs){
			   rs.close();
			   rs = null;
			}
			if(null!=source_statement){
				source_statement.close();
				source_statement=null;
			}
			
			return list;
		
		}
		
		/**
		 * 获取分区分页执行bean(HiveXhSqlBean)
		 * 
		 * @param tableOwner
		 * @param tableName
		 * @param columns
		 * @param splitNumber
		 * @param sourceConn
		 * @return
		 * @throws Exception
		 */
		public static List<HiveSqlBean> getXhHiveSqlBeanByPartitionPaging(TableTask table,long sourceTableCount,Connection sourceConn) throws Exception {

			String tableColumns = getTableColumns(table);
			String IsSysCount = table.getIsSysCount();
			String tableOwner = table.getTableOwner();
			String tableName = table.getTableName();
			long paging_number = table.getSplitNumber();
			long total = 0l;
			total=sourceTableCount;
			List<HiveSqlBean> part_list = new ArrayList<HiveSqlBean>();

			// TODO 得到进行选择分区的数据进行脱敏()
			TablePartitionTaskMapper tptm = (TablePartitionTaskMapper) SpringUtil.getBean("tablePartitionTaskMapper");
			List<TablePartitionTask> part_checked = tptm.getCheckedTablePartitionTaskListByTableId(table.getTableId());
			if(part_checked.size()<=0) {
				logger.error("分区分页时 获取表"+tableOwner+"."+tableName+" 分区数据失败！");
			}
			if(part_checked.size()>0) {
				for (TablePartitionTask checked : part_checked) {
					String partition = checked.getPartitionName();

					String maskPartition = "";// 用于记录分区字段是脱敏的字段
					
					String partition_where = "";

					if (partition.indexOf("/") != -1) {
						String[] part = partition.split("/", -1);
						for (String pt : part) {
							String pt_name = pt.split("=")[0].toString();
							String pt_value = pt.split("=")[1].toString();
							partition_where += pt_name + "='" + pt_value + "' and ";
							
							maskPartition += pt_name + "=" + pt_value + "/";
						}
						maskPartition = maskPartition.substring(0,maskPartition.length() - 1);
					} else {
						String pt_name = partition.split("=")[0].toString();
						String pt_value = partition.split("=")[1].toString();
						partition_where += pt_name + "='" + pt_value + "' ";
						maskPartition += pt_name + "=" + pt_value ;
					}

					partition_where = StringUtils.stripEnd(partition_where.trim()," and");
					// 获取分区后的while 条件
					XhPartitionsUtil xhpu = new XhPartitionsUtil();
					String childSql =  xhpu.getPartitionChildCondition(checked.getChildStatement());
					
					
					String strQuery = "";
					if ("Y".equals(IsSysCount)) {
						if(null!=childSql&&!"".equals(childSql)) {
							strQuery = "select count(1) from " + tableOwner + "."+ tableName + " where "+ URLDecoder.decode(partition_where, "utf-8")+childSql;
							total = DBUtils.queryCount(strQuery, sourceConn);
						}else{
							strQuery = "select count(1) from " + tableOwner + "."+ tableName + " where "+ URLDecoder.decode(partition_where, "utf-8");
							total = DBUtils.queryCount(strQuery, sourceConn);
						}
					} else {
						if(null!=childSql&&!"".equals(childSql)) {
							strQuery = "select count(1) from " + tableOwner + "."+ tableName + " where "+ URLDecoder.decode(partition_where, "utf-8")+childSql;
							total = DBUtils.queryCount(strQuery, sourceConn);
						}else{
							strQuery = "select count(1) from " + tableOwner + "."+ tableName + " where "+ URLDecoder.decode(partition_where, "utf-8");
							total = DBUtils.queryCount(strQuery, sourceConn);
						}
					}

					if (total <= paging_number) {
						// 如果分区查询的数量小于默认分页数，则直接查询（不使用分页）
						HiveSqlBean bean = new HiveSqlBean();
						String paging_sql = "select " + tableColumns + " from  "
								+ tableOwner + "." + tableName + " where "
								+ URLDecoder.decode(partition_where, "utf-8") + childSql;
						bean.setSql(paging_sql);
						logger.info("分区sql=" + paging_sql);
						bean.setPartition(true);
						bean.setMaskPartition(maskPartition);
						part_list.add(bean);
					} else {
						// 表需线程数
						long tableThreadNum = 0l;
						if ((total % paging_number) == 0) {// 整除
							tableThreadNum = total / paging_number;
						} else {// 有余+1
							tableThreadNum = (total / paging_number) + 1;
						}
						long startLineNum = 0l;
						for (int i = 1; i <= tableThreadNum; i++) {
							HiveSqlBean bean = new HiveSqlBean();
							String paging_sql = "";
							// 待优化
							paging_sql = "select " + tableColumns + " from "+ tableOwner + "." + tableName + " where "+ URLDecoder.decode(partition_where, "utf-8")
									+ childSql+ " limit " + startLineNum + ","+ paging_number;
							logger.info("分区分页sql=" + paging_sql);
							bean.setSql(paging_sql);
							bean.setPartition(true);
							bean.setMaskPartition(maskPartition);
							part_list.add(bean);
							startLineNum = startLineNum + paging_number;
						}
					}	
				}
			}else {
				part_list = HiveXhHelper.getXhHiveSqlBeanByPaging(table, sourceTableCount, sourceConn);
			}
			return part_list;
		}
		
		/**
		 * 获取分页执行sql (hiveXhSqlBean)
		 * @param tableOwner
		 * @param tableName
		 * @param columns
		 * @param splitNumber
		 * @param sourceConn
		 * @return
		 * @throws SQLException
		 */
		public static List<HiveSqlBean> getXhHiveSqlBeanByPaging(TableTask table,long sourceTableCount,Connection sourceConn) throws SQLException{
			String  tableColumns=getTableColumns(table) ;
			String strQuery = "";
			List<HiveSqlBean> list = new  ArrayList<HiveSqlBean>();
			//条件语句
			String sqlString = getTableChildCondition(table.getExecuteCondition());
			String IsSysCount = table.getIsSysCount();
			String tableOwner = table.getTableOwner();
			String tableName = table.getTableName();
			long paging_number = table.getSplitNumber();
			long total = 0l;
			total=sourceTableCount;
			if(total<=0){
				if("Y".equals(IsSysCount)){
					strQuery = "select count(1) from "+tableOwner+"."+tableName ;
					total = DBUtils.queryCount(strQuery, sourceConn);
				}else {
					strQuery = "select count(1) from "+tableOwner+"."+tableName;
					total = DBUtils.queryCount(strQuery, sourceConn);
				}
				if(total<=0){
					logger.info(tableOwner+"\".\""+tableName+">>数量量为空!");
					return null;
				}
			}

			if(total<= paging_number){
				HiveSqlBean bean = new HiveSqlBean();
				String paging_sql ="select "+tableColumns+" from  "+tableOwner+"."+tableName +" "+ sqlString;
				logger.info("paging_sql="+paging_sql);
				bean.setSql(paging_sql);
				list.add(bean);
			}else {
				//表需线程数
				long tableThreadNum = 0l;
				long startLineNum = 0l;
				if((total%paging_number)==0){//整除
					tableThreadNum=total / paging_number;
				}else{//有余+1
					tableThreadNum = (total / paging_number) + 1;
				}
				
				for (int i = 1; i <= tableThreadNum; i++) {
					HiveSqlBean bean = new HiveSqlBean();
					//待优化
					//select * from ( select row_number() over() row_number,* from zhhr_orc) as temp where row_number between 1 and 5
					//String paging_sql ="select * from (select row_number() over() row_number,* from "+tableOwner+"."+tableName+ " ) as temp where row_number between "+((i-1)*splitNumber+1)+" and  "+ i*splitNumber;
					//String paging_sql ="select "+tableColumns+" from "+tableOwner+"."+tableName+" where "+"abs(hash(*)%"+tableThreadNum+")="+(i-1);
					String paging_sql ="select "+tableColumns+" from "+tableOwner+"."+tableName +" "+ sqlString+" limit "+startLineNum+","+paging_number;
					logger.info("paging_sql="+paging_sql);
					bean.setSql(paging_sql);
					list.add(bean);
					startLineNum=startLineNum+paging_number;
				}
			}
				
			return list;
		}

		/**
		 * 落hdfs的sql线程(一表只一个线程)
		 * @param tableOwner
		 * @param tableName
		 */
		public static List<String> getTableSql_singleThread(String tableOwner,String tableName){
			
			List<String> list = new  ArrayList<String>();
            String thread_sql ="select * from  "+tableOwner+"."+tableName;
			logger.info("land hdfs single sql ="+thread_sql);
			list.add(thread_sql);
			return list;
		
		}
		/**
		 * 落hdfs的sql线程(多线程)
		 * @param tableOwner
		 * @param tableName
		 * @throws Exception 
		 * @throws Exception 
		 */
		@SuppressWarnings("unchecked")
		public static List<HiveSqlBean> getTableSql_multiThread(String IsSysCount,String realPath,Connection sourceConn,TableTask tableTask) throws Exception {

			List<HiveSqlBean> list = new  ArrayList<HiveSqlBean>();
			Long  total=tableTask.getSourceCount()==null?0:tableTask.getSourceCount();
			String HIVE_TARGET_HDFS_PATH = ParamUtil.getParamValue("HIVE_TARGET_HDFS_PATH");
			//HDFS临时文件目录
			String targetTxtFilePathPrefix = HIVE_TARGET_HDFS_PATH+ tableTask.getTargetTableOwner() + "/"+ tableTask.getTargetTableName()+"/";
			
			if("Y".equals(tableTask.getPartitionTable())){
				//是分区表
				Statement source_statement = sourceConn.createStatement();
				ResultSet rs = source_statement.executeQuery("show partitions "+tableTask.getTableOwner()+"."+tableTask.getTableName());
				  // 获取所有的脱敏列
				   String interfaceUrl = realPath + "/WEB-INF/classes/beans/";// set算法接口的路径
				   String LOG_FILE_PATH = ParamUtil.getParamValue("LOG_FILE_PATH");
					MaskingInfo maskingInfo = null;
					Helper helper = new Helper();
					try {
						maskingInfo = helper.getRuleAssigns(LOG_FILE_PATH,
								interfaceUrl, tableTask.getTableId());
					} catch (IOException e) {
						//logger.error(tableTask.getTableOwner() + "."+ tableTask.getTableName() + "线程"+ pagingNumber + ">>前提条件出错:" + e.getMessage());
						e.printStackTrace();
						RetMsg retMsg = new RetMsg();
						retMsg.setRetCode("9972");
						retMsg.setRetMessage("获取算法信息异常:" + e.getMessage());
					//	updateTablePagingStatus(tablePaging_id, 3);
					//	return maskPartition_set;
					}
					List colNames = (List) maskingInfo.getMaskCols();// 返回脱敏列
					// 获取所有的算法
					JavaClassReaderInterface[] clReader = (JavaClassReaderInterface[]) maskingInfo.getClReaders();
					Map<String,String> parameters_Map  = new LinkedHashMap ();
				while(null!=rs && rs.next()){
					
					List<String> part_list  = new ArrayList<String> ();
					
					
					String maskPartition  ="";//用于记录分区字段是脱敏的字段
					//partition
					String partition = rs.getString("partition");
					String partition_where = "";
					String tempHDFSPath=targetTxtFilePathPrefix;
					String parameters_key="";
					String parameters_value="";
					int index = -1;
					if(null!=partition && partition.indexOf("/")!=-1){
						
						String[] part = partition.split("/");
						for(String pt : part){
							
							partition_where += pt.split("=")[0]+"='"+pt.split("=")[1]+"' and ";
							index = colNames.indexOf(pt.split("=")[0]);// 检查是否脱敏列
							String value=pt.split("=")[1].toString();
							if (index >= 0) {
								value=clReader[index].encrypt(pt.split("=")[1].toString());
							}
							part_list.add(value);
							maskPartition+=pt.split("=")[0]+"="+value+"/";
							tempHDFSPath+=value+"/";
							parameters_key+=pt.split("=")[0]+"='"+value+"',";
							parameters_value+=value+"/";
							
						}
						parameters_Map.put(parameters_key.substring(0,parameters_key.length()-1), parameters_value.substring(0,parameters_value.length()-1));
						maskPartition=maskPartition.substring(0,maskPartition.length()-1);
						partition_where += " 1=1 ";
						
						
					}else{
						partition_where = partition.split("=")[0]+"='"+partition.split("=")[1]+"'";
						index = colNames.indexOf(partition.split("=")[0].toString());// 检查是否脱敏列
						String value=partition.split("=")[1].toString();
						if (index >= 0) {
							value=clReader[index].encrypt(partition.split("=")[1].toString());
						}
						part_list.add(value);
						maskPartition=partition.split("=")[0]+"="+value;
						tempHDFSPath+=value+"/";
					}							
					
					String strQuery = "";
					long paging_number = tableTask.getSplitNumber() ;
					
					if("Y".equals(IsSysCount)){
						strQuery = "select count(1) from "+tableTask.getTableOwner()+"."+tableTask.getTableName()+" where "+URLDecoder.decode(partition_where,"utf-8");
						total = DBUtils.queryCount(strQuery, sourceConn);
					}else{
						strQuery = "select count(1) from "+tableTask.getTableOwner()+"."+tableTask.getTableName()+" where "+URLDecoder.decode(partition_where,"utf-8");
						total = DBUtils.queryCount(strQuery, sourceConn);
					}

					
					if(total<= paging_number){
						//如果分区查询的数量小于默认分页数，则直接查询（不使用分页）
						HiveSqlBean bean = new HiveSqlBean();
						String paging_sql ="select * from  "+tableTask.getTableOwner()+"."+tableTask.getTableName()+" where "+URLDecoder.decode(partition_where,"utf-8") ;
						bean.setSql(paging_sql);
						logger.info("分区sql="+paging_sql);
						bean.setPartition(true);
						bean.setPartitionList(part_list);
						bean.setMaskPartition(maskPartition);
						bean.setTargetTempLocation(tempHDFSPath);
						//bean.setPartition(partition);
						bean.setPartitionParametersMap(parameters_Map);
						list.add(bean);
					}
					else{
							//表需线程数
							long tableThreadNum = 0l;
							if((total%tableTask.getSplitNumber())==0){//整除
								tableThreadNum=total / tableTask.getSplitNumber();
							}else{//有余+1
								tableThreadNum = (total / tableTask.getSplitNumber()) + 1;
							}
							
							for (int i = 1; i <= tableThreadNum; i++) {
								HiveSqlBean bean = new HiveSqlBean();
								String paging_sql ="";
								//待优化
								//select * from ( select row_number() over() row_number,* from zhhr_orc) as temp where row_number between 1 and 5
								paging_sql ="select * from (select row_number() over() row_number,* from "+tableTask.getTableOwner()+"."+tableTask.getTableName()+" where "+URLDecoder.decode(partition_where,"utf-8")+ " ) as temp where row_number between "+((i-1)*tableTask.getSplitNumber()+1)+" and  "+ i*tableTask.getSplitNumber();
		
								logger.info("分区分页sql="+paging_sql);
								bean.setSql(paging_sql);
								bean.setPartition(true);
								bean.setPartitionList(part_list);
								bean.setMaskPartition(maskPartition);
								bean.setTargetTempLocation(tempHDFSPath);
								//bean.setPartition(partition);
								bean.setPartitionParametersMap(parameters_Map);
								list.add(bean);
							}
					}					
				}
				if(null!=rs){
					   rs.close();
					   rs = null;
					}
					if(null!=source_statement){
						source_statement.close();
						source_statement=null;
					}
			}else{
				//不是分区表
				String strQuery = "";
				if(total<=0){
					if("Y".equals(IsSysCount)){
						strQuery = "select count(1) from "+tableTask.getTableOwner()+"."+tableTask.getTableName();
						total = DBUtils.queryCount(strQuery, sourceConn);
					}
					
					if(total<=0){
						logger.info(tableTask.getTableOwner()+"\".\""+tableTask.getTableName()+">>数量量为空!");
						return null;
					}
				}

				long paging_number = tableTask.getSplitNumber() ;
				if(total<= paging_number){
					String paging_sql ="select * from  "+tableTask.getTableOwner()+"."+tableTask.getTableName();
					logger.info("paging_sql="+paging_sql);
					HiveSqlBean bean = new HiveSqlBean();
					bean.setSql(paging_sql);
					bean.setPartition(false);
					bean.setTargetTempLocation(targetTxtFilePathPrefix);
					list.add(bean);
				}else{
				//表需线程数
				long tableThreadNum = 0l;
				if((total%tableTask.getSplitNumber())==0){//整除
					tableThreadNum=total / tableTask.getSplitNumber();
				}else{//有余+1
					tableThreadNum = (total / tableTask.getSplitNumber()) + 1;
				}
				
				for (int i = 1; i <= tableThreadNum; i++) {
					//待优化
					//select * from ( select row_number() over() row_number,* from zhhr_orc) as temp where row_number between 1 and 5
					String paging_sql ="select * from (select row_number() over() row_number,* from "+tableTask.getTableOwner()+"."+tableTask.getTableName()+ " ) as temp where row_number between "+((i-1)*tableTask.getSplitNumber()+1)+" and  "+ i*tableTask.getSplitNumber();
					logger.info("paging_sql="+paging_sql);
					HiveSqlBean bean = new HiveSqlBean();
					bean.setSql(paging_sql);
					bean.setPartition(false);
					list.add(bean);

				}
				}
			}
			return list;	
		}
		
		
		
		/**
		 * 获取Hive表字段分割符(Hive 默认分隔符为:\001)
		 * @param TableTask 
		 * @return 分隔符
		 */
		public static String getHiveFieldsTerminated(TableTask tableTask) {

		String sql = tableTask.getCreateTableSql();
		if (sql.indexOf("FIELDS TERMINATED BY") > 0) {
			// 指定分割符
			String sql_after=sql.split("FIELDS TERMINATED BY")[1];
			int fistIndex = sql_after.indexOf("'");
			int secondIndex = sql_after.indexOf("'", fistIndex + 1);
			String temp = sql_after.substring(fistIndex + 1, secondIndex);
			temp = StringEscapeUtils.unescapeJava(temp);//转义字符
			return temp;
		} else {
			// 默认分隔符
			return "\001";
		}

	}
		/**
		 * 删除hdfs文件系统中临时文件或文件夹
		 * @param targetConn 目标源
		 * @param filePath 需要删除的文件目录或文件
		 */
		public static void deleteHDFSTempFiles(Connection targetConn,String filePath){
			Statement target_statement = null;
			try {
				target_statement = targetConn.createStatement();
				String sql_rm="dfs -rm -r  "+filePath;
				logger.info("删除HDFS文件系统临时文件的sql:"+ sql_rm);
				//在hive中执行hdfs中的命令一定要注意命令前不能有空格，不然会报错。
				target_statement.executeQuery(sql_rm);			
			} catch (SQLException e) {
				logger.warn("HDFS 文件系统中没有"+filePath+"文件目录");
				//e.printStackTrace();
			}finally{
				if(null!=target_statement){
					try {
						target_statement.close();
					} catch (SQLException e) {
						e.printStackTrace();
					}
				}
			}
		}
		/**
		 * 根据参数drop目标表
		 * 
		 * @param targetConn
		 * @param tableTask
		 * @throws SQLException 
		 */
		public  static void dropTargetTableByPara(Connection targetConn, TableTask tableTask) throws SQLException {
			//try {
				Statement st_target = targetConn.createStatement();
				st_target.execute("use " + tableTask.getTargetTableOwner());// 切换到目标库

				String check_target_table = "show tables like '"+ tableTask.getTargetTableName() + "'";
				ResultSet rs_check = st_target.executeQuery(check_target_table);

				if (null != rs_check && rs_check.next()) {
					// 有目标表的情况下
					if ("Y".equalsIgnoreCase(tableTask.getRebuildTarget())) {
						// 重建目标表:N不重建;Y重建',
						// 当目标数据库有目标表清空下，先drop目标表
						String drop_sql = "drop table " + tableTask.getTargetTableName();
						logger.info("创建目标表前删除目标文件SQL:"+tableTask.getTargetTableOwner()+" "+drop_sql);
						st_target.execute(drop_sql);
					}

				}

		/*		rs_check.close();
				st_target.close();
			} catch (SQLException e) {
				e.printStackTrace();
			}*/
		}
		/**
		 * hive创建目标临时外部表
		 * @param targetConn
		 * @param tableTask
		 * @throws SQLException 
		 * @throws UnsupportedEncodingException 
		 * @throws Exception 
		 */
		public static void createExternalTargetTable(Connection sourceConn,Connection targetConn, Task task,TableTask tableTask,Map<String,String> partitionParametersMap) throws SQLException, UnsupportedEncodingException {
			  String HIVE_TARGET_HDFS_PATH = ParamUtil.getParamValue("HIVE_TARGET_HDFS_PATH");
				Statement st_target_create = targetConn.createStatement();
				st_target_create.execute("use " + tableTask.getTargetTableOwner());// 切换到目标库
				logger.info("use " + tableTask.getTargetTableOwner());

				String sql_create = tableTask.getCreateTableSql();

				if (sql_create.indexOf("STORED AS") != -1) {// 截取STORED AS前sql
					sql_create = sql_create.split("STORED AS")[0].toString();
				}

				String befor_table = sql_create.split("TABLE")[0].toString();
				String after_and_table = sql_create.substring(sql_create.indexOf("`")+1, sql_create.length()).trim();
				if (befor_table.indexOf("EXTERNAL") == -1) {
					// 截取CREATE 变成 CREATE EXTERNAL
					befor_table = befor_table.replace("CREATE", "CREATE EXTERNAL TABLE `temporary_").trim();
					sql_create = befor_table + after_and_table;
				}
			
				String path_temp = HIVE_TARGET_HDFS_PATH.split("://")[1].toString();
				String path_final =path_temp.substring(path_temp.indexOf("/"), path_temp.length());
				String sql_create_external = sql_create + "  location '"+path_final
						+ tableTask.getTargetTableOwner() + "/"
						+ tableTask.getTargetTableName() + "'";

				logger.info("创建临时目标表sql:" + sql_create_external);
				st_target_create.execute(sql_create_external);

				//分区表增加分区信息
				if ("Y".equals(tableTask.getPartitionTable())) {
				    for(Map.Entry<String, String> entry: partitionParametersMap.entrySet()){
						String partition_where=entry.getKey();
						String partition_location=entry.getValue();
						String alert_sql="alter table "+tableTask.getTargetTableOwner()+".temporary_"+tableTask.getTargetTableName()
						+" add partition "+URLDecoder.decode(partition_where,"utf-8")+" location '"+partition_location+"'";
						logger.info("alert_sql="+alert_sql);
						st_target_create.execute(alert_sql);
						
					}
				}

				st_target_create.close();

		}	
		/**
		 * hive目标创建外部表
		 * @param targetConn
		 * @param tableTask
		 * @throws SQLException 
		 * @throws UnsupportedEncodingException 
		 * @throws Exception 
		 */
		public static boolean createExternalTargetTable(Connection sourceConn,Connection targetConn, Task task,TableTask tableTask) throws SQLException, UnsupportedEncodingException  {
			      String HIVE_TARGET_HDFS_PATH = ParamUtil.getParamValue("HIVE_TARGET_HDFS_PATH");
			      boolean isExternal=false;
			      String temp=".temp_";
				Statement st_target_create = targetConn.createStatement();
				st_target_create.execute("use " + tableTask.getTargetTableOwner());// 切换到目标库
				logger.info("use " + tableTask.getTargetTableOwner());

				String sql_create = tableTask.getCreateTableSql();

				if (sql_create.indexOf("STORED AS") != -1) {// 截取STORED AS前sql
					sql_create = sql_create.split("STORED AS")[0].toString();
				}

				String befor_table = sql_create.split("TABLE")[0].toString();
				String after_and_table = sql_create.substring(sql_create.indexOf("`")+1, sql_create.length()).trim();
				if (befor_table.indexOf("EXTERNAL") == -1) {
					// 截取CREATE 变成 CREATE EXTERNAL
					befor_table = befor_table.replace("CREATE", "CREATE EXTERNAL TABLE `temp_").trim();
					sql_create = befor_table + after_and_table;
				}else{
					//外部表
					isExternal=true;
					temp=".";
				}
			
				String path_temp = HIVE_TARGET_HDFS_PATH.split("://")[1].toString();
				String path_final =path_temp.substring(path_temp.indexOf("/"), path_temp.length());
				String sql_create_external = sql_create + " STORED AS TEXTFILE  location '"+path_final
						+ tableTask.getTargetTableOwner() + "/"
						+ tableTask.getTargetTableName() + "'";

				logger.info("创建临时目标表sql:" + sql_create_external);
				st_target_create.execute(sql_create_external);

				//分区表增加分区信息
				if ("Y".equals(tableTask.getPartitionTable()) ) {
					TablePagingMapper tpm = (TablePagingMapper) SpringUtil.getBean("tablePagingMapper");
					List<TablePaging> tp_list=	tpm.getTablePagingListByTableIdAndPagingType(tableTask.getTableId(),2);
					 for(TablePaging tp:tp_list){
						 //脱敏后的分区字段
						String partition=tp.getAttribute3();
						String partition_where="";
						String partition_location="";
						
						if(null!=partition && partition.indexOf("/")!=-1){
							//2个或2个以上分区
							String[] part = partition.split("/");
							partition_where += "(";
							for(String pt : part){
								String value=pt.split("=")[1].toString();
								partition_where += pt.split("=")[0]+"='"+value+"',";							
								partition_location += value+"/";
							}
							partition_where += ")";
							partition_where = partition_where.replace(",)", ")");
						}
						else{
							//1个分区
							partition_where = "("+partition.split("=")[0]+"='"+partition.split("=")[1]+"')";
							partition_location=partition.split("=")[1].toString();
						}
						String alert_sql="alter table "+tableTask.getTargetTableOwner()+temp+tableTask.getTargetTableName()
						+" add partition "+URLDecoder.decode(partition_where,"utf-8")+" location '"+partition_location+"'";
						logger.info("alert_sql="+alert_sql);
						st_target_create.execute(alert_sql);
						
					}
					
				}

				st_target_create.close();
				return isExternal;

		}
		/**
		 * hive创建目标表
		 * @param targetConn
		 * @param tableTask
		 * @throws SQLException 
		 */
		public static void createTargetTable(Connection sourceConn,Connection targetConn,TableTask tableTask) throws SQLException {

			Statement st_target_create = targetConn.createStatement();
			st_target_create.execute("use " + tableTask.getTargetTableOwner());// 切换到目标库
			logger.info("use " + tableTask.getTargetTableOwner());

			String sql_create = tableTask.getCreateTableSql();

			logger.info("创建目标表sql:" + sql_create);
			st_target_create.execute(sql_create);

			// 从临时表中插入数据到目标表中 sql格式:insert into table tabbleName partition (field1,field2) select * from temporary_tabbleName;
			StringBuffer sql_insert = new StringBuffer();
			StringBuffer partitionParams = new StringBuffer();

			sql_insert.append("insert into table ").append(
					tableTask.getTargetTableOwner()).append(".")
			 .append(tableTask.getTableName());
		
			// 分区表增加分区信息
			if ("Y".equals(tableTask.getPartitionTable())) {
				List<String> list = HiveXhHelper.getPartitionFields(sourceConn,
						tableTask.getTableOwner(), tableTask.getTableName());
				for (String partitionField:list) {
						partitionParams.append(partitionField).append(",");	
				}
			}
			if (partitionParams.length()>0) {
				sql_insert.append(" partition ( ")
						  .append(partitionParams.substring(0, partitionParams.length() - 1))
						  .append(") ");
			}

			sql_insert.append(" select * from ")
			          .append(tableTask.getTargetTableOwner())
			          .append(".temp_")
					  .append(tableTask.getTargetTableName());
			logger.info("从临时目标表插入到目标表sql:" + sql_insert);
			st_target_create.execute(sql_insert.toString());	
		}
		
		/**
		 * 脱敏完成后跟新目标表数量
		 * @param targetConn
		 * @throws SQLException 
		 */
		public static  void updateTargetTableCount(Connection targetConn,TableTask tableTask) throws SQLException{
			
		    Long count= HiveXhHelper.getTableCount("Y", tableTask.getTargetTableOwner(), tableTask.getTargetTableName(), targetConn);
		    logger.info(tableTask.getTargetTableOwner()+"."+tableTask.getTargetTableName()+"脱敏到目标库表数量:"+count);
		    
		    TableTaskMapper ttm = (TableTaskMapper) SpringUtil.getBean("tableTaskMapper");
		    ttm.updateSourceCount(tableTask.getTableId(), count);
		}
		/**
		 * hive删除临时外部目标表
		 * 
		 * @param targetConn
		 * @param tableTask
		 * @throws SQLException
		 */
		public static void dropTemporaryTargetTable(Connection targetConn, TableTask tableTask)throws SQLException {
			
			Statement st_target_create = targetConn.createStatement();
			StringBuffer sql_drop = new StringBuffer();
			sql_drop.append("drop table ").append(tableTask.getTargetTableOwner())
					.append(".temp_").append(tableTask.getTargetTableName());
			
			logger.info("删除临时目标表sql:" + sql_drop);
			st_target_create.execute(sql_drop.toString());

			st_target_create.close();
		}
		/**
		 *  获取表字段
		 * @param tableTask
		 * @return
		 */
		public static String getTableColumns(TableTask tableTask) {
			TableColumnsTaskMapper tctm = (TableColumnsTaskMapper) SpringUtil
					.getBean("tableColumnsTaskMapper");
			List<TableColumnTaskBean> tcbList = tctm
					.getTableColumnsTaskBeanListByTableId(tableTask.getTableId());

			String returnString = "";
			StringBuffer clumns = new StringBuffer();
			for (TableColumnTaskBean tcb : tcbList) {
				if (!"partition_key".equalsIgnoreCase(tcb.getDescription())) {
					clumns.append(tcb.getColumnName()).append(",");
				}
			}
			clumns.append(")");
			returnString = clumns.toString().replace(",)", "");

			return returnString;
		}
		
		/**
		 * 普通表拼接 子条件
		 * @param executeCondition
		 * @return 返回分区表子执行条件
		 */
		public static String getTableChildCondition(String childCondition){
			String condition = "";
			if(null!= childCondition && !"".equals(childCondition.trim())){
				condition = " where "+childCondition.trim()+" ";
		    }
			return condition;
		}	
}
