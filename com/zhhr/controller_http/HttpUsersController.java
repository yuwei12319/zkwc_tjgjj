package com.zhhr.controller_http;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import javax.annotation.Resource;
import javax.imageio.ImageIO;
import javax.servlet.http.HttpSession;

import net.sf.json.JSONObject;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.ModelAndView;

import com.github.pagehelper.PageInfo;
import com.zhhr.controller.BaseController;
import com.zhhr.entity.Users;
import com.zhhr.entity.UsersGroup;
import com.zhhr.service.UsersGroupService;
import com.zhhr.service.UsersService;
import com.zhhr.util.LoginSecurityValiUtil;
import com.zhhr.vo.UserAndGroup;
@Controller 
@RequestMapping("/controller_http/sys/users")

/**
 * 用户登陆，增删改查控制层类
 */
public class HttpUsersController extends BaseController {

	
	
	private static final long serialVersionUID = -8440474744186861726L;
	@Resource
	private UsersService usersService;
	@Resource
	private UsersGroupService usersGroupService;
	
	private static org.apache.log4j.Logger logger = org.apache.log4j.Logger.getLogger(HttpUsersController.class);  
	
	/**
	 * 用户登录检测
	 * @param name
	 * @param pwd
	 * @return
	 * @throws IOException
	 */
	@RequestMapping("/login")
	public ModelAndView getUser(@RequestParam("login_name" ) String name,@RequestParam("pwd") String pwd,String vcode ) throws IOException{
		ModelAndView model = new ModelAndView();
		
		
		String verifyIpAddress = usersService.verifyIpAddress();
		
		logger.info("verifyIpAddress==:"+verifyIpAddress);
		
		if("N".equals(verifyIpAddress)){
			
			model.addObject("errorVcode", " 检验失败: 超过试用期！");
			model.setViewName("/login");
			return model;
		}
		
		if(null==session||null==session.getAttribute("vcode")){
			model.setViewName("/login");
			return model;
		}else{
			if("".equals(vcode)||vcode==null||!session.getAttribute("vcode").toString().equalsIgnoreCase(vcode)){
				
				model.addObject("errorVcode", "验证码错误");
				
				model.setViewName("/login");
				return model;
			}
			Users user = usersService.selectAuthority(name, pwd);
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

				
				usersService.addLoginRecord(user);
				session.setAttribute("user", user);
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
				model.setViewName("/index");
				return model;
			}else{
				model.addObject("errorVcode", "用户名或者密码不存在");
				model.setViewName("/login");
				return model;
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
			int isExit = usersService.insertSelective(user,userGroupName);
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
		
		int count = usersService.updateByPrimaryKeySelective(user,userGroupName);
		String message="";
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
	 * @param enforcePrimaryGroup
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
			// TODO Auto-generated method stub
			this.easyui_outJson(users);
		}
	
}
