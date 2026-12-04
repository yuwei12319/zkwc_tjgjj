package com.zhhr.service_cli.imp;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.text.ParsePosition;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javax.annotation.Resource;

import net.sf.json.JSONObject;

import org.apache.log4j.Logger;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import com.as400.utils.As400Broker;
import com.core.mask.bean.TaskMsg;
import com.core.scan.ScanTaskManager;
import com.core.utils.ConnectionBroker;
import com.core.utils.Helper;
import com.greenplum.utils.GPUtils;
import com.zhhr.dao.ElementSearchDetailsMapper;
import com.zhhr.dao.ScanColRelationalMapper;
import com.zhhr.dao.ScanResultsDetailMapper;
import com.zhhr.dao.ScanResultsMapper;
import com.zhhr.dao.ScanTaskErrorInfMapper;
import com.zhhr.dao.ScanTaskMapper;
import com.zhhr.dao.ScanTaskTablesMapper;
import com.zhhr.dao.ScanTemplateMapper;
import com.zhhr.dao.SecurityRulesMapper;
import com.zhhr.dao.SourceTargetDefMapper;
import com.zhhr.dao.TaskMapper;
import com.zhhr.dao.TemplateRelationMapper;
import com.zhhr.entity.ElementSearchDetails;
import com.zhhr.entity.ScanColRelational;
import com.zhhr.entity.ScanResults;
import com.zhhr.entity.ScanResultsDetail;
import com.zhhr.entity.ScanTask;
import com.zhhr.entity.ScanTaskTables;
import com.zhhr.entity.ScanTemplate;
import com.zhhr.entity.SecurityRules;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.Task;
import com.zhhr.entity.Users;
import com.zhhr.service_cli.ShellScanService;
import com.zhhr.util.DictUtil;
import com.zhhr.util.ExcelUtil;
import com.zhhr.util.JdbcUtil;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.SpringUtil;
import com.zhhr.util.UUIDUtil;
import com.zhhr.vo.DbLink;
import com.zhhr.vo.ScanResultConfErrorInfBean;
import com.zhhr.vo.ScanResultsBean;
import com.zhhr.vo.ScanResultsList;
import com.zhhr.vo.ScanTaskAllInfo;
import com.zhhr.vo.ScanTaskBean;
import com.zhhr.vo.ScanTimedVo;

/**
 * @author yuwei
 *
 *2016-12-15 上午10:20:24
 */

@Service("shellScanService")
public class ShellScanServiceImpl implements ShellScanService {

	private static Logger logger = Logger.getLogger(ShellScanServiceImpl.class);
	
	@Resource
	private ScanTaskMapper scanTaskMapper = (ScanTaskMapper)SpringUtil.getBean("scanTaskMapper");;
	@Resource
	private SourceTargetDefMapper sourceTargetDefMapper = (SourceTargetDefMapper)SpringUtil.getBean("sourceTargetDefMapper");;

	@Resource
	private ScanResultsMapper scanResultsMapper;
	
	@Resource
	private ScanResultsDetailMapper scanResultsDetailMapper;

	@Resource
	private ScanTemplateMapper scanTemplateMapper;
	
	@Resource
	private TaskMapper taskMapper;
	@Resource
	private SecurityRulesMapper securityRulesMapper;

	@Resource
	private TemplateRelationMapper templateRelationMapper;
	@Resource
	private ElementSearchDetailsMapper elementSearchDetailsMapper;
	@Resource
	private ScanColRelationalMapper scanColRelationalMapper;
	@Resource
	private ScanTaskErrorInfMapper scanTaskErrorInfMapper;
	
	@Resource
	private ScanTaskTablesMapper scanTaskTablesMapper = (ScanTaskTablesMapper)SpringUtil.getBean("scanTaskTablesMapper");;
	
	/**
	 * @param args
	 */
	public static void main(String[] args) {
		
		/*Resource cr = (Resource) new ClassPathResource("spring-mybatis.xml");
		BeanFactory bf=new XmlBeanFactory((org.springframework.core.io.Resource) cr); 
		ScanTemplateMapper userDao = (ScanTemplateMapper)bf.getBean("ScanTemplateMapper");*/
		
		//FileSystemResource rs = new FileSystemResource("D:\\work\\hdm_new_20161209\\src\\spring-mybatis.xml");
	//	BeanFactory factory = new XmlBeanFactory(rs);
	//	ScanTemplateMapper userDao = (ScanTemplateMapper )factory.getBean("ScanTemplateMapper");
		
	}
	
	/**
	 * 获取任务信息
	 * @param id
	 * @return
	 */
	public ScanTask getScanTaskById(String id){
		return scanTaskMapper.selectByPrimaryKey(id);
	}
	
	/**
	 * 获取源数据信息
	 * @param id
	 * @return
	 */
	public SourceTargetDef getSourceTargetDefById(String id){
		return sourceTargetDefMapper.selectByPrimaryKey(id);
	}
	
	/**
	 * 去执行扫描
	 */
	public Map<String,Object> goScan(String operate,Users user,String scanTaskId,String realPath){
		Map<String,Object> retMap = new HashMap<String,Object>();
		
		
		/*List<Map> list = scanTaskMapper.selectMapByPrimaryKey(scanTaskId);
		
		
		Map map = null;
		for(int i = 0;i<list.size();i++){
			 //  select scan_task_id,scan_task_name from HD_SCAN_TASK
			map = (Map)list.get(i);

		}*/
		
		
		
		logger.info("扫描任务开始：：scanTaskId:::"+scanTaskId+"||操作：：operate=："+operate);
		  
		  ScanTask scanTask = null;//任务信息
		  SourceTargetDef sourceTargetDef =null;//源数据库信息信息
		  
		  scanTask = scanTaskMapper.selectByPrimaryKey(scanTaskId);
		  
		  if(null==scanTask){
			  logger.error("retCode=9991;retMessage=任务信息获取为空！！");
			  retMap.put("retCode","9991");
			  retMap.put("retMessage","任务信息获取为空");
			  return retMap;
			  
		  }
		  
		  logger.debug("扫描任务：源目标ID：scanTask.getSourceTargetId()=:"+scanTask.getSourceTargetId());

		  sourceTargetDef = sourceTargetDefMapper.selectByPrimaryKey(scanTask.getSourceTargetId());
		  
		  if(null==sourceTargetDef){
			  logger.error("retCode=9990;retMessage=源数据库信息获取为空！！");
			  retMap.put("retCode","9990");
			  retMap.put("retMessage","源数据库信息获取为空！！");
			  return retMap;
			  
		  }
		  
			String media_type = sourceTargetDef.getMediaType();//DB数据库；FILE文件
			String data_base = sourceTargetDef.getDataBase();//数据库类型:ORACLE；DB2；MYSQL；SERVERSQL；GBASE；  
			
			if(null==media_type || media_type.trim().equals("")){
				logger.error("扫描任务失败retCode=9990；retMessage=介质类型为空media_type=：["+media_type+"]");
				 retMap.put("retCode","9990");
				 retMap.put("retMessage","扫描任务启动失败:介质类型为空");
				 return retMap;
			}
			
			if(media_type.trim().equals("DB") && ( null==data_base || data_base.trim().equals("") )){
				logger.error("扫描任务失败retCode=9989；retMessage=数据库类型为空data_base=：["+data_base+"]");
				 retMap.put("retCode","9989");
				 retMap.put("retMessage","扫描任务启动失败");
				 return retMap;
			}
		  
		  //-----------------------------------------------
		 

		  TaskMsg msg = new TaskMsg();
		  try {
			  msg =  ScanTaskManager.startTask(scanTask, user, sourceTargetDef,realPath);
			
		} catch (Exception e1) {
			// TODO Auto-generated catch block
			e1.printStackTrace();
		}
		 if(!msg.isSuccess()){
			 retMap.put("retCode", "8983");
			 retMap.put("retMessage",msg.getMsg());
			 return retMap;
		 }
		/*if(isSuccess.equals(false)){
			  logger.error("retCode=9988;retMessage=扫描任务启动失败");
			  retMap.put("retCode","9988");
			  retMap.put("retMessage","扫描任务启动失败");
			return  retMap;
		}*/
		
		 logger.info("retCode=0000;retMessage=扫描任务启动成功");
		  retMap.put("retCode","0000");
		  retMap.put("retMessage","扫描任务启动成功");
		
		return 	retMap;
	}
	
	//加载表单数据
	@Override
	public List<ScanTaskBean> getScanConfList(String userId,ScanTaskBean scanTaskBean,String onSortColumn,String onOrderColumn) {
		Date end=scanTaskBean.getEndDate();
		if(end!=null){
			SimpleDateFormat formatter = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
			String endDate = formatter.format(end);
			String[] split = endDate.split(" ");
			ParsePosition pos = new ParsePosition(0);
			Date date = formatter.parse(split[0]+" 23:59:59", pos);
			scanTaskBean.setEndDate(date);
		}
		List<ScanTaskBean> list=scanTaskMapper.getScanConfListSort(userId,scanTaskBean,onSortColumn,onOrderColumn);
		return list;
	}
	
