/**
 * 
 */
package com.db2dpf.utils;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;

import org.apache.log4j.Logger;

import com.core.utils.ConnectionBroker;
import com.core.utils.DBUtils;
import com.core.utils.Helper;
import com.core.utils.StringEncrypter;
import com.zhhr.dao.SourceTargetDefMapper;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.TableColumnsTask;
import com.zhhr.entity.TableTask;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.SpringUtil;

/**
 *  Db2获取创建表SQL语句
 */
public class Db2DpfHelper {
	
	
	
	private static Logger logger = Logger.getLogger(Db2DpfHelper.class);
	

	/**
	 *  方式一 获取DB2创建表SQL语句
	 */
	/**
	 *  DB2与java.sql.Types的对应 
	 *
	 *	bigint                            bigint			-5
   	 *	blob                              blob				2004
   	 *	character,graphic                 char				1
   	 *	clob                              clob				2005
   	 *	date                              date				91
   	 *	decimal                           decimal			3
   	 *	double                            double			8
     *	integer                           integer			4
     *	longvargraphic                    longvarchar		-1
     *	longvarchar
	 *	real                              real				7
 	 *	smallint                          smallint			5
 	 *	time                              time				92
 	 *	timestamp                         timestamp			93
 	 *	vargraphic                        varchar			12
 	 *	varchar
	 * */
	public static String getCreateTableSqlByDatebase(Connection srcCon,String sourceOwner,String srcTableName, String targetOwner,String tgtTableName,int dataLength){
		
		StringBuilder strBuf = new StringBuilder();
	    Statement st = null;
	    ResultSet rst = null;
	    ResultSetMetaData metaData = null;
		String sql = "select * from \""+sourceOwner+"\".\""+srcTableName+"\"  where 1=2";
		try {
			strBuf.append("CREATE TABLE  ").append(targetOwner).append(".\"").append(tgtTableName).append("\"(").toString();
			st = srcCon.createStatement();
			rst = st.executeQuery(sql);
			metaData = rst.getMetaData();
			int count = metaData.getColumnCount(); 
			for(int i=1;i<=metaData.getColumnCount();i++){
				String columnName = metaData.getColumnName(i); //获取指定列的列名称
				String columnTypeName = metaData.getColumnTypeName(i); //返回指定列的数据类型在数据源中的名称。它的返回值是一个String对象；
				int columnNum = metaData.getColumnType(i); //返回 java.sql.Types 的 SQL 类型 
				String columnType = getDb2Type(columnNum).toUpperCase();
				strBuf.append(columnName + " " + columnType + "("
						+ dataLength + "),");
			}
			strBuf.append(")");
			String createTableSql = strBuf.toString().replace(",)", ")");
			return createTableSql;
		} catch (Exception e) {
			// TODO: handle exception
			e.printStackTrace();
			return null;
		}finally{
			try {
				if(st != null)
					st.close();
				if(rst != null)
					rst.close();
			} catch (Exception e2) {
				// TODO: handle exception
				e2.printStackTrace();
			}
			
		}
	}
	
