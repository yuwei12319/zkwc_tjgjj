package com.core.scan;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.apache.log4j.Logger;

import com.core.pool.ThreadPool;
import com.core.utils.ConnectionBroker;
import com.core.utils.DBUtils;
import com.core.utils.Helper;
import com.db2.utils.Db2Helper;
import com.db2dpf.utils.Db2DpfHelper;
import com.zhhr.vo.RuleMatchInf;

/**
 * @author yuwei
 * 2020.5.14  目前没有地方引用
 * DBAllData数据库匹配数全数据扫描
 *
 *Dec 31, 2016 10:42:23 AM
 */
public class DBAllDataCountScanThread implements Runnable{

	private static Logger logger = Logger.getLogger(DBAllDataCountScanThread.class);  
	

	String tableName;
	long scanCount;
	String character;
	String fileHeader;
	String fileSuffix;
	String splitTag;
	@SuppressWarnings("unchecked")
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
	/**
	 * 
	 * @param tableName  表名
	 * @param scanCount  扫描数量
	 * @param character  字符集
	 * @param fileHeader 头文件
	 * @param fileSuffix 文件后缀
	 */
	@SuppressWarnings({"unchecked"})
	public DBAllDataCountScanThread(long threadCount,String tableName,long scanCount,
			List eleList,String scanTaskId,String tableOwner,long scanNumber,long scanRate,
			String userId,String dbType,String sourceTargetId,String querySql,long scanWay,ThreadPool pool
			){
		this.tableName = tableName;
		this.scanCount = scanCount;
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
	}
	
