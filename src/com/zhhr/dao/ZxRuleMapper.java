package com.zhhr.dao;

import java.util.List;

import org.apache.ibatis.annotations.Param;

import com.zhhr.entity.ZxRule;

public interface ZxRuleMapper {
    int insert(ZxRule record);

    int insertSelective(ZxRule record);
    
    int deleteByTaskId(@Param("taskId")String taskId);

	/**
	 * @author lgw
	 * @date 2017-4-10 下午04:45:53
	 * @param fileId
	 * @return
	 * @ZxRule
	 */
    List<ZxRule> selectZxRuleByFileId(String fileId);
}