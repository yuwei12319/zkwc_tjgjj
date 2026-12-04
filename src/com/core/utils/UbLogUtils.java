package com.core.utils;

import java.util.Date;
import java.util.HashMap;
import java.util.Map;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;

import org.apache.log4j.Logger;

import com.github.pagehelper.StringUtil;
import com.zhhr.dao.TableTaskMapper;
import com.zhhr.dao.TaskMapper;
import com.zhhr.dao.UserbehaviorLogMapper;
import com.zhhr.entity.TableTask;
import com.zhhr.entity.Task;
import com.zhhr.entity.UserbehaviorLog;
import com.zhhr.entity.Users;
import com.zhhr.util.HttpUtils;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.SpringUtil;
import com.zhhr.util.UUIDUtil;

public class UbLogUtils {
	
	private static Logger logger = Logger.getLogger(UbLogUtils.class);
	private static HashMap<Integer, String > STATUS = new HashMap<Integer, String>(){/**
		 * 
		 */
		private static final long serialVersionUID = 1L;

	{  
	      put(0," 初始化 ");    
	      put(1," 预处理中 "); 
	      put(2," 预处理完成 "); 
	      put(3," 执行中 "); 
	      put(4," 成功 "); 
	      put(5," 失败 "); 
	      put(6," 暂停 "); 
	      put(7," 停止 "); 
	      put(8," 等待 "); 
	      put(9," 完成有失败 "); 
	      put(10," 预处理失败 "); 
	}}; 
/*	public static int insertUbLog(String ipAddr,String loginUser,String sessionId,String operationResult) {
		UserbehaviorLogMapper ubm = (UserbehaviorLogMapper) SpringUtil.getBean("userbehaviorLogMapper");
			UserbehaviorLog ubLog = new UserbehaviorLog();
			ubLog.setId(UUIDUtil.getUUID());
			ubLog.setIpAddr(ipAddr);
			ubLog.setLoginUser(loginUser);
			ubLog.setSessionId(sessionId);
			ubLog.setUbconfigId(null);
			ubLog.setOperationDetail(null);
			ubLog.setUrlParameters(null);
			ubLog.setOperationResult(operationResult);
			ubLog.setOperationTime(new Date());
			ubLog.setCreatedBy(loginUser);
			ubLog.setCreationDate(new Date());
			return ubm.insert(ubLog);
	}*/
	public static int insertUbLog(Users user, String operationResult) {
		if ("Y".equalsIgnoreCase(ParamUtil.getParamValue("USERBEHAVIOR_COLLECTION"))) {
			try {
				Map<String, String> map = user.getMap();
				UserbehaviorLogMapper ubm = (UserbehaviorLogMapper) SpringUtil.getBean("userbehaviorLogMapper");
				UserbehaviorLog ubLog = new UserbehaviorLog();
				ubLog.setId(UUIDUtil.getUUID());
				ubLog.setIpAddr(map.get("ipAddr"));
				ubLog.setLoginUser(user.getUserName());
				ubLog.setSessionId(map.get("sessionId"));
				ubLog.setUbconfigId(map.get("sourceURL"));
				ubLog.setOperationDetail(null);
				ubLog.setUrlParameters(null);
				ubLog.setOperationResult(operationResult);
				ubLog.setOperationTime(new Date());
				ubLog.setCreatedBy(user.getUserName());
				ubLog.setCreationDate(new Date());
				return ubm.insert(ubLog);
			} catch (Exception e) {
				logger.error("用户行为日记记录异常！");
				e.printStackTrace();
			}
			return -1;
		} else {
			return 0;
		}
	}
	
