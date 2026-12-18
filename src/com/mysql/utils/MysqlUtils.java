package com.mysql.utils;

import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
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
	 * 大表分块获取分块后的sql（分块方式，参考分页方式实现）
	 *
	 * <p>与 OracleHelper.getBigTabSplitSQL 的作用相同：实际库为 GoldenDB（MySQL 协议），
	 * 提供 rowid 伪列（部分版本为 _rowid），排序键优先使用伪列：
	 * 通过 LIMIT 1 OFFSET N 探测每个分块的边界键
	 * （等价于参考图的 (SELECT rowid FROM t ORDER BY rowid LIMIT 1 OFFSET N) UNION ALL ...），
	 * 再按半开区间 (上边界, 下边界] 生成区间SQL：首块 (-inf, b1]，
	 * 中间块 (b(i-1), bi]，末块 (bN, +inf)。区间谓词可重入、可断点续做，
	 * 避免了分页 LIMIT 偏移在源表并发写入时丢行/重行的问题。
	 * 若伪列不可用则降级为主键列分块。</p>
	 *
	 * @param tableId 表任务ID（伪列不可用时用于读取主键配置）
	 * @param IsSysCount 行数是否取自系统表
	 * @param tableOwner 库名
	 * @param tableName 表名
	 * @param columns 查询列
	 * @param splitNumber 每块行数（分块大小）
	 * @param sourceConn 源库连接
	 * @param total 源表数据量
	 * @return 分块SQL列表
	 * @throws SQLException 探测边界失败时抛出
	 */
	public static List<String> getBlockTableSQL(String tableId,String IsSysCount,String tableOwner,String tableName,String columns,long splitNumber,Connection sourceConn ,long total) throws SQLException{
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

		if(splitNumber >= total){//分块数量>=表的总量
			List<String> list = new ArrayList<String>();
			list.add("SELECT " + columns+ " FROM `"+tableOwner+"`.`"+tableName+"`");
			return list;
		}
		return getBlockSQLByRowid(tableOwner, tableName, columns, splitNumber, sourceConn, total, null, tableId);
	}

	/**
	 * 大表分块获取分块后的sql（带抽取条件）
	 *
	 * <p>与 getBlockTableSQL 相同，区别仅在于按抽取条件探测边界并拼接条件。
	 * 条件版无 tableId，伪列不可用时主键从库内主键约束（information_schema.KEY_COLUMN_USAGE）读取。</p>
	 *
	 * @param tableOwner 库名
	 * @param tableName 表名
	 * @param columns 查询列
	 * @param splitNumber 每块行数（分块大小）
	 * @param sourceConn 源库连接
	 * @param total 满足条件的源表数据量
	 * @param condition 抽取条件（含 WHERE 1 = 1 AND ...）
	 * @return 分块SQL列表
	 * @throws SQLException 探测边界失败时抛出
	 */
	public static List<String> getBlockTableSQLByCondition(String tableOwner,String tableName,String columns,long splitNumber,Connection sourceConn ,long total,String condition) throws SQLException{
		if(total<=0){
			logger.info("`"+tableOwner+"`.`"+tableName+"`>>数量量为空!");
			return null;
		}

		if(splitNumber >= total){//分块数量>=表的总量
			List<String> list = new ArrayList<String>();
			list.add("SELECT " + columns+ " FROM `"+tableOwner+"`.`"+tableName+"`"+condition);
			return list;
		}
		return getBlockSQLByRowid(tableOwner, tableName, columns, splitNumber, sourceConn, total, condition, null);
	}

	/**
	 * 分块核心：优先 rowid/_rowid 伪列排序，伪列不可用时降级主键分块
	 * @param tableOwner 库名
	 * @param tableName 表名
	 * @param columns 查询列
	 * @param splitNumber 每块行数（分块大小）
	 * @param sourceConn 源库连接
	 * @param total 源表数据量
	 * @param condition 抽取条件（可为空）
	 * @param tableId 表任务ID（伪列不可用时用于读取主键配置，可为空）
	 * @return 分块SQL列表
	 * @throws SQLException 探测边界失败时抛出
	 */
	private static List<String> getBlockSQLByRowid(String tableOwner,String tableName,String columns,long splitNumber,
			Connection sourceConn,long total,String condition,String tableId) throws SQLException{
		// 1) 探测可用的 rowid 伪列：rowid → _rowid
		String pseudoCol = detectRowidColumn(tableOwner, tableName, sourceConn);
		if(null == pseudoCol){
			//伪列不可用：降级为主键分块
			logger.warn("MySQL分块方式未检测到rowid伪列，降级为主键分块:" + tableOwner + "." + tableName);
			return getBlockSQLByPk(tableOwner, tableName, columns, splitNumber, sourceConn, total, condition, tableId);
		}
		logger.debug(">>分块>>伪列:" + pseudoCol + " 表:" + tableOwner + "." + tableName);

		// 2) 分页探测边界：LIMIT 1 OFFSET k*splitNumber 取第 k 块的边界键
		List<Object[]> boundaries = new ArrayList<Object[]>();
		// 边界值是否裸写（数值型不加引号，字符串型如 base64 rowid 加引号），由结果集元数据判定
		boolean numeric = false;
		String probeSql = "SELECT " + pseudoCol + " FROM `"+tableOwner+"`.`"+tableName+"`"
				+ (null == condition ? "" : condition) + " ORDER BY " + pseudoCol + " LIMIT 1 OFFSET ?";
		long k = 1;
		while(k * splitNumber < total){
			PreparedStatement ps = null;
			ResultSet rs = null;
			try{
				ps = sourceConn.prepareStatement(probeSql);
				ps.setLong(1, k * splitNumber);
				rs = ps.executeQuery();
				if(rs.next()){
					if(0 == boundaries.size()){
						try{
							numeric = isNumericSqlType(rs.getMetaData().getColumnType(1));
						}catch(Exception e){
							logger.debug(">>分块>>读取边界列类型失败，按字符串处理:" + e.getMessage());
						}
					}
					boundaries.add(new Object[]{rs.getObject(1)});
				}else{
					break;
				}
			}finally{
				if(null != rs){
					rs.close();
				}
				if(null != ps){
					ps.close();
				}
			}
			k++;
		}
		logger.debug(">>分块>>:" + tableOwner + "." + tableName + " 分块大小:" + splitNumber + " 边界数:" + boundaries.size());

		if(boundaries.isEmpty()){//探测不到边界（数据量与探测结果不符），退化为整表一条
			List<String> list = new ArrayList<String>();
			list.add("SELECT " + columns + " FROM `"+tableOwner+"`.`"+tableName+"`" + (null == condition ? "" : condition));
			return list;
		}

		// 3) 按半开区间生成分块SQL：(上边界, 下边界]，首块 (-inf,b1]，末块 (bN,+inf)
		List<String> list = new ArrayList<String>();
		String tableRef = "`"+tableOwner+"`.`"+tableName+"`";
		Object prev = null;
		int idx = 0;
		while(idx <= boundaries.size()){
			Object cur = (idx < boundaries.size()) ? boundaries.get(idx)[0] : null;
			String lo = (null == prev) ? null : quoteBoundaryValue(prev, numeric);
			String hi = (null == cur) ? null : quoteBoundaryValue(cur, numeric);
			String rangeSql;
			if(null == lo){
				rangeSql = pseudoCol + " <= " + hi;
			}else if(null == hi){
				rangeSql = pseudoCol + " > " + lo;
			}else{
				rangeSql = pseudoCol + " > " + lo + " AND " + pseudoCol + " <= " + hi;
			}
			String whereHead = (null == condition || "".equals(condition)) ? " WHERE " : condition + " AND ";
			list.add("SELECT " + columns + " FROM " + tableRef + whereHead + rangeSql);
			prev = cur;
			idx++;
		}
		return list;
	}

	/**
	 * 探测可用的 rowid 伪列：优先 rowid，其次 _rowid，都不可用返回 null
	 * @param tableOwner 库名
	 * @param tableName 表名
	 * @param sourceConn 源库连接
	 * @return 伪列名或 null
	 * @throws SQLException 探测语句执行异常时抛出
	 */
	private static String detectRowidColumn(String tableOwner,String tableName,Connection sourceConn) throws SQLException{
		String[] candidates = {"rowid", "_rowid"};
		for(int i = 0; i < candidates.length; i++){
			Statement st = null;
			ResultSet rs = null;
			try{
				st = sourceConn.createStatement();
				rs = st.executeQuery("SELECT " + candidates[i] + " FROM `"+tableOwner+"`.`"+tableName+"` LIMIT 1");
				if(rs.next()){
					return candidates[i];
				}
			}catch(SQLException e){
				logger.debug("伪列探测失败:" + candidates[i] + " " + e.getMessage());
			}finally{
				if(null != rs){
					rs.close();
				}
				if(null != st){
					st.close();
				}
			}
		}
		return null;
	}

	/**
	 * 判断结果集列类型是否为数值型（边界值裸写不加引号）
	 * @param sqlType java.sql.Types 类型码
	 * @return 数值型返回 true
	 */
	private static boolean isNumericSqlType(int sqlType){
		return Types.INTEGER == sqlType || Types.BIGINT == sqlType || Types.SMALLINT == sqlType
				|| Types.TINYINT == sqlType || Types.DECIMAL == sqlType || Types.NUMERIC == sqlType
				|| Types.FLOAT == sqlType || Types.DOUBLE == sqlType || Types.BIT == sqlType
				|| Types.REAL == sqlType;
	}

	/**
	 * 按主键分块：探测边界 + 生成半开区间SQL
	 * @param tableOwner 库名
	 * @param tableName 表名
	 * @param columns 查询列
	 * @param splitNumber 每块行数（分块大小）
	 * @param sourceConn 源库连接
	 * @param total 源表数据量
	 * @param condition 抽取条件（可为空）
	 * @param tableId 表任务ID（可为空，为空时从主键约束读取）
	 * @return 分块SQL列表
	 * @throws SQLException 主键缺失或探测失败时抛出
	 */
	private static List<String> getBlockSQLByPk(String tableOwner,String tableName,String columns,long splitNumber,
			Connection sourceConn,long total,String condition,String tableId) throws SQLException{
		// 1) 取主键列（与getPageSQL一致：pkFlag=Y；条件版无tableId，从库内主键约束取）
		List<String> pkList = new ArrayList<String>();
		if(null != tableId && !"".equals(tableId)){
			TableColumnsTaskMapper tctm = (TableColumnsTaskMapper) SpringUtil.getBean("tableColumnsTaskMapper");
			List<TableColumnsTask> columnList = tctm.getTableColumnsTaskListByTableId(tableId);
			for(TableColumnsTask columnTask:columnList){
				if("Y".equals(columnTask.getPkFlag())){
					pkList.add(columnTask.getColumnName());
				}
			}
		}
		if(pkList.isEmpty()){
			String pkQuery = "SELECT COLUMN_NAME FROM `information_schema`.`KEY_COLUMN_USAGE`"
					+ " WHERE TABLE_SCHEMA = '"+tableOwner+"' AND TABLE_NAME = '"+tableName+"'"
					+ " AND CONSTRAINT_NAME = 'PRIMARY' ORDER BY ORDINAL_POSITION";
			List<LinkedHashMap<String,String>> pkRows = DBUtils.queryListMap(pkQuery, sourceConn);
			if(null != pkRows){
				for(LinkedHashMap<String,String> pkRow:pkRows){
					pkList.add(String.valueOf(pkRow.get("COLUMN_NAME")));
				}
			}
		}
		if(pkList.isEmpty()){
			//无主键：无法构造区间谓词，降级为LIMIT分页（与分页方式行为一致）
			logger.warn("MySQL分块方式未配置主键列，降级为LIMIT分页:" + tableOwner + "." + tableName);
			if(null == condition || "".equals(condition)){
				return (null == tableId)
						? getMsPagingTableSQL("N", tableOwner, tableName, columns, splitNumber, sourceConn, total)
						: getPagingTableSQL(tableId, "N", tableOwner, tableName, columns, splitNumber, sourceConn, total);
			}
			return getPagingTableSQLByCondition(tableOwner, tableName, columns, splitNumber, sourceConn, total, condition);
		}

		// 2) 主键列类型（决定边界值是否加引号）
		Map<String,Boolean> numericMap = new LinkedHashMap<String,Boolean>();
		String colTypeQuery = "SELECT COLUMN_NAME, DATA_TYPE FROM `information_schema`.`COLUMNS`"
				+ " WHERE TABLE_SCHEMA = '"+tableOwner+"' AND TABLE_NAME = '"+tableName+"'";
		List<LinkedHashMap<String,String>> typeRows = DBUtils.queryListMap(colTypeQuery, sourceConn);
		if(null != typeRows){
			for(LinkedHashMap<String,String> typeRow:typeRows){
				String colName = String.valueOf(typeRow.get("COLUMN_NAME"));
				if(pkList.contains(colName)){
					numericMap.put(colName, isNumericDataType(String.valueOf(typeRow.get("DATA_TYPE"))));
				}
			}
		}

		// 3) 分页探测边界：LIMIT 1 OFFSET k*splitNumber 取第 k 块的边界键
		List<Object[]> boundaries = new ArrayList<Object[]>();
		String orderBy = buildOrderBy(pkList);
		String probeSql = "SELECT " + orderBy + " FROM `"+tableOwner+"`.`"+tableName+"`"
				+ (null == condition ? "" : condition) + " ORDER BY " + orderBy + " LIMIT 1 OFFSET ?";
		long k = 1;
		while(k * splitNumber < total){
			PreparedStatement ps = null;
			ResultSet rs = null;
			try{
				ps = sourceConn.prepareStatement(probeSql);
				ps.setLong(1, k * splitNumber);
				rs = ps.executeQuery();
				if(rs.next()){
					Object[] row = new Object[pkList.size()];
					for(int j = 0; j < pkList.size(); j++){
						row[j] = rs.getObject(j + 1);
					}
					boundaries.add(row);
				}else{
					break;
				}
			}finally{
				if(null != rs){
					rs.close();
				}
				if(null != ps){
					ps.close();
				}
			}
			k++;
		}
		logger.debug(">>分块>>:" + tableOwner + "." + tableName + " 分块大小:" + splitNumber + " 边界数:" + boundaries.size());

		if(boundaries.isEmpty()){//探测不到边界（数据量与探测结果不符），退化为整表一条
			List<String> list = new ArrayList<String>();
			list.add("SELECT " + columns + " FROM `"+tableOwner+"`.`"+tableName+"`" + (null == condition ? "" : condition));
			return list;
		}

		// 4) 按半开区间生成分块SQL：(上边界, 下边界]，首块 (-inf,b1]，末块 (bN,+inf)
		List<String> list = new ArrayList<String>();
		String tableRef = "`"+tableOwner+"`.`"+tableName+"`";
		Object[] prev = null;
		int idx = 0;
		while(idx <= boundaries.size()){
			Object[] cur = (idx < boundaries.size()) ? boundaries.get(idx) : null;
			String rangeSql;
			if(1 == pkList.size()){
				//单列主键
				String pk = pkList.get(0);
				String lo = (null == prev) ? null : quoteBoundaryValue(prev[0], numericMap.get(pk));
				String hi = (null == cur) ? null : quoteBoundaryValue(cur[0], numericMap.get(pk));
				if(null == lo){
					rangeSql = "`"+pk+"` <= " + hi;
				}else if(null == hi){
					rangeSql = "`"+pk+"` > " + lo;
				}else{
					rangeSql = "`"+pk+"` > " + lo + " AND `"+pk+"` <= " + hi;
				}
			}else{
				//复合主键：行值比较 (pk1,pk2) > (v1,v2)
				String cols = "(" + joinBackticked(pkList) + ")";
				String lo = (null == prev) ? null : tupleBoundary(prev, numericMap, pkList);
				String hi = (null == cur) ? null : tupleBoundary(cur, numericMap, pkList);
				if(null == lo){
					rangeSql = cols + " <= " + hi;
				}else if(null == hi){
					rangeSql = cols + " > " + lo;
				}else{
					rangeSql = cols + " > " + lo + " AND " + cols + " <= " + hi;
				}
			}
			String whereHead = (null == condition || "".equals(condition)) ? " WHERE " : condition + " AND ";
			list.add("SELECT " + columns + " FROM " + tableRef + whereHead + rangeSql);
			prev = cur;
			idx++;
		}
		return list;
	}

	/**
	 * 拼接 ORDER BY 子句（主键列排序）
	 */
	private static String buildOrderBy(List<String> pkList){
		StringBuffer sb = new StringBuffer();
		for(String pk:pkList){
			sb.append("`").append(pk).append("` , ");
		}
		sb.setLength(sb.length() - 3);
		return sb.toString();
	}

	/**
	 * 拼接反引号列名列表
	 */
	private static String joinBackticked(List<String> pkList){
		StringBuffer sb = new StringBuffer();
		for(String pk:pkList){
			sb.append("`").append(pk).append("`,");
		}
		sb.setLength(sb.length() - 1);
		return sb.toString();
	}

	/**
	 * 复合主键边界值元组：(v1,v2)
	 */
	private static String tupleBoundary(Object[] values, Map<String,Boolean> numericMap, List<String> pkList){
		StringBuffer sb = new StringBuffer("(");
		for(int j = 0; j < pkList.size(); j++){
			if(j > 0){
				sb.append(",");
			}
			sb.append(quoteBoundaryValue(values[j], numericMap.get(pkList.get(j))));
		}
		sb.append(")");
		return sb.toString();
	}

	/**
	 * 边界值引用：数值类型裸写，其余类型加引号转义
	 */
	private static String quoteBoundaryValue(Object value, Boolean numeric){
		if(null == value){
			return "NULL";
		}
		if(null != numeric && numeric){
			return String.valueOf(value);
		}
		String s = value.toString().replace("\\", "\\\\").replace("'", "\\'");
		return "'" + s + "'";
	}

	/**
	 * 判断 data_type 是否为数值类型（边界值裸写不加引号）
	 */
	private static boolean isNumericDataType(String dataType){
		if(null == dataType){
			return false;
		}
		String t = dataType.trim().toUpperCase();
		return "INTEGER".equals(t) || "INT".equals(t) || "TINYINT".equals(t) || "SMALLINT".equals(t)
				|| "MEDIUMINT".equals(t) || "BIGINT".equals(t) || "DECIMAL".equals(t) || "NUMERIC".equals(t)
				|| "FLOAT".equals(t) || "DOUBLE".equals(t) || "BIT".equals(t) || "DEC".equals(t);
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
