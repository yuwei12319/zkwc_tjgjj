package com.mongodb.scan;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.apache.log4j.Logger;
import com.core.pool.ThreadPool;
import com.core.scan.ScanUtil;
import com.core.utils.ConnectionBroker;
import com.core.utils.DBUtils;
import com.mongodb.utils.MongoDBUtils;
import com.mongodb.utils.MongoDbConnection;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.util.ParamUtil;
import com.zhhr.vo.RuleMatchInf;
/**
 * @author yuwei
 *
 *Dec 31, 2016 10:42:23 AM
 */
public class MongDBScanThread implements Runnable{

	private static Logger logger = Logger.getLogger(MongDBScanThread.class);  
	

	String tableName;
	long scanCount;
	String character;
	String fileHeader;
	String fileSuffix;
	String splitTag;
	List eleList;
	String scanTaskId;
	String tableOwner;
	
	long scanNumber;
	long scanRate;
	String userId;
	String dbType;
	String sourceTargetId;
	long threadCount;
	ThreadPool pool=null;
	
	long scanWay;
	private Integer businessType;
	
	private SourceTargetDef sourceTargetDef;
	/**
	 * 
	 * @param tableName  表名
	 * @param scanCount  扫描数量
	 * @param character  字符集
	 * @param fileHeader 头文件
	 * @param fileSuffix 文件后缀
	 */
	public MongDBScanThread(long threadCount,String tableName,long scanCount,
			List eleList,String scanTaskId,String tableOwner,long scanNumber,long scanRate,
			String userId,String dbType,String sourceTargetId,long scanWay,ThreadPool pool,
			Integer businessType,SourceTargetDef sourceTargetDef){
		this.tableName = tableName;
		this.scanCount = scanCount;
		this.splitTag = splitTag;
		this.fileHeader = fileHeader;
		this.eleList = eleList;
		this.scanTaskId = scanTaskId;
		this.tableOwner = tableOwner;
		this.scanNumber = scanNumber;
		this.scanRate = scanRate;
		this.userId = userId;
		this.dbType = dbType;
		this.sourceTargetId = sourceTargetId;
		this.threadCount = threadCount;
		this.scanWay = scanWay;
		this.pool = pool;
		this.businessType=businessType;
		this.sourceTargetDef = sourceTargetDef;
	}
	
	@Override
	public void run() {
		
		logger.info(this.dbType+"数据库扫描线程["+this.threadCount+"]启动!");
		
		ScanUtil scanUtil = new ScanUtil();
		Map retMap = new HashMap();

		List sourceDataList = null;
		
		String eleName = null;
		String rule_id = null;
		String element_id = null;
		Map comMap = new HashMap();
		
		comMap.put("scanTaskId", this.scanTaskId);
		comMap.put("create_by", this.userId);
		comMap.put("SCAN_WAY",this.scanWay);
		
		Connection sourceConn= null;
		ConnectionBroker conBro = new ConnectionBroker();
		
		try {
			sourceConn = conBro.makeConnection(this.sourceTargetId,"");
		}catch(Exception e){
			logger.error(dbType+"_retCode=9999;retMessage=获取源数据库连接失败:"+e.getMessage());
			retMap.put("retCode","9999");
			retMap.put("retMessage","获取源数据库连接失败："+e.getMessage());
			e.printStackTrace();
		}
		
		try {
		
			sourceDataList = MongoDBUtils.getMongoColData((MongoDbConnection)sourceConn,this.tableOwner,this.tableName,(int)this.scanCount);
			
		
		
		String str = null;
		RuleMatchInf ruleMatchInf = null;
		for(int j=0;j<eleList.size();j++){//遍历算法
			if(this.pool.IS_POOL_STOP){
				break;
			}
			ruleMatchInf = (RuleMatchInf)this.eleList.get(j);
			eleName = ruleMatchInf.getEleName();
			rule_id = ruleMatchInf.getRuleId();
			element_id =ruleMatchInf.getElementId();
			comMap.put("SECURITY_RULE_ID", rule_id);
			comMap.put("ELEMENT_ID", element_id);
			
			try{
			
				str = scanUtil.scanData(null,ruleMatchInf,sourceDataList,this.tableOwner,this.tableName,this.scanNumber,this.scanRate,this.scanCount,this.businessType,comMap);

			}catch(Exception e){
				e.printStackTrace();
				scanUtil.insertScanErrorInf(this.scanTaskId,"扫描数据异常", e.getMessage(), "DB",this.userId);
				logger.error(dbType+"扫描数据异常：："+e.getMessage());
				continue;
			}
			
			if(null!=str && str.length()>=1){
				try{
					scanUtil.insertResult(comMap,this.tableOwner,this.tableName,str);
				}catch(Exception e){
					scanUtil.insertScanErrorInf(this.scanTaskId,"扫描结果入库", e.getMessage(), "DB",this.userId);
					logger.error(dbType+"扫描结果入库异常：："+e.getMessage());
					continue;
				}
			}
				
			}
		//根据参数设置SCAN_RESULT_PERCENT_TYPE=Y ,选择百分比最高的敏感项
		if("Y".equalsIgnoreCase(ParamUtil.getParamValue("SCAN_RESULT_PERCENT_TYPE"))){
			scanUtil.setScanResultMaxPercent(this.scanTaskId,this.tableOwner,this.tableName);
		}	
		
		scanUtil.updateCompleteCount(this.scanTaskId);
		
		logger.info(this.dbType+"数据库扫描线程["+this.threadCount+"]结束!");
		} catch (Exception e2) {
			e2.printStackTrace();
		}finally{
			try {
				sourceConn.close();
			} catch (SQLException e) {
				e.printStackTrace();
			}
		}
	
	}
}
