/**
 * 
 */
package com.zhhr.vo;

import java.util.ArrayList;
import java.util.List;

import com.zhhr.entity.SecurityRules;
import com.zhhr.entity.SecurityRulesParameter;

/**
 * @author lgw
 * @date 2017-1-5 下午02:00:36
 */
public class SecurityRulesBean extends SecurityRules{


	private List<SecurityRulesParameter> paramList = new ArrayList<SecurityRulesParameter>();
	
	public List<SecurityRulesParameter> getParamList() {
		return paramList;
	}

	public void setParamList(List<SecurityRulesParameter> paramList) {
		this.paramList = paramList;
	}

	
}
