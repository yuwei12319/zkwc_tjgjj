package com.core.scan;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.apache.log4j.Logger;
import org.springframework.dao.DataAccessException;

import com.core.utils.DBUtils;
import com.core.utils.Helper;
import com.core.utils.StringUtils;
import com.core.utils.XmlUtils;
import com.core.vo.ScanVo;
import com.huarui.scanrule.JavaScanInterface;
import com.zhhr.dao.ElementSearchDetailsMapper;
import com.zhhr.dao.ElementSearchGroupMapper;
import com.zhhr.dao.ScanResultsDetailMapper;
import com.zhhr.dao.ScanResultsMapper;
import com.zhhr.dao.ScanTaskErrorInfMapper;
import com.zhhr.dao.ScanTaskMapper;
import com.zhhr.entity.ElementSearchDetails;
import com.zhhr.entity.ElementSearchGroup;
import com.zhhr.entity.ScanResults;
import com.zhhr.entity.ScanResultsDetail;
import com.zhhr.entity.ScanTask;
import com.zhhr.entity.ScanTaskErrorInf;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.SpringUtil;
import com.zhhr.util.UUIDUtil;
import com.zhhr.vo.RuleMatchInf;

/**
 * @author yuwei
 *扫描工具类
 *Jan 3, 2017 4:06:04 PM
 */
public class ScanUtil {
	
	private static Logger logger = Logger.getLogger(ScanUtil.class);  
	
	private ScanResultsMapper scanResultDm= null;//(ScanResultsMapper) SpringUtil.getBean("scanResultsMapper");
	private ScanResultsDetailMapper scanResultsDetailMapper= null;//(ScanResultsMapper) SpringUtil.getBean("scanResultsMapper");
	
	private  ScanTaskMapper scanTaskDm=(ScanTaskMapper) SpringUtil.getBean("scanTaskMapper");
	private ScanTaskErrorInfMapper error_dm=null;//(ScanTaskErrorInfMapper) SpringUtil.getBean("scanTaskErrorInfMapper");
	
	ElementSearchDetailsMapper elementSearchDetailsMapper= (ElementSearchDetailsMapper) SpringUtil.getBean("elementSearchDetailsMapper");
	
	private  ElementSearchGroupMapper elementSearchGroupDm = (ElementSearchGroupMapper) SpringUtil.getBean("elementSearchGroupMapper");
	
	/**
	 * 扫描结果录入
	 * @param owner
	 * @param tableName
	 * @param cols
	 */
	public void insertResult(Map map,String owner,String tableName,String cols)throws DataAccessException{
		scanResultDm= (ScanResultsMapper) SpringUtil.getBean("scanResultsMapper");
		ElementSearchDetailsMapper elementSearchDetailsMapper= (ElementSearchDetailsMapper) SpringUtil.getBean("elementSearchDetailsMapper");
		/* 
		 * 
		 * SCAN_TASK_ID         varchar(64) not null comment '扫描任务ID',
		   TABLE_OWNER          varchar(128) comment '表所有者',
		   TABLE_NAME           varchar(128) comment '表名称',
		   COLUMN_NAME          varchar(128) comment '字段名称',
		   ELEMENT_ID           varchar(64) comment '敏感匹配项id',
		   ELEMENT_NAME         varchar(128) comment '敏感匹配项名称',
		   SELECTED_ALGORITHM   varchar(128) comment '选中的算法',
		   SCAN_DATE            datetime comment '扫描日期',
		   STATUS               int not null comment '状态：1初始；2已配置脱敏；3敏感；4误扫；',
		   SOURCE_TYPE          varchar(64) comment '源库类型',
		   SEARCHED_CRITERIA    int comment '导入类型：1：全量；2：增量',
		   EXPORT_STATUS        int comment '导出状态：1成功；',
		   MATCHING
		   */
		
		
		
		String black_equal_col_list = ParamUtil.getParamValue("BLACK_EQUAL_COL_LIST");
		String[] black_equal_col_lists = null;
		if(null != black_equal_col_list && !"".equals(black_equal_col_list.trim())){
			 black_equal_col_lists = black_equal_col_list.split(";");
		}
		
		
		String taskId = (String)map.get("scanTaskId");//getScanTask().getScanTaskId();
		String create_by = (String)map.get("create_by");
		String rule_id = (String)map.get("SECURITY_RULE_ID");
		String element_id = (String)map.get("ELEMENT_ID");
		ElementSearchDetails esd = elementSearchDetailsMapper.selectByPrimaryKey(element_id);
		String element_level = esd.getAttribute1();
		String element_category = esd.getAttribute6();
		
		//System.out.println("cols==:"+cols+"||element_id==:"+element_id+"||element_level==:"+element_level+"||element_category==:"+element_category);
		
	//	logger.debug(">>>SCAN_WAY>>>>:"+map.get("SCAN_WAY"));
		
		String scan_way = String.valueOf(map.get("SCAN_WAY"));
		
		// int scan_way  = 1;//'扫描方式1:全量；2:增量。',
		  int scan_type = 1;//'扫描类型：1:数据库；2:文件',
		
		Date creationDate = new Date();
		
		String matchingType = "";//匹配方式:  1匹配数；2匹配率；3字符匹配
		int matchingType1 = 0;//匹配方式
		try{
			
			//System.out.println("owner=:"+owner+"|tableName=:"+tableName+"|element_id=:"+element_id+"|>>cols==:"+cols);
			
			//>>cols==:SK_TRADEACCO_REG^81.48%&REQUESTNO^77.78%&SK_INVPTY^85.19%&REQUEST_DATE^100.00%&SK_ACCOUNT^96.30%&BK_TRADEACCOUNT^7.41%&SK_DATE^100.00%$MATCHINGNUMBER
			//>>cols==:COL1^80.00%&xml☆☆COL6☆☆Name^40.00%$MATCHINGNUMBER
			//>>cols==:COL3^60.00%$MATCHINGNUMBER
			if(null!=cols && cols.length()>=1){
				matchingType = cols.split("ǎ\\$")[1];
				
				if("MATCHINGNUMBER".equals(matchingType)){
					matchingType1 = 1;  //1匹配数；
				}else if("MATCHINGRATE".equals(matchingType)){
					matchingType1 = 2;  //2匹配率
				}else if("MATCHINGCOLUMN".equals(matchingType)){
					matchingType1 = 3;  //3按列名扫描
				}else {
					
				}
					
				String[] colss = cols.split("ǎ\\$")[0].split("&");
				String colName ="";
				long cols_size = colss.length;
				ok:
				for(int j=0;j<cols_size;j++){
					
				//	System.out.println("colss[j]>>>>>>>:"+colss[j]);
					
					if(colss[j].indexOf("^")>=0){
						colName = colss[j].split("\\^")[0];
					}else{
						colName = colss[j];
					}
					
					if(null != black_equal_col_lists && black_equal_col_lists.length>=1){
						for(String blackName: black_equal_col_lists){
							if(colName.equals(blackName)){
								logger.info(owner+"."+tableName+"======"+colName+"属于黑名单，跳过！");
								continue ok;
							}
						}
					}
					
					ScanResults scanResults = new ScanResults(); 
					scanResults.setScanTaskId(taskId);
					scanResults.setColumnName(colName);
					scanResults.setTableOwner(owner);
					scanResults.setTableName(tableName.trim());
					int i = scanResultDm.selectByScanResults(scanResults);
//					logger.debug(">>>扫描结果入库前查询结果==:"+i);
					if(i<1){
						scanResults.setScanResultsId(UUIDUtil.getUUID());
						scanResults.setStatus(3);
						scanResults.setCreatedBy(create_by);
						scanResults.setSelectedAlgorithm(rule_id);
						scanResults.setElementId(element_id);
						scanResults.setScanDate(creationDate);
						scanResults.setCreationDate(creationDate);
						scanResults.setMatchingType(matchingType1);
						scanResults.setScanWay(scan_way);
						scanResults.setAttribute3(element_level);
						scanResults.setAttribute4(element_category);
						scanResults.setAttribute5("UNAUDITED");
						//scanResults.setAttribute6(realTableName);//真实的表名
						
						if(colss[j].indexOf("^")>=0){
							scanResults.setAttribute1(colss[j].split("\\^")[1]);//匹配率
						}
						
					//	System.out.println("colName==:"+colName+"||element_id==:"+element_id+"||element_level==:"+element_level+"||element_category==:"+element_category);
						
						scanResultDm.insert(scanResults);
					}
				}
				
			}else{
				logger.info(owner+"."+tableName+"未扫描出字段！！");
			}
			
		}catch(Exception e){
			e.printStackTrace();
			logger.error("异常信息==："+e.toString());
		}
		
	}
	/**
	 * 数据库插入非敏感字段
	 * @param map
	 * @param owner
	 * @param tableName
	 * @param comMap
	 * @throws DataAccessException
	 */
	public void insertUnmatchResult(Map<String,String> map,String owner,String tableName,
			Map comMap)throws DataAccessException{
		
		scanResultDm= (ScanResultsMapper) SpringUtil.getBean("scanResultsMapper");
		Date creationDate = new Date();
	    
			   	String taskId = (String)comMap.get("scanTaskId");//getScanTask().getScanTaskId();
				String create_by = (String)comMap.get("create_by");
				
				String SCAN_WAY = comMap.get("SCAN_WAY")+"";
				
				String SECURITY_RULE_ID = (String)comMap.get("SECURITY_RULE_ID");
				String element_id = (String)comMap.get("ELEMENT_ID");
				
		   for (Map.Entry<String,String> entry : map.entrySet()) {  
		     
		    //   logger.info("Key = " + entry.getKey() + ", Value = " + entry.getValue());  
		       
			ScanResults scanResults = new ScanResults(); 
			scanResults.setScanTaskId(taskId);
			scanResults.setColumnName(entry.getKey());
			scanResults.setTableOwner(owner);
			scanResults.setTableName(tableName.trim());
			int i = scanResultDm.selectByScanResults(scanResults);
//			logger.debug(">>>扫描结果入库前查询结果==:"+i);
			if(i<1){
				scanResults.setScanResultsId(UUIDUtil.getUUID());
				scanResults.setStatus(5);
				scanResults.setCreatedBy(create_by);
				scanResults.setSelectedAlgorithm(null);
				scanResults.setElementId("-1");
				scanResults.setScanDate(creationDate);
				scanResults.setCreationDate(creationDate);
				scanResults.setMatchingType(1);
				scanResults.setScanWay(SCAN_WAY+"");
				scanResults.setAttribute3(" ");
				scanResults.setAttribute4(" ");
				scanResults.setAttribute5("UNAUDITED");
			//	scanResults.setAttribute10("UNMATCH");
				//scanResults.setAttribute6(realTableName);//真实的表名
				
					scanResults.setAttribute1("");//匹配率
				
			//	System.out.println("colName==:"+colName+"||element_id==:"+element_id+"||element_level==:"+element_level+"||element_category==:"+element_category);
				try{
					scanResultDm.insert(scanResults);	
				}catch(Exception e){
					e.printStackTrace();
				}
				
		     
		   }  
			
		   }
		
	
		
	
	}
	
	
	/**
	 * 扫描结果录入
	 * @param owner
	 * @param tableName
	 * @param cols
	 */
	public void insertXmlResult(Map map,String owner,String tableName,String cols)throws DataAccessException{
		scanResultDm= (ScanResultsMapper) SpringUtil.getBean("scanResultsMapper");
		ElementSearchDetailsMapper elementSearchDetailsMapper= (ElementSearchDetailsMapper) SpringUtil.getBean("elementSearchDetailsMapper");
		/* 
		 * 
		 * SCAN_TASK_ID         varchar(64) not null comment '扫描任务ID',
		   TABLE_OWNER          varchar(128) comment '表所有者',
		   TABLE_NAME           varchar(128) comment '表名称',
		   COLUMN_NAME          varchar(128) comment '字段名称',
		   ELEMENT_ID           varchar(64) comment '敏感匹配项id',
		   ELEMENT_NAME         varchar(128) comment '敏感匹配项名称',
		   SELECTED_ALGORITHM   varchar(128) comment '选中的算法',
		   SCAN_DATE            datetime comment '扫描日期',
		   STATUS               int not null comment '状态：1初始；2已配置脱敏；3敏感；4误扫；',
		   SOURCE_TYPE          varchar(64) comment '源库类型',
		   SEARCHED_CRITERIA    int comment '导入类型：1：全量；2：增量',
		   EXPORT_STATUS        int comment '导出状态：1成功；',
		   MATCHING
		   */
		String taskId = (String)map.get("scanTaskId");//getScanTask().getScanTaskId();
		String create_by = (String)map.get("create_by");
		String rule_id = (String)map.get("SECURITY_RULE_ID");
		String element_id = (String)map.get("ELEMENT_ID");
		ElementSearchDetails esd = elementSearchDetailsMapper.selectByPrimaryKey(element_id);
		String element_level = esd.getAttribute1();
		String element_category = esd.getAttribute6();
		
		//System.out.println("cols==:"+cols+"||element_id==:"+element_id+"||element_level==:"+element_level+"||element_category==:"+element_category);
		
	//	logger.debug(">>>SCAN_WAY>>>>:"+map.get("SCAN_WAY"));
		
		String scan_way = String.valueOf(map.get("SCAN_WAY"));
		
		// int scan_way  = 1;//'扫描方式1:全量；2:增量。',
		  int scan_type = 1;//'扫描类型：1:数据库；2:文件',
		
		Date creationDate = new Date();
		
		String matchingType = "";//匹配方式:  1匹配数；2匹配率；3字符匹配
		int matchingType1 = 0;//匹配方式
		try{
			
			//System.out.println("owner=:"+owner+"|tableName=:"+tableName+"|element_id=:"+element_id+"|>>cols==:"+cols);
			//owner=:YUW_TEST32|tableName=:KHXX_CWXX|element_id=:1|>>cols==:GXUSERXM^6.00%$MATCHINGNUMBER
			//owner=:YUW_TEST32|tableName=:KHXX_CWXX|element_id=:33|>>cols==:QTSR^2.00%&SNDLR^57.00%&GRYE^6.00%&BNDLR^35.00%&CH^54.00%&FZ^34.00%&GDZC^52.00%&BNDYWSR^58.00%&GLGSYE^19.00%&ZZC^58.00%&YSZK^60.00%&SNDYWSR^63.00%$MATCHINGNUMBER
			//>>cols==:SK_TRADEACCO_REG^81.48%&REQUESTNO^77.78%&SK_INVPTY^85.19%&REQUEST_DATE^100.00%&SK_ACCOUNT^96.30%&BK_TRADEACCOUNT^7.41%&SK_DATE^100.00%$MATCHINGNUMBER
			//>>cols==:COL1^80.00%&xml☆☆COL6☆☆Name^40.00%$MATCHINGNUMBER
			//>>cols==:COL3^60.00%$MATCHINGNUMBER
			if(null!=cols && cols.length()>=1){
				matchingType = cols.split("\\$")[1];
				
				if("MATCHINGNUMBER".equals(matchingType)){
					matchingType1 = 1;  //1匹配数；
				}else if("MATCHINGRATE".equals(matchingType)){
					matchingType1 = 2;  //2匹配率
				}else if("MATCHINGCOLUMN".equals(matchingType)){
					matchingType1 = 3;  //3按列名扫描
				}else {
					
				}
					
				String[] colss = cols.split("\\$")[0].split("&");
				String colName ="";
				long cols_size = colss.length;
				for(int j=0;j<cols_size;j++){
					
				//	System.out.println("colss[j]>>>>>>>:"+colss[j]);
					
					if(colss[j].indexOf("^")>=0){
						colName = colss[j].split("\\^")[0];
					}else{
						colName = colss[j];
					}
				
					ScanResults scanResults = new ScanResults(); 
					scanResults.setScanTaskId(taskId);
					scanResults.setColumnName(colName);
					scanResults.setTableOwner(owner);
					scanResults.setTableName(tableName.trim());
					int i = scanResultDm.selectByScanResults(scanResults);
//					logger.debug(">>>扫描结果入库前查询结果==:"+i);
					if(i<1){
						scanResults.setScanResultsId(UUIDUtil.getUUID());
						scanResults.setStatus(3);
						scanResults.setCreatedBy(create_by);
						scanResults.setSelectedAlgorithm(rule_id);
						scanResults.setElementId(element_id);
						scanResults.setScanDate(creationDate);
						scanResults.setCreationDate(creationDate);
						scanResults.setMatchingType(matchingType1);
						scanResults.setScanWay(scan_way);
						scanResults.setAttribute3(element_level);
						scanResults.setAttribute4(element_category);
						scanResults.setAttribute5("UNAUDITED");
						//scanResults.setAttribute6(realTableName);//真实的表名
						
						if(colss[j].indexOf("^")>=0){
							scanResults.setAttribute1(colss[j].split("\\^")[1]);//匹配率
						}
						
					//	System.out.println("colName==:"+colName+"||element_id==:"+element_id+"||element_level==:"+element_level+"||element_category==:"+element_category);
						
						scanResultDm.insert(scanResults);
					}
				}
				
			}else{
				logger.info("未扫描出字段！！");
			}
			
		}catch(Exception e){
			e.printStackTrace();
			logger.error("异常信息==："+e.toString());
		}
		
	}
	
	
	
	
	/**
	 * 扫描结果录入明细表
	 * @param owner
	 * @param tableName
	 * @param cols
	 */
	public void insertResultDetail(Map map,String owner,String tableName,String cols,Integer matchNum)throws DataAccessException{
		scanResultsDetailMapper= (ScanResultsDetailMapper) SpringUtil.getBean("scanResultsDetailMapper");
		ElementSearchDetailsMapper elementSearchDetailsMapper= (ElementSearchDetailsMapper) SpringUtil.getBean("elementSearchDetailsMapper");

		//logger.info("cols>>>>>>>:"+cols);
		
		/* 
		 * 
		 * SCAN_TASK_ID         varchar(64) not null comment '扫描任务ID',
		   TABLE_OWNER          varchar(128) comment '表所有者',
		   TABLE_NAME           varchar(128) comment '表名称',
		   COLUMN_NAME          varchar(128) comment '字段名称',
		   ELEMENT_ID           varchar(64) comment '敏感匹配项id',
		   ELEMENT_NAME         varchar(128) comment '敏感匹配项名称',
		   SELECTED_ALGORITHM   varchar(128) comment '选中的算法',
		   SCAN_DATE            datetime comment '扫描日期',
		   STATUS               int not null comment '状态：1初始；2已配置脱敏；3敏感；4误扫；',
		   SOURCE_TYPE          varchar(64) comment '源库类型',
		   SEARCHED_CRITERIA    int comment '导入类型：1：全量；2：增量',
		   EXPORT_STATUS        int comment '导出状态：1成功；',
		   MATCHING
		   */
		
		String black_equal_col_list = ParamUtil.getParamValue("BLACK_EQUAL_COL_LIST");
		String[] black_equal_col_lists = null;
		if(null != black_equal_col_list && !"".equals(black_equal_col_list.trim())){
			 black_equal_col_lists = black_equal_col_list.split(";");
		}
		String taskId = (String)map.get("scanTaskId");//getScanTask().getScanTaskId();
		String create_by = (String)map.get("create_by");
		String rule_id = (String)map.get("SECURITY_RULE_ID");
		String element_id = (String)map.get("ELEMENT_ID");
		ElementSearchDetails esd = elementSearchDetailsMapper.selectByPrimaryKey(element_id);
		String element_level = esd.getAttribute1();
		String element_category = esd.getAttribute6();
	//	logger.debug(">>>SCAN_WAY>>>>:"+map.get("SCAN_WAY"));
		
		String scan_way = String.valueOf(map.get("SCAN_WAY"));
		
		// int scan_way  = 1;//'扫描方式1:全量；2:增量。',
		  int scan_type = 1;//'扫描类型：1:数据库；2:文件',
		
		Date creationDate = new Date();
		
		String matchingType = "";//匹配方式:  1匹配数；2匹配率；3字符匹配
		int matchingType1 = 0;//匹配方式
		try{
			if(null!=cols && cols.length()>=1){
				matchingType = cols.split("\\$")[1];
				
				if("MATCHINGNUMBER".equals(matchingType)){
					matchingType1 = 1;
				}else if("MATCHINGRATE".equals(matchingType)){
					matchingType1 = 2;
				}else if("MATCHINGCOLUMN".equals(matchingType)){
					matchingType1 = 3;
				}else {
					
				}
					
				String[] colss = cols.split("\\$")[0].split("&");
				String colName ="";
				long cols_size = colss.length;
				ok:
				for(int j=0;j<cols_size;j++){
					
//					logger.info("colss[j]>>>>>>>:"+colss[j]);
					
					if(colss[j].indexOf("^")>=0){
						colName = colss[j].split("\\^")[0];
					}else{
						colName = colss[j];
					}
					
					if(null != black_equal_col_lists && black_equal_col_lists.length>=1){
						for(String blackName: black_equal_col_lists){
							if(colName.equals(blackName)){
								logger.info(owner+"."+tableName+"======"+colName+"属于黑名单，跳过！");
								continue ok;
							}
						}
					}
				
					ScanResultsDetail scanResults = new ScanResultsDetail(); 
					scanResults.setScanTaskId(taskId);
					scanResults.setColumnName(colName);
					scanResults.setTableOwner(owner);
					scanResults.setTableName(tableName);
					//int i = scanResultsDetailMapper.selectByScanResults(scanResults);
//					logger.debug(">>>扫描结果入库前查询结果==:"+i);
					//if(i<1){}

					scanResults.setScanResultsId(UUIDUtil.getUUID());
					scanResults.setStatus(3);
					scanResults.setCreatedBy(create_by);
					scanResults.setSelectedAlgorithm(rule_id);
					scanResults.setElementId(element_id);
					scanResults.setScanDate(creationDate);
					scanResults.setCreationDate(creationDate);
					scanResults.setMatchingType(matchingType1);
					scanResults.setScanWay(Integer.parseInt(scan_way));
					scanResults.setAttribute3(element_level);
					scanResults.setAttribute4(element_category);
					scanResults.setAttribute5("UNAUDITED");		
					if(colss[j].indexOf("^")>=0){
						scanResults.setAttribute1(colss[j].split("\\^")[1]);//匹配率
					}
					scanResults.setAttribute2(matchNum + "");
					
					
					scanResultsDetailMapper.insert(scanResults);
				
				}
				
			}else{
				logger.info("未扫描出字段！！");
			}
			
		}catch(Exception e){
			e.printStackTrace();
			logger.error("异常信息==："+e.toString());
		}
		
	}
	
