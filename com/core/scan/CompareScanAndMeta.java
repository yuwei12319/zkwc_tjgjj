package com.core.scan;

import com.core.pool.ThreadPool;
import com.core.utils.*;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.preview.MaskPreviewThread;
import com.preview.SaveAndShowThread;
import com.zhhr.controller_http.APIHttpClient;
import com.zhhr.dao.*;
import com.zhhr.entity.*;
import com.zhhr.service.ScanService;
import com.zhhr.service.TemplateRelationService;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.SpringUtil;
import com.zhhr.util.UUIDUtil;
import com.zhhr.util.WebserviceGetUtil;
import com.zhhr.vo.PushColumnVo;
import net.sf.json.JSONObject;
import org.apache.http.HttpResponse;
import org.apache.http.HttpStatus;
import org.apache.http.client.HttpClient;
import org.apache.http.client.methods.HttpPost;
import org.apache.http.entity.StringEntity;
import org.apache.http.impl.client.DefaultHttpClient;
import org.apache.http.util.EntityUtils;
import org.apache.log4j.Logger;
import org.springframework.dao.DataAccessException;

import javax.annotation.Resource;
import java.io.IOException;
import java.io.UnsupportedEncodingException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.*;

/*** @author yuwei
 *         2024-12-15 上午10:54:59*/

public class CompareScanAndMeta extends AbstractScanTask{
	private static Logger logger = Logger.getLogger(CompareScanAndMeta.class);
	private ThreadPool scanThreadPool = null;
	private CompareScanMetaResultMapper scanResultDm2=(CompareScanMetaResultMapper) SpringUtil.getBean("compareScanMetaResultMapper");

	private ScanService scanService = (ScanService) SpringUtil.getBean("scanService");
	private TemplateRelationService templateRelationService = (TemplateRelationService) SpringUtil.getBean("templateRelationService");

	private ScanTaskMapper scanTaskDm=(ScanTaskMapper) SpringUtil.getBean("scanTaskMapper");
	private ParametersMapper parametersDm= (ParametersMapper) SpringUtil.getBean("parametersMapper");
	private SearchTeamMapper searchTeamDm= (SearchTeamMapper) SpringUtil.getBean("searchTeamMapper");
	private ScanTask scanTask;
	private Users users;
	private SourceTargetDef sourceTargetDef;
	public CompareScanAndMeta(ThreadPool pool, ScanTask task, Users user,
                              SourceTargetDef sourceTargetDef) {
		this.scanThreadPool = pool;
		this.scanTask = task;
		this.users = user;
		this.sourceTargetDef = sourceTargetDef;
	}

	/**
	 * 扫描
	 * syncType	同步方式：全量：FULL；增量：ADD
	 */
	public void scan(){
		logger.info(this.scanTask.getScanTaskName()+"扫描结果对比开始！！"+this.scanTask.getAttribute10());
		RetMsg retMsg = new RetMsg();
		scanResultDm2.deleteByTaskId(this.scanTask.getScanTaskId());
		logger.info(this.scanTask.getScanTaskName()+"清除扫描结果对比结果结束！！");
		retMsg = gotoScan2(this.scanTask, this.users, this.sourceTargetDef,"DB", this.scanThreadPool);
		String retCode ="",retMessage ="";
		if(null == retMsg){retMessage = "扫描结果对比数据失败，返回信息为空！";}else{retMessage=retMsg.getRetMessage();}
		if(null == retMsg){retCode = "9999";}else{retCode= retMsg.getRetCode();}
		if(!retCode.equals("0000")){
			/*scanTask.setStatus(null);
			scanTask.setRetmessage(null);
			if(retCode.equals("0000") || retCode.equals("0001")){
				scanTask.setCompareStatus(9);
			}else{
				scanTask.setCompareStatus(10);
			}
			scanTask.setCompareEndDate(new Date());
			scanTask.setLastUpdateDate(new Date());
			scanTask.setLastUpdatedBy(users.getUserId());
			scanTask.setCompareRetmessage(StringUtils.getRetMessage(retMessage, 300));*/
			//this.scanTask.setStatus(2);
			//this.scanTask.setRetmessage(StringUtils.getRetMessage("扫描结果对比数据失败"+retMessage,100));
		//	this.scanTask.setEndDate(new Date());
			this.scanTask.setCompareStatus(10);
			this.scanTask.setCompareEndDate(new Date());
			this.scanTask.setLastUpdateDate(new Date());
			this.scanTask.setLastUpdatedBy(users.getUserId());
			this.scanTask.setCompareRetmessage(StringUtils.getRetMessage(retMessage, 300));
			scanTaskDm.updateByPrimaryKeySelective(this.scanTask);
			return;
		}
	}



	//syncType	同步方式：全量：FULL；增量：ADD
	public void run(){
		String tag = this.scanTask.getAttribute10();
		logger.info(this.scanTask.getScanTaskName()+"扫描结果对比开始！！"+tag);
		//if("scan".equals(tag)){//扫描结果对比
			scan();
		//}
	}

	/**
	 * 通过表名获取到系统三位简称
	 * @param tableName
	 * @return
	 */
	private static String getSysCodeByTabName(String tableName){
		if(null==tableName || "".equals(tableName.trim())){
			return null;
		}

		if(tableName.indexOf("O")==0 && tableName.indexOf("_")==1){
			String sys_code = tableName.split("_")[1];
			if(null == sys_code || "".equals(sys_code.trim())){
				return null;
			}else{
				if(sys_code.length()==3){
					return sys_code;
				}
			}

		}

		return null;
	}

