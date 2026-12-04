package com.oracle.mask.oraclelocal;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Date;
import java.util.List;
import org.apache.log4j.Logger;
import com.core.mask.DbToDbThread;
import com.core.pool.ThreadPool;
import com.core.utils.ContantsUtils;
import com.core.utils.DBUtils;
import com.core.utils.Helper;
import com.oracle.utils.OracleBroker;
import com.zhhr.dao.TablePagingMapper;
import com.zhhr.entity.TablePaging;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.entity.Users;
import com.zhhr.util.SpringUtil;
import com.zhhr.util.TaskStatusContants;

/**
 * oracle数据复制到临时表的线程
 * @author sinohuarui
 *
 */
public class OracleLocalCopyThread extends DbToDbThread implements Runnable{
	
	Logger logger= Logger.getLogger(OracleLocalCopyThread.class);
	
	private String tableName;//原表名
	private String tableTmp;//临时表名
	private String thread_sql;//分页sql
	private ThreadPool copyTaskPool;//复制数据线程池
	private ThreadPool maskingPool;//脱敏的线程池
	private TableTask tableTask;
	private String id;//分页表的主键
	private Users users;
	private Helper helper;
	private String realPath;
	private Integer num;
	private String columns;
	private String databasecharacter;
	private Task task;
	private long sourceCount;
	public OracleLocalCopyThread(Task task,ThreadPool copyTaskPool,ThreadPool maskingPool,String tableTmp,String thread_sql,TableTask tableTask,String id,Users users,String tableName,Helper helper,String realPath,Integer num,String columns,String databasecharacter,long sourceCount){
		this.task=task;
		this.maskingPool=maskingPool;
		this.tableTmp=tableTmp;
		this.thread_sql=thread_sql;
		this.tableTask=tableTask;
		this.id=id;
		this.users=users;
		this.tableName=tableName;
		this.helper=helper;
		this.realPath=realPath;
		this.num=num;
		this.columns=columns;
		this.databasecharacter=databasecharacter;
		this.sourceCount = sourceCount;
		this.copyTaskPool = copyTaskPool;
	}
	
	public Connection getDbConnection(String sourceTargetId) throws Exception {
		OracleBroker ob=new OracleBroker();
		Connection conn=ob.getOracleConnById(sourceTargetId,null);
		return conn;
	}
	
	//更新状态
	public void updateTablePaging(String id,Integer status) throws Exception{
		TablePagingMapper tablePagingMapper = (TablePagingMapper) SpringUtil.getBean("tablePagingMapper");//表任务分页表mapper
		TablePaging tablePaging=new TablePaging();
		tablePaging.setId(id);
		tablePaging.setStatus(status);//成功
		tablePaging.setCreationDate(new Date());
		tablePaging.setCreatedBy(this.users.getUserId());
		tablePagingMapper.updateByPrimaryKeySelective(tablePaging);
	}
	
