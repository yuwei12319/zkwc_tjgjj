package com.structure.db2.mask; 

import java.math.BigDecimal;
import java.security.InvalidParameterException;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;

import org.apache.log4j.Logger;
import org.hibernate.jdbc.util.FormatStyle;

import com.core.mask.DbStruMigFileTask;
import com.core.mask.TableTaskManager;
import com.core.mask.TaskManager;
import com.core.pool.ThreadPool;
import com.core.utils.ConnectionBroker;
import com.core.utils.DBUtils;
import com.core.utils.FileUtils;
import com.zhhr.dao.TaskMapper;
import com.zhhr.dao.TaskTabownerRelationMapper;
import com.zhhr.entity.DbStructure;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.entity.TaskHis;
import com.zhhr.entity.TaskTableSpaceReleation;
import com.zhhr.entity.TaskTabownerRelation;
import com.zhhr.entity.Users;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.SpringUtil;
/**
 * DB2 库结构迁移到文件
 * 
 * @author 王俊南
 *
 */
public class DB2StruMigFileTask extends DbStruMigFileTask {

	private static Logger logger = Logger.getLogger(DB2StruMigFileTask.class);
	Connection sourceConn;
	Connection targetConn;
	DbStructure ds;
	List<TaskTableSpaceReleation> ttsmList ;
	List<TaskTabownerRelation> ttrList ;
	Statement stmt = null;
	int sourceTableOwnerN = 0;

	Task task = null;
	TableTask tableTask = null;
	ThreadPool pool = null;
	Users users = null;
	List rss = new ArrayList();

	boolean isTaskRun = false; // 任务线程池
	boolean isTableTaskRun = false; // 表任务线程池
	String realPath = null;
	
	boolean startFlag=true;//启动任务的开关,启动是执行除了成功之外的
	public DB2StruMigFileTask(ThreadPool pool, Task task, DbStructure ds, Users users,String realPath,Boolean flag) {
		this.pool = pool;
		this.task = task;
		this.ds = ds;
		this.users = users;
		this.isTaskRun = true;
		this.isTableTaskRun = true;
		this.realPath = realPath;
	}

	@Override
	public Connection getDbConnection(String sourceTargetId) {
		ConnectionBroker ob = new ConnectionBroker();
		Connection conn = null;
		try {
			conn = ob.makeDB2Connection(sourceTargetId);
		} catch (Exception e) {
			e.printStackTrace();
		}
		return conn;
	}

