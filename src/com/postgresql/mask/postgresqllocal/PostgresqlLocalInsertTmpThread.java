package com.postgresql.mask.postgresqllocal;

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
 *  oracle数据复制到脱敏表的线程
 */

public class PostgresqlLocalInsertTmpThread extends DbToDbThread implements Runnable{
	
	Logger logger= Logger.getLogger(PostgresqlLocalInsertTmpThread.class);
	
	private String tableName;//原表名
	private String tableTmp;//临时表名
	private String thread_sql;//分页sql
	private ThreadPool maskingPool;//脱敏的线程池
	private TableTask tableTask;
	private String id;//分页表的主键
	private Users users;
	private Helper helper;
	private String realPath;
	private Integer num;
	@SuppressWarnings("unused")
	private String columns;
	private String databasecharacter;
	private Task task;
	public PostgresqlLocalInsertTmpThread(Task task,ThreadPool maskingPool,String tableTmp,String thread_sql,TableTask tableTask,String id,Users users,String tableName,Helper helper,String realPath,Integer num,String columns,String databasecharacter){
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
	}
	
	public Connection getDbConnection(String sourceTargetId) {
		ConnectionBroker  ob = new ConnectionBroker();
		Connection conn = null;
		try {
			conn = ob.makePostgresqlConnection(sourceTargetId);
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
		
		String insert_thread_sql="";
		insert_thread_sql="insert into "+tableTmp+" "+thread_sql;
		logger.info(">>>>>>>>>>>"+this.tableName+"复制线程"+num+"开始了<<<<<<执行sql=:"+insert_thread_sql);
		super.updateTableTaskStatus(this.tableTask.getTableId(), 8, 3);
		
		//----执行复制----
		Connection sourceConn = null;
		Statement source_st=null;
		Statement delStat=null;
		try {
			sourceConn = getDbConnection(this.tableTask.getSourceId());
			
			try {
				source_st = sourceConn.createStatement();
			
				source_st.executeUpdate(insert_thread_sql); 
				//改变分页表中执行状态
				updateTablePaging(this.id,2);//成功
			} catch (Exception e) {
				try {
					updateTablePaging(this.id,3);//失败
				} catch (Exception e1) {
					e1.printStackTrace();
				}
				logger.error(this.tableName+"复制线程"+num+"retCode=8997;retMessage=分页复制数据到临时表失败:"+e.getMessage());
				super.updateTableTaskStatus(this.tableTask.getTableId(), 
						"分页复制数据到临时表["+tableTmp+"]失败:"+e.getMessage(), 5);
				Helper.insertTableErrorInf(task, tableTask,tableTmp, insert_thread_sql, this.thread_sql, 0, "分页复制到临时表异常:"+e.getMessage());
				return;
			}
			//---执行完----
			
			//查看是否有表任务结束
			boolean flag=false;
			try {
				flag = helper.getStatus(tableTask,users.getUserId());
			} catch (Exception e) {
				logger.error(this.tableName+"复制线程"+num+"retCode=8993;retMessage=本地脱敏执行插入到分页表失败"+e.getMessage());
				Helper.insertTableErrorInf(task, tableTask,tableTmp, insert_thread_sql, this.thread_sql, 0, "本地脱敏语句插入到分页表异常:"+e.getMessage());
			}
			if(flag){//复制完成,脱敏
				try {
					// 删除原表数据
					delStat = sourceConn.createStatement();
					delStat.execute("truncate table " + tableName);
				} catch (Exception e) {
					logger.error(this.tableName+"复制线程"+num+"::retCode=8994;retMessage=删除原表数据出现错误:"+ e.getMessage());
					super.updateTableTaskStatus(this.tableTask.getTableId(),3,5);
					super.updateTableTaskStatus(this.tableTask.getTableId(), 
							"删除原表数据出现错误:"+ e.getMessage(), 5);
					Helper.insertTableErrorInf(task, tableTask,tableTmp, insert_thread_sql, this.thread_sql, 0, "删除原表数据异常:"+e.getMessage());
					return;
				} 
				//获取脱敏sql
				TablePagingMapper tpm = (TablePagingMapper) SpringUtil.getBean("tablePagingMapper");
			    List<TablePaging> tablePagings = tpm.getTablePagingListByTableIdAndPagingType(tableTask.getTableId(),2);
				// 执行脱敏
				for (int i=0;i<tablePagings.size();i++) {

					PostgresqlLocalThread oralceLocalThread=new PostgresqlLocalThread(task,maskingPool,tableName, tableTask,tablePagings.get(i).getQuerysql(),tablePagings.get(i).getId(),realPath,tableTmp,i,databasecharacter);
					
					
					while(true){
						try {
							Thread.sleep(1000);
						} catch (InterruptedException e) {
							e.printStackTrace();
						}
						if(this.maskingPool.taskQueue.size()<=ContantsUtils.QUEUE_SIZE){
							this.maskingPool.addExecuteTask(oralceLocalThread);
							logger.info("Postgresql:"+tableTask.getTableOwner()+"."+ tableTask.getTableName()+"脱敏线程"+i+"加入线程池..");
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
			logger.info(">>>>>>>>>>>"+this.tableName+"复制线程"+num+"结束了<<<<<<<<<<<");
		}
		
	}

}