	public static void main(String[] args) {

		Map map11 = new HashMap();
		map11.put("A",null);

		System.out.println(map11.get("A"));
		System.out.println(map11.containsKey("A"));
		System.out.println(map11.containsKey("B"));

		String cc = "O_IPP_TEMS_PKK_BATCH_INFO";
		if(cc.indexOf("O")==0 && cc.indexOf("_")==1){
			System.out.println(cc.split("_")[1]);
		}



		String aa = "数据湖^C对公开户运营档案审批通过表^Cnull";
		System.out.println(aa.split("\\^C")[0]);
		System.out.println(aa.split("\\^C")[1]);
		System.out.println(aa.split("\\^C")[2]);

//String success = "{  “result”: “Success”,  \"versionNum\": \"版本号\",  \"timestamp \": \"1606066780\",  \"total\": 100 }";
//String error = "{  “result”: “Error”,  \"versionNum\": \"版本号\",  “message”: “概略错误原因” }";
	Map retmessage =	shakeHands(null,0);
		System.out.println("retmessage==:"+retmessage);
if(null!=retmessage && !"".equals(retmessage)){
	com.alibaba.fastjson.JSONObject json =  new com.alibaba.fastjson.JSONObject();
	// json 转对象  InputTask jb = (InputTask) JSONObject.toBean(obj,InputTask.class);//将建json对象转换为Task对象
	//json 转list<对象>   List<AutoDsdSourceTask> list = json.parseArray(retmessage, AutoDsdSourceTask.class);
	JSONObject obj = new JSONObject().fromObject(retmessage);//将json字符串转换为json对象
	Map map = JSONObject.fromObject(retmessage);
	System.out.println(map.get("data"));
	System.out.println(((Map)map.get("data")).get("message"));
	com.alibaba.fastjson.JSONObject json1 =  new com.alibaba.fastjson.JSONObject();
	//retMessgBean jb = (retMessgBean) JSONObject.toBean(obj,retMessgBean.class);
	//retMessgBean jb = (retMessgBean) JSONObject.toBean(obj,retMessgBean.class);
	Map jb = (Map) JSONObject.toBean(obj,Map.class);
	//System.out.println(jb.get("data"));
	Object map1 = jb.get("data");
	//System.out.println("versionNum=:"+map1);
	//System.out.println("ret2[1]:"+ret2[1]);
	//System.out.println(jb.get("result"));
	//JSONObject obj2 = new JSONObject().fromObject(data1);//将json字符串转换为json对象
	//Map jb2 = (Map) JSONObject.toBean(data1,Map.class);
	//System.out.println("jb2_message==:"+jb2.get("message"));
	//System.out.println("message==:"+((Map)jb.get("data")).get("message"));
}

	}

	/**
	 *
	 * @param scanTask
	 * @param total
	 * @return “result”: “Success”,  "message": "连接成功", “result”: “Error”,   “message”: “概略错误原因”
	 */
	private static Map  shakeHands(ScanSyncTask scanTask,long total){
		//	String apiURL = "http://10.51.237.134:8080/hdm/autoTask/autoTaskRetMessageTest2.do?taskName=程推";
	//	String apiURL = "http://localhost:8080/hdm/autoTask/autoTaskRetMessageTest2.do?taskName=程推";
		////{  "versionId": "版本号",  "timestamp": "1606066780",  "total": 100 }
		String apiURL = ParamUtil.getParamValue("sync_shake_hands_url");
		logger.info("sync_shake_hands_url=:"+apiURL);
		APIHttpClient ac = new APIHttpClient(apiURL);
		JsonObject j = new JsonObject();
		j.addProperty("versionId", scanTask.getScanNo());
		j.addProperty("timestamp", System.currentTimeMillis());
		j.addProperty("total", total);
		String retMessage  = ac.post(j.toString());
		logger.info(scanTask.getScanTaskName()+"返回握手信息："+retMessage);

		String sync_character = ParamUtil.getParamValue("sync_character");//N不需要强转，Y需要强转；
		if(null!=sync_character && sync_character.equals("Y")) {
			try {

				retMessage = new String(retMessage.getBytes("ISO-8859-1"), StandardCharsets.UTF_8);
				logger.info(scanTask.getScanTaskName() + "返回握手信息：" + retMessage);
			} catch (UnsupportedEncodingException e) {
				e.printStackTrace();
				return null;
			}
		}
/*		{  “result”: “Success”,  "message": "连接成功",  "timestamp": "1606066780",“data”:{  "versionId": "版本号",  "total": 100 } }
{  “result”: “Error”,   “message”: “概略错误原因” ,"timestamp": "1606066780",“data”:{  "versionId": "版本号",    "total": 100 } }
*/
		com.alibaba.fastjson.JSONObject json =  new com.alibaba.fastjson.JSONObject();
		// json 转对象  InputTask jb = (InputTask) JSONObject.toBean(obj,InputTask.class);//将建json对象转换为Task对象
		//json 转list<对象>   List<AutoDsdSourceTask> list = json.parseArray(retmessage, AutoDsdSourceTask.class);
		try{
			JSONObject obj = new JSONObject().fromObject(retMessage);//将json字符串转换为json对象
			Map map = JSONObject.fromObject(retMessage);
			return map;
		}catch(Exception e){
			e.printStackTrace();
			return null;
		}

	}
	// syncType 同步方式：全量：FULL；增量：ADD
	private static Map  syncRun(ScanSyncTask scanTask,List<Map> maps,int i,String SYSCODE,String tag){
		//	String apiURL = "http://10.51.237.134:8080/hdm/autoTask/autoTaskRetMessageTest2.do?taskName=程推";
		//String apiURL = "http://localhost:8080/hdm/autoTask/autoTaskRetMessageTest1.do?taskName=程推";
		//?SYSCODE=COR&versionId=abc01&sendCount=10
		String versionId=scanTask.getScanNo();
		int sendCount= maps.size();
		String apiURL = ParamUtil.getParamValue("sync_run_url")+"?SYSCODE="+SYSCODE+"&syncType="+tag+"&versionId="+versionId+"&sendCount="+sendCount;

		String sync_character = ParamUtil.getParamValue("sync_character");//N不需要强转，Y需要强转；

		logger.info("sync_run_url=:"+apiURL);
		APIHttpClient ac = new APIHttpClient(apiURL);
		JsonArray arry = new JsonArray();
		for(Map map :maps){
			JsonObject j = new JsonObject();
/*SCAN_RESULTS_ID,SCAN_TASK_ID,`schema`,tablename,tablename_zh,is_view,view_sql,colname,colname_zh,data_type,is_null,colseq,is_key,is_foreignkey,
init_value,length,is_index,index_name,SOURCE_TYPE,DESCRIPTION,ATTRIBUTE10,ATTRIBUTE9,ATTRIBUTE1,ATTRIBUTE2,ATTRIBUTE3,ATTRIBUTE4,ATTRIBUTE5,
schema,tablename,tablename_zh,is_view,view_sql,colname,colname_zh,data_type,is_null,colseq,is_key,is_foreignkey,init_value,length,is_index,index_name*/
j.addProperty("schema",(String)map.get("schema"));j.addProperty("tablename",(String)map.get("tablename"));
j.addProperty("tablename_zh",(String)map.get("tablename_zh"));j.addProperty("is_view",(String)map.get("is_view"));
j.addProperty("view_sql",(String)map.get("view_sql"));j.addProperty("colname",(String)map.get("colname"));
j.addProperty("colname_zh",(String)map.get("colname_zh"));j.addProperty("data_type",(String)map.get("data_type"));
j.addProperty("is_null",(String)map.get("is_null"));j.addProperty("colseq",(int)map.get("colseq"));
j.addProperty("is_key",(String)map.get("is_key"));j.addProperty("is_foreignkey",(String)map.get("is_foreignkey"));
j.addProperty("init_value",(String)map.get("init_value"));j.addProperty("length",(int)map.get("length"));
j.addProperty("is_index",(String)map.get("is_index"));j.addProperty("index_name",(String)map.get("index_name"));
	j.addProperty("scale",(String)map.get("ATTRIBUTE2"));

			arry.add(j);
		}
		String retMessage  = ac.post(arry.toString());
		logger.info(scanTask.getScanTaskName()+"返回第"+i+"次同步信息："+retMessage);


		if(null!=sync_character && sync_character.equals("Y")) {
			try {

				retMessage = new String(retMessage.getBytes("ISO-8859-1"), StandardCharsets.UTF_8);
				logger.info(scanTask.getScanTaskName() + "返回第" + i + "次同步信息：" + retMessage);
			} catch (UnsupportedEncodingException e) {
				e.printStackTrace();
				return null;
			}
		}
		//{  “result”: “Success”,  "message": "连接成功",“data”:{  "versionId": "版本号",  "savedCount ": 10 } }
		//{  “result”: “Error”, “message”: “概略错误原因”,“data”:{  "versionId": "版本号" } }
		try{
			com.alibaba.fastjson.JSONObject json =  new com.alibaba.fastjson.JSONObject();
			JSONObject obj = new JSONObject().fromObject(retMessage);//将json字符串转换为json对象
			Map map = JSONObject.fromObject(retMessage);
			logger.info(scanTask.getScanTaskName()+"返回信息："+retMessage);
			return map;
		}catch(Exception e){
			e.printStackTrace();
			return null;
		}

	}

