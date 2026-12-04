package com.zhhr.dao;

import java.util.List;

import org.apache.ibatis.annotations.Param;

import com.zhhr.entity.ZxDbRule;

public interface ZxDbRuleMapper {
    int insert(ZxDbRule record);

    int insertSelective(ZxDbRule record);
    
    int deleteByTaskId(@Param("taskId")String taskId);
    
    /**
	 * @author lgw
	 * @date 2017-4-11 上午10:18:10
	 * @param sourceId
	 * @return
	 * @List<ZxDbRule>
	 */
	List<ZxDbRule> selectZxDbRuleBySrcId(String srcId);

	List<ZxDbRule> selectZxRule(@Param("taskId")String taskId,@Param("databaseName") String databaseName);
}