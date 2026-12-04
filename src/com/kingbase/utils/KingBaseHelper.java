package com.kingbase.utils;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.sql.Clob;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;

import org.apache.commons.codec.binary.Hex;
import org.apache.log4j.Logger;

import com.core.utils.DBUtils;
import com.core.utils.FileUtils;
import com.core.utils.Helper;
import com.core.utils.StringEncrypter;
import com.core.utils.StringEncrypter.EncryptionException;
import com.zhhr.dao.TableColumnsTaskMapper;
import com.zhhr.entity.MsTableTask;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.TableColumnsTask;
import com.zhhr.entity.TableTask;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.SpringUtil;

/**
 * @author Administrator
 *  
 */
@SuppressWarnings({"unused","unchecked"})
public class KingBaseHelper {
	   public static Logger logger = Logger.getLogger(KingBaseHelper.class);
	
	  /**
	   * Oracle 方式一
	   * 获取目标库创建表SQL语句
	   */
	    public static String getCreateTableSqlByColumnName(Connection srcCon,String srcTableName, String tgtTableName, String tableOwner, String targetOwner,int dataLength)
	      throws Exception
	    {

	      StringBuilder strBuf = new StringBuilder();
	      Statement st = null;
	      ResultSet rst = null;
	      ResultSetMetaData metaData = null;

	    try {
	    	strBuf.append("CREATE TABLE \"").append(targetOwner).append("\".\"").append(tgtTableName).append("\"(").toString();
	    	String sql = "select * from \""+tableOwner+"\".\""+srcTableName+"\"  where 1=2";
			st = srcCon.createStatement();
			rst = st.executeQuery(sql);
			metaData = rst.getMetaData();
			int count = metaData.getColumnCount();
			for(int i=1;i<=metaData.getColumnCount();i++){
				String columnName = metaData.getColumnName(i); //获取指定列的列名称
				String srcColDataType = metaData.getColumnTypeName(i);//返回指定列的数据类型在数据源中的名称。它的返回值是一个String对象；
				strBuf.append(columnName + " " + srcColDataType + "("
						+ dataLength + "),");
			}
			strBuf.append(")");
			String createTableSql = strBuf.toString().replace(",)", ")");
			return createTableSql;
		} catch (Exception e) {
			e.printStackTrace();
			return null;
		}finally{
			if(st != null)
			   st.close();
			if(rst != null)
			   rst.close();
		}
	} 
	   
	/**
	 * 获取创建表SQL语句 方式二
	 * *****SELECT DBMS_METADATA.GET_DDL('TABLE','DEPT','SCOTT') FROM DUAL;*****
	 */
	public static String getCreateTableSqlByDatebase11(Connection srcCon,String srcTableOwner,String srcTableName, String targetOwner,String tgtTableName){
		
		String sql = "SELECT DBMS_METADATA.GET_DDL('TABLE','"+srcTableName+"','"+srcTableOwner+"') FROM DUAL";
		String sql1 = "begin " +
   	 		"DBMS_METADATA.set_transform_param(DBMS_METADATA.session_transform, 'PRETTY', TRUE); " +
   	 		"DBMS_METADATA.set_transform_param(DBMS_METADATA.session_transform, 'SQLTERMINATOR', FALSE); " +
   	 		"DBMS_METADATA.set_transform_param(DBMS_METADATA.session_transform, 'CONSTRAINTS', FALSE); " +
   	 		"DBMS_METADATA.set_transform_param(DBMS_METADATA.session_transform, 'REF_CONSTRAINTS', FALSE); " +
   	 		"DBMS_METADATA.set_transform_param(DBMS_METADATA.session_transform, 'CONSTRAINTS_AS_ALTER', FALSE); " +
   	 		"DBMS_METADATA.set_transform_param(DBMS_METADATA.session_transform, 'STORAGE', FALSE); " +
   	 		"DBMS_METADATA.set_transform_param(DBMS_METADATA.session_transform, 'TABLESPACE',FALSE ); " +
   	 		"DBMS_METADATA.set_transform_param(DBMS_METADATA.session_transform, 'SEGMENT_ATTRIBUTES', FALSE); " +
   	 		"end; ";
		Statement st = null;
	    ResultSet rst = null;
	    StringBuilder strBuf = new StringBuilder();
	    try {
	    	st = srcCon.createStatement();
	    	st.execute(sql1);
			rst = st.executeQuery(sql);
			String s = null;
			while(rst.next()){
				Clob clob = rst.getClob(1);
				String str = oracleClob2Str(clob);
				s = str.substring(str.indexOf("("));
			}
			String createTableSql = strBuf.append("CREATE TABLE \"").append(targetOwner).append("\".\"").append(tgtTableName).append("\"").append(s).toString();
			// zxs add 2017-03-10 暂时如此处理
			if(createTableSql.contains("ON COMMIT DELETE ROWS")){
				createTableSql= createTableSql.substring(0, createTableSql.lastIndexOf("ON COMMIT DELETE ROWS"));
			}
			// zxs add end 2017-03-10 
			logger.debug(createTableSql);
			return createTableSql;
		} catch (SQLException e) {
			e.printStackTrace();
			return null;
		} catch (Exception e) {
			e.printStackTrace();
			return null;
		}finally{
			try {
				if(st != null)
				   st.close();
				if(rst != null)
				   rst.close();
			} catch (Exception e2) {
				e2.printStackTrace();
			}
		}
		
	}
	
	
	
	/**获取本地脱敏创建SQL语句 方式二
	 * @param srcCon 源链接
	 * @param srcTableOwner 原表用户
	 * @param srcTableName 原表名
	 * @param tableTmp 临时表用户+表名
	 * @return
	 * @throws Exception 
	 */
	public static String getLocalCreateTableSqlByDatebase(Connection srcCon,String srcTableOwner,String srcTableName, String tableTmp) throws Exception{
		
		String sql = "SELECT DBMS_METADATA.GET_DDL('TABLE','"+srcTableName+"','"+srcTableOwner+"') FROM DUAL";
		String sql1 = "begin " +
   	 		"DBMS_METADATA.set_transform_param(DBMS_METADATA.session_transform, 'PRETTY', TRUE); " +
   	 		"DBMS_METADATA.set_transform_param(DBMS_METADATA.session_transform, 'SQLTERMINATOR', FALSE); " +
   	 		"DBMS_METADATA.set_transform_param(DBMS_METADATA.session_transform, 'CONSTRAINTS', FALSE); " +
   	 		"DBMS_METADATA.set_transform_param(DBMS_METADATA.session_transform, 'REF_CONSTRAINTS', FALSE); " +
   	 		"DBMS_METADATA.set_transform_param(DBMS_METADATA.session_transform, 'CONSTRAINTS_AS_ALTER', FALSE); " +
   	 		"DBMS_METADATA.set_transform_param(DBMS_METADATA.session_transform, 'STORAGE', FALSE); " +
   	 		"DBMS_METADATA.set_transform_param(DBMS_METADATA.session_transform, 'TABLESPACE',FALSE ); " +
   	 		"DBMS_METADATA.set_transform_param(DBMS_METADATA.session_transform, 'SEGMENT_ATTRIBUTES', FALSE); " +
   	 		"end; ";
		Statement st = null;
	    ResultSet rst = null;
	    StringBuilder strBuf = new StringBuilder();
	    try {
	    	st = srcCon.createStatement();
	    	st.execute(sql1);
			rst = st.executeQuery(sql);
			String s = null;
			while(rst.next()){
				Clob clob = rst.getClob(1);
				String str = oracleClob2Str(clob);
				s = str.substring(str.indexOf("("));
			}
			String createTableSql = strBuf.append("CREATE TABLE ").append(tableTmp).append(" ").append(s).toString();
			// zxs add 2017-03-10 暂时如此处理
			if(createTableSql.contains("ON COMMIT DELETE ROWS")){
				createTableSql= createTableSql.substring(0, createTableSql.lastIndexOf("ON COMMIT DELETE ROWS"));
			}
			//logger.info(createTableSql);
			// zxs add end 2017-03-10 
			return createTableSql;
		} catch (SQLException e) {
			e.printStackTrace();
			throw new SQLException(e);
			//return null;
		} catch (Exception e) {
			e.printStackTrace();
			throw new Exception(e);
			//return null;
		}finally{
			try {
				if(st != null)
				   st.close();
				if(rst != null)
				   rst.close();
			} catch (Exception e2) {
				e2.printStackTrace();
			}
		}
		
	}
	/**
	 *  获取创建表SQL语句 方式三
	 */
	
	public static String getCreateTableSqlByColumnType(){
		
		
		return null;
	}
	
	/**
	 *  oracleClob转换成String类型
	 */
	 public static String oracleClob2Str(Clob clob) throws Exception {
	       return (clob != null ? clob.getSubString(1, (int) clob.length()) : null);
	 }
	 
	 /* 测试方法 */
	 public static void main(String[] args) {
		 try{
             System.out.println("正在连接数据库..........");
             Class.forName( "oracle.jdbc.driver.OracleDriver");//加载驱动程序类
             //String url = "jdbc:db2://192.168.1.131:50000/sample";//url为连接字符串
             String url = "jdbc:oracle:thin:@172.16.1.201:1521/orcl";//url为连接字符串
             String user = "yuw_test32";//数据库用户名
             //String pwd = "123456";//数据库密码
             String pwd = "yuw_test32";//数据库密码
             Connection conn=(Connection)DriverManager.getConnection(url,user,pwd);
             System.out.println("数据库连接成功！！！");
             //String s = getCreateTableSqlByDatebase(conn,"YUW_TEST32","ORDERS","YUW_TEST32","MYTEST");
             String s = getLocalCreateTableSqlByDatebase(conn,"YUW_TEST32","ORDER_DETAIL","\"YUW_TEST32\""+"."+"\"MYTEST\"");
             System.out.println(s);
             
             }catch(Exception e){ 
              System.out.println(e.getMessage());
              //e.printStackTrace();
              System.out.println("数据库连接失败! ! !");
             }
	}

	/**
	 * 获取分页执行sql
	 * 
	 * @param tableOwner
	 * @param tableName
	 * @param columns
	 * @param splitNumber
	 * @param sourceConn
	 * @return
	 * @throws SQLException
	 */
	public static List<String> getPagingTableSQL(TableTask table,String IsSysCount,
			String tableOwner, String tableName, String columns,
			long splitNumber, Connection sourceConn, long total)
			throws SQLException {

		String strQuery = "";

		if (total <= 0) {
			

			if (total <= 0) {
				logger.info(tableOwner + "\".\"" + tableName + ">>数量量为空!");
				return null;
			}
		}else if(splitNumber >= total){//分页数量>=表的总量
			
			List<String> list = new ArrayList<String>();
			list.add("SELECT " + columns+ " FROM \""+ tableOwner + "\".\"" + tableName+ "\"");
			return list;
		}
		// 表需线程数
		long tableThreadNum = 0l;
		if ((total % splitNumber) == 0) {// 整除
			tableThreadNum = total / splitNumber;
		} else {// 有余+1
			tableThreadNum = (total / splitNumber) + 1;
		}
		List<String> list = new ArrayList<String>();
		
		TableColumnsTaskMapper tableColumnsTaskDm=(TableColumnsTaskMapper) SpringUtil.getBean("tableColumnsTaskMapper");
		
		
	//	List<String> cols = tableColumnsTaskDm.getKeyColsByid(table.getTableId());
		
		StringBuffer pkStr = new StringBuffer();
		
		pkStr.append("SELECT a.COLUMN_NAME FROM information_schema.KEY_COLUMN_USAGE a,");
		pkStr.append("information_schema.TABLE_CONSTRAINTS b WHERE a.TABLE_SCHEMA=b.TABLE_SCHEMA and a.TABLE_NAME=b.TABLE_NAME AND ");
		pkStr.append("a.CONSTRAINT_NAME=b.CONSTRAINT_NAME and a.TABLE_SCHEMA='"+tableOwner+"'  AND a.TABLE_NAME='"+tableName+"'");
		pkStr.append(" and CONSTRAINT_TYPE ='PRIMARY KEY'");
		   
		
		List<String> cols = DBUtils.queryListString(pkStr.toString(), sourceConn);
		
		String column ="";
		if(null != cols && cols.size()>=1){
			
			
			for(String col:cols){
				column = column +"\""+col+"\",";	
			}
			
			column = column.substring(0,column.length()-1);
			
			
			
			column = " order by "+column;
		}
		
		
		for (int i = 1; i <= tableThreadNum; i++) {

			String thread_sql = "SELECT " + columns
					+ " FROM (SELECT t.*, ROWNUM \"HuaRui_Rn\" FROM (SELECT * FROM \""
					+ tableOwner + "\".\"" + tableName
					+ "\""+column+") t WHERE ROWNUM <= " + (i * splitNumber)
					+ ") WHERE \"HuaRui_Rn\" > " + ((i - 1) * splitNumber);
			list.add(thread_sql);
		}

		return list;
	}
	/**
	 * 获取分页执行sql
	 * 
	 * @param tableOwner
	 * @param tableName
	 * @param columns
	 * @param splitNumber
	 * @param sourceConn
	 * @return
	 * @throws SQLException
	 */
	public static List<String> getPagingTableSQLMs(String IsSysCount,
			String tableOwner, String tableName, String columns,
			long splitNumber, Connection sourceConn, long total)
			throws SQLException {

		String strQuery = "";

		if (total <= 0) {
			

			if (total <= 0) {
				logger.info(tableOwner + "\".\"" + tableName + ">>数量量为空!");
//				return null;
				List<String> list = new ArrayList<String>();
				list.add("SELECT " + columns+ " FROM \""+ tableOwner + "\".\"" + tableName+ "\"");
				return list;
			}
		}else if(splitNumber >= total){//分页数量>=表的总量
			
			List<String> list = new ArrayList<String>();
			list.add("SELECT " + columns+ " FROM \""+ tableOwner + "\".\"" + tableName+ "\"");
			return list;
		}
		// 表需线程数
		long tableThreadNum = 0l;
		if ((total % splitNumber) == 0) {// 整除
			tableThreadNum = total / splitNumber;
		} else {// 有余+1
			tableThreadNum = (total / splitNumber) + 1;
		}
		List<String> list = new ArrayList<String>();
		for (int i = 1; i <= tableThreadNum; i++) {

			String thread_sql = "SELECT " + columns
					+ " FROM (SELECT t.*, ROWNUM \"HuaRui_Rn\" FROM (SELECT * FROM \""
					+ tableOwner + "\".\"" + tableName
					+ "\") t WHERE ROWNUM <= " + (i * splitNumber)
					+ ") WHERE \"HuaRui_Rn\" > " + ((i - 1) * splitNumber);
			list.add(thread_sql);
		}

		return list;
	}

