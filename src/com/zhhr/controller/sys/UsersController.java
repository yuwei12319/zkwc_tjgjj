package com.zhhr.controller.sys;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.lang.reflect.Field;
import java.net.InetAddress;
import java.net.URLDecoder;
import java.nio.charset.Charset;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import javax.annotation.Resource;
import javax.imageio.ImageIO;
import javax.servlet.http.Cookie;
import javax.servlet.http.HttpSession;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.zhhr.dao.DictionaryMapper;
import com.zhhr.entity.*;
import net.sf.json.JSONObject;
import org.apache.commons.lang3.ObjectUtils;
import org.apache.commons.lang3.StringUtils;
import org.apache.http.HttpResponse;
import org.apache.http.HttpStatus;
import org.apache.http.client.HttpClient;
import org.apache.http.client.methods.HttpPost;
import org.apache.http.entity.StringEntity;
import org.apache.http.impl.client.DefaultHttpClient;
import org.codehaus.jackson.map.ObjectMapper;
import org.comet4j.core.util.JSONUtil;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.ModelAndView;

import com.core.utils.ShellUtils;
import com.github.pagehelper.PageInfo;
import com.sinohuarui.action.LadpAction;
import com.zhhr.controller.BaseController;
import com.zhhr.dao.LoginSaveChangeMapper;
import com.zhhr.dao.UsersMapper;
import com.zhhr.service.OrgService;
import com.zhhr.service.UsersGroupService;
import com.zhhr.service.UsersService;
import com.zhhr.service.imp.UsersServiceImpl;
import com.zhhr.util.LoginSecurityValiUtil;
import com.zhhr.util.ParamUtil;
import com.zhhr.vo.UserAndGroup;
import plugin.util.JsonUtil;

@Controller
@RequestMapping("/sys/users")

/**
 * 用户登陆，增删改查控制层类
 */
public class UsersController extends BaseController {
	
	private static final long serialVersionUID = -8440474744186861726L;
	@Resource
	private UsersService usersService;
	
	@Resource
	private  OrgService orgService;
	
	@Resource
	private UsersGroupService usersGroupService;
	@Resource
	private UsersMapper usersMapper;
	@Resource
	private LoginSaveChangeMapper loginSaveChangeMapper;

	@Resource
	private DictionaryMapper dictionaryMapper;

	private static org.apache.log4j.Logger logger = org.apache.log4j.Logger.getLogger(UsersController.class);  
	
	/**
	 * 用户登录检测
	 * @param name
	 * @param pwd
	 * @return
	 * @throws IOException
	 */
	@RequestMapping("/login")
	public ModelAndView getUser(@RequestParam(value="login_name",required=false ) String name,@RequestParam(value="pwd",required=false) String pwd,String vcode ) throws IOException{
		ModelAndView model = new ModelAndView();
		String loginModel = ParamUtil.paramMap.get("SYSTEM_LOGIN_MODEL");
		
//		String verifyIpAddress = usersService.verifyIpAddress();
		String verifyIpAddress = "Y";
		logger.info("verifyIpAddress=135=:"+verifyIpAddress);
		
		Map test_ip_map = new HashMap();
		test_ip_map.put("10.160.112.65","65");	test_ip_map.put("10.160.112.64","64");test_ip_map.put("10.160.41.11","11");
		test_ip_map.put("10.160.112.63","63");	test_ip_map.put("10.160.114.181","181");
//		test_ip_map.put("10.51.236.19","19");
		test_ip_map.put("10.51.234.183","183");test_ip_map.put("10.51.236.10","10");
		test_ip_map.put("10.51.205.212","212");

		String ip = ParamUtil.getParamValue("F5IP");

		if(null!=ip && !"".equals(ip.trim())){
			String[] ips = ip.split(";");
			if(null!=ips && ips.length>=1){
				for(String ipstr:ips){
					test_ip_map.put(ipstr,ipstr);
				}
			}
		}
	//	String hostIp = InetAddress.getLocalHost().getHostAddress();
		
		//boolean test_ip = false;
		boolean test_ip =true;
		/*if(test_ip_map.get(hostIp)!= null){
			logger.info(hostIp+"不做试用期校验！");
			test_ip = true;
		}*/

		
		
		Notify Notify1 = new Notify();
	//	Date date1 = new Date();
		//Notify1.setSendtime(sendtime);//发布日期：2021-07-30
		//Notify1.setInviliddate(inviliddate);//有效日期：2021-08-06
		SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");
		String ly_time = sdf.format(new java.util.Date());
		logger.info("setInviliddate==:"+ly_time);
		Notify1.setInviliddate(ly_time);
		Notify notify = usersService.getNotify(null,Notify1,null);
		if(null != notify){
			String content = notify.getContent();
			content = (null == content?"":content);
			String title = notify.getTitle();
			String type = notify.getType();
			logger.info("title=:"+title);
			logger.info("content=:"+content);
			model.addObject("notify", content.replace("/plugins/","plugins/"));
			model.addObject("title", title);
			model.addObject("type", type);
			Attachment Attachment = usersService.selectByNotifyId(notify.getId());
			if(null != Attachment){
				String saveFile = Attachment.getSavefile();//202108/20210803165725.xlsx	
				//将文件复制到web工程下。
				String flowLoadFilePath = ParamUtil.getParamValue("FLOWLOADFILEPATH");
				String hdmFilePath = ParamUtil.getParamValue("HDMFILEPATH");
				
				flowLoadFilePath = (null==flowLoadFilePath?"":flowLoadFilePath);
				hdmFilePath = (null==hdmFilePath?"":hdmFilePath);
				
				String copyCmd = "cp -r " +flowLoadFilePath+ saveFile.split("/")[0] +" "+ hdmFilePath;
				String[] copyCmds = copyCmd.split("|||"); 
				//copyCmds[0]= copyCmd;
				logger.info("copyCmd==:"+copyCmd);
				//copyCmd ="ll";
				try {
					//ShellUtils.execLocalCmd(copyCmd);
					//ShellUtils.exec(copyCmds);
					ShellUtils.callShell(copyCmd);
					logger.info(copyCmd+"执行完成！");
				} catch (Exception e) {
					// TODO Auto-generated catch block
					e.printStackTrace();
					logger.error(copyCmd+"|"+e.getMessage());
				}
				saveFile = "/moban/"+saveFile;
				model.addObject("saveFile", saveFile);
			}
		}
		
		try {
			Class clazz = Class.forName("Edms.CheckIp");
			Field endDt_field = clazz.getDeclaredField("endDt");
			Field macAddress_field = clazz.getDeclaredField("MacAddress");
			Object obj = clazz.newInstance();
			endDt_field.setAccessible(true);
			macAddress_field.setAccessible(true);
			String endDt = (String) endDt_field.get(obj);
			String macAddress = (String) macAddress_field.get(obj);
			endDt = endDt.replace("/", "-");
			//String endDt = checkIp.getEndDt().replace("/", "-");
			SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd");         
			Date endDate = format.parse(endDt);
			Date now = new Date();
			long day= (endDate.getTime()-now.getTime())/(1000 * 60 * 60 * 24);
			if(day>=365){
				session.setAttribute("useDay", "永久有效");
			}else{
				session.setAttribute("useDay", endDt);
			}
			if(null!=macAddress && !"".equals(macAddress.trim())){
				session.setAttribute("macAddress", macAddress);
			}else{
				
			}
		} catch (Exception e) {
			//donothing
			session.setAttribute("useDay", null);
			session.setAttribute("macAddress", null);
			logger.error("获取时间和mac地址错误"+e.getMessage());
		}
		
		if(!true && (null==session||null==session.getAttribute("vcode"))){
			model.setViewName("/login");
			return model;
		}else{
			if(!true && ("".equals(vcode)||vcode==null||!session.getAttribute("vcode").toString().equalsIgnoreCase(vcode))){
				
				model.addObject("errorVcode", "验证码错误");
				
				model.setViewName("/login");
				return model;
			}
			if("LDAPLOGIN".equals(loginModel)){
				Users user = null;
				if("ADMIN".equals(name)){
					user = usersService.selectAuthority(name, pwd);
					if(user!=null){
						//login is start  0511 qisf
						if(LoginSecurityValiUtil.isLoginSecurityVali()){
							//enter security validation
							//is firstlogin
							if(LoginSecurityValiUtil.isFirstLogin(name, pwd)){
								//给一个弹窗标识
								String bs ="open";
								String pwdd =	LoginSecurityValiUtil.getDecrypt(user.getUserPassword());
								request.setAttribute("bs", bs);
						        request.setAttribute("password", pwdd);
							   //把用户 密码  的值 放进list 
					          model.addObject("user", user);
								model.setViewName("/login");
								return model;
							}else {
								//check  7 days
								
							}
						}

						
//						usersService.addLoginRecord(user);
//						session.setAttribute("user", user);
						/*
						 * 
						
						UsersGroup usersGroup = new UsersGroup();
						usersGroup.setUserGroupName("审核用户");//普通用户  审核用户 操作用户 
						if(user.getUserGroupRelational()!=null){
							usersGroup = usersGroupService.selectByPrimaryKey(user.getUserGroupRelational().getUserGroupId());
						}
						 */
						UsersGroup  usersGroup = usersGroupService.getUserGroupByUsersId(user.getUserId());
						if(usersGroup!=null){
							session.setAttribute("usersGroup", usersGroup);
						}
						user = usersService.selectAuthority(name);
//						model.addObject("login_name", name);
//						model.setViewName("/index");
//						return model;
					}else{
						model.addObject("errorVcode", "密码不正确");
						model.setViewName("/login");
						return model;
					}
				}else{
					//LDAP校验开始
					LadpAction la = new LadpAction();
					//LDAP用户名，密码是否正确
					if(!la.authenricate(name, pwd)){
						model.addObject("errorVcode", "LDAP登陆用户名或者密码不正确");
						model.setViewName("/login");
						return model;
					}
					//LDAP用户所在组是否为空
					List<String> groupDNs = la.getGroupDN(name);
					if("".equals(groupDNs)||groupDNs==null){
						model.addObject("errorVcode", "LDAP登陆用户所在组为空，无权限");
								
						model.setViewName("/login");
						return model;
					}
					//本地是否有此账户信息
					user = usersService.selectAuthority(name);
					if("".equals(user)||user==null){
						model.addObject("errorVcode", "系统本地无此用户，请核对LDAP用户名和本地用户名是否一致");
						
						model.setViewName("/login");
						return model;
					}
					//本地账户所在组是否与LDAP的组一致
					List <UserAndGroup> groupNames = usersService.selectGroupByName(name);
					if("".equals(groupNames)||groupNames==null){
						model.addObject("errorVcode", "系统本地无此用户组，请核对LDAP用户组名和本地用户组名是否一致");
						
						model.setViewName("/login");
						return model;
					}else {
						
						boolean target = false;
						String groupDN = ((UserAndGroup)(groupNames).get(0)).getUserGroupName();
						for(int i=0;i<groupDNs.size();i++){
							if(groupDNs.get(i).equalsIgnoreCase(groupDN)){
								target = true;
							}
						}
						if(target==false){
							model.addObject("errorVcode", "LADP用户组信息与脱敏系统中用户组信息不匹配");
							model.setViewName("/login");
							return model;
						}
					}
					//=========LDAP校验结束
				}
				if(user.getGroupattribute1()==null||user.getGroupattribute2()==null||user.getGroupattribute3()==null||user.getGroupattribute4()==null||
						"".equals(user.getGroupattribute1())||"".equals(user.getGroupattribute2())||"".equals(user.getGroupattribute3())||"".equals(user.getGroupattribute4())){
							model.addObject("errorVcode", "用户"+user.getUserName()+"文件存放路径为空");
							model.setViewName("/login");
							return model;
						}else{
							usersService.addLoginRecord(user);
							session.setAttribute("user", user);
							session.setAttribute("bjUser","dd");
							// 是否是分行标志
							//session.setAttribute("branch_flag", "true");

							UsersGroup  usersGroup = usersGroupService.getUserGroupByUsersId(user.getUserId());
							if(usersGroup!=null){
								session.setAttribute("usersGroup", usersGroup);
							}
//							session.setAttribute("groupattribute1", user.getGroupattribute1());
//							session.setAttribute("groupattribute2", user.getGroupattribute2());
//							session.setAttribute("groupattribute3", user.getGroupattribute3());
//							session.setAttribute("groupattribute4", user.getGroupattribute4());
//							session.setAttribute("groupattribute5", user.getGroupattribute5());
							model.addObject("login_name", user.getUserName());
							
							model.setViewName("/index.jsp?flag=1");
							return model;
						}
			}else{
				Users user = usersService.selectAuthority(name, pwd);
				
				
				LoginSaveChange loginSaveChange=loginSaveChangeMapper.selectByName(name);
				
				String vcpwd=ParamUtil.getParamValue("LOGIN_SECURITY_CHECK");//Y 防暴力破解
				String vctime=ParamUtil.getParamValue("RESTRICTED_LOG_TIME");//禁用时间30min
				if(!vctime.matches("^[1-9]\\d*$"))vctime=30+"";
				long vct=Long.valueOf(vctime);
				Boolean flag=false;
				if(vcpwd.equalsIgnoreCase("Y")&&loginSaveChange!=null&&"Y".equalsIgnoreCase(loginSaveChange.getAttribute1())){
					Date date = loginSaveChange.getChangeCreationDate();
					long time = date.getTime();
					long currentTimeMillis = System.currentTimeMillis();
					if((currentTimeMillis-time)<=vct*60*1000){
						model.addObject("errorVcode", "用户锁定");
						model.setViewName("/login");
						return model;
					}else {
						loginSaveChangeMapper.deleteByName(name);
						flag=true;
					}
				}
				if(user!=null){
					if(vcpwd.equalsIgnoreCase("Y")){
						List<Users> users = usersMapper.queryAllUsers();
						List<String> usersName =new ArrayList<String> ();
						for(Users u : users){
							usersName.add(u.getUserLogin());
						}
							for (int i = 0; i < usersName.size(); i++) {
								LoginSaveChange login=loginSaveChangeMapper.selectByName(usersName.get(i).trim());
								if(login!=null){
									Date date = login.getChangeCreationDate();
									long time = 0;
									if(date!=null)time=date.getTime();
									long currentTimeMillis = System.currentTimeMillis();
									String attr1 = login.getAttribute1();
									if(attr1!=null&&"Y".equalsIgnoreCase(attr1)){
										if((currentTimeMillis-time)>vct*60*1000){
											logger.info(usersName.get(i)+"    unlocking");
											loginSaveChangeMapper.deleteByName(usersName.get(i));
										}								
									}else {
										loginSaveChangeMapper.deleteByName(usersName.get(i));
									}								
								}
							}
					}
					//login is start  0511 qisf
//					if(LoginSecurityValiUtil.isLoginSecurityVali()){
//						//enter security validation
//						//is firstlogin
//						if(LoginSecurityValiUtil.isFirstLogin(name, pwd)){
//							//给一个弹窗标识
//							String bs ="open";
//							String pwdd =	LoginSecurityValiUtil.getDecrypt(user.getUserPassword());
//							request.setAttribute("bs", bs);
//					        request.setAttribute("password", pwdd);
//						   //把用户 密码  的值 放进list 
//				          model.addObject("user", user);
//							model.setViewName("/login");
//							return model;
//						}else {
//							//check  7 days
//							
//						}
//					}

					
					usersService.addLoginRecord(user);
					session.setAttribute("user", user);
					session.setAttribute("bjUser","dd");
					// 是否是分行标志
					//session.setAttribute("branch_flag", "true");
					/*
					 * 
					
					UsersGroup usersGroup = new UsersGroup();
					usersGroup.setUserGroupName("审核用户");//普通用户  审核用户 操作用户 
					if(user.getUserGroupRelational()!=null){
						usersGroup = usersGroupService.selectByPrimaryKey(user.getUserGroupRelational().getUserGroupId());
					}
					 */
					UsersGroup  usersGroup = usersGroupService.getUserGroupByUsersId(user.getUserId());
					if(usersGroup!=null){
						session.setAttribute("usersGroup", usersGroup);
					}
					
					
					model.addObject("login_name", name);
					model.setViewName("/index.jsp?flag=1");
					
					
					return model;
				}else{
					if("Y".equalsIgnoreCase(vcpwd.trim())){
						//name 是否存在
						List<Users> users = usersMapper.queryAllUsers();
						List<String> usersName =new ArrayList<String> ();
						for(Users u : users){
							usersName.add(u.getUserLogin());
						}
						if(usersName.contains(name.trim())){
							//SELECT * FROM `hd_user_changepassword_history`;有此则insert无责							
							String vcfail=ParamUtil.getParamValue("LOGIN_ERR_TIMES");//登陆失败次数5次          
							if(!vcfail.matches("^[1-9]\\d*$"))vcfail=5+"";
							long max=Long.valueOf(vcfail);
							String value="1";int vv=1;
							//1,是否错误pwd记录次数  锁定时间
                            if(loginSaveChange==null||flag){
                            	loginSaveChange=new LoginSaveChange();
                            	loginSaveChange.setChangeId(UUID.randomUUID()+"");
                            	loginSaveChange.setChangeUserLogin(name);
                            	loginSaveChange.setChangeCreationDate(new Date());
                            	loginSaveChange.setAttribute1(1+"");//开始记录								
                            	int i = loginSaveChangeMapper.insertSelective(loginSaveChange);                            	
                            }else {
								if(loginSaveChange.getAttribute1()==null||!loginSaveChange.getAttribute1().matches("^[1-9]*$"))loginSaveChange.setAttribute1(1+"");
								long dd=Long.valueOf(loginSaveChange.getAttribute1());vv=(int) dd+1;	
								if(dd==(max-1)){
									value="Y";								
								}else {
									value=++dd+"";																	
								}
								Map<String,Object> parameters = new HashMap<String,Object>();
								parameters.put("name", name);
								parameters.put("value", value);
								parameters.put("time", new Date());
								int i=loginSaveChangeMapper.updateByName(parameters);
							}
                            if(value.equals("Y")){
                            	model.addObject("errorVcode", "密码错误,用户锁定");                            	
                            }else if(vv>=2&&!value.equals("Y")){
                            		model.addObject("errorVcode", "密码错误,还剩"+(max-vv)+"次机会");                            	
                            }else {
                            	model.addObject("errorVcode", "密码错误");                            									
							}
							model.setViewName("/login");
							return model;
						}else {
							model.addObject("errorVcode", "用户名不存在");
							model.setViewName("/login");
							return model;						
						}				
					}else {
						model.addObject("errorVcode", "用户名或密码不存在");
						model.setViewName("/login");
						return model;
					}
				}
				
				
				
			}
			
			
		}
		

		
		
	}
	
