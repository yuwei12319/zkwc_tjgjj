package com.zhhr.service.imp;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Resource;

import net.sf.json.JSONObject;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.zhhr.dao.UserGroupRelationalMapper;
import com.zhhr.dao.UsersGroupMapper;
import com.zhhr.entity.UsersGroup;
import com.zhhr.service.UsersGroupService;
@Service("usersGroupService")
public class UsersGroupServiceImpl implements UsersGroupService {
	@Resource
	private UsersGroupMapper usersGroupMapper;
	@Resource
	private UserGroupRelationalMapper userGroupRelationalMapper;
	@Override
	public int deleteByPrimaryKey(String userGroupId) {
		// TODO Auto-generated method stub
		return usersGroupMapper.deleteByPrimaryKey(userGroupId);
	}

	@Override
	public int insert(UsersGroup record) {
		// TODO Auto-generated method stub
		return usersGroupMapper.insert(record);
	}

	@Override
	public int insertSelective(UsersGroup record) {
		// 查询库中是否用户组名称已经存在
		List<UsersGroup> ugs = usersGroupMapper.queryAllUserGroup();
		List<String> ugsName = new ArrayList<String>();
		for(UsersGroup u : ugs){
			ugsName.add(u.getUserGroupName());
		}
		if(ugsName.contains(record.getUserGroupName())){
			return -1;
		}
		return usersGroupMapper.insertSelective(record);
	}

	@Override
	public UsersGroup selectByPrimaryKey(String userGroupId) {
		// TODO Auto-generated method stub
		return usersGroupMapper.selectByPrimaryKey(userGroupId);
	}

	@Override
	public int updateByPrimaryKey(UsersGroup record) {
		// TODO Auto-generated method stub
		return usersGroupMapper.updateByPrimaryKey(record);
	}

	@Override
	public int updateByPrimaryKeySelective(UsersGroup record) {
		// TODO Auto-generated method stub
		return usersGroupMapper.updateByPrimaryKeySelective(record);
	}

	@Override
	public List<UsersGroup> queryAllUserGroup() {
		// TODO Auto-generated method stub
		return usersGroupMapper.queryAllUserGroup();
	}

	@Override
	public int batchDelete(String[] userGroupId) {
		// TODO Auto-generated method stub
		return usersGroupMapper.batchDelete(userGroupId);
	}
	public List<UsersGroup>  queryByLike(String keyWord){
		int a = keyWord.length();
		if(keyWord.contains("未")||keyWord.contains("已")){
			if(keyWord.contains("未")){
				keyWord="0";
			}else{
				
				keyWord="1";
			}
			
			return usersGroupMapper.queryByLikeOne(Integer.parseInt(keyWord));
		}else{
 			return usersGroupMapper.queryByLike(keyWord);
		}
	}

	@Override
	/**
	 * 单条删除用户组同时删除用户组关系表中的记录
	 */
	@Transactional
	public int[] deleteUserGroupAndRemoveUsers(String groupId) {
		int[] groupAndUserReslation= new int [2];
		int count = usersGroupMapper.deleteByPrimaryKey(groupId);
		
		int count1 = userGroupRelationalMapper.delelteByUserGroupId(groupId);
		groupAndUserReslation[0]=count;
		groupAndUserReslation[1] =count1;
		return groupAndUserReslation;
		
	}
	public JSONObject checkGroupName(String userGroupName){
		JSONObject json = new JSONObject();
		List<UsersGroup> ugs = usersGroupMapper.queryAllUserGroup();
		List<String> ugsName = new ArrayList<String>();
		for(UsersGroup u : ugs){
			ugsName.add(u.getUserGroupName());
		}
		if(ugsName.contains(userGroupName)){
			json.put("isExist", "YES");
			return json;
		}else{
			json.put("isExist", "NO");
			return json;
		}
	}

	@Override
	public UsersGroup getUserGroupByUsersId(String userId) {
		return usersGroupMapper.getUserGroupByUsersId(userId);
	}

	@Override
	public String selectByUserGroupName(String name) {
		return usersGroupMapper.selectByUserGroupName(name);
	}

}