	/**
	 * 根据条件获取分页执行sql
	 * 
	 * @param tableOwner
	 * @param tableName
	 * @param columns
	 * @param splitNumber
	 * @param sourceConn
	 * @return
	 * @throws SQLException
	 */
	public static List<String> getPagingTableSQLByCondition(String tableOwner, String tableName, String columns,
			long splitNumber, Connection sourceConn, long total,String condition,TableTask table) throws SQLException {
		String strQuery = "";
		//if (total <= 0) {
		//	strQuery = "select count(1) from \"" + tableOwner + "\".\""	+ tableName + "\"" + condition;
		//	total = DBUtils.queryCount(strQuery, sourceConn);

			if (total <= 0) {
				logger.info(tableOwner + "\".\"" + tableName + ">>数量量为空!");
				return null;
			}
	//	}
		// 表需线程数
		long tableThreadNum = 0l;
		if ((total % splitNumber) == 0) {// 整除
			tableThreadNum = total / splitNumber;
		} else {// 有余+1
			tableThreadNum = (total / splitNumber) + 1;
		}
		List<String> list = new ArrayList<String>();
		
		
TableColumnsTaskMapper tableColumnsTaskDm=(TableColumnsTaskMapper) SpringUtil.getBean("tableColumnsTaskMapper");
		
		
		List<String> cols = tableColumnsTaskDm.getKeyColsByid(table.getTableId());
		String column ="";
		if(null != cols && cols.size()>=1){
			
			
			for(String col:cols){
				column = column +"\""+col+"\",";	
			}
			
			column = column.substring(0,column.length()-1);
			
			
			
			column = " order by "+column;
		}
		
		
		
		for (int i = 1; i <= tableThreadNum; i++) {
			String thread_sql = "SELECT " + columns	+ " FROM (SELECT t.*, ROWNUM \"HuaRui_Rn\" FROM (SELECT * FROM \""
					+ tableOwner + "\".\"" + tableName + "\" "+condition+" "+column+") t WHERE ROWNUM <= " + (i * splitNumber)
					+ ") WHERE \"HuaRui_Rn\" > " + ((i - 1) * splitNumber);
			list.add(thread_sql);
		}

		return list;
	}
	
	/**
	 * 根据条件获取分页执行sql
	 * 
	 * @param tableOwner
	 * @param tableName
	 * @param columns
	 * @param splitNumber
	 * @param sourceConn
	 * @return
	 * @throws SQLException
	 */
	public static List<String> getPagingTableSQLByConditionMs(String tableOwner, String tableName, String columns,
			long splitNumber, Connection sourceConn, long total,String condition) throws SQLException {
		String strQuery = "";
		//if (total <= 0) {
		//	strQuery = "select count(1) from \"" + tableOwner + "\".\""	+ tableName + "\"" + condition;
		//	total = DBUtils.queryCount(strQuery, sourceConn);
	//	}
		// 表需线程数
		long tableThreadNum = 0l;
		if ((total % splitNumber) == 0) {// 整除
			tableThreadNum = total / splitNumber;
		} else {// 有余+1
			tableThreadNum = (total / splitNumber) + 1;
		}
		List<String> list = new ArrayList<String>();
		if (total <= 0) {
			logger.info(tableOwner + "\".\"" + tableName + ">>获取数量量为空!");
//			return null;
			String thread_sql = "SELECT " + columns	+ " FROM (SELECT t.*, ROWNUM \"HuaRui_Rn\" FROM (SELECT * FROM \""
					+ tableOwner + "\".\"" + tableName + "\" "+condition+") t WHERE ROWNUM <= " + (1 * splitNumber)
					+ ") WHERE \"HuaRui_Rn\" > " + ((1 - 1) * splitNumber);
			list.add(thread_sql);
		}else{
			for (int i = 1; i <= tableThreadNum; i++) {
				String thread_sql = "SELECT " + columns	+ " FROM (SELECT t.*, ROWNUM \"HuaRui_Rn\" FROM (SELECT * FROM \""
						+ tableOwner + "\".\"" + tableName + "\" "+condition+") t WHERE ROWNUM <= " + (i * splitNumber)
						+ ") WHERE \"HuaRui_Rn\" > " + ((i - 1) * splitNumber);
				list.add(thread_sql);
			}
		}
		

		return list;
	}

	/**
	 * 分区表获取分页执行sql
	 * 
	 * @param tableOwner
	 *            表用户
	 * @param tableName
	 *            表名
	 * @param cols
	 *            字段列名:例子:col1,col2,col3
	 * @param PartitionSize
	 *            分页数
	 * @param con
	 *            源数据库连接
	 * @return List<String(分页SQL)>
	 * @throws SQLException
	 */

	public static List<String> getPartitionsTableSQL(String tableOwner,
			String tableName, String cols, long PartitionSize, Connection con,TableTask table)
			throws SQLException {
		Map<String,List<String>> partition = new LinkedHashMap<String,List<String>>();
		List<String> list = new ArrayList<String>();// List(分块后的分页sql)

		String all_tab_partitions_sql = "Select table_owner,table_name,partition_name "
				+ " from all_tab_partitions where table_name='"
				+ tableName
				+ "'" + " and table_owner='" + tableOwner + "'";

		logger.debug("all_tab_partitions_sql>>:" + all_tab_partitions_sql);
		List partitionList = DBUtils.queryListMap(all_tab_partitions_sql, con);

		Map partitionMap = new HashMap();

		if (null != partitionList && partitionList.size() >= 1) {
			String partition_name = "";// 分区名称
			long partitionCount = 0L;// 分区表数据量
			String partitionCountSql = ""; // 分区表数据量SQL
			long OraclesplitCount = 0L;// 分页数

			long StartSel = 0;// 分页开始
			long EndSel = 0;// 分页结束

			String splistSql = "";// 分区分页sql

			for (int i = 0; i < partitionList.size(); i++) {
				List<String> partitionMapList = new ArrayList<String>();
				partitionMap = (Map) partitionList.get(i);
				partition_name = (String) partitionMap.get("PARTITION_NAME");

				partitionCountSql = "select count(1) from \"" + tableOwner
						+ "\".\"" + tableName + "\" partition("
						+ partition_name + ")";

				logger.info("分区表["+tableOwner+"."+tableName+"]获取分区count=开始SQL=:" + partitionCountSql);

				partitionCount = DBUtils.queryCount(partitionCountSql, con);

				logger.info("分区表["+tableOwner+"."+tableName+"]获取分区count=结束=数据量=::"+partitionCount);
				
				OraclesplitCount = partitionCount / PartitionSize;// 分页数

				if (OraclesplitCount == 0) {
					partitionMapList.add("select " + cols + " from \"" + tableOwner	+ "\".\"" + tableName + "\" partition("	+ partition_name + ")");
					list.add("select " + cols + " from \"" + tableOwner
							+ "\".\"" + tableName + "\" partition("
							+ partition_name + ")");

				} else {
					for (int y = 0; y <= OraclesplitCount; y++) {
						EndSel = y * PartitionSize + PartitionSize;
						StartSel = y * PartitionSize;
						splistSql = "select " + cols
								+ " from (select rownum as rn,\"" + tableOwner
								+ "\".\"" + tableName + "\".* from \""
								+ tableOwner + "\".\"" + tableName
								+ "\"   partition(" + partition_name
								+ ")  where  rownum <=" + EndSel + ") b "
								+ "where rn>" + StartSel + " and rn<=" + EndSel;
						partitionMapList.add(splistSql);
						list.add(splistSql);
					}
				}
				partition.put(partition_name, partitionMapList);
			}
			table.setPartition(partition);
			return list;
		}
		return null;

	}
	
	public static List<String> getTableShell(TableTask table,SourceTargetDef source,SourceTargetDef target,String columns){
		// /usr/lib/oracle/11.1/client64/bin/sqluldr2 user=test/test@172.16.1.120/test  query=" SELECT  * FROM  TEST.archiveinfo"  FILE=/home/jiaxing/files/bigcsv/archiveinfo.csv    array=20000
		StringBuffer shellSb=new StringBuffer();
		 String ip = source.getIpAddress();
		 int port = source.getPortNumber();
		 String dataBaseName = source.getDatabaseName();
		 String user = source.getDatabaseUser();
		String pass = source.getDatabasePassword();
		String exportToolPath = ParamUtil.getParamValue("ORACLE_EXPORTTOOL_PATH");
		 try {
			 StringEncrypter stringEncrypter = new StringEncrypter("DESede");
			pass = stringEncrypter.decrypt(pass);
		} catch (EncryptionException e) {
			e.printStackTrace();
		}
		//shellSb.append("/usr/lib/oracle/11.1/client64/bin/sqluldr2 user=test/test@172.16.1.120/test ")
		 shellSb.append(exportToolPath)
		 .append(" user=")
		 .append(user)
		 .append("/")
		 .append(pass)
		 .append("@")
		 .append(ip)
		 .append(":")
		 .append(port)
		 .append("/")
		 .append(dataBaseName)
		 // 自段是否加双引号
		 .append(" query=\" SELECT  /*+ parallel(t,2) */ " + columns.replace("\"", "")+ " FROM "+ table.getTableOwner() + "." + table.getTableName()+ "  t ;\" escape='0x5C' escf=0x0A esct=0x20 FILE=")
		// .append(" query=\" SELECT  /*+ parallel(t,2) */ " + columns.replace("\"", "")+ " FROM "+ table.getTableOwner() + "." + table.getTableName()+ "  t ;\"  escape=0x5c FILE=")
		.append(table.getTargetTableOwner()+File.separator+table.getTableOwner() +File.separator+table.getTableName()+File.separator+table.getTableName());
		//切割 -_-0
		//.append("_%B  batch=yes safe=yes array=20000 rows=3000000");
		//未切割
		if ("MASKING".equals(table.getBussineType())) {
			shellSb.append("-_-%B");
			shellSb.append(target.getFileSuffix());
			shellSb.append(".mask  head=no  safe=yes batch=yes  rows=2000000 array=20000 ")
			.append(" field=0x01  charset=");
		}else {
			//迁移
			shellSb.append(target.getFileSuffix()==null?"":target.getFileSuffix()).append("  safe=yes array=20000 field=0x")
			.append(Hex.encodeHexString(target.getFileSeparator().getBytes()))
			.append(" head=").append("Y".equals(target.getFileCharset())?"yes ":"no ")
			.append(" charset=");	
		}
		if("WE8ISO8859P1".equals(source.getFileCharset())) {
			shellSb.append(source.getFileCharset());
		}else if("UTF-8".equals(target.getFileCharset())) {
			shellSb.append("utf8");
		}else {
			shellSb.append(target.getFileCharset());
		}
		//shellSb.append("UTF-8".equals(target.getFileCharset())?"utf8":target.getFileCharset());
		logger.info("ORACLE SHELL:"+shellSb);
		List<String> list = new ArrayList<String>();
		list.add(shellSb.toString());
			return list;
	}
	/**
	 * 
	 * @param tableOwner
	 * @param tableName
	 * @param cols
	 * @param PartitionSize
	 * @param con
	 * @param mstable
	 * @return
	 * @throws SQLException
	 */
	public static List<String> getPartitionsTableSQL(String tableOwner,
			String tableName, String cols, long PartitionSize, Connection con,MsTableTask mstable)
			throws SQLException {
		Map<String,List<String>> partition = new LinkedHashMap<String,List<String>>();
		List<String> list = new ArrayList<String>();// List(分块后的分页sql)

		String all_tab_partitions_sql = "Select table_owner,table_name,partition_name "
				+ " from all_tab_partitions where table_name='"
				+ tableName
				+ "'" + " and table_owner='" + tableOwner + "'";

		logger.debug("all_tab_partitions_sql>>:" + all_tab_partitions_sql);
		List partitionList = DBUtils.queryListMap(all_tab_partitions_sql, con);

		Map partitionMap = new HashMap();

		if (null != partitionList && partitionList.size() >= 1) {
			String partition_name = "";// 分区名称
			long partitionCount = 0L;// 分区表数据量
			String partitionCountSql = ""; // 分区表数据量SQL
			long OraclesplitCount = 0L;// 分页数

			long StartSel = 0;// 分页开始
			long EndSel = 0;// 分页结束

			String splistSql = "";// 分区分页sql

			for (int i = 0; i < partitionList.size(); i++) {
				List<String> partitionMapList = new ArrayList<String>();
				partitionMap = (Map) partitionList.get(i);
				partition_name = (String) partitionMap.get("PARTITION_NAME");

				partitionCountSql = "select count(1) from \"" + tableOwner
						+ "\".\"" + tableName + "\" partition("
						+ partition_name + ")";

				logger.info("分区表["+tableOwner+"."+tableName+"]获取分区count=开始SQL=:" + partitionCountSql);

				partitionCount = DBUtils.queryCount(partitionCountSql, con);

				logger.info("分区表["+tableOwner+"."+tableName+"]获取分区count=结束=数据量=::"+partitionCount);
				
				OraclesplitCount = partitionCount / PartitionSize;// 分页数

				if (OraclesplitCount == 0) {
					partitionMapList.add("select " + cols + " from \"" + tableOwner	+ "\".\"" + tableName + "\" partition("	+ partition_name + ")");
					list.add("select " + cols + " from \"" + tableOwner
							+ "\".\"" + tableName + "\" partition("
							+ partition_name + ")");

				} else {
					for (int y = 0; y <= OraclesplitCount; y++) {
						EndSel = y * PartitionSize + PartitionSize;
						StartSel = y * PartitionSize;
						splistSql = "select " + cols
								+ " from (select rownum as rn,\"" + tableOwner
								+ "\".\"" + tableName + "\".* from \""
								+ tableOwner + "\".\"" + tableName
								+ "\"   partition(" + partition_name
								+ ")  where  rownum <=" + EndSel + ") b "
								+ "where rn>" + StartSel + " and rn<=" + EndSel;
						partitionMapList.add(splistSql);
						list.add(splistSql);
					}
				}
				partition.put(partition_name, partitionMapList);
			}
			mstable.setPartition(partition);
			return list;
		}
		return null;

	}
	/**
	 * 
	 * @param tableOwner
	 * @param tableName
	 * @param cols
	 * @param PartitionSize
	 * @param con
	 * @param mstable
	 * @return
	 * @throws SQLException
	 */
	public static List<String> getPartitionsTableSQLMs(String tableOwner,
			String tableName, String cols, long PartitionSize, Connection con,MsTableTask mstable)
			throws SQLException {
		Map<String,List<String>> partition = new LinkedHashMap<String,List<String>>();
		List<String> list = new ArrayList<String>();// List(分块后的分页sql)

		String all_tab_partitions_sql = "Select table_owner,table_name,partition_name "
				+ " from all_tab_partitions where table_name='"
				+ tableName
				+ "'" + " and table_owner='" + tableOwner + "'";

		logger.debug("all_tab_partitions_sql>>:" + all_tab_partitions_sql);
		List partitionList = DBUtils.queryListMap(all_tab_partitions_sql, con);

		Map partitionMap = new HashMap();

		if (null != partitionList && partitionList.size() >= 1) {
			String partition_name = "";// 分区名称
			long partitionCount = 0L;// 分区表数据量
			String partitionCountSql = ""; // 分区表数据量SQL
			long OraclesplitCount = 0L;// 分页数

			long StartSel = 0;// 分页开始
			long EndSel = 0;// 分页结束

			String splistSql = "";// 分区分页sql

			for (int i = 0; i < partitionList.size(); i++) {
				List<String> partitionMapList = new ArrayList<String>();
				partitionMap = (Map) partitionList.get(i);
				partition_name = (String) partitionMap.get("PARTITION_NAME");

				partitionCountSql = "select count(1) from \"" + tableOwner
						+ "\".\"" + tableName + "\" partition("
						+ partition_name + ")";

				logger.info("分区表["+tableOwner+"."+tableName+"]获取分区count=开始SQL=:" + partitionCountSql);

				partitionCount = DBUtils.queryCountMs(partitionCountSql, con);

				logger.info("分区表["+tableOwner+"."+tableName+"]获取分区count=结束=数据量=::"+partitionCount);
				
				OraclesplitCount = partitionCount / PartitionSize;// 分页数

				if (OraclesplitCount == 0) {
					partitionMapList.add("select " + cols + " from \"" + tableOwner	+ "\".\"" + tableName + "\" partition("	+ partition_name + ")");
					list.add("select " + cols + " from \"" + tableOwner
							+ "\".\"" + tableName + "\" partition("
							+ partition_name + ")");

				} else {
					for (int y = 0; y <= OraclesplitCount; y++) {
						EndSel = y * PartitionSize + PartitionSize;
						StartSel = y * PartitionSize;
						splistSql = "select " + cols
								+ " from (select rownum as rn,\"" + tableOwner
								+ "\".\"" + tableName + "\".* from \""
								+ tableOwner + "\".\"" + tableName
								+ "\"   partition(" + partition_name
								+ ")  where  rownum <=" + EndSel + ") b "
								+ "where rn>" + StartSel + " and rn<=" + EndSel;
						partitionMapList.add(splistSql);
						list.add(splistSql);
					}
				}
				partition.put(partition_name, partitionMapList);
			}
			mstable.setPartition(partition);
			return list;
		}
		return null;

	}
	/**
	 * 分区表获取分页执行sql
	 * 
	 * @param tableOwner
	 *            表用户
	 * @param tableName
	 *            表名
	 * @param cols
	 *            字段列名:例子:col1,col2,col3
	 * @param PartitionSize
	 *            分页数
	 * @param con
	 *            源数据库连接
	 * @return List<String(分页SQL)>
	 * @throws SQLException
	 */

