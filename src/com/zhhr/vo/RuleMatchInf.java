package com.zhhr.vo;

import java.lang.reflect.Method;
import java.sql.Blob;

/**
 * @author yuwei 算法对应正则信息 Jan 10, 2017 11:10:57 PM
 */
public class RuleMatchInf {

	private String eleName;// 正则表达式

	private String ruleName;// 算法名称

	private String ruleId;// 算法id

	private String elementId;// 敏感信息id(正则表达式id)

	private String attribute3;// 注释信息
    //1.正则算法、2.模型类
	private String searchType;
	//扫描类名称
	private String searchRuleClassNname;
	//扫描类二进制流
	private byte[] searchJavaClass;
	
	private Object algorithmObject; 
	
	private Method algorithmMethod;
	
	//精准黑名单 equal方式   
	private String attribute7;
	//模糊黑名单indexOf方式
	private String attribute8;
	//白名单  姓名 的姓  关键字
	private String attribute9;
	
	//扫描算法路径
	private String realPath;
	
	public String getRealPath() {
		return realPath;
	}

	public void setRealPath(String realPath) {
		this.realPath = realPath;
	}

	public String getAttribute7() {
		return attribute7;
	}

	public void setAttribute7(String attribute7) {
		this.attribute7 = attribute7;
	}

	public String getAttribute8() {
		return attribute8;
	}

	public void setAttribute8(String attribute8) {
		this.attribute8 = attribute8;
	}

	public String getAttribute9() {
		return attribute9;
	}

	public void setAttribute9(String attribute9) {
		this.attribute9 = attribute9;
	}

	/**
	 * @return the eleName
	 */
	public String getEleName() {
		return eleName;
	}

	/**
	 * @param eleName the eleName to set
	 */
	public void setEleName(String eleName) {
		this.eleName = eleName;
	}

	/**
	 * @return the ruleName
	 */
	public String getRuleName() {
		return ruleName;
	}

	/**
	 * @param ruleName the ruleName to set
	 */
	public void setRuleName(String ruleName) {
		this.ruleName = ruleName;
	}

	/**
	 * @return the ruleId
	 */
	public String getRuleId() {
		return ruleId;
	}

	/**
	 * @param ruleId the ruleId to set
	 */
	public void setRuleId(String ruleId) {
		this.ruleId = ruleId;
	}

	/**
	 * @return the elementId
	 */
	public String getElementId() {
		return elementId;
	}

	/**
	 * @param elementId the elementId to set
	 */
	public void setElementId(String elementId) {
		this.elementId = elementId;
	}

	public String getAttribute3() {
		return attribute3;
	}

	public void setAttribute3(String attribute3) {
		this.attribute3 = attribute3;
	}

	public String getSearchType() {
		return searchType;
	}

	public void setSearchType(String searchType) {
		this.searchType = searchType;
	}

	public String getSearchRuleClassNname() {
		return searchRuleClassNname;
	}

	public void setSearchRuleClassNname(String searchRuleClassNname) {
		this.searchRuleClassNname = searchRuleClassNname;
	}

	public byte[] getSearchJavaClass() {
		return searchJavaClass;
	}

	public void setSearchJavaClass(byte[] searchJavaClass) {
		this.searchJavaClass = searchJavaClass;
	}

	public Object getAlgorithmObject() {
		return algorithmObject;
	}

	public void setAlgorithmObject(Object algorithmObject) {
		this.algorithmObject = algorithmObject;
	}

	public Method getAlgorithmMethod() {
		return algorithmMethod;
	}

	public void setAlgorithmMethod(Method algorithmMethod) {
		this.algorithmMethod = algorithmMethod;
	}



}