	protected RetMsg gotoScan2(ScanTask scanTask,Users users,SourceTargetDef sourceTargetDef,String mediaType,ThreadPool scanThreadPool){
		scanTaskDm.updateNullScanTaskCompareEndDate(scanTask.getScanTaskId());
		RetMsg retMsg = new RetMsg();
		int businessType = scanTask.getBusinessType();//扫描业务类型:1通过数据扫描;2通过列名全匹配扫描;3通过列名模糊匹配扫描;4全表扫描;5全表匹配;6部分数据匹配率
		retMsg = goDBScan3(scanTask,users,sourceTargetDef,scanThreadPool,null);
		//	CREATETARGETTB
		String retCode = retMsg.getRetCode();
		String retMessage = retMsg.getRetMessage();
		logger.info("--retCode=:"+retCode+"|---retMessage=:"+retMessage);
		//状态：0初始化；1执行中；2失败；3成功；4暂停；5停止；6禁用,9对比成功  10 对比失败
		scanTask.setStatus(null);
		scanTask.setRetmessage(null);
		if(retCode.equals("0000") || retCode.equals("0001")){
			scanTask.setCompareStatus(9);
		}else{
			scanTask.setCompareStatus(10);
		}
		scanTask.setCompareEndDate(new Date());
		scanTask.setLastUpdateDate(new Date());
		scanTask.setLastUpdatedBy(users.getUserId());
		scanTask.setCompareRetmessage(StringUtils.getRetMessage(retMessage, 300));
		scanTask.setCompareCompleteTotal(scanTask.getSumTotal());
		scanTaskDm.updateByPrimaryKeySelective(scanTask);
	//	ScanTaskMapper tm = (ScanTaskMapper) SpringUtil.getBean("scanTaskMapper");
		//====更新操作日志============
		/*try {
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
		}*/
		//=========end============
		return retMsg;
	}


	/**
	 * 数据库去扫描
	 * @param scanTask
	 * @param users
	 * @param sourceTargetDef
	 * @return
	 */
	protected RetMsg goDBScan3(ScanTask scanTask,Users users,SourceTargetDef sourceTargetDef,ThreadPool scanThreadPool,String realPath){
		//Map<String,Object> retMap = new HashMap<String,Object>();
		RetMsg retMsg = new RetMsg();
		Map<String,String> comMap = new HashMap<String,String>();
		ConnectionBroker conBro = new ConnectionBroker();
		Connection sourceConn =null;
		String templateId = scanTask.getTemplateId();
		long scanCount = scanTask.getScanCount();
		int scanNumber = scanTask.getScanNumber();
//		int scanRate = scanTask.getScanRate();
		String scanTaskId = scanTask.getScanTaskId();
		String userId = users.getUserId();
		String sourceTargetId = scanTask.getSourceTargetId();
		String dbType = sourceTargetDef.getDataBase();
		int scanWay = scanTask.getScanWay();
		int businessType = scanTask.getBusinessType();//扫描业务类型:1通过数据扫描;2通过列名全匹配扫描;3通过列名模糊匹配扫描
		/*try {
			sourceConn = conBro.makeConnection(sourceTargetId,"");
		} catch (Exception e2) {
			logger.error(scanTask.getScanTaskName()+dbType+"_retCode=9999;retMessage=获取源数据库连接失败:"+e2.getMessage());
			retMsg.setRetCode("9999");
			retMsg.setRetMessage("获取源数据库连接失败："+e2.getMessage());
			return retMsg;
		}*/
		comMap.put("scanTaskId",scanTaskId);
		comMap.put("create_by",userId);
		String ownerss = scanTask.getTabowners();
		//System.out.println("ownerss==:["+ownerss+"]");
		logger.info(scanTask.getScanTaskName()+"__ownerss==:["+ownerss+"]");
		String[] owners = ownerss.split(",");
		try{
			return scanByCount2(dbType,scanTask,retMsg,userId,scanTaskId,owners,sourceConn,sourceTargetId,scanThreadPool);
		}catch(Exception e){
			e.printStackTrace();
			retMsg.setRetCode("9995");
			retMsg.setRetMessage(StringUtils.getRetMessage(scanTask.getScanTaskName()+"扫描结果对比异常:"+e.getMessage(),300));
			logger.error(scanTask.getScanTaskName()+dbType+"_扫描结果对比异常:"+e.getMessage());
			return retMsg;
		}finally{
			/*try {
				sourceConn.close();
			} catch (SQLException e) {
				logger.error(scanTask.getScanTaskName()+"数据连接关闭异常::"+e.getMessage());
				e.printStackTrace();
			}*/

		}
	}

