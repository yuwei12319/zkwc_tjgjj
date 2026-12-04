/**
 * 
 */
package com.zhhr.service;

import java.util.List;

import javax.servlet.http.HttpServletRequest;

import com.zhhr.entity.Version;

/**
 * 版本信息
 * @author lgw
 * @date 2017-3-6 上午10:34:25
 */
public interface VersionService {

	/**
	 * 获取详细版本信息
	 * @author lgw
	 * @date 2017-3-6 上午10:39:20
	 * @return
	 * @List<Version>
	 */
	List<Version> getVersionMessage();

	/**
	 * 保存版本信息
	 * @author lgw
	 * @date 2017-3-23 上午11:39:14
	 * @param request
	 * @return
	 * @boolean
	 */
	boolean saveVersionMessage(HttpServletRequest request,String userId);

	/**
	 * 编辑版本信息
	 * @author lgw
	 * @date 2017-3-23 下午03:27:41
	 * @param request
	 * @param userId
	 * @return
	 * @boolean
	 */
	List<Version> getVersionMsgByName(String name);

}
