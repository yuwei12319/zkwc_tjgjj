package com.file.importtodb;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.zip.ZipInputStream;

import org.apache.log4j.Logger;

import com.core.mask.TaskManager;
import com.core.pool.ThreadPool;
import com.zhhr.dao.SourceTargetDefMapper;
import com.zhhr.dao.TableTaskMapper;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.TableTask;
import com.zhhr.util.SpringUtil;
import com.zhhr.util.TaskStatusContants;

public abstract class FileImportToDbTask extends Thread {

	public Logger logger = Logger.getLogger(FileImportToDbTask.class);

	// 获得连接
	public abstract Connection getDbConnection(String sourceTargetId);

	/**
	 * 根据数据库用户(Oracle 和db2) 查询出带有外键的表 并将外键禁用
	 * 
	 * @param conn
	 * @param dataBaseName
	 * @throws SQLException
	 */
	public static List<String> queryForeigeKeyAndDisable(Connection conn,
			String dataBaseName, String dataType) throws SQLException {
		List<String> tableNameList = new ArrayList<String>();
		String constraintTable = null;
		String alterSessionSQL = null;
		// 查询有外键的表
		if ("DB2".equalsIgnoreCase(dataType)) {
			constraintTable = "select distinct tbname from SYSIBM.SYSTABCONST where tbcreator='"
					+ dataBaseName + "' and  CONSTRAINTYP= 'F'";
			alterSessionSQL = " set current_schema = " + dataBaseName;
		} else if ("ORACLE".equalsIgnoreCase(dataType)) {
			constraintTable = "select distinct table_name from dba_constraints  where constraint_type='R' and owner = '"
					+ dataBaseName + "'";
			alterSessionSQL = "alter session set current_schema = "
					+ dataBaseName;
		}else if ("SQLSERVER".equalsIgnoreCase(dataType)) {
			
		}
		Statement stmt = conn.createStatement();
		Statement stmtExe = conn.createStatement();
		stmt.execute(alterSessionSQL);
		ResultSet constraintTableRs = stmt.executeQuery(constraintTable);
		ResultSet constraintRS = null;
		String tableName = null;
		while (constraintTableRs.next()) {
			tableName = constraintTableRs.getString(1);
			tableNameList.add(tableName);
		}
		if (null != constraintTableRs) {
			constraintTableRs.close();
			constraintTableRs = null;
		}
		// 禁用外键的表
		
		
		if(null!=tableNameList && tableNameList.size()>=1){
			for (int i = 0; i < tableNameList.size(); i++) {
				String constraintSQL = null;
				if ("DB2".equalsIgnoreCase(dataType)) {
					constraintSQL = "select name from SYSIBM.SYSTABCONST where tbname='"
							+ tableNameList.get(i)
							+ "' and tbcreator='"
							+ dataBaseName + "' and  CONSTRAINTYP= 'F'";
				} else if ("ORACLE".equalsIgnoreCase(dataType)) {
					constraintSQL = "select CONSTRAINT_NAME from dba_constraints where owner='"
							+ dataBaseName
							+ "' and table_name='"
							+ tableNameList.get(i) + "' and constraint_type='R'";
				}
				stmt = conn.createStatement();
				constraintRS = stmt.executeQuery(constraintSQL);
				while (constraintRS.next()) {
					String constraintName = constraintRS.getString(1);
					String disableContraintSql = "";
					if ("DB2".equalsIgnoreCase(dataType)) {
						disableContraintSql = "ALTER TABLE \"" + tableNameList.get(i)
								+ "\" ALTER FOREIGN KEY " + constraintName
								+ " NOT ENFORCED";
					} else if ("ORACLE".equalsIgnoreCase(dataType)) {
						disableContraintSql = "alter table \"" + tableNameList.get(i)
								+ "\" disable constraint " + constraintName;
					}
					stmtExe.execute(disableContraintSql);
				}
				
			}
		}
		
		if (null != stmt) {
			stmt.close();
			stmt = null;
		}
		
		if(null != stmtExe){
			stmtExe.close();
			stmtExe = null;
		}
		
		if(null != constraintRS){
			constraintRS.close();
			constraintRS = null;
		}
		return tableNameList;
	}
	
	//通过taskid得到没有禁用任务表list
	public List<TableTask> getDisableTableTaskByTaskId(String taskId) {
		TableTaskMapper ttm = (TableTaskMapper)SpringUtil.getBean("tableTaskMapper");
		List<TableTask> list = ttm.getDisableTableTaskByTaskId(taskId);
		return list;
	}
	
	//通过taskid得到没有禁用且不是成功状态的任务表list
	public List<TableTask> getDisableAndFailTableTaskByTaskId(String taskId) {
		TableTaskMapper ttm = (TableTaskMapper)SpringUtil.getBean("tableTaskMapper");
		List<TableTask> list = ttm.getDisableAndFailTableTaskByTaskId(taskId);
		return list;
	}

	/**
	 * 启用外键(Oracle 和db2)
	 * 
	 * @param conn
	 * @param tableNameList
	 * @param dataBaseName
	 * @throws SQLException
	 */
	public void startUsingOracleForeigeKey(Connection conn,
			List<String> tableNameList, String dataBaseName, String dataType)
			throws SQLException {
		
		if(null == tableNameList  || tableNameList.size()<=0){
			return;
		}
		
		
		Statement stmt = conn.createStatement();
		Statement stmtExe = conn.createStatement();
		ResultSet constraintRS = null;
		
		
		
		for (int i = 0; i < tableNameList.size(); i++) {
			String constraintSQL = null;
			if ("DB2".equalsIgnoreCase(dataType)) {
				constraintSQL = "select name from SYSIBM.SYSTABCONST where tbname='"
						+ tableNameList.get(i)
						+ "' and tbcreator='"
						+ dataBaseName + "' and  CONSTRAINTYP= 'F'";
			} else if ("ORACLE".equalsIgnoreCase(dataType)) {
				constraintSQL = "select CONSTRAINT_NAME from dba_constraints where owner='"
						+ dataBaseName
						+ "' and table_name='"
						+ tableNameList.get(i) + "' and constraint_type='R'";
			}
			constraintRS = stmt.executeQuery(constraintSQL);
			while (constraintRS.next()) {
				String constraintName = constraintRS.getString(1);
				String enableContraintSql = null;
				if ("DB2".equalsIgnoreCase(dataType)) {
					enableContraintSql = "ALTER TABLE \"" + tableNameList.get(i)
							+ "\" ALTER FOREIGN KEY " + constraintName
							+ " ENFORCED";
				} else if ("ORACLE".equalsIgnoreCase(dataType)) {
					enableContraintSql = "alter table \"" + tableNameList.get(i)
							+ "\" enable constraint " + constraintName;
				}
				stmtExe.execute(enableContraintSql);
			}
		}
		
		if(null != stmt){
			stmt.close();
			stmt = null;
		}
		
		if(null != constraintRS){
			constraintRS.close();
			constraintRS = null;
		}
		
		if(null != stmtExe){
			stmtExe.close();
			stmtExe = null;
		}
	}

	/**根据taskId和状态数组查询数量
	 * @param taskId
	 * @param status
	 * @return
	 */
	public int getStatusCount(String taskId,Integer[] status){
		TableTaskMapper ttm = (TableTaskMapper)SpringUtil.getBean("tableTaskMapper");
		int statusCount = ttm.getStatusCount(taskId, status);
		return statusCount;
	}
	
	public int getTableTaskCount(String taskId){
		TableTaskMapper ttm = (TableTaskMapper)SpringUtil.getBean("tableTaskMapper");
		int count = ttm.getTableTaskCount(taskId);
		return count;
	}
	/**
	 * 检查任务状态
	 * 
	 * @param pool
	 * @param isTaskRun
	 * @param task
	 * @param isTableTaskRun
	 * @param tableTask
	 */
	public void checkTaskState(ThreadPool pool, String sourceId,String taskID) {
		// TODO 检查任务状态(任务结束后修改状态)
		while (true) {
			logger.debug("检查任务状态");
			logger.debug("任务缓冲队列:" + pool.taskQueue.size());
			if ((pool.taskQueue.isEmpty() && pool.pausableThreadPool.getQueue()
					.isEmpty())
					|| pool.IS_POOL_STOP) {
				pool.pausableThreadPool.shutdown();
				if (pool.pausableThreadPool.isTerminated()) {
					int total = getTableTaskCount(taskID);
					int error = getStatusCount(taskID, new Integer[]{TaskStatusContants.TABLE_TASK_STATUS_FAILURE});
					
					if(total == error){
						TaskManager.updateTaskEndDate(taskID,new Date());
						TaskManager.updateTaskStatus(taskID, TaskStatusContants.TASK_STATUS_FAILURE);
					}
					if(error > 0 && error < total){
						TaskManager.updateTaskEndDate(taskID,new Date());
						TaskManager.updateTaskStatus(taskID, TaskStatusContants.TASK_STATUS_FINISH_FAILURE);
					}
					if(error ==0){
						TaskManager.updateTaskEndDate(taskID,new Date());
						TaskManager.updateTaskStatus(taskID, TaskStatusContants.TASK_STATUS_SUCCEED);
					}
					logger.info("共计执行线程="	+ pool.pausableThreadPool.getCompletedTaskCount()+"|error=:"+error);
					TaskManager.taskMap.remove(sourceId);
					break;
				}
			}
		}
		try {
			Thread.sleep(1000);
		} catch (InterruptedException e) {
			e.printStackTrace();
		}
	}

	/**
	 * 解密
	 * 
	 * @param compressedStr
	 * @return
	 */
	public static final String unzip(String compressedStr) {
		if (compressedStr == null) {
			return null;
		}

		ByteArrayOutputStream out = null;
		ByteArrayInputStream in = null;
		ZipInputStream zin = null;
		String decompressed = null;
		try {
			byte[] compressed = new sun.misc.BASE64Decoder()
					.decodeBuffer(compressedStr);
			out = new ByteArrayOutputStream();
			in = new ByteArrayInputStream(compressed);
			zin = new ZipInputStream(in);
			zin.getNextEntry();
			byte[] buffer = new byte[1024];
			int offset = -1;
			while ((offset = zin.read(buffer)) != -1) {
				out.write(buffer, 0, offset);
			}
			decompressed = out.toString();
		} catch (IOException e) {
			decompressed = null;
		} finally {
			if (zin != null) {
				try {
					zin.close();
				} catch (IOException e) {
				}
			}
			if (in != null) {
				try {
					in.close();
				} catch (IOException e) {
				}
			}
			if (out != null) {
				try {
					out.close();
				} catch (IOException e) {
				}
			}
		}
		return decompressed;
	}
	/**
	 * 根据给定文件路径创在给定的连接中创建表结构
	 * zxs add 2017-5-24
	 * @param targetConn
	 * @param tableStructureFile
	 * @throws IOException 
	 * @throws SQLException 
	 */
	protected boolean createTargetTable(SourceTargetDef targetDef, Connection targetConn,String schema,String tableName,String createTableSql) throws IOException, SQLException {
		SourceTargetDefMapper stdm = (SourceTargetDefMapper)SpringUtil.getBean("sourceTargetDefMapper");
		SourceTargetDef std = stdm.selectByPrimaryKey(targetDef.getSourceTargetId());
		String databaseType = std.getDataBase();
		/*
		StringBuilder sb = new StringBuilder();
		File f = new File(tableStructureFileAbsolutepath);
		InputStream is = new FileInputStream(f);
		Reader reader    = new InputStreamReader(is); 
		BufferedReader br = new BufferedReader(reader);
		String line = null;
		while((line = br.readLine())!= null){
			sb.append(line).append(" ");
		}
		if(createTableSql.endsWith(";")){
			createTableSql=createTableSql.substring(0, sb.toString().lastIndexOf(";"));
		}
		*/
		createTableSql = createTableSql.replace("$SCHEMA", schema);
		Statement statement = targetConn.createStatement();
		ResultSet rs = null;
		String check_target_table =null;
		String drop_sql = "drop table \""+ schema + "\".\""+ tableName+"\"";
		if("DB2".equalsIgnoreCase(databaseType)){
			check_target_table = "SELECT count(*) NUM FROM  SYSCAT.TABLES WHERE TABSCHEMA='"+ schema+ "' and TABNAME='"+tableName+ "'";
		}else if("ORACLE".equalsIgnoreCase(databaseType)){
			check_target_table = "select count(*) NUM from all_all_tables  where owner='"+schema+ "' and table_name='"+ tableName + "'";
		}else if("SQLSERVER".equalsIgnoreCase(databaseType)){
			check_target_table = "SELECT count(*) NUM FROM sys.tables WHERE name = '"+tableName+"' and schema_id =(SELECT  schema_id from sys.schemas where name='"+schema+"')";
		}else if("MYSQL".equalsIgnoreCase(databaseType)){
			check_target_table = "SELECT count(*) NUM FROM information_schema.TABLES where TABLE_SCHEMA='"+schema+"' and TABLE_NAME = '"+tableName+"'";
			drop_sql = "drop table "+ schema + "."+ tableName;
		}else if("INFORMIX".equalsIgnoreCase(databaseType)){
			check_target_table = "select count(*) NUM from systables where owner = '"+schema+"' and tabname = '"+tableName+"'";
		}else if("GBASE".equalsIgnoreCase(databaseType)){
			check_target_table = "SELECT count(*) NUM FROM information_schema.TABLES where TABLE_SCHEMA='"+schema+"' and TABLE_NAME = '"+tableName+"'";
			drop_sql = "drop table "+ schema + "."+ tableName;
		}else if("POSTGRESQL".equalsIgnoreCase(databaseType)){
			//select * from  information_schema.tables where table_schema='public' and table_name='zxs_test';
			check_target_table = "SELECT count(*) NUM FROM information_schema.TABLES where TABLE_SCHEMA='"+schema+"' and TABLE_NAME = '"+tableName+"'";
		}else if("TERADATA".equalsIgnoreCase(databaseType)){
			check_target_table = "SELECT count(*) NUM FROM DBC.TABLES where databasename='"+schema+"' and tablename = '"+tableName+"'";
		}else if("GREENPLUM".equalsIgnoreCase(databaseType)){
			//select * from  information_schema.tables where table_schema='public' and table_name='zxs_test';
			check_target_table = "SELECT count(*) NUM FROM information_schema.TABLES where TABLE_SCHEMA='"+schema+"' and TABLE_NAME = '"+tableName+"'";
		}
		
		
		rs = statement.executeQuery(check_target_table);
		
		if (null != rs && rs.next()&& (rs.getInt("NUM") > 0)) {
			//statement.execute(drop_sql);
			logger.info(schema+"."+tableName+"目标表已经存在，不再创建！");
			return true;
		}
		
		logger.info("建表语句为："+createTableSql);
		String[] split = {};
		if("ORACLE".equalsIgnoreCase(databaseType)){
			split = createTableSql.split(";");
		}else{
			split = createTableSql.split("；");
		}
		boolean isTableBuildSuccessful = false;
		for(int i = 0;i < split.length;i++){
			
			logger.info(schema+"."+tableName+"建表语句：["+split[i]+"]");
			
			if(null != split[i] && !"".equals(split[i].trim()) ){
				isTableBuildSuccessful = statement.execute(split[i]);	
			}
			
		}
		/*
		if(br!=null){
			br.close();
		}
		*/
		if(statement!=null){
			statement.close();
		}
		if(rs!=null){
			rs.close();
		}
		return isTableBuildSuccessful;
		
	}

}