	/**
	 * 扫描入库
	 * @param dbType
	 * @param scanTask
	 * @param retMsg
	 * @param userId
	 * @param scanTaskId
	 * @param owners
	 * @param sourceConn
	 * @param sourceTargetId
	 * @param scanThreadPool
	 * @return
	 */
	protected RetMsg scanByCount2(String dbType,ScanTask scanTask,RetMsg retMsg,
								 String userId,String scanTaskId,String[] owners,Connection sourceConn,
								  String sourceTargetId,ThreadPool  scanThreadPool){
		//DLA_数据湖
		//String sys_full_name = sourceTargetDef.getAttribute2();
		String sys_code = sourceTargetDef.getName();
		Map<String,String> sysMap = new HashMap<String,String>();//sys_code,sys_name
		Map<String,String> sysTeamMap = new HashMap<String,String>();//sys_code,sys_Team
		//String sys_code = "";
		String sys_name = "";//系统名称
		/*try{
			sys_code = sys_full_name.split("_")[0];
			sys_name = sys_full_name.split("_")[1];
		}catch(Exception e){
			e.printStackTrace();
			retMsg.setRetCode("9998");
			logger.error(scanTask.getScanTaskName()+dbType+"对比异常:"+e.getMessage());
			retMsg.setRetMessage("对比异常,系统三位简称截异常:"+e.getMessage());
			return retMsg;
		}*/

		ScanResultsMapper scanResDm=(ScanResultsMapper) SpringUtil.getBean("scanResultsMapper");
		//getCompareScanResultsByScanTaskId(@Param("scanTaskId")String scanTaskId,@Param("tableOwner")String tableOwner);
		VersionMapper metaResDm=(VersionMapper) SpringUtil.getBean("versionMapper");
	//	getMetaSchemaTableCol(@Param("database_code")String database_code, @Param("system_code")String system_code);
		List<TPushSystemlistTmp> sysList = scanService.getSysAll();
		for(TPushSystemlistTmp sys:sysList){
			sysMap.put(sys.getSystemCode(),sys.getSystemName());
			sysTeamMap.put(sys.getSystemCode(),sys.getSystemParentName());
		}

		if(null!=owners && owners.length>=1){
			Map scanResMap = new HashMap(), metaResMap = new HashMap(), metaTableMap = new HashMap(), metaColMap = new HashMap();
			List<ScanResults> scanRes = new ArrayList<>();
			List<PushColumnVo> metaRes = new ArrayList<>();
			for(String owner:owners) {
				logger.info(this.scanTask.getScanTaskName() + "查询扫描结果开始【" + owner + "]!");
				scanRes.addAll(scanResDm.getCompareScanResultsByScanTaskId(scanTask.getScanTaskId(), owner));
				logger.info(this.scanTask.getScanTaskName() + "查询扫描结果结束【" + owner + "]!查询元数据结果开始！");
				metaRes.addAll(metaResDm.getMetaSchemaTableCol(owner.toUpperCase(), sys_code));//元数据中维护的都是大写的
				logger.info(this.scanTask.getScanTaskName() + "查询元数据结果结束【" + owner + "]!");
			}
			if(null==scanRes ||scanRes.size()<=0){
				retMsg.setRetCode("9997");
				logger.error(scanTask.getScanTaskName()+dbType+"对比异常:扫描结果为空！");
				retMsg.setRetMessage("对比异常,扫描结果为空！");
				return retMsg;
			}else{
				//for(ScanResults scan:scanRes){
				//		scanResMap.put(scan.getTableOwner()+"^A"+scan.getTableName()+"^B"+scan.getColumnName(),scan.getElementName());
				//		}
			}

			if(null == metaRes || metaRes.size()<=0){
				retMsg.setRetCode("9996");
				logger.error(scanTask.getScanTaskName()+dbType+"对比异常:元数据结果为空！");
				retMsg.setRetMessage("对比异常,元数据结果为空！");
				return retMsg;
			}else{
				for(PushColumnVo meta:metaRes){
//					logger.info("------------->"+meta.getSystemName()+"^C"+meta.getTableViewName()+"^C"+meta.getColumnName());
					metaResMap.put(meta.getDatabaseCode()+"^A"+meta.getTableViewCode()+"^B"+meta.getColumnCode(),meta.getDesenType());
					metaTableMap.put(meta.getDatabaseCode()+"^A"+meta.getTableViewCode()+"^B"+meta.getColumnCode(),meta.getSystemName()+"^C"+meta.getTableViewName()+"^C"+meta.getColumnName());
				}
			}
			logger.info(this.scanTask.getScanTaskName()+"任务扫描结果与元数据对比开始！");
			Set<String> compareResSet =  compareScanMetaRes( scanRes,scanResMap, metaResMap, metaTableMap);

			String SCAN_META_COMPARE_DIM = ParamUtil.getParamValue("SCAN_META_COMPARE_DIM");    //扫描结果与元数据对比结果模糊排除项 多个通过^B分割
			SCAN_META_COMPARE_DIM = (null==SCAN_META_COMPARE_DIM?"":SCAN_META_COMPARE_DIM);
			String SCAN_META_COMPARE_EXACT = ParamUtil.getParamValue("SCAN_META_COMPARE_EXACT"); //扫描结果与元数据对比结果精确排除项 多个通过^B分割
			SCAN_META_COMPARE_EXACT = (null == SCAN_META_COMPARE_EXACT?"":SCAN_META_COMPARE_EXACT);

			String[] SCAN_META_COMPARE_DIMs = SCAN_META_COMPARE_DIM.split("\\^B",-1);
			String[] SCAN_META_COMPARE_EXACTs = SCAN_META_COMPARE_EXACT.split("\\^B",-1);
			if(null!=compareResSet && compareResSet.size()>=1){
				int i = 0;
				for(String res : compareResSet){
					if(scanThreadPool.IS_POOL_STOP){
						logger.info(this.scanTask.getScanTaskName()+"任务停止");
						break;
					}

					String[] res0 = res.split("\\^A",-1);
					logger.info("res=:"+res);
					String elementId = res0[11];
					//res = 库名^A表名^A字段名^A系统名^A表中文^A字段中文^A对比结果^A扫描敏感信息^A元数据敏感信息^A匹配率^A扫描时间^A敏感信息ID
					i++;
					String ruleId = res0[12];
					String columnNameAndAlgorithmId = res0[2]+ "<>"+ruleId+"^;^";
					SaveAndShowThread saveAndShowThread = new SaveAndShowThread(columnNameAndAlgorithmId,sourceTargetId,res0[0],res0[1]);
					saveAndShowThread.mask();
					String maskResult = "";
					maskResult = saveAndShowThread.getMaskResult();
					String sysTeam = "";
					String tab_sys_code = "";
					if("DLA".equals(sys_code)){
						tab_sys_code = getSysCodeByTabName(res0[1]);

						tab_sys_code = (null==tab_sys_code)?sys_code:tab_sys_code;
					}else{
						tab_sys_code =sys_code;
					}
					sysTeam = searchTeamDm.searchTeam(tab_sys_code);
//					logger.info("tab_sys_code=:"+tab_sys_code +"|sysTeam=："+sysTeam);
					if(null == sysTeam){
						sysTeam = "";
					}

					insertUnmatchResult3(sys_code,sys_name,scanTask.getScanTaskId(),res,sysMap,sysTeamMap,maskResult,sysTeam,SCAN_META_COMPARE_DIMs,SCAN_META_COMPARE_EXACTs);
				}
				i = 0;
			}else{
				logger.error(scanTask.getScanTaskName()+dbType+"对比异常:对比结果为空！");
			}
		}else{
			retMsg.setRetCode("9994");
			retMsg.setRetMessage("对比异常:库名为空！");
			logger.error(scanTask.getScanTaskName()+dbType+"对比异常:库名为空！");
			return retMsg;
		}
//tabs = DBUtils.queryListString(querySql, sourceConn);
		//queryTabsSQL = helper.getSqlByActivityKey(dbType, "GET_TABS_BY_OWNER");//通过表用户获取表名
		////sourceDataList = DBUtils.queryListMap(querySql,sourceConn);
		retMsg.setRetCode("0000");
		retMsg.setRetMessage("扫描对比完成!");
		logger.info(scanTask.getScanTaskName()+dbType+"扫描对比完成!");
		return retMsg;
	}

