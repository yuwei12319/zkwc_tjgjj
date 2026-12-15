package com.mysql.utils;

import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import org.apache.log4j.Logger;

import com.core.utils.DBUtils;
import com.core.utils.Helper;
import com.core.utils.StringEncrypter;
import com.postgresql.utils.PostgresqlHelper;
import com.zhhr.dao.SourceTargetDefMapper;
import com.zhhr.dao.TableColumnsTaskMapper;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.TableColumnsTask;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.SpringUtil;

public class MysqlUtils {
	static Logger logger = Logger.getLogger(MysqlUtils.class);
	
	
	
	/**
	 * 获取扫描分页SQL
	 * @param tableOwner
	 * @param tableName
	 * @param cols
	 * @param sourceConn
	 * @param tabCount
	 * @return
	 * @throws SQLException
	 */
	public static List<String> getPagingTableSQLByPrimaryKey(String isSysCount,String tableOwner,String tableName,String cols,long PartitionSize,Connection con ,long tabCount,String column_key) throws SQLException{

		List<String> list = new ArrayList<String>();// List(分页sql)
		String allTableName = "`" + tableOwner + "`.`" + tableName + "`";
		String min_querySql = "select min( `"+column_key+"`) from " + allTableName;
		String max_querySql = "select max( `"+column_key+"`) from " + allTableName;
		long start_min_time = System.currentTimeMillis();
		logger.warn("min查询块需要一段时间，可能几分钟（大表十几分钟），请耐心等待...");
		long min_count = DBUtils.queryCount(min_querySql, con);
		long end_min_time = System.currentTimeMillis();
		logger.info("查询块最小时间" + (end_min_time - start_min_time) / 1000 + "s");
		long start_max_time = System.currentTimeMillis();
		logger.warn("max查询块需要一段时间，可能几分钟（大表十几分钟），请耐心等待...");
		long max_count = DBUtils.queryCount(max_querySql, con);
		long end_max_time = System.currentTimeMillis();
		logger.info("查询块最大时间" + (end_max_time - start_max_time) / 1000 + "s");

		long chunkCount = max_count - min_count;// 虚拟数量
		if (0 == chunkCount) {
			chunkCount = 1;
		}
		logger.info(tableOwner + "\".\"" + tableName + ">>最小值::" + min_count
				+ "|最大值::" + max_count + "虚拟数量::" + chunkCount);

		// long splitCount = chunkCount/PartitionSize;//分页数

		String queryCountSql = "";

		if (tabCount <= 0) {

			if ("Y".equals(isSysCount)) {
				queryCountSql = "SELECT count(`"+column_key+"`) FROM " + allTableName;
				tabCount = DBUtils.queryCount(queryCountSql, con);
			}

			if (tabCount <= 0) {
				logger.info(tableOwner + "\".\"" + tableName + ">>数量量为空!");
				return null;
			}

		}

		logger.info(tableOwner + "\".\"" + tableName + ">>表数据量::" + tabCount
				+ ">>分页数量::" + PartitionSize);

		long newSplitCount = chunkCount / PartitionSize;// 新的分页块数

		logger.info(tableOwner + "\".\"" + tableName + ">>newSplitCount::"
				+ newSplitCount + ">>chunkCount::" + chunkCount);

		if (newSplitCount == 0) {
			newSplitCount = 1;
		}

		long newPartitionSize = chunkCount / newSplitCount;// 新的分页数
		
	//	long newPartitionSize = PartitionSize;// 新的分页数

		logger.info("新的分页块数=:" + newSplitCount + "新的分页数=:" + newPartitionSize);

		long startSel = 0L;
		long endSel = 0L;

		StringBuffer splitSql = new StringBuffer("");

		if (newSplitCount >= 1) {
			
			startSel=0;
			
			//logger.info(">>newPartitionSize==:"+newPartitionSize);
			for (int i = 1; i <= newSplitCount; i++) {
				//startSel = (min_count - 1) + ((i-1) * newPartitionSize);
				//logger.info(i+">>===============startSel==:"+startSel);
				
				//logger.info(i+">>===============((i-1) * newPartitionSize)==:"+((i-1) * newPartitionSize));
				
				if(i==1){
					startSel = startSel+min_count;
				}else{
					
				//	logger.info(i+">>startSel=前=:"+startSel);
					
					startSel = startSel+1+newPartitionSize;
					
					//logger.info(i+">>startSel=后=:"+startSel);
				}
				
			//	logger.info(i+">>startSel>>>>>>>>>>>>>>>>>>==:"+startSel);
				
				endSel = startSel + newPartitionSize;
				
			//	logger.info(i+"|||"+"startSel=:"+startSel+"|endSel:"+endSel);

				splitSql.append("select " + cols + " from " + allTableName
						+ " where ");
				// splitSql.append("select count(1) from YUW_TEST_BIG where ");
				splitSql.append("`"+column_key+"` BETWEEN ")
						.append(startSel);
				splitSql.append(" AND ").append(
						endSel);

				list.add(splitSql.toString());

				splitSql.setLength(0);

			}
		} else {

			list.add("select " + cols + " from " + allTableName);

		}
		return list;
	
	}
	
	
	/**
	 * 获取扫描分页SQL
	 * @param tableOwner
	 * @param tableName
	 * @param cols
	 * @param sourceConn
	 * @param tabCount
	 * @return
	 * @throws SQLException
	 */
	public static List<String> getPagingTableSQLByPrimaryKey2(String isSysCount,String tableOwner,String tableName,String cols,long PartitionSize,Connection con ,long tabCount,String column_key) throws SQLException{

		List<String> list = new ArrayList<String>();// List(分页sql)

		String allTableName = "`" + tableOwner + "`.`" + tableName + "`";

		String min_querySql = "select min( `"+column_key+"`) from " + allTableName;

		String max_querySql = "select max( `"+column_key+"`) from " + allTableName;

		long start_min_time = System.currentTimeMillis();
		logger.warn("min查询块需要一段时间，可能几分钟（大表十几分钟），请耐心等待...");
		long min_count = DBUtils.queryCount(min_querySql, con);
		long end_min_time = System.currentTimeMillis();
		logger.info("查询块最小时间" + (end_min_time - start_min_time) / 1000 + "s");

		long start_max_time = System.currentTimeMillis();
		logger.warn("max查询块需要一段时间，可能几分钟（大表十几分钟），请耐心等待...");
		long max_count = DBUtils.queryCount(max_querySql, con);
		long end_max_time = System.currentTimeMillis();
		logger.info("查询块最大时间" + (end_max_time - start_max_time) / 1000 + "s");

		long chunkCount = max_count - min_count;// 虚拟数量
		if (0 == chunkCount) {
			chunkCount = 1;
		}
		logger.info(tableOwner + "\".\"" + tableName + ">>最小值::" + min_count
				+ "|最大值::" + max_count + "虚拟数量::" + chunkCount);

		// long splitCount = chunkCount/PartitionSize;//分页数

		String queryCountSql = "";

		if (tabCount <= 0) {

			if ("Y".equals(isSysCount)) {
				queryCountSql = "SELECT count(`"+column_key+"`) FROM " + allTableName;
				tabCount = DBUtils.queryCount(queryCountSql, con);
			}

			if (tabCount <= 0) {
				logger.info(tableOwner + "\".\"" + tableName + ">>数量量为空!");
				return null;
			}

		}

		logger.debug(tableOwner + "\".\"" + tableName + ">>表数据量::" + tabCount
				+ ">>分页数量::" + PartitionSize);

		long newSplitCount = tabCount / PartitionSize;// 新的分页块数

		logger.debug(tableOwner + "\".\"" + tableName + ">>newSplitCount::"
				+ newSplitCount + ">>chunkCount::" + chunkCount);

		if (newSplitCount == 0) {
			newSplitCount = 1;
		}

		long newPartitionSize = chunkCount / newSplitCount;// 新的分页数

		logger.debug("新的分页块数=:" + newSplitCount + "新的分页数=:" + newPartitionSize);

		long startSel = 0L;
		long endSel = 0L;

		StringBuffer splitSql = new StringBuffer("");

		if (newSplitCount >= 1) {
			for (int i = 0; i <= newSplitCount; i++) {
				startSel = (min_count - 1) + (i * newPartitionSize);
				endSel = startSel + newPartitionSize;

				splitSql.append("select " + cols + " from " + allTableName
						+ " where ");
				// splitSql.append("select count(1) from YUW_TEST_BIG where ");
				splitSql.append("`"+column_key+"` BETWEEN ")
						.append(startSel+1);
				splitSql.append(" AND ").append(
						endSel);

				list.add(splitSql.toString());

				splitSql.setLength(0);

			}
		} else {

			list.add("select " + cols + " from " + allTableName);

		}

		return list;
	
	}
	
	
	/**
	 * 获取扫描分页SQL
	 * @param tableOwner
	 * @param tableName
	 * @param cols
	 * @param sourceConn
	 * @param tabCount
	 * @return
	 * @throws SQLException
	 */
	public static List<String> getPagingTableSQL(String tableId,String IsSysCount,String tableOwner,String tableName,String columns,long splitNumber,Connection sourceConn ,long total) throws SQLException{
		String strQuery = "";
		if(total<=0){
			if("Y".equals(IsSysCount)){
				strQuery = "select count(*) from `"+tableOwner+"`.`"+tableName+"`";
				total = DBUtils.queryCount(strQuery, sourceConn);
			}
			
			if(total<=0){
				logger.info("`"+tableOwner+"`.`"+tableName+"`>>数量量为空!");
				return null;
			}
		}
		
		
		if(splitNumber >= total){//分页数量>=表的总量
			
			List<String> list = new ArrayList<String>();
			list.add("SELECT " + columns+ " FROM `"+tableOwner+"`.`"+tableName+"`");
			return list;
		}
		//表需线程数
		long tableThreadNum = 0l;
		if((total%splitNumber)==0){//整除
			tableThreadNum=total / splitNumber;
		}else{//有余+1
			tableThreadNum = (total / splitNumber) + 1;
		}
		List<String> list = new  ArrayList<String>();
		String pageSQL= getPageSQL(tableId,tableOwner,tableName,columns);
		for (int i = 1; i <= tableThreadNum; i++) {
			//String thread_sql ="select " + columns+ " from `"+tableOwner+"`.`"+tableName+ "` limit "+(i-1)*splitNumber+","+splitNumber;
		String 	thread_sql=pageSQL.replace("$OFFSET_START", String.valueOf((i-1)*splitNumber)).replace("$OFFSET_COUNT",String.valueOf(splitNumber));
			list.add(thread_sql);
		}
		
		return list;
	}
	/**
	 * 获取原表更新方式的分页SQL。
	 *
	 * <p>与 OracleHelper.getLocalUpdateBigTabSplitSQL 的作用相同：只提供分页范围，
	 * 待脱敏列与主键列由 MysqlLocalUpdateThread 依据脱敏配置重新拼装。MySQL 没有
	 * ROWID，这里使用表任务配置的主键列排序后 LIMIT 分批。</p>
	 *
	 * @param tableId 表任务ID，用于读取主键配置
	 * @param isSysCount 行数是否取自系统表
	 * @param tableOwner 库名
	 * @param tableName 表名
	 * @param splitNumber 每线程处理行数
	 * @param sourceConn 源库连接
	 * @param total 源表数据量
	 * @return 分页SQL列表
	 * @throws SQLException 主键缺失或统计失败时抛出
	 */
	public static List<String> getLocalUpdateBigTabSplitSQL(String tableId, String isSysCount,
			String tableOwner, String tableName, long splitNumber, Connection sourceConn, long total)
			throws SQLException {
		if (total <= 0 && "Y".equals(isSysCount)) {
			total = queryCount("select count(*) from `" + tableOwner + "`.`" + tableName + "`", sourceConn);
		}
		if (total <= 0 || splitNumber <= 0) {
			logger.info(tableOwner + "." + tableName + ">>数据量为空或分页数为0!");
			return null;
		}

		TableColumnsTaskMapper tctm = (TableColumnsTaskMapper) SpringUtil.getBean("tableColumnsTaskMapper");
		List<TableColumnsTask> columnList = tctm.getTableColumnsTaskListByTableId(tableId);
		StringBuffer orderBy = new StringBuffer();
		for (TableColumnsTask columnTask : columnList) {
			if ("Y".equalsIgnoreCase(columnTask.getPkFlag())) {
				orderBy.append("`").append(columnTask.getColumnName()).append("`,");
			}
		}
		if (orderBy.length() == 0) {
			throw new SQLException("MySQL原表更新必须配置主键列（pkFlag=Y）:" + tableOwner + "." + tableName);
		}
		orderBy.setLength(orderBy.length() - 1);

		String allTableName = "`" + tableOwner + "`.`" + tableName + "`";
		long threadNum = (total % splitNumber == 0) ? (total / splitNumber) : (total / splitNumber + 1);
		List<String> list = new ArrayList<String>();
		for (long i = 0; i < threadNum; i++) {
			list.add("SELECT * FROM " + allTableName + " ORDER BY " + orderBy
					+ " LIMIT " + (i * splitNumber) + "," + splitNumber);
		}
		return list;
	}