	/**
	 * 获取匹配上的列名串
	 * @param elementName 正则表达式
	 * @param dataList    数据
	 * @param owner       表用户
	 * @param tableName   表名
	 * @param SCAN_NUMBER  匹配数
	 * @param SCAN_RATE    匹配率
	 * @param businessType 
	 * @param clos  列信息ID&NAME1&NAME2&NAME3&NAME4
	 * @return
	 */
	public  String scanData(List<String> partCols,RuleMatchInf ruleMatchInf,List dataList,String owner,String tableName,long SCAN_NUMBER,long SCAN_RATE,long scanCount, Integer businessType)throws Exception{
		//long dataSize  =0L;
		String mappingType= null;//匹配类型
		
		String realPath = ruleMatchInf.getRealPath();
		
		if("1".equals(ruleMatchInf.getSearchType())&&(null == ruleMatchInf.getEleName()|| ruleMatchInf.getEleName().trim().equals(""))){
			return "";
		}
		
		if(null == dataList || dataList.size()<=0){
			
			return null;
		}
		
		long dataList_size = dataList.size();//数据量
		Map<String,String> dataMap = new LinkedHashMap();
		boolean pipeiTag = false;
		
		List<String> newList = new ArrayList();//匹配上的字段们
		
		long lt=0L;
		
		
		for(int i=0;i<dataList_size;i++){//遍历所有数据
			//-------------------------------------------------------------
			dataMap = (Map)dataList.get(i);
			
			//logger.debug(">>>dataMap===:"+dataMap);
			++lt;
			
			for (Map.Entry<String, String> entry : dataMap.entrySet()) {  
				
				if(null!=partCols && partCols.size()!=0){//不为空说明是gp的分区表
					if(partCols.contains(entry.getKey())){
						continue;
					}
				}
				String scanValue = entry.getValue();
				
				if(null == scanValue || scanValue.trim().equals("")){
					//logger.error("owner===:"+owner+"||tableName==:"+tableName+"第"+lt+"条书数据||列名==:"+entry.getKey()+"||数据为空跳过！！！");
						continue;
				}else{
					if(scanValue.replace("\"","").replace("'","").equals("")){
						continue;
					}
					
				}
				//扫描使用类型。1.正则。2.模型类
			    if("1".equals(ruleMatchInf.getSearchType())) {
			    	  pipeiTag = matching(scanValue.replace("\"", "").replace("'",""),ruleMatchInf.getEleName());//一一匹配
			    }else {
			    	  pipeiTag = matching(scanValue.replace("\"", "").replace("'",""),ruleMatchInf,realPath);//一一匹配
			    }
			  
			    //pipeiTag = matching(scanValue,elementName);//一一匹配
			    
			    if(pipeiTag){
			   
			    	//logger.info("entry.getKey()=:"+entry.getKey()+"|entry.getValue()==:"+entry.getValue()+"|||elementName==:"+ruleMatchInf.getEleName());
			    	 newList.add(entry.getKey());//匹配上的放到list里面
			    
			    }
			  
			}  
		//---------------------------------------------------------------------
			
		}
	
		Map<String,Integer> map = new HashMap<String,Integer>();
		for (String temp : newList) {//统计list里面相同的字段
			Integer count = map.get(temp);
			map.put(temp, (count == null) ? 1 : count + 1);//列名及匹配数
		}
		
		StringBuffer realCols = new StringBuffer(); 
		
		DecimalFormat    df   = new DecimalFormat("######0.00");   
		
		for (Map.Entry<String, Integer> entry : map.entrySet()) {  
			if(1==businessType ){//部分数据匹配
				if(entry.getValue()>=SCAN_NUMBER){//实际匹配数>=应匹配数
					mappingType = "MATCHINGNUMBER";
					
//					logger.info("entry.getValue()>>>>::"+entry.getValue()+"entry.getValue()>>>:::"+entry.getValue()+"||dataList_size>>>>:"+dataList_size+"||>>=:"+entry.getValue()/dataList_size+"%");
					
					
				//	dataList
					
					
					//df.format(Double.parseDouble(entry.getValue().toString())/Double.parseDouble(String.valueOf(dataList_size))*100); 
					
					 realCols.append(entry.getKey()).append("^").append(df.format(Double.parseDouble(entry.getValue().toString())/Double.parseDouble(String.valueOf(dataList_size))*100) +"%").append("&");
				 }
			}else if(6==businessType){//部分数据匹配率
				logger.debug("匹配上的数:"+entry.getValue()+"||总扫描数:"+dataList_size);
				long REAL_SCAN_RATE = (entry.getValue()*100/dataList_size);
				logger.debug("真实匹配率:"+REAL_SCAN_RATE+"||应匹配率:"+SCAN_RATE);
				if( REAL_SCAN_RATE>=SCAN_RATE){//实际匹配率>=应匹配率
					mappingType = "MATCHINGRATE";
					 realCols.append(entry.getKey()).append("^").append(REAL_SCAN_RATE+"%").append("&");
				}
			}
		}
		
		if(realCols.length()>=1){
			
			return realCols.substring(0, realCols.length()-1)+"ǎ$"+mappingType;
		}
			
		return null;
	}

