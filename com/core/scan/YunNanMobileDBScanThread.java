package com.core.scan;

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
import com.hive.utils.HiveDBUtil;
import com.hive.utils.HiveHelper;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.util.ParamUtil;
import com.zhhr.vo.RuleMatchInf;

/**
 * @author yuwei
 *
 *Dec 31, 2016 10:42:23 AM
 */
public class YunNanMobileDBScanThread implements Runnable{

	private static Logger logger = Logger.getLogger(YunNanMobileDBScanThread.class);  
	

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
	String querySql;
	long threadCount;
	ThreadPool pool=null;
	
	long scanWay;
	private Integer businessType;
	private String MainTableName;
	
	private SourceTargetDef sourceTargetDef;
	/**
	 * 
	 * @param tableName  表名
	 * @param scanCount  扫描数量
	 * @param character  字符集
	 * @param fileHeader 头文件
	 * @param fileSuffix 文件后缀
	 */
	public YunNanMobileDBScanThread(long threadCount,String tableName,long scanCount,
			List eleList,String scanTaskId,String tableOwner,long scanNumber,long scanRate,
			String userId,String dbType,String sourceTargetId,String querySql,long scanWay,ThreadPool pool,
			Integer businessType,String MainTableName,SourceTargetDef sourceTargetDef ){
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
		this.querySql = querySql;
		this.threadCount = threadCount;
		this.scanWay = scanWay;
		this.pool = pool;
		this.businessType=businessType;
		this.MainTableName = MainTableName;
		this.sourceTargetDef = sourceTargetDef;
	}
	
	@Override
	public void run() {
		
		logger.info(this.dbType+"数据库扫描线程["+this.threadCount+"]启动!querySql=:"+this.querySql);
		Long startTime = System.currentTimeMillis();
		
		ScanUtil scanUtil = new ScanUtil();
		String querySql=null;
		String queryDataSQL = null;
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
			//return ;
		}
		//查询是否分区
		List<String> partCols= null;
		
