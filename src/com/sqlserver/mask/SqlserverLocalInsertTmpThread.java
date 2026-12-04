package com.sqlserver.mask;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Date;
import java.util.List;

import org.apache.log4j.Logger;

import com.core.mask.DbToDbThread;
import com.core.pool.ThreadPool;
import com.core.utils.ConnectionBroker;
import com.core.utils.ContantsUtils;
import com.core.utils.Helper;
import com.zhhr.dao.TablePagingMapper;
import com.zhhr.entity.TablePaging;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.entity.Users;
import com.zhhr.util.SpringUtil;

/**
 * @author 
 *  mysql数据复制到脱敏表的线程
 */

public class SqlserverLocalInsertTmpThread extends DbToDbThread implements Runnable{
	
	Logger logger= Logger.getLogger(SqlserverLocalInsertTmpThread.class);
	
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
	private String cols;
	
	public SqlserverLocalInsertTmpThread(Task task,ThreadPool maskingPool,String tableTmp,String thread_sql,TableTask tableTask,String id,Users users,String tableName,Helper helper,String realPath,long threadNumber,String cols){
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
		this.cols = cols;
	}
	
	public Connection getDbConnection(String sourceTargetId) {
		Connection conn = null;
		ConnectionBroker connB = new ConnectionBroker();
		try {
			conn = connB.makeSqlserverConnection(sourceTargetId);
		} catch (Exception e) {
			e.printStackTrace();
		}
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
		
		logger.info("SQLSERVER本地脱敏复制数据到临时表["+tableName+"]线程"+this.threadNumber+"启动!");
		super.updateTableTaskStatus(this.tableTask.getTableId(), 8, 3);
		
		//----执行复制----
		Connection sourceConn = null;
		Statement source_st=null;
		Statement delStat=null;
		try {
			sourceConn = getDbConnection(this.tableTask.getSourceId());
			String insert_thread_sql="";
			try {
				source_st = sourceConn.createStatement();
				insert_thread_sql="insert into "+tableTmp+"("+this.cols+") "+thread_sql;
				source_st.executeUpdate(insert_thread_sql); 
				//改变分页表中执行状态
				updateTablePaging(this.id,2);//成功
			} catch (Exception e) {
				try {
					updateTablePaging(this.id,3);//失败
				} catch (Exception e1) {
					e1.printStackTrace();
				}
				logger.error("retCode=8997;retMessage=分页复制数据到临时表["+tableName+"]失败:"+e.getMessage()+"执行sql=insert_thread_sql=："+insert_thread_sql);
				
				super.updateTableTaskStatus(this.tableTask.getTableId(), 
						"分页复制数据到临时表["+tableName+"]失败:"+e.getMessage()+"执行sql=insert_thread_sql=："+insert_thread_sql, 5);
				Helper.insertTableErrorInf(task, tableTask, tableTmp, insert_thread_sql, this.thread_sql, 0, "分页复制到临时表异常:"+e.getMessage());
				return;
			}
			//---执行完----
			
			//查看是否有表任务结束
			boolean flag=false;
			try {
				flag = helper.getStatus(tableTask,users.getUserId());
			} catch (Exception e) {
				logger.error("retCode=8993;retMessage=本地脱敏执行插入到分页表失败"+e.getMessage());
				Helper.insertTableErrorInf(task, tableTask, tableTmp, insert_thread_sql, this.thread_sql, 0, "本地脱敏sql插入到分页表异常:"+e.getMessage());
			}
			if(flag){//复制完成,脱敏
				try {
					// 删除原表数据
					delStat = sourceConn.createStatement();
					delStat.execute("truncate table "+tableName);
				} catch (Exception e) {
					logger.error("retCode=8994;retMessage=删除原表数据出现错误:"+ e.getMessage());
					Helper.insertTableErrorInf(task, tableTask, tableTmp, insert_thread_sql, this.thread_sql, 0, "删除原表数据异常:"+e.getMessage());
					return;
				} 
				//获取脱敏sql
				TablePagingMapper tpm = (TablePagingMapper) SpringUtil.getBean("tablePagingMapper");
			    List<TablePaging> tablePagings = tpm.getTablePagingListByTableIdAndPagingType(tableTask.getTableId(),2);
				// 执行脱敏
				for (int i=0;i<tablePagings.size();i++) {
					SqlserverLocalThread sqlserverLocalThread=new SqlserverLocalThread(task,tableName, tableTask,tablePagings.get(i).getQuerysql(),tablePagings.get(i).getId(),realPath,tableTmp,i);
					while(true){
						try {
							Thread.sleep(1000);
						} catch (InterruptedException e) {
							e.printStackTrace();
						}
						if(this.maskingPool.taskQueue.size()<=ContantsUtils.QUEUE_SIZE){
							this.maskingPool.addExecuteTask(sqlserverLocalThread);
							logger.info("第"+tablePagings.get(i).getSeq()+"分页脱敏任务，加入线程池");
							break;
						}
					}
				}
			}
		} catch (Exception e) {
			e.printStackTrace();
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
			
			logger.info("SQLSERVER本地脱敏复制数据到临时表["+tableName+"]线程"+this.threadNumber+"结束!");
		}
		
	}

}
