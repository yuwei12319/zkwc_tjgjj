package com.as400.mask.local;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Date;
import java.util.List;

import org.apache.log4j.Logger;

import com.as400.utils.As400Broker;
import com.core.mask.DbToDbThread;
import com.core.pool.ThreadPool;
import com.core.utils.ContantsUtils;
import com.core.utils.DBUtils;
import com.core.utils.Helper;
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
 *  oracle数据复制到脱敏表的线程
 */

public class AS400LocalInsertTmpThread extends DbToDbThread implements Runnable{
	
	Logger logger= Logger.getLogger(AS400LocalInsertTmpThread.class);
	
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
	
	private String log_task_name;
	
	public AS400LocalInsertTmpThread(Task task,ThreadPool maskingPool,String tableTmp,String thread_sql,
			TableTask tableTask,String id,Users users,String tableName,Helper helper,
			String realPath,long threadNumber,String cols,long sourceCount
			,SourceTargetDef sourceDef){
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
		this.threadNumber = threadNumber;
		this.cols=cols;
		this.sourceCount = sourceCount; 
		this.sourceDef = sourceDef;
		this.log_task_name = task.getTaskName()+"_"+tableTask.getTableOwner()+"."+tableTask.getTableName();
	}
	
	public Connection getDbConnection(String sourceTargetId) {
		As400Broker ob=new As400Broker();
		Connection conn=ob.getAs400ConnById(sourceTargetId);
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
		logger.info(this.tableName+"第"+threadNumber+"个线程开始执行复制线程，SQL:"+insert_thread_sql);
		super.updateTableTaskStatus(this.tableTask.getTableId(), 8, 3);
		
		//执行复制
		Connection sourceConn = null;
		Statement source_st=null;
		Statement delStat=null;
		
		try {
			sourceConn = getDbConnection(this.tableTask.getSourceId());
			int status = tableTask.getStatus();
			
			if(status == TaskStatusContants.TABLE_TASK_STATUS_CREATE_TMP_SUCCEED || //12	创建临时表成功
			   status == TaskStatusContants.TABLE_TASK_STATUS_COPY_DATA_TO_TMP_FAILURE){//13	复制数据到临时表失败
				//复制数据>清除源表数据>开启脱敏线程
				boolean flag = copyDataToTmpTable(insert_thread_sql,this.tableTmp, sourceConn);
				if(!flag){//复制失败
					return;
				}

				if (!ContantsUtils.MASK_WAY_DB2UPDATE.equalsIgnoreCase(this.tableTask.getMaskWay())) {
					flag = truncateDataToSourceTable(sourceConn);
					if(!flag){//清除源表数据失败
						return;
					}
				}

				execMaskThread(sourceConn);//执行脱敏
			}else if(status == TaskStatusContants.TABLE_TASK_STATUS_COPY_DATA_TO_TMP_SUCCEED || //14	复制数据到临时表成功
					 status == TaskStatusContants.TABLE_TASK_STATUS_TRUNCATE_SOURCE_FAILURE ||//15	清空源表失败
					 status == TaskStatusContants.TABLE_TASK_STATUS_MASK_FAILURE || //17	脱敏失败
					 status == TaskStatusContants.TABLE_TASK_STATUS_FINISH_FAILURE		//18完成有失败 
			){
				//清除源表数据>开启脱敏线程
				this.flag = true;
				if (!ContantsUtils.MASK_WAY_DB2UPDATE.equalsIgnoreCase(this.tableTask.getMaskWay())) {
				boolean flag = truncateDataToSourceTable(sourceConn);
				if(!flag){//清除源表数据失败
					return;
				}}
				execMaskThread(sourceConn);//执行脱敏
			}else if(status == TaskStatusContants.TABLE_TASK_STATUS_TRUNCATE_SOURCE_SUCCEED  //16	清空源表成功
					 ){
				//开启脱敏线程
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
			flag = helper.getAS400Status(tableTask,users.getUserId(),this.cols,sourceConn,this.id,this.sourceCount);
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
			//	AS400LocalThread db2LocalMaskThread=new AS400LocalThread(task,tableName, 
		//				tableTask,tablePagings.get(i).getQuerysql(),tablePagings.get(i).getId(),realPath,tableTmp,i,
			//			this.sourceDef);
				AS400LocalThread db2LocalMaskThread= null;
				AS400LocalUpdateThread updateThread = null;
				if (!ContantsUtils.MASK_WAY_DB2UPDATE.equalsIgnoreCase(this.tableTask.getMaskWay())) {
					 db2LocalMaskThread=new AS400LocalThread(task,tableName,
							tableTask,tablePagings.get(i).getQuerysql(),tablePagings.get(i).getId(),realPath,tableTmp,i,this.sourceDef);
				}else{
					// 分页方式update
					 updateThread = new AS400LocalUpdateThread(task, tableName, tableTask,
							 tablePagings.get(i).getQuerysql(), tablePagings.get(i).getId(), realPath, tableTmp, i, null,
							maskingPool);
				}

				
				/*public AS400LocalThread(Task task,String tableName,
						TableTask tableTask,String thread_sql,String id,String realPath,String tableTmp,long threadNumber)*/
				
				while(true){
					try {
						Thread.sleep(1000);
					} catch (InterruptedException e) {
						e.printStackTrace();
					}
					if(this.maskingPool.taskQueue.size()<=ContantsUtils.QUEUE_SIZE){


						if (!ContantsUtils.MASK_WAY_DB2UPDATE.equalsIgnoreCase(this.tableTask.getMaskWay())) {
							this.maskingPool.addExecuteTask(db2LocalMaskThread);
						}else{
							this.maskingPool.addExecuteTask(updateThread);
						}
						logger.info("AS400:"+tableTask.getTableOwner()+"."+ tableTask.getTableName()+"脱敏线程"+i+"加入线程池..");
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
		
		logger.info(this.log_task_name+"_表用户:"+this.tableTask.getTableOwner()+"|源表:"+this.tableName+"|临时表:"+this.tableTmp);
		
		long tmpCount = DBUtils.queryCount(" select count(1) from "+this.tableTmp, sourceConn);
		
		long tabCount = DBUtils.queryCount(" select count(1) from "+this.tableName, sourceConn);
		
		logger.info(this.log_task_name+"_源表数据量:"+tabCount+"|临时表数据量:"+tmpCount);
		
		//临时表数据量 tmpCount  
		//源表数据量 tabCount  
		
		
		/**
		 * 源>临         创建临时表>>复制到临时表
		 * 源==临      临时表复制完成 
		 * 源<临         清除源表>>临时表脱敏到源表
		 * 源==临       临时表脱敏到源表完成
		 */
		
		if(tabCount <= tmpCount){//源表数量 <= 临时表数量   说明数据都在临时表中,才允许清除源表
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
						source_st.execute("delete from "+tableName);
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
	private boolean copyDataToTmpTable(String insertSql,String tableTmp,
			Connection sourceConn) throws SQLException, Exception {
		
		Statement source_st = null;
		try{
			source_st = sourceConn.createStatement();
			source_st.executeUpdate(insertSql); 
			updateTablePaging(this.id,TaskStatusContants.TABLE_PAGING_TASK_STATUS_SUCCEED);//成功
		}catch(Exception e){
			e.printStackTrace();
			logger.error("retCode=9057;retMessage=复制数据到临时表失败:" + e.getMessage()+"SQL=:"+insertSql);
			//改变分页表中执行状态
			updateTablePaging(this.id,TaskStatusContants.TABLE_PAGING_TASK_STATUS_FAILURE);//失败
			super.updateTableTaskStatus(tableTask.getTableId(), "retCode=9057;retMessage=复制数据到临时表失败:"+ e.getMessage(), TaskStatusContants.TABLE_TASK_STATUS_COPY_DATA_TO_TMP_FAILURE);
			//更新表的历史记录
			super.updateTaleHis(tableTask, task);
			
			DBUtils.executeSql("delete from "+tableTmp, sourceConn);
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
