package com.hive.filetodb.scan;



import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.apache.log4j.Logger;

import com.core.pool.ThreadPool;
import com.core.scan.ScanUtil;
import com.core.utils.FileUtils;
import com.hive.utils.HiveFileUtils;
import com.zhhr.dao.ScanResultsMapper;

import com.zhhr.util.SpringUtil;
import com.zhhr.vo.RuleMatchInf;



/**
 * @author yuwei
 *
 *Dec 31, 2016 10:42:23 AM
 */
public class HiveFileScanThread implements Runnable{

	private static Logger logger = Logger.getLogger(HiveFileScanThread.class);  
	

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
	long threadCount;
	long scanWay;
	ThreadPool pool=null;
	Integer businessType;
	String tableFilePath;
	String partitionPath;
	boolean isPartitionTableFile;
	/**
	 * 
	 * @param tableName  表名
	 * @param scanCount  扫描数量
	 * @param character  字符集
	 * @param fileHeader 头文件
	 * @param fileSuffix 文件后缀
	 */
	public HiveFileScanThread(long threadCount,String tableName,String tableFilePath,String partitionPath,boolean isPartitionTableFile,long scanCount,String character,String splitTag,String fileHeader,
			String fileSuffix,List eleList,String scanTaskId,String tableOwner,long scanNumber,long scanRate,
			String userId,long scanWay,ThreadPool pool,Integer businessType
			){
		
		this.threadCount = threadCount;
		this.tableName = tableName;
		this.tableFilePath = tableFilePath;
		this.partitionPath=partitionPath;
		this.isPartitionTableFile = isPartitionTableFile;
		this.scanCount = scanCount;
		this.character = character;
		this.splitTag = splitTag;
		this.fileHeader = fileHeader;
		this.fileSuffix = fileSuffix;
		this.eleList = eleList;
		this.scanTaskId = scanTaskId;
		this.tableOwner = tableOwner;
		this.scanNumber = scanNumber;
		this.scanRate = scanRate;
		this.userId = userId;
		this.scanWay = scanWay;
		this.pool = pool;
		this.businessType=businessType;
	}
	
	@Override
	public void run() {
		
		logger.info("文件扫描线程["+this.threadCount+"]启动!");
		
		
		List<Map> sourceDataList = null;
		String eleName;
		String rule_id;
		String element_id;
		Map<String,String> comMap = new HashMap<String,String>();
		comMap.put("scanTaskId", this.scanTaskId);
		comMap.put("create_by", this.userId);
		comMap.put("SCAN_WAY", this.scanWay+"");
		
		ScanResultsMapper ScanResultsMapper = (ScanResultsMapper) SpringUtil.getBean("scanResultsMapper");
		ScanUtil scanUtil = new ScanUtil();
		
		
		this.splitTag = FileUtils.getFileSeparator(this.splitTag);//特殊分隔符获取
		
		try {
			sourceDataList = HiveFileUtils.getListMapByFile(this.tableName,this.tableFilePath,this.partitionPath,this.isPartitionTableFile,this.scanCount,this.character,this.splitTag,this.fileHeader,this.fileSuffix);
			
			logger.debug(this.tableName+"数据量==:"+sourceDataList.size());
			
		} catch (Exception e) {
			logger.error("FILE获取文件数据异常:"+e.getMessage());
			scanUtil.insertScanErrorInf(scanTaskId,"获取文件数据："+this.tableName, e.getMessage(), "FILE", this.userId);
		}
		
		String str = null;
		RuleMatchInf ruleMatchInf =null;
			for(int j=0;j<this.eleList.size();j++){
				if(this.pool.IS_POOL_STOP){
					break;
				}
				
				
				ruleMatchInf = (RuleMatchInf)this.eleList.get(j);
				
				eleName = ruleMatchInf.getEleName();
				
				logger.debug("eleName==:"+eleName);
				
				rule_id = ruleMatchInf.getRuleId();
				element_id = ruleMatchInf.getElementId();
				
				comMap.put("SECURITY_RULE_ID", rule_id);
				comMap.put("ELEMENT_ID", element_id);
				try {
				str = scanUtil.scanData(null,ruleMatchInf,sourceDataList,this.tableOwner,this.tableName,this.scanNumber,this.scanRate,this.scanCount,this.businessType);
				
				} catch (Exception e) {
					logger.error("FILE扫描异常:"+e.getMessage());
					scanUtil.insertScanErrorInf(scanTaskId,"文件扫描：正则表达式："+eleName+"|文件："+this.tableName, e.getMessage(), "FILE", userId);
					continue;
				}
				
				try {
					if(null!=str && str.length()>=1){
						scanUtil.insertResult(comMap,this.tableOwner,this.tableName,str);
					}
					} catch (Exception e) {
						logger.error("FILE扫描结果入库异常:"+e.getMessage());
						scanUtil.insertScanErrorInf(scanTaskId,"FILE扫描结果入库"+this.tableName, e.getMessage(), "FILE", userId);
						continue;
					}
				
			}		

			logger.info("文件扫描线程["+this.threadCount+"]结束!");
	}
}
