package com.zhhr.controller.safe;

import javax.annotation.Resource;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;

import com.zhhr.controller.BaseController;
import com.zhhr.entity.LoginSaveChange;
import com.zhhr.entity.Users;
import com.zhhr.service.LoginSaveChangeService;


@Controller
@RequestMapping("/safe/change")
public class LoginSaveChangeController extends BaseController {

	

	/**
	 * 
	 */
	private static final long serialVersionUID = -4916680445362471201L;
	@Resource
	private LoginSaveChangeService loginSaveChangeService;
	
	
	/**
	 * 当添加用户成功后 将新添加的用户放入 请安全验证表
	 * 
	 */
	@RequestMapping("/addChangeUser")
	public void addUser(LoginSaveChange record){
		
		String message="";
		try{
			int isExit = loginSaveChangeService.insertSelective(record);
			if(isExit==-1){
				message ="用户名称已经存在，请重新输入。";
			}else{
				message="新增用户成功";
			}
			
		}catch(Exception e ){
			e.printStackTrace();
			message="新增用户失败";
		
		}
		
			
	}
	
}