	public  String scanData(List<String> partCols,RuleMatchInf ruleMatchInf,List dataList,String owner,String tableName,long SCAN_NUMBER,long SCAN_RATE,long scanCount, Integer businessType,Map comMap)throws Exception{
		//long dataSize  =0L;
		
		if("1".equals(ruleMatchInf.getSearchType())&&(null == ruleMatchInf.getEleName() || ruleMatchInf.getEleName().trim().equals(""))){
			return "";
		}
		
		if(null == dataList || dataList.size()<=0){
			
			return null;
		}
		
		long dataList_size = dataList.size();//数据量
		
		List<String> newList = getMatchColNameList(partCols, ruleMatchInf, dataList);//匹配上的字段们
		
		//ScanVo newList = getMatchColNameList1(partCols, ruleMatchInf, dataList);//匹配上的字段们
	
		Map<String,Integer> map = new HashMap<String,Integer>();
		for (String temp : newList) {//统计list里面相同的字段
			
			//System.out.println(">>temp==:"+temp);
			Integer count = map.get(temp);
			map.put(temp, (count == null) ? 1 : count + 1);//列名及匹配数
		}
		
		//插入扫描结果明细表   20171016 add by zlq
		
		//根据参数设置SCAN_RESULT_PERCENT_TYPE=Y ,选择百分比最高的敏感项
		if("Y".equalsIgnoreCase(ParamUtil.getParamValue("SCAN_RESULT_PERCENT_TYPE"))){
			//插入扫描结果明细表   20171016 add by zlq
		//	insertScanResultDetail(owner,MainTableName,map,businessType,dataList_size,comMap);
			
			insertScanResultDetail(owner,tableName,map,businessType,dataList_size,comMap);
		}
		
		
		//return getMatchRealCols(SCAN_NUMBER, SCAN_RATE, businessType,dataList_size, map);
		return getMatchRealCols(SCAN_NUMBER, SCAN_RATE, businessType,dataList_size, map);
		
			
//		return null;
	}

	
	public  List<String> scanData1(List<String> partCols,RuleMatchInf ruleMatchInf,List dataList,String owner,
			String tableName,long SCAN_NUMBER,long SCAN_RATE,long scanCount, Integer businessType,Map comMap
			,ScanTask scanTask)throws Exception{
		//long dataSize  =0L;
		
		if("1".equals(ruleMatchInf.getSearchType())&&(null == ruleMatchInf.getEleName() || ruleMatchInf.getEleName().trim().equals(""))){
			return null;
		}
		
		if(null == dataList || dataList.size()<=0){
			
			return null;
		}
		
		long dataList_size = dataList.size();//数据量
		
		//List<String> newList = getMatchColNameList(partCols, ruleMatchInf, dataList);//匹配上的字段们
		//logger.info(">>"+dataList);
		
		ScanVo newList = getMatchColNameList1(partCols, ruleMatchInf, dataList,scanTask);//匹配上的字段们
		
//		logger.info(">>"+newList.getList());
	
		final Map<String,Integer> map = new HashMap<String,Integer>();
		
	
		//1匹配数；2匹配率；3字符匹配
		for (String temp : newList.getList()) {//统计list里面相同的字段
			
			//System.out.println(">>temp==:"+temp);
			Integer count = map.get(temp);
		//	logger.info(temp+"-----"+count);
			map.put(temp, (count == null) ? 1 : count + 1);//列名及匹配数
		}
	//	logger.info("-:"+map.toString());
		List<String> list = new ArrayList<String>();
		scanResultsDetailMapper= (ScanResultsDetailMapper) SpringUtil.getBean("scanResultsDetailMapper");
		String scanTaskId = (String)comMap.get("scanTaskId");
		String element_id = (String)comMap.get("ELEMENT_ID");
		scanResultsDetailMapper.delScanResults(scanTaskId, owner, tableName,element_id);
		for(Map.Entry<String,Integer> a:map.entrySet()){

			  Map mapNew = new HashMap();
			  mapNew.put(a.getKey(), a.getValue());
			//  logger.info("键是"+a.getKey());
			//  logger.info("值是"+a.getValue());
			  
			//插入扫描结果明细表   20171016 add by zlq
				
				//根据参数设置SCAN_RESULT_PERCENT_TYPE=Y ,选择百分比最高的敏感项
				if("Y".equalsIgnoreCase(ParamUtil.getParamValue("SCAN_RESULT_PERCENT_TYPE"))){
					//插入扫描结果明细表   20171016 add by zlq
				//	insertScanResultDetail(owner,MainTableName,map,businessType,dataList_size,comMap);
					
					insertScanResultDetail(owner,tableName,mapNew,businessType,dataList_size,comMap);
				}

				list.add(getMatchRealCols(SCAN_NUMBER, SCAN_RATE, businessType,newList.getScan_count(), mapNew));
			}
		   
		
		
		
		
		//return getMatchRealCols(SCAN_NUMBER, SCAN_RATE, businessType,dataList_size, map);
		return list;
		
			
//		return null;
	}
	
	public  String scanXmlData(List<String> partCols,String elementName,List dataList,String owner,String tableName,long SCAN_NUMBER,long SCAN_RATE,long scanCount, Integer businessType,Map comMap,RuleMatchInf ruleMatchInf )throws Exception{
		//long dataSize  =0L;
		
		if(null == elementName || elementName.trim().equals("")){
			return "";
		}
		
		if(null == dataList || dataList.size()<=0){
			
			return null;
		}
		
		long dataList_size = dataList.size();//数据量
		
		 List<String>	newList = getXmlMatchColNameList(comMap,owner,tableName,partCols, elementName, dataList,ruleMatchInf);//匹配上的字段们
			
		Map<String,Integer> map = new HashMap<String,Integer>();
		for (String temp : newList) {//统计list里面相同的字段
			Integer count = map.get(temp);
			map.put(temp, (count == null) ? 1 : count + 1);//列名及匹配数
		}
		
		//插入扫描结果明细表   20171016 add by zlq
		
		if("Y".equalsIgnoreCase(ParamUtil.getParamValue("SCAN_RESULT_PERCENT_TYPE"))){
			insertScanResultDetail(owner,tableName,map,businessType,dataList_size,comMap);
		}	
		
		return getMatchRealCols(SCAN_NUMBER, SCAN_RATE, businessType,
				 dataList_size, map);
		
			
//		return null;
	}
	
	
	public  String yunNanMobileScanData(List<String> partCols,RuleMatchInf ruleMatchInf,List dataList,String owner,String tableName,long SCAN_NUMBER,long SCAN_RATE,long scanCount, Integer businessType,Map comMap,String MainTableName)throws Exception{
		//long dataSize  =0L;
		
		if(null ==  ruleMatchInf.getEleName() || ruleMatchInf.getEleName().trim().equals("")){
			return "";
		}
		
		if(null == dataList || dataList.size()<=0){
			
			return null;
		}
		
		long dataList_size = dataList.size();//数据量
		
		List<String> newList = getMatchColNameList(partCols,  ruleMatchInf, dataList);//匹配上的字段们
	
		Map<String,Integer> map = new HashMap<String,Integer>();
		for (String temp : newList) {//统计list里面相同的字段
			Integer count = map.get(temp);
			map.put(temp, (count == null) ? 1 : count + 1);//列名及匹配数
		}
		
		
		//根据参数设置SCAN_RESULT_PERCENT_TYPE=Y ,选择百分比最高的敏感项
		if("Y".equalsIgnoreCase(ParamUtil.getParamValue("SCAN_RESULT_PERCENT_TYPE"))){
			//插入扫描结果明细表   20171016 add by zlq
			insertScanResultDetail(owner,MainTableName,map,businessType,dataList_size,comMap);
		}
		
		
		return getMatchRealCols(SCAN_NUMBER, SCAN_RATE, businessType,
				 dataList_size, map);
		
			
//		return null;
	}
	
	
	//插入扫描结果明细表   20171016 add by zlq
	private void insertScanResultDetail(String owner,String tableName,Map<String, Integer> map,Integer businessType,long dataList_size,Map comMap) {
		String mappingType= null;//匹配类型
		if(1==businessType){
			mappingType = "MATCHINGNUMBER";
		}else if(6==businessType){
			mappingType = "MATCHINGRATE";
		}
		
		//删除原有记录
//		scanResultsDetailMapper= (ScanResultsDetailMapper) SpringUtil.getBean("scanResultsDetailMapper");
//		String scanTaskId = (String)comMap.get("scanTaskId");
//		String element_id = (String)comMap.get("ELEMENT_ID");
//		scanResultsDetailMapper.delScanResults(scanTaskId, owner, tableName,element_id);
		
		for (Map.Entry<String, Integer> entry : map.entrySet()) {
			String REAL_SCAN_RATE = getPercent(dataList_size,Long.parseLong(String.valueOf(entry.getValue()))) ; //(entry.getValue()*100/dataList_size);
			StringBuffer sb = new StringBuffer();
			sb.append(entry.getKey()).append("^").append(REAL_SCAN_RATE+"ǎ$").append(mappingType); //+"$"+mappingType;
			this.insertResultDetail(comMap,owner,tableName,sb.toString(),map.get(entry.getKey()));
			
		}
		
		
	}
	
	private String getPercent(long total,long num){
		DecimalFormat    df   = new DecimalFormat("######0.00"); 
		return df.format(Double.parseDouble(String.valueOf(num))/Double.parseDouble(String.valueOf(total))*100) +"%" ;
	}

	private String getMatchRealCols(long SCAN_NUMBER, long SCAN_RATE,
			Integer businessType, long dataList_size,
			Map<String, Integer> map) {
		
		String mappingType= null;//匹配类型
		StringBuffer realCols = new StringBuffer(); 
		DecimalFormat    df   = new DecimalFormat("######0.00");   
		OK:
		for (Map.Entry<String, Integer> entry : map.entrySet()) {  
			
			if(1==businessType ){//部分数据匹配
				if(entry.getValue()>=SCAN_NUMBER){//实际匹配数>=应匹配数
					mappingType = "MATCHINGNUMBER";
					
					 realCols.append(entry.getKey()).append("^").append(df.format(Double.parseDouble(entry.getValue().toString())/Double.parseDouble(String.valueOf(dataList_size))*100) +"%").append("&");
				 }
			}else if(6==businessType){//部分数据匹配率
			//	logger.info("匹配上的数:"+entry.getValue()+"||总扫描数:"+dataList_size);
				//long REAL_SCAN_RATE = (entry.getValue()*100/dataList_size);
				//long REAL_SCAN_RATE = (entry.getValue()*100/scan_count1);
				long REAL_SCAN_RATE = (entry.getValue()*100/dataList_size);
//				logger.info(entry.getKey()+"真实匹配率:"+REAL_SCAN_RATE+"||应匹配率:"+SCAN_RATE);
				if( REAL_SCAN_RATE>=SCAN_RATE){//实际匹配率>=应匹配率
					mappingType = "MATCHINGRATE";
					String percent = getPercent(dataList_size,Long.parseLong(String.valueOf(entry.getValue())));
					realCols.append(entry.getKey()).append("^").append(percent).append("&");
					
//					logger.info(entry.getKey()+"已经匹配上直接跳出！");
					break OK;
				}
			}
		}
		if(realCols.length()>=1){
			
			return realCols.substring(0, realCols.length()-1)+"ǎ$"+mappingType;
		}
		
		return null;
	}

	
	private String getMatchRealCols1(long SCAN_NUMBER, long SCAN_RATE,
			Integer businessType, long dataList_size,
			Map<String, Integer> map) {
		String mappingType= null;//匹配类型
		StringBuffer realCols = new StringBuffer(); 
		DecimalFormat    df   = new DecimalFormat("######0.00");   
		int scan_count=0;//虚拟的扫描数
		int scan_count1=0;//真实的扫描数
		OK:
		for (Map.Entry<String, Integer> entry : map.entrySet()) {  
			
			scan_count++;
			
			if(scan_count>=1000){
				if(scan_count%5==0){
					continue;
				}
			}
			scan_count1++;
			if(1==businessType ){//部分数据匹配
				if(entry.getValue()>=SCAN_NUMBER){//实际匹配数>=应匹配数
					mappingType = "MATCHINGNUMBER";
					
				//	logger.info("entry.getValue()>>>>::"+entry.getValue()+"entry.getValue()>>>:::"+entry.getValue()+"||dataList_size>>>>:"+dataList_size+"||>>=:"+entry.getValue()/dataList_size+"%");
					
					
				//	dataList
					
					
					//df.format(Double.parseDouble(entry.getValue().toString())/Double.parseDouble(String.valueOf(dataList_size))*100); 
					
					 realCols.append(entry.getKey()).append("^").append(df.format(Double.parseDouble(entry.getValue().toString())/Double.parseDouble(String.valueOf(dataList_size))*100) +"%").append("&");
				 }
			}else if(6==businessType){//部分数据匹配率
				logger.info("匹配上的数:"+entry.getValue()+"||总扫描数:"+dataList_size);
				//long REAL_SCAN_RATE = (entry.getValue()*100/dataList_size);
				//long REAL_SCAN_RATE = (entry.getValue()*100/scan_count1);
				long REAL_SCAN_RATE = (entry.getValue()*100/dataList_size);
				logger.debug("真实匹配率:"+REAL_SCAN_RATE+"||应匹配率:"+SCAN_RATE);
				if( REAL_SCAN_RATE>=SCAN_RATE){//实际匹配率>=应匹配率
					mappingType = "MATCHINGRATE";
					String percent = getPercent(dataList_size,Long.parseLong(String.valueOf(entry.getValue())));
					realCols.append(entry.getKey()).append("^").append(percent).append("&");
					
					logger.info("已经匹配上直接跳出！");
					break OK;
				}
			}
		}
		if(realCols.length()>=1){
			
			return realCols.substring(0, realCols.length()-1)+"ǎ$"+mappingType;
		}
		
		return null;
	}

