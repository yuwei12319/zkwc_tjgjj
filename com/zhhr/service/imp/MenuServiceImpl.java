package com.zhhr.service.imp;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import javax.annotation.Resource;

import org.apache.log4j.Logger;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.zhhr.dao.MenuAuthorityMapper;
import com.zhhr.dao.MenuItemsMapper;
import com.zhhr.dao.UsersGroupMapper;
import com.zhhr.entity.MenuAuthority;
import com.zhhr.entity.MenuItems;
import com.zhhr.entity.UsersGroup;
import com.zhhr.service.MenuService;
import com.zhhr.util.UUIDUtil;
import com.zhhr.vo.EasyTreeData;
@Service("menuService")
public class MenuServiceImpl implements MenuService {
	
	private Logger logger = Logger.getLogger(MenuServiceImpl.class);
	@Resource
	private MenuAuthorityMapper menuAuthorityMapper;
	@Resource
	private MenuItemsMapper menuItemsMapper;
	@Resource
	private UsersGroupMapper usersGroupMapper;
	//根据用户组id查询菜单
	@Override
	public List<MenuAuthority> getMenuByUserGroupId(String userGroupId) {
		List<MenuAuthority> menuAuthoritys=menuAuthorityMapper.getMenuByUserGroupId(userGroupId);
		return menuAuthoritys;
	}
	
	//递归返回树形菜单所需数据
	public List<EasyTreeData> getMenus(List<MenuItems> menuItems,String id){
		List<EasyTreeData> etds=new ArrayList<EasyTreeData>();
		for (MenuItems menu: menuItems) {
			EasyTreeData etd=new EasyTreeData();
			if(id.equals(menu.getParentId())){
				etd.setId(menu.getId());
				etd.setState("open");
				etd.setText(menu.getName());
				etd.setChildren(getMenus(menuItems,menu.getId()));
			}else{
				continue;
			}
			etds.add(etd);
		}
		return etds;
	}
	//查询所有菜单数据
	@Override
	public List<EasyTreeData> getMenu() {
		try {
			List<MenuItems> menuItems=menuItemsMapper.getMenu();
			List<EasyTreeData> etds = getMenus(menuItems, "-1");
			return etds;
		} catch (Exception e) {
			logger.error("递归查询树形菜单数据错误");
		}
		return null;
	}
	
	//更新或插入用户组菜单授权
	@Override
	@Transactional
	public int updateUserMenuPermission(String menuId, String userGroupId,
			String description,String userId) {
		String[] menuIds = menuId.split(",");
		//查询是否已经授权
		List<MenuAuthority> menuAuthoritys = getMenuByUserGroupId(userGroupId);
		List<MenuAuthority> mas=new ArrayList<MenuAuthority>();
		Date date=new Date();
		if(menuAuthoritys==null||menuAuthoritys.isEmpty()){//未曾授权,插入
			for (String mid : menuIds) {
				MenuAuthority ma=new MenuAuthority();
				String id = UUIDUtil.getUUID();
				ma.setMenuAuthorityId(id);
				ma.setMenuId(mid);
				ma.setUserGroupId(userGroupId);
				ma.setCreatedBy(userId);
				ma.setCreationDate(date);
				ma.setDescription(description);
				ma.setStatus("0");
				mas.add(ma);
			}
			//保存到数据库
			int num=menuAuthorityMapper.insertMenuAuthority(mas);
			if(num<0){//授权关系未保存
				return -1;
			}
			//更新用户组授权状态
			UsersGroup ug=new UsersGroup();
			ug.setUserGroupId(userGroupId);
			ug.setAuthorizeDate(date);
			ug.setAuthorizeStatus(1);
			int unum = usersGroupMapper.updateByPrimaryKeySelective(ug);
			if(unum!=1){//用户组状态未激活
				return -1;
			}
			return num;
		}else{//删除原数据,重新添加
			int delNum=menuAuthorityMapper.deleteMenuAuthority(userGroupId);
			if(delNum>0){
				for (String mid : menuIds) {
					MenuAuthority ma=new MenuAuthority();
					String id = UUIDUtil.getUUID();
					ma.setMenuAuthorityId(id);
					ma.setMenuId(mid);
					ma.setUserGroupId(userGroupId);
					ma.setCreatedBy(userId);
					ma.setCreationDate(date);
					ma.setDescription(description);
					ma.setStatus("0");
					mas.add(ma);
				}
				//保存到数据库
				int num=menuAuthorityMapper.insertMenuAuthority(mas);
				if(num<0){//授权关系未保存
					return -1;
				}
				//更新用户组授权状态
				UsersGroup ug=new UsersGroup();
				ug.setUserGroupId(userGroupId);
				ug.setAuthorizeDate(date);
				ug.setAuthorizeStatus(1);
				int unum = usersGroupMapper.updateByPrimaryKeySelective(ug);
				if(unum!=1){//用户组状态未激活
					return -1;
				}
				return num;
			}
			return -1;
		}
	}
	
}