	/**
	 * 李果文添加新登录页面
	 * (新)用户登录检测
	 * @param name
	 * @param pwd
	 * @return
	 * @throws IOException
	 */
	@RequestMapping("/login2")
	public ModelAndView getUser2(@RequestParam("login_name" ) String name,@RequestParam("pwd") String pwd,String vcode ) throws IOException{
		ModelAndView model = new ModelAndView();
		String loginModel = ParamUtil.paramMap.get("SYSTEM_LOGIN_MODEL");
		
		String verifyIpAddress = usersService.verifyIpAddress();
		
		logger.info("verifyIpAddress==:"+verifyIpAddress);
		
		if("N".equals(verifyIpAddress)){
			
			model.addObject("errorVcode", " 检验失败: 超过试用期！");
			model.setViewName("/login2");
			return model;
		}
		
		
		if("".equals(vcode)||vcode==null||!session.getAttribute("vcode").toString().equalsIgnoreCase(vcode)){
			
			model.addObject("errorVcode", "验证码错误");
			
			model.setViewName("/login2");
			return model;
		}
		
		if("LDAPLOGIN".equals(loginModel)){
			Users user = null;
			if("ADMIN".equals(name)){
				user = usersService.selectAuthority(name, pwd);
				if(user!=null){
//					usersService.addLoginRecord(user);
//					session.setAttribute("user", user);
					
					UsersGroup  usersGroup = usersGroupService.getUserGroupByUsersId(user.getUserId());
					if(usersGroup!=null){
						session.setAttribute("usersGroup", usersGroup);
					}
					user = usersService.selectAuthority(name);
//					model.addObject("login_name", name);
//					model.setViewName("/index2");
//					return model;
				}else{
					model.addObject("errorVcode", "ADMIN密码不正确");
					model.setViewName("/login2");
					return model;
				}
			}else{
				//LDAP校验开始
				LadpAction la = new LadpAction();
				//LDAP用户名，密码是否正确
				if(!la.authenricate(name, pwd)){
					model.addObject("errorVcode", "LDAP登陆用户名或者密码不正确");
					model.setViewName("/login2");
					return model;
				}
				//LDAP用户所在组是否为空
				List<String> groupDNs = la.getGroupDN(name);
				if("".equals(groupDNs)||groupDNs==null){
					model.addObject("errorVcode", "LDAP登陆用户所在组为空，无权限");
							
					model.setViewName("/login2");
					return model;
				}
				//本地是否有此账户信息
				user = usersService.selectAuthority(name);
				if("".equals(user)||user==null){
					model.addObject("errorVcode", "系统本地无此用户，请核对LDAP用户名和本地用户名是否一致");
					
					model.setViewName("/login2");
					return model;
				}
				//本地账户所在组是否与LDAP的组一致
				List <UserAndGroup> groupNames = usersService.selectGroupByName(name);
				if("".equals(groupNames)||groupNames==null){
					model.addObject("errorVcode", "系统本地无此用户组，请核对LDAP用户组名和本地用户组名是否一致");
					
					model.setViewName("/login2");
					return model;
				}else {
					
					boolean target = false;
					String groupDN = ((UserAndGroup)(groupNames).get(0)).getUserGroupName();
					for(int i=0;i<groupDNs.size();i++){
						if(groupDNs.get(i).equalsIgnoreCase(groupDN)){
							target = true;
						}
					}
					if(target==false){
						model.addObject("errorVcode", "LADP用户组信息与脱敏系统中用户组信息不匹配");
						model.setViewName("/login2");
						return model;
					}
				}
				//=========LDAP校验结束
			}
			if(user.getGroupattribute1()==null||user.getGroupattribute2()==null||user.getGroupattribute3()==null||user.getGroupattribute4()==null||user.getGroupattribute5()==null||
					"".equals(user.getGroupattribute1())||"".equals(user.getGroupattribute2())||"".equals(user.getGroupattribute3())||"".equals(user.getGroupattribute4())||"".equals(user.getGroupattribute5())){
						model.addObject("errorVcode", "用户"+user.getUserName()+"文件存放路径为空");
						model.setViewName("/login2");
						return model;
					}else{
						usersService.addLoginRecord(user);
						session.setAttribute("user", user);
						session.setAttribute("groupattribute1", user.getGroupattribute1());
						session.setAttribute("groupattribute2", user.getGroupattribute2());
						session.setAttribute("groupattribute3", user.getGroupattribute3());
						session.setAttribute("groupattribute4", user.getGroupattribute4());
						session.setAttribute("groupattribute5", user.getGroupattribute5());
						model.addObject("login_name", user.getUserName());
						model.setViewName("/index2");
						return model;
					}
		}else{
			Users user = usersService.selectAuthority(name, pwd);
			if(user!=null){
				usersService.addLoginRecord(user);
				session.setAttribute("user", user);
				
				UsersGroup  usersGroup = usersGroupService.getUserGroupByUsersId(user.getUserId());
				if(usersGroup!=null){
					session.setAttribute("usersGroup", usersGroup);
				}
				
				model.addObject("login_name", name);
				model.setViewName("/index2");
				return model;
			}else{
				model.addObject("errorVcode", "用户名或者密码不存在");
				model.setViewName("/login2");
				return model;
			}
		}
		
		
	}
	
	/**
	 * 添加新登录3页面
	 * (新)用户登录检测
	 * @param name
	 * @param pwd
	 * @return
	 * @throws IOException
	 */
	@RequestMapping("/login3")
	public ModelAndView getUser3(@RequestParam("login_name" ) String name,@RequestParam("pwd") String pwd,String vcode ) throws IOException{
		ModelAndView model = new ModelAndView();
		
		
		String verifyIpAddress = usersService.verifyIpAddress();
		
		logger.info("verifyIpAddress==:"+verifyIpAddress);
		
		if("N".equals(verifyIpAddress)){
			
			model.addObject("errorVcode", " 检验失败: 超过试用期！");
			model.setViewName("/login3");
			return model;
		}
		
		
		if("".equals(vcode)||vcode==null||!session.getAttribute("vcode").toString().equalsIgnoreCase(vcode)){
			
			model.addObject("errorVcode", "验证码错误");
			
			model.setViewName("/login3");
			return model;
		}
		Users user = usersService.selectAuthority(name, pwd);
		if(user!=null){
			usersService.addLoginRecord(user);
			session.setAttribute("user", user);
			
			UsersGroup  usersGroup = usersGroupService.getUserGroupByUsersId(user.getUserId());
			if(usersGroup!=null){
				session.setAttribute("usersGroup", usersGroup);
			}
			
			model.addObject("login_name", name);
			model.setViewName("/index3");
			return model;
		}else{
			model.addObject("errorVcode", "用户名或者密码不存在");
			model.setViewName("/login3");
			return model;
		}
		
	}
	
