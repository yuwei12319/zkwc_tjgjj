package com.structure.oracle.mask; 

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;

import org.apache.log4j.Logger;

import com.core.mask.DbStruMigDbTask;
import com.core.mask.TableTaskManager;
import com.core.mask.TaskManager;
import com.core.pool.ThreadPool;
import com.core.utils.FileUtils;
import com.oracle.utils.OracleBroker;
import com.zhhr.dao.TaskMapper;
import com.zhhr.dao.TaskTabownerRelationMapper;
import com.zhhr.dao.TaskTableSpaceReleationMapper;
import com.zhhr.entity.DbStructure;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.entity.TaskHis;
import com.zhhr.entity.TaskTableSpaceReleation;
import com.zhhr.entity.TaskTabownerRelation;
import com.zhhr.entity.Users;
import com.zhhr.util.SpringUtil;

public class OracleStruMigOracleTask extends DbStruMigDbTask
{
	
	Logger logger = Logger.getLogger(OracleStruMigOracleTask.class);
	HashMap<String,String> tableOwnerMap = new HashMap<String,String>();
	HashMap<String,String> tableSpaceMap = new HashMap<String,String>();
	Connection sourceConn;
	Connection targetConn;
	DbStructure ds;
	List<TaskTableSpaceReleation> ttsmList ;
	List<TaskTabownerRelation> ttrList ;
	TaskTabownerRelation ttr = null;
	TaskTableSpaceReleation ttsr = null;
	Statement stmt = null;

	Task task = null;
	TableTask tableTask = null;
	ThreadPool pool = null;
	Users users = null;
	List rss = new ArrayList();

	boolean isTaskRun = false; // 任务线程池
	boolean isTableTaskRun = false; // 表任务线程池
	String realPath = null;
	
	boolean startFlag=true;//启动任务的开关,启动是执行除了成功之外的
	public OracleStruMigOracleTask(ThreadPool pool, Task task, DbStructure ds, Users users,String realPath,Boolean flag) {
		this.pool = pool;
		this.task = task;
		this.ds = ds;
		this.users = users;
		this.isTaskRun = true;
		this.realPath = realPath;
		this.startFlag = true;
	}

//	public int getThreadRowNum() {
//		int threadRowNum = 500000;
//		return threadRowNum;
//	}

	@Override
	public Connection getDbConnection(String sourceTargetId) {
		OracleBroker ob = new OracleBroker();
		Connection conn = ob.getOracleConnById(sourceTargetId);
		return conn;
	}
	/**
	 * //颠倒删除顺序
	 * @param conws
	 * @return
	 */
	public String[] getConws_B(String[] conws_b){
		int len = conws_b.length;  
  		for(int i=0;i<len/2;i++){  
  			String tmp = conws_b[i];  
  			conws_b[i] = conws_b[len-1-i];  
  			conws_b[len-1-i] = tmp;  
  		} 
  		return conws_b;
	}
	/**
	 * 调整数据库结构sql导出顺序，并替换为结构名称
	 * @param conws_c
	 * @return
	 */
	public String[] getConws_C(String[] conws_c){
		int temp; 
		for (int i = 0; i < conws_c.length; i++) { 
	    	for (int j = i+1; j < conws_c.length; j++) { 
	    		if (Integer.valueOf(conws_c[i]) > Integer.valueOf(conws_c[j])) { 
                    temp = Integer.valueOf(conws_c[i]); 
                    conws_c[i] = conws_c[j]; 
                    conws_c[j] = String.valueOf(temp);  // 两个数交换位置 
                }         
	        }
	    } 
		for (int i = 0; i < conws_c.length; i++) { 
	    	if ("11".equals(conws_c[i])) {//SEQUENCE
	    		conws_c[i] = "SEQUENCE";
			} else if ("12".equals(conws_c[i])) {//TABLE
				conws_c[i] = "TABLE";
			} else if ("13".equals(conws_c[i])) {//PRMARY KEY
				conws_c[i] = "PKEY";
			} else if ("21".equals(conws_c[i])) {//VIEW
				conws_c[i] = "VIEW";
			} else if ("31".equals(conws_c[i])) {//PROCEDURE OR FUNCTION
				conws_c[i] = "FUNCTION OR PROCEDURE";
			} else if ("32".equals(conws_c[i])) {//PACKAGE
				conws_c[i] = "PACKAGE";
			} else if ("41".equals(conws_c[i])) {//TRIGGER
				conws_c[i] = "TRIGGER";
			} else if ("42".equals(conws_c[i])) {//INDEX
				conws_c[i] = "INDEX";
			} else if ("43".equals(conws_c[i])) {//FOREIGN KEY
				conws_c[i] = "FKEY";
			} else if ("44".equals(conws_c[i])) {//MATERIALIZED VIEW
				conws_c[i] = "MATERIALIZED VIEW";
			} 
	    }
  		return conws_c;
	}
	@SuppressWarnings("unchecked")
	public LinkedList prepareThread(String source_Owner) {

		return null;
	}

