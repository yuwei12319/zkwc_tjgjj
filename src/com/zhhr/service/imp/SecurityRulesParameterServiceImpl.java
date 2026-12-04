/**
 * 
 */
package com.zhhr.service.imp;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Resource;

import org.springframework.stereotype.Service;

import com.alibaba.fastjson.JSON;
import com.zhhr.dao.SecurityRulesParameterMapper;
import com.zhhr.entity.SecurityRulesParameter;
import com.zhhr.service.SecurityRulesParameterService;

/**
 * @author ibelieve
 * @date 2016-12-28 上午10:05:30
 */
@Service("securityRulesParameterService")
public class SecurityRulesParameterServiceImpl implements
		SecurityRulesParameterService {

	@Resource
	private SecurityRulesParameterMapper securityRulesParameterMapper;
	

	@Override
	public List<SecurityRulesParameter> getParameterBySRId(String securityRuleId) {
		return securityRulesParameterMapper.getParameterBySRId(securityRuleId);
	}

	@Override
	public int deleteByPrimaryKey(String ids) {
		String[] arrIds = ids.split(",");
		return securityRulesParameterMapper.deleteByPrimaryKey(arrIds);
	}
	
	@Override
	public int UpdateParameterValueByName(SecurityRulesParameter securityRulesParameter) {
		return securityRulesParameterMapper.UpdateParameterValueByName(securityRulesParameter);
	}

	@Override
	public int insert(SecurityRulesParameter record) {
		return securityRulesParameterMapper.insert(record);
	}

	@Override
	public int deleteBySecurityRuleId(String securityRuleId) {
		return securityRulesParameterMapper.deleteBySecurityRuleIds(securityRuleId);
	}

	@Override
	public String getPrameterValue(String securityRuleId, String type, String securityRuleName) {

    List<Map<String, String>> list= securityRulesParameterMapper.getPrameterValue(securityRuleId,type,securityRuleName);
//    REPLACE_AFTER    后n位
//    REPLACE_BEFOR    前n位
//    REPLACE_LENGTH   截止位
//    REPLACE_START    起始位
//    REPLACE_STR      替换内容
//    REPLACE_TYPE     类型
    Map<String, String>tmp=new HashMap<String, String>();
    for (Map<String, String> map : list) {
		//	System.out.println(map.get("PARAMETER_NAME"));
		//	System.out.println(map.get("PARAMETER_VALUE"));
			tmp.put(map.get("PARAMETER_NAME"), map.get("PARAMETER_VALUE"));
		}
		return JSON.toJSONString(tmp);
	}

	@Override
	public int updateGDTHPrameterValue(String securityRuleId, String type, String securityRuleName, String param,String value) {
		SecurityRulesParameter srp=new SecurityRulesParameter();
		   int i=0;
			String[] split = value.split("\\&g&");
			for (int j = 0; j < split.length; j++) {
				srp.setSecurityRuleId(securityRuleId);
					if(j==0){					
						srp.setParameterName("REPLACE_START");
						srp.setParameterValue(split[0]);
					}
					if(j==1){					
						srp.setParameterName("REPLACE_LENGTH");
						srp.setParameterValue(split[1]);
					}
				if(j==2){					
					srp.setParameterName("REPLACE_BEFOR");
					srp.setParameterValue(split[2]);
				}
				if(j==3){					
					srp.setParameterName("REPLACE_AFTER");
					srp.setParameterValue(split[3]);
				}
				if(j==4){					
					srp.setParameterName("REPLACE_STR");
					srp.setParameterValue(split[4]);
				}
				i+=securityRulesParameterMapper.UpdateParameterValueByName(srp);
				srp=new SecurityRulesParameter();
			}
		return i;
	}
	
	@Override
	public Map<String,String> getPrameterMap(String securityRuleId, String type, String securityRuleName) {

	    List<Map<String, String>> list= securityRulesParameterMapper.getPrameterMap(securityRuleId,type,securityRuleName);
	    Map<String, String>tmp=new HashMap<String, String>();
	    for (Map<String, String> map : list) {
			//	System.out.println(map.get("PARAMETER_NAME"));
			//	System.out.println(map.get("PARAMETER_VALUE"));
				tmp.put(map.get("PARAMETER_NAME"), map.get("PARAMETER_VALUE"));
			}
			return tmp;
	}
	
	
}
