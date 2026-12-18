package com.zhhr.controller;

import java.io.IOException;
import java.io.PrintWriter;
import java.io.Serializable;
import java.sql.Timestamp;
import java.util.Date;
import java.util.List;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

import com.core.utils.UbLogUtils;
import net.sf.json.JSONArray;
import net.sf.json.JSONObject;
import net.sf.json.JsonConfig;
import net.sf.json.processors.DefaultValueProcessor;
import net.sf.json.util.CycleDetectionStrategy;

import org.apache.log4j.Logger;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.codehaus.jackson.map.ObjectMapper;

import plugin.util.JsonUtil;

import com.zhhr.controller.reports.DesensReportsController;
import com.zhhr.entity.Users;
import com.zhhr.entity.UsersGroup;
import com.zhhr.util.json.JsonValueProcessorImpl;
import com.zhhr.util.json.ListRange;



/**
 *
 * controller基类，实现将JSON格式结果的输出方法
 */
@SuppressWarnings("unchecked")
public class BaseController implements Serializable {

	private static final long serialVersionUID = -1206237575319606156L;
	Logger logger = Logger.getLogger(BaseController.class);

	private ObjectMapper objectMapper = new ObjectMapper();

	/**
	 * 分页开始记录
	 */
	private int start;
	/**
	 * 每页条数
	 */
	private int limit;
	
	/**
	 * 排序名称
	 */
	private String sort;
	/**
	 * 排序方向
	 */
	private String dir;
	
	//easyuid 分页默认传递的参数
	private int page;
	private int rows;
	
	
	protected HttpServletRequest request;  
    protected HttpServletResponse response;  
    protected HttpSession session;

    @ModelAttribute  
    public void setReqAndRes(HttpServletRequest request, HttpServletResponse response){  
        this.request = request;
        this.response = response;
        this.session = request.getSession();
       
    }  
	
	
	
	/**
	 * 从Session中取得用户信息
	 * @return LoginUserInfo 用户信息
	 */
	public Users getLoginUser() {
		HttpSession session = this.getRequest().getSession();
		Users user = (Users)(session.getAttribute("user"));
		if(null==user){
			throw new RuntimeException("userInfo为空,登陆出错!");
		}
		//用户行为日志记录
		 UbLogUtils.setUBlogToUser(user.getMap(),request);
		return user;	
	}
	
	
	/**
	 * 从Session中取得用户组信息
	 * @return
	 */
	public UsersGroup getUsersGroup(){
		HttpSession session = this.getRequest().getSession();
		UsersGroup group = (UsersGroup)(session.getAttribute("usersGroup"));
		if(null==group){
			throw new RuntimeException("usersGroup为空,登陆出错!");
		}
		return group;	
	}
	
	/**
	 * 天津公积金：判断当前登录用户是否为 ADMIN。
	 * 优先取登录时写入会话的 isAdmin 标记（源自 SSO bj_roles 中的 ADMIN 角色）；
	 * 会话无标记时兜底按用户组名判定（超级用户组/管理员角色）。
	 */
	public boolean isAdmin(){
		HttpSession session = this.getRequest().getSession();
		try{
			Object flag = session.getAttribute("isAdmin");
			if(flag instanceof Boolean){
				return (Boolean)flag;
			}
		}catch(Exception e){
			logger.warn("读取会话isAdmin标记失败", e);
		}
		try{
			UsersGroup group = (UsersGroup)session.getAttribute("usersGroup");
			if(null!=group && null!=group.getUserGroupName()){
				String g = group.getUserGroupName();
				if(g.contains("超级用户") || g.contains("管理员")){
					return true;
				}
			}
		}catch(Exception e){
			logger.warn("按用户组判定ADMIN失败", e);
		}
		return false;
	}
//	//从security中取得用户信息
//	public AppUser getLoginUser() {
//		AppUser user=(AppUser) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
//		if(user == null) {
//			throw new BaseRuntimeException("userInfo为空,登陆出错!");
//		}
//		return user;
//	}
	/**
	 * 取得HttpServletRequest对象
	 * @return HttpServletRequest对象
	 */
	public HttpServletRequest getRequest() {
		return request;
	}

	/**
	 * 取得Response对象
	 * @return
	 */
	public HttpServletResponse getResponse() {
		return response;
	}



