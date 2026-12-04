/**
 * 
 */
package com.zhhr.service.imp;

import java.io.File;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.github.pagehelper.PageInfo;
import com.zhhr.dao.SecurityRulesMapper;
import com.zhhr.dao.SecurityRulesParameterMapper;
import com.zhhr.dao.TemplateRelationMapper;
import com.zhhr.entity.SecurityRules;
import com.zhhr.entity.SecurityRulesParameter;
import com.zhhr.service.SecurityRuleService;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.UUIDUtil;
import com.zhhr.vo.SecurityRulesBean;

/**
 * @author lgw
 */
@Service("securityRuleService")
public class SecurityRuleServiceImpl implements SecurityRuleService {

	@Resource
	private SecurityRulesMapper securityRulesMapper;
	@Resource
	private SecurityRulesParameterMapper securityRulesParameterMapper;
    @Resource
    private TemplateRelationMapper templateRelationMapper;
	@Override
	public List<SecurityRules> pageQuery(Character common,String securityRuleName,String type,String level) {
		return securityRulesMapper.pageQuery(common,securityRuleName,type,level);
	}
	
	@Transactional
	@Override
	public int deleteByPrimaryKey(String ids) {

		String[] arrIds = ids.split(",");
		try {
			//查询算法是否已被模板使用,若使用禁止删除
			for(int i=0;i<arrIds.length;i++){
				
				List<String> tempIdList = templateRelationMapper.getTemplateIdBySecurityId(arrIds[i]);
				if(tempIdList != null && tempIdList.size()>0){
					return -1;
				}
			}
			int num = securityRulesParameterMapper.deleteBySecurityRuleId(arrIds);
			int num1 = securityRulesMapper.deleteByPrimaryKey(arrIds);
			return num1;
			
		} catch (Exception e) {
			e.printStackTrace();
			return 0;
		}
		
	}

	
	@Override
	public List<SecurityRules> queryBySecurityRuleName(String securityRuleName) {

		return securityRulesMapper.queryBySecurityRuleName(securityRuleName);
	}

	//添加算法
	@Transactional
	@Override
	public int saveSecurityRules(SecurityRules securityRules,HttpServletRequest request) {

		SecurityRulesParameter  securityRulesParameter = new SecurityRulesParameter();
		try {
			int num = securityRulesMapper.insertSelective(securityRules);
			//names 参数名 types 参数类型
			try {
				String[] names = request.getParameterValues("parameterName");
				//String[] types = request.getParameterValues("parameterType");
				String[] descriptions = request.getParameterValues("desc");
				if(names != null && descriptions != null){
					for(int i=0;i<names.length;i++){
						securityRulesParameter.setCreatedBy(securityRules.getCreatedBy());
						securityRulesParameter.setId(UUIDUtil.getUUID());
						securityRulesParameter.setSecurityRuleId(securityRules.getSecurityRuleId());
						securityRulesParameter.setParameterName(names[i]);
						securityRulesParameter.setType("2");
						securityRulesParameter.setDescription(descriptions[i]);
						securityRulesParameter.setCreationDate(new Date());
						securityRulesParameter.setAttribute1(String.valueOf(i+1));
						securityRulesParameterMapper.insertSelective(securityRulesParameter);
					}
				}
			} catch (Exception e) {
				e.printStackTrace();
				return 0;
			}
			return num; 
		} catch (Exception e) {
			e.printStackTrace();
			return 0; 
		}
	}

	
	@Override
	public SecurityRules getSecurityRuleByPrimaryKey(String securityRuleId) {
		return securityRulesMapper.selectByPrimaryKey(securityRuleId);
	}

	//修改算法
	@Transactional
	@Override
	public int updateByPrimaryKeySelective(SecurityRules securityRules,HttpServletRequest request) {
		try {
			int num = securityRulesMapper.updateByPrimaryKeySelective(securityRules);
			//删除本地算法Class文件
			String LOG_FILE_PATH = ParamUtil.getParamValue("LOG_FILE_PATH")!=null?ParamUtil.getParamValue("LOG_FILE_PATH"):"/usr/tmp/";
			File file=new File(LOG_FILE_PATH+File.separator+securityRules.getSecurityRuleActualName());
			file.delete();
			try {
				String [] arr = new String[1];
				arr[0] = securityRules.getSecurityRuleId();
				
				securityRulesParameterMapper.deleteBySecurityRuleId(arr);
				String[] names = request.getParameterValues("parameterName");
				//String[] types = request.getParameterValues("parameterType");
				String[] descriptions = request.getParameterValues("desc");
				if(names != null && descriptions != null){
					for(int i=0;i<names.length;i++){
						SecurityRulesParameter srp = securityRulesParameterMapper.selectBySridAndName(securityRules.getSecurityRuleId(),names[i]);
						if(srp == null){
							SecurityRulesParameter securityRulesParameter = new SecurityRulesParameter();
							securityRulesParameter.setCreatedBy(securityRules.getLastUpdatedBy());
							securityRulesParameter.setId(UUIDUtil.getUUID());
							securityRulesParameter.setSecurityRuleId(securityRules.getSecurityRuleId());
							securityRulesParameter.setParameterName(names[i]);
							securityRulesParameter.setType("2");
							securityRulesParameter.setDescription(descriptions[i]);
							securityRulesParameter.setCreationDate(securityRules.getLastUpdatedDate());
							securityRulesParameter.setAttribute1(String.valueOf(i+1));
							securityRulesParameterMapper.insertSelective(securityRulesParameter);
						}else{
							srp.setParameterName(names[i]);
							srp.setDescription(descriptions[i]);
							srp.setLastUpdatedBy(securityRules.getLastUpdatedBy());
							srp.setLastUpdateDate(securityRules.getLastUpdatedDate());
							securityRulesParameterMapper.updateByPrimaryKeySelective(srp);
						}
					}
				}
			} catch (Exception e) {
				e.printStackTrace();
				return 0;
			}
			return num;
		} catch (Exception e) {
			return 0;
		}
		
	}

	@Override
	public List<SecurityRules> getSRuleNameByElementId(String elementId) {
		
		return securityRulesMapper.getSRuleNameByElementId(elementId);
	}

	/**
	 * 密钥管理界面展示
	 */
	@Override
	public PageInfo<SecurityRulesBean> getSecretKeyPage(String securityRuleName) {
		// TODO Auto-generated method stub
		List<SecurityRulesBean> srbList = new ArrayList<SecurityRulesBean>();
		List<SecurityRules> list = securityRulesMapper.querySecurityRules(securityRuleName);
		PageInfo<SecurityRules> pi = new PageInfo<SecurityRules>(list);
		for(int i=0;i<list.size();i++){
			SecurityRulesBean srb = new SecurityRulesBean();
			SecurityRules securityRules = list.get(i);
			srb.setSecurityRuleId(securityRules.getSecurityRuleId());
			srb.setSecurityRuleName(securityRules.getSecurityRuleName());
			srb.setType(securityRules.getType());
			List<SecurityRulesParameter> list2 = securityRulesParameterMapper.getParameterBySRId(securityRules.getSecurityRuleId());
			if(list2 != null && list2.size()>0){
				srb.setParamList(list2);
			}
			srbList.add(srb);
		}
		PageInfo<SecurityRulesBean> beanpi = new PageInfo<SecurityRulesBean>(srbList);
		beanpi.setTotal(pi.getTotal());
		return beanpi ;
	}

	/* 
	 * 通过老系统描述设定值"OLD"删除
	 */
	@Override
	public void deleteByDescription() {
		
		securityRulesMapper.deleteByDescription();
	}
	
	
}
