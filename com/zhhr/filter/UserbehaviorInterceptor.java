package com.zhhr.filter;

import java.util.Date;
import java.util.Enumeration;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.apache.commons.lang3.StringUtils;
import org.apache.log4j.Logger;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.handler.HandlerInterceptorAdapter;

import com.zhhr.entity.UserbehaviorConfig;
import com.zhhr.entity.UserbehaviorLog;
import com.zhhr.entity.Users;
import com.zhhr.service.UserbehaviorService;
import com.zhhr.util.HttpUtils;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.UUIDUtil;

/*******************************************************************************
 * 
 * @author wm
 * @date 201804
 * 
 */
public class UserbehaviorInterceptor extends HandlerInterceptorAdapter {

	private static Logger logger = Logger
			.getLogger(UserbehaviorInterceptor.class);

	@Resource
	private UserbehaviorService userbehaviorService;

	@Override
	public void afterCompletion(HttpServletRequest request,
			HttpServletResponse response, Object handler, Exception ex)
			throws Exception {
		super.afterCompletion(request, response, handler, ex);
	}

	@Override
	public void afterConcurrentHandlingStarted(HttpServletRequest request,
			HttpServletResponse response, Object handler) throws Exception {
		super.afterConcurrentHandlingStarted(request, response, handler);
	}

	@Override
	public void postHandle(HttpServletRequest request,
			HttpServletResponse response, Object handler,
			ModelAndView modelAndView) throws Exception {
		super.postHandle(request, response, handler, modelAndView);
	}

	@Override
	public boolean preHandle(HttpServletRequest request,
			HttpServletResponse response, Object handler) throws Exception {
		if ("Y".equalsIgnoreCase(ParamUtil.getParamValue("USERBEHAVIOR_COLLECTION"))) {
			try {
				Users user = (Users) request.getSession().getAttribute("user");
				// 1.查询配置文件
				String jspUrl = request.getHeader("referer");
				String param=request.getParameter("sourcePage");
				String sourcePage = jspUrl == null
						|| jspUrl.indexOf("/jsp/") == -1 ? "" : "&sourcePage="
						+ jspUrl.substring(jspUrl.indexOf("/jsp/"), jspUrl
								.indexOf(".jsp") + 4)+(StringUtils.isBlank(param)?"":"&sourcePage="+param);
				String operationDetail = request
						.getParameter("operationDetail");
				String url = request.getRequestURI() + sourcePage;
				Enumeration<?> enu = request.getParameterNames();
				StringBuilder parameters = new StringBuilder();
				while (enu.hasMoreElements()) {
					String paraName = (String) enu.nextElement();
					parameters.append(paraName).append("=").append(
							request.getParameter(paraName)).append("&");
				}
				// 2.行为数据保存到数据库 (页面每次增加、修改都会刷新页面（参数为page=1&rows=10&），此操作不记录到页面)
				if (!"page=1&rows=10&".equals(parameters.toString())) {
					UserbehaviorConfig ubconfig = userbehaviorService.getUserbehConfByUrl(url);
					if (ubconfig != null) {
						UserbehaviorLog ubLog = new UserbehaviorLog();
						String loginUser = user == null ? request.getParameter("login_name") : user.getUserName();
						ubLog.setId(UUIDUtil.getUUID());
						ubLog.setIpAddr(HttpUtils.getIpAddr(request));
						ubLog.setLoginUser(loginUser);
						ubLog.setSessionId(request.getSession().getId());
						ubLog.setUbconfigId(url);
						ubLog.setOperationDetail(operationDetail);
						ubLog.setUrlParameters(parameters.length()>500?parameters.substring(0, 500):parameters.toString());
						ubLog.setOperationResult("");
						ubLog.setOperationTime(new Date());
						ubLog.setCreatedBy(loginUser);
						ubLog.setCreationDate(new Date());
						userbehaviorService.insertUserbehaviorLog(ubLog);
					}

				}
			} catch (Exception e) {
				logger.error("用户行为日记记录有异常！");
				e.printStackTrace();
			}
		}
		return super.preHandle(request, response, handler);
	}

}