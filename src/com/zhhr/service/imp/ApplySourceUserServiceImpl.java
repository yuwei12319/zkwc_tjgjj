package com.zhhr.service.imp;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Resource;

import net.sf.json.JSONObject;

import org.springframework.stereotype.Service;

import com.zhhr.dao.ApplySourceUserMapper;
import com.zhhr.dao.SourceUserMapper;
import com.zhhr.dao.UsersMapper;
import com.zhhr.entity.ApplySourceUser;
import com.zhhr.entity.SourceUser;
import com.zhhr.entity.Users;
import com.zhhr.service.ApplySourceUserService;
import com.zhhr.util.DictUtil;
import com.zhhr.util.UUIDUtil;

import org.apache.log4j.Logger;
@Service("applySourceUserService")
public class ApplySourceUserServiceImpl implements ApplySourceUserService {
	
	
	
	private Logger logger = Logger.getLogger(getClass());
	
	@Resource
	private ApplySourceUserMapper applySourceUserMapper;
	
	
	@Resource
	private SourceUserMapper sourceUserMapper;
	
	@Resource
	private UsersMapper usersMapper; 
	@Override
	/**
	 * 循环插入 
	 * 这个方法不好
	 */
	public int insertSelective( String[] sourceOrTargetIds,String userId) {
		if(sourceOrTargetIds.length>0){
			for(int i=0;i<sourceOrTargetIds.length;i++){
				ApplySourceUser su = new ApplySourceUser();
				su.setSourceUserId(UUIDUtil.getUUID().toString());
				su.setUserId(userId);
				su.setSourceTargetId(sourceOrTargetIds[i]);
				su.setCopy("N");
				su.setCreationDate(new Date());
				su.setCreatedBy("1");
				applySourceUserMapper.insertSelective(su);
			}
			return sourceOrTargetIds.length;
		}else{
			return 0;
		}
		
		
	}
	/**
	 * 批量插入
	 * 
	 */
	public int batchInsertSelective(String desensitize_task_id,String[] sourceOrTargetIds,String userId,String message){
		int t= 0;
		//根据申请任务id删除授权信息
		
		
		logger.info(">>desensitize_task_id==:"+desensitize_task_id);
		
		applySourceUserMapper.batchDeleteRecoders(desensitize_task_id);
		if(sourceOrTargetIds==null){
			return t;
		}
		List<ApplySourceUser> sourceUserList = new ArrayList<ApplySourceUser>();
		
		for(int i=0;i<sourceOrTargetIds.length;i++){
			
			ApplySourceUser su = new ApplySourceUser();
				su.setSourceUserId(UUIDUtil.getUUID().toString());
				su.setUserId(userId);
				su.setSourceTargetId(sourceOrTargetIds[i]);
				su.setCopy("N");
				su.setCreationDate(new Date());
				su.setCreatedBy("1");
				su.setDescription(message);
				su.setAttribute1(desensitize_task_id);//申请任务id
				sourceUserList.add(su);
				
				su =null;
			}
		
		if(sourceUserList.size()<1){
			return t;
		}else{
		    t = applySourceUserMapper.batchInsertSelective(sourceUserList);
			
			return t;
		}
		
	}
	@Override
	public List<String> queryUserIdAndSourceOrTargetId(String userId) {
		
		return applySourceUserMapper.queryUserIdAndSourceOrTargetId(userId);
	}

	
	
	/**
	 * 通过任务id获取原目标ids
	 * @param taskId
	 * @return
	 */
	public  List<ApplySourceUser> querySourceOrTargetIdsByTaskId(String taskId){
		
		return	applySourceUserMapper.querySourceOrTargetIdsByTaskId(taskId);
		 
	}
	
	
	/**
	 * 通过用户id与源表id获取数据
	 * @param userId
	 * @param sourceTargetId
	 * @return
	 */
	public int queryCountIDByUserIdAndstID(String userId,String sourceTargetId){
		
		
		List<SourceUser> list =	sourceUserMapper.querySourceUserBySourceTargetIdAndUserId( sourceTargetId,userId);
		
		if(null!=list){
			return list.size();
		}else{
			return 0;
		}
		
	}
	
	/**
	 * UsersService 的实现方法，获得源和目标库的id和name
	 */
	@Override
	
	public JSONObject getDataBaseIdAndName(String userId) {
		JSONObject json= new JSONObject();
		json.put("authSourceIdAndName", getSourceName(userId,"SOURCE"));
		json.put("authTargeteIdAndName", getSourceName(userId,"TARGET"));
		json.put("unAuthSourceIdAndName", getUnauthorizedSourceName(userId,"SOURCE"));
		json.put("unAuthTargetIdAndName", getUnauthorizedSourceName(userId,"TARGET"));
		json.put("getDescrption",getDescrption(userId,""));
		return json;
	}
	/**
	 * 根据用户id 查询在当前用户下的数据源 ，type是SOURCE 则查询未分配到
	 * 当前用户的源的id和名字，type是TARGET亦然
	 */

	public List<Map<String,String>> getSourceName(String userId,String type) {
		List<Map<String,String>> idAndNameList  = new ArrayList<Map<String,String>>();
		List<Users> sourceIdAndNameList = usersMapper.getApplySourceName(userId,type);
		if(sourceIdAndNameList.size()>0){
			
			Map<String,String> map = new HashMap<String,String>();
			for(Users u :sourceIdAndNameList){
				map.put(u.getSourceTargetId(), u.getSourceOrTargetName());
			}
		    idAndNameList = DictUtil.mapToList(map);
		}
		
		return  idAndNameList  ;
	}
	
	String getDescrption(String userId,String type){
		String descrption = null;
		List<Users> sourceIdAndNameList = usersMapper.getApplySourceName(userId,type);
		if(sourceIdAndNameList.size()>0){
			descrption = sourceIdAndNameList.get(0).getDescription();
		}
		return descrption;
	}
	/**
	 * 根据用户id 查询不在当前用户下的数据源 ，type是SOURCE 则查询未分配到
	 * 当前用户的源的id和名字，type是TARGET亦然
	 */
	public List<Map<String, String>> getUnauthorizedSourceName(String userId, String type) {
		List<Map<String,String>> idAndNameList  = new ArrayList<Map<String,String>>();
		List<Users> sourceIdAndNameList =usersMapper.getUnauthorizedApplySourceName(userId, type);
		if(sourceIdAndNameList.size()>0){
			Map<String,String> map = new HashMap<String,String>();
			for(Users u :sourceIdAndNameList){
				map.put(u.getSourceTargetId(), u.getSourceOrTargetName());
			}
		    idAndNameList = DictUtil.mapToList(map);
		}
		
		return  idAndNameList  ;
		
	}
	
	
	public int updateDescriptionByAttribute1(String desensitize_task_id,String message){

		ApplySourceUser su = new ApplySourceUser();

		su.setDescription(message);
		su.setAttribute1(desensitize_task_id);

		logger.info("desensitize_task_id=:"+desensitize_task_id+"||message=:"+message);


		 return applySourceUserMapper.updateDescriptionByAttribute1(su);
	}

	@Override
	public boolean hasPassedApply(String userId, String sourceTargetId) {
		if (userId == null || sourceTargetId == null || userId.trim().isEmpty()
				|| sourceTargetId.trim().isEmpty()) {
			return false;
		}
		int count = applySourceUserMapper.countPassedApplyByUserAndSource(sourceTargetId, userId);
		return count > 0;
	}

}