	/**
	 * 扫描结果与元数据对比
	 * @param scanRes  脱敏平台扫描结果List
	 * @param scanResMap  脱敏平台扫描结果TableOwner()+"^A"+TableName()+"^B"+ColumnName(),ElementName()
	 * @param metaResMap  元数据扫描结果DatabaseCode()+"^A"+TableViewCode()+"^B"+ColumnCode(),DesenType()
	 * @param metaTabMap  元数据表，字段中文atabaseCode()+"^A"+TableViewCode()+"^B"+ColumnCode(),SystemName^CTableViewName()^CColumnName()
	 * owner+"^A"+tableName+"^A"+colName+"^A"+metaCnNames[0]+"^A"+metaCnNames[1]+"^A"+metaCnNames[2]+"^A相同^A"+eleName+"^A"+metaEleName+"^A"+attribute1+"^A"+ScanDate
	 *                                       SystemName()+  "^C"+TableViewName()+"^C"+ ColumnName())
	 * @return
	 * 库名^A表名^A字段名^A系统名^A表中文^A字段中文^A对比结果^A扫描敏感信息^A元数据敏感信息^A匹配率^A扫描时间
	 */
	private  Set<String> compareScanMetaRes(List<ScanResults> scanRes,Map scanResMap,Map metaResMap,Map metaTabMap){
		Set compareResSet = new HashSet();//owner^AtableName^AcolName^A"+metaCnTabName^AmetaCnColName
		logger.info("metaResMap==:"+metaResMap.toString());
		for(ScanResults scan:scanRes){
			if(scanThreadPool.IS_POOL_STOP){
				logger.info(this.scanTask.getScanTaskName()+"任务停止");
				break;
			}
			String owner = scan.getTableOwner(),tableName = scan.getTableName(),colName = scan.getColumnName(),
					eleName = scan.getElementName(),elementId = scan.getElementId(),ruleID = scan.getSelectedAlgorithm(),
					attribute1= scan.getAttribute1();//匹配率
			;Date ScanDate= scan.getScanDate();//扫描时间
			String metaEleName = (String)metaResMap.get(owner+"^A"+tableName+"^B"+colName);
			String metaCnName = (String)metaTabMap.get(owner+"^A"+tableName+"^B"+colName); //meta.getSystemName()+"^C"+meta.getTableViewName()+"^C"+meta.getColumnName())
//			logger.info("metaCnName=:"+metaCnName);
			//owner+"^A"+tableName+"^A"+colName+"^A"+metaCnNames[0]+"^A"+metaCnNames[1]+"^A"+metaCnNames[2]+"^A相同^A"+eleName+"^A"+metaEleName+"^A"+attribute1+"^A"+ScanDate
			if(null == metaEleName){
				if(metaResMap.containsKey(owner+"^A"+tableName+"^B"+colName)){//map中包含此KEY

					if(null!=metaCnName && metaCnName.split("\\^C",-1).length>=2){
						String[] metaCnNames = metaCnName.split("\\^C",-1);
						compareResSet.add(owner+"^A"+tableName+"^A"+colName+"^A"+metaCnNames[0]+"^A"+metaCnNames[1]+"^A"+metaCnNames[2]+"^A不同^A"+eleName+"^A"+metaEleName+"^A"+attribute1+"^A"+ScanDate+"^A"+elementId+"^A"+ruleID);
					}else{
						compareResSet.add(owner+"^A"+tableName+"^A"+colName+"^A^A^A^A不同^A"+eleName+"^A"+metaEleName+"^A"+attribute1+"^A"+ScanDate+"^A"+elementId+"^A"+ruleID);
					}
				}else{
					compareResSet.add(owner+"^A"+tableName+"^A"+colName+"^A^A^A^A元数据未维护^A"+eleName+"^A"+metaEleName+"^A"+attribute1+"^A"+ScanDate+"^A"+elementId+"^A"+ruleID);
				}
			}else{

				if(null!=metaCnName && metaCnName.split("\\^C",-1).length>=2){
					String[] metaCnNames = metaCnName.split("\\^C",-1);
					if(!eleName.trim().equals(metaEleName.trim())){
						compareResSet.add(owner+"^A"+tableName+"^A"+colName+"^A"+metaCnNames[0]+"^A"+metaCnNames[1]+"^A"+metaCnNames[2]+"^A不同^A"+eleName+"^A"+metaEleName+"^A"+attribute1+"^A"+ScanDate+"^A"+elementId+"^A"+ruleID);
					}else{
						compareResSet.add(owner+"^A"+tableName+"^A"+colName+"^A"+metaCnNames[0]+"^A"+metaCnNames[1]+"^A"+metaCnNames[2]+"^A相同^A"+eleName+"^A"+metaEleName+"^A"+attribute1+"^A"+ScanDate+"^A"+elementId+"^A"+ruleID);
					}
				}else{
				//	String[] metaCnNames = metaCnName.split("\\^C",-1);
					if(!eleName.trim().equals(metaEleName.trim())){
						compareResSet.add(owner+"^A"+tableName+"^A"+colName+"^A^A^A^A不同^A"+eleName+"^A"+metaEleName+"^A"+attribute1+"^A"+ScanDate+"^A"+elementId+"^A"+ruleID);
					}else{
						compareResSet.add(owner+"^A"+tableName+"^A"+colName+"^A^A^A^A相同^A"+eleName+"^A"+metaEleName+"^A"+attribute1+"^A"+ScanDate+"^A"+elementId+"^A"+ruleID);
					}
				}



			}
		}
		return compareResSet;
	}


