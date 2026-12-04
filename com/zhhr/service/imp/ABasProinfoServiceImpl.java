package com.zhhr.service.imp;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import javax.annotation.Resource;
import javax.jdo.annotations.Transactional;

import com.zhhr.vo.VPVo;
import com.zhhr.vo.VProjectInfo;
import net.sf.json.JSONArray;
import org.apache.log4j.Logger;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.PropertySource;
import org.springframework.context.support.PropertySourcesPlaceholderConfigurer;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.sinohuarui.utils.DateUtil;
import com.zhhr.dao.ABasProinfoMapper;
import com.zhhr.dao.ParametersMapper;
import com.zhhr.entity.ABasProinfo;
import com.zhhr.service.ABasProinfoService;
import com.zhhr.util.HttpUtils;
@Service("ABasProinfoService")
@PropertySource("classpath:./common.properties")
public class ABasProinfoServiceImpl implements ABasProinfoService {
	
	private Logger logger = Logger.getLogger(getClass());

	@Resource
	private ABasProinfoMapper aBasProinfoMapper;
	private final String PARAM_CODE = "ADD_VP_A_BAS_PROINFO";
	private final String PRO_STATUS="1";
	@Resource
	private ParametersMapper parametersMapper;

	@Bean
	public static PropertySourcesPlaceholderConfigurer propertySourcesPlaceholderConfigurer(){
		return new PropertySourcesPlaceholderConfigurer();
	}
	