	public void run() {
		String insert_thread_sql = "";
		insert_thread_sql = "insert into " + tableTmp + "(" + this.columns + ") " + thread_sql;
		logger.info(this.tableName+"第"+num+"个OracleLocalCopyThread开始执行复制线程，SQL:"+insert_thread_sql);
		super.updateTableTaskStatus(this.tableTask.getTableId(), 8, 3);
		
		//执行复制
		Connection sourceConn = null;
		Statement source_st=null;
		Statement delStat=null;
		
		try {
			
			if( this.maskingPool.IS_POOL_STOP){
				
				if(this.maskingPool !=null){
					this.maskingPool.destroyPool();	
				}
				
				return;
			}
			
			sourceConn = getDbConnection(this.tableTask.getSourceId());
			int status = tableTask.getStatus();
			
			if(status == TaskStatusContants.TABLE_TASK_STATUS_CREATE_TMP_SUCCEED || 
			   status == TaskStatusContants.TABLE_TASK_STATUS_COPY_DATA_TO_TMP_FAILURE){//复制数据>清除源表数据>开启脱敏线程
				
				//临时表可能有复制的数据   需要清除下临时表
			//	truncateTmpTab(tableTmp,sourceConn);
				
				boolean flag = copyDataToTmpTable(insert_thread_sql, sourceConn);
				if(!flag){//复制失败
					return;
				}
				flag = truncateDataToSourceTable(sourceConn);
			//	flag =false;
				if(!flag){//清除源表数据失败
					return;
				}
				execMaskThread(sourceConn);//执行脱敏
			}else if(status == TaskStatusContants.TABLE_TASK_STATUS_COPY_DATA_TO_TMP_SUCCEED || 
					 status == TaskStatusContants.TABLE_TASK_STATUS_TRUNCATE_SOURCE_FAILURE){//清除源表数据>开启脱敏线程
				this.flag=true;
				boolean flag = truncateDataToSourceTable(sourceConn);
			//	boolean flag = false;
				if(!flag){//清除源表数据失败
					return;
				}
				execMaskThread(sourceConn);//执行脱敏
			}else if(status == TaskStatusContants.TABLE_TASK_STATUS_TRUNCATE_SOURCE_SUCCEED ){//清空源表成功       临时表有全部数据,源表可能有部分脱敏数据  
				this.flag=true;
			/*	boolean flag = truncateDataToSourceTable(sourceConn);
				if(!flag){//清除源表数据失败
					return;
				}*/
				
				super.updateTableTaskTargetCount(tableTask.getTableId(),0);//将目标行数设置成0
				
				execMaskThread(sourceConn);//执行脱敏
			}else if( 
					 status == TaskStatusContants.TABLE_TASK_STATUS_MASK_FAILURE || 
					 status == TaskStatusContants.TABLE_TASK_STATUS_FINISH_FAILURE){//开启脱敏线程
				this.flag=true;
				boolean flag = truncateDataToSourceTable(sourceConn);
				/*if(!flag){//清除源表数据失败
					return;
				}*/
				super.updateTableTaskTargetCount(tableTask.getTableId(),0);//将目标行数设置成0
				//查看是否有表任务结束
				execMaskThread(sourceConn);//执行脱敏
			}
		} catch (Exception e) {
			e.printStackTrace();
			Helper.insertTableErrorInf(task, tableTask,tableTmp, "", this.thread_sql, 0, e.getMessage());
		}finally{
			try {
				if(null!=sourceConn && !sourceConn.isClosed()){
					sourceConn.close();
					sourceConn=null;
				}
				if(null!=source_st){
					source_st.close();
					source_st=null;
				}
				if(null!=delStat){
					delStat.close();
					delStat=null;
				}
			} catch (SQLException e) {
				e.printStackTrace();
			}
			logger.info(this.tableName+"第"+num+"个OracleLocalCopyThread复制线程执行完成");
		}
		
	}

	/**
	 * 开启脱敏线程
	 * @param sourceConn
	 */
	private void execMaskThread(Connection sourceConn) {
		boolean flag = false;
		try {
			flag = helper.getORACLEStatus(tableTask,users.getUserId(),this.columns,sourceConn,this.id,this.sourceCount);
		} catch (Exception e) {
			logger.error(this.tableName+"第"+num+"个OracleLocalCopyThread复制线程,脱敏分页SQL插入到分页表失败"+e.getMessage());
			Helper.insertTableErrorInf(task, tableTask,tableTmp, "", this.thread_sql, 0, "脱敏分页sql插入到分页表异常:"+e.getMessage());
		}
		//获取脱敏sql
		TablePagingMapper tpm = (TablePagingMapper) SpringUtil.getBean("tablePagingMapper");
		List<TablePaging> tablePagings = tpm.getTablePagingListByTableIdAndPagingType(tableTask.getTableId(),2);
		// 执行脱敏
		if(flag){
			for (int i=0;i<tablePagings.size();i++) {
				OracleLocalMaskThread oralceLocalThread=new OracleLocalMaskThread(task,maskingPool,tableName, tableTask,tablePagings.get(i).getQuerysql(),tablePagings.get(i).getId(),realPath,tableTmp,i,databasecharacter);
				while(true){
					try {
						Thread.sleep(1000);
					} catch (InterruptedException e) {
						logger.error("线程正在等待，正在强制执行停止...");
						//e.printStackTrace();
					}
					if(this.maskingPool.taskQueue.size()<=ContantsUtils.QUEUE_SIZE){
						this.maskingPool.addExecuteTask(oralceLocalThread);
						logger.info("ORACLE:"+tableTask.getTableOwner()+"."+ tableTask.getTableName()+"脱敏线程"+i+"加入线程池..");
						break;
					}
					
				}
			}
		}
	}