	/**
	 *
	 * @param sys_code
	 * @param sys_name
	 * @param taskId
	 * @param resSet
	 * @param sysMap
	 * @param sysTeamMap
	 * @param maskResult
	 * @param sysTeam
	 * @param SCAN_META_COMPARE_DIM   模糊  ^B
	 * @param AN_META_COMPARE_EXACT   精确  ^B
	 * @throws DataAccessException
	 */
	public void insertUnmatchResult3(String sys_code,String sys_name,String taskId,String resSet,Map<String,String> sysMap,Map<String,String> sysTeamMap,String maskResult,String sysTeam,String[] SCAN_META_COMPARE_DIM,String[] AN_META_COMPARE_EXACT)throws DataAccessException{
		//compareResSet.add(owner+"^A"+tableName+"^A"+colName+"^AsysName^AmetaCnTabName^AmetaCnColName^A相同！^AeleName^AmetaEleName");
		//+eleName+"^A"+metaEleName
		Date creationDate = new Date();
		CompareScanMetaResult scanResults = new CompareScanMetaResult();
		//logger.info("对比结果："+resSet);
		String[] res = resSet.split("\\^A",-1);
		String owner=res[0],tableName=res[1],colName=res[2],sysName = res[3],metaCnTabName=res[4],metaCnColName = res[5],compareRes = res[6],
				eleName=res[7],metaEleName=res[8],matchingRatio=res[9],scanDate=res[10];
		//ODS^AI_COR_CFC010PF^ACFC01ABUSN^A ^A ^A元数据字段不存在！^A个人客户姓名^Anull^A20.00%
//			logger.info("owner=:"+owner+"|tableName=:"+tableName+"|colname=:"+colname+"|data_type=:"+data_type+"|data_length=:"+data_length);
		//扫描用户,归属团队,系统三位简称,系统中文名,表名,表中文名,列名,列中文名,敏感信息（扫描）,扫描日期,状态,匹配率,敏感信息（元数据）,对比结果,脱敏结果
		String tab_sys_code ="";
		String tab_sys_name ="";
		//String tab_sys_team ="";
		try{
			scanResults.setId(UUIDUtil.getUUID());
			scanResults.setScanTaskId(taskId);
			scanResults.setTableOwner(owner);
			if("DLA".equals(sys_code)){
				tab_sys_code = getSysCodeByTabName(tableName);
				tab_sys_code = (null==tab_sys_code)?sys_code:tab_sys_code;
			}else{
				tab_sys_code =sys_code;
			}
			 tab_sys_name = sysMap.get(tab_sys_code);
			/* tab_sys_team = sysTeamMap.get(tab_sys_code);
			 if(null==tab_sys_team || "".equals(tab_sys_team.trim())){
				 tab_sys_team = sysTeamMap.get(sys_code);
			 }
			tab_sys_team = (null==tab_sys_team)?"":tab_sys_team;*/
			//scanResults.setSysTeam(tab_sys_team);
//			logger.info("sys_code=:"+sys_code+"|sys_name=:"+sys_name+"|tab_sys_code=:"+tab_sys_code+"|tab_sys_name=:"+tab_sys_name+"|tab_sys_team=:"+tab_sys_team);
			if(null!=tab_sys_name && !"".equals(tab_sys_name.trim())){
				scanResults.setSysCode(tab_sys_code);
				scanResults.setSysName(tab_sys_name);
			}else{
				scanResults.setSysCode(sys_code);
				scanResults.setSysName(sys_name);
			}
			scanResults.setTableName(tableName);
			scanResults.setTableCnName(metaCnTabName);
			scanResults.setColumnName(colName);
			scanResults.setColumnCnName(metaCnColName);
//			logger.info("metaCnColName=:"+metaCnColName);
			for(String DIM:SCAN_META_COMPARE_DIM){//模糊
				if(null !=metaCnColName && metaCnColName.indexOf(DIM)>=0){
					scanResults.setCompareResult("模糊排除");
				}
			}
			for(String EXACT:AN_META_COMPARE_EXACT){//精准
				if(null !=metaCnColName && metaCnColName.equals(EXACT)){
					scanResults.setCompareResult("精确排除");
				}
			}
			if(null==scanResults.getCompareResult() || "".equals(scanResults.getCompareResult().trim())){
				scanResults.setCompareResult(compareRes);
			}
			scanResults.setElementId("");
			scanResults.setElementName(eleName);
			scanResults.setScanDate(new Date(scanDate));
			scanResults.setStatus(0);
			scanResults.setCreatedBy(this.users.getUserId());
			scanResults.setCreationDate(new Date());
			scanResults.setMatchingRatio(matchingRatio);
			scanResults.setMetaElementName(metaEleName);
			scanResults.setMaskingResult(maskResult);
			scanResults.setSysTeam(sysTeam);
			scanResultDm2.insertSelective(scanResults);
//				logger.info("扫描结果插入结束！");

		}catch(Exception e){
			logger.error("sys_code=:"+sys_code+"|sys_name=:"+sys_name+"|tab_sys_code=:"+tab_sys_code+
					"|tab_sys_name=:"+tab_sys_name);//+"|tab_sys_team=:"+tab_sys_team
			e.printStackTrace();
		}

	}

