package com.zhhr.dao;

import java.util.List;
import java.util.Map;

import org.apache.ibatis.annotations.Param;

import com.zhhr.entity.Parameters;
import com.zhhr.entity.SecurityRules;
import com.zhhr.vo.SecurityRulesBean;
import com.zhhr.vo.SecurityRulesInf;

public interface SecurityRulesMapper {
    int deleteByPrimaryKey(String[] arrIds);

    int insert(SecurityRules record);

    int insertSelective(SecurityRules record);

    SecurityRules selectByPrimaryKey(String securityRuleId);

    int updateByPrimaryKeySelective(SecurityRules record);

    int updateByPrimaryKeyWithBLOBs(SecurityRules record);

    int updateByPrimaryKey(SecurityRules record);

	/**
	 * @author lgw
	 * @date 2016-12-21 上午10:26:57
	 * @return
	 * @List<Parameters>
	 */
	List<SecurityRules> pageQuery(
			@Param("common")Character common,
			@Param("securityRuleName")String securityRuleName,
			@Param("type")String type,
			@Param("level")String level);

	/**
	 * @author lgw
	 * @date 2016-12-21 下午08:18:25
	 * @param securityRuleActualName
	 * @return
	 * @int
	 */
	List<SecurityRules> queryBySecurityRuleName(@Param("securityRuleName")String securityRuleName);

	/**
	 * @param elementId
	 * @return
	 * @List<SecurityRules>
	 */
	List<SecurityRules> getSRuleNameByElementId(@Param("elementId")String elementId);
	/**
	 * 根据模板id查询出模板下的算法名称和算法的id
	 * @author zhangxiaoshan
	 * @param emplateId
	 * @return
	 */
	
	List<SecurityRules> querySecurityIdAndNameByTemplateId(@Param("templateId")String templateId);

	/**
	 * @return
	 * @List<Map<String,String>>
	 */
	List<Map<String, String>> getSecurityNameAll();

	/**
	 * 查询算法展示密钥管理页面
	 * @param securityRuleName
	 * @return
	 * @List<SecurityRules>
	 */
	List<SecurityRules> querySecurityRules(@Param("securityRuleName")String securityRuleName);
	
	/**
	 * 根据算法的class名称查询算法的id
	 * @param securityRuleActualName
	 * @return
	 */
	String querySecurityRulesIdByClassName(@Param("securityRuleActualName")String securityRuleActualName);

	/**
	 * 通过老系统描述设定值"OLD"删除
	 * @date 2017-2-15 上午11:33:32
	 * @void
	 */
	void deleteByDescription();
	
	/**
	 * 初始化查询算法，生成文件
	 * @return List<SecurityRulesInf>  
	 * @author zhanglq
	 * @date 2017-2-12
	 */
	List<SecurityRulesInf> queryInitSecurityRules();
	
	SecurityRulesInf querySecurityRulesInfById(String securityRuleId);
	
	List<Map<String,String>> getSecurityRuleIdAndName();
	/**
	 * 查询出一个完整的算法用于脱敏预览生成
	 * class文件
	 * zxs
	 * @param securityRuleId
	 * @return
	 */
	SecurityRulesInf getSecurityRuleEntity(String securityRuleId);


	String getSecurityRuleIdByName(String securityRuleName);

}