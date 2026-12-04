package com.zhhr.filter;

import java.io.IOException;
import javax.servlet.Filter;
import javax.servlet.FilterChain;
import javax.servlet.FilterConfig;
import javax.servlet.ServletException;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

import org.apache.commons.lang3.StringUtils;
import org.apache.log4j.Logger;
import com.zhhr.controller.conf.ScanController;
import com.zhhr.entity.Users;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.UUIDUtil;

/**登录拦截器
 * @author zhhr
 *
 */
public class SecurityFilter extends HttpServlet implements Filter{

	/** serialVersionUID*/
	private static final long serialVersionUID = 4499292048951039284L;
	private static Logger logger = Logger.getLogger(SecurityFilter.class);
	private boolean xssFilter = false;


	@Override
	public void doFilter(ServletRequest req, ServletResponse resp,
						 FilterChain chain) throws IOException, ServletException {
		HttpServletRequest request = (HttpServletRequest)req;
		if(xssFilter) {
			request = new XssHttpServletRequest(request);
		}
		HttpServletResponse response  =(HttpServletResponse) resp;
		try {

			HttpSession session = request.getSession(true);
			Users user = (Users) session.getAttribute("user");
			String bjUser = (String) session.getAttribute("bjUser");

			String authorizeUrl = ParamUtil.getParamValue("authorizeUrl");
			//http://10.160.114.181:8080/hdm/sys/users/bj_main.do 脱敏平台跳转页面
			String testDataMakingUrl = ParamUtil.getParamValue("testDataMakingUrl");

			String server = request.getServerName();

			testDataMakingUrl = getServerPath(server,testDataMakingUrl);
			//脱敏平台3位简称DDP
			String client_id = ParamUtil.getParamValue("client_id");
			String url=request.getRequestURI();

			String url2 = url;
			String contextPath = request.getContextPath();
			String contextPath2 = contextPath;
			url=url.replace(contextPath, "");
			// url = new String(url.getBytes("ISO8859-1"),"UTF-8");
			//logger.info(">>url==:"+url);
			//  System.out.println(">>>>==:"+ url);
			//  System.out.println("chain>>>>==:"+ chain);

			if(url!=null&&(
					//("/").equals(url)||
					url.contains("index")||
							url.contains("tm_login.jsp")||
							url.contains("bj_login.jsp")||
							url.contains("login")|| //0810
							//  url.contains("login2")||
							//  url.contains("login3")||
							url.contains("updateByPrimaryKey")||
							url.contains("addChangeUser")||
							url.contains("error")
					//  url.contains("code")
			)||
					url.contains("maskingTask/search.do")||
					url.contains("maskingTask/taskExecute.do")||
					url.contains("maskingTask/taskStatus")||
					url.contains("maskingRPC.do")||
					//大屏展示无需登陆系统
					url.contains("/task/scanSummary")||
					url.contains("/sys/users/bj_main.do") ||//北京银行统一安全认证
					url.contains("/sys/users/bj_branch_main.do") ||
					url.contains("loginError")

					||//北京银行统一安全认证返回属性
					url.contains("SchemaService")
					||//北京银行统一安全认证同步用户信息
					url.contains("UserCreateService")
					||//北京银行统一安全认证同步组织机构信息
					url.contains("OrgCreateService")
					||//北京银行统一安全认证用户更新
					url.contains("UserUpdateService")
					||//北京银行统一安全认证用户删除
					url.contains("UserDeleteService")
					||//北京银行统一安全认证用户查询
					url.contains("QueryAllUserIdsService")
					||//北京银行统一安全认证用id查询用户
					url.contains("QueryUserByIdService")
					||//北京银行统一安全认证编辑组织机构
					url.contains("OrgUpdateService")
					||//北京银行统一安全认证组织机构删除
					url.contains("OrgDeleteService")
					||//北京银行统一安全认证查询所有的组织机构
					url.contains("QueryAllOrgIdsService")
					||//北京银行统一安全认证组织机构按id查询
					url.contains("QueryOrgByIdService")
					||//集群停止任务
					url.contains("stopTaskMessage")
					||//自动化脱敏
					url.contains("/autoTask/autoTask.do")
					||//自动化脱敏进度
					url.contains("/autoTask/autoTaskRateOfProgress.do")
					||//自动化下载进度
					url.contains("/autoSftpTarGzTask/autoSftpTarGzTaskRateOfProgress.do")
					//  ||//自动化下载进度
					//  url.contains("/autoTask/autoTaskRateOfProgress.do")
					||//自动化下载
					url.contains("/autoSftpTarGzTask/autoSftpTarGzTask.do")
					||//自动化脱敏信息返回
					url.contains("/autoTask/autoTaskRetMessage.do")
					||//自动化下载信息返回
					url.contains("/autoSftpTarGzTask/autoSftpTarGzTaskRetMessage.do")
					||//审批流附件校验
					url.contains("/autoTask/checkDsd.do")
					||//定时任务上传下载接口
					url.contains("/sys/ftp/fileQuartzTask.do")
					||//获取失败任务的用以发失败的邮件
					url.contains("/autoTask/autoTaskErrorMailMesage.do")
					||//获取脱敏成功的任务信息
					url.contains("/autoTask/autoSuccessTaskMesage.do")
					||//获取脱敏成功的任务信息分行
					url.contains("/autoTask/autoSuccessTaskMesageFH.do")
					||//获取文件下载成功的任务信息
					url.contains("/autoSftpTarGzTask/autoSuccessSftpTarGzTaskMesage.do")
					||//定时任务上传下载状态校验接口
					url.contains("/task/task/fileQuartzStatus.do")
					||//自动文件入库执行
					url.contains("/task/task/autoRestartTask.do")
					||//新增沙箱定任务
					url.contains("/task/timing/addTiming.do")
					||//新增沙箱定时文件数据入库记录
					url.contains("/task/timing/taskExecuteTask.do")
					||//沙箱大数据入库存储
					url.contains("/task/timing/readWriterFile.do")
					||//ControlM调度
					url.contains("/autoTask/autoTaskRetMessageTest.do")
					||//ControlM调度日频
					url.contains("/timingTask/timingDayTask.do")
					||//ControlM调度月频
					url.contains("/timingTask/timingMonthTask.do")
					||//ControlM调度按日期
					url.contains("/timingTask/dayTask.do")
					||//ControlM调度日频
					url.contains("/EDAtimingTask/timingDayTask.do")
					||//ControlM调度月频
					url.contains("/EDAtimingTask/timingMonthTask.do")
					||//ControlM调度按日期
					url.contains("/EDAtimingTask/dayTask.do")
					||	url.contains("/EDAtimingTask/dayTaskTest.do")
					||//ControlM调度日频
					url.contains("/EDWTimingTask/timingDayTask.do")
					||//ControlM调度月频
					url.contains("/EDWTimingTask/timingMonthTask.do")
					||//ControlM调度按日期
					url.contains("/EDWTimingTask/dayTask.do")
					|| url.contains("/EDWTimingTask/dayTaskTest.do")
					||//ControlM调度日频
					url.contains("/AIPtimingTask/timingDayTask.do")
					||//ControlM调度月频
					url.contains("/AIPtimingTask/timingMonthTask.do")
					||//ControlM调度按日期
					url.contains("/AIPtimingTask/dayTask.do")
					||	url.contains("/AIPtimingTask/dayTaskTest.do")
					||//同步元数据测试接口1
					url.contains("/autoTask/autoTaskRetMessageTest1.do")
					||//同步元数据测试接口2
					url.contains("/autoTask/autoTaskRetMessageTest2.do")
					||url.contains("/PIMtimingTask/timingDayTask.do")
					||//ControlM调度月频
					url.contains("/PIMtimingTask/timingMonthTask.do")
					||//ControlM调度按日期
					url.contains("/PIMtimingTask/dayTask.do")
					||	url.contains("/PIMtimingTask/dayTaskTest.do")
					||//敏感数据测试接口2
					url.contains("/autoTask/autoTaskRetMessageTest3.do")
					||//元数据推送
					url.contains("/metedata/handShake.do")||
					url.contains("/metedata/postData.do") ||
					url.contains("/metedata/postTable.do") ||
					url.contains("/metedata/postSysAndRoomGroup.do") ||

					//京征程同步项目
					url.contains("/sys/proinfo/syncPorInfo.do")||

					//总行全部用户发送接口
					url.contains("/sys/users/send.do")||
					//总行单个用户发送接口
					url.contains("/sys/users/send/info.do")||
					//用户信息接收接口
					url.contains("/sys/users/accept.do")||
					//用户同步历史查询接口
					url.contains("/sys/users/sync/list.do")||
					//通过传入的orgId得到顶级分行父类
					url.contains("/sys/org/getParentOrg.do")
					// 总行接收分行的配置任务信息
					|| url.contains("/cong/manual/getBranchManualScanConfigInfo.do")
					// 分行查询配置任务信息
					|| url.contains("/cong/manual/queryBranchManualScanConfigInfo.do")
					|| url.contains("/cong/manual/queryBranchManualScanConfig.do")
					// 分行查询任务信息
					|| url.contains("/task/task/queryTask.do")
					|| url.contains("/task/task/getBranchTask.do")
					//分行查询接口放行
					|| url.contains("/cong/manual/selectManualScanConfig")
					|| url.contains("/task/scan/getScanUsersByscanTaskId")
					|| url.contains("/cong/manual/queryManualScanConfigInfo")
					|| url.contains("/sys/dict/getDict")
					|| url.contains("/task/scan/getOldSourceList")
					|| url.contains("/task/scan/getSourceList")
					|| url.contains("/sys/dict/getdictByParentCode")
					|| url.contains("/task/scan/getElementsByTemplateId")
					|| url.contains("/task/scan/getScanConfResult")
					|| url.contains("/task/scan/getScanConfResultByTaskId")
					|| url.contains("/data/hdst/selectSourceTargetById")
					|| url.contains("/task/scan/sampleView")
					|| url.contains("/task/scan/samplePreView")
					|| url.contains("/cong/manual/downloaddsd")
					|| url.contains("/task/scan/exportExcel")
					|| url.contains("/task/scan/getScanImpTabs")
					|| url.contains("/jsp/confSum")
					|| url.contains("/jsp/taskSum")
					|| url.contains("/task/task/getTaskPageByBranch")
					|| url.contains("/task/task/getShenheUser")
					|| url.contains("/table/task/getTabTaskPageByContition")
					|| url.contains("/task/column/getTableColumnsTaskListByTableId")
					|| url.contains("/table/task/getTabErrorinfoByTableId")
					|| url.contains("/task/task/lookTaskStatus1")
					|| url.contains("/sys/operation/getTaskHistoryByContition")
					|| url.contains("/task/task/getTaskErrorinfoByTaskId")
					//向分行同步版本系统数据库表字段信息
					|| url.contains("/show/databaseshow/getBySystemId")
					|| url.contains("/metedata/postDataBranch")
					//综合报告
					|| url.contains("/reports")
					|| url.contains("/index/index-page/top-data-schedule.do")
					||//更新分行任务状态
					url.contains("/autoTask/autoUpdateSuccessTaskState.do")
					//导数单校验
					|| url.contains("/autoTask/dsdCheck")
					//自动同步更新沙箱对应的配置任务中的字段及涉敏类型
					|| url.contains("/metedata/auotSyncMetaSandBoxElementInfo.do")
					||//更新内存
					url.contains("/autoTask/MemoryHog.do")

			){
				chain.doFilter(request, response);//如果请求是登录,报错,初始密码修改,,初始密码信息记录，不拦截
				return;
			}

			String state = UUIDUtil.getUUID();
			if("/".equals(url)){

				String genSsoUrl = ParamUtil.getParamValue("");
//				  logger.info("url2=:"+url2);
//				  logger.info("contextPath2=:"+contextPath2);
//				  logger.info("server=:"+server);

				genSsoUrl =authorizeUrl+"?client_id="+client_id+"&response_type=code&redirect_uri="+testDataMakingUrl+"&state="+state;

				genSsoUrl = genSsoUrl.replace("&","ZHHR");

				response.sendRedirect(request.getContextPath()+"/bj_login.jsp?genSsoUrl="+genSsoUrl);
				return;
			}


			if(user==null || null == bjUser){//未登录
				String genSsoUrl = ParamUtil.getParamValue("");

				//  genSsoUrl ="http://10.160.42.94:8080/idp/oauth2/authorize?client_id=DMS&response_type=code&redirect_uri=http://10.160.112.65:8080/hdm/sys/users/bj_main.do&state="+state;
//				  logger.info("url2=:"+url2);
//				  logger.info("contextPath2=:"+contextPath2);
//				  logger.info("server=:"+server);
				genSsoUrl =authorizeUrl+"?client_id="+client_id+"&response_type=code&redirect_uri="+testDataMakingUrl+"&state="+state;
				//  genSsoUrl ="http://10.160.42.94:8080/idp/oauth2/authorize?client_id=DMS";
				genSsoUrl = genSsoUrl.replace("&","ZHHR");
				response.sendRedirect(request.getContextPath()+"/bj_login.jsp?genSsoUrl="+genSsoUrl);
				return;
			}
			  /*else{//已登录
				  //如果是.do的请求(不拦截)
				  if(url.contains(".do")){
					  chain.doFilter(req, resp);//如果是.do的请求
					  return;
				  }
				  //获取该用户所拥有的的权限路径
				  Map<String, String> usrls= user.getMap();
				  if(usrls.get(url)==null){
					  response.sendRedirect(request.getContextPath()+"/jsp/error/authority.jsp");
					  return;
				  }
			  }*/
			if(url.contains(".do")){
				chain.doFilter(req, resp);//如果是.do的请求
				return;
			}
			chain.doFilter(req, resp);
		} catch (Exception e) {
			e.printStackTrace();
			logger.error("验证登录过滤器出现异常!");
			response.sendError(404);
			e.printStackTrace();
		}
	}

	@Override
	public void init(FilterConfig arg0) throws ServletException {
		//开启XSS漏洞过滤 XSS_FILTER_ENABLE
		String xssFilterEnable = ParamUtil.getParamValue("XSS_FILTER_ENABLE") + "";
		if(StringUtils.equals(xssFilterEnable, "OPEN")) {
			xssFilter = true;
		}
	}

	private String getServerPath(String serverName,String url){

		String online_name = ParamUtil.getParamValue("online_name");

		if(null!= online_name && url.indexOf(online_name)>=0){
			return url;
		}else{
			String[] urls = url.split(":");
			String newServer = urls[0]+"://"+serverName+":"+urls[2];
			return newServer;
		}

	}
	public static void main(String[] arg){
		String url  = "http://10.160.112.65:80/hdm/sys/users/bj_main.do";


		System.out.println(url.indexOf(":"));


		String IP = "localhost";
		String[] urls = url.split(":");


		System.out.println(urls[0]+"://"+IP+":"+urls[2]);



	}
}
