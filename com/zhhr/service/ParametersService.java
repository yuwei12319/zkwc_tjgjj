package com.zhhr.service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.servlet.http.HttpServletResponse;

import org.apache.ibatis.annotations.Param;
import org.springframework.web.multipart.MultipartFile;

import com.zhhr.entity.ElementSearchDetails;
import com.zhhr.entity.Parameters;
import com.zhhr.entity.Users;
import com.zhhr.vo.ElementRulesRelationBean;
import com.zhhr.vo.ElementRulesRelationVo;
import com.zhhr.vo.ElementSearchDetailsBean;
import com.zhhr.vo.SecurityRegexRelationBean;

public interface ParametersService {
	//展示数据
	public List<Parameters> getParameterstPage(String type,String search);
	
	//根据参数名查询是否重复
	public int selectCountByName(String name);
	
	//根据参数标识查询是否重复
	public int selectCountByCode(String paramterId,String Code);
	
	//保存系统参数
	public int saveParameter(Parameters parameters);
	
	//根据主键回显参数
	public Parameters getParameterByPrimaryKey(String parameterId);
	
	//更新系统参数
	public int updateByPrimaryKeySelective(Parameters parameter);
	
	//删除系统参数
	public int delParameters(String ids);

	/**
	 * 根据参数名更新
	 * @param secretKeyName
	 * @return
	 * @int
	 */
	public int updateByName(Parameters parameter);

	/**
	 * 根据参数名查询
	 * @param secretKeyName
	 * @return
	 * @Parameters
	 */
	public Parameters selectParameterByName(String secretKeyName);
	
	//elementSearchDetails  CRUD   QSF 170609
	public List<ElementSearchDetailsBean> getRegexparaPage(String sort,String order,String name);
	public int selectCountByElementName(String elementName);
	public int saveRegexParameter(ElementSearchDetails elementSearchDetailsBean);
	public int delRegexParameters(String ids);
	public int updateByElementId(ElementSearchDetails elementSearchDetails);
	public ElementSearchDetails getElementByPrimaryKey(String elementId);
//	public List<ElementSearchDetailsBean> getRegexSecurityRelationPage(String sort,String order,String name);
	public List<SecurityRegexRelationBean> getRegexSecurityRelationPage(String sort,String order,String name);
     //qsf 170621
	public ElementRulesRelationBean getRegexSecurityRelationByPrimaryKey(
			String id);
//查询是否存在
	public ElementRulesRelationBean selectCountByElementidAndSecurityruleid(
			String elementIds,
				String securityRuleIds);
//删除已存在
	public int delRelationParameters(String string);
//添加
	public int insertERR(ElementRulesRelationBean elementRulesRelationBean);
//查询配置
	public ElementRulesRelationBean getERRByElementidAndSecurityruleid(
			String elementIds,
				String securityRuleIds);
//修订
	public int updateERRById(String id);
//删除
	public int deleteRelationByPrimaryKey(List<String> idList);
//查询修改项
	public List<ElementRulesRelationVo> getRelationByPrimaryKey(String templateId);

	public ElementRulesRelationBean getElementidByElementname(String elementIds);

	public ElementRulesRelationBean getSecurityidBySecurity(String securityRuleIds);

	public ElementRulesRelationBean getERRByPrimaryKey(String id);

	public int updateElementRuleRelationById(ElementRulesRelationBean elementRulesRelationBean);

	public List<ElementRulesRelationBean> getERRByElementid(String id);

	public String writetoexcel(String elementId, HttpServletResponse response);

	public String getExcelData(String exName, MultipartFile uploadfile, Users user);
//export syspara
	public String writeSysPara2excel(String parameterId, HttpServletResponse response);
//import syspara
	public String getSysParaByExcel(String exName, MultipartFile uploadfile, Users user);
//export dicpara
	public String writeSysDic2excel(String id, HttpServletResponse response);
//import dicpara
	public String getSysDicByExcel(String exName, MultipartFile uploadfile, Users user);
	
	public Parameters selectParameterByCode(String code);
	
	/**
	 * 执行sql更新
	 * @param sql
	 * @return
	 */
	public int  executeSQL(String sql);
	 /**
		 * 执行sql查询
		 * @param sql
		 * @return
		 */
	public List<Map> querySQL(String sql);

	/**
	 * 执行sql查询
	 * @param sql
	 * @return LinkedHashMap
	 */
	List<LinkedHashMap<String, String>> queryBySQL(String sql);
}
