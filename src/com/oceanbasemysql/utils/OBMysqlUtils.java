package com.oceanbasemysql.utils;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import org.apache.log4j.Logger;
import com.core.utils.DBUtils;
import com.core.utils.Helper;
import com.zhhr.dao.TableColumnsTaskMapper;
import com.zhhr.entity.TableColumnsTask;
import com.zhhr.util.SpringUtil;

public class OBMysqlUtils {
	static Logger logger = Logger.getLogger(OBMysqlUtils.class);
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
		String allTableName = "" + tableOwner + "." + tableName + "";
		String min_querySql = "select min( "+column_key+") from " + allTableName;
		String max_querySql = "select max( "+column_key+") from " + allTableName;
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
				queryCountSql = "SELECT count("+column_key+") FROM " + allTableName;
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
				splitSql.append(""+column_key+" BETWEEN ")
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

		String allTableName = "" + tableOwner + "." + tableName + "";

		String min_querySql = "select min( "+column_key+") from " + allTableName;

		String max_querySql = "select max( "+column_key+") from " + allTableName;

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
				queryCountSql = "SELECT count("+column_key+") FROM " + allTableName;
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
				splitSql.append(""+column_key+" BETWEEN ")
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
				strQuery = "select count(*) from "+tableOwner+"."+tableName+"";
				total = DBUtils.queryCount(strQuery, sourceConn);
			}
			
			if(total<=0){
				logger.info(""+tableOwner+"."+tableName+">>数量量为空!");
				return null;
			}
		}
		
		
		if(splitNumber >= total){//分页数量>=表的总量
			
			List<String> list = new ArrayList<String>();
			list.add("SELECT " + columns+ " FROM "+tableOwner+"."+tableName+"");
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
		
		//queryUniqueSQL = queryUniqueSQL.replace("$TABLE_SCHEMA", tableOwner).replace("$TABLE_NAME", tableName);
		String queryKeySql = "";
		Helper helper = new Helper();
		String queryUniqueSQL = helper.getSqlByActivityKey("OBMYSQL","GET_KEY_COLNAME_BY_OWNER_TABLE");
		 queryKeySql = queryUniqueSQL.replace("$TABLE_SCHEMA", tableOwner).replace("$TABLE_NAME", tableName);
		logger.info("queryKeySql=:"+queryKeySql);
		List<LinkedHashMap<String,String>>  keyCols =	DBUtils.queryListMapByScan(queryKeySql, sourceConn,"UTF-8");
		String pageSQL= getPageSQL(tableId,tableOwner,tableName,columns,keyCols);
		for (int i = 1; i <= tableThreadNum; i++) {
			//String thread_sql ="select " + columns+ " from `"+tableOwner+"`.`"+tableName+ "` limit "+(i-1)*splitNumber+","+splitNumber;
		String 	thread_sql=pageSQL.replace("$OFFSET_START", String.valueOf((i-1)*splitNumber)).replace("$OFFSET_COUNT",String.valueOf(splitNumber));
			list.add(thread_sql);
		}
		
		return list;
	}
	/***
	 *  获取主键，用于分页排序
	 * @param tableId
	 * @return
	 */
	private static String getPageSQL(String tableId,String tableOwner,String tableName,String columns,List<LinkedHashMap<String,String>> keyCols) {
		boolean flag=false;
		 StringBuffer pkSQL=new StringBuffer();
		 StringBuffer conditionSQL=new StringBuffer();
		 StringBuffer orderSQL=new StringBuffer();
		 
		 StringBuffer pageSQL=new StringBuffer();
	     pageSQL.append("SELECT ").append(columns)
	     .append(" FROM ").append(tableOwner).append(".").append(tableName).append(" ");
	     
		TableColumnsTaskMapper tctm = (TableColumnsTaskMapper) SpringUtil.getBean("tableColumnsTaskMapper");
		List<TableColumnsTask> columnList = tctm.getTableColumnsTaskListByTableId(tableId);
		for(TableColumnsTask columnTask:columnList) {
			if("Y".equals(columnTask.getPkFlag())) {
				pkSQL.append("").append(columnTask.getColumnName()).append(" AS ").append(columnTask.getColumnName()).append("_B , ");
				orderSQL.append("").append(columnTask.getColumnName()).append(" , ");
				conditionSQL.append("A.").append(columnTask.getColumnName()).append("=B.").append(columnTask.getColumnName()).append("_B AND ");
				flag=true;
			}
		}
		if(flag) {
			//有主键
			pageSQL.append(" AS A ")
				.append(" JOIN (SELECT ")
				.append(pkSQL.substring(0, pkSQL.lastIndexOf(",")))
				.append(" FROM ").append(tableOwner).append(".").append(tableName)
				.append(" ORDER BY ").append(orderSQL.substring(0, orderSQL.lastIndexOf(",")))
				.append(" LIMIT  $OFFSET_START,$OFFSET_COUNT ) B ON ")
				.append(conditionSQL.subSequence(0, conditionSQL.lastIndexOf("AND")));
		}else {
			orderSQL.setLength(0);
			pkSQL.setLength(0);
			conditionSQL.setLength(0);
			if(null!=keyCols && keyCols.size()>=1){
				for( LinkedHashMap<String,String> map:keyCols){
					pkSQL.append("").append(map.get("COLUMN_NAME")).append(" AS ").append(map.get("COLUMN_NAME")).append("_B , ");
					orderSQL.append("").append(map.get("COLUMN_NAME")).append(" , ");
					conditionSQL.append("A.").append(map.get("COLUMN_NAME")).append("=B.").append(map.get("COLUMN_NAME")).append("_B AND ");
					flag=true;
				}
			}
			
			if(flag) {
				//无主键，有唯一键
				pageSQL.append(" AS A ")
				.append(" JOIN (SELECT ")
				.append(pkSQL.substring(0, pkSQL.lastIndexOf(",")))
				.append(" FROM ").append(tableOwner).append(".").append(tableName)
				.append(" ORDER BY ").append(orderSQL.substring(0, orderSQL.lastIndexOf(",")))
				.append(" LIMIT  $OFFSET_START,$OFFSET_COUNT ) B ON ")
				.append(conditionSQL.subSequence(0, conditionSQL.lastIndexOf("AND")));
			}else{
				//无主键
				pageSQL.append(" LIMIT  $OFFSET_START,$OFFSET_COUNT ");	
			}
		}
		
		return pageSQL.toString();
		
	}
	
	
	/***
	 *  获取主键，用于分页排序
	 * @param tableId
	 * @return
	 */
	private static String getPageSQLByCondition(String tableId,String tableOwner,String tableName,String columns,String condition,List<LinkedHashMap<String,String>> keyCols) {
		boolean flag=false;
		 StringBuffer pkSQL=new StringBuffer();
		 StringBuffer conditionSQL=new StringBuffer();
		 StringBuffer orderSQL=new StringBuffer();
		 
		 StringBuffer pageSQL=new StringBuffer();
	     pageSQL.append("SELECT ").append(columns)
	     .append(" FROM ").append(tableOwner).append(".").append(tableName).append(" ");
	     
		TableColumnsTaskMapper tctm = (TableColumnsTaskMapper) SpringUtil.getBean("tableColumnsTaskMapper");
		List<TableColumnsTask> columnList = tctm.getTableColumnsTaskListByTableId(tableId);
		for(TableColumnsTask columnTask:columnList) {
			if("Y".equals(columnTask.getPkFlag())) {
				pkSQL.append("").append(columnTask.getColumnName()).append(" AS ").append(columnTask.getColumnName()).append("_B , ");
				orderSQL.append("").append(columnTask.getColumnName()).append(" , ");
				conditionSQL.append("A.").append(columnTask.getColumnName()).append("=B.").append(columnTask.getColumnName()).append("_B AND ");
				flag=true;
			}
		}
		if(flag) {
			//有主键
			pageSQL.append(" AS A ")
				.append(" JOIN (SELECT ")
				.append(pkSQL.substring(0, pkSQL.lastIndexOf(",")))
				.append(" FROM ").append(tableOwner).append(".").append(tableName).append("")
				.append(condition)
				.append(" ORDER BY ").append(orderSQL.substring(0, orderSQL.lastIndexOf(",")))
				.append(" LIMIT  $OFFSET_START,$OFFSET_COUNT ) B ON ")
				.append(conditionSQL.subSequence(0, conditionSQL.lastIndexOf("AND")));
		}else {
			orderSQL.setLength(0);
			pkSQL.setLength(0);
			conditionSQL.setLength(0);
			if(null!=keyCols && keyCols.size()>=1){
				for( LinkedHashMap<String,String> map:keyCols){
					pkSQL.append("").append(map.get("COLUMN_NAME")).append(" AS ").append(map.get("COLUMN_NAME")).append("_B , ");
					orderSQL.append("").append(map.get("COLUMN_NAME")).append(" , ");
					conditionSQL.append("A.").append(map.get("COLUMN_NAME")).append("=B.").append(map.get("COLUMN_NAME")).append("_B AND ");
					flag=true;
				}
			}
			
			if(flag) {
				//无主键，有唯一键
				pageSQL.append(" AS A ")
				.append(" JOIN (SELECT ")
				.append(pkSQL.substring(0, pkSQL.lastIndexOf(",")))
				.append(" FROM ").append(tableOwner).append(".").append(tableName)
				.append(condition)
				.append(" ORDER BY ").append(orderSQL.substring(0, orderSQL.lastIndexOf(",")))
				.append(" LIMIT  $OFFSET_START,$OFFSET_COUNT ) B ON ")
				.append(conditionSQL.subSequence(0, conditionSQL.lastIndexOf("AND")));
			}else{
				//无主键
				pageSQL.append(condition);
				pageSQL.append(" LIMIT  $OFFSET_START,$OFFSET_COUNT ");	
			}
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
				strQuery = "select count(*) from "+tableOwner+"."+tableName+"";
				total = DBUtils.queryCount(strQuery, sourceConn);
			}
			
			if(total<=0){
				logger.info(""+tableOwner+"."+tableName+">>数量量为空!");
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
			String thread_sql ="select "+columns+" from "+tableOwner+"."+tableName+ " limit "+(i-1)*splitNumber+","+splitNumber;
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
			logger.info(""+tableOwner+"."+tableName+">>数量量为空!");
			return null;
		}
		
		if(splitNumber >= total){//分页数量>=表的总量
			
			List<String> list = new ArrayList<String>();
			list.add("SELECT " + columns+ " FROM "+tableOwner+"."+tableName+""+condition);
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
			String thread_sql ="select * from "+tableOwner+"."+tableName+ " "+condition+" limit "+(i-1)*splitNumber+","+splitNumber;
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
		public static List<String> getPagingTableSQLByCondition2(String tableId,String IsSysCount,String tableOwner,String tableName,String columns,long splitNumber,Connection sourceConn ,long total,String condition) throws SQLException{
			String strQuery = "";
			if(total<=0){
				if("Y".equals(IsSysCount)){
					strQuery = "select count(*) from "+tableOwner+"."+tableName+""+condition;
					total = DBUtils.queryCount(strQuery, sourceConn);
				}
				
				if(total<=0){
					logger.info(""+tableOwner+"."+tableName+">>数量量为空!");
					return null;
				}
			}
			
			
			if(splitNumber >= total){//分页数量>=表的总量
				
				List<String> list = new ArrayList<String>();
				list.add("SELECT " + columns+ " FROM "+tableOwner+"."+tableName+""+condition);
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
			
			//queryUniqueSQL = queryUniqueSQL.replace("$TABLE_SCHEMA", tableOwner).replace("$TABLE_NAME", tableName);
			
			String queryKeySql = "";
			Helper helper = new Helper();
			String queryUniqueSQL = helper.getSqlByActivityKey("OBMYSQL","GET_KEY_COLNAME_BY_OWNER_TABLE");
			 queryKeySql = queryUniqueSQL.replace("$TABLE_SCHEMA", tableOwner).replace("$TABLE_NAME", tableName);
			logger.info("queryKeySql=:"+queryKeySql);
			List<LinkedHashMap<String,String>>  keyCols =	DBUtils.queryListMapByScan(queryKeySql, sourceConn,"UTF-8");
			//List<LinkedHashMap<String,String>>  cols =	DBUtils.queryListMapByScan("show keys from "+tableOwner+"."+tableName, sourceConn,"UTF-8");
			String pageSQL= getPageSQLByCondition(tableId,tableOwner,tableName,columns,condition,keyCols);
			for (int i = 1; i <= tableThreadNum; i++) {
				//String thread_sql ="select " + columns+ " from `"+tableOwner+"`.`"+tableName+ "` limit "+(i-1)*splitNumber+","+splitNumber;
			String 	thread_sql=pageSQL.replace("$OFFSET_START", String.valueOf((i-1)*splitNumber)).replace("$OFFSET_COUNT",String.valueOf(splitNumber));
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
			logger.info("`"+tableOwner+"`."+tableName+">>数量量为空!");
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
			String thread_sql ="select "+columns+" from "+tableOwner+"."+tableName+ " "+condition+" limit "+(i-1)*splitNumber+","+splitNumber;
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
			strQuery = "select count(*) from " + tableOwner + "." + tableName+"";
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
			strQuery = "select count("+primaryKey+") from " + tableOwner + "." + tableName+"";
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
		String strQuery = "select count(*) from " + tableOwner + "." + tableName + " " + condition;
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
	
	
	
	
	public static void main(String[] arg){
		
		
		System.out.println("bigint".equalsIgnoreCase("BIGINT"));
		
		
	}
	
	
}