	/**
	 * 清除源表数据
	 * @param sourceConn
	 * @return
	 * @throws Exception
	 */
	private boolean flag = false;
	private boolean truncateDataToSourceTable(Connection sourceConn) throws Exception {
		Statement source_st = null;
		if(flag){
			try {
				// 删除原表数据
				source_st = sourceConn.createStatement();
				source_st.execute("truncate table " + tableName);
				updateTablePaging(this.id,TaskStatusContants.TABLE_PAGING_TASK_STATUS_SUCCEED);//成功
				super.updateTableTaskStatusByTableID(this.tableTask.getTableId(), "retCode=9058;retMessage=删除原表["+tableName+"]数据成功", TaskStatusContants.TABLE_TASK_STATUS_TRUNCATE_SOURCE_SUCCEED);
				tableTask.setRetmessage("retCode=9058;retMessage=删除原表["+tableName+"]数据成功");
				tableTask.setStatus(TaskStatusContants.TABLE_TASK_STATUS_TRUNCATE_SOURCE_SUCCEED);
				return true;
			} catch (Exception e) {
				e.printStackTrace();
				logger.error("retCode=9059;retMessage=删除原表数据出现错误:"+ e.getMessage());
				//改变分页表中执行状态
				updateTablePaging(this.id,TaskStatusContants.TABLE_PAGING_TASK_STATUS_FAILURE);//失败
				super.updateTableTaskStatus(this.tableTask.getTableId(), "retCode=9059;retMessage=删除原表数据失败:"+ e.getMessage(), TaskStatusContants.TABLE_TASK_STATUS_TRUNCATE_SOURCE_FAILURE);
				//更新表的历史记录
				super.updateTaleHis(tableTask, task);
				Helper.insertTableErrorInf(task, tableTask,tableTmp, "", this.thread_sql, 0, "删除原表数据异常:"+e.getMessage());
				return false;
			} 
		}
		return true;
	}