	private List<String> getMatchColNameList(List<String> partCols, RuleMatchInf ruleMatchInf,
			List dataList) throws Exception{
		
		
		String realPath = ruleMatchInf.getRealPath();
		List<String> newList = new ArrayList();
		Map<String, String> dataMap;
		long lt=0L;
		boolean pipeiTag = false;
		long dataList_size = dataList.size();//数据量
		String DATA_XML_MASKING =  ParamUtil.getParamValue("DATA_XML_MASKING");
		
//		ATTRIBUTE7      '精准黑名单 equal方式',
		String balck_eq_list = ruleMatchInf.getAttribute7();
		String[] balck_eq_lists = null;
		if(null!=balck_eq_list && !"".equals(balck_eq_list)){
			balck_eq_lists = balck_eq_list.split(";");
		}
		
		//	ATTRIBUTE8   '模糊黑名单indexOf方式',
		String balck_like_list = ruleMatchInf.getAttribute8();
		
		String[] balck_like_lists =null;
		if(null!=balck_like_list && !"".equals(balck_like_list)){
			balck_like_lists = balck_like_list.split(";");
		}
	
		//	ATTRIBUTE9   '白名单  姓名 的姓  关键字',
		String white_list = ruleMatchInf.getAttribute9();
		
		
		for(int i=0;i<dataList_size;i++){//遍历所有数据
			//-------------------------------------------------------------
			dataMap = (Map)dataList.get(i);
			
			
			//logger.debug(">>>dataMap===:"+dataMap);
			++lt;
			OK:
			for (Map.Entry<String, String> entry : dataMap.entrySet()) {  
				
				if(null!=partCols && partCols.size()!=0){//不为空说明是gp的分区表
					if(partCols.contains(entry.getKey())){
						continue;
					}
				}
				String scanValue = entry.getValue();
				
				if(null == scanValue || scanValue.trim().equals("")){
					//logger.error("owner===:"+owner+"||tableName==:"+tableName+"第"+lt+"条书数据||列名==:"+entry.getKey()+"||数据为空跳过！！！");
						continue;
				}else{
					if(scanValue.replace("\"","").replace("'","").equals("")){
						continue;
					}
					
				}
					
				
				if(null!= balck_eq_lists){//精准黑名单
					for(String balck_eq:balck_eq_lists){
						if(scanValue.trim().equals(balck_eq)){
							continue OK;
						}
					}
				}
				
				if(null!= balck_like_lists){//模糊黑名单
					for(String balck_like:balck_like_lists){
						if(scanValue.trim().equals(balck_like)){
							continue OK;
						}
					}
				}
				
					if(null != DATA_XML_MASKING && DATA_XML_MASKING.equals("Y") && scanValue.indexOf("<?xml ")>=0){
						// newList.add(entry.getKey());
						//   System.out.println("scanValue= "+scanValue);  
						 try{
							 Map<String,String> map= XmlUtils.getMapByXml(scanValue);
							 
							   for (Map.Entry<String,String> entry1 : map.entrySet()) {  
							     
							  //     System.out.println("Key = " + entry1.getKey() + ", Value = " + entry1.getValue());  
							     
							      // pipeiTag = matching(entry1.getValue().replace("\"", "").replace("'",""),elementName);//一一匹配
								    //pipeiTag = matching(scanValue,elementName);//一一匹配
								 //扫描使用类型。1.正则。2.模型类
								    if("1".equals(ruleMatchInf.getSearchType())) {
								    	  pipeiTag = matching(scanValue.replace("\"", "").replace("'",""),ruleMatchInf.getEleName());//一一匹配
								    }else {
								    	  pipeiTag = matching(scanValue.replace("\"", "").replace("'",""),ruleMatchInf,realPath);//一一匹配
								    } 
								    if(pipeiTag){
								   
								    	//logger.debug("entry.getValue()==:"+entry.getValue()+"|||elementName==:"+elementName);
								    	 newList.add("xml☆☆"+entry.getKey()+"☆☆"+entry1.getKey());//匹配上的放到list里面
								    
								    }
							       
							   }  
							 
						 }catch(Exception e){
							 e.printStackTrace();
							 logger.error(e.getMessage());
						 }
						 
			//		}
				}else{
					//pipeiTag = matching(scanValue.replace("\"", "").replace("'",""),elementName);//一一匹配
				    //pipeiTag = matching(scanValue,elementName);//一一匹配
					//扫描使用类型。1.正则。2.模型类
				    if("1".equals(ruleMatchInf.getSearchType())) {
				    	  pipeiTag = matching(scanValue.replace("\"", "").replace("'",""),ruleMatchInf.getEleName());//一一匹配
				    }else {
				    	  pipeiTag = matching(scanValue.replace("\"", "").replace("'",""),ruleMatchInf,realPath);//一一匹配
				    }
				    if(pipeiTag){
				   
				    	//logger.debug("entry.getValue()==:"+entry.getValue()+"|||elementName==:"+elementName);
				    	
				    	//System.out.println("entry.getValue()==:"+entry.getValue()+"|||elementName==:"+elementName);
				    	 newList.add(entry.getKey());//匹配上的放到list里面
				    
				    }
				}
			  
			}  
		//---------------------------------------------------------------------
			
		}
		return newList;
	}
	
	
	private ScanVo getMatchColNameList1(List<String> partCols, RuleMatchInf ruleMatchInf,
			List dataList,ScanTask scanTask) throws Exception{
		
		//扫描业务类型:1通过数据扫描;2通过列名全匹配扫描;3通过列名模糊匹配扫描;4全表扫描;5全表匹配;6部分数据匹配率
		int businessType = scanTask.getBusinessType();
		
		String realPath = scanTask.getRealPath();
		
		ScanVo ScanVo = new ScanVo();
		List<String> newList = new ArrayList();//匹配上的字段内容
		
		Map<String,String> unmatchMap = new HashMap<String,String>();//匹配上的字段内容
		
		Map<String, String> dataMap;
		long lt=0L;
		boolean pipeiTag = false;
		long dataList_size = dataList.size();//数据量
		String DATA_XML_MASKING =  ParamUtil.getParamValue("DATA_XML_MASKING");
		
		int scan_count=0;//虚拟的匹配数
		int scan_count1=0;//真实的匹配数
		
		//	ATTRIBUTE7      '精准黑名单 equal方式',
		String balck_eq_list = ruleMatchInf.getAttribute7();
		String[] balck_eq_lists = null;
		if(null!=balck_eq_list && !"".equals(balck_eq_list)){
			balck_eq_lists = balck_eq_list.split(";");
		}
		
		//	ATTRIBUTE8   '模糊黑名单indexOf方式',
		String balck_like_list = ruleMatchInf.getAttribute8();
		
		String[] balck_like_lists =null;
		if(null!=balck_like_list && !"".equals(balck_like_list)){
			balck_like_lists = balck_like_list.split(";");
		}
	
		//	ATTRIBUTE9   '白名单  姓名 的姓  关键字',
		String white_list = ruleMatchInf.getAttribute9();
		
		//logger.info(">>dataList=:"+dataList);
		for(int i=0;i<dataList_size;i++){//遍历所有数据
			//-------------------------------------------------------------
			dataMap = (Map)dataList.get(i);
			
			//logger.info(">>dataMap=:"+dataMap.toString());
			
			scan_count++;
			
			if(businessType == 6 && scan_count>=1000){
				if(scan_count%5!=0){
					continue;
				}
			}
			scan_count1++;
			
			//logger.debug(">>>dataMap===:"+dataMap);
			++lt;
			
			OK:
			for (Map.Entry<String, String> entry : dataMap.entrySet()) {  
				
				if(null!=partCols && partCols.size()!=0){//不为空说明是gp的分区表
					if(partCols.contains(entry.getKey())){
						continue;
					}
				}
				String scanValue = entry.getValue();
				
				if(null == scanValue || scanValue.trim().equals("")){
					//logger.error("owner===:"+owner+"||tableName==:"+tableName+"第"+lt+"条书数据||列名==:"+entry.getKey()+"||数据为空跳过！！！");
						continue;
				}else{
					if(scanValue.replace("\"","").replace("'","").equals("")){
						continue;
					}
					
				}
				
				if(null!= balck_eq_lists){//精准黑名单
					for(String balck_eq:balck_eq_lists){
						if(scanValue.trim().equals(balck_eq)){
							continue OK;
						}
					}
				}
				
				if(null!= balck_like_lists){//模糊黑名单
					for(String balck_like:balck_like_lists){
						if(scanValue.trim().equals(balck_like)){
							continue OK;
						}
					}
				}
				
			  
					if(null != DATA_XML_MASKING && DATA_XML_MASKING.equals("Y") && scanValue.indexOf("<?xml ")>=0){
						// newList.add(entry.getKey());
						//   System.out.println("scanValue= "+scanValue);  
						 try{
							 Map<String,String> map= XmlUtils.getMapByXml(scanValue);
							 
							   for (Map.Entry<String,String> entry1 : map.entrySet()) {  
							     
							  //     System.out.println("Key = " + entry1.getKey() + ", Value = " + entry1.getValue());  
							     
							      // pipeiTag = matching(entry1.getValue().replace("\"", "").replace("'",""),elementName);//一一匹配
								    //pipeiTag = matching(scanValue,elementName);//一一匹配
								 //扫描使用类型。1.正则。2.模型类
								    if("1".equals(ruleMatchInf.getSearchType())) {
								    	  pipeiTag = matching(scanValue.replace("\"", "").replace("'",""),ruleMatchInf.getEleName());//一一匹配
								    }else {
								    	  pipeiTag = matching(scanValue.replace("\"", "").replace("'",""),ruleMatchInf,realPath);//一一匹配
								    } 
								    if(pipeiTag){
								   
								    	//logger.debug("entry.getValue()==:"+entry.getValue()+"|||elementName==:"+elementName);
								    	 newList.add("xml☆☆"+entry.getKey()+"☆☆"+entry1.getKey());//匹配上的放到list里面
								    
								    }
							       
							   }  
							 
						 }catch(Exception e){
							 e.printStackTrace();
							 logger.error(e.getMessage());
						 }
						 
			//		}
				}else{
					//pipeiTag = matching(scanValue.replace("\"", "").replace("'",""),elementName);//一一匹配
				    //pipeiTag = matching(scanValue,elementName);//一一匹配
					//扫描使用类型。1.正则。2.模型类
				    if("1".equals(ruleMatchInf.getSearchType())) {
				    	  pipeiTag = matching(scanValue.replace("\"", "").replace("'",""),ruleMatchInf.getEleName());//一一匹配
				    }else {
				    	  pipeiTag = matching(scanValue.replace("\"", "").replace("'",""),ruleMatchInf,realPath);//一一匹配
				    }
				    if(pipeiTag){
				   
				    	//logger.debug("entry.getValue()==:"+entry.getValue()+"|||elementName==:"+elementName);
				    //	logger.info("entry.getKey()==:"+entry.getKey()+"|||scanValue==:"+scanValue);
				    //	System.out.println("entry.getKey()==:"+entry.getKey()+"|||scanValue==:"+scanValue);
				    	 newList.add(entry.getKey());//匹配上的放到list里面
				    
				    }else{
				    //	unmatchMap.put(entry.getKey(), entry.getKey());
				    }
				}
			  
			}  
		//---------------------------------------------------------------------
			
		}
		ScanVo.setUnmatchMap(unmatchMap);
		ScanVo.setList(newList);
//		logger.info("newList=:"+newList);
//		logger.info("scan_count1=:"+scan_count1);
//		logger.info("unmatchMap=:"+unmatchMap.toString());
		ScanVo.setScan_count(scan_count1);
		return ScanVo;
	}
	