	//加载数据源
	@Override
	public List<Map<String, String>> getSourceList(String userId) {
		List<Map<String, String>> lists=sourceTargetDefMapper.getSourceList(userId);
		return lists;
	}
	//zxs add
	/**
	 * 查询出任务的所有相关信息
	 * @return
	 */
	public List<ScanTaskBean> queryAllTaskInfo(String userId){
		List<ScanTaskBean> list = scanTaskMapper.queryManualScanConfigInfo(userId, null);
		return list;
	}
	/**
	 * 删除任务同时删除任务详情表中的对应数据
	 */
	@Transactional
	public int deleteByPrimaryKey(String scanTaskId){
		int count =0;
		try{
			scanResultsMapper.deleteByTaskId(scanTaskId);
			count = scanTaskMapper.deleteByPrimaryKey(scanTaskId);
		}catch(Exception e){
			e.printStackTrace();
		}
		
		return  count;
	}
	/**
	 * 根据当前登陆的用户Id 获得源库的id 和 源库的name
	 * @param userId
	 * @return 
	 */
	@Override
	public List<Map<String, String>> getModel(String userId) {
		List<Map<String, String>> m = scanTaskMapper.querySourceNameAndIdByUserId(userId);
		Map<String,String> map = new HashMap<String,String>();
		for(int i=0;i<m.size();i++){
			map.put(m.get(i).get("SOURCE_TARGET_ID"), m.get(i).get("NAME"));
		}
		//return map;
		return m;
	}
	/**
	 * 查询任务详细
	 */
	public List<ScanResults> queryTaskDetails(String scanTaskId){
		return scanResultsMapper.queryTaskDetails(scanTaskId);
	}
	/**
	 * 手工配置任务新增保存
	 */
	@Override
	@Transactional
	public int checkAndSaveTask(ScanTask scanTask,String scanResultsdata,String userId) {
		int count=-2;
		scanTask.setScanTaskId(UUIDUtil.getUUID().toString());
		scanTask.setCreatedBy(userId);
		scanTask.setCreationDate(new Date());
		scanTask.setStatus(0);
		scanTask.setScanWay(1);
		
		//保存扫描结果
		List<ScanResults> scanResultsList = new LinkedList<ScanResults>();
		String[] scanResultsdataArray = scanResultsdata.split(",");
		List<String> tableOwnerNameList = new ArrayList<String>();
		StringBuilder tableOwnerName = new StringBuilder();
		for(int i=0;i<scanResultsdataArray.length;i++){
			ScanResults scanResults = new ScanResults();
			String[] scanResultsRow = scanResultsdataArray[i].split("&");
			
			//UUIDUtil生成的id
			scanResults.setScanResultsId(UUIDUtil.getUUID().toString());
			scanResults.setScanDate(new Date());
			scanResults.setCreationDate(new Date());
			//该方法传递进来的参数
			scanResults.setCreatedBy(userId);
			scanResults.setColumnName(scanResultsRow[2]);
			scanResults.setElementName(scanResultsRow[4]);
			scanResults.setElementId(scanResultsRow[3]);
			//scanTask.
			if(scanResultsRow[0].contains("\\")||scanResultsRow[0].contains("/")){
				scanResults.setTableName(scanResultsRow[0]+scanResultsRow[1]);
			}else{
				scanResults.setTableName(scanResultsRow[1]);
			}
			
			scanResults.setTableOwner(scanResultsRow[0]);
			if(!tableOwnerNameList.contains(scanResultsRow[0])){
				tableOwnerNameList.add(scanResultsRow[0]);
				tableOwnerName.append(scanResultsRow[0]).append(",");
			}
			Map<String, String> map = templateRelationMapper.getSecurityRuleIdByElementId(scanTask.getTemplateId(),scanResultsRow[3]);
			String securityRuleId="";
			if(map==null){
				
				return count;
			}else{
				securityRuleId = map.get("securityRuleId");
			}
			
			scanResults.setSelectedAlgorithm(securityRuleId);
			scanResults.setMatchingType(1);
			//从扫描任务实体获得的属性
			scanResults.setScanTaskId(scanTask.getScanTaskId());
			scanResults.setScanWay("1");
			scanResults.setStatus(3);
			scanResultsList.add(scanResults);
			
		}
		String tableOwnerNameStr = tableOwnerName.toString().substring(0, tableOwnerName.toString().lastIndexOf(","));
		scanTask.setTabowners(tableOwnerNameStr);
		try{

			//保存手工配置任务
			ConnectionBroker connectionbroker=new ConnectionBroker();
			scanTask.setScanNo(connectionbroker.getSequence("HD_SCAN_TASK", 0)+"");
			scanTaskMapper.insertSelective(scanTask);
			count =scanResultsMapper.batchAddScanResults(scanResultsList);
			//获取源的连接
			SourceTargetDef sourceTargetDef = sourceTargetDefMapper.selectByPrimaryKey(scanTask.getSourceTargetId());
			if("AS400".equalsIgnoreCase(sourceTargetDef.getDataBase())){
				//判断是否入400 TMFLDCA表 [Y入,其他不入]
			    if("Y".equalsIgnoreCase(ParamUtil.getParamValue("INSERTTMFLDCAMASK"))){//插入TMFLDCA表
			    	List<ScanResults> scanResults = scanResultsMapper.getScanResultOwnerAndNameByScanTaskId(scanTask.getScanTaskId());
			    	//获取源的连接
				    As400Broker ob=new As400Broker();
				    Connection conn=null;
				    Statement st=null;
				    ResultSet rs=null;
				    try {
						  conn = ob.getAs400ConnById(sourceTargetDef.getSourceTargetId());
						  st=conn.createStatement();
						  String strTableName="";
						  String strTableOwner="";
						  //获取源表的schema
						  String schemaName=ParamUtil.getParamValue("AS400SCHEMANAME");
						  for (ScanResults scanResult : scanResults) {
							  Map<String,String> map=new HashMap<String, String>();
							  strTableOwner=scanResult.getTableOwner();
							  strTableName=scanResult.getTableName();
							  String sql = "select column_name resultValue1,system_column_name resultValue2 from qsys2.syscolumns where system_table_name='"+strTableName.toUpperCase().trim()+"' and table_schema='"+strTableOwner.toUpperCase().trim()+"'";
							  rs = st.executeQuery(sql);
							  //将列名和系统列名放入map
							  while(rs.next()){
								  map.put(rs.getString("resultValue1"), rs.getString("resultValue2"));
							  }
							  //查询扫描结果中所有敏感的信息
							  List<ScanResultsBean> scanResultBeans = scanResultsMapper.getAS400_TMFLDCA_ScanConfResult(scanTask.getScanTaskId(),strTableOwner,strTableName);
							  for (ScanResultsBean scanResultsBean : scanResultBeans) {
								  String columnName=scanResultsBean.getColumnName();
								  String elementName=scanResultsBean.getElementName();
								  //获取系统列名
								  String column = map.get(columnName);
								  //获取对应算法名称
								  String ruleActualName = DictUtil.dicMap.get("AS400_ELEMENT_ALGORITHM").get(elementName);
								  if(null==ruleActualName){//没有对应算法,跳过本次循环
									  continue;
								  }
								  String sqlInsert ="insert into "+schemaName+".TMFLDCA (FCFNAME,FCLNAME,FCCNAME,FCALGID,FCBZ) values ('"+strTableName+"','"+strTableOwner+"','"+column+"', '"+ruleActualName+"','')";
								  st.execute(sqlInsert);
							  }
						  }
					} catch (Exception e) {
						e.printStackTrace();
					}finally{
						try {
							if(null!=conn){
								conn.close();
								conn=null;
							}
							if(null!=rs){
								rs.close();
								rs=null;
							}
							if(null!=st){
								st.close();
								st=null;
							}
						} catch (SQLException e) {
							e.printStackTrace();
						}
					}
			    }
			}
			
			if(count>0){
				ScanTask record = new ScanTask();
				record.setScanTaskId(scanTask.getScanTaskId());
				record.setStatus(3);
				record.setStartDate(new Date());
				record.setEndDate(new Date());
				record.setLastUpdateDate(new Date());
				scanTaskMapper.updateByPrimaryKeySelective(record);
			}
		}catch(Exception e){
			e.printStackTrace();
		}
		
		return count;
	}
	/**
	 * 检查手工配置任务名称的名字是否已经存在
	 */
	public boolean check(String scanTaskName,String sourceAndTargetId){
		boolean isexit = false;
		ScanTaskMapper scanTaskMapper = (ScanTaskMapper) SpringUtil.getBean("scanTaskMapper");
		List<Map<String,String>> taskNameAndSourceId = scanTaskMapper.queryTaskName();
		for(Map<String,String> nameAndId : taskNameAndSourceId){
			if(scanTaskName.equals(nameAndId.get("scanTaskName"))&&sourceAndTargetId.equals(nameAndId.get("sourceTargetId"))){
				isexit =true;
			}
		}
		/*if(taskNameAndSourceId.contains(scanTaskName)){
			isexit =true;
		}*/
		return isexit;
	}
	
	/**校验名称和源是否存在
	 * 
	 */
	public boolean checkSourceAndTarget(ScanTask scanTask) {
		ScanTask scan = scanTaskMapper.selectByPrimaryKey(scanTask.getScanTaskId());
		if(scan.getSourceTargetId().equalsIgnoreCase(scanTask.getSourceTargetId())){//未改变源,直接修改
			return false;
		}
		boolean check = check(scanTask.getScanTaskName(), scanTask.getSourceTargetId());
		return check;
	}
	
	/**
	 * 用于编辑页面数据回显
	 */
	@Transactional
	public ScanTaskAllInfo queryTaskInfoByScanTaskId(String scanTaskId) {
		ScanTaskAllInfo scanTaskAllInfo = new ScanTaskAllInfo();
		ScanTaskBean scanTaskBean =scanTaskMapper.queryTaskInfoByScanTaskId(scanTaskId);
		scanTaskAllInfo.setScanTaskBean(scanTaskBean);
		scanTaskAllInfo.setScanResults(scanResultsMapper.queryScanResultsInfo(scanTaskId));
		return scanTaskAllInfo;
		
	}
	@Override
	public int updateByPrimaryKeySelective(ScanTask record) {
		return scanTaskMapper.insertSelective(record);
		 
	}
	public List<ScanTaskBean> indistinctQuery(String userId,String queryKey){
		return scanTaskMapper.indistinctQuery(userId,queryKey);
	}
	//zxs add end 

	

	//加载数据源(下拉菜单,添加扫描任务)
	@Override
	public List<Map<String, String>> getAddScanSourceList(String userId) {
		List<Map<String,String>> lists=sourceTargetDefMapper.getAddScanSourceList(userId);
		return lists;
	}
	
	//加载模板(下拉菜单)
	@Override
	public List<Map<String, String>> getTemplate() {
		List<Map<String,String>> lists=scanTemplateMapper.getTemplate();
		return lists;
	}
	

	//创建扫描任务
	@Override
	public int addScanConfig(ScanTask scanTask,Users user, String columnNameAndElementIdStr) {
		try {
			  
			  //补全数据
			  scanTask.setConfigWay(1);
			  scanTask.setCreationDate(new Date());
			  scanTask.setLastUpdateDate(new Date());
			  scanTask.setCreatedBy(user.getUserId());
			  scanTask.setStatus(0);

			  ConnectionBroker connectionbroker=new ConnectionBroker();
			  scanTask.setScanNo(connectionbroker.getSequence("HD_SCAN_TASK", 0)+"");
			  //获取是文件还是数据库
			  SourceTargetDef sourceTarget = sourceTargetDefMapper.selectByPrimaryKey(scanTask.getSourceTargetId());
			  if("FILE".equalsIgnoreCase(sourceTarget.getMediaType())){//判断是文件还是库
				  scanTask.setScanType(2);//文件
				  scanTask.setTabowners(sourceTarget.getFilePath());
			  }else{
				  scanTask.setScanType(1);//库
			  }
			
			//zxs add 2017-1-24
			 int a = scanTask.getBusinessType();
			 if(1==a){
			 	  int scanNameWf = scanTask.getScanNameWf();//0全表  1数据量
				  int mateNameWf = scanTask.getMateNameWf();//0匹配数  1匹配率
				  //全表匹配数
				  if(0==scanNameWf&&0==mateNameWf){
					  scanTask.setBusinessType(4);//4,全库匹配数;5,全库匹配率
					  scanTask.setScanCount(-1);
					  scanTask.setScanRate(-1);
				  }else if(0==scanNameWf&&1==mateNameWf){//全表匹配率
					  scanTask.setBusinessType(5);
					  scanTask.setScanCount(-1);
					  scanTask.setScanNumber(-1);
				  }else if(0==mateNameWf&&1==scanNameWf){
					  scanTask.setBusinessType(1);//数据量 与0匹配数  组合
					  scanTask.setScanRate(-1);
					  
				  }else if(1==mateNameWf&&1==scanNameWf){
					  scanTask.setBusinessType(6);//数据量 与 1匹配率  组合
					  scanTask.setScanNumber(-1);
					  
				  }
			 }else if(7==a){
			 }else{
				String[]  columnNameAndElementId = columnNameAndElementIdStr.substring(0,columnNameAndElementIdStr.lastIndexOf(",") ).split(",");
				if(columnNameAndElementId.length>0){
					for(int i=0;i<columnNameAndElementId.length;i++){
						ScanColRelational scr = new ScanColRelational();
						scr.setElementId(columnNameAndElementId[i].split("&")[0]);
						scr.setColname(columnNameAndElementId[i].split("&")[1]);
						scr.setId(UUIDUtil.getUUID());
						scr.setCreationDate(new Date());
						scr.setCreatedBy(user.getUserId());
						scr.setLastUpdateDate(new Date());
						scr.setLastUpdatedBy(user.getUserId());
						scr.setScanTaskId(scanTask.getScanTaskId());
						Map<String, String> map = templateRelationMapper.getSecurityRuleIdByElementId(scanTask.getTemplateId(),columnNameAndElementId[i].split("&")[0]);
						String securityRuleId = map.get("securityRuleId");
						scr.setSecurityRuleId(securityRuleId);
						scanColRelationalMapper.insertSelective(scr);
						scr = null;
					}
				}
				
			 }
			//zxs add end 2017-1-24
			int num=scanTaskMapper.insertSelective(scanTask);
			return num;
		} catch (Exception e) {
			logger.error("添加扫描任务失败!"+e.getMessage());
			return -1;
		}
	}
	
