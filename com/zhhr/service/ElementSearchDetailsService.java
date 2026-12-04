/**
 * 
 */
package com.zhhr.service;

import java.util.List;
import java.util.Map;

import com.zhhr.entity.ElementSearchDetails;

/**
 * @author ibelieve
 * @date 2016-12-23 下午02:44:16
 */
public interface ElementSearchDetailsService {

	/**
	 * @author lgw
	 * @return
	 * @List<ElementSearchDetails>
	 */
	List<ElementSearchDetails> ajaxList();
	
	
	public List<ElementSearchDetails> selectContent() ;

	/**
	 * @author lgw
	 * @return
	 * @List<String>
	 */
	List<ElementSearchDetails> getElementName(String templateId);

	/**
	 * 根据敏感信息名称获取敏感信息ID
	 * @author lgw
	 * @param ss4
	 * @void
	 */
	String getElementIdByName(String ss4);

	/**
	 * 保存敏感信息
	 * @return
	 * @int
	 */
	int saveElementSearchDetails(ElementSearchDetails elementSearchDetails);

	/**
	 * 删除上次迁入的老系统数据
	 * @date 2017-2-15 上午11:41:37
	 * @void
	 */
	void deleteByDescription();
    //查询未配置敏感信息

	List<ElementSearchDetails> unConfigList();
     //查询选中的
	List<ElementSearchDetails> getSelectById(String id);
	
	List<ElementSearchDetails> queryElementNameByScanTaskId(String scanTaskId);
	
	List<Map<String, String>> getRelationByElementId(String elementId);
	

}
