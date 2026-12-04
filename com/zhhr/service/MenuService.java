package com.zhhr.service;

import java.util.List;

import com.zhhr.entity.MenuAuthority;
import com.zhhr.vo.EasyTreeData;

public interface MenuService {
	//根据组id查询所有数据
	List<MenuAuthority> getMenuByUserGroupId(String userGroupId);
	//查询所有菜单
	List<EasyTreeData> getMenu();
	//更新或插入用户组菜单授权
	int updateUserMenuPermission(String menuId, String userGroupId,
			String description, String userId);
	
}