	@Override
	@Transactional
	@Scheduled(cron="${jobs.runTime}")
	//@Scheduled(cron="0 0 22 ? * TUE")
	public void batchUpdateABasProinfo() {
//		System.out.println(runTime);
//		logger.info("VP项目同步!");
		if(true){
			return;
		}
		 Calendar c = Calendar.getInstance();
		 SimpleDateFormat sdf = new SimpleDateFormat("EEEE",Locale.ENGLISH);
		 String week = sdf.format(c.getTime());
		
		SimpleDateFormat sdf1 = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
		String date = sdf1.format(new Date());
		
		SimpleDateFormat sdf2 = new SimpleDateFormat("HH:mm");
		String date2 = sdf2.format(new Date());
		
		//logger.info("VP项目同步！week=:"+week+"|date="+date+"|date2="+date2);
		
		String vpdate = parametersMapper.getValueByCode("VPDATE");
		
		String vpDate1 = vpdate.split("\\|")[0];
		String vpDate2 = vpdate.split("\\|")[1];
		
		//
		
		if((week).equals(vpDate1) && date2.equals(vpDate2)){
			logger.info("VP项目同步！vpDate1=:"+vpDate1+"|vpDate2="+vpDate2);
			logger.info("ABasProinfoServiceImpl batchUpdateABasProinfo to go");
		}else{
			return ;
		}
		
		
		//根据code 查询value
		String urlValue = parametersMapper.getValueByCode(PARAM_CODE);
		//根据请求地址获取html内容
		HttpUtils httpUtils=new HttpUtils();
		String context=httpUtils.sendGet(urlValue, new HashMap<String, String>());
		logger.info(context);
		ArrayList<JSONObject> objectList=JSON.parseObject(context, ArrayList.class);
	
		/**
		 * 解析url返回的内容 ，使用fastjosn转换成对象。
		 */
		List<ABasProinfo> aBasProinfos=new ArrayList<ABasProinfo>();		
		String[] xmCodes=new String[objectList.size()];
		int i=0;
		for (JSONObject jsonObject : objectList) {			
			ABasProinfo aBasProinfo=new ABasProinfo();
			aBasProinfo.setId(jsonObject.getInteger("id"));
			aBasProinfo.setXmcode(jsonObject.getString("prj_code"));
			aBasProinfo.setXmname(jsonObject.getString("prj_name"));
			aBasProinfo.setCreatename(jsonObject.getString("rsv_str2"));
			aBasProinfo.setCreatetime(DateUtil.getCurrenDateTime());
			aBasProinfo.setProStatus(PRO_STATUS);
			aBasProinfos.add(aBasProinfo);
			xmCodes[i]=jsonObject.getString("prj_code");
			i++;
		}
		/**
		 * DB的数据
		 */
		//List<ABasProinfo> dbABasProinfos=aBasProinfoMapper.findABasProinfoByIds(ids);
		List<ABasProinfo> dbABasProinfos=aBasProinfoMapper.findABasProinfoByXmCodes(xmCodes);
		Map<String, ABasProinfo> oldABasProinfosMap=new HashMap<String, ABasProinfo>();
		for (ABasProinfo aBasProinfo : dbABasProinfos) {
			oldABasProinfosMap.put(aBasProinfo.getXmcode(), aBasProinfo);
		}
		/**
		 * 存储修改和新增的对象
		 */
		List<ABasProinfo> insertABasProinfos=new ArrayList<ABasProinfo>();
		List<ABasProinfo> updateABasProinfos=new ArrayList<ABasProinfo>();
		for (ABasProinfo aBasProinfo : aBasProinfos) {
			ABasProinfo oldABasProinfo=oldABasProinfosMap.get(aBasProinfo.getXmcode());
			if(oldABasProinfo==null){
				insertABasProinfos.add(aBasProinfo);
			}else{
				if(!newOldEquals(aBasProinfo,oldABasProinfo)){
					/*update a_bas_proinfo set XMCODE= #{item.xmcode,jdbcType=VARCHAR},
					XMNAME=#{item.xmname,jdbcType=VARCHAR},
					REMARKS=#{item.remarks,jdbcType=VARCHAR},
					PRO_STATUS=#{item.proStatus,jdbcType=VARCHAR}
					where id=#{item.id,jdbcType=VARCHAR}*/
					logger.info("Xmcode()=:"+aBasProinfo.getXmcode()+"|Xmname()=:"+aBasProinfo.getXmname()
					+"|Remarks()=:"+aBasProinfo.getRemarks()+"|ProStatus()"+aBasProinfo.getProStatus()+"|Id():"+aBasProinfo.getId()
					);
					updateABasProinfos.add(aBasProinfo);
				}
			}			
		}
		/**
		 * 判断新增和修改的操作
		 */
		if(!insertABasProinfos.isEmpty()){
			int rownumeber = aBasProinfoMapper.batchInsertABasProinfo(insertABasProinfos);
			logger.info("新增数量"+rownumeber);

		}
		if(!updateABasProinfos.isEmpty()){
			int rownumeber = aBasProinfoMapper.batchUpdateABasProinfo(updateABasProinfos);
			logger.info("修改数量"+rownumeber);
		}
	}
	
	
	public boolean newOldEquals(ABasProinfo aBasProinfoNew,ABasProinfo other) {
		if (aBasProinfoNew == other)
			return true;
		if (other == null||aBasProinfoNew==null)
			return false;
		if (aBasProinfoNew.getClass() != other.getClass())
			return false;
		if (aBasProinfoNew.getCreatename() == null) {
			if (other.getCreatename() != null)
				return false;
		} else if (!aBasProinfoNew.getCreatename().equals(other.getCreatename()))
			return false;
		if (aBasProinfoNew.getId() == null) {
			if (other.getId() != null)
				return false;
		} else if (!aBasProinfoNew.getId().equals(other.getId() ))
			return false;
		if (aBasProinfoNew.getProStatus() == null) {
			if (other.getProStatus() != null)
				return false;
		} else if (!aBasProinfoNew.getProStatus().equals(other.getProStatus()))
			return false;
		if (aBasProinfoNew.getXmcode() == null) {
			if (other.getXmcode() != null)
				return false;
		} else if (!aBasProinfoNew.getXmcode().equals(other.getXmcode()))
			return false;
		if (aBasProinfoNew.getXmname() == null) {
			if (other.getXmname() != null)
				return false;
		} else if (!aBasProinfoNew.getXmname().equals(other.getXmname()))
			return false;
		return true;
	}
	
