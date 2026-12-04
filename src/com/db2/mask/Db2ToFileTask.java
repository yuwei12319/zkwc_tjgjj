package com.db2.mask;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;

import org.apache.log4j.Logger;

import com.core.mask.DbToFileTask;
import com.core.pool.ThreadPool;
import com.db2.utils.Db2Broker;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;

public class Db2ToFileTask extends DbToFileTask{

	private Logger logger = Logger.getLogger(Db2ToFileTask.class);
	Task task = null;
	ThreadPool pool = null ;
	
	public Db2ToFileTask(ThreadPool pool,Task task){
		this.pool = pool;
		this.task = task;
	}
	public Connection getDbConnection(String sourceTargetId) {
		Db2Broker ob=new Db2Broker();
		Connection conn=ob.getDb2ConnById(sourceTargetId);
		return conn;
	}
	public int getThreadRowNum() {
        int threadRowNum= 500000;
		return threadRowNum;
	}
	public void run(){
		
		Connection sourceConn = getDbConnection(this.task.getSourceId());
		Statement st = null;
		ResultSet rs = null;
		//任务表
		List<TableTask> list = super.getTableTask(this.task.getId());
		for(TableTask tableTask : list){

			long startime=System.currentTimeMillis();
			try {
				st = sourceConn.createStatement();
				String sql="select count(1) total from "+tableTask.getTableOwner()+"."+tableTask.getTableName();
				logger.debug("sql="+sql);
				rs=st.executeQuery(sql);
				if(null!=rs && rs.next()){
					int total= rs.getInt("total");
					logger.debug("total = "+ total);
					logger.debug("total/getThreadRowNum() = "+ total/getThreadRowNum());
					int tableThreadNum = total/getThreadRowNum()+1;
					for(int i=1;i<=tableThreadNum;i++){

						String thread_sql="SELECT * FROM (SELECT t.*, ROWNUM RN FROM (SELECT * FROM "+tableTask.getTableName()+") t WHERE ROWNUM <= "+(i*getThreadRowNum())+") WHERE RN > "+((i-1)*getThreadRowNum());
						Db2ToFileThread thread = new Db2ToFileThread(i,this.pool,
								task.getSourceId(),tableTask.getTableOwner(),tableTask.getTableName(),
								"F:/temp/export",tableTask.getTargetTableOwner(),tableTask.getTargetTableName(),
								thread_sql);
						this.pool.addExecuteTask(thread);
						logger.debug(thread_sql);

					}
					
				}
				long endtime = System.currentTimeMillis();
				logger.debug("total time = "+(endtime - startime));
				
				
			} catch (SQLException e) {
				e.printStackTrace();
			}finally{
				try {
					if(null != sourceConn && !sourceConn.isClosed()){
						sourceConn.close();
						sourceConn = null;
					}
					
					if(null != st ){
						st.close();
						st = null;
					}
					
					if(null != rs ){
						rs.close();
						rs = null;
					}
				} catch (SQLException e) {
					e.printStackTrace();
				}
			}
		}
		
		
	}


}
