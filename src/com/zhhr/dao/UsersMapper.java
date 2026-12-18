package com.zhhr.dao;

import java.util.List;
import java.util.Map;

import org.apache.ibatis.annotations.Param;

import com.zhhr.entity.Users;
import com.zhhr.vo.UserAndGroup;

/**
 * @author zhhr
 *
 */
public interface UsersMapper {
    int deleteByPrimaryKey(String[] userId);

    int insert(Users record);

    int insertSelective(Users record);

    int insertBatch(List<Users> usersList);

    Users selectByPrimaryKey(String userId);
    
    
    Users selectByUserLogin(@Param("userLogin")String  userLogin);

    int updateByPrimaryKeySelective(Users record);

    int updateByPrimaryKey(Users record);

    int updateBatchByUserLogin(List<Users> usersList);
    
    
    /**
     * 根据用户名和密码查询
     */
    Users getUser(@Param("userName")String userName,@Param("pwd")String pwd);
    List<Users> queryAllUsers();
    /**
     * 根据关键字模糊查询匹配的用户信息
     * @param keyword
     * @return
     */
	List<UserAndGroup> queryByLike(@Param("keyword")String keyword);
	List<Users> selectByPrimaryKeys(String[] userIds);
	/**
	 * 关联查询出用户组的信息
	 */
	List<UserAndGroup> selectAllInfo();
	
	List<UserAndGroup> selectAuthority(@Param("userName")String loginName,@Param("pwd")String pwd);

	
	/**查询所有用户
	 * @return
	 */
	List<Map<String, String>> getUnAuthorityUserByuserGroupId(String userGroupId);
	/**
	 * 根据用户id查村对应的源库
	 */
	
	List<Users> getSourceName(@Param("userId")String userId,@Param("type")String type);
	/**
	 *  获得未授权的源库或着 目标库
	 */
	List<Users> getUnauthorizedSourceName(@Param("userId")String userId,@Param("type")String type);
	List<Map<String, String>> querySourceAndTargetIdByUserId(@Param("userId")String userId);
	
	//查询所有用户
	List<Map<String, String>> getUnAuthorityUser();
	/**
	 * 校验用户名是否存在
	 * @param
	 * @return
	 */
	List<String> queryUserLoginName(@Param("userLogin")String userLogin);

	void addLoginRecord(Map<String, Object> parameters);

	String selectByUserName(@Param("name")String name);
	
	/**
	 * 通过外部用户获取内部用户信息
	 * @param userId
	 * @return
	 */
	 Users getUserByExternalUserName(String userId);
	    
	 Users getUserByName(@Param("userName")String userName);
	 List<UserAndGroup> selectAuthorityByName(@Param("userName")String loginName);
	 List<UserAndGroup> selectGroupByName(@Param("userName")String loginName);
	 
		/**
		 * 根据用户id查村对应的源库
		 */
		
	List<Users> getApplySourceName(@Param("userId")String userId,@Param("type")String type);
	/**
	 *  获得未授权的源库或着 目标库
	 */
	List<Users> getUnauthorizedApplySourceName(@Param("userId")String userId,@Param("type")String type);
	
	Users getUserByUserLogin(@Param("userLogin")String userLogin);
	
	List<String> queryAllUserIDs();

	List<Users> queryByCustomerName(@Param("customerNameList") List<String> customerNameList);

	/**
	 * 按用户组名称查询该组下的所有用户（用于脱敏申请选择审批人，如"超级用户组"）
	 */
	List<Users> queryUsersByGroupName(@Param("userGroupName") String userGroupName);
}