package com.zhhr.controller.sys;



import javax.annotation.Resource;

import net.sf.json.JSONObject;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;


import com.zhhr.controller.BaseController;
import com.zhhr.entity.DesensitizeTask;
import com.zhhr.entity.Users;
import com.zhhr.entity.UsersGroup;
import com.zhhr.service.ApplySourceUserService;
import com.zhhr.service.DesensitizeTaskService;

@Controller
@RequestMapping("/sys/applySourceUser")
public class ApplySourceUserController extends BaseController {
	/**
	 * 
	 */
	private static final long serialVersionUID = 1L;


	@Resource
	private ApplySourceUserService applySourceUserService;
	
	
	@Resource
	private DesensitizeTaskService desensitizeTaskServiceImpl;
	
	
	/**
	 * 用户源和目标授权，修改和新增用同一个insertSelective方法
	 * 插入数据到hd_source_user
	 */
	@RequestMapping("insertSelective")
	/**
	 * 
	 */
	public void insertSelective(String desensitize_task_id,String list4,String list2,String userId,String userLogin,String message){
		//System.out.println(message);
		
		/*2 已申请
		1新建
		3不通过
		4通过*/
		DesensitizeTask task = desensitizeTaskServiceImpl.getTaskById(desensitize_task_id);
	
		Users user = getLoginUser();
		UsersGroup usersGroup = getUsersGroup();

		/*if(!"普通用户".equals(usersGroup.getUserGroupName())){
			 this.easyui_outJsonByMsg("授权申请提交成功!");
		}*/

		if("审核用户".equals(usersGroup.getUserGroupName())){
			
			
			if(task.getStatus() ==4 ){
				 this.easyui_outJsonByMsg("审核通过状态无法修改!");
				 return;
			}
			applySourceUserService.updateDescriptionByAttribute1(desensitize_task_id, message);
			
			 this.easyui_outJsonByMsg("评审信息修改完成!");
			 return;
		}
		
		/*if(!"操作用户".equals(usersGroup.getUserGroupName())){
			 this.easyui_outJsonByMsg("授权申请提交成功!");
		}*/
	
		
		if(task.getStatus() ==4 || task.getStatus() ==2){
			 this.easyui_outJsonByMsg("已申请或审核通过状态无法修改!");
			 return;
		}
		
		
		String idsStr =  list4+list2;
		String []  idsArry= null;
		if("".equals(idsStr)||null==idsStr){
			idsArry= null;
		}else{
			idsArry = idsStr.substring(0, idsStr.lastIndexOf(",")).split(",");
		}
		try{
			
			applySourceUserService.batchInsertSelective(desensitize_task_id,idsArry, userId,message);
			 this.easyui_outJsonByMsg("保存成功!");
		}catch(Exception e){
			this.easyui_outJsonByMsg("保存失败!");
			e.printStackTrace();
			
		}
		
	}
	
	/**
	 * 该方法为用户页面的授权数据库准备初始页面的数据
	 * @param userId
	 */
	@RequestMapping("getDataBaseNameAndId")
	public void getDataBaseNameAndId(String userId){
		JSONObject json = applySourceUserService.getDataBaseIdAndName(userId);
		this.outJson(json);
	}
}