	/**
	 * 转换字符串为json 格式
	 * @param str 普通字符串
	 */
	public void outJsonString(String str) {
		getResponse().setContentType("text/html;charset=UTF-8");
		outString(str);
	}

	/**
	 *  转换任意对象为json 格式
	 * @param obj 任意对象
	 */
	public void outJson(Object obj) {
		outJsonString(JSONObject.fromObject(obj).toString());
	}
	public void easyui_outJson(Object obj) {
		outJsonString(JSONObject.fromObject(obj).toString());
	}
	public void easyui_Json(String str) {
		outJsonString(str);
	}
	
	/**
	 *  转换任意对象为json 格式
	 * @param obj 任意对象
	 */
	@SuppressWarnings("unchecked")
	public void outJsonByMsg(Object obj) {
		this.outJsonByMsg(obj,0, null,null);
	}

	/**
	 *  转换任意对象为json 格式
	 * @param obj 任意对象
	 * @param message 提示信息
	 */
	public void outJsonByMsg(Object obj,String message) {
		this.outJsonByMsg(obj,0,message,null);
	}
	
	/**
	 *  转换任意对象为json 格式
	 * @param obj 任意对象
	 * @param message 提示信息
	 * @param format 日期格式
	 */
	public void outJsonByMsg(Object obj,String message,String format) {
		this.outJsonByMsg(obj, 0,message,format);
	}
	
	/**
	 *  转换任意对象为json 格式
	 * @param obj 任意对象
	 * @param message 提示信息
	 */
	public void outJsonByMsg(String message) {
		this.outJsonByMsg(null, 0,message,null);
	}
	public void easyui_outJsonByMsg(String message) {
		UbLogUtils.insertUbLog( session,  request,message);
		this.outJsonByMsg(null, 0,message,null);
	}
	/**
	 *  转换ListRange对象为json 格式
	 * @param obj 任意对象
	 * @param totalSize 记录总数
	 */
	@SuppressWarnings("unchecked")
	public void outJsonByMsg(List list,long totalSize) {
		this.outJsonByMsg(list,totalSize,null,null);
	}
	/**
	 *  按照formpanel加载格式输出数据{success:ture, data:{id:1, name:'tom', sex: 1}} 
	 * @param obj 任意对象
	 */
	@SuppressWarnings("unchecked")
	public void outJsonByLoadForm(Object obj) {
		//TODO 加载form格式json
		JsonConfig config = this.getJsonConfig();
		config.registerDefaultValueProcessor(Long.class,new DefaultValueProcessor() {     
		            public Object getDefaultValue(Class type) {     
		                return null;     
		            }
		        });
		config.registerDefaultValueProcessor(Integer.class,new DefaultValueProcessor() {     
            public Object getDefaultValue(Class type) {     
                return null;     
            }     
        });
		config.registerDefaultValueProcessor(Double.class,new DefaultValueProcessor() {     
            public Object getDefaultValue(Class type) {     
                return null;     
            }     
        });		
		JSONObject json=new JSONObject();
		json.accumulate("success", "true");
		json.accumulate("data",JSONObject.fromObject(obj,config));
		outJsonString(json.toString());
	}
	/**和上面loadForm方法一样，多加了一个日期转换*/
	@SuppressWarnings("unchecked")
	public void outJsonByLoadForm(Object obj,String format) {
		JsonConfig config = this.getJsonConfig(format);
		config.registerDefaultValueProcessor(Long.class,new DefaultValueProcessor() {     
		            public Object getDefaultValue(Class type) {     
		                return null;     
		            }
		        });
		config.registerDefaultValueProcessor(Integer.class,new DefaultValueProcessor() {     
            public Object getDefaultValue(Class type) {     
                return null;     
            }     
        });
		config.registerDefaultValueProcessor(Double.class,new DefaultValueProcessor() {     
            public Object getDefaultValue(Class type) {     
                return null;     
            }     
        });
		JSONObject json=new JSONObject();
		json.accumulate("success", "true");
		json.accumulate("data",JSONObject.fromObject(obj,config));
		outJsonString(json.toString());
	}
	/**
	 *  转换任意对象为json 格式
	 * @param obj 任意对象
	 * @param message 提示信息
	 * @param format 日期格式
	 */
	@SuppressWarnings("unchecked")
	public void outJsonByMsg(Object obj,long totalSize,String message,String format) {
		if(message == null) {
			message = "";
		}
		JsonConfig config = this.getJsonConfig(format);
		config.registerDefaultValueProcessor(Double.class,new DefaultValueProcessor() {     
            public Object getDefaultValue(Class type) {     
                return null;     
            }     
        });	
		// 类型为集合
		if(obj instanceof List) {
			
			if(obj != null && totalSize == 0) {
				totalSize = ((List)obj).size();
			}
			ListRange formList = new ListRange();
			formList.setMessage(message);
			formList.setSuccess(true);
			formList.setList((List)obj);
			formList.setTotalSize(totalSize);
			JSONObject json = JSONObject.fromObject(formList,config);
			outJsonString(json.toString());
		} else {
			if(obj == null) {
				obj = new Object();
			}	
			JSONObject json = JSONObject.fromObject(obj,config);
			json.accumulate("message", message);
			json.accumulate("success", true);
			outJsonString(json.toString());
		}
	}
	/**
	 *  转换任意对象为easyuid datagrid json 格式
	 * @param obj 任意对象
	 * @param message 提示信息
	 * @param format 日期格式
	 */
	@SuppressWarnings("unchecked")
	public void easyui_outPageJsonByMsg(Object obj,long totalSize,String message,String format) {
		long startTime = System.currentTimeMillis();
		if(message == null) {
			message = "";
		}
		JsonConfig config = this.getJsonConfig(format);
		config.registerDefaultValueProcessor(Double.class,new DefaultValueProcessor() {     
            public Object getDefaultValue(Class type) {     
                return null;     
            }     
        });	
		// 类型为集合
		if(obj instanceof List) {
			
			if(obj != null && totalSize == 0) {
				totalSize = ((List)obj).size();
			}
			ListRange formList = new ListRange();
			formList.setMessage(message);
			formList.setSuccess(true);
			//formList.setList((List)obj);
			//formList.setTotalSize(totalSize);
			formList.setRows((List)obj);
			formList.setTotal(totalSize);
			JSONObject json = JSONObject.fromObject(formList,config);
			outJsonString(json.toString());
		} else {
			if(obj == null) {
				obj = new Object();
			}	
			JSONObject json = JSONObject.fromObject(obj,config);
			json.accumulate("message", message);
			json.accumulate("success", true);
			outJsonString(json.toString());
		}
		long endTime = System.currentTimeMillis();
//		logger.info(">转换任意对象为easyuid datagrid json 格式："+(endTime-startTime)/1000+"秒！");
	}