	/***
	 *  获取主键，用于分页排序
	 * @param tableId
	 * @return
	 */
	private static String getPageSQL(String tableId,String tableOwner,String tableName,String columns) {
		boolean flag=false;
		 StringBuffer pkSQL=new StringBuffer();
		 StringBuffer conditionSQL=new StringBuffer();
		 StringBuffer orderSQL=new StringBuffer();
		 
		 StringBuffer pageSQL=new StringBuffer();
	     pageSQL.append("SELECT ").append(columns)
	     .append(" FROM `").append(tableOwner).append("`.`").append(tableName).append("` ");
	     
		TableColumnsTaskMapper tctm = (TableColumnsTaskMapper) SpringUtil.getBean("tableColumnsTaskMapper");
		List<TableColumnsTask> columnList = tctm.getTableColumnsTaskListByTableId(tableId);
		for(TableColumnsTask columnTask:columnList) {
			if("Y".equals(columnTask.getPkFlag())) {
				pkSQL.append("`").append(columnTask.getColumnName()).append("` AS ").append(columnTask.getColumnName()).append("_B , ");
				orderSQL.append("`").append(columnTask.getColumnName()).append("` , ");
				conditionSQL.append("A.`").append(columnTask.getColumnName()).append("`=B.`").append(columnTask.getColumnName()).append("_B` AND ");
				flag=true;
			}
		}
		if(flag) {
			//有主键
			pageSQL.append(" AS A ")
				.append(" JOIN (SELECT ")
				.append(pkSQL.substring(0, pkSQL.lastIndexOf(",")))
				.append(" FROM `").append(tableOwner).append("`.`").append(tableName)
				.append("` ORDER BY ").append(orderSQL.substring(0, orderSQL.lastIndexOf(",")))
				.append(" LIMIT  $OFFSET_START,$OFFSET_COUNT ) B ON ")
				.append(conditionSQL.subSequence(0, conditionSQL.lastIndexOf("AND")));
		}else {
			//无主键
			pageSQL.append(" LIMIT  $OFFSET_START,$OFFSET_COUNT ");
			
		}
		
		return pageSQL.toString();
		
	}
	/**
	 * 获取扫描分页SQL
	 * @param tableOwner
	 * @param tableName
	 * @param cols
	 * @param sourceConn
	 * @param tabCount
	 * @return
	 * @throws SQLException
	 */
	public static List<String> getMsPagingTableSQL(String IsSysCount,String tableOwner,String tableName,String columns,long splitNumber,Connection sourceConn ,long total) throws SQLException{
		String strQuery = "";
		if(total<=0){
			if("Y".equals(IsSysCount)){
				strQuery = "select count(*) from `"+tableOwner+"`.`"+tableName+"`";
				total = DBUtils.queryCount(strQuery, sourceConn);
			}
			
			if(total<=0){
				logger.info("`"+tableOwner+"`.`"+tableName+"`>>数量量为空!");
				return null;
			}
		}
		//表需线程数
		long tableThreadNum = 0l;
		if((total%splitNumber)==0){//整除
			tableThreadNum=total / splitNumber;
		}else{//有余+1
			tableThreadNum = (total / splitNumber) + 1;
		}
		List<String> list = new  ArrayList<String>();
		for (int i = 1; i <= tableThreadNum; i++) {
			//待优化
			String thread_sql ="select "+columns+" from `"+tableOwner+"`.`"+tableName+ "` limit "+(i-1)*splitNumber+","+splitNumber;
			list.add(thread_sql);
		}
		
		return list;
	}
	
	
	/**
	 * 获取扫描分页SQL
	 * @param tableOwner
	 * @param tableName
	 * @param cols
	 * @param sourceConn
	 * @param tabCount
	 * @return
	 * @throws SQLException
	 */
	public static List<String> getPagingTableSQLByCondition(String tableOwner,String tableName,String columns,long splitNumber,Connection sourceConn ,long total,String condition) throws SQLException{
		if(total<=0){
			logger.info("`"+tableOwner+"`.`"+tableName+"`>>数量量为空!");
			return null;
		}
		
		if(splitNumber >= total){//分页数量>=表的总量
			
			List<String> list = new ArrayList<String>();
			list.add("SELECT " + columns+ " FROM `"+tableOwner+"`.`"+tableName+"`"+condition);
			return list;
		}
		
		
		//表需线程数
		long tableThreadNum = 0l;
		if((total%splitNumber)==0){//整除
			tableThreadNum=total / splitNumber;
		}else{//有余+1
			tableThreadNum = (total / splitNumber) + 1;
		}
		List<String> list = new  ArrayList<String>();
		for (int i = 1; i <= tableThreadNum; i++) {
			//待优化
			String thread_sql ="select * from `"+tableOwner+"`.`"+tableName+ "` "+condition+" limit "+(i-1)*splitNumber+","+splitNumber;
			list.add(thread_sql);
		}
		
		return list;
	}
	
	
	/**
	 * 获取扫描分页SQL
	 * @param tableOwner
	 * @param tableName
	 * @param cols
	 * @param sourceConn
	 * @param tabCount
	 * @return
	 * @throws SQLException
	 */
	public static List<String> getMsPagingTableSQLByCondition(String tableOwner,String tableName,String columns,long splitNumber,Connection sourceConn ,long total,String condition) throws SQLException{
		if(total<=0){
			logger.info("`"+tableOwner+"`.`"+tableName+"`>>数量量为空!");
			return null;
		}
		//表需线程数
		long tableThreadNum = 0l;
		if((total%splitNumber)==0){//整除
			tableThreadNum=total / splitNumber;
		}else{//有余+1
			tableThreadNum = (total / splitNumber) + 1;
		}
		List<String> list = new  ArrayList<String>();
		for (int i = 1; i <= tableThreadNum; i++) {
			//待优化
			String thread_sql ="select "+columns+" from `"+tableOwner+"`.`"+tableName+ "` "+condition+" limit "+(i-1)*splitNumber+","+splitNumber;
			list.add(thread_sql);
		}
		
		return list;
	}
	
