package com.zhhr.dao;

import java.util.List;

import com.zhhr.entity.MenuAuthority;

public interface MenuAuthorityMapper {
    int deleteByPrimaryKey(String menuAuthorityId);

    int insert(MenuAuthority record);

    int insertSelective(MenuAuthority record);

    MenuAuthority selectByPrimaryKey(String menuAuthorityId);

    int updateByPrimaryKeySelective(MenuAuthority record);

    int updateByPrimaryKey(MenuAuthority record);
    //根据用户组id查看信息
	List<MenuAuthority> getMenuByUserGroupId(String userGroupId);
	//保存到数据库
	int insertMenuAuthority(List<MenuAuthority> mas);
	//根据用户组id删除用户组菜单权限
	int deleteMenuAuthority(String userGroupId);
}