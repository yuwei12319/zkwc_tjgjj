package com.zhhr.service.imp;


import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.sql.Connection;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;

import javax.annotation.Resource;

import net.sf.json.JSONArray;
import net.sf.json.JSONNull;
import net.sf.json.JSONObject;

import org.apache.log4j.Logger;
import org.springframework.stereotype.Service;
import com.zhhr.util.HttpUtils;
import com.zhhr.util.UUIDUtil;

import com.core.utils.ConnectionBroker;
import com.github.pagehelper.PageInfo;
import com.zhhr.dao.PortInfoMapper;
import com.zhhr.dao.UsersMapper;
import com.zhhr.entity.PortWoTask;
import com.zhhr.entity.PortWoInfo;
import com.zhhr.entity.ElementSearchDetails;
import com.zhhr.entity.Task;
import com.zhhr.entity.Users;
import com.zhhr.service.PortInfoService;
import com.zhhr.service.TaskService;
import com.zhhr.util.ParamUtil;
import com.zhhr.vo.PortWoTaskBean;
import com.zhhr.vo.PortWoInfoBean;

@Service("portInfoService")
public class PortInfoServiceImpl implements PortInfoService {
	
	private static Logger logger = Logger.getLogger(PortInfoServiceImpl.class); 
	private static Properties systemProps = new Properties();
	@Resource
	private PortInfoMapper portInfoMapper;
	@Resource
	private TaskService taskService;
	@Resource
	private UsersMapper usersMapper;
	/**
	 * 分页查询woinfo（基本信息）
	 */
	//分页查询排序
	public PageInfo<PortWoInfoBean> getImportBaseInfoPage(String condition2,String sort,String order,Users user) {
//		if(!enforceStartDate.equals(""))
//			enforceStartDate += " 00:00:00";
//		if(!enforceEndDate.equals(""))
//			enforceEndDate += " 23:59:59";
			
		List<PortWoInfo> portInfoList = null;
		if("ADMIN".equals(user.getUserLogin())){
			portInfoList = portInfoMapper.getImportBaseInfoPageSort(condition2,sort,order);
		}else{
			portInfoList = portInfoMapper.getImportBaseInfoPageSort3(condition2,sort,order,user.getUserLogin());
		}
		
		PageInfo<PortWoInfo> pi = new PageInfo<PortWoInfo>(portInfoList);
		List<PortWoInfoBean> portInfoBeanList = new ArrayList<PortWoInfoBean>();
		for(PortWoInfo portInfo:portInfoList){
			PortWoInfoBean ztcPortInfo = new PortWoInfoBean();
			ztcPortInfo.setWoId(portInfo.getWoId());
			ztcPortInfo.setWoNo(portInfo.getWoNo());
			ztcPortInfo.setWoParentNo(portInfo.getWoParentNo());
			ztcPortInfo.setWoStatus(portInfo.getWoStatus());
			ztcPortInfo.setTitle(portInfo.getTitle());
			ztcPortInfo.setApplyCompany(portInfo.getApplyCompany());
			ztcPortInfo.setApplyPerson(portInfo.getApplyPerson());
			ztcPortInfo.setDataExpCompany(portInfo.getDataExpCompany());
			ztcPortInfo.setDataExpGroup(portInfo.getDataExpGroup());
			ztcPortInfo.setDataExpPerson(portInfo.getDataExpPerson());
			ztcPortInfo.setDealCompany(portInfo.getDealCompany());
			ztcPortInfo.setDealGroup(portInfo.getDealGroup());
			ztcPortInfo.setDealPerson(portInfo.getDealPerson());
			ztcPortInfo.setType(portInfo.getType());
			ztcPortInfo.setSubType(portInfo.getSubType());
			ztcPortInfo.setProject(portInfo.getProject());
			if("2".equals(portInfo.getFlagEncrypt())){
				ztcPortInfo.setFlagEncrypt("未确认");
			}else if("0".equals(portInfo.getFlagEncrypt())){
				ztcPortInfo.setFlagEncrypt("脱敏");
			}else if("1".equals(portInfo.getFlagEncrypt())){
				ztcPortInfo.setFlagEncrypt("不脱敏");
			}else{
				ztcPortInfo.setFlagEncrypt("未知状态");
			}
			if("0".equals(portInfo.getFlagSuccessEncrypt())){
				ztcPortInfo.setFlagSuccessEncrypt("脱敏完成");
			}else if("1".equals(portInfo.getFlagSuccessEncrypt())){
				ztcPortInfo.setFlagSuccessEncrypt("脱敏未完成");
			}else if("2".equals(portInfo.getFlagSuccessEncrypt())){
				ztcPortInfo.setFlagSuccessEncrypt("未关联任务");
			}else{
				ztcPortInfo.setFlagSuccessEncrypt("未知状态");
			}
			ztcPortInfo.setExplain(portInfo.getExplain());
			ztcPortInfo.setAttribute1(portInfo.getAttribute1());
			ztcPortInfo.setAttribute2(portInfo.getAttribute2());
			
			if("1".equals(portInfo.getAttribute3())){
				ztcPortInfo.setAttribute3("待处理");
			}else if("2".equals(portInfo.getAttribute3())){
				ztcPortInfo.setAttribute3("处理中");
			}else if("0".equals(portInfo.getAttribute3())){
				ztcPortInfo.setAttribute3("处理完成");
			}else{
				ztcPortInfo.setAttribute3("未知状态");
			}
			
			ztcPortInfo.setAttribute4(portInfo.getAttribute4());
			ztcPortInfo.setAttribute5(portInfo.getAttribute5());
			ztcPortInfo.setAttribute6(portInfo.getAttribute6());
			ztcPortInfo.setAttribute7(portInfo.getAttribute7());
			ztcPortInfo.setAttribute8(portInfo.getAttribute8());
			ztcPortInfo.setAttribute9(portInfo.getAttribute9());
			ztcPortInfo.setAttribute10(portInfo.getAttribute10());
			ztcPortInfo.setSaveDate(portInfo.getSaveDate());
			ztcPortInfo.setSendDate(portInfo.getSendDate());
			portInfoBeanList.add(ztcPortInfo);
		}
		PageInfo<PortWoInfoBean> taskbeanpi = new PageInfo<PortWoInfoBean>(portInfoBeanList);
		taskbeanpi.setTotal(pi.getTotal());
			
		return taskbeanpi;
	}
	
