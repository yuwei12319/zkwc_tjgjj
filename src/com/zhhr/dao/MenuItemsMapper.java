package com.zhhr.dao;

import java.util.List;

import com.zhhr.entity.MenuItems;

public interface MenuItemsMapper {
    int deleteByPrimaryKey(String id);

    int insert(MenuItems record);

    int insertSelective(MenuItems record);

    MenuItems selectByPrimaryKey(String id);

    int updateByPrimaryKeySelective(MenuItems record);

    int updateByPrimaryKey(MenuItems record);
    //查询所有菜单
	List<MenuItems> getMenu();
}