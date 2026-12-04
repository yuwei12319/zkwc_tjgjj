package com.zhhr.controller.sys;

import com.alibaba.fastjson.JSON;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.zhhr.controller.BaseController;
import com.zhhr.entity.ABasProinfo;
import com.zhhr.entity.Dictionary;
import com.zhhr.entity.Users;
import com.zhhr.service.ABasProinfoService;
import com.zhhr.service.DictionaryService;
import com.zhhr.util.*;
import com.zhhr.vo.VPVo;
import com.zhhr.vo.VProjectInfo;
import org.apache.log4j.Logger;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import javax.annotation.Resource;
import java.io.IOException;
import java.io.UnsupportedEncodingException;
import java.util.*;

@Controller
@RequestMapping("/sys/proinfo")
public class AbasProinfoController extends BaseController {
	private static Logger logger = Logger.getLogger(AbasProinfoController.class);
	private static final long serialVersionUID = -2090933477835870700L;
	@Resource
	private ABasProinfoService ABasProinfoService;



	// 添加父节点系统字典参数
	@RequestMapping("/syncPorInfo")
	public void syncPorInfo() {
		logger.info("京征程项目信息同步开始！");
		try{
			List<ABasProinfo> oldProjectInfoList =	ABasProinfoService.findABasProinfoAll();
			//String urlValue = "http://10.56.86.235:80/vpgatway/almprovider/JTM/0001/tesprj001";
			String urlValue = ParamUtil.getParamValue("JZC_URL");

			//根据请求地址获取html内容
			HttpUtils httpUtils=new HttpUtils();
			String token=ParamUtil.getParamValue("JZC_TOKEN");
			String context=httpUtils.sendPostVP(urlValue, null,token);
			//System.out.println(context);
			VPVo objectList= JSON.parseObject(context, VPVo.class);
			//System.out.println(objectList.getBody().toString());
			Map body = objectList.getBody();
			Map head = objectList.getHead();
		/*consumerId String 请求⽅标识
		consumerSeqNo String 响应唯⼀流⽔号
		retCode String 返回报⽂响应码，00000代 表业务处理正确
		retMsg string 返回报⽂消息*/
			logger.info(head.get("retCode"));
			logger.info(head.get("retMsg"));
			List<VProjectInfo> projectInfoList = (List<VProjectInfo>)body.get("projectInfoList");
			//objectList.getBody().get("projectInfoList");
			Map<String,String> oldProjectMap = new HashMap<String,String>();//脱敏库中保存的项目编号，项目名称
			Map<String,String> oldtechnicalManagerMap = new HashMap<String,String>();//脱敏库中保存的项目编号，技术经理id
            Map<String,String> oldStatusMap = new HashMap<String,String>();//脱敏库中保存的项目编号，状态
			Map<String,String> oldEndDateMap = new HashMap<String,String>();//脱敏库中保存的项目编号，结项日期
			Map<String,VProjectInfo> addProjectMap = new HashMap<String,VProjectInfo>();
			Map<String,VProjectInfo> updateProjectMap = new HashMap<String,VProjectInfo>();

			List addProjectList = new ArrayList<VProjectInfo>();//添加的项目S
			List updateProjectList = new ArrayList<VProjectInfo>();//更新的项目S

			if(null!=oldProjectInfoList) {
				for (ABasProinfo po : oldProjectInfoList) {
					String code = po.getXmcode(),technicalManager = po.getTechnicalManager(),name = po.getXmname(),status = po.getStatusId(),endDate = po.getEndDate();
					oldtechnicalManagerMap.put(code,technicalManager);
					oldProjectMap.put(code,name);
                    oldStatusMap.put(code,status);
					oldEndDateMap.put(code,endDate);
				}
			}
			for(VProjectInfo  po: projectInfoList){//po是同步过来的
				String 	statusId = po.getStatusId();

                String porName = oldProjectMap.get(po.getProjectCode());
                String oldtechnicalManager = oldtechnicalManagerMap.get(po.getProjectCode());
				String oldEndDate = oldEndDateMap.get(po.getProjectCode());
                /*451-启动；484-实施487-结项；1726-创建；485-暂停2182-取消；2469-终⽌；
                * 487-结项；485-暂停2182-取消；2469-终⽌；这4个用来更新，
                * */
				if("487".equals(statusId) || "485".equals(statusId) || "2182".equals(statusId)|| "2469".equals(statusId)){

                    String oldStatus = oldStatusMap.get(po.getProjectCode());

                    if(null!=oldStatus && !statusId.equals(oldStatus)){//旧的状态不为空，且旧的状态与新状态不一致！
                        logger.info("需更新[项目名变更]=："+po.getProjectCode()+"|旧的项目名=："+porName+"|新的项目名=:"+po.getProjectName()+"|旧技术经理=："+oldtechnicalManager+"|新技术经理=："+po.getTechnicalManager()+"|新状态=："+po.getStatusId()+"|旧状态=："+oldStatus);
                        updateProjectMap.put(po.getProjectCode(),po);
                        updateProjectList.add(po);
                    } else if ((null == oldEndDate && null!=po.getEndDate() && null != porName)
							|| (null!=oldEndDate && null!=po.getEndDate() && !oldEndDate.trim().equals(po.getEndDate().trim()))) {

						if(null==oldEndDate && null!=po.getEndDate() && null != porName){
							logger.info("需更新[旧结项日期为空]=："+po.getProjectCode()+"|旧的项目名=："+porName+"|新的项目名=:"+po.getProjectName()+"|旧结项日期=："+oldEndDate+"|新结项日期=："+po.getEndDate()+"|状态=："+po.getStatusId());
						}else if(null!=oldEndDate && null!=po.getEndDate() && !oldEndDate.equals(po.getEndDate())) {
							logger.info("需更新[结项日期变更]=：" + po.getProjectCode() + "|旧的项目名=：" + porName + "|新的项目名=:" + po.getProjectName() + "|旧结项日期=：" + oldEndDate + "|新结项日期=：" + po.getEndDate() + "|状态=：" + po.getStatusId());
						}
						updateProjectMap.put(po.getProjectCode(),po);
						updateProjectList.add(po);

					}
				    continue;
				}

				if(null == porName){
					logger.info("需新增=："+po.getProjectCode()+"|"+po.getProjectName()+"|技术经理=："+oldtechnicalManager+"|技术经理3=："+po.getTechnicalManager()+"|状态=："+po.getStatusId());
					addProjectMap.put(po.getProjectCode(),po);
					addProjectList.add(po);
					continue;
				}
				//项目名称     技术经理   po.getProjectName()    porName
				//po.getTechnicalManager()   oldtechnicalManager

				if(
						(null!=porName && null!=po.getProjectName() && !porName.trim().equals(po.getProjectName().trim())) ||
								(null==oldtechnicalManager && null!=po.getTechnicalManager())
						||		(null!=oldtechnicalManager && null!=po.getTechnicalManager() && !oldtechnicalManager.trim().equals(po.getTechnicalManager().trim()))
						|| (null == oldEndDate && null!=po.getEndDate())
						|| (null!=oldEndDate && null!=po.getEndDate() && !oldEndDate.trim().equals(po.getEndDate().trim()))

				){
					if(null!=porName && null!=po.getProjectName() && !porName.trim().equals(po.getProjectName().trim())){
						logger.info("需更新[项目名变更]=："+po.getProjectCode()+"|旧的项目名=："+porName+"|新的项目名=:"+po.getProjectName()+"|旧技术经理=："+oldtechnicalManager+"|新技术经理=："+po.getTechnicalManager()+"|状态=："+po.getStatusId());
					}else if(null==oldtechnicalManager && null!=po.getTechnicalManager()){
						logger.info("需更新[旧技术经理为空]=："+po.getProjectCode()+"|旧的项目名=："+porName+"|新的项目名=:"+po.getProjectName()+"|旧技术经理=："+oldtechnicalManager+"|新技术经理=："+po.getTechnicalManager()+"|状态=："+po.getStatusId());
					}else if(null!=oldtechnicalManager && null!=po.getTechnicalManager() && !oldtechnicalManager.equals(po.getTechnicalManager())){
						logger.info("需更新[技术经理变更]=："+po.getProjectCode()+"|旧的项目名=："+porName+"|新的项目名=:"+po.getProjectName()+"|旧技术经理=："+oldtechnicalManager+"|新技术经理=："+po.getTechnicalManager()+"|状态=："+po.getStatusId());
					}else{
						logger.info("需更新[其他原因]=："+po.getProjectCode()+"|旧的项目名=："+porName+"|新的项目名=:"+po.getProjectName()+"|旧技术经理=："+oldtechnicalManager+"|新技术经理=："+po.getTechnicalManager()+"|状态=："+po.getStatusId());
					}


					updateProjectMap.put(po.getProjectCode(),po);
					updateProjectList.add(po);
					continue;
				}
			}
			ABasProinfoService.batchInsertSelective(addProjectList);
			ABasProinfoService.batchUpdateSelective(updateProjectList);
			logger.info("京征程项目信息同步添加成功");
			this.easyui_outJsonByMsg("京征程项目信息同步添加成功");
		}catch(Exception e){
			e.printStackTrace();
			logger.error("京征程项目信息同步添加失败"+e.getMessage());
			this.easyui_outJsonByErrorMsg("京征程项目信息同步添加失败"+e.getMessage());
		}



	}

}