	/**
	 * 分页查询woinfo（基本信息）
	 */
	//分页查询排序
	public PageInfo<PortWoInfoBean> getImportBaseInfoPage(String woNo,String woStatus,String applyPerson,String dataExpPerson,
			String dealPerson,String saveDate,String sendDate,String sort,String order,Users user) {
		if(!saveDate.equals(""))
			saveDate += " 00:00:00";
		if(!sendDate.equals(""))
			sendDate += " 00:00:00";
			
		List<PortWoInfo> portInfoList = null;
		if("ADMIN".equals(user.getUserLogin())){
			portInfoList = portInfoMapper.getImportBaseInfoPageSort1(woNo,woStatus,applyPerson,dataExpPerson,
					dealPerson,saveDate,sendDate,sort,order);
		}else{
			portInfoList = portInfoMapper.getImportBaseInfoPageSort2(woNo,woStatus,applyPerson,dataExpPerson,
					dealPerson,saveDate,sendDate,sort,order,user.getUserLogin());
		}
		
		PageInfo<PortWoInfo> pi = new PageInfo<PortWoInfo>(portInfoList);
		List<PortWoInfoBean> portInfoBeanList = new ArrayList<PortWoInfoBean>();
		for(PortWoInfo portInfo:portInfoList){
			PortWoInfoBean ztcPortInfo = new PortWoInfoBean();
			ztcPortInfo.setWoId(portInfo.getWoId());
			ztcPortInfo.setWoNo(portInfo.getWoNo());
			ztcPortInfo.setWoParentNo(portInfo.getWoParentNo());
			ztcPortInfo.setWoStatus(portInfo.getWoStatus());
			ztcPortInfo.setTitle(portInfo.getTitle());
			ztcPortInfo.setApplyCompany(portInfo.getApplyCompany());
			ztcPortInfo.setApplyPerson(portInfo.getApplyPerson());
			ztcPortInfo.setDataExpCompany(portInfo.getDataExpCompany());
			ztcPortInfo.setDataExpGroup(portInfo.getDataExpGroup());
			ztcPortInfo.setDataExpPerson(portInfo.getDataExpPerson());
			ztcPortInfo.setDealCompany(portInfo.getDealCompany());
			ztcPortInfo.setDealGroup(portInfo.getDealGroup());
			ztcPortInfo.setDealPerson(portInfo.getDealPerson());
			ztcPortInfo.setType(portInfo.getType());
			ztcPortInfo.setSubType(portInfo.getSubType());
			ztcPortInfo.setProject(portInfo.getProject());
			if("2".equals(portInfo.getFlagEncrypt())){
				ztcPortInfo.setFlagEncrypt("未确认");
			}else if("0".equals(portInfo.getFlagEncrypt())){
				ztcPortInfo.setFlagEncrypt("脱敏");
			}else if("1".equals(portInfo.getFlagEncrypt())){
				ztcPortInfo.setFlagEncrypt("不脱敏");
			}else{
				ztcPortInfo.setFlagEncrypt("未知状态");
			}
			if("0".equals(portInfo.getFlagSuccessEncrypt())){
				ztcPortInfo.setFlagSuccessEncrypt("脱敏完成");
			}else if("1".equals(portInfo.getFlagSuccessEncrypt())){
				ztcPortInfo.setFlagSuccessEncrypt("脱敏未完成");
			}else if("2".equals(portInfo.getFlagSuccessEncrypt())){
				ztcPortInfo.setFlagSuccessEncrypt("未关联任务");
			}else{
				ztcPortInfo.setFlagSuccessEncrypt("未知状态");
			}
			ztcPortInfo.setExplain(portInfo.getExplain());
			ztcPortInfo.setAttribute1(portInfo.getAttribute1());
			ztcPortInfo.setAttribute2(portInfo.getAttribute2());
			
			if("1".equals(portInfo.getAttribute3())){
				ztcPortInfo.setAttribute3("待处理");
			}else if("2".equals(portInfo.getAttribute3())){
				ztcPortInfo.setAttribute3("处理中");
			}else if("0".equals(portInfo.getAttribute3())){
				ztcPortInfo.setAttribute3("处理完成");
			}else{
				ztcPortInfo.setAttribute3("未知状态");
			}
			
			ztcPortInfo.setAttribute4(portInfo.getAttribute4());
			ztcPortInfo.setAttribute5(portInfo.getAttribute5());
			ztcPortInfo.setAttribute6(portInfo.getAttribute6());
			ztcPortInfo.setAttribute7(portInfo.getAttribute7());
			ztcPortInfo.setAttribute8(portInfo.getAttribute8());
			ztcPortInfo.setAttribute9(portInfo.getAttribute9());
			ztcPortInfo.setAttribute10(portInfo.getAttribute10());
			ztcPortInfo.setSaveDate(portInfo.getSaveDate());
			ztcPortInfo.setSendDate(portInfo.getSendDate());
			portInfoBeanList.add(ztcPortInfo);
		}
		PageInfo<PortWoInfoBean> taskbeanpi = new PageInfo<PortWoInfoBean>(portInfoBeanList);
		taskbeanpi.setTotal(pi.getTotal());
			
		return taskbeanpi;
	}
	/**
	 * 按ID查找woinfo（基本信息）
	 */
	public PageInfo<PortWoInfoBean> getImportBaseInfo(String woNo) {
			
			
//			if(!enforceStartDate.equals(""))
//				enforceStartDate += " 00:00:00";
//			if(!enforceEndDate.equals(""))
//				enforceEndDate += " 23:59:59";
//			taskName = taskName.trim();
//			sourceOrTargetName = sourceOrTargetName.trim();
		
		List<PortWoInfo> portInfoList = portInfoMapper.getImportBaseInfoSort(woNo);
		PageInfo<PortWoInfo> pi = new PageInfo<PortWoInfo>(portInfoList);
		List<PortWoInfoBean> PortInfoBeanList = new ArrayList<PortWoInfoBean>();
		for(PortWoInfo portInfo:portInfoList){
			PortWoInfoBean ztcPortInfo = new PortWoInfoBean();
			ztcPortInfo.setWoId(portInfo.getWoId());
			ztcPortInfo.setWoNo(portInfo.getWoNo());
			ztcPortInfo.setWoParentNo(portInfo.getWoParentNo());
			ztcPortInfo.setWoStatus(portInfo.getWoStatus());
			ztcPortInfo.setTitle(portInfo.getTitle());
			ztcPortInfo.setApplyCompany(portInfo.getApplyCompany());
			ztcPortInfo.setApplyPerson(portInfo.getApplyPerson());
			ztcPortInfo.setDataExpCompany(portInfo.getDataExpCompany());
			ztcPortInfo.setDataExpGroup(portInfo.getDataExpGroup());
			ztcPortInfo.setDataExpPerson(portInfo.getDataExpPerson());
			ztcPortInfo.setDealCompany(portInfo.getDealCompany());
			ztcPortInfo.setDealGroup(portInfo.getDealGroup());
			ztcPortInfo.setDealPerson(portInfo.getDealPerson());
			ztcPortInfo.setType(portInfo.getType());
			ztcPortInfo.setSubType(portInfo.getSubType());
			ztcPortInfo.setProject(portInfo.getProject());
			if("2".equals(portInfo.getFlagEncrypt())){
				ztcPortInfo.setFlagEncrypt("未确认");
			}else if("0".equals(portInfo.getFlagEncrypt())){
				ztcPortInfo.setFlagEncrypt("脱敏");
			}else if("1".equals(portInfo.getFlagEncrypt())){
				ztcPortInfo.setFlagEncrypt("不脱敏");
			}else{
				ztcPortInfo.setFlagEncrypt("未知状态");
			}
			if("0".equals(portInfo.getFlagSuccessEncrypt())){
				ztcPortInfo.setFlagSuccessEncrypt("脱敏完成");
			}else if("1".equals(portInfo.getFlagSuccessEncrypt())){
				ztcPortInfo.setFlagSuccessEncrypt("脱敏未完成");
			}else if("2".equals(portInfo.getFlagSuccessEncrypt())){
				ztcPortInfo.setFlagSuccessEncrypt("未关联任务");
			}else{
				ztcPortInfo.setFlagSuccessEncrypt("未知状态");
			}
			ztcPortInfo.setExplain(portInfo.getExplain());
			ztcPortInfo.setAttribute1(portInfo.getAttribute1());
			ztcPortInfo.setAttribute2(portInfo.getAttribute2());
			
			if("1".equals(portInfo.getAttribute3())){
				ztcPortInfo.setAttribute3("待处理");
			}else if("2".equals(portInfo.getAttribute3())){
				ztcPortInfo.setAttribute3("处理中");
			}else if("0".equals(portInfo.getAttribute3())){
				ztcPortInfo.setAttribute3("处理完成");
			}else{
				ztcPortInfo.setAttribute3("未知状态");
			}
			ztcPortInfo.setAttribute4(portInfo.getAttribute4());
			ztcPortInfo.setAttribute5(portInfo.getAttribute5());
			ztcPortInfo.setAttribute6(portInfo.getAttribute6());
			ztcPortInfo.setAttribute7(portInfo.getAttribute7());
			ztcPortInfo.setAttribute8(portInfo.getAttribute8());
			ztcPortInfo.setAttribute9(portInfo.getAttribute9());
			ztcPortInfo.setAttribute10(portInfo.getAttribute10());
			ztcPortInfo.setSaveDate(portInfo.getSaveDate());
			ztcPortInfo.setSendDate(portInfo.getSendDate());
//				SourceTargetDef sourceDef = sourceTargetDefMapper.selectByPrimaryKey(task.getSourceId());
//				if(sourceDef!=null){
//					taskBean.setSourceName(sourceDef.getName());
//					taskBean.setDataBase(sourceDef.getDataBase());
//				}
//				SourceTargetDef targetDef = sourceTargetDefMapper.selectByPrimaryKey(task.getTargetId());
//				if(targetDef!=null){
//					taskBean.setTargetName(targetDef.getName());
//				}
			PortInfoBeanList.add(ztcPortInfo);
		}
		PageInfo<PortWoInfoBean> taskbeanpi = new PageInfo<PortWoInfoBean>(PortInfoBeanList);
		taskbeanpi.setTotal(pi.getTotal());
			
		return taskbeanpi;
	}		
	/**
	 * 分页查询portinfo（基本信息）
	 */
	public PageInfo<PortWoTaskBean> getImportWoTaskPage(String woNo){
		
//		List<PortWoTask> woTaskList = portInfoMapper.getImportApplyTablePageSort(woNo);
		List<PortWoTask> woTaskList = portInfoMapper.getImportWoTaskPageSort(woNo);
		PageInfo<PortWoTask> pi = new PageInfo<PortWoTask>(woTaskList);
		List<PortWoTaskBean> woTaskBeanList = new ArrayList<PortWoTaskBean>();
		for(PortWoTask woTask:woTaskList){
			PortWoTaskBean woTaskBean = new PortWoTaskBean();
			woTaskBean.setWoId(woTask.getWoId());
			woTaskBean.setWoNo(woTask.getWoNo());
			woTaskBean.setWoParentNo(woTask.getWoParentNo());
			woTaskBean.setTaskId(woTask.getTaskId());
			woTaskBean.setTaskNo(woTask.getTaskNo());
			woTaskBean.setTaskName(woTask.getTaskName());
			woTaskBean.setTaskType(woTask.getTaskType());
			woTaskBean.setAttribute1(woTask.getAttribute1());
			woTaskBeanList.add(woTaskBean);
		}
		PageInfo<PortWoTaskBean> taskbeanpi = new PageInfo<PortWoTaskBean>(woTaskBeanList);
		taskbeanpi.setTotal(pi.getTotal());
			
		return taskbeanpi;
	}
	/**
	 * 
	 */
	public PageInfo<PortWoTaskBean> getImportApplyTable(String woNo,String taskId){
		
		List<PortWoTask> woTaskList = portInfoMapper.getImportWoTaskSort(woNo,taskId);
		PageInfo<PortWoTask> pi = new PageInfo<PortWoTask>(woTaskList);
		List<PortWoTaskBean> woTaskBeanList = new ArrayList<PortWoTaskBean>();
		for(PortWoTask woTask:woTaskList){
			PortWoTaskBean woTaskBean = new PortWoTaskBean();
			woTaskBean.setWoId(woTask.getWoId());
			woTaskBean.setWoNo(woTask.getWoNo());
			woTaskBean.setWoParentNo(woTask.getWoParentNo());
			woTaskBean.setTaskId(woTask.getTaskId());
			woTaskBean.setTaskNo(woTask.getTaskNo());
			woTaskBean.setTaskName(woTask.getTaskName());
			woTaskBean.setTaskType(woTask.getTaskType());
			woTaskBeanList.add(woTaskBean);
		}
		PageInfo<PortWoTaskBean> taskbeanpi = new PageInfo<PortWoTaskBean>(woTaskBeanList);
		taskbeanpi.setTotal(pi.getTotal());
			
		return taskbeanpi;
	}
	/**
	 * 需要多次导入表查询
	 */
	public List<PortWoTask> getImportWoTaskByNo(String woNo){
		return portInfoMapper.getImportWoTaskPageSort(woNo);
	}
	/**
	 * 需要多次导入表查询
	 */
	public List<PortWoInfo> getImportWoInfoByNo(String woNo){
		return portInfoMapper.getImportBaseInfoSort(woNo);
	}
	/**
	 * 需要多次导入表查询
	 */
	public List<PortWoInfo> getImportWoInfoById(String woId){
		return portInfoMapper.getImportBaseInfoSortById(woId);
	}
	/**
	 * 检查并导入数据
	 */
	public String checkAndImpPort(JSONArray jay,Users user){
		String message = "0";//0：成功；1：失败
		try{
			if(jay.size()>0){
				JSONObject job = (JSONObject)jay.get(0);
				boolean bflag = (Boolean)job.get("status");
				if(bflag){
					JSONArray ja = (JSONArray)job.get("content");
					if(ja==null||"".equals(ja)){//返回值中content为空，那么message报空信息
						message = "返回值中无工单信息！";
					}else{
						for (int i = 0; i < ja.size(); i++) {
			            	JSONObject jo = JSONObject.fromObject(ja.get(i));
			            	if(jo.get("ticketId")!=null&&!JSONNull.getInstance().equals(jo.get("ticketId"))){//ID
			            		String parentNo = "";
			            		if(jo.get("father_ticketID")!=null&&!JSONNull.getInstance().equals(jo.get("father_ticketID"))){
			            			parentNo = (String)jo.get("father_ticketID");
			            		}
			            		List<PortWoInfo> plist = portInfoMapper.getImportBaseInfoSort((String)jo.get("ticketId"));
			            		if(plist!=null&&plist.size()>0){
			            			logger.error("工单"+jo.get("ticketId")+"已存在！");
			            			continue;
			            		}
			            		PortWoInfo pwi = new PortWoInfo(); 
				                String joId = UUIDUtil.getUUID();
				                pwi.setWoId(joId);
				                pwi.setWoNo((String)jo.get("ticketId"));
				                pwi.setWoParentNo(parentNo);
				                if(jo.get("status")!=null&&!JSONNull.getInstance().equals(jo.get("status"))){//当前状态
				                	pwi.setWoStatus((String)jo.get("status"));
				                }
				                if(jo.get("summary")!=null&&!JSONNull.getInstance().equals(jo.get("summary"))){//标题
				                	pwi.setTitle((String)jo.get("summary"));
				                }
				                if(jo.get("company")!=null){//服务请求者公司
				                	pwi.setApplyCompany((String)jo.get("company"));
				                }
				                if(jo.get("customerName")!=null&&!JSONNull.getInstance().equals(jo.get("customerName"))){//服务请求者姓名
				                	pwi.setApplyPerson((String)jo.get("customerName"));
				                }
				                if(jo.get("customer_company")!=null&&!JSONNull.getInstance().equals(jo.get("customer_company"))){//服务请求受派者公司
				                	pwi.setDataExpCompany((String)jo.get("customer_company"));
				                }
				                if(jo.get("customer_group")!=null&&!JSONNull.getInstance().equals(jo.get("customer_group"))){//服务请求受派组
				                	pwi.setDataExpGroup((String)jo.get("customer_group"));
				                }
				                if(jo.get("assign_name")!=null&&!JSONNull.getInstance().equals(jo.get("assign_name"))){//服务请求受派者
				                	pwi.setDataExpPerson((String)jo.get("assign_name"));
				                }
				                if(jo.get("assign_company")!=null&&!JSONNull.getInstance().equals(jo.get("assign_company"))){//支持公司
				                	pwi.setDealCompany((String)jo.get("assign_company"));
				                }
				                if(jo.get("assigngroup")!=null&&!JSONNull.getInstance().equals(jo.get("assigngroup"))){//受派组
				                	pwi.setDealGroup((String)jo.get("assigngroup"));
				                }
				                if(jo.get("engineerName")!=null&&!JSONNull.getInstance().equals(jo.get("engineerName"))){//受派者姓名
				                	pwi.setDealPerson((String)jo.get("engineerName"));
				                }
				                if(jo.get("type")!=null&&!JSONNull.getInstance().equals(jo.get("type"))){//类别
				                	pwi.setType((String)jo.get("type"));
				                }
				                if(jo.get("category")!=null&&!JSONNull.getInstance().equals(jo.get("category"))){//子类
				                	pwi.setSubType((String)jo.get("category"));
				                }
				                if(jo.get("project")!=null&&!JSONNull.getInstance().equals(jo.get("project"))){//项目
				                	pwi.setProject((String)jo.get("project"));
				                }
				                if(jo.get("description")!=null&&!JSONNull.getInstance().equals(jo.get("description"))){//说明
				                	pwi.setExplain((String)jo.get("description"));
				                }
				                if(jo.get("desenitization")!=null&&!JSONNull.getInstance().equals(jo.get("desenitization"))){//是否脱敏
				                	pwi.setFlagEncrypt((String)jo.get("desenitization"));
				                }
				                if(jo.get("desenitization_success")!=null&&!JSONNull.getInstance().equals(jo.get("desenitization_success"))){//是否脱敏成功
				                	pwi.setFlagSuccessEncrypt((String)jo.get("desenitization_success"));
				                }
				                pwi.setAttribute3("1");
				                pwi.setSaveDate(new java.util.Date());
				                pwi.setAttribute4(user.getUserLogin());
				                portInfoMapper.insertSelective(pwi);
				                logger.info("用户:"+user.getUserName()+"工单任务:"+pwi.getWoNo()+"录入系统成功！");
				                
			            	}
			            }
					}
				}else if(!bflag){
					message = (String)(job.get("content"));
				}else{
					message = jay.toString();
				}
				
			}else{
				logger.info("用户:"+user.getUserName()+"暂时没有工单任务更新！");
			}
		}catch(Exception e){
			logger.error("用户:"+user.getUserName()+"工单任务录入系统失败！");
			logger.error(e);
			e.printStackTrace();
			message = e.toString();
		}
		return message;
	}

	
	
