package com.zhhr.dao;

import java.util.List;

import org.apache.ibatis.annotations.Param;

import com.zhhr.entity.ApplySourceUser;

public interface ApplySourceUserMapper {
    int deleteByPrimaryKey(String sourceUserId);

    int insert(ApplySourceUser record);

    int insertSelective(ApplySourceUser record);

    ApplySourceUser selectByPrimaryKey(String ApplySourceUserId);

    int updateByPrimaryKeySelective(ApplySourceUser record);

    int updateByPrimaryKey(ApplySourceUser record);

	int batchInsertSelective(List<ApplySourceUser> ApplySourceUserList);
	List<String> queryUserIdAndSourceOrTargetId(String userId);
	int batchDeleteRecoders(String desensitize_task_id);
	int batchDeleteByUserId(String [] userId);
	/**
	 * zxs add
	 * 批量插入关系
	 * @param ApplySourceUserList
	 * @return
	 */
	int batchInsertApplySourceUser(List<ApplySourceUser> ApplySourceUserList);

	//通过源目标ID删除
	int delApplySourceUserBySourceTargetId(@Param("sourceTargetId")String sourceTargetId);

	List<ApplySourceUser> queryApplySourceUserByUserId(String [] userId);
	
	List<ApplySourceUser> queryApplySourceUserBySourceTargetId(@Param("sourceTargetId")String sourceTargetId);
	
	List<ApplySourceUser> queryApplySourceUserBySourceTargetIdAndUserId(@Param("sourceTargetId")String sourceTargetId,@Param("userId")String userId);
	
	
	List<ApplySourceUser> querySourceOrTargetIdsByTaskId(@Param("desensitize_task_id")String desensitize_task_id);
	
	int updateDescriptionByAttribute1(ApplySourceUser applySourceUser);

	/**
	 * 判断用户对某源是否存在"审核通过(status=4)"的脱敏申请。
	 * 用于创建扫描策略/手工配置/脱敏任务前的准入校验。
	 */
	int countPassedApplyByUserAndSource(@Param("sourceTargetId") String sourceTargetId,
			@Param("userId") String userId);

}