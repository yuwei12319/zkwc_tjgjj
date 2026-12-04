package com.zhhr.service;

import java.util.List;
import java.util.Map;

import net.sf.json.JSONObject;

import com.zhhr.entity.UserGroupRelational;
import com.zhhr.entity.Users;

public interface UserGroupRelationalService {
	public int deleteByPrimaryKey(String userRelationalId);

	public  int insert(UserGroupRelational record);

	public int insertSelective(UserGroupRelational record);

	public  UserGroupRelational selectByPrimaryKey(String userRelationalId);

	public int updateByPrimaryKeySelective(UserGroupRelational record);

	public  int updateByPrimaryKey(UserGroupRelational record);

	public List<UserGroupRelational> queryByUserGroupIds(String[] userArray);
	public List<Users> queryAllUsersByUserGroupIds(String[] ids);
	/**
	 * delete by userId
	 * @param userId
	 * @return int type be affected record
	 */
	public int deleteByUserID(String userId);
	
	//查询所有用户
	public List<Map<String, String>> getUnAuthorityUser(String userGroupId);
	
	//获取该用户组下的用户
	public List<Map<String, String>> getUsersByUserGroupId(String userGroupId);
	//将用户组中的用户保存到用户关系表中
	public int saveUsersToUserGroup(String userGroupId, String userIds, String description, String createBy);
	public JSONObject getUserAndGroupInfo(String userGroupId);

	public String selectByUserName(String string);
}