	/**
	 * 获取源表数据量
	 * @param IsSysCount
	 * @param tableOwner
	 * @param tableName
	 * @param sourceConn
	 * @return
	 * @throws SQLException
	 */
	public static long getSourceCount(String IsSysCount,String tableOwner,String tableName,Connection sourceConn) throws SQLException{
		String strQuery = "";
		if ("Y".equals(IsSysCount)) {
			strQuery = "select  TABLE_ROWS from `information_schema`.`TABLES`  where table_schema='"
					+ tableOwner + "' and table_name='" + tableName + "'";
		} else {
			strQuery = "select count(*) from `" + tableOwner + "`.`" + tableName+"`";
		}
		long total = DBUtils.queryCount(strQuery, sourceConn);
		return total;
	}
	
	
	/**
	 * 获取源表数据量
	 * @param IsSysCount
	 * @param tableOwner
	 * @param tableName
	 * @param sourceConn
	 * @return
	 * @throws SQLException
	 */
	public static long getSourceCountByPrimaryKey(String IsSysCount,String tableOwner,String tableName,Connection sourceConn,String primaryKey) throws SQLException{
		String strQuery = "";
		if ("Y".equals(IsSysCount)) {
			strQuery = "select  TABLE_ROWS from `information_schema`.`TABLES`  where table_schema='"
					+ tableOwner + "' and table_name='" + tableName + "'";
		} else {
			strQuery = "select count(`"+primaryKey+"`) from `" + tableOwner + "`.`" + tableName+"`";
		}
		long total = DBUtils.queryCount(strQuery, sourceConn);
		return total;
	}
	
	
	/**
	 * 根据条件获取源表数据量
	 * @param IsSysCount
	 * @param tableOwner
	 * @param tableName
	 * @param sourceConn
	 * @return
	 * @throws SQLException
	 */
	public static long getSourceCountByCondition(String tableOwner,String tableName,Connection sourceConn,String condition) throws SQLException{
		String strQuery = "select count(*) from `" + tableOwner + "`.`" + tableName + "` " + condition;
		long total = DBUtils.queryCount(strQuery, sourceConn);
		return total;
	}
	
