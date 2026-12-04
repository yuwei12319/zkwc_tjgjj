package com.core.scan;

import java.lang.reflect.Method;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.apache.log4j.Logger;
import org.comet4j.core.CometContext;
import org.comet4j.core.CometEngine;
import org.springframework.dao.DataAccessException;
import org.xli.dm.model.Parameter;
import com.core.pool.ThreadPool;
import com.core.scan.sample.DBSampleDataCountScanThread;
import com.core.scan.sample.DBSampleDataRateScanThread;
import com.core.scan.sample.YunNanMobileDBSampleDataCountScanThread;
import com.core.scan.sample.YunNanMobileDBSampleDataRateScanThread;
import com.core.utils.ConnectionBroker;
import com.core.utils.ContantsUtils;
import com.core.utils.DBUtils;
import com.core.utils.FileUtils;
import com.core.utils.HDFSUtils;
import com.core.utils.Helper;
import com.core.utils.RetMsg;
import com.core.utils.StringUtils;
import com.file.scan.FileScanThread;
import com.file.scan.XmlExcelFileScanThread;
import com.file.scan.XmlFileImpScanThread;
import com.greenplum.utils.GPUtils;
import com.hbase.scan.HbaseScanThread;
import com.hbase.utils.HbaseConnection;
import com.hbase.utils.HbaseUtils;
import com.hdfs.scan.HDFSScanThread;
import com.hive.bean.TableVo;
import com.hive.scan.HiveScanUtil;
import com.mongodb.scan.MongDBScanThread;
import com.mongodb.utils.MongoDBUtils;
import com.mongodb.utils.MongoDbConnection;
import com.oracledump.scan.OracleDumpScanThread;
import com.zhhr.dao.FstableinfoMapper;
import com.zhhr.dao.HdFstableInfoMapper;
import com.zhhr.dao.ScanColRelationalMapper;
import com.zhhr.dao.ScanResultsMapper;
import com.zhhr.dao.ScanTaskErrorInfMapper;
import com.zhhr.dao.ScanTaskMapper;
import com.zhhr.dao.ScanTaskTablesMapper;
import com.zhhr.dao.ScanTemplateMapper;
import com.zhhr.dao.SourceTargetDefMapper;
import com.zhhr.entity.HdFstableInfo;
import com.zhhr.entity.ScanResults;
import com.zhhr.entity.ScanTable;
import com.zhhr.entity.ScanTask;
import com.zhhr.entity.ScanTaskErrorInf;
import com.zhhr.entity.ScanTaskTables;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.TaskHis;
import com.zhhr.entity.Users;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.SpringUtil;
import com.zhhr.util.TaskHisUtil;
import com.zhhr.util.UUIDUtil;
import com.zhhr.vo.RuleMatchInf;

/**
 * @author yuwei
 *
 *2016-12-16 上午9:31:58
 */
public abstract class AbstractScanTask extends Thread {
	
	private static Logger logger = Logger.getLogger(AbstractScanTask.class);  
	
	private ScanResultsMapper scanResultDm=(ScanResultsMapper) SpringUtil.getBean("scanResultsMapper");
	
	private ScanTaskMapper scanTaskDm=(ScanTaskMapper) SpringUtil.getBean("scanTaskMapper");
	
	private ScanColRelationalMapper scanColRelationalDm = (ScanColRelationalMapper) SpringUtil.getBean("scanColRelationalMapper");
	
	private SourceTargetDefMapper sourceTargetDefDm=(SourceTargetDefMapper) SpringUtil.getBean("sourceTargetDefMapper");
	
	private ScanTemplateMapper scanTemplateDm=(ScanTemplateMapper) SpringUtil.getBean("scanTemplateMapper");
	
	private ScanTaskTablesMapper scanTaskTablesMapper=(ScanTaskTablesMapper) SpringUtil.getBean("scanTaskTablesMapper");
	
	private FstableinfoMapper fstableinfoMapper=(FstableinfoMapper) SpringUtil.getBean("fstableinfoMapper");

	private ScanUtil scanUtil = new ScanUtil();
	
	// 监听 chaanel 用于页面异步刷新
	private  static final String ASYN_REFRESH_CHANNEL = "asynRefreshListener";
	/***
	 * 注册监听器用于页面异步刷新
	 */
	public void asynRefreshPage(){
		CometEngine engine = CometContext.getInstance().getEngine();
		//命令行执行时就不需要页面异步刷新
		if(engine!=null){
			engine.sendToAll(ASYN_REFRESH_CHANNEL, true);
		}
		
	}
	
	/**
	 * @param args
	 */
	public static void main(String[] args) {
		// TODO Auto-generated method stub

	}
	/**
	 * 获取列名匹配字符串和算法信息
	 * @param scanTaskId
	 * @return
	 */
	protected List getScanedColumnAndElementId(String scanTaskId){
		return scanColRelationalDm.getScanedColumnAndElementId(scanTaskId);
	}
	/**
	 * 获取正则及算法id
	 * @param templateId
	 * @return
	 * @throws SQLException
	 */
	protected List<RuleMatchInf> getRuleMatchInfByTemplateId(String templateId) {// 通过模版id获取正则及脱敏算法集合
		// 处理扫描算法的规则
		List<RuleMatchInf> ruleInfs = scanTemplateDm.getRuleMatchInfByTemplateId(templateId);
		// 二进制流，加载到jvm 虚拟机中
		if (ruleInfs != null && ruleInfs.size() > 0) {
			try {
				for (final RuleMatchInf ruleInf : ruleInfs) {
					if("2".equals(ruleInf.getSearchType())) {
					//自定义类加载器，动态加载扫描算法
					ClassLoader classLoader=new ClassLoader() {
						@Override
						public Class<?> findClass(String name) throws ClassNotFoundException {
						byte[] data=null;
						try {
							data =ruleInf.getSearchJavaClass();
						} catch (Exception e) {
							e.printStackTrace();
						}
							 Class<?> clazz = defineClass(name, data, 0, data.length);
							return clazz;
						}
			        	
			        };
					Class<?> algorithmClass = classLoader.loadClass(ruleInf.getSearchRuleClassNname());
					//Object algorithmObject = algorithmClass.newInstance();
					Method algorithmMethod = algorithmClass.getMethod("matching", String.class);
					ruleInf.setAlgorithmObject(algorithmClass);
					ruleInf.setAlgorithmMethod(algorithmMethod);
				}
				}
			} catch (Exception e) {
				e.printStackTrace();
				return null;
			}
			
			return ruleInfs;
		} else {
			return ruleInfs;
		}

	}
	
	
	/**
	 * 获取正则及算法id
	 * @param templateId
	 * @return
	 * @throws SQLException
	 */
	protected List<RuleMatchInf> getRuleMatchInfByTemplateId2(String templateId,ScanTask scanTask) {// 通过模版id获取正则及脱敏算法集合
		// 处理扫描算法的规则
		List<RuleMatchInf> ruleInfs = scanTemplateDm.getRuleMatchInfByTemplateId(templateId);
		// 二进制流，加载到jvm 虚拟机中
		
		String realPath = scanTask.getRealPath();
		if (ruleInfs != null && ruleInfs.size() > 0) {
			try {
				for (final RuleMatchInf ruleInf : ruleInfs) {
					if("2".equals(ruleInf.getSearchType())) {
					//自定义类加载器，动态加载扫描算法
						String SearchRuleClassNname = ruleInf.getSearchRuleClassNname();
						
						String SearchRuleClassNname1 =realPath+"/WEB-INF/classes/"+SearchRuleClassNname.replace(".", "/")+".class";
						logger.info(">>SearchRuleClassNname1=:"+SearchRuleClassNname1);

						ScanUtil.createScanRules( null,ruleInf.getSearchJavaClass(), SearchRuleClassNname1);
						
				}
				}
			} catch (Exception e) {
				e.printStackTrace();
				return null;
			}
			
			return ruleInfs;
		} else {
			return ruleInfs;
		}

	}
	
	/**
	 *  获取源目标库信息
	 * @param sourceTargetId
	 * @param sysCon
	 * @return
	 * @throws SQLException
	 */
	protected SourceTargetDef getsourceTargeDefById(String sourceTargetId,Connection sysCon){//通过模版id获取正则及脱敏算法集合
		
		return sourceTargetDefDm.selectByPrimaryKey(sourceTargetId);
	
	}
	
	
	/**
	 * 如果是全量扫描就删除扫描结果
	 * @param id
	 * @param scanWay
	 * @throws SQLException 
	 */
	protected  void delScanResultById(String id,long scanWay) throws DataAccessException{
		
		if( 1 == scanWay){//'扫描方式 1:全量；2:增量。'
			scanResultDm.deleteByTaskId(id);
		}
		
	}
	
	
	/**
	 * 数据库去扫描
	 * @param scanTask
	 * @param users
	 * @param sourceTargetDef
	 * @return
	 */
	protected RetMsg goDBScan(ScanTask scanTask,Users users,SourceTargetDef sourceTargetDef,ThreadPool scanThreadPool,String realPath){
			//Map<String,Object> retMap = new HashMap<String,Object>();
			RetMsg retMsg = new RetMsg();
		    Map<String,String> comMap = new HashMap<String,String>();
			ConnectionBroker conBro = new ConnectionBroker();
			Connection sourceConn =null;
			String templateId = scanTask.getTemplateId();
			long scanCount = scanTask.getScanCount();
			int scanNumber = scanTask.getScanNumber();
			int scanRate = scanTask.getScanRate();
			String scanTaskId = scanTask.getScanTaskId();
			String userId = users.getUserId();
			String sourceTargetId = scanTask.getSourceTargetId();
			String dbType = sourceTargetDef.getDataBase();
			int scanWay = scanTask.getScanWay();
			int businessType = scanTask.getBusinessType();//扫描业务类型:1通过数据扫描;2通过列名全匹配扫描;3通过列名模糊匹配扫描
			String YUNNANMOBILE =  ParamUtil.getParamValue("YUNNANMOBILE");
			String EXAMINECOUNT =  ParamUtil.getParamValue("EXAMINECOUNT");
			
			String YUNNANMOBILECHECKHIVEVIEW =  ParamUtil.getParamValue("YUNNANMOBILECHECKHIVEVIEW");
			Parameter parameter = new Parameter();
			
			if(null!=EXAMINECOUNT && !EXAMINECOUNT.equals("")){
				parameter.setExamineCount(EXAMINECOUNT.trim().equalsIgnoreCase("Y")?true:false);
			}else{
				//parameter.setExamineCount(true);
			}
			
			if(null!=YUNNANMOBILECHECKHIVEVIEW && !YUNNANMOBILECHECKHIVEVIEW.equals("")){
				parameter.setCheckHiveView(YUNNANMOBILECHECKHIVEVIEW.trim().equalsIgnoreCase("Y")?true:false);
			}else{
			//	parameter.setCheckHiveView(true);
			}
			
			//云南移动表
			//YUNNANMOBILE = "Y";
			try {
				sourceConn = conBro.makeConnection(sourceTargetId,"");
			} catch (Exception e2) {
				logger.error(dbType+"_retCode=9999;retMessage=获取源数据库连接失败:"+e2.getMessage());
				retMsg.setRetCode("9999");
				retMsg.setRetMessage("获取源数据库连接失败："+e2.getMessage());
				return retMsg;
			}
			
			comMap.put("scanTaskId",scanTaskId);
			comMap.put("create_by",userId);
			
			String ownerss = scanTask.getTabowners();
			
			//System.out.println("ownerss==:["+ownerss+"]");
			logger.info(scanTask.getScanTaskName()+"__ownerss==:["+ownerss+"]");
			String[] owners = ownerss.split(",");
			List eleList =null;
			
			/*try{
				eleList = getRuleMatchInfByTemplateId(templateId);//获取模板信息
			}catch(Exception e){
				logger.error(dbType+"_retCode=9999;retMessage=获取模板信息失败:"+e.getMessage());
				scanUtil.insertScanErrorInf(scanTask.getScanTaskId(),"获取模板信息失败", e.getMessage(), "DB", userId);
				retMsg.setRetCode("9999");
				retMsg.setRetMessage("获取模板信息失败:"+e.getMessage());
				return retMsg;
			}*/
			
			try{
				  
				if(businessType==2||"2".equals(businessType)||businessType==3||"3".equals(businessType)){//2.通过列名扫描3.通过列名模糊匹配扫描
					return scanByColumnName( YUNNANMOBILE, scanTask, users,sourceTargetDef, scanThreadPool, sourceConn,
							 dbType, comMap, userId, scanWay, retMsg, scanTaskId,templateId , eleList, businessType, owners);
				}else if(businessType==7||"7".equals(businessType)){// 7.通过字段注释信息扫描
					return scanColumComment( eleList, templateId, dbType, scanTask, retMsg,comMap, scanWay, userId, 
							scanTaskId, businessType, owners,sourceConn, scanThreadPool);
					//-------------
				}else {//1.通过数据扫描
					if("MongoDB".equals(dbType)) {
						
						return scanMongoDBByCount( eleList, templateId, dbType, scanTask, retMsg,userId, scanTaskId, owners, (MongoDbConnection)sourceConn,
								 YUNNANMOBILE,scanNumber, scanRate, sourceTargetId, scanWay,  scanThreadPool,scanCount, parameter);
							
					}else if("HBASE".equals(dbType)) {
						
						return scanHbaseByCount( eleList, templateId, dbType, scanTask, retMsg,userId, scanTaskId, owners, (HbaseConnection)sourceConn,
								 YUNNANMOBILE,scanNumber, scanRate, sourceTargetId, scanWay,  scanThreadPool,scanCount, parameter);
							
					}else {
						return scanByCount( eleList, templateId, dbType, scanTask, retMsg,userId, scanTaskId, owners, sourceConn,
								 YUNNANMOBILE,scanNumber, scanRate, sourceTargetId, scanWay,  scanThreadPool,scanCount, parameter,realPath);
							
					}
						
					 //------------
				}
			}catch(Exception e){
				retMsg.setRetCode("9999");
				retMsg.setRetMessage("扫描异常:"+e.getMessage());
				return retMsg;
			}finally{

				try {
					sourceConn.close();
				} catch (SQLException e) {
					logger.error("数据连接关闭异常::"+e.getMessage());
					e.printStackTrace();
				}
			
			}
			
	}
	
	
	/**
	 * hive 按列扫描
	 * @param scanTask
	 * @param sourceTargetDef
	 * @param scanThreadPool
	 * @param sourceConn 
	 * @param comMap 
	 * @param userId 
	 * @return
	 */
	private RetMsg hiveColumnByColumnName(ScanTask scanTask,
			SourceTargetDef sourceTargetDef, ThreadPool scanThreadPool, 
			Connection sourceConn, Map<String, String> comMap, String userId) {
		List eleList =null;
		RetMsg retMsg = new RetMsg();
		//获取要扫描的用户
		String ownerss = scanTask.getTabowners();
		logger.info(scanTask.getScanTaskName()+"__ownerss==:["+ownerss+"]");
		String[] owners = ownerss.split(",");
		String templateId = scanTask.getTemplateId();
		Integer scanWay = scanTask.getScanWay();
		String scanTaskId = scanTask.getScanTaskId();
		Integer businessType = scanTask.getBusinessType();
		
		ConnectionBroker conBro = new ConnectionBroker();
		Connection newSourceConn = null;
		try {
			//comMap定义1
			comMap.put("SCAN_WAY",String.valueOf(scanWay));
			retMsg = readyScanColumn(scanTask, userId, scanTaskId, templateId, scanTask.getScanWay(), retMsg, "DB");
			eleList = retMsg.getEleList();
			String queryColumnSQL = null;
		
			String querySql = null;
			Helper helper = new Helper();
			int elel = eleList.size();
			if(null==owners || owners.length<=0){
				logger.error("Hive_retCode=7996;retMessage=表用户为空！！");
				
				retMsg.setRetCode("7996");
				retMsg.setRetMessage("表用户为空!");
				return retMsg;
			}
		
			String owner = "";
			Map eleMap = null;
			List<LinkedHashMap<String, String>> matchingMapList = null;
			LinkedHashMap<String, String> matchingMap = null; 
			String COLUMN_NAME = "";
			int ownersl = owners.length;
			
			ScanResultsMapper srm = (ScanResultsMapper) SpringUtil.getBean("scanResultsMapper");
			List<ScanResults> scanResults= srm.getScanResultsByScanId(scanTaskId);
			
			HiveScanUtil hiveScanUtil = new HiveScanUtil();
			
			TableVo  tableVo = null;
			
			for(int i=0;i<ownersl;i++){//遍历表用户
				owner = owners[i];
				try{
					newSourceConn = conBro.makeConnection(sourceTargetDef.getSourceTargetId(),"");
					
					tableVo = hiveScanUtil.getHiveTabs( owner,  sourceConn, 
							  scanTask);
					
					logger.info(scanTask.getScanTaskName()+"_获取扫描表成功!");
					
					for(int j=0;j<elel;j++){
						//----------------start--------
						try{
							eleMap = (Map)eleList.get(j);
							//comMap定义2
							comMap.put("ELEMENT_ID", eleMap.get("elementId").toString());
							comMap.put("SECURITY_RULE_ID", eleMap.get("securityRuleId").toString());
							//获取源表需扫描的列名
							
							try{
								
								matchingMapList = hiveScanUtil.matchColumnHive(tableVo,owner,businessType,eleMap.get("columnName").toString(),scanTask,sourceTargetDef.getSourceTargetId(),newSourceConn);
							}catch(Exception e){
								e.printStackTrace();
								scanUtil.insertScanErrorInf(scanTaskId, querySql, e.getMessage(), "DB", userId);
								logger.error("Hive获取"+owner+"用户下的所有匹配字符列名异常:"+e.getMessage());
								retMsg.setRetCode("7971");
								retMsg.setRetMessage("Hive获取"+owner+"用户下的所有匹配字符列名异常SQL:["+querySql+"]信息:"+e.getMessage());
								return retMsg;
							}
							
							if(matchingMapList==null||matchingMapList.size()==0){
								retMsg.setRetCode("0000");
								retMsg.setRetMessage("Hive获取"+owner+"用户下的所有匹配字符列名信息为空!");
								continue;
							}
							List<String> tables = new ArrayList<String>();
							if("2".equalsIgnoreCase(scanTask.getAttribute1())||
									"3".equalsIgnoreCase(scanTask.getAttribute1())){//按表扫描或按文件扫描
								//查询当前任务的当前用户下所有表名
								//针对HIVE数据库
								tables = scanTaskTablesMapper.getDistinctTabsByOwnersAndScanTaskId(scanTask.getScanTaskId(),owner);
							}
							
							//-------------------------按列开始----------------------------------------------------------
							
							
							
							int matchingMapListl= matchingMapList.size();
							l:
							for(int m=0;m<matchingMapListl;m++){
								matchingMap = (LinkedHashMap)matchingMapList.get(m);
								if(matchingMap.get("COLUMN_NAME")==null||"".equals(matchingMap.get("COLUMN_NAME"))){
									COLUMN_NAME = matchingMap.get("column_name").toString()+"ǎ$MATCHINGCOLUMN";
								}else{
									COLUMN_NAME = matchingMap.get("COLUMN_NAME").toString()+"ǎ$MATCHINGCOLUMN";
								}
								
								logger.debug("str==:"+COLUMN_NAME);
								try{
									String TABLE_NAME =null;
									if(matchingMap.get("TABLE_NAME")==null||"".equals(matchingMap.get("TABLE_NAME"))){
										TABLE_NAME = matchingMap.get("table_name").toString();
									}else{
										TABLE_NAME = matchingMap.get("TABLE_NAME").toString();
									}
									if("2".equalsIgnoreCase(scanTask.getAttribute1())||
											"3".equalsIgnoreCase(scanTask.getAttribute1())){//按表扫描或按文件扫描
										if(!tables.contains(TABLE_NAME)){
											continue;
										}
									}
									// zxs add 2017-3-2
									if(scanTask.getScanWay()==2){//1全量;2增量
										
										if(null != scanResults && scanResults.size()>0){
											for(ScanResults scanResult:scanResults){
												//System.out.println(scanResult.getColumnName()+"$MATCHINGCOLUMN");
												if(scanResult.getTableOwner().equals(owner)&&scanResult.getTableName().equals(TABLE_NAME)&&(scanResult.getColumnName()+"ǎ$MATCHINGCOLUMN").equals(COLUMN_NAME)){
													continue l;
													
												}else{
													continue;
												}
												
											}
											scanUtil.insertResult(comMap,owner,TABLE_NAME,COLUMN_NAME);
										}else{
											scanUtil.insertResult(comMap,owner,TABLE_NAME,COLUMN_NAME);
										}
									}else{
										scanUtil.insertResult(comMap,owner,TABLE_NAME,COLUMN_NAME);
									}
									// zxs add end 2017-3-2
									
								}catch(Exception e){
									e.printStackTrace();
									scanUtil.insertScanErrorInf(scanTaskId,"扫描结果入库", e.getMessage(), "DB",userId);
									logger.error("Hive扫描结果入库异常：："+e.getMessage());
									continue;
								}
							}
							
							//--------------------------按列结束----------------------------------------------------------
							
						}catch(Exception e){
							scanUtil.insertScanErrorInf(scanTaskId,"用户"+owner+"查询匹配字符"+eleMap.get("columnName").toString().trim()+"列名查询失败", e.getMessage(), "DB",userId);
							logger.error("Hive用户"+owner+"查询匹配字符"+eleMap.get("columnName").toString().trim()+"列名查询失败"+e.getMessage());
							continue;
						}
						
					}
					
					
				}catch(SQLException e){
					logger.error("Hive获取表名异常!;retMessage="+e.getMessage());
					e.printStackTrace();
					
				}finally{
					newSourceConn.close();
				}
				
				
				
				
				
				
				
			}
		
			while(true){
				logger.debug("<"+scanTask.getScanTaskName()+"> check is over ");
				
				if(scanThreadPool.taskQueue.isEmpty() || scanThreadPool.IS_POOL_STOP){
					scanThreadPool.pausableThreadPool.shutdown();
					if(scanThreadPool.pausableThreadPool.isTerminated()){
						ScanTaskManager.scanTaskMap.remove(scanTask.getScanTaskId());//清除掉当前扫描任务的线程池
						break;
					}
				} 
				
				try {
					Thread.sleep(1000);
				} catch (InterruptedException e) {
					e.printStackTrace();
				}
			}
		
			logger.info("Hive_retCode=0000;retMessage=扫描完成");
			
			retMsg.setRetCode("0000");
			retMsg.setRetMessage("扫描完成!");
			
			return retMsg;
		
		}catch (Exception e1) {
			// TODO Auto-generated catch block
		   scanUtil.insertScanErrorInf(scanTaskId,"扫描任务失败", e1.getMessage(), "DB",userId);
		   logger.error("Hive_retCode=7994;retMessage=数据库扫描任务失败:"+e1.getMessage());
			
		   retMsg.setRetCode("7994");
		   retMsg.setRetMessage("数据库扫描任务失败:"+e1.getMessage());
			
			return retMsg;
		}finally{

		}
	}