	/**
	 * 导出目标库Drop语句
	 * @param conws
	 * @return
	 */
	public int readDropList(String targetOraName,String[] conws)
  	{
		int numd = 0;
  		logger.info("OracleStruMigOracleTask.java:entered into readDropList(): ");
  		//颠倒删除顺序
//  		int len = conws.length;  
//  		for(int i=0;i<len/2;i++){  
//  			String tmp = conws[i];  
//  			conws[i] = conws[len-1-i];  
//  			conws[len-1-i] = tmp;  
//  		} 
	//    Statement stmt = null;
	    ResultSet rs = null;
	    String conwsr = null;
	    String dropstr = null;
	    try{
		    if(stmt!=null){
		    	stmt.close();
		    	stmt = null;
  	  		}
		    stmt = targetConn.createStatement();
		    String sql = "";
//	  	    if(this.targetMoveOwnerN>1){
//	  	    	for(int w=0;w<this.targetMoveOwnerN;w++){
//	  	    		if(!targetMoveOwnerL.contains((String)this.targetMoveOwner[w])){
//	  	    			targetMoveOwnerL.add((String)this.targetMoveOwner[w]);
//	  	    		}
//	  	    	}
//	  	    }
		    
		    for (int i = 0; i < conws.length; ++i)
		    {
		    	conwsr = conws[i];
		    	if ("FKEY".equalsIgnoreCase(conwsr)) {//外键
		        	//外键约束
		        	sql = "Select b.table_name,b.column_name,a.table_name,a.constraint_name,a.column_name,a.owner " +
					"From (Select a.owner,a.constraint_name,b.table_name,b.column_name,a.r_constraint_name " +
					"From dba_constraints a, dba_cons_columns b Where a.constraint_type = 'R' " +
					"And a.constraint_name = b.constraint_name) a, " +
					"(Select Distinct a.r_constraint_name, b.table_name, b.column_name " +
					"From dba_constraints a, dba_cons_columns b " +
					"Where a.constraint_type = 'R' And a.r_constraint_name = b.constraint_name) b " +
					"Where a.r_constraint_name = b.r_constraint_name and a.owner = '"+targetOraName+"'";
		        	rs = stmt.executeQuery(sql);
		        	String z_table_name = "";//主键表名
        			String w_table_name = "";//外键表名
		        	while (rs.next()) {
		        		z_table_name = rs.getString(1);
        				w_table_name = rs.getString(3);
		        		rss.add(" ALTER TABLE \""+rs.getString(6)+"\".\""+w_table_name+"\" DROP CONSTRAINT "+rs.getString(4)+" \n ");  
		        		numd++;
		        	}
		        } else if ("TABLE".equalsIgnoreCase(conwsr)) {//TABLE
		        	
		        	//表
		        	sql = " SELECT 'DROP TABLE ' ||' \""+targetOraName+"\".'||'\"'||OBJECT_NAME ||'\"'||' '||chr(13)||chr(10) FROM DBA_OBJECTS WHERE OWNER = '"+targetOraName+"' AND OBJECT_TYPE='TABLE' ";
		        	rs = stmt.executeQuery(sql);
		        	while (rs.next()) {
		        		dropstr = rs.getString(1);
		        		rss.add(dropstr);  
		        		numd++;
		        	}
		        	//簇
		        	sql = " SELECT 'DROP CLUSTER ' ||' \""+targetOraName+"\".'||'\"'||OBJECT_NAME ||'\"'||' '||chr(13)||chr(10) FROM DBA_OBJECTS WHERE OWNER = '"+targetOraName+"' AND OBJECT_TYPE='CLUSTER' ";
		        	rs = stmt.executeQuery(sql);
		        	while (rs.next()) {
		        		dropstr = rs.getString(1);
		        		rss.add(dropstr);  
		        		numd++;
		        	}
		        } else if("INDEX".equalsIgnoreCase(conwsr)){
		        	sql = " SELECT UNIQUENESS,OWNER,TABLE_OWNER,TABLE_NAME,INDEX_NAME FROM DBA_INDEXES WHERE OWNER = '"+targetOraName+"' ";
		        	rs = stmt.executeQuery(sql);
		        	String uniques = "";
		        	while (rs.next()) {
		        		uniques = rs.getString(1);
		        		if("UNIQUE".equalsIgnoreCase(uniques)){
		        			rss.add(" ALTER TABLE \""+rs.getString(2)+"\".\""+rs.getString(4)+"\" DROP CONSTRAINT \""+rs.getString(5)+"\"  ");
		        			rss.add(" DROP INDEX \""+rs.getString(2)+"\".\""+rs.getString(5)+"\" ");
			        		numd++;
		        		}else{
		        			rss.add(" DROP INDEX \""+rs.getString(2)+"\".\""+rs.getString(5)+"\" ");
			        		numd++;
		        		}
		        		
		        	}
		        } else if("VIEW".equalsIgnoreCase(conwsr)) {//VIEW
		        	//VIEW 视图
		        	sql = " SELECT 'DROP VIEW ' ||' \""+targetOraName+"\".'||'\"'||OBJECT_NAME ||'\"'||' '||chr(13)||chr(10) FROM DBA_OBJECTS WHERE OWNER = '"+targetOraName+"' AND OBJECT_TYPE='VIEW' ";
		        	rs = stmt.executeQuery(sql);
		        	while (rs.next()) {
		        		dropstr = rs.getString(1);
		        		rss.add(dropstr);
		        		numd++;
		        	}
		        } else if("MATERIALIZED VIEW".equalsIgnoreCase(conwsr)) {//MATERIALIZED VIEW
		        	//MATERIALIZED VIEW 物化视图
		        	sql = " SELECT 'DROP MATERIALIZED VIEW ' ||' \""+targetOraName+"\".'||'\"'||OBJECT_NAME ||'\"'||' '||chr(13)||chr(10) FROM DBA_OBJECTS WHERE OWNER = '"+targetOraName+"' AND OBJECT_TYPE='MATERIALIZED VIEW' ";
		        	rs = stmt.executeQuery(sql);
		        	while (rs.next()) {
		        		dropstr = rs.getString(1);
		        		rss.add(dropstr);
		        		numd++;
		        	}
		        } else if("PROCEDURE OR FUNCTION".equalsIgnoreCase(conwsr)) {//MATERIALIZED VIEW
		        	sql = " SELECT 'DROP PROCEDURE ' ||' \""+targetOraName+"\".'||'\"'||OBJECT_NAME ||'\"'||' '||chr(13)||chr(10) FROM DBA_OBJECTS WHERE OWNER = '"+targetOraName+"' AND OBJECT_TYPE='"+conwsr+"' ";
		        	rs = stmt.executeQuery(sql);
		        	while (rs.next()) {
		        		dropstr = rs.getString(1);
		        		rss.add(dropstr);
		        		numd++;
		        	}
		        	
				    sql = " SELECT 'DROP FUNCTION ' ||' \""+targetOraName+"\".'||'\"'||OBJECT_NAME ||'\"'||' '||chr(13)||chr(10) FROM DBA_OBJECTS WHERE OWNER = '"+targetOraName+"' AND OBJECT_TYPE='"+conwsr+"' ";
		        	rs = stmt.executeQuery(sql);
		        	while (rs.next()) {
		        		dropstr = rs.getString(1);
		        		rss.add(dropstr);
		        		numd++;
		        	}
		        } else {//
		        	sql = " SELECT 'DROP "+conwsr+" ' ||' \""+targetOraName+"\".'||'\"'||OBJECT_NAME ||'\"'||' '||chr(13)||chr(10) FROM DBA_OBJECTS WHERE OWNER = '"+targetOraName+"' AND OBJECT_TYPE='"+conwsr+"' ";
		        	rs = stmt.executeQuery(sql);
		        	while (rs.next()) {
		        		dropstr = rs.getString(1);
		        		rss.add(dropstr);
		        		numd++;
		        	}
		        } 
		    }
		    stmt.close();
		    targetConn.close();
	    } catch (SQLException e) {
	    	e.printStackTrace();
	    	logger.error("导出目标库Drop语句报错"+conwsr+";"+e);
	    } finally {
	    	try {
	    		if (stmt != null) {
	    			stmt.close();
	    		}
	    		if (targetConn != null)
	    			targetConn.close();
	    	}
	    	catch (SQLException e) {
	    		e.printStackTrace();
	    	}
	    }
	    logger.info("OracleStruMigOracleTask.java: exited readDropList()");
	    return numd;
  	}	  	
	/**
     * 读取源库结构名称
     * @param conwstr
     * @param oraclename
     * @param conn
     * @return
     */
    public List readObjectnamesList(String conwstr,String oraclename)
    {
  	  	logger.info("OracleStruMigOracleTask.java:entered into readObjectnamesList(): ");
  	  	List rssname = new ArrayList();
  	  	int rssnamen = 0;
  	  	try {
  	  		if(stmt!=null){
  	  			stmt = null;
  	  		}
  	  		stmt = sourceConn.createStatement();
  	  		
  	  		ResultSet rs = null;
  	  		String sql = "";
  	  		if ("TABLE".equalsIgnoreCase(conwstr)) {//TABLE
      			//簇
  	  			sql = " SELECT CLUSTER_NAME FROM DBA_CLUSTERS WHERE OWNER = '"+oraclename+"' ";
  	  			rs = stmt.executeQuery(sql);
  	  			while (rs.next()) {
  	  				rssname.add(rs.getString(1)+"~%~"+"CLUSTER");  
  	  				rssnamen++;
  	  			}
  	  			//表
  	  			sql = " SELECT TABLE_NAME FROM DBA_TABLES WHERE OWNER = '"+oraclename+"' ";
  	  			rs = stmt.executeQuery(sql);
  	  			while (rs.next()) {
  	  				rssname.add(rs.getString(1)+"~%~"+"TABLE");  
  	  				rssnamen++;
  	  			}
	        } else if ("VIEW".equalsIgnoreCase(conwstr)) {//VIEW
	        	//视图
	        	sql = " SELECT VIEW_NAME FROM DBA_VIEWS WHERE OWNER = '"+oraclename+"' ";
	        	rs = stmt.executeQuery(sql);
	        	while (rs.next()) {
	        		rssname.add(rs.getString(1)+"~%~"+"VIEW");  
	        		rssnamen++;
	        	}
	        	//物化视图
//	        	sql = " SELECT OBJECT_NAME FROM DBA_OBJECTS WHERE OWNER = '"+oraclename+"' AND OBJECT_TYPE = 'MATERIALIZED VIEW' ";
//	        	rs = stmt.executeQuery(sql);
//	        	while (rs.next()) {
//	        		rssname.add(rs.getString(1)+"~%~"+"MATERIALIZED VIEW");  
//	        		rssnamen++;
//	        	}
	        } else if("MATERIALIZED VIEW".equalsIgnoreCase(conwstr)) {//MATERIALIZED VIEW
		        //物化视图
		        sql = " SELECT OBJECT_NAME FROM DBA_OBJECTS WHERE OWNER = '"+oraclename+"' AND OBJECT_TYPE = 'MATERIALIZED VIEW' ";
		        rs = stmt.executeQuery(sql);
		        while (rs.next()) {
		        	rssname.add(rs.getString(1)+"~%~"+"MATERIALIZED VIEW");  
		        	rssnamen++;
		        }
		    } else if ("FUNCTION OR PROCEDURE".equalsIgnoreCase(conwstr)) {//FUNCTION OR PROCEDURE
	        	sql = "SELECT OBJECT_NAME,OBJECT_TYPE FROM  DBA_OBJECTS WHERE OWNER = '"+oraclename+"' AND (OBJECT_TYPE='FUNCTION' OR OBJECT_TYPE='PROCEDURE') ORDER BY OBJECT_ID ";
	        	rs = stmt.executeQuery(sql);
	        	while (rs.next()) {
	        		rssname.add(rs.getString(1)+"~%~"+rs.getString(2));  
	        		rssnamen++;
	        	}
	        } else if ("PACKAGE".equalsIgnoreCase(conwstr)) {//PACKAGE
		    	sql = " SELECT DISTINCT( NAME) FROM ALL_SOURCE WHERE TYPE = 'PACKAGE' AND OWNER='"+oraclename+"'";
		    	rs = stmt.executeQuery(sql);
		    	while (rs.next()) {
		    		rssname.add(rs.getString(1)+"~%~"+"PACKAGE");  
		    		rssnamen++;
		    	}
	        } else if ("TRIGGER".equalsIgnoreCase(conwstr)) {//TRIGGER
	        	sql = " SELECT TRIGGER_NAME FROM DBA_TRIGGERS  WHERE OWNER='"+oraclename+"' ";
	        	rs = stmt.executeQuery(sql);
	        	while (rs.next()) {
	        		rssname.add(rs.getString(1)+"~%~"+"TRIGGER");  
	        		rssnamen++;
	        	}
	        } else if ("SEQUENCE".equalsIgnoreCase(conwstr)) {//SEQUENCE
	        	sql = " SELECT SEQUENCE_NAME FROM DBA_SEQUENCES WHERE SEQUENCE_OWNER='"+oraclename+"' ";
	        	rs = stmt.executeQuery(sql);
	        	while (rs.next()) {
	        		rssname.add(rs.getString(1)+"~%~"+"SEQUENCE");  
	        		rssnamen++;
	        	}
	        } else if ("SYNONYM".equalsIgnoreCase(conwstr)) {//SYNONYMj
	        	sql = " SELECT SYNONYM_NAME FROM DBA_SYNONYMS  WHERE OWNER='"+oraclename+"' ";
	        	rs = stmt.executeQuery(sql);
	        	while (rs.next()) {
	        		rssname.add(rs.getString(1)+"~%~"+"SYNONYM");  
	        		rssnamen++;
	        	}
	        } else if ("INDEX".equalsIgnoreCase(conwstr)) {//INDEX
	        	sql = " SELECT INDEX_NAME FROM  DBA_INDEXES WHERE OWNER='"+oraclename+"' ";
	        	rs = stmt.executeQuery(sql);
	        	while (rs.next()) {
	        		rssname.add(rs.getString(1)+"~%~"+"INDEX");  
	        		rssnamen++;
	        	}
	        } else if ("TYPE".equalsIgnoreCase(conwstr)) {//TYPE 
	        	sql = " SELECT OBJECT_NAME FROM  DBA_OBJECTS WHERE OWNER='"+oraclename+"' AND OBJECT_TYPE='TYPE' " ;
	        	rs = stmt.executeQuery(sql);
	        	while (rs.next()) {
	        		rssname.add(rs.getString(1)+"~%~"+"TYPE");  
	        		rssnamen++;
	        	}
	        }
  	  		stmt.close();

//      	conn.close();
  	  	} catch (SQLException e) {
  	  		e.printStackTrace();
  	  		logger.error("读取源库结构名称报错"+conwstr+";"+e);
  	  	} finally {
  	  		try {
  	  			if (stmt != null) {
  	  				stmt.close();
  	  			}
//          if (conn != null)
//            conn.close();
  	  		}
  	  		catch (SQLException e) {
  	  			e.printStackTrace();
  	  		}
  	  	}
  	  	logger.info("OracleStruMigOracleTask.java: exited readObjectnamesList():导出用户"+oraclename+"结构"+conwstr+"数量名称总数 " + rssnamen);
  	  	return rssname;
    }	  	
	/**
	   * 获取源库结构创建并整合drop语句
	   * @return
	   */
	public void readObjectsList()
	{
//	    Statement stmt = null;
	    ResultSet rs = null;
	    
	    List rssName = new ArrayList();
	    TaskTabownerRelation ttr = null;
	    logger.info("OracleStruMigOracleTask.java :entered into readObjectsList()");
	    
	    String conwstr = "";
	    long num = 0;
	    long wnum = 0;
	    long tcnum = 0;//表注释数
	    long ccnum = 0;//字段注释数
	    long success = 0;
	    long error = 0;
	    long numd = 0;
	    
	    String[] conws = ds.getOptKind().split(",");
	    getConws_C(conws);
//	    String[] oraclenamess = this.sourceTableOwner; 
//	    int oraclenamessn = oraclenamess.length;
	    String sourceOracleName = null;
	    String targetOracleName = null;
	    
//	    numd = rss.size();
	    try {
	    	sourceConn = getDbConnection(task.getSourceId());
	    	targetConn = getDbConnection(task.getTargetId());
	    	String sql = "";
	    	String objectName = "";
	    	String objectType = "";
//	    	for(int j=0;j<this.sourceTableOwnerN;j++){
	    	for(int j=0;j<ttrList.size();j++){
	        	ttr = (TaskTabownerRelation) ttrList.get(j);
	        	targetOracleName = ttr.getTargetTabowner().trim();//目标数据库用户名
	        	
	        	if(targetOracleName !=null && !"".equals(targetOracleName)){
	        		numd = numd + readDropList(targetOracleName,getConws_B(conws));
	        		getConws_B(conws);
	        	}
	        	sourceOracleName = ttr.getSourceTabowner().trim();
	        	if(sourceOracleName !=null && !"".equals(sourceOracleName)){
	        		
	        		for(int o=0;o<conws.length;o++){
	        			conwstr = conws[o];
	        			//读取一个用户名下的源库结构名称
		        		rssName = readObjectnamesList(conwstr,sourceOracleName);
		        		if(rssName!=null){
		        			num = num + rssName.size();
		        		}
		        		logger.info("OracleStruMigOracleTask.java:readObjectsList(): 源用户"+sourceOracleName+"存在结构个数:" + rssName.size());
		        		if(conwstr.equalsIgnoreCase("TRIGGER")){//如果为触发器，去掉语句后面的ALTER语句
		        			//如果为触发器，去掉语句后面的ALTER语句
		        			for(int i=0;i<rssName.size();i++){
			            		try{
			            			stmt = sourceConn.createStatement();
			            		}catch(Exception e){
			            			e.printStackTrace();
			            			if(sourceConn!=null){
			            				sourceConn.close();
			            			}
			            			sourceConn = getDbConnection(task.getSourceId());
			            			stmt = sourceConn.createStatement();
			            		}
			            		
			            		String[] objects = ((String)rssName.get(i)).split("~%~");
			            		objectName = objects[0];
			            		objectType = objects[1];
			            		try{
				            		if(rs!=null){
				            			rs.close();
				            			rs=null;
				            		}
				            		if("oracle12c".equalsIgnoreCase(ds.getSrcVer())||"oracle11g".equalsIgnoreCase(ds.getSrcVer())){
				            			sql = "begin " +
					        			"DBMS_METADATA.set_transform_param(DBMS_METADATA.session_transform, 'PRETTY', TRUE); " +
//					        			"DBMS_METADATA.set_transform_param(DBMS_METADATA.session_transform, 'SQLTERMINATOR', TRUE); " +
					        			"DBMS_METADATA.set_transform_param(DBMS_METADATA.session_transform, 'CONSTRAINTS', FALSE); " +
					        			"DBMS_METADATA.set_transform_param(DBMS_METADATA.session_transform, 'REF_CONSTRAINTS', FALSE); " +
					        			"DBMS_METADATA.set_transform_param(DBMS_METADATA.session_transform, 'CONSTRAINTS_AS_ALTER', FALSE); " +
					        			"DBMS_METADATA.set_transform_param(DBMS_METADATA.session_transform, 'STORAGE', FALSE); " +
					        			"DBMS_METADATA.set_transform_param(DBMS_METADATA.session_transform, 'TABLESPACE',TRUE ); " +
					        			"DBMS_METADATA.set_transform_param(DBMS_METADATA.session_transform, 'SEGMENT_ATTRIBUTES', TRUE); " +
					        			"end; ";
					            		boolean fla = stmt.execute(sql);
					            		logger.info("OracleStruMigOracleTask.java:readObjectsList():DBMS_METADATA.set_transform_param参数设置语句执行结果："+fla);
				            		}else {
		          						  sql = "begin " +
		          						  "DBMS_METADATA.set_transform_param(DBMS_METADATA.session_transform, 'REF_CONSTRAINTS', FALSE); " +//外键
		          						  "DBMS_METADATA.set_transform_param(DBMS_METADATA.session_transform, 'CONSTRAINTS', FALSE); " +//主键、索引
		          						  "end; ";
		          						  boolean fla = stmt.execute(sql);
			        	            	  logger.info("OracleStruMigOracleTask.java:readObjectsList1():DBMS_METADATA.set_transform_param参数设置语句执行结果："+fla);
		          					  }
			            			sql = "SELECT DBMS_METADATA.GET_DDL(U.OBJECT_TYPE, U.OBJECT_NAME,'"+sourceOracleName+"') FROM DBA_OBJECTS u where OWNER='"+sourceOracleName+"' AND U.OBJECT_NAME='"+objectName+"' AND " +
			        		  		" U.OBJECT_TYPE = '"+objectType+"' " ; 
			            			
			            			logger.info("OracleStruMigOracleTask.java:readObjectsList(): 导出创建语句SQL("+i+"):");
			            			rs = stmt.executeQuery(sql);
			            			if(rs==null){
			            				logger.info("OracleStruMigOracleTask.java:readObjectsList(): 查询创建结构语句为空");
			                		}else{
			                			while (rs.next()) {
			                				logger.info("OracleStruMigOracleTask.java:readObjectsList(): 创建结构名:" + rs.getString(1));
			                				String rsStr = rs.getString(1);
		                                	if (!"".equals(rsStr.trim())){
		                                		rsStr = rsStr.replaceAll("--.*\\n", "-- \n");
		                                	}
			                				String[] words = rsStr.split("create |CREATE ");

			                          	  	for (int k = 0; k < words.length; k++) {
			                          	  		if (!"".equals(words[k].trim())){
			                          	  			rss.add(" CREATE " + (words[k].split("ALTER "))[0]);
//			                          	  			rss.add("CREATE OR REPLACE TRIGGER \"TR_TEST\" before INSERT ON CUSTOMER11 FOR EACH ROW " +
//			                          	  					"begin " +
//			                          	  					"select test.nextval into :new.num  from dual; " +
//			                          	  					"end; ");
			                          	  		}
			                          	  	}
			                			}
			                		}
			                		stmt.close();
			                		stmt = null;
			            			success++;
			            		}catch(Exception e){
			            			e.printStackTrace();
			            			logger.error("OracleStruMigOracleTask.java:readObjectsList():导出创建语句异常SQL("+i+"):"+e);
			            			error++;
			            		}finally{
			            			if (stmt != null) {
			            				stmt.close();
			            		    }
			            			
			            		}
			            	}
		        		
		        		}else{
		        			for(int i=0;i<rssName.size();i++){
			            		try{
			            			stmt = sourceConn.createStatement();
			            		}catch(Exception e){
			            			e.printStackTrace();
			            			if(sourceConn!=null){
			            				sourceConn.close();
			            			}
			            			sourceConn = getDbConnection(task.getSourceId());
			            			stmt = sourceConn.createStatement();
			            		}
			            		
			            		String[] objects = ((String)rssName.get(i)).split("~%~");
			            		objectName = objects[0];
			            		objectType = objects[1];
			            		try{
				            		if(rs!=null){
				            			rs.close();
				            			rs=null;
				            		}
				            		if("oracle12c".equalsIgnoreCase(ds.getSrcVer())||"oracle11g".equalsIgnoreCase(ds.getSrcVer())){
				            			sql = "begin " +
					        			"DBMS_METADATA.set_transform_param(DBMS_METADATA.session_transform, 'PRETTY', TRUE); " +
//					        			"DBMS_METADATA.set_transform_param(DBMS_METADATA.session_transform, 'SQLTERMINATOR', TRUE); " +
					        			"DBMS_METADATA.set_transform_param(DBMS_METADATA.session_transform, 'CONSTRAINTS', FALSE); " +
					        			"DBMS_METADATA.set_transform_param(DBMS_METADATA.session_transform, 'REF_CONSTRAINTS', FALSE); " +
					        			"DBMS_METADATA.set_transform_param(DBMS_METADATA.session_transform, 'CONSTRAINTS_AS_ALTER', FALSE); " +
					        			"DBMS_METADATA.set_transform_param(DBMS_METADATA.session_transform, 'STORAGE', FALSE); " +
					        			"DBMS_METADATA.set_transform_param(DBMS_METADATA.session_transform, 'TABLESPACE',TRUE ); " +
					        			"DBMS_METADATA.set_transform_param(DBMS_METADATA.session_transform, 'SEGMENT_ATTRIBUTES', TRUE); " +
					        			"end; ";
					            		boolean fla = stmt.execute(sql);
					            		logger.info("OracleStruMigOracleTask.java:readObjectsList():DBMS_METADATA.set_transform_param参数设置语句执行结果："+fla);
				            		}else {
		          						  sql = "begin " +
		          						  "DBMS_METADATA.set_transform_param(DBMS_METADATA.session_transform, 'REF_CONSTRAINTS', FALSE); " +
		          						  "DBMS_METADATA.set_transform_param(DBMS_METADATA.session_transform, 'CONSTRAINTS', FALSE); " +
		          						  "end; ";
		          						  boolean fla = stmt.execute(sql);
			        	            	  logger.info("OracleStruMigOracleTask.java:readObjectsList1():DBMS_METADATA.set_transform_param参数设置语句执行结果："+fla);
		          					  }
			            			sql = "SELECT DBMS_METADATA.GET_DDL(U.OBJECT_TYPE, U.OBJECT_NAME,'"+sourceOracleName+"') FROM DBA_OBJECTS u where OWNER='"+sourceOracleName+"' AND U.OBJECT_NAME='"+objectName+"' AND " +
			        		  		" U.OBJECT_TYPE = '"+objectType+"' " ; 
			            			
			            			logger.info("OracleStruMigOracleTask.java:readObjectsList(): 导出创建语句SQL("+i+"):");
			            			rs = stmt.executeQuery(sql);
			            			if(rs==null){
			            				logger.info("OracleStruMigOracleTask.java:readObjectsList(): 查询创建结构语句为空");
			                		}else{
			                			while (rs.next()) {
			                				logger.info("OracleStruMigOracleTask.java:readObjectsList(): 创建结构名:" + objectName);
			                				String rsStr = rs.getString(1);
		                                	if (!"".equals(rsStr.trim())){
		                                		rsStr = rsStr.replaceAll("--.*\\n", "-- \n");
		                                	}
			                				String[] words = rsStr.split("create |CREATE ");
			                          	  	
			                          	  	for (int k = 0; k < words.length; k++) {
			                          	  		String wordss = words[k].trim();
			                          	  		if (!"".equals(words[k].trim())){
			                          	  			rss.add(" CREATE " + words[k]);
			                          	  		}
			                          	  	}
			                			}
			                		}
			                		stmt.close();
			                		stmt = null;
			            			success++;
			            		}catch(Exception e){
			            			e.printStackTrace();
			            			logger.error("OracleStruMigOracleTask.java:readObjectsList():导出创建语句异常SQL("+i+"):"+e);
			            			error++;
			            		}finally{
			            			if (stmt != null) {
			            				stmt.close();
			            		    }
			            			
			            		}
			            	}
		        		}
		        		
		        		if(conwstr.equalsIgnoreCase("TABLE")){//增加表注释
		        			String sql_table_comment = "SELECT T.OWNER,T.TABLE_NAME,T.COMMENTS FROM DBA_TAB_COMMENTS T WHERE  " +
		        					"T.OWNER = '"+sourceOracleName+"' AND T.TABLE_TYPE = 'TABLE' AND T.COMMENTS IS NOT NULL";
		        			try{
		            			stmt = sourceConn.createStatement();
		            		}catch(Exception e){
		            			e.printStackTrace();
		            			if(sourceConn!=null){
		            				sourceConn.close();
		            			}
		            			sourceConn = getDbConnection(task.getSourceId());
		            			stmt = sourceConn.createStatement();
		            		}
		            		
//		            		String[] objects = ((String)rssName.get(i)).split("~%~");
//		            		objectName = objects[0];
//		            		objectType = objects[1];
		            		try{
			            		if(rs!=null){
			            			rs.close();
			            			rs=null;
			            		}
		            			rs = stmt.executeQuery(sql_table_comment);
		            			if(rs==null){
		            				logger.info("OracleStruMigOracleTask.java:readObjectsList(): 查询表注释为空");
		                		}else{
		                			while (rs.next()) {
		                				logger.info("OracleStruMigOracleTask.java:readObjectsList(): 表注释表名:" + rs.getString(1));
		                				rss.add(" COMMENT ON TABLE \""+rs.getString(1)+"\".\""+rs.getString(2)+"\" IS '"+rs.getString(3)+"' ");
		                				tcnum++;
		                			}
		                		}
		                		stmt.close();
		                		stmt = null;
		            			success++;
		            		}catch(Exception e){
		            			e.printStackTrace();
		            			logger.error("OracleStruMigOracleTask.java:readObjectsList():导出创建语句异常SQL:"+e);
		            			error++;
		            		}finally{
		            			if (stmt != null) {
		            				stmt.close();
		            		    }
		            			
		            		}
		        		}
		        		if(conwstr.equalsIgnoreCase("TABLE")){//增加字段注释
		        			String sql_column_comment = "SELECT D.OWNER,D.TABLE_NAME,D.COLUMN_NAME,D.COMMENTS FROM DBA_COL_COMMENTS D WHERE " +
		        					"D.OWNER = '"+sourceOracleName+"' AND D.COMMENTS IS NOT NULL";
		        			try{
		            			stmt = sourceConn.createStatement();
		            		}catch(Exception e){
		            			e.printStackTrace();
		            			if(sourceConn!=null){
		            				sourceConn.close();
		            			}
		            			sourceConn = getDbConnection(task.getSourceId());
		            			stmt = sourceConn.createStatement();
		            		}
		            		
//		            		String[] objects = ((String)rssName.get(i)).split("~%~");
//		            		objectName = objects[0];
//		            		objectType = objects[1];
		            		try{
			            		if(rs!=null){
			            			rs.close();
			            			rs=null;
			            		}
		            			rs = stmt.executeQuery(sql_column_comment);
		            			if(rs==null){
		            				logger.info("OracleStruMigOracleTask.java:readObjectsList(): 查询字段注释为空");
		                		}else{
		                			while (rs.next()) {
		                				logger.info("OracleStruMigOracleTask.java:readObjectsList(): 字段注释表名:" + rs.getString(2));
		                				rss.add(" COMMENT ON COLUMN \""+rs.getString(1)+"\".\""+rs.getString(2)+"\"."+rs.getString(3)+" IS '"+rs.getString(4)+"' ");
		                				ccnum++;
		                				success++;
		                			}
		                		}
		                		stmt.close();
		                		stmt = null;
		            			
		            		}catch(Exception e){
		            			e.printStackTrace();
		            			logger.error("OracleStruMigOracleTask.java:readObjectsList():导出创建语句异常SQL:"+e);
		            			error++;
		            		}finally{
		            			if (stmt != null) {
		            				stmt.close();
		            		    }
		            			
		            		}
		        		}
		        		if(conwstr.equalsIgnoreCase("PKEY")){//增加主键
		        			String sql_primary_key = null;
		        			if("oracle12c".equalsIgnoreCase(ds.getSrcVer())||"oracle11g".equalsIgnoreCase(ds.getSrcVer())){
		        				sql_primary_key = "SELECT A.OWNER,A.TABLE_NAME,A.CONSTRAINT_NAME,LISTAGG(A.COLUMN_NAME ,',') " +
		        						" WITHIN GROUP (ORDER BY A.OWNER,A.TABLE_NAME,A.CONSTRAINT_NAME) " +
		            					" FROM DBA_CONS_COLUMNS A, DBA_CONSTRAINTS B WHERE " +
		            					" B.CONSTRAINT_TYPE = 'P' AND B.OWNER = '"+sourceOracleName+"' AND A.OWNER = B.OWNER " +
		            					" AND A.CONSTRAINT_NAME = B.CONSTRAINT_NAME AND A.TABLE_NAME = B.TABLE_NAME " +
		            					" GROUP BY A.OWNER,A.TABLE_NAME,A.CONSTRAINT_NAME ";
		        			}else{
		        				sql_primary_key = "SELECT A.OWNER,A.TABLE_NAME,A.CONSTRAINT_NAME,WM_CONCAT(A.COLUMN_NAME) " +
		            					" FROM DBA_CONS_COLUMNS A, DBA_CONSTRAINTS B WHERE " +
		            					" B.CONSTRAINT_TYPE = 'P' AND B.OWNER = '"+sourceOracleName+"' AND A.OWNER = B.OWNER " +
		            					" AND A.CONSTRAINT_NAME = B.CONSTRAINT_NAME AND A.TABLE_NAME = B.TABLE_NAME " +
		            					" GROUP BY A.OWNER,A.TABLE_NAME,A.CONSTRAINT_NAME ";
		        			}
		        			try{
		            			stmt = sourceConn.createStatement();
		            		}catch(Exception e){
		            			e.printStackTrace();
		            			if(sourceConn!=null){
		            				sourceConn.close();
		            			}
		            			sourceConn = getDbConnection(task.getSourceId());
		            			stmt = sourceConn.createStatement();
		            		}
		            		try{
			            		if(rs!=null){
			            			rs.close();
			            			rs=null;
			            		}
		            			rs = stmt.executeQuery(sql_primary_key);
		            			if(rs==null){
		            				logger.info("OracleStruMigOracleTask.java:readObjectsList(): 查询表主键为空");
		                		}else{
		                			while (rs.next()) {
		                				logger.info("OracleStruMigOracleTask.java:readObjectsList(): 主键表名:" + rs.getString(2));
		                				rss.add(" ALTER TABLE \""+rs.getString(1)+"\".\""+rs.getString(2)+"\" ADD CONSTRAINT "+rs.getString(3)+" PRIMARY KEY ("+rs.getString(4)+") \n ");
		                				ccnum++;
		                				success++;
		                			}
		                		}
		                		stmt.close();
		                		stmt = null;
		            			
		            		}catch(Exception e){
		            			e.printStackTrace();
		            			logger.error("OracleStruMigOracleTask.java:readObjectsList():导出创建语句异常SQL:"+e);
		            			error++;
		            		}finally{
		            			if (stmt != null) {
		            				stmt.close();
		            		    }
		            			
		            		}
		        		}
		        		if(conwstr.equalsIgnoreCase("FKEY")){//增加表外键
		        			String sql_foreign_key = "Select b.table_name,b.column_name,a.table_name,a.constraint_name,a.column_name,a.owner " +
		        					"From (Select a.owner,a.constraint_name,b.table_name,b.column_name,a.r_constraint_name " +
		        					"From dba_constraints a, dba_cons_columns b Where a.constraint_type = 'R' " +
		        					"And a.constraint_name = b.constraint_name) a, " +
		        					"(Select Distinct a.r_constraint_name, b.table_name, b.column_name " +
		        					"From dba_constraints a, dba_cons_columns b " +
		        					"Where a.constraint_type = 'R' And a.r_constraint_name = b.constraint_name) b " +
		        					"Where a.r_constraint_name = b.r_constraint_name and a.owner = '"+sourceOracleName+"'";
		        			try{
		            			stmt = sourceConn.createStatement();
		            		}catch(Exception e){
		            			e.printStackTrace();
		            			if(sourceConn!=null){
		            				sourceConn.close();
		            			}
		            			sourceConn = getDbConnection(task.getSourceId());
		            			stmt = sourceConn.createStatement();
		            		}
		            		
//		            		String[] objects = ((String)rssName.get(i)).split("~%~");
//		            		objectName = objects[0];
//		            		objectType = objects[1];
		            		try{
			            		if(rs!=null){
			            			rs.close();
			            			rs=null;
			            		}
		            			rs = stmt.executeQuery(sql_foreign_key);
		            			if(rs==null){
		            				logger.info("OracleStruMigOracleTask.java:readObjectsList(): 查询外键关系表为空");
		                		}else{
		                			String z_table_name = "";//主键表名
		                			String w_table_name = "";//外键表名 
		                			while (rs.next()) {
		                				z_table_name = rs.getString(1);
		                				w_table_name = rs.getString(3);
		                				logger.info("OracleStruMigOracleTask.java:readObjectsList(): 外键关系表名:" + rs.getString(2));
		                				rss.add(" ALTER TABLE \""+rs.getString(6)+"\".\""+w_table_name+"\" " +
		                						"ADD CONSTRAINT "+rs.getString(4)+" FOREIGN KEY ("+rs.getString(5)+") " +
		                						"REFERENCES \""+rs.getString(6)+"\".\""+z_table_name+"\" ("+rs.getString(2)+")  ");
		                				wnum++;
		                				success++;
		                				rss.add(" ALTER TABLE \""+rs.getString(6)+"\".\""+w_table_name+"\" " +
		                						"DISABLE CONSTRAINT "+rs.getString(4)+"   \n ");
		                				tcnum++;
		                				success++;
		                			}
		                		}
		                		stmt.close();
		                		stmt = null;
		            			
		            		}catch(Exception e){
		            			e.printStackTrace();
		            			logger.error("OracleStruMigOracleTask.java:readObjectsList():导出创建语句异常SQL:"+e);
		            			error++;
		            		}finally{
		            			if (stmt != null) {
		            				stmt.close();
		            		    }
		            			
		            		}
		        		}
	        		}
	        	}
	        }
	    	success = success + numd;
	    	logger.info("OracleStruMigOracleTask.java:readObjectsList(): 目标库所有删除SQL总数量:" + numd);
	    	logger.info("OracleStruMigOracleTask.java:readObjectsList(): 源库所有结构名称总数量:" + num);
	    	logger.info("OracleStruMigOracleTask.java:readObjectsList(): 源库所有表注释总数量:" + tcnum);
	    	logger.info("OracleStruMigOracleTask.java:readObjectsList(): 源库所有字段注释总数量:" + ccnum);
	    	logger.info("OracleStruMigOracleTask.java:readObjectsList(): 源库所有主外键关系总数量:" + wnum);
	    	logger.info("OracleStruMigOracleTask.java:readObjectsList(): 源库所有成功导出SQL数量:" + success);
	    	logger.info("OracleStruMigOracleTask.java:readObjectsList(): 源库所有失败导出SQL数量:" + error);
	      
//	      stmt.close();
//	      conn.close();
	    } catch (SQLException e) {
	      e.printStackTrace();
	      logger.error("获取源库结构创建并整合drop语句报错"+e);
	    } finally {
	      try {
	        if (stmt != null) {
	          stmt.close();
	        }
	        if (sourceConn != null)
	        	sourceConn.close();
	        if (targetConn != null)
	        	targetConn.close();
	      }
	      catch (SQLException e) {
	        e.printStackTrace();
	      }
	    }
	    logger.info("OracleStruMigOracleTask.java: exited readObjectsList() 导出任务完成，资源已回收");
//	    return rss;
	  }

