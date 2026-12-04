package com.db2.mask.db2local;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Date;
import java.util.List;

import org.apache.log4j.Logger;

import com.core.mask.DbToDbThread;
import com.core.pool.ThreadPool;
import com.core.utils.ContantsUtils;
import com.core.utils.Helper;
import com.db2.utils.Db2Broker;
import com.zhhr.dao.TablePagingMapper;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.TablePaging;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.entity.Users;
import com.zhhr.util.SpringUtil;
import com.zhhr.util.TaskStatusContants;

/**
 * @author 
 *  db2数据复制到脱敏表的线程
 */

public class DB2LocalCopyThread extends DbToDbThread implements Runnable{
	
	Logger logger= Logger.getLogger(DB2LocalCopyThread.class);
	
	private String tableName;//原表名
	private String tableTmp;//临时表名
	private String thread_sql;//分页sql
	private ThreadPool maskingPool;//脱敏的线程池
	private TableTask tableTask;
	private String id;//分页表的主键
	private Users users;
	private Helper helper;
	private String realPath;
	private long threadNumber;
	private Task task;
	private String cols;//去除自增列的所有列
	private long sourceCount;
	private SourceTargetDef sourceDef;
	private ThreadPool copyTaskPool;
	
	public DB2LocalCopyThread(Task task,ThreadPool maskingPool,String tableTmp,String thread_sql,TableTask tableTask,String id,Users users,String tableName,Helper helper,String realPath,long threadNumber,String cols,long sourceCount
			,SourceTargetDef sourceDef,ThreadPool copyTaskPool){
		this.task=task;
		
		this.tableTmp=tableTmp;
		this.thread_sql=thread_sql;
		this.tableTask=tableTask;
		this.id=id;
		this.users=users;
		this.tableName=tableName;
		this.helper=helper;
		this.realPath=realPath;
		this.threadNumber = threadNumber;
		this.cols=cols;
		this.sourceCount = sourceCount; 
		this.sourceDef = sourceDef;
		this.copyTaskPool = copyTaskPool;
		this.maskingPool=maskingPool;
	}
	
