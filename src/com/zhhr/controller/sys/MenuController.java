package com.zhhr.controller.sys;

import java.util.List;

import javax.annotation.Resource;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.zhhr.controller.BaseController;
import com.zhhr.entity.MenuAuthority;
import com.zhhr.entity.Users;
import com.zhhr.service.MenuService;
import com.zhhr.vo.EasyTreeData;

@Controller
@RequestMapping("/sys/menu")
public class MenuController extends BaseController{

	private static final long serialVersionUID = -9031360360272474236L;
	@Resource
	private MenuService menuService;
	
	@RequestMapping("/getMenuByUserGroupId")
	public void getMenuByUserGroupId(@RequestParam(required=true,defaultValue="")String userGroupId){
		//根据用户组id查询菜单数据
		List<MenuAuthority> menuAuthoritys=menuService.getMenuByUserGroupId(userGroupId);
		this.easyui_outJsonList(menuAuthoritys);
	}
	
	
	@RequestMapping("/getMenu")
	public void getMenu(){
		//查询所有菜单数据
		List<EasyTreeData> menuAuthoritys=menuService.getMenu();
		this.easyui_outJsonList(menuAuthoritys);
	}
	
	//插入或更新用户菜单权限
	@RequestMapping("/updataUserMenuPermission")
	public void updataUserMenuPermission(@RequestParam(defaultValue="")String menuId,@RequestParam(required=true)String userGroupId,@RequestParam(defaultValue="")String description){
		Users user = (Users) this.session.getAttribute("user");
		int num=menuService.updateUserMenuPermission(menuId,userGroupId,description,user.getUserId());
		if(num>=0){
			this.easyui_outJsonByMsg("用户组授权成功");
		}else{
			this.easyui_outJsonByErrorMsg("授权失败!请联系管理员。");
		}
	}
}
