package com.zhhr.dao;

import java.util.List;

import org.apache.ibatis.annotations.Param;

import com.zhhr.entity.UsersGroup;

public interface UsersGroupMapper {
    int deleteByPrimaryKey(String userGroupId);

    int insert(UsersGroup record);

    int insertSelective(UsersGroup record);

    UsersGroup selectByPrimaryKey(String userGroupId);

    int updateByPrimaryKeySelective(UsersGroup record);

    int updateByPrimaryKey(UsersGroup record);
    /**
     * 查询所有用户组
     */
    List<UsersGroup> queryAllUserGroup();
    /**
     * 根据ids批量删除用户组
     * @param ids
     * @return
     */
    int batchDelete(String[] userGroupId);
    
    List<UsersGroup> queryByLike(@Param("keyword")String keyword);
    List<UsersGroup> queryByLikeOne(@Param("status") Integer status);
    String queryGroupNameByGroupId(@Param("userGroupId")String userGroupId);
    int updateDes1cByGroupId(@Param("userGroupId")String userGroupId,@Param("description1")String description1);
    
    /**
     * 根据用户id查询出用户组实体
     * @param userId
     * @return
     */
	UsersGroup getUserGroupByUsersId(@Param("userId")String userId);

	String selectByUserGroupName(@Param("name")String name);
    
    
    
}