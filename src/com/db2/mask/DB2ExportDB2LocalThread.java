package com.db2.mask;

import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Iterator;
import java.util.List;

import org.apache.log4j.Logger;

import beans.JavaClassReaderInterface;

import com.core.mask.DbToDbThread;
import com.core.scan.MaskingInfo;
import com.core.utils.Helper;
import com.core.utils.RetMsg;
import com.db2.utils.Db2Broker;
import com.oracle.utils.OracleBroker;
import com.zhhr.dao.TableColumnsTaskMapper;
import com.zhhr.dao.TaskMapper;
import com.zhhr.entity.TableColumnsTask;
import com.zhhr.entity.TableTask;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.SpringUtil;

/**
 * @author 
 *  oracle本地脱敏线程
 */
@SuppressWarnings("unchecked")
public class DB2ExportDB2LocalThread  extends Thread{
	Logger logger= Logger.getLogger(DB2ExportDB2LocalThread.class);

	private String tableName;//原表名
	private TableTask tableTask;
	private String thread_sql;//分页脱敏sql
	private String id;//分页表主键
	private String realPath;
	private String tableTmp;
	
	private long threadNumber;
	
	public DB2ExportDB2LocalThread(String tableName,
							TableTask tableTask,String thread_sql,String id,String realPath,String tableTmp,long threadNumber){

		this.tableName=tableName;
		this.tableTask = tableTask;
		this.thread_sql=thread_sql;
		this.id=id;
		this.realPath=realPath;
		this.tableTmp=tableTmp;
		this.threadNumber = threadNumber;
	}
	
	public Connection getDbConnection(String sourceTargetId) {
		Db2Broker ob=new Db2Broker();
		Connection conn=ob.getDb2ConnById(sourceTargetId);
		return conn;
	}
	
	public void run() {
		logger.info("线程:: "+this.threadNumber+"开始!");
		 try {
			Thread.sleep(8000);
		} catch (InterruptedException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}  
		
		logger.info("线程:: "+this.threadNumber+"结束!");
	}

}
