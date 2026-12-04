package com.core.scan;

import com.core.pool.ThreadPool;
import com.core.utils.*;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.greenplum.utils.GPUtils;
import com.hbase.utils.HbaseConnection;
import com.mongodb.utils.MongoDbConnection;
import com.zhhr.controller_http.APIHttpClient;
import com.zhhr.dao.*;
import com.zhhr.entity.*;
import com.zhhr.entity_http.AutoDsdSourceTask;
import com.zhhr.entity_http.InputTask;
import com.zhhr.util.*;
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
import org.xli.dm.model.Parameter;

import java.io.IOException;
import java.io.UnsupportedEncodingException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.SQLException;
import java.text.SimpleDateFormat;
import java.util.*;

/**
 * @author yuwei
 * 
 *         2016-12-15 上午10:54:59
 */

public class SyncScan extends AbstractScanTask{
	private static Logger logger = Logger.getLogger(SyncScan.class);
	private ThreadPool scanThreadPool = null;
	private ScanSyncTaskMapper scanTaskDm=(ScanSyncTaskMapper) SpringUtil.getBean("scanSyncTaskMapper");
	private ScanSyncResultsMapper scanResultDm2=(ScanSyncResultsMapper) SpringUtil.getBean("scanSyncResultsMapper");
	private ParametersMapper parametersDm= (ParametersMapper) SpringUtil.getBean("parametersMapper");
	private ScanSyncTask scanTask;
	private Users users;
	private SourceTargetDef sourceTargetDef;
	public SyncScan(ThreadPool pool, ScanSyncTask task, Users user,
                    SourceTargetDef sourceTargetDef) {
		this.scanThreadPool = pool;
		this.scanTask = task;
		this.users = user;
		this.sourceTargetDef = sourceTargetDef;
	}


	public void scanAndSync(){
		scan();
		sync("FULL");
	}
	/**
	 * 扫描
	 * syncType	同步方式：全量：FULL；增量：ADD
	 */
	public void scan(){
		logger.info(this.scanTask.getScanTaskName()+"扫描开始！！"+this.scanTask.getAttribute10());

		RetMsg retMsg = new RetMsg();

		scanResultDm2.deleteByTaskId(this.scanTask.getScanTaskId());
		logger.info(this.scanTask.getScanTaskName()+"清除同步结果结束！！");

		retMsg = gotoScan2(this.scanTask, this.users, this.sourceTargetDef,"DB", this.scanThreadPool);
		String retCode ="",retMessage ="";
		if(null == retMsg){retMessage = "同步数据失败，返回信息为空！";}else{retMessage=retMsg.getRetMessage();}
		if(null == retMsg){retCode = "9999";}else{retCode= retMsg.getRetCode();}
		if(!retCode.equals("0000")){
			this.scanTask.setStatus(2);
			this.scanTask.setRetmessage(StringUtils.getRetMessage("同步数据失败"+retMessage,100));
			this.scanTask.setEndDate(new Date());
			scanTaskDm.updateByPrimaryKeySelective(this.scanTask);
			return;
		}


	}