	/**
	 * 校验是否为整数类型
	 * @param colType
	 * @return
	 */
	public static boolean examineNumberColType(String colType){
		/**
		 * INTEGER   TINYINT SMALLINT  MEDIUMINT  BIGINT 
		 */
		
		if(colType.trim().equalsIgnoreCase("INTEGER")){
			return true;
		}else if(colType.trim().equalsIgnoreCase("TINYINT")){
			return true;
		}else if(colType.trim().equalsIgnoreCase("SMALLINT")){
			return true;
		}else if(colType.trim().equalsIgnoreCase("MEDIUMINT")){
			return true;
		}else if(colType.trim().equalsIgnoreCase("BIGINT")){
			return true;
		}else if(colType.trim().equalsIgnoreCase("INT")){
			return true;
		}else{
			return false;	
		}
		
		
	}
	
	public static void getTasks(){

		int maskNum = 20;
		ExecutorService pool = Executors.newFixedThreadPool(maskNum);
		for(int i=0;i<30;i++){
			final String path=i+"";
			pool.execute(new Runnable() {  
		        public void run() {
		        	try {
						logger.info("=="+path+"=:"+getIds(path));
					} catch (ClassNotFoundException e) {
						// TODO Auto-generated catch block
						e.printStackTrace();
					} catch (SQLException e) {
						// TODO Auto-generated catch block
						e.printStackTrace();
					}
		       }
			});
		}
		System.out.println("jieshu !");
	}
	