	public static Map getPartitionsTableSQLAndSourceCount(String tableOwner,
			String tableName, String cols, long PartitionSize, Connection con)
			throws SQLException {

		Map retMap =  new HashMap();
		
		long sourceCount=0L;
		
		List<String> list = new ArrayList<String>();// List(分块后的分页sql)

		String all_tab_partitions_sql = "Select table_owner,table_name,partition_name "
				+ " from all_tab_partitions where table_name='"
				+ tableName
				+ "'" + " and table_owner='" + tableOwner + "'";

		logger.debug("all_tab_partitions_sql>>:" + all_tab_partitions_sql);
		List partitionList = DBUtils.queryListMap(all_tab_partitions_sql, con);

		Map partitionMap = new HashMap();

		if (null != partitionList && partitionList.size() >= 1) {
			String partition_name = "";// 分区名称
			long partitionCount = 0L;// 分区表数据量
			String partitionCountSql = ""; // 分区表数据量SQL
			long OraclesplitCount = 0L;// 分页数

			long StartSel = 0;// 分页开始
			long EndSel = 0;// 分页结束

			String splistSql = "";// 分区分页sql

			for (int i = 0; i < partitionList.size(); i++) {
				partitionMap = (Map) partitionList.get(i);
				partition_name = (String) partitionMap.get("PARTITION_NAME");

				partitionCountSql = "select count(1) from \"" + tableOwner
						+ "\".\"" + tableName + "\" partition("
						+ partition_name + ")";

				logger.info("分区表["+tableOwner+"."+tableName+"]获取分区count=开始SQL=:" + partitionCountSql);

				partitionCount = DBUtils.queryCount(partitionCountSql, con);

				logger.info("分区表["+tableOwner+"."+tableName+"]获取分区count=结束=数据量=::"+partitionCount);
				sourceCount = sourceCount +partitionCount;
				OraclesplitCount = partitionCount / PartitionSize;// 分页数

				if (OraclesplitCount == 0) {

					list.add("select " + cols + " from \"" + tableOwner
							+ "\".\"" + tableName + "\" partition("
							+ partition_name + ")");

				} else {
					for (int y = 0; y <= OraclesplitCount; y++) {
						EndSel = y * PartitionSize + PartitionSize;
						StartSel = y * PartitionSize;

						splistSql = "select " + cols
								+ " from (select rownum as \"HuaRui_Rn\",\"" + tableOwner
								+ "\".\"" + tableName + "\".* from \""
								+ tableOwner + "\".\"" + tableName
								+ "\"   partition(" + partition_name
								+ ")  where  rownum <=" + EndSel + ") b "
								+ "where \"HuaRui_Rn\">" + StartSel + " and \"HuaRui_Rn\"<=" + EndSel;

						list.add(splistSql);

					}
				}

			}
			retMap.put("list",list);
			retMap.put("sourceCount",sourceCount);
			
			return retMap;

		}

		return null;

	}
	
	
	
	/**
	 * 分区表获取分页执行sql
	 * 
	 * @param tableOwner
	 *            表用户
	 * @param tableName
	 *            表名
	 * @param cols
	 *            字段列名:例子:col1,col2,col3
	 * @param PartitionSize
	 *            分页数
	 * @param con
	 *            源数据库连接
	 * @return List<String(分页SQL)>
	 * @throws SQLException
	 */

	public static Map getPartitionsTableSQLAndSourceCountAndPer(String tableOwner,
			String tableName, String cols, long PartitionSize, Connection con)
			throws SQLException {

		Map retMap =  new HashMap();
		
		long sourceCount=0L;
		
		List<String> list = new ArrayList<String>();// List(分块后的分页sql)

		String all_tab_partitions_sql = "Select table_owner,table_name,partition_name "
				+ " from all_tab_partitions where table_name='"
				+ tableName
				+ "'" + " and table_owner='" + tableOwner + "'";

		logger.debug("all_tab_partitions_sql>>:" + all_tab_partitions_sql);
		List partitionList = DBUtils.queryListMap(all_tab_partitions_sql, con);

		Map partitionMap = new HashMap();

		if (null != partitionList && partitionList.size() >= 1) {
			String partition_name = "";// 分区名称
			long partitionCount = 0L;// 分区表数据量
			String partitionCountSql = ""; // 分区表数据量SQL
			long OraclesplitCount = 0L;// 分页数

			long StartSel = 0;// 分页开始
			long EndSel = 0;// 分页结束

			String splistSql = "";// 分区分页sql

			for (int i = 0; i < partitionList.size(); i++) {
				partitionMap = (Map) partitionList.get(i);
				partition_name = (String) partitionMap.get("PARTITION_NAME");

				partitionCountSql = "select count(1) from \"" + tableOwner
						+ "\".\"" + tableName + "\" partition("
						+ partition_name + ")";

				logger.info("分区表["+tableOwner+"."+tableName+"]获取分区count=开始SQL=:" + partitionCountSql);

				partitionCount = DBUtils.queryCount(partitionCountSql, con);

				logger.info("分区表["+tableOwner+"."+tableName+"]获取分区count=结束=数据量=::"+partitionCount);
				sourceCount = sourceCount +partitionCount;
				OraclesplitCount = partitionCount / PartitionSize;// 分页数

				if (OraclesplitCount == 0) {

					list.add("select " + cols + ",rowid huarui_id  from \"" + tableOwner
							+ "\".\"" + tableName + "\" partition("
							+ partition_name + ")");

				} else {
					for (int y = 0; y <= OraclesplitCount; y++) {
						EndSel = y * PartitionSize + PartitionSize;
						StartSel = y * PartitionSize;

						splistSql = "select " + cols+",huarui_id"
								+ " from (select rownum as \"HuaRui_Rn\",rowid huarui_id ,\"" + tableOwner
								+ "\".\"" + tableName + "\".* from \""
								+ tableOwner + "\".\"" + tableName
								+ "\"   partition(" + partition_name
								+ ")  where  rownum <=" + EndSel + ") b "
								+ "where \"HuaRui_Rn\">" + StartSel + " and \"HuaRui_Rn\"<=" + EndSel;

						list.add(splistSql);

					}
				}

			}
			retMap.put("list",list);
			retMap.put("sourceCount",sourceCount);
			
			return retMap;

		}

		return null;

	}

	/**
	 * 根据条件分区表获取分页执行sql
	 * 
	 * @param tableOwner 表用户
	 * @param tableName 表名
	 * @param cols 字段列名:例子:col1,col2,col3
	 * @param PartitionSize 分页数
	 * @param con 源数据库连接
	 * @return List<String(分页SQL)>
	 * @throws SQLException
	 */

	public static List<String> getPartitionsTableSQLByCondition(String tableOwner,
			String tableName, String cols, long PartitionSize, Connection con,String condition,TableTask table)
			throws SQLException {
		Map<String,List<String>> partition = new LinkedHashMap<String,List<String>>();
		List<String> list = new ArrayList<String>();// List(分块后的分页sql)
		String all_tab_partitions_sql = "Select table_owner,table_name,partition_name "	+ " from all_tab_partitions where table_name='"+ tableName
				+ "'" + " and table_owner='" + tableOwner + "'";
		logger.debug("all_tab_partitions_sql>>:" + all_tab_partitions_sql);
		List partitionList = DBUtils.queryListMap(all_tab_partitions_sql, con);
		Map partitionMap = new HashMap();
		if (null != partitionList && partitionList.size() >= 1) {
			String partition_name = "";// 分区名称
			long partitionCount = 0L;// 分区表数据量
			String partitionCountSql = ""; // 分区表数据量SQL
			long OraclesplitCount = 0L;// 分页数
			long StartSel = 0;// 分页开始
			long EndSel = 0;// 分页结束
			String splistSql = "";// 分区分页sql

			for (int i = 0; i < partitionList.size(); i++) {
				List<String> partitionMapList = new ArrayList<String>();
				partitionMap = (Map) partitionList.get(i);
				partition_name = (String) partitionMap.get("PARTITION_NAME");
				partitionCountSql = "select count(1) from \"" + tableOwner + "\".\"" + tableName + "\" partition("+ partition_name + ")"+condition;
				logger.info("分区表子集["+tableOwner+"."+tableName+"]获取分区countSQL=开始=:" + partitionCountSql);
				partitionCount = DBUtils.queryCount(partitionCountSql, con);
				logger.info("分区表子集["+tableOwner+"."+tableName+"]获取分区countSQL=结束=数据量=::"+partitionCount);
				
				
				if(partitionCount==0){
					logger.info("分区表子集["+tableOwner+"."+tableName+"]获取分区countSQL=结束=数据量=0直接跳过!");
					continue;
				}
				
				OraclesplitCount = partitionCount / PartitionSize;// 分页数
				if (OraclesplitCount == 0) {
					partitionMapList.add("select " + cols + " from \"" + tableOwner+ "\".\"" + tableName + "\" partition(" + partition_name + ") " +condition);
					list.add("select " + cols + " from \"" + tableOwner+ "\".\"" + tableName + "\" partition(" + partition_name + ") " +condition);
				} else {
					for (int y = 0; y <= OraclesplitCount; y++) {
						EndSel = y * PartitionSize + PartitionSize;
						StartSel = y * PartitionSize;

						splistSql = "select " + cols + " from (select rownum as \"HuaRui_Rn\",\"" + tableOwner
								+ "\".\"" + tableName + "\".* from \"" + tableOwner + "\".\"" + tableName
								+ "\" partition(" + partition_name + ") "+condition+" and rownum <=" + EndSel + ") b "
								+ "where \"HuaRui_Rn\">" + StartSel + " and \"HuaRui_Rn\"<=" + EndSel;
						partitionMapList.add(splistSql);
						list.add(splistSql);
					}
				}
				partition.put(partition_name, partitionMapList);
			}
			table.setPartition(partition);
			return list;
		}
		return null;
	}
	
	
	
	/**
	 * 根据条件分区表获取分页执行sql
	 * 
	 * @param tableOwner 表用户
	 * @param tableName 表名
	 * @param cols 字段列名:例子:col1,col2,col3
	 * @param PartitionSize 分页数
	 * @param con 源数据库连接
	 * @return List<String(分页SQL)>
	 * @throws SQLException
	 */

	public static List<String> getPartitionsTableSQLByConditionAndPer(String tableOwner,
			String tableName, String cols, long PartitionSize, Connection con,String condition,TableTask table)
			throws SQLException {
		Map<String,List<String>> partition = new LinkedHashMap<String,List<String>>();
		List<String> list = new ArrayList<String>();// List(分块后的分页sql)
		String all_tab_partitions_sql = "Select table_owner,table_name,partition_name "	+ " from all_tab_partitions where table_name='"+ tableName
				+ "'" + " and table_owner='" + tableOwner + "'";
		logger.debug("all_tab_partitions_sql>>:" + all_tab_partitions_sql);
		List partitionList = DBUtils.queryListMap(all_tab_partitions_sql, con);
		Map partitionMap = new HashMap();
		if (null != partitionList && partitionList.size() >= 1) {
			String partition_name = "";// 分区名称
			long partitionCount = 0L;// 分区表数据量
			String partitionCountSql = ""; // 分区表数据量SQL
			long OraclesplitCount = 0L;// 分页数
			long StartSel = 0;// 分页开始
			long EndSel = 0;// 分页结束
			String splistSql = "";// 分区分页sql

			for (int i = 0; i < partitionList.size(); i++) {
				List<String> partitionMapList = new ArrayList<String>();
				partitionMap = (Map) partitionList.get(i);
				partition_name = (String) partitionMap.get("PARTITION_NAME");
				partitionCountSql = "select count(1) from \"" + tableOwner + "\".\"" + tableName + "\" partition("+ partition_name + ")"+condition;
				logger.info("分区表子集["+tableOwner+"."+tableName+"]获取分区countSQL=开始=:" + partitionCountSql);
				partitionCount = DBUtils.queryCount(partitionCountSql, con);
				logger.info("分区表子集["+tableOwner+"."+tableName+"]获取分区countSQL=结束=数据量=::"+partitionCount);
				
				
				if(partitionCount==0){
					logger.info("分区表子集["+tableOwner+"."+tableName+"]获取分区countSQL=结束=数据量=0直接跳过!");
					continue;
				}
				
				OraclesplitCount = partitionCount / PartitionSize;// 分页数
				if (OraclesplitCount == 0) {
					partitionMapList.add("select " + cols + ",rowid huarui_id  from \"" + tableOwner+ "\".\"" + tableName + "\" partition(" + partition_name + ") " +condition);
					list.add("select " + cols + ",rowid huarui_id  from \"" + tableOwner+ "\".\"" + tableName + "\" partition(" + partition_name + ") " +condition);
				} else {
					for (int y = 0; y <= OraclesplitCount; y++) {
						EndSel = y * PartitionSize + PartitionSize;
						StartSel = y * PartitionSize;

						splistSql = "select " + cols + ",huarui_id  from (select rownum as \"HuaRui_Rn\",rowid huarui_id ,\"" + tableOwner
								+ "\".\"" + tableName + "\".* from \"" + tableOwner + "\".\"" + tableName
								+ "\" partition(" + partition_name + ") "+condition+" and rownum <=" + EndSel + ") b "
								+ "where \"HuaRui_Rn\">" + StartSel + " and \"HuaRui_Rn\"<=" + EndSel;
						partitionMapList.add(splistSql);
						list.add(splistSql);
					}
				}
				partition.put(partition_name, partitionMapList);
			}
			table.setPartition(partition);
			return list;
		}
		return null;
	}
	
