package com.zhhr.service;

import java.util.List;

import net.sf.json.JSONObject;

import com.zhhr.entity.ApplySourceUser;

public interface ApplySourceUserService {

	public  List<String> queryUserIdAndSourceOrTargetId(String userId);
	public  int insertSelective(String[] sourceOrTargetIds,String userId);
	public int batchInsertSelective(String desensitize_task_id,String[] sourceOrTargetIds,String userId,String message);
	
	
	
	/**
	 * 通过任务id获取原目标ids
	 * @param taskId
	 * @return
	 */
	public  List<ApplySourceUser> querySourceOrTargetIdsByTaskId(String taskId);
	
	
	/**
	 * 通过用户id与源表id获取数据
	 * @param userId
	 * @param sourceTargetId
	 * @return
	 */
	public int queryCountIDByUserIdAndstID(String userId,String sourceTargetId);
	
	
	
	/**
	 * 获得源，目标库的id和name
	 * @param userId
	 * @return
	 */
	public JSONObject getDataBaseIdAndName(String userId);
	
	
	
	public int updateDescriptionByAttribute1(String desensitize_task_id,String message);

	/**
	 * 用户对某源是否存在"审核通过"的脱敏申请（准入校验用）
	 */
	public boolean hasPassedApply(String userId, String sourceTargetId);

}