	//编辑页面回显
	@Override
	public ScanTask getScanTaskByScanId(String scanTaskId) {
		ScanTask scanTask=scanTaskMapper.selectByPrimaryKey(scanTaskId);
		return scanTask;
	}
	
	//查看名称是否存在
	@Override
	public int getScanConfigByName(String scanTaskName) {
		int num=scanTaskMapper.getScanConfigByName(scanTaskName);
		return num;
	}
	
	//修改扫描配置
	@Transactional
	@Override
	public int editScanConfig(ScanTask scanTask,String columnNameAndElementIdStr) {
		try {
			//用户编辑保存视为有效保存 将状态更改为初始化
			//scanTask.setStatus(0);
			int a = scanTask.getBusinessType();
			 if(1==a){
				 int scanNameWf = scanTask.getScanNameWf();//0全表  1数据量
				  int mateNameWf = scanTask.getMateNameWf();//0匹配数  1匹配率
				  //全表匹配数
				  if(0==scanNameWf&&0==mateNameWf){
					  scanTask.setBusinessType(4);//4,全库匹配数;5,全库匹配率
					  scanTask.setScanCount(-1);
					  scanTask.setScanRate(-1);
				  }else if(0==scanNameWf&&1==mateNameWf){//全表匹配率
					  scanTask.setBusinessType(5);
					  scanTask.setScanCount(-1);
					  scanTask.setScanNumber(-1);
				  }else if(0==mateNameWf&&1==scanNameWf){
					  scanTask.setBusinessType(1);//数据量 与0匹配数  1匹配率  任意组合
					  scanTask.setScanRate(-1);
					  
				  }else if(1==mateNameWf&&1==scanNameWf){
					  scanTask.setBusinessType(6);//数据量 与0匹配数  1匹配率  任意组合
					  scanTask.setScanNumber(-1);
					  
				  }
			 }else if(7 == a){
				 int scanNameWf = scanTask.getScanNameWf();//0全表  1数据量
				 int mateNameWf = scanTask.getMateNameWf();//0匹配数  1匹配率
				 if(0==mateNameWf && 1==scanNameWf){//数据量 与0匹配数  组合
					  scanTask.setScanRate(-1);
				  }else if(1==mateNameWf && 1==scanNameWf){
					  scanTask.setBusinessType(8);//数据量 与 1匹配率  组合
					  scanTask.setScanNumber(-1);
				  }
			 }	 
			int num = scanTaskMapper.updateByPrimaryKeySelective(scanTask);
			try {
				if(a!=1 && 7 != a){
				String[]  columnNameAndElementId = columnNameAndElementIdStr.substring(0,columnNameAndElementIdStr.lastIndexOf(",") ).split(",");
				scanColRelationalMapper.deleteByTaskId(scanTask.getScanTaskId());
				if(columnNameAndElementId.length>0){
					for(int i=0;i<columnNameAndElementId.length;i++){
						ScanColRelational scr = new ScanColRelational();
						scr.setElementId(columnNameAndElementId[i].split("&")[0]);
						scr.setColname(columnNameAndElementId[i].split("&")[1]);
						scr.setId(UUIDUtil.getUUID());
						scr.setCreationDate(new Date());
						scr.setCreatedBy(scanTask.getLastUpdatedBy());
						scr.setLastUpdateDate(new Date());
						scr.setLastUpdatedBy(scanTask.getLastUpdatedBy());
						scr.setScanTaskId(scanTask.getScanTaskId());
						Map<String, String> map = templateRelationMapper.getSecurityRuleIdByElementId(scanTask.getTemplateId(),columnNameAndElementId[i].split("&")[0]);
						String securityRuleId = map.get("securityRuleId");
						scr.setSecurityRuleId(securityRuleId);
						scanColRelationalMapper.insertSelective(scr);
						scr = null;
					}
				}
				}
			} catch (Exception e) {
				e.printStackTrace();
				return 0;
			}
			return num;
		} catch (Exception e) {
			e.printStackTrace();
			logger.error("修改扫描任务失败"+e.getMessage());
			return -1;
		}
	}
	
	//删除扫描配置
	@Override
	@Transactional
	public int delScanConfig(String scanTaskId) {
		try {
			ScanTask scanTask = scanTaskMapper.selectByPrimaryKey(scanTaskId);
			if("2".equalsIgnoreCase(scanTask.getAttribute1())){//按表扫描,删除scanTaskId对应的所有表
				scanTaskTablesMapper.deleteByScanTaskId(scanTaskId);
			}
			scanResultsMapper.deleteByTaskId(scanTaskId);
			int num = scanTaskMapper.deleteByPrimaryKey(scanTaskId);
			return num;
		} catch (Exception e) {
			logger.error("删除扫描任务失败"+e.getMessage());
			return -1;
		}
	}
	
	//查看扫描用户
	@Override
	public List<Map<String, String>> getScanUsersByscanTaskId(String scanTaskId) {
		String scanUser=scanTaskMapper.getScanUsersByscanTaskId(scanTaskId);
		if(scanUser==null||"".equals(scanUser)){
			return null;
		}
		String[] scanUsers = scanUser.split(",");
		List<Map<String, String>> list=new ArrayList<Map<String,String>>();
		for (String user : scanUsers) {
			Map<String,String> map=new HashMap<String, String>();
			map.put("name",user);
			list.add(map);
		}
		return list;
	}
	
	//扫描结果回显
	@Override
	public List<ScanResultsBean> getScanConfResult(String scanTaskId, ScanResultsBean scanResultsBean,String onSortColumn,String onOrderColumn) {
		Date end=scanResultsBean.getEndDate();
		if(end!=null){
			SimpleDateFormat formatter = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
			String endDate = formatter.format(end);
			String[] split = endDate.split(" ");
			ParsePosition pos = new ParsePosition(0);
			Date date = formatter.parse(split[0]+" 23:59:59", pos);
			scanResultsBean.setEndDate(date);
		}	
		List<ScanResultsBean> lists=scanResultsMapper.getScanConfResultSort(scanTaskId,scanResultsBean,onSortColumn,onOrderColumn);
			return lists;
	}

	
	
	public List<Map<String,String>> querySecurityIdAndNameByTemplateId(String emplateId){
		List<SecurityRules> list =  securityRulesMapper.querySecurityIdAndNameByTemplateId(emplateId);
		if(list==null){
			return null;
		}
		List<Map<String,String>> listMap = new ArrayList<Map<String,String>>();
		for(SecurityRules s:list){
			Map<String,String> map=new HashMap<String,String>();
			map.put(s.getSecurityRuleId(),s.getSecurityRuleName());
			listMap.add(map);
			map=null;
		}
		 return listMap;
	
	}
	public List<Map<String,String>> queryElementIdAndName(String templateId){
		List<ElementSearchDetails> list =  elementSearchDetailsMapper.queryElementIdAndName(templateId);
		if(list==null){
			return null;
		}
		List<Map<String,String>> listMap = new ArrayList<Map<String,String>>();
		for(ElementSearchDetails s:list){
			Map<String,String> map=new HashMap<String,String>();
			map.put(s.getElementId(),s.getElementName());
			listMap.add(map);
			map=null;
		}
		 return listMap;
	}
	
	

	
	//删除及批量删除扫描结果
	@Override
	public int delScanResults(String ids) {
		try {
			String[] scanResultsIds = ids.split(",");
			int num=scanResultsMapper.delScanResults(scanResultsIds);
			return num;
		} catch (Exception e) {
			logger.error("删除扫描结果错误"+e.getMessage());
			return -1;
		}
	}

	
	//根据模板id查询敏感信息id和敏感信息名称
	@Override
	public List<Map<String, String>> getElementsByTemplateId(String templateId) {
		List<Map<String,String>> lists=templateRelationMapper.getElementsByTemplateId(templateId);
		return lists;
	}
	
	//根据模板id,敏感信息id查询脱敏算法
	@Override
	public Map<String, String> getSecurityRuleIdByElementId(String templateId,
			String elementId) {
		Map<String,String> map=templateRelationMapper.getSecurityRuleIdByElementId(templateId,elementId);
		return map;
	}

	/**
	 * 更新扫描任务，更新扫描结果
	 */
	@Transactional
	public int updateScanTaskAndResults(ScanTask scanTask,String scanTaskId,String scanResultsdata,String userId){
		int isSuccess = 1;
		scanTask.setScanTaskId(scanTaskId);
		scanTask.setScanWay(1);
		scanTask.setLastUpdateDate(new Date());
		List<Task> list = taskMapper.getTaskByScanTaskId(scanTaskId);
		if(list.size()!=0){
			return 2;
		}
		scanResultsMapper.deleteByTaskId(scanTask.getScanTaskId());
		List<ScanResults> scanResultsList = new LinkedList<ScanResults>();
		if("".equals(scanResultsdata)||null==scanResultsdata){
			return 1;
		}
		String tabowners = "";
		String[] scanResultsdataArray = scanResultsdata.split(",");
		for(int i=0;i<scanResultsdataArray.length;i++){
			ScanResults scanResults = new ScanResults();
			String[] scanResultsRow = scanResultsdataArray[i].split("&");
			
			//UUIDUtil生成的id
			scanResults.setScanResultsId(UUIDUtil.getUUID().toString());
			scanResults.setScanDate(new Date());
			scanResults.setCreationDate(new Date());
			//该方法传递进来的参数
			scanResults.setCreatedBy(userId);
			scanResults.setColumnName(scanResultsRow[2]);
			scanResults.setElementName(scanResultsRow[4]);
			scanResults.setElementId(scanResultsRow[3]);
			if(scanResultsRow[0].contains("\\")){
				scanResults.setTableName(scanResultsRow[0]+scanResultsRow[1].substring(scanResultsRow[1].lastIndexOf("\\")+1));
			}else if(scanResultsRow[0].contains("/")){
				scanResults.setTableName(scanResultsRow[0]+scanResultsRow[1].substring(scanResultsRow[1].lastIndexOf("/")+1));
			}else{
				scanResults.setTableName(scanResultsRow[1]);
			}
			//scanResults.setTableName(scanResultsRow[1]);
			scanResults.setTableOwner(scanResultsRow[0]);
			if(!(tabowners.contains(scanResultsRow[0]))){
				tabowners += scanResultsRow[0]+",";
			}
			//要从前端获取
			Map<String, String> map = templateRelationMapper.getSecurityRuleIdByElementId(scanTask.getTemplateId(),scanResultsRow[3]);
			//if(map!=null){
				String securityRuleId = map.get("securityRuleId");
			//}
			scanResults.setSelectedAlgorithm(securityRuleId);
			scanResults.setMatchingType(1);
			
			
			//从扫描任务实体获得的属性
			scanResults.setScanTaskId(scanTask.getScanTaskId());
			scanResults.setScanWay(scanTask.getScanWay().toString());
			scanResults.setStatus(3);
			scanResultsList.add(scanResults);
			
		}
		scanTask.setTabowners(tabowners.substring(0, tabowners.lastIndexOf(",")));
		scanTaskMapper.updateByPrimaryKeySelective(scanTask);
		try{
			int count =scanResultsMapper.batchAddScanResults(scanResultsList);
			if(count>0){
				isSuccess = 0;
			}
			
		}catch(Exception e){
			e.printStackTrace();
		}
		return isSuccess;
	}