	/**
	 * 根据条件分区表获取分页执行sql
	 * 
	 * @param tableOwner 表用户
	 * @param tableName 表名
	 * @param cols 字段列名:例子:col1,col2,col3
	 * @param PartitionSize 分页数
	 * @param con 源数据库连接
	 * @return List<String(分页SQL)>
	 * @throws SQLException
	 */

	public static List<String> getPartitionsTableSQLByConditionMs(String tableOwner,
			String tableName, String cols, long PartitionSize, Connection con,String condition,TableTask table)
			throws SQLException {
		Map<String,List<String>> partition = new LinkedHashMap<String,List<String>>();
		List<String> list = new ArrayList<String>();// List(分块后的分页sql)
		String all_tab_partitions_sql = "Select table_owner,table_name,partition_name "	+ " from all_tab_partitions where table_name='"+ tableName
				+ "'" + " and table_owner='" + tableOwner + "'";
		logger.debug("all_tab_partitions_sql>>:" + all_tab_partitions_sql);
		List partitionList = DBUtils.queryListMapMs(all_tab_partitions_sql, con);
		Map partitionMap = new HashMap();
		if (null != partitionList && partitionList.size() >= 1) {
			String partition_name = "";// 分区名称
			long partitionCount = 0L;// 分区表数据量
			String partitionCountSql = ""; // 分区表数据量SQL
			long OraclesplitCount = 0L;// 分页数
			long StartSel = 0;// 分页开始
			long EndSel = 0;// 分页结束
			String splistSql = "";// 分区分页sql

			for (int i = 0; i < partitionList.size(); i++) {
				List<String> partitionMapList = new ArrayList<String>();
				partitionMap = (Map) partitionList.get(i);
				partition_name = (String) partitionMap.get("PARTITION_NAME");
				partitionCountSql = "select count(1) from \"" + tableOwner + "\".\"" + tableName + "\" partition("+ partition_name + ")"+condition;
				logger.info("分区表子集["+tableOwner+"."+tableName+"]获取分区countSQL=开始=:" + partitionCountSql);
				partitionCount = DBUtils.queryCount(partitionCountSql, con);
				logger.info("分区表子集["+tableOwner+"."+tableName+"]获取分区countSQL=结束=数据量=::"+partitionCount);
				
				
				if(partitionCount==0){
					logger.info("分区表子集["+tableOwner+"."+tableName+"]获取分区countSQL=结束=数据量=0直接跳过!");
//					continue;
				}
				
				OraclesplitCount = partitionCount / PartitionSize;// 分页数
				if (OraclesplitCount == 0) {
					partitionMapList.add("select " + cols + " from \"" + tableOwner+ "\".\"" + tableName + "\" partition(" + partition_name + ") " +condition);
					list.add("select " + cols + " from \"" + tableOwner+ "\".\"" + tableName + "\" partition(" + partition_name + ") " +condition);
				} else {
					for (int y = 0; y <= OraclesplitCount; y++) {
						EndSel = y * PartitionSize + PartitionSize;
						StartSel = y * PartitionSize;

						splistSql = "select " + cols + " from (select rownum as \"HuaRui_Rn\",\"" + tableOwner
								+ "\".\"" + tableName + "\".* from \"" + tableOwner + "\".\"" + tableName
								+ "\" partition(" + partition_name + ") "+condition+" and rownum <=" + EndSel + ") b "
								+ "where \"HuaRui_Rn\">" + StartSel + " and \"HuaRui_Rn\"<=" + EndSel;
						partitionMapList.add(splistSql);
						list.add(splistSql);
					}
				}
				partition.put(partition_name, partitionMapList);
			}
			table.setPartition(partition);
			return list;
		}
		return null;
	}
	/**
	 * 
	 * @param tableOwner
	 * @param tableName
	 * @param cols
	 * @param PartitionSize
	 * @param con
	 * @param condition
	 * @param mstable
	 * @return
	 * @throws SQLException
	 */
	public static List<String> getPartitionsTableSQLByCondition(String tableOwner,
			String tableName, String cols, long PartitionSize, Connection con,String condition,MsTableTask mstable)
			throws SQLException {
		Map<String,List<String>> partition = new LinkedHashMap<String,List<String>>();
		List<String> list = new ArrayList<String>();// List(分块后的分页sql)
		String all_tab_partitions_sql = "Select table_owner,table_name,partition_name "	+ " from all_tab_partitions where table_name='"+ tableName
				+ "'" + " and table_owner='" + tableOwner + "'";
		logger.debug("all_tab_partitions_sql>>:" + all_tab_partitions_sql);
		List partitionList = DBUtils.queryListMap(all_tab_partitions_sql, con);
		Map partitionMap = new HashMap();
		if (null != partitionList && partitionList.size() >= 1) {
			String partition_name = "";// 分区名称
			long partitionCount = 0L;// 分区表数据量
			String partitionCountSql = ""; // 分区表数据量SQL
			long OraclesplitCount = 0L;// 分页数
			long StartSel = 0;// 分页开始
			long EndSel = 0;// 分页结束
			String splistSql = "";// 分区分页sql

			for (int i = 0; i < partitionList.size(); i++) {
				List<String> partitionMapList = new ArrayList<String>();
				partitionMap = (Map) partitionList.get(i);
				partition_name = (String) partitionMap.get("PARTITION_NAME");
				partitionCountSql = "select count(1) from \"" + tableOwner + "\".\"" + tableName + "\" partition("+ partition_name + ")"+condition;
				logger.info("分区表子集["+tableOwner+"."+tableName+"]获取分区countSQL=开始=:" + partitionCountSql);
				partitionCount = DBUtils.queryCount(partitionCountSql, con);
				logger.info("分区表子集["+tableOwner+"."+tableName+"]获取分区countSQL=结束=数据量=::"+partitionCount);
				
				
				if(partitionCount==0){
					logger.info("分区表子集["+tableOwner+"."+tableName+"]获取分区countSQL=结束=数据量=0直接跳过!");
					continue;
				}
				
				OraclesplitCount = partitionCount / PartitionSize;// 分页数
				if (OraclesplitCount == 0) {
					partitionMapList.add("select " + cols + " from \"" + tableOwner+ "\".\"" + tableName + "\" partition(" + partition_name + ") " +condition);
					list.add("select " + cols + " from \"" + tableOwner+ "\".\"" + tableName + "\" partition(" + partition_name + ") " +condition);
				} else {
					for (int y = 0; y <= OraclesplitCount; y++) {
						EndSel = y * PartitionSize + PartitionSize;
						StartSel = y * PartitionSize;

						splistSql = "select " + cols + " from (select rownum as \"HuaRui_Rn\",\"" + tableOwner
								+ "\".\"" + tableName + "\".* from \"" + tableOwner + "\".\"" + tableName
								+ "\" partition(" + partition_name + ") "+condition+" and rownum <=" + EndSel + ") b "
								+ "where \"HuaRui_Rn\">" + StartSel + " and \"HuaRui_Rn\"<=" + EndSel;
						partitionMapList.add(splistSql);
						list.add(splistSql);
					}
				}
				partition.put(partition_name, partitionMapList);
			}
			mstable.setPartition(partition);
			return list;
		}
		return null;
	}
		
		 /**
		    * 大表分块获取分块后的分页sql(oracle本地脱敏,临时表使用的方法)
		    * @param tabCount  表数据量
		    * @param chunkCount 每块的数据量
		    * @param tableOwner 表用户
		    * @param tableName  表名
		    * @param cols     列名s
		    * @param PartitionSize 分页数
		    * @param con   源库数据库连接
		    * @param oTableName 原表名
		    * @return
		    * @throws SQLException
		    */
		   public static List<String> getBigTabSplitSQL(String IsSysCount,String tableOwner,String tableName,String cols,long PartitionSize,Connection sourceConn,String oTableName,long tabCount) throws SQLException{

			//	long total = DBUtils.queryCount(strQuery, sourceConn);

			  // String strQuery = "select NUM_ROWS from all_all_tables  where owner='"+tableOwner+"' and table_name='"+tableName+"'";
			   
			   List<String> list = new ArrayList<String>();//List(分块后的分页sql)
			   
			   long block_count = new Long(ParamUtil.getParamValue("ORACLE_BLOCK_COUNT"));
			   
			   
			   //分块数  300w一块,
			   long bigTabCount = tabCount/block_count+1;
			   //每块的数量量:
			   long newTabCount = tabCount/bigTabCount*3;//每块的数据量为 平均量的3倍.
			   
			   long OraclesplitCount = 0L;//分页数
			   
			   OraclesplitCount = newTabCount/PartitionSize;
				   
			   
			   String bigTabSql = getsplitBigTabSql(bigTabCount, tableOwner, tableName);
			   logger.debug(">>bigTabSql>>:"+bigTabSql);
			 
			   List bigTabList = DBUtils.queryListMap(bigTabSql, sourceConn);
			   
			   if(null!=bigTabList && bigTabList.size()>=1){
				   String whereValue = "";//每块的条件
				   //String splistSql = "";//分区分页sql
				   StringBuffer  splistSql = new StringBuffer();//分区分页sql
				   long StartSel=0;//分页开始
					long EndSel=0;//分页结束
				   for(int i=0;i<bigTabList.size();i++){
						whereValue = (String)((Map)bigTabList.get(i)).get("RESULTVALUE1");
						if(OraclesplitCount==0){
							 list.add("select "+cols+" from \"" +tableOwner+"\".\""+tableName+"\" where "+whereValue);
						}else{
							   for(int y=0;y<=OraclesplitCount;y++) {
								   EndSel = y*PartitionSize + PartitionSize;
								   StartSel =y*PartitionSize;
								   splistSql.append("select ").append(cols).append(" from (select rownum as rn,\"").append(tableOwner).append("\".\"").append(tableName).append("\".* from \"");
								   splistSql.append(tableOwner).append("\".\"").append(tableName).append("\" where ").append(whereValue).append(" and rownum <=").append(EndSel);
								   splistSql.append(") where rn>").append(StartSel).append(" and rn<=").append(EndSel);
								   /*splistSql =  "select "+cols+" from (select rownum as rn,"+tableName +".* from "+
								   tableOwner + "." + tableName +"  where " +whereValue+" and rownum <="+EndSel+") b " +
							   		"where rn>"+StartSel+" and rn<="+EndSel;*/
								   list.add(splistSql.toString());
								   splistSql.setLength(0);
								   }
						}
				   }
				 return list;  
			   }
			   
			   return null;
		   }
		
	/**
	 * 大表分块获取分块后的分页sql
	 * 
	 * @param tabCount
	 *            表数据量
	 * @param chunkCount
	 *            每块的数据量
	 * @param tableOwner
	 *            表用户
	 * @param tableName
	 *            表名
	 * @param cols
	 *            列名s
	 * @param PartitionSize
	 *            分页数
	 * @param con
	 *            源库数据库连接
	 * @return
	 * @throws SQLException
	 */
	public static List<String> getBigTabSplitSQL(String IsSysCount,
			String tableOwner, String tableName, String cols,
			long PartitionSize, Connection sourceConn, long tabCount)
			throws SQLException {

		String strQuery = "";

		List<String> list = new ArrayList<String>();// List(分块后的分页sql)

		long block_count = new Long(
				ParamUtil.getParamValue("ORACLE_BLOCK_COUNT"));

		// 分块数 300w一块,
		long bigTabCount = tabCount / block_count + 1;
		// 每块的数量量:
		long newTabCount = tabCount / bigTabCount * 3;// 每块的数据量为 平均量的3倍.

		long OraclesplitCount = 0L;// 分页数

		OraclesplitCount = newTabCount / PartitionSize;

		String bigTabSql = getsplitBigTabSql(bigTabCount, tableOwner, tableName);
		logger.debug(">>bigTabSql>>:" + bigTabSql);

		List bigTabList = DBUtils.queryListMap(bigTabSql, sourceConn);

		if (null != bigTabList && bigTabList.size() >= 1) {
			String whereValue = "";// 每块的条件
			// String splistSql = "";//分区分页sql
			StringBuffer splistSql = new StringBuffer();// 分区分页sql
			long StartSel = 0;// 分页开始
			long EndSel = 0;// 分页结束
			for (int i = 0; i < bigTabList.size(); i++) {
				whereValue = (String) ((Map) bigTabList.get(i))
						.get("RESULTVALUE1");
				if (OraclesplitCount == 0) {
					list.add("select " + cols + " from \"" + tableOwner
							+ "\".\"" + tableName + "\" where " + whereValue);
				} else {
					for (int y = 0; y <= OraclesplitCount; y++) {
						EndSel = y * PartitionSize + PartitionSize;
						StartSel = y * PartitionSize;
						splistSql.append("select ").append(cols)
								.append(" from (select rownum as rn,\"")
								.append(tableOwner).append("\".\"")
								.append(tableName).append("\".* from \"");
						splistSql.append(tableOwner).append("\".\"")
								.append(tableName).append("\" where ")
								.append(whereValue).append(" and rownum <=")
								.append(EndSel);
						splistSql.append(") where rn>").append(StartSel)
								.append(" and rn<=").append(EndSel);
						/*
						 * splistSql =
						 * "select "+cols+" from (select rownum as rn,"
						 * +tableName +".* from "+ tableOwner + "." + tableName
						 * +"  where "
						 * +whereValue+" and rownum <="+EndSel+") b " +
						 * "where rn>"+StartSel+" and rn<="+EndSel;
						 */
						list.add(splistSql.toString());
						splistSql.setLength(0);
					}
				}
			}
			return list;
		}

		return null;
	}
	
	
	/**
	 * 大表分块获取分块后的分页sql
	 * 
	 * @param tabCount
	 *            表数据量
	 * @param chunkCount
	 *            每块的数据量
	 * @param tableOwner
	 *            表用户
	 * @param tableName
	 *            表名
	 * @param cols
	 *            列名s
	 * @param PartitionSize
	 *            分页数
	 * @param con
	 *            源库数据库连接
	 * @return
	 * @throws SQLException
	 */
	public static List<String> getBigTabSplitSQLAndPer(String IsSysCount,
			String tableOwner, String tableName, String cols,
			long PartitionSize, Connection sourceConn, long tabCount)
			throws SQLException {

		String strQuery = "";

		List<String> list = new ArrayList<String>();// List(分块后的分页sql)

		long block_count = new Long(
				ParamUtil.getParamValue("ORACLE_BLOCK_COUNT"));

		// 分块数 300w一块,
		long bigTabCount = tabCount / block_count + 1;
		// 每块的数量量:
		long newTabCount = tabCount / bigTabCount * 3;// 每块的数据量为 平均量的3倍.

		long OraclesplitCount = 0L;// 分页数

		OraclesplitCount = newTabCount / PartitionSize;

		String bigTabSql = getsplitBigTabSql(bigTabCount, tableOwner, tableName);
		logger.debug(">>bigTabSql>>:" + bigTabSql);

		List bigTabList = DBUtils.queryListMap(bigTabSql, sourceConn);

		if (null != bigTabList && bigTabList.size() >= 1) {
			String whereValue = "";// 每块的条件
			// String splistSql = "";//分区分页sql
			StringBuffer splistSql = new StringBuffer();// 分区分页sql
			long StartSel = 0;// 分页开始
			long EndSel = 0;// 分页结束
			for (int i = 0; i < bigTabList.size(); i++) {
				whereValue = (String) ((Map) bigTabList.get(i))
						.get("RESULTVALUE1");
				if (OraclesplitCount == 0) {
					list.add("select " + cols + ",rowid huarui_id from \"" + tableOwner
							+ "\".\"" + tableName + "\" where " + whereValue);
				} else {
					for (int y = 0; y <= OraclesplitCount; y++) {
						EndSel = y * PartitionSize + PartitionSize;
						StartSel = y * PartitionSize;
						splistSql.append("select ").append(cols).append(",huarui_id")
								.append(" from (select rownum as rn,\"")
								.append(tableOwner).append("\".\"")
								.append(tableName).append("\".*,rowid huarui_id from \"");
						splistSql.append(tableOwner).append("\".\"")
								.append(tableName).append("\" where ")
								.append(whereValue).append(" and rownum <=")
								.append(EndSel);
						splistSql.append(") where rn>").append(StartSel)
								.append(" and rn<=").append(EndSel);
						/*
						 * splistSql =
						 * "select "+cols+" from (select rownum as rn,"
						 * +tableName +".* from "+ tableOwner + "." + tableName
						 * +"  where "
						 * +whereValue+" and rownum <="+EndSel+") b " +
						 * "where rn>"+StartSel+" and rn<="+EndSel;
						 */
						list.add(splistSql.toString());
						splistSql.setLength(0);
					}
				}
			}
			return list;
		}

		return null;
	}
	/**
	 * 大表分块获取分块后的分页sql
	 * 
	 * @param tabCount 表数据量
	 * @param chunkCount 每块的数据量
	 * @param tableOwner 表用户
	 * @param tableName 表名
	 * @param cols 列名s
	 * @param PartitionSize 分页数
	 * @param con 源库数据库连接
	 * @return
	 * @throws SQLException
	 */
	public static List<String> getBigTabSplitSQLByCondition(String IsSysCount,
			String tableOwner, String tableName, String cols,
			long PartitionSize, Connection sourceConn, long tabCount,String condition)
			throws SQLException {
		String strQuery = "";
		List<String> list = new ArrayList<String>();// List(分块后的分页sql)
		long block_count = new Long(ParamUtil.getParamValue("ORACLE_BLOCK_COUNT"));
		// 分块数 300w一块,
		long bigTabCount = tabCount / block_count + 1;
		// 每块的数量量:
		long newTabCount = tabCount / bigTabCount * 3;// 每块的数据量为 平均量的3倍.
		long OraclesplitCount = 0L;// 分页数
		OraclesplitCount = newTabCount / PartitionSize;
		String bigTabSql = getsplitBigTabSql(bigTabCount, tableOwner, tableName);
		logger.debug(">>bigTabSql>>:" + bigTabSql);

		List bigTabList = DBUtils.queryListMap(bigTabSql, sourceConn);

		if (null != bigTabList && bigTabList.size() >= 1) {
			String whereValue = "";// 每块的条件
			// String splistSql = "";//分区分页sql
			StringBuffer splistSql = new StringBuffer();// 分区分页sql
			long StartSel = 0;// 分页开始
			long EndSel = 0;// 分页结束
			for (int i = 0; i < bigTabList.size(); i++) {
				whereValue = (String) ((Map) bigTabList.get(i))
						.get("RESULTVALUE1");
				if (OraclesplitCount == 0) {
					list.add("select " + cols + " from \"" + tableOwner + "\".\"" + tableName + "\" "+condition+" and " + whereValue);
				} else {
					for (int y = 0; y <= OraclesplitCount; y++) {
						EndSel = y * PartitionSize + PartitionSize;
						StartSel = y * PartitionSize;
						splistSql.append("select ").append(cols).append(" from (select rownum as \"HuaRui_Rn\",\"")
								.append(tableOwner).append("\".\"").append(tableName).append("\".* from \"");
						splistSql.append(tableOwner).append("\".\"").append(tableName).append("\" "+condition+" and ")
								.append(whereValue).append(" and rownum <=").append(EndSel);
						splistSql.append(") where \"HuaRui_Rn\">").append(StartSel).append(" and \"HuaRui_Rn\"<=").append(EndSel);
						list.add(splistSql.toString());
						splistSql.setLength(0);
					}
				}
			}
			return list;
		}
		return null;
	}
	   
	
	