	/**
	 * 查询所有用户
	 * @param page
	 * @param rows
	 */
	@RequestMapping("/list")
	public void getUsersPage(@RequestParam(required=true,defaultValue="1") Integer page,@RequestParam(required=true,defaultValue="10") Integer rows){
		PageInfo<UserAndGroup> pi = usersService.selectAllInfo(page,rows);
		this.easyui_outPageJsonByMsg(pi.getList(), pi.getTotal(), "", "yyyy-MM-dd HH:mm:ss");
	}
	/**
	 * 添加用户
	 * @param user
	 */
	@RequestMapping("/addUser")
	public void addUser(Users user,String userGroupName){
		user.setCreatedBy(((Users)session.getAttribute("user")).getUserId());
		String message="";
		try{
			
			/*String userPassword = user.getUserPassword();
			boolean checkPassword = EncryptPassword.rexCheckPassword(userPassword);
			
			if(!checkPassword){
				//长度必须为8（包括）个字符以上  ;至少包含一个大写字母;至少包含一个小写字母;
				//至少包含一个数字;至少包含一个特殊字符
				message ="密码需由最少一个大写字母加一个小写字母加一个数字加一个特殊字符的8-20位组成！";
				this.easyui_outJsonByMsg(message);
				return;
			}*/
			
		//	boolean addTag = usersService.addBjUser("", "",user.getUserLogin() , user.getUserName(), user.getAttribute1(), user);
			
		//	if(!addTag){
		//		message ="同步添加统一认证失败！";
			//	this.easyui_outJsonByMsg(message);
				//this.easyui_outJsonByMsg(message);
		//	    this.easyui_outJsonByErrorMsg(message);
		//		return;
		//	}
			
			int isExit = usersService.insertSelective(user,userGroupName);
			
			 /*token	认证token	获取token接口返回的data值
				systemCode	应用系统标示	应用系统三位简称标识（统一认证提供）
				userId	员工号	需要绑定的统一平台员工的员工号
				fullname	姓名	人员姓名
				username	账号名	应用系统登录
				*员工号:userLogin   姓名userName   账号名attribute1
				*/
		
			
			
			if(isExit==-1){
				message ="用户名称已经存在，请重新输入。";
				this.easyui_outJsonByMsg(message);
			}else{
				message="新增用户成功";
				this.easyui_outJsonByMsg(message);
			}
			
		}catch(Exception e ){
			e.printStackTrace();
			message="新增用户失败";
			this.easyui_outJsonByErrorMsg(message+e.toString());
		}
		
			
	}
	/**
	 * 根据id查询用户
	 * @param id
	 * @return
	 */
	@RequestMapping("selectUserById")
	public void selectUserById(String id){
		Users user = usersService.selectByPrimaryKey(id);
		
		this.easyui_outJson(user);
	}
	/**
	 * 根据id修改用户信息
	 */
	@RequestMapping("updateByPrimaryKeySelective")
	public void  updateByPrimaryKeySelective(Users user,String userGroupName){
		
		user.setCreatedBy(((Users)session.getAttribute("user")).getUserId());
		String message="";
		
		
		/*String userPassword = user.getUserPassword();
		boolean checkPassword = EncryptPassword.rexCheckPassword(userPassword);
		if(!checkPassword){
			//长度必须为8（包括）个字符以上  ;至少包含一个大写字母;至少包含一个小写字母;
			//至少包含一个数字;至少包含一个特殊字符
			message ="密码需由最少一个大写字母加一个小写字母加一个数字加一个特殊字符的8-20位组成！";
			this.easyui_outJsonByMsg(message);
			return;
		}*/
		
		int count = usersService.updateByPrimaryKeySelective(user,userGroupName);
		
		if(count==1){
			message="修改用户成功";
			this.easyui_outJsonByMsg(message);
		}else{
			message="修改用户失败";
			this.easyui_outJsonByErrorMsg(message);
		}
	}
	/**
	 * 根据用户id删除用户，同时解除用户下的源和目标关系
	 * @param id
	 */
	@RequestMapping("deleteByPrimaryKey")
	public void deleteByPrimaryKey(@RequestParam("id")String id){
		id.substring(id.lastIndexOf(","));
		String [] ids = id.split(",");
		int[] count= new int[2] ;
		String message="";
		//String adminId="f986124a09284393a5fdbeb06b5d121d";
		try{
			String adminId=usersService.selectByUserName("ADMIN");
		 if(Arrays.asList(ids).contains(adminId)){
			 message="禁止删除ADMIN用户";
			 this.easyui_outJsonByErrorMsg(message);			 
		 }else {
			 
			 /*token	认证token	获取token接口返回的data值
				systemCode	应用系统标示	应用系统三位简称标识（统一认证提供）
				username	账号名	应用系统登录名*/
			 id = id.replace(",", "");
			Users user =usersService.selectByPrimaryKey(id);
			 
			 boolean deleteTag = usersService.deleteBjByUsername("", "", user.getUserLogin(), user);
				
				if(!deleteTag){
					message ="同步删除统一认证失败！";
					this.easyui_outJsonByMsg(message);
					return;
				}
				
			 count =usersService.deleteByPrimaryKey(ids);
			 message="删除用户成功";
			 this.easyui_outJsonByMsg(message);			
		}
		}catch(Exception e){
			message="删除用户失败";
			this.easyui_outJsonByErrorMsg(message);
		}
	}
	/**
	 *  模糊查询
	 * @param page
	 * @param rows
	 * @param keyword
	 */
	@RequestMapping("queryByLike")
	public void queryByLike(@RequestParam(required=true,defaultValue="1") Integer page,
			@RequestParam(required=true,defaultValue="10") Integer rows,String keyword){
		keyword = keyword ==null?keyword:keyword.replace("_","\\_");
		PageInfo<UserAndGroup> pi = usersService.queryByLike(page,rows,keyword);
		this.easyui_outPageJsonByMsg(pi.getList(), pi.getTotal(), "", "yyyy-MM-dd HH:mm:ss");
		
	}
	/**
	 * 退出系统，清除session中用户信息，返回登陆页面
	 * @return
	 */
	@RequestMapping("logout")
	public  ModelAndView logout(){
		session.removeAttribute("user");
		return new ModelAndView("/login");
	}
	
	/**
	 * 李果文 添加新登录页面,退出后到新的登录页面
	 * (新)退出系统，清除session中用户信息，返回登陆页面
	 * @return
	 */
	@RequestMapping("logout2")
	public  ModelAndView logout2(){
		session.removeAttribute("user");
		return new ModelAndView("/login2");
	}
	