	public Connection getDbConnection(String sourceTargetId) {
		Db2Broker ob=new Db2Broker();
		Connection conn=ob.getDb2ConnById(sourceTargetId);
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
		insert_thread_sql = "insert into " + tableTmp + "(" + this.cols + ") " + thread_sql;
		logger.info(this.tableName+"第"+threadNumber+"个DB2LocalCopyThread开始执行复制线程，SQL:"+insert_thread_sql);
		super.updateTableTaskStatus(this.tableTask.getTableId(), 8, 3);
		
		//执行复制
		Connection sourceConn = null;
		Statement source_st=null;
		Statement delStat=null;
		
		try {
			sourceConn = getDbConnection(this.tableTask.getSourceId());
			
			if( this.copyTaskPool.IS_POOL_STOP){
				
				return;
			}
			
			if(null == sourceConn){
				examineSqlException(9999,task.getId(), this.maskingPool,this.copyTaskPool);	
			}
			
			int status = tableTask.getStatus();
			
			if(status == TaskStatusContants.TABLE_TASK_STATUS_CREATE_TMP_SUCCEED || //12	创建临时表成功
			   status == TaskStatusContants.TABLE_TASK_STATUS_COPY_DATA_TO_TMP_FAILURE){//13	复制数据到临时表失败
				//复制数据>清除源表数据>开启脱敏线程
				boolean flag = copyDataToTmpTable(insert_thread_sql, sourceConn);
				if(!flag){//复制失败
					return;
				}
				flag = truncateDataToSourceTable(sourceConn);
				if(!flag){//清除源表数据失败
					return;
				}
				execMaskThread(sourceConn);//执行脱敏
			}else if(status == TaskStatusContants.TABLE_TASK_STATUS_COPY_DATA_TO_TMP_SUCCEED || //14	复制数据到临时表成功
					 status == TaskStatusContants.TABLE_TASK_STATUS_TRUNCATE_SOURCE_FAILURE //15	清空源表失败
					 ||  status == TaskStatusContants.TABLE_TASK_STATUS_MASK_FAILURE //17	脱敏失败
				){
				
				//清除源表数据>开启脱敏线程
				this.flag = true;
				boolean flag = truncateDataToSourceTable(sourceConn);
				if(!flag){//清除源表数据失败
					return;
				}
				execMaskThread(sourceConn);//执行脱敏
			}else if(status == TaskStatusContants.TABLE_TASK_STATUS_TRUNCATE_SOURCE_SUCCEED || //16	清空源表成功
					
					 status == TaskStatusContants.TABLE_TASK_STATUS_FINISH_FAILURE){//18完成有失败
				//开启脱敏线程
				//查看是否有表任务结束
				
				//清除源表数据>开启脱敏线程
				this.flag = true;
				boolean flag = truncateDataToSourceTable(sourceConn);
				if(!flag){//清除源表数据失败
					return;
				}
				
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
			logger.info(this.tableName+"第"+threadNumber+"个DB2LocalCopyThread复制线程执行完成");
		}
		
	}

	/**
	 * 开启脱敏线程
	 * @param sourceConn
	 */
	private void execMaskThread(Connection sourceConn) {
		boolean flag = false;
		try {
			flag = helper.getDB2Status(tableTask,users.getUserId(),this.cols,sourceConn,this.id,this.sourceCount);
		} catch (Exception e) {
			logger.error(this.tableName+"第"+threadNumber+"个DB2LocalCopyThread复制线程,脱敏分页SQL插入到分页表失败"+e.getMessage());
			Helper.insertTableErrorInf(task, tableTask,tableTmp, "", this.thread_sql, 0, "脱敏分页SQL插入到分页表失败: "+e.getMessage());
		}
		//获取脱敏sql
		TablePagingMapper tpm = (TablePagingMapper) SpringUtil.getBean("tablePagingMapper");
		List<TablePaging> tablePagings = tpm.getTablePagingListByTableIdAndPagingType(tableTask.getTableId(),2);
		// 执行脱敏
		if(flag){
			for (int i=0;i<tablePagings.size();i++) {
				DB2LocalMaskThread db2LocalMaskThread=new DB2LocalMaskThread(task,tableName, tableTask,tablePagings.get(i).getQuerysql(),tablePagings.get(i).getId(),realPath,tableTmp,i,
						this.sourceDef,this.copyTaskPool,this.maskingPool);
				
				
				while(true){
					try {
						Thread.sleep(1000);
					} catch (InterruptedException e) {
						e.printStackTrace();
					}
					if(this.maskingPool.taskQueue.size()<=ContantsUtils.QUEUE_SIZE){
						this.maskingPool.addExecuteTask(db2LocalMaskThread);
						logger.info("DB2:"+tableTask.getTableOwner()+"."+ tableTask.getTableName()+"脱敏线程"+i+"加入线程池..");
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
	private boolean truncateDataToSourceTable(Connection sourceConn) throws Exception {
		Statement source_st = null;
		if(flag){
			try {
				// 删除原表数据
				source_st = sourceConn.createStatement();
				source_st.execute("truncate table " + tableName + " IMMEDIATE");
				updateTablePaging(this.id,TaskStatusContants.TABLE_PAGING_TASK_STATUS_SUCCEED);//成功
				super.updateTableTaskStatusByTableID(this.tableTask.getTableId(), "retCode=9058;retMessage=删除原表["+tableName+"]数据成功", TaskStatusContants.TABLE_TASK_STATUS_TRUNCATE_SOURCE_SUCCEED);
				tableTask.setRetmessage("retCode=9058;retMessage=删除原表["+tableName+"]数据成功");
				tableTask.setStatus(TaskStatusContants.TABLE_TASK_STATUS_TRUNCATE_SOURCE_SUCCEED);
				return true;
			} catch (Exception e) {
				
				try {
					source_st.execute("ALTER TABLE " + tableName + " ACTIVATE NOT LOGGED INITIALLY WITH EMPTY TABLE");
					updateTablePaging(this.id,TaskStatusContants.TABLE_PAGING_TASK_STATUS_SUCCEED);//成功
					super.updateTableTaskStatus(this.tableTask.getTableId(), "retCode=9058;retMessage=删除原表["+tableName+"]数据成功", TaskStatusContants.TABLE_TASK_STATUS_TRUNCATE_SOURCE_SUCCEED);
					tableTask.setRetmessage("retCode=9058;retMessage=删除原表["+tableName+"]数据成功");
					tableTask.setStatus(TaskStatusContants.TABLE_TASK_STATUS_TRUNCATE_SOURCE_SUCCEED);
					return true;
				} catch (Exception e2) {
					e2.printStackTrace();
					logger.error("retCode=9059;retMessage=删除原表数据出现错误:"+ e.getMessage());
					//改变分页表中执行状态
					updateTablePaging(this.id,TaskStatusContants.TABLE_PAGING_TASK_STATUS_FAILURE);//失败
					super.updateTableTaskStatus(this.tableTask.getTableId(), "retCode=9059;retMessage=删除原表数据失败:"+ e.getMessage(), TaskStatusContants.TABLE_TASK_STATUS_TRUNCATE_SOURCE_FAILURE);
					//更新表的历史记录
					super.updateTaleHis(tableTask, task);
					Helper.insertTableErrorInf(task, tableTask,tableTmp, "", this.thread_sql, 0, "删除原表数据失败 :"+e.getMessage());
					return false;
				}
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
	private boolean flag = false;
	private boolean copyDataToTmpTable(String insertSql,
			Connection sourceConn) throws SQLException, Exception {
		
		Statement source_st = null;
		try{
			source_st = sourceConn.createStatement();
			source_st.executeUpdate(insertSql); 
			updateTablePaging(this.id,TaskStatusContants.TABLE_PAGING_TASK_STATUS_SUCCEED);//成功
		}catch(Exception e){
			e.printStackTrace();
			logger.error("retCode=9057;retMessage=复制数据到临时表失败:" + e.getMessage());
			//改变分页表中执行状态
			updateTablePaging(this.id,TaskStatusContants.TABLE_PAGING_TASK_STATUS_FAILURE);//失败
			super.updateTableTaskStatus(tableTask.getTableId(), "retCode=9057;retMessage=复制数据到临时表失败:"+ e.getMessage(), TaskStatusContants.TABLE_TASK_STATUS_COPY_DATA_TO_TMP_FAILURE);
			//更新表的历史记录
			super.updateTaleHis(tableTask, task);
			Helper.insertTableErrorInf(task, tableTask,tableTmp, insertSql, this.thread_sql, 0, "复制数据到临时表失败 :"+e.getMessage());
			return false;
		}
		try {
			flag = helper.getStatus(tableTask,users.getUserId(),sourceConn,this.id);
		} catch (Exception e) {
			logger.error(this.tableName+"第"+threadNumber+"个OracleLocalCopyThread复制线程,脱敏分页SQL插入到分页表失败"+e.getMessage());
			Helper.insertTableErrorInf(task, tableTask,tableTmp, insertSql, this.thread_sql, 0, "脱敏分页SQL插入到分页表失败 :"+e.getMessage());
		}
		if(flag){
			//改变分页表中执行状态
			super.updateTableTaskStatusByTableID(this.tableTask.getTableId(), "retCode=9056;retMessage=复制数据到临时表["+tableTmp+"]成功", TaskStatusContants.TABLE_TASK_STATUS_COPY_DATA_TO_TMP_SUCCEED);
			tableTask.setRetmessage("retCode=9056;retMessage=复制数据到临时表["+tableTmp+"]成功");
			tableTask.setStatus(TaskStatusContants.TABLE_TASK_STATUS_COPY_DATA_TO_TMP_SUCCEED);
		}
		return true;
		
	}
}
