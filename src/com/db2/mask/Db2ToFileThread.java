package com.db2.mask;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;

import org.apache.log4j.Logger;

import com.core.pool.ThreadPool;
import com.db2.utils.Db2Broker;

/**
 * @author Administrator
 * db2到文件
 */
public class Db2ToFileThread  implements Runnable{
	
	Logger logger= Logger.getLogger(Db2ToFileThread.class);
	
	int thread_num;
	ThreadPool pool=null;

	String sourceId;
	String sourceOwner;
	String sourceTable;
	
	String targetPath;
	String targetOwner;
	String targetTable;
	String thread_sql;
	
	public Db2ToFileThread(  int thread_num,ThreadPool pool,
								String sourceId,String sourceOwner,String sourceTable,
			                    String targetPath,String targetOwner,String targetTable,
			                    String thread_sql){
		this.thread_num = thread_num;
		this.pool= pool;

		this.sourceId  = sourceId;
		this.sourceOwner = sourceOwner;
		this.sourceTable = sourceTable;
		this.targetPath = targetPath;
		this.targetOwner=targetOwner;
		this.targetTable=targetTable;
		this.thread_sql=thread_sql;
	}
	
	public Connection getDbConnection(String sourceTargetId) {
		Db2Broker ob=new Db2Broker();
		Connection conn=ob.getDb2ConnById(sourceTargetId);
		return conn;
	}
	
	
	public boolean createFile(File file)throws Exception{  
		  boolean flag=false;  
		  try{  
			   if(!file.exists()){  
				    file.createNewFile();  
				    flag = true;  
			   }else{
				   flag = true;
			   }
		  }catch(Exception e){ 
			  flag=false;
			  e.printStackTrace();  
		  }  
		  return flag;  
	} 
	 
	@SuppressWarnings("unused")
	public void run() {

		long start_time = System.currentTimeMillis();
		Connection sourceConn = getDbConnection(this.sourceId);
		try {
			Thread.sleep(1000);
		} catch (InterruptedException e2) {
			e2.printStackTrace();
		}
		
		
		File file = new File(this.targetPath+"/"+this.thread_num+".txt");
		try {
			this.createFile(file);
		} catch (Exception e1) {
			e1.printStackTrace();
		}
		Statement source_st = null;
		ResultSet source_rs = null;
		try {
			
			source_st = sourceConn.createStatement();
			source_rs = source_st.executeQuery(this.thread_sql);
			ResultSetMetaData rsmd = source_rs.getMetaData();
			long noOfColumns = rsmd.getColumnCount();
			int count = 1;
//			FileOutputStream out = new FileOutputStream(file);
			//BufferedWriter out = new BufferedWriter(new FileWriter(file));
			FileWriter fw = new FileWriter(file);
			int colDataType = 0;
			String columnName = null;
//			int batch_num = 20000;
//			int y=1;
			for(long i=1;source_rs.next() ;i++){
				if(pool.IS_POOL_STOP){
					break;
				}
//				int id = source_rs.getString(columnIndex);
//				String name1 = rs.getString("name1");
//				out.write(id+"\u0001"+name1+"\r\n");
				count = 1;
				for (; count <= noOfColumns; ++count) {
					colDataType = rsmd.getColumnType(count);
					columnName = rsmd.getColumnName(count);
					//index = colNames.indexOf(columnName);
					fw.append(source_rs.getString(count));
					fw.append("\u0001");
				}
				fw.append("\r\n");
			}

		   long end_time = System.currentTimeMillis();
		   fw.close(); 
		   logger.info("线程"+thread_num+":"+(end_time-start_time)/1000+"s");
		   
		   

		} catch (SQLException e) {
			e.printStackTrace();
		} catch (IOException e1) {
			e1.printStackTrace();
		}
        finally{
			if(null!= sourceConn){
				try {
					if(sourceConn != null && !sourceConn.isClosed()){
						sourceConn.close();
					}
					
					if(null != source_rs){
						source_rs.close();
						source_rs = null;
					}
					
					if(null != source_st){
						source_st.close();
						source_st = null;
					}
				} catch (SQLException e) {
					e.printStackTrace();
				}
			}

        }			
	}



}
