package com.zhhr.controller.sys;

import java.util.List;
import java.util.Map;

import javax.annotation.Resource;

import net.sf.json.JSONObject;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.github.pagehelper.PageInfo;
import com.zhhr.controller.BaseController;
import com.zhhr.entity.UserGroupRelational;
import com.zhhr.entity.Users;
import com.zhhr.service.UserGroupRelationalService;
/**
 * 用户组与用户的关系处理controller
 * @author zhangxiaoshan
 *
 */
@Controller
@RequestMapping("/sys/UserGroupRelational")
public class UserGroupRelationalController extends BaseController {
	/**
	 * 
	 */
	private static final long serialVersionUID = -6416541353281007726L;
	@Resource
	private UserGroupRelationalService userGroupRelationalService;
	/**
	 * 根据用户组id 查询出组下的所有用户信息
	 * @param userGroupIds
	 */
	@RequestMapping("/queryByUserGroupIds")
	public void queryByUserGroupIds(String userGroupIds){
		String [] userArray = userGroupIds.split(",");
		List<UserGroupRelational> list = userGroupRelationalService.queryByUserGroupIds(userArray);
		PageInfo<UserGroupRelational> pi = new PageInfo<UserGroupRelational>(list);
		this.easyui_outPageJsonByMsg(pi.getList(), pi.getTotal(), "", "yyyy-MM-dd HH:mm:ss");
	}
	/**
	 * 根据用户组id 查询用户组下的用户ids 然后查出Users 对象
	 * @param userGroupIds
	 */
	@RequestMapping("/queryAllUsersByUserGroupIds")
	public void queryAllUsersByUserGroupIds(String userGroupIds){
		String [] userArray = userGroupIds.split(",");
		List<Users> list =  userGroupRelationalService.queryAllUsersByUserGroupIds(userArray);
		PageInfo<Users> pi = new PageInfo<Users>(list);
		this.easyui_outPageJsonByMsg(pi.getList(), pi.getTotal(), "", "yyyy-MM-dd HH:mm:ss");
	}
	/**
	 * 根据用户id删除用户组关系表中的一条记录
	 * @param userID
	 */
	@RequestMapping("deleteByUserID")
	public void deleteByUserID(String userID){
		String message ="";
		try{
//			String userAdminId=userGroupRelationalService.selectByUserName("ADMIN");
//			if(userAdminId.trim().equals(userID.trim())){
//				 message="禁止删除ADMIN用户";
//				 this.easyui_outJsonByErrorMsg(message);	
//			}else {
				userGroupRelationalService.deleteByUserID(userID);
				 message="删除用户成功";
				 this.easyui_outJsonByMsg(message);
//			}
		}catch(Exception e){
			message="用户id无效，删除失败";
			this.easyui_outJsonByErrorMsg(message);
			e.printStackTrace();
		}
		
	}
	
	//获取所有用户
	@RequestMapping("/getUnAuthorityUser")
	public void getUnAuthorityUser(@RequestParam(required=true)String userGroupId){
		List<Map<String,String>> lists=userGroupRelationalService.getUnAuthorityUser(userGroupId);
		this.easyui_outJsonList(lists);
	}
	
	//获取该用户组下的用户
	@RequestMapping("/getUsersByUserGroupId")
	public void getUsersByUserGroupId(@RequestParam(required=true)String userGroupId){
		List<Map<String,String>> lists=userGroupRelationalService.getUsersByUserGroupId(userGroupId);
		this.easyui_outJsonList(lists);
	}
	
	//将用户组中的用户保存到用户中
	@RequestMapping("saveUsersToUserGroup")
	public void saveUsersToUserGroup(@RequestParam(required=true) String userGroupId,String userIds,String description){
		Users user = (Users) this.session.getAttribute("user");
		int num =userGroupRelationalService.saveUsersToUserGroup(userGroupId,userIds,description,user.getUserId());
		if(num>=0){
			this.easyui_outJsonByMsg("分配成功");
		}else{
			this.easyui_outJsonByErrorMsg("分配失败");
		}
	}
	/**
	 * 根据用户组id 查询出用户和用户组
	 * @param userGroupId
	 */
	@RequestMapping("getUserAndGroupInfo")
	public void getUserAndGroupInfo(String userGroupId){
		JSONObject json = userGroupRelationalService.getUserAndGroupInfo(userGroupId);
		this.easyui_outJson(json);
	}
	
	
}