	  /**
	   * 获取源库结构创建并排除目标库中已有结构
	   * @return
	   */
	  public void readObjectsList1()
	  {
		  logger.info("OracleStruMigOracleTask.java:entered into readObjectsList1(): ");
	      ResultSet rs = null;
	      List rssName = new ArrayList();
//	      List targetName = new ArrayList();
	      
	      TaskTabownerRelation ttr = null;
	      String conwstr = "";
	      long success = 0;
	      long error = 0;
	      long num = 0;
	      long tcnum = 0;//表注释数
		  long ccnum = 0;//字段注释数
	      long wnum = 0;//主外键关系表总数量
	      long numt = 0;//目标库已有结构名称总数量
	      String[] conws = ds.getOptKind().split(",");
	      getConws_C(conws);
	      String sourceOracleName = null;
//		  String targetOracleName = null;
//	      rss = readTargetObjectList(conws);
	      try {
	    	  sourceConn = getDbConnection(task.getSourceId());
  			  targetConn = getDbConnection(task.getTargetId());
	    	
  			  String sql = "";
  			  String objectNts = "";//源库未按~%~拆分组字符串
//  			  String objectNtt = "";//目标库未按~%~拆分组字符串
  			  String objectName = "";//源库结构名称
  			  String objectType = "";//源库结构类型
  			  boolean flags = false;
  			  for(int n=0;n<ttrList.size();n++){
  				  ttr = (TaskTabownerRelation) ttrList.get(n);
  				  sourceOracleName = ttr.getSourceTabowner().trim();//源数据库用户名
	  			  if(sourceOracleName !=null && !"".equals(sourceOracleName)){
	  				  
	  				 for(int p=0;p<conws.length;p++){
	  					 conwstr = conws[p];
	  					  //获取一个源用户已存在库结构名称
		          		 rssName = readObjectnamesList(conwstr,sourceOracleName);
		          		 num = num + rssName.size();
		          		  //源数据库与目标数据库进行比对
		          		 logger.info("OracleStruMigOracleTask.java:readObjectsList1(): 源库用户"+sourceOracleName+"查询结构个数:" + rssName.size());
		          		 if(conwstr.equalsIgnoreCase("TRIGGER")){//如果为触发器，去掉语句后面的
		          			  for(int i=0;i<rssName.size();i++){
			          			  try{
			          				  stmt = sourceConn.createStatement();
			          			  }catch(Exception e){
			          				  e.printStackTrace();
			          				  sourceConn = getDbConnection(task.getSourceId());
			          				  stmt = sourceConn.createStatement();
			          			  }
			          			  objectNts = (String)rssName.get(i);
			          			  flags = false;
//			          			  for(int m=0;m<targetName.size();m++){
//			          				  objectNtt = (String)targetName.get(m);
//			          				  if(objectNts.equalsIgnoreCase(objectNtt)){
//			          					  flags = true;
//			          					  break;
//			          				  }
//			          			  }
			          			  if(!flags){
			          				  String[] objects = objectNts.split("~%~");
			          				  objectName = objects[0];
			          				  objectType = objects[1];
			          				  try{
			                  			
			          					  if(rs!=null){
			          						  rs.close();
			          						  rs=null;
			          					  }
			          					  if("oracle12c".equalsIgnoreCase(ds.getSrcVer())||"oracle11g".equalsIgnoreCase(ds.getSrcVer())){
			          						  sql = "begin " +
			          						  "DBMS_METADATA.set_transform_param(DBMS_METADATA.session_transform, 'PRETTY', TRUE); " +
				//        	        			  "DBMS_METADATA.set_transform_param(DBMS_METADATA.session_transform, 'SQLTERMINATOR', TRUE); " +
			          						  "DBMS_METADATA.set_transform_param(DBMS_METADATA.session_transform, 'CONSTRAINTS', FALSE); " +
			          						  "DBMS_METADATA.set_transform_param(DBMS_METADATA.session_transform, 'REF_CONSTRAINTS', FALSE); " +
			          						  "DBMS_METADATA.set_transform_param(DBMS_METADATA.session_transform, 'CONSTRAINTS_AS_ALTER', FALSE); " +
			          						  "DBMS_METADATA.set_transform_param(DBMS_METADATA.session_transform, 'STORAGE', FALSE); " +
			          						  "DBMS_METADATA.set_transform_param(DBMS_METADATA.session_transform, 'TABLESPACE',TRUE ); " +
			          						  "DBMS_METADATA.set_transform_param(DBMS_METADATA.session_transform, 'SEGMENT_ATTRIBUTES', TRUE); " +
			          						  "end; ";
			          						  boolean fla = stmt.execute(sql);
			//	        	            		  System.out.println("DBStruMigExp_T.java:readObjectsList1():DBMS_METADATA.set_transform_param参数设置语句执行结果："+fla);
			          						  logger.info("OracleStruMigOracleTask.java:readObjectsList1():DBMS_METADATA.set_transform_param参数设置语句执行结果："+fla);
			          					  }else {
			          						  sql = "begin " +
			          						  "DBMS_METADATA.set_transform_param(DBMS_METADATA.session_transform, 'REF_CONSTRAINTS', FALSE); " +
			          						  "DBMS_METADATA.set_transform_param(DBMS_METADATA.session_transform, 'CONSTRAINTS', FALSE); " +
			          						  "end; ";
			          						  boolean fla = stmt.execute(sql);
				        	            	  logger.info("OracleStruMigOracleTask.java:readObjectsList1():DBMS_METADATA.set_transform_param参数设置语句执行结果："+fla);
			          					  }
			          					  sql = "SELECT DBMS_METADATA.GET_DDL(U.OBJECT_TYPE, U.OBJECT_NAME,'"+sourceOracleName+"') FROM DBA_OBJECTS u where OWNER='"+sourceOracleName+"' AND U.OBJECT_NAME='"+objectName+"' AND " +
			              		  			" U.OBJECT_TYPE='"+objectType+"' " ;
			                  			
			          					  logger.info("OracleStruMigOracleTask.java:readObjectsList1(): 导出结构创建语句SQL("+i+"):");
			          					  rs = stmt.executeQuery(sql);
			                  			
			          					  if(rs==null){
			          						  logger.info("OracleStruMigOracleTask.java:readObjectsList1(): 创建结构SQL为空");
			          					  }else{
			          						  while (rs.next()) {
			          							  logger.info("OracleStruMigOracleTask.java:readObjectsList1(): 创建结构名:" + objectName);
			          							  String rsStr = rs.getString(1);
			          							  if (!"".equals(rsStr.trim())){
			          								  rsStr = rsStr.replaceAll("--.*\\n", "-- \n");
			          							  }	  
			          							  String[] words = rsStr.split("create |CREATE ");
			          							  for (int k = 0; k < words.length; k++) {
		                                	  		  if (!"".equals(words[k].trim())){
		                                	  			  rss.add(" CREATE " + (words[k].split("ALTER "))[0]);
		                                	  			  success++;
		                                	  		  }
		                                	  	  } 
			          						  }
			          					  }
			          					  stmt.close();
			          					  
			//                  			System.out.println(success);
			          				  }catch(Exception e){
			          					  e.printStackTrace();
			//                  			EDMSUtils.logMessages(this.uLogger, "DBStruMigExp_T.java:readObjectsList1(): 执行导出创建语句异常SQL("+i+"):"+e);
			          					  error++;
			          				  }finally{
			          					  if (stmt != null) {
			          						  stmt.close();
			          					  }
			          				  }
			          			  }
			          		  }
		          		  }else{
		          			  for(int i=0;i<rssName.size();i++){
			          			  try{
			          				  stmt = sourceConn.createStatement();
			          			  }catch(Exception e){
			          				  e.printStackTrace();
			          				  sourceConn = getDbConnection(task.getSourceId());
			          				  stmt = sourceConn.createStatement();
			          			  }
			          			  objectNts = (String)rssName.get(i);
			          			  flags = false;
//			          			  for(int m=0;m<targetName.size();m++){
//			          				  objectNtt = (String)targetName.get(m);
//			          				  if(objectNts.equalsIgnoreCase(objectNtt)){
//			          					  flags = true;
//			          					  break;
//			          				  }
//			          			  }
			          			  if(!flags){
			          				  String[] objects = objectNts.split("~%~");
			          				  objectName = objects[0];
			          				  objectType = objects[1];
			          				  try{
			                  			
			          					  if(rs!=null){
			          						  rs.close();
			          						  rs=null;
			          					  }
			          					  if("oracle12c".equalsIgnoreCase(ds.getSrcVer())||"oracle11g".equalsIgnoreCase(ds.getSrcVer())){
			          						  sql = "begin " +
			          						  "DBMS_METADATA.set_transform_param(DBMS_METADATA.session_transform, 'PRETTY', TRUE); " +
				//        	        			  "DBMS_METADATA.set_transform_param(DBMS_METADATA.session_transform, 'SQLTERMINATOR', TRUE); " +
			          						  "DBMS_METADATA.set_transform_param(DBMS_METADATA.session_transform, 'CONSTRAINTS', FALSE); " +
			          						  "DBMS_METADATA.set_transform_param(DBMS_METADATA.session_transform, 'REF_CONSTRAINTS', FALSE); " +
			          						  "DBMS_METADATA.set_transform_param(DBMS_METADATA.session_transform, 'CONSTRAINTS_AS_ALTER', FALSE); " +
			          						  "DBMS_METADATA.set_transform_param(DBMS_METADATA.session_transform, 'STORAGE', FALSE); " +
			          						  "DBMS_METADATA.set_transform_param(DBMS_METADATA.session_transform, 'TABLESPACE',TRUE ); " +
			          						  "DBMS_METADATA.set_transform_param(DBMS_METADATA.session_transform, 'SEGMENT_ATTRIBUTES', TRUE); " +
			          						  "end; ";
			          						  boolean fla = stmt.execute(sql);
			//	        	            		  System.out.println("DBStruMigExp_T.java:readObjectsList1():DBMS_METADATA.set_transform_param参数设置语句执行结果："+fla);
			          						  logger.info("OracleStruMigOracleTask.java:readObjectsList1():DBMS_METADATA.set_transform_param参数设置语句执行结果："+fla);
			          					  }else {
			          						  sql = "begin " +
			          						  "DBMS_METADATA.set_transform_param(DBMS_METADATA.session_transform, 'REF_CONSTRAINTS', FALSE); " +
			          						  "DBMS_METADATA.set_transform_param(DBMS_METADATA.session_transform, 'CONSTRAINTS', FALSE); " +
			          						  "end; ";
			          						  boolean fla = stmt.execute(sql);
				        	            	  logger.info("OracleStruMigOracleTask.java:readObjectsList1():DBMS_METADATA.set_transform_param参数设置语句执行结果："+fla);
			          					  }
			          					  sql = "SELECT DBMS_METADATA.GET_DDL(U.OBJECT_TYPE, U.OBJECT_NAME,'"+sourceOracleName+"') FROM DBA_OBJECTS u where OWNER='"+sourceOracleName+"' AND U.OBJECT_NAME='"+objectName+"' AND " +
			              		  			" U.OBJECT_TYPE='"+objectType+"' " ;
			                  			
			          					  logger.info("OracleStruMigOracleTask.java:readObjectsList1(): 导出结构创建语句SQL("+i+"):");
			          					  rs = stmt.executeQuery(sql);
			                  			
			          					  if(rs==null){
			          						  logger.info("OracleStruMigOracleTask.java:readObjectsList1(): 创建结构SQL为空");
			          					  }else{
			          						  while (rs.next()) {
			          							  logger.info("OracleStruMigOracleTask.java:readObjectsList1(): 创建结构名称:" + objectName);
			          							  String rsStr = rs.getString(1);
			          							  if (!"".equals(rsStr.trim())){
			          								  rsStr = rsStr.replaceAll("--.*\\n", "-- \n");
			          							  }	  
			          							  String[] words = rsStr.split("create |CREATE ");
			          							  for (int k = 0; k < words.length; k++) {
		                                	  		  if (!"".equals(words[k].trim())){
		                                	  			  rss.add(" CREATE " + words[k]);
		                                	  			  success++;
		                                	  		  }
		                                	  	  }
			                                	  	  
			          						  }
			          					  }
			          					  stmt.close();
			          					  
			//                  			System.out.println(success);
			          				  }catch(Exception e){
			          					  e.printStackTrace();
			//                  			EDMSUtils.logMessages(this.uLogger, "DBStruMigExp_T.java:readObjectsList1(): 执行导出创建语句异常SQL("+i+"):"+e);
			          					  error++;
			          				  }finally{
			          					  if (stmt != null) {
			          						  stmt.close();
			          					  }
			          				  }
			          			  }
			          		  }
		          		  }
		          		if(conwstr.equalsIgnoreCase("TABLE")){//增加表注释
		        			String sql_table_comment = "SELECT T.OWNER,T.TABLE_NAME,T.COMMENTS FROM DBA_TAB_COMMENTS T WHERE  " +
		        					"T.OWNER = '"+sourceOracleName+"' AND T.TABLE_TYPE = 'TABLE' AND T.COMMENTS IS NOT NULL";
		        			try{
		            			stmt = sourceConn.createStatement();
		            		}catch(Exception e){
		            			e.printStackTrace();
		            			if(sourceConn!=null){
		            				sourceConn.close();
		            			}
		            			sourceConn = getDbConnection(task.getSourceId());
		            			stmt = sourceConn.createStatement();
		            		}
		            		
//		            		String[] objects = ((String)rssName.get(i)).split("~%~");
//		            		objectName = objects[0];
//		            		objectType = objects[1];
		            		try{
			            		if(rs!=null){
			            			rs.close();
			            			rs=null;
			            		}
		            			rs = stmt.executeQuery(sql_table_comment);
		            			if(rs==null){
		            				logger.info("OracleStruMigOracleTask.java:readObjectsList(): 查询表注释为空");
		                		}else{
		                			while (rs.next()) {
		                				logger.info("OracleStruMigOracleTask.java:readObjectsList(): 表注释表名:" + rs.getString(2));
		                				rss.add(" COMMENT ON TABLE \""+rs.getString(1)+"\".\""+rs.getString(2)+"\" IS '"+rs.getString(3)+"' ");
		                				tcnum++;
		                				success++;
		                			}
		                		}
		                		stmt.close();
		                		stmt = null;
		            			
		            		}catch(Exception e){
		            			e.printStackTrace();
//		            			logger.info("OracleStruMigOracleTask.java:readObjectsList():导出创建语句异常SQL:"+e);
		            			error++;
		            		}finally{
		            			if (stmt != null) {
		            				stmt.close();
		            		    }
		            			
		            		}
		        		}
		        		if(conwstr.equalsIgnoreCase("TABLE")){//增加字段注释
		        			String sql_column_comment = "SELECT D.OWNER,D.TABLE_NAME,D.COLUMN_NAME,D.COMMENTS FROM DBA_COL_COMMENTS D WHERE " +
		        					"D.OWNER = '"+sourceOracleName+"' AND D.COMMENTS IS NOT NULL";
		        			try{
		            			stmt = sourceConn.createStatement();
		            		}catch(Exception e){
		            			e.printStackTrace();
		            			if(sourceConn!=null){
		            				sourceConn.close();
		            			}
		            			sourceConn = getDbConnection(task.getSourceId());
		            			stmt = sourceConn.createStatement();
		            		}
		            		
//		            		String[] objects = ((String)rssName.get(i)).split("~%~");
//		            		objectName = objects[0];
//		            		objectType = objects[1];
		            		try{
			            		if(rs!=null){
			            			rs.close();
			            			rs=null;
			            		}
		            			rs = stmt.executeQuery(sql_column_comment);
		            			if(rs==null){
		            				logger.info("OracleStruMigOracleTask.java:readObjectsList(): 查询字段注释为空");
		                		}else{
		                			while (rs.next()) {
		                				logger.info("OracleStruMigOracleTask.java:readObjectsList(): 字段注释表名:" + rs.getString(2));
		                				rss.add(" COMMENT ON COLUMN \""+rs.getString(1)+"\".\""+rs.getString(2)+"\"."+rs.getString(3)+" IS '"+rs.getString(4)+"' ");
		                				ccnum++;
		                				success++;
		                			}
		                		}
		                		stmt.close();
		                		stmt = null;
		            			
		            		}catch(Exception e){
		            			e.printStackTrace();
//		            			logger.info("OracleStruMigOracleTask.java:readObjectsList():导出创建语句异常SQL:"+e);
		            			error++;
		            		}finally{
		            			if (stmt != null) {
		            				stmt.close();
		            		    }
		            			
		            		}
		        		}
		        		if(conwstr.equalsIgnoreCase("PKEY")){//增加主键
		        			String sql_primary_key = null;
		        			if("oracle12c".equalsIgnoreCase(ds.getSrcVer())||"oracle11g".equalsIgnoreCase(ds.getSrcVer())){
		        				sql_primary_key = "SELECT A.OWNER,A.TABLE_NAME,A.CONSTRAINT_NAME,LISTAGG(A.COLUMN_NAME ,',') " +
		        						" WITHIN GROUP (ORDER BY A.OWNER,A.TABLE_NAME,A.CONSTRAINT_NAME) " +
		            					" FROM DBA_CONS_COLUMNS A, DBA_CONSTRAINTS B WHERE " +
		            					" B.CONSTRAINT_TYPE = 'P' AND B.OWNER = '"+sourceOracleName+"' AND A.OWNER = B.OWNER " +
		            					" AND A.CONSTRAINT_NAME = B.CONSTRAINT_NAME AND A.TABLE_NAME = B.TABLE_NAME " +
		            					" GROUP BY A.OWNER,A.TABLE_NAME,A.CONSTRAINT_NAME ";
		        			}else{
		        				sql_primary_key = "SELECT A.OWNER,A.TABLE_NAME,A.CONSTRAINT_NAME,WM_CONCAT(A.COLUMN_NAME) " +
		            					" FROM DBA_CONS_COLUMNS A, DBA_CONSTRAINTS B WHERE " +
		            					" B.CONSTRAINT_TYPE = 'P' AND B.OWNER = '"+sourceOracleName+"' AND A.OWNER = B.OWNER " +
		            					" AND A.CONSTRAINT_NAME = B.CONSTRAINT_NAME AND A.TABLE_NAME = B.TABLE_NAME " +
		            					" GROUP BY A.OWNER,A.TABLE_NAME,A.CONSTRAINT_NAME ";
		        			}
		        			try{
		            			stmt = sourceConn.createStatement();
		            		}catch(Exception e){
		            			e.printStackTrace();
		            			if(sourceConn!=null){
		            				sourceConn.close();
		            			}
		            			sourceConn = getDbConnection(task.getSourceId());
		            			stmt = sourceConn.createStatement();
		            		}
		            		try{
			            		if(rs!=null){
			            			rs.close();
			            			rs=null;
			            		}
		            			rs = stmt.executeQuery(sql_primary_key);
		            			if(rs==null){
		            				logger.info("OracleStruMigOracleTask.java:readObjectsList(): 查询表主键为空");
		                		}else{
		                			while (rs.next()) {
		                				logger.info("OracleStruMigOracleTask.java:readObjectsList(): 主键表名:" + rs.getString(2));
		                				rss.add(" ALTER TABLE \""+rs.getString(1)+"\".\""+rs.getString(2)+"\" ADD CONSTRAINT "+rs.getString(3)+" PRIMARY KEY ("+rs.getString(4)+") \n ");
		                				ccnum++;
		                				success++;
		                			}
		                		}
		                		stmt.close();
		                		stmt = null;
		            			
		            		}catch(Exception e){
		            			e.printStackTrace();
		//            			logger.info("OracleStruMigOracleTask.java:readObjectsList():导出创建语句异常SQL:"+e);
		            			error++;
		            		}finally{
		            			if (stmt != null) {
		            				stmt.close();
		            		    }
		            			
		            		}
		        		}
		          		if(conwstr.equalsIgnoreCase("FKEY")){//增加外键
		        			String sql_foreign_key = "Select b.table_name,b.column_name,a.table_name,a.constraint_name,a.column_name,a.owner " +
		        					"From (Select a.owner,a.constraint_name,b.table_name,b.column_name,a.r_constraint_name " +
		        					"From dba_constraints a, dba_cons_columns b Where a.constraint_type = 'R' " +
		        					"And a.constraint_name = b.constraint_name) a, " +
		        					"(Select Distinct a.r_constraint_name, b.table_name, b.column_name " +
		        					"From dba_constraints a, dba_cons_columns b " +
		        					"Where a.constraint_type = 'R' And a.r_constraint_name = b.constraint_name) b " +
		        					"Where a.r_constraint_name = b.r_constraint_name and a.owner = '"+sourceOracleName+"'";
		        			try{
		            			stmt = sourceConn.createStatement();
		            		}catch(Exception e){
		            			e.printStackTrace();
		            			if(sourceConn!=null){
		            				sourceConn.close();
		            			}
		            			sourceConn = getDbConnection(task.getSourceId());
		            			stmt = sourceConn.createStatement();
		            		}
		            		
//		            		String[] objects = ((String)rssName.get(i)).split("~%~");
//		            		objectName = objects[0];
//		            		objectType = objects[1];
		            		try{
			            		if(rs!=null){
			            			rs.close();
			            			rs=null;
			            		}
		            			rs = stmt.executeQuery(sql_foreign_key);
		            			if(rs==null){
		            				logger.info("OracleStruMigOracleTask.java:readObjectsList(): 查询外键关系表为空");
		                		}else{
		                			String z_table_name = "";//主键表名
		                			String w_table_name = "";//外键表名
		                			while (rs.next()) {
		                				z_table_name = rs.getString(1);
		                				w_table_name = rs.getString(3);
		                				logger.info("OracleStruMigOracleTask.java:readObjectsList(): 外键关系表名:" + rs.getString(1));
		                				rss.add(" ALTER TABLE \""+rs.getString(6)+"\".\""+w_table_name+"\" " +
		                						"ADD CONSTRAINT "+rs.getString(4)+" FOREIGN KEY ("+rs.getString(5)+") " +
		                						"REFERENCES \""+rs.getString(6)+"\".\""+z_table_name+"\" ("+rs.getString(2)+")  ");
		                				wnum++;
		                				success++;
		                				rss.add(" ALTER TABLE \""+rs.getString(6)+"\".\""+w_table_name+"\" " +
		                						"DISABLE CONSTRAINT "+rs.getString(4)+"   \n ");
		                				tcnum++;
		                				success++;
		                			}
		                		}
		                		stmt.close();
		                		stmt = null;
		            			
		            		}catch(Exception e){
		            			e.printStackTrace();
//		            			logger.info("OracleStruMigOracleTask.java:readObjectsList():导出创建语句异常SQL:"+e);
		            			error++;
		            		}finally{
		            			if (stmt != null) {
		            				stmt.close();
		            		    }
		            			
		            		}
		        		}
	  				  }
	          	  }
  			  }
  			  logger.info("OracleStruMigOracleTask.java:readObjectsList1(): 目标库已有结构名称总数量:" + numt);
  			  logger.info("OracleStruMigOracleTask.java:readObjectsList1(): 源库所有结构名称总数量:" + num);
  			  logger.info("OracleStruMigOracleTask.java:readObjectsList(): 源库所有表注释总数量:" + tcnum);
	    	  logger.info("OracleStruMigOracleTask.java:readObjectsList(): 源库所有字段注释总数量:" + ccnum);
  			  logger.info("OracleStruMigOracleTask.java:readObjectsList1(): 源库所有主外键关系总数量:" + wnum);
  			  logger.info("OracleStruMigOracleTask.java:readObjectsList1(): 源库所有导出成功SQL数量:" + success);
  			  logger.info("OracleStruMigOracleTask.java:readObjectsList1(): 源库所有导出失败SQL数量:" + error);
	      
	    //  stmt.close();
	     // conn.close();
	      } catch (SQLException e) {
	    	  e.printStackTrace();
	      } finally {
	    	  try {
	    		  if (stmt != null) {
	    			  stmt.close();
	    		  }
	    		  if (sourceConn != null) {
	    			  sourceConn.close();
	    		  }
	    		  if (targetConn != null) {
	    			  targetConn.close();
	    		  }
	    	  }
	    	  catch (SQLException e) {
	    		  e.printStackTrace();
	    	  }
	      }
	      logger.info("OracleStruMigOracleTask.java: exited readObjectsList1() 导出任务完成，资源已回收");
//	      return rss;
	  }
	

  
    /**
     * 执行创建语句
     * @param rss
     */
  	public void batchExecution(List rss)
  	{
  		logger.info("OracleStruMigOracleTask.java:entered into batchExecution(): ");

  		long num = rss.size();
  		long success = 0;
  		long error = 0;
  		String sql = null;
  		try
  		{
  			targetConn = getDbConnection(task.getTargetId());
	  		for (Iterator iter = rss.iterator(); iter.hasNext(); ) {
	  			sql = (String)iter.next();
	  			try {
		  			try{
		  				stmt = targetConn.createStatement();
		  			}catch(Exception e){
		  				e.printStackTrace();
		  				logger.info("OracleStruMigOracleTask.java:batchExecution(): conn.createStatement()创建statement出现错误，重新创建连接");
		  				if(targetConn!=null){
		  					targetConn.close();
						}
		  				targetConn = getDbConnection(task.getTargetId());
		  	  			stmt = targetConn.createStatement();
		  			}
		  			
		  			if ("".equals(sql.trim())) {
		  				success++;
		  				continue;
		  			}
	  			
		  			logger.info("OracleStruMigOracleTask.java:=====执行==START============================================");
		  			logger.info("OracleStruMigOracleTask.java:开始执行替换前SQL:");
	  				//如果需要替换用户和表空间
		  			for(int i=0;i<ttrList.size();i++){
		  				ttr = (TaskTabownerRelation)ttrList.get(i);
	  					sql = sql.replace("\""+ttr.getSourceTabowner().trim()+"\".","\""+ttr.getTargetTabowner().trim()+"\".");
	  				}
	  				for(int j=0;j<ttsmList.size();j++){
	  					ttsr = (TaskTableSpaceReleation)ttsmList.get(j);
	  					sql = sql.replace( "TABLESPACE \""+ttsr.getSourceTabspace().trim()+"\"" , "TABLESPACE \""+ttsr.getTargetTabspace().trim()+"\"");
	  				}
	  				logger.info("OracleStruMigOracleTask`.java:开始执行替换后: SQL:");
	  				stmt.execute(sql);
	  				
	  				success++;
	  				stmt.close();
	  			} catch (SQLException e) {
	  				e.printStackTrace();
	  				logger.info("OracleStruMigOracleTask.java:=====执行失败==SQL======="+sql);
	  				error++;
	  			} finally {
	  				if (stmt != null) {
	  					stmt.close();
	  				}
	  			}
	  			logger.info("OracleStruMigOracleTask.java:=====执行==END============================================");
	  		}
	  		
			TaskMapper taskMapper = (TaskMapper) SpringUtil.getBean("taskMapper");
			Task task = taskMapper.selectByPrimaryKey(this.task.getId());
			Long sumtotal = num;
			Long completeTotal = success;
			task.setSumTotal(sumtotal.intValue());
			task.setCompleteTotal(completeTotal.intValue());
			super.updateHis(task);	  		
	  		logger.info("OracleStruMigOracleTask.java:batchExecution(): 执行SQL总量:" + num);
	  		logger.info("OracleStruMigOracleTask.java:batchExecution(): 执行成功SQL数量:" + success);
	  		logger.info("OracleStruMigOracleTask.java:batchExecution(): 执行失败SQL数量:" + error);
  		
//  			stmt.close();
//  			conn.commit();
//  			conn.close();
  		} catch (Exception e) {
  			e.printStackTrace();
  			logger.info("OracleStruMigOracleTask`.java:报错: SQL:" + sql);
  		} finally {
  			try {
  				if (stmt != null) {
  					stmt.close();
  				}
  				if (targetConn != null) {
  					targetConn.close();
  				}
  			}
  			catch (SQLException e) {
  				logger.error(e.getMessage());
  				e.printStackTrace();
  				logger.info("OracleStruMigOracleTask.java:batchExecution(): SQLEXCEPTION:" + e);
  			}
  		}
  		
  		logger.info("OracleStruMigOracleTask.java:exited batchExecution(): ");
  	}
  

