package com.zhhr.service.imp;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;

import javax.annotation.Resource;

import net.sf.json.JSONObject;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.zhhr.dao.UserGroupRelationalMapper;
import com.zhhr.dao.UsersGroupMapper;
import com.zhhr.dao.UsersMapper;
import com.zhhr.entity.UserGroupRelational;
import com.zhhr.entity.Users;
import com.zhhr.entity.UsersGroup;
import com.zhhr.service.UserGroupRelationalService;
import com.zhhr.util.UUIDUtil;
@Service("userGroupRelationalService")
public class UserGroupRelationalServiceImpl implements
		UserGroupRelationalService {
	@Resource
	private UserGroupRelationalMapper userGroupRelationalMapper;
	@Resource
	private UsersMapper 	usersMapper;
	@Resource
	private UsersGroupMapper 	usersGroupMapper;

	@Override
	public int deleteByPrimaryKey(String userRelationalId) {
		// TODO Auto-generated method stub
		return userGroupRelationalMapper.deleteByPrimaryKey(userRelationalId);
	}

	@Override
	public int insert(UserGroupRelational record) {
		// TODO Auto-generated method stub
		return userGroupRelationalMapper.insert(record);
	}

	@Override
	public int insertSelective(UserGroupRelational record) {
		// TODO Auto-generated method stub
		return userGroupRelationalMapper.insertSelective(record);
	}

	@Override
	public UserGroupRelational selectByPrimaryKey(String userRelationalId) {
		// TODO Auto-generated method stub
		return userGroupRelationalMapper.selectByPrimaryKey(userRelationalId);
	}

	@Override
	public int updateByPrimaryKey(UserGroupRelational record) {
		// TODO Auto-generated method stub
		return userGroupRelationalMapper.updateByPrimaryKey(record);
	}

	@Override
	public int updateByPrimaryKeySelective(UserGroupRelational record) {
		// TODO Auto-generated method stub
		return userGroupRelationalMapper.updateByPrimaryKeySelective(record);
	}

	@Override
	public List<UserGroupRelational> queryByUserGroupIds(String[] userGroupIds) {
		return userGroupRelationalMapper.queryByUserGroupIds(userGroupIds);
		
	}
	/**
	 * 根据用户组id 查询用户信息
	 */

	@Override
	public List<Users> queryAllUsersByUserGroupIds(String[] ids) {
		List<UserGroupRelational> listUserRelation  = queryByUserGroupIds(ids);
		List<String> userID = new ArrayList<String>();
		
		for(UserGroupRelational u: listUserRelation){
			userID.add(u.getUserId());
		}
		String [] a = (String[])userID.toArray(new String[0]);
		List<Users> userList=null;
		if(a.length<=0){
			userList = new ArrayList();
			
		}else{
			userList= usersMapper.selectByPrimaryKeys(a);
		}
		
		return userList;
	}
	/**
	 * delete by userId
	 * @param userId
	 * @return be affected record
	 */

	@Override
	public int deleteByUserID(String userId) {
		
		return userGroupRelationalMapper.deleteByUserID(userId);
	}
	
	//查询所有用户
	@Override
	public List<Map<String, String>> getUnAuthorityUser(String userGroupId) {
		List<Map<String, String>> users=usersMapper.getUnAuthorityUserByuserGroupId(userGroupId);
		if(users!=null){
			return users;
		}else{
			return null;
		}
	}
	
	//获取该用户组下的用户
	@Override
	public List<Map<String, String>> getUsersByUserGroupId(String userGroupId) {
		List<Map<String,String>> users=userGroupRelationalMapper.getUsersByUserGroupId(userGroupId);
		if(users!=null){
			return users;
		}else{
			return null;
		}
	}
	
	//将用户组中的用户保存到用户关系表中
	@Override
	@Transactional
	public int saveUsersToUserGroup(String userGroupId, String userIds,String description,String createBy) {
		try {
			//删除用户关系下的所有用户
			userGroupRelationalMapper.delelteByUserGroupId(userGroupId);
			UsersGroup ug = new UsersGroup();
			ug.setUserGroupId(userGroupId);
			ug.setLastUpdateDate( new Date());
			//ug.setLastUpdatedBy(lastUpdatedBy)
			usersGroupMapper.updateByPrimaryKeySelective(ug);
			usersGroupMapper.updateDes1cByGroupId(userGroupId, description);
			if("".equals(userIds)||userIds==null){
				return 0;
			}
			Date date=new Date();
			//将用户放到用户组中
			String[] uds = userIds.substring(0, userIds.lastIndexOf(",")).split(",");
			List<UserGroupRelational> ugrs=new ArrayList<UserGroupRelational>();
			for (String uId : uds) {
				UserGroupRelational ugr=new UserGroupRelational();
				ugr.setUserRelationalId(UUIDUtil.getUUID());
				ugr.setUserId(uId);
				ugr.setUserGroupId(userGroupId);
				ugr.setCreatedBy(createBy);
				ugr.setCreationDate(date);
				ugr.setDescription(description);
				ugr.setStatus("0");
				ugrs.add(ugr);
			}
			
			int num=userGroupRelationalMapper.saveUsersToUserGroup(ugrs);
			if(num>0){//保存成功
				return num;
			}else{
				return -1;
			}
		} catch (Exception e) {
			e.printStackTrace();
		}
		return -1;
	}

	@Override
	public JSONObject getUserAndGroupInfo(String userGroupId) {
		JSONObject json = new JSONObject();
		json.put("userGroup",usersGroupMapper.selectByPrimaryKey(userGroupId));
		json.put("userGroupsOfUsers",userGroupRelationalMapper.queryUserGroupsOfUsers(userGroupId));
		json.put("notInUserGroupsOfUsers",userGroupRelationalMapper.queryNotInUserGroupsOfUsers());
		return json;
	}

	@Override
	public String selectByUserName(String string) {
		return usersMapper.selectByUserName(string);
	}

}
