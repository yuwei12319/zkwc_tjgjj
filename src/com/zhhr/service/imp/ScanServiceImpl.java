package com.zhhr.service.imp;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.text.ParsePosition;
import java.text.SimpleDateFormat;
import java.util.*;

import javax.annotation.Resource;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.core.scan.CompareScanAndMetaTaskManager;
import com.zhhr.dao.*;
import com.zhhr.entity.*;
import com.zhhr.service.ReportsSummaryService;
import com.zhhr.util.*;
import com.zhhr.vo.*;
import net.sf.json.JSONObject;

import org.apache.log4j.Logger;
import org.apache.poi.xssf.usermodel.XSSFCell;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.json.JSONException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import plugin.util.ComScanTask;

import com.as400.utils.As400Broker;
import com.core.mask.bean.TaskMsg;
import com.core.scan.ScanTaskManager;
import com.core.utils.ConnectionBroker;
import com.core.utils.DBUtils;
import com.core.utils.FileUtils;
import com.core.utils.Helper;
import com.core.utils.XmlUtils;
import com.greenplum.utils.GPUtils;
import com.zhhr.entity_http.AutoDsdSourceTask;
import com.zhhr.entity_http.AutoDsdTask;
//import com.zhhr.entity_http.AutoDsdSourceTask;
//import com.zhhr.entity_http.AutoDsdTask;
import com.zhhr.service.ScanService;

/**
 * @author yuwei
 *
 *2016-12-15 上午10:20:24
 */

@Service("scanService")
public class ScanServiceImpl extends OrgService implements ScanService {

	private static Logger logger = Logger.getLogger(ScanServiceImpl.class);

	@Resource
	private ScanTaskMapper scanTaskMapper;

	@Resource
	private TPushSystemlistTmpMapper systemlistTmpMapper;

	@Resource
	private SourceTargetDefMapper sourceTargetDefMapper;

	@Resource
	private ScanResultsMapper scanResultsMapper;

	@Resource
	private ScanResultsDetailMapper scanResultsDetailMapper;

	@Resource
	private ScanTemplateMapper scanTemplateMapper;

	@Resource
	private TaskMapper taskMapper;
	@Resource
	private OuRoleMapper ouRoleMapper;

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
	private ScanTaskTablesMapper scanTaskTablesMapper;

	@Resource
	private HdFstableInfoMapper hdFstableInfoMapper;

	@Resource
	private TableTaskMapper tableTaskMapper;

	@Resource
	private SourceUserMapper sourceUserMapper;


	@Resource
	private VersionMapper versionMapper;

	@Resource
	private CompareScanMetaResultMapper compareScanMetaResultMapper;

	@Resource
	private DsdMetaCheckMapper dsdMetaCheckMapper;

	@Resource
	private DsdMetaCheckResultMapper dsdMetaCheckResultMapper;

	@Resource
	private ReportsSummaryService reportsSummaryService;

	/**
	 * @param args
	 */
	public static void main(String[] args) {


		/*TESTA_1_1","fileSuffix":".txt","filePath":"/data/2024012504/TESTA_1_1/","fileSeparator":"0x02","attribute1":"","threadCount":"1","excelPath":"/home/flow_data/202401/20240125170314.xls","fileCharset":"UTF-8","sourceName":"TESTA","attribute2":"870"}
		SZ_DMT_1_1*/

		System.out.println(getRealSysCode("TESTA_1_1"));
		System.out.println(getRealSysCode("SZ_DMT_1_1"));

		System.out.println(FileUtils.getEndDir("/data/file/NOWACCDTA/"));


		String aa = "TESTA-测试数据脱敏平台";


		System.out.println(aa.split("\\-")[0]);

		String etaMinganStr="XD8NAME^";
		try{
			System.out.println(etaMinganStr.split("\\^",-1)[1]);
			System.out.println(etaMinganStr.split("\\^",-1)[1].equals(""));
		}catch(Exception e){
			e.printStackTrace();
		}


		String schema = "ACC^TUOMIN";

		System.out.println(schema.split("\\^",-1)[0]+"|"+schema.split("\\^",-1)[1]);


		String scanTaskName="SJH_O_CRE_BUSINESS_DUEBILL";
		if(scanTaskName.indexOf("SJH_")==0){
			System.out.println(scanTaskName.substring(4,scanTaskName.length()));
		}

		System.out.println( getRealSysCode("ABC"));

		System.out.println( getRealSysCode("ABC1"));

		System.out.println( getRealSysCode("ABCs1"));

		System.out.println( getRealSysCode("ABCD_2"));

		System.out.println( getRealSysCode("ABC_1_1"));

		/*Resource cr = (Resource) new ClassPathResource("spring-mybatis.xml");
		BeanFactory bf=new XmlBeanFactory((org.springframework.core.io.Resource) cr);
		ScanTemplateMapper userDao = (ScanTemplateMapper)bf.getBean("ScanTemplateMapper");*/

		//FileSystemResource rs = new FileSystemResource("D:\\work\\hdm_new_20161209\\src\\spring-mybatis.xml");TiDBPretreat
		//	BeanFactory factory = new XmlBeanFactory(rs);
		//	ScanTemplateMapper userDao = (ScanTemplateMapper )factory.getBean("ScanTemplateMapper");

		String tablename ="aa.bb";

		/*System.out.println(tablename.split(".")[0]);

		int j=0;
		for(int i=0;i<10;i++){
			j++;
			System.out.println(j);
		}*/
	}

	/**
	 * 获取任务信息
	 * @param id
	 * @return
	 */
	public ScanTask getScanTaskById(String id){
		return scanTaskMapper.selectByPrimaryKey(id);
	}
	@Override
	public ScanTask getScanTaskByScanTaskName(String scanTaskName) {
		return scanTaskMapper.selectByScanTaskName(scanTaskName);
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

		String sourceTargetId = scanTask.getSourceTargetId();

		//System.out.println(">>scanTask.getSourceTargetId()==:"+sourceTargetId);

		SourceTargetDef sourceTargetDef = sourceTargetDefMapper.selectByPrimaryKey(sourceTargetId);

		String fileTableOwner = null;
		if(sourceTargetDef.getMediaType().equalsIgnoreCase("FILE")){
			fileTableOwner = sourceTargetDef.getFilePath();
		}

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
			ElementSearchDetails esd = elementSearchDetailsMapper.selectByPrimaryKey(scanResultsRow[3]);
			scanResults.setAttribute3(esd.getAttribute1());
			scanResults.setAttribute4(esd.getAttribute6());
			//scanTask.
			if(scanResultsRow[0].contains("\\")||scanResultsRow[0].contains("/")){
				scanResults.setTableName(scanResultsRow[0]+scanResultsRow[1]);
			}else{
				scanResults.setTableName(scanResultsRow[1]);
			}

			scanResults.setTableOwner(fileTableOwner == null ? scanResultsRow[0] : fileTableOwner);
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
			scanResults.setAttribute5("UNAUDITED");
			scanResultsList.add(scanResults);

		}
		String tableOwnerNameStr = tableOwnerName.toString().substring(0, tableOwnerName.toString().lastIndexOf(","));
		scanTask.setTabowners(tableOwnerNameStr);
		try{

			//保存手工配置任务
			ConnectionBroker connectionbroker=new ConnectionBroker();
			scanTask.setScanNo(connectionbroker.getSequence("HD_SCAN_TASK", 0)+"");
			try{
				scanTaskMapper.insertSelective(scanTask);
			}catch(Exception e){
				e.printStackTrace();

				return -3;
			}

			count =scanResultsMapper.batchAddScanResults(scanResultsList);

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

		String sensitive = scanResultsBean.getSensitive();

		sensitive = (sensitive==null || "".equals(sensitive.trim()))?"ALL":sensitive;

		logger.info("扫描结果标识sensitive=："+sensitive);

		List<ScanResultsBean> lists=null;

		if("ALL".equals(sensitive)){
			lists = scanResultsMapper.getScanConfResultSortByAll(scanTaskId,scanResultsBean,onSortColumn,onOrderColumn);
		}else{
			lists = scanResultsMapper.getScanConfResultSort(scanTaskId,scanResultsBean,onSortColumn,onOrderColumn);
		}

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

		String sourceTargetId = scanTask.getSourceTargetId();

		//System.out.println(">>scanTask.getSourceTargetId()==:"+sourceTargetId);

		SourceTargetDef sourceTargetDef = sourceTargetDefMapper.selectByPrimaryKey(sourceTargetId);

		String fileTableOwner = null;
		if(sourceTargetDef.getMediaType().equalsIgnoreCase("FILE")){
			fileTableOwner = sourceTargetDef.getFilePath();
		}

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
			ElementSearchDetails esd = elementSearchDetailsMapper.selectByPrimaryKey(scanResultsRow[3]);
			scanResults.setAttribute3(esd.getAttribute1());
			scanResults.setAttribute4(esd.getAttribute6());
			if(scanResultsRow[0].contains("\\")){
				scanResults.setTableName(scanResultsRow[0]+scanResultsRow[1].substring(scanResultsRow[1].lastIndexOf("\\")+1));
			}else if(scanResultsRow[0].contains("/")){
				scanResults.setTableName(scanResultsRow[0]+scanResultsRow[1].substring(scanResultsRow[1].lastIndexOf("/")+1));
			}else{
				scanResults.setTableName(scanResultsRow[1]);
			}
			//scanResults.setTableName(scanResultsRow[1]);
			scanResults.setTableOwner(null == fileTableOwner ? scanResultsRow[0]:fileTableOwner);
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
			/*ElementSearchDetails esd = elementSearchDetailsMapper.selectByPrimaryKey(scanResults.getElementId());
			scanResults.setAttribute3(esd.getAttribute1());
			scanResults.setAttribute4(esd.getAttribute6());*/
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

		String DATA_XML_MASKING =  ParamUtil.getParamValue("DATA_XML_MASKING");

		if(null != DATA_XML_MASKING && DATA_XML_MASKING.equals("Y")) {
			str.replace("xml☆☆", "").replace("☆☆","");
		}


		return str;
	}


	//表级样本获取列名
	@Override
	public String tableSampleSensitiveView(String scanTaskId, String owner,
										   String tableName) {
		List<String> list=scanResultsMapper.tableSampleSensitiveView(scanTaskId,owner,tableName);

		if(null == list || list.size()<=0){
			return null;
		}
		String str = StringUtils.collectionToDelimitedString(list, ",");

		String DATA_XML_MASKING =  ParamUtil.getParamValue("DATA_XML_MASKING");

		if(null != DATA_XML_MASKING && DATA_XML_MASKING.equals("Y")) {
			str.replace("xml☆☆", "").replace("☆☆","");
		}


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

		return 0;
	}

