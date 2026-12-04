/**
 * 
 */
package com.as400.utils;

import java.sql.*;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.core.utils.StringEncrypter;
import com.ibm.as400.access.AS400JDBCDriver;
import com.zhhr.dao.SourceTargetDefMapper;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.util.SpringUtil;
import org.apache.log4j.Logger;

import com.core.utils.DBUtils;
import com.core.utils.Helper;
import com.zhhr.entity.TableTask;

/**
 * Db2获取创建表SQL语句
 */
public class As400Helper {

	private static Logger logger = Logger.getLogger(As400Helper.class);

	/**
	 * 方式三 根据java中DatabaseMetaData获取源表中的信息,得到创建目标表的sql语句
	 */
	@SuppressWarnings("unused")
	public static String getCreateSqlByDatabaseMetaData(Connection srcCon,
			String sourceOwner, String srcTableName, String targetOwner,
			String tgtTableName) {

		StringBuilder strBuf = new StringBuilder();
		StringBuilder strComment = new StringBuilder();// 列字段注释
		Statement st = null;
		ResultSet rst = null;
		ResultSet rs = null;
		ResultSetMetaData rsmetaData = null;
		String colLength = ""; // 列的大小
		String decimalDigits = ""; // 小数位数
		String ordinalPosition = ""; // 列的索引(从1开始)
		String nullable = ""; // 是否允许使用 NULL
		String isAutoIncrement = ""; // 列是否自增长
		String isNullable = ""; // 列是否包括null
		int charOctetLength = 0; // 对于 char 类型,该长度是列中的最大字节数
		String columnDef = ""; // 该列的默认值
		String dataType = ""; // 返回 java.sql.Types 的 SQL 类型
		String remarks = ""; // 描述列的注释
		 String TABLE_NAME ="";//表名
		DatabaseMetaData metaData = null;
		String sql = "select * from \"" + sourceOwner + "\".\"" + srcTableName
				+ "\"  where 1=2";
		String sql2 = "select * from QSYS2.SYSTABLES where TABLE_SCHEMA = '"
				+ sourceOwner + "' AND TABLE_NAME = '" + srcTableName + "'";
		strBuf.append("CREATE TABLE  \"").append(targetOwner).append("\".\"")
				.append(tgtTableName).append("\"(").toString();
		try {
			st = srcCon.createStatement();
			rst = st.executeQuery(sql);
			metaData = srcCon.getMetaData();
			rsmetaData = rst.getMetaData();
			int count = rsmetaData.getColumnCount();
			rst = st.executeQuery(sql2);
			while (rst != null && rst.next()) {
				remarks = rst.getString("TABLE_TEXT"); // 描述表的注释
				if (remarks != null && !"".equals(remarks)) {
					strComment.append("Comment on table \"" + targetOwner + "\".\"" + tgtTableName
							+ "\" is '" + remarks.replace("'","''").replace(";","；") + "';\r\n");
				}
			}
			
			//获取列的CCSID
			Map<String, String> ccsids = getCCSID(srcCon, sourceOwner, srcTableName);
			
			for (int i = 1; i <= count; i++) {
				
				try{

					String columnName = rsmetaData.getColumnName(i).trim(); // 获取指定列的列名称
					String columnTypeName = rsmetaData.getColumnTypeName(i).trim(); // 返回指定列的数据类型在数据源中的名称。它的返回值是一个String对象；
					rs = metaData.getColumns(null, sourceOwner, srcTableName,
							columnName);
					while (rs != null && rs.next()) {
						
						TABLE_NAME = rs.getString("TABLE_NAME");
						
						if(!srcTableName.equals(TABLE_NAME)){
							continue;  //metaData.getColumns(方法是模糊取表名的，所以会出现表名不同，列名相同的两条数据，表名不同跳过
						}
						
						remarks = rs.getString("REMARKS"); // 描述列的注释
						colLength = rs.getInt("COLUMN_SIZE") + ""; // 列的大小
						dataType = rs.getInt("DATA_TYPE") + ""; // 返回 java.sql.Types
																// 的 SQL 类型
						decimalDigits = rs.getInt("DECIMAL_DIGITS") + ""; // 小数位数
						// ordinalPosition = rs.getInt("ORDINAL_POSITION")+""; //
						// 列索引(从1开始)
						nullable = rs.getInt("NULLABLE") + ""; // 是否允许使用 NULL
//						isAutoIncrement = rs.getString("IS_AUTOINCREMENT");// 列是否为自增
						isNullable = rs.getString("IS_NULLABLE"); // 列是否包括null
						charOctetLength = rs.getInt("CHAR_OCTET_LENGTH");// 对于 char
																			// 类型，该长度是列中的最大字节数
						columnDef = rs.getString("COLUMN_DEF");// 该列的默认值
						// //字段区分大小写
						// String temp = columnName;
						// char[] cs = temp.toCharArray();
						// int t = 0;
						// for (int j = 0; j < cs.length; j++) {
						// char c = cs[i];
						// if((c>'A'&&c<'Z')||(c>'0'&&c<'9')){
						// }else{
						// t++;
						// }
						// }
						// if(t>0){
						// columnName ="\""+temp+"\"";
						// }
						if (remarks != null && !"".equals(remarks)) {
							strComment.append("Comment on column " + tgtTableName
									+ "." + columnName + " is '" + remarks.replace("'","''").replace(";","；")
									+ "';\r\n");
						}
						columnName = "\"" + columnName + "\"";
						if ("INTEGER".equalsIgnoreCase(columnTypeName.trim())
								|| "SMALLINT".equalsIgnoreCase(columnTypeName
										.trim())
								|| "BIGINT".equalsIgnoreCase(columnTypeName.trim())
								|| "REAL".equalsIgnoreCase(columnTypeName.trim())
								|| "DATE".equalsIgnoreCase(columnTypeName.trim())
								|| "TIME".equalsIgnoreCase(columnTypeName.trim())
								|| "TIMESTAMP".equalsIgnoreCase(columnTypeName
										.trim())
								|| "XML".equalsIgnoreCase(columnTypeName.trim())
								|| "DOUBLE".equalsIgnoreCase(columnTypeName.trim())) {

							strBuf.append(columnName + " " + columnTypeName.trim());

						} else if ("DECIMAL".equalsIgnoreCase(columnTypeName.trim())
								|| "NUMERIC".equalsIgnoreCase(columnTypeName.trim())) {
							strBuf.append(columnName + " " + columnTypeName.trim()
									+ "(" + colLength + "," + decimalDigits + ")");
						} else if (("BLOB".equalsIgnoreCase(columnTypeName.trim()) && charOctetLength == 2147483647)
								|| ("CLOB".equalsIgnoreCase(columnTypeName.trim()) && charOctetLength == 2147483647)
								|| ("DBCLOB".equalsIgnoreCase(columnTypeName.trim()) && charOctetLength == 1073741823)
								|| ("NCLOB".equalsIgnoreCase(columnTypeName.trim()) && charOctetLength == 1073741823)) {
							// blob clob dbclob 默认值处理
							strBuf.append(columnName + " " + columnTypeName.trim());
							if(null!=ccsids.get(columnName)){
								strBuf.append(" CCSID "+ccsids.get(columnName));
							}
						} else if ("BLOB".equalsIgnoreCase(columnTypeName.trim())
								|| "CLOB".equalsIgnoreCase(columnTypeName.trim())
								|| "DBCLOB".equalsIgnoreCase(columnTypeName.trim())
								|| "NCLOB".equalsIgnoreCase(columnTypeName.trim())) {
							long length = Long.parseLong(colLength);
							
							strBuf.append(columnName + " " + columnTypeName.trim()
									+ "(" + length + ")");
							if(null!=ccsids.get(columnName)){
								strBuf.append(" CCSID "+ccsids.get(columnName));
							}
						} else if ("CHAR() FOR BIT DATA"
								.equalsIgnoreCase(columnTypeName.trim())
								|| "VARCHAR() FOR BIT DATA"
										.equalsIgnoreCase(columnTypeName.trim())) {
							String substring = columnTypeName.substring(0,
									columnTypeName.trim().indexOf("("))
									.trim();
							String substring1 = columnTypeName.substring(
									columnTypeName.trim().indexOf(")"))
									.trim();

							strBuf.append(columnName + " " + substring + " ("
									+ colLength + substring1);
						} else {
							strBuf.append(columnName + " " + columnTypeName.trim()
									+ "(" + colLength + ")");
							if(null!=ccsids.get(columnName)){
								strBuf.append(" CCSID "+ccsids.get(columnName));
							}
						}

						if ("0".equalsIgnoreCase(nullable)) {

							strBuf.append(" NOT NULL ");
							if ("YES".equalsIgnoreCase(isAutoIncrement)) {
								strBuf
										.append("GENERATED ALWAYS AS IDENTITY (START WITH 1, INCREMENT BY 1, CACHE 20, NO CYCLE, NO ORDER)");
							}
							if (columnDef != null) {
								strBuf.append(" WITH DEFAULT " + columnDef);
							}
							strBuf.append(",");
						} else {
							if ("YES".equalsIgnoreCase(isAutoIncrement)) {
								strBuf
										.append(" GENERATED ALWAYS AS IDENTITY (START WITH 1, INCREMENT BY 1, CACHE 20, NO CYCLE, NO ORDER)");
							}
							if (columnDef != null) {
								strBuf.append(" WITH DEFAULT " + columnDef);
							}
							strBuf.append(",");
						}
					}
					
				
				}catch(Exception e){
					e.printStackTrace();
				}finally{
					if(null!=rs){
						rs.close();
					}
				}
				
			}
			strBuf.append(")");
			String createTableSql = strBuf.toString().replace(",)", ")");
			/*String countSql = "select count(1) from syscat.datapartitions t  where tabname='"
					+ srcTableName + "' and tabschema='" + sourceOwner + "'";
			String partitionSql = "select * from syscat.datapartitions t  where tabname='"
					+ srcTableName
					+ "' and tabschema='"
					+ sourceOwner
					+ "' order by DATAPARTITIONID ASC";
			String style_codeSql = "select tabschema,tabname,datapartitionkeyseq,cast(cast(datapartitionexpression as clob(100)) as varchar(100)) partitionkey"
					+ " from syscat.datapartitionexpression where tabname='"
					+ srcTableName
					+ "' and tabschema='"
					+ sourceOwner
					+ "' order by 1,2 with ur";
			// 判断是否是分区表
			rst = st.executeQuery(countSql);
			int row = 0;
			while (rst != null && rst.next()) {
				row = rst.getInt(1);
			}
			if (row > 1) { // 分区表
				rst = st.executeQuery(style_codeSql);
				String partitionkey = null;
				while (rst != null && rst.next()) {
					partitionkey = rst.getString("PARTITIONKEY");
				}
				StringBuilder builder = new StringBuilder(createTableSql);
				builder.append(" partition by range (" + partitionkey + ")  (");
				rst = st.executeQuery(partitionSql);
				while (rst != null && rst.next()) {
					String datapartitionname = rst
							.getString("DATAPARTITIONNAME"); // 数据分区名称
					String lowvalue = rst.getString("LOWVALUE"); // 范围最低值
					String highvalue = rst.getString("HIGHVALUE"); // 范围最高值
					String lowinclusive = rst.getString("LOWINCLUSIVE"); // 最低包含
					String highinclusive = rst.getString("HIGHINCLUSIVE"); // 最高包含
					if ("Y".equalsIgnoreCase(lowinclusive)
							&& "Y".equalsIgnoreCase(highinclusive)) {
						builder.append(" part " + datapartitionname
								+ " starting '" + lowvalue + "' ending "
								+ highvalue + ")");
					} else {
						builder.append(" part " + datapartitionname
								+ " starting '" + lowvalue + "',");
					}
				}
				createTableSql = builder.toString();
			}*/
			if (strComment.length() > 0 && !"".equals(strComment.toString())) {
				createTableSql = createTableSql + " ;\r\n"
						+ strComment.toString();
			}
			return createTableSql;
		} catch (Exception e) {
			// TODO: handle exception
			e.printStackTrace();
			return null;

		} finally {
			try {
				if (st != null)
					st.close();
				if (rst != null)
					rst.close();
				if (rs != null)
					rs.close();
			} catch (Exception e2) {
				// TODO: handle exception
				e2.printStackTrace();
			}
		}
	}

