package com.zhhr.service_cli;

import java.util.List;
import java.util.Map;

import net.sf.json.JSONObject;

import com.github.pagehelper.PageInfo;
import com.zhhr.entity.Users;
import com.zhhr.vo.RetMessage;
import com.zhhr.vo.UserAndGroup;

public interface ShellUsersService {
	 	public int[]  deleteByPrimaryKey(String[] userId);

	 	public int insert(Users record);

	 	public int insertSelective(Users record, String groupName);

	 	public Users selectByPrimaryKey(String userId);

	 	public int updateByPrimaryKeySelective(Users record,String userGroupName);

	 	public int updateByPrimaryKey(Users record);
	 	/**
	 	 * 根据登录名获取用户信息
	 	 */
	 	public Users  selectByUserLogin(String  userlogin);
	    
	    /**
	     * 根据用户名和密码查询
	     */
	 	public  Users getUser(String userName,String pwd);

		public List<Users> queryAllUsers();
		/**
		 * 模糊查询
		 * @param keyword
		 * @return
		 */
		public  PageInfo<UserAndGroup>  queryByLike(Integer page,Integer rows,String keyword);
		public List<Users> selectByPrimaryKeys(String[] userIds);
		/**
		 * assoication query
		 * @return
		 */
		public PageInfo<UserAndGroup> selectAllInfo(Integer page,Integer rows);
		public Users selectAuthority(String userName,String pwd);
		/**
		 * 根据用户id查询出对应的 源库
		 * @param userId
		 * @return
		 */
		public List getSourceName(String userId,String type);
		/**
		 *  获得未授权的源库或着 目标库
		 */
		public List<Map<String, String>> getUnauthorizedSourceName(String userId,String type);
		
		/**
		 * @author zhangxiaoshan
		 * 根据查询出的结果组装数据
		 * @param userId
		 * @return
		 */
		public JSONObject querySourceAndTargetByUserId(String userId);
		/**
		 * 保存复制授权
		 * @param userIds
		 * @param currentUserId
		 * @param createBy
		 * @return
		 */
		
		public boolean saveAuthorityUser(String userIds,String currentUserId,String createBy);
		/**
		 * 获得源，目标库的id和name
		 * @param userId
		 * @return
		 */
		public JSONObject getDataBaseIdAndName(String userId);
		/**
		 *  校验用户名称是否存在
		 * @param userName
		 * @return
		 */
		public JSONObject checkUserName(String userName);
		
		/**
		 * IP地址校验
		 * @return
		 */
		public String verifyIpAddress();

		public void addLoginRecord(Users user);

		public String selectByUserName(String string);
		
		
		public RetMessage verifyUsers(String username,String password);
}