	//通过taskId查询所有的扫描结果
	@Override
	public List<ScanResultsBean> getScanConfResultAll(String scanTaskId,String sensitive) {

		logger.info("导出数据标识sensitive=:"+sensitive);

		if("ALL".equals(sensitive)){
			return scanResultsMapper.getScanConfResultAll(scanTaskId);
		}else{
			return scanResultsMapper.getScanConfResultSensitive(scanTaskId);
		}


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
			e.printStackTrace();
			logger.error("更新扫描结果失败"+e.getMessage());
			return -1;
		}

	}

	//列级样本查看
	@SuppressWarnings({ "rawtypes", "unchecked" })
	@Override
	public DbLink getColumnSample(String scanTaskId,String sourceTargetId, String owner,
								  String tableName, String colName) {
		DbLink dL=new DbLink();
		try {
			//根据sourceTargetId查看是文件还是数据库
			SourceTargetDef sourceTargetDef = sourceTargetDefMapper.selectByPrimaryKey(sourceTargetId);
			if(sourceTargetDef==null){
				dL.setCode("01");
				dL.setMessage("找不到对应的源");
				return dL;
			}
			Helper helper=new Helper();
			if("SFTP".equalsIgnoreCase(sourceTargetDef.getMediaType())){//文件
				//N无头文件有列名
				List<Map> list = helper.getSftpFileData(tableName, colName, sourceTargetDef.getFileHeader().equals("N")?11:10, sourceTargetDef);
				dL.setCode("00");
				dL.setList(list);
				return dL;
			}else if("FILE".equalsIgnoreCase(sourceTargetDef.getMediaType())&&"D".equals(sourceTargetDef.getFileHeader())){
				//Dump文件
				List<Map> list = helper.getDumpFileData( scanTaskId, sourceTargetDef,  owner,
						tableName,  colName);
				dL.setCode("00");
				dL.setList(list);
				return dL;
			}else if("FILE".equalsIgnoreCase(sourceTargetDef.getMediaType())&&"J".equals(sourceTargetDef.getFileHeader())){
				//JSON文件
				//N无头文件有列名
				List<Map> list = helper.getJSONFileData(tableName, colName, sourceTargetDef.getFileHeader().equals("N")?11:10, sourceTargetDef);
				dL.setCode("00");
				dL.setList(list);
				return dL;
			}else if("FILE".equalsIgnoreCase(sourceTargetDef.getMediaType())){//文件
				//N无头文件有列名
				List<Map> list = helper.getFileData(tableName, colName, sourceTargetDef.getFileHeader().equals("N")?11:10, sourceTargetDef);
				dL.setCode("00");
				dL.setList(list);
				return dL;
			}else if("MongoDB".equalsIgnoreCase(sourceTargetDef.getDataBase())){//MongoDB 非关系型数据库，单独处理
				List<Map> list = helper.getMongoDBDataByTaskIdOwnerTabNameCol(scanTaskId,sourceTargetId,owner,tableName, colName, 10);
				dL.setCode("00");
				dL.setList(list);
				return dL;
			}else{//数据库
				String old_colName = colName;
				if(colName.indexOf("(XML字段，其中")>0){
					//COL10（XML字段，其中Name节点）   xml☆☆COL10☆☆Name
					colName = colName.replace("(XML字段，其中", "☆☆");
					colName = colName.replace("节点)","");
					colName = "xml☆☆"+colName;

				}

				// System.out.println(">>scanTaskId==:"+scanTaskId);
				List<Map> lists = helper.getDataByTaskIdOwnerTabNameCol(scanTaskId,sourceTargetId, owner, tableName, colName);

				List<Map> lists_new = new ArrayList<Map>();

				if(null != lists && lists.size()>=1){

					for(Map map:lists){

						//colName=colName.indexOf("☆☆")==-1?colName:("\""+colName.split("☆☆")[1]+"\"");

						//System.out.println(colName+">>Map:"+ map.get(colName));

						//COL10的敏感节点为fileloc

						String xml = (null == map.get(colName)?"":(String)map.get(colName));

						//if(colName.indexOf("xml☆☆")==0){
						if(null != xml && xml.indexOf("<?xml")==0){
							//	String xml_node = colName.split("☆☆")[2];

							//System.out.println("xml==:"+xml);
							//	System.out.println("xml_node==:"+xml_node);

							//	System.out.println(colName+">>xml:"+ XmlUtils.getXmlNodeValue(xml,xml_node));

							//	map.put(colName, XmlUtils.getXmlNodeValue(xml,xml_node));
							//	map.put(colName, xml.replace("<","＜").replace(">","＞"));
							//	map.put(colName, null!=xml?xml.replace("<","＜").replace(">","＞"):"");
							//	map.put(old_colName, null!=xml?xml.replace("<","＜").replace(">","＞"):"");
							//若字符串为xml进行格式化，页面美观展示
							xml=XmlUtils.format(xml);
							map.put(old_colName, null!=xml?xml.replace("<","&lt;").replace(">","&gt;"):"");
						}
						//	map.put(colName, XmlUtils.getXmlNodeValue((String)map.get(colName),colName));

						lists_new.add(map);
					}

				}


				dL.setCode("00");
				dL.setList(lists_new);
				//	dL.setList(lists);

				return dL;
			}
		} catch (Exception e) {
			e.printStackTrace();
			logger.error("获取列级样本错误"+e.getMessage());
			dL.setCode("01");
			dL.setMessage("获取列级样本错误:"+e.getMessage());
			return dL;
		}
	}
	//获取样本(表级)
	@SuppressWarnings({ "rawtypes", "unchecked" })
	@Override
	public DbLink getTableSample(String sourceTargetId, String owner,
								 String tableName, String scanTaskId) {
		DbLink dL=new DbLink();

		String DATA_XML_MASKING =  ParamUtil.getParamValue("DATA_XML_MASKING");

		if(null != DATA_XML_MASKING && DATA_XML_MASKING.equals("Y")) {
			dL.setCode("01");
			dL.setMessage("数据库xml模式暂不支持表级样本,请点击列级样本查看!");
			return dL;

		}


		try {
			//获取列名
			//String columns = tableSampleView(scanTaskId,owner,tableName);
			String columns = tableSampleSensitiveView(scanTaskId,owner,tableName);

			if(null == columns){
				dL.setCode("01");//失败
				dL.setMessage("该表无敏感字段");
				return dL;
			}
			//根据sourceTargetId查看是文件还是数据库
			SourceTargetDef sourceTargetDef = sourceTargetDefMapper.selectByPrimaryKey(sourceTargetId);
			if(sourceTargetDef==null){
				dL.setCode("01");//失败
				dL.setMessage("找不到对应的源");
				return dL;
			}
			Helper helper=new Helper();
			if("SFTP".equalsIgnoreCase(sourceTargetDef.getMediaType())){//文件
				//N无头文件有列名
				List<Map> list = helper.getSftpFileData(tableName, columns, sourceTargetDef.getFileHeader().equals("N")?11:10, sourceTargetDef);
				dL.setCode("00");//成功
				dL.setList(list);
				return dL;
			}else if("FILE".equalsIgnoreCase(sourceTargetDef.getMediaType())&&sourceTargetDef.getFileHeader().equals("J")){
				//JSON文件
				List<Map> list = helper.getJSONFileData(tableName, columns, sourceTargetDef.getFileHeader().equals("N")?11:10, sourceTargetDef);
				dL.setCode("00");//成功
				dL.setList(list);
				return dL;
			}else if("FILE".equalsIgnoreCase(sourceTargetDef.getMediaType())){//文件
				//N无头文件有列名
				List<Map> list = helper.getFileData(tableName, columns, sourceTargetDef.getFileHeader().equals("N")?11:10, sourceTargetDef);
				dL.setCode("00");//成功
				dL.setList(list);
				return dL;
			}else if("MongoDB".equalsIgnoreCase(sourceTargetDef.getDataBase())){//MongoDB
				List<Map> list = helper.getMongoDBDataByTaskIdOwnerTabNameCol(scanTaskId,sourceTargetId,owner,tableName, columns, 10);
				dL.setCode("00");//成功
				dL.setList(list);
				return dL;
			}else{//数据库
				List<Map> lists = helper.getDataByOwnerTabNameCol(sourceTargetId, owner, tableName, columns,scanTaskId);
				String columnsArr []= columns.split(",");
				//没有数据放一个空列名
				if(lists.size()==0){
					Map map = new HashMap();
					for(int i=0;i<columnsArr.length;i++){
						map.put(columnsArr[i], "");
					}
					lists.add(map);
				}
				dL.setCode("00");
				dL.setList(lists);
				return dL;
			}
		} catch (Exception e) {
			e.printStackTrace();
			logger.error("获取表级样本错误"+e.getMessage());
			dL.setCode("01");
			dL.setMessage("获取表级样本错误:"+e.getMessage());
			return dL;
		}
	}
	/**
	 * 所有查询列名
	 * @param tableId
	 * @return
	 */
	private  String getColumns(String tableId){
		TableColumnsTaskMapper tableColumnsTaskDm=(TableColumnsTaskMapper) SpringUtil.getBean("tableColumnsTaskMapper");
		List<TableColumnsTask> tableColumnsTasks = tableColumnsTaskDm.getTableColumnsTaskListByTableId(tableId);
		StringBuffer sb=new StringBuffer();
		sb.append("源/目标表,");
		String DATA_XML_MASKING =  ParamUtil.getParamValue("DATA_XML_MASKING");
		for (TableColumnsTask tableColumnsTask : tableColumnsTasks) {

			if(null != DATA_XML_MASKING && DATA_XML_MASKING.equals("Y")) {
				if(tableColumnsTask.getColumnName().indexOf("xml☆☆")==0){
					continue;
				}
			}
			sb.append(tableColumnsTask.getColumnName()+",");
		}
		String columns = sb.toString();
		columns=columns.substring(0,columns.lastIndexOf(","));
		return columns;
	}
	//对比样本查看表级


	public JSONObject getTableContrastSample(String taskId, String tableId){
		JSONObject json = new JSONObject();
		//通过taskId 获取 scanTaskId
		Task task=taskMapper.selectByPrimaryKey(taskId);
		TableTask tableTask=tableTaskMapper.selectByPrimaryKey(tableId);
		//通过 scanTaskId,owner tableName 获取源的列名
		String columns =  getColumns(tableId);
		//通过 sourceTargetId 获取源的信息
		//根据sourceTargetId查看是文件还是数据库
		SourceTargetDef sourceTargetDef = sourceTargetDefMapper.selectByPrimaryKey(task.getSourceId());
		if(sourceTargetDef==null){
			//dL.setCode("01");//失败
			json.put("code",01);
			//dL.setMessage("获取表级对比样本找不到对应的源");
			json.put("message", "获取表级对比样本找不到对应的源");
			return json;
		}
		Helper helper=new Helper();
		// 判断文件还是数据库
		if("FILE".equalsIgnoreCase(sourceTargetDef.getMediaType())){
			return json;
		}else{
			//数据库
			try {
				String columnsArr []= columns.split(",");
				String databaseType= DBUtils.getsourceTargeDefById(task.getSourceId()).getDataBase();
				String pkey=columnsArr[1];String unique_index="";String cols="";if(columns.contains(","))cols=columns.substring(columns.indexOf(",")+1);
				if(databaseType.equalsIgnoreCase("ORACLE")||databaseType.equalsIgnoreCase("MYSQL")||
						databaseType.equalsIgnoreCase("SQLSERVER")||databaseType.equalsIgnoreCase("INFORMIX")||
						databaseType.equalsIgnoreCase("SYBASE")||databaseType.equalsIgnoreCase("POSTGRESQL")){
					pkey=tablePrimaryKeyExist(task.getSourceId(), tableTask.getTableOwner(),tableTask.getTableName(),task.getScanTaskId());
					unique_index=tableUniqueIndexExist(task.getSourceId(), tableTask.getTableOwner(),tableTask.getTableName(),task.getScanTaskId());
					//pkey unique_index重排
					pkey=sortPkIndex(pkey,unique_index);
				}else if(databaseType.equalsIgnoreCase("DB2")){
					pkey=tablePrimaryKeyExist(task.getSourceId(), tableTask.getTableOwner(),tableTask.getTableName(),task.getScanTaskId());
					unique_index=tableUniqueIndexExist(task.getSourceId(), tableTask.getTableOwner(),tableTask.getTableName(),task.getScanTaskId());
					if(unique_index.contains(",+"))unique_index=unique_index.replace(",+", ",");
					if(unique_index.startsWith("+"))unique_index=unique_index.substring(1);
					//pkey unique_index重排
					pkey=sortPkIndex(pkey,unique_index);
				}
				//获取源的前三条语句
				List<LinkedHashMap<String,String>> sourceList = helper.getDataByOwnerTabNameColXML("source",task.getSourceId(), tableTask.getTableOwner(),tableTask.getTableName(),task.getScanTaskId(),pkey,cols);
				//获取目标的前三条语句
				List<LinkedHashMap<String,String>> targetList = helper.getDataByOwnerTabNameColXML("target",task.getTargetId(), tableTask.getTargetTableOwner(),tableTask.getTargetTableName(),task.getScanTaskId(),pkey,cols);

				//拼结果数据
				LinkedHashMap<String,String> emptyRowMap=new LinkedHashMap<String,String>();
				for(String column:columnsArr){
					emptyRowMap.put(column, "");
				}
				List<LinkedHashMap<String,String>> list =new ArrayList<LinkedHashMap<String,String>>();
				int tSize=targetList.size();
				for (int index = 0; index < sourceList.size(); index++) {

					list.add(sourceList.get(index));
					list.add(index<tSize?targetList.get(index):emptyRowMap);
				}
				// 构建title
				List<Map<String,String>> titleList=new ArrayList<Map<String,String>>();
				for(String column:columnsArr){
					HashMap<String,String>  map=new HashMap<String,String>();

					map.put("field", column.replace("\"", ""));
					map.put("title", column.replace("\"", ""));
					//map.put("formatter", "fDisplay");
					titleList.add(map);
				}

				json.put("rows", list);
				json.put("title", titleList);
				json.put("total", list.size());
				return json;
			} catch (Exception e) {
				logger.error("获取表级对比样本错误"+e.getMessage());
				//dL.setCode("01");
				json.put("code", "01");
				//dL.setMessage("获取表级对比样本错误:"+e.getMessage());
				json.put("message", "获取表级对比样本错误");
				return json;
			}

		}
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
		if("HDFS".equalsIgnoreCase(sourceTarget.getMediaType()) ||"FILE".equalsIgnoreCase(sourceTarget.getMediaType()) || "SFTP".equalsIgnoreCase(sourceTarget.getMediaType())){//文件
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
			//handle exception
			e.printStackTrace();
		}
		return list;
	}

	@SuppressWarnings("rawtypes")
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
		@SuppressWarnings("unused")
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


		if("SFTP".equals(sourceTargetDef.getMediaType())){

		}else if("HDFS".equals(sourceTargetDef.getMediaType())){


		}else{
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
	@SuppressWarnings("rawtypes")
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
	@SuppressWarnings("rawtypes")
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
							//if(!colsSet.contains(colName)){
								colsSet = colsMap.get(ownertable);
								colsSet.add(colName);
								colsMap.put(ownertable, colsSet);
							//}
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
								List<String> owners = helper.getOwners(sourceTargetId,conn);//获取源下所有用户
								String tabowners = tabowner.substring(0, tabowner.lastIndexOf(","));
								String[] split = tabowners.split(",");
								@SuppressWarnings("unused")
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
								@SuppressWarnings("unused")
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

										if(!listTable.contains(eb.trim())){
											logger.error("setColumn>>::"+setTable);
											logger.error("key2>>::"+key2);
											logger.error(key2+"用户中"+eb.trim()+"表不存在");
											flag1 = false;
											clearData(mapSheet);
											return -10+"&"+key2+"用户中"+eb.trim();
										}


									}
									temp = key2;
								}
								/********************************判断列名*****************************************/
								if(flag1){
									@SuppressWarnings("unused")
									String temp1 = "";
									Set<String> setColumn = null;
									List<String> colsByOwnerTabName = null;
									Set<String> keySet4 = colsMap.keySet();
									for (String key3 : keySet4) {
										String[] split2 = key3.split("&");
										setColumn = colsMap.get(key3);
										//SENDTO
										colsByOwnerTabName = helper.getColsByOwnerTabName(sourceTargetId,split2[0].trim(),split2[1].trim(),conn);

										for(String ex : setColumn){

											if(!colsByOwnerTabName.contains(ex.trim())){
												logger.error("setColumn>>::"+setColumn);
												logger.error("key3>>::"+key3);
												logger.error(split2[0]+"."+split2[1]+"表中"+ex.trim()+"字段不存在");
												flag1 = false;
												return -7+"&"+split2[0]+"."+split2[1]+"表中"+ex.trim();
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
		if(null == file){
			return "导入文件不能为空!";
		}

		String fileName = file.getOriginalFilename();

		if(null == fileName || fileName.trim().equals("")){
			return "导入文件不能为空!";
		}

		try {
			if(fileName.endsWith(".xlsx")){//excel格式
				XSSFWorkbook xwb = new XSSFWorkbook(file.getInputStream());
				// 获取第一个sheet页
				XSSFSheet sheet = xwb.getSheetAt(0);
				// 获取最后一行行数
				int rowNum = sheet.getLastRowNum()+1;
				if(rowNum>1){
					//获取模板里面所有的敏感名称
					List<String> elementNames = elementSearchDetailsMapper.selectElementNameByTemplateId(scanTask.getTemplateId());
					List<ScanTaskTables> scanTaskTables = new ArrayList<ScanTaskTables>();
					int cellTypeSheet = 0;
					// excel表中第一列有为空的行,停止读取excel文件
					String msg = "";
					for (int i = 1; i < rowNum; i++) {
						if(sheet.getRow(i).getCell(0).getCellType()==XSSFCell.CELL_TYPE_NUMERIC){

						}else if (sheet.getRow(i).getCell(0).getStringCellValue() == null
								|| sheet.getRow(i).getCell(0).getStringCellValue().equals("")) {

							break;
						}
						ScanTaskTables scanTaskTable = new ScanTaskTables();
						scanTaskTable.setId(UUIDUtil.getUUID());
						scanTaskTable.setScanTaskId(scanTask.getScanTaskId());
						scanTaskTable.setAttribute4("xml");
						//获取XML标签名
						String s0 = null;
						cellTypeSheet = sheet.getRow(i).getCell(0).getCellType();
						if (cellTypeSheet == XSSFCell.CELL_TYPE_STRING) {
							s0 = sheet.getRow(i).getCell(0).getStringCellValue();
							scanTaskTable.setAttribute2(s0);
							scanTaskTable.setTabowner(s0);
						} else if (cellTypeSheet == XSSFCell.CELL_TYPE_BLANK) {
							msg +="第"+(i+1)+"行A列不能为空;";
						} else {
							msg +="第"+(i+1)+"行A列格式不正确;";
						}

						//获取敏感项名称
						String s1 = null;
						cellTypeSheet = sheet.getRow(i).getCell(1).getCellType();
						if (cellTypeSheet == XSSFCell.CELL_TYPE_STRING) {
							s1 = sheet.getRow(i).getCell(1).getStringCellValue();
							if(!elementNames.contains(s1.trim())){
								//模板不包含该敏感项
								msg+="第"+(i+1)+"行B列敏感项不在该模板中;";
							}else{
								//获取敏感id和算法id
								List<Map<String,String>> ids = templateRelationMapper.getSecurityIdAndEleId(scanTask.getTemplateId(),s1);
								if(ids.size()>1){
									msg+="第"+(i+1)+"行B列敏感项名称不唯一;";
								}else{
									scanTaskTable.setAttribute5(ids.get(0).get("eleId"));
									scanTaskTable.setAttribute6(ids.get(0).get("securityId"));
									scanTaskTable.setAttribute3(s1);
									scanTaskTable.setTablename(s1);
								}

							}
						} else if (cellTypeSheet == XSSFCell.CELL_TYPE_BLANK) {
							msg += "第"+(i+1)+"行B列不能为空;";
						} else {
							msg += "第"+(i+1)+"行B列格式不正确;";
						}
						scanTaskTables.add(scanTaskTable);
					}

					if("".equals(msg) || null == msg){//导入数据库
						scanTaskTablesMapper.insertExcelDatas(scanTaskTables);
						scanTask.setTabowners("");
						return null;
					}else{//前台提示错误
						return msg;
					}
				}else{
					return "文件内容为空!";
				}
			}else{//文本格式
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
						scanTaskTable.setAttribute4("txt");
						owners.add(owner);
						scanTaskTables.add(scanTaskTable);
					}
				}


				//gp 返回分区表对应的主表，
				SourceTargetDef std = sourceTargetDefMapper.selectByPrimaryKey(scanTask.getSourceTargetId());
				if("GREENPLUM".equalsIgnoreCase(std.getDataBase())){
					// GP 通过分区表得到主表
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
			}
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

		InputStream is = null;
		Reader isr = null;
		BufferedReader reader = null;
		String fileName = file.getOriginalFilename();

		if(null == fileName || fileName.trim().equals("")){
			return "导入文件不能为空!";
		}

		if("".equals(fileName.trim())){
			scanTask.setTabowners(null);
			return null;
		}
		scanTaskTablesMapper.deleteByScanTaskId(scanTask.getScanTaskId());
		try {
			if(fileName.endsWith(".xlsx")){//excel格式
				XSSFWorkbook xwb = new XSSFWorkbook(file.getInputStream());
				// 获取第一个sheet页
				XSSFSheet sheet = xwb.getSheetAt(0);
				// 获取最后一行行数
				int rowNum = sheet.getLastRowNum()+1;
				if(rowNum>1){
					//获取模板里面所有的敏感名称
					List<String> elementNames = elementSearchDetailsMapper.selectElementNameByTemplateId(scanTask.getTemplateId());
					List<ScanTaskTables> scanTaskTables = new ArrayList<ScanTaskTables>();
					int cellTypeSheet = 0;
					// excel表中第一列有为空的行,停止读取excel文件
					String msg = "";
					for (int i = 1; i < rowNum; i++) {
						if(sheet.getRow(i).getCell(0).getCellType()==XSSFCell.CELL_TYPE_NUMERIC){

						}else if (sheet.getRow(i).getCell(0).getStringCellValue() == null
								|| sheet.getRow(i).getCell(0).getStringCellValue().equals("")) {

							break;
						}
						ScanTaskTables scanTaskTable = new ScanTaskTables();
						scanTaskTable.setId(UUIDUtil.getUUID());
						scanTaskTable.setScanTaskId(scanTask.getScanTaskId());
						scanTaskTable.setAttribute4("xml");
						//获取XML标签名
						String s0 = null;
						cellTypeSheet = sheet.getRow(i).getCell(0).getCellType();
						if (cellTypeSheet == XSSFCell.CELL_TYPE_STRING) {
							s0 = sheet.getRow(i).getCell(0).getStringCellValue();
							scanTaskTable.setAttribute2(s0);
							scanTaskTable.setTabowner(s0);
						} else if (cellTypeSheet == XSSFCell.CELL_TYPE_BLANK) {
							msg +="第"+(i+1)+"行A列不能为空;";
						} else {
							msg +="第"+(i+1)+"行A列格式不正确;";
						}

						//获取敏感项名称
						String s1 = null;
						cellTypeSheet = sheet.getRow(i).getCell(1).getCellType();
						if (cellTypeSheet == XSSFCell.CELL_TYPE_STRING) {
							s1 = sheet.getRow(i).getCell(1).getStringCellValue();
							if(!elementNames.contains(s1.trim())){
								//模板不包含该敏感项
								msg+="第"+(i+1)+"行B列敏感项不在该模板中;";
							}else{
								//获取敏感id和算法id
								List<Map<String,String>> ids = templateRelationMapper.getSecurityIdAndEleId(scanTask.getTemplateId(),s1);
								if(ids.size()>1){
									msg+="第"+(i+1)+"行B列敏感项名称不唯一;";
								}else{
									scanTaskTable.setAttribute5(ids.get(0).get("eleId"));
									scanTaskTable.setAttribute6(ids.get(0).get("securityId"));
									scanTaskTable.setAttribute3(s1);
									scanTaskTable.setTablename(s1);
								}

							}
						} else if (cellTypeSheet == XSSFCell.CELL_TYPE_BLANK) {
							msg += "第"+(i+1)+"行B列不能为空;";
						} else {
							msg += "第"+(i+1)+"行B列格式不正确;";
						}
						scanTaskTables.add(scanTaskTable);
					}

					if("".equals(msg) || null == msg){//导入数据库
						scanTaskTablesMapper.insertExcelDatas(scanTaskTables);
						scanTask.setTabowners("");
						return null;
					}else{//前台提示错误
						return msg;
					}
				}else{
					return "文件内容为空!";
				}
			}else{//文本格式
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
					//GP 通过分区表得到主表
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
			}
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

	@SuppressWarnings({ "rawtypes", "unused" })
	@Override
	@Transactional
	public String scanCombin(String scanTaskId, String combinName,String userId,String templateId) {
		String[] scanids = scanTaskId.split(",");
		List<String> scanTaskIds = Arrays.asList(scanids);
		//是否重名
		List<ScanTaskBean> nameList=scanTaskMapper.getAllScanTaskName();
		boolean flag=new ComScanTask().isRepName(nameList,combinName);
		if(flag){
			return "22"+combinName;
		}
		//生成uuid
		String uuid = UUIDUtil.getUUID();
		List<ScanTaskBean>list=scanTaskMapper.scanCombin(scanTaskIds,userId);
		String check=new ComScanTask().checkBySourceTemplateScanNoSopStatusMask(list);
		//1,源必须相同
		if(check.trim().length()>0){
			return "11"+check;
		}
		ScanTask scanTask=new ComScanTask().change(list,userId);
		scanTask.setScanTaskId(uuid);
		scanTask.setScanTaskName(combinName);
		//扫描模板
		//获取合并后新的模板
		List<String> ids = templateRelationMapper.getSecurityIdAndEleIdByTempId(templateId);
		//获取原模板(合并前的多个模板)
		String idCom = scanTask.getTemplateId();
		String[] idComs = idCom.split(",",-1);
		for (String id : idComs) {
			List<String> id_temp = templateRelationMapper.getSecurityIdAndEleIdByTempId(id.split("&")[0]);
			if(!ids.containsAll(id_temp)){
				return "11"+id.split("&")[1]+"的敏感项不在新模板中";
			}
		}
		scanTask.setTemplateId(templateId);
		//扫描编号
		scanTask.setScanNo(new ConnectionBroker().getSequence("HD_SCAN_TASK", 0)+"");
		int ic=scanTaskMapper.insertSelective(scanTask);
		List<ScanResultsBean> lists=scanResultsMapper.scanCombinResult(scanTaskIds);
		//TABLE_OWNER`,`TABLE_NAME`,`COLUMN_NAME`)
		//180208 copy lists
		lists=new ComScanTask().changeScanResultIdAndScanTaskId(lists,uuid);
		//去重 优先级 列名 精确匹配率
		List<String>repeatList=new ComScanTask().checkRepeat(lists);
		if(repeatList.size()>0){
			scanResultsMapper.delScanResults((String[])repeatList.toArray(new String[repeatList.size()]));
		}
		//for (int i = 0; i < scanTaskIds.size(); i++) {
		//	int ii=scanResultsMapper.saveOldScanTaskId(scanTaskIds.get(i));
		//	if(ii<0){System.out.println("copy atrribute2 failed!");}
		//}
//		int ri=scanResultsMapper.updateByscanTaskIds(scanTaskIds,uuid);
		List<ScanResults> ScanResults=new ComScanTask().changeType(lists,userId);
		for (ScanResults scanresults : ScanResults) {

			List list1 = scanResultsMapper.getScanResultsByOwnerTableColumnName(scanresults.getScanTaskId(),scanresults.getTableOwner(),scanresults.getTableName(),scanresults.getColumnName());


			if(null == list1 || list1.size()<=0){
				try{
					int sc=scanResultsMapper.insertSelective(scanresults);
				}catch(Exception e){
					logger.error("ScanTaskId()=:"+scanresults.getScanTaskId()+"|TableOwner=:"+
							scanresults.getTableOwner()+"|TableName=:"+scanresults.getTableName()+
							"|ColumnName=:"+scanresults.getColumnName()+"|Error=:"+e.getMessage());
				}

			}

		}
		//父子表修改
		List<HdFstableInfo> fsTables = hdFstableInfoMapper.getFstableInfoByTaskIds(scanids);
		Set<HdFstableInfo> fsTableInfos = new HashSet<HdFstableInfo>(fsTables);
		for (HdFstableInfo fstableInfo : fsTableInfos) {
			fstableInfo.setId(UUIDUtil.getUUID());
			fstableInfo.setTaskid(scanTask.getScanTaskId());
		}
		if(null != fsTableInfos && fsTableInfos.size()>0){
			//插入结果
			hdFstableInfoMapper.insertHdFstables(fsTableInfos);
		}
		return "success";
	}
	@Override
	public Boolean checkCombin(String scanTaskId,String userId) {
		boolean flag=false;
		List<String>list=new ArrayList<String>();
		list.add(scanTaskId);
		List<ScanTaskBean> lists=scanTaskMapper.scanCombin(list,userId);
		for (ScanTaskBean scanTaskBean : lists) {
			if(scanTaskBean.getAttribute3()!=null&&scanTaskBean.getAttribute3().trim().equals("MERGE")){
				flag=true;
			}
		}
		return flag;
	}

	@Override
	public List<Map<String, String>> getScanTask(String[] ids,String userId) {
		return scanTaskMapper.getScanTask(ids,userId);
	}


	@Override
	@Transactional
	public String combinToSave(String scanTaskId, String[] taskIds,
							   String combinType) {
		try {
			//获取目标任务(保留的任务)
			ScanTask scanTask = scanTaskMapper.selectByPrimaryKey(scanTaskId);
			//获取舍弃的任务(合并到保留的任务中)
			List<ScanTask> tempScanTasks = scanTaskMapper.getTaskByScanIds(taskIds);
			//获取目标任务的敏感项
			List<String> ids = templateRelationMapper.getSecurityIdAndEleIdByTempId(scanTask.getTemplateId());
			//校验源必须相同,模板的敏感项必须包含
			for (ScanTask tempScanTask : tempScanTasks) {
				if(!scanTask.getSourceTargetId().equals(tempScanTask.getSourceTargetId())){
					return tempScanTask.getScanTaskName()+"与任务的源不同!";
				}

				List<String> id_temp = templateRelationMapper.getSecurityIdAndEleIdByTempId(tempScanTask.getTemplateId());
				if(!ids.containsAll(id_temp)){
					return tempScanTask.getScanTaskName()+"中模板的敏感项不在任务的模板中!";
				}
			}
			//更新扫描任务为合并
			scanTask.setAttribute3("MERGE");
			scanTaskMapper.updateByPrimaryKey(scanTask);
			//==========合并扫描结果
			if("1".equalsIgnoreCase(combinType)){//追加
				//查询原任务和子任务的结果
				String[] taskIds_new = new String[taskIds.length+1];
				System.arraycopy(taskIds, 0, taskIds_new, 0, taskIds.length);
				taskIds_new[taskIds_new.length-1] = scanTaskId;
				List<ScanResults> scanResults = scanResultsMapper.getScanResultsByScanTaskIds(taskIds_new);
				//删除原扫描结果
				scanResultsMapper.deleteByTaskId(scanTaskId);
				//将扫描结果去重复
				Set<ScanResults> results = new HashSet<ScanResults>(scanResults);
				//插入到主任务中
				for (ScanResults result : results) {
					result.setScanResultsId(UUIDUtil.getUUID());
					result.setScanTaskId(scanTaskId);
				}
				if(null != results && results.size()>0){
					scanResultsMapper.insertAllDatas(results);
				}
				//插入新的父子表关系
				List<HdFstableInfo> hdFstableInfos = hdFstableInfoMapper.getFstableInfoByTaskIds(taskIds_new);
				//删除原父子表结果
				hdFstableInfoMapper.deleteHdFstableByTaskId(scanTaskId);
				//去重父子表关系
				Set<HdFstableInfo> hdFstables = new HashSet<HdFstableInfo>(hdFstableInfos);
				for (HdFstableInfo hdFstableInfo : hdFstables) {
					hdFstableInfo.setId(UUIDUtil.getUUID());
					hdFstableInfo.setTaskid(scanTaskId);
				}
				if(null != hdFstables && hdFstables.size()>0){
					hdFstableInfoMapper.insertHdFstables(hdFstables);
				}
			}else{//覆盖
				//删除原扫描结果
				scanResultsMapper.deleteByTaskId(scanTaskId);
				//删除原父子表结果
				hdFstableInfoMapper.deleteHdFstableByTaskId(scanTaskId);
				//插入新的扫描结果
				List<ScanResults> scanResults = scanResultsMapper.getScanResultsByScanTaskIds(taskIds);
				//将扫描结果去重复
				Set<ScanResults> results = new HashSet<ScanResults>(scanResults);
				//插入到主任务中
				for (ScanResults result : results) {
					result.setScanResultsId(UUIDUtil.getUUID());
					result.setScanTaskId(scanTaskId);
				}
				if(null != results && results.size()>0){
					scanResultsMapper.insertAllDatas(results);
				}
				//插入新的父子表关系
				List<HdFstableInfo> hdFstableInfos = hdFstableInfoMapper.getFstableInfoByTaskIds(taskIds);
				Set<HdFstableInfo> hdFstables = new HashSet<HdFstableInfo>(hdFstableInfos);
				for (HdFstableInfo hdFstableInfo : hdFstables) {
					hdFstableInfo.setId(UUIDUtil.getUUID());
					hdFstableInfo.setTaskid(scanTaskId);
				}
				if(null != hdFstables && hdFstables.size()>0){
					hdFstableInfoMapper.insertHdFstables(hdFstables);
				}
			}

		} catch (Exception e) {
			e.printStackTrace();
		}
		return null;
	}

	@Override
	public JSONObject getTableContrastSample(String taskId, String tableId, String sort, String order) {
		JSONObject json = new JSONObject();
		//通过taskId 获取 scanTaskId
		Task task=taskMapper.selectByPrimaryKey(taskId);
		TableTask tableTask=tableTaskMapper.selectByPrimaryKey(tableId);
		//通过 scanTaskId,owner tableName 获取源的列名
		String columns =  getColumns(tableId);
		//通过 sourceTargetId 获取源的信息
		//根据sourceTargetId查看是文件还是数据库
		SourceTargetDef sourceTargetDef = sourceTargetDefMapper.selectByPrimaryKey(task.getSourceId());
		SourceTargetDef targetDef = sourceTargetDefMapper.selectByPrimaryKey(task.getTargetId());
		if(sourceTargetDef==null){
			//dL.setCode("01");//失败
			json.put("code",01);
			//dL.setMessage("获取表级对比样本找不到对应的源");
			json.put("message", "获取表级对比样本找不到对应的源");
			return json;
		}else if(!"DB_TO_DB".equalsIgnoreCase(task.getTaskType())||targetDef==null){
			json.put("code", "01");
			json.put("message", task.getTaskType());
			return json;
		}else{
			//数据库
			try {
				Helper helper=new Helper();
				String columnsArr []= columns.split(",");
				//判断该表是否存在主键 oracle
				//1.有主键,且主键未脱敏2.无主键,但有唯一索引,且唯一索引未脱敏
				//3.有主键,有唯一索引.优先选择主键,其次选择唯一索引4.无主键,无索引无法查看
				Boolean pkFlag=false;
				String pkey=columnsArr[1];String cols="";if(columns.contains(","))cols=columns.substring(columns.indexOf(",")+1);
				String unique_index="";
				String pkey_index="";
				String  databaseType=DBUtils.getsourceTargeDefById(task.getSourceId()).getDataBase();
				if(databaseType.equalsIgnoreCase("ORACLE")||databaseType.equalsIgnoreCase("MYSQL")||databaseType.equalsIgnoreCase("SQLSERVER")
						||databaseType.equalsIgnoreCase("INFORMIX")||databaseType.equalsIgnoreCase("SYBASE")||databaseType.equalsIgnoreCase("POSTGRESQL")){
					pkey=tablePrimaryKeyExist(task.getSourceId(), tableTask.getTableOwner(),tableTask.getTableName(),task.getScanTaskId());
					unique_index=tableUniqueIndexExist(task.getSourceId(), tableTask.getTableOwner(),tableTask.getTableName(),task.getScanTaskId());
					//pkey unique_index重排
					pkey_index=sortPkIndex(pkey,unique_index);
				}else if(databaseType.equalsIgnoreCase("DB2")){
					pkey=tablePrimaryKeyExist(task.getSourceId(), tableTask.getTableOwner(),tableTask.getTableName(),task.getScanTaskId());
					unique_index=tableUniqueIndexExist(task.getSourceId(), tableTask.getTableOwner(),tableTask.getTableName(),task.getScanTaskId());
					if(unique_index.contains(",+"))unique_index=unique_index.replace(",+", ",");
					if(unique_index.startsWith("+"))unique_index=unique_index.substring(1);
					//pkey unique_index重排
					pkey_index=sortPkIndex(pkey,unique_index);
				}else {
					json.put("code", "01");
					json.put("message", databaseType+"不支持！");
					return json;
				}
				if(sort.equals(order)&&sort.equals("pk")){
					if(pkey.trim().length()<1&&unique_index.trim().length()<1){
						json.put("code", "01");
						json.put("message", tableTask.getTableName()+"无主键无唯一索引");
						return json;
					}
					sort=pkey_index;order="asc";pkFlag=true;
				}
				//获取源的前三条语句
				List<LinkedHashMap<String,String>> sourceList = helper.getDataByOwnerTabNameColXML("source",task.getSourceId(), tableTask.getTableOwner(),tableTask.getTableName(),task.getScanTaskId(),pkey_index,sort,order,cols);
				//获取目标的前三条语句
				List<LinkedHashMap<String,String>> targetList = helper.getDataByOwnerTabNameColXML("target",task.getTargetId(), tableTask.getTargetTableOwner(),tableTask.getTargetTableName(),task.getScanTaskId(),pkey_index,sort,order,cols);

				//拼结果数据
				LinkedHashMap<String,String> emptyRowMap=new LinkedHashMap<String,String>();
				for(String column:columnsArr){
					emptyRowMap.put(column, "");
				}
				List<LinkedHashMap<String,String>> list =new ArrayList<LinkedHashMap<String,String>>();
				int tSize=targetList.size();
				for (int index = 0; index < sourceList.size(); index++) {
					list.add(sourceList.get(index));
					list.add(index<tSize?targetList.get(index):emptyRowMap);
					if(sort.endsWith(",")){sort=sort.substring(0,sort.length()-1);}
					String[] split = sort.split(",");
					for (int i = 0; i < split.length; i++) {
						String str1 = sourceList.get(index).get(split[i]);
						String str2 = targetList.get(index).get(split[i]);
						if(!str1.equals(str2)){
							//主键有没有脱敏
							if(pkFlag){
								json.put("code", "01");
								json.put("message", tableTask.getTableName()+"主键|唯一索引"+split[i]+"已脱敏");
								return json;
							}
							json.put("code", "01");
							json.put("message", split[i]+"脱敏后不排序");
							return json;
						}
					}
				}
				if(pkFlag){
					return json;
				}
				// 构建title
				List<Map<String,String>> titleList=new ArrayList<Map<String,String>>();
				for(String column:columnsArr){
					HashMap<String,String>  map=new HashMap<String,String>();

					map.put("field", column.replace("\"", ""));
					map.put("title", column.replace("\"", ""));
					//map.put("formatter", "fDisplay");
					titleList.add(map);
				}

				json.put("rows", list);
				json.put("title", titleList);
				json.put("total", list.size());
				return json;
			} catch (Exception e) {
				logger.error("获取表级对比样本错误"+e.getMessage());
				//dL.setCode("01");
				json.put("code", "01");
				//dL.setMessage("获取表级对比样本错误:"+e.getMessage());
				json.put("message", "获取表级对比样本错误");
				return json;
			}
		}
	}

	private String sortPkIndex(String pkey, String unique_index) {
		String v="";
		if(pkey.trim().length()<1||unique_index.trim().length()<1){
			return pkey+unique_index;
		}
		Set<String>set=new TreeSet<String>();
		Set<String>set2=new TreeSet<String>();
		String[] split = pkey.split(",");
		for (int i = 0; i < split.length; i++) {
			set.add(split[i].trim());
		}
		for (String value:set) {
			v+=value+",";
		}
		String[] split2 = unique_index.split(",");
		for (int i = 0; i < split2.length; i++) {
			if(!set.contains(split2[i].trim())){
				set2.add(split2[i].trim());
			}
		}
		for (String value:set2) {
			v+=value+",";
		}
		return v;
	}

	private String tablePrimaryKeyExist(String sourceId, String tableOwner, String tableName, String scanTaskId) throws Exception {
		ConnectionBroker connectionBroker = new ConnectionBroker();
		Connection con = connectionBroker.makeConnection(sourceId, null);
		SourceTargetDef sourceTargetDef  = DBUtils.getsourceTargeDefById(sourceId);
		String dataBaseType = sourceTargetDef.getDataBase();
		//基本sql
		StringBuffer sql=new StringBuffer();
		if(dataBaseType.trim().equalsIgnoreCase("ORACLE")){
			sql.append("select a.column_name,a.constraint_name from user_cons_columns a, user_constraints b ").
					append("where a.constraint_name = b.constraint_name and b.constraint_type = 'P' ").
					append("and a.table_name = '").
					append(tableName).
					append("'");
		}else if (dataBaseType.trim().equalsIgnoreCase("DB2")) {
			sql.append("select distinct  B.COLNAME ,A.TABNAME from syscat.tabconst A ,SYSCAT.KEYCOLUSE B WHERE A.CONSTNAME = B.CONSTNAME AND A.TYPE='P' ").
					append("AND  A.TABSCHEMA='").
					append(tableOwner).
					append("' AND A.TABNAME='").
					append(tableName).
					append("'");
		}else if (dataBaseType.trim().equalsIgnoreCase("MYSQL")||dataBaseType.trim().equalsIgnoreCase("SQLSERVER")) {
			sql.append("SELECT DISTINCT c.COLUMN_NAME FROM INFORMATION_SCHEMA.TABLE_CONSTRAINTS AS t,INFORMATION_SCHEMA.KEY_COLUMN_USAGE AS c ").
					append("WHERE t.TABLE_NAME = c.TABLE_NAME AND t.CONSTRAINT_TYPE ='PRIMARY KEY'  AND t.TABLE_SCHEMA = c.TABLE_SCHEMA AND t.CONSTRAINT_SCHEMA =c.CONSTRAINT_SCHEMA AND t.TABLE_SCHEMA = '").
					append(tableOwner)
					.append("' AND t.TABLE_NAME = '").
					append(tableName)
					.append("'");
		}else if (dataBaseType.trim().equalsIgnoreCase("INFORMIX")) {
			sql.append("select constrname from sysconstraints where constrtype='P' and ").
					append("tabid= ( select tabid from systables where tabname = '").append(tableName).append("'");
		}else if (dataBaseType.trim().equalsIgnoreCase("SYBASE")) {
			sql.append("select i.column_name from sysindexes i,sysobjects o,sysusers u  where o.id=i.id and o.uid=u.uid and o.type='P' and u.name='").
					append(tableOwner).append("' and o.name='").append(tableName).append("'");
		}else if (dataBaseType.trim().equalsIgnoreCase("POSTGRESQL")) {
			sql.append("SELECT e.attname AS colname FROM   pg_constraint t,pg_class s,pg_attribute e,pg_type p ,information_schema.tables tt ").
					append(" WHERE  t.conrelid = s.oid AND e.attrelid = s.oid AND e.attnum = t.conkey [ 1 ] AND  p.oid = e.atttypid AND t.contype = 'p'").
					append(" and s.relname =tt.table_name and  tt.table_schema='").append(tableOwner).append("'  and tt.table_name='").append(tableName).append("'");
		}
		//连接数据库
		logger.info("查询主键>>>>"+sql);
//		PreparedStatement pst = null;
		Statement pst = null;
		ResultSet rs = null;
		String value ="";
		try{
			pst= con.createStatement();
			rs = pst.executeQuery(sql.toString());
			while (rs!= null && rs.next()) {
				value += rs.getString(1)+",";
			}
		} catch (Exception e) {
			e.printStackTrace();
		}finally{
			if(rs!=null)rs.close();
			if(pst!=null)pst.close();
			if(con!=null)con.close();
		}
		return value;
	}
	private String tableUniqueIndexExist(String sourceId, String tableOwner, String tableName, String scanTaskId) throws Exception {
		ConnectionBroker connectionBroker = new ConnectionBroker();
		Connection con = connectionBroker.makeConnection(sourceId, null);
		SourceTargetDef sourceTargetDef  = DBUtils.getsourceTargeDefById(sourceId);
		String dataBaseType = sourceTargetDef.getDataBase();
		//基本sql
		StringBuffer sql=new StringBuffer();
		if(dataBaseType.trim().equalsIgnoreCase("ORACLE")){
			sql.append("select t.column_name,i.index_type from user_ind_columns t,user_indexes i ").
					append("where t.index_name = i.index_name and i.uniqueness='UNIQUE' and t.table_name='").append(tableName+"'");
		}else if (dataBaseType.trim().equalsIgnoreCase("DB2")) {
			sql.append("select distinct colnames, uniquerule from syscat.indexes where tabschema='").
					append(tableOwner).append("' and tabname='").append(tableName).append("' and uniquerule in ('U', 'P')");
		}else if (dataBaseType.trim().equalsIgnoreCase("MYSQL")||dataBaseType.trim().equalsIgnoreCase("SQLSERVER")) {
			sql.append("SELECT  distinct c.COLUMN_NAME  ").
					append("FROM INFORMATION_SCHEMA.TABLE_CONSTRAINTS AS t,INFORMATION_SCHEMA.KEY_COLUMN_USAGE AS c ").
					append("WHERE t.TABLE_NAME = c.TABLE_NAME AND t.CONSTRAINT_TYPE ='UNIQUE'  AND t.TABLE_SCHEMA = c.TABLE_SCHEMA AND t.CONSTRAINT_SCHEMA =c.CONSTRAINT_SCHEMA").
					append("  AND t.CONSTRAINT_SCHEMA = '").
					append(tableOwner).
					append("' AND t.TABLE_NAME = '").
					append(tableName).
					append("'");
		}else if (dataBaseType.equalsIgnoreCase("INFORMIX")) {
			sql.append("select constrname from sysconstraints where constrtype='U' and ").
					append("tabid= ( select tabid from systables where tabname = '").append(tableName).append("'");
		}else if (dataBaseType.equalsIgnoreCase("SYBASE")) {
			sql.append("select i.column_name from sysindexes i,sysobjects o,sysusers u  where o.id=i.id and o.uid=u.uid and o.type='U' and u.name='").
					append(tableOwner).append("' and o.name='").append(tableName).append("'");
		}else if (dataBaseType.trim().equalsIgnoreCase("POSTGRESQL")) {
			sql.append("SELECT e.attname AS colname FROM   pg_constraint t,pg_class s,pg_attribute e,pg_type p ,information_schema.tables tt ").
					append(" WHERE  t.conrelid = s.oid AND e.attrelid = s.oid AND e.attnum = t.conkey [ 1 ] AND  p.oid = e.atttypid AND t.contype = 'u'").
					append(" and s.relname =tt.table_name and  tt.table_schema='").append(tableOwner).append("'  and tt.table_name='").append(tableName).append("'");
		}
		//连接数据库
		logger.info("查询unique_index>>>>"+sql);
//		PreparedStatement pst = null;
		Statement pst = null;
		ResultSet rs = null;
		String value ="";
		try{
			pst= con.createStatement();
			rs = pst.executeQuery(sql.toString());
			while (rs!= null && rs.next()) {
				value += rs.getString(1)+",";
			}
		} catch (Exception e) {
			e.printStackTrace();
		}finally{
			if(rs!=null)rs.close();
			if(pst!=null)pst.close();
			if(con!=null)con.close();
		}
		return value;
	}


	//扫描结果回显
	@Override
	public List<ScanTaskTables> getScanImpTabs(String scanTaskId, ScanResultsBean scanResultsBean,String onSortColumn,String onOrderColumn) {

		return scanTaskTablesMapper.queryScanTables(scanTaskId);

	}

	//加载表单数据
	@Override
	public List<ScanTaskBean> getScanTaskList(String userId,ScanTaskBean scanTaskBean,String onSortColumn,String onOrderColumn) {
		Date end=scanTaskBean.getEndDate();
		if(end!=null){
			SimpleDateFormat formatter = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
			String endDate = formatter.format(end);
			String[] split = endDate.split(" ");
			ParsePosition pos = new ParsePosition(0);
			Date date = formatter.parse(split[0]+" 23:59:59", pos);
			scanTaskBean.setEndDate(date);
		}
		List<ScanTaskBean> list=scanTaskMapper.getScanTaskListSort(userId,scanTaskBean,onSortColumn,onOrderColumn);
		return list;
	}


	/*
	 * yw
	 * 导入导数单
	 */
	@SuppressWarnings("rawtypes")
	@Override
	public String importExceldsd(Users user, MultipartFile uploadfile) {
		//北京银行导数单模板名称
		String DSDTEMPLATENAME = ParamUtil.getParamValue("DSDTEMPLATENAME");
		boolean fileTag = false;//文件标识
		//北京银行导数单模板ID
		String DSDTEMPLATEID = ParamUtil.getParamValue("DSDTEMPLATEID"),template_name =DSDTEMPLATENAME,template_id=DSDTEMPLATEID,name = uploadfile.getOriginalFilename();
		if(!name.endsWith(".xls") && !name.endsWith(".xlsx")){ return -13+"&"; }
		Map<String, List<Map>> sheetMap = ExcelUtil.readExceldsd(uploadfile);
		Set<String> keySet = sheetMap.keySet();
		String errorElementName = checkDsdSecurityRuleIdByElementIdAndTemplateId(user,uploadfile,false);
		if(null==errorElementName||!"".equals(errorElementName)){
			logger.info("errorElementName=:"+errorElementName);
			return errorElementName;
		}else{ logger.info("敏感信息校验通过！"); }
		ScanTask scanTask = new ScanTask();
		List<ScanTaskTables> scanTaskTables = new ArrayList<ScanTaskTables>();//装入要扫描的表信息
		String key1="";
		String scanTaskId = UUIDUtil.getUUID();
		List<ScanResults> listResults = new ArrayList<ScanResults>();
		try {
			Map<String,String> mapSheet = new HashMap<String,String>();//保存成功导入的sheet页
			//Map<String, List<Map>> sheetMap = ExcelUtil.readExcel(uploadfile);
			int error = 0;
			List<ScanElementVo> elementList= elementSearchDetailsMapper.getScanElementVoList(template_name);
			Map<String,String> elementMap = new HashMap<String,String>();
			Map<String,String> ruleMap = new HashMap<String,String>();
			if(null!=elementList && elementList.size()>=1){
				for(ScanElementVo vo:elementList){
					elementMap.put(vo.getEleName(),vo.getElementId());
					ruleMap.put(vo.getEleName(),vo.getRuleId());
				}
			}
			logger.info("elementMap=:"+elementMap.toString());
			logger.info("ruleMap=:"+ruleMap.toString());
			StringBuffer retMessage = new StringBuffer("");
			Map<String,String> schemaAllMap = new HashMap<String,String>();//ACC^TUOMIN   系统三位简称^库名
			Map<String,String> tableAllMap = new HashMap<String,String>();//HSP^DDPTEST.HR_IP_ID_REA_REB   系统三位简称^库名.表名
			Map<String,String> colAllMap = new HashMap<String,String>();//HSP^DDPTEST.HR_IP_ID_REA_REB.IP1^IP规则B  系统三位简称^库名.表名.字段名^涉敏类型
			Map<String,List<String>> schemaTableMap = new HashMap<String,List<String>>();
			Map<String,List<String>> tableColMap = new HashMap<String,List<String>>();
			int index = 0, num = 0;

			for (String key : keySet) {
				key1 = key;
				logger.info("校验["+key+"]开始！");
				Set<String> noExitOwner = new HashSet<String>();//不存在的库名
				Set<String> noExitTable = new HashSet<String>();//不存在的表名
				Map<String,Set<String>> tabsMap = new HashMap<String,Set<String>>(); //保存用户和表
				Set<String> tabsSet = null;
				Map<String,Set<String>> colsMap = new HashMap<String,Set<String>>(); //保存列
				Set<String> colsSet = null;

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
				String sourceName = "",templateId = "",templateName = "",tabowner = "",owner = "",colName = "",dateName = "",tableName = "",elementName ="", systemName = "";//系统英文名"
				String userId = user.getUserId();
				Date date = new Date();
				//表信息+条件
				Map<String,String> tableMap = new LinkedHashMap<String,String>();
				//校验重复Set
				Set<String> ownerTableColSet = new HashSet<String>();
				int set_old_Size = 0;//old的set个数
				int set_new_Size = 0;//new的set个数
				int colLength = 1;
				for (Map map : list) {
					//系统英文名  	库名   	表名  	字段名	 涉敏类型   	数据日期
					systemName = (String) map.get("系统英文名");owner = (String) map.get("库名");
					owner = owner.trim();
					fileTag = owner.indexOf("/")>=0?true:false;//文件标识，库名包含/就是文件。
					tableName = (String) map.get("表名"); colName = (String) map.get("字段名");
					elementName = (String) map.get("涉敏类型");  dateName = (String) map.get("数据日期");
					logger.info("{"+key+"}系统英文名=:"+systemName+"|库名=:"+owner+"|表名=:"+tableName+"|字段名=:"+colName+"|涉敏类型=:"+elementName+"|数据日期=:"+dateName);
					if(fileTag){
						tableMap.put(owner+"^"+tableName, dateName);
						String fileOwner = FileUtils.getEndDir(owner);
						String fileTable = tableName.split("\\.")[0];
						schemaAllMap.put(key+"^"+fileOwner,key+"^"+fileOwner);
						tableAllMap.put(key+"^"+fileOwner+"^"+fileTable,key+"^"+fileOwner+"^"+fileTable);
						colAllMap.put(key+"^"+fileOwner+"^"+fileTable+"^"+colName,key+"^"+fileOwner+"^"+fileTable+"^"+colName+"^"+elementName);

					}else{
						tableMap.put(owner+"."+tableName, dateName);
						schemaAllMap.put(key+"^"+owner,key+"^"+owner);
						tableAllMap.put(key+"^"+owner+"^"+tableName,key+"^"+owner+"^"+tableName);
						colAllMap.put(key+"^"+owner+"^"+tableName+"^"+colName,key+"^"+owner+"^"+tableName+"^"+colName+"^"+elementName);
					}



					if(systemName != null && !"".equals(systemName) && owner != null && !"".equals(owner) &&
							colName != null && !"".equals(colName) && tableName != null && !"".equals(tableName) &&
							elementName != null && !"".equals(elementName)){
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
							//if(!colsSet.contains(colName)){
								colsSet = colsMap.get(ownertable);
								colsSet.add(colName);
								colsMap.put(ownertable, colsSet);
							//}
						}else{
							colsSet = new HashSet<String>();
							colsSet.add(colName);
							colsMap.put(ownertable, colsSet);
						}
						//	String elementId = elementSearchDetailsMapper.getElementIdByName(elementName.trim());
						String elementId = elementMap.get(elementName.trim());
						//---------------扫描结果-----start-----------------------------------------------------
						ScanResults scanResults = new ScanResults();
						//String securityRuleId = map2.get("securityRuleId");
						String securityRuleId = ruleMap.get(elementName.trim());
						colLength++;
						String id = UUIDUtil.getUUID();
						scanResults.setScanResultsId(id); //扫描结果ID
						scanResults.setSearchedCriteria(colLength);//列序号
						scanResults.setScanTaskId(scanTaskId); //扫描任务ID
						scanResults.setTableOwner(owner.trim()); //用户
						if(fileTag){
							if(owner.trim().endsWith("/")){
								scanResults.setTableName(owner.trim()+tableName); //表名
							}else{
								scanResults.setTableName(owner.trim()+"/"+tableName); //表名
							}

						}else{
							scanResults.setTableName(tableName); //表名
						}
						scanResults.setColumnName(colName.trim()); //列名
						scanResults.setElementName(elementName.trim()); //敏感信息
						scanResults.setSelectedAlgorithm(securityRuleId); //脱敏算法ID
						scanResults.setScanDate(date); //扫描日期
						set_old_Size = ownerTableColSet.size();
						ownerTableColSet.add(owner.trim()+"|"+tableName+"|"+colName.trim());
						set_new_Size = ownerTableColSet.size();
						logger.error("set_old_Size=:"+set_old_Size+"|set_new_Size=:"+set_new_Size);
						if(set_old_Size == set_new_Size){
							logger.error(owner.trim()+"|"+tableName+"|"+colName.trim()+"字段重复！");
							String errorMessage = "库名"+owner.trim()+"|表名"+tableName+"|字段名"+colName.trim()+"重复";
							retMessage.append(errorMessage+"!</br>");
							return -15+"&"+errorMessage;
						}
						if(null == elementId){
							scanResults.setStatus(5); // 状态    5非敏感
							scanResults.setElementId("-1"); //敏感信息ID
						}else{
							scanResults.setStatus(3); // 状态     3敏感
							scanResults.setElementId(elementId); //敏感信息ID
						}
						scanResults.setScanWay(1+""); //扫描方式
						scanResults.setCreatedBy(userId); //创建的用户
						scanResults.setCreationDate(date); //创建时间
						scanResults.setMatchingType(1);
						if(!"null".equals(colName.trim())){
							listResults.add(scanResults);
						}
						//--------------扫描结果-----end-----------------------------------------------------------
					}else{
						logger.error("Excel数据为空！");
						clearData(mapSheet);
						return -11+"&"+key;
					}
					index++;
				}
				if(null != retMessage && retMessage.length()>=1){
					return -15+"&"+retMessage;
				}
				//--------------------扫描任务添加----start------------------------------------
				//根据源名称查询
				//SourceTargetDef sourceTargetDef = sourceTargetDefMapper.selectByPrimaryKey(systemName);
				//SourceTargetDef sourceTargetDef = sourceTargetDefMapper.selectBySystemIdAttribute2(systemName);
				SourceTargetDef sourceTargetDef = sourceTargetDefMapper.selectBySystemIdName(systemName);
				Connection conn = null;
				if(sourceTargetDef != null){
					ConnectionBroker connectionBroker =new ConnectionBroker();
					String sourceTargetId = sourceTargetDef.getSourceTargetId();
					sourceName = sourceTargetDef.getName();
					if(fileTag){ //是文件
						String mediaType = sourceTargetDef.getMediaType();//FILE  DB
						/**
						 *FILE_HEADER 文件方式：  Y:有头文件，N无头文件有列名，T无头文件无列名 Y生成header文件存放列autoImportExceldsd名
						 *BUSINESS_TYPE 业务类型：源库：SOURCE；目标库：TARGET；其他OTHER',
						 */
						String FILE_HEADER = sourceTargetDef.getFileHeader();
						String BUSINESS_TYPE = sourceTargetDef.getBusinessType();
						if(!"SOURCE".equals(BUSINESS_TYPE)){
							logger.error("系统{"+key+"}数据源名称【"+systemName+"】不是文件源</br>");
							retMessage.append("系统{"+key+"}数据源名称【"+systemName+"】不是文件源</br>");
							return "系统{"+key+"}数据源名称【"+systemName+"】不是文件源</br>";
						}
						if(!"FILE".equals(mediaType)){
							logger.error("系统{"+key+"}数据源名称【"+systemName+"】不是文件源</br>");
							retMessage.append("系统{"+key+"}数据源名称【"+systemName+"】不是文件源</br>");
							return "系统{"+key+"}数据源名称【"+systemName+"】不是文件源</br>";
						}
						if(!"Y".equals(FILE_HEADER)){
							logger.error("系统{"+key+"}数据源名称【"+systemName+"】文件方式不是有头文件</br>");
							retMessage.append("系统{"+key+"}数据源名称【"+systemName+"】文件方式不是有头文件</br>");
							return "系统{"+key+"}数据源名称【"+systemName+"】文件方式不是有头文件</br>";
						}
						if(!owner.equals(sourceTargetDef.getFilePath())){
							logger.error("系统{"+key+"}数据源名称【"+systemName+"】文件路径"+sourceTargetDef.getFilePath()+"与导数单路径"+owner+"不一致！</br>");
							retMessage.append("系统{"+key+"}数据源名称【"+systemName+"】文件路径"+sourceTargetDef.getFilePath()+"与导数单路径"+owner+"不一致！</br>");
							return "系统{"+key+"}数据源名称【"+systemName+"】文件路径文件路径"+sourceTargetDef.getFilePath()+"与导数单路径"+owner+"不一致！</br>";
						}
						boolean isDir = FileUtils.isDirectory(owner);
						if(!isDir){
							logger.error("系统{"+key+"}数据源名称【"+systemName+"】"+owner+"目录不存在！</br>");
							retMessage.append("系统{"+key+"}数据源名称【"+systemName+"】"+owner+"目录不存在！</br>");
							return "系统{"+key+"}数据源名称【"+systemName+"】"+owner+"目录不存在！</br>";
						}
					}else{
						try {
							conn = connectionBroker.makeConnection(sourceTargetDef, "");
						} catch (Exception e) {
							logger.error(" 数据库连接异常!"+e.getMessage());
							retMessage.append(" 数据库连接异常!"+e.getMessage()+"</br>");
							clearData(mapSheet);
							return -2+"&"+e.getMessage();
						}
					}
					//Connection con = connectionBroker.makeConnection(sourceTargetId, null);
					scanTask.setScanTaskId(scanTaskId);
					SimpleDateFormat sdf = new SimpleDateFormat("yyyyMMddHHmm");
					String ly_time = sdf.format(new java.util.Date());
					scanTask.setScanTaskName(systemName+"_"+ly_time);
					scanTask.setSourceTargetId(sourceTargetId);
					scanTask.setTemplateId(template_id);
					scanTask.setConfigWay(2);
					scanTask.setScanWay(1);
					scanTask.setCreationDate(new Date());
					scanTask.setCreatedBy(user.getUserId());
					scanTask.setStatus(0);
					scanTask.setScanNo(connectionBroker.getSequence("HD_SCAN_TASK", 0)+"");
					scanTask.setTabowners(tabowner.substring(0, tabowner.lastIndexOf(",")));
					try {
						//校验表用户
						String[] tabowners = tabowner.split(",");
						Helper helper=new Helper();
						logger.info("{"+key+"]开始校验库名");
						if(fileTag){logger.info("{"+key+"]开始校验文件的库名");
						}else{
							List<String> owner_list = helper.getOwners(sourceTargetId,conn);//所有表用户
							for(int i=0;i<tabowners.length;i++){
								String owner1 = tabowners[i];
								String realOwner = checkOwner(sourceTargetDef.getDataBase(), owner1, owner_list);
								if(null == realOwner){
									logger.error("生产库{"+key+"}"+"库名["+owner1+"]不存在！");
									noExitOwner.add(owner1);
									retMessage.append("生产库{"+key+"}"+"库名["+owner1+"]不存在！</br>");
								}else{
									owner1 = realOwner;
								}
							}}
						logger.info("{"+key+"]开始校验表名");
						//校验表名
						//-----表用户，表名，列名校验-----start-----
						List<String> colsByOwnerAndTable = null;
						Map<String,String> headerMap = null;
						if(fileTag){  logger.info("表用户，表名，列名校验");
							for(Map.Entry<String,String > tables:tableMap.entrySet()) {
								logger.info("导入的表：" + tables.getKey());
								String tableOwner = tables.getKey().split("\\^")[0];
								String tableName1 = tables.getKey().split("\\^")[1];
								boolean isFile = FileUtils.isFile(tableOwner+tableName1);
								Map fileMap = new HashMap();
								String splitTag = FileUtils.getFileSeparator(sourceTargetDef.getFileSeparator());
								if(!isFile){
									retMessage.append("生产库{"+key+"}"+"表名["+tableOwner+tableName1+"]不存在！</br>");
								}else{
									fileMap = FileUtils.getFristMapByFile(tableOwner+tableName1,sourceTargetDef.getFileCharset(),splitTag);
								}
								boolean isHeaderFile = FileUtils.isFile(tableOwner+tableName1+".header");
								if(!isHeaderFile){
									retMessage.append("生产库{"+key+"}"+"表名["+tableOwner+tableName1+".header]头文件不存在！</br>");
								}else{
									headerMap = FileUtils.getFristMapByFile(tableOwner+tableName1+".header",sourceTargetDef.getFileCharset(),splitTag);
								}
								if(fileMap.size()<=0){
									retMessage.append("生产库{"+key+"}"+"表名["+tableOwner+tableName1+"]文件内容为空！</br>");
								}
								if(headerMap.size()<=0){
									retMessage.append("生产库{"+key+"}"+"表名["+tableOwner+tableName1+"头文件内容为空！</br>");
								}
								logger.info("headerMap.size()=:"+headerMap.size()+"|headerMap.size()=："+headerMap.size());
								if(headerMap.size()>=1 && fileMap.size()>=1 && (headerMap.size()!=fileMap.size())){
									retMessage.append("生产库{"+key+"}"+"表名["+tableOwner+tableName1+"文件列数不一致！文件列数："+fileMap.size()+"|头文件列数："+headerMap.size()+"</br>");
								}


								//校验列名
								String ownertable = tableOwner.trim()+"&"+tableName1;
								if(noExitTable.contains(tableOwner.trim()+"."+tableName1)){
									logger.info("{"+key+"}"+"表名["+tableOwner.trim()+"."+tableName1+"]都不存在！列名校验直接跳过！");
									continue;
								}
								colsSet = colsMap.get(ownertable);
								logger.info("{"+key+"]文件到文件开始校验列名");
								logger.info("colsMap=:"+colsMap+"|headerMap=:"+headerMap+"|colsSet=:"+colsSet);
								logger.info("ownertable=:"+ownertable);
								for(String col:colsSet){//导数单
									String realCol = fileCheckOwner(sourceTargetDef.getDataBase(), col, headerMap);//头文件
									//if(!colsByOwnerAndTable.contains(col)&& 	!"null".equals(col.trim())){
									if(null == realCol && 	!"null".equals(col.trim())){
										logger.error("生产库{"+key+"}"+"表名["+tables.getKey()+"]的列名"+col+"不存在！");
										retMessage.append("生产库{"+key+"}"+"表名["+tables.getKey()+"]的列名"+col+"不存在！</br>");
										// return -7+"&["+tables.getKey()+"]表的"+col;
									}
								}

								ScanTaskTables scanTaskTable = new ScanTaskTables();
								scanTaskTable.setId(UUIDUtil.getUUID());
								scanTaskTable.setScanTaskId(scanTaskId);
								scanTaskTable.setTabowner(tableOwner);
								scanTaskTable.setTablename(tableOwner+tableName1);
								scanTaskTable.setDescription(tables.getValue());
								scanTaskTables.add(scanTaskTable);
							}



						}else{
							for(Map.Entry<String,String > tables:tableMap.entrySet()){
								logger.info("导入的表："+tables.getKey());
								String tableOwner = tables.getKey().split("\\.")[0];
								String tableName1 = tables.getKey().split("\\.")[1];
								String dateName1 = tables.getValue();
								if(noExitOwner.contains(tableOwner)){
									logger.info("生产库{"+key+"}"+"库名["+tableOwner+"]都不存在！表名["+tableName1+"]直接跳过！");
									continue;
								}
								//不区分大小写
								colsByOwnerAndTable = helper.getColsByOwnerTabName(sourceTargetId,conn, tableOwner, tableName1);
								if(null == colsByOwnerAndTable || colsByOwnerAndTable.size()<=0){
									logger.error("生产库{"+key+"}"+"表名["+tables.getKey()+"]不存在！");
									noExitTable.add(tables.getKey());
									retMessage.append("生产库{"+key+"}"+"表名["+tables.getKey()+"]不存在！</br>");
									//return -10+"&["+tables.getKey()+"]";
								}else{
									//校验子集条件
									RetMessage retMessage1 = helper.checkdateName(sourceTargetId,conn, tableOwner, tableName1,dateName1);

									if(null != retMessage1 && "9999".equals(retMessage1.getRetCode())){
										retMessage.append("{"+key+"}"+"表名["+tables.getKey()+"]请核对“数据日期”列sql:"+dateName1+"，错误信息如下："+retMessage1.getRetMessage()+"</br>");
									}
								}
								//校验列名
								String ownertable = tableOwner.trim()+"&"+tableName1;
								if(noExitTable.contains(tableOwner.trim()+"."+tableName1)){
									logger.info("{"+key+"}"+"表名["+tableOwner.trim()+"."+tableName1+"]都不存在！列名校验直接跳过！");
									continue;
								}
								colsSet = colsMap.get(ownertable);
								logger.info("{"+key+"]开始校验列名");

								for(String col:colsSet){
									String realCol = checkOwner(sourceTargetDef.getDataBase(), col, colsByOwnerAndTable);
									if(null == realCol && 	!"null".equals(col.trim())){
										//if(!colsByOwnerAndTable.contains(col)&& 	!"null".equals(col.trim())){
										logger.error("生产库{"+key+"}"+"表名["+tables.getKey()+"]的列名"+col+"不存在！");
										retMessage.append("生产库{"+key+"}"+"表名["+tables.getKey()+"]的列名"+col+"不存在！</br>");
										// return -7+"&["+tables.getKey()+"]表的"+col;
									}else{
									}
								}

								ScanTaskTables scanTaskTable = new ScanTaskTables();
								scanTaskTable.setId(UUIDUtil.getUUID());
								scanTaskTable.setScanTaskId(scanTaskId);
								scanTaskTable.setTabowner(tableOwner);
								scanTaskTable.setTablename(tableName1);
								scanTaskTable.setDescription(tables.getValue());
								scanTaskTables.add(scanTaskTable);
							}}


						 /*if(null != retMessage && retMessage.length()>=1){
								return -15+"&"+retMessage;
							}    下面还有元数据校验*/
						//------表用户，表名，列名校验----end-----
					}catch(Exception e){
						e.printStackTrace();
						logger.error("{"+key+"}"+e.getMessage());
						retMessage.append("{"+key+"}异常"+e.getMessage()+"</br>");
					}finally{
						try {
							if(conn != null)
								conn.close();
						} catch (Exception e2) {
							e2.printStackTrace();
						}
					}
				}else{
					logger.error("{"+key+"}数据源为空！");
					retMessage.append("{"+key+"}数据源为空！</br>");
				}
				//---------------扫描任务添加----end-----------------------------------------
				logger.info("校验["+key+"]结束！");
				break;
			}

			String metaCheckTag = ParamUtil.getParamValue("IMPMETACHECKTAG");
			if(null!=metaCheckTag && metaCheckTag.equals("OPEN")){
				logger.info("元数据验证开始！");
				//元数据验证：
				try{
					if(null!=schemaAllMap){
						for(Map.Entry<String,String> entry1:schemaAllMap.entrySet()){
							String sysCodeSchema = entry1.getKey();
							List tabelList = new ArrayList();
							if(null!=tableAllMap){
								for(Map.Entry<String,String> entry2:tableAllMap.entrySet()){
									List tabeCollList = new ArrayList();
									String sysCodeSchemaTable = entry2.getValue();
									String sysCodeSchema2 =sysCodeSchemaTable.split("\\^",-1)[0]+"^"+sysCodeSchemaTable.split("\\^",-1)[1];
									if(sysCodeSchema2.equals(sysCodeSchema)){
										tabelList.add(sysCodeSchemaTable);
										schemaTableMap.put(sysCodeSchema,tabelList);
										if(null!=colAllMap){
											for(Map.Entry<String,String> entry3:colAllMap.entrySet()){
												String sysCodeSchemaTableCol = entry3.getValue();
												String sysCodeSchemaTable2 =sysCodeSchemaTableCol.split("\\^",-1)[0]+"^"+sysCodeSchemaTableCol.split("\\^",-1)[1]+"^"+sysCodeSchemaTableCol.split("\\^",-1)[2];
												if(sysCodeSchemaTable2.equals(sysCodeSchemaTable)){
													tabeCollList.add(sysCodeSchemaTableCol);
													tableColMap.put(sysCodeSchemaTable,tabeCollList);
												}
											}
										}
									}
								}
							}
						}
					}
					String checkMetaMinganInfo = "";
					if(fileTag) { //是文件
						logger.info("文件到文件元数据验证 ");
						checkMetaMinganInfo = fileCheckMetaMinganInfo(schemaAllMap,tableAllMap,colAllMap,schemaTableMap,tableColMap);
					}else {
						checkMetaMinganInfo = checkMetaMinganInfo(schemaAllMap, tableAllMap, colAllMap, schemaTableMap, tableColMap,"Y");
					}
					if(null != checkMetaMinganInfo && checkMetaMinganInfo.length()>=1){
						retMessage.append(checkMetaMinganInfo);
					}
				}catch(Exception e){
					retMessage.append("元数据校验异常"+e.toString());
					e.printStackTrace();
				}
			}else{
				logger.info("不校验元数据！");
			}


			if(null != retMessage && retMessage.length()>=1){
				return -15+"&"+retMessage;
			}
			//--------------------------------------入库--------------------start---
			try{
				scanTaskMapper.insertSelective(scanTask);
			}catch(Exception e){
				return "该任务["+scanTask.getScanTaskName()+"]已存在如需添加，请先删除！";
			}
			//-----导入的表-----start-----
			scanTaskTablesMapper.insertTableOwnersdsd(scanTaskTables);
			//------导入的表----end-----
			if(null != listResults && listResults.size()>=1){
				//说明有敏感字段。
				try{
					//	for(ScanResults ScanResults:listResults){
					//		logger.info(ScanResults.getColumnName()+"--"+ScanResults.getSearchedCriteria());
					//	}
					num =scanResultsMapper.batchAddScanResults(listResults);
				}catch(Exception e){
					return -15+"&"+e.getMessage();
				}
				if(num>0){
					mapSheet.put(key1, scanTaskId);
					ScanTask updateScanTask = new ScanTask();
					updateScanTask.setScanTaskId(scanTaskId);
					updateScanTask.setStatus(3);
					updateScanTask.setAttribute1("3");//1按用户；2按表；3按导入
					updateScanTask.setStartDate(new Date());
					updateScanTask.setEndDate(new Date());
					updateScanTask.setLastUpdateDate(new Date());
					scanTaskMapper.updateByPrimaryKeySelective(updateScanTask);
				}
			}else{
				//说明无敏感字段。
				mapSheet.put(key1, scanTaskId);
				ScanTask updateScanTask = new ScanTask();
				updateScanTask.setScanTaskId(scanTaskId);
				updateScanTask.setStatus(3);
				updateScanTask.setAttribute1("3");//1按用户；2按表；3按导入
				updateScanTask.setStartDate(new Date());
				updateScanTask.setEndDate(new Date());
				updateScanTask.setLastUpdateDate(new Date());
				scanTaskMapper.updateByPrimaryKeySelective(updateScanTask);
			}

			//--------------------------------------入库------------------------end--------

			return 1+"&";
		} catch (Exception e) {
			e.printStackTrace();
			return 0+"&";
		}finally{
			/*try {
				if(conn != null)
				   conn.close();
			} catch (Exception e2) {
				e2.printStackTrace();
			}*/
		}

	}


	/**导数单
	 * 读取MultipartFile内容
	 * 获取模板名称，敏感信息
	 * 校验二者二元库中是否存在
	 * @param uploadfile
	 * @return
	 */
	@SuppressWarnings("rawtypes")
	private String checkDsdSecurityRuleIdByElementIdAndTemplateId(Users user,MultipartFile uploadfile,boolean checkTag){
		StringBuilder errorElementName = new StringBuilder();
		String systemName = "";
		String owner = "";
		String tableName ="";
		String colName = "";
		String  elementName = "";
		String dateName = "";
		List<ScanElementVo> elementList= elementSearchDetailsMapper.getScanElementVoList("北京银行模板");
		Map<String,String> elementMap = new HashMap<String,String>();
		Map<String,String> ruleMap = new HashMap<String,String>();
		if(null!=elementList && elementList.size()>=1){
			for(ScanElementVo vo:elementList){
				elementMap.put(vo.getEleName(),vo.getElementId());
				ruleMap.put(vo.getEleName(),vo.getRuleId());
			}
		}
		logger.info("elementMap=:"+elementMap.toString());
		logger.info("ruleMap=:"+ruleMap.toString());
		StringBuffer ruleError = new StringBuffer();
		try {
			Map<String, List<Map>> sheetMap = ExcelUtil.readExceldsd(uploadfile);
			//获取sheet页 (一个sheet页对应一个同一个源的数据)
			Set<String> keySet = sheetMap.keySet();
			//系统英文名	  库名	表名  	字段名	涉敏类型	  数据日期
			int i=0;

			for (String key : keySet) {
				errorElementName= new StringBuilder("");
				i++;
				String sourceId="";
				if(null!=sheetMap.get(key) && sheetMap.get(key).size()>=1){
					try{
						sourceId = (String) sheetMap.get(key).get(0).get("系统英文名");
					}catch(Exception e){
						return "{"+key+"}导入失败！系统英文名不存在 ，请联系脱敏平台管理员授权！";
					}

				}else{
					return "{"+key+"}导入失败！["+key+"]不存在 ，请联系脱敏平台管理员授权！";
				}

				logger.info("校验标识==："+checkTag);
				//获取sheet页数据
				if(!checkTag){//非校验时，真实导入时才校验源的使用权限  .导入时
					SourceTargetDef sourceTargetDef = sourceTargetDefMapper.selectBySystemIdName(sourceId);
					if(null==sourceTargetDef){
						return "{"+key+"}导入失败！数据源["+sourceId+"]不存在 ，请联系脱敏平台管理员授权！";
					}

					List<SourceUser>  lists = sourceUserMapper.querySourceUserBySourceTargetIdAndUserId(sourceTargetDef.getSourceTargetId(), user.getUserId());
					if(null== lists || lists.size()<=0){
						return "{"+key+"}导入失败！您无源["+key+"]访问权限 ，请联系脱敏平台管理员授权！";
						//	break;
					}

					/*String roleMessage = checkRole(key);
					if(null!=roleMessage && !"0000".equals(roleMessage)){
						return "{"+key+"}导入失败！"+roleMessage;
					}*/
				}


				List<Map> list = sheetMap.get(key);
				//循环遍历list获取每一行数据
				String templateId = "";
				String templateName = "";
				int index = 0;
				for (Map map : list) {
					index++;

					//systemName = (String) map.get("系统英文名");
					// owner = (String) map.get("库名");
					// tableName = (String) map.get("表名");
					// colName = (String) map.get("字段名");
					elementName = (String) map.get("涉敏类型");
					// dateName = (String) map.get("数据日期");

					//	if(systemName != null && !"".equals(systemName) &&owner != null &&
					//			!"".equals(owner) && tableName != null && !"".equals(tableName) &&
					//			colName != null && !"".equals(colName) &&elementName != null &&
					//			!"".equals(elementName) &&dateName != null && !"".equals(dateName)){
					if(elementName != null && !"".equals(elementName)){//涉敏类型涉敏类型不能为空！
						String elementId = elementMap.get(elementName.trim());
						if((elementId == null || "".equals(elementId)  )
								&& !"null".equals(elementName.trim())
								&& !"非涉敏表".equals(elementName.trim())
						){
							//errorElementName.append("sheet '").append(key).append("' 中第 ").append(index+1).append(" 行敏感信息  '").append(elementName).append("' 模板中不存在;");
							errorElementName.append("'").append(index+1).append(" 行  '").append(elementName).append(";");
							logger.error(elementName+"敏感信息不存在！");
						}else{
							//logger.info(elementName+"|"+elementId+"|==:"+((elementId == null || "".equals(elementId)  )
							//		&& !"null".equals(elementName.trim())
							//		&& !"非涉敏表".equals(elementName.trim())	));
						}
					}else{
						errorElementName.append("'").append(index+1).append(" 行  '").append("敏感信息为空！").append(";");
						logger.error(elementName+"敏感信息不存在！");
					}
				}
				if(!checkTag){//非校验时，导入时
					break;
				}
				if(null!=errorElementName && errorElementName.length()>=1){
					errorElementName.insert(0,"第");
					errorElementName.append("敏感信息不存在！</br>");
					ruleError.append("{"+key+"}").append(errorElementName);
				}


			}

		}catch(Exception e){
			e.printStackTrace();
		}

		if(!checkTag){
			if(null!=errorElementName && errorElementName.length()>=1){
				errorElementName.insert(0,"第");
				errorElementName.append("敏感信息不存在！");
			}
			return errorElementName.toString();
		}else{
			return ruleError.toString();
		}


	}


	/* * yw
	 * 导入导数单校验*/
	@SuppressWarnings("rawtypes")
	@Override
	public String importCheckExceldsd(String dsdcode,String excelPath,Users user, MultipartFile uploadfile,String isDSDColRadio) {
		StringBuffer retMessage = new StringBuffer("");
		//北京银行导数单模板名称
		String DSDTEMPLATENAME = ParamUtil.getParamValue("DSDTEMPLATENAME");
		boolean fileTag = false;//文件标识
		//北京银行导数单模板ID
		String DSDTEMPLATEID = ParamUtil.getParamValue("DSDTEMPLATEID");
		//校验生产环境中的字段是否在导数单中存在！
		String DSDONLINECOLCHECK = ParamUtil.getParamValue("DSDONLINECOLCHECK");
		logger.info("校验生产环境中的字段是否在导数单中存在！OPEN校验，其他不校验！"+DSDONLINECOLCHECK+"|是否按导数单列导数=:"+isDSDColRadio);
		//String template_name ="北京银行模板";
		String template_name =DSDTEMPLATENAME;
		//String template_id="DDPTEMPLATEID";
		String template_id=DSDTEMPLATEID;
		logger.info("--->"+uploadfile.getName());
		String name = excelPath;
		String name1 = uploadfile.getOriginalFilename();
		if(!name1.endsWith(".xls") && !name1.endsWith(".xlsx")){ return -13+"&"; }
		Map<String, List<Map>> sheetMap = ExcelUtil.readExceldsd(uploadfile);
		Set<String> keySet = sheetMap.keySet();
		StringBuffer roleErrorMessage = new StringBuffer();
		if(!isHeadOrg) { //当前是分行
			for (String key : keySet) {//校验负责人
				logger.info("到总行校验[" + key + "]负责人开始");
				String roleMessage = checkRoleInHeadOrg(dsdcode, excelPath, key);
				if (null != roleMessage && !"0000".equals(roleMessage)) {
					roleErrorMessage.append(roleMessage + "</br>");
					insertDsdMetaCheck(dsdcode, "", name, "role", roleMessage);//校验类型 init初始化,role角色权限问题,online生产问题,meta元数据问题,other其他
				}
				logger.info("到总行校验[" + key + "]负责人结束");
			}
		} else {
			for (String key : keySet) {//校验负责人
				logger.info("校验[" + key + "]负责人开始！");
				String roleMessage = checkRole(key);
				if (null != roleMessage && !"0000".equals(roleMessage)) {
					roleErrorMessage.append(roleMessage + "</br>");
					insertDsdMetaCheck(dsdcode, "", name, "role", roleMessage);//校验类型 init初始化,role角色权限问题,online生产问题,meta元数据问题,other其他
				}
				logger.info("校验[" + key + "]负责人结束！");
			}
		}
		Map<String, List<Map>> sheetSysMap = ExcelUtil.readExceldsdSheet(uploadfile);
		Set<String> keySysSet = sheetSysMap.keySet();
		for (String key : keySysSet) {//校验系统名称
			logger.info("校验["+key+"]元数据系统名称开始！");
			String roleMessage = "";
			if(!isHeadOrg) { //当前是分行
				logger.info("到总行校验[" + key + "]元数据系统名称开始");
				roleMessage = checkMetaSysNameInHeadOrg(dsdcode, name, key);
			} else {
				roleMessage = checkMetaSysName(key);
			}
			if(null!=roleMessage && !"0000".equals(roleMessage)){
				roleErrorMessage.append(roleMessage+"</br>");
				insertDsdMetaCheck( dsdcode,"", name, "meta", roleMessage);//校验类型 init初始化,role角色权限问题,online生产问题,meta元数据问题,other其他
			}

			logger.info("校验["+key+"]元数据系统名称结束！");
		}

		if(null !=roleErrorMessage && roleErrorMessage.length()>=1){
			retMessage.append(roleErrorMessage);
		}

		String errorElementName = checkDsdSecurityRuleIdByElementIdAndTemplateId(user,uploadfile,true);
		if(null==errorElementName||!"".equals(errorElementName)){
			//return errorElementName;
			retMessage.append(errorElementName);
			insertDsdMetaCheck( dsdcode,"", name, "other", errorElementName);//校验类型 init初始化,role角色权限问题,online生产问题,meta元数据问题,other其他
		}else{
			logger.info("敏感信息校验通过！");
		}

		try {
			Map<String,String> mapSheet = new HashMap<String,String>();//保存成功导入的sheet页
			//Map<String, List<Map>> sheetMap = ExcelUtil.readExcel(uploadfile);

//			logger.info("sheetMap=:"+sheetMap.toString());
			//获取sheet页 (一个sheet页对应一个同一个源的数据)
			int error = 0;

			List<ScanElementVo> elementList= elementSearchDetailsMapper.getScanElementVoList(template_name);
			Map<String,String> elementMap = new HashMap<String,String>();
			Map<String,String> ruleMap = new HashMap<String,String>();
			if(null!=elementList && elementList.size()>=1){
				for(ScanElementVo vo:elementList){
					elementMap.put(vo.getEleName(),vo.getElementId());
					ruleMap.put(vo.getEleName(),vo.getRuleId());
				}
			}
			logger.info("elementMap=:"+elementMap.toString());
			logger.info("ruleMap=:"+ruleMap.toString());
			Map<String,String> schemaAllMap = new HashMap<String,String>();//ACC^TUOMIN   系统三位简称^库名
			Map<String,String> tableAllMap = new HashMap<String,String>();//HSP^DDPTEST.HR_IP_ID_REA_REB   系统三位简称^库名.表名
			Map<String,String> colAllMap = new HashMap<String,String>();//HSP^DDPTEST.HR_IP_ID_REA_REB.IP1^IP规则B  系统三位简称^库名.表名.字段名^涉敏类型
			Map<String,List<String>> schemaTableMap = new HashMap<String,List<String>>();
			Map<String,List<String>> tableColMap = new HashMap<String,List<String>>();
			for (String key : keySet) {
				logger.info("校验["+key+"]开始！");
				String systemName = "";//系统英文名"
				Set<String> noExitOwner = new HashSet<String>();//不存在的库名
				Set<String> noExitTable = new HashSet<String>();//不存在的表名
				Map<String,Set<String>> tabsMap = new HashMap<String,Set<String>>(); //保存用户和表
				Set<String> tabsSet = null;
				Map<String,Set<String>> colsMap = new HashMap<String,Set<String>>(); //保存列
				Set<String> colsSet = null;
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
				String tabowner = "";
				String owner = "";
				String colName = "";
				String dateName = "";
				String tableName = "";
				String elementName ="";

				int index = 0;
				int num = 0;
				//表信息+条件
				Map<String,String> tableMap = new LinkedHashMap<String,String>();

				//校验重复Set
				Set<String> ownerTableColSet = new HashSet<String>();
				int set_old_Size = 0;//old的set个数
				int set_new_Size = 0;//new的set个数

				//String dsdMetaCheckId = UUIDUtil.getUUID();
				List dsdMetaCheckResList = new ArrayList<>();
				for (Map map : list) {
					//系统英文名  	库名   	表名  	字段名	 涉敏类型   	数据日期
					systemName = (String) map.get("系统英文名");
					owner = (String) map.get("库名");
					tableName = (String) map.get("表名");
					colName = (String) map.get("字段名");
					elementName = (String) map.get("涉敏类型");
					dateName = (String) map.get("数据日期");
					owner  = owner.trim();

					fileTag = owner.indexOf("/")>=0?true:false;//文件标识，库名包含/就是文件。


					if(fileTag) {
						String fileOwner = FileUtils.getEndDir(owner);
						schemaAllMap.put(key+"^"+fileOwner,key+"^"+fileOwner);
					}else{
						schemaAllMap.put(key+"^"+owner,key+"^"+owner);
					}


					if(fileTag) {
						String fileOwner = FileUtils.getEndDir(owner);
						String fileTableName = tableName.split("\\.")[0];
						tableAllMap.put(key + "^" + fileOwner + "^" + fileTableName, key + "^" + fileOwner + "^" + fileTableName);
					}else{
						tableAllMap.put(key + "^" + owner + "^" + tableName, key + "^" + owner + "^" + tableName);
					}
//colAllMap==:{COR^/data/file/NOWACCDTA/^AFPF70.txt^AF70SKAC=COR^/data/file/NOWACCDTA/^AFPF70.txt^AF70SKAC^对公账号}
//metaCol==:COR^NOWACCDTA^AFPF70^AF70CU|AF70CU^null|metaMinganCol=:AF70CU|metaMinganValue=:null
					if(fileTag){

						String fileOwner = FileUtils.getEndDir(owner);
						String fileTableName = tableName.split("\\.")[0];

						colAllMap.put(key+"^"+fileOwner+"^"+fileTableName+"^"+colName,key+"^"+fileOwner+"^"+fileTableName+"^"+colName+"^"+elementName);
					}else{
						colAllMap.put(key+"^"+owner+"^"+tableName+"^"+colName,key+"^"+owner+"^"+tableName+"^"+colName+"^"+elementName);
					}


//					logger.info("{"+key+"}系统英文名=:"+systemName+"|库名=:"+owner+"|表名=:"+tableName+"|字段名=:"+colName+"|涉敏类型=:"+elementName+"|数据日期=:"+dateName);

					tableMap.put(owner+"."+tableName, dateName);

					if(systemName != null && !"".equals(systemName) &&
							owner != null && !"".equals(owner) &&
							colName != null && !"".equals(colName) &&
							//   dateName != null && !"".equals(dateName) &&
							tableName != null && !"".equals(tableName) &&
							elementName != null && !"".equals(elementName)){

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

						/*if("ETL_DATE".equals(colName)){
							logger.info("ownertable=:"+ownertable+"|==:"+colsMap.containsKey(ownertable)+"|colsMap=:"+colsMap);
							logger.info("ownertable=:"+ownertable+"|colsSet=:"+colsSet+"|==:"+colsMap.containsKey(ownertable)+"|colsSet.contains(colName)=:"+colsSet.contains(colName));

						}*/

						if(colsMap.containsKey(ownertable)){
						//	colsSet = colsMap.get(ownertable);
						//	if(!colsSet.contains(colName)){

								/*if("ETL_DATE".equals(colName)){
									logger.info("ownertable=:"+ownertable+"|==:"+colsMap.containsKey(ownertable)+"|colsMap=:"+colsMap);
								}*/
								colsSet = colsMap.get(ownertable);
								colsSet.add(colName);
								colsMap.put(ownertable, colsSet);
						//	}
						}else{
							/*if("ETL_DATE".equals(colName)){
								logger.info("ownertable=:"+ownertable+"|==:"+colsMap.containsKey(ownertable)+"|colsMap=:"+colsMap);
							}*/
							colsSet = new HashSet<String>();
							colsSet.add(colName);
							colsMap.put(ownertable, colsSet);
						}
						//	String elementId = elementSearchDetailsMapper.getElementIdByName(elementName.trim());

						String elementId = elementMap.get(elementName.trim());
						//---------------扫描结果-----start-----------------------------------------------------
						ScanResults scanResults = new ScanResults();
						//String securityRuleId = map2.get("securityRuleId");

						set_old_Size = ownerTableColSet.size();//旧的set
						ownerTableColSet.add(owner.trim()+"|"+tableName+"|"+colName.trim());//添加库名表明字段名
						set_new_Size = ownerTableColSet.size();//新的set

						//logger.error("set_old_Size=:"+set_old_Size+"|set_new_Size=:"+set_new_Size);
						if(set_old_Size == set_new_Size){//如果加完数据一样说明有重复！
							logger.error("{"+key+"}set_old_Size=:"+set_old_Size+"|set_new_Size=:"+set_new_Size);
							logger.error("{"+key+"}"+owner.trim()+"|"+tableName+"|"+colName.trim()+"字段重复！");
							String errorMessage = "{"+key+"}"+"库名"+owner.trim()+"|表名"+tableName+"|字段名"+colName.trim()+"重复";
							retMessage.append(errorMessage+"!</br>");
							dsdMetaCheckResList.add(errorMessage);
							//return -15+"&"+errorMessage;
						}

						//--------------扫描结果-----end-----------------------------------------------------------
					}else{
						logger.error("{"+key+"}"+"Excel数据为空！");
						dsdMetaCheckResList.add("{"+key+"}"+"Excel数据为空！");
						clearData(mapSheet);
						return -11+"&"+key;
					}
					index++;
				}

				if(null != retMessage && retMessage.length()>=1){
					//	return -15+"&"+retMessage;
				}

				if(dsdMetaCheckResList.size()>=1){
					insertDsdMetaCheck( dsdcode,"", name, "other", errorElementName);//校验类型 init初始化,role角色权限问题,online生产问题,meta元数据问题,other其他
				}

				//--------------------扫描任务添加----start------------------------------------

				//根据源名称查询
				logger.info("{"+key+"}的["+systemName+"]开始校验数据库");
				//SourceTargetDef sourceTargetDef = sourceTargetDefMapper.selectByPrimaryKey(systemName);
				//SourceTargetDef sourceTargetDef = sourceTargetDefMapper.selectBySystemIdAttribute2(systemName);
				SourceTargetDef sourceTargetDef = sourceTargetDefMapper.selectBySystemIdName(systemName);

				Connection conn = null;
				if(sourceTargetDef != null){
					String sourceTargetId = sourceTargetDef.getSourceTargetId();
					ConnectionBroker connectionBroker =new ConnectionBroker();


					if(fileTag){ //是文件
						String mediaType = sourceTargetDef.getMediaType();//FILE  DB
						/**
						 *FILE_HEADER 文件方式：  Y:有头文件，N无头文件有列名，T无头文件无列名 Y生成header文件存放列名
						 *BUSINESS_TYPE 业务类型：源库：SOURCE；目标库：TARGET；其他OTHER',
						 */
						String FILE_HEADER = sourceTargetDef.getFileHeader();
						String BUSINESS_TYPE = sourceTargetDef.getBusinessType();
						if(!"SOURCE".equals(BUSINESS_TYPE)){
							logger.error("生产库{"+key+"}数据源名称【"+systemName+"】不是文件源</br>");
							retMessage.append("生产库{"+key+"}数据源名称【"+systemName+"】不是文件源</br>");
							//return "系统{"+key+"}数据源名称【"+systemName+"】不是文件源</br>";
							insertDsdMetaCheck(dsdcode, "", name, "online", "生产库{" + key + "}数据源名称【"+systemName+"】不是文件源");//校验类型 init初始化,role角色权限问题,online生产问题,meta元数据问题,other其他
							continue;
						}
						if(!"FILE".equals(mediaType)){
							logger.error("生产库{"+key+"}数据源名称【"+systemName+"】不是文件源</br>");
							retMessage.append("生产库{"+key+"}数据源名称【"+systemName+"】不是文件源</br>");
							//return "系统{"+key+"}数据源名称【"+systemName+"】不是文件源</br>";
							insertDsdMetaCheck(dsdcode, "", name, "online", "生产库{" + key + "}数据源名称【"+systemName+"】不是文件源");//校验类型 init初始化,role角色权限问题,online生产问题,meta元数据问题,other其他
							continue;
						}
						if(!"Y".equals(FILE_HEADER)){
							logger.error("生产库{"+key+"}数据源名称【"+systemName+"】文件方式不是有头文件</br>");
							retMessage.append("生产库{"+key+"}数据源名称【"+systemName+"】文件方式不是有头文件</br>");
							insertDsdMetaCheck(dsdcode, "", name, "online", "生产库{" + key + "}数据源名称【"+systemName+"】文件方式不是有头文件");//校验类型 init初始化,role角色权限问题,online生产问题,meta元数据问题,other其他
							return "系统{"+key+"}数据源名称【"+systemName+"】文件方式不是有头文件</br>";
						}
						if(!owner.trim().equals(sourceTargetDef.getFilePath().trim())){
							logger.error("生产库{"+key+"}数据源名称【"+systemName+"】文件路径"+sourceTargetDef.getFilePath()+"与导数单路径"+owner+"不一致！</br>");
							retMessage.append("生产库{"+key+"}数据源名称【"+systemName+"】文件路径"+sourceTargetDef.getFilePath()+"与导数单路径"+owner+"不一致！</br>");
							insertDsdMetaCheck(dsdcode, "", name, "online", "生产库{" + key + "}文件路径"+sourceTargetDef.getFilePath()+"与导数单路径"+owner+"不一致！");//校验类型 init初始化,role角色权限问题,online生产问题,meta元数据问题,other其他
							//return "系统{"+key+"}数据源名称【"+systemName+"】文件路径文件路径"+sourceTargetDef.getFilePath()+"与导数单路径"+owner+"不一致！</br>";
							continue;
						}
						boolean isDir = FileUtils.isDirectory(owner);
						if(!isDir){
							logger.error("生产库{"+key+"}数据源名称【"+systemName+"】"+owner+"目录不存在！</br>");
							retMessage.append("生产库{"+key+"}数据源名称【"+systemName+"】"+owner+"目录不存在！</br>");
							insertDsdMetaCheck(dsdcode, "", name, "online", "生产库{" + key + "}数据源名称【"+systemName+"】"+owner+"目录不存在！");//校验类型 init初始化,role角色权限问题,online生产问题,meta元数据问题,other其他
							//return "系统{"+key+"}数据源名称【"+systemName+"】"+owner+"目录不存在！</br>";
							continue;
						}
					}else {
						try {
							conn = connectionBroker.makeConnection(sourceTargetDef, "");
						} catch (Exception e) {
							logger.error("生产库{" + key + "}" + " 数据库连接异常!" + e.getMessage());
							retMessage.append("生产库{" + key + "}" + " 数据库连接异常!" + e.getMessage() + "</br>");
							insertDsdMetaCheck(dsdcode, "", name, "online", "生产库{" + key + "}" + " 数据库连接异常!" + e.getMessage());//校验类型 init初始化,role角色权限问题,online生产问题,meta元数据问题,other其他
							clearData(mapSheet);
							continue;
							//	return -2+"&"+key;
						}
					}
					//Connection con = connectionBroker.makeConnection(sourceTargetId, null);

					//Map<String,String> tablesMap = new HashMap<String,String>();
					List<String> owner_list = null;
					try {
						//校验表用户
						String[] tabowners = tabowner.split(",");
						Helper helper=new Helper();
						logger.info("{"+key+"]开始校验库名");
						if(fileTag) { //是文件
							logger.info("文件到文件");
						}else{
							owner_list = helper.getOwners(sourceTargetId,conn);//所有表用户
							if(null == owner_list || owner_list.size()<=0){
								retMessage.append("生产库{"+key+"}"+"库名为空！</br>");
								insertDsdMetaCheck( dsdcode,"", name, "online", "生产库{"+key+"}"+"库名为空！");//校验类型 init初始化,role角色权限问题,online生产问题,meta元数据问题,other其他
								continue;
							}
						}


						if(fileTag) { //是文件
							logger.info("文件到文件_校验库名");
						}else{
							for(int i=0;i<tabowners.length;i++){
								String owner1 = tabowners[i];
								String realOwner = checkOwner(sourceTargetDef.getDataBase(), owner1, owner_list);
								// if(!owner_list.contains(owner1)){
								if(null == realOwner){
									logger.error("生产库{"+key+"}"+"库名["+owner1+"]不存在！");
									noExitOwner.add(owner1);
									retMessage.append("生产库{"+key+"}"+"库名["+owner1+"]不存在！</br>");
									insertDsdMetaCheck( dsdcode,"", name, "online", "生产库{"+key+"}"+"库名["+owner1+"]不存在！");//校验类型 init初始化,role角色权限问题,online生产问题,meta元数据问题,other其他
									// return -8+"&["+owner1+"]";
								}else{
									owner1 = realOwner;
								}
							}
						}

						logger.info("{"+key+"]开始校验表名");
						//-----表用户，表名，列名校验-----start-----
						for(Map.Entry<String,String > tables:tableMap.entrySet()){
							logger.info("{"+key+"}"+"导入的表："+tables.getKey());
							///data/file/.abc.txt
							String tableOwner = tables.getKey().split("\\.")[0];
							String tableName1 = tables.getKey().split("\\.")[1];
							if(fileTag) { //是文件
								tableName1 = tableOwner+tables.getKey().split("\\.")[1]+"."+tables.getKey().split("\\.")[2];
							}
							String dateName1 = tables.getValue();
							if(fileTag) { //是文件
								logger.info("文件到文件_校验表名");
							}else{
								if(noExitOwner.contains(tableOwner)){
									logger.info("生产库{"+key+"}"+"库名["+tableOwner+"]都不存在！表名["+tableName1+"]直接跳过！");
									// insertDsdMetaCheck( dsdcode,"", name, "online", "生产库{"+key+"}"+"库名["+tableOwner+"]都不存在！表名["+tableName1+"]直接跳过！");//校验类型 init初始化,role角色权限问题,online生产问题,meta元数据问题,other其他
									continue;
								}}
							//---------校验表名--strat---------------------

							//---------校验表名--end---------------------
							List<String> colsByOwnerAndTable = null;
							Map<String,String> fileHeaderMap = null;
							if(fileTag) { //是文件
								logger.info("文件到文件_校验表名tableName1=:"+tableName1);
								boolean isFIle = FileUtils.isFile(tableName1);
								boolean isHeader =  FileUtils.isFile(tableName1+".header");

								if(!isFIle){
									retMessage.append("生产库{" + key + "}" + "表名[" + tableName1 + "]文件不存在！</br>");
									insertDsdMetaCheck(dsdcode, "", name, "online", "生产库{" + key + "}" + "表名[" + tableName1 + "]文件不存在！");//校验类型 init初始化,role角色权限问题,online生产问题,meta元数据问题,other其他
								}
								if(!isHeader){
									retMessage.append("生产库{" + key + "}" + "表名[" + tableName1+".header" + "]文件不存在！</br>");
									insertDsdMetaCheck(dsdcode, "", name, "online", "生产库{" + key + "}" + "表名[" + tableName1+".header" + "]文件不存在！");//校验类型 init初始化,role角色权限问题,online生产问题,meta元数据问题,other其他
								}

								String headerContent = FileUtils.getFileContent(tableName1+".header");
								if(null ==headerContent || "".equals(headerContent.trim())){
									retMessage.append("生产库{" + key + "}" + "表名[" + tables.getKey() + "].header文件内容不存在！</br>");
									insertDsdMetaCheck(dsdcode, "", name, "online", "生产库{" + key + "}" + "表名[" + tables.getKey() + "].header文件内容不存在！");//校验类型 init初始化,role角色权限问题,online生产问题,meta元数据问题,other其他
								}
								String splitTag = FileUtils.getFileSeparator(sourceTargetDef.getFileSeparator());

								Map<String,String> fileMap =  FileUtils.getFristMapByFile(tableName1,sourceTargetDef.getFileCharset(),splitTag);
								fileHeaderMap =  FileUtils.getFristMapByFile(tableName1+".header",sourceTargetDef.getFileCharset(),splitTag);

								if(null!=fileMap && null!=fileHeaderMap ){


									if(fileHeaderMap.size()!=fileMap.size()){
										logger.error("生产库{" + key + "}" + "表名[" + tables.getKey() + "].header字段数据与内容字段数据不一致！fileHeaderMap.size()="+fileHeaderMap.size()+"|fileMap.size()="+fileMap.size()+"</br>");
										retMessage.append("生产库{" + key + "}" + "表名[" + tables.getKey() + "].header字段数据与内容字段数据不一致！fileHeaderMap.size()="+fileHeaderMap.size()+"|fileMap.size()="+fileMap.size()+"</br>");
										insertDsdMetaCheck(dsdcode, "", name, "online", "生产库{" + key + "}" + "表名[" + tables.getKey() + "].header字段数据与内容字段数据不一致！fileHeaderMap.size()="+fileHeaderMap.size()+"|fileMap.size()="+fileMap.size());//校验类型 init初始化,role角色权限问题,online生产问题,meta元数据问题,other其他
									}else{

									}

								}else{

								}

							}else {
								colsByOwnerAndTable = helper.getColsByOwnerTabName(sourceTargetId, conn, tableOwner, tableName1);
								if (null == colsByOwnerAndTable || colsByOwnerAndTable.size() <= 0) {
									logger.error("生产库{" + key + "}" + "表名[" + tables.getKey() + "]不存在！");
									noExitTable.add(tables.getKey());
									retMessage.append("生产库{" + key + "}" + "表名[" + tables.getKey() + "]不存在！</br>");
									insertDsdMetaCheck(dsdcode, "", name, "online", "生产库{" + key + "}" + "表名[" + tables.getKey() + "]不存在！");//校验类型 init初始化,role角色权限问题,online生产问题,meta元数据问题,other其他
									//return -10+"&["+tables.getKey()+"]";
								} else {
									//校验子集条件
									RetMessage retMessage1 = helper.checkdateName(sourceTargetId, conn, tableOwner, tableName1, dateName1);

									if (null != retMessage1 && "9999".equals(retMessage1.getRetCode())) {
										retMessage.append("生产库{" + key + "}" + "表名[" + tables.getKey() + "]请核对“数据日期”列sql:" + dateName1 + "，错误信息如下：" + retMessage1.getRetMessage() + "</br>");
										insertDsdMetaCheck(dsdcode, "", name, "online", "生产库{" + key + "}" + "表名[" + tables.getKey() + "]请核对“数据日期”列sql:" + dateName1 + "，错误信息如下：" + retMessage1.getRetMessage());//校验类型 init初始化,role角色权限问题,online生产问题,meta元数据问题,other其他
									}
								}
							}
							//校验列名
							String ownertable = tableOwner.trim()+"&"+tableName1;
							if(fileTag) { //是文件
								logger.info("文件到文件_列名校验");
								ownertable = tableOwner.trim()+"&"+tableName1.replace(tableOwner.trim(),"");
							}else{
								if(noExitTable.contains(tableOwner.trim()+"."+tableName1)){
									logger.info("生产库{"+key+"}"+"表名["+tableOwner.trim()+"."+tableName1+"]都不存在！列名校验直接跳过！");
									continue;
								}}


							colsSet = colsMap.get(ownertable);
							logger.info("ownertable=:"+ownertable+"colsMap=:"+colsMap);
							logger.info("{"+key+"]开始校验列名");
							if(fileTag) { //是文件
								logger.info("文件到文件_列名校验");
								logger.info("colsMap=:"+colsMap);
								logger.info("ownertable=:"+ownertable);
								for(String col:colsSet){//导数单
									String realCol = fileCheckOwner(sourceTargetDef.getDataBase(), col, fileHeaderMap);//头文件
									//if(!colsByOwnerAndTable.contains(col)&& 	!"null".equals(col.trim())){
									if(null == realCol && 	!"null".equals(col.trim())){
										logger.error("生产库{"+key+"}"+"表名["+tables.getKey()+"]的列名"+col+"不存在！");
										retMessage.append("生产库{"+key+"}"+"表名["+tables.getKey()+"]的列名"+col+"不存在！</br>");
										insertDsdMetaCheck( dsdcode,"", name, "online", "生产库{"+key+"}"+"表名["+tables.getKey()+"]的列名"+col+"不存在！");//校验类型 init初始化,role角色权限问题,online生产问题,meta元数据问题,other其他
										// return -7+"&["+tables.getKey()+"]表的"+col;
									}
								}
							}else{


								if(null!=DSDONLINECOLCHECK && "OPEN".equals(DSDONLINECOLCHECK)){

									List<String> onlineRealCols = checkOnlineCol(colsSet,tables.getKey(),sourceTargetDef.getDataBase(), colsByOwnerAndTable);
									//if(!colsByOwnerAndTable.contains(col)&& 	!"null".equals(col.trim())){
									if((null != onlineRealCols && onlineRealCols.size()>=1) && isDSDColRadio.equals("N")){// 是否按导数单列导数 Y N

										for(String col:onlineRealCols){
											logger.error("生产库{"+key+"}"+"表名["+tables.getKey()+"]的导数单中列名"+col+"不存在！");
											retMessage.append("生产库{"+key+"}"+"表名["+tables.getKey()+"]的导数单中列名"+col+"不存在！</br>");
											insertDsdMetaCheck( dsdcode,"", name, "online", "生产库{"+key+"}"+"表名["+tables.getKey()+"]的导数单中列名"+col+"不存在！");//校验类型 init初始化,role角色权限问题,online生产问题,meta元数据问题,other其他
										}

									}

								}

								for(String col:colsSet){
									String realCol = checkOwner(sourceTargetDef.getDataBase(), col, colsByOwnerAndTable);
									//if(!colsByOwnerAndTable.contains(col)&& 	!"null".equals(col.trim())){
									if(null == realCol && 	!"null".equals(col.trim())){
										logger.error("生产库{"+key+"}"+"表名["+tables.getKey()+"]的列名"+col+"不存在！");
										retMessage.append("生产库{"+key+"}"+"表名["+tables.getKey()+"]的列名"+col+"不存在！</br>");
										insertDsdMetaCheck( dsdcode,"", name, "online", "生产库{"+key+"}"+"表名["+tables.getKey()+"]的列名"+col+"不存在！");//校验类型 init初始化,role角色权限问题,online生产问题,meta元数据问题,other其他
										// return -7+"&["+tables.getKey()+"]表的"+col;
									}
								}}
						}
						if(null != retMessage && retMessage.length()>=1){
							//	return -15+"&"+retMessage;
						}
						//------表用户，表名，列名校验----end-----
					}catch(Exception e){
						e.printStackTrace();
						logger.error("生产库{"+key+"}"+e.getMessage());
						retMessage.append("生产库{"+key+"}异常"+e.getMessage()+"</br>");
						insertDsdMetaCheck( dsdcode,"", name, "online", "生产库{"+key+"}异常"+e.getMessage());//校验类型 init初始化,role角色权限问题,online生产问题,meta元数据问题,other其他
						continue;
					}finally{
						try {
							if(conn != null)
								conn.close();
						} catch (Exception e2) {
							e2.printStackTrace();
						}
					}
				}else{
					logger.error("生产库{"+key+"}的["+systemName+"]数据源为空！");
					retMessage.append("生产库{"+key+"}的["+systemName+"]数据源为空！</br>");
					insertDsdMetaCheck( dsdcode,"", name, "online", "生产库{"+key+"}的["+systemName+"]数据源为空！");//校验类型 init初始化,role角色权限问题,online生产问题,meta元数据问题,other其他
				}
				//---------------扫描任务添加----end-----------------------------------------

				//break; 全部校验！
				logger.info("校验["+key+"]结束！");
			}


			String metaCheckTag = ParamUtil.getParamValue("METACHECKTAG");
			if(null!=metaCheckTag && metaCheckTag.equals("OPEN")){
				logger.info("元数据验证开始！");
				//if(!isHeadOrg) { //当前是分行

				if(!isHeadOrg  && (null!=dsdcode && !"".equals(dsdcode.trim())) ) { //当前是分行
					logger.info("导数单" + dsdcode + "请求到总行校验元数据");
					String metaCheckMsg = metaCheckInHeadOrg(dsdcode, excelPath);
					logger.info("总行返回元数据校验结果 " + metaCheckMsg);
					if (null != metaCheckMsg && !"0000".equals(metaCheckMsg)) {
						insertDsdMetaCheckResult(dsdcode, "", name, "meta", metaCheckMsg);//校验类型 init初始化,role角色权限问题,online生产问题,meta元数据问题,other其他
					}
					retMessage.append(metaCheckMsg);
				} else {
					//元数据验证：
					try {
						if (null != schemaAllMap) {
							for (Map.Entry<String, String> entry1 : schemaAllMap.entrySet()) {
								String sysCodeSchema = entry1.getKey();
								List tabelList = new ArrayList();
								if (null != tableAllMap) {
									for (Map.Entry<String, String> entry2 : tableAllMap.entrySet()) {
										List tabeCollList = new ArrayList();
										String sysCodeSchemaTable = entry2.getValue();
//										logger.info("sysCodeSchemaTable==:" + sysCodeSchemaTable);
										String sysCodeSchema2 = sysCodeSchemaTable.split("\\^", -1)[0] + "^" + sysCodeSchemaTable.split("\\^", -1)[1];


										//sysCodeSchemaTable==:COR^/data/file/NOWACCDTA/^AFPF70.txt
										//sysCodeSchemaTable==:COR^/data/file/NOWACCDTA/^AFPF70.txt|sysCodeSchema2=:COR^/data/file/NOWACCDTA/
//										logger.info("sysCodeSchemaTable==:" + sysCodeSchemaTable + "|sysCodeSchema2=:" + sysCodeSchema2);
										if (sysCodeSchema2.equals(sysCodeSchema)) {
											tabelList.add(sysCodeSchemaTable);
											schemaTableMap.put(sysCodeSchema, tabelList);

											//	logger.info("-->colAllMap=:"+colAllMap);
											//{COR^NOWACCDTA^AFPF70^AF70SKAC=COR^NOWACCDTA^AFPF70^AF70SKAC^对公账号}
											if (null != colAllMap) {
												for (Map.Entry<String, String> entry3 : colAllMap.entrySet()) {
													String sysCodeSchemaTableCol = entry3.getValue();
													String sysCodeSchemaTable2 = sysCodeSchemaTableCol.split("\\^", -1)[0] + "^" + sysCodeSchemaTableCol.split("\\^", -1)[1] + "^" + sysCodeSchemaTableCol.split("\\^", -1)[2];
													//	logger.info("-->sysCodeSchemaTableCol==:"+sysCodeSchemaTableCol+"-->sysCodeSchemaTable2==:"+sysCodeSchemaTable2);
													//COR^/data/file/NOWACCDTA/^AFPF70.txt
													//-->sysCodeSchemaTableCol==:COR^NOWACCDTA^AFPF70^AF70SKAC^对公账号-->sysCodeSchemaTable2==:COR^NOWACCDTA^AFPF70
													if (sysCodeSchemaTable2.equals(sysCodeSchemaTable)) {
														tabeCollList.add(sysCodeSchemaTableCol);
														tableColMap.put(sysCodeSchemaTable, tabeCollList);
													}
												}
											}
										}
									}
								}
							}
						}

				/*schemaAllMap.put(key+"^"+owner,key+"^"+owner);
				tableAllMap.put(key+"^"+owner+"^"+tableName,key+"^"+owner+"^"+tableName);
				colAllMap.put(key+"^"+owner+"^"+tableName+"^"+colName,key+"^"+owner+"^"+tableName+"^"+colName+"^"+elementName);*/
						//schemaTableMap.put(key+"^"+owner,tableAllMap);
						//tableColMap.put(key+"^"+owner+"^"+tableName,colAllMap);
						String checkMetaMinganInfo = "";
						if (fileTag) { //是文件
							logger.info("文件到文件元数据验证 ");
							checkMetaMinganInfo = fileCheckMetaMinganInfo(schemaAllMap, tableAllMap, colAllMap, schemaTableMap, tableColMap);
						} else {
							checkMetaMinganInfo = checkMetaMinganInfo(schemaAllMap, tableAllMap, colAllMap, schemaTableMap, tableColMap,isDSDColRadio);
						}

						if (null != checkMetaMinganInfo && checkMetaMinganInfo.length() >= 1) {
							retMessage.append(checkMetaMinganInfo);
							insertDsdMetaCheckResult(dsdcode, "", name, "meta", checkMetaMinganInfo);//校验类型 init初始化,role角色权限问题,online生产问题,meta元数据问题,other其他
						}
					} catch (Exception e) {
						retMessage.append("元数据校验异常" + e.toString());
						insertDsdMetaCheck(dsdcode, "", name, "meta", "元数据校验异常" + e.toString());//校验类型 init初始化,role角色权限问题,online生产问题,meta元数据问题,other其他
						e.printStackTrace();
					}
				}
			}else{
				logger.info("不校验元数据！");
			}


			if(null != retMessage && retMessage.length()>=1){
				return -15+"&"+retMessage;
			}
			return 1+"&";
		} catch (Exception e) {
			e.printStackTrace();
			return 0+"&";
		}finally{

		}

	}

	/**
	 * 请求到总行校验元数据
	 */
	private String metaCheckInHeadOrg(String dsdCode, String path) {
		String url = headAddress() + "/autoTask/dsdCheck/metaCheckInHeadOrg.do?dsdCode=" +  dsdCode+ "&excelPath=" + path;
		JSONObject jsonData = HttpUtils.sendPost(url);
		if(jsonData != null) {
			return jsonData.getString("msg") + "";
		}
		return "";
	}

	/**
	 * 分行的导数单元数据校验在总行进行校验
	 */
	@Override
	public String metaDataCheck(String dsdcode,String name, MultipartFile uploadFile,String isDSDColRadio) {
		boolean fileTag = false;//文件标识
		int error = 0;
		Map<String, List<Map>> sheetMap = ExcelUtil.readExceldsd(uploadFile);
		Set<String> keySet = sheetMap.keySet();
		Map<String,String> schemaAllMap = new HashMap();//ACC^TUOMIN   系统三位简称^库名
		Map<String,String> tableAllMap = new HashMap();//HSP^DDPTEST.HR_IP_ID_REA_REB   系统三位简称^库名.表名
		Map<String,String> colAllMap = new HashMap();//HSP^DDPTEST.HR_IP_ID_REA_REB.IP1^IP规则B  系统三位简称^库名.表名.字段名^涉敏类型

		for (String key : keySet) {
			logger.info("分行导数单" + dsdcode + "校验[" + key + "]开始");
			String systemName = "";//系统英文名"

			Map<String, Set<String>> tabsMap = new HashMap<String, Set<String>>(); //保存用户和表
			Set<String> tabsSet = null;
			Map<String, Set<String>> colsMap = new HashMap<String, Set<String>>(); //保存列
			Set<String> colsSet = null;
			//获取sheet页数据
			List<Map> list = sheetMap.get(key);
			if (null == list || list.size() == 0) {
				error++;
				if (keySet.size() == error) {
					return -11 + "&" + key;
				}
				continue;
			}
			//循环遍历list获取每一行数据
			String tabowner = "";
			String owner = "";
			String colName = "";
			String dateName = "";
			String tableName = "";
			String elementName = "";

			//表信息+条件
			Map<String, String> tableMap = new LinkedHashMap<String, String>();
			for (Map<String, String> map : list) {
				//系统英文名  	库名   	表名  	字段名	 涉敏类型   	数据日期
				systemName =  map.get("系统英文名") + "";
				owner = map.get("库名") + "";
				tableName = map.get("表名") + "";
				colName = map.get("字段名") + "";
				elementName = map.get("涉敏类型") + "";
				dateName = map.get("数据日期") + "";
				owner = owner.trim();
				fileTag = owner.contains("/");//文件标识，库名包含/就是文件。
				if (fileTag) {
					String fileOwner = FileUtils.getEndDir(owner);
					schemaAllMap.put(key + "^" + fileOwner, key + "^" + fileOwner);
				} else {
					schemaAllMap.put(key + "^" + owner, key + "^" + owner);
				}

				if (fileTag) {
					String fileOwner = FileUtils.getEndDir(owner);
					String fileTableName = tableName.split("\\.")[0];
					tableAllMap.put(key + "^" + fileOwner + "^" + fileTableName, key + "^" + fileOwner + "^" + fileTableName);
				} else {
					tableAllMap.put(key + "^" + owner + "^" + tableName, key + "^" + owner + "^" + tableName);
				}
//colAllMap==:{COR^/data/file/NOWACCDTA/^AFPF70.txt^AF70SKAC=COR^/data/file/NOWACCDTA/^AFPF70.txt^AF70SKAC^对公账号}
//metaCol==:COR^NOWACCDTA^AFPF70^AF70CU|AF70CU^null|metaMinganCol=:AF70CU|metaMinganValue=:null
				if (fileTag) {
					String fileOwner = FileUtils.getEndDir(owner);
					String fileTableName = tableName.split("\\.")[0];
					colAllMap.put(key + "^" + fileOwner + "^" + fileTableName + "^" + colName, key + "^" + fileOwner + "^" + fileTableName + "^" + colName + "^" + elementName);
				} else {
					colAllMap.put(key + "^" + owner + "^" + tableName + "^" + colName, key + "^" + owner + "^" + tableName + "^" + colName + "^" + elementName);
				}
//				logger.info("{"+key+"}系统英文名=:"+systemName+"|库名=:"+owner+"|表名=:"+tableName+"|字段名=:"+colName+"|涉敏类型=:"+elementName+"|数据日期=:"+dateName);

				tableMap.put(owner + "." + tableName, dateName);

				if (!StringUtils.isEmpty(systemName) &&	!StringUtils.isEmpty(owner) && !StringUtils.isEmpty(colName) &&
				    !StringUtils.isEmpty(tableName) && !StringUtils.isEmpty(elementName)) {
					if (!(tabowner.contains(owner.trim() + ","))) {
						tabowner += owner.trim() + ",";
					}
					if (tabsMap.containsKey(owner.trim())) {
						if (!tabsSet.contains(tableName.trim())) {
							tabsSet.add(tableName);
							tabsMap.put(owner.trim(), tabsSet);
						}
					} else {
						tabsSet = new HashSet<String>();
						tabsSet.add(tableName);
						tabsMap.put(owner.trim(), tabsSet);
					}

					String ownertable = owner.trim() + "&" + tableName;
					if (colsMap.containsKey(ownertable)) {
						if (!colsSet.contains(colName)) {
							colsSet = colsMap.get(ownertable);
							colsSet.add(colName);
							colsMap.put(ownertable, colsSet);
						}
					} else {
						colsSet = new HashSet<String>();
						colsSet.add(colName);
						colsMap.put(ownertable, colsSet);
					}
				}
			}
		}
		return metaCheck(schemaAllMap, tableAllMap, colAllMap, fileTag, dsdcode, name,isDSDColRadio);
	}

	/**
	 * 元数据验证
	 * @param schemaAllMap ACC^TUOMIN   系统三位简称^库名
	 * @param tableAllMap HSP^DDPTEST.HR_IP_ID_REA_REB   系统三位简称^库名.表名
	 * @param colAllMap HSP^DDPTEST.HR_IP_ID_REA_REB.IP1^IP规则B  系统三位简称^库名.表名.字段名^涉敏类型
	 */
	private String metaCheck(Map<String,String> schemaAllMap, Map<String,String> tableAllMap, Map<String,String> colAllMap,
							  boolean fileTag, String dsdCode, String name,String isDSDColRadio) {
		Map<String,List<String>> schemaTableMap = new HashMap<String,List<String>>();
		Map<String,List<String>> tableColMap = new HashMap<String,List<String>>();
		try{
			if(null != schemaAllMap) {
				for(Map.Entry<String,String> entry1 : schemaAllMap.entrySet()){
					String sysCodeSchema = entry1.getKey();
					List<String> tableList = new ArrayList();
					if(null != tableAllMap){
						for(Map.Entry<String,String> entry2:tableAllMap.entrySet()){
							List<String> tableCollList = new ArrayList();
							String sysCodeSchemaTable = entry2.getValue();
							logger.info("sysCodeSchemaTable==:" + sysCodeSchemaTable);
							String sysCodeSchema2 = sysCodeSchemaTable.split("\\^",-1)[0]+"^"+sysCodeSchemaTable.split("\\^",-1)[1];
							logger.info("sysCodeSchemaTable==:" + sysCodeSchemaTable+"|sysCodeSchema2=:"+sysCodeSchema2);
							if(sysCodeSchema2.equals(sysCodeSchema)){
								tableList.add(sysCodeSchemaTable);
								schemaTableMap.put(sysCodeSchema, tableList);
								if(null != colAllMap){
									for(Map.Entry<String,String> entry3:colAllMap.entrySet()){
										String sysCodeSchemaTableCol = entry3.getValue();
										String sysCodeSchemaTable2 = sysCodeSchemaTableCol.split("\\^",-1)[0]+"^"+sysCodeSchemaTableCol.split("\\^",-1)[1]+"^"+sysCodeSchemaTableCol.split("\\^",-1)[2];
										if(sysCodeSchemaTable2.equals(sysCodeSchemaTable)){
											tableCollList.add(sysCodeSchemaTableCol);
											tableColMap.put(sysCodeSchemaTable, tableCollList);
										}
									}
								}
							}
						}
					}
				}
			}
			String checkMetaMinganInfo = "";
			if(fileTag) { //是文件
				logger.info("文件到文件元数据验证 ");
				checkMetaMinganInfo = fileCheckMetaMinganInfo(schemaAllMap,tableAllMap,colAllMap,schemaTableMap,tableColMap);
			} else {
				checkMetaMinganInfo = checkMetaMinganInfo(schemaAllMap,tableAllMap,colAllMap,schemaTableMap,tableColMap,isDSDColRadio);
			}
			if(null != checkMetaMinganInfo && checkMetaMinganInfo.length() >= 1){
				logger.info("分行导数单" + dsdCode + "校验结果 " + checkMetaMinganInfo );
				if (!"0000".equals(checkMetaMinganInfo)) {
					insertDsdMetaCheckResult(dsdCode, "", name, "meta", checkMetaMinganInfo);//校验类型 init初始化,role角色权限问题,online生产问题,meta元数据问题,other其他
				}
				return checkMetaMinganInfo;
			} else {
				logger.warn("分行导数单" + dsdCode + "校验结果为空");
			}
		} catch(Exception e) {
			insertDsdMetaCheck(dsdCode,"", name, "meta", "元数据校验异常"+e.toString());//校验类型 init初始化,role角色权限问题,online生产问题,meta元数据问题,other其他
			return "元数据校验异常"+e.toString();
		}
		return "";
	}


	private String checkMetaMinganInfo(Map<String,String> schemaAllMap,Map<String,String> tableAllMap,Map<String,String> colAllMap,
									   Map<String,List<String>> schemaTableMap ,Map<String,List<String>> tableColMap,String isDSDColRadio) throws Exception{
		StringBuffer retMessage = new StringBuffer();
		String key="";
		String systemName = "";

		if(null!=schemaAllMap){//校验库名  ACC^TUOMIN    ACC^DDPTEST
			logger.info("=============schemaAllMap=:"+schemaAllMap.toString());
			for(Map.Entry<String,String> entry:schemaAllMap.entrySet()){
				String sysCodeSchema = entry.getKey();
				logger.info("=============schemaAllMapkey=:"+sysCodeSchema+"|"+entry.getValue());
				String sysCode = sysCodeSchema.split("\\^",-1)[0],schema=sysCodeSchema.split("\\^",-1)[1];

				sysCode = sysCode.indexOf("-")>=1?sysCode.split("-")[0]:sysCode;
				boolean checkSchema = checkSchema(sysCode,schema);
				if(!checkSchema){
					retMessage.append("元数据["+sysCode+"]库名["+schema+"]不存在！；</br>");
					logger.error("元数据["+sysCode+"]库名["+schema+"]不存在！；");
					continue;
				}
				List<String> tableMap = schemaTableMap.get(sysCodeSchema);

				if(null!=tableMap){
					logger.info("tableMap="+tableMap.toString());
					for(String sysCodeSchemaTable:tableMap){//HSP^DDPTEST^HR_IP_ID_REA_REB

//						logger.info("============================sysCodeSchemaTable=:"+sysCodeSchemaTable+"|"+entry.getValue()+"==========================");//ACC^DDPTEST^HR_IP_ID_REA_REB
						sysCode = sysCodeSchemaTable.split("\\^",-1)[0];
						schema=sysCodeSchemaTable.split("\\^",-1)[1];
						String tableName =sysCodeSchemaTable.split("\\^",-1)[2];
						sysCode = sysCode.indexOf("-")>=1?sysCode.split("-")[0]:sysCode;
						boolean checkSchemaTable = checkSchemaTable(sysCode,schema,tableName);
						if(!checkSchemaTable){
							retMessage.append("元数据["+sysCode+"]表名["+schema+"."+tableName+"]不存在！；</br>");
							logger.error("元数据["+sysCode+"]表名["+schema+"."+tableName+"]不存在！；");
							continue;
						}
						Map<String,String> sysCodeSchemaTableMinganMap = new HashMap<String,String>();//字段名，涉敏类型
						sysCodeSchemaTableMinganMap = schemaTableColMap(sysCode,schema,tableName);

						if(null==sysCodeSchemaTableMinganMap){//
							retMessage.append("元数据["+sysCode+"]表名["+schema+"."+tableName+"]列信息为空！；</br>");
							logger.error("元数据["+sysCode+"]表名["+schema+"."+tableName+"]列信息为空！；");
							continue;
						}

//					logger.info(">导数单中所有列>colAllMap==:"+colAllMap.toString());
					/*导数单中所有列>colAllMap==:{ACC^DDPTEST^HR_IP_ID_REA_REB^ID1=ACC^DDPTEST^HR_IP_ID_REA_REB^ID1^非涉敏表,
							ACC^DDPTEST^HR_IP_ID_REA_REB^IDNUM=ACC^DDPTEST^HR_IP_ID_REA_REB^IDNUM^非涉敏表,
							ACC^DDPTEST^HR_IP_ID_REA_REB^ID=ACC^DDPTEST^HR_IP_ID_REA_REB^ID^非涉敏表}*/

//					logger.info("元数据中所有的列sysCodeSchemaTableMinganMap=:"+sysCodeSchemaTableMinganMap.toString());
					/*元数据中所有的列sysCodeSchemaTableMinganMap=:{ACC^DDPTEST^HR_IP_ID_REA_REB^ID1=ID1^身份证规则c,
							ACC^DDPTEST^HR_IP_ID_REA_REB^IDNUM=IDNUM^null,
							ACC^DDPTEST^HR_IP_ID_REA_REB^ID=ID^身份证规则A}*/

						for(Map.Entry<String,String> metaEntry:sysCodeSchemaTableMinganMap.entrySet()){
							String metaCol = metaEntry.getKey();
							String metaColValue = metaEntry.getValue();
							String metaMinganCol = metaColValue.split("\\^",-1)[0];
							String metaMinganValue = metaColValue.split("\\^",-1)[1];
							String dsdCol = colAllMap.get(metaCol);
							if(
									(null == dsdCol  && (null!=metaMinganValue && !"NULL".equals(metaMinganValue.toUpperCase())  ))
							&& "N".equals(isDSDColRadio)
							){
								retMessage.append("元数据["+sysCode+"]表名["+schema+"."+tableName+"]字段["+metaMinganCol+"]涉敏["+metaMinganValue+"]导数单中未维护!如按导数单列导出请忽略此条异常;</br>");
								logger.error("元数据["+sysCode+"]表名["+schema+"."+tableName+"]字段["+metaMinganCol+"]涉敏["+metaMinganValue+"]导数单中未维护!;");
							}

						}

						//sysCodeSchemaTableMinganMap


						//			logger.info("tableColMap=:"+tableColMap.toString());
						List<String> colMap = tableColMap.get(sysCodeSchemaTable);
						if(null!=colMap){
//						logger.info("sysCodeSchemaTable=:"+sysCodeSchemaTable+"|colMap=:"+colMap.toString());
							//dsdMingStrs=:RPM^ETL_STORAGE^RPM_PROD^null^非涉敏表
							for(String sysCodeSchemaTablecol:colMap){
								String dsdMingStr = sysCodeSchemaTablecol;
//								logger.info("dsdMingStr=:"+dsdMingStr);
								//dsdMingStr  = ACC^DDPTEST^HR_IP_ID_REA_REB^null^非涉敏表
								sysCode=dsdMingStr.split("\\^",-1)[0];
								sysCode = sysCode.indexOf("-")>=1?sysCode.split("-")[0]:sysCode;
								schema=dsdMingStr.split("\\^",-1)[1];
								tableName=dsdMingStr.split("\\^",-1)[2];
								String colName = dsdMingStr.split("\\^",-1)[3];
								//dsdMingStr=:RPM^ETL_STORAGE^RPM_PROD^null^非涉敏表
								String[] dsdMingStrs = dsdMingStr.split("\\^",-1);
								if((null == dsdMingStrs[3] || "NULL".equals(dsdMingStrs[3].toUpperCase())) && "非涉敏表".equals(dsdMingStrs[4])){ //导数单中非涉敏表校验
									//sysCodeSchemaTableMinganMap = {ACC^DDPTEST^HR_IP_ID_REA_REB^ID1=null, ACC^DDPTEST^HR_IP_ID_REA_REB^IDNUM=身份证规则A}
									//		logger.info("dsdMingStrs=:"+dsdMingStr);
									for(Map.Entry<String,String> minganEntry:sysCodeSchemaTableMinganMap.entrySet()){
										String minGanStr = minganEntry.getValue();
										String etmaminGanStr = minGanStr.split("\\^",-1)[1];//元数据敏感类型
										String minGanCol = minganEntry.getKey();
										colName = minGanCol.split("\\^",-1)[3];
//									 logger.info("minGanStr=:"+minGanStr+"|etmaminGanStr=:"+etmaminGanStr+"|-->"+(null!=etmaminGanStr)+"|==>"+(!"NULL".equals(etmaminGanStr.toUpperCase())));
										if(null!=etmaminGanStr && !"NULL".equals(etmaminGanStr.toUpperCase())){
											retMessage.append("元数据["+sysCode+"]表名["+schema+"."+tableName+"]字段["+colName+"]涉敏["+etmaminGanStr+"]并非“非涉敏表”!;</br>");
											//			logger.error("元数据["+sysCode+"]表名["+schema+"."+tableName+"]字段["+colName+"]涉敏["+etmaminGanStr+"]并非“非涉敏表”!;");
										}

									}
									continue;
								}

								// sysCodeSchemaTablecol=:ACC^DDPTEST^HR_IP_ID_REA_REB^null
//							logger.info("sysCodeSchemaTableMinganMap=:"+sysCodeSchemaTableMinganMap.toString());
//							logger.info("sysCodeSchemaTablecol=:"+sysCodeSchemaTablecol);
								String etaMinganStr = (null==sysCodeSchemaTableMinganMap)?null:sysCodeSchemaTableMinganMap.get(sysCodeSchemaTablecol);
//							logger.info("sysCodeSchemaTablecol=:"+sysCodeSchemaTablecol+"|etaMinganStr=:"+etaMinganStr);
//							logger.info("sysCodeSchemaTablecol=:"+sysCodeSchemaTablecol+"|dsdMingStr=:"+dsdMingStr);
								//ACC^DDPTEST^HR_IP_ID_REA_REB^IDNUM^身份证规则A
								//String retCheckCol = checkCol(sysCodeSchemaTable,sysCodeSchemaTablecol,dsdMingStr,sysCodeSchemaTableMinganMap);
								String retCheckCol = checkCol(sysCodeSchemaTable,sysCode+"^"+schema+"^"+tableName+"^"+colName,dsdMingStr,sysCodeSchemaTableMinganMap);
								if(null!=retCheckCol){
									retMessage.append(retCheckCol);
								}
								//	logger.info("sysCodeSchemaTableCol=:"+sysCodeSchemaTablecol+"|"+entry.getValue());
							}
						}else{
							retMessage.append("元数据["+sysCode+"]表名["+schema+"."+tableName+"]不存在！；</br>");
							logger.error("元数据["+sysCode+"]表名["+schema+"."+tableName+"]不存在！；");
							continue;
						}
					}
				}else{
					continue;
				}
			}
		}
		//retMessage.append("{"+key+"}的["+systemName+"]数据源为空！</br>");
		if(null != retMessage && retMessage.length()>=1){
			return retMessage.toString();
		}
		return null;
	}





	private String fileCheckMetaMinganInfo(Map<String,String> schemaAllMap,Map<String,String> tableAllMap,Map<String,String> colAllMap,
										   Map<String,List<String>> schemaTableMap ,Map<String,List<String>> tableColMap ) throws Exception{
		StringBuffer retMessage = new StringBuffer();

		String isDSDColRadio ="N";
		String key="";
		String systemName = "";

		//库名  目录的最后一级为库名  /data/2023/EDA/ODS/    ODS 为库名
		//表名  去掉后缀为表名       TEST.txt               TEST 为表名
		//字段   为 .header中的名字  /data/2023/EDA/ODS/TEST.txt.header
		//文件源，对应系统简称

		if(null!=schemaAllMap){//校验库名  ACC^TUOMIN    ACC^DDPTEST
			logger.info("=============schemaAllMap=:"+schemaAllMap.toString());
			for(Map.Entry<String,String> entry:schemaAllMap.entrySet()){
				String sysCodeSchema = entry.getKey();
				logger.info("=============schemaAllMapkey=:"+sysCodeSchema+"|"+entry.getValue());
				String sysCode = sysCodeSchema.split("\\^",-1)[0],schema=sysCodeSchema.split("\\^",-1)[1];

				sysCode = sysCode.indexOf("-")>=1?sysCode.split("-")[0]:sysCode;

				logger.info("sysCode=:"+sysCode+"|schema=:"+schema);

				//boolean checkSchema = fileCheckSchema(sysCode,schema);
				schema = FileUtils.getEndDir(schema);
				boolean checkSchema = checkSchema(sysCode,schema);
				if(!checkSchema){
					retMessage.append("元数据["+sysCode+"]库名["+schema+"]不存在！；</br>");
					logger.error("元数据["+sysCode+"]库名["+schema+"]不存在！；");
					continue;
				}
				List<String> tableMap = schemaTableMap.get(sysCodeSchema);

				if(null!=tableMap){
					logger.info("tableMap="+tableMap.toString());
					for(String sysCodeSchemaTable:tableMap){//HSP^DDPTEST^HR_IP_ID_REA_REB

						logger.info("============================sysCodeSchemaTable=:"+sysCodeSchemaTable+"|"+entry.getValue()+"==========================");//ACC^DDPTEST^HR_IP_ID_REA_REB
						sysCode = sysCodeSchemaTable.split("\\^",-1)[0];
						schema=sysCodeSchemaTable.split("\\^",-1)[1];
						String tableName =sysCodeSchemaTable.split("\\^",-1)[2];
						sysCode = sysCode.indexOf("-")>=1?sysCode.split("-")[0]:sysCode;


						logger.info("tableName=:"+tableName+"|schema=:"+schema+"|sysCode=:"+sysCode);


						schema = FileUtils.getEndDir(schema);
						tableName = tableName.split("\\.",-1)[0];

						//boolean checkSchemaTable = fileCheckSchemaTable(sysCode,schema,tableName);
						boolean checkSchemaTable = checkSchemaTable(sysCode,schema,tableName);
						if(!checkSchemaTable){
							retMessage.append("元数据["+sysCode+"]表名["+schema+"."+tableName+"]不存在！；</br>");
							logger.error("元数据["+sysCode+"]表名["+schema+"."+tableName+"]不存在！；");
							continue;
						}
						Map<String,String> sysCodeSchemaTableMinganMap = new HashMap<String,String>();//字段名，涉敏类型

						logger.info("sysCode=:"+sysCode+"|schema=:"+schema+"|tableName=:"+tableName);
						//	sysCode=:COR|schema=:/data/file/NOWACCDTA/|tableName=:AFPF70.txt

						//sysCodeSchemaTableMinganMap = fileSchemaTableColMap(sysCode,schema,tableName);
						sysCodeSchemaTableMinganMap = schemaTableColMap(sysCode,schema,tableName);

						if(null==sysCodeSchemaTableMinganMap){//
							retMessage.append("元数据["+sysCode+"]表名["+schema+"."+tableName+"]列信息为空！；</br>");
							logger.error("元数据["+sysCode+"]表名["+schema+"."+tableName+"]列信息为空！；");
							continue;
						}

//					logger.info(">导数单中所有列>colAllMap==:"+colAllMap.toString());
					/*导数单中所有列>colAllMap==:{ACC^DDPTEST^HR_IP_ID_REA_REB^ID1=ACC^DDPTEST^HR_IP_ID_REA_REB^ID1^非涉敏表,
							ACC^DDPTEST^HR_IP_ID_REA_REB^IDNUM=ACC^DDPTEST^HR_IP_ID_REA_REB^IDNUM^非涉敏表,
							ACC^DDPTEST^HR_IP_ID_REA_REB^ID=ACC^DDPTEST^HR_IP_ID_REA_REB^ID^非涉敏表}*/

//					logger.info("元数据中所有的列sysCodeSchemaTableMinganMap=:"+sysCodeSchemaTableMinganMap.toString());
					/*元数据中所有的列sysCodeSchemaTableMinganMap=:{ACC^DDPTEST^HR_IP_ID_REA_REB^ID1=ID1^身份证规则c,
							ACC^DDPTEST^HR_IP_ID_REA_REB^IDNUM=IDNUM^null,
							ACC^DDPTEST^HR_IP_ID_REA_REB^ID=ID^身份证规则A}*/
						logger.info("colAllMap==:"+colAllMap.toString());
						for(Map.Entry<String,String> metaEntry:sysCodeSchemaTableMinganMap.entrySet()){
							String metaCol = metaEntry.getKey();
							String metaColValue = metaEntry.getValue();
							String metaMinganCol = metaColValue.split("\\^",-1)[0];
							String metaMinganValue = metaColValue.split("\\^",-1)[1];
							//logger.info(">>metaCol==:"+metaCol+"|"+metaColValue+"|metaMinganCol=:"+metaMinganCol+"|metaMinganValue=:"+metaMinganValue);
							String dsdCol = colAllMap.get(metaCol);
							if(
									(null == dsdCol  && (null!=metaMinganValue && !"NULL".equals(metaMinganValue.toUpperCase())  ))
									&& "N".equals(isDSDColRadio)
							){
								retMessage.append("元数据["+sysCode+"]表名["+schema+"."+tableName+"]字段["+metaMinganCol+"]涉敏["+metaMinganValue+"]导数单中未维护!如按导数单列导出请忽略此条异常;</br>");
								logger.error("元数据["+sysCode+"]表名["+schema+"."+tableName+"]字段["+metaMinganCol+"]涉敏["+metaMinganValue+"]导数单中未维护!;");
							}

						}

						//sysCodeSchemaTableMinganMap


						logger.info("tableColMap=:"+tableColMap.toString());
						List<String> colMap = tableColMap.get(sysCodeSchemaTable);
						if(null!=colMap){
//						logger.info("sysCodeSchemaTable=:"+sysCodeSchemaTable+"|colMap=:"+colMap.toString());
							//dsdMingStrs=:RPM^ETL_STORAGE^RPM_PROD^null^非涉敏表
							for(String sysCodeSchemaTablecol:colMap){
								String dsdMingStr = sysCodeSchemaTablecol;
//								logger.info("dsdMingStr=:"+dsdMingStr);
								//dsdMingStr  = ACC^DDPTEST^HR_IP_ID_REA_REB^null^非涉敏表
								sysCode=dsdMingStr.split("\\^",-1)[0];
								sysCode = sysCode.indexOf("-")>=1?sysCode.split("-")[0]:sysCode;
								schema=dsdMingStr.split("\\^",-1)[1];
								tableName=dsdMingStr.split("\\^",-1)[2];


								schema = FileUtils.getEndDir(schema);
								tableName = tableName.split("\\.",-1)[0];

								String colName = dsdMingStr.split("\\^",-1)[3];
								//dsdMingStr=:RPM^ETL_STORAGE^RPM_PROD^null^非涉敏表
								String[] dsdMingStrs = dsdMingStr.split("\\^",-1);
								if((null == dsdMingStrs[3] || "NULL".equals(dsdMingStrs[3].toUpperCase())) && "非涉敏表".equals(dsdMingStrs[4])){ //导数单中非涉敏表校验
									//sysCodeSchemaTableMinganMap = {ACC^DDPTEST^HR_IP_ID_REA_REB^ID1=null, ACC^DDPTEST^HR_IP_ID_REA_REB^IDNUM=身份证规则A}
									//		logger.info("dsdMingStrs=:"+dsdMingStr);
									for(Map.Entry<String,String> minganEntry:sysCodeSchemaTableMinganMap.entrySet()){
										String minGanStr = minganEntry.getValue();
										String etmaminGanStr = minGanStr.split("\\^",-1)[1];//元数据敏感类型
										String minGanCol = minganEntry.getKey();
										colName = minGanCol.split("\\^",-1)[3];
//									 logger.info("minGanStr=:"+minGanStr+"|etmaminGanStr=:"+etmaminGanStr+"|-->"+(null!=etmaminGanStr)+"|==>"+(!"NULL".equals(etmaminGanStr.toUpperCase())));
										if(null!=etmaminGanStr && !"NULL".equals(etmaminGanStr.toUpperCase())){
											retMessage.append("元数据["+sysCode+"]表名["+schema+"."+tableName+"]字段["+colName+"]涉敏["+etmaminGanStr+"]并非“非涉敏表”!;</br>");
											//			logger.error("元数据["+sysCode+"]表名["+schema+"."+tableName+"]字段["+colName+"]涉敏["+etmaminGanStr+"]并非“非涉敏表”!;");
										}

									}
									continue;
								}

								// sysCodeSchemaTablecol=:ACC^DDPTEST^HR_IP_ID_REA_REB^null
//							logger.info("sysCodeSchemaTableMinganMap=:"+sysCodeSchemaTableMinganMap.toString());
//							logger.info("sysCodeSchemaTablecol=:"+sysCodeSchemaTablecol);
								String etaMinganStr = (null==sysCodeSchemaTableMinganMap)?null:sysCodeSchemaTableMinganMap.get(sysCodeSchemaTablecol);
//							logger.info("sysCodeSchemaTablecol=:"+sysCodeSchemaTablecol+"|etaMinganStr=:"+etaMinganStr);
//							logger.info("sysCodeSchemaTablecol=:"+sysCodeSchemaTablecol+"|dsdMingStr=:"+dsdMingStr);
								//ACC^DDPTEST^HR_IP_ID_REA_REB^IDNUM^身份证规则A
								//String retCheckCol = checkCol(sysCodeSchemaTable,sysCodeSchemaTablecol,dsdMingStr,sysCodeSchemaTableMinganMap);
								//String retCheckCol = checkCol(sysCodeSchemaTable,sysCode+"^"+schema+"^"+tableName+"^"+colName,dsdMingStr,sysCodeSchemaTableMinganMap);


								String retCheckCol = fileCheckCol(sysCodeSchemaTable,sysCode+"^"+schema+"^"+tableName+"^"+colName,dsdMingStr,sysCodeSchemaTableMinganMap);

								if(null!=retCheckCol){
									retMessage.append(retCheckCol);
								}
								//	logger.info("sysCodeSchemaTableCol=:"+sysCodeSchemaTablecol+"|"+entry.getValue());
							}
						}else{
							retMessage.append("元数据["+sysCode+"]表名["+schema+"."+tableName+"]不存在！；</br>");
							logger.error("元数据["+sysCode+"]表名["+schema+"."+tableName+"]不存在！；");
							continue;
						}
					}
				}else{
					continue;
				}
			}
		}
		//retMessage.append("{"+key+"}的["+systemName+"]数据源为空！</br>");
		if(null != retMessage && retMessage.length()>=1){
			return retMessage.toString();
		}
		return null;
	}

	//dsdMingStr=:ACC^DDPTEST^HR_IP_ID_REA_REB^null^非涉敏表
	//{ACC^DDPTEST^HR_IP_ID_REA_REB^ID1=null, ACC^DDPTEST^HR_IP_ID_REA_REB^IDNUM=身份证规则A}
	private String checkCol(String sysCodeSchemaTable,String sysCodeSchemaTablecol,String dsdMingStr,Map<String,String> sysCodeSchemaTableMinganMap)throws Exception {
		StringBuffer retMessage = new StringBuffer("");
		String sysCode = sysCodeSchemaTable.split("\\^",-1)[0],schema = sysCodeSchemaTable.split("\\^",-1)[1],tableName=sysCodeSchemaTable.split("\\^",-1)[2];

	/*	schema = FileUtils.getEndDir(schema);
		tableName = tableName.split("\\.",-1)[0];*/

		//sysCode = sysCode.indexOf(-")>=1?sysCode.split("-")[0]:sysCode;
		//dsdMingStr=:ACC^DDPTEST^HR_IP_ID_REA_REB^null^非涉敏表
		//{ACC^DDPTEST^HR_IP_ID_REA_REB^ID1=null, ACC^DDPTEST^HR_IP_ID_REA_REB^IDNUM=身份证规则A}
//		logger.info("sysCodeSchemaTableMinganMap=:"+sysCodeSchemaTableMinganMap.toString()+"|sysCodeSchemaTablecol=:"+sysCodeSchemaTablecol);
		String etaMinganStr = sysCodeSchemaTableMinganMap.get(sysCodeSchemaTablecol);
		String dsdMingStr2 = dsdMingStr.split("\\^",-1)[4];
		// sysCodeSchemaTablecol =  ACC^DDPTEST^HR_IP_ID_REA_REB^IDNUM
		String col = sysCodeSchemaTablecol.split("\\^",-1)[3];

		//	logger.info("sysCodeSchemaTablecol=:"+sysCodeSchemaTablecol+"|etaMinganStr=:"+etaMinganStr+"|dsdMingStr2=:"+dsdMingStr2+"|col=:"+col);
		if(null!=etaMinganStr){
			//sysCodeSchemaTablecol=:COR^NOWACCDTA^XD80PF^XD8NAME|etaMinganStr=:XD8NAME^|dsdMingStr2=:组织机构名称|col=:XD8NAME
			String etaMinganStr1 = etaMinganStr.split("\\^",-1)[1];

			if(dsdMingStr2.equals("非涉敏表") && (null==etaMinganStr1 || "NULL".equals(etaMinganStr1.toUpperCase())) ){

			}else{
				if(!dsdMingStr2.equals(etaMinganStr1)  ){//涉敏类型不一致！

					retMessage.append("元数据["+sysCode+"]表名["+schema+"."+tableName+"]字段["+col+"]敏感类型不一致！导数单中:"+dsdMingStr2+"；元数据中:"+etaMinganStr1+"；</br>");
					logger.error("元数据["+sysCode+"]表名["+schema+"."+tableName+"]字段["+col+"]敏感类型不一致！导数单中:"+dsdMingStr2+"；元数据中:"+etaMinganStr1+"；");
					//	continue;
				}
			}




		}else{
			retMessage.append("元数据["+sysCode+"]表名["+schema+"."+tableName+"]字段["+col+"]不存在！；</br>");
			logger.error("元数据["+sysCode+"]表名["+schema+"."+tableName+"]字段["+col+"]不存在！；");
			//	continue;
		}


		if(null!=retMessage && retMessage.length()>=1){
			return retMessage.toString();
		}
		return null;
	}



	//dsdMingStr=:ACC^DDPTEST^HR_IP_ID_REA_REB^null^非涉敏表
	//{ACC^DDPTEST^HR_IP_ID_REA_REB^ID1=null, ACC^DDPTEST^HR_IP_ID_REA_REB^IDNUM=身份证规则A}
	private String fileCheckCol(String sysCodeSchemaTable,String sysCodeSchemaTablecol,String dsdMingStr,Map<String,String> sysCodeSchemaTableMinganMap)throws Exception {
		StringBuffer retMessage = new StringBuffer("");
		String sysCode = sysCodeSchemaTable.split("\\^",-1)[0],schema = sysCodeSchemaTable.split("\\^",-1)[1],tableName=sysCodeSchemaTable.split("\\^",-1)[2];

	/*	schema = FileUtils.getEndDir(schema);
		tableName = tableName.split("\\.",-1)[0];*/

		//sysCode = sysCode.indexOf(-")>=1?sysCode.split("-")[0]:sysCode;
		//dsdMingStr=:ACC^DDPTEST^HR_IP_ID_REA_REB^null^非涉敏表
		//{ACC^DDPTEST^HR_IP_ID_REA_REB^ID1=null, ACC^DDPTEST^HR_IP_ID_REA_REB^IDNUM=身份证规则A}
//		logger.info("sysCodeSchemaTableMinganMap=:"+sysCodeSchemaTableMinganMap.toString()+"|sysCodeSchemaTablecol=:"+sysCodeSchemaTablecol);
		String etaMinganStr = sysCodeSchemaTableMinganMap.get(sysCodeSchemaTablecol);
		String dsdMingStr2 = dsdMingStr.split("\\^",-1)[4];
		// sysCodeSchemaTablecol =  ACC^DDPTEST^HR_IP_ID_REA_REB^IDNUM
		String col = sysCodeSchemaTablecol.split("\\^",-1)[3];

		//	logger.info("sysCodeSchemaTablecol=:"+sysCodeSchemaTablecol+"|etaMinganStr=:"+etaMinganStr+"|dsdMingStr2=:"+dsdMingStr2+"|col=:"+col);
		if(null!=etaMinganStr){
			//sysCodeSchemaTablecol=:COR^NOWACCDTA^XD80PF^XD8NAME|etaMinganStr=:XD8NAME^|dsdMingStr2=:组织机构名称|col=:XD8NAME
			String etaMinganStr1 = etaMinganStr.split("\\^",-1)[1];

			if(dsdMingStr2.equals("非涉敏表") && (null==etaMinganStr1 || "NULL".equals(etaMinganStr1.toUpperCase())) ){

			}else{
				if(!dsdMingStr2.equals(etaMinganStr1)  ){//涉敏类型不一致！

					schema = FileUtils.getEndDir(schema);
					tableName = tableName.split("\\.",-1)[0];

					retMessage.append("元数据["+sysCode+"]表名["+schema+"."+tableName+"]字段["+col+"]敏感类型不一致！导数单中:"+dsdMingStr2+"；元数据中:"+etaMinganStr1+"；</br>");
					logger.error("元数据["+sysCode+"]表名["+schema+"."+tableName+"]字段["+col+"]敏感类型不一致！导数单中:"+dsdMingStr2+"；元数据中:"+etaMinganStr1+"；");
					//	continue;
				}
			}




		}else{
			schema = FileUtils.getEndDir(schema);
			tableName = tableName.split("\\.",-1)[0];
			retMessage.append("元数据["+sysCode+"]表名["+schema+"."+tableName+"]字段["+col+"]不存在！；</br>");
			logger.error("元数据["+sysCode+"]表名["+schema+"."+tableName+"]字段["+col+"]不存在！；");
			//	continue;
		}


		if(null!=retMessage && retMessage.length()>=1){
			return retMessage.toString();
		}
		return null;
	}
	/**
	 * 校验库名
	 * @param sysCode
	 * @param schema
	 * @return
	 */
	private boolean checkSchema(String sysCode,String schema) throws Exception{
		//select DISTINCT d.database_code,sys.system_code from t_push_databaselist_tmp d,t_push_systemlist_tmp sys where d.system_id = sys.system_id
		// and d.database_code='RAWDATA' and sys.system_code='BHA'

		List<PushColumnVo> schemaList = versionMapper.getSchema(schema,sysCode);

		if(null!=schemaList && schemaList.size()>=1){
			return true;
		}else{
			logger.error("sysCode=:"+sysCode+"|schema=:"+schema+"在t_push_databaselist_tmp，t_push_systemlist_tmp中不存在！");
			return false;
		}
	}


	/**
	 * 校验库名
	 * @param sysCode
	 * @param schema
	 * @return
	private boolean fileCheckSchema(String sysCode,String schema) throws Exception{
	//select DISTINCT d.database_code,sys.system_code from t_push_databaselist_tmp d,t_push_systemlist_tmp sys where d.system_id = sys.system_id
	// and d.database_code='RAWDATA' and sys.system_code='BHA'
	///data/file/NOWACCDTA/]
	schema = FileUtils.getEndDir(schema);
	//FileUtils.getEndFileName()
	List<PushColumnVo> schemaList = versionMapper.getSchema(schema,sysCode);

	if(null!=schemaList && schemaList.size()>=1){
	return true;
	}else{
	logger.error("sysCode=:"+sysCode+"|schema=:"+schema+"在t_push_databaselist_tmp，t_push_systemlist_tmp中不存在！");
	return false;
	}
	}*/

	/**
	 * 校验表名
	 * @param sysCode
	 * @param schema
	 * @param table
	 * @return
	 */
	private boolean checkSchemaTable(String sysCode,String schema,String table)throws Exception{
		/*select DISTINCT d.database_code,sys.system_code,tab.table_view_code from t_push_databaselist_tmp d,t_push_systemlist_tmp sys,t_push_tableviewlist_tmp tab
		where d.system_id = sys.system_id and d.database_id = tab.database_id
		and d.database_code='RAWDATA' and sys.system_code='BHA' and tab.table_view_code='SF_GROUPS'*/
		List<PushColumnVo> tableList = versionMapper.getSchemaTable(schema,sysCode,table);

		if(null!=tableList && tableList.size()>=1){
			return true;
		}else{
			logger.error("sysCode=:"+sysCode+"|schema=:"+schema+"|table=:"+table+"在t_push_databaselist_tmp，t_push_systemlist_tmp,t_push_tableviewlist_tmp中不存在！");
			return false;
		}
	}
	/*
	 *//**
	 * 校验表名
	 * @param sysCode
	 * @param schema
	 * @param table
	 * @return
	 *//*
	private boolean fileCheckSchemaTable(String sysCode,String schema,String table)throws Exception{
		*//*select DISTINCT d.database_code,sys.system_code,tab.table_view_code from t_push_databaselist_tmp d,t_push_systemlist_tmp sys,t_push_tableviewlist_tmp tab
		where d.system_id = sys.system_id and d.database_id = tab.database_id
		and d.database_code='RAWDATA' and sys.system_code='BHA' and tab.table_view_code='SF_GROUPS'*//*

		//元数据[COR]表名[/data/file/NOWACCDTA/.AFPF70.txt]不存在！；
		//tableName=:A_BAS_PROINFO.txt|schema=:/data/file/NOWACCDTA/|sysCode=:COR
		schema = FileUtils.getEndDir(schema);
		table = table.split("\\.",-1)[0];
		List<PushColumnVo> tableList = versionMapper.getSchemaTable(schema,sysCode,table);

		if(null!=tableList && tableList.size()>=1){
			return true;
		}else{
			logger.error("sysCode=:"+sysCode+"|schema=:"+schema+"|table=:"+table+"在t_push_databaselist_tmp，t_push_systemlist_tmp,t_push_tableviewlist_tmp中不存在！");
			return false;
		}
	}*/

	/**
	 *根据系统code，库名，表名获取涉敏类型
	 * @param sysCode
	 * @param schema
	 * @param table
	 * @return  列名，涉敏类型；
	 */
	private Map<String,String> schemaTableColMap(String sysCode,String schema,String table)throws Exception{
		Map<String,String> map = new HashMap<String,String>();//列名，涉敏类型；
		/**
		 * select DISTINCT d.database_code,sys.system_code,tab.table_view_code,col.column_code,col.desen_type from
		 * t_push_databaselist_tmp d,t_push_systemlist_tmp sys,t_push_tableviewlist_tmp tab,t_push_columnlist_tmp col
		 *  where d.system_id = sys.system_id and d.database_id = tab.database_id and tab.table_view_id = col.table_view_id
		 *  and d.database_code='RAWDATA' and sys.system_code='BHA' and tab.table_view_code='EVENTS'
		 */

		List<PushColumnVo> colList = versionMapper.getSchemaTableCol(schema,sysCode,table);
		if(null!=colList && colList.size()>=1){
			for(PushColumnVo pushColumnVo:colList){
				map.put(sysCode+"^"+schema+"^"+table+"^"+pushColumnVo.getColumnCode(),pushColumnVo.getColumnCode()+"^"+pushColumnVo.getDesenType());
			}

		}else{
			logger.error("sysCode=:"+sysCode+"|schema=:"+schema+"|table=:"+table+"在t_push_databaselist_tmp，t_push_systemlist_tmp,t_push_tableviewlist_tmp,t_push_columnlist_tmp中不存在！");
			return null;
		}

		return map;
	}


	/*	*//**
	 *根据系统code，库名，表名获取涉敏类型
	 * @param sysCode
	 * @param schema
	 * @param table
	 * @return  列名，涉敏类型；
	 *//*
	private Map<String,String> fileSchemaTableColMap(String sysCode,String schema,String table)throws Exception{
		Map<String,String> map = new HashMap<String,String>();//列名，涉敏类型；
		*//**
	 * select DISTINCT d.database_code,sys.system_code,tab.table_view_code,col.column_code,col.desen_type from
	 * t_push_databaselist_tmp d,t_push_systemlist_tmp sys,t_push_tableviewlist_tmp tab,t_push_columnlist_tmp col
	 *  where d.system_id = sys.system_id and d.database_id = tab.database_id and tab.table_view_id = col.table_view_id
	 *  and d.database_code='RAWDATA' and sys.system_code='BHA' and tab.table_view_code='EVENTS'
	 *//*

		schema = FileUtils.getEndDir(schema);
		table = table.split("\\.",-1)[0];

		List<PushColumnVo> colList = versionMapper.getSchemaTableCol(schema,sysCode,table);
		if(null!=colList && colList.size()>=1){
			for(PushColumnVo pushColumnVo:colList){
				map.put(sysCode+"^"+schema+"^"+table+"^"+pushColumnVo.getColumnCode(),pushColumnVo.getColumnCode()+"^"+pushColumnVo.getDesenType());
			}

		}else{
			logger.error("sysCode=:"+sysCode+"|schema=:"+schema+"|table=:"+table+"在t_push_databaselist_tmp，t_push_systemlist_tmp,t_push_tableviewlist_tmp,t_push_columnlist_tmp中不存在！");
			return null;
		}

		return map;
	}*/

	/**
	 * 总行进行分行的角色校验
	 */
	@Override
	public String checkRole(String dsdCode, String excelPath, String systemId) {
		logger.info("总行进行分行的角色校验, dsdCode:" + dsdCode +", path:" + excelPath + ", systemId:" + systemId);
		String roleMessage = checkRole(systemId);
		logger.info("角色校验: " + roleMessage);
		if(!"0000".equals(roleMessage)) {
			insertDsdMetaCheck(dsdCode, "", excelPath, "role", roleMessage);//校验类型 init初始化,role角色权限问题,online生产问题,meta元数据问题,other其他
		}
		return roleMessage;
	}

	/**
	 * 请求到总行校验角色
	 */
	private String checkRoleInHeadOrg(String dsdCode, String path, String systemId) {
		String url = headAddress() + "/autoTask/dsdCheck/checkRoleInHeadOrg.do?dsdCode=" +  dsdCode+ "&excelPath=" + path + "&systemId=" + systemId;
		JSONObject jsonData = HttpUtils.sendPost(url);
		if(jsonData != null) {
			return jsonData.getString("msg") + "";
		}
		return "";
	}

	/**
	 * 总行进行分行的元数据系统名称校验
	 */
	@Override
	public String metaSysNameCheck(String dsdCode, String name, String sysCode) {
		logger.info("总行校验元数据系统名称, dsdCode "+ dsdCode + ", name "+ name + ", sysCode = " + sysCode);
		String checkMsg = checkMetaSysName(sysCode);
		logger.info("元数据总行校验: "+ checkMsg);
		if(!"0000".equals(checkMsg)) {
			insertDsdMetaCheck(dsdCode, "", name, "meta", checkMsg);
		}
		return checkMsg;
	}

	/**
	 * 到总行校验元数据系统名称
	 */
	private String checkMetaSysNameInHeadOrg(String dsdCode, String name, String sysCode) {
		String url = headAddress() + "/autoTask/dsdCheck/checkMetaSysNameInHeadOrg.do?dsdCode=" + dsdCode + "&name=" + name + "&sysCode=" + sysCode;
		JSONObject jsonData = HttpUtils.sendPost(url);
		if(jsonData != null) {
			return jsonData.getString("msg") + "";
		}
		return "";
	}

	/**
	 *校验角色
	 * @param systemId
	 * @return
	 */
	private String checkRole(String systemId){
		OuRole record = new OuRole();
		//运维  ADM_YW; 开发 ADP_KF;
		String errorMessage = "";

		systemId = systemId.indexOf("-")>=1?systemId.split("-")[0]:systemId;

		record.setCode(systemId+"_YW");
		OuRole recordNew = ouRoleMapper.selectByRole(record);

		if(null == recordNew){
			errorMessage = systemId+"运维负责人角色不存在！";
		}else{
			if(null == recordNew.getCode() ) {
				errorMessage = systemId+"运维负责人不存在！";
			}else if(!recordNew.getCode().equals(systemId+"_YW")){
				errorMessage = systemId+"运维负责人不存在！";
			}else{

				OuRole recordNew2 = ouRoleMapper.selectUserByRole(record);
				if(null == recordNew2 ) {
					logger.error(systemId+"运维负责人员不存在！");
					errorMessage = systemId+"运维负责人员不存在！";
				}
			}

		}

		record.setCode(systemId+"_KF");
		recordNew = ouRoleMapper.selectByRole(record);
		if(null == recordNew){
			if("".equals(errorMessage)){
				errorMessage =systemId+"开发负责人不存在！";
			}else{
				errorMessage =errorMessage+";"+systemId+"开发负责人不存在！";
			}

		}else{
			if("".equals(errorMessage)){
				if(null == recordNew.getCode() ) {
					errorMessage =systemId+"开发负责人不存在！";
				}else if(!recordNew.getCode().equals(systemId+"_KF")){
					errorMessage =systemId+"开发负责人不存在！";
				}else{

					OuRole recordNew2 = ouRoleMapper.selectUserByRole(record);
					if(null == recordNew2 ) {
						logger.error(errorMessage+";"+systemId+"开发负责人员不存在！");
						errorMessage = errorMessage+";"+systemId+"开发负责人员不存在！";
					}
				}
			}else{
				if(null == recordNew.getCode() ) {
					errorMessage =errorMessage+";"+systemId+"开发负责人不存在！";
				}else if(!recordNew.getCode().equals(systemId+"_KF")){
					errorMessage =errorMessage+";"+systemId+"开发负责人不存在！";
				}else{

					OuRole recordNew2 = ouRoleMapper.selectUserByRole(record);
					if(null == recordNew2 ) {
						logger.error(errorMessage+";"+systemId+"开发负责人员不存在！");
						errorMessage = errorMessage+";"+systemId+"开发负责人员不存在！";
					}
				}
			}
		}
		if(!"".equals(errorMessage)){
			return errorMessage+"请联系系统管理员添加！";
		}else{
			return "0000";
		}

	}


	/**
	 *
	 * @param database
	 * @param owner
	 * @param list
	 * @return
	 */
	public static String checkOwner(String database,String owner,List<String> list){
		if(null != list && list.size()>=1){
			for(String owner1:list){

//				logger.info("database=:"+database+"|owner1="+owner1+"|owner=:"+owner);
				if("ORACLE".equals(database) ||"GREENPLUM".equals(database) || "CIRRODATA".equals(database)
						|| "AS400".equals(database) ||"TIDB".equals(database.toUpperCase()) || "SQLSERVER".equals(database)
						||"OBMYSQL".equals(database.toUpperCase()) || "OBORACLE".equals(database)	){
					//				logger.info("database=:"+database+"|owner1="+owner1+"|owner=:"+owner);
					if(owner1.equalsIgnoreCase(owner)){
//						logger.info("database=:"+database+"|owner1="+owner1+"|owner=:"+owner);
						return owner1;
					}
				}else{
					if(owner1.equalsIgnoreCase(owner)){
						return owner1;
					}
				}

			}

		}
		return null;
	}

	/**
	 *
	 * @param database
	 * @param
	 * @param
	 * @return
	 */
	public static String fileCheckOwner(String database,String colName,Map<String,String> headerColMap){
		if(null != headerColMap && headerColMap.size()>=1){

			/**
			 * headerColMap=:{NAME1=AF70SKACname4name5}|colName=:AF70SKAC
			 * header的字段名：AF70SKACname4name5
			 */
			logger.info("headerColMap=:"+headerColMap+"|colName=:"+colName);
			for(Map.Entry<String,String > tables:headerColMap.entrySet()) {
//				logger.info("header的字段名：" + tables.getValue());
				if(tables.getValue().equalsIgnoreCase(colName)){
//						logger.info("database=:"+database+"|owner1="+owner1+"|owner=:"+owner);
					return tables.getKey();
				}
			}



		}
		return null;
	}

	//@Override
	public String autoImportExceldsd(AutoDsdTask autoDsdTask,AutoDsdSourceTask autoDsdSourceTask,
									 Users user, MultipartFile uploadfile,String scan_name,String scanTaskId){
		String task_type = autoDsdTask.getTasktype();//FILE_TO_FILE  DB_TO_FILE
		String dsd_code = autoDsdTask.getDsdCode();//导数单编号
		String sys_code = autoDsdSourceTask.getSysCode();//系统编号
		String excelPath = autoDsdSourceTask.getExcelPath();
		uploadfile = FileUtils.getMultipartFile(excelPath);
		if(null == uploadfile){
			return -13+"&";
		}
		String realSysCode = getRealSysCode(sys_code);
		//北京银行导数单模板名称
		String DSDTEMPLATENAME = ParamUtil.getParamValue("DSDTEMPLATENAME");
		//北京银行导数单模板ID
		String DSDTEMPLATEID = ParamUtil.getParamValue("DSDTEMPLATEID");
		//String template_name ="北京银行模板";
		String template_name =DSDTEMPLATENAME;
		//String template_id="DDPTEMPLATEID";
		String template_id=DSDTEMPLATEID;
		//String name = uploadfile.getOriginalFilename();
		String name = uploadfile.getName();
		//String name = uploadfile.getOriginalFilename();
		if(!name.endsWith(".xls") && !name.endsWith(".xlsx")){
			return -13+"&";
		}
		Map<String, List<Map>> sheetMap = ExcelUtil.readAutoExceldsd(uploadfile);
		Set<String> keySet = sheetMap.keySet();
		String errorElementName = checkDsdAutoSecurityRuleIdByElementIdAndTemplateId2(realSysCode,user,uploadfile,false);
		if(null==errorElementName||!"".equals(errorElementName)){
			return errorElementName;
		}else{
			logger.info("敏感信息校验通过！");
		}

		try {
			Map<String,String> mapSheet = new HashMap<String,String>();//保存成功导入的sheet页
			//Map<String, List<Map>> sheetMap = ExcelUtil.readExcel(uploadfile);
			int error = 0;
			List<ScanElementVo> elementList= elementSearchDetailsMapper.getScanElementVoList(template_name);
			Map<String,String> elementMap = new HashMap<String,String>();
			Map<String,String> ruleMap = new HashMap<String,String>();
			if(null!=elementList && elementList.size()>=1){
				for(ScanElementVo vo:elementList){
					elementMap.put(vo.getEleName(),vo.getElementId());
					ruleMap.put(vo.getEleName(),vo.getRuleId());
				}
			}
			//		logger.info("elementMap=:"+elementMap.toString());
			//		logger.info("realSysCode=:"+realSysCode+"|ruleMap=:"+ruleMap.toString());
			StringBuffer retMessage = new StringBuffer("");
			for (String key : keySet) {
				//realSysCode=:SZ|key=:SZ_DMT
				logger.info("realSysCode=:"+realSysCode+"|key=:"+key);
				if(realSysCode.equals(key)){
					logger.info("校验["+key+"]开始！");
				}else{
					logger.info("realSysCode与key不一致，直接跳过！");
					continue;
				}
				Set<String> noExitOwner = new HashSet<String>();//不存在的库名
				Set<String> noExitTable = new HashSet<String>();//不存在的表名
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
				String sourceName = "", templateId = "",templateName = "",tabowner = "",owner = "",colName = "",dateName = "",tableName = "";
				String elementName ="",systemName = "";//系统英文名"
				int index = 0,num = 0;
				String userId = user.getUserId();
				Date date = new Date();
				//表信息+条件
				Map<String,String> tableMap = new LinkedHashMap<String,String>();
				//校验重复Set
				Set<String> ownerTableColSet = new HashSet<String>();
				int set_old_Size = 0;//old的set个数
				int set_new_Size = 0;//new的set个数
				int colLength = 1;
				boolean fileTag = false;
				for (Map map : list) {
					//系统英文名  	库名   	表名  	字段名	 涉敏类型   	数据日期
					systemName = (String) map.get("系统英文名");owner = (String) map.get("库名");

					owner = owner.trim();

					fileTag = owner.indexOf("/")>=0?true:false;//文件标识，库名包含/就是文件。
					tableName = (String) map.get("表名");colName = (String) map.get("字段名");
					elementName = (String) map.get("涉敏类型");dateName = (String) map.get("数据日期");
//					 logger.info("{"+key+"}系统英文名=:"+systemName+"|库名=:"+owner+"|表名=:"+tableName+"|字段名=:"+colName+"|涉敏类型=:"+elementName+"|数据日期=:"+dateName);
					tableMap.put(owner+"."+tableName, dateName);
					if(systemName != null && !"".equals(systemName) &&
							owner != null && !"".equals(owner) &&
							colName != null && !"".equals(colName) &&
							//   dateName != null && !"".equals(dateName) &&
							tableName != null && !"".equals(tableName) &&
							elementName != null && !"".equals(elementName)){
						//	logger.info("systemName=:"+systemName+"|owner=:"+owner+"|tableName=:"+tableName+"|colName=:"+colName+
						//			"|elementName=:"+elementName+"|dateName=:"+dateName);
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
							//if(!colsSet.contains(colName)){
								colsSet = colsMap.get(ownertable);
								colsSet.add(colName);
								colsMap.put(ownertable, colsSet);
							//}
						}else{
							colsSet = new HashSet<String>();
							colsSet.add(colName);
							colsMap.put(ownertable, colsSet);
						}
						String elementId = elementMap.get(elementName.trim());
						//---------------扫描结果-----start-----------------------------------------------------
						ScanResults scanResults = new ScanResults();
						//String securityRuleId = map2.get("securityRuleId");
						String securityRuleId = ruleMap.get(elementName.trim());
						String id = UUIDUtil.getUUID();
						scanResults.setScanResultsId(id); //扫描结果ID
						scanResults.setScanTaskId(scanTaskId); //扫描任务ID
						scanResults.setTableOwner(owner.trim()); //用户

						if(fileTag){
							if(owner.trim().endsWith("/")){
								scanResults.setTableName(owner.trim()+tableName); //表名
							}else{
								scanResults.setTableName(owner.trim()+"/"+tableName); //表名
							}
						}else{
							scanResults.setTableName(tableName); //表名
						}

						scanResults.setColumnName(colName.trim()); //列名
						scanResults.setElementName(elementName.trim()); //敏感信息
						scanResults.setSelectedAlgorithm(securityRuleId); //脱敏算法ID
						colLength++;
						scanResults.setSearchedCriteria(colLength);//列序号

						scanResults.setScanDate(date); //扫描日期
						set_old_Size = ownerTableColSet.size();
						ownerTableColSet.add(owner.trim()+"|"+tableName+"|"+colName.trim());
						set_new_Size = ownerTableColSet.size();

//			 			logger.error("set_old_Size=:"+set_old_Size+"|set_new_Size=:"+set_new_Size);
						if(set_old_Size == set_new_Size){
							logger.error(owner.trim()+"|"+tableName+"|"+colName.trim()+"字段重复！");
							String errorMessage = "库名"+owner.trim()+"|表名"+tableName+"|字段名"+colName.trim()+"重复";
							retMessage.append(errorMessage+"!</br>");
							return -15+"&"+errorMessage;
						}

						if(null == elementId){
							scanResults.setStatus(5); // 状态    5非敏感
							scanResults.setElementId("-1"); //敏感信息ID
						}else{
							scanResults.setStatus(3); // 状态     3敏感
							scanResults.setElementId(elementId); //敏感信息ID
						}

						scanResults.setScanWay(1+""); //扫描方式
						scanResults.setCreatedBy(userId); //创建的用户
						scanResults.setCreationDate(date); //创建时间
						scanResults.setMatchingType(1);

						if(!"null".equals(colName.trim())){
							listResults.add(scanResults);
						}
						//--------------扫描结果-----end-----------------------------------------------------------
					}else{
						logger.error("{"+key+"}"+"Excel数据为空！");
						clearData(mapSheet);
						return -11+"&"+key;
					}
					index++;
				}
				if(null != retMessage && retMessage.length()>=1){
					return -15+"&"+retMessage;
				}
				//--------------------扫描任务添加----start------------------------------------
				//根据源名称查询
				//SourceTargetDef sourceTargetDef = sourceTargetDefMapper.selectByPrimaryKey(systemName);
				//SourceTargetDef sourceTargetDef = sourceTargetDefMapper.selectBySystemIdAttribute2(systemName);
				SourceTargetDef sourceTargetDef = sourceTargetDefMapper.selectBySystemIdName(systemName);
				Connection conn = null;
				ConnectionBroker connectionBroker =new ConnectionBroker();
				if(sourceTargetDef != null){
					String sourceTargetId = sourceTargetDef.getSourceTargetId();
					sourceName = sourceTargetDef.getName();
					ScanTask scanTask = new ScanTask();

					if("FILE_TO_FILE".equals(task_type)){//文件到文件
						String mediaType = sourceTargetDef.getMediaType();//FILE  DB
						/**
						 *FILE_HEADER 文件方式：  Y:有头文件，N无头文件有列名，T无头文件无列名 Y生成header文件存放列名
						 *BUSINESS_TYPE 业务类型：源库：SOURCE；目标库：TARGET；其他OTHER',
						 */
						String FILE_HEADER = sourceTargetDef.getFileHeader();
						String BUSINESS_TYPE = sourceTargetDef.getBusinessType();
						if(!"SOURCE".equals(BUSINESS_TYPE)){
							logger.error("生产库{"+key+"}数据源名称【"+systemName+"】不是文件源</br>");
							retMessage.append("生产库{"+key+"}数据源名称【"+systemName+"】不是文件源</br>");
							continue;
							//return "系统{"+key+"}数据源名称【"+systemName+"】不是文件源</br>";
						}

						if(!"Y".equals(FILE_HEADER)){
							logger.error("生产库{"+key+"}数据源名称【"+systemName+"】文件方式不是有头文件</br>");
							retMessage.append("生产库{"+key+"}数据源名称【"+systemName+"】文件方式不是有头文件</br>");
							continue;
							//return "系统{"+key+"}数据源名称【"+systemName+"】文件方式不是有头文件</br>";
						}
						if(!owner.trim().equals(sourceTargetDef.getFilePath().trim())){
							logger.error("生产库{"+key+"}数据源名称【"+systemName+"】文件路径"+sourceTargetDef.getFilePath()+"与导数单路径"+owner+"不一致！</br>");
							retMessage.append("生产库{"+key+"}数据源名称【"+systemName+"】文件路径"+sourceTargetDef.getFilePath()+"与导数单路径"+owner+"不一致！</br>");
							continue;

							//return "系统{"+key+"}数据源名称【"+systemName+"】文件路径文件路径"+sourceTargetDef.getFilePath()+"与导数单路径"+owner+"不一致！</br>";
						}
						boolean isDir = FileUtils.isDirectory(owner);
						if(!isDir){
							logger.error("生产库{"+key+"}数据源名称【"+systemName+"】"+owner+"目录不存在！</br>");
							retMessage.append("生产库{"+key+"}数据源名称【"+systemName+"】"+owner+"目录不存在！</br>");
							continue;
							//return "系统{"+key+"}数据源名称【"+systemName+"】"+owner+"目录不存在！</br>";
						}
					}else{

						try {
							conn = connectionBroker.makeConnection(sourceTargetDef, "");
						} catch (Exception e) {
							logger.error(" 数据库连接异常!"+e.getMessage());
							retMessage.append(" 数据库连接异常!"+e.getMessage()+"</br>");
							clearData(mapSheet);
							continue;
							///return -2+"&"+e.getMessage();
						}
					}


					//Connection con = connectionBroker.makeConnection(sourceTargetId, null);
					scanTask.setScanTaskId(scanTaskId);
					SimpleDateFormat sdf = new SimpleDateFormat("yyyyMMddHHmm");
					String ly_time = sdf.format(new java.util.Date());
					//scanTask.setScanTaskName(systemName+"_"+ly_time);
					scanTask.setScanTaskName(scan_name);scanTask.setSourceTargetId(sourceTargetId);
					scanTask.setTemplateId(template_id);scanTask.setConfigWay(2);scanTask.setScanWay(1);
					scanTask.setCreationDate(new Date());scanTask.setCreatedBy(user.getUserId());scanTask.setStatus(0);
					scanTask.setScanNo(connectionBroker.getSequence("HD_SCAN_TASK", 0)+"");
					Helper helper=new Helper();
					List<String> owner_list = null;
					if("FILE_TO_FILE".equals(task_type)) {//文件到文件
					}else{
						owner_list = helper.getOwners(sourceTargetId,conn);//所有表用户
					}


					//scanTask.setTabowners(tabowner.substring(0, tabowner.lastIndexOf(",")));
					StringBuffer realOwnerStr = new StringBuffer();
					try {
						//校验表用户
						String[] tabowners = tabowner.split(",");

						logger.info("{"+key+"]开始校验库名");
						if("FILE_TO_FILE".equals(task_type)){//文件到文件
							logger.info("文件到文件！");
						}else{
							for(int i=0;i<tabowners.length;i++){
								String owner1 = tabowners[i];
								String realOwner = checkOwner(sourceTargetDef.getDataBase(), owner1, owner_list);
								if(null == realOwner){
									logger.error("生产库{"+key+"}库名["+owner1+"]不存在！");
									noExitOwner.add(owner1);
									retMessage.append("生产库{"+key+"}库名["+owner1+"]不存在！</br>");
								}else{
									owner1 = realOwner;
									realOwnerStr.append(realOwner).append(",");
								}
							}
						}

						logger.info("realOwnerStr==:"+realOwnerStr);
						if(null!=realOwnerStr&&realOwnerStr.length()>=1){
							scanTask.setTabowners(realOwnerStr.substring(0,realOwnerStr.length()-1));
						}else{
							scanTask.setTabowners(tabowner.substring(0, tabowner.lastIndexOf(",")));
						}

						logger.info("{"+key+"]开始校验表名");
						//校验表名
						List<ScanTaskTables> scanTaskTables = new ArrayList<ScanTaskTables>();//装入要扫描的表信息
						//-----表用户，表名，列名校验-----start-----
						for(Map.Entry<String,String > tables:tableMap.entrySet()){
							logger.info("导入的表："+tables.getKey());
							String tableOwner = tables.getKey().split("\\.")[0];
							String tableName1 = "";


							if("FILE_TO_FILE".equals(task_type)) {//文件到文件
								logger.info("文件到文件！"+tables.getKey());
								tableName1 = tableOwner+tables.getKey().split("\\.")[1]+"."+tables.getKey().split("\\.")[2];
							}else{
								tableName1 = tables.getKey().split("\\.")[1];
							}

							String dateName1 = tables.getValue();
							if("FILE_TO_FILE".equals(task_type)) {//文件到文件
								logger.info("文件到文件！");
							}else{
								if(noExitOwner.contains(tableOwner)){
									logger.info("生产库{"+key+"}"+"库名["+tableOwner+"]都不存在！表名["+tableName1+"]直接跳过！");
									continue;
								}
							}
							//不区分大小写
							List<String> colsByOwnerAndTable = null;
							if("FILE_TO_FILE".equals(task_type)) {//文件到文件



							}else{
								colsByOwnerAndTable = helper.getColsByOwnerTabName(sourceTargetId,conn, tableOwner, tableName1);
							}

							if( !"FILE_TO_FILE".equals(task_type) && (null == colsByOwnerAndTable || colsByOwnerAndTable.size()<=0) ){
								logger.error("生产库{"+key+"}"+"表名["+tables.getKey()+"]不存在！");
								noExitTable.add(tables.getKey());
								retMessage.append("生产库{"+key+"}"+"表名["+tables.getKey()+"]不存在！</br>");
								//return -10+"&["+tables.getKey()+"]";
							}else{

								if("FILE_TO_FILE".equals(task_type)) {//文件到文件
									logger.info("文件到文件！");
								}else{
									//校验子集条件
									RetMessage retMessage1 = helper.checkdateName(sourceTargetId,conn, tableOwner, tableName1,dateName1);

									if(null != retMessage1 && "9999".equals(retMessage1.getRetCode())){
										retMessage.append("{"+key+"}"+"表名["+tables.getKey()+"]请核对“数据日期”列sql:"+dateName1+"，错误信息如下："+retMessage1.getRetMessage()+"</br>");
									}
								}

							}
							//校验列名
							String ownertable = tableOwner.trim()+"&"+tableName1;
							if("FILE_TO_FILE".equals(task_type)){//文件到文件
								logger.info("文件到文件！");
							}else{
								if(noExitTable.contains(tableOwner.trim()+"."+tableName1)){
									logger.info("{"+key+"}"+"表名["+tableOwner.trim()+"."+tableName1+"]都不存在！列名校验直接跳过！");
									continue;
								}
							}

							colsSet = colsMap.get(ownertable);
							logger.info("{"+key+"]开始校验列名");
							if("FILE_TO_FILE".equals(task_type)) {//文件到文件
								logger.info("文件到文件！");
							}else{
								for(String col:colsSet){
									String realCol = checkOwner(sourceTargetDef.getDataBase(), col, colsByOwnerAndTable);
									if(null == realCol && 	!"null".equals(col.trim())){
										//if(!colsByOwnerAndTable.contains(col)&& 	!"null".equals(col.trim())){
										logger.error("生产库{"+key+"}"+"表名["+tables.getKey()+"]的列名"+col+"不存在！");
										retMessage.append("生产库{"+key+"}"+"表名["+tables.getKey()+"]的列名"+col+"不存在！</br>");
										// return -7+"&["+tables.getKey()+"]表的"+col;
									}else{
									}
								}
							}

							ScanTaskTables scanTaskTable = new ScanTaskTables();
							scanTaskTable.setId(UUIDUtil.getUUID()); scanTaskTable.setScanTaskId(scanTaskId);
							scanTaskTable.setTabowner(tableOwner); scanTaskTable.setTablename(tableName1);
							scanTaskTable.setDescription(tables.getValue());
							scanTaskTables.add(scanTaskTable);
						}
						if(null != retMessage && retMessage.length()>=1){
							return -15+"&"+retMessage;
						}
						//------表用户，表名，列名校验----end-----
						try{
							scanTaskMapper.insertSelective(scanTask);
							logger.info("扫描任务添加成功！scanTask.getScanTaskId()=："+scanTask.getScanTaskId());
						}catch(Exception e){
							logger.error("该任务["+scanTask.getScanTaskName()+"]已存在如需添加，请先删除！scanTask.getScanTaskId()="+scanTask.getScanTaskId());
							return "该任务["+scanTask.getScanTaskName()+"]已存在如需添加，请先删除！";
						}
						//-----导入的表-----start-----
						scanTaskTablesMapper.insertTableOwnersdsd(scanTaskTables);
						//------导入的表----end-----
						if(null != listResults && listResults.size()>=1){
							//说明有敏感字段。
							try{
								num =scanResultsMapper.batchAddScanResults(listResults);
							}catch(Exception e){
								return -15+"&"+e.getMessage();
							}
							if(num>0){
								mapSheet.put(key, scanTaskId);
								ScanTask updateScanTask = new ScanTask();
								updateScanTask.setScanTaskId(scanTaskId); updateScanTask.setStatus(3);
								updateScanTask.setAttribute1("3");//1按用户；2按表；3按导入
								updateScanTask.setStartDate(new Date()); updateScanTask.setEndDate(new Date());
								updateScanTask.setLastUpdateDate(new Date());
								scanTaskMapper.updateByPrimaryKeySelective(updateScanTask);
							}
						}else{
							//说明无敏感字段。
							mapSheet.put(key, scanTaskId);
							ScanTask updateScanTask = new ScanTask();
							updateScanTask.setScanTaskId(scanTaskId); updateScanTask.setStatus(3);
							updateScanTask.setAttribute1("3");//1按用户；2按表；3按导入
							updateScanTask.setStartDate(new Date()); updateScanTask.setEndDate(new Date());
							updateScanTask.setLastUpdateDate(new Date());
							scanTaskMapper.updateByPrimaryKeySelective(updateScanTask);
						}
					}catch(Exception e){
						e.printStackTrace();
						logger.error("{"+key+"}"+e.getMessage());
						retMessage.append("{"+key+"}异常"+e.getMessage()+"</br>");
					}finally{
						try {
							if(conn != null)
								conn.close();
						} catch (Exception e2) {
							e2.printStackTrace();
						}
					}
				}else{
					logger.error("{"+key+"}数据源为空！");
					retMessage.append("{"+key+"}数据源为空！</br>");
				}
				//---------------扫描任务添加----end-----------------------------------------
				logger.info("校验["+key+"]结束！");
				break;
			}
			if(null != retMessage && retMessage.length()>=1){
				return -15+"&"+retMessage;
			}
			return 1+"&";
		} catch (Exception e) {
			e.printStackTrace();
			return 0+"&";
		}finally{
			/*try {
				if(conn != null)
				   conn.close();
			} catch (Exception e2) {
				e2.printStackTrace();
			}*/
		}
	}
	/**
	 * 返回真实的系统编号，最后一位是数字就截取掉！
	 * @param sysCode
	 * @return
	 */
	private static String getRealSysCode(String sysCode){
		if(null !=sysCode && !sysCode.trim().equals("")){
			//String endStr =sysCode.substring(sysCode.length()-1,sysCode.length());
			//String endStr2 =sysCode.substring(sysCode.length()-2,sysCode.length());
			//System.out.println(">>endStr==:"+endStr+"===>"+endStr.matches("^[0-9]*$"));
			//System.out.println(">>endStr2==:"+endStr2+"===>"+endStr2.matches("^[0-9]*$"));
			/*if(endStr.matches("^[0-9]*$")){
				 if(endStr2.matches("^[0-9]*$")){
					 return sysCode.substring(0,sysCode.length()-2);
				 }else{
					 return sysCode.substring(0,sysCode.length()-1);
				 }
			}
			{"sysCode":"TESTA_1_1","fileSuffix":".txt","filePath":"/data/2024012504/TESTA_1_1/","fileSeparator":"0x02","attribute1":"","threadCount":"1","excelPath":"/home/flow_data/202401/20240125170314.xls","fileCharset":"UTF-8","sourceName":"TESTA","attribute2":"870"}
			SZ_DMT_1_1

			*/
			int tag =sysCode.indexOf("_");
			String endStr2 =sysCode.substring(sysCode.length()-2,sysCode.length());
			if(tag>=0){
				String[] sysCodeStrs = sysCode.split("_");
				int strLength = sysCodeStrs.length ;
			//	System.out.println("strLength=:"+strLength);
				if(3==strLength){
					return sysCode.substring(0,tag);
				}else if(4==strLength){
					return sysCodeStrs[0]+"_"+sysCodeStrs[1];
				}else{
					return sysCode.substring(0,tag);
				}

			}else{
				return sysCode;
			}

		}else{
			return sysCode;
		}

	}
	/**导数单
	 * 读取MultipartFile内容
	 * 获取模板名称，敏感信息
	 * 校验二者二元库中是否存在
	 * @param uploadfile
	 * @return
	 */
	@SuppressWarnings("rawtypes")
	private String checkDsdAutoSecurityRuleIdByElementIdAndTemplateId(Users user,MultipartFile uploadfile,boolean checkTag){
		StringBuilder errorElementName = new StringBuilder();
		String systemName = "",owner = "",tableName ="",colName = "",elementName = "",dateName = "";
		List<ScanElementVo> elementList= elementSearchDetailsMapper.getScanElementVoList("北京银行模板");
		Map<String,String> elementMap = new HashMap<String,String>();
		Map<String,String> ruleMap = new HashMap<String,String>();
		if(null!=elementList && elementList.size()>=1){
			for(ScanElementVo vo:elementList){
				elementMap.put(vo.getEleName(),vo.getElementId());
				ruleMap.put(vo.getEleName(),vo.getRuleId());
			}
		}
		logger.info("elementMap=:"+elementMap.toString());
		logger.info("ruleMap=:"+ruleMap.toString());
		StringBuffer ruleError = new StringBuffer();
		try {
			Map<String, List<Map>> sheetMap = ExcelUtil.readAutoExceldsd(uploadfile);
			//获取sheet页 (一个sheet页对应一个同一个源的数据)
			Set<String> keySet = sheetMap.keySet();
			//系统英文名	  库名	表名  	字段名	涉敏类型	  数据日期
			int i=0;
			for (String key : keySet) {
				errorElementName= new StringBuilder("");
				i++;
				String sourceId="";
				if(null!=sheetMap.get(key) && sheetMap.get(key).size()>=1){
					try{
						sourceId = (String) sheetMap.get(key).get(0).get("系统英文名");
					}catch(Exception e){
						return "{"+key+"}导入失败！系统英文名不存在 ，请联系脱敏平台管理员授权！";
					}

				}else{
					return "{"+key+"}导入失败！["+key+"]不存在 ，请联系脱敏平台管理员授权！";
				}
				logger.info("校验标识==："+checkTag);
				//获取sheet页数据
				if(!checkTag){//非校验时，真实导入时才校验源的使用权限  .导入时
					SourceTargetDef sourceTargetDef = sourceTargetDefMapper.selectBySystemIdName(sourceId);
					if(null==sourceTargetDef){
						return "{"+key+"}导入失败！数据源["+sourceId+"]不存在 ，请联系脱敏平台管理员授权！";
					}

					List<SourceUser>  lists = sourceUserMapper.querySourceUserBySourceTargetIdAndUserId(sourceTargetDef.getSourceTargetId(), user.getUserId());
					if(null== lists || lists.size()<=0){
						return "{"+key+"}导入失败！您无源["+key+"]访问权限 ，请联系脱敏平台管理员授权！";
						//	break;
					}

					String roleMessage = checkRole(key);
					if(null!=roleMessage && !"0000".equals(roleMessage)){
						return "{"+key+"}导入失败！"+roleMessage;
					}
				}
				List<Map> list = sheetMap.get(key);
				//循环遍历list获取每一行数据
				String templateId = "",templateName = "";
				int index = 0;
				for (Map map : list) {
					index++;
					elementName = (String) map.get("涉敏类型");
					if(elementName != null && !"".equals(elementName)){//涉敏类型涉敏类型不能为空！
						String elementId = elementMap.get(elementName.trim());
						if((elementId == null || "".equals(elementId)  )
								&& !"null".equals(elementName.trim())
								&& !"非涉敏表".equals(elementName.trim())
						){
							//errorElementName.append("sheet '").append(key).append("' 中第 ").append(index+1).append(" 行敏感信息  '").append(elementName).append("' 模板中不存在;");
							errorElementName.append("'").append(index+1).append(" 行  '").append(elementName).append(";");
							logger.error(elementName+"敏感信息不存在！");
						}else{
							logger.info(elementName+"|"+elementId+"|==:"+((elementId == null || "".equals(elementId)  )
									&& !"null".equals(elementName.trim())
									&& !"非涉敏表".equals(elementName.trim())	));
						}
					}else{
						errorElementName.append("'").append(index+1).append(" 行  '").append("敏感信息为空！").append(";");
						logger.error(elementName+"敏感信息不存在！");
					}
				}
				if(!checkTag){//非校验时，导入时
					break;
				}
				if(null!=errorElementName && errorElementName.length()>=1){
					errorElementName.insert(0,"第");
					errorElementName.append("敏感信息不存在！</br>");
					ruleError.append("{"+key+"}").append(errorElementName);
				}
			}
		}catch(Exception e){
			e.printStackTrace();
		}
		if(!checkTag){
			if(null!=errorElementName && errorElementName.length()>=1){
				errorElementName.insert(0,"第");
				errorElementName.append("敏感信息不存在！");
			}
			return errorElementName.toString();
		}else{
			return ruleError.toString();
		}
	}

	private String checkDsdAutoSecurityRuleIdByElementIdAndTemplateId2(String realSysCode,Users user,MultipartFile uploadfile,boolean checkTag){
		StringBuilder errorElementName = new StringBuilder();
		String systemName = "";
		String owner = "";
		String tableName ="";
		String colName = "";
		String  elementName = "";
		String dateName = "";
		List<ScanElementVo> elementList= elementSearchDetailsMapper.getScanElementVoList("北京银行模板");
		Map<String,String> elementMap = new HashMap<String,String>();
		Map<String,String> ruleMap = new HashMap<String,String>();
		if(null!=elementList && elementList.size()>=1){
			for(ScanElementVo vo:elementList){
				elementMap.put(vo.getEleName(),vo.getElementId());
				ruleMap.put(vo.getEleName(),vo.getRuleId());
			}
		}
//		logger.info("elementMap=:"+elementMap.toString());
//		logger.info("ruleMap=:"+ruleMap.toString());
		StringBuffer ruleError = new StringBuffer();
		try {
			Map<String, List<Map>> sheetMap = ExcelUtil.readAutoExceldsd(uploadfile);
			//获取sheet页 (一个sheet页对应一个同一个源的数据)
			Set<String> keySet = sheetMap.keySet();
			//系统英文名	  库名	表名  	字段名	涉敏类型	  数据日期
			int i=0;

			for (String key : keySet) {
				if(realSysCode.equals(key)){
					logger.info("校验["+key+"]开始！");
				}else{
					continue;
				}
				errorElementName= new StringBuilder("");
				i++;
				String sourceId="";
				if(null!=sheetMap.get(key) && sheetMap.get(key).size()>=1){
					try{
						sourceId = (String) sheetMap.get(key).get(0).get("系统英文名");
					}catch(Exception e){
						return "{"+key+"}导入失败！系统英文名不存在 ，请联系脱敏平台管理员授权！";
					}

				}else{
					return "{"+key+"}导入失败！["+key+"]不存在 ，请联系脱敏平台管理员授权！";
				}

				logger.info("校验标识==："+checkTag);
				//获取sheet页数据
				if(!checkTag){//非校验时，真实导入时才校验源的使用权限  .导入时
					SourceTargetDef sourceTargetDef = sourceTargetDefMapper.selectBySystemIdName(sourceId);
					if(null==sourceTargetDef){
						return "{"+key+"}导入失败！数据源["+sourceId+"]不存在 ，请联系脱敏平台管理员授权！";
					}

					List<SourceUser>  lists = sourceUserMapper.querySourceUserBySourceTargetIdAndUserId(sourceTargetDef.getSourceTargetId(), user.getUserId());
					if(null== lists || lists.size()<=0){
						return "{"+key+"}导入失败！您无源["+key+"]访问权限 ，请联系脱敏平台管理员授权！";
						//	break;
					}

					/*String roleMessage = checkRole(key);
					if(null!=roleMessage && !"0000".equals(roleMessage)){
						return "{"+key+"}导入失败！"+roleMessage;
					}*/
				}


				List<Map> list = sheetMap.get(key);
				//循环遍历list获取每一行数据
				String templateId = "";
				String templateName = "";
				int index = 0;
				for (Map map : list) {
					index++;

					//systemName = (String) map.get("系统英文名");
					// owner = (String) map.get("库名");
					// tableName = (String) map.get("表名");
					// colName = (String) map.get("字段名");
					elementName = (String) map.get("涉敏类型");
					// dateName = (String) map.get("数据日期");

					//	if(systemName != null && !"".equals(systemName) &&owner != null &&
					//			!"".equals(owner) && tableName != null && !"".equals(tableName) &&
					//			colName != null && !"".equals(colName) &&elementName != null &&
					//			!"".equals(elementName) &&dateName != null && !"".equals(dateName)){
					if(elementName != null && !"".equals(elementName)){//涉敏类型涉敏类型不能为空！
						String elementId = elementMap.get(elementName.trim());
						if((elementId == null || "".equals(elementId)  )
								&& !"null".equals(elementName.trim())
								&& !"非涉敏表".equals(elementName.trim())
						){
							//errorElementName.append("sheet '").append(key).append("' 中第 ").append(index+1).append(" 行敏感信息  '").append(elementName).append("' 模板中不存在;");
							errorElementName.append("'").append(index+1).append(" 行  '").append(elementName).append(";");
							logger.error(elementName+"敏感信息不存在！");
						}else{
//							logger.info(elementName+"|"+elementId+"|==:"+((elementId == null || "".equals(elementId)  )
//									&& !"null".equals(elementName.trim())
//									&& !"非涉敏表".equals(elementName.trim())	));
						}
					}else{
						errorElementName.append("'").append(index+1).append(" 行  '").append("敏感信息为空！").append(";");
						logger.error(elementName+"敏感信息不存在！");
					}
				}
				if(!checkTag){//非校验时，导入时
					break;
				}
				if(null!=errorElementName && errorElementName.length()>=1){
					errorElementName.insert(0,"第");
					errorElementName.append("敏感信息不存在！</br>");
					ruleError.append("{"+key+"}").append(errorElementName);
				}


			}

		}catch(Exception e){
			e.printStackTrace();
		}

		if(!checkTag){
			if(null!=errorElementName && errorElementName.length()>=1){
				errorElementName.insert(0,"第");
				errorElementName.append("敏感信息不存在！");
			}
			return errorElementName.toString();
		}else{
			return ruleError.toString();
		}


	}





	/*
	 * yw
	 * 导入数据湖敏感信息
	 */
	@SuppressWarnings("rawtypes")
	@Override
	public String importSJHExceldsd(Users user, MultipartFile uploadfile) {
		//北京银行导数单模板名称
		String DSDTEMPLATENAME = ParamUtil.getParamValue("DSDTEMPLATENAME");
		//北京银行导数单模板ID
		String DSDTEMPLATEID = ParamUtil.getParamValue("DSDTEMPLATEID");
		//数据湖库文件脱敏源名称
		String SJH_FILE_SOURCE_NAME = ParamUtil.getParamValue("SJH_FILE_SOURCE_NAME");
		SourceTargetDef sourceDef = sourceTargetDefMapper.selectSourceByName(SJH_FILE_SOURCE_NAME);
		//String template_name ="北京银行模板";
		String template_name =DSDTEMPLATENAME;
		//String template_id="DDPTEMPLATEID";
		String template_id=DSDTEMPLATEID;
		String name = uploadfile.getOriginalFilename();
		if(!name.endsWith(".xls") && !name.endsWith(".xlsx")){
			return -13+"&";
		}
		Map<String, List<Map>> sheetMap = ExcelUtil.readExceldsd(uploadfile);
		Set<String> keySet = sheetMap.keySet();
		try {
			Map<String,String> mapSheet = new HashMap<String,String>();//保存成功导入的sheet页
			//Map<String, List<Map>> sheetMap = ExcelUtil.readExcel(uploadfile);
			int error = 0;
			List<ScanElementVo> elementList= elementSearchDetailsMapper.getScanElementVoList(template_name);
			Map<String,String> elementMap = new HashMap<String,String>();
			Map<String,String> ruleMap = new HashMap<String,String>();
			if(null!=elementList && elementList.size()>=1){
				for(ScanElementVo vo:elementList){
					elementMap.put(vo.getEleName(),vo.getElementId());
					ruleMap.put(vo.getEleName(),vo.getRuleId());
				}
			}
			StringBuffer retMessage = new StringBuffer("");
			String CHECK_SJH_ELEMENT = ParamUtil.getParamValue("CHECK_SJH_ELEMENT");
			if(null!= CHECK_SJH_ELEMENT && ("Y").equals(CHECK_SJH_ELEMENT)){
				List<ScanTaskBean> scanTasks = scanTaskMapper.getAllScanTaskName();
				Map sjhTableMap = new  HashMap<String,String>();
				for(ScanTaskBean scanTaskBean:scanTasks){
					String scanTaskName = scanTaskBean.getScanTaskName();
					if(scanTaskName.indexOf("SJH_")==0){
						sjhTableMap.put(scanTaskName.substring(4,scanTaskName.length()),scanTaskName);
					}
				}
				String errorElementName = checkSJHDsdSecurityRuleIdByElementIdAndTemplateId(user,uploadfile,true,sjhTableMap,sourceDef);
				if(null==errorElementName||!"".equals(errorElementName)){
					//return errorElementName;
					retMessage.append(errorElementName);
					return errorElementName;
				}else{
					logger.info("敏感信息校验通过！");
				}
			}
			for (String key : keySet) {
				if(!"敏感信息".equals(key)){
					continue;
				}
				logger.info("校验["+key+"]开始！");
				Set<String> noExitOwner = new HashSet<String>();//不存在的库名
				Set<String> noExitTable = new HashSet<String>();//不存在的表名
				Map<String,Set<String>> tabsMap = new HashMap<String,Set<String>>(); //保存用户和表
				Set<String> tabsSet = null;
				Map<String,Set<String>> colsMap = new HashMap<String,Set<String>>(); //保存列
				Set<String> colsSet = null;
				//List<ScanResults> listResults = new ArrayList<ScanResults>();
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
				String colName = "";
				String userId = user.getUserId();
				Date date = new Date();
				//表信息  表名 ,  列信息敏感信息等。
				Map<String,Map<String,String>> tableElementMap = new HashMap<String,Map<String,String>>();
				Map<String,List> tableElementsMap = new HashMap<String,List>();
				String owner2 = "",tableName2,colName2,elementName2,elementTye,scandate2,status,scanType,scanrate2,shenheStatus;
				List colList = null;
				for (Map<String,String> map : list) {
					//系统英文名  	库名   	表名  	字段名	 涉敏类型   	数据日期
					//用户	表名	列名	敏感信息	敏感级别	敏感类别	扫描日期	状态	扫描方式	匹配率	审核状态
					owner2 = map.get("用户");tableName2 = map.get("表名");colName2 = map.get("列名");elementName2 = map.get("敏感信息");
					elementTye = map.get("敏感级别");scandate2 = map.get("扫描日期");status = map.get("状态");
					scanType = map.get("扫描方式");scanrate2 = map.get("匹配率");shenheStatus = map.get("审核状态");
					//logger.info("{" + key + "}用户=:" + owner2 + "|表名=:" + tableName2 + "|表名=:" + tableName + "|列名=:" + colName2 + "|敏感信息=:" + elementName2 + "|敏感级别=:" + elementTye
					//		+ "|扫描日期=:" + scandate2 + "|状态=:" + status + "|扫描方式=:" + scanType + "|匹配率=:" + scanrate2 + "|审核状态=:" + shenheStatus);
					if(null == tableElementsMap.get(tableName2)){
						colList = new ArrayList();
						colList.add(map);
					}else{
						colList = tableElementsMap.get(tableName2);
						colList.add(map);
//						logger.info(">tableName2=:"+tableName2+"|colList=:"+colList);
					}

					tableElementsMap.put(tableName2,colList);
					tableElementMap.put(tableName2, map);
				}
				for(Map.Entry<String,List> entry: tableElementsMap.entrySet()){
//						logger.info(">>>>>>=:"+entry.getKey()+"==:"+entry.getValue());
					List<Map<String,String>> aa = entry.getValue();
					//logger.info("{" + key + "}用户=:" + owner2 + "|表名=:" + tableName2 + "|表名=:" + tableName + "|列名=:" + colName2 + "|敏感信息=:" + elementName2 + "|敏感级别=:" + elementTye
					//		+ "|扫描日期=:" + scandate2 + "|状态=:" + status + "|扫描方式=:" + scanType + "|匹配率=:" + scanrate2 + "|审核状态=:" + shenheStatus);
					String tableNameNew = entry.getKey();
					logger.info("tableNameNew=:"+tableNameNew+"|FilePath=:"+sourceDef.getFilePath()+"|FileSuffix=:"+sourceDef.getFileSuffix());
					String tableNameTaskName = 	tableNameNew.replace(sourceDef.getFilePath(),"").replace(sourceDef.getFileSuffix(),"");
					tableNameTaskName = "SJH_"+tableNameTaskName;
					//	logger.info(tableNameTaskName+"更新扫描任务开始");
					ScanTask scanTask = scanTaskMapper.selectByScanTaskName(tableNameTaskName);
					if(null!= scanTask){
						logger.info(scanTask.getScanTaskName()+"更新扫描任务开始"+aa);
						//清空扫描结果
						//scanResultsMapper.deleteByTaskId(scanTask.getScanTaskId());
						for(Map<String,String> map1 :aa){
							owner2 = map1.get("用户");tableName2 = map1.get("表名");colName2 = map1.get("列名");elementName2 = map1.get("敏感信息");
							elementTye = map1.get("敏感级别");scandate2 = map1.get("扫描日期");status = map1.get("状态");
							scanType = map1.get("扫描方式");scanrate2 = map1.get("匹配率");shenheStatus = map1.get("审核状态");
							//---------------扫描结果-----start-----------------------------------------------------
							ScanResults scanResults = new ScanResults();

							scanResults.setScanTaskId(scanTask.getScanTaskId()); //扫描任务ID
							scanResults.setTableOwner(owner2.trim()); //用户
							scanResults.setTableName(tableName2); //表名
							scanResults.setColumnName(colName2.trim()); //列名

							ScanResults scanResultNew = scanResultsMapper.selectScanResultByScanResult(scanResults);
							if(null!=scanResultNew && !elementName2.equals(scanResultNew.getElementName())){
								scanResultsMapper.deleteByScanResult(scanResults);
							}

							String securityRuleId = ruleMap.get(elementName2.trim());
							String id = UUIDUtil.getUUID();
							scanResults.setScanResultsId(id); //扫描结果ID
							scanResults.setElementName(elementName2.trim()); //敏感信息
							scanResults.setSelectedAlgorithm(securityRuleId); //脱敏算法ID
							scanResults.setScanDate(date); //扫描日期
							String elementId = null;
							if(elementName2 != null && !"".equals(elementName2)) {//涉敏类型涉敏类型不能为空！
								elementId = elementMap.get(elementName2.trim());
							}
							if(null == elementId){
								scanResults.setStatus(5); // 状态    5非敏感
								scanResults.setElementId("-1"); //敏感信息ID
							}else{
								scanResults.setStatus(3); // 状态     3敏感
								scanResults.setElementId(elementId); //敏感信息ID
							}
							scanResults.setScanWay(1+""); //扫描方式
							scanResults.setCreatedBy(userId); //创建的用户
							scanResults.setCreationDate(date); //创建时间
							scanResults.setMatchingType(1);
							//if(!"null".equals(colName.trim())){
							//	listResults.add(scanResults);}
							if(null==scanResultNew || (null!=scanResultNew && !elementName2.equals(scanResultNew.getElementName()))) {
								scanResultsMapper.insertSelective(scanResults);
							}
							//--------------扫描结果-----end-----------------------------------------------------------
						}
						scanTask.setStartDate(new Date());
						scanTask.setEndDate(new Date());
						scanTaskMapper.updateByPrimaryKeySelective(scanTask);
						logger.info(scanTask.getScanTaskName()+"更新扫描任务结束");
					}else{
					}
//						logger.info("===================================================================");
				}
				if(true){
					logger.info("1&成功！");
					return "1&成功！";
				}
				if(null != retMessage && retMessage.length()>=1){
					return -15+"&"+retMessage;
				}
				break;
			}

			if(null != retMessage && retMessage.length()>=1){
				return -15+"&"+retMessage;
			}
			return 1+"&";
		} catch (Exception e) {
			e.printStackTrace();
			return 0+"&";
		}finally{
			/*try {
				if(conn != null)
				   conn.close();
			} catch (Exception e2) {
				e2.printStackTrace();
			}*/
		}
	}
	/**导数单
	 * 读取MultipartFile内容
	 * 获取模板名称，敏感信息
	 * 校验二者二元库中是否存在
	 * @param uploadfile
	 * @return
	 */
	@SuppressWarnings("rawtypes")
	private String checkSJHDsdSecurityRuleIdByElementIdAndTemplateId(Users user,MultipartFile uploadfile,boolean checkTag,Map<String,String> sjhTableMap,SourceTargetDef sourceDef){
		StringBuilder errorElementName = new StringBuilder();
		String systemName = "";
		String owner = "";
		String tableName ="";
		String colName = "";
		String  elementName = "";
		String dateName = "";
		List<ScanElementVo> elementList= elementSearchDetailsMapper.getScanElementVoList("北京银行模板");
		Map<String,String> elementMap = new HashMap<String,String>();
		Map<String,String> ruleMap = new HashMap<String,String>();
		if(null!=elementList && elementList.size()>=1){
			for(ScanElementVo vo:elementList){
				elementMap.put(vo.getEleName(),vo.getElementId());
				ruleMap.put(vo.getEleName(),vo.getRuleId());
			}
		}
		logger.info("elementMap=:"+elementMap.toString());
		logger.info("ruleMap=:"+ruleMap.toString());
		StringBuffer ruleError = new StringBuffer();
		try {
			Map<String, List<Map>> sheetMap = ExcelUtil.readExceldsd(uploadfile);
			//获取sheet页 (一个sheet页对应一个同一个源的数据)
			Set<String> keySet = sheetMap.keySet();
			//系统英文名	  库名	表名  	字段名	涉敏类型	  数据日期
			int i=0;

			for (String key : keySet) {

				if(!"敏感信息".equals(key)){
					continue;
				}
				errorElementName= new StringBuilder("");
				i++;
				String sourceId="";

				logger.info("校验标识==："+checkTag);
				//获取sheet页数据
				List<Map> list = sheetMap.get(key);
				//循环遍历list获取每一行数据
				String templateId = "";
				String templateName = "";
				int index = 0;
				String tableNameNew = "";
				String   fileSuffix = sourceDef.getFileSuffix();
				for (Map map : list) {
					index++;
					//systemName = (String) map.get("系统英文名");
					owner = (String) map.get("用户");
					tableName = (String) map.get("表名");
					// colName = (String) map.get("字段名");
					elementName = (String) map.get("敏感信息");
					tableNameNew = tableName.replace(owner,"").replace(fileSuffix,"");
					if(null== sjhTableMap.get(tableNameNew)){
						continue;
					}else{
						logger.info("tableNameNew=:"+tableNameNew+"|tableName=:"+tableName);
					}
					// dateName = (String) map.get("数据日期");
					//	if(systemName != null && !"".equals(systemName) &&owner != null &&
					//			!"".equals(owner) && tableName != null && !"".equals(tableName) &&
					//			colName != null && !"".equals(colName) &&elementName != null &&
					//			!"".equals(elementName) &&dateName != null && !"".equals(dateName)){
					if(elementName != null && !"".equals(elementName)){//涉敏类型涉敏类型不能为空！
						String elementId = elementMap.get(elementName.trim());
						if((elementId == null || "".equals(elementId)  )
								&& !"null".equals(elementName.trim())
								&& !"非涉敏表".equals(elementName.trim())
						){
							//errorElementName.append("sheet '").append(key).append("' 中第 ").append(index+1).append(" 行敏感信息  '").append(elementName).append("' 模板中不存在;");
							errorElementName.append("'").append(index+1).append(" 行  '").append(elementName).append(";");
							logger.error(elementName+"敏感信息不存在！");
						}else{
							logger.info(elementName+"|"+elementId+"|==:"+((elementId == null || "".equals(elementId)  )
									&& !"null".equals(elementName.trim())
									&& !"非涉敏表".equals(elementName.trim())	));
						}
					}else{
						errorElementName.append("'").append(index+1).append(" 行  '").append("敏感信息为空！").append(";");
						logger.error(elementName+"敏感信息不存在！");
					}
				}
				if(!checkTag){//非校验时，导入时
					break;
				}
				if(null!=errorElementName && errorElementName.length()>=1){
					errorElementName.insert(0,"第");
					errorElementName.append("敏感信息不存在！</br>");
					ruleError.append("{"+key+"}").append(errorElementName);
				}


			}

		}catch(Exception e){
			e.printStackTrace();
		}

		if(!checkTag){
			if(null!=errorElementName && errorElementName.length()>=1){
				errorElementName.insert(0,"第");
				errorElementName.append("敏感信息不存在！");
			}
			return errorElementName.toString();
		}else{
			return ruleError.toString();
		}


	}

	/**
	 * 校验系统名称
	 * @param sysCode
	 * @param
	 * @return
	 */
	private String checkMetaSysName(String sysCode){

		String metaSystemCode =  sysCode.indexOf("-")>=1?sysCode.split("-")[0]:sysCode;
		String sysName = "";
		if(sysCode.indexOf("-")>=1){
			sysName = sysCode.split("-")[1];
		}else{
			return "{"+sysCode+"}系统名称校验失败！sheet页需要添加系统中文名，例：ABC-系统名";
		}
		List<TPushSystemlistTmp> systemlistTmpList = systemlistTmpMapper.selectListBySystemCode(metaSystemCode);
		if(null!=systemlistTmpList && systemlistTmpList.size()>=1){
			String metaSysName  = systemlistTmpList.get(0).getSystemName();
			if(null!=sysName && null!=metaSysName && sysName.trim().equals(metaSysName)){
			}else{
				return "{"+sysCode+"}系统名称校验失败！元数据系统名："+metaSysName;
			}
		}else{
			return "{"+sysCode+"}系统名称校验失败！元数据系统名不存在！";
		}
		return "0000";
	}

	/**
	 * 扫描结果与元数据对比
	 * @param operate  操作
	 * @param user     用户信息
	 * @param scanTaskId 扫描任务id
	 * @param realPath
	 * @return
	 */
	public Map<String,Object> goCompareScanAndMeta(String operate,Users user,String scanTaskId,String realPath){
		Map<String,Object> retMap = new HashMap<String,Object>();
		logger.info("扫描结果与元数据对比任务开始：：scanTaskId:::"+scanTaskId+"||操作：：operate=："+operate);
		ScanTask scanTask = null;//任务信息
		SourceTargetDef sourceTargetDef =null;//源数据库信息信息
		scanTask = scanTaskMapper.selectByPrimaryKey(scanTaskId);
		if(null==scanTask){
			logger.error("retCode=9991;retMessage=任务信息获取为空！！");
			retMap.put("retCode","9991");
			retMap.put("retMessage","任务信息获取为空");
			return retMap;
		}
		logger.debug("扫描结果与元数据对比任务：源目标ID：scanTask.getSourceTargetId()=:"+scanTask.getSourceTargetId());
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
			logger.error("扫描结果与元数据对比任务失败retCode=9990；retMessage=介质类型为空media_type=：["+media_type+"]");
			retMap.put("retCode","9990");
			retMap.put("retMessage","扫描结果与元数据对比任务启动失败:介质类型为空");
			return retMap;
		}
		if(media_type.trim().equals("DB") && ( null==data_base || data_base.trim().equals("") )){
			logger.error("扫描结果与元数据对比任务失败retCode=9989；retMessage=数据库类型为空data_base=：["+data_base+"]");
			retMap.put("retCode","9989");
			retMap.put("retMessage","扫描结果与元数据对比任务启动失败");
			return retMap;
		}
		TaskMsg msg = new TaskMsg();
		try {
			msg =  CompareScanAndMetaTaskManager.startTask(scanTask, user, sourceTargetDef,realPath);
		} catch (Exception e1) {
			e1.printStackTrace();
		}
		if(!msg.isSuccess()){
			retMap.put("retCode", "8983");
			retMap.put("retMessage",msg.getMsg());
			return retMap;
		}
		logger.info("retCode=0000;retMessage=扫描结果与元数据对比任务启动成功");
		retMap.put("retCode","0000");
		retMap.put("retMessage","扫描结果与元数据对比任务启动成功");
		return 	retMap;
	}


	public JSONObject lookCompareStatus(String scanTaskId){
		JSONObject json = new JSONObject();
		Map<String,String> map = scanTaskMapper.lookCompareStatus(scanTaskId);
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


	@Override
	public int updateCompareScanStatusByScanTaskId(String scanTaskId, String status) {

		return scanTaskMapper.updateCompareScanStatusByScanTaskId(scanTaskId,status);
	}


	@Override
	public List<TPushSystemlistTmp> getSysAll() {

		return systemlistTmpMapper.selectSystemAll();
	}


	//对比扫描结果回显
	public List<CompareScanMetaResult> getCompareScanConfResult(String scanTaskId, ScanResultsBean scanResultsBean,String onSortColumn,String onOrderColumn) {
		List<CompareScanMetaResult> lists=null;
		//if("ALL".equals(sensitive)){
		lists = compareScanMetaResultMapper.selectByScanTaskId(scanTaskId);
		//	lists = scanResultsMapper.getScanConfResultSortByAll(scanTaskId,scanResultsBean,onSortColumn,onOrderColumn);
		/*}else{
			lists = scanResultsMapper.getScanConfResultSort(scanTaskId,scanResultsBean,onSortColumn,onOrderColumn);
		}*/
		return lists;
	}

	@SuppressWarnings("rawtypes")
	@Override
	public Map restartCompareTask(Users user, String scanTaskId,String realPath) {
		Map<String, Object> retMap = new HashMap<String, Object>();
		logger.info("扫描对比任务开始：：scanTaskId:::" + scanTaskId );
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
			logger.error("扫描对比任务失败retCode=9990；retMessage=介质类型为空media_type=：["
					+ media_type + "]");
			retMap.put("retCode", "9990");
			retMap.put("retMessage", "扫描对比任务启动失败:介质类型为空");
			return retMap;
		}
		if (media_type.trim().equals("DB")
				&& (null == data_base || data_base.trim().equals(""))) {
			logger.error("扫描对比任务失败retCode=9989；retMessage=数据库类型为空data_base=：["
					+ data_base + "]");
			retMap.put("retCode", "9989");
			retMap.put("retMessage", "扫描对比任务启动失败");
			return retMap;
		}
		@SuppressWarnings("unused")
		TaskMsg msg = new TaskMsg();
		try {
			msg = CompareScanAndMetaTaskManager.restartTask(scanTask, user, sourceTargetDef,realPath);
		} catch (Exception e1) {
			e1.printStackTrace();
		}
		logger.info("retCode=0000;retMessage=扫描对比任务启动成功");
		retMap.put("retCode", "0000");
		retMap.put("retMessage", "扫描对比任务启动成功");
		return retMap;
	}

	/**** @param dsdcode   导数单编号  @param jsjl     技术经理  @param dsdFilePath  导数单附件路径
	 * @param check_type    校验类型 init初始化,role角色权限问题,online生产问题,meta元数据问题,other其他
	 * @param dsdCheckInfo   校验信息*/
	private void insertDsdMetaCheck(String dsdcode,String jsjl,String dsdFilePath,String check_type,String dsdCheckInfo){



		///data/flow_data/202406/20240628171047.xlsx
		
		/*id varchar(64) COLLATE utf8_bin NOT NULL COMMENT '主键',
				dsdcode varchar(64) COLLATE utf8_bin NOT NULL COMMENT '导数单编号',
				jsjl varchar(64) COLLATE utf8_bin COMMENT '技术经理',
				dsdFilePath varchar(512) COLLATE utf8_bin COMMENT '导数单附件路径',
				check_type varchar(16) DEFAULT 'init' COLLATE utf8_bin COMMENT 'init初始化,role角色权限问题,online生产问题,meta元数据问题,other其他',
				dsdCheckInfo varchar(1024) COLLATE utf8_bin COMMENT '校验信息',*/
		if(!"".equals(dsdcode)){
			DsdMetaCheck check = new DsdMetaCheck();
			String uuid = UUIDUtil.getUUID();check.setId(uuid);check.setDsdcode(dsdcode);check.setJsjl(jsjl);check.setDsdfilepath(dsdFilePath);
			check.setCheckType(check_type);check.setCreationDate(new Date());check.setDsdcheckinfo(com.core.utils.StringUtils.getRetMessage(dsdCheckInfo,100));
			dsdMetaCheckMapper.insertSelective(check);
		}

	}

	private void insertDsdMetaCheckResult(String dsdcode,String jsjl,String dsdFilePath,String check_type,String dsdCheckInfo){
		DsdMetaCheck check = new DsdMetaCheck();
		String uuid = UUIDUtil.getUUID();check.setId(uuid);check.setDsdcode(dsdcode);check.setJsjl(jsjl);check.setDsdfilepath(dsdFilePath);
		check.setCheckType(check_type);check.setCreationDate(new Date());check.setDsdcheckinfo(com.core.utils.StringUtils.getRetMessage(dsdCheckInfo,100));
		dsdMetaCheckMapper.insertSelective(check);
		DsdMetaCheckResult res = new DsdMetaCheckResult();
		String res_uuid = UUIDUtil.getUUID();
		res.setId(res_uuid);res.setDsdMetaCheckId(uuid);
		String[] retMess = dsdCheckInfo.split("</br>");
		if(retMess.length>=1){
			for(String retMes:retMess){
				res = new DsdMetaCheckResult();res.setCreationDate(new Date());
				res.setId(UUIDUtil.getUUID());res.setDsdMetaCheckId(uuid);
				res.setAttribute1(com.core.utils.StringUtils.getRetMessage(retMes,110));
				dsdMetaCheckResultMapper.insertSelective(res);
			}
		}
		/*logger.error("元数据["+sysCode+"]库名["+schema+"]不存在！；");
		retMessage.append("元数据["+sysCode+"]表名["+schema+"."+tableName+"]不存在！；</br>");
		retMessage.append("元数据["+sysCode+"]表名["+schema+"."+tableName+"]列信息为空！；</br>");
		retMessage.append("元数据["+sysCode+"]表名["+schema+"."+tableName+"]字段["+metaMinganCol+"]涉敏["+metaMinganValue+"]导数单中未维护!如按导数单列导出请忽略此条异常;</br>");
		retMessage.append("元数据["+sysCode+"]表名["+schema+"."+tableName+"]字段["+colName+"]涉敏["+etmaminGanStr+"]并非“非涉敏表”!;</br>");
		retMessage.append("元数据["+sysCode+"]表名["+schema+"."+tableName+"]不存在！；</br>");
		retMessage.append("元数据["+sysCode+"]表名["+schema+"."+tableName+"]字段["+col+"]敏感类型不一致！导数单中:"+dsdMingStr2+"；元数据中:"+etaMinganStr1+"；</br>");
		retMessage.append("元数据["+sysCode+"]表名["+schema+"."+tableName+"]字段["+col+"]不存在！；</br>");*/
		/*id varchar(64) COLLATE utf8_bin NOT NULL COMMENT '主键',
dsd_meta_check_id varchar(64) COLLATE utf8_bin NOT NULL COMMENT '导数单元数据校验任务ID',
compareResult varchar(64) COLLATE utf8_bin COMMENT '对比结果',
teamname varchar(64) COLLATE utf8_bin COMMENT '室组(团队名称)',
tqr varchar(64) COLLATE utf8_bin COMMENT '提起人',
jsjl varchar(64) COLLATE utf8_bin COMMENT '技术经理',
syscode varchar(8) COLLATE utf8_bin COMMENT '系统',
schemaName varchar(64) COLLATE utf8_bin COMMENT '库名',
tableName varchar(128) COLLATE utf8_bin COMMENT '表名',
dsdColName varchar(64) COLLATE utf8_bin COMMENT '导数单字段名',
metaColName varchar(64) COLLATE utf8_bin COMMENT '元数据字段名',
metaMinGan varchar(256) COLLATE utf8_bin COMMENT '元数据涉敏类型',
dsdMinGan varchar(256) COLLATE utf8_bin COMMENT '导数单涉敏类型',*/
	}

	/**
	 * 总行接收分行的配置任务信息
	 * @param urlValue
	 */
	/*public String getBranchManualScanConfigInfo(String urlValue, String name){
		List<ScanTaskBranch> scanTaskNameAndOrgNameList = scanTaskMapper.queryScanTaskBranchAll();
		List<String> scanTaskNameAndOrgNameStringList = new ArrayList<>();
		for (ScanTaskBranch scanTaskNameAndOrgName : scanTaskNameAndOrgNameList) {
			scanTaskNameAndOrgNameStringList.add(scanTaskNameAndOrgName.getScanTaskName() + "_"+ scanTaskNameAndOrgName.getOrgName());
		}
		//根据请求地址获取html内容
		HttpUtils httpUtils=new HttpUtils();
		String context=httpUtils.sendGet(urlValue, new HashMap<String, String>());
		logger.info("【接收】参数======>：" + context);
		com.alibaba.fastjson.JSONObject jsonObject = com.alibaba.fastjson.JSONObject.parseObject(context);
		String success = jsonObject.getString("success");
		logger.info("success=" + success);
		if (success.equalsIgnoreCase("false")) {
			return success;
		} else {
			String list = jsonObject.getString("list");
			JSONArray jsonArray = JSON.parseArray(list);
			List<ScanTaskBranch> insterScanTaskBranchList = new ArrayList<>();
			List<ScanTaskBranch> updateScanTaskBranchList = new ArrayList<>();
			for (int i = 0; i < jsonArray.size(); i++) {
				ScanTaskBranch scanTaskBranch = new ScanTaskBranch();
				com.alibaba.fastjson.JSONObject object = jsonArray.getJSONObject(i);

				String scanTaskName = object.getString("scanTaskName");
				String sourceTargetName = object.getString("sourceTargetName");
				String sourceTargetId = object.getString("sourceTargetId");
				String templateName = object.getString("templateName");
				String templateId = object.getString("templateId");
				Integer configWay = object.getInteger("configWay");
				Integer scanWay = object.getInteger("scanWay");
				Integer scanType = object.getInteger("scanType");
				String createName = object.getString("createName");
				Integer status = object.getInteger("status");
				String retmessage = object.getString("retmessage");
				Date startDate = object.getDate("startDate");
				Date endDate = object.getDate("endDate");
				Integer sumTotal = object.getInteger("sumTotal");
				Integer completeTotal = object.getInteger("completeTotal");
				String tabowners = object.getString("tabowners");
				Integer scanCount = object.getInteger("scanCount");
				Integer scanNumber = object.getInteger("scanNumber");
				String scanNo = object.getString("scanNo");
				Integer scanRate = object.getInteger("scanRate");
				String description = object.getString("description");

				Integer threadCount = object.getInteger("threadCount");
				Integer executeCount = object.getInteger("executeCount");
				String executeCondition = object.getString("executeCondition");
				Integer businessType = object.getInteger("businessType");
				String matchingColnames = object.getString("matchingColnames");
				//todo:任务历史ID会不会重复
				String scanTaskHisId = object.getString("scanTaskHisId");
				Integer compareStatus = object.getInteger("compareStatus");
				String compareRetmessage = object.getString("compareRetmessage");
				Date compareStartDate = object.getDate("compareStartDate");
				Date compareEndDate = object.getDate("compareEndDate");
				Integer compareSumTotal = object.getInteger("compareSumTotal");
				Integer compareCompleteTotal = object.getInteger("compareCompleteTotal");
				Date creationDate = object.getDate("creationDate");
				String createdBy = object.getString("createdBy");
				String lastUpdatedBy = object.getString("lastUpdatedBy");
				Date lastUpdateDate = object.getDate("lastUpdateDate");

				String attribute1 = object.getString("attribute1");
				String attribute2 = object.getString("attribute2");
				String attribute3 = object.getString("attribute3");
				String attribute4 = object.getString("attribute4");
				String attribute5 = object.getString("attribute5");
				String attribute6 = object.getString("attribute6");
				String attribute7 = object.getString("attribute7");
				String attribute8 = object.getString("attribute8");
				String attribute9 = object.getString("attribute9");
				String attribute10 = object.getString("attribute10");
				String id=UUIDUtil.getUUID();
				scanTaskBranch.setScanTaskId(id);
				scanTaskBranch.setScanTaskName(scanTaskName);
				scanTaskBranch.setSourceTargetName(sourceTargetName);
				scanTaskBranch.setSourceTargetId(sourceTargetId);
				scanTaskBranch.setTemplateName(templateName);
				scanTaskBranch.setTemplateId(templateId);
				scanTaskBranch.setConfigWay(configWay);
				scanTaskBranch.setScanWay(scanWay);
				scanTaskBranch.setScanType(scanType);
				scanTaskBranch.setCreateName(createName);
				scanTaskBranch.setStatus(status);
				scanTaskBranch.setRetmessage(retmessage);
				scanTaskBranch.setStartDate(startDate);
				scanTaskBranch.setEndDate(endDate);
				scanTaskBranch.setSumTotal(sumTotal);
				scanTaskBranch.setCompleteTotal(completeTotal);
				scanTaskBranch.setTabowners(tabowners);
				scanTaskBranch.setScanCount(scanCount);
				scanTaskBranch.setScanNumber(scanNumber);
				scanTaskBranch.setScanNo(scanNo);
				scanTaskBranch.setScanRate(scanRate);
				scanTaskBranch.setDescription(description);
				scanTaskBranch.setThreadCount(threadCount);
				scanTaskBranch.setExecuteCount(executeCount);
				scanTaskBranch.setExecuteCondition(executeCondition);
				scanTaskBranch.setBusinessType(businessType);
				scanTaskBranch.setMatchingColnames(matchingColnames);
				scanTaskBranch.setScanTaskHisId(scanTaskHisId);
				scanTaskBranch.setCompareStatus(compareStatus);
				scanTaskBranch.setCompareRetmessage(compareRetmessage);
				scanTaskBranch.setCompareStartDate(compareStartDate);
				scanTaskBranch.setCompareEndDate(compareEndDate);
				scanTaskBranch.setCompareSumTotal(compareSumTotal);
				scanTaskBranch.setCompareCompleteTotal(compareCompleteTotal);
				scanTaskBranch.setAttribute1(attribute1);
				scanTaskBranch.setAttribute2(attribute2);
				scanTaskBranch.setAttribute3(attribute3);
				scanTaskBranch.setAttribute4(attribute4);
				scanTaskBranch.setAttribute5(attribute5);
				scanTaskBranch.setAttribute6(attribute6);
				scanTaskBranch.setAttribute7(attribute7);
				scanTaskBranch.setAttribute8(attribute8);
				scanTaskBranch.setAttribute9(attribute9);
				scanTaskBranch.setAttribute10(attribute10);
				scanTaskBranch.setOrgName(name);
				scanTaskBranch.setCreationDate(creationDate);
				scanTaskBranch.setCreatedBy(createdBy);
				scanTaskBranch.setLastUpdateDate(lastUpdateDate);
				scanTaskBranch.setLastUpdatedBy(lastUpdatedBy);

				if (scanTaskNameAndOrgNameStringList.contains(scanTaskBranch.getScanTaskName()+ "_" + scanTaskBranch.getOrgName())) {
					updateScanTaskBranchList.add(scanTaskBranch);
				} else {
					insterScanTaskBranchList.add(scanTaskBranch);
				}


				if (scanTaskNameAndOrgNameList.size() == 0) {
					insterScanTaskBranchList.add(scanTaskBranch);
				}
			}

			if (!insterScanTaskBranchList.isEmpty()) {
				scanTaskMapper.branchInsertBatch(insterScanTaskBranchList);
			}
			if (!updateScanTaskBranchList.isEmpty()) {
				scanTaskMapper.branchUpdateBatch(updateScanTaskBranchList);
			}

			return success;

		}
	}

	*//**
	 * 查询手工配置的扫描任务的相关数据 用于返回给总行
	 *//*
	public List<ScanTaskBranch> queryBranchManualScanConfigInfo() {
		return scanTaskMapper.queryBranchManualScanConfigInfo();
	}

	*//**
	 * 总行查询分行的配置任务信息返回到页面
	 * @param scanTaskBranch
	 * @return
	 *//*
	public List<ScanTaskBean>  queryBranchManualScanConfig(ScanTaskBranch scanTaskBranch){
		Date end=scanTaskBranch.getEndDate();
		if(end!=null){
			SimpleDateFormat formatter = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
			String endDate = formatter.format(end);
			String[] split = endDate.split(" ");
			ParsePosition pos = new ParsePosition(0);
			Date date = formatter.parse(split[0]+" 23:59:59", pos);
			scanTaskBranch.setEndDate(date);
		}
		List<ScanTaskBean> scanTaskBeanList = scanTaskMapper.queryBranchManualScanConfig(scanTaskBranch);
		return scanTaskBeanList;
	}
	*//**
	 * @param scanTaskBean
	 * @return List<ScanTaskBean>
	 * 查询手工配置的扫描任务的相关数据不区分用户 用于初始化 manual_scan_configuration_branch.jsp 的datagrid
	 */

	public List<ScanTaskBean>  selectManualScanConfig(ScanTaskBean scanTaskBean){
		Date end=scanTaskBean.getEndDate();
		if(end!=null){
			SimpleDateFormat formatter = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
			String endDate = formatter.format(end);
			String[] split = endDate.split(" ");
			ParsePosition pos = new ParsePosition(0);
			Date date = formatter.parse(split[0]+" 23:59:59", pos);
			scanTaskBean.setEndDate(date);
		}
		Map<String, String> map = DictUtil.dicMap.get("scanRunStatus");
		List<ScanTaskBean> scanTaskBeanList = scanTaskMapper.selectManualScanConfig(scanTaskBean);
		updateStatus(scanTaskBeanList, map);
		return scanTaskBeanList;
	}

	/**
	 * 更新结果值的状态
	 * @param scanTaskBeanList
	 * @param statusMap
	 */
	public void updateStatus(List<ScanTaskBean> scanTaskBeanList, Map<String, String> statusMap) {
		for (ScanTaskBean scanTaskBean: scanTaskBeanList) {
			String status = scanTaskBean.getStatus().toString();
			if (statusMap.containsKey(status)) {
				scanTaskBean.setStatus(statusMap.get(status));
			}
		}
	}


	public List<HashMap<String, BigDecimal>> selectBjTemplate(String code) {
		return reportsSummaryService.execSqlMapByCode(code);
	}

	/**
	 * 校验生产上的字段在导数单中是否存在！
	 * @param colsSet
	 * @param tableName
	 * @param DataBase
	 * @param colsByOwnerAndTable
	 * @return
	 */
	public List<String>  checkOnlineCol(Set<String> colsSet,String tableName,String DataBase,List<String> colsByOwnerAndTable){

		logger.info("colsSet导数单列信息=："+colsSet.toString());
		logger.info("colsByOwnerAndTable生产库列信息=："+colsByOwnerAndTable.toString());

		Map colMap = new HashMap();//导数单中的列名
		List<String> colList = new ArrayList<>();
		for(String col:colsSet){
			//logger.info("导数单列名=："+col);
			colMap.put(col,col);
		}

			if(null != colsByOwnerAndTable && colsByOwnerAndTable.size()>=1){
				for(String col:colsByOwnerAndTable){
			//	logger.info("生产列名=："+col);
					if(null == colMap.get(col.toUpperCase())){
						colList.add(col.toUpperCase());
					}

				}

			}
			return colList;

	}


}