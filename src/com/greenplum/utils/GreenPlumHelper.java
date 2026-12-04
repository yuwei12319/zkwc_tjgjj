package com.greenplum.utils;

import java.io.File;
import java.io.IOException;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;

import org.apache.commons.lang.StringUtils;
import org.apache.log4j.Logger;

import com.zhhr.util.ParamUtil;

/**
 * @author lgw
 * @date 2017-2-8 上午09:00:46 GreenPlum 获取创建表SQL语句
 */
public class GreenPlumHelper {

	private static Logger logger = Logger.getLogger(GreenPlumHelper.class);

	/**
	 * 方式一: 通过DatabaseMetaData获取表的信息
	 * 
	 * @date 2017-2-8 下午01:50:57
	 * @param srcCon
	 * @param sourceOwner
	 * @param srcTableName
	 * @param targetOwner
	 * @param tgtTableName
	 * @return
	 * @String
	 */
	public static String getCreateSqlByDatabaseMetaData(Connection srcCon,
			String sourceOwner, String srcTableName, String targetOwner,
			String tgtTableName) {
		String createTableSql = "";// 建表语句
		logger.info(targetOwner + "." + tgtTableName + "获取建表语句开始::");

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
		/* 获取表的描述信息 */
		String sql2 = "select  COALESCE(description,'') as comment from pg_description where objoid='\""
				+ sourceOwner
				+ "\".\""
				+ srcTableName
				+ "\"'::regclass and objsubid=0";
		/* 获取列的注释信息 */
		// String sql3 ="select b.attname as columnname,
		// COALESCE(a.description,'') as comment from pg_catalog.pg_description
		// a,pg_catalog.pg_attribute b "+
		// " where objoid='"+srcTableName+"'::regclass and a.objoid=b.attrelid
		// and a.objsubid=b.attnum";
		/* 获取表的分布键 */
		String sql4 = "select a.attrnums[i.i],b.attname,a.localoid::regclass from gp_distribution_policy a,(select generate_series(1,10))i(i),"
				+ " pg_attribute b where a.attrnums[i.i] is not null and a.localoid=b.attrelid and a.attrnums[i.i]=b.attnum and a.localoid='\""
				+ sourceOwner
				+ "\".\""
				+ srcTableName
				+ "\"'::regclass order by i.i";
		strBuf.append("CREATE TABLE  \"").append(targetOwner).append("\".\"")
				.append(tgtTableName).append("\" (").toString();
		try {
			st = srcCon.createStatement();
			rst = st.executeQuery(sql);
			metaData = srcCon.getMetaData();
			rsmetaData = rst.getMetaData();
			int count = rsmetaData.getColumnCount();
			// 获取表的分布键
			logger.info(sourceOwner + "." + srcTableName + "GP获取表的分布键SQL:"
					+ sql4);
			rst = st.executeQuery(sql4);
			String attname = ""; // 分布键
			StringBuilder stb = new StringBuilder();
			while (rst != null && rst.next()) {
				String s = rst.getString("attname");
				stb.append(s + ",").toString();
			}
			// 获取表注释
			logger.info(sourceOwner + "." + srcTableName + "GP获取表的描述信息SQL:"
					+ sql2);
			rst = st.executeQuery(sql2);
			while (rst != null && rst.next()) {
				remarks = rst.getString("comment"); // 描述表的注释
				if (remarks != null && !"".equals(remarks)) {
					strComment.append("Comment on table \"" + targetOwner
							+ "\".\"" + tgtTableName + "\" is '"
							+ remarks.replace("'", "''").replace(";", "；")
							+ "';\r\n");
				}
			}
			for (int i = 1; i <= count; i++) {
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
					isAutoIncrement = rs.getString("IS_AUTOINCREMENT");// 列是否为自增
					isNullable = rs.getString("IS_NULLABLE"); // 列是否包括null
					charOctetLength = rs.getInt("CHAR_OCTET_LENGTH");// 对于
																		// char
																		// 类型，该长度是列中的最大字节数
					columnDef = rs.getString("COLUMN_DEF");// 该列的默认值
					// 字段区分大小写
					if (remarks != null && !"".equals(remarks)) {
						strComment.append("Comment on column \"" + targetOwner
								+ "\".\"" + tgtTableName + "\".\"" + columnName
								+ "\" is '"
								+ remarks.replace("'", "''").replace(";", "；")
								+ "';\r\n");
					}

					// columnName = "\""+columnName+"\"";
					if ("int2".equalsIgnoreCase(columnTypeName.trim())
							|| "int4".equalsIgnoreCase(columnTypeName.trim())
							|| "int8".equalsIgnoreCase(columnTypeName.trim())
							|| "float4".equalsIgnoreCase(columnTypeName.trim())
							|| "float8".equalsIgnoreCase(columnTypeName.trim())
							|| "TIME".equalsIgnoreCase(columnTypeName.trim())
							|| "TIMESTAMP".equalsIgnoreCase(columnTypeName
									.trim())
							|| "DATE".equalsIgnoreCase(columnTypeName.trim())
							|| "text".equalsIgnoreCase(columnTypeName.trim())) {

						strBuf.append(columnName + " " + columnTypeName.trim());

					} else if ("DECIMAL"
							.equalsIgnoreCase(columnTypeName.trim())
							|| "NUMERIC"
									.equalsIgnoreCase(columnTypeName.trim())) {
						if (Long.parseLong(colLength) > 0
								&& Long.parseLong(colLength) < 1000) {
							strBuf.append(columnName + " "
									+ columnTypeName.trim() + "(" + colLength
									+ "," + decimalDigits + ")");
						} else {
							strBuf.append(columnName + " "
									+ columnTypeName.trim());
						}

					} else if ("bool".equalsIgnoreCase(columnTypeName.trim())) {
						columnTypeName = "BOOLEAN";
						strBuf.append(columnName + " " + columnTypeName.trim());
					} else if ("varbit".equalsIgnoreCase(columnTypeName.trim())) {
						columnTypeName = "BIT VARYING";
						strBuf.append(columnName + " " + columnTypeName.trim()
								+ "(" + colLength + ")");
					} else if ("bpchar".equalsIgnoreCase(columnTypeName.trim())) {
						columnTypeName = "CHARACTER";
						strBuf.append(columnName + " " + columnTypeName.trim()
								+ "(" + colLength + ")");
					} else if ("varchar"
							.equalsIgnoreCase(columnTypeName.trim())) {
						columnTypeName = "CHARACTER VARYING";
						strBuf.append(columnName + " " + columnTypeName.trim()
								+ "(" + colLength + ")");
					} else if ("bytea".equalsIgnoreCase(columnTypeName.trim())
							&& charOctetLength == 2147483647) {
						strBuf.append(columnName + " " + columnTypeName.trim());
					} else if ("serial".equalsIgnoreCase(columnTypeName.trim())
							|| "serial4"
									.equalsIgnoreCase(columnTypeName.trim())
							|| "bigserial".equalsIgnoreCase(columnTypeName
									.trim())
							|| "serial8"
									.equalsIgnoreCase(columnTypeName.trim())) {
						strBuf.append(columnName + " " + columnTypeName.trim());
					} else {
						strBuf.append(columnName + " " + columnTypeName.trim()
								+ "(" + colLength + ")");
					}
					if ("serial".equalsIgnoreCase(columnTypeName.trim())
							|| "serial4"
									.equalsIgnoreCase(columnTypeName.trim())
							|| "bigserial".equalsIgnoreCase(columnTypeName
									.trim())
							|| "serial8"
									.equalsIgnoreCase(columnTypeName.trim())) {
						strBuf.append(",");
					} else {
						if ("0".equalsIgnoreCase(nullable)) {

							if (columnDef != null) {
								strBuf.append(" DEFAULT " + columnDef);
							}
							strBuf.append(" NOT NULL ");
							strBuf.append(",");
						} else {
							if (columnDef != null) {
								strBuf.append(" DEFAULT " + columnDef);
							}
							strBuf.append(",");
						}
					}
				}
			}
			strBuf.append(")");
			createTableSql = strBuf.toString().replace(",)", ")");

			logger.info("建表语句:::createTableSql==:" + createTableSql
					+ "||stb==:" + stb);

			if (stb.toString().indexOf(",") >= 0) {

				attname = stb.toString().substring(0,
						stb.toString().lastIndexOf(","));
				// System.out.println(attname);
				createTableSql = createTableSql.trim() + "\r\n"
						+ "distributed by (" + attname + ")";
			}

			/* 判断是否为分区表sql count为1则是分区表 */
			String countSql = "select count(1) from pg_partition where parrelid='\""
					+ sourceOwner + "\".\"" + srcTableName + "\"'::regclass";
			/* 查询分区键 */
			String style_codeSql = "select attname as columnname,parkind from pg_attribute a,pg_partition b where a.attnum = b.paratts[0] and b.parrelid = a.attrelid and a.attrelid= '\""
					+ sourceOwner + "\".\"" + srcTableName + "\"'::regclass";
			/* 查询分区边界 */
			String partitionSql = "SELECT pp.parrelid::regclass,pr1.parchildrelid::regclass,pr1.parname,"
					+ " CASE "
					+ "WHEN pp.parkind = 'h'::\"char\" THEN 'hash'::text "
					+ "WHEN pp.parkind = 'r'::\"char\" THEN 'range'::text "
					+ "WHEN pp.parkind = 'l'::\"char\" THEN 'list'::text "
					+ "ELSE NULL::text "
					+ " END AS partitiontype,"
					+ " pg_get_partition_rule_def(pr1.oid, true) AS partitionboundary "
					+ " FROM  pg_partition pp, pg_partition_rule pr1 "
					+ "WHERE pp.paristemplate = false AND pp.parrelid = '\""
					+ sourceOwner
					+ "\".\""
					+ srcTableName
					+ "\"'::regclass AND pr1.paroid = pp.oid "
					+ "order by pr1.parname";
			// 判断是否是分区表

			logger.info(targetOwner + "." + tgtTableName
					+ "判断是否是分区表partition_countSql:" + countSql);

			rst = st.executeQuery(countSql);
			int row = 0;
			while (rst != null && rst.next()) {
				row = rst.getInt(1);
			}
			if (row == 1) { // 分区表
				logger.info(targetOwner + "." + tgtTableName
						+ "查询分区键style_codeSql:" + style_codeSql);
				rst = st.executeQuery(style_codeSql);
				String partitionkey = null;
				String parkind = "";
				while (rst != null && rst.next()) {
					partitionkey = rst.getString("columnname");
					parkind = rst.getString("parkind");// 表示分区类型（range 或者 list）
				}
				StringBuilder builder = new StringBuilder(createTableSql
						+ "\r\n");

				if ("r".equals(parkind.trim())) {
					builder.append("partition by range (" + partitionkey
							+ ")\r\n(");
				} else if ("l".equals(parkind.trim())) {
					builder.append("partition by LIST (" + partitionkey
							+ ")\r\n(");
				}

				logger.info(targetOwner + "." + tgtTableName
						+ "查询分区边界partitionSql:" + partitionSql);

				rst = st.executeQuery(partitionSql);
				while (rst != null && rst.next()) {
					String parname = rst.getString("parname"); // 数据分区名称
					String partitionboundary = rst
							.getString("partitionboundary"); // 数据分区边界
					builder.append(partitionboundary + ",\r\n");
				}
				createTableSql = builder.toString().substring(0,
						builder.toString().lastIndexOf(","));
				createTableSql = createTableSql + ")";
			}
			if (strComment.length() > 0 && !"".equals(strComment.toString())) {
				createTableSql = createTableSql + ";\r\n"
						+ strComment.toString();
			}
			return createTableSql;
		} catch (Exception e) {
			// TODO: handle exception

			logger.error(targetOwner + "." + tgtTableName + "GP获取建表语句异常:"
					+ e.getLocalizedMessage());
			logger.info(targetOwner + "." + tgtTableName
					+ "最终返回建表语句createTableSql:" + createTableSql);
			e.printStackTrace();
			return createTableSql;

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
	/**
	 * 方式二: 通过源表在数据库信息获取创建目标sql
	 * @author zcy
	 * @date 2017-5-8
	 * @param srcCon
	 * @param sourceOwner
	 * @param srcTableName
	 * @param targetOwner
	 * @param tgtTableName
	 * @return createSQL
	 */
	public static String getCreateSqlBySourceTable_ddl(Connection srcCon,
			String sourceOwner, String srcTableName, String targetOwner,
			String tgtTableName) {
		//TODO 方式二: 通过源表在数据库信息获取创建目标sql
		// logger.info(targetOwner+"."+tgtTableName+"获取建表语句::");
		
		String create_sql = "";

		Statement st = null;
		Statement st_v_par_parent = null;
		Statement st_v_par_info = null;
		Statement st_table_comment = null;
		Statement st_column_comment = null;

		ResultSet rs = null;
		ResultSet rs_v_par_parent = null;
		ResultSet rs_v_par_info = null;
		ResultSet rs_table_comment = null;
		ResultSet rs_column_comment = null;

		// 定义变量
		String table_oid = "";
		String rv_reloptions = null;
		String rv_relkind = "";
		String columns = "";
		String distributed_key = "";
		
		String table_kind = "";

		try {
			st = srcCon.createStatement();
			st_v_par_parent = srcCon.createStatement();
			st_v_par_info = srcCon.createStatement();
			st_table_comment = srcCon.createStatement();
			st_column_comment = srcCon.createStatement();

			// 1.get table oid
			String sql_oid = " select oid,reloptions,relkind from pg_class where oid='\""
					+ sourceOwner + "\".\"" + srcTableName + "\"'::regclass";
			// logger.info("获取表的oid sql="+sql_oid);
			rs = st.executeQuery(sql_oid);
			if (rs != null && rs.next()) {
				table_oid = rs.getString("oid");
				rv_reloptions = rs.getString("reloptions");
				rv_relkind = rs.getString("relkind");
			}
			if (rv_relkind.equals("r")) {
				table_kind = "table";
			} else if (rv_relkind.equals("v")) {
				table_kind = "view";
				logger.info(srcTableName + "是视图，不能得到创建sql,来做数据脱敏！");
				return "";
			} else {
				logger.info(srcTableName + "不是表，也不是视图，不能得到创建sql！");
				return "";
			}

			// 2.get column name and column type
			String columns_sql = "SELECT a.attname, pg_catalog.format_type(a.atttypid,a.atttypmod),"
					+ "(select substring(pg_catalog.pg_get_expr(d.adbin,d.adrelid) for 128) "
					+ "from pg_catalog.pg_attrdef d where d.adrelid = a.attrelid and d.adnum = a.attnum and a.atthasdef) as default,"
					+ "a.attnotnull as isnull from pg_catalog.pg_attribute a "
					+ " where a.attrelid = '"
					+ table_oid
					+ "' and a.attnum >0 and not a.attisdropped "
					+ " order by a.attnum";
			rs = st.executeQuery(columns_sql);
			//logger.info(targetOwner + "." + tgtTableName + "获取列sql="
			//		+ columns_sql);
			while (null != rs && rs.next()) {
				String attname = "\""+rs.getString("attname")+"\"";
				String format_type = rs.getString("format_type");
				columns += (attname + " " + format_type + ",");
			}
			columns = columns.substring(0, columns.length() - 1);

			// 3. get distributed key
			String get_table_distribution1 = " select attrnums from pg_catalog.gp_distribution_policy t where localoid ='"
					+ table_oid + "' ";
			rs = st.executeQuery(get_table_distribution1);
			String rv_distribution1 = null;
			if (null != rs && rs.next()) {
				rv_distribution1 = rs.getString("attrnums");
			}

			if (null != rv_distribution1) {
				String rv_distribution1_temp = StringUtils.strip(
						rv_distribution1, "{");
				rv_distribution1_temp = StringUtils.strip(
						rv_distribution1_temp, "}");
				rv_distribution1_temp = StringUtils.strip(
						rv_distribution1_temp, "[");
				rv_distribution1_temp = StringUtils.strip(
						rv_distribution1_temp, "]");
				String get_table_distribution2 = "select attname from pg_attribute where attrelid='"
						+ table_oid
						+ "' and attnum in("
						+ rv_distribution1_temp + ")";
				//logger.info("get_table_distribution2="
				//		+ get_table_distribution2);
				rs = st.executeQuery(get_table_distribution2);
				while (null != rs && rs.next()) {
					distributed_key += "\""+rs.getString("attname") + "\",";
				}
				if (!"".equals(distributed_key)) {
					distributed_key = StringUtils.strip(distributed_key, ",");
				}
			}

			// 4.get partition info
			String get_parinfo1 = "select attname as columnname from pg_attribute "
					+ "where attnum in(select paratts[0] from pg_partition where parrelid='" 
					+ table_oid + "') and attrelid='" + table_oid + "'";
			String get_parinfo2 = "select pp.parrelid,pr1.parchildrelid,"
					+ "CASE WHEN pp.parkind ='h'::\"char\" THEN 'hash'::text "
					+ "WHEN pp.parkind = 'r'::\"char\" THEN 'range'::text "
					+ "WHEN pp.parkind = 'l'::\"char\" THEN 'list'::text "
					+ "ELSE NULL::text "
					+ "END AS partitiontype,"
					+ "pg_get_partition_rule_def(pr1.oid,true) AS partitionboundary "
					+ "FROM pg_partition pp, pg_partition_rule pr1 "
					+ " WHERE pp.paristemplate = false AND pp.parrelid ='"
					+ table_oid + "' AND pr1.paroid= pp.oid "
					+ " order by pr1.parname";
			rs_v_par_parent = st_v_par_parent.executeQuery(get_parinfo1);
			rs_v_par_info = st_v_par_info.executeQuery(get_parinfo2);

			// 5. get comment
			String get_table_comment = "select COALESCE (description,'') " +
					"as comment from pg_description where objoid='"
					+ table_oid + "' and objsubid=0";
			String get_column_comment = "select b.attname,COALESCE(a.description,'') as comment "
					+ "from pg_catalog.pg_description a,pg_catalog.pg_attribute b where objoid='"
					+ table_oid
					+ "' and a.objoid=b.attrelid and a.objsubid=b.attnum";

			rs_table_comment = st_table_comment.executeQuery(get_table_comment);
			rs_column_comment = st_column_comment
					.executeQuery(get_column_comment);

			// TODO 6.组装建表语句
			create_sql = "create table " + targetOwner + "." + tgtTableName
					+ "" + "( \n"
			        //columns 
			        + columns + ") \n";
			    //with
			     if(null!=rv_reloptions)  {
			    	 //
			    	 //+")\n"
			    	 String rv_reloptions_temp = StringUtils.strip(rv_reloptions,
			    			 "{");
			    	 rv_reloptions_temp = StringUtils.strip(rv_reloptions_temp,"}");
			    	 rv_reloptions_temp = StringUtils.strip(rv_reloptions_temp,"[");
			    	 rv_reloptions_temp = StringUtils.strip(rv_reloptions_temp,"]");
			    	 rv_reloptions_temp = rv_reloptions_temp.replace("\'", "");
			    	 create_sql += "with("+ rv_reloptions_temp + ") \n";
			     }
			     //distributed
			     if(!"".equals(distributed_key)){
			    	 create_sql += "Distributed by ("+ distributed_key+") \n";
			     }else if(null != rv_distribution1){
			    	 create_sql += "Distributed randomly \n";
			     }else{
			    	 create_sql += "Distributed randomly \n"; 
			     }
			     
			     //partition
                 if(null != rs_v_par_parent && rs_v_par_parent.next()){
                	 String partitiontype ="";
                	 boolean flag = true;
                	 String par_info_temp = "";
                	 String columnname = rs_v_par_parent.getString("columnname");
                	 while (null != rs_v_par_info && rs_v_par_info.next()){
                		 if(flag){
                			 partitiontype = rs_v_par_info
                			       .getString("partitiontype");
                			 flag = false;
                		 }
                	// 源表表空间 TABLESPACE
                	// par_info_temp ++
                	//
                	//
                	String partitionboundary = rs_v_par_info
                		.getString("partitionboundary");
                	if(null!= partitionboundary
                		   && partitionboundary.indexOf("TABLESPACE")!=-1){
                			  partitionboundary = partitionboundary.split(
                					  "TABLESPACE",-1)[0].toString();
                		   }
                	     par_info_temp += partitionboundary + ",\n";
                	 }
                	 create_sql += "\nPARTITION BY " + partitiontype +"(\""
                	            + columnname +"\")\n(\n";
                	 par_info_temp = StringUtils.strip(par_info_temp,",\n");
                	 create_sql += par_info_temp;
                	 // create_sql+= "\n)";
                	 create_sql +="\n);\n";
                 }
                 else{
                	 //防止没有分区键报错
                	 create_sql +=";\n";
                 }
                 //comment
                 while(null!= rs_table_comment && rs_table_comment.next()){
                	 String comment = rs_table_comment.getString("comment");
                	 if(null != comment && !"".equals(comment.trim())){
                		 comment = "Comment on table "
                			 + targetOwner+"."+srcTableName+" is '"
                			 + comment.replace("'", "＇").replace(";", "；")+"'";
                	 }
                	 create_sql += comment + ";\n";
                	 
                 }
                 while(null!= rs_column_comment && rs_column_comment.next()){
                	 String col = rs_column_comment.getString("attname");
                	 String comment = rs_column_comment.getString("comment");
                	 if(null != comment && null != col && !"".equalsIgnoreCase(col.trim())
                			 && !"".equalsIgnoreCase(comment.trim())){
                		 comment = "Comment on column "
                			 + targetOwner+"."+srcTableName+"."+col+" is '"
                			 + comment.replace("'", "＇").replace(";", "；")+"'";
                	 }
                	 create_sql += comment + ";\n";
                	 
                 }
                 //logger.info("create_sql="+create_sql);
			return create_sql;
		} catch (Exception e) {
			logger.error(targetOwner + "." + tgtTableName + "GP获取建表语句异常:"
					+ e.getMessage());
			logger.info(targetOwner + "."+tgtTableName
					+"最终返回建表语句createTableSql:"+ create_sql);
			e.printStackTrace();
			return create_sql;
			
		} finally {
			try {
				if(null != rs)
					rs.close();
				if(null != rs_v_par_parent)
					rs_v_par_parent.close();
				if(null != rs_v_par_info)
					rs_v_par_info.close();
				if(null != rs_table_comment)
					rs_table_comment.close();
				if(null != rs_column_comment)
					rs_column_comment.close();

				if(null!= st)
					st.close();
				if(null!= st_v_par_parent)
					st_v_par_parent.close();
				if(null!= st_v_par_info)
					st_v_par_info.close();
				if(null!= st_table_comment)
					st_table_comment.close();
				if(null!= st_column_comment)
					st_column_comment.close();
				
			} catch (Exception e2) {
				e2.printStackTrace();
			}
		}
	}

	
	
	
	/**
	 * 通过源表在数据库信息获取分区表创建目标sql
	 * @author zcy
	 * @date 2017-5-8
	 * @param srcCon
	 * @param sourceOwner
	 * @param srcTableName
	 * @param targetOwner
	 * @return createSQL
	 */
	public static String getPartTableCreateSqlBySourceTable_ddl(Connection srcCon,
			String sourceOwner, String srcPartTableName, String targetOwner) {
		//TODO 通过源表在数据库信息获取分区表创建目标sql
		// logger.info(targetOwner+"."+tgtTableName+"获取建表语句::");
		
		String alert_sql = "";

		Statement st = null;
		Statement st_v_par_parent = null;
		Statement st_v_par_info = null;
		Statement st_table_comment = null;
		Statement st_column_comment = null;

		ResultSet rs = null;
		ResultSet rs_v_par_parent = null;
		ResultSet rs_v_par_info = null;
		ResultSet rs_table_comment = null;
		ResultSet rs_column_comment = null;

		// 定义变量
		String parent_table_oid = "";
		String part_table_oid="";
		
		String rv_reloptions = null;
		String rv_relkind = "";
		String columns = "";
		String distributed_key = "";
		
		String table_kind = "";

		try {
			st = srcCon.createStatement();
			st_v_par_parent = srcCon.createStatement();
			st_v_par_info = srcCon.createStatement();
			st_table_comment = srcCon.createStatement();
			st_column_comment = srcCon.createStatement();


			
			// 1.得到分区表oid和主表表名
			String complete_parent_table_name_="";
			String parent_table_name="";
			String part_sql = "select pr1.parchildrelid ,pp.parrelid::regclass tablename from pg_partition pp, pg_partition_rule pr1 " +
					"where pp.paristemplate = false and pr1.paroid= pp.oid and pr1.parchildrelid ='\""
					+ sourceOwner + "\".\"" + srcPartTableName + "\"'::regclass"; 
			//logger.info("part_sql="+part_sql);
			ResultSet rs_table_name = st.executeQuery(part_sql);
			if (null != rs_table_name && rs_table_name.next()) {
				parent_table_name = rs_table_name.getString("tablename");
				part_table_oid = rs_table_name.getString("parchildrelid");
			}
			if(parent_table_name.indexOf(".")==-1){
				complete_parent_table_name_ = targetOwner+"."+parent_table_name;
			}
			else{
				complete_parent_table_name_ = targetOwner + "."+parent_table_name.split("\\.")[1].toString();
			}
			
			//System.out.println("complete_table_name="+complete_table_name);
			
			// 2.get parent table oid and orther message
			String sql_oid = " select oid,reloptions,relkind from pg_class where oid='"+ parent_table_name + "'::regclass";
			logger.info("获取表的oid sql="+sql_oid);
			rs = st.executeQuery(sql_oid);
			if (rs != null && rs.next()) {
				parent_table_oid = rs.getString("oid");
				rv_reloptions = rs.getString("reloptions");
				rv_relkind = rs.getString("relkind");
			}
			if (rv_relkind.equals("r")) {
				table_kind = "table";
			} else if (rv_relkind.equals("v")) {
				table_kind = "view";
				logger.info(srcPartTableName + "是视图，不能得到创建sql,来做数据脱敏！");
				return "";
			} else {
				logger.info(srcPartTableName + "不是表，也不是视图，不能得到创建sql！");
				return "";
			}
			

			// 3.get partition info
			String get_parinfo1 = "select attname as columnname from pg_attribute "
					+ "where attnum in(select paratts[0] from pg_partition where parrelid='" 
					+ parent_table_oid + "') and attrelid='" + parent_table_oid + "'";
			String get_parinfo2 = "select pp.parrelid,pr1.parchildrelid,"
					+ "CASE WHEN pp.parkind ='h'::\"char\" THEN 'hash'::text "
					+ "WHEN pp.parkind = 'r'::\"char\" THEN 'range'::text "
					+ "WHEN pp.parkind = 'l'::\"char\" THEN 'list'::text "
					+ "ELSE NULL::text "
					+ "END AS partitiontype,"
					+ "pg_get_partition_rule_def(pr1.oid,true) AS partitionboundary "
					+ "FROM pg_partition pp, pg_partition_rule pr1 "
					+ " WHERE pp.paristemplate = false AND pp.parrelid ='"
					+ parent_table_oid + "' and pr1.parchildrelid='"+part_table_oid+"' AND pr1.paroid= pp.oid "
					+ " order by pr1.parname";
			rs_v_par_parent = st_v_par_parent.executeQuery(get_parinfo1);
			rs_v_par_info = st_v_par_info.executeQuery(get_parinfo2);


			// TODO 5.组装alert语句
			alert_sql = "alter table " + complete_parent_table_name_ + " add " ;
			     
			     //partition
                 if(null != rs_v_par_parent && rs_v_par_parent.next()){
                	 String partitiontype ="";
                	 boolean flag = true;
                	 String par_info_temp = "";
                	 String columnname = rs_v_par_parent.getString("columnname");
                	 while (null != rs_v_par_info && rs_v_par_info.next()){
                		 if(flag){
                			 partitiontype = rs_v_par_info
                			       .getString("partitiontype");
                			 flag = false;
                		 }
                	// 源表表空间 TABLESPACE
                	// par_info_temp ++

                	String partitionboundary = rs_v_par_info
                		.getString("partitionboundary");
                	if(null!= partitionboundary
                		   && partitionboundary.indexOf("TABLESPACE")!=-1){
                			  partitionboundary = partitionboundary.split(
                					  "TABLESPACE",-1)[0].toString();
                		   }
                	     par_info_temp += partitionboundary + ",\n";
                	 }
                	 par_info_temp = StringUtils.strip(par_info_temp,",\n");
                	 alert_sql += par_info_temp;
                	 // create_sql+= "\n)";
                	 alert_sql +="\n";
                 }

                 alert_sql +=";\n";
 			    
                 
                 
                 //logger.info("create_sql="+create_sql);
			return alert_sql;
		} catch (Exception e) {
			logger.error(targetOwner + "." + srcPartTableName + "GP获取建表语句异常:"
					+ e.getMessage());
			logger.info(targetOwner + "."+srcPartTableName
					+"最终返回建表语句alert_sql:"+ alert_sql);
			e.printStackTrace();
			return alert_sql;
			
		} finally {
			try {
				if(null != rs)
					rs.close();
				if(null != rs_v_par_parent)
					rs_v_par_parent.close();
				if(null != rs_v_par_info)
					rs_v_par_info.close();
				if(null != rs_table_comment)
					rs_table_comment.close();
				if(null != rs_column_comment)
					rs_column_comment.close();

				if(null!= st)
					st.close();
				if(null!= st_v_par_parent)
					st_v_par_parent.close();
				if(null!= st_v_par_info)
					st_v_par_info.close();
				if(null!= st_table_comment)
					st_table_comment.close();
				if(null!= st_column_comment)
					st_column_comment.close();
				
			} catch (Exception e2) {
				e2.printStackTrace();
			}
		}
	}
	//判断表是否存在
	public static boolean checkTableExist(Connection targetConn,
			String targetTableOwner,String targetTableName) throws SQLException {
		
		boolean flag = false;
		Statement st_target_create = targetConn.createStatement();
		String check_target_table = "select count(1) num from pg_stat_user_tables where schemaname='"
				+ targetTableOwner
				+ "' and relname='"
				+ targetTableName + "'";
		ResultSet rs_check = st_target_create.executeQuery(check_target_table);
		if (null != rs_check && rs_check.next() && (rs_check.getInt("num") > 0)) {
			flag = true;

		} else {
			flag= false;
		}

		rs_check.close();
		st_target_create.close();
		return flag;
	}
	/* 测试方法 */
	public static void main(String[] args) {
		try {
			System.out.println("正在连接数据库..........");
			Class.forName("org.postgresql.Driver"); // 加载postgresql驱动程序类
			String url = "jdbc:postgresql://172.16.1.233:5432/test"; // url为连接字符串
			String user = "gpadmin"; // 数据库用户名
			String pwd = "gpadmin"; // 数据库密码
			Connection conn = (Connection) DriverManager.getConnection(url,
					user, pwd);
			
			//System.out.println("checkTableExist="+checkTableExist(conn,"test","tb1_1_prt_p201408"));
			
			System.out.println("数据库连接成功！！！");
//			String s = getPartTableCreateSqlBySourceTable_ddl(conn, "public", "tb1_1_prt_p201208","test");
			
			String s = getPartTableCreateSqlBySourceTable_ddl(conn, "test", "compress_tbl_1_prt_p201408","public");
			System.out.println(s);

		} catch (Exception e) {
			System.out.println(e.getMessage());
			// e.printStackTrace();
			System.out.println("数据库连接失败! ! !");
		}
	}
	
	/**
	 * 删除本地文件夹
	 * @param path
	 */
	public static void deleteLocalFileByPath(String path) {
		// 删除本地文件夹
		File f = new File(path);
		if (f.exists()) {
			//f.delete();//但是如果是一个非空目录的话，就无法成功删除		
			String[] cmd = new String[] { "/bin/sh", "-c", "rm -rf "+path }; 
			try{
				//Process process = Runtime.getRuntime().exec(cmd);
				Runtime.getRuntime().exec(cmd);
				logger.info("删除本地文件"+path+"完成!");
			}catch(IOException e){
			    e.printStackTrace();
			}
		}
	}
	/**
	 * gp落文件前检查文件夹剩余空间
	 * @return
	 */
	public void checkDirectoryFreeSize(){
		String GP_SOURCE_FILE_PATH = ParamUtil.getParamValue("GP_SOURCE_FILE_PATH");
		File file = new File(GP_SOURCE_FILE_PATH);
		while (true) {
			String GP_CHECK_LAND_DIRECTORY_FREESIZE = ParamUtil.getParamValue("GP_CHECK_LAND_DIRECTORY_FREESIZE");
			String GP_LAND_DIRECTORY_FREESIZE = ParamUtil.getParamValue("GP_LAND_DIRECTORY_FREESIZE");// 单位为g
			long g_freesize = Long.parseLong(GP_LAND_DIRECTORY_FREESIZE);
			try {
				long freeSpace = file.getFreeSpace();
				long b_freesize = g_freesize * 1024 * 1024 * 1024;
				//logger.info("== freeSpace="+freeSpace+",g_freesize="+g_freesize+",b_freesize="+b_freesize);
				if (b_freesize > freeSpace && "enable".equalsIgnoreCase(GP_CHECK_LAND_DIRECTORY_FREESIZE)) {
					logger.info("剩余空间"+(freeSpace/1024/1024/1024.0)+"G,不到"+g_freesize+"G,落文件线程休眠60s");
					Thread.sleep(60 * 1000); // 休眠60s
				} else {
					break;
				}

			} catch (InterruptedException e) {
				e.printStackTrace();
			}
		}
    }
}