	/**
	 * 添加新登录3页面,退出后到新的登录3页面
	 * (新)退出系统，清除session中用户信息，返回登陆页面
	 * @return
	 */
	@RequestMapping("logout3")
	public  ModelAndView logout3(){
		session.removeAttribute("user");
		return new ModelAndView("/login3");
	}
	/**
	 * 去往用户授权页面
	 * @param
	 * @return
	 */
	@RequestMapping("goToAuthorization")
	public ModelAndView goToAuthorization(String userId,String userLogin){
		
		Map<String,String> model = new HashMap<String,String>();
		model.put("userId", userId);
		model.put("userLogin", userLogin);
		return new ModelAndView("/jsp/sys/user_authorization",model);
	}
	/**
	 * 根据前端选中的usersId查询出用户的源和目标库
	 */
	@RequestMapping("getSourceName")
	public void getSourceName(String type,String userId){
		List<Map<String, String>> idAndNameList = new ArrayList<Map<String, String>>();
		
		if(type!=null&&userId!=null){
			idAndNameList =  usersService.getSourceName(userId,type);
		}
		
		this.easyui_outJsonList(idAndNameList);
		
	}
	/**
	 * 查询出未分配到当前用户下的源和目标库
	 * @param type
	 */
	@RequestMapping("getUnauthorizedSourceName")
	public void getUnauthorizedSourceName(String type,String userId){
		List<Map<String, String>>  idAndNameList = new ArrayList<Map<String, String>>();
		if(type!=null&&userId!=null){

			idAndNameList = usersService.getUnauthorizedSourceName(userId, type);
			
		}
		this.easyui_outJsonList(idAndNameList);
	}
	/**
	 * @author zhangxiaoshan
	 * 2017-1-4
	 * 用户复制授权源和目标
	 * 回显数据
	 */
	@RequestMapping("goToUserAuthorization")
	public void goToUserAuthorization (String userId){
		JSONObject json =    usersService.querySourceAndTargetByUserId(userId);
		this.outJson(json);
	}
	/**
	 * 保存复制用户授权
	 * 2017-1-5
	 * @param userIds
	 * @param currentUserId
	 */
	@RequestMapping("saveUserAuthorization")
	public void saveAuthorityUser(String userIds,String currentUserId){
		String createBy =   ((Users)(session.getAttribute("user"))).getUserId();
		boolean isSuccess = usersService.saveAuthorityUser(userIds,currentUserId,createBy);
		if(isSuccess){
			//this.easyui_outJsonByMsg("success");
			this.easyui_outJsonByMsg("授权成功");
		}else{
			//this.easyui_outJsonByMsg("failed");
			this.easyui_outJsonByMsg("授权失败");
		}
		
	}
	/**
	 * 该方法为用户页面的授权数据库准备初始页面的数据
	 * @param userId
	 */
	@RequestMapping("getDataBaseNameAndId")
	public void getDataBaseNameAndId(String userId){
		JSONObject json = usersService.getDataBaseIdAndName(userId);
		this.outJson(json);
	}
	/**
	 * 生成登陆页面的验证码
	 */
	@RequestMapping("code")
	public void code(){
		BufferedImage buff = new BufferedImage(80, 30, BufferedImage.TYPE_INT_RGB);
		Graphics g =  buff.getGraphics();
		Random random = new Random();
		g.setColor(new Color(random.nextInt(255),random.nextInt(255),random.nextInt(255)));
		g.fillRect(0, 0, 80, 30);
		String number = getNumber(4);
		HttpSession sessino = request.getSession(); 
		sessino.setAttribute("vcode", number);
		g.setColor(new Color(0,0,0));
		g.setFont(new Font(null,Font.BOLD,24));
		g.drawString(number, 5, 25);
		for(int i=0;i<8;i++){
			g.setColor(new Color(random.nextInt(255),random.nextInt(255),random.nextInt(255)));
			g.drawLine(random.nextInt(100), random.nextInt(30), random.nextInt(100), random.nextInt(30));
		}
		response.setContentType("image/jpeg");
		OutputStream out = null;
		try {
			out = this.response.getOutputStream();
		} catch (IOException e) {
			e.printStackTrace();
		}
		try {
			ImageIO.write(buff, "jpeg", out);
		} catch (IOException e) {
			e.printStackTrace();
		}
	}
	/**
	 * 生成验证所需的字符串
	 * @param count
	 * @return
	 */
	private String getNumber(int count){
		String str ="ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
		String number="";
		Random random = new Random();
		for(int i=0;i<count;i++){
			number += str.charAt(random.nextInt(str.length()));
		}
		return number;
	}
	/**
	 * 校验用户名称是否存在
	 * @param userName
	 */
	@RequestMapping("checkUserName")
	public void checkUserName(String userName){
		JSONObject json =  usersService.checkUserName(userName);
		this.easyui_outJson(json);
	}
	/**
	 * 用户在线状态页面跳转到主页
	 * @return
	 */
	@RequestMapping("login1")
	public ModelAndView login1(){
		ModelAndView model = new ModelAndView();
		model.addObject("login_name", request.getAttribute("login_name").toString());
		model.setViewName("/index");
		return model;
	}
	/**
	 * 根据登录名获取 用户的信息 
	 * 
	 */
	@RequestMapping("updateMyself")
		public void selectByUserLogin(String userLogin) {
			Users users =usersService.selectByUserLogin(userLogin);
			
			this.easyui_outJson(users);
		}
	
	
	
	
	/**
	 * 统一安全认证入口
	 * @param code
	 * @param entity
	 * @return
	 * @throws IOException
	 */
	@RequestMapping("/bj_main")
	public ModelAndView bj_main(String code ,String entity) throws IOException{
		
		Map test_ip_map = new HashMap();
		test_ip_map.put("10.160.112.65","65");	test_ip_map.put("10.160.112.64","64");
		//test_ip_map.put("10.160.41.11","11");
		test_ip_map.put("10.160.112.63","63");	test_ip_map.put("10.160.114.181","181");
		test_ip_map.put("10.51.234.183","183");
		test_ip_map.put("10.51.236.11","11");	test_ip_map.put("10.51.237.134","134");
		test_ip_map.put("10.51.237.135","135");test_ip_map.put("10.51.236.10","10");
		test_ip_map.put("10.51.237.133","133");	test_ip_map.put("10.51.236.19","19");
		test_ip_map.put("10.51.205.186","186");	test_ip_map.put("10.51.205.239","239");
		test_ip_map.put("10.51.205.212","212");test_ip_map.put("10.51.205.187","187");
	//	test_ip_map.put("10.51.214.18","18");

		String ip = ParamUtil.getParamValue("F5IP");


		if(null!=ip && !"".equals(ip.trim())){
			String[] ips = ip.split(";");
			if(null!=ips && ips.length>=1){
				for(String ipstr:ips){
					test_ip_map.put(ipstr,ipstr);
				}
			}
		}




		//test_ip_map.put("10.160.114.181","181");
		String hostIp = InetAddress.getLocalHost().getHostAddress();
		
		boolean test_ip = false;
		if(test_ip_map.get(hostIp)!= null){
			logger.info(hostIp+"不做试用期校验！");
			test_ip = true;
		}
		
		
		
		ModelAndView model = new ModelAndView();
		
		//Notify Notify1 = new Notify();
		
		Date date = new Date();
		
		
		//Notify1.setSendtime(sendtime);//发布日期：2021-07-30
		//Notify1.setInviliddate(inviliddate);//有效日期：2021-08-06
		
		/*SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");
		String ly_time = sdf.format(new java.util.Date());
		logger.info("setInviliddate==:"+ly_time);
		Notify1.setInviliddate(ly_time);
		Notify1.setStatus("R");
		Notify notify = usersService.getNotify(null,Notify1,null);
		if(null != notify){
			String content = notify.getContent();
			content = (null == content?"":content);
			String title = notify.getTitle();
			String type = notify.getType();
			logger.info("title=:"+title);
			logger.info("content=:"+content);
			model.addObject("notify", content.replace("/plugins/","plugins/"));
			model.addObject("title", title);
			model.addObject("type", type);
			
			
			Attachment Attachment = usersService.selectByNotifyId(notify.getId());
			if(null != Attachment){
				String saveFile = Attachment.getSavefile();//202108/20210803165725.xlsx	
				//将文件复制到web工程下。
				String flowLoadFilePath = ParamUtil.getParamValue("FLOWLOADFILEPATH");
				String hdmFilePath = ParamUtil.getParamValue("HDMFILEPATH");
				
				flowLoadFilePath = (null==flowLoadFilePath?"":flowLoadFilePath);
				hdmFilePath = (null==hdmFilePath?"":hdmFilePath);
				
				String copyCmd = "cp -r " +flowLoadFilePath+ saveFile.split("/")[0] +" "+ hdmFilePath;
				String[] copyCmds = copyCmd.split("|||"); 
				//copyCmds[0]= copyCmd;
				logger.info("copyCmd==:"+copyCmd);
				//copyCmd ="ll";
				try {
					//ShellUtils.execLocalCmd(copyCmd);
					//ShellUtils.exec(copyCmds);
					ShellUtils.callShell(copyCmd);
					logger.info(copyCmd+"执行完成！");
				} catch (Exception e) {
					// TODO Auto-generated catch block
					e.printStackTrace();
					logger.error(copyCmd+"|"+e.getMessage());
				}
				saveFile = "/moban/"+saveFile;
				logger.info("saveFile==:"+saveFile);
				model.addObject("saveFile", saveFile);
			}
			
		}*/



		String bjLoginError = ParamUtil.getParamValue("bjLoginError");

		Users user1 = (Users) session.getAttribute("user");
		  String bjUser1 = (String) session.getAttribute("bjUser");
		  if(null!=user1 && null != bjUser1){
			  model.setViewName("/index");
			  model = skipUrlByuserId(user1, model, bjLoginError);
				return model;	  
		  }
		
		
		
		String verifyIpAddress = usersService.verifyIpAddress();
		
		logger.info("verifyIpAddress=135=:"+verifyIpAddress);
		
		logger.info("code==:"+code);
		
	//	session.setAttribute("code",code);
		
		logger.info("entity==:"+entity);
		
		Users bj_user = usersService.getBjUser(code);

		
		if(null == bj_user){
			
			session.setAttribute("USERSN", "0000042645(default)");
			session.setAttribute("result", "系统本地无此用户！");
			logger.error("安全认证获取用户失败！");
			
			String genSsoUrl = bjLoginError;
			//	 response.sendRedirect(request.getContextPath()+"/bj_login.jsp?genSsoUrl="+genSsoUrl);
				 model.addObject("genSsoUrl", genSsoUrl);
				//model.setViewName("/loginError");
				model.setViewName("/loginError");
				//return null;
				 return model;
			
		}
		
		if("N".equals(verifyIpAddress)  && !test_ip){
			
			model.addObject("errorVcode", " 检验失败: 超过试用期！");
			model.setViewName("/login");
			return model;
		}
		try {
			Class clazz = Class.forName("Edms.CheckIp");
			Field endDt_field = clazz.getDeclaredField("endDt");
			Field macAddress_field = clazz.getDeclaredField("MacAddress");
			Object obj = clazz.newInstance();
			endDt_field.setAccessible(true);
			macAddress_field.setAccessible(true);
			String endDt = (String) endDt_field.get(obj);
			String macAddress = (String) macAddress_field.get(obj);
			endDt = endDt.replace("/", "-");
			//String endDt = checkIp.getEndDt().replace("/", "-");
			SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd");         
			Date endDate = format.parse(endDt);
			Date now = new Date();
			long day= (endDate.getTime()-now.getTime())/(1000 * 60 * 60 * 24);
			if(day>=365){
				session.setAttribute("useDay", "永久有效");
			}else{
				session.setAttribute("useDay", endDt);
			}
			if(null!=macAddress && !"".equals(macAddress.trim())){
				session.setAttribute("macAddress", macAddress);
			}else{
				
			}
		} catch (Exception e) {
			//donothing
			session.setAttribute("useDay", null);
			session.setAttribute("macAddress", null);
			logger.error("获取时间和mac地址错误"+e.getMessage());
		}
		
		if(null==session){
			
			logger.error("登陆失败！");
			
			session.setAttribute("USERSN", "0000042645(default)");
			session.setAttribute("result", "用户名USERSN为空，请检查返回配置字段！");

		//	logger.info(">>genSsoUrl==:"+genSsoUrl);
			
		//	response.sendRedirect(genSsoUrl);
			
			return null;
		}	

		
		List<String> bj_roles = bj_user.getBj_roles();
		if(null==bj_roles || bj_roles.size()<=0){
		//	String genSsoUrl = "http://10.160.42.92:7011/ydblankp.jsp";
			String genSsoUrl = bjLoginError;
			//	 response.sendRedirect(request.getContextPath()+"/bj_login.jsp?genSsoUrl="+genSsoUrl);
				 model.addObject("genSsoUrl", genSsoUrl);
				//model.setViewName("/loginError");
				model.setViewName("/loginError");
				//return null;
				 return model;
		}
		
		Users user = null;
		for(String role:bj_roles){
			logger.info(">role=:"+role);
			user = usersService.selectAuthority(role);
			if(null!=user){
				break;
			}
		}
		
		
		if(user!=null){
			session.setAttribute("bjUser","dd");
			usersService.addLoginRecord(user);
			user.setAttribute10(bj_user.getAttribute10());//放token
			session.setAttribute("user", user);
			UsersGroup  usersGroup = usersGroupService.getUserGroupByUsersId(user.getUserId());
			if(usersGroup!=null){
				session.setAttribute("usersGroup", usersGroup);
			}
			//天津公积金：ADMIN 角色判定写入会话（bj_roles 含 ADMIN 即管理员）
			boolean tjIsAdmin = false;
			if(null != bj_roles){
				for(String role:bj_roles){
					if("ADMIN".equalsIgnoreCase(role)){
						tjIsAdmin = true;
						break;
					}
				}
			}
			session.setAttribute("isAdmin", tjIsAdmin);
			session.setAttribute("login_name", bj_user.getUserName());
			//logger.info(message);
			//model.addObject("login_name", bj_user.getUserName());
			model.setViewName("/index");
			model = skipUrlByuserId(user, model, bjLoginError);

			return model;
		}else{
			logger.error("系统本地无此用户！");
			session.setAttribute("result", "系统本地无此用户！");

			//http://10.160.42.92:7011/ydblankp.jsp

			//String genSsoUrl = "http://10.160.42.92:7011/ydblankp.jsp";

			String genSsoUrl = bjLoginError;
		//	 response.sendRedirect(request.getContextPath()+"/bj_login.jsp?genSsoUrl="+genSsoUrl);

			 model.addObject("genSsoUrl", genSsoUrl);
			//model.setViewName("/loginError");
			model.setViewName("/loginError");
			//return null;
			 return model;
		}

	}

	/**
	 * 根据用户判断跳转到哪个银行
	 */
	public ModelAndView skipUrlByuserId(Users user ,ModelAndView model, String bjLoginError ) throws IOException {
		// 如果用户属于分行，session里放用户host
		String randomUUID = java.util.UUID.randomUUID().toString();
		String frontStr = randomUUID.substring(0,5);
		String endStr = randomUUID.substring(randomUUID.length()-5,randomUUID.length());
		// update用户信息
		Users updateUser = new Users();
		// 总行的机构
		List<Dictionary> headOffice = dictionaryMapper.getdictByParentValue("headOffice");
		List<String> headOfficeList = new ArrayList<>();
		for (Dictionary dictionary : headOffice) {
			headOfficeList.add(dictionary.getName());
		}
		// user机构名称不为null,直接跳转分行，为null，迭代查询组织机构跳转并
		if (StringUtils.isNotEmpty(user.getAttribute4())) {
			// 不是总行用户
			if (!headOfficeList.contains(user.getAttribute4())) {
				Dictionary branchAddress = dictionaryMapper.getDictByCode("branchAddress");
				Dictionary dictionary = dictionaryMapper.getDictByNameAndParentID(branchAddress.getId(), user.getAttribute4());

				if (dictionary != null && dictionary.getCode() != null) {
					session.setAttribute("host", dictionary.getCode());
					String name = java.net.URLEncoder.encode(user.getUserName(),"UTF-8");
					response.sendRedirect("http://" +  dictionary.getCode() + "/hdm/sys/users/bj_branch_main.do?userLogin="+frontStr+user.getUserLogin()+endStr+"&userId="+user.getUserId()+"&userName="+name+"&userEmail="+user.getUserEmail()+"&customerName="+user.getCustomerName());
				} else {
					logger.error("字典中无"+user.getAttribute4() +"分行信息！");
					session.setAttribute("result", "字典中无"+user.getAttribute4() +"分行信息！");

					String genSsoUrl = bjLoginError;

					model.addObject("genSsoUrl", genSsoUrl);
					model.setViewName("/loginError");
					return model;
				}
			}

		} else {
			Organization organization = orgService.selectParentOrgByUserId(user.getUserId());
			String orgName = organization.getOrgName();
			Organization organization1 = orgService.selectOrgByUser(user);
			String orgName1 = organization1.getOrgName();
			if (orgName != null && orgName1 != null){

				// 北京银行下的总行机构，登录总行
				if (!headOfficeList.contains(orgName) && !orgName1.contains("总行")) {
					Dictionary orgCode = dictionaryMapper.getDictByCode("orgCode");
					Dictionary dict = dictionaryMapper.getDictByNameAndParentID(orgCode.getId(),orgName);
					Dictionary branchAddress = dictionaryMapper.getDictByCode("branchAddress");
					Dictionary dictionary = dictionaryMapper.getDictByNameAndParentID(branchAddress.getId(), orgName);
					if (dictionary != null && dictionary.getCode() != null) {
						updateUser.setUserPassword("1234567");
						if (dict!= null && dict.getCode() != null) {
							updateUser.setAttribute3(dict.getCode());
						}
						updateUser.setUserId(user.getUserId());
						updateUser.setAttribute4(orgName);
						updateUser.setAttribute5(organization.getOrgId());
						usersService.updateByPrimaryKey(updateUser);
						session.setAttribute("host", dictionary.getCode());
						String name = java.net.URLEncoder.encode(user.getUserName(),"UTF-8");
						response.sendRedirect("http://" + dictionary.getCode() + "/hdm/sys/users/bj_branch_main.do?userLogin="+frontStr+user.getUserLogin()+endStr+"&userId="+user.getUserId()+"&userName="+name+"&userEmail="+user.getUserEmail());
					} else {
						logger.error("字典中无"+orgName +"分行信息！");
						session.setAttribute("result", "字典中无"+orgName +"分行信息！");

						String genSsoUrl = bjLoginError;

						model.addObject("genSsoUrl", genSsoUrl);
						model.setViewName("/loginError");
						return model;
					}
				} else {
					updateUser.setUserPassword("1234567");
					updateUser.setUserId(user.getUserId());

					updateUser.setAttribute3("ZHJG");

					updateUser.setAttribute4("总行机构");
					updateUser.setAttribute5(organization.getOrgId());
					usersService.updateByPrimaryKey(updateUser);
				}

			} else {
				logger.error("该用户无组织机构！");
				session.setAttribute("result", "该用户无组织机构！");

				String genSsoUrl = bjLoginError;

				model.addObject("genSsoUrl", genSsoUrl);
				model.setViewName("/loginError");
				return model;
			}
		}
		return model;
	}


