/**
 * 
 */
package com.zhhr.controller.math;

import java.util.Date;
import java.util.List;

import javax.annotation.Resource;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.core.utils.StringEncrypter;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.zhhr.controller.BaseController;
import com.zhhr.dao.SecretHisMapper;
import com.zhhr.entity.Parameters;
import com.zhhr.entity.SecretHis;
import com.zhhr.entity.Users;
import com.zhhr.service.ParametersService;
import com.zhhr.service.SecurityRuleService;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.UUIDUtil;
import com.zhhr.vo.SecurityRulesBean;

/**
 * @author lgw
 * @date 2016-12-27 下午02:14:06
 */
@Controller
@RequestMapping("/math/secretKey")
public class SecretKeyController extends BaseController{

	//参数名
	private String secretKeyName = "全局密钥";
	@Resource
	private ParametersService parameterService;
	
	@Resource
	private SecurityRuleService securityRuleService;
	
	@Resource
	private SecretHisMapper secetHisMapper;
	/**
	 * 页面展示
	 */
	@RequestMapping("/getSecretKeyPage")
	public void getSecretKeyPage(
			@RequestParam(required=true,defaultValue="1") int page,
			@RequestParam(required=true,defaultValue="10") int rows,
			@RequestParam(required=true,defaultValue="")String securityRuleName){
		//分页回显
		PageHelper.startPage(page, rows);
		securityRuleName = securityRuleName ==null?securityRuleName:securityRuleName.replace("_","\\_");
		PageInfo<SecurityRulesBean> pi = securityRuleService.getSecretKeyPage(securityRuleName.trim());
		this.easyui_outPageJsonByMsg(pi.getList(), pi.getTotal(), "", "yyyy-MM-dd HH:mm:ss");
	}
	/**
	 * 生成随机密钥
	 */
	@RequestMapping("/createSecretKey")
	public void createSecretKey(){
		String secretKey = UUIDUtil.getUUID().substring(0, 16);
		this.outJsonStringOther(secretKey);
	}
	/**
	 * 保存密钥
	 */
	@RequestMapping("/saveSecretKey")
	public void saveSecretKey(@RequestParam(required=true,defaultValue="") String secretKeys){
		
		try {
			Users user = (Users) this.session.getAttribute("user");
			//根据参数名查询是否已存在,是,更新.否,添加
			Parameters parameter1 = parameterService.selectParameterByName(secretKeyName);
			int num = 0;
			String arithmeticKeyStr = StringEncrypter.arithmeticKeyStr1(secretKeys);
			if(parameter1 != null){
				parameter1.setValue(secretKeys);
				parameter1.setLastUpdateDate(new Date());
				parameter1.setLastUpdatedBy(user.getUserId());
				parameter1.setAttribute1(arithmeticKeyStr);
				num =parameterService.updateByName(parameter1);
			}else{
				Parameters parameter = new Parameters(); 
				parameter.setParameterId(UUIDUtil.getUUID());
				parameter.setName(secretKeyName);
				parameter.setDescription("全局密钥");
				parameter.setCreatedBy(user.getUserId());
				parameter.setCreationDate(new Date());
				parameter.setLastUpdateDate(new Date());
				parameter.setValue(secretKeys);
				parameter.setCode("secretkey");
				parameter.setType("tuomin");
				parameter.setAttribute1(arithmeticKeyStr);
				num = parameterService.saveParameter(parameter);
			}
			try{
				SecretHis sk = new SecretHis();
				sk.setSecretHisId(UUIDUtil.getUUID());
				sk.setSecretKey(secretKeys);
				sk.setArithmeticKey(arithmeticKeyStr);
				sk.setCreatedBy(user.getUserId());
				sk.setCreateDate(new Date());
				sk.setLastUpdateDate(new Date());
				sk.setLastUpdatedBy(user.getUserId());
				secetHisMapper.insertSelective(sk);
			}catch(Exception e){
				e.printStackTrace();
			}
			
			if(num==1){
				this.easyui_outJsonByMsg("保存成功");
			}else{
				this.easyui_outJsonByErrorMsg("保存失败");
			}
			
			ParamUtil.setParam();//系统参数同步
			
		} catch (Exception e) {
			// TODO: handle exception
			e.printStackTrace();
			this.easyui_outJsonByErrorMsg("保存失败");
		}
		
	}
	
	/**
	 * 历史密钥
	 */
	@RequestMapping("/getSecretKeyHis")
	public void getSecretKeyHis(@RequestParam(required=true,defaultValue="1") Integer page,
			@RequestParam(required=true,defaultValue="10") Integer rows){
		PageHelper.startPage(page, rows);
		List<SecretHis> list = secetHisMapper.selectSecretHis();
		PageInfo<SecretHis> pi = new PageInfo<SecretHis>(list);
		this.easyui_outPageJsonByMsg(pi.getList(), pi.getTotal(),"","yyyy-MM-dd HH:mm:ss");
	}	
	
	
	@RequestMapping("/getParam")
	public void getParam(){
		String value = ParamUtil.getParamValue("secretkey");
		this.easyui_outJsonByMsg(value);
	}
}