		try {
		
		//遍历表名
		//tableName = tabs.get(n);
		//queryTabSql =  "select * from "+owner+"."+tabs.get(n)+" where rownum<="+scanCount;
		//SELECT * FROM $TABLENAME WHERE ROWNUM<=$COUNT
		//获取源表需扫描的数据
		try{
			
			querySql = this.querySql.replace("$OWNER", this.tableOwner).replace("$TABLENAME",this.tableName).replace("$COUNT", String.valueOf(this.scanCount));
			
			if("HIVE".equalsIgnoreCase(this.dbType)){
				HiveDBUtil hiveDBUtil = new HiveDBUtil();
				logger.info(this.dbType+"数据库["+this.tableOwner+"."+this.tableName+"]扫描线程["+this.threadCount+"]查询数据START!");
				
				
				try{
					sourceDataList = hiveDBUtil.queryListMapByYunNanMobile(this.tableOwner,this.tableName,querySql,this.scanCount,sourceConn);	
				}catch(Exception e){
					logger.error(this.dbType+"数据库["+this.tableOwner+"."+this.tableName+"]扫描线程["+this.threadCount+"]查询数据异常:"+e.getMessage());
					e.printStackTrace();
					return;
				}
				
				
				
				logger.info(this.dbType+"数据库["+this.tableOwner+"."+this.tableName+"]扫描线程["+this.threadCount+"]查询数据END!");
			}else{
				sourceDataList = DBUtils.queryListMapByScan(querySql,sourceConn,sourceTargetDef.getFileCharset());
				Long endTime = System.currentTimeMillis();
				logger.info(this.dbType+"数据库["+this.tableOwner+"."+this.tableName+"]扫描线程["+this.threadCount+"]获取数据库数据完成!用时:"+((endTime-startTime)/1000)+"秒");
				//sourceDataList = ScanUtil.queryListRemoveNumberMap(querySql,sourceConn);
			}
			
			//sourceDataList = DBUtils.queryListTrimMap(querySql,sourceConn);
			
			
			
			if("HIVE".equalsIgnoreCase(dbType)){
				try {
				//	sourceConn = conBro.makeConnection(this.sourceTargetId,"");
					logger.info(this.dbType+"数据库["+this.tableOwner+"."+this.tableName+"]扫描线程["+this.threadCount+"]获取分区表分区地段START!");
					partCols = HiveHelper.getPartitionFields(sourceConn, this.tableOwner, this.tableName);
					logger.info(this.dbType+"数据库["+this.tableOwner+"."+this.tableName+"]扫描线程["+this.threadCount+"]获取分区表分区地段END!");
				} catch (Exception e) {
					logger.error(dbType+"_retCode=9999;retMessage=获取源数据库连接失败:"+e.getMessage());
					retMap.put("retCode","9999");
					retMap.put("retMessage","获取源数据库连接失败："+e.getMessage());
					e.printStackTrace();
				}finally{
					/*if(null!=sourceConn){
						sourceConn.close();
						sourceConn=null;
					}*/
				}
			}
			
			if("DB2".equalsIgnoreCase(dbType)){//针对DB2分区表
				try {
				//	sourceConn = conBro.makeConnection(this.sourceTargetId,"");
					String sql ="select cast(cast(datapartitionexpression as clob(100)) " +
							"as varchar(100)) partitionkey from syscat.datapartitionexpression " +
							"where tabname='"+this.tableName+"' and tabschema='"+this.tableOwner+"' with ur";
					partCols = DBUtils.queryListString(sql, sourceConn);
				}catch(Exception e){
					logger.error(dbType+"_retCode=9999;retMessage=获取源数据库连接失败:"+e.getMessage());
					retMap.put("retCode","9999");
					retMap.put("retMessage","获取源数据库连接失败："+e.getMessage());
					//return ;
				}finally{
					/*if(null!=sourceConn){
						sourceConn.close();
						sourceConn=null;
					}*/
				}
			}
			
		}catch(SQLException e){
			scanUtil.insertScanErrorInf(this.scanTaskId, querySql, e.getMessage(), "DB",this.userId);
			logger.error(this.dbType+"获取表数据异常:"+e.getMessage()+"SQL:"+querySql);
			//e.printStackTrace();
			//retMap.put("retCode","9995");
			//retMap.put("retMessage","获取owner用户下的所有表名异常");
			//return retMap;
		}finally{
			try {
				if(null!=sourceConn){
					sourceConn.close();
					sourceConn=null;
				}
			} catch (SQLException e) {
				// TODO Auto-generated catch block
				//e.printStackTrace();
			}
		}
		
		String str = null;
		RuleMatchInf ruleMatchInf = null;
		for(int j=0;j<eleList.size();j++){//遍历算法
			if(this.pool.IS_POOL_STOP){
				break;
			}
			ruleMatchInf = (RuleMatchInf)this.eleList.get(j);
			eleName = ruleMatchInf.getEleName();//(String)((Map)eleList.get(j)).get("DATA_SEARCH_PATTERN_VALUE");
			rule_id = ruleMatchInf.getRuleId();//(String)((Map)eleList.get(j)).get("SECURITY_RULE_ID");
			element_id =ruleMatchInf.getElementId();// (String)((Map)eleList.get(j)).get("ELEMENT_ID");
			comMap.put("SECURITY_RULE_ID", rule_id);
			comMap.put("ELEMENT_ID", element_id);
			
			/*if("GREENPLUM".equalsIgnoreCase(dbType)){//针对GP分区表
				try {
					sourceConn = conBro.makeConnection(this.sourceTargetId,"");
					String sql =" select attname as columnname from pg_attribute where attnum in(select " +
					"paratts[0] from pg_partition where parrelid=(select oid " +
					"from pg_class where oid='\""+this.tableOwner+"\".\""+this.tableName+"\"'::regclass))" +
					" and attrelid= (select oid from pg_class where oid='\""+this.tableOwner+
					"\".\""+this.tableName+"\"'::regclass)";
					partCols = DBUtils.queryListString(sql, sourceConn);
				}catch(Exception e){
					logger.error(dbType+"_retCode=9999;retMessage=获取源数据库连接失败:"+e.getMessage());
					retMap.put("retCode","9999");
					retMap.put("retMessage","获取源数据库连接失败："+e.getMessage());
					//return ;
				}finally{
					if(null!=sourceConn){
						sourceConn.close();
						sourceConn=null;
					}
				}
			}*/
			
			//-------------------------------------------------------
			try{
				
				logger.info(this.dbType+"数据库["+this.tableOwner+"."+this.tableName+"]扫描线程["+this.threadCount+"]正则匹配START!");
				str = scanUtil.yunNanMobileScanData(partCols,ruleMatchInf,sourceDataList,this.tableOwner,this.tableName,this.scanNumber,this.scanRate,this.scanCount,this.businessType,comMap,this.MainTableName);
				logger.info(this.dbType+"数据库["+this.tableOwner+"."+this.tableName+"]扫描线程["+this.threadCount+"]正则匹配END!");
				//Long endTime = System.currentTimeMillis();
				//logger.info("敏感项["+eleName+"]>"+this.dbType+"数据库["+this.tableOwner+"."+this.tableName+"]扫描线程["+this.threadCount+"]数据匹配完成准备入库,用时:"+((endTime-startTime)/1000)+"秒");
				//				str = scanUtil.scanData(partCols,eleName,sourceDataList,this.tableOwner,this.tableName,this.scanNumber,this.scanRate,this.scanCount,this.businessType);
			}catch(Exception e){
				scanUtil.insertScanErrorInf(this.scanTaskId,"扫描数据异常", e.getMessage(), "DB",this.userId);
				logger.error("敏感项["+eleName+"]>"+dbType+"扫描数据异常：："+e.getMessage());
				continue;
			}
			
			logger.debug("str==:"+str);
			
			if(null!=str && str.length()>=1){
				try{
					logger.info(this.dbType+"数据库["+this.tableOwner+"."+this.tableName+"]扫描线程["+this.threadCount+"]入扫描结果START!");
					scanUtil.insertResult(comMap,this.tableOwner,this.MainTableName,str);
					logger.info(this.dbType+"数据库["+this.tableOwner+"."+this.tableName+"]扫描线程["+this.threadCount+"]入扫描结果END!");
				}catch(Exception e){
					scanUtil.insertScanErrorInf(this.scanTaskId,"扫描结果入库", e.getMessage(), "DB",this.userId);
					logger.error("敏感项["+eleName+"]>"+dbType+"扫描结果入库异常：："+e.getMessage());
					continue;
				}
			}
				
			}
		//根据参数设置SCAN_RESULT_PERCENT_TYPE=Y ,选择百分比最高的敏感项
		if("Y".equalsIgnoreCase(ParamUtil.getParamValue("SCAN_RESULT_PERCENT_TYPE"))){
			scanUtil.setScanResultMaxPercent(this.scanTaskId,this.tableOwner,this.MainTableName);
		}
		Long endTime = System.currentTimeMillis();
		logger.info(this.dbType+"数据库["+this.tableOwner+"."+this.tableName+"]扫描线程["+this.threadCount+"]结束!用时:"+((endTime-startTime)/1000)+"秒");
		} catch (Exception e2) {
			// TODO Auto-generated catch block
			e2.printStackTrace();
		}
	
	}
}