	/**
	 * 同步
	 *syncType	同步方式：全量：FULL；增量：ADD
	 */
	public void sync(String tag){
		logger.info(this.scanTask.getScanTaskName()+"扫描结束！！结果：开始同步!");
		scanTaskDm.updateNullScanTaskEndDate(this.scanTask.getScanTaskId());
		//初始化0 执行中1 失败2 成功3 暂停4  停止5
		this.scanTask.setStatus(1);
		//this.scanTask.setRetmessage(StringUtils.getRetMessage("同步数据失败"+retMessage,100));
		this.scanTask.setEndDate(null);
		scanTaskDm.updateByPrimaryKeySelective(this.scanTask);
		List<Map > maps = parametersDm.querySQL("select count(1) as res_count from hd_scan_sync_results where scan_task_id='"+this.scanTask.getScanTaskId()+"'");
		long total=0;
		if(null!=maps && maps.size()>=1){
			total = (long)maps.get(0).get("res_count");
			logger.info(this.scanTask.getScanTaskName()+"同步结束！！结果res_count=：" + total);
		}

		Map retmessage =	shakeHands(this.scanTask,total);
		if(null == retmessage){
			this.scanTask.setStatus(7);
			this.scanTask.setRetmessage("握手返回信息为空！");
			this.scanTask.setEndDate(new Date());
			scanTaskDm.updateByPrimaryKeySelective(this.scanTask);
			return;
		}
		if(null!=retmessage && null!=retmessage.get("result") && retmessage.get("result").equals("Success")){
			logger.info(this.scanTask.getScanTaskName()+"握手成功！");
			//继续
		}else{
			//'状态：0初始化；1执行中；2失败；3成功；4暂停；5停止；6同步成功 7同步失败
			if(null!=retmessage && null!=retmessage.get("result") && retmessage.get("result").equals("Error")){
				this.scanTask.setStatus(7);
				this.scanTask.setRetmessage(StringUtils.getRetMessage("握手失败"+(String)retmessage.get("message"),100));
				this.scanTask.setEndDate(new Date());
				this.scanTask.setSumTotal((int) total);
				scanTaskDm.updateByPrimaryKeySelective(this.scanTask);
				return;
			}else{
				this.scanTask.setStatus(7);
				this.scanTask.setRetmessage("握手返回信息异常！");
				this.scanTask.setEndDate(new Date());
				scanTaskDm.updateByPrimaryKeySelective(this.scanTask);
				return;
			}
		}
		//JSONObject obj = new JSONObject().fromObject(retmessage);//将json字符串转换为json对象
		String tableOwner= ParamUtil.getParamValue("sync_table_owner");
		String tableName="hd_scan_sync_results";
		String sync_split_count = ParamUtil.getParamValue("sync_split_count");
		sync_split_count =  (null == sync_split_count || "".equals(sync_split_count.trim())?"10000":sync_split_count);
		long splitNumber=Long.parseLong(sync_split_count);
		try {
			String columns="SCAN_RESULTS_ID,SCAN_TASK_ID,`schema`,tablename,tablename_zh,is_view,view_sql,colname,colname_zh,data_type," +
					"is_null,colseq,is_key,is_foreignkey,init_value,length,is_index,index_name,SOURCE_TYPE,DESCRIPTION,ATTRIBUTE10,ATTRIBUTE9," +
					"ATTRIBUTE1,ATTRIBUTE2,ATTRIBUTE3,ATTRIBUTE4,ATTRIBUTE5,ATTRIBUTE6,ATTRIBUTE7,ATTRIBUTE8";
			List<String> sqls = getPagingTableSQL( tableOwner, tableName, splitNumber, total,columns,this.scanTask.getScanTaskId());

			if(null == sqls || sqls.size()==0){
				logger.info(this.scanTask.getScanTaskName()+"获取同步结果为null！");
				this.scanTask.setStatus(7);
				this.scanTask.setRetmessage("同步异常：获取同步结果为null！");
				this.scanTask.setEndDate(new Date());
				this.scanTask.setSumTotal((int) total);
				scanTaskDm.updateByPrimaryKeySelective(this.scanTask);
				return;
			}

			int i=0;
			for(String sql:sqls){
				i++;
				List<Map > data =parametersDm.querySQL(sql);
				logger.info(this.scanTask.getScanTaskName()+"data.size()==:"+data.size()+"|sql=:"+sql);
				Map syncMes = syncRun(this.scanTask,data,i,this.scanTask.getAttribute3(),tag);//Attribute3() 为系统三位简称！  tag 同步方式：全量：FULL；增量：ADD
				if(null == syncMes){
					logger.info(this.scanTask.getScanTaskName()+"同步第"+i+"次结果失败！返回信息为空！");
					this.scanTask.setStatus(7);
					this.scanTask.setRetmessage("同步异常："+"返回信息为空！");
					this.scanTask.setEndDate(new Date());
					scanTaskDm.updateByPrimaryKeySelective(this.scanTask);
					return;
				}

				String syncMessage = "";
				syncMessage = (null!= syncMes)?(String)syncMes.get("result"):"otherError";
				logger.info(this.scanTask.getScanTaskName()+"同步第"+i+"返回result="+syncMessage);
				if(null!= syncMes && null!=syncMessage && syncMessage.equals("Success")){
					logger.info(this.scanTask.getScanTaskName()+"同步第"+i+"次结果成功！");
					//成功 的继续
					//{  “result”: “Success”,  "message": "连接成功",“data”:{  "versionId": "版本号",  "savedCount ": 10 } }
					//{  “result”: “Error”, “message”: “概略错误原因”,“data”:{  "versionId": "版本号" } }
				}else{
					//'状态：0初始化；1执行中；2失败；3成功；4暂停；5停止；6同步成功 7同步失败
					if(null!=syncMes &&  null!=syncMessage && syncMessage.equals("Error")){
						logger.info(this.scanTask.getScanTaskName()+"同步第"+i+"次结果失败！"+(String)syncMes.get("message"));
						this.scanTask.setStatus(7);
						this.scanTask.setRetmessage(StringUtils.getRetMessage("同步异常："+(String)syncMes.get("message"),100));
						this.scanTask.setEndDate(new Date());
						this.scanTask.setSumTotal((int) total);
						scanTaskDm.updateByPrimaryKeySelective(this.scanTask);
						return;
					}else{
						logger.info(this.scanTask.getScanTaskName()+"同步第"+i+"次结果失败！返回信息异常！");
						this.scanTask.setStatus(7);
						this.scanTask.setRetmessage("同步异常："+"返回信息异常！");
						this.scanTask.setEndDate(new Date());
						scanTaskDm.updateByPrimaryKeySelective(this.scanTask);
						return;
					}
				}

				if(sqls.size()==i){
					logger.info(this.scanTask.getScanTaskName()+"同步第"+i+"次结果最后一次");
					if(null!= syncMes && syncMessage.equals("Success")){
						//{  “result”: “Success”,  "message": "连接成功",“data”:{  "versionId": "版本号",  "savedCount ": 10 } }
						//{  “result”: “Error”, “message”: “概略错误原因”,“data”:{  "versionId": "版本号" } }
						Map syncDataMap = (Map)syncMes.get("data");
						if(null!= syncDataMap){
							int savedCount =-1;String savedCountStr ="-1";
							 savedCountStr = (String)syncDataMap.get("savedCount");

							logger.info(this.scanTask.getScanTaskName()+"同步第"+i+"次发送的total="+total+"|savedCount=:"+savedCountStr);

							savedCount = (null ==savedCountStr)?-1:Integer.parseInt(savedCountStr);

							if(savedCount==total){
								logger.info(this.scanTask.getScanTaskName()+"同步第"+i+"次发送的数量与保存的数量一致");
								//发送的数量与保存的数量一致
								this.scanTask.setStatus(6);
								this.scanTask.setRetmessage("同步成功！");
								this.scanTask.setCompleteTotal(savedCount);
								this.scanTask.setEndDate(new Date());
								scanTaskDm.updateByPrimaryKeySelective(this.scanTask);
								return;
							}else{
								logger.error(this.scanTask.getScanTaskName()+"同步第"+i+"次发送的数量与保存的不一致");

								this.scanTask.setStatus(7);
								this.scanTask.setRetmessage(StringUtils.getRetMessage("同步异常："+"发送的与保存的数量不一致！保存savedCount【"+savedCount+"]同步total["+total+"]",100));
								this.scanTask.setCompleteTotal(null == syncDataMap.get("savedCount") ?-1:(int)syncDataMap.get("savedCount"));
								this.scanTask.setEndDate(new Date());
								scanTaskDm.updateByPrimaryKeySelective(this.scanTask);
								return;
							}
						}else{
							this.scanTask.setStatus(7);
							this.scanTask.setRetmessage("同步异常："+"返回信息异常！");
							this.scanTask.setEndDate(new Date());
							scanTaskDm.updateByPrimaryKeySelective(this.scanTask);
							return;
						}
					}

				}

				logger.info(this.scanTask.getScanTaskName()+"同步第"+i+"次结果："+syncMes);
			}
		} catch (SQLException throwables) {
			throwables.printStackTrace();
		}
		//parametersDm.
	//	logger.info(this.scanTask.getScanTaskName()+"同步结束！！结果：" + retCode + ";" + retMessage);
	//	UbLogUtils.insertUbLog(users,String.format("同步[%s],结果[%s];[%s]",scanTask.getScanTaskName(),retCode, retMessage));
	}

