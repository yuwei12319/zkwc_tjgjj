package com.zhhr.service;

import java.util.List;

import net.sf.json.JSONObject;

import com.zhhr.entity.UsersGroup;

public interface UsersGroupService {
	public int deleteByPrimaryKey(String userGroupId);

	public int insert(UsersGroup record);

	public int insertSelective(UsersGroup record);

	public UsersGroup selectByPrimaryKey(String userGroupId);

	public int updateByPrimaryKeySelective(UsersGroup record);

	public int updateByPrimaryKey(UsersGroup record);
	public List<UsersGroup> queryAllUserGroup();
	/**
	 * 根据数组批量删除用户组
	 * @param userGroupId
	 * @return
	 */
	public   int batchDelete(String[] userGroupId); 
	
	public List<UsersGroup>  queryByLike(String keyWord);
	/**
	 * 单条删除用户组同时删除用户组关系表中的记录
	 */
	public int[] deleteUserGroupAndRemoveUsers(String groupId);
	public JSONObject checkGroupName(String userGroupName);
	
	/**
	 * 根据用户查询出用户组实体对象
	 * @param userId
	 * @return
	 */
	
	public UsersGroup getUserGroupByUsersId (String userId);
	public String selectByUserGroupName(String string);
}