	public static int insertUbLog(Users user,String id,boolean isTableTask) {
		if ("Y".equalsIgnoreCase(ParamUtil.getParamValue("USERBEHAVIOR_COLLECTION"))) {
			try {
				String result="";
				String tableName="";
				if(isTableTask){
					TableTaskMapper ttm = (TableTaskMapper) SpringUtil.getBean("tableTaskMapper");
					TableTask  table=ttm.selectByPrimaryKey(id);
					result=table.getTableOwner()+"."+table.getTableName()+STATUS.get(table.getStatus())+(table.getRetmessage()==null?"":table.getRetmessage());
					tableName=table.getTableName();
					id=table.getTaskId();
				}else{
				    TaskMapper tm = (TaskMapper) SpringUtil.getBean("taskMapper");
					Task  task=tm.selectByPrimaryKey(id);
					result=task.getTaskName()+STATUS.get(task.getStatus())+(task.getRetmessage()==null?"":task.getRetmessage());		
				}
				
					
				Map<String, String> map = user.getMap();
				UserbehaviorLogMapper ubm = (UserbehaviorLogMapper) SpringUtil.getBean("userbehaviorLogMapper");
				UserbehaviorLog ubLog = new UserbehaviorLog();
				ubLog.setId(UUIDUtil.getUUID());
				ubLog.setIpAddr(map.get("ipAddr"));
				ubLog.setLoginUser(user.getUserName());
				ubLog.setSessionId(map.get("sessionId"));
				ubLog.setUbconfigId(map.get("sourceURL"));
				ubLog.setOperationDetail(null);
				ubLog.setUrlParameters(null);
				ubLog.setOperationResult(StringUtils.getRetMessage(result,30));
				ubLog.setOperationTime(new Date());
				ubLog.setCreatedBy(user.getUserName());
				ubLog.setCreationDate(new Date());
				ubLog.setAttribute1(id);
				//是否是表任务
				ubLog.setAttribute2(tableName);
				return ubm.insert(ubLog);
			} catch (Exception e) {
				logger.error("用户行为日记记录异常！");
				e.printStackTrace();
			}
			return -1;
		} else {
			return 0;
		}
	}
	public static Users setUBlogToUser(Users user, HttpServletRequest request) {
		if ("Y".equalsIgnoreCase(ParamUtil.getParamValue("USERBEHAVIOR_COLLECTION"))) {
			Map<String, String> map = new HashMap<String, String>();
			String sourceURL =getSourceUrl(request);
			map.put("ipAddr", HttpUtils.getIpAddr(request));
			map.put("sessionId", request.getSession().getId());
			map.put("sourceURL",  request.getRequestURI()+sourceURL);
			user.setMap(map);
			return user;
		} else {
			return user;
		}
	}
	public static void setUBlogToUser(Map<String, String> map , HttpServletRequest request) {
		if ("Y".equalsIgnoreCase(ParamUtil.getParamValue("USERBEHAVIOR_COLLECTION"))) {
			String sourceURL =getSourceUrl(request);
			map.put("ipAddr", HttpUtils.getIpAddr(request));
			map.put("sessionId", request.getSession().getId());
			map.put("sourceURL",  request.getRequestURI()+sourceURL);
		}
	}
	public static int insertUbLog(HttpSession session, HttpServletRequest request,String operationResult) {
		if ("Y".equalsIgnoreCase(ParamUtil.getParamValue("USERBEHAVIOR_COLLECTION"))) {
			Users user=(Users)session.getAttribute("user");
			if(null!= user){
				try {
					String sourceURL =getSourceUrl(request);
					UserbehaviorLogMapper ubm = (UserbehaviorLogMapper) SpringUtil.getBean("userbehaviorLogMapper");
					UserbehaviorLog ubLog = new UserbehaviorLog();
					ubLog.setId(UUIDUtil.getUUID());
					ubLog.setIpAddr(HttpUtils.getIpAddr(request));
					ubLog.setLoginUser(user.getUserName());
					ubLog.setSessionId(request.getSession().getId());
					ubLog.setUbconfigId(request.getRequestURI()+sourceURL);
					ubLog.setOperationDetail(null);
					ubLog.setUrlParameters(null);
					ubLog.setOperationResult(StringUtils.getRetMessage(operationResult,33));
					ubLog.setOperationTime(new Date());
					ubLog.setCreatedBy(user.getUserName());
					ubLog.setCreationDate(new Date());
					return ubm.insert(ubLog);
				} catch (Exception e) {
					logger.error("用户行为日记记录异常！");
					e.printStackTrace();
				}
			}else{
				logger.error("用户session信息为空！行为日志不做记录！");
			}
			return -1;
		} else {
			return 0;
		}
	}
	
	private static String getSourceUrl(HttpServletRequest request) {
		String jspURL = request.getHeader("referer");
		String param=request.getParameter("sourcePage");
		String sourceURL = jspURL == null || jspURL.indexOf("/jsp/") == -1 ? ""
				: "&sourcePage="
						+ jspURL.substring(jspURL.indexOf("/jsp/"), jspURL
								.indexOf(".jsp") + 4)+(org.apache.commons.lang3.StringUtils.isBlank(param)?"":"&sourcePage="+param);
		return sourceURL;
	}
}