	//syncType	同步方式：全量：FULL；增量：ADD
	public void run(){
		String tag = this.scanTask.getAttribute10();
		logger.info(this.scanTask.getScanTaskName()+"同步开始！！"+tag);
		if("scan".equals(tag)){//扫描
			scan();
		}else if("sync".equals(tag)){//同步
			sync("FULL");
		}else if("add_sync".equals(tag)){//同步
			sync("ADD");
		}else if("scanAndSync".equals(tag)){//扫描加同步
			scanAndSync();
		}
	}



	public static void main(String[] args) {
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
		JsonObject head = new JsonObject();
		JsonObject body = new JsonObject();
		body.addProperty("versionId", scanTask.getScanNo());
		body.addProperty("timestamp", System.currentTimeMillis());
		body.addProperty("total", total);
		head.addProperty("consumerId", "DDP001");
		String randomUUID = java.util.UUID.randomUUID().toString();
		String tranCodeRandomUUID = randomUUID.substring(0,9);
		head.addProperty("tranCode", "DDP"+tranCodeRandomUUID);
		head.addProperty("versionId", scanTask.getScanNo());
		SimpleDateFormat format = new SimpleDateFormat("yyyyMMdd");
		SimpleDateFormat format2 = new SimpleDateFormat("HHmmss");
		String formattedDate = format.format(new Date());
		String formattedTime = format2.format(new Date());
		head.addProperty("tranDate",formattedDate);
		String randomUUID2 = java.util.UUID.randomUUID().toString();
		head.addProperty("consumerSeqNo","A"+"DDP001"+randomUUID2.substring(0,1));
		head.addProperty("tranTimestamp",formattedTime);
		head.addProperty("areaCode","0000");
		j.add("head",head);
		j.add("body", body);
		Map<String, String> mapHead = new HashMap<>();
		mapHead.put("OrigSender","DDP001");
		mapHead.put("ctrlbits","00004000");
		mapHead.put("AreaCode","0000");
		mapHead.put("versionid",scanTask.getScanNo());

		String retMessage  = ac.post(j.toString(),mapHead);

		logger.info(scanTask.getScanTaskName()+"返回握手信息："+retMessage);
		JSONObject object = new JSONObject().fromObject(retMessage);
		if (retMessage!=null){
			retMessage = object.getString("body");
		}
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
		//String apiURL = ParamUtil.getParamValue("sync_run_url")+"?SYSCODE="+SYSCODE+"&syncType="+tag+"&versionId="+versionId+"&sendCount="+sendCount;
		String apiURL = ParamUtil.getParamValue("sync_run_url");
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
		JsonObject jsonObject = new JsonObject();
		JsonObject body = new JsonObject();
		JsonObject head = new JsonObject();
		body.addProperty("versionId",versionId);
		body.addProperty("sysCode",SYSCODE);
		body.addProperty("sendCount",sendCount);
		body.addProperty("syncType",tag);
		body.add("reqList",arry);

		head.addProperty("consumerId", "DDP001");
		String randomUUID = java.util.UUID.randomUUID().toString();
		String tranCodeRandomUUID = randomUUID.substring(0,9);
		head.addProperty("tranCode", "DDP"+tranCodeRandomUUID);
		head.addProperty("versionId", scanTask.getScanNo());
		SimpleDateFormat format = new SimpleDateFormat("yyyyMMdd");
		SimpleDateFormat format2 = new SimpleDateFormat("HHmmss");
		String formattedDate = format.format(new Date());
		String formattedTime = format2.format(new Date());
		head.addProperty("tranDate",formattedDate);
		String randomUUID2 = java.util.UUID.randomUUID().toString();
		head.addProperty("consumerSeqNo","A"+"DDP001"+randomUUID2.substring(0,1));
		head.addProperty("tranTimestamp",formattedTime);
		head.addProperty("areaCode","0000");

		jsonObject.add("head",head);
		jsonObject.add("body", body);

		Map<String, String> mapHead = new HashMap<>();
		mapHead.put("OrigSender","DDP001");
		mapHead.put("ctrlbits","00004000");
		mapHead.put("AreaCode","0000");
		mapHead.put("versionid",scanTask.getScanNo());
		String retMessage  = ac.post(jsonObject.toString(),mapHead);
		logger.info(scanTask.getScanTaskName()+"返回第"+i+"次同步信息："+retMessage);
		JSONObject object = new JSONObject().fromObject(retMessage);
		if (retMessage!=null){
			retMessage = object.getString("body");
		}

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

	protected RetMsg gotoScan2(ScanSyncTask scanTask,Users users,SourceTargetDef sourceTargetDef,String mediaType,ThreadPool scanThreadPool){
		scanTaskDm.updateNullScanTaskEndDate(scanTask.getScanTaskId());
		RetMsg retMsg = new RetMsg();
		int businessType = scanTask.getBusinessType();//扫描业务类型:1通过数据扫描;2通过列名全匹配扫描;3通过列名模糊匹配扫描;4全表扫描;5全表匹配;6部分数据匹配率
		retMsg = goDBScan3(scanTask,users,sourceTargetDef,scanThreadPool,null);
		//	CREATETARGETTB
		String retCode = retMsg.getRetCode();
		String retMessage = retMsg.getRetMessage();
		logger.info("---retMessage=:"+retMessage);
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
	protected RetMsg goDBScan3(ScanSyncTask scanTask,Users users,SourceTargetDef sourceTargetDef,ThreadPool scanThreadPool,String realPath){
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
		try {
			sourceConn = conBro.makeConnection(sourceTargetId,"");
		} catch (Exception e2) {
			logger.error(scanTask.getScanTaskName()+dbType+"_retCode=9999;retMessage=获取源数据库连接失败:"+e2.getMessage());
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
		try{
			return scanByCount2(dbType,scanTask,retMsg,userId,scanTaskId,owners,sourceConn,sourceTargetId,scanThreadPool);
		}catch(Exception e){
			retMsg.setRetCode("9999");
			retMsg.setRetMessage(scanTask.getScanTaskName()+"同步异常:"+e.getMessage());
			logger.error(scanTask.getScanTaskName()+dbType+"_同步异常:"+e.getMessage());
			return retMsg;
		}finally{
			try {
				sourceConn.close();
			} catch (SQLException e) {
				logger.error(scanTask.getScanTaskName()+"数据连接关闭异常::"+e.getMessage());
				e.printStackTrace();
			}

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
	protected RetMsg scanByCount2(String dbType,ScanSyncTask scanTask,RetMsg retMsg,
								 String userId,String scanTaskId,String[] owners,Connection sourceConn,
								  String sourceTargetId,ThreadPool  scanThreadPool){
		Helper helper = new Helper();
		String queryTabsSQL = helper.getSqlByActivityKey(dbType, "GET_TABS_BY_OWNER_SYNC");//通过表用户获取表名
		String queryColsSQL = helper.getSqlByActivityKey(dbType, "GET_TABLE_COLUMNS_MSG_SYNC");//通过表名获取列信息


		if(null == queryTabsSQL ){
			retMsg.setRetCode("9998");
			retMsg.setRetMessage(dbType+"通过表用户获取表名SQL为空！");
			logger.error(scanTask.getScanTaskName()+dbType+"通过表用户获取表名SQL为空！");
			return retMsg;
		}
		if(null == queryColsSQL){
			retMsg.setRetCode("9997");
			retMsg.setRetMessage(dbType+"通过表名获取列信息SQL为空！");
			logger.error(scanTask.getScanTaskName()+dbType+"通过表名获取列信息SQL为空！");
			return retMsg;
		}
		String queryTabSql = null;
		String queryColSql = null;
		List<LinkedHashMap<String, String>> tabs = null;
		List<LinkedHashMap<String,String>> cols = null;
		if(null!=owners && owners.length>=1){
			for(String owner:owners){
				queryTabSql = queryTabsSQL.replace("$OWNER",owner);
				try {
				//	tabs = DBUtils.queryListString(queryTabSql, sourceConn);
					logger.info(this.scanTask.getScanTaskName()+"==:"+queryTabSql);
					tabs = DBUtils.queryListMapMs(queryTabSql, sourceConn);
				} catch (SQLException throwables) {
					throwables.printStackTrace();
					retMsg.setRetCode("9999");
					logger.error(scanTask.getScanTaskName()+dbType+"同步异常:"+throwables.getMessage());
					retMsg.setRetMessage("同步异常:"+throwables.getMessage());
					return retMsg;
				}
				logger.info(this.scanTask.getScanTaskName()+">>>tabs==:"+ tabs);
				for(LinkedHashMap tableMap:tabs){
					String tablename = (String)tableMap.get("TABLE_NAME");

					queryColSql = queryColsSQL.replace("$OWNER", owner).replace("$TABLENAME", tablename);

					//select COLUMN_NAME as "columnname",DATA_TYPE,data_size DATA_LENGTH,'N' NULLABLE,'N' pk_column
					//from V$USER_TAB_COLUMNS where SCHEMA_name='CDM' and table_name='I_M_DSM_A_DERIV_INDEX_STAT_M'
					logger.info(this.scanTask.getScanTaskName()+">>>tablename==:"+ tablename+"|queryColSql=:"+queryColSql);
					try {
						cols = DBUtils.queryListMapMs(queryColSql, sourceConn);
					} catch (SQLException throwables) {
						throwables.printStackTrace();
						retMsg.setRetCode("9999");
						retMsg.setRetMessage("同步异常:"+throwables.getMessage());
						logger.error(scanTask.getScanTaskName()+dbType+"同步异常:"+throwables.getMessage());
						return retMsg;
					}
					int i=0;
					for(LinkedHashMap col:cols){
						i++;
//						logger.info(this.scanTask.getScanTaskName()+">>owner=:"+owner+">tablename==:"+tablename+"==col=:"+col.toString());
						insertUnmatchResult2( col, owner, tablename,
								scanTask,i,tableMap,dbType);
					}

				}

			}
		}else{
			retMsg.setRetCode("9999");
			retMsg.setRetMessage("同步异常:库名为空！");
			logger.error(scanTask.getScanTaskName()+dbType+"同步异常:库名为空！");
			return retMsg;
		}
//tabs = DBUtils.queryListString(querySql, sourceConn);
		//queryTabsSQL = helper.getSqlByActivityKey(dbType, "GET_TABS_BY_OWNER");//通过表用户获取表名
		////sourceDataList = DBUtils.queryListMap(querySql,sourceConn);
		retMsg.setRetCode("0000");
		retMsg.setRetMessage("同步的扫描完成!");
		logger.info(scanTask.getScanTaskName()+dbType+"同步的扫描完成!");
		return retMsg;
	}

	/**
	 * 数据库插入非敏感字段
	 * @param map
	 * @param owner
	 * @param tableName
	 * @param comMap
	 * @throws DataAccessException
	 */
	public void insertUnmatchResult2(LinkedHashMap<String,String> cols,String owner,String tableName,
									ScanSyncTask scanSyncTask,int colseq,Map tabMap,String dbType)throws DataAccessException{
		Date creationDate = new Date();
		String taskId = scanSyncTask.getScanTaskId();
		String create_by = scanSyncTask.getCreatedBy();
			ScanSyncResults scanResults = new ScanSyncResults();
			//column_id=4, column_name=dfspace, data_type=bigint, data_length=null, nullable=YES, pk_column=NO
String colname = cols.get("COLNAME"),data_type=cols.get("DATA_TYPE"),nullable=cols.get("IS_NULL"),pk_column=cols.get("IS_KEY")
	,data_length =cols.get("LENGTH"),is_null = cols.get("IS_NULL"),index_name=cols.get("INDEX_NAME"),colseq1=cols.get("COLSEQ"),
	fk_column=cols.get("IS_FOREIGNKEY"), COLNAME_ZH = cols.get("COLNAME_ZH"),INIT_VALUE=cols.get("INIT_VALUE"),data_scale=cols.get("DATA_SCALE");
		data_length = (null==data_length||"".equals(data_length.trim())?"0":data_length);
		colseq =("N".equals(colseq1))?colseq:Integer.parseInt(colseq1);
//			logger.info("owner=:"+owner+"|tableName=:"+tableName+"|colname=:"+colname+"|data_type=:"+data_type+"|data_length=:"+data_length);

		/*schema  库名，tablename 表英文名，tablename_zh 表中文名，is_view 视图则选“YES”，非视图选“NO”,
view_sql 视图sql，colname 字段英文名，colname_zh字段中文名，data_type	数据类型，is_null 字段可空“YES”不可空“NO”
colseq	字段顺序号，is_key是否主键“YES”，“NO”，is_foreignkey 是否主键“YES”，“NO”，init_value  初始值
length	长度，is_index	是否为索引“YES”，“NO”，index_name	索引名称*/

		if("AS400".equals(dbType)){//AS400
//select table_name,TABLE_SCHEMA,index_name,column_names from QSYS2.SYSINDEXSTAT where table_name ='IBMSNAP_UOW' and TABLE_SCHEMA ='ASN'

		}else if("SQLSERVER".equals(dbType)){
		//	select * from sys.index_columns
		//	select * from sys.indexes
		}else if("GREENPLUM".equals(dbType)){
			//select * from information_schema.key_column_usage
			//
		}

		try{
			scanResults.setScanTaskId(taskId);
			scanResults.setColname(colname);
			scanResults.setSchema(owner);
			scanResults.setCreatedBy(scanSyncTask.getCreatedBy());
			scanResults.setCreationDate(new Date());
			scanResults.setTablename(tableName);
			scanResults.setDataType(data_type);
			scanResults.setInitValue(INIT_VALUE);
			scanResults.setLength(Integer.parseInt(data_length));
			scanResults.setIsNull(("Y".equals(nullable)?"YES":"NO"));
			COLNAME_ZH = StringUtils.getRetMessage(COLNAME_ZH,300);
			scanResults.setColnameZh(COLNAME_ZH);
			scanResults.setIsKey((null==pk_column||"".equals(pk_column)?"NO":"YES"));
			scanResults.setIsForeignkey((null==fk_column||"".equals(fk_column)?"NO":"YES"));
			scanResults.setScanResultsId(UUIDUtil.getUUID());
			String TABLENAME_ZH = (String)tabMap.get("TABLENAME_ZH");
			TABLENAME_ZH = StringUtils.getRetMessage(TABLENAME_ZH,80);
			scanResults.setTablenameZh(TABLENAME_ZH);
			scanResults.setIsView((String)tabMap.get("IS_VIEW"));
			scanResults.setViewSql((String)tabMap.get("VIEW_SQL"));
			scanResults.setColseq(colseq);
			scanResults.setIndexName(index_name);
			scanResults.setAttribute2(data_scale);
			scanResults.setIsIndex((null==index_name||"".equals(index_name)?"NO":"YES"));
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