	public static String getCreateSqlByDatabaseMetaDataLocal(Connection srcCon,
			String sourceOwner, String srcTableName, String targetOwner,
			String tgtTableName) {

		StringBuilder strBuf = new StringBuilder();
		StringBuilder strComment = new StringBuilder();// 列字段注释
		Statement st = null;
		ResultSet rst = null;
		ResultSet rs = null;
		ResultSetMetaData rsmetaData = null;
		String colLength = ""; // 列的大小
		String decimalDigits = ""; // 小数位数
		String ordinalPosition = ""; // 列的索引(从1开始)
		String nullable = ""; // 是否允许使用 NULL
		String isAutoIncrement = ""; // 列是否自增长
		String isNullable = ""; // 列是否包括null
		int charOctetLength = 0; // 对于 char 类型,该长度是列中的最大字节数
		String columnDef = ""; // 该列的默认值
		String dataType = ""; // 返回 java.sql.Types 的 SQL 类型
		String remarks = ""; // 描述列的注释
		 String TABLE_NAME ="";//表名
		DatabaseMetaData metaData = null;
		String sql = "select * from \"" + sourceOwner + "\".\"" + srcTableName
				+ "\"  where 1=2";
		String sql2 = "select * from QSYS2.SYSTABLES where TABLE_SCHEMA = '"
				+ sourceOwner + "' AND TABLE_NAME = '" + srcTableName + "'";
		strBuf.append("CREATE TABLE  \"").append(targetOwner).append("\".\"")
				.append(tgtTableName).append("\"(").toString();
		try {
			st = srcCon.createStatement();
			rst = st.executeQuery(sql);
			metaData = srcCon.getMetaData();
			rsmetaData = rst.getMetaData();
			int count = rsmetaData.getColumnCount();
			rst = st.executeQuery(sql2);
			while (rst != null && rst.next()) {
				remarks = rst.getString("TABLE_TEXT"); // 描述表的注释
				if (remarks != null && !"".equals(remarks)) {
					strComment.append("Comment on table \"" + targetOwner + "\".\"" + tgtTableName
							+ "\" is '" + remarks + "';\r\n");
				}
			}
			
			//获取列的CCSID
			Map<String, String> ccsids = getCCSID(srcCon, sourceOwner, srcTableName);
			
			for (int i = 1; i <= count; i++) {
				
				try{

					String columnName = rsmetaData.getColumnName(i).trim(); // 获取指定列的列名称
					String columnTypeName = rsmetaData.getColumnTypeName(i).trim(); // 返回指定列的数据类型在数据源中的名称。它的返回值是一个String对象；
					rs = metaData.getColumns(null, sourceOwner, srcTableName,
							columnName);
					while (rs != null && rs.next()) {
						
						TABLE_NAME = rs.getString("TABLE_NAME");
						
						if(!srcTableName.equals(TABLE_NAME)){
							continue;  //metaData.getColumns(方法是模糊取表名的，所以会出现表名不同，列名相同的两条数据，表名不同跳过
						}
						
						remarks = rs.getString("REMARKS"); // 描述列的注释
						colLength = rs.getInt("COLUMN_SIZE") + ""; // 列的大小
						dataType = rs.getInt("DATA_TYPE") + ""; // 返回 java.sql.Types
																// 的 SQL 类型
						decimalDigits = rs.getInt("DECIMAL_DIGITS") + ""; // 小数位数
						// ordinalPosition = rs.getInt("ORDINAL_POSITION")+""; //
						// 列索引(从1开始)
						nullable = rs.getInt("NULLABLE") + ""; // 是否允许使用 NULL
					//	isAutoIncrement = rs.getString("IS_AUTOINCREMENT");// 列是否为自增
						isNullable = rs.getString("IS_NULLABLE"); // 列是否包括null
						charOctetLength = rs.getInt("CHAR_OCTET_LENGTH");// 对于 char
																			// 类型，该长度是列中的最大字节数
						columnDef = rs.getString("COLUMN_DEF");// 该列的默认值
						// //字段区分大小写
						// String temp = columnName;
						// char[] cs = temp.toCharArray();
						// int t = 0;
						// for (int j = 0; j < cs.length; j++) {
						// char c = cs[i];
						// if((c>'A'&&c<'Z')||(c>'0'&&c<'9')){
						// }else{
						// t++;
						// }
						// }
						// if(t>0){
						// columnName ="\""+temp+"\"";
						// }
						if (remarks != null && !"".equals(remarks)) {
							strComment.append("Comment on column " + tgtTableName
									+ "." + columnName + " is '" + remarks
									+ "';\r\n");
						}
						columnName = "\"" + columnName + "\"";
						if ("INTEGER".equalsIgnoreCase(columnTypeName.trim())
								|| "SMALLINT".equalsIgnoreCase(columnTypeName
										.trim())
								|| "BIGINT".equalsIgnoreCase(columnTypeName.trim())
								|| "REAL".equalsIgnoreCase(columnTypeName.trim())
								|| "DATE".equalsIgnoreCase(columnTypeName.trim())
								|| "TIME".equalsIgnoreCase(columnTypeName.trim())
								|| "TIMESTAMP".equalsIgnoreCase(columnTypeName
										.trim())
								|| "XML".equalsIgnoreCase(columnTypeName.trim())
								|| "DOUBLE".equalsIgnoreCase(columnTypeName.trim())) {

							strBuf.append(columnName + " " + columnTypeName.trim());

						} else if ("DECIMAL".equalsIgnoreCase(columnTypeName.trim())
								|| "NUMERIC".equalsIgnoreCase(columnTypeName.trim())) {
							strBuf.append(columnName + " " + columnTypeName.trim()
									+ "(" + colLength + "," + decimalDigits + ")");
						} else if (("BLOB".equalsIgnoreCase(columnTypeName.trim()) && charOctetLength == 2147483647)
								|| ("CLOB".equalsIgnoreCase(columnTypeName.trim()) && charOctetLength == 2147483647)
								|| ("DBCLOB".equalsIgnoreCase(columnTypeName.trim()) && charOctetLength == 1073741823)
								|| ("NCLOB".equalsIgnoreCase(columnTypeName.trim()) && charOctetLength == 1073741823)) {
							// blob clob dbclob 默认值处理
							strBuf.append(columnName + " " + columnTypeName.trim());
							if(null!=ccsids.get(columnName)){
								strBuf.append(" CCSID "+ccsids.get(columnName));
							}
						} else if ("BLOB".equalsIgnoreCase(columnTypeName.trim())
								|| "CLOB".equalsIgnoreCase(columnTypeName.trim())
								|| "DBCLOB".equalsIgnoreCase(columnTypeName.trim())
								|| "NCLOB".equalsIgnoreCase(columnTypeName.trim())) {
							long length = Long.parseLong(colLength);
							
							strBuf.append(columnName + " " + columnTypeName.trim()
									+ "(" + length + ")");
							if(null!=ccsids.get(columnName)){
								strBuf.append(" CCSID "+ccsids.get(columnName));
							}
						} else if ("CHAR() FOR BIT DATA"
								.equalsIgnoreCase(columnTypeName.trim())
								|| "VARCHAR() FOR BIT DATA"
										.equalsIgnoreCase(columnTypeName.trim())) {
							String substring = columnTypeName.substring(0,
									columnTypeName.trim().indexOf("("))
									.trim();
							String substring1 = columnTypeName.substring(
									columnTypeName.trim().indexOf(")"))
									.trim();

							strBuf.append(columnName + " " + substring + " ("
									+ colLength + substring1);
						} else {
							strBuf.append(columnName + " " + columnTypeName.trim()
									+ "(" + colLength + ")");
							if(null!=ccsids.get(columnName)){
								strBuf.append(" CCSID "+ccsids.get(columnName));
							}
						}

						if ("0".equalsIgnoreCase(nullable)) {

							strBuf.append(" NOT NULL ");
							if ("YES".equalsIgnoreCase(isAutoIncrement)) {
								strBuf
										.append("GENERATED ALWAYS AS IDENTITY (START WITH 1, INCREMENT BY 1, CACHE 20, NO CYCLE, NO ORDER)");
							}
							if (columnDef != null) {
								strBuf.append(" WITH DEFAULT " + columnDef);
							}
							strBuf.append(",");
						} else {
							if ("YES".equalsIgnoreCase(isAutoIncrement)) {
								strBuf
										.append(" GENERATED ALWAYS AS IDENTITY (START WITH 1, INCREMENT BY 1, CACHE 20, NO CYCLE, NO ORDER)");
							}
							if (columnDef != null) {
								strBuf.append(" WITH DEFAULT " + columnDef);
							}
							strBuf.append(",");
						}
					}
				
				}catch(Exception e){
					e.printStackTrace();
				}finally{
					if (rs != null){
						rs.close();
					}
						
				}
				
				
				
			}
			strBuf.append(")");
			String createTableSql = strBuf.toString().replace(",)", ")");
			/*String countSql = "select count(1) from syscat.datapartitions t  where tabname='"
					+ srcTableName + "' and tabschema='" + sourceOwner + "'";
			String partitionSql = "select * from syscat.datapartitions t  where tabname='"
					+ srcTableName
					+ "' and tabschema='"
					+ sourceOwner
					+ "' order by DATAPARTITIONID ASC";
			String style_codeSql = "select tabschema,tabname,datapartitionkeyseq,cast(cast(datapartitionexpression as clob(100)) as varchar(100)) partitionkey"
					+ " from syscat.datapartitionexpression where tabname='"
					+ srcTableName
					+ "' and tabschema='"
					+ sourceOwner
					+ "' order by 1,2 with ur";
			// 判断是否是分区表
			rst = st.executeQuery(countSql);
			int row = 0;
			while (rst != null && rst.next()) {
				row = rst.getInt(1);
			}
			if (row > 1) { // 分区表
				rst = st.executeQuery(style_codeSql);
				String partitionkey = null;
				while (rst != null && rst.next()) {
					partitionkey = rst.getString("PARTITIONKEY");
				}
				StringBuilder builder = new StringBuilder(createTableSql);
				builder.append(" partition by range (" + partitionkey + ")  (");
				rst = st.executeQuery(partitionSql);
				while (rst != null && rst.next()) {
					String datapartitionname = rst
							.getString("DATAPARTITIONNAME"); // 数据分区名称
					String lowvalue = rst.getString("LOWVALUE"); // 范围最低值
					String highvalue = rst.getString("HIGHVALUE"); // 范围最高值
					String lowinclusive = rst.getString("LOWINCLUSIVE"); // 最低包含
					String highinclusive = rst.getString("HIGHINCLUSIVE"); // 最高包含
					if ("Y".equalsIgnoreCase(lowinclusive)
							&& "Y".equalsIgnoreCase(highinclusive)) {
						builder.append(" part " + datapartitionname
								+ " starting '" + lowvalue + "' ending "
								+ highvalue + ")");
					} else {
						builder.append(" part " + datapartitionname
								+ " starting '" + lowvalue + "',");
					}
				}
				createTableSql = builder.toString();
			}*/
//			if (strComment.length() > 0 && !"".equals(strComment.toString())) {
//				createTableSql = createTableSql + " $tableSpace$;\r\n"
//						+ strComment.toString();
//			}
			return createTableSql;
		} catch (Exception e) {
			// TODO: handle exception
			e.printStackTrace();
			return null;

		} finally {
			try {
				if (st != null)
					st.close();
				if (rst != null)
					rst.close();
				
			} catch (Exception e2) {
				// TODO: handle exception
				e2.printStackTrace();
			}
		}
	}

	
	/**
	 * AS400分页sql
	 * 
	 * @param tabCount
	 *            表数据量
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
	 * @param tabCount
	 *  		    源库数据量
	 * @return
	 * @throws SQLException
	 */
	public static List<String> getPagingTableSQL(String isSysCount,
			String tableOwner, String tableName, String cols,
			long PartitionSize, Connection con,long tabCount) throws SQLException {

	//	String queryKeySql = "select colnames  from sysibm.indexes where "
	//			+ "tabschema=? and tabname=? and uniquerule in ('U', 'P')";
		
		// String queryKeySql = "select COLUMN_NAMES FROM qsys2.SYSPINDEX where TABLE_SCHEMA=? and TABLE_NAME=?";
		
		Helper helper = new Helper();
		 
		 String queryKeySql = helper.getSqlByActivityKey("AS400","GET_TABLE_KEY");
		 
		// P主键，U唯一索引，D索引

		String[] parameters = { tableOwner, tableName };

		List<String> keyList = DBUtils.queryListString(queryKeySql, con,
				parameters);// 获取唯一索引或主键格式[+ID+NAME1]

		StringBuffer orderByName = new StringBuffer();

		if (null != keyList && keyList.size() >= 1) {
			String col = "";
			Map<String, String> colMap = new HashMap<String, String>();

			for (String columName : keyList) {
				logger.info(tableOwner+"."+tableName+"|columName=:"+columName);
				
				if(null == columName || "null".equals(columName)){
					break;
				}
				
				
				 if(columName.startsWith("-")){
	         		  columName = columName.replaceFirst("\\-", "").replaceAll("\\-", ",").replaceAll("\\+",",");
		      		  }else if(columName.startsWith("+")){
		      			  columName = columName.replaceFirst("\\+", "").replaceAll("\\-", ",").replaceAll("\\+",",");
		      		  }else{
		      			  columName = columName.replaceAll("\\-", ",").replaceAll("\\+",",");
		      		  }
	         	  String[] columNames = columName.split(",",-1);
	         	  
	         	  for(int i=0;i<columNames.length;i++){
	         		  
	         		  colMap.put(columNames[i],columNames[i]);//去重复
	         	  }

			}

			for (Map.Entry<String, String> entry : colMap.entrySet()) {

				orderByName.append("\"").append(entry.getKey().trim()).append("\"")
						.append(",");

			}

			if (!"".equals(orderByName) && orderByName.length() >= 1) {
				orderByName.setLength(orderByName.length() - 1);
			}
		}

		List<String> list = new ArrayList<String>();// List(分页sql)

		String allTableName = "\"" + tableOwner + "\".\"" + tableName + "\"";

		long splitCount = tabCount / PartitionSize;// 分页数

		if (splitCount >= 1) {

			long StartSel = 0;
			long EndSel = 0;

			String tmpPartQuery = "";
			String orderByNameStr =  orderByName.toString();
			for (int y = 0; y <= splitCount; y++) {
				EndSel = y * PartitionSize + PartitionSize;
				StartSel = y * PartitionSize;

				/*tmpPartQuery = "select " + cols
						+ " from (select rownumber() over() as rn,a.* from "
						+ allTableName
						+ "  a order by rn) as r  where r.rn between "
						+ (StartSel + 1) + " and " + EndSel;*/
				
				 if(null != orderByNameStr && !"".equalsIgnoreCase(orderByNameStr)){
					 tmpPartQuery = "select " + cols
						+ " from (select rownumber() over() as rn,a.* from "
						+ allTableName
						+ "  a order by "+orderByNameStr+") as r  where r.rn between "
						+ (StartSel + 1) + " and " + EndSel;
					   
				   }else{
					   tmpPartQuery = "select " + cols
						+ " from (select rownumber() over() as rn,a.* from "
						+ allTableName
						+ "  a order by rn) as r  where r.rn between "
						+ (StartSel + 1) + " and " + EndSel;
					      
				   }
				
				logger.info("tmpPartQuery=:"+tmpPartQuery);
				
				list.add(tmpPartQuery);
				/*
				 * tmpPartQuery = this.selectQuery + " where rowid in " +
				 * "(select rid from" + "(select rownum rn,rid from " +
				 * "(select rowid rid from  " + this.tableOwner + "." +
				 * this.tableName + " order by rowid)" + " where  rownum<=" +
				 * EndSel + ")" + " where rn>" + StartSel + ")";
				 */

			}
		} else {
			list.add("select " + cols + " from " + allTableName);
		}
		return list;
	}
	
	
	
	
	
