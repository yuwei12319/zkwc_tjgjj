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
import com.core.utils.StringUtils;
import com.hive.utils.HiveDBUtil;
import com.hive.utils.HiveHelper;
import com.zhhr.entity.ScanTask;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.util.ParamUtil;
import com.zhhr.vo.RuleMatchInf;
/**
 * @author yuwei
 *
 *Dec 31, 2016 10:42:23 AM
 */
public class DBScanThread implements Runnable{

	private static Logger logger = Logger.getLogger(DBScanThread.class);  
	

	String tableName;
	long scanCount;
	String character;
	String fileHeader;
	String fileSuffix;
	String splitTag;
	List eleList;
	String scanTaskId;
	String tableOwner;
	String realPath;
	long scanNumber;
	long scanRate;
	String userId;
	
	String dbType;
	String sourceTargetId;
	String querySql;
	long threadCount;
	ScanTask scanTask;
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
	public DBScanThread(long threadCount,String tableName,long scanCount,
			List eleList,String scanTaskId,String tableOwner,long scanNumber,long scanRate,
			String userId,String dbType,String sourceTargetId,String querySql,long scanWay,ThreadPool pool,
			Integer businessType,SourceTargetDef sourceTargetDef,ScanTask scanTask,String realPath){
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
		this.sourceTargetDef = sourceTargetDef;
		this.scanTask = scanTask;
		this.realPath = realPath;
	}
	
