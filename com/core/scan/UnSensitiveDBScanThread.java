package com.core.scan;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.apache.log4j.Logger;
import com.core.scan.ScanUtil;
import com.core.utils.ConnectionBroker;
import com.core.utils.DBUtils;
/**
 * @author yuwei
 * 2020.5.14  目前没有地方引用
 *Dec 31, 2016 10:42:23 AM
 */
public class UnSensitiveDBScanThread implements Runnable{

	private static Logger logger = Logger.getLogger(UnSensitiveDBScanThread.class);  

	String tableName;
	List<String> tableNames;
	String scanTaskId;
	String tableOwner;
	String userId;
	String sourceTargetId;
	long scanWay;
	/**
	 * 
	 * @param tableName  表名
	 * @param scanCount  扫描数量
	 * @param character  字符集
	 * @param fileHeader 头文件
	 * @param fileSuffix 文件后缀
	 */
	public UnSensitiveDBScanThread(String tableOwner,List<String> tableNames,String sourceTargetId,
			String userId,String scanTaskId,long scanWay){
		this.tableNames = tableNames;
		this.scanTaskId = scanTaskId;
		this.tableOwner = tableOwner;
		this.userId = userId;
		this.sourceTargetId = sourceTargetId;
		this.scanWay = scanWay;
	}
	
	@Override
	public void run() {
		
		Connection sourceConn= null;
		ConnectionBroker conBro = new ConnectionBroker();
		
		Map comMap = new HashMap();
		
		ScanUtil scanUtil = new ScanUtil();
		
		comMap.put("scanTaskId", this.scanTaskId);
		comMap.put("create_by", this.userId);
		comMap.put("SCAN_WAY",this.scanWay);
		comMap.put("SECURITY_RULE_ID", "");
		comMap.put("ELEMENT_ID", "");
		
		try {
			sourceConn = conBro.makeConnection(this.sourceTargetId,"");
	
		if(null!=this.tableNames && this.tableNames.size()>=0){
			for(String tableName1:this.tableNames){
				
				String colSql = "select * from \""+this.tableOwner+"\".\""+tableName1+"\" where 1=2";
				logger.info("获取列名sql=："+colSql);
				Map<String,String> ummatchMap = DBUtils.queryColMap(colSql, sourceConn);
				
				scanUtil.insertUnmatchResult(ummatchMap,this.tableOwner,tableName1,comMap);
				
				logger.info("获取列名sql=："+colSql+"结束！");
			}
		}
		
		}catch(Exception e){
			e.printStackTrace();
		}finally{
			if(null!=sourceConn){
				try {
					sourceConn.close();
				} catch (SQLException e) {
					// TODO Auto-generated catch block
					e.printStackTrace();
				}	
			}
			
		}
	
	}
}