	@SuppressWarnings("deprecation")
	public void run() {
		try {
  			if (isTaskRun) {
  				if(startFlag){//重新执行
  				}else{//执行(只执行失败的,但是第一次执行执行所有)
  					logger.info("全部任务已经执行成功!不再执行!");
					TaskManager.updateTaskStatus(this.task.getId(), 4);
					this.pool.destroyPool();
					TaskManager.taskMap.remove(this.task.getId());
					return;
  				}
  			}
  			if (isTaskRun) {
  				// 更新主任务的状态
  				TaskManager.updateTaskStatus(this.task.getId(), 3);// 3=执行中
  				TaskManager.updateTaskStartDate(this.task.getId(), new Date());
  				TaskManager.updateNullTaskEndDate(this.task.getId());// 结束时间先置空
  				TaskHis taskHis = super.insertMainHis(this.task);//插入主任务历史记录
  			} 
  			
  			TaskTabownerRelationMapper ttrm = (TaskTabownerRelationMapper)SpringUtil.getBean("taskTabownerRelationMapper");
  			TaskMapper taskMapper = (TaskMapper)SpringUtil.getBean("taskMapper");
  			ttrList = ttrm.getTaskTabownerRelationByTaskId(task.getAttribute1());
  			
  			TaskTabownerRelation relation = ttrList.get(0);
  			
  			FileUtils eds = new FileUtils();
  			
  			Connection sourceConn = getDbConnection(task.getSourceId());
  			Connection targetConn = getDbConnection(task.getTargetId());
  			String sourceTabowner = relation.getSourceTabowner();
  			String targetTabowner = relation.getTargetTabowner();
  			String file = "";
  			
  			String[] opts = ds.getOptKind().split(",");
  			
  			for(int i = 0;i < opts.length;i++){
  				String opt = opts[i];
	  			//生成序列
	  			if("1".equals(opt)){
	  				String sequence = getSequenceList(sourceTabowner,relation.getTargetTabowner(),sourceConn);
	  				file += sequence + "\n";
	  			}
	  			
	  			//生成建表语句
	  			if("2".equals(opt)){
	  				String sql = "select NAME,CREATOR from sysibm.systables where type='T' and creator='"+sourceTabowner+"'";
	  				Statement statement = null;
	  				ResultSet rst = null;
	  				StringBuffer sb = new StringBuffer();
	  				try{
						statement = sourceConn.createStatement();
						rst = statement.executeQuery(sql);
						while (rst.next()) {
							String srcTableName = rst.getString("NAME");
							String table = getCreateSqlByDatabaseMetaData(sourceConn, sourceTabowner, srcTableName, targetTabowner, srcTableName, null);
							table = FormatStyle.DDL.getFormatter().format(table);
							sb.append(table + ";\r\n");
						}
	  				}catch(Exception e){
	  					logger.error("获取建表语句失败：" + e.getMessage());
	  					e.printStackTrace();
	  				}finally{
	  					if(rst != null){
	  						rst.close();
	  					}
	  					if(statement != null){
	  						statement.close();
	  					}
	  				}
	  				
	  				file += sb.toString() + "\n";
	  			}
	  			
	  			//生成主键语句
	  			if("3".equals(opt)){
	  				String primaryKey = getPrimaryKey(sourceTabowner, targetTabowner, sourceConn);
	  				file += primaryKey + "\n";
	  			}
  			}
  			FileUtils.saveFile(ds.getFilePath()+ds.getFileName(), file);
  		  	
  		  	//导出文件是否加密
  		  	eds.enListAndWriteFileUnEncrypt(rss,ds.getFilePath()+ds.getFileName()); 
  		  	
  		  	// 4.检查线程池状态
  			while (true) {
  				logger.debug("检查任务状态");
  				logger.debug("任务缓冲队列:" + this.pool.taskQueue.size());
  				if (this.pool.taskQueue.isEmpty() || this.pool.IS_POOL_STOP) {
  					this.pool.pausableThreadPool.shutdown();
  					if (this.pool.pausableThreadPool.isTerminated()) {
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
    	}catch (Exception e) {
    		e.printStackTrace();
    		while (true) {
  				logger.debug("检查任务状态");
  				logger.debug("任务缓冲队列:" + this.pool.taskQueue.size());
  				if (this.pool.taskQueue.isEmpty() || this.pool.IS_POOL_STOP) {
  					this.pool.pausableThreadPool.shutdown();
  					if (this.pool.pausableThreadPool.isTerminated()) {
  						TaskManager.updateTaskStatus(task.getId(), 5);
  						logger.info("<" + this.task.getTaskName()+ ">任务失败");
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
  				} catch (InterruptedException e1) {
  					e1.printStackTrace();
  				}
  			}
			TaskManager.updateTaskEndDate(this.task.getId(), new Date());// 结束时间
			super.updateHis(this.task);//结束时更新
    	}
    	logger.info("DB2StruMigFileTask.java:exited out run(): 导出库结构到文件结束"); 	  
	}
	
	/**
	 * 获取Sequence
	 * @param srcSchema 源schema
	 * @param tarSchema 目标schema
	 * @param srcConn 源链接
	 * @return
	 */
	private String getSequenceList(String srcSchema, String tarSchema,Connection srcConn) {
		// CREATE SEQUENCE "KGL"."rbc_repid" AS BIGINT MINVALUE 1 MAXVALUE 999999999999999999 START WITH 1 INCREMENT BY 1 CACHE 20 CYCLE NO ORDER;
		String sql = "select * from sysibm.SYSSEQUENCES where seqschema = '" + srcSchema + "'";
		Statement st = null;
		ResultSet rs = null;
		if (srcConn == null) {
			throw new InvalidParameterException("conn is null");
		}
		if (srcSchema == null || tarSchema == null) {
			throw new InvalidParameterException("srcSchema or tarSchema or path is null");
		}
		StringBuilder sb = new StringBuilder();
		try {
			st = srcConn.createStatement();
			rs = st.executeQuery(sql);
			while (rs != null && rs.next()) {
				// SEQSCHEMA,SEQNAME,MINVALUE,MAXVALUE,START,INCREMENT,CACHE,CYCLE,ORDER
				String seqSchema = rs.getString("SEQSCHEMA");
				String seqName = rs.getString("SEQNAME");
				BigDecimal minValue = rs.getBigDecimal("MINVALUE");
				BigDecimal maxValue = rs.getBigDecimal("MAXVALUE");
				BigDecimal start = rs.getBigDecimal("START");
				BigDecimal increment = rs.getBigDecimal("INCREMENT");
				int cache = rs.getInt("CACHE");
				String cycle = rs.getString("CYCLE");// Y/N
				String order = rs.getString("ORDER");
				//是否清除目标库object
	  		  	if("Y".equalsIgnoreCase(ds.getIsDelete())){
	  		  		sb.append("DROP SEQUENCE \"" + tarSchema + "\".\"" + seqName + ";" + "\n");
	  		  	}
				sb.append("CREATE SEQUENCE \"").append(tarSchema)
						.append("\".\"").append(seqName)
						.append("\" AS BIGINT MINVALUE ").append(minValue)
						.append(" MAXVALUE ");
				sb.append(maxValue).append(" START WITH ").append(start)
						.append(" INCREMENT BY ").append(increment)
						.append(" CACHE ").append(cache);
				if ("Y".equalsIgnoreCase(cycle)) {
					sb.append(" CYCLE ");
				}
				if ("N".equalsIgnoreCase(order)) {
					sb.append(" NO ORDER");
				} else {
					sb.append(" ORDER");
				}
				sb.append(";\n");
			}
		} catch (SQLException e) {
			e.printStackTrace();
		} finally {
			try {
				if (rs != null) {
					rs.close();
				}
				if (st != null) {
					st.close();
				}
			} catch (SQLException e) {
				e.printStackTrace();
			}
		}

		return sb.toString();

	}
	
	/**
	 * 获取建表语句
	 * @version DB2v9
	 * @param srcCon
	 * @param sourceOwner
	 * @param srcTableName
	 * @param targetOwner
	 * @param tgtTableName
	 * @param tgtTmpTableSpace
	 * @return
	 */
	public static String getCreateSqlByDatabaseMetaData(Connection srcCon,String sourceOwner,String srcTableName,String targetOwner,String tgtTableName,String tgtTmpTableSpace){
		StringBuilder strBuf = new StringBuilder();
		StringBuilder strComment = new StringBuilder();//列字段注释
		String strPrimarySql = "";//添加主键sql
		String strIndexSql = "";//创建索引的sql
		Statement st = null;
		ResultSet rst = null;
		ResultSet rs = null;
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
		
		strBuf.append("CREATE TABLE  \"").append(targetOwner).append("\".\"").append(tgtTableName).append("\"(").toString();
		try {
			st = srcCon.createStatement();
			rst = st.executeQuery(sql);
			metaData = srcCon.getMetaData();
			
			int majorVersion = metaData.getDatabaseMajorVersion();
			int minorVersion = metaData.getDatabaseMinorVersion();
			
			logger.info(sourceOwner+"."+srcTableName+"数据版本信息["+majorVersion+"."+minorVersion+"]");
			
			rsmetaData = rst.getMetaData();
			int count = rsmetaData.getColumnCount();
			rst = st.executeQuery(sql2);
			while(rst != null && rst.next()){
				remarks = rst.getString("REMARKS"); //描述表的注释
				if(remarks != null && !"".equals(remarks)){
					strComment.append("Comment on table \""+targetOwner+"\".\""+tgtTableName+"\" is '"+remarks.replace("'","''").replace(";", "；")+"';");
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
					
					if((majorVersion>=9 && minorVersion>=7) || majorVersion>=10){
						isAutoIncrement = rs.getString("IS_AUTOINCREMENT");//列是否为自增
					}else{
						isAutoIncrement = "NO";
					}
					
					isNullable = rs.getString("IS_NULLABLE"); // 列是否包括null
					charOctetLength = rs.getInt("CHAR_OCTET_LENGTH");//对于 char 类型，该长度是列中的最大字节数
					columnDef = rs.getString("COLUMN_DEF");//该列的默认值
					if(remarks != null && !"".equals(remarks)){
						strComment.append("Comment on column \""+targetOwner+"\".\""+tgtTableName+"\" .\""+columnName+"\" is '"+remarks.replace("'","''").replace(";", "；")+"';");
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
				int a = 0;
				while(rst != null && rst.next()){
					String datapartitionname =  rst.getString("DATAPARTITIONNAME"); //数据分区名称
					String lowvalue = rst.getString("LOWVALUE"); //范围最低值
					String highvalue = rst.getString("HIGHVALUE"); //范围最高值
					String lowinclusive = rst.getString("LOWINCLUSIVE"); //最低包含
					String highinclusive = rst.getString("HIGHINCLUSIVE"); //最高包含
					if(a>0){
						builder.append(",");
					}
					if("Y".equalsIgnoreCase(lowinclusive) && "Y".equalsIgnoreCase(highinclusive)){
						builder.append(" part "+datapartitionname+" starting "+lowvalue+" ending "+highvalue);
					}else{
						builder.append(" part "+datapartitionname+" starting "+lowvalue);
					}
					a++;
				}
				createTableSql = builder.toString();
				createTableSql = createTableSql+" )";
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
				createTableSql = createTableSql +";"+strComment.toString();
			}
			
			return createTableSql.replace("LONG VARGRAPHIC(32700)", "LONG VARGRAPHIC");
		} catch (Exception e) {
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
	 * 获取建表语句
	 * @version DB2v8
	 * @param srcCon
	 * @param sourceOwner
	 * @param srcTableName
	 * @param targetOwner
	 * @param tgtTableName
	 * @param tgtTmpTableSpace
	 * @return
	 */
	public static String getCreateSqlByDatabaseMetaData2(Connection srcCon,String sourceOwner,String srcTableName,String targetOwner,String tgtTableName,String tgtTmpTableSpace){
		StringBuilder strBuf = new StringBuilder();
		StringBuilder strComment = new StringBuilder();//列字段注释
		String strPrimarySql = "";//添加主键sql
		String strIndexSql = "";//创建索引的sql
		Statement st = null;
		ResultSet rst = null;
		ResultSet rs = null;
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
		
		strBuf.append("CREATE TABLE  \"").append(targetOwner).append("\".\"").append(tgtTableName).append("\"(").toString();
		try {
			st = srcCon.createStatement();
			rst = st.executeQuery(sql);
			metaData = srcCon.getMetaData();
			
			int majorVersion = metaData.getDatabaseMajorVersion();
			int minorVersion = metaData.getDatabaseMinorVersion();
			
			logger.info(sourceOwner+"."+srcTableName+"数据版本信息["+majorVersion+"."+minorVersion+"]");
			
			rsmetaData = rst.getMetaData();
			int count = rsmetaData.getColumnCount();
			rst = st.executeQuery(sql2);
			while(rst != null && rst.next()){
				remarks = rst.getString("REMARKS"); //描述表的注释
				if(remarks != null && !"".equals(remarks)){
					strComment.append("Comment on table \""+targetOwner+"\".\""+tgtTableName+"\" is '"+remarks.replace("'","''").replace(";", "；")+"';");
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
					
					if((majorVersion>=9 && minorVersion>=7) || majorVersion>=10){
						isAutoIncrement = rs.getString("IS_AUTOINCREMENT");//列是否为自增
					}else{
						isAutoIncrement = "NO";
					}
					
					isNullable = rs.getString("IS_NULLABLE"); // 列是否包括null
					charOctetLength = rs.getInt("CHAR_OCTET_LENGTH");//对于 char 类型，该长度是列中的最大字节数
					columnDef = rs.getString("COLUMN_DEF");//该列的默认值

					if(remarks != null && !"".equals(remarks)){
						strComment.append("Comment on column \""+targetOwner+"\".\""+tgtTableName+"\" .\""+columnName+"\" is '"+remarks.replace("'","''").replace(";", "；")+"';");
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
			
			if(strComment.length()>0 && !"".equals(strComment.toString())){
				createTableSql = createTableSql +";"+strComment.toString();
			}
			
			return createTableSql.replace("LONG VARGRAPHIC(32700)", "LONG VARGRAPHIC");
		} catch (Exception e) {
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
				e2.printStackTrace();
			}
		}
	}
	
	/**
	 * 获得指定schema下的所有主键语句
	 * @param srcConnection
	 * @return
	 */
	@SuppressWarnings("unused")
	public static String getPrimaryKey(String sourSchema,String tarSchema, Connection srcConnection){
		if(sourSchema==null||srcConnection==null||tarSchema ==null){
			throw new InvalidParameterException("schema or connction is null");
		}
		//select K.TABNAME,k.COLNAME,k.CONSTNAME,t.type from SYSCAT.KEYCOLUSE k left join syscat.tabconst t on k.CONSTNAME = t.CONSTNAME where k.TABSCHEMA = 'DB2INST1' and t.type = 'P'
		String sql = "select K.TABNAME,k.COLNAME,k.CONSTNAME,t.type from SYSCAT.KEYCOLUSE k left join syscat.tabconst t on k.CONSTNAME = t.CONSTNAME where k.TABSCHEMA = '"+sourSchema+"' and t.type = 'P'";
		StringBuilder sb = new StringBuilder();
		Statement st = null;
		ResultSet rs = null;
		try{
			st = srcConnection.createStatement();
			rs = st.executeQuery(sql);
			while(rs!=null&&rs.next()){
				String tabName = rs.getString("TABNAME");
				String colName = rs.getString("COLNAME");
				String constName = rs.getString("CONSTNAME");
				//	ALTER TABLE HOST_MESSAGE ADD CONSTRAINT PK_ID PRIMARY KEY(ID)
				sb.append("ALTER TABLE \"").append(tarSchema).append("\".\"").append(tabName).append("\" ADD CONSTRAINT ").append(colName).append(" PRIMARY KEY (").append(constName).append(");\n");
			}
		}catch(Exception e){
			e.printStackTrace();
		}finally{
			if(rs!=null){
				try {
					rs.close();
				} catch (SQLException e) {
					e.printStackTrace();
				}
			}
			if(st!=null){
				try {
					st.close();
				} catch (SQLException e) {
					e.printStackTrace();
				}
			}
		}
		
		return sb.toString();
	}
	
	public static void main(String[] args) throws ClassNotFoundException, SQLException {
		Class.forName("com.ibm.db2.jcc.DB2Driver");
		String url ="jdbc:db2://172.16.1.249:50000/source";
		String user = "db2inst1";
		String pwd  = "123456";
		Connection conn = DriverManager.getConnection(url,user,pwd);
		String sql = getPrimaryKey("DB2INST1","dbo",conn);
		System.out.println(sql);
		
	}
}