	@Override
	public void run() {
		
		String atr4 = scanTask.getAttribute4();
		
		boolean random =(null!=atr4 && atr4.equals("3"))?true:false;
		if(!random){
			logger.info(this.dbType+"数据库扫描线程["+this.threadCount+"]启动!querySql=:"+this.querySql);
		}
		
		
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
		
		
		String DATA_XML_MASKING =  ParamUtil.getParamValue("DATA_XML_MASKING");


		
		try {
			sourceConn = conBro.makeConnection(this.sourceTargetId,"");
		}catch(Exception e){
			logger.error(dbType+"_retCode=9999;retMessage=获取源数据库连接失败:"+e.getMessage());
			retMap.put("retCode","9999");
			retMap.put("retMessage","获取源数据库连接失败："+e.getMessage());
			//return ;
		}
		
		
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
				sourceDataList = hiveDBUtil.queryListMap(this.tableOwner,this.tableName,querySql,this.scanCount,sourceConn);
			}else if("TERADATA".equalsIgnoreCase(this.dbType)){
				sourceDataList = DBUtils.queryTDListMapByScan(querySql,sourceConn,sourceTargetDef.getFileCharset());
				
			}else{
				
				String dataBase = sourceTargetDef.getDataBase();
				// (data_base.equalsIgnoreCase("ORACLE")||data_base.equals("DB2")
				//  || data_base.equalsIgnoreCase("SYBASE")||data_base.equals("GBASE")  
				 // ||data_base.equals("MYSQL") 
				if(//随机
						random && ("ORACLE".equals(dataBase) ||"SYBASE".equals(dataBase) ||"GBASE".equals(dataBase) ||"MYSQL".equals(dataBase))
						
				){
					
					if("GBASE".equals(dataBase)){
						//int random1 =(int)(Math.random()*10+1);
						int random1 = 1;
						this.querySql = this.querySql.replace("$RANDOM", random1+"");
					}
					
					if("SYBASE".equals(dataBase)){
						int random1 =(int)(Math.random()*4+1);
						querySql = this.querySql.replace("$RANDOM", random1+"");
					}
					
					
					String all_count = ParamUtil.getParamValue("SCAN_ALL_COUNT");
					String all_count1 = (null!=all_count?all_count:"1000000");
					querySql = this.querySql.replace("$ALL_COUNT",all_count1);
					
					//select * from (select * from "all" limit 10 ) aa order by 2 limit 5 
					
					logger.info(this.dbType+"数据库扫描线程["+this.threadCount+"]启动!querySql=:"+querySql);
					
					sourceDataList = DBUtils.queryListMapByScan(querySql,sourceConn,sourceTargetDef.getFileCharset());	
				}else{
					sourceDataList = DBUtils.queryListMapByScan(querySql,sourceConn,sourceTargetDef.getFileCharset());	
				}
				
				
				
				//sourceDataList = ScanUtil.queryListRemoveNumberMap(querySql,sourceConn);
			}
			
			
			//sourceDataList = DBUtils.queryListTrimMap(querySql,sourceConn);
			
		}catch(SQLException e){
			scanUtil.insertScanErrorInf(this.scanTaskId, querySql, StringUtils.getRetMessage(e.getMessage(), 300), "DB",this.userId);
			logger.error(this.dbType+"获取表数据异常:"+e.getMessage()+"SQL:"+querySql);
			//e.printStackTrace();
			//retMap.put("retCode","9995");
			//retMap.put("retMessage","获取owner用户下的所有表名异常");
			//return retMap;
		}finally{
			try {
				sourceConn.close();
			} catch (SQLException e) {
				// TODO Auto-generated catch block
				//e.printStackTrace();
			}
		}
		
		String str = null;
		
		List<String> strs = null;
		RuleMatchInf ruleMatchInf = null;
		
		long startTime = System.currentTimeMillis();
		OK:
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
			
			//查询是否分区
			List<String> partCols= null;
			if("GREENPLUM".equalsIgnoreCase(dbType)){//针对GP分区表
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
			}
			
			if("HIVE".equalsIgnoreCase(dbType)){
				try {
					sourceConn = conBro.makeConnection(this.sourceTargetId,"");
					partCols = HiveHelper.getPartitionFields(sourceConn, this.tableOwner, this.tableName);
				} catch (Exception e) {
					logger.error(dbType+"_retCode=9999;retMessage=获取源数据库连接失败:"+e.getMessage());
					retMap.put("retCode","9999");
					retMap.put("retMessage","获取源数据库连接失败："+e.getMessage());
					e.printStackTrace();
				}finally{
					if(null!=sourceConn){
						sourceConn.close();
						sourceConn=null;
					}
				}
			}
			
			if("DB2".equalsIgnoreCase(dbType)){//针对DB2分区表
				try {
					sourceConn = conBro.makeConnection(this.sourceTargetId,"");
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
					if(null!=sourceConn){
						sourceConn.close();
						sourceConn=null;
					}
				}
			}
			//-------------------------------------------------------
			try{
				
				
				if(null != DATA_XML_MASKING && DATA_XML_MASKING.equals("Y")) {
					str = scanUtil.scanXmlData(partCols,eleName,sourceDataList,this.tableOwner,this.tableName,this.scanNumber,this.scanRate,this.scanCount,this.businessType,comMap,ruleMatchInf);
				}else{
					//str = scanUtil.scanData(partCols,ruleMatchInf,sourceDataList,this.tableOwner,this.tableName,this.scanNumber,this.scanRate,this.scanCount,this.businessType,comMap);
					
					
					strs = scanUtil.scanData1(partCols,ruleMatchInf,sourceDataList,
							this.tableOwner,this.tableName,this.scanNumber,this.scanRate,this.scanCount,this.businessType,comMap
							,this.scanTask);
					
					
					
				}
				
				long endTime = System.currentTimeMillis();
//				logger.info(this.tableOwner+"."+this.tableName+"匹配用时："+(endTime-startTime)+"毫秒！");
				
//				str = scanUtil.scanData(partCols,eleName,sourceDataList,this.tableOwner,this.tableName,this.scanNumber,this.scanRate,this.scanCount,this.businessType);
			}catch(Exception e){
				e.printStackTrace();
				scanUtil.insertScanErrorInf(this.scanTaskId,"扫描数据异常", e.getMessage(), "DB",this.userId);
				logger.error(dbType+"扫描数据异常：："+e.getMessage());
				retMap.put("retCode","9999");
				retMap.put("retMessage","扫描异常："+e.getMessage());
				continue;
			}
			
			
			logger.debug("str==:"+str);
			//System.out.println(	"str==:"+str);
			
			if(null != DATA_XML_MASKING && DATA_XML_MASKING.equals("Y")) {
				if(null!=str && str.length()>=1){
					try{
						scanUtil.insertResult(comMap,this.tableOwner,this.tableName,str);
					}catch(Exception e){
						scanUtil.insertScanErrorInf(this.scanTaskId,"扫描结果入库", e.getMessage(), "DB",this.userId);
						logger.error(dbType+"扫描结果入库异常：："+e.getMessage());
						continue;
					}
//					logger.info(this.tableOwner+"."+this.tableName+"已经匹配上扫描信息，跳出执行下一个！str=："+str);
					continue OK;
				}
			}else{
				if(null!=strs && strs.size()>=1){
					
					for(String strNew:strs){
						try{
							scanUtil.insertResult(comMap,this.tableOwner,this.tableName,strNew);
						}catch(Exception e){
							scanUtil.insertScanErrorInf(this.scanTaskId,"扫描结果入库", e.getMessage(), "DB",this.userId);
							logger.error(dbType+"扫描结果入库异常：："+e.getMessage());
							continue;
						}
					}
					
//					logger.info(this.tableOwner+"."+this.tableName+"已经匹配上扫描信息，跳出执行下一个！str=："+str);
					continue OK;
				}
			}
			
				
			}
		
		
		//-----------------扫描完成---敏感组合处理----Start--------------------------
		scanUtil.setElementGroupByTable( scanTask, tableOwner, tableName);
		//-----------------扫描完成---敏感组合处理----End--------------------------
		
		
		long endTime = System.currentTimeMillis();
		logger.info(this.tableOwner+"."+this.tableName+"匹配用时："+(endTime-startTime)+"毫秒！");
		//___________________________________________________________________________________
		/*UnSensitiveDBScanThread DBScanThread = new UnSensitiveDBScanThread(this.tableOwner,this.tableName,this.sourceTargetId
				,this.userId,this.scanTaskId,this.scanWay);
		DBScanThread.run();*/
		
	/*	String colSql = "select * from \""+this.tableOwner+"\".\""+this.tableName+"\" where 1=2";
		try {
			sourceConn = conBro.makeConnection(this.sourceTargetId,"");
		Map<String,String> ummatchMap = DBUtils.queryColMap(colSql, sourceConn);
		
		scanUtil.insertUnmatchResult(ummatchMap,this.tableOwner,this.tableName,comMap);
		
		}catch(Exception e){
			e.printStackTrace();
		}finally{
			if(null!=sourceConn){
				sourceConn.close();	
			}
			
		}*/
		//_________________________________________________________
		
		//根据参数设置SCAN_RESULT_PERCENT_TYPE=Y ,选择百分比最高的敏感项
		if("Y".equalsIgnoreCase(ParamUtil.getParamValue("SCAN_RESULT_PERCENT_TYPE"))){
			scanUtil.setScanResultMaxPercent(this.scanTaskId,this.tableOwner,this.tableName);
		}
		
		
		scanUtil.updateCompleteCount(this.scanTaskId);
		
		logger.info(this.dbType+"数据库扫描线程["+this.threadCount+"]结束!");
		} catch (Exception e2) {
			// TODO Auto-generated catch block
			e2.printStackTrace();
		}
	
	}
}
