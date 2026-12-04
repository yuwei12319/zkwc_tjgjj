package com.zhhr.dao;

import java.util.List;
import java.util.Map;

import com.zhhr.entity.UserGroupRelational;

public interface UserGroupRelationalMapper {
    int deleteByPrimaryKey(String userRelationalId);

    int insert(UserGroupRelational record);

    int insertSelective(UserGroupRelational record);

    UserGroupRelational selectByPrimaryKey(String userRelationalId);

    int updateByPrimaryKeySelective(UserGroupRelational record);

    int updateByPrimaryKey(UserGroupRelational record);


	List<UserGroupRelational> queryByUserGroupIds(String[] userGroupIds);
	/**
	 * delete by userId
	 * @param userId
	 * @return
	 */
	int deleteByUserID(String userId);
	//获取该用户组下的用户(返回userid,username)
	List<Map<String, String>> getUsersByUserGroupId(String userGroupId);
	//根据用户组id删除组内用户
	int delelteByUserGroupId(String userGroupId);
	//将用户与用户组关系
	int saveUsersToUserGroup(List<UserGroupRelational> ugrs);
	Map<String,String> queryUserGroupIdByUserId(String userId);
	int updateByUserIdSelective(UserGroupRelational userGroupRelational);
	/**
	 * 根据用户组id 查询出该组下的用户名和用户id
	 * @param userGroupId
	 * @return
	 */
	List<Map<String, String>> queryUserGroupsOfUsers(String userGroupId);
	List<Map<String, String>> queryNotInUserGroupsOfUsers();
}