	/**
	 * 大表分块获取分块后的分页sql
	 * 
	 * @param tabCount 表数据量
	 * @param chunkCount 每块的数据量
	 * @param tableOwner 表用户
	 * @param tableName 表名
	 * @param cols 列名s
	 * @param PartitionSize 分页数
	 * @param con 源库数据库连接
	 * @return
	 * @throws SQLException
	 */
	public static List<String> getBigTabSplitSQLByConditionAndPer(String IsSysCount,
			String tableOwner, String tableName, String cols,
			long PartitionSize, Connection sourceConn, long tabCount,String condition)
			throws SQLException {
		String strQuery = "";
		List<String> list = new ArrayList<String>();// List(分块后的分页sql)
		long block_count = new Long(ParamUtil.getParamValue("ORACLE_BLOCK_COUNT"));
		// 分块数 300w一块,
		long bigTabCount = tabCount / block_count + 1;
		// 每块的数量量:
		long newTabCount = tabCount / bigTabCount * 3;// 每块的数据量为 平均量的3倍.
		long OraclesplitCount = 0L;// 分页数
		OraclesplitCount = newTabCount / PartitionSize;
		String bigTabSql = getsplitBigTabSql(bigTabCount, tableOwner, tableName);
		logger.debug(">>bigTabSql>>:" + bigTabSql);

		List bigTabList = DBUtils.queryListMap(bigTabSql, sourceConn);

		if (null != bigTabList && bigTabList.size() >= 1) {
			String whereValue = "";// 每块的条件
			// String splistSql = "";//分区分页sql
			StringBuffer splistSql = new StringBuffer();// 分区分页sql
			long StartSel = 0;// 分页开始
			long EndSel = 0;// 分页结束
			for (int i = 0; i < bigTabList.size(); i++) {
				whereValue = (String) ((Map) bigTabList.get(i))
						.get("RESULTVALUE1");
				if (OraclesplitCount == 0) {
					list.add("select " + cols + ",rowid huarui_id from \"" + tableOwner + "\".\"" + tableName + "\" "+condition+" and " + whereValue);
				} else {
					for (int y = 0; y <= OraclesplitCount; y++) {
						EndSel = y * PartitionSize + PartitionSize;
						StartSel = y * PartitionSize;
						splistSql.append("select ").append(cols).append(",huarui_id").append(" from (select rownum as \"HuaRui_Rn\",\"")
								.append(tableOwner).append("\".\"").append(tableName).append("\".*,rowid huarui_id from \"");
						splistSql.append(tableOwner).append("\".\"").append(tableName).append("\" "+condition+" and ")
								.append(whereValue).append(" and rownum <=").append(EndSel);
						splistSql.append(") where \"HuaRui_Rn\">").append(StartSel).append(" and \"HuaRui_Rn\"<=").append(EndSel);
						list.add(splistSql.toString());
						splistSql.setLength(0);
					}
				}
			}
			return list;
		}
		return null;
	}
	
	/**
	* 获取大表分块sql
	* @param bigTabCount 分块数
	* @param tableOwner 表用户
	* @param tableName 表名
	* @return SQL
	*/
	private static String getsplitBigTabSql(long bigTabCount,String tableOwner,String tableName){
		StringBuffer splitBigTabSql = new StringBuffer();
		splitBigTabSql.append("select ' rowid between ''' ||sys.dbms_rowid.rowid_create(1, d.oid, c.fid1, c.bid1, 0) ||");
		splitBigTabSql.append("''' and ''' ||sys.dbms_rowid.rowid_create(1, d.oid, c.fid2, c.bid2, 9999) || '''' resultValue1,");
		splitBigTabSql.append("'name1' resultValue2 ");
		splitBigTabSql.append(" from (select distinct b.rn,");
		splitBigTabSql.append(" first_value(a.fid) over(partition by b.rn order by a.fid, a.bid rows");
		splitBigTabSql.append(" between unbounded preceding and unbounded following) fid1,");
		splitBigTabSql.append(" last_value(a.fid) over(partition by b.rn order by a.fid, a.bid rows");
		splitBigTabSql.append(" between unbounded preceding and unbounded following) fid2,");
		splitBigTabSql.append(" first_value(decode(sign(range2 - range1),");
		splitBigTabSql.append("1,");
		splitBigTabSql.append("a.bid +");
		splitBigTabSql.append("((b.rn - a.range1) * a.chunks1),");
		splitBigTabSql.append("a.bid)) over(partition by b.rn order by a.fid,");
		splitBigTabSql.append("a.bid rows between unbounded preceding and unbounded following) bid1,");
		splitBigTabSql.append("last_value(decode(sign(range2 - range1),");
		splitBigTabSql.append("1,");
		splitBigTabSql.append("a.bid +");
		splitBigTabSql.append("((b.rn - a.range1 + 1) * a.chunks1) - 1,");
		splitBigTabSql.append("(a.bid + a.blocks - 1))) over(partition by b.rn order by a.fid,");
		splitBigTabSql.append("a.bid rows between unbounded preceding and unbounded following) bid2");
		splitBigTabSql.append(" from (select fid,bid,blocks,chunks1,");
		splitBigTabSql.append("trunc((sum2 - blocks + 1 - 0.1) / chunks1) range1,");
		splitBigTabSql.append("trunc((sum2 - 0.1) / chunks1) range2");
		splitBigTabSql.append(" from (select");
		splitBigTabSql.append(" relative_fno fid,");
		splitBigTabSql.append("block_id bid,");
		splitBigTabSql.append("blocks,");
		splitBigTabSql.append(" sum(blocks) over() sum1,");
		splitBigTabSql.append(" trunc((sum(blocks) over()) / "+bigTabCount+") chunks1,");//--分块数
		splitBigTabSql.append(" sum(blocks) over(order by relative_fno, block_id) sum2");
		splitBigTabSql.append(" from dba_extents");
		splitBigTabSql.append(" where segment_name = '"+tableName+"'");//--表名
		splitBigTabSql.append(" and owner = '"+tableOwner+"')");//--表用户
		splitBigTabSql.append(" where sum1 > "+bigTabCount+") a,");// --分块数
		splitBigTabSql.append(" (select rownum - 1 rn");
		splitBigTabSql.append(" from dual");
		splitBigTabSql.append(" connect by level <= "+(bigTabCount+1)+") b");//--分块数[可能最后一块会有数据，大部分情况下没有数据]
		splitBigTabSql.append(" where b.rn between a.range1 and a.range2) c,");
		splitBigTabSql.append(" (select max(data_object_id) oid");
		splitBigTabSql.append(" from dba_objects");
		splitBigTabSql.append(" where object_name = '"+tableName+"'");//--表名
		splitBigTabSql.append(" and owner = '"+tableOwner+"'");//--表用户
		splitBigTabSql.append(" and data_object_id is not null) d");
		return splitBigTabSql.toString();
	}
	
		   public static long getSourceCount(String IsSysCount,String tableOwner,String tableName,Connection sourceConn) throws SQLException{
			   String strQuery = "";
			   long startTime = System.currentTimeMillis();
				if("Y".equals(IsSysCount)){
					strQuery = "select NUM_ROWS from all_all_tables  where owner='"+tableOwner+"' and table_name='"+tableName+"'";
		            
				}else{
					strQuery = "select max(rownum) from \""+tableOwner+"\".\""+tableName+"\"";
				}
				long total = DBUtils.queryCount(strQuery, sourceConn);
				if("Y".equals(IsSysCount) && total==0){
					strQuery = "select max(rownum) from \""+tableOwner+"\".\""+tableName+"\"";
					total = DBUtils.queryCount(strQuery, sourceConn);
				}
				
			  	long endTime = System.currentTimeMillis();
				logger.info("获取表"+tableOwner+"."+tableName+"count用时："+(endTime-startTime)/1000+"秒！");
				return total;
		   }
	
	/**
	 * 根据条件获取表数据量
	 * @param IsSysCount
	 * @param tableOwner
	 * @param tableName
	 * @param sourceConn
	 * @return 数据量
	 * @throws SQLException
	 */
	public static long getSourceCountByCondition(String tableOwner,String tableName, Connection sourceConn,String condition) throws SQLException {
		String strQuery = "";
		strQuery = "select count(1) from \"" + tableOwner + "\".\""	+ tableName + "\"" + condition;
		long total = DBUtils.queryCount(strQuery, sourceConn);
		return total;
	}
	
	/**
	 * 根据IN条件获取表数据量
	 * @param IsSysCount
	 * @param tableOwner
	 * @param tableName
	 * @param sourceConn
	 * @return 数据量
	 * @throws SQLException
	 */
	public static long getSourceCountByInCondition(String tableOwner,String tableName, Connection sourceConn,List<String> sqlList) throws SQLException {

		StringBuffer inSql = new StringBuffer();
		
		/*select sum(a) from (
				select count(1) a from yuw_test202 where int1 in (1,2) union  all
				select count(1) a from yuw_test202 where int1 in (3) 
				)*/

		if(null!=sqlList && sqlList.size()>=1){
			inSql.append("select sum(a) from (");
			for(String sql :sqlList){
				
				inSql.append("select count(1) a from "+"\"" + tableOwner + "\".\""	+ tableName + "\""+" where ").append(sql).append(" union all ");
			}
			
			 inSql.setLength(inSql.length()-11);
			inSql.append(")");
			logger.info("inSql>>==:"+inSql);
		}else{
			logger.info(tableOwner + "\".\""	+ tableName+" 获取IN数据为空!按空数据处理!");
			inSql.append("select count(1) from \"" + tableOwner + "\".\""	+ tableName + "\"").append(" where 1=2");
		}
		
		long total = DBUtils.queryCount(inSql.toString(), sourceConn);
		return total;
	}
	
	public static List<String> getPagingTableSQLByInCondition(String tableOwner, String tableName, String columns,
			List<String> sqlList) throws SQLException {
		
		List<String> list = new ArrayList<String>();
		
		StringBuffer inSql = new StringBuffer();
		
		if(null!=sqlList && sqlList.size()>=1){
			for(String sql :sqlList){
				inSql.append("select "+columns+" from ").append("\"" + tableOwner + "\".\""	+ tableName + "\"");
				inSql.append(" where ").append(sql);
				
				logger.info("inSql>>==:"+inSql);
				list.add(inSql.toString());
				inSql.setLength(0);
				
			}
			
			
		}else{
			logger.info(tableOwner + "\".\""	+ tableName+" 获取IN数据为空!按空数据处理!");
			list.add("select "+columns+" from "+"\"" + tableOwner + "\".\""	+ tableName + "\" where 1=2");
		}
		
		return list;
		
	}
	
	
	public static List<String> getPagingTableSQLByInConditionAndPer(String tableOwner, String tableName, String columns,
			List<String> sqlList) throws SQLException {
		
		List<String> list = new ArrayList<String>();
		
		StringBuffer inSql = new StringBuffer();
		
		if(null!=sqlList && sqlList.size()>=1){
			for(String sql :sqlList){
				inSql.append("select "+columns+",rowid huarui_id from ").append("\"" + tableOwner + "\".\""	+ tableName + "\"");
				inSql.append(" where ").append(sql);
				
				logger.info("inSql>>==:"+inSql);
				list.add(inSql.toString());
				inSql.setLength(0);
				
			}
			
			
		}else{
			logger.info(tableOwner + "\".\""	+ tableName+" 获取IN数据为空!按空数据处理!");
			list.add("select "+columns+",rowid huarui_id from "+"\"" + tableOwner + "\".\""	+ tableName + "\" where 1=2");
		}
		
		return list;
		
	}
		   