	public static String getIds(String iii) throws ClassNotFoundException, SQLException{
		 Connection conn = null;
		 String pass ="1qaz@WSX",ip ="10.51.236.10",FILE_CHARSET = "UTF-8",dataBaseName = "tuomin1102",user = "root",driName = "com.mysql.jdbc.Driver";
		 int port = 3306;
		 String url = "jdbc:mysql://"+ip+":"+port+"/"+dataBaseName+"?characterEncoding="+FILE_CHARSET+"&zeroDateTimeBehavior=convertToNull" +
		 		"&useAffectedRows=true";
				Class.forName(driName);
				conn = DriverManager.getConnection(url, user, pass);
	         Statement statement = conn.createStatement();
		      try{
		    	  long maxey = queryCount("select max(keyvalue)  from keytable where keyname='applog.id'",conn);
		    	  long updateKey = maxey+1;
		    	  //int i =   statement.executeUpdate("update keytable set keyvalue="+updateKey+" where keyname='applog.id' and keyvalue="+maxey);
		    	  int i =   statement.executeUpdate("update keytable set keyvalue="+updateKey+" where keyname='applog.id'");
		    	  	if(i==1){
		    	  		return updateKey+"";
		    	  	}else{
		    	  		return getIds( iii);
		    	  	}
		      }catch(Exception e){
		    	  e.printStackTrace();
		    	  return getIds( iii);
		      }
	
	}
	
	
	public static long queryCount(String strQuery, Connection objConnection) throws SQLException 
	  {
	    Statement statement = null;
	    ResultSet rstSrc = null;
	    ResultSetMetaData rsmd = null;
	    Map map = new LinkedHashMap();
	    try
	    {
	      statement = objConnection.createStatement();
//	  	logger.info("开始统计表的数量：执行sql=："+strQuery);
	      rstSrc = statement.executeQuery(strQuery);
			while ((rstSrc != null) && (rstSrc.next())) {
					return rstSrc.getLong(1);
			}
	    }catch (SQLException e) {
	    	
	    	logger.error("异常信息："+e.getMessage()+"执行sql=："+strQuery);
	    	   throw new SQLException(e);
	    }finally
	    {
	      try
	      {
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
	      } catch (Exception e) {
	    	  logger.error(e.getMessage());
	      }
	    }
		return 0;

	  }
	
	
	public static void main(String[] arg) throws ClassNotFoundException, SQLException{
		
		if(true){
			getTasks();
			//getIds();
			 return;
		}
		//System.out.println("bigint".equalsIgnoreCase("BIGINT"));
		
		
		 Connection conn = null;
		 String pass ="";
		 String ip ="10.51.236.10";
		 int port = 3306;
		 
		 String FILE_CHARSET = "UTF-8";
		 String dataBaseName = "tuomin1102";
		 String user = "root";
		 pass = "1qaz@WSX";
		// String url = "jdbc:mysql://"+ip+":"+port+"/"+dataBaseName+"?useUnicode=true&amp;characterEncoding="+FILE_CHARSET+"&amp;zeroDateTimeBehavior=convertToNull";
		 //String url = "jdbc:mysql://"+ip+":"+port+"/"+dataBaseName+"?useUnicode=true&amp;characterEncoding="+FILE_CHARSET;
		 String url = "jdbc:mysql://"+ip+":"+port+"/"+dataBaseName+"?characterEncoding="+FILE_CHARSET+"&zeroDateTimeBehavior=convertToNull" +
		 		"&useAffectedRows=true";
		 String driName = "com.mysql.jdbc.Driver";
			 logger.debug(url);
	         Class.forName(driName);//指定连接类型  
	         conn = DriverManager.getConnection(url, user, pass);//获取连接  
	         logger.info("获取MYSQL数据库连接成功！！");
	         PreparedStatement target_pst = null;
	        // conn.setAutoCommit(false);
	         Statement statement = null;
	        // PreparedStatement  preparedStatement = null;
		      statement = conn.createStatement();
	      //   PreparedStatement    preparedStatement = conn.prepareStatement("update keytable set keyvalue=? where keyname='applog.id'");
		      try{
		    	//  preparedStatement.setInt(1, 18514);
		    	//  int updateValue = preparedStatement.executeUpdate();
		    	//  System.out.println(">>>updateValue==:"+updateValue);
		    	// boolean aa =  statement.execute("update keytable set keyvalue=18514 where keyname='applog.id'");
		    	//  System.out.println(">>>aa==:"+aa);
		    	  int i =   statement.executeUpdate("update keytable set keyvalue=18514 where keyname='applog.id'");
		    	  System.out.println(">>>i==:"+i);
		    	  int ii =   statement.executeUpdate("update keytable set keyvalue=18513 where keyname='applog.id'");
		    	  System.out.println(">>>ii==:"+ii);
			    
		      }catch(Exception e){
		    	  e.printStackTrace();
		    	  conn.rollback();
		      }
		       
		       
		      
		
	}
	
	
}
