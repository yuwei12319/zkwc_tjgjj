package com.file.scan;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.xml.parsers.ParserConfigurationException;
import javax.xml.parsers.SAXParser;
import javax.xml.parsers.SAXParserFactory;

import org.apache.log4j.Logger;
import org.dom4j.Document;
import org.dom4j.Element;
import org.dom4j.io.SAXReader;
import org.xml.sax.Attributes;
import org.xml.sax.InputSource;
import org.xml.sax.SAXException;
import org.xml.sax.XMLReader;
import org.xml.sax.helpers.DefaultHandler;

import com.core.pool.ThreadPool;
import com.core.scan.ScanUtil;
import com.zhhr.dao.ScanResultsMapper;
import com.zhhr.entity.ScanTaskTables;
import com.zhhr.util.SpringUtil;
import com.zhhr.vo.RuleMatchInf;

/**
 * @author yuwei
 *
 *Dec 31, 2016 10:42:23 AM
 */
public class XmlFileImpScanThread implements Runnable{

	private static Logger logger = Logger.getLogger(XmlFileImpScanThread.class);  
	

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
	
	List<ScanTaskTables> scanTaskTables;
	/**
	 * 
	 * @param tableName  表名
	 * @param scanCount  扫描数量
	 * @param character  字符集
	 * @param fileHeader 头文件
	 * @param fileSuffix 文件后缀
	 */
	public XmlFileImpScanThread(long threadCount,String tableName,long scanCount,String character,String splitTag,String fileHeader,
			String fileSuffix,List eleList,String scanTaskId,String tableOwner,long scanNumber,long scanRate,
			String userId,long scanWay,ThreadPool pool,Integer businessType,List<ScanTaskTables> scanTaskTables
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
		this.scanTaskTables = scanTaskTables;
	}
	
	@Override
	public void run() {
		
		logger.info("xml按导入文件扫描线程["+this.threadCount+"]启动!");
		
		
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
		
		String filePath = this.tableName;//文件路径
		
		RuleMatchInf ruleMatchInf =null;
				if(this.pool.IS_POOL_STOP){
				}
				
				  try
				    {
						//读取文件 转换成Document
					  	SAXParserFactory factory = SAXParserFactory.newInstance();
						SAXParser parser = factory.newSAXParser();
						XMLReader reader = parser.getXMLReader();
						final List<String> tags = new ArrayList<String>();
						reader.setContentHandler(new DefaultHandler() {
							String tagName;
							@Override
							public void startElement(String uri, String localName,
									String qName, Attributes attributes) throws SAXException {
								tagName = qName;
								tags.add(tagName);
							}
						});
						reader.parse(filePath);  //输入文档
						
						if(null != this.scanTaskTables && this.scanTaskTables.size()>=1){
							for(ScanTaskTables scanTaskTables : this.scanTaskTables){
								 comMap.put("SECURITY_RULE_ID", scanTaskTables.getAttribute6());//算法ID
								 comMap.put("ELEMENT_ID", scanTaskTables.getAttribute5());//敏感项ID
									
								 
								// comMap.put("SECURITY_RULE_ID", "1");//算法ID
								// comMap.put("ELEMENT_ID", "1");//敏感项ID
								 
								 
								 if(null!= tags && tags.contains(scanTaskTables.getAttribute2().replace("<", "").replace(">", "").trim())){
									 logger.info(this.tableName+"中的"+scanTaskTables.getAttribute2()+" is exist!");
									// System.out.println(scanTaskTables.getAttribute2()+" is exist!");
									 try {
												scanUtil.xmlFileInsertResult(comMap,this.tableOwner,this.tableName,scanTaskTables.getAttribute2());
											} catch (Exception e) {
												logger.error("FILE扫描结果入库异常:"+e.getMessage());
												scanUtil.insertScanErrorInf(scanTaskId,"FILE扫描结果入库"+this.tableName, e.getMessage(), "FILE", userId);
											}
											
								 }else{
									 logger.info(this.tableName+"中的"+scanTaskTables.getAttribute2()+" is not exist!");
								 }
							}
						}else{
							
						}
						 
				    }catch(Exception e){
				    	
				    }

			logger.info("文件扫描线程["+this.threadCount+"]结束!");
	}
	
	
	
	
	
	public static void main(String[] arg) throws ParserConfigurationException, SAXException, IOException{
		//读取文件 转换成Document
	 
		
		//读取文件 转换成Document
	  	SAXParserFactory factory = SAXParserFactory.newInstance();
		SAXParser parser = factory.newSAXParser();
		XMLReader reader = parser.getXMLReader();
		final List<String> tags = new ArrayList<String>();
		reader.setContentHandler(new DefaultHandler() {
			String tagName;
			@Override
			public void startElement(String uri, String localName,
					String qName, Attributes attributes) throws SAXException {
				tagName = qName;
				
				System.out.println("tagName=:"+tagName+"|uri=:"+uri+"|localName=:"+localName+"|attributes=:");
				
				tags.add(tagName);
			}
		});
		reader.parse("D:/FILE/20170621FILE/xml.txt");  //输入文档
		
	}
	
	
	
	
	
}
