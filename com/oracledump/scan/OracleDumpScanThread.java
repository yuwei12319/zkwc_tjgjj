package com.oracledump.scan;

import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.apache.log4j.Logger;
import com.core.pool.ThreadPool;
import com.core.scan.ScanUtil;
import com.oracledump.bean.OracleDumpBean;
import com.oracledump.bean.OracleFieldType;
import com.oracledump.utils.OracleDataPumpAndDumpUtils;
import com.zhhr.dao.ScanOracleDumpTableMapper;
import com.zhhr.dao.ScanResultsMapper;
import com.zhhr.entity.ScanOracleDumpTable;
import com.zhhr.util.SpringUtil;
import com.zhhr.util.UUIDUtil;
import com.zhhr.vo.RuleMatchInf;

/**
 * @author yuwei
 *
 *Dec 31, 2016 10:42:23 AM
 */
public class OracleDumpScanThread implements Runnable{

	private static Logger logger = Logger.getLogger(OracleDumpScanThread.class);  
	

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
	/**
	 * 
	 * @param tableName  表名
	 * @param scanCount  扫描数量
	 * @param character  字符集
	 * @param fileHeader 头文件
	 * @param fileSuffix 文件后缀
	 */
	public OracleDumpScanThread(long threadCount,String tableName,long scanCount,String character,String splitTag,String fileHeader,
			String fileSuffix,List eleList,String scanTaskId,String tableOwner,long scanNumber,long scanRate,
			String userId,long scanWay,ThreadPool pool,Integer businessType
			){
		this.tableName = tableName;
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
		this.threadCount = threadCount;
		this.scanWay = scanWay;
		this.pool = pool;
		this.businessType=businessType;
	}
	
	@Override
	public void run() {
		
		logger.info("文件扫描线程"+this.tableName+"["+this.threadCount+"]启动!");
		
		
		//List<Map> sourceDataList = null;
		String eleName;
		String rule_id;
		String element_id;
		Map comMap = new HashMap();
		comMap.put("scanTaskId", this.scanTaskId);
		comMap.put("create_by", this.userId);
		comMap.put("SCAN_WAY", this.scanWay);
		
		ScanResultsMapper ScanResultsMapper = (ScanResultsMapper) SpringUtil.getBean("scanResultsMapper");

		ScanOracleDumpTableMapper scanOracleDumpTableMapper = (ScanOracleDumpTableMapper) SpringUtil.getBean("scanOracleDumpTableMapper");
		ScanUtil scanUtil = new ScanUtil();
		
		
		//this.splitTag = FileUtils.getFileSeparator(this.splitTag);//特殊分隔符获取
		RandomAccessFile raf =null;
		try {
			scanOracleDumpTableMapper.deleteByScanTaskId(this.scanTaskId);
			//sourceDataList = FileUtils.getListMapByFile(this.tableName,this.scanCount,this.character,this.splitTag,this.fileHeader,this.fileSuffix);
			 raf = new RandomAccessFile(this.tableName, "r");
			 File file= new File(this.tableName);
			 OracleDataPumpAndDumpUtils oracleDumpUtils=new OracleDataPumpAndDumpUtils(file);
			//Map<String, OracleDumpBean> map = oracleDumpUtils.getCreateTableSqlAndDataStartIndex(raf);
			 Map<String, OracleDumpBean> map = oracleDumpUtils.geTableInfoAndDataStartIndex(file);
			for(Map.Entry<String, OracleDumpBean> entry:map.entrySet()) {
				String dumpTableName=entry.getKey();
				//String charsetName="gbk";
				long dataStartIndex=entry.getValue().getStartDataIndex();
				String dumpTableOwner=entry.getValue().getTableOwner();
				List<String> columNameList=entry.getValue().getColumNames();
				List<OracleFieldType> fieldTypeList=entry.getValue().getFiledTypeList();
				List<Map<String, String>>	sourceDataList=	oracleDumpUtils.readRangeTableDatas(raf,columNameList, fieldTypeList, this.character, tableName, dataStartIndex,this.scanCount);
				ScanOracleDumpTable  dumpTable=new ScanOracleDumpTable();
				dumpTable.setId(UUIDUtil.getUUID());
				dumpTable.setScanTaskId(scanTaskId);
				dumpTable.setFilePath(this.tableName);
				dumpTable.setTabowner(dumpTableOwner);
				dumpTable.setTablename(dumpTableName);
				dumpTable.setStartDataIndex(dataStartIndex);
				dumpTable.setCreatTableSql(entry.getValue().getCreateTableSql());
				scanOracleDumpTableMapper.insertSelective(dumpTable);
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
						str = scanUtil.scanData(null,ruleMatchInf,sourceDataList,this.tableName,dumpTableName,this.scanNumber,this.scanRate,this.scanCount,this.businessType);
						
						} catch (Exception e) {
							logger.error("Dump文件扫描异常:"+e.getMessage());
							e.printStackTrace();
							scanUtil.insertScanErrorInf(scanTaskId,"Dump文件扫描：正则表达式："+eleName+"|文件："+this.tableName, e.getMessage(), "FILE", userId);
							continue;
						}
						
						try {
							if(null!=str && str.length()>=1){
								scanUtil.insertResult(comMap,this.tableName,dumpTableName,str);
							}
							} catch (Exception e) {
								logger.error("Dump文件扫描结果入库异常:"+e.getMessage());
								scanUtil.insertScanErrorInf(scanTaskId,"Dump文件扫描结果入库"+this.tableName, e.getMessage(), "FILE", userId);
								continue;
							}
						
					}		

			}

		} catch (Exception e) {
			e.printStackTrace();
			logger.error("Dump文件获取文件数据异常:"+e.getMessage());
			scanUtil.insertScanErrorInf(scanTaskId,"获取文件数据："+this.tableName, e.getMessage(), "FILE", this.userId);
		}finally {
			if(raf!=null)
				try {
					raf.close();
				} catch (IOException e) {
					e.printStackTrace();
				}
		}
			logger.info("Dump文件扫描线程"+this.tableName+"["+this.threadCount+"]结束!");
	}
}
