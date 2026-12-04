package com.sftpfile.scan;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.apache.log4j.Logger;
import Edms.StringEncrypter;
import com.core.pool.ThreadPool;
import com.core.scan.ScanUtil;
import com.core.utils.FileUtils;
import com.jcraft.jsch.JSchException;
import com.jcraft.jsch.SftpException;
import com.sftpfile.entity.SftpFile;
import com.sftpfile.utils.SftpFileUtil;
import com.zhhr.dao.ScanResultsMapper;
import com.zhhr.entity.ScanTask;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.SpringUtil;
import com.zhhr.vo.RuleMatchInf;
/**
 * @author yuwei
 *
 *Dec 31, 2016 10:42:23 AM
 */
public class SftpFileScanThread implements Runnable{

	private static Logger logger = Logger.getLogger(SftpFileScanThread.class);  
	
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
	
	ScanTask scanTask;
	
	SourceTargetDef sourceTargetDef;
	/**
	 * 
	 * @param tableName  表名
	 * @param scanCount  扫描数量
	 * @param character  字符集
	 * @param fileHeader 头文件
	 * @param fileSuffix 文件后缀
	 */
	public SftpFileScanThread(long threadCount,String tableName,long scanCount,String character,String splitTag,String fileHeader,
			String fileSuffix,List eleList,String scanTaskId,String tableOwner,long scanNumber,long scanRate,
			String userId,long scanWay,ThreadPool pool,Integer businessType,SourceTargetDef sourceTargetDef,ScanTask scanTask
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
		this.sourceTargetDef = sourceTargetDef;
		this.scanTask = scanTask;
	}
	
	@Override
	public void run() {
		
		logger.info("文件扫描线程["+this.tableName+this.threadCount+"]启动!");
		
		List sourceDataList = null;
		String eleName;
		String rule_id;
		String element_id;
		Map comMap = new HashMap();
		comMap.put("scanTaskId", this.scanTaskId);
		comMap.put("create_by", this.userId);
		comMap.put("SCAN_WAY", this.scanWay);
		
		ScanResultsMapper ScanResultsMapper = (ScanResultsMapper) SpringUtil.getBean("scanResultsMapper");
		ScanUtil scanUtil = new ScanUtil();
		
		this.splitTag = FileUtils.getFileSeparator(this.splitTag);//特殊分隔符获取
		
		SftpFile sftpFile = new SftpFile();
		
		try {
			
			try{
				StringEncrypter stringEncrypter = new StringEncrypter("DESede");
				
				sftpFile.setHost(this.sourceTargetDef.getIpAddress());
				sftpFile.setPasswd(stringEncrypter.decrypt(this.sourceTargetDef.getDatabasePassword()));
			}catch(Exception e){
				logger.error("FILE获取文件数据异常:",e);
				scanUtil.insertScanErrorInf(scanTaskId,"FILE","获取文件数据异常:"+e.getMessage()+this.tableName, "FILE", this.userId);
			}
			
			
			
			sftpFile.setPort(this.sourceTargetDef.getPortNumber());
			sftpFile.setUser(this.sourceTargetDef.getDatabaseUser());
			
			sourceDataList = SftpFileUtil.getSftpFileScanData(sftpFile, this.character, splitTag, fileHeader, fileSuffix, this.tableName, this.scanCount);
			
			if(null == sourceDataList || sourceDataList.size()<=0){
				logger.error(this.tableName+"读取出的数据为空！");
				return;
			}
			
			logger.info(this.tableName+"数据量==:"+sourceDataList.size());
			
		}
		catch (JSchException e) {
			logger.error("FILE获取文件数据异常:",e);
			scanUtil.insertScanErrorInf(scanTaskId,"FILE","获取文件数据异常:"+e.getMessage()+this.tableName, "FILE", this.userId);
		}catch (SftpException e) {
			logger.error("FILE获取文件数据异常:",e);
			scanUtil.insertScanErrorInf(scanTaskId,"FILE","获取文件数据异常:"+e.getMessage()+this.tableName, "FILE", this.userId);
		}catch (IOException e) {
			logger.error("FILE获取文件数据异常:",e);
			scanUtil.insertScanErrorInf(scanTaskId,"FILE","获取文件数据异常:"+e.getMessage()+this.tableName, "FILE", this.userId);
		}finally{

		}
		
		List<String> str = null;
		RuleMatchInf ruleMatchInf =null;
			OK:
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
				 str = scanUtil.scanData1(null,ruleMatchInf,sourceDataList,this.tableOwner,this.tableName,
						this.scanNumber,this.scanRate,this.scanCount,this.businessType,comMap
						,this.scanTask);
				
				} catch (Exception e) {
					logger.error("FILE扫描异常:"+e.getMessage());
					scanUtil.insertScanErrorInf(scanTaskId,"文件扫描：正则表达式："+eleName+"|文件："+this.tableName, e.getMessage(), "FILE", userId);
					continue;
				}
				
					
					if(null!=str && str.size()>=1){
						
						for(String strNew:str){
							try {
								scanUtil.insertResult(comMap,this.tableOwner,this.tableName,strNew);
							} catch (Exception e) {
								logger.error("FILE扫描结果入库异常:"+e.getMessage());
								scanUtil.insertScanErrorInf(scanTaskId,"FILE扫描结果入库"+this.tableName, e.getMessage(), "FILE", userId);
								continue;
							}
						}
						
							continue OK;
					}
					
			}		
		
		//-----------------扫描完成---敏感组合处理----Start--------------------------
		scanUtil.setElementGroupByTable( scanTask, tableOwner, tableName);
		//-----------------扫描完成---敏感组合处理----End--------------------------
			
			//根据参数设置SCAN_RESULT_PERCENT_TYPE=Y ,选择百分比最高的敏感项
			if("Y".equalsIgnoreCase(ParamUtil.getParamValue("SCAN_RESULT_PERCENT_TYPE"))){
				scanUtil.setScanResultMaxPercent(this.scanTaskId,this.tableOwner,this.tableName);
			}

			logger.info("文件扫描线程["+this.tableName+this.threadCount+"]结束!");
	}
}