	/**
	 * 扫描前准备--是否清除扫描结果
	 * @param scanTask
	 * @param userId
	 * @param scanTaskId
	 * @param templateId
	 * @param scanWay  '扫描方式 1:全量；2:增量。'
	 * @param retMap    retCode    retMessage
	 * @param scanTag    DB   FILE
	 * @return
	 */
	protected RetMsg readyScanColumn(ScanTask scanTask,String userId,String scanTaskId,String templateId,long scanWay,RetMsg retMsg,String scanTag){
		List scrList =null;
		
		scrList =  getScanedColumnAndElementId(scanTaskId);
		
		if(scrList.size()<=0||scrList==null){
			retMsg.setRetCode("7996");
			retMsg.setRetMessage("获取列名匹配字符串和算法信息为空");
			return retMsg;
		}	
		
		
		if( 1 == scanWay){//'扫描方式 1:全量；2:增量。'
			try {
				delScanResultById(scanTaskId,scanWay);
			} catch (DataAccessException e) {
				// TODO Auto-generated catch block
				logger.error(scanTag+"_retCode=7993;retMessage=全量扫描清除扫描结果失败:"+e.getMessage());
				scanUtil.insertScanErrorInf(scanTaskId,"全量扫描清除扫描结果失败:", e.getMessage(), scanTag, userId);
				
				retMsg.setRetCode("7993");
				retMsg.setRetMessage("全量扫描清除扫描结果失败:"+e.getMessage());
				
				return retMsg;
			}
		}else{
			retMsg.setRetCode("0000");
			//retMsg.setRetMessage("扫描方式请选择为全量扫描");
			
			//return retMsg;
		}
		logger.info(scanTag+"_retCode=0000;retMessage=扫描准备成功");
		
		
		retMsg.setRetCode("0000");
		retMsg.setRetMessage("扫描准备成功");
		retMsg.setEleList(scrList);
		
		return retMsg;
		
	}
	/**
	 * 扫描前准备
	 * @param scanTask  
	 * @param sysConn
	 * @param userId
	 * @param scanTaskId
	 * @param templateId
	 * @param scanWay  '扫描方式 1:全量；2:增量。'
	 * @param retMap    retCode    retMessage
	 * @param scanTag    DB   FILE
	 * @return
	 */
	protected RetMsg readyScan(ScanTask scanTask,String userId,String scanTaskId,String templateId,long scanWay,RetMsg retMsg,String scanTag){
		List<RuleMatchInf> eleList =null;
		
			eleList = getRuleMatchInfByTemplateId2(templateId,scanTask);
			
			if(null==eleList || eleList.size()<=0){
				logger.error(scanTag+"_retCode=9995;retMessage=算法为空");
				
				retMsg.setRetCode("9995");
				retMsg.setRetMessage("算法为空");
				return retMsg;
			}
			
		if( 1 == scanWay){//'扫描方式 1:全量；2:增量。'
			try {
				delScanResultById(scanTaskId,scanWay);
			} catch (DataAccessException e) {
				// TODO Auto-generated catch block
				logger.error(scanTag+"_retCode=9993;retMessage=全量扫描清除扫描结果失败:"+e.getMessage());
				scanUtil.insertScanErrorInf(scanTaskId,"全量扫描清除扫描结果失败:", e.getMessage(), scanTag, userId);
				
				retMsg.setRetCode("9993");
				retMsg.setRetMessage("全量扫描清除扫描结果失败:"+e.getMessage());
				
				return retMsg;
			}
		}
		logger.info(scanTag+"_retCode=0000;retMessage=扫描准备成功");
		
		
		retMsg.setRetCode("0000");
		retMsg.setRetMessage("扫描准备成功");
		retMsg.setEleList(eleList);
		
		return retMsg;
		
	}
	
	
	/**
	 * 去扫描
	 * @param scanTask
	 * @param users
	 * @param sourceTargetDef
	 * @param mediaType  DB数据库  FILE文件
	 * @return
	 */
	protected RetMsg gotoScan(ScanTask scanTask,Users users,SourceTargetDef sourceTargetDef,String mediaType,ThreadPool scanThreadPool){
		
		String realPath = scanTask.getRealPath();
//		 SUM_TOTAL            int comment '总的数量【表数量或文件数量】',
//		   COMPLETE_TOTAL       int comment '完成的数量【表数量或文件数量】',
		//查询任务是否正在执行中,执行中则跳过
		/*scanTask.setStartDate(new Date());
		scanTask.setStatus(1);
		scanTask.setSumTotal(1);
		scanTask.setCompleteTotal(0);
		scanTask.setRetmessage(" ");
		scanTaskDm.updateByPrimaryKeySelective(scanTask);*/
		scanTaskDm.updateNullScanTaskEndDate(scanTask.getScanTaskId());
		
		RetMsg retMsg = new RetMsg();
		
		int businessType = scanTask.getBusinessType();//扫描业务类型:1通过数据扫描;2通过列名全匹配扫描;3通过列名模糊匹配扫描;4全表扫描;5全表匹配;6部分数据匹配率
		
		if((mediaType.equals("FILE")||mediaType.equals("HDFS"))&&(businessType==2||businessType==3)){//文件
			retMsg.setRetCode("9999");
			retMsg.setRetMessage("不支持文件列名扫描");
//			return retMsg;
		}else if((mediaType.equals("FILE")||mediaType.equals("HDFS"))&&(businessType==4||businessType==5)){//文件
			retMsg.setRetCode("9999");
			retMsg.setRetMessage("不支持文件全表扫描");
//			return retMsg;
		}else if(mediaType.equals("FILE")&&businessType!=2&&businessType!=3){
			retMsg = goFileScan(scanTask,users,sourceTargetDef,scanThreadPool);	
		}else if(mediaType.equals("HDFS")&&businessType!=2&&businessType!=3){
			retMsg = goHDFSScan(scanTask,users,sourceTargetDef,scanThreadPool);	
		}else if(mediaType.equals("DB")){//数据库
			retMsg = goDBScan(scanTask,users,sourceTargetDef,scanThreadPool,realPath);
		}
		
	//	CREATETARGETTB
		 String retCode = retMsg.getRetCode();
		 String retMessage = retMsg.getRetMessage();
		//状态：0初始化；1执行中；2失败；3成功；4暂停；5停止；6禁用,9完成 
		 if(retCode.equals("0000") || retCode.equals("0001")){
			 scanTask.setStatus(3);
		 }else{
			 scanTask.setStatus(2);
		 }
		 scanTask.setEndDate(new Date());
		 scanTask.setLastUpdateDate(new Date());
		 scanTask.setLastUpdatedBy(users.getUserId());
		 scanTask.setRetmessage(StringUtils.getRetMessage(retMessage, 300));
		 scanTask.setCompleteTotal(scanTask.getSumTotal());
			 
		 scanTaskDm.updateByPrimaryKeySelective(scanTask);
		 
		ScanTaskMapper tm = (ScanTaskMapper)SpringUtil.getBean("scanTaskMapper");
		//====更新操作日志============
		try {
			ScanTask ts = tm.selectByPrimaryKey(scanTask.getScanTaskId());
			TaskHis th = TaskHisUtil.scanTaskTotaskHis(ts);
			th.setId(ts.getScanTaskHisId());
			th.setStatus(scanTask.getStatus());
			th.setSumTotal(scanTask.getSumTotal());
			th.setCompleteTotal(scanTask.getCompleteTotal());
			TaskHisUtil.update(th);
			
		} catch (Exception e) {
			e.printStackTrace();
			logger.info("<"+scanTask.getScanTaskName()+"> 插入表任务操作日志失败");
		}
		//=========end============
			
		try {//排出不脱敏列
			if(mediaType.equals("DB")){
				
				plugin.util.Helper helper = new plugin.util.Helper();
				helper.updateScanstatus(scanTask);
			}
		} catch (Exception e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
		 return retMsg;
	}
	
	
	protected RetMsg gotoFileScan(ScanTask scanTask,Users users,SourceTargetDef sourceTargetDef,ThreadPool scanThreadPool){
		
		RetMsg retMsg = goFileScan(scanTask,users,sourceTargetDef,scanThreadPool);
		 
		 String retCode = retMsg.getRetCode();
		 String retMessage = retMsg.getRetMessage();
		//状态：0初始化；1执行中；2失败；3成功；4暂停；5停止；6禁用
		 if(retCode.equals("0000") || retCode.equals("0001")){
			 scanTask.setStatus(3);
		 }else{
			 scanTask.setStatus(2);
		 }
		 scanTask.setLastUpdateDate(new Date());
		 scanTask.setLastUpdatedBy(users.getUserId());
		 scanTask.setRetmessage(StringUtils.getRetMessage(retMessage,300));
		 
		 scanTaskDm.updateByPrimaryKey(scanTask);
		 
		 return retMsg;
	}
	
	/**
	 * 去扫描文件
	 * @param scanTask
	 * @param users
	 * @param sourceTargetDef
	 * @return
	 */
	protected RetMsg goHDFSScan(ScanTask scanTask,Users users,SourceTargetDef sourceTargetDef,ThreadPool scanThreadPool){
		RetMsg retMsg = new RetMsg();
		
		String templateId = scanTask.getTemplateId();//模版id
		long scanCount = scanTask.getScanCount();//扫描数量
		int scanNumber = scanTask.getScanNumber();//匹配数
		int scanRate = scanTask.getScanRate();//匹配率
		String  scanTaskId = scanTask.getScanTaskId();//扫描任务ID
		int  scanWay = scanTask.getScanWay();//扫描任务ID
		//按用户扫描 1 按表扫描2 按导入信息扫描3
		String imp_type = scanTask.getAttribute1();
		//文件目录
		String filePath = StringUtils.getNewFilePath(sourceTargetDef.getFilePath());
		//
		//hdfs地址  eg:"hdfs://172.16.1.223:8020/tmp/"
		String hdfsPath="hdfs://"+sourceTargetDef.getIpAddress()+":"+sourceTargetDef.getPortNumber()+filePath;
		//文件字符集
		String strFileCharacter = sourceTargetDef.getFileCharset();
		//文件分隔符
		String splitTag =sourceTargetDef.getFileSeparator();
		//用户
		String dbUser =sourceTargetDef.getDatabaseUser();
		//FILE_HEADER Y:有头文件，N无头文件有列名，T无头文件无列名
		String fileHeader = sourceTargetDef.getFileHeader();
		//FILE_SUFFIX   文件后缀
		String fileSuffix = sourceTargetDef.getFileSuffix();
		
		String ha=sourceTargetDef.getUrl();
		
		//String fileHeader = "Y";//FILE_HEADER Y:有头文件，N无头文件有列名，T无头文件无列名
		//String fileSuffix = " ";//FILE_SUFFIX   文件后缀  
		
	//  int scan_way  = 1;//'扫描方式 1:全量；2:增量。',
		//  int scan_type = 1;//'扫描类型：1:数据库；2:文件',
		
		 Map<String,String> comMap = new HashMap<String,String>();

		 //  FileUtils fileUtils = new FileUtils();
		   
		   logger.info(String.format("[%s]HDFS文件扫描任务开始",scanTask.getScanTaskName()));
		   String userId = null;
			try{
			
			 userId = users.getUserId();
			
			comMap.put("scanTaskId", scanTaskId);
			
			comMap.put("create_by",userId);
			List eleList = null;
			//扫描准备工作：获取正则list于判断是否全量清除结果表
			retMsg = readyScan(scanTask, userId, scanTaskId, templateId, scanTask.getScanWay(), retMsg, "FILE");
			if("0000".equals(retMsg.getRetCode())){
				eleList = retMsg.getEleList();
			}else{
				logger.error("FILE_retCode="+retMsg.getRetCode()+";retMessage="+retMsg.getRetMessage());
				scanUtil.insertScanErrorInf(scanTaskId,"扫描准备异常", retMsg.getRetMessage(), "FILE", userId);
				return retMsg;
			}
			
			List sourceDataList = null;//源数据list
			String eleName = "";//正则表达式
			String rule_id = "";//算法ID
			String element_id = "";//正则表达式ID
			
			String owner = filePath;
			
			//-------------------------------------------------------
			List<String> tabs = null;
			try {
				//获取文件目录下的所有文件名.
				tabs = HDFSUtils.listFiles(dbUser,hdfsPath,fileHeader,fileSuffix,sourceTargetDef.getUrl());
			} catch (Exception e) {
				logger.error("HDFS获取文件异常:");
				e.printStackTrace();
				scanUtil.insertScanErrorInf(scanTaskId,"文件目录："+hdfsPath, e.getMessage(), "HDFS", userId);
				retMsg.setRetCode("9986");
				retMsg.setRetMessage("HDFS获取文件异常:"+e.getMessage());
				
				return retMsg;
			}
			
			if(null==tabs || tabs.size()<=0){
				logger.info("HDFS_retCode=0000;retMessage=文件数量为0");
				retMsg.setRetCode("0001");
				retMsg.setRetMessage("文件数量为0");
				return retMsg;
			}

			int tab_size = tabs.size();
			if(tab_size==0){
				logger.error("无扫描文件，请检查路径或文件源配置是否正确！");
			}
			long error_sourceData_size=0;//获取文件数据异常的文件数
			long error_scan_size=0;//扫描异常的文件数列数
			long error_result_size=0;//扫描结果记录异常的文件数
			long success_result_size=0;//扫描结果记录成功的文件数
			
				for(int n=0;n<tab_size;n++){
					//==================
					HDFSScanThread hdfsScanThread= new HDFSScanThread(n,tabs.get(n),scanCount,strFileCharacter,splitTag,fileHeader,fileSuffix,
							eleList,scanTaskId,owner,scanNumber,scanRate,userId,scanWay,scanThreadPool,scanTask.getBusinessType(),dbUser,ha
					);
					scanThreadPool.addExecuteTask(hdfsScanThread);
				}
			
			
			
			while(true){
				logger.debug("<"+scanTask.getScanTaskName()+"> check is over ");
				
				if(scanThreadPool.taskQueue.isEmpty() || scanThreadPool.IS_POOL_STOP){
					scanThreadPool.pausableThreadPool.shutdown();
					if(scanThreadPool.pausableThreadPool.isTerminated()){
						ScanTaskManager.scanTaskMap.remove(scanTask.getScanTaskId());//清除掉当前扫描任务的线程池
						break;
						
					}
				} 
				
				try {
					Thread.sleep(1000);
				} catch (InterruptedException e) {
					e.printStackTrace();
				}
			}
			
			logger.info("文件总数=："+tab_size+
					"|获取文件数据异常的文件数error_sourceData_size=:"+error_sourceData_size+
					"|扫描异常的文件数error_scan_size=:"+error_scan_size+
					"|扫描结果记录异常的文件数error_result_size=:"+error_result_size+
					"|扫描结果记录成功的文件数success_result_size=:"+success_result_size);
			
			
				if(error_sourceData_size==tab_size){//如果获取文件数据异常的文件数==全部的文件数 算扫描失败；否则算扫描成功！
					logger.error("FILE_retCode=9985;retMessage=FILE所有的文件均获取文件数据异常");
					
					retMsg.setRetCode("9985");
					retMsg.setRetMessage("所有的文件均获取文件数据异常");
					
					return retMsg;
				}
			
			}catch(Exception e){
				logger.error("FILE_retCode=9999;retMessage="+e.getMessage());
				scanUtil.insertScanErrorInf(scanTaskId,"FILE文件扫描异常", e.getMessage(), "FILE", userId);
				
				retMsg.setRetCode("9999");
				retMsg.setRetMessage("FILE文件扫描异常:"+e.getMessage());
				
				return retMsg;
				
			}finally{
				scanThreadPool.destroyPool();
			}
		   
			logger.info("FILE_retCode=0000;retMessage=文件扫描成功");
			
			retMsg.setRetCode("0000");
			retMsg.setRetMessage( "文件扫描成功");
			
			return retMsg;
	}
	/**
	 * 去扫描文件
	 * @param scanTask
	 * @param users
	 * @param sourceTargetDef
	 * @return
	 */
	protected RetMsg goFileScan(ScanTask scanTask,Users users,SourceTargetDef sourceTargetDef,ThreadPool scanThreadPool){
		RetMsg retMsg = new RetMsg();
		
		String templateId = scanTask.getTemplateId();//模版id
		long scanCount = scanTask.getScanCount();//扫描数量
		int scanNumber = scanTask.getScanNumber();//匹配数
		int scanRate = scanTask.getScanRate();//匹配率
		String  scanTaskId = scanTask.getScanTaskId();//扫描任务ID
		int  scanWay = scanTask.getScanWay();//扫描任务ID
		
		String imp_type = scanTask.getAttribute1();//按用户扫描 1 按表扫描2 按导入信息扫描3
		//-------------------------------------------------------------
		String filePath = StringUtils.getNewFilePath(sourceTargetDef.getFilePath());//文件目录
		String strFileCharacter = sourceTargetDef.getFileCharset();//文件字符集
		String splitTag =sourceTargetDef.getFileSeparator();//文件分隔符
		
		logger.debug(">>splitTag==:"+splitTag);
		String fileHeader = sourceTargetDef.getFileHeader();//FILE_HEADER Y:有头文件，N无头文件有列名，T无头文件无列名
		String fileSuffix = sourceTargetDef.getFileSuffix();//FILE_SUFFIX   文件后缀
		
		//String fileHeader = "Y";//FILE_HEADER Y:有头文件，N无头文件有列名，T无头文件无列名
		//String fileSuffix = " ";//FILE_SUFFIX   文件后缀  
		
	//  int scan_way  = 1;//'扫描方式 1:全量；2:增量。',
		//  int scan_type = 1;//'扫描类型：1:数据库；2:文件',
		
		   Map<String,String> comMap = new HashMap<String,String>();

		 //  FileUtils fileUtils = new FileUtils();
		   
		   logger.info("FILE文件扫描任务开始：：");
		   String userId = null;
			List<String> tabs = null;
			String owner = filePath;
			try{
			
			 userId = users.getUserId();
			
			comMap.put("scanTaskId", scanTaskId);
			
			comMap.put("create_by",userId);
			List<RuleMatchInf> eleList = null;
			//扫描准备工作：获取正则list于判断是否全量清除结果表
			retMsg = readyScan(scanTask, userId, scanTaskId, templateId, scanTask.getScanWay(), retMsg, "FILE");
			if("0000".equals(retMsg.getRetCode())){
				eleList = retMsg.getEleList();
			}else{
				logger.error("FILE_retCode="+retMsg.getRetCode()+";retMessage="+retMsg.getRetMessage());
				scanUtil.insertScanErrorInf(scanTaskId,"扫描准备异常", retMsg.getRetMessage(), "FILE", userId);
				return retMsg;
			}
			
			List sourceDataList = null;//源数据list
			String eleName = "";//正则表达式
			String rule_id = "";//算法ID
			String element_id = "";//正则表达式ID
			
			
			//-------------------------------------------------------
	
			
			ScanTaskErrorInfMapper	errorMapper= (ScanTaskErrorInfMapper) SpringUtil.getBean("scanTaskErrorInfMapper");
			errorMapper.deleteByScanTaskId(scanTask.getScanTaskId());
			
			// 压缩文件从表中获取需要脱敏的文件
			if("C".equals(sourceTargetDef.getFileHeader())) {
				try{
					
				Map<String,String> fileMap = null;
				try {
					//若是增量扫描 ，只扫描文件有.ok  没有.scan.mask的文件 1、全量 2、增量
					fileMap = FileUtils.getTarScanFiles(scanTask,sourceTargetDef, filePath,fileHeader,fileSuffix);
				} catch (Exception e) {
					e.printStackTrace();
					logger.error("FILE_retCode=9999;retMessage=FILE获取文件异常:",e);
					logger.error("filePath=:"+filePath+"|fileHeader=:"+fileHeader+"|fileSuffix=:"+fileSuffix+"|scanTaskId=:"+scanTaskId);
					scanUtil.insertScanErrorInf(scanTaskId,"文件目录："+filePath, e.getMessage(), "FILE", userId);
					retMsg.setRetCode("9999");
					retMsg.setRetMessage("FILE获取文件异常:"+e.getMessage());
					return retMsg;
				}
				
				if(null==fileMap || fileMap.size()<=0){
					logger.info("FILE_retCode=0000;retMessage=文件数量为0");
					retMsg.setRetCode("0001");
					retMsg.setRetMessage("文件数量为0");
					return retMsg;
				}

				int fileMapSize = fileMap.size();
				
				long error_sourceData_size=0;//获取文件数据异常的文件数
				long error_scan_size=0;//扫描异常的文件数列数
				long error_result_size=0;//扫描结果记录异常的文件数
				//long success_result_size=0;//扫描结果记录成功的文件数
				
				int index=0;

				for(Map.Entry<String, String> entry:fileMap.entrySet()) {
					FileScanThread fileScanThread= new FileScanThread(index++,entry.getKey(),scanCount,strFileCharacter,entry.getValue(),fileHeader,fileSuffix,
							eleList,scanTaskId,owner,scanNumber,scanRate,userId,scanWay,scanThreadPool,scanTask.getBusinessType(),scanTask
					
					);
					scanThreadPool.addExecuteTask(fileScanThread);
				}
			
		
				while(true){
					logger.debug("<"+scanTask.getScanTaskName()+"> check is over ");
					
					if(scanThreadPool.taskQueue.isEmpty() || scanThreadPool.IS_POOL_STOP){
						scanThreadPool.pausableThreadPool.shutdown();
						if(scanThreadPool.pausableThreadPool.isTerminated()){
							ScanTaskManager.scanTaskMap.remove(scanTask.getScanTaskId());//清除掉当前扫描任务的线程池
							break;
							
						}
					} 
					
					try {
						Thread.sleep(1000);
					} catch (InterruptedException e) {
						e.printStackTrace();
					}
				}
				List<ScanTaskErrorInf>  errorInfs=errorMapper.getScanErrorInfByScanTaskId(scanTask.getScanTaskId());
				error_scan_size=errorInfs.size();
				logger.info("文件总数=："+fileMapSize+
						"|获取文件数据异常的文件数error_sourceData_size=:"+error_sourceData_size+
						"|扫描异常的文件数error_scan_size=:"+error_scan_size+
						"|扫描结果记录异常的文件数error_result_size=:"+error_result_size);
				
				
					if(error_sourceData_size==fileMapSize){//如果获取文件数据异常的文件数==全部的文件数 算扫描失败；否则算扫描成功！
						logger.error("FILE_retCode=9985;retMessage=FILE所有的文件均获取文件数据异常");
						
						retMsg.setRetCode("9985");
						retMsg.setRetMessage("所有的文件均获取文件数据异常");
						logger.error("所有的文件均获取文件数据异常");
						return retMsg;
					}else if(error_scan_size>0) {
						String retMessage="";
					   for(ScanTaskErrorInf errInfo:errorInfs){
						   retMessage+= errInfo.getExceptioninf()+ "  ";
					   }
						retMsg.setRetCode("9987");
						retMsg.setRetMessage("异常信息："+retMessage);
						logger.error("异常信息："+retMessage);
						
						return retMsg;
					}
				
				}catch(Exception e){
					logger.error("FILE_retCode=9999;retMessage="+e.getMessage());
					scanUtil.insertScanErrorInf(scanTaskId,"FILE文件扫描异常", e.getMessage(), "FILE", userId);
					
					retMsg.setRetCode("9999");
					retMsg.setRetMessage("FILE文件扫描异常:"+e.getMessage());
					
					return retMsg;
					
				}
			   
				logger.info("FILE_retCode=0000;retMessage=文件扫描成功");
				
				retMsg.setRetCode("0000");
				retMsg.setRetMessage( "文件扫描成功");
				
				return retMsg;
			}
			try {
				//获取文件目录下的所有文件名.
				tabs = FileUtils.getfileNameListByPath(filePath,fileHeader,fileSuffix);
				//tabs = DBUtils.queryListString(querySql.toString().replace("$owner",owner), sourceConn);
			} catch (Exception e) {
				// TODO Auto-generated catch block
				logger.error("FILE_retCode=9986;retMessage=FILE获取文件异常:"+e.getMessage());
				scanUtil.insertScanErrorInf(scanTaskId,"文件目录："+filePath, e.getMessage(), "FILE", userId);
				
				retMsg.setRetCode("9986");
				retMsg.setRetMessage("FILE获取文件异常:"+e.getMessage());
				
				return retMsg;
			}
			
			if(null==tabs || tabs.size()<=0){
				logger.info("FILE_retCode=0000;retMessage=文件数量为0");
				retMsg.setRetCode("0001");
				retMsg.setRetMessage("文件数量为0");
				return retMsg;
			}

			int tab_size = tabs.size();
			if(tab_size==0){
				logger.error("无扫描文件，请检查路径或文件源配置是否正确！");
			}
			long error_sourceData_size=0;//获取文件数据异常的文件数
			long error_scan_size=0;//扫描异常的文件数列数
			long error_result_size=0;//扫描结果记录异常的文件数
			long success_result_size=0;//扫描结果记录成功的文件数
			
			if("3".equals(imp_type) && fileSuffix.equalsIgnoreCase(".xml")){
				
				List<ScanTaskTables> scanTaskTableList = scanTaskTablesMapper.queryScanTables(scanTaskId);

				for(int n=0;n<tab_size;n++){
					//==================
					XmlFileImpScanThread fileScanThread= new XmlFileImpScanThread(n,tabs.get(n),scanCount,strFileCharacter,splitTag,fileHeader,fileSuffix,
							eleList,scanTaskId,owner,scanNumber,scanRate,userId,scanWay,scanThreadPool,scanTask.getBusinessType()
							,scanTaskTableList);
					scanThreadPool.addExecuteTask(fileScanThread);
				}
			
			}else if(fileHeader.equals("D")){
				for(int n=0;n<tab_size;n++){
					//==================
					OracleDumpScanThread oracleDumpScanThread= new OracleDumpScanThread(n,tabs.get(n),scanCount,strFileCharacter,splitTag,fileHeader,fileSuffix,
							eleList,scanTaskId,owner,scanNumber,scanRate,userId,scanWay,scanThreadPool,scanTask.getBusinessType()
					);
					scanThreadPool.addExecuteTask(oracleDumpScanThread);
				}	
			}else{
				String DATA_XML_MASKING =  ParamUtil.getParamValue("DATA_XML_MASKING");
				
				if((null != DATA_XML_MASKING && DATA_XML_MASKING.equals("Y"))&& 
						(fileSuffix.equalsIgnoreCase(".xlsx") || fileSuffix.equalsIgnoreCase(".xls"))){
					//xml脱敏excel扫描
					for(int n=0;n<tab_size;n++){
						//==================
						XmlExcelFileScanThread fileScanThread= new XmlExcelFileScanThread(n,tabs.get(n),scanCount,strFileCharacter,splitTag,fileHeader,fileSuffix,
								eleList,scanTaskId,owner,scanNumber,scanRate,userId,scanWay,scanThreadPool,scanTask.getBusinessType()
						);
						scanThreadPool.addExecuteTask(fileScanThread);
					}
				}else{
					for(int n=0;n<tab_size;n++){
						//==================
						FileScanThread fileScanThread= new FileScanThread(n,tabs.get(n),scanCount,strFileCharacter,splitTag,fileHeader,fileSuffix,
								eleList,scanTaskId,owner,scanNumber,scanRate,userId,scanWay,scanThreadPool,scanTask.getBusinessType(),scanTask
						);
						scanThreadPool.addExecuteTask(fileScanThread);
					}	
				}
				
				
				
			}
			
			
			
			while(true){
				logger.debug("<"+scanTask.getScanTaskName()+"> check is over ");
				
				if(scanThreadPool.taskQueue.isEmpty() || scanThreadPool.IS_POOL_STOP){
					scanThreadPool.pausableThreadPool.shutdown();
					if(scanThreadPool.pausableThreadPool.isTerminated()){
						ScanTaskManager.scanTaskMap.remove(scanTask.getScanTaskId());//清除掉当前扫描任务的线程池
						break;
						
					}
				} 
				
				try {
					Thread.sleep(1000);
				} catch (InterruptedException e) {
					e.printStackTrace();
				}
			}
			
			logger.info("文件总数=："+tab_size+
					"|获取文件数据异常的文件数error_sourceData_size=:"+error_sourceData_size+
					"|扫描异常的文件数error_scan_size=:"+error_scan_size+
					"|扫描结果记录异常的文件数error_result_size=:"+error_result_size+
					"|扫描结果记录成功的文件数success_result_size=:"+success_result_size);
			
			
				if(error_sourceData_size==tab_size){//如果获取文件数据异常的文件数==全部的文件数 算扫描失败；否则算扫描成功！
					logger.error("FILE_retCode=9988;retMessage=FILE所有的文件均获取文件数据异常");
					
					retMsg.setRetCode("9988");
					retMsg.setRetMessage("所有的文件均获取文件数据异常");
					logger.error("所有的文件均获取文件数据异常");
					return retMsg;
				}
			
			}catch(Exception e){
				logger.error("FILE_retCode=9999;retMessage="+e.getMessage());
				scanUtil.insertScanErrorInf(scanTaskId,"FILE文件扫描异常",StringUtils.getRetMessage(e.getMessage(),30) , "FILE", userId);
				
				retMsg.setRetCode("9999");
				retMsg.setRetMessage(StringUtils.getRetMessage("FILE文件扫描异常:"+e.getMessage(),30));
				
				return retMsg;
				
			}finally{
				
				if(null != scanThreadPool){
					scanThreadPool.destroyPool();	
				}
				
			}
			
			
			//------------------非敏感字段记录-----------start--------------------------------------
			
			String SCAN_UNSENSITIVITY_INSERT = ParamUtil.getParamValue("SCAN_UNSENSITIVITY_INSERT");
			
			if(null == SCAN_UNSENSITIVITY_INSERT || "".equals(SCAN_UNSENSITIVITY_INSERT.trim())){
				SCAN_UNSENSITIVITY_INSERT = "N";
			}
			
			if("Y".equalsIgnoreCase(SCAN_UNSENSITIVITY_INSERT.toLowerCase())){


				Connection sourceConn1= null;
				try {
				 for (String tab : tabs) {  
					 logger.info("文件路径==:"+tab);
						Map comMap1 = new HashMap();
						ScanUtil scanUtil = new ScanUtil();
						comMap1.put("scanTaskId", scanTaskId);
						comMap1.put("create_by", userId);
						comMap1.put("SCAN_WAY",scanWay);
						comMap1.put("SECURITY_RULE_ID", "");
						comMap1.put("ELEMENT_ID", "");
								try {
								
							//	Map<String,String> ummatchMap = DBUtils.queryColMap2(sql1, sourceConn1);
								
								String cols = FileUtils.getfileColsByPath(tab, fileHeader, fileSuffix, strFileCharacter, splitTag);
								
								scanUtil.insertUnmatchFileResult(cols,owner,tab,comMap1);
								
								logger.info("获取列名："+tab+"结束！");
								} catch (Exception e) {
									logger.error(tab+"，获取非敏感列异常");
									e.printStackTrace();
								}
					/* UnSensitiveDBScanThread UnSensitiveDBScanThread = new UnSensitiveDBScanThread(entry.getKey(),entry.getValue(),sourceTargetId
								,userId,scanTaskId,scanWay);
					 Thread thread = new Thread(UnSensitiveDBScanThread);
					 thread.start();*/
					// UnSensitiveDBScanThread.run();
					/*	MyThread myThread = new MyThread(); 
						Thread thread = new Thread(myThread); 
						thread.start(); */
						
				   }  
				 
				}catch(Exception e){
					e.printStackTrace();
				}finally{
					if(null!=sourceConn1){
						try {
							sourceConn1.close();
						} catch (SQLException e) {
							// TODO Auto-generated catch block
							e.printStackTrace();
						}	
					}
					
				}
			
				
			}else{
				logger.info("非敏感字段不做记录！");
			}
			//------------------非敏感字段记录-----------end--------------------------------------
		   
			logger.info("FILE_retCode=0000;retMessage=文件扫描成功");
			
			retMsg.setRetCode("0000");
			retMsg.setRetMessage( "文件扫描成功");
			
			return retMsg;
	}
	
	/**
	 * 去扫描EXCEL文件
	 * @param scanTask
	 * @param users
	 * @param sourceTargetDef
	 * @return
	 */
	protected RetMsg goExcelFileScan(ScanTask scanTask,Users users,SourceTargetDef sourceTargetDef,ThreadPool scanThreadPool){
		RetMsg retMsg = new RetMsg();
		
		String templateId = scanTask.getTemplateId();//模版id
		long scanCount = scanTask.getScanCount();//扫描数量
		int scanNumber = scanTask.getScanNumber();//匹配数
		int scanRate = scanTask.getScanRate();//匹配率
		String  scanTaskId = scanTask.getScanTaskId();//扫描任务ID
		int  scanWay = scanTask.getScanWay();//扫描任务ID
		//-------------------------------------------------------------
		String filePath = StringUtils.getNewFilePath(sourceTargetDef.getFilePath());//文件目录
		String strFileCharacter = sourceTargetDef.getFileCharset();//文件字符集
		String splitTag =sourceTargetDef.getFileSeparator();//文件分隔符
		
		logger.debug(">>splitTag==:"+splitTag);
		String fileHeader = sourceTargetDef.getFileHeader();//FILE_HEADER Y:有头文件，N无头文件有列名，T无头文件无列名
		String fileSuffix = sourceTargetDef.getFileSuffix();//FILE_SUFFIX   文件后缀
		
		//String fileHeader = "Y";//FILE_HEADER Y:有头文件，N无头文件有列名，T无头文件无列名
		//String fileSuffix = " ";//FILE_SUFFIX   文件后缀  
		
	//  int scan_way  = 1;//'扫描方式 1:全量；2:增量。',
		//  int scan_type = 1;//'扫描类型：1:数据库；2:文件',
		
		   Map<String,String> comMap = new HashMap<String,String>();

		 //  FileUtils fileUtils = new FileUtils();
		   
		   logger.info("FILE文件扫描任务开始：：");
		   String userId = null;
			try{
			
			 userId = users.getUserId();
			
			comMap.put("scanTaskId", scanTaskId);
			
			comMap.put("create_by",userId);
			List eleList = null;
			//扫描准备工作：获取正则list于判断是否全量清除结果表
			retMsg = readyScan(scanTask, userId, scanTaskId, templateId, scanTask.getScanWay(), retMsg, "FILE");
			if("0000".equals(retMsg.getRetCode())){
				eleList = retMsg.getEleList();
			}else{
				logger.error("FILE_retCode="+retMsg.getRetCode()+";retMessage="+retMsg.getRetMessage());
				scanUtil.insertScanErrorInf(scanTaskId,"扫描准备异常", retMsg.getRetMessage(), "FILE", userId);
				return retMsg;
			}
			
			List sourceDataList = null;//源数据list
			String eleName = "";//正则表达式
			String rule_id = "";//算法ID
			String element_id = "";//正则表达式ID
			
			String owner = filePath;
			//-------------------------------------------------------
			List<String> tabs = null;
			try {
				
				tabs = FileUtils.getfileNameListByPath(filePath,fileHeader,fileSuffix);
				//tabs = DBUtils.queryListString(querySql.toString().replace("$owner",owner), sourceConn);
			} catch (Exception e) {
				// TODO Auto-generated catch block
				logger.error("FILE_retCode=9986;retMessage=FILE获取文件异常:"+e.getMessage());
				scanUtil.insertScanErrorInf(scanTaskId,"文件目录："+filePath, e.getMessage(), "FILE", userId);
				
				retMsg.setRetCode("9986");
				retMsg.setRetMessage("FILE获取文件异常:"+e.getMessage());
				
				return retMsg;
			}
			
			if(null==tabs || tabs.size()<=0){
				logger.info("FILE_retCode=0000;retMessage=文件数量为0");
				retMsg.setRetCode("0001");
				retMsg.setRetMessage("文件数量为0");
				return retMsg;
			}

			int tab_size = tabs.size();
			
			long error_sourceData_size=0;//获取文件数据异常的文件数
			long error_scan_size=0;//扫描异常的文件数列数
			long error_result_size=0;//扫描结果记录异常的文件数
			long success_result_size=0;//扫描结果记录成功的文件数
			
			for(int n=0;n<tab_size;n++){
				//==================
				FileScanThread fileScanThread= new FileScanThread(n,tabs.get(n),scanCount,strFileCharacter,splitTag,fileHeader,fileSuffix,
						eleList,scanTaskId,owner,scanNumber,scanRate,userId,scanWay,scanThreadPool,scanTask.getBusinessType(),scanTask
				
				);
				
				scanThreadPool.addExecuteTask(fileScanThread);
				
			}
			
			
			while(true){
				logger.debug("<"+scanTask.getScanTaskName()+"> check is over ");
				
				if(scanThreadPool.taskQueue.isEmpty() || scanThreadPool.IS_POOL_STOP){
					scanThreadPool.pausableThreadPool.shutdown();
					if(scanThreadPool.pausableThreadPool.isTerminated()){
						ScanTaskManager.scanTaskMap.remove(scanTask.getScanTaskId());//清除掉当前扫描任务的线程池
						break;
						
					}
				} 
				
				try {
					Thread.sleep(1000);
				} catch (InterruptedException e) {
					e.printStackTrace();
				}
			}
			
			logger.info("文件总数=："+tab_size+
					"|获取文件数据异常的文件数error_sourceData_size=:"+error_sourceData_size+
					"|扫描异常的文件数error_scan_size=:"+error_scan_size+
					"|扫描结果记录异常的文件数error_result_size=:"+error_result_size);
			
			
				if(error_sourceData_size==tab_size){//如果获取文件数据异常的文件数==全部的文件数 算扫描失败；否则算扫描成功！
					logger.error("FILE_retCode=9985;retMessage=FILE所有的文件均获取文件数据异常");
					
					retMsg.setRetCode("9985");
					retMsg.setRetMessage("所有的文件均获取文件数据异常");
					
					return retMsg;
				}
			
			}catch(Exception e){
				logger.error("FILE_retCode=9999;retMessage="+e.getMessage());
				scanUtil.insertScanErrorInf(scanTaskId,"FILE文件扫描异常", e.getMessage(), "FILE", userId);
				
				retMsg.setRetCode("9999");
				retMsg.setRetMessage("FILE文件扫描异常:"+e.getMessage());
				
				return retMsg;
				
			}finally{
				scanThreadPool.destroyPool();
			}
		   
			logger.info("FILE_retCode=0000;retMessage=文件扫描成功");
			
			retMsg.setRetCode("0000");
			retMsg.setRetMessage( "文件扫描成功");
			
			return retMsg;
	}
	
	
	/**
	 * 去扫描
	 * @param scanTask
	 * @param users
	 * @param sourceTargetDef
	 * @param mediaType  DB数据库  FILE文件
	 * @return
	 */
	protected RetMsg gotoAllDataScan(ScanTask scanTask,Users users,SourceTargetDef sourceTargetDef,String mediaType,ThreadPool scanThreadPool){
		
//		 SUM_TOTAL            int comment '总的数量【表数量或文件数量】',
//		   COMPLETE_TOTAL       int comment '完成的数量【表数量或文件数量】',
		//查询任务是否正在执行中,执行中则跳过
		
		/*scanTask.setStartDate(new Date());
		scanTask.setStatus(1);
		scanTask.setSumTotal(1);
		scanTask.setCompleteTotal(0);
		scanTask.setRetmessage(" ");
		scanTaskDm.updateByPrimaryKeySelective(scanTask);*/
		
		scanTaskDm.updateNullScanTaskEndDate(scanTask.getScanTaskId());
		
		RetMsg retMsg = new RetMsg();
		
		
		retMsg = goDBAllDataScan(scanTask,users,sourceTargetDef,scanThreadPool);
		
		
	//	CREATETARGETTB
		
		 String retCode = retMsg.getRetCode();
		 String retMessage = retMsg.getRetMessage();
		//状态：0初始化；1执行中；2失败；3成功；4暂停；5停止；6禁用,9完成 
		 if(retCode.equals("0000") || retCode.equals("0001")){
			 scanTask.setStatus(3);
		 }else{
			 scanTask.setStatus(2);
		 }
		 scanTask.setEndDate(new Date());
		 scanTask.setLastUpdateDate(new Date());
		 scanTask.setLastUpdatedBy(users.getUserId());
		 scanTask.setRetmessage(StringUtils.getRetMessage(retMessage,300));
		 scanTask.setCompleteTotal(1);

		 scanTaskDm.updateByPrimaryKeySelective(scanTask);

		ScanTaskMapper tm = (ScanTaskMapper)SpringUtil.getBean("scanTaskMapper");
		//====更新操作日志============
		try {
			ScanTask ts = tm.selectByPrimaryKey(scanTask.getScanTaskId());
			TaskHis th = TaskHisUtil.scanTaskTotaskHis(ts);
			th.setId(ts.getScanTaskHisId());
			th.setStatus(scanTask.getStatus());
			th.setSumTotal(scanTask.getSumTotal());
			th.setCompleteTotal(scanTask.getCompleteTotal());
			TaskHisUtil.update(th);
			
		} catch (Exception e) {
			e.printStackTrace();
			logger.info("<"+scanTask.getScanTaskName()+"> 插入表任务操作日志失败");
		}
		//=========end============		
		
		try {//排出不脱敏列
				
			plugin.util.Helper helper = new plugin.util.Helper();
			helper.updateScanstatus(scanTask);
		} catch (Exception e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
		 return retMsg;
	}
	
	
	
	
	/**
	 * 数据库去扫描
	 * @param scanTask
	 * @param users
	 * @param sourceTargetDef
	 * @return
	 */
	protected RetMsg goDBAllDataScan(ScanTask scanTask,Users users,SourceTargetDef sourceTargetDef,ThreadPool scanThreadPool){
		
			//Map<String,Object> retMap = new HashMap<String,Object>();
			
			RetMsg retMsg = new RetMsg();
			
		    Map<String,String> comMap = new HashMap<String,String>();
			ConnectionBroker conBro = new ConnectionBroker();
			
			Connection sourceConn =null;
			
			String templateId = scanTask.getTemplateId();
			long scanCount = scanTask.getScanCount();
			int scanNumber = scanTask.getScanNumber();
			int scanRate = scanTask.getScanRate();
			
			String scanTaskId = scanTask.getScanTaskId();
			String userId = users.getUserId();
			String sourceTargetId = scanTask.getSourceTargetId();
			String dbType = sourceTargetDef.getDataBase();
			int scanWay = scanTask.getScanWay();
			int businessType = scanTask.getBusinessType();//扫描业务类型:1通过数据扫描;2通过列名全匹配扫描;3通过列名模糊匹配扫描
			
			try {
				sourceConn = conBro.makeConnection(sourceTargetId,"");
			} catch (Exception e2) {
				logger.error(dbType+"_retCode=9999;retMessage=获取源数据库连接失败:"+e2.getMessage());
				
				retMsg.setRetCode("9999");
				retMsg.setRetMessage("获取源数据库连接失败："+e2.getMessage());
				
				return retMsg;
			}
			
			comMap.put("scanTaskId",scanTaskId);
			comMap.put("create_by",userId);
			
			String EXAMINECOUNT =  ParamUtil.getParamValue("EXAMINECOUNT");
			Parameter parameter = new Parameter();
			
			if(null!=EXAMINECOUNT && !EXAMINECOUNT.equals("")){
				parameter.setExamineCount(EXAMINECOUNT.trim().equalsIgnoreCase("Y")?true:false);
			}else{
				parameter.setExamineCount(true);
			}
			
			String ownerss = scanTask.getTabowners();
			String[] owners = ownerss.split(",");
			
			List eleList =null;

			try {
				
				try{
					eleList = getRuleMatchInfByTemplateId2(templateId,scanTask);//获取正则及算法信息
				}catch(Exception e){
					logger.error(dbType+"_retCode=9998;retMessage=获取正则及算法信息失败:"+e.getMessage());
					scanUtil.insertScanErrorInf(scanTask.getScanTaskId(),"获取正则及算法信息失败", e.getMessage(), "DB", userId);
					
					retMsg.setRetCode("9998");
					retMsg.setRetMessage("获取正则及算法信息失败:"+e.getMessage());
					
					return retMsg;
					//e.printStackTrace();
				}
				
				retMsg = readyScan(scanTask, userId, scanTaskId, templateId, scanTask.getScanWay(), retMsg, "DB");
				if("0000".equals(retMsg.getRetCode())){
					eleList = retMsg.getEleList();
				}else{
					logger.error(dbType+"_retCode=9992;retMessage=扫描准备异常:");
					scanUtil.insertScanErrorInf(scanTaskId,"扫描准备异常", retMsg.getRetMessage(), "DB", userId);
						
					retMsg.setRetCode("9992");
					retMsg.setRetMessage("扫描准备异常:"+retMsg.getRetMessage());
						
					return retMsg;
				}		
				
					//Map sqlMap = null;
				
				String queryTabsSQL = null;
				String queryDataSQL = null;
				
			
				String querySql = null;
				Helper helper = new Helper();
				try{
					//sqlMap = helper.getSqlByActivityKey(dataBase, activity);
					queryTabsSQL = helper.getSqlByActivityKey(dbType, "GET_TABS_BY_OWNER");//通过表用户获取表名
					queryDataSQL = helper.getSqlByActivityKey(dbType, "GET_DATA_BY_TAB");//通过表名获取数据
					
					
					if(null==queryTabsSQL || queryTabsSQL.trim().equals("")){
						retMsg.setRetCode("9970");
						retMsg.setRetMessage("["+dbType+"]数据库[GET_TABS_BY_OWNER]通过表用户获取表名,获取系统sql为空!");
						
						return retMsg;
					}
					
					if(null==queryDataSQL || queryDataSQL.trim().equals("")){
						retMsg.setRetCode("9970");
						retMsg.setRetMessage("["+dbType+"]数据库[GET_DATA_BY_TAB]通过表名获取数据,获取系统sql为空!");
						
						return retMsg;
					}
					
					//queryTabsSQL = (String)sqlMap.get("GET_TABS_BY_OWNER");//通过表用户获取表名
					//queryDataSQL = (String)sqlMap.get("GET_DATA_BY_TAB");//通过表名获取数据
				}catch(Exception e){
					logger.error(dbType+"_retCode=9997;retMessage=获取系统sql异常:"+e.getMessage());
					scanUtil.insertScanErrorInf(scanTask.getScanTaskId(),"获取系统sql异常", e.getMessage(), "DB", userId);
					
					retMsg.setRetCode("9997");
					retMsg.setRetMessage("获取系统sql异常:"+e.getMessage());
					
					return retMsg;
					//e.printStackTrace();
				}
				
				String queryTabSql = "";//执行查询表sql
				List sourceDataList = null;//源数据list
				String eleName = "";//正则表达式
				String rule_id = "";//算法ID
				String element_id = "";//正则表达式ID
				
				if(null==owners || owners.length<=0){
					logger.error(dbType+"_retCode=9996;retMessage=表用户为空！！");
					
					retMsg.setRetCode("9996");
					retMsg.setRetMessage("表用户为空!");
					return retMsg;
				}
			
				String owner = "";
				List<String> tabs = null;
				
				// ExecutorService fixedThreadPool = Executors.newFixedThreadPool(scanTask.getThreadCount());  
				
				String YUNNANMOBILE =  ParamUtil.getParamValue("YUNNANMOBILE");
				Map<String,List<String>> allTableMap = new HashMap<String,List<String>>();
				for(int i=0;i<owners.length;i++){//遍历表用户
					owner = owners[i];
					try{//获取owner用户下的所有表名
						querySql = queryTabsSQL.replace("$OWNER",owner);
						if("2".equalsIgnoreCase(scanTask.getAttribute1())||
								"3".equalsIgnoreCase(scanTask.getAttribute1())){//按表扫描和按文件扫描
							if("GREENPLUM".equalsIgnoreCase(dbType)
									||"HIVE".equalsIgnoreCase(dbType)){
								//针对gp数据库
								tabs = scanTaskTablesMapper.getDistinctTabsByOwnersAndScanTaskId(scanTask.getScanTaskId(),owner);
							}else{
								//查询当前任务的当前用户下所有表名
								tabs = scanTaskTablesMapper.queryTables(scanTask.getScanTaskId(),owner);
							}
						}else{
							
							
							if(null != YUNNANMOBILE && !"".equals(YUNNANMOBILE) && "Y".equals(YUNNANMOBILE.trim())){//云南移动全表扫描
							//	tabs = DBUtils.queryListString(querySql, sourceConn);
								
								YunnanMobileUtil YunnanMobileUtil = new YunnanMobileUtil();
								
								List<ScanTable> scanTableList = YunnanMobileUtil.getScanTables(parameter,scanTask.getScanTaskName(),dbType, sourceConn, scanTask.getScanTaskId(), owner);
								
								int fstableCount = fstableinfoMapper.getCount(scanTask.getScanTaskId());
								
									if(null!=scanTableList && (fstableCount<=0)){//返回扫描表信息为空 而且 表结构差异表为空
										 tabs = new ArrayList<String>();
										for(ScanTable scanTable : scanTableList){
											//System.out.println("===========================START=======================================");
											//System.out.println(">scanTable.getMainTableName()==:"+scanTable.getMainTableName());
											//System.out.println(">scanTable.getTableType()==:"+scanTable.getTableType());
											//System.out.println(">scanTable.getSubTableName()==:"+scanTable.getSubTableName());
											//System.out.println("===========================END=======================================");
											
											if(ContantsUtils.YUNNAN_MOBILE_TABLETYPE_COMMON.equals(scanTable.getTableType())){
												tabs.add(scanTable.getMainTableName()+"-_-"+scanTable.getMainTableName());//主表-_-主表
											}else{
												tabs.add(scanTable.getMainTableName()+"-_-"+scanTable.getSubTableName());//主表-_-子表
											}
											
										}
										
									}else{
										//扫描失败!!!
										//扫描失败!!!
										logger.error(dbType+"表结构不一致!!");
										retMsg.setRetCode("9999");
										retMsg.setRetMessage(dbType+"表结构不一致!!");
										return retMsg;

									}

							}else{
								tabs = DBUtils.queryListString(querySql, sourceConn);
							}
							
						}
					}catch(Exception e){
						scanUtil.insertScanErrorInf(scanTaskId,querySql, e.getMessage(), "DB", userId);
						
						logger.error(dbType+"获取owner用户下的所有表名异常:"+e.getMessage());
						retMsg.setRetCode("9971");
						retMsg.setRetMessage(dbType+"获取owner用户下的所有表名异常SQL:["+querySql+"]信息:"+e.getMessage());
						return retMsg;
						//continue;
						//retMap.put("retCode","9995");
						//retMap.put("retMessage","获取owner用户下的所有表名异常");
						//return retMap;
						
					}
					
					allTableMap.put(owner, tabs);
					
					if(null==tabs || tabs.size()<=0){
						logger.info(dbType+"表名为空！！");
						continue;
					}

					int tab_size = tabs.size();
					for(int n=0;n<tab_size;n++){
						//----------------start--------
						if("GREENPLUM".equalsIgnoreCase(dbType)){//gp跳过分区子表
							if(GPUtils.isPartTable(sourceConn, owner, tabs.get(n))){
								continue;
							}
						}
						//遍历表名
						//tableName = tabs.get(n);
						//queryTabSql =  "select * from "+owner+"."+tabs.get(n)+" where rownum<="+scanCount;
						//SELECT * FROM $TABLENAME WHERE ROWNUM<=$COUNT
						//获取源表需扫描的数据
						try{
							
							if(null != YUNNANMOBILE && !"".equals(YUNNANMOBILE) && "Y".equals(YUNNANMOBILE.trim())){//云南移动
								querySql = queryDataSQL.replace("$OWNER", owner).replace("$TABLENAME",tabs.get(n).split("-_-")[1]).replace("$COUNT", String.valueOf(scanCount));
							}else{
								querySql = queryDataSQL.replace("$OWNER", owner).replace("$TABLENAME",tabs.get(n)).replace("$COUNT", String.valueOf(scanCount));	
							}
							
							//sourceDataList = DBUtils.queryListMap(querySql,sourceConn);
						}catch(Exception e){
							scanUtil.insertScanErrorInf(scanTaskId, querySql, e.getMessage(), "DB", userId);
							logger.error(dbType+"获取表数据异常:"+e.getMessage());
							continue;
							//retMap.put("retCode","9995");
							//retMap.put("retMessage","获取owner用户下的所有表名异常");
							//return retMap;
						}
						
						int BUSINESS_TYPE =scanTask.getBusinessType()  ;//匹配方式;4,全库匹配数;5,全库匹配率
						
						
						if(BUSINESS_TYPE==4){//匹配数	DBAllDataCountScanThread
							
							if(null != YUNNANMOBILE && !"".equals(YUNNANMOBILE) && "Y".equals(YUNNANMOBILE.trim())){//云南移动
								YunNanMobileDBSampleDataCountScanThread DBScanThread = new YunNanMobileDBSampleDataCountScanThread(n,tabs.get(n).split("-_-")[1],scanCount,
										 eleList, scanTaskId, owner, scanNumber, scanRate,
										 userId, dbType, sourceTargetId,querySql,scanWay,scanThreadPool,tabs.get(n).split("-_-")[0]);
								scanThreadPool.addExecuteTask(DBScanThread);
							}else{
								DBSampleDataCountScanThread DBScanThread = new DBSampleDataCountScanThread(n,tabs.get(n),scanCount,
										 eleList, scanTaskId, owner, scanNumber, scanRate,
										 userId, dbType, sourceTargetId,querySql,scanWay,scanThreadPool,scanTask);
								scanThreadPool.addExecuteTask(DBScanThread);
							}
						
						}else if(BUSINESS_TYPE==5){//匹配率	DBAllDataRateScanThread  
						
							if(null != YUNNANMOBILE && !"".equals(YUNNANMOBILE) && "Y".equals(YUNNANMOBILE.trim())){//云南移动
								YunNanMobileDBSampleDataRateScanThread DBScanThread = new YunNanMobileDBSampleDataRateScanThread(n,tabs.get(n).split("-_-")[1],scanCount,
										 eleList, scanTaskId, owner, scanNumber, scanRate,
										 userId, dbType, sourceTargetId,querySql,scanWay,scanThreadPool,tabs.get(n).split("-_-")[0]);
								//fixedThreadPool.execute(DBScanThread);
								scanThreadPool.addExecuteTask(DBScanThread);
							}else{
								DBSampleDataRateScanThread DBScanThread = new DBSampleDataRateScanThread(n,tabs.get(n),scanCount,
										 eleList, scanTaskId, owner, scanNumber, scanRate,
										 userId, dbType, sourceTargetId,querySql,scanWay,scanThreadPool,scanTask);
								//fixedThreadPool.execute(DBScanThread);
								scanThreadPool.addExecuteTask(DBScanThread);
							}
						}
					}
				}
				while(true){
					logger.debug("<"+scanTask.getScanTaskName()+"> check is over ");
					
					if(scanThreadPool.taskQueue.isEmpty() || scanThreadPool.IS_POOL_STOP){
						scanThreadPool.pausableThreadPool.shutdown();
						if(scanThreadPool.pausableThreadPool.isTerminated()){
							ScanTaskManager.scanTaskMap.remove(scanTask.getScanTaskId());//清除掉当前扫描任务的线程池
							break;
						}
					} 
					
					try {
						Thread.sleep(1000);
					} catch (InterruptedException e) {
						e.printStackTrace();
					}
				}
			
				

				//------------------非敏感字段记录-----------start--------------------------------------
							
							String SCAN_UNSENSITIVITY_INSERT = ParamUtil.getParamValue("SCAN_UNSENSITIVITY_INSERT");
							
							if(null == SCAN_UNSENSITIVITY_INSERT || "".equals(SCAN_UNSENSITIVITY_INSERT.trim())){
								SCAN_UNSENSITIVITY_INSERT = "N";
							}
							
							if("Y".equalsIgnoreCase(SCAN_UNSENSITIVITY_INSERT.toLowerCase())){

								if(null != allTableMap){
									Connection sourceConn1= null;
									try {
									sourceConn1 = conBro.makeConnection(sourceTargetId,"");
									 for (Map.Entry<String,List<String>> entry : allTableMap.entrySet()) {  
										 logger.info("entry.getKey()==:"+entry.getKey());
										String tableOwner = entry.getKey();
										List<String> tableNames = entry.getValue();
											Map comMap1 = new HashMap();
											ScanUtil scanUtil = new ScanUtil();
											comMap1.put("scanTaskId", scanTaskId);
											comMap1.put("create_by", userId);
											comMap1.put("SCAN_WAY",scanWay);
											comMap1.put("SECURITY_RULE_ID", "");
											comMap1.put("ELEMENT_ID", "");
											 String sql = helper.getSqlByActivityKey(dbType,"GET_COLUMN_NAMES_BY_OWNER_AND_OWNER");
											if(null!=tableNames && tableNames.size()>=0){
												for(String tableName1:tableNames){
													try {
													String sql1 = sql.replace("$OWNER", tableOwner).replace("$TABLE_NAME", tableName1);	
													logger.info("获取列名sql=："+sql1);
													Map<String,String> ummatchMap = DBUtils.queryColMap3(sql1, sourceConn1);
													scanUtil.insertUnmatchResult(ummatchMap,tableOwner,tableName1,comMap1);
													logger.info("获取列名sql=："+tableName1+"结束！");
													} catch (Exception e) {
														logger.error(tableOwner+":"+tableName1+"，获取非敏感列异常");
														e.printStackTrace();
													}
												}
											}
										/* UnSensitiveDBScanThread UnSensitiveDBScanThread = new UnSensitiveDBScanThread(entry.getKey(),entry.getValue(),sourceTargetId
													,userId,scanTaskId,scanWay);
										 Thread thread = new Thread(UnSensitiveDBScanThread);
										 thread.start();*/
										// UnSensitiveDBScanThread.run();
										/*	MyThread myThread = new MyThread(); 
											Thread thread = new Thread(myThread); 
											thread.start(); */
											
									   }  
									 
									}catch(Exception e){
										e.printStackTrace();
									}finally{
										if(null!=sourceConn1){
											try {
												sourceConn1.close();
											} catch (SQLException e) {
												// TODO Auto-generated catch block
												e.printStackTrace();
											}	
										}
										
									}
								}
								
							}else{
								logger.info("非敏感字段不做记录！");
							}
							//------------------非敏感字段记录-----------end--------------------------------------
				
				
				
				logger.info(dbType+"_retCode=0000;retMessage=扫描完成");
				
				retMsg.setRetCode("0000");
				retMsg.setRetMessage("扫描完成!");
				
				return retMsg;
			
		   } catch (Exception e1) {
				// TODO Auto-generated catch block
			   scanUtil.insertScanErrorInf(scanTaskId,"扫描任务失败", e1.getMessage(), "DB",userId);
			   logger.error(dbType+"_retCode=9994;retMessage=数据库扫描任务失败:"+e1.getMessage());
				
			   retMsg.setRetCode("9994");
			   retMsg.setRetMessage("数据库扫描任务失败:"+e1.getMessage());
				
				return retMsg;
			}finally{
				try {
					sourceConn.close();
				} catch (SQLException e) {
					logger.error("数据连接关闭异常::"+e.getMessage());
					e.printStackTrace();
				}
				
			}
			
	}
	
	/**
	 * 云南移动父子表,按列名精确,模糊扫描
	 */
	private RetMsg scanYunNanByColumnName(ScanTask scanTask,Users users,SourceTargetDef sourceTargetDef,ThreadPool scanThreadPool,Connection sourceConn){
		
		RetMsg retMsg = new RetMsg();
	    Map<String,String> comMap = new HashMap<String,String>();
		ConnectionBroker conBro = new ConnectionBroker();
		String templateId = scanTask.getTemplateId();
		String scanTaskId = scanTask.getScanTaskId();
		String userId = users.getUserId();
		String sourceTargetId = scanTask.getSourceTargetId();
		String dbType = sourceTargetDef.getDataBase();
		int scanWay = scanTask.getScanWay();
		int businessType = scanTask.getBusinessType();//扫描业务类型:1通过数据扫描;2通过列名全匹配扫描;3通过列名模糊匹配扫描
		String EXAMINECOUNT =  ParamUtil.getParamValue("EXAMINECOUNT");
		Parameter parameter = new Parameter();
		if(null!=EXAMINECOUNT && !EXAMINECOUNT.equals("")){
			parameter.setExamineCount(EXAMINECOUNT.trim().equalsIgnoreCase("Y")?true:false);
		}else{
			parameter.setExamineCount(true);
		}
		
		comMap.put("scanTaskId",scanTaskId);
		comMap.put("create_by",userId);
		String ownerss = scanTask.getTabowners();
		logger.info("扫描任务["+scanTask.getScanTaskName()+"]ownerss==:["+ownerss+"]");
		
		String[] owners = ownerss.split(",");
		List eleList =null;
		
		//1.通过数据扫描 2.通过列名扫描3.通过列名模糊匹配扫描7.通过字段注释信息扫描
		try {
			//comMap定义1
			comMap.put("SCAN_WAY",String.valueOf(scanWay));
			retMsg = readyScanColumn(scanTask, userId, scanTaskId, templateId, scanTask.getScanWay(), retMsg, "DB");
			eleList = retMsg.getEleList();
			String queryColumnSQL = null;
		
			String querySql = null;
			Helper helper = new Helper();
			int elel = eleList.size();
			try{
				//BUSINESS_TYPE        int not null default 1 comment '扫描业务类型:1通过数据扫描;2通过列名全匹配扫描;3通过列名模糊匹配扫描;
				//4,全表匹配数;5全表匹配率;6部分数据匹配率;7按表扫描匹配数;8按表扫描匹配率;',
				 if(businessType==2||"2".equals(businessType)){
					queryColumnSQL = helper.getSqlByActivityKey(dbType, "GET_EQUAL_COLS_TAB_BY_TAB");//通过列名相等匹配获取列信息
					if(null==queryColumnSQL || queryColumnSQL.trim().equals("")){
						retMsg.setRetCode("7970");
						retMsg.setRetMessage("["+dbType+"]数据库[GET_EQUAL_COLS_TAB]通过列名相等获取列信息,获取系统sql为空!");
						return retMsg;
					}
				}else if(businessType==3||"3".equals(businessType)){
					queryColumnSQL = helper.getSqlByActivityKey(dbType, "GET_LIKE_COLS_TAB_BY_TAB");//通过列名模糊匹配获取列信息
					if(null==queryColumnSQL || queryColumnSQL.trim().equals("")){
						retMsg.setRetCode("7971");
						retMsg.setRetMessage("["+dbType+"]数据库[GET_LIKE_COLS_TAB]通过列名模糊匹配获取列信息,获取系统sql为空!");
						return retMsg;
					}
				}else {
					logger.error(dbType+"_retCode=7982;retMessage=扫描业务类型不正确非字段匹配扫描:");
					scanUtil.insertScanErrorInf(scanTaskId,"扫描业务类型不正确非字段匹配扫描", retMsg.getRetMessage(), "DB", userId);
					retMsg.setRetCode("7982");
					retMsg.setRetMessage("扫描业务类型不正确非字段匹配扫描:"+retMsg.getRetMessage());
					return retMsg;
				}
			}catch(Exception e){
				logger.error(dbType+"_retCode=7997;retMessage=获取系统sql异常:"+e.getMessage());
				scanUtil.insertScanErrorInf(scanTask.getScanTaskId(),"获取系统sql异常", e.getMessage(), "DB", userId);
				retMsg.setRetCode("7997");
				retMsg.setRetMessage("获取系统sql异常:"+e.getMessage());
				return retMsg;
			}
			if(null==owners || owners.length<=0){
				logger.error(dbType+"_retCode=7996;retMessage=表用户为空！！");
				retMsg.setRetCode("7996");
				retMsg.setRetMessage("表用户为空!");
				return retMsg;
			}
		
			String owner = "";
			Map eleMap = null;
			List<LinkedHashMap<String, String>> matchingMapList = null;
			LinkedHashMap<String, String> matchingMap = null; 
			String COLUMN_NAME = "";
			
			int ownersl = owners.length;
			YunnanMobileUtil YunnanMobileUtil = new YunnanMobileUtil();
			HdFstableInfoMapper hdFstableInfoMapper = (HdFstableInfoMapper)SpringUtil.getBean("hdFstableInfoMapper");
			for(int i=0;i<ownersl;i++){//遍历表用户
				owner = owners[i];
			
				hdFstableInfoMapper.deleteHdFstableInfo(scanTask.getScanTaskId(), owner);
					
				List<ScanTable> scanTableList = YunnanMobileUtil.getScanTables(parameter,scanTask.getScanTaskName(),dbType, sourceConn, scanTask.getScanTaskId(), owner);
				
			//	int fstableCount = fstableinfoMapper.getCount(scanTask.getScanTaskId());
				
			/*	if(ContantsUtils.YUNNAN_MOBILE_TABLETYPE_COMMON.equals(scanTable.getTableType())){
					tabs.add(scanTable.getMainTableName()+"-_-"+scanTable.getMainTableName());//主表-_-主表
				}else{
					tabs.add(scanTable.getMainTableName()+"-_-"+scanTable.getSubTableName());//主表-_-子表
				}
				*/
				logger.info(scanTask.getScanTaskName()+"__ownerss==:["+owner+"](null != scanTableList && scanTableList.size()>=1)=:"+(null != scanTableList && scanTableList.size()>=1));
				if(null != scanTableList && scanTableList.size()>=1){
					
					for(ScanTable scanTable:scanTableList){
						logger.info(scanTask.getScanTaskName()+"__["+owner+"]>scanTable.getMainTableName()==:"+scanTable.getMainTableName()+"||"+
																			">scanTable.getSubTableName()==:"+scanTable.getSubTableName()+"||"+">scanTable.getTableType()==:"+scanTable.getTableType());
							HdFstableInfo hdFstableInfo = new HdFstableInfo();
							hdFstableInfo.setId(UUIDUtil.getUUID());
							hdFstableInfo.setTableowner(owner);
							hdFstableInfo.setTaskid(scanTask.getScanTaskId());
							hdFstableInfo.setFtable(scanTable.getMainTableName());
							if(ContantsUtils.YUNNAN_MOBILE_TABLETYPE_COMMON.equals(scanTable.getTableType())){
								hdFstableInfo.setStable(scanTable.getMainTableName());
							}else{
								hdFstableInfo.setStable(scanTable.getSubTableName());
							}
							hdFstableInfoMapper.insertSelective(hdFstableInfo);

						for(int j=0;j<elel;j++){
							//----------------start--------
							try{
								eleMap = (Map)eleList.get(j);
								//comMap定义2
								comMap.put("ELEMENT_ID", eleMap.get("elementId").toString());
								comMap.put("SECURITY_RULE_ID", eleMap.get("securityRuleId").toString());
								//获取源表需扫描的列名
								try{
									querySql = queryColumnSQL.replace("$OWNER", owner).replace("$TABLE_NAME", 
									
											ContantsUtils.YUNNAN_MOBILE_TABLETYPE_COMMON.equals(scanTable.getTableType())?
													scanTable.getMainTableName():scanTable.getSubTableName()
											
											).replace("$LIKESTR", eleMap.get("columnName").toString());
									
									matchingMapList = DBUtils.queryListMap(querySql, sourceConn);
									
								}catch(Exception e){
									scanUtil.insertScanErrorInf(scanTaskId, querySql, e.getMessage(), "DB", userId);
									logger.error(dbType+"获取"+owner+"用户下的所有匹配字符列名异常:"+e.getMessage());
									retMsg.setRetCode("7971");
									retMsg.setRetMessage(dbType+"获取"+owner+"用户下的所有匹配字符列名异常SQL:["+querySql+"]信息:"+e.getMessage());
									return retMsg;
								}
								
								if(matchingMapList==null||matchingMapList.size()==0){
									retMsg.setRetCode("0000");
									retMsg.setRetMessage(dbType+"获取"+owner+"用户下的所有匹配字符列名信息为空:["+querySql+"]");
									continue;
								}
								List<String> tables = new ArrayList<String>();
								if("2".equalsIgnoreCase(scanTask.getAttribute1())||
										"3".equalsIgnoreCase(scanTask.getAttribute1())){//按表扫描或按文件扫描
									//查询当前任务的当前用户下所有表名
									if("GREENPLUM".equalsIgnoreCase(dbType)
											||"HIVE".equalsIgnoreCase(dbType)){
										//针对gp数据库
										tables = scanTaskTablesMapper.getDistinctTabsByOwnersAndScanTaskId(scanTask.getScanTaskId(),owner);
									}else{
										tables = scanTaskTablesMapper.queryTables(scanTask.getScanTaskId(),owner);
									}
								}
								int matchingMapListl= matchingMapList.size();
								l:
								for(int m=0;m<matchingMapListl;m++){
									matchingMap = (LinkedHashMap)matchingMapList.get(m);
									if(matchingMap.get("COLUMN_NAME")==null||"".equals(matchingMap.get("COLUMN_NAME"))){
										COLUMN_NAME = matchingMap.get("column_name").toString()+"ǎ$MATCHINGCOLUMN";
									}else{
										COLUMN_NAME = matchingMap.get("COLUMN_NAME").toString()+"ǎ$MATCHINGCOLUMN";
									}
									
									logger.debug("str==:"+COLUMN_NAME);
									try{
										String TABLE_NAME =null;
										String main_table_name = null;
										if(matchingMap.get("TABLE_NAME")==null||"".equals(matchingMap.get("TABLE_NAME"))){
											TABLE_NAME = matchingMap.get("table_name").toString();
										}else{
											TABLE_NAME = matchingMap.get("TABLE_NAME").toString();
										}
										if("2".equalsIgnoreCase(scanTask.getAttribute1())||
												"3".equalsIgnoreCase(scanTask.getAttribute1())){
											//按用户扫描 1 按表扫描2 按导入信息扫描3; 按表扫描或按文件扫描
											if(!tables.contains(TABLE_NAME)){
												continue;
											}
										}else{
											if("GREENPLUM".equalsIgnoreCase(dbType)){//gp跳过分区子表
												if(GPUtils.isPartTable(sourceConn, owner, TABLE_NAME)){
													continue;
												}
											}
										}
										//查询分区列
										List<String> partCols= null;
										if("DB2".equalsIgnoreCase(dbType)){//针对DB2分区表
											try {
												String sql ="select cast(cast(datapartitionexpression as clob(100)) " +
														"as varchar(100)) partitionkey from syscat.datapartitionexpression " +
														"where tabname='"+TABLE_NAME+"' and tabschema='"+owner+"' with ur";
												partCols = DBUtils.queryListString(sql, sourceConn);
											}catch(Exception e){
												logger.error(dbType+"_retCode=9999;retMessage=获取分区信息失败:"+e.getMessage());
												continue;
											}
										}
										//跳过分区键
										if(null != partCols && partCols.size()>0){
											String colName= (null == matchingMap.get("column_name"))?
													matchingMap.get("COLUMN_NAME").toString():
													matchingMap.get("column_name").toString();
											if(partCols.contains(colName)){
												continue;
											}
										}
										//查询自增列
										List<String> autoIncrements = null;
										String autoSql =  helper.getSqlByActivityKey(dbType, "GET_DATA_BY_TAB");
										autoSql = autoSql.replace("$OWNER", owner).replace("$TABLENAME",TABLE_NAME).replace("$COUNT", "1");
										try {
											autoIncrements = DBUtils.queryAutoCols(autoSql, sourceConn);
										} catch (Exception e) {
											logger.error(dbType+"_retCode=9999;retMessage=获取自增信息失败:"+e.getMessage());
										}
										//跳过自增列
										if(null!= autoIncrements && autoIncrements.size()>0){
											String colName= (null == matchingMap.get("column_name"))?
													matchingMap.get("COLUMN_NAME").toString():
													matchingMap.get("column_name").toString();
											if(autoIncrements.contains(colName)){
												continue;
											}
										}
										
										YunnanMobileUtil yunnanMobileUtil = new YunnanMobileUtil();
										
										ScanTable scanTable1 = yunnanMobileUtil.getMianTable(scanTask.getScanTaskName(),dbType, sourceConn, scanTask.getScanTaskId(), owner, TABLE_NAME);
										
										if(null == scanTable1){
											logger.info(scanTask.getScanTaskName()+"_"+owner+"子表["+TABLE_NAME+"]_父子表获取父表为空!!!!");
											main_table_name = TABLE_NAME;
										} else{
											logger.info(scanTask.getScanTaskName()+"_"+owner+"父子表获取||子表==:"+TABLE_NAME+"||父表==:"+scanTable1.getMainTableName());
										//	TABLE_NAME = scanTable1.getMainTableName();
											main_table_name = scanTable1.getMainTableName();
											
										//	scanUtil.insertResult(comMap,owner,TABLE_NAME,COLUMN_NAME);
											
										}
										
										// zxs add 2017-3-2
										if(scanTask.getScanWay()==2){//1全量；2增量
											
											logger.info(scanTask.getScanTaskName()+"_SCANWAY=2增量!!!");
											
											ScanResultsMapper srm = (ScanResultsMapper) SpringUtil.getBean("scanResultsMapper");
											List<ScanResults> scanResults= srm.getScanResultsByScanId(scanTaskId);
										
											if(scanResults.size()>0){
												for(ScanResults scanResult:scanResults){
													//System.out.println(scanResult.getColumnName()+"$MATCHINGCOLUMN");
												//	System.out.println("COLUMN_NAME==:"+COLUMN_NAME);
													if(scanResult.getTableOwner().equals(owner)&&scanResult.getTableName().equals(main_table_name)&&(scanResult.getColumnName()+"ǎ$MATCHINGCOLUMN").equals(COLUMN_NAME)){
														continue l;
														
													}else{
														continue;
														
													}
													
												}
												scanUtil.insertResult(comMap,owner,main_table_name,COLUMN_NAME);
											}else{
												scanUtil.insertResult(comMap,owner,main_table_name,COLUMN_NAME);
											}
											
										}else{//1全量；
											
											logger.info(scanTask.getScanTaskName()+"_SCANWAY=1全量!!!");
											
											scanUtil.insertResult(comMap,owner,main_table_name,COLUMN_NAME);
											
										}
										// zxs add end 2017-3-2
									}catch(Exception e){
										e.printStackTrace();
										scanUtil.insertScanErrorInf(scanTaskId,"扫描结果入库", e.getMessage(), "DB",userId);
										logger.error(dbType+"扫描结果入库异常：："+e.getMessage());
										continue;
									}
								}
							}catch(Exception e){
								scanUtil.insertScanErrorInf(scanTaskId,"用户"+owner+"查询匹配字符"+eleMap.get("columnName").toString().trim()+"列名查询失败", e.getMessage(), "DB",userId);
								logger.error(dbType+"用户"+owner+"查询匹配字符"+eleMap.get("columnName").toString().trim()+"列名查询失败"+e.getMessage());
								continue;
							}
						}
					}
				}
			}
		
			while(true){
				logger.debug("<"+scanTask.getScanTaskName()+"> check is over ");
				
				if(scanThreadPool.taskQueue.isEmpty() || scanThreadPool.IS_POOL_STOP){
					scanThreadPool.pausableThreadPool.shutdown();
					if(scanThreadPool.pausableThreadPool.isTerminated()){
						ScanTaskManager.scanTaskMap.remove(scanTask.getScanTaskId());//清除掉当前扫描任务的线程池
						break;
					}
				} 
				
				try {
					Thread.sleep(1000);
				} catch (InterruptedException e) {
					e.printStackTrace();
				}
			}
		
			logger.info(dbType+"_retCode=0000;retMessage=扫描完成");
			
			retMsg.setRetCode("0000");
			retMsg.setRetMessage("扫描完成!");
			
			return retMsg;
		
		}catch (Exception e1) {
			// TODO Auto-generated catch block
		   scanUtil.insertScanErrorInf(scanTaskId,"扫描任务失败", e1.getMessage(), "DB",userId);
		   logger.error(dbType+"_retCode=7994;retMessage=数据库扫描任务失败:"+e1.getMessage());
			
		   retMsg.setRetCode("7994");
		   retMsg.setRetMessage("数据库扫描任务失败:"+e1.getMessage());
			
			return retMsg;
		}finally{

		}
	
	}
	
	/*if(businessType==2||"2".equals(businessType)||businessType==3||"3".equals(businessType))
	 * {//2.通过列名扫描3.通过列名模糊匹配扫描  1.通过数据扫描 7.通过字段注释信息扫描
*/	protected RetMsg scanByColumnName(String YUNNANMOBILE,ScanTask scanTask,Users users,
		SourceTargetDef sourceTargetDef,ThreadPool scanThreadPool,Connection sourceConn,
		String dbType,Map comMap,String userId,int scanWay,RetMsg retMsg,String scanTaskId,
		String templateId ,List eleList,int businessType,String[] owners){
		//liyang
		if(null != YUNNANMOBILE && !"".equals(YUNNANMOBILE) && "Y".equals(YUNNANMOBILE.trim()) && !"HIVE".equalsIgnoreCase(dbType)){//云南移动非HIVE列名扫描
			return scanYunNanByColumnName( scanTask, users, sourceTargetDef, scanThreadPool,sourceConn);
		}else if("HIVE".equalsIgnoreCase(dbType)){//HIVE按列
			return hiveColumnByColumnName(scanTask,sourceTargetDef,scanThreadPool,sourceConn,comMap,userId);
		}
		
		try {
			//comMap定义1
			comMap.put("SCAN_WAY",String.valueOf(scanWay));
			retMsg = readyScanColumn(scanTask, userId, scanTaskId, templateId, scanTask.getScanWay(), retMsg, "DB");
			eleList = retMsg.getEleList();
			String queryColumnSQL = null;
			String querySql = null;
			Helper helper = new Helper();
			int elel = eleList.size();
			try{
				//BUSINESS_TYPE        int not null default 1 comment '扫描业务类型:1通过数据扫描;2通过列名全匹配扫描;3通过列名模糊匹配扫描;
				//4,全表匹配数;5全表匹配率;6部分数据匹配率;7按表扫描匹配数;8按表扫描匹配率;',
				 if(businessType==2||"2".equals(businessType)){
					queryColumnSQL = helper.getSqlByActivityKey(dbType, "GET_EQUAL_COLS_TAB");//通过列名相等匹配获取列信息
					if(null==queryColumnSQL || queryColumnSQL.trim().equals("")){
						
						return 	retMsg.retMsg(retMsg, "7970", "["+dbType+"]数据库[GET_EQUAL_COLS_TAB]通过列名相等获取列信息,获取系统sql为空!");

					}
				}else if(businessType==3||"3".equals(businessType)){
					queryColumnSQL = helper.getSqlByActivityKey(dbType, "GET_LIKE_COLS_TAB");//通过列名模糊匹配获取列信息
					if(null==queryColumnSQL || queryColumnSQL.trim().equals("")){
						
						return 	retMsg.retMsg(retMsg, "7971", "["+dbType+"]数据库[GET_LIKE_COLS_TAB]通过列名模糊匹配获取列信息,获取系统sql为空!");
						
					}
				}else {
					logger.error(dbType+"_retCode=7982;retMessage=扫描业务类型不正确非字段匹配扫描:");
					scanUtil.insertScanErrorInf(scanTaskId,"扫描业务类型不正确非字段匹配扫描", retMsg.getRetMessage(), "DB", userId);
						
					return 	retMsg.retMsg(retMsg, "7982","扫描业务类型不正确非字段匹配扫描:"+retMsg.getRetMessage());
				}
			}catch(Exception e){
				logger.error(dbType+"_retCode=7997;retMessage=获取系统sql异常:"+e.getMessage());
				scanUtil.insertScanErrorInf(scanTask.getScanTaskId(),"获取系统sql异常", e.getMessage(), "DB", userId);
				
				return 	retMsg.retMsg(retMsg, "7997","获取系统sql异常:"+e.getMessage());
			}

			if(null==owners || owners.length<=0){
				logger.error(dbType+"_retCode=7996;retMessage=表用户为空！！");
				
				return 	retMsg.retMsg(retMsg, "7996","表用户为空!");
			}
		
			String owner = "";
			Map eleMap = null;
			List<LinkedHashMap<String, String>> matchingMapList = null;
			LinkedHashMap<String, String> matchingMap = null; 
			String COLUMN_NAME = "";
			
			int ownersl = owners.length;
			for(int i=0;i<ownersl;i++){//遍历表用户
				owner = owners[i];
				for(int j=0;j<elel;j++){
					//----------------start--------
					try{
						eleMap = (Map)eleList.get(j);
						//comMap定义2
						comMap.put("ELEMENT_ID", eleMap.get("elementId").toString());
						comMap.put("SECURITY_RULE_ID", eleMap.get("securityRuleId").toString());
						//获取源表需扫描的列名
						try{
							querySql = queryColumnSQL.replace("$OWNER", owner).replace("$LIKESTR", eleMap.get("columnName").toString());
							logger.info("字段模糊查询SQL语句："+querySql);
							matchingMapList = DBUtils.queryListMap(querySql, sourceConn);
						}catch(Exception e){
							scanUtil.insertScanErrorInf(scanTaskId, querySql, e.getMessage(), "DB", userId);
							logger.error(dbType+"获取"+owner+"用户下的所有匹配字符列名异常:"+e.getMessage());
							
							return 	retMsg.retMsg(retMsg, "7971",dbType+"获取"+owner+"用户下的所有匹配字符列名异常SQL:["+querySql+"]信息:"+e.getMessage());
						}
						
						if(matchingMapList==null||matchingMapList.size()==0){
							retMsg.setRetCode("0000");
							retMsg.setRetMessage(dbType+"获取"+owner+"用户下的所有匹配字符列名信息为空:["+querySql+"]");
							continue;
						}
						List<String> tables = new ArrayList<String>();
						if("2".equalsIgnoreCase(scanTask.getAttribute1())||
								"3".equalsIgnoreCase(scanTask.getAttribute1())){//按表扫描或按文件扫描
							//查询当前任务的当前用户下所有表名
							if("GREENPLUM".equalsIgnoreCase(dbType)
									||"HIVE".equalsIgnoreCase(dbType)){
								//针对gp数据库
								tables = scanTaskTablesMapper.getDistinctTabsByOwnersAndScanTaskId(scanTask.getScanTaskId(),owner);
							}else{
								tables = scanTaskTablesMapper.queryTables(scanTask.getScanTaskId(),owner);
							}
						}
						int matchingMapListl= matchingMapList.size();
						l:
						for(int m=0;m<matchingMapListl;m++){
							matchingMap = (LinkedHashMap)matchingMapList.get(m);
							if(matchingMap.get("COLUMN_NAME")==null||"".equals(matchingMap.get("COLUMN_NAME"))){
								COLUMN_NAME = matchingMap.get("column_name").toString()+"ǎ$MATCHINGCOLUMN";
							}else{
								COLUMN_NAME = matchingMap.get("COLUMN_NAME").toString()+"ǎ$MATCHINGCOLUMN";
							}
							
							logger.debug("str==:"+COLUMN_NAME);
							try{
								String TABLE_NAME =null;
								if(matchingMap.get("TABLE_NAME")==null||"".equals(matchingMap.get("TABLE_NAME"))){
									TABLE_NAME = matchingMap.get("table_name").toString();
								}else{
									TABLE_NAME = matchingMap.get("TABLE_NAME").toString();
								}
								if("2".equalsIgnoreCase(scanTask.getAttribute1())||
										"3".equalsIgnoreCase(scanTask.getAttribute1())){//按表扫描或按文件扫描
									if(!tables.contains(TABLE_NAME)){
										continue;
									}
								}else{
									if("GREENPLUM".equalsIgnoreCase(dbType)){//gp跳过分区子表
										if(GPUtils.isPartTable(sourceConn, owner, TABLE_NAME)){
											continue;
										}
									}
								}
								//查询分区列
								List<String> partCols= null;
								if("DB2".equalsIgnoreCase(dbType)){//针对DB2分区表
									try {
										String sql ="select cast(cast(datapartitionexpression as clob(100)) " +
												"as varchar(100)) partitionkey from syscat.datapartitionexpression " +
												"where tabname='"+TABLE_NAME+"' and tabschema='"+owner+"' with ur";
										partCols = DBUtils.queryListString(sql, sourceConn);
									}catch(Exception e){
										logger.error(dbType+"_retCode=9999;retMessage=获取分区信息失败:"+e.getMessage());
										continue;
									}
								}
								//跳过分区键
								if(null != partCols && partCols.size()>0){
									String colName= (null == matchingMap.get("column_name"))?
											matchingMap.get("COLUMN_NAME").toString():
											matchingMap.get("column_name").toString();
									if(partCols.contains(colName)){
										continue;
									}
								}
								//查询自增列
								List<String> autoIncrements = null;
								String autoSql =  helper.getSqlByActivityKey(dbType, "GET_DATA_BY_TAB");
								autoSql = autoSql.replace("$OWNER", owner).replace("$TABLENAME",TABLE_NAME).replace("$COUNT", "1");
								try {
									autoIncrements = DBUtils.queryAutoCols(autoSql, sourceConn);
								} catch (Exception e) {
									logger.error(dbType+"_retCode=9999;retMessage=获取自增信息失败:"+e.getMessage());
								}
								//跳过自增列
								if(null!= autoIncrements && autoIncrements.size()>0){
									String colName= (null == matchingMap.get("column_name"))?
											matchingMap.get("COLUMN_NAME").toString():
											matchingMap.get("column_name").toString();
									if(autoIncrements.contains(colName)){
										continue;
									}
								}
								// zxs add 2017-3-2
								if(scanTask.getScanWay()==2){//1自动扫描；2手动配置
									ScanResultsMapper srm = (ScanResultsMapper) SpringUtil.getBean("scanResultsMapper");
									List<ScanResults> scanResults= srm.getScanResultsByScanId(scanTaskId);
									if(scanResults.size()>0){
										for(ScanResults scanResult:scanResults){
											//System.out.println(scanResult.getColumnName()+"$MATCHINGCOLUMN");
											if(scanResult.getTableOwner().equals(owner)&&scanResult.getTableName().equals(TABLE_NAME)&&(scanResult.getColumnName()+"ǎ$MATCHINGCOLUMN").equals(COLUMN_NAME)){
												continue l;
												
											}else{
												continue;
												
											}
											
										}
										scanUtil.insertResult(comMap,owner,TABLE_NAME,COLUMN_NAME);
									}else{
										scanUtil.insertResult(comMap,owner,TABLE_NAME,COLUMN_NAME);
									}
								}else{
									scanUtil.insertResult(comMap,owner,TABLE_NAME,COLUMN_NAME);
								}
								// zxs add end 2017-3-2
								
							}catch(Exception e){
								e.printStackTrace();
								scanUtil.insertScanErrorInf(scanTaskId,"扫描结果入库", e.getMessage(), "DB",userId);
								logger.error(dbType+"扫描结果入库异常：："+e.getMessage());
								continue;
							}
						}
					}catch(Exception e){
						scanUtil.insertScanErrorInf(scanTaskId,"用户"+owner+"查询匹配字符"+eleMap.get("columnName").toString().trim()+"列名查询失败", e.getMessage(), "DB",userId);
						logger.error(dbType+"用户"+owner+"查询匹配字符"+eleMap.get("columnName").toString().trim()+"列名查询失败"+e.getMessage());
						continue;
					}
					
				}
				
			}
		
			while(true){
				logger.debug("<"+scanTask.getScanTaskName()+"> check is over ");
				
				if(scanThreadPool.taskQueue.isEmpty() || scanThreadPool.IS_POOL_STOP){
					scanThreadPool.pausableThreadPool.shutdown();
					if(scanThreadPool.pausableThreadPool.isTerminated()){
						ScanTaskManager.scanTaskMap.remove(scanTask.getScanTaskId());//清除掉当前扫描任务的线程池
						break;
					}
				} 
				
				try {
					Thread.sleep(1000);
				} catch (InterruptedException e) {
					e.printStackTrace();
				}
			}
		
			logger.info(dbType+"_retCode=0000;retMessage=扫描完成");
			
			return 	retMsg.retMsg(retMsg, "0000","扫描完成!");
		}catch (Exception e1) {
			// TODO Auto-generated catch block
		   scanUtil.insertScanErrorInf(scanTaskId,"扫描任务失败", e1.getMessage(), "DB",userId);
		   logger.error(dbType+"_retCode=7994;retMessage=数据库扫描任务失败:"+e1.getMessage());
			
		   return retMsg.retMsg(retMsg, "7994","数据库扫描任务失败:"+e1.getMessage());
		   
		}finally{

		}
	
	}
	
/**
 * 通过列注释扫描
 * @param eleList
 * @param templateId
 * @param dbType
 * @param scanTask
 * @param retMsg
 * @param comMap
 * @param scanWay
 * @param userId
 * @param scanTaskId
 * @param businessType
 * @param owners
 * @param sourceConn
 * @param scanThreadPool
 * @return
 */
	protected RetMsg scanColumComment(List eleList,String templateId,String dbType,ScanTask scanTask,RetMsg retMsg,
			Map comMap,int scanWay,String userId,String scanTaskId,int businessType,String[] owners,
			Connection sourceConn,ThreadPool scanThreadPool		){
		//7.通过字段注释信息扫描 1.通过数据扫描 2.通过列名扫描3.通过列名模糊匹配扫描
		//Tzl
		try {
			//comMap定义1
			comMap.put("SCAN_WAY",String.valueOf(scanWay));
			retMsg = readyScan(scanTask, userId, scanTaskId, templateId, scanTask.getScanWay(), retMsg, "DB");
			eleList = retMsg.getEleList();
			String queryCommentColumnSQL = null;
			Helper helper = new Helper();

			int elel = eleList.size();
			try{
				 if(businessType==7||"7".equals(businessType)){
					 queryCommentColumnSQL = helper.getSqlByActivityKey(dbType, "GET_COMMENT_COLS_TAB");//通过列注释信息匹配获取列信息
					if(null==queryCommentColumnSQL || queryCommentColumnSQL.trim().equals("")){
						retMsg.setRetCode("7970");
						retMsg.setRetMessage("["+dbType+"]数据库[GET_COMMENT_COLS_TAB]通过列名相等获取列信息,获取系统sql为空!");
						return retMsg;
					}
				}else {
					logger.error(dbType+"_retCode=9999;retMessage=扫描业务类型不正确非字段注释信息匹配扫描:");
					scanUtil.insertScanErrorInf(scanTaskId,"扫描业务类型不正确非字段注释信息匹配扫描", retMsg.getRetMessage(), "DB", userId);
					retMsg.setRetCode("9999");
					retMsg.setRetMessage("扫描业务类型不正确非字段注释信息匹配扫描:"+retMsg.getRetMessage());
					return retMsg;
				}
			}catch(Exception e){
				logger.error(dbType+"_retCode=7997;retMessage=获取系统sql异常:"+e.getMessage());
				scanUtil.insertScanErrorInf(scanTask.getScanTaskId(),"获取系统sql异常", e.getMessage(), "DB", userId);
				retMsg.setRetCode("7997");
				retMsg.setRetMessage("获取系统sql异常:"+e.getMessage());
				return retMsg;
			}

			if(null==owners || owners.length<=0){
				logger.error(dbType+"_retCode=7996;retMessage=表用户为空！！");
				retMsg.setRetCode("7996");
				retMsg.setRetMessage("表用户为空!");
				return retMsg;
			}
		
			String owner = "";
			List<LinkedHashMap<String, String>> matchingMapList = null;
			LinkedHashMap<String, String> matchingMap = null; 
			String COLUMN_NAME = "";
			
			int ownersl = owners.length;
			for(int i=0;i<ownersl;i++){//遍历表用户
				owner = owners[i];
				for(int j=0;j<elel;j++){
					RuleMatchInf ruleMatchInf = null;
					String querySql = "";
					//----------------start--------
					try{
						ruleMatchInf = (RuleMatchInf)eleList.get(j);
						//comMap定义2
						comMap.put("ELEMENT_ID", ruleMatchInf.getElementId());
						comMap.put("SECURITY_RULE_ID", ruleMatchInf.getRuleId());
						
						//遍历注释信息,拼接sql
						String comments = ruleMatchInf.getAttribute3();
						if(!"".equals(comments) && null != comments){
							String[] likeStrs = comments.split(",");
							for (String likeStr : likeStrs) {
								querySql += queryCommentColumnSQL.replace("$OWNER", owner).replace("$LIKESTR", likeStr)+" UNION ";
							}
							querySql = querySql.substring(0,querySql.lastIndexOf("UNION"));
						}else{ 
							continue;
						}
						//获取源表需扫描的列名
						try{
							matchingMapList = DBUtils.queryListMap(querySql, sourceConn);
						}catch(Exception e){
							scanUtil.insertScanErrorInf(scanTaskId, querySql, e.getMessage(), "DB", userId);
							logger.error(dbType+"获取"+owner+"用户下的所有匹配注释列名异常:"+e.getMessage());
							retMsg.setRetCode("7971");
							retMsg.setRetMessage(dbType+"获取"+owner+"用户下的所有匹配注释列名异常SQL:["+querySql+"]信息:"+e.getMessage());
							return retMsg;
						}
						
						if(matchingMapList==null||matchingMapList.size()==0){
							retMsg.setRetCode("0000");
							retMsg.setRetMessage(dbType+"获取"+owner+"用户下的所有匹配字符列名信息为空:["+querySql+"]");
							continue;
						}
						List<String> tables = new ArrayList<String>();
						if("2".equalsIgnoreCase(scanTask.getAttribute1())||
								"3".equalsIgnoreCase(scanTask.getAttribute1())){//按表扫描或按文件扫描
							//查询当前任务的当前用户下所有表名
							if("GREENPLUM".equalsIgnoreCase(dbType)
									||"HIVE".equalsIgnoreCase(dbType)){
								//针对gp数据库
								tables = scanTaskTablesMapper.getDistinctTabsByOwnersAndScanTaskId(scanTask.getScanTaskId(),owner);
							}else{
								tables = scanTaskTablesMapper.queryTables(scanTask.getScanTaskId(),owner);
							}
						}
						int matchingMapListl= matchingMapList.size();
						l:
						for(int m=0;m<matchingMapListl;m++){
							matchingMap = (LinkedHashMap)matchingMapList.get(m);
							if(matchingMap.get("COLS")==null||"".equals(matchingMap.get("COLS"))){
								COLUMN_NAME = matchingMap.get("cols").toString()+"ǎ$MATCHINGCOLUMN";
							}else{
								COLUMN_NAME = matchingMap.get("COLS").toString()+"ǎ$MATCHINGCOLUMN";
							}
							logger.debug("str==:"+COLUMN_NAME);
							try{
								String TABLE_NAME =null;
								if(matchingMap.get("TABLENAME")==null||"".equals(matchingMap.get("TABLENAME"))){
									TABLE_NAME = matchingMap.get("tablename").toString();
								}else{
									TABLE_NAME = matchingMap.get("TABLENAME").toString();
								}
								if("2".equalsIgnoreCase(scanTask.getAttribute1())||
										"3".equalsIgnoreCase(scanTask.getAttribute1())){//按表扫描或按文件扫描
									if(!tables.contains(TABLE_NAME)){
										continue;
									}
								}else{
									if("GREENPLUM".equalsIgnoreCase(dbType)){//gp跳过分区子表
										if(GPUtils.isPartTable(sourceConn, owner, TABLE_NAME)){
											continue;
										}
									}
								}
								//查询分区列
								List<String> partCols= null;
								if("DB2".equalsIgnoreCase(dbType)){//针对DB2分区表
									try {
										String sql ="select cast(cast(datapartitionexpression as clob(100)) " +
												"as varchar(100)) partitionkey from syscat.datapartitionexpression " +
												"where tabname='"+TABLE_NAME+"' and tabschema='"+owner+"' with ur";
										partCols = DBUtils.queryListString(sql, sourceConn);
									}catch(Exception e){
										logger.error(dbType+"_retCode=9999;retMessage=获取分区信息失败:"+e.getMessage());
										continue;
									}
								}
								//跳过分区键
								if(null != partCols && partCols.size()>0){
									String colName= (null == matchingMap.get("cols"))?
											matchingMap.get("COLS").toString():
											matchingMap.get("cols").toString();
									if(partCols.contains(colName)){
										continue;
									}
								}
								//查询自增列
								List<String> autoIncrements = null;
								String autoSql =  helper.getSqlByActivityKey(dbType, "GET_DATA_BY_TAB");
								autoSql = autoSql.replace("$OWNER", owner).replace("$TABLENAME",TABLE_NAME).replace("$COUNT", "1");
								try {
									autoIncrements = DBUtils.queryAutoCols(autoSql, sourceConn);
								} catch (Exception e) {
									logger.error(dbType+"_retCode=9999;retMessage=获取自增信息失败:"+e.getMessage());
								}
								//跳过自增列
								if(null!= autoIncrements && autoIncrements.size()>0){
									String colName= (null == matchingMap.get("cols"))?
											matchingMap.get("COLS").toString():
											matchingMap.get("cols").toString();
									if(autoIncrements.contains(colName)){
										continue;
									}
								}
								// zxs add 2017-3-2
								if(scanTask.getScanWay()==2){
									ScanResultsMapper srm = (ScanResultsMapper) SpringUtil.getBean("scanResultsMapper");
									List<ScanResults> scanResults= srm.getScanResultsByScanId(scanTaskId);
									if(scanResults.size()>0){
										for(ScanResults scanResult:scanResults){
											//System.out.println(scanResult.getColumnName()+"$MATCHINGCOLUMN");
											if(scanResult.getTableOwner().equals(owner)&&scanResult.getTableName().equals(TABLE_NAME)&&(scanResult.getColumnName()+"ǎ$MATCHINGCOLUMN").equals(COLUMN_NAME)){
												continue l;
												
											}else{
												continue;
												
											}
											
										}
										scanUtil.insertResult(comMap,owner,TABLE_NAME,COLUMN_NAME);
									}else{
										scanUtil.insertResult(comMap,owner,TABLE_NAME,COLUMN_NAME);
									}
								}else{
									scanUtil.insertResult(comMap,owner,TABLE_NAME,COLUMN_NAME);
								}
								// zxs add end 2017-3-2
								
							}catch(Exception e){
								e.printStackTrace();
								scanUtil.insertScanErrorInf(scanTaskId,"扫描结果入库", e.getMessage(), "DB",userId);
								logger.error(dbType+"扫描结果入库异常：："+e.getMessage());
								continue;
							}
						}
					}catch(Exception e){
						scanUtil.insertScanErrorInf(scanTaskId,"用户"+owner+"查询匹配字符"+ruleMatchInf.getAttribute3()+"注释查询失败", e.getMessage(), "DB",userId);
						logger.error(dbType+"用户"+owner+"查询匹配字符"+ruleMatchInf.getAttribute3()+"注释查询失败"+e.getMessage());
						continue;
					}
					
				}
				
			}
		
			while(true){
				logger.debug("<"+scanTask.getScanTaskName()+"> check is over ");
				if(scanThreadPool.taskQueue.isEmpty() || scanThreadPool.IS_POOL_STOP){
					scanThreadPool.pausableThreadPool.shutdown();
					if(scanThreadPool.pausableThreadPool.isTerminated()){
						ScanTaskManager.scanTaskMap.remove(scanTask.getScanTaskId());//清除掉当前扫描任务的线程池
						break;
					}
				} 
				try {
					Thread.sleep(1000);
				} catch (InterruptedException e) {
					e.printStackTrace();
				}
			}
			logger.info(dbType+"_retCode=0000;retMessage=扫描完成");
			
			
			retMsg.setRetCode("0000");
			retMsg.setRetMessage("扫描完成!");
			
			return retMsg;
		
		}catch (Exception e1) {
			// TODO Auto-generated catch block
		   scanUtil.insertScanErrorInf(scanTaskId,"扫描任务失败", e1.getMessage(), "DB",userId);
		   logger.error(dbType+"_retCode=7994;retMessage=数据库扫描任务失败:"+e1.getMessage());
			
		   retMsg.setRetCode("7994");
		   retMsg.setRetMessage("数据库扫描任务失败:"+e1.getMessage());
			
			return retMsg;
		}finally{

		}
	}
	
	/**
	 * 通过数据量扫描
	 * @param eleList
	 * @param templateId
	 * @param dbType
	 * @param scanTask
	 * @param retMsg
	 * @param userId
	 * @param scanTaskId
	 * @param owners
	 * @param sourceConn
	 * @param YUNNANMOBILE
	 * @param scanNumber
	 * @param scanRate
	 * @param sourceTargetId
	 * @param scanWay
	 * @param scanThreadPool
	 * @param scanCount
	 * @param parameter
	 * @return
	 */
	protected RetMsg scanByCount(List eleList,String templateId,String dbType,ScanTask scanTask,RetMsg retMsg,
			String userId,String scanTaskId,String[] owners,Connection sourceConn,String YUNNANMOBILE,
			long scanNumber,long scanRate,String sourceTargetId,long scanWay,ThreadPool  scanThreadPool,
			long scanCount,Parameter parameter,String realPath){

		try {
			
			retMsg = readyScan(scanTask, userId, scanTaskId, templateId, scanTask.getScanWay(), retMsg, "DB");
			if("0000".equals(retMsg.getRetCode())){
				eleList = retMsg.getEleList();
			}else{
				logger.error(dbType+"_retCode=9992;retMessage=扫描准备异常:");
				scanUtil.insertScanErrorInf(scanTaskId,"扫描准备异常", retMsg.getRetMessage(), "DB", userId);
					
				retMsg.setRetCode("9992");
				retMsg.setRetMessage("扫描准备异常:"+retMsg.getRetMessage());
					
				return retMsg;
			}		
			
				//Map sqlMap = null;
			
			String queryTabsSQL = null;
			String queryDataSQL = null;
			
		
			String querySql = null;
			Helper helper = new Helper();
			int datascanType=-1;
			try{
				
				datascanType = scanTask.getAttribute4()!=null&& !"".equals(scanTask.getAttribute4().trim())?
					Integer.parseInt(scanTask.getAttribute4()):1;//1,前n条2,尾n条 3随机
				//sqlMap = helper.getSqlByActivityKey(dataBase, activity);
				queryTabsSQL = helper.getSqlByActivityKey(dbType, "GET_TABS_BY_OWNER");//通过表用户获取表名
			if(datascanType==2){
				//查尾  //GET_DATA_BY_TAB_LAST    //GET_COL_DATA_BY_TAB
				queryDataSQL = helper.getSqlByActivityKey(dbType, "GET_DATA_BY_TAB_LAST");//通过表名获取数据								
			}else if(datascanType==1){
				//查首
				queryDataSQL = helper.getSqlByActivityKey(dbType, "GET_DATA_BY_TAB");//通过表名获取数据				
			}else if(datascanType==3){
				//随机
				queryDataSQL = helper.getSqlByActivityKey(dbType, "GET_DATA_BY_TAB_RANDOM");//通过表名获取数据				
			}else if(datascanType==4){//选择  从N到N1开始。
				
				String start_count = scanTask.getAttribute5();//起始数量
				String end_count = scanTask.getAttribute6();//截止数量
				//SELECT * FROM (SELECT a.*, ROWNUM rn FROM (SELECT * FROM YUW_TEST32.TEST_TAB7) a WHERE ROWNUM <= 100) WHERE rn >= 20
				queryDataSQL = helper.getSqlByActivityKey(dbType, "GET_DATA_BY_TAB_START_END");//通过表名获取数据	
				
				queryDataSQL = queryDataSQL.replace("$END_COUNT", end_count).replace("$START_COUNT", start_count);
			}else{
				queryDataSQL = helper.getSqlByActivityKey(dbType, "GET_DATA_BY_TAB");//通过表名获取数据
			}
				if(null==queryTabsSQL || queryTabsSQL.trim().equals("")){
					retMsg.setRetCode("9970");
					retMsg.setRetMessage("["+dbType+"]数据库[GET_TABS_BY_OWNER]通过表用户获取表名,获取系统sql为空!");
					return retMsg;
				}
				if(null==queryDataSQL || queryDataSQL.trim().equals("")){
					String queryErrorSql = "";
					String errorInfo = "";
					if(datascanType==2){
						queryErrorSql = "GET_DATA_BY_TAB_LAST";
						errorInfo ="暂不支持按后N条扫描！";
					}else if(datascanType==1){
						queryErrorSql = "GET_DATA_BY_TAB";
						errorInfo ="暂不支持按前N条扫描！";
					}else if(datascanType==3){
						queryErrorSql = "GET_DATA_BY_TAB_RANDOM";
						errorInfo ="暂不支持按随机N条扫描！";
					}else if(datascanType==4){
						queryErrorSql = "GET_DATA_BY_TAB_START_END";
						errorInfo ="暂不支持按选择扫描！";
					}else {
						queryErrorSql = "GET_DATA_BY_TAB";
						errorInfo ="暂不支持此种扫描方式，请联系管理员！";
					}
					retMsg.setRetCode("9970");
					retMsg.setRetMessage("["+dbType+"]数据库"+errorInfo);
					return retMsg;
				}
				//queryTabsSQL = (String)sqlMap.get("GET_TABS_BY_OWNER");//通过表用户获取表名
				//queryDataSQL = (String)sqlMap.get("GET_DATA_BY_TAB");//通过表名获取数据
			}catch(Exception e){
				logger.error(dbType+"_retCode=9997;retMessage=获取系统sql异常:"+e.getMessage());
				scanUtil.insertScanErrorInf(scanTask.getScanTaskId(),"获取系统sql异常", e.getMessage(), "DB", userId);
				
				retMsg.setRetCode("9997");
				retMsg.setRetMessage("获取系统sql异常:"+e.getMessage());
				
				return retMsg;
				//e.printStackTrace();
			}
			
			String queryTabSql = "";//执行查询表sql
			List sourceDataList = null;//源数据list
			String eleName = "";//正则表达式
			String rule_id = "";//算法ID
			String element_id = "";//正则表达式ID
			
			if(null==owners || owners.length<=0){
				logger.error(dbType+"_retCode=9996;retMessage=表用户为空！！");
				
				retMsg.setRetCode("9996");
				retMsg.setRetMessage("表用户为空!");
				return retMsg;
			}
		
			String owner = "";
			List<String> tabs = null;
			
			// ExecutorService fixedThreadPool = Executors.newFixedThreadPool(scanTask.getThreadCount());  
			
			//============计算扫描进度Start============================
			
			int all_tabs_length=0;
			int tabs_length=0;
			
			for(int i=0;i<owners.length;i++){//遍历表用户
				owner = owners[i];
				try{//获取owner用户下的所有表名
					querySql = queryTabsSQL.replace("$OWNER",owner);
					
					if("HIVE".equalsIgnoreCase(dbType)){
						DBUtils.executeSql("use "+owner, sourceConn);
					}else if("HIVE_XH".equalsIgnoreCase(dbType)){
						DBUtils.executeSql("use "+owner, sourceConn);
					}
					logger.info(dbType+"获取owner用户下的所有表名SQL:["+querySql+"]");
					if("2".equalsIgnoreCase(scanTask.getAttribute1())
							||"3".equalsIgnoreCase(scanTask.getAttribute1())){//按表查询或者按文件扫描
						if("GREENPLUM".equalsIgnoreCase(dbType)
								||"HIVE".equalsIgnoreCase(dbType)){
							//针对gp数据库
							tabs = scanTaskTablesMapper.getDistinctTabsByOwnersAndScanTaskId(scanTask.getScanTaskId(),owner);
						}else{
							//查询当前任务的当前用户下所有表名
							tabs = scanTaskTablesMapper.queryTables(scanTask.getScanTaskId(),owner);
						}
					}else{
						//System.out.println("YUNNANMOBILE==:"+YUNNANMOBILE);
							tabs = DBUtils.queryListString(querySql, sourceConn);	
						
					}
				}catch(Exception e){
					scanUtil.insertScanErrorInf(scanTaskId,querySql, e.getMessage(), "DB", userId);
					e.printStackTrace();
					logger.error(dbType+"获取owner用户下的所有表名异常:"+e.getMessage());
					retMsg.setRetCode("9971");
					retMsg.setRetMessage(dbType+"获取owner用户下的所有表名异常SQL:["+querySql+"]信息:"+e.getMessage());
					return retMsg;
				}
				if(null==tabs || tabs.size()<=0){
					logger.info(dbType+"表名为空！！");
					continue;
				}else{
					all_tabs_length = tabs.size()+all_tabs_length;
				}
				
			}
			
			scanTask.setSumTotal(all_tabs_length);
			scanTask.setEndDate(null);
			 scanTaskDm.updateByPrimaryKeySelective(scanTask);
			
			//============计算扫描进度End============================
			 
			 Map<String,List<String>> allTableMap = new HashMap<String,List<String>>();
			
			for(int i=0;i<owners.length;i++){//遍历表用户
				owner = owners[i];
				try{//获取owner用户下的所有表名
					querySql = queryTabsSQL.replace("$OWNER",owner);
					
					if("HIVE".equalsIgnoreCase(dbType)){
						DBUtils.executeSql("use "+owner, sourceConn);
					}else if("HIVE_XH".equalsIgnoreCase(dbType)){
						DBUtils.executeSql("use "+owner, sourceConn);
					}
					logger.info(dbType+"获取owner用户下的所有表名SQL:["+querySql+"]");
					if("2".equalsIgnoreCase(scanTask.getAttribute1())
							||"3".equalsIgnoreCase(scanTask.getAttribute1())){//按表查询或者按文件扫描
						if("GREENPLUM".equalsIgnoreCase(dbType)
								||"HIVE".equalsIgnoreCase(dbType)){
							//针对gp数据库
							tabs = scanTaskTablesMapper.getDistinctTabsByOwnersAndScanTaskId(scanTask.getScanTaskId(),owner);
						}else{
							//查询当前任务的当前用户下所有表名
							tabs = scanTaskTablesMapper.queryTables(scanTask.getScanTaskId(),owner);
						}
					}else{
						//System.out.println("YUNNANMOBILE==:"+YUNNANMOBILE);
						//云南移动表
						if(null != YUNNANMOBILE && !"".equals(YUNNANMOBILE) && "Y".equals(YUNNANMOBILE.trim())){//云南移动
							
							YunnanMobileUtil YunnanMobileUtil = new YunnanMobileUtil();
							
							
							HdFstableInfoMapper hdFstableInfoMapper = (HdFstableInfoMapper)SpringUtil.getBean("hdFstableInfoMapper");
							
						//	System.out.println(">>>owner==:["+owner+"]");
							
							hdFstableInfoMapper.deleteHdFstableInfo(scanTask.getScanTaskId(), owner);
							
						List<ScanTable> scanTableList = YunnanMobileUtil.getScanTables(parameter,scanTask.getScanTaskName(),dbType, sourceConn, scanTask.getScanTaskId(), owner);
						
						int fstableCount = fstableinfoMapper.getCount(scanTask.getScanTaskId());
						
						 tabs = new ArrayList<String>();
						
							if(null!=scanTableList ){//返回扫描表信息为空 而且 表结构差异表为空
								//System.out.println("==============scanTableList=.size()=========================="+scanTableList.size());
								logger.info(scanTask.getScanTaskName()+"__scanTableList.size()==:["+scanTableList.size()+"]");
								for(ScanTable scanTable : scanTableList){
								//	System.out.println("===========================START=======================================");
									//System.out.println(">scanTable.getMainTableName()==:"+scanTable.getMainTableName());
								//	System.out.println(">scanTable.getTableType()==:"+scanTable.getTableType());
									//System.out.println(">scanTable.getSubTableName()==:"+scanTable.getSubTableName());
									/*if(!scanTable.getMainTableName().equals("YUW_TEST11")){
										System.out.println("跳过!!!");
										continue;
										
										
									}else{
										System.out.println(">>>>>>>>>"+scanTable.getMainTableName());
									}
									*/
									
									logger.info(scanTask.getScanTaskName()+"__["+owner+"]>scanTable.getMainTableName()==:"+scanTable.getMainTableName()+"||"+
											">scanTable.getSubTableName()==:"+scanTable.getSubTableName()+"||"+">scanTable.getTableType()==:"+scanTable.getTableType());
									HdFstableInfo hdFstableInfo = new HdFstableInfo();
									hdFstableInfo.setId(UUIDUtil.getUUID());
									hdFstableInfo.setTableowner(owner);
									hdFstableInfo.setTaskid(scanTask.getScanTaskId());
									hdFstableInfo.setFtable(scanTable.getMainTableName());
									if(ContantsUtils.YUNNAN_MOBILE_TABLETYPE_COMMON.equals(scanTable.getTableType())){
										tabs.add(scanTable.getMainTableName()+"-_-"+scanTable.getMainTableName());//主表-_-主表
										hdFstableInfo.setStable(scanTable.getMainTableName());
									}else{
										tabs.add(scanTable.getMainTableName()+"-_-"+scanTable.getSubTableName());//主表-_-子表
										hdFstableInfo.setStable(scanTable.getSubTableName());
									}
									
									hdFstableInfoMapper.insertSelective(hdFstableInfo);
									
								}
								
							}else{
								//扫描失败!!!
								logger.error(scanTask.getScanTaskName()+"表用户["+owner+"]扫描表为空  scanNameIsNull!!");
							//	retMsg.setRetCode("9999");
							//	retMsg.setRetMessage(dbType+"表结构不一致!!");
								//return retMsg;
							}
							
						//	tabs = DBUtils.queryListString(querySql, sourceConn);
						}else{
							tabs = DBUtils.queryListString(querySql, sourceConn);	
						}
						
					}
				}catch(Exception e){
					scanUtil.insertScanErrorInf(scanTaskId,querySql, e.getMessage(), "DB", userId);
					e.printStackTrace();
					logger.error(dbType+"获取owner用户下的所有表名异常:"+e.getMessage());
					retMsg.setRetCode("9971");
					retMsg.setRetMessage(dbType+"获取owner用户下的所有表名异常SQL:["+querySql+"]信息:"+e.getMessage());
					return retMsg;
					//continue;
					//retMap.put("retCode","9995");
					//retMap.put("retMessage","获取owner用户下的所有表名异常");
					//return retMap;
				}
				//排除指定表
				String viewSuffixs = ParamUtil.getParamValue("HIVE_SCAN_FILTER_VIEW_SUFFIX");
				String viewPrefixs = ParamUtil.getParamValue("HIVE_SCAN_FILTER_VIEW_PREFIX");

				Iterator<String> iterator = tabs.iterator();
			        while(iterator.hasNext()) {
			        	String table=iterator.next();
			        	if ("HIVE".equalsIgnoreCase(dbType)) {
							if (viewSuffixs != null) {
								boolean b = false;
								for (String viewSuffix : viewSuffixs.split(",")) {
									if (table.endsWith(viewSuffix)) {
										b = true;
										break;
									}
								}
								if (b) {
									logger.info(viewSuffixs+"扫描去除表或视图："+table);
									//continue;
									  iterator.remove();
								}
							}
							
							if (viewPrefixs != null) {
								boolean b = false;
								for (String viewPrefix : viewPrefixs.split(",")) {
									if (table.startsWith(viewPrefix)) {
										b = true;
										break;
									}
								}
								if (b) {
									logger.info(viewPrefixs+"扫描去除表或视图："+table);
									//continue;
									  iterator.remove();
								}
							}
						}  	
			        	
			        }
				allTableMap.put(owner, tabs);
				
				if(null==tabs || tabs.size()<=0){
					logger.info(dbType+"表名为空！！");
					continue;
				}
				
				SourceTargetDef  sourceTargetDef = getsourceTargeDefById(sourceTargetId,null);
						
				int tab_size = tabs.size();
				
				
				String SCAN_ISNOTNULL = ParamUtil.getParamValue("SCAN_ISNOTNULL");//扫描排空！
				SCAN_ISNOTNULL = null == SCAN_ISNOTNULL ?"N":SCAN_ISNOTNULL;
			
				//----------------------列级扫描-排除-空---------------------------START------------------------------------------
				
				if("Y".equals(SCAN_ISNOTNULL.trim()) && "ORACLE".equals(dbType)){
					/**$columnName
					 * GET_COL_DATA_BY_TAB_RANDOM    $ALL_COUNT  $COUNT  
					 * GET_COL_DATA_BY_TAB            $COUNT
					 * GET_COL_DATA_BY_TAB_START_END  $END_COUNT    $START_COUNT  
					 */
					String colQuerySql = "";
					
					if(datascanType==2){//查尾  GET_DATA_BY_TAB_LAST
						colQuerySql = helper.getSqlByActivityKey(dbType, "GET_COL_DATA_BY_TAB");//通过表名获取数据
					}else if(datascanType==1){//查首
						colQuerySql = helper.getSqlByActivityKey(dbType, "GET_COL_DATA_BY_TAB");//通过表名获取数据
					}else if(datascanType==3){//随机
						colQuerySql = helper.getSqlByActivityKey(dbType, "GET_COL_DATA_BY_TAB_RANDOM");//通过表名获取数据
					}else if(datascanType==4){//选择  从N到N1开始。
						colQuerySql = helper.getSqlByActivityKey(dbType, "GET_COL_DATA_BY_TAB_START_END");//通过表名获取数据
					}
					//select "$columnName" from $tableOwner.$tableName WHERE 1 = 1 AND $columnName IS NOT NULL
					
					String start_count = scanTask.getAttribute5();//起始数量
					String end_count = scanTask.getAttribute6();//截止数量
					 /* GET_COL_DATA_BY_TAB_RANDOM    $ALL_COUNT  $COUNT  
					 * GET_COL_DATA_BY_TAB            $COUNT
					 * GET_COL_DATA_BY_TAB_START_END  $END_COUNT    $START_COUNT
					 */  
					colQuerySql = colQuerySql.replace("$END_COUNT", end_count).replace("$START_COUNT",start_count);
					colQuerySql = colQuerySql.replace("$COUNT", String.valueOf(scanCount));
					
					String all_count = ParamUtil.getParamValue("SCAN_ALL_COUNT");
					String all_count1 = (null!=all_count?all_count:"1000000");
					colQuerySql = colQuerySql.replace("$ALL_COUNT", all_count1);
					long l =0;
					for(int n=0;n<tab_size;n++){
						tabs_length++;
					
						if("GREENPLUM".equalsIgnoreCase(dbType)){//gp跳过分区子表
							if(GPUtils.isPartTable(sourceConn, owner, tabs.get(n))){
								continue;
							}
						}
						
						String colSql = "select * from \""+owner+"\".\""+tabs.get(n)+"\" where 1=2";
						logger.info("获取列名sql=："+colSql);
						//<columnName, colDataTypeName>
						String colQuerySql2 = colQuerySql.replace("$OWNER", owner).replace("$TABLENAME",tabs.get(n));
						
						Map<String,String> ummatchMap = DBUtils.queryColMap(colSql, sourceConn);
						
						
					   for (Map.Entry<String, String> entry : ummatchMap.entrySet()) {  
						     l++;
					       logger.info("Key = " + entry.getKey() + ", Value = " + entry.getValue());  
					       
					     String  colQuerySql1 =  colQuerySql2.replace("$columnName", entry.getKey());
					     
					     logger.info("colQuerySql1 = " +colQuerySql1);  
					       
					     //  querySql = querySql.replace("*", newChar);
					       DBColIsNotNullScanThread DBScanThread = new DBColIsNotNullScanThread(l,tabs.get(n),scanCount,
									 eleList, scanTaskId, owner, scanNumber, scanRate,
									 userId, dbType, sourceTargetId,colQuerySql1,scanWay,scanThreadPool,scanTask.getBusinessType(),sourceTargetDef,scanTask);
							//fixedThreadPool.execute(DBScanThread);
							scanThreadPool.addExecuteTask(DBScanThread);
					     
					   }  
						   
						   
						
						
					}
				}
				//----------------------列级扫描-排除-空-----------------------------END------------------------------------------
				else{
					//----------------------表级扫描-----------------------------START------------------------------------------

					for(int n=0;n<tab_size;n++){
						tabs_length++;
					//	scanTask.setCompleteTotal(tabs_length);
					//	scanTaskDm.updateByPrimaryKeySelective(scanTask);
						//----------------start--------
						if("GREENPLUM".equalsIgnoreCase(dbType)){//gp跳过分区子表
							if(GPUtils.isPartTable(sourceConn, owner, tabs.get(n))){
								continue;
							}
						}
						//遍历表名
						//tableName = tabs.get(n);
						//queryTabSql =  "select * from "+owner+"."+tabs.get(n)+" where rownum<="+scanCount;
						//SELECT * FROM $TABLENAME WHERE ROWNUM<=$COUNT
						//获取源表需扫描的数据
						try{
							if(null != YUNNANMOBILE && !"".equals(YUNNANMOBILE) && "Y".equals(YUNNANMOBILE.trim())){//云南移动
								querySql = queryDataSQL.replace("$OWNER", owner).replace("$TABLENAME",tabs.get(n).split("-_-")[1]).replace("$COUNT", String.valueOf(scanCount));
							}else{
								querySql = queryDataSQL.replace("$OWNER", owner).replace("$TABLENAME",tabs.get(n)).replace("$COUNT", String.valueOf(scanCount));
							}
							//sourceDataList = DBUtils.queryListMap(querySql,sourceConn);
						}catch(Exception e){
							scanUtil.insertScanErrorInf(scanTaskId, querySql, e.getMessage(), "DB", userId);
							logger.error(dbType+"获取表数据异常:"+e.getMessage());
							continue;
							//retMap.put("retCode","9995");
							//retMap.put("retMessage","获取owner用户下的所有表名异常");
							//return retMap;
						}
						//云南移动
						if(null != YUNNANMOBILE && !"".equals(YUNNANMOBILE) && "Y".equals(YUNNANMOBILE.trim())){//云南移动
							YunNanMobileDBScanThread DBScanThread = new YunNanMobileDBScanThread(n,tabs.get(n).split("-_-")[1],scanCount,
									 eleList, scanTaskId, owner, scanNumber, scanRate,
									 userId, dbType, sourceTargetId,querySql,scanWay,scanThreadPool,scanTask.getBusinessType(),tabs.get(n).split("-_-")[0],sourceTargetDef);
							//fixedThreadPool.execute(DBScanThread);
							scanThreadPool.addExecuteTask(DBScanThread);
						}else{
							DBScanThread DBScanThread = new DBScanThread(n,tabs.get(n),scanCount,
									 eleList, scanTaskId, owner, scanNumber, scanRate,
									 userId, dbType, sourceTargetId,querySql,scanWay,scanThreadPool,scanTask.getBusinessType(),sourceTargetDef,scanTask,realPath);
							//fixedThreadPool.execute(DBScanThread);
							scanThreadPool.addExecuteTask(DBScanThread);
						}
					}
				
					//----------------------表级扫描-----------------------------END------------------------------------------
					
					
				}
			}
		
			while(true){
				logger.debug("<"+scanTask.getScanTaskName()+"> check is over ");
				
				if(scanThreadPool.taskQueue.isEmpty() || scanThreadPool.IS_POOL_STOP){
					scanThreadPool.pausableThreadPool.shutdown();
					if(scanThreadPool.pausableThreadPool.isTerminated()){
						ScanTaskManager.scanTaskMap.remove(scanTask.getScanTaskId());//清除掉当前扫描任务的线程池
						break;
					}
				} 
				
				try {
					Thread.sleep(1000);
				} catch (InterruptedException e) {
					e.printStackTrace();
				}
			}
			
			//------------------非敏感字段记录-----------start--------------------------------------
			
			String SCAN_UNSENSITIVITY_INSERT = ParamUtil.getParamValue("SCAN_UNSENSITIVITY_INSERT");
			
			if(null == SCAN_UNSENSITIVITY_INSERT || "".equals(SCAN_UNSENSITIVITY_INSERT.trim())){
				SCAN_UNSENSITIVITY_INSERT = "N";
			}
			
			if("Y".equalsIgnoreCase(SCAN_UNSENSITIVITY_INSERT.toLowerCase())){

				if(null != allTableMap){
					Connection sourceConn1= null;
					try {
					ConnectionBroker conBro = new ConnectionBroker();
					sourceConn1 = conBro.makeConnection(sourceTargetId,"");
					 for (Map.Entry<String,List<String>> entry : allTableMap.entrySet()) {  
						 logger.info("entry.getKey()==:"+entry.getKey());
						String tableOwner = entry.getKey();
						List<String> tableNames = entry.getValue();
							Map comMap = new HashMap();
							ScanUtil scanUtil = new ScanUtil();
							comMap.put("scanTaskId", scanTaskId);
							comMap.put("create_by", userId);
							comMap.put("SCAN_WAY",scanWay);
							comMap.put("SECURITY_RULE_ID", "");
							comMap.put("ELEMENT_ID", "");
							 String sql = helper.getSqlByActivityKey(dbType,"GET_COLUMN_NAMES_BY_OWNER_AND_OWNER");
							if(null!=tableNames && tableNames.size()>=0){
								for(String tableName1:tableNames){
									
									String sql1 = sql.replace("$OWNER", tableOwner).replace("$TABLE_NAME", tableName1);	
									logger.info("获取列名sql=："+sql1);
									
									if("HIVE".equalsIgnoreCase(dbType) || "HIVE_XH".equalsIgnoreCase(dbType)){
										
										try {
											
											String sql2 = sql1.split(";")[0];
											logger.info("获取列名sql2=："+sql2);
											String sql3 = sql1.split(";")[1];
											logger.info("获取列名sql3=："+sql3);
											DBUtils.executeSql(sql2, sourceConn1);
											List<String> list = DBUtils.queryListString(sql, sourceConn1);
											Map<String,String> ummatchMap = DBUtils.queryColMap3(sql3, sourceConn1);
											scanUtil.insertUnmatchResult(ummatchMap,tableOwner,tableName1,comMap);
											logger.info("获取列名sql=："+tableName1+"结束！");
											} catch (Exception e) {
												logger.error(tableOwner+":"+tableName1+"，获取非敏感列异常");
												e.printStackTrace();
											}
										
									}else{
										try {
											
											Map<String,String> ummatchMap = DBUtils.queryColMap3(sql1, sourceConn1);
											scanUtil.insertUnmatchResult(ummatchMap,tableOwner,tableName1,comMap);
											logger.info("获取列名sql=："+tableName1+"结束！");
											} catch (Exception e) {
												logger.error(tableOwner+":"+tableName1+"，获取非敏感列异常");
												e.printStackTrace();
											}
										
									}
									
									
									
									
									
								}
							}
						/* UnSensitiveDBScanThread UnSensitiveDBScanThread = new UnSensitiveDBScanThread(entry.getKey(),entry.getValue(),sourceTargetId
									,userId,scanTaskId,scanWay);
						 Thread thread = new Thread(UnSensitiveDBScanThread);
						 thread.start();*/
						// UnSensitiveDBScanThread.run();
						/*	MyThread myThread = new MyThread(); 
							Thread thread = new Thread(myThread); 
							thread.start(); */
							
					   }  
					 
					}catch(Exception e){
						e.printStackTrace();
					}finally{
						if(null!=sourceConn1){
							try {
								sourceConn1.close();
							} catch (SQLException e) {
								// TODO Auto-generated catch block
								e.printStackTrace();
							}	
						}
						
					}
				}
				
			}else{
				logger.info("非敏感字段不做记录！");
			}
			//------------------非敏感字段记录-----------end--------------------------------------
		
			logger.info(dbType+"_retCode=0000;retMessage=扫描完成");
			
			retMsg.setRetCode("0000");
			retMsg.setRetMessage("扫描完成!");
			
			return retMsg;
		
	   } catch (Exception e1) {
			// TODO Auto-generated catch block
		   scanUtil.insertScanErrorInf(scanTaskId,"扫描任务失败", e1.getMessage(), "DB",userId);
		   logger.error(dbType+"_retCode=9994;retMessage=数据库扫描任务失败:"+e1.getMessage());
			
		   retMsg.setRetCode("9994");
		   retMsg.setRetMessage("数据库扫描任务失败:"+e1.getMessage());
			
			return retMsg;
		}finally{
			scanThreadPool.destroyPool();
		}
	
	}
	
	protected RetMsg scanMongoDBByCount(List eleList,String templateId,String dbType,ScanTask scanTask,RetMsg retMsg,
			String userId,String scanTaskId,String[] owners,MongoDbConnection sourceConn,String YUNNANMOBILE,
			long scanNumber,long scanRate,String sourceTargetId,long scanWay,ThreadPool  scanThreadPool,
			long scanCount,Parameter parameter){

		try {
			
			retMsg = readyScan(scanTask, userId, scanTaskId, templateId, scanTask.getScanWay(), retMsg, "DB");
			if("0000".equals(retMsg.getRetCode())){
				eleList = retMsg.getEleList();
			}else{
				logger.error(dbType+"_retCode=9992;retMessage=扫描准备异常:");
				scanUtil.insertScanErrorInf(scanTaskId,"扫描准备异常", retMsg.getRetMessage(), "DB", userId);
					
				retMsg.setRetCode("9992");
				retMsg.setRetMessage("扫描准备异常:"+retMsg.getRetMessage());
					
				return retMsg;
			}		
	
			if(null==owners || owners.length<=0){
				logger.error(dbType+"_retCode=9996;retMessage=表用户为空！！");
				
				retMsg.setRetCode("9996");
				retMsg.setRetMessage("表用户为空!");
				return retMsg;
			}
			String owner = "";
			List<String> tabs = null;
			int all_tabs_length=0;
			for(int i=0;i<owners.length;i++){//遍历表用户
				owner = owners[i];
				try{//获取owner用户下的所有表名
					/*querySql = queryTabsSQL.replace("$OWNER",owner);
					
					if("HIVE".equalsIgnoreCase(dbType)){
						DBUtils.executeSql("use "+owner, sourceConn);
					}else if("HIVE_XH".equalsIgnoreCase(dbType)){
						DBUtils.executeSql("use "+owner, sourceConn);
					}
					logger.info(dbType+"获取owner用户下的所有表名SQL:["+querySql+"]");
					*/
					/*if("2".equalsIgnoreCase(scanTask.getAttribute1())
							||"3".equalsIgnoreCase(scanTask.getAttribute1())){//按表查询或者按文件扫描
						if("GREENPLUM".equalsIgnoreCase(dbType)
								||"HIVE".equalsIgnoreCase(dbType)){
							//针对gp数据库
							tabs = scanTaskTablesMapper.getDistinctTabsByOwnersAndScanTaskId(scanTask.getScanTaskId(),owner);
						}else{
							//查询当前任务的当前用户下所有表名
							tabs = scanTaskTablesMapper.queryTables(scanTask.getScanTaskId(),owner);
						}
					}else{
						//System.out.println("YUNNANMOBILE==:"+YUNNANMOBILE);
							tabs = DBUtils.queryListString(querySql, sourceConn);	
						
					}*/
					tabs =MongoDBUtils.getMongoCols(sourceConn,owner);
				}catch(Exception e){
					scanUtil.insertScanErrorInf(scanTaskId,"", e.getMessage(), "DB", userId);
					e.printStackTrace();
					logger.error(dbType+"获取owner用户下的所有表名异常:"+e.getMessage());
					retMsg.setRetCode("9971");
					retMsg.setRetMessage(dbType+"获取owner用户下的所有表名异常SQL:信息:"+e.getMessage());
					return retMsg;
				}
				if(null==tabs || tabs.size()<=0){
					logger.info(dbType+"表名为空！！");
					continue;
				}else{
					all_tabs_length = tabs.size()+all_tabs_length;
				}
				
			}
			
			scanTask.setSumTotal(all_tabs_length);
			scanTask.setEndDate(null);
			 scanTaskDm.updateByPrimaryKeySelective(scanTask);
			
			for(int i=0;i<owners.length;i++){//遍历表用户
				owner = owners[i];
				try{//获取owner用户下的所有表名
					if("2".equalsIgnoreCase(scanTask.getAttribute1())
							||"3".equalsIgnoreCase(scanTask.getAttribute1())){//按表查询或者按文件扫描
					
							//查询当前任务的当前用户下所有表名
							tabs = scanTaskTablesMapper.queryTables(scanTask.getScanTaskId(),owner);
					}else{
						tabs =MongoDBUtils.getMongoCols(sourceConn,owner);
						
					}
				}catch(Exception e){
					scanUtil.insertScanErrorInf(scanTaskId,"", e.getMessage(), "DB", userId);
					e.printStackTrace();
					logger.error(dbType+"获取owner用户下的所有表名异常:"+e.getMessage());
					retMsg.setRetCode("9971");
					retMsg.setRetMessage(dbType+"获取owner用户下的所有表名异常SQL:信息:"+e.getMessage());
					return retMsg;
				}
				
				if(null==tabs || tabs.size()<=0){
					logger.info(dbType+"表名为空！！");
					continue;
				}
				SourceTargetDef  sourceTargetDef = getsourceTargeDefById(sourceTargetId,null);
				int tab_size = tabs.size();
				for(int n=0;n<tab_size;n++){
					MongDBScanThread DBScanThread = new MongDBScanThread(n,tabs.get(n),scanCount,
								 eleList, scanTaskId, owner, scanNumber, scanRate,
								 userId, dbType, sourceTargetId,scanWay,scanThreadPool,scanTask.getBusinessType(),sourceTargetDef);
						scanThreadPool.addExecuteTask(DBScanThread);
					
				}
			}
		
			while(true){
				logger.info("<"+scanTask.getScanTaskName()+"> check is over ");
				
				if(scanThreadPool.taskQueue.isEmpty() || scanThreadPool.IS_POOL_STOP){
					scanThreadPool.pausableThreadPool.shutdown();
					if(scanThreadPool.pausableThreadPool.isTerminated()){
						ScanTaskManager.scanTaskMap.remove(scanTask.getScanTaskId());//清除掉当前扫描任务的线程池
						break;
					}
				} 
				
				try {
					Thread.sleep(1000);
				} catch (InterruptedException e) {
					e.printStackTrace();
				}
			}
		
			logger.info(dbType+"_retCode=0000;retMessage=扫描完成");
			
			retMsg.setRetCode("0000");
			retMsg.setRetMessage("扫描完成!");
			
			return retMsg;
		
	   } catch (Exception e1) {
			// TODO Auto-generated catch block
		   scanUtil.insertScanErrorInf(scanTaskId,"扫描任务失败", e1.getMessage(), "DB",userId);
		   logger.error(dbType+"_retCode=9994;retMessage=数据库扫描任务失败:"+e1.getMessage());
			
		   retMsg.setRetCode("9994");
		   retMsg.setRetMessage("数据库扫描任务失败:"+e1.getMessage());
			
			return retMsg;
		}finally{
			scanThreadPool.destroyPool();
		}
	
	}	
	protected RetMsg scanHbaseByCount(List eleList,String templateId,String dbType,ScanTask scanTask,RetMsg retMsg,
			String userId,String scanTaskId,String[] owners,HbaseConnection sourceConn,String YUNNANMOBILE,
			long scanNumber,long scanRate,String sourceTargetId,long scanWay,ThreadPool  scanThreadPool,
			long scanCount,Parameter parameter){

		 Map<String,List<String>> allTableMap = new HashMap<String,List<String>>();

		try {
			
			retMsg = readyScan(scanTask, userId, scanTaskId, templateId, scanTask.getScanWay(), retMsg, "DB");
			if("0000".equals(retMsg.getRetCode())){
				eleList = retMsg.getEleList();
			}else{
				logger.error(dbType+"_retCode=9992;retMessage=扫描准备异常:");
				scanUtil.insertScanErrorInf(scanTaskId,"扫描准备异常", retMsg.getRetMessage(), "DB", userId);
					
				retMsg.setRetCode("9992");
				retMsg.setRetMessage("扫描准备异常:"+retMsg.getRetMessage());
					
				return retMsg;
			}		
	
			if(null==owners || owners.length<=0){
				logger.error(dbType+"_retCode=9996;retMessage=表用户为空！！");
				
				retMsg.setRetCode("9996");
				retMsg.setRetMessage("表用户为空!");
				return retMsg;
			}
			String owner = "";
			List<String> tabs = null;
			int all_tabs_length=0;
			for(int i=0;i<owners.length;i++){//遍历表用户
				owner = owners[i];
				try{//获取owner用户下的所有表名
					/*querySql = queryTabsSQL.replace("$OWNER",owner);
					
					if("HIVE".equalsIgnoreCase(dbType)){
						DBUtils.executeSql("use "+owner, sourceConn);
					}else if("HIVE_XH".equalsIgnoreCase(dbType)){
						DBUtils.executeSql("use "+owner, sourceConn);
					}
					logger.info(dbType+"获取owner用户下的所有表名SQL:["+querySql+"]");
					*/
					/*if("2".equalsIgnoreCase(scanTask.getAttribute1())
							||"3".equalsIgnoreCase(scanTask.getAttribute1())){//按表查询或者按文件扫描
						if("GREENPLUM".equalsIgnoreCase(dbType)
								||"HIVE".equalsIgnoreCase(dbType)){
							//针对gp数据库
							tabs = scanTaskTablesMapper.getDistinctTabsByOwnersAndScanTaskId(scanTask.getScanTaskId(),owner);
						}else{
							//查询当前任务的当前用户下所有表名
							tabs = scanTaskTablesMapper.queryTables(scanTask.getScanTaskId(),owner);
						}
					}else{
						//System.out.println("YUNNANMOBILE==:"+YUNNANMOBILE);
							tabs = DBUtils.queryListString(querySql, sourceConn);	
						
					}*/
					tabs =HbaseUtils.getTables(sourceConn,owner);
					
					allTableMap.put(owner, tabs);
					
				}catch(Exception e){
					scanUtil.insertScanErrorInf(scanTaskId,"", e.getMessage(), "DB", userId);
					e.printStackTrace();
					logger.error(dbType+"获取owner用户下的所有表名异常:"+e.getMessage());
					retMsg.setRetCode("9971");
					retMsg.setRetMessage(dbType+"获取owner用户下的所有表名异常SQL:信息:"+e.getMessage());
					return retMsg;
				}
				if(null==tabs || tabs.size()<=0){
					logger.info(dbType+"表名为空！！");
					continue;
				}else{
					all_tabs_length = tabs.size()+all_tabs_length;
				}
				
			}
			
			scanTask.setSumTotal(all_tabs_length);
			scanTask.setEndDate(null);
			 scanTaskDm.updateByPrimaryKeySelective(scanTask);
			
			for(int i=0;i<owners.length;i++){//遍历表用户
				owner = owners[i];
				try{//获取owner用户下的所有表名
					if("2".equalsIgnoreCase(scanTask.getAttribute1())
							||"3".equalsIgnoreCase(scanTask.getAttribute1())){//按表查询或者按文件扫描
					
							//查询当前任务的当前用户下所有表名
							tabs = scanTaskTablesMapper.queryTables(scanTask.getScanTaskId(),owner);
					}else{
						tabs =HbaseUtils.getTables(sourceConn,owner);;
						
					}
				}catch(Exception e){
					scanUtil.insertScanErrorInf(scanTaskId,"", e.getMessage(), "DB", userId);
					e.printStackTrace();
					logger.error(dbType+"获取owner用户下的所有表名异常:"+e.getMessage());
					retMsg.setRetCode("9971");
					retMsg.setRetMessage(dbType+"获取owner用户下的所有表名异常SQL:信息:"+e.getMessage());
					return retMsg;
				}
				
				if(null==tabs || tabs.size()<=0){
					logger.info(dbType+"表名为空！！");
					continue;
				}
				SourceTargetDef  sourceTargetDef = getsourceTargeDefById(sourceTargetId,null);
				int tab_size = tabs.size();
				for(int n=0;n<tab_size;n++){
					HbaseScanThread DBScanThread = new HbaseScanThread(n,tabs.get(n),scanCount,
								 eleList, scanTaskId, owner, scanNumber, scanRate,
								 userId, dbType, sourceTargetId,scanWay,scanThreadPool,scanTask.getBusinessType(),sourceTargetDef);
						scanThreadPool.addExecuteTask(DBScanThread);
					
				}
			}
		
			while(true){
				logger.info("<"+scanTask.getScanTaskName()+"> check is over ");
				
				if(scanThreadPool.taskQueue.isEmpty() || scanThreadPool.IS_POOL_STOP){
					scanThreadPool.pausableThreadPool.shutdown();
					if(scanThreadPool.pausableThreadPool.isTerminated()){
						ScanTaskManager.scanTaskMap.remove(scanTask.getScanTaskId());//清除掉当前扫描任务的线程池
						break;
					}
				} 
				
				try {
					Thread.sleep(1000);
				} catch (InterruptedException e) {
					e.printStackTrace();
				}
			}
	//------------------非敏感字段记录-----------start--------------------------------------
			
			String SCAN_UNSENSITIVITY_INSERT = ParamUtil.getParamValue("SCAN_UNSENSITIVITY_INSERT");
			
			if(null == SCAN_UNSENSITIVITY_INSERT || "".equals(SCAN_UNSENSITIVITY_INSERT.trim())){
				SCAN_UNSENSITIVITY_INSERT = "N";
			}
			
			if("Y".equalsIgnoreCase(SCAN_UNSENSITIVITY_INSERT.toLowerCase())){

				if(null != allTableMap){
					Connection sourceConn1= null;
					try {
					
					
					 for (Map.Entry<String,List<String>> entry : allTableMap.entrySet()) {  
						 logger.info("entry.getKey()==:"+entry.getKey());
						String tableOwner = entry.getKey();
						List<String> tableNames = entry.getValue();
							Map comMap = new HashMap();
							ScanUtil scanUtil = new ScanUtil();
							comMap.put("scanTaskId", scanTaskId);
							comMap.put("create_by", userId);
							comMap.put("SCAN_WAY",scanWay);
							comMap.put("SECURITY_RULE_ID", "");
							comMap.put("ELEMENT_ID", "");

							if(null!=tableNames && tableNames.size()>=0){
								for(String tableName1:tableNames){
									try {
										ArrayList<String> columnNameList = HbaseUtils.getColnames(sourceConn,tableOwner,tableName1);
									scanUtil.insertUnmatchHbaseResult(columnNameList,tableOwner,tableName1,comMap);
									logger.info("获取列名sql=："+tableName1+"结束！");
									} catch (Exception e) {
										logger.error(tableOwner+":"+tableName1+"，获取非敏感列异常");
										e.printStackTrace();
									}
								}
							}
						/* UnSensitiveDBScanThread UnSensitiveDBScanThread = new UnSensitiveDBScanThread(entry.getKey(),entry.getValue(),sourceTargetId
									,userId,scanTaskId,scanWay);
						 Thread thread = new Thread(UnSensitiveDBScanThread);
						 thread.start();*/
						// UnSensitiveDBScanThread.run();
						/*	MyThread myThread = new MyThread(); 
							Thread thread = new Thread(myThread); 
							thread.start(); */
							
					   }  
					 
					}catch(Exception e){
						e.printStackTrace();
					}finally{
						if(null!=sourceConn1){
							try {
								sourceConn1.close();
							} catch (SQLException e) {
								// TODO Auto-generated catch block
								e.printStackTrace();
							}	
						}
						
					}
				}
				
			}else{
				logger.info("非敏感字段不做记录！");
			}
			//------------------非敏感字段记录-----------end--------------------------------------
			
			
		
			logger.info(dbType+"_retCode=0000;retMessage=扫描完成");
			
			retMsg.setRetCode("0000");
			retMsg.setRetMessage("扫描完成!");
			
			return retMsg;
		
	   } catch (Exception e1) {
			// TODO Auto-generated catch block
		   scanUtil.insertScanErrorInf(scanTaskId,"扫描任务失败", e1.getMessage(), "DB",userId);
		   logger.error(dbType+"_retCode=9994;retMessage=数据库扫描任务失败:"+e1.getMessage());
			
		   retMsg.setRetCode("9994");
		   retMsg.setRetMessage("数据库扫描任务失败:"+e1.getMessage());
			
			return retMsg;
		}finally{
			scanThreadPool.destroyPool();
		}
	
	}
	

	
}