	@Override
	/**
	 * 批量删除成功返回true 否则false
	 */
	@Transactional
	public boolean deleteScanTaskAndScanResults(String scanTaskIds) {
		boolean isSuccess = false;
		String[] scanTaskIdsArray= null;
		if(!scanTaskIds.contains(",")){
			scanTaskIdsArray =new String[]{scanTaskIds};
		}else{
			String subScanTaskIds = scanTaskIds.substring(0, scanTaskIds.lastIndexOf(","));
			scanTaskIdsArray = subScanTaskIds.split(",");
		}
		try{
			scanTaskMapper.batchDeleteByScanTaskId(scanTaskIdsArray);
			scanResultsMapper.batchDeleteByScanTaskIds(scanTaskIdsArray);
			isSuccess= true;
		}catch(Exception e){
			e.printStackTrace();
		}
		
		return isSuccess;
	}
	//更新扫描结果
	@Override
	public int updateScanResult(ScanResults scanResults) {
		try {
			int num = scanResultsMapper.updateByPrimaryKeySelective(scanResults);
			if(num==1){
				return num;
			}else{
				return 0;
			}
		} catch (Exception e) {
			logger.error("更新扫描结果失败"+e.getMessage());
			return -1;
		}
	}
	//通过样本更新扫描结果
	@Override
	public int updateScanResultBySample(ScanResults scanResults,String templateId) {
		try {
			//查询算法id
			Map<String, String> map = templateRelationMapper.getSecurityRuleIdByElementId(templateId, scanResults.getElementId());
			String securityRuleId = map.get("securityRuleId");
			scanResults.setSelectedAlgorithm(securityRuleId);
			int num = scanResultsMapper.updateByPrimaryKeySelective(scanResults);
			if(num==1){
				return num;
			}else{
				return 0;
			}
		} catch (Exception e) {
			logger.error("通过样本更新扫描结果出错"+e.getMessage());
			return -1;
		}
	}

	
	//表级样本获取列名
	@Override
	public String tableSampleView(String scanTaskId, String owner,
			String tableName) {
		List<String> list=scanResultsMapper.tableSampleView(scanTaskId,owner,tableName);
		String str = StringUtils.collectionToDelimitedString(list, ",");
		return str;
	}

	/* (non-Javadoc)
	 * @see com.zhhr.service.ScanService#selectByPrimaryKey(java.lang.String)
	 */
	@Override
	public ScanTask selectByPrimaryKey(String scanTaskId) {

		ScanTask  scanTask = scanTaskMapper.selectByPrimaryKey(scanTaskId);
		return scanTask;
	}
	
	//获取扫描结果
	@Override
	public List<ScanResults> getScanResults(String scanTaskId) {
		List<ScanResults> list=scanResultsMapper.getScanResults(scanTaskId);
		return list;
	}

	@Override
	public JSONObject queryScanTaskAllInfo(String scanTaskId) {
		JSONObject jsonObject = new JSONObject();
		ScanTask scanTask = scanTaskMapper.selectByPrimaryKey(scanTaskId);
		List<ScanResults> list = scanResultsMapper.queryScanResultsInfo(scanTaskId);
		jsonObject.put("scanTask",scanTask);
		jsonObject.put("scanResultsList",list);
		return jsonObject;
	}

	@Override
	public int save(List<ScanResults> s) {
		// TODO Auto-generated method stub
		return 0;
	}

	//通过taskId查询所有的扫描结果
	@Override
	public List<ScanResultsBean> getScanConfResultAll(String scanTaskId) {
		return scanResultsMapper.getScanConfResultAll(scanTaskId);
	}
	
	//查询扫描结果(不分页)根据表拥有者,表名查询
	@Override
	public List<ScanResultsBean> getScanConfResultNoPage(String scanTaskId,
			ScanResultsBean scanResultsBean) {
		List<ScanResultsBean> list=scanResultsMapper.getScanConfResultNoPage(scanTaskId,scanResultsBean);
		return list;
	}
	
	//更新扫描结果
	@Override
	public int saveTableSampleEdit(ScanResultsList scanResultsList,String templateId) {
		try {
			List<ScanResults> scanResults = scanResultsList.getScanResults();
			for (ScanResults scanResult : scanResults) {
				Map<String, String> map = templateRelationMapper.getSecurityRuleIdByElementId(templateId, scanResult.getElementId());
				String securityRuleId = map.get("securityRuleId");
				scanResult.setSelectedAlgorithm(securityRuleId);
			}
			int num=scanResultsMapper.saveTableSampleEdit(scanResults);
			return num;
		} catch (Exception e) {
			logger.error("更新扫描结果失败"+e.getMessage());
			return 0;
		}
		
	}
	
	//列级样本查看
	@Override
	public DbLink getColumnSample(String sourceTargetId, String owner,
			String tableName, String colName) {
		return null;
}
	//获取样本(表级)
	@Override
	public DbLink getTableSample(String sourceTargetId, String owner,
			String tableName, String scanTaskId) {
		return null;
}
	
	//根据扫描任务id查询是否存在脱敏任务
	@Override
	public Map<String,Integer> getTaskByscanTaskId(String scanTaskId) {
		int runningNum = scanTaskMapper.getTaskByscanTaskIdAndStatus(scanTaskId);
		int num=taskMapper.getTaskByscanTaskId(scanTaskId);//查询存在脱敏任务中的数量
		Map<String,Integer> map=new HashMap<String, Integer>();
		map.put("count", num);
		map.put("runningNum", runningNum);
		return map;
	}

	//-------------------------------------------------- 2017-01-12 zxs add------------------------------------------------
	/**
	 * zxs add 2017-01-12
	 * @param userId
	 * @param scanTaskBean
	 * @return List<ScanTaskBean>
	 * 查询手工配置的扫描任务的相关数据 用于初始化 manual_scan_configuration.jsp 的datagrid
	 */
	
	public List<ScanTaskBean>  queryManualScanConfigInfo(String userId,ScanTaskBean scanTaskBean){
		Date end=scanTaskBean.getEndDate();
		if(end!=null){
			SimpleDateFormat formatter = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
			String endDate = formatter.format(end);
			String[] split = endDate.split(" ");
			ParsePosition pos = new ParsePosition(0);
			Date date = formatter.parse(split[0]+" 23:59:59", pos);
			scanTaskBean.setEndDate(date);
		}
		List<ScanTaskBean> scanTaskBeanList = scanTaskMapper.queryManualScanConfigInfo(userId, scanTaskBean);
		return scanTaskBeanList;
	}
	public JSONObject loadDataBaseAndTemplate(String userId){
		JSONObject json = new JSONObject();
		json.put("template", scanTemplateMapper.getTemplate());
		json.put("dataBase", scanTaskMapper.querySourceNameAndIdByUserId(userId));
		return json;
	}
	public JSONObject lookStatus(String scanTaskId){
		JSONObject json = new JSONObject();
		Map<String,String> map = scanTaskMapper.lookStatus(scanTaskId);
		//$('#execeptionError').text(data.execeptionError);
		//$('#status').text(taskStatusMap.get(data.status));
		json.put("execeptionError", map.get("execeptionError"));
		json.put("status", map.get("statu"));
		//String a = map.get("progress");
		if(null==map.get("progress")){
			json.put("progress", "0");
		}else{
			json.put("progress", map.get("progress"));
		}
		
		return json;
	}
	//-----------------------------------------------zxs add end------------------------------------------------
	
	
	
	

	
	/*
	 * 根据任务编号查询ScanTask
	 */
	@Override
	public ScanTask getScanTaskIdByScanNo(String scanNo) {
		
		return scanTaskMapper.getScanTaskIdByScanNo(scanNo);
	}

	/* 
	 * 根据ScanTaskId获取模板ID
	 */
	@Override
	public String getTemplateIdByTaskId(String scanTaskId) {
		
		return scanTaskMapper.getTemplateIdByTaskId(scanTaskId);
	}

	@Override
	public JSONObject getScanedColumnAndTemplate(String scanTaskId,String templateId) {
		JSONObject json = new JSONObject();
		//data.elementIdAndName
		//data.columnsAndElementId
		//columnsAndElementId.column
		//columnsAndElementId.elementId
		json.put("elementIdAndName", templateRelationMapper.getElementsByTemplateId(templateId));
		json.put("columnsAndElementId", scanColRelationalMapper.getScanedColumnAndElementId(scanTaskId));
		return json;
	}
	
	//校验脱敏对象是否为空
	@Override
	public boolean checkTableOwner(ScanTask scanTask) {
		SourceTargetDef sourceTarget = sourceTargetDefMapper.selectByPrimaryKey(scanTask.getSourceTargetId());
		if("FILE".equalsIgnoreCase(sourceTarget.getMediaType())){//文件
			return false;
		}else{//库
			if(scanTask.getTabowners()==null){//未选择脱敏对象
				return true;
			}else{
				return false;
			}
		}
	}
	