	public static String getStringByIs(InputStream is) {
		String line = "";

		BufferedReader reader1 = new BufferedReader(new InputStreamReader(is));
		StringBuffer sbs = new StringBuffer("");

		try {
			while ((line = reader1.readLine()) != null) {
				sbs.append(line);
			}
		} catch (IOException e) {
			return "";
		}
		return "".equals(sbs.toString()) ? " " : sbs.toString();

	}
		   
   /**
	 * 去除列里面的虚拟列
	 * @param sourceDataBaseType 
	 * @param sourceConn
	 * @param table 
	 * @param string
	 * @return
	 * @throws SQLException 
	 */
	public static String removeVirtualColumns(String sourceDataBaseType, Connection sourceConn, String columns, TableTask table) throws SQLException{
		Helper helper = new Helper();
		String get_auto_columns = helper.getSqlByActivityKey(sourceDataBaseType.toUpperCase(),"GET_VIRTUAL_COLUMNS");
		get_auto_columns = get_auto_columns.replace("$OWNER", table.getTableOwner()).replace("$TABLENAME",table.getTableName());
		
		Statement st = sourceConn.createStatement();
		ResultSet rs = st.executeQuery(get_auto_columns);
		while(rs.next()){
			if(null != rs.getString("COLUMN_NAME") && !"".equalsIgnoreCase(rs.getString("COLUMN_NAME"))){
				logger.info(table.getTableOwner()+"."+table.getTableName()+"移除虚拟列!");
				columns = columns.replace(",\""+rs.getString("COLUMN_NAME")+"\"", "").replace("\""+rs.getString("COLUMN_NAME")+"\",", "");
			}
		}
		if(null != st){
			st.close();
			st = null;
		}
		if(null != rs){
			rs.close();
			rs = null;
		}
		return columns;
	}
			
	/**
	 * 去除列里面的虚拟列
	 * @param sourceDataBaseType 
	 * @param sourceConn
	 * @param table 
	 * @param string
	 * @return
	 * @throws SQLException 
	 */
	public static List<TableColumnsTask> removeVirtualColumnsInList(String sourceDataBaseType, Connection sourceConn, List<TableColumnsTask> tableColumnsTasks, TableTask table) throws SQLException{
		Helper helper = new Helper();
		String get_auto_columns = helper.getSqlByActivityKey(sourceDataBaseType.toUpperCase(),"GET_VIRTUAL_COLUMNS");
		get_auto_columns = get_auto_columns.replace("$OWNER", table.getTableOwner()).replace("$TABLENAME",table.getTableName());
		
		Statement st = sourceConn.createStatement();
		ResultSet rs = st.executeQuery(get_auto_columns);
		while(rs.next()){
			if(null != rs.getString("COLUMN_NAME") && !"".equalsIgnoreCase(rs.getString("COLUMN_NAME"))){
				for(Iterator it = tableColumnsTasks.iterator(); it.hasNext();){
					TableColumnsTask tableColumnsTask = (TableColumnsTask) it.next();
					if(rs.getString("COLUMN_NAME").equals(tableColumnsTask.getColumnName())){
						logger.info(table.getTableOwner()+"."+table.getTableName()+"移除虚拟列!");
						it.remove();
					}
				}
			}
		}
		if(null != st){
			st.close();
			st = null;
		}
		if(null != rs){
			rs.close();
			rs = null;
		}
		return tableColumnsTasks;
	}
			
	/**
	 * 去除列里面的自增列(Oracle文件到库使用)
	 * @param sourceDataBaseType 
	 * @param sourceConn
	 * @param table 
	 * @param string
	 * @return
	 * @throws SQLException 
	 */
	public static List<String> removeVirtualColumnsList(String sourceDataBaseType, Connection sourceConn, List<String> columns, TableTask table) throws SQLException{
		Helper helper = new Helper();
		String get_auto_columns = helper.getSqlByActivityKey(sourceDataBaseType.toUpperCase(),"GET_VIRTUAL_COLUMNS");
		get_auto_columns = get_auto_columns.replace("$OWNER", table.getTargetTableOwner()).replace("$TABLENAME",table.getTargetTableName());
		List<String> cols=new ArrayList<String>();
		Statement st = sourceConn.createStatement();
		logger.info(">get_auto_columns=:"+get_auto_columns);
		
		ResultSet rs = st.executeQuery(get_auto_columns);
		Map<String,String> tempMap =new HashMap<String, String>();
		while (rs.next()) {
			if (null != rs.getString("COLUMN_NAME")) {
				tempMap.put(rs.getString("COLUMN_NAME"), rs.getString("COLUMN_NAME"));
			}
		}
		for (String column : columns) {// 为了保证列的顺序,必须遍历传过来的columns
			if(null == tempMap.get(column)){
				cols.add(column);
			}
		}
		if(null != st){
			st.close();
			st = null;
		}
		if(null != rs){
			rs.close();
			rs = null;
		}
		return cols;
	}
	
	
	
	/**
	 * 去除列里面的自增列(Oracle文件到库使用)
	 * @param sourceDataBaseType 
	 * @param sourceConn
	 * @param table 
	 * @param string
	 * @return
	 * @throws SQLException 
	 */
	public static List<String> removeLocalVirtualColumnsList(String sourceDataBaseType, Connection sourceConn, List<String> columns, TableTask table) throws SQLException{
		Helper helper = new Helper();
		String get_auto_columns = helper.getSqlByActivityKey(sourceDataBaseType.toUpperCase(),"GET_VIRTUAL_COLUMNS");
		get_auto_columns = get_auto_columns.replace("$OWNER", table.getTableOwner()).replace("$TABLENAME",table.getTableName());
		List<String> cols=new ArrayList<String>();
		Statement st = sourceConn.createStatement();
		logger.info(">get_auto_columns=:"+get_auto_columns);
		
		ResultSet rs = st.executeQuery(get_auto_columns);
		Map<String,String> tempMap =new HashMap<String, String>();
		while (rs.next()) {
			if (null != rs.getString("COLUMN_NAME")) {
				tempMap.put(rs.getString("COLUMN_NAME"), rs.getString("COLUMN_NAME"));
			}
		}
		for (String column : columns) {// 为了保证列的顺序,必须遍历传过来的columns
			if(null == tempMap.get(column)){
				cols.add(column);
			}
		}
		if(null != st){
			st.close();
			st = null;
		}
		if(null != rs){
			rs.close();
			rs = null;
		}
		return cols;
	}
	
	
	/**
	 * 大表分块获取分块后的分页sql
	 * 
	 * @param tabCount
	 *            表数据量
	 * @param chunkCount
	 *            每块的数据量
	 * @param tableOwner
	 *            表用户
	 * @param tableName
	 *            表名
	 * @param cols
	 *            列名s
	 * @param PartitionSize
	 *            分页数
	 * @param con
	 *            源库数据库连接
	 * @return
	 * @throws SQLException
	 */
	public static List<String> getLocalUpdateBigTabSplitSQL(String IsSysCount,
			String tableOwner, String tableName, String cols,
			long PartitionSize, Connection sourceConn, long tabCount)
			throws SQLException {

		String strQuery = "";

		List<String> list = new ArrayList<String>();// List(分块后的分页sql)

		long block_count = new Long(
				ParamUtil.getParamValue("ORACLE_DEFAULT_PAGING_NUM"));

		// 分块数 300w一块,
		long bigTabCount = tabCount / block_count + 1;
		// 每块的数量量:
		long newTabCount = tabCount / bigTabCount * 3;// 每块的数据量为 平均量的3倍.

		long OraclesplitCount = 0L;// 分页数

		OraclesplitCount = newTabCount / PartitionSize;

		String bigTabSql = getsplitBigTabSql(bigTabCount, tableOwner, tableName);
		logger.debug(">>bigTabSql>>:" + bigTabSql);

		List bigTabList = DBUtils.queryListMap(bigTabSql, sourceConn);

		if (null != bigTabList && bigTabList.size() >= 1) {
			String whereValue = "";// 每块的条件
			// String splistSql = "";//分区分页sql
			StringBuffer splistSql = new StringBuffer();// 分区分页sql
			long StartSel = 0;// 分页开始
			long EndSel = 0;// 分页结束
			for (int i = 0; i < bigTabList.size(); i++) {
				whereValue = (String) ((Map) bigTabList.get(i))
						.get("RESULTVALUE1");
					list.add("select " + cols + " from \"" + tableOwner
							+ "\".\"" + tableName + "\" where " + whereValue);
			}
			return list;
		}

		return null;
	}
	
	
	/**
	 * 百分比特殊处理的分页sql
	 * 
	 * 根据条件获取分页执行sql
	 * 
	 * @param tableOwner
	 * @param tableName
	 * @param columns
	 * @param splitNumber
	 * @param sourceConn
	 * @return
	 * @throws SQLException
	 */
	public static List<String> getPagingTableSQLByConditionAndPer(String tableOwner, String tableName, String columns,
			long splitNumber, Connection sourceConn, long total,String condition) throws SQLException {
		String strQuery = "";
		//if (total <= 0) {
		//	strQuery = "select count(1) from \"" + tableOwner + "\".\""	+ tableName + "\"" + condition;
		//	total = DBUtils.queryCount(strQuery, sourceConn);

			if (total <= 0) {
				logger.info(tableOwner + "\".\"" + tableName + ">>数量量为空!");
				return null;
			}
	//	}
		// 表需线程数
		long tableThreadNum = 0l;
		if ((total % splitNumber) == 0) {// 整除
			tableThreadNum = total / splitNumber;
		} else {// 有余+1
			tableThreadNum = (total / splitNumber) + 1;
		}
		List<String> list = new ArrayList<String>();
		for (int i = 1; i <= tableThreadNum; i++) {
			String thread_sql = "SELECT " + columns	+ ",huarui_id FROM (SELECT t.*, ROWNUM \"HuaRui_Rn\" FROM (SELECT a.*,a.rowid huarui_id FROM \""
					+ tableOwner + "\".\"" + tableName + "\" a "+condition+") t WHERE ROWNUM <= " + (i * splitNumber)
					+ ") WHERE \"HuaRui_Rn\" > " + ((i - 1) * splitNumber);
			list.add(thread_sql);
		}

		return list;
	}
	
	
	/**
	 * 百分比特殊分页
	 * 获取分页执行sql
	 * 
	 * @param tableOwner
	 * @param tableName
	 * @param columns
	 * @param splitNumber
	 * @param sourceConn
	 * @return
	 * @throws SQLException
	 */
	public static List<String> getPagingTableSQLPer(String IsSysCount,
			String tableOwner, String tableName, String columns,
			long splitNumber, Connection sourceConn, long total)
			throws SQLException {

		String strQuery = "";

		if (total <= 0) {
			

			if (total <= 0) {
				logger.info(tableOwner + "\".\"" + tableName + ">>数量量为空!");
				return null;
			}
		}else if(splitNumber >= total){//分页数量>=表的总量
			
			List<String> list = new ArrayList<String>();
			list.add("SELECT " + columns+ ",rowid huarui_id FROM \""+ tableOwner + "\".\"" + tableName+ "\"");
			return list;
		}
		// 表需线程数
		long tableThreadNum = 0l;
		if ((total % splitNumber) == 0) {// 整除
			tableThreadNum = total / splitNumber;
		} else {// 有余+1
			tableThreadNum = (total / splitNumber) + 1;
		}
		List<String> list = new ArrayList<String>();
		for (int i = 1; i <= tableThreadNum; i++) {

			String thread_sql = "SELECT " + columns
					+ ",huarui_id FROM (SELECT t.*, ROWNUM \"HuaRui_Rn\" FROM (SELECT a.*,a.rowid huarui_id FROM \""
					+ tableOwner + "\".\"" + tableName
					+ "\" a) t WHERE ROWNUM <= " + (i * splitNumber)
					+ ") WHERE \"HuaRui_Rn\" > " + ((i - 1) * splitNumber);
			list.add(thread_sql);
		}

		return list;
	}

