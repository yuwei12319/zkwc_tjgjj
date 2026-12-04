package com.zhhr.dao;

import java.util.List;
import java.util.Map;

import org.apache.ibatis.annotations.Param;

import com.zhhr.entity.SourceUser;

public interface SourceUserMapper {
    int deleteByPrimaryKey(String sourceUserId);

    int insert(SourceUser record);

    int insertSelective(SourceUser record);

    SourceUser selectByPrimaryKey(String sourceUserId);

    int updateByPrimaryKeySelective(SourceUser record);

    int updateByPrimaryKey(SourceUser record);

	int batchInsertSelective(List<SourceUser> sourceUserList);
	List<String> queryUserIdAndSourceOrTargetId(String userId);
	int batchDeleteRecoders(String userId);
	int batchDeleteByUserId(String [] userId);
	/**
	 * zxs add
	 * 批量插入关系
	 * @param sourceUserList
	 * @return
	 */
	int batchInsertSourceUser(List<SourceUser> sourceUserList);

	//通过源目标ID删除
	int delSourceUserBySourceTargetId(@Param("sourceTargetId")String sourceTargetId);

	List<SourceUser> querySourceUserByUserId(String [] userId);
	
	List<SourceUser> querySourceUserBySourceTargetId(@Param("sourceTargetId")String sourceTargetId);
	
	List<SourceUser> querySourceUserBySourceTargetIdAndUserId(@Param("sourceTargetId")String sourceTargetId,@Param("userId")String userId);

}