	/**老项目转移到新项目
	 * @param sourceId 源id
	 * @param templateId 模板id
	 * @param kb_id 老项目kb_id
	 * @return true 插入数据成功 false 插入数据失败
	 */
	@Transactional
	public boolean oldToNew(String sourceId,String templateId,String kb_id,String userId){
		//创建老项目链接
		Connection conn =null;
		Statement stat=null;
		ResultSet rs=null;
		try {
			if(kb_id.startsWith(",")){
				kb_id=kb_id.substring(1);
			}
			conn = JdbcUtil.getConnection();
			String getTableOwnersSql="SELECT distinct TABLE_OWNER FROM hd_SECURITY_RULE_ASSIGNMENT_CV "+
								" WHERE kb_id in ("+kb_id+") and table_owner!='OS-FILE'";
			stat=conn.createStatement();
			logger.info(">>getTableOwnersSql==:"+getTableOwnersSql);
			
			rs = stat.executeQuery(getTableOwnersSql);
			String tableOwners="";
			while(rs.next()){
				tableOwners +=rs.getString("TABLE_OWNER")+",";
			}
			logger.info(">>tableOwners==:"+tableOwners);
			
			if(null == tableOwners || "".equals(tableOwners)){
				
			}else{
				tableOwners=tableOwners.substring(0, (tableOwners.length()-1));
			}
			
			//创建扫描任务对象
			ScanTask scanTask=new ScanTask();
			scanTask.setScanTaskId(UUIDUtil.getUUID());
			scanTask.setScanTaskName("AUTO_NAME_"+System.currentTimeMillis());
			scanTask.setSourceTargetId(sourceId);
			scanTask.setTemplateId(templateId);
			scanTask.setConfigWay(2);
			scanTask.setScanWay(1);
			scanTask.setScanType(1);
			scanTask.setBusinessType(1);
			scanTask.setThreadCount(1);
			scanTask.setCreatedBy(userId);
			scanTask.setCreationDate(new Date());
			scanTask.setStatus(3);
			scanTask.setStartDate(new Date());
			scanTask.setEndDate(new Date());
			scanTask.setSumTotal(1);
			scanTask.setCompleteTotal(1);
			scanTask.setTabowners(tableOwners);
			scanTask.setScanCount(100);
			scanTask.setScanNumber(40);
			ConnectionBroker connectionbroker=new ConnectionBroker();
			scanTask.setScanNo(connectionbroker.getSequence("HD_SCAN_TASK", 0)+"");
			scanTask.setScanRate(40);
			scanTask.setDescription("OLD");
			//插入扫描任务
			scanTaskMapper.insertSelective(scanTask);
			//创建扫描结果对象
			String getResultSql="SELECT distinct TABLE_OWNER,TABLE_NAME,COLUMN_NAME,SECURITY_RULE_ACTUAL_NAME FROM hd_SECURITY_RULE_ASSIGNMENT_CV "+
								" WHERE kb_id in ("+kb_id+") and table_owner!='OS-FILE'";
			
			logger.info("获取旧系统脱敏授权信息getResultSql==:"+getResultSql);
			rs = stat.executeQuery(getResultSql);
			
			StringBuffer logger_sql = new StringBuffer();
			
			logger_sql.append("select ele.ELEMENT_ID ele_id,ele.ELEMENT_NAME ele_name from hd_template_relation tempRela ,hd_element_search_details ele");
			logger_sql.append("where tempRela.ELEMENT_ID=ele.ELEMENT_ID and tempRela.TEMPLATE_ID=#{templateId} and SECURITY_RULE_ID=#{securityRuleId} limit 1");
			
			logger.info("根据模板id和算法id查询敏感id  SQL==:"+logger_sql);
			
			while(rs.next()){
				ScanResults scanResults = new ScanResults();
				scanResults.setScanResultsId(UUIDUtil.getUUID());
				scanResults.setScanTaskId(scanTask.getScanTaskId());
				scanResults.setTableOwner(rs.getString("TABLE_OWNER"));
				scanResults.setTableName(rs.getString("TABLE_NAME"));
				scanResults.setColumnName(rs.getString("COLUMN_NAME"));
				//根据算法名称,查询算法id

				String SECURITY_RULE_ACTUAL_NAME = rs.getString("SECURITY_RULE_ACTUAL_NAME");
				logger.info("算法名称==:["+SECURITY_RULE_ACTUAL_NAME+"]");
				String securityRuleId = securityRulesMapper.querySecurityRulesIdByClassName(SECURITY_RULE_ACTUAL_NAME);
				logger.info("算法ID==:["+securityRuleId+"]");
				
				if(null==securityRuleId){
					logger.error("根据算法名称,查询算法id结果为空直接跳过!!!!");
					continue;
				}
				
				scanResults.setSelectedAlgorithm(securityRuleId);
				 
				logger.info("模板id_templateId=:"+templateId+"|算法id_securityRuleId=:"+securityRuleId);
				
				
				//根据模板id和算法id查询敏感id
				Map<String, String> map = templateRelationMapper.getElementinfoByElementIdAndSecurityId(templateId, securityRuleId);
				
				
				if(null==map){
					logger.error("根据模板id和算法id查询敏感id结果为空直接跳过!!!!");
					continue;
				}
				
			//	map
				scanResults.setElementId(map.get("ele_id"));
				scanResults.setElementName(map.get("ele_name"));
				scanResults.setScanDate(new Date());
				scanResults.setStatus(3);
				scanResults.setScanWay(1+"");
				scanResults.setMatchingType(1);
				scanResults.setCreatedBy(userId);
				scanResults.setCreationDate(new Date());
				scanResults.setDescription("OLD");
				scanResultsMapper.insertSelective(scanResults);
			}
			return true;
		} catch (Exception e) {
			logger.error("插入扫描配置和扫描结果出错========="+e.getMessage());
			e.printStackTrace();
		}finally{
			try {
				if(null!=conn){
					conn.close();
					conn=null;
				}
				if(null!=stat){
					stat.close();
					stat=null;
				}
				if(null!=rs){
					rs.close();
					rs=null;
				}
			} catch (SQLException e) {
				e.printStackTrace();
			}
		}
		return false;
	}



	/**
	 * 获取源描述OLD
	 * @return
	 */
	public List<Map<String,String>> getOldSourceList(String userId){
		return sourceTargetDefMapper.getOldSourceList(userId);
	}
	
	/**
	 * 获取KB
	 * @return
	 */
	public List<Map<String,String>> getKB(){
			List<Map<String,String>> list = new ArrayList<Map<String,String>>();
		try {
			Connection conn = JdbcUtil.getConnection();
			Statement st = conn.createStatement();
			ResultSet rs = st.executeQuery("select KB_ID,KB_NAME from HD_KB");
			while(rs.next()){
				Map<String,String> map= new HashMap<String,String>();
				String kbId = rs.getString(1);
				String kbName = rs.getString(2);
				map.put("kbId", kbId);
				map.put("kbName", kbName);
				list.add(map);
			}
		} catch (Exception e) {
			// TODO: handle exception
			e.printStackTrace();
		}
		return list;
	}
	
	@Override
	public Map restartTask(Users user, String scanTaskId,String realPath) {
		Map<String, Object> retMap = new HashMap<String, Object>();
		logger.info("扫描任务开始：：scanTaskId:::" + scanTaskId );

		ScanTask scanTask = null;// 任务信息
		SourceTargetDef sourceTargetDef = null;// 源数据库信息信息

		scanTask = scanTaskMapper.selectByPrimaryKey(scanTaskId);

		if (null == scanTask) {
			logger.error("retCode=9991;retMessage=任务信息获取为空！！");
			retMap.put("retCode", "9991");
			retMap.put("retMessage", "任务信息获取为空");
			return retMap;

		}
		logger.debug("扫描任务：源目标ID：scanTask.getSourceTargetId()=:"+ scanTask.getSourceTargetId());

		sourceTargetDef = sourceTargetDefMapper.selectByPrimaryKey(scanTask.getSourceTargetId());

		if (null == sourceTargetDef) {
			logger.error("retCode=9990;retMessage=源数据库信息获取为空！！");
			retMap.put("retCode", "9990");
			retMap.put("retMessage", "源数据库信息获取为空！！");
			return retMap;

		}

		String media_type = sourceTargetDef.getMediaType();// DB数据库；FILE文件
		String data_base = sourceTargetDef.getDataBase();// 数据库类型:ORACLE；DB2；MYSQL；SERVERSQL；GBASE；

		if (null == media_type || media_type.trim().equals("")) {
			logger.error("扫描任务失败retCode=9990；retMessage=介质类型为空media_type=：["
					+ media_type + "]");
			retMap.put("retCode", "9990");
			retMap.put("retMessage", "扫描任务启动失败:介质类型为空");
			return retMap;
		}

		if (media_type.trim().equals("DB")
				&& (null == data_base || data_base.trim().equals(""))) {
			logger.error("扫描任务失败retCode=9989；retMessage=数据库类型为空data_base=：["
					+ data_base + "]");
			retMap.put("retCode", "9989");
			retMap.put("retMessage", "扫描任务启动失败");
			return retMap;
		}
		TaskMsg msg = new TaskMsg();
		try {
			msg = ScanTaskManager.restartTask(scanTask, user, sourceTargetDef,realPath);
		} catch (Exception e1) {
			e1.printStackTrace();
		}

		logger.info("retCode=0000;retMessage=扫描任务启动成功");
		retMap.put("retCode", "0000");
		retMap.put("retMessage", "扫描任务启动成功");
		return retMap;
	}
	
	//校验文件夹下是否有文件
	@Override
	public boolean isFileExist(String sourceId) {
		SourceTargetDef sourceTargetDef = sourceTargetDefMapper.selectByPrimaryKey(sourceId);
		Helper helper=new Helper();
		
		try{
			List<String> list = helper.getFiles(sourceTargetDef);
			if(null==list){
				return false;
			}	
		}catch(Exception e){
			e.printStackTrace();
			return false;
		}
		
		return true;
	}
	