	/**
	 * 数据库插入非敏感字段
	 * @param
	 * @param owner
	 * @param tableName
	 * @param
	 * @throws DataAccessException
	 */
	public void insertUnmatchResult2(LinkedHashMap<String,String> cols,String owner,String tableName,
									ScanTask scanSyncTask,int colseq,Map tabMap,String dbType)throws DataAccessException{
		Date creationDate = new Date();
		String taskId = scanSyncTask.getScanTaskId();
		String create_by = scanSyncTask.getCreatedBy();
		CompareScanMetaResult scanResults = new CompareScanMetaResult();
			//column_id=4, column_name=dfspace, data_type=bigint, data_length=null, nullable=YES, pk_column=NO
String colname = cols.get("COLNAME"),data_type=cols.get("DATA_TYPE"),nullable=cols.get("IS_NULL"),pk_column=cols.get("IS_KEY")
	,data_length =cols.get("LENGTH"),is_null = cols.get("IS_NULL"),index_name=cols.get("INDEX_NAME"),colseq1=cols.get("COLSEQ"),
	fk_column=cols.get("IS_FOREIGNKEY"), COLNAME_ZH = cols.get("COLNAME_ZH"),INIT_VALUE=cols.get("INIT_VALUE"),data_scale=cols.get("DATA_SCALE");
		data_length = (null==data_length||"".equals(data_length.trim())?"0":data_length);
		colseq =("N".equals(colseq1))?colseq:Integer.parseInt(colseq1);
//			logger.info("owner=:"+owner+"|tableName=:"+tableName+"|colname=:"+colname+"|data_type=:"+data_type+"|data_length=:"+data_length);
		//扫描用户,归属团队,系统三位简称,系统中文名,表名,表中文名,列名,列中文名,敏感信息（扫描）,扫描日期,状态,匹配率,敏感信息（元数据）,对比结果,脱敏结果
		try{
			scanResults.setScanTaskId(taskId);
			scanResults.setTableOwner("");
			scanResults.setSysTeam("");
			scanResults.setSysCode("");
			scanResults.setSysName("");
			scanResults.setTableName("");
			scanResults.setTableCnName("");
			scanResults.setColumnName("");
			scanResults.setColumnCnName("");
			scanResults.setElementName("");
			scanResults.setScanDate(null);
			scanResults.setStatus(null);
			scanResults.setMatchingRatio("");
			scanResults.setMetaElementName("");
			scanResults.setCompareResult("");
			scanResults.setMaskingResult("");
//				logger.info("扫描结果插入开始！");
				//scanResultDm2.insert(scanResults);
			scanResultDm2.insertSelective(scanResults);
//				logger.info("扫描结果插入结束！");

			}catch(Exception e){
				e.printStackTrace();
			}

	}

	/**
	 * 发送列信息给元数据平台
	 */
	private static void  sendColInfo(){
		System.out.println("执行http请求!!");

		StringBuffer apiURL = new StringBuffer();
		apiURL.append("http://10.160.42.94:8080/idp/oauth2/getUserInfo?client_id=DMS&access_token=778b4bfc19c7ecb23e6473b427aa90c8");

		System.out.println(">>apiURL==:"+apiURL);

		WebserviceGetUtil ac = new WebserviceGetUtil(apiURL.toString());
		JsonArray arry = new JsonArray();
		JsonObject j = new JsonObject();

		arry.add(j);
		System.out.println("任务列表查询!!");
		String jsonStr = ac.post(arry.toString());
		System.out.println(jsonStr);
		com.alibaba.fastjson.JSONObject json =  com.alibaba.fastjson.JSONObject.parseObject(jsonStr);
		String access_token =  json.getString("access_token");
		String errcode = json.getString("errcode");
		String msg = json.getString("msg");
		String refresh_token = json.getString("refresh_token");
		String uid = json.getString("uid");
		String expires_in = json.getString("expires_in");

		System.out.println("access_token=:"+access_token+"|errcode=:"+errcode+"|");
		System.out.println("msg=:"+msg+"|refresh_token=:"+refresh_token+"|");
		System.out.println("uid=:"+uid+"|expires_in=:"+expires_in+"|");
	}

	/**
	 * 获取发送信息
	 * @return
	 */
	private  List<Map<String,String>> queryColList(){
		String sql ="";
		parametersDm.executeSQL(sql);
		parametersDm.querySQL(sql);
		return null;
	}

