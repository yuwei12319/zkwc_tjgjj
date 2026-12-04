package com.zhhr.controller.sys;

import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Resource;

import net.sf.json.JSONObject;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.zhhr.controller.BaseController;
import com.zhhr.entity.Users;
import com.zhhr.entity.UsersGroup;
import com.zhhr.service.UsersGroupService;
import com.zhhr.util.DictUtil;
import com.zhhr.util.UUIDUtil;
@Controller
@RequestMapping("/sys/userGroup")
/**
 * 用户组的controller层，包含用户组的增删改查的请求分发
 * 与响应
 */
public class UserGroupController extends BaseController {
	/**
	 * 
	 */
	private static final long serialVersionUID = -5168259098640508770L;
	@Resource
	private UsersGroupService usersGroupService;
	/**
	 * 查询出所有用户组
	 * @param page
	 * @param rows
	 */
	@RequestMapping("queryAllUserGroup")
	public void queryAllUserGroup(
			@RequestParam(required=true,defaultValue="1") Integer page,
			@RequestParam(required=true,defaultValue="10") Integer rows
	){
		
		PageHelper.startPage(page, rows);
		List<UsersGroup> list = usersGroupService.queryAllUserGroup();
		PageInfo<UsersGroup> pi = new PageInfo<UsersGroup>(list);
		this.easyui_outPageJsonByMsg(pi.getList(), pi.getTotal(), "", "yyyy-MM-dd HH:mm:ss");
	}
	/**
	 * 检测用户组名称是否存在
	 * @param groupName
	 */
	@RequestMapping("checkGroupName")
	public void checkGroupName(String groupName){
		JSONObject json = usersGroupService.checkGroupName(groupName);
		this.easyui_outJson(json);
		
	}
	/**
	 * 添加用户
	 * @param usersGroup
	 */
	@RequestMapping("addUserGroup")
	public void addUserGroup (UsersGroup usersGroup){
		String message ="";
		try{
			usersGroup.setUserGroupId(UUIDUtil.getUUID());
			usersGroup.setCreatedBy(((Users)session.getAttribute("user")).getUserId().toString());
			usersGroup.setCreationDate(new Date());
			usersGroup.setAuthorizeStatus(0);
			//System.out.println(usersGroup.getDescription());
			int count = usersGroupService.insertSelective(usersGroup);
			if(count==-1){
				this.easyui_outJsonByMsg("添加用户组名称已经存在，请重新输入。");
			}else{
				this.easyui_outJsonByMsg("添加用户组成功");
			}
			
		}catch(Exception e){
			e.printStackTrace();
			message="添加用户组失败";
			this.easyui_outJsonByErrorMsg(message+e.toString());
		}
		
		
		
	}
	/**
	 * 根据用户组id查询出用户组信息用于页面显示进行修改
	 * @param id
	 */
	@RequestMapping("selectByPrimaryKey")
	public void selectByPrimaryKey(String userGroupId){
		try{
			UsersGroup ug = usersGroupService.selectByPrimaryKey(userGroupId);
			this.easyui_outJson(ug);
		}catch(Exception e){
			e.printStackTrace();
			//this.easyui_outJson(ug);
		}
		
		
	}
	/**
	 * 修改用户组
	 * @param usersGroup
	 */
	@RequestMapping("updateByPrimaryKeySelective")
	public void updateByPrimaryKeySelective(UsersGroup usersGroup){
		String message ="";
		try{
			
			//usersGroup.setCreatedBy(((Users)session.getAttribute("user")).getCreatedBy().toString());
			//usersGroup.setCreationDate(new Date());
			usersGroupService.updateByPrimaryKeySelective(usersGroup);
			//System.out.println(usersGroup.getUserGroupId());
			message="修改用户组成功";
			this.easyui_outJsonByMsg(message);
		}catch(Exception e){
			e.printStackTrace();
			message ="修改用户组失败";
			this.easyui_outJsonByErrorMsg(message);
		}
		
		
	}
	/**
	 * 根据前端传入的字符串批量删除
	 * @param id
	 */
	@RequestMapping("batchDelete")
	public void batchDelete(String userGroupId){
		String message="";
		if(null!=userGroupId&&!"".equals(userGroupId)){
			
			//调用service层的方法
			try{
				String[] idsArray = userGroupId.substring(0,userGroupId.lastIndexOf(",")).split(",");
				int count = usersGroupService.batchDelete(idsArray);
				message= "成功删除"+count+"记录";
				this.easyui_outJsonByMsg(message);
			}catch(Exception e){
				e.printStackTrace();
				message="删除失败";
				this.easyui_outJsonByErrorMsg(message);
				
			}
			
		}else{
			message="无效的id 删除失败";
			this.easyui_outJsonByErrorMsg(message);
		}
		
	}
	/**
	 * 模糊查询
	 */
	@RequestMapping("queryByLike")
	public void queryByLike(String keyword,
			@RequestParam(required=true,defaultValue="1") Integer page,
			@RequestParam(required=true,defaultValue="10") Integer rows		
	){
		keyword = keyword == null?keyword:keyword.replace("_", "\\_");
		PageHelper.startPage(page, rows);
		List<UsersGroup> list = usersGroupService.queryByLike(keyword);
		PageInfo<UsersGroup> pi = new PageInfo<UsersGroup>(list);
		this.easyui_outPageJsonByMsg(pi.getList(), pi.getTotal(), "", "yyyy-MM-dd HH:mm:ss");
		
	}
	/**
	 * 查询用户组名称和id
	 */
	@RequestMapping("queryGroupNameAndId")
	public void queryGroupNameAndId(){
		List<UsersGroup> list = usersGroupService.queryAllUserGroup();
		Map<String,String> nameAndId =new HashMap<String,String>();
		nameAndId.put("free","不分配到组");
		for(UsersGroup usersGroup:list){
		//	System.out.println(usersGroup.getUserGroupId()+":"+usersGroup.getUserGroupName());
			nameAndId.put(usersGroup.getUserGroupId(), usersGroup.getUserGroupName());
		}
		List<Map<String, String>> nameAndIdlist = DictUtil.mapToList(nameAndId);
		//响应到客户端
		this.easyui_outJsonList(nameAndIdlist);
	}
	/**
	 * 删除用户组同事解除用户和组的关系
	 * @param userGroupId
	 */
	@RequestMapping("deleteuserGroupAndRemoveUsers")
	public void  deleteUserGroupAndRemoveUsers(String userGroupId){
		//JSONObject json = new JSONObject();
        String message="";
	//	String adminId="5453cfcfa4a446dcbf4d98f09a5a2d3a";
		try{
			String userGroupAdminId=usersGroupService.selectByUserGroupName("ADMIN");			
			if(userGroupAdminId.trim().equals(userGroupId.trim())){
					 message="禁止删除ADMIN用户组";
					 this.easyui_outJsonByErrorMsg(message);			 
				 }else {
					 int[] a = usersGroupService.deleteUserGroupAndRemoveUsers(userGroupId);
					 message="删除用户组成功";
					 this.easyui_outJsonByMsg(message+","+a[1]);			
				}
				}catch(Exception e){
					message="删除用户组失败";
					this.easyui_outJsonByErrorMsg(message);
				}
		//int[] a = usersGroupService.deleteUserGroupAndRemoveUsers(userGroupId);
		//json.put("arry", a);
		//this.easyui_outJson(json);
		
	}
}