	/**
	 *  转换任意对象为json 格式,并输出错误信息
	 * @param obj 任意对象
	 * @param e 异常对象
	 * @param defaultMsg 默认错误信息
	 */
	public void outJsonByErrorMsg(Object obj,Exception e,String defaultMsg) {
		if(obj == null) {
			obj = new Object();
		}
		if(defaultMsg == null) {
			defaultMsg = "";
		} else {
			//defaultMsg = defaultMsg +",";
			defaultMsg = defaultMsg +" ";
		}
		
//		String message = "异常";
//		String errorCode = "Exception";
		
		
//		if(e instanceof BaseActionException) {
//			message = defaultMsg + e.getMessage();
//			errorCode = ((BaseActionException)e).getErrorCode();
//		} else if(e instanceof BaseException) {
//			message =  defaultMsg + e.getMessage();
//		} else if(e instanceof DataAccessException ) {
//			message = defaultMsg + MessageConstants.DAO_DATAACESS_EXCEPTION +  e.getMessage();
//		} else {
//			if(StringUtils.isEmpty(defaultMsg)) {
//				message = MessageConstants.OTHER_EXCEPTION + e.getMessage();
//			} else {
//				message = defaultMsg;
//			}
//		}
		JSONObject json = JSONObject.fromObject(obj);
		json.accumulate("message", defaultMsg);
		//json.accumulate("errorCode", errorCode);
		json.accumulate("success", false);
		outJsonString(json.toString());
		
	}
	/**
	 *  转换任意对象为json 格式,并输出错误信息
	 * @param e 异常对象
	 * @param defaultMsg 默认错误信息
	 */
	public void outJsonByErrorMsg(Exception e,String defaultMsg) {
		this.outJsonByErrorMsg(null,e,defaultMsg);
	}
	/**
	 *  转换任意对象为json 格式,并输出错误信息
	 * @param e 异常对象
	 */
	public void outJsonByErrorMsg(Exception e) {
		this.outJsonByErrorMsg(e,null);
	}
	
