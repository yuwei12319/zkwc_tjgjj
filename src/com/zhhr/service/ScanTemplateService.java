/**
 * 
 */
package com.zhhr.service;

import java.io.InputStream;
import java.util.List;
import java.util.Map;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.springframework.web.multipart.MultipartFile;

import com.zhhr.entity.ScanTemplate;
import com.zhhr.entity.Users;
import com.zhhr.vo.TemplateManagement;


/**
 * @author lgw
 * @date 2016-12-23 上午11:53:04
 */
public interface ScanTemplateService {

	/**
	 * @return
	 * @List<SecurityRules>
	 */
	List<ScanTemplate> getTemplatePage(String templateName);

	/**
	 * @param scanTemplate
	 * @param elementIds
	 * @param securityRuleIds
	 * @return
	 * @int
	 */
	int saveTemplate(ScanTemplate scanTemplate, String elementIds,
			String securityRuleIds);

	/**
	 * @param ids
	 * @return
	 * @int
	 */
	int deleteByPrimaryKey(String ids);

	/**
	 * @param templateId
	 * @return
	 * @ScanTemplate
	 */
	ScanTemplate getSecurityRuleByPrimaryKey(String templateId);

	/**
	 * @param templateId
	 * @return
	 * @TemplateManagement
	 */
	TemplateManagement getElementAndRuleById(String templateId);

	/**
	 * @param templateId
	 * @return
	 * @ScanTemplate
	 */
	ScanTemplate getScanTemplateByPrimaryKey(String templateId);

	/**
	 * @param template
	 * @param securityRuleIds 
	 * @param elementIds 
	 * @return
	 * @int
	 */
	int updateByPrimaryKeySelective(ScanTemplate template, String elementIds, String securityRuleIds);

	/**
	 * 
	 * @param templateName
	 * @return
	 * @List<ScanTemplate>
	 */
	List<ScanTemplate> queryByTemplateName(String templateName);

	/**
	 * @return
	 * @List<Map<String,String>>
	 */
	List<Map<String, String>> getSecurityNameAll();

	String writetoexcel(Map<String, List<String>> idNameWrite, HttpServletRequest request, HttpServletResponse response, List<String> templateNameList);

	String getExcelData(String exName, MultipartFile uploadfile, Users user);

	List<String> getwritetoexcel(String modeId);

	String getTemplateName(String modeId);

	int saveTemplate(ScanTemplate scanTemplate, String elementIds,String securityRuleIds,String elementGroupIds);

	int updateByPrimaryKeySelective(ScanTemplate template,String elementIds, String securityRuleIds,String elementGroupIds);
	
}