	/**
	 * 读取MultipartFile内容
	 * 获取模板名称，敏感信息
	 * 校验二者二元库中是否存在
	 * @param uploadfile
	 * @return
	 */
	private String checkSecurityRuleIdByElementIdAndTemplateId(Users user,MultipartFile uploadfile){
		 	StringBuilder errorElementName = new StringBuilder();
			try {
				Map<String, List<Map>> sheetMap = ExcelUtil.readExcel(uploadfile);
				//获取sheet页 (一个sheet页对应一个同一个源的数据)
				Set<String> keySet = sheetMap.keySet();
				for (String key : keySet) {
					//获取sheet页数据
					List<Map> list = sheetMap.get(key);
					//循环遍历list获取每一行数据
					String templateId = "";
					String templateName = "";
					int index = 0;
					for (Map map : list) {
						index++;
						templateName = (String) map.get("模板");
						//根据模板名称查询模板ID
						List<ScanTemplate> list2 = scanTemplateMapper.queryByTemplateName(templateName);
						if(list2 != null && list2.size()>0){
							ScanTemplate scanTemplate = list2.get(0);
							templateId = scanTemplate.getTemplateId();
						}else{
							errorElementName.append("sheet '").append(key).append("' 中第 ").append(index).append(" 行模板  '").append(templateName).append("' 二元库中不存在;");
						}
						String sName = (String) map.get("源名称");
						String tempName = (String) map.get("模板");
						String colName = (String) map.get("列名");
						String owner = (String) map.get("用户");
						String tableName = (String) map.get("表名");
						String elementName = (String) map.get("敏感信息");
						if(sName != null && !"".equals(sName) &&tempName != null && !"".equals(tempName) && colName != null && !"".equals(colName) &&
						   owner != null && !"".equals(owner) &&tableName != null && !"".equals(tableName) &&elementName != null && !"".equals(elementName)){
						   String elementId = elementSearchDetailsMapper.getElementIdByName(elementName.trim());
						   if(elementId == null || "".equals(elementId)){
								errorElementName.append("sheet '").append(key).append("' 中第 ").append(index).append(" 行敏感信息  '").append(elementName).append("' 二元库中不存在;");
						   }else{
							   Map<String, String> map2 = templateRelationMapper.getSecurityRuleIdByElementId(templateId, elementId);
							   if(map2 == null){
									errorElementName.append("sheet '").append(key).append("' 中第 ").append(index).append(" 行敏感信息  '").append(elementName).append("' 模板中不存在;");
							   }
						   }
						}
					}
				}
			}catch(Exception e){
				e.printStackTrace();
			}
		
		
		return errorElementName.toString();
	}
	/* 
	 * lgw
	 * 导入脱敏授权
	 */
	@Override
	public String importExcel(Users user, MultipartFile uploadfile) {
		String name = uploadfile.getOriginalFilename();
		if(!name.endsWith(".xls") && !name.endsWith(".xlsx")){
			return -13+"&";
		}
		String errorElementName = checkSecurityRuleIdByElementIdAndTemplateId(user,uploadfile);
		if(null==errorElementName||!"".equals(errorElementName)){
			return errorElementName;
		}
		Connection conn = null;
		try {
			Map<String,String> mapSheet = new HashMap<String,String>();//保存成功导入的sheet页
			Map<String, List<Map>> sheetMap = ExcelUtil.readExcel(uploadfile);
			//获取sheet页 (一个sheet页对应一个同一个源的数据)
			Set<String> keySet = sheetMap.keySet();
			int error = 0;
			for (String key : keySet) {
				Map<String,Set<String>> tabsMap = new HashMap<String,Set<String>>(); //保存用户和表
				Set<String> tabsSet = null;
				Map<String,Set<String>> colsMap = new HashMap<String,Set<String>>(); //保存列
				Set<String> colsSet = null;
				List<ScanResults> listResults = new ArrayList<ScanResults>();
				//获取sheet页数据
				List<Map> list = sheetMap.get(key);
				if(null == list || list.size() == 0){
					error++;
					if(keySet.size() == error){
						return -11+"&"+key;
					}
					continue;
				}
				//循环遍历list获取每一行数据
				String sourceName = "";
				String templateId = "";
				String templateName = "";
				String tabowner = "";
				String owner = "";
				String colName = "";
				String tableName = "";
				String elementName ="";
				int index = 0;
				int num = 0;
	 			String userId = user.getUserId();
	 			Date date = new Date();
	 			String scanTaskId = UUIDUtil.getUUID();
				for (Map map : list) {
					if(index==0){
						sourceName = (String) map.get("源名称");
						templateName = (String) map.get("模板");
						//根据模板名称查询模板ID
						List<ScanTemplate> list2 = scanTemplateMapper.queryByTemplateName(templateName);
						if(list2 != null && list2.size()>0){
							ScanTemplate scanTemplate = list2.get(0);
							templateId = scanTemplate.getTemplateId();
						}else{
							//模板不重在
							clearData(mapSheet);
							return -1+"&"+key;
						}
					}
					String sName = (String) map.get("源名称");
					String tempName = (String) map.get("模板");
					colName = (String) map.get("列名");
					owner = (String) map.get("用户");
					tableName = (String) map.get("表名");
					elementName = (String) map.get("敏感信息");
					if(sName != null && !"".equals(sName) &&
					   tempName != null && !"".equals(tempName) &&
					   colName != null && !"".equals(colName) &&
					   owner != null && !"".equals(owner) &&
					   tableName != null && !"".equals(tableName) &&
					   elementName != null && !"".equals(elementName)){
						
						if(!(sName.trim().equals(sourceName.trim()))){
							clearData(mapSheet);
							return -5+"&"+"一个sheet页同时存在两个源："+sourceName.trim()+"和"+sName.trim();
						}
						if(!tempName.trim().equals(templateName.trim())){
							clearData(mapSheet);
							return -14+"&"+"一个sheet页同时存在两个模板："+templateName.trim()+"和"+tempName.trim();
						}
						if(!(tabowner.contains(owner.trim()+","))){
							tabowner += owner.trim()+",";
						}
						if(tabsMap.containsKey(owner.trim())){
							if(!tabsSet.contains(tableName.trim())){
								tabsSet.add(tableName);
								tabsMap.put(owner.trim(), tabsSet);
							}
						}else{
							tabsSet = new HashSet<String>();
							tabsSet.add(tableName);
							tabsMap.put(owner.trim(), tabsSet);
						}
						
						String ownertable = owner.trim()+"&"+tableName;
						if(colsMap.containsKey(ownertable)){
							if(!colsSet.contains(colName)){
								colsSet = colsMap.get(ownertable);
								colsSet.add(colName);
								colsMap.put(ownertable, colsSet);
							}
						}else{
							colsSet = new HashSet<String>();
							colsSet.add(colName);
							colsMap.put(ownertable, colsSet);
						}
						String elementId = elementSearchDetailsMapper.getElementIdByName(elementName.trim());
						if(elementId == null || "".equals(elementId)){
							clearData(mapSheet);
							return -9+"&"+key;	
						}
						//根据敏感信息ID和模板ID,查询算法ID
						Map<String, String> map2 = templateRelationMapper.getSecurityRuleIdByElementId(templateId, elementId);
						if(map2 == null){
							clearData(mapSheet);
							return -12+"&"+key;	
						}
						ScanResults scanResults = new ScanResults();
						String securityRuleId = map2.get("securityRuleId");
		 				String id = UUIDUtil.getUUID();
		 				scanResults.setScanResultsId(id); //扫描结果ID
		 				scanResults.setScanTaskId(scanTaskId); //扫描任务ID
		 				scanResults.setTableOwner(owner.trim()); //用户
		 				scanResults.setTableName(tableName); //表名
		 				scanResults.setColumnName(colName.trim()); //列名
		 				scanResults.setElementName(elementName.trim()); //敏感信息
		 				scanResults.setElementId(elementId); //敏感信息ID
		 				scanResults.setSelectedAlgorithm(securityRuleId); //脱敏算法ID
		 				scanResults.setScanDate(date); //扫描日期
		 				scanResults.setStatus(3); // 状态
		 				scanResults.setScanWay(1+""); //扫描方式
		 				scanResults.setCreatedBy(userId); //创建的用户
		 				scanResults.setCreationDate(date); //创建时间
		 				scanResults.setMatchingType(1);
		 				listResults.add(scanResults);
					}else{
						clearData(mapSheet);
						return -11+"&"+key;
					}
					index++;
				}
				//根据源名称查询
				SourceTargetDef sourceTargetDef = sourceTargetDefMapper.selectSourceByName(sourceName.trim());
				if(sourceTargetDef != null){
					String sourceTargetId = sourceTargetDef.getSourceTargetId();
					String mediaType = sourceTargetDef.getMediaType();
					String dataBase = sourceTargetDef.getDataBase();
					ScanTask scanTask = new ScanTask();
					ConnectionBroker connectionBroker =new ConnectionBroker();
					//Connection con = connectionBroker.makeConnection(sourceTargetId, null);
					if(mediaType.equalsIgnoreCase("DB")){
						try {
							try {
								conn = connectionBroker.makeConnection(sourceTargetDef, "");
							} catch (Exception e) {
								logger.info("[ScanServiceImpl.java] importExcel() 数据库连接异常!"+e.getMessage());
								clearData(mapSheet);
								return -2+"&"+key;	
							}
							if("AS400".equals(dataBase)){
								/**暂时不做验证**/
							}else{
								/**************************判断源下是否包含sheet页中所写的用户****************************/
								Helper helper=new Helper();
								List<String> owners = helper.getOwners(sourceTargetId);//获取源下所有用户
								String tabowners = tabowner.substring(0, tabowner.lastIndexOf(","));
								String[] split = tabowners.split(",");
								int count = 0;
								boolean flag1 = false;
								Map<String,List<String>> tablesMap = new HashMap<String,List<String>>();//封装用户下的表名
								

								for(int i=0;i<split.length;i++){
									for (int m=0;m<owners.size();m++) {
										if(owners.get(m).trim().equals(split[i])){
											List<String> tablesList = helper.getTabsByOwner(sourceTargetId,owners.get(m).trim(),conn);//获取用户下的所有表名
											tablesMap.put(owners.get(m).trim(),tablesList);
											count++;
											flag1 = true;
										}
									}
									if(!flag1){
										clearData(mapSheet);
										return -8+"&"+split[i];
									}
								}
								
								/****************************判断用户中的是否包含sheet页中的表名****************************/
								String temp = "";
								Set<String> setTable = null;
								List<String> listTable = null;
								Set<String> keySet3 = tabsMap.keySet();
								for (String key2 : keySet3) {
									setTable = tabsMap.get(key2);//excel中的表名set集合
									listTable = tablesMap.get(key2); //用户下所有的表名list集合
//									flag1 = listTable.containsAll(setTable);//判断表名是否正确 true存在 false不存在
//									if(!flag1){
//										break;
//									}
									
									for(String eb : setTable){
										
										 if(!listTable.contains(eb)){
											logger.error("setColumn>>::"+setTable);
											 logger.error("key2>>::"+key2);
											 logger.error(key2+"用户中"+eb+"表不存在");
											 flag1 = false;
											 clearData(mapSheet);
											return -10+"&"+key2+"用户中"+eb;
										 }
											
										
									}
									temp = key2;
								}
								/********************************判断列名*****************************************/
								if(flag1){
									String temp1 = "";
									Set<String> setColumn = null;
									List<String> colsByOwnerTabName = null;
									Set<String> keySet4 = colsMap.keySet();
									for (String key3 : keySet4) {
										String[] split2 = key3.split("&");
										setColumn = colsMap.get(key3);
										//SENDTO
										colsByOwnerTabName = helper.getColsByOwnerTabName(sourceTargetId,split2[0],split2[1],conn);
										
										for(String ex : setColumn){
											
											 if(!colsByOwnerTabName.contains(ex)){
												logger.error("setColumn>>::"+setColumn);
												 logger.error("key3>>::"+key3);
												 logger.error(split2[0]+"."+split2[1]+"表中"+ex+"字段不存在");
												 flag1 = false;
												 return -7+"&"+split2[0]+"."+split2[1]+"表中"+ex;
											 }
												
											
										}
										
										//flag1 = colsByOwnerTabName.containsAll(setColumn);
										temp1 = key3;
									}
//									if(!flag1){
//										logger.info("[有问题的列名]>>>>>>>>用户和表:"+temp1+"excel中的列:"+setColumn+"表的所有列:"+colsByOwnerTabName);
//										clearData(mapSheet);
//										return -7+"&"+key;
//									}
								}else{
									clearData(mapSheet);
//									logger.info("[有问题的表]>>>>>>>>用户:"+temp+"excel中的表:"+setTable+"用户所有表:"+listTable);
//									return -10+"&"+key;
								}
							}
							scanTask.setScanType(1);
						} catch (Exception e) {
							clearData(mapSheet);
							e.printStackTrace();
							logger.info("[ScanServiceImpl.java] importExcel() 数据库类型导入异常!"+e.getMessage());
							return 0+"&";
						}
					}else if(mediaType.equalsIgnoreCase("FILE")){
						/***********************************获取文件路径 判断是否存在****************************************/
						try {
							Helper helper1=new Helper();
							String tabowners = tabowner.substring(0, tabowner.lastIndexOf(","));
							String[] split3 = tabowners.split(",");
							File file = new File(sourceTargetDef.getFilePath());
				            if(!file.exists()){
				            	//文件路径不重在
				            	clearData(mapSheet);
				            	return -3+"&"+key;        	
				            }
				          //查询源下是否有数据
							Helper help = new Helper();
							List<String> files = help.getFiles(sourceTargetDef);
							if(files == null || files.size()<0){
								//源下无数据
								clearData(mapSheet);
								return -4+"&"+key;  
							}
							/*********************************判断文件是否存在**************************************/
							boolean flag2 = false;
							if(!split3[0].equals(sourceTargetDef.getFilePath())){
								//用户不存在
								clearData(mapSheet);
								return -8+"&"+key;
							}else{
								Set<String> set = tabsMap.get(split3[0]);//获取excel中所有的文件
								flag2 = files.containsAll(set);
							}
							if(flag2){
								Set<String> keySet7 = colsMap.keySet();
								for (String key3 : keySet7) {
									String[] split4 = key3.split("&");
									Set<String> set = colsMap.get(key3);
									List<String> colsByFile = helper1.getColsByFile(split4[1], sourceTargetDef);
									flag2 = colsByFile.containsAll(set);
									if(!flag2){
										break;
									}
								}
								if(!flag2){
									clearData(mapSheet);
									return -7+"&"+key;
								}
							}else{
								clearData(mapSheet);
								return -10+"&"+key;
							}
				            scanTask.setScanType(2);
						} catch (Exception e) {
							clearData(mapSheet);
							logger.info("[ScanServiceImpl.java] importExcel() 文件类型导入异常!"+e.getMessage());
							return 0+"&";
						}
					}
					
					scanTask.setScanTaskId(scanTaskId);
					scanTask.setScanTaskName(sourceName+System.currentTimeMillis());
					scanTask.setSourceTargetId(sourceTargetId);
					scanTask.setTemplateId(templateId);
					scanTask.setConfigWay(2);
					scanTask.setScanWay(1);
					scanTask.setCreationDate(new Date());
					scanTask.setCreatedBy(user.getUserId());
					scanTask.setStatus(0);
					scanTask.setScanNo(connectionBroker.getSequence("HD_SCAN_TASK", 0)+"");
					scanTask.setTabowners(tabowner.substring(0, tabowner.lastIndexOf(",")));
					try {
						scanTaskMapper.insertSelective(scanTask);
						num =scanResultsMapper.batchAddScanResults(listResults);
						if(num>0){
							mapSheet.put(key, scanTaskId);
							ScanTask updateScanTask = new ScanTask();
							updateScanTask.setScanTaskId(scanTaskId);
							updateScanTask.setStatus(3);
							updateScanTask.setStartDate(new Date());
							updateScanTask.setEndDate(new Date());
							updateScanTask.setLastUpdateDate(new Date());
							scanTaskMapper.updateByPrimaryKeySelective(updateScanTask);
						}
						
						//AS400插入临时表
						 if("AS400".equalsIgnoreCase(sourceTargetDef.getDataBase())){//如果是AS400
							  //判断是否入400 TMFLDCA表 [Y入,其他不入]
							  if("Y".equalsIgnoreCase(ParamUtil.getParamValue("INSERTTMFLDCAMASK"))){//插入TMFLDCA表
								  ScanResultsMapper scanResdm = (ScanResultsMapper)SpringUtil.getBean("scanResultsMapper");
								  //获取扫描结果中的用户名,表名
								  List<ScanResults> scanResults = scanResdm.getScanResultOwnerAndNameByScanTaskId(scanTask.getScanTaskId());
								  if(null==scanResults || scanResults.size()==0){
									  logger.info("该任务无扫描结果");
									  return 1+"&";
								  }
								  //获取源的连接
								  As400Broker ob=new As400Broker();
								  Connection as400Conn=null;
								  Statement st=null;
								  ResultSet rs=null;
								  try {
									  as400Conn = ob.getAs400ConnById(sourceTargetDef.getSourceTargetId());
									  st=as400Conn.createStatement();
									  String strTableName="";
									  String strTableOwner="";
									  //获取源表的schema
									  String schemaName=ParamUtil.getParamValue("AS400SCHEMANAME");
									  //删除原临时表记录
									  String del_sql="delete from "+schemaName+".TMFLDCA";
									  st.execute(del_sql);
									  for (ScanResults scanResult : scanResults) {
										  Map<String,String> map=new HashMap<String, String>();
										  strTableOwner=scanResult.getTableOwner();
										  strTableName=scanResult.getTableName();
										  String sql = "select column_name resultValue1,system_column_name resultValue2 from qsys2.syscolumns where system_table_name='"+strTableName.toUpperCase().trim()+"' and table_schema='"+strTableOwner.toUpperCase().trim()+"'";
										  rs = st.executeQuery(sql);
										  //将列名和系统列名放入map
										  while(rs.next()){
											  map.put(rs.getString("resultValue1"), rs.getString("resultValue2"));
										  }
										  //查询扫描结果中所有敏感的信息
										  List<ScanResultsBean> scanResultBeans = scanResdm.getAS400_TMFLDCA_ScanConfResult(scanTask.getScanTaskId(),strTableOwner,strTableName);
										  for (ScanResultsBean scanResultsBean : scanResultBeans) {
											  String columnName=scanResultsBean.getColumnName();
											  String as400ElementName=scanResultsBean.getElementName();
											  //获取系统列名
											  String column = map.get(columnName);
											  //获取对应算法名称
											  String ruleActualName = DictUtil.dicMap.get("AS400_ELEMENT_ALGORITHM").get(as400ElementName);
											  if(null==ruleActualName){//没有对应算法,跳过本次循环
												  continue;
											  }
											  /**
											   * LABEL ON COLUMN LIBTM0706.TMFLDCA
																( FCFNAME IS '文件名' ,
																FCLNAME IS '库名' ,
																FCCNAME IS '字段名' ,
																FCALGID IS '脱敏算法名' ,
																FCBZ IS '备注' ) ;
											   * */
											  String sqlInsert ="insert into "+schemaName+".TMFLDCA (FCFNAME,FCLNAME,FCCNAME,FCALGID,FCBZ) values ('"+strTableName+"','"+strTableOwner+"','"+column+"', '"+ruleActualName+"','')";
											  st.execute(sqlInsert);
										  }
									  }
								} catch (Exception e) {
									e.printStackTrace();
								}finally{
									try {
										if(null!=as400Conn){
											as400Conn.close();
											as400Conn=null;
										}
										if(null!=rs){
											rs.close();
											rs=null;
										}
										if(null!=st){
											st.close();
											st=null;
										}
									} catch (SQLException e) {
										e.printStackTrace();
									}
								}
							  }
						 }
					} catch (Exception e) {
						clearData(mapSheet);
						logger.info("[ScanServiceImpl.java] importExcel() 批量插入数据异常!"+e.getMessage());
						return 0+"&";
					}
				}else{
					clearData(mapSheet);
					return -6+"&"+key;
				}
			}
			return 1+"&";
		} catch (Exception e) {
			e.printStackTrace();
			return 0+"&";
		}finally{
			try {
				if(conn != null)
				   conn.close();
			} catch (Exception e2) {
				e2.printStackTrace();
			}
		}
		
	}