	/**
	 * 复制数据到临时表
	 * @param insertSql
	 * @param sourceConn
	 * @return
	 * @throws SQLException
	 * @throws Exception
	 */
	private boolean copyDataToTmpTable(String insertSql,
			Connection sourceConn) throws SQLException, Exception {
		
		Statement source_st = null;
		try{
			source_st = sourceConn.createStatement();
			logger.info("============="+insertSql);
			source_st.executeUpdate(insertSql); 
			updateTablePaging(this.id,TaskStatusContants.TABLE_PAGING_TASK_STATUS_SUCCEED);//成功
			
//			String aa = "aa".split(",")[1];
			
		}catch(SQLException e){
			e.printStackTrace();
			logger.error("retCode=9057;retMessage=复制数据到临时表失败:" + e.getMessage());
			//改变分页表中执行状态
			updateTablePaging(this.id,TaskStatusContants.TABLE_PAGING_TASK_STATUS_FAILURE);//失败
			super.updateTableTaskStatus(tableTask.getTableId(), "retCode=9057;retMessage=复制数据到临时表失败:"+ e.getMessage(), TaskStatusContants.TABLE_TASK_STATUS_COPY_DATA_TO_TMP_FAILURE);
			//更新表的历史记录
			super.updateTaleHis(tableTask, task);
			
			examineSqlException(e.getErrorCode(),task.getId(), this.copyTaskPool,this.maskingPool);
			
			//examineSqlException(9999,task.getId(), this.copyTaskPool,this.maskingPool);
			
			Helper.insertTableErrorInf(task, tableTask,tableTmp, insertSql, this.thread_sql, 0, "复制数据到临时表异常:"+e.getMessage());
			return false;
		}
		try {
			flag = helper.getStatus(tableTask,users.getUserId(),sourceConn,this.id);
		} catch (Exception e) {
			logger.error(this.tableName+"第"+num+"个OracleLocalCopyThread复制线程,脱敏分页SQL插入到分页表失败"+e.getMessage());
			Helper.insertTableErrorInf(task, tableTask,tableTmp, insertSql, this.thread_sql, 0, "脱敏分页sql插入到分页表异常:"+e.getMessage());
		}
		if(flag){
			//改变分页表中执行状态
			super.updateTableTaskStatusByTableID(this.tableTask.getTableId(), "retCode=9056;retMessage=复制数据到临时表["+tableTmp+"]成功", TaskStatusContants.TABLE_TASK_STATUS_COPY_DATA_TO_TMP_SUCCEED);
			tableTask.setRetmessage("retCode=9056;retMessage=复制数据到临时表["+tableTmp+"]成功");
			tableTask.setStatus(TaskStatusContants.TABLE_TASK_STATUS_COPY_DATA_TO_TMP_SUCCEED);
		}
		return true;
		
	}

	/**
	 * 创建临时表
	 * @param sourceConn
	 * @param tableTask
	 * @throws SQLException
	 */
	private boolean createTmpTable(Connection sourceConn, TableTask tableTask)
			throws SQLException {
		try{
			String tableSql = tableTask.getCreateTableSql();
			DBUtils.executeSql(tableSql, sourceConn);
			super.updateTableTaskStatus(tableTask.getTableId(), "retCode=9054;retMessage=创建临时表成功", TaskStatusContants.TABLE_TASK_STATUS_CREATE_TMP_SUCCEED);
			tableTask.setRetmessage("retCode=9054;retMessage=创建临时表成功");
			tableTask.setStatus(TaskStatusContants.TABLE_TASK_STATUS_CREATE_TMP_SUCCEED);
			return true;
		}catch(Exception e){
			e.printStackTrace();
			logger.error("retCode=9055;retMessage=创建临时表失败:" + e.getMessage());
			super.updateTableTaskStatus(tableTask.getTableId(), "retCode=9055;retMessage=创建临时表失败:"+ e.getMessage(), TaskStatusContants.TABLE_TASK_STATUS_CREATE_TMP_FAILURE);
			return false;
		}
	}
	
	/**
	 * 判断表数据量是否为空
	 * @param conn
	 * @param tableName
	 * @return
	 */
	public boolean isNull(Connection conn,String tableName)throws Exception{
		boolean isNull =false;
		Statement stat =null;
		ResultSet rs =null;
		try{
			String sql = "select * from  " +tableName+"  where rownum = 1";
			stat = conn.createStatement();
			rs = stat.executeQuery(sql);
			isNull  = rs.next();
		}catch(Exception e){
			e.printStackTrace();
			logger.error("retCode=9064;retMessage="+tableName+"判断表是否为空异常:"+e.getMessage());
			throw new Exception(e);

		}finally{
			if(rs!=null){
				try {
					rs.close();
				} catch (SQLException e) {
					e.printStackTrace();
				}
			}
			if(stat!=null){
				try {
					stat.close();
				} catch (SQLException e) {
					e.printStackTrace();
				}
			}
		}
		return isNull;
	}
	
	
	
}