	@SuppressWarnings("unchecked")
	public void run() {
		logger.info(this.dbType+"数据库"+this.tableOwner +"."+this.tableName+"扫描线程["+this.threadCount+"]启动!");
		
		ScanUtil scanUtil = new ScanUtil();
		String querySql=null;
		Map retMap = new HashMap();

		String eleName = null;
		String rule_id = null;
		String element_id = null;
		Map comMap = new HashMap();
		
		comMap.put("scanTaskId", this.scanTaskId);
		comMap.put("create_by", this.userId);
		comMap.put("SCAN_WAY",this.scanWay);
		RuleMatchInf ruleMatchInf = null;
		Connection sourceConn= null;
		ConnectionBroker conBro = new ConnectionBroker();
		
		try {
			sourceConn = conBro.makeConnection(this.sourceTargetId,"");
		}catch(Exception e){
			logger.error(this.dbType+"数据库"+this.tableOwner +"."+this.tableName+"匹配数扫描线程["+this.threadCount+"]_retCode=9999;retMessage=获取源数据库连接失败:"+e.getMessage());
			retMap.put("retCode","9999");
			retMap.put("retMessage","获取源数据库连接失败："+e.getMessage());
		}
		
		try {
			querySql = "select * from \""+this.tableOwner +"\".\""+this.tableName+"\" where 1=2 ";
			if("MYSQL".equals(dbType)){//如果是MYSQL，则将分隔符替换成"`"
				querySql = querySql.replaceAll("\"", "`");
			}else if("INFORMIX".equals(dbType)){
				querySql = querySql.replaceAll("\"", "");
			}
			String cols = DBUtils.queryCols(querySql,sourceConn);
			cols = cols.replace("&",",");
			long tabCount= 0L;
		    querySql = "SELECT count(*) FROM \""+tableOwner+"\".\""+tableName+"\"";
		    if("MYSQL".equals(dbType)){//如果是MYSQL，则将分隔符替换成"`"
				querySql = querySql.replaceAll("\"", "`");
			}else if("INFORMIX".equals(dbType)){
				querySql = querySql.replaceAll("\"", "");
			}
		    tabCount = DBUtils.queryCount(querySql, sourceConn);
		    //判断是否分区表
		    Helper helper=new Helper();
		    String queryTabsSQL = helper.getSqlByActivityKey(dbType, "GET_TABS_BY_OWNER");//通过表用户获取表名
		    long num = DBUtils.queryCount(queryTabsSQL, sourceConn);
		    //列名和其对应的分页sql
		    Map<String,List> querySqlMap =null;
		    
		    //
		    if("DB2".equals(dbType)){
			    if(num>0){//分区表
			    	querySqlMap=Db2Helper.getColNamePartitionPagingSQL(this.tableOwner, this.tableName, cols, sourceConn,tabCount);
			    }else{
			    	querySqlMap = Db2Helper.getColNameBlockPagingSQL(this.tableOwner, this.tableName, cols, sourceConn,tabCount);
			    }
			    if(null == querySqlMap){
			    	logger.info(this.dbType+"数据库"+this.tableOwner +"."+this.tableName+"匹配数扫描线程["+this.threadCount+"]获取分块sql为空扫描结束!");
					return ;
				}
		    }else if("DB2DPF".equals(dbType)){
		    	querySqlMap=Db2DpfHelper.getColNamePartitionPagingSQL(this.tableOwner, this.tableName, cols, sourceConn,tabCount);
		    	if(null == querySqlMap){
			    	logger.info(this.dbType+"数据库"+this.tableOwner +"."+this.tableName+"匹配数扫描线程["+this.threadCount+"]获取分区sql为空扫描结束!");
					return ;
				}
		    }else {
		    	querySqlMap = ScanUtil.getColNameByPagingSQL(this.tableOwner, this.tableName, dbType, cols, sourceConn,tabCount);
		    }
			
			//所有列名
			String[] colss = cols.split(",");
			
				ch:for(int c=0;c<colss.length;c++){
					
					int relScanNumber =0;//真实的扫描匹配数
					String colName = colss[c];//当前的列名
					
					/**
					 * @param taskId 
					 * @param colName
					 * @param owner
					 * @param tableName
					 * @return  boolean 
					 */
					boolean  isExit =  scanUtil.queryScanResultsByscan(this.scanTaskId,colName,this.tableOwner,this.tableName);
					
					if(isExit){
						//跳过这列,执行下一列
						logger.info(this.dbType+"数据库"+this.tableOwner +"."+this.tableName+"匹配数扫描线程["+this.threadCount+"]列["+colName+"]已经存在,直接跳过!!");
						continue ch;
					}
					
					//=============================start================================
					
					//当前列名对应的分页sql
					List<String> querySqlList = querySqlMap.get(colName);
					if(null!=querySqlList && querySqlList.size()>=1){
						for(int l=0;l<querySqlList.size();l++){
							if(this.pool.IS_POOL_STOP){
								break;
							}
							
							//-----------------------start----
							
							String sourceQuerySql = querySqlList.get(l);//获取当前列名的每页sql
							
							logger.info(this.dbType+"数据库"+this.tableOwner +"."+this.tableName+"匹配数扫描线程["+this.threadCount+"]正则ID["+element_id+"]列["+colName+"]执行sourceQuerySql==:"+sourceQuerySql);
							List<String> dataList = DBUtils.queryListString(sourceQuerySql, sourceConn);//获取当前列当前页的所有值
							if(null!=dataList && dataList.size()>=1){
								for(int g=0;g<dataList.size();g++){
									String colStr = dataList.get(g);//当前列的值
									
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
								
										//判断是否匹配
										boolean tag =scanUtil.matchingVale(colStr,eleName);
										if(tag){
											relScanNumber++;
										}
										if(relScanNumber>=this.scanNumber){
											logger.info("匹配上跳过!!"+this.dbType+"数据库"+this.tableOwner +"."+this.tableName+"匹配数扫描线程扫描匹配正则ID["+element_id+"]列["+colName+"]执行sourceQuerySql==:"+sourceQuerySql);
											logger.debug(colName+">>>>>>>>>>>>>>>"+relScanNumber+">>>>>>>>>>>>"+colStr+"<<<<<<<<<<"+eleName+">>>>>>>>>>>"+rule_id);
											try{
												scanUtil.insertResult(comMap,this.tableOwner,this.tableName,colName+"ǎ$MATCHINGNUMBER");
											}catch(Exception e){
												scanUtil.insertScanErrorInf(this.scanTaskId,"扫描结果入库", e.getMessage(), "DB",this.userId);
												logger.error(this.dbType+"数据库"+this.tableOwner +"."+this.tableName+"匹配数扫描线程["+this.threadCount+"扫描结果入库异常：："+e.getMessage());
												continue ch;
											}
											//跳过这列,执行下一列
											continue ch;
										}
										
									}
								}
							}else{
								logger.info(this.dbType+"数据库"+this.tableOwner +"."+this.tableName+"匹配数扫描线程["+this.threadCount+"列"+colName+"扫描的数据量为空!直接跳过!");
								continue ch;
							}
							
							
							//------------------------end-------
							
					}
				}
				
				//================================================================end============
			}
			
			logger.info(this.dbType+"数据库"+this.tableOwner +"."+this.tableName+"匹配数扫描线程["+this.threadCount+"]结束!");
		} catch (Exception e2) {
			
		}finally{
			
			try {
				
				if(null!=sourceConn && !sourceConn.isClosed()){
					sourceConn.close();
				}
				
			} catch (SQLException e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
			}
			
		}
		
	}
}