	public static void main(String[] arg){
//根据code 查询value
		//String urlValue = parametersMapper.getValueByCode(PARAM_CODE);
		String urlValue = "http://10.56.86.235:80/vpgatway/almprovider/JTM/0001/tesprj001";
		//根据请求地址获取html内容
		HttpUtils httpUtils=new HttpUtils();
		String token="mask08_60ccaba5-9052-4ee7-8f55-9649430d9f68";

		String context=httpUtils.sendPostVP(urlValue, null,token);
		//System.out.println(context);
		VPVo objectList=JSON.parseObject(context, VPVo.class);
		//System.out.println(objectList.getBody().toString());
		Map body = objectList.getBody();
		Map head = objectList.getHead();
		/*consumerId String 请求⽅标识
		consumerSeqNo String 响应唯⼀流⽔号
		retCode String 返回报⽂响应码，00000代 表业务处理正确
		retMsg string 返回报⽂消息*/

		System.out.println(head.get("retCode"));
		System.out.println(head.get("retMsg"));
		List<VProjectInfo> projectInfoList = (List<VProjectInfo>)body.get("projectInfoList");
		objectList.getBody().get("projectInfoList");

		Map<String,String> oldProjectMap = new HashMap<String,String>();

		Map<String,String> oldtechnicalManagerMap = new HashMap<String,String>();


		Map<String,VProjectInfo> addProjectMap = new HashMap<String,VProjectInfo>();
		Map<String,VProjectInfo> updateProjectMap = new HashMap<String,VProjectInfo>();

		if(null!=projectInfoList){
			for(VProjectInfo  po: projectInfoList){
				//创建、启动和实施
				//451-启动；484-实施；487-结项；1726-创建；485-暂停；2182-取消；2469-终⽌；
				String code = po.getProjectCode(),id = po.getId(),name = po.getProjectName(),sa = po.getRsvStr2(),testManager= po.getTestManager(),
						testPrincipal = po.getTestPrincipal(),exploitPrincipal = po.getExploitPrincipal(),technicalManager = po.getTechnicalManager(),
						statusId = po.getStatusId();

				if(!"451".equals(statusId) && !"1726".equals(statusId) && !"484".equals(statusId)){
					continue;
				}

// rsvStr2 ;//SA testManager;//测试经理 testPrincipal;//测试负责⼈ exploitPrincipal;//开发负责⼈ technicalManager;//技术经理
				if("P20230620000004".equals(code) ||"P20230506000008".equals(code) ){
					continue;
				}
				oldtechnicalManagerMap.put(code,technicalManager);
				oldProjectMap.put(code,name);
			//	System.out.println(id+"|"+code+"|"+name+"|statusId=:"+statusId+"|AS="+sa+"|testManager=:"+testManager+"|testPrincipal=:"+testPrincipal+"|exploitPrincipal=:"+exploitPrincipal+"|technicalManager=:"+technicalManager);
			}
		}
		oldProjectMap.put("P20230105000002","首次上线测试01");
		oldProjectMap.put("P20231115001018","北京银行济南分行账户风险排查智能管理系统支持项目Update");
		oldProjectMap.put("P20231201001001","北京银行批流一体计算平台功能升级项目Update");

		for(Map.Entry<String,String> entry:oldProjectMap.entrySet()){
			String proName = entry.getValue();
			String proCode = entry.getKey();
		}

		for(VProjectInfo  po: projectInfoList){
			String 	statusId = po.getStatusId();
			if(!"451".equals(statusId) && !"1726".equals(statusId) && !"484".equals(statusId)){
				continue;
			}

			String porName = oldProjectMap.get(po.getProjectCode());

			String oldtechnicalManager = oldtechnicalManagerMap.get(po.getProjectCode());
			if(null == porName){
				System.out.println("需新增=："+po.getProjectCode()+"|"+po.getProjectName()+"|技术经理=："+oldtechnicalManager+"|技术经理3=："+po.getTechnicalManager()+"|状态=："+po.getStatusId());
				addProjectMap.put(po.getProjectCode(),po);
			continue;
			}
			if(!porName.equals(po.getProjectName())  || null == po.getTechnicalManager() || !oldtechnicalManager.equals(po.getTechnicalManager())){
				System.out.println("需更新=："+po.getProjectCode()+"|旧的项目名=："+porName+"|新的项目名=:"+po.getProjectName()+"|技术经理=："+oldtechnicalManager+"|技术经理3=："+po.getTechnicalManager()+"|状态=："+po.getStatusId());
				updateProjectMap.put(po.getProjectCode(),po);
				continue;
			}

		}

		/*for (JSONObject jsonObject : objectList) {
			ABasProinfo aBasProinfo=new ABasProinfo();
			System.out.println("retCode==:"+jsonObject.getString("retCode"));
		*//*	aBasProinfo.setId(jsonObject.getInteger("id"));
			aBasProinfo.setXmcode(jsonObject.getString("prj_code"));
			aBasProinfo.setXmname(jsonObject.getString("prj_name"));
			aBasProinfo.setCreatename(jsonObject.getString("rsv_str2"));
			aBasProinfo.setCreatetime(DateUtil.getCurrenDateTime());*//*
			//aBasProinfo.setProStatus(PRO_STATUS);
			//aBasProinfos.add(aBasProinfo);
			//xmCodes[i]=jsonObject.getString("prj_code");
			//i++;
		}*/

		/*String vpdate = "aaa|222";
		String vpDate1 = vpdate.split("|")[0];
		System.out.println(vpDate1);*/
	}