	/**
	 * 分行统一安全认证入口
	 * @return
	 * @throws IOException
	 */
	@RequestMapping("/bj_branch_main")
	public ModelAndView bj_branch_main() throws IOException{

		Map test_ip_map = new HashMap();
		test_ip_map.put("10.160.112.65","65");	test_ip_map.put("10.160.112.64","64");
		//test_ip_map.put("10.160.41.11","11");
		test_ip_map.put("10.160.112.63","63");	test_ip_map.put("10.160.114.181","181");
		test_ip_map.put("10.51.234.183","183");
		test_ip_map.put("10.51.236.11","11");	test_ip_map.put("10.51.237.134","134");
		test_ip_map.put("10.51.237.135","135");test_ip_map.put("10.51.236.10","10");
		test_ip_map.put("10.51.237.133","133");	test_ip_map.put("10.51.236.19","19");
		test_ip_map.put("10.51.205.186","186");	test_ip_map.put("10.51.205.239","239");
		test_ip_map.put("10.51.205.212","212");test_ip_map.put("10.51.205.187","187");
		//	test_ip_map.put("10.51.214.18","18");

		String ip = ParamUtil.getParamValue("F5IP");

		if(null!=ip && !"".equals(ip.trim())){
			String[] ips = ip.split(";");
			if(null!=ips && ips.length>=1){
				for(String ipstr:ips){
					test_ip_map.put(ipstr,ipstr);
				}
			}
		}

		//test_ip_map.put("10.160.114.181","181");
		String hostIp = InetAddress.getLocalHost().getHostAddress();

		logger.info("hostIp=:"+hostIp+"|test_ip_map=:"+test_ip_map.toString());
		boolean test_ip = false;
		if(test_ip_map.get(hostIp)!= null){
			logger.info(hostIp+"不做试用期校验！");
			test_ip = true;
		}

		ModelAndView model = new ModelAndView();

		Date date = new Date();
		Users user1 = (Users) session.getAttribute("user");
		String bjUser1 = (String) session.getAttribute("bjUser");
		if(null!=user1 && null != bjUser1){
			model.setViewName("/index");
			return model;
		}

		String verifyIpAddress = usersService.verifyIpAddress();
		logger.info("verifyIpAddress=135=:"+verifyIpAddress);

		String bjLoginError = ParamUtil.getParamValue("bjLoginError");

		if("N".equals(verifyIpAddress)  && !test_ip){

			model.addObject("errorVcode", " 检验失败: 超过试用期！");
			model.setViewName("/login");
			return model;
		}
		try {
			Class clazz = Class.forName("Edms.CheckIp");
			Field endDt_field = clazz.getDeclaredField("endDt");
			Field macAddress_field = clazz.getDeclaredField("MacAddress");
			Object obj = clazz.newInstance();
			endDt_field.setAccessible(true);
			macAddress_field.setAccessible(true);
			String endDt = (String) endDt_field.get(obj);
			String macAddress = (String) macAddress_field.get(obj);
			endDt = endDt.replace("/", "-");
			//String endDt = checkIp.getEndDt().replace("/", "-");
			SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd");
			Date endDate = format.parse(endDt);
			Date now = new Date();
			long day= (endDate.getTime()-now.getTime())/(1000 * 60 * 60 * 24);
			if(day>=365){
				session.setAttribute("useDay", "永久有效");
			}else{
				session.setAttribute("useDay", endDt);
			}
			if(null!=macAddress && !"".equals(macAddress.trim())){
				session.setAttribute("macAddress", macAddress);
			}else{

			}
		} catch (Exception e) {
			//donothing
			session.setAttribute("useDay", null);
			session.setAttribute("macAddress", null);
			logger.error("获取时间和mac地址错误"+e.getMessage());
		}

		if(null==session){

			logger.error("登陆失败！");

			session.setAttribute("USERSN", "0000042645(default)");
			session.setAttribute("result", "用户名USERSN为空，请检查返回配置字段！");

			return null;
		}


		Users user = null;
		String userLogin =request.getParameter("userLogin");
		if(userLogin!=null && !userLogin.equals("")){
			userLogin=userLogin.substring(5);
			userLogin=userLogin.substring(0,userLogin.length()-5);
		}
		logger.info(">userLogin=:"+userLogin);
		user = usersService.selectAuthority(userLogin);



		if(user!=null){
			session.setAttribute("bjUser","dd");
			usersService.addLoginRecord(user);
			//user.setAttribute10(bj_user.getAttribute10());//放token
			session.setAttribute("user", user);
			UsersGroup  usersGroup = usersGroupService.getUserGroupByUsersId(user.getUserId());
			if(usersGroup!=null){
				session.setAttribute("usersGroup", usersGroup);
			}
			session.setAttribute("login_name", user.getUserName());
			// 是否是分行标志
			session.setAttribute("branch_flag", "true");


			model.setViewName("/index");
			return model;
		}else{
			String userName =request.getParameter("userName");
			userName = java.net.URLDecoder.decode(userName,"UTF-8");
			String userId =request.getParameter("userId");
			String userEmail =request.getParameter("userEmail");
			String customerName = request.getParameter("customerName");
			Users insterUser = new Users();
			insterUser.setUserId(userId);
			insterUser.setUserLogin(userLogin);
			insterUser.setUserName(userName);
			if (userEmail.equalsIgnoreCase(null)) {
				insterUser.setUserEmail(userEmail);
			}
			insterUser.setUserPassword("1234567");
			insterUser.setStartDate(new Date());
			insterUser.setCreationDate(new Date());
			insterUser.setCustomerName(customerName);
			insterUser.setChangetemplate("N");
			usersMapper.insertSelective(insterUser);
			session.setAttribute("bjUser","dd");
			usersService.addLoginRecord(insterUser);
			//user.setAttribute10(bj_user.getAttribute10());//放token
			session.setAttribute("user", insterUser);
			UsersGroup  usersGroup = usersGroupService.getUserGroupByUsersId(insterUser.getUserId());
			if(usersGroup!=null){
				session.setAttribute("usersGroup", usersGroup);
			}
			session.setAttribute("login_name", insterUser.getUserName());
			// 是否是分行标志
			session.setAttribute("branch_flag", "true");

			model.setViewName("/index");
			return model;
			/*logger.error("系统本地无此用户！");
			session.setAttribute("result", "系统本地无此用户！");
			String genSsoUrl = bjLoginError;
			model.addObject("genSsoUrl", genSsoUrl);
			model.setViewName("/loginError");
			return model;*/
		}

	}
	
	
	
	
	/*private String genSsoUrl(HttpServletRequest request) throws UnsupportedEncodingException {
		String domain = Util.getDomain(request);
		HttpSession session = request.getSession();
		// 鍒ゆ柇褰撳墠璇锋眰鐨剈rl
		String url = request.getRequestURI();
		if (!url.contains("login.jsp") && !(domain + "/").contains(url)) {
			session.setAttribute("retUrl", url);
		}
		//String redirect_uri = domain+ "/oamCallback";
		
		String redirect_uri = domain+ "/sys/users/bj_main.do";
		
		String action =  ParamUtil.getParamValue("msAction");
		
		if(null == action || action.trim().equals("")){
			action = "action=toOAuthLogin";
		}
		
		logger.info(">>redirect_uri==:"+redirect_uri);
		return OAuthClientConfig.getInstance().getAuthorizeUrl()
			//	+ "?response_type=code&client_id="
				+ "?"+action+"&client_id="		
				+ OAuthClientConfig.getInstance().getClientId()
				+ "&redirect_uri=" + URLEncoder.encode(redirect_uri,"utf-8");
	}*/
	