	public void outJsonByErrorMsg(String s) {
		this.outJsonByErrorMsg(null,s);
	}
	public void easyui_outJsonByErrorMsg(String s) {
		UbLogUtils.insertUbLog( session,  request,s);
		this.outJsonByErrorMsg(null,s);
	}
	
	/**
	 * 转换字符串为json 格式，并设置ContentType为text/html
	 * @param str 普通字符串
	 */
	public void outJsonStringOther(String str) {
		getResponse().setContentType("text/html;charset=UTF-8");
		outString(str);
	}

	/**
	 *  转换任意对象为json 格式，并设置ContentType为text/html
	 * @param obj 任意对象
	 */
	public void outJsonOther(Object obj) {
		outJsonStringOther(JSONObject.fromObject(obj).toString());
	}

	/**
	 * 输出集合对象为json 数组格式
	 * @param array 集合对象
	 */
	public void outJsonArray(Object array) {
		outJsonString(JSONArray.fromObject(array).toString());
	}
	
	/**
	 * 输出集合对象为json
	 * @param List里面嵌套Map类型
	 */
	public void easyui_outJsonList(Object array) {
		outJsonString(JSONArray.fromObject(array).toString());
	}

	/**
	 * 输出集合对象为json, by objectMapper
	 */
	public void easyui_outJsonObjectMapper(Object array) {
		try {
			String str = objectMapper.writeValueAsString(array);
			outJsonString(str);
		} catch (Exception e) {
			logger.error("Json array to string error", e);
		}
	}

	/**
	 * 输出字符串到页面
	 * @param str 字符
	 */
	public void outString(String str) {
		try {
			getResponse().setHeader("Cache-Control", "no-cache");
			getResponse().setHeader("Cache-Control", "no-store");
			getResponse().setDateHeader("Expires", 0L);
			getResponse().setHeader("Pragma", "no-cache");
			getResponse().setHeader("Access-Control-Allow-Origin", "*");
			PrintWriter out = getResponse().getWriter();
			out.write(str);
			getResponse().flushBuffer();
		} catch (Exception e) {
		}
	}

	/**
	 * 输出xml文本串到页面
	 * @param xmlStr xml串
	 */
	public void outXMLString(String xmlStr) {
		getResponse().setContentType("application/xml;charset=UTF-8");
		outString(xmlStr);
	}

	/**
	 * 格式化默认日期
	 * @return
	 */
	public JsonConfig getJsonConfig() {
		return this.getJsonConfig(null);
	}
	
	/**
	 * 根据指定格式格式化日期
	 * @param format 根据format
	 * @return
	 */
	public JsonConfig getJsonConfig(String format) {
		JsonConfig conf = new JsonConfig();
		if(format == null) {
			//format = Constants.DATETIME_FORMAT_NO_SECEND;
			//format = Constants.DATETIME_FORMAT;
			return conf;
		}
		else{
			
			conf.setCycleDetectionStrategy(CycleDetectionStrategy.LENIENT);   
			// 转换日期格式
			conf.registerJsonValueProcessor(Date.class,new JsonValueProcessorImpl(format));
			// 转换日期格式
			conf.registerJsonValueProcessor(Timestamp.class,new JsonValueProcessorImpl(format));
			return conf;
		}
	}
	
	
	public int getStart() {
		return start;
	}

	public void setStart(int start) {
		this.start = start;
	}

	public int getLimit() {
		return limit;
	}

	public void setLimit(int limit) {
		this.limit = limit;
	}

	public String getSort() {
		return sort;
	}

	public void setSort(String sort) {
		this.sort = sort;
	}

	public String getDir() {
		return dir;
	}

	public void setDir(String dir) {
		this.dir = dir;
	}
	
	//-------------------以下是关于json懒加载的方法----------start-----------
	
	
	
	public void outJsonByMsg_exclude(List list,long totalSize) {
		this.outJsonByMsg_excludeSet(list,totalSize,null,null);
	}
	
	
	