	/**
	 * xml内容扫描用的
	 * @param partCols
	 * @param elementName
	 * @param dataList
	 * @param ruleMatchInf
	 * @return
	 */
	private List<String> getXmlMatchColNameList(Map comMap,String tableOwner,String tableName,List<String> partCols, String elementName,
			List dataList,RuleMatchInf ruleMatchInf) {
		
		List<String> newList = new ArrayList();
		Map<String, String> dataMap;
		long lt=0L;
		boolean pipeiTag = false;
		long dataList_size = dataList.size();//数据量
		
		for(int i=0;i<dataList_size;i++){//遍历所有数据
			//-------------------------------------------------------------
			dataMap = (Map)dataList.get(i);
			
			//logger.debug(">>>dataMap===:"+dataMap);
			++lt;
			
			for (Map.Entry<String, String> entry : dataMap.entrySet()) {  
				
				if(null!=partCols && partCols.size()!=0){//不为空说明是gp的分区表
					if(partCols.contains(entry.getKey())){
						continue;
					}
				}
				String scanValue = entry.getValue();
				
				if(null == scanValue || scanValue.trim().equals("")){
					//logger.error("owner===:"+owner+"||tableName==:"+tableName+"第"+lt+"条书数据||列名==:"+entry.getKey()+"||数据为空跳过！！！");
						continue;
				}else{
					if(scanValue.replace("\"","").replace("'","").equals("")){
						continue;
					}
					
				}
			  
					if(scanValue.indexOf("<?xml ")>=0){
						
						
						scanValue = StringUtils.getXmlString(scanValue);
						
						if(!XmlUtils.examineXml(scanValue)){
							logger.error("xml格式验证不通过!"+scanValue);
							continue;
						}
						
						String comment = ruleMatchInf.getAttribute3();//注释信息
						String[] comments = null; 
						if(null != comment && !comment.trim().equals("")){
							comments = comment.split(",");
						}
						
						
						// newList.add(entry.getKey());
						//   System.out.println("scanValue= "+scanValue);  
						 try{
							 Map<String,String> map= XmlUtils.getMapByXml(scanValue);
							 
							   for (Map.Entry<String,String> entry1 : map.entrySet()) {  
								   
								   String value = entry1.getValue();
								   
								   String key = entry1.getKey();
								   
								 //owner=:YUW_TEST32|tableName=:KHXX_CWXX|element_id=:1|>>cols==:GXUSERXM^6.00%$MATCHINGNUMBER  
								   
								   
								   if(null!=comments){
									   
									   for(String comm:comments){
										   
										   if(value.toLowerCase().indexOf(comm.toLowerCase())>=0 ){
											   insertXmlResult(comMap,tableOwner,tableName,"xml☆☆"+entry.getKey()+"☆☆"+key+"☆"+comm+"^100.00%$MATCHINGNUMBER");	   
											 
											   try{
												   value = StringUtils.subStr(value,comm);
											   }catch(Exception e){
												//   e.printStackTrace();
												   
												   logger.error("=获取值失败==value==:"+value+"||comm=:"+comm);
												 //  logger.error("===XXX==:"+XmlUtils.examineXml(scanValue));
												   
												   
											   }
											  
											   
											   
											   
											   continue;
										   }
									   }
								   }
								   
							 //      System.out.println("Key = " + entry1.getKey() + ", Value = " +value);  
							       pipeiTag = matching(value.replace("\"", "").replace("'",""),elementName);//一一匹配
								    //pipeiTag = matching(scanValue,elementName);//一一匹配
								    
								    if(pipeiTag){
								   
								    	//logger.debug("entry.getValue()==:"+entry.getValue()+"|||elementName==:"+elementName);
								    	 newList.add("xml☆☆"+entry.getKey()+"☆☆"+key+"☆");//匹配上的放到list里面
								    
								    }
							       
							   }  
							 
						 }catch(Exception e){
							 e.printStackTrace();
							 logger.error(e.getMessage());
						 }
						 
			//		}
				}else{
					pipeiTag = matching(scanValue.replace("\"", "").replace("'",""),elementName);//一一匹配
				    //pipeiTag = matching(scanValue,elementName);//一一匹配
				    
				    if(pipeiTag){
				   
				    	//logger.debug("entry.getValue()==:"+entry.getValue()+"|||elementName==:"+elementName);
				    	 newList.add(entry.getKey());//匹配上的放到list里面
				    
				    }
				}
				
			}  
		//---------------------------------------------------------------------
			
		}
		return newList;
	}
	
	/**
	 * 获取匹配上的列名串
	 * @param elementName 正则表达式
	 * @param dataList    数据
	 * @param owner       表用户
	 * @param tableName   表名
	 * @param SCAN_NUMBER  匹配数
	 * @param SCAN_RATE    匹配率
	 * @param clos  列信息ID&NAME1&NAME2&NAME3&NAME4
	 * @return
	 */
	public  String scanColumn(String elementName,List dataList,String owner,String tableName,long SCAN_NUMBER,long SCAN_RATE,long scanCount)throws Exception{
		//long dataSize  =0L;
		String mappingType= null;//匹配类型
		
		if(null == elementName || elementName.trim().equals("")){
			return "";
		}
		
		if(null == dataList || dataList.size()<=0){
			
			return null;
		}
		
		long dataList_size = dataList.size();//数据量
		Map<String,String> dataMap = new LinkedHashMap();
		boolean pipeiTag = false;
		
		List<String> newList = new ArrayList();//匹配上的字段们
		
		long lt=0L;
		
		for(int i=0;i<dataList_size;i++){//遍历所有数据
			//-------------------------------------------------------------
			dataMap = (Map)dataList.get(i);
			
			//logger.debug(">>>dataMap===:"+dataMap);
			++lt;
			
			for (Map.Entry<String, String> entry : dataMap.entrySet()) {  
				
				if(null == entry.getValue() || entry.getValue().trim().equals("")){
					//logger.error("owner===:"+owner+"||tableName==:"+tableName+"第"+lt+"条书数据||列名==:"+entry.getKey()+"||数据为空跳过！！！");
					continue;
				}
			  
			    pipeiTag = matching(entry.getValue(),elementName);//一一匹配
			    
			    if(pipeiTag){
			   
			    	//logger.debug("entry.getValue()==:"+entry.getValue()+"|||elementName==:"+elementName);
			    	 newList.add(entry.getKey());//匹配上的放到list里面
			    
			    }
			  
			}  
		//---------------------------------------------------------------------
			
		}
	
		Map<String,Integer> map = new HashMap<String,Integer>();
		for (String temp : newList) {//统计list里面相同的字段
			Integer count = map.get(temp);
			map.put(temp, (count == null) ? 1 : count + 1);//列名及匹配数
		}
		
		StringBuffer realCols = new StringBuffer(); 
		
		for (Map.Entry<String, Integer> entry : map.entrySet()) {  
			
			if(dataList_size>=scanCount){//扫描的数量 >=应该扫描的数量
				if(entry.getValue()>=SCAN_NUMBER){//实际匹配数>=应匹配数
					mappingType = "MATCHINGNUMBER";
					 realCols.append(entry.getKey()).append("&");
				 }
			}else{//扫描的数量<应扫描的数量
				logger.debug("匹配上的数:"+entry.getValue()+"||总扫描数:"+dataList_size);
				long REAL_SCAN_RATE = (entry.getValue()*100/dataList_size);
				logger.debug("真实匹配率:"+REAL_SCAN_RATE+"||应匹配率:"+SCAN_RATE);
				if( REAL_SCAN_RATE>=SCAN_RATE){//实际匹配率>=应匹配率
					mappingType = "MATCHINGRATE";
					 realCols.append(entry.getKey()).append("&");
				}
			}
			 
		}
		
		if(realCols.length()>=1){
			
			return realCols.substring(0, realCols.length()-1)+"$"+mappingType;
		}
			
		return null;
	}
	
	/**
	 * 正则匹配
	 * @param neirong 内容
	 * @param zhengze 正则
	 * @return
	 */
	public boolean matching(String objectName1,String srchStrParam1){
		//黑名单模糊
		String black_like_list = ParamUtil.getParamValue("BLACK_LIKE_LIST");
		if(null != black_like_list && !"".equals(black_like_list.trim())){
			String[] black_like_lists = black_like_list.split(";");
			if(null != black_like_lists && black_like_lists.length>=1){
				for(String blackName: black_like_lists){
					if(objectName1.indexOf(blackName)>=0){
						return false;
					}
				}
			}
		}
		
		//黑名单精准
		String black_equal_list = ParamUtil.getParamValue("BLACK_EQUAL_LIST");
		if(null != black_equal_list && !"".equals(black_equal_list.trim())){
			String[] black_equal_lists = black_equal_list.split(";");
			if(null != black_equal_lists && black_equal_lists.length>=1){
				for(String blackName: black_equal_lists){
					if(objectName1.equals(blackName)){
						return false;
					}
				}
			}
		}
		
			objectName1 = objectName1.replaceAll("\n|\r","");
		
		  	Pattern patt1 = null;
    	    Matcher matcher1 = null;
    		patt1 = Pattern.compile(srchStrParam1, 2);
    		matcher1 = patt1.matcher(objectName1.trim());
    		
    		boolean tag = matcher1.matches();
    		
    	//	logger.info("objectName1=:"+objectName1+"||srchStrParam1=:"+srchStrParam1);
    		
    		
    		//logger.debug(">>objectName1==:"+objectName1+"|||srchStrParam1==:"+srchStrParam1+">>tag>>"+tag);
    		
    		/*if(tag){
    			logger.debug(">>objectName1==:"+objectName1+"|||srchStrParam1==:"+srchStrParam1+">>tag>>"+tag);
    		}*/
    		
    		return tag;
	}
	public boolean matching(String value,RuleMatchInf ruleMatchInf,String realPath) throws Exception{
		
		
		//黑名单模糊
		String black_like_list = ParamUtil.getParamValue("BLACK_LIKE_LIST");
		if(null != black_like_list && !"".equals(black_like_list.trim())){
			String[] black_like_lists = black_like_list.split(";");
			if(null != black_like_lists && black_like_lists.length>=1){
				for(String blackName: black_like_lists){
					if(value.indexOf(blackName)>=0){
						return false;
					}
				}
			}
		}
		
		//黑名单精准
		String black_equal_list = ParamUtil.getParamValue("BLACK_EQUAL_LIST");
		if(null != black_equal_list && !"".equals(black_equal_list.trim())){
			String[] black_equal_lists = black_equal_list.split(";");
			if(null != black_equal_lists && black_equal_lists.length>=1){
				for(String blackName: black_equal_lists){
					if(value.equals(blackName)){
						return false;
					}
				}
			}
		}
		
		
		value = value.replaceAll("\n|\r","");
		/*Object algorithmObject=ruleMatchInf.getAlgorithmObject();
		Method algorithmMethod=ruleMatchInf.getAlgorithmMethod();
		
		Boolean b=false;
		try {
			b = (Boolean) algorithmMethod.invoke(algorithmObject,value);
		} catch (Exception e) {
			e.printStackTrace();
		}*/
		
		String SearchRuleClassNname = ruleMatchInf.getSearchRuleClassNname();
		
		String SearchRuleClassNname1 =realPath+"/WEB-INF/classes/"+SearchRuleClassNname.replace(".", "/")+".class";
//		logger.info(">>SearchRuleClassNname1=:"+SearchRuleClassNname1);
	
		Boolean b = false;
		
		try {
		//ScanUtil.createScanRules( null,ruleMatchInf.getSearchJavaClass(), SearchRuleClassNname1);
	
	
			Object obj = Class.forName(SearchRuleClassNname).newInstance();
	JavaScanInterface clReader = (JavaScanInterface)obj;
			Map objectMap = new HashMap();
			//精准黑名单: ATTRIBUTE7   BLACK_EQUAL_LIST 
			//模糊黑名单: ATTRIBUTE8   BLACK_LIKE_LIST多个使用;分割
			
		/*	objectMap.put("BLACK_EQUAL_LIST",ruleMatchInf.getAttribute7());
			
			objectMap.put("BLACK_LIKE_LIST",ruleMatchInf.getAttribute8());*/
			String balck_eq_list = ruleMatchInf.getAttribute7();
			String[] balck_eq_lists = null;
			if(null!=balck_eq_list && !"".equals(balck_eq_list)){
				balck_eq_lists = balck_eq_list.split(";");
			}
			
			//	ATTRIBUTE8   '模糊黑名单indexOf方式',
			String balck_like_list = ruleMatchInf.getAttribute8();
			
			String[] balck_like_lists =null;
			if(null!=balck_like_list && !"".equals(balck_like_list)){
				balck_like_lists = balck_like_list.split(";");
			}
			
			
			if(null!= balck_eq_lists){//精准黑名单
				for(String balck_eq:balck_eq_lists){
					if(value.trim().equals(balck_eq)){
						return false;
					}
				}
			}
			
			if(null!= balck_like_lists){//模糊黑名单
				for(String balck_like:balck_like_lists){
					//if(context.trim().equals(balck_like)){
					if(value.trim().indexOf(balck_like)>=0){
						return false;
					}
				}
			}
			
			
			objectMap.put("WHITELIST",ruleMatchInf.getAttribute9());
			clReader.setParam(objectMap);
			value = value.replaceAll("\n|\r", "");
			
			value = (null == value?value:value.trim());
			b = (Boolean) clReader.matching(value);
			
		//	logger.info(">>>>>>>bbbbb====:"+b);
		}catch(Exception e){
			logger.error("逻辑扫描类异常"+SearchRuleClassNname,e);
			
			throw new Exception(e);
			//e.printStackTrace();
		}
			
		return b;
}
	
