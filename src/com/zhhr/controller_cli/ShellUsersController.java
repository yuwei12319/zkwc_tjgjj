package com.zhhr.controller_cli;

import java.util.HashMap;
import java.util.Map;

import org.springframework.web.bind.annotation.RequestMapping;

import com.zhhr.controller.BaseController;
import com.zhhr.entity.Users;
import com.zhhr.service_cli.ShellUsersService;
import com.zhhr.service_cli.imp.ShellUsersServiceImpl;
import com.zhhr.util.PropertyUtils;
import com.zhhr.vo.RetMessage;
@RequestMapping("/sys/users")

/**
 * 用户登陆，增删改查控制层类
 */
public class ShellUsersController extends BaseController {

	
	
	private static final long serialVersionUID = -8440474744186861726L;

	
	private static org.apache.log4j.Logger logger = org.apache.log4j.Logger.getLogger(ShellUsersController.class);  
	

	
	
	
	public Users login(){
		
	  Map<String,String> resultMap = new HashMap<String,String>();
		  
		  String[] properyies = {"./properties/UserInfo.properties","username","password"};
		  //String[] properyies = {"D:/yuw_work/Workspaces3/hdm_20170321/WebRoot/WEB-INF/classes/properties/UserInfo.properties","username","password"};
		  try {
			  PropertyUtils propertyUtils = new PropertyUtils();
			  
			  resultMap =	propertyUtils.readResults(properyies);
		} catch (Exception e) {
			// TODO Auto-generated catch block
			logger.error("读取配置文件异常!!"+e.getMessage());
			System.out.println("读取配置文件异常!!"+e.getMessage());
			e.printStackTrace();
			return null;
		}
		
		  ShellUsersService usersService =  new ShellUsersServiceImpl();
			
		  //String[] properyies = {"D:\\yuw_work\\Workspaces3\\CLI10\\src\\properties\\UserInfo.properties",
	  		//"D:\\yuw_work\\Workspaces3\\CLI10\\src\\properties\\scanInfo. properties"};
		  
		  String username = resultMap.get("username");
		  
		  if(null == username || "".equals(username.trim())){
			  System.out.println("用户登陆名称为空!UserInfo.properties  username为空! ");  
			  logger.error("用户登陆名称为空!UserInfo.properties  username为空! ");
			  return null;
		  }
		 
		  String password = resultMap.get("password");
		  
		  if(null == password || "".equals(password.trim())){
			  System.out.println("用户登陆密码为空!UserInfo.properties  password为空! ");  
			  logger.error("用户登陆密码为空!UserInfo.properties  password为空! ");
			  return null;
		  }
		  
		 RetMessage retMessage =  usersService.verifyUsers(username,password);
		 
			Users user = null;
		 
		 if(null==retMessage){
			 System.out.println("登陆失败");
			 logger.error("登陆失败");
			 return null;
		 }else{
			 String retCode = retMessage.getRetCode();
			 String retMessages = retMessage.getRetMessage();
			 
			 if(!retCode.equals("0000")){
				 logger.error("登陆失败:"+retMessages);
				 System.out.println("登陆失败:"+retMessages);
				 return null;
			 }else{
				 user = retMessage.getUsers();
				 System.out.println("登陆成功:"+retMessages);
				 logger.info("登陆成功:"+retMessages);
			 }
			 
		 }
		 
		return user;
	}
	
	
	public static void main(String[] arg){
		
		  
		ShellUsersController UsersController= new ShellUsersController();
		UsersController.login();
	}
	
}