	/**
	 * lgw
	 * 导入脱敏授权失败后清除导入成功的数据
	 */
	public void clearData(Map<String,String> mapSheet){
		
		Set<String> keySet2 = mapSheet.keySet();
		for(String key2:keySet2){
			String stId = mapSheet.get(key2);
			try {
				scanResultsMapper.deleteByTaskId(stId);
				scanTaskMapper.deleteByPrimaryKey(stId);
			} catch (Exception e) {
				logger.info("[ScanServiceImpl.java] importExcel() 导入文件异常,清除导入的数据");
				e.printStackTrace();
			}
		}
	}

	/**
	 * lgw 
	 * Excel导入成功更新任务状态
	 */
	@Override
	public void updateStatusByPrimaryKey(ScanTask scanTask) {
		scanTaskMapper.updateByPrimaryKeySelective(scanTask);
	}
	
	
	/**
	 * 获得所有算法id和name
	 */
	@Override
	public List<Map<String, String>> getAllAlgorithmIdAndName() {
		List<Map<String, String>> list = securityRulesMapper.getSecurityRuleIdAndName();
		return list;
	}
	
	/**
	 * 查询源的类型（文件或数据库）
	 * @param dataSourceId
	 * @return
	 */
	@Override
	public String isFileOrDataBase(String dataSourceId) {
		String  isFileOrDatabase = sourceTargetDefMapper.isFileOrDatabase(dataSourceId);
		return isFileOrDatabase;
	}

	@Override
	public List<ScanResultConfErrorInfBean> getScanConfErrorInfoResult(
			String scanTaskId,
			ScanResultConfErrorInfBean scanResultConfErrorInfBean,
				String onSortColumn,
				String onOrderColumn) {
		Date end=scanResultConfErrorInfBean.getLastUpdateDate();
		if(end!=null){
			SimpleDateFormat formatter = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
			String endDate = formatter.format(end);
			String[] split = endDate.split(" ");
			ParsePosition pos = new ParsePosition(0);
			Date date = formatter.parse(split[0]+" 23:59:59", pos);
			scanResultConfErrorInfBean.setLastUpdateDate(date);
		}	
		List<ScanResultConfErrorInfBean> lists=scanTaskErrorInfMapper.getScanConfErrorInfResultSort(scanTaskId,scanResultConfErrorInfBean,onSortColumn,onOrderColumn);
			return lists;
	}
	
	/** 
	 * 针对按表扫描,插入要扫描的表
	 */
	@Override
	public ScanTask addScanTables(ScanTask scanTask, String scanResultsdata) {
		if(null != scanResultsdata && !"".equalsIgnoreCase(scanResultsdata)){
			List<ScanTaskTables> scanTaskTables = new ArrayList<ScanTaskTables>();
			String[] datas = scanResultsdata.split(",");
			//要扫描的表用户
			Set<String> owners = new HashSet<String>();
			for (String data : datas) {//要扫描的表和表用户
				ScanTaskTables scanTaskTable = new ScanTaskTables();
				scanTaskTable.setId(UUIDUtil.getUUID());
				scanTaskTable.setScanTaskId(scanTask.getScanTaskId());
				String[] ownerAndName = data.split("&",-1);
				scanTaskTable.setTabowner(ownerAndName[0]);
				scanTaskTable.setTablename(ownerAndName[1]);
				owners.add(ownerAndName[0]);
				scanTaskTables.add(scanTaskTable);
			}
			scanTaskTablesMapper.insertTableOwners(scanTaskTables);
			//将表用户转换为String
			String owner = "";
			for (String tabOwner : owners) {
				owner +=tabOwner+ ",";
			}
			scanTask.setTabowners(owner.substring(0, owner.lastIndexOf(",")));
		}
		return scanTask;
	}
	