	/**
	 * 扫描异常信息记录
	 * @author yuw
	 * @param scan_task_id/扫描任务id
	 * @param execute_sql/sql语句
	 * @param exceptioninf/异常信息
	 * @param business_type/业务类型:FILE文件；DB数据库
	 * @param created_by/创建者id 
	 * @param dm
	 */
	public  void insertScanErrorInf(String scan_task_id,String execute_sql,String exceptioninf,String business_type,String created_by){
		
		error_dm= (ScanTaskErrorInfMapper) SpringUtil.getBean("scanTaskErrorInfMapper");
		
		Date creationDate = new Date();
		
		ScanTaskErrorInf scanTaskErrorInf = new ScanTaskErrorInf(); 
		scanTaskErrorInf.setId(UUIDUtil.getUUID());
		scanTaskErrorInf.setScanTaskId(scan_task_id);
		scanTaskErrorInf.setExecuteSql(execute_sql);
		scanTaskErrorInf.setExceptioninf(exceptioninf!=null&&exceptioninf.length()>=256?exceptioninf.substring(0,256):exceptioninf);
		scanTaskErrorInf.setBusinessType(business_type);
		scanTaskErrorInf.setCreatedBy(created_by);
		scanTaskErrorInf.setCreationDate(creationDate);
		
		error_dm.insert(scanTaskErrorInf);
		
	}
	
	/**
	 * @param args
	 */
	public static void main(String[] args) {
		//16位或者32位数字或者字母的组合扫描
		String srchStrParam1 ="sss3333312121331";
		//^((\d|[0-9A-Za-z]){16})|((\d|[0-9A-Za-z]){32})$ 
		srchStrParam1 ="/^([a-f\\d]{16}|[A-F\\d]{16})$/";
		
		String objectName1 = "sss3333312121331sss3333312121331";
		
		objectName1 = "sss3333312121331";
		
		objectName1 = objectName1.replaceAll("\n|\r","");
		
	  	Pattern patt1 = null;
	    Matcher matcher1 = null;
		patt1 = Pattern.compile(srchStrParam1, 2);
		matcher1 = patt1.matcher(objectName1.trim());
		
		System.out.println(matcher1.matches()) ;
		
		

//^((13[0-9])|(15[^4,\D])|(18[0,5-9]))\d{8}$
//^(?=.*[省市区县村街]).*$	
//^[赵|钱|孙|李|吴|郑|王|冯|陈|楮|卫|蒋|沈|韩|杨|朱|秦|尤|许|何|吕|张|孔|曹|魏|刘|尹|马][\u4e00-\u9fa5]{1,2}		
		
	/*	String objectName1 = "     江苏省苏州太仓市长春路28号                  ";//内容
		String srchStrParam1 = "^(?=.*?[省市区县村街]).*(?<!公司|集团|支行|分行|总行)$";//正则
		
		//^(?=.*?[省市区县村街]).*(?<!公司|集团|支行|分行|总行)$
		
		ScanUtil scanUtil  = new ScanUtil (); 

	//	String isNum="^[百]^.*公司.*|.*集团.*|.*支行.*|.*分行.*|.*总行.*";
		
		System.out.println(scanUtil.matching(objectName1,srchStrParam1));
*/
		//logger.info(scanUtil.matching(objectName1,srchStrParam1));

	}
	
	
	/**
	 * 
	 * @param objectName1  内容
	 * @param srchStrParam1  正则
	 * @return
	 */
	 public  boolean matchingVale(String objectName1,String srchStrParam1){
		 
		// scanValue.replace("\"", "").replace("'",""),elementName
		 
		 
		 if(null!=objectName1 && !objectName1.trim().equals("")){
			 objectName1 =  objectName1.replace("\"", "").replace("'","");
			 return matching( objectName1, srchStrParam1);
		 }else{
			 return false;
		 }
	 }
	 
	 /**
		 * 扫描结果录入
		 * @param owner
		 * @param tableName
		 * @param cols
		 */
		public void insertAllDataResult(Map map,String owner,String tableName,String cols)throws DataAccessException{
			scanResultDm= (ScanResultsMapper) SpringUtil.getBean("scanResultsMapper");
			/* 
			 * 
			 * SCAN_TASK_ID         varchar(64) not null comment '扫描任务ID',
			   TABLE_OWNER          varchar(128) comment '表所有者',
			   TABLE_NAME           varchar(128) comment '表名称',
			   COLUMN_NAME          varchar(128) comment '字段名称',
			   ELEMENT_ID           varchar(64) comment '敏感匹配项id',
			   ELEMENT_NAME         varchar(128) comment '敏感匹配项名称',
			   SELECTED_ALGORITHM   varchar(128) comment '选中的算法',
			   SCAN_DATE            datetime comment '扫描日期',
			   STATUS               int not null comment '状态：1初始；2已配置脱敏；3敏感；4误扫；',
			   SOURCE_TYPE          varchar(64) comment '源库类型',
			   SEARCHED_CRITERIA    int comment '导入类型：1：全量；2：增量',
			   EXPORT_STATUS        int comment '导出状态：1成功；',
			   MATCHING
			   */
			String taskId = (String)map.get("scanTaskId");//getScanTask().getScanTaskId();
			String create_by = (String)map.get("create_by");
			String rule_id = (String)map.get("SECURITY_RULE_ID");
			String element_id = (String)map.get("ELEMENT_ID");
			
		//	logger.debug(">>>SCAN_WAY>>>>:"+map.get("SCAN_WAY"));
			
			String scan_way = String.valueOf(map.get("SCAN_WAY"));
			
			// int scan_way  = 1;//'扫描方式1:全量；2:增量。',
			  int scan_type = 1;//'扫描类型：1:数据库；2:文件',
			
			Date creationDate = new Date();
			
			String matchingType = "";//匹配方式:  1匹配数；2匹配率；3字符匹配
			int matchingType1 = 0;//匹配方式
			
			String black_equal_col_list = ParamUtil.getParamValue("BLACK_EQUAL_COL_LIST");
			String[] black_equal_col_lists = null;
			if(null != black_equal_col_list && !"".equals(black_equal_col_list.trim())){
				 black_equal_col_lists = black_equal_col_list.split(";");
			}

			try{
				if(null!=cols && cols.length()>=1){
					matchingType = cols.split("\\$")[1];
					
					if("MATCHINGNUMBER".equals(matchingType)){
						matchingType1 = 1;
					}else if("MATCHINGRATE".equals(matchingType)){
						matchingType1 = 2;
					}else if("MATCHINGCOLUMN".equals(matchingType)){
						matchingType1 = 3;
					}else {
						
					}
						
					String[] colss = cols.split("\\$")[0].split("&");
					String colName ="";
					long cols_size = colss.length;
					ok:
					for(int j=0;j<cols_size;j++){
						colName = colss[j];
						ScanResults scanResults = new ScanResults(); 
						scanResults.setScanTaskId(taskId);
						
						
						if(null != black_equal_col_lists && black_equal_col_lists.length>=1){
							for(String blackName: black_equal_col_lists){
								if(colName.equals(blackName)){
									logger.info(owner+"."+tableName+"======="+colName+"属于黑名单，跳过！");
									continue ok;
								}
							}
						}
						
						scanResults.setColumnName(colName);
						scanResults.setTableOwner(owner);
						scanResults.setTableName(tableName);
						int i = scanResultDm.selectByScanResults(scanResults);
//						logger.debug(">>>扫描结果入库前查询结果==:"+i);
						if(i<1){
							scanResults.setScanResultsId(UUIDUtil.getUUID());
							scanResults.setStatus(3);
							scanResults.setCreatedBy(create_by);
							scanResults.setSelectedAlgorithm(rule_id);
							scanResults.setElementId(element_id);
							scanResults.setScanDate(creationDate);
							scanResults.setCreationDate(creationDate);
							scanResults.setMatchingType(matchingType1);
							scanResults.setScanWay(scan_way);
							scanResultDm.insert(scanResults);
						}
					}
					
				}else{
					logger.info("未扫描出字段！！");
				}
				
			}catch(Exception e){
				e.printStackTrace();
				logger.error("异常信息==："+e.toString());
			}
			
		}

		
		/**
		 * 获取扫描分页SQL
		 * @param tableOwner
		 * @param tableName
		 * @param cols
		 * @param sourceConn
		 * @param tabCount
		 * @return
		 * @throws SQLException
		 */
		public static Map<String, List> getColNameByPagingSQL(
				String tableOwner, String tableName, String dbType, String cols,
				Connection sourceConn, long tabCount) throws SQLException {
			Helper helper=new Helper();
		   //ORACLE数据库默认分页条数
		   long PartitionSize = 0L;
		   
		   //获取表中总数据量
		   StringBuffer datapartitionSql = new StringBuffer();
		   if("ORACLE".equals(dbType)){
			   PartitionSize = Long.parseLong(ParamUtil.getParamValue("ORACLE_DEFAULT_PAGING_NUM"));
			   tableOwner = "\""+tableOwner+"\"";
			   tableName = "\""+tableName+"\"";
		   }else if("MYSQL".equals(dbType)){
			   PartitionSize = Long.parseLong(ParamUtil.getParamValue("MYSQL_DEFAULT_PAGING_NUM"));
			   tableOwner = "`"+tableOwner+"`";
			   tableName = "`"+tableName+"`";
		   }else if("SQLSERVER".equals(dbType)){
			   PartitionSize = Long.parseLong(ParamUtil.getParamValue("SQLSERVER_DEFAULT_PAGING_NUM"));
			   tableOwner = "\""+tableOwner+"\"";
			   tableName = "\""+tableName+"\"";
		   }else if("POSTGRESQL".equals(dbType)){
			   PartitionSize = Long.parseLong(ParamUtil.getParamValue("SQLSERVER_DEFAULT_PAGING_NUM"));
			   tableOwner = "\""+tableOwner+"\"";
			   tableName = "\""+tableName+"\"";
		   }else if("INFORMIX".equals(dbType)){
			   PartitionSize = Long.parseLong(ParamUtil.getParamValue("INFORMIX_DEFAULT_PAGING_NUM"));
		   }else if("SYBASE".equals(dbType)){
			   PartitionSize = Long.parseLong(ParamUtil.getParamValue("SYBASE_DEFAULT_PAGING_NUM"));
			   tableOwner = "\""+tableOwner+"\"";
			   tableName = "\""+tableName+"\"";
		   }
		   datapartitionSql.append("select count(*) from "+tableOwner+"."+tableName);
		   long count = DBUtils.queryCount(datapartitionSql.toString(), sourceConn);

		   //所有列
		   String[] colss=cols.split(",");
		   //列名,sql List
		   Map<String,List> querySqlListMap = new LinkedHashMap<String,List>();;
		   for(String col : colss){
			   List<String> list = new ArrayList<String>();//List(分页sql)
			   
			   if(count != 0 && count < PartitionSize){//如果总条数小于分页数
				   //select $columnName from $tableOwner.$tableName
				   String single = helper.getSqlByActivityKey(dbType, "GET_COLNAME_BY_PAGING_SINGLE");//通过表用户获取表名
				   single = single.replace("$columnName", col).replace("$tableOwner", tableOwner).replace("$tableName", tableName);
				   list.add(single);
				   querySqlListMap.put(col, list);
			   }
			   long mod = count % PartitionSize;
			   long pagesize = count / PartitionSize;
			   
			   if(mod > 0){//如果余数大于0，则页数加1
				   pagesize+=1;
			   }
			   
			   for(int i = 1;i <= pagesize;i++){
				   StringBuffer datapartitionStr = new StringBuffer();
				   long startCount = 0,lastCount = 0;
				   if("ORACLE".equals(dbType)){
					   startCount = (i-1) * PartitionSize;
					   lastCount = i * PartitionSize;
				   }else if("MYSQL".equals(dbType)){
					   startCount = i * PartitionSize;
					   lastCount = PartitionSize;
				   }else if("SQLSERVER".equals(dbType)){
					   startCount = (i-1) * PartitionSize;
					   lastCount = i * PartitionSize;
				   }else if("POSTGRESQL".equals(dbType)){
					   startCount = (i-1) * PartitionSize;
					   lastCount = i * PartitionSize;
				   }else if("INFORMIX".equals(dbType)){
					   startCount = (i-1) * PartitionSize;
					   lastCount = PartitionSize;
				   }else if("SYBASE".equals(dbType)){
					   startCount = (i-1) * PartitionSize;
					   lastCount = i * PartitionSize;
				   }
				   //select $columnName from $tableOwner.$tableName where rownum >= $startCount and rownum <= $endCount
				   String more = helper.getSqlByActivityKey(dbType, "GET_COLNAME_BY_PAGING_MORE");//通过表用户获取表名
				   more = more.replace("$columnName", col).replace("$tableOwner", tableOwner).replace("$tableName", tableName);
				   more = more.replace("$startCount", startCount+"").replace("$endCount", lastCount+"");
				   list.add(more);
			   }
			   querySqlListMap.put(col, list);
		   }
		   
		   return querySqlListMap;
		}
		
