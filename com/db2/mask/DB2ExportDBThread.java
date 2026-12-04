package com.db2.mask;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Date;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import org.apache.log4j.Logger;

import com.core.mask.DbToDbThread;
import com.core.pool.ThreadPool;
import com.core.utils.Helper;
import com.core.utils.ShellUtils;
import com.db2.utils.Db2Broker;
import com.jcraft.jsch.JSchException;
import com.oracle.utils.OracleBroker;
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

public class DB2ExportDBThread extends DbToDbThread implements Runnable{
	
	Logger logger= Logger.getLogger(DB2ExportDBThread.class);
	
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
	
	public DB2ExportDBThread(ThreadPool maskingPool,String tableTmp,String thread_sql,TableTask tableTask,String id,Users users,String tableName,Helper helper,String realPath,long threadNumber){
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
		
		logger.info("DB2本地脱敏复制数据到临时表["+tableName+"]线程"+this.threadNumber+"启动!");
		
		//1.生成shell脚本
		//2.执行shell脚本生成文件\
		//3.对文件脱敏
		//4.把文件load到数据库.
		
		String command = "";//执行命令
		try {
			ShellUtils.execLocalCmd(command);
		} catch (JSchException e2) {
			// TODO Auto-generated catch block
			e2.printStackTrace();
		}
		
		
		//----执行复制----
		Connection sourceConn = null;
		Statement source_st=null;
		Statement delStat=null;
		try {
			sourceConn = getDbConnection(this.tableTask.getSourceId());
			
			try {
				source_st = sourceConn.createStatement();
				String insert_thread_sql="insert into "+tableTmp+" "+thread_sql;
				source_st.executeUpdate(insert_thread_sql); 
				//改变分页表中执行状态
				updateTablePaging(this.id,2);//成功
			} catch (Exception e) {
				try {
					updateTablePaging(this.id,3);//失败
				} catch (Exception e1) {
					e1.printStackTrace();
				}
				logger.error("retCode=8997;retMessage=分页复制数据到临时表失败:"+e.getMessage());
				return;
			}
			//---执行完----
			
			//查看是否有表任务结束
			boolean flag=false;
			try {
				flag = helper.getStatus(tableTask,users.getUserId());
			} catch (Exception e) {
				logger.error("retCode=8993;retMessage=本地脱敏执行插入到分页表失败"+e.getMessage());
			}
			if(flag){//复制完成,脱敏
				try {
					// 删除原表数据
					delStat = sourceConn.createStatement();
					delStat.execute("truncate table " + tableName+" IMMEDIATE");
				} catch (Exception e) {
					logger.error("retCode=8994;retMessage=删除原表数据出现错误:"+ e.getMessage());
					return;
				} 
				//获取脱敏sql
				TablePagingMapper tpm = (TablePagingMapper) SpringUtil.getBean("tablePagingMapper");
			    List<TablePaging> tablePagings = tpm.getTablePagingListByTableIdAndPagingType(tableTask.getTableId(),2);
				// 执行脱敏
			    
			    
			    ExecutorService fixedThreadPool = Executors.newFixedThreadPool(5);
			    this.maskingPool = new ThreadPool(5);
			    for(int i=0;i<10;i++){
			    	//CopyOfDB2LocalThread db2LocalThread=new CopyOfDB2LocalThread(tableName, tableTask,tablePagings.get(i).getQuerysql(),tablePagings.get(i).getId(),realPath,tableTmp,i);
			    	DB2ExportDB2LocalThread db2LocalThread=new DB2ExportDB2LocalThread("", null,"","","","",i);
			    	
			    	// fixedThreadPool.execute(db2LocalThread);
			    	this.maskingPool.addExecuteTask(db2LocalThread);
			    }
			    
			    
			   /* ExecutorService fixedThreadPool = Executors.newFixedThreadPool(3);
			    
			   // this.maskingPool  =new ThreadPool(3);
			    
				for (int i=0;i<tablePagings.size();i++) {
					DB2LocalThread db2LocalThread=new DB2LocalThread(tableName, tableTask,tablePagings.get(i).getQuerysql(),tablePagings.get(i).getId(),realPath,tableTmp,i);
					
					
					
					//this.maskingPool.addExecuteTask(db2LocalThread);
					
					 fixedThreadPool.execute(db2LocalThread);
					
					logger.debug("进入脱敏队列:::"+i);
					
				}
				
				*/
				 fixedThreadPool.shutdown();  
				 
				   while (true) {
		                     if (fixedThreadPool.isTerminated()) {  
		                       break;  
		                     }  
		                     Thread.sleep(2000);  
		                   } 
				
				
			}
		} catch (Exception e) {
			e.printStackTrace();
		}finally{
			try {
				if(null!=sourceConn){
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
			
			logger.info("DB2本地脱敏复制数据到临时表["+tableName+"]线程"+this.threadNumber+"结束!");
		}
		
	}

}