	/**
	 * 查询要扫描的表
	 */
	@Override
	public List<String> queryScanTables(String scanTaskId) {
		List<ScanTaskTables> scanTaskTables = scanTaskTablesMapper.queryScanTables(scanTaskId);
		List<String> tables = new ArrayList<String>();
		String table = "";
		for (ScanTaskTables scanTaskTable : scanTaskTables) {
			table = scanTaskTable.getTabowner()+"&"+scanTaskTable.getTablename();
			tables.add(table);
		}
		return tables;
	}
	
	/**
	 * 修改扫描的表
	 */
	@Override
	@Transactional
	public ScanTask editScanTables(ScanTask scanTask, String scanResultsdata) {
		//删除原扫描任务下的所有的表
		scanTaskTablesMapper.deleteByScanTaskId(scanTask.getScanTaskId());
		//插入新的要扫描的表
		if(null != scanResultsdata && !"".equalsIgnoreCase(scanResultsdata)){
			List<ScanTaskTables> scanTaskTables = new ArrayList<ScanTaskTables>();
			String[] datas = scanResultsdata.split(",");
			//要扫描的表用户
			Set<String> owners = new HashSet<String>();
			for (String data : datas) {//要扫描的表和表用户
				ScanTaskTables scanTaskTable = new ScanTaskTables();
				scanTaskTable.setId(UUIDUtil.getUUID());
				scanTaskTable.setScanTaskId(scanTask.getScanTaskId());
				String[] ownerAndName = data.split("&",-1);
				scanTaskTable.setTabowner(ownerAndName[0]);
				scanTaskTable.setTablename(ownerAndName[1]);
				owners.add(ownerAndName[0]);
				scanTaskTables.add(scanTaskTable);
			}
			scanTaskTablesMapper.insertTableOwners(scanTaskTables);
			//将表用户转换为String
			String owner = "";
			for (String tabOwner : owners) {
				owner +=tabOwner+ ",";
			}
			scanTask.setTabowners(owner.substring(0, owner.lastIndexOf(",")));
		}
		return scanTask;
	}
	
	/**
	 * 根据上传文件添加扫描信息
	 */
	@Override
	public String addScanTablesByFile(ScanTask scanTask, MultipartFile file) {
		InputStream is = null;
		Reader isr = null;
		BufferedReader reader = null;
		List<String> tables = new ArrayList<String>();
		try {
			is=file.getInputStream();
			isr = new InputStreamReader(is,ParamUtil.getParamValue("MASK_INFO_CHARSET"));
			reader = new BufferedReader(isr);
			String line = null;
			List<ScanTaskTables> scanTaskTables = new ArrayList<ScanTaskTables>();//装入要扫描的表信息
			Set<String> owners = new HashSet<String>();//装填要扫描的用户
			String separator = "\\|";
			Helper helper = new Helper();
			List<String> rOwners = helper.checkOwners(scanTask.getSourceTargetId());//获取当前源下的所有用户
			while((line = reader.readLine())!=null){
				if(null != line && !"".equalsIgnoreCase(line)){
					String[] datas = line.split(separator,-1);
					String owner = datas[1];
					if(owner.startsWith("\"") && owner.endsWith("\"")){//如果存在双引,去除用户前后的双引
						owner = owner.replace("\"", "");
					}
					if("".equals(owner)){
						return "用户不能为空!";
					}
					if(!rOwners.contains(owner)){
						return "源下无该用户 :"+owner;
					}
					String table = datas[2];
					if(table.startsWith("\"") && table.endsWith("\"")){
						table = table.replace("\"", "");
					}
					if("".equals(table)){
						return "表名不能为空!";
					}
					//判断用户下是否存在该表
					List<String> tabs = helper.getTabsByOwner(scanTask.getSourceTargetId(),owner);
					if(!tabs.contains(table)){
						return "用户下无该表:"+table;
					}
					if(tables.contains(owner+"."+table)){
						return owner+"."+table+"表重复!";
					}
					tables.add(owner+"."+table);
					//要扫描的表用户
					ScanTaskTables scanTaskTable = new ScanTaskTables();
					scanTaskTable.setId(UUIDUtil.getUUID());
					scanTaskTable.setScanTaskId(scanTask.getScanTaskId());
					scanTaskTable.setTabowner(owner);
					scanTaskTable.setTablename(table);
					owners.add(owner);
					scanTaskTables.add(scanTaskTable);
				}
			}
			
			SourceTargetDefMapper sourceTargetDefMapper = (SourceTargetDefMapper)SpringUtil.getBean("sourceTargetDefMapper");

			//gp 返回分区表对应的主表，
			SourceTargetDef std = sourceTargetDefMapper.selectByPrimaryKey(scanTask.getSourceTargetId());
			if("GREENPLUM".equalsIgnoreCase(std.getDataBase())){
				// TODO GP 通过分区表得到主表
				scanTaskTables = GPUtils.getMainTables(std,scanTaskTables);
			}
			
			scanTaskTablesMapper.insertTableOwners(scanTaskTables);
			//将表用户转换为String
			String owner = "";
			for (String tabOwner : owners) {
				owner +=tabOwner+ ",";
			}
			scanTask.setTabowners(owner.substring(0, owner.lastIndexOf(",")));
			return null;
		} catch (Exception e) {
			logger.error("文件读取失败:"+e.getMessage());
			e.printStackTrace();
			return "文件读取失败:"+com.core.utils.StringUtils.getRetMessage(e.getMessage(), 300);
		}finally{
			try {
				if(null != reader){
					reader.close();
					reader = null;
				}
				if(null != is){
					is.close();
					is = null;
				}
				if(null != isr){
					isr.close();
					isr = null;
				}
			} catch (IOException e) {
				e.printStackTrace();
			}
		}
	}
	
	/**
	 * 根据上传文件修改要扫描的文件信息
	 * @param scanTask
	 * @param file
	 * @return
	 */
	@Override
	@Transactional
	public String editScanTablesByFile(ScanTask scanTask, MultipartFile file) {
		//删除原扫描任务下的所有的表
		scanTaskTablesMapper.deleteByScanTaskId(scanTask.getScanTaskId());
		InputStream is = null;
		Reader isr = null;
		BufferedReader reader = null;
		try {
			is=file.getInputStream();
			isr = new InputStreamReader(is,ParamUtil.getParamValue("MASK_INFO_CHARSET"));
			reader = new BufferedReader(isr);
			String line = null;
			List<ScanTaskTables> scanTaskTables = new ArrayList<ScanTaskTables>();//装入要扫描的表信息
			Set<String> owners = new HashSet<String>();//装填要扫描的用户
			String separator = "\\|";
			Helper helper = new Helper();
			List<String> rOwners = helper.checkOwners(scanTask.getSourceTargetId());//获取当前源下的所有用户
			List<String> tables = new ArrayList<String>();
			//gp 返回分区表对应的主表，
			SourceTargetDef std = sourceTargetDefMapper.selectByPrimaryKey(scanTask.getSourceTargetId());
			while((line = reader.readLine())!=null){
				if(null != line && !"".equalsIgnoreCase(line)){
					String[] datas = line.split(separator,-1);
					String owner = datas[1];
					if(owner.startsWith("\"") && owner.endsWith("\"")){//如果存在双引,去除用户前后的双引
						owner = owner.replace("\"", "");
					}
					if("".equals(owner)){
						return "用户不能为空!";
					}
					if(!rOwners.contains(owner)){
						return "源下无该用户 :"+owner;
					}
					String table = datas[2];
					if(table.startsWith("\"") && table.endsWith("\"")){
						table = table.replace("\"", "");
					}
					if("".equals(table)){
						return "表名不能为空!";
					}
					//判断用户下是否存在该表
					List<String> tabs = helper.getTabsByOwner(scanTask.getSourceTargetId(),owner);
					if(!tabs.contains(table)){
						return "用户下无该表:"+table;
					}
					if(tables.contains(owner+"."+table)){
						return owner+"."+table+"表重复!";
					}
					tables.add(owner+"."+table);
					//要扫描的表用户
					ScanTaskTables scanTaskTable = new ScanTaskTables();
					scanTaskTable.setId(UUIDUtil.getUUID());
					scanTaskTable.setScanTaskId(scanTask.getScanTaskId());
					scanTaskTable.setTabowner(owner);
					scanTaskTable.setTablename(table);
					owners.add(owner);
					scanTaskTables.add(scanTaskTable);
				}
			}
			if("GREENPLUM".equalsIgnoreCase(std.getDataBase())){
				// TODO GP 通过分区表得到主表
				scanTaskTables = GPUtils.getMainTables(std,scanTaskTables);
			}
			scanTaskTablesMapper.insertTableOwners(scanTaskTables);
			//将表用户转换为String
			String owner = "";
			for (String tabOwner : owners) {
				owner +=tabOwner+ ",";
			}
			scanTask.setTabowners(owner.substring(0, owner.lastIndexOf(",")));
			return null;
		} catch (Exception e) {
			logger.error("文件读取失败:"+e.getMessage());
			e.printStackTrace();
			return "文件读取失败:"+com.core.utils.StringUtils.getRetMessage(e.getMessage(), 300);
		}finally{
			try {
				if(null != reader){
					reader.close();
					reader = null;
				}
				if(null != is){
					is.close();
					is = null;
				}
				if(null != isr){
					isr.close();
					isr = null;
				}
			} catch (IOException e) {
				e.printStackTrace();
			}
		}
	}
	
	//根据扫描结果id得到敏感信息百分比
	public List<ScanResultsDetail> getPercentByScanResultsId(String scanResultsId)
	{
		ScanResults scanResult = scanResultsMapper.selectByPrimaryKey(scanResultsId);
		
		List<ScanResultsDetail> listDetail= scanResultsDetailMapper.getScanResultsDetailList(scanResult.getScanTaskId(), 
				scanResult.getTableOwner(), scanResult.getTableName(),scanResult.getColumnName());
		
		return listDetail;
	}

	@Override
	public int updateScanStatusByScanTaskId(String scanTaskId, String status) {
		
		return scanTaskMapper.updateScanStatusByScanTaskId(scanTaskId,status);
	}
	
	@Override
	public void addTimedTask(ScanTimedVo scanTimedVo) {
		scanTaskMapper.addTimedTask(scanTimedVo);
	}
	
	@Override
	public void deleteTimedTask(String scanTaskId) {
		taskMapper.deleteTimedTaskByTaskId(scanTaskId);
	}
	
	@Override
	public int updateTimedTask(ScanTimedVo scanTimedVo) {
		ScanTimedVo stv = scanTaskMapper.getScanTimedVoByScanTaskId(scanTimedVo.getScanTaskId());
		if(stv != null){
			return scanTaskMapper.updateTimedTask(scanTimedVo); 
		}else{
			scanTimedVo.setTimed_id(UUIDUtil.getUUID());
			return scanTaskMapper.addTimedTask(scanTimedVo); 
		}
	}
	
	@Override
	public ScanTimedVo getScanTimedVoByScanTaskId(String scanTaskId) {
		return scanTaskMapper.getScanTimedVoByScanTaskId(scanTaskId);
	}
}