	/**
	 * 连接数据库方法
	 * @param sourceTargetId
	 * @return
	 */
	public Connection getDbConnection(String sourceTargetId) {
		ConnectionBroker connectionBroker = new ConnectionBroker();
		try {
			return  connectionBroker.makeConnection(sourceTargetId,null);
		} catch (Exception e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
			logger.error("数据库连接获取异常::"+e.getMessage());
		}
		return null;
	}
	
	/**
	 * 获取7天内失败未合规次数
	 */
//	public int getLogList(String applyNo){
//		return portInfoMapper.getMsLog(applyNo);
//	}
	/**
	 * 获取所有敏感数据类型
	 * @return
	 */
	public Map<String,String> getvalueMapByParentCode(){
		//所有敏感数据名称
		List<ElementSearchDetails> esdList = null;
//		elementSearchDetailsMapper.getRegexparaPage();
		Map<String, String> mapnew = new HashMap<String, String>();
		ElementSearchDetails esdone = null;
		for(int i=0;i<esdList.size();i++){
			esdone = esdList.get(i);
			mapnew.put(esdone.getElementName(), esdone.getElementId());
		}
		return mapnew;
	}
	
	/**
	 * 
	 * @param ins
	 * @param file
	 */
	public static void inputstream2File(InputStream ins, File file) {
		OutputStream os = null;
		try {
			os = new FileOutputStream(file);
		} catch (FileNotFoundException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
		int bytesRead = 0;
		byte[] buffer = new byte[8192];
		try {
			while ((bytesRead = ins.read(buffer, 0, 8192)) != -1) {
				os.write(buffer, 0, bytesRead);
			}
			os.close();
			ins.close();
		} catch (IOException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
	}
	/**
	 * 
	 * @param str
	 * @return
	 */
//	public static InputStream string2InputStream(String str) {
//		ByteArrayInputStream stream = new ByteArrayInputStream(str.getBytes());
//		return stream;
//	}
	
	/**
	 * 关联脱敏任务
	 */
	public String inputWoTask(String[] ids,String woNo){
		String flag = "0";
		try{
			delWoTask(woNo);
			List <PortWoInfo> pwiList = portInfoMapper.getImportBaseInfoSort(woNo);
			PortWoInfo pwi = null;
			if(pwiList!=null&&pwiList.size()>0){
				for(int j=0;j<pwiList.size();j++){
					pwi = pwiList.get(j);
					for(int i=0;i<ids.length;i++){
						String taskId = ids[i];
						if(taskId!=null){
							Task task = taskService.selectByPrimaryKey(taskId);
							//0：成功脱敏+成功导入；1：失败脱敏+失败导入；2：失败脱敏+成功导入；3：成功脱敏+失败导入；4：无此任务
							try{
								if(task!=null){
									PortWoTask pwt = new PortWoTask();
									String joId = UUIDUtil.getUUID();
									pwt.setId(joId);
									pwt.setTaskId(taskId);
									pwt.setTaskNo(task.getTaskNo());
									pwt.setTaskName(task.getTaskName());
									pwt.setTaskType(task.getTaskType());
									pwt.setWoId(pwi.getWoId());
									pwt.setWoNo(pwi.getWoNo());
									pwt.setWoParentNo(pwi.getWoParentNo());
									pwt.setAttribute1(String.valueOf(task.getStatus()));
//									pwt.setSaveDate(new java.util.Date());
									portInfoMapper.insertSelectiveTable(pwt);
									if(task.getStatus()!=4){
										flag = "2";
									}
								}else{
									flag = "4";
								}
							}catch(Exception e){
								e.printStackTrace();
								logger.error(e);
								if("1".equals(task.getTaskType())){
									flag = "3";
								}else{
									flag = "1";
								}
							}
						}
					}
					if("0".equals(flag)){
						pwi.setFlagSuccessEncrypt("0");
						portInfoMapper.updateSelective(pwi);
					}else{
						pwi.setFlagSuccessEncrypt("1");
						portInfoMapper.updateSelective(pwi);
					}
				}
			}
			
		}catch(Exception e){
			logger.error(e);
			flag = "1";
		}
		return flag;
	}
	/**
	 * 同步用户工单信息
	 */
	public String copyWoMessage(Users user,String userLogin){
		String message = "0";
		String ticket_type = "TAS";
		String status = "已分派";
		String services_type = "SRQ";
		try {
			systemProps.load(this.getClass().getResourceAsStream("/system.properties"));
			ticket_type=systemProps.getProperty("ticket_type"); //orcl为数据库的SID    
			status=systemProps.getProperty("status");    
			services_type=systemProps.getProperty("services_type");  
		} catch (IOException e) {
			// TODO Auto-generated catch block
			logger.error("读取配置文件system.properties获取信息失败");
			logger.error(e);
		}
		try{
			//工单信息同步接口
			String portModel1 = ParamUtil.paramMap.get("SEMENTE_PORT_COPY");
			if(portModel1==null||"".equals(portModel1.trim())){
				logger.error("参数SEMENTE_PORT_COPY，同步工单信息接口为空或不存在");
				message = "参数SEMENTE_PORT_COPY，同步工单信息接口为空或不存在";
			}else{ 
				JSONObject jsobj = new JSONObject();
//				jsobj.put("customer", user.getUserName());//申请者
//				jsobj.put("customer", "yzq001");
				jsobj.put("customer", userLogin);
				jsobj.put("ticket_type", ticket_type);//工单类型
				jsobj.put("status", status);//当前状态
				jsobj.put("services_type", services_type);//服务请求工单类型
				JSONArray jsona = new JSONArray();
				jsona.add(jsobj);
				JSONArray jsona1 = HttpUtils.sendPost(portModel1, jsona); 
				logger.info("收到工单信息"+jsona1);
				message = checkAndImpPort(jsona1,user);
			}
		}catch(Exception e){
			logger.error("同步用户工单信息失败！");
			logger.error(e);
			message = e.toString();
		}
		return message;
	};
	
	
	/**
	 * 发送工单信息
	 * @param woId
	 */
	public String sendWoMessage(Users user,String woId){
		String message = "0";
		List<PortWoInfo> pwiList =  getImportWoInfoById(woId);
		PortWoInfo pwi = null;
		if(pwiList.size()<=0){
			logger.error("未找到相关工单记录！");
			message = "未找到相关工单记录！";
		}else if(pwiList.size()==1){
			pwi = pwiList.get(0);
			if("0".equals(pwi.getFlagSuccessEncrypt())||"1".equals(pwi.getFlagSuccessEncrypt())){
				if("0".equals(pwi.getFlagEncrypt())){
					//工单信息发送接口
					String portModel3 = ParamUtil.paramMap.get("SEMENTE_PORT_SEND");
					JSONObject jsobj1 = null;//具体内容json
					if(portModel3==null||"".equals(portModel3.trim())){
						logger.error("参数SEMENTE_PORT_SEND，发送工单任务完成状态接口为空或不存在");
						message = "参数SEMENTE_PORT_SEND，发送工单任务完成状态接口为空或不存在";
					}else{
						JSONObject jsobj = new JSONObject();
						jsobj.put("ticketId", pwi.getWoNo());//工单ID
						jsobj.put("desenitization_success", pwi.getFlagSuccessEncrypt());//脱敏是否完成 脱敏成功标识：0 是; 1否
						JSONArray jsona = new JSONArray();
						jsona.add(jsobj);
						JSONArray jsona1 = HttpUtils.sendPost(portModel3, jsona); 
						jsobj1 = (JSONObject)jsona1.get(0);
						message = jsobj1.getString("content");
					}
					logger.info("用户:"+user.getUserName()+"工单任务:"+pwi.getWoNo()+"确认信息发送成功！");
					message = "用户:"+user.getUserName()+"工单任务:"+pwi.getWoNo()+"确认信息发送成功！";
					pwi.setSendDate(new java.util.Date());
					pwi.setAttribute2(jsobj1.toString());
					pwi.setAttribute3("0");//处理完成
					portInfoMapper.updateSelective(pwi);
					
					logger.info("工单任务:"+pwi.getWoNo()+"信息发送成功已记录！");
				}else if("1".equals(pwi.getFlagEncrypt())){
					logger.info("工单任务:"+pwi.getWoNo()+"是否脱敏确认为不脱敏！");
					message = "工单任务:"+pwi.getWoNo()+"是否脱敏确认为不脱敏！";
				}else if("2".equals(pwi.getFlagEncrypt())){
					logger.info("工单任务:"+pwi.getWoNo()+"是否脱敏未确认！");
					message = "工单任务:"+pwi.getWoNo()+"是否脱敏未确认！";
				}else {
					logger.info("工单任务:"+pwi.getWoNo()+"是否脱敏状态未知！");
					message = "工单任务:"+pwi.getWoNo()+"是否脱敏状态未知！";
				}
				
			}else if("2".equals(pwi.getFlagSuccessEncrypt())){
				logger.error("工单:"+pwi.getWoNo()+"未关联脱敏任务！");
				message = "工单:"+pwi.getWoNo()+"未关联脱敏任务！";
			}else{
				logger.error("工单:"+pwi.getWoNo()+"脱敏状态错误，未知状态！");
				message = "工单:"+pwi.getWoNo()+"脱敏状态错误，未知状态！";
			}
		}else {//pwiList.size()>1
			logger.error("找到多个相同ID工单记录！");
			message = "找到多个相同ID工单记录！";
		}
		return message;
	};
	
	/**
	 * 确认落地工单信息
	 */
//	public String makesureWoMessage(String woNd) {
	public String makeSFWoMessage(PortWoInfo pwi,String flag) {	
		String message = "0";
		//工单信息确认接口
		try{
			String portModel2 = ParamUtil.paramMap.get("SEMENTE_PORT_MASKSURE");
			if(portModel2==null||"".equals(portModel2.trim())){
				logger.error("参数SEMENTE_PORT_MASKSURE，确认工单信息接口为空或不存在！");
				message = "参数SEMENTE_PORT_MASKSURE，确认工单信息接口为空或不存在！";
			}else{
				JSONObject jsobj = new JSONObject(); 
				jsobj.put("ticketId", pwi.getWoNo());//工单ID
				jsobj.put("desenitizationd", flag);//是否脱敏 脱敏标识：0 是; 1否
				JSONArray jsona = new JSONArray();
				jsona.add(jsobj);
				JSONArray jsona1 = HttpUtils.sendPost(portModel2, jsona); 
				JSONObject jsobj1 = (JSONObject)jsona1.get(0);
				message = jsobj1.getString("content");
                pwi.setFlagEncrypt(flag);
                if("1".equals(flag)){
                	pwi.setAttribute3("0");
                }else if("0".equals(flag)){
                	pwi.setAttribute3("2");
                }
				pwi.setAttribute1(jsobj1.toString());
                portInfoMapper.updateSelective(pwi);
				
				
			}
		}catch(Exception e){
			e.printStackTrace();
			logger.error(e);
			message = e.toString();
		}
		return message;
	}
	/**
	 * 获取用户
	 */
	public Map getUserMap(){
		Map<String,String> userMap = new HashMap();
		List<Users> usersList = usersMapper.queryAllUsers();
		for(int i=0;i<usersList.size();i++){
			Users user = usersList.get(i);
			String userlogin = user.getUserLogin();
			if(userlogin!=null&&!"".equals(userlogin)){
				userMap.put(userlogin, userlogin);
			}
		}
		return userMap;
	}
	/**
	 * 获取工单状态
	 */
	public Map getWoStatusMap(){
		Map<String,String> statusMap = new HashMap();
		List<String> statusList = portInfoMapper.getWoStatusMap();
		for(int i=0;i<statusList.size();i++){
			String status = statusList.get(i);
			if(status!=null&&!"".equals(status)){
				statusMap.put(status, status);
			}
		}
		return statusMap;
	}
	
	public Map getApplyPersonMap(){
		Map<String,String> applyPersonMap = new HashMap();
		List<String> personList = portInfoMapper.getApplyPersonMap();
		for(int i=0;i<personList.size();i++){
			String person = personList.get(i);
			if(person!=null&&!"".equals(person)){
				applyPersonMap.put(person, person);
			}
		}
		return applyPersonMap;
	}
	
	public Map getDataExpPersonMap(){
		Map<String,String> dataExpPersonMap = new HashMap();
		List<String> dataExpPersonList = portInfoMapper.getDataExpPersonMap();
		for(int i=0;i<dataExpPersonList.size();i++){
			String dataExpPerson = dataExpPersonList.get(i);
			if(dataExpPerson!=null&&!"".equals(dataExpPerson)){
				dataExpPersonMap.put(dataExpPerson, dataExpPerson);
			}
		}
		return dataExpPersonMap;
	}
	
	public Map getDealPersonMap(){
		Map<String,String> dealPersonMap = new HashMap();
		List<String> dealPersonList = portInfoMapper.getDealPersonMap();
		for(int i=0;i<dealPersonList.size();i++){
			String dealPerson = dealPersonList.get(i);
			if(dealPerson!=null&&!"".equals(dealPerson)){
				dealPersonMap.put(dealPerson, dealPerson);
			}
		}
		return dealPersonMap;
	}
	/**
	 * 删除原关联任务关联任务状态更新为'未关联'
	 * @param ids
	 * @param woNo
	 */
	public String delWoTask(String woNo){
		String flag = "0";
		try{
			portInfoMapper.delWoTask(woNo);
			List<PortWoInfo> pwiList = portInfoMapper.getImportBaseInfoSort(woNo);
			if(pwiList!=null&&pwiList.size()>0){
				for(int i=0;i<pwiList.size();i++){
					PortWoInfo pwi = (PortWoInfo)pwiList.get(0);
					pwi.setFlagSuccessEncrypt("2");
					portInfoMapper.updateSelective(pwi);
				}
			}
		}catch(Exception e){
			logger.error(e);
			flag = "1";
		}
		return flag;
	}
}