	/**
	 * AS400分页sql
	 * 
	 * @param tabCount
	 *            表数据量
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
	 * @param tabCount
	 *  		    源库数据量
	 * @return
	 * @throws SQLException
	 */
	public static List<String> getPagingTableSQLCondition(String isSysCount,
			String tableOwner, String tableName, String cols,
			long PartitionSize, Connection con,long tabCount,String condition) throws SQLException {

		
		
		
		//	String queryKeySql = "select colnames  from sysibm.indexes where "
		//			+ "tabschema=? and tabname=? and uniquerule in ('U', 'P')";
			
			// String queryKeySql = "select COLUMN_NAMES FROM qsys2.SYSPINDEX where TABLE_SCHEMA=? and TABLE_NAME=?";
			// P主键，U唯一索引，D索引
		Helper helper = new Helper();
		 String queryKeySql = helper.getSqlByActivityKey("AS400","GET_TABLE_KEY");
			String[] parameters = { tableOwner, tableName };

			List<String> keyList = DBUtils.queryListString(queryKeySql, con,
					parameters);// 获取唯一索引或主键格式[+ID+NAME1]

			StringBuffer orderByName = new StringBuffer();

			if (null != keyList && keyList.size() >= 1) {
				String col = "";
				Map<String, String> colMap = new HashMap<String, String>();

				for (String columName : keyList) {
					logger.info(tableOwner+"."+tableName+"|columName=:"+columName);
					
					if(null == columName || "null".equals(columName)){
						break;
					}
					
					
					 if(columName.startsWith("-")){
		         		  columName = columName.replaceFirst("\\-", "").replaceAll("\\-", ",").replaceAll("\\+",",");
			      		  }else if(columName.startsWith("+")){
			      			  columName = columName.replaceFirst("\\+", "").replaceAll("\\-", ",").replaceAll("\\+",",");
			      		  }else{
			      			  columName = columName.replaceAll("\\-", ",").replaceAll("\\+",",");
			      		  }
		         	  String[] columNames = columName.split(",",-1);
		         	  
		         	  for(int i=0;i<columNames.length;i++){
		         		  
		         		  colMap.put(columNames[i],columNames[i]);//去重复
		         	  }

				}

				for (Map.Entry<String, String> entry : colMap.entrySet()) {

					orderByName.append("\"").append(entry.getKey().trim()).append("\"")
							.append(",");

				}

				if (!"".equals(orderByName) && orderByName.length() >= 1) {
					orderByName.setLength(orderByName.length() - 1);
				}
			}

			List<String> list = new ArrayList<String>();// List(分页sql)

			String allTableName = "\"" + tableOwner + "\".\"" + tableName + "\"";

			long splitCount = tabCount / PartitionSize;// 分页数

			if (splitCount >= 1) {

				long StartSel = 0;
				long EndSel = 0;

				String tmpPartQuery = "";
				String orderByNameStr =  orderByName.toString();
				for (int y = 0; y <= splitCount; y++) {
					EndSel = y * PartitionSize + PartitionSize;
					StartSel = y * PartitionSize;

					/*tmpPartQuery = "select " + cols
							+ " from (select rownumber() over() as rn,a.* from "
							+ allTableName
							+ "  a order by rn) as r  where r.rn between "
							+ (StartSel + 1) + " and " + EndSel;*/
					
					 if(null != orderByNameStr && !"".equalsIgnoreCase(orderByNameStr)){
						 tmpPartQuery = "select " + cols
							+ " from (select rownumber() over() as rn,a.* from "
							+ allTableName
							+ "  a "+condition+" order by "+orderByNameStr+") as r  where r.rn between "
							+ (StartSel + 1) + " and " + EndSel;
						   
					   }else{
						   tmpPartQuery = "select " + cols
							+ " from (select rownumber() over() as rn,a.* from "
							+ allTableName
							+ "  a "+condition+" order by rn) as r  where r.rn between "
							+ (StartSel + 1) + " and " + EndSel;
						      
					   }
					
					logger.info("tmpPartQuery=:"+tmpPartQuery);
					
					list.add(tmpPartQuery);
					/*
					 * tmpPartQuery = this.selectQuery + " where rowid in " +
					 * "(select rid from" + "(select rownum rn,rid from " +
					 * "(select rowid rid from  " + this.tableOwner + "." +
					 * this.tableName + " order by rowid)" + " where  rownum<=" +
					 * EndSel + ")" + " where rn>" + StartSel + ")";
					 */

				}
			} else {
				list.add("select " + cols + " from " + allTableName+" " +condition);
			}
			return list;
			
	}
	
	
	/**获取列的编码集(返回的是列名和编码集)
	 * @param srcCon
	 * @param sourceOwner
	 * @param srcTableName
	 * @return
	 */
	public static Map<String,String> getCCSID(Connection srcCon,
			String sourceOwner,String srcTableName){
		Map<String,String> map = new HashMap<String, String>();
		Statement st=null;
		ResultSet rs=null;
		try {
			st=srcCon.createStatement();
			String sql="SELECT COLUMN_NAME,CCSID FROM QSYS2.SYSCOLUMNS WHERE TABLE_SCHEMA='"+sourceOwner
			+"' and TABLE_NAME='"+srcTableName+"'";
			rs=st.executeQuery(sql);
			while(null!=rs && rs.next()){
				String column=rs.getString("COLUMN_NAME");
				String ccsid=rs.getInt("CCSID")+"";
				map.put("\""+column+"\"", ccsid);
			}
		} catch (SQLException e) {
			e.printStackTrace();
		}
		return map;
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
	public static long getSourceCount(String isSysCount, String tableOwner,
			String tableName, Connection sourceConn) throws SQLException {
		String queryCountSql = "";
		if ("Y".equals(isSysCount)) {
			queryCountSql = "SELECT NUMBER_ROWS NUM_ROWS FROM QSYS2.SYSTABLESTAT WHERE TABSCHEMA ='"
				+ tableOwner + "' AND tabname='" + tableName + "'";
		} else {
			queryCountSql = "SELECT count(1) FROM \"" + tableOwner + "\".\""
					+ tableName + "\"";
		}

		long tabCount = DBUtils.queryCount(queryCountSql, sourceConn);
		return tabCount;
	}
	
	public static long getSourceCountByCondition(String tableOwner,
			String tableName, Connection con,String condition) throws SQLException {
		condition=" where  1=1 and "+condition;
	//	String queryCountSql = "SELECT count(1) FROM (SELECT * FROM \"" + tableOwner + "\".\""	+ tableName 
	//			+ "\"" + condition+")";
		
		
		 String queryCountSql = "SELECT count(1) FROM \"" + tableOwner + "\".\""
		+ tableName + "\"" + condition;
		
		logger.info("执行语句："+queryCountSql);
		long tabCount = DBUtils.queryCount(queryCountSql, con);
		return tabCount;
	}
	
	
	/**
	    * AS400分页sql
	    * @param tabCount  表数据量
	    * @param tableOwner  表用户
	    * @param tableName   表名
	    * @param cols       列名s
	    * @param PartitionSize 分页数
	    * @param con        源库数据库连接
	    * @return
	    * @throws SQLException
	    */
	   public static List<String>  getMaskPagingTableSQL(String oldTableOwner,String isSysCount,String tableOwner,String tableName,String cols,long PartitionSize,Connection con,long tabCount) throws SQLException{

		   //select COLUMN_NAMES form qsys2/SYSPINDEX where TABLE_SCHEMA='' and TABLE_NAME =''
		   String queryKeySql = "select COLUMN_NAMES FROM qsys2.SYSPINDEX where TABLE_SCHEMA=? and TABLE_NAME=?";
     //P主键，U唯一索引，D索引

		  String[] parameters = {tableOwner,oldTableOwner};
		   
       List<String> keyList = DBUtils.queryListString(queryKeySql, con, parameters);//获取唯一索引或主键格式[+ID+NAME1]
       
       StringBuffer orderByName = new StringBuffer();

       if(null!=keyList && keyList.size()>=1){
           String col = "";
           Map<String,String> colMap = new HashMap<String,String>();
           
           for(String columName:keyList){
        	   logger.info(tableOwner+"."+tableName+"|columName=:"+columName);
         	  if(columName.startsWith("-")){
         		  columName = columName.replaceFirst("\\-", "").replaceAll("\\-", ",").replaceAll("\\+",",");
	      		  }else if(columName.startsWith("+")){
	      			  columName = columName.replaceFirst("\\+", "").replaceAll("\\-", ",").replaceAll("\\+",",");
	      		  }else{
	      			  columName = columName.replaceAll("\\-", ",").replaceAll("\\+",",");
	      		  }
         	  String[] columNames = columName.split(",",-1);
         	  
         	  for(int i=0;i<columNames.length;i++){
         		  
         		  colMap.put(columNames[i],columNames[i]);//去重复
         	  }
         	    
           }

           
           for (Map.Entry<String, String> entry : colMap.entrySet()) {  
         	  
         	  orderByName.append("\"").append(entry.getKey().trim()).append("\"").append(",");
    	     
    	   }  
           
           if(!"".equals(orderByName) && orderByName.length()>=1){
               orderByName.setLength(orderByName.length()-1);
           }
       }

		   List<String> list = new ArrayList<String>();//List(分页sql)
		   
		   String allTableName = "\""+tableOwner+"\".\""+tableName+"\"";
		   
		   String queryCountSql = "";
		   
		   long splitCount = tabCount/PartitionSize;//分页数
		   
		   long startSel = 0L;
		   long endSel = 0L;
		   
		   StringBuffer splitSql = new StringBuffer("");
		   
		   if(splitCount>=1){
			   
				long StartSel = 0;
				long EndSel = 0;
			   
				String tmpPartQuery = "";
				String orderByNameStr =  orderByName.toString();
			   for(int y=0;y<=splitCount;y++) {
				   EndSel = y*PartitionSize + PartitionSize;
				   StartSel =y*PartitionSize;

				   if(null != orderByNameStr && !"".equalsIgnoreCase(orderByNameStr)){
					   tmpPartQuery ="select "+cols+" from (select rownumber() over(order by "+orderByName+") as rn,a.* from "+allTableName+"  a) as r  where r.rn between "+(StartSel+1)+" and "+EndSel;
					   
				   }else{
					   tmpPartQuery ="select "+cols+" from (select rownumber() over() as rn,a.* from "+allTableName+"  a order by rn) as r  where r.rn between "+(StartSel+1)+" and "+EndSel;
					      
				   }
				   
				   logger.info(">>tmpPartQuery==:"+tmpPartQuery);
					//  
					   list.add(tmpPartQuery);
				  /* tmpPartQuery = this.selectQuery + " where rowid in " + "(select rid from" + "(select rownum rn,rid from "
					+ "(select rowid rid from  " + this.tableOwner + "." + this.tableName + " order by rowid)"
					+ " where  rownum<=" + EndSel + ")" + " where rn>" + StartSel + ")";*/
			   }
		   }else{
			   
			   list.add("select "+cols+" from "+allTableName);
			   
		   }
		  
			 return list;  
		  
	   }
	   
	   
		/**
		 * 去除列里面的自增列(DB2文件到库使用)
		 * @param sourceDataBaseType 
		 * @param sourceConn
		 * @param table 
		 * @param string
		 * @return
		 * @throws SQLException 
		 */
		public static List<String> removeIncrementColumnsList(String sourceDataBaseType, Connection sourceConn, List<String> columns, TableTask table) throws SQLException{
			
			
			
			if(true){
				return columns;
			} 
			
			Helper helper = new Helper();
			String get_auto_columns = helper.getSqlByActivityKey(sourceDataBaseType.toUpperCase(),"GET_AUTOINCREMENT_COLUMNS");
			get_auto_columns = get_auto_columns.replace("$OWNER", table.getTargetTableOwner()).replace("$TABLENAME",table.getTargetTableName());
			List<String> cols=new ArrayList<String>();
			Statement st = sourceConn.createStatement();
			ResultSet rs = st.executeQuery(get_auto_columns);
			Map<String,String> tempMap =new HashMap<String, String>();
			while (rs.next()) {
				if (null != rs.getString("colname")) {
					tempMap.put(rs.getString("colname"), rs.getString("IDENTITY"));
				}
				if(!"Y".equalsIgnoreCase(rs.getString("IDENTITY")) && 
					(
						"A".equalsIgnoreCase(rs.getString("GENERATED")) 
						||"D".equalsIgnoreCase(rs.getString("GENERATED")) 	
					)){
					tempMap.put(rs.getString("colname"), "Y");
				}
			}
			for (String column : columns) {// 为了保证列的顺序,必须遍历传过来的columns
				if(null != tempMap.get(column) && !"Y".equalsIgnoreCase(tempMap.get(column))){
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
		
	   
	   public static void main(String[] arg) throws Exception {
		   Connection con = null;
		   con = makeAs400Connection("10.51.252.10",446,"baobiao","baobiao","bb2024chg");

		   LocalDate dataToCheck = LocalDate.of(2100,1,1);
		   LocalDate minAS400Date = LocalDate.of(1940,1,1);
		   LocalDate maxAS400Date = LocalDate.of(2039,1,1);
		  Insert(con);
		   Query(con);



	   }


	public static void Query(Connection con){

		Statement source_st = null;
		ResultSet source_rs = null;
		try {

			source_st = con.createStatement();
			String sql = "select * from  bak.hr_test3";
			source_rs = source_st.executeQuery(sql);

			//  insert into bak.hr_test3 values(1,'name2',date('0001-01-01'));
			while(null!=source_rs && source_rs.next()){
			System.out.println(source_rs.getDate(3)+"|"+source_rs.getString(3));
			}

		} catch (Exception e) {
			e.printStackTrace();
		}
	}

	   public static void Insert(Connection con){

		   PreparedStatement target_pst = null;
		   try {

			   //  insert into bak.hr_test3 values(1,'name2',date('0001-01-01'));
			   String inserSql = " insert into bak.hr_test3 values(?,?,?)";
			   target_pst= con.prepareStatement(inserSql);

			   target_pst.setInt(1,2);
			   target_pst.setString(2,"namr3");

			   SimpleDateFormat sdf = new SimpleDateFormat("yyyyMMdd");
			  // String as400DateStr = sdf.format(new Date());
			   String as400Date = "20231231";
			 //  Date javaData = (Date) sdf.parse(as400Date);
			  // target_pst.setDate(3, new Date(2019-01-01));

			   Date sqlDate = Date.valueOf("2050-12-31");
			   target_pst.setDate(3, sqlDate);
			   target_pst.execute();

		   } catch (Exception e) {
			   e.printStackTrace();
		   }
	   }


	public static Connection makeAs400Connection(String ip,int port,String dataBaseName,String user,String pass) throws Exception {

		Connection conn = null;
		DriverManager.registerDriver(new AS400JDBCDriver());
		String url = "jdbc:as400://"+ip+":"+port+"/"+dataBaseName;
		String source_url = null;
		String driName = "com.ibm.as400.access.AS400JDBCConnection";
		if(source_url!=null && !source_url.equals("")){
			Class.forName(driName);//指定连接类型
			conn = DriverManager.getConnection(source_url,user,pass);
			logger.info("获取AS400数据库连接成功！！");
		}else{
			logger.debug(url);
			Class.forName(driName);//指定连接类型
			conn = DriverManager.getConnection(url, user, pass);//获取连接
			logger.info("获取AS400数据库连接成功！！");
		}
		return conn;


	}
}