		/**
		 * 获取扫描SQL(最新)
		 * @param tableOwner
		 * @param tableName
		 * @param cols
		 * @param sourceConn
		 * @param tabCount
		 * @return
		 * @throws SQLException
		 */
		public static Map<String, List> getFullScanSqlByColName(
				String tableOwner, String tableName, String dbType, String cols,
				Connection sourceConn, long tabCount) throws SQLException {
			long defaultRows = Long.parseLong(ParamUtil.getParamValue("FULL_TABLE_SCAN_ROWS"));
			long maxRows = Long.parseLong(ParamUtil.getParamValue("FULL_TABLE_SCAN_MAX"))*10000;
			/*
			BigDecimal b1 = new BigDecimal(ParamUtil.getParamValue("FULL_TABLE_SCAN_RATIO"));
			BigDecimal b2 = new BigDecimal(1000);
			double ratio = b1.divide(b2,10,BigDecimal.ROUND_HALF_UP).doubleValue();
			*/
			Helper helper=new Helper();
		   //ORACLE数据库默认分页条数
		   long PartitionSize = 0L;
		   
		   //获取表中总数据量
		   StringBuffer datapartitionSql = new StringBuffer();
		   if("ORACLE".equals(dbType)){
			   tableOwner = "\""+tableOwner+"\"";
			   tableName = "\""+tableName+"\"";
		   }else if("DB2".equals(dbType) || "DB2DPF".equals(dbType)){
			   tableOwner = "\""+tableOwner+"\"";
			   tableName = "\""+tableName+"\"";
		   }else if("MYSQL".equals(dbType)){
			   tableOwner = "`"+tableOwner+"`";
			   tableName = "`"+tableName+"`";
		   }else if("SQLSERVER".equals(dbType)){
			   tableOwner = "\""+tableOwner+"\"";
			   tableName = "\""+tableName+"\"";
		   }else if("POSTGRESQL".equals(dbType)){
			   tableOwner = "\""+tableOwner+"\"";
			   tableName = "\""+tableName+"\"";
		   }else if("GREENPLUM".equals(dbType)){
			   tableOwner = "\""+tableOwner+"\"";
			   tableName = "\""+tableName+"\"";
		   }else if("INFORMIX".equals(dbType)){
			   //
		   }else if("SYBASE".equals(dbType)){
			   tableOwner = "\""+tableOwner+"\"";
			   tableName = "\""+tableName+"\"";
		   }
		   datapartitionSql.append("select count(*) from "+tableOwner+"."+tableName);
		   //总条数
		   long count = DBUtils.queryCount(datapartitionSql.toString(), sourceConn);
		   
		   //如果扫描条数大于最大扫描条数，则按最大进行扫描 
		   long scanRows;
		   if(count >= defaultRows){
			   scanRows = defaultRows + maxRows;
		   }else{
			   scanRows = defaultRows;
		   }
		   //所有列
		   String[] colss=cols.split(",");
		   //列名,sql List
		   Map<String,List> querySqlListMap = new LinkedHashMap<String,List>();;
		   for(String col : colss){
			   List<String> list = new ArrayList<String>();//List(分页sql)
			   String tmpCol = "";
			   long startCount = 0,lastCount = scanRows;
			   if("MYSQL".equals(dbType)){
				   tmpCol = "`"+col+"`";
			   }else if("SQLSERVER".equals(dbType)){
				   tmpCol = "\""+col+"\"";
			   }else if("POSTGRESQL".equals(dbType)){
				   tmpCol = "\""+col+"\"";
			   }else if("GREENPLUM".equals(dbType)){
				   tmpCol = "\""+col+"\"";
			   }else if("INFORMIX".equals(dbType)||"TERADATA".equals(dbType)){
				   tmpCol = col;
			   }else if("ORACLE".equals(dbType) || "DB2".equals(dbType) || "DB2DPF".equals(dbType)){
				   tmpCol = col;
			   }
			   
			   String sql = helper.getSqlByActivityKey(dbType, "GET_COLNAME_BY_PAGING_MORE");//通过表用户获取表名
			   sql = sql.replace("$columnName", tmpCol).replace("$tableOwner", tableOwner).replace("$tableName", tableName);
			   sql = sql.replace("$startCount", startCount+"").replace("$endCount", lastCount+"");
			   list.add(sql);
			   querySqlListMap.put(col, list);
		   }
		   
		   return querySqlListMap;
		}
		
		/**
		 * 查询表用户,表名,列名是否存在
		 * @param taskId 
		 * @param colName
		 * @param owner
		 * @param tableName
		 * @return  boolean  true 存在,false不存在
		 */
		public boolean queryScanResultsByscan(String taskId,String colName,String owner,String tableName){
			scanResultDm= (ScanResultsMapper) SpringUtil.getBean("scanResultsMapper");
			ScanResults scanResults = new ScanResults(); 
			scanResults.setScanTaskId(taskId);
			scanResults.setColumnName(colName);
			scanResults.setTableOwner(owner);
			scanResults.setTableName(tableName);
			int i= scanResultDm.selectByScanResults(scanResults);	
			if(i>=1){
				return true;
			}else{
				return false;
			}
			
		}
		
		
		/**
		 * 获取数据list<map<列（建议标题）名，列内容>>
		 * 过滤掉数字类型的字段
		 * @param strQuery
		 * @param objConnection
		 * @return
		 * @throws SQLException 
		 */
		public static List<LinkedHashMap<String,String>> queryListRemoveNumberMap(String strQuery, Connection objConnection) throws SQLException 
		  {
			
			logger.debug(">>strQuery==:"+strQuery);
		    Statement statement = null;
		    ResultSet rstSrc = null;
		    ResultSetMetaData rsmd = null;
		    List list = new ArrayList<LinkedHashMap>();
		    Map map =null;
		    try
		    {
		      statement = objConnection.createStatement();
		     // strQuery = "select * from SYSIBM.SYSTABLES";
		      rstSrc = statement.executeQuery(strQuery);
		      rsmd = rstSrc.getMetaData();
		      int noOfColumns = rsmd.getColumnCount();
				while ((rstSrc != null) && (rstSrc.next())) {
					
					map = new LinkedHashMap();
					for(int i=1;i<=noOfColumns;i++){
						//System.out.println(rsmd.getColumnLabel(i)+"::"+rstSrc.getString(i));
						
						int dataType = rsmd.getColumnType(i);
						
						if((dataType == 2) || (dataType == 3)|| (dataType == 4) || (dataType == 5)|| (dataType == -5) || (dataType == -6)|| (dataType == 7) || (dataType == 6)|| (dataType == -7) || (dataType == 8)|| (dataType == 100) || (dataType == 101)|| (dataType == 1111)) {
							logger.info("去除掉数字类型字段");
						}else{
							
							map.put(rsmd.getColumnLabel(i), rstSrc.getString(i));
						}
						
						
					}
					list.add(map);
				}
				return list;
		    }catch (SQLException e) {
		    	logger.error("异常信息："+e.getMessage()+"执行sql=："+strQuery);
		    	   throw new SQLException(e);
		    }finally
		    {
		      try
		      {
		        if (rstSrc != null) {
		        	rstSrc.close();
		        }
		        rstSrc = null;
		        if (rsmd != null) {
		          rsmd = null;
		        }
		        if (statement != null) {
		          statement.close();
		        }
		        statement = null;
		      } catch (Exception e) {
		    	  logger.error(e.getMessage());
		      }
		    }
		    
		    
		  }
		
		public void setScanResultMaxPercent(String scanTaskId,String tableOwner,String tableName){
			scanResultDm= (ScanResultsMapper) SpringUtil.getBean("scanResultsMapper");
			scanResultsDetailMapper= (ScanResultsDetailMapper) SpringUtil.getBean("scanResultsDetailMapper");
			List<ScanResults> list = scanResultDm.getScanResultsByTableName(scanTaskId, tableOwner,tableName);
			HashMap<String,ScanResultsDetail> hm = new HashMap<String,ScanResultsDetail>();
			ElementSearchDetailsMapper elementSearchDetailsMapper= (ElementSearchDetailsMapper) SpringUtil.getBean("elementSearchDetailsMapper");
			for(ScanResults sr : list){
				List<ScanResultsDetail> detailList = scanResultsDetailMapper.getScanResultsDetailList(scanTaskId, tableOwner, tableName, sr.getColumnName());
				//scanTaskId, tableOwner, tableName, sr.getColumnName()
			//	System.out.println("scanTaskId=:"+scanTaskId+":tableName=:"+tableName+":sr.getColumnName()=:"+sr.getColumnName());
			
				if(null != detailList && detailList.size()>=1){
					ScanResultsDetail sd  = detailList.get(0);
					
					String sdAttribute1 = sd.getAttribute1().replace("ǎ", "");
					String srAttribute1 = sr.getAttribute1().replace("ǎ", "");
					if(comparePencentNum(sdAttribute1,srAttribute1)){
						sr.setAttribute1(sdAttribute1);
						sr.setElementId(sd.getElementId());
						ElementSearchDetails esd = elementSearchDetailsMapper.selectByPrimaryKey(sd.getElementId());
						String element_level = esd.getAttribute1();
						String element_category = esd.getAttribute6();
						sr.setAttribute3(element_level);
						sr.setAttribute4(element_category);
						sr.setSelectedAlgorithm(sd.getSelectedAlgorithm());
						scanResultDm.updateByPrimaryKey(sr);
					}
				}
				
			}
		}
		
		/**
		 * @param a
		 * @param b
		 * @return  if a>b  return true else flase
		 */
		public boolean comparePencentNum(String a,String b){
			a = a.replaceAll("\\%", "");
			b = b.replaceAll("\\%", "");
			return Double.parseDouble(a) - Double.parseDouble(b) > 0;
		}
		
		
		
		/**
		 * 扫描结果录入
		 * @param owner
		 * @param tableName
		 * @param cols
		 */
		public void xmlFileInsertResult(Map map,String owner,String tableName,String colName)throws DataAccessException{
			scanResultDm= (ScanResultsMapper) SpringUtil.getBean("scanResultsMapper");
			ElementSearchDetailsMapper elementSearchDetailsMapper= (ElementSearchDetailsMapper) SpringUtil.getBean("elementSearchDetailsMapper");
			String taskId = (String)map.get("scanTaskId");//getScanTask().getScanTaskId();
			String create_by = (String)map.get("create_by");
			String rule_id = (String)map.get("SECURITY_RULE_ID");
			String element_id = (String)map.get("ELEMENT_ID");
			ElementSearchDetails esd = elementSearchDetailsMapper.selectByPrimaryKey(element_id);
			String element_level = esd.getAttribute1();
			String element_category = esd.getAttribute6();
			String scan_way = String.valueOf(map.get("SCAN_WAY"));
			  int scan_type = 1;//'扫描类型：1:数据库；2:文件',
			Date creationDate = new Date();
			String matchingType = "";//匹配方式:  1匹配数；2匹配率；3字符匹配
			int matchingType1 = 0;//匹配方式
			
			String black_equal_col_list = ParamUtil.getParamValue("BLACK_EQUAL_COL_LIST");
			String[] black_equal_col_lists = null;
			if(null != black_equal_col_list && !"".equals(black_equal_col_list.trim())){
				 black_equal_col_lists = black_equal_col_list.split(";");
			}

			
			try{
				ScanResults scanResults = new ScanResults(); 
				scanResults.setScanTaskId(taskId);
				//scanResults.setColumnName("/<user_nam/>");
				//scanResults.setColumnName(colName.replace("<","").replace(">",""));
				scanResults.setColumnName(colName);
				

				if(null != black_equal_col_lists && black_equal_col_lists.length>=1){
										for(String blackName: black_equal_col_lists){
											if(colName.equals(blackName)){
												logger.info(owner+"."+tableName+"======"+colName+"属于黑名单，跳过！");
												return;
											}
										}
									}
				
				scanResults.setTableOwner(owner);
				scanResults.setTableName(tableName.trim());
				int i = scanResultDm.selectByScanResults(scanResults);
//				logger.debug(">>>扫描结果入库前查询结果==:"+i);
				if(i<1){
					scanResults.setScanResultsId(UUIDUtil.getUUID());
					scanResults.setStatus(3);
					scanResults.setCreatedBy(create_by);
					scanResults.setSelectedAlgorithm(rule_id);
					scanResults.setElementId(element_id);
					scanResults.setScanDate(creationDate);
					scanResults.setCreationDate(creationDate);
					scanResults.setMatchingType(matchingType1);
					scanResults.setScanWay(scan_way);
					scanResults.setAttribute3(element_level);
					scanResults.setAttribute4(element_category);
					scanResults.setAttribute5("UNAUDITED");
					//scanResults.setAttribute6(realTableName);//真实的表名
					
				//	System.out.println("colName==:"+colName+"||element_id==:"+element_id+"||element_level==:"+element_level+"||element_category==:"+element_category);
					
					scanResultDm.insert(scanResults);
				}
			
			}catch(Exception e){
				e.printStackTrace();
				logger.error("异常信息==："+e.toString());
			}
			
		}
		
		public void updateCompleteCount(String scanTaskId){
			scanTaskDm.updateCompleteCount(scanTaskId);
		}
		