	/**
	 *  方式二 获取DB2创建表SQL语句
	 *  源库和目标库都是DB2
	 */
	public static String getCreateTableSqlBySyscolumn(Connection srcCon,String sourceOwner,String srcTableName, String targetOwner,String tgtTableName){

		StringBuilder strBuf = new StringBuilder();
	    Statement st = null;
	    ResultSet rst = null;
	    ResultSetMetaData metaData = null;
	    try {
	    	strBuf.append("CREATE TABLE  ").append(targetOwner).append(".\"").append(tgtTableName).append("\"(").toString();
	    	String sql = "select * from SYSIBM.SYSCOLUMNS where TBCREATOR = '"+sourceOwner+"' and TBNAME = '"+srcTableName+"' order by COLNO";
			st = srcCon.createStatement();
			rst = st.executeQuery(sql);
			while(rst.next()){
				String columnName = rst.getString("NAME"); //列名称
				String isNull = rst.getString("NULLS"); //是否为空
				String typeName = rst.getString("TYPENAME");//数据类型
				String longLength = rst.getString("LONGLENGTH"); //字段大小
				String scale = rst.getString("SCALE"); //小数位数
				/**
				 * BLOB,CLOB 控制是否产生事务日志
				 * NOT LOGGED COMPACT --不计入日志
				 * LOGGED --计入日志
				 */ 
				String logged = rst.getString("LOGGED");
				String compact = rst.getString("COMPACT");
				
				
				if("INTEGER".equalsIgnoreCase(typeName.trim()) || "SMALLINT".equalsIgnoreCase(typeName.trim()) ||
				   "BIGINT".equalsIgnoreCase(typeName.trim()) || "REAL".equalsIgnoreCase(typeName.trim()) ||
				   "DATE".equalsIgnoreCase(typeName.trim()) || "TIME".equalsIgnoreCase(typeName.trim()) ||
				   "TIMESTAMP".equalsIgnoreCase(typeName.trim()) ){
					strBuf.append(columnName + " " + typeName.trim() );
					
				}else if("DECIMAL".equalsIgnoreCase(typeName.trim())){
					strBuf.append(columnName + " " + typeName.trim() + "("
							+ longLength +","+scale+ ")");
				}else if(("BLOB".equalsIgnoreCase(typeName.trim()) && Integer.parseInt(longLength)==1048576) ||
					   ("CLOB".equalsIgnoreCase(typeName.trim()) && Integer.parseInt(longLength)==1048576) ||
					   ("DBCLOB".equalsIgnoreCase(typeName.trim()) && Integer.parseInt(longLength)==1048576)){
					    if("N".equalsIgnoreCase(logged.trim()) && "Y".equalsIgnoreCase(compact.trim())){
							strBuf.append(columnName + " " + typeName.trim() + "NOT LOGGED COMPACT");
						}else{
							strBuf.append(columnName + " " + typeName.trim() );
						}
				}else if("BLOB".equalsIgnoreCase(typeName.trim()) || "CLOB".equalsIgnoreCase(typeName.trim())
						|| "DBCLOB".equalsIgnoreCase(typeName.trim())){
					 long length = Long.parseLong(longLength);
					 long bytes = length / 1024 ;
					 String colLength = "";
					 if(bytes < 1024){
						 colLength = bytes+"K";
					 }else if(bytes> 1024 && bytes < 1048576){
						 bytes = length / 1024 / 1024;
						 colLength = bytes+"M";
					 }else{
						 bytes = length / 1024 / 1024 / 1024;
						 colLength = bytes+"G";
					 }
					 if("N".equalsIgnoreCase(logged.trim()) && "Y".equalsIgnoreCase(compact.trim())){
					     strBuf.append(columnName + " " + typeName.trim() + "("
									+ colLength + ")"+ " NOT LOGGED COMPACT");
					 }else{
						 strBuf.append(columnName + " " + typeName.trim() + "("
									+ colLength + ")");
					 }
				}else{
					strBuf.append(columnName + " " + typeName.trim() + "("
							+ longLength + ")");
				}
				if("N".equalsIgnoreCase(isNull)){
					strBuf.append(" NOT NULL ,");
				}else{
					strBuf.append(",");
				}
			} 
			strBuf.append(")");
			String createTableSql = strBuf.toString().replace(",)", ")");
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
			} catch (Exception e2) {
				// TODO: handle exception
				e2.printStackTrace();
			}
		}
	}
	
	/**
	 * 方式三 根据java中DatabaseMetaData获取源表中的信息,得到创建目标表的sql语句
	 */
	public static String getCreateSqlByDatabaseMetaData(Connection srcCon,String sourceOwner,String srcTableName,String targetOwner,String tgtTableName,String tgtTmpTableSpace){
		
		StringBuilder strBuf = new StringBuilder();
		StringBuilder strComment = new StringBuilder();//列字段注释
		Statement st = null;
		ResultSet rst = null;
		ResultSet rs = null;
		String strPrimarySql = "";//添加主键sql
		String strIndexSql = "";//创建索引的sql
		ResultSetMetaData rsmetaData = null;
		String colLength = ""; //列的大小
	    String decimalDigits = ""; //小数位数
	    String ordinalPosition = ""; //列的索引(从1开始)
	    String nullable = ""; //是否允许使用 NULL
	    String isAutoIncrement = ""; //列是否自增长
	    String isNullable = ""; //列是否包括null
	    int charOctetLength = 0; //对于 char 类型,该长度是列中的最大字节数
	    String columnDef = ""; //该列的默认值
	    String dataType = ""; //返回 java.sql.Types 的 SQL 类型 
	    String remarks = ""; //描述列的注释
	    String TABLE_NAME ="";//表名
		DatabaseMetaData metaData = null;
		String sql = "select * from \""+sourceOwner+"\".\""+srcTableName+"\"  where 1=2";
		String sql2 = "select * from SYSCAT.TABLES where TABSCHEMA = '"+sourceOwner+"' AND TABNAME = '"+srcTableName+"'";
		String createUniqueAndConst = ParamUtil.getParamValue("CREATE_UNIQUE_CONST");
		String sql3 = "";
		String sql4 = "";
		if("Y".equals(createUniqueAndConst)){//创建主键和索引
			//查询当前表主键的sql
			sql3 = "select k.COLNAME,k.CONSTNAME,t.type from SYSCAT.KEYCOLUSE k"
					+ " left join syscat.tabconst t on k.CONSTNAME = t.CONSTNAME"
					+ " where k.TABSCHEMA = '"+sourceOwner+"' AND k.TABNAME ='"+srcTableName+"' and t.type = 'P'";
			//sql3 = "select COLNAME,CONSTNAME from SYSCAT.KEYCOLUSE " +
			//"where TABSCHEMA = '"+sourceOwner+"' AND TABNAME ='"+srcTableName+"'";
			//查询当前表索引的sql
			sql4 = "select colnames,indname from syscat.indexes " +
			"where tabschema='"+sourceOwner+"' and tabname='"+srcTableName
			+"' and uniquerule in ('U')";
		}
		strBuf.append("CREATE TABLE  \"").append(targetOwner).append("\".\"").append(tgtTableName).append("\"(").toString();
		try {
			st = srcCon.createStatement();
			rst = st.executeQuery(sql);
			metaData = srcCon.getMetaData();
			rsmetaData = rst.getMetaData();
			int count = rsmetaData.getColumnCount();
			rst = st.executeQuery(sql2);
			while(rst != null && rst.next()){
				remarks = rst.getString("REMARKS"); //描述表的注释
				if(remarks != null && !"".equals(remarks)){
					strComment.append("Comment on table \""+targetOwner+"\".\""+tgtTableName+"\" is '"+remarks.replace(";","；").replace("'","‘")+"';\r\n");
				}
			}
			
			if("Y".equals(createUniqueAndConst)){//创建主键和索引
				//查询主键
				Map<String, String> primaryKeyMap = DBUtils.queryMap(sql3, srcCon);
				if(null != primaryKeyMap && primaryKeyMap.size()>0){
					String primaryKeys = "";
					String constName = "";
					for (Entry<String, String>  primaryKeyEntry: primaryKeyMap.entrySet()) {
						primaryKeys += "\""+primaryKeyEntry.getKey()+"\",";
						constName = primaryKeyEntry.getValue();
					}
					primaryKeys =  primaryKeys.substring(0,primaryKeys.lastIndexOf(","));
					strPrimarySql = "alter table \""+targetOwner+"\".\""+tgtTableName+"\" add CONSTRAINT " +
					constName+ " PRIMARY KEY ("+primaryKeys+")";
				}
				
				//查询索引
				Map<String, String> indexMap = DBUtils.queryMap(sql4, srcCon);
				if(null != indexMap && indexMap.size()>0){
					String colNames = "";
					String indName = "";
					for (Entry<String, String>  indexEntry: indexMap.entrySet()) {
						colNames += indexEntry.getKey().replaceFirst("\\+", "").replace("+", ",");
						indName = indexEntry.getValue();
					}
					String[] columNames = colNames.split(",",-1);
					colNames = "";
					for (String colName : columNames) {
						colNames += "\""+colName+"\",";
					}
					colNames =  colNames.substring(0,colNames.lastIndexOf(","));
					strIndexSql = "create unique index "+targetOwner+"_" +indName+
					" on \""+targetOwner+"\".\""+tgtTableName+"\"("+colNames+")";
				}
			}
			for(int i=1;i<=count;i++){
				String columnName = rsmetaData.getColumnName(i).trim(); //获取指定列的列名称
				String columnTypeName = rsmetaData.getColumnTypeName(i).trim(); //返回指定列的数据类型在数据源中的名称。它的返回值是一个String对象；
				rs = metaData.getColumns(null, sourceOwner, srcTableName, columnName);
				while(rs != null && rs.next()){
					
	TABLE_NAME = rs.getString("TABLE_NAME");
					
					if(!srcTableName.equals(TABLE_NAME)){
						continue;  //metaData.getColumns(方法是模糊取表名的，所以会出现表名不同，列名相同的两条数据，表名不同跳过
					}
					
					remarks = rs.getString("REMARKS"); //描述列的注释
					colLength = rs.getInt("COLUMN_SIZE")+""; //列的大小
					dataType = rs.getInt("DATA_TYPE")+""; //返回 java.sql.Types 的 SQL 类型
					decimalDigits = rs.getInt("DECIMAL_DIGITS")+""; //小数位数
					//ordinalPosition = rs.getInt("ORDINAL_POSITION")+""; // 列索引(从1开始)
					nullable = rs.getInt("NULLABLE")+""; //是否允许使用 NULL
					isAutoIncrement = rs.getString("IS_AUTOINCREMENT");//列是否为自增
					isNullable = rs.getString("IS_NULLABLE"); // 列是否包括null
					charOctetLength = rs.getInt("CHAR_OCTET_LENGTH");//对于 char 类型，该长度是列中的最大字节数
					columnDef = rs.getString("COLUMN_DEF");//该列的默认值
//					//字段区分大小写
//		        	String temp = columnName;
//		        	char[] cs = temp.toCharArray();
//		        	int t = 0;
//			        for (int j = 0; j < cs.length; j++) {
//			        	char c = cs[i];
//			        	if((c>'A'&&c<'Z')||(c>'0'&&c<'9')){
//			        	}else{
//			        		t++;	
//			        	}
//			        }
//			        if(t>0){
//			        	columnName ="\""+temp+"\"";
//			        }
					
					logger.info(columnName+"|colLength=:"+colLength+"charOctetLength+:"+charOctetLength);
					if(remarks != null && !"".equals(remarks)){
						strComment.append("Comment on column \""+targetOwner+"\".\""+tgtTableName+"\" .\""+columnName+"\" is '"+remarks.replace(";","；").replace("'","‘")+"';\r\n");
					}
					columnName = "\""+columnName+"\"";
					if("INTEGER".equalsIgnoreCase(columnTypeName.trim()) || "SMALLINT".equalsIgnoreCase(columnTypeName.trim()) ||
					   "BIGINT".equalsIgnoreCase(columnTypeName.trim()) || "REAL".equalsIgnoreCase(columnTypeName.trim()) ||
					   "DATE".equalsIgnoreCase(columnTypeName.trim()) || "TIME".equalsIgnoreCase(columnTypeName.trim()) ||
					   "TIMESTAMP".equalsIgnoreCase(columnTypeName.trim()) || "LONG VARCHAR".equalsIgnoreCase(columnTypeName.trim()) ||
					   "DOUBLE".equalsIgnoreCase(columnTypeName.trim()) || "XML".equalsIgnoreCase(columnTypeName.trim()) || 
					   "LONG VARCHAR FOR BIT DATA".equalsIgnoreCase(columnTypeName.trim())){
						
						strBuf.append(columnName + " " + columnTypeName.trim());
						
					}else if("DECIMAL".equalsIgnoreCase(columnTypeName.trim())){
						strBuf.append(columnName + " " + columnTypeName.trim() + "("
								+ colLength +","+decimalDigits+ ")");
					}else if(("BLOB".equalsIgnoreCase(columnTypeName.trim()) && charOctetLength==1048576) ||
						   ("CLOB".equalsIgnoreCase(columnTypeName.trim()) && charOctetLength==1048576) ||
						   ("DBCLOB".equalsIgnoreCase(columnTypeName.trim()) && charOctetLength==2097152)){
						 //blob clob dbclob 默认值处理		
						 strBuf.append(columnName + " " + columnTypeName.trim() );
					}else if("BLOB".equalsIgnoreCase(columnTypeName.trim()) || "CLOB".equalsIgnoreCase(columnTypeName.trim())
							|| "DBCLOB".equalsIgnoreCase(columnTypeName.trim())){
						 long length = Long.parseLong(colLength);
						 strBuf.append(columnName + " " + columnTypeName.trim() + "("
									+ length + ")");
					}else if("CHAR FOR BIT DATA".equalsIgnoreCase(columnTypeName.trim()) || 
							"VARCHAR FOR BIT DATA".equalsIgnoreCase(columnTypeName.trim())){
						String substring = columnTypeName.substring(0,columnTypeName.trim().indexOf("FOR BIT DATA")).trim();
						String substring1 = columnTypeName.substring(columnTypeName.trim().indexOf("FOR BIT DATA")).trim();
						
						strBuf.append(columnName + " " + substring +" ("+colLength+") " +substring1);
					}else if("GRAPHIC".equalsIgnoreCase(columnTypeName.trim()) || 
							"VARGRAPHIC".equalsIgnoreCase(columnTypeName.trim())){
						 long length = Long.parseLong(colLength);
						strBuf.append(columnName + " " + columnTypeName.trim() + "("
								+ length/2 + ")");
					}else{
						strBuf.append(columnName + " " + columnTypeName.trim() + "("
								+ colLength + ")");
					}
					
					if("0".equalsIgnoreCase(nullable)){
						
						strBuf.append(" NOT NULL ");
						if("YES".equalsIgnoreCase(isAutoIncrement)){
							strBuf.append("GENERATED ALWAYS AS IDENTITY (START WITH 1, INCREMENT BY 1, CACHE 20, NO CYCLE, NO ORDER)");
						}
						if(columnDef != null){
							strBuf.append(" WITH DEFAULT "+columnDef);
						}
						strBuf.append(",");
					}else{
						if("YES".equalsIgnoreCase(isAutoIncrement)){
							strBuf.append(" GENERATED ALWAYS AS IDENTITY (START WITH 1, INCREMENT BY 1, CACHE 20, NO CYCLE, NO ORDER)");
						}
						if(columnDef != null){
						   strBuf.append(" WITH DEFAULT "+columnDef);
					    }
						   strBuf.append(",");
					}
				} 
			}
			strBuf.append(")");
			
			
			
			
			String createTableSql = strBuf.toString().replace(",)", ")");
			
			if(null!=tgtTmpTableSpace && !tgtTmpTableSpace.trim().equals("")){
				createTableSql = createTableSql +" in "+tgtTmpTableSpace;
			}
			
			
			String countSql = "select count(1) from syscat.datapartitions t  where tabname='"+srcTableName+"' and tabschema='"+sourceOwner+"'";
			String partitionSql = "select * from syscat.datapartitions t  where tabname='"+srcTableName+"' and tabschema='"+sourceOwner+"' order by DATAPARTITIONID ASC";
			String style_codeSql = "select tabschema,tabname,datapartitionkeyseq,cast(cast(datapartitionexpression as clob(100)) as varchar(100)) partitionkey"+ 
								   " from syscat.datapartitionexpression where tabname='"+srcTableName+"' and tabschema='"+sourceOwner+"' order by 1,2 with ur";
			//判断是否是分区表
			rst = st.executeQuery(countSql);
			int row = 0;
			while(rst != null && rst.next()){
				row = rst.getInt(1);
			}
			if(row > 1){  //分区表
				rst = st.executeQuery(style_codeSql);
				String partitionkey = null;
				while(rst != null && rst.next()){
					partitionkey = rst.getString("PARTITIONKEY");
				}
				StringBuilder builder = new StringBuilder(createTableSql);
				builder.append(" partition by range ("+partitionkey+")  (");
				rst = st.executeQuery(partitionSql);
				while(rst != null && rst.next()){
					String datapartitionname =  rst.getString("DATAPARTITIONNAME"); //数据分区名称
					String lowvalue = rst.getString("LOWVALUE"); //范围最低值
					String highvalue = rst.getString("HIGHVALUE"); //范围最高值
					String lowinclusive = rst.getString("LOWINCLUSIVE"); //最低包含
					String highinclusive = rst.getString("HIGHINCLUSIVE"); //最高包含
					if("Y".equalsIgnoreCase(lowinclusive) && "Y".equalsIgnoreCase(highinclusive)){
						builder.append(" part "+datapartitionname+" starting "+lowvalue+" ending "+highvalue+",");
					}else if("N".equalsIgnoreCase(lowinclusive) && "Y".equalsIgnoreCase(highinclusive)){
						builder.append(" part "+datapartitionname+" ending "+highvalue+",");
					}else{
						builder.append(" part "+datapartitionname+" starting "+lowvalue+",");
					}
				}
				createTableSql = builder.toString();
				createTableSql = createTableSql.substring(0, createTableSql.length()-1)+")";
			}
			
			if("Y".equals(createUniqueAndConst)){//创建主键和索引
				if(strPrimarySql.length()>0 && !"".equals(strPrimarySql)){//主键sql不为空
					createTableSql = createTableSql + ";" + strPrimarySql;
				}
				if(strIndexSql.length()>0 && !"".equals(strIndexSql)){//索引sql不为空
					createTableSql = createTableSql + ";" + strIndexSql;
				}
			}
			if(strComment.length()>0 && !"".equals(strComment.toString())){
				createTableSql = createTableSql +";\r\n"+strComment.toString();
			}
			return createTableSql.replace("LONG VARGRAPHIC(32700)", "LONG VARGRAPHIC");
		} catch (Exception e) {
			// TODO: handle exception
			logger.error("sql==:"+sql);
			logger.error("sql2==:"+sql2);
			
			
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
				// TODO: handle exception
				e2.printStackTrace();
			}
		}
	}
	
	/**
	 * 获取java.sql.Types的对应DB2的数据类型
	 */
	public static String getDb2Type(int value){
		
		if(value == 1){
			return "character";
		}else if(value == -1){
			return "longvarchar";
		}else if(value == 3){
			return "decimal";
		}else if(value == 4){
			return "integer";
		}else if(value == 5){
			return "smallint";
		}else if(value == -5){
			return "bigint";
		}else if(value == 7){
			return "real";
		}else if(value == 8){
			return "double";
		}else if(value == 12){
			return "varchar";
		}else if(value == 91){
			return "date";
		}else if(value == 92){
			return "time";
		}else if(value == 93){
			return "timestamp";
		}else if(value == 2004){
			return "blob";
		}else if(value == 2005){
			return "clob";
		}
		return null;
	}
	
	
	
	
	   /**
	    * DB2分块分页sql
	    * @param tabCount  表数据量
	    * @param tableOwner  表用户
	    * @param tableName   表名
	    * @param cols       列名s
	    * @param PartitionSize 分页数
	    * @param con        源库数据库连接
	    * @return
	    * @throws SQLException
	    */
	   public static List<String>  getBlockPagingSQL(String isSysCount,String tableOwner,String tableName,String cols,long PartitionSize,Connection con,long tabCount) throws SQLException{

		   List<String> list = new ArrayList<String>();//List(分页sql)
		   
		   String allTableName = "\""+tableOwner+"\".\""+tableName+"\"";
		   
		   
		   String min_querySql = "select COALESCE(min(rid("+allTableName+")),0) from "+allTableName;
		   
		   String max_querySql = "select COALESCE(max(rid("+allTableName+")),0) from "+allTableName;

		   
           long start_min_time = System.currentTimeMillis();
           logger.warn("min查询块需要一段时间，可能几分钟（大表十几分钟），请耐心等待...");
		   long min_count = DBUtils.queryCount(min_querySql,con);
		   long end_min_time = System.currentTimeMillis();
		   logger.info("查询块最小时间"+(end_min_time-start_min_time)/1000+"s");
		   
		   long start_max_time = System.currentTimeMillis();
		   logger.warn("max查询块需要一段时间，可能几分钟（大表十几分钟），请耐心等待...");
		   long max_count = DBUtils.queryCount(max_querySql,con);
		   long end_max_time = System.currentTimeMillis();
		   logger.info("查询块最大时间"+(end_max_time-start_max_time)/1000+"s");
		   
		   
		   long chunkCount =   max_count - min_count;//虚拟数量
		   if(0==chunkCount){
			   chunkCount =1;
		   }
		   logger.info(tableOwner+"\".\""+tableName+">>最小值::"+min_count+"|最大值::"+max_count+"虚拟数量::"+chunkCount);
		   
		 //  long splitCount = chunkCount/PartitionSize;//分页数
		   
		   String queryCountSql = "";
		 /*  if("Y".equals(isSysCount)){
			   queryCountSql = "SELECT card NUM_ROWS FROM SYSCAT.TABLES WHERE TABSCHEMA ='"+tableOwner+"' AND tabname='"+tableName+"'";
		   }else{
			   queryCountSql = "SELECT count(1) FROM \""+tableOwner+"\".\""+tableName+"\"";
		   }
		   
		   long tabCount = DBUtils.queryCount(queryCountSql, con);*/
		   
		   if(tabCount<=0){
			   
			   if("Y".equals(isSysCount)){
				   queryCountSql = "SELECT count(1) FROM \""+tableOwner+"\".\""+tableName+"\"";
				   tabCount = DBUtils.queryCount(queryCountSql, con);
			   }
			   
			   if(tabCount<=0){
				   logger.info(tableOwner+"\".\""+tableName+">>数量量为空!");
				   return null;
			   }
			  
		   }
		   
		   logger.debug(tableOwner+"\".\""+tableName+">>表数据量::"+tabCount+">>分页数量::"+PartitionSize);
		   
		   long newSplitCount =tabCount/PartitionSize;//新的分页块数
		   
		   logger.debug(tableOwner+"\".\""+tableName+">>newSplitCount::"+newSplitCount+">>chunkCount::"+chunkCount);
		   
		   if(newSplitCount==0){
			   newSplitCount = 1;
		   }
		   
		   long newPartitionSize = chunkCount/newSplitCount;//新的分页数
		   
		   
		   logger.debug("新的分页块数=:"+newSplitCount+"新的分页数=:"+newPartitionSize);
		   
		   long startSel = 0L;
		   long endSel = 0L;
		   
		   StringBuffer splitSql = new StringBuffer("");

		   if(newSplitCount>=1){
			   for( int i=0;i<=newSplitCount;i++){
				   startSel = (min_count-1)+(i*newPartitionSize);
				   endSel = startSel +newPartitionSize;
				   
				   splitSql.append("select "+cols+" from "+allTableName+" where ");
				//   splitSql.append("select count(1) from YUW_TEST_BIG where ");
				   splitSql.append(" rid("+allTableName+") >").append(startSel);
				   splitSql.append(" and rid("+allTableName+") <=").append(endSel);
				   
				   
				   list.add(splitSql.toString());
				   
				   splitSql.setLength(0);
				   
			   }
		   }else{
			   
			   list.add("select "+cols+" from "+allTableName);
			   
		   }
		  
			 return list;  
	   }
	   
	   
	   /**
	    * DB2分页sql
	    * @param tabCount  表数据量
	    * @param tableOwner  表用户
	    * @param tableName   表名
	    * @param cols       列名s
	    * @param PartitionSize 分页数
	    * @param con        源库数据库连接
	    * @return
	    * @throws SQLException
	    */
	   public static List<String>  getPagingTableSQL(String isSysCount,String tableOwner,String tableName,String cols,long PartitionSize,Connection con,long tabCount) throws SQLException{

		   
		   String queryKeySql = "select colnames  from syscat.indexes where "+
        "tabschema=? and tabname=? and uniquerule in ('U', 'P')";
        //P主键，U唯一索引，D索引

		  String[] parameters = {tableOwner,tableName};
		   
          List<String> keyList = DBUtils.queryListString(queryKeySql, con, parameters);//获取唯一索引或主键格式[+ID+NAME1]
          
          StringBuffer orderByName = new StringBuffer();

          if(null!=keyList && keyList.size()>=1){
              String col = "";
              Map<String,String> colMap = new HashMap<String,String>();
              
              for(String columName:keyList){
                 
            	  columName = col.replaceFirst("\\+", "").replace("+", ",");
            	  
            	  String[] columNames = columName.split(",",-1);
            	  
            	  for(int i=0;i<columNames.length;i++){
            		  
            		  colMap.put(columNames[i],columNames[i]);//去重复
            	  }
            	 
              }

              
              for (Map.Entry<String, String> entry : colMap.entrySet()) {  
            	  
            	  orderByName.append("\"").append(entry.getKey()).append("\"").append(",");
       	     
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
			   
			   for(int y=0;y<=splitCount;y++) {
				   EndSel = y*PartitionSize + PartitionSize;
				   StartSel =y*PartitionSize;

				  
					   tmpPartQuery ="select "+cols+" from (select rownumber() over() as rn,a.* from "+allTableName+"  a order by rn) as r  where r.rn between "+(StartSel+1)+" and "+EndSel;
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
	 * 根据条件获取DB2分页sql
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
	 * @return
	 * @throws SQLException
	 */
	public static List<String> getPagingTableSQLByCondition(String tableOwner,
			String tableName, String cols, long PartitionSize, Connection con,
			long tabCount, String condition) throws SQLException {
		String queryKeySql = "select colnames from syscat.indexes where tabschema=? and tabname=? and uniquerule in ('U', 'P')";
		// P主键，U唯一索引，D索引
		String[] parameters = { tableOwner, tableName };
		List<String> keyList = DBUtils.queryListString(queryKeySql, con,
				parameters);// 获取唯一索引或主键格式[+ID+NAME1]

		StringBuffer orderByName = new StringBuffer();
		if (null != keyList && keyList.size() >= 1) {
			String col = "";
			Map<String, String> colMap = new HashMap<String, String>();
			for (String columName : keyList) {
				columName = columName.replaceFirst("\\+", "").replace("+", ",");
				String[] columNames = columName.split(",", -1);
				for (int i = 0; i < columNames.length; i++) {
					colMap.put(columNames[i], columNames[i]);// 去重复
				}
			}

			for (Map.Entry<String, String> entry : colMap.entrySet()) {
				orderByName.append("\"").append(entry.getKey()).append("\"")
						.append(",");
			}

			if (!"".equals(orderByName) && orderByName.length() >= 1) {
				orderByName.setLength(orderByName.length() - 1);
			}
		}
		List<String> list = new ArrayList<String>();// List(分页sql)
		String allTableName = "\"" + tableOwner + "\".\"" + tableName + "\"";

		String queryCountSql = "";
		long splitCount = tabCount / PartitionSize;// 分页数
		long startSel = 0L;
		long endSel = 0L;

		StringBuffer splitSql = new StringBuffer("");
		if (splitCount >= 1) {
			long StartSel = 0;
			long EndSel = 0;
			String tmpPartQuery = "";
			String orderByNameStr = orderByName.toString();
			for (int y = 0; y <= splitCount; y++) {
				EndSel = y * PartitionSize + PartitionSize;
				StartSel = y * PartitionSize;
				if (null != orderByNameStr
						&& !"".equalsIgnoreCase(orderByNameStr)) {
					tmpPartQuery = "select " + cols
							+ " from (select rownumber() over(order by "
							+ orderByName + ") as rn,a.* from " + allTableName
							+ "  a where 1=1 " + condition + ") as r where r.rn between "
							+ (StartSel + 1) + " and " + EndSel;
				} else {
					tmpPartQuery = "select "
							+ cols
							+ " from (select rownumber() over() as rn,a.* from "
							+ allTableName + "  a where 1=1 " + condition
							+ " order by rn) as r  where r.rn between "
							+ (StartSel + 1) + " and " + EndSel;

				}
				logger.info(">>tmpPartQuery==:" + tmpPartQuery);
				list.add(tmpPartQuery);
			}
		} else {
			list.add("select " + cols + " from " + allTableName + condition);
		}
		return list;
	}
	   
	   /**
	    * DB2分区表分页sql
	    * @param tabCount  表数据量
	    * @param tableOwner  表用户
	    * @param tableName   表名
	    * @param cols       列名s
	    * @param PartitionSize 分页数
	    * @param con        源库数据库连接
	    * @return
	    * @throws SQLException
	    */
	   public static List<String>  getPartitionsTablePagingSQL(String isSysCount,String tableOwner,String tableName,String cols,long PartitionSize,Connection con) throws SQLException{

		   List<String> list = new ArrayList<String>();//List(分页sql)
		   
		   StringBuffer datapartitionSql = new StringBuffer();
		   
		   datapartitionSql.append("select tabschema,tabname,datapartitionkeyseq,");
		   datapartitionSql.append("cast(cast(datapartitionexpression as clob(100)) as varchar(100)) partitionkey ");
		   datapartitionSql.append("from syscat.datapartitionexpression where tabschema=? and tabname=? ");
		   datapartitionSql.append("order by 1,2 with ur");
		   
		   logger.debug(">>datapartitionSql===:"+datapartitionSql);
		   String[] parameters = {tableOwner,tableName};
		   List<LinkedHashMap<String, String>> partitionkeyList = DBUtils.queryListMap(datapartitionSql.toString(), con, parameters);
		   
		   datapartitionSql.setLength(0);
		   
		   StringBuffer datapartitionStr = new StringBuffer();
		   
		   StringBuffer datapartitionStr2 = new StringBuffer();
		   
		   datapartitionStr.append("select ");
		   
		   if(null!=partitionkeyList && partitionkeyList.size()>=1){
			   
			   for(int i=0;i<partitionkeyList.size();i++){
				   
				   LinkedHashMap partitionkeyMap = partitionkeyList.get(i);
				   
				   datapartitionStr.append(" datapartitionnum(").append(partitionkeyMap.get("PARTITIONKEY"));
				   datapartitionStr.append(") as PartitionId").append(i).append(",");
				   
				   
				   datapartitionStr2.append(" PartitionId").append(i).append("=$PartitionId and");
				   
			   }
			   
		   }
		   
		   datapartitionStr2.setLength(datapartitionStr2.length()-3);
		   
		   //--查分区表
		   datapartitionSql.append("select datapartitionid from SYSCAT.DATAPARTITIONS where ");
		   datapartitionSql.append(" tabschema=? and tabname=? order by datapartitionid asc");
		   
		  List<String> datapartitionidList =  DBUtils.queryListString(datapartitionSql.toString(), con,parameters);
		  datapartitionSql.setLength(0);
		   
		   if(null!=datapartitionidList && datapartitionidList.size()>=1){
			   for(int j=0;j<datapartitionidList.size();j++){
				   
				   String datapartitionid = datapartitionidList.get(j) ;
				   datapartitionSql.append("select ").append(cols).append(" from (").append(datapartitionStr);
				   datapartitionSql.append("t.* from \"").append(tableOwner).append("\".\"").append(tableName);
				   datapartitionSql.append("\" t) where ").append(datapartitionStr2.toString().replace("$PartitionId",datapartitionid));
				   
				   /*select "ID","NAME","STYLE","STYLE_CODE" from (select  datapartitionnum(STYLE_CODE) 
				   as PartitionId0,datapartitionnum(STYLE_CODE2) as PartitionId1,
				   t.* from "DB2INST1"."MUSIC3" t) where PartitionId0=2 and PartitionId1=2*/ 
				   
				   list.add(datapartitionSql.toString());
				   datapartitionSql.setLength(0);
				   
			   }
		   }
		   
			 return list;  
		  
	   }
	   
	/**
	 * 根据条件获取DB2分区表分页sql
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
	 * @return
	 * @throws SQLException
	 */
	public static List<String> getPartitionsTablePagingSQLByCondition(
			String tableOwner, String tableName, String cols,
			long PartitionSize, Connection con, String condition)
			throws SQLException {
		List<String> list = new ArrayList<String>();// List(分页sql)
		StringBuffer datapartitionSql = new StringBuffer();

		datapartitionSql
				.append("select tabschema,tabname,datapartitionkeyseq,");
		datapartitionSql
				.append("cast(cast(datapartitionexpression as clob(100)) as varchar(100)) partitionkey ");
		datapartitionSql
				.append("from syscat.datapartitionexpression where tabschema=? and tabname=? ");
		datapartitionSql.append("order by 1,2 with ur");

		logger.debug(">>datapartitionSql===:" + datapartitionSql);
		String[] parameters = { tableOwner, tableName };
		List<LinkedHashMap<String, String>> partitionkeyList = DBUtils
				.queryListMap(datapartitionSql.toString(), con, parameters);

		datapartitionSql.setLength(0);
		StringBuffer datapartitionStr = new StringBuffer();
		StringBuffer datapartitionStr2 = new StringBuffer();
		datapartitionStr.append("select ");
		if (null != partitionkeyList && partitionkeyList.size() >= 1) {
			for (int i = 0; i < partitionkeyList.size(); i++) {
				LinkedHashMap partitionkeyMap = partitionkeyList.get(i);
				datapartitionStr.append(" datapartitionnum(").append(
						partitionkeyMap.get("PARTITIONKEY"));
				datapartitionStr.append(") as PartitionId").append(i)
						.append(",");
				datapartitionStr2.append(" PartitionId").append(i)
						.append("=$PartitionId and");
			}

		}

		datapartitionStr2.setLength(datapartitionStr2.length() - 3);

		// --查分区表
		datapartitionSql
				.append("select datapartitionid from SYSCAT.DATAPARTITIONS where ");
		datapartitionSql
				.append(" tabschema=? and tabname=? order by datapartitionid asc");

		List<String> datapartitionidList = DBUtils.queryListString(
				datapartitionSql.toString(), con, parameters);
		datapartitionSql.setLength(0);

		if (null != datapartitionidList && datapartitionidList.size() >= 1) {
			for (int j = 0; j < datapartitionidList.size(); j++) {
				String datapartitionid = datapartitionidList.get(j);
				datapartitionSql.append("select ").append(cols)
						.append(" from (").append(datapartitionStr);
				datapartitionSql.append("t.* from \"").append(tableOwner)
						.append("\".\"").append(tableName);
				datapartitionSql.append("\" t where 1=1 " + condition + ") where ")
						.append(datapartitionStr2.toString().replace(
								"$PartitionId", datapartitionid));
				list.add(datapartitionSql.toString());
				datapartitionSql.setLength(0);
			}
		}
		return list;
	}
	   
	   
		/**
		 * 判断是否分区表
		 * @param sourceConn
		 * @param sourceOwner
		 * @param sourceTable
		 * @return
		 */
		public static boolean isPartition(Connection sourceConn, String sourceOwner,
				String sourceTable) {
			boolean flag = false;
			try {
				Statement st = sourceConn.createStatement();
				
				//String part_sql = "select count(*) num from all_tab_partitions where table_owner='"
				//		+ sourceOwner + "' and table_name='" + sourceTable + "'";
				    	  
				String part_sql = "select count(*) num    from syscat.datapartitions t" +
						" where tabschema ='"+sourceOwner+"'"+
				" and tabname ='"+sourceTable+"'";
				ResultSet rs = st.executeQuery(part_sql);
				if (null != rs && rs.next()) {
					int num = rs.getInt("NUM");
					if (num > 1) {
						flag = true;
					}
				}
				rs.close();
				st.close();
			} catch (SQLException e) {
				flag = false;
				e.printStackTrace();
			}
			return flag;
		}
	
		
		/**
		 * 得到表字节数
		 * @param sourceConn
		 * @param tableOwner
		 * @param sourceTable
		 * @return
		 */
		public static long getTableBytes(Connection sourceConn, String tableOwner,
				String sourceTable) {
			long bytes = 0;
			try {
				Statement st = sourceConn.createStatement();
				//String sql_table_bytes = "select d.BYTES from dba_segments d where d.owner='"
				//		+ tableOwner + "' and d.segment_name='" + sourceTable + "'";
				
				String sql_table_bytes = "select data_object_l_size BYTES from SYSIBMADM.ADMINTABINFO where "+
				"tabname='"+sourceTable+"' and tabschema='"+tableOwner+"' and tabtype='T'";
				
				ResultSet rs = st.executeQuery(sql_table_bytes);
				if (null != rs && rs.next()) {
					bytes = rs.getLong("BYTES");
				}
				rs.close();
				st.close();

			} catch (SQLException e) {
				e.printStackTrace();
			}
			return bytes;
		}
		
		/**
		 * 
		
		public static void main(String[] arg){
		
			
			String isSysCount="Y";
			String tableOwner="DB2INST1";
			String tableName="MUSIC3";
			String cols = "\"ID\",\"NAME\",\"STYLE\",\"STYLE_CODE\"";
			long PartitionSize=1000;
			
			ConnectionBroker connectionBroker = new ConnectionBroker();
			SourceTargetDef sourceTargetDef = new SourceTargetDef();
			
			sourceTargetDef.setIpAddress("50.50.50.203");
			sourceTargetDef.setPortNumber(50000);
			sourceTargetDef.setDatabaseName("zdb");
			sourceTargetDef.setDatabaseUser("db2inst1");
			sourceTargetDef.setDatabasePassword("db2inst1");
			sourceTargetDef.setDataBase("DB2");
			String repository="DB2";
			
			Connection con =null;
			try {
				con = connectionBroker.makeConnection(sourceTargetDef,repository);
				
				
				if(null==con){
					logger.debug("获取数据库连接为空!!!");
					return;
				}
			} catch (Exception e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
			}
			
			
			
			 try {
				List<String> sqlList = getPartitionsTablePagingSQL(isSysCount,tableOwner,tableName,cols,PartitionSize,con);
				
				if(null!=sqlList && sqlList.size()>=1){
					
					for(int i=0;i<sqlList.size();i++){
						
						logger.debug(sqlList.get(i));
					}
				}else{
					logger.debug("sqlList 为空!!");
					
				}
				
			} catch (SQLException e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
			}
		}
		 * @param arg
		 */
		
		public static long getSourceCount(String isSysCount,String tableOwner,String tableName,Connection con) throws SQLException{
			String  queryCountSql = "";
			if("Y".equals(isSysCount)){
				   queryCountSql = "SELECT card NUM_ROWS FROM SYSCAT.TABLES WHERE TABSCHEMA ='"+tableOwner+"' AND tabname='"+tableName+"'";
			   }else{
				   queryCountSql = "SELECT count(1) FROM \""+tableOwner+"\".\""+tableName+"\"";
			   }
			   
			   
			   long tabCount = DBUtils.queryCount(queryCountSql, con);
			   return tabCount;
			   
		}
		
		
		
		
		/**
		 * DB2按列分块Map
		 * @param tableOwner
		 * @param tableName
		 * @param cols
		 * @param con
		 * @param tabCount 
		 * @return
		 * @throws SQLException
		 */
		   public static Map<String,List>  getColNameBlockPagingSQL(String tableOwner,String tableName,String cols,Connection con, long tabCount) throws SQLException{

			   long PartitionSize = Long.parseLong(ParamUtil.getParamValue("DB2_DEFAULT_PAGING_NUM"));
			   
			   String allTableName = "\""+tableOwner+"\".\""+tableName+"\"";
			   
			   String min_querySql = "select COALESCE(min(rid("+allTableName+")),0) from "+allTableName;
			   
			   String max_querySql = "select COALESCE(max(rid("+allTableName+")),0) from "+allTableName;

	           long start_min_time = System.currentTimeMillis();
	           logger.warn(allTableName+" min查询块需要一段时间，可能几分钟（大表十几分钟），请耐心等待...");
			   long min_count = DBUtils.queryCount(min_querySql,con);
			   long end_min_time = System.currentTimeMillis();
			   logger.info(allTableName+" 查询块最小时间"+(end_min_time-start_min_time)/1000+"s");
			   
			   long start_max_time = System.currentTimeMillis();
			   logger.warn(allTableName+" max查询块需要一段时间，可能几分钟（大表十几分钟），请耐心等待...");
			   long max_count = DBUtils.queryCount(max_querySql,con);
			   long end_max_time = System.currentTimeMillis();
			   logger.info("查询块最大时间"+(end_max_time-start_max_time)/1000+"s");
			   
			   long chunkCount =   max_count - min_count;//虚拟数量
			   
			   logger.debug(tableOwner+"\".\""+tableName+">>最小值::"+min_count+"|最大值::"+max_count+"虚拟数量::"+chunkCount);
			   logger.info(tableOwner+"\".\""+tableName+">>最小值::"+min_count+"|最大值::"+max_count+"虚拟数量::"+chunkCount);
			   
			 //  long splitCount = chunkCount/PartitionSize;//分页数
			   
				   if(tabCount<=0){
					   logger.info(tableOwner+"\".\""+tableName+">>数量量为空!");
					   return null;
				   }
				  
			   
			   logger.debug(tableOwner+"\".\""+tableName+">>表数据量::"+tabCount+">>分页数量::"+PartitionSize);
			   
			   long newSplitCount =tabCount/PartitionSize;//新的分页块数
			   
			   logger.debug(tableOwner+"\".\""+tableName+">>newSplitCount::"+newSplitCount+">>chunkCount::"+chunkCount);
			   
			   if(newSplitCount==0){
				   newSplitCount = 1;
			   }
			   
			   long newPartitionSize = chunkCount/newSplitCount;//新的分页数
			   
			   
			   logger.debug("新的分页块数=:"+newSplitCount+"新的分页数=:"+newPartitionSize);
			   
			   long startSel = 0L;
			   long endSel = 0L;
			   
			   StringBuffer splitSql = new StringBuffer("");

			   
			   String[] colss = cols.split(",");
			   //列名,sql List
			   Map<String,List> querySqlListMap = new LinkedHashMap<String,List>();
			   
			   if(null!=colss && colss.length>=1){
				   
				   
				   for(String col:colss){
					   List<String> list = new ArrayList<String>();//List(分页sql)
					   if(newSplitCount>=1){
						   for( int i=0;i<=newSplitCount;i++){
							   startSel = (min_count-1)+(i*newPartitionSize);
							   endSel = startSel +newPartitionSize;
							   
							   splitSql.append("select \""+col+"\" from "+allTableName+" where ");
							   splitSql.append(col+" is not null and ");
							//   splitSql.append("select count(1) from YUW_TEST_BIG where ");
							   splitSql.append(" rid("+allTableName+") >").append(startSel);
							   splitSql.append(" and rid("+allTableName+") <=").append(endSel);
							   
							   list.add(splitSql.toString());
							   
							   splitSql.setLength(0);
							   
						   }
					   }else{
						   
						   list.add("select \""+col+"\" from "+allTableName +" where "+col+" is not null");
						   
					   }
					   
					   querySqlListMap.put(col, list);
					   
				   }
				   
			   }else{
				   return null;
			   }
			  
				 return querySqlListMap;  
		   }
		   
		   /**
			 * DB2按列分块Map
			 * @param tableOwner
			 * @param tableName
			 * @param cols
			 * @param con
			 * @param tabCount 
			 * @return
			 * @throws SQLException
			 */
			   public static List<String>  getAllColBlockPagingSQL(String tableOwner,String tableName,String cols,Connection con, long tabCount) throws SQLException{

				   long PartitionSize = Long.parseLong(ParamUtil.getParamValue("DB2_DEFAULT_PAGING_NUM"));
				   
				   String allTableName = "\""+tableOwner+"\".\""+tableName+"\"";
				   
				   String min_querySql = "select COALESCE(min(rid("+allTableName+")),0) from "+allTableName;
				   
				   String max_querySql = "select COALESCE(max(rid("+allTableName+")),0) from "+allTableName;

		           long start_min_time = System.currentTimeMillis();
		           logger.warn(allTableName+" min查询块需要一段时间，可能几分钟（大表十几分钟），请耐心等待...");
				   long min_count = DBUtils.queryCount(min_querySql,con);
				   long end_min_time = System.currentTimeMillis();
				   logger.info(allTableName+" 查询块最小时间"+(end_min_time-start_min_time)/1000+"s");
				   
				   long start_max_time = System.currentTimeMillis();
				   logger.warn(allTableName+" max查询块需要一段时间，可能几分钟（大表十几分钟），请耐心等待...");
				   long max_count = DBUtils.queryCount(max_querySql,con);
				   long end_max_time = System.currentTimeMillis();
				   logger.info("查询块最大时间"+(end_max_time-start_max_time)/1000+"s");
				   
				   long chunkCount =   (max_count - min_count) == 0 ? 1:(max_count - min_count);//虚拟数量
				   
				   
				   logger.debug(tableOwner+"\".\""+tableName+"\">>最小值::"+min_count+"|最大值::"+max_count+"虚拟数量::"+chunkCount);
				   logger.info(tableOwner+"\".\""+tableName+"\">>最小值::"+min_count+"|最大值::"+max_count+"虚拟数量::"+chunkCount);
				   
				 //  long splitCount = chunkCount/PartitionSize;//分页数
				   
					   if(tabCount<=0){
						   logger.info(tableOwner+"\".\""+tableName+">>数量量为空!");
						   return null;
					   }
					  
				   
				   logger.debug(tableOwner+"\".\""+tableName+">>表数据量::"+tabCount+">>分页数量::"+PartitionSize);
				   
				   long newSplitCount =tabCount/PartitionSize;//新的分页块数
				   
				   logger.debug(tableOwner+"\".\""+tableName+">>newSplitCount::"+newSplitCount+">>chunkCount::"+chunkCount);
				   
				   if(newSplitCount==0){
					   newSplitCount = 1;
				   }
				   
				   long newPartitionSize = chunkCount/newSplitCount;//新的分页数
				   
				   
				   logger.debug("新的分页块数=:"+newSplitCount+"新的分页数=:"+newPartitionSize);
				   
				   long startSel = 0L;
				   long endSel = 0L;
				   
				   StringBuffer splitSql = new StringBuffer("");

				   
				   String[] colss = cols.split(",");
				   cols = "";
				   for(String col:colss){
					   cols += "\"" + col + "\",";
				   }
				   cols = cols.substring(0, cols.length()-1);
				   //列名,sql List
				   List<String> pagessql = new ArrayList<String>();
				   if(null!=colss && !"".equals(colss)){
					   if(newSplitCount>=1){
						   for( int i=0;i<=newSplitCount;i++){
							   startSel = (min_count-1)+(i*newPartitionSize);
							   endSel = startSel +newPartitionSize;
							   
							   splitSql.append("select "+cols+" from "+allTableName+" where ");
							   splitSql.append(" rid("+allTableName+") >").append(startSel);
							   splitSql.append(" and rid("+allTableName+") <=").append(endSel);
							   
							   pagessql.add(splitSql.toString());
							   splitSql.setLength(0);
						   }
					   }else{
						   
						   pagessql.add("select "+cols+" from "+allTableName +" where 1=1");
						   
					   }
				   }else{
					   return null;
				   }
				  
				   return pagessql;  
			   }

	/**
	 * 分区表列名和其对应的分页sql
	 * 
	 * @param tableOwner
	 * @param tableName
	 * @param cols
	 * @param sourceConn
	 * @param tabCount
	 * @return
	 * @throws SQLException
	 */
	public static Map<String, List> getColNamePartitionPagingSQL(
			String tableOwner, String tableName, String cols,
			Connection sourceConn, long tabCount) throws SQLException {

		String[] colss = cols.split(",");
		Map<String, List> querySqlListMap = new HashMap<String, List>();

		for (int i = 0; i < colss.length; i++) {
			StringBuffer datapartitionSql = new StringBuffer();
			datapartitionSql.append("select distinct dbpartitionnum("
					+ colss[i] + ") as PARTITION from \"" + tableOwner
					+ "\".\"" + tableName + "\"");
			logger.info(">>datapartitionSql===:" + datapartitionSql);
			List<LinkedHashMap<String, String>> partitionkeyList = DBUtils
					.queryListMap(datapartitionSql.toString(), sourceConn, null);

			if (partitionkeyList != null && partitionkeyList.size() == 0) {
				logger.info(tableOwner + "." + tableName + ":节点为空！执行SQL："
						+ datapartitionSql);
				return null;
			}

			List<String> list = new ArrayList<String>();// List(分页sql)
			for (LinkedHashMap map : partitionkeyList) {
				String sql = "select \"" + colss[i] + "\" from \"" + tableOwner
						+ "\".\"" + tableName + "\" where dbpartitionnum(\""
						+ colss[i] + "\")=" + map.get("PARTITION");
				logger.info(tableOwner + "." + tableName + ":分页SQL获取成功！SQL为："
						+ sql);
				list.add(sql);
				//
			}
			querySqlListMap.put(colss[i], list);
			datapartitionSql.setLength(0);
		}

		return querySqlListMap;

	}
	
	
	/**
	 *db2 分区库 获得分页sql
	 * @param tableOwner
	 * @param tableName
	 * @param cols
	 * @param sourceConn
	 * @param tabCount
	 * @return
	 * @throws SQLException
	 */
	public static List<String> getPartationPagingTableSQL(String isSysCount,String tableOwner,String tableName,String cols,long PartitionSize,Connection con,long tabCount) throws SQLException{
		List<String> list = new ArrayList<String>();
		String[] colss = cols.split(",");
		if(colss == null || colss.length <= 0){
			logger.info(tableOwner + "." + tableName + ":节点为空！");
			return null;
		}
		String datapartitionSql ="SELECT distinct DBPARTITIONNUM as PARTITION FROM SYSIBMADM.DBCFG";
		logger.info(">>datapartitionSql===:" + datapartitionSql);
		List<String> partitionkeyList = DBUtils.queryListString(datapartitionSql.toString(), con);
		if (partitionkeyList != null && partitionkeyList.size() == 0) {
			logger.info(tableOwner + "." + tableName + ":节点为空！执行SQL："
					+ datapartitionSql);
			return null;
		}
		for (String partition : partitionkeyList) {
			String sql = "select count(1) from \"" + tableOwner+ "\".\"" + tableName + "\" where dbpartitionnum("+ colss[0] + ")=" + partition;
			Statement st = con.createStatement();
			ResultSet rs = st.executeQuery(sql);
			if(rs!=null&&rs.next())
			tabCount =rs.getLong(1);
			List<String> listson = getPartitionPagingTableSQL( isSysCount,tableOwner,tableName, cols,PartitionSize, con,tabCount,colss[0],partition);
			list.addAll(listson);
			con.createStatement().close();
			con.createStatement().executeQuery(sql).close();
		}
		
		return list;
	}
	
	
	
	
	
	/**
	 * 分区表列名和其对应的分页sql
	 * 
	 * @param tableOwner
	 * @param tableName
	 * @param cols
	 * @param sourceConn
	 * @param tabCount
	 * @return
	 * @throws SQLException
	 */
	public static List<String> getAllColsPartitionPagingSQL(
			String tableOwner, String tableName, String cols,
			Connection sourceConn, long tabCount) throws SQLException {
		List<String> list = new ArrayList<String>();// List(分页sql)
		String[] colss = cols.split(",");
		if(colss == null || colss.length <= 0){
			logger.info(tableOwner + "." + tableName + ":节点为空！");
			return null;
		}

		/*StringBuffer datapartitionSql = new StringBuffer();
		datapartitionSql.append("select distinct dbpartitionnum("
				+ colss[0] + ") as PARTITION from \"" + tableOwner
				+ "\".\"" + tableName + "\"");*/
		
		
		String datapartitionSql ="SELECT distinct DBPARTITIONNUM as PARTITION FROM SYSIBMADM.DBCFG";
		
		
		logger.info(">>datapartitionSql===:" + datapartitionSql);
	/*	List<LinkedHashMap<String, String>> partitionkeyList = DBUtils
				.queryListMap(datapartitionSql.toString(), sourceConn, null);*/
		
		List<String> partitionkeyList = DBUtils.queryListString(datapartitionSql.toString(), sourceConn);
		
		
		if (partitionkeyList != null && partitionkeyList.size() == 0) {
			logger.info(tableOwner + "." + tableName + ":节点为空！执行SQL："
					+ datapartitionSql);
			return null;
		}
		/*for (LinkedHashMap map : partitionkeyList) {
			String sql = "select " + cols + " from \"" + tableOwner
					+ "\".\"" + tableName + "\" where dbpartitionnum("
					+ colss[0] + ")=" + map.get("PARTITION");
			logger.info(tableOwner + "." + tableName + ":分页SQL获取成功！SQL为：" + sql);
			list.add(sql);
		}*/
		
		for (String partition : partitionkeyList) {
			String sql = "select " + cols + " from \"" + tableOwner
					+ "\".\"" + tableName + "\" where dbpartitionnum("
					+ colss[0] + ")=" + partition;
			logger.info(tableOwner + "." + tableName + ":分页SQL获取成功！SQL为：" + sql);
			list.add(sql);
		}

		return list;

	}
	
	/**
	 * 分区表列名和其对应的分页sql
	 * 
	 * @param tableOwner
	 * @param tableName
	 * @param cols
	 * @param sourceConn
	 * @param tabCount
	 * @return
	 * @throws SQLException
	 */
	public static List<String> getAllColsPartitionPagingSQLByCondition(
			String tableOwner, String tableName, String cols,
			Connection sourceConn, long tabCount,String condition) throws SQLException {
		List<String> list = new ArrayList<String>();// List(分页sql)
		String[] colss = cols.split(",");
		if(colss == null || colss.length <= 0){
			logger.info(tableOwner + "." + tableName + ":节点为空！");
			return null;
		}
		
		String datapartitionSql ="SELECT distinct DBPARTITIONNUM as PARTITION FROM SYSIBMADM.DBCFG";
		
		//logger.info(">>datapartitionSql===:" + datapartitionSql);
		
		List<String> partitionkeyList = DBUtils.queryListString(datapartitionSql.toString(), sourceConn);
		
		
		if (partitionkeyList != null && partitionkeyList.size() == 0) {
			logger.info(tableOwner + "." + tableName + ":节点为空！执行SQL："
					+ datapartitionSql);
			return null;
		}
		
		for (String partition : partitionkeyList) {
			String sql = "select " + cols + " from \"" + tableOwner
					+ "\".\"" + tableName + "\" where dbpartitionnum("
					+ colss[0] + ")=" + partition + " " +condition;
			logger.info(tableOwner + "." + tableName + ":分页SQL获取成功！SQL为：" + sql);
			list.add(sql);
		}

		return list;

	}
	
	
	
	  public static List<String>  getPartitionPagingTableSQL(String isSysCount,String tableOwner,String tableName,String cols,long PartitionSize,Connection con,long tabCount,String colss, String partition ) throws SQLException{

		   
		   String queryKeySql = "select colnames  from syscat.indexes where "+
       "tabschema=? and tabname=? and uniquerule in ('U', 'P')";
       //P主键，U唯一索引，D索引

		  String[] parameters = {tableOwner,tableName};
		   
         List<String> keyList = DBUtils.queryListString(queryKeySql, con, parameters);//获取唯一索引或主键格式[+ID+NAME1]
         
         StringBuffer orderByName = new StringBuffer();

         if(null!=keyList && keyList.size()>=1){
             String col = "";
             Map<String,String> colMap = new HashMap<String,String>();
             
             for(String columName:keyList){
                
           	  columName = col.replaceFirst("\\+", "").replace("+", ",");
           	  
           	  String[] columNames = columName.split(",",-1);
           	  
           	  for(int i=0;i<columNames.length;i++){
           		  
           		  colMap.put(columNames[i],columNames[i]);//去重复
           	  }
           	 
             }

             
             for (Map.Entry<String, String> entry : colMap.entrySet()) {  
           	  
           	  orderByName.append("\"").append(entry.getKey()).append("\"").append(",");
      	     
      	   }  
             
             if(!"".equals(orderByName) && orderByName.length()>=1){
                 orderByName.setLength(orderByName.length()-1);
             }
         }

		   
		   List<String> list = new ArrayList<String>();//List(分页sql)
		   
		   String allTableName = "\""+tableOwner+"\".\""+tableName+"\" a  where dbpartitionnum("+ colss + ")=" + partition;
		   
		   String queryCountSql = "";
		 
		   
		   
		   
		   
		   long splitCount = tabCount/PartitionSize;//分页数
		   
		   
		   long startSel = 0L;
		   long endSel = 0L;
		   
		   StringBuffer splitSql = new StringBuffer("");
		   
		   if(splitCount>=1){
			   
				long StartSel = 0;
				long EndSel = 0;
			   
				String tmpPartQuery = "";
			   
			   for(int y=0;y<=splitCount;y++) {
				   EndSel = y*PartitionSize + PartitionSize;
				   StartSel =y*PartitionSize;

				  
					   tmpPartQuery ="select "+cols+" from (select rownumber() over() as rn,a.* from "+allTableName+"   order by rn) as r  where r.rn between "+(StartSel+1)+" and "+EndSel;
					   list.add(tmpPartQuery);
			   
			   }
		   }else{
			   
			   list.add("select "+cols+" from "+allTableName);
			   
		   }
		  
		   
			 return list;  
		  
	   }
		   
	public  static void main (String[]args){

		Connection conn = null;
		
		// String url = "jdbc:db2://172.16.1.249:50000/source";
		 String url = "jdbc:db2://172.16.1.120:50001/test";
		 try {
			Class.forName("com.ibm.db2.jcc.DB2Driver");
		 conn = DriverManager.getConnection(url, "db2inst1", "123456");//获取连接  
		 Statement st = conn.createStatement();
		 String sql = "select ACCT_ID,CU_ID,CS_NO,BG_DT,CYC,AC_ID,CF_FL,EV_FL,CHSX,ORG_ID from test.dw_dep_acct where rid(test.dw_dep_acct) >4 and rid(test.dw_dep_acct) <=5463801858";
		 long start = System.currentTimeMillis();
		 st.executeQuery(sql);
		 long end = System.currentTimeMillis();
		 long u = end-start;
		 System.out.println("一次查询10个字段耗时："+u);
		 long start1 = System.currentTimeMillis();
		 st.executeQuery("select ACCT_ID from test.dw_dep_acct where ACCT_ID is not null and  rid(test.dw_dep_acct) >4 and rid(test.dw_dep_acct) <=5463801858");
		 st.executeQuery("select CU_ID from test.dw_dep_acct where  CU_ID is not null and  rid(test.dw_dep_acct) >4 and rid(test.dw_dep_acct) <=5463801858");
		 st.executeQuery("select CS_NO from test.dw_dep_acct where  CS_NO is not null and  rid(test.dw_dep_acct) >4 and rid(test.dw_dep_acct) <=5463801858");
		 st.executeQuery("select BG_DT from test.dw_dep_acct where  BG_DT is not null and  rid(test.dw_dep_acct) >4 and rid(test.dw_dep_acct) <=5463801858");
		 st.executeQuery("select CYC from test.dw_dep_acct where  CYC is not null and  rid(test.dw_dep_acct) >4 and rid(test.dw_dep_acct) <=5463801858");
		 st.executeQuery("select AC_ID from test.dw_dep_acct where  AC_ID is not null and  rid(test.dw_dep_acct) >4 and rid(test.dw_dep_acct) <=5463801858");
		 st.executeQuery("select CF_FL from test.dw_dep_acct where  CF_FL is not null and  rid(test.dw_dep_acct) >4 and rid(test.dw_dep_acct) <=5463801858");
		 st.executeQuery("select EV_FL from test.dw_dep_acct where  EV_FL is not null and  rid(test.dw_dep_acct) >4 and rid(test.dw_dep_acct) <=5463801858");
		 st.executeQuery("select CHSX from test.dw_dep_acct where  CHSX is not null and  rid(test.dw_dep_acct) >4 and rid(test.dw_dep_acct) <=5463801858");
		 st.executeQuery("select ORG_ID from test.dw_dep_acct where  ORG_ID is not null and  rid(test.dw_dep_acct) >4 and rid(test.dw_dep_acct) <=5463801858");
		 long end1 = System.currentTimeMillis();
		 long u1 = end1-start1;
		 System.out.println("分开查询10个字段耗时："+u1);
		 System.out.println("分开执行减去一起执行："+(u1-u));
		 } catch (Exception e) {
			e.printStackTrace();
		}//指定连接类型  
        
			
	
		
	}
	
	
	/**
	 * 去除列里面的自增列
	 * @param sourceDataBaseType 
	 * @param sourceConn
	 * @param table 
	 * @param string
	 * @return
	 * @throws SQLException 
	 */
	public static String removeIncrementColumns(String sourceDataBaseType, Connection sourceConn, String columns, TableTask table) throws SQLException{
		Helper helper = new Helper();
		String get_auto_columns = helper.getSqlByActivityKey(sourceDataBaseType.toUpperCase(),"GET_AUTOINCREMENT_COLUMNS");
		//get_auto_columns = get_auto_columns.replace("$OWNER", table.getTableOwner()).replace("$TABLENAME",table.getTableName());
		get_auto_columns ="select colname,IDENTITY,GENERATED,TYPENAME from  SYSCAT.COLUMNS where LOWER(tabschema)=LOWER('$OWNER') and LOWER(TABNAME) = (LOWER('$TABLENAME'))";
		
		Statement st = sourceConn.createStatement();
		ResultSet rs = st.executeQuery(get_auto_columns);
		while(rs.next()){
			if(null != rs.getString("colname") && ("Y".equalsIgnoreCase(rs.getString("IDENTITY"))
					|| "A".equalsIgnoreCase(rs.getString("GENERATED"))
					|| "D".equalsIgnoreCase(rs.getString("GENERATED"))
				)){
				
				if(!"TIMESTAMP".equals(rs.getString("TYPENAME"))){
					columns = columns.replace(",\""+rs.getString("colname")+"\"", "").replace("\""+rs.getString("colname")+"\",", "");	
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
		return columns;
	}
	
	
	/**
	 * 去除列里面的自增列
	 * @param sourceDataBaseType 
	 * @param sourceConn
	 * @param table 
	 * @param string
	 * @return
	 * @throws SQLException 
	 */
	public static List<TableColumnsTask> removeIncrementColumnsInList(String sourceDataBaseType, Connection sourceConn, List<TableColumnsTask> tableColumnsTasks, TableTask table) throws SQLException{
		Helper helper = new Helper();
		String get_auto_columns = helper.getSqlByActivityKey(sourceDataBaseType.toUpperCase(),"GET_AUTOINCREMENT_COLUMNS");
		
		get_auto_columns ="select colname,IDENTITY,GENERATED,TYPENAME from  SYSCAT.COLUMNS where LOWER(tabschema)=LOWER('$OWNER') and LOWER(TABNAME) = (LOWER('$TABLENAME'))"; 
		
		get_auto_columns = get_auto_columns.replace("$OWNER", table.getTableOwner()).replace("$TABLENAME",table.getTableName());
		
		Statement st = sourceConn.createStatement();
		ResultSet rs = st.executeQuery(get_auto_columns);
		while(rs.next()){
			if(null != rs.getString("colname") && ( "Y".equalsIgnoreCase(rs.getString("IDENTITY")) 
					|| "A".equalsIgnoreCase(rs.getString("GENERATED"))
					|| "D".equalsIgnoreCase(rs.getString("GENERATED"))
				)){
				
				for(Iterator it = tableColumnsTasks.iterator(); it.hasNext();){
					TableColumnsTask tableColumnsTask = (TableColumnsTask) it.next();
					if(rs.getString("colname").equals(tableColumnsTask.getColumnName())
							
					&& !"TIMESTAMP".equals(rs.getString("TYPENAME"))
					){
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
}