	public void outJsonByMsg_excludeSet(Object obj,long totalSize,String message,String format) {
		if(message == null) {
			message = "";
		}
		JsonConfig config = this.getJsonConfig(format);
		config.setIgnoreDefaultExcludes(false);
		// 类型为集合
		if(obj instanceof List) {
			
			if(obj != null && totalSize == 0) {
				totalSize = ((List)obj).size();
			}
			ListRange formList = new ListRange();
			formList.setMessage(message);
			formList.setSuccess(true);
			formList.setList((List)obj);
			formList.setTotalSize(totalSize);
			JSONObject json = JSONObject.fromObject(formList,config);
			outJsonString(json.toString());
		} else {
			if(obj == null) {
				obj = new Object();
			}	
			JSONObject json = JSONObject.fromObject(obj,config);
			json.accumulate("message", message);
			json.accumulate("success", true);
			outJsonString(json.toString());
		}
	}
	
	
	
	/**输入参数：对象（可以是数组），大小，日期格式，排除字段**/
	@SuppressWarnings("unchecked")
	public void outJsonByMsg_exclude(Object obj,long totalSize,String message,String format,String[] excludes) {
        //String message="数据输出成功!";
		JsonConfig config = this.getJsonConfig(format);
		config.setIgnoreDefaultExcludes(false);
		config.setCycleDetectionStrategy(CycleDetectionStrategy.LENIENT); 
//		config.setExcludes(new String[]{"endProcessInstance","state"});//只要设置这个数组，指定过滤哪些字段。 
		config.setExcludes(excludes);//只要设置这个数组，指定过滤哪些字段。 
		// 类型为集合
		if(obj instanceof List) {
			
			if(obj != null && totalSize == 0) {
				totalSize = ((List)obj).size();
			}
			ListRange formList = new ListRange();
			formList.setMessage(message);
			formList.setSuccess(true);
			formList.setList((List)obj);
			formList.setTotalSize(totalSize);
			JSONObject json = JSONObject.fromObject(formList,config);
			outJsonString(json.toString());
		} else {
			if(obj == null) {
				obj = new Object();
			}	
			JSONObject json = JSONObject.fromObject(obj,config);
			json.accumulate("message", message);
			json.accumulate("success", true);
			outJsonString(json.toString());
		}
	}
	/**输入参数 obj*/
	@SuppressWarnings("unchecked")
	public void outJsonByLoadForm_exclude(Object obj) {
		//TODO 加载form格式json
		JsonConfig config = this.getJsonConfig(null);
		config.setIgnoreDefaultExcludes(false);
		config.setCycleDetectionStrategy(CycleDetectionStrategy.LENIENT); 
		
		JSONObject json=new JSONObject();

		json.accumulate("success", "true");
		json.accumulate("data",JSONObject.fromObject(obj,config));
		outJsonString(json.toString());
	}
	/**输入参数 obj,excludes*/
	@SuppressWarnings("unchecked")
	public void outJsonByLoadForm_exclude(Object obj,String[] excludes) {
		//TODO 加载form格式json
		JsonConfig config = this.getJsonConfig(null);
		config.setIgnoreDefaultExcludes(true);

		config.setExcludes(excludes);//只要设置这个数组，指定过滤哪些字段。 
		config.setCycleDetectionStrategy(CycleDetectionStrategy.LENIENT); 
		
		JSONObject json=new JSONObject();

		json.accumulate("success", "true");
		json.accumulate("data",JSONObject.fromObject(obj,config));
		outJsonString(json.toString());
	}
	//--------------------关于json懒加载的方法----------on end-----------



	public int getPage() {
		return page;
	}



	public void setPage(int page) {
		this.page = page;
	}



	public int getRows() {
		return rows;
	}



	public void setRows(int rows) {
		this.rows = rows;
	}


	/**
	 * 输出字符串到页面
	 * @param str 字符
	 */
	//synchronized
	public void  outControlMString(HttpServletResponse response,String str) {
		try {
			response.setHeader("Cache-Control", "no-cache");
			response.setHeader("Cache-Control", "no-store");
			response.setDateHeader("Expires", 0L);
			response.setHeader("Pragma", "no-cache");
			PrintWriter out = response.getWriter();
			out.write(str);
			response.flushBuffer();
		} catch (Exception e) {
		}
	}
}