	/**
	 * 批量添加
	 */
	public int batchInsertSelective(List<VProjectInfo> list) {
//select keyvalue from keytable where keyname='a_bas_proinfo.id'
//update keytable set keyvalue=80010002 where keyname='a_bas_proinfo.id' and keyvalue=80010001
		List<ABasProinfo> listNew = new ArrayList<ABasProinfo>();


		if(null!=list && list.size()>=1) {
			for (VProjectInfo vPo : list) {
				ABasProinfo aPo = new ABasProinfo();
				aPo.setJzc_id(vPo.getId());
				aPo.setRsvStr2_SA(vPo.getRsvStr2());
				aPo.setClassId(vPo.getClassId());
				aPo.setExploitPrincipal(vPo.getExploitPrincipal());
				aPo.setParentProjectCode(vPo.getParentProjectCode());
				aPo.setProjectType(vPo.getProjectType());
				aPo.setParentProjectCode(vPo.getParentProjectCode());
				aPo.setPlanEndDate(vPo.getPlanEndDate());
				aPo.setPlanStartDate(vPo.getPlanStartDate());
				aPo.setStatusId(vPo.getStatusId());
				aPo.setTechnicalManager(vPo.getTechnicalManager());
				aPo.setTestManager(vPo.getTestManager());
				aPo.setTestPrincipal(vPo.getTestPrincipal());
				aPo.setPmoLeaderCode(vPo.getPmoLeaderCode());
				aPo.setXmcode(vPo.getProjectCode());
				aPo.setXmname(vPo.getProjectName());
				aPo.setProStatus("1");
				List<Map>  keyList =	parametersMapper.querySQL("select keyvalue from keytable where keyname='a_bas_proinfo.id'");
				int id = (Integer)keyList.get(0).get("keyvalue");
				parametersMapper.executeSQL("update keytable set keyvalue="+(id+1)+" where keyname='a_bas_proinfo.id' and keyvalue="+id);
				aPo.setId(id+1);
				aPo.setCreatetime(DateUtil.getCurrenDateTime());
				aPo.setEndDate(vPo.getEndDate());
				listNew.add(aPo);
			}
		}

		if(null!=listNew && listNew.size()>=1){
			return aBasProinfoMapper.jzcBatchInsertABasProinfo(listNew);
		}else{
			return 0;
		}

	}

	/**
	 * 批量添加
	 */
	public int batchUpdateSelective(List<VProjectInfo> list) {
		List<ABasProinfo> listNew = new ArrayList<ABasProinfo>();

		if(null!=list && list.size()>=1){
			for(VProjectInfo vPo:list){
				ABasProinfo aPo = new ABasProinfo();
				aPo.setJzc_id(vPo.getId());aPo.setRsvStr2_SA(vPo.getRsvStr2());aPo.setClassId(vPo.getClassId());aPo.setExploitPrincipal(vPo.getExploitPrincipal());
				aPo.setParentProjectCode(vPo.getParentProjectCode());aPo.setProjectType(vPo.getProjectType());aPo.setParentProjectCode(vPo.getParentProjectCode());
				aPo.setPlanEndDate(vPo.getPlanEndDate());aPo.setPlanStartDate(vPo.getPlanStartDate());aPo.setStatusId(vPo.getStatusId());
				aPo.setTechnicalManager(vPo.getTechnicalManager());aPo.setTestManager(vPo.getTestManager());aPo.setTestPrincipal(vPo.getTestPrincipal());
				aPo.setPmoLeaderCode(vPo.getPmoLeaderCode());aPo.setXmcode(vPo.getProjectCode());aPo.setXmname(vPo.getProjectName());aPo.setEndDate(vPo.getEndDate());
				logger.info("更新Code=:"+vPo.getProjectCode()+"|tName=:"+vPo.getProjectName()+"vPo.getId()=:"+vPo.getId());
				listNew.add(aPo);
				//aBasProinfoMapper.jzcBatchUpdateABasProinfo(listNew);
				//listNew = new ArrayList<ABasProinfo>();
			}

			aBasProinfoMapper.jzcBatchUpdateABasProinfo(listNew);

			return 1;
		}else{
			return 0;
		}


	}

	/**
	 * 查询
	 * @param taskId
	 * @return
	 */
	public List<ABasProinfo> findABasProinfoAll() {
		return aBasProinfoMapper.findABasProinfoAll();
	}

}