	private HttpPost method = null;
	private HttpClient httpClient = null;
	private int status = 0;
	/**
	 * 调用 API
	 *
	 * @param parameters
	 * @return
	 */
	public String post(String parameters,String apiURL) {
		String body = null;
		logger.info("parameters:" + parameters);
		httpClient = new DefaultHttpClient();
		method = new HttpPost(apiURL);
		if (method != null & parameters != null
				&& !"".equals(parameters.trim())) {
			try {
				// 建立一个NameValuePair数组，用于存储欲传送的参数
				method.addHeader("Content-type","application/json; charset=utf-8");
				method.setHeader("Accept", "application/json");
				method.setEntity(new StringEntity(parameters, Charset.forName("UTF-8")));
				long  startTime = System.currentTimeMillis();
				HttpResponse response = httpClient.execute(method);
				long endTime = System.currentTimeMillis();
				int statusCode = response.getStatusLine().getStatusCode();
				logger.info("statusCode:" + statusCode);
				logger.info("调用API 花费时间(单位：毫秒)：" + (endTime - startTime));
				if (statusCode != HttpStatus.SC_OK) {
					logger.error("Method failed:" + response.getStatusLine());
					status = 1;
				}
				// Read the response body
				body = EntityUtils.toString(response.getEntity());
			} catch (IOException e) {
				// 网络错误
				status = 3;
			} finally {
				logger.info("调用接口状态：" + status);
			}
		}
		return body;
	}

	private class retMessgBean{
	String result=null;
	Map data=null;
		public String getResult() {
			return result;
		}

		public void setResult(String result) {
			this.result = result;
		}

		public Map getData() {
			return data;
		}

		public void setData(Map data) {
			this.data = data;
		}
	}


	public static List<String> getPagingTableSQL(String tableOwner,String tableName,long splitNumber,long total,String columns,String scanTaskId) throws SQLException{
		String strQuery = "";
		if(total<=0){ logger.info("`"+tableOwner+"`.`"+tableName+"`>>数量量为空!");return null; }
		if(splitNumber >= total){//分页数量>=表的总量
			List<String> list = new ArrayList<String>();
			list.add("SELECT " + columns+ " FROM `"+tableOwner+"`.`"+tableName+"` where scan_task_id='"+scanTaskId+"'");
			return list;
		}
		//表需线程数
		long tableThreadNum = 0l;
		if((total%splitNumber)==0){//整除
			tableThreadNum=total / splitNumber;
		}else{//有余+1
			tableThreadNum = (total / splitNumber) + 1;
		}
		List<String> list = new  ArrayList<String>();
		String pageSQL= getPageSQL(tableOwner,tableName,columns,scanTaskId);
		for (int i = 1; i <= tableThreadNum; i++) {
			//String thread_sql ="select " + columns+ " from `"+tableOwner+"`.`"+tableName+ "` limit "+(i-1)*splitNumber+","+splitNumber;
			String 	thread_sql=pageSQL.replace("$OFFSET_START", String.valueOf((i-1)*splitNumber)).replace("$OFFSET_COUNT",String.valueOf(splitNumber));
			//SELECT SCAN_RESULTS_ID,SCAN_TASK_ID,`schema`,tablename,tablename_zh,is_view,view_sql,colname,colname_zh,data_type,is_null,
			// colseq,is_key,is_foreignkey,init_value,length,is_index,index_name,SOURCE_TYPE,DESCRIPTION,ATTRIBUTE10,
			// ATTRIBUTE9,ATTRIBUTE1,ATTRIBUTE2,ATTRIBUTE3,ATTRIBUTE4,ATTRIBUTE5,ATTRIBUTE6,ATTRIBUTE7,ATTRIBUTE8 FROM
			// `tuomin220325`.`hd_scan_sync_results`  AS A  JOIN (SELECT `SCAN_RESULTS_ID` AS SCAN_RESULTS_ID_B  FROM
			// `tuomin220325`.`hd_scan_sync_results` ORDER BY `SCAN_RESULTS_ID`  LIMIT  30,30 ) B ON A.`SCAN_RESULTS_ID`=B.`SCAN_RESULTS_ID_B`
			logger.info("thread_sql==:"+thread_sql);
			list.add(thread_sql);
		}
		return list;
	}

	private static String getPageSQL(String tableOwner,String tableName,String columns,String scanTaskId) {
		boolean flag=false;
		StringBuffer pkSQL=new StringBuffer();
		StringBuffer conditionSQL=new StringBuffer();
		StringBuffer orderSQL=new StringBuffer();

		StringBuffer pageSQL=new StringBuffer();
		pageSQL.append("SELECT ").append(columns)
				.append(" FROM `").append(tableOwner).append("`.`").append(tableName).append("` ");
		TableColumnsTaskMapper tctm = (TableColumnsTaskMapper) SpringUtil.getBean("tableColumnsTaskMapper");
		List<TableColumnsTask> columnList = new ArrayList<TableColumnsTask>();
		TableColumnsTask tablColTask = new TableColumnsTask();
		tablColTask.setColumnName("SCAN_RESULTS_ID");
		tablColTask.setPkFlag("Y");
		columnList.add(tablColTask);
		for(TableColumnsTask columnTask:columnList) {
			if("Y".equals(columnTask.getPkFlag())) {
				pkSQL.append("`").append(columnTask.getColumnName()).append("` AS ").append(columnTask.getColumnName()).append("_B , ");
				orderSQL.append("`").append(columnTask.getColumnName()).append("` , ");
				conditionSQL.append("A.`").append(columnTask.getColumnName()).append("`=B.`").append(columnTask.getColumnName()).append("_B` AND ");
				flag=true;
			}
		}
		if(flag) {
			//有主键
			pageSQL.append(" AS A ")
					.append(" JOIN (SELECT ")
					.append(pkSQL.substring(0, pkSQL.lastIndexOf(",")))
					.append(" FROM `").append(tableOwner).append("`.`").append(tableName).append("`")
					.append(" where scan_task_id='").append(scanTaskId).append("'")
					.append(" ORDER BY ").append(orderSQL.substring(0, orderSQL.lastIndexOf(",")))
					.append(" LIMIT  $OFFSET_START,$OFFSET_COUNT ) B ON ")
					.append(conditionSQL.subSequence(0, conditionSQL.lastIndexOf("AND")));
		}else {
			//无主键
			pageSQL.append(" LIMIT  $OFFSET_START,$OFFSET_COUNT ");

		}

		return pageSQL.toString();

	}

}

