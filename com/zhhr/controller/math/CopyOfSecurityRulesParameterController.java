/**
 * 
 */
package com.zhhr.controller.math;

import java.util.Date;
import java.util.List;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;

import org.apache.log4j.Logger;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.github.pagehelper.PageInfo;
//import com.ibm.db2.jcc.am.ee;
import com.zhhr.controller.BaseController;
import com.zhhr.entity.SecurityRulesParameter;
import com.zhhr.entity.Users;
import com.zhhr.service.SecurityRulesParameterService;
import com.zhhr.util.UUIDUtil;
import com.zhhr.vo.SRPList;

/**
 * @author ibelieve
 * @date 2016-12-27 下午11:02:26
 */
@Controller
@RequestMapping("/math/key_management/copy")
public class CopyOfSecurityRulesParameterController extends BaseController{

	/** serialVersionUID*/
	private static final long serialVersionUID = -3401101182402579091L;
	Logger logger = Logger.getLogger(SecurityRulesParameterController.class);
	@Resource
	private SecurityRulesParameterService securityRulesParameterService;
	
	@RequestMapping("/addSecurityParameter")
	public void addSecurityParameter(HttpServletRequest request,
			@RequestParam("securityRuleId")String securityRuleId){
		try { 
			int num = 0;
			String aaa = request.getParameter("parameterNamess");
			
			System.out.println(">>>aaa=:"+aaa);
			String parameterNamess = aaa;
			//String parameterNamess = new String(aaa.getBytes("UTF-8"),"ISO-8859-1");
		
			
				String[] parameterNames = null;
			String[] parameterValues = null;
			if(null !=  aaa && !aaa.trim().equals("")){
				String parameterValuess = request.getParameter("parameterValuess");
			parameterNames = parameterNamess.split(",");
			 parameterValues = parameterValuess.split(",");
			}else{
			
			 parameterNames = request.getParameterValues("parameterName");
			 parameterValues = request.getParameterValues("parameterValue");
			 
			 System.out.println(">>parameterNames==:"+parameterNames);
			 System.out.println(">>parameterValues==:"+parameterValues);
			}
			
			
			
			//String[] parameterNames = request.getParameterValues("parameterName");
			//String[] parameterValues = request.getParameterValues("parameterValue");
			List<SecurityRulesParameter> list = securityRulesParameterService.getParameterBySRId(securityRuleId);
			for(int i=0;i<list.size();i++){
				if((("".equals(parameterNames[i])) || null == parameterNames[i]) || 
					(("".equals(parameterValues[i])) || null == parameterValues[i]) ){
					continue;
				}
				SecurityRulesParameter securityRulesParameter = list.get(i);
				
				
				
				securityRulesParameter.setSecurityRuleId(securityRuleId);
				securityRulesParameter.setParameterValue(parameterValues[i]);
				securityRulesParameter.setParameterName(parameterNames[i]);
				
				logger.info("securityRuleId==:"+securityRuleId);
				logger.info("ParameterValue==:"+securityRulesParameter.getParameterValue());
				logger.info("ParameterName==:"+securityRulesParameter.getParameterName());
				
				num += securityRulesParameterService.UpdateParameterValueByName(securityRulesParameter);
			}
			
			this.easyui_outJsonByMsg("设置参数成功!");
			
		} catch (Exception e) {
			e.printStackTrace();
			this.easyui_outJsonByErrorMsg("设置参数失败!");
		}
		
	}
	
	/**
	 * 添加参数
	 */
	@RequestMapping("/addSecurityRulesParame")
	public void addSecurityRulesParame(SRPList list,String securityRuleId){
		Users user = (Users) this.session.getAttribute("user");
		if(list == null || list.getSrpList().size() == 0){
			this.easyui_outJsonByErrorMsg("设置参数失败!");
		}
		
		for(int i = 0;i < list.getSrpList().size();i++){
			SecurityRulesParameter srp = list.getSrpList().get(i);
			srp.setId(UUIDUtil.getUUID());
			srp.setCreationDate(new Date());
			srp.setCreatedBy(user.getUserId());
			srp.setLastUpdateDate(new Date());
			srp.setLastUpdatedBy(user.getUserId());
			securityRulesParameterService.UpdateParameterValueByName(srp);
		}
		this.easyui_outJsonByMsg("设置参数成功!");
	}
	
	/**
	 * 根据算法ID查询算法参数
	 */
	@RequestMapping("/getParameterBySRId")
	public void getParameterBySRId(@RequestParam(defaultValue="") String securityRuleId){
		List<SecurityRulesParameter> list = securityRulesParameterService.getParameterBySRId(securityRuleId);
		PageInfo<SecurityRulesParameter> pi = new PageInfo<SecurityRulesParameter>(list);
		this.easyui_outPageJsonByMsg(pi.getList(), 0L, "", "");
	}
	@RequestMapping("/getPrameterValue")
	public void getPrameterValue(@RequestParam(defaultValue="") String securityRuleId,@RequestParam(defaultValue="") String type,
			@RequestParam(defaultValue="") String securityRuleName){
		try {
			securityRuleName= java.net.URLDecoder.decode(securityRuleName,"UTF-8"); 
			String msg=securityRulesParameterService.getPrameterValue(securityRuleId,type,securityRuleName);
			logger.info(msg);
			this.easyui_outJsonByMsg(msg);
		} catch (Exception e) {
			e.printStackTrace();
			this.easyui_outJsonByErrorMsg("取值失败："+e.toString());
		}
	}	
	@RequestMapping("/updateGDTHPrameterValue")
	public void updateGDTHPrameterValue(@RequestParam(defaultValue="") String securityRuleId,@RequestParam(defaultValue="") String type,
			@RequestParam(defaultValue="") String securityRuleName,@RequestParam(defaultValue="") String param,@RequestParam(defaultValue="") String str){
		try {
			//securityRuleName= java.net.URLDecoder.decode(securityRuleName,"UTF-8"); 
			logger.info("设置参数开始："+securityRuleId+"--"+securityRuleName+"--"+str);
			int msg=securityRulesParameterService.updateGDTHPrameterValue(securityRuleId,type,securityRuleName,param,str);
			if(msg==5){
				this.easyui_outJsonByMsg("成功!");
				logger.info("设置参数结束");
			}else {
				logger.error("设置参数失败");
				this.easyui_outJsonByErrorMsg("失败!");
			}
		} catch (Exception e) {
			e.printStackTrace();
			logger.error("设置参数失败");
			this.easyui_outJsonByErrorMsg("失败："+e.toString());
		}
	}	
}