  	@SuppressWarnings("deprecation")
	  public void run() {
		  
		  try {
			  
			if (isTaskRun) {
				if(startFlag){//重新执行
//					list = super.getDisableTableTaskByTaskId(this.task.getId());
				}else{//执行(只执行失败的,但是第一次执行执行所有)
//					list = super.getDisableAndFailTableTaskByTaskId(this.task.getId());
					logger.info("全部任务已经执行成功!不再执行!");
					TaskManager.updateTaskStatus(this.task.getId(), 4);
					this.pool.destroyPool();
					TaskManager.taskMap.remove(this.task.getId());
					return;
				}
			} else if(isTableTaskRun){
//				list = super.getTableTaskByTableId(this.tableTask.getTableId());
			}
			if (isTaskRun) {
				// 更新主任务的状态
				TaskManager.updateTaskStatus(this.task.getId(), 3);// 3=执行中
				TaskManager.updateTaskStartDate(this.task.getId(), new Date());
				TaskManager.updateNullTaskEndDate(this.task.getId());// 结束时间先置空
				
				TaskHis taskHis = super.insertMainHis(this.task);//插入主任务历史记录
			} 
//			this.tgtCon = ConnectionBroker.makeConnection(this.database);
			//表用户list
			TaskTabownerRelationMapper ttrm = (TaskTabownerRelationMapper)SpringUtil.getBean("taskTabownerRelationMapper");
			ttrList = ttrm.getTaskTabownerRelationByTaskId(task.getAttribute1());
			//表空间list
			TaskTableSpaceReleationMapper ttsrm = (TaskTableSpaceReleationMapper)SpringUtil.getBean("taskTableSpaceReleationMapper");
			ttsmList = ttsrm.getTableSpaceByTaskId(ds.getId());
		// 1.初始化资源
//			sourceConn = getDbConnection(task.getSourceId());
//			targetConn = getDbConnection(task.getTargetId());
			
			
			FileUtils eds = new FileUtils();
//		  	List rssList = null;
		  	//是否清除目标库object
		  	if("Y".equalsIgnoreCase(ds.getIsDelete())){
		  		readObjectsList();//清除目标库结构和导出源库结构的sql集合
		  	}else{
		  		readObjectsList1();
		  	}
		  	//导入目标库
		  	batchExecution(rss);  
		  	 
		// 4.检查线程池状态
			while (true) {
				logger.debug("检查任务状态");
				logger.debug("任务缓冲队列:" + this.pool.taskQueue.size());
				if (this.pool.taskQueue.isEmpty() || this.pool.IS_POOL_STOP) {
					this.pool.pausableThreadPool.shutdown();
					if (this.pool.pausableThreadPool.isTerminated()) {
//						super.updateTaskStatus(this.task);
						TaskManager.updateTaskStatus(task.getId(), 4);
						logger.info("<" + this.task.getTaskName()+ ">任务完成");
						if (isTaskRun) {
							TaskManager.taskMap.remove(this.task.getId());
						} else if(isTableTaskRun) {
							TableTaskManager.tableTaskMap.remove(this.tableTask
									.getTableId());
						}
						break;
					}
				}
				try {
					Thread.sleep(3000);
				} catch (InterruptedException e) {
					e.printStackTrace();
				}
			}
			TaskManager.updateTaskEndDate(this.task.getId(), new Date());// 结束时间
			super.updateHis(this.task);//结束时更新
        }catch (Exception e)
        {
        	e.printStackTrace();
        	while (true) {
				logger.debug("检查任务状态");
				logger.debug("任务缓冲队列:" + this.pool.taskQueue.size());
				if (this.pool.taskQueue.isEmpty() || this.pool.IS_POOL_STOP) {
					this.pool.pausableThreadPool.shutdown();
					if (this.pool.pausableThreadPool.isTerminated()) {
//						super.updateTaskStatus(this.task);
						TaskManager.updateTaskStatus(task.getId(), 5);
						logger.info("<" + this.task.getTaskName()+ ">任务失败");
						if (isTaskRun) {
							TaskManager.taskMap.remove(this.task.getId());
						} 
						break;
					}
				}
				try {
					Thread.sleep(3000);
				} catch (InterruptedException e1) {
					e1.printStackTrace();
				}
			}
			TaskManager.updateTaskEndDate(this.task.getId(), new Date());// 结束时间
			super.updateHis(this.task);//结束时更新
        }
//  	finally{
//  		if(this.tgtCon!=null){
//  			try {
//  				this.tgtCon.close();
//  			} catch (SQLException e) {
//  				e.printStackTrace();
//  			}
//  		}
//  	}
         logger.info("OracleStruMigOracleTask.java:exited out run(): oracle数据库结构库到库迁移结束"); 	  
  	}
  	
  	
  	
  	public void waitFor()
  	{
  	}
  	
}