	/**定义类型：
	 * {
	"bimRequestId": "9e928d12ec8a4c1bb75283b8df71308d",
	"bimRemotePwd": "password",
	"bimRemoteUser": "BIMadmin",
}
	 * @return
	 * {
	"bimRequestId": "9e928d12ec8a4c1bb75283b8df71308d",
	"account": [{
		"multivalued": false,
		"name": "loginName",
		"required": true,
		"type": "String"
	},{
		"multivalued": false,
		"name": "loginName",
		"required": true,
		"type": "String"
	}
	"organization": [{
		"multivalued": false,
		"name": "orgName",
		"required": true,
		"type": "String"
	}, 
	 */
	@RequestMapping("SchemaService")
	public  void  SchemaService(@RequestBody String entity){
/***"bimRequestId": "9e928d12ec8a4c1bb75283b8df71308d",
	"bimRemotePwd": "password",
	"bimRemoteUser": "BIMadmin", */
		logger.info("entity=:"+entity);
		
		String deEntity="";
		try {
			deEntity = URLDecoder.decode(entity,"UTF-8");
		} catch (UnsupportedEncodingException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
		
		
		deEntity = deEntity.replace("=","").replace("[", "").replace("]","");
		
		logger.info("deEntity=:"+deEntity);
		
		
		   com.alibaba.fastjson.JSONObject json =  com.alibaba.fastjson.JSONObject.parseObject(deEntity);
	        String bimRequestId =  json.getString("bimRequestId");
	        String bimRemotePwd =  json.getString("bimRemotePwd");
	        String bimRemoteUser =  json.getString("bimRemoteUser");
		
		BjSchemaUsers aaa = usersService.SchemaService(bimRequestId,bimRemotePwd,bimRemoteUser);
		
		this.easyui_outJson(aaa);		
	}
	
	
	
	
	
	/**
	 * {
			"bimRequestId": "11928d12ec8a4c1bb75283b8df71308d",
			"bimRemoteUser": "BIMadmin",
		"bimRemotePwd": "password",
			"orgName": "集团信息中心",
		"dept_code": "001", 
		" orgId": "001001", 
		    ......
		}
		*
		*成功：
			{
				"bimRequestId": "11928d12ec8a4c1bb75283b8df71308d",
				"orgId": "0000011",
				"resultCode": "0",
				"message": "success"
			}
			失败：
			{
				"bimRequestId": "11928d12ec8a4c1bb75283b8df71308d",
				"resultCode": "500",
				"message": "报错信息自定义"
			}
	 * 应用系统的组织机构创建方法。
	 * 
	 * @return
	 */
	@RequestMapping("OrgCreateService")
	public  void  OrgCreateService(@RequestBody String entity){
		logger.info("entity=:"+entity);
		String deEntity="";
		try {
			deEntity = URLDecoder.decode(entity,"UTF-8");
		} catch (UnsupportedEncodingException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
		
		deEntity = deEntity.replace("=","").replace("[", "").replace("]","");
		
		logger.info("deEntity=:"+deEntity);

		 com.alibaba.fastjson.JSONObject json =  com.alibaba.fastjson.JSONObject.parseObject(deEntity);
	        String bimRequestId =  json.getString("bimRequestId");
	        String bimRemotePwd =  json.getString("bimRemotePwd");
	        String bimRemoteUser =  json.getString("bimRemoteUser");
	        
	        String orgName =  json.getString("orgName");
	        String dept_code =  json.getString("dept_code");
	        String orgId =  json.getString("orgId");
	        
	        String DESCRIPTION =  json.getString("DESCRIPTION");
	        String ATTRIBUTE1 =  json.getString("ATTRIBUTE1");
	        String ATTRIBUTE2 =  json.getString("ATTRIBUTE2");
	        String __NAME__ =  json.getString("__NAME__");
	        
	        Organization org = new Organization();
	        
	        org.setOrgName(orgName);
	        org.setDeptCode(dept_code);
	        org.setAttribute3(orgId);//组织机构ID
	      //  org.setOrgId(orgId);
	        org.setDescription(DESCRIPTION);
	        org.setAttribute1(ATTRIBUTE1);
	        org.setAttribute2(ATTRIBUTE2);
	        org.setAttribute4(__NAME__);
	        org.setCreationDate(new Date());
	        
	        Organization oo =   usersService.OrgCreateService(bimRequestId, bimRemotePwd, bimRemoteUser, org);
	        
	        
	        Map map = new HashMap<String,Object>();
		       if(null!=oo && "0".equals(oo.getResultCode())){
		    	   logger.info("创建组织机构成功！"+oo.getMessage());
		    	   map.put("bimRequestId", bimRequestId);
		    	   map.put("orgId", oo.getOrgId());
		    	   map.put("resultCode", "0");
		    	   map.put("message", oo.getMessage());
		    	  // {
				//		"bimRequestId": "11928d12ec8a4c1bb75283b8df71308d",
				//	"orgId": "0000011",
				//	"resultCode": "0",
				//	"message": "success"
				//	}
		    		logger.info("创建组织机构成功！：" +
		        			""+JSONObject.fromObject(map).toString());
		    	   this.easyui_outJson(map);	
		       }else{
		    	   logger.error("创建组织机构失败！"+oo.getMessage());
		    	  // "bimRequestId": "11928d12ec8a4c1bb75283b8df71308d",
				//	"resultCode": "500",
				//	"message": "报错信息自定义"
		    	   map.put("bimRequestId", bimRequestId);
		    	   map.put("resultCode", oo.getResultCode());
		    	   map.put("message", oo.getMessage());
		   		logger.info("创建组织机构失败！：" +
	        			""+JSONObject.fromObject(map).toString());
		    	   this.easyui_outJson(map);	
		       }
		       

	}
	
	
	/**
	 * 退出系统，清除session中用户信息，返回登陆页面
	 * @return
	 */
	@RequestMapping("bjLogout")
	public  void  bjLogout(){
			session.removeAttribute("user");
			session.removeAttribute("bjUser");
			String message="清除用户session成功！";
			
			Cookie cookie = new Cookie("history","");
			cookie.setMaxAge(0);
			cookie.setPath("/CookieDemo02");
			response.addCookie(cookie);
			

			this.easyui_outJsonByErrorMsg(message);			

	}
	
	
	
	/**
	 * 应用系统的账号创建方法。
	 * 	/*{
			"bimRequestId": "11928d12ec8a4c1bb75283b8df71308d",
			"bimRemoteUser": "BIMadmin",
			"bimRemotePwd": "password",
			"loginName": "zhangsan",
			"orgId": "D01-0110-0110654",
			"fullName": "张三",
		}*/
		
		/**
		 * 成功：
			{
				"bimRequestId": "11928d12ec8a4c1bb75283b8df71308d",
				"uid": "89746776",
				"resultCode": "0",
				"message": "success"
			}
			失败：
			{
				"bimRequestId": "11928d12ec8a4c1bb75283b8df71308d",
				"resultCode": "500",
				"message": "账号创建失败，报错信息自定义"
			}
		 *
	 * @return
	 */
	@RequestMapping("UserCreateService")
	public  void  UserCreateService(@RequestBody String entity){
		logger.info("entity=:"+entity);
		String deEntity="";
		try {
			deEntity = URLDecoder.decode(entity,"UTF-8");
		} catch (UnsupportedEncodingException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
		deEntity = deEntity.replace("=","").replace("[", "").replace("]","");
		logger.info("deEntity=:"+deEntity);
		 com.alibaba.fastjson.JSONObject json =  com.alibaba.fastjson.JSONObject.parseObject(deEntity);
	        String bimRequestId =  json.getString("bimRequestId");
	        String bimRemotePwd =  json.getString("bimRemotePwd");
	        String bimRemoteUser =  json.getString("bimRemoteUser");
	        String loginName =  json.getString("loginName");
	        String orgId =  json.getString("orgId");
	        String fullName =  json.getString("fullName");
	        String USER_PHONE =  json.getString("USER_PHONE");
	        String USER_EMAIL =  json.getString("USER_EMAIL");
	        String DESCRIPTION =  json.getString("DESCRIPTION");
	        String ATTRIBUTE1 =  json.getString("ATTRIBUTE1");
	        String ATTRIBUTE2 =  json.getString("ATTRIBUTE2");
	        Users user = new Users();
	        user.setUserLogin(loginName);
	        user.setUserPassword("1234567");
	        user.setUserName(fullName);
	        user.setStartDate(new Date());
	        user.setChangetemplate("N");
	        user.setCustomerName(orgId);
	        user.setUserEmail(USER_EMAIL);
	        user.setUserPhone(USER_PHONE);
	        user.setDescription(DESCRIPTION);
	        user.setAttribute1(ATTRIBUTE1);
	        user.setAttribute2(ATTRIBUTE2);
	       Users uu = usersService.UserCreateService(bimRequestId, bimRemotePwd, bimRemoteUser, user);
	       Map map = new HashMap<String,Object>();
	       if(null!=uu && "0".equals(uu.getResultCode())){
	    	   logger.info("创建用户成功！"+uu.getMessage());
	    	   map.put("bimRequestId", bimRequestId);
	    	   map.put("uid", uu.getUserId());
	    	   map.put("resultCode", "0");
	    	   map.put("message", uu.getMessage());
	    	   logger.info("创建用户成功！：" +JSONObject.fromObject(map).toString());
	    	   this.easyui_outJson(map);	
	       }else{
	    	  // "bimRequestId": "11928d12ec8a4c1bb75283b8df71308d",
			//	"resultCode": "500",
			//	"message": "账号创建失败，报错信息自定义"
	    	   logger.error("创建用户失败！"+uu.getMessage());
	    	   map.put("bimRequestId", bimRequestId);
	    	   map.put("resultCode", uu.getResultCode());
	    	   map.put("message", uu.getMessage());
	    	   logger.info("创建用户失败！：" +
	        			""+JSONObject.fromObject(map).toString());
	    	   this.easyui_outJson(map);	
	       }
	       
	}
	
	
	
	public static void main(String[] arg){
		
		String aa  = "/aaa/sdddddddddddddddddddf";
		System.out.println(aa.split("/")[1]);
		
		String entity="%5B%7B%22bimRequestId%22%3A%229e928d12ec8a4c1bb75283b8df71308d%22%2C%22bimRemotePwd%22%3A%22password%22%2C%22bimRemoteUser%22%3A%22bimRemoteUser%22%7D%5D";
		
		
		System.out.println("entity=:"+entity);
		
		try {
			String deEntity = URLDecoder.decode(entity,"UTF-8");
			System.out.println("deEntity=:"+deEntity);
			
			deEntity = deEntity.replace("=","").replace("[", "").replace("]","");
			 com.alibaba.fastjson.JSONObject json =  com.alibaba.fastjson.JSONObject.parseObject(deEntity);
			 
			 System.out.println("json=:"+json.toJSONString());
			
		} catch (UnsupportedEncodingException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
			
			
			
		
		//sendPost(String url, JSONArray jsona)
		StringBuffer apiURL = new StringBuffer();
		//apiURL.append("http://10.160.42.94:8080/idp/oauth2/getToken?client_id=DMS&");
    	//apiURL.append("client_secret=c3665b045de94e2bb6bf94385213d4ae&code=d4a2a19e7730001a8a8eff8f7b7a2fa6&grant_type=authorization_code");
		
		//apiURL.append("http://10.160.42.94:8080/idp/oauth2/getUserInfo?client_id=DMS&access_token=778b4bfc19c7ecb23e6473b427aa90c8");
		
		
    	//com.alibaba.fastjson.JSONObject json = WebservicePostUtil.sendWebService(apiURL.toString());
    	
    //	System.out.println("json.toString()=:"+json.toString());
		
    	
    	//System.out.println("errcode=:"+json.getString("errcode"));
    	
		UsersService UsersServiceImpl = new UsersServiceImpl();
		
	//	BjSchemaUsers aaa = UsersServiceImpl.SchemaService("1111","","");
	//	System.out.println(">>aaa==:"+aaa);
		
		
    //	UsersController.easyui_outJson(BjSchemaUsers);
    //	System.out.println();		
		
	}
	
	
	
	
	

	
	/**
	"bimRequestId": "22928d12ec8a4c1bb75283b8df71308d",
	"bimRemoteUser": "BIMadmin",
"bimRemotePwd": "password",
"bimUid": "89746776",
	"loginName": "lisi",
	"fullName": "李四",
	
	2)启用，禁用报文示例：
{
	"bimRequestId": "22928d12ec8a4c1bb75283b8df71308d",
	"bimRemoteUser": "BIMadmin",
"bimRemotePwd": "password",
"bimUid": "89746776",
	" __ENABLE__": false, 
}

__ENABLE__ ：账号状态属性, __ENABLE_:true启用,__ENABLE__：false 禁用。

成功：
{
	"bimRequestId": "22928d12ec8a4c1bb75283b8df71308d",
	"resultCode": "0",
	"message": "success"
}
失败：
{
	"bimRequestId": "11928d12ec8a4c1bb75283b8df71308d",
	"resultCode": "500",
	"message": "账号更新失败，报错信息自定义"
}
	 */
	@RequestMapping("UserUpdateService")
	public  void  UserUpdateService(@RequestBody String entity){
		logger.info("entity=:"+entity);
		String deEntity="";
		try {
			deEntity = URLDecoder.decode(entity,"UTF-8");
		} catch (UnsupportedEncodingException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
		deEntity = deEntity.replace("=","").replace("[", "").replace("]","");
		logger.info("deEntity=:"+deEntity);
		 com.alibaba.fastjson.JSONObject json =  com.alibaba.fastjson.JSONObject.parseObject(deEntity);
	        String bimRequestId =  json.getString("bimRequestId");
	        String bimRemotePwd =  json.getString("bimRemotePwd");
	        String bimRemoteUser =  json.getString("bimRemoteUser");
	        String bimUid =  json.getString("bimUid");
	        
	        Boolean __ENABLE__ = json.getBoolean("__ENABLE__");
	        
	        Users user = new Users();
	        user.setUserId(bimUid);
        	
	      //  status 0初始化，1开启，2关闭  __ENABLE__ ：账号状态属性, __ENABLE_:true启用,__ENABLE__：false 禁用。
	        if(null == __ENABLE__ ){//更新信息
	        	logger.info("更新状态为空！");
	        	 String loginName =  json.getString("loginName");
	 	        String orgId =  json.getString("orgId");
	 	        String fullName =  json.getString("fullName");
	 	        String USER_PHONE =  json.getString("USER_PHONE");
	 	        String USER_EMAIL =  json.getString("USER_EMAIL");
	 	        String DESCRIPTION =  json.getString("DESCRIPTION");
	 	        String ATTRIBUTE1 =  json.getString("ATTRIBUTE1");
	 	        String ATTRIBUTE2 =  json.getString("ATTRIBUTE2");
	 	        user.setUserLogin(loginName);
	 	        user.setUserPassword("1234567");
	 	        user.setUserName(fullName);
	 	        user.setStartDate(new Date());
	 	        user.setChangetemplate("N");
	 	        user.setCustomerName(orgId);
	 	        user.setUserEmail(USER_EMAIL);
	 	        user.setUserPhone(USER_PHONE);
	 	        user.setDescription(DESCRIPTION);
	 	        user.setAttribute1(ATTRIBUTE1);
	 	        user.setAttribute2(ATTRIBUTE2);
	        	
	        }else{//更新状态
	        	if(__ENABLE__){
	        		logger.info("更新状态启动！");
	        		
	        		user.setStatus("1");
	        	}else{
	        		logger.info("更新状态禁用！");
	        		user.setStatus("2");
	        	}
	        }
	       
	      //  __ENABLE__ ：账号状态属性, __ENABLE_:true启用,__ENABLE__：false 禁用。
	     
	       // status 0初始；1开启；2关闭
	     
	       Users uu = usersService.UserUpdateService(bimRequestId, bimRemotePwd, bimRemoteUser, user);
	       Map map = new HashMap<String,Object>();
	       if(null!=uu && "0".equals(uu.getResultCode())){
	    	   logger.info("更新用户成功！"+uu.getMessage());
	    	   map.put("bimRequestId", bimRequestId);
	    	   map.put("resultCode", "0");
	    	   map.put("message", uu.getMessage());
	    	   logger.info("更新用户成功！：" +JSONObject.fromObject(map).toString());
	    	   this.easyui_outJson(map);	
	       }else{
	    	  // "bimRequestId": "11928d12ec8a4c1bb75283b8df71308d",
			//	"resultCode": "500",
			//	"message": "账号创建失败，报错信息自定义"
	    	   logger.error("更新用户失败！"+uu.getMessage());
	    	   map.put("bimRequestId", bimRequestId);
	    	   map.put("resultCode", uu.getResultCode());
	    	   map.put("message", uu.getMessage());
	    	   logger.info("更新用户失败！：" +
	        			""+JSONObject.fromObject(map).toString());
	    	   this.easyui_outJson(map);	
	       }
	       
	}
	
	/**
	UserDeleteService
{
	"bimRequestId": "33928d12ec8a4c1bb75283b8df71308d",
	"bimRemoteUser": "BIMadmin",
"bimRemotePwd": "password",
"bimUid": "89746776", 
}
成功：
{
	"bimRequestId": "33928d12ec8a4c1bb75283b8df71308d",
	"resultCode": "0",
	"message": "success"
}
失败：
{
	"bimRequestId": "11928d12ec8a4c1bb75283b8df71308d",
	"resultCode": "500",
	"message": "账号删除失败，报错信息自定义"
}
	 */
	@RequestMapping("UserDeleteService")
	public  void  UserDeleteService(@RequestBody String entity){
		logger.info("entity=:"+entity);
		String deEntity="";
		try {
			deEntity = URLDecoder.decode(entity,"UTF-8");
		} catch (UnsupportedEncodingException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
		deEntity = deEntity.replace("=","").replace("[", "").replace("]","");
		logger.info("deEntity=:"+deEntity);
		 com.alibaba.fastjson.JSONObject json =  com.alibaba.fastjson.JSONObject.parseObject(deEntity);
	        String bimRequestId =  json.getString("bimRequestId");
	        String bimRemotePwd =  json.getString("bimRemotePwd");
	        String bimRemoteUser =  json.getString("bimRemoteUser");
	        String bimUid =  json.getString("bimUid");
	      //  __ENABLE__ ：账号状态属性, __ENABLE_:true启用,__ENABLE__：false 禁用。
	        
	        Users user = new Users();
	       // status 0初始；1开启；2关闭
	        user.setUserId(bimUid);
	       Users uu = usersService.UserDeleteService(bimRequestId, bimRemotePwd, bimRemoteUser, user);
	       Map map = new HashMap<String,Object>();
	       if(null!=uu && "0".equals(uu.getResultCode())){
	    	   logger.info("删除用户成功！"+uu.getMessage());
	    	   map.put("bimRequestId", bimRequestId);
	    	   map.put("resultCode", "0");
	    	   map.put("message", uu.getMessage());
	    	   logger.info("删除用户成功！：" +JSONObject.fromObject(map).toString());
	    	   this.easyui_outJson(map);	
	       }else{
	    	  // "bimRequestId": "11928d12ec8a4c1bb75283b8df71308d",
			//	"resultCode": "500",
			//	"message": "账号创建失败，报错信息自定义"
	    	   logger.error("删除用户失败！"+uu.getMessage());
	    	   map.put("bimRequestId", bimRequestId);
	    	   map.put("resultCode", uu.getResultCode());
	    	   map.put("message", uu.getMessage());
	    	   logger.info("删除用户失败！：" +
	        			""+JSONObject.fromObject(map).toString());
	    	   this.easyui_outJson(map);	
	       }
	       
	}
	
	/**
	 * {
	"bimRequestId": "65428d12ec8a4c1bb75283b8df71308d",
	"bimRemotePwd": "password",
"bimRemoteUser": "BIMadmin", 
}

成功：
{
	"resultCode": "0",
	"message": "success",
	"userIdList": ["ID00001", "ID00002", "ID00003"],
	"bimRequestId": "47f591ceca2c410a9fe092af05987f40"
}
失败：
{
	"bimRequestId": "11928d12ec8a4c1bb75283b8df71308d",
	"resultCode": "500",
	"message": "账号删除失败，报错信息自定义"
}
	 * @param entity
	 */
	@RequestMapping("QueryAllUserIdsService")
	public  void  QueryAllUserIdsService(@RequestBody String entity){
		logger.info("entity=:"+entity);
		String deEntity="";
		try {
			deEntity = URLDecoder.decode(entity,"UTF-8");
		} catch (UnsupportedEncodingException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
		deEntity = deEntity.replace("=","").replace("[", "").replace("]","");
		logger.info("deEntity=:"+deEntity);
		 com.alibaba.fastjson.JSONObject json =  com.alibaba.fastjson.JSONObject.parseObject(deEntity);
	        String bimRequestId =  json.getString("bimRequestId");
	        String bimRemotePwd =  json.getString("bimRemotePwd");
	        String bimRemoteUser =  json.getString("bimRemoteUser");
	      //  __ENABLE__ ：账号状态属性, __ENABLE_:true启用,__ENABLE__：false 禁用。
	        
	        Users user = new Users();
	       // status 0初始；1开启；2关闭
	       Users uu = usersService.UserSelectAllService(bimRequestId, bimRemotePwd, bimRemoteUser, user);
	       //"userIdList": ["ID00001", "ID00002", "ID00003"],
	       Map map = new HashMap<String,Object>();
	       if(null!=uu && "0".equals(uu.getResultCode())){
	    	   logger.info("查询所有用户成功！"+uu.getMessage());
	    	   map.put("bimRequestId", bimRequestId);
	    	   map.put("resultCode", "0");
	    	   map.put("userIdList", uu.getUserIdss());
	    	   map.put("message", uu.getMessage());
	    	   logger.info("查询所有用户成功！：" +JSONObject.fromObject(map).toString());
	    	   this.easyui_outJson(map);	
	       }else{
	    	  // "bimRequestId": "11928d12ec8a4c1bb75283b8df71308d",
			//	"resultCode": "500",
			//	"message": "账号创建失败，报错信息自定义"
	    	   logger.error("查询所有用户失败！"+uu.getMessage());
	    	   map.put("bimRequestId", bimRequestId);
	    	   map.put("resultCode", uu.getResultCode());
	    	   map.put("message", uu.getMessage());
	    	   logger.info("查询所有用户失败！：" +
	        			""+JSONObject.fromObject(map).toString());
	    	   this.easyui_outJson(map);	
	       }
	}
	
	@RequestMapping("QueryUserByIdService")
	public  void  QueryUserByIdService(@RequestBody String entity){
		logger.info("entity=:"+entity);
		String deEntity="";
		try {
			deEntity = URLDecoder.decode(entity,"UTF-8");
		} catch (UnsupportedEncodingException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
		deEntity = deEntity.replace("=","").replace("[", "").replace("]","");
		logger.info("deEntity=:"+deEntity);
		 com.alibaba.fastjson.JSONObject json =  com.alibaba.fastjson.JSONObject.parseObject(deEntity);
	        String bimRequestId =  json.getString("bimRequestId");
	        String bimRemotePwd =  json.getString("bimRemotePwd");
	        String bimRemoteUser =  json.getString("bimRemoteUser");
	        String bimUid =  json.getString("bimUid");
	      //  __ENABLE__ ：账号状态属性, __ENABLE_:true启用,__ENABLE__：false 禁用。
	        
	        Users user = new Users();
	        user.setUserId(bimUid);
	       // status 0初始；1开启；2关闭
	       Users uu = usersService.UserSelectByIdService(bimRequestId, bimRemotePwd, bimRemoteUser, user);
	       //"userIdList": ["ID00001", "ID00002", "ID00003"],
	       Map map = new HashMap<String,Object>();
	       if(null!=uu && "0".equals(uu.getResultCode())){
	    	   logger.info("查询用户成功！"+uu.getMessage());
	    	   map.put("bimRequestId", bimRequestId);
	    	   map.put("resultCode", "0");
	    	   map.put("account", uu.getAccount());
	    	   map.put("message", uu.getMessage());
	    	   logger.info("查询用户成功！：" +JSONObject.fromObject(map).toString());
	    	   this.easyui_outJson(map);	
	       }else{
	    	  // "bimRequestId": "11928d12ec8a4c1bb75283b8df71308d",
			//	"resultCode": "500",
			//	"message": "账号创建失败，报错信息自定义"
	    	   logger.error("查询用户失败！"+uu.getMessage());
	    	   map.put("bimRequestId", bimRequestId);
	    	   map.put("resultCode", uu.getResultCode());
	    	   map.put("message", uu.getMessage());
	    	   logger.info("查询用户失败！：" +
	        			""+JSONObject.fromObject(map).toString());
	    	   this.easyui_outJson(map);	
	       }
	}
	
	/**
	 * 五。。编辑组织机构
OrgUpdateService

{
"bimRequestId": "22928d12ec8a4c1bb75283b8df71308d",
"bimRemoteUser": "BIMadmin",
"bimRemotePwd": "password",
"bimOrgId": "0000011",
"orgName": "集团信息中心-改",
"dept_code": "000002", 
......
}
2)启用，禁用报文示例：
{
"__ENABLE__":false,
"bimOrgId":"001012010001",
"bimRemotePwd":"abcd1234",
"bimRemoteUser":"sdicoa",
"bimRequestId":"9ce945f1a713476bacb75f015f4fafa9",
"signature":"fc6ad6a5948886586357cef025220825"
}

成功:
{
"bimRequestId": "22928d12ec8a4c1bb75283b8df71308d",
"resultCode": "0",
"message": "success"
}
失败：
{
"bimRequestId": "11928d12ec8a4c1bb75283b8df71308d",
"resultCode": "500",
"message": "报错信息自定义"
}

	 * @param entity
	 */
	
	@RequestMapping("OrgUpdateService")
	public  void  OrgUpdateService(@RequestBody String entity){
		logger.info("entity=:"+entity);
		String deEntity="";
		try {
			deEntity = URLDecoder.decode(entity,"UTF-8");
		} catch (UnsupportedEncodingException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
		deEntity = deEntity.replace("=","").replace("[", "").replace("]","");
		logger.info("deEntity=:"+deEntity);
		 com.alibaba.fastjson.JSONObject json =  com.alibaba.fastjson.JSONObject.parseObject(deEntity);
	        String bimRequestId =  json.getString("bimRequestId");
	        String bimRemotePwd =  json.getString("bimRemotePwd");
	        String bimRemoteUser =  json.getString("bimRemoteUser");
	        String bimOrgId =  json.getString("bimOrgId");
	        
	        Boolean __ENABLE__ = json.getBoolean("__ENABLE__");
	        
	        Organization org = new Organization();
	        org.setOrgId(bimOrgId);
        	
	      //  status 0初始化，1开启，2关闭  __ENABLE__ ：账号状态属性, __ENABLE_:true启用,__ENABLE__：false 禁用。
	        if(null == __ENABLE__ ){//更新信息
	        	logger.info("更新组织机构状态为空！");
	        	
	        	 String orgName =  json.getString("orgName");
	 	        String dept_code =  json.getString("dept_code");
	 	        String DESCRIPTION =  json.getString("DESCRIPTION");
	 	        String ATTRIBUTE1 =  json.getString("ATTRIBUTE1");
	 	        String ATTRIBUTE2 =  json.getString("ATTRIBUTE2");
	 	        org.setOrgName(orgName);
	 	        org.setDeptCode(dept_code);
	 	        org.setDescription(DESCRIPTION);
	 	        org.setAttribute1(ATTRIBUTE1);
	 	        org.setAttribute2(ATTRIBUTE2);
	 	        org.setLastUpdateDate(new Date());
	        	
	        }else{//更新状态
	        	String signature =  json.getString("signature");
	        	logger.info("signature=:"+signature);
	        	if(__ENABLE__){
	        		
	        		logger.info("更新组织机构状态启动！");
	        		
	        		org.setStatus("1");
	        	}else{
	        		logger.info("更新组织机构状态禁用！");
	        		org.setStatus("2");
	        	}
	        }
	       
	      //  __ENABLE__ ：账号状态属性, __ENABLE_:true启用,__ENABLE__：false 禁用。
	     
	       // status 0初始；1开启；2关闭
	     
	       Organization oo = orgService.OrgUpdateService(bimRequestId, bimRemotePwd, bimRemoteUser, org);
	       Map map = new HashMap<String,Object>();
	       if(null!=oo && "0".equals(oo.getResultCode())){
	    	   logger.info("更新组织机构成功！"+oo.getMessage());
	    	   map.put("bimRequestId", bimRequestId);
	    	   map.put("resultCode", "0");
	    	   map.put("message", oo.getMessage());
	    	   logger.info("更新组织机构成功！：" +JSONObject.fromObject(map).toString());
	    	   this.easyui_outJson(map);	
	       }else{
	    	  // "bimRequestId": "11928d12ec8a4c1bb75283b8df71308d",
			//	"resultCode": "500",
			//	"message": "账号创建失败，报错信息自定义"
	    	   logger.error("更新组织机构失败！"+oo.getMessage());
	    	   map.put("bimRequestId", bimRequestId);
	    	   map.put("resultCode", oo.getResultCode());
	    	   map.put("message", oo.getMessage());
	    	   logger.info("更新组织机构失败！：" +
	        			""+JSONObject.fromObject(map).toString());
	    	   this.easyui_outJson(map);	
	       }
	       
	}
	
	/**
	OrgDeleteService
{
"bimRequestId": "33928d12ec8a4c1bb75283b8df71308d",
"bimRemoteUser": "BIMadmin",
"bimRemotePwd": "password",
"bimOrgId ": "000011", 
}

成功:
{
"bimRequestId": "33928d12ec8a4c1bb75283b8df71308d",
"resultCode": "0",
"message": "success"
}
失败：
{	"bimRequestId": "11928d12ec8a4c1bb75283b8df71308d",
"resultCode": "500",
"message": "报错信息自定义"
}
	 */
	@RequestMapping("OrgDeleteService")
	public  void  OrgDeleteService(@RequestBody String entity){
		logger.info("entity=:"+entity);
		String deEntity="";
		try {
			deEntity = URLDecoder.decode(entity,"UTF-8");
		} catch (UnsupportedEncodingException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
		deEntity = deEntity.replace("=","").replace("[", "").replace("]","");
		logger.info("deEntity=:"+deEntity);
		 com.alibaba.fastjson.JSONObject json =  com.alibaba.fastjson.JSONObject.parseObject(deEntity);
	        String bimRequestId =  json.getString("bimRequestId");
	        String bimRemotePwd =  json.getString("bimRemotePwd");
	        String bimRemoteUser =  json.getString("bimRemoteUser");
	        String bimOrgId =  json.getString("bimOrgId");
	      //  __ENABLE__ ：账号状态属性, __ENABLE_:true启用,__ENABLE__：false 禁用。
	        
	        Organization org = new Organization();
	       // status 0初始；1开启；2关闭
	        org.setOrgId(bimOrgId);
	        Organization oo = orgService.OrgDeleteService(bimRequestId, bimRemotePwd, bimRemoteUser, org);
	       Map map = new HashMap<String,Object>();
	       if(null!=oo && "0".equals(oo.getResultCode())){
	    	   logger.info("删除组织机构成功！"+oo.getMessage());
	    	   map.put("bimRequestId", bimRequestId);
	    	   map.put("resultCode", "0");
	    	   map.put("message", oo.getMessage());
	    	   logger.info("删除组织机构成功！：" +JSONObject.fromObject(map).toString());
	    	   this.easyui_outJson(map);	
	       }else{
	    	  // "bimRequestId": "11928d12ec8a4c1bb75283b8df71308d",
			//	"resultCode": "500",
			//	"message": "账号创建失败，报错信息自定义"
	    	   logger.error("删除组织机构失败！"+oo.getMessage());
	    	   map.put("bimRequestId", bimRequestId);
	    	   map.put("resultCode", oo.getResultCode());
	    	   map.put("message", oo.getMessage());
	    	   logger.info("删除组织机构失败！：" +
	        			""+JSONObject.fromObject(map).toString());
	    	   this.easyui_outJson(map);	
	       }
	       
	}
	
	/**
	 七。。查询所有的组织机构
QueryAllOrgIdsService

{
"bimRequestId": "65428d12ec8a4c1bb75283b8df71308d",
"bimRemotePwd": "password",
"bimRemoteUser": "BIMadmin", 
}

成功：
{
"resultCode": "0",
"message": "success",
"orgIdList": ["0000011", "0000012", "0000013"],
"bimRequestId": "47f591ceca2c410a9fe092af05987f40"
}
失败：
{
"bimRequestId": "11928d12ec8a4c1bb75283b8df71308d",
"resultCode": "500",
"message": "报错信息自定义"
}
	 */
	@RequestMapping("QueryAllOrgIdsService")
	public  void  QueryAllOrgIdsService(@RequestBody String entity){
		logger.info("entity=:"+entity);
		String deEntity="";
		try {
			deEntity = URLDecoder.decode(entity,"UTF-8");
		} catch (UnsupportedEncodingException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
		deEntity = deEntity.replace("=","").replace("[", "").replace("]","");
		logger.info("deEntity=:"+deEntity);
		 com.alibaba.fastjson.JSONObject json =  com.alibaba.fastjson.JSONObject.parseObject(deEntity);
	        String bimRequestId =  json.getString("bimRequestId");
	        String bimRemotePwd =  json.getString("bimRemotePwd");
	        String bimRemoteUser =  json.getString("bimRemoteUser");
	      //  __ENABLE__ ：账号状态属性, __ENABLE_:true启用,__ENABLE__：false 禁用。
	        
	        Organization org = new Organization();
	       // status 0初始；1开启；2关闭
	        Organization oo = orgService.OrgSelectAllService(bimRequestId, bimRemotePwd, bimRemoteUser, org);
	       //"userIdList": ["ID00001", "ID00002", "ID00003"],
	       Map map = new HashMap<String,Object>();
	       if(null!=oo && "0".equals(oo.getResultCode())){
	    	   logger.info("查询所有组织机构成功！"+oo.getMessage());
	    	   map.put("bimRequestId", bimRequestId);
	    	   map.put("resultCode", "0");
	    	   map.put("orgIdList", oo.getOrgIdss());
	    	   map.put("message", oo.getMessage());
	    	   logger.info("查询所有组织机构成功！：" +JSONObject.fromObject(map).toString());
	    	   this.easyui_outJson(map);	
	       }else{
	    	  // "bimRequestId": "11928d12ec8a4c1bb75283b8df71308d",
			//	"resultCode": "500",
			//	"message": "账号创建失败，报错信息自定义"
	    	   logger.error("查询所有组织机构失败！"+oo.getMessage());
	    	   map.put("bimRequestId", bimRequestId);
	    	   map.put("resultCode", oo.getResultCode());
	    	   map.put("message", oo.getMessage());
	    	   logger.info("查询所有组织机构失败！：" +
	        			""+JSONObject.fromObject(map).toString());
	    	   this.easyui_outJson(map);	
	       }
	}
	
	
	
	/*QueryOrgByIdService
	{
		"bimRequestId": "55528d12ec8a4c1bb75283b8df71308d",
		"bimRemoteUser": "BIMadmin",
	"bimRemotePwd": "password",
	"bimOrgId": "000012", 
	}

	成功：
	{
		"organization": {
			"orgName": "信息中心应用处",
			"dept_code": "000001",
			"orgId": "000012"
			
			
			"DESCRIPTION": "DESCRIPTION","ATTRIBUTE1": 
"ATTRIBUTE1","ATTRIBUTE2": "ATTRIBUTE2"
			
		},
	"resultCode": "0",
		"message": "success",
		"bimRequestId": "55528d12ec8a4c1bb75283b8df71308d "
	}
	失败：
	{
		"bimRequestId": "11928d12ec8a4c1bb75283b8df71308d",
		"resultCode": "500",
		"message": "报错信息自定义"
	}*/
	@RequestMapping("QueryOrgByIdService")
	public  void  QueryOrgByIdService(@RequestBody String entity){
		logger.info("entity=:"+entity);
		String deEntity="";
		try {
			deEntity = URLDecoder.decode(entity,"UTF-8");
		} catch (UnsupportedEncodingException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
		deEntity = deEntity.replace("=","").replace("[", "").replace("]","");
		logger.info("deEntity=:"+deEntity);
		 com.alibaba.fastjson.JSONObject json =  com.alibaba.fastjson.JSONObject.parseObject(deEntity);
	        String bimRequestId =  json.getString("bimRequestId");
	        String bimRemotePwd =  json.getString("bimRemotePwd");
	        String bimRemoteUser =  json.getString("bimRemoteUser");
	        String bimOrgId =  json.getString("bimOrgId");
	      //  __ENABLE__ ：账号状态属性, __ENABLE_:true启用,__ENABLE__：false 禁用。
	        Organization org = new Organization();
	        org.setOrgId(bimOrgId);
	       // status 0初始；1开启；2关闭
	       Organization oo = orgService.OrgSelectByIdService(bimRequestId, bimRemotePwd, bimRemoteUser, org);
	       Map map = new HashMap<String,Object>();
	       if(null!=oo && "0".equals(oo.getResultCode())){
	    	   logger.info("查询组织机构成功！"+oo.getMessage());
	    	   map.put("bimRequestId", bimRequestId);
	    	   map.put("resultCode", "0");
	    	   map.put("organization", oo.getOrganization_bj());
	    	   map.put("message", oo.getMessage());
	    	   logger.info("查询组织机构成功！：" +JSONObject.fromObject(map).toString());
	    	   this.easyui_outJson(map);	
	       }else{
	    	   logger.error("查询组织机构失败！"+oo.getMessage());
	    	   map.put("bimRequestId", bimRequestId);
	    	   map.put("resultCode", oo.getResultCode());
	    	   map.put("message", oo.getMessage());
	    	   logger.info("查询组织机构失败！：" +
	        			""+JSONObject.fromObject(map).toString());
	    	   this.easyui_outJson(map);	
	       }
	}

	/**
	 * 总行发送所有用户
	 */
	@RequestMapping("/send")
	public void sendUsersList(@RequestParam("url")String url, @RequestParam("name")String name){
		logger.info("进入controller。。。。。。。。。。。。。。。。。。。。");
		String createdBy = (((Users)session.getAttribute("user")).getUserId());

		String result = usersService.sendUsersList(name, url,null, createdBy, true);

		this.easyui_outJsonByMsg(result);
	}

	/**
	 * 总行发送单个用户
	 */
	@RequestMapping("/send/info")
	public void sendUsersInfo(@RequestParam("userId")String userId){
		String createdBy = (((Users)session.getAttribute("user")).getUserId());
		String result = usersService.sendUsersList(null, null, userId, createdBy, false);

		this.easyui_outJsonByMsg(result);
	}

	/**
	 * 分行增加用户表
 	*/

	@RequestMapping(value = "/accept", produces = MediaType.APPLICATION_JSON_VALUE, method = RequestMethod.POST)
	public void AcceptList() throws IOException {
		logger.info("后台接收");
		String message = null;
		try {

			InputStreamReader reader = new InputStreamReader(request.getInputStream(), "UTF-8");
			BufferedReader br = new BufferedReader(reader);
			String line = null;
			StringBuilder stringBuilder = new StringBuilder();
			while ((line = br.readLine()) != null) {
				stringBuilder.append(line);
			}
			String result = stringBuilder.toString();
			logger.info("接收的json" + result);
			com.alibaba.fastjson.JSONObject object = com.alibaba.fastjson.JSONObject.parseObject(result);
			String list = object.getString("users");
			logger.info("接收的users" + list);
			String organizationsList = object.getString("organizations");
			logger.info("接收的organizations" + organizationsList);
			JSONArray jsonArray = JSON.parseArray(list);
			JSONArray orgJsonArray = JSON.parseArray(organizationsList);
			List<Users> usersList = new ArrayList<>();
			List<Organization> organizationList = new ArrayList<>();
			for (int i = 0; i < jsonArray.size(); i++) {
				com.alibaba.fastjson.JSONObject jsonObject = jsonArray.getJSONObject(i);
				Users users = new Users();
				// UserGroupRelational userGroupRelational = new UserGroupRelational();
				String userId = jsonObject.getString("userId");
				String userLogin = jsonObject.getString("userLogin");
				String userPassword = jsonObject.getString("userPassword");
				String userName = jsonObject.getString("userName");
				String userEmail = jsonObject.getString("userEmail");
				String userPhone = jsonObject.getString("userPhone");
				Date startDate = jsonObject.getDate("startDate");
				Date endDate = jsonObject.getDate("endDate");
				String customerName = jsonObject.getString("customerName");
				String ipAddress = jsonObject.getString("ipAddress");
				String description = jsonObject.getString("description");
				String status = jsonObject.getString("status");
				String createdBy = jsonObject.getString("createdBy");
				String changetemplate = jsonObject.getString("changetemplate");
				String attribute1 = jsonObject.getString("attribute1");
				String attribute2 = jsonObject.getString("attribute2");
				String attribute3 = jsonObject.getString("attribute3");
				String attribute4 = jsonObject.getString("attribute4");
				String attribute5 = jsonObject.getString("attribute5");
				String attribute6 = jsonObject.getString("attribute6");
				String attribute7 = jsonObject.getString("attribute7");
				String attribute8 = jsonObject.getString("attribute8");
				String attribute9 = jsonObject.getString("attribute9");
				String attribute10 = jsonObject.getString("attribute10");
				users.setUserId(userId);
				users.setUserLogin(userLogin);
				users.setUserPassword(userPassword);
				users.setUserName(userName);
				users.setUserEmail(userEmail);
				users.setUserPhone(userPhone);
				users.setStartDate(startDate);
				users.setEndDate(endDate);
				users.setCustomerName(customerName);
				users.setIpAddress(ipAddress);
				users.setDescription(description);
				users.setStatus(status);
				users.setChangetemplate(changetemplate);
				users.setCreatedBy(createdBy);
				users.setAttribute1(attribute1);
				users.setAttribute2(attribute2);
				users.setAttribute3(attribute3);
				users.setAttribute4(attribute4);
				users.setAttribute5(attribute5);
				users.setAttribute6(attribute6);
				users.setAttribute7(attribute7);
				users.setAttribute8(attribute8);
				users.setAttribute9(attribute9);
				users.setAttribute10(attribute10);
				usersList.add(users);
			}
			for (int i = 0; i < orgJsonArray.size(); i++) {
				com.alibaba.fastjson.JSONObject jsonObject = orgJsonArray.getJSONObject(i);
				Organization org = new Organization();
				org.setOrgId(jsonObject.getString("orgId"));
				org.setOrgName(jsonObject.getString("orgName"));
				org.setDeptCode(jsonObject.getString("deptCode"));
				org.setCreatedBy(jsonObject.getString("createdBy"));
				org.setLastUpdatedBy(jsonObject.getString("lastUpdatedBy"));
				org.setStatus(jsonObject.getString("status"));
				org.setDescription(jsonObject.getString("description"));
				org.setAttribute1(jsonObject.getString("attribute1"));
				org.setAttribute2(jsonObject.getString("attribute2"));
				org.setAttribute3(jsonObject.getString("attribute3"));
				org.setAttribute4(jsonObject.getString("attribute4"));
				org.setAttribute5(jsonObject.getString("attribute5"));
				org.setAttribute6(jsonObject.getString("attribute6"));
				org.setAttribute7(jsonObject.getString("attribute7"));
				org.setAttribute8(jsonObject.getString("attribute8"));
				org.setAttribute9(jsonObject.getString("attribute9"));
				org.setAttribute10(jsonObject.getString("attribute110"));
				organizationList.add(org);
			}
			int isExit = usersService.AcceptList(usersList);
			int isExit2 = orgService.AcceptList(organizationList);
			message = "同步用户成功";
			this.easyui_outJsonByMsg(message);

		} catch (Exception e) {
			e.printStackTrace();
			this.outJsonByErrorMsg(null,e,e.getMessage());
		}
	}

}
