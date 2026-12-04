package com.hdfs.scan;

import com.core.pool.ThreadPool;
import com.core.scan.ScanUtil;
import com.core.utils.FileUtils;
import com.core.utils.HDFSUtils;
import com.zhhr.dao.ScanResultsMapper;
import com.zhhr.util.SpringUtil;
import com.zhhr.vo.RuleMatchInf;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.apache.log4j.Logger;

public class HDFSScanThread
  implements Runnable
{
  private static Logger logger = Logger.getLogger(HDFSScanThread.class);
  String tableName=null;
  long scanCount=0L;
  String character=null;
  String fileHeader=null;
  String fileSuffix=null;
  String splitTag=null;
  List eleList=null;
  String scanTaskId=null;
  String tableOwner=null;
  long scanNumber=0L;
  long scanRate=0L;
  String userId=null;
  long threadCount=0L;
  long scanWay=0L;
  ThreadPool pool = null;
  Integer businessType;
  String dbUser = null;
   String ha=null;
  
  public HDFSScanThread(long threadCount, String tableName, long scanCount, String character, String splitTag, String fileHeader, String fileSuffix, List eleList, String scanTaskId, String tableOwner, long scanNumber, long scanRate, String userId, long scanWay, ThreadPool pool, Integer businessType, String dbUser,String ha)
  {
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
    this.businessType = businessType;
    this.dbUser = dbUser;
    this.ha=ha;
  }
  
  public void run()
  {
    logger.info(String.format("[%s]HDFS文件扫描线程[%d]启动", new Object[] { this.tableName, Long.valueOf(this.threadCount) }));
    List sourceDataList = null;
    


    Map comMap = new HashMap();
    comMap.put("scanTaskId", this.scanTaskId);
    comMap.put("create_by", this.userId);
    comMap.put("SCAN_WAY", Long.valueOf(this.scanWay));
    
   // ((ScanResultsMapper)SpringUtil.getBean("scanResultsMapper"));
    ScanUtil scanUtil = new ScanUtil();
    

    this.splitTag = FileUtils.getFileSeparator(this.splitTag);
    


    sourceDataList = HDFSUtils.getListMapByFile(this.dbUser, this.tableName, this.scanCount, this.character, this.splitTag, this.fileHeader, this.fileSuffix,ha);
    
    logger.debug(this.tableName + "数据量==:" + sourceDataList.size());
    






    String str = null;
    RuleMatchInf ruleMatchInf = null;
    for (int j = 0; j < this.eleList.size(); j++)
    {
      if (this.pool.IS_POOL_STOP) {
        break;
      }
      ruleMatchInf = (RuleMatchInf)this.eleList.get(j);
      
      String eleName = ruleMatchInf.getEleName();
      
      logger.info("eleName==:" + eleName);
      
      String rule_id = ruleMatchInf.getRuleId();
      String element_id = ruleMatchInf.getElementId();
      
      comMap.put("SECURITY_RULE_ID", rule_id);
      comMap.put("ELEMENT_ID", element_id);
      try
      {
        str = scanUtil.scanData(null, ruleMatchInf, sourceDataList, this.tableOwner, this.tableName, this.scanNumber, this.scanRate, this.scanCount, this.businessType);
      }
      catch (Exception e)
      {
        logger.error("HDFS扫描异常");
        e.printStackTrace();
        scanUtil.insertScanErrorInf(this.scanTaskId, "HDFS文件扫描：正则表达式：" + eleName + "|文件：" + this.tableName, e.getMessage(), "FILE", this.userId);
        continue;
      }
      try
      {
        if ((str != null) && (str.length() >= 1)) {
          scanUtil.insertResult(comMap, this.tableOwner, this.tableName, str);
        }
      }
      catch (Exception e)
      {
        logger.error("HDFS扫描结果入库异常");
        e.printStackTrace();
        scanUtil.insertScanErrorInf(this.scanTaskId, "HDFS扫描结果入库" + this.tableName, e.getMessage(), "FILE", this.userId);
      }
    }
    logger.info("HDFS扫描线程[" + this.threadCount + "]结束!");
  }
}
