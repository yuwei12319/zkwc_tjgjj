package com.hive_xh.utils;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.apache.log4j.Logger;

@SuppressWarnings("unused")
public class Helper_Inceptor {
	
	Logger logger  = Logger.getLogger(Helper_Inceptor.class);

	private static final String CLASSNAME = "Helper_Inceptor.java";


	public Helper_Inceptor() {
	}

	/**
	 * TODO  INCEPTOR目标库中创建表
	 * @param repCon
	 * @param srcCon
	 * @param tgtCon
	 * @param srcTableName
	 * @param tgtTableName
	 * @param tableOwner
	 * @param targetOwner
	 * @return boolean
	 * @throws Exception
	 */
	@SuppressWarnings({ "unused", "unchecked" })
	public boolean targetTableCreation(Connection repCon, Connection srcCon,
			Connection tgtCon, String srcTableName, String tgtTableName,
			String tableOwner, String targetOwner) throws Exception {
		

		String tempTableName = null;
		String tempTableOwner = null;

		Statement stmtDt = null;
		ResultSet rstDt = null;

		ResultSet srcRs = null;
		ResultSet repRs = null;
		ResultSet tgtRs = null;
		Statement srcStmt = null;
		Statement tgtStmt = null;
		Statement repStmt = null;

		String srcDB = null;
		String tgtDB = null;
		boolean flag = true;
		boolean isExistTable = true;
		String idxCol = null;
		StringBuilder strBuf = new StringBuilder();
		Map sourceMap = new HashMap();

		Pattern ptrn = null;
		Matcher matcher = null;

		String replaceSpChars = null;
		String encloseObjectVal = null;
		String tableWithChar = null;
		String addChar = null;

		String indentityColumn = "";
		String identityStr = "";
		
		
		String bucket_name="";//分桶字段
		
		if(null==tgtTableName){
			return false;
		}
		
		try {

			String srcTab;
			try {
				String queryValidate = null;
                String isExist_sql="select count(*) from system.tables_v where database_name='"+targetOwner+"' and table_name='"+tgtTableName+"'";
                logger.debug("isExist_sql="+isExist_sql);
				tgtStmt = tgtCon.createStatement();
				tgtRs = tgtStmt.executeQuery(isExist_sql);
				//判断目标表存在不存在
				if(null!=tgtRs && tgtRs.next()){
					int count=tgtRs.getInt(1);
					if(count>0)
					  isExistTable=true;
					else
					  isExistTable=false;
				}
				
			} catch (Exception ee) {
				  flag = false;
				  logger.debug(ee.getMessage());
                  ee.printStackTrace();
			}


			logger.debug("提示：要创建的目标表："+tgtTableName+(isExistTable?"已经存在":"不存在"));
			if (!isExistTable) {				
				//不存在表的情况下才开始创建表
				// zxs，用于sql server
				String query = new StringBuilder().append("SELECT SOURCE_DATA_TYPE, TARGET_DATA_TYPE FROM hd_DATATYPE_MAPPINGS WHERE SOURCE_DATA_BASE= '")
						.append(srcDB).append("' AND TARGET_DATA_BASE='")
						.append(tgtDB).append("'").toString();
				if (null != repCon) {
					repStmt = repCon.createStatement();
					repRs = repStmt.executeQuery(query);
					while ((repRs != null) && (repRs.next())) {
						sourceMap.put(repRs.getString(1), repRs.getString(2));
					}
				}

				//开始构造创建sql语句
				strBuf.append("CREATE TABLE "+tgtTableName);
				srcStmt = srcCon.createStatement();			
				
				//列
				int column_num=0;
				String column_string="";
				String srcRs_columns_sql="select column_id,column_name,column_type,commentstring,default_value,nullable  " +
				"from system.columns_v  where database_name='"+tableOwner+"' and table_name='"+srcTableName+"' order by column_id asc";
				System.out.println("srcRs_columns_sql:"+srcRs_columns_sql);
				srcRs = srcStmt.executeQuery(srcRs_columns_sql);

				while(null!=srcRs && srcRs.next()){
					column_num=column_num+1;
					String column_name=srcRs.getString("column_name");
					String column_type=srcRs.getString("column_type");
					String column_comment=srcRs.getString("commentstring");
					column_string=column_string+(column_name+" "+column_type+" COMMENT '"+column_comment+"',");	
				}
				if(column_num>0){
					column_string="("+column_string+")";
					column_string=column_string.replace(",)", ")");
					strBuf.append(column_string);
				}
				
				
				//分区
				String partition_sql="select distinct(partition_key) from system.partitions_v where database_name='"+tableOwner+"' and table_name='"+srcTableName+"'";
				srcRs = srcStmt.executeQuery(partition_sql);
				int partition_key_number=0;
				String partition_key_string="";
				while(null!=srcRs && srcRs.next()){
					partition_key_number=partition_key_number+1;
					partition_key_string=srcRs.getString("partition_key")+" STRING,";		
				}
				if(partition_key_number!=0){
					String paritioned_string=" PARTITIONED BY("+partition_key_string+")";
					paritioned_string=paritioned_string.replace(",)", ")");
					strBuf.append(paritioned_string);
					
				}
				
				//分桶
				String bucket_sql="select bucket_column,bucket_number from system.buckets_v where database_name='"+tableOwner+"' and table_name='"+srcTableName+"' ";
				srcRs = srcStmt.executeQuery(bucket_sql);
				while(null!=srcRs && srcRs.next()){
					
					String bucket_column=srcRs.getString("bucket_column");
					int    bucket_number=srcRs.getInt("bucket_number");
					strBuf.append(" CLUSTERED BY ("+bucket_column+") INTO "+bucket_number+" BUCKETS ");
					
				}
				strBuf.append(" STORED AS ORC TBLPROPERTIES(\"transactional\"=\"true\")");
				
				//构造创建sql完毕
				
				String fquery = strBuf.toString();
				tgtStmt.execute(fquery);
			}

			flag = true;
		} catch (Exception e) {
			flag = false;
			e.printStackTrace();
		} finally {
			try {
				if (repRs != null)
					repRs.close();
				repRs = null;
				if (srcRs != null)
					srcRs.close();
				srcRs = null;

				if (repStmt != null)
					repStmt.close();
				repStmt = null;
				if (srcStmt != null)
					srcStmt.close();
				srcStmt = null;
				if (tgtRs != null)
					tgtRs.close();
				tgtRs = null;
				if (tgtStmt != null)
					tgtStmt.close();
				tgtStmt = null;
			} catch (Exception e) {
                 e.printStackTrace();
			}
		}

		return flag;
	}

}