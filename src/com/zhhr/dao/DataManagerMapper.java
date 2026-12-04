package com.zhhr.dao;

import java.util.List;

import org.apache.ibatis.annotations.Param;

import com.zhhr.entity.SourceTargetDef;

public interface DataManagerMapper {
	
	List<SourceTargetDef> getDabaseSourceTarget(@Param("userId")String userId);
	
	String getDataBaseActivity(@Param("activity")String activity,@Param("type")String dataBaseType);
}