		public  String scanXmlExcelData(List<String> partCols,String elementName,List dataList,String owner,
				String tableName,long SCAN_NUMBER,long SCAN_RATE,long scanCount, Integer businessType,
				Map comMap,RuleMatchInf ruleMatchInf )throws Exception{
			//long dataSize  =0L;
			
			if(null == elementName || elementName.trim().equals("")){
				return "";
			}
			
			if(null == dataList || dataList.size()<=0){
				
				return null;
			}
			
			long dataList_size = dataList.size();//数据量
			
			 List<String>	newList = getXmlMatchColNameList(comMap,owner,tableName,partCols, elementName, dataList,ruleMatchInf);//匹配上的字段们
				
			Map<String,Integer> map = new HashMap<String,Integer>();
			for (String temp : newList) {//统计list里面相同的字段
				Integer count = map.get(temp);
				map.put(temp, (count == null) ? 1 : count + 1);//列名及匹配数
			}
			
			//插入扫描结果明细表   20171016 add by zlq
			insertScanResultDetail(owner,tableName,map,businessType,dataList_size,comMap);
			
			return getMatchRealCols(SCAN_NUMBER, SCAN_RATE, businessType,
					 dataList_size, map);
			
				
//			return null;
		}
		
		
		
		//==========================================================================
		
		/**
		 * 创建扫描逻辑算法
		 */
		public static void createScanRules(String rulePath, byte[] b,String filePath) throws SQLException, IOException 
		  {
		//	File temp = new File(rulePath);
		//	temp.mkdirs();
	  //	byte[] buffer = null;  
	  		try{

	  			logger.info("扫描逻辑算法实体生成::"+filePath);
	    		 File file = new File(filePath);
	    		 if (file.exists()) {
	    			 logger.info(">>算法已经存在!无需创建!"+filePath);
	    		 }else{
	    			 logger.info(">>算法不存在!去创建!"+filePath);
	    			// FileOutputStream fo = new  FileOutputStream (filePath);
		    		 FileOutputStream fos = new FileOutputStream(file);
		    		// byte[] b = SecurityRulesInf.getJavaClass();
		    		 fos.write(b);
		    		 fos.close();  
			       //  fo.close();
	    		 }
	    		
		
	  		}catch(Exception e){
	  			logger.error("扫描逻辑算法实体生成异常：",e);
	  			e.printStackTrace();
	  		}

		  }
		
		 /**
		  * 创建接口类
		  * @param rulesPath
		 * @throws IOException 
		  */
		 public static void createJavaScanInterface(String rulesPath,String interfaceUrl) throws Exception{
			 
			logger.info(">>rulesPath=:"+rulesPath);
			 
			logger.info(">>interfaceUrl=:"+interfaceUrl);
			 
			/* File temp = new File(rulesPath+"beans/");
			 temp.mkdirs();
			 String classInterfaceEntryPath = new StringBuilder().append(interfaceUrl).append("JavaScanInterface.class").toString();
			 //复制接口
			 moveFile(classInterfaceEntryPath, new StringBuilder().append(rulesPath).append("beans/JavaScanInterface.class").toString());
			 String arrayInterfaceEntryPath = new StringBuilder().append(interfaceUrl).append("JavaScanInterface.class").toString();
			 //复制接口数组
			 moveFile(arrayInterfaceEntryPath, new StringBuilder().append(rulesPath).append("beans/JavaScanInterface.class").toString());*/

		 }
		 
		 
		 /**
		  * 
		  * @param sourceFile 源文件
		  * @param targetFile 目标文件
		  * @throws IOException
		  */
		public static void moveFile(String sourceFile,String targetFile) throws IOException{
			 
			 InputStream inputStream = null ;
			 InputStream inputStreamArr = null;
			 OutputStream oStream = null;
			 try{
				 File file = new File(targetFile);
				 
				 if (file.exists()) {
					// logger.info(targetFile+"已经存在,无需创建!");
				 }else{
					 inputStream = new FileInputStream(new File(sourceFile));
					oStream = new FileOutputStream(targetFile);
					byte[] bytes = new byte[inputStream.available()];
					inputStream.read(bytes);
					oStream.write(bytes);
					oStream.flush();
				 }
			 }catch(IOException e){
				 e.printStackTrace();
			//	 logger.error(targetFile+"创建异常!"+e.getMessage());
				 throw new IOException(e);
			 }finally{
				 if(null!= oStream ){
					 oStream.close();
					 oStream = null;
				 }
				 if(null!= inputStream ){
					 inputStream.close();
						inputStream = null;
				 }
					
			 }
			
		 }
		
		/**
		 * 摸版中含有脱敏组合
		 * 该表中的敏感信息必须包括敏感组合中的所有敏感信息，
		 * 否则将字段修改成非敏感
		 * @param scanTask
		 * @param tableOwner
		 * @param tableName
		 */
		public  void setElementGroupByTable(ScanTask scanTask,String tableOwner,String tableName){
			
			String templateId = scanTask.getTemplateId();
			String scanTaskId = scanTask.getScanTaskId();
			
			scanResultDm= (ScanResultsMapper) SpringUtil.getBean("scanResultsMapper");
			
			List<ScanResults> scanResList = scanResultDm.getScanResultsByTableName(scanTaskId, tableOwner, tableName);
			
			//tableOwner.tableName 该表中的敏感项
			Map<String,String> tabResMap = new HashMap<String,String>();
			
			if(null != scanResList && scanResList.size()>=1){
				for(ScanResults scanResults:scanResList){
					tabResMap.put(scanResults.getElementId(),scanResults.getElementId());
				}
			}
			
			//通过模板ID获取敏感组
			List<ElementSearchGroup> groupList = elementSearchGroupDm.configTemplateGroupList(templateId);
			
			List<ElementSearchDetails> elementList = null;
			
			//表中敏感项 与 敏感组中对比    不存在的<敏感项ID,敏感组ID>
			Map<String,String> elementIdMap = new HashMap<String,String>();
			
			if(null != groupList && groupList.size()>=1){
				
				for(ElementSearchGroup group: groupList){
					
					String groupId = group.getElementGroupId();
					//组对应的敏感项
					elementList = elementSearchDetailsMapper.configGroupList(groupId);
					
					if(null != elementList && elementList.size()>=1){
						
						for(ElementSearchDetails elementSearchDetails:elementList){
							String elementId = elementSearchDetails.getElementId();
							
							if(null == tabResMap.get(elementId)){
								elementIdMap.put(elementId,groupId);	
							}
						}
					}
				}
				
			}
			
			//表中敏感项 与 敏感组中对比    不存在的敏感项 所对应的敏感组ID
			Set<String> groupSet = new HashSet<String>();
			
			for (Map.Entry<String,String> entry : elementIdMap.entrySet()) {  
				  
			//    logger.info("敏感组合 = " + entry.getValue() + ", 敏感信息 = " +entry.getKey() );  
			    
			    groupSet.add( entry.getValue());
			    
			}  
			
			Iterator it=groupSet.iterator();
		       while(it.hasNext())
		       {
		           String groupId=(String)it.next();
		           logger.info("敏感组合 = " + groupId);  
				    elementList = elementSearchDetailsMapper.configGroupList(groupId);
					
					if(null != elementList && elementList.size()>=1){
						
						for(ElementSearchDetails elementSearchDetails:elementList){
							String elementId = elementSearchDetails.getElementId();
							
							ScanResults record = new ScanResults();
							record.setElementId(elementId);
							record.setTableName(tableName);
							record.setTableOwner(tableOwner);
							record.setStatus(5);  //敏感    3    误扫    4  非敏感  5
							record.setScanTaskId(scanTaskId);
							logger.info("scanTaskId=:"+scanTaskId+"||elementId = " + elementId +",tableOwner==:"+tableOwner +", tableName = " + tableName);  
							scanResultDm.updateByScanResults(record);

						}
					}

		       }
			
		}
		
		/**
		 * 文件插入非敏感字段
		 * @param map
		 * @param owner
		 * @param tableName
		 * @param comMap
		 * @throws DataAccessException
		 */
		public void insertUnmatchFileResult(String cols,String owner,String tableName,
				Map comMap)throws DataAccessException{
			
			scanResultDm= (ScanResultsMapper) SpringUtil.getBean("scanResultsMapper");
			Date creationDate = new Date();
		    
				   	String taskId = (String)comMap.get("scanTaskId");//getScanTask().getScanTaskId();
					String create_by = (String)comMap.get("create_by");
					
					String SCAN_WAY = comMap.get("SCAN_WAY")+"";
					
					String SECURITY_RULE_ID = (String)comMap.get("SECURITY_RULE_ID");
					String element_id = (String)comMap.get("ELEMENT_ID");
					
					String[] col = cols.split(",");
					
			   for (String colName : col) {  
			     
			    //   logger.info("Key = " + entry.getKey() + ", Value = " + entry.getValue());  
			       
				ScanResults scanResults = new ScanResults(); 
				scanResults.setScanTaskId(taskId);
				scanResults.setColumnName(colName);
				scanResults.setTableOwner(owner);
				scanResults.setTableName(tableName.trim());
				int i = scanResultDm.selectByScanResults(scanResults);
//				logger.debug(">>>扫描结果入库前查询结果==:"+i);
				if(i<1){
					logger.info("不存在taskId=:"+taskId+"|colName=:"+colName+"|owner=:"+owner+"|tableName.trim()=:"+tableName.trim());
					
					scanResults.setScanResultsId(UUIDUtil.getUUID());
					scanResults.setStatus(5);
					scanResults.setCreatedBy(create_by);
					scanResults.setSelectedAlgorithm(null);
					scanResults.setElementId("-1");
					scanResults.setScanDate(creationDate);
					scanResults.setCreationDate(creationDate);
					scanResults.setMatchingType(1);
					scanResults.setScanWay(SCAN_WAY+"");
					scanResults.setAttribute3(" ");
					scanResults.setAttribute4(" ");
					scanResults.setAttribute5("UNAUDITED");
				//	scanResults.setAttribute10("UNMATCH");
					//scanResults.setAttribute6(realTableName);//真实的表名
					
						scanResults.setAttribute1("");//匹配率
					
				//	System.out.println("colName==:"+colName+"||element_id==:"+element_id+"||element_level==:"+element_level+"||element_category==:"+element_category);
					try{
						scanResultDm.insert(scanResults);	
					}catch(Exception e){
						e.printStackTrace();
					}
					
			     
			   }else{
				   logger.info("已经存在taskId=:"+taskId+"|colName=:"+colName+"|owner=:"+owner+"|tableName.trim()=:"+tableName.trim());
					scanResults.setColumnName(colName);
					scanResults.setTableOwner(owner);
					scanResults.setTableName(tableName.trim());
			   }  
				
			   }
		
		}
		
		

		/**
		 * Hbase插入非敏感字段
		 * @param map
		 * @param owner
		 * @param tableName
		 * @param comMap
		 * @throws DataAccessException
		 */
		public void insertUnmatchHbaseResult(List<String> cols,String owner,String tableName,
				Map comMap)throws DataAccessException{
			
			scanResultDm= (ScanResultsMapper) SpringUtil.getBean("scanResultsMapper");
			Date creationDate = new Date();
		    
				   	String taskId = (String)comMap.get("scanTaskId");//getScanTask().getScanTaskId();
					String create_by = (String)comMap.get("create_by");
					
					String SCAN_WAY = comMap.get("SCAN_WAY")+"";
					
					String SECURITY_RULE_ID = (String)comMap.get("SECURITY_RULE_ID");
					String element_id = (String)comMap.get("ELEMENT_ID");
					
					
			   for (String colName : cols) {  
			     
			    //   logger.info("Key = " + entry.getKey() + ", Value = " + entry.getValue());  
			       
				ScanResults scanResults = new ScanResults(); 
				scanResults.setScanTaskId(taskId);
				scanResults.setColumnName(colName);
				scanResults.setTableOwner(owner);
				scanResults.setTableName(tableName.trim());
				int i = scanResultDm.selectByScanResults(scanResults);
//				logger.debug(">>>扫描结果入库前查询结果==:"+i);
				if(i<1){
					logger.info("不存在taskId=:"+taskId+"|colName=:"+colName+"|owner=:"+owner+"|tableName.trim()=:"+tableName.trim());
					
					scanResults.setScanResultsId(UUIDUtil.getUUID());
					scanResults.setStatus(5);
					scanResults.setCreatedBy(create_by);
					scanResults.setSelectedAlgorithm(null);
					scanResults.setElementId("-1");
					scanResults.setScanDate(creationDate);
					scanResults.setCreationDate(creationDate);
					scanResults.setMatchingType(1);
					scanResults.setScanWay(SCAN_WAY+"");
					scanResults.setAttribute3(" ");
					scanResults.setAttribute4(" ");
					scanResults.setAttribute5("UNAUDITED");
				//	scanResults.setAttribute10("UNMATCH");
					//scanResults.setAttribute6(realTableName);//真实的表名
					
						scanResults.setAttribute1("");//匹配率
					
				//	System.out.println("colName==:"+colName+"||element_id==:"+element_id+"||element_level==:"+element_level+"||element_category==:"+element_category);
					try{
						scanResultDm.insert(scanResults);	
					}catch(Exception e){
						e.printStackTrace();
					}
					
			     
			   }else{
				   logger.info("已经存在taskId=:"+taskId+"|colName=:"+colName+"|owner=:"+owner+"|tableName.trim()=:"+tableName.trim());
					scanResults.setColumnName(colName);
					scanResults.setTableOwner(owner);
					scanResults.setTableName(tableName.trim());
			   }  
				
			   }
			
		
			
		
		}
		
		
		
}