	/**
	 * 百分比处理获取列和值
	 * @param sourceConn
	 * @param per_cols
	 * @param thread_sql
	 * @return
	 * @throws SQLException 
	 */
	public static Map<String,Map<String,BigDecimal>> getPerDates(
			Connection sourceConn, List<String> per_cols, String thread_sql) throws SQLException {
		Statement statement = null;
		ResultSet rstSrc = null;
		ResultSetMetaData rsmd = null;
		Map<String,Map<String, BigDecimal>> map = new HashMap<String,Map<String, BigDecimal>>();
		try {
			statement = sourceConn.createStatement();
			rstSrc = statement.executeQuery(thread_sql);
			rsmd = rstSrc.getMetaData();
			int noOfColumns = rsmd.getColumnCount();
			String colName="";
			for (String col : per_cols) {
				Map<String, BigDecimal> date = new HashMap<String, BigDecimal>();
				map.put(col, date);
			}
			while ((rstSrc != null) && (rstSrc.next())) {
				for(int i=1;i<=noOfColumns;i++){
					colName = rsmd.getColumnName(i);
					if(per_cols.contains(colName)){
						map.get(colName).put(rstSrc.getString("huarui_id"), (null == rstSrc.getBigDecimal(colName)?new BigDecimal("0"):rstSrc.getBigDecimal(colName)));
					}else{
						continue;
					}
				}
			}
		} catch (SQLException e) {
			logger.error("异常信息：" + e.getMessage() + "执行sql=：" + thread_sql);
			throw new SQLException(e);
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
		return map;
	}
	
	/**
	 * 根据Map的值进行排序
	 * @param map
	 * @return
	 */
	public static <K, V extends Comparable<? super V>> Map<K, V> sortByValue(Map<K, V> map) {
        List<Map.Entry<K, V>> list = new LinkedList<Map.Entry<K, V>>(map.entrySet());
        Collections.sort(list, new Comparator<Map.Entry<K, V>>() {
            public int compare(Map.Entry<K, V> o1, Map.Entry<K, V> o2) {
                return (o1.getValue()).compareTo(o2.getValue());
            }
        });
        Map<K, V> result = new LinkedHashMap<K, V>();
        for (Map.Entry<K, V> entry : list) {
            result.put(entry.getKey(), entry.getValue());
        }
        return result;
    }
	
	
	/**
	 * 百分比处理获取列和值
	 * @param sourceConn
	 * @param per_cols
	 * @param thread_sql
	 * @return
	 * @throws SQLException 
	 */
	public static List<Map<String, Object>> getShuffleDates(
			Connection sourceConn, List<String> shuffle_cols, String thread_sql) throws Exception {
		Statement statement = null;
		ResultSet rstSrc = null;
		ResultSetMetaData rsmd = null;
		List<Map<String, Object>> list = new ArrayList<Map<String, Object>>();
		try {
			statement = sourceConn.createStatement();
			rstSrc = statement.executeQuery(thread_sql);
			rsmd = rstSrc.getMetaData();
			int noOfColumns = rsmd.getColumnCount();
			String colName="";
			while ((rstSrc != null) && (rstSrc.next())) {
				Map<String, Object> map = new HashMap<String, Object>();
				for(int i=1;i<=noOfColumns;i++){
					colName = rsmd.getColumnName(i);
					if(shuffle_cols.contains(colName)){
						map.put(colName,rstSrc.getObject(colName));
					}else{
						continue;
					}
				}
				list.add(map);
			}
		} catch (SQLException e) {
			logger.error("异常信息：" + e.getMessage() + "执行sql=：" + thread_sql);
			throw new SQLException(e);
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
		return list;
	}
	
	
	
	public static List<String> getD2DTableShell(TableTask table,SourceTargetDef source,SourceTargetDef target,String columns){
		// /usr/lib/oracle/11.1/client64/bin/sqluldr2 user=test/test@172.16.1.120/test  query=" SELECT  * FROM  TEST.archiveinfo"  FILE=/home/jiaxing/files/bigcsv/archiveinfo.csv    array=20000
		StringBuffer shellSb=new StringBuffer();
		 String ip = source.getIpAddress();
		 int port = source.getPortNumber();
		 String dataBaseName = source.getDatabaseName();
		 String user = source.getDatabaseUser();
		String pass = source.getDatabasePassword();
		String exportToolPath = ParamUtil.getParamValue("ORACLE_EXPORTTOOL_PATH");
		
		String ORACLE_EXPDBFILE_PATH = ParamUtil.getParamValue("ORACLE_EXPDBFILE_PATH");
		
		String ORACLECLIENTEXPORTCOUNT = ParamUtil.getParamValue("ORACLECLIENTEXPORTCOUNT");
		
		ORACLECLIENTEXPORTCOUNT = (null!=ORACLECLIENTEXPORTCOUNT && !"".equals(ORACLECLIENTEXPORTCOUNT.trim()))?ORACLECLIENTEXPORTCOUNT:"2000000";
		
		logger.info("创建目录："+ORACLE_EXPDBFILE_PATH+File.separator+table.getTargetTableOwner() +File.separator+table.getTableName()+File.separator);
		
		FileUtils.createNewFile(ORACLE_EXPDBFILE_PATH+File.separator+table.getTargetTableOwner() +File.separator+table.getTableName()+File.separator);
		
		 try {
			 StringEncrypter stringEncrypter = new StringEncrypter("DESede");
			pass = stringEncrypter.decrypt(pass);
		} catch (EncryptionException e) {
			e.printStackTrace();
		}
		//shellSb.append("/usr/lib/oracle/11.1/client64/bin/sqluldr2 user=test/test@172.16.1.120/test ")
		 shellSb.append(exportToolPath)
		 .append(" user=")
		 .append(user)
		 .append("/")
		 .append(pass)
		 .append("@")
		 .append(ip)
		 .append(":")
		 .append(port)
		 .append("/")
		 .append(dataBaseName)
		 // 自段是否加双引号
		 //.append(" query=\" SELECT  /*+ parallel(t,2) */ " + columns.replace("\"", "")+ " FROM "+ table.getTableOwner() + "." + table.getTableName()+ "  t ;\" escape='\' escf=0x0a esct=n FILE=")
		 .append(" query=\" SELECT  /*+ parallel(t,2) */ " + columns.replace("\"", "")+ " FROM "+ table.getTableOwner() + "." + table.getTableName()+ "  t ;\"  escape='0x5C' escf=0x0A esct=0x20  FILE=")
		.append(ORACLE_EXPDBFILE_PATH).append("/")
		 
		 .append(table.getTargetTableOwner() +File.separator+table.getTableName()+File.separator+table.getTableName());
		//切割 -_-0
		//.append("_%B  batch=yes safe=yes array=20000 rows=3000000");
		//未切割
		if ("MASKING".equals(table.getBussineType())) {
			shellSb.append("-_-%B");
			shellSb.append(target.getFileSuffix()==null?"":target.getFileSuffix());
			//shellSb.append(".mask  head=no  safe=yes batch=yes  rows=2000000 array=20000 ")
			//shellSb.append(".mask  head=no  safe=yes batch=yes  rows=2000000 array=20000 ")
			shellSb.append(".mask  head=no  safe=yes batch=yes  rows="+ORACLECLIENTEXPORTCOUNT+" array=20000 ")
			.append(" field=0x01  charset=");
		}else {
			//迁移
			/*shellSb.append(target.getFileSuffix()==null?"":target.getFileSuffix()).append("  safe=yes array=20000 field=0x")
			.append(Hex.encodeHexString(target.getFileSeparator().getBytes()))
			.append(" head=").append("Y".equals(target.getFileCharset())?"yes ":"no ")
			.append(" charset=");	*/
			
			shellSb.append("-_-%B");
			shellSb.append(target.getFileSuffix()==null?"":target.getFileSuffix());
			//shellSb.append(".mask  head=no  safe=yes batch=yes  rows=2000000 array=20000 ")
			//shellSb.append(".mask  head=no  safe=yes batch=yes  rows=2000000 array=20000 ")
			shellSb.append(".csv  head=no  safe=yes batch=yes  rows="+ORACLECLIENTEXPORTCOUNT+" array=20000 ")
			.append(" field=0x01  charset=");
		}
		//shellSb.append("UTF-8".equals(target.getFileCharset())?"utf8":target.getFileCharset());
		
		if("WE8ISO8859P1".equals(source.getFileCharset())) {
			shellSb.append(source.getFileCharset());
		}else if("UTF-8".equals(source.getFileCharset())) {
			shellSb.append("utf8");
		}else {
			shellSb.append(source.getFileCharset());
		}
		
		logger.info("ORACLE d2d SHELL:"+shellSb);
		List<String> list = new ArrayList<String>();
		list.add(shellSb.toString());
			return list;
	}
	
	
	public static List<String> getLocalTableShell(TableTask table,SourceTargetDef source,String columns){
		// /usr/lib/oracle/11.1/client64/bin/sqluldr2 user=test/test@172.16.1.120/test  query=" SELECT  * FROM  TEST.archiveinfo"  FILE=/home/jiaxing/files/bigcsv/archiveinfo.csv    array=20000
		StringBuffer shellSb=new StringBuffer();
		 String ip = source.getIpAddress();
		 int port = source.getPortNumber();
		 String dataBaseName = source.getDatabaseName();
		 String user = source.getDatabaseUser();
		String pass = source.getDatabasePassword();
		String exportToolPath = ParamUtil.getParamValue("ORACLE_EXPORTTOOL_PATH");
		
		String ORACLE_EXPDBFILE_PATH = ParamUtil.getParamValue("ORACLE_EXPDBFILE_PATH");
		
		String ORACLECLIENTEXPORTCOUNT = ParamUtil.getParamValue("ORACLECLIENTEXPORTCOUNT");
		ORACLECLIENTEXPORTCOUNT = (null!=ORACLECLIENTEXPORTCOUNT && !"".equals(ORACLECLIENTEXPORTCOUNT.trim()))?ORACLECLIENTEXPORTCOUNT:"2000000";
		
		logger.info("创建目录："+ORACLE_EXPDBFILE_PATH+File.separator+table.getTableOwner() +File.separator+table.getTableName()+File.separator);
		
		FileUtils.createNewFile(ORACLE_EXPDBFILE_PATH+File.separator+table.getTableOwner() +File.separator+table.getTableName()+File.separator);
		
		 try {
			 StringEncrypter stringEncrypter = new StringEncrypter("DESede");
			pass = stringEncrypter.decrypt(pass);
		} catch (EncryptionException e) {
			e.printStackTrace();
		}
		//shellSb.append("/usr/lib/oracle/11.1/client64/bin/sqluldr2 user=test/test@172.16.1.120/test ")
		 shellSb.append(exportToolPath)
		 .append(" user=")
		 .append(user)
		 .append("/")
		 .append(pass)
		 .append("@")
		 .append(ip)
		 .append(":")
		 .append(port)
		 .append("/")
		 .append(dataBaseName)
		 // 自段是否加双引号
		 //.append(" query=\" SELECT  /*+ parallel(t,2) */ " + columns.replace("\"", "")+ " FROM "+ table.getTableOwner() + "." + table.getTableName()+ "  t ;\" escape='\' escf=0x0a esct=n FILE=")
		 .append(" query=\" SELECT  /*+ parallel(t,2) */ " + columns.replace("\"", "")+ " FROM \""+ table.getTableOwner() + "\".\"" + table.getTableName()+ "\"  t ;\"  escape='0x5C' escf=0x0A esct=0x20  FILE=")
		.append(ORACLE_EXPDBFILE_PATH).append("/")
		 
		 .append(table.getTableOwner() +File.separator+table.getTableName()+File.separator+table.getTableName());
		//切割 -_-0
		//.append("_%B  batch=yes safe=yes array=20000 rows=3000000");
		//未切割
		if ("MASKING".equals(table.getBussineType())) {
			shellSb.append("-_-%B");
			shellSb.append(source.getFileSuffix()==null?"":source.getFileSuffix());
			//shellSb.append(".mask  head=no  safe=yes batch=yes  rows=2000000 array=20000 ")
			//shellSb.append(".mask  head=no  safe=yes batch=yes  rows=2000000 array=20000 ")
			shellSb.append(".mask  head=no  safe=yes batch=yes  rows="+ORACLECLIENTEXPORTCOUNT+" array=20000 ")
			.append(" field=0x01  charset=");
		}else {
			//迁移
			/*shellSb.append(target.getFileSuffix()==null?"":target.getFileSuffix()).append("  safe=yes array=20000 field=0x")
			.append(Hex.encodeHexString(target.getFileSeparator().getBytes()))
			.append(" head=").append("Y".equals(target.getFileCharset())?"yes ":"no ")
			.append(" charset=");	*/
			
			shellSb.append("-_-%B");
			shellSb.append(source.getFileSuffix()==null?"":source.getFileSuffix());
			//shellSb.append(".mask  head=no  safe=yes batch=yes  rows=2000000 array=20000 ")
			//shellSb.append(".mask  head=no  safe=yes batch=yes  rows=2000000 array=20000 ")
			shellSb.append(".csv  head=no  safe=yes batch=yes  rows="+ORACLECLIENTEXPORTCOUNT+" array=20000 ")
			.append(" field=0x01  charset=");
		}
		//shellSb.append("UTF-8".equals(target.getFileCharset())?"utf8":target.getFileCharset());
		
		if("WE8ISO8859P1".equals(source.getFileCharset())) {
			shellSb.append(source.getFileCharset());
		}else if("UTF-8".equals(source.getFileCharset())) {
			shellSb.append("utf8");
		}else {
			shellSb.append(source.getFileCharset());
		}
		
		logger.info("ORACLE d2d SHELL:"+shellSb);
		List<String> list = new ArrayList<String>();
		list.add(shellSb.toString());
			return list;
	}
	
	public static List<String> getImpTableShell(TableTask table,SourceTargetDef source,SourceTargetDef target,
			String columns1[],String targetFile){
		
		StringBuffer columns2 = new StringBuffer("");
		
		for(String colName:columns1){
			columns2.append("\"").append(colName).append("\",");
		}
		
		String columns = columns2.substring(0,columns2.length()-1);
		
		// /usr/lib/oracle/11.1/client64/bin/sqluldr2 user=test/test@172.16.1.120/test  query=" SELECT  * FROM  TEST.archiveinfo"  FILE=/home/jiaxing/files/bigcsv/archiveinfo.csv    array=20000
		StringBuffer shellSb=new StringBuffer();
		 String ip = target.getIpAddress();
		 int port = target.getPortNumber();
		 String dataBaseName = target.getDatabaseName();
		 String user = target.getDatabaseUser();
		String pass = target.getDatabasePassword();
		String exportToolPath = ParamUtil.getParamValue("ORACLE_EXPORTTOOL_PATH");
		
		String ORACLE_EXPDBFILE_PATH = ParamUtil.getParamValue("ORACLE_EXPDBFILE_PATH");
		
		String logPath =  ORACLE_EXPDBFILE_PATH+File.separator+table.getTargetTableOwner() +File.separator+table.getTableName()+File.separator;
		
		String fileCtlPathCsv = ORACLE_EXPDBFILE_PATH+File.separator+table.getTargetTableOwner() +File.separator+table.getTableName()+File.separator+
		targetFile+".ctl";
		
		String fileTablePathCsv = ORACLE_EXPDBFILE_PATH+File.separator+table.getTargetTableOwner() +File.separator+table.getTableName()+File.separator+
		targetFile;
		
		logger.info("创建目录："+ORACLE_EXPDBFILE_PATH+File.separator+table.getTargetTableOwner() +File.separator+table.getTableName()+File.separator);
		
		 exportToolPath = exportToolPath.replace("/bin/sqluldr2", "/bin/sqlldr");
		 
		String createCtl = getCreateCtl(table,columns,fileTablePathCsv,target.getFileCharset());
		
		try {
			logger.info("文件路径："+fileCtlPathCsv);
			logger.info("文件内容"+createCtl);
			
			try {
				FileUtils.deleteFile(fileCtlPathCsv);
			} catch (Exception e) {
				// TODO Auto-generated catch block
				logger.error("删除ctl文件异常：",e);
				e.printStackTrace();
			}
			FileUtils.createNewFile(fileCtlPathCsv);
			
			FileUtils.writeFileContent(fileCtlPathCsv, createCtl);
		} catch (IOException e1) {
			logger.error("创建ctl文件异常：",e1);
			// TODO Auto-generated catch block
			e1.printStackTrace();
		}
		 
		 try {
			 StringEncrypter stringEncrypter = new StringEncrypter("DESede");
			pass = stringEncrypter.decrypt(pass);
		} catch (EncryptionException e) {
			e.printStackTrace();
		}
		////usr/lib/oracle/11.1/client64/bin/sqlldr  userid=yuw_test33/yuw_test33@172.16.1.201:1521/orcl    
		//control='/home/jiaxing/oracle_ctl_yw/data.ctl'  log='/home/jiaxing/oracle_ctl_yw/log.log' skip=1  
		//rows=5000   bindsize=5242880 readsize=10485760
		shellSb.append(exportToolPath).append(" userid=").append(user).append("/").append(pass).append("@")
		 .append(ip).append(":").append(port).append("/").append(dataBaseName)
		 .append(" control='").append(fileCtlPathCsv).append("'")
		 .append(" log='"+logPath+"log.log' ")
		.append(" skip=0  rows=50000   bindsize=5242880 readsize=10485760");
		//切割 -_-0
		//.append("_%B  batch=yes safe=yes array=20000 rows=3000000");
		//未切割
		/*if ("MASKING".equals(table.getBussineType())) {
			shellSb.append("-_-%B");
			shellSb.append(target.getFileSuffix());
			shellSb.append(".mask  head=no  safe=yes batch=yes  rows=2000000 array=20000 ")
			.append(" field=0x01  charset=");
		}else {
			//迁移
			shellSb.append(target.getFileSuffix()==null?"":target.getFileSuffix()).append("  safe=yes array=20000 field=0x")
			.append(Hex.encodeHexString(target.getFileSeparator().getBytes()))
			.append(" head=").append("Y".equals(target.getFileCharset())?"yes ":"no ")
			.append(" charset=");	
		}
		shellSb.append("UTF-8".equals(target.getFileCharset())?"utf8":target.getFileCharset());*/
		logger.info("ORACLE IMP SHELL:"+shellSb);
		List<String> list = new ArrayList<String>();
		list.add(shellSb.toString());
			return list;
	}
	
	public static String getCreateCtl(TableTask table,String columns,String filePath ,String fileCharset){
		
		/**
		 * options (skip = 1,rows = 128)
LOAD DATA 
INFILE '/home/jiaxing/oracle_ctl_yw/T_ORDER_DETAIL.csv' 
 append
INTO TABLE scott.T_ORDER_DETAIL
fields terminated by ','
Optionally enclosed by '"'
  (
   OID, PRODUCTID, CNT,PRICE
   )
		 */
		
		if("UTF-8".equals(fileCharset)){
			fileCharset ="UTF8";
		}
		
		StringBuffer createCtl = new StringBuffer("");
		//createCtl.append("options (skip = 1,rows = 128)").append("LOAD DATA ")
		createCtl.append(" LOAD DATA characterset ").append(fileCharset).append(" ")
		.append("INFILE ").append("'").append(filePath).append("'  append ")
		.append("INTO TABLE ").append(table.getTargetTableOwner()).append(".")
		.append(table.getTargetTableName()).append(" fields terminated by '\001' ")
		.append("Optionally enclosed by '\"'").append("(")
		.append(columns)
		.append(")");
		logger.info(">>createCtl==:"+createCtl);
		
		return createCtl.toString();
	}
	
	

	public static List<String> getImpLocalTableShell(TableTask table,SourceTargetDef source,
			String columns1[],String targetFile){
		
		StringBuffer columns2 = new StringBuffer("");
		
		for(String colName:columns1){
			columns2.append("\"").append(colName).append("\",");
		}
		
		String columns = columns2.substring(0,columns2.length()-1);
		
		// /usr/lib/oracle/11.1/client64/bin/sqluldr2 user=test/test@172.16.1.120/test  query=" SELECT  * FROM  TEST.archiveinfo"  FILE=/home/jiaxing/files/bigcsv/archiveinfo.csv    array=20000
		StringBuffer shellSb=new StringBuffer();
		 String ip = source.getIpAddress();
		 int port = source.getPortNumber();
		 String dataBaseName = source.getDatabaseName();
		 String user = source.getDatabaseUser();
		String pass = source.getDatabasePassword();
		String exportToolPath = ParamUtil.getParamValue("ORACLE_EXPORTTOOL_PATH");
		
		String ORACLE_EXPDBFILE_PATH = ParamUtil.getParamValue("ORACLE_EXPDBFILE_PATH");
		
		String logPath =  ORACLE_EXPDBFILE_PATH+File.separator+table.getTableOwner() +File.separator+table.getTableName()+File.separator;
		
		String fileCtlPathCsv = ORACLE_EXPDBFILE_PATH+File.separator+table.getTableOwner() +File.separator+table.getTableName()+File.separator+
		targetFile+".ctl";
		
		String fileTablePathCsv = ORACLE_EXPDBFILE_PATH+File.separator+table.getTableOwner() +File.separator+table.getTableName()+File.separator+
		targetFile;
		
		logger.info("创建目录："+ORACLE_EXPDBFILE_PATH+File.separator+table.getTableOwner() +File.separator+table.getTableName()+File.separator);
		
		 exportToolPath = exportToolPath.replace("/bin/sqluldr2", "/bin/sqlldr");
		 
		String createCtl = getCreateLocalCtl(table,columns,fileTablePathCsv,source.getFileCharset());
		
		try {
			logger.info("文件路径："+fileCtlPathCsv);
			logger.info("文件内容"+createCtl);
			
			try {
				FileUtils.deleteFile(fileCtlPathCsv);
			} catch (Exception e) {
				// TODO Auto-generated catch block
				logger.error("删除ctl文件异常：",e);
				e.printStackTrace();
			}
			FileUtils.createNewFile(fileCtlPathCsv);
			
			FileUtils.writeFileContent(fileCtlPathCsv, createCtl);
		} catch (IOException e1) {
			logger.error("创建ctl文件异常：",e1);
			// TODO Auto-generated catch block
			e1.printStackTrace();
		}
		 
		 try {
			 StringEncrypter stringEncrypter = new StringEncrypter("DESede");
			pass = stringEncrypter.decrypt(pass);
		} catch (EncryptionException e) {
			e.printStackTrace();
		}
		////usr/lib/oracle/11.1/client64/bin/sqlldr  userid=yuw_test33/yuw_test33@172.16.1.201:1521/orcl    
		//control='/home/jiaxing/oracle_ctl_yw/data.ctl'  log='/home/jiaxing/oracle_ctl_yw/log.log' skip=1  
		//rows=5000   bindsize=5242880 readsize=10485760
		shellSb.append(exportToolPath).append(" userid=").append(user).append("/").append(pass).append("@")
		 .append(ip).append(":").append(port).append("/").append(dataBaseName)
		 .append(" control='").append(fileCtlPathCsv).append("'")
		 .append(" log='"+logPath+"log.log' ")
		.append(" skip=0  rows=50000   bindsize=5242880 readsize=10485760");
		logger.info("ORACLE IMP SHELL:"+shellSb);
		List<String> list = new ArrayList<String>();
		list.add(shellSb.toString());
			return list;
	}
	
	public static String getCreateLocalCtl(TableTask table,String columns,String filePath ,String fileCharset){
		
		/**
		 * options (skip = 1,rows = 128)
LOAD DATA 
INFILE '/home/jiaxing/oracle_ctl_yw/T_ORDER_DETAIL.csv' 
 append
INTO TABLE scott.T_ORDER_DETAIL
fields terminated by ','
Optionally enclosed by '"'
  (
   OID, PRODUCTID, CNT,PRICE
   )
		 */
		
		if("UTF-8".equals(fileCharset)){
			fileCharset ="UTF8";
		}
		
		StringBuffer createCtl = new StringBuffer("");
		//createCtl.append("options (skip = 1,rows = 128)").append("LOAD DATA ")
		createCtl.append(" LOAD DATA characterset ").append(fileCharset).append(" ")
		.append("INFILE ").append("'").append(filePath).append("'  append ")
		.append("INTO TABLE ").append(table.getTableOwner()).append(".")
		.append(table.getTableName()).append(" fields terminated by '\001' ")
		.append("Optionally enclosed by '\"'").append("(")
		.append(columns)
		.append(")");
		logger.info(">>createLocalCtl==:"+createCtl);
		
		return createCtl.toString();
	}
	
	/**
	 * 查询
	 * @param targetConn
	 * @param string
	 * @param tarTableName
	 * @param sourceDataBaseType 
	 * @return
	 * @throws SQLException 
	 */
	public static Map<String,String> getColsMap(Connection targetConn, String tableOwner, String sourceDataBaseType, String tarTableName) throws SQLException{
		Map<String,String> map = new HashMap<String, String>();
		Helper helper=new Helper();
		String get_col_map = helper.getSqlByActivityKey(sourceDataBaseType.toUpperCase(),"GET_COL_MAP");
		get_col_map=get_col_map.replace("$OWNER", tableOwner);
		get_col_map=get_col_map.replace("$TABLENAME", tarTableName);
		
		Statement st = targetConn.createStatement();
		logger.info("取列SQLget_col_map=:"+get_col_map);
		ResultSet rs = st.executeQuery(get_col_map);
		
		while(rs.next()){
			map.put(rs.getString(1), rs.getString(2));
		}
		
		if(null!=st){
			st.close();
		}
		if(null!=rs){
			rs.close();
		}
		return map;
	}
	
	
	   public static String getCreateTableSqlByDbType(Connection srcCon,String srcTableOwner,String srcTableName, String targetOwner,
			   String tgtTableName,String sourceDataBaseType,String tgttablespace) throws Exception{
		   String createTableSql = null;
			   createTableSql = getKingBaseCreateTableSqlByDatebase(srcCon, srcTableOwner, srcTableName, targetOwner, tgtTableName,tgttablespace);
		   
		   return createTableSql;
	   }
	
	   
	   /**
		 * 获取创建表SQL语句 方式二
		 * *****SELECT DBMS_METADATA.GET_DDL('TABLE','DEPT','SCOTT') FROM DUAL;
		 * @throws Exception *****
		 */
		public static String getKingBaseCreateTableSqlByDatebase(Connection srcCon,String sourceOwner,String srcTableName, String targetOwner,String tgtTableName,String tgttablespace) throws Exception{
			
			StringBuilder strBuf = new StringBuilder();
			String tempTable = "";
			
			tempTable ="\""+ targetOwner + "\".\"" + tgtTableName+"\"";
			
		    Statement st = null;
		    ResultSet rst = null;
			String sql ="select    ORDINAL_POSITION column_id,COLUMN_NAME,DATA_TYPE, character_maximum_length  data_length," +
					"IS_NULLABLE nullable,'N' pk_column,udt_name,interval_type  from INFORMATION_SCHEMA.COLUMNS  where  " +
					" TABLE_SCHEMA= '"+sourceOwner+ "' and   TABLE_NAME='"+srcTableName+ "' order by ORDINAL_POSITION";
			String sql_pre_uni = "SELECT a.CONSTRAINT_NAME,a.COLUMN_NAME,b.CONSTRAINT_TYPE FROM " +
					"information_schema.KEY_COLUMN_USAGE a,information_schema.TABLE_CONSTRAINTS b " +
					"WHERE a.TABLE_SCHEMA=b.TABLE_SCHEMA and a.TABLE_NAME=b.TABLE_NAME AND " +
					"a.CONSTRAINT_NAME=b.CONSTRAINT_NAME and " +
					"a.TABLE_SCHEMA='"+sourceOwner+"'  AND a.TABLE_NAME='"+srcTableName+"'";
			try {
				strBuf.append("CREATE TABLE  ").append(tempTable).append("(").toString();
				st = srcCon.createStatement();
				try{
					logger.info("SQL=:"+sql);
					rst = st.executeQuery(sql);	
				}catch(Exception e){
					logger.error("SQL异常："+sql,e);
					throw new Exception(e);
					
				}
				
				while(null!=rst&&rst.next()){
					String columnName = rst.getString("COLUMN_NAME"); //获取指定列的列名称
					
					String columnType = rst.getString("DATA_TYPE"); //数据类型
				
					String data_length =rst.getString("data_length"); //返回指定列的数据类型在数据源中的名称。它的返回值是一个String对象；
					
					String udt_name = rst.getString("udt_name"); //数组类型对应的真实类型
					
					String interval_type = rst.getString("interval_type"); 
					
					if(null != data_length && !data_length.trim().equals("")){
						
						if (null != columnType && columnType.trim().equals("ARRAY")){
							columnType = udt_name.replace("_","")+"("+data_length+")"+"[]";
						}else{
							columnType += " ("+data_length+")";	
						}
						
					}else {
						
						if (null != columnType && columnType.trim().equals("ARRAY")){
						
							
							if( "_VARCHAR".equals(udt_name)){
								columnType = udt_name.replace("_","")+"(256)[]";
							}else if("_BPCHAR".equals(udt_name) ){
								columnType = " CHAR(256)[]";
							}else{
								columnType = udt_name.replace("_","")+"[]";	
							}
						
						}
						
						
						
						
					}
					
					if(columnType.equals("INTERVAL")){
						
						if(null != interval_type){
							columnType += " "+interval_type;
						}
						
					}
					
					
					strBuf.append("\"").append(columnName).append("\"").append("  ").append(columnType).append(",");
				}
				strBuf.append(")");
				String createTableSql = strBuf.toString().replace(",)", ")；");
				//查询主键,索引
				try{
					logger.info(sourceOwner+"."+srcTableName+"查询索引及主键SQL："+sql_pre_uni);
					rst = st.executeQuery(sql_pre_uni);	
				}catch(Exception e){
					logger.error("SQL异常："+sql_pre_uni,e);
					throw new Exception(e);
						
				}
				
				StringBuilder sql2 = new StringBuilder();
				Map<String,String> uniques = new HashMap<String, String>();
				Map<String,String> priKeys = new HashMap<String, String>();
				while(null!=rst && rst.next()){
					String constraintType = rst.getString("CONSTRAINT_TYPE");
					String constraintName = rst.getString("CONSTRAINT_NAME");
					if("PRIMARY KEY".equalsIgnoreCase(constraintType)){//主键
						if(priKeys.containsKey(constraintName)){
							String priKey = priKeys.get(constraintName)+","+rst.getString("COLUMN_NAME");
							priKeys.put(constraintName, priKey);
						}else{
							priKeys.put(constraintName, rst.getString("COLUMN_NAME"));
						}
					}else if("UNIQUE".equalsIgnoreCase(constraintType)){//唯一索引
						if(uniques.containsKey(constraintName)){
							String unique = uniques.get(constraintName)+","+rst.getString("COLUMN_NAME");
							uniques.put(constraintName, unique);
						}else{
							uniques.put(constraintName, rst.getString("COLUMN_NAME"));
						}
					}else{
						//外键,不做处理
					}
				}
				if(null != priKeys&&priKeys.size()>0){//主键
					for (Entry<String, String> pri_sql : priKeys.entrySet()) {
						sql2.append("ALTER TABLE ").append(tempTable).
						append(" ADD PRIMARY KEY (").append(pri_sql.getValue()).append(")；");
					}
				}
				if(null != uniques&&uniques.size()>0){//拼接索引sql
					for (Entry<String, String> uni_sql : uniques.entrySet()) {
						sql2.append("ALTER TABLE ").append(tempTable).append(" ADD UNIQUE ")
						.append(uni_sql.getKey()).append("(").append(uni_sql.getValue()).append(")；");
					}
				}
				
				
				StringBuffer index_sql = new StringBuffer();
				
				index_sql.append("SELECT index_name,GROUP_CONCAT(column_name) as column_names FROM information_schema.STATISTICS where table_name='");
				index_sql.append(srcTableName);
				index_sql.append("' and table_schema='");
				index_sql.append(sourceOwner);
				index_sql.append("' and non_unique=1 group by index_name");
				
				List<LinkedHashMap<String,String>> index_list = null;
				
				try{
					index_list = DBUtils.queryListMap(index_sql.toString(), srcCon);	
				}catch(Exception e){
					//logger.error("异常SQL=："+index_sql.toString(),e);
					logger.error("异常SQL=："+index_sql.toString());
				}
				
				
				String indexs = "";
				if(null!=index_list && index_list.size()>=1){
				
					for(Map map:index_list){
						
						indexs = indexs +"ALTER TABLE "+tempTable+" ADD INDEX "+map.get("index_name") +" ("+map.get("column_names")+")；";
						
					}
					
				}
				
				
				logger.info("建表语句:"+createTableSql+sql2.toString()+indexs);
				return createTableSql+sql2.toString()+indexs;
			} catch (Exception e) {
				e.printStackTrace();
				return null;
			}finally{
				try {
					if(st != null)
						st.close();
					if(rst != null)
						rst.close();
				} catch (Exception e2) {
					e2.printStackTrace();
				}
				
			}
		}
	
}