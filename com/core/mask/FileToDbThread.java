package com.core.mask;

import java.io.BufferedWriter;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadPoolExecutor;

import org.apache.log4j.Logger;

import com.core.pool.ThreadPool;
import com.core.utils.DBUtils;
import com.core.utils.FileUtils;
import com.core.utils.Helper;
import com.zhhr.dao.TableColumnsTaskMapper;
import com.zhhr.dao.TableTaskMapper;
import com.zhhr.dao.TaskMapper;
import com.zhhr.entity.TableColumnsTask;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.entity.TaskHis;
import com.zhhr.util.DictUtil;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.SpringUtil;
import com.zhhr.util.TaskHisUtil;

public  abstract class FileToDbThread{
	
	private Logger logger = Logger.getLogger(FileToDbThread.class);
	
	
	/**
	 * 从list<TableColumnsTask>中预处理sql
	 * @param list
	 * @return
	 */
	@SuppressWarnings("unchecked")
	public String getPretreatSql(String targetOwner,String targetTable,List<String> cols){
		
		String pre_sql="insert into \"" + targetOwner + "\".\"" + targetTable +"\" ";
		StringBuffer target_insert_coulumn = new StringBuffer();
		StringBuffer target_insert_value= new StringBuffer();
		
		for (Iterator it = cols.iterator(); it.hasNext();) {
			String column = (String) it.next();
			target_insert_coulumn.append("\""+column+ "\",");
			target_insert_value.append("?,");
		}
		pre_sql += "("+target_insert_coulumn.toString()+")";
		pre_sql += " values("+target_insert_value.toString()+")";
		pre_sql = pre_sql.replace(",)", ")");
		return pre_sql;		
	}
	
	/**
	 * 线程结束（设置表状态）
	 * @param targetTable 
	 * @param targetOwner 
	 * @param targetConn 
	 * @param sourceTable 
	 * @param sourceOwner 
	 * @param sourceConn 
	 * @return
	 */
	public boolean onThreadFinished(TableTask tableTask, Task task ,Connection targetConn, Connection sourceConn){
		return false;
	}
	
	/**
	 * 更新表状态
	 * @param tableId
	 * @param retMessage
	 * @param status
	 */
	public void updateTableTaskStatus(String  tableId,String retMessage,int status){
		
		TableTask table = new TableTask();
		
		table.setTableId(tableId);
		table.setEndDate(new Date());
		
		table.setStatus(status);
		table.setRetmessage(retMessage.replace("\"","＂"));
		TableTaskManager.updateTableTask(table);
		
	}
	
	/**
	 * 更新表状态
	 * @param tableId
	 * @param retMessage
	 * @param old_status
	 * @param new_status
	 */
	public void updateTableTaskStatus(String  tableId,int old_status,int new_status){
		
		TableTask table = new TableTask();
		
		table.setTableId(tableId);
		table.setStartDate(new Date());
		table.setStatus(new_status);
		
		TableTaskManager.updateStatusTableTask(table,old_status);
		
	}
	
	
	/**将跳过脏数据的脱敏任务信息写入到文件
	 * @param tableTask 表任务
	 * @param tableTotal 目标表数量
	 * @param sourceTotal 源表数量
	 */
	public void writeDirtyInfo(Task task,TableTask tableTask, long sourceTotal, long tableTotal){
		String logFilePath = ParamUtil.getParamValue("LOG_FILE_PATH")+"dirtyData";
		FileUtils.mkDir(logFilePath);
		Date date=new Date();
    	SimpleDateFormat formatter = new SimpleDateFormat("yyyyMMdd");
    	String format = formatter.format(date);
		String fileName=logFilePath+"/"+task.getTaskName()+"_"+format;
		try {
			FileUtils.mkFile(fileName);
		} catch (IOException e) {
			logger.error("创建跳过脏数据文件出错!");
			e.printStackTrace();
		}
		//写入文件
		BufferedWriter writer=null;
		try {
			writer=new BufferedWriter(new OutputStreamWriter(new FileOutputStream(fileName,true)));
			writer.write("表名: "+tableTask.getTableOwner()+"."+tableTask.getTableName()+"   跳过数量 : "+(sourceTotal-tableTotal));
			writer.newLine();
			writer.flush();
		} catch (Exception e) {
			logger.error("跳过脏数据信息写入到文件错误!");
		}finally{
			if(null!=writer){
				try {
					writer.close();
				} catch (IOException e) {
					e.printStackTrace();
				}
				writer=null;
			}
		}
	}
	
	
	/**
	 * 更新表数据量
	 * @param tableId
	 * @param retMessage
	 * @param status
	 */
	public void superupdateTableTaskCount(String  tableId,long sourceCount){
		
		TableTaskManager.updateTableTaskCount(tableId,sourceCount);
		
	}
	
	
	/**
	 * 更新表状态
	 * @param tableId
	 * @param retMessage
	 * @param status
	 */
	public void updateTableTaskStatus(String tableId,int status,long totalCount){
		
		TableTask table = new TableTask();
		table.setTableId(tableId);
		table.setTargetCount(totalCount);
		table.setSourceCount(totalCount);
		table.setStatus(status);
		table.setEndDate(new Date());
		TableTaskManager.updateTableTask(table);
		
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
	public Map<String,String> getColsMap(Connection targetConn, String tableOwner, String sourceDataBaseType, String tarTableName) throws SQLException{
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

	
	
	
	/**
	 * 查询
	 * @param targetConn
	 * @param string
	 * @param tarTableName
	 * @param sourceDataBaseType 
	 * @return
	 * @throws SQLException 
	 */
	public Map<String,String> getColsNewMap(Connection targetConn, String tableOwner, String sourceDataBaseType, String tarTableName) throws SQLException{
		
		String sql = "select * from \""+tableOwner+"\".\""+tarTableName+"\" where 1=2";
		logger.info(sql);
		
		return	DBUtils.queryColMap(sql, targetConn);
		
	
	}
	
	

	/**
	 * 获取列名
	 * @param tableId
	 * @return
	 */
	public List<String> getColStr(String tableId) {
		TableColumnsTaskMapper tctm = (TableColumnsTaskMapper) SpringUtil.getBean("tableColumnsTaskMapper");
		List<TableColumnsTask> list = tctm.getTableColumnsTaskListByTableId(tableId);
		List<String> cols=new ArrayList<String>();
		for (TableColumnsTask tableColumnsTask : list) {
			cols.add(tableColumnsTask.getColumnName());
		}
		return cols;
	}

	/**
	 * 对于无头文件无列名的情况,查询目标表的列
	 * @param targetConn
	 * @param targetTableOwner
	 * @param string
	 * @param tarTableName
	 * @return
	 * @throws SQLException 
	 */
	public List<String> getTargetColStr(Connection targetConn, String tableOwner, String sourceDataBaseType, String tarTableName) throws SQLException {
		List<String> list = new ArrayList<String>();
		Helper helper=new Helper();
		String get_col_map = null;
		if(sourceDataBaseType.equals("ORACLE")){
			get_col_map = helper.getSqlByActivityKey(sourceDataBaseType.toUpperCase(),"GET_COL_F2D_MAP");
		}else{
			get_col_map = helper.getSqlByActivityKey(sourceDataBaseType.toUpperCase(),"GET_COL_MAP");
		}
		get_col_map=get_col_map.replace("$OWNER", tableOwner);
		get_col_map=get_col_map.replace("$TABLENAME", tarTableName);
		
		Statement st = targetConn.createStatement();
		
		logger.info("get_col_map==:"+get_col_map);
		ResultSet rs = st.executeQuery(get_col_map);
		
		while(rs.next()){
			list.add(rs.getString(1));
		}
		
		if(null!=st){
			st.close();
		}
		if(null!=rs){
			rs.close();
		}
		return list;
	}
	
	/** 
	 * 更新表任务的历史记录
	 * @param tableTask
	 * @param task
	 */
	public void updateTaleHis(TableTask tableTask, Task task){
		TaskMapper tm = (TaskMapper)SpringUtil.getBean("taskMapper");
		TableTaskMapper ttm = (TableTaskMapper)SpringUtil.getBean("tableTaskMapper");
		Task ts = tm.selectByPrimaryKey(task.getId());
		TaskHis th = new TaskHis();
		th.setId(ts.getTaskHisId());
		TableTask tt = ttm.selectByPrimaryKey(tableTask.getTableId());
		TaskHis sth = TaskHisUtil.tableTaskTotaskHis(tt, th);
		sth.setId(tt.getTableHisId());
		TaskHisUtil.update(sth);
	}
	
	/**
	 * 从list<TableColumnsTask>中预处理sql
	 * @param list
	 * @return
	 */
	@SuppressWarnings("unchecked")
	public String getPretreatSqlNothing(String targetOwner,String targetTable,List<String> cols){
		
		String pre_sql="insert into " + targetOwner + "." + targetTable;
		StringBuffer target_insert_coulumn = new StringBuffer();
		StringBuffer target_insert_value= new StringBuffer();
		
		for (Iterator it = cols.iterator(); it.hasNext();) {
			String column = (String) it.next();
			target_insert_coulumn.append(column+",");
			target_insert_value.append("?,");
		}
		pre_sql += "("+target_insert_coulumn.toString()+")";
		pre_sql += " values("+target_insert_value.toString()+")";
		pre_sql = pre_sql.replace(",)", ")");
		return pre_sql;		
	}
	
	/**
	 * 从list<TableColumnsTask>中预处理sql
	 * @param list
	 * @return
	 */
	@SuppressWarnings("unchecked")
	public String getPretreatSqlMysql(String targetOwner,String targetTable,List<String> cols){
		
		String pre_sql="insert into " + targetOwner + "." + targetTable;
		StringBuffer target_insert_coulumn = new StringBuffer();
		StringBuffer target_insert_value= new StringBuffer();
		
		for (Iterator it = cols.iterator(); it.hasNext();) {
			String column = (String) it.next();
			target_insert_coulumn.append("`"+column+"`,");
			target_insert_value.append("?,");
		}
		pre_sql += "("+target_insert_coulumn.toString()+")";
		pre_sql += " values("+target_insert_value.toString()+")";
		pre_sql = pre_sql.replace(",)", ")");
		return pre_sql;		
	}
	
	/**
	 * 从list<TableColumnsTask>中预处理sql   sqlserver专用
	 * @param list
	 * @return
	 */
	public String getPretreatSqlSqlserver(String targetOwner,String targetTable,List<String> cols){
		
		String pre_sql="insert into " + targetOwner + ".[" + targetTable+"]";
		StringBuffer target_insert_coulumn = new StringBuffer();
		StringBuffer target_insert_value= new StringBuffer();
		
		for (Iterator it = cols.iterator(); it.hasNext();) {
			String column = (String) it.next();
			target_insert_coulumn.append("["+column+"],");
			target_insert_value.append("?,");
		}
		pre_sql += "("+target_insert_coulumn.toString()+")";
		pre_sql += " values("+target_insert_value.toString()+")";
		pre_sql = pre_sql.replace(",)", ")");
		return pre_sql;		
	}
	
	
	/**
	 * 检查Sql异常,如果是配置的异常比如空间不足等,就终止线程池整个任务结束!
	 * @param errorCode
	 * @param task_id
	 * @param pool
	 */
	public void examineSqlException(int errorCode,String task_id,ThreadPool pool){
		/*try {
			Thread.sleep(30000);
		} catch (InterruptedException e) {
			e.printStackTrace();
		}*/
		//errorCode = 8888;
		logger.error(">>>错误码===:"+errorCode);
		Map STOP_POOL_ERROR_CODE_MAP = DictUtil.dicMap.get("STOP_POOL_ERROR_CODE");
		
		if(STOP_POOL_ERROR_CODE_MAP.get(String.valueOf(errorCode)) != null){
			logger.error(STOP_POOL_ERROR_CODE_MAP.get(errorCode)+";任务结束!");

			if (null != pool) {
				
				TaskManager.updateTaskMessage(task_id,(String)STOP_POOL_ERROR_CODE_MAP.get(String.valueOf(errorCode)),5);
			//	System.out.println("==>>:"+(String)STOP_POOL_ERROR_CODE_MAP.get(String.valueOf(errorCode)));
				//TaskManager.updateTaskMessage(task_id,"表空间已满!",5);
				
				TaskManager.taskMap.remove(task_id);
				pool.destroyPool();
				
				ThreadPoolExecutor executor = pool.pausableThreadPool;
				
				if(null!=pool.pausableThreadPool){
					pool.pausableThreadPool.shutdown();
					// 销毁任务释放资源
					executor.shutdownNow();
				}
				
				
				
				pool.IS_POOL_STOP = true;
				while (true) {
					if (executor.isTerminated()) {
						TaskManager.taskMap.remove(task_id);
						break;
					}
					try {
						Thread.sleep(1000);
					} catch (InterruptedException e) {
						e.printStackTrace();
					}
				}
			
		}
			
		}
		
	}
	
	
public String getPretreatSqlSybase(String targetOwner,String targetTable,List<String> cols){
		
		String pre_sql="insert into " + targetOwner + "." + targetTable;
		StringBuffer target_insert_coulumn = new StringBuffer();
		StringBuffer target_insert_value= new StringBuffer();
		
		for (Iterator it = cols.iterator(); it.hasNext();) {
			String column = (String) it.next();
			target_insert_coulumn.append("\""+column+"\",");
			target_insert_value.append("?,");
		}
		pre_sql += "("+target_insert_coulumn.toString()+")";
		pre_sql += " values("+target_insert_value.toString()+")";
		pre_sql = pre_sql.replace(",)", ")");
		return pre_sql;		
	}
	
}
