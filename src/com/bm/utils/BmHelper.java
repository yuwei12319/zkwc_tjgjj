package com.bm.utils;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.apache.log4j.Logger;

import com.core.utils.DBUtils;



public class BmHelper {
	static Logger logger = Logger.getLogger(BmHelper.class);
	/**
	 * 0 Column is not a LOB or ROWID column 
	 * 40 For a ROWID column, 
	 * the length of the returned value 1 to 2,147,483,647 bytes For a LOB column, the maximum length
	 */
	public static String getCreateTableSqlByDatebase(Connection srcCon,String sourceOwner,String srcTableName, String targetOwner,String tgtTableName){
	
		StringBuilder strBuf = new StringBuilder();
	    Statement st = null;
	    ResultSet rst = null;
		String sql ="SELECT COLNO COLUMN_ID,NAME COLUMN_NAME,COLTYPE DATA_TYPE,LENGTH DATA_LENGTH,LENGTH2,NULLS NULLABLE,KEYSEQ pk_column FROM SYSIBM.SYSCOLUMNS where TBNAME='"+srcTableName+ "' and TBCREATOR='"+sourceOwner+ "' order by COLNO";
		try {
			st = srcCon.createStatement();
			strBuf.append("CREATE TABLE  \"").append(targetOwner).append("\".\"").append(tgtTableName).append("\"(").toString();
			rst = st.executeQuery(sql);
			while(null!=rst&&rst.next()){
				
				String columnName = rst.getString("COLUMN_NAME"); //获取指定列的列名称
				String columnTypeName =rst.getString("DATA_TYPE"); //返回指定列的数据类型在数据源中的名称。它的返回值是一个String对象；
				String colLength =rst.getString("DATA_LENGTH");
				String colLength2 =rst.getString("LENGTH2");
				if("DB2_GENERATED_ROWID_FOR_LOBS".equalsIgnoreCase(columnName)||"DB2_GENERATED_DOCID_FOR_XML".equalsIgnoreCase(columnName)){
					continue;
				}
				if ("INTEGER".equalsIgnoreCase(columnTypeName.trim())
						|| "SMALLINT".equalsIgnoreCase(columnTypeName
								.trim())
						|| "BIGINT".equalsIgnoreCase(columnTypeName.trim())
						|| "REAL".equalsIgnoreCase(columnTypeName.trim())
						|| "DATE".equalsIgnoreCase(columnTypeName.trim())
						|| "TIME".equalsIgnoreCase(columnTypeName.trim())
						|| "TIMESTMP".equalsIgnoreCase(columnTypeName.trim())
						|| "XML".equalsIgnoreCase(columnTypeName.trim())
						|| "DECIMAL".equalsIgnoreCase(columnTypeName.trim())
						|| "FLOAT".equalsIgnoreCase(columnTypeName.trim())
						|| "DECFLOAT".equalsIgnoreCase(columnTypeName.trim())
						) {
					if("TIMESTMP".equalsIgnoreCase(columnTypeName.trim())){
						strBuf.append(columnName + " TIMESTAMP" );
					}else{
						strBuf.append(columnName + " " + columnTypeName.trim());
					}
					

				} else if ("NUMERIC".equalsIgnoreCase(columnTypeName.trim())) {
					strBuf.append(columnName + " " + columnTypeName.trim()+ "(" + colLength  + ")");
				} else if ("BLOB".equalsIgnoreCase(columnTypeName.trim())
						|| "CLOB".equalsIgnoreCase(columnTypeName.trim())
						|| "DBCLOB".equalsIgnoreCase(columnTypeName.trim())
						|| "NCLOB".equalsIgnoreCase(columnTypeName.trim())) {
					long length = Long.parseLong(colLength2);
					
					strBuf.append(columnName + " " + columnTypeName.trim()
							+ "(" + length + ")");
				}  else {
					strBuf.append(columnName + " " + columnTypeName.trim()
							+ "(" + colLength + ")");
				}
				strBuf.append(",");
			}
			strBuf.append(")");
			String createTableSql = strBuf.toString().replace(",)", ")");
			logger.info("建表语句:"+createTableSql);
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
				e2.printStackTrace();
			}
			
		}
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

	   
	   String queryKeySql = "select NAME colnames  from SYSIBM.SYSINDEXES where CREATOR=? and TBNAME=? and UNIQUERULE in ('U', 'P')";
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
		   }
	   }else{
		   
		   list.add("select "+cols+" from "+allTableName);
		   
	   }
	  
	   
		 return list;  
	  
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
	   
	   logger.debug(tableOwner+"\".\""+tableName+">>最小值::"+min_count+"|最大值::"+max_count+"虚拟数量::"+chunkCount);
	   String queryCountSql = "";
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
			   
			   list.add(datapartitionSql.toString());
			   datapartitionSql.setLength(0);
			   
		   }
	   }
	   
		 return list;  
	  
}

		/**
		 * yuw  add 20170310
		 * @param srcCon
		 * @param sourceOwner
		 * @param srcTableName
		 * @param targetOwner
		 * @param tgtTableName
		 * @return
		 */
		public static String getCreateTableSqlByDatebaseNew(Connection srcCon,String sourceOwner,String srcTableName, String targetOwner,String tgtTableName){/*
			
			StringBuilder strBuf = new StringBuilder();

		    String strVrfyIdntityCol = null;
		    String tmpStrVfyIdntyCol = null;
		    String sqlIdentitySeedQry = null;
		    String tempTableName = null;
		    String tempTableOwner = null;

		    Statement stmtVrfyIdntity = null;
		    ResultSet rstVerifyIdentity = null;

		    Statement stmtDt = null;
		    ResultSet rstDt = null;

		    ResultSet srcRs = null;
		    ResultSet repRs = null;
		    ResultSet tgtRs = null;
		    Statement srcStmt = null;
		    Statement tgtStmt = null;
		    Statement repStmt = null;
		    ResultSetMetaData srcRSMD = null;
		    DatabaseMetaData dbmd = null;
		    String srcDB = "DB2";
		    String tgtDB = "DB2";
		    boolean flag = true;
		    String idxCol = null;

		    Pattern ptrn = null;
		    Matcher matcher = null;

		    String replaceSpChars = null;
		    String encloseObjectVal = null;
		    String tableWithChar = null;
		    String addChar = null;

		    String indentityColumn = "";
		    String identityStr = "";
		    try
		    {

		      //周家术添加，针对以_开始的表，加上""才能执行
		      if(srcTableName.startsWith("_")) {
		    	  srcTableName = "\"" + srcTableName  + "\"";
		      }
		      if(tgtTableName.startsWith("_")) {
		    	  tgtTableName = "\"" + tgtTableName + "\"";  
		      }
		      //结束添加
		      
		     // EDMSUtils.logMessages(this.uLogger, "Helper.java targetTableCreation==SQL="+ new StringBuilder().append("SELECT NAME, VALUE, DEFAULT_VALUE FROM hd_PARAMETERS WHERE NAME IN ('SQL_REPLACE_SPECIAL_CHARS', 'ENCLOSE_STRING_AROUND_OBJECT', 'TARGET_COLUMN_SEMANTICS') AND KB_ID = ").append(this.cbKbId).toString());
		      
		      //周家术添加，获取创建目标表的默认表空间
		      String strDefaultTS = "";
		      if (repRs != null) repRs.close(); repRs = null;
		      
		     // EDMSUtils.logMessages(this.uLogger, "Helper.java targetTableCreation==SQL="+ new StringBuilder().append("SELECT VALUE, DEFAULT_VALUE FROM hd_PARAMETERS WHERE NAME='POPULATE_DEFAULT_TABLESPACE' AND KB_ID=").append(this.cbKbId).toString());

		      if (repRs != null) repRs.close(); repRs = null;
		      if (repStmt != null) repStmt.close(); repStmt = null;
		      String srcTab;
		      try
		      {
		        String queryValidate = null;

		        if (tgtTableName == null)
		          if ("Y".equals(replaceSpChars)) {
		            srcTab = srcTableName;
		            if ((encloseObjectVal != null) && (!("OBJECT_NAME".equals(encloseObjectVal)))) {
		              srcTab = srcTab.substring(1, srcTab.length());
		              srcTab = srcTab.substring(0, srcTab.length() - 1);
		            }
		            srcTab = replaceSpecialChars(repCon, srcTab);

		            queryValidate = new StringBuilder().append("SELECT * FROM ").append(targetOwner).append(".").append(srcTab).append("_H  WHERE 1=2").toString();
		          } else {
		            queryValidate = new StringBuilder().append("SELECT * FROM ").append(targetOwner).append(".").append(srcTableName).append("_H  WHERE 1=2").toString();
		          }
		        else {
		          queryValidate = new StringBuilder().append("SELECT * FROM ").append(targetOwner).append(".").append(tgtTableName).append(" WHERE 1=2").toString();
		        }
		        //System.out.println("ss>>>>>>>>>>>:"+queryValidate);
		        EDMSUtils.logMessages(this.uLogger, new StringBuilder().append("[Helper.java] targetTableCreation() query to validate whether target table exists or not, ").append(queryValidate).toString(), 3);

		        EDMSUtils.logMessages(this.uLogger, "[Helper.java] targetTableCreation() SQL=:"+queryValidate);
		        
		        
		        tgtStmt = tgtCon.createStatement();
		        tgtRs = tgtStmt.executeQuery(queryValidate);

		        flag = false;
		      }
		      catch (Exception ee)
		      {
		        if (tgtTableName == null)
		          EDMSUtils.logMessages(this.uLogger, new StringBuilder().append("[Helper.java] targetTableCreation() Target table ").append(targetOwner).append(".").append(srcTableName).append("_H already exists.").toString(), 2);
		        else {
		          EDMSUtils.logMessages(this.uLogger, new StringBuilder().append("[Helper.java] targetTableCreation() Target table ").append(targetOwner).append(".").append(tgtTableName).append(" already exists.").toString(), 2);
		        }
		      }

		      if (tgtRs != null) tgtRs.close(); tgtRs = null;
		      if (tgtStmt != null) tgtStmt.close(); tgtStmt = null;

		      if (flag)
		      {
		        this.errStep = "fetch Source-Target Database compatiable data types Map";
		        this.errCode = "SE-7046";

		          identityStr = "";
		       

		        srcStmt = srcCon.createStatement();
		        
		        System.out.println("SELECT * FROM "+tableOwner+"."+srcTableName+" WHERE 1=2");
		        EDMSUtils.logMessages(this.uLogger, new StringBuilder().append("[Helper.java] targetTableCreation():Trying to execute query= SELECT * FROM ").append(tableOwner).append(".").append(srcTableName).append(" WHERE 1=2").toString(), 3);
		        EDMSUtils.logMessages(this.uLogger, new StringBuilder().append("[Helper.java] targetTableCreation():Trying to execute query= SELECT * FROM ").append(tableOwner).append(".").append(srcTableName).append(" WHERE 1=2").toString());
		        srcRs = srcStmt.executeQuery(new StringBuilder().append("SELECT * FROM ").append(tableOwner).append(".").append(srcTableName).append(" WHERE 1=2").toString());
//		        System.out.println();
		        srcRSMD = srcRs.getMetaData();
		        tgtStmt = tgtCon.createStatement();

		        if (tgtTableName == null)
		        {
		          if ("Y".equals(replaceSpChars)) {
		            srcTab = srcTableName;
		            if ((encloseObjectVal != null) && (!("OBJECT_NAME".equals(encloseObjectVal)))) {
		              srcTab = srcTab.substring(1, srcTab.length());
		              srcTab = srcTab.substring(0, srcTab.length() - 1);
		            }
		            srcTab = replaceSpecialChars(repCon, srcTab);

		            strBuf.append(new StringBuilder().append("CREATE TABLE ").append(targetOwner).append(".").append(srcTab).append("_H").append("(").toString());
		          } else {
		            strBuf.append(new StringBuilder().append("CREATE TABLE ").append(targetOwner).append(".").append(srcTableName).append("_H").append("(").toString());
		          }
		        }
		        else {
		          strBuf.append(new StringBuilder().append("CREATE TABLE ").append(targetOwner).append(".").append(tgtTableName).append("(").toString());
		        }
		       
		        int precis = 0;
		        int scale = 0;
		        
		        String columnDef = " ";//默认值

		        String colTypes = null;
		        String colDtypes = null;
		        String strDataTypeQuery = null;



		        for (int i = 1; i <= srcRSMD.getColumnCount(); ++i)
		        {
		          String srcColDataType = srcRSMD.getColumnTypeName(i);
		          
		        //  System.out.println(">>>>>srcColDataType===:"+srcColDataType);
		          
		          int dataTypeNo = srcRSMD.getColumnType(i);

		          boolean identityFlag = false;
		          
		          if ((indentityColumn != null) && (indentityColumn.equalsIgnoreCase(srcRSMD.getColumnName(i)))) {
		            identityFlag = true;
		          }

		          precis = srcRSMD.getPrecision(i);
		          scale = srcRSMD.getScale(i);
		          

		         
		          String columnName;
		         

		          EDMSUtils.logMessages(this.uLogger, new StringBuilder().append("Helper.java: DATYPE :").append(srcRSMD.getColumnType(i)).toString(), 2);
		          EDMSUtils.logMessages(this.uLogger, new StringBuilder().append("Helper.java: Column Name :").append(srcRSMD.getColumnName(i)).toString(), 2);
		          EDMSUtils.logMessages(this.uLogger, new StringBuilder().append("Helper.java: Column Type Name :").append(srcRSMD.getColumnTypeName(i)).toString(), 2);

		          EDMSUtils.logMessages(this.uLogger, new StringBuilder().append("Helper.java: Precision :").append(precis).toString(), 2);


		          if ((precis <= 0) && (!("SYBASE".equalsIgnoreCase(tgtDB))) && (!("SQL".equalsIgnoreCase(srcDB)))) {
		            if (dataTypeNo == -3) {
		              dbmd = srcCon.getMetaData();
		              columnName = srcRSMD.getColumnName(i);

		              if ("Y".equals(replaceSpChars)) {
		                columnName = replaceSpecialChars(repCon, columnName);
		              }
		              
		              //周家术添加，Oracle数据库列名包含空格的，添加\"
		              if("ORACLE".equalsIgnoreCase(srcDB)) {
		            	  if(((columnName.indexOf(" ")>=0) && (columnName.indexOf("\"")<0))||"SHARE".equals(columnName.toUpperCase())||"UID".equals(columnName.toUpperCase())) {
		            		  columnName = "\"" + columnName + "\"";
		            	  }
		              }
		              //结束替换

		              ResultSet rsDBMetaData = dbmd.getColumns(null, null, srcTableName, columnName);
		              while ((rsDBMetaData != null) && (rsDBMetaData.next())) {
		                precis = rsDBMetaData.getInt("COLUMN_SIZE");
		             //   columnDef = rsDBMetaData.getString("COLUMN_DEF");
		              }
		              if (rsDBMetaData != null) rsDBMetaData.close(); rsDBMetaData = null;
		            } else {
		              scale = 0;
		            }

		          }

		          
		         
		//===========================

		          columnName = srcRSMD.getColumnName(i);

		          if ("Y".equals(replaceSpChars)) {
		            columnName = replaceSpecialChars(repCon, columnName);
		          }


		          //结束替换

		            addChar = "";
		      

		         
		            strBuf.append(" ").append(columnName).append(" ").append(srcColDataType);
		        

		          if ((precis > 0) && (!("DATE".equalsIgnoreCase(srcColDataType))) 
		          		&& (!("DATETIME".equalsIgnoreCase(srcColDataType))) && (!("TIMESTAMP".equalsIgnoreCase(srcColDataType))))
		          {
		            if (scale > 0)
		          	  *//*****************liyang20160531(小数长度大于数据长度时不设值)***************************//*
		          	if(precis<=scale&&"MYSQL".equalsIgnoreCase(srcDB)&&("DOUBLE".equalsIgnoreCase(srcColDataType)||"FLOAT".equalsIgnoreCase(srcColDataType)||"TIME".equalsIgnoreCase(srcColDataType))){
		          		strBuf.append("");
		          	*//************************end***********************************//*
		          	}else{
		          		strBuf.append("(").append(precis).append(",").append(scale).append(")");
		          	}
		              
		            else {
		          	  if("DB2".equalsIgnoreCase(tgtDB) && "VARCHAR FOR BIT DATA".equalsIgnoreCase(srcColDataType)){
		          		  String tmpStr = strBuf.toString();
		          		  tmpStr = tmpStr.replaceAll("VARCHAR FOR BIT DATA", "VARCHAR("+ precis +" ) FOR BIT DATA");
		          		  strBuf = new StringBuilder(tmpStr);
		          		//  System.out.println("-1--------------+++++="+strBuf.toString());
		          	  }else if("DB2".equalsIgnoreCase(tgtDB) && "CHAR FOR BIT DATA".equalsIgnoreCase(srcColDataType)){
		          		  String tmpStr = strBuf.toString();
		          		  tmpStr = tmpStr.replaceAll("CHAR FOR BIT DATA", "CHAR("+ precis +" ) FOR BIT DATA");
		          		  strBuf = new StringBuilder(tmpStr);
		          		//  System.out.println("-1--------------+++++="+strBuf.toString());
		          	  }else{
		          		  *//*********liyang 20160531(UNSIGNED时，不设置字段长度)************//*
		          		 
		          		  *//*************end**********************//*
		          			  strBuf.append("(").append(precis).append(new StringBuilder().append(" ").append(addChar).append(")").toString());
		          		
		          		  

		          	  }
		            }
		          }
		          //System.out.println("-----3----------+++++="+strBuf.toString());
		         
		          if(null!=columnDef && !columnDef.trim().equals("")){
		          	
		          		strBuf.append(" DEFAULT ").append(columnDef).append(" ");
		          }
		          
		          if (identityFlag)
		            strBuf.append(new StringBuilder().append((srcRSMD.isNullable(i) == 0) ? " NOT NULL " : " ").append(identityStr).append(",").toString());
		          else {
		            strBuf.append(new StringBuilder().append((srcRSMD.isNullable(i) == 0) ? " NOT NULL " : " ").append(",").toString());
		          }
//		          System.out.println(">>strBuf===5===:"+strBuf.toString());
		        }

		        String pQuery = new StringBuilder().append("SELECT VALUE FROM hd_PARAMETERS WHERE NAME='TARGET_TABLE_PURGE_COLUMNS' AND KB_ID=").append(this.cbKbId).toString();
		       // System.out.println(pQuery);
		        String value = null;
		        repStmt = repCon.createStatement();
		        EDMSUtils.logMessages(this.uLogger, new StringBuilder().append("[Helper.java] targetTableCreation():Trying to execute query= ").append(pQuery).toString(), 3);
		     //   EDMSUtils.logMessages(this.uLogger, new StringBuilder().append("[Helper.java] targetTableCreation():Trying to execute query= ").append(pQuery).toString());
		        repRs = repStmt.executeQuery(pQuery);

		        if ((repRs != null) && (repRs.next())) {
		          value = repRs.getString(1);
		        }

		        if (repStmt != null) repStmt.close(); repStmt = null;
		        if (srcStmt != null) srcStmt.close(); srcStmt = null;

		        String ucmUrlCol = new StringBuilder().append("SELECT VALUE FROM hd_PARAMETERS WHERE NAME='EDMS_UCM_URL_COLUMN_REQUIRED' AND KB_ID=").append(this.cbKbId).toString();
		      //  System.out.println("============"+ucmUrlCol);
		        String urlVal = null;
		        repStmt = repCon.createStatement();
		        EDMSUtils.logMessages(this.uLogger, new StringBuilder().append("[Helper.java] targetTableCreation():Trying to execute query= ").append(ucmUrlCol).toString(), 3);
		        repRs = repStmt.executeQuery(ucmUrlCol);

		        if ((repRs != null) && (repRs.next())) {
		          urlVal = repRs.getString(1);
		        }
		        EDMSUtils.logMessages(this.uLogger, new StringBuilder().append("[Helper.java] targetTableCreation():target vender is ").append(tgtDB).toString(), 3);

		        if ("Y".equals(value)) {



		      	  
		        	 //周家术修改，去掉hd_RETENTION_APPLIED字段
//		           strBuf.append("PURGE_SEQ_ID DECIMAL(8,0), PURGE_DATE TIMESTAMP, hd_RETENTION_APPLIED VARCHAR(1) )");
		             strBuf.append("PURGE_SEQ_ID DECIMAL(8,0), PURGE_DATE TIMESTAMP");

		           strBuf.append(")");
		           //周家术添加，去掉SMALLINT INTEGER 等字段格式后面的 (5 )字符数
		           String strTableDef = strBuf.toString();
		           strTableDef = strTableDef.replaceAll(" LONG GRAPHIC", " LONG VARGRAPHIC");
					   String[] coltmpTypes = {"INTEGER","SMALLINT","BIGINT","LONG VARCHAR","LONG VARGRAPHIC","REAL","DOUBLE","TIME"};
					   
					   for (int i=0;i<coltmpTypes.length;i++) {
						   int nStartIndex = strTableDef.indexOf("(");
						   int ntmpIndex = strTableDef.indexOf(coltmpTypes[i]+"(", nStartIndex);
						   int ntmpendIndex = 0;
						   int nFlagControl = 0;
						   while(ntmpIndex>0) {
							   nFlagControl++;
							   ntmpendIndex = strTableDef.indexOf(" )", ntmpIndex);
							   if(ntmpendIndex <0 ) {
								   break;
							   }else{
								   String tempStr = strTableDef.substring(ntmpIndex, ntmpendIndex+2);
								   tempStr = tempStr.replaceAll("\\(", "\\\\(");
								   tempStr = tempStr.replaceAll("\\)", "\\\\)");
								   strTableDef = strTableDef.replaceAll(tempStr, coltmpTypes[i]);
							   }
							   ntmpIndex = strTableDef.indexOf(coltmpTypes[i]+"(", nStartIndex);
							   if(nFlagControl >=1000) {
								   break;
							   }
						   }
					   }
					   strBuf = null;
					   strBuf = new StringBuilder(strTableDef);
					   if(("".equalsIgnoreCase(strDefaultTS)) || ("N".equalsIgnoreCase(strDefaultTS))) {
						   //
					   }else {
						   strBuf = strBuf.append(" DATA CAPTURE NONE IN " + strDefaultTS + " INDEX IN " + strDefaultTS);
					   }
		           //结束添加
		         
		        	
		        } else {
		            strBuf.deleteCharAt(strBuf.lastIndexOf(","));
		            strBuf.append(")");
		        	//周家术添加
		        	if ("GREENPLUM".equalsIgnoreCase(tgtDB)) {
		                String strTableDef = strBuf.toString();
		                strTableDef = strTableDef.replaceAll(" int4(10 )", " integer");
		    			strBuf = null;
		    			strBuf = new StringBuilder(strTableDef);
		              }
		             else if ("DB2".equalsIgnoreCase(tgtDB) || "AS400".equalsIgnoreCase(tgtDB)) {           	  
		               String strTableDef = strBuf.toString();
		               strTableDef = strTableDef.replaceAll(" LONG GRAPHIC", " LONG VARGRAPHIC");
		   			   String[] coltmpTypes = {"INTEGER","SMALLINT","BIGINT","LONG VARCHAR","LONG VARGRAPHIC","REAL","DOUBLE","TIME"};
		   			   
		   			   for (int i=0;i<coltmpTypes.length;i++) {
		   				   int nStartIndex = strTableDef.indexOf("(");
		   				   int ntmpIndex = strTableDef.indexOf(coltmpTypes[i]+"(", nStartIndex);
		   				   int ntmpendIndex = 0;
		   				   int nFlagControl = 0;
		   				   while(ntmpIndex>0) {
		   					   nFlagControl++;
		   					   ntmpendIndex = strTableDef.indexOf(" )", ntmpIndex);
		   					   if(ntmpendIndex <0 ) {
		   						   break;
		   					   }else{
		   						   String tempStr = strTableDef.substring(ntmpIndex, ntmpendIndex+2);
		   						   String tempStr2 = strTableDef.substring(ntmpIndex-1, ntmpendIndex+2);
		   						   if(!tempStr2.startsWith(" " + coltmpTypes[i])){//针对ENTERPRISEBELONG VARCHAR(18 ) ,不替换
		   							 break;
		   						   }
		   						   tempStr = tempStr.replaceAll("\\(", "\\\\(");
		   						   tempStr = tempStr.replaceAll("\\)", "\\\\)");
		   						   strTableDef = strTableDef.replaceAll(tempStr, coltmpTypes[i]);
		   					   }
		   					   ntmpIndex = strTableDef.indexOf(coltmpTypes[i]+"(", nStartIndex);
		   					   if(nFlagControl >=1000) {
		   						   break;
		   					   }
		   				   }
		   			   } 
		   			   strBuf = null;
		   			   strBuf = new StringBuilder(strTableDef);
		   			   if(("".equalsIgnoreCase(strDefaultTS)) || ("N".equalsIgnoreCase(strDefaultTS))) {
		   				   //
		   			   }else {
		   				   strBuf = strBuf.append(" DATA CAPTURE NONE IN " + strDefaultTS + " INDEX IN " + strDefaultTS);
		   			   }
		             }
		        	//结束添加         
		        }

		        this.errStep = "trying to excute target table create statement ";
		        this.errCode = "SE-7046";
		        //如果源库位sql server 数据库则需要将字段类型（数字类型不需要定义长度）所以replace掉
		        //zxs
		        
		      
		         String fquery = strBuf.toString();
		        
		        if(null!=tablespaces && tablespaces.length()>=1){
		        	fquery = fquery+" in "+tablespaces;
		        }
		        
		        EDMSUtils.logMessages(this.uLogger, new StringBuilder().append("[Helper.java] targetTableCreation():  Query returning to create target table is: ").append(fquery).toString(), 3);
		        
		        EDMSUtils.logMessages(this.uLogger, new StringBuilder().append("[Helper.java] targetTableCreation():  Query returning to create target table SQL==: ").append(fquery).toString());
//		        System.out.println("PPPPPPPPP"+fquery);
		        tgtStmt.execute(fquery);
		      }

		      flag = true;
		    }
		    catch (Exception e)
		    {
		      flag = false;//》》》》》》》》》》》》》》》》》》》》》》》》》》》》》》》》》》》》》》》》
		      e.printStackTrace();
		      EDMSUtils.logMessages(this.uLogger, new StringBuilder().append("[Helper.java] targetTableCreation() Exception while ").append(this.errStep).append(" preparing Create Statement for Target table").append(e.toString()).toString(), e);
		      setProcessStatus("FAILURE");
		      setErrCode(this.errCode);
		      setErrStep(this.errStep);

		      this.errReason = e.toString();
		      this.errReason = this.errReason.replaceAll("\n", "");
		      this.errReason = this.errReason.replaceAll("'", "");
		      this.errReason = this.errReason.replaceAll("\"", "");
		      setReason(this.errReason);
		    }
		    finally
		    {
		      try {
		        if (repRs != null) repRs.close(); repRs = null;
		        if (srcRs != null) srcRs.close(); srcRs = null;

		        EDMSUtils.releaseResources(null, stmtDt, rstDt);

		        if (repStmt != null) repStmt.close(); repStmt = null;
		        if (srcStmt != null) srcStmt.close(); srcStmt = null;
		        if (tgtRs != null) tgtRs.close(); tgtRs = null;
		        if (tgtStmt != null) tgtStmt.close(); tgtStmt = null;
		      }
		      catch (Exception e)
		      {
		        EDMSUtils.logMessages(this.uLogger, new StringBuilder().append("[Helper.java] targetTableCreation() Exception while releasing resource:").append(e.toString()).toString(), e);
		        setProcessStatus("FAILURE");
		        setErrCode(this.errCode);
		        setErrStep(this.errStep);

		        this.errReason = e.toString();
		        this.errReason = this.errReason.replaceAll("\n", "");
		        this.errReason = this.errReason.replaceAll("'", "");
		        this.errReason = this.errReason.replaceAll("\"", "");
		        setReason(this.errReason);
		      }
		    }

		    return flag;
		  
		*/
			
			return null;
		}

		public static long getSourceCount(String isSysCount, String tableOwner,
				String tableName, Connection con) throws SQLException {
			String queryCountSql = "";
			if ("Y".equals(isSysCount)) {
				queryCountSql = "SELECT card NUM_ROWS FROM SYSIBM.SYSTABLES WHERE CREATOR ='"
						+ tableOwner + "' AND NAME='" + tableName + "'";
			} else {
				queryCountSql = "SELECT count(1) FROM \"" + tableOwner + "\".\""
						+ tableName + "\"";
			}

			long tabCount = DBUtils.queryCount(queryCountSql, con);
			if("Y".equals(isSysCount) && tabCount<=0){
				tabCount = DBUtils.queryCount("SELECT count(1) FROM \"" + tableOwner + "\".\""
						+ tableName + "\"", con);
			}
			return tabCount;
		}
		
		public static long getSourceCountByCondition(String tableOwner,
				String tableName, Connection con,String condition) throws SQLException {
			String queryCountSql = "SELECT count(*) FROM (SELECT * FROM \"" + tableOwner + "\".\""	+ tableName + "\"" + condition+")";
			long tabCount = DBUtils.queryCount(queryCountSql, con);
			return tabCount;
